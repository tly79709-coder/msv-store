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
