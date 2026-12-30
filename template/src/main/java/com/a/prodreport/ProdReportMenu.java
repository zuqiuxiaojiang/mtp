package com.a.prodreport;

import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

import bin.mt.plugin.api.PluginContext;
import bin.mt.plugin.api.drawable.MaterialIcons;
import bin.mt.plugin.api.editor.BaseTextEditorToolMenu;
import bin.mt.plugin.api.editor.TextEditor;
import bin.mt.plugin.api.ui.PluginUI;

/**
 * 生产消耗报表 —— 文本编辑器工具菜单入口
 *
 * 注意（与 SDK 3.0.0 对齐）：
 * 1. PluginContext 不支持 AssetManager，读 assets 必须用 getAssetsAsStream(String)
 * 2. openBuiltinBrowser 签名为 (String url, boolean showTitleBar)
 */
public class ProdReportMenu extends BaseTextEditorToolMenu {

    private static final String[] WEB_FILES = {
            "index.html",
            "editor.html",
            "data.js",
            "config.js",
            "bridge.js",
            "styles.css"
    };

    @NonNull
    @Override
    public String name() {
        return "生产消耗报表";
    }

    @NonNull
    @Override
    public Drawable icon() {
        // 用 code，官方 demo 同款，确保图标名一定存在
        return MaterialIcons.get("code");
    }

    @Override
    public boolean checkVisible(@NonNull TextEditor editor) {
        return true;
    }

    @Override
    public void onMenuClick(@NonNull PluginUI pluginUI, @NonNull TextEditor editor) {
        PluginContext ctx = pluginUI.getContext();
        try {
            File root = new File(ctx.getFilesDir(), "webroot");
            if (!root.exists() && !root.mkdirs()) {
                pluginUI.showToast("无法创建目录");
                return;
            }
            // 释放 webroot 全部文件到插件私有目录
            for (String f : WEB_FILES) {
                File out = new File(root, f);
                InputStream in = null;
                OutputStream os = null;
                try {
                    in = ctx.getAssetsAsStream("webroot/" + f);
                    if (in == null) {
                        pluginUI.showToast("缺少资源: " + f);
                        continue;
                    }
                    os = new FileOutputStream(out);
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        os.write(buf, 0, n);
                    }
                } finally {
                    if (in != null) in.close();
                    if (os != null) os.close();
                }
            }
            File index = new File(root, "index.html");
            if (!index.exists()) {
                pluginUI.showToast("index.html 释放失败");
                return;
            }
            // 两参数：url + 是否显示标题栏
            ctx.openBuiltinBrowser("file://" + index.getAbsolutePath(), true);
        } catch (Exception e) {
            pluginUI.showToast("启动失败: " + e.getMessage());
            ctx.log(e.toString());
        }
    }
}
