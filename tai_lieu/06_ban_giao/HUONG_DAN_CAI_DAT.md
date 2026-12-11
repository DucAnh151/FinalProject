# Hướng dẫn cài đặt & chạy (Windows)

## 1. Yêu cầu

| Phần mềm | Phiên bản | Kiểm tra |
|---|---|---|
| JDK | **21** | `& "C:\Program Files\Java\jdk-21.0.11\bin\java" -version` |
| Maven | 3.9+ | `mvn -v` (dòng “Java version” phải là 21) |
| Node.js | ≥ 18 LTS | `node -v` |
| MariaDB | 10.6+ | DB `pam_travel` (`utf8mb4`), cổng 3306 — `mariadb --version` |

Nếu `JAVA_HOME` của máy đang trỏ JDK 17, Maven sẽ báo `release version 21 not supported`. Đặt cho phiên PowerShell hiện tại:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.11"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
```

## 2. Cơ sở dữ liệu

Xem [source_code/sql/README.md](../../source_code/sql/README.md). Tóm tắt:

- Các lệnh dưới chạy trong thư mục `source_code\sql`.
- **DB mới:** tạo DB `CREATE DATABASE pam_travel CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;`, chạy `DDL/01 → 02 → 03 → 04 → 05 → 06 → 07 → 08` **theo đúng thứ tự** (05–07 là PYC-01: khoá tạm + OTP hash + cookie, lịch chạy + thông báo, khiếu nại + Quy định; 08 là PYC-02: hành khách NULL, UNIQUE ghế/vé, index, CHECK — đọc các SELECT kiểm dữ liệu ở đầu file trước; tất cả idempotent),
  sau đó `DML/01_seed_data.sql` nếu cần dữ liệu demo, rồi `views/*` và `congthuctinhtoan/*`.
- **Chuyển dữ liệu cũ từ PostgreSQL:** chạy `DML/02_chuyen_du_lieu_tu_postgres.ps1` (đọc DB cũ bằng `pg_dump`, chỉ đọc) → sinh
  `DML/pam_travel_du_lieu_cu.mariadb.sql` (giờ UTC, TRUNCATE + INSERT), chạy file này **thay cho** `DML/01_seed_data.sql`.
- **DB đang dùng (đã có dữ liệu):** sao lưu, rồi chạy **các file DDL còn thiếu** theo thứ tự (`05 → 06 → 07 → 08`; chạy lại file đã chạy cũng an toàn) **trước khi** chạy backend bản mới — thiếu cột/bảng thì backend lỗi khi truy vấn. Sau đó `views/*` và `congthuctinhtoan/*`. **Không** chạy `DML` (TRUNCATE toàn bộ).
- Cách chạy file: HeidiSQL (cài kèm MariaDB trên Windows) / DataGrip, hoặc MariaDB client. PowerShell không hỗ trợ `<` (và pipe `Get-Content | mariadb` của PowerShell 5.1 làm hỏng tiếng Việt), dùng:
  ```powershell
  cmd /c "mariadb -u root -p --default-character-set=utf8mb4 pam_travel < DDL\01_create_tables.sql"
  # hoặc (giống source_code/sql/README.md)
  mariadb -u root -p --default-character-set=utf8mb4 pam_travel -e "source DDL/01_create_tables.sql"
  ```
- Sao lưu trước khi chạy file có TRUNCATE / đổi schema: `mariadb-dump -u root -p --result-file=backup.sql pam_travel`.

## 3. Backend — `source_code/backend`

```powershell
cd source_code\backend
copy .env.example .env
notepad .env        # điền DB_PASSWORD, JWT_SECRET (≥ 32 ký tự)
mvn -B -DskipTests package
java -jar pamApp\target\pam-travel.jar
```

- Sinh `JWT_SECRET`: `node -e "console.log(require('crypto').randomBytes(48).toString('base64'))"`.
- Chạy từ thư mục `source_code\backend` (ứng dụng đọc `.env` ở thư mục hiện tại).
- Chạy khi đang phát triển (không đóng gói jar): `mvn -B -DskipTests install` một lần, sau đó `mvn -pl pamApp spring-boot:run`
  (chạy lại `install` mỗi khi sửa code trong `pamGeneral`).
- Kiểm tra: `http://localhost:3001/swagger-ui.html`.

| Biến | Bắt buộc | Mặc định | Ý nghĩa |
|---|:-:|---|---|
| `DB_HOST` / `DB_PORT` / `DB_NAME` | | localhost / 3306 / pam_travel | |
| `DB_USER` / `DB_PASSWORD` | ✔ | root / — | |
| `JWT_SECRET` | ✔ | — | < 32 byte → ứng dụng **không khởi động** |
| `JWT_EXPIRATION_MINUTES` | | 1440 | Hạn JWT trong cookie phiên |
| `PORT` | | 3001 | |
| `CORS_ALLOWED_ORIGINS` | | http://localhost:5173 | Nhiều origin cách nhau dấu phẩy |
| `PAYMENT_SIMULATED_ENABLED` | | true | `true`: cho dùng 3 cổng thanh toán giả lập `VNPAY/MOMO/CARD` (không thu tiền thật, chỉ demo — PYC-02 D-5). **Production phải `false`** cho tới khi có cổng thật |
| `OTP_EXPOSE_IN_RESPONSE` | | true | `true`: trả OTP trong response (chỉ dev, vì chưa có kênh gửi SMS/email). **Production phải `false`** — khi đó thanh toán ví / nạp ví / quên mật khẩu chưa dùng được vì người dùng không nhận được mã (chờ quyết định kênh gửi) |
| `COOKIE_SECURE` | | true | Cờ `Secure` của cookie phiên `pam_token`. Trình duyệt chấp nhận cookie `Secure` trên `http://localhost`; **dev truy cập qua `http` bằng IP / tên máy khác `localhost` thì đặt `false`**. Production (https) giữ `true` |
| `UPLOAD_DIR` | | ./uploads | Thư mục lưu ảnh upload (avatar, khiếu nại, ...; tương đối tính từ thư mục chạy lệnh `java -jar`, tức `source_code/backend`). Backend tự tạo; phải ghi được. **DB chỉ lưu đường dẫn → phải sao lưu thư mục này cùng DB**, mất thư mục = mất ảnh |

## 4. Frontend — `source_code/frontend`

```powershell
cd source_code\frontend
copy .env.example .env    # VITE_API_BASE_URL=http://localhost:3001/api
npm ci
npm run dev               # http://localhost:5173
npm run build             # bản production → dist/
```

## 5. Lỗi thường gặp

| Hiện tượng | Nguyên nhân | Cách xử lý |
|---|---|---|
| `release version 21 not supported` | Maven chạy bằng JDK 17 | Đặt `JAVA_HOME` như mục 1 |
| Maven tải thư viện từ repo nội bộ công ty, lỗi 401/timeout | `~/.m2/settings.xml` có mirror | Repo đã ép `.mvn/settings.xml` (Maven Central) — chạy lệnh trong `source_code\backend` |
| Khởi động báo lỗi JWT secret | `JWT_SECRET` trống / ngắn | Sinh lại ≥ 32 ký tự |
| `Communications link failure` / `Connection refused` | Sai `DB_HOST/PORT` hoặc MariaDB chưa chạy | Kiểm `.env`, dịch vụ `MariaDB` (services.msc) |
| `Access denied for user` | Sai `DB_USER` / `DB_PASSWORD` | Kiểm `.env` |
| `Unknown database 'pam_travel'` | Chưa tạo DB | Tạo DB `utf8mb4` như mục 2 rồi chạy DDL |
| Frontend báo lỗi CORS | Origin frontend khác `CORS_ALLOWED_ORIGINS` | Thêm origin vào biến |
| Đăng nhập xong vẫn bị đá về `/login`, cookie không được lưu | `COOKIE_SECURE=true` nhưng truy cập qua `http` không phải `localhost`; hoặc frontend/backend khác host (cookie `SameSite=Strict`) | Đặt `COOKIE_SECURE=false` trong `.env` backend, restart; dùng cùng host (`localhost`) cho cả hai |
| Đang dùng thì bị đá về `/login` | Phiên hết hạn / đã đăng xuất từ nơi khác / đổi mật khẩu / tài khoản bị khoá | Đăng nhập lại |
| Báo "Tài khoản tạm khóa do nhập sai quá 5 lần" (429) | Sai mật khẩu/PIN 5 lần (BR-19) | Chờ 15 phút hoặc ADMIN mở khoá ở tab Người dùng |
| Backend lỗi `Unknown column ...` / `Table ... doesn't exist` | Chưa chạy `DDL/05 → 08` | Chạy DDL còn thiếu theo mục 2 |
| Ảnh không hiện sau khi chuyển máy | Thiếu thư mục `UPLOAD_DIR` cũ | Chép lại thư mục `uploads/` cùng bản sao lưu DB |
| `npm run dev` treo ở dep-scan | Cache `.vite` cũ | Xoá `node_modules\.vite` rồi chạy lại |
