package com.angelwing.mtreport;

import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;

import bin.mt.plugin.api.PluginContext;
import bin.mt.plugin.api.drawable.MaterialIcons;
import bin.mt.plugin.api.editor.TextEditor;
import bin.mt.plugin.api.ui.PluginUI;

/**
 * 公共入口逻辑：把 assets/report 下的网页释放到插件私有目录，并用 MT 内置浏览器打开。
 * 注意：API 签名以官方 mt-plugin-v3-demo 为准
 * （bin.mt.plugin.api.editor.* / bin.mt.plugin.api.ui.PluginUI / context.getAssetsAsStream / openBuiltinBrowser(String,boolean)）
 */
final class ReportLauncher {

    static final String ASSET_DIR = "report";
    static final String ENTRY = "index.html";

    private ReportLauncher() {
    }

    static PluginContext ctx() {
        return PluginContextHolder.get();
    }

    /** 打开报表主页 */
    static void open(@NonNull PluginUI pluginUI) {
        try {
            String path = AssetInstaller.ensureInstalled(ctx(), ASSET_DIR);
            String url = path.endsWith("/") ? path + ENTRY : path + "/" + ENTRY;
            ctx().openBuiltinBrowser(url, false);
        } catch (Exception e) {
            pluginUI.showToast("打开报表失败：" + e);
        }
    }

    /** 导入剪贴板/编辑器文本中的数据（JSON 或 data.js） */
    static void importText(@NonNull PluginUI pluginUI, @NonNull TextEditor editor, boolean clear) {
        int s = editor.getSelectionStart();
        int e = editor.getSelectionEnd();
        String text = editor.subText(s, e);
        if (text == null || text.trim().isEmpty()) {
            pluginUI.showToast("请先选中要导入的 JSON / data.js 文本");
            return;
        }
        try {
            String json = DataIo.normalizeToJson(text);
            DataIo.saveImport(ctx(), json);
            if (clear && s != e) {
                editor.replaceText(s, e, "");
            }
            pluginUI.showToast("已导入报表数据，打开报表查看");
        } catch (Exception ex) {
            pluginUI.showToast("导入失败：" + ex.getMessage());
        }
    }

    static Drawable icon() {
        try {
            return MaterialIcons.get("description");
        } catch (Throwable t) {
            return null;
        }
    }
}
