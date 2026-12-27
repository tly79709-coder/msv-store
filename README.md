# MSV store

Kho ứng dụng kiểu CH Play cho máy đời cũ (Nokia S60 E63/E71/E72, S40...). Client J2ME (MIDP 2.0) và server Cloudflare Worker.

- `app/` mã nguồn client (StoreMIDlet.java là bản ghép từ `app/parts/`)
- `server/worker.deployed.min.js` bản server đang chạy (bản rút gọn). `worker.source.js` là mã nguồn gốc, CHƯA có các vá Thích/Đăng ký và Kết bạn/Chặn.
- `build/` script đóng gói (ProGuard preverify, class 47, không cần quyền MIDlet-Permissions)
- `releases/` jar, jad, zip bản 2.6.0
- Tài nguyên emoji nằm trong jar (từ Emoji Viewer của tác giả; giấy phép Twemoji/Noto trong jar).

Mã quản trị là bí mật `ADMIN_CODE` của Cloudflare, không có trong repo.
