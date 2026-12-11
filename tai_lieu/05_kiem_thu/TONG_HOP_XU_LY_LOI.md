# Tổng hợp xử lý lỗi tính năng & nghiệp vụ — PYC-02, PYC-03

> Ngày: 2026-12-11 · Nguồn: audit tĩnh toàn hệ thống (backend + frontend + SQL) sau PYC-01.
> Trạng thái: **đã sửa code, chưa kiểm thử với DB thật** (review tĩnh + compile/build). Kịch bản thử: [KE_HOACH_KIEM_THU.md](KE_HOACH_KIEM_THU.md) §4b (NT-17..26), §4c (NT-27..35).
> Nhật ký lỗi chi tiết: [NHAT_KY_LOI.md](NHAT_KY_LOI.md) L-16..L-29. Yêu cầu gốc: `PYC/pyc_02.md`, `PYC/pyc_03.md`.

Mỗi mục ghi: **Lỗi** (kịch bản gây lỗi) → **Xử lý** → vị trí code chính. Đường dẫn rút gọn: `G/` = `source_code/backend/pamGeneral/src/main/java/vn/pam/`, `FE/` = `source_code/frontend/src/`.

---

## 1. Quyết định nghiệp vụ mới

| Mã | Nội dung | PYC |
|---|---|---|
| D-5 | Cổng thanh toán chỉ nhận `WALLET`, `CASH`, `VNPAY`, `MOMO`, `CARD`. `VNPAY/MOMO/CARD` là **giả lập**, bật/tắt bằng `PAYMENT_SIMULATED_ENABLED` (mặc định `true` cho demo, production `false`). | 02 |
| D-6 | Bỏ `POST /api/payments/recharge`; nạp ví chỉ qua `topup/initiate + confirm` (có OTP). | 02 |
| D-7 | Khách chỉ tự huỷ vé khi chuyến chưa khởi hành và chưa `COMPLETED`/`CANCELLED`; chuyến bị huỷ → khiếu nại (BR-20). | 02 |
| D-8 | Huỷ vé / duyệt hoàn tiền khiếu nại → trừ lại `total_tickets` (không âm); đã VIP thì không hạ hạng. | 02 |
| D-9 | Mỗi khách tối đa **1 đơn tiền mặt chờ thu / chuyến**; đơn chưa thu tự huỷ khi chuyến kết thúc/bị huỷ hoặc quá giờ khởi hành 24 giờ. | 03 |
| D-10 | Đơn online bị huỷ do hết hạn giữ ghế mà có giao dịch cổng ngoài vẫn khiếu nại được loại `PAID_BUT_PENDING`. | 03 |
| D-11 | Tài xế không vào luồng đặt vé trên UI (giống admin). | 03 |
| D-12 | "Vé của tôi" tối đa 100 đơn gần nhất; chuyến tài xế chỉ từ 30 ngày trước. | 03 |
| D-13 | Khởi tạo thanh toán lại → thanh toán `PENDING` cũ của đơn chuyển `FAILED`. | 03 |

---

## 2. Đặt vé & giữ ghế

### 2.1 Khai hành khách gian lận ghế — CRITICAL (L-16)
- **Lỗi:** tạo đơn không lưu ghế; bước khai hành khách chỉ kiểm "ghế đang do user giữ" và chấp nhận ghế trùng. Đơn 1 ghế khai 6 ghế (lấy ghế của đơn khác cùng user) → trả tiền 1 ghế nhận 6 vé; gửi 1000 dòng trùng 1 ghế → 1000 vé, lên VIP ngay; ghế dính 2 đơn → bán trùng.
- **Xử lý:** tạo đơn ghi luôn `booking_seats` (tên/SĐT tạm NULL). Khai hành khách phải **đúng bằng** tập ghế của đơn, không trùng, ≤ 5 (BR-02), cập nhật tại chỗ. Xuất vé đòi đủ tên + SĐT mọi ghế. DB: UNIQUE `booking_seats(booking_id, seat_id)`, UNIQUE `tickets(booking_seat_id)` (DDL 08).
- **Code:** `G/core/app/booking/service/BookingServiceImpl.java` (`create`, `updatePassengers`), `BookingConfirmServiceImpl.java`, `entity/BookingSeat.java`.

### 2.2 Nhả nhầm ghế người khác — HIGH (L-16)
- **Lỗi:** job hết hạn / huỷ đơn đặt ghế về `AVAILABLE` không điều kiện → xoá lock của người vừa giữ ghế đó → 2 người cùng ghế.
- **Xử lý:** chỉ nhả ghế `LOCKED` bởi chính user của đơn (và `locked_until ≤ expires_at` của đơn) hoặc ghế `CONFIRMED` của đơn này.
- **Code:** `G/core/app/booking/service/BookingReleaser.java`, `G/core/app/trip/repo/TripSeatStatusRepo.java` (`releaseLockedOfBooking`, `releaseConfirmedOfBooking`).

### 2.3 Đơn tiền mặt giữ ghế vô thời hạn — HIGH (L-24, D-9)
- **Lỗi:** đơn CASH không có hạn → 1 tài khoản chiếm hết xe; sau chuyến đơn treo mãi.
- **Xử lý:** giới hạn 1 đơn tiền mặt chờ thu / khách / chuyến (409). Tự huỷ + nhả ghế + thông báo khách khi chuyến `COMPLETED`/`CANCELLED` (hook ở tài xế hoàn thành chuyến, admin đổi trạng thái); job `CashPendingCleanerScheduler` 10 phút/lần dọn đơn của chuyến quá giờ khởi hành 24 giờ.
- **Code:** `PaymentServiceImpl.registerCash`, `BookingExpiryServiceImpl`, `DriverServiceImpl.completeTrip`, `AdminTripServiceImpl.update`, `pamApp/.../scheduler/CashPendingCleanerScheduler.java`.

### 2.4 Luồng đặt vé trên giao diện (frontend)
| Lỗi | Xử lý | Code |
|---|---|---|
| Giá hiển thị không giảm VIP 20%, số dư ví bị trừ sai trên màn hình | Trước khi tạo đơn: ước tính có `VIP_PRICE_FACTOR`; sau khi tạo: dùng `totalAmount` backend trả. Sau thanh toán / nạp ví tải lại user (`refreshUser`) | `FE/views/booking/{SeatMapView,BookingView,PaymentView}.vue`, `store/modules/auth.js`, `constants/businessRules.js` |
| "Quay lại" về sơ đồ ghế không chọn lại được ghế mình đang giữ, sinh thêm đơn PENDING | Huỷ đơn PENDING hiện tại để nhả ghế rồi mới về sơ đồ | `BookingView.vue`, `store/modules/booking.js` (`clearBooking`) |
| Interval sơ đồ ghế chạy mãi khi rời trang sớm; poll cả khi tab ẩn | Cờ unmounted; bỏ poll khi `document.hidden` | `SeatMapView.vue` |
| Sơ đồ ghế hiện chuyến cũ khi URL là chuyến khác; lỗi tải hiện "Đang tải…" | So id chuyến với URL, lệch thì tìm lại; hiện lỗi thật | `SeatMapView.vue` |
| 2 tab đặt vé ghi đè đơn của nhau | Đồng bộ store qua sự kiện `storage`; trang hành khách/thanh toán phát hiện đơn đổi → báo và đưa về đúng bước | `store/modules/booking.js`, `main.js`, `BookingView.vue`, `PaymentView.vue` |
| "Thanh toán ngay" từ Vé của tôi không đếm ngược, kẹt khi đơn chưa khai hành khách | Truyền `expiresAt`, đếm ngược + chặn khi hết hạn; chưa khai → sang `/booking` | `views/user/components/TicketDetailModal.vue`, `PaymentView.vue` |
| Trang tìm chuyến hiện kết quả cũ (cả chuyến đã chạy) | Vào lại trang → tìm lại theo form đã lưu | `views/booking/SearchView.vue` |
| Hết phiên (401) vẫn giữ luồng đặt vé dở (tên, SĐT hành khách) | Interceptor xoá `pam_booking` | `utils/http/axios.js` |
| Tài xế vào được các bước đặt vé | Chặn `ADMIN` + `DRIVER` toàn luồng (D-11) | `router/index.js` |

---

## 3. Thanh toán & ví

### 3.1 Cổng thanh toán tự do — CRITICAL (L-17, D-5)
- **Lỗi:** `gateway` nhận chuỗi bất kỳ; khác `WALLET` qua PIN + OTP là `SUCCESS` không trừ tiền → vé miễn phí → huỷ được hoàn 90% vào ví (tạo tiền).
- **Xử lý:** whitelist 5 cổng, sai → 400; 3 cổng giả lập tắt được bằng `PAYMENT_SIMULATED_ENABLED=false`.
- **Code:** `PaymentServiceImpl`, `G/common/constant/AppStatus.java` (`Gateway`), `application.yml`, `.env.example`.

### 3.2 Nạp tiền không OTP — HIGH (L-17, D-6)
- **Lỗi:** `/payments/recharge` nạp không cần OTP, user chưa cài PIN không cần cả PIN → nạp 10 triệu lên VIP.
- **Xử lý:** xoá endpoint + `RechargeSdi`.

### 3.3 Mất tiền khi 2 giao dịch ví đồng thời — HIGH (L-18)
- **Lỗi:** khoá dòng user nhưng Hibernate trả lại instance cũ → cộng/trừ trên số dư cũ.
- **Xử lý:** `requireForUpdate` gọi `entityManager.refresh` sau khi khoá.
- **Code:** `G/core/app/user/service/UserLookup.java`.

### 3.4 OTP dùng 2 lần / vượt giới hạn 5 lần sai — HIGH (L-19)
- **Lỗi:** 2 request song song cùng OTP → cộng tiền 2 lần; đếm sai kiểm-rồi-tăng → đoán được nhiều hơn 5 lần.
- **Xử lý:** `UPDATE ... WHERE used_at IS NULL` phải đúng 1 dòng; trừ lượt thử có điều kiện trước khi so mã (lần nhập đúng cũng tốn 1 lượt).
- **Code:** `OtpServiceImpl`, `OtpCodeRepo` (`markUsedIfUnused`, `incrementAttemptsIfBelow`), `OtpAttemptRecorder`, `AttemptLimiterImpl`.

### 3.5 Thanh toán cho chuyến không còn bán — MEDIUM (L-20)
- **Lỗi:** thanh toán / xác nhận tiền mặt không kiểm trạng thái chuyến → khách bị trừ ví cho chuyến đã huỷ.
- **Xử lý:** thanh toán đòi chuyến `OPEN`/`CLOSED` và chưa khởi hành, ghế còn do chính user giữ, đủ hành khách; tài xế thu tiền mặt khi chuyến chưa `COMPLETED`/`CANCELLED`.
- **Code:** `PaymentServiceImpl.assertPayable`, `DriverServiceImpl.confirmCash`.

### 3.6 Thanh toán PENDING mồ côi — LOW (L-26, D-13)
- **Xử lý:** khởi tạo lại → payment PENDING cũ của đơn chuyển `FAILED`.

---

## 4. Huỷ vé, hoàn tiền, VIP

| Lỗi | Xử lý | Mã |
|---|---|---|
| Huỷ vé sau khi chuyến đã chạy vẫn được hoàn 90%; tài xế "hoàn thành chuyến" trước giờ chạy | Chặn huỷ khi chuyến đã khởi hành / `COMPLETED` / `CANCELLED` (D-7); `completeTrip` đòi đã tới giờ khởi hành | L-20, L-21 |
| Cày VIP: mua 100 vé rồi huỷ hết | Trừ `total_tickets` khi huỷ / hoàn tiền khiếu nại (D-8), `LoyaltyService.removeTickets` | L-21 |
| Hoàn tiền khi huỷ không ghi `refunds`; doanh thu không trừ tiền hoàn | Huỷ vé ghi `refunds` COMPLETED; doanh thu = SUCCESS − refunds (API, báo cáo, view `v_revenue_by_day`) | L-21, L-29 |
| Khiếu nại "đã trả tiền nhưng vé vẫn chờ" không duyệt được với đơn online (job đã huỷ đơn) | Nhận cả đơn huỷ do hết hạn có giao dịch cổng ngoài (D-10); duyệt không nhả ghế lần nữa; backend trả `canComplain` để UI hiện nút | L-25 |

Code chính: `BookingServiceImpl.cancel`, `ComplaintServiceImpl`, `LoyaltyServiceImpl`, `AdminReportServiceImpl`, `PaymentRepoCustomImpl`, `source_code/sql/views/03_v_revenue_by_day.sql`, `FE/views/user/components/TicketDetailModal.vue`.

---

## 5. Admin, tài xế, tài khoản

| Lỗi | Xử lý | Mã |
|---|---|---|
| Admin xoá khách từng khiếu nại → 500 (khoá ngoại) | Dọn `complaints` và `refunds` theo booking trước khi xoá | L-22 |
| Admin sửa chuyến nhận trạng thái bất kỳ, đổi xe/tuyến khi đã có đơn | Whitelist `OPEN/CLOSED/COMPLETED/CANCELLED` (400); đổi xe/tuyến khi đã có đơn → 409 | L-22 |
| Soát vé: 2 lần quét cùng lúc đều thành công; soát được vé chuyến ngày khác | `UPDATE ... WHERE status='ISSUED'`; chỉ chuyến khởi hành trong hôm nay (giờ VN) ± 12 giờ | L-27 |
| Đổi sang DRIVER vẫn giữ PIN (BR-17); rời DRIVER vẫn còn gán chuyến | Sang DRIVER xoá PIN; rời DRIVER bỏ gán khỏi chuyến `OPEN`/`CLOSED` | L-28 |
| Đăng nhập báo "Tài khoản không tồn tại" (lộ tài khoản) | Một thông báo chung cho sai tài khoản / sai mật khẩu, vẫn đếm khoá BR-19 | L-28 |
| Trang admin gửi ~7 request chỉ để lấy 4 số tổng quan | `GET /api/admin/overview`; tab chỉ tải khi mở lần đầu | L-29 |
| Camera soát vé không tắt khi chuyển tab | Prop `active` + watch tắt camera, giữ lịch sử soát | — |
| Danh sách "Vé của tôi" / chuyến tài xế tải toàn bộ lịch sử | Giới hạn 100 đơn / 30 ngày (D-12) | L-26 |

---

## 6. Giao diện khác

- Đặt PIN xong không còn báo "Thanh toán thành công" (`payment.setPinOk`).
- Trang chủ: `Promise.allSettled`, lỗi phần nào fallback phần đó, bỏ số liệu giả; ảnh dưới màn hình đầu `loading="lazy"`.
- Vé của tôi: poll tiền mặt cập nhật âm thầm, dừng khi hết đơn chờ thu; tên hành khách trống hiện "Chưa khai" (cả danh sách hành khách của tài xế).
- i18n: bổ sung `booking.fillAllBtn`, form thêm xe, các thông báo lỗi viết cứng; "90%", "10%", "5 ghế" nội suy từ `REFUND_RATE` / `MAX_SEATS_PER_BOOKING`.

---

## 7. Dữ liệu & SQL

| File | Nội dung | Ghi chú chạy |
|---|---|---|
| `source_code/sql/DDL/08_2026-12-11_pyc02-va-loi.sql` | `booking_seats.passenger_name/phone` cho phép NULL; UNIQUE ghế/vé; 5 index cho job & danh sách; CHECK số dư ≥ 0, tiền ≥ 0, sao 1..5 | Chạy SELECT kiểm (a)–(e) ở đầu file trước. CHECK dùng `DROP CONSTRAINT IF EXISTS` + `ADD CONSTRAINT` (MariaDB không hỗ trợ `ADD CONSTRAINT IF NOT EXISTS ... CHECK`) |
| `source_code/sql/views/03_v_revenue_by_day.sql` | Doanh thu theo ngày trừ refunds | `CREATE OR REPLACE`, chạy lại an toàn |
| `source_code/sql/DML/01_seed_data.sql` | Booking thuộc khách (user 5/6/7), ghế thuộc xe, điểm dừng thuộc tuyến, tiền khớp giá (VIP ×0,8) — L-23 | **TRUNCATE toàn bộ dữ liệu** — chỉ chạy khi muốn dữ liệu mẫu |

---

## 8. Còn tồn tại (để sau)

| Hạng mục | Ghi chú |
|---|---|
| Rate limit theo IP (L-08) | Đã có khoá theo tài khoản, chưa theo IP |
| Kênh gửi OTP thật (L-12) | Production phải `OTP_EXPOSE_IN_RESPONSE=false` → cần SMS/email |
| Cổng ZaloPay sandbox | Thay 3 cổng giả lập |
| Tự hoàn tiền khi nhà xe huỷ chuyến | Hiện khách phải khiếu nại |
| Phân biệt chính xác đơn "huỷ do hết hạn" | Hiện suy ra từ dấu hiệu (huỷ + có giao dịch cổng ngoài chưa thành công); muốn chặt cần cột `cancel_reason` |
| Kiểm chủ sở hữu ảnh upload | Cần bảng theo dõi upload |
| Gom 46 chỗ `locale === 'vi' ? … : …` về locales | i18n |
| Chống chạy trùng job sinh chuyến | Lần chạy sau tự bù |
| Trang thanh toán (vào từ "Thanh toán ngay") không có tên nhà xe | `TripBrief` chưa có trường nhà xe |
| Doanh thu lịch sử trước PYC-02 | Huỷ vé cũ không có bản ghi `refunds` → vẫn cao hơn thực tế |
| Test tự động | Chưa có `src/test` / Vitest |
