# Coding Style — Quy tắc chung

## Tính bất biến (CRITICAL)

LUÔN tạo object mới, KHÔNG mutate object có sẵn:

```
SAI:   modify(original, field, value)  → đổi original tại chỗ
ĐÚNG:  update(original, field, value)  → trả về bản sao mới đã cập nhật
```

Lý do: dữ liệu bất biến tránh side-effect ẩn, dễ debug, an toàn khi concurrent.

Ngoại lệ hợp lệ: biến tích luỹ cục bộ trong 1 function (vd. mảng `result` được `push` rồi trả về) — không rò rỉ ra ngoài thì không tính là mutate.

## Nguyên tắc cốt lõi

### KISS (Keep It Simple)
- Chọn giải pháp đơn giản nhất mà hoạt động đúng.
- Tránh tối ưu sớm. Code rõ ràng quan trọng hơn code khôn ngoan.

### DRY (Don't Repeat Yourself)
- Trích logic lặp lại thành function/utility dùng chung (backend: service dùng chung trong `pamGeneral/.../core/app/<domain>/service/` hoặc tiện ích `pamGeneral/.../common/util/`; frontend: `source_code/frontend/src/utils/` hoặc `src/composables/` — tạo khi cần).
- Tránh copy-paste rồi mỗi nơi sửa khác nhau.
- Trừu tượng hoá khi có ít nhất 2-3 chỗ thật sự lặp — không phải vì "có thể sẽ cần".

### YAGNI (You Aren't Gonna Need It)
- Không build feature/abstraction cho nhu cầu giả định trong tương lai.
- Bắt đầu đơn giản, refactor khi áp lực thực tế xuất hiện.

## Tổ chức file

NHIỀU FILE NHỎ > VÀI FILE LỚN:
- Cohesion cao, coupling thấp.
- 200-400 dòng/file là vừa, tối đa 800.
- Tách utility ra khỏi module quá lớn.
- Tổ chức theo feature/domain, không theo loại file.

> Lưu ý thực tế: backend đã tách admin theo domain (`AdminTripController`, `AdminUserController`, `AdminFleetController`, `AdminReportController` + service tương ứng) — giữ cách tách này. Frontend thì [AdminView.vue](../../../source_code/frontend/src/views/admin/AdminView.vue) ~2200 dòng, `DriverView.vue`, `LandingView.vue`, `MyTicketsView.vue` đều > 800 dòng: thêm tính năng lớn → tách component con thay vì nối tiếp.

## Xử lý lỗi

LUÔN xử lý lỗi đầy đủ:
- Bắt và xử lý lỗi rõ ràng ở từng layer.
- UI: hiển thị thông báo tiếng Việt dễ hiểu cho user.
- Server: log chi tiết bối cảnh (`log.error("[Module] ...: {}", e.getMessage())`), trả client message chung chung (`GlobalExceptionHandler` trả `"Lỗi server"` cho 500).
- Không bao giờ "nuốt" lỗi im lặng (`catch {}` rỗng). Lỗi nghiệp vụ ở backend → ném `BusinessException`, không trả `null`.

## Validate input

LUÔN validate ở biên hệ thống:
- Validate input từ user trước khi xử lý — kể cả khi UI đã validate (client có thể bị bypass).
- Fail-fast với thông báo rõ ràng: `throw BusinessException.badRequest("...")` (client nhận `{ "error": "..." }`).
- Không tin dữ liệu ngoài (request body, query param, API response, nội dung file).

## Quy ước đặt tên

- Biến/method Java và JS: `camelCase`, tên có nghĩa. Class Java: `PascalCase` theo hậu tố của dự án (`XxxController`, `XxxService(Impl)`, `XxxRepo`, `XxxSdi`, `XxxSdo`, `XxxMapper`).
- Boolean: ưu tiên prefix `is`, `has`, `should`, `can`.
- Component Vue / file `.vue`: `PascalCase`.
- Hằng số: `UPPER_SNAKE_CASE` (`static final` trong Java).
- Composable Vue: tiền tố `use`.
- **Cột/bảng DB: `snake_case`** (`full_name`, `trip_seat_status`) — đây là schema thật, không đổi. Entity JPA dùng field `camelCase` (`fullName`) và map tự động / `@Column(name = ...)`; JSON trả client là `camelCase`. Giữ đúng ranh giới này.

## Code smell cần tránh

### Lồng sâu
Dùng early return thay vì lồng nhiều cấp `if`.

### Magic number
Đặt tên hằng số cho ngưỡng/timing/limit có ý nghĩa — đặc biệt các con số đến từ BR (5 phút lock, 5 ghế, 10%, 60 phút, 20%). Backend: `BusinessRule.java`; frontend: `constants/businessRules.js`. Kèm mã BR trong Javadoc/comment.

### Function quá dài
Tách thành các method nhỏ với 1 trách nhiệm rõ ràng (xem `BookingServiceImpl.validateCreate`, `lockSeats`, `calcTotal`). Controller không chứa nghiệp vụ — mọi logic ở service.

## Checklist trước khi đánh dấu xong

- [ ] Code dễ đọc, đặt tên tốt.
- [ ] Function nhỏ (<50 dòng).
- [ ] File tập trung (<800 dòng).
- [ ] Không lồng quá sâu (>4 cấp).
- [ ] Có xử lý lỗi đầy đủ.
- [ ] Không hard-code giá trị (dùng constant/config/env).
- [ ] Không mutate dữ liệu đầu vào.
- [ ] Comment (nếu có) nêu "tại sao", tham chiếu BR khi là rule nghiệp vụ.
