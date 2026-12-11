# Thiết kế chi tiết — API Backend

Base URL: `http://localhost:3001` · Swagger: `/swagger-ui.html` · OpenAPI JSON: `/v3/api-docs`.
Định dạng: thành công `{ success: true, ... }` hoặc object/array domain; lỗi `{ "error": "Thông báo tiếng Việt" }`.
Xác thực (PYC-01): JWT nằm trong cookie **HttpOnly** `pam_token` (`Path=/api`, `SameSite=Strict`, `Secure` theo `COOKIE_SECURE`) do login/register/đổi mật khẩu ghi; frontend gửi bằng `withCredentials`, JS không đọc được token. Token mang claim `ver` = `users.token_version` — đăng xuất / đổi mật khẩu / admin reset mật khẩu tăng version → token cũ mất hiệu lực.

## 1. Phân quyền (`SecurityConfig`)

| Đường dẫn | Quyền |
|---|---|
| `POST /api/auth/login`, `/register`, `/logout`, `/forgot-password`, `/reset-password` | Công khai |
| `GET /api/trips/**`, `GET /api/landing/**`, `GET /api/reviews/recent`, `GET /api/policies`, `GET /api/policies/{slug}`, `GET /uploads/**` (ảnh đã upload) | Công khai |
| `/api/admin/driver-trips`, `/api/admin/driver-manifest/**` | DRIVER, ADMIN (alias cũ cho DriverView) |
| `/api/admin/**` | ADMIN |
| `/api/driver/**`, `/api/tickets/check-in` | DRIVER, ADMIN |
| Còn lại | Đã đăng nhập (mọi role) + kiểm sở hữu `userId` trong service/controller |

Mã lỗi: 400 dữ liệu sai / sai PIN-OTP-mật khẩu · 401 thiếu/sai token hoặc sai thông tin đăng nhập · 403 sai quyền, tài khoản khoá,
vi phạm BR-13/14/17 · 404 không tìm thấy · 409 trùng (ghế đã bị giữ, SĐT/email đã dùng) · 429 tài khoản/PIN đang khoá tạm (BR-19) hoặc gửi lại OTP quá sớm (BR-12) · 500 lỗi server.

## 2. Danh sách endpoint (84)

### Auth — `AuthController`
| Method | Path | Mô tả |
|---|---|---|
| POST | `/api/auth/register` | Đăng ký CUSTOMER, trả `user` + ghi cookie `pam_token` (201) |
| POST | `/api/auth/login` | Đăng nhập bằng SĐT/email + mật khẩu, trả `user` + ghi cookie; sai tài khoản hoặc sai mật khẩu → cùng 401 "Số điện thoại/email hoặc mật khẩu không đúng" (PYC-03, không lộ tài khoản tồn tại); sai 5 lần → khoá 15 phút, 429 (BR-19) |
| POST | `/api/auth/logout` | Đăng xuất: tăng `token_version`, xoá cookie |
| POST | `/api/auth/forgot-password` | Quên mật khẩu: body `{identifier}` → tạo OTP `RESET_PASSWORD` (BR-12). Luôn trả cùng một `message`; `otp` chỉ có khi `OTP_EXPOSE_IN_RESPONSE=true` và tài khoản tồn tại. Trong 60 giây chờ không phát mã mới (vẫn trả cùng thông báo) |
| POST | `/api/auth/reset-password` | Body `{identifier, otp, newPassword}` → đổi mật khẩu, tăng `token_version`, mở khoá đăng nhập (BR-19). OTP sai/hết hạn/tài khoản không tồn tại → 400 |
| GET | `/api/auth/me?userId=` | Thông tin user mới nhất (số dư, hạng) |
| PUT | `/api/auth/profile` | Sửa họ tên / SĐT / email |
| PUT | `/api/auth/change-password` | Đổi mật khẩu (sai mật khẩu cũ → 400) |
| PUT | `/api/auth/avatar` | Cập nhật ảnh đại diện (BR-18) |

### Thông báo — `NotificationController` (đã đăng nhập, chỉ thao tác trên thông báo của chính mình)
| Method | Path | Mô tả |
|---|---|---|
| GET | `/api/notifications?page=&size=` | Thông báo của tôi, mới nhất trước → `{ items, total, page, size }` (xem quy ước phân trang bên dưới) |
| GET | `/api/notifications/unread-count` | `{ count }` số chưa đọc |
| PUT | `/api/notifications/read-all` | Đánh dấu đã đọc tất cả |
| PUT | `/api/notifications/{id}/read` | Đánh dấu đã đọc một thông báo; không phải của mình → 404 |

### Chuyến — `TripController` (công khai)
| Method | Path | Mô tả |
|---|---|---|
| GET | `/api/trips/search?originId=&destinationId=&departureDate=YYYY-MM-DD` | Tìm chuyến trong ngày (giờ VN), bỏ chuyến còn < 60 phút (BR-06) |
| GET | `/api/trips/provinces` | Danh sách tỉnh |
| GET | `/api/trips/{id}/seat-map` | Sơ đồ ghế + trạng thái (LOCKED hết hạn coi như AVAILABLE) |
| GET | `/api/trips/{id}/stops` | Điểm đón / trả của tuyến |

### Đặt vé — `BookingController`
| Method | Path | Mô tả |
|---|---|---|
| POST | `/api/bookings` | Giữ ghế 5 phút (BR-01/02/03/13), tạo booking PENDING và lưu ghế vào `booking_seats` (tên/SĐT để trống); ghế bị giữ → 409. Trả `{ success, bookingId, status, expiresAt, totalAmount }` — `totalAmount` do backend tính (đã gồm VIP -20%, BR-08) |
| GET | `/api/bookings/my?userId=` | Vé của tôi — tối đa 100 đơn gần nhất (PYC-03 D-12). Mỗi phần tử có thêm `canComplain` (boolean, ở cuối): đơn chưa có khiếu nại PENDING và thuộc 1 trong 3 trường hợp BR-20 (kể cả đơn online đã bị huỷ do hết hạn giữ ghế mà khách có giao dịch cổng ngoài — D-10) |
| PUT | `/api/bookings/{id}/passengers` | Khai hành khách: tập ghế gửi lên phải đúng bằng tập ghế của đơn, không trùng, tối đa 5 (BR-02); ghế phải đang LOCKED bởi chính người đặt |
| POST | `/api/bookings/{id}/cancel` | Hủy (PYC-02 D-7: chỉ khi chuyến chưa khởi hành, chưa COMPLETED/CANCELLED; chuyến bị hủy → khiếu nại BR-20). Đã thanh toán → hoàn 90 % vào ví + ghi `refunds` COMPLETED (BR-04), trừ lại `total_tickets` (D-8) |
| POST | `/api/bookings/{id}/complete` | Khách xác nhận đã đi (trip COMPLETED) → +1 chuyến, xét VIP |

### Thanh toán — `PaymentController`
| Method | Path | Mô tả |
|---|---|---|
| POST | `/api/payments/initiate` | `gateway` chỉ nhận `WALLET`, `CASH`, `VNPAY`, `MOMO`, `CARD` (khác → 400; D-5). `VNPAY/MOMO/CARD` là cổng **giả lập**, bị từ chối (400) khi `PAYMENT_SIMULATED_ENABLED=false`. Yêu cầu chuyến OPEN/CLOSED chưa khởi hành, đủ tên + SĐT mọi ghế, ghế còn LOCKED bởi chính user. Tạo payment PENDING (PYC-03 D-13: payment PENDING cũ của đơn → FAILED); online/ví → kiểm PIN, sinh OTP (BR-12). CASH: mỗi khách tối đa 1 đơn tiền mặt chờ thu / chuyến, vượt → 409 (D-9) |
| POST | `/api/payments/confirm` | WALLET: kiểm PIN + OTP, trừ ví (BR-09); CASH: giữ booking chờ tài xế (BR-10/15) |
| POST | `/api/payments/set-pin` | Đặt PIN 6 số (BR-11); DRIVER → 403 (BR-17) |

### Ví — `WalletController`
| Method | Path | Mô tả |
|---|---|---|
| GET | `/api/wallet/{userId}` | Số dư + lịch sử giao dịch |
| POST | `/api/wallet/topup/initiate` | Kiểm PIN, sinh OTP nạp tiền |
| POST | `/api/wallet/topup/confirm` | Kiểm OTP, cộng ví, xét VIP (BR-07) |

### Vé — `TicketController`
| Method | Path | Mô tả |
|---|---|---|
| POST | `/api/tickets/check-in` | Tài xế quét QR: hợp lệ → USED; đã dùng/hủy → lỗi (AC-07). Chỉ tài xế được phân công. PYC-03: đổi trạng thái nguyên tử (`UPDATE ... WHERE status = ISSUED`, 2 lần quét đồng thời chỉ 1 thành công) và chỉ soát chuyến khởi hành trong hôm nay (giờ VN) ± 12 giờ (400 nếu ngoài) |

### Đánh giá — `ReviewController`
| Method | Path | Mô tả |
|---|---|---|
| POST | `/api/reviews` | Đánh giá chuyến (BR-16), mỗi booking 1 lần |
| GET | `/api/reviews/recent?limit=` | Đánh giá mới nhất (công khai) |

### Landing — `LandingController` (công khai)
| Method | Path | Mô tả |
|---|---|---|
| GET | `/api/landing/popular-routes` · `/operators` · `/banners` · `/stats` | Dữ liệu trang chủ |

### Tài xế — `DriverController`
| Method | Path | Mô tả |
|---|---|---|
| GET | `/api/driver/trips?driverId=` | Chuyến được phân công, chỉ chuyến khởi hành từ 30 ngày trước trở đi (PYC-03 D-12) |
| GET | `/api/driver/trips/{tripId}/manifest` | Danh sách hành khách (CONFIRMED + tiền mặt chờ thu) |
| PUT | `/api/driver/bookings/{id}/confirm-cash` | Xác nhận đã thu tiền mặt (BR-10) |
| PUT | `/api/driver/trips/{id}/complete` | Hoàn thành chuyến (AC-16). PYC-03 D-9: đơn tiền mặt chưa thu của chuyến tự huỷ + nhả ghế (admin đặt chuyến COMPLETED/CANCELLED cũng vậy; job `CashPendingCleanerScheduler` dọn dự phòng chuyến quá giờ khởi hành 24 giờ) |

### Admin — chuyến (`AdminTripController`)
| Method | Path | Mô tả |
|---|---|---|
| GET | `/api/admin/trips?page=&size=&q=&status=` | Danh sách chuyến phân trang; `q` tìm theo mã chuyến / tỉnh đi-đến / nhà xe |
| POST | `/api/admin/trips` | Tạo chuyến |
| PUT · DELETE | `/api/admin/trips/{id}` | Sửa (đóng/mở, phân tài xế) / xoá chuyến |

### Admin — lịch chạy (`AdminTripScheduleController`, BR-21)
| Method | Path | Mô tả |
|---|---|---|
| GET · POST | `/api/admin/trip-schedules` | Danh sách / tạo lịch chạy cố định (tạo xong, nếu bật thì sinh chuyến 60 ngày tới ngay) |
| PUT · DELETE | `/api/admin/trip-schedules/{id}` | Sửa (thay toàn bộ) / xoá lịch — chuyến đã sinh giữ nguyên, chỉ bỏ liên kết |
| POST | `/api/admin/trip-schedules/{id}/generate` | Sinh ngay các chuyến còn thiếu (`{ success, generated }`); lịch tắt → 400 |

Body lịch chạy: `{ routeId, vehicleId, operatorId, departureTime "HH:mm" (giờ VN), daysOfWeek [1..7] (1 = Thứ hai), priceOverride?, assignedDriverId?, isActive?, validFrom? "YYYY-MM-DD", validTo? }`.

### Admin — thông báo (`AdminNotificationController`)
| Method | Path | Mô tả |
|---|---|---|
| POST | `/api/admin/notifications` | Gửi thông báo `{ target: ALL_CUSTOMERS \| ALL_DRIVERS \| ALL \| USER, userId?, title, content }` → `{ success, sent }` |

### Upload ảnh — `FileController` (đã đăng nhập, mọi role)
| Method | Path | Mô tả |
|---|---|---|
| POST | `/api/files/images` | `multipart/form-data`, field `file`. Chỉ PNG/JPEG/WebP ≤ 2 MB, kiểm magic bytes (không tin Content-Type/đuôi file) → 201 `{ url: "/uploads/yyyy/MM/uuid.ext" }`. Lưu ở `UPLOAD_DIR`; tên file do server sinh. Sai định dạng / quá cỡ / thiếu `file` → 400. Các API lưu ảnh (avatar, khiếu nại) chỉ nhận đường dẫn này hoặc `/images/...` (ảnh tĩnh frontend), từ chối URL ngoài |

### Khiếu nại — `ComplaintController` (BR-20)
| Method | Path | Mô tả |
|---|---|---|
| POST | `/api/complaints` | Khách gửi khiếu nại `{ bookingId, type: PAID_BUT_PENDING \| TRIP_CANCELLED_BY_OPERATOR \| FORCE_MAJEURE, reason, imageUrl?, claimedAmount? }` → 201. Đơn phải của mình (403); mỗi đơn 1 khiếu nại `PENDING` (409). PAID_BUT_PENDING: đơn `PENDING` hoặc đơn `CANCELLED` do hết hạn giữ ghế mà có giao dịch cổng ngoài (D-10; duyệt không nhả ghế lần nữa), `claimedAmount` > 0 và ≤ giá đơn, bắt buộc ảnh. TRIP_CANCELLED_BY_OPERATOR: chuyến `CANCELLED` + đơn `CONFIRMED` đã trả tiền. FORCE_MAJEURE: đơn `CONFIRMED` đã trả tiền, chuyến chưa hoàn thành, vé chưa dùng. Ảnh: đường dẫn `/uploads/...` lấy từ `POST /api/files/images` |
| GET | `/api/complaints/my` | 50 khiếu nại gần nhất của tôi |

### Quy định — `PolicyController` (công khai)
| Method | Path | Mô tả |
|---|---|---|
| GET | `/api/policies` | 3 mục mặc định `quy-che`, `hoan-tien`, `khieu-nai` (`slug, title, content, updatedAt`; văn bản thuần) |
| GET | `/api/policies/{slug}` | Một mục; không có → 404 |

### Admin — khiếu nại & quy định (`AdminComplaintController`, `AdminPolicyController`)
| Method | Path | Mô tả |
|---|---|---|
| GET | `/api/admin/complaints?page=&size=&q=&status=` | Danh sách phân trang (không kèm ảnh, chỉ `hasImage`); `q` tìm theo mã khiếu nại / mã đơn / khách / SĐT |
| GET | `/api/admin/complaints/{id}` | Chi tiết, kèm `imageUrl` |
| POST | `/api/admin/complaints/{id}/approve` | `{ refundAmount, adminNote? }`: khoá đơn, cộng ví (`REFUND`), ghi `refunds` COMPLETED, hủy đơn + nhả ghế, báo khách. 400 nếu vượt trần số tiền; 409 nếu đã xử lý hoặc đơn đã đổi trạng thái |
| POST | `/api/admin/complaints/{id}/reject` | `{ adminNote }` bắt buộc; 409 nếu đã xử lý |
| PUT | `/api/admin/policies/{slug}` | `{ title, content }` (văn bản thuần ≤ 20000 ký tự) |

### Admin — người dùng (`AdminUserController`, BR-14: không đụng tài khoản ADMIN)
| Method | Path | Mô tả |
|---|---|---|
| GET | `/api/admin/users?page=&size=&q=&role=&status=` | Danh sách phân trang; `q` tìm theo mã / tên / email / SĐT; `status` = `ACTIVE` \| `INACTIVE` |
| POST | `/api/admin/users` | Tạo user CUSTOMER-DRIVER |
| PUT · DELETE | `/api/admin/users/{id}` | Sửa / xoá |
| PUT | `/api/admin/users/{id}/reset-password` | Đặt lại mật khẩu (huỷ phiên cũ, mở khoá đăng nhập) |
| POST | `/api/admin/users/{id}/unlock` | Mở khoá sớm đăng nhập + PIN đang bị khoá tạm (BR-19) |
| PUT | `/api/admin/users/{id}/role` | Đổi CUSTOMER ↔ DRIVER. PYC-03: sang DRIVER → xoá PIN thanh toán (BR-17); rời DRIVER → bỏ gán khỏi các chuyến OPEN/CLOSED |
| POST | `/api/admin/users/{id}/topup` | Nạp tiền hộ (xét VIP) |
| PUT | `/api/admin/users/{id}/vip` | Nâng/hạ VIP thủ công (AC-12) |

### Admin — đội xe (`AdminFleetController`)
| Method | Path | Mô tả |
|---|---|---|
| GET · POST | `/api/admin/operators` | Nhà xe |
| GET · PUT | `/api/admin/operators/{id}` | Chi tiết / sửa nhà xe |
| GET | `/api/admin/routes` | Tuyến |
| GET · POST | `/api/admin/vehicle-types` | Loại xe (layout ghế JSON) |
| GET · POST | `/api/admin/vehicles` | Xe — tạo xe sinh ghế tự động `"{tầng}-{A|B}{hàng}"` |
| DELETE | `/api/admin/vehicles/{id}` | Xoá xe |

### Admin — báo cáo (`AdminReportController`)
| Method | Path | Mô tả |
|---|---|---|
| GET | `/api/admin/bookings?page=&size=&q=&status=` | Danh sách đơn phân trang (mới nhất trước); `q` tìm theo mã đơn / khách / tuyến / nhà xe |
| GET | `/api/admin/payments?page=&size=&q=&status=` | Danh sách giao dịch phân trang; `q` tìm theo mã giao dịch / mã đơn / cổng |
| GET | `/api/admin/stats` | Thống kê tổng + doanh thu theo ngày (giờ VN) |
| GET | `/api/admin/overview` | 4 thẻ tổng quan `{ operatorCount, tripCount, bookingCount, revenue }` (PYC-03; `revenue` = thanh toán SUCCESS trừ refunds COMPLETED) |
| GET | `/api/admin/driver-trips` · `/api/admin/driver-manifest/{tripId}` | Alias cũ cho tài xế |

### Quy ước phân trang (PYC-01 §3.7)

Danh sách admin (chuyến, đơn, giao dịch, người dùng) và `GET /api/notifications` nhận `page` (**bắt đầu từ 1**, mặc định 1), `size` (mặc định 20, tối đa 100; vượt quá thì cắt về 100), `q` (từ khoá, không phân biệt hoa thường) và `status` (lọc trạng thái; rỗng = tất cả). Trả `{ items, total, page, size }` — `total` là tổng số bản ghi khớp bộ lọc. Không còn giới hạn cứng 100/200 dòng.

## 3. Job nền

| Job | Chu kỳ | Việc |
|---|---|---|
| `SeatUnlockerScheduler` | 60 s | Booking PENDING quá `expires_at` → CANCELLED, ghế về AVAILABLE (BR-01) |
| `TripCloserScheduler` | 5 phút | Chuyến OPEN khởi hành trong ≤ 60 phút → CLOSED (BR-06) |
| `TripGeneratorScheduler` | Khi khởi động + 00:05 hằng ngày (giờ VN) | Sinh chuyến từ lịch chạy đang bật cho hôm nay → +60 ngày, bỏ chuyến khởi hành trong 60 phút tới; chạy lại không sinh trùng (BR-21) |
| `ImageMigrator` (`@EventListener(ApplicationReadyEvent)`, không phải scheduler lặp) | 1 lần khi khởi động | Quét các cột ảnh còn là data URL `data:image/...;base64` → ghi file vào `UPLOAD_DIR`, thay bằng đường dẫn `/uploads/...`; idempotent, dòng lỗi được log rồi bỏ qua (PYC-01 §3.9)
