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
 * 注意：MaterialIcons 的真实包名是 bin.mt.plugin.api.drawable（不是 bin.mt.plugin.api）
 * 方法为 MaterialIcons.get(String) / MaterialIcons.getOutlined(String)
 * 已对照 mt-api.jar 字节码核实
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
        try {
            Drawable d = MaterialIcons.get("code");
            return d != null ? d : new Drawable() {
                @Override public void draw(android.graphics.Canvas c) {}
                @Override public void setAlpha(int a) {}
                @Override public void setColorFilter(android.graphics.ColorFilter cf) {}
            };
        } catch (Throwable t) {
            return new Drawable() {
                @Override public void draw(android.graphics.Canvas c) {}
                @Override public void setAlpha(int a) {}
                @Override public void setColorFilter(android.graphics.ColorFilter cf) {}
            };
        }
    }

    @Override
    public boolean checkVisible(@NonNull TextEditor editor) {
        return true;
    }

    @Override
    public void onMenuClick(@NonNull PluginUI pluginUI, @NonNull TextEditor editor) {
        pluginUI.getContext().openBuiltinBrowser("file:///android_asset/webroot/index.html", true);
    }
}
