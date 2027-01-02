package com.angelwing.mtreport;

import androidx.annotation.Nullable;

import bin.mt.plugin.api.PluginContext;

/**
 * 菜单/设置类由 MT 反射实例化，拿不到构造入参，
 * 因此在各入口回调里把 PluginUI 里的 context 缓存一份供工具类使用。
 */
final class PluginContextHolder {

    @Nullable
    private static PluginContext context;

    private PluginContextHolder() {
    }

    @Nullable
    static PluginContext get() {
        return context;
    }

    static void set(@Nullable PluginContext ctx) {
        if (ctx != null) {
            context = ctx;
        }
    }
}
