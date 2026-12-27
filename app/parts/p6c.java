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
