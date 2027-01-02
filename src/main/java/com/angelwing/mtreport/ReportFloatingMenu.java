package com.angelwing.mtreport;

import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;

import bin.mt.plugin.api.editor.BaseTextEditorFloatingMenu;
import bin.mt.plugin.api.editor.TextEditor;
import bin.mt.plugin.api.drawable.MaterialIcons;
import bin.mt.plugin.api.ui.PluginUI;

/** 选中文字后浮动菜单里的「导入到消耗报表」 */
public class ReportFloatingMenu extends BaseTextEditorFloatingMenu {

    @NonNull
    @Override
    public String name() {
        return "导入到消耗报表";
    }

    @NonNull
    @Override
    public Drawable icon() {
        Drawable d = ReportLauncher.icon();
        return d != null ? d : MaterialIcons.get("description");
    }

    @Override
    public boolean checkVisible(@NonNull TextEditor editor) {
        return editor.hasTextSelected();
    }

    @Override
    public void onMenuClick(@NonNull PluginUI pluginUI, @NonNull TextEditor editor) {
        PluginContextHolder.set(pluginUI.getContext());
        ReportLauncher.importText(pluginUI, editor, true);
    }
}
