package com.a.prodreport;

import android.content.Context;

import bin.mt.plugin.api.editor.BaseTextEditorFunction;

/**
 * 生产消耗报表入口
 * 写法对齐已验证可安装的 V3 版：继承 BaseTextEditorFunction，
 * 直接用 file:///android_asset/webroot/index.html 打开，不复制文件、不拼路径。
 */
public class ProdReportMenu extends BaseTextEditorFunction {

    @Override
    public String name() {
        return "生产消耗报表";
    }

    @Override
    public boolean supportEditTextView() {
        return false;
    }

    @Override
    public boolean supportRepeat() {
        return false;
    }

    @Override
    public void doFunction(Context context) {
        openBuiltinBrowser("file:///android_asset/webroot/index.html", true);
    }
}
