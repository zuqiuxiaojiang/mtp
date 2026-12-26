package com.mtgit.app;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.diff.DiffEntry;
import org.eclipse.jgit.diff.DiffFormatter;
import org.eclipse.jgit.lib.*;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;
import org.eclipse.jgit.transport.*;
import org.eclipse.jgit.treewalk.CanonicalTreeParser;
import org.eclipse.jgit.util.io.DisabledOutputStream;

import java.io.File;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

/** 纯 JGit 实现的常用 Git 操作，覆盖 GitHub / Gitee / GitLab / Gitea / Coding / 自建。 */
public final class Git {

    private final File repoDir;
    private final PrintStream out;

    public Git(File repoDir, PrintStream out) {
        this.repoDir = repoDir;
        this.out = out == null ? System.out : out;
    }

    // ---------- 仓库定位 ----------

    /** 从任意子目录向上查找仓库根（.git）。 */
    public static File findRoot(File start) {
        File f = start;
        while (f != null) {
            if (new File(f, ".git").exists()) return f;
            f = f.getParentFile();
        }
        return null;
    }

    private Repository open() throws Exception {
        File root = findRoot(repoDir);
        if (root == null) throw new IllegalStateException("不是 git 仓库: " + repoDir);
        return new FileRepositoryBuilder()
                .setGitDir(new File(root, ".git"))
                .readEnvironment()
                .findGitDir()
                .build();
    }

    private CredentialsProvider cred() {
        String user = Auth.load("user");
        String pass = Auth.load("pass");
        if (user != null && pass != null) return new UsernamePasswordCredentialsProvider(user, pass);
        return null;
    }

    private void log(String s) { out.println(s); }

    // ---------- 日常同步 ----------

    public void clone(String url, String branch) throws Exception {
        File dir = new File(repoDir, guessName(url));
        CloneCommand c = Git.cloneRepository()
                .setURI(url)
                .setDirectory(dir)
                .setCloneAllBranches(true);
        if (branch != null && !branch.isEmpty()) c.setBranch(branch);
        CredentialsProvider cp = cred();
        if (cp != null) c.setCredentialsProvider(cp);
        c.call();
        log("已克隆到: " + dir.getAbsolutePath());
    }

    public void init() throws Exception {
        try (Repository r = new FileRepositoryBuilder()
                .setWorkTree(repoDir).setGitDir(new File(repoDir, ".git")).build()) {
            r.create();
        }
        log("已初始化仓库: " + repoDir);
    }

    public void status() throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            org.eclipse.jgit.api.Status s = g.status().call();
            printGroup("已修改", s.getModified());
            printGroup("已添加", s.getAdded());
            printGroup("已删除", s.getRemoved());
            printGroup("未跟踪", s.getUntracked());
            printGroup("冲突", s.getConflicting());
            String b = r.getBranch();
            log("当前分支: " + b + (s.isClean() ? "  (工作区干净)" : ""));
        }
    }

    private void printGroup(String title, java.util.Set<String> set) {
        if (set == null || set.isEmpty()) return;
        log("== " + title + " ==");
        for (String s : set) log("  " + s);
    }

    public void add(String path) throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            if (path == null || path.isEmpty() || ".".equals(path)) g.add().addFilepattern(".").call();
            else g.add().addFilepattern(path).call();
            log("已添加: " + (path == null ? "." : path));
        }
    }

    public void commit(String msg, boolean amend) throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            RevCommit c = g.commit().setMessage(msg).setAmend(amend).call();
            log("已提交: " + c.getId().abbreviate(8).name() + " " + c.getShortMessage());
        }
    }

    public void pull() throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            PullResult res = g.pull().setCredentialsProvider(cred()).call();
            log("拉取完成: " + res.getMergeResult().getMergeStatus());
        }
    }

    public void push(boolean force) throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            Iterable<PushResult> rs = g.push().setForce(force).setCredentialsProvider(cred()).call();
            for (PushResult pr : rs) log("推送: " + pr.getMessages());
        }
    }

    public void fetch(boolean prune) throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            g.fetch().setRemoveDeletedRefs(prune).setCredentialsProvider(cred()).call();
            log("获取完成" + (prune ? "（已清理失效引用）" : ""));
        }
    }

    // ---------- 分支协作 ----------

    public void branchList() throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            List<org.eclipse.jgit.lib.Ref> refs = g.branchList().setListMode(null).call();
            String cur = r.getBranch();
            for (org.eclipse.jgit.lib.Ref ref : refs) {
                String n = Repository.shortenRefName(ref.getName());
                log((n.equals(cur) ? "* " : "  ") + n);
            }
        }
    }

    public void branchCreate(String name, boolean checkout) throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            if (checkout) {
                g.checkout().setCreateBranch(true).setName(name).call();
                log("已创建并切换到分支: " + name);
            } else {
                g.branchCreate().setName(name).call();
                log("已创建分支: " + name);
            }
        }
    }

    public void branchDelete(String name, boolean force) throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            g.branchDelete().setBranchNames(name).setForce(force).call();
            log("已删除分支: " + name);
        }
    }

    public void checkout(String name) throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            g.checkout().setName(name).call();
            log("已切换到: " + name);
        }
    }

    public void checkoutFile(String path) throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            g.checkout().addPath(path).call();
            log("已恢复文件: " + path);
        }
    }

    public void merge(String name) throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            org.eclipse.jgit.api.MergeResult m = g.merge().include(name).call();
            log("合并结果: " + m.getMergeStatus());
        }
    }

    public void cherryPick(String commit) throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            g.cherryPick().include(ObjectId.fromString(commit)).call();
            log("已拣选: " + commit);
        }
    }

    public void rebase(String upstream) throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            g.rebase().setUpstream(upstream).call();
            log("已变基到: " + upstream);
        }
    }

    public void stash(String msg) throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            RevCommit c = g.stashCreate().setWorkingDirectoryMessage(msg).call();
            log(c == null ? "没有可暂存的改动" : "已暂存: " + c.getId().abbreviate(8).name());
        }
    }

    public void stashPop() throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            g.stashApply().call();
            g.stashDrop().call();
            log("已恢复并移除最近一次暂存");
        }
    }

    public void stashList() throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            List<RevCommit> l = g.stashList().call();
            if (l.isEmpty()) log("（无暂存）");
            for (RevCommit c : l) log(c.getId().abbreviate(8).name() + "  " + c.getShortMessage());
        }
    }

    public void tagList() throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            for (org.eclipse.jgit.lib.Ref ref : g.tagList().call()) {
                log(Repository.shortenRefName(ref.getName()));
            }
        }
    }

    public void tagCreate(String name, String msg) throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            if (msg == null || msg.isEmpty()) g.tag().setName(name).call();
            else g.tag().setName(name).setMessage(msg).call();
            log("已打标签: " + name);
        }
    }

    public void tagDelete(String name) throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            g.tagDelete().setTags(name).call();
            log("已删除标签: " + name);
        }
    }

    // ---------- 历史回溯 ----------

    public void log(int limit) throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            Iterable<RevCommit> it = g.log().setMaxCount(limit).call();
            for (RevCommit c : it) {
                log(c.getId().abbreviate(8).name() + "  "
                        + c.getAuthorIdent().getName() + "  "
                        + c.getShortMessage());
            }
        }
    }

    public void diff(String commit) throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            ObjectId head = r.resolve(commit == null || commit.isEmpty() ? "HEAD" : commit);
            try (DiffFormatter df = new DiffFormatter(out)) {
                df.setRepository(r);
                ObjectId oldTree = resolveTree(r, head + "^");
                df.format(oldTree, resolveTree(r, head));
            }
        }
    }

    private ObjectId resolveTree(Repository r, String spec) throws Exception {
        ObjectId id = r.resolve(spec);
        if (id == null) return null;
        try (RevWalk rw = new RevWalk(r)) {
            return rw.parseCommit(id).getTree();
        }
    }

    public void blame(String path) throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            for (org.eclipse.jgit.blame.BlameResult.BlameEntry e : toList(g.blame().setFilePath(path).call())) {
                log(e.getAuthor().getName() + "  " + e.getSourceCommit().abbreviate(8).name()
                        + "  行" + (e.getSourceLineStart() + 1));
            }
        }
    }

    private List<org.eclipse.jgit.blame.BlameResult.BlameEntry> toList(
            org.eclipse.jgit.blame.BlameResult res) {
        List<org.eclipse.jgit.blame.BlameResult.BlameEntry> l = new ArrayList<>();
        if (res == null) return l;
        res.computeAll();
        for (int i = 0; i < res.getResultContents().size(); i++) l.add(res.getBlameEntry(i));
        return l;
    }

    public void revert(String commit) throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            g.revert().include(ObjectId.fromString(commit)).call();
            log("已回滚提交: " + commit);
        }
    }

    public void reset(String mode, String ref) throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            ResetCommand.ResetType t = ResetCommand.ResetType.valueOf(
                    mode == null || mode.isEmpty() ? "MIXED" : mode.toUpperCase());
            g.reset().setMode(t).setRef(ref == null || ref.isEmpty() ? "HEAD" : ref).call();
            log("已重置(" + t + ") 到 " + ref);
        }
    }

    public void clean(boolean dryRun) throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            g.clean().setCleanDirectories(true).setDryRun(dryRun).call();
            log(dryRun ? "预演完成（未实际删除）" : "已清理未跟踪文件");
        }
    }

    // ---------- 远程 ----------

    public void remoteList() throws Exception {
        try (Repository r = open()) {
            for (String n : r.getRemoteNames()) {
                log(n + "  " + r.getConfig().getString("remote", n, "url"));
            }
        }
    }

    public void remoteAdd(String name, String url) throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            g.remoteAdd().setName(name).setUri(new URIish(url)).call();
            log("已添加远程: " + name);
        }
    }

    public void remoteRemove(String name) throws Exception {
        try (Repository r = open(); Git g = new Git(r)) {
            g.remoteRemove().setRemoteName(name).call();
            log("已删除远程: " + name);
        }
    }

    public static String guessName(String url) {
        String s = url;
        int i = s.lastIndexOf('/');
        if (i >= 0) s = s.substring(i + 1);
        if (s.endsWith(".git")) s = s.substring(0, s.length() - 4);
        return s.isEmpty() ? "repo" : s;
    }
}
