# Pattern chung

## Dùng cái đã có trong repo trước khi viết mới

1. `grep` tìm controller/service/util/component đã làm việc tương tự (`pamApp/.../web/controller/`, `pamGeneral/.../core/app/*/service/`, `pamGeneral/.../common/util/`, `source_code/frontend/src/views/`, `src/services/app/`).
2. Nếu có → clone pattern đó, giữ cấu trúc nhất quán với codebase.
3. Nếu không → tìm giải pháp đã được kiểm chứng ngoài repo (xem skill `search-first`), đánh giá về bảo mật, maintain, mức phù hợp.
4. Chỉ tự viết khi hai bước trên không ra gì.

Nhất quán quan trọng hơn "đẹp hơn một chút": một pattern lạ nằm giữa 10 file cùng kiểu làm cả codebase khó đọc hơn.

## Layer của dự án

```
Request
  → JwtAuthenticationFilter          đọc JWT từ cookie HttpOnly `pam_token`, nạp lại user từ DB, kiểm is_active + `token_version`
  → SecurityConfig                   quy tắc theo role (TKCT §1)
  → pamApp  web/controller/XxxController   nhận tham số, CurrentUser.assertSelf(...), gọi service
  → pamGeneral core/app/<domain>/service/XxxServiceImpl   @Transactional, kiểm BR, ném BusinessException
  → XxxRepo / XxxMapper              JPA ↔ MariaDB, entity → XxxSdo
Lỗi → GlobalExceptionHandler → { "error": "..." }
```

```
UI
  → src/views/<khu-vuc>/XxxView.vue      render + xử lý tương tác
  → src/store/modules/<x>.js             state dùng chung (auth, booking, ui)
  → @/domains/pam/<domain>               = src/services/app/<domain>.js
  → src/utils/http/axios.js              axios instance duy nhất
```

Giữ đúng hướng phụ thuộc: controller → service → repo; view → store/domain → http. Controller **không** gọi repo; view **không** tự dựng request; store **không** chứa logic render.

## Định dạng API Response của dự án

Hợp đồng giữ nguyên từ bản Express cũ (frontend không phải đổi logic) — không phải envelope generic:

```java
// Thành công: record XxxSdo có success + dữ liệu, hoặc object/list domain
return new CreateBookingSdo(true, booking.getId(), AppStatus.Booking.PENDING, expiresAt); // 201
return SuccessSdo.ok("Đã cập nhật mật khẩu thành công");   // { success: true, message }
return bookingService.myBookings(userId);                  // [ ... ]

// Lỗi — key luôn là `error`, message tiếng Việt
throw BusinessException.badRequest("Thiếu thông tin tìm kiếm");
```

Frontend đọc `err.response?.data?.error`. Endpoint mới phải đi qua `BusinessException`/`GlobalExceptionHandler` để giữ đúng key `error`, nếu không UI sẽ hiện thông báo rỗng. Danh sách đầy đủ: `tai_lieu/04_thiet_ke/TKCT.md`.

Danh sách có phân trang → trả kèm `total` để UI dựng pager.

## Logic dùng chung = service nhận transaction của caller

Logic nghiệp vụ dùng ở nhiều chỗ đặt thành service riêng, method `@Transactional` (propagation mặc định `REQUIRED` → tham gia transaction của caller):

```java
// WalletService — debit gọi từ PaymentServiceImpl (trả bằng ví), credit từ BookingServiceImpl.cancel (hoàn 90%)
/** Trừ ví, không cho âm (BR-09). Phải gọi trong transaction. */
User debit(Long userId, long amount, String type, String description, Long bookingId);
```

Mẫu: `BookingConfirmService` (xác nhận đơn), `LoyaltyService` (xét VIP), `WalletService.credit/debit`, `BookingReleaser` (`@Component` không tự mở transaction — "phải gọi trong transaction"). Cần transaction riêng cho từng phần tử → gọi qua **bean khác** (scheduler gọi `BookingExpiryService.expireBooking` cho từng đơn); gọi method `@Transactional` của chính class qua `this` thì proxy Spring bị bỏ qua.

## Hằng số nghiệp vụ

Mọi con số đến từ BR phải có tên và chú thích mã BR: backend `common/constant/BusinessRule.java`, frontend `src/constants/businessRules.js`, công thức SQL `source_code/sql/congthuctinhtoan/`. Giữ các nơi khớp giá trị. Chi tiết: [java-spring-style.md](../java-spring-style.md), [javascript/patterns.md](../javascript/patterns.md).

## Idempotent cho thao tác lặp

Scheduler chạy theo chu kỳ (`SeatUnlockerScheduler`, `TripCloserScheduler`) và file SQL migration phải **chạy nhiều lần cho cùng kết quả**:

- Scheduler: điều kiện trạng thái nằm trong `WHERE` (`status = 'PENDING' AND expires_at < now`), kiểm lại trạng thái sau khi khoá bản ghi → chạy lại không làm sai dữ liệu.
- SQL: `IF NOT EXISTS` / `WHERE NOT EXISTS` / `ADD CONSTRAINT c FOREIGN KEY IF NOT EXISTS (...)` (xem skill `db-change`).
