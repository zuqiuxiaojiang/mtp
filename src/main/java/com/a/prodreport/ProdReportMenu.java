package com.a.prodreport;

import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;

import bin.mt.plugin.api.drawable.MaterialIcons;
import bin.mt.plugin.api.editor.BaseTextEditorToolMenu;
import bin.mt.plugin.api.editor.TextEditor;
import bin.mt.plugin.api.ui.PluginUI;

/**
 * 生产消耗报表 —— 文本编辑器顶部工具栏菜单
 *
 * 签名对照 mt-plugin-v3-demo 的 TextEditorToolMenuDemo（已验证可编译）：
 *   name() / icon() / checkVisible(TextEditor) / onMenuClick(PluginUI, TextEditor)
 * 页面直接走 assets 协议，不复制文件、不拼 file:// 路径
 */
public class ProdReportMenu extends BaseTextEditorToolMenu {

    private static final String PAGE = "file:///android_asset/webroot/index.html";

    @NonNull
    @Override
    public String name() {
        return "生产消耗报表";
    }

    @NonNull
    @Override
    public Drawable icon() {
        return MaterialIcons.get("description");
    }

    @Override
    public boolean checkVisible(@NonNull TextEditor editor) {
        return true;
    }

    @Override
    public void onMenuClick(@NonNull PluginUI pluginUI, @NonNull TextEditor editor) {
        pluginUI.getContext().openBuiltinBrowser(PAGE, true);
    }
}
