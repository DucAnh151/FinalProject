---
name: run-dev
description: Khởi động backend Spring Boot (JDK 21 + Maven) và frontend Vite của Pam Travel trên Windows, xử lý lỗi thường gặp khi cài lần đầu hoặc sau khi pull code. Dùng khi user muốn "chạy dev", "lên local", "khởi động server", "chạy web", "build backend".
---

# Chạy Pam Travel ở local (Windows)

Dự án cần **2 process song song** — backend (cổng 3001) và frontend (cổng 5173). Thiếu backend thì UI load được nhưng mọi API lỗi `ERR_CONNECTION_REFUSED`.

Hướng dẫn đầy đủ cho người dùng cuối: [tai_lieu/06_ban_giao/HUONG_DAN_CAI_DAT.md](../../../tai_lieu/06_ban_giao/HUONG_DAN_CAI_DAT.md). Lệnh dưới đây viết cho **PowerShell**.

## Yêu cầu

| Phần mềm | Phiên bản | Kiểm tra |
|---|---|---|
| JDK | **21** (`C:\Program Files\Java\jdk-21.0.11`) | `& "C:\Program Files\Java\jdk-21.0.11\bin\java" -version` |
| Maven | 3.9+ | `mvn -v` — dòng "Java version" phải là 21 |
| Node.js | ≥ 18 LTS | `node -v` |
| MariaDB | ≥ 10.6, DB `pam_travel` (utf8mb4) đã có bảng, cổng 3306 | user tự tạo theo `source_code/sql/README.md` |

Máy mặc định `JAVA_HOME` là **JDK 17** → mỗi phiên PowerShell mới phải đặt lại:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.11"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
```

## Chuẩn bị lần đầu

```powershell
# 1. Backend: tạo .env (USER tự điền giá trị — agent không đọc/ghi nội dung .env)
cd source_code\backend
copy .env.example .env
#    DB_HOST, DB_PORT, DB_NAME=pam_travel, DB_USER, DB_PASSWORD,
#    JWT_SECRET (>= 32 ký tự), JWT_EXPIRATION_MINUTES, PORT=3001,
#    CORS_ALLOWED_ORIGINS=http://localhost:5173, OTP_EXPOSE_IN_RESPONSE=true (dev),
#    COOKIE_SECURE (true; false nếu dev qua http không phải localhost), UPLOAD_DIR=./uploads

# 2. Frontend: tạo .env + cài dependency
cd ..\frontend
copy .env.example .env          # VITE_API_BASE_URL=http://localhost:3001/api
npm ci
```

Database: DB mới → user chạy `DDL/01 → 02 → 03` (+ `DML/01_seed_data.sql` nếu cần dữ liệu demo), rồi `views/*`, `congthuctinhtoan/*`. **Agent không chạy** các file này.

## Chạy hàng ngày

**Terminal 1 — backend** (trong `source_code\backend`, vì app đọc `.env` ở thư mục hiện tại và `.mvn/` ép Maven Central):

```powershell
cd source_code\backend
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.11"
mvn -B -DskipTests package
java -jar pamApp\target\pam-travel.jar
```

Chờ log `Started PamApplication` + `Tomcat started on port 3001`. Kiểm tra: mở `http://localhost:3001/swagger-ui.html`.

Khi đang phát triển, không muốn đóng gói jar mỗi lần:

```powershell
mvn -B -DskipTests install          # 1 lần, và mỗi khi sửa code trong pamGeneral
mvn -pl pamApp spring-boot:run
```

Không có hot-reload (chưa có `spring-boot-devtools`) — sửa Java xong phải build + chạy lại.

**Terminal 2 — frontend:**

```powershell
cd source_code\frontend
npm run dev
```

Vite in URL local (mặc định `http://localhost:5173`).

## Agent được tự chạy gì

- `mvn -B -q compile` / `mvn -B -DskipTests package` trong `source_code/backend` (kiểm compile).
- `npm run build` / `npm run dev` trong `source_code/frontend`.
- Không tự khởi động backend nối DB thật nếu user không yêu cầu; **không** chạy `mariadb`/`mysql`/`psql`/file SQL.

## Sau khi pull / đổi nhánh

```powershell
cd source_code\frontend; npm ci                    # nếu package.json / package-lock.json đổi
cd ..\backend; mvn -B -DskipTests package          # luôn build lại backend
```

Có file mới trong `source_code/sql/DDL/` (dạng `NN_YYYY-MM-DD_*.sql`) mà DB local chưa chạy → **nhắc user tự chạy** trước khi start backend; nếu không query sẽ lỗi `Unknown column ...` (`ddl-auto: none`, Hibernate không tự sửa bảng).

## Khi nghi cache Vite hỏng

```powershell
Remove-Item -Recurse -Force source_code\frontend\node_modules\.vite
cd source_code\frontend; npx vite --force
```

## Lỗi hay gặp

| Lỗi | Nguyên nhân | Hướng xử lý |
|---|---|---|
| `release version 21 not supported` / `invalid target release: 21` | Maven chạy bằng JDK 17 | Đặt `JAVA_HOME` JDK 21 như trên |
| Maven tải từ repo nội bộ công ty, lỗi 401/timeout | `~/.m2/settings.xml` có mirror | Chạy lệnh **trong** `source_code\backend` để `.mvn/maven.config` có hiệu lực |
| `JWT_SECRET chưa cấu hình hoặc ngắn hơn 32 ký tự` | `.env` thiếu / sai chỗ / secret ngắn | User kiểm `source_code\backend\.env`; chạy `java -jar` từ đúng thư mục đó |
| `Communications link failure` / `Connection refused` | MariaDB chưa chạy hoặc `DB_HOST`/`DB_PORT` sai | Khởi động dịch vụ `MariaDB` (services.msc); user kiểm `.env` (cổng mặc định 3306) |
| `Access denied for user` | `DB_USER`/`DB_PASSWORD` sai | User kiểm `.env` (mặc định `root`) |
| `Unknown database 'pam_travel'` | Chưa tạo DB | User tạo DB `pam_travel` (utf8mb4) rồi chạy `source_code/sql` |
| `Port 3001 was already in use` | Backend đã chạy ở terminal khác | Tắt process cũ, hoặc đổi `PORT` **và** `VITE_API_BASE_URL` |
| `Unknown column ...` khi gọi API | DB chưa chạy file DDL mới | User chạy file SQL tương ứng trong `source_code/sql/DDL` |
| UI load được nhưng mọi API lỗi | Backend chưa chạy, hoặc `VITE_API_BASE_URL` sai | Chạy backend; kiểm `source_code\frontend\.env`; đổi `.env` của Vite **phải restart** dev server |
| Lỗi CORS trên trình duyệt | Origin frontend khác `CORS_ALLOWED_ORIGINS` (hoặc backend chưa chạy) | Thêm origin vào biến, restart backend |
| Network tab thấy `/api/api/...` | Path trong `services/app/*.js` có thêm `/api` | Bỏ `/api` — baseURL đã chứa sẵn |
| Đang dùng thì bị đá về `/login` | Cookie phiên hết hạn (`JWT_EXPIRATION_MINUTES`) / đã đăng xuất / đổi mật khẩu / tài khoản bị khoá / API trả 401 | Đăng nhập lại; nếu vừa sửa backend, kiểm không trả 401 cho sai PIN/OTP |
| 403 "Bạn không có quyền truy cập dữ liệu của người khác" | `userId` gửi lên khác người trong token | Frontend phải gửi `auth.user.id` |
| Vite treo / "Failed to scan for dependencies" | Import thừa, sai alias `@/`, cache cũ | Skill `fix-vite-deps`, hoặc agent `vite-build-doctor` |
| Đăng nhập xong vẫn bị đá về `/login`, cookie không lưu | `COOKIE_SECURE=true` nhưng truy cập http không phải `localhost`, hoặc frontend/backend khác host (`SameSite=Strict`) | Đặt `COOKIE_SECURE=false` trong `.env`, restart; dùng cùng host `localhost` |

## Lưu ý Windows

- Môi trường agent có cả Git Bash và PowerShell; đưa cho user lệnh **PowerShell**. Trong Git Bash, đường dẫn dùng `/` và `export JAVA_HOME="/c/Program Files/Java/jdk-21.0.11"`.
- Đường dẫn JDK có khoảng trắng → luôn bọc nháy.

## KHÔNG tự chạy

`mariadb`/`mysql`, `psql`, file `.sql` trong `source_code/sql/` (đặc biệt `DML/01_seed_data.sql` — TRUNCATE toàn bộ), đổi `ddl-auto`. DB là dữ liệu thật của user → sinh SQL và nhắc user tự chạy (skill `db-change`).
