package com.mtgit.app;

import java.io.File;

/**
 * 命令执行入口。MT 管理器「终端 / 脚本」或外部调用时可用：
 *   exec com.mtgit.app.Executor <仓库路径> <命令> [参数...]
 *
 * 命令表见 HELP。
 */
public final class Executor {

    static final String HELP = String.join("\n",
            "Git 工具 1.0  支持 GitHub/Gitee/GitLab/Gitea/Coding/自建",
            "用法: <命令> [参数]",
            "  clone <url> [分支]     克隆仓库",
            "  init                   初始化仓库",
            "  status                 查看状态",
            "  add <路径|.)           添加到暂存",
            "  commit <消息>          提交",
            "  commit-amend <消息>    修补上次提交",
            "  pull                  拉取",
            "  push                  推送",
            "  push-force            强制推送",
            "  fetch                 获取",
            "  fetch-prune            获取并清理失效引用",
            "  branch                分支列表",
            "  branch-new <名>        新建分支",
            "  checkout <名>          切换分支",
            "  checkout-file <路径>   恢复文件",
            "  branch-del <名>        删除分支",
            "  merge <名>             合并分支",
            "  cherry-pick <提交>     拣选提交",
            "  rebase <上游>          变基",
            "  stash [消息]           暂存",
            "  stash-pop              恢复暂存",
            "  stash-list              暂存列表",
            "  tag                     标签列表",
            "  tag-new <名> [消息]     打标签",
            "  tag-del <名>            删标签",
            "  log [条数]              提交历史",
            "  diff [提交]             查看差异",
            "  blame <文件>            逐行追溯",
            "  revert <提交>           回滚提交",
            "  reset <模式> <引用>     重置(soft/mixed/hard)",
            "  clean [dry]             清理未跟踪",
            "  remote                  远程列表",
            "  remote-add <名> <url>   添加远程",
            "  remote-del <名>         删除远程",
            "  auth <用户> <令牌>      保存凭据",
            "  token <平台>            打开令牌申请页",
            "  root                    显示仓库根目录");

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.out.println(HELP);
            return;
        }
        File dir = new File(args[0]);
        if (!dir.isDirectory()) {
            System.out.println("路径不存在: " + args[0]);
            return;
        }
        String cmd = args[1];
        String a = args.length > 2 ? args[2] : "";
        String b = args.length > 3 ? args[3] : "";
        Git g = new Git(dir, System.out);

        switch (cmd) {
            case "clone": g.clone(a, b); break;
            case "init": g.init(); break;
            case "status": g.status(); break;
            case "add": g.add(a); break;
            case "commit": g.commit(a, false); break;
            case "commit-amend": g.commit(a, true); break;
            case "pull": g.pull(); break;
            case "push": g.push(false); break;
            case "push-force": g.push(true); break;
            case "fetch": g.fetch(false); break;
            case "fetch-prune": g.fetch(true); break;
            case "branch": g.branchList(); break;
            case "branch-new": g.branchCreate(a, true); break;
            case "checkout": g.checkout(a); break;
            case "checkout-file": g.checkoutFile(a); break;
            case "branch-del": g.branchDelete(a, true); break;
            case "merge": g.merge(a); break;
            case "cherry-pick": g.cherryPick(a); break;
            case "rebase": g.rebase(a); break;
            case "stash": g.stash(a); break;
            case "stash-pop": g.stashPop(); break;
            case "stash-list": g.stashList(); break;
            case "tag": g.tagList(); break;
            case "tag-new": g.tagCreate(a, b); break;
            case "tag-del": g.tagDelete(a); break;
            case "log": g.log(a.isEmpty() ? 20 : Integer.parseInt(a)); break;
            case "diff": g.diff(a); break;
            case "blame": g.blame(a); break;
            case "revert": g.revert(a); break;
            case "reset": g.reset(a, b); break;
            case "clean": g.clean(!"dry".equals(a) && !"true".equals(a) ? false : true); break;
            case "remote": g.remoteList(); break;
            case "remote-add": g.remoteAdd(a, b); break;
            case "remote-del": g.remoteRemove(a); break;
            case "auth": Auth.save(a, b, null, null); System.out.println("凭据已保存"); break;
            case "token": System.out.println(Auth.tokenUrl(a)); break;
            case "root":
                File r = Git.findRoot(dir);
                System.out.println(r == null ? "非仓库" : r.getAbsolutePath());
                break;
            default: System.out.println("未知命令: " + cmd + "\n\n" + HELP);
        }
    }

    private Executor() {
    }
}
