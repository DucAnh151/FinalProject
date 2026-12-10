# Kiến trúc tổng thể — Pam Travel

```mermaid
flowchart LR
  U[Trình duyệt] -->|HTTP :5173| FE[source_code/frontend<br/>Vue 3 + Vite]
  FE -->|REST /api/* + cookie phiên HttpOnly| BE[source_code/backend<br/>Spring Boot :3001]
  BE -->|JDBC / JPA| DB[(MariaDB<br/>pam_travel)]
  BE -. "@Scheduled 60s / 5 phút / 00:05" .-> DB
  BE -->|file ảnh| UP[(UPLOAD_DIR<br/>/uploads)]
```

| Tài liệu | Nội dung |
|---|---|
| [KIEN_TRUC_BACKEND.md](KIEN_TRUC_BACKEND.md) | Module Maven, package, layer, bảo mật JWT cookie, khoá tạm, OTP hash, transaction, scheduler, upload |
| [KIEN_TRUC_FRONTEND.md](KIEN_TRUC_FRONTEND.md) | Thư mục `src/`, luồng view → store → service → http, router guard |
| [KIEN_TRUC_CSDL.md](KIEN_TRUC_CSDL.md) | 25 bảng theo nhóm, ràng buộc chống double booking, quy ước SQL |

## Nguyên tắc chung

- **Nguồn chuẩn nghiệp vụ:** [../BRD.md](../BRD.md) §5 (BR-01 … BR-21), [../SRS.md](../SRS.md).
- **Hợp đồng API giữ nguyên bản Express cũ** (đường dẫn, tên field camelCase, `{ error: '...' }` khi lỗi,
  `{ success: true, ... }` khi thành công) để frontend không phải đổi logic. Danh sách: [../../04_thiet_ke/TKCT.md](../../04_thiet_ke/TKCT.md).
- **Giờ Việt Nam:** client gửi ngày `YYYY-MM-DD` theo giờ VN; backend lưu `DATETIME(6)` luôn theo UTC (↔ `Instant`), tính mốc ngày bằng `Asia/Ho_Chi_Minh` (Java) / `CONVERT_TZ(col, '+00:00', '+07:00')` (SQL).
- **DB là dữ liệu thật:** backend `ddl-auto: none`; mọi thay đổi schema là file SQL trong `source_code/sql/DDL` do người dùng tự chạy.
- **Ngôn ngữ:** UI, thông báo lỗi, comment, tài liệu bằng tiếng Việt.
