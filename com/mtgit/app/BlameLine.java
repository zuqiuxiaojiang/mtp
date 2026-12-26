package com.mtgit.app;

/** 逐行追溯结果的一行（JGit 没有公开的 BlameEntry，这里自己封装） */
public class BlameLine {
    public final int line;
    public final String commit;
    public final String author;
    public final String date;
    public final String content;

    public BlameLine(int line, String commit, String author, String date, String content) {
        this.line = line;
        this.commit = commit;
        this.author = author;
        this.date = date;
        this.content = content;
    }

    @Override
    public String toString() {
        return String.format("%4d  %s  %-12s %s", line, commit, author, content);
    }
}
