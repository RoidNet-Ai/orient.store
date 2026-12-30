package com.orient.store;

import java.util.ArrayList;
import java.util.List;

/** Simple offline storage format. No network, no account, no tracking. */
public class ItemCodec {
    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n");
    }
    private static String unesc(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                b.append(n == 't' ? '\t' : n == 'n' ? '\n' : n);
            } else b.append(c);
        }
        return b.toString();
    }
    public static String encode(List<Item> items) {
        StringBuilder b = new StringBuilder();
        for (Item it : items) {
            b.append(it.id).append('\t').append(esc(it.name)).append('\t')
             .append(it.qty).append('\t').append(esc(it.category)).append('\t')
             .append(esc(it.note)).append('\t').append(it.done ? '1' : '0').append('\n');
        }
        return b.toString();
    }
    public static List<Item> decode(String data) {
        List<Item> out = new ArrayList<>();
        if (data == null || data.isEmpty()) return out;
        for (String line : data.split("\n")) {
            if (line.isEmpty()) continue;
            String[] p = line.split("\t", -1);
            if (p.length < 6) continue;
            try {
                out.add(new Item(Long.parseLong(p[0]), unesc(p[1]),
                        Math.max(1, Integer.parseInt(p[2])), unesc(p[3]), unesc(p[4]), "1".equals(p[5])));
            } catch (NumberFormatException ignored) { }
        }
        return out;
    }
    /** Open items first, bought items last; stable within each group. */
    public static List<Item> sorted(List<Item> items) {
        List<Item> out = new ArrayList<>();
        for (Item it : items) if (!it.done) out.add(it);
        for (Item it : items) if (it.done) out.add(it);
        return out;
    }
}
