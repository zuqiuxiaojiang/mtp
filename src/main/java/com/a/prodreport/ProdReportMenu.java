package com.a.prodreport;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

import bin.mt.plugin.api.PluginContext;
import bin.mt.plugin.api.ui.PluginUI;
import bin.mt.plugin.api.drawable.MaterialIcons;
import bin.mt.plugin.api.editor.BaseTextEditorToolMenu;
import bin.mt.plugin.api.editor.TextEditor;

public class ProdReportMenu extends BaseTextEditorToolMenu {

    private static final String ASSET_DIR = "webroot";
    private static final String INDEX = "index.html";
    private static final String[] FILES = {
            "index.html", "editor.html", "bridge.js",
            "config.js", "data.js", "styles.css"
    };
    private boolean released = false;

    @Override
    public String name() {
        return "生产消耗报表";
    }

    @Override
    public android.graphics.drawable.Drawable icon() {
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
        String url = null;
        if (!released) {
            try {
                release(ctx);
                released = true;
            } catch (Throwable ignored) {
            }
        }
        File index = new File(ctx.getFilesDir(), ASSET_DIR + "/" + INDEX);
        if (index.exists()) {
            url = "file://" + index.getAbsolutePath();
        }
        if (url == null) {
            url = "file:///android_asset/" + ASSET_DIR + "/" + INDEX;
        }
        ctx.openBuiltinBrowser(url, true);
    }

    private void release(PluginContext ctx) throws Exception {
        File dir = new File(ctx.getFilesDir(), ASSET_DIR);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new Exception("mkdir fail");
        }
        byte[] buf = new byte[8192];
        for (String f : FILES) {
            InputStream in = null;
            OutputStream os = null;
            try {
                in = ctx.getAssetsAsStream(ASSET_DIR + "/" + f);
                if (in == null) {
                    continue;
                }
                os = new FileOutputStream(new File(dir, f));
                int n;
                while ((n = in.read(buf)) > 0) {
                    os.write(buf, 0, n);
                }
                os.flush();
            } finally {
                if (in != null) {
                    try { in.close(); } catch (Throwable ignored) {}
                }
                if (os != null) {
                    try { os.close(); } catch (Throwable ignored) {}
                }
            }
        }
    }
}
