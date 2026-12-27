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

    // ================= tro chuyen (1-1, nhom, MSVAi) =================
    static boolean isGrp(String p) { return p != null && p.length() == 11 && p.charAt(0) == 'g'; }
    static String clipText = "";
    static void heart(Graphics g, int cx, int cy, int s, int col) {
        g.setColor(col); int r = s / 2;
        g.fillArc(cx - r, cy - r + 1, r, r, 0, 360); g.fillArc(cx, cy - r + 1, r, r, 0, 360);
        g.fillTriangle(cx - r + 1, cy - r / 2 + 2, cx + r - 1, cy - r / 2 + 2, cx, cy + r);
    }
    static void iconClip(Graphics g, int cx, int cy, int col) { g.setColor(col); g.drawArc(cx - 9, cy - 9, 18, 18, 0, 360); g.fillRect(cx - 5, cy - 1, 11, 3); g.fillRect(cx - 1, cy - 5, 3, 11); }
    static void iconPeople(Graphics g, int cx, int cy, int col) {
        g.setColor(col); g.fillArc(cx - 9, cy - 9, 8, 8, 0, 360); g.fillArc(cx + 1, cy - 9, 8, 8, 0, 360);
        g.fillArc(cx - 12, cy - 1, 14, 14, 0, 180); g.fillArc(cx - 2, cy - 1, 14, 14, 0, 180);
    }
    static void iconMail(Graphics g, int cx, int cy, int col) { g.setColor(col); g.drawRect(cx - 9, cy - 6, 18, 12); g.drawLine(cx - 9, cy - 6, cx, cy + 1); g.drawLine(cx + 9, cy - 6, cx, cy + 1); }
    static void dots3(Graphics g, int cx, int cy, int col) { g.setColor(col); for (int i = -1; i <= 1; i++) g.fillArc(cx - 2, cy + i * 6 - 2, 4, 4, 0, 360); }

    /** Gui mot tin (chat 1-1 va nhom). Tra ve phan hoi cua may chu. */
    String sendRaw(String peer, String text, String att) throws IOException {
        String body = "text=" + enc(text) + (att.length() > 0 ? "&att=" + enc(att) : "");
        if (isGrp(peer)) return postForm("/api/grp/send?g=" + enc(peer), body).trim();
        return postForm("/api/dm/send", "to=" + enc(peer) + "&" + body).trim();
    }
    /** Danh ba: nguoi dang theo doi + nguoi da nhan tin. */
    Vector fetchContacts() {
        Vector rows = new Vector(); java.util.Hashtable seen = new java.util.Hashtable();
        try {
            String[] ln = split(str(getApi("/api/follows?uid=" + enc(uid) + "&kind=following", true)), '\n');
            for (int i = 1; i < ln.length; i++) { String[] f = split(ln[i].trim(), '|'); if (f.length >= 2 && f[0].length() == 12 && seen.get(f[0]) == null) { seen.put(f[0], "1"); rows.addElement(new String[] {f[0], f[1], "", f.length > 2 ? f[2] : ""}); } }
        } catch (Throwable t) {}
        try {
            Vector v = fetchInbox();
            for (int i = 0; i < v.size(); i++) { Entry e = (Entry) v.elementAt(i); if (e.id.length() == 12 && !e.id.equals(uid) && seen.get(e.id) == null) { seen.put(e.id, "1"); rows.addElement(new String[] {e.id, e.title, "", e.avUrl}); } }
        } catch (Throwable t) {}
        return rows;
    }
    void newMessage(final Runnable back) {
        if (token.length() == 0) { showAuth(false); return; }
        final RowsCanvas rc = new RowsCanvas(this, tr("Tin nhắn mới", "New message"), true, null, back);
        rc.empty = tr("Chưa có ai. Bấm Tìm để tìm người và kết bạn.", "Nobody yet. Press Find to look for people.");
        rc.extraLabel = tr("Tìm", "Find");
        rc.cb = new RowPick() { public void on(String[] r) { openChat(r[0], r[1], r.length > 3 ? r[3] : "", back); }};
        rc.extra = new Runnable() { public void run() { findPeople(new RowPick() { public void on(String[] r) { openChat(r[0], r[1], r.length > 3 ? r[3] : "", back); }}, new Runnable() { public void run() { display.setCurrent(rc); }}); }};
        display.setCurrent(rc);
        new Thread(new Runnable() { public void run() { rc.setRows(fetchContacts()); }}).start();
    }
    void newGroup(final Runnable back) {
        if (token.length() == 0) { showAuth(false); return; }
        showBox2(tr("Tên nhóm", "Group name"), "", 30, TextField.ANY, new TextDone() { public void done(String gn) {
            final String nm = gn.trim().length() > 0 ? gn.trim() : tr("Nhóm mới", "New group");
            final RowsCanvas wait = new RowsCanvas(StoreMIDlet.this, nm, true, null, back); wait.leftLabel = ""; display.setCurrent(wait);
            new Thread(new Runnable() { public void run() {
                final Vector cs = fetchContacts();
                if (cs.size() == 0) { wait.empty = tr("Hãy theo dõi vài người trước (vào Chat > Tìm người).", "Follow a few people first (Chat > Find people)."); wait.setRows(cs); return; }
                String[] lab = new String[cs.size()]; final boolean[] on = new boolean[cs.size()];
                for (int i = 0; i < lab.length; i++) lab[i] = ((String[]) cs.elementAt(i))[1];
                final MultiCanvas[] mc = new MultiCanvas[1];
                mc[0] = new MultiCanvas(StoreMIDlet.this, tr("Chọn thành viên", "Choose members"), lab, on, false, new Runnable() { public void run() {
                    StringBuffer sb = new StringBuffer(); int n = 0;
                    for (int i = 0; i < on.length; i++) if (on[i]) { if (n > 0) sb.append(','); sb.append(((String[]) cs.elementAt(i))[0]); n++; }
                    if (n == 0) return;
                    display.setCurrent(wait); wait.busy = true; wait.setRows(new Vector()); wait.busy = true; wait.repaint();
                    final String mem = sb.toString();
                    new Thread(new Runnable() { public void run() {
                        try { String r = postForm("/api/grp/new", "name=" + enc(nm) + "&m=" + enc(mem)).trim();
                            if (r.startsWith("ok|")) { openChat(r.substring(3), nm, "", back); return; }
                            wait.empty = upMsg(r);
                        } catch (Throwable t) { wait.empty = lost(); }
                        wait.setRows(new Vector());
                    }}).start();
                }}, back);
                display.setCurrent(mc[0]);
            }}).start();
        }}, null);
    }

    class ChatCanvas extends Canvas implements Runnable {
        StoreMIDlet m; String peer, name, av, prefill; Runnable back; Vector msgs = new Vector(), pend = new Vector();
        String cursor = "", status = "", sig = ""; boolean alive = true, mine, grp, stick = true, drag, owner; Msg vm; int vs; int sel = -1, scroll, py, base, total, lmi = -1, localN; long peerRead; Image peerImg;
        final Object sendLock = new Object();
        static final int CB = 30;
        class Msg { boolean me, up; String text = "", att = "", id = "", who = "", label = ""; long ts; Image img; Vector ls; int lw, st; }
        ChatCanvas(StoreMIDlet m, String peer, String name, String av, String prefill, Runnable back) {
            this.m = m; this.peer = peer; this.name = name.length() > 0 ? name : peer; this.av = av; this.prefill = prefill; this.back = back; setFullScreenMode(true);
            mine = peer.equals("msvai"); grp = isGrp(peer);
            new Thread(this).start();
            if (prefill.length() > 0) compose(prefill);
        }
        public void run() {
            if (av.length() > 0) { try { peerImg = avFrom(getUrl(av), 26); } catch (Throwable t) {} }
            while (alive) { try { pull(false); } catch (Throwable t) {} try { Thread.sleep(5000); } catch (Exception e) {} while (alive && !isShown()) { try { Thread.sleep(1500); } catch (Exception e) {} } }
        }
        void note(final String s) { status = s; repaint(); new Thread(new Runnable() { public void run() { try { Thread.sleep(2600); } catch (Exception e) {} if (status.equals(s)) { status = ""; repaint(); } }}).start(); }
        boolean hasId(Vector v, String id) { for (int i = 0; i < v.size(); i++) if (((Msg) v.elementAt(i)).id.equals(id)) return true; return false; }
        void pull(boolean older) {
            try {
                String path = (grp ? "/api/grp/chat?g=" : "/api/dm/chat?uid=") + enc(peer) + (older && cursor.length() > 0 ? "&cursor=" + enc(cursor) : "");
                String[] ln = split(str(getApi(path, true)), '\n');
                if (ln.length == 0 || !ln[0].startsWith("ok")) { status = ln.length > 0 && ln[0].indexOf("auth") > 0 ? tr("Hãy đăng nhập.", "Please log in.") : ln.length > 0 && ln[0].indexOf("noperm") > 0 ? tr("Bạn không còn trong nhóm này.", "You are no longer in this group.") : lost(); repaint(); return; }
                String[] hd = split(ln[0], '|'); String c = hd.length > 1 ? hd[1] : ""; if (hd.length > 2) peerRead = lnum(hd[2]);
                Vector nv = new Vector();
                for (int i = ln.length - 1; i >= 1; i--) {
                    String[] f = split(ln[i], '|'); if (f.length < 5) continue;
                    Msg x = new Msg(); x.me = f[0].equals("me"); x.text = unNl(f[1]); x.att = f[2]; x.ts = lnum(f[3]); x.id = f[4]; if (f.length > 5) x.who = f[5];
                    for (int k = 0; k < msgs.size(); k++) { Msg o = (Msg) msgs.elementAt(k); if (o.id.equals(x.id)) { x.img = o.img; break; } }
                    nv.addElement(x);
                }
                if (older) { Vector all = new Vector(); for (int i = 0; i < nv.size(); i++) all.addElement(nv.elementAt(i)); for (int i = 0; i < msgs.size(); i++) all.addElement(msgs.elementAt(i)); msgs = all; cursor = c; }
                else {
                    long now = System.currentTimeMillis();
                    for (int i = pend.size() - 1; i >= 0; i--) { Msg p = (Msg) pend.elementAt(i); if (p.st == 0 && (hasId(nv, p.id) || now - p.ts > 120000)) pend.removeElementAt(i); }
                    for (int i = 0; i < pend.size(); i++) nv.addElement(pend.elementAt(i));
                    StringBuffer sg = new StringBuffer(); sg.append(peerRead).append('/');
                    for (int i = 0; i < nv.size(); i++) { Msg x = (Msg) nv.elementAt(i); sg.append(x.id).append(x.st); }
                    if (sg.toString().equals(sig)) return;
                    sig = sg.toString(); msgs = nv; cursor = c; if (sel < 0) stick = true; else if (sel >= msgs.size()) sel = -1;
                }
                repaint();
                for (int i = Math.max(0, msgs.size() - 6); i < msgs.size(); i++) { final Msg x = (Msg) msgs.elementAt(i); if (x.att.length() > 0 && x.img == null && isImg(x.att)) { x.img = loadImg(x.att, 100, 80); repaint(); } }
            } catch (Throwable t) { status = lost(); repaint(); }
        }
        boolean isImg(String u) { String e = extOf(u); return e.equals("jpg") || e.equals("jpeg") || e.equals("png") || e.equals("gif"); }
        boolean isHeart(Msg x) { return x.att.length() == 0 && !x.up && x.text.equals("\u2764"); }
        String draft = "";
        void emoji() { m.display.setCurrent(new EmojiPicker(m, new EmoDone() { public void done(int idx) { draft = draft + Emo.tok(idx); m.display.setCurrent(ChatCanvas.this); repaint(); }}, new Runnable() { public void run() { m.display.setCurrent(ChatCanvas.this); }})); }
        void sendDraft() { String t0 = draft.trim(); if (t0.length() == 0) { compose(""); return; } draft = ""; send(t0, ""); }
        void compose(String pre) { m.showBox2(tr("Tin nhắn", "Message") + (mine || grp ? "" : tr(" (@MSVAi để hỏi AI)", " (@MSVAi to ask the AI)")), pre, 1500, TextField.ANY, new TextDone() { public void done(String s) { m.display.setCurrent(ChatCanvas.this); draft = ""; send(s.trim(), ""); }}, this); }
        Msg local(String text, String att) { Msg x = new Msg(); x.me = true; x.text = text; x.att = att; x.id = "l" + (++localN); x.ts = System.currentTimeMillis(); x.st = 1; return x; }
        void queue(Msg x) { pend.addElement(x); msgs.addElement(x); stick = true; sel = -1; repaint(); }
        void send(String text, String att) {
            if (text.length() == 0 && att.length() == 0) return;
            Msg x = local(text, att); queue(x); deliver(x);
        }
        void deliver(final Msg x) {
            x.st = 1; status = mine || x.text.indexOf("@MSVAi") >= 0 ? tr("MSVAi đang trả lời...", "MSVAi is replying...") : ""; repaint();
            new Thread(new Runnable() { public void run() {
                synchronized (sendLock) {
                    try { String r = sendRaw(peer, x.text, x.att);
                        if (r.startsWith("ok")) { String[] f = split(r, '|'); if (f.length > 1 && f[1].length() > 0) x.id = f[1]; x.st = 0; status = ""; }
                        else { x.st = 2; status = upMsg(r); }
                    } catch (Throwable t) { x.st = 2; status = lost(); }
                }
                sig = ""; repaint(); pull(false);
            }}).start();
        }
        void sendFile() {
            m.display.setCurrent(new FileCanvas(m, tr("Gửi ảnh / video / nhạc", "Send photo / video / music"), new String[] {"jpg", "jpeg", "png", "gif", "3gp", "mp4", "mp3", "amr", "mid"}, new FilePick() { public void picked(final String p) {
                m.display.setCurrent(ChatCanvas.this);
                final Msg x = local("", ""); x.up = true; x.label = extOf(p); queue(x);
                new Thread(new Runnable() { public void run() {
                    try {
                        String e = extOf(p); String key;
                        if (e.equals("jpg") || e.equals("jpeg") || e.equals("png")) { byte[] raw = thumbPng(p, 240, 320, false); key = uploadImg(raw, "png"); try { x.img = fit(Image.createImage(raw, 0, raw.length), 100, 80); } catch (Throwable t2) {} }
                        else key = uploadImg(readFile(p, 4 * 1024 * 1024), e);
                        x.att = key; x.up = false; deliver(x);
                    } catch (Throwable t) { x.up = false; x.st = 2; status = t instanceof IOException && t.getMessage() != null && !(t instanceof FileFail) ? t.getMessage() : lost(); repaint(); }
                }}).start(); }}, new Runnable() { public void run() { m.display.setCurrent(ChatCanvas.this); }}));
        }
        void menu() {
            final Vector it = new Vector(), ac = new Vector();
            it.addElement(tr("Soạn tin nhắn", "Write a message")); ac.addElement("new");
            it.addElement(tr("Gửi ảnh / video / nhạc", "Send photo / video / music")); ac.addElement("file");
            it.addElement(tr("Gửi tim", "Send a heart")); ac.addElement("heart");
            if (clipText.length() > 0) { it.addElement(tr("Dán nội dung đã sao chép", "Paste copied text")); ac.addElement("paste"); }
            it.addElement(tr("Tin cũ hơn", "Older messages")); ac.addElement("older");
            it.addElement(tr("Xóa lịch sử (phía tôi)", "Clear history (mine)")); ac.addElement("clear");
            if (mine) { it.addElement(tr("Xóa bộ nhớ MSVAi", "Wipe MSVAi memory")); ac.addElement("wipe"); }
            if (grp) { it.addElement(tr("Thành viên nhóm", "Group members")); ac.addElement("members"); it.addElement(tr("Thêm thành viên", "Add a member")); ac.addElement("add"); it.addElement(tr("Rời nhóm", "Leave group")); ac.addElement("leave"); }
            else if (!mine) { it.addElement(tr("Xem hồ sơ", "View profile")); ac.addElement("profile"); }
            String[] a = new String[it.size()]; it.copyInto(a);
            m.display.setCurrent(new ChooseCanvas(m, name, a, -1, new Pick() { public void on(int i) {
                String c = (String) ac.elementAt(i); m.display.setCurrent(ChatCanvas.this);
                if (c.equals("new")) compose(draft); else if (c.equals("file")) sendFile(); else if (c.equals("heart")) send("\u2764", "");
                else if (c.equals("paste")) compose(clipText);
                else if (c.equals("older")) { new Thread(new Runnable() { public void run() { pull(true); }}).start(); }
                else if (c.equals("clear")) clearHist("me"); else if (c.equals("wipe")) clearHist("all");
                else if (c.equals("members")) members(false); else if (c.equals("add")) members(true); else if (c.equals("leave")) leave();
                else m.display.setCurrent(new ProfileCanvas(m, peer, new Runnable() { public void run() { m.display.setCurrent(ChatCanvas.this); }}));
            }}, new Runnable() { public void run() { m.display.setCurrent(ChatCanvas.this); }}));
        }
        void clearHist(final String mode) {
            status = tr("Đang xóa...", "Deleting..."); repaint();
            new Thread(new Runnable() { public void run() { try { post(grp ? "/api/grp/clear?g=" + enc(peer) : "/api/dm/del?uid=" + enc(peer) + "&mode=" + mode, new byte[0], "application/octet-stream", true); } catch (Throwable t) { status = lost(); } msgs = new Vector(); pend = new Vector(); sig = ""; status = ""; repaint(); }}).start();
        }
        void members(final boolean add) {
            final RowsCanvas rc = new RowsCanvas(m, add ? tr("Thêm vào nhóm", "Add to group") : tr("Thành viên", "Members"), true, null, new Runnable() { public void run() { m.display.setCurrent(ChatCanvas.this); }});
            m.display.setCurrent(rc);
            new Thread(new Runnable() { public void run() {
                Vector rows = new Vector(); java.util.Hashtable have = new java.util.Hashtable();
                try {
                    String[] ln = split(str(getApi("/api/grp/info?g=" + enc(peer), true)), '\n');
                    if (ln.length > 0 && ln[0].startsWith("ok")) { String[] h0 = split(ln[0], '|'); owner = h0.length > 2 && h0[2].equals(uid); }
                    for (int i = 1; i < ln.length; i++) { String[] f = split(ln[i].trim(), '|'); if (f.length >= 2) { have.put(f[0], "1"); if (!add) rows.addElement(new String[] {f[0], f[1], f[0].equals(uid) ? tr("Bạn", "You") : "", f.length > 2 ? f[2] : ""}); } }
                    if (add) {
                        if (!owner) { rc.empty = tr("Chỉ chủ nhóm mới thêm được thành viên.", "Only the group owner can add members."); }
                        else { Vector cs = fetchContacts(); for (int i = 0; i < cs.size(); i++) { String[] r = (String[]) cs.elementAt(i); if (have.get(r[0]) == null) rows.addElement(r); } if (rows.size() == 0) rc.empty = tr("Không còn ai để thêm.", "Nobody left to add."); }
                    }
                } catch (Throwable t) { rc.empty = lost(); }
                rc.cb = new RowPick() { public void on(final String[] r) {
                    if (!add) { m.display.setCurrent(new ProfileCanvas(m, r[0], new Runnable() { public void run() { m.display.setCurrent(rc); }})); return; }
                    m.display.setCurrent(ChatCanvas.this); status = tr("Đang thêm...", "Adding..."); repaint();
                    new Thread(new Runnable() { public void run() { try { String rr = post("/api/grp/add?g=" + enc(peer) + "&u=" + enc(r[0]), new byte[0], "application/octet-stream", true).trim(); note(rr.startsWith("ok") ? tr("Đã thêm ", "Added ") + r[1] : upMsg(rr)); } catch (Throwable t) { note(lost()); } }}).start();
                }};
                rc.setRows(rows);
            }}).start();
        }
        void leave() {
            String[] a = {tr("Rời nhóm", "Leave group"), tr("Hủy", "Cancel")};
            m.display.setCurrent(new ChooseCanvas(m, tr("Rời nhóm này?", "Leave this group?"), a, 1, new Pick() { public void on(int i) {
                if (i != 0) { m.display.setCurrent(ChatCanvas.this); return; }
                m.display.setCurrent(ChatCanvas.this); status = tr("Đang rời nhóm...", "Leaving..."); repaint();
                new Thread(new Runnable() { public void run() { try { post("/api/grp/leave?g=" + enc(peer), new byte[0], "application/octet-stream", true); alive = false; back.run(); } catch (Throwable t) { note(lost()); } }}).start();
            }}, new Runnable() { public void run() { m.display.setCurrent(ChatCanvas.this); }}));
        }
        void delMsg(final Msg x, final boolean forAll) {
            msgs.removeElement(x); pend.removeElement(x); sel = -1; sig = ""; repaint();
            if (x.id.startsWith("l") && x.st != 0) return;
            new Thread(new Runnable() { public void run() { try {
                post((grp ? "/api/grp/delmsg?g=" + enc(peer) : "/api/dm/delmsg?uid=" + enc(peer)) + "&id=" + enc(x.id) + (forAll ? "" : "&mode=me"), new byte[0], "application/octet-stream", true);
            } catch (Throwable t) { note(lost()); } }}).start();
        }
        void forward(final Msg x) {
            final RowsCanvas rc = new RowsCanvas(m, tr("Chuyển tiếp tới", "Forward to"), true, null, new Runnable() { public void run() { m.display.setCurrent(ChatCanvas.this); }});
            rc.cb = new RowPick() { public void on(final String[] r) {
                m.display.setCurrent(ChatCanvas.this); status = tr("Đang chuyển tiếp...", "Forwarding..."); repaint();
                new Thread(new Runnable() { public void run() { try { String rr = sendRaw(r[0], x.text, x.att); note(rr.startsWith("ok") ? tr("Đã chuyển tiếp.", "Forwarded.") : upMsg(rr)); } catch (Throwable t) { note(lost()); } if (r[0].equals(peer)) { sig = ""; pull(false); } }}).start();
            }};
            m.display.setCurrent(rc);
            new Thread(new Runnable() { public void run() {
                Vector rows = new Vector();
                try { Vector v = fetchInbox(); for (int i = 0; i < v.size(); i++) { Entry e = (Entry) v.elementAt(i); if (!e.id.startsWith("_")) rows.addElement(new String[] {e.id, e.title, "", e.avUrl}); } } catch (Throwable t) { rc.empty = lost(); }
                rc.setRows(rows);
            }}).start();
        }
        void openMsg() {
            if (sel < 0 || sel >= msgs.size()) { compose(draft); return; }
            final Msg x = (Msg) msgs.elementAt(sel);
            final Vector it = new Vector(), ac = new Vector();
            if (x.att.length() > 0 && !x.up) { it.addElement(tr("Mở tệp đính kèm", "Open attachment")); ac.addElement("open"); }
            if (x.st == 2 && (x.text.length() > 0 || x.att.length() > 0)) { it.addElement(tr("Gửi lại", "Resend")); ac.addElement("resend"); }
            if (x.text.length() > 0) { it.addElement(tr("Sao chép", "Copy")); ac.addElement("copy"); }
            if (x.st == 0 && (x.text.length() > 0 || x.att.length() > 0)) { it.addElement(tr("Chuyển tiếp / chia sẻ", "Forward / share")); ac.addElement("fwd"); }
            it.addElement(tr("Xóa phía tôi", "Delete for me")); ac.addElement("delme");
            if (x.me && x.st == 0) { it.addElement(tr("Thu hồi (xóa cả hai bên)", "Unsend (delete for everyone)")); ac.addElement("delall"); }
            if (!x.me && !mine) { it.addElement(tr("Báo cáo tin nhắn", "Report message")); ac.addElement("rpt"); }
            it.addElement(tr("Soạn tin mới", "New message")); ac.addElement("new");
            String[] a = new String[it.size()]; it.copyInto(a);
            m.display.setCurrent(new ChooseCanvas(m, tr("Tin nhắn", "Message"), a, -1, new Pick() { public void on(int i) {
                String c = (String) ac.elementAt(i); m.display.setCurrent(ChatCanvas.this);
                if (c.equals("rpt")) { m.report("msg", x.id, grp ? "" : peer, x.text.length() > 0 ? x.text : x.att, ChatCanvas.this); return; }
                if (c.equals("open")) { String e = extOf(x.att); final Runnable bk = new Runnable() { public void run() { m.display.setCurrent(ChatCanvas.this); }};
                    if (isImg(x.att)) m.display.setCurrent(new PhotoCanvas(m, x.att, name, bk)); else m.display.setCurrent(new MediaCanvas(m, x.att, name, e, e.equals("3gp") || e.equals("mp4"), bk)); }
                else if (c.equals("resend")) deliver(x);
                else if (c.equals("copy")) { clipText = x.text; note(tr("Đã sao chép.", "Copied.")); }
                else if (c.equals("fwd")) forward(x);
                else if (c.equals("delme")) delMsg(x, false);
                else if (c.equals("delall")) delMsg(x, true);
                else compose(draft);
            }}, new Runnable() { public void run() { m.display.setCurrent(ChatCanvas.this); }}));
        }
        // ---- ve ----
        String tick(Msg x) {
            if (!x.me || mine) return "";
            if (x.st == 1) return tr("Đang gửi...", "Sending...");
            if (x.st == 2) return tr("Chưa gửi được - bấm để gửi lại", "Not sent - tap to retry");
            if (!grp && peerRead > 0 && x.ts <= peerRead) return tr("Đã xem", "Seen");
            return tr("Đã gửi", "Sent");
        }
        int bubbleH(Msg x, Font f, int maxW) {
            if (isHeart(x)) return 34;
            if (x.ls == null || x.lw != maxW) { x.ls = wrapLines(f, x.text.length() > 0 ? x.text : " ", maxW - 14); x.lw = maxW; }
            int hh = (x.text.length() > 0 ? x.ls.size() * f.getHeight() : 0) + 10;
            if (x.att.length() > 0 || x.up) hh += x.img != null ? x.img.getHeight() + 4 : 22;
            if (grp && !x.me && x.who.length() > 0) hh += f.getHeight();
            return hh;
        }
        int hOf(int i, Font f, int maxW) { Msg x = (Msg) msgs.elementAt(i); return bubbleH(x, f, maxW) + (i == lmi && tick(x).length() > 0 ? f.getHeight() + 2 : 0); }
        void openView() {
            Msg x = null;
            if (sel >= 0 && sel < msgs.size()) x = (Msg) msgs.elementAt(sel);
            else for (int i = msgs.size() - 1; i >= 0; i--) { Msg y = (Msg) msgs.elementAt(i); if (y.text.length() > 0) { x = y; break; } }
            if (x == null || x.text.length() == 0) return;
            vm = x; vs = 0; repaint();
        }
        void paintView(Graphics g, int w, int h) {
            Font f = fM(); int lh = f.getHeight() + 2;
            g.setColor(BG); g.fillRect(0, 0, w, h);
            gradient(g, 0, 0, w, 30, H1, H2); g.setColor(0xFFFFFF); g.setFont(fB());
            g.drawString(vm.me ? tr("Tin của bạn", "Your message") : (vm.who.length() > 0 ? vm.who : name), 8, 15 - fB().getHeight() / 2, Graphics.TOP | Graphics.LEFT);
            Vector ls = wrapLines(f, vm.text, w - 16); int vh = h - 30 - 22, tot = ls.size() * lh + 8;
            int max = Math.max(0, tot - vh); if (vs > max) vs = max; if (vs < 0) vs = 0;
            g.setClip(0, 30, w, vh); g.setColor(TXT); g.setFont(f);
            for (int i = 0; i < ls.size(); i++) { int yy = 34 + i * lh - vs; if (yy + lh < 30 || yy > 30 + vh) continue; Emo.drawG(g, (String) ls.elementAt(i), 8, yy); }
            g.setClip(0, 0, w, h);
            if (max > 0) { int bh = Math.max(12, vh * vh / tot), by = 30 + (vh - bh) * vs / max; g.setColor(DIV); g.fillRect(w - 4, 30, 3, vh); g.setColor(ACC); g.fillRect(w - 4, by, 3, bh); }
            softkeys(g, w, h, null, tr("Đóng (*)", "Close (*)"));
        }
        protected void paint(Graphics g) {
            int w = getWidth(), h = getHeight(); Font f = fS();
            if (vm != null) { paintView(g, w, h); return; }
            g.setColor(BG); g.fillRect(0, 0, w, h);
            int top = 36, cbY = h - 22 - CB, view = cbY - top - (status.length() > 0 ? 18 : 0), maxW = w * 78 / 100, gap = 6;
            lmi = -1; for (int i = msgs.size() - 1; i >= 0; i--) if (((Msg) msgs.elementAt(i)).me) { lmi = i; break; }
            int tot = 8; for (int i = 0; i < msgs.size(); i++) tot += hOf(i, f, maxW) + gap;
            total = tot; int max = Math.max(0, tot - view);
            if (stick) scroll = max;
            if (sel >= 0 && sel < msgs.size()) { int yy = 4; for (int i = 0; i < sel; i++) yy += hOf(i, f, maxW) + gap; int bh = hOf(sel, f, maxW); if (yy < scroll) scroll = yy - 4; if (yy + bh > scroll + view) scroll = yy + bh - view + 4; }
            if (scroll > max) scroll = max; if (scroll < 0) scroll = 0;
            g.setClip(0, top, w, view);
            if (msgs.size() == 0) { g.setColor(SUB); g.setFont(f); Vector hint = wrapLines(f, mine ? tr("Hỏi MSVAi bất cứ điều gì.\nBấm Soạn hoặc phím 5.", "Ask MSVAi anything.\nPress Compose or key 5.") : tr("Chưa có tin nhắn.\nBấm Soạn để nói lời chào, hoặc phím 1 để gửi tim.", "No messages yet.\nPress Compose to say hi, or key 1 for a heart."), w - 30); for (int i = 0; i < hint.size(); i++) g.drawString((String) hint.elementAt(i), w / 2, top + 24 + i * 16, Graphics.TOP | Graphics.HCENTER); }
            int y = top + 4 - scroll;
            for (int i = 0; i < msgs.size(); i++) {
                Msg x = (Msg) msgs.elementAt(i); int bh = bubbleH(x, f, maxW), th = hOf(i, f, maxW);
                if (y + th >= top && y <= top + view) {
                    if (isHeart(x)) {
                        int hx = x.me ? w - 8 - 18 : 8 + 18;
                        if (i == sel) { g.setColor(ACC); g.drawRoundRect(hx - 18, y, 36, 34, 12, 12); }
                        heart(g, hx, y + 15, 24, x.st == 2 ? 0x9E9E9E : 0xE53935);
                    } else {
                        int bw = 0;
                        for (int k = 0; k < x.ls.size(); k++) bw = Math.max(bw, Emo.width(f, (String) x.ls.elementAt(k)));
                        if (x.att.length() > 0 || x.up) bw = Math.max(bw, x.img != null ? x.img.getWidth() : 90);
                        if (grp && !x.me && x.who.length() > 0) bw = Math.max(bw, f.stringWidth(x.who));
                        bw += 14; if (bw < 40) bw = 40;
                        int bx = x.me ? w - bw - 8 : 8;
                        g.setColor(x.st == 2 ? 0x8A6D6D : (x.me ? ACC : CARD)); g.fillRoundRect(bx, y, bw, bh, 12, 12); g.setColor(i == sel ? 0xFFFFFF : (x.me ? ACC : DIV)); g.drawRoundRect(bx, y, bw, bh, 12, 12); if (i == sel) g.drawRoundRect(bx + 1, y + 1, bw - 2, bh - 2, 12, 12);
                        int ty = y + 5; g.setFont(f);
                        if (grp && !x.me && x.who.length() > 0) { g.setColor(ACC2); g.drawString(x.who, bx + 7, ty, Graphics.TOP | Graphics.LEFT); ty += f.getHeight(); }
                        g.setColor(x.me ? ONACC : TXT);
                        if (x.att.length() > 0 || x.up) { if (x.img != null) { g.drawImage(x.img, bx + 7, ty, Graphics.TOP | Graphics.LEFT); ty += x.img.getHeight() + 4; } else { g.drawString(x.up ? tr("Đang tải lên...", "Uploading...") : "[" + extOf(x.att).toUpperCase() + "] " + tr("bấm để mở", "tap to open"), bx + 7, ty, Graphics.TOP | Graphics.LEFT); ty += 22; } }
                        if (x.text.length() > 0) for (int k = 0; k < x.ls.size(); k++) Emo.draw(g, f, (String) x.ls.elementAt(k), bx + 7, ty + k * f.getHeight());
                    }
                    if (th > bh) { g.setFont(f); g.setColor(x.st == 2 ? 0xE53935 : SUB); g.drawString(clip(tick(x), f, w - 16), w - 10, y + bh + 1, Graphics.TOP | Graphics.RIGHT); }
                }
                y += th + gap;
            }
            g.setClip(0, 0, w, h);
            if (status.length() > 0) { g.setColor(SEL); g.fillRect(0, cbY - 18, w, 18); g.setColor(ACC2); g.setFont(f); g.drawString(clip(status, f, w - 8), 4, cbY - 16, Graphics.TOP | Graphics.LEFT); }
            // thanh soan tin
            g.setColor(CARD); g.fillRect(0, cbY, w, CB); g.setColor(DIV); g.drawLine(0, cbY, w, cbY);
            iconClip(g, 18, cbY + CB / 2, SUB);
            g.setColor(BG); g.fillRoundRect(34, cbY + 4, w - 34 - 42, CB - 8, CB - 8, CB - 8);
            g.setFont(f);
            if (draft.length() > 0) { g.setColor(TXT); Emo.draw(g, f, Emo.clip(draft.replace('\n', ' '), f, w - 34 - 42 - 16), 44, cbY + (CB - f.getHeight()) / 2); }
            else { g.setColor(SUB); g.drawString(clip(mine || grp ? tr("Nhập tin nhắn...", "Type a message...") : tr("Nhập tin nhắn... (@MSVAi)", "Type a message... (@MSVAi)"), f, w - 34 - 42 - 16), 44, cbY + (CB - f.getHeight()) / 2, Graphics.TOP | Graphics.LEFT); }
            Emo.icon(g, 0, w - 32, cbY + CB / 2 - 10, 20);
            // dau trang
            gradient(g, 0, 0, w, 36, H1, H2);
            if (grp) { g.setColor(ACC); g.fillArc(10, 6, 24, 24, 0, 360); iconPeople(g, 22, 17, ONACC); } else avatar(g, 22, 18, 12, peerImg, name);
            g.setColor(0xFFFFFF); g.setFont(fM()); g.drawString(clip(name, fM(), w - 80), 42, 18 - fM().getHeight() / 2, Graphics.TOP | Graphics.LEFT);
            dots3(g, w - 14, 18, 0xFFFFFF);
            softkeys(g, w, h, draft.length() > 0 ? tr("Gửi", "Send") : tr("Soạn", "Compose"), tr("Quay lại", "Back"));
        }
        protected void keyPressed(int k) { key(k); }
        protected void keyRepeated(int k) { key(k); }
        void key(int k) {
            int ga = 0; try { ga = getGameAction(k); } catch (Exception e) {}
            if (vm != null) {
                int step = fM().getHeight() * 3;
                if (k == KEY_STAR || k == -7 || k == -22 || k == -8 || k == -6 || k == -21 || ga == FIRE || k == -5 || k == KEY_NUM5) vm = null;
                else if (ga == DOWN || k == KEY_NUM8 || k == -2) vs += step; else if (ga == UP || k == KEY_NUM2 || k == -1) vs -= step;
                repaint(); return;
            }
            if (k == KEY_STAR) { openView(); return; }
            if (k == -7 || k == -22 || k == -8) { alive = false; back.run(); return; }
            if (k == -6 || k == -21) { if (draft.length() > 0) sendDraft(); else compose(draft); return; }
            if (ga == FIRE || k == KEY_NUM5 || k == -5) { openMsg(); return; }
            if (k == KEY_NUM1) { emoji(); return; }
            if (k == KEY_NUM3) { sendFile(); return; }
            if (k == KEY_POUND || k == KEY_NUM0) { menu(); return; }
            if (ga == UP || k == KEY_NUM2 || k == -1) { stick = false; if (sel < 0) sel = msgs.size() - 1; else if (sel > 0) sel--; }
            else if (ga == DOWN || k == KEY_NUM8 || k == -2) { if (sel >= 0 && sel < msgs.size() - 1) sel++; else { sel = -1; stick = true; } }
            repaint();
        }
        protected void pointerPressed(int x, int y) { if (vm != null && y > getHeight() - 22) { vm = null; repaint(); return; } py = y; base = vm != null ? vs : scroll; drag = false; }
        protected void pointerDragged(int x, int y) { if (Math.abs(y - py) > 6) drag = true; if (drag) { if (vm != null) vs = Math.max(0, base + (py - y)); else { stick = false; scroll = Math.max(0, base + (py - y)); } repaint(); } }
        protected void pointerReleased(int x, int y) {
            if (drag) return;
            int w = getWidth(), h = getHeight();
            if (y > h - 22) { if (x < w / 2) { if (draft.length() > 0) sendDraft(); else compose(draft); } else { alive = false; back.run(); } return; }
            if (y >= h - 22 - CB) { if (x < 34) sendFile(); else if (x > w - 42) emoji(); else compose(draft); return; }
            if (y < 36) { if (x > w - 34 || mine) menu(); else if (grp) members(false); else m.display.setCurrent(new ProfileCanvas(m, peer, new Runnable() { public void run() { m.display.setCurrent(ChatCanvas.this); }})); return; }
            Font f = fS(); int maxW = w * 78 / 100, yy = 36 + 4 - scroll;
            for (int i = 0; i < msgs.size(); i++) { int bh = hOf(i, f, maxW); if (y >= yy && y < yy + bh) { sel = i; repaint(); Msg x2 = (Msg) msgs.elementAt(i); if (x2.st == 2 && x2.att.length() + x2.text.length() > 0) deliver(x2); else openMsg(); return; } yy += bh + 6; }
            compose(draft);
        }
    }
