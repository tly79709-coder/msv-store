import javax.microedition.midlet.*;
import javax.microedition.lcdui.*;
import javax.microedition.io.*;
import javax.microedition.io.file.*;
import javax.microedition.media.*;
import javax.microedition.media.control.*;
import javax.microedition.rms.*;
import java.io.*;
import java.util.Vector;
import java.util.Enumeration;
import java.util.Calendar;

/**
 * MSV store 2.1 - kho ung dung cho Nokia S60 / S40 va may cam ung (J2ME, MIDP 2.0, CLDC 1.0).
 * Khong dung so thuc (CLDC 1.0 khong co float).
 */
public class StoreMIDlet extends MIDlet implements CommandListener {
    static final String HOST = "wap-api.appstorenokia.workers.dev";
    static final String VERSION = "2.1";
    static final String UA = "Profile/MIDP-2.0 Configuration/CLDC-1.0";
    static final int T_SIS = 0, T_JAR = 1, T_VID = 2, T_MUS = 3, T_IMG = 4, T_AI = 5, T_MSG = 6, T_UP = 7;
    static final String[] CATS = {"sis", "jar", "videos", "music", "photos", "", "", ""};
    static final String[] LANG_NAMES = {"Tiếng Việt", "English", "Bahasa Indonesia", "Español", "Português", "Русский", "Türkçe"};
    static final String[] SIZES = {"128x128", "128x160", "176x208", "240x320", "320x240", "360x640", "480x800"};
    static final String[] KINDS = {"game", "app", "theme", "other"};
    static final char SEP = (char) 1;

    static boolean night, admin, useHttp = true, introSeen;
    static int lang, accent, myAv;
    static String token = "", email = "", uid = "", uname = "", pw = "", lastErr = "", drive = "";
    static Image myAvatar;
    static int dlDone, dlTotal;
    static Canvas prog;
    static int BG, CARD, TXT, SUB, ACC, ACC2, ONACC, H1, H2, DIV, SEL;
    static Vector hist = new Vector();

    Display display; MainCanvas main; LoadCanvas loader; AuthCanvas auth;
    TextBox box; int boxMode; List files; Vector fileNames = new Vector(); String filePath = "";
    Command cBack, cOk, cSend;
    Form upForm; TextField fTitle, fDesc;
    String upPath = "", upExt = "", upKind = "", upRes = "", upTitle = "", upDesc = "";
    int fTab;

    public void startApp() {
        if (display == null) {
            display = Display.getDisplay(this); Emo.owner = this;
            loadCfg(); theme();
            main = new MainCanvas(this);
            loader = new LoadCanvas(this);
            display.setCurrent(loader);
        } else if (display.getCurrent() == null) display.setCurrent(main);
    }
    public void pauseApp() {}
    public void destroyApp(boolean u) {}

    // ================= tien ich =================
    /** Dich: vi = tieng Viet, e = tieng Anh (cung la khoa tra bang cho cac ngon ngu khac). */
    static String tr(String vi, String e) {
        if (lang == 0) return vi;
        if (lang == 1) return e;
        for (int i = 0; i < L.length; i++) {
            if (L[i][0].equals(e)) { String t = lang - 1 < L[i].length ? L[i][lang - 1] : null; return t != null && t.length() > 0 ? t : e; }
        }
        return e;
    }
    static String p2(int n) { return n < 10 ? "0" + n : "" + n; }
    static String fmtSize(int kb) { if (kb >= 1024) { int t = kb * 10 / 1024; return (t / 10) + "." + (t % 10) + " MB"; } return kb + " KB"; }
    static String[] split(String s, char ch) {
        Vector v = new Vector(); int p = 0, i;
        while ((i = s.indexOf(ch, p)) >= 0) { v.addElement(s.substring(p, i)); p = i + 1; }
        v.addElement(s.substring(p));
        String[] r = new String[v.size()]; v.copyInto(r); return r;
    }
    static byte[] utf8(String s) { try { return s.getBytes("UTF-8"); } catch (Exception e) { return s.getBytes(); } }
    static String str(byte[] b) { try { return new String(b, "UTF-8"); } catch (Exception e) { return new String(b); } }
    static String enc(String s) {
        byte[] b = utf8(s); StringBuffer sb = new StringBuffer();
        for (int i = 0; i < b.length; i++) {
            int c = b[i] & 0xFF;
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '-' || c == '_' || c == '.') sb.append((char) c);
            else { sb.append('%'); sb.append("0123456789ABCDEF".charAt(c >> 4)); sb.append("0123456789ABCDEF".charAt(c & 15)); }
        }
        return sb.toString();
    }
    static String oneLine(String s) { return s.replace('\n', ' ').replace('\r', ' '); }
    static String noSep(String s) { return s.replace(SEP, ' ').replace('|', ' '); }
    static String sanitize(String s) {
        StringBuffer b = new StringBuffer();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')) b.append(c);
            else if (c == ' ' || c == '-' || c == '_') b.append('_');
        }
        String r = b.toString(); if (r.length() == 0) r = "file"; if (r.length() > 24) r = r.substring(0, 24); return r;
    }
    static String catOf(String e) {
        e = e.toLowerCase();
        if (e.equals("sis") || e.equals("sisx") || e.equals("nth") || e.equals("thm")) return "sis";
        if (e.equals("jar") || e.equals("jad") || e.equals("jarx") || e.equals("zip") || e.equals("cab") || e.equals("cod")) return "jar";
        if (e.equals("jpg") || e.equals("jpeg") || e.equals("png") || e.equals("gif")) return "photos";
        if (e.equals("3gp") || e.equals("mp4") || e.equals("mpg") || e.equals("avi")) return "videos";
        if (e.equals("mp3") || e.equals("amr") || e.equals("aac") || e.equals("mid") || e.equals("midi") || e.equals("wav")) return "music";
        return null;
    }
    static String ext2mime(String e) {
        e = e.toLowerCase();
        if (e.equals("3gp")) return "video/3gpp"; if (e.equals("mp4")) return "video/mp4";
        if (e.equals("mp3")) return "audio/mpeg"; if (e.equals("mid") || e.equals("midi")) return "audio/midi";
        if (e.equals("amr")) return "audio/amr"; if (e.equals("wav")) return "audio/x-wav"; if (e.equals("aac")) return "audio/aac";
        return "application/octet-stream";
    }
    static Image img(String p) { try { return Image.createImage(p); } catch (Exception e) { return null; } }
    static String kindLabel(String k) {
        if (k.equals("game")) return "Game"; if (k.equals("app")) return tr("Ứng dụng", "App");
        if (k.equals("theme")) return "Theme"; if (k.equals("other")) return tr("Khác", "Other"); return "";
    }

    // ================= SHA-256 (hash mat khau tren may, khong gui mat khau tho) =================
    static final int[] K256 = {
        0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5,
        0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
        0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
        0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
        0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85,
        0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
        0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
        0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2};
    static int ror(int x, int n) { return (x >>> n) | (x << (32 - n)); }
    static byte[] sha256(byte[] msg) {
        int[] h = {0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a, 0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19};
        int len = msg.length, padLen = ((len + 8) / 64 + 1) * 64;
        byte[] p = new byte[padLen]; System.arraycopy(msg, 0, p, 0, len); p[len] = (byte) 0x80;
        long bits = (long) len * 8;
        for (int i = 0; i < 8; i++) p[padLen - 1 - i] = (byte) (bits >>> (8 * i));
        int[] w = new int[64];
        for (int off = 0; off < padLen; off += 64) {
            for (int i = 0; i < 16; i++) { int o = off + i * 4; w[i] = ((p[o] & 255) << 24) | ((p[o + 1] & 255) << 16) | ((p[o + 2] & 255) << 8) | (p[o + 3] & 255); }
            for (int i = 16; i < 64; i++) {
                int s0 = ror(w[i - 15], 7) ^ ror(w[i - 15], 18) ^ (w[i - 15] >>> 3);
                int s1 = ror(w[i - 2], 17) ^ ror(w[i - 2], 19) ^ (w[i - 2] >>> 10);
                w[i] = w[i - 16] + s0 + w[i - 7] + s1;
            }
            int a = h[0], b = h[1], c = h[2], d = h[3], e = h[4], f = h[5], g = h[6], hh = h[7];
            for (int i = 0; i < 64; i++) {
                int t1 = hh + (ror(e, 6) ^ ror(e, 11) ^ ror(e, 25)) + ((e & f) ^ (~e & g)) + K256[i] + w[i];
                int t2 = (ror(a, 2) ^ ror(a, 13) ^ ror(a, 22)) + ((a & b) ^ (a & c) ^ (b & c));
                hh = g; g = f; f = e; e = d + t1; d = c; c = b; b = a; a = t1 + t2;
            }
            h[0] += a; h[1] += b; h[2] += c; h[3] += d; h[4] += e; h[5] += f; h[6] += g; h[7] += hh;
        }
        byte[] out = new byte[32];
        for (int i = 0; i < 8; i++) { out[i * 4] = (byte) (h[i] >>> 24); out[i * 4 + 1] = (byte) (h[i] >>> 16); out[i * 4 + 2] = (byte) (h[i] >>> 8); out[i * 4 + 3] = (byte) h[i]; }
        return out;
    }
    static String sha256hex(String s) {
        byte[] d = sha256(utf8(s)); StringBuffer sb = new StringBuffer();
        for (int i = 0; i < d.length; i++) { sb.append("0123456789abcdef".charAt((d[i] >> 4) & 15)); sb.append("0123456789abcdef".charAt(d[i] & 15)); }
        return sb.toString();
    }

    // ================= PNG (cho anh dai dien: khong nen, RGB) =================
    static int[] crcTab;
    static int crc(byte[] b, int off, int len, int c) {
        if (crcTab == null) { crcTab = new int[256]; for (int n = 0; n < 256; n++) { int x = n; for (int k = 0; k < 8; k++) x = (x & 1) != 0 ? 0xEDB88320 ^ (x >>> 1) : x >>> 1; crcTab[n] = x; } }
        c = ~c; for (int i = off; i < off + len; i++) c = crcTab[(c ^ b[i]) & 255] ^ (c >>> 8); return ~c;
    }
    static void be32(ByteArrayOutputStream o, int v) { o.write(v >>> 24); o.write(v >>> 16); o.write(v >>> 8); o.write(v); }
    static void chunk(ByteArrayOutputStream o, String type, byte[] d) {
        be32(o, d.length); byte[] tb = utf8(type); byte[] all = new byte[4 + d.length];
        System.arraycopy(tb, 0, all, 0, 4); System.arraycopy(d, 0, all, 4, d.length);
        o.write(all, 0, all.length); be32(o, crc(all, 0, all.length, 0));
    }
    static byte[] png(int[] rgb, int w, int h) {
        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        for (int y = 0; y < h; y++) { raw.write(0); for (int x = 0; x < w; x++) { int c = rgb[y * w + x]; raw.write(c >> 16); raw.write(c >> 8); raw.write(c); } }
        byte[] data = raw.toByteArray();
        ByteArrayOutputStream z = new ByteArrayOutputStream(); z.write(0x78); z.write(0x01);
        int pos = 0;
        while (pos < data.length) {
            int n = Math.min(65535, data.length - pos); boolean last = pos + n >= data.length;
            z.write(last ? 1 : 0); z.write(n & 255); z.write(n >> 8); z.write(~n & 255); z.write((~n >> 8) & 255); z.write(data, pos, n); pos += n;
        }
        int a = 1, b = 0; for (int i = 0; i < data.length; i++) { a = (a + (data[i] & 255)) % 65521; b = (b + a) % 65521; }
        be32(z, (b << 16) | a);
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] sig = {(byte) 137, 80, 78, 71, 13, 10, 26, 10}; o.write(sig, 0, 8);
        ByteArrayOutputStream hd = new ByteArrayOutputStream(); be32(hd, w); be32(hd, h); hd.write(8); hd.write(2); hd.write(0); hd.write(0); hd.write(0);
        chunk(o, "IHDR", hd.toByteArray()); chunk(o, "IDAT", z.toByteArray()); chunk(o, "IEND", new byte[0]);
        return o.toByteArray();
    }
    /** Cat vuong giua anh roi thu nho ve s x s (RGB). */
    static int[] squareThumb(Image src, int s) {
        int w = src.getWidth(), h = src.getHeight(), side = Math.min(w, h), sx = (w - side) / 2, sy = (h - side) / 2;
        int[] row = new int[w]; int[] out = new int[s * s];
        for (int y = 0; y < s; y++) { src.getRGB(row, 0, w, 0, sy + y * side / s, w, 1); for (int x = 0; x < s; x++) out[y * s + x] = row[sx + x * side / s] & 0xFFFFFF; }
        return out;
    }
    static Image circle(int[] rgb, int s) {
        int[] o = new int[s * s]; int r2 = s * s / 4;
        for (int y = 0; y < s; y++) for (int x = 0; x < s; x++) { int dx = 2 * x + 1 - s, dy = 2 * y + 1 - s; if (dx * dx + dy * dy <= s * s) o[y * s + x] = 0xFF000000 | rgb[y * s + x]; }
        return Image.createRGBImage(o, s, s, true);
    }
    static Image avFrom(byte[] d, int s) {
        try { Image im = Image.createImage(d, 0, d.length); return circle(squareThumb(im, s), s); } catch (Throwable t) { return null; }
    }
    static int nameColor(String n) {
        int[] c = {0xD32F2F, 0x1565C0, 0x7B1FA2, 0x6D4C41, 0xC2185B, 0x00796B, 0xEF6C00, 0x3949AB};
        int h = 0; for (int i = 0; i < n.length(); i++) h = h * 31 + n.charAt(i); if (h < 0) h = -h; return c[h % c.length];
    }
    static void avatar(Graphics g, int cx, int cy, int r, Image im, String name) {
        if (im != null) { g.drawImage(im, cx, cy, Graphics.VCENTER | Graphics.HCENTER); return; }
        if (name == null || name.length() == 0) name = "?";
        g.setColor(nameColor(name)); g.fillArc(cx - r, cy - r, 2 * r, 2 * r, 0, 360);
        Font f = r > 14 ? fM() : fB(); g.setFont(f); g.setColor(0xFFFFFF);
        g.drawString(name.substring(0, 1).toUpperCase(), cx, cy - f.getHeight() / 2, Graphics.TOP | Graphics.HCENTER);
    }

    // ================= giao dien: mau, font, ve =================
    static final int[][] PAL = {
        {0xE53935, 0xB71C1C, 0xD32F2F, 0xB71C1C, 0xFDE5E3, 0xFF6B6B, 0xE55555, 0x3B1E21},
        {0x1E88E5, 0x0D47A1, 0x1565C0, 0x0D47A1, 0xDCEBFB, 0x64B5F6, 0x42A5F5, 0x1B2C40},
        {0x8E24AA, 0x4A148C, 0x7B1FA2, 0x4A148C, 0xEDDDF3, 0xCE93D8, 0xBA68C8, 0x2F2036},
        {0x8D6E63, 0x4E342E, 0x6D4C41, 0x4E342E, 0xEFE4DF, 0xBCAAA4, 0xA1887F, 0x2E2522}};
    static void theme() {
        int[] p = PAL[accent < 0 || accent > 3 ? 0 : accent];
        H1 = p[0]; H2 = p[1];
        if (night) { BG = 0x121014; CARD = 0x1C1A1F; TXT = 0xECE8EA; SUB = 0xA39DA3; ACC = p[5]; ACC2 = p[6]; ONACC = 0x1A0E10; DIV = 0x2C292F; SEL = p[7]; }
        else { BG = 0xF7F3F2; CARD = 0xFFFFFF; TXT = 0x241C1C; SUB = 0x74686A; ACC = p[2]; ACC2 = p[3]; ONACC = 0xFFFFFF; DIV = 0xE6DEDD; SEL = p[4]; }
    }
    static Font fS() { return Font.getFont(Font.FACE_PROPORTIONAL, Font.STYLE_PLAIN, Font.SIZE_SMALL); }
    static Font fB() { return Font.getFont(Font.FACE_PROPORTIONAL, Font.STYLE_BOLD, Font.SIZE_SMALL); }
    static Font fM() { return Font.getFont(Font.FACE_PROPORTIONAL, Font.STYLE_BOLD, Font.SIZE_MEDIUM); }
    static void gradient(Graphics g, int x, int y, int w, int h, int c1, int c2) {
        int r1 = (c1 >> 16) & 255, g1 = (c1 >> 8) & 255, b1 = c1 & 255, r2 = (c2 >> 16) & 255, g2 = (c2 >> 8) & 255, b2 = c2 & 255;
        for (int i = 0; i < h; i += 2) {
            g.setColor(r1 + (r2 - r1) * i / h, g1 + (g2 - g1) * i / h, b1 + (b2 - b1) * i / h);
            g.fillRect(x, y + i, w, Math.min(2, h - i));
        }
    }
    static String clip(String s, Font f, int maxW) { return Emo.clip(s, f, maxW); }
    static java.util.Random rng = new java.util.Random();
    static int[] shuffled(int n) { int[] a = new int[n]; for (int i = 0; i < n; i++) a[i] = i; for (int i = n - 1; i > 0; i--) { int j = (rng.nextInt() & 0x7fffffff) % (i + 1); int x = a[i]; a[i] = a[j]; a[j] = x; } return a; }
    static void shuffleVec(java.util.Vector v) { for (int i = v.size() - 1; i > 0; i--) { int j = (rng.nextInt() & 0x7fffffff) % (i + 1); Object x = v.elementAt(i); v.setElementAt(v.elementAt(j), i); v.setElementAt(x, j); } }
    static Vector wrapLines(Font f, String s, int maxW) {
        Vector out = new Vector(); String[] paras = split(s, '\n');
        for (int p = 0; p < paras.length; p++) {
            String[] words = split(paras[p], ' '); String line = "";
            for (int i = 0; i < words.length; i++) {
                String wd = words[i]; String t = line.length() == 0 ? wd : line + " " + wd;
                if (Emo.width(f, t) <= maxW) line = t;
                else {
                    if (line.length() > 0) { out.addElement(line); line = ""; }
                    while (Emo.width(f, wd) > maxW && wd.length() > 1) {
                        int n = wd.length();
                        while (n > 1 && Emo.width(f, wd.substring(0, n)) > maxW) n--;
                        n = Emo.safeCut(wd, n); if (n < 1) n = 1; out.addElement(wd.substring(0, n)); wd = wd.substring(n);
                    }
                    line = wd;
                }
            }
            out.addElement(line);
        }
        return out;
    }
    static void softkeys(Graphics g, int w, int h, String l, String r) {
        g.setColor(CARD); g.fillRect(0, h - 22, w, 22);
        g.setColor(DIV); g.drawLine(0, h - 22, w, h - 22);
        g.setColor(ACC); g.setFont(fB());
        if (l != null) g.drawString(l, 6, h - 19, Graphics.TOP | Graphics.LEFT);
        if (r != null) g.drawString(r, w - 6, h - 19, Graphics.TOP | Graphics.RIGHT);
    }
    static void bar(Graphics g, int x, int y, int w, int h, int track, int fill) {
        g.setColor(track); g.fillRoundRect(x, y, w, h, h, h);
        int fw = dlTotal > 0 ? (int) ((long) w * dlDone / dlTotal) : (w / 4);
        int fx = x;
        if (dlTotal <= 0) fx = x + (dlDone / 128) % (w - fw);
        if (fw < h) fw = h;
        g.setColor(fill); g.fillRoundRect(fx, y, fw, h, h, h);
    }
    static void gear(Graphics g, int cx, int cy, int col, int hole) {
        g.setColor(col);
        int[] d = {0, -9, 6, -6, 9, 0, 6, 6, 0, 9, -6, 6, -9, 0, -6, -6};
        for (int i = 0; i < 16; i += 2) g.fillRect(cx + d[i] - 2, cy + d[i + 1] - 2, 5, 5);
        g.fillArc(cx - 7, cy - 7, 14, 14, 0, 360);
        g.setColor(hole); g.fillArc(cx - 3, cy - 3, 7, 7, 0, 360);
    }
    static void magnifier(Graphics g, int x, int y, int col) {
        g.setColor(col); g.drawArc(x, y, 9, 9, 0, 360); g.drawArc(x + 1, y + 1, 7, 7, 0, 360);
        g.drawLine(x + 8, y + 8, x + 12, y + 12); g.drawLine(x + 9, y + 8, x + 13, y + 12);
    }
    static void upArrow(Graphics g, int cx, int cy, int col) {
        g.setColor(col); g.fillTriangle(cx, cy - 8, cx - 7, cy, cx + 7, cy); g.fillRect(cx - 2, cy, 5, 7); g.fillRect(cx - 8, cy + 9, 17, 3);
    }
    static int tileColor(String ext) {
        ext = ext.toLowerCase();
        if (ext.startsWith("sis") || ext.equals("nth") || ext.equals("thm")) return 0x6D28D9; if (ext.startsWith("jar") || ext.equals("jad") || ext.equals("cod") || ext.equals("cab") || ext.equals("zip")) return 0xEA7A12;
        if (ext.equals("apk")) return 0x1B9E6B; if (ext.equals("jpg") || ext.equals("jpeg") || ext.equals("png") || ext.equals("gif")) return 0xD6336C;
        if (ext.equals("3gp") || ext.equals("mp4") || ext.equals("mpg") || ext.equals("avi")) return 0x1D4ED8;
        return 0x8B5E3C;
    }
    static void tile(Graphics g, int x, int y, int s, Entry e) {
        if (e.iconImg != null) {
            g.setColor(DIV); g.fillRoundRect(x, y, s, s, s / 4, s / 4);
            g.drawImage(e.iconImg, x + s / 2, y + s / 2, Graphics.VCENTER | Graphics.HCENTER);
            return;
        }
        g.setColor(tileColor(e.ext)); g.fillRoundRect(x, y, s, s, s / 4, s / 4);
        Font f = fB(); g.setFont(f); g.setColor(0xFFFFFF);
        String t = e.ext.toUpperCase(); if (t.length() > 4) t = t.substring(0, 4);
        g.drawString(t, x + s / 2, y + (s - f.getHeight()) / 2, Graphics.TOP | Graphics.HCENTER);
    }
    static Image fit(Image s, int mw, int mh) {
        int w = s.getWidth(), h = s.getHeight();
        if (w <= mw && h <= mh) return s;
        int nw, nh;
        if (w * mh > h * mw) { nw = mw; nh = h * mw / w; } else { nh = mh; nw = w * mh / h; }
        if (nw < 1) nw = 1; if (nh < 1) nh = 1;
        int[] row = new int[w]; int[] out = new int[nw * nh];
        for (int y = 0; y < nh; y++) {
            s.getRGB(row, 0, w, 0, y * h / nh, w, 1);
            for (int x = 0; x < nw; x++) out[y * nw + x] = row[x * w / nw];
        }
        return Image.createRGBImage(out, nw, nh, true);
    }

    // ================= luu cau hinh va lich su tai =================
    void loadCfg() {
        try {
            RecordStore rs = RecordStore.openRecordStore("msvcfg3", true);
            if (rs.getNumRecords() > 0) {
                String[] f = split(str(rs.getRecord(1)), SEP);
                if (f.length >= 13) {
                    night = f[0].equals("1"); lang = num(f[1]); accent = num(f[2]); introSeen = f[3].equals("1");
                    token = f[4]; uid = f[5]; uname = f[6]; admin = f[7].equals("1"); myAv = num(f[8]); email = f[9]; pw = f[10]; drive = f[11];
                }
            }
            rs.closeRecordStore();
        } catch (Exception e) {}
        if (lang < 0 || lang > 6) lang = 0;
        try {
            RecordStore rs = RecordStore.openRecordStore("msvdl", true);
            int n = rs.getNumRecords();
            for (int i = Math.max(1, n - 29); i <= n; i++) hist.addElement(str(rs.getRecord(i)));
            rs.closeRecordStore();
        } catch (Exception e) {}
    }
    static int num(String s) { try { return Integer.parseInt(s); } catch (Exception e) { return 0; } }
    static void saveCfg() {
        try {
            RecordStore rs = RecordStore.openRecordStore("msvcfg3", true);
            String s = (night ? "1" : "0") + SEP + lang + SEP + accent + SEP + (introSeen ? "1" : "0") + SEP + token + SEP + uid + SEP + noSep(uname) + SEP + (admin ? "1" : "0") + SEP + myAv + SEP + email + SEP + pw + SEP + drive + SEP + "x";
            byte[] b = utf8(s);
            if (rs.getNumRecords() == 0) rs.addRecord(b, 0, b.length); else rs.setRecord(1, b, 0, b.length);
            rs.closeRecordStore();
        } catch (Exception e) {}
    }
    void addHist(String line) {
        hist.addElement(line);
        if (hist.size() > 30) hist.removeElementAt(0);
        try {
            RecordStore rs = RecordStore.openRecordStore("msvdl", true);
            byte[] b = utf8(line); rs.addRecord(b, 0, b.length); rs.closeRecordStore();
        } catch (Exception e) {}
    }

    // ================= mang (HTTP truoc, HTTPS sau: may cu hay loi chung chi HTTPS) =================
    static byte[] fetch1(String url, boolean tok) throws IOException {
        for (int hop = 0; hop < 4; hop++) {
            HttpConnection c = null; InputStream in = null;
            try {
                c = (HttpConnection) Connector.open(url);
                c.setRequestMethod(HttpConnection.GET);
                c.setRequestProperty("User-Agent", UA);
                if (tok && token.length() > 0) c.setRequestProperty("X-Token", token);
                int rc = c.getResponseCode();
                if (rc == 301 || rc == 302 || rc == 303 || rc == 307 || rc == 308) {
                    String loc = c.getHeaderField("Location");
                    if (loc == null || loc.length() == 0) throw new IOException("redirect");
                    url = loc; continue;
                }
                if (rc != 200 && rc != 401) throw new IOException("HTTP " + rc);
                long len = c.getLength();
                dlDone = 0; dlTotal = (int) len;
                in = c.openInputStream();
                int n, pos = 0;
                if (len > 0 && len < 16000000) {
                    byte[] buf = new byte[(int) len];
                    while (pos < buf.length && (n = in.read(buf, pos, Math.min(2048, buf.length - pos))) != -1) { pos += n; dlDone = pos; if (prog != null) prog.repaint(); }
                    if (pos < buf.length) { byte[] t = new byte[pos]; System.arraycopy(buf, 0, t, 0, pos); buf = t; }
                    return buf;
                }
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] b = new byte[2048];
                while ((n = in.read(b)) != -1) { out.write(b, 0, n); dlDone += n; if (prog != null) prog.repaint(); }
                return out.toByteArray();
            } finally {
                if (in != null) try { in.close(); } catch (Exception e) {}
                if (c != null) try { c.close(); } catch (Exception e) {}
            }
        }
        throw new IOException("redirects");
    }
    static String[] order() { return useHttp ? new String[] {"http://", "https://"} : new String[] {"https://", "http://"}; }
    static byte[] getApi(String path) throws IOException { return getApi(path, false); }
    static byte[] getApi(String path, boolean tok) throws IOException {
        String[] o = order(); IOException last = null;
        for (int i = 0; i < o.length; i++) {
            try { byte[] d = fetch1(o[i] + HOST + path, tok); useHttp = o[i].equals("http://"); return d; }
            catch (IOException e) { last = e; lastErr = ""; }
            catch (Exception e) { last = new IOException(e.toString()); lastErr = ""; }
        }
        throw last;
    }
    /** Tai mot dia chi do may chu tra ve (luon di qua HTTP/HTTPS tu dong). */
    static String fullUrl(String u) {
        if (u == null) return "";
        if (u.startsWith("http")) return u;
        if (u.startsWith("att/")) return "http://" + HOST + "/f/" + u;
        if (u.startsWith("/")) return "http://" + HOST + u;
        return u;
    }
    static byte[] getUrl(String url) throws IOException {
        url = fullUrl(url);
        int i = url.indexOf(HOST);
        if (i >= 0) return getApi(url.substring(i + HOST.length()));
        return fetch1(url, false);
    }
    static String post(String path, byte[] body, String ctype, boolean tok) throws IOException {
        String[] o = order(); IOException last = null;
        for (int i = 0; i < o.length; i++) {
            try { String r = postOnce(o[i], path, body, ctype, tok); useHttp = o[i].equals("http://"); return r; }
            catch (IOException e) { last = e; lastErr = ""; }
        }
        throw last;
    }
    static String postOnce(String scheme, String path, byte[] body, String ctype, boolean tok) throws IOException {
        HttpConnection c = null; OutputStream os = null; InputStream in = null;
        try {
            c = (HttpConnection) Connector.open(scheme + HOST + path);
            c.setRequestMethod(HttpConnection.POST);
            c.setRequestProperty("Content-Type", ctype);
            c.setRequestProperty("User-Agent", UA);
            if (tok && token.length() > 0) c.setRequestProperty("X-Token", token);
            os = c.openOutputStream(); dlDone = 0; dlTotal = body.length;
            for (int off = 0; off < body.length; off += 2048) {
                int len = Math.min(2048, body.length - off); os.write(body, off, len); dlDone += len; if (prog != null) prog.repaint();
            }
            os.close(); os = null;
            int rc = c.getResponseCode();
            in = c.openInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream(); byte[] b = new byte[512]; int n;
            while ((n = in.read(b)) != -1) out.write(b, 0, n);
            String r = str(out.toByteArray());
            if (!r.startsWith("ok") && !r.startsWith("err")) throw new IOException("HTTP " + rc);
            return r;
        } finally {
            if (os != null) try { os.close(); } catch (Exception e) {}
            if (in != null) try { in.close(); } catch (Exception e) {}
            if (c != null) try { c.close(); } catch (Exception e) {}
        }
    }

    // ================= du lieu =================
    static class Entry {
        String id, title, ext, file, icon, desc, res, kind = "", uid = "", by = "", avUrl = "", ver = "", cp = "", cat = ""; int kb, avg, rc; Image iconImg, avImg; boolean iconTried, avTried; int iconTries;
    }
    Vector fetchList(int t) throws IOException {
        if (t == T_MSG) return fetchInbox();
        Vector v = parseList(str(getApi("/api/list?cat=" + CATS[t])));
        for (int i = 0; i < v.size(); i++) if (((Entry) v.elementAt(i)).cat.length() == 0) ((Entry) v.elementAt(i)).cat = CATS[t];
        return v;
    }
    static Vector parseList(String txt) {
        String[] lines = split(txt, '\n'); Vector v = new Vector();
        for (int i = 0; i < lines.length; i++) {
            String l = lines[i].trim(); if (l.length() == 0) continue;
            String[] f = split(l, '|'); if (f.length < 10) continue;
            Entry e = new Entry();
            e.id = f[0]; e.title = f[1]; e.ext = f[2];
            e.kb = num(f[3]); e.cp = f[4];
            e.file = f[5]; e.icon = f[6]; e.desc = f[9]; e.res = f.length > 10 ? f[10] : "";
            if (f.length > 14) { e.kind = f[11]; e.uid = f[12]; e.by = f[13]; e.avUrl = f[14]; }
            if (f.length > 18) { e.ver = f[15]; e.avg = num(f[16]); e.rc = num(f[17]); e.cat = f[18]; }
            v.addElement(e);
        }
        return v;
    }
    static Vector fetchPath(String path) throws IOException { return parseList(str(getApi(path))); }
    /** Hop thu: MSVAi luon o dau, roi muc tim nguoi, roi cac cuoc tro chuyen. */
    Vector fetchInbox() throws IOException {
        Vector v = new Vector();
        Entry ai = new Entry(); ai.id = "msvai"; ai.uid = "msvai"; ai.title = "MSVAi"; ai.desc = tr("Trợ lý AI. Hỏi bất cứ điều gì.", "AI assistant. Ask anything."); ai.ext = ""; ai.file = ""; ai.icon = ""; ai.res = ""; ai.cat = "chat"; v.addElement(ai);
        Entry fd = new Entry(); fd.id = "_find"; fd.uid = ""; fd.title = tr("Tìm người, kết bạn", "Find people"); fd.desc = tr("Tìm tài khoản, theo dõi, nhắn tin", "Search accounts, follow, message"); fd.ext = ""; fd.file = ""; fd.icon = ""; fd.res = ""; fd.cat = "chat"; v.addElement(fd);
        Entry nm = new Entry(); nm.id = "_new"; nm.uid = ""; nm.title = tr("Tin nhắn mới", "New message"); nm.desc = tr("Chọn người trong danh bạ để nhắn", "Pick someone from your contacts"); nm.ext = ""; nm.file = ""; nm.icon = ""; nm.res = ""; nm.cat = "chat"; v.addElement(nm);
        Entry ng = new Entry(); ng.id = "_grp"; ng.uid = ""; ng.title = tr("Tạo nhóm", "Create group"); ng.desc = tr("Trò chuyện nhóm, gửi ảnh, video, file", "Group chat, share photos, videos, files"); ng.ext = ""; ng.file = ""; ng.icon = ""; ng.res = ""; ng.cat = "chat"; v.addElement(ng);
        if (token.length() == 0) return v;
        String[] lines = split(str(getApi("/api/dm/inbox", true)), '\n');
        for (int i = 1; i < lines.length; i++) {
            String[] f = split(lines[i].trim(), '|'); if (f.length < 6 || f[0].equals("msvai")) continue;
            Entry e = new Entry(); e.id = f[0]; e.uid = f[0]; e.title = f[1]; e.avUrl = f[2]; e.desc = f[3]; e.kb = num(f[5]); e.ext = ""; e.file = ""; e.icon = ""; e.res = ""; e.cat = "chat"; v.addElement(e);
        }
        return v;
    }
    static String iconSrc(Entry e) {
        if (e.icon.length() > 0) return e.icon;
        if (e.cat.equals("photos") && e.kb > 0 && e.kb <= 120 && e.file.length() > 0) return e.file;
        return "";
    }
    boolean needIcon(Entry e) { return e.iconImg == null && e.iconTries < 3 && iconSrc(e).length() > 0; }
    boolean needAv(Entry e) { return e.avImg == null && !e.avTried && e.avUrl.length() > 0; }
    void loadIcon(Entry e) {
        if (!needIcon(e)) return;
        e.iconTries++;
        String src = iconSrc(e);
        for (int k = 0; k < 2 && e.iconImg == null; k++) {
            try { byte[] d = getUrl(src); int is0 = e.cat.equals("photos") ? 76 : 38; Image im = Image.createImage(d, 0, d.length); d = null; e.iconImg = fit(im, is0, is0); im = null; }
            catch (OutOfMemoryError t) { System.gc(); try { Thread.sleep(150); } catch (Exception x) {} }
            catch (Throwable t) { break; }
        }
    }
    void loadAv(Entry e) {
        if (e.avTried || e.avUrl.length() == 0) return;
        e.avTried = true;
        try { e.avImg = avFrom(getUrl(e.avUrl), 26); } catch (Throwable t) {}
    }
    /** Kiem tra phien dang nhap va dong bo ten, quyen, anh dai dien. */
    void refreshMe() {
        if (token.length() == 0) return;
        new Thread(new Runnable() { public void run() {
            try {
                String r = str(getApi("/api/me", true)).trim(); String[] f = split(r, '|');
                if (f[0].equals("ok") && f.length >= 5) { admin = f[1].equals("1"); uid = f[2]; uname = f[3]; myAv = num(f[4]); saveCfg(); if (f.length >= 7 && f[6].length() > 0) warnText = unNl(f[6]); }
                else if (r.equals("err|auth")) { token = ""; admin = false; myAvatar = null; saveCfg(); }
                if (token.length() > 0 && myAv > 0 && uid.length() > 0) myAvatar = avFrom(getApi("/f/av/" + uid + ".png"), 48);
            } catch (Throwable t) {}
            if (warnText.length() > 0 && main != null && token.length() > 0) showWarning(warnText);
            if (main != null) main.repaint();
        }}).start();
    }

    // ================= mat ket noi, thu muc tai, tai file lon, dang file lon =================
    static String upCatHint = "";
    static String lost() { return tr("Mất kết nối", "Connection lost"); }
    static String errText(Throwable t) {
        if (t instanceof FileFail) return String.valueOf(t.getMessage());
        if (t instanceof IOException) return lost();
        if (t instanceof OutOfMemoryError) return tr("Hết bộ nhớ máy. Thử file nhỏ hơn.", "Out of memory. Try a smaller file.");
        String x = String.valueOf(t.getMessage());
        if (x.length() > 0 && !x.equals("null") && x.indexOf("java.") < 0 && x.indexOf("javax.") < 0 && x.length() < 80) return x;
        return tr("Có lỗi xảy ra, thử lại sau.", "Something went wrong, try again.");
    }
    static class FileFail extends IOException { FileFail(String s) { super(s); } }
    Displayable backTo;
    void goBack() { prog = null; if (backTo != null) display.setCurrent(backTo); else showMain(); }

    /** Thu muc luu: MsvdownloadE (the nho E:) va MsvdownloadC (bo nho may C:). */
    static String[] dirCands(String root) {
        String r = root.endsWith("/") ? root : root + "/"; String l = r.toLowerCase();
        if (l.startsWith("c:")) return new String[] {"file:///" + r + "Data/MsvdownloadC/", "file:///" + r + "MsvdownloadC/", "file:///" + r + "Data/Others/"};
        String letter = r.length() > 0 ? r.substring(0, 1).toUpperCase() : "E";
        return new String[] {"file:///" + r + "Msvdownload" + letter + "/", "file:///" + r + "Others/"};
    }
    static String pipeToFile(InputStream in, String root, String name) throws IOException {
        String[] cand = dirCands(root);
        for (int i = 0; i < cand.length; i++) {
            FileConnection dir = null, f = null; OutputStream os = null;
            try {
                dir = (FileConnection) Connector.open(cand[i]); if (!dir.exists()) dir.mkdir(); dir.close(); dir = null;
                f = (FileConnection) Connector.open(cand[i] + name);
                if (f.exists()) { f.delete(); f.close(); f = (FileConnection) Connector.open(cand[i] + name); }
                f.create(); os = f.openOutputStream();
            } catch (Exception x) {
                if (os != null) try { os.close(); } catch (Exception y) {}
                if (f != null) try { f.close(); } catch (Exception y) {}
                if (dir != null) try { dir.close(); } catch (Exception y) {}
                continue;
            }
            try {
                byte[] b = new byte[4096]; int n;
                while ((n = in.read(b)) != -1) { os.write(b, 0, n); dlDone += n; if (prog != null) prog.repaint(); }
                os.close(); os = null; f.close(); f = null;
                return cand[i] + name;
            } catch (IOException x) { throw new FileFail(tr("Không ghi được vào bộ nhớ", "Cannot write to storage"));
            } finally {
                if (os != null) try { os.close(); } catch (Exception y) {}
                if (f != null) try { f.close(); } catch (Exception y) {}
            }
        }
        throw new FileFail(tr("Không ghi được vào bộ nhớ", "Cannot write to storage"));
    }
    /** Tai thang vao file, khong giu ca file trong RAM (file lon van tai duoc). */
    static String downloadTo(String url, String root, String name) throws IOException {
        String[] o = order(); IOException last = null;
        int hi = url.indexOf(HOST); String sfx = hi >= 0 ? url.substring(hi + HOST.length()) : url;
        for (int s = 0; s < o.length; s++) {
            HttpConnection c = null; InputStream in = null;
            try {
                c = (HttpConnection) Connector.open(hi >= 0 ? o[s] + HOST + sfx : url);
                c.setRequestMethod(HttpConnection.GET); c.setRequestProperty("User-Agent", UA);
                int rc = c.getResponseCode();
                if (rc != 200) throw new IOException("HTTP " + rc);
                dlTotal = (int) c.getLength(); dlDone = 0;
                in = c.openInputStream();
                String p = pipeToFile(in, root, name);
                useHttp = o[s].equals("http://");
                return p;
            } catch (FileFail e) { throw e;
            } catch (IOException e) { last = e; lastErr = "";
            } finally {
                if (in != null) try { in.close(); } catch (Exception e) {}
                if (c != null) try { c.close(); } catch (Exception e) {}
            }
        }
        throw last;
    }
    static byte[] readFile(String path, int max) throws IOException {
        FileConnection f = (FileConnection) Connector.open("file:///" + path, Connector.READ);
        try {
            int sz = (int) f.fileSize();
            if (sz > max) throw new IOException(tr("File quá lớn", "File too large"));
            InputStream in = f.openInputStream(); byte[] all = new byte[sz]; int pos = 0, n;
            while (pos < sz && (n = in.read(all, pos, Math.min(4096, sz - pos))) != -1) pos += n;
            in.close(); return all;
        } finally { f.close(); }
    }
    static String extOf(String name) { int d = name.lastIndexOf('.'); return d >= 0 ? name.substring(d + 1).toLowerCase() : ""; }
    static String nameOf(String path) { return path.substring(path.lastIndexOf('/') + 1); }
    /** Anh nho (icon / anh chup man hinh / anh dai dien tin nhan) -> PNG. */
    static byte[] thumbPng(String path, int maxW, int maxH, boolean square) throws IOException {
        byte[] d = readFile(path, 1600 * 1024);
        Image im = Image.createImage(d, 0, d.length); d = null;
        if (square) { int[] rgb = squareThumb(im, maxW); return png(rgb, maxW, maxW); }
        Image f = fit(im, maxW, maxH); int w = f.getWidth(), h = f.getHeight(); int[] rgb = new int[w * h]; f.getRGB(rgb, 0, w, 0, 0, w, h);
        return png(rgb, w, h);
    }
    static String uploadImg(byte[] data, String ext) throws IOException {
        String r = post("/api/img?ext=" + ext, data, "application/octet-stream", true).trim();
        if (r.startsWith("ok|")) return r.substring(3);
        throw new IOException(upMsg(r));
    }
    static String upMsg(String r) {
        String c = r.indexOf('|') >= 0 ? r.substring(r.indexOf('|') + 1) : r;
        if (c.startsWith("auth")) return tr("Phiên đăng nhập hết hạn. Hãy đăng nhập lại.", "Session expired. Please log in again.");
        if (c.startsWith("banned")) return tr("Tài khoản của bạn đã bị khóa.", "Your account is banned.");
        if (c.startsWith("big")) return tr("File quá lớn.", "File too large.");
        if (c.startsWith("quota")) return tr("Bạn đã đăng đủ số lượng cho phép. Hãy xóa bớt mục cũ.", "You reached your upload limit. Delete some old items.");
        if (c.startsWith("rate")) return tr("Làm quá nhanh, đợi một lát rồi thử lại.", "Too fast, wait a bit and try again.");
        if (c.startsWith("blocked")) return tr("Không thực hiện được vì một bên đã chặn.", "Not possible: one side has blocked the other.");
        if (c.startsWith("noperm")) return tr("Bạn không có quyền làm việc này.", "You do not have permission.");
        if (c.startsWith("type")) return tr("Loại file không được hỗ trợ.", "Unsupported file type.");
        return tr("Lỗi: ", "Error: ") + c;
    }
    static final int CH = 512 * 1024, GROUP = 12;
    /** Dang file ban dau theo tung manh 512 KB (khong gioi han 24 MB). Tra ve "cat|id". */
    static String uploadBig(String path, String ext, String formBody, Canvas status) throws IOException {
        FileConnection f = (FileConnection) Connector.open("file:///" + path, Connector.READ);
        InputStream in = null;
        try {
            long size = f.fileSize();
            int nch = (int) ((size + CH - 1) / CH), nb = (nch + GROUP - 1) / GROUP;
            if (size <= 0) throw new IOException(tr("File rỗng", "Empty file"));
            if (nb > 45) throw new IOException(tr("File quá lớn (tối đa khoảng 270 MB)", "File too large (max about 270 MB)"));
            String r = post("/api/up/start?ext=" + enc(ext) + (upCatHint.length() > 0 ? "&cat=" + upCatHint : ""), new byte[0], "application/octet-stream", true).trim();
            String[] p = split(r, '|');
            if (!p[0].equals("ok") || p.length < 4) throw new IOException(upMsg(r));
            String u = p[1];
            in = f.openInputStream();
            dlTotal = (int) Math.min(size, 2000000000L); dlDone = 0;
            byte[] buf = new byte[CH];
            for (int i = 0; i < nch; i++) {
                int want = (int) Math.min((long) CH, size - (long) i * CH), got = 0, n;
                while (got < want && (n = in.read(buf, got, want - got)) != -1) got += n;
                byte[] body = new byte[got]; System.arraycopy(buf, 0, body, 0, got);
                String q = null; IOException last = null;
                for (int tries = 0; tries < 4 && q == null; tries++) {
                    try { q = post("/api/up/chunk?u=" + u + "&n=" + i, body, "application/octet-stream", true).trim(); } catch (IOException e) { last = e; try { Thread.sleep(800); } catch (Exception x) {} }
                }
                if (q == null) throw last != null ? last : new IOException(lost());
                if (!q.startsWith("ok")) throw new IOException(upMsg(q));
                dlDone = (int) Math.min(size, (long) (i + 1) * CH) ; dlTotal = (int) Math.min(size, 2000000000L);
                if (status != null) status.repaint();
            }
            in.close(); in = null; buf = null;
            for (int b = 0; b < nb; b++) {
                int from = b * GROUP, to = Math.min(nch, from + GROUP);
                String q = null; IOException last = null;
                for (int tries = 0; tries < 4 && q == null; tries++) {
                    try { q = post("/api/up/merge?u=" + u + "&b=" + b + "&from=" + from + "&to=" + to, new byte[0], "application/octet-stream", true).trim(); } catch (IOException e) { last = e; try { Thread.sleep(800); } catch (Exception x) {} }
                }
                if (q == null) throw last != null ? last : new IOException(lost());
                if (!q.startsWith("ok")) throw new IOException(upMsg(q));
            }
            String fin = post("/api/up/finish?u=" + u + "&nb=" + nb + "&size=" + size, utf8(formBody), "application/x-www-form-urlencoded", true).trim();
            if (!fin.startsWith("ok|")) throw new IOException(upMsg(fin));
            return fin.substring(3);
        } finally {
            if (in != null) try { in.close(); } catch (Exception e) {}
            try { f.close(); } catch (Exception e) {}
        }
    }
    static String postForm(String path, String body) throws IOException {
        return post(path, utf8(body), "application/x-www-form-urlencoded", true).trim();
    }
    static String stars(int avg10) { int n = (avg10 + 5) / 10; StringBuffer sb = new StringBuffer(); for (int i = 0; i < 5; i++) sb.append(i < n ? '*' : '-'); return sb.toString(); }
    static String avgStr(int avg10) { return (avg10 / 10) + "." + (avg10 % 10); }
    static String dateStr(long ts) {
        try { Calendar c = Calendar.getInstance(); c.setTime(new java.util.Date(ts)); return p2(c.get(Calendar.DAY_OF_MONTH)) + "/" + p2(c.get(Calendar.MONTH) + 1) + " " + p2(c.get(Calendar.HOUR_OF_DAY)) + ":" + p2(c.get(Calendar.MINUTE)); }
        catch (Throwable t) { return ""; }
    }
    // nen tang may (tuong thich)
    static final String[] PLAT_KEYS = {"multiple", "s60v1", "s60v2", "s60v3", "s60v5", "symbian3", "s40", "s30", "s80", "se", "moto", "bb", "android", "other"};
    static String[] platLabels() {
        return new String[] {tr("Multiple (mọi máy)", "Multiple (all phones)"), "S60v1", "S60v2", "S60v3", "S60v5 (cảm ứng)", "Symbian^3 / Anna / Belle", "S40", "S30", "S80 / S90", "Sony Ericsson", "Motorola", "BlackBerry", "Android", tr("Khác", "Other")};
    }
    static String platLabel(String key) {
        String[] l = platLabels(); for (int i = 0; i < PLAT_KEYS.length; i++) if (PLAT_KEYS[i].equals(key)) return l[i];
        return key;
    }
    static boolean cpMatch(String cp, String want) {
        if (want == null || want.length() == 0 || cp == null || cp.length() == 0) return true;
        String[] f = split(cp, ',');
        for (int i = 0; i < f.length; i++) if (f[i].equals("multiple") || f[i].equals(want)) return true;
        return false;
    }
    static String cpLabel(String cp) {
        if (cp == null || cp.length() == 0) return "";
        String[] f = split(cp, ','); StringBuffer sb = new StringBuffer();
        for (int i = 0; i < f.length; i++) { if (i > 0) sb.append(", "); String l = platLabel(f[i]); int sp = l.indexOf(' '); sb.append(sp > 0 && f[i].length() > 0 && !f[i].equals("symbian3") && !f[i].equals("se") ? l.substring(0, sp) : l); }
        return sb.toString();
    }
    /** Hoi mot doan chu dai (TextBox) roi goi lai. */
    interface TextDone { void done(String s); }
    TextDone boxCb; Displayable boxBack;
    void showBox2(String title, String text, int max, int cons, TextDone cb, Displayable back) {
        boxCb = cb; boxBack = back; showBox(title, text, 99, max, cons);
    }
    interface FilePick { void picked(String path); }

    // ================= man hinh phu =================
    void showMain() { prog = null; display.setCurrent(main); main.repaint(); }
    void showIntro(boolean atStart) {
        String vi = "Chào mừng đến MSV store!\n\nKho ứng dụng và game cho Nokia S60, S40 và điện thoại cảm ứng.\n\n"
            + "• SIS/SISX: ứng dụng, game, theme Symbian\n• Jar/Jarx: ứng dụng, game Java (J2ME), zip và APK\n• Video, Music: phát ngay trong app\n• Ảnh: chỉ xem, không tải về máy\n• AI: hỏi đáp\n• Ai có tài khoản cũng đăng được file lên cửa hàng\n\n"
            + "Di chuyển: d-pad hoặc phím 2/4/6/8 (giữ để chạy đều), 5 để chọn.\nPhím 1/3 đổi tab, 7 tìm kiếm, * lọc màn hình, # mở menu bánh răng, 0 làm mới, 9 ngày/đêm.\nMáy cảm ứng: chạm để chọn, kéo để cuộn.\n\n"
            + "Bấm Đã rõ để vào cửa hàng. Phần này sẽ không hiện lại, muốn xem lại hãy vào Menu.";
        String e = "Welcome to MSV store!\n\nAn app and game store for Nokia S60, S40 and touch phones.\n\n"
            + "• SIS/SISX: Symbian apps, games and themes\n• Jar/Jarx: Java (J2ME) apps, games, zip and APK\n• Video, Music: play right inside the app\n• Photos: view only, nothing is saved\n• AI: ask questions\n• Anyone with an account can publish files\n\n"
            + "Move: d-pad or keys 2/4/6/8 (hold to repeat), 5 to select.\nKeys 1/3 switch tab, 7 search, * screen filter, # gear menu, 0 refresh, 9 day/night.\nTouch phones: tap to select, drag to scroll.\n\n"
            + "Press Got it to enter the store. This page will not show again; you can open it from the Menu.";
        display.setCurrent(new TextCanvas(this, "MSV store", lang == 0 ? vi : e, atStart ? tr("Đã rõ", "Got it") : tr("Quay lại", "Back"), true, atStart));
    }
    void showDownloads() {
        StringBuffer sb = new StringBuffer();
        if (hist.size() == 0) sb.append(tr("Chưa có file nào tải về.\n\nApp/game tải về được lưu vào thẻ nhớ hoặc bộ nhớ máy (bạn chọn lúc tải), mở bằng File manager để cài.", "No downloads yet.\n\nApps and games are saved to the memory card or phone memory (you choose when downloading). Open them with File manager to install."));
        else for (int i = hist.size() - 1; i >= 0; i--) { String[] f = split((String) hist.elementAt(i), '|'); sb.append(f[0]); if (f.length > 1) sb.append("\n  ").append(f[1]); sb.append("\n\n"); }
        display.setCurrent(new TextCanvas(this, "Download", sb.toString(), tr("Quay lại", "Back"), false, false));
    }
    void showInfo() {
        String vi = "MSV store " + VERSION + "\n\nKho ứng dụng và game cho điện thoại đời cũ: Nokia S60, S40, máy Java và máy cảm ứng.\n\nNgười tạo: MSV (Mod Script VN)\n\nLiên hệ khi cần hỗ trợ, báo lỗi hoặc muốn góp app:\n• TikTok: @modscript6\n• TikTok: @modj2mesdkvn\n• YouTube: @mod-scriptvn\n\nCảm ơn bạn đã dùng MSV store!";
        String e = "MSV store " + VERSION + "\n\nApp and game store for older phones: Nokia S60, S40, Java phones and touch phones.\n\nCreated by: MSV (Mod Script VN)\n\nContact for help, bug reports or to share an app:\n• TikTok: @modscript6\n• TikTok: @modj2mesdkvn\n• YouTube: @mod-scriptvn\n\nThank you for using MSV store!";
        display.setCurrent(new TextCanvas(this, "Info", lang == 0 ? vi : e, tr("Quay lại", "Back"), false, false));
    }
    void showBox(String title, String text, int mode, int max, int cons) {
        boxMode = mode; cBack = new Command(tr("Quay lại", "Back"), Command.BACK, 2); cOk = new Command("OK", Command.OK, 1);
        boxTitle = title; boxMax = max; boxCons = cons;
        cEmo = new Command("Emoji", Command.SCREEN, 3);
        box = new TextBox(title, text, max, cons);
        box.addCommand(cOk); box.addCommand(cBack); if (mode == 99 || mode == 2) box.addCommand(cEmo);
        box.setCommandListener(this); display.setCurrent(box);
    }
    String boxTitle = ""; int boxMax = 200, boxCons; Command cEmo;
    void emojiInBox() {
        final String cur = box.getString();
        display.setCurrent(new EmojiPicker(this, new EmoDone() { public void done(int idx) {
            String nt = cur + Emo.tok(idx); if (nt.length() > boxMax) nt = cur;
            box = new TextBox(boxTitle, nt, boxMax, boxCons); box.addCommand(cOk); box.addCommand(cBack); box.addCommand(cEmo); box.setCommandListener(StoreMIDlet.this); display.setCurrent(box); }},
            new Runnable() { public void run() { display.setCurrent(box); }}));
    }
    void showBox(String title, String text, int mode, int max) { showBox(title, text, mode, max, TextField.ANY); }
    void showAuth(boolean reg) { auth = new AuthCanvas(this, reg); display.setCurrent(auth); }
    void logout() {
        final String t = token;
        token = ""; admin = false; myAvatar = null; saveCfg();
        new Thread(new Runnable() { public void run() { try { token = t; post("/api/logout", new byte[0], "application/octet-stream", true); } catch (Throwable x) {} token = ""; }}).start();
        main.toast(tr("Đã đăng xuất", "Logged out")); main.repaint();
    }
    String authMsg(String code) {
        if (code.equals("exists")) return tr("Email này đã đăng ký rồi. Hãy chọn Đăng nhập.", "This email is already registered. Choose Log in.");
        if (code.equals("badlogin")) return tr("Sai email hoặc mật khẩu.", "Wrong email or password.");
        if (code.equals("email")) return tr("Email không hợp lệ.", "Invalid email.");
        if (code.equals("weak")) return tr("Hãy nhập mật khẩu.", "Please enter a password.");
        if (code.equals("rate")) return tr("Thử quá nhiều lần. Đợi vài phút rồi thử lại.", "Too many tries. Wait a few minutes.");
        if (code.equals("banned")) return tr("Tài khoản này đã bị khóa.", "This account is banned.");
        return tr("Lỗi máy chủ: ", "Server error: ") + code;
    }
    void doAuth(final boolean reg, final String em, final String pass, final String nm) {
        final AuthCanvas a = auth;
        final StatusCanvas sc = new StatusCanvas(this, tr("Tài khoản", "Account"));
        sc.msg = tr("Đang kết nối...", "Connecting..."); display.setCurrent(sc); prog = sc;
        new Thread(new Runnable() { public void run() {
            try {
                String e2 = em.trim().toLowerCase();
                String body = "email=" + enc(e2) + "&ph=" + sha256hex(e2 + ":" + pass + ":msv") + (reg ? "&name=" + enc(nm) : "");
                String r = post(reg ? "/api/register" : "/api/login", utf8(body), "application/x-www-form-urlencoded", false);
                String[] f = split(r.trim(), '|');
                if (f[0].equals("ok") && f.length >= 6) {
                    token = f[1]; admin = false; uid = f[3]; uname = f[4]; myAv = num(f[5]); email = e2; pw = pass; myAvatar = null; saveCfg();
                    prog = null; main.reloadAll(); showMain(); main.toast(tr("Xin chào, ", "Welcome, ") + uname); refreshMe(); return;
                }
                a.err = authMsg(f.length > 1 ? f[1] : "?");
            } catch (Throwable t) { a.err = tr("Không kết nối được: ", "Cannot connect: ") + lastErr; }
            prog = null; display.setCurrent(a); a.repaint();
        }}).start();
    }
    void showAccount() {
        if (token.length() == 0) { showAuth(false); return; }
        String[] it = {tr("Đổi ảnh đại diện", "Change profile photo"), tr("Đổi tên hiển thị", "Change display name"), tr("Xem mật khẩu của tôi", "Show my password"), tr("Đăng xuất", "Log out")};
        ChooseCanvas c = new ChooseCanvas(this, tr("Tài khoản", "Account"), it, -1, new Pick() { public void on(int i) {
            if (i == 0) startAvatarFlow();
            else if (i == 1) showBox(tr("Tên hiển thị", "Display name"), uname, 13, 24);
            else if (i == 2) {
                StatusCanvas sc = new StatusCanvas(StoreMIDlet.this, tr("Mật khẩu của tôi", "My password")); sc.busy = false;
                sc.msg = (pw.length() > 0 ? tr("Mật khẩu: ", "Password: ") + pw + tr("\n\nChỉ lưu trên máy này, không ai khác xem được.", "\n\nStored only on this phone. Nobody else can see it.") : tr("Chưa lưu mật khẩu trên máy này.", "No password is stored on this phone."));
                sc.rightLabel = tr("Quay lại", "Back"); sc.onRight = new Runnable() { public void run() { showAccount(); } };
                display.setCurrent(sc);
            } else { logout(); showMain(); }
        }}, new Runnable() { public void run() { showMain(); } });
        c.name = uname + (admin ? tr("  (quản trị)", "  (admin)") : ""); c.line2 = email; c.headImg = myAvatar; c.band = true;
        display.setCurrent(c);
    }
    void rename(final String n) {
        new Thread(new Runnable() { public void run() {
            try { String r = post("/api/profile?name=" + enc(n), new byte[0], "application/octet-stream", true); if (r.startsWith("ok|")) { uname = r.substring(3).trim(); saveCfg(); main.toast(tr("Đã đổi tên", "Name changed")); } else main.toast(tr("Không đổi được tên", "Could not change name")); }
            catch (Throwable t) { main.toast(tr("Lỗi kết nối", "Connection error")); }
            showMain();
        }}).start();
    }
    void chooseLang() {
        display.setCurrent(new ChooseCanvas(this, tr("Ngôn ngữ", "Language"), LANG_NAMES, lang, new Pick() { public void on(int i) { lang = i; saveCfg(); showMain(); }}, new Runnable() { public void run() { showMain(); } }));
    }
    void chooseTheme() {
        String[] it = {night ? tr("Chế độ: Đêm (bấm để đổi)", "Mode: Night (select to switch)") : tr("Chế độ: Ngày (bấm để đổi)", "Mode: Day (select to switch)"), tr("Màu đỏ", "Red"), tr("Màu xanh dương", "Blue"), tr("Màu tím", "Purple"), tr("Màu nâu", "Brown")};
        display.setCurrent(new ChooseCanvas(this, tr("Giao diện", "Theme"), it, accent + 1, new Pick() { public void on(int i) {
            if (i == 0) { night = !night; theme(); saveCfg(); chooseTheme(); } else { accent = i - 1; theme(); saveCfg(); showMain(); }
        }}, new Runnable() { public void run() { showMain(); } }));
    }

    // ----- anh dai dien -----
    boolean pickAvatar;
    void startAvatarFlow() { pickAvatar = true; browse(""); }
    void doAvatar(final String path) {
        final StatusCanvas sc = new StatusCanvas(this, tr("Ảnh đại diện", "Profile photo"));
        sc.msg = tr("Đang đọc ảnh...", "Reading photo..."); display.setCurrent(sc); prog = sc; dlDone = 0; dlTotal = 0;
        new Thread(new Runnable() { public void run() {
            try {
                FileConnection f = (FileConnection) Connector.open("file:///" + path, Connector.READ);
                int sz = (int) f.fileSize();
                if (sz > 1600 * 1024) { f.close(); throw new IOException(tr("Ảnh quá lớn (tối đa 1.5 MB)", "Photo too large (max 1.5 MB)")); }
                InputStream in = f.openInputStream(); byte[] all = new byte[sz]; int pos = 0, n;
                while (pos < sz && (n = in.read(all, pos, Math.min(2048, sz - pos))) != -1) pos += n;
                in.close(); f.close();
                Image im = Image.createImage(all, 0, pos); all = null;
                int[] rgb = squareThumb(im, 48); im = null;
                byte[] p = png(rgb, 48, 48);
                sc.msg = tr("Đang gửi lên...", "Uploading..."); sc.repaint();
                String r = post("/api/avatar", p, "application/octet-stream", true);
                if (r.startsWith("ok|")) { myAv = num(r.substring(3).trim()); myAvatar = circle(rgb, 48); saveCfg(); sc.msg = tr("Đã đổi ảnh đại diện!", "Profile photo updated!"); }
                else sc.msg = tr("Không đổi được ảnh: ", "Could not change photo: ") + r;
            } catch (Throwable t) { sc.msg = errText(t); }
            sc.rightLabel = tr("Xong", "Done"); sc.onRight = new Runnable() { public void run() { showAccount(); } };
            sc.busy = false; prog = null; sc.repaint();
        }}).start();
    }

    // ----- dang tai: ai dang nhap cung dang duoc -----
    void startUploadFlow() {
        if (token.length() == 0) { showAuth(false); return; }
        pickAvatar = false; browse("");
    }
    void browse(String path) {
        files = new List(pickAvatar ? tr("Chọn ảnh đại diện", "Choose a profile photo") : tr("Chọn file để đăng", "Choose a file to upload"), List.IMPLICIT);
        fileNames = new Vector(); filePath = path;
        try {
            if (path.length() == 0) {
                Enumeration e = FileSystemRegistry.listRoots();
                while (e.hasMoreElements()) { String r = (String) e.nextElement(); fileNames.addElement(r); files.append(rootLabel(r), null); }
            } else {
                fileNames.addElement(".."); files.append("..", null);
                FileConnection fc = (FileConnection) Connector.open("file:///" + path, Connector.READ);
                Enumeration e = fc.list();
                while (e.hasMoreElements()) { String n = (String) e.nextElement(); fileNames.addElement(n); files.append(n, null); }
                fc.close();
            }
        } catch (Exception ex) { files.append(errText(ex), null); }
        cBack = new Command(tr("Quay lại", "Back"), Command.BACK, 1);
        files.addCommand(cBack); files.setCommandListener(this); display.setCurrent(files);
    }
    static String rootLabel(String r) {
        String l = r.toLowerCase();
        if (l.startsWith("e:")) return r + "  " + tr("Thẻ nhớ", "Memory card");
        if (l.startsWith("c:")) return r + "  " + tr("Bộ nhớ máy", "Phone memory");
        return r;
    }
    void pickFile(String path) {
        int sl = path.lastIndexOf('/'); String name = path.substring(sl + 1);
        int dot = name.lastIndexOf('.'); String ext = dot >= 0 ? name.substring(dot + 1) : "";
        if (pickAvatar) {
            String l = ext.toLowerCase();
            if (l.equals("jpg") || l.equals("jpeg") || l.equals("png") || l.equals("gif")) doAvatar(path);
            else main.toast(tr("Hãy chọn file ảnh (jpg, png, gif)", "Choose an image file (jpg, png, gif)"));
            return;
        }
        String cat = catOf(ext);
        if (cat == null) {
            StatusCanvas sc = new StatusCanvas(this, "Upload"); sc.busy = false;
            sc.msg = tr("Loại file không hỗ trợ: .", "Unsupported file type: .") + ext;
            sc.rightLabel = tr("Quay lại", "Back"); sc.onRight = new Runnable() { public void run() { browse(filePath); } };
            display.setCurrent(sc); return;
        }
        upPath = path; upExt = ext; upKind = ""; upRes = ""; upTitle = dot >= 0 ? name.substring(0, dot) : name;
        if (cat.equals("sis") || cat.equals("jar")) chooseKind();
        else if (cat.equals("videos")) chooseSize(true);
        else showUpForm();
    }
    void chooseKind() {
        String[] it = {"Game", tr("Ứng dụng", "App"), "Theme", tr("Khác", "Other")};
        display.setCurrent(new ChooseCanvas(this, tr("File này là gì?", "What is this file?"), it, -1, new Pick() { public void on(int i) { upKind = KINDS[i]; chooseSize(true); }}, new Runnable() { public void run() { browse(filePath); } }));
    }
    /** Chon man hinh: forUpload = dang file; nguoc lai = loc danh sach. */
    void chooseSize(final boolean forUpload) {
        String[] it = new String[SIZES.length + 2];
        it[0] = forUpload ? tr("Mọi màn hình", "Any screen") : tr("Tất cả màn hình", "All screens");
        for (int i = 0; i < SIZES.length; i++) it[i + 1] = SIZES[i];
        it[it.length - 1] = tr("Tùy chỉnh...", "Custom...");
        final int cust = it.length - 1;
        display.setCurrent(new ChooseCanvas(this, tr("Chọn màn hình", "Choose screen size"), it, -1, new Pick() { public void on(int i) {
            if (i == cust) { showBox(tr("Nhập kích thước (vd 240x320)", "Enter size (e.g. 240x320)"), "", forUpload ? 20 : 21, 20); return; }
            String v = i == 0 ? (forUpload ? "any" : "") : SIZES[i - 1];
            if (forUpload) { upRes = v; showUpForm(); } else { main.resF[fTab] = v; chooseFilterKind(); }
        }}, new Runnable() { public void run() { if (forUpload) browse(filePath); else showMain(); } }));
    }
    void chooseFilterKind() {
        String[] it = {tr("Tất cả", "All"), "Game", tr("Ứng dụng", "App"), "Theme", tr("Khác", "Other")};
        display.setCurrent(new ChooseCanvas(this, tr("Chọn loại", "Choose type"), it, -1, new Pick() { public void on(int i) { main.kindF[fTab] = i == 0 ? "" : KINDS[i - 1]; main.applyFilter(); showMain(); }}, new Runnable() { public void run() { showMain(); } }));
    }
    void askFilter(int t) { fTab = t; choosePlat(); }
    void choosePlat() {
        String[] pl = platLabels(); String[] it = new String[pl.length + 1]; it[0] = tr("Tất cả các máy", "All phones");
        for (int i = 0; i < pl.length; i++) it[i + 1] = pl[i];
        display.setCurrent(new ChooseCanvas(this, tr("Máy của bạn là? (Multiple, S60v3...)", "Your phone? (Multiple, S60v3...)"), it, -1, new Pick() { public void on(int i) { main.cpF[fTab] = i == 0 ? "" : PLAT_KEYS[i - 1]; chooseSize(false); }}, new Runnable() { public void run() { showMain(); } }));
    }
    void showUpForm() {
        cBack = new Command(tr("Quay lại", "Back"), Command.BACK, 2); cSend = new Command(tr("Đăng", "Publish"), Command.OK, 1);
        upForm = new Form(tr("Thông tin file", "File details"));
        fTitle = new TextField(tr("Tên hiển thị", "Display name"), upTitle, 50, TextField.ANY);
        fDesc = new TextField(tr("Mô tả chức năng", "Description"), "", 200, TextField.ANY);
        upForm.append(fTitle); upForm.append(fDesc);
        upForm.addCommand(cSend); upForm.addCommand(cBack); upForm.setCommandListener(this); display.setCurrent(upForm);
    }
    void doUpload() {
        final String path = upPath, title = upTitle, res = upRes, desc = upDesc, kind = upKind;
        final StatusCanvas sc = new StatusCanvas(this, "Upload");
        sc.msg = tr("Đang đọc file...", "Reading file..."); display.setCurrent(sc); prog = sc; dlDone = 0; dlTotal = 0;
        new Thread(new Runnable() { public void run() {
            try {
                int sl = path.lastIndexOf('/'); String name = path.substring(sl + 1);
                int dot = name.lastIndexOf('.'); String ext = name.substring(dot + 1);
                FileConnection f = (FileConnection) Connector.open("file:///" + path, Connector.READ);
                int sz = (int) f.fileSize();
                if (sz > 24 * 1024 * 1024) { f.close(); throw new IOException(tr("File quá lớn (tối đa 24 MB)", "File too large (max 24 MB)")); }
                InputStream in = f.openInputStream();
                byte[] all = new byte[sz]; int pos = 0, n; dlTotal = sz; dlDone = 0;
                while (pos < sz && (n = in.read(all, pos, Math.min(2048, sz - pos))) != -1) { pos += n; dlDone = pos; sc.repaint(); }
                in.close(); f.close();
                sc.msg = tr("Đang đăng lên cửa hàng...", "Uploading to the store..."); sc.repaint();
                String q = "/api/upload?ext=" + enc(ext) + "&title=" + enc(title) + "&res=" + enc(res) + "&desc=" + enc(desc) + "&kind=" + enc(kind);
                String r = post(q, all, "application/octet-stream", true);
                String[] p = split(r.trim(), '|');
                if (p[0].equals("ok")) { sc.msg = tr("Đã đăng xong! Mục: ", "Published! Section: ") + (p.length > 1 ? p[1] : ""); main.reloadAll(); }
                else {
                    String c = p.length > 1 ? p[1] : "?";
                    if (c.equals("auth")) { token = ""; admin = false; saveCfg(); sc.msg = tr("Phiên đăng nhập hết hạn. Hãy đăng nhập lại.", "Session expired. Please log in again."); }
                    else if (c.equals("banned")) sc.msg = tr("Tài khoản của bạn đã bị khóa.", "Your account is banned.");
                    else if (c.equals("big")) sc.msg = tr("File quá lớn (tối đa 24 MB).", "File too large (max 24 MB).");
                    else if (c.equals("quota")) sc.msg = tr("Bạn đã đăng đủ số lượng cho phép. Hãy xóa bớt mục cũ.", "You reached your upload limit. Delete some old items.");
                    else if (c.equals("rate")) sc.msg = tr("Đăng quá nhanh, đợi một lát rồi thử lại.", "Too fast, wait a bit and try again.");
                    else sc.msg = tr("Lỗi: ", "Error: ") + c;
                }
                sc.rightLabel = tr("Xong", "Done"); sc.onRight = new Runnable() { public void run() { showMain(); } };
            } catch (Throwable t) {
                sc.msg = errText(t);
                sc.rightLabel = tr("Quay lại", "Back"); sc.onRight = new Runnable() { public void run() { showMain(); } };
            }
            sc.busy = false; prog = null; sc.repaint();
        }}).start();
    }

    // ----- chon o dia khi tai -----
    void chooseDrive(final Entry e) {
        final Vector roots = new Vector();
        try { Enumeration en = FileSystemRegistry.listRoots(); while (en.hasMoreElements()) roots.addElement(en.nextElement()); } catch (Throwable t) {}
        if (roots.size() == 0) { main.toast(tr("Không thấy bộ nhớ để lưu", "No storage found")); return; }
        String[] it = new String[roots.size()]; int mark = -1;
        for (int i = 0; i < it.length; i++) { String r = (String) roots.elementAt(i); it[i] = rootLabel(r); if (r.equals(drive)) mark = i; }
        display.setCurrent(new ChooseCanvas(this, tr("Lưu vào đâu?", "Save where?"), it, mark, new Pick() { public void on(int i) {
            drive = (String) roots.elementAt(i); saveCfg(); showMain(); main.saveFileTo(e, drive);
        }}, new Runnable() { public void run() { showMain(); } }));
    }

    public void commandAction(Command c, Displayable d) {
        if (d == box && c == cEmo) { emojiInBox(); return; }
        if (d == box) {
            boolean ok = c != cBack; String t = box.getString();
            if (boxMode == 1) { if (ok) { main.query = t.trim(); main.applyFilter(); main.zone = 2; } showMain(); }
            else if (boxMode == 2) { showMain(); if (ok) main.sendAi(t.trim()); }
            else if (boxMode >= 10 && boxMode <= 12) { if (ok) { if (boxMode == 10) auth.fEmail = t.trim(); else if (boxMode == 11) auth.fPass = t; else auth.fName = t.trim(); } display.setCurrent(auth); auth.repaint(); }
            else if (boxMode == 13) { if (ok && t.trim().length() > 0) rename(t.trim()); else showMain(); }
            else if (boxMode == 20) { if (ok) { upRes = t.trim().length() > 0 ? t.trim() : "any"; showUpForm(); } else chooseSize(true); }
            else if (boxMode == 99) { TextDone cb0 = boxCb; Displayable bk0 = boxBack; if (ok && cb0 != null) cb0.done(t); else if (bk0 != null) display.setCurrent(bk0); else showMain(); }
            else if (boxMode == 21) { if (ok) { main.resF[fTab] = t.trim(); chooseFilterKind(); } else showMain(); }
        } else if (d == upForm) {
            if (c == cBack) { browse(filePath); return; }
            upTitle = fTitle.getString().trim(); upDesc = fDesc.getString().trim();
            if (upTitle.length() == 0) upTitle = "file";
            doUpload();
        } else if (d == files) {
            if (c == cBack) { pickAvatar = false; showMain(); return; }
            int i = files.getSelectedIndex(); if (i < 0 || i >= fileNames.size()) return;
            String n = (String) fileNames.elementAt(i);
            if (n.equals("..")) {
                String p = filePath; if (p.endsWith("/")) p = p.substring(0, p.length() - 1);
                int sl = p.lastIndexOf('/'); browse(sl < 0 ? "" : p.substring(0, sl + 1));
            } else if (n.endsWith("/")) browse(filePath.length() == 0 ? n : filePath + n);
            else pickFile(filePath + n);
        }
    }

    interface Pick { void on(int i); }

    // ================= man hinh Loading (logo + %, hoi thoat) =================
    class LoadCanvas extends Canvas implements Runnable {
        StoreMIDlet m; Image logo; int stage; boolean gone; String err = ""; boolean confirm, done, proceeded;
        LoadCanvas(StoreMIDlet m) { this.m = m; setFullScreenMode(true); logo = img("/logo.png"); start(); }
        void start() { err = ""; stage = 0; done = false; proceeded = false; prog = this; new Thread(this).start(); }
        int pct() {
            if (stage == 0) return 4;
            if (stage == 1) return 10 + (dlTotal > 0 ? 80 * dlDone / dlTotal : 35);
            return 100;
        }
        public void run() {
            while (!gone) {
                try {
                    stage = 1; repaint();
                    Vector v = m.fetchList(T_SIS);
                    m.main.setData(T_SIS, v);
                    err = ""; stage = 3; done = true; prog = null; repaint();
                    m.refreshMe();
                    proceed();
                    return;
                } catch (Throwable e) {
                    err = tr("Mất kết nối. Đang thử kết nối lại...", "Disconnected. Retrying..."); stage = 0; prog = null; repaint();
                    for (int w = 0; w < 40 && !gone; w++) { try { Thread.sleep(100); } catch (Exception x) {} }
                }
            }
        }
        void proceed() { if (confirm || proceeded || !done) return; proceeded = true; if (introSeen) m.showMain(); else m.showIntro(true); }
        protected void paint(Graphics g) {
            int w = getWidth(), h = getHeight();
            gradient(g, 0, 0, w, h, H1, H2);
            int ly = h / 2 - 44;
            if (logo != null) g.drawImage(logo, w / 2, ly, Graphics.VCENTER | Graphics.HCENTER);
            g.setColor(0xFFFFFF); g.setFont(fM()); g.drawString("MSV store", w / 2, ly + 56, Graphics.TOP | Graphics.HCENTER);
            g.setFont(fS()); g.drawString(tr("Kho ứng dụng cho máy đời cũ", "App store for classic phones"), w / 2, ly + 76, Graphics.TOP | Graphics.HCENTER);
            if (confirm) {
                g.setFont(fB()); g.drawString(tr("Có muốn thoát?", "Quit the app?"), w / 2, ly + 104, Graphics.TOP | Graphics.HCENTER);
                softkeys(g, w, h, tr("Có", "Yes"), tr("Không", "No"));
            } else {
                int p = pct(); Font f = fS(); g.setFont(f);
                int bw = w * 2 / 3, bx = (w - bw) / 2, by = ly + 104;
                if (err.length() > 0) {
                    Vector ls = wrapLines(f, err, w - 24); g.setColor(0xFFFFFF);
                    for (int i = 0; i < ls.size() && i < 3; i++) g.drawString((String) ls.elementAt(i), w / 2, by + i * (f.getHeight() + 1), Graphics.TOP | Graphics.HCENTER);
                } else {
                    g.setColor(0x000000); g.fillRoundRect(bx, by, bw, 8, 8, 8);
                    g.setColor(0xFFFFFF); g.fillRoundRect(bx, by, Math.max(8, bw * p / 100), 8, 8, 8);
                    g.drawString(tr("Đang tải... ", "Loading... ") + p + "%", w / 2, by + 14, Graphics.TOP | Graphics.HCENTER);
                }
                softkeys(g, w, h, null, tr("Thoát", "Exit"));
            }
        }
        void yes() { gone = true; m.notifyDestroyed(); }
        void no() { confirm = false; proceed(); repaint(); }
        void left() { if (confirm) yes(); repaint(); }
        void right() { if (confirm) no(); else { confirm = true; repaint(); } }
        protected void keyPressed(int k) {
            int ga = 0; try { ga = getGameAction(k); } catch (Exception e) {}
            if (k == -6 || k == -21) left(); else if (k == -7 || k == -22 || k == -8) right();
            else if (ga == FIRE && confirm) yes();
        }
        protected void pointerPressed(int x, int y) {
            if (y > getHeight() - 22) { if (x < getWidth() / 2) left(); else right(); }
            else if (err.length() > 0 && !confirm) { proceeded = true; if (introSeen) m.showMain(); else m.showIntro(true); }
        }
    }

    // ================= bang chon (ngon ngu, giao dien, loai, man hinh, o dia, tai khoan) =================
    class ChooseCanvas extends Canvas {
        StoreMIDlet m; String title; String[] items; int sel, mark, scroll; Pick cb; Runnable back;
        boolean band; String name, line2; Image headImg; int py, base; boolean drag;
        static final int RH = 30;
        ChooseCanvas(StoreMIDlet m, String title, String[] items, int mark, Pick cb, Runnable back) {
            this.m = m; this.title = title; this.items = items; this.mark = mark; this.cb = cb; this.back = back; sel = mark >= 0 ? mark : 0; setFullScreenMode(true);
        }
        int top() { return 36 + (band ? 54 : 0); }
        void fix() {
            int view = getHeight() - 22 - top(), total = items.length * RH + 8, max = Math.max(0, total - view);
            if (sel * RH < scroll) scroll = sel * RH; if ((sel + 1) * RH + 8 > scroll + view) scroll = (sel + 1) * RH + 8 - view;
            if (scroll > max) scroll = max; if (scroll < 0) scroll = 0;
        }
        protected void paint(Graphics g) {
            int w = getWidth(), h = getHeight(); fix();
            g.setColor(BG); g.fillRect(0, 0, w, h);
            gradient(g, 0, 0, w, 36, H1, H2); g.setColor(0xFFFFFF); g.setFont(fM()); g.drawString(clip(title, fM(), w - 20), 10, 10, Graphics.TOP | Graphics.LEFT);
            if (band) {
                g.setColor(CARD); g.fillRect(0, 36, w, 54); g.setColor(DIV); g.drawLine(0, 89, w, 89);
                avatar(g, 30, 63, 20, headImg, name);
                g.setColor(TXT); g.setFont(fB()); g.drawString(clip(name == null ? "" : name, fB(), w - 80), 58, 48, Graphics.TOP | Graphics.LEFT);
                g.setFont(fS()); g.setColor(SUB); g.drawString(clip(line2 == null ? "" : line2, fS(), w - 80), 58, 50 + fB().getHeight(), Graphics.TOP | Graphics.LEFT);
            }
            int top = top(), view = h - 22 - top;
            g.setClip(0, top, w, view); Font f = fS();
            for (int i = 0; i < items.length; i++) {
                int y = top + 4 + i * RH - scroll;
                if (y + RH < top || y > top + view) continue;
                boolean s = i == sel;
                g.setColor(s ? SEL : CARD); g.fillRoundRect(8, y, w - 16, RH - 4, 10, 10);
                g.setColor(s ? ACC : DIV); g.drawRoundRect(8, y, w - 16, RH - 4, 10, 10);
                g.setFont(s ? fB() : f); g.setColor(TXT);
                g.drawString(clip(items[i], f, w - 62), 20, y + (RH - 4 - f.getHeight()) / 2, Graphics.TOP | Graphics.LEFT);
                if (i == mark) { g.setColor(ACC); g.fillArc(w - 34, y + (RH - 4) / 2 - 6, 12, 12, 0, 360); g.setColor(s ? SEL : CARD); g.fillArc(w - 31, y + (RH - 4) / 2 - 3, 6, 6, 0, 360); }
            }
            g.setClip(0, 0, w, h);
            softkeys(g, w, h, tr("Chọn", "Select"), tr("Quay lại", "Back"));
        }
        void choose() { Pick p = cb; if (sel >= 0 && sel < items.length) p.on(sel); }
        protected void keyPressed(int k) { key(k); }
        protected void keyRepeated(int k) { key(k); }
        void key(int k) {
            int ga = 0; try { ga = getGameAction(k); } catch (Exception e) {}
            if (k == -7 || k == -22 || k == -8) { back.run(); return; }
            if (ga == DOWN || k == KEY_NUM8 || k == -2) { sel = (sel + 1) % items.length; }
            else if (ga == UP || k == KEY_NUM2 || k == -1) { sel = (sel + items.length - 1) % items.length; }
            else if (k == -6 || k == -21 || ga == FIRE || k == KEY_NUM5 || k == -5) { choose(); return; }
            repaint();
        }
        protected void pointerPressed(int x, int y) { py = y; base = scroll; drag = false; }
        protected void pointerDragged(int x, int y) { if (Math.abs(y - py) > 6) drag = true; if (drag) { scroll = base + (py - y); int view = getHeight() - 22 - top(); int max = Math.max(0, items.length * RH + 8 - view); if (scroll > max) scroll = max; if (scroll < 0) scroll = 0; repaint(); } }
        protected void pointerReleased(int x, int y) {
            if (drag) return;
            if (y > getHeight() - 22) { if (x < getWidth() / 2) choose(); else back.run(); return; }
            int i = (y - top() - 4 + scroll) / RH;
            if (y >= top() && i >= 0 && i < items.length) { sel = i; repaint(); choose(); }
        }
    }

    // ================= dang nhap / dang ky (dep, co hien mat khau) =================
    class AuthCanvas extends Canvas {
        StoreMIDlet m; boolean reg; String fEmail, fPass, fName = "", err = ""; boolean show; int foc, scroll, total, py, base; boolean drag;
        int[] rows; int[] ry = new int[8], rh = new int[8]; Image small;
        AuthCanvas(StoreMIDlet m, boolean reg) {
            this.m = m; this.reg = reg; fEmail = email; fPass = pw; setFullScreenMode(true);
            Image l = img("/logo.png"); if (l != null) small = fit(l, 26, 28); build();
        }
        void build() { rows = reg ? new int[] {0, 1, 2, 3, 4, 5} : new int[] {1, 2, 3, 4, 5}; if (foc >= rows.length) foc = 0; }
        int height(int id) { return id <= 2 ? 44 : id == 3 ? 26 : id == 4 ? 36 : 32; }
        void layout(int w, int h) {
            int y = 44; Vector ls = null;
            if (err.length() > 0) { ls = wrapLines(fS(), err, w - 24); y += ls.size() * (fS().getHeight() + 1) + 6; }
            for (int i = 0; i < rows.length; i++) { rh[i] = height(rows[i]); ry[i] = y; y += rh[i] + 4; }
            total = y + 4; int view = h - 22 - 36, max = Math.max(0, total - 36 - view);
            int top = ry[foc] - 36 - 4, bot = ry[foc] + rh[foc] - 36 + 4;
            if (top < scroll) scroll = top; if (bot > scroll + view) scroll = bot - view;
            if (scroll > max) scroll = max; if (scroll < 0) scroll = 0;
        }
        protected void paint(Graphics g) {
            int w = getWidth(), h = getHeight(); layout(w, h);
            g.setColor(BG); g.fillRect(0, 0, w, h);
            g.setClip(0, 36, w, h - 22 - 36);
            Font f = fS(), fb = fB();
            if (err.length() > 0) {
                Vector ls = wrapLines(f, err, w - 24); g.setFont(f); g.setColor(0xD64545);
                for (int i = 0; i < ls.size(); i++) g.drawString((String) ls.elementAt(i), 12, 40 - scroll + i * (f.getHeight() + 1), Graphics.TOP | Graphics.LEFT);
            }
            for (int i = 0; i < rows.length; i++) {
                int id = rows[i], y = ry[i] - scroll; boolean fo = i == foc;
                if (id <= 2) {
                    String label = id == 0 ? tr("Tên hiển thị (tùy chọn)", "Display name (optional)") : id == 1 ? "Email" : tr("Mật khẩu", "Password");
                    String val = id == 0 ? fName : id == 1 ? fEmail : fPass;
                    g.setFont(f); g.setColor(fo ? ACC : SUB); g.drawString(label, 14, y, Graphics.TOP | Graphics.LEFT);
                    int by = y + f.getHeight() + 1, bh = 44 - f.getHeight() - 3;
                    g.setColor(CARD); g.fillRoundRect(10, by, w - 20, bh, 10, 10);
                    g.setColor(fo ? ACC : DIV); g.drawRoundRect(10, by, w - 20, bh, 10, 10); if (fo) g.drawRoundRect(11, by + 1, w - 22, bh - 2, 10, 10);
                    String shown = val;
                    if (id == 2 && !show) { StringBuffer sb = new StringBuffer(); for (int k = 0; k < val.length() && k < 24; k++) sb.append('*'); shown = sb.toString(); }
                    g.setFont(fb); g.setColor(val.length() > 0 ? TXT : SUB);
                    g.drawString(clip(val.length() > 0 ? shown : (id == 1 ? "name@example.com" : id == 2 ? tr("nhập mật khẩu", "enter password") : tr("tên bạn", "your name")), fb, w - 40), 18, by + (bh - fb.getHeight()) / 2, Graphics.TOP | Graphics.LEFT);
                } else if (id == 3) {
                    if (fo) { g.setColor(SEL); g.fillRoundRect(10, y, w - 20, rh[i], 8, 8); }
                    g.setColor(ACC); g.drawRect(16, y + 6, 13, 13); if (show) { g.fillRect(19, y + 9, 8, 8); }
                    g.setFont(f); g.setColor(TXT); g.drawString(tr("Hiện mật khẩu", "Show password"), 38, y + (rh[i] - f.getHeight()) / 2, Graphics.TOP | Graphics.LEFT);
                } else if (id == 4) {
                    g.setColor(fo ? ACC2 : ACC); g.fillRoundRect(10, y, w - 20, rh[i], 18, 18);
                    if (fo) { g.setColor(0xFFFFFF); g.drawRoundRect(12, y + 2, w - 24, rh[i] - 4, 16, 16); }
                    g.setColor(ONACC == 0x1A0E10 ? 0x1A0E10 : 0xFFFFFF); g.setFont(fM());
                    g.drawString(reg ? tr("Tạo tài khoản", "Create account") : tr("Đăng nhập", "Log in"), w / 2, y + (rh[i] - fM().getHeight()) / 2, Graphics.TOP | Graphics.HCENTER);
                } else {
                    if (fo) { g.setColor(SEL); g.fillRoundRect(10, y, w - 20, rh[i], 8, 8); }
                    g.setColor(ACC); g.setFont(fb);
                    g.drawString(reg ? tr("Đã có tài khoản? Đăng nhập", "Have an account? Log in") : tr("Chưa có tài khoản? Đăng ký", "No account? Register"), w / 2, y + (rh[i] - fb.getHeight()) / 2, Graphics.TOP | Graphics.HCENTER);
                }
            }
            g.setClip(0, 0, w, h);
            gradient(g, 0, 0, w, 36, H1, H2);
            int tx = 10; if (small != null) { g.drawImage(small, 8, 4, Graphics.TOP | Graphics.LEFT); tx = 40; }
            g.setColor(0xFFFFFF); g.setFont(fM()); g.drawString(reg ? tr("Tạo tài khoản", "Create account") : tr("Đăng nhập", "Log in"), tx, 10, Graphics.TOP | Graphics.LEFT);
            softkeys(g, w, h, tr("Chọn", "Select"), tr("Quay lại", "Back"));
        }
        void activate() {
            int id = rows[foc]; err = "";
            if (id == 0) m.showBox(tr("Tên hiển thị", "Display name"), fName, 12, 24);
            else if (id == 1) m.showBox("Email", fEmail, 10, 80);
            else if (id == 2) m.showBox(tr("Mật khẩu", "Password"), fPass, 11, 128, show ? TextField.ANY : TextField.PASSWORD);
            else if (id == 3) { show = !show; repaint(); }
            else if (id == 4) {
                String e = fEmail.trim();
                if (e.indexOf('@') < 1 || e.indexOf('.', e.indexOf('@')) < 0) { err = tr("Email không hợp lệ.", "Invalid email."); repaint(); }
                else if (fPass.length() == 0) { err = tr("Hãy nhập mật khẩu.", "Please enter a password."); repaint(); }
                else m.doAuth(reg, e, fPass, fName);
            } else { reg = !reg; foc = 0; err = ""; build(); repaint(); }
        }
        protected void keyPressed(int k) { key(k); }
        protected void keyRepeated(int k) { key(k); }
        void key(int k) {
            int ga = 0; try { ga = getGameAction(k); } catch (Exception e) {}
            if (k == -7 || k == -22 || k == -8) { m.showMain(); return; }
            if (ga == DOWN || k == KEY_NUM8 || k == -2) { foc = (foc + 1) % rows.length; repaint(); }
            else if (ga == UP || k == KEY_NUM2 || k == -1) { foc = (foc + rows.length - 1) % rows.length; repaint(); }
            else if (k == -6 || k == -21 || ga == FIRE || k == KEY_NUM5 || k == -5) activate();
        }
        protected void pointerPressed(int x, int y) { py = y; base = scroll; drag = false; }
        protected void pointerDragged(int x, int y) { if (Math.abs(y - py) > 6) drag = true; if (drag) { scroll = base + (py - y); if (scroll < 0) scroll = 0; repaint(); } }
        protected void pointerReleased(int x, int y) {
            if (drag) return;
            if (y > getHeight() - 22) { if (x < getWidth() / 2) activate(); else m.showMain(); return; }
            for (int i = 0; i < rows.length; i++) if (y >= ry[i] - scroll && y < ry[i] - scroll + rh[i] + 4 && y > 36) { foc = i; repaint(); activate(); return; }
        }
    }

    // ================= man hinh chu (gioi thieu / info / download) =================
    class TextCanvas extends Canvas {
        StoreMIDlet m; String title, body, close; boolean logoHdr, ack; Vector lines; int lw = -1, scroll, py, base; boolean drag; Image small;
        TextCanvas(StoreMIDlet m, String title, String body, String close, boolean logoHdr, boolean ack) {
            this.m = m; this.title = title; this.body = body; this.close = close; this.logoHdr = logoHdr; this.ack = ack; setFullScreenMode(true);
            Image l = img("/logo.png"); if (l != null) small = fit(l, 28, 28);
        }
        protected void paint(Graphics g) {
            int w = getWidth(), h = getHeight(); Font f = fS();
            g.setColor(BG); g.fillRect(0, 0, w, h);
            gradient(g, 0, 0, w, 36, H1, H2);
            int tx = 10;
            if (logoHdr && small != null) { g.drawImage(small, 8, 4, Graphics.TOP | Graphics.LEFT); tx = 42; }
            g.setColor(0xFFFFFF); g.setFont(fM()); g.drawString(title, tx, 10, Graphics.TOP | Graphics.LEFT);
            if (lines == null || lw != w) { lines = wrapLines(f, body, w - 22); lw = w; }
            int top = 40, bottom = h - 22, lh = f.getHeight() + 2, total = lines.size() * lh + 12, view = bottom - top;
            int max = Math.max(0, total - view); if (scroll > max) scroll = max; if (scroll < 0) scroll = 0;
            g.setClip(0, top, w, view); g.setFont(f); g.setColor(TXT);
            for (int i = 0; i < lines.size(); i++) {
                int y = top + 6 + i * lh - scroll;
                if (y + lh < top || y > bottom) continue;
                g.drawString((String) lines.elementAt(i), 10, y, Graphics.TOP | Graphics.LEFT);
            }
            g.setClip(0, 0, w, h);
            if (max > 0) { int bh = Math.max(14, view * view / total); int by = top + (view - bh) * scroll / max; g.setColor(DIV); g.fillRect(w - 5, top, 3, view); g.setColor(ACC); g.fillRect(w - 5, by, 3, bh); }
            softkeys(g, w, h, null, close);
        }
        void go() { if (ack) { introSeen = true; saveCfg(); } m.showMain(); }
        protected void keyPressed(int k) {
            int ga = 0; try { ga = getGameAction(k); } catch (Exception e) {}
            if (k == -7 || k == -22 || k == -8 || k == -6 || k == -21) go();
            else if (ga == FIRE && ack) go();
            else if (ga == DOWN) scroll += 28; else if (ga == UP) scroll -= 28;
            repaint();
        }
        protected void keyRepeated(int k) { int ga = 0; try { ga = getGameAction(k); } catch (Exception e) {} if (ga == UP || ga == DOWN) keyPressed(k); }
        protected void pointerPressed(int x, int y) { py = y; base = scroll; drag = false; }
        protected void pointerDragged(int x, int y) { if (Math.abs(y - py) > 5) drag = true; scroll = base + (py - y); repaint(); }
        protected void pointerReleased(int x, int y) { if (!drag && y > getHeight() - 22 && x > getWidth() / 2) go(); }
    }

    // ================= man hinh trang thai (dang nhap / dang tai) =================
    class StatusCanvas extends Canvas {
        StoreMIDlet m; String title, msg = "", leftLabel, rightLabel; boolean busy = true; Runnable onLeft, onRight;
        StatusCanvas(StoreMIDlet m, String title) { this.m = m; this.title = title; setFullScreenMode(true); }
        protected void paint(Graphics g) {
            int w = getWidth(), h = getHeight(); Font f = fS();
            g.setColor(BG); g.fillRect(0, 0, w, h);
            gradient(g, 0, 0, w, 36, H1, H2); g.setColor(0xFFFFFF); g.setFont(fM()); g.drawString(title, 10, 10, Graphics.TOP | Graphics.LEFT);
            g.setColor(TXT); g.setFont(f);
            Vector ls = wrapLines(f, msg, w - 24);
            for (int i = 0; i < ls.size() && 48 + i * (f.getHeight() + 2) < h - 60; i++) g.drawString((String) ls.elementAt(i), 12, 48 + i * (f.getHeight() + 2), Graphics.TOP | Graphics.LEFT);
            if (busy) bar(g, 14, h - 52, w - 28, 8, DIV, ACC);
            softkeys(g, w, h, leftLabel, rightLabel);
        }
        void left() { if (onLeft != null && !busy) { Runnable r = onLeft; r.run(); } }
        void right() { if (onRight != null && !busy) { Runnable r = onRight; r.run(); } }
        protected void keyPressed(int k) { if (k == -6 || k == -21) left(); else if (k == -7 || k == -22 || k == -8) right(); }
        protected void pointerReleased(int x, int y) { if (y > getHeight() - 22) { if (x < getWidth() / 2) left(); else right(); } }
    }

    // ================= xem anh (khong luu) =================
    class ViewCanvas extends Canvas implements Runnable {
        StoreMIDlet m; Entry it; Image im; String msg = "";
        ViewCanvas(StoreMIDlet m, Entry it) { this.m = m; this.it = it; setFullScreenMode(true); prog = this; new Thread(this).start(); }
        public void run() {
            try {
                byte[] d = getUrl(it.file);
                Image raw = Image.createImage(d, 0, d.length); d = null;
                im = fit(raw, getWidth(), getHeight() - 58);
            } catch (Throwable t) { msg = errText(t); }
            prog = null; repaint();
        }
        protected void paint(Graphics g) {
            int w = getWidth(), h = getHeight(); Font f = fB();
            g.setColor(0x000000); g.fillRect(0, 0, w, h);
            gradient(g, 0, 0, w, 30, H1, H2); g.setFont(f); g.setColor(0xFFFFFF); g.drawString(clip(it.title, f, w - 14), 8, 8, Graphics.TOP | Graphics.LEFT);
            if (im != null) g.drawImage(im, w / 2, 30 + (h - 52) / 2, Graphics.VCENTER | Graphics.HCENTER);
            else if (msg.length() > 0) { g.setColor(0xFFFFFF); g.setFont(fS()); Vector ls = wrapLines(fS(), msg, w - 20); for (int i = 0; i < ls.size(); i++) g.drawString((String) ls.elementAt(i), 10, h / 2 - 20 + i * 16, Graphics.TOP | Graphics.LEFT); }
            else { g.setColor(0xFFFFFF); g.drawString(tr("Đang tải ảnh...", "Loading photo..."), w / 2, h / 2 - 16, Graphics.TOP | Graphics.HCENTER); bar(g, 24, h / 2 + 6, w - 48, 6, 0x333333, ACC); }
            softkeys(g, w, h, null, tr("Quay lại", "Back"));
        }
        void back() { prog = null; m.showMain(); }
        protected void keyPressed(int k) { back(); }
        protected void pointerReleased(int x, int y) { back(); }
    }

    // ================= phat video / nhac trong app =================
    class PlayCanvas extends Canvas implements Runnable {
        StoreMIDlet m; Entry it; boolean video, buffering = true, paused, full; Player p; String msg = "";
        PlayCanvas(StoreMIDlet m, Entry it, boolean video) { this.m = m; this.it = it; this.video = video; setFullScreenMode(true); prog = this; new Thread(this).start(); }
        public void run() {
            try {
                byte[] d = getUrl(it.file);
                buffering = false; prog = null; repaint();
                try { p = Manager.createPlayer(new ByteArrayInputStream(d), ext2mime(it.ext)); }
                catch (Exception e) { p = Manager.createPlayer("http://" + HOST + it.file.substring(it.file.indexOf(HOST) + HOST.length())); }
                d = null;
                p.realize(); p.prefetch();
                if (video) {
                    VideoControl vc = (VideoControl) p.getControl("VideoControl");
                    if (vc != null) {
                        vc.initDisplayMode(VideoControl.USE_DIRECT_VIDEO, this);
                        try { vc.setDisplayLocation(0, 30); vc.setDisplaySize(getWidth(), getHeight() - 56); } catch (Exception e) {}
                        vc.setVisible(true);
                    }
                }
                p.start(); msg = video ? "" : tr("Đang phát nhạc...", "Playing...");
            } catch (Throwable e) { buffering = false; msg = errText(e); }
            prog = null; repaint();
        }
        protected void paint(Graphics g) {
            int w = getWidth(), h = getHeight(); Font f = fB();
            g.setColor(0x000000); g.fillRect(0, 0, w, h);
            gradient(g, 0, 0, w, 30, H1, H2); g.setFont(f); g.setColor(0xFFFFFF); g.drawString(clip(it.title, f, w - 14), 8, 8, Graphics.TOP | Graphics.LEFT);
            if (buffering) { g.drawString(tr("Đang tải bộ đệm...", "Buffering..."), w / 2, h / 2 - 16, Graphics.TOP | Graphics.HCENTER); bar(g, 24, h / 2 + 6, w - 48, 6, 0x333333, ACC); }
            else if (msg.length() > 0) { g.setColor(0xDDDDDD); g.setFont(fS()); Vector ls = wrapLines(fS(), msg, w - 20); for (int i = 0; i < ls.size(); i++) g.drawString((String) ls.elementAt(i), 10, h / 2 - 20 + i * 16, Graphics.TOP | Graphics.LEFT); }
            softkeys(g, w, h, p != null ? (paused ? tr("Tiếp", "Resume") : tr("Tạm dừng", "Pause")) : null, tr("Dừng", "Stop"));
            if (video && p != null) { g.setFont(fS()); g.setColor(0xBBBBBB); g.drawString(tr("7: toàn màn hình", "7: full screen"), w / 2, h - 19, Graphics.TOP | Graphics.HCENTER); }
        }
        void toggleFull() {
            if (p == null || !video) return;
            try { VideoControl vc = (VideoControl) p.getControl("VideoControl"); full = !full; vc.setDisplayFullScreen(full); if (!full) { vc.setDisplayLocation(0, 30); vc.setDisplaySize(getWidth(), getHeight() - 56); } } catch (Throwable e) {}
            repaint();
        }
        void stop() { prog = null; if (p != null) { try { p.close(); } catch (Exception e) {} } m.showMain(); }
        void toggle() { if (p == null) return; try { if (paused) p.start(); else p.stop(); paused = !paused; } catch (Exception e) {} repaint(); }
        protected void keyPressed(int k) {
            int ga = 0; try { ga = getGameAction(k); } catch (Exception e) {}
            if (k == KEY_NUM7 || k == KEY_STAR) toggleFull(); else if (k == -6 || k == -21 || ga == FIRE) toggle(); else stop();
        }
        protected void pointerReleased(int x, int y) { if (y > getHeight() - 22 && x < getWidth() / 2) toggle(); else stop(); }
    }

    // ================= man hinh cua hang =================
    class MainCanvas extends Canvas {
        StoreMIDlet m; int w, h; boolean compact;
        int hdrH, tabY, tabH = 26, listY, listH, ROW = 50;
        Vector[] data = new Vector[8]; Vector view = new Vector();
        int tab = 0, sel = 0, scrollY = 0, zone = 2, hsel = 0, tabOff = 0;
        String query = "", status = "";
        Entry cur; int dscroll, dtotal; String dmsg = ""; boolean busy;
        boolean menuOpen, confirm; int msel, confirmKind; String confirmMsg = "";
        Vector chat = new Vector(); int cscroll, ctotal; boolean aiBusy, stick = true;
        int[] tabX = new int[8], tabW = new int[8]; int upX, gearR, searchX, searchW, searchY, searchH, btnY, btnH, menuTop, menuItemH, menuW;
        int px, py, base; boolean dragged; boolean pressedOk;
        String[] resF = new String[8], kindF = new String[8], cpF = new String[8]; boolean[] asked = new boolean[8];
        StringBuffer keybuf = new StringBuffer(); long lastKey; String toast = ""; long toastUntil; Image logoS;
        int delX, delW, banX, banW, actY, actH;
        // hieu ung truot tab
        Image aOld, aNew; int aDir, aOff, aFrom, aTo; boolean aRun, hdrag; long aStart, pTime;
        void paintBody(Graphics g) { if (tab == T_AI) paintChat(g); else if (tab == T_UP) paintUpload(g); else paintList(g); }
        Image snapBody() {
            try {
                layout(); int by = tabY + tabH, bh = h - 22 - by; Image im = Image.createImage(w, bh); Graphics ig = im.getGraphics();
                ig.setColor(BG); ig.fillRect(0, 0, w, bh); ig.translate(0, -by); paintBody(ig); ig.translate(0, by); return im;
            } catch (Throwable t) { return null; }
        }
        void paintSlide(Graphics g) {
            int by = tabY + tabH, bh = h - 22 - by; g.setClip(0, by, w, bh);
            int xo = aDir > 0 ? -aOff : aOff, xn = aDir > 0 ? w - aOff : aOff - w;
            if (aOld != null) g.drawImage(aOld, xo, by, Graphics.TOP | Graphics.LEFT);
            if (aNew != null) g.drawImage(aNew, xn, by, Graphics.TOP | Graphics.LEFT);
            g.setClip(0, 0, w, h);
        }
        void endSlide() { aRun = false; hdrag = false; aOld = null; aNew = null; aOff = 0; }
        void slideTo(final int target) {
            aStart = System.currentTimeMillis();
            new Thread(new Runnable() { public void run() {
                try {
                    int from = aOff; long t0 = System.currentTimeMillis(); int dur = 110 + 130 * Math.abs(target - from) / Math.max(1, w);
                    while (aRun) {
                        long el = System.currentTimeMillis() - t0; if (el >= dur) break;
                        int p = (int) (el * 100 / dur), q = 100 - p, e = 100 - (q * q * q) / 10000;
                        aOff = from + (target - from) * e / 100; repaint(); serviceRepaints(); try { Thread.sleep(6); } catch (Exception ex) {}
                    }
                } catch (Throwable t) {}
                endSlide(); repaint();
            }}).start();
        }
        void goTab(int t) {
            if (t < 0 || t > T_UP || t == tab) return;
            if (aRun || cur != null || menuOpen || confirm) { selectTab(t); return; }
            int dir = t > tab ? 1 : -1, from = tab; Image o = snapBody();
            selectTab(t); Image n = snapBody();
            if (o == null || n == null) { repaint(); return; }
            aOld = o; aNew = n; aDir = dir; aOff = 0; aFrom = from; aTo = t; aRun = true; slideTo(w);
        }
        void prepSwipe(int dir) {
            aDir = dir; aOld = snapBody(); aNew = null; int nt = tab + dir; aFrom = tab; aTo = tab;
            if (nt >= 0 && nt <= T_UP) {
                int sTab = tab, sSel = sel, sScroll = scrollY; Vector sView = view; String sStatus = status, sQ = query;
                tab = nt; sel = 0; scrollY = 0; query = "";
                if (isList()) { if (data[nt] != null) applyFilter(); else { view = new Vector(); status = tr("Đang tải...", "Loading..."); } } else { view = new Vector(); status = ""; }
                aNew = snapBody(); aTo = nt;
                tab = sTab; sel = sSel; scrollY = sScroll; view = sView; status = sStatus; query = sQ;
            }
            aRun = true; aStart = System.currentTimeMillis();
        }

        MainCanvas(StoreMIDlet m) {
            this.m = m; setFullScreenMode(true);
            for (int i = 0; i < 8; i++) { resF[i] = ""; kindF[i] = ""; cpF[i] = ""; }
            Image lg = img("/logo.png"); if (lg != null) logoS = fit(lg, 24, 26);
            new Thread(new Runnable() { public void run() {
                try { while (true) { Thread.sleep(15000); if (isShown()) repaint(); } } catch (Exception e) {}
            }}).start();
        }
        boolean isList() { return tab <= T_IMG || tab == T_MSG; }
        boolean filterOn() { return tab <= T_JAR && (resF[tab].length() > 0 || kindF[tab].length() > 0 || cpF[tab].length() > 0); }
        boolean passes(Entry e) {
            if (tab > T_JAR) return true;
            String rf = resF[tab], kf = kindF[tab];
            if (kf.length() > 0 && !kf.equals(e.kind)) return false;
            if (cpF[tab].length() > 0 && !cpMatch(e.cp, cpF[tab])) return false;
            if (rf.length() > 0 && e.res.length() > 0 && e.res.toLowerCase().indexOf("any") < 0 && e.res.indexOf(rf) < 0) return false;
            return true;
        }
        String chip() {
            StringBuffer sb = new StringBuffer(tr("Lọc: ", "Filter: "));
            if (query.length() > 0) sb.append('"').append(query).append("\" ");
            if (tab <= T_JAR && cpF[tab].length() > 0) sb.append(platLabel(cpF[tab])).append(' ');
            if (tab <= T_JAR && resF[tab].length() > 0) sb.append(resF[tab]).append(' ');
            if (tab <= T_JAR && kindF[tab].length() > 0) sb.append(kindLabel(kindF[tab])).append(' ');
            sb.append('(').append(view.size()).append(')');
            return sb.toString();
        }
        boolean canDel() { return cur != null && token.length() > 0 && (admin || (uid.length() > 0 && uid.equals(cur.uid))); }
        boolean canBan() { return cur != null && admin && cur.uid.length() > 0 && !cur.uid.equals(uid); }
        void toast(String t) {
            toast = t; toastUntil = System.currentTimeMillis() + 3000; repaint();
            new Thread(new Runnable() { public void run() { try { Thread.sleep(3100); } catch (Exception e) {} repaint(); }}).start();
        }
        void paintToast(Graphics g) {
            Font f = fS(); Vector ls = wrapLines(f, toast, w - 48); int lh = f.getHeight() + 1, th = ls.size() * lh + 12, ty = h - 22 - th - 8;
            g.setColor(0x2A2224); g.fillRoundRect(16, ty, w - 32, th, 12, 12); g.setColor(0xFFFFFF); g.setFont(f);
            for (int i = 0; i < ls.size(); i++) g.drawString((String) ls.elementAt(i), w / 2, ty + 6 + i * lh, Graphics.TOP | Graphics.HCENTER);
        }
        boolean unlockKey(int k) {
            int ch = -1;
            if (k >= 'A' && k <= 'Z') ch = k; else if (k >= 'a' && k <= 'z') ch = k - 32; else if (k >= '0' && k <= '9') ch = k;
            long now = System.currentTimeMillis();
            if (now - lastKey > 6000) keybuf.setLength(0);
            lastKey = now;
            if (ch < 0) return false;
            int n = keybuf.length();
            if (n == 0) { if (ch == 'M') keybuf.append('M'); return false; }
            if (n < 3 && ch != "MSV".charAt(n)) { keybuf.setLength(0); if (ch == 'M') keybuf.append('M'); return false; }
            keybuf.append((char) ch);
            if (keybuf.length() == 16) { String seq = keybuf.toString(); keybuf.setLength(0); tryUnlock(seq); }
            return n >= 3;
        }
        void tryUnlock(final String seq) {
            if (token.length() == 0) { toast(tr("Hãy đăng nhập trước, rồi nhập lại chuỗi này.", "Log in first, then type it again.")); return; }
            new Thread(new Runnable() { public void run() {
                try {
                    String[] f = split(str(getApi("/api/nonce", true)).trim(), '|');
                    if (!f[0].equals("ok") || f.length < 2) { toast(tr("Chưa mở được. Thử đăng nhập lại.", "Could not unlock. Try logging in again.")); return; }
                    String res = post("/api/unlock", utf8("n=" + f[1] + "&r=" + sha256hex(f[1] + ":" + seq)), "application/x-www-form-urlencoded", true);
                    if (res.trim().startsWith("ok")) { admin = true; saveCfg(); toast(tr("Đã mở quyền quản trị.", "Admin unlocked.")); }
                    else toast(tr("Chuỗi không đúng.", "Wrong sequence."));
                } catch (Throwable t) { toast(tr("Lỗi kết nối: ", "Connection error: ") + lastErr); }
            }}).start();
        }
        String[] tabNames() { return new String[] {"SIS/SISX", "Jar/Jad", "Video", "Music", tr("Ảnh", "Photos"), "AI", "Chat"}; }
        void layout() {
            w = getWidth(); h = getHeight(); compact = w < 300;
            hdrH = compact ? 58 : 38; tabY = hdrH;
            listY = tabY + tabH + (isList() && (query.length() > 0 || filterOn()) ? 20 : 0); listH = h - 22 - listY;
        }
        void setData(int t, Vector v) { data[t] = v; if (t == tab) applyFilter(); }
        void applyFilter() {
            view = new Vector(); Vector src = data[tab]; String q = query.toLowerCase();
            if (src != null) for (int i = 0; i < src.size(); i++) { Entry e = (Entry) src.elementAt(i); if ((q.length() == 0 || e.title.toLowerCase().indexOf(q) >= 0) && passes(e)) view.addElement(e); }
            if (sel >= view.size()) sel = Math.max(0, view.size() - 1);
            clampScroll(); repaint();
        }
        int gridCols() { return Math.max(2, w / 80); }
        int perRow() { return tab == T_IMG ? gridCols() : 1; }
        int rowH() { return tab == T_IMG ? w / gridCols() : ROW; }
        int rowsN() { return (view.size() + perRow() - 1) / perRow(); }
        void clampScroll() { layout(); int max = Math.max(0, rowsN() * rowH() - listH); if (scrollY > max) scrollY = max; if (scrollY < 0) scrollY = 0; }
        void ensureVisible() { layout(); int r = sel / perRow(), rh = rowH(); if (r * rh < scrollY) scrollY = r * rh; if ((r + 1) * rh > scrollY + listH) scrollY = (r + 1) * rh - listH; clampScroll(); }
        void selectTab(int t) {
            if (t < 0 || t > T_UP) return;
            tab = t; sel = 0; scrollY = 0; query = ""; cur = null; dmsg = "";
            if (isList()) { if (data[t] == null) loadTab(t); else { if (t != T_MSG) shuffleVec(data[t]); applyFilter(); } } else { view = new Vector(); status = ""; }
            repaint();
        }
        boolean iconBusy;
        void ensureIcons() {
            if (iconBusy || view == null || !isList()) return;
            final int t = tab; int a = Math.max(0, sel - 4), b = Math.min(view.size(), sel + 20); boolean need = false;
            try { for (int i = a; i < b; i++) { Entry e = (Entry) view.elementAt(i); if (t == T_MSG ? m.needAv(e) : m.needIcon(e)) { need = true; break; } } } catch (Throwable x) { return; }
            if (!need) return;
            iconBusy = true;
            new Thread(new Runnable() { public void run() {
                try { for (int i = a0(); i < b0() && t == tab && i < view.size(); i++) { Entry e = (Entry) view.elementAt(i); if (t == T_MSG) m.loadAv(e); else m.loadIcon(e); repaint(); } } catch (Throwable x) {}
                iconBusy = false;
            }}).start();
        }
        int a0() { return Math.max(0, sel - 4); }
        int b0() { return Math.min(view.size(), sel + 20); }
        void loadTab(final int t) {
            status = tr("Đang tải...", "Loading..."); view = new Vector(); repaint();
            new Thread(new Runnable() { public void run() {
                try {
                    Vector v = m.fetchList(t); if (t != T_MSG) shuffleVec(v); data[t] = v;
                    status = "";
                    if (t == tab) applyFilter();
                    ensureIcons();
                } catch (Throwable e) { status = tr("Lỗi kết nối: ", "Connection error: ") + lastErr; if (t == tab) repaint(); }
            }}).start();
        }
        void reloadAll() { for (int i = 0; i < data.length; i++) data[i] = null; if (isList()) loadTab(tab); }

        // ---------- ve ----------
        String perr = "";
        protected void paint(Graphics g) {
            try { layout(); } catch (Throwable t) { perr = "layout: " + t; }
            try { ensureIcons(); } catch (Throwable t) {}
            g.setColor(BG); g.fillRect(0, 0, w, h);
            if (cur != null) { try { paintDetail(g); } catch (Throwable t) { perr = "detail: " + t; } }
            else {
                try { if (aRun) paintSlide(g); else paintBody(g); } catch (Throwable t) { perr = "body: " + t; g.setClip(0, 0, w, h); }
                try { paintTabs(g); } catch (Throwable t) { perr = "tabs: " + t; g.setClip(0, 0, w, h); }
                try { paintHeader(g); } catch (Throwable t) { perr = "header: " + t; g.setClip(0, 0, w, h); }
                try {
                    if (isList() && (query.length() > 0 || filterOn())) {
                        g.setColor(SEL); g.fillRect(0, tabY + tabH, w, 20); g.setColor(ACC2); g.setFont(fS());
                        g.drawString(clip(chip(), fS(), w - 14), 8, tabY + tabH + 3, Graphics.TOP | Graphics.LEFT);
                    }
                } catch (Throwable t) { perr = "chip: " + t; g.setClip(0, 0, w, h); }
                try { softkeys(g, w, h, leftLabel(), tr("Thoát", "Exit")); } catch (Throwable t) { perr = "keys: " + t; g.setClip(0, 0, w, h); }
            }
            try {
                if (menuOpen) paintMenu(g);
                if (confirm) paintConfirm(g);
                if (toast.length() > 0 && System.currentTimeMillis() < toastUntil) paintToast(g);
            } catch (Throwable t) { perr = "overlay: " + t; g.setClip(0, 0, w, h); }
            if (perr.length() > 0) {
                try { g.setClip(0, 0, w, h); Font f = fS(); g.setColor(0xB71C1C); g.fillRect(0, h - 2 * f.getHeight() - 22, w, 2 * f.getHeight() + 4); g.setColor(0xFFFFFF); g.setFont(f);
                    Vector ls = wrapLines(f, perr, w - 6); for (int i = 0; i < ls.size() && i < 2; i++) g.drawString((String) ls.elementAt(i), 3, h - 2 * f.getHeight() - 20 + i * f.getHeight(), Graphics.TOP | Graphics.LEFT);
                } catch (Throwable t) {}
            }
        }
        String leftLabel() {
            if (isList()) return view.size() == 0 ? tr("Làm mới", "Refresh") : tab == T_MSG ? tr("Mở", "Open") : tab == T_SIS || tab == T_JAR ? tr("Tải", "Get") : tab == T_VID || tab == T_IMG ? tr("Xem", "View") : tr("Nghe", "Play");
            if (tab == T_AI) return token.length() > 0 ? tr("Mở MSVAi", "Open MSVAi") : tr("Hỏi", "Ask");
            return tr("Đăng file", "Publish");
        }
        void paintHeader(Graphics g) {
            gradient(g, 0, 0, w, hdrH, H1, H2);
            int gy = compact ? 16 : 19; gearR = 36;
            if (zone == 0 && hsel == 0) { g.setColor(0xFFFFFF); g.drawArc(7, gy - 13, 26, 26, 0, 360); g.drawArc(8, gy - 12, 24, 24, 0, 360); }
            gear(g, 20, gy, 0xFFFFFF, H2);
            if (logoS != null && w >= 200) g.drawImage(logoS, 38, gy, Graphics.VCENTER | Graphics.LEFT);
            Font fm = fM(); g.setFont(fm); g.setColor(0xFFFFFF);
            g.drawString("MSV store", w >= 200 ? 66 : 42, gy - fm.getHeight() / 2, Graphics.TOP | Graphics.LEFT);
            Calendar c = Calendar.getInstance();
            String tm = p2(c.get(Calendar.HOUR_OF_DAY)) + ":" + p2(c.get(Calendar.MINUTE));
            String dt = p2(c.get(Calendar.DAY_OF_MONTH)) + "/" + p2(c.get(Calendar.MONTH) + 1) + "/" + c.get(Calendar.YEAR);
            Font fb = fB(), fs = fS();
            int tx;
            if (compact) { tx = w - 8; g.setFont(fb); g.drawString(tm, tx, 3, Graphics.TOP | Graphics.RIGHT); g.setFont(fs); g.drawString(dt, tx, 3 + fb.getHeight(), Graphics.TOP | Graphics.RIGHT); searchX = 8; searchW = w - 16; searchY = 32; searchH = 22; }
            else {
                int cw = Math.max(fb.stringWidth(tm), fs.stringWidth(dt));
                int cx = (w >= 200 ? 66 : 42) + fm.stringWidth("MSV store") + 14;
                g.setFont(fb); g.drawString(tm, cx + cw / 2, 3, Graphics.TOP | Graphics.HCENTER); g.setFont(fs); g.drawString(dt, cx + cw / 2, 3 + fb.getHeight(), Graphics.TOP | Graphics.HCENTER);
                searchX = cx + cw + 12; searchW = w - searchX - 8; searchY = 7; searchH = 24;
            }
            g.setColor(CARD); g.fillRoundRect(searchX, searchY, searchW, searchH, searchH, searchH);
            if (zone == 0 && hsel == 1) { g.setColor(ACC); g.drawRoundRect(searchX, searchY, searchW, searchH, searchH, searchH); g.drawRoundRect(searchX + 1, searchY + 1, searchW - 2, searchH - 2, searchH, searchH); }
            magnifier(g, searchX + 9, searchY + (searchH - 13) / 2, SUB);
            g.setFont(fS()); g.setColor(query.length() > 0 ? TXT : SUB);
            g.drawString(clip(query.length() > 0 ? query : "search...", fS(), searchW - 36), searchX + 28, searchY + (searchH - fS().getHeight()) / 2, Graphics.TOP | Graphics.LEFT);
        }
        void paintTabs(Graphics g) {
            g.setColor(CARD); g.fillRect(0, tabY, w, tabH); g.setColor(DIV); g.drawLine(0, tabY + tabH - 1, w, tabY + tabH - 1);
            String[] names = tabNames(); Font f = fB(); g.setFont(f);
            int avail = w - 36, x = 0;
            for (int i = 0; i < names.length; i++) { tabW[i] = f.stringWidth(names[i]) + 18; tabX[i] = x; x += tabW[i]; }
            if (tab < names.length) { if (tabX[tab] + tabW[tab] - tabOff > avail) tabOff = tabX[tab] + tabW[tab] - avail; if (tabX[tab] - tabOff < 0) tabOff = tabX[tab]; }
            else tabOff = Math.max(0, x - avail); if (x <= avail) tabOff = 0;
            g.setClip(0, tabY, avail, tabH);
            for (int i = 0; i < names.length; i++) {
                int tx = tabX[i] - tabOff; boolean a = i == tab;
                if (a && zone == 1) { g.setColor(SEL); g.fillRect(tx, tabY, tabW[i], tabH - 1); }
                g.setColor(a ? ACC : SUB); g.drawString(names[i], tx + tabW[i] / 2, tabY + (tabH - f.getHeight()) / 2, Graphics.TOP | Graphics.HCENTER);
                if (a && !aRun) { g.setColor(ACC); g.fillRect(tx + 4, tabY + tabH - 4, tabW[i] - 8, 3); }
            }
            g.setClip(0, 0, w, h);
            upX = w - 36; boolean ua = tab == T_UP;
            g.setColor(CARD); g.fillRect(upX, tabY, 36, tabH - 1);
            if (ua && zone == 1) { g.setColor(SEL); g.fillRect(upX, tabY, 36, tabH - 1); }
            upArrow(g, upX + 18, tabY + 10, ua ? ACC : SUB);
            if (ua && !aRun) { g.setColor(ACC); g.fillRect(upX + 4, tabY + tabH - 4, 28, 3); }
            if (aRun) {
                int nn = names.length, f0 = aFrom, t0 = aTo;
                int fx = f0 < nn ? tabX[f0] - tabOff + 4 : upX + 4, fw = f0 < nn ? tabW[f0] - 8 : 28, tx2 = t0 < nn ? tabX[t0] - tabOff + 4 : upX + 4, tw = t0 < nn ? tabW[t0] - 8 : 28;
                int pr = aOff * 1000 / Math.max(1, w); if (pr > 1000) pr = 1000;
                g.setColor(ACC); g.fillRect(fx + (tx2 - fx) * pr / 1000, tabY + tabH - 4, fw + (tw - fw) * pr / 1000, 3);
            }
        }
        void paintList(Graphics g) {
            if (tab == T_MSG) { paintInbox(g); return; }
            if (tab == T_IMG) { paintGrid(g); return; }
            g.setClip(0, listY, w, listH);
            if (view.size() == 0) {
                g.setColor(SUB); g.setFont(fS());
                String s = status.length() > 0 ? status : tr("Chưa có mục nào ở đây.", "Nothing here yet.");
                Vector ls = wrapLines(fS(), s, w - 30);
                for (int i = 0; i < ls.size(); i++) g.drawString((String) ls.elementAt(i), w / 2, listY + 24 + i * 16, Graphics.TOP | Graphics.HCENTER);
            }
            Font fb = fB(), fs = fS();
            for (int i = 0; i < view.size(); i++) {
                int y = listY + i * ROW - scrollY;
                if (y + ROW < listY || y > listY + listH) continue;
                Entry e = (Entry) view.elementAt(i);
                if (i == sel && zone == 2) { g.setColor(SEL); g.fillRect(0, y, w, ROW); g.setColor(ACC); g.fillRect(0, y, 3, ROW); }
                tile(g, 10, y + (ROW - 38) / 2, 38, e);
                String size = e.ext.toUpperCase() + " " + fmtSize(e.kb); String sub2 = sub2(e);
                g.setFont(fb); g.setColor(TXT);
                int sw = fs.stringWidth(size);
                g.drawString(clip(e.title, fb, w - 62 - (compact ? 0 : sw + 8)), 58, y + 8, Graphics.TOP | Graphics.LEFT);
                g.setFont(fs); g.setColor(SUB);
                if (compact) g.drawString(clip(size + (sub2.length() > 0 ? " · " : "") + sub2, fs, w - 70), 58, y + 8 + fb.getHeight() + 2, Graphics.TOP | Graphics.LEFT);
                else {
                    g.drawString(size, w - 12, y + 8, Graphics.TOP | Graphics.RIGHT);
                    if (sub2.length() > 0) g.drawString(clip(sub2, fs, w - 80), 58, y + 8 + fb.getHeight() + 2, Graphics.TOP | Graphics.LEFT);
                }
                g.setColor(DIV); g.drawLine(58, y + ROW - 1, w, y + ROW - 1);
            }
            int total = view.size() * ROW;
            if (total > listH) { int bh = Math.max(16, listH * listH / total); int by = listY + (listH - bh) * scrollY / Math.max(1, total - listH); g.setColor(ACC); g.fillRect(w - 3, by, 3, bh); }
            g.setClip(0, 0, w, h);
        }
        void paintEmpty(Graphics g, String dflt) {
            g.setColor(SUB); g.setFont(fS());
            Vector ls = wrapLines(fS(), status.length() > 0 ? status : dflt, w - 30);
            for (int i = 0; i < ls.size(); i++) g.drawString((String) ls.elementAt(i), w / 2, listY + 24 + i * 16, Graphics.TOP | Graphics.HCENTER);
        }
        void paintInbox(Graphics g) {
            g.setClip(0, listY, w, listH); Font fb = fB(), fs = fS();
            if (view.size() == 0) paintEmpty(g, tr("Chưa có cuộc trò chuyện.", "No conversations yet."));
            for (int i = 0; i < view.size(); i++) {
                int y = listY + i * ROW - scrollY;
                if (y + ROW < listY || y > listY + listH) continue;
                Entry e = (Entry) view.elementAt(i);
                if (i == sel && zone == 2) { g.setColor(SEL); g.fillRect(0, y, w, ROW); g.setColor(ACC); g.fillRect(0, y, 3, ROW); }
                boolean find = e.id.startsWith("_");
                if (find) { g.setColor(e.id.equals("_grp") ? 0x6D28D9 : e.id.equals("_new") ? 0x1D4ED8 : ACC); g.fillArc(12, y + 9, 32, 32, 0, 360); if (e.id.equals("_grp")) iconPeople(g, 28, y + 22, ONACC); else if (e.id.equals("_new")) iconMail(g, 28, y + 25, ONACC); else magnifier(g, 21, y + 18, ONACC); }
                else if (isGrp(e.id)) { g.setColor(0x6D28D9); g.fillArc(12, y + 9, 32, 32, 0, 360); iconPeople(g, 28, y + 22, ONACC); }
                else avatar(g, 28, y + ROW / 2, 16, e.avImg, e.title);
                g.setFont(fb); g.setColor(TXT); g.drawString(clip(e.title, fb, w - 100), 56, y + 8, Graphics.TOP | Graphics.LEFT);
                g.setFont(fs); g.setColor(SUB); g.drawString(clip(e.desc, fs, w - 70), 56, y + 10 + fb.getHeight(), Graphics.TOP | Graphics.LEFT);
                if (e.kb > 0 && !find) { String n = e.kb > 99 ? "99+" : "" + e.kb; int bw = Math.max(18, fs.stringWidth(n) + 8); g.setColor(ACC); g.fillRoundRect(w - bw - 10, y + 8, bw, 16, 16, 16); g.setColor(ONACC); g.drawString(n, w - bw / 2 - 10, y + 9, Graphics.TOP | Graphics.HCENTER); }
                g.setColor(DIV); g.drawLine(56, y + ROW - 1, w, y + ROW - 1);
            }
            g.setClip(0, 0, w, h);
        }
        void paintGrid(Graphics g) {
            g.setClip(0, listY, w, listH);
            if (view.size() == 0) paintEmpty(g, tr("Chưa có ảnh nào.", "No photos yet."));
            int cols = gridCols(), cell = w / cols, rh = cell;
            for (int i = 0; i < view.size(); i++) {
                int r = i / cols, c = i % cols, x = c * cell, y = listY + r * rh - scrollY;
                if (y + rh < listY || y > listY + listH) continue;
                Entry e = (Entry) view.elementAt(i);
                g.setColor(CARD); g.fillRect(x + 2, y + 2, cell - 4, rh - 4);
                if (e.iconImg != null) g.drawImage(e.iconImg, x + cell / 2, y + rh / 2, Graphics.VCENTER | Graphics.HCENTER);
                else { g.setColor(DIV); g.fillRect(x + cell / 2 - 10, y + rh / 2 - 10, 20, 20); }
                if (i == sel && zone == 2) { g.setColor(ACC); g.drawRect(x + 1, y + 1, cell - 3, rh - 3); g.drawRect(x + 2, y + 2, cell - 5, rh - 5); g.drawRect(x + 3, y + 3, cell - 7, rh - 7); }
            }
            int total = rowsN() * rh;
            if (total > listH) { int bh = Math.max(16, listH * listH / total); int by = listY + (listH - bh) * scrollY / Math.max(1, total - listH); g.setColor(ACC); g.fillRect(w - 3, by, 3, bh); }
            if (view.size() > 0 && sel < view.size() && zone == 2) { Entry e = (Entry) view.elementAt(sel); g.setFont(fS()); g.setColor(0x000000); g.fillRect(0, listY + listH - fS().getHeight() - 4, w, fS().getHeight() + 4); g.setColor(0xFFFFFF); g.drawString(clip(e.title + (e.by.length() > 0 ? " · " + e.by : ""), fS(), w - 8), 4, listY + listH - fS().getHeight() - 2, Graphics.TOP | Graphics.LEFT); }
            g.setClip(0, 0, w, h);
        }
        void paintUpload(Graphics g) {
            g.setClip(0, listY, w, listH); Font f = fS();
            String s, b;
            if (token.length() == 0) { s = tr("Đăng nhập hoặc tạo tài khoản để đăng file lên cửa hàng. Ai cũng đăng được.", "Log in or create an account to publish files. Anyone can publish."); b = tr("Đăng nhập", "Log in"); }
            else { s = tr("Chọn file trong điện thoại để đăng lên cửa hàng.\nHỗ trợ: sis, sisx, jar, jad, zip, apk, jpg, png, gif, 3gp, mp4, mp3, mid, amr. Không giới hạn dung lượng.", "Pick a file on this phone to publish.\nSupported: sis, sisx, jar, jad, zip, apk, jpg, png, gif, 3gp, mp4, mp3, mid, amr. No size limit."); b = tr("Chọn file", "Pick file"); }
            btnH = 30;
            btnY = listY + listH - btnH - 8;
            boolean arrow = listH >= 170;
            if (arrow) upArrow(g, w / 2, listY + 20, ACC);
            int y = listY + (arrow ? 44 : 8), lh = f.getHeight() + 2, maxY = btnY - 6;
            Vector ls = wrapLines(f, s, w - 24); g.setFont(f); g.setColor(TXT);
            int fit = Math.max(1, (maxY - y) / lh);
            for (int i = 0; i < ls.size() && i < fit; i++) {
                String ln = (String) ls.elementAt(i);
                if (i == fit - 1 && ls.size() > fit) ln = clip(ln + "...", f, w - 24);
                g.drawString(ln, w / 2, y, Graphics.TOP | Graphics.HCENTER); y += lh;
            }
            g.setColor(ACC); g.fillRoundRect(20, btnY, w - 40, btnH, 14, 14);
            g.setColor(ONACC); g.setFont(fB()); g.drawString(b, w / 2, btnY + (btnH - fB().getHeight()) / 2, Graphics.TOP | Graphics.HCENTER);
            g.setClip(0, 0, w, h);
        }
        void paintChat(Graphics g) {
            g.setClip(0, listY, w, listH); Font f = fS(); int lh = f.getHeight(), maxW = w * 78 / 100 - 14;
            int gap = 8, total = 8; Vector[] ls = new Vector[chat.size()];
            for (int i = 0; i < chat.size(); i++) { ls[i] = wrapLines(f, ((String[]) chat.elementAt(i))[1], maxW); total += ls[i].size() * lh + 12 + gap; }
            if (aiBusy) total += lh + 12 + gap;
            if (chat.size() == 0 && !aiBusy) {
                g.setColor(SUB); g.setFont(f); Vector hint = wrapLines(f, token.length() > 0 ? tr("Chat với MSVAi: lưu lịch sử, gửi file, hỏi bất cứ điều gì.\nBấm Mở MSVAi hoặc phím 5.", "Chat with MSVAi: history, files, ask anything.\nPress Open MSVAi or key 5.") : tr("Hỏi AI bất cứ điều gì.\nBấm Hỏi hoặc phím 5 để nhập câu hỏi. Đăng nhập để lưu lịch sử.", "Ask the AI anything.\nPress Ask or key 5. Log in to keep history."), w - 30);
                for (int i = 0; i < hint.size(); i++) g.drawString((String) hint.elementAt(i), w / 2, listY + 24 + i * 16, Graphics.TOP | Graphics.HCENTER);
            }
            ctotal = total; int max = Math.max(0, total - listH);
            if (stick) cscroll = max; if (cscroll > max) cscroll = max; if (cscroll < 0) cscroll = 0;
            int y = listY + 6 - cscroll;
            for (int i = 0; i < chat.size(); i++) {
                String[] msg = (String[]) chat.elementAt(i); boolean u = msg[0].equals("u"); int bh = ls[i].size() * lh + 10, bw = 0;
                for (int k = 0; k < ls[i].size(); k++) bw = Math.max(bw, Emo.width(f, (String) ls[i].elementAt(k)));
                bw += 14; int bx = u ? w - bw - 8 : 8;
                g.setColor(u ? ACC : CARD); g.fillRoundRect(bx, y, bw, bh, 12, 12);
                if (!u) { g.setColor(DIV); g.drawRoundRect(bx, y, bw, bh, 12, 12); }
                g.setFont(f); g.setColor(u ? ONACC : TXT);
                for (int k = 0; k < ls[i].size(); k++) Emo.drawG(g, (String) ls[i].elementAt(k), bx + 7, y + 5 + k * lh);
                y += bh + gap;
            }
            if (aiBusy) { g.setColor(CARD); g.fillRoundRect(8, y, 44, lh + 10, 12, 12); g.setColor(SUB); g.drawString("...", 30, y + 5, Graphics.TOP | Graphics.HCENTER); }
            g.setClip(0, 0, w, h);
        }
        void paintDetail(Graphics g) {
            Font fm = fM(), fb = fB(), fs = fS();
            gradient(g, 0, 0, w, 34, H1, H2); g.setColor(0xFFFFFF); g.setFont(fm);
            g.fillTriangle(12, 17, 20, 10, 20, 24);
            g.drawString(clip(cur.title, fm, w - 40), 30, 17 - fm.getHeight() / 2, Graphics.TOP | Graphics.LEFT);
            int top = 34, bottom = h - 22; g.setClip(0, top, w, bottom - top);
            int y = top + 10 - dscroll; tile(g, 12, y, 56, cur);
            g.setFont(fb); g.setColor(TXT); g.drawString(clip(cur.title, fb, w - 90), 78, y + 2, Graphics.TOP | Graphics.LEFT);
            g.setFont(fs); g.setColor(SUB);
            g.drawString(cur.ext.toUpperCase() + "  " + fmtSize(cur.kb), 78, y + 4 + fb.getHeight(), Graphics.TOP | Graphics.LEFT);
            if (cur.res.length() > 0) g.drawString(clip(cur.res, fs, w - 90), 78, y + 6 + fb.getHeight() + fs.getHeight(), Graphics.TOP | Graphics.LEFT);
            y += 68; btnY = y; btnH = 30;
            g.setColor(busy ? DIV : ACC); g.fillRoundRect(12, y, w - 24, btnH, 14, 14);
            g.setColor(busy ? SUB : ONACC); g.setFont(fb);
            String bl = tab == T_SIS || tab == T_JAR ? tr("Tải về máy", "Save to phone") : tab == T_IMG ? tr("Xem ảnh", "View photo") : tab == T_VID ? tr("Xem video", "Watch video") : tr("Nghe nhạc", "Play music");
            g.drawString(bl, w / 2, y + (btnH - fb.getHeight()) / 2, Graphics.TOP | Graphics.HCENTER);
            y += btnH + 8;
            if (busy) { bar(g, 12, y, w - 24, 6, DIV, ACC); y += 12; }
            g.setFont(fs);
            if (dmsg.length() > 0) { g.setColor(ACC2); Vector ls = wrapLines(fs, dmsg, w - 24); for (int i = 0; i < ls.size(); i++) { g.drawString((String) ls.elementAt(i), 12, y, Graphics.TOP | Graphics.LEFT); y += fs.getHeight() + 1; } y += 6; }
            if (cur.by.length() > 0) {
                avatar(g, 25, y + 13, 13, cur.avImg, cur.by);
                g.setFont(fs); g.setColor(SUB); g.drawString(clip(tr("Đăng bởi ", "By ") + cur.by, fs, w - 56), 44, y + 13 - fs.getHeight() / 2, Graphics.TOP | Graphics.LEFT);
                y += 32;
            }
            actH = 0; delW = 0; banW = 0;
            boolean cd = canDel(), cb = canBan();
            if (cd || cb) {
                actY = y; actH = 26; int bwid = cd && cb ? (w - 30) / 2 : w - 24, bx = 12;
                g.setFont(fb);
                if (cd) { delX = bx; delW = bwid; g.setColor(0xD64545); g.fillRoundRect(bx, y, bwid, actH, 12, 12); g.setColor(0xFFFFFF); g.drawString(tr("Xóa mục này", "Delete"), bx + bwid / 2, y + (actH - fb.getHeight()) / 2, Graphics.TOP | Graphics.HCENTER); bx += bwid + 6; }
                if (cb) { banX = bx; banW = bwid; g.setColor(0x5B3A29); g.fillRoundRect(bx, y, bwid, actH, 12, 12); g.setColor(0xFFFFFF); g.drawString(tr("Cấm người đăng", "Ban poster"), bx + bwid / 2, y + (actH - fb.getHeight()) / 2, Graphics.TOP | Graphics.HCENTER); }
                y += actH + 8;
            }
            g.setColor(TXT); g.setFont(fs);
            Vector ds = wrapLines(fs, cur.desc.length() > 0 ? cur.desc : tr("Chưa có mô tả.", "No description."), w - 24);
            for (int i = 0; i < ds.size(); i++) { g.drawString((String) ds.elementAt(i), 12, y, Graphics.TOP | Graphics.LEFT); y += fs.getHeight() + 1; }
            dtotal = y + dscroll - top; g.setClip(0, 0, w, h);
            softkeys(g, w, h, busy ? null : (tab == T_SIS || tab == T_JAR ? tr("Tải", "Get") : tab == T_IMG || tab == T_VID ? tr("Xem", "View") : tr("Nghe", "Play")), tr("Quay lại", "Back"));
        }
        String[] menuItems() {
            String[] b = menuItems0(); if (!admin) return b;
            String[] o = new String[b.length + 1]; for (int i = 0; i < b.length - 1; i++) o[i] = b[i];
            o[b.length - 1] = tr("Báo cáo vi phạm (quản trị)", "Reports (admin)"); o[b.length] = b[b.length - 1]; return o;
        }
        String[] menuItems0() {
            return new String[] {
                token.length() > 0 ? tr("Tài khoản: ", "Account: ") + clip(uname, fS(), 90) : tr("Đăng nhập / Đăng ký", "Log in / Register"),
                tr("Hồ sơ của tôi", "My profile"),
                tr("Tìm người, kết bạn", "Find people"),
                tr("Giới thiệu / Cách sài", "Intro / How to use"),
                tr("Ngôn ngữ: ", "Language: ") + LANG_NAMES[lang],
                tr("Giao diện (ngày/đêm, màu)", "Theme (day/night, color)"),
                "Download", "Upload", "Info", tr("Thoát", "Exit") };
        }
        void paintMenu(Graphics g) {
            String[] it = menuItems(); Font f = fS();
            menuItemH = Math.max(15, Math.min(28, (h - hdrH - 22 - 10) / it.length)); menuW = Math.min(w - 12, 230);
            menuTop = hdrH - 2; int ph = it.length * menuItemH + 8;
            g.setColor(0x000000); g.fillRoundRect(8, menuTop + 2, menuW, ph, 12, 12);
            g.setColor(CARD); g.fillRoundRect(6, menuTop, menuW, ph, 12, 12);
            g.setColor(DIV); g.drawRoundRect(6, menuTop, menuW, ph, 12, 12);
            for (int i = 0; i < it.length; i++) {
                int y = menuTop + 4 + i * menuItemH;
                if (i == msel) { g.setColor(SEL); g.fillRoundRect(10, y, menuW - 8, menuItemH, 8, 8); g.setColor(ACC); g.fillRect(10, y + 3, 3, menuItemH - 6); }
                g.setColor(i == it.length - 1 ? 0xD64545 : TXT); g.setFont(i == msel ? fB() : f);
                g.drawString(clip(it[i], f, menuW - 36), 22, y + (menuItemH - f.getHeight()) / 2, Graphics.TOP | Graphics.LEFT);
            }
            softkeys(g, w, h, tr("Chọn", "Select"), tr("Đóng", "Close"));
        }
        void paintConfirm(Graphics g) {
            g.setColor(0x000000); g.fillRect(0, hdrH, w, h - hdrH - 22);
            int bw = Math.min(w - 24, 260), bx = (w - bw) / 2, by = h / 2 - 40;
            g.setColor(CARD); g.fillRoundRect(bx, by, bw, 74, 14, 14); g.setColor(DIV); g.drawRoundRect(bx, by, bw, 74, 14, 14);
            g.setColor(TXT); g.setFont(fM()); g.drawString(confirmMsg, w / 2, by + 22, Graphics.TOP | Graphics.HCENTER);
            softkeys(g, w, h, tr("Có", "Yes"), tr("Không", "No"));
        }

        // ---------- hanh dong ----------
        void openCur() {
            if (view.size() == 0) return; Entry e = (Entry) view.elementAt(sel);
            if (tab == T_MSG) {
                if (e.id.equals("_find")) { m.findPeople(new RowPick() { public void on(String[] r) { m.openChat(r[0], r[1], r.length > 3 ? r[3] : "", new Runnable() { public void run() { reloadAll(); m.showMain(); }}); }}, new Runnable() { public void run() { m.showMain(); }}); return; }
                if (e.id.equals("_new")) { m.newMessage(new Runnable() { public void run() { reloadAll(); m.showMain(); }}); return; }
                if (e.id.equals("_grp")) { m.newGroup(new Runnable() { public void run() { reloadAll(); m.showMain(); }}); return; }
                if (token.length() == 0 && !e.id.equals("msvai")) { m.showAuth(false); return; }
                m.openChat(e.uid, e.title, e.avUrl, new Runnable() { public void run() { data[T_MSG] = null; m.showMain(); if (tab == T_MSG) loadTab(T_MSG); }}); return;
            }
            if (e.cat.length() == 0) e.cat = CATS[tab];
            m.display.setCurrent(new DetailCanvas(m, e, new Runnable() { public void run() { m.showMain(); }}));
        }
        void openAi() {
            if (token.length() == 0) { askAi(); return; }
            m.openChat("msvai", "MSVAi", "", new Runnable() { public void run() { m.showMain(); }});
        }
        void act() {
            if (cur != null) {
                if (busy) return;
                if (tab == T_SIS || tab == T_JAR) m.chooseDrive(cur);
                else if (tab == T_IMG) m.display.setCurrent(new ViewCanvas(m, cur));
                else m.display.setCurrent(new PlayCanvas(m, cur, tab == T_VID));
            } else if (tab == T_AI) openAi();
            else if (tab == T_UP) m.openUpload(null);
            else if (view.size() == 0) { data[tab] = null; loadTab(tab); }
            else openCur();
        }
        void saveFileTo(final Entry e, String rootIn) {
            final String root = rootIn.endsWith("/") ? rootIn : rootIn + "/";
            busy = true; dmsg = tr("Đang tải...", "Downloading..."); prog = this; repaint();
            new Thread(new Runnable() { public void run() {
                try {
                    byte[] d = getUrl(e.file);
                    String name = sanitize(e.title) + "." + e.ext;
                    String[] cand = root.toLowerCase().startsWith("c:") ? new String[] {"file:///" + root + "Data/Others/", "file:///" + root + "Data/", "file:///" + root} : new String[] {"file:///" + root + "Others/", "file:///" + root};
                    String saved = null;
                    for (int i = 0; i < cand.length && saved == null; i++) {
                        FileConnection f = null; OutputStream os = null;
                        try {
                            FileConnection dir = (FileConnection) Connector.open(cand[i]);
                            if (!dir.exists()) dir.mkdir();
                            dir.close();
                            f = (FileConnection) Connector.open(cand[i] + name);
                            if (!f.exists()) f.create();
                            os = f.openOutputStream(); os.write(d); os.close(); os = null;
                            saved = cand[i] + name;
                        } catch (Exception x) {
                        } finally {
                            if (os != null) try { os.close(); } catch (Exception x) {}
                            if (f != null) try { f.close(); } catch (Exception x) {}
                        }
                    }
                    if (saved != null) { String p = saved.substring(8); dmsg = tr("Đã lưu: ", "Saved: ") + p + tr("\nMở File manager, vào thư mục chứa file để cài.", "\nOpen File manager and select the file to install."); m.addHist(e.title + " (" + e.ext + ")|" + p); }
                    else dmsg = tr("Không lưu được vào máy.", "Could not save to the phone.");
                } catch (Throwable x) { dmsg = errText(x); }
                busy = false; prog = null; repaint();
            }}).start();
        }
        void deleteCur() {
            final Entry e = cur; final String cat = CATS[tab];
            busy = true; dmsg = tr("Đang xóa...", "Deleting..."); repaint();
            new Thread(new Runnable() { public void run() {
                try {
                    String r = post("/api/delete?cat=" + cat + "&id=" + enc(e.id), new byte[0], "application/octet-stream", true);
                    if (r.startsWith("ok")) { data[tab] = null; cur = null; loadTab(tab); }
                    else dmsg = tr("Không xóa được: ", "Delete failed: ") + (r.indexOf("noperm") >= 0 ? tr("không đủ quyền", "no permission") : r);
                } catch (Throwable x) { dmsg = errText(x); }
                busy = false; repaint();
            }}).start();
        }
        void banCur() {
            final Entry e = cur;
            busy = true; dmsg = tr("Đang xử lý...", "Working..."); repaint();
            new Thread(new Runnable() { public void run() {
                try {
                    String r = post("/api/ban?uid=" + enc(e.uid), new byte[0], "application/octet-stream", true);
                    dmsg = r.startsWith("ok") ? tr("Đã cấm người đăng này.", "Poster banned.") : tr("Không cấm được: ", "Ban failed: ") + r;
                } catch (Throwable x) { dmsg = errText(x); }
                busy = false; repaint();
            }}).start();
        }
        void askAi() { m.showBox(tr("Hỏi AI", "Ask AI"), "", 2, 300); }
        void sendAi(final String text) {
            if (text.length() == 0 || aiBusy) return;
            chat.addElement(new String[] {"u", text}); aiBusy = true; stick = true; repaint();
            new Thread(new Runnable() { public void run() {
                String reply;
                try {
                    StringBuffer sb = new StringBuffer();
                    for (int i = Math.max(0, chat.size() - 7); i < chat.size(); i++) { String[] mm = (String[]) chat.elementAt(i); sb.append(mm[0]).append(':').append(oneLine(mm[1])).append('\n'); }
                    String r = post("/api/ai", utf8(sb.toString()), "text/plain; charset=UTF-8", false).trim();
                    if (r.startsWith("ok|")) reply = r.substring(3);
                    else if (r.equals("err|rate")) reply = tr("Bạn hỏi nhanh quá, đợi một lát rồi hỏi tiếp nhé.", "Too many questions, please wait a bit.");
                    else reply = tr("AI đang bận, thử lại sau.", "AI is busy, try again later.");
                } catch (Throwable x) { reply = tr("Không kết nối được AI: ", "Cannot reach the AI: ") + lastErr; }
                chat.addElement(new String[] {"a", reply}); aiBusy = false; stick = true; repaint();
            }}).start();
        }
        void openMenu() { menuOpen = true; msel = 0; repaint(); }
        void menuAction(int i) {
            if (i == 0) { if (token.length() > 0) m.showAccount(); else m.showAuth(false); }
            else if (i == 1) { if (token.length() > 0) m.openProfile(uid, new Runnable() { public void run() { m.showMain(); }}); else m.showAuth(false); }
            else if (i == 2) m.findPeople(new RowPick() { public void on(String[] r) { m.openProfile(r[0], new Runnable() { public void run() { m.showMain(); }}); }}, new Runnable() { public void run() { m.showMain(); }});
            else if (i == 3) m.showIntro(false);
            else if (i == 4) m.chooseLang();
            else if (i == 5) m.chooseTheme();
            else if (i == 6) m.showDownloads();
            else if (i == 7) selectTab(T_UP);
            else if (i == 8) m.showInfo();
            else if (i == 9 && admin) m.showReports();
            else { confirmKind = 0; confirmMsg = tr("Có muốn thoát?", "Quit the app?"); confirm = true; }
            repaint();
        }
        void openSearch() { m.showBox(tr("Tìm kiếm", "Search"), query, 1, 60); }
        void back() { cur = null; dmsg = ""; busy = false; prog = null; repaint(); }
        void softLeft() {
            if (confirm) yes(); else if (menuOpen) { menuOpen = false; menuAction(msel); } else act();
        }
        void softRight() {
            if (confirm) { confirm = false; repaint(); }
            else if (menuOpen) { menuOpen = false; repaint(); }
            else if (cur != null) back();
            else { confirmKind = 0; confirmMsg = tr("Có muốn thoát?", "Quit the app?"); confirm = true; repaint(); }
        }
        void yes() { confirm = false; if (confirmKind == 1) deleteCur(); else if (confirmKind == 2) banCur(); else m.notifyDestroyed(); repaint(); }

        // ---------- phim ----------
        protected void keyPressed(int k) { key(k, false); }
        protected void keyRepeated(int k) { key(k, true); }
        void key(int k, boolean rep) {
            if (aRun) { if (System.currentTimeMillis() - aStart > 700) endSlide(); else return; }
            int ga = 0; try { ga = getGameAction(k); } catch (Exception e) {}
            boolean up = ga == UP || k == KEY_NUM2 || k == -1, down = ga == DOWN || k == KEY_NUM8 || k == -2;
            boolean left = ga == LEFT || k == KEY_NUM4 || k == -3, right = ga == RIGHT || k == KEY_NUM6 || k == -4;
            boolean fire = ga == FIRE || k == KEY_NUM5 || k == -5, sl = k == -6 || k == -21, sr = k == -7 || k == -22 || k == -8;
            if (rep && !(up || down || left || right)) return;
            if (!rep && !menuOpen && !confirm && cur == null && unlockKey(k)) return;
            if (confirm) { if (sl || fire) yes(); else if (sr) { confirm = false; repaint(); } return; }
            if (menuOpen) {
                int n = menuItems().length;
                if (up) msel = (msel + n - 1) % n; else if (down) msel = (msel + 1) % n;
                else if (fire || sl) { menuOpen = false; menuAction(msel); }
                else if (sr || left || k == KEY_POUND) menuOpen = false;
                repaint(); return;
            }
            if (cur != null) {
                if (sr) back(); else if (sl || fire) act();
                else if (down) dscroll += 24; else if (up && dscroll > 0) dscroll = Math.max(0, dscroll - 24);
                else if (k == KEY_NUM0 && canDel() && !busy) { confirmKind = 1; confirmMsg = tr("Xóa mục này?", "Delete this item?"); confirm = true; }
                else if (k == KEY_NUM7 && canBan() && !busy) { confirmKind = 2; confirmMsg = tr("Cấm người này?", "Ban this user?"); confirm = true; }
                repaint(); return;
            }
            if (sl) { softLeft(); return; }
            if (sr) { softRight(); return; }
            if (k == KEY_POUND) { openMenu(); return; }
            if (k == KEY_NUM7) { openSearch(); return; }
            if (k == KEY_NUM1) { goTab(tab - 1); return; }
            if (k == KEY_NUM3) { goTab(tab + 1); return; }
            if (k == KEY_NUM9) { night = !night; theme(); m.saveCfg(); repaint(); return; }
            if (k == KEY_STAR) { if (tab <= T_JAR) m.askFilter(tab); return; }
            if (k == KEY_NUM0) { if (tab == T_AI) { chat.removeAllElements(); repaint(); } else { data[tab] = null; if (isList()) loadTab(tab); } return; }
            if (zone == 0) {
                if (left) hsel = 0; else if (right) hsel = 1; else if (down) zone = 1;
                else if (fire) { if (hsel == 0) openMenu(); else openSearch(); }
            } else if (zone == 1) {
                if (left) goTab(tab - 1); else if (right) goTab(tab + 1); else if (up) zone = 0; else if (down) zone = 2;
                else if (fire) { if (tab <= T_JAR) m.askFilter(tab); else zone = 2; }
            } else {
                if (tab == T_IMG && view.size() > 0) {
                    int cols = gridCols();
                    if (left) { if (sel % cols > 0) { sel--; ensureVisible(); } else goTab(tab - 1); }
                    else if (right) { if (sel % cols < cols - 1 && sel + 1 < view.size()) { sel++; ensureVisible(); } else goTab(tab + 1); }
                    else if (down) { if (sel + cols < view.size()) sel += cols; else if (sel / cols < (view.size() - 1) / cols) sel = view.size() - 1; ensureVisible(); }
                    else if (up) { if (sel >= cols) { sel -= cols; ensureVisible(); } else zone = 1; }
                    else if (fire) act();
                } else if (left) goTab(tab - 1); else if (right) goTab(tab + 1);
                else if (isList()) {
                    if (down && sel < view.size() - 1) { sel++; ensureVisible(); }
                    else if (up) { if (sel > 0) { sel--; ensureVisible(); } else zone = 1; }
                    else if (fire) act();
                } else if (tab == T_AI) {
                    if (down) { cscroll += 24; stick = false; } else if (up) { if (cscroll > 0) { cscroll = Math.max(0, cscroll - 24); stick = false; } else zone = 1; }
                    else if (fire) act();
                } else { if (up) zone = 1; else if (fire) act(); }
            }
            repaint();
        }

        // ---------- cam ung ----------
        protected void pointerPressed(int x, int y) { px = x; py = y; dragged = false; hdrag = false; pTime = System.currentTimeMillis(); layout(); base = cur != null ? dscroll : (tab == T_AI ? cscroll : scrollY); }
        protected void pointerDragged(int x, int y) {
            if (menuOpen || confirm) return;
            if (aRun && !hdrag) return;
            int dx = x - px;
            if (!hdrag && !dragged && cur == null && py >= tabY + tabH && py < h - 22 && Math.abs(dx) > 14 && Math.abs(dx) > Math.abs(y - py)) { hdrag = true; dragged = true; prepSwipe(dx < 0 ? 1 : -1); }
            if (hdrag) {
                int dir = dx < 0 ? 1 : -1; if (dir != aDir) prepSwipe(dir);
                int adx = Math.abs(dx); aOff = aNew != null ? Math.min(adx, w) : Math.min(adx / 3, w / 4); repaint(); return;
            }
            if (Math.abs(y - py) > 6) dragged = true;
            if (!dragged) return;
            int v = base + (py - y); if (v < 0) v = 0;
            if (cur != null) dscroll = v; else if (tab == T_AI) { cscroll = v; stick = false; } else if (isList()) { scrollY = v; clampScroll(); }
            repaint();
        }
        protected void pointerReleased(int x, int y) {
            if (hdrag) {
                hdrag = false; int adx = Math.abs(x - px); boolean fast = System.currentTimeMillis() - pTime < 260 && adx > w / 8;
                if (aNew != null && (aOff > w / 4 || fast)) { int nt = tab + aDir; aFrom = tab; aTo = nt; selectTab(nt); zone = 1; slideTo(w); }
                else slideTo(0);
                return;
            }
            if (!dragged) tap(x, y);
        }
        void tap(int x, int y) {
            layout();
            if (y >= h - 22) { if (x < w / 2) softLeft(); else softRight(); return; }
            if (confirm) return;
            if (menuOpen) {
                int i = (y - menuTop - 4) / Math.max(1, menuItemH);
                if (x >= 6 && x <= 6 + menuW && y >= menuTop && i >= 0 && i < menuItems().length) { menuOpen = false; menuAction(i); } else { menuOpen = false; repaint(); }
                return;
            }
            if (cur != null) {
                if (y < 34) back(); else if (y >= btnY && y <= btnY + btnH) act();
                else if (actH > 0 && y >= actY && y <= actY + actH) {
                    if (delW > 0 && x >= delX && x < delX + delW) { confirmKind = 1; confirmMsg = tr("Xóa mục này?", "Delete this item?"); confirm = true; repaint(); }
                    else if (banW > 0 && x >= banX && x < banX + banW) { confirmKind = 2; confirmMsg = tr("Cấm người này?", "Ban this user?"); confirm = true; repaint(); }
                }
                return;
            }
            if (y < hdrH) {
                if (x < gearR) openMenu(); else if (x >= searchX && y >= searchY && y <= searchY + searchH) openSearch();
                return;
            }
            if (y < tabY + tabH) {
                if (x >= upX) { zone = 1; goTab(T_UP); return; }
                for (int i = 0; i < 7; i++) if (x >= tabX[i] - tabOff && x < tabX[i] - tabOff + tabW[i]) { zone = 1; boolean same = i == tab; if (same) selectTab(i); else goTab(i); if (i <= T_JAR && (same || !asked[i])) { asked[i] = true; m.askFilter(i); } return; }
                return;
            }
            if (tab == T_AI) { if (y > listY) openAi(); }
            else if (tab == T_UP) { if (y >= btnY && y <= btnY + btnH) act(); }
            else {
                int i;
                if (tab == T_IMG) { int cols = gridCols(), cell = w / cols; i = ((y - listY + scrollY) / cell) * cols + Math.min(cols - 1, x / cell); } else i = (y - listY + scrollY) / ROW;
                if (y >= listY && i >= 0 && i < view.size()) { sel = i; zone = 2; openCur(); }
                else if (view.size() == 0) act();
            }
        }
    }
    // ================= danh sach dong chung (nguoi dung, ket qua, theo doi...) =================
    interface RowPick { void on(String[] row); }
    class RowsCanvas extends Canvas {
        StoreMIDlet m; String title; Vector rows = new Vector(); Vector imgs = new Vector(); int sel, scroll, py, base; boolean drag, circle, busy = true;
        RowPick cb; Runnable back, extra; String extraLabel, empty = ""; String leftLabel;
        static final int RH = 44;
        RowsCanvas(StoreMIDlet m, String title, boolean circle, RowPick cb, Runnable back) {
            this.m = m; this.title = title; this.circle = circle; this.cb = cb; this.back = back; setFullScreenMode(true); leftLabel = tr("Chọn", "Select");
        }
        void setRows(Vector v) {
            rows = v; imgs = new Vector(); sel = 0; scroll = 0; busy = false;
            for (int i = 0; i < v.size(); i++) imgs.addElement(null);
            final Vector rr = v, ii = imgs;
            new Thread(new Runnable() { public void run() {
                for (int i = 0; i < rr.size() && i < 24 && ii == imgs; i++) {
                    String[] r = (String[]) rr.elementAt(i);
                    if (r.length > 3 && r[3].length() > 0) {
                        try { byte[] d = getUrl(r[3]); Image im = circle ? avFrom(d, 32) : fit(Image.createImage(d, 0, d.length), 34, 34); ii.setElementAt(im, i); repaint(); } catch (Throwable t) {}
                    }
                }
            }}).start();
            repaint();
        }
        void fix() {
            int view = getHeight() - 22 - 36, total = rows.size() * RH + 6, max = Math.max(0, total - view);
            if (sel * RH < scroll) scroll = sel * RH; if ((sel + 1) * RH + 6 > scroll + view) scroll = (sel + 1) * RH + 6 - view;
            if (scroll > max) scroll = max; if (scroll < 0) scroll = 0;
        }
        protected void paint(Graphics g) {
            int w = getWidth(), h = getHeight(); fix();
            g.setColor(BG); g.fillRect(0, 0, w, h);
            gradient(g, 0, 0, w, 36, H1, H2); g.setColor(0xFFFFFF); g.setFont(fM()); g.drawString(clip(title, fM(), w - 20), 10, 10, Graphics.TOP | Graphics.LEFT);
            int top = 36, view = h - 22 - top; g.setClip(0, top, w, view);
            Font fb = fB(), fs = fS();
            if (rows.size() == 0) {
                g.setColor(SUB); g.setFont(fs);
                Vector ls = wrapLines(fs, busy ? tr("Đang tải...", "Loading...") : (empty.length() > 0 ? empty : tr("Chưa có gì ở đây.", "Nothing here yet.")), w - 30);
                for (int i = 0; i < ls.size(); i++) g.drawString((String) ls.elementAt(i), w / 2, top + 24 + i * 16, Graphics.TOP | Graphics.HCENTER);
            }
            for (int i = 0; i < rows.size(); i++) {
                int y = top + 3 + i * RH - scroll;
                if (y + RH < top || y > top + view) continue;
                String[] r = (String[]) rows.elementAt(i);
                if (i == sel) { g.setColor(SEL); g.fillRect(0, y, w, RH); g.setColor(ACC); g.fillRect(0, y, 3, RH); }
                Image im = i < imgs.size() ? (Image) imgs.elementAt(i) : null;
                if (im != null && !circle) g.drawImage(im, 10 + 17, y + RH / 2, Graphics.VCENTER | Graphics.HCENTER);
                else avatar(g, 27, y + RH / 2, 16, im, r[1]);
                g.setFont(fb); g.setColor(TXT); int rw = r.length > 4 && r[4].length() > 0 ? fs.stringWidth(r[4]) + 8 : 0;
                g.drawString(clip(r[1], fb, w - 66 - rw), 54, y + 6, Graphics.TOP | Graphics.LEFT);
                if (r.length > 2 && r[2].length() > 0) { g.setFont(fs); g.setColor(SUB); g.drawString(clip(r[2], fs, w - 66), 54, y + 8 + fb.getHeight(), Graphics.TOP | Graphics.LEFT); }
                if (rw > 0) { g.setFont(fs); g.setColor(ACC); g.drawString(r[4], w - 10, y + 6, Graphics.TOP | Graphics.RIGHT); }
                g.setColor(DIV); g.drawLine(54, y + RH - 1, w, y + RH - 1);
            }
            g.setClip(0, 0, w, h);
            softkeys(g, w, h, extraLabel != null ? extraLabel : leftLabel, tr("Quay lại", "Back"));
        }
        void pick() { if (sel >= 0 && sel < rows.size() && cb != null) cb.on((String[]) rows.elementAt(sel)); }
        protected void keyPressed(int k) { key(k); }
        protected void keyRepeated(int k) { key(k); }
        void key(int k) {
            int ga = 0; try { ga = getGameAction(k); } catch (Exception e) {}
            if (k == -7 || k == -22 || k == -8) { back.run(); return; }
            if (ga == DOWN || k == KEY_NUM8 || k == -2) { if (sel < rows.size() - 1) sel++; }
            else if (ga == UP || k == KEY_NUM2 || k == -1) { if (sel > 0) sel--; }
            else if (extra != null && (k == -6 || k == -21)) { extra.run(); return; }
            else if (k == -6 || k == -21 || ga == FIRE || k == KEY_NUM5 || k == -5) { pick(); return; }
            repaint();
        }
        protected void pointerPressed(int x, int y) { py = y; base = scroll; drag = false; }
        protected void pointerDragged(int x, int y) { if (Math.abs(y - py) > 6) drag = true; if (drag) { scroll = base + (py - y); int view = getHeight() - 22 - 36; scroll = Math.max(0, Math.min(scroll, Math.max(0, rows.size() * RH + 6 - view))); repaint(); } }
        protected void pointerReleased(int x, int y) {
            if (drag) return;
            if (y > getHeight() - 22) { if (x < getWidth() / 2) { if (extra != null) extra.run(); else pick(); } else back.run(); return; }
            int i = (y - 36 - 3 + scroll) / RH;
            if (y >= 36 && i >= 0 && i < rows.size()) { sel = i; repaint(); pick(); }
        }
    }

    // ================= chon nhieu muc (nen tang may...) =================
    class MultiCanvas extends Canvas {
        StoreMIDlet m; String title; String[] labels; boolean[] on; Runnable done, back; int sel, scroll, py, base; boolean drag, exclusive;
        static final int RH = 30;
        MultiCanvas(StoreMIDlet m, String title, String[] labels, boolean[] on, boolean exclusive, Runnable done, Runnable back) {
            this.m = m; this.title = title; this.labels = labels; this.on = on; this.exclusive = exclusive; this.done = done; this.back = back; setFullScreenMode(true);
        }
        void toggle(int i) {
            on[i] = !on[i];
            if (exclusive) { if (i == 0 && on[0]) { for (int k = 1; k < on.length; k++) on[k] = false; } else if (i > 0 && on[i]) on[0] = false; }
            repaint();
        }
        void fix() {
            int view = getHeight() - 22 - 36, total = labels.length * RH + 8, max = Math.max(0, total - view);
            if (sel * RH < scroll) scroll = sel * RH; if ((sel + 1) * RH + 8 > scroll + view) scroll = (sel + 1) * RH + 8 - view;
            if (scroll > max) scroll = max; if (scroll < 0) scroll = 0;
        }
        protected void paint(Graphics g) {
            int w = getWidth(), h = getHeight(); fix();
            g.setColor(BG); g.fillRect(0, 0, w, h);
            gradient(g, 0, 0, w, 36, H1, H2); g.setColor(0xFFFFFF); g.setFont(fM()); g.drawString(clip(title, fM(), w - 20), 10, 10, Graphics.TOP | Graphics.LEFT);
            int top = 36, view = h - 22 - top; g.setClip(0, top, w, view); Font f = fS();
            for (int i = 0; i < labels.length; i++) {
                int y = top + 4 + i * RH - scroll;
                if (y + RH < top || y > top + view) continue;
                boolean s = i == sel;
                g.setColor(s ? SEL : CARD); g.fillRoundRect(8, y, w - 16, RH - 4, 10, 10); g.setColor(s ? ACC : DIV); g.drawRoundRect(8, y, w - 16, RH - 4, 10, 10);
                g.setColor(on[i] ? ACC : SUB); g.drawRect(16, y + (RH - 4) / 2 - 6, 12, 12);
                if (on[i]) { g.fillRect(19, y + (RH - 4) / 2 - 3, 7, 7); }
                g.setFont(s ? fB() : f); g.setColor(TXT); g.drawString(clip(labels[i], f, w - 64), 38, y + (RH - 4 - f.getHeight()) / 2, Graphics.TOP | Graphics.LEFT);
            }
            g.setClip(0, 0, w, h);
            softkeys(g, w, h, tr("Xong", "Done"), tr("Quay lại", "Back"));
        }
        protected void keyPressed(int k) { key(k); }
        protected void keyRepeated(int k) { key(k); }
        void key(int k) {
            int ga = 0; try { ga = getGameAction(k); } catch (Exception e) {}
            if (k == -7 || k == -22 || k == -8) { back.run(); return; }
            if (k == -6 || k == -21) { done.run(); return; }
            if (ga == DOWN || k == KEY_NUM8 || k == -2) sel = (sel + 1) % labels.length;
            else if (ga == UP || k == KEY_NUM2 || k == -1) sel = (sel + labels.length - 1) % labels.length;
            else if (ga == FIRE || k == KEY_NUM5 || k == -5) toggle(sel);
            repaint();
        }
        protected void pointerPressed(int x, int y) { py = y; base = scroll; drag = false; }
        protected void pointerDragged(int x, int y) { if (Math.abs(y - py) > 6) drag = true; if (drag) { scroll = Math.max(0, base + (py - y)); repaint(); } }
        protected void pointerReleased(int x, int y) {
            if (drag) return;
            if (y > getHeight() - 22) { if (x < getWidth() / 2) done.run(); else back.run(); return; }
            int i = (y - 36 - 4 + scroll) / RH;
            if (y >= 36 && i >= 0 && i < labels.length) { sel = i; toggle(i); }
        }
    }

    // ================= chon file trong may (co tim kiem) =================
    class FileCanvas extends Canvas {
        StoreMIDlet m; String title; String[] exts; FilePick cb; Runnable back;
        String path = "", filter = "", note = ""; Vector all = new Vector(), view = new Vector(); java.util.Hashtable sizes = new java.util.Hashtable();
        int sel, scroll, py, base; boolean drag;
        static final int RH = 34;
        FileCanvas(StoreMIDlet m, String title, String[] exts, FilePick cb, Runnable back) {
            this.m = m; this.title = title; this.exts = exts; this.cb = cb; this.back = back; setFullScreenMode(true); open("");
        }
        boolean okExt(String n) {
            if (exts == null) return true;
            String e = extOf(n);
            for (int i = 0; i < exts.length; i++) if (exts[i].equals(e)) return true;
            return false;
        }
        void open(String p) {
            path = p; all = new Vector(); sizes = new java.util.Hashtable(); filter = ""; note = ""; sel = 0; scroll = 0;
            Vector dirs = new Vector(), files = new Vector();
            try {
                if (p.length() == 0) {
                    Enumeration e = FileSystemRegistry.listRoots();
                    while (e.hasMoreElements()) dirs.addElement((String) e.nextElement());
                } else {
                    FileConnection fc = (FileConnection) Connector.open("file:///" + p, Connector.READ);
                    Enumeration e = fc.list();
                    while (e.hasMoreElements()) { String n = (String) e.nextElement(); if (n.endsWith("/")) dirs.addElement(n); else files.addElement(n); }
                    fc.close();
                }
            } catch (Exception ex) { note = tr("Không đọc được thư mục", "Cannot read this folder"); }
            sortV(dirs); sortV(files);
            if (p.length() > 0) all.addElement("..");
            for (int i = 0; i < dirs.size(); i++) if (!((String) dirs.elementAt(i)).startsWith(".")) all.addElement(dirs.elementAt(i));
            for (int i = 0; i < dirs.size(); i++) if (((String) dirs.elementAt(i)).startsWith(".")) all.addElement(dirs.elementAt(i));
            for (int i = 0; i < files.size(); i++) if (okExt((String) files.elementAt(i))) all.addElement(files.elementAt(i));
            for (int i = 0; i < files.size(); i++) if (!okExt((String) files.elementAt(i))) all.addElement(files.elementAt(i));
            applyFilter();
            final String here = p; final Vector fl = files;
            new Thread(new Runnable() { public void run() {
                for (int i = 0; i < fl.size() && i < 120 && here.equals(path); i++) {
                    String n = (String) fl.elementAt(i);
                    try { FileConnection f = (FileConnection) Connector.open("file:///" + here + n, Connector.READ); long s = f.fileSize(); f.close(); sizes.put(n, s >= 1048576 ? (s * 10 / 1048576 / 10) + "." + (s * 10 / 1048576 % 10) + " MB" : Math.max(1, s / 1024) + " KB"); } catch (Throwable t) {}
                    if (i % 4 == 3) repaint();
                }
                repaint();
            }}).start();
        }
        void sortV(Vector v) {
            int n = v.size(); if (n > 500) return;
            for (int i = 1; i < n; i++) {
                String x = (String) v.elementAt(i); int j = i - 1;
                while (j >= 0 && ((String) v.elementAt(j)).toLowerCase().compareTo(x.toLowerCase()) > 0) { v.setElementAt(v.elementAt(j), j + 1); j--; }
                v.setElementAt(x, j + 1);
            }
        }
        void applyFilter() {
            view = new Vector(); String q = filter.toLowerCase();
            for (int i = 0; i < all.size(); i++) { String n = (String) all.elementAt(i); if (q.length() == 0 || n.equals("..") || n.toLowerCase().indexOf(q) >= 0) view.addElement(n); }
            sel = 0; scroll = 0; repaint();
        }
        void up() {
            if (path.length() == 0) { back.run(); return; }
            String p = path.endsWith("/") ? path.substring(0, path.length() - 1) : path; int sl = p.lastIndexOf('/');
            open(sl < 0 ? "" : p.substring(0, sl + 1)); repaint();
        }
        void choose() {
            if (sel < 0 || sel >= view.size()) return;
            String n = (String) view.elementAt(sel);
            if (n.equals("..")) { up(); return; }
            if (n.endsWith("/")) { open(path.length() == 0 ? n : path + n); repaint(); return; }
            if (!okExt(n)) { note = tr("Định dạng này chưa hỗ trợ ở đây. Chọn file khác.", "This format is not supported here. Pick another file."); repaint(); return; }
            cb.picked(path + n);
        }
        void search() { m.showBox2(tr("Tìm file theo tên", "Search file by name"), filter, 40, TextField.ANY, new TextDone() { public void done(String s) { filter = s.trim(); applyFilter(); m.display.setCurrent(FileCanvas.this); } }, this); }
        void fix() {
            int view0 = getHeight() - 22 - top(), total = view.size() * RH + 6, max = Math.max(0, total - view0);
            if (sel * RH < scroll) scroll = sel * RH; if ((sel + 1) * RH + 6 > scroll + view0) scroll = (sel + 1) * RH + 6 - view0;
            if (scroll > max) scroll = max; if (scroll < 0) scroll = 0;
        }
        int top() { return 36 + 22; }
        protected void paint(Graphics g) {
            int w = getWidth(), h = getHeight(); fix();
            g.setColor(BG); g.fillRect(0, 0, w, h);
            gradient(g, 0, 0, w, 36, H1, H2); g.setColor(0xFFFFFF); g.setFont(fM()); g.drawString(clip(title, fM(), w - 20), 10, 10, Graphics.TOP | Graphics.LEFT);
            Font fs = fS(), fb = fB();
            g.setColor(CARD); g.fillRect(0, 36, w, 22); g.setColor(DIV); g.drawLine(0, 57, w, 57);
            String pl = path.length() == 0 ? tr("Chọn ổ lưu trữ", "Choose a drive") : path;
            g.setColor(SUB); g.setFont(fs);
            if (filter.length() > 0) { g.setColor(ACC); pl = tr("Tìm: ", "Search: ") + filter; }
            g.drawString(clip(pl, fs, w - 70), 8, 36 + (22 - fs.getHeight()) / 2, Graphics.TOP | Graphics.LEFT);
            g.setColor(SUB); g.drawString("7: " + tr("tìm", "find"), w - 6, 36 + (22 - fs.getHeight()) / 2, Graphics.TOP | Graphics.RIGHT);
            int top = top(), view0 = h - 22 - top; g.setClip(0, top, w, view0);
            if (view.size() == 0) { g.setColor(SUB); g.setFont(fs); g.drawString(note.length() > 0 ? note : tr("Không có file phù hợp ở đây.", "No matching files here."), w / 2, top + 22, Graphics.TOP | Graphics.HCENTER); }
            for (int i = 0; i < view.size(); i++) {
                int y = top + 3 + i * RH - scroll;
                if (y + RH < top || y > top + view0) continue;
                String n = (String) view.elementAt(i);
                if (i == sel) { g.setColor(SEL); g.fillRect(0, y, w, RH); g.setColor(ACC); g.fillRect(0, y, 3, RH); }
                boolean dir = n.endsWith("/") || n.equals(".."), root = path.length() == 0;
                int ix = 10, iy = y + (RH - 20) / 2;
                if (dir) { g.setColor(n.equals("..") ? SUB : 0xF2B632); g.fillRect(ix, iy + 5, 24, 15); g.fillRect(ix, iy + 1, 11, 6); }
                else { g.setColor(okExt(n) ? tileColor(extOf(n)) : 0x8A8A8A); g.fillRoundRect(ix + 2, iy, 20, 20, 5, 5); g.setColor(0xFFFFFF); g.setFont(fS()); String ee = extOf(n).toUpperCase(); if (ee.length() > 4) ee = ee.substring(0, 4); g.drawString(ee, ix + 12, iy + (20 - fs.getHeight()) / 2, Graphics.TOP | Graphics.HCENTER); }
                String label = n.equals("..") ? tr("Lên một cấp", "Up one level") : root ? rootLabel(n) : (n.endsWith("/") ? n.substring(0, n.length() - 1) : n);
                String sz = dir ? "" : (String) sizes.get(n); int sw = sz == null ? 0 : fs.stringWidth(sz) + 8;
                g.setFont(dir ? fb : fs); g.setColor(dir || okExt(n) ? TXT : SUB); g.drawString(clip(label, fs, w - 56 - sw), 42, y + (RH - fs.getHeight()) / 2, Graphics.TOP | Graphics.LEFT);
                if (sz != null) { g.setFont(fs); g.setColor(SUB); g.drawString(sz, w - 8, y + (RH - fs.getHeight()) / 2, Graphics.TOP | Graphics.RIGHT); }
                g.setColor(DIV); g.drawLine(42, y + RH - 1, w, y + RH - 1);
            }
            g.setClip(0, 0, w, h);
            if (note.length() > 0 && view.size() > 0) { g.setColor(SEL); g.fillRect(0, h - 22 - 18, w, 18); g.setColor(ACC2); g.setFont(fs); g.drawString(clip(note, fs, w - 8), 4, h - 22 - 16, Graphics.TOP | Graphics.LEFT); }
            softkeys(g, w, h, tr("Chọn", "Select"), path.length() == 0 ? tr("Quay lại", "Back") : tr("Lên", "Up"));
        }
        protected void keyPressed(int k) { key(k); }
        protected void keyRepeated(int k) { key(k); }
        void key(int k) {
            int ga = 0; try { ga = getGameAction(k); } catch (Exception e) {}
            if (k == -7 || k == -22 || k == -8) { up(); return; }
            if (k == KEY_NUM7 || k == KEY_STAR) { search(); return; }
            if (k == KEY_NUM0 && filter.length() > 0) { filter = ""; applyFilter(); return; }
            if (ga == DOWN || k == KEY_NUM8 || k == -2) { if (sel < view.size() - 1) sel++; }
            else if (ga == UP || k == KEY_NUM2 || k == -1) { if (sel > 0) sel--; }
            else if (ga == LEFT || k == KEY_NUM4 || k == -3) { up(); return; }
            else if (k == -6 || k == -21 || ga == FIRE || k == KEY_NUM5 || k == -5 || ga == RIGHT || k == KEY_NUM6 || k == -4) { choose(); return; }
            else if (k >= 'a' && k <= 'z' || k >= 'A' && k <= 'Z' || k >= '0' && k <= '9') { filter = filter + (char) k; applyFilter(); return; }
            else if (k == -8 || k == 8) { if (filter.length() > 0) { filter = filter.substring(0, filter.length() - 1); applyFilter(); } return; }
            repaint();
        }
        protected void pointerPressed(int x, int y) { py = y; base = scroll; drag = false; }
        protected void pointerDragged(int x, int y) { if (Math.abs(y - py) > 6) drag = true; if (drag) { int v0 = getHeight() - 22 - top(); scroll = Math.max(0, Math.min(base + (py - y), Math.max(0, view.size() * RH + 6 - v0))); repaint(); } }
        protected void pointerReleased(int x, int y) {
            if (drag) return;
            if (y > getHeight() - 22) { if (x < getWidth() / 2) choose(); else up(); return; }
            if (y >= 36 && y < 58) { search(); return; }
            int i = (y - top() - 3 + scroll) / RH;
            if (y >= top() && i >= 0 && i < view.size()) { sel = i; repaint(); choose(); }
        }
    }
    // ================= bieu mau chung (dong nhan + gia tri) =================
    interface RowAct { void on(int i); }
    class FormCanvas extends Canvas {
        StoreMIDlet m; String title; Vector lab = new Vector(), val = new Vector(); int sel, scroll, py, base; boolean drag;
        RowAct act; Runnable back; String leftLabel; String msg = ""; boolean busy; int btnRow = -1;
        FormCanvas(StoreMIDlet m, String title, RowAct act, Runnable back) { this.m = m; this.title = title; this.act = act; this.back = back; setFullScreenMode(true); leftLabel = tr("Sửa", "Edit"); }
        int headH() { return 0; }
        void paintHead(Graphics g, int y) {}
        void clear() { lab = new Vector(); val = new Vector(); btnRow = -1; }
        void row(String l, String v) { lab.addElement(l); val.addElement(v == null ? "" : v); }
        void button(String l) { btnRow = lab.size(); row(l, ""); }
        int rh(int i) { return i == btnRow ? 34 : 38; }
        int topOf(int i) { int y = 0; for (int k = 0; k < i; k++) y += rh(k); return y; }
        int total() { return topOf(lab.size()) + 8; }
        void fix() {
            int view = getHeight() - 22 - 36 - headH() - (msg.length() > 0 ? 20 : 0), max = Math.max(0, total() - view);
            if (sel < lab.size()) { if (topOf(sel) < scroll) scroll = topOf(sel); if (topOf(sel) + rh(sel) + 4 > scroll + view) scroll = topOf(sel) + rh(sel) + 4 - view; }
            if (scroll > max) scroll = max; if (scroll < 0) scroll = 0;
        }
        protected void paint(Graphics g) {
            int w = getWidth(), h = getHeight(); fix();
            g.setColor(BG); g.fillRect(0, 0, w, h);
            gradient(g, 0, 0, w, 36, H1, H2); g.setColor(0xFFFFFF); g.setFont(fM()); g.drawString(clip(title, fM(), w - 20), 10, 10, Graphics.TOP | Graphics.LEFT);
            paintHead(g, 36); int top = 36 + headH(), mh = msg.length() > 0 ? 20 : 0, view = h - 22 - top - mh; g.setClip(0, top, w, view);
            Font fs = fS(), fb = fB();
            for (int i = 0; i < lab.size(); i++) {
                int y = top + 4 + topOf(i) - scroll, hh = rh(i) - 4;
                if (y + hh < top || y > top + view) continue;
                boolean s = i == sel;
                if (i == btnRow) {
                    g.setColor(busy ? DIV : ACC); g.fillRoundRect(10, y, w - 20, hh, 14, 14);
                    if (s) { g.setColor(0xFFFFFF); g.drawRoundRect(10, y, w - 20, hh, 14, 14); }
                    g.setColor(busy ? SUB : ONACC); g.setFont(fb); g.drawString((String) lab.elementAt(i), w / 2, y + (hh - fb.getHeight()) / 2, Graphics.TOP | Graphics.HCENTER);
                    continue;
                }
                g.setColor(s ? SEL : CARD); g.fillRoundRect(8, y, w - 16, hh, 10, 10); g.setColor(s ? ACC : DIV); g.drawRoundRect(8, y, w - 16, hh, 10, 10);
                g.setFont(fs); g.setColor(SUB); g.drawString(clip((String) lab.elementAt(i), fs, w - 36), 16, y + 3, Graphics.TOP | Graphics.LEFT);
                String v = (String) val.elementAt(i); int nl = v.indexOf('\n'); if (nl >= 0) v = v.substring(0, nl) + "...";
                g.setFont(fb); g.setColor(v.length() > 0 ? TXT : SUB); g.drawString(clip(v.length() > 0 ? v : "-", fb, w - 36), 16, y + 4 + fs.getHeight(), Graphics.TOP | Graphics.LEFT);
            }
            g.setClip(0, 0, w, h);
            if (mh > 0) { g.setColor(SEL); g.fillRect(0, h - 22 - mh, w, mh); g.setColor(ACC2); g.setFont(fs); g.drawString(clip(msg, fs, w - 10), 5, h - 22 - mh + (mh - fs.getHeight()) / 2, Graphics.TOP | Graphics.LEFT);
                if (busy && dlTotal > 0) { int pw = (int) ((long) (w - 10) * Math.min(dlDone, dlTotal) / dlTotal); g.setColor(ACC); g.fillRect(5, h - 22 - 3, pw, 3); } }
            softkeys(g, w, h, busy ? null : leftLabel, tr("Quay lại", "Back"));
        }
        protected void keyPressed(int k) { key(k); }
        protected void keyRepeated(int k) { key(k); }
        void key(int k) {
            int ga = 0; try { ga = getGameAction(k); } catch (Exception e) {}
            if (k == -7 || k == -22 || k == -8) { if (!busy) back.run(); return; }
            if (ga == DOWN || k == KEY_NUM8 || k == -2) { if (sel < lab.size() - 1) sel++; }
            else if (ga == UP || k == KEY_NUM2 || k == -1) { if (sel > 0) sel--; }
            else if (k == -6 || k == -21 || ga == FIRE || k == KEY_NUM5 || k == -5) { if (!busy) act.on(sel); return; }
            repaint();
        }
        protected void pointerPressed(int x, int y) { py = y; base = scroll; drag = false; }
        protected void pointerDragged(int x, int y) { if (Math.abs(y - py) > 6) drag = true; if (drag) { scroll = Math.max(0, Math.min(base + (py - y), Math.max(0, total() - (getHeight() - 58 - headH())))); repaint(); } }
        protected void pointerReleased(int x, int y) {
            if (drag) return;
            if (y > getHeight() - 22) { if (x < getWidth() / 2) { if (!busy) act.on(sel); } else if (!busy) back.run(); return; }
            int yy = y - 36 - headH() - 4 + scroll;
            for (int i = 0; i < lab.size(); i++) if (yy >= topOf(i) && yy < topOf(i) + rh(i)) { sel = i; repaint(); if (!busy) act.on(i); return; }
        }
    }

    // ================= dang file / cap nhat (kieu CH Play) =================
    class UpCanvas extends FormCanvas {
        String path = "", ext = "", cat = "", fTitle = "", fVer = "1.0", fKind = "app", fCp = "multiple", fRes = "any", fText = "", fFeat = "", fHow = "", iconPath = "", videoLink = "", videoPath = "", whatsNew = "";
        Vector shots = new Vector(); Entry upd; int idx0;
        UpCanvas(StoreMIDlet m, Entry upd, Runnable back) {
            super(m, upd == null ? tr("Đăng lên cửa hàng", "Publish") : tr("Cập nhật: ", "Update: ") + upd.title, null, back);
            this.upd = upd; act = new RowAct() { public void on(int i) { edit(i); } };
            if (upd != null) { cat = upd.cat; fTitle = upd.title; fVer = upd.ver; fKind = upd.kind.length() > 0 ? upd.kind : "app"; fCp = upd.cp.length() > 0 ? upd.cp : "multiple"; fRes = upd.res.length() > 0 ? upd.res : "any"; ext = upd.ext;
                final Entry u = upd; new Thread(new Runnable() { public void run() {
                    try { String[] ln = split(str(getApi("/api/detail?id=" + enc(u.id))), '\n');
                        for (int i = 0; i < ln.length; i++) { String l = ln[i]; if (l.startsWith("text|")) fText = l.substring(5).replace(SEP, '\n'); else if (l.startsWith("feat|")) fFeat = l.substring(5).replace(SEP, '\n'); else if (l.startsWith("how|")) fHow = l.substring(4).replace(SEP, '\n'); else if (l.startsWith("video|")) videoLink = l.substring(6); }
                    } catch (Throwable t) {}
                    rebuild(); }}).start(); }
            rebuild();
        }
        boolean isApp() { return cat.equals("sis") || cat.equals("jar"); }
        static final int R_FILE = 0, R_TITLE = 1, R_VER = 2, R_KIND = 3, R_CP = 4, R_RES = 5, R_TEXT = 6, R_FEAT = 7, R_HOW = 8, R_ICON = 9, R_SHOTS = 10, R_VIDEO = 11, R_NEW = 12, R_GO = 13;
        int[] ids = new int[16];
        void add(int id, String l, String v) { ids[lab.size()] = id; row(l, v); }
        String clipT(String s) { if (s.length() == 0) return ""; return s.length() > 60 ? s.substring(0, 28).replace('\n', ' ') + "...  (" + s.length() + " " + tr("ký tự", "chars") + ")" : s.replace('\n', ' '); }
        void rebuild() {
            int keep = sel; clear();
            if (upd == null) add(R_FILE, tr("File (bắt buộc)", "File (required)"), path.length() > 0 ? nameOf(path) : tr("Bấm để chọn file...", "Tap to pick a file..."));
            else add(R_FILE, tr("File mới (bắt buộc khi cập nhật)", "New file (required)"), path.length() > 0 ? nameOf(path) : tr("Bấm để chọn file...", "Tap to pick a file..."));
            add(R_TITLE, tr("Tên", "Title"), fTitle);
            if (isApp() || upd != null) {
                add(R_VER, tr("Phiên bản", "Version"), fVer);
                add(R_KIND, tr("Loại", "Type"), kindLabel(fKind));
                add(R_CP, tr("Chạy trên máy (S60v3, Multiple...)", "Works on (S60v3, Multiple...)"), cpLabel(fCp));
                add(R_RES, tr("Kích thước màn hình", "Screen size"), fRes.equals("any") ? tr("Mọi màn hình", "Any screen") : fRes);
            }
            add(R_TEXT, tr("Mô tả (viết bao nhiêu cũng được)", "Description (any length)"), clipT(fText));
            if (isApp() || upd != null) {
                add(R_FEAT, tr("Chức năng cụ thể", "Features"), clipT(fFeat));
                add(R_HOW, tr("Cách cài đặt / sử dụng", "How to install / use"), clipT(fHow));
                add(R_SHOTS, tr("Ảnh chụp màn hình (tối đa 8)", "Screenshots (max 8)"), shots.size() == 0 ? "" : shots.size() + " " + tr("ảnh", "images"));
                add(R_VIDEO, tr("Video hướng dẫn", "Guide video"), videoPath.length() > 0 ? nameOf(videoPath) : videoLink);
            }
            if (!cat.equals("photos")) add(R_ICON, isApp() ? tr("Ảnh đại diện (icon)", "App icon") : tr("Ảnh bìa (hiện trong danh sách)", "Cover image (shown in lists)"), iconPath.length() > 0 ? nameOf(iconPath) : "");
            if (upd != null) add(R_NEW, tr("Có gì mới ở bản này", "What is new"), clipT(whatsNew));
            ids[lab.size()] = R_GO; button(upd == null ? tr("ĐĂNG LÊN", "PUBLISH") : tr("CẬP NHẬT", "UPDATE"));
            sel = Math.min(keep, lab.size() - 1); repaint();
        }
        void show() { rebuild(); m.display.setCurrent(this); }
        void text(String t, int max, final int which, int cons) {
            m.showBox2(t, "", max, cons, new TextDone() { public void done(String s) {
                if (which == R_TITLE) fTitle = s.trim(); else if (which == R_VER) fVer = s.trim();
                else if (which == R_TEXT) fText = fText.length() > 0 && s.length() > 0 ? fText + "\n" + s : fText + s;
                else if (which == R_FEAT) fFeat = fFeat.length() > 0 && s.length() > 0 ? fFeat + "\n" + s : fFeat + s;
                else if (which == R_HOW) fHow = fHow.length() > 0 && s.length() > 0 ? fHow + "\n" + s : fHow + s;
                else if (which == R_NEW) whatsNew = whatsNew.length() > 0 && s.length() > 0 ? whatsNew + "\n" + s : whatsNew + s;
                else if (which == R_VIDEO) videoLink = s.trim();
                show(); }}, this);
        }
        void longText(final int which, final String lbl) {
            String cur = which == R_TEXT ? fText : which == R_FEAT ? fFeat : which == R_HOW ? fHow : whatsNew;
            String[] it = {tr("Viết / thêm một đoạn", "Write / add a paragraph"), tr("Xem nội dung hiện tại", "View current text"), tr("Xóa hết", "Clear all")};
            final String c0 = cur;
            m.display.setCurrent(new ChooseCanvas(m, lbl, it, -1, new Pick() { public void on(int i) {
                if (i == 0) text(lbl, 2000, which, TextField.ANY);
                else if (i == 1) m.display.setCurrent(new ReadCanvas(m, lbl, c0.length() > 0 ? c0 : tr("(trống)", "(empty)"), new Runnable() { public void run() { show(); }}));
                else { if (which == R_TEXT) fText = ""; else if (which == R_FEAT) fFeat = ""; else if (which == R_HOW) fHow = ""; else whatsNew = ""; show(); }
            }}, new Runnable() { public void run() { show(); }}));
        }
        void pickPath(String title, String[] exts, FilePick cb) { m.display.setCurrent(new FileCanvas(m, title, exts, cb, new Runnable() { public void run() { show(); }})); }
        void takeFile(String p, String e, String c, boolean hint) {
            if (upd != null && !c.equals(cat)) { msg = tr("Phải cùng loại với bản cũ.", "Must be the same type as the old one."); show(); return; }
            path = p; ext = e; cat = c; catHint = hint ? c : ""; if (fTitle.length() == 0) { String n = nameOf(p); int d = n.lastIndexOf('.'); fTitle = d > 0 ? n.substring(0, d) : n; }
            msg = ""; show();
        }
        String catHint = "";
        void edit(int i) {
            final int id = ids[i];
            if (id == R_FILE) pickPath(tr("Chọn file để đăng", "Choose the file to publish"), upd != null ? upExts(cat) : null, new FilePick() { public void picked(String p) {
                final String e = extOf(p), c0 = catOf(e); final String pp = p;
                if (e.toLowerCase().equals("apk")) { msg = tr("Cửa hàng không nhận file APK.", "APK files are not accepted."); show(); return; }
                if (c0 == null) {
                    if (upd != null) { msg = tr("Phải cùng loại với bản cũ.", "Must be the same type as the old one."); show(); return; }
                    m.display.setCurrent(new ChooseCanvas(m, tr("File .", "File .") + e + tr(" là loại gì?", " is a:"), new String[] {tr("Video", "Video"), tr("Nhạc", "Music")}, -1, new Pick() { public void on(int k) { takeFile(pp, e, k == 0 ? "videos" : "music", true); }}, new Runnable() { public void run() { show(); }}));
                    return;
                }
                takeFile(pp, e, c0, false); }});
            else if (id == R_TITLE) text(tr("Tên", "Title"), 50, id, TextField.ANY);
            else if (id == R_VER) text(tr("Phiên bản (ví dụ 1.0.2)", "Version (e.g. 1.0.2)"), 14, id, TextField.ANY);
            else if (id == R_KIND) m.display.setCurrent(new ChooseCanvas(m, tr("Loại", "Type"), new String[] {"Game", tr("Ứng dụng", "App"), "Theme", tr("Khác", "Other")}, -1, new Pick() { public void on(int k) { fKind = KINDS[k]; show(); }}, new Runnable() { public void run() { show(); }}));
            else if (id == R_CP) {
                final String[] pl = platLabels(); final boolean[] on = new boolean[pl.length];
                String[] have = split(fCp, ','); for (int k = 0; k < PLAT_KEYS.length; k++) for (int j = 0; j < have.length; j++) if (PLAT_KEYS[k].equals(have[j])) on[k] = true;
                m.display.setCurrent(new MultiCanvas(m, tr("Chạy trên máy nào?", "Which phones?"), pl, on, true, new Runnable() { public void run() {
                    StringBuffer sb = new StringBuffer(); for (int k = 0; k < on.length; k++) if (on[k]) { if (sb.length() > 0) sb.append(','); sb.append(PLAT_KEYS[k]); }
                    fCp = sb.length() == 0 ? "multiple" : sb.toString(); show(); }}, new Runnable() { public void run() { show(); }}));
            }
            else if (id == R_RES) {
                String[] it = new String[SIZES.length + 2]; it[0] = tr("Mọi màn hình", "Any screen"); for (int k = 0; k < SIZES.length; k++) it[k + 1] = SIZES[k]; it[it.length - 1] = tr("Tự nhập...", "Custom...");
                m.display.setCurrent(new ChooseCanvas(m, tr("Kích thước màn hình", "Screen size"), it, -1, new Pick() { public void on(int k) {
                    if (k == 0) { fRes = "any"; show(); } else if (k <= SIZES.length) { fRes = SIZES[k - 1]; show(); }
                    else m.showBox2(tr("Ví dụ 240x320", "e.g. 240x320"), "", 20, TextField.ANY, new TextDone() { public void done(String s) { fRes = s.trim().length() > 0 ? s.trim() : "any"; show(); }}, UpCanvas.this); }}, new Runnable() { public void run() { show(); }}));
            }
            else if (id == R_TEXT) longText(id, tr("Mô tả", "Description"));
            else if (id == R_FEAT) longText(id, tr("Chức năng cụ thể", "Features"));
            else if (id == R_HOW) longText(id, tr("Cách cài đặt / sử dụng", "How to install / use"));
            else if (id == R_NEW) longText(id, tr("Có gì mới", "What is new"));
            else if (id == R_ICON) pickPath(tr("Chọn ảnh icon", "Choose icon image"), new String[] {"jpg", "jpeg", "png", "gif"}, new FilePick() { public void picked(String p) { iconPath = p; show(); }});
            else if (id == R_SHOTS) {
                String[] it = {tr("Thêm ảnh chụp", "Add screenshot"), tr("Xóa hết ảnh", "Remove all")};
                m.display.setCurrent(new ChooseCanvas(m, tr("Ảnh chụp màn hình", "Screenshots"), it, -1, new Pick() { public void on(int k) {
                    if (k == 1) { shots = new Vector(); show(); return; }
                    if (shots.size() >= 8) { msg = tr("Tối đa 8 ảnh.", "Max 8 images."); show(); return; }
                    pickPath(tr("Chọn ảnh chụp", "Choose screenshot"), new String[] {"jpg", "jpeg", "png", "gif"}, new FilePick() { public void picked(String p) { shots.addElement(p); show(); }}); }}, new Runnable() { public void run() { show(); }}));
            }
            else if (id == R_VIDEO) {
                String[] it = {tr("Dán link video (http)", "Paste a video link"), tr("Chọn file video (3gp/mp4, tối đa 4 MB)", "Pick a video file (3gp/mp4, max 4 MB)"), tr("Bỏ video", "Remove video")};
                m.display.setCurrent(new ChooseCanvas(m, tr("Video hướng dẫn", "Guide video"), it, -1, new Pick() { public void on(int k) {
                    if (k == 0) { videoPath = ""; text(tr("Link video", "Video link"), 200, R_VIDEO, TextField.URL); }
                    else if (k == 1) pickPath(tr("Chọn video", "Choose video"), new String[] {"3gp", "mp4"}, new FilePick() { public void picked(String p) { videoPath = p; videoLink = ""; show(); }});
                    else { videoPath = ""; videoLink = ""; show(); } }}, new Runnable() { public void run() { show(); }}));
            }
            else if (id == R_GO) go();
        }
        String[] upExts(String c) {
            if (c.equals("sis")) return new String[] {"sis", "sisx", "nth", "thm"};
            return new String[] {"jar", "jad", "jarx", "zip", "cab", "cod"};
        }
        void go() {
            if (token.length() == 0) { m.showAuth(false); return; }
            if (path.length() == 0) { msg = tr("Hãy chọn file trước.", "Pick a file first."); repaint(); return; }
            if (fTitle.length() == 0) fTitle = "file";
            busy = true; msg = tr("Đang chuẩn bị...", "Preparing..."); dlDone = 0; dlTotal = 0; repaint(); prog = this;
            new Thread(new Runnable() { public void run() {
                try {
                    String iconK = "", shotK = "", videoK = videoLink;
                    String ip = iconPath;
                    if (ip.length() == 0 && cat.equals("photos")) ip = path;
                    if (ip.length() > 0) { msg = tr("Đang gửi icon...", "Sending icon..."); repaint(); iconK = uploadImg(thumbPng(ip, 72, 72, true), "png"); }
                    for (int i = 0; i < shots.size(); i++) { msg = tr("Đang gửi ảnh chụp ", "Sending screenshot ") + (i + 1) + "/" + shots.size(); repaint(); String k = uploadImg(thumbPng((String) shots.elementAt(i), 176, 144, false), "png"); shotK = shotK.length() == 0 ? k : shotK + " " + k; }
                    if (videoPath.length() > 0) { msg = tr("Đang gửi video hướng dẫn...", "Sending guide video..."); repaint(); videoK = uploadImg(readFile(videoPath, 4 * 1024 * 1024), extOf(videoPath)); }
                    String body = "title=" + enc(fTitle) + "&ver=" + enc(fVer) + "&kind=" + enc(fKind) + "&cp=" + enc(fCp) + "&res=" + enc(fRes) + "&text=" + enc(fText) + "&feat=" + enc(upd != null && whatsNew.length() > 0 ? whatsNew : fFeat) + "&how=" + enc(fHow) + "&icon=" + enc(iconK) + "&shots=" + enc(shotK) + "&video=" + enc(videoK) + (upd != null ? "&upd=" + enc(upd.id) : "");
                    msg = tr("Đang đăng file lên...", "Uploading..."); repaint();
                    upCatHint = catHint; uploadBig(path, ext, body, UpCanvas.this);
                    busy = false; prog = null; main.reloadAll(); main.toast(upd != null ? tr("Đã cập nhật!", "Updated!") : tr("Đã đăng lên!", "Published!")); main.selectTab(tabOfCat(cat)); showMain();
                } catch (Throwable x) { busy = false; prog = null; msg = x instanceof IOException && x.getMessage() != null && x.getMessage().length() > 0 && !(x instanceof FileFail) ? x.getMessage() : lost(); repaint(); }
            }}).start();
        }
    }
    static int tabOfCat(String c) { if (c.equals("sis")) return T_SIS; if (c.equals("jar")) return T_JAR; if (c.equals("videos")) return T_VID; if (c.equals("music")) return T_MUS; return T_IMG; }
    void openUpload(Entry upd) {
        if (token.length() == 0) { showAuth(false); return; }
        UpCanvas u = new UpCanvas(this, upd, new Runnable() { public void run() { showMain(); }}); display.setCurrent(u);
    }
    static class Blk { int type, y, h, n; String s; Vector ls; boolean foc; }
    static class Rv { String uid = "", name = "", av = "", text = ""; int stars; long ts; Vector reps = new Vector(); Image img; }
    static Image loadImg(String url, int mw, int mh) { try { byte[] d = getUrl(url); return fit(Image.createImage(d, 0, d.length), mw, mh); } catch (Throwable t) { return null; } }
    static long lnum(String s) { try { return Long.parseLong(s); } catch (Exception e) { return 0; } }
    static String unNl(String s) { return s.replace(SEP, '\n').replace('¦', '|'); }

    // ================= doc van ban dai (chia trang) =================
    class ReadCanvas extends Canvas {
        StoreMIDlet m; String title, body; Runnable back; int page, pages, scroll, py, base; Vector lines; boolean drag; static final int PG = 3000;
        ReadCanvas(StoreMIDlet m, String title, String body, Runnable back) { this.m = m; this.title = title; this.body = body; this.back = back; setFullScreenMode(true); pages = Math.max(1, (body.length() + PG - 1) / PG); load(); }
        void load() { int a = page * PG, b = Math.min(body.length(), a + PG); lines = wrapLines(fS(), body.substring(a, b), getWidth() - 20); scroll = 0; }
        int tot() { return lines.size() * (fS().getHeight() + 2) + 14; }
        protected void paint(Graphics g) {
            int w = getWidth(), h = getHeight(); Font f = fS();
            g.setColor(BG); g.fillRect(0, 0, w, h);
            int top = 36, view = h - 22 - top; int max = Math.max(0, tot() - view); if (scroll > max) scroll = max; if (scroll < 0) scroll = 0;
            g.setClip(0, top, w, view); g.setColor(TXT); g.setFont(f);
            for (int i = 0; i < lines.size(); i++) { int y = top + 6 + i * (f.getHeight() + 2) - scroll; if (y + f.getHeight() < top || y > top + view) continue; Emo.drawG(g, (String) lines.elementAt(i), 10, y); }
            g.setClip(0, 0, w, h);
            gradient(g, 0, 0, w, 36, H1, H2); g.setColor(0xFFFFFF); g.setFont(fM()); g.drawString(clip(title + (pages > 1 ? "  " + (page + 1) + "/" + pages : ""), fM(), w - 20), 10, 10, Graphics.TOP | Graphics.LEFT);
            softkeys(g, w, h, pages > 1 ? tr("Trang sau", "Next page") : null, tr("Quay lại", "Back"));
        }
        void next(int d) { int p = page + d; if (p < 0 || p >= pages) return; page = p; load(); repaint(); }
        protected void keyPressed(int k) { key(k); }
        protected void keyRepeated(int k) { key(k); }
        void key(int k) {
            int ga = 0; try { ga = getGameAction(k); } catch (Exception e) {}
            if (k == -7 || k == -22 || k == -8) { back.run(); return; }
            if (k == -6 || k == -21 || k == KEY_NUM6 || ga == RIGHT) next(1); else if (k == KEY_NUM4 || ga == LEFT) next(-1);
            else if (ga == DOWN || k == KEY_NUM8 || k == -2) scroll += 36; else if (ga == UP || k == KEY_NUM2 || k == -1) scroll -= 36;
            repaint();
        }
        protected void pointerPressed(int x, int y) { py = y; base = scroll; drag = false; }
        protected void pointerDragged(int x, int y) { if (Math.abs(y - py) > 6) drag = true; if (drag) { scroll = base + (py - y); repaint(); } }
        protected void pointerReleased(int x, int y) { if (drag) return; if (y > getHeight() - 22) { if (x < getWidth() / 2) next(1); else back.run(); } }
    }

    // ================= xem anh (phong to, keo, khong luu vao may) =================
    class PhotoCanvas extends Canvas implements Runnable {
        StoreMIDlet m; String url, title; Runnable back; Image raw, im; String msg = ""; int zoom = 1, ox, oy, py, px; boolean drag;
        PhotoCanvas(StoreMIDlet m, String url, String title, Runnable back) { this.m = m; this.url = url; this.title = title; this.back = back; setFullScreenMode(true); prog = this; new Thread(this).start(); }
        public void run() {
            for (int k = 0; k < 2 && raw == null && msg.length() == 0; k++) {
                try { byte[] d = getUrl(url); raw = Image.createImage(d, 0, d.length); d = null; build(); }
                catch (OutOfMemoryError t) { raw = null; im = null; System.gc(); if (k == 1) msg = tr("Ảnh quá lớn so với bộ nhớ máy.", "Photo is too large for this phone."); }
                catch (Throwable t) { msg = lost(); }
            }
            prog = null; repaint();
        }
        void build() {
            int w = getWidth(), h = getHeight() - 52;
            try { im = fit(raw, w * zoom, h * zoom); } catch (Throwable t) { zoom = 1; im = fit(raw, w, h); }
            ox = 0; oy = 0; clampPan();
        }
        void clampPan() {
            if (im == null) return; int w = getWidth(), h = getHeight() - 52;
            int mx = Math.max(0, (im.getWidth() - w) / 2), my = Math.max(0, (im.getHeight() - h) / 2);
            if (ox > mx) ox = mx; if (ox < -mx) ox = -mx; if (oy > my) oy = my; if (oy < -my) oy = -my;
        }
        protected void paint(Graphics g) {
            int w = getWidth(), h = getHeight(); Font f = fB();
            g.setColor(0x000000); g.fillRect(0, 0, w, h);
            if (im != null) { g.setClip(0, 30, w, h - 52); g.drawImage(im, w / 2 + ox, 30 + (h - 52) / 2 + oy, Graphics.VCENTER | Graphics.HCENTER); g.setClip(0, 0, w, h); }
            else if (msg.length() > 0) { g.setColor(0xFFFFFF); g.setFont(fS()); g.drawString(msg, w / 2, h / 2 - 8, Graphics.TOP | Graphics.HCENTER); }
            else { g.setColor(0xFFFFFF); g.setFont(f); g.drawString(tr("Đang tải ảnh...", "Loading photo..."), w / 2, h / 2 - 16, Graphics.TOP | Graphics.HCENTER); bar(g, 24, h / 2 + 6, w - 48, 6, 0x333333, ACC); }
            gradient(g, 0, 0, w, 30, H1, H2); g.setFont(f); g.setColor(0xFFFFFF); g.drawString(clip(title + (zoom > 1 ? "  x" + zoom : ""), f, w - 14), 8, 8, Graphics.TOP | Graphics.LEFT);
            softkeys(g, w, h, im != null ? tr("Phóng to", "Zoom") : null, tr("Quay lại", "Back"));
        }
        void close() { raw = null; im = null; prog = null; System.gc(); back.run(); }
        void zoomStep() { if (raw == null) return; zoom = zoom >= 3 ? 1 : zoom + 1; build(); repaint(); }
        protected void keyPressed(int k) { key(k); }
        protected void keyRepeated(int k) { key(k); }
        void key(int k) {
            int ga = 0; try { ga = getGameAction(k); } catch (Exception e) {}
            if (k == -7 || k == -22 || k == -8) { close(); return; }
            if (k == -6 || k == -21 || ga == FIRE || k == KEY_NUM5 || k == -5) { zoomStep(); return; }
            if (k == KEY_NUM1) { if (zoom > 1) { zoom--; build(); } }
            else if (k == KEY_NUM3) { if (zoom < 3) { zoom++; build(); } }
            else if (ga == LEFT || k == KEY_NUM4 || k == -3) ox += 30; else if (ga == RIGHT || k == KEY_NUM6 || k == -4) ox -= 30;
            else if (ga == UP || k == KEY_NUM2 || k == -1) oy += 30; else if (ga == DOWN || k == KEY_NUM8 || k == -2) oy -= 30;
            clampPan(); repaint();
        }
        protected void pointerPressed(int x, int y) { px = x; py = y; drag = false; }
        protected void pointerDragged(int x, int y) { if (Math.abs(x - px) + Math.abs(y - py) > 6) drag = true; if (drag) { ox += x - px; oy += y - py; px = x; py = y; clampPan(); repaint(); } }
        protected void pointerReleased(int x, int y) { if (drag) return; if (y > getHeight() - 22) { if (x < getWidth() / 2) zoomStep(); else close(); } else zoomStep(); }
    }

    // ================= phat video / nhac (file lon luu tam, khong day RAM) =================
    class MediaCanvas extends Canvas implements Runnable {
        StoreMIDlet m; Entry it; String url, title, ext; boolean video, buffering = true, paused, loop; Player p; String msg = ""; Runnable back; int fitMode = 1, vol = 70; String tmp = ""; boolean closed; Runnable onDl; boolean failed;
        MediaCanvas(StoreMIDlet m, String url, String title, String ext, boolean video, Runnable back) { this.m = m; this.url = fullUrl(url); this.title = title; this.ext = ext; this.video = video; this.back = back; setFullScreenMode(true); prog = this; new Thread(this).start(); }
        public void run() {
            try {
                int size = 0;
                HttpConnection c = null;
                try { c = (HttpConnection) Connector.open(url); c.setRequestMethod(HttpConnection.HEAD); size = (int) c.getLength(); } catch (Throwable t) {} finally { if (c != null) try { c.close(); } catch (Exception e) {} }
                if (size > 0 && size <= 1200 * 1024) {
                    byte[] d = getUrl(url); buffering = false; prog = null; repaint();
                    String[] mt = mimes(ext); MediaException last = null;
                    for (int q = 0; q < mt.length && p == null; q++) { try { Player pp = Manager.createPlayer(new ByteArrayInputStream(d), mt[q]); pp.realize(); p = pp; } catch (MediaException me) { last = me; } }
                    d = null; if (p == null) throw last != null ? last : new MediaException("no player");
                } else {
                    String root = drive.length() > 0 ? drive : firstRoot();
                    if (root.length() == 0) throw new IOException(tr("Không có bộ nhớ để lưu tạm", "No storage for the cache"));
                    msg = tr("Đang tải bộ đệm...", "Buffering..."); repaint();
                    tmp = downloadTo(url, root, "msvcache." + ext);
                    if (closed) return;
                    buffering = false; prog = null; repaint();
                    p = Manager.createPlayer(tmp);
                }
                if (closed) { try { p.close(); } catch (Exception e) {} return; }
                p.realize(); p.prefetch();
                if (video) {
                    VideoControl vc = (VideoControl) p.getControl("VideoControl");
                    if (vc != null) { vc.initDisplayMode(VideoControl.USE_DIRECT_VIDEO, this); applyFit(); vc.setVisible(true); }
                }
                try { VolumeControl vcn = (VolumeControl) p.getControl("VolumeControl"); if (vcn != null) vcn.setLevel(vol); } catch (Throwable t) {}
                p.start(); msg = video ? "" : tr("Đang phát nhạc...", "Playing...");
            } catch (Throwable e) {
                buffering = false; failed = true;
                if (e instanceof IOException) msg = tr("Không phát được: ", "Cannot play: ") + lost();
                else msg = tr("Máy không phát được định dạng này (", "This phone cannot play this format (") + String.valueOf(e.getMessage()) + tr("). Hãy đăng video 3GP hoặc MP4 (H.263/MPEG-4, âm thanh AAC hoặc AMR), cỡ 176x144 hoặc 320x240. Bấm Tải về để lưu và mở bằng trình phát của máy.", "). Upload 3GP or MP4 (H.263/MPEG-4, AAC or AMR audio) at 176x144 or 320x240. Press Download to save it and open with the phone player.");
            }
            prog = null; repaint();
        }
        static final int FIT = 0, FILL = 1, ORIG = 2;
        void applyFit() {
            try {
                VideoControl vc = (VideoControl) p.getControl("VideoControl"); if (vc == null) return;
                int w = getWidth(), h = getHeight() - 56;
                if (fitMode == 2) { vc.setDisplayFullScreen(true); return; }
                vc.setDisplayFullScreen(false); vc.setDisplayLocation(0, 30);
                if (fitMode == 0) {
                    int sw = 0, sh = 0; try { sw = vc.getSourceWidth(); sh = vc.getSourceHeight(); } catch (Throwable t) {}
                    if (sw > 0 && sh > 0) { int dw = w, dh = w * sh / sw; if (dh > h) { dh = h; dw = h * sw / sh; } vc.setDisplaySize(dw, dh); vc.setDisplayLocation((w - dw) / 2, 30 + (h - dh) / 2); }
                    else vc.setDisplaySize(w, h);
                } else vc.setDisplaySize(w, h);
            } catch (Throwable t) {}
        }
        String firstRoot() { try { Enumeration en = FileSystemRegistry.listRoots(); String best = ""; while (en.hasMoreElements()) { String r = (String) en.nextElement(); if (best.length() == 0 || r.toLowerCase().startsWith("e")) best = r; } return best; } catch (Throwable t) { return ""; } }
        protected void paint(Graphics g) {
            int w = getWidth(), h = getHeight(); Font f = fB();
            g.setColor(0x000000); g.fillRect(0, 0, w, h);
            gradient(g, 0, 0, w, 30, H1, H2); g.setFont(f); g.setColor(0xFFFFFF); g.drawString(clip(title, f, w - 14), 8, 8, Graphics.TOP | Graphics.LEFT);
            if (buffering) { g.drawString(msg.length() > 0 ? msg : tr("Đang tải bộ đệm...", "Buffering..."), w / 2, h / 2 - 16, Graphics.TOP | Graphics.HCENTER); bar(g, 24, h / 2 + 6, w - 48, 6, 0x333333, ACC); }
            else if (msg.length() > 0) { g.setColor(0xDDDDDD); g.setFont(fS()); Vector ls = wrapLines(fS(), msg, w - 20); for (int i = 0; i < ls.size(); i++) g.drawString((String) ls.elementAt(i), 10, h / 2 - 20 + i * 15, Graphics.TOP | Graphics.LEFT); }
            softkeys(g, w, h, p != null ? (paused ? tr("Tiếp", "Resume") : tr("Tạm dừng", "Pause")) : (failed && onDl != null ? tr("Tải về", "Download") : null), tr("Dừng", "Stop"));
            if (p != null) { g.setFont(fS()); g.setColor(0xBBBBBB); g.drawString((video ? "7:" + tr("khung", "fit") + " " : "") + "4/6:" + tr("tua", "seek") + " 2/8:" + tr("âm", "vol") + " 0:" + tr("lặp", "loop") + (loop ? "*" : ""), w / 2, h - 19, Graphics.TOP | Graphics.HCENTER); }
        }
        void seek(long deltaUs) { if (p == null) return; try { long t = p.getMediaTime() + deltaUs; if (t < 0) t = 0; p.setMediaTime(t); } catch (Throwable e) {} }
        void setVol(int d) { if (p == null) return; vol = Math.max(0, Math.min(100, vol + d)); try { VolumeControl vcn = (VolumeControl) p.getControl("VolumeControl"); if (vcn != null) vcn.setLevel(vol); } catch (Throwable e) {} }
        void stop() {
            closed = true; prog = null; if (p != null) { try { p.close(); } catch (Exception e) {} }
            if (tmp.length() > 0) { final String t = tmp; new Thread(new Runnable() { public void run() { try { FileConnection f = (FileConnection) Connector.open(t); if (f.exists()) f.delete(); f.close(); } catch (Throwable x) {} }}).start(); }
            back.run();
        }
        void toggle() { if (p == null) return; try { if (paused) p.start(); else p.stop(); paused = !paused; } catch (Exception e) {} repaint(); }
        protected void keyPressed(int k) { key(k); }
        protected void keyRepeated(int k) { key(k); }
        void key(int k) {
            int ga = 0; try { ga = getGameAction(k); } catch (Exception e) {}
            if (k == -7 || k == -22 || k == -8) { stop(); return; }
            if (k == KEY_NUM7 || k == KEY_STAR) { fitMode = (fitMode + 1) % 3; applyFit(); repaint(); }
            else if (k == KEY_NUM0) { loop = !loop; repaint(); }
            else if (k == KEY_NUM4 || ga == LEFT || k == -3) seek(-10000000L);
            else if (k == KEY_NUM6 || ga == RIGHT || k == -4) seek(10000000L);
            else if (k == KEY_NUM2 || ga == UP || k == -1) setVol(10);
            else if (k == KEY_NUM8 || ga == DOWN || k == -2) setVol(-10);
            else if (k == -6 || k == -21 || ga == FIRE || k == KEY_NUM5 || k == -5) { if (p == null && failed && onDl != null) { final Runnable d = onDl; stop(); d.run(); } else toggle(); }
        }
        String[] mimes(String ext) { String x = ext.toLowerCase(); if (x.equals("3gp") || x.equals("3gpp")) return new String[] {"video/3gpp", "video/mp4"}; if (x.equals("mp4") || x.equals("m4v")) return new String[] {"video/mp4", "video/3gpp"}; if (x.equals("mp3")) return new String[] {"audio/mpeg"}; if (x.equals("amr")) return new String[] {"audio/amr"}; if (x.equals("aac")) return new String[] {"audio/aac", "audio/mp4"}; if (x.equals("m4a")) return new String[] {"audio/mp4", "audio/aac"}; if (x.equals("mid") || x.equals("midi")) return new String[] {"audio/midi"}; if (x.equals("wav")) return new String[] {"audio/x-wav", "audio/wav"}; return new String[] {ext2mime(ext)}; }
        protected void pointerReleased(int x, int y) { if (y > getHeight() - 22) { if (x < getWidth() / 2) { if (p == null && failed && onDl != null) { final Runnable d = onDl; stop(); d.run(); } else toggle(); } else stop(); } else if (video) { fitMode = (fitMode + 1) % 3; applyFit(); repaint(); } }
    }

    // ================= trang chi tiet kieu CH Play =================
    class DetailCanvas extends Canvas implements Runnable {
        static final int B_HEAD = 0, B_AUTH = 1, B_BTN = 2, B_STRIP = 3, B_H = 4, B_TXT = 5, B_REV = 6, B_REP = 7, B_REL = 8, B_LINK = 9, B_PIC = 10, B_GAP = 11;
        static final int A_GET = 1, A_SHARE = 2, A_AI = 3, A_UPD = 4, A_DEL = 5, A_BAN = 6, A_VIDEO = 7, A_WRITE = 8, A_MORE = 9, A_READ = 10, A_AUTH = 11, A_PIC = 12, A_RELP = 13, A_RPT = 14, A_LIKE = 15, A_SUB = 16, A_DL = 17;
        StoreMIDlet m; Entry e; Runnable back;
        String text = "", feat = "", how = "", videoUrl = "", msg = "", revCursor = "";
        Vector shotUrls = new Vector(), shotImgs = new Vector(), logs = new Vector(), revs = new Vector(), related = new Vector(), relImgs = new Vector();
        int likes; boolean liked, subbed, noEmpty; Image pic; boolean busy, lay; Vector blks = new Vector(), foc = new Vector(); int fi, scroll, total, w, h, si, ri, py, base, ly; boolean drag; long myTs;
        DetailCanvas(StoreMIDlet m, Entry e, Runnable back) {
            this.m = m; this.e = e; this.back = back; setFullScreenMode(true);
            if (e.cat.length() == 0) e.cat = "sis";
            new Thread(this).start();
        }
        boolean photo() { return e.cat.equals("photos"); }
        boolean media() { return e.cat.equals("videos") || e.cat.equals("music"); }
        boolean rich() { return media() || photo(); }
        boolean canUpd() { return token.length() > 0 && uid.length() > 0 && uid.equals(e.uid); }
        boolean canDelItem() { return token.length() > 0 && (admin || (uid.length() > 0 && uid.equals(e.uid))); }
        boolean canBanU() { return admin && e.uid.length() > 0 && !e.uid.equals(uid); }
        public void run() {
            try { if (e.iconImg == null && e.icon.length() > 0) { m.loadIcon(e); repaint(); } } catch (Throwable t) {}
            if (e.avUrl.length() > 0 && !e.avTried) { try { m.loadAv(e); repaint(); } catch (Throwable t) {} }
            try {
                String[] ln = split(str(getApi("/api/detail?id=" + enc(e.id))), '\n');
                for (int i = 0; i < ln.length; i++) {
                    String l = ln[i];
                    if (l.startsWith("text|")) text = unNl(l.substring(5)); else if (l.startsWith("feat|")) feat = unNl(l.substring(5)); else if (l.startsWith("how|")) how = unNl(l.substring(4));
                    else if (l.startsWith("video|")) videoUrl = l.substring(6).trim();
                    else if (l.startsWith("likes|")) { String[] f = split(l, '|'); likes = f.length > 1 ? num(f[1]) : 0; liked = f.length > 2 && f[2].equals("1"); }
                    else if (l.startsWith("sub|")) subbed = l.trim().endsWith("|1");
                    else if (l.startsWith("shots|")) { String s = l.substring(6).trim(); if (s.length() > 0) { String[] u = split(s, ' '); for (int k = 0; k < u.length && k < 8; k++) if (u[k].length() > 0) { shotUrls.addElement(u[k]); shotImgs.addElement(null); } } }
                    else if (l.startsWith("log|")) { String[] f = split(l, '|'); if (f.length >= 4) logs.addElement(new String[] {f[1], f[2], unNl(f[3])}); }
                }
                if (text.length() == 0) text = e.desc == null ? "" : e.desc;
            } catch (Throwable t) { msg = lost(); }
            lay = false; repaint();
            if (photo()) { pic = loadImg(e.file, getWidth() - 10, Math.min(getHeight() * 45 / 100, 200)); lay = false; repaint(); }
            for (int i = 0; i < shotUrls.size(); i++) { shotImgs.setElementAt(loadImg((String) shotUrls.elementAt(i), 120, 90), i); repaint(); }
            loadRevs(false);
            try {
                Vector v = fetchPath("/api/related?id=" + enc(e.id)); related = v;
                for (int i = 0; i < v.size(); i++) relImgs.addElement(null);
                lay = false; repaint();
                for (int i = 0; i < v.size() && i < 12; i++) { Entry r = (Entry) v.elementAt(i); if (r.cat.length() == 0) r.cat = e.cat; m.loadIcon(r); if (r.iconImg != null) relImgs.setElementAt(r.iconImg, i); lay = false; repaint(); }
            } catch (Throwable t) {}
        }
        void loadRevs(boolean more) {
            try {
                String[] ln = split(str(getApi("/api/reviews?id=" + enc(e.id) + (more && revCursor.length() > 0 ? "&cursor=" + enc(revCursor) : ""), true)), '\n');
                if (!more) revs = new Vector();
                Rv last = null;
                for (int i = 0; i < ln.length; i++) {
                    String l = ln[i]; String[] f = split(l, '|');
                    if (i == 0) { revCursor = f.length > 1 ? f[1] : ""; continue; }
                    if (f[0].equals("r") && f.length >= 6) { Rv r = new Rv(); r.uid = f[1]; r.name = f[2]; r.av = f[3]; r.stars = num(f[4]); r.ts = lnum(f[5]); r.text = f.length > 6 ? unNl(f[6]) : ""; revs.addElement(r); last = r; }
                    else if (f[0].equals("p") && f.length >= 6 && last != null) last.reps.addElement(new String[] {f[2], f[3], f[4], unNl(f[5])});
                }
                lay = false; repaint();
                final Vector rr = revs;
                for (int i = 0; i < rr.size() && i < 12; i++) { Rv r = (Rv) rr.elementAt(i); if (r.av.length() > 0 && r.img == null) { try { r.img = avFrom(getUrl(r.av), 26); lay = false; repaint(); } catch (Throwable t) {} } }
            } catch (Throwable t) { if (msg.length() == 0) msg = lost(); lay = false; repaint(); }
        }
        // ---- bo cuc ----
        Blk add(int type, int hh, int n, String s) {
            Blk b = new Blk(); b.type = type; b.y = ly; b.h = hh; b.n = n; b.s = s; blks.addElement(b);
            if (type == B_BTN || type == B_STRIP || type == B_REV || type == B_REL || type == B_LINK || type == B_AUTH || type == B_PIC) { b.foc = true; foc.addElement(b); }
            ly += hh; return b;
        }
        void section(String head, String body, int id) {
            if (body.length() == 0) return; Font fs = fS(), fb = fB();
            add(B_H, fb.getHeight() + 14, 0, head);
            String shown = body.length() > 1200 ? body.substring(0, 1200) + "..." : body;
            Vector ls = wrapLines(fs, shown, w - 24); Blk b = add(B_TXT, ls.size() * (fs.getHeight() + 1) + 6, 0, null); b.ls = ls;
            if (body.length() > 1200) add(B_LINK, 26, A_READ * 100 + id, tr("Đọc tiếp (", "Read more (") + body.length() + tr(" ký tự)", " chars)"));
        }
        void layout() {
            w = getWidth(); h = getHeight(); blks = new Vector(); foc = new Vector(); ly = 6; Font fs = fS(), fb = fB();
            if (photo()) { int ph = Math.min(h * 45 / 100, 200); add(B_PIC, ph + 4, A_PIC, null); ly += 4; } else { add(B_HEAD, 72, 0, null); }
            if (e.by.length() > 0) { add(B_AUTH, 30, A_AUTH, null); ly += 2; }
            String bl = e.cat.equals("sis") || e.cat.equals("jar") ? tr("Tải về máy", "Download") : photo() ? tr("Xem ảnh phóng to", "View full photo") : e.cat.equals("videos") ? tr("Xem video", "Watch video") : tr("Nghe nhạc", "Play music");
            add(B_BTN, 32, A_GET, bl); ly += 4;
            if (rich()) {
                add(B_BTN, 26, A_LIKE, (liked ? tr("Đã thích", "Liked") : tr("Thích", "Like")) + " (" + likes + ")   [5]"); ly += 3;
                if (e.uid.length() > 0 && !e.uid.equals(uid)) { add(B_BTN, 26, A_SUB, (subbed ? tr("Đã đăng ký kênh", "Subscribed") : tr("Đăng ký kênh", "Subscribe")) + "   [7]"); ly += 3; }
                add(B_BTN, 26, A_DL, tr("Tải về máy", "Download") + "   [1]"); ly += 3;
            }
            add(B_BTN, 26, A_SHARE, tr("Chia sẻ cho bạn bè", "Share with a friend") + (rich() ? "   [9]" : "")); ly += 3;
            add(B_BTN, 26, A_AI, tr("Hỏi MSVAi về mục này", "Ask MSVAi about this")); ly += 3;
            if (canUpd()) { add(B_BTN, 26, A_UPD, tr("Cập nhật phiên bản mới", "Upload a new version")); ly += 3; }
            if (canDelItem()) { add(B_BTN, 26, A_DEL, tr("Xóa mục này", "Delete this item")); ly += 3; }
            if (canBanU()) { add(B_BTN, 26, A_BAN, tr("Cấm người đăng", "Ban the poster")); ly += 3; }
            if (videoUrl.length() > 0) { add(B_BTN, 26, A_VIDEO, tr("Xem video hướng dẫn", "Watch the guide video")); ly += 3; }
            if (shotUrls.size() > 0) { add(B_H, fb.getHeight() + 14, 0, tr("Ảnh chụp màn hình", "Screenshots")); add(B_STRIP, 98, 0, null); }
            section(tr("Giới thiệu", "About"), text, 1); section(tr("Chức năng cụ thể", "Features"), feat, 2); section(tr("Cách cài đặt / sử dụng", "How to install / use"), how, 3);
            if (logs.size() > 0) {
                add(B_H, fb.getHeight() + 14, 0, tr("Có gì mới", "What is new"));
                for (int i = 0; i < logs.size() && i < 4; i++) { String[] l = (String[]) logs.elementAt(i); String t = (l[0].length() > 0 ? "v" + l[0] + "  " : "") + dateStr(lnum(l[1])) + "\n" + (l[2].length() > 300 ? l[2].substring(0, 300) + "..." : l[2]); Vector ls = wrapLines(fs, t, w - 24); Blk b = add(B_TXT, ls.size() * (fs.getHeight() + 1) + 8, 0, null); b.ls = ls; }
            }
            add(B_H, fb.getHeight() + 14, 0, tr("Đánh giá và bình luận", "Ratings and comments") + (e.rc > 0 ? "  " + avgStr(e.avg) + " (" + e.rc + ")" : ""));
            add(B_BTN, 28, A_WRITE, tr("Viết bình luận / chấm sao", "Write a comment / rate")); ly += 4;
            if (revs.size() == 0) { Blk b = add(B_TXT, fs.getHeight() + 10, 0, null); b.ls = new Vector(); b.ls.addElement(tr("Chưa có bình luận nào.", "No comments yet.")); }
            for (int i = 0; i < revs.size(); i++) {
                Rv r = (Rv) revs.elementAt(i); Vector ls = wrapLines(fs, r.text.length() > 0 ? r.text : " ", w - 56);
                add(B_REV, fb.getHeight() + fs.getHeight() + 10 + ls.size() * (fs.getHeight() + 1) + 6, i, null).ls = ls;
                for (int k = 0; k < r.reps.size(); k++) { String[] p = (String[]) r.reps.elementAt(k); Vector pl = wrapLines(fs, p[3], w - 72); Blk b = add(B_REP, fs.getHeight() + 6 + pl.size() * (fs.getHeight() + 1) + 4, i * 100 + k, null); b.ls = pl; }
            }
            if (revCursor.length() > 0) add(B_LINK, 26, A_MORE * 100, tr("Xem thêm bình luận", "More comments"));
            if (related.size() > 0) {
                add(B_H, fb.getHeight() + 14, 0, tr("Có thể bạn cũng thích", "You might also like"));
                if (photo()) add(B_STRIP, 80, 1, null); else for (int i = 0; i < related.size(); i++) add(B_REL, 38, i, null);
            }
            if (token.length() > 0 && e.uid.length() > 0 && !e.uid.equals(uid)) add(B_LINK, 26, A_RPT * 100, tr("Báo cáo vi phạm", "Report"));
            ly += 10; total = ly; lay = true;
            if (fi >= foc.size()) fi = Math.max(0, foc.size() - 1);
        }
        void fixScroll() {
            int view = h - 22 - 36; int max = Math.max(0, total - view); if (fi < foc.size() && fi >= 0 && !photo() || fi >= 0 && fi < foc.size()) { Blk b = (Blk) foc.elementAt(fi); if (b.y < scroll) scroll = b.y - 4; if (b.y + b.h > scroll + view) scroll = b.y + b.h - view + 4; }
            if (scroll > max) scroll = max; if (scroll < 0) scroll = 0;
        }
        // ---- ve ----
        protected void paint(Graphics g) {
            if (!lay) { try { layout(); } catch (Throwable t) { msg = "layout: " + t; } }
            w = getWidth(); h = getHeight(); fixScroll();
            g.setColor(BG); g.fillRect(0, 0, w, h);
            Font fs = fS(), fb = fB(), fm = fM(); int top = 36, view = h - 22 - top; g.setClip(0, top, w, view);
            Blk fcs = fi < foc.size() ? (Blk) foc.elementAt(fi) : null;
            for (int i = 0; i < blks.size(); i++) {
                Blk b = (Blk) blks.elementAt(i); int y = top + b.y - scroll;
                if (y + b.h < top || y > top + view) continue;
                boolean f = b == fcs;
                try { drawBlk(g, b, y, f, fs, fb, fm); } catch (Throwable t) { g.setClip(0, top, w, view); }
            }
            g.setClip(0, 0, w, h);
            if (msg.length() > 0) { g.setColor(0xB71C1C); g.fillRect(0, h - 22 - 18, w, 18); g.setColor(0xFFFFFF); g.setFont(fs); g.drawString(clip(msg, fs, w - 8), 4, h - 22 - 16, Graphics.TOP | Graphics.LEFT); }
            gradient(g, 0, 0, w, 36, H1, H2); g.setColor(0xFFFFFF); g.setFont(fm); g.fillTriangle(12, 18, 20, 11, 20, 25); g.drawString(clip(e.title, fm, w - 44), 30, 18 - fm.getHeight() / 2, Graphics.TOP | Graphics.LEFT);
            String left = fcs == null ? null : fcs.type == B_BTN ? tr("Chọn", "Select") : tr("Mở", "Open");
            softkeys(g, w, h, busy ? null : left, tr("Quay lại", "Back"));
        }
        void drawBlk(Graphics g, Blk b, int y, boolean f, Font fs, Font fb, Font fm) {
            int t = b.type;
            if (t == B_HEAD) {
                if (e.iconImg != null) g.drawImage(e.iconImg, 12 + 28, y + 36, Graphics.VCENTER | Graphics.HCENTER); else tile(g, 12, y + 8, 56, e);
                g.setFont(fm); g.setColor(TXT); g.drawString(clip(e.title, fm, w - 90), 78, y + 4, Graphics.TOP | Graphics.LEFT);
                g.setFont(fs); g.setColor(ACC2); int yy = y + 6 + fm.getHeight();
                g.drawString(clip((e.rc > 0 ? "* " + avgStr(e.avg) + " (" + e.rc + ")   " : tr("Chưa có đánh giá   ", "No ratings   ")) + (e.ver.length() > 0 ? "v" + e.ver : ""), fs, w - 90), 78, yy, Graphics.TOP | Graphics.LEFT);
                g.setColor(SUB); yy += fs.getHeight() + 1; g.drawString(clip(e.ext.toUpperCase() + " " + fmtSize(e.kb) + (e.kind.length() > 0 ? " · " + kindLabel(e.kind) : ""), fs, w - 90), 78, yy, Graphics.TOP | Graphics.LEFT);
                yy += fs.getHeight() + 1; String cl = cpLabel(e.cp); if (cl.length() > 0 || e.res.length() > 0) g.drawString(clip((cl.length() > 0 ? cl : "") + (e.res.length() > 0 && !e.res.equals("any") ? "  " + e.res : ""), fs, w - 90), 78, yy, Graphics.TOP | Graphics.LEFT);
            } else if (t == B_PIC) {
                g.setColor(0x000000); g.fillRect(4, y, w - 8, b.h - 4);
                if (pic != null) g.drawImage(pic, w / 2, y + (b.h - 4) / 2, Graphics.VCENTER | Graphics.HCENTER);
                else { g.setColor(0xFFFFFF); g.setFont(fs); g.drawString(tr("Đang tải ảnh...", "Loading photo..."), w / 2, y + b.h / 2 - 8, Graphics.TOP | Graphics.HCENTER); }
                if (f) { g.setColor(ACC); g.drawRect(4, y, w - 9, b.h - 5); g.drawRect(5, y + 1, w - 11, b.h - 7); }
            } else if (t == B_AUTH) {
                if (f) { g.setColor(SEL); g.fillRect(0, y, w, b.h); g.setColor(ACC); g.fillRect(0, y, 3, b.h); }
                avatar(g, 25, y + 15, 13, e.avImg, e.by); g.setFont(fs); g.setColor(SUB); g.drawString(clip(tr("Đăng bởi ", "By ") + e.by + "  ·  " + tr("xem hồ sơ", "profile"), fs, w - 56), 44, y + 15 - fs.getHeight() / 2, Graphics.TOP | Graphics.LEFT);
            } else if (t == B_BTN) {
                boolean primary = b.n == A_GET, danger = b.n == A_DEL || b.n == A_BAN;
                g.setColor(danger ? 0xD64545 : primary ? ACC : CARD); g.fillRoundRect(12, y, w - 24, b.h, 14, 14);
                if (!primary && !danger) { g.setColor(f ? ACC : DIV); g.drawRoundRect(12, y, w - 24, b.h, 14, 14); } else if (f) { g.setColor(0xFFFFFF); g.drawRoundRect(12, y, w - 24, b.h, 14, 14); g.drawRoundRect(13, y + 1, w - 26, b.h - 2, 12, 12); }
                g.setColor(danger || primary ? 0xFFFFFF : TXT); g.setFont(primary ? fb : fs); g.drawString(b.s, w / 2, y + (b.h - fb.getHeight()) / 2, Graphics.TOP | Graphics.HCENTER);
            } else if (t == B_H) {
                g.setColor(ACC); g.fillRect(12, y + 8, 3, fb.getHeight() + 2); g.setFont(fb); g.setColor(TXT); g.drawString(clip(b.s, fb, w - 36), 20, y + 8, Graphics.TOP | Graphics.LEFT);
            } else if (t == B_TXT) {
                g.setFont(fs); g.setColor(TXT); for (int i = 0; i < b.ls.size(); i++) Emo.drawG(g, (String) b.ls.elementAt(i), 12, y + 3 + i * (fs.getHeight() + 1));
            } else if (t == B_LINK) {
                if (f) { g.setColor(SEL); g.fillRect(0, y, w, b.h); g.setColor(ACC); g.fillRect(0, y, 3, b.h); }
                g.setFont(fb); g.setColor(ACC); g.drawString(b.s, 14, y + (b.h - fb.getHeight()) / 2, Graphics.TOP | Graphics.LEFT);
            } else if (t == B_STRIP) {
                Vector imgs = b.n == 1 ? relImgs : shotImgs; int n = imgs.size(); int sel0 = b.n == 1 ? ri : si; int x = 10 - stripOff(b.n, imgs);
                g.setClip(0, Math.max(36, y), w, Math.min(b.h, h - 22 - Math.max(36, y)));
                for (int i = 0; i < n; i++) {
                    Image im = (Image) imgs.elementAt(i); int iw = im != null ? im.getWidth() : 70; int ih = b.n == 1 ? 72 : 90;
                    g.setColor(CARD); g.fillRect(x, y + 4, iw, ih);
                    if (im != null) g.drawImage(im, x, y + 4, Graphics.TOP | Graphics.LEFT);
                    if (f && i == sel0) { g.setColor(ACC); g.drawRect(x - 1, y + 3, iw + 1, ih + 1); g.drawRect(x - 2, y + 2, iw + 3, ih + 3); }
                    x += iw + 6;
                }
                g.setClip(0, 36, w, h - 22 - 36);
            } else if (t == B_REL) {
                Entry r = (Entry) related.elementAt(b.n);
                if (f) { g.setColor(SEL); g.fillRect(0, y, w, b.h); g.setColor(ACC); g.fillRect(0, y, 3, b.h); }
                Image im = b.n < relImgs.size() ? (Image) relImgs.elementAt(b.n) : null;
                if (im != null) g.drawImage(im, 10 + 15, y + b.h / 2, Graphics.VCENTER | Graphics.HCENTER); else tile(g, 10, y + 4, 30, r);
                g.setFont(fb); g.setColor(TXT); g.drawString(clip(r.title, fb, w - 56), 48, y + 4, Graphics.TOP | Graphics.LEFT);
                g.setFont(fs); g.setColor(SUB); g.drawString(clip(r.ext.toUpperCase() + " " + fmtSize(r.kb) + (r.rc > 0 ? "  * " + avgStr(r.avg) : ""), fs, w - 56), 48, y + 5 + fb.getHeight(), Graphics.TOP | Graphics.LEFT);
            } else if (t == B_REV) {
                Rv r = (Rv) revs.elementAt(b.n);
                if (f) { g.setColor(SEL); g.fillRect(0, y, w, b.h); g.setColor(ACC); g.fillRect(0, y, 3, b.h); }
                avatar(g, 24, y + 20, 13, r.img, r.name);
                g.setFont(fb); g.setColor(TXT); g.drawString(clip(r.name, fb, w - 150), 44, y + 4, Graphics.TOP | Graphics.LEFT);
                g.setFont(fs); g.setColor(ACC2); g.drawString(r.stars > 0 ? stars(r.stars * 10) : "", w - 10, y + 4, Graphics.TOP | Graphics.RIGHT);
                g.setColor(SUB); g.drawString(dateStr(r.ts), 44, y + 5 + fb.getHeight(), Graphics.TOP | Graphics.LEFT);
                g.setColor(TXT); int ty = y + 8 + fb.getHeight() + fs.getHeight(); for (int i = 0; i < b.ls.size(); i++) Emo.drawG(g, (String) b.ls.elementAt(i), 44, ty + i * (fs.getHeight() + 1));
            } else if (t == B_REP) {
                int ri2 = b.n / 100, rk = b.n % 100; Rv r = (Rv) revs.elementAt(ri2); String[] p = (String[]) r.reps.elementAt(rk);
                g.setColor(DIV); g.fillRect(54, y, 2, b.h - 2); g.setFont(fs); g.setColor(ACC); g.drawString(clip(p[1] + "  " + dateStr(lnum(p[2])), fs, w - 76), 62, y + 2, Graphics.TOP | Graphics.LEFT);
                g.setColor(TXT); for (int i = 0; i < b.ls.size(); i++) Emo.drawG(g, (String) b.ls.elementAt(i), 62, y + 4 + fs.getHeight() + i * (fs.getHeight() + 1));
            }
        }
        int stripOff(int which, Vector imgs) {
            int sel0 = which == 1 ? ri : si, x = 0;
            for (int i = 0; i < imgs.size() && i <= sel0; i++) { Image im = (Image) imgs.elementAt(i); int iw = im != null ? im.getWidth() : 70; if (i == sel0) { int end = x + iw + 20; return Math.max(0, end - w); } x += iw + 6; }
            return 0;
        }
        // ---- hanh dong ----
        void refresh() { lay = false; repaint(); }
        void reopen() { m.display.setCurrent(this); refresh(); }
        void activate() {
            if (fi >= foc.size() || fi < 0) return; Blk b = (Blk) foc.elementAt(fi); int t = b.type;
            if (t == B_BTN) { int a = b.n; if (a == A_GET) get(); else if (a == A_LIKE) doLike(); else if (a == A_SUB) doSub(); else if (a == A_DL) dl(); else if (a == A_SHARE) share(); else if (a == A_AI) askAi(); else if (a == A_UPD) m.openUpload(e); else if (a == A_DEL) confirm(tr("Xóa mục này?", "Delete this item?"), 1); else if (a == A_BAN) confirm(tr("Cấm người đăng này?", "Ban this poster?"), 2); else if (a == A_VIDEO) playGuide(); else if (a == A_WRITE) write(); }
            else if (t == B_PIC) m.display.setCurrent(new PhotoCanvas(m, e.file, e.title, new Runnable() { public void run() { reopen(); }}));
            else if (t == B_AUTH) m.display.setCurrent(new ProfileCanvas(m, e.uid, new Runnable() { public void run() { reopen(); }}));
            else if (t == B_STRIP) {
                if (b.n == 1) { if (ri < related.size()) { Entry r = (Entry) related.elementAt(ri); m.display.setCurrent(new DetailCanvas(m, r, new Runnable() { public void run() { reopen(); }})); } }
                else if (si < shotUrls.size()) m.display.setCurrent(new PhotoCanvas(m, (String) shotUrls.elementAt(si), e.title, new Runnable() { public void run() { reopen(); }}));
            }
            else if (t == B_REL) { Entry r = (Entry) related.elementAt(b.n); m.display.setCurrent(new DetailCanvas(m, r, new Runnable() { public void run() { reopen(); }})); }
            else if (t == B_REV) revMenu(b.n);
            else if (t == B_LINK) {
                int a = b.n / 100;
                if (a == A_RPT) m.report("item", e.id, e.uid, e.title, DetailCanvas.this);
                else if (a == A_MORE) { new Thread(new Runnable() { public void run() { loadRevs(true); }}).start(); }
                else { int id = b.n % 100; String body = id == 1 ? text : id == 2 ? feat : how; String hd = id == 1 ? tr("Giới thiệu", "About") : id == 2 ? tr("Chức năng cụ thể", "Features") : tr("Cách cài đặt / sử dụng", "How to install / use"); m.display.setCurrent(new ReadCanvas(m, hd, body, new Runnable() { public void run() { reopen(); }})); }
            }
        }
        void confirm(String q, final int kind) {
            m.display.setCurrent(new ChooseCanvas(m, q, new String[] {tr("Có", "Yes"), tr("Không", "No")}, 1, new Pick() { public void on(int i) { if (i == 0) { if (kind == 1) doDelete(); else doBan(); } else reopen(); }}, new Runnable() { public void run() { reopen(); }}));
        }
        void doDelete() {
            final StatusCanvas sc = new StatusCanvas(m, tr("Xóa", "Delete")); sc.msg = tr("Đang xóa...", "Deleting..."); m.display.setCurrent(sc);
            new Thread(new Runnable() { public void run() {
                try {
                    String r = post("/api/delete?cat=" + enc(e.cat) + "&id=" + enc(e.id), new byte[0], "application/octet-stream", true);
                    if (r.startsWith("ok")) { main.reloadAll(); main.toast(tr("Đã xóa", "Deleted")); showMain(); return; }
                    sc.msg = upMsg(r.trim());
                } catch (Throwable x) { sc.msg = lost(); }
                sc.busy = false; sc.leftLabel = null; sc.rightLabel = tr("Quay lại", "Back"); sc.onRight = new Runnable() { public void run() { reopen(); }}; sc.repaint();
            }}).start();
        }
        void doBan() {
            final StatusCanvas sc = new StatusCanvas(m, tr("Cấm", "Ban")); sc.msg = tr("Đang xử lý...", "Working..."); m.display.setCurrent(sc);
            new Thread(new Runnable() { public void run() {
                try { String r = post("/api/ban?uid=" + enc(e.uid), new byte[0], "application/octet-stream", true); sc.msg = r.startsWith("ok") ? tr("Đã cấm người đăng này.", "Poster banned.") : upMsg(r.trim()); } catch (Throwable x) { sc.msg = lost(); }
                sc.busy = false; sc.rightLabel = tr("Quay lại", "Back"); sc.onRight = new Runnable() { public void run() { reopen(); }}; sc.repaint();
            }}).start();
        }
        void get() {
            if (photo()) { m.display.setCurrent(new PhotoCanvas(m, e.file, e.title, new Runnable() { public void run() { reopen(); }})); return; }
            if (media()) { MediaCanvas mc = new MediaCanvas(m, e.file, e.title, e.ext, e.cat.equals("videos"), new Runnable() { public void run() { reopen(); }}); mc.onDl = new Runnable() { public void run() { dl(); }}; m.display.setCurrent(mc); return; }
            dl();
        }
        void doLike() {
            if (token.length() == 0) { m.showAuth(false); return; }
            new Thread(new Runnable() { public void run() {
                try { String r = post("/api/like?id=" + enc(e.id), new byte[0], "application/octet-stream", true); String[] f = split(r.trim(), '|'); if (f[0].equals("ok") && f.length > 2) { liked = f[1].equals("1"); likes = num(f[2]); } else msg = upMsg(r.trim()); } catch (Throwable x) { msg = lost(); }
                refresh();
            }}).start();
        }
        void doSub() {
            if (token.length() == 0) { m.showAuth(false); return; }
            if (e.uid.length() == 0 || e.uid.equals(uid)) return;
            new Thread(new Runnable() { public void run() {
                try { String r = post((subbed ? "/api/unfollow" : "/api/follow") + "?uid=" + enc(e.uid), new byte[0], "application/octet-stream", true); if (r.startsWith("ok")) subbed = !subbed; else msg = upMsg(r.trim()); } catch (Throwable x) { msg = lost(); }
                refresh();
            }}).start();
        }
        void dl() {
            final Vector roots = new Vector();
            try { Enumeration en = FileSystemRegistry.listRoots(); while (en.hasMoreElements()) roots.addElement(en.nextElement()); } catch (Throwable t) {}
            if (roots.size() == 0) { msg = tr("Không thấy bộ nhớ để lưu", "No storage found"); refresh(); return; }
            String[] it = new String[roots.size()]; int mark = -1;
            for (int i = 0; i < it.length; i++) { String r = (String) roots.elementAt(i); it[i] = rootLabel(r) + (r.toLowerCase().startsWith("c") ? "  → MsvdownloadC" : "  → Msvdownload" + (r.length() > 0 ? r.substring(0, 1).toUpperCase() : "E")); if (r.equals(drive)) mark = i; }
            m.display.setCurrent(new ChooseCanvas(m, tr("Lưu vào đâu?", "Save where?"), it, mark, new Pick() { public void on(int i) { drive = (String) roots.elementAt(i); m.saveCfg(); download(drive); }}, new Runnable() { public void run() { reopen(); }}));
        }
        void download(final String root) {
            final StatusCanvas sc = new StatusCanvas(m, e.title); sc.msg = tr("Đang tải về...", "Downloading..."); sc.leftLabel = null; sc.rightLabel = null; prog = sc; m.display.setCurrent(sc);
            new Thread(new Runnable() { public void run() {
                try {
                    String saved = downloadTo(e.file, root, sanitize(e.title) + "." + e.ext);
                    sc.msg = tr("Đã lưu: ", "Saved: ") + saved.substring(8) + tr("\nMở File manager, vào thư mục này để cài đặt.", "\nOpen File manager and select the file to install."); m.addHist(e.title + " (" + e.ext + ")");
                } catch (Throwable x) { sc.msg = x instanceof FileFail ? tr("Không ghi được vào bộ nhớ: ", "Cannot write: ") + x.getMessage() : lost(); }
                prog = null; sc.busy = false; sc.rightLabel = tr("Quay lại", "Back"); sc.onRight = new Runnable() { public void run() { reopen(); }}; sc.repaint();
            }}).start();
        }
        void playGuide() {
            String u = videoUrl; String ex = "mp4"; if (u.startsWith("att/")) { ex = extOf(u); u = "http://" + HOST + "/f/" + u; }
            else if (!u.startsWith("http")) u = "http://" + u;
            else { String l = u.toLowerCase(); if (l.indexOf(".3gp") > 0) ex = "3gp"; }
            m.display.setCurrent(new MediaCanvas(m, u, e.title, ex, true, new Runnable() { public void run() { reopen(); }}));
        }
        void share() {
            if (token.length() == 0) { m.showAuth(false); return; }
            final RowsCanvas rc = new RowsCanvas(m, tr("Gửi cho ai?", "Send to whom?"), true, null, new Runnable() { public void run() { reopen(); }});
            rc.cb = new RowPick() { public void on(String[] row) {
                final String to = row[0]; if (to.equals("_find")) { findPeople(new RowPick() { public void on(String[] r2) { sendShare(r2[0]); }}, new Runnable() { public void run() { reopen(); }}); return; } sendShare(to); }};
            m.display.setCurrent(rc);
            new Thread(new Runnable() { public void run() {
                Vector rows = new Vector();
                try { Vector v = m.fetchInbox(); for (int i = 0; i < v.size(); i++) { Entry x = (Entry) v.elementAt(i); if (x.id.equals("msvai") || x.id.equals("_new") || x.id.equals("_grp")) continue; rows.addElement(new String[] {x.id, x.title, x.id.equals("_find") ? x.desc : "", x.avUrl}); } } catch (Throwable t) { }
                rc.setRows(rows);
            }}).start();
        }
        void sendShare(final String to) {
            final StatusCanvas sc = new StatusCanvas(m, tr("Chia sẻ", "Share")); sc.msg = tr("Đang gửi...", "Sending..."); m.display.setCurrent(sc);
            new Thread(new Runnable() { public void run() {
                try { String r = sendRaw(to, "[MSV store] " + e.title + " (" + e.ext + ", " + fmtSize(e.kb) + ")\n" + e.file, ""); sc.msg = r.startsWith("ok") ? tr("Đã gửi!", "Sent!") : upMsg(r); } catch (Throwable x) { sc.msg = lost(); }
                sc.busy = false; sc.rightLabel = tr("Quay lại", "Back"); sc.onRight = new Runnable() { public void run() { reopen(); }}; sc.repaint();
            }}).start();
        }
        void askAi() { final String q = tr("Giải thích giúp mình về \"", "Please explain \"") + e.title + tr("\": dùng để làm gì và có an toàn không?", "\": what is it for, and is it safe?"); if (token.length() == 0) { m.showAuth(false); return; } m.display.setCurrent(new ChatCanvas(m, "msvai", "MSVAi", "", q, new Runnable() { public void run() { reopen(); }})); }
        void write() {
            if (token.length() == 0) { m.showAuth(false); return; }
            String[] it = {"5 " + tr("sao", "stars"), "4 " + tr("sao", "stars"), "3 " + tr("sao", "stars"), "2 " + tr("sao", "stars"), "1 " + tr("sao", "star"), tr("Chỉ bình luận (không chấm sao)", "Comment only (no stars)")};
            m.display.setCurrent(new ChooseCanvas(m, tr("Bạn chấm mấy sao?", "Your rating"), it, 0, new Pick() { public void on(int i) {
                final int st = i == 5 ? 0 : 5 - i;
                m.showBox2(tr("Bình luận (gõ @MSVAi để hỏi AI)", "Comment (type @MSVAi to ask the AI)"), "", 1500, TextField.ANY, new TextDone() { public void done(String s) { postReview(st, s.trim()); }}, DetailCanvas.this);
            }}, new Runnable() { public void run() { reopen(); }}));
        }
        void postReview(final int st, final String txt) {
            final StatusCanvas sc = new StatusCanvas(m, tr("Gửi bình luận", "Posting")); sc.msg = tr("Đang gửi...", "Sending..."); m.display.setCurrent(sc);
            new Thread(new Runnable() { public void run() {
                try { String r = postForm("/api/review", "id=" + enc(e.id) + "&stars=" + st + "&text=" + enc(txt));
                    if (r.startsWith("ok")) { String[] f = split(r, '|'); if (f.length >= 3) { e.avg = num(f[1]); e.rc = num(f[2]); } loadRevs(false); reopen(); return; }
                    sc.msg = upMsg(r); } catch (Throwable x) { sc.msg = lost(); }
                sc.busy = false; sc.rightLabel = tr("Quay lại", "Back"); sc.onRight = new Runnable() { public void run() { reopen(); }}; sc.repaint();
            }}).start();
        }
        void revMenu(final int idx) {
            final Rv r = (Rv) revs.elementAt(idx); boolean mine = r.uid.equals(uid) && token.length() > 0;
            Vector it = new Vector(); it.addElement(tr("Trả lời", "Reply")); it.addElement(tr("Xem hồ sơ người này", "View profile")); if (mine) it.addElement(tr("Sửa bình luận của tôi", "Edit my comment")); if (mine || admin) it.addElement(tr("Xóa bình luận", "Delete comment"));
            String[] a = new String[it.size()]; it.copyInto(a); final boolean mineF = mine;
            m.display.setCurrent(new ChooseCanvas(m, r.name, a, -1, new Pick() { public void on(int i) {
                if (i == 0) { if (token.length() == 0) { m.showAuth(false); return; } m.showBox2(tr("Trả lời ", "Reply to ") + r.name, "", 1500, TextField.ANY, new TextDone() { public void done(String s) { sendReply(r.uid, s.trim()); }}, DetailCanvas.this); }
                else if (i == 1) m.display.setCurrent(new ProfileCanvas(m, r.uid, new Runnable() { public void run() { reopen(); }}));
                else if (i == 2 && mineF) write();
                else deleteRev(r.uid);
            }}, new Runnable() { public void run() { reopen(); }}));
        }
        void sendReply(final String ruid, final String txt) {
            if (txt.length() == 0) { reopen(); return; }
            final StatusCanvas sc = new StatusCanvas(m, tr("Trả lời", "Reply")); sc.msg = tr("Đang gửi...", "Sending..."); m.display.setCurrent(sc);
            new Thread(new Runnable() { public void run() {
                try { String r = postForm("/api/reply", "id=" + enc(e.id) + "&ruid=" + enc(ruid) + "&text=" + enc(txt)); if (r.startsWith("ok")) { loadRevs(false); reopen(); return; } sc.msg = upMsg(r); } catch (Throwable x) { sc.msg = lost(); }
                sc.busy = false; sc.rightLabel = tr("Quay lại", "Back"); sc.onRight = new Runnable() { public void run() { reopen(); }}; sc.repaint();
            }}).start();
        }
        void deleteRev(final String ruid) {
            new Thread(new Runnable() { public void run() {
                try { post("/api/review/del?id=" + enc(e.id) + "&uid=" + enc(ruid), new byte[0], "application/octet-stream", true); loadRevs(false); } catch (Throwable x) { msg = lost(); }
                reopen();
            }}).start();
        }
        // ---- phim ----
        protected void keyPressed(int k) { key(k); }
        protected void keyRepeated(int k) { key(k); }
        void key(int k) {
            int ga = 0; try { ga = getGameAction(k); } catch (Exception x) {}
            if (k == -7 || k == -22 || k == -8) { prog = null; back.run(); return; }
            if (rich()) {
                if (k == KEY_NUM1) { dl(); return; }
                if (k == KEY_NUM3) { if (e.uid.length() > 0) m.display.setCurrent(new ProfileCanvas(m, e.uid, new Runnable() { public void run() { reopen(); }})); return; }
                if (k == KEY_NUM5) { doLike(); return; }
                if (k == KEY_NUM7) { doSub(); return; }
                if (k == KEY_NUM9) { share(); return; }
                if (k == KEY_NUM0) { lay = false; new Thread(DetailCanvas.this).start(); repaint(); return; }
            }
            if (k == -6 || k == -21 || ga == FIRE || k == KEY_NUM5 || k == -5) { activate(); return; }
            Blk b = fi < foc.size() ? (Blk) foc.elementAt(fi) : null;
            boolean down = ga == DOWN || k == KEY_NUM8 || k == -2, up = ga == UP || k == KEY_NUM2 || k == -1, left = ga == LEFT || k == KEY_NUM4 || k == -3, right = ga == RIGHT || k == KEY_NUM6 || k == -4;
            if (b != null && b.type == B_STRIP && (left || right)) { if (b.n == 1) { ri = Math.max(0, Math.min(related.size() - 1, ri + (right ? 1 : -1))); } else { si = Math.max(0, Math.min(shotUrls.size() - 1, si + (right ? 1 : -1))); } repaint(); return; }
            if (down) { if (fi < foc.size() - 1) fi++; else scroll += 30; }
            else if (up) { if (fi > 0) fi--; else scroll = Math.max(0, scroll - 30); }
            repaint();
        }
        protected void pointerPressed(int x, int y) { py = y; base = scroll; drag = false; }
        protected void pointerDragged(int x, int y) { if (Math.abs(y - py) > 6) drag = true; if (drag) { scroll = Math.max(0, Math.min(base + (py - y), Math.max(0, total - (h - 58)))); repaint(); } }
        protected void pointerReleased(int x, int y) {
            if (drag) return;
            if (y > h - 22) { if (x < w / 2) activate(); else { prog = null; back.run(); } return; }
            if (y < 36) { prog = null; back.run(); return; }
            int yy = y - 36 + scroll;
            for (int i = 0; i < foc.size(); i++) { Blk b = (Blk) foc.elementAt(i); if (yy >= b.y && yy < b.y + b.h) { fi = i; if (b.type == B_STRIP) { Vector im = b.n == 1 ? relImgs : shotImgs; int xx = x + stripOff(b.n, im) - 10 + stripOff(b.n, im) * 0, cx = 10; int sel0 = 0; for (int k = 0; k < im.size(); k++) { Image g0 = (Image) im.elementAt(k); int iw = g0 != null ? g0.getWidth() : 70; if (x + stripOff(b.n, im) >= cx && x + stripOff(b.n, im) < cx + iw) { sel0 = k; break; } cx += iw + 6; } if (b.n == 1) ri = sel0; else si = sel0; } repaint(); activate(); return; } }
        }
    }
    // ================= tim nguoi (tai khoan) =================
    void findPeople(final RowPick cb, final Runnable back) {
        final RowsCanvas rc = new RowsCanvas(this, tr("Tìm người", "Find people"), true, cb, back);
        rc.empty = tr("Không thấy ai. Bấm Tìm để nhập tên.", "Nobody found. Press Search to type a name.");
        rc.extraLabel = tr("Tìm", "Search");
        final String[] q = {""};
        final Runnable load = new Runnable() { public void run() {
            rc.busy = true; rc.repaint();
            new Thread(new Runnable() { public void run() {
                Vector rows = new Vector();
                try {
                    String[] ln = split(str(getApi("/api/users?q=" + enc(q[0]))), '\n');
                    for (int i = 1; i < ln.length; i++) { String[] f = split(ln[i].trim(), '|'); if (f.length >= 2 && f[0].length() > 0 && !f[0].equals(uid)) rows.addElement(new String[] {f[0], f[1], "", f.length > 2 ? f[2] : ""}); }
                } catch (Throwable t) { rc.empty = lost(); }
                rc.setRows(rows);
            }}).start();
        }};
        rc.extra = new Runnable() { public void run() { showBox2(tr("Tên cần tìm", "Name to search"), q[0], 30, TextField.ANY, new TextDone() { public void done(String s) { q[0] = s.trim(); display.setCurrent(rc); load.run(); }}, rc); }};
        display.setCurrent(rc); load.run();
    }
    void openProfile(String u, Runnable back) { display.setCurrent(new ProfileCanvas(this, u, back)); }
    void openChat(String u, String name, String av, Runnable back) {
        if (token.length() == 0) { showAuth(false); return; }
        display.setCurrent(new ChatCanvas(this, u, name, av, "", back));
    }

    // ================= ho so nguoi dung =================
    class ProfileCanvas extends FormCanvas {
        String puid, pname = "", pbio = "", pav = ""; int nFol, nFing, nItems; boolean iFol, folMe, loaded, mine; Image avImg; int[] ids = new int[16]; int fst; Runnable back0;
        ProfileCanvas(StoreMIDlet m, String puid, Runnable back) {
            super(m, tr("Hồ sơ", "Profile"), null, back); this.puid = puid; this.back0 = back; mine = puid.equals(uid) && token.length() > 0;
            act = new RowAct() { public void on(int i) { doAct(ids[i]); }};
            new Thread(new Runnable() { public void run() { load(); }}).start();
        }
        int headH() { return 84; }
        void paintHead(Graphics g, int y) {
            int w = getWidth(); g.setColor(CARD); g.fillRect(0, y, w, 84); g.setColor(DIV); g.drawLine(0, y + 83, w, y + 83);
            avatar(g, 36, y + 40, 26, mine && myAvatar != null ? myAvatar : avImg, pname.length() > 0 ? pname : "?");
            g.setFont(fM()); g.setColor(TXT); g.drawString(clip(pname.length() > 0 ? pname : "...", fM(), w - 90), 72, y + 12, Graphics.TOP | Graphics.LEFT);
            g.setFont(fS()); g.setColor(SUB);
            if (loaded) g.drawString(clip(nFol + " " + tr("người theo dõi", "followers") + " · " + nFing + " " + tr("đang theo dõi", "following"), fS(), w - 80), 72, y + 14 + fM().getHeight(), Graphics.TOP | Graphics.LEFT);
            if (loaded) g.drawString(clip(nItems + " " + tr("bài đăng", "posts") + (folMe && !mine ? " · " + tr("theo dõi bạn", "follows you") : ""), fS(), w - 80), 72, y + 16 + fM().getHeight() + fS().getHeight(), Graphics.TOP | Graphics.LEFT);
        }
        void load() {
            try {
                String[] f = split(str(getApi("/api/user?uid=" + enc(puid), true)).trim(), '|');
                if (f.length >= 9 && f[0].equals("ok")) { pname = f[2]; pav = f[3]; nFol = num(f[4]); nFing = num(f[5]); nItems = num(f[6]); iFol = f[7].equals("1"); folMe = f[8].equals("1"); pbio = f.length > 9 ? unNl(f[9]) : ""; fst = f.length > 10 ? num(f[10]) : 0; loaded = true; }
                else msg = lost();
            } catch (Throwable t) { msg = lost(); }
            build(); repaint();
            if (pav.length() > 0) { try { avImg = avFrom(getUrl(pav), 52); repaint(); } catch (Throwable t) {} }
        }
        void add2(int id, String l, String v) { ids[lab.size()] = id; row(l, v); }
        void build() {
            clear();
            if (pbio.length() > 0) add2(0, tr("Giới thiệu", "About"), pbio);
            if (!puid.equals("msvai")) add2(1, tr("Bài đã đăng", "Posts"), nItems + "");
            add2(2, tr("Người theo dõi", "Followers"), nFol + ""); add2(3, tr("Đang theo dõi", "Following"), nFing + "");
            if (mine) { add2(4, tr("Đổi ảnh đại diện", "Change avatar"), ""); add2(5, tr("Sửa tên / giới thiệu", "Edit name / bio"), ""); add2(11, tr("Bạn bè", "Friends"), ""); add2(12, tr("Lời mời kết bạn", "Friend requests"), ""); add2(13, tr("Danh sách chặn", "Blocked list"), ""); }
            else { if (!puid.equals("msvai") && fst != 5) add2(9, fst == 1 ? tr("Hủy kết bạn", "Unfriend") : fst == 2 ? tr("Đã gửi lời mời (bấm để hủy)", "Request sent (tap to cancel)") : fst == 3 ? tr("Chấp nhận kết bạn", "Accept friend request") : fst == 4 ? tr("Bỏ chặn", "Unblock") : tr("Kết bạn", "Add friend"), ""); if (!puid.equals("msvai")) add2(6, iFol ? tr("Bỏ theo dõi", "Unfollow") : tr("Theo dõi", "Follow"), ""); add2(7, tr("Nhắn tin", "Send a message"), ""); if (!puid.equals("msvai")) { if (fst != 4) add2(10, tr("Chặn người dùng", "Block user"), ""); add2(8, tr("Báo cáo người dùng", "Report user"), ""); } }
            sel = 0;
        }
        void again() { m.display.setCurrent(this); repaint(); }
        void doAct(int id) {
            if (id == 0) m.display.setCurrent(new ReadCanvas(m, pname, pbio, new Runnable() { public void run() { again(); }}));
            else if (id == 1) posts();
            else if (id == 2) people("followers"); else if (id == 3) people("following");
            else if (id == 4) pickAv();
            else if (id == 5) editBio();
            else if (id == 6) toggleFollow();
            else if (id == 9) friendAct();
            else if (id == 10) blockAsk();
            else if (id == 11) friendList("friends"); else if (id == 12) friendList("requests"); else if (id == 13) friendList("blocked");
            else if (id == 8) m.report("user", puid, puid, pname, this);
            else if (id == 7) m.openChat(puid, pname, pav, new Runnable() { public void run() { again(); }});
        }
        void posts() {
            final RowsCanvas rc = new RowsCanvas(m, tr("Bài đăng của ", "Posts by ") + pname, false, null, new Runnable() { public void run() { again(); }});
            final Vector ents = new Vector();
            rc.cb = new RowPick() { public void on(String[] r) { for (int i = 0; i < ents.size(); i++) { final Entry e = (Entry) ents.elementAt(i); if (e.id.equals(r[0])) { m.display.setCurrent(new DetailCanvas(m, e, new Runnable() { public void run() { m.display.setCurrent(rc); }})); return; } } }};
            m.display.setCurrent(rc);
            new Thread(new Runnable() { public void run() {
                Vector rows = new Vector();
                try { Vector v = fetchPath("/api/list?cat=all&uid=" + enc(puid)); for (int i = 0; i < v.size(); i++) { Entry e = (Entry) v.elementAt(i); ents.addElement(e); rows.addElement(new String[] {e.id, e.title, e.ext.toUpperCase() + " " + fmtSize(e.kb), e.icon, e.rc > 0 ? avgStr(e.avg) : ""}); } } catch (Throwable t) { rc.empty = lost(); }
                rc.setRows(rows);
            }}).start();
        }
        void people(final String kind) {
            final RowsCanvas rc = new RowsCanvas(m, kind.equals("followers") ? tr("Người theo dõi", "Followers") : tr("Đang theo dõi", "Following"), true, null, new Runnable() { public void run() { again(); }});
            rc.cb = new RowPick() { public void on(String[] r) { m.display.setCurrent(new ProfileCanvas(m, r[0], new Runnable() { public void run() { m.display.setCurrent(rc); }})); }};
            m.display.setCurrent(rc);
            new Thread(new Runnable() { public void run() {
                Vector rows = new Vector();
                try { String[] ln = split(str(getApi("/api/follows?uid=" + enc(puid) + "&kind=" + kind, true)), '\n'); for (int i = 1; i < ln.length; i++) { String[] f = split(ln[i].trim(), '|'); if (f.length >= 2) rows.addElement(new String[] {f[0], f[1], "", f.length > 2 ? f[2] : ""}); } } catch (Throwable t) { rc.empty = lost(); }
                rc.setRows(rows);
            }}).start();
        }
        void friendAct() {
            if (token.length() == 0) { m.showAuth(false); return; }
            final String path = fst == 0 || fst == 3 ? "/api/friend" : fst == 4 ? "/api/unblock" : "/api/unfriend";
            msg = tr("Đang xử lý...", "Working..."); busy = true; repaint();
            new Thread(new Runnable() { public void run() {
                try { String r = post(path + "?uid=" + enc(puid), new byte[0], "application/octet-stream", true).trim(); String[] a = split(r, '|'); if (a[0].equals("ok")) { fst = a.length > 1 ? num(a[1]) : 0; msg = ""; } else msg = upMsg(r); } catch (Throwable t) { msg = lost(); }
                busy = false; build(); repaint();
            }}).start();
        }
        void blockAsk() {
            if (token.length() == 0) { m.showAuth(false); return; }
            m.display.setCurrent(new ChooseCanvas(m, tr("Chặn ", "Block ") + pname + "?", new String[] {tr("Chặn (xóa bạn bè, không nhắn được)", "Block (remove friend, no messages)"), tr("Hủy", "Cancel")}, -1, new Pick() { public void on(int i) {
                if (i != 0) { again(); return; }
                again(); msg = tr("Đang xử lý...", "Working..."); busy = true; repaint();
                new Thread(new Runnable() { public void run() {
                    try { String r = post("/api/block?uid=" + enc(puid), new byte[0], "application/octet-stream", true).trim(); if (r.startsWith("ok")) { fst = 4; iFol = false; msg = ""; } else msg = upMsg(r); } catch (Throwable t) { msg = lost(); }
                    busy = false; build(); repaint();
                }}).start();
            }}, new Runnable() { public void run() { again(); }}));
        }
        void friendList(final String kind) {
            final RowsCanvas rc = new RowsCanvas(m, kind.equals("friends") ? tr("Bạn bè", "Friends") : kind.equals("requests") ? tr("Lời mời kết bạn", "Friend requests") : tr("Danh sách chặn", "Blocked list"), true, null, new Runnable() { public void run() { again(); }});
            rc.empty = tr("Chưa có ai.", "Nobody here.");
            rc.cb = new RowPick() { public void on(String[] r) { m.display.setCurrent(new ProfileCanvas(m, r[0], new Runnable() { public void run() { m.display.setCurrent(rc); }})); }};
            m.display.setCurrent(rc);
            new Thread(new Runnable() { public void run() {
                Vector rows = new Vector();
                try { String[] ln = split(str(getApi("/api/friends?kind=" + kind, true)), '\n'); for (int i = 1; i < ln.length; i++) { String[] f = split(ln[i].trim(), '|'); if (f.length >= 2) rows.addElement(new String[] {f[0], f[1], "", f.length > 2 ? f[2] : ""}); } } catch (Throwable t) { rc.empty = lost(); }
                rc.setRows(rows);
            }}).start();
        }
        void toggleFollow() {
            if (token.length() == 0) { m.showAuth(false); return; }
            final boolean was = iFol; msg = tr("Đang xử lý...", "Working..."); busy = true; repaint();
            new Thread(new Runnable() { public void run() {
                try { String r = post(was ? "/api/unfollow?uid=" + enc(puid) : "/api/follow?uid=" + enc(puid), new byte[0], "application/octet-stream", true); if (r.startsWith("ok")) { iFol = !was; nFol += was ? -1 : 1; msg = ""; } else msg = upMsg(r.trim()); } catch (Throwable t) { msg = lost(); }
                busy = false; build(); repaint();
            }}).start();
        }
        void pickAv() {
            m.display.setCurrent(new FileCanvas(m, tr("Chọn ảnh đại diện", "Choose avatar"), new String[] {"jpg", "jpeg", "png", "gif"}, new FilePick() { public void picked(final String p) {
                again(); msg = tr("Đang gửi ảnh...", "Uploading..."); busy = true; repaint();
                new Thread(new Runnable() { public void run() {
                    try { byte[] png = thumbPng(p, 48, 48, true); String r = post("/api/avatar", png, "image/png", true).trim();
                        if (r.startsWith("ok")) { myAv = 1; myAvatar = Image.createImage(png, 0, png.length); avImg = myAvatar; msg = tr("Đã đổi ảnh đại diện.", "Avatar changed."); m.saveCfg(); } else msg = upMsg(r);
                    } catch (Throwable t) { msg = lost(); }
                    busy = false; repaint(); main.repaint();
                }}).start(); }}, new Runnable() { public void run() { again(); }}));
        }
        void editBio() {
            m.showBox2(tr("Tên hiển thị", "Display name"), pname, 24, TextField.ANY, new TextDone() { public void done(final String nm) {
                m.showBox2(tr("Giới thiệu bản thân", "About you"), pbio, 160, TextField.ANY, new TextDone() { public void done(final String bio) {
                    again(); msg = tr("Đang lưu...", "Saving..."); busy = true; repaint();
                    new Thread(new Runnable() { public void run() {
                        try { String r = post("/api/profile?name=" + enc(nm.trim()) + "&bio=" + enc(bio.trim()), new byte[0], "application/octet-stream", true).trim(); if (r.startsWith("ok")) { pname = nm.trim().length() > 0 ? nm.trim() : pname; uname = pname; pbio = bio.trim(); msg = ""; m.saveCfg(); } else msg = upMsg(r); } catch (Throwable t) { msg = lost(); }
                        busy = false; build(); repaint();
                    }}).start(); }}, ProfileCanvas.this); }}, this);
        }
    }

    // ================= tro chuyen (1-1, nhom, MSVAi) =================
    static boolean isGrp(String p) { return p != null && p.length() == 11 && p.charAt(0) == 'g'; }
    static String clipText = "";
    static void heart(Graphics g, int cx, int cy, int s, int col) {
        g.setColor(col); int r = s / 2;
        g.fillArc(cx - r, cy - r + 1, r, r, 0, 360); g.fillArc(cx, cy - r + 1, r, r, 0, 360);
        g.fillTriangle(cx - r + 1, cy - r / 2 + 2, cx + r - 1, cy - r / 2 + 2, cx, cy + r);
    }
    static void iconClip(Graphics g, int cx, int cy, int col) { g.setColor(col); g.drawArc(cx - 9, cy - 9, 18, 18, 0, 360); g.fillRect(cx - 5, cy - 1, 11, 3); g.fillRect(cx - 1, cy - 5, 3, 11); }
    static void iconPeople(Graphics g, int cx, int cy, int col) {
        g.setColor(col); g.fillArc(cx - 9, cy - 9, 8, 8, 0, 360); g.fillArc(cx + 1, cy - 9, 8, 8, 0, 360);
        g.fillArc(cx - 12, cy - 1, 14, 14, 0, 180); g.fillArc(cx - 2, cy - 1, 14, 14, 0, 180);
    }
    static void iconMail(Graphics g, int cx, int cy, int col) { g.setColor(col); g.drawRect(cx - 9, cy - 6, 18, 12); g.drawLine(cx - 9, cy - 6, cx, cy + 1); g.drawLine(cx + 9, cy - 6, cx, cy + 1); }
    static void dots3(Graphics g, int cx, int cy, int col) { g.setColor(col); for (int i = -1; i <= 1; i++) g.fillArc(cx - 2, cy + i * 6 - 2, 4, 4, 0, 360); }

    /** Gui mot tin (chat 1-1 va nhom). Tra ve phan hoi cua may chu. */
    String sendRaw(String peer, String text, String att) throws IOException {
        String body = "text=" + enc(text) + (att.length() > 0 ? "&att=" + enc(att) : "");
        if (isGrp(peer)) return postForm("/api/grp/send?g=" + enc(peer), body).trim();
        return postForm("/api/dm/send", "to=" + enc(peer) + "&" + body).trim();
    }
    /** Danh ba: nguoi dang theo doi + nguoi da nhan tin. */
    Vector fetchContacts() {
        Vector rows = new Vector(); java.util.Hashtable seen = new java.util.Hashtable();
        try {
            String[] ln = split(str(getApi("/api/follows?uid=" + enc(uid) + "&kind=following", true)), '\n');
            for (int i = 1; i < ln.length; i++) { String[] f = split(ln[i].trim(), '|'); if (f.length >= 2 && f[0].length() == 12 && seen.get(f[0]) == null) { seen.put(f[0], "1"); rows.addElement(new String[] {f[0], f[1], "", f.length > 2 ? f[2] : ""}); } }
        } catch (Throwable t) {}
        try {
            Vector v = fetchInbox();
            for (int i = 0; i < v.size(); i++) { Entry e = (Entry) v.elementAt(i); if (e.id.length() == 12 && !e.id.equals(uid) && seen.get(e.id) == null) { seen.put(e.id, "1"); rows.addElement(new String[] {e.id, e.title, "", e.avUrl}); } }
        } catch (Throwable t) {}
        return rows;
    }
    void newMessage(final Runnable back) {
        if (token.length() == 0) { showAuth(false); return; }
        final RowsCanvas rc = new RowsCanvas(this, tr("Tin nhắn mới", "New message"), true, null, back);
        rc.empty = tr("Chưa có ai. Bấm Tìm để tìm người và kết bạn.", "Nobody yet. Press Find to look for people.");
        rc.extraLabel = tr("Tìm", "Find");
        rc.cb = new RowPick() { public void on(String[] r) { openChat(r[0], r[1], r.length > 3 ? r[3] : "", back); }};
        rc.extra = new Runnable() { public void run() { findPeople(new RowPick() { public void on(String[] r) { openChat(r[0], r[1], r.length > 3 ? r[3] : "", back); }}, new Runnable() { public void run() { display.setCurrent(rc); }}); }};
        display.setCurrent(rc);
        new Thread(new Runnable() { public void run() { rc.setRows(fetchContacts()); }}).start();
    }
    void newGroup(final Runnable back) {
        if (token.length() == 0) { showAuth(false); return; }
        showBox2(tr("Tên nhóm", "Group name"), "", 30, TextField.ANY, new TextDone() { public void done(String gn) {
            final String nm = gn.trim().length() > 0 ? gn.trim() : tr("Nhóm mới", "New group");
            final RowsCanvas wait = new RowsCanvas(StoreMIDlet.this, nm, true, null, back); wait.leftLabel = ""; display.setCurrent(wait);
            new Thread(new Runnable() { public void run() {
                final Vector cs = fetchContacts();
                if (cs.size() == 0) { wait.empty = tr("Hãy theo dõi vài người trước (vào Chat > Tìm người).", "Follow a few people first (Chat > Find people)."); wait.setRows(cs); return; }
                String[] lab = new String[cs.size()]; final boolean[] on = new boolean[cs.size()];
                for (int i = 0; i < lab.length; i++) lab[i] = ((String[]) cs.elementAt(i))[1];
                final MultiCanvas[] mc = new MultiCanvas[1];
                mc[0] = new MultiCanvas(StoreMIDlet.this, tr("Chọn thành viên", "Choose members"), lab, on, false, new Runnable() { public void run() {
                    StringBuffer sb = new StringBuffer(); int n = 0;
                    for (int i = 0; i < on.length; i++) if (on[i]) { if (n > 0) sb.append(','); sb.append(((String[]) cs.elementAt(i))[0]); n++; }
                    if (n == 0) return;
                    display.setCurrent(wait); wait.busy = true; wait.setRows(new Vector()); wait.busy = true; wait.repaint();
                    final String mem = sb.toString();
                    new Thread(new Runnable() { public void run() {
                        try { String r = postForm("/api/grp/new", "name=" + enc(nm) + "&m=" + enc(mem)).trim();
                            if (r.startsWith("ok|")) { openChat(r.substring(3), nm, "", back); return; }
                            wait.empty = upMsg(r);
                        } catch (Throwable t) { wait.empty = lost(); }
                        wait.setRows(new Vector());
                    }}).start();
                }}, back);
                display.setCurrent(mc[0]);
            }}).start();
        }}, null);
    }

    class ChatCanvas extends Canvas implements Runnable {
        StoreMIDlet m; String peer, name, av, prefill; Runnable back; Vector msgs = new Vector(), pend = new Vector();
        String cursor = "", status = "", sig = ""; boolean alive = true, mine, grp, stick = true, drag, owner; Msg vm; int vs; int sel = -1, scroll, py, base, total, lmi = -1, localN; long peerRead; Image peerImg;
        final Object sendLock = new Object();
        static final int CB = 30;
        class Msg { boolean me, up; String text = "", att = "", id = "", who = "", label = ""; long ts; Image img; Vector ls; int lw, st; }
        ChatCanvas(StoreMIDlet m, String peer, String name, String av, String prefill, Runnable back) {
            this.m = m; this.peer = peer; this.name = name.length() > 0 ? name : peer; this.av = av; this.prefill = prefill; this.back = back; setFullScreenMode(true);
            mine = peer.equals("msvai"); grp = isGrp(peer);
            new Thread(this).start();
            if (prefill.length() > 0) compose(prefill);
        }
        public void run() {
            if (av.length() > 0) { try { peerImg = avFrom(getUrl(av), 26); } catch (Throwable t) {} }
            while (alive) { try { pull(false); } catch (Throwable t) {} try { Thread.sleep(5000); } catch (Exception e) {} while (alive && !isShown()) { try { Thread.sleep(1500); } catch (Exception e) {} } }
        }
        void note(final String s) { status = s; repaint(); new Thread(new Runnable() { public void run() { try { Thread.sleep(2600); } catch (Exception e) {} if (status.equals(s)) { status = ""; repaint(); } }}).start(); }
        boolean hasId(Vector v, String id) { for (int i = 0; i < v.size(); i++) if (((Msg) v.elementAt(i)).id.equals(id)) return true; return false; }
        void pull(boolean older) {
            try {
                String path = (grp ? "/api/grp/chat?g=" : "/api/dm/chat?uid=") + enc(peer) + (older && cursor.length() > 0 ? "&cursor=" + enc(cursor) : "");
                String[] ln = split(str(getApi(path, true)), '\n');
                if (ln.length == 0 || !ln[0].startsWith("ok")) { status = ln.length > 0 && ln[0].indexOf("auth") > 0 ? tr("Hãy đăng nhập.", "Please log in.") : ln.length > 0 && ln[0].indexOf("noperm") > 0 ? tr("Bạn không còn trong nhóm này.", "You are no longer in this group.") : lost(); repaint(); return; }
                String[] hd = split(ln[0], '|'); String c = hd.length > 1 ? hd[1] : ""; if (hd.length > 2) peerRead = lnum(hd[2]);
                Vector nv = new Vector();
                for (int i = ln.length - 1; i >= 1; i--) {
                    String[] f = split(ln[i], '|'); if (f.length < 5) continue;
                    Msg x = new Msg(); x.me = f[0].equals("me"); x.text = unNl(f[1]); x.att = f[2]; x.ts = lnum(f[3]); x.id = f[4]; if (f.length > 5) x.who = f[5];
                    for (int k = 0; k < msgs.size(); k++) { Msg o = (Msg) msgs.elementAt(k); if (o.id.equals(x.id)) { x.img = o.img; break; } }
                    nv.addElement(x);
                }
                if (older) { Vector all = new Vector(); for (int i = 0; i < nv.size(); i++) all.addElement(nv.elementAt(i)); for (int i = 0; i < msgs.size(); i++) all.addElement(msgs.elementAt(i)); msgs = all; cursor = c; }
                else {
                    long now = System.currentTimeMillis();
                    for (int i = pend.size() - 1; i >= 0; i--) { Msg p = (Msg) pend.elementAt(i); if (p.st == 0 && (hasId(nv, p.id) || now - p.ts > 120000)) pend.removeElementAt(i); }
                    for (int i = 0; i < pend.size(); i++) nv.addElement(pend.elementAt(i));
                    StringBuffer sg = new StringBuffer(); sg.append(peerRead).append('/');
                    for (int i = 0; i < nv.size(); i++) { Msg x = (Msg) nv.elementAt(i); sg.append(x.id).append(x.st); }
                    if (sg.toString().equals(sig)) return;
                    sig = sg.toString(); msgs = nv; cursor = c; if (sel < 0) stick = true; else if (sel >= msgs.size()) sel = -1;
                }
                repaint();
                for (int i = Math.max(0, msgs.size() - 6); i < msgs.size(); i++) { final Msg x = (Msg) msgs.elementAt(i); if (x.att.length() > 0 && x.img == null && isImg(x.att)) { x.img = loadImg(x.att, 100, 80); repaint(); } }
            } catch (Throwable t) { status = lost(); repaint(); }
        }
        boolean isImg(String u) { String e = extOf(u); return e.equals("jpg") || e.equals("jpeg") || e.equals("png") || e.equals("gif"); }
        boolean isHeart(Msg x) { return x.att.length() == 0 && !x.up && x.text.equals("\u2764"); }
        String draft = "";
        void emoji() { m.display.setCurrent(new EmojiPicker(m, new EmoDone() { public void done(int idx) { draft = draft + Emo.tok(idx); m.display.setCurrent(ChatCanvas.this); repaint(); }}, new Runnable() { public void run() { m.display.setCurrent(ChatCanvas.this); }})); }
        void sendDraft() { String t0 = draft.trim(); if (t0.length() == 0) { compose(""); return; } draft = ""; send(t0, ""); }
        void compose(String pre) { m.showBox2(tr("Tin nhắn", "Message") + (mine || grp ? "" : tr(" (@MSVAi để hỏi AI)", " (@MSVAi to ask the AI)")), pre, 1500, TextField.ANY, new TextDone() { public void done(String s) { m.display.setCurrent(ChatCanvas.this); draft = ""; send(s.trim(), ""); }}, this); }
        Msg local(String text, String att) { Msg x = new Msg(); x.me = true; x.text = text; x.att = att; x.id = "l" + (++localN); x.ts = System.currentTimeMillis(); x.st = 1; return x; }
        void queue(Msg x) { pend.addElement(x); msgs.addElement(x); stick = true; sel = -1; repaint(); }
        void send(String text, String att) {
            if (text.length() == 0 && att.length() == 0) return;
            Msg x = local(text, att); queue(x); deliver(x);
        }
        void deliver(final Msg x) {
            x.st = 1; status = mine || x.text.indexOf("@MSVAi") >= 0 ? tr("MSVAi đang trả lời...", "MSVAi is replying...") : ""; repaint();
            new Thread(new Runnable() { public void run() {
                synchronized (sendLock) {
                    try { String r = sendRaw(peer, x.text, x.att);
                        if (r.startsWith("ok")) { String[] f = split(r, '|'); if (f.length > 1 && f[1].length() > 0) x.id = f[1]; x.st = 0; status = ""; }
                        else { x.st = 2; status = upMsg(r); }
                    } catch (Throwable t) { x.st = 2; status = lost(); }
                }
                sig = ""; repaint(); pull(false);
            }}).start();
        }
        void sendFile() {
            m.display.setCurrent(new FileCanvas(m, tr("Gửi ảnh / video / nhạc", "Send photo / video / music"), new String[] {"jpg", "jpeg", "png", "gif", "3gp", "mp4", "mp3", "amr", "mid"}, new FilePick() { public void picked(final String p) {
                m.display.setCurrent(ChatCanvas.this);
                final Msg x = local("", ""); x.up = true; x.label = extOf(p); queue(x);
                new Thread(new Runnable() { public void run() {
                    try {
                        String e = extOf(p); String key;
                        if (e.equals("jpg") || e.equals("jpeg") || e.equals("png")) { byte[] raw = thumbPng(p, 240, 320, false); key = uploadImg(raw, "png"); try { x.img = fit(Image.createImage(raw, 0, raw.length), 100, 80); } catch (Throwable t2) {} }
                        else key = uploadImg(readFile(p, 4 * 1024 * 1024), e);
                        x.att = key; x.up = false; deliver(x);
                    } catch (Throwable t) { x.up = false; x.st = 2; status = t instanceof IOException && t.getMessage() != null && !(t instanceof FileFail) ? t.getMessage() : lost(); repaint(); }
                }}).start(); }}, new Runnable() { public void run() { m.display.setCurrent(ChatCanvas.this); }}));
        }
        void menu() {
            final Vector it = new Vector(), ac = new Vector();
            it.addElement(tr("Soạn tin nhắn", "Write a message")); ac.addElement("new");
            it.addElement(tr("Gửi ảnh / video / nhạc", "Send photo / video / music")); ac.addElement("file");
            it.addElement(tr("Gửi tim", "Send a heart")); ac.addElement("heart");
            if (clipText.length() > 0) { it.addElement(tr("Dán nội dung đã sao chép", "Paste copied text")); ac.addElement("paste"); }
            it.addElement(tr("Tin cũ hơn", "Older messages")); ac.addElement("older");
            it.addElement(tr("Xóa lịch sử (phía tôi)", "Clear history (mine)")); ac.addElement("clear");
            if (mine) { it.addElement(tr("Xóa bộ nhớ MSVAi", "Wipe MSVAi memory")); ac.addElement("wipe"); }
            if (grp) { it.addElement(tr("Thành viên nhóm", "Group members")); ac.addElement("members"); it.addElement(tr("Thêm thành viên", "Add a member")); ac.addElement("add"); it.addElement(tr("Rời nhóm", "Leave group")); ac.addElement("leave"); }
            else if (!mine) { it.addElement(tr("Xem hồ sơ", "View profile")); ac.addElement("profile"); }
            String[] a = new String[it.size()]; it.copyInto(a);
            m.display.setCurrent(new ChooseCanvas(m, name, a, -1, new Pick() { public void on(int i) {
                String c = (String) ac.elementAt(i); m.display.setCurrent(ChatCanvas.this);
                if (c.equals("new")) compose(draft); else if (c.equals("file")) sendFile(); else if (c.equals("heart")) send("\u2764", "");
                else if (c.equals("paste")) compose(clipText);
                else if (c.equals("older")) { new Thread(new Runnable() { public void run() { pull(true); }}).start(); }
                else if (c.equals("clear")) clearHist("me"); else if (c.equals("wipe")) clearHist("all");
                else if (c.equals("members")) members(false); else if (c.equals("add")) members(true); else if (c.equals("leave")) leave();
                else m.display.setCurrent(new ProfileCanvas(m, peer, new Runnable() { public void run() { m.display.setCurrent(ChatCanvas.this); }}));
            }}, new Runnable() { public void run() { m.display.setCurrent(ChatCanvas.this); }}));
        }
        void clearHist(final String mode) {
            status = tr("Đang xóa...", "Deleting..."); repaint();
            new Thread(new Runnable() { public void run() { try { post(grp ? "/api/grp/clear?g=" + enc(peer) : "/api/dm/del?uid=" + enc(peer) + "&mode=" + mode, new byte[0], "application/octet-stream", true); } catch (Throwable t) { status = lost(); } msgs = new Vector(); pend = new Vector(); sig = ""; status = ""; repaint(); }}).start();
        }
        void members(final boolean add) {
            final RowsCanvas rc = new RowsCanvas(m, add ? tr("Thêm vào nhóm", "Add to group") : tr("Thành viên", "Members"), true, null, new Runnable() { public void run() { m.display.setCurrent(ChatCanvas.this); }});
            m.display.setCurrent(rc);
            new Thread(new Runnable() { public void run() {
                Vector rows = new Vector(); java.util.Hashtable have = new java.util.Hashtable();
                try {
                    String[] ln = split(str(getApi("/api/grp/info?g=" + enc(peer), true)), '\n');
                    if (ln.length > 0 && ln[0].startsWith("ok")) { String[] h0 = split(ln[0], '|'); owner = h0.length > 2 && h0[2].equals(uid); }
                    for (int i = 1; i < ln.length; i++) { String[] f = split(ln[i].trim(), '|'); if (f.length >= 2) { have.put(f[0], "1"); if (!add) rows.addElement(new String[] {f[0], f[1], f[0].equals(uid) ? tr("Bạn", "You") : "", f.length > 2 ? f[2] : ""}); } }
                    if (add) {
                        if (!owner) { rc.empty = tr("Chỉ chủ nhóm mới thêm được thành viên.", "Only the group owner can add members."); }
                        else { Vector cs = fetchContacts(); for (int i = 0; i < cs.size(); i++) { String[] r = (String[]) cs.elementAt(i); if (have.get(r[0]) == null) rows.addElement(r); } if (rows.size() == 0) rc.empty = tr("Không còn ai để thêm.", "Nobody left to add."); }
                    }
                } catch (Throwable t) { rc.empty = lost(); }
                rc.cb = new RowPick() { public void on(final String[] r) {
                    if (!add) { m.display.setCurrent(new ProfileCanvas(m, r[0], new Runnable() { public void run() { m.display.setCurrent(rc); }})); return; }
                    m.display.setCurrent(ChatCanvas.this); status = tr("Đang thêm...", "Adding..."); repaint();
                    new Thread(new Runnable() { public void run() { try { String rr = post("/api/grp/add?g=" + enc(peer) + "&u=" + enc(r[0]), new byte[0], "application/octet-stream", true).trim(); note(rr.startsWith("ok") ? tr("Đã thêm ", "Added ") + r[1] : upMsg(rr)); } catch (Throwable t) { note(lost()); } }}).start();
                }};
                rc.setRows(rows);
            }}).start();
        }
        void leave() {
            String[] a = {tr("Rời nhóm", "Leave group"), tr("Hủy", "Cancel")};
            m.display.setCurrent(new ChooseCanvas(m, tr("Rời nhóm này?", "Leave this group?"), a, 1, new Pick() { public void on(int i) {
                if (i != 0) { m.display.setCurrent(ChatCanvas.this); return; }
                m.display.setCurrent(ChatCanvas.this); status = tr("Đang rời nhóm...", "Leaving..."); repaint();
                new Thread(new Runnable() { public void run() { try { post("/api/grp/leave?g=" + enc(peer), new byte[0], "application/octet-stream", true); alive = false; back.run(); } catch (Throwable t) { note(lost()); } }}).start();
            }}, new Runnable() { public void run() { m.display.setCurrent(ChatCanvas.this); }}));
        }
        void delMsg(final Msg x, final boolean forAll) {
            msgs.removeElement(x); pend.removeElement(x); sel = -1; sig = ""; repaint();
            if (x.id.startsWith("l") && x.st != 0) return;
            new Thread(new Runnable() { public void run() { try {
                post((grp ? "/api/grp/delmsg?g=" + enc(peer) : "/api/dm/delmsg?uid=" + enc(peer)) + "&id=" + enc(x.id) + (forAll ? "" : "&mode=me"), new byte[0], "application/octet-stream", true);
            } catch (Throwable t) { note(lost()); } }}).start();
        }
        void forward(final Msg x) {
            final RowsCanvas rc = new RowsCanvas(m, tr("Chuyển tiếp tới", "Forward to"), true, null, new Runnable() { public void run() { m.display.setCurrent(ChatCanvas.this); }});
            rc.cb = new RowPick() { public void on(final String[] r) {
                m.display.setCurrent(ChatCanvas.this); status = tr("Đang chuyển tiếp...", "Forwarding..."); repaint();
                new Thread(new Runnable() { public void run() { try { String rr = sendRaw(r[0], x.text, x.att); note(rr.startsWith("ok") ? tr("Đã chuyển tiếp.", "Forwarded.") : upMsg(rr)); } catch (Throwable t) { note(lost()); } if (r[0].equals(peer)) { sig = ""; pull(false); } }}).start();
            }};
            m.display.setCurrent(rc);
            new Thread(new Runnable() { public void run() {
                Vector rows = new Vector();
                try { Vector v = fetchInbox(); for (int i = 0; i < v.size(); i++) { Entry e = (Entry) v.elementAt(i); if (!e.id.startsWith("_")) rows.addElement(new String[] {e.id, e.title, "", e.avUrl}); } } catch (Throwable t) { rc.empty = lost(); }
                rc.setRows(rows);
            }}).start();
        }
        void openMsg() {
            if (sel < 0 || sel >= msgs.size()) { compose(draft); return; }
            final Msg x = (Msg) msgs.elementAt(sel);
            final Vector it = new Vector(), ac = new Vector();
            if (x.att.length() > 0 && !x.up) { it.addElement(tr("Mở tệp đính kèm", "Open attachment")); ac.addElement("open"); }
            if (x.st == 2 && (x.text.length() > 0 || x.att.length() > 0)) { it.addElement(tr("Gửi lại", "Resend")); ac.addElement("resend"); }
            if (x.text.length() > 0) { it.addElement(tr("Sao chép", "Copy")); ac.addElement("copy"); }
            if (x.st == 0 && (x.text.length() > 0 || x.att.length() > 0)) { it.addElement(tr("Chuyển tiếp / chia sẻ", "Forward / share")); ac.addElement("fwd"); }
            it.addElement(tr("Xóa phía tôi", "Delete for me")); ac.addElement("delme");
            if (x.me && x.st == 0) { it.addElement(tr("Thu hồi (xóa cả hai bên)", "Unsend (delete for everyone)")); ac.addElement("delall"); }
            if (!x.me && !mine) { it.addElement(tr("Báo cáo tin nhắn", "Report message")); ac.addElement("rpt"); }
            it.addElement(tr("Soạn tin mới", "New message")); ac.addElement("new");
            String[] a = new String[it.size()]; it.copyInto(a);
            m.display.setCurrent(new ChooseCanvas(m, tr("Tin nhắn", "Message"), a, -1, new Pick() { public void on(int i) {
                String c = (String) ac.elementAt(i); m.display.setCurrent(ChatCanvas.this);
                if (c.equals("rpt")) { m.report("msg", x.id, grp ? "" : peer, x.text.length() > 0 ? x.text : x.att, ChatCanvas.this); return; }
                if (c.equals("open")) { String e = extOf(x.att); final Runnable bk = new Runnable() { public void run() { m.display.setCurrent(ChatCanvas.this); }};
                    if (isImg(x.att)) m.display.setCurrent(new PhotoCanvas(m, x.att, name, bk)); else m.display.setCurrent(new MediaCanvas(m, x.att, name, e, e.equals("3gp") || e.equals("mp4"), bk)); }
                else if (c.equals("resend")) deliver(x);
                else if (c.equals("copy")) { clipText = x.text; note(tr("Đã sao chép.", "Copied.")); }
                else if (c.equals("fwd")) forward(x);
                else if (c.equals("delme")) delMsg(x, false);
                else if (c.equals("delall")) delMsg(x, true);
                else compose(draft);
            }}, new Runnable() { public void run() { m.display.setCurrent(ChatCanvas.this); }}));
        }
        // ---- ve ----
        String tick(Msg x) {
            if (!x.me || mine) return "";
            if (x.st == 1) return tr("Đang gửi...", "Sending...");
            if (x.st == 2) return tr("Chưa gửi được - bấm để gửi lại", "Not sent - tap to retry");
            if (!grp && peerRead > 0 && x.ts <= peerRead) return tr("Đã xem", "Seen");
            return tr("Đã gửi", "Sent");
        }
        int bubbleH(Msg x, Font f, int maxW) {
            if (isHeart(x)) return 34;
            if (x.ls == null || x.lw != maxW) { x.ls = wrapLines(f, x.text.length() > 0 ? x.text : " ", maxW - 14); x.lw = maxW; }
            int hh = (x.text.length() > 0 ? x.ls.size() * f.getHeight() : 0) + 10;
            if (x.att.length() > 0 || x.up) hh += x.img != null ? x.img.getHeight() + 4 : 22;
            if (grp && !x.me && x.who.length() > 0) hh += f.getHeight();
            return hh;
        }
        int hOf(int i, Font f, int maxW) { Msg x = (Msg) msgs.elementAt(i); return bubbleH(x, f, maxW) + (i == lmi && tick(x).length() > 0 ? f.getHeight() + 2 : 0); }
        void openView() {
            Msg x = null;
            if (sel >= 0 && sel < msgs.size()) x = (Msg) msgs.elementAt(sel);
            else for (int i = msgs.size() - 1; i >= 0; i--) { Msg y = (Msg) msgs.elementAt(i); if (y.text.length() > 0) { x = y; break; } }
            if (x == null || x.text.length() == 0) return;
            vm = x; vs = 0; repaint();
        }
        void paintView(Graphics g, int w, int h) {
            Font f = fM(); int lh = f.getHeight() + 2;
            g.setColor(BG); g.fillRect(0, 0, w, h);
            gradient(g, 0, 0, w, 30, H1, H2); g.setColor(0xFFFFFF); g.setFont(fB());
            g.drawString(vm.me ? tr("Tin của bạn", "Your message") : (vm.who.length() > 0 ? vm.who : name), 8, 15 - fB().getHeight() / 2, Graphics.TOP | Graphics.LEFT);
            Vector ls = wrapLines(f, vm.text, w - 16); int vh = h - 30 - 22, tot = ls.size() * lh + 8;
            int max = Math.max(0, tot - vh); if (vs > max) vs = max; if (vs < 0) vs = 0;
            g.setClip(0, 30, w, vh); g.setColor(TXT); g.setFont(f);
            for (int i = 0; i < ls.size(); i++) { int yy = 34 + i * lh - vs; if (yy + lh < 30 || yy > 30 + vh) continue; Emo.drawG(g, (String) ls.elementAt(i), 8, yy); }
            g.setClip(0, 0, w, h);
            if (max > 0) { int bh = Math.max(12, vh * vh / tot), by = 30 + (vh - bh) * vs / max; g.setColor(DIV); g.fillRect(w - 4, 30, 3, vh); g.setColor(ACC); g.fillRect(w - 4, by, 3, bh); }
            softkeys(g, w, h, null, tr("Đóng (*)", "Close (*)"));
        }
        protected void paint(Graphics g) {
            int w = getWidth(), h = getHeight(); Font f = fS();
            if (vm != null) { paintView(g, w, h); return; }
            g.setColor(BG); g.fillRect(0, 0, w, h);
            int top = 36, cbY = h - 22 - CB, view = cbY - top - (status.length() > 0 ? 18 : 0), maxW = w * 78 / 100, gap = 6;
            lmi = -1; for (int i = msgs.size() - 1; i >= 0; i--) if (((Msg) msgs.elementAt(i)).me) { lmi = i; break; }
            int tot = 8; for (int i = 0; i < msgs.size(); i++) tot += hOf(i, f, maxW) + gap;
            total = tot; int max = Math.max(0, tot - view);
            if (stick) scroll = max;
            if (sel >= 0 && sel < msgs.size()) { int yy = 4; for (int i = 0; i < sel; i++) yy += hOf(i, f, maxW) + gap; int bh = hOf(sel, f, maxW); if (yy < scroll) scroll = yy - 4; if (yy + bh > scroll + view) scroll = yy + bh - view + 4; }
            if (scroll > max) scroll = max; if (scroll < 0) scroll = 0;
            g.setClip(0, top, w, view);
            if (msgs.size() == 0) { g.setColor(SUB); g.setFont(f); Vector hint = wrapLines(f, mine ? tr("Hỏi MSVAi bất cứ điều gì.\nBấm Soạn hoặc phím 5.", "Ask MSVAi anything.\nPress Compose or key 5.") : tr("Chưa có tin nhắn.\nBấm Soạn để nói lời chào, hoặc phím 1 để gửi tim.", "No messages yet.\nPress Compose to say hi, or key 1 for a heart."), w - 30); for (int i = 0; i < hint.size(); i++) g.drawString((String) hint.elementAt(i), w / 2, top + 24 + i * 16, Graphics.TOP | Graphics.HCENTER); }
            int y = top + 4 - scroll;
            for (int i = 0; i < msgs.size(); i++) {
                Msg x = (Msg) msgs.elementAt(i); int bh = bubbleH(x, f, maxW), th = hOf(i, f, maxW);
                if (y + th >= top && y <= top + view) {
                    if (isHeart(x)) {
                        int hx = x.me ? w - 8 - 18 : 8 + 18;
                        if (i == sel) { g.setColor(ACC); g.drawRoundRect(hx - 18, y, 36, 34, 12, 12); }
                        heart(g, hx, y + 15, 24, x.st == 2 ? 0x9E9E9E : 0xE53935);
                    } else {
                        int bw = 0;
                        for (int k = 0; k < x.ls.size(); k++) bw = Math.max(bw, Emo.width(f, (String) x.ls.elementAt(k)));
                        if (x.att.length() > 0 || x.up) bw = Math.max(bw, x.img != null ? x.img.getWidth() : 90);
                        if (grp && !x.me && x.who.length() > 0) bw = Math.max(bw, f.stringWidth(x.who));
                        bw += 14; if (bw < 40) bw = 40;
                        int bx = x.me ? w - bw - 8 : 8;
                        g.setColor(x.st == 2 ? 0x8A6D6D : (x.me ? ACC : CARD)); g.fillRoundRect(bx, y, bw, bh, 12, 12); g.setColor(i == sel ? 0xFFFFFF : (x.me ? ACC : DIV)); g.drawRoundRect(bx, y, bw, bh, 12, 12); if (i == sel) g.drawRoundRect(bx + 1, y + 1, bw - 2, bh - 2, 12, 12);
                        int ty = y + 5; g.setFont(f);
                        if (grp && !x.me && x.who.length() > 0) { g.setColor(ACC2); g.drawString(x.who, bx + 7, ty, Graphics.TOP | Graphics.LEFT); ty += f.getHeight(); }
                        g.setColor(x.me ? ONACC : TXT);
                        if (x.att.length() > 0 || x.up) { if (x.img != null) { g.drawImage(x.img, bx + 7, ty, Graphics.TOP | Graphics.LEFT); ty += x.img.getHeight() + 4; } else { g.drawString(x.up ? tr("Đang tải lên...", "Uploading...") : "[" + extOf(x.att).toUpperCase() + "] " + tr("bấm để mở", "tap to open"), bx + 7, ty, Graphics.TOP | Graphics.LEFT); ty += 22; } }
                        if (x.text.length() > 0) for (int k = 0; k < x.ls.size(); k++) Emo.draw(g, f, (String) x.ls.elementAt(k), bx + 7, ty + k * f.getHeight());
                    }
                    if (th > bh) { g.setFont(f); g.setColor(x.st == 2 ? 0xE53935 : SUB); g.drawString(clip(tick(x), f, w - 16), w - 10, y + bh + 1, Graphics.TOP | Graphics.RIGHT); }
                }
                y += th + gap;
            }
            g.setClip(0, 0, w, h);
            if (status.length() > 0) { g.setColor(SEL); g.fillRect(0, cbY - 18, w, 18); g.setColor(ACC2); g.setFont(f); g.drawString(clip(status, f, w - 8), 4, cbY - 16, Graphics.TOP | Graphics.LEFT); }
            // thanh soan tin
            g.setColor(CARD); g.fillRect(0, cbY, w, CB); g.setColor(DIV); g.drawLine(0, cbY, w, cbY);
            iconClip(g, 18, cbY + CB / 2, SUB);
            g.setColor(BG); g.fillRoundRect(34, cbY + 4, w - 34 - 42, CB - 8, CB - 8, CB - 8);
            g.setFont(f);
            if (draft.length() > 0) { g.setColor(TXT); Emo.draw(g, f, Emo.clip(draft.replace('\n', ' '), f, w - 34 - 42 - 16), 44, cbY + (CB - f.getHeight()) / 2); }
            else { g.setColor(SUB); g.drawString(clip(mine || grp ? tr("Nhập tin nhắn...", "Type a message...") : tr("Nhập tin nhắn... (@MSVAi)", "Type a message... (@MSVAi)"), f, w - 34 - 42 - 16), 44, cbY + (CB - f.getHeight()) / 2, Graphics.TOP | Graphics.LEFT); }
            Emo.icon(g, 0, w - 32, cbY + CB / 2 - 10, 20);
            // dau trang
            gradient(g, 0, 0, w, 36, H1, H2);
            if (grp) { g.setColor(ACC); g.fillArc(10, 6, 24, 24, 0, 360); iconPeople(g, 22, 17, ONACC); } else avatar(g, 22, 18, 12, peerImg, name);
            g.setColor(0xFFFFFF); g.setFont(fM()); g.drawString(clip(name, fM(), w - 80), 42, 18 - fM().getHeight() / 2, Graphics.TOP | Graphics.LEFT);
            dots3(g, w - 14, 18, 0xFFFFFF);
            softkeys(g, w, h, draft.length() > 0 ? tr("Gửi", "Send") : tr("Soạn", "Compose"), tr("Quay lại", "Back"));
        }
        protected void keyPressed(int k) { key(k); }
        protected void keyRepeated(int k) { key(k); }
        void key(int k) {
            int ga = 0; try { ga = getGameAction(k); } catch (Exception e) {}
            if (vm != null) {
                int step = fM().getHeight() * 3;
                if (k == KEY_STAR || k == -7 || k == -22 || k == -8 || k == -6 || k == -21 || ga == FIRE || k == -5 || k == KEY_NUM5) vm = null;
                else if (ga == DOWN || k == KEY_NUM8 || k == -2) vs += step; else if (ga == UP || k == KEY_NUM2 || k == -1) vs -= step;
                repaint(); return;
            }
            if (k == KEY_STAR) { openView(); return; }
            if (k == -7 || k == -22 || k == -8) { alive = false; back.run(); return; }
            if (k == -6 || k == -21) { if (draft.length() > 0) sendDraft(); else compose(draft); return; }
            if (ga == FIRE || k == KEY_NUM5 || k == -5) { openMsg(); return; }
            if (k == KEY_NUM1) { emoji(); return; }
            if (k == KEY_NUM3) { sendFile(); return; }
            if (k == KEY_POUND || k == KEY_NUM0) { menu(); return; }
            if (ga == UP || k == KEY_NUM2 || k == -1) { stick = false; if (sel < 0) sel = msgs.size() - 1; else if (sel > 0) sel--; }
            else if (ga == DOWN || k == KEY_NUM8 || k == -2) { if (sel >= 0 && sel < msgs.size() - 1) sel++; else { sel = -1; stick = true; } }
            repaint();
        }
        protected void pointerPressed(int x, int y) { if (vm != null && y > getHeight() - 22) { vm = null; repaint(); return; } py = y; base = vm != null ? vs : scroll; drag = false; }
        protected void pointerDragged(int x, int y) { if (Math.abs(y - py) > 6) drag = true; if (drag) { if (vm != null) vs = Math.max(0, base + (py - y)); else { stick = false; scroll = Math.max(0, base + (py - y)); } repaint(); } }
        protected void pointerReleased(int x, int y) {
            if (drag) return;
            int w = getWidth(), h = getHeight();
            if (y > h - 22) { if (x < w / 2) { if (draft.length() > 0) sendDraft(); else compose(draft); } else { alive = false; back.run(); } return; }
            if (y >= h - 22 - CB) { if (x < 34) sendFile(); else if (x > w - 42) emoji(); else compose(draft); return; }
            if (y < 36) { if (x > w - 34 || mine) menu(); else if (grp) members(false); else m.display.setCurrent(new ProfileCanvas(m, peer, new Runnable() { public void run() { m.display.setCurrent(ChatCanvas.this); }})); return; }
            Font f = fS(); int maxW = w * 78 / 100, yy = 36 + 4 - scroll;
            for (int i = 0; i < msgs.size(); i++) { int bh = hOf(i, f, maxW); if (y >= yy && y < yy + bh) { sel = i; repaint(); Msg x2 = (Msg) msgs.elementAt(i); if (x2.st == 2 && x2.att.length() + x2.text.length() > 0) deliver(x2); else openMsg(); return; } yy += bh + 6; }
            compose(draft);
        }
    }

    // ================= bang chon emoji (du lieu tu Emoji Viewer) =================
    interface EmoDone { void done(int idx); }
    class EmojiPicker extends Canvas {
        StoreMIDlet m; EmoDone cb; Runnable back;
        static final int S = 24, CELL = 28;
        int tab, sel, top, cols = 1, rows = 1, py, base; boolean drag, onTabs, found;
        int[] list = new int[0], tabStart = new int[10]; String query = "";
        EmojiPicker(StoreMIDlet m, EmoDone cb, Runnable back) {
            this.m = m; this.cb = cb; this.back = back; setFullScreenMode(true);
            Emo.init();
            if (Emo.ready) { for (int t = 0, i = 0; t < 9; t++) { tabStart[t] = i; while (i < Emo.count && Emo.grp[i] == t) i++; tabStart[t + 1] = i; } }
            tab = 0; fill();
        }
        void fill() {
            if (!Emo.ready) { list = new int[0]; return; }
            if (found) return;
            int a = tabStart[tab], b = tabStart[tab + 1]; list = new int[b - a]; for (int i = 0; i < list.length; i++) list[i] = a + i;
            sel = 0; top = 0;
        }
        void search(String q) {
            q = q.trim().toLowerCase(); if (q.length() == 0) { found = false; fill(); repaint(); return; }
            Emo.loadNames(lang == 0 ? 0 : 1);
            if (Emo.nm == null) { found = false; return; }
            int n = 0; int[] tmp = new int[Emo.count];
            for (int i = 0; i < Emo.count; i++) { if (Emo.nm[i].toLowerCase().indexOf(q) >= 0 || Emo.wd[i].toLowerCase().indexOf(q) >= 0) tmp[n++] = i; }
            list = new int[n]; for (int i = 0; i < n; i++) list[i] = tmp[i];
            found = true; sel = 0; top = 0; repaint();
        }
        protected void paint(Graphics g) {
            int w = getWidth(), h = getHeight(); g.setColor(BG); g.fillRect(0, 0, w, h);
            Font f = fS(); int fh = f.getHeight();
            gradient(g, 0, 0, w, 30, H1, H2); g.setFont(fB()); g.setColor(0xFFFFFF);
            g.drawString(found ? tr("Kết quả", "Results") + ": " + query : tr("Chọn emoji", "Pick an emoji"), 8, 8, Graphics.TOP | Graphics.LEFT);
            if (!Emo.ready) { g.setFont(f); g.setColor(TXT); g.drawString(tr("Không tải được emoji", "Cannot load emoji"), w / 2, h / 2, Graphics.TOP | Graphics.HCENTER); softkeys(g, w, h, null, tr("Quay lại", "Back")); return; }
            int tabY = 30, tabH = CELL, tabW = w / 9, bot = h - 22 - fh - 4;
            for (int t = 0; t < 9; t++) { int x = t * tabW; if (t == tab && !found) { g.setColor(onTabs ? SEL : CARD); g.fillRect(x, tabY, tabW, tabH); g.setColor(ACC); g.fillRect(x, tabY + tabH - 3, tabW, 3); } int ts = Math.min(S, tabW - 2); Emo.icon(g, Emo.tabIcon[t], x + (tabW - ts) / 2, tabY + 2, ts); }
            int gy = tabY + tabH + 2; cols = Math.max(1, w / CELL); rows = Math.max(1, (bot - gy) / CELL);
            int n = list.length;
            if (n == 0) { g.setFont(f); g.setColor(SUB); g.drawString(tr("Không tìm thấy", "Nothing found"), w / 2, gy + 10, Graphics.TOP | Graphics.HCENTER); }
            int row = n == 0 ? 0 : sel / cols; if (row < top) top = row; if (row >= top + rows) top = row - rows + 1;
            int x0 = (w - cols * CELL) / 2;
            for (int i = top * cols; i < n && i < (top + rows) * cols; i++) {
                int x = x0 + (i % cols) * CELL, y = gy + (i / cols - top) * CELL;
                if (i == sel && !onTabs) { g.setColor(SEL); g.fillRoundRect(x, y, CELL, CELL, 8, 8); g.setColor(ACC); g.drawRoundRect(x, y, CELL - 1, CELL - 1, 8, 8); }
                Emo.icon(g, list[i], x + 2, y + 2, S);
            }
            g.setColor(CARD); g.fillRect(0, bot, w, fh + 4); g.setFont(f); g.setColor(TXT);
            if (n > 0 && sel < n) { String nm = ""; try { if (Emo.nm == null || Emo.nmLang != (lang == 0 ? 0 : 1)) Emo.loadNames(lang == 0 ? 0 : 1); if (Emo.nm != null) nm = Emo.nm[list[sel]]; } catch (Throwable t) {} g.drawString(clip(nm, f, w - 8), 4, bot + 2, Graphics.TOP | Graphics.LEFT); }
            softkeys(g, w, h, tr("Tìm", "Search"), tr("Quay lại", "Back"));
        }
        void pick() { if (list.length == 0 || sel >= list.length) return; int idx = list[sel]; cb.done(idx); }
        void doSearch() { m.showBox2(tr("Tìm emoji", "Search emoji"), query, 30, TextField.ANY, new TextDone() { public void done(String s) { query = s.trim(); m.display.setCurrent(EmojiPicker.this); search(query); }}, this); }
        protected void keyPressed(int k) { key(k); }
        protected void keyRepeated(int k) { key(k); }
        void key(int k) {
            int ga = 0; try { ga = getGameAction(k); } catch (Exception e) {}
            if (k == -7 || k == -22 || k == -8) { if (found) { found = false; query = ""; fill(); repaint(); } else back.run(); return; }
            if (k == -6 || k == -21 || k == KEY_STAR) { doSearch(); return; }
            int n = list.length;
            if (onTabs) {
                if (ga == LEFT || k == -3) { if (tab > 0) { tab--; found = false; fill(); } }
                else if (ga == RIGHT || k == -4) { if (tab < 8) { tab++; found = false; fill(); } }
                else if (ga == DOWN || k == -2 || ga == FIRE || k == -5) onTabs = false;
                repaint(); return;
            }
            if (ga == FIRE || k == KEY_NUM5 || k == -5) { pick(); return; }
            if (ga == LEFT || k == KEY_NUM4 || k == -3) { if (sel > 0) sel--; }
            else if (ga == RIGHT || k == KEY_NUM6 || k == -4) { if (sel < n - 1) sel++; }
            else if (ga == UP || k == KEY_NUM2 || k == -1) { if (sel >= cols) sel -= cols; else onTabs = true; }
            else if (ga == DOWN || k == KEY_NUM8 || k == -2) { if (sel + cols < n) sel += cols; else if (sel < n - 1) sel = n - 1; }
            else if (k == KEY_NUM1 && !found && tab > 0) { tab--; fill(); }
            else if (k == KEY_NUM3 && !found && tab < 8) { tab++; fill(); }
            repaint();
        }
        protected void pointerPressed(int x, int y) { py = y; base = top; drag = false; }
        protected void pointerDragged(int x, int y) { if (Math.abs(y - py) > 8) drag = true; if (drag) { int r = base + (py - y) / CELL; int mr = Math.max(0, (list.length + cols - 1) / cols - rows); top = Math.max(0, Math.min(mr, r)); repaint(); } }
        protected void pointerReleased(int x, int y) {
            if (drag) return; int w = getWidth(), h = getHeight();
            if (y > h - 22) { if (x < w / 2) doSearch(); else { if (found) { found = false; query = ""; fill(); repaint(); } else back.run(); } return; }
            if (y >= 30 && y < 30 + CELL) { int t = x / Math.max(1, w / 9); if (t >= 0 && t < 9) { tab = t; found = false; onTabs = false; fill(); repaint(); } return; }
            int gy = 30 + CELL + 2, x0 = (w - cols * CELL) / 2;
            if (y >= gy && x >= x0) { int c = (x - x0) / CELL, r = (y - gy) / CELL, i = (top + r) * cols + c; if (c < cols && i >= 0 && i < list.length) { if (sel == i) pick(); else { sel = i; onTabs = false; repaint(); } } }
        }
    }

    // ================= bao cao vi pham / canh cao =================
    String warnText = "";
    void info(String msg, final Displayable back) {
        display.setCurrent(new ChooseCanvas(this, msg, new String[] {"OK"}, 0, new Pick() { public void on(int i) { display.setCurrent(back); }}, new Runnable() { public void run() { display.setCurrent(back); } }));
    }
    void report(final String kind, final String id, final String tuid, final String label, final Displayable back) {
        if (token.length() == 0) { showAuth(false); return; }
        showBox2(tr("Lý do báo cáo", "Report reason"), "", 200, TextField.ANY, new TextDone() { public void done(String s) {
            final String why = s.trim();
            info(tr("Đang gửi báo cáo...", "Sending report..."), back);
            new Thread(new Runnable() { public void run() {
                String msg;
                try {
                    String r = post("/api/report", utf8("kind=" + kind + "&id=" + enc(id) + "&tuid=" + enc(tuid) + "&label=" + enc(label) + "&why=" + enc(why)), "application/x-www-form-urlencoded", true).trim();
                    msg = r.startsWith("ok") ? tr("Đã gửi báo cáo. Quản trị sẽ xem.", "Report sent. Admins will review it.") : r.equals("err|dup") ? tr("Bạn đã báo cáo mục này rồi.", "You already reported this.") : tr("Không gửi được báo cáo.", "Could not send the report.");
                } catch (Throwable t) { msg = lost(); }
                info(msg, back);
            }}).start();
        }}, back);
    }
    void showReports() {
        final RowsCanvas rc = new RowsCanvas(this, tr("Báo cáo vi phạm", "Reports"), false, new RowPick() { public void on(String[] r) { reportAct(r); }}, new Runnable() { public void run() { showMain(); } });
        rc.empty = tr("Chưa có báo cáo nào.", "No reports yet.");
        display.setCurrent(rc);
        new Thread(new Runnable() { public void run() {
            Vector rows = new Vector();
            try {
                String[] ln = split(str(getApi("/api/admin/reports", true)), '\n');
                for (int i = 1; i < ln.length; i++) {
                    String[] f = split(ln[i].trim(), '|'); if (f.length < 9) continue;
                    String kl = f[1].equals("item") ? tr("Ứng dụng", "Item") : f[1].equals("user") ? tr("Người dùng", "User") : tr("Tin nhắn", "Message");
                    rows.addElement(new String[] {f[0], kl + ": " + f[7], f[5] + ": " + f[8] + " [" + f[4] + "]", "", f[3], f[1], f[2], f[4]});
                }
            } catch (Throwable t) { rc.empty = lost(); }
            rc.setRows(rows);
        }}).start();
    }
    void reportAct(final String[] r) {
        String[] it = { tr("Bỏ qua (không vi phạm)", "Dismiss"), tr("Cảnh cáo", "Warn"), tr("Khóa tài khoản", "Ban account"), tr("Quay lại", "Back") };
        display.setCurrent(new ChooseCanvas(this, r[1], it, -1, new Pick() { public void on(int i) {
            if (i == 0) repPost(r[0], "dismiss", "");
            else if (i == 1) showBox2(tr("Nội dung cảnh cáo", "Warning text"), "", 200, TextField.ANY, new TextDone() { public void done(String s) { repPost(r[0], "warn", s.trim()); }}, main);
            else if (i == 2) repPost(r[0], "ban", "");
            else showReports();
        }}, new Runnable() { public void run() { showReports(); } }));
    }
    void repPost(final String id, final String act, final String note) {
        info(tr("Đang xử lý...", "Working..."), main);
        new Thread(new Runnable() { public void run() {
            String msg;
            try { String r = post("/api/admin/rep", utf8("id=" + enc(id) + "&act=" + act + "&note=" + enc(note)), "application/x-www-form-urlencoded", true).trim(); msg = r.startsWith("ok") ? tr("Đã xử lý.", "Done.") : tr("Không xử lý được.", "Failed."); }
            catch (Throwable t) { msg = lost(); }
            display.setCurrent(new ChooseCanvas(StoreMIDlet.this, msg, new String[] {"OK"}, 0, new Pick() { public void on(int i) { showReports(); }}, new Runnable() { public void run() { showReports(); } }));
        }}).start();
    }
    void showWarning(String text) {
        Vector v = wrapLines(fS(), text, main.getWidth() - 30); String[] it = new String[v.size() + 1]; for (int i = 0; i < v.size(); i++) it[i] = (String) v.elementAt(i); it[v.size()] = tr("Đã hiểu", "Understood");
        final Displayable cur = display.getCurrent();
        display.setCurrent(new ChooseCanvas(this, tr("Cảnh cáo từ quản trị", "Warning from admins"), it, it.length - 1, new Pick() { public void on(int i) {
            new Thread(new Runnable() { public void run() { try { post("/api/warn/ack", new byte[0], "application/octet-stream", true); } catch (Throwable t) {} }}).start();
            warnText = ""; showMain();
        }}, new Runnable() { public void run() { showMain(); } }));
    }
    static String sub2(Entry e) {
        StringBuffer sb = new StringBuffer();
        String k = kindLabel(e.kind);
        if (k.length() > 0) sb.append(k);
        if (e.res.length() > 0) { if (sb.length() > 0) sb.append(" · "); sb.append(e.res); }
        if (e.by.length() > 0) { if (sb.length() > 0) sb.append(" · "); sb.append(e.by); }
        return sb.toString();
    }

    static final String[][] L = {
        {"App", "Aplikasi", "App", "App", "Приложение", "Uygulama"},
        {"Other", "Lainnya", "Otro", "Outro", "Другое", "Diğer"},
        {"Got it", "Mengerti", "Entendido", "Entendi", "Понятно", "Anladım"},
        {"Back", "Kembali", "Atrás", "Voltar", "Назад", "Geri"},
        {"Logged out", "Berhasil keluar", "Sesión cerrada", "Você saiu", "Вы вышли", "Çıkış yapıldı"},
        {"This email is already registered. Choose Log in.", "Email ini sudah terdaftar. Pilih Masuk.", "Este correo ya está registrado. Elige Iniciar sesión.", "Este e-mail já está cadastrado. Escolha Entrar.", "Этот email уже зарегистрирован. Выберите «Войти».", "Bu e-posta zaten kayıtlı. Giriş yap'ı seçin."},
        {"Wrong email or password.", "Email atau kata sandi salah.", "Correo o contraseña incorrectos.", "E-mail ou senha incorretos.", "Неверный email или пароль.", "E-posta veya şifre yanlış."},
        {"Invalid email.", "Email tidak valid.", "Correo no válido.", "E-mail inválido.", "Неверный email.", "Geçersiz e-posta."},
        {"Please enter a password.", "Masukkan kata sandi.", "Escribe una contraseña.", "Digite uma senha.", "Введите пароль.", "Lütfen bir şifre girin."},
        {"Too many tries. Wait a few minutes.", "Terlalu banyak percobaan. Tunggu beberapa menit.", "Demasiados intentos. Espera unos minutos.", "Muitas tentativas. Aguarde alguns minutos.", "Слишком много попыток. Подождите несколько минут.", "Çok fazla deneme. Birkaç dakika bekleyin."},
        {"This account is banned.", "Akun ini diblokir.", "Esta cuenta está bloqueada.", "Esta conta foi bloqueada.", "Этот аккаунт заблокирован.", "Bu hesap engellendi."},
        {"Server error: ", "Kesalahan server: ", "Error del servidor: ", "Erro do servidor: ", "Ошибка сервера: ", "Sunucu hatası: "},
        {"Account", "Akun", "Cuenta", "Conta", "Аккаунт", "Hesap"},
        {"Connecting...", "Menghubungkan...", "Conectando...", "Conectando...", "Подключение...", "Bağlanıyor..."},
        {"Welcome, ", "Halo, ", "Hola, ", "Olá, ", "Привет, ", "Merhaba, "},
        {"Cannot connect: ", "Tidak bisa terhubung: ", "No se pudo conectar: ", "Não foi possível conectar: ", "Не удалось подключиться: ", "Bağlanılamadı: "},
        {"Change profile photo", "Ganti foto profil", "Cambiar foto de perfil", "Alterar foto de perfil", "Сменить фото профиля", "Profil fotoğrafını değiştir"},
        {"Change display name", "Ganti nama tampilan", "Cambiar nombre", "Alterar nome de exibição", "Сменить имя", "Görünen adı değiştir"},
        {"Show my password", "Lihat kata sandi saya", "Ver mi contraseña", "Ver minha senha", "Показать мой пароль", "Şifremi göster"},
        {"Log out", "Keluar", "Cerrar sesión", "Sair", "Выйти", "Çıkış yap"},
        {"Display name", "Nama tampilan", "Nombre visible", "Nome de exibição", "Отображаемое имя", "Görünen ad"},
        {"My password", "Kata sandi saya", "Mi contraseña", "Minha senha", "Мой пароль", "Şifrem"},
        {"Password: ", "Kata sandi: ", "Contraseña: ", "Senha: ", "Пароль: ", "Şifre: "},
        {"\n\nStored only on this phone. Nobody else can see it.", "\n\nHanya disimpan di ponsel ini. Tidak ada orang lain yang bisa melihatnya.", "\n\nSolo se guarda en este teléfono. Nadie más puede verla.", "\n\nSalva apenas neste celular. Ninguém mais pode ver.", "\n\nХранится только на этом телефоне. Никто другой не увидит.", "\n\nYalnızca bu telefonda saklanır. Kimse göremez."},
        {"No password is stored on this phone.", "Belum ada kata sandi tersimpan di ponsel ini.", "No hay contraseña guardada en este teléfono.", "Nenhuma senha salva neste celular.", "На этом телефоне пароль не сохранён.", "Bu telefonda kayıtlı şifre yok."},
        {"  (admin)", "  (admin)", "  (admin)", "  (admin)", "  (админ)", "  (yönetici)"},
        {"Name changed", "Nama diganti", "Nombre cambiado", "Nome alterado", "Имя изменено", "Ad değiştirildi"},
        {"Could not change name", "Gagal mengganti nama", "No se pudo cambiar el nombre", "Não foi possível alterar o nome", "Не удалось сменить имя", "Ad değiştirilemedi"},
        {"Connection error", "Kesalahan koneksi", "Error de conexión", "Erro de conexão", "Ошибка соединения", "Bağlantı hatası"},
        {"Language", "Bahasa", "Idioma", "Idioma", "Язык", "Dil"},
        {"Mode: Night (select to switch)", "Mode: Malam (pilih untuk ganti)", "Modo: Noche (elige para cambiar)", "Modo: Noite (escolha para alternar)", "Режим: ночь (выберите для смены)", "Mod: Gece (değiştirmek için seçin)"},
        {"Mode: Day (select to switch)", "Mode: Siang (pilih untuk ganti)", "Modo: Día (elige para cambiar)", "Modo: Dia (escolha para alternar)", "Режим: день (выберите для смены)", "Mod: Gündüz (değiştirmek için seçin)"},
        {"Red", "Merah", "Rojo", "Vermelho", "Красный", "Kırmızı"},
        {"Blue", "Biru", "Azul", "Azul", "Синий", "Mavi"},
        {"Purple", "Ungu", "Morado", "Roxo", "Фиолетовый", "Mor"},
        {"Brown", "Cokelat", "Marrón", "Marrom", "Коричневый", "Kahverengi"},
        {"Theme", "Tema", "Tema", "Tema", "Тема", "Tema"},
        {"Profile photo", "Foto profil", "Foto de perfil", "Foto de perfil", "Фото профиля", "Profil fotoğrafı"},
        {"Reading photo...", "Membaca foto...", "Leyendo foto...", "Lendo foto...", "Чтение фото...", "Fotoğraf okunuyor..."},
        {"Photo too large (max 1.5 MB)", "Foto terlalu besar (maks 1,5 MB)", "Foto demasiado grande (máx 1,5 MB)", "Foto muito grande (máx 1,5 MB)", "Фото слишком большое (макс 1,5 МБ)", "Fotoğraf çok büyük (en fazla 1,5 MB)"},
        {"Uploading...", "Mengunggah...", "Subiendo...", "Enviando...", "Загрузка...", "Yükleniyor..."},
        {"Profile photo updated!", "Foto profil diperbarui!", "¡Foto de perfil actualizada!", "Foto de perfil atualizada!", "Фото профиля обновлено!", "Profil fotoğrafı güncellendi!"},
        {"Could not change photo: ", "Gagal mengganti foto: ", "No se pudo cambiar la foto: ", "Não foi possível alterar a foto: ", "Не удалось сменить фото: ", "Fotoğraf değiştirilemedi: "},
        {"Error: ", "Kesalahan: ", "Error: ", "Erro: ", "Ошибка: ", "Hata: "},
        {"Done", "Selesai", "Listo", "Pronto", "Готово", "Bitti"},
        {"Choose a profile photo", "Pilih foto profil", "Elige una foto de perfil", "Escolha uma foto de perfil", "Выберите фото профиля", "Profil fotoğrafı seçin"},
        {"Choose a file to upload", "Pilih file untuk diunggah", "Elige un archivo para subir", "Escolha um arquivo para enviar", "Выберите файл для загрузки", "Yüklenecek dosyayı seçin"},
        {"Memory card", "Kartu memori", "Tarjeta de memoria", "Cartão de memória", "Карта памяти", "Hafıza kartı"},
        {"Phone memory", "Memori ponsel", "Memoria del teléfono", "Memória do celular", "Память телефона", "Telefon belleği"},
        {"Choose an image file (jpg, png, gif)", "Pilih file gambar (jpg, png, gif)", "Elige una imagen (jpg, png, gif)", "Escolha uma imagem (jpg, png, gif)", "Выберите изображение (jpg, png, gif)", "Bir resim dosyası seçin (jpg, png, gif)"},
        {"Unsupported file type: .", "Jenis file tidak didukung: .", "Tipo de archivo no compatible: .", "Tipo de arquivo não suportado: .", "Неподдерживаемый тип файла: .", "Desteklenmeyen dosya türü: ."},
        {"What is this file?", "File apa ini?", "¿Qué es este archivo?", "O que é este arquivo?", "Что это за файл?", "Bu dosya nedir?"},
        {"Any screen", "Semua layar", "Cualquier pantalla", "Qualquer tela", "Любой экран", "Tüm ekranlar"},
        {"All screens", "Semua layar", "Todas las pantallas", "Todas as telas", "Все экраны", "Tüm ekranlar"},
        {"Custom...", "Kustom...", "Personalizado...", "Personalizado...", "Свой размер...", "Özel..."},
        {"Choose screen size", "Pilih ukuran layar", "Elige el tamaño de pantalla", "Escolha o tamanho da tela", "Выберите размер экрана", "Ekran boyutunu seçin"},
        {"Enter size (e.g. 240x320)", "Masukkan ukuran (mis. 240x320)", "Escribe el tamaño (ej. 240x320)", "Digite o tamanho (ex. 240x320)", "Введите размер (напр. 240x320)", "Boyut girin (örn. 240x320)"},
        {"All", "Semua", "Todos", "Todos", "Все", "Tümü"},
        {"Choose type", "Pilih jenis", "Elige el tipo", "Escolha o tipo", "Выберите тип", "Tür seçin"},
        {"Publish", "Terbitkan", "Publicar", "Publicar", "Опубликовать", "Yayınla"},
        {"File details", "Detail file", "Detalles del archivo", "Detalhes do arquivo", "Сведения о файле", "Dosya bilgileri"},
        {"Description", "Deskripsi", "Descripción", "Descrição", "Описание", "Açıklama"},
        {"Reading file...", "Membaca file...", "Leyendo archivo...", "Lendo arquivo...", "Чтение файла...", "Dosya okunuyor..."},
        {"File too large (max 24 MB)", "File terlalu besar (maks 24 MB)", "Archivo demasiado grande (máx 24 MB)", "Arquivo muito grande (máx 24 MB)", "Файл слишком большой (макс 24 МБ)", "Dosya çok büyük (en fazla 24 MB)"},
        {"File too large (max 24 MB).", "File terlalu besar (maks 24 MB).", "Archivo demasiado grande (máx 24 MB).", "Arquivo muito grande (máx 24 MB).", "Файл слишком большой (макс 24 МБ).", "Dosya çok büyük (en fazla 24 MB)."},
        {"Uploading to the store...", "Mengunggah ke toko...", "Subiendo a la tienda...", "Enviando para a loja...", "Загрузка в магазин...", "Mağazaya yükleniyor..."},
        {"Published! Section: ", "Berhasil! Bagian: ", "¡Publicado! Sección: ", "Publicado! Seção: ", "Опубликовано! Раздел: ", "Yayınlandı! Bölüm: "},
        {"Session expired. Please log in again.", "Sesi berakhir. Silakan masuk lagi.", "La sesión caducó. Inicia sesión de nuevo.", "A sessão expirou. Entre novamente.", "Сессия истекла. Войдите снова.", "Oturum süresi doldu. Tekrar giriş yapın."},
        {"Your account is banned.", "Akun Anda diblokir.", "Tu cuenta está bloqueada.", "Sua conta foi bloqueada.", "Ваш аккаунт заблокирован.", "Hesabınız engellendi."},
        {"You reached your upload limit. Delete some old items.", "Batas unggahan tercapai. Hapus beberapa item lama.", "Alcanzaste tu límite de subidas. Borra elementos antiguos.", "Você atingiu o limite de envios. Apague itens antigos.", "Достигнут лимит загрузок. Удалите старые элементы.", "Yükleme sınırına ulaştınız. Eski öğeleri silin."},
        {"Too fast, wait a bit and try again.", "Terlalu cepat, tunggu sebentar lalu coba lagi.", "Demasiado rápido, espera un poco e inténtalo de nuevo.", "Rápido demais, aguarde um pouco e tente de novo.", "Слишком быстро, подождите и повторите.", "Çok hızlı, biraz bekleyip tekrar deneyin."},
        {"No storage found", "Penyimpanan tidak ditemukan", "No se encontró almacenamiento", "Armazenamento não encontrado", "Хранилище не найдено", "Depolama bulunamadı"},
        {"Save where?", "Simpan di mana?", "¿Dónde guardar?", "Salvar onde?", "Куда сохранить?", "Nereye kaydedilsin?"},
        {"Cannot reach the server.", "Server tidak dapat dijangkau.", "No se puede conectar con el servidor.", "Não foi possível acessar o servidor.", "Сервер недоступен.", "Sunucuya ulaşılamıyor."},
        {"App store for classic phones", "Toko aplikasi untuk ponsel klasik", "Tienda de apps para teléfonos clásicos", "Loja de apps para celulares clássicos", "Магазин приложений для старых телефонов", "Klasik telefonlar için uygulama mağazası"},
        {"Quit the app?", "Keluar dari aplikasi?", "¿Salir de la app?", "Sair do app?", "Выйти из приложения?", "Uygulamadan çıkılsın mı?"},
        {"Yes", "Ya", "Sí", "Sim", "Да", "Evet"},
        {"No", "Tidak", "No", "Não", "Нет", "Hayır"},
        {"Press 5 to enter offline", "Tekan 5 untuk masuk tanpa internet", "Pulsa 5 para entrar sin conexión", "Pressione 5 para entrar offline", "Нажмите 5 для входа без сети", "Çevrimdışı girmek için 5'e basın"},
        {"Loading... ", "Memuat... ", "Cargando... ", "Carregando... ", "Загрузка... ", "Yükleniyor... "},
        {"Retry", "Coba lagi", "Reintentar", "Tentar de novo", "Повторить", "Tekrar dene"},
        {"Exit", "Keluar", "Salir", "Sair", "Выход", "Çıkış"},
        {"Select", "Pilih", "Elegir", "Selecionar", "Выбрать", "Seç"},
        {"Display name (optional)", "Nama tampilan (opsional)", "Nombre visible (opcional)", "Nome de exibição (opcional)", "Отображаемое имя (необязательно)", "Görünen ad (isteğe bağlı)"},
        {"Password", "Kata sandi", "Contraseña", "Senha", "Пароль", "Şifre"},
        {"enter password", "masukkan kata sandi", "escribe la contraseña", "digite a senha", "введите пароль", "şifreyi girin"},
        {"your name", "nama Anda", "tu nombre", "seu nome", "ваше имя", "adınız"},
        {"Show password", "Tampilkan kata sandi", "Mostrar contraseña", "Mostrar senha", "Показать пароль", "Şifreyi göster"},
        {"Create account", "Buat akun", "Crear cuenta", "Criar conta", "Создать аккаунт", "Hesap oluştur"},
        {"Log in", "Masuk", "Iniciar sesión", "Entrar", "Войти", "Giriş yap"},
        {"Have an account? Log in", "Sudah punya akun? Masuk", "¿Ya tienes cuenta? Inicia sesión", "Já tem conta? Entre", "Есть аккаунт? Войти", "Hesabınız var mı? Giriş yapın"},
        {"No account? Register", "Belum punya akun? Daftar", "¿Sin cuenta? Regístrate", "Sem conta? Cadastre-se", "Нет аккаунта? Регистрация", "Hesabınız yok mu? Kayıt olun"},
        {"Cannot view: ", "Tidak bisa melihat: ", "No se puede ver: ", "Não foi possível ver: ", "Не удалось открыть: ", "Görüntülenemedi: "},
        {"Loading photo...", "Memuat foto...", "Cargando foto...", "Carregando foto...", "Загрузка фото...", "Fotoğraf yükleniyor..."},
        {"Playing...", "Memutar...", "Reproduciendo...", "Reproduzindo...", "Воспроизведение...", "Oynatılıyor..."},
        {"Play error: ", "Gagal memutar: ", "Error de reproducción: ", "Erro de reprodução: ", "Ошибка воспроизведения: ", "Oynatma hatası: "},
        {"Buffering...", "Buffering...", "Cargando búfer...", "Carregando buffer...", "Буферизация...", "Arabelleğe alınıyor..."},
        {"Resume", "Lanjut", "Reanudar", "Continuar", "Продолжить", "Devam"},
        {"Pause", "Jeda", "Pausa", "Pausar", "Пауза", "Duraklat"},
        {"Stop", "Berhenti", "Detener", "Parar", "Стоп", "Durdur"},
        {"7: full screen", "7: layar penuh", "7: pantalla completa", "7: tela cheia", "7: весь экран", "7: tam ekran"},
        {"Filter: ", "Filter: ", "Filtro: ", "Filtro: ", "Фильтр: ", "Filtre: "},
        {"Log in first, then type it again.", "Masuk dulu, lalu ketik lagi.", "Inicia sesión primero y vuelve a escribirlo.", "Entre primeiro e digite de novo.", "Сначала войдите, затем введите снова.", "Önce giriş yapın, sonra tekrar yazın."},
        {"Could not unlock. Try logging in again.", "Gagal membuka. Coba masuk lagi.", "No se pudo desbloquear. Inicia sesión de nuevo.", "Não foi possível desbloquear. Entre novamente.", "Не удалось открыть. Войдите снова.", "Açılamadı. Tekrar giriş yapın."},
        {"Admin unlocked.", "Admin terbuka.", "Admin desbloqueado.", "Admin desbloqueado.", "Режим админа включён.", "Yönetici açıldı."},
        {"Wrong sequence.", "Urutan salah.", "Secuencia incorrecta.", "Sequência incorreta.", "Неверная последовательность.", "Yanlış dizi."},
        {"Connection error: ", "Kesalahan koneksi: ", "Error de conexión: ", "Erro de conexão: ", "Ошибка соединения: ", "Bağlantı hatası: "},
        {"Photos", "Foto", "Fotos", "Fotos", "Фото", "Fotoğraflar"},
        {"Loading...", "Memuat...", "Cargando...", "Carregando...", "Загрузка...", "Yükleniyor..."},
        {"Refresh", "Segarkan", "Actualizar", "Atualizar", "Обновить", "Yenile"},
        {"Get", "Unduh", "Obtener", "Baixar", "Скачать", "İndir"},
        {"View", "Lihat", "Ver", "Ver", "Смотреть", "Görüntüle"},
        {"Play", "Putar", "Reproducir", "Reproduzir", "Играть", "Oynat"},
        {"Ask", "Tanya", "Preguntar", "Perguntar", "Спросить", "Sor"},
        {"Pick file", "Pilih file", "Elegir archivo", "Escolher arquivo", "Выбрать файл", "Dosya seç"},
        {"Nothing here yet.", "Belum ada isi.", "Aún no hay nada.", "Nada aqui ainda.", "Пока пусто.", "Henüz bir şey yok."},
        {"Log in or create an account to publish files. Anyone can publish.", "Masuk atau buat akun untuk menerbitkan file. Siapa saja boleh.", "Inicia sesión o crea una cuenta para publicar archivos. Cualquiera puede.", "Entre ou crie uma conta para publicar arquivos. Qualquer pessoa pode.", "Войдите или создайте аккаунт, чтобы публиковать файлы. Может любой.", "Dosya yayınlamak için giriş yapın veya hesap oluşturun. Herkes yayınlayabilir."},
        {"Ask the AI anything.\nPress Ask or key 5 to type a question.", "Tanyakan apa saja ke AI.\nTekan Tanya atau tombol 5 untuk mengetik.", "Pregunta lo que quieras a la IA.\nPulsa Preguntar o la tecla 5.", "Pergunte qualquer coisa à IA.\nPressione Perguntar ou a tecla 5.", "Спросите ИИ о чём угодно.\nНажмите «Спросить» или клавишу 5.", "Yapay zekaya istediğinizi sorun.\nSor'a veya 5 tuşuna basın."},
        {"Save to phone", "Simpan ke ponsel", "Guardar en el teléfono", "Salvar no celular", "Сохранить на телефон", "Telefona kaydet"},
        {"View photo", "Lihat foto", "Ver foto", "Ver foto", "Смотреть фото", "Fotoğrafı gör"},
        {"Watch video", "Tonton video", "Ver video", "Assistir vídeo", "Смотреть видео", "Videoyu izle"},
        {"Play music", "Putar musik", "Reproducir música", "Tocar música", "Слушать музыку", "Müziği çal"},
        {"By ", "Oleh ", "Por ", "Por ", "Автор: ", "Yükleyen: "},
        {"Delete", "Hapus", "Eliminar", "Excluir", "Удалить", "Sil"},
        {"Ban poster", "Blokir pengunggah", "Bloquear autor", "Bloquear autor", "Заблокировать автора", "Yükleyeni engelle"},
        {"No description.", "Tidak ada deskripsi.", "Sin descripción.", "Sem descrição.", "Нет описания.", "Açıklama yok."},
        {"Account: ", "Akun: ", "Cuenta: ", "Conta: ", "Аккаунт: ", "Hesap: "},
        {"Log in / Register", "Masuk / Daftar", "Iniciar sesión / Registro", "Entrar / Cadastrar", "Вход / Регистрация", "Giriş / Kayıt"},
        {"Intro / How to use", "Pengenalan / Cara pakai", "Introducción / Cómo usar", "Introdução / Como usar", "Введение / Как пользоваться", "Tanıtım / Nasıl kullanılır"},
        {"Language: ", "Bahasa: ", "Idioma: ", "Idioma: ", "Язык: ", "Dil: "},
        {"Theme (day/night, color)", "Tema (siang/malam, warna)", "Tema (día/noche, color)", "Tema (dia/noite, cor)", "Тема (день/ночь, цвет)", "Tema (gündüz/gece, renk)"},
        {"Close", "Tutup", "Cerrar", "Fechar", "Закрыть", "Kapat"},
        {"Downloading...", "Mengunduh...", "Descargando...", "Baixando...", "Скачивание...", "İndiriliyor..."},
        {"Saved: ", "Tersimpan: ", "Guardado: ", "Salvo: ", "Сохранено: ", "Kaydedildi: "},
        {"\nOpen File manager and select the file to install.", "\nBuka File manager dan pilih file untuk memasang.", "\nAbre el Administrador de archivos y elige el archivo para instalar.", "\nAbra o Gerenciador de arquivos e escolha o arquivo para instalar.", "\nОткройте Диспетчер файлов и выберите файл для установки.", "\nDosya yöneticisini açıp kurulacak dosyayı seçin."},
        {"Could not save to the phone.", "Gagal menyimpan ke ponsel.", "No se pudo guardar en el teléfono.", "Não foi possível salvar no celular.", "Не удалось сохранить на телефон.", "Telefona kaydedilemedi."},
        {"Download error: ", "Gagal mengunduh: ", "Error de descarga: ", "Erro de download: ", "Ошибка загрузки: ", "İndirme hatası: "},
        {"Deleting...", "Menghapus...", "Eliminando...", "Excluindo...", "Удаление...", "Siliniyor..."},
        {"Delete failed: ", "Gagal menghapus: ", "No se pudo eliminar: ", "Falha ao excluir: ", "Не удалось удалить: ", "Silinemedi: "},
        {"no permission", "tidak ada izin", "sin permiso", "sem permissão", "нет прав", "yetki yok"},
        {"Working...", "Memproses...", "Procesando...", "Processando...", "Обработка...", "İşleniyor..."},
        {"Poster banned.", "Pengunggah diblokir.", "Autor bloqueado.", "Autor bloqueado.", "Автор заблокирован.", "Yükleyen engellendi."},
        {"Ban failed: ", "Gagal memblokir: ", "No se pudo bloquear: ", "Falha ao bloquear: ", "Не удалось заблокировать: ", "Engellenemedi: "},
        {"Ask AI", "Tanya AI", "Preguntar a la IA", "Perguntar à IA", "Спросить ИИ", "Yapay zekaya sor"},
        {"Too many questions, please wait a bit.", "Terlalu banyak pertanyaan, tunggu sebentar.", "Demasiadas preguntas, espera un poco.", "Muitas perguntas, aguarde um pouco.", "Слишком много вопросов, подождите.", "Çok fazla soru, biraz bekleyin."},
        {"AI is busy, try again later.", "AI sedang sibuk, coba lagi nanti.", "La IA está ocupada, inténtalo más tarde.", "A IA está ocupada, tente mais tarde.", "ИИ занят, попробуйте позже.", "Yapay zeka meşgul, sonra tekrar deneyin."},
        {"Cannot reach the AI: ", "AI tidak dapat dihubungi: ", "No se puede conectar con la IA: ", "Não foi possível acessar a IA: ", "ИИ недоступен: ", "Yapay zekaya ulaşılamıyor: "},
        {"Search", "Cari", "Buscar", "Buscar", "Поиск", "Ara"},
        {"Delete this item?", "Hapus item ini?", "¿Eliminar este elemento?", "Excluir este item?", "Удалить этот элемент?", "Bu öğe silinsin mi?"},
        {"Ban this user?", "Blokir pengguna ini?", "¿Bloquear a este usuario?", "Bloquear este usuário?", "Заблокировать пользователя?", "Bu kullanıcı engellensin mi?"},
    };
}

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
