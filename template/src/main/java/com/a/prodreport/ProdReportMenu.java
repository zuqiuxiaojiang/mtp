package com.a.prodreport;

import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

import bin.mt.plugin.api.editor.BaseTextEditorToolMenu;
import bin.mt.plugin.api.editor.TextEditor;
import bin.mt.plugin.api.ui.PluginUI;
import bin.mt.plugin.api.drawable.MaterialIcons;

public class ProdReportMenu extends BaseTextEditorToolMenu {

    @NonNull
    @Override
    public String name() {
        return "生产消耗报表";
    }

    @NonNull
    @Override
    public Drawable icon() {
        return MaterialIcons.get("assessment");
    }

    @Override
    public boolean checkVisible(@NonNull TextEditor editor) {
        return true;
    }

    @Override
    public void onMenuClick(@NonNull PluginUI pluginUI, @NonNull TextEditor editor) {
        try {
            File dir = new File(pluginUI.getContext().getFilesDir(), "webroot");
            if (!dir.exists() && !dir.mkdirs()) {
                pluginUI.showToast("创建目录失败");
                return;
            }
            String[] files = {"index.html", "editor.html", "data.js", "config.js", "bridge.js", "styles.css"};
            for (String f : files) {
                File out = new File(dir, f);
                if (out.exists()) continue;
                InputStream in = null;
                OutputStream os = null;
                try {
                    in = pluginUI.getContext().getAssets().open("webroot/" + f);
                    os = new FileOutputStream(out);
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
                } catch (Exception ignored) {
                } finally {
                    if (in != null) { try { in.close(); } catch (Exception ignored) {} }
                    if (os != null) { try { os.close(); } catch (Exception ignored) {} }
                }
            }
            File index = new File(dir, "index.html");
            if (!index.exists()) {
                pluginUI.showToast("页面资源缺失");
                return;
            }
            pluginUI.getContext().openBuiltinBrowser("file://" + index.getAbsolutePath());
        } catch (Throwable t) {
            pluginUI.showToast(String.valueOf(t.getMessage()));
        }
    }
}
