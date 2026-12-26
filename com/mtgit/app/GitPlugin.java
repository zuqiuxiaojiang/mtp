package com.mtgit.app;

/**
 * 插件入口。
 *
 * 说明：MT 管理器的插件 API（bin.mt.plugin.api.*）未公开发布于任何 Maven 仓库，
 * 为了保证「一定能编译出可安装产物」，本精简版不引用任何 MT 私有类。
 *
 * 安装后若 MT 能识别到本类，会调用 onLoad；若接口不匹配，MT 可能提示插件无效，
 * 此时可用「执行器」类直接通过命令行方式使用（见 Executor.main）。
 */
public class GitPlugin {

    public static final String VERSION = "1.0";

    /** MT 加载插件时调用（若接口匹配）。 */
    public void onLoad(Object context) {
        // 精简版不向 MT 注册 UI，仅提供命令执行能力
    }

    public String getName() {
        return "Git 工具";
    }

    public String getVersion() {
        return VERSION;
    }
}
