package com.angelwing.mtreport;

import bin.mt.plugin.api.PluginContext;
import bin.mt.plugin.api.preference.PluginPreference;

/** MT → 设置 → 插件 → 生产消耗报表 */
public class ReportPreference implements PluginPreference {

    @Override
    public void onBuild(PluginContext context, Builder builder) {
        builder.title("生产消耗报表").subtitle("班组消耗记录 / 汇总统计 / 工艺分排名");

        builder.addText("打开报表").summary("用 MT 内置浏览器打开报表主页")
                .onClick((pluginUI, item) -> {
                    PluginContextHolder.set(pluginUI.getContext());
                    ReportLauncher.open(pluginUI);
                });

        builder.addHeader("参数配置");

        builder.addInput("工艺分基准", "key_base_process")
                .summary("用于计算工艺分的基准值")
                .hint("例如 100")
                .defaultValue("100");

        builder.addInput("日用水标准(吨)", "key_water_limit")
                .summary("超过该值标红提示，0 表示不限制")
                .hint("例如 0")
                .defaultValue("0");

        builder.addHeader("数据");

        builder.addText("复制当前数据到剪贴板")
                .summary("把已导入的报表数据复制出来，便于备份")
                .onClick((pluginUI, item) -> {
                    try {
                        String json = DataIo.loadImport(PluginContextHolder.get());
                        pluginUI.getContext().setClipboardText(json == null || json.isEmpty() ? "（暂无数据）" : json);
                        pluginUI.showToast("已复制");
                    } catch (Exception e) {
                        pluginUI.showToast("复制失败：" + e.getMessage());
                    }
                });

        builder.addText("清空已导入数据")
                .summary("只删除导入的数据副本，不影响报表里的历史记录")
                .onClick((pluginUI, item) -> {
                    try {
                        DataIo.clearImport(PluginContextHolder.get());
                        pluginUI.showToast("已清空");
                    } catch (Exception e) {
                        pluginUI.showToast("清空失败：" + e.getMessage());
                    }
                });
    }
}
