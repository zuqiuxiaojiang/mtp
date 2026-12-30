package com.a.prodreport;

import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;

import bin.mt.plugin.api.MaterialIcons;
import bin.mt.plugin.api.editor.BaseTextEditorToolMenu;
import bin.mt.plugin.api.editor.TextEditor;
import bin.mt.plugin.api.ui.PluginUI;

/**
 * 生产消耗报表 —— 文本编辑器顶部工具栏「编辑」分组菜单
 * 签名严格对齐官方文档：onMenuClick(PluginUI, TextEditor)
 * https://mt2.cn/guide/plugin-v3/api-text-editor-tool-menu.html
 */
public class ProdReportMenu extends BaseTextEditorToolMenu {

    @NonNull
    @Override
    public String name() {
        return "生产消耗报表";
    }

    @NonNull
    @Override
    public Drawable icon() {
        return MaterialIcons.get("code");
    }

    @Override
    public boolean checkVisible(@NonNull TextEditor editor) {
        return true;
    }

    @Override
    public void onMenuClick(@NonNull PluginUI pluginUI, @NonNull TextEditor editor) {
        // 页面随插件打包在 assets 里，直接用 android_asset 路径打开，不复制、不拼路径
        pluginUI.getContext().openBuiltinBrowser("file:///android_asset/webroot/index.html", true);
    }
}
