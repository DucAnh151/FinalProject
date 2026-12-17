# Memory — Pam Travel

Nhật ký công việc đã làm, append-only. Format và quy tắc: xem mục "Memory" trong [.claude/CLAUDE.md](../CLAUDE.md).

Entry mới thêm vào **cuối file**. Không ghi đè entry cũ.

---

## 2026-11-09 — Khởi tạo bộ cấu hình `.claude/` cho Pam Travel

- **Phạm vi**: `.claude/` (toàn bộ), `docs/tasks/_TEMPLATE_system-design.md`.
- **Thay đổi chính**:
  - Thay bộ `.claude/` của dự án khác (CRM PAKD — Java 8/Spring Boot + Vue TS) bằng bộ viết riêng cho Pam Travel: `CLAUDE.md`, 12 rules, 6 agents, 10 skills, `settings.local.json`.
  - Bỏ toàn bộ phần Java/Maven/Spring/Solr/Handsontable/Ant Design, phần VPN, Figma, Excel tracker, và thư mục `__MACOSX` (môi trường là Windows).
  - Thêm nội dung đặc thù dự án: bảng BR-01→BR-18, nợ kỹ thuật (backend chưa verify token, BigInt, timezone +07:00, PrismaClient mỗi route, chưa có test/lint), convention response `{ error }` / `{ success: true }`, ranh giới code legacy.
  - Agent: `java-senior-dev` → `node-senior-dev`; `api-route-keeper` chuyển từ gác `defineRouting.ts` sang soát endpoint backend ↔ lời gọi frontend. Skill: `springboot-patterns` → `express-prisma-patterns`, thêm `db-change`.
  - Đảo quy tắc comment: dự án cũ cấm comment, Pam Travel giữ comment tiếng Việt + tham chiếu mã BR theo style codebase hiện có.
  - Bỏ yêu cầu coverage 80% / TDD bắt buộc vì dự án chưa có test runner; thay bằng quy trình verify tĩnh (`node --check`, `npm run build`, đối sánh BR) và yêu cầu không được tuyên bố "đã test" khi chưa chạy gì.
- **Lý do**: folder `.claude` trong repo đang là bản giải nén của dự án khác, mọi hướng dẫn đều sai stack.
- **Ghi chú**:
  - Bản gốc nằm ở `Claude/.claude` (git-tracked, commit `b45374a`) — đã xoá khỏi working tree, phục hồi được bằng `git checkout -- Claude`.
  - Nợ kỹ thuật được ghi lại trong `CLAUDE.md` và `rules/common/security.md` là **mô tả hiện trạng**, chưa fix gì. Cần quyết định của user trước khi thêm middleware auth / rate limiting / dọn `POST /query`.

## 2026-12-09 — Tái cấu trúc theo mẫu PBH, chuyển backend sang Spring Boot

- **Phạm vi**: toàn repo — `source_code/{backend,frontend,sql}`, `tai_lieu/`, `README.md`, `.gitignore`, `.claude/`.
- **Thay đổi chính**:
  - Backend viết lại bằng Java 21 + Spring Boot 3.4 (Maven `pamGeneral` + `pamApp`), 60 endpoint + 2 scheduler, giữ nguyên hợp đồng JSON; thêm JWT thật + kiểm sở hữu `userId`. Xoá `js/`, `package.json` gốc, `prisma/`.
  - Frontend chuyển sang `source_code/frontend`, tổ chức kiểu `tpbh_web` (`views/<khu-vuc>`, `services/app`, `domains/pam`, `store/modules`, `utils/http`, `locales`, `constants`, alias `@`). Xoá prototype HTML (`index.html`, `login.html`, `pages/`, `css/`, `update-trip.js`), `assets/` trùng, file template Vite.
  - SQL tách `DDL` (sinh offline từ schema cũ, idempotent) / `DML` (seed) / `views` / `congthuctinhtoan` (BR-04, BR-07, BR-08). Tài liệu `docs/` → `tai_lieu/00_dau_vao`, viết mới `tai_lieu/00…06`.
- **Lý do**: yêu cầu user — thống nhất cấu trúc với dự án PBH, BE dùng Java.
- **Ghi chú**:
  - Đã verify: `mvn package` (JDK 21), khởi động với DB giả, `npm run build`. **Chưa** chạy backend với DB thật, **chưa** chạy file SQL nào.
  - Thay đổi hành vi so với Express: `tai_lieu/02_giai_phap/GIAI_PHAP_THIET_KE.md` §5. Lỗi/tồn đọng: `tai_lieu/05_kiem_thu/NHAT_KY_LOI.md`.
  - User cần: tạo `.env` cho backend/frontend; cập nhật `.claude/settings.local.json` (đường dẫn `.env` mới, bỏ quyền prisma, thêm `mvn`); quyết định thư mục `PBH/` (đang `.gitignore`).
  - Viết hướng dẫn setup từng bước (Windows) trong `source_code/sql/README.md`, `source_code/backend/README.md`, `source_code/frontend/README.md`.

## 2026-12-09 — Chuyển CSDL từ PostgreSQL sang MariaDB

- **Phạm vi**: `source_code/sql/**` (DDL, DML, views, congthuctinhtoan, README, mới `DML/02_chuyen_du_lieu_tu_postgres.ps1`), `source_code/backend/{pamApp/pom.xml, application.yml, .env.example}`, `TripSeatStatusRepo`, `PaymentRepoCustomImpl`, `Seat`, `.gitignore`, tài liệu `tai_lieu/` + `.claude/` + README.
- **Thay đổi chính**:
  - SQL viết lại theo MariaDB ≥ 10.6: `AUTO_INCREMENT`, `JSON`, `DATETIME(6)` lưu **UTC**, FK `FOREIGN KEY IF NOT EXISTS`, hàm 1 câu `RETURN`, view bỏ `FILTER`/`::`; seed đổi mốc giờ +07 → UTC.
  - Backend: driver `mariadb-java-client`, JDBC `jdbc:mariadb://…:3306`; `tryLockSeat` (BR-03) = `INSERT IGNORE` + `UPDATE` có điều kiện (default method); doanh thu theo ngày dùng `CONVERT_TZ(...,'+07:00')`; `seats.row_number` quote backtick.
  - Script PowerShell chỉ-đọc PostgreSQL (pg_dump) → sinh `DML/pam_travel_du_lieu_cu.mariadb.sql` để giữ dữ liệu cũ (gitignore `*.mariadb.sql`).
- **Lý do**: yêu cầu user — dùng MariaDB, setup DB lại từ đầu, giữ dữ liệu cũ (QĐ-11).
- **Ghi chú**: Đã verify `mvn -DskipTests package` (JDK 21) + parse script PS + test regex đổi giờ. **Chưa** chạy SQL nào trên MariaDB, chưa chạy backend với MariaDB thật. User tự chạy theo `source_code/sql/README.md`.

## 2026-12-09 — Backend đọc được .env khi chạy từ IntelliJ

- **Phạm vi**: `source_code/backend/pamApp/src/main/resources/application.yml`.
- **Thay đổi chính**: `spring.config.import` đọc thêm `../.env` (working dir = `pamApp`, mặc định của IntelliJ) ngoài `.env` ở thư mục hiện tại.
- **Lý do**: user chạy từ IntelliJ bị `JWT_SECRET chưa cấu hình` vì không tìm thấy `source_code/backend/.env`.

## 2026-12-09 — Cột ảnh MEDIUMTEXT (hồi quy do chuyển MariaDB)

- **Phạm vi**: `source_code/sql/DDL/01_create_tables.sql`, mới `DDL/04_2026-12-09_cot-anh-mediumtext.sql`, `source_code/sql/README.md`.
- **Thay đổi chính**: `users.avatar_url`, `operators.logo_url/banner_url`, `banners.image_url`, `popular_routes.image_url` TEXT → MEDIUMTEXT.
- **Lý do**: ảnh lưu dạng data URL base64; TEXT MariaDB tối đa 64 KB → upload ảnh lỗi "Data too long".
- **Ghi chú**: user cần chạy `DDL/04` nếu đã tạo bảng trước đó.

## 2026-12-10 — PYC-01 GĐ1: bảo mật + VIP

- **Phạm vi**: DDL mới `source_code/sql/DDL/05_2026-12-10_pyc01-bao-mat.sql`; backend `User`, `AttemptLimiter(Impl)`, `OtpCode`/`OtpCodeRepo`/`OtpAttemptRecorder`/`OtpServiceImpl`, `JwtTokenProvider`, `AuthCookie`, `JwtAuthenticationFilter`, `SecurityConfig`, `AuthService(Impl)`/`AuthController`, `WalletServiceImpl`, `AdminUser*`, `LoyaltyService(Impl)`, `BookingServiceImpl`, `BusinessRule`, `AppStatus`, `BusinessException`, `application.yml`, `.env.example`; frontend `utils/http/axios.js`, `store/modules/auth.js`, `main.js`, `services/app/{auth,admin}.js`, `components/TicketQr/TicketQr.vue`, `PaymentView`, `MyTicketsView`, `AdminView`, `DriverView`, `LoginView`, `UserHeader`, `constants/businessRules.js`; tài liệu `BRD` (BR-07/12/19), `TKCT`, `NHAT_KY_LOI`, system-design PYC-01 §9.
- **Thay đổi chính**: BR-19 khoá 15 phút khi sai mật khẩu/PIN 5 lần (429, admin `POST /api/admin/users/{id}/unlock`); OTP bcrypt trong `otp_codes` (1 lần, sai 5 lần huỷ, chờ 60 s); JWT trong cookie HttpOnly `pam_token` + `token_version` (logout/đổi mật khẩu huỷ phiên); QR sinh bằng `qrcode`; VIP = nạp ≥ 10 tr hoặc ≥ 100 vé.
- **Lý do**: PYC/pyc_01.md mục 7 + 9 (L-05, L-06, L-08 một phần, L-09, L-10).
- **Ghi chú**: user phải chạy DDL 05 trước khi chạy backend mới. Dev qua http → `.env` đặt `COOKIE_SECURE=false`. `OTP_EXPOSE_IN_RESPONSE` vẫn true (kênh gửi OTP để sau). Đã compile BE + build FE, chưa thử với DB thật.

## 2026-12-10 — PYC-01 GĐ2: lịch chạy, thông báo, quên mật khẩu, rating, phân trang admin

- **Phạm vi**: DDL mới `source_code/sql/DDL/06_2026-12-10_pyc01-gd2.sql` (+ `sql/README.md`, comment `views/04_v_operator_rating.sql`); backend `trip` (`TripSchedule`, `TripScheduleRepo`, `TripScheduleService/Impl`, `TripScheduleGenerator(Impl)`, mapper, Sdi/Sdo, `Trip.scheduleId`, `TripRepo`), `notification` (`Notification`, `NotificationRepo/Service/Impl/Mapper`, Sdo), `AuthService(Impl)`/`AuthController` (forgot/reset), `SecurityConfig`, `ReviewServiceImpl`/`ReviewRepo`, `Operator`/`OperatorRepo`, `Landing*`, `AdminTrip/Report/User` service+controller+repo (phân trang), `BookingConfirmServiceImpl` + `BookingServiceImpl.cancel` (gửi thông báo), `PageSdo`, `PageUtil`, `BusinessRule`, `AppStatus`, `AdminNotificationController`, `AdminTripScheduleController`, `NotificationController`, `TripGeneratorScheduler`; frontend `Pager`, `NotificationBell`, `views/admin/tabs/{ScheduleTab,NotificationTab}.vue`, `AdminView`, `LoginView`, `UserHeader`, `DriverView`, `LandingView`, `services/app/{notification,admin,auth}.js`, `domains/pam/notification`, locales; tài liệu `TKCT`, `TKCSDL`, system-design §9.
- **Thay đổi chính**: BR-21 lịch chạy sinh chuyến 60 ngày (khởi động + 00:05 VN); hộp thư thông báo + chuông; quên mật khẩu 2 bước bằng OTP `RESET_PASSWORD`; `operators.rating/review_count` tính từ reviews, bỏ số giả 4.8; list admin phân trang `page` từ 1 → `{items,total,page,size}`.
- **Lý do**: PYC/pyc_01.md mục 1, 2, 3; system-design §3.3–§3.7.
- **Ghi chú**: user phải chạy DDL 06 trước khi chạy backend mới (entity `Trip` có cột `schedule_id`). Seed `DML/01_seed_data.sql` vẫn chèn rating giả cho operators. Đã compile BE + build FE, chưa thử với DB thật.

## 2026-12-10 — PYC-01 GĐ3: khiếu nại hoàn tiền (BR-20) + trang Quy định

- **Phạm vi**: DDL mới `source_code/sql/DDL/07_2026-12-10_pyc01-gd3.sql` (+ `sql/README.md`); backend `booking` (`Complaint`, `ComplaintRepo`, `ComplaintService/Impl`, `ComplaintMapper`, `Complaint*Sdi/Sdo`), `landing` (`Policy`, `PolicyRepo`, `PolicyService/Impl`, Sdo/Sdi), `common/util/ImageDataUrlUtil`, `AppStatus` (Trip.CANCELLED, Complaint, ComplaintType, RefundStatus, NotificationType.COMPLAINT), `BusinessRule`, `SecurityConfig` (GET `/api/policies/**` công khai), controller `ComplaintController`, `PolicyController`, `admin/AdminComplaintController`, `admin/AdminPolicyController`; frontend `components/ComplaintForm`, `views/home/PolicyView`, `views/user/{MyComplaintsView,MyTicketsView}`, `views/admin/tabs/{ComplaintTab,PolicyTab}`, `AdminView`, `router`, `PublicHeader/PublicFooter/UserHeader`, `services/app/{complaint,policy}.js`, `domains/pam/{complaint,policy}`, `constants/businessRules.js`, locales vi/en; tài liệu `BRD` (BR-20), `TKCT` (83 endpoint), `TKCSDL`, system-design §9.
- **Thay đổi chính**: khách khiếu nại 3 loại D-4 (ảnh bắt buộc với PAID_BUT_PENDING); admin duyệt (khoá complaint → khoá booking → `WalletService.credit` REFUND → ghi `refunds` COMPLETED → `BookingReleaser.release`) hoặc từ chối, đều gửi thông báo; trang `/quy-dinh` công khai + admin sửa 3 mục (văn bản thuần, `white-space: pre-line`).
- **Lý do**: PYC/pyc_01.md mục 4; system-design §3.8, quyết định D-4.
- **Ghi chú**: user phải chạy DDL 07 trước khi chạy backend mới. Ảnh khiếu nại tạm là data URL base64 trong `complaints.image_url` (validate gom ở `ImageDataUrlUtil`, GĐ4 đổi sang file). `refunds.payment_id` nay cho NULL. Trip `CANCELLED` do admin đặt tay ở tab Chuyến xe (chưa có luồng tự huỷ đơn khi huỷ chuyến). Đã compile BE + build FE, chưa thử với DB thật.

## 2026-12-10 — PYC-01 GĐ4a: ảnh lưu thành file + store đặt vé (L-13)

- **Phạm vi**: backend `core/app/file/{model,service}` (`FileStorageService/Impl`, `ImageMigrationService`, `ImageMigrator`, `ImageUploadSdo`), `common/util/ImageFileUtil` (thay `ImageDataUrlUtil`, đã xoá), `BusinessRule.IMAGE_UPLOAD_MAX_BYTES`, `AuthServiceImpl` (avatar), `ComplaintServiceImpl`, `SecurityConfig` (GET `/uploads/**`), `FileController`, `config/UploadResourceConfig`, `GlobalExceptionHandler`, `application.yml` (`pam.upload.dir`, multipart 2MB), `.env.example`, `.gitignore`; frontend `utils/imageUrl.js`, `services/app/file.js`, `domains/pam/file`, `store/modules/booking.js`, `views/booking/*`, `LandingView`, `MyTicketsView`, `SettingsView`, `ComplaintForm`, `ComplaintTab`, `UserHeader`, `AdminView`, `DriverView`; tài liệu `TKCT` (84 endpoint), `NHAT_KY_LOI` (L-13), `HUONG_DAN_CAI_DAT` (`UPLOAD_DIR`), system-design §9.
- **Thay đổi chính**: `POST /api/files/images` lưu `UPLOAD_DIR/yyyy/MM/uuid.ext` (magic bytes, ≤ 2MB), `/uploads/**` phục vụ tĩnh; cột ảnh chỉ nhận `/uploads/...` hoặc `/images/...`; `ImageMigrator` (khi khởi động) chuyển data URL cũ thành file; frontend ghép origin backend bằng helper `resolveImageUrl` (bỏ `/api` khỏi `VITE_API_BASE_URL`); booking store là nguồn duy nhất của luồng đặt vé, bỏ `sessionStorage` (chỉ còn `pam_login_notice` — thông báo tạm ở login).
- **Lý do**: PYC mục 8, 9; system-design §3.9, §3.10; L-13.
- **Ghi chú**: không có DDL. `UPLOAD_DIR` mặc định `./uploads` (tương đối thư mục chạy `java -jar`) — cần sao lưu cùng DB. AdminView hiện không có UI sửa logo/banner nhà xe, banners/popular routes không sửa được qua API → chưa có chỗ upload cho chúng (chỉ migrate dữ liệu cũ + hiển thị qua helper). Đã compile BE + build FE, chưa thử với DB thật.

## 2026-12-10 — PYC-01 GĐ4b: tách component frontend

- **Phạm vi**: `source_code/frontend/src` — `views/admin/{AdminView.vue,tabs/*,components/*}`, `views/driver/{DriverView.vue,components/*}`, `views/home/{LandingView.vue,components/*}`, `views/user/{MyTicketsView.vue,components/*}`, `components/BaseModal`, `utils/format.js`, `composables/useFormat.js`, `store/modules/auth.js`; `tai_lieu/.../system-design.md` §9.
- **Thay đổi chính**: AdminView → 6 tab mới (Operators/Trips/Bookings/Users/Payments/Stats) + TripFormModal/VehicleFormModal; Driver → DriverTripList/TicketScanner/ManifestModal; Landing → HeroSearch/ShowcaseSections/ReviewsSection; MyTickets → TicketDetailModal/TicketStatusBadge; `logout()` gọi `useBookingStore().clear()`.
- **Lý do**: refactor thuần, mỗi file < 800 dòng; component dùng chung (BaseModal, format).
- **Ghi chú**: CSS dùng chung chuyển sang file không-scoped có prefix (`adminTab.css` `.adm-tab`, `driverShared.css` `.driver-page`, `landing.css` `.landing`). Chưa test tay — chỉ build + review tĩnh.

## 2026-12-10 — PYC-01 hoàn tất code (tổng kết + dọn cuối)

- **Phạm vi**: `source_code/sql/congthuctinhtoan/03_vip_eligibility.sql`, `source_code/sql/README.md`, `source_code/sql/DML/01_seed_data.sql` (header), `tai_lieu/05_kiem_thu/NHAT_KY_LOI.md` (L-15), `.claude/CLAUDE.md`, `.claude/rules/vue-style.md`.
- **Thay đổi chính**: view VIP theo BR-07 mới (nạp ≥ 10tr hoặc ≥ 100 vé, bỏ total_trips) — L-15 đã sửa; README ghi seed dời theo ngày chạy; seed yêu cầu DDL 01→07; CLAUDE.md/vue-style cập nhật sau khi tách view (GĐ4b).
- **Lý do**: đóng PYC-01 (GĐ1→GĐ5 xong code + tài liệu). `npm run build` và `mvn -B -q compile` sạch sau GĐ4b.
- **Ghi chú**: chưa chạy với DB thật. User chạy DDL 04 (nếu cột ảnh còn `text`) → 05 → 06 → 07, đặt `COOKIE_SECURE=false` khi dev, backup DB + thư mục `UPLOAD_DIR` trước khi chạy bản mới (ImageMigrator). Còn mở: L-08 (giới hạn theo IP), L-12 (OTP chưa có kênh gửi, D-1). `PYC/` chưa có pyc_02.

## 2026-12-11 — PYC-02 mục 4: vá frontend

- **Phạm vi**: `source_code/frontend/src/{constants/businessRules.js, store/modules/booking.js, utils/http/axios.js, views/booking/{SeatMapView,BookingView,PaymentView}.vue, views/user/SettingsView.vue, views/driver/{DriverView.vue,components/TicketScanner.vue}, locales/{vi,en}.js}`.
- **Thay đổi chính**: giá ước tính VIP (`VIP_PRICE_FACTOR`) + lưu `totalAmount` từ backend vào store; sau thanh toán/nạp ví gọi `auth.restore()` thay vì tự trừ số dư; "Quay lại" ở BookingView huỷ đơn PENDING (`bookStore.clearBooking()`), 401 xoá `pam_booking`; TicketScanner prop `active` tắt camera khi rời tab; key `payment.setPinOk`; SeatMapView không rò interval + bỏ poll khi tab ẩn.
- **Lý do**: PYC-02 mục 4 (BR-08, BR-01, BR-03). `npm run build` sạch; chưa bấm thử UI. Service FE không có hàm `/payments/recharge`.

## 2026-12-11 — PYC-02: vá backend + SQL (mục 1, 2, 3, 5)

- **Phạm vi**: `pamGeneral` (booking/payment/admin/driver/notification/user/wallet service + repo), `pamApp/.../PaymentController`, `application.yml`, `.env.example`, `sql/DDL/08_2026-12-11_pyc02-va-loi.sql`, `sql/DML/01_seed_data.sql`, `sql/README.md`, `tai_lieu/{04_thiet_ke/TKCT,TKCSDL, 05_kiem_thu/NHAT_KY_LOI,KE_HOACH_KIEM_THU, 06_ban_giao/HUONG_DAN_CAI_DAT}.md`.
- **Thay đổi chính**: tạo đơn lưu ghế vào `booking_seats`, khai hành khách đúng tập ghế, nhả ghế chỉ ghế của đơn; whitelist gateway + cờ `PAYMENT_SIMULATED_ENABLED`, bỏ `/payments/recharge`; `UserLookup.requireForUpdate` refresh; OTP dùng 1 lần + đếm lượt nguyên tử; huỷ vé theo D-7, ghi `refunds`, trừ `total_tickets` (D-8, `LoyaltyService.removeTickets`); doanh thu trừ refunds; admin xoá user dọn complaints/refunds, sửa chuyến whitelist status + cấm đổi xe/tuyến khi đã có đơn; `CreateBookingSdo.totalAmount`. Seed viết lại (thêm khach2, khach3 VIP).
- **Lý do**: PYC-02 (L-16..L-23). `mvn -B -q compile` sạch; chưa chạy với DB thật.
- **Ghi chú**: user chạy SELECT kiểm ở đầu DDL 08 rồi chạy DDL 08 TRƯỚC khi khởi động backend mới; production đặt `PAYMENT_SIMULATED_ENABLED=false`. View `sql/views/v_revenue_by_day` chưa trừ refunds.

## 2026-12-11 — Sửa DDL 08: CHECK constraint lỗi 1064 trên MariaDB

- **Phạm vi**: `source_code/sql/DDL/08_2026-12-11_pyc02-va-loi.sql` (mục 4).
- **Thay đổi chính**: bỏ `ADD CONSTRAINT IF NOT EXISTS ... CHECK` (MariaDB không hỗ trợ IF NOT EXISTS cho CHECK) → `DROP CONSTRAINT IF EXISTS` rồi `ADD CONSTRAINT ... CHECK`, mỗi câu 1 dòng.
- **Lý do**: user chạy trên DataGrip báo `[42000][1064]` tại câu CHECK đầu tiên.
- **Ghi chú**: phần 1–3 của DDL 08 đã chạy xong; chỉ cần chạy lại mục 4 (hoặc cả file — idempotent).

## 2026-12-11 — PYC-03 frontend (D-9..D-13)

- **Phạm vi**: `source_code/frontend/src` — store/booking.js, main.js, router/index.js, views/booking/{Booking,Payment,SeatMap,Search}View, views/home/{LandingView,components/HeroSearch,ShowcaseSections}, views/admin/{AdminView,tabs/*,components/VehicleFormModal}, views/user/{MyTicketsView,SettingsView,components/TicketDetailModal}, views/driver/components/{ManifestModal,TicketScanner}, services/app/admin.js, locales/{vi,en}.js.
- **Thay đổi chính**: đồng bộ store 2 tab (`storage` + `remoteTick`); "Thanh toán ngay" truyền `expiresAt` + đếm ngược ở PaymentView, đơn chưa khai hành khách → `/booking`; D-11 chặn ADMIN+DRIVER cả luồng đặt vé; admin overview + tab lazy-mount; MyTickets poll im lặng + `canComplain`; Landing `allSettled`, bỏ số liệu giả; i18n (90%/5 ghế nội suy từ hằng số, VehicleFormModal, lỗi cứng).
- **Lý do**: PYC-03 mục Frontend 1–9.
- **Ghi chú**: không có API chi tiết 1 chuyến → SeatMapView lấy từ searchResults/tìm lại theo searchForm. `MyBookingSdo.TripBrief` không có tên nhà xe → bỏ dòng nhà xe khi thanh toán lại từ Vé của tôi. `npm run build` sạch; chưa test tay.

## 2026-12-11 — PYC-03 backend + SQL (D-9, D-10, D-12, D-13 + mục 5–9)

- **Phạm vi**: `pamGeneral` (`BusinessRule`, `AppStatus.NotificationType`, `DateUtil.startOfVnToday`, `BookingRepo/TripRepo/ComplaintRepo/TicketRepo`, `BookingExpiryService(Impl)`, `ComplaintService(Impl)`, `BookingServiceImpl/BookingMapper/MyBookingSdo`, `PaymentServiceImpl`, `DriverServiceImpl`, `AdminTripServiceImpl`, `AdminUserServiceImpl`, `AdminReportService(Impl)`, `AdminOverviewSdo`, `TicketServiceImpl`, `AuthServiceImpl`), `pamApp` (`AdminReportController`, mới `scheduler/CashPendingCleanerScheduler`), `sql/views/03_v_revenue_by_day.sql`, `TKCT`, `NHAT_KY_LOI` (L-24..L-29), `KE_HOACH_KIEM_THU` (§4c), `PHU_LUC_NGHIEP_VU`.
- **Thay đổi chính**: 1 đơn tiền mặt chờ thu/khách/chuyến + tự huỷ khi chuyến COMPLETED/CANCELLED + job dọn 24h; khiếu nại PAID_BUT_PENDING cho đơn CANCELLED hết hạn có giao dịch cổng ngoài + `MyBookingSdo.canComplain`; payment PENDING cũ → FAILED; myBookings top 100, chuyến tài xế 30 ngày; soát vé nguyên tử + cửa sổ hôm nay ±12h; đổi role xoá PIN/bỏ gán chuyến; login thông báo chung; `GET /api/admin/overview`; view doanh thu trừ refunds.
- **Lý do**: PYC/pyc_03.md (D-9..D-13). `mvn -B -q compile` sạch; chưa thử với DB thật.
- **Ghi chú**: không có DDL mới. User chạy lại `sql/views/03_v_revenue_by_day.sql`.

## 2026-12-11 — Tài liệu tổng hợp xử lý lỗi PYC-02/03

- **Phạm vi**: `tai_lieu/05_kiem_thu/TONG_HOP_XU_LY_LOI.md` (mới).
- **Thay đổi chính**: gom quyết định D-5..D-13, từng lỗi tính năng/nghiệp vụ (kịch bản → cách xử lý → vị trí code → mã L-16..L-29), SQL cần chạy, mục còn tồn tại.
- **Lý do**: user yêu cầu ghi lại phần xử lý lỗi vào 1 file .md.

## 2026-12-17 — Sửa lỗi upload ảnh (415 Content-Type application/json)

- **Phạm vi**: `source_code/frontend/src/services/app/file.js`.
- **Thay đổi chính**: `uploadImage` gửi kèm header `Content-Type: multipart/form-data`.
- **Lý do**: axios instance đặt mặc định `application/json` → axios 1.x tự chuyển FormData thành JSON, backend `POST /api/files/images` (consumes multipart) báo `HttpMediaTypeNotSupportedException`. Ảnh avatar/logo/khiếu nại đều đi qua hàm này.

## 2026-12-17 — Sửa lỗi ảnh đại diện bị mất sau khi đăng xuất (L-31)

- **Phạm vi**: `pamGeneral/.../user/service/AuthServiceImpl.java` (updateProfile), `frontend/src/views/user/SettingsView.vue`.
- **Thay đổi chính**: `updateProfile` chỉ ghi `avatar_url` khi client gửi `avatarUrl`; SettingsView gọi `auth.updateProfile` (store setUser từ response) thay vì gọi thẳng `authApi` rồi ghép object tay; bỏ import `authApi` thừa.
- **Lý do**: form hồ sơ không gửi `avatarUrl` → `validatePathOrNull(null)` = null → ghi đè NULL vào DB; UI vẫn hiện ảnh vì ghép tay nên lỗi chỉ lộ khi đăng nhập lại.
- **Ghi chú**: NHAT_KY_LOI thêm L-30 (upload multipart) và L-31. User phải tải lại ảnh 1 lần vì avatar_url cũ đã bị xoá.

## 2026-12-17 — Thay ảnh đại diện thì xoá file ảnh cũ

- **Phạm vi**: `common/util/ImageFileUtil.java`, `core/app/file/service/FileStorageService(.Impl).java`, `core/app/user/service/AuthServiceImpl.java`, `frontend/src/views/user/SettingsView.vue`.
- **Thay đổi chính**: thêm `FileStorageService.deleteImage(path)` (chỉ xoá `/uploads/yyyy/MM/uuid.ext`, chặn ra ngoài UPLOAD_DIR, lỗi chỉ log warn); `AuthServiceImpl.replaceAvatar` xoá file ảnh cũ sau khi transaction commit (`TransactionSynchronization.afterCommit`); SettingsView chỉ upload khi bấm "Lưu ảnh" (trước đó xem trước bằng `URL.createObjectURL`, revoke khi đổi/rời trang).
- **Lý do**: mỗi lần đổi ảnh lại thêm 1 file vào `source_code/backend/uploads`, không bao giờ xoá.
- **Ghi chú**: ảnh tĩnh `/images/...` (seed) không bị xoá. File rác cũ trong uploads phải dọn tay. Ảnh khiếu nại (`ComplaintForm`) vẫn upload ngay khi chọn — chưa đổi.

## 2026-12-17 — Dọn file ảnh rác: khiếu nại + xoá tài khoản

- **Phạm vi**: `file/service/FileStorageService(.Impl).java`, `user/service/AuthServiceImpl.java`, `booking/repo/ComplaintRepo.java`, `admin/service/AdminUserServiceImpl.java`, `frontend/src/components/ComplaintForm/ComplaintForm.vue`.
- **Thay đổi chính**: thêm `deleteImageAfterCommit` vào `FileStorageService` (gom logic `TransactionSynchronization`, `replaceAvatar` dùng lại); admin xoá user thì xoá avatar + ảnh các khiếu nại của user (`ComplaintRepo.findImageUrlsByBookingIdIn` lấy đường dẫn trước khi xoá dòng); `ComplaintForm` chỉ upload ảnh khi bấm gửi, xem trước bằng blob URL, nút "bỏ ảnh" reset luôn input file.
- **Lý do**: bỏ form khiếu nại giữa chừng hoặc xoá tài khoản vẫn để lại file trong UPLOAD_DIR.
- **Ghi chú**: file rác tạo trước thay đổi này vẫn phải dọn tay (dùng câu SELECT UNION các cột ảnh `LIKE '/uploads/%'` để biết file nào còn dùng).
