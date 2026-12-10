---
name: api-design
description: Pattern thiết kế REST API — đặt tên resource, status code, phân trang, filter, error response, versioning, rate limiting. Dùng khi thiết kế endpoint mới hoặc review API contract đã có.
---

# Pattern thiết kế API

Convention và best practice để xây REST API nhất quán, thân thiện với developer.

## Khi nào dùng

- Thiết kế endpoint mới.
- Review API contract đã có.
- Thêm pagination, filter, sort.
- Thiết kế xử lý lỗi cho API.
- Lên kế hoạch versioning.

## Thiết kế resource

### Cấu trúc URL

```
# Resource là danh từ, số nhiều, chữ thường, kebab-case
GET    /api/v1/users
GET    /api/v1/users/:id
POST   /api/v1/users
PUT    /api/v1/users/:id
PATCH  /api/v1/users/:id
DELETE /api/v1/users/:id

# Sub-resource cho quan hệ
GET    /api/v1/users/:id/orders
POST   /api/v1/users/:id/orders

# Action không thuộc CRUD (dùng động từ tiết chế)
POST   /api/v1/orders/:id/cancel
POST   /api/v1/auth/login
```

### Quy tắc đặt tên

```
# TỐT
/api/v1/team-members          # kebab-case cho resource nhiều từ
/api/v1/orders?status=active  # query param cho filter
/api/v1/users/123/orders      # nested cho quan hệ sở hữu

# XẤU
/api/v1/getUsers              # động từ trong URL
/api/v1/user                  # số ít (phải số nhiều)
/api/v1/team_members          # snake_case trong URL
```

## HTTP Method và Status Code

### Ý nghĩa method

| Method | Idempotent | Safe | Dùng cho |
|--------|-----------|------|----------|
| GET | Có | Có | Lấy resource |
| POST | Không | Không | Tạo resource, trigger action |
| PUT | Có | Không | Thay thế toàn bộ resource |
| PATCH | Không* | Không | Cập nhật một phần |
| DELETE | Có | Không | Xoá |

### Bảng status code

```
# Thành công
200 OK                    — GET, PUT, PATCH (có response body)
201 Created               — POST (kèm header Location)
204 No Content            — DELETE, PUT (không body)

# Lỗi client
400 Bad Request           — Validation fail, JSON sai cú pháp
401 Unauthorized          — Thiếu/sai authentication
403 Forbidden             — Đã auth nhưng không có quyền
404 Not Found             — Resource không tồn tại
409 Conflict              — Trùng, conflict state
422 Unprocessable Entity  — Cú pháp đúng nhưng dữ liệu sai
429 Too Many Requests     — Vượt rate limit

# Lỗi server
500 Internal Server Error — Lỗi không mong muốn (KHÔNG lộ chi tiết)
502 Bad Gateway           — Service upstream lỗi
503 Service Unavailable   — Quá tải tạm thời (kèm Retry-After)
```

### Sai lầm thường gặp

```
# XẤU: 200 cho mọi tình huống
{ "status": 200, "success": false, "error": "Not found" }

# TỐT: dùng status code đúng nghĩa
HTTP/1.1 404 Not Found
{ "error": { "code": "not_found", "message": "User not found" } }
```

## Định dạng response

### Thành công

```json
{
  "data": {
    "id": "abc-123",
    "email": "alice@example.com",
    "name": "Alice"
  }
}
```

### Collection có pagination

```json
{
  "data": [{"id": "abc-123"}, {"id": "def-456"}],
  "meta": {
    "total": 142,
    "page": 1,
    "per_page": 20,
    "total_pages": 8
  },
  "links": {
    "self": "/api/v1/users?page=1",
    "next": "/api/v1/users?page=2"
  }
}
```

### Lỗi

```json
{
  "error": {
    "code": "validation_error",
    "message": "Validate fail",
    "details": [
      {"field": "email", "message": "Email không hợp lệ", "code": "invalid_format"}
    ]
  }
}
```

## Pagination

### Offset-based (đơn giản)

```
GET /api/v1/users?page=2&per_page=20

SELECT * FROM users ORDER BY created_at DESC LIMIT 20 OFFSET 20;
```

**Ưu**: dễ làm, hỗ trợ "nhảy đến trang N".
**Nhược**: chậm khi offset lớn, không ổn định khi có insert đồng thời.

### Cursor-based (mở rộng tốt)

```
GET /api/v1/users?cursor=eyJpZCI6MTIzfQ&limit=20

SELECT * FROM users WHERE id > :cursor_id ORDER BY id ASC LIMIT 21;
```

**Ưu**: hiệu năng nhất quán, ổn định khi có insert.
**Nhược**: không nhảy trang tuỳ ý, cursor opaque.

### Khi nào dùng cái nào

| Tình huống | Loại |
|------------|------|
| Admin dashboard, dataset nhỏ (<10K) | Offset |
| Infinite scroll, feed, dataset lớn | Cursor |
| API public | Cursor (mặc định) + offset (tuỳ chọn) |
| Search result | Offset (user muốn số trang) |

## Filter, Sort, Search

```
# Filter đơn giản
GET /api/v1/orders?status=active&customer_id=abc-123

# Operator (bracket notation)
GET /api/v1/products?price[gte]=10&price[lte]=100
GET /api/v1/orders?created_at[after]=2025-01-01

# Nhiều giá trị (phẩy)
GET /api/v1/products?category=electronics,clothing

# Sort (prefix - cho desc)
GET /api/v1/products?sort=-created_at
GET /api/v1/products?sort=-featured,price

# Search
GET /api/v1/products?q=wireless+headphones

# Sparse fieldset (chỉ lấy field cần)
GET /api/v1/users?fields=id,name,email
```

## Auth

```
# Bearer token
Authorization: Bearer eyJhbGciOiJIUzI1NiIs...

# API key (server-to-server)
X-API-Key: sk_live_abc123
```

## Rate Limiting

```
# Header thành công
X-RateLimit-Limit: 100
X-RateLimit-Remaining: 95
X-RateLimit-Reset: 1640000000

# Khi vượt
HTTP/1.1 429 Too Many Requests
Retry-After: 60
{
  "error": {
    "code": "rate_limit_exceeded",
    "message": "Vượt giới hạn. Thử lại sau 60 giây."
  }
}
```

| Tier | Limit | Window | Use case |
|------|-------|--------|----------|
| Anonymous | 30/min | per IP | Endpoint public |
| Authenticated | 100/min | per user | API thường |
| Premium | 1000/min | per API key | Plan trả phí |
| Internal | 10000/min | per service | Service-to-service |

## Versioning

### URL Path (đề xuất)

```
/api/v1/users
/api/v2/users
```

### Chiến lược

```
1. Bắt đầu với /api/v1/ — chưa cần version cho đến khi thật sự cần.
2. Tối đa 2 version active (current + previous).
3. Lộ trình deprecate:
   - Thông báo trước (6 tháng cho API public)
   - Header Sunset: Sunset: Sat, 01 Jan 2026 00:00:00 GMT
   - Sau ngày sunset: trả 410 Gone
4. Thay đổi không-breaking KHÔNG cần version mới:
   - Thêm field response
   - Thêm query param tuỳ chọn
   - Thêm endpoint mới
5. Thay đổi breaking PHẢI có version mới:
   - Xoá / đổi tên field
   - Đổi type field
   - Đổi cấu trúc URL
   - Đổi cách auth
```

## Mẫu Spring Boot (convention của dự án)

```java
// pamApp/.../web/controller/BookingController.java
// POST /api/bookings
@PostMapping
@Operation(summary = "Giữ ghế 5 phút và tạo đơn PENDING (BR-01, BR-02, BR-03, BR-13)")
public ResponseEntity<CreateBookingSdo> create(@RequestBody CreateBookingSdi sdi) {
    Long userId = currentUser.assertSelf(sdi.userId());
    return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.create(userId, sdi));
}

// pamGeneral/.../booking/service/BookingServiceImpl.validateCreate — validate trong service
// BR-02: tối đa 5 ghế mỗi lần đặt
if (sdi.selectedSeatIds().size() > BusinessRule.MAX_SEATS_PER_BOOKING) {
    throw BusinessException.badRequest("Tối đa 5 ghế mỗi lần đặt");
}
```

Lỗi được `GlobalExceptionHandler` chuyển thành `{ "error": "..." }`; 500 luôn là `"Lỗi server"`.

## ⚠️ Convention thực tế của Pam Travel

Ưu tiên mục này hơn phần "Định dạng response" và "Versioning" ở trên. Hợp đồng API được **giữ nguyên từ bản Express cũ** để frontend không đổi logic — **không** dùng envelope `{ success, data, error, meta }` thống nhất và **không** có versioning `/v1`. Endpoint mới phải khớp cái đang có (danh sách: `tai_lieu/04_thiet_ke/TKCT.md`):

| Việc | Convention dự án |
|---|---|
| Prefix | `/api/<domain>` (admin: `/api/admin/...`) — **không** có `/v1` |
| Lỗi | `{ "error": "<thông báo tiếng Việt>" }` qua `BusinessException` — key là `error`, không phải `message`/`errors` |
| Thành công (ghi) | record `XxxSdo` có `success: true` + dữ liệu, hoặc `SuccessSdo.ok("...")` |
| Thành công (đọc) | record/list domain: `{ total, trips: [...] }`, `{ user: {...} }`, `[...]` |
| Tạo mới | `201` qua `ResponseEntity.status(HttpStatus.CREATED)` |
| Danh sách | admin: `?page=&size=&q=&status=` (page từ 1, size mặc định 20, tối đa 100) → `{ items, total, page, size }` (`PageSdo`, `PageUtil`) |
| Id / tiền | `Long`/`Integer`/`long` trong record — số nguyên VNĐ, không `double` cho tiền |
| Ngày giờ | `Instant` → chuỗi ISO UTC; input ngày `YYYY-MM-DD` theo giờ VN (`DateUtil`) |
| Auth | JWT trong cookie HttpOnly `pam_token` (không header Bearer); quyền theo path ở `SecurityConfig`; API nhận `userId` → `CurrentUser.assertSelf` (khác token → 403) |
| Mã lỗi đặc thù | Sai PIN/OTP/mật khẩu hiện tại → **400** (không 401); ghế bị giữ / trùng SĐT-email → **409**; đang khoá tạm / xin OTP quá sớm → **429** (`tooManyRequests`) |
| Rate limit | Chỉ khoá theo tài khoản (BR-19) và OTP (BR-12); chưa theo IP (nợ L-08 một phần) |
| OpenAPI/Swagger | springdoc tự sinh: `/swagger-ui.html`, `/v3/api-docs` — mỗi handler có `@Operation(summary)` tiếng Việt, mỗi controller có `@Tag` |

Đổi tên field response của endpoint đã có là **breaking change** cho frontend — phải sửa đồng thời `source_code/frontend/src` và nêu rõ cho Leader.

## Checklist trước khi ship endpoint

- [ ] URL theo convention (số nhiều, kebab-case, không động từ — ngoại lệ hành động như `/cancel`, `/complete` đã có sẵn kiểu này).
- [ ] Đúng method HTTP.
- [ ] Đúng status code (không phải 200 cho mọi case).
- [ ] Validate input trong service trước khi xử lý (không chỉ ở UI).
- [ ] Lỗi qua `BusinessException` → key `error` với message tiếng Việt.
- [ ] Có giới hạn/pagination cho endpoint list.
- [ ] `userId` client gửi đã qua `CurrentUser.assertSelf/assertSelfOrAdmin`; bản ghi kiểm thuộc người gọi; role đọc từ DB.
- [ ] Path đã nằm đúng nhóm quyền trong `SecurityConfig` (hoặc đã thêm `requestMatchers`).
- [ ] Response là record `XxxSdo`, không lộ entity / stack trace / lỗi SQL.
- [ ] Đặt tên nhất quán với endpoint cũ; có `@Operation(summary)`.
- [ ] Đã cập nhật `tai_lieu/04_thiet_ke/TKCT.md`.
