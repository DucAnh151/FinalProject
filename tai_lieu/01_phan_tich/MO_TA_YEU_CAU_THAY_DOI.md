# Mô tả yêu cầu thay đổi — Tái cấu trúc dự án & chuyển backend sang Java

| Phiên bản | Ngày | Nội dung |
|---|---|---|
| v1.0 | 2026-12-09 | Bản đầu — sau khi hoàn thành port |

## 1. Mục tiêu & phạm vi

**Mục tiêu:** đưa dự án về cấu trúc thống nhất với dự án PBH của công ty — tách rõ FE / BE / SQL / tài liệu,
backend dùng Java như `tpbh_service`, frontend tổ chức như `tpbh_web`, tài liệu theo các bước 00 → 06.

| Trong phạm vi | Ngoài phạm vi |
|---|---|
| Viết lại toàn bộ backend (10 domain, 60 endpoint, 2 job nền) bằng Spring Boot | Thêm chức năng nghiệp vụ mới |
| Tổ chức lại thư mục frontend, tách lớp gọi API theo domain | Đổi giao diện / trải nghiệm người dùng |
| Tách SQL thành DDL / DML / views / công thức | Migrate dữ liệu thật (schema giữ nguyên) |
| Bổ sung xác thực JWT thật (sửa lỗ hổng IDOR) | Rate limiting, SMS OTP thật |
| Viết tài liệu kiến trúc, giải pháp, kiểm thử, bàn giao | Viết test tự động |
| Xoá code Express + prototype HTML cũ | |

## 2. Hiện trạng trước khi thay đổi

| Hạng mục | Hiện trạng | Vấn đề |
|---|---|---|
| Backend | Node.js + Express 4, Prisma 5.22; mỗi file route tự `new PrismaClient()`; còn route legacy dùng `pg` (`/login`, `/register`, `/query`) | Không thống nhất stack với công ty; `POST /query` nhận SQL thô từ client |
| Xác thực | Có `JWT_SECRET` nhưng **không có middleware verify**; API tin `userId` client gửi | Ai cũng đọc/ghi được dữ liệu, ví của người khác (IDOR) |
| Frontend | `frontend/` phẳng: mọi view trong một thư mục, gọi `api.get(...)` rải rác trong view | Khó tìm, khó tái sử dụng lời gọi API |
| SQL | Một file `seed_data_optimized.sql` vừa ALTER vừa TRUNCATE vừa INSERT | Không có DDL đầy đủ để dựng DB mới |
| Tài liệu | `docs/` + README | Chưa có kiến trúc, kế hoạch kiểm thử, hướng dẫn bàn giao |
| Code chết | Prototype HTML (`index.html`, `pages/`, `css/`, `js/db.js`, `js/auth.js`), `assets/` trùng `frontend/public/images` | Gây nhầm lẫn khi đọc repo |

## 3. Yêu cầu thay đổi

| Mã | Yêu cầu | Loại |
|---|---|---|
| YC-01 | Cấu trúc `source_code/backend` theo `tpbh_service`: Maven multi-module, package `core/app/<domain>/{entity,repo,model,mapper,service}`, controller ở module ứng dụng | Xây mới |
| YC-02 | Port đầy đủ 60 endpoint + 2 job nền, **giữ nguyên hợp đồng JSON** | Xây mới |
| YC-03 | Cấu trúc `source_code/frontend` theo `tpbh_web`: `views/<khu-vuc>`, `services/app`, `domains/pam`, `store/modules`, `utils/http`, `locales`, `constants`, alias `@` | Nâng cấp |
| YC-04 | `source_code/sql/{DDL,DML,views,congthuctinhtoan}` | Xây mới |
| YC-05 | `tai_lieu/00_dau_vao (+kien_truc) … 06_ban_giao` với file .md phân tích | Xây mới |
| YC-06 | Xoá phần không còn dùng; phần còn dùng chuyển vào cấu trúc mới | Dọn dẹp |

## 4. Chức năng hiện có bị ảnh hưởng

Toàn bộ chức năng (vì backend viết lại). Hành vi được giữ nguyên trừ các điểm cố ý thay đổi để vá lỗi/bảo mật —
liệt kê đầy đủ ở [../02_giai_phap/GIAI_PHAP_THIET_KE.md §5](../02_giai_phap/GIAI_PHAP_THIET_KE.md#5-thay-đổi-hành-vi-so-với-bản-express).

## 5. Tiêu chí chấp nhận

- Backend `mvn package` thành công trên JDK 21; khởi động được, Swagger liệt kê đủ endpoint.
- Frontend `npm run build` thành công; không còn import tới đường dẫn cũ.
- Các AC-01 … AC-20 của BRD đạt khi kiểm thử thủ công với DB thật ([../05_kiem_thu/KE_HOACH_KIEM_THU.md](../05_kiem_thu/KE_HOACH_KIEM_THU.md)).
- Repo gốc chỉ còn `source_code/`, `tai_lieu/`, `.claude/`, `README.md`, `.gitignore`.
