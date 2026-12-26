package com.mtgit.plugin.core;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.diff.DiffEntry;
import org.eclipse.jgit.diff.DiffFormatter;
import org.eclipse.jgit.diff.RawTextComparator;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.ObjectLoader;
import org.eclipse.jgit.lib.ObjectReader;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevTree;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.treewalk.TreeWalk;
import org.eclipse.jgit.treewalk.filter.PathFilter;
import org.eclipse.jgit.util.io.DisabledOutputStream;

import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.text.DateFormat;
import java.util.Date;
import java.util.List;

/** 历史与回溯类：log / diff / show / blame / reset / revert */
public final class HistoryCommands {

    private HistoryCommands() { }

    // ---------- log ----------
    public static String log(String workTree, int maxCount, String path) throws Exception {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            Iterable<RevCommit> commits;
            org.eclipse.jgit.api.LogCommand cmd = git.log();
            if (maxCount > 0) cmd.setMaxCount(maxCount);
            if (path != null && !path.isEmpty()) cmd.addPath(path);
            commits = cmd.call();
            StringBuilder sb = new StringBuilder("提交历史:\n\n");
            DateFormat df = DateFormat.getDateTimeInstance();
            for (RevCommit c : commits) {
                sb.append(c.getName().substring(0, 7)).append("  ")
                  .append(df.format(new Date(c.getCommitTime() * 1000L))).append("\n");
                sb.append("  作者: ").append(c.getAuthorIdent().getName()).append("\n");
                sb.append("  ").append(c.getShortMessage()).append("\n\n");
            }
            return sb.length() > 12 ? sb.toString() : "暂无提交";
        } catch (Exception e) {
            return "log 失败: " + SyncCommands.friendly(e);
        } finally {
            GitEngine.get().close(git);
        }
    }

    // ---------- diff (工作区 vs 索引) ----------
    public static String diff(String workTree, String path) throws Exception {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            DiffFormatter df = new DiffFormatter(out);
            df.setRepository(git.getRepository());
            df.setDiffComparator(RawTextComparator.DEFAULT);
            df.setDetectRenames(true);
            List<DiffEntry> diffs = git.diff().setPathFilter(path == null || path.isEmpty() ? null : PathFilter.create(path)).call();
            for (DiffEntry de : diffs) df.format(de);
            df.close();
            String s = out.toString("UTF-8");
            return s.isEmpty() ? "无差异" : s;
        } catch (Exception e) {
            return "diff 失败: " + SyncCommands.friendly(e);
        } finally {
            GitEngine.get().close(git);
        }
    }

    // ---------- show (某个提交的内容与差异) ----------
    public static String show(String workTree, String commit) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            Repository repo = git.getRepository();
            RevWalk walk = new RevWalk(repo);
            RevCommit c = walk.parseCommit(repo.resolve(commit));
            StringBuilder sb = new StringBuilder();
            sb.append("提交: ").append(c.getName()).append("\n");
            sb.append("作者: ").append(c.getAuthorIdent().getName())
              .append(" <").append(c.getAuthorIdent().getEmailAddress()).append(">\n");
            sb.append("日期: ").append(DateFormat.getDateTimeInstance()
              .format(new Date(c.getCommitTime() * 1000L))).append("\n\n");
            sb.append(c.getFullMessage()).append("\n");

            // 差异（与第一个父提交比较）
            if (c.getParentCount() > 0) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                DiffFormatter df = new DiffFormatter(out);
                df.setRepository(repo);
                df.setDiffComparator(RawTextComparator.DEFAULT);
                df.setDetectRenames(true);
                RevCommit parent = walk.parseCommit(c.getParent(0).getId());
                org.eclipse.jgit.treewalk.AbstractTreeIterator ot = new org.eclipse.jgit.treewalk.CanonicalTreeParser(parent.getTree(), repo.newObjectReader());
                org.eclipse.jgit.treewalk.AbstractTreeIterator nt = new org.eclipse.jgit.treewalk.CanonicalTreeParser(c.getTree(), repo.newObjectReader());
                df.format(git.diff().setOldTree(ot).setNewTree(nt).call());
                df.close();
                sb.append(out.toString("UTF-8"));
            }
            walk.close();
            return sb.toString();
        } catch (Exception e) {
            return "show 失败: " + SyncCommands.friendly(e);
        } finally {
            GitEngine.get().close(git);
        }
    }

    // ---------- blame (逐行溯源) ----------
    public static String blame(String workTree, String path) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            org.eclipse.jgit.blame.BlameGenerator gen =
                    new org.eclipse.jgit.blame.BlameGenerator(git.getRepository());
            gen.addFile(path);
            org.eclipse.jgit.blame.BlameResult res = gen.computeBlame();
            if (res == null) return "无法 blame（文件不存在或无历史）";
            StringBuilder sb = new StringBuilder(" blame: ").append(path).append("\n\n");
            int n = res.getResultContents() != null ? res.getResultContents().size() : 0;
            for (int i = 0; i < n; i++) {
                RevCommit src = res.getSourceCommit(i);
                String who = src != null ? src.getAuthorIdent().getName() : "?";
                String hash = src != null ? src.getName().substring(0, 7) : "???????";
                String line = res.getResultContents().getString(i);
                sb.append(hash).append(" ").append(pad(who, 12)).append(" | ").append(line).append("\n");
            }
            return sb.toString();
        } catch (Exception e) {
            return "blame 失败: " + SyncCommands.friendly(e);
        } finally {
            GitEngine.get().close(git);
        }
    }

    // ---------- reset ----------
    public static String reset(String workTree, String commit, String mode) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            org.eclipse.jgit.api.ResetCommand.ResetType type;
            if ("hard".equalsIgnoreCase(mode)) type = org.eclipse.jgit.api.ResetCommand.ResetType.HARD;
            else if ("soft".equalsIgnoreCase(mode)) type = org.eclipse.jgit.api.ResetCommand.ResetType.SOFT;
            else type = org.eclipse.jgit.api.ResetCommand.ResetType.MIXED;
            git.reset().setMode(type).setRef(commit == null || commit.isEmpty() ? "HEAD~1" : commit).call();
            return "已 reset(" + type + ") 到: " + commit;
        } catch (Exception e) {
            return "reset 失败: " + SyncCommands.friendly(e);
        } finally {
            GitEngine.get().close(git);
        }
    }

    // ---------- revert ----------
    public static String revert(String workTree, String commit) {
        Git git = null;
        try {
            git = GitEngine.get().open(workTree);
            RevCommit r = git.revert().include(repo(git).resolve(commit)).call();
            return "已生成反向提交: " + r.getName().substring(0, 7) + " " + r.getShortMessage();
        } catch (Exception e) {
            return "revert 失败: " + SyncCommands.friendly(e);
        } finally {
            GitEngine.get().close(git);
        }
    }

    private static Repository repo(Git git) { return git.getRepository(); }

    private static String pad(String s, int n) {
        if (s == null) s = "";
        if (s.length() >= n) return s.substring(0, n);
        StringBuilder sb = new StringBuilder(s);
        while (sb.length() < n) sb.append(' ');
        return sb.toString();
    }
}
