package com.mtgit.plugin.core;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 常用 Git 平台预设：一眼识别域名、给出令牌申请地址、SSH 指纹等。
 * 用于认证引导与远程地址快速拼接。
 */
public final class GitPlatforms {

    public static class Platform {
        public final String key;
        public final String name;
        public final String domain;
        public final String tokenUrl;   // 个人访问令牌申请页
        public final String sshHost;    // SSH host（用于 known_hosts 提示）
        public final String sshFingerprint;

        Platform(String key, String name, String domain, String tokenUrl, String sshHost, String fp) {
            this.key = key; this.name = name; this.domain = domain;
            this.tokenUrl = tokenUrl; this.sshHost = sshHost; this.sshFingerprint = fp;
        }
    }

    private static final Map<String, Platform> MAP = new LinkedHashMap<>();

    static {
        put(new Platform("github", "GitHub", "github.com",
                "https://github.com/settings/tokens", "github.com",
                "SHA256:+DiY3wvvV6TuJJhbpZisF/zLDA0zPMSvHdkr4UvCOqU"));
        put(new Platform("gitee", "Gitee", "gitee.com",
                "https://gitee.com/profile/personal_access_tokens", "gitee.com",
                "SHA256:8VJxh78kbQ6Fd2RSQQJlIxS453I3zJ+gjW3yX7r6g9OE"));
        put(new Platform("gitlab", "GitLab", "gitlab.com",
                "https://gitlab.com/-/profile/personal_access_tokens", "gitlab.com",
                "SHA256:ROQFvPThGrW4RuWLoL9tq9I9zJ42fK4XywyRtbOz/EQ"));
        put(new Platform("gitea", "Gitea(通用)", "",
                "", "", ""));
        put(new Platform("coding", "Coding", "coding.net",
                "https://coding.net/user/account/setting/tokens", "git.coding.net", ""));
        put(new Platform("custom", "自定义/自建", "", "", "", ""));
    }

    private static void put(Platform p) { MAP.put(p.key, p); }

    public static String[] platformKeys() { return MAP.keySet().toArray(new String[0]); }

    public static String[] platformNames() {
        String[] ks = platformKeys();
        String[] ns = new String[ks.length];
        for (int i = 0; i < ks.length; i++) ns[i] = MAP.get(ks[i]).name;
        return ns;
    }

    public static int indexOf(String key) {
        int i = 0;
        for (String k : MAP.keySet()) { if (k.equals(key)) return i; i++; }
        return 0;
    }

    public static Map<String, Platform> all() { return MAP; }

    public static Platform get(String key) { return MAP.get(key); }

    /** 依据远程 URL 猜测平台 */
    public static Platform detect(String url) {
        if (url == null) return get("custom");
        String u = url.toLowerCase();
        for (Platform p : MAP.values()) {
            if (!p.domain.isEmpty() && u.contains(p.domain)) return p;
        }
        return get("custom");
    }

    /** 把一个仓库的 HTTPS 地址拼出来（便于克隆引导） */
    public static String httpsUrl(String platformKey, String ownerRepo) {
        Platform p = get(platformKey);
        if (p == null || p.domain.isEmpty()) return ownerRepo;
        return "https://" + p.domain + "/" + ownerRepo + ".git";
    }
}
