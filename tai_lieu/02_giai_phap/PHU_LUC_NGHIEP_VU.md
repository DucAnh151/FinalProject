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
| BR-07 | VIP: nạp ≥ 10 tr **hoặc** ≥ 10 vé | `LoyaltyServiceImpl` (`evaluateByTopup`, `evaluateByTrips`), gọi từ `WalletServiceImpl.topup` (khách nạp / admin nạp hộ), `BookingConfirmServiceImpl` (cộng vé), `BookingServiceImpl.complete` (cộng chuyến) | `congthuctinhtoan/03_vip_eligibility.sql` |
| BR-08 | VIP giảm 20 % | `BookingServiceImpl.calcTotal` (`VIP_PRICE_FACTOR` 0.8, HALF_UP) | `congthuctinhtoan/01_fn_gia_ve.sql` |
| BR-09 | Số dư không âm | `WalletServiceImpl.debit` sau `UserRepo.findByIdForUpdate` | — |
| BR-10 | CASH_PENDING chỉ tài xế được phân công xác nhận | `DriverServiceImpl.confirmCash`, `Booking.isCashPending()` | DriverView |
| BR-11 | PIN 6 số, bcrypt | `PaymentServiceImpl.setPin`, `WalletService.verifyPin` (`PIN_PATTERN`) | SettingsView |
| BR-12 | OTP 6 số, 5 phút, lưu `notifications` | `OtpServiceImpl`, `G/common/util/OtpUtil` (SecureRandom, so sánh hằng thời gian) | — |
| BR-13 | ADMIN không đặt vé | `BookingServiceImpl.create` → 403 | `router/routerGuards.js` (`disallowRoles`) |
| BR-14 | Admin chỉ CRUD CUSTOMER/DRIVER | `AdminUserServiceImpl` (kiểm role đích) | `services/app/admin.js` |
| BR-15 | CASH_PENDING hiện booking ID ngay | `PaymentServiceImpl.confirm` (trả `bookingId` cho gateway CASH) | PaymentView |
| BR-16 | Đánh giá khi trip COMPLETED + booking CONFIRMED | `ReviewServiceImpl.create` | MyTicketsView |
| BR-17 | Driver không có PIN | `PaymentServiceImpl.setPin` → 403 với DRIVER | SettingsView ẩn mục PIN cho DRIVER |
| BR-18 | Avatar ở header mọi vai trò | `AuthController` `PUT /api/auth/avatar` | `components/GlobalHeader/UserHeader.vue` |
