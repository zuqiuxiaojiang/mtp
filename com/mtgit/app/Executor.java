package com.mtgit.app;

import java.io.File;

/** MT 插件命令行入口：exec com.mtgit.app.Executor <命令> [参数...] */
public class Executor {

    public static void main(String[] args) {
        System.out.println(run(args));
    }

    public static String run(String[] args) {
        if (args == null || args.length == 0) return help();
        String cmd = args[0].toLowerCase();
        try {
            // 无需仓库的命令
            if (cmd.equals("clone")) {
                if (args.length < 2) return "用法: clone <仓库URL> [目标目录] [用户名] [令牌]";
                File dest = args.length > 2 ? new File(args[2])
                        : new File(new File(".").getAbsoluteFile().getParent(),
                                   repoNameOf(args[1]));
                String u = args.length > 3 ? args[3] : CredStore.get("user");
                String p = args.length > 4 ? args[4] : CredStore.get("pass");
                return GitTool.clone(args[1], dest, u, p);
            }
            if (cmd.equals("init")) {
                File d = args.length > 1 ? new File(args[1]) : new File(".");
                return GitTool.init(d);
            }
            if (cmd.equals("help")) return help();
            if (cmd.equals("tokenpage")) {
                return GitUtil.tokenPage(args.length > 1 ? args[1] : "github");
            }
            if (cmd.equals("cred")) {
                if (args.length < 3) return "用法: cred <用户名> <令牌或密码>";
                CredStore.save(args[1], args[2]);
                return "凭据已保存到 " + CredStore.path();
            }

            File root = GitUtil.findRoot(new File(".").getAbsoluteFile());
            if (root == null) return "当前目录不在 git 仓库内（未找到 .git）";
            GitTool t = new GitTool(root);
            try {
                String u = CredStore.get("user");
                String p = CredStore.get("pass");
                switch (cmd) {
                    case "status": return t.status();
                    case "add": return t.add(args.length > 1 ? args[1] : "-A");
                    case "commit":
                        if (args.length < 2) return "用法: commit <提交信息> [--amend]";
                        return t.commit(args[1], has(args, "--amend"));
                    case "pull": return t.pull(u, p);
                    case "push":
                        return t.push(u, p, has(args, "--force"), has(args, "--tags"));
                    case "fetch": return t.fetch(has(args, "--prune"), u, p);
                    case "branch": return String.join("\n", t.branches());
                    case "checkout":
                        if (args.length < 2) return "用法: checkout <分支名>";
                        return t.checkout(args[1]);
                    case "branch-new":
                        if (args.length < 2) return "用法: branch-new <新分支> [起点]";
                        return t.branchNew(args[1], args.length > 2 ? args[2] : null);
                    case "branch-rm":
                        if (args.length < 2) return "用法: branch-rm <分支>";
                        return t.branchDelete(args[1], has(args, "--force"));
                    case "merge":
                        if (args.length < 2) return "用法: merge <分支或提交>";
                        return t.merge(args[1]);
                    case "cherry-pick":
                        if (args.length < 2) return "用法: cherry-pick <提交>";
                        return t.cherryPick(args[1]);
                    case "rebase":
                        if (args.length < 2) return "用法: rebase <上游分支>";
                        return t.rebase(args[1]);
                    case "stash":
                        return t.stash(args.length > 1 ? args[1] : "");
                    case "stash-pop": return t.stashPop();
                    case "stash-list": return String.join("\n", t.stashList());
                    case "stash-drop":
                        return t.stashDrop(args.length > 1 ? Integer.parseInt(args[1]) : 0);
                    case "tag": return String.join("\n", t.tags());
                    case "tag-new":
                        if (args.length < 2) return "用法: tag-new <标签名> [提交] [说明]";
                        return t.tagNew(args[1], args.length > 2 ? args[2] : null,
                                        args.length > 3 ? args[3] : null);
                    case "tag-rm":
                        if (args.length < 2) return "用法: tag-rm <标签名>";
                        return t.tagDelete(args[1]);
                    case "log": return String.join("\n", t.log(args.length > 1
                                ? Integer.parseInt(args[1]) : 30));
                    case "diff": return t.diff(args.length > 1 ? args[1] : "HEAD");
                    case "show":
                        return t.show(args.length > 1 ? args[1] : "HEAD");
                    case "blame":
                        if (args.length < 2) return "用法: blame <文件路径>";
                        StringBuilder sb = new StringBuilder();
                        for (BlameLine l : t.blame(args[1])) sb.append(l).append('\n');
                        return sb.toString().trim();
                    case "revert":
                        if (args.length < 2) return "用法: revert <提交>";
                        return t.revert(args[1]);
                    case "reset":
                        return t.reset(args.length > 1 ? args[1] : "mixed",
                                       args.length > 2 ? args[2] : "HEAD");
                    case "clean":
                        return t.clean(has(args, "-d"), has(args, "-n"));
                    case "remote": return String.join("\n", t.remoteList());
                    case "remote-add":
                        if (args.length < 3) return "用法: remote-add <名称> <URL>";
                        return t.remoteAdd(args[1], args[2]);
                    case "remote-seturl":
                        if (args.length < 3) return "用法: remote-seturl <名称> <URL>";
                        return t.remoteSetUrl(args[1], args[2]);
                    case "remote-rm":
                        if (args.length < 2) return "用法: remote-rm <名称>";
                        return t.remoteRemove(args[1]);
                    case "root": return root.getAbsolutePath();
                    default: return "未知命令: " + cmd + "\n\n" + help();
                }
            } finally {
                t.close();
            }
        } catch (Throwable e) {
            return "错误: " + e.getClass().getSimpleName() + " " + e.getMessage();
        }
    }

    private static boolean has(String[] a, String k) {
        for (String s : a) if (s.equalsIgnoreCase(k)) return true;
        return false;
    }

    private static String repoNameOf(String url) {
        String s = url.replaceAll("/+$", "");
        int i = s.lastIndexOf('/');
        String n = i >= 0 ? s.substring(i + 1) : s;
        return n.endsWith(".git") ? n.substring(0, n.length() - 4) : n;
    }

    private static String help() {
        return "MtGit - 纯 Java Git 工具（JGit）\n"
             + "仓库: clone init\n"
             + "同步: status add commit pull push fetch\n"
             + "分支: branch checkout branch-new branch-rm merge cherry-pick rebase\n"
             + "暂存: stash stash-pop stash-list stash-drop\n"
             + "标签: tag tag-new tag-rm\n"
             + "历史: log diff show blame revert reset clean\n"
             + "远程: remote remote-add remote-seturl remote-rm\n"
             + "其他: cred tokenpage root help\n"
             + "例: exec com.mtgit.app.Executor status";
    }
}
