    static String sub2(Entry e) {
        StringBuffer sb = new StringBuffer();
        String k = kindLabel(e.kind);
        if (k.length() > 0) sb.append(k);
        if (e.res.length() > 0) { if (sb.length() > 0) sb.append(" · "); sb.append(e.res); }
        if (e.by.length() > 0) { if (sb.length() > 0) sb.append(" · "); sb.append(e.by); }
        return sb.toString();
    }

