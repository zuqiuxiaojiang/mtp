package com.a.prodreport;

import android.graphics.drawable.Drawable;

import androidx.annotation.Nullable;

import java.io.Closeable;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Calendar;

import bin.mt.plugin.api.PluginContext;
import bin.mt.plugin.api.drawable.MaterialIcons;
import bin.mt.plugin.api.editor.BaseTextEditorToolMenu;
import bin.mt.plugin.api.editor.TextEditor;
import bin.mt.plugin.api.preference.PluginPreference;
import bin.mt.plugin.api.preference.PluginPreference.OnPreferenceChangeListener;
import bin.mt.plugin.api.preference.PluginPreference.PreferenceItem;
import bin.mt.plugin.api.ui.PluginUI;

public class ProdReportMenu extends BaseTextEditorToolMenu implements PluginPreference {

    private static final String ASSET_DIR = "webroot";
    private static final String[] FILES = {
            "index.html", "editor.html", "bridge.js", "config.js", "data.js", "styles.css"
    };

    private LocalHttpServer server;

    // ===== 原生录入设置页 =====
    @Override
    public void onBuild(PluginContext context, Builder builder) {
        try {
            builder.title("新增生产记录");
            builder.subtitle("原生表单录入，保存后写入 report-data.json");

            Calendar cal = Calendar.getInstance();
            int cy = cal.get(Calendar.YEAR), cm = cal.get(Calendar.MONTH) + 1, cd = cal.get(Calendar.DAY_OF_MONTH);

            // 班组
            List listTeam = builder.addList("班组", "in_team");
            listTeam.addItem("甲班", "甲班");
            listTeam.addItem("乙班", "乙班");
            listTeam.addItem("丙班", "丙班");
            listTeam.addItem("丁班", "丁班");
            listTeam.defaultValue("甲班");
            // 类型
            List listType = builder.addList("类型", "in_type");
            listType.addItem("正常班", "正常班");
            listType.addItem("检维修", "检维修");
            listType.defaultValue("正常班");
            // 年
            List listY = builder.addList("年", "in_y");
            for (int y = cy - 2; y <= cy + 1; y++) listY.addItem(String.valueOf(y), String.valueOf(y));
            listY.defaultValue(String.valueOf(cy));
            // 月
            List listM = builder.addList("月", "in_m");
            for (int mo = 1; mo <= 12; mo++) listM.addItem(String.valueOf(mo), String.valueOf(mo));
            listM.defaultValue(String.valueOf(cm));
            // 日
            List listD = builder.addList("日", "in_d");
            for (int d = 1; d <= 31; d++) listD.addItem(String.valueOf(d), String.valueOf(d));
            listD.defaultValue(String.valueOf(cd));

            // 五个数字输入
            builder.addInput("蒸汽消耗", "in_steam").inputType(2 /*TYPE_CLASS_NUMBER*/).defaultValue("0").valueAsSummary();
            builder.addInput("糖浆加量", "in_syrup").inputType(2).defaultValue("0").valueAsSummary();
            builder.addInput("水消耗", "in_water").inputType(2).defaultValue("0").valueAsSummary();
            builder.addInput("电消耗", "in_elec").inputType(2).defaultValue("0").valueAsSummary();
            builder.addInput("水分", "in_moist").inputType(2).defaultValue("0").valueAsSummary();

            // 保存按钮
            builder.addText("保存本条记录", "act_save").summary("点击把当前表单写入记录");

            // 变化监听：MT 会把每项值写入 SharedPreferences；点保存按钮时拼装落盘
            builder.onPreferenceChange(new OnPreferenceChangeListener() {
                @Override
                public void onChange(PluginUI ui, PreferenceItem item, Object value) {
                    try {
                        String key = item.getKey();
                        if ("act_save".equals(key)) {
                            saveRecord(ui);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            });
        } catch (Throwable t) {
            // 设置页构建失败不影响插件主功能
        }
    }

    /** 从 SharedPreferences 收集表单值，追加一条到 report-data.json */
    private void saveRecord(PluginUI ui) {
        try {
            PluginContext ctx = ui.getContext();
            String team = getPref(ctx, "in_team", "甲班");
            String type = getPref(ctx, "in_type", "正常班");
            String y = getPref(ctx, "in_y", "");
            String m = pad2(getPref(ctx, "in_m", ""));
            String d = pad2(getPref(ctx, "in_d", ""));
            String date = y + "-" + m + "-" + d;
            String steam = getPref(ctx, "in_steam", "0");
            String syrup = getPref(ctx, "in_syrup", "0");
            String water = getPref(ctx, "in_water", "0");
            String elec = getPref(ctx, "in_elec", "0");
            String moist = getPref(ctx, "in_moist", "0");

            File dir = ctx.getFilesDir();
            File store = new File(dir, "report-data.json");
            StringBuilder sb = new StringBuilder();
            if (store.exists()) {
                java.io.BufferedReader br = new java.io.BufferedReader(new java.io.FileReader(store));
                String line; while ((line = br.readLine()) != null) sb.append(line);
                br.close();
            }
            String arr = sb.toString().trim();
            if (arr.isEmpty() || !arr.startsWith("[")) arr = "[]";
            String record = "{\"日期\":\"" + date + "\",\"班组\":\"" + team + "\",\"类型\":\"" + type
                    + "\",\"蒸汽消耗\":" + num(steam) + ",\"糖浆加量\":" + num(syrup)
                    + ",\"水消耗\":" + num(water) + ",\"电消耗\":" + num(elec)
                    + ",\"水分\":" + num(moist) + "}";
            String newArr;
            if (arr.length() <= 2) newArr = "[" + record + "]";
            else newArr = arr.substring(0, arr.length() - 1) + "," + record + "]";
            java.io.FileWriter fw = new java.io.FileWriter(store);
            fw.write(newArr); fw.close();
            android.widget.Toast.makeText(ctx, "已保存：" + date + " " + team, android.widget.Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }

    private static String pad2(String s) { try { int v = Integer.parseInt(s); return v < 10 ? "0" + v : s; } catch (Throwable t) { return s; } }
    private static String num(String s) { try { return String.valueOf(Double.parseDouble(s)); } catch (Throwable t) { return "0"; } }

    private static String getPref(PluginContext ctx, String key, String def) {
        try {
            android.content.SharedPreferences sp = ctx.getSharedPreferences("prodreport_pref", 0);
            return sp.getString(key, def);
        } catch (Throwable t) { return def; }
    }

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
        PluginContext ctx = pluginUI.getContext();
        try {
            File webroot = new File(ctx.getFilesDir(), ASSET_DIR);
            releaseAssets(ctx, webroot);
            ensureServer(webroot);
            String url = "http://127.0.0.1:" + server.getPort() + "/index.html";
            ctx.openBuiltinBrowser(url, true);
        } catch (Throwable t) {
            // 兜底：本地服务异常时退回 android_asset（可能被补 http，但总比崩溃好）
            ctx.openBuiltinBrowser("file:///android_asset/" + ASSET_DIR + "/index.html", true);
        }
    }

    private synchronized void ensureServer(File webroot) throws Exception {
        if (server != null) return;
        LocalHttpServer s = new LocalHttpServer(webroot);
        s.start();
        server = s;
    }

    private static void releaseAssets(PluginContext ctx, File dir) {
        if (!dir.exists() && !dir.mkdirs()) return;
        for (String f : FILES) {
            File out = new File(dir, f);
            if (out.exists() && out.length() > 0) continue;
            InputStream in = null;
            OutputStream os = null;
            try {
                in = ctx.getAssetsAsStream(ASSET_DIR + "/" + f);
                if (in == null) continue;
                os = new FileOutputStream(out);
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) {
                    os.write(buf, 0, n);
                }
            } catch (Throwable ignored) {
                // 单个文件失败不阻断
            } finally {
                closeQuietly(in);
                closeQuietly(os);
            }
        }
    }

    private static void closeQuietly(Closeable c) {
        if (c != null) { try { c.close(); } catch (Throwable ignored) {} }
    }
}
