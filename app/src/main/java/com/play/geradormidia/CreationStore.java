package com.play.geradormidia;

import android.content.Context;
import android.net.Uri;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Guarda os metadados das criacoes em um arquivo simples dentro do app. */
public class CreationStore {
    private final File dir;
    private final File indexFile;
    private final List<Creation> items = new ArrayList<>();

    public CreationStore(Context ctx) {
        dir = new File(ctx.getFilesDir(), "criacoes");
        if (!dir.exists()) dir.mkdirs();
        indexFile = new File(dir, "index.tsv");
        load();
    }

    public File dir() { return dir; }

    public List<Creation> all() {
        List<Creation> copy = new ArrayList<>(items);
        Collections.sort(copy, new Comparator<Creation>() {
            @Override public int compare(Creation a, Creation b) {
                return Long.compare(b.createdAt, a.createdAt);
            }
        });
        return copy;
    }

    public List<Creation> published() {
        List<Creation> out = new ArrayList<>();
        for (Creation c : all()) {
            if (c.published && !c.reported) out.add(c);
        }
        return out;
    }

    public void add(Creation c) {
        items.add(c);
        save();
    }

    public void remove(Creation c) {
        items.remove(c);
        save();
    }

    public void save() {
        try {
            FileWriter w = new FileWriter(indexFile, false);
            for (Creation c : items) {
                String line = String.join("\t",
                    enc(c.id), enc(c.title), enc(c.prompt), enc(c.kind), enc(c.style),
                    enc(c.filename), enc(c.mime),
                    Long.toString(c.createdAt),
                    Integer.toString(c.likes),
                    c.liked ? "1" : "0",
                    c.published ? "1" : "0",
                    c.reported ? "1" : "0",
                    enc(c.origin));
                w.write(line + "\n");
            }
            w.close();
        } catch (Exception ignored) {
        }
    }

    private void load() {
        items.clear();
        if (!indexFile.exists()) return;
        try {
            BufferedReader r = new BufferedReader(new FileReader(indexFile));
            String line;
            while ((line = r.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] p = line.split("\t", -1);
                if (p.length < 12) continue;
                Creation c = new Creation();
                c.id = dec(p[0]); c.title = dec(p[1]); c.prompt = dec(p[2]);
                c.kind = dec(p[3]); c.style = dec(p[4]); c.filename = dec(p[5]); c.mime = dec(p[6]);
                c.createdAt = parseLong(p[7]); c.likes = (int) parseLong(p[8]);
                c.liked = "1".equals(p[9]); c.published = "1".equals(p[10]); c.reported = "1".equals(p[11]);
                c.origin = p.length >= 13 ? dec(p[12]) : "";
                items.add(c);
            }
            r.close();
        } catch (Exception ignored) {
        }
    }

    private static long parseLong(String s) {
        try { return Long.parseLong(s); } catch (Exception e) { return 0L; }
    }

    private static String enc(String s) {
        return Uri.encode(s == null ? "" : s, "\t\n\r");
    }

    private static String dec(String s) {
        return Uri.decode(s == null ? "" : s);
    }
}
