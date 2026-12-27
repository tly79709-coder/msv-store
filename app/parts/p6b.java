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
