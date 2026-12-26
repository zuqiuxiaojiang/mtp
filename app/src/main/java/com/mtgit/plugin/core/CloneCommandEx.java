package com.mtgit.plugin.core;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.lib.ProgressMonitor;

import java.io.File;

/** 克隆（HTTPS/SSH），进度可输出到回调 */
public final class CloneCommandEx {
    public interface Sink { void log(String line); }
    private CloneCommandEx() { }

    public static String clone(String remoteUrl, String destDir, String branch, Sink sink) {
        File out = new File(destDir);
        if (out.exists() && out.isDirectory() && out.list() != null && out.list().length > 0)
            return "克隆失败：目标目录非空";
        Git git = null;
        try {
            ProgressMonitor pm = new ProgressMonitor() {
                private String cur;
                @Override public void beginTask(String title, int total) { if (title != null) { cur = title; if (sink != null) sink.log(title); } }
                @Override public void update(int c) { }
                @Override public void endTask() { }
                @Override public boolean isCancelled() { return false; }
                @Override public int getPercentage() { return -1; }
                @Override public void showDuration(boolean enabled) { }
                @Override public void start(int totalTasks) { }
            };
            org.eclipse.jgit.api.CloneCommand cmd = Git.cloneRepository().setURI(remoteUrl)
                    .setDirectory(out).setProgressMonitor(pm).setCloneAllBranches(false)
                    .setCredentialsProvider(AuthConfigurator.https(AuthConfigurator.pick(remoteUrl)));
            if (branch != null && !branch.isEmpty()) cmd.setBranch(branch);
            CredHolder c = AuthConfigurator.pick(remoteUrl);
            if (c != null && c.isSsh()) cmd.setTransportConfigCallback(
                    new org.eclipse.jgit.transport.SshTransportConfigCallbackAdapter(AuthConfigurator.buildSshFactory(c)));
            git = cmd.call();
            return "克隆完成: " + out.getAbsolutePath() + "\n分支: " + git.getRepository().getBranch();
        } catch (Exception e) {
            return "克隆失败: " + SyncCommands.friendly(e);
        } finally { if (git != null) git.close(); }
    }
}
