package com.a.prodreport;

import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import bin.mt.plugin.api.drawable.MaterialIcons;
import bin.mt.plugin.api.editor.BaseTextEditorToolMenu;
import bin.mt.plugin.api.editor.TextEditor;
import bin.mt.plugin.api.ui.PluginUI;

/**
 * 生产消耗报表 —— 文本编辑器顶部工具栏菜单
 *
 * 方法签名已对照 mt-api.jar 字节码核实：
 *   MaterialIcons 真实包名 bin.mt.plugin.api.drawable
 *   BaseTextEditorToolMenu: name / icon / checkVisible / onMenuClick(PluginUI, TextEditor)
 */
public class ProdReportMenu extends BaseTextEditorToolMenu {

    private static final String PAGE = "file:///android_asset/webroot/index.html";

    @NonNull
    @Override
    public String name() {
        return "生产消耗报表";
    }

    /** 返回 null 时 MT 会显示纯文字菜单项，不会崩溃 */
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
    public boolean checkVisible(@NonNull TextEditor editor) {
        return true;
    }

    @Override
    public void onMenuClick(@NonNull PluginUI pluginUI, @NonNull TextEditor editor) {
        pluginUI.getContext().openBuiltinBrowser(PAGE, true);
    }
}
