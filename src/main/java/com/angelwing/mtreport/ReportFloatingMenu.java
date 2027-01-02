package com.angelwing.mtreport;

import bin.mt.plugin.api.PluginUI;
import bin.mt.plugin.api.texteditor.BaseTextEditorFloatingMenu;
import bin.mt.plugin.api.texteditor.TextEditor;

/** 选中文本浮窗菜单：把选中的 JSON 记录导入报表 */
public class ReportFloatingMenu extends BaseTextEditorFloatingMenu {

    @Override
    public String name() {
        return "导入到消耗报表";
    }

    @Override
    public Drawable icon() {
        return null;
    }

    @Override
    public boolean checkVisible(TextEditor editor) {
        return editor.getSelectionStart() != editor.getSelectionEnd();
    }

    @Override
    public void onMenuClick(PluginUI pluginUI, TextEditor editor) {
        int s = editor.getSelectionStart(), e = editor.getSelectionEnd();
        boolean ok = DataIo.importJson(pluginUI.getContext(), editor.subText(s, e));
        pluginUI.showToast(ok ? "导入成功" : "未识别到记录数据");
    }
}
