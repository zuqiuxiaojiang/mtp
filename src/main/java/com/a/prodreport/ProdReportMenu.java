package com.a.prodreport;

import android.graphics.drawable.Drawable;

import androidx.annotation.Nullable;

import java.io.Closeable;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

import bin.mt.plugin.api.PluginContext;
import bin.mt.plugin.api.drawable.MaterialIcons;
import bin.mt.plugin.api.editor.BaseTextEditorToolMenu;
import bin.mt.plugin.api.editor.TextEditor;
import bin.mt.plugin.api.ui.PluginUI;

public class ProdReportMenu extends BaseTextEditorToolMenu {

    private static final String ASSET_DIR = "webroot";
    private static final String[] FILES = {
            "index.html", "editor.html", "bridge.js", "config.js", "data.js", "styles.css"
    };

    /** 这些文件一旦存在就不再覆盖，避免把用户已保存的数据冲掉 */
    private static final String[] KEEP_ONCE = {"data.js", "report-data.json"};

    private LocalHttpServer server;

    @Override
    public String name() {
        return "生产消耗报表";
    }

    @Nullable
    @Override
    public Drawable icon() {
        try {
            return MaterialIcons.get("code");
        } catch (Throwable ignored) {
            return null;
        }
    }

    @Override
    public boolean checkVisible(TextEditor textEditor) {
        return true;
    }

    @Override
    public void onMenuClick(PluginUI pluginUI, TextEditor textEditor) {
        PluginContext ctx = pluginUI.getContext();
        try {
            File webroot = new File(ctx.getFilesDir(), ASSET_DIR);
            releaseAssets(ctx, webroot);
            ensureServer(webroot);
            String url = "http://127.0.0.1:" + server.getPort() + "/index.html";
            ctx.openBuiltinBrowser(url, true);
        } catch (Throwable t) {
            // 兜底：本地服务异常时退回 android_asset（可能被补 http，但总比崩溃好）
            ctx.openBuiltinBrowser("file:///android_asset/" + ASSET_DIR + "/index.html", true);
        }
    }

    private synchronized void ensureServer(File webroot) throws Exception {
        if (server != null) return;
        LocalHttpServer s = new LocalHttpServer(webroot);
        s.start();
        server = s;
    }

    private static void releaseAssets(PluginContext ctx, File dir) {
        if (!dir.exists() && !dir.mkdirs()) return;
        for (String f : FILES) {
            File out = new File(dir, f);
            if (out.exists() && out.length() > 0) continue;
            // 用户数据文件：只要已存在就绝不覆盖（含 webroot 上级目录的数据文件）
            if (isKeepOnce(f)) {
                File up = new File(dir.getParentFile() != null ? dir.getParentFile() : dir, f);
                if (up.exists() && up.length() > 0) continue;
            }
            InputStream in = null;
            OutputStream os = null;
            try {
                in = ctx.getAssetsAsStream(ASSET_DIR + "/" + f);
                if (in == null) continue;
                os = new FileOutputStream(out);
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) {
                    os.write(buf, 0, n);
                }
            } catch (Throwable ignored) {
                // 单个文件失败不阻断
            } finally {
                closeQuietly(in);
                closeQuietly(os);
            }
        }
    }

    private static void closeQuietly(Closeable c) {
        if (c != null) { try { c.close(); } catch (Throwable ignored) {} }
    }

    private static boolean isKeepOnce(String name) {
        for (int i = 0; i < KEEP_ONCE.length; i++) {
            if (KEEP_ONCE[i].equals(name)) return true;
        }
        return false;
    }
}
