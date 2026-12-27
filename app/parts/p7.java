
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
