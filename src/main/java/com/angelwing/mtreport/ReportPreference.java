package com.angelwing.mtreport;

import bin.mt.plugin.api.PluginContext;
import bin.mt.plugin.api.PluginPreference;

/** 插件设置：配置工艺分基准等，写入 SharedPreferences，页面通过 bridge 读取 */
public class ReportPreference implements PluginPreference {

    @Override
    public void onBuild(PluginContext context, Builder builder) {
        builder.title("生产消耗报表设置")
                .subtitle("复刻自生产消耗报表 App");
        builder.addHeader("统计");
        builder.addInput("工艺分基准", "processBaseScore")
                .hint("默认 40")
                .valueAsSummary();
        builder.addInput("用水标准", "waterStandard")
                .hint("默认 0，0 表示不校验")
                .valueAsSummary();
        builder.addHeader("数据");
        builder.addText("导出数据")
                .summary("把报表数据 JSON 复制到剪贴板")
                .onClick(v -> {
                    String d = DataIo.readData(context);
                    context.setClipboardText(d.isEmpty() ? "{}" : d);
                    context.showToast("已复制到剪贴板");
                });
        builder.addHeader("关于");
        builder.addText("打开报表").summary("启动报表首页")
                .onClick(v -> ReportLauncher.open(context, "index.html", null));
    }
}
