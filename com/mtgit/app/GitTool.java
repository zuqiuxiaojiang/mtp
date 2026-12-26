package com.mtgit.app;

import org.eclipse.jgit.api.*;
import org.eclipse.jgit.api.CreateBranchCommand.SetupUpstreamMode;
import org.eclipse.jgit.api.MergeResult;
import org.eclipse.jgit.api.ResetCommand.ResetType;
import org.eclipse.jgit.blame.BlameResult;
import org.eclipse.jgit.lib.*;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.transport.*;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Git 工具主入口（MT 插件命令行调用）
 * 用法：exec com.mtgit.app.Executor <命令> [参数...]
 */
public class GitTool {

    private final File root;
    private final Git git;
    private final Repository repo;

    public GitTool(File root) throws Exception {
        this.root = root;
        this.repo = GitUtil.open(root);
        this.git = new Git(repo);
    }

    public void close() {
        git.close();
        repo.close();
    }

    // ---------- 基础同步 ----------

    public static String clone(String url, File dest, String user, String pass) throws Exception {
        CloneCommand c = Git.cloneRepository()
                .setURI(url)
                .setDirectory(dest)
                .setCloneAllBranches(true);
        if (user != null && !user.isEmpty()) c.setCredentialsProvider(GitUtil.cred(user, pass));
        try (Git g = c.call()) {
            return "已克隆到 " + dest.getAbsolutePath();
        }
    }

    public static String init(File dir) throws Exception {
        try (Git g = Git.init().setDirectory(dir).call()) {
            return "已初始化 " + dir.getAbsolutePath();
        }
    }

    public String status() throws Exception {
        StringBuilder sb = new StringBuilder();
        sb.append("分支: ").append(repo.getBranch()).append('\n');
        org.eclipse.jgit.api.Status s = git.status().call();
        if (s.isClean()) return sb.append("工作区干净").toString();
        for (String f : s.getAdded()) sb.append("A  ").append(f).append('\n');
        for (String f : s.getChanged()) sb.append("M  ").append(f).append('\n');
        for (String f : s.getModified()) sb.append("M  ").append(f).append('\n');
        for (String f : s.getRemoved()) sb.append("D  ").append(f).append('\n');
        for (String f : s.getMissing()) sb.append("D  ").append(f).append('\n');
        for (String f : s.getUntracked()) sb.append("?? ").append(f).append('\n');
        for (String f : s.getConflicting()) sb.append("UU ").append(f).append('\n');
        return sb.toString().trim();
    }

    public String add(String path) throws Exception {
        if (path == null || path.isEmpty() || ".".equals(path) || "-A".equals(path) || "--all".equals(path)) {
            git.add().addFilepattern(".").call();
            return "已添加全部";
        }
        git.add().addFilepattern(path).call();
        return "已添加 " + path;
    }

    public String commit(String msg, boolean amend) throws Exception {
        CommitCommand c = git.commit().setMessage(msg).setAllowEmpty(amend);
        if (amend) c.setAmend(true);
        RevCommit r = c.call();
        return "已提交 " + r.getName().substring(0, 7) + " " + r.getShortMessage();
    }

    public String pull(String user, String pass) throws Exception {
        PullCommand c = git.pull();
        if (user != null && !user.isEmpty()) c.setCredentialsProvider(GitUtil.cred(user, pass));
        PullResult r = c.call();
        MergeResult mr = r.getMergeResult();
        StringBuilder sb = new StringBuilder("拉取完成");
        if (mr != null) sb.append(" 状态=").append(mr.getMergeStatus());
        if (r.getFetchResult() != null && !r.getFetchResult().getTrackingRefUpdates().isEmpty()) {
            sb.append(" 更新=").append(r.getFetchResult().getTrackingRefUpdates().size());
        }
        return sb.toString();
    }

    public String push(String user, String pass, boolean force, boolean tags) throws Exception {
        PushCommand c = git.push();
        if (user != null && !user.isEmpty()) c.setCredentialsProvider(GitUtil.cred(user, pass));
        if (force) c.setForce(true);
        if (tags) c.setPushTags();
        Iterable<PushResult> rs = c.call();
        StringBuilder sb = new StringBuilder();
        for (PushResult r : rs) {
            sb.append("远程: ").append(r.getURI()).append('\n');
            for (RemoteRefUpdate u : r.getRemoteUpdates()) {
                sb.append("  ").append(u.getSrcRef())
                  .append(" -> ").append(u.getRemoteName())
                  .append(" [").append(u.getStatus()).append("]\n");
            }
            if (r.getMessages() != null && !r.getMessages().isEmpty()) sb.append(r.getMessages()).append('\n');
        }
        return sb.toString().trim();
    }

    public String fetch(boolean prune, String user, String pass) throws Exception {
        FetchCommand c = git.fetch();
        if (prune) c.setRemoveDeletedRefs(true);
        if (user != null && !user.isEmpty()) c.setCredentialsProvider(GitUtil.cred(user, pass));
        FetchResult r = c.call();
        return "获取完成，更新 " + r.getTrackingRefUpdates().size() + " 个引用" + (prune ? "（已 prune）" : "");
    }

    // ---------- 分支 ----------

    public List<String> branches() throws Exception {
        return GitUtil.branches(root);
    }

    public String branchNew(String name, String start) throws Exception {
        CreateBranchCommand c = git.branchCreate().setName(name);
        if (start != null && !start.isEmpty()) c.setStartPoint(start);
        c.call();
        return "已创建分支 " + name;
    }

    public String branchDelete(String name, boolean force) throws Exception {
        git.branchDelete().setBranchNames(name).setForce(force).call();
        return "已删除分支 " + name;
    }

    public String checkout(String name) throws Exception {
        git.checkout().setName(name).call();
        return "已切换到 " + name;
    }

    public String checkoutFile(String path, String spec) throws Exception {
        CheckoutCommand c = git.checkout().setStartPoint(
                (spec == null || spec.isEmpty()) ? "HEAD" : spec).addPath(path);
        c.call();
        return "已恢复 " + path;
    }

    public String merge(String name) throws Exception {
        Ref ref = repo.findRef(name);
        if (ref == null) ref = repo.findRef("refs/heads/" + name);
        if (ref == null) throw new IllegalArgumentException("找不到分支/提交: " + name);
        MergeResult r = git.merge().include(ref).call();
        StringBuilder sb = new StringBuilder("合并结果: ").append(r.getMergeStatus());
        if (r.getMergedCommits() != null) for (ObjectId o : r.getMergedCommits()) sb.append("\n  ").append(o.name().substring(0, 7));
        if (r.getConflicts() != null && !r.getConflicts().isEmpty()) sb.append("\n冲突文件: ").append(r.getConflicts().keySet());
        return sb.toString();
    }

    public String cherryPick(String spec) throws Exception {
        ObjectId id = repo.resolve(spec);
        if (id == null) throw new IllegalArgumentException("无法解析提交: " + spec);
        CherryPickResult r = git.cherryPick().include(id).call();
        return "cherry-pick: " + r.getStatus();
    }

    public String rebase(String upstream) throws Exception {
        RebaseResult r = git.rebase().setUpstream(upstream).call();
        return "rebase: " + r.getStatus();
    }

    // ---------- stash ----------

    public String stash(String msg) throws Exception {
        StashCreateCommand c = git.stashCreate();
        if (msg != null && !msg.isEmpty()) c.setWorkingDirectoryMessage(msg);
        RevCommit r = c.call();
        return r == null ? "没有可暂存的改动" : "已暂存 " + r.getName().substring(0, 7);
    }

    public String stashPop() throws Exception {
        StashApplyResult r = git.stashApply().setStashRef("stash@{0}").call();
        git.stashDrop().setStashRef(0).call();
        return "已恢复并删除暂存: " + r.getConflicts();
    }

    public String stashDrop(int index) throws Exception {
        git.stashDrop().setStashRef(index).call();
        return "已删除暂存 stash@{" + index + "}";
    }

    public List<String> stashList() throws Exception {
        return GitUtil.stashList(root);
    }

    // ---------- 标签 ----------

    public List<String> tags() throws Exception {
        return GitUtil.tags(root);
    }

    public String tagNew(String name, String spec, String msg) throws Exception {
        TagCommand c = git.tag().setName(name);
        if (spec != null && !spec.isEmpty()) c.setObjectId(repo.resolve(spec));
        if (msg != null && !msg.isEmpty()) c.setMessage(msg);
        c.call();
        return "已创建标签 " + name;
    }

    public String tagDelete(String name) throws Exception {
        git.tagDelete().setTags(name).call();
        return "已删除标签 " + name;
    }

    // ---------- 历史与回溯 ----------

    public List<String> log(int max) throws Exception {
        return GitUtil.log(root, max);
    }

    public String diff(String spec) throws Exception {
        return GitUtil.diff(root, spec);
    }

    public String show(String spec) throws Exception {
        ObjectId id = repo.resolve(spec == null || spec.isEmpty() ? "HEAD" : spec);
        if (id == null) return "(无法解析)";
        try (org.eclipse.jgit.revwalk.RevWalk w = new org.eclipse.jgit.revwalk.RevWalk(repo)) {
            RevCommit c = w.parseCommit(id);
            return c.getName() + "\n作者: " + c.getAuthorIdent().toExternalString()
                    + "\n提交: " + c.getCommitterIdent().toExternalString()
                    + "\n\n" + c.getFullMessage();
        }
    }

    public List<BlameLine> blame(String path) throws Exception {
        BlameResult r = git.blame().setFilePath(path).call();
        if (r == null) throw new IllegalStateException("无法追溯（文件可能未跟踪）: " + path);
        List<BlameLine> out = new ArrayList<>();
        for (int i = 0; i < r.getResultContents().size(); i++) {
            RevCommit c = r.getSourceCommit(i);
            out.add(new BlameLine(
                    i + 1,
                    c == null ? "???????" : c.getName().substring(0, 7),
                    c == null ? "?" : c.getAuthorIdent().getName(),
                    c == null ? "" : new java.util.Date(c.getCommitTime() * 1000L).toString(),
                    r.getResultContents().getString(i)));
        }
        return out;
    }

    public String revert(String spec) throws Exception {
        ObjectId id = repo.resolve(spec);
        if (id == null) throw new IllegalArgumentException("无法解析提交: " + spec);
        RevCommit r = git.revert().include(id).call();
        return "已回滚提交 " + r.getName().substring(0, 7);
    }

    /** 重置：soft / mixed / hard */
    public String reset(String mode, String spec) throws Exception {
        ResetCommand c = git.reset();
        String m = mode == null ? "mixed" : mode.toLowerCase();
        if (m.equals("soft")) c.setMode(ResetType.SOFT);
        else if (m.equals("hard")) c.setMode(ResetType.HARD);
        else c.setMode(ResetType.MIXED);
        if (spec != null && !spec.isEmpty()) c.setRef(spec);
        c.call();
        return "已 " + m + " 重置到 " + (spec == null || spec.isEmpty() ? "HEAD" : spec);
    }

    public String clean(boolean dirs, boolean dryRun) throws Exception {
        CleanCommand c = git.clean();
        c.setCleanDirectories(dirs);
        c.setDryRun(dryRun);
        List<String> r = c.call();
        return (dryRun ? "[预演] 将删除:\n" : "已清理:\n")
                + (r == null || r.isEmpty() ? "(无)" : String.join("\n", r));
    }

    // ---------- 远程 ----------

    public List<String> remoteList() throws Exception {
        return GitUtil.remotes(root);
    }

    public String remoteAdd(String name, String url) throws Exception {
        try (StoredConfig cfg = repo.getConfig()) {
            cfg.setString("remote", name, "url", url);
            cfg.setString("remote", name, "fetch", "+refs/heads/*:refs/remotes/" + name + "/*");
            cfg.save();
        }
        return "已添加远程 " + name + " = " + url;
    }

    public String remoteSetUrl(String name, String url) throws Exception {
        try (StoredConfig cfg = repo.getConfig()) {
            cfg.setString("remote", name, "url", url);
            cfg.save();
        }
        return "已修改远程 " + name;
    }

    public String remoteRemove(String name) throws Exception {
        try (StoredConfig cfg = repo.getConfig()) {
            cfg.unsetSection("remote", name);
            cfg.save();
        }
        return "已删除远程 " + name;
    }

    /** 供 Executor 用的上游设置 */
    public String branchSetUpstream(String name, String upstream) throws Exception {
        git.branchCreate().setName(name).setUpstreamMode(SetupUpstreamMode.SET_UPSTREAM).call();
        return "已设置上游 " + upstream;
    }
}
