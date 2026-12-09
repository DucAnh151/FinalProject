---
paths:
  - "source_code/frontend/**/*.js"
  - "source_code/frontend/**/*.mjs"
  - "source_code/frontend/**/*.vue"
---
# JavaScript / Vue — Coding Style (chỉ frontend)

> Mở rộng từ [common/coding-style.md](../common/coding-style.md). Từ khi backend chuyển sang Java, JavaScript **chỉ còn ở `source_code/frontend`** — backend xem [java-spring-style.md](../java-spring-style.md). Dự án **không dùng TypeScript** — đừng thêm type annotation, `.ts`, hay `lang="ts"`.

## Không có type checker → hợp đồng phải rõ bằng cách khác

Vì không có TS, mô tả input/output bằng **tên tham số rõ ràng** và **JSDoc cho function dùng chung**:

```js
/**
 * Ước tính tiền hoàn khi hủy vé (BR-04: hoàn 90%, làm tròn xuống như backend).
 * @param {number} totalAmount - tổng tiền vé đã thanh toán (VNĐ)
 * @returns {number}
 */
export function estimateRefund(totalAmount) {
  return Math.floor(totalAmount * REFUND_RATE)
}
```

Chỉ JSDoc cho **hàm dùng chung** (`services/app/*`, `utils/`, composable). View và component không cần. Số tiền thật luôn lấy từ response backend — UI chỉ ước tính để hiển thị.

## Destructuring + giá trị mặc định

```js
const { id } = useRoute().params
const { page = 1, limit = 20 } = filters.value
```

## Optional chaining & nullish coalescing

Dùng `?.` và `??` thay cho chuỗi `&&` dài:

```js
// SAI
const name = user && user.profile && user.profile.fullName ? user.profile.fullName : 'Khách'

// ĐÚNG
const name = user?.profile?.fullName ?? 'Khách'
```

Lưu ý `??` khác `||`: `0 || 10` → `10`, `0 ?? 10` → `0`. Với số (số dư ví, số ghế) dùng `??`.

## Bất biến

```js
// SAI — mutate tham số
function updateUser(user, name) {
  user.fullName = name
  return user
}

// ĐÚNG
function updateUser(user, name) {
  return { ...user, fullName: name }
}
```

Mảng: `[...arr, item]`, `arr.filter(...)`, `arr.map(...)` thay vì `push`/`splice` trên dữ liệu đến từ props/store.

## async/await

- Luôn `async/await`, không `.then()` chuỗi, không callback.
- Các lời gọi độc lập → `Promise.all` (xem `LandingView`):
  ```js
  const [routes, operators, banners] = await Promise.all([
    landingApi.getPopularRoutes(),
    landingApi.getFeaturedOperators(),
    landingApi.getBanners(),
  ])
  ```
- Mọi `await` có thể throw phải nằm trong `try/catch` ở biên (action store, hàm load của view).
- **Không dùng top-level `await`** trong module — đã từng gây lỗi ở `LandingView` (git `d3c7029`); gói vào function và gọi trong `onMounted`.

## Số và tiền

- Tiền là **số nguyên VNĐ** do backend tính (giá VIP BR-08, hoàn tiền BR-04). UI không tự tính lại số tiền để gửi lên server.
- Nếu UI cần ước tính để hiển thị → dùng hằng số trong `@/constants/businessRules` và làm tròn giống backend (`Math.floor` cho hoàn tiền).
- Query param/route param luôn là string → `Number(value)` trước khi so sánh.

## Xử lý lỗi

```js
try {
  await bookingApi.cancelBooking(id, { userId: auth.user.id })
} catch (err) {
  error.value = err.response?.data?.error || 'Không thể hủy vé, vui lòng thử lại'
} finally {
  loading.value = false
}
```

- Không `catch {}` rỗng (ngoại lệ có chủ đích: polling giữ dữ liệu cũ, ghi chú lý do).
- `finally` để tắt `loading` — đừng để spinner treo khi lỗi.
- Chuỗi fallback lấy từ `locales/` nếu view đó đã dùng `ui.t` (vd. `ui.t.seatMap.errFail`).

## console

- **Xoá `console.log` debug** trước khi báo xong. `console.error` chỉ khi thật cần, có prefix (`[SeatMap]`).

## Module system

- ESM (`import` / `export`) — `source_code/frontend/package.json` có `"type": "module"`. Không `require`.
- Import qua alias `@/...` (đã cấu hình trong `vite.config.js`).
