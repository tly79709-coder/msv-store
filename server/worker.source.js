// MSV store API v4 - Cloudflare Worker (KV storage, Workers AI)
var MAX_UPLOAD = 24 * 1024 * 1024;
var MAX_ITEMS_PER_USER = 200;
var EXTS = {
  sis: ['sis', 'sisx', 'nth', 'thm'],
  jar: ['jar', 'jad', 'jarx', 'zip', 'cab', 'cod', 'apk'],
  photos: ['jpg', 'jpeg', 'png', 'gif'],
  videos: ['3gp', 'mp4', 'mpg', 'avi'],
  music: ['mp3', 'amr', 'aac', 'mid', 'midi', 'wav']
};
var CATS = Object.keys(EXTS);
var MIME = { sis: 'application/vnd.symbian.install', sisx: 'x-epoc/x-sisx-app', nth: 'application/vnd.nokia.theme', thm: 'application/vnd.sonyericsson.theme', jar: 'application/java-archive', jad: 'text/vnd.sun.j2me.app-descriptor', jarx: 'application/java-archive', zip: 'application/zip', cab: 'application/vnd.ms-cab-compressed', cod: 'application/vnd.rim.cod', apk: 'application/vnd.android.package-archive', jpg: 'image/jpeg', jpeg: 'image/jpeg', png: 'image/png', gif: 'image/gif', '3gp': 'video/3gpp', mp4: 'video/mp4', mpg: 'video/mpeg', avi: 'video/x-msvideo', mp3: 'audio/mpeg', amr: 'audio/amr', aac: 'audio/aac', mid: 'audio/midi', midi: 'audio/midi', wav: 'audio/x-wav' };
var KINDS = ['game', 'app', 'theme', 'other'];
var MODEL = '@cf/meta/llama-3.3-70b-instruct-fp8-fast';
var PBKDF2_ITER = 5000;
var LOGO = 'data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAEgAAABQCAMAAACNtsODAAAASFBMVEXmISdgGQslDRKeHCAaAM4hHx/6+fgoKCcpKSjQBOIXA6gIAlhbCGSUCqFfYF65C8l5CYRDQ0OoqKY7QD8/REPpHSMAAAAGAQJCee00AAAAGHRSTlP+/vr+/xP/pWD+///8/f/9+6r/////AP7aMGIQAAAEeklEQVR42q2Ya3ulOgiFV2Dcety3Tmda/v8/PUASTWJiu+cpH7TeXoEFmF18ntq0LPM8L9M0fX5hOKNMMwmpiW6V9q+gSSlvz//M7vfbTVnTv4CmReiujOddzWDPm9D0Omia5Wau3MTtZp7dz0gYct70UXXi8X65vD9E7k4aRzcALe7PTR6XZOQn3mR+DTS1nMvlkU5Nr4BUr2fDMZIG+xymCf3A3iwhFceiu5+4hK5DpFEQXRoT8nx/H+SZvsl7C3qYSzSIDQOHNBmXgxE9LbbdeiBtz2SzkDaEVtDj7x+qTCqjyjns8ezXvUv3o2ThYNIDzcJgvGQsyxGkicFHZc1hx1AqOASB+EtQmaQNJCGBzGnbaqiIh9G/tMf+PoQzkF4lRQRLOPuhXUDgEPgDHA8zSI6gJYH0oqrB0A0FBapYokGzYnXPenJzXbFdECPFre6YfHZCsSZOMIJ6A/uLZHOplA27+vktEowJO2FPKttAhtVtkEIELmTbQVuug7/TPWKnRVB8CXGZ7WKoYJtA8TpTjipuAtwbB9mDVofo6Y+mjECiHnHyyPLj2U0gU6LIUSkbDmXk8rvgnjJyvTlpaodcgpYhKBVkbpH6yA+LHPEBtOygV6yQDXUZvWiFbKjL6FUQSR8ExCxsuz0xuWfzqVY2lGWkijFbt3onSG4/9g72nk0tm/eFbAlkjemVa7W770I6G6x8vO08lyAhNLKVIOvx1KpW0QgRH+ykzQG/Erc5pbtsKMsov3AjUArYI0MqfLDs5bvJhrKMWHInVCANicMeJ5cjaZMNZRl1PUKMTK9F9yyBfOw2bN+iIShYYLRpSCKMEYhSGQW/WfV2Hm+HZunpfLZtW1TTqK63XJE294t5VnSt5WyuQIevI8rOjB9v7rdtkg1FGRWX649O/NB35wMaUH0TghQKC52Bsv7oTaM8YFMWnBPnbznW6myjM41iMLvc2SEtpoNfeu+8g+YG5MFQrva0FvLqFmoG1yYbovpcJ1BCJm2pFq/LY6qybCjLaH/LRtpSLcmz5l576w6S9iJLji7kVOeV3+FeKkFtPfroiI9VS0evS3RlQ6+Moj5yXH36/GWMQE0ZxRktvWVsZHFPNrj6JcjHRheS887oyIZDGSFT8iq7XKR3ZcsgKyO0de2P01pZXMkLdWXDoR7TR0lzStdflV1t+UftOElDEscyQpxjOIIE47ZFrx7TgGxBa3eBkGSDqU/orxAK0HpdDYQuyLKN8drIQPb8DqLujRtoPgH9yiA3GkxbySD+OrQsW3/aLgZqp9EZSLqg8B3QuoW2riPZfNriqH4F2r260gAUs43eNMpvsmRLlk2uA/2/AaL4vIV1tf16IhvGS2wFrUaiq/XqeqK/yYZhGVnJrl6KauuX+mNYRhb7dXXVfIhcr0SDz7bJhqH6eXW2jTYKYVC5OjunM9CHrR2jMQPHCVJMMAWNyqhc9ANf/LZxUJnA6l8WH+id7ZnIgsV/pvoS+BVrvi8yY5EfsR8DLZjmb9tvtaVv04TPH7L/AVL8Tr/F+w8JAAAAAElFTkSuQmCC';
var enc = new TextEncoder();

function hex(u8) { return Array.from(u8).map(function (b) { return b.toString(16).padStart(2, '0'); }).join(''); }
function rnd(n) { return hex(crypto.getRandomValues(new Uint8Array(n))); }
function clean(s, n) { return String(s || '').replace(/[\u0000-\u001f|]/g, ' ').trim().slice(0, n); }
function txt(s, status) { return new Response(s, { status: status || 200, headers: { 'Content-Type': 'text/plain; charset=UTF-8', 'Cache-Control': 'no-store' } }); }
function esc(s) { return String(s).replace(/[&<>"']/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); }
function catOf(ext) { for (var i = 0; i < CATS.length; i++) if (EXTS[CATS[i]].indexOf(ext) >= 0) return CATS[i]; return null; }
function sameStr(a, b) { a = String(a); b = String(b); if (a.length !== b.length) return false; var d = 0; for (var i = 0; i < a.length; i++) d |= a.charCodeAt(i) ^ b.charCodeAt(i); return d === 0; }
async function sha256(s) { return hex(new Uint8Array(await crypto.subtle.digest('SHA-256', enc.encode(s)))); }
async function uidOf(email) { return (await sha256(email)).slice(0, 12); }

async function hashPw(ph, salt) {
  var key = await crypto.subtle.importKey('raw', enc.encode(ph), 'PBKDF2', false, ['deriveBits']);
  var bits = await crypto.subtle.deriveBits({ name: 'PBKDF2', hash: 'SHA-256', salt: enc.encode(salt), iterations: PBKDF2_ITER }, key, 256);
  return hex(new Uint8Array(bits));
}

var hits = new Map();
function limited(key, max, windowMs) {
  var now = Date.now(); var a = (hits.get(key) || []).filter(function (t) { return now - t < windowMs; });
  if (a.length >= max) { hits.set(key, a); return true; }
  a.push(now); hits.set(key, a);
  if (hits.size > 2000) hits.clear();
  return false;
}

async function session(req, env) {
  var t = req.headers.get('X-Token') || '';
  if (!/^[0-9a-f]{48}$/.test(t)) return null;
  var raw = await env.META.get('sess:' + t);
  if (!raw) return null;
  var s = JSON.parse(raw);
  if (!s.uid) return null;
  return { token: t, uid: s.uid, admin: !!s.admin };
}
async function putSession(env, token, s) { await env.META.put('sess:' + token, JSON.stringify({ uid: s.uid, admin: !!s.admin }), { expirationTtl: 30 * 86400 }); }

async function listCat(env, cat) {
  var out = []; var cursor;
  do {
    var r = await env.META.list({ prefix: cat + ':', cursor: cursor });
    for (var i = 0; i < r.keys.length; i++) {
      var m = r.keys[i].metadata;
      if (!m) { var raw = await env.META.get(r.keys[i].name); if (raw) m = JSON.parse(raw); }
      if (m) out.push(m);
    }
    cursor = r.list_complete ? null : r.cursor;
  } while (cursor);
  return out;
}

async function landing(env) {
  var items = (await listCat(env, 'jar')).filter(function (i) { return /msv\s*store/i.test(i.title || ''); });
  items.sort(function (a, b) { return (b.time || 0) - (a.time || 0); });
  function row(i) {
    var kb = Math.max(1, Math.round((i.size || 0) / 1024));
    return '<a class="dl" href="/f/' + encodeURI(i.key) + '" download><b>' + esc(i.title) + '</b><span>' + esc(String(i.ext).toUpperCase()) + ' · ' + kb + ' KB' + (i.desc ? ' · ' + esc(i.desc) : '') + '</span><i>Tải</i></a>';
  }
  var apk = items.filter(function (i) { return i.ext === 'apk'; }).map(row).join('');
  var old = items.filter(function (i) { return i.ext !== 'apk'; }).map(row).join('');
  var empty = '<p class="soon">Sắp có bản tải.</p>';
  return '<!doctype html><html lang="vi"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Tải MSV store</title><style>' +
    ':root{--red:#d62828;--blue:#1d4ed8;--pur:#6d28d9;--brn:#5b3a29;--bg:#fff7f3;--tx:#2a1a14}' +
    '@media(prefers-color-scheme:dark){:root{--bg:#1c1416;--tx:#f6ebe6}}' +
    '*{box-sizing:border-box}body{margin:0;background:var(--bg);color:var(--tx);font:16px/1.5 system-ui,sans-serif}' +
    'header{background:linear-gradient(135deg,var(--red),var(--pur));color:#fff;text-align:center;padding:28px 16px 22px}' +
    'header img{width:72px;height:80px;object-fit:contain}h1{margin:6px 0 2px;font-size:28px}header p{margin:0;opacity:.92}' +
    'main{max-width:560px;margin:0 auto;padding:16px}h2{font-size:18px;margin:22px 0 8px;color:var(--blue)}' +
    '.dl{display:flex;flex-wrap:wrap;align-items:center;gap:2px 10px;padding:12px 14px;margin:8px 0;border-radius:14px;background:rgba(127,127,127,.12);border:1px solid rgba(127,127,127,.25);color:inherit;text-decoration:none}' +
    '.dl b{flex:1 1 60%}.dl span{flex:1 1 100%;order:3;font-size:13px;opacity:.75}.dl i{font-style:normal;background:var(--red);color:#fff;border-radius:999px;padding:6px 16px;font-weight:600}' +
    '.soon{opacity:.7}.how{font-size:14px;opacity:.85}footer{text-align:center;padding:22px 16px 40px;font-size:14px}footer a{color:var(--pur);margin:0 6px}' +
    '</style></head><body><header><img src="' + LOGO + '" alt="MSV store"><h1>MSV store</h1><p>Cửa hàng ứng dụng cho điện thoại đời cũ</p></header><main>' +
    '<h2>Android (APK)</h2>' + (apk || empty) +
    '<h2>Nokia và máy đời cũ (Jar/Jad, zip)</h2>' + (old || empty) +
    '<p class="how">Máy Nokia: tải file .jar (và .jad nếu có), mở file trong máy để cài. Android: mở file .apk, cho phép cài từ nguồn ngoài nếu máy hỏi.</p>' +
    '</main><footer>Liên hệ: <a href="https://www.tiktok.com/@modscript6">TikTok @modscript6</a><a href="https://www.tiktok.com/@modj2mesdkvn">TikTok @modj2mesdkvn</a><a href="https://www.youtube.com/@mod-scriptvn">YouTube @mod-scriptvn</a></footer></body></html>';
}


// ===================== v4 =====================
var CH_MAX = 1024 * 1024;          // one uploaded chunk
var MERGE_MAX = 12;                // chunks merged into one block
var MAX_BLOCKS = 45;               // blocks per file (subrequest limit for a download)
var IMG_MAX = 4 * 1024 * 1024;
var IMG_EXTS = ['jpg', 'jpeg', 'png', 'gif', '3gp', 'mp4', 'mp3', 'amr', 'mid'];
var BOT = 'msvai';
var AI_MODELS = {
  meta: ['@cf/meta/llama-3.3-70b-instruct-fp8-fast', '@cf/meta/llama-4-scout-17b-16e-instruct'],
  google: ['@cf/google/gemma-4-26b-a4b-it'],
  deepseek: ['@cf/deepseek-ai/deepseek-v4.1-flash-1214']
};
var AI_SYS = ['Bạn là MSVAi, trợ lý của cửa hàng MSV store (do MSV - Mod Script VN làm, TikTok @modscript6 và @modj2mesdkvn, YouTube @mod-scriptvn). Trả lời ngắn gọn, đúng ngôn ngữ người dùng đang dùng (mặc định tiếng Việt có dấu), không bịa. Nếu không chắc thì nói không chắc.','MSV store là kho ứng dụng kiểu CH Play cho điện thoại đời cũ: Nokia Symbian S60 (E63, E71, E72 và các máy S60v3 FP1/FP2, S60v5), S40, Sony Ericsson, Motorola, BlackBerry và Android. Bản cho Nokia là file jar/jad (J2ME, cần MIDP 2.0), bản Android là apk. Người dùng tải bản cài ở trang chủ máy chủ (mở bằng trình duyệt sẽ ra trang Tải).','Các tab: Symbian (sis, sisx, theme nth/thm), Java (jar, jad, jarx, zip, cab, cod, apk), Video (3gp, mp4, mpg, avi), Nhạc (mp3, amr, aac, mid, wav), Ảnh (jpg, png, gif), AI, Chat (tin nhắn) và Đăng. Danh sách ứng dụng, ảnh, video, nhạc được xáo trộn ngẫu nhiên mỗi lần vào hoặc làm mới.','Dùng không cần tài khoản: xem, tìm, tải. Cần đăng ký/đăng nhập (email + mật khẩu, không giới hạn độ dài) để đăng file, bình luận, chấm sao, chat. Ai cũng được đăng. Chỉ chủ bài mới cập nhật được bài của mình; quản trị viên không cập nhật hộ, chỉ xóa hoặc khóa tài khoản vi phạm.','Chi tiết ứng dụng giống CH Play: icon, mô tả không giới hạn, chức năng cụ thể, phiên bản, cách cài, video hướng dẫn, ảnh chụp màn hình, đánh giá sao, bình luận, trả lời, nhật ký cập nhật, ứng dụng liên quan, nút Tải/Xóa/Cập nhật. Khi đăng phải chọn nền tảng (Multiple, S60v3, S60v5, S40...) trước, rồi chọn kích thước màn hình và loại (game, ứng dụng, theme).','Tải về: máy hỏi lưu vào C: (bộ nhớ máy) hay E: (thẻ nhớ); thư mục MsvdownloadC hoặc MsvdownloadE. Trên Android chỉ có C: trừ khi máy có thẻ nhớ. Ảnh chỉ xem trực tiếp, không tự lưu. Video và nhạc phát ngay trong app; phím 4/6 tua, 2/8 âm lượng, 7 đổi khung hình, 0 lặp.','Điều khiển trên Nokia: d-pad hoặc phím 2/4/6/8 (giữ để lặp), 5 chọn, phím 1/3 đổi tab, 7 tìm, * lọc, # mở menu bánh răng, 0 làm mới. Menu bánh răng có tài khoản, hồ sơ, tìm người, giới thiệu, ngôn ngữ, giao diện ngày/đêm và màu, download, đăng, thông tin, thoát.','Chat: nhắn 1-1, tạo nhóm (tối đa 12 người), gửi ảnh, video, file, nút Emoji mở bảng emoji (tab nhóm, tìm theo tên). Tin của mình hiện ngay rồi mới báo Đang gửi/Đã gửi/Đã xem. Có sao chép, chuyển tiếp, xóa phía mình, thu hồi (xóa cả hai bên), báo cáo tin nhắn. Gõ @MSVAi trong chat hoặc bình luận để hỏi tôi. Emoji lưu trong tin nhắn dưới dạng mã {eN}, app tự vẽ thành hình.','Báo cáo vi phạm: người dùng báo cáo ứng dụng, tài khoản hoặc tin nhắn; quản trị viên xem danh sách rồi bỏ qua, cảnh cáo hoặc khóa tài khoản. Người bị cảnh cáo sẽ thấy thông báo khi mở app.','Máy cũ có thể không vào được HTTPS nên app thử HTTP trước rồi HTTPS. Nếu mất mạng app báo Mất kết nối. Đổi video sang 3gp/avi trên máy chủ CHƯA bật; hiện nên đổi bằng ffmpeg trước khi đăng (3gp: H.263 176x144 + AMR; mp4: H.264 baseline + AAC). Không hỗ trợ tải video YouTube hay nhạc Zing MP3 vì bản quyền.','Chọn game/app hợp máy: xem nền tảng ghi trên bài (S60v3 cho E63/E71/E72, S60v5 cho cảm ứng như 5800, S40 cho Nokia 6300/C2, Multiple là chạy nhiều máy). File sis/sisx cài trực tiếp trên Symbian (có thể cần bỏ kiểm tra chữ ký hoặc ký lại); jar/jad cài J2ME. Nếu không rõ máy người dùng, hãy hỏi tên máy.'].join(' ');
var catCache = { t: 0, s: '' };
async function aiSys(env) {
  var now = Date.now();
  if (now - catCache.t > 300000) {
    var parts = []; var names = { sis: 'Symbian (sis/sisx/theme)', jar: 'Java/Android (jar,jad,zip,apk)', videos: 'Video', music: 'Nhạc', photos: 'Ảnh' };
    for (var ci = 0; ci < CATS.length; ci++) {
      try {
        var l = await env.META.list({ prefix: CATS[ci] + ':', limit: 40 }); var ts = [];
        for (var ki = 0; ki < l.keys.length; ki++) { var mt = l.keys[ki].metadata; if (mt && mt.title && ts.length < 12) ts.push(String(mt.title).slice(0, 30)); }
        parts.push(names[CATS[ci]] + ': ' + l.keys.length + (l.list_complete ? '' : '+') + ' mục' + (ts.length ? ' (vd: ' + ts.join(', ') + ')' : ''));
      } catch (e) {}
    }
    catCache = { t: now, s: ' Danh mục hiện có trên cửa hàng: ' + parts.join('; ') + '.' };
  }
  return AI_SYS + catCache.s;
}

// multi-line text safe for the pipe protocol: newline -> \u0001, pipe -> broken bar
function ml(s, n) {
  return String(s || '').replace(/\r/g, '').replace(/[\u0000\u0002-\u0009\u000b-\u001f]/g, ' ').replace(/\|/g, '\u00a6').replace(/\n/g, '\u0001').slice(0, n || 100000);
}
function unml(s) { return String(s || '').replace(/\u0001/g, '\n'); }
function pairOf(a, b) { return a < b ? a + '_' + b : b + '_' + a; }
function revKey(ts) { return String(99999999999999 - ts).padStart(14, '0') + rnd(1); }
function fileUrl(origin, k) { return k ? origin + '/f/' + encodeURI(k) : ''; }
function okUid(u) { return /^[0-9a-f]{12}$/.test(u || '') || u === BOT; }
function form(text) { return new URLSearchParams(String(text).slice(0, 1500000)); }
function stripThink(s) { return String(s || '').replace(/<think>[\s\S]*?<\/think>/g, '').trim(); }

async function askAI(env, msgs, pref) {
  var order = [];
  var p = String(pref || 'auto');
  if (p !== 'auto' && AI_MODELS[p]) order = order.concat(AI_MODELS[p]);
  order = order.concat(AI_MODELS.meta, AI_MODELS.google);
  var tried = {};
  for (var i = 0; i < order.length; i++) {
    var m = order[i];
    if (tried[m]) continue; tried[m] = 1;
    try {
      var r = await env.AI.run(m, { messages: msgs, max_tokens: /gemma/.test(m) ? 1200 : 450 });
      var t = r && (r.response || (r.choices && r.choices[0] && r.choices[0].message && r.choices[0].message.content));
      t = stripThink(t);
      if (t) return t;
    } catch (e) { /* next model */ }
  }
  return '';
}

async function getUser(env, uid) {
  var r = await env.META.get('user:' + uid);
  return r ? JSON.parse(r) : null;
}
async function putUser(env, uid, u) {
  await env.META.put('user:' + uid, JSON.stringify(u), { metadata: { n: u.name, a: u.av || 0 } });
}
async function isBanned(env, uid) { return !!(await env.META.get('ban:' + uid)); }

async function findItem(env, id) {
  if (!/^[A-Za-z0-9]+$/.test(id || '')) return null;
  var cat = await env.META.get('idx:' + id);
  var cats = cat ? [cat] : CATS;
  for (var i = 0; i < cats.length; i++) {
    var raw = await env.META.get(cats[i] + ':' + id);
    if (raw) return { cat: cats[i], meta: JSON.parse(raw) };
  }
  return null;
}
async function saveMeta(env, cat, meta) {
  await env.META.put(cat + ':' + meta.id, JSON.stringify(meta), { metadata: slim(meta) });
}
// KV metadata must stay < 1024 bytes
function slim(m) {
  var o = {};
  for (var k in m) o[k] = m[k];
  o.desc = String(o.desc || '').slice(0, 70);
  return o;
}
function itemLine(i, origin) {
  var icon = i.icon || ((i.key || '').indexOf('photos/') === 0 && i.size <= 30 * 1024 ? i.key : '');
  return [i.id, clean(i.title, 60), i.ext, Math.max(1, Math.round((i.size || 0) / 1024)), clean(i.cp, 60), fileUrl(origin, i.key), fileUrl(origin, icon), '', '',
    clean(i.desc, 120), clean(i.res, 40), clean(i.kind, 8), clean(i.uid, 12), clean(i.by, 24), i.uid && i.av ? origin + '/f/av/' + i.uid + '.png' : '',
    clean(i.ver, 14), i.avg || 0, i.rc || 0, i.cat || catOf(i.ext) || ''].join('|');
}
async function listItems(env, cats, uidFilter) {
  var items = [];
  for (var i = 0; i < cats.length; i++) {
    var l = await listCat(env, cats[i]);
    for (var j = 0; j < l.length; j++) { l[j].cat = cats[i]; items.push(l[j]); }
  }
  if (uidFilter) items = items.filter(function (x) { return x.uid === uidFilter; });
  return items;
}

async function deleteFileBlocks(env, key, budget) {
  var raw = await env.META.get('fm:' + key);
  if (raw) {
    var fm = JSON.parse(raw);
    for (var b = 0; b < fm.nb && budget.n > 0; b++) { await env.META.delete('file:' + key + '#' + b); budget.n--; }
    await env.META.delete('fm:' + key); budget.n--;
  } else { await env.META.delete('file:' + key); budget.n--; }
}

function serveBlocks(env, key, fm, headers) {
  var b = 0;
  var stream = new ReadableStream({
    async pull(ctrl) {
      if (b >= fm.nb) { ctrl.close(); return; }
      var buf = await env.META.get('file:' + key + '#' + b, 'arrayBuffer');
      b++;
      if (!buf) { ctrl.error(new Error('missing block')); return; }
      ctrl.enqueue(new Uint8Array(buf));
    }
  });
  headers['Content-Length'] = String(fm.size);
  return new Response(stream, { headers: headers });
}

async function convertCached() { return null; }

async function handle(req, env) {
  var url = new URL(req.url);
  var path = url.pathname;
  var q = url.searchParams;
  var ip = req.headers.get('CF-Connecting-IP') || 'x';
  var origin = url.origin;

  if ((path === '/' || path === '/tai') && req.method === 'GET') {
    return new Response(await landing(env), { headers: { 'Content-Type': 'text/html; charset=UTF-8', 'Cache-Control': 'no-cache' } });
  }

  if (path === '/api/list') {
    var cat = q.get('cat') || 'sis';
    var cats = cat === 'apps' ? ['sis', 'jar'] : cat === 'all' ? CATS : [cat];
    if (cats.some(function (c) { return CATS.indexOf(c) < 0; })) return txt('err|cat', 400);
    var items = await listItems(env, cats, okUid(q.get('uid')) ? q.get('uid') : '');
    items.sort(function (a, b) { return (b.time || 0) - (a.time || 0); });
    return new Response(items.map(function (i) { return itemLine(i, origin); }).join('\n'), { headers: { 'Content-Type': 'text/plain; charset=UTF-8', 'Cache-Control': 'no-cache' } });
  }

  if (path.indexOf('/f/') === 0) {
    var key;
    try { key = decodeURIComponent(path.slice(3)); } catch (e) { return txt('bad', 400); }
    if (!/^[A-Za-z0-9_\-\/\.]+$/.test(key) || key.indexOf('..') >= 0) return txt('bad', 400);
    var ext = key.split('.').pop().toLowerCase();
    var h = { 'Content-Type': MIME[ext] || 'application/octet-stream', 'Cache-Control': 'public, max-age=300' };
    if (['apk', 'jar', 'jad', 'zip', 'sis', 'sisx'].indexOf(ext) >= 0) h['Content-Disposition'] = 'attachment; filename="' + key.split('/').pop() + '"';
    var r = await env.META.getWithMetadata('file:' + key, { type: 'stream' });
    if (r.value) {
      var size = r.metadata && r.metadata.size;
      if (!size) {
        var m = key.match(/^([a-z]+)\/([A-Za-z0-9]+)\.[A-Za-z0-9]+$/);
        if (m) { var raw = await env.META.get(m[1] + ':' + m[2]); if (raw) size = JSON.parse(raw).size; }
      }
      if (size) h['Content-Length'] = String(size);
      return new Response(r.value, { headers: h });
    }
    var fr = await env.META.get('fm:' + key);
    if (!fr) return txt('not found', 404);
    return serveBlocks(env, key, JSON.parse(fr), h);
  }

  if ((path === '/api/register' || path === '/api/login') && req.method === 'POST') {
    if (limited('auth:' + ip, 15, 600000)) return txt('err|rate', 429);
    var f = new URLSearchParams((await req.text()).slice(0, 8000));
    var email = clean(f.get('email'), 80).toLowerCase();
    if (!/^[^\s@|]+@[^\s@|]+\.[^\s@|]+$/.test(email)) return txt('err|email', 400);
    var ph = String(f.get('ph') || '').toLowerCase();
    if (!/^[0-9a-f]{64}$/.test(ph)) {
      var pw = String(f.get('password') || '');
      if (!pw) return txt('err|weak', 400);
      ph = await sha256(email + ':' + pw + ':msv');
    }
    var uid = await uidOf(email);
    var raw2 = await env.META.get('user:' + uid);
    var user;
    if (path === '/api/register') {
      if (raw2) return txt('err|exists', 409);
      var salt = rnd(12);
      var nm = clean(f.get('name'), 24) || email.split('@')[0].slice(0, 24);
      user = { salt: salt, hash: await hashPw(ph, salt), name: nm, av: 0, created: Date.now() };
      await putUser(env, uid, user);
    } else {
      if (!raw2) return txt('err|badlogin', 401);
      user = JSON.parse(raw2);
      if (!sameStr(await hashPw(ph, user.salt), user.hash)) return txt('err|badlogin', 401);
    }
    if (await isBanned(env, uid)) return txt('err|banned', 403);
    var token = rnd(24);
    await putSession(env, token, { uid: uid, admin: false });
    return txt('ok|' + token + '|0|' + uid + '|' + user.name + '|' + (user.av || 0));
  }

  var s = await session(req, env);

  if (path === '/api/me') {
    if (!s) return txt('err|auth', 401);
    var uu = await getUser(env, s.uid);
    if (!uu) return txt('err|auth', 401);
    var wt = '', wn = 0; try { var wr0 = await env.META.get('warn:' + s.uid); if (wr0) { var w0 = JSON.parse(wr0); wn = w0.n || 0; if (!w0.ack) wt = clean(w0.text, 200); } } catch (e) {}
    return txt('ok|' + (s.admin ? '1' : '0') + '|' + s.uid + '|' + uu.name + '|' + (uu.av || 0) + '|' + wn + '|' + wt);
  }

  if (path === '/api/logout' && req.method === 'POST') {
    if (s) await env.META.delete('sess:' + s.token);
    return txt('ok');
  }

  if (path === '/api/nonce') {
    if (!s) return txt('err|auth', 401);
    if (limited('nonce:' + ip, 20, 600000)) return txt('err|rate', 429);
    var n = rnd(12);
    await env.META.put('nonce:' + n, s.uid, { expirationTtl: 90 });
    return txt('ok|' + n);
  }

  if (path === '/api/unlock' && req.method === 'POST') {
    if (!s) return txt('err|auth', 401);
    if (limited('unlock:' + ip, 8, 600000) || limited('unlock:' + s.uid, 8, 600000)) return txt('err|rate', 429);
    var uf = new URLSearchParams((await req.text()).slice(0, 300));
    var nn = String(uf.get('n') || ''), rr = String(uf.get('r') || '').toLowerCase();
    if (!/^[0-9a-f]{24}$/.test(nn) || !/^[0-9a-f]{64}$/.test(rr)) return txt('err|bad', 400);
    var owner = await env.META.get('nonce:' + nn);
    await env.META.delete('nonce:' + nn);
    if (!owner || owner !== s.uid || !env.ADMIN_CODE) return txt('err|bad', 403);
    var want = await sha256(nn + ':' + String(env.ADMIN_CODE).toUpperCase());
    if (!sameStr(want, rr)) return txt('err|bad', 403);
    await putSession(env, s.token, { uid: s.uid, admin: true });
    return txt('ok|1');
  }

  if (path === '/api/profile' && req.method === 'POST') {
    if (!s) return txt('err|auth', 401);
    var pu = await getUser(env, s.uid);
    if (!pu) return txt('err|auth', 401);
    var newName = clean(q.get('name'), 24);
    if (newName) pu.name = newName;
    if (q.get('bio') !== null) pu.bio = clean(q.get('bio'), 160);
    await putUser(env, s.uid, pu);
    return txt('ok|' + pu.name);
  }

  if (path === '/api/avatar' && req.method === 'POST') {
    if (!s) return txt('err|auth', 401);
    if (limited('av:' + s.uid, 10, 3600000)) return txt('err|rate', 429);
    var ab = new Uint8Array(await req.arrayBuffer());
    var sig = [137, 80, 78, 71, 13, 10, 26, 10];
    if (ab.length < 40 || ab.length > 40 * 1024 || sig.some(function (v, i) { return ab[i] !== v; })) return txt('err|type', 400);
    var au = await getUser(env, s.uid);
    if (!au) return txt('err|auth', 401);
    au.av = (au.av || 0) + 1;
    await env.META.put('file:av/' + s.uid + '.png', ab, { metadata: { size: ab.length } });
    await putUser(env, s.uid, au);
    return txt('ok|' + au.av);
  }

  // ---------- small attachments: icons, screenshots, thumbnails, chat files ----------
  if (path === '/api/img' && req.method === 'POST') {
    if (!s) return txt('err|auth', 401);
    if (limited('img:' + s.uid, 150, 3600000)) return txt('err|rate', 429);
    var iext = clean(q.get('ext'), 5).toLowerCase();
    if (IMG_EXTS.indexOf(iext) < 0) return txt('err|type', 400);
    var ilen = parseInt(req.headers.get('Content-Length') || '0', 10);
    if (ilen > IMG_MAX) return txt('err|big', 413);
    var ib = await req.arrayBuffer();
    if (ib.byteLength === 0) return txt('err|empty', 400);
    if (ib.byteLength > IMG_MAX) return txt('err|big', 413);
    var ik = 'att/' + Date.now().toString(36) + rnd(3) + '.' + iext;
    await env.META.put('file:' + ik, ib, { metadata: { size: ib.byteLength } });
    return txt('ok|' + ik);
  }

  // ---------- chunked upload for files of any size ----------
  if (path === '/api/up/start' && req.method === 'POST') {
    if (!s) return txt('err|auth', 401);
    if (await isBanned(env, s.uid)) return txt('err|banned', 403);
    if (limited('up:' + s.uid, 30, 3600000)) return txt('err|rate', 429);
    var sext = clean(q.get('ext'), 8).toLowerCase();
    var scat = catOf(sext);
    if (!scat) return txt('err|type', 400);
    var cntRaw = await env.META.get('cnt:' + s.uid);
    var cnt = cntRaw ? parseInt(cntRaw, 10) || 0 : 0;
    if (!s.admin && cnt >= MAX_ITEMS_PER_USER) return txt('err|quota', 429);
    var sid = Date.now().toString(36) + rnd(2);
    var u = rnd(12);
    var skey = scat + '/' + sid + '.' + sext;
    await env.META.put('us:' + u, JSON.stringify({ uid: s.uid, cat: scat, ext: sext, key: skey, id: sid }), { expirationTtl: 86400 });
    return txt('ok|' + u + '|' + skey + '|' + sid);
  }

  if (path === '/api/up/chunk' && req.method === 'POST') {
    if (!s) return txt('err|auth', 401);
    var cu = q.get('u') || '', cn = parseInt(q.get('n') || '-1', 10);
    if (!/^[0-9a-f]{24}$/.test(cu) || !(cn >= 0 && cn < 700)) return txt('err|bad', 400);
    var cb = await req.arrayBuffer();
    if (cb.byteLength === 0) return txt('err|empty', 400);
    if (cb.byteLength > CH_MAX) return txt('err|big', 413);
    await env.META.put('uc:' + cu + ':' + cn, cb, { expirationTtl: 86400 });
    return txt('ok|' + cb.byteLength);
  }

  if (path === '/api/up/merge' && req.method === 'POST') {
    if (!s) return txt('err|auth', 401);
    var mu = q.get('u') || '', mb = parseInt(q.get('b') || '-1', 10), mf = parseInt(q.get('from') || '-1', 10), mt = parseInt(q.get('to') || '-1', 10);
    if (!/^[0-9a-f]{24}$/.test(mu) || mb < 0 || mb >= MAX_BLOCKS || mf < 0 || mt <= mf || mt - mf > MERGE_MAX) return txt('err|bad', 400);
    var us = await env.META.get('us:' + mu);
    if (!us) return txt('err|none', 404);
    var usv = JSON.parse(us);
    if (usv.uid !== s.uid) return txt('err|noperm', 403);
    var parts = [], total = 0;
    for (var ci = mf; ci < mt; ci++) {
      var b = await env.META.get('uc:' + mu + ':' + ci, 'arrayBuffer');
      if (!b) return txt('err|missing|' + ci, 409);
      parts.push(new Uint8Array(b)); total += b.byteLength;
    }
    var all = new Uint8Array(total), off = 0;
    for (var pi = 0; pi < parts.length; pi++) { all.set(parts[pi], off); off += parts[pi].length; }
    await env.META.put('file:' + usv.key + '#' + mb, all.buffer);
    return txt('ok|' + total);
  }

  if (path === '/api/up/finish' && req.method === 'POST') {
    if (!s) return txt('err|auth', 401);
    var fu = q.get('u') || '', nb = parseInt(q.get('nb') || '0', 10), fsize = parseInt(q.get('size') || '0', 10);
    if (!/^[0-9a-f]{24}$/.test(fu) || !(nb >= 1 && nb <= MAX_BLOCKS) || !(fsize > 0)) return txt('err|bad', 400);
    var fr0 = await env.META.get('us:' + fu);
    if (!fr0) return txt('err|none', 404);
    var fus = JSON.parse(fr0);
    if (fus.uid !== s.uid) return txt('err|noperm', 403);
    var chk = await env.META.get('file:' + fus.key + '#' + (nb - 1), 'arrayBuffer');
    if (!chk) return txt('err|missing', 409);
    var d = form(await req.text());
    var fu0 = await getUser(env, s.uid);
    if (!fu0) return txt('err|auth', 401);
    var updId = clean(d.get('upd'), 20);
    var kind = clean(d.get('kind'), 8).toLowerCase();
    var longText = ml(d.get('text'), 200000), feat = ml(d.get('feat'), 100000), how = ml(d.get('how'), 100000);
    var ver = clean(d.get('ver'), 14);
    var shots = clean(d.get('shots'), 600).split(' ').filter(function (x) { return /^att\/[A-Za-z0-9]+\.[a-z0-9]+$/.test(x); }).slice(0, 8);
    var iconK = clean(d.get('icon'), 80); if (!/^att\/[A-Za-z0-9]+\.[a-z0-9]+$/.test(iconK)) iconK = '';
    var videoK = clean(d.get('video'), 200);
    var fileMeta = { size: fsize, nb: nb };
    await env.META.put('fm:' + fus.key, JSON.stringify(fileMeta));
    var now = Date.now();
    if (updId) {
      var it = await findItem(env, updId);
      if (!it) return txt('err|none', 404);
      if (it.meta.uid !== s.uid) return txt('err|noperm', 403);
      if (it.cat !== fus.cat) return txt('err|type', 400);
      var oldKey = it.meta.key;
      it.meta.key = fus.key; it.meta.ext = fus.ext; it.meta.size = fsize; it.meta.time = now;
      if (ver) it.meta.ver = ver;
      if (clean(d.get('title'), 50)) it.meta.title = clean(d.get('title'), 50);
      await saveMeta(env, it.cat, it.meta);
      var dr = await env.META.get('det:' + updId); var det = dr ? JSON.parse(dr) : { cat: it.cat, log: [] };
      det.log = (det.log || []).slice(-19); det.log.push({ v: ver || '', t: now, x: feat || longText || '' });
      if (longText) det.text = longText; if (how) det.how = how; if (feat) det.feat = feat;
      await env.META.put('det:' + updId, JSON.stringify(det));
      await deleteFileBlocks(env, oldKey, { n: 20 });
      return txt('ok|' + it.cat + '|' + updId);
    }
    var cnt2Raw = await env.META.get('cnt:' + s.uid); var cnt2 = cnt2Raw ? parseInt(cnt2Raw, 10) || 0 : 0;
    var meta = {
      id: fus.id, key: fus.key, ext: fus.ext, size: fsize, time: now, title: clean(d.get('title'), 50) || fus.id,
      desc: clean(longText.replace(/\u0001/g, ' '), 70), res: clean(d.get('res'), 30), cp: clean(d.get('cp'), 60), ver: ver,
      kind: KINDS.indexOf(kind) >= 0 ? kind : 'other', uid: s.uid, by: fu0.name, av: fu0.av ? 1 : 0, icon: iconK, avg: 0, rc: 0
    };
    await saveMeta(env, fus.cat, meta);
    await env.META.put('idx:' + fus.id, fus.cat);
    await env.META.put('det:' + fus.id, JSON.stringify({ cat: fus.cat, text: longText, feat: feat, how: how, video: videoK, shots: shots, log: [] }));
    await env.META.put('cnt:' + s.uid, String(cnt2 + 1));
    return txt('ok|' + fus.cat + '|' + fus.id);
  }

  // legacy one-shot upload (small files)
  if (path === '/api/upload' && req.method === 'POST') {
    if (!s) return txt('err|auth', 401);
    if (await isBanned(env, s.uid)) return txt('err|banned', 403);
    if (limited('up:' + s.uid, 30, 3600000)) return txt('err|rate', 429);
    var uext = clean(q.get('ext'), 8).toLowerCase();
    var ucat = catOf(uext);
    if (!ucat) return txt('err|type', 400);
    var len = parseInt(req.headers.get('Content-Length') || '0', 10);
    if (len > 20 * 1024 * 1024) return txt('err|big', 413);
    var cntRaw1 = await env.META.get('cnt:' + s.uid);
    var cnt1 = cntRaw1 ? parseInt(cntRaw1, 10) || 0 : 0;
    if (!s.admin && cnt1 >= MAX_ITEMS_PER_USER) return txt('err|quota', 429);
    var body = await req.arrayBuffer();
    if (body.byteLength === 0) return txt('err|empty', 400);
    if (body.byteLength > 20 * 1024 * 1024) return txt('err|big', 413);
    var upu = await getUser(env, s.uid);
    if (!upu) return txt('err|auth', 401);
    var id = Date.now().toString(36) + rnd(2);
    var fkey = ucat + '/' + id + '.' + uext;
    await env.META.put('file:' + fkey, body, { metadata: { size: body.byteLength } });
    var kind1 = clean(q.get('kind'), 8).toLowerCase();
    var meta1 = { id: id, key: fkey, ext: uext, size: body.byteLength, time: Date.now(), title: clean(q.get('title'), 50) || id, desc: clean(q.get('desc'), 70), res: clean(q.get('res'), 30), cp: clean(q.get('cp'), 60), ver: clean(q.get('ver'), 14), kind: KINDS.indexOf(kind1) >= 0 ? kind1 : 'other', uid: s.uid, by: upu.name, av: upu.av ? 1 : 0, icon: '', avg: 0, rc: 0 };
    await saveMeta(env, ucat, meta1);
    await env.META.put('idx:' + id, ucat);
    await env.META.put('cnt:' + s.uid, String(cnt1 + 1));
    return txt('ok|' + ucat + '|' + id);
  }

  // ---------- item detail, related, reviews ----------
  if (path === '/api/like' && req.method === 'POST') {
    if (!s) return txt('err|auth', 401);
    if (limited('like:' + s.uid, 120, 3600000)) return txt('err|rate', 429);
    var lit = await findItem(env, q.get('id'));
    if (!lit) return txt('err|none', 404);
    var lkey = 'lk:' + lit.meta.id + ':' + s.uid, ckey = 'lkc:' + lit.meta.id;
    var had = await env.META.get(lkey); var cur = parseInt(await env.META.get(ckey), 10) || 0;
    if (had) { await env.META.delete(lkey); cur = Math.max(0, cur - 1); } else { await env.META.put(lkey, '1'); cur = cur + 1; }
    await env.META.put(ckey, String(cur));
    return txt('ok|' + (had ? 0 : 1) + '|' + cur);
  }
  if (path === '/api/detail') {
    var it2 = await findItem(env, q.get('id'));
    if (!it2) return txt('err|none', 404);
    var dr2 = await env.META.get('det:' + it2.meta.id); var dd = dr2 ? JSON.parse(dr2) : {};
    var out = ['ok'];
    out.push('text|' + ml(dd.text || it2.meta.desc, 200000));
    out.push('feat|' + ml(dd.feat, 100000));
    out.push('how|' + ml(dd.how, 100000));
    out.push('video|' + clean(dd.video, 200));
    var lkc = await env.META.get('lkc:' + it2.meta.id); var lkm = s ? await env.META.get('lk:' + it2.meta.id + ':' + s.uid) : null;
    out.push('likes|' + (parseInt(lkc, 10) || 0) + '|' + (lkm ? 1 : 0));
    var subv = 0; if (s && it2.meta.uid && it2.meta.uid !== s.uid) { subv = (await env.META.get('fo:' + s.uid + ':' + it2.meta.uid)) ? 1 : 0; }
    out.push('sub|' + subv);
    out.push('shots|' + (dd.shots || []).map(function (k) { return fileUrl(origin, k); }).join(' '));
    (dd.log || []).slice().reverse().forEach(function (l) { out.push('log|' + clean(l.v, 14) + '|' + (l.t || 0) + '|' + ml(l.x, 4000)); });
    return new Response(out.join('\n'), { headers: { 'Content-Type': 'text/plain; charset=UTF-8', 'Cache-Control': 'no-cache' } });
  }

  if (path === '/api/related') {
    var it3 = await findItem(env, q.get('id'));
    if (!it3) return txt('', 200);
    var cands = (await listItems(env, [it3.cat])).filter(function (x) { return x.id !== it3.meta.id; });
    cands.sort(function (a, b) {
      var sa = (a.kind === it3.meta.kind ? 2 : 0) + ((a.avg || 0) / 50), sb = (b.kind === it3.meta.kind ? 2 : 0) + ((b.avg || 0) / 50);
      return sb - sa || (b.time || 0) - (a.time || 0);
    });
    return new Response(cands.slice(0, 8).map(function (i) { return itemLine(i, origin); }).join('\n'), { headers: { 'Content-Type': 'text/plain; charset=UTF-8', 'Cache-Control': 'no-cache' } });
  }

  if (path === '/api/reviews') {
    var rid = q.get('id') || '';
    if (!/^[A-Za-z0-9]+$/.test(rid)) return txt('err|bad', 400);
    var lr = await env.META.list({ prefix: 'rv:' + rid + ':', cursor: q.get('cursor') || undefined, limit: 15 });
    var rows = ['ok|' + (lr.list_complete ? '' : lr.cursor)];
    var vals = await Promise.all(lr.keys.map(function (k) { return env.META.get(k.name); }));
    var revs = vals.filter(Boolean).map(function (v) { return JSON.parse(v); });
    revs.sort(function (a, b) { return (b.ts || 0) - (a.ts || 0); });
    revs.forEach(function (v) {
      rows.push(['r', v.uid, clean(v.name, 24), v.av ? origin + '/f/av/' + v.uid + '.png' : '', v.stars || 0, v.ts || 0, ml(v.text, 2000)].join('|'));
      (v.rep || []).forEach(function (p) { rows.push(['p', v.uid, p.uid, clean(p.name, 24), p.ts || 0, ml(p.text, 1500)].join('|')); });
    });
    return new Response(rows.join('\n'), { headers: { 'Content-Type': 'text/plain; charset=UTF-8', 'Cache-Control': 'no-cache' } });
  }

  if (path === '/api/review' && req.method === 'POST') {
    if (!s) return txt('err|auth', 401);
    if (limited('rv:' + s.uid, 40, 3600000)) return txt('err|rate', 429);
    if (await isBanned(env, s.uid)) return txt('err|banned', 403);
    var rf = form(await req.text());
    var rid2 = clean(rf.get('id'), 20);
    var stars = Math.max(0, Math.min(5, parseInt(rf.get('stars') || '0', 10) || 0));
    var rtext = ml(rf.get('text'), 2000);
    if (!stars && !rtext) return txt('err|empty', 400);
    var it4 = await findItem(env, rid2);
    if (!it4) return txt('err|none', 404);
    var ru = await getUser(env, s.uid);
    if (!ru) return txt('err|auth', 401);
    var rk = 'rv:' + rid2 + ':' + s.uid;
    var oldRaw = await env.META.get(rk);
    var old = oldRaw ? JSON.parse(oldRaw) : null;
    var rv = old || { uid: s.uid, rep: [] };
    var oldStars = old ? old.stars || 0 : 0;
    rv.name = ru.name; rv.av = ru.av ? 1 : 0; rv.stars = stars; rv.text = rtext; rv.ts = Date.now();
    var aggRaw = await env.META.get('agg:' + rid2); var agg = aggRaw ? JSON.parse(aggRaw) : { s: 0, c: 0 };
    agg.s += stars - oldStars; agg.c += (stars > 0 ? 1 : 0) - (oldStars > 0 ? 1 : 0);
    if (agg.c < 0) agg.c = 0; if (agg.s < 0) agg.s = 0;
    if (/@msvai\b/i.test(rtext) && env.AI) {
      var ans = await askAI(env, [{ role: 'system', content: (await aiSys(env)) + ' Đang trả lời một bình luận về ứng dụng "' + it4.meta.title + '" (' + it4.meta.kind + ', ' + it4.meta.ext + ').' }, { role: 'user', content: unml(rtext).replace(/@msvai/ig, '').trim() || 'Giới thiệu ứng dụng này.' }], 'auto');
      if (ans) { rv.rep = (rv.rep || []).slice(-19); rv.rep.push({ uid: BOT, name: 'MSVAi', ts: Date.now(), text: ml(ans, 1500) }); }
    }
    await env.META.put(rk, JSON.stringify(rv));
    await env.META.put('agg:' + rid2, JSON.stringify(agg));
    it4.meta.rc = agg.c; it4.meta.avg = agg.c ? Math.round(agg.s * 10 / agg.c) : 0;
    await saveMeta(env, it4.cat, it4.meta);
    return txt('ok|' + it4.meta.avg + '|' + it4.meta.rc);
  }

  if (path === '/api/reply' && req.method === 'POST') {
    if (!s) return txt('err|auth', 401);
    if (limited('rp:' + s.uid, 60, 3600000)) return txt('err|rate', 429);
    if (await isBanned(env, s.uid)) return txt('err|banned', 403);
    var pf = form(await req.text());
    var pid = clean(pf.get('id'), 20), puid = clean(pf.get('ruid'), 12), ptext = ml(pf.get('text'), 1500);
    if (!ptext || !okUid(puid)) return txt('err|bad', 400);
    var pk = 'rv:' + pid + ':' + puid, praw = await env.META.get(pk);
    if (!praw) return txt('err|none', 404);
    var prv = JSON.parse(praw), pru = await getUser(env, s.uid);
    if (!pru) return txt('err|auth', 401);
    prv.rep = (prv.rep || []).slice(-19); prv.rep.push({ uid: s.uid, name: pru.name, ts: Date.now(), text: ptext });
    if (/@msvai\b/i.test(ptext) && env.AI) {
      var it5 = await findItem(env, pid);
      var ans2 = await askAI(env, [{ role: 'system', content: (await aiSys(env)) + (it5 ? ' Chủ đề: ứng dụng "' + it5.meta.title + '".' : '') }, { role: 'user', content: unml(ptext).replace(/@msvai/ig, '').trim() || 'Xin chào' }], 'auto');
      if (ans2) prv.rep.push({ uid: BOT, name: 'MSVAi', ts: Date.now(), text: ml(ans2, 1500) });
    }
    await env.META.put(pk, JSON.stringify(prv));
    return txt('ok');
  }

  if (path === '/api/review/del' && req.method === 'POST') {
    if (!s) return txt('err|auth', 401);
    var did0 = q.get('id') || '', duid = q.get('uid') || s.uid;
    if (!/^[A-Za-z0-9]+$/.test(did0) || !okUid(duid)) return txt('err|bad', 400);
    var it6 = await findItem(env, did0);
    if (!s.admin && duid !== s.uid && !(it6 && it6.meta.uid === s.uid)) return txt('err|noperm', 403);
    var dk = 'rv:' + did0 + ':' + duid, draw = await env.META.get(dk);
    if (!draw) return txt('err|none', 404);
    var dv = JSON.parse(draw);
    await env.META.delete(dk);
    if (dv.stars > 0) {
      var ag2 = await env.META.get('agg:' + did0); var agg2 = ag2 ? JSON.parse(ag2) : { s: 0, c: 0 };
      agg2.s = Math.max(0, agg2.s - dv.stars); agg2.c = Math.max(0, agg2.c - 1);
      await env.META.put('agg:' + did0, JSON.stringify(agg2));
      if (it6) { it6.meta.rc = agg2.c; it6.meta.avg = agg2.c ? Math.round(agg2.s * 10 / agg2.c) : 0; await saveMeta(env, it6.cat, it6.meta); }
    }
    return txt('ok');
  }

  if (path === '/api/delete' && req.method === 'POST') {
    if (!s) return txt('err|auth', 401);
    var dcat = q.get('cat') || '', did = q.get('id') || '';
    if (CATS.indexOf(dcat) < 0 || !/^[A-Za-z0-9]+$/.test(did)) return txt('err|bad', 400);
    var mraw = await env.META.get(dcat + ':' + did);
    if (!mraw) return txt('err|none', 404);
    var mm = JSON.parse(mraw);
    if (!s.admin && mm.uid !== s.uid) return txt('err|noperm', 403);
    var budget = { n: 44 };
    await env.META.delete(dcat + ':' + did);
    if (mm.key) await deleteFileBlocks(env, mm.key, budget);
    await env.META.delete('det:' + did); await env.META.delete('idx:' + did); await env.META.delete('agg:' + did);
    if (budget.n > 8) {
      var rl = await env.META.list({ prefix: 'rv:' + did + ':', limit: Math.min(budget.n - 4, 30) });
      for (var ri = 0; ri < rl.keys.length; ri++) await env.META.delete(rl.keys[ri].name);
    }
    if (mm.uid) {
      var c2 = await env.META.get('cnt:' + mm.uid);
      var cn = Math.max(0, (c2 ? parseInt(c2, 10) || 0 : 0) - 1);
      await env.META.put('cnt:' + mm.uid, String(cn));
    }
    return txt('ok');
  }

  if ((path === '/api/ban' || path === '/api/unban') && req.method === 'POST') {
    if (!s || !s.admin) return txt('err|noperm', 403);
    var buid = q.get('uid') || '';
    if (!/^[0-9a-f]{12}$/.test(buid)) return txt('err|bad', 400);
    if (buid === s.uid) return txt('err|self', 400);
    if (path === '/api/ban') await env.META.put('ban:' + buid, '1'); else await env.META.delete('ban:' + buid);
    return txt('ok');
  }

  // ---------- bao cao vi pham, canh cao ----------
  if (path === '/api/report' && req.method === 'POST') {
    if (!s) return txt('err|auth', 401);
    var rd = new URLSearchParams(await req.text());
    var rk = clean(rd.get('kind'), 6); if (['item', 'user', 'msg'].indexOf(rk) < 0) return txt('err|bad', 400);
    var rid = clean(rd.get('id'), 40), rt = clean(rd.get('tuid'), 12), rwhy = clean(rd.get('why'), 200), tname = clean(rd.get('label'), 50);
    if (rk === 'item') { var rit = await findItem(env, rid); if (!rit) return txt('err|none', 404); rt = rit.meta.uid || ''; tname = rit.meta.title || tname; }
    else if (rk === 'user') { var ru = await getUser(env, rid); if (!ru) return txt('err|none', 404); rt = rid; tname = ru.name || tname; }
    if (rt === s.uid) return txt('err|self', 400);
    var dk = 'repd:' + s.uid + ':' + rk + ':' + rid;
    if (await env.META.get(dk)) return txt('err|dup', 409);
    var me0 = await getUser(env, s.uid); var repId = Date.now().toString(36) + rnd(2);
    await env.META.put(dk, '1', { expirationTtl: 3 * 86400 });
    await env.META.put('rep:' + repId, JSON.stringify({ id: repId, kind: rk, tid: rid, tuid: /^[0-9a-f]{12}$/.test(rt) ? rt : '', why: rwhy, by: s.uid, byName: me0 ? me0.name : '', tname: tname, time: Date.now(), st: 'open' }), { expirationTtl: 90 * 86400 });
    return txt('ok');
  }
  if (path === '/api/admin/reports') {
    if (!s || !s.admin) return txt('err|noperm', 403);
    var rl = await env.META.list({ prefix: 'rep:', limit: 100 }); var rrows = ['ok']; var rkeys = rl.keys.slice().reverse();
    for (var rj = 0; rj < rkeys.length && rj < 35; rj++) {
      var rraw = await env.META.get(rkeys[rj].name); if (!rraw) continue; var rr = JSON.parse(rraw);
      rrows.push([rr.id, rr.kind, rr.tid, rr.tuid, rr.st, clean(rr.byName, 20), rr.time, clean(rr.tname, 40), clean(rr.why, 80) || '-'].join('|'));
    }
    return txt(rrows.join('\n'));
  }
  if (path === '/api/admin/rep' && req.method === 'POST') {
    if (!s || !s.admin) return txt('err|noperm', 403);
    var ad = new URLSearchParams(await req.text()); var aid = clean(ad.get('id'), 20), act = clean(ad.get('act'), 8);
    var araw = await env.META.get('rep:' + aid); if (!araw) return txt('err|none', 404); var ar = JSON.parse(araw);
    if (act === 'dismiss') ar.st = 'dismissed';
    else if (act === 'warn') {
      if (!/^[0-9a-f]{12}$/.test(ar.tuid)) return txt('err|notarget', 400);
      var wr = await env.META.get('warn:' + ar.tuid); var wv = wr ? JSON.parse(wr) : { n: 0 };
      wv.n = (wv.n || 0) + 1; wv.text = clean(ad.get('note'), 200) || 'Nội dung bạn đăng vi phạm quy định của MSV store.'; wv.ack = false;
      await env.META.put('warn:' + ar.tuid, JSON.stringify(wv)); ar.st = 'warned';
    } else if (act === 'ban') {
      if (!/^[0-9a-f]{12}$/.test(ar.tuid) || ar.tuid === s.uid) return txt('err|notarget', 400);
      await env.META.put('ban:' + ar.tuid, '1'); ar.st = 'banned';
    } else return txt('err|bad', 400);
    await env.META.put('rep:' + aid, JSON.stringify(ar), { expirationTtl: 90 * 86400 });
    return txt('ok');
  }
  if (path === '/api/warn/ack' && req.method === 'POST') {
    if (!s) return txt('err|auth', 401);
    var wk = await env.META.get('warn:' + s.uid);
    if (wk) { var wo = JSON.parse(wk); wo.ack = true; await env.META.put('warn:' + s.uid, JSON.stringify(wo)); }
    return txt('ok');
  }

  // ---------- people, follow, messenger ----------
  if (path === '/api/users') {
    var needle = clean(q.get('q'), 30).toLowerCase();
    var ul = await env.META.list({ prefix: 'user:', limit: 1000 });
    var us2 = [];
    for (var ui = 0; ui < ul.keys.length && us2.length < 25; ui++) {
      var mt0 = ul.keys[ui].metadata;
      if (!mt0) continue;
      if (!needle || String(mt0.n || '').toLowerCase().indexOf(needle) >= 0) us2.push(ul.keys[ui].name.slice(5) + '|' + clean(mt0.n, 24) + '|' + (mt0.a ? origin + '/f/av/' + ul.keys[ui].name.slice(5) + '.png' : ''));
    }
    return new Response(['ok'].concat(us2).join('\n'), { headers: { 'Content-Type': 'text/plain; charset=UTF-8', 'Cache-Control': 'no-cache' } });
  }

  if (path === '/api/user') {
    var tuid = q.get('uid') || '';
    if (tuid === BOT) return txt('ok|' + BOT + '|MSVAi||0|0|0|0|0|Trợ lý của cửa hàng MSV store. Gõ @MSVAi ở bình luận hoặc tin nhắn để hỏi.');
    if (!/^[0-9a-f]{12}$/.test(tuid)) return txt('err|bad', 400);
    var tu = await getUser(env, tuid);
    if (!tu) return txt('err|none', 404);
    var fl1 = await env.META.list({ prefix: 'fb:' + tuid + ':', limit: 1000 });
    var fl2 = await env.META.list({ prefix: 'fo:' + tuid + ':', limit: 1000 });
    var iF = 0, fM = 0;
    if (s) { iF = (await env.META.get('fo:' + s.uid + ':' + tuid)) !== null ? 1 : 0; fM = (await env.META.get('fo:' + tuid + ':' + s.uid)) !== null ? 1 : 0; }
    var nItems = (await listItems(env, CATS, tuid)).length;
    return txt('ok|' + tuid + '|' + clean(tu.name, 24) + '|' + (tu.av ? origin + '/f/av/' + tuid + '.png' : '') + '|' + fl1.keys.length + '|' + fl2.keys.length + '|' + nItems + '|' + iF + '|' + fM + '|' + clean(tu.bio, 160));
  }

  if ((path === '/api/follow' || path === '/api/unfollow') && req.method === 'POST') {
    if (!s) return txt('err|auth', 401);
    var fuid = q.get('uid') || '';
    if (!/^[0-9a-f]{12}$/.test(fuid) || fuid === s.uid) return txt('err|bad', 400);
    if (path === '/api/follow') {
      if (limited('fol:' + s.uid, 100, 3600000)) return txt('err|rate', 429);
      var ft = await getUser(env, fuid), fm2 = await getUser(env, s.uid);
      if (!ft || !fm2) return txt('err|none', 404);
      await env.META.put('fo:' + s.uid + ':' + fuid, '1', { metadata: { n: ft.name, a: ft.av ? 1 : 0 } });
      await env.META.put('fb:' + fuid + ':' + s.uid, '1', { metadata: { n: fm2.name, a: fm2.av ? 1 : 0 } });
    } else {
      await env.META.delete('fo:' + s.uid + ':' + fuid);
      await env.META.delete('fb:' + fuid + ':' + s.uid);
    }
    return txt('ok');
  }

  if (path === '/api/follows') {
    var wuid = q.get('uid') || (s ? s.uid : '');
    var kind2 = q.get('kind') === 'followers' ? 'fb:' : 'fo:';
    if (!/^[0-9a-f]{12}$/.test(wuid)) return txt('err|bad', 400);
    var fl = await env.META.list({ prefix: kind2 + wuid + ':', limit: 60 });
    var fr = ['ok'];
    fl.keys.forEach(function (k) { var o = k.name.split(':')[2]; var mt1 = k.metadata || {}; fr.push(o + '|' + clean(mt1.n, 24) + '|' + (mt1.a ? origin + '/f/av/' + o + '.png' : '')); });
    return new Response(fr.join('\n'), { headers: { 'Content-Type': 'text/plain; charset=UTF-8', 'Cache-Control': 'no-cache' } });
  }

  if (path === '/api/dm/inbox') {
    if (!s) return txt('err|auth', 401);
    var il = await env.META.list({ prefix: 'inb:' + s.uid + ':', limit: 100 });
    var rowsI = il.keys.map(function (k) { return k.metadata || {}; }).sort(function (a, b) { return (b.ts || 0) - (a.ts || 0); });
    return new Response(['ok'].concat(rowsI.map(function (m) { return [m.o, clean(m.n, 24), m.a ? origin + '/f/av/' + m.o + '.png' : '', ml(m.l, 80), m.ts || 0, m.u || 0].join('|'); })).join('\n'), { headers: { 'Content-Type': 'text/plain; charset=UTF-8', 'Cache-Control': 'no-cache' } });
  }

  if (path === '/api/dm/chat') {
    if (!s) return txt('err|auth', 401);
    var cuid = q.get('uid') || '';
    if (!okUid(cuid)) return txt('err|bad', 400);
    var pair = pairOf(s.uid, cuid);
    var clrRaw = await env.META.get('clr:' + s.uid + ':' + cuid); var clr = clrRaw ? parseInt(clrRaw, 10) || 0 : 0;
    var ml2 = await env.META.list({ prefix: 'dm:' + pair + ':', cursor: q.get('cursor') || undefined, limit: 20 });
    var mv = await Promise.all(ml2.keys.map(function (k) { return env.META.get(k.name); }));
    var hidL = await env.META.list({ prefix: 'hid:' + s.uid + ':' + pair + ':', limit: 200 });
    var hidS = {}; hidL.keys.forEach(function (k) { hidS[k.name.split(':')[3]] = 1; });
    var prd = cuid === BOT ? '0' : ((await env.META.get('rd:' + cuid + ':' + s.uid)) || '0');
    var rowsC = ['ok|' + (ml2.list_complete ? '' : ml2.cursor) + '|' + prd];
    var newestThem = 0;
    mv.filter(Boolean).map(function (v) { return JSON.parse(v); }).forEach(function (m) {
      if (m.f !== s.uid && m.ts > newestThem) newestThem = m.ts;
      if (m.ts <= clr || hidS[m.id]) return;
      rowsC.push([m.f === s.uid ? 'me' : 'them', ml(m.t, 3000), fileUrl(origin, m.a), m.ts, m.id].join('|'));
    });
    if (newestThem && cuid !== BOT) {
      var ownRd = parseInt((await env.META.get('rd:' + s.uid + ':' + cuid)) || '0', 10) || 0;
      if (newestThem > ownRd) await env.META.put('rd:' + s.uid + ':' + cuid, String(Date.now()));
    }
    var ib0 = await env.META.getWithMetadata('inb:' + s.uid + ':' + cuid);
    if (ib0.metadata && ib0.metadata.u) { var im = ib0.metadata; im.u = 0; await env.META.put('inb:' + s.uid + ':' + cuid, '', { metadata: im }); }
    return new Response(rowsC.join('\n'), { headers: { 'Content-Type': 'text/plain; charset=UTF-8', 'Cache-Control': 'no-cache' } });
  }

  if (path === '/api/dm/send' && req.method === 'POST') {
    if (!s) return txt('err|auth', 401);
    if (limited('dm:' + s.uid, 120, 3600000)) return txt('err|rate', 429);
    if (await isBanned(env, s.uid)) return txt('err|banned', 403);
    var sf = form(await req.text());
    var to = clean(sf.get('to'), 12), stext = ml(sf.get('text'), 1500), satt = clean(sf.get('att'), 80);
    if (!okUid(to) || to === s.uid) return txt('err|bad', 400);
    if (satt && !/^att\/[A-Za-z0-9]+\.[a-z0-9]+$/.test(satt)) satt = '';
    if (!stext && !satt) return txt('err|empty', 400);
    var me = await getUser(env, s.uid);
    if (!me) return txt('err|auth', 401);
    var peer = to === BOT ? { name: 'MSVAi', av: 0 } : await getUser(env, to);
    if (!peer) return txt('err|none', 404);
    var pr2 = pairOf(s.uid, to), ts = Date.now();
    var mid = revKey(ts);
    await env.META.put('dm:' + pr2 + ':' + mid, JSON.stringify({ id: mid, f: s.uid, t: stext, a: satt, ts: ts }));
    var last = (stext || '[tệp]').replace(/\u0001/g, ' ').slice(0, 60);
    await env.META.put('inb:' + s.uid + ':' + to, '', { metadata: { o: to, n: peer.name, a: peer.av ? 1 : 0, l: last, ts: ts, u: 0 } });
    if (to !== BOT) {
      var ibRaw = await env.META.getWithMetadata('inb:' + to + ':' + s.uid);
      var un = ibRaw.metadata && ibRaw.metadata.u ? ibRaw.metadata.u : 0;
      await env.META.put('inb:' + to + ':' + s.uid, '', { metadata: { o: s.uid, n: me.name, a: me.av ? 1 : 0, l: last, ts: ts, u: Math.min(99, un + 1) } });
    }
    var botReply = '';
    if ((to === BOT || /@msvai\b/i.test(stext)) && env.AI) {
      if (limited('ai:' + s.uid, 40, 3600000)) { botReply = 'Bạn hỏi nhanh quá, đợi một lát nhé.'; }
      else {
        var hl = await env.META.list({ prefix: 'dm:' + pr2 + ':', limit: 8 });
        var hv = (await Promise.all(hl.keys.map(function (k) { return env.META.get(k.name); }))).filter(Boolean).map(function (v) { return JSON.parse(v); }).reverse();
        var msgs = [{ role: 'system', content: (await aiSys(env)) + (to === BOT ? '' : ' Bạn được gọi bằng @MSVAi trong cuộc trò chuyện giữa hai người dùng.') }];
        hv.forEach(function (m) { if (!m.t) return; msgs.push({ role: m.f === BOT ? 'assistant' : 'user', content: unml(m.t).replace(/@msvai/ig, '').trim().slice(0, 1200) }); });
        if (satt) msgs.push({ role: 'user', content: '(Người dùng đính kèm tệp ' + satt.split('.').pop() + ', bạn chưa xem được nội dung tệp.)' });
        if (msgs[msgs.length - 1].role !== 'user') msgs.push({ role: 'user', content: 'Xin chào' });
        botReply = await askAI(env, msgs.slice(0, 1).concat(msgs.slice(-9)), q.get('m') || 'auto');
        if (!botReply) botReply = 'MSVAi đang bận, thử lại sau nhé.';
      }
      var bts = Date.now() + 1, bid = revKey(bts);
      botReply = ml(botReply, 3000);
      await env.META.put('dm:' + pr2 + ':' + bid, JSON.stringify({ id: bid, f: BOT, t: botReply, a: '', ts: bts }));
      await env.META.put('inb:' + s.uid + ':' + to, '', { metadata: { o: to, n: peer.name, a: peer.av ? 1 : 0, l: botReply.replace(/\u0001/g, ' ').slice(0, 60), ts: bts, u: 0 } });
    }
    return txt('ok|' + mid + '|' + botReply);
  }

  if (path === '/api/dm/del' && req.method === 'POST') {
    if (!s) return txt('err|auth', 401);
    var xuid = q.get('uid') || '';
    if (!okUid(xuid)) return txt('err|bad', 400);
    var mode = q.get('mode') || 'me';
    if (mode === 'all' && xuid === BOT) {
      var bl = await env.META.list({ prefix: 'dm:' + pairOf(s.uid, BOT) + ':', limit: 44 });
      for (var bi = 0; bi < bl.keys.length; bi++) await env.META.delete(bl.keys[bi].name);
    }
    await env.META.put('clr:' + s.uid + ':' + xuid, String(Date.now() + 2));
    await env.META.delete('inb:' + s.uid + ':' + xuid);
    return txt('ok');
  }

  if (path === '/api/dm/delmsg' && req.method === 'POST') {
    if (!s) return txt('err|auth', 401);
    var yuid = q.get('uid') || '', yid = q.get('id') || '';
    if (!okUid(yuid) || !/^[0-9a-z]+$/.test(yid)) return txt('err|bad', 400);
    var ypair = pairOf(s.uid, yuid);
    if (q.get('mode') === 'me') { await env.META.put('hid:' + s.uid + ':' + ypair + ':' + yid, '1'); return txt('ok'); }
    var yk = 'dm:' + ypair + ':' + yid, yraw = await env.META.get(yk);
    if (!yraw) return txt('err|none', 404);
    if (JSON.parse(yraw).f !== s.uid) return txt('err|noperm', 403);
    await env.META.delete(yk);
    return txt('ok');
  }

  // ---------- nhom chat ----------
  if (path.indexOf('/api/grp/') === 0) {
    if (!s) return txt('err|auth', 401);
    if (await isBanned(env, s.uid)) return txt('err|banned', 403);
    var GMAX = 12;
    var gme = await getUser(env, s.uid);
    if (!gme) return txt('err|auth', 401);
    if (path === '/api/grp/new' && req.method === 'POST') {
      if (limited('gn:' + s.uid, 10, 3600000)) return txt('err|rate', 429);
      var gf = form(await req.text());
      var gname = clean(gf.get('name'), 30) || 'Nhóm mới';
      var gm = [s.uid];
      clean(gf.get('m'), 300).split(',').forEach(function (u) { u = u.trim(); if (/^[0-9a-f]{12}$/.test(u) && gm.indexOf(u) < 0 && gm.length < GMAX) gm.push(u); });
      var okm = [];
      for (var gi = 0; gi < gm.length; gi++) { if (gm[gi] === s.uid || await getUser(env, gm[gi])) okm.push(gm[gi]); }
      if (okm.length < 2) return txt('err|members', 400);
      var gid = 'g' + rnd(5), gts = Date.now();
      await env.META.put('grp:' + gid, JSON.stringify({ id: gid, name: gname, owner: s.uid, members: okm, ts: gts }));
      for (var gj = 0; gj < okm.length; gj++) await env.META.put('inb:' + okm[gj] + ':' + gid, '', { metadata: { o: gid, n: gname, a: 0, l: 'Nhóm mới', ts: gts, u: okm[gj] === s.uid ? 0 : 1 } });
      return txt('ok|' + gid);
    }
    var gq = q.get('g') || '';
    if (!/^g[0-9a-f]{10}$/.test(gq)) return txt('err|bad', 400);
    var graw = await env.META.get('grp:' + gq);
    if (!graw) return txt('err|none', 404);
    var grp = JSON.parse(graw);
    if (grp.members.indexOf(s.uid) < 0) return txt('err|noperm', 403);
    if (path === '/api/grp/info') {
      var gr = ['ok|' + grp.name + '|' + grp.owner];
      for (var gk = 0; gk < grp.members.length; gk++) { var mu = await getUser(env, grp.members[gk]); if (mu) gr.push(grp.members[gk] + '|' + clean(mu.name, 24) + '|' + (mu.av ? origin + '/f/av/' + grp.members[gk] + '.png' : '')); }
      return new Response(gr.join('\n'), { headers: { 'Content-Type': 'text/plain; charset=UTF-8', 'Cache-Control': 'no-cache' } });
    }
    if (path === '/api/grp/chat') {
      var gclrRaw = await env.META.get('clr:' + s.uid + ':' + gq); var gclr = gclrRaw ? parseInt(gclrRaw, 10) || 0 : 0;
      var gl = await env.META.list({ prefix: 'gm:' + gq + ':', cursor: q.get('cursor') || undefined, limit: 20 });
      var gv = await Promise.all(gl.keys.map(function (k) { return env.META.get(k.name); }));
      var ghL = await env.META.list({ prefix: 'hid:' + s.uid + ':' + gq + ':', limit: 200 });
      var ghS = {}; ghL.keys.forEach(function (k) { ghS[k.name.split(':')[3]] = 1; });
      var gRows = ['ok|' + (gl.list_complete ? '' : gl.cursor) + '|0'];
      gv.filter(Boolean).map(function (v) { return JSON.parse(v); }).forEach(function (m) {
        if (m.ts <= gclr || ghS[m.id]) return;
        gRows.push([m.f === s.uid ? 'me' : 'them', ml(m.t, 3000), fileUrl(origin, m.a), m.ts, m.id, clean(m.fn, 24)].join('|'));
      });
      var gib = await env.META.getWithMetadata('inb:' + s.uid + ':' + gq);
      if (gib.metadata && gib.metadata.u) { var gim = gib.metadata; gim.u = 0; await env.META.put('inb:' + s.uid + ':' + gq, '', { metadata: gim }); }
      return new Response(gRows.join('\n'), { headers: { 'Content-Type': 'text/plain; charset=UTF-8', 'Cache-Control': 'no-cache' } });
    }
    if (path === '/api/grp/send' && req.method === 'POST') {
      if (limited('gs:' + s.uid, 120, 3600000)) return txt('err|rate', 429);
      var gsf = form(await req.text());
      var gtext = ml(gsf.get('text'), 1500), gatt = clean(gsf.get('att'), 80);
      if (gatt && !/^att\/[A-Za-z0-9]+\.[a-z0-9]+$/.test(gatt)) gatt = '';
      if (!gtext && !gatt) return txt('err|empty', 400);
      var gts2 = Date.now(), gmid = revKey(gts2);
      await env.META.put('gm:' + gq + ':' + gmid, JSON.stringify({ id: gmid, f: s.uid, fn: gme.name, t: gtext, a: gatt, ts: gts2 }));
      var glast = clean(gme.name, 12) + ': ' + (gtext || '[tệp]').replace(/\u0001/g, ' ').slice(0, 50);
      var gbot = '';
      if (/@msvai\b/i.test(gtext) && env.AI) {
        if (limited('ai:' + s.uid, 40, 3600000)) gbot = 'Bạn hỏi nhanh quá, đợi một lát nhé.';
        else {
          var ghl = await env.META.list({ prefix: 'gm:' + gq + ':', limit: 8 });
          var ghv = (await Promise.all(ghl.keys.map(function (k) { return env.META.get(k.name); }))).filter(Boolean).map(function (v) { return JSON.parse(v); }).reverse();
          var gmsgs = [{ role: 'system', content: (await aiSys(env)) + ' Bạn được gọi bằng @MSVAi trong một nhóm chat.' }];
          ghv.forEach(function (m) { if (!m.t) return; gmsgs.push({ role: m.f === BOT ? 'assistant' : 'user', content: (m.f === BOT ? '' : clean(m.fn, 20) + ': ') + unml(m.t).replace(/@msvai/ig, '').trim().slice(0, 1200) }); });
          if (gmsgs[gmsgs.length - 1].role !== 'user') gmsgs.push({ role: 'user', content: 'Xin chào' });
          gbot = await askAI(env, gmsgs.slice(0, 1).concat(gmsgs.slice(-9)), 'auto') || 'MSVAi đang bận, thử lại sau nhé.';
        }
        gbot = ml(gbot, 3000);
        var gbts = Date.now() + 1, gbid = revKey(gbts);
        await env.META.put('gm:' + gq + ':' + gbid, JSON.stringify({ id: gbid, f: BOT, fn: 'MSVAi', t: gbot, a: '', ts: gbts }));
        glast = 'MSVAi: ' + gbot.replace(/\u0001/g, ' ').slice(0, 50); gts2 = gbts;
      }
      for (var gx = 0; gx < grp.members.length; gx++) {
        var gu = grp.members[gx], gold = await env.META.getWithMetadata('inb:' + gu + ':' + gq), gun = gold.metadata && gold.metadata.u ? gold.metadata.u : 0;
        await env.META.put('inb:' + gu + ':' + gq, '', { metadata: { o: gq, n: grp.name, a: 0, l: glast, ts: gts2, u: gu === s.uid ? 0 : Math.min(99, gun + 1) } });
      }
      return txt('ok|' + gmid + '|' + gbot);
    }
    if (path === '/api/grp/delmsg' && req.method === 'POST') {
      var gdid = q.get('id') || '';
      if (!/^[0-9a-z]+$/.test(gdid)) return txt('err|bad', 400);
      if (q.get('mode') === 'me') { await env.META.put('hid:' + s.uid + ':' + gq + ':' + gdid, '1'); return txt('ok'); }
      var gdk = 'gm:' + gq + ':' + gdid, gdr = await env.META.get(gdk);
      if (!gdr) return txt('err|none', 404);
      if (JSON.parse(gdr).f !== s.uid) return txt('err|noperm', 403);
      await env.META.delete(gdk);
      return txt('ok');
    }
    if (path === '/api/grp/clear' && req.method === 'POST') {
      await env.META.put('clr:' + s.uid + ':' + gq, String(Date.now() + 2));
      await env.META.delete('inb:' + s.uid + ':' + gq);
      return txt('ok');
    }
    if (path === '/api/grp/add' && req.method === 'POST') {
      var au = q.get('u') || '';
      if (grp.owner !== s.uid) return txt('err|noperm', 403);
      if (!/^[0-9a-f]{12}$/.test(au) || grp.members.indexOf(au) >= 0) return txt('err|bad', 400);
      if (grp.members.length >= GMAX) return txt('err|full', 400);
      if (!(await getUser(env, au))) return txt('err|none', 404);
      grp.members.push(au); await env.META.put('grp:' + gq, JSON.stringify(grp));
      await env.META.put('inb:' + au + ':' + gq, '', { metadata: { o: gq, n: grp.name, a: 0, l: 'Bạn được thêm vào nhóm', ts: Date.now(), u: 1 } });
      return txt('ok');
    }
    if (path === '/api/grp/leave' && req.method === 'POST') {
      grp.members = grp.members.filter(function (u) { return u !== s.uid; });
      if (grp.members.length === 0) await env.META.delete('grp:' + gq);
      else { if (grp.owner === s.uid) grp.owner = grp.members[0]; await env.META.put('grp:' + gq, JSON.stringify(grp)); }
      await env.META.delete('inb:' + s.uid + ':' + gq);
      return txt('ok');
    }
    return txt('err|bad', 400);
  }

  // ---------- MSVAi ----------
  if (path === '/api/ai' && req.method === 'POST') {
    if (limited('ai:' + ip, 20, 600000) || limited('ai:all', 300, 3600000)) return txt('err|rate', 429);
    var lines2 = (await req.text()).slice(0, 3000).split('\n');
    var msgs2 = [{ role: 'system', content: await aiSys(env) }];
    for (var li = 0; li < lines2.length; li++) {
      var k2 = lines2[li].slice(0, 2), c = lines2[li].slice(2).trim();
      if (!c) continue;
      if (k2 === 'u:') msgs2.push({ role: 'user', content: c });
      else if (k2 === 'a:' && msgs2.length > 1) msgs2.push({ role: 'assistant', content: c });
    }
    if (msgs2.length < 2 || msgs2[msgs2.length - 1].role !== 'user') return txt('err|empty', 400);
    var ans3 = await askAI(env, [msgs2[0]].concat(msgs2.slice(-8)), q.get('m') || 'auto');
    if (!ans3) return txt('err|ai', 502);
    return txt('ok|' + clean(ans3, 3000));
  }

  if (path === '/api/convert') {
    if (!env.CONVERT_URL) return txt('err|noconvert', 503);
    var fmt = q.get('fmt'), cid = q.get('id') || '';
    if (['3gp', 'avi', '3gp-low', '3gp-mid'].indexOf(fmt) < 0 || !/^[A-Za-z0-9]+$/.test(cid)) return txt('err|bad', 400);
    var vraw = await env.META.get('videos:' + cid);
    if (!vraw) return txt('err|none', 404);
    var vm = JSON.parse(vraw);
    var cr = await fetch(env.CONVERT_URL + '/convert?fmt=' + fmt + '&src=' + encodeURIComponent(url.origin + '/f/' + encodeURI(vm.key)), { headers: { 'x-token': env.CONVERT_TOKEN || '' } });
    return new Response(cr.body, { status: cr.status, headers: { 'Content-Type': MIME[fmt.slice(0, 3)] || 'application/octet-stream' } });
  }

  return txt('not found', 404);
}

export default {
  async fetch(req, env) {
    try { return await handle(req, env); } catch (e) { return txt('err|server', 500); }
  }
};
