package com.mtgit.plugin.core;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

/** 凭据存插件私有目录 credentials.json（明文，仅本机） */
public final class CredStore {
    private static final CredStore INSTANCE = new CredStore();
    private static final String FILE = "credentials.json";
    private File dir;
    private CredStore() { }
    public static CredStore get() { return INSTANCE; }

    public void init(File pluginFilesDir) { this.dir = pluginFilesDir; }

    private File file() { return new File(dir, FILE); }

    public CredHolder load() {
        try {
            File f = file();
            if (!f.exists()) return null;
            byte[] b = new byte[(int) f.length()];
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            int n = in.read(b); in.close();
            JSONObject o = new JSONObject(new String(b, 0, n, StandardCharsets.UTF_8));
            String t = o.optString("type", "NONE");
            if ("HTTPS".equals(t)) return CredHolder.https(o.optString("username"), o.optString("token"));
            if ("SSH".equals(t)) return CredHolder.ssh(o.optString("keyPath"), o.optString("passphrase"));
        } catch (Throwable ignored) { }
        return null;
    }

    public void save(CredHolder c) {
        try {
            JSONObject o = new JSONObject();
            o.put("type", c == null ? "NONE" : c.type.name());
            if (c != null) {
                o.put("username", c.username);
                o.put("token", c.token);
                o.put("keyPath", c.keyPath);
                o.put("passphrase", c.passphrase);
            }
            if (dir != null && !dir.exists()) dir.mkdirs();
            FileOutputStream fos = new FileOutputStream(file());
            fos.write(o.toString().getBytes(StandardCharsets.UTF_8));
            fos.close();
        } catch (Throwable ignored) { }
    }

    public void clear() { save(CredHolder.none()); }
}
