
    // ================= bao cao vi pham / canh cao =================
    String warnText = "";
    void info(String msg, final Displayable back) {
        display.setCurrent(new ChooseCanvas(this, msg, new String[] {"OK"}, 0, new Pick() { public void on(int i) { display.setCurrent(back); }}, new Runnable() { public void run() { display.setCurrent(back); } }));
    }
    void report(final String kind, final String id, final String tuid, final String label, final Displayable back) {
        if (token.length() == 0) { showAuth(false); return; }
        showBox2(tr("Lý do báo cáo", "Report reason"), "", 200, TextField.ANY, new TextDone() { public void done(String s) {
            final String why = s.trim();
            info(tr("Đang gửi báo cáo...", "Sending report..."), back);
            new Thread(new Runnable() { public void run() {
                String msg;
                try {
                    String r = post("/api/report", utf8("kind=" + kind + "&id=" + enc(id) + "&tuid=" + enc(tuid) + "&label=" + enc(label) + "&why=" + enc(why)), "application/x-www-form-urlencoded", true).trim();
                    msg = r.startsWith("ok") ? tr("Đã gửi báo cáo. Quản trị sẽ xem.", "Report sent. Admins will review it.") : r.equals("err|dup") ? tr("Bạn đã báo cáo mục này rồi.", "You already reported this.") : tr("Không gửi được báo cáo.", "Could not send the report.");
                } catch (Throwable t) { msg = lost(); }
                info(msg, back);
            }}).start();
        }}, back);
    }
    void showReports() {
        final RowsCanvas rc = new RowsCanvas(this, tr("Báo cáo vi phạm", "Reports"), false, new RowPick() { public void on(String[] r) { reportAct(r); }}, new Runnable() { public void run() { showMain(); } });
        rc.empty = tr("Chưa có báo cáo nào.", "No reports yet.");
        display.setCurrent(rc);
        new Thread(new Runnable() { public void run() {
            Vector rows = new Vector();
            try {
                String[] ln = split(str(getApi("/api/admin/reports", true)), '\n');
                for (int i = 1; i < ln.length; i++) {
                    String[] f = split(ln[i].trim(), '|'); if (f.length < 9) continue;
                    String kl = f[1].equals("item") ? tr("Ứng dụng", "Item") : f[1].equals("user") ? tr("Người dùng", "User") : tr("Tin nhắn", "Message");
                    rows.addElement(new String[] {f[0], kl + ": " + f[7], f[5] + ": " + f[8] + " [" + f[4] + "]", "", f[3], f[1], f[2], f[4]});
                }
            } catch (Throwable t) { rc.empty = lost(); }
            rc.setRows(rows);
        }}).start();
    }
    void reportAct(final String[] r) {
        String[] it = { tr("Bỏ qua (không vi phạm)", "Dismiss"), tr("Cảnh cáo", "Warn"), tr("Khóa tài khoản", "Ban account"), tr("Quay lại", "Back") };
        display.setCurrent(new ChooseCanvas(this, r[1], it, -1, new Pick() { public void on(int i) {
            if (i == 0) repPost(r[0], "dismiss", "");
            else if (i == 1) showBox2(tr("Nội dung cảnh cáo", "Warning text"), "", 200, TextField.ANY, new TextDone() { public void done(String s) { repPost(r[0], "warn", s.trim()); }}, main);
            else if (i == 2) repPost(r[0], "ban", "");
            else showReports();
        }}, new Runnable() { public void run() { showReports(); } }));
    }
    void repPost(final String id, final String act, final String note) {
        info(tr("Đang xử lý...", "Working..."), main);
        new Thread(new Runnable() { public void run() {
            String msg;
            try { String r = post("/api/admin/rep", utf8("id=" + enc(id) + "&act=" + act + "&note=" + enc(note)), "application/x-www-form-urlencoded", true).trim(); msg = r.startsWith("ok") ? tr("Đã xử lý.", "Done.") : tr("Không xử lý được.", "Failed."); }
            catch (Throwable t) { msg = lost(); }
            display.setCurrent(new ChooseCanvas(StoreMIDlet.this, msg, new String[] {"OK"}, 0, new Pick() { public void on(int i) { showReports(); }}, new Runnable() { public void run() { showReports(); } }));
        }}).start();
    }
    void showWarning(String text) {
        Vector v = wrapLines(fS(), text, main.getWidth() - 30); String[] it = new String[v.size() + 1]; for (int i = 0; i < v.size(); i++) it[i] = (String) v.elementAt(i); it[v.size()] = tr("Đã hiểu", "Understood");
        final Displayable cur = display.getCurrent();
        display.setCurrent(new ChooseCanvas(this, tr("Cảnh cáo từ quản trị", "Warning from admins"), it, it.length - 1, new Pick() { public void on(int i) {
            new Thread(new Runnable() { public void run() { try { post("/api/warn/ack", new byte[0], "application/octet-stream", true); } catch (Throwable t) {} }}).start();
            warnText = ""; showMain();
        }}, new Runnable() { public void run() { showMain(); } }));
    }
