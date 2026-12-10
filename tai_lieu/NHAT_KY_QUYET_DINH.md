# Nhật ký quyết định

Thêm quyết định mới ở **cuối bảng**, không sửa dòng cũ (nếu đổi ý → thêm dòng mới ghi “thay thế QĐ-xx”).

| Mã | Ngày | Quyết định | Lý do / phương án khác đã cân nhắc | Người chốt |
|---|---|---|---|---|
| QĐ-01 | 2026-12-09 | Tổ chức lại repo theo mẫu PBH: `source_code/{backend,frontend,sql}` + `tai_lieu/00…06` | Tách rõ FE/BE/SQL/tài liệu, thống nhất với cách làm dự án công ty | Chủ dự án |
| QĐ-02 | 2026-12-09 | Backend chuyển từ Node.js/Express + Prisma sang **Java 21 + Spring Boot 3.x** | Đồng bộ stack với PBH (`tpbh_service`). Cân nhắc Java 17 — chọn 21 (LTS mới, record/pattern matching) | Chủ dự án |
| QĐ-03 | 2026-12-09 | Port **toàn bộ 10 domain** (auth, trips, bookings, payments, tickets, admin, driver, wallet, landing, reviews) | Không chạy song song hai backend | Chủ dự án |
| QĐ-04 | 2026-12-09 | **Xoá hẳn** backend Express (`js/`, `package.json` gốc, `prisma/`) và prototype HTML tĩnh (`index.html`, `login.html`, `pages/`, `css/`, `update-trip.js`, `assets/`) | Đã có bản thay thế; git history vẫn giữ để tra cứu | Chủ dự án |
| QĐ-05 | 2026-12-09 | **Giữ nguyên hợp đồng API** (path, field camelCase, `{error}`) của bản Express | Frontend không phải viết lại logic; chỉ đổi cách tổ chức file | Dev |
| QĐ-06 | 2026-12-09 | Thêm **xác thực JWT thật** + kiểm quyền sở hữu (`assertSelf`) dù API vẫn nhận `userId` | Bản Express không verify token → ai cũng gọi được API của người khác (IDOR) | Dev |
| QĐ-07 | 2026-12-09 | Sai PIN / OTP / mật khẩu hiện tại trả **400** thay vì 401 | Frontend coi 401 = hết phiên → tự đăng xuất người dùng đang nhập sai PIN | Dev |
| QĐ-08 | 2026-12-09 | Mapper viết tay (`@Component`), không dùng MapStruct | Cần kiểm soát ép kiểu tiền/BigInt và các field tính toán; số lượng DTO nhỏ | Dev |
| QĐ-09 | 2026-12-09 | Backend `ddl-auto: none`; schema là các file SQL trong `source_code/sql/DDL` do người dùng tự chạy | DB chứa dữ liệu thật, không để ORM tự sửa | Dev |
| QĐ-10 | 2026-12-09 | Thư mục `PBH/` (bản sao dự án khác) giữ nguyên, thêm vào `.gitignore` | Không thuộc dự án này; chờ chủ dự án quyết định xoá hay chuyển đi | Dev (tạm) |
| QĐ-11 | 2026-12-09 | **Chuyển CSDL từ PostgreSQL sang MariaDB** (≥ 10.6, InnoDB, utf8mb4); `DATETIME(6)` lưu UTC ↔ `Instant`; dữ liệu cũ chuyển bằng `sql/DML/02_chuyen_du_lieu_tu_postgres.ps1` | Theo yêu cầu của chủ dự án. Chi tiết ánh xạ kiểu / cú pháp: `02_giai_phap/GIAI_PHAP_THIET_KE.md` §7 | Chủ dự án |
| QĐ-12 | 2026-12-10 | PYC-01 D-1: kênh gửi OTP thật (SMS/email/Zalo) **để sau**; giữ cờ `OTP_EXPOSE_IN_RESPONSE` cho dev | Chưa có nhà cung cấp; `false` ở production = chưa dùng được OTP | Chủ dự án |
| QĐ-13 | 2026-12-10 | PYC-01 D-2: sai mật khẩu/PIN 5 lần → **khoá 15 phút**, tự mở, admin mở sớm; bộ đếm lưu DB (BR-19) | Không khoá vĩnh viễn để tránh bị lợi dụng; lưu DB để áp dụng cả khi gọi API trực tiếp | Chủ dự án |
| QĐ-14 | 2026-12-10 | PYC-01 D-3: VIP = nạp ≥ 10 triệu **hoặc ≥ 100 vé CONFIRMED**, bỏ điều kiện số chuyến (BR-07; đóng CH-05, L-06) | Theo PYC mục 9 | Chủ dự án |
| QĐ-15 | 2026-12-10 | PYC-01 D-4: khiếu nại hoàn tiền cho 3 trường hợp (đã trả tiền vé vẫn PENDING · chuyến bị nhà xe hủy · hủy vé CONFIRMED vì bất khả kháng); admin duyệt và quyết định số tiền; khách tự hủy vẫn theo BR-04 (BR-20) | Theo PYC mục 4 | Chủ dự án |
| QĐ-16 | 2026-12-10 | Phiên đăng nhập chuyển sang **cookie HttpOnly** `pam_token` + `token_version`, bỏ `sessionStorage`/header Bearer; OTP bcrypt-hash ở bảng `otp_codes`; QR vé sinh bằng `qrcode` tại trình duyệt; ảnh lưu file ở `UPLOAD_DIR` | Đóng L-05, L-09, L-10 | Chủ dự án (PYC-01) |
