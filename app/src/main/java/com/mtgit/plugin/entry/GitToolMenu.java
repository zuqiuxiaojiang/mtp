package com.mtgit.plugin.entry;

import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;

import com.mtgit.plugin.core.CollabCommands;
import com.mtgit.plugin.core.GitEngine;
import com.mtgit.plugin.core.HistoryCommands;
import com.mtgit.plugin.core.SyncCommands;

import bin.mt.plugin.api.PluginUI;
import bin.mt.plugin.api.texteditor.BaseTextEditorToolMenu;
import bin.mt.plugin.api.texteditor.TextEditor;
import bin.mt.plugin.api.ui.MaterialIcons;
import bin.mt.plugin.api.ui.PluginMenu;
import bin.mt.plugin.api.ui.PluginMenuItem;
import bin.mt.plugin.api.ui.PluginPopupMenu;

/** 入口：文本编辑器顶部工具栏 →「编辑」分组 → Git */
public class GitToolMenu extends BaseTextEditorToolMenu {
    private TextEditor editor;

    @Override
    public String name() {
        return "Git";
    }

    @Override
    public Drawable icon() {
        try {
            return MaterialIcons.get("code");
        } catch (Throwable t) {
            return null;
        }
    }

    @Override
    public boolean checkVisible(TextEditor editor) {
        return true;
    }

    @Override
    public void onMenuClick(PluginUI pluginUI, TextEditor editor) {
        this.editor = editor;
        String path = editor.getFilePath();
        if (path == null || path.isEmpty()) {
            Ui.msg(pluginUI, "请先打开仓库内的文件，本插件需要文件路径来定位仓库");
            return;
        }
        String root = GitEngine.get().findRoot(path);
        if (root == null) {
            notRepo(pluginUI, path);
            return;
        }
        showMainMenu(pluginUI, root);
    }

    private void notRepo(PluginUI ui, final String path) {
        ui.buildDialog().setTitle("不是 Git 仓库")
                .setMessage("未在当前文件目录及父目录找到 .git\n" + path)
                .setPositiveButton("克隆仓库", (d, w) -> clone(ui, path))
                .setNeutralButton("在此初始化", (d, w) -> busy(ui, () ->
                        GitEngine.get().init(path) ? "已初始化仓库" : "初始化失败"))
                .setNegativeButton("取消", null).show();
    }

    private void showMainMenu(PluginUI ui, final String root) {
        PluginPopupMenu popup = ui.createPopupMenu(null);
        PluginMenu m = popup.getMenu();
        m.add("status", "查看状态");
        m.add("pull", "拉取 (pull)");
        m.add("push", "推送 (push)");
        m.add("commit", "提交 (add+commit)");
        m.add("fetch", "获取 (fetch --prune)");
        PluginMenu br = m.addSubMenu("分支", "分支管理");
        br.add("br_list", "列出分支");
        br.add("br_new", "创建并切换分支");
        br.add("br_checkout", "切换分支");
        br.add("br_del", "删除分支");
        br.add("br_merge", "合并分支");
        PluginMenu st = m.addSubMenu("stash", "暂存(stash)");
        st.add("st_push", "暂存当前改动");
        st.add("st_list", "暂存列表");
        st.add("st_pop", "恢复暂存");
        PluginMenu tg = m.addSubMenu("tag", "标签(tag)");
        tg.add("tag_list", "列出标签");
        tg.add("tag_new", "创建标签");
        tg.add("tag_del", "删除标签");
        PluginMenu rm = m.addSubMenu("remote", "远程管理");
        rm.add("rm_list", "查看远程");
        rm.add("rm_add", "添加远程");
        rm.add("rm_url", "修改远程URL");
        rm.add("rm_del", "删除远程");
        PluginMenu hi = m.addSubMenu("history", "历史与回溯");
        hi.add("h_log", "提交日志");
        hi.add("h_diff", "当前文件差异");
        hi.add("h_blame", "当前文件逐行追溯");
        hi.add("h_show", "查看某次提交");
        hi.add("h_restore", "恢复当前文件到此版本");
        hi.add("h_reset", "重置 HEAD(reset)");
        hi.add("h_revert", "反做提交(revert)");
        PluginMenu av = m.addSubMenu("adv", "高级操作");
        av.add("av_cherry", "挑选提交(cherry-pick)");
        av.add("av_rebase", "变基(rebase)");
        av.add("av_clean", "清理未跟踪文件");
        av.add("av_clone", "克隆仓库");
        av.add("av_init", "初始化仓库");
        m.add("auth", "认证设置");
        m.add("repo", "仓库: " + root);
        popup.setOnMenuItemClickListener(item -> {
            handle(ui, root, item.getItemId());
            return true;
        });
        popup.show();
    }

    private void handle(PluginUI ui, final String root, String id) {
        final String rel = rel(root, editor == null ? null : editor.getFilePath());
        switch (id) {
            case "status": busy(ui, () -> SyncCommands.status(root)); break;
            case "pull": busy(ui, "拉取中…", () -> SyncCommands.pull(root)); break;
            case "push": busy(ui, "推送中…", () -> SyncCommands.push(root)); break;
            case "fetch": busy(ui, "获取中…", () -> SyncCommands.fetch(root, true)); break;
            case "commit": commitFlow(ui, root); break;
            case "br_list": busy(ui, () -> SyncCommands.listBranches(root)); break;
            case "br_new": input(ui, "创建并切换分支", "分支名", "", v -> busy(ui, () -> SyncCommands.createBranch(root, v))); break;
            case "br_checkout": input(ui, "切换分支", "分支名或提交", "", v -> busy(ui, () -> SyncCommands.checkout(root, v))); break;
            case "br_del": input(ui, "删除分支", "分支名", "", v -> busy(ui, () -> SyncCommands.deleteBranch(root, v))); break;
            case "br_merge": input(ui, "合并分支", "分支名", "", v -> busy(ui, () -> SyncCommands.merge(root, v))); break;
            case "st_push": input(ui, "暂存改动", "说明(可空)", "", v -> busy(ui, () -> CollabCommands.stashPush(root, v))); break;
            case "st_list": busy(ui, () -> CollabCommands.stashList(root)); break;
            case "st_pop": input(ui, "恢复暂存", "索引 stash@{n}", "0", v -> busy(ui, () -> CollabCommands.stashPop(root, Integer.parseInt(v.trim())))); break;
            case "tag_list": busy(ui, () -> CollabCommands.listTags(root)); break;
            case "tag_new": input(ui, "创建标签", "标签名", "", v -> busy(ui, () -> CollabCommands.createTag(root, v))); break;
            case "tag_del": input(ui, "删除标签", "标签名", "", v -> busy(ui, () -> CollabCommands.deleteTag(root, v))); break;
            case "rm_list": busy(ui, () -> CollabCommands.listRemotes(root)); break;
            case "rm_add": Ui.input2(ui, "添加远程", new String[]{"名称", "地址"}, new String[]{"origin", "https://gitee.com/owner/repo.git"},
                    v -> busy(ui, () -> CollabCommands.addRemote(root, v[0], v[1]))); break;
            case "rm_url": Ui.input2(ui, "修改远程URL", new String[]{"名称", "新地址"}, new String[]{"origin", ""},
                    v -> busy(ui, () -> CollabCommands.setRemoteUrl(root, v[0], v[1]))); break;
            case "rm_del": input(ui, "删除远程", "名称", "origin", v -> busy(ui, () -> CollabCommands.removeRemote(root, v))); break;
            case "h_log": busy(ui, () -> HistoryCommands.log(root, 30, rel)); break;
            case "h_diff": busy(ui, () -> HistoryCommands.diff(root, rel)); break;
            case "h_blame": busy(ui, () -> HistoryCommands.blame(root, rel)); break;
            case "h_show": input(ui, "查看提交", "提交哈希(空=HEAD)", "", v -> busy(ui, () -> HistoryCommands.show(root, v))); break;
            case "h_restore": input(ui, "恢复当前文件", "版本(commit/HEAD~1)", "HEAD",
                    v -> busy(ui, () -> SyncCommands.checkoutFile(root, v, rel == null ? "." : rel))); break;
            case "h_reset": resetFlow(ui, root); break;
            case "h_revert": input(ui, "反做提交(revert)", "提交哈希", "", v -> busy(ui, () -> HistoryCommands.revert(root, v))); break;
            case "av_cherry": input(ui, "挑选提交", "提交哈希", "", v -> busy(ui, () -> CollabCommands.cherryPick(root, v))); break;
            case "av_rebase": input(ui, "变基(rebase)", "目标分支", "", v -> busy(ui, () -> CollabCommands.rebase(root, v))); break;
            case "av_clean": Ui.confirm(ui, "清理未跟踪文件", "将删除所有未跟踪文件（不删 .gitignore 忽略的），确定？",
                    () -> busy(ui, () -> GitEngine.get().clean(root) ? "已清理未跟踪文件" : "清理失败")); break;
            case "av_clone": clone(ui, root); break;
            case "av_init": busy(ui, () -> GitEngine.get().init(root) ? "已初始化" : "初始化失败"); break;
            case "auth": GitEntryUI.showAuth(ui, getContext()); break;
            default: break;
        }
    }

    private void commitFlow(final PluginUI ui, final String root) {
        Ui.input2(ui, "提交", new String[]{"文件 patterns(空=全部)", "提交信息"}, new String[]{".", ""}, v -> {
            final String p = v[0].trim();
            busy(ui, "提交中…", () -> {
                String a = (p.isEmpty() || p.equals("."))
                        ? SyncCommands.add(root, null, true)
                        : SyncCommands.add(root, SyncCommands.asList(p.split("[\\s,，]+")), false);
                return a + "\n" + SyncCommands.commit(root, v[1]);
            });
        });
    }

    private void resetFlow(final PluginUI ui, final String root) {
        final String[] modes = {"SOFT", "MIXED", "HARD"};
        ui.buildDialog().setTitle("重置 HEAD").setItems(modes, (d, which) -> {
            final int w = which;
            input(ui, modes[w], "目标(如 HEAD~1)", "HEAD~1", v -> {
                Runnable go = () -> busy(ui, () -> HistoryCommands.reset(root, v, modes[w]));
                if (w == 2) Ui.confirm(ui, "HARD 重置", "将丢弃所有本地改动，确定？", go);
                else go.run();
            });
        }).setNegativeButton("取消", null).show();
    }

    private void clone(PluginUI ui, String baseDir) {
        Ui.input2(ui, "克隆仓库", new String[]{"远程地址", "目标目录(可留空)"}, new String[]{"", baseDir}, v -> {
            String dest = v[1].trim();
            if (dest.isEmpty()) dest = v[0].replaceFirst(".*[:/]([^/]+?)(?:\\.git)?$", "$1");
            final String d = dest;
            busy(ui, "克隆中，请耐心等待…", () -> SyncCommands.clone(v[0].trim(), d, ""));
        });
    }

    static String rel(String root, String file) {
        if (root == null || file == null) return null;
        if (file.startsWith(root) && file.length() > root.length()) {
            String r = file.substring(root.length()).replaceFirst("^/+", "");
            return r.isEmpty() ? null : r;
        }
        return null;
    }

    private void input(PluginUI ui, String title, String hint, String init, Ui.OnInput ok) {
        Ui.input(ui, title, hint, init, ok);
    }

    private void busy(PluginUI ui, Task t) {
        busy(ui, null, t);
    }

    private void busy(PluginUI ui, String toast, final Task t) {
        if (toast != null) ui.showToast(toast);
        new Thread(() -> {
            String r;
            try {
                r = t.call();
            } catch (Throwable e) {
                r = "异常: " + e.getMessage();
            }
            final String res = (r == null || r.isEmpty()) ? "完成" : r;
            new Handler(Looper.getMainLooper()).post(() -> Ui.msg(ui, res));
        }, "git-op").start();
    }

    interface Task {
        String call() throws Exception;
    }
}
