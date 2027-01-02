package com.angelwing.mtreport;

import androidx.annotation.NonNull;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

import bin.mt.plugin.api.PluginContext;

/**
 * 把插件 assets 里的网页释放到插件私有目录。
 * 注意：PluginContext 没有“列目录”接口，只有 getAssetsAsStream，
 * 所以这里按 manifest.txt（构建时由 gen_asset_manifest.py 生成）里的文件清单逐个释放。
 * 新增/删除 assets/report 下的网页文件后，要重新生成 manifest 再构建。
 */
final class AssetInstaller {

    private static final String MANIFEST = "report/manifest.txt";

    private AssetInstaller() {
    }

    @NonNull
    static String ensureInstalled(@NonNull PluginContext ctx, @NonNull String assetDir) throws Exception {
        File outDir = new File(ctx.getFilesDir(), assetDir);
        File verFile = new File(outDir, ".installed");
        String mark = ReportManifest.readVersion(ctx);
        if (outDir.exists() && verFile.isFile() && mark.equals(readText(verFile))) {
            return outDir.getAbsolutePath();
        }
        deleteRecursive(outDir);
        if (!outDir.mkdirs()) {
            throw new IllegalStateException("无法创建目录: " + outDir);
        }
        String manifestText = readStream(ctx, MANIFEST);
        for (String raw : manifestText.split("\\r?\\n")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String rel = line.contains("\t") ? line.substring(0, line.indexOf('\t')).trim() : line;
            if (!rel.startsWith(assetDir + "/") && !rel.equals(assetDir)) {
                throw new IllegalStateException("清单内容越界: " + rel);
            }
            String outRel = rel.substring(assetDir.length() + 1);
            File out = new File(outDir, outRel);
            if (!out.getParentFile().exists() && !out.getParentFile().mkdirs()) {
                throw new IllegalStateException("无法创建目录: " + out.getParentFile());
            }
            InputStream in = null;
            OutputStream os = null;
            try {
                in = ctx.getAssetsAsStream(rel);
                os = new FileOutputStream(out);
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
            } finally {
                if (in != null) in.close();
                if (os != null) os.close();
            }
        }
        writeText(verFile, mark);
        return outDir.getAbsolutePath();
    }

    @NonNull
    private static String readStream(@NonNull PluginContext ctx, @NonNull String assetPath) throws Exception {
        InputStream in = null;
        try {
            in = ctx.getAssetsAsStream(assetPath);
            byte[] b = new byte[4096];
            StringBuilder sb = new StringBuilder();
            int n;
            while ((n = in.read(b)) > 0) sb.append(new String(b, 0, n, "UTF-8"));
            return sb.toString();
        } finally {
            if (in != null) in.close();
        }
    }

    private static void deleteRecursive(@NonNull File f) {
        File[] children = f.listFiles();
        if (children != null) for (File c : children) deleteRecursive(c);
        f.delete();
    }

    @NonNull
    private static String readText(@NonNull File f) {
        try {
            byte[] b = new byte[(int) f.length()];
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            int n = in.read(b);
            in.close();
            return n > 0 ? new String(b, 0, n, "UTF-8") : "";
        } catch (Exception e) {
            return "";
        }
    }

    private static void writeText(@NonNull File f, @NonNull String s) throws Exception {
        FileOutputStream os = new FileOutputStream(f);
        os.write(s.getBytes("UTF-8"));
        os.close();
    }
}
