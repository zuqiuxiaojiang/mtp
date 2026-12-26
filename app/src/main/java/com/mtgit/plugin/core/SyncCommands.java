package com.mtgit.plugin.core;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.MergeResult;
import org.eclipse.jgit.api.PullResult;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.transport.CredentialsProvider;
import org.eclipse.jgit.transport.PushResult;
import org.eclipse.jgit.transport.RefSpec;
import org.eclipse.jgit.transport.RemoteRefUpdate;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** 日常同步类：clone/fetch/pull/push/add/commit/status/分支/检出/合并 */
public final class SyncCommands {
    private SyncCommands() { }

    static CredentialsProvider cp() { return AuthConfigurator.https(CredStore.get().load()); }

    public static String clone(String url, String destDir, String branch) {
        return CloneCommandEx.clone(url, destDir, branch, null);
    }

    public static String fetch(String workTree) { return fetch(workTree, false); }
    public static String fetch(String workTree, boolean prune) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            Iterable<org.eclipse.jgit.transport.FetchResult> rs = git.fetch()
                    .setCredentialsProvider(cp()).setRemoveDeletedRefs(prune).call();
            StringBuilder sb = new StringBuilder("fetch 完成\n");
            for (org.eclipse.jgit.transport.FetchResult r : rs) sb.append("远程: ").append(r.getURI()).append("\n");
            return sb.toString();
        } catch (Exception e) { return "fetch 失败: " + friendly(e); }
        finally { GitEngine.get().close(git); }
    }

    public static String pull(String workTree) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            PullResult r = git.pull().setCredentialsProvider(cp()).call();
            StringBuilder sb = new StringBuilder(r.isSuccessful() ? "拉取(pull)成功\n" : "pull 未完成\n");
            if (r.getMergeResult() != null) {
                MergeResult m = r.getMergeResult();
                sb.append("合并状态: ").append(m.getMergeStatus()).append("\n");
                if (m.getConflicts() != null && !m.getConflicts().isEmpty()) {
                    sb.append("冲突文件:\n");
                    for (String f : m.getConflicts().keySet()) sb.append("  ").append(f).append("\n");
                }
            }
            return sb.toString();
        } catch (Exception e) { return "pull 失败: " + friendly(e); }
        finally { GitEngine.get().close(git); }
    }

    public static String push(String workTree) { return push(workTree, null, null, false); }
    public static String push(String workTree, String remote, String branch, boolean force) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            Repository repo = git.getRepository();
            String r = remote == null || remote.isEmpty() ? "origin" : remote;
            String b = branch == null || branch.isEmpty() ? repo.getBranch() : branch;
            StringBuilder sb = new StringBuilder();
            for (PushResult pr : git.push().setCredentialsProvider(cp()).setRemote(r).setForce(force)
                    .setRefSpecs(new RefSpec("refs/heads/" + b + ":refs/heads/" + b)).call()) {
                sb.append("远程: ").append(pr.getURI()).append("\n");
                for (RemoteRefUpdate u : pr.getRemoteUpdates())
                    sb.append("  ").append(u.getSrcRef()).append(" -> ").append(u.getRemoteName()).append(" : ").append(u.getStatus()).append("\n");
                if (pr.getMessages() != null && !pr.getMessages().isEmpty()) sb.append("  消息: ").append(pr.getMessages().trim()).append("\n");
            }
            return sb.length() == 0 ? "推送完成" : sb.toString();
        } catch (Exception e) { return "push 失败: " + friendly(e); }
        finally { GitEngine.get().close(git); }
    }

    public static String add(String workTree, Collection<String> patterns, boolean all) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            if (all) { git.add().addFilepattern(".").call(); return "已暂存全部变更 (git add .)"; }
            if (patterns == null || patterns.isEmpty()) return "未指定文件";
            for (String p : patterns) git.add().addFilepattern(p).call();
            return "已暂存: " + String.join(", ", patterns);
        } catch (Exception e) { return "add 失败: " + friendly(e); }
        finally { GitEngine.get().close(git); }
    }

    public static String commit(String workTree, String message) { return commit(workTree, message, false); }
    public static String commit(String workTree, String message, boolean amend) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            org.eclipse.jgit.revwalk.RevCommit c = git.commit().setMessage(message).setAmend(amend).call();
            return "提交成功\n" + c.getName().substring(0, 7) + " " + c.getShortMessage();
        } catch (Exception e) {
            return "提交失败: " + friendly(e) + (message == null || message.isEmpty() ? "\n(提交信息不能为空)" : "");
        }
        finally { GitEngine.get().close(git); }
    }

    public static String status(String workTree) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            org.eclipse.jgit.api.Status s = git.status().call();
            StringBuilder sb = new StringBuilder("分支: ").append(git.getRepository().getBranch()).append("\n");
            appendSection(sb, "新增(未跟踪)", s.getUntracked());
            appendSection(sb, "已修改", s.getModified());
            appendSection(sb, "已删除", s.getRemoved());
            appendSection(sb, "已暂存-新增", s.getAdded());
            appendSection(sb, "已暂存-修改", s.getChanged());
            appendSection(sb, "冲突", s.getConflicting());
            sb.append("整洁: ").append(s.isClean() ? "是" : "否");
            return sb.toString();
        } catch (Exception e) { return "status 失败: " + friendly(e); }
        finally { GitEngine.get().close(git); }
    }

    public static String listBranches(String workTree) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            String cur = git.getRepository().getBranch();
            StringBuilder sb = new StringBuilder("分支 (* 当前):\n");
            for (org.eclipse.jgit.lib.Ref r : git.branchList().call()) {
                String name = Repository.shortenRefName(r.getName());
                sb.append(name.equals(cur) ? "* " : "  ").append(name).append("\n");
            }
            return sb.toString();
        } catch (Exception e) { return "列出分支失败: " + friendly(e); }
        finally { GitEngine.get().close(git); }
    }

    public static String createBranch(String workTree, String name) { return createBranch(workTree, name, true); }
    public static String createBranch(String workTree, String name, boolean checkout) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            git.branchCreate().setName(name).call();
            if (checkout) git.checkout().setName(name).call();
            return checkout ? "已创建并切换到分支: " + name : "已创建分支: " + name;
        } catch (Exception e) { return "创建分支失败: " + friendly(e); }
        finally { GitEngine.get().close(git); }
    }

    public static String deleteBranch(String workTree, String name) { return deleteBranch(workTree, name, false); }
    public static String deleteBranch(String workTree, String name, boolean force) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            git.branchDelete().setBranchNames(name).setForce(force).call();
            return "已删除分支: " + name;
        } catch (Exception e) { return "删除分支失败: " + friendly(e); }
        finally { GitEngine.get().close(git); }
    }

    public static String checkout(String workTree, String name) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            git.checkout().setName(name).call();
            return "已切换到: " + name;
        } catch (Exception e) { return "切换失败: " + friendly(e); }
        finally { GitEngine.get().close(git); }
    }

    public static String checkoutFile(String workTree, String path) { return checkoutFile(workTree, "HEAD", path); }
    public static String checkoutFile(String workTree, String commit, String path) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            git.checkout().setStartPoint(commit).addPath(path).call();
            return "已用 " + commit + " 版本恢复文件: " + path;
        } catch (Exception e) { return "恢复文件失败: " + friendly(e); }
        finally { GitEngine.get().close(git); }
    }

    public static String merge(String workTree, String branch) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            MergeResult r = git.merge().include(git.getRepository().resolve(branch)).call();
            StringBuilder sb = new StringBuilder("合并结果: ").append(r.getMergeStatus()).append("\n");
            if (r.getConflicts() != null && !r.getConflicts().isEmpty()) {
                sb.append("冲突文件:\n");
                for (String f : r.getConflicts().keySet()) sb.append("  ").append(f).append("\n");
            }
            return sb.toString();
        } catch (Exception e) { return "合并失败: " + friendly(e); }
        finally { GitEngine.get().close(git); }
    }

    private static void appendSection(StringBuilder sb, String title, Collection<String> set) {
        if (set != null && !set.isEmpty()) {
            sb.append(title).append(":\n");
            for (String s : set) sb.append("  ").append(s).append("\n");
        }
    }

    public static String friendly(Exception e) {
        String m = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        String low = m.toLowerCase();
        if (low.contains("auth") || low.contains("denied") || low.contains("401") || low.contains("403"))
            return m + "\n(提示：请在「认证设置」里配置正确的令牌/SSH 密钥)";
        return m;
    }

    public static List<String> asList(String... arr) {
        List<String> l = new ArrayList<>();
        if (arr != null) for (String s : arr) l.add(s);
        return l;
    }
}
