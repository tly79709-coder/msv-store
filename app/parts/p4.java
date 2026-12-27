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
