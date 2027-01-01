package com.a.prodreport;

import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import bin.mt.plugin.api.PluginContext;
import bin.mt.plugin.api.preference.PluginPreference;
import bin.mt.plugin.api.ui.PluginUI;

/**
 * 生产消耗报表 —— 原生录入页（MT 插件设置页）
 *
 * 说明：
 *  本页完全使用 MT 原生 Preference 控件（addList / addInput / addText），
 *  不经过 WebView，因此不存在“中文 id / 同步 XHR / 按钮绑定中断”等网页兼容问题。
 *  录入的数据写入<插件目录>/report-data.json，与网页端 bridge.js、LocalHttpServer
 *  使用同一份文件、同一套字段名，两端互通。
 *
 *  字段（与 bridge.js FIELDS 严格一致）：
 *    日期 / 班组 / 类型 / 蒸汽消耗 / 糖浆加量 / 水消耗 / 电消耗 / 水分
 */
public class ProdReportSettings implements PluginPreference {

    // ── 偏好键 ──
    static final String K_TEAM = "in_team";
    static final String K_TYPE = "in_type";
    static final String K_Y = "in_y";
    static final String K_M = "in_m";
    static final String K_D = "in_d";
    static final String K_STEAM = "in_steam";
    static final String K_SYRUP = "in_syrup";
    static final String K_WATER = "in_water";
    static final String K_ELEC = "in_elec";
    static final String K_MOIST = "in_moist";

    private static final String[] TEAMS = {"甲班", "乙班", "丙班", "丁班"};
    private static final String[] TYPES = {"正常班", "检维修"};
    private static final int YEAR_SPAN = 3; // 前后各 N 年

    @Override
    public void onBuild(PluginContext context, Builder builder) {
        builder.title("生产消耗报表");
        builder.subtitle("新增一条消耗记录");

        final Calendar cal = Calendar.getInstance();
        final int curY = cal.get(Calendar.YEAR);
        final int curM = cal.get(Calendar.MONTH) + 1;
        final int curD = cal.get(Calendar.DAY_OF_MONTH);

        // ── 日期（年月日三个下拉，可补录历史日期）──
        builder.addHeader("日期");
        builder.addList("年", K_Y).defaultValue(String.valueOf(curY));
        builder.addList("月", K_M).defaultValue(pad(curM));
        builder.addList("日", K_D).defaultValue(pad(curD));

        // ── 班组 / 类型 ──
        builder.addHeader("班组与类型");
        builder.addList("班组", K_TEAM).defaultValue(TEAMS[0]);
        builder.addList("类型", K_TYPE).defaultValue(TYPES[0]);

        // ── 消耗数据 ──
        builder.addHeader("消耗数据");
        builder.addInput("蒸汽消耗", K_STEAM).hint("可留空").valueAsSummary();
        builder.addInput("糖浆加量", K_SYRUP).hint("可留空").valueAsSummary();
        builder.addInput("水消耗", K_WATER).hint("可留空").valueAsSummary();
        builder.addInput("电消耗", K_ELEC).hint("可留空").valueAsSummary();
        builder.addInput("水分", K_MOIST).hint("可留空").valueAsSummary();

        // ── 保存（自定义点击，点一下才写一条，不误存）──
        builder.addHeader("操作");
        builder.addText("保存本条记录", "act_save")
                .summary("点击后写入当前填写的内容")
                .onClick(new PluginPreference.OnTextItemClickListener() {
                    @Override
                    public void onClick(PluginUI pluginUI, Text item) {
                        doSave(context, pluginUI, item, curY);
                    }
                });

        // 填充年月日下拉（在 Screen 建好后才能取到 List 项并 addItem）
        builder.onCreated(new PluginPreference.OnPreferenceScreenCreatedListener() {
            @Override
            public void onCreated(PluginUI pluginUI, PreferenceScreen screen) {
                try {
                    fillList(screen, K_Y, buildYears(curY), String.valueOf(curY));
                    fillList(screen, K_M, buildMonths(), pad(curM));
                    fillList(screen, K_D, buildDays(curY, curM), pad(curD));
                    fillList(screen, K_TEAM, TEAMS, TEAMS[0]);
                    fillList(screen, K_TYPE, TYPES, TYPES[0]);
                } catch (Throwable ignored) {
                    // 填充失败不阻断页面显示，用户仍可手动输入
                }
            }
        });
    }

    // ────────────────── 保存 ──────────────────

    private void doSave(PluginContext context, PluginUI pluginUI, PluginPreference.Text item, int curY) {
        try {
            SharedPreferences sp = context.getPreferences();
            String y = get(sp, K_Y, String.valueOf(curY));
            String m = get(sp, K_M, "01");
            String d = get(sp, K_D, "01");
            String date = y + "-" + m + "-" + d;

            JSONObject row = new JSONObject();
            row.put("日期", date);
            row.put("班组", get(sp, K_TEAM, TEAMS[0]));
            row.put("类型", get(sp, K_TYPE, TYPES[0]));
            putNum(row, "蒸汽消耗", get(sp, K_STEAM, ""));
            putNum(row, "糖浆加量", get(sp, K_SYRUP, ""));
            putNum(row, "水消耗", get(sp, K_WATER, ""));
            putNum(row, "电消耗", get(sp, K_ELEC, ""));
            putNum(row, "水分", get(sp, K_MOIST, ""));

            File dataFile = dataFile(context);
            JSONArray arr = readArray(dataFile);
            arr.put(row);
            writeFile(dataFile, arr.toString(2));

            // 先更新 summary，再清空数字输入框（清空会再次触发 change）
            item.setSummary("已保存：" + date + " " + row.optString("班组") + "（共 " + arr.length() + " 条）");
            clearInputs(context, sp.edit());
            pluginUI.showToast("已保存：" + date);
        } catch (Throwable t) {
            try {
                item.setSummary("保存失败：" + t.getMessage());
                pluginUI.showToast("保存失败：" + t.getMessage());
            } catch (Throwable ignored) {
            }
        }
    }

    private void clearInputs(PluginContext context, SharedPreferences.Editor ed) {
        ed.remove(K_STEAM);
        ed.remove(K_SYRUP);
        ed.remove(K_WATER);
        ed.remove(K_ELEC);
        ed.remove(K_MOIST);
        ed.apply();
    }

    // ────────────────── 下拉数据 ──────────────────

    private static String[] buildYears(int curY) {
        List<String> l = new ArrayList<String>();
        for (int i = curY - YEAR_SPAN; i <= curY + YEAR_SPAN; i++) {
            l.add(String.valueOf(i));
        }
        return l.toArray(new String[0]);
    }

    private static String[] buildMonths() {
        String[] a = new String[12];
        for (int i = 1; i <= 12; i++) {
            a[i - 1] = pad(i);
        }
        return a;
    }

    private static String[] buildDays(int y, int m) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.YEAR, y);
        c.set(Calendar.MONTH, m - 1);
        c.set(Calendar.DAY_OF_MONTH, 1);
        int max = c.getActualMaximum(Calendar.DAY_OF_MONTH);
        String[] a = new String[max];
        for (int i = 1; i <= max; i++) {
            a[i - 1] = pad(i);
        }
        return a;
    }

    /** 给 List 项补 addItem（defaultValue 只设选中值，不生成可选项） */
    private void fillList(PreferenceScreen screen, String key, String[] vals, String def) {
        PluginPreference.List list = screen.requirePreference(key);
        if (list == null) return;
        for (int i = 0; i < vals.length; i++) {
            String v = vals[i];
            list.addItem(v, v);
        }
        list.defaultValue(def);
    }

    // ────────────────── 文件读写（与 LocalHttpServer 同一份数据） ──────────────────

    /**
     * 数据文件：与 LocalHttpServer 保持一致
     *  webroot 的父目录 = <filesDir>/report-data.json
     */
    private File dataFile(PluginContext context) {
        File webroot = new File(context.getFilesDir(), "webroot");
        File parent = webroot.getParentFile();
        return new File(parent != null ? parent : webroot, "report-data.json");
    }

    private JSONArray readArray(File f) {
        if (f == null || !f.exists() || f.length() <= 0) {
            return new JSONArray();
        }
        byte[] b = readBytes(f);
        if (b == null || b.length == 0) {
            return new JSONArray();
        }
        String s = new String(b, StandardCharsets.UTF_8).trim();
        if (s.isEmpty()) {
            return new JSONArray();
        }
        // 文件可能被网页端写成 { "rows": [...] } 或带 BOM
        if (s.charAt(0) == '\uFEFF') {
            s = s.substring(1).trim();
        }
        if (s.startsWith("{")) {
            try {
                JSONObject o = new JSONObject(s);
                if (o.has("rows")) {
                    return o.optJSONArray("rows");
                }
            } catch (Throwable ignored) {
            }
            return new JSONArray();
        }
        try {
            JSONArray a = new JSONArray(s);
            return a;
        } catch (Throwable e) {
            return new JSONArray();
        }
    }

    private static byte[] readBytes(File f) {
        java.io.RandomAccessFile raf = null;
        try {
            raf = new java.io.RandomAccessFile(f, "r");
            byte[] b = new byte[(int) raf.length()];
            raf.readFully(b);
            return b;
        } catch (Throwable t) {
            return null;
        } finally {
            if (raf != null) {
                try {
                    raf.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private void writeFile(File f, String content) {
        FileOutputStream fos = null;
        try {
            if (f.getParentFile() != null && !f.getParentFile().exists()) {
                f.getParentFile().mkdirs();
            }
            fos = new FileOutputStream(f, false);
            fos.write(content.getBytes(StandardCharsets.UTF_8));
            fos.flush();
        } catch (Throwable ignored) {
        } finally {
            if (fos != null) {
                try {
                    fos.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    // ────────────────── 小工具 ──────────────────

    private static void putNum(JSONObject o, String key, String raw) {
        if (raw == null) return;
        String s = raw.trim();
        if (s.isEmpty()) return;
        try {
            double d = Double.parseDouble(s);
            if (Math.floor(d) == d) {
                o.put(key, (long) d);
            } else {
                o.put(key, d);
            }
        } catch (Throwable t) {
            o.put(key, s);
        }
    }

    private static String get(SharedPreferences sp, String key, String def) {
        try {
            String v = sp.getString(key, def);
            return v == null ? def : v;
        } catch (Throwable t) {
            return def;
        }
    }

    private static String pad(int i) {
        return i < 10 ? "0" + i : String.valueOf(i);
    }

    /** 供“新增后回到报表页”判断数据是否变化（可选使用） */
    public static String nowStamp() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(new Date());
    }
}
