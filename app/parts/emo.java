
/** Emoji: ma {eN} trong van ban duoc ve bang anh sprite (du lieu Emoji Viewer). */
final class Emo {
    static Object owner;
    static boolean ready, bad;
    static int count;
    static byte[] grp;
    static int[] art;
    static int[] tabIcon = new int[9];
    static String[] code;
    static String[] nm, wd;
    static int nmLang = -1;
    static int[] cNo = {-1, -1, -1}, cSz = new int[3];
    static Image[] cImg = new Image[3];
    static int cNext;
    static final int[] HEARTS = {145, 147, 148, 149, 150, 152, 153, 154, 156};

    static java.io.DataInputStream open(String path) {
        return new java.io.DataInputStream(owner.getClass().getResourceAsStream(path));
    }

    static void init() {
        if (ready || bad) return;
        try {
            java.io.DataInputStream in = open("/e.dat");
            count = in.readUnsignedShort();
            int total = in.readUnsignedShort();
            grp = new byte[count];
            art = new int[count];
            for (int i = 0; i < count; i++) {
                grp[i] = in.readByte();
                art[i] = in.readUnsignedShort();
                int nt = in.readUnsignedByte();
                for (int k = 0; k < nt; k++) in.readByte();
            }
            code = new String[total];
            for (int i = 0; i < total; i++) code[i] = in.readUTF();
            for (int t = 0; t < 9; t++) tabIcon[t] = -1;
            for (int i = 0; i < count; i++) { int gg = grp[i]; if (gg >= 0 && gg < 9 && tabIcon[gg] < 0) tabIcon[gg] = i; }
            for (int t = 0; t < 9; t++) if (tabIcon[t] < 0) tabIcon[t] = 0;
            in.close();
            ready = true;
        } catch (Throwable e) { bad = true; }
    }

    static int sz(Font f) {
        int h = f.getHeight();
        return h < 12 ? 12 : (h > 24 ? 24 : h);
    }

    static String tok(int idx) { return "{e" + idx + "}"; }

    /** Cuoi ma {eN} bat dau o i, hoac -1. */
    static int tokEnd(String s, int i) {
        int n = s.length();
        if (i + 3 >= n || s.charAt(i) != '{' || s.charAt(i + 1) != 'e') return -1;
        int j = i + 2;
        while (j < n && j < i + 7 && s.charAt(j) >= '0' && s.charAt(j) <= '9') j++;
        if (j == i + 2 || j >= n || s.charAt(j) != '}') return -1;
        return j + 1;
    }

    static boolean has(String s) { return s != null && s.indexOf("{e") >= 0; }

    static int idxOf(String s, int i, int e) {
        try { return Integer.parseInt(s.substring(i + 2, e - 1)); } catch (Exception x) { return 0; }
    }

    static int width(Font f, String s) {
        if (!has(s)) return f.stringWidth(s);
        init();
        int w = 0, a = 0, n = s.length(), z = sz(f) + 1;
        for (int i = 0; i < n; ) {
            int e = s.charAt(i) == '{' ? tokEnd(s, i) : -1;
            if (e < 0) { i++; continue; }
            if (i > a) w += f.stringWidth(s.substring(a, i));
            w += z; i = e; a = e;
        }
        if (a < n) w += f.stringWidth(s.substring(a));
        return w;
    }

    /** Ve mot dong (neo tren-trai); phong chu da duoc dat san. */
    static void draw(Graphics g, Font f, String s, int x, int y) {
        if (!has(s)) { g.drawString(s, x, y, Graphics.TOP | Graphics.LEFT); return; }
        init();
        int a = 0, n = s.length(), z = sz(f), fh = f.getHeight();
        for (int i = 0; i < n; ) {
            int e = s.charAt(i) == '{' ? tokEnd(s, i) : -1;
            if (e < 0) { i++; continue; }
            if (i > a) { String t = s.substring(a, i); g.drawString(t, x, y, Graphics.TOP | Graphics.LEFT); x += f.stringWidth(t); }
            icon(g, idxOf(s, i, e), x, y + (fh - z) / 2, z);
            x += z + 1; i = e; a = e;
        }
        if (a < n) g.drawString(s.substring(a), x, y, Graphics.TOP | Graphics.LEFT);
    }

    static void drawG(Graphics g, String s, int x, int y) { draw(g, g.getFont(), s, x, y); }

    static void drawAnch(Graphics g, Font f, String s, int x, int y, int anchor) {
        int w = width(f, s);
        if ((anchor & Graphics.HCENTER) != 0) x -= w / 2; else if ((anchor & Graphics.RIGHT) != 0) x -= w;
        draw(g, f, s, x, y);
    }

    /** Cat doan chu de khong vuot qua maxW, khong cat giua ma. */
    static String clip(String s, Font f, int maxW) {
        if (width(f, s) <= maxW) return s;
        int n = s.length();
        while (n > 1 && width(f, s.substring(0, n)) + f.stringWidth("..") > maxW) n--;
        int k = s.lastIndexOf('{', n - 1);
        if (k >= 0 && k < n && s.charAt(k) == '{' && tokEnd(s, k) > n) n = k;
        return s.substring(0, n) + "..";
    }

    /** Vi tri cat an toan (khong giua ma) khi be tu qua dai. */
    static int safeCut(String s, int n) {
        int k = s.lastIndexOf('{', n - 1);
        if (k > 0 && k < n && tokEnd(s, k) > n) return k;
        return n;
    }

    static Image sheet(int n, int size) {
        for (int i = 0; i < 3; i++) if (cNo[i] == n && cSz[i] == size && cImg[i] != null) return cImg[i];
        Image src;
        try { src = Image.createImage("/s/" + n + ".png"); } catch (Throwable e) { return null; }
        Image out = src;
        if (size != 24) {
            try {
                int[] in = new int[192 * 192];
                src.getRGB(in, 0, 192, 0, 0, 192, 192);
                int dw = size * 8;
                int[] o = new int[dw * dw];
                for (int cy = 0; cy < 8; cy++) for (int cx = 0; cx < 8; cx++)
                    for (int dy = 0; dy < size; dy++) {
                        int y0 = dy * 24 / size, y1 = ((dy + 1) * 24 + size - 1) / size; if (y1 > 24) y1 = 24; if (y1 <= y0) y1 = y0 + 1;
                        for (int dx = 0; dx < size; dx++) {
                            int x0 = dx * 24 / size, x1 = ((dx + 1) * 24 + size - 1) / size; if (x1 > 24) x1 = 24; if (x1 <= x0) x1 = x0 + 1;
                            int sa = 0, sr = 0, sg = 0, sb = 0, c = 0;
                            for (int yy = y0; yy < y1; yy++) for (int xx = x0; xx < x1; xx++) {
                                int p = in[(cy * 24 + yy) * 192 + cx * 24 + xx], al = (p >> 24) & 255;
                                sa += al; sr += ((p >> 16) & 255) * al; sg += ((p >> 8) & 255) * al; sb += (p & 255) * al; c++;
                            }
                            int px = 0;
                            if (sa > 0) px = ((sa / c) << 24) | ((sr / sa) << 16) | ((sg / sa) << 8) | (sb / sa);
                            o[(cy * size + dy) * dw + cx * size + dx] = px;
                        }
                    }
                in = null;
                out = Image.createRGBImage(o, dw, dw, true);
                o = null;
            } catch (Throwable e) { out = src; size = 24; }
        }
        int k = cNext; cNext = (cNext + 1) % 3;
        cNo[k] = n; cSz[k] = size; cImg[k] = out;
        return out;
    }

    static void icon(Graphics g, int idx, int x, int y, int size) {
        try {
            if (!ready) init();
            if (!ready || idx < 0 || idx >= count) return;
            int a = art[idx];
            Image im = sheet(a / 64, size);
            if (im == null) return;
            int s = im.getWidth() / 8, k = a % 64;
            g.drawRegion(im, (k % 8) * s, (k / 8) * s, s, s, 0, x, y, Graphics.TOP | Graphics.LEFT);
        } catch (Throwable e) {}
    }

    static int heart(int i) { return HEARTS[i % HEARTS.length]; }

    // ---- ten emoji (tim kiem) ----
    static void loadNames(int lang) {
        if (nmLang == lang && nm != null) return;
        init();
        nm = null; wd = null;
        String f = lang == 0 ? "/n_vi.dat" : "/n_en.dat";
        try {
            java.io.DataInputStream in = open(f);
            String[] a = new String[count], b = new String[count];
            for (int i = 0; i < count; i++) { a[i] = in.readUTF(); b[i] = in.readUTF(); }
            in.close();
            nm = a; wd = b; nmLang = lang;
        } catch (Throwable e) { nm = null; }
    }
}
