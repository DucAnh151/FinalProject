# Giải pháp thiết kế — Tái cấu trúc & chuyển backend sang Spring Boot

| Phiên bản | Ngày | Nội dung |
|---|---|---|
| v1.0 | 2026-12-09 | Theo MO_TA_YEU_CAU_THAY_DOI v1.0 |
| v1.1 | 2026-12-09 | Chuyển CSDL từ PostgreSQL sang MariaDB (QĐ-11) — xem §7 |

## 1. Tổng quan

- Viết lại backend Express thành Spring Boot (Java 21), cấu trúc Maven 2 module `pamGeneral` (nghiệp vụ) + `pamApp` (chạy).
- Giữ nguyên hợp đồng API để frontend chỉ phải **tổ chức lại file**, không đổi logic hiển thị.
- Bổ sung lớp bảo mật mà bản cũ thiếu (JWT, kiểm sở hữu, phân quyền theo role).
- SQL tách theo loại; tài liệu theo bước 00 → 06.

```mermaid
flowchart LR
  subgraph Trước
    A1[frontend/ Vue] --> A2[js/server.js Express] --> A3[(PostgreSQL)]
    A4[index.html, pages/ HTML tĩnh] --> A2
  end
  subgraph Sau
    B1[source_code/frontend Vue] -->|JWT| B2[source_code/backend Spring Boot] --> B3[(MariaDB)]
    B4[source_code/sql DDL/DML/views/công thức] -.user tự chạy.-> B3
  end
```

## 2. Ánh xạ thư mục cũ → mới

| Cũ | Mới | Xử lý |
|---|---|---|
| `js/server.js`, `js/routes/*.js` | `source_code/backend/pamApp/.../web/controller/**` + `pamGeneral/.../core/app/**/service` | Viết lại |
| `js/lib/bookingConfirm.js` | `core/app/booking/service/BookingConfirmService(Impl)` | Viết lại |
| `js/jobs/seatUnlocker.js`, `tripCloser.js` | `pamApp/.../scheduler/SeatUnlockerScheduler`, `TripCloserScheduler` (PYC-01 thêm `TripGeneratorScheduler`) | Viết lại |
| `prisma/schema.prisma` | `core/app/*/entity/*.java` + `source_code/sql/DDL/*.sql` | Chuyển đổi |
| `sql/seed_data_optimized.sql` | `source_code/sql/DML/01_seed_data.sql` (bỏ phần ALTER) | Chuyển |
| `docs/*.md, *.pdf`, `README.pdf` | `tai_lieu/00_dau_vao/` | Chuyển |
| `docs/tasks/_TEMPLATE_system-design.md` | `tai_lieu/04_thiet_ke/tasks/` | Chuyển + cập nhật đường dẫn Java |
| `frontend/src/views/*.vue` | `source_code/frontend/src/views/{home,user,booking,admin,driver}/` | Chuyển |
| `frontend/src/components/*Header/Footer.vue` | `components/GlobalHeader/`, `components/GlobalFooter/` | Chuyển |
| `frontend/src/stores/*Store.js` | `store/modules/{auth,booking,ui}.js` | Chuyển |
| `frontend/src/services/api.js` | `utils/http/axios.js` + `services/app/<domain>.js` + `domains/pam/<domain>/` | Tách |
| `frontend/src/style.css` | `style/global.css` | Chuyển |
| Chuỗi i18n trong `uiStore` | `locales/{vi,en}.js` | Tách |
| `index.html`, `login.html`, `pages/`, `css/`, `js/db.js`, `js/auth.js`, `update-trip.js` | — | Xoá (prototype HTML trước khi có Vue) |
| `assets/` | — | Xoá (trùng `frontend/public/images`) |
| `package.json`, `package-lock.json` gốc | — | Xoá (chỉ phục vụ Express) |
| `frontend/src/views/HomeView.vue`, `components/HelloWorld.vue`, `src/assets/*` | — | Xoá (router không dùng / template Vite) |

## 3. Ánh xạ Express → Spring

| Express | Spring Boot |
|---|---|
| `router.get(...)` trong `js/routes/x.js` | `@GetMapping` trong `XController` |
| Validate thủ công đầu handler | Kiểm trong service, ném `BusinessException.badRequest("...")` |
| `res.status(4xx).json({ error })` | `GlobalExceptionHandler` → `{ "error": "..." }` |
| `prisma.$transaction(async tx => ...)` | `@Transactional` trên service |
| `prisma.x.findMany({ include })` | `XRepo` + `@EntityGraph` / batch fetch |
| `Number(row.id)` (BigInt) | Mapper trả `Long`/`Integer` |
| `new Date(\`${d}T00:00:00+07:00\`)` | `DateUtil.startOfVnDay("YYYY-MM-DD")` (sai định dạng → 400) |
| `setInterval(job, 60000)` | `@Scheduled(fixedDelay = 60_000)` |
| `bcrypt.hash(pw, 10)` | `BCryptPasswordEncoder(10)` (tương thích hash cũ `$2b$`) |
| Không có | `JwtAuthenticationFilter` + `SecurityConfig` + `CurrentUser` |

## 4. Bảo mật bổ sung

1. JWT bắt buộc cho mọi API trừ: `POST /api/auth/login|register|logout|forgot-password|reset-password`, `GET /api/trips/**`, `GET /api/landing/**`, `GET /api/reviews/recent`, `GET /api/policies/**`, `GET /uploads/**`, Swagger. (PYC-01: JWT nằm trong cookie HttpOnly `pam_token`, không còn header Bearer.)
2. Phân quyền theo role tại `SecurityConfig` (bảng đầy đủ: [../04_thiet_ke/TKCT.md §1](../04_thiet_ke/TKCT.md)).
3. Mọi API nhận `userId` (body/query/path) kiểm `userId` == người trong token (`CurrentUser.assertSelf`).
4. Route legacy `POST /query` (chạy SQL thô) **không port**.
5. Lỗi 500 không trả `e.message` cho client.
6. OTP chỉ trả trong response khi `OTP_EXPOSE_IN_RESPONSE=true` (môi trường dev).
7. (PYC-01) Khoá tạm 15 phút sau 5 lần sai mật khẩu/PIN (BR-19); OTP lưu hash ở `otp_codes`, dùng 1 lần, chờ 60 giây (BR-12); đăng xuất/đổi mật khẩu huỷ phiên qua `token_version`; QR vé sinh tại trình duyệt.

## 5. Thay đổi hành vi so với bản Express

Các điểm dưới đây **cố ý** khác bản cũ. Kiểm thử phải theo hành vi mới.

| # | Chỗ | Bản Express | Bản Java | Lý do |
|---|---|---|---|---|
| 1 | Mọi API cần đăng nhập | Không kiểm token | Thiếu/sai token → 401; sai role → 403 | Bảo mật |
| 2 | API nhận `userId` | Tin client | `userId` khác người trong token → 403 | Chống IDOR |
| 3 | Sai PIN / OTP / mật khẩu hiện tại | 401 | 400 | Tránh frontend tự đăng xuất |
| 4 | `POST /api/auth/register` | Luôn lỗi 500 (dùng biến `user` trước khi khai báo) | Hoạt động | Sửa lỗi |
| 5 | `GET /api/trips/search` | Trả chuyến của **2 ngày** (mốc cuối bị cộng thêm 1 ngày) | Đúng 1 ngày theo giờ VN | Sửa lỗi |
| 6 | Mỗi request | Một số route chạy `ALTER TABLE ... IF NOT EXISTS` | Không đụng schema | `ddl-auto: none`, schema ở `sql/DDL` |
| 7 | Tạo booking | Không kiểm ghế thuộc xe của chuyến | Ghế phải thuộc xe của chuyến → 400 | Toàn vẹn dữ liệu |
| 8 | Tạo booking | Không kiểm điểm đón/trả | `pickupStopId`/`dropoffStopId` phải thuộc tuyến của chuyến → 400 | Toàn vẹn. **Lưu ý:** SeatMapView dùng mặc định 1/2 khi tuyến không có điểm dừng → có thể nhận 400 |
| 9 | `PUT /bookings/{id}/passengers` | Không kiểm | Ghế phải đang LOCKED bởi chính người đặt | Chống sửa booking người khác / booking đã hết hạn |
| 10 | Hủy booking | Hủy được cả booking COMPLETED | Không hủy được COMPLETED | Nghiệp vụ |
| 11 | Khách xác nhận hoàn thành chuyến (`POST /bookings/{id}/complete`) | Chỉ tăng số chuyến | Tăng `total_trips` (chỉ để hiển thị); **PYC-01: không còn ảnh hưởng VIP** (BR-07 chỉ xét tổng nạp và số vé CONFIRMED) | Nghiệp vụ |
| 12 | `POST /payments/set-pin` với DRIVER | Cho phép | 403 (BR-17) | BR |
| 13 | Admin sửa/xoá/đổi role tài khoản ADMIN | Cho phép | 403 (BR-14) | BR |
| 14 | Phân công tài xế cho chuyến | Không kiểm role | Người được phân công phải là DRIVER | Toàn vẹn |
| 15 | Tạo/sửa chuyến | Không kiểm | Giờ đến phải sau giờ đi | Toàn vẹn |
| 16 | Manifest / check-in vé | Mọi driver | Chỉ tài xế được phân công chuyến đó (ADMIN vẫn được) | BR-10 mở rộng |
| 17 | OTP trong response | Luôn trả | Theo cấu hình `OTP_EXPOSE_IN_RESPONSE` | Bảo mật |
| 18 | `POST /payments/recharge` | Không xét VIP | Áp quy tắc nạp ≥ 10 triệu → VIP (BR-07) | Nhất quán với nạp ví |
| 19 | Lỗi 500 | Trả `e.message` | `"Lỗi server"`, chi tiết chỉ ở log | Bảo mật |
| 20 | VIP (BR-07, PYC-01) | Nạp ≥ 10 tr hoặc ≥ 10 vé hoặc ≥ 10 chuyến | Nạp ≥ 10 tr **hoặc** ≥ 100 vé CONFIRMED; bỏ điều kiện số chuyến | Chủ dự án chốt D-3 (đóng L-06, CH-05) |
| 21 | OTP (BR-12, PYC-01) | Lưu plaintext trong `notifications.content` | bcrypt-hash ở `otp_codes`, dùng 1 lần, sai 5 lần huỷ mã, chờ 60 giây giữa 2 lần xin | L-09, L-12 |
| 22 | Sai mật khẩu / PIN (BR-19, PYC-01) | Thử không giới hạn | Sai 5 lần → khoá 15 phút, HTTP **429**; admin mở sớm | L-08 |
| 23 | Phiên đăng nhập (PYC-01) | JWT trong body, frontend giữ ở `sessionStorage` | JWT trong cookie HttpOnly `pam_token`; `POST /auth/logout` + đổi mật khẩu huỷ phiên (`token_version`); body không còn `token` | L-10 |
| 24 | Ảnh (PYC-01) | Base64 trong DB | Upload `POST /files/images` → file `/uploads/...`, DB chỉ giữ đường dẫn | Hiệu năng, kích thước DB |
| 25 | Danh sách admin (PYC-01) | Cứng 100/200 dòng | Phân trang `page/size/q/status` → `{ items, total, page, size }` | Xem được toàn bộ dữ liệu |
| 26 | Điểm nhà xe (PYC-01) | `operators.rating` nhập tay, seed 4.8 | Tự tính từ `reviews`; chưa có → NULL ("Chưa có đánh giá") | Số liệu thật |
| 27 | Hoàn tiền (BR-20, PYC-01) | Chỉ khách tự hủy (BR-04) | Giữ nguyên + khiếu nại 3 trường hợp, admin duyệt và quyết định số tiền | PYC mục 4 |

## 6. Rủi ro

| Rủi ro | Mức | Giảm thiểu |
|---|---|---|
| Chưa chạy với DB thật — có thể lệch kiểu cột / tên cột | Cao | Entity đối chiếu từ `schema.prisma` (đã `db pull` từ DB thật); kiểm thử thủ công toàn bộ theo `05_kiem_thu` |
| Hành vi mới (§5) làm vỡ luồng UI chưa xử lý mã lỗi mới | Trung bình | Kịch bản kiểm thử có mục riêng cho từng thay đổi |
| `JAVA_HOME` máy dev là JDK 17 | Thấp | Hướng dẫn đặt `JAVA_HOME` JDK 21 trong `06_ban_giao` |
| Không có test tự động | Trung bình | Đề xuất thêm JUnit cho công thức BR (giá VIP, hoàn tiền, VIP) — xem `03_ke_hoach` |

## 7. Chuyển CSDL PostgreSQL → MariaDB (v1.1, QĐ-11)

Sau khi port sang Spring Boot, CSDL được chuyển từ PostgreSQL sang **MariaDB ≥ 10.6** (InnoDB, `utf8mb4_unicode_ci`, cổng 3306)
theo yêu cầu của chủ dự án. Hợp đồng API và nghiệp vụ không đổi.

| Hạng mục | PostgreSQL (cũ) | MariaDB (mới) |
|---|---|---|
| Driver / JDBC | `postgresql`, `jdbc:postgresql://` | `org.mariadb.jdbc:mariadb-java-client`, `jdbc:mariadb://` |
| Khoá chính | `SERIAL` / `BIGSERIAL` | `INT` / `BIGINT AUTO_INCREMENT` |
| Thời gian | `TIMESTAMPTZ` | `DATETIME(6)` luôn lưu UTC (`hibernate.jdbc.time_zone: UTC`, entity `Instant`) |
| JSON | `JSONB` | `JSON` |
| Ngày theo giờ VN trong SQL | `AT TIME ZONE 'Asia/Ho_Chi_Minh'` | `CONVERT_TZ(col, '+00:00', '+07:00')`; so với hiện tại dùng `UTC_TIMESTAMP(6)` |
| Giữ ghế (BR-03) | `INSERT … ON CONFLICT … DO UPDATE … WHERE` | `tryLockSeat` 2 bước: `INSERT IGNORE` rồi `UPDATE … WHERE status='AVAILABLE' OR hết hạn`; 0 dòng → 409 |
| Từ khoá | — | Cột `seats.row_number` bọc backtick (`` @Column(name = "`row_number`") ``) |
| DDL idempotent | `DO $$ … pg_constraint $$` | `CREATE [UNIQUE] INDEX IF NOT EXISTS`, `ADD CONSTRAINT … FOREIGN KEY IF NOT EXISTS` |
| Seed | `TRUNCATE … RESTART IDENTITY CASCADE` | `SET FOREIGN_KEY_CHECKS=0; TRUNCATE …` |

Dữ liệu cũ: script `source_code/sql/DML/02_chuyen_du_lieu_tu_postgres.ps1` đọc DB PostgreSQL cũ bằng `pg_dump` (chỉ đọc) và sinh
`DML/pam_travel_du_lieu_cu.mariadb.sql` (giờ UTC, TRUNCATE + INSERT, không commit vào git) để nạp vào MariaDB thay cho seed.
Rủi ro: chưa chạy đầy đủ trên MariaDB thật → kiểm thử thủ công lại các luồng đặt vé, thanh toán, báo cáo doanh thu theo ngày.
