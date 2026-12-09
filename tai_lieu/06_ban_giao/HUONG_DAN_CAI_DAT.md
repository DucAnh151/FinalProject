# Hướng dẫn cài đặt & chạy (Windows)

## 1. Yêu cầu

| Phần mềm | Phiên bản | Kiểm tra |
|---|---|---|
| JDK | **21** | `& "C:\Program Files\Java\jdk-21.0.11\bin\java" -version` |
| Maven | 3.9+ | `mvn -v` (dòng “Java version” phải là 21) |
| Node.js | ≥ 18 LTS | `node -v` |
| PostgreSQL | 14+ | DB `pam_travel` |

Nếu `JAVA_HOME` của máy đang trỏ JDK 17, Maven sẽ báo `release version 21 not supported`. Đặt cho phiên PowerShell hiện tại:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.11"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
```

## 2. Cơ sở dữ liệu

Xem [source_code/sql/README.md](../../source_code/sql/README.md). Tóm tắt:

- **DB mới:** chạy `DDL/01 → 02 → 03`, sau đó `DML/01_seed_data.sql` nếu cần dữ liệu demo, rồi `views/*` và `congthuctinhtoan/*`.
- **DB đang dùng:** chỉ chạy `views/*` và `congthuctinhtoan/*`. **Không** chạy `DML` (TRUNCATE toàn bộ).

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
| `DB_HOST` / `DB_PORT` / `DB_NAME` | | localhost / 5432 / pam_travel | |
| `DB_USER` / `DB_PASSWORD` | ✔ | postgres / — | |
| `JWT_SECRET` | ✔ | — | < 32 byte → ứng dụng **không khởi động** |
| `JWT_EXPIRATION_MINUTES` | | 1440 | Hạn token |
| `PORT` | | 3001 | |
| `CORS_ALLOWED_ORIGINS` | | http://localhost:5173 | Nhiều origin cách nhau dấu phẩy |
| `OTP_EXPOSE_IN_RESPONSE` | | true | `false` khi triển khai thật |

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
| `Connection refused` tới PostgreSQL | Sai `DB_HOST/PORT` hoặc PostgreSQL chưa chạy | Kiểm `.env`, dịch vụ `postgresql-x64-*` |
| Frontend báo lỗi CORS | Origin frontend khác `CORS_ALLOWED_ORIGINS` | Thêm origin vào biến |
| Đang dùng thì bị đá về `/login` | Token hết hạn / tài khoản bị khoá | Đăng nhập lại |
| `npm run dev` treo ở dep-scan | Cache `.vite` cũ | Xoá `node_modules\.vite` rồi chạy lại |
