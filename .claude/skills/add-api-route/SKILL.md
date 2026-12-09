---
name: add-api-route
description: Thêm 1 endpoint API mới vào Pam Travel đúng convention — entity/repo → record Sdi/Sdo → service + impl → controller (CurrentUser) → quy tắc SecurityConfig → hàm trong services/app/<domain>.js → view. Dùng khi user yêu cầu "thêm API mới", "thêm endpoint X", "cho phép làm Y từ UI".
---

# Thêm endpoint API mới

Hợp đồng API phải khớp ở 4 chỗ: controller (`@*Mapping`) → quyền (`SecurityConfig`) → hàm frontend (`source_code/frontend/src/services/app/<domain>.js`) → tài liệu (`tai_lieu/04_thiet_ke/TKCT.md`).

Đường dẫn rút gọn: `G/` = `source_code/backend/pamGeneral/src/main/java/vn/pam/`, `A/` = `source_code/backend/pamApp/src/main/java/vn/pam/`, `F/` = `source_code/frontend/src/`.

## Bước 0 — Xác định chỗ đặt

```bash
grep -rnE '@RequestMapping\("|@(Get|Post|Put|Delete|Patch)Mapping' A/web/controller | grep -i "<từ khoá>"
```

- Thuộc domain đã có (`auth`, `trips`, `bookings`, `payments`, `tickets`, `wallet`, `reviews`, `landing`, `driver`, `admin/*`) → thêm vào controller + service của domain đó, **không tạo file mới**.
- Domain mới hoàn toàn → tạo package `G/core/app/<domain>/{entity,repo,model,mapper,service}` + `A/web/controller/<Domain>Controller.java`.

Đọc entity + `tai_lieu/04_thiet_ke/TKCSDL.md` cho bảng liên quan trước khi viết — **không đoán** tên cột. Cần cột/bảng mới → skill `db-change` trước.

## Bước 1 — Entity / Repo (nếu cần query mới)

```java
// G/core/app/booking/repo/BookingRepo.java
@EntityGraph(attributePaths = {"trip"})
List<Booking> findByTripIdAndStatus(Long tripId, String status);

/** Khoá booking khi hủy/thanh toán — chặn xử lý 2 lần. */
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("select b from Booking b where b.id = :id")
Optional<Booking> findByIdForUpdate(@Param("id") Long id);
```

- Ưu tiên derived query → JPQL → native (`XxxRepoCustomImpl` khi trả DTO). Luôn tham số hoá.
- Đường ToOne cần dùng sau đó → `@EntityGraph` tránh N+1.

## Bước 2 — Record Sdi / Sdo

```java
// G/core/app/booking/model/CancelBookingSdo.java
public record CancelBookingSdo(
        boolean success,
        Long bookingId,
        String status,
        String reason,
        long refundAmount,
        double refundRate) {
}
```

- Tên field = tên JSON frontend sẽ đọc (`camelCase`). Không đưa `passwordHash`, `paymentPin` vào Sdo.
- Thao tác ghi không cần dữ liệu trả về → dùng `SuccessSdo.ok("...")`.

## Bước 3 — Service + Impl

```java
// G/core/app/booking/service/BookingService.java
/** Hủy đơn; đơn đã thanh toán hoàn 90% vào ví (BR-04). */
CancelBookingSdo cancel(Long bookingId, Long userId, String reason);
```

```java
// G/core/app/booking/service/BookingServiceImpl.java
@Override
@Transactional
public CancelBookingSdo cancel(Long bookingId, Long userId, String reason) {
    Booking booking = bookingRepo.findByIdForUpdate(bookingId)
            .orElseThrow(() -> BusinessException.notFound(BOOKING_NOT_FOUND));
    // Ràng buộc sở hữu: chỉ chủ đơn được hủy
    if (!booking.getUserId().equals(userId)) {
        throw BusinessException.forbidden("Bạn không có quyền hủy đơn này");
    }
    ...
    // BR-04: hoàn 90% vào ví, làm tròn xuống
    walletService.credit(userId, refundAmount, AppStatus.WalletTxn.REFUND, "...", bookingId);
    ...
}
```

Checklist service:
- [ ] Validate input đầu method → `BusinessException.badRequest("<tiếng Việt>")`.
- [ ] Bản ghi thuộc người gọi (so `userId`) / role đọc từ DB cho rule BR-10, 13, 14, 17.
- [ ] `@Transactional` (ghi) / `@Transactional(readOnly = true)` (đọc).
- [ ] Ghế → `tryLockSeat` (0 → 409); ví → `WalletService.credit/debit`; booking/payment → `findByIdForUpdate` + kiểm lại trạng thái sau khi khoá.
- [ ] Số BR từ `BusinessRule`, trạng thái từ `AppStatus`, ngày qua `DateUtil`.
- [ ] Map sang Sdo bằng mapper `@Component` **trong** service (`open-in-view: false`).

## Bước 4 — Controller

```java
// A/web/controller/BookingController.java
// POST /api/bookings/{id}/cancel
@PostMapping("/{id}/cancel")
@Operation(summary = "Hủy đơn; đơn đã thanh toán hoàn 90% vào ví (BR-04)")
public CancelBookingSdo cancel(@PathVariable Long id, @RequestBody(required = false) UserActionSdi sdi) {
    UserActionSdi body = sdi != null ? sdi : EMPTY_ACTION;
    return bookingService.cancel(id, currentUser.assertSelf(body.userId()), body.reason());
}
```

Checklist controller:
- [ ] Dòng comment `// METHOD /api/<đường dẫn đầy đủ>` + `@Operation(summary = "<tiếng Việt, mã BR>")`.
- [ ] Mọi `userId`/`driverId` client gửi → `currentUser.assertSelf(...)` (hoặc `assertSelfOrAdmin` khi admin được xem hộ); dùng giá trị trả về.
- [ ] Không logic, không repo, không `try/catch` dựng lỗi — chỉ gọi 1 method service.
- [ ] Tạo mới → `ResponseEntity.status(HttpStatus.CREATED).body(...)`.
- [ ] Path biến kiểu `Long` (`@PathVariable Long id`) — sai kiểu tự thành 400 "Tham số không hợp lệ".

## Bước 5 — Quyền trong `SecurityConfig`

File: `G/config/security/SecurityConfig.java`. Quy tắc hiện có:

| Path | Quyền |
|---|---|
| `POST /api/auth/login`, `/api/auth/register` | công khai |
| `GET /api/trips/**`, `/api/landing/**`, `/api/reviews/recent` | công khai |
| `/api/admin/driver-trips`, `/api/admin/driver-manifest/**` | DRIVER, ADMIN |
| `/api/admin/**` | ADMIN |
| `/api/driver/**`, `/api/tickets/check-in` | DRIVER, ADMIN |
| còn lại | đã đăng nhập |

- Endpoint mới nằm gọn trong một nhóm trên → **không** cần sửa.
- Cần công khai, hoặc role riêng ngoài các nhóm → thêm `requestMatchers(...)` **trước** quy tắc rộng hơn (khớp đầu tiên thắng), rồi cập nhật TKCT §1.

## Bước 6 — Hàm frontend

```js
// F/services/app/booking.js
export const cancelBooking = (bookingId, data) => http.post(`/bookings/${bookingId}/cancel`, data)
```

- Path **tương đối, không có `/api`** (baseURL đã chứa), không host. Query string qua `config` (`{ params }`).
- Domain mới → tạo cả `F/services/app/<domain>.js` và `F/domains/pam/<domain>/index.js` (`export * from '@/services/app/<domain>'`).

## Bước 7 — Gọi từ view (hoặc store)

```vue
<script setup>
import { ref } from 'vue'
import { useAuthStore } from '@/store/modules/auth'
import * as bookingApi from '@/domains/pam/booking'

const auth    = useAuthStore()
const error   = ref('')
const loading = ref(false)

async function cancel(bookingId) {
  loading.value = true
  error.value = ''
  try {
    const res = await bookingApi.cancelBooking(bookingId, { userId: auth.user.id })
    // cập nhật UI từ res.data
  } catch (err) {
    error.value = err.response?.data?.error || 'Không thể hủy vé, vui lòng thử lại'
  } finally {
    loading.value = false
  }
}
</script>
```

State dùng chung nhiều view → đặt action trong `F/store/modules/<x>.js` (option syntax). Chuỗi UI mới → `locales/vi.js` + `en.js`.

## Bước 8 — Tài liệu

Cập nhật `tai_lieu/04_thiet_ke/TKCT.md`: thêm dòng vào bảng của controller, sửa tổng số endpoint ở tiêu đề §2, và §1 nếu đổi `SecurityConfig`.

## Bước 9 — Verify

```powershell
cd source_code\backend
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.11"
mvn -B -q compile

cd ..\frontend
npm run build
```

Chưa có test tự động → nêu rõ cho user bước thử tay: chạy backend (skill `run-dev`), mở Swagger `http://localhost:3001/swagger-ui.html` → **Authorize** bằng token lấy từ `POST /api/auth/login` (`user.token`) → gọi endpoint với dữ liệu mẫu → mong đợi mã HTTP + body. Thử cả trường hợp sai quyền (token role khác → 403, `userId` người khác → 403).

## Checklist trước khi báo xong

- [ ] Entity/repo/Sdi/Sdo/service/controller đúng package và hậu tố tên.
- [ ] Controller có comment `// METHOD /api/...` + `@Operation`; `userId` qua `CurrentUser`.
- [ ] Service `@Transactional`, kiểm BR + sở hữu, lỗi qua `BusinessException` (key `error`), sai PIN/OTP → 400.
- [ ] Thao tác ghế/ví/thanh toán có khoá đúng cách.
- [ ] `SecurityConfig` đúng quyền (đã kiểm path rơi vào nhóm nào).
- [ ] Frontend gọi qua `services/app` → `@/domains/pam/<domain>`, path không chứa `/api`, không hard-code host.
- [ ] Lỗi hiện `err.response?.data?.error`, `loading` tắt trong `finally`.
- [ ] `TKCT.md` đã cập nhật.
- [ ] `mvn -B -q compile` + `npm run build` sạch (nói rõ: compile ≠ test).
- [ ] Đã ghi entry vào `.claude/memory/memory.md`.

## Kiểm tra tổng thể

Gọi agent `api-route-keeper` để soát toàn bộ: endpoint trùng, lời gọi FE không khớp, sai quyền `SecurityConfig`, thiếu `assertSelf`, URL hard-code, path lặp `/api`.
