package com.angelwing.mtreport;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

import bin.mt.plugin.api.PluginContext;

/** 报表数据在插件私有目录的读写，以及从文本导入 */
public final class DataIo {

    private DataIo() {
    }

    public static File dataFile(PluginContext ctx) {
        return new File(ctx.getFilesDir(), "report-data.json");
    }

    public static String readData(PluginContext ctx) {
        try {
            File f = dataFile(ctx);
            if (!f.exists()) return "";
            FileInputStream in = new FileInputStream(f);
            byte[] b = new byte[(int) f.length()];
            int n = in.read(b);
            in.close();
            return new String(b, 0, Math.max(n, 0));
        } catch (Throwable t) {
            return "";
        }
    }

    public static void writeData(PluginContext ctx, String json) {
        try {
            FileOutputStream out = new FileOutputStream(dataFile(ctx));
            out.write(json.getBytes());
            out.close();
        } catch (Throwable t) {
            ctx.log(t);
        }
    }

    /** 支持 {"records":[...]}、[...]、或 window.REPORT_DATA = {...} */
    public static boolean importJson(PluginContext ctx, String text) {
        if (text == null) return false;
        String t = text.trim();
        int i = t.indexOf('{');
        if (i > 0) t = t.substring(i);
        if (t.endsWith(";")) t = t.substring(0, t.length() - 1).trim();
        try {
            JSONObject obj = new JSONObject(t);
            JSONArray arr = obj.optJSONArray("records");
            if (arr == null) arr = obj.optJSONArray("data");
            if (arr == null && obj.has("date")) {
                arr = new JSONArray();
                arr.put(obj);
            }
            if (arr == null) return false;
            JSONObject root = new JSONObject();
            root.put("records", arr);
            writeData(ctx, root.toString());
            return true;
        } catch (Throwable ignored) {
        }
        try {
            JSONArray arr = new JSONArray(t);
            JSONObject root = new JSONObject();
            root.put("records", arr);
            writeData(ctx, root.toString());
            return true;
        } catch (Throwable ignored) {
        }
        return false;
    }
}
