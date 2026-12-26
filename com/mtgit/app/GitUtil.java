package com.mtgit.app;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.lib.*;
import org.eclipse.jgit.revwalk.*;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;
import org.eclipse.jgit.transport.*;
import org.eclipse.jgit.treewalk.TreeWalk;
import org.eclipse.jgit.treewalk.filter.PathFilter;

import java.io.File;
import java.util.*;

/** 无状态静态工具：仓库定位、只读查询、格式化 */
public final class GitUtil {

    private GitUtil() {}

    /** 从任意子目录向上找 .git，返回仓库根 */
    public static File findRoot(File start) {
        File d = start == null ? new File(".") : start;
        while (d != null) {
            if (new File(d, ".git").exists()) return d;
            d = d.getParentFile();
        }
        return null;
    }

    public static Repository open(File root) throws Exception {
        return new FileRepositoryBuilder()
                .setGitDir(new File(root, ".git"))
                .readEnvironment().findGitDir().build();
    }

    public static String head(Repository repo) throws Exception {
        Ref r = repo.findRef("HEAD");
        if (r == null) return "(无)";
        return r.isSymbolic() ? r.getTarget().getName() : r.getObjectId().name();
    }

    public static String currentBranch(Repository repo) throws Exception {
        return repo.getBranch();
    }

    /** 短状态：M/A/D/?? 等 */
    public static List<String> status(File root) throws Exception {
        try (Repository repo = open(root); Git g = new Git(repo)) {
            List<String> out = new ArrayList<>();
            for (org.eclipse.jgit.api.Status.StatusEntry e :
                    g.status().call().getAdded().isEmpty()
                            ? Collections.<org.eclipse.jgit.api.Status.StatusEntry>emptyList()
                            : Collections.<org.eclipse.jgit.api.Status.StatusEntry>emptyList()) {
                out.add(e.toString());
            }
            org.eclipse.jgit.api.Status s = g.status().call();
            for (String f : s.getAdded()) out.add("A  " + f);
            for (String f : s.getChanged()) out.add("M  " + f);
            for (String f : s.getModified()) out.add("M  " + f);
            for (String f : s.getRemoved()) out.add("D  " + f);
            for (String f : s.getMissing()) out.add("D  " + f);
            for (String f : s.getUntracked()) out.add("?? " + f);
            for (String f : s.getUncommittedChanges()) out.add("MM " + f);
            for (String f : s.getConflicting()) out.add("UU " + f);
            return out;
        }
    }

    public static List<String> log(File root, int max) throws Exception {
        try (Repository repo = open(root)) {
            try (RevWalk walk = new RevWalk(repo)) {
                walk.markStart(walk.parseCommit(repo.resolve("HEAD")));
                List<String> out = new ArrayList<>();
                for (RevCommit c : walk) {
                    if (max-- <= 0) break;
                    out.add(c.getName().substring(0, 7) + " "
                            + c.getAuthorIdent().getName() + " "
                            + new Date(c.getCommitTime() * 1000L) + " "
                            + c.getShortMessage());
                }
                return out;
            }
        }
    }

    public static List<String> branches(File root) throws Exception {
        try (Repository repo = open(root)) {
            List<String> out = new ArrayList<>();
            for (Ref r : repo.getRefDatabase().getRefsByPrefix(Constants.R_HEADS)) {
                out.add((r.getName().equals(repo.findRef("HEAD").getTarget().getName()) ? "* " : "  ")
                        + r.getName().substring(Constants.R_HEADS.length()));
            }
            return out;
        }
    }

    public static List<String> tags(File root) throws Exception {
        try (Repository repo = open(root)) {
            List<String> out = new ArrayList<>();
            for (Ref r : repo.getRefDatabase().getRefsByPrefix(Constants.R_TAGS)) {
                out.add(r.getName().substring(Constants.R_TAGS.length()));
            }
            return out;
        }
    }

    public static List<String> remotes(File root) throws Exception {
        try (Repository repo = open(root)) {
            List<String> out = new ArrayList<>();
            for (String n : repo.getRemoteNames()) {
                out.add(n + "\t" + repo.getConfig().getString("remote", n, "url"));
            }
            return out;
        }
    }

    public static List<String> stashList(File root) throws Exception {
        try (Repository repo = open(root)) {
            List<String> out = new ArrayList<>();
            for (Ref r : repo.getRefDatabase().getRefsByPrefix(Constants.R_STASH)) {
                out.add(r.getName().substring(Constants.R_STASH.length()) + " " + repo.parseCommit(r.getObjectId()).getShortMessage());
            }
            return out;
        }
    }

    public static String diff(File root, String spec) throws Exception {
        try (Repository repo = open(root)) {
            StringBuilder sb = new StringBuilder();
            ObjectId tree = spec == null || spec.isEmpty()
                    ? null : repo.resolve(spec + "^{tree}");
            if (tree == null) tree = repo.resolve("HEAD^{tree}");
            ObjectId head = repo.resolve("HEAD^{tree}");
            try (TreeWalk tw = new TreeWalk(repo)) {
                tw.setRecursive(true);
                tw.addTree(head);
                tw.addTree(tree);
                while (tw.next()) {
                    sb.append(tw.getPathString()).append('\n');
                }
            }
            return sb.toString();
        }
    }

    /** 解析别名：github / gitee / gitlab / gitea / coding，或返回原值 */
    public static String hostOf(String key) {
        if (key == null) return "github";
        switch (key.toLowerCase()) {
            case "gitee": return "https://gitee.com";
            case "gitlab": return "https://gitlab.com";
            case "gitea": return "https://gitea.com";
            case "coding": return "https://e.coding.net";
            case "github": return "https://github.com";
            default: return key;
        }
    }

    /** 各平台申请令牌页 */
    public static String tokenPage(String key) {
        String h = hostOf(key);
        if (h.contains("gitee")) return "https://gitee.com/profile/personal_access_tokens";
        if (h.contains("gitlab")) return "https://gitlab.com/-/user_settings/personal_access_tokens";
        if (h.contains("coding")) return "https://e.coding.net/user/setting/access-token";
        if (h.contains("gitea")) return h + "/user/settings/applications";
        return "https://github.com/settings/tokens/new";
    }

    public static CredentialsProvider cred(final String user, final String pass) {
        return new UsernamePasswordCredentialsProvider(
                user == null ? "" : user, pass == null ? "" : pass);
    }
}
