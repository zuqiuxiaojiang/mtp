package com.a.prodreport;

import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * 极简零依赖 HTTP 文件服务器：把 webroot 目录以 http://127.0.0.1:port/ 提供出去。
 * 之所以需要它：MT 插件 API 没有 WebView，唯一开页面接口 openBuiltinBrowser
 * 会给所有非 http 地址强行补 "http://"，导致 file:// 变成 http://file:// 打不开。
 * 用本地 http 源就绕开该问题，且 localStorage 可正常工作。
 */
public class LocalHttpServer implements Closeable {

    private final File root;
    private final File dataFile;
    private ServerSocket serverSocket;
    private volatile boolean running;
    private int port = -1;

    private static final Map<String, String> MIME = new HashMap<>();
    static {
        MIME.put("html", "text/html; charset=UTF-8");
        MIME.put("htm", "text/html; charset=UTF-8");
        MIME.put("js", "application/javascript; charset=UTF-8");
        MIME.put("css", "text/css; charset=UTF-8");
        MIME.put("json", "application/json; charset=UTF-8");
        MIME.put("png", "image/png");
        MIME.put("jpg", "image/jpeg");
        MIME.put("jpeg", "image/jpeg");
        MIME.put("gif", "image/gif");
        MIME.put("svg", "image/svg+xml");
        MIME.put("ico", "image/x-icon");
        MIME.put("woff", "font/woff");
        MIME.put("woff2", "font/woff2");
        MIME.put("ttf", "font/ttf");
    }

    public LocalHttpServer(File root) {
        this.root = root;
        this.dataFile = new File(root.getParentFile() != null ? root.getParentFile() : root, "report-data.json");
    }

    /** 数据文件路径（供外部读取/调试） */
    public File getDataFile() {
        return dataFile;
    }

    public int getPort() {
        return port;
    }

    public synchronized void start() throws IOException {
        if (running) return;
        serverSocket = new ServerSocket();
        serverSocket.setReuseAddress(true);
        // 端口传 0 = 让系统分配一个空闲端口
        serverSocket.bind(new InetSocketAddress("127.0.0.1", 0), 16);
        port = serverSocket.getLocalPort();
        running = true;
        Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "LocalHttpServer");
            t.setDaemon(true);
            return t;
        }).submit(this::acceptLoop);
    }

    private void acceptLoop() {
        while (running) {
            Socket client = null;
            try {
                client = serverSocket.accept();
                client.setTcpNoDelay(true);
                handle(client);
            } catch (Throwable ignored) {
                // 单次连接异常不影响服务
            } finally {
                closeQuietly(client);
            }
        }
    }

    private void handle(Socket client) throws IOException {
        StringBuilder reqLine = new StringBuilder();
        int b;
        java.io.InputStream in = client.getInputStream();
        // 读取请求行（第一行即可，足够拿 path）
        while ((b = in.read()) != -1) {
            if (b == '\r') continue;
            if (b == '\n') break;
            reqLine.append((char) b);
            if (reqLine.length() > 4096) break;
        }
        String path = "/";
        String line = reqLine.toString().trim();
        if (!line.isEmpty()) {
            String[] parts = line.split("\\s+");
            if (parts.length >= 2) {
                path = parts[1];
            }
        }
        int q = path.indexOf('?');
        if (q >= 0) path = path.substring(0, q);
        if (path.isEmpty() || "/".equals(path)) path = "/index.html";

        // ---- API 路由：数据持久化到私有文件，绕开 WebView 存储隔离 ----
        if (path.equals("/api/data")) {
            String method = line.split("\\s+")[0].toUpperCase();
            if ("POST".equals(method)) {
                handleDataPost(client, in);
            } else {
                handleDataGet(client);
            }
            return;
        }

        File file = resolve(path);
        OutputStream out = client.getOutputStream();
        if (file == null || !file.exists() || !file.isFile()) {
            writeHead(out, "404 Not Found", "text/plain; charset=UTF-8", 0);
            out.write("404 Not Found".getBytes("UTF-8"));
            out.flush();
            return;
        }
        String mime = mimeOf(file.getName());
        long len = file.length();
        writeHead(out, "200 OK", mime, len);
        FileInputStream fis = null;
        try {
            fis = new FileInputStream(file);
            byte[] buf = new byte[8192];
            int n;
            while ((n = fis.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
            out.flush();
        } finally {
            closeQuietly(fis);
        }
    }

    /** GET /api/data —— 返回已保存的 JSON 数组，没有则返回 [] */
    private void handleDataGet(Socket client) throws IOException {
        OutputStream out = client.getOutputStream();
        String body = "[]";
        try {
            if (dataFile.exists() && dataFile.isFile()) {
                String s = readFileToString(dataFile);
                body = (s == null || s.trim().isEmpty()) ? "[]" : s;
            }
        } catch (Throwable t) {
            body = "[]";
        }
        byte[] bytes = body.getBytes("UTF-8");
        writeHead(out, "200 OK", "application/json; charset=UTF-8", bytes.length);
        out.write(bytes);
        out.flush();
    }

    /** POST /api/data —— 把 body 原文（JSON 数组）写入数据文件 */
    private void handleDataPost(Socket client, InputStream in) throws IOException {
        // 读请求头，拿 Content-Length
        int contentLength = -1;
        StringBuilder headers = new StringBuilder();
        int b;
        while ((b = in.read()) != -1) {
            if (b == '\r') continue;
            if (b == '\n') break;
            headers.append((char) b);
            if (headers.length() > 8192) break;
        }
        String h;
        while (true) {
            h = readLine(in);
            if (h == null || h.isEmpty()) break;
            int c = h.indexOf(':');
            if (c > 0 && h.substring(0, c).trim().equalsIgnoreCase("Content-Length")) {
                try { contentLength = Integer.parseInt(h.substring(c + 1).trim()); } catch (Throwable ignored) {}
            }
        }
        String payload = "";
        if (contentLength > 0) {
            byte[] buf = new byte[contentLength];
            int off = 0, n;
            while (off < contentLength && (n = in.read(buf, off, contentLength - off)) != -1) {
                off += n;
            }
            payload = new String(buf, 0, off, "UTF-8");
        }
        boolean ok = false;
        try {
            writeStringToFile(dataFile, payload);
            ok = true;
        } catch (Throwable t) {
            ok = false;
        }
        String resp = ok ? "{\"ok\":true}" : "{\"ok\":false}";
        OutputStream out = client.getOutputStream();
        byte[] bytes = resp.getBytes("UTF-8");
        writeHead(out, ok ? "200 OK" : "500 Server Error", "application/json; charset=UTF-8", bytes.length);
        out.write(bytes);
        out.flush();
    }

    private static String readLine(InputStream in) throws IOException {
        StringBuilder sb = new StringBuilder();
        int c;
        while ((c = in.read()) != -1) {
            if (c == '\n') break;
            if (c != '\r') sb.append((char) c);
            if (sb.length() > 8192) break;
        }
        return sb.toString();
    }

    private static String readFileToString(File f) throws IOException {
        FileInputStream fis = new FileInputStream(f);
        try {
            byte[] buf = new byte[8192];
            int n;
            StringBuilder sb = new StringBuilder();
            while ((n = fis.read(buf)) != -1) {
                sb.append(new String(buf, 0, n, "UTF-8"));
            }
            return sb.toString();
        } finally { closeQuietly(fis); }
    }

    private static void writeStringToFile(File f, String s) throws IOException {
        if (f.getParentFile() != null && !f.getParentFile().exists()) {
            f.getParentFile().mkdirs();
        }
        FileOutputStream fos = new FileOutputStream(f, false);
        try {
            fos.write(s.getBytes("UTF-8"));
            fos.flush();
        } finally { closeQuietly(fos); }
    }

    /** 防目录穿越：只允许访问 root 下的文件 */
    private File resolve(String path) {
        try {
            File f = new File(root, path);
            String rootPath = root.getCanonicalPath();
            String filePath = f.getCanonicalPath();
            if (!filePath.startsWith(rootPath + File.separator) && !filePath.equals(rootPath)) {
                return null;
            }
            return f;
        } catch (IOException e) {
            return null;
        }
    }

    private static String mimeOf(String name) {
        int dot = name.lastIndexOf('.');
        if (dot >= 0 && dot < name.length() - 1) {
            String ext = name.substring(dot + 1).toLowerCase();
            String m = MIME.get(ext);
            if (m != null) return m;
        }
        return "application/octet-stream";
    }

    private static void writeHead(OutputStream out, String status, String mime, long len) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("HTTP/1.1 ").append(status).append("\r\n");
        sb.append("Content-Type: ").append(mime).append("\r\n");
        if (len >= 0) sb.append("Content-Length: ").append(len).append("\r\n");
        sb.append("Connection: close\r\n");
        sb.append("Cache-Control: no-cache\r\n");
        sb.append("\r\n");
        out.write(sb.toString().getBytes("UTF-8"));
    }

    private static void closeQuietly(Closeable c) {
        if (c != null) { try { c.close(); } catch (Throwable ignored) {} }
    }

    private static void closeQuietly(Socket s) {
        if (s != null) { try { s.close(); } catch (Throwable ignored) {} }
    }

    @Override
    public void close() {
        running = false;
        closeQuietly(serverSocket);
    }
}
