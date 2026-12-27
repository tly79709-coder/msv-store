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

