# Kế hoạch & trạng thái công việc

Trạng thái: ✅ xong · 🟡 xong một phần / chờ xác minh · ⬜ chưa làm

## 1. Đợt tái cấu trúc (2026-12-09)

| Task | Hạng mục | Loại | Trạng thái | Ghi chú |
|---|---|---|---|---|
| T-01 | Dựng Maven multi-module `pamGeneral` + `pamApp`, cấu hình, security JWT | BE | ✅ | `mvn package` sạch trên JDK 21 |
| T-02 | Entity + repo cho 21 bảng | BE | ✅ | Đối chiếu `schema.prisma` |
| T-03 | Port domain auth, trip, booking, payment, ticket, wallet, review, landing, driver, admin (60 endpoint) | BE | ✅ | Swagger liệt kê đủ |
| T-04 | Scheduler nhả ghế (60 s) + đóng chuyến (5 phút) | BE | ✅ | |
| T-05 | Smoke test khởi động (không DB): context, 401 JSON, CORS, Swagger | BE | ✅ | DB giả cổng 1 — chưa chạy với DB thật |
| T-06 | Tổ chức lại `src/` frontend, tách `services/app`, `domains/pam`, `locales`, `constants`, alias `@` | FE | ✅ | `npm run build` thành công |
| T-07 | Tách SQL `DDL/DML/views/congthuctinhtoan` | SQL | ✅ | Chưa chạy thử trên DB |
| T-08 | Xoá Express, prototype HTML, asset trùng | Dọn dẹp | ✅ | Còn trong git history |
| T-09 | Tài liệu `tai_lieu/00…06` | Tài liệu | ✅ | |
| T-10 | Cập nhật `.claude/` (CLAUDE.md, rules, agents, skills) cho stack Java | Cấu hình | ✅ | |
| T-11 | **Kiểm thử thủ công với DB thật** theo `05_kiem_thu` | Test | ⬜ | Chủ dự án thực hiện — cần `.env` thật |

## 2. Việc đề xuất tiếp theo

| Ưu tiên | Việc | Lý do |
|---|---|---|
| 1 | Thực hiện T-11, ghi lỗi vào `05_kiem_thu/NHAT_KY_LOI.md` | Backend mới chưa chạy với dữ liệu thật |
| 2 | Chốt CH-05 (điều kiện VIP theo số chuyến) | Lệch BRD |
| 3 | Sinh QR tại trình duyệt bằng `qrcode` thay `api.qrserver.com` (CH-06) | Lộ mã vé ra bên thứ ba |
| 4 | JUnit cho công thức thuần: `calcTotal` (BR-08), tiền hoàn (BR-04), điều kiện VIP (BR-07) | Logic tiền dễ sai nhất, chưa có test |
| 5 | Rate limit đăng nhập / OTP / xác nhận thanh toán | Chống dò mật khẩu, PIN, OTP |
| 6 | SeatMapView: không gửi điểm dừng mặc định 1/2 khi tuyến không có điểm dừng | Backend mới trả 400 (thay đổi hành vi #8) |
