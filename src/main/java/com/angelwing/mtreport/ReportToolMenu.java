package com.angelwing.mtreport;

import bin.mt.plugin.api.PluginUI;
import bin.mt.plugin.api.texteditor.BaseTextEditorToolMenu;
import bin.mt.plugin.api.texteditor.TextEditor;

/** 编辑器「工具」菜单：打开报表 */
public class ReportToolMenu extends BaseTextEditorToolMenu {

    @Override
    public String name() {
        return "生产消耗报表";
    }

    @Override
    public Drawable icon() {
        return null;
    }

    @Override
    public boolean checkVisible(TextEditor editor) {
        return true;
    }

    @Override
    public void onMenuClick(PluginUI pluginUI, TextEditor editor) {
        ReportLauncher.open(pluginUI.getContext(), "index.html", null);
    }
}
