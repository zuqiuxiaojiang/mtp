package com.angelwing.mtreport;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

import bin.mt.plugin.api.PluginContext;

/** 导入数据的落盘：保存在插件私有目录，避免 file:// 下 localStorage 被清理导致丢数据 */
final class DataIo {

    private static final String DIR = "data";
    private static final String IMPORT_FILE = "import.json";

    private DataIo() {
    }

    /** 把选中文本规整成 JSON（支持 data.js 形式的 window.xxx = {...}） */
    @NonNull
    static String normalizeToJson(@NonNull String text) {
        String t = text.trim();
        if (t.startsWith("\uFEFF")) {
            t = t.substring(1);
        }
        // 去掉 JS 赋值前缀：window.DATA = / const xxx = / var xxx =
        int brace = t.indexOf('{');
        int bracket = t.indexOf('[');
        int cut = -1;
        if (brace >= 0 && (bracket < 0 || brace < bracket)) {
            cut = brace;
        } else if (bracket >= 0) {
            cut = bracket;
        }
        if (cut > 0) {
            String head = t.substring(0, cut);
            if (head.contains("=") && !head.trim().startsWith("//")) {
                t = t.substring(cut);
            }
        }
        String j = t;
        int bal = 0;
        boolean q = false, q2 = false, esc = false;
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (esc) { esc = false; continue; }
            if (c == 0x5c) { esc = true; continue; }
            if (c == 0x27 && !q2) { q = !q; }
            else if (c == 0x22 && !q) { q2 = !q2; }
            else if (!q && !q2) {
                if (c == 0x7b || c == 0x5b) bal++;
                else if (c == 0x7d || c == 0x5d) bal--;
            }
        }
        if(bal!=0 || j.trim().isEmpty()) throw new IllegalArgumentException("\u65e0\u6548\u7684 JSON/data.js \u5185\u5bb9");
        // 去掉结尾分号
        while (t.length() > 1 && (t.endsWith(";") || t.endsWith("\n") || t.endsWith("\r"))) {
            t = t.substring(0, t.length() - 1).trim();
        }
        return t;
    }

    static void saveImport(@Nullable PluginContext ctx, @NonNull String json) throws Exception {
        if (ctx == null) throw new IllegalStateException("context 为空");
        File dir = new File(ctx.getFilesDir(), DIR);
        if (!dir.exists() && !dir.mkdirs()) throw new IllegalStateException("无法创建数据目录");
        FileOutputStream os = new FileOutputStream(new File(dir, IMPORT_FILE));
        os.write(json.getBytes("UTF-8"));
        os.close();
    }

    @NonNull
    static String loadImport(@Nullable PluginContext ctx) throws Exception {
        if (ctx == null) return "";
        File f = new File(new File(ctx.getFilesDir(), DIR), IMPORT_FILE);
        if (!f.isFile()) return "";
        FileInputStream in = new FileInputStream(f);
        byte[] b = new byte[(int) f.length()];
        int n = in.read(b);
        in.close();
        return n > 0 ? new String(b, 0, n, "UTF-8") : "";
    }

    static void clearImport(@Nullable PluginContext ctx) {
        try {
            if (ctx == null) return;
            File f = new File(new File(ctx.getFilesDir(), DIR), IMPORT_FILE);
            if (f.isFile()) f.delete();
        } catch (Throwable ignored) {
        }
    }
}
