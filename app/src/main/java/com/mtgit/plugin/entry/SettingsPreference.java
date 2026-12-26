package com.mtgit.plugin.entry;

import bin.mt.plugin.api.PluginPreference;

/** 插件设置页（MT 设置 → 插件 → Git 工具） */
public class SettingsPreference extends PluginPreference {
    @Override
    public void onBuild(android.content.Context context, Builder builder) {
        builder.title("Git 工具设置");
        builder.addHeader("通用");
        builder.addSwitch("prune_on_fetch", "获取时自动清理失效分支引用 (fetch --prune)", true);
        builder.addSwitch("log_clipboard", "结果自动复制到剪贴板", false);
        builder.addHeader("认证");
        builder.addInput("auth", "认证设置", "在编辑器菜单 → Git → 认证设置 中配置令牌/SSH", "");
        builder.addHeader("关于");
        builder.addInput("about", "支持平台", "GitHub / Gitee / GitLab / Gitea / Coding / 自定义", "");
        builder.addInput("ver", "版本", "1.0.0（基于 JGit，纯 Java）", "");
    }
}
