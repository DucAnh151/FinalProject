# PYC-03 — Vá lỗi còn tồn tại sau PYC-02

Nguồn: audit tĩnh 2026-12-11 (phần chưa làm ở PYC-02).
Để sau (không thuộc PYC này): L-08 rate limit theo IP, L-12 kênh gửi OTP, ZaloPay, tự hoàn tiền khi nhà xe huỷ chuyến, test tự động, gom 46 chỗ `locale === 'vi' ? … : …` về locales, kiểm chủ sở hữu ảnh upload (cần bảng theo dõi upload), chống chạy trùng job sinh chuyến (đã tự bù ở lần sau).

## Quyết định đã chốt

- **D-9 Đơn tiền mặt:** mỗi khách tối đa **1 đơn tiền mặt chờ thu trên 1 chuyến** (đơn đó vẫn ≤ 5 ghế — BR-02). Đơn tiền mặt chưa thu tự huỷ + nhả ghế khi chuyến chuyển `COMPLETED`/`CANCELLED`, hoặc khi đã quá giờ khởi hành 24 giờ (job dọn dự phòng).
- **D-10 Khiếu nại BR-20(a):** đơn online đã bị huỷ do hết hạn giữ ghế mà khách có giao dịch thanh toán vẫn được khiếu nại loại `PAID_BUT_PENDING`; admin duyệt → hoàn tiền vào ví, không nhả ghế lần nữa. Backend trả cờ `canComplain` trong danh sách vé để UI quyết định hiện nút.
- **D-11 Tài xế không đặt vé qua UI:** toàn bộ luồng đặt vé (`/search`, sơ đồ ghế, hành khách, thanh toán, vé của tôi) chặn `ADMIN` và `DRIVER` nhất quán ở router (backend BR-13 giữ nguyên).
- **D-12 Giới hạn danh sách:** "Vé của tôi" trả tối đa 100 đơn gần nhất; "Chuyến của tài xế" chỉ lấy chuyến khởi hành từ 30 ngày trước trở đi.
- **D-13 Thanh toán chờ:** khởi tạo thanh toán mới cho cùng đơn → các thanh toán `PENDING` cũ của đơn đó chuyển `FAILED` (không để bản ghi mồ côi).

## Hạng mục

### Backend
1. D-9: giới hạn + job/hook tự huỷ đơn tiền mặt chưa thu.
2. D-10: cho phép khiếu nại/duyệt đơn huỷ do hết hạn có thanh toán; thêm `canComplain` vào `MyBookingSdo`.
3. D-13: dọn thanh toán PENDING cũ khi khởi tạo lại.
4. D-12: giới hạn `myBookings` 100, `driver trips` từ 30 ngày trước.
5. Soát vé: khoá dòng vé (2 lần quét đồng thời chỉ 1 lần thành công); chỉ soát vé của chuyến khởi hành trong khoảng hôm nay (giờ VN) ± 12 giờ.
6. Đổi vai trò: sang `DRIVER` → xoá PIN (BR-17); rời `DRIVER` → bỏ gán khỏi các chuyến chưa chạy.
7. Đăng nhập sai tài khoản hoặc sai mật khẩu → cùng một thông báo chung (không lộ tài khoản tồn tại); vẫn giữ khoá 15 phút BR-19.
8. Admin: thêm `GET /api/admin/overview` → `{ operatorCount, tripCount, bookingCount, revenue }` cho 4 thẻ tổng quan (revenue đã trừ hoàn tiền).
9. SQL: `views/v_revenue_by_day` trừ refunds COMPLETED.

### Frontend
1. 2 tab đặt vé: đồng bộ store qua sự kiện `storage`; trang hành khách/thanh toán phát hiện đơn trong store đã đổi → báo và đưa về đúng bước.
2. "Thanh toán ngay" từ Vé của tôi: truyền `expiresAt` (đếm ngược ở PaymentView, hết hạn thì chặn); đơn chưa khai hành khách → sang `/booking`; tên nhà xe lấy đúng trường.
3. Sơ đồ ghế: `selectedTrip` lệch id trên URL → tải lại chi tiết chuyến; lỗi tải ghế/điểm dừng hiện thông báo lỗi thật.
4. Tìm chuyến: vào lại trang thì tìm lại theo form đã lưu thay vì hiện kết quả cũ.
5. Trang chủ: `Promise.allSettled`, fallback riêng từng phần, bỏ số liệu giả.
6. Admin: thẻ tổng quan dùng `/admin/overview`; tab chỉ tải dữ liệu khi được mở lần đầu (giữ state khi đổi tab).
7. Vé của tôi: poll tiền mặt không làm nháy danh sách, dừng khi không còn vé tiền mặt chờ thu; nút khiếu nại theo `canComplain`; tên hành khách trống hiện "Chưa khai".
8. D-11 route guard.
9. i18n: `booking.fillAllBtn`, `VehicleFormModal`, các thông báo lỗi viết cứng đã liệt kê; chuỗi "90%", "5 ghế" lấy từ hằng số. Ảnh trang chủ dưới màn hình đầu `loading="lazy"`.

## Nghiệm thu
User tự build + chạy thử (không cần build ở phía dev). Kịch bản ở `tai_lieu/05_kiem_thu/KE_HOACH_KIEM_THU.md` mục PYC-03.
