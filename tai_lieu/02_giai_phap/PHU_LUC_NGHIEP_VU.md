# Phụ lục nghiệp vụ — Business Rule → vị trí trong code

Đường dẫn backend rút gọn: `G/` = `source_code/backend/pamGeneral/src/main/java/vn/pam/`,
`A/` = `source_code/backend/pamApp/src/main/java/vn/pam/`, `F/` = `source_code/frontend/src/`.
Hằng số BE: `G/common/constant/BusinessRule.java` · FE: `F/constants/businessRules.js` · SQL: `source_code/sql/congthuctinhtoan/`.

| BR | Nội dung (BRD §5) | Backend | Frontend / SQL |
|---|---|---|---|
| BR-01 | Giữ ghế 5 phút, hết hạn tự nhả | `BookingServiceImpl` (đặt `locked_until`, `expires_at`), `TripSeatStatusRepo.tryLockSeat`, `A/scheduler/SeatUnlockerScheduler` + `BookingExpiryService` | `SEAT_LOCK_SECONDS` — đếm ngược ở `views/booking/BookingView.vue` |
| BR-02 | Tối đa 5 ghế / lần | `BookingServiceImpl` (`MAX_SEATS_PER_BOOKING`) | `views/booking/SeatMapView.vue` chặn chọn ghế thứ 6 |
| BR-03 | Chống double booking | Upsert có điều kiện `TripSeatStatusRepo.tryLockSeat` + unique `(trip_id, seat_id)` → 409 | `sql/DDL/02_create_indexes.sql` |
| BR-04 | Hủy: phí 10 %, hoàn 90 % vào ví | `BookingServiceImpl.cancel` (`REFUND_RATE`, làm tròn xuống) → `WalletService.credit(REFUND)` | `REFUND_RATE` ở `views/user/MyTicketsView.vue`; `congthuctinhtoan/02_fn_hoan_tien.sql` |
| BR-05 | Cảnh báo mất 10 % trước thanh toán | — | `locales/vi.js` → `payment.cancelWarning`, hiển thị ở PaymentView |
| BR-06 | Đóng bán trước 60 phút | `TripRepo` + `TripServiceImpl.search` (lọc chuyến), `BookingServiceImpl` (chặn đặt), `A/scheduler/TripCloserScheduler` | — |
| BR-07 | VIP: nạp ≥ 10 tr **hoặc** ≥ 100 vé CONFIRMED (PYC-01, D-3) | `LoyaltyServiceImpl` (`evaluateByTopup`, `evaluateByTickets`; hằng `VIP_TOPUP_THRESHOLD`, `VIP_TICKET_THRESHOLD`), gọi từ `WalletServiceImpl.topup` (khách nạp / admin nạp hộ) và `BookingConfirmServiceImpl` (cộng vé). `total_trips` không còn ảnh hưởng VIP | `congthuctinhtoan/03_vip_eligibility.sql` — **chưa cập nhật** theo PYC-01 (view còn ngưỡng 10 vé / 10 chuyến), cần sửa thành `total_tickets >= 100`, bỏ `total_trips` |
| BR-08 | VIP giảm 20 % | `BookingServiceImpl.calcTotal` (`VIP_PRICE_FACTOR` 0.8, HALF_UP) | `congthuctinhtoan/01_fn_gia_ve.sql` |
| BR-09 | Số dư không âm | `WalletServiceImpl.debit` sau `UserRepo.findByIdForUpdate` | — |
| BR-10 | CASH_PENDING chỉ tài xế được phân công xác nhận | `DriverServiceImpl.confirmCash`, `Booking.isCashPending()`; PYC-03 D-9: giới hạn 1 đơn tiền mặt/chuyến ở `PaymentServiceImpl.registerCash`, tự huỷ ở `BookingExpiryServiceImpl.cancelUncollectedCash*` + `CashPendingCleanerScheduler` | DriverView |
| BR-11 | PIN 6 số, bcrypt | `PaymentServiceImpl.setPin`, `WalletService.verifyPin` (`PIN_PATTERN`) | SettingsView |
| BR-12 | OTP 6 số, 5 phút, **hash** ở `otp_codes`, dùng 1 lần, sai 5 lần huỷ mã, chờ 60 giây | `G/core/app/notification/service/OtpServiceImpl` + `OtpAttemptRecorder` (transaction riêng), `OtpCode`/`OtpCodeRepo`, `G/common/util/OtpUtil` (SecureRandom); hằng `OTP_TTL_MINUTES`, `OTP_RESEND_SECONDS`, `OTP_MAX_ATTEMPTS`; `application.yml` `pam.otp.expose-in-response` | `sql/DDL/05_*` |
| BR-13 | ADMIN không đặt vé | `BookingServiceImpl.create` → 403 | `router/routerGuards.js` (`disallowRoles`) |
| BR-14 | Admin chỉ CRUD CUSTOMER/DRIVER | `AdminUserServiceImpl` (kiểm role đích) | `services/app/admin.js` |
| BR-15 | CASH_PENDING hiện booking ID ngay | `PaymentServiceImpl.confirm` (trả `bookingId` cho gateway CASH) | PaymentView |
| BR-16 | Đánh giá khi trip COMPLETED + booking CONFIRMED | `ReviewServiceImpl.create` | MyTicketsView |
| BR-17 | Driver không có PIN | `PaymentServiceImpl.setPin` → 403 với DRIVER | SettingsView ẩn mục PIN cho DRIVER |
| BR-18 | Avatar ở header mọi vai trò | `AuthController` `PUT /api/auth/avatar` | `components/GlobalHeader/UserHeader.vue` |
| BR-19 | Sai mật khẩu / PIN 5 lần → khoá 15 phút, admin mở sớm | `G/core/app/user/service/AttemptLimiterImpl` (`REQUIRES_NEW`; hằng `MAX_FAILED_ATTEMPTS`, `LOCK_MINUTES`), gọi từ `AuthServiceImpl.login` và `WalletServiceImpl.verifyPin`; `AdminUserServiceImpl` + `AdminUserController` `POST /api/admin/users/{id}/unlock`; `BusinessException` 429 | Thông báo khoá hiện ở form login / PIN; nút mở khoá ở `views/admin/AdminView.vue` (tab Người dùng); `sql/DDL/05_*` |
| BR-20 | Khiếu nại hoàn tiền 3 trường hợp, admin duyệt | `G/core/app/booking/service/ComplaintServiceImpl` (gửi, duyệt: khoá complaint → booking → `WalletService.credit(REFUND)` → `refunds` → `BookingReleaser.release`; từ chối), `ComplaintController`, `AdminComplaintController`; thông báo qua `NotificationService`; `AppStatus.Complaint/ComplaintType` | `components/ComplaintForm`, `views/user/MyComplaintsView.vue`, `views/admin/tabs/ComplaintTab.vue`, trang Quy định `views/home/PolicyView.vue` + `PolicyTab.vue` (`PolicyService`); `sql/DDL/07_*` |
| BR-21 | Lịch chạy cố định sinh chuyến trước 60 ngày | `G/core/app/trip/service/TripScheduleServiceImpl` (CRUD), `TripScheduleGeneratorImpl` (sinh, `SCHEDULE_HORIZON_DAYS`), `A/scheduler/TripGeneratorScheduler` (khởi động + 00:05 VN), `AdminTripScheduleController` | `views/admin/tabs/ScheduleTab.vue`; unique `uq_trips_schedule_departure`, `sql/DDL/06_*` |
