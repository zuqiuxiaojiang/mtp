package com.a.prodreport;

import android.graphics.drawable.Drawable;
import androidx.annotation.Nullable;
import bin.mt.plugin.api.PluginUI;
import bin.mt.plugin.api.drawable.MaterialIcons;
import bin.mt.plugin.api.editor.BaseTextEditorToolMenu;
import bin.mt.plugin.api.editor.TextEditor;

public class ProdReportMenu extends BaseTextEditorToolMenu {

    @Override
    public String name() {
        return "生产消耗报表";
    }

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
    public boolean checkVisible(TextEditor textEditor) {
        return true;
    }

    @Override
    public void onMenuClick(PluginUI pluginUI, TextEditor textEditor) {
        pluginUI.getContext().openBuiltinBrowser(
                "file:///android_asset/webroot/index.html", true); // 三斜杠，禁止加 http:// 前缀
    }
}
