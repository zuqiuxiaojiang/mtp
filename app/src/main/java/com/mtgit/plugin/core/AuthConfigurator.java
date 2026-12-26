package com.mtgit.plugin.core;

import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.transport.CredentialsProvider;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.eclipse.jgit.transport.sshd.JGitSshdSessionFactory;

import java.io.File;
import java.util.ArrayList;

/** 认证装配：SSH SessionFactory + HTTPS CredentialsProvider */
public final class AuthConfigurator {
    private AuthConfigurator() { }

    public static void apply(Repository repo) {
        if (repo == null) return;
        CredHolder d = CredStore.get().load();
        if (d != null && d.isSsh() && d.keyPath != null && !d.keyPath.isEmpty()) {
            try {
                File key = new File(d.keyPath);
                if (key.exists()) repo.setSshSessionFactory(buildSsh(key, d.passphrase));
            } catch (Throwable ignored) { }
        }
    }

    private static org.eclipse.jgit.transport.SshSessionFactory buildSsh(File key, String pass) {
        return new org.eclipse.jgit.transport.sshd.SshdSessionFactoryBuilder()
                .setPreferredAuthentications("publickey")
                .setIdentityProvider(new org.eclipse.jgit.transport.sshd.IdentityKeyProvider() {
                    @Override public java.nio.file.Path getIdentity() { return key.toPath(); }
                    @Override public char[] getIdentityPassword() { return pass == null ? null : pass.toCharArray(); }
                    @Override public java.nio.file.Path getSSHAgent() { return null; }
                })
                .setServerKeyVerifier((clientSession, remoteAddress, serverKey) -> true)
                .build(new org.eclipse.jgit.transport.sshd.JGitKeyCache());
    }

    public static CredentialsProvider https(CredHolder c) {
        if (c != null && c.isHttps()) {
            String u = c.username == null || c.username.isEmpty() ? "git" : c.username;
            return new UsernamePasswordCredentialsProvider(u, c.token == null ? "" : c.token);
        }
        return null;
    }

    /** 根据远程 URL 自动选凭据：SSH 地址用 SSH 配置，HTTPS 地址用令牌 */
    public static CredHolder pick(String remoteUrl) {
        CredHolder d = CredStore.get().load();
        if (d == null) return null;
        if (remoteUrl != null && remoteUrl.toLowerCase().startsWith("git@")) {
            return d.isSsh() ? d : null;
        }
        return d;
    }
}
