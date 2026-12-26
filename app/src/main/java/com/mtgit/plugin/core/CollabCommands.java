package com.mtgit.plugin.core;

import org.eclipse.jgit.api.CherryPickResult;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.RebaseResult;
import org.eclipse.jgit.api.StashCreateResult;
import org.eclipse.jgit.lib.Ref;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.lib.StoredConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * 分支协作类 + 远程管理：tag / stash / cherry-pick / rebase / remote 管理。
 */
public final class CollabCommands {

    private CollabCommands() { }

    // ---------- tag ----------
    public static String listTags(String workTree) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            List<Ref> tags = git.tagList().call();
            StringBuilder sb = new StringBuilder("标签:\n");
            for (Ref t : tags) {
                sb.append("  ").append(Repository.shortenRefName(t.getName())).append("\n");
            }
            return tags.isEmpty() ? "暂无标签" : sb.toString();
        } catch (Exception e) {
            return "列出标签失败: " + SyncCommands.friendly(e);
        } finally {
            GitEngine.get().close(git);
        }
    }

    public static String createTag(String workTree, String name, String message, boolean annotated) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            org.eclipse.jgit.api.TagCommand cmd = git.tag().setName(name);
            if (annotated && message != null && !message.isEmpty()) cmd.setMessage(message);
            else cmd.setAnnotated(false);
            Ref r = cmd.call();
            return "已创建标签: " + Repository.shortenRefName(r.getName());
        } catch (Exception e) {
            return "创建标签失败: " + SyncCommands.friendly(e);
        } finally {
            GitEngine.get().close(git);
        }
    }

    public static String deleteTag(String workTree, String name) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            git.tagDelete().setTags(name).call();
            return "已删除标签: " + name;
        } catch (Exception e) {
            return "删除标签失败: " + SyncCommands.friendly(e);
        } finally {
            GitEngine.get().close(git);
        }
    }

    // ---------- stash ----------
    public static String stashPush(String workTree, String message) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            org.eclipse.jgit.api.StashCreateCommand cmd = git.stashCreate();
            if (message != null && !message.isEmpty()) {
                cmd.setMessage(message);
            }
            StashCreateResult r = cmd.call();
            if (r == null || r.getCommitId() == null) return "没有可暂存的变更";
            return "已暂存改动 (stash): " + r.getCommitId().getName().substring(0, 7);
        } catch (Exception e) {
            return "stash 失败: " + SyncCommands.friendly(e);
        } finally {
            GitEngine.get().close(git);
        }
    }

    public static String stashList(String workTree) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            List<Ref> refs = git.stashList().call();
            StringBuilder sb = new StringBuilder("暂存列表(stash):\n");
            int i = 0;
            for (Ref r : refs) {
                String c = msg(git, r);
                sb.append("stash@{").append(i++).append("} ").append(c == null ? "" : c).append("\n");
            }
            return refs.isEmpty() ? "暂无 stash" : sb.toString();
        } catch (Exception e) {
            return "列出 stash 失败: " + SyncCommands.friendly(e);
        } finally {
            GitEngine.get().close(git);
        }
    }

    public static String stashPop(String workTree, int index) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            // JGit 通过 apply + drop 模拟 pop
            org.eclipse.jgit.api.StashApplyCommand apply = git.stashApply();
            if (index > 0) apply.setStashRef(index);
            apply.call();
            // 删除该 stash 记录
            git.stashDrop().setStashRef(index).call();
            return "已恢复并删除 stash@{" + index + "}";
        } catch (Exception e) {
            return "stash pop 失败: " + SyncCommands.friendly(e);
        } finally {
            GitEngine.get().close(git);
        }
    }

    // ---------- cherry-pick ----------
    public static String cherryPick(String workTree, String commit) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            CherryPickResult r = git.cherryPick().include(repo(git).resolve(commit)).call();
            StringBuilder sb = new StringBuilder();
            sb.append("cherry-pick 状态: ").append(r.getStatus()).append("\n");
            if (r.getFailingPaths() != null && !r.getFailingPaths().isEmpty()) {
                sb.append("失败路径:\n");
                for (String p : r.getFailingPaths().keySet()) sb.append("  ").append(p).append("\n");
            }
            return sb.toString();
        } catch (Exception e) {
            return "cherry-pick 失败: " + SyncCommands.friendly(e);
        } finally {
            GitEngine.get().close(git);
        }
    }

    // ---------- rebase ----------
    public static String rebase(String workTree, String upstream) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            RebaseResult r = git.rebase().setUpstream(upstream).call();
            StringBuilder sb = new StringBuilder();
            sb.append("rebase 状态: ").append(r.getStatus()).append("\n");
            if (r.getConflicts() != null && !r.getConflicts().isEmpty()) {
                sb.append("冲突:\n");
                for (String c : r.getConflicts()) sb.append("  ").append(c).append("\n");
            }
            return sb.toString();
        } catch (Exception e) {
            return "rebase 失败: " + SyncCommands.friendly(e);
        } finally {
            GitEngine.get().close(git);
        }
    }

    // ---------- remote 管理（多平台远程） ----------
    public static String listRemotes(String workTree) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            StoredConfig cfg = repo(git).getConfig();
            StringBuilder sb = new StringBuilder("远程:\n");
            for (String name : cfg.getSubsections("remote")) {
                String url = cfg.getString("remote", name, "url");
                sb.append("  ").append(name).append("  ").append(url).append("\n");
            }
            return sb.toString();
        } catch (Exception e) {
            return "列出远程失败: " + SyncCommands.friendly(e);
        } finally {
            GitEngine.get().close(git);
        }
    }

    public static String addRemote(String workTree, String name, String url) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            git.remoteAdd().setName(name).setUri(new org.eclipse.jgit.transport.URIish(url)).call();
            return "已添加远程 " + name + " -> " + url;
        } catch (Exception e) {
            return "添加远程失败: " + SyncCommands.friendly(e);
        } finally {
            GitEngine.get().close(git);
        }
    }

    public static String removeRemote(String workTree, String name) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            git.remoteRemove().setName(name).call();
            return "已删除远程: " + name;
        } catch (Exception e) {
            return "删除远程失败: " + SyncCommands.friendly(e);
        } finally {
            GitEngine.get().close(git);
        }
    }

    public static String setRemoteUrl(String workTree, String name, String url) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            StoredConfig cfg = repo(git).getConfig();
            cfg.setString("remote", name, "url", url);
            cfg.save();
            return "已更新远程 " + name + " -> " + url;
        } catch (Exception e) {
            return "更新远程失败: " + SyncCommands.friendly(e);
        } finally {
            GitEngine.get().close(git);
        }
    }

    // ---- helpers ----
    private static Repository repo(Git git) { return git.getRepository(); }

    private static String msg(Git git, Ref r) {
        org.eclipse.jgit.revwalk.RevWalk w = null;
        try {
            w = new org.eclipse.jgit.revwalk.RevWalk(git.getRepository());
            return w.parseCommit(r.getObjectId()).getShortMessage();
        } catch (Exception ignored) { return null; }
        finally { if (w != null) w.close(); }
    }
}
