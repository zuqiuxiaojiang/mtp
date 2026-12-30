package com.a.prodreport;

import android.graphics.drawable.Drawable;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

import bin.mt.plugin.api.PluginContext;
import bin.mt.plugin.api.drawable.MaterialIcons;
import bin.mt.plugin.api.editor.BaseTextEditorToolMenu;

/**
 * 生产消耗报表 —— 文本编辑器顶部工具菜单入口。
 * 点击后把 assets/webroot 释放到 filesDir，再用 MT 内置浏览器以 file:// 打开，
 * 避开 asset 协议白屏问题。
 */
public class ProdReportMenu extends BaseTextEditorToolMenu {

    @Override
    public CharSequence name() {
        return "生产消耗报表";
    }

    @Override
    public Drawable icon() {
        try {
            return MaterialIcons.get("assessment");
        } catch (Throwable t) {
            return null;
        }
    }

    @Override
    public boolean checkVisible() {
        return true;
    }

    @Override
    public void onMenuClick() {
        try {
            File root = new File(context.getFilesDir(), "webroot");
            copyAssets("webroot", root);
            File index = new File(root, "index.html");
            context.openBuiltinBrowser("file://" + index.getAbsolutePath());
        } catch (Throwable t) {
            context.showToast("打开报表失败: " + t.getMessage());
        }
    }

    private void copyAssets(String path, File out) throws Exception {
        if (!out.exists() && !out.mkdirs()) return;
        // 逐个文件释放（webroot 为扁平结构，6 个文件）
        String[] files = {"index.html", "editor.html", "styles.css", "data.js", "config.js", "bridge.js"};
        for (String f : files) {
            InputStream in = null;
            OutputStream os = null;
            try {
                in = context.getAssetsAsStream(path + "/" + f);
                if (in == null) continue;
                os = new FileOutputStream(new File(out, f));
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
            } finally {
                if (in != null) in.close();
                if (os != null) os.close();
            }
        }
    }
}
