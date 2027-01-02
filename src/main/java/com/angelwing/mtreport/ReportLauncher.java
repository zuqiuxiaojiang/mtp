package com.angelwing.mtreport;

import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import bin.mt.plugin.api.PluginContext;

/**
 * 把插件 assets/report 里的报表页面释放到插件私有目录，并用 MT 内置浏览器打开。
 * MT 插件目前没有内嵌 WebView 界面接口，所以用内置浏览器承载原网页。
 */
public final class ReportLauncher {

    private static final String ASSET_DIR = "report";
    private static final List<String> PAGES = new ArrayList<String>() {{
        add("index.html");
        add("editor.html");
        add("styles.css");
        add("config.js");
        add("data.js");
        add("bridge.js");
    }};

    private ReportLauncher() {
    }

    /** 首次使用或插件升级时重新释放资源 */
    public static File ensureExtracted(PluginContext ctx) {
        File dir = new File(ctx.getFilesDir(), "report");
        String ver = ctx.getPluginVersionName();
        String flag = readFlag(dir);
        if (!ver.equals(flag)) {
            deleteRecursively(dir);
            dir.mkdirs();
            for (String name : PAGES) {
                copyAsset(ctx, ASSET_DIR + "/" + name, new File(dir, name));
            }
            writeFlag(dir, ver);
        }
        return dir;
    }

    /** 打开报表首页；page 可为 index.html 或 editor.html */
    public static void open(PluginContext ctx, String page, String hash) {
        try {
            File dir = ensureExtracted(ctx);
            Uri uri = new Uri.Builder().scheme("file")
                    .path(new File(dir, page).getAbsolutePath())
                    .fragment(hash == null ? "" : hash)
                    .build();
            ctx.openBuiltinBrowser(uri.toString());
        } catch (Throwable e) {
            ctx.log(e);
            ctx.showToastL("打开报表失败：" + e.getMessage());
        }
    }

    private static String readFlag(File dir) {
        try {
            File f = new File(dir, ".ver");
            if (!f.exists()) return "";
            byte[] b = new byte[(int) f.length()];
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            int n = in.read(b);
            in.close();
            return new String(b, 0, Math.max(n, 0)).trim();
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static void writeFlag(File dir, String v) {
        try {
            FileOutputStream out = new FileOutputStream(new File(dir, ".ver"));
            out.write(v.getBytes());
            out.close();
        } catch (Throwable ignored) {
        }
    }

    private static void copyAsset(PluginContext ctx, String asset, File out) {
        InputStream in = null;
        FileOutputStream fos = null;
        try {
            in = ctx.openAsset(asset);
            if (in == null) in = ctx.getContext().getAssets().open(asset);
            out.getParentFile().mkdirs();
            fos = new FileOutputStream(out);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
        } catch (Throwable ignored) {
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignored) {}
            try { if (fos != null) fos.close(); } catch (Throwable ignored) {}
        }
    }

    private static void deleteRecursively(File f) {
        if (f == null || !f.exists()) return;
        File[] cs = f.listFiles();
        if (cs != null) for (File c : cs) deleteRecursively(c);
        f.delete();
    }
}
