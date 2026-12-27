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

