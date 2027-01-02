package com.angelwing.mtreport;

import androidx.annotation.NonNull;

import java.io.InputStream;

import bin.mt.plugin.api.PluginContext;

/** 网页资源版本：manifest.txt 内容变化即视为版本变化，下次打开自动重新释放 */
final class ReportManifest {

    private static final String MANIFEST = "report/manifest.txt";

    private ReportManifest() {
    }

    @NonNull
    static String readVersion(@NonNull PluginContext ctx) {
        InputStream in = null;
        try {
            in = ctx.getAssetsAsStream(MANIFEST);
            byte[] b = new byte[4096];
            StringBuilder sb = new StringBuilder();
            int n;
            while ((n = in.read(b)) > 0) sb.append(new String(b, 0, n, "UTF-8"));
            return Integer.toHexString(sb.toString().hashCode());
        } catch (Exception e) {
            // 读取失败时的兜底版本号（不依赖 BuildConfig）
            return "1";
        } finally {
            try { if (in != null) in.close(); } catch (Exception ignored) {}
        }
    }
}
