package com.mtgit.app;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Properties;

/** 凭据存储：保存在 MT 插件私有目录，支持 HTTPS 令牌与 SSH。 */
public final class Auth {

    private static final String FILE = "git_auth.properties";

    private static File store() {
        File d = new File("/data/data/bin.mt.plus/files/mt_git_plugin");
        if (!d.exists()) {
            // 若路径不可写，退化为仓库上级目录
            d = new File(System.getProperty("java.io.tmpdir", "/data/local/tmp"), "mt_git_plugin");
        }
        if (!d.exists()) d.mkdirs();
        return new File(d, FILE);
    }

    public static void save(String user, String token, String sshKey, String knownHosts) throws Exception {
        Properties p = new Properties();
        if (user != null) p.setProperty("user", user);
        if (token != null) p.setProperty("pass", token);
        if (sshKey != null) p.setProperty("ssh", sshKey);
        if (knownHosts != null) p.setProperty("known_hosts", knownHosts);
        try (java.io.Writer w = Files.newBufferedWriter(store().toPath(), StandardCharsets.UTF_8)) {
            p.store(w, "MT Git Plugin credentials");
        }
    }

    public static String load(String key) {
        try {
            File f = store();
            if (!f.exists()) return null;
            Properties p = new Properties();
            try (java.io.Reader r = Files.newBufferedReader(f.toPath(), StandardCharsets.UTF_8)) {
                p.load(r);
            }
            String v = p.getProperty(key);
            return (v == null || v.isEmpty()) ? null : v;
        } catch (Exception e) {
            return null;
        }
    }

    /** 常用平台令牌申请页。 */
    public static String tokenUrl(String platform) {
        if (platform == null) return null;
        switch (platform.toLowerCase()) {
            case "github": return "https://github.com/settings/tokens/new?scopes=repo&description=MT-Git";
            case "gitee": return "https://gitee.com/personal_access_tokens";
            case "gitlab": return "https://gitlab.com/-/user_settings/personal_access_tokens";
            case "gitea": return "https://gitea.com/user/settings/applications";
            case "coding": return "https://coding.net/user/setting/access-token";
            default: return null;
        }
    }

    private Auth() {
    }
}
