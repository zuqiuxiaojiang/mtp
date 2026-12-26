package com.mtgit.plugin.core;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.lib.RepositoryBuilder;
import org.eclipse.jgit.lib.StoredConfig;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** 统一管理仓库打开/初始化/关闭 */
public final class GitEngine {
    private static final GitEngine INSTANCE = new GitEngine();
    private GitEngine() { }
    public static GitEngine get() { return INSTANCE; }

    public static boolean isRepo(String dir) {
        if (dir == null || dir.isEmpty()) return false;
        File f = new File(dir);
        if (new File(f, ".git").exists()) return true;
        try { new RepositoryBuilder().setWorkTree(f).setMustExist(true).build().close(); return true; } catch (Exception ignored) { }
        try { new RepositoryBuilder().setGitDir(f).setMustExist(true).build().close(); return true; } catch (Exception ignored) { }
        return false;
    }

    /** 找仓库根（向上查找 .git），找不到返回 null */
    public static String findRoot(String dir) {
        File f = new File(dir == null ? "." : dir);
        while (f != null) {
            if (new File(f, ".git").exists()) return f.getAbsolutePath();
            f = f.getParentFile();
        }
        return null;
    }

    public Git open(String workTree) throws Exception {
        Repository repo = new RepositoryBuilder().setWorkTree(new File(workTree)).setMustExist(true).build();
        Git git = new Git(repo);
        AuthConfigurator.apply(repo);
        return git;
    }

    public boolean init(String dir) {
        Git git = null;
        try {
            git = Git.init().setDirectory(new File(dir)).call();
            AuthConfigurator.apply(git.getRepository());
            return true;
        } catch (Exception e) { return false; }
        finally { close(git); }
    }

    public void close(Git git) {
        if (git == null) return;
        try { git.getRepository().close(); } catch (Throwable ignored) { }
        try { git.close(); } catch (Throwable ignored) { }
    }

    public List<String> remotes(Repository repo) throws Exception {
        List<String> list = new ArrayList<>();
        if (repo == null) return list;
        StoredConfig cfg = repo.getConfig();
        list.addAll(cfg.getSubsections("remote"));
        return list;
    }

    /** 删除未跟踪文件（不含 gitignore 忽略的） */
    public static boolean clean(String workTree) {
        try (Repository repo = open(workTree)) {
            if (repo == null) return false;
            new org.eclipse.jgit.api.Git(repo).clean().setCleanDirectories(true).setIgnoreFailures(true).call();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
