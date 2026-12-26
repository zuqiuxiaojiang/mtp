package com.mtgit.plugin.core;

/** 凭据：HTTPS（用户名+令牌）或 SSH（私钥） */
public class CredHolder {
    public enum Type { NONE, HTTPS, SSH }
    public Type type = Type.NONE;
    public String username;
    public String token;
    public String keyPath;
    public String passphrase;

    public static CredHolder none() { return new CredHolder(); }
    public static CredHolder https(String u, String t) {
        CredHolder c = new CredHolder(); c.type = Type.HTTPS; c.username = u; c.token = t; return c;
    }
    public static CredHolder ssh(String k, String p) {
        CredHolder c = new CredHolder(); c.type = Type.SSH; c.keyPath = k; c.passphrase = p; return c;
    }
    public boolean isHttps() { return type == Type.HTTPS; }
    public boolean isSsh() { return type == Type.SSH; }
}
