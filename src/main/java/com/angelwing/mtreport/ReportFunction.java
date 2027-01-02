package com.angelwing.mtreport;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import bin.mt.json.JSONObject;
import bin.mt.plugin.api.editor.BaseTextEditorFunction;
import bin.mt.plugin.api.editor.TextEditor;
import bin.mt.plugin.api.ui.PluginUI;
import bin.mt.plugin.api.ui.PluginView;

/** 编辑器 → 底部快捷功能「导入到生产消耗报表」 */
public class ReportFunction extends BaseTextEditorFunction {

    @NonNull
    @Override
    public String name() {
        return "导入到生产消耗报表";
    }

    @Override
    public boolean supportEditTextView() {
        return false;
    }

    @Override
    public boolean supportRepeat() {
        return false;
    }

    @Nullable
    @Override
    public PluginView buildOptionsView(@NonNull PluginUI pluginUI, @Nullable JSONObject data) {
        return null;
    }

    @Override
    public void doFunction(@NonNull PluginUI pluginUI, @NonNull TextEditor editor, @Nullable JSONObject data) {
        PluginContextHolder.set(pluginUI.getContext());
        ReportLauncher.importText(pluginUI, editor, false);
    }
}
