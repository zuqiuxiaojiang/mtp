package com.a.prodreport;

import android.content.Context;

import bin.mt.plugin.api.editor.BaseTextEditorToolMenu;
import bin.mt.plugin.api.ui.MaterialIcons;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class ProdReportMenu extends BaseTextEditorToolMenu {

    @Override
    public String name() {
        return "生产消耗报表";
    }

    @Override
    public String icon() {
        return MaterialIcons.get("assessment");
    }

    @Override
    public boolean checkVisible() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public void onMenuClick(Context context) {
        try {
            File dir = new File(context.getFilesDir(), "webroot");
            if (!dir.exists()) dir.mkdirs();
            String[] files = {
                "index.html",
                "editor.html",
                "data.js",
                "config.js",
                "bridge.js",
                "styles.css"
            };
            for (String f : files) {
                File out = new File(dir, f);
                if (out.exists()) continue;
                InputStream in = context.getAssets().open("webroot/" + f);
                FileOutputStream fo = new FileOutputStream(out);
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) > 0) fo.write(buf, 0, n);
                in.close();
                fo.close();
            }
            openBuiltinBrowser("file://" + new File(dir, "index.html").getAbsolutePath());
        } catch (Exception e) {
            showToast("打开失败：" + e.getMessage());
        }
    }
}
