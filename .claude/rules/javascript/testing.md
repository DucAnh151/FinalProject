---
paths:
  - "source_code/frontend/**/*.js"
  - "source_code/frontend/**/*.mjs"
  - "source_code/frontend/**/*.vue"
---
# JavaScript / Vue — Testing (chỉ frontend)

> Mở rộng từ [common/testing.md](../common/testing.md). Test backend (JUnit) xem file đó.

## Trạng thái hiện tại (đọc trước)

Frontend **chưa có hạ tầng test**: không `test` script, không test runner, không file test. Vì vậy:

- **Không** báo "đã test" khi chỉ đọc code hoặc chỉ `npm run build` sạch. Nói rõ là **review tĩnh + build**.
- **Không** tự dựng hạ tầng test chỉ vì sửa 1 feature — hỏi user trước (cài devDependency, thêm script, thêm config là thay đổi ngoài phạm vi task).
- Test **không chặn merge**. Gate chất lượng dựa vào review tĩnh đối sánh BR/SRS + kiểm thử thủ công theo `tai_lieu/05_kiem_thu/KE_HOACH_KIEM_THU.md`.

Cách verify thực tế:
- `npm run build` trong `source_code/frontend` (compile sạch), hoặc `npm run dev` rồi **nhờ user bấm thử** trên UI với backend đang chạy.
- Nêu rõ tài khoản role nào, URL nào, thao tác gì, kết quả mong đợi.

## Khi user yêu cầu thêm test

Stack đề xuất (khớp Vite đã có):

```powershell
cd source_code\frontend
npm i -D vitest @vue/test-utils jsdom
# package.json → "scripts": { "test": "vitest" }
```

Alias `@` cần khai báo cho Vitest (dùng chung `vite.config.js` là đủ nếu không tách config).

Ưu tiên viết test cho, theo thứ tự giá trị:
1. **Hàm thuần** — ước tính hoàn tiền theo `REFUND_RATE`, format tiền/ngày, giới hạn ghế `MAX_SEATS_PER_BOOKING`.
2. **Store** — `useAuthStore.setUser`/`restore` (user trong bộ nhớ, không token); `useBookingStore` lưu/khôi phục `localStorage`.
3. **Router guard** — `routerGuards.js` với `requiresAuth` / `role` / `disallowRoles` (BR-13).
4. **View có timer/polling** — `SeatMapView`, `BookingView`: kiểm cleanup khi unmount.

## Cấu trúc test (AAA)

```js
import { describe, it, expect } from 'vitest'
import { REFUND_RATE } from '@/constants/businessRules'

describe('ước tính hoàn tiền (BR-04)', () => {
  it('hoàn 90% và làm tròn xuống như backend', () => {
    // Arrange
    const total = 333_333

    // Act
    const refund = Math.floor(total * REFUND_RATE)

    // Assert
    expect(refund).toBe(299_999)
  })
})
```

## Đặt tên test

Mô tả hành vi + mã BR khi có:

```js
it('không cho chọn ghế thứ 6 (BR-02)', () => {})
it('chuyển ADMIN về /admin khi vào /search (BR-13)', () => {})
it('dừng polling sơ đồ ghế khi rời trang', () => {})
```

Tránh `test1`, `should work`, `ok case`.

## Test component Vue

```js
import { mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { describe, it, expect, beforeEach } from 'vitest'
import UserHeader from '@/components/GlobalHeader/UserHeader.vue'

describe('UserHeader', () => {
  beforeEach(() => setActivePinia(createPinia()))

  it('hiện avatar cho mọi vai trò (BR-18)', () => {
    const wrapper = mount(UserHeader, { global: { stubs: ['router-link'] } })
    expect(wrapper.exists()).toBe(true)
  })
})
```

Component dùng store → `setActivePinia(createPinia())` trong `beforeEach`, nếu không sẽ lỗi "no active Pinia".

## Mock API

Mock ở tầng domain/service, không mock axios toàn cục:

```js
import { vi } from 'vitest'
vi.mock('@/domains/pam/trip', () => ({
  searchTrips: vi.fn().mockResolvedValue({ data: { trips: [] } }),
}))
```

## Tuyệt đối không

- **Không** chạy test (kể cả E2E) ghi vào DB `pam_travel` thật của user. Cần backend thật → database riêng, user tự tạo.
- **Không** sửa test cho pass khi implementation sai — sửa implementation.
- **Không** để test phụ thuộc thứ tự chạy hoặc dữ liệu seed sẵn có.
