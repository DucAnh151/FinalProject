# PYC-02 — Vá lỗi tồn tại sau PYC-01 (nhóm "làm ngay")

Nguồn: audit tĩnh ngày 2026-12-11 (backend + frontend + SQL). Chỉ gồm các mục làm được ngay, không đổi kiến trúc.
Để sau (không thuộc PYC này): kênh gửi OTP thật (L-12), rate limit theo IP (L-08), cổng ZaloPay sandbox, tự hoàn tiền khi nhà xe huỷ chuyến, giới hạn/tự huỷ đơn tiền mặt quá hạn, test tự động, upload logo/banner, realtime thông báo, gom i18n.

## Quyết định đã chốt

- **D-5 Cổng thanh toán:** chỉ nhận `WALLET`, `CASH`, `VNPAY`, `MOMO`, `CARD`. Ba cổng `VNPAY/MOMO/CARD` là **giả lập** (không thu tiền thật) — bật/tắt bằng biến `PAYMENT_SIMULATED_ENABLED` (mặc định `true` cho demo; production phải `false` cho tới khi có ZaloPay).
- **D-6 `/api/payments/recharge`:** bỏ endpoint (frontend không dùng; nạp ví chỉ qua `topup/initiate + confirm` có OTP).
- **D-7 Huỷ vé:** khách chỉ tự huỷ khi chuyến chưa khởi hành và chuyến chưa COMPLETED/CANCELLED. Chuyến bị huỷ → đi luồng khiếu nại (BR-20).
- **D-8 Số vé VIP (BR-07):** huỷ vé / duyệt hoàn tiền khiếu nại → trừ lại `total_tickets` (không âm). Đã lên VIP thì không hạ hạng.

## Hạng mục

### 1. Ghế & đơn (CRITICAL)
- Tạo đơn lưu luôn danh sách ghế vào `booking_seats` (tên/SĐT hành khách tạm NULL).
- Khai hành khách: tập ghế gửi lên phải **đúng bằng** tập ghế của đơn, không trùng, tối đa 5 (BR-02).
- Thanh toán / xác nhận tiền mặt: đòi đủ tên + SĐT cho mọi ghế; ghế vẫn đang LOCKED bởi chính user (online).
- `BookingReleaser`: chỉ nhả ghế còn thuộc đơn này (`LOCKED` bởi user của đơn, hoặc `CONFIRMED` của đơn này) — không nhả ghế người khác vừa giữ.
- DB: UNIQUE `booking_seats(booking_id, seat_id)`, UNIQUE `tickets(booking_seat_id)`.

### 2. Thanh toán & ví
- Whitelist gateway (D-5); gateway lạ → 400.
- Bỏ `/recharge` (D-6).
- Cộng/trừ ví: khoá dòng user và đọc lại số dư mới nhất (không dùng instance cũ trong persistence context).
- OTP dùng 1 lần nguyên tử (`UPDATE ... WHERE used_at IS NULL`, phải đúng 1 dòng); đếm sai OTP/PIN tăng có điều kiện, không vượt được bằng request song song.
- Thanh toán / xác nhận tiền mặt chỉ khi chuyến còn `OPEN`/`CLOSED` và chưa khởi hành.

### 3. Nghiệp vụ
- Huỷ vé theo D-7; `completeTrip` của tài xế chỉ khi đã tới giờ khởi hành.
- D-8: trừ `total_tickets` khi huỷ / hoàn tiền khiếu nại.
- Hoàn tiền khi huỷ vé ghi thêm bản ghi `refunds` (COMPLETED); doanh thu báo cáo = thanh toán SUCCESS − refunds COMPLETED.
- Admin xoá user: dọn `complaints`, `refunds` theo booking → không còn 500.
- Admin sửa chuyến: trạng thái chỉ nhận giá trị hợp lệ; cấm đổi xe/tuyến khi chuyến đã có đơn.

### 4. Frontend
- Tổng tiền hiển thị lấy từ backend (`CreateBookingSdo.totalAmount`); trước khi tạo đơn hiển thị ước tính có giảm VIP 20% (BR-08).
- Sau thanh toán / nạp ví: tải lại user (`/auth/me`) để số dư, hạng VIP đúng.
- "Quay lại" từ trang hành khách về sơ đồ ghế: huỷ đơn PENDING hiện tại để nhả ghế rồi mới chọn lại.
- 401 → xoá luồng đặt vé dở (`pam_booking`).
- Camera soát vé tắt khi rời tab Soát vé.
- Đặt PIN thành công không hiện "Thanh toán thành công".
- Interval sơ đồ ghế không rò khi rời trang sớm.

### 5. SQL
- DDL 08: UNIQUE (mục 1), `booking_seats.passenger_name/phone` cho phép NULL, index cho job (`bookings(status, expires_at)`, `trip_seat_status(status, locked_until)`, `trips(status, departure_time)`, `notifications(user_id, created_at)`, `bookings(user_id, created_at)`), CHECK cơ bản (số dư ≥ 0, tiền ≥ 0, sao 1..5) — kèm câu SELECT kiểm dữ liệu vi phạm trước khi chạy.
- Seed: booking thuộc khách hàng (không phải ADMIN/DRIVER — BR-13), ghế thuộc xe của chuyến, điểm đón/trả thuộc tuyến, tiền khớp giá. Review không phù hợp giữ nguyên (theo yêu cầu trước).

## Nghiệm thu
- Backend `mvn -B -q compile` sạch, frontend `npm run build` sạch.
- User chạy DDL 08 rồi thử theo `tai_lieu/05_kiem_thu/KE_HOACH_KIEM_THU.md` mục PYC-02.
