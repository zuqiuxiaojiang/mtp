package com.angelwing.mtreport;

import org.json.JSONObject;

import bin.mt.plugin.api.PluginContext;
import bin.mt.plugin.api.PluginUI;
import bin.mt.plugin.api.texteditor.BaseTextEditorFunction;
import bin.mt.plugin.api.texteditor.TextEditor;

/** 编辑器底部快捷功能：把选中的 JSON 或 data.js 文本导入报表并打开 */
public class ReportFunction extends BaseTextEditorFunction {

    @Override
    public String name() {
        return "导入到生产消耗报表";
    }

    @Override
    public boolean supportEditTextView() {
        return true;
    }

    @Override
    public boolean supportRepeat() {
        return false;
    }

    @Override
    public void doFunction(PluginUI pluginUI, TextEditor editor, JSONObject data) {
        int s = editor.getSelectionStart();
        int e = editor.getSelectionEnd();
        if (s == e) { s = 0; e = editor.length(); }
        String text = editor.subText(s, e);
        PluginContext ctx = pluginUI.getContext();
        boolean ok = DataIo.importJson(ctx, text);
        pluginUI.showToast(ok ? "导入成功，正在打开报表" : "导入失败：未识别到记录数据");
        if (ok) ReportLauncher.open(ctx, "index.html", null);
    }
}
