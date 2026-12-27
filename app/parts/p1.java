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

