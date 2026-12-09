# Kế hoạch kiểm thử

Dự án **chưa có test tự động**. Kiểm thử thủ công trên DB dev (đã chạy `sql/DDL` + `sql/DML`), backend + frontend chạy local
(xem [../06_ban_giao/HUONG_DAN_CAI_DAT.md](../06_ban_giao/HUONG_DAN_CAI_DAT.md)). Kết quả ghi cột “KQ” (✅/❌), lỗi ghi vào
[NHAT_KY_LOI.md](NHAT_KY_LOI.md).

Tài khoản cần chuẩn bị: 1 ADMIN, 1 DRIVER (được phân công ít nhất 1 chuyến), 2 CUSTOMER (A, B — dùng 2 trình duyệt / 1 cửa sổ ẩn danh).

## 1. Kiểm tra kỹ thuật (đã thực hiện khi bàn giao)

| # | Kiểm tra | Cách làm | KQ |
|---|---|---|---|
| K-01 | Backend biên dịch | `mvn -B -DskipTests package` (JDK 21) | ✅ |
| K-02 | Backend khởi động, nạp đủ bean | Chạy jar với DB giả → log `Started PamApplication` | ✅ |
| K-03 | API bảo vệ trả 401 JSON | `GET /api/bookings/my` không token → `{ "error": ... }` 401 | ✅ |
| K-04 | Swagger liệt kê đủ endpoint | `/v3/api-docs` | ✅ |
| K-05 | Frontend build | `npm run build` trong `source_code/frontend` | ✅ |
| K-06 | Backend với **DB thật** | Chạy với `.env` thật, mở Landing, tìm chuyến | ⬜ |

## 2. Kịch bản nghiệp vụ (theo AC của BRD)

| # | AC / BR | Bước | Kết quả mong đợi | KQ |
|---|---|---|---|---|
| T-01 | AC-01 | Mở `http://localhost:5173` chưa đăng nhập | Landing hiện tuyến phổ biến, nhà xe, banner, thống kê | ⬜ |
| T-02 | — | Đăng ký tài khoản mới | Thành công, tự đăng nhập (bản cũ lỗi 500) | ⬜ |
| T-03 | AC-02 | Tìm chuyến theo tuyến + ngày có dữ liệu seed | Chỉ chuyến **đúng ngày** đó; không có chuyến còn < 60 phút (BR-06) | ⬜ |
| T-04 | BR-02 | Chọn ghế thứ 6 | UI chặn; gọi thẳng API 6 ghế → 400 | ⬜ |
| T-05 | AC-03, AC-19 | A giữ ghế X; B chọn ghế X | B thấy ghế đã giữ / API trả 409 | ⬜ |
| T-06 | AC-04 | A giữ ghế, chờ > 5 phút không thanh toán | Ghế về AVAILABLE trong ≤ 1 phút sau hạn, booking CANCELLED | ⬜ |
| T-07 | — | Đặt vé, điền hành khách, chọn điểm đón/trả | Lưu thành công | ⬜ |
| T-08 | BR-05 | Màn thanh toán | Hiện cảnh báo hủy mất 10 % | ⬜ |
| T-09 | BR-11, BR-12, AC-05 | Thanh toán ví: PIN đúng + OTP đúng | Trừ đúng tiền, có dòng `wallet_transactions` PAYMENT, vé QR | ⬜ |
| T-10 | — | Nhập sai PIN / sai OTP | Báo lỗi 400, **không bị đăng xuất** | ⬜ |
| T-11 | BR-09 | Thanh toán ví khi số dư không đủ | Báo lỗi, số dư không âm | ⬜ |
| T-12 | BR-15, AC-13 | Thanh toán tiền mặt | Hiện mã đặt chỗ (booking ID) ngay | ⬜ |
| T-13 | BR-10 | Tài xế **không** được phân công xác nhận tiền mặt | 403 | ⬜ |
| T-14 | BR-10 | Tài xế được phân công xác nhận tiền mặt | Booking CONFIRMED, vé phát hành | ⬜ |
| T-15 | AC-07 | Tài xế quét QR hợp lệ / quét lại lần 2 | Lần 1 hợp lệ (USED); lần 2 báo đã dùng | ⬜ |
| T-16 | BR-04, AC-06 | Hủy vé đã thanh toán giá P | Ví +FLOOR(P × 0,9); ghế về AVAILABLE | ⬜ |
| T-17 | BR-07, AC-10 | Nạp ví tích lũy ≥ 10.000.000 | Hạng thành VIP_CUSTOMER | ⬜ |
| T-18 | BR-08, AC-11 | VIP đặt 2 ghế giá G | Tổng = ROUND(2G × 0,8) | ⬜ |
| T-19 | AC-12 | Admin nâng VIP thủ công | Khách thấy VIP sau khi tải lại | ⬜ |
| T-20 | AC-16, BR-16, AC-15 | Tài xế hoàn thành chuyến → khách đánh giá | Đánh giá được; đánh giá lần 2 cùng booking bị chặn | ⬜ |
| T-21 | BR-13 | ADMIN vào trang đặt vé / gọi `POST /api/bookings` | Router chặn; API 403 | ⬜ |
| T-22 | BR-14, AC-09 | Admin sửa / xoá / đổi role một tài khoản ADMIN khác | 403 | ⬜ |
| T-23 | AC-08 | Admin tạo / sửa / đóng / mở / xoá chuyến | Thành công; giờ đến ≤ giờ đi → 400 | ⬜ |
| T-24 | BR-17, AC-17 | DRIVER vào Settings / gọi `POST /api/payments/set-pin` | Không có mục PIN; API 403 | ⬜ |
| T-25 | BR-18, AC-18 | Đổi avatar ở mọi vai trò | Avatar hiện cạnh tên trên header | ⬜ |
| T-26 | AC-20 | Đổi mật khẩu (sai mật khẩu cũ / đúng) | Sai → 400 không đăng xuất; đúng → đăng nhập lại bằng mật khẩu mới | ⬜ |
| T-27 | AC-14 | Chatbot nhập từ khoá trong `faqs` | Trả đúng câu trả lời | ⬜ |

## 3. Kiểm thử bảo mật (thay đổi so với bản Express)

| # | Bước | Mong đợi | KQ |
|---|---|---|---|
| S-01 | Gọi `GET /api/wallet/{id của B}` bằng token của A | 403 | ⬜ |
| S-02 | `POST /api/bookings/{id booking của B}/cancel` bằng token của A | 403 | ⬜ |
| S-03 | CUSTOMER gọi `GET /api/admin/users` | 403 | ⬜ |
| S-04 | Token sửa tay 1 ký tự | 401 | ⬜ |
| S-05 | Admin khoá tài khoản A khi A đang đăng nhập → A gọi API | 401/403 ngay, không đợi token hết hạn | ⬜ |
| S-06 | `OTP_EXPOSE_IN_RESPONSE=false` → initiate thanh toán ví | Response không chứa OTP | ⬜ |

## 4. Đối soát SQL (sau khi chạy `sql/views` + `sql/congthuctinhtoan`)

```sql
SELECT * FROM v_trip_seat_summary ORDER BY departure_time LIMIT 20;
SELECT * FROM v_vip_eligibility WHERE is_eligible AND loyalty_tier IS DISTINCT FROM 'VIP_CUSTOMER'; -- mong đợi: 0 dòng
SELECT fn_booking_total(250000, 2, true);   -- 400000
SELECT fn_refund_amount(333333);            -- 299999
```
