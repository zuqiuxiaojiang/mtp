package com.mtgit.plugin.entry;

import com.mtgit.plugin.core.CredHolder;
import com.mtgit.plugin.core.CredStore;
import com.mtgit.plugin.core.GitPlatforms;

import bin.mt.plugin.api.PluginContext;
import bin.mt.plugin.api.PluginUI;

/** 认证设置：HTTPS 令牌 / SSH 私钥，支持 GitHub、Gitee、GitLab、Gitea、Coding 及自定义 */
public final class GitEntryUI {
    private GitEntryUI() { }

    public static void showAuth(final PluginUI ui, final PluginContext ctx) {
        final CredHolder c = CredStore.get().load();
        String[] names = GitPlatforms.platformNames();
        final String[] keys = GitPlatforms.platformKeys();
        ui.buildDialog().setTitle("认证设置 · 平台")
                .setSingleChoiceItems(names, GitPlatforms.indexOf(c.platform), (d, w) -> {
                    c.platform = keys[w];
                    d.dismiss();
                    httpsForm(ui, c);
                })
                .setNeutralButton("SSH 私钥", (d, w) -> sshForm(ui, c))
                .setNegativeButton("关闭", null).show();
    }

    private static void httpsForm(final PluginUI ui, final CredHolder c) {
        Ui.input2(ui, "HTTPS 令牌 (" + c.platform + ")", new String[]{"用户名", "访问令牌(PAT)"},
                new String[]{c.username, c.token}, v -> {
            c.username = v[0].trim();
            c.token = v[1].trim();
            CredStore.get().save(c);
            ui.showToast("已保存 HTTPS 凭据");
            ui.getContext().openBrowser(GitPlatforms.tokenUrl(c.platform));
        });
    }

    private static void sshForm(final PluginUI ui, final CredHolder c) {
        Ui.input2(ui, "SSH 私钥", new String[]{"私钥路径(/sdcard/...)", "口令(无则留空)"},
                new String[]{c.keyPath, c.passphrase}, v -> {
            c.keyPath = v[0].trim();
            c.passphrase = v[1];
            CredStore.get().save(c);
            ui.showToast("已保存 SSH 配置");
        });
    }
}
