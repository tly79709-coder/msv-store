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

