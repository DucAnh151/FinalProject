# Thiết kế chi tiết — API Backend

Base URL: `http://localhost:3001` · Swagger: `/swagger-ui.html` · OpenAPI JSON: `/v3/api-docs`.
Định dạng: thành công `{ success: true, ... }` hoặc object/array domain; lỗi `{ "error": "Thông báo tiếng Việt" }`.
Header xác thực: `Authorization: Bearer <token>` (token lấy từ `user.token` khi login/register).

## 1. Phân quyền (`SecurityConfig`)

| Đường dẫn | Quyền |
|---|---|
| `POST /api/auth/login`, `POST /api/auth/register` | Công khai |
| `GET /api/trips/**`, `GET /api/landing/**`, `GET /api/reviews/recent` | Công khai |
| `/api/admin/driver-trips`, `/api/admin/driver-manifest/**` | DRIVER, ADMIN (alias cũ cho DriverView) |
| `/api/admin/**` | ADMIN |
| `/api/driver/**`, `/api/tickets/check-in` | DRIVER, ADMIN |
| Còn lại | Đã đăng nhập (mọi role) + kiểm sở hữu `userId` trong service/controller |

Mã lỗi: 400 dữ liệu sai / sai PIN-OTP-mật khẩu · 401 thiếu/sai token hoặc sai thông tin đăng nhập · 403 sai quyền, tài khoản khoá,
vi phạm BR-13/14/17 · 404 không tìm thấy · 409 trùng (ghế đã bị giữ, SĐT/email đã dùng) · 500 lỗi server.

## 2. Danh sách endpoint (60)

### Auth — `AuthController`
| Method | Path | Mô tả |
|---|---|---|
| POST | `/api/auth/register` | Đăng ký CUSTOMER, trả `user` kèm `token` (201) |
| POST | `/api/auth/login` | Đăng nhập bằng SĐT/email + mật khẩu, trả `user` kèm `token` |
| GET | `/api/auth/me?userId=` | Thông tin user mới nhất (số dư, hạng) |
| PUT | `/api/auth/profile` | Sửa họ tên / SĐT / email |
| PUT | `/api/auth/change-password` | Đổi mật khẩu (sai mật khẩu cũ → 400) |
| PUT | `/api/auth/avatar` | Cập nhật ảnh đại diện (BR-18) |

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
| POST | `/api/bookings` | Giữ ghế 5 phút (BR-01/02/03/13), tạo booking PENDING; ghế bị giữ → 409 |
| GET | `/api/bookings/my?userId=` | Vé của tôi |
| PUT | `/api/bookings/{id}/passengers` | Lưu thông tin hành khách (ghế phải đang LOCKED bởi chính người đặt) |
| POST | `/api/bookings/{id}/cancel` | Hủy; đã thanh toán → hoàn 90 % vào ví (BR-04) |
| POST | `/api/bookings/{id}/complete` | Khách xác nhận đã đi (trip COMPLETED) → +1 chuyến, xét VIP |

### Thanh toán — `PaymentController`
| Method | Path | Mô tả |
|---|---|---|
| POST | `/api/payments/initiate` | Tạo payment PENDING; WALLET → sinh OTP (BR-12) |
| POST | `/api/payments/confirm` | WALLET: kiểm PIN + OTP, trừ ví (BR-09); CASH: giữ booking chờ tài xế (BR-10/15) |
| POST | `/api/payments/set-pin` | Đặt PIN 6 số (BR-11); DRIVER → 403 (BR-17) |
| POST | `/api/payments/recharge` | Nạp ví giả lập (xét VIP theo tổng nạp) |

### Ví — `WalletController`
| Method | Path | Mô tả |
|---|---|---|
| GET | `/api/wallet/{userId}` | Số dư + lịch sử giao dịch |
| POST | `/api/wallet/topup/initiate` | Kiểm PIN, sinh OTP nạp tiền |
| POST | `/api/wallet/topup/confirm` | Kiểm OTP, cộng ví, xét VIP (BR-07) |

### Vé — `TicketController`
| Method | Path | Mô tả |
|---|---|---|
| POST | `/api/tickets/check-in` | Tài xế quét QR: hợp lệ → USED; đã dùng/hủy → lỗi (AC-07). Chỉ tài xế được phân công |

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
| GET | `/api/driver/trips?driverId=` | Chuyến được phân công |
| GET | `/api/driver/trips/{tripId}/manifest` | Danh sách hành khách (CONFIRMED + tiền mặt chờ thu) |
| PUT | `/api/driver/bookings/{id}/confirm-cash` | Xác nhận đã thu tiền mặt (BR-10) |
| PUT | `/api/driver/trips/{id}/complete` | Hoàn thành chuyến (AC-16) |

### Admin — chuyến (`AdminTripController`)
| Method | Path | Mô tả |
|---|---|---|
| GET · POST | `/api/admin/trips` | Danh sách / tạo chuyến |
| PUT · DELETE | `/api/admin/trips/{id}` | Sửa (đóng/mở, phân tài xế) / xoá chuyến |

### Admin — người dùng (`AdminUserController`, BR-14: không đụng tài khoản ADMIN)
| Method | Path | Mô tả |
|---|---|---|
| GET · POST | `/api/admin/users` | Danh sách / tạo user CUSTOMER-DRIVER |
| PUT · DELETE | `/api/admin/users/{id}` | Sửa / xoá |
| PUT | `/api/admin/users/{id}/reset-password` | Đặt lại mật khẩu |
| PUT | `/api/admin/users/{id}/role` | Đổi CUSTOMER ↔ DRIVER |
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
| GET | `/api/admin/bookings` · `/api/admin/payments` | Danh sách đơn / giao dịch (mới nhất trước) |
| GET | `/api/admin/stats` | Thống kê tổng + doanh thu theo ngày (giờ VN) |
| GET | `/api/admin/driver-trips` · `/api/admin/driver-manifest/{tripId}` | Alias cũ cho tài xế |

## 3. Job nền

| Job | Chu kỳ | Việc |
|---|---|---|
| `SeatUnlockerScheduler` | 60 s | Booking PENDING quá `expires_at` → CANCELLED, ghế về AVAILABLE (BR-01) |
| `TripCloserScheduler` | 5 phút | Chuyến OPEN khởi hành trong ≤ 60 phút → CLOSED (BR-06) |
