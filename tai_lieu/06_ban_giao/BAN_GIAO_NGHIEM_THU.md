# Biên bản bàn giao — Tái cấu trúc & Spring Boot (2026-12-09)

## 1. Hạng mục bàn giao

| # | Hạng mục | Vị trí | Trạng thái |
|---|---|---|---|
| 1 | Backend Spring Boot (60 endpoint, 2 job) | `source_code/backend` | Biên dịch + khởi động OK; **chưa chạy với DB thật** |
| 2 | Frontend tổ chức lại | `source_code/frontend` | `npm run build` OK |
| 3 | SQL: DDL / DML / views / công thức | `source_code/sql` | Đã sinh; **chưa chạy thử** (người dùng tự chạy) |
| 4 | Tài liệu 00 → 06 | `tai_lieu/` | Hoàn thành |
| 5 | Cấu hình Claude Code cho stack mới | `.claude/` | Hoàn thành |

## 2. Đã xác minh / chưa xác minh

| Nội dung | Cách xác minh | Kết quả |
|---|---|---|
| Biên dịch backend | `mvn package` JDK 21 | ✅ |
| Wiring Spring, filter JWT, 401/403 JSON, CORS preflight, Swagger | Chạy jar với DB không kết nối được | ✅ |
| Truy vấn JPA khớp schema thật | Cần DB thật | ⬜ |
| Luồng nghiệp vụ AC-01 … AC-20 | Kiểm thử thủ công | ⬜ |
| Build frontend | `npm run build` | ✅ |
| Cú pháp SQL | Cần chạy trên MariaDB ≥ 10.6 (đã chuyển từ PostgreSQL — QĐ-11) | ⬜ |

## 3. Việc người nhận cần làm

1. Tạo `source_code/backend/.env`, `source_code/frontend/.env` theo `.env.example`.
2. Chạy `sql/views/*` và `sql/congthuctinhtoan/*` trên DB (hoặc DDL + DML nếu DB mới).
3. Chạy backend + frontend, thực hiện [../05_kiem_thu/KE_HOACH_KIEM_THU.md](../05_kiem_thu/KE_HOACH_KIEM_THU.md), ghi lỗi vào `NHAT_KY_LOI.md`.
4. Trả lời các câu hỏi còn mở trong [../01_phan_tich/CAU_HOI_LAM_RO.md](../01_phan_tich/CAU_HOI_LAM_RO.md) (CH-04 … CH-07).

## 4. Những gì đã xoá khỏi repo (còn trong git history)

`js/` (Express), `package.json` + `package-lock.json` gốc, `prisma/`, `sql/seed_data_optimized.sql`, `.env.example` gốc,
`index.html`, `login.html`, `pages/`, `css/`, `update-trip.js`, `assets/`, `frontend/src/{views/HomeView.vue, components/HelloWorld.vue, assets/*}`.
`.idea/` được bỏ theo dõi git (file trên máy giữ nguyên).
