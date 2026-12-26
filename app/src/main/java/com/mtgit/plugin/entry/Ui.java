package com.mtgit.plugin.entry;

import bin.mt.plugin.api.PluginContext;
import bin.mt.plugin.api.PluginUI;
import bin.mt.plugin.api.ui.PluginDialog;
import bin.mt.plugin.api.ui.PluginEditText;
import bin.mt.plugin.api.ui.PluginView;

public final class Ui {
    private Ui() { }

    public static void msg(PluginUI ui, String text) {
        ui.buildDialog().setTitle("Git").setMessage(text)
                .setPositiveButton("确定", null).show();
    }

    public static void input(PluginUI ui, String title, String hint, String init, OnInput ok) {
        PluginView v = ui.buildVerticalLayout()
                .addEditText("t").hint(hint == null ? "" : hint).text(init == null ? "" : init).parent();
        ui.buildDialog().setTitle(title).setView(v)
                .setPositiveButton("确定", (d, w) -> ok.ok(text(v, "t")))
                .setNegativeButton("取消", null).show();
    }

    public static void input2(PluginUI ui, String title, String[] hints, String[] inits, OnInputs ok) {
        PluginView v = ui.buildVerticalLayout();
        for (int i = 0; i < hints.length; i++) {
            v.addEditText("t" + i).hint(hints[i]).text(inits == null ? "" : inits[i]);
        }
        PluginView root = v.parent();
        PluginDialog.Builder b = ui.buildDialog().setTitle(title).setView(root)
                .setPositiveButton("确定", (d, w) -> {
                    String[] out = new String[hints.length];
                    for (int i = 0; i < hints.length; i++) out[i] = text(root, "t" + i);
                    ok.ok(out);
                });
        if (hints.length > 0 && "提交信息".equals(hints[1])) {
            b.setNeutralButton("粘贴剪贴板", (d, w) -> {
                String c = ui.getContext() == null ? null : ui.getContext().getClipboardText();
                if (c != null) setText(root, "t1", c);
            });
        }
        b.setNegativeButton("取消", null).show();
    }

    private static String text(PluginView root, String id) {
        try {
            PluginEditText et = root.requireViewById(id);
            return et.getText().toString();
        } catch (Throwable t) {
            return "";
        }
    }

    private static void setText(PluginView root, String id, String s) {
        try {
            root.<PluginEditText>requireViewById(id).setText(s);
        } catch (Throwable ignored) { }
    }

    public static void confirm(PluginUI ui, String title, String msg, Runnable ok) {
        ui.buildDialog().setTitle(title).setMessage(msg)
                .setPositiveButton("确定", (d, w) -> ok.run()).setNegativeButton("取消", null).show();
    }

    public interface OnInput { void ok(String value); }

    public interface OnInputs { void ok(String[] values); }
}
