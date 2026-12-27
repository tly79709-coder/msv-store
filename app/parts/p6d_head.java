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
