package com.a.prodreport;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

import bin.mt.plugin.api.PluginContext;
import bin.mt.plugin.api.editor.BaseTextEditorToolMenu;
import bin.mt.plugin.api.icon.MaterialIcons;

/**
 * 生产消耗报表 —— 文本编辑器工具菜单入口
 * 继承 BaseTextEditorToolMenu，MT 会自动识别为工具菜单接口
 */
public class ProdReportMenu extends BaseTextEditorToolMenu {

    @Override
    public String name() {
        return "生产消耗报表";
    }

    @Override
    public Object icon() {
        return MaterialIcons.get("assessment");
    }

    @Override
    public boolean checkVisible(PluginContext context) {
        return true;
    }

    @Override
    public boolean isEnabled(PluginContext context) {
        return true;
    }

    @Override
    public void onMenuClick(PluginContext context) {
        try {
            Context ctx = context.getContext();
            File root = new File(ctx.getFilesDir(), "webroot");
            if (!root.exists() || !new File(root, "index.html").exists()) {
                releaseAssets(ctx, root);
            }
            File index = new File(root, "index.html");
            if (index.exists()) {
                context.openBuiltinBrowser("file://" + index.getAbsolutePath());
            } else {
                context.showToast("页面资源缺失，请重装插件");
            }
        } catch (Throwable t) {
            context.showToast("打开失败: " + t.getMessage());
        }
    }

    private void releaseAssets(Context ctx, File root) {
        if (!root.exists() && !root.mkdirs()) return;
        InputStream in = null;
        OutputStream out = null;
        try {
            String[] list = ctx.getAssets().list("webroot");
            if (list == null) return;
            for (String item : list) {
                try {
                    in = ctx.getAssets().open("webroot/" + item);
                    out = new FileOutputStream(new File(root, item));
                    byte[] buf = new byte[8192];
                    int len;
                    while ((len = in.read(buf)) > 0) {
                        out.write(buf, 0, len);
                    }
                } finally {
                    if (in != null) in.close();
                    if (out != null) out.close();
                    in = null;
                    out = null;
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
