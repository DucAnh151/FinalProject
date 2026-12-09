# Backend — Pam Travel

Java 21 · Spring Boot 3.4 · Spring Data JPA · Spring Security (JWT) · MariaDB.
Cổng mặc định `3001`, mọi API nằm dưới `/api`.

| Module | Nội dung |
|---|---|
| `pamGeneral` | Entity, repo, service, mapper, security, hằng số BR (`vn.pam.core.app.<domain>`, `vn.pam.common`, `vn.pam.config.security`) |
| `pamApp` | `PamApplication`, controller (`vn.pam.web.controller`), scheduler, `application.yml` |

---

## Cài đặt

### Bước 0 — Yêu cầu

| Phần mềm | Phiên bản | Kiểm tra |
|---|---|---|
| JDK | **21** | `& "C:\Program Files\Java\jdk-21.0.11\bin\java" -version` |
| Maven | 3.9 trở lên | `mvn -v` |
| MariaDB | ≥ 10.6, đã có DB `pam_travel` (utf8mb4) | xem [../sql/README.md](../sql/README.md) |

Nếu `mvn -v` cho thấy **Java version: 17**, hãy trỏ phiên PowerShell hiện tại sang JDK 21 (mỗi lần mở PowerShell mới đều phải chạy lại):

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.11"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
mvn -v      # dòng "Java version" phải là 21
```

Muốn cố định: *System Properties → Environment Variables*, sửa `JAVA_HOME` trỏ sang JDK 21.

### Bước 1 — Tạo file `.env`

Mọi lệnh dưới đây chạy **trong thư mục `source_code\backend`**, vì ứng dụng đọc `.env` ở thư mục hiện tại.

```powershell
cd source_code\backend
copy .env.example .env
notepad .env
```

| Biến | Bắt buộc | Mặc định | Ghi chú |
|---|:-:|---|---|
| `DB_HOST` | | `localhost` | |
| `DB_PORT` | | `3306` | |
| `DB_NAME` | | `pam_travel` | |
| `DB_USER` | | `root` | |
| `DB_PASSWORD` | ✔ | — | Mật khẩu MariaDB |
| `JWT_SECRET` | ✔ | — | **Tối thiểu 32 ký tự**, nếu ngắn hơn ứng dụng không khởi động |
| `JWT_EXPIRATION_MINUTES` | | `1440` | Hạn token (phút) |
| `PORT` | | `3001` | Đổi thì phải sửa cả `VITE_API_BASE_URL` ở frontend |
| `CORS_ALLOWED_ORIGINS` | | `http://localhost:5173` | Địa chỉ frontend; nhiều địa chỉ thì cách nhau bằng dấu phẩy |
| `OTP_EXPOSE_IN_RESPONSE` | | `true` | `true` = trả OTP trong response (dev, chưa có SMS). Khi triển khai thật đặt `false` |

Sinh `JWT_SECRET` ngẫu nhiên (chọn một trong hai cách):

```powershell
node -e "console.log(require('crypto').randomBytes(48).toString('base64'))"
# hoặc
[Convert]::ToBase64String((1..48 | ForEach-Object { Get-Random -Maximum 256 }))
```

`.env` đã có trong `.gitignore`, **không commit**.

### Bước 2 — Build

```powershell
mvn -B -DskipTests package
```

Lần đầu Maven sẽ tải thư viện, mất vài phút. Build xong sẽ có file `pamApp\target\pam-travel.jar`.

Repo có `.mvn/settings.xml` để ép tải từ Maven Central, tránh bị `~/.m2/settings.xml` của máy công ty chuyển hướng sang repo nội bộ.

### Bước 3 — Chạy

```powershell
java -jar pamApp\target\pam-travel.jar
```

Khi log in ra `Started PamApplication in ... seconds` là backend đã sẵn sàng. Dừng bằng `Ctrl+C`.

Trong lúc phát triển, có thể chạy không cần đóng gói jar:

```powershell
mvn -B -DskipTests install        # lần đầu, và mỗi khi sửa code trong pamGeneral
mvn -pl pamApp spring-boot:run
```

### Bước 4 — Kiểm tra

| Kiểm tra | Cách làm | Kết quả mong đợi |
|---|---|---|
| Swagger | Mở http://localhost:3001/swagger-ui.html | Thấy danh sách API |
| API công khai + kết nối DB | `curl http://localhost:3001/api/trips/provinces` | Danh sách tỉnh (JSON) |
| Đăng nhập | xem lệnh bên dưới | Có `user.token` |
| API cần đăng nhập | `curl http://localhost:3001/api/bookings/my` (không gửi token) | `401 {"error": ...}` |

```powershell
$body = @{ identifier = "0956789012"; password = "<mật khẩu>" } | ConvertTo-Json
$res  = Invoke-RestMethod -Method Post -Uri http://localhost:3001/api/auth/login -ContentType "application/json" -Body $body
$res.user.token
# Gọi API cần đăng nhập
Invoke-RestMethod -Uri "http://localhost:3001/api/bookings/my?userId=$($res.user.id)" -Headers @{ Authorization = "Bearer $($res.user.token)" }
```

`identifier` nhận số điện thoại hoặc email. Danh sách tài khoản mẫu: [../sql/README.md](../sql/README.md#bước-4--nạp-dữ-liệu-demo-dml).

---

## Job nền

Hai job tự chạy khi ứng dụng khởi động. Cả hai đều **ghi vào DB**:

| Job | Chu kỳ | Việc |
|---|---|---|
| `SeatUnlockerScheduler` | 60 giây | Huỷ booking `PENDING` đã quá hạn giữ ghế, trả ghế về `AVAILABLE` (BR-01) |
| `TripCloserScheduler` | 5 phút | Đóng bán chuyến khởi hành trong vòng 60 phút tới (BR-06) |

## Lỗi thường gặp

| Hiện tượng | Nguyên nhân | Cách xử lý |
|---|---|---|
| `release version 21 not supported` | Maven đang dùng JDK 17 | Đặt lại `JAVA_HOME` như Bước 0 |
| Maven tải thư viện bị lỗi 401 / timeout | Chạy lệnh ở ngoài thư mục `backend` nên không ăn `.mvn/settings.xml` | `cd source_code\backend` rồi chạy lại |
| Báo lỗi JWT secret khi khởi động | `JWT_SECRET` trống hoặc ngắn hơn 32 ký tự | Sinh lại theo Bước 1 |
| `Communications link failure` / `Connection refused` | MariaDB chưa chạy hoặc sai `DB_HOST`/`DB_PORT` | Khởi động dịch vụ `MariaDB` (services.msc), kiểm tra `.env` (cổng mặc định `3306`) |
| `Access denied for user 'root'@'localhost'` | Sai `DB_USER` / `DB_PASSWORD` | Kiểm tra `.env` |
| `Unknown database 'pam_travel'` | Chưa tạo DB | Tạo DB `pam_travel` (`utf8mb4`), rồi chạy `../sql/DDL` |
| `Table 'pam_travel.xxx' doesn't exist` / `Unknown column ...` | DB chưa có bảng / chưa chạy file DDL mới | Chạy `../sql/DDL` |
| `Port 3001 was already in use` | Backend cũ vẫn đang chạy | `Get-NetTCPConnection -LocalPort 3001` để tìm PID, rồi `Stop-Process -Id <PID>` |
| Frontend báo lỗi CORS | Địa chỉ frontend không có trong `CORS_ALLOWED_ORIGINS` | Thêm địa chỉ đó vào `.env` rồi khởi động lại |

Kiến trúc: [tai_lieu/00_dau_vao/kien_truc/KIEN_TRUC_BACKEND.md](../../tai_lieu/00_dau_vao/kien_truc/KIEN_TRUC_BACKEND.md) ·
Danh sách API: [tai_lieu/04_thiet_ke/TKCT.md](../../tai_lieu/04_thiet_ke/TKCT.md).
