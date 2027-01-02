package com.angelwing.mtreport;

import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;

import bin.mt.plugin.api.editor.BaseTextEditorToolMenu;
import bin.mt.plugin.api.editor.TextEditor;
import bin.mt.plugin.api.drawable.MaterialIcons;
import bin.mt.plugin.api.ui.PluginUI;

/** 编辑器 → 工具菜单里的「生产消耗报表」 */
public class ReportToolMenu extends BaseTextEditorToolMenu {

    @NonNull
    @Override
    public String name() {
        return "生产消耗报表";
    }

    @NonNull
    @Override
    public Drawable icon() {
        Drawable d = ReportLauncher.icon();
        return d != null ? d : MaterialIcons.get("description");
    }

    @Override
    public boolean checkVisible(@NonNull TextEditor editor) {
        return true;
    }

    @Override
    public void onMenuClick(@NonNull PluginUI pluginUI, @NonNull TextEditor editor) {
        PluginContextHolder.set(pluginUI.getContext());
        ReportLauncher.open(pluginUI);
    }
}
