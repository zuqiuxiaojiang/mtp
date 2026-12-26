package com.mtgit.app;

import java.io.File;
import java.io.RandomAccessFile;
import java.nio.channels.FileLock;
import java.util.HashMap;
import java.util.Map;

/** 极简凭据存储：~/.mtgit/cred.properties（仅本机明文，便于手机端无交互使用） */
public final class CredStore {

    private CredStore() {}

    public static File dir() {
        String base = System.getenv("MT_DATA");
        File d = base != null && !base.isEmpty() ? new File(base, ".mtgit")
                                                 : new File(System.getProperty("user.home", "."), ".mtgit");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static File path() {
        return new File(dir(), "cred.properties");
    }

    public static void save(String user, String pass) {
        Map<String, String> m = load();
        m.put("user", user == null ? "" : user);
        m.put("pass", pass == null ? "" : pass);
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : m.entrySet()) {
            sb.append(e.getKey()).append('=').append(e.getValue().replace("\n", "")).append('\n');
        }
        try (RandomAccessFile f = new RandomAccessFile(path(), "rw"); FileLock l = f.getChannel().lock()) {
            f.setLength(0);
            f.write(sb.toString().getBytes("UTF-8"));
        } catch (Throwable ignored) {
        }
    }

    public static String get(String key) {
        return load().get(key);
    }

    private static Map<String, String> load() {
        Map<String, String> m = new HashMap<>();
        File f = path();
        if (!f.exists()) return m;
        try (RandomAccessFile raf = new RandomAccessFile(f, "r"); FileLock l = raf.getChannel().lock(0, Long.MAX_VALUE, true)) {
            raf.seek(0);
            byte[] b = new byte[(int) raf.length()];
            raf.readFully(b);
            for (String line : new String(b, "UTF-8").split("\\r?\\n")) {
                int i = line.indexOf('=');
                if (i > 0) m.put(line.substring(0, i).trim(), line.substring(i + 1));
            }
        } catch (Throwable ignored) {
        }
        return m;
    }
}
