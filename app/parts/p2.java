    // ================= man hinh phu =================
    void showMain() { prog = null; display.setCurrent(main); main.repaint(); }
    void showIntro(boolean atStart) {
        String vi = "Chào mừng đến MSV store!\n\nKho ứng dụng và game cho Nokia S60, S40 và điện thoại cảm ứng.\n\n"
            + "• SIS/SISX: ứng dụng, game, theme Symbian\n• Jar/Jarx: ứng dụng, game Java (J2ME), zip và APK\n• Video, Music: phát ngay trong app\n• Ảnh: chỉ xem, không tải về máy\n• AI: hỏi đáp\n• Ai có tài khoản cũng đăng được file lên cửa hàng\n\n"
            + "Di chuyển: d-pad hoặc phím 2/4/6/8 (giữ để chạy đều), 5 để chọn.\nPhím 1/3 đổi tab, 7 tìm kiếm, * lọc màn hình, # mở menu bánh răng, 0 làm mới, 9 ngày/đêm.\nMáy cảm ứng: chạm để chọn, kéo để cuộn.\n\n"
            + "Bấm Đã rõ để vào cửa hàng. Phần này sẽ không hiện lại, muốn xem lại hãy vào Menu.";
        String e = "Welcome to MSV store!\n\nAn app and game store for Nokia S60, S40 and touch phones.\n\n"
            + "• SIS/SISX: Symbian apps, games and themes\n• Jar/Jarx: Java (J2ME) apps, games, zip and APK\n• Video, Music: play right inside the app\n• Photos: view only, nothing is saved\n• AI: ask questions\n• Anyone with an account can publish files\n\n"
            + "Move: d-pad or keys 2/4/6/8 (hold to repeat), 5 to select.\nKeys 1/3 switch tab, 7 search, * screen filter, # gear menu, 0 refresh, 9 day/night.\nTouch phones: tap to select, drag to scroll.\n\n"
            + "Press Got it to enter the store. This page will not show again; you can open it from the Menu.";
        display.setCurrent(new TextCanvas(this, "MSV store", lang == 0 ? vi : e, atStart ? tr("Đã rõ", "Got it") : tr("Quay lại", "Back"), true, atStart));
    }
    void showDownloads() {
        StringBuffer sb = new StringBuffer();
        if (hist.size() == 0) sb.append(tr("Chưa có file nào tải về.\n\nApp/game tải về được lưu vào thẻ nhớ hoặc bộ nhớ máy (bạn chọn lúc tải), mở bằng File manager để cài.", "No downloads yet.\n\nApps and games are saved to the memory card or phone memory (you choose when downloading). Open them with File manager to install."));
        else for (int i = hist.size() - 1; i >= 0; i--) { String[] f = split((String) hist.elementAt(i), '|'); sb.append(f[0]); if (f.length > 1) sb.append("\n  ").append(f[1]); sb.append("\n\n"); }
        display.setCurrent(new TextCanvas(this, "Download", sb.toString(), tr("Quay lại", "Back"), false, false));
    }
    void showInfo() {
        String vi = "MSV store " + VERSION + "\n\nKho ứng dụng và game cho điện thoại đời cũ: Nokia S60, S40, máy Java và máy cảm ứng.\n\nNgười tạo: MSV (Mod Script VN)\n\nLiên hệ khi cần hỗ trợ, báo lỗi hoặc muốn góp app:\n• TikTok: @modscript6\n• TikTok: @modj2mesdkvn\n• YouTube: @mod-scriptvn\n\nCảm ơn bạn đã dùng MSV store!";
        String e = "MSV store " + VERSION + "\n\nApp and game store for older phones: Nokia S60, S40, Java phones and touch phones.\n\nCreated by: MSV (Mod Script VN)\n\nContact for help, bug reports or to share an app:\n• TikTok: @modscript6\n• TikTok: @modj2mesdkvn\n• YouTube: @mod-scriptvn\n\nThank you for using MSV store!";
        display.setCurrent(new TextCanvas(this, "Info", lang == 0 ? vi : e, tr("Quay lại", "Back"), false, false));
    }
    void showBox(String title, String text, int mode, int max, int cons) {
        boxMode = mode; cBack = new Command(tr("Quay lại", "Back"), Command.BACK, 2); cOk = new Command("OK", Command.OK, 1);
        boxTitle = title; boxMax = max; boxCons = cons;
        cEmo = new Command("Emoji", Command.SCREEN, 3);
        box = new TextBox(title, text, max, cons);
        box.addCommand(cOk); box.addCommand(cBack); if (mode == 99 || mode == 2) box.addCommand(cEmo);
        box.setCommandListener(this); display.setCurrent(box);
    }
    String boxTitle = ""; int boxMax = 200, boxCons; Command cEmo;
    void emojiInBox() {
        final String cur = box.getString();
        display.setCurrent(new EmojiPicker(this, new EmoDone() { public void done(int idx) {
            String nt = cur + Emo.tok(idx); if (nt.length() > boxMax) nt = cur;
            box = new TextBox(boxTitle, nt, boxMax, boxCons); box.addCommand(cOk); box.addCommand(cBack); box.addCommand(cEmo); box.setCommandListener(StoreMIDlet.this); display.setCurrent(box); }},
            new Runnable() { public void run() { display.setCurrent(box); }}));
    }
    void showBox(String title, String text, int mode, int max) { showBox(title, text, mode, max, TextField.ANY); }
    void showAuth(boolean reg) { auth = new AuthCanvas(this, reg); display.setCurrent(auth); }
    void logout() {
        final String t = token;
        token = ""; admin = false; myAvatar = null; saveCfg();
        new Thread(new Runnable() { public void run() { try { token = t; post("/api/logout", new byte[0], "application/octet-stream", true); } catch (Throwable x) {} token = ""; }}).start();
        main.toast(tr("Đã đăng xuất", "Logged out")); main.repaint();
    }
    String authMsg(String code) {
        if (code.equals("exists")) return tr("Email này đã đăng ký rồi. Hãy chọn Đăng nhập.", "This email is already registered. Choose Log in.");
        if (code.equals("badlogin")) return tr("Sai email hoặc mật khẩu.", "Wrong email or password.");
        if (code.equals("email")) return tr("Email không hợp lệ.", "Invalid email.");
        if (code.equals("weak")) return tr("Hãy nhập mật khẩu.", "Please enter a password.");
        if (code.equals("rate")) return tr("Thử quá nhiều lần. Đợi vài phút rồi thử lại.", "Too many tries. Wait a few minutes.");
        if (code.equals("banned")) return tr("Tài khoản này đã bị khóa.", "This account is banned.");
        return tr("Lỗi máy chủ: ", "Server error: ") + code;
    }
    void doAuth(final boolean reg, final String em, final String pass, final String nm) {
        final AuthCanvas a = auth;
        final StatusCanvas sc = new StatusCanvas(this, tr("Tài khoản", "Account"));
        sc.msg = tr("Đang kết nối...", "Connecting..."); display.setCurrent(sc); prog = sc;
        new Thread(new Runnable() { public void run() {
            try {
                String e2 = em.trim().toLowerCase();
                String body = "email=" + enc(e2) + "&ph=" + sha256hex(e2 + ":" + pass + ":msv") + (reg ? "&name=" + enc(nm) : "");
                String r = post(reg ? "/api/register" : "/api/login", utf8(body), "application/x-www-form-urlencoded", false);
                String[] f = split(r.trim(), '|');
                if (f[0].equals("ok") && f.length >= 6) {
                    token = f[1]; admin = false; uid = f[3]; uname = f[4]; myAv = num(f[5]); email = e2; pw = pass; myAvatar = null; saveCfg();
                    prog = null; main.reloadAll(); showMain(); main.toast(tr("Xin chào, ", "Welcome, ") + uname); refreshMe(); return;
                }
                a.err = authMsg(f.length > 1 ? f[1] : "?");
            } catch (Throwable t) { a.err = tr("Không kết nối được: ", "Cannot connect: ") + lastErr; }
            prog = null; display.setCurrent(a); a.repaint();
        }}).start();
    }
    void showAccount() {
        if (token.length() == 0) { showAuth(false); return; }
        String[] it = {tr("Đổi ảnh đại diện", "Change profile photo"), tr("Đổi tên hiển thị", "Change display name"), tr("Xem mật khẩu của tôi", "Show my password"), tr("Đăng xuất", "Log out")};
        ChooseCanvas c = new ChooseCanvas(this, tr("Tài khoản", "Account"), it, -1, new Pick() { public void on(int i) {
            if (i == 0) startAvatarFlow();
            else if (i == 1) showBox(tr("Tên hiển thị", "Display name"), uname, 13, 24);
            else if (i == 2) {
                StatusCanvas sc = new StatusCanvas(StoreMIDlet.this, tr("Mật khẩu của tôi", "My password")); sc.busy = false;
                sc.msg = (pw.length() > 0 ? tr("Mật khẩu: ", "Password: ") + pw + tr("\n\nChỉ lưu trên máy này, không ai khác xem được.", "\n\nStored only on this phone. Nobody else can see it.") : tr("Chưa lưu mật khẩu trên máy này.", "No password is stored on this phone."));
                sc.rightLabel = tr("Quay lại", "Back"); sc.onRight = new Runnable() { public void run() { showAccount(); } };
                display.setCurrent(sc);
            } else { logout(); showMain(); }
        }}, new Runnable() { public void run() { showMain(); } });
        c.name = uname + (admin ? tr("  (quản trị)", "  (admin)") : ""); c.line2 = email; c.headImg = myAvatar; c.band = true;
        display.setCurrent(c);
    }
    void rename(final String n) {
        new Thread(new Runnable() { public void run() {
            try { String r = post("/api/profile?name=" + enc(n), new byte[0], "application/octet-stream", true); if (r.startsWith("ok|")) { uname = r.substring(3).trim(); saveCfg(); main.toast(tr("Đã đổi tên", "Name changed")); } else main.toast(tr("Không đổi được tên", "Could not change name")); }
            catch (Throwable t) { main.toast(tr("Lỗi kết nối", "Connection error")); }
            showMain();
        }}).start();
    }
    void chooseLang() {
        display.setCurrent(new ChooseCanvas(this, tr("Ngôn ngữ", "Language"), LANG_NAMES, lang, new Pick() { public void on(int i) { lang = i; saveCfg(); showMain(); }}, new Runnable() { public void run() { showMain(); } }));
    }
    void chooseTheme() {
        String[] it = {night ? tr("Chế độ: Đêm (bấm để đổi)", "Mode: Night (select to switch)") : tr("Chế độ: Ngày (bấm để đổi)", "Mode: Day (select to switch)"), tr("Màu đỏ", "Red"), tr("Màu xanh dương", "Blue"), tr("Màu tím", "Purple"), tr("Màu nâu", "Brown")};
        display.setCurrent(new ChooseCanvas(this, tr("Giao diện", "Theme"), it, accent + 1, new Pick() { public void on(int i) {
            if (i == 0) { night = !night; theme(); saveCfg(); chooseTheme(); } else { accent = i - 1; theme(); saveCfg(); showMain(); }
        }}, new Runnable() { public void run() { showMain(); } }));
    }

    // ----- anh dai dien -----
    boolean pickAvatar;
    void startAvatarFlow() { pickAvatar = true; browse(""); }
    void doAvatar(final String path) {
        final StatusCanvas sc = new StatusCanvas(this, tr("Ảnh đại diện", "Profile photo"));
        sc.msg = tr("Đang đọc ảnh...", "Reading photo..."); display.setCurrent(sc); prog = sc; dlDone = 0; dlTotal = 0;
        new Thread(new Runnable() { public void run() {
            try {
                FileConnection f = (FileConnection) Connector.open("file:///" + path, Connector.READ);
                int sz = (int) f.fileSize();
                if (sz > 1600 * 1024) { f.close(); throw new IOException(tr("Ảnh quá lớn (tối đa 1.5 MB)", "Photo too large (max 1.5 MB)")); }
                InputStream in = f.openInputStream(); byte[] all = new byte[sz]; int pos = 0, n;
                while (pos < sz && (n = in.read(all, pos, Math.min(2048, sz - pos))) != -1) pos += n;
                in.close(); f.close();
                Image im = Image.createImage(all, 0, pos); all = null;
                int[] rgb = squareThumb(im, 48); im = null;
                byte[] p = png(rgb, 48, 48);
                sc.msg = tr("Đang gửi lên...", "Uploading..."); sc.repaint();
                String r = post("/api/avatar", p, "application/octet-stream", true);
                if (r.startsWith("ok|")) { myAv = num(r.substring(3).trim()); myAvatar = circle(rgb, 48); saveCfg(); sc.msg = tr("Đã đổi ảnh đại diện!", "Profile photo updated!"); }
                else sc.msg = tr("Không đổi được ảnh: ", "Could not change photo: ") + r;
            } catch (Throwable t) { sc.msg = errText(t); }
            sc.rightLabel = tr("Xong", "Done"); sc.onRight = new Runnable() { public void run() { showAccount(); } };
            sc.busy = false; prog = null; sc.repaint();
        }}).start();
    }

    // ----- dang tai: ai dang nhap cung dang duoc -----
    void startUploadFlow() {
        if (token.length() == 0) { showAuth(false); return; }
        pickAvatar = false; browse("");
    }
    void browse(String path) {
        files = new List(pickAvatar ? tr("Chọn ảnh đại diện", "Choose a profile photo") : tr("Chọn file để đăng", "Choose a file to upload"), List.IMPLICIT);
        fileNames = new Vector(); filePath = path;
        try {
            if (path.length() == 0) {
                Enumeration e = FileSystemRegistry.listRoots();
                while (e.hasMoreElements()) { String r = (String) e.nextElement(); fileNames.addElement(r); files.append(rootLabel(r), null); }
            } else {
                fileNames.addElement(".."); files.append("..", null);
                FileConnection fc = (FileConnection) Connector.open("file:///" + path, Connector.READ);
                Enumeration e = fc.list();
                while (e.hasMoreElements()) { String n = (String) e.nextElement(); fileNames.addElement(n); files.append(n, null); }
                fc.close();
            }
        } catch (Exception ex) { files.append(errText(ex), null); }
        cBack = new Command(tr("Quay lại", "Back"), Command.BACK, 1);
        files.addCommand(cBack); files.setCommandListener(this); display.setCurrent(files);
    }
    static String rootLabel(String r) {
        String l = r.toLowerCase();
        if (l.startsWith("e:")) return r + "  " + tr("Thẻ nhớ", "Memory card");
        if (l.startsWith("c:")) return r + "  " + tr("Bộ nhớ máy", "Phone memory");
        return r;
    }
    void pickFile(String path) {
        int sl = path.lastIndexOf('/'); String name = path.substring(sl + 1);
        int dot = name.lastIndexOf('.'); String ext = dot >= 0 ? name.substring(dot + 1) : "";
        if (pickAvatar) {
            String l = ext.toLowerCase();
            if (l.equals("jpg") || l.equals("jpeg") || l.equals("png") || l.equals("gif")) doAvatar(path);
            else main.toast(tr("Hãy chọn file ảnh (jpg, png, gif)", "Choose an image file (jpg, png, gif)"));
            return;
        }
        String cat = catOf(ext);
        if (cat == null) {
            StatusCanvas sc = new StatusCanvas(this, "Upload"); sc.busy = false;
            sc.msg = tr("Loại file không hỗ trợ: .", "Unsupported file type: .") + ext;
            sc.rightLabel = tr("Quay lại", "Back"); sc.onRight = new Runnable() { public void run() { browse(filePath); } };
            display.setCurrent(sc); return;
        }
        upPath = path; upExt = ext; upKind = ""; upRes = ""; upTitle = dot >= 0 ? name.substring(0, dot) : name;
        if (cat.equals("sis") || cat.equals("jar")) chooseKind();
        else if (cat.equals("videos")) chooseSize(true);
        else showUpForm();
    }
    void chooseKind() {
        String[] it = {"Game", tr("Ứng dụng", "App"), "Theme", tr("Khác", "Other")};
        display.setCurrent(new ChooseCanvas(this, tr("File này là gì?", "What is this file?"), it, -1, new Pick() { public void on(int i) { upKind = KINDS[i]; chooseSize(true); }}, new Runnable() { public void run() { browse(filePath); } }));
    }
    /** Chon man hinh: forUpload = dang file; nguoc lai = loc danh sach. */
    void chooseSize(final boolean forUpload) {
        String[] it = new String[SIZES.length + 2];
        it[0] = forUpload ? tr("Mọi màn hình", "Any screen") : tr("Tất cả màn hình", "All screens");
        for (int i = 0; i < SIZES.length; i++) it[i + 1] = SIZES[i];
        it[it.length - 1] = tr("Tùy chỉnh...", "Custom...");
        final int cust = it.length - 1;
        display.setCurrent(new ChooseCanvas(this, tr("Chọn màn hình", "Choose screen size"), it, -1, new Pick() { public void on(int i) {
            if (i == cust) { showBox(tr("Nhập kích thước (vd 240x320)", "Enter size (e.g. 240x320)"), "", forUpload ? 20 : 21, 20); return; }
            String v = i == 0 ? (forUpload ? "any" : "") : SIZES[i - 1];
            if (forUpload) { upRes = v; showUpForm(); } else { main.resF[fTab] = v; chooseFilterKind(); }
        }}, new Runnable() { public void run() { if (forUpload) browse(filePath); else showMain(); } }));
    }
    void chooseFilterKind() {
        String[] it = {tr("Tất cả", "All"), "Game", tr("Ứng dụng", "App"), "Theme", tr("Khác", "Other")};
        display.setCurrent(new ChooseCanvas(this, tr("Chọn loại", "Choose type"), it, -1, new Pick() { public void on(int i) { main.kindF[fTab] = i == 0 ? "" : KINDS[i - 1]; main.applyFilter(); showMain(); }}, new Runnable() { public void run() { showMain(); } }));
    }
    void askFilter(int t) { fTab = t; choosePlat(); }
    void choosePlat() {
        String[] pl = platLabels(); String[] it = new String[pl.length + 1]; it[0] = tr("Tất cả các máy", "All phones");
        for (int i = 0; i < pl.length; i++) it[i + 1] = pl[i];
        display.setCurrent(new ChooseCanvas(this, tr("Máy của bạn là? (Multiple, S60v3...)", "Your phone? (Multiple, S60v3...)"), it, -1, new Pick() { public void on(int i) { main.cpF[fTab] = i == 0 ? "" : PLAT_KEYS[i - 1]; chooseSize(false); }}, new Runnable() { public void run() { showMain(); } }));
    }
    void showUpForm() {
        cBack = new Command(tr("Quay lại", "Back"), Command.BACK, 2); cSend = new Command(tr("Đăng", "Publish"), Command.OK, 1);
        upForm = new Form(tr("Thông tin file", "File details"));
        fTitle = new TextField(tr("Tên hiển thị", "Display name"), upTitle, 50, TextField.ANY);
        fDesc = new TextField(tr("Mô tả chức năng", "Description"), "", 200, TextField.ANY);
        upForm.append(fTitle); upForm.append(fDesc);
        upForm.addCommand(cSend); upForm.addCommand(cBack); upForm.setCommandListener(this); display.setCurrent(upForm);
    }
    void doUpload() {
        final String path = upPath, title = upTitle, res = upRes, desc = upDesc, kind = upKind;
        final StatusCanvas sc = new StatusCanvas(this, "Upload");
        sc.msg = tr("Đang đọc file...", "Reading file..."); display.setCurrent(sc); prog = sc; dlDone = 0; dlTotal = 0;
        new Thread(new Runnable() { public void run() {
            try {
                int sl = path.lastIndexOf('/'); String name = path.substring(sl + 1);
                int dot = name.lastIndexOf('.'); String ext = name.substring(dot + 1);
                FileConnection f = (FileConnection) Connector.open("file:///" + path, Connector.READ);
                int sz = (int) f.fileSize();
                if (sz > 24 * 1024 * 1024) { f.close(); throw new IOException(tr("File quá lớn (tối đa 24 MB)", "File too large (max 24 MB)")); }
                InputStream in = f.openInputStream();
                byte[] all = new byte[sz]; int pos = 0, n; dlTotal = sz; dlDone = 0;
                while (pos < sz && (n = in.read(all, pos, Math.min(2048, sz - pos))) != -1) { pos += n; dlDone = pos; sc.repaint(); }
                in.close(); f.close();
                sc.msg = tr("Đang đăng lên cửa hàng...", "Uploading to the store..."); sc.repaint();
                String q = "/api/upload?ext=" + enc(ext) + "&title=" + enc(title) + "&res=" + enc(res) + "&desc=" + enc(desc) + "&kind=" + enc(kind);
                String r = post(q, all, "application/octet-stream", true);
                String[] p = split(r.trim(), '|');
                if (p[0].equals("ok")) { sc.msg = tr("Đã đăng xong! Mục: ", "Published! Section: ") + (p.length > 1 ? p[1] : ""); main.reloadAll(); }
                else {
                    String c = p.length > 1 ? p[1] : "?";
                    if (c.equals("auth")) { token = ""; admin = false; saveCfg(); sc.msg = tr("Phiên đăng nhập hết hạn. Hãy đăng nhập lại.", "Session expired. Please log in again."); }
                    else if (c.equals("banned")) sc.msg = tr("Tài khoản của bạn đã bị khóa.", "Your account is banned.");
                    else if (c.equals("big")) sc.msg = tr("File quá lớn (tối đa 24 MB).", "File too large (max 24 MB).");
                    else if (c.equals("quota")) sc.msg = tr("Bạn đã đăng đủ số lượng cho phép. Hãy xóa bớt mục cũ.", "You reached your upload limit. Delete some old items.");
                    else if (c.equals("rate")) sc.msg = tr("Đăng quá nhanh, đợi một lát rồi thử lại.", "Too fast, wait a bit and try again.");
                    else sc.msg = tr("Lỗi: ", "Error: ") + c;
                }
                sc.rightLabel = tr("Xong", "Done"); sc.onRight = new Runnable() { public void run() { showMain(); } };
            } catch (Throwable t) {
                sc.msg = errText(t);
                sc.rightLabel = tr("Quay lại", "Back"); sc.onRight = new Runnable() { public void run() { showMain(); } };
            }
            sc.busy = false; prog = null; sc.repaint();
        }}).start();
    }

    // ----- chon o dia khi tai -----
    void chooseDrive(final Entry e) {
        final Vector roots = new Vector();
        try { Enumeration en = FileSystemRegistry.listRoots(); while (en.hasMoreElements()) roots.addElement(en.nextElement()); } catch (Throwable t) {}
        if (roots.size() == 0) { main.toast(tr("Không thấy bộ nhớ để lưu", "No storage found")); return; }
        String[] it = new String[roots.size()]; int mark = -1;
        for (int i = 0; i < it.length; i++) { String r = (String) roots.elementAt(i); it[i] = rootLabel(r); if (r.equals(drive)) mark = i; }
        display.setCurrent(new ChooseCanvas(this, tr("Lưu vào đâu?", "Save where?"), it, mark, new Pick() { public void on(int i) {
            drive = (String) roots.elementAt(i); saveCfg(); showMain(); main.saveFileTo(e, drive);
        }}, new Runnable() { public void run() { showMain(); } }));
    }

    public void commandAction(Command c, Displayable d) {
        if (d == box && c == cEmo) { emojiInBox(); return; }
        if (d == box) {
            boolean ok = c != cBack; String t = box.getString();
            if (boxMode == 1) { if (ok) { main.query = t.trim(); main.applyFilter(); main.zone = 2; } showMain(); }
            else if (boxMode == 2) { showMain(); if (ok) main.sendAi(t.trim()); }
            else if (boxMode >= 10 && boxMode <= 12) { if (ok) { if (boxMode == 10) auth.fEmail = t.trim(); else if (boxMode == 11) auth.fPass = t; else auth.fName = t.trim(); } display.setCurrent(auth); auth.repaint(); }
            else if (boxMode == 13) { if (ok && t.trim().length() > 0) rename(t.trim()); else showMain(); }
            else if (boxMode == 20) { if (ok) { upRes = t.trim().length() > 0 ? t.trim() : "any"; showUpForm(); } else chooseSize(true); }
            else if (boxMode == 99) { TextDone cb0 = boxCb; Displayable bk0 = boxBack; if (ok && cb0 != null) cb0.done(t); else if (bk0 != null) display.setCurrent(bk0); else showMain(); }
            else if (boxMode == 21) { if (ok) { main.resF[fTab] = t.trim(); chooseFilterKind(); } else showMain(); }
        } else if (d == upForm) {
            if (c == cBack) { browse(filePath); return; }
            upTitle = fTitle.getString().trim(); upDesc = fDesc.getString().trim();
            if (upTitle.length() == 0) upTitle = "file";
            doUpload();
        } else if (d == files) {
            if (c == cBack) { pickAvatar = false; showMain(); return; }
            int i = files.getSelectedIndex(); if (i < 0 || i >= fileNames.size()) return;
            String n = (String) fileNames.elementAt(i);
            if (n.equals("..")) {
                String p = filePath; if (p.endsWith("/")) p = p.substring(0, p.length() - 1);
                int sl = p.lastIndexOf('/'); browse(sl < 0 ? "" : p.substring(0, sl + 1));
            } else if (n.endsWith("/")) browse(filePath.length() == 0 ? n : filePath + n);
            else pickFile(filePath + n);
        }
    }

