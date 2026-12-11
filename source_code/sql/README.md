# SQL — Pam Travel

MariaDB ≥ 10.6 · database `pam_travel` · InnoDB · `utf8mb4` · 25 bảng (21 bảng gốc + `otp_codes`, `trip_schedules`, `complaints`, `policies` từ PYC-01 — DDL 05→07).

Backend chạy với `ddl-auto: none`: nó **không** tự tạo hay sửa bảng. Mọi file ở đây do bạn tự chạy.

> Dự án chuyển từ PostgreSQL sang MariaDB ngày 2026-12-09 (QĐ-11). Bản PostgreSQL cũ của các file này vẫn còn trong lịch sử git (commit `b30948f`).

## Nội dung thư mục

| Thư mục | Nội dung | Chạy lại được? |
|---|---|---|
| `DDL/` | `01_create_tables.sql` (21 bảng) · `02_create_indexes.sql` · `03_foreign_keys.sql` · `04_…_cot-anh-mediumtext.sql` · `05_…_pyc01-bao-mat.sql` · `06_…_pyc01-gd2.sql` · `07_…_pyc01-gd3.sql` · `08_…_pyc02-va-loi.sql` | Có (`IF NOT EXISTS`) |
| `DML/` | `01_seed_data.sql`: dữ liệu demo | Có, nhưng **TRUNCATE toàn bộ 21 bảng** trước khi nạp |
| `DML/` | `02_chuyen_du_lieu_tu_postgres.ps1`: sinh file nạp **dữ liệu cũ** từ DB PostgreSQL | Có (chỉ đọc PostgreSQL, sinh file mới) |
| `views/` | `v_trip_seat_summary`, `v_booking_detail`, `v_revenue_by_day`, `v_operator_rating` | Có (`CREATE OR REPLACE`) |
| `congthuctinhtoan/` | `fn_trip_price`, `fn_booking_total` (BR-08) · `fn_refund_amount`, `fn_cancel_fee` (BR-04) · `v_vip_eligibility` (BR-07) | Có (`CREATE OR REPLACE`) |

Backend không phụ thuộc vào `views/` và `congthuctinhtoan/`. Hai thư mục này dùng để tra cứu và đối soát, nên chạy hay không đều được.

### Quy ước thời gian: mọi cột `DATETIME(6)` lưu giờ **UTC**

Cột `DATETIME` của MariaDB không mang múi giờ. Backend ghi và đọc `Instant` theo UTC (`hibernate.jdbc.time_zone: UTC`).

- Xem giờ Việt Nam: `CONVERT_TZ(departure_time, '+00:00', '+07:00')`.
- So sánh với "bây giờ": dùng `UTC_TIMESTAMP()`, **không** dùng `NOW()`. `NOW()` trả giờ của phiên, thường là giờ VN.
- Khi tự `INSERT` hoặc `UPDATE` tay: 08:00 sáng giờ VN thì ghi `'... 01:00:00'`.

---

## Cài đặt

### Bước 0 — Cài và kiểm tra MariaDB

1. Tải bản MSI (LTS, ví dụ 11.4) ở https://mariadb.org/download/.
   - Khi cài, đặt mật khẩu cho user `root` và **ghi nhớ** mật khẩu này.
   - Giữ cổng `3306`.
   - Tick **"Use UTF8 as default server's character set"**.
2. Kiểm tra dịch vụ (PowerShell):
   ```powershell
   Get-Service MariaDB*          # Status phải là Running; nếu Stopped: Start-Service MariaDB
   ```
3. Đưa client `mariadb` vào PATH cho phiên hiện tại. Đổi số phiên bản theo bản bạn đã cài:
   ```powershell
   $env:Path += ";C:\Program Files\MariaDB 11.4\bin"
   mariadb --version
   ```
4. Mở PowerShell tại `source_code\sql` và đặt mật khẩu cho phiên để khỏi phải nhập lại ở mỗi lệnh:
   ```powershell
   cd source_code\sql
   $env:MYSQL_PWD = "<mật khẩu root>"
   ```

> PowerShell không hỗ trợ `mariadb ... < file.sql`. README này dùng lệnh `source` của client: `mariadb ... -e "source <file>"`. Lệnh dừng ngay ở lỗi đầu tiên.

### Bước 1 — Backup (bắt buộc nếu DB MariaDB đã có dữ liệu)

```powershell
mariadb-dump -u root --default-character-set=utf8mb4 --routines pam_travel --result-file="pam_travel_$(Get-Date -Format yyyyMMdd_HHmm).sql"
```

Khôi phục khi cần: `mariadb -u root --default-character-set=utf8mb4 pam_travel -e "source <file>.sql"`.

### Bước 2 — Tạo database (chỉ khi chưa có)

```powershell
mariadb -u root -e "CREATE DATABASE IF NOT EXISTS pam_travel CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
```

### Bước 3 — Tạo bảng (DDL)

Chạy đúng thứ tự:

```powershell
mariadb -u root --default-character-set=utf8mb4 pam_travel -e "source DDL/01_create_tables.sql"
mariadb -u root --default-character-set=utf8mb4 pam_travel -e "source DDL/02_create_indexes.sql"
mariadb -u root --default-character-set=utf8mb4 pam_travel -e "source DDL/03_foreign_keys.sql"
mariadb -u root --default-character-set=utf8mb4 pam_travel -e "source DDL/04_2026-12-09_cot-anh-mediumtext.sql"
mariadb -u root --default-character-set=utf8mb4 pam_travel -e "source DDL/05_2026-12-10_pyc01-bao-mat.sql"
mariadb -u root --default-character-set=utf8mb4 pam_travel -e "source DDL/06_2026-12-10_pyc01-gd2.sql"
mariadb -u root --default-character-set=utf8mb4 pam_travel -e "source DDL/07_2026-12-10_pyc01-gd3.sql"
mariadb -u root --default-character-set=utf8mb4 pam_travel -e "source DDL/08_2026-12-11_pyc02-va-loi.sql"
```

`DDL/04` nới các cột ảnh lên `MEDIUMTEXT`. Nếu bảng tạo bằng `DDL/01` bản mới thì file này không đổi gì, nhưng chạy lại vẫn an toàn.

`DDL/06` (PYC-01 giai đoạn 2) thêm bảng `trip_schedules` (lịch chạy cố định), cột `trips.schedule_id`, `notifications.title/sender_id`, `operators.review_count`, đổi `operators.rating` thành cho phép NULL và tính lại điểm đánh giá từ bảng `reviews`. Chạy **trước** khi khởi động backend bản mới.

`DDL/07` (PYC-01 giai đoạn 3) thêm bảng `complaints` (khiếu nại hoàn tiền, BR-20), bảng `policies` kèm 3 mục Quy định mặc định (`INSERT IGNORE`, không ghi đè khi admin đã sửa) và cho phép `refunds.payment_id` NULL. Chạy **trước** khi khởi động backend bản mới.

`DDL/08` (PYC-02) cho phép `booking_seats.passenger_name/passenger_phone` NULL (đơn lưu ghế ngay khi tạo, khai hành khách sau), thêm UNIQUE `booking_seats(booking_id, seat_id)` và `tickets(booking_seat_id)`, 5 index cho job/danh sách và CHECK cơ bản (số dư ví, tiền ≥ 0, sao 1..5). **Đầu file có các câu SELECT kiểm dữ liệu trùng/vi phạm — chạy kiểm trước** (mong đợi 0 dòng), nếu không UNIQUE/CHECK sẽ báo lỗi. Chạy **trước** khi khởi động backend bản mới.

Nếu DB đã có bảng sẵn, các lệnh trên bỏ qua phần đã tồn tại. Chúng **không** sửa được cột đã có nhưng sai kiểu.

### Bước 4 — Nạp dữ liệu: chọn **một** trong hai cách

#### 4A. Giữ lại dữ liệu cũ từ PostgreSQL

Dùng cách này nếu DB PostgreSQL `pam_travel` cũ vẫn còn và bạn muốn mang toàn bộ dữ liệu sang: user, booking, ví, vé…

Script dưới đây **chỉ đọc** PostgreSQL. Nó dùng `pg_dump` nên cần PostgreSQL vẫn chạy và có `pg_dump` trong PATH.

```powershell
$env:Path += ";C:\Program Files\PostgreSQL\16\bin"     # đổi số theo bản PostgreSQL đã cài
$env:PGPASSWORD = "<mật khẩu postgres>"
Set-ExecutionPolicy -Scope Process Bypass                # cho phép chạy script trong phiên này
.\DML\02_chuyen_du_lieu_tu_postgres.ps1 -PgUser postgres -PgDb pam_travel
```

Script sinh file `DML\pam_travel_du_lieu_cu.mariadb.sql`. File này:

- Giữ nguyên id của mọi bản ghi.
- Đã đổi toàn bộ giờ sang UTC.
- TRUNCATE 21 bảng trước khi nạp.
- Nằm trong `.gitignore`, vì chứa dữ liệu thật.

Nạp vào MariaDB:

```powershell
mariadb -u root --default-character-set=utf8mb4 pam_travel -e "source DML/pam_travel_du_lieu_cu.mariadb.sql"
```

Đăng nhập bằng đúng tài khoản và mật khẩu như trước. `password_hash` dạng bcrypt được copy nguyên văn.

#### 4B. Dữ liệu demo (DB mới)

> ⚠️ Lệnh này **XOÁ SẠCH** dữ liệu của cả 21 bảng (`TRUNCATE`, reset `AUTO_INCREMENT`). Chỉ chạy trên DB mới hoặc DB demo.

```powershell
mariadb -u root --default-character-set=utf8mb4 pam_travel -e "source DML/01_seed_data.sql"
```

Seed tạo 5 nhà xe, 5 tuyến, các chuyến xe, booking mẫu (thuộc khách hàng, ghế/điểm đón-trả/tiền khớp chuyến — PYC-02), banner, FAQ và 7 tài khoản (3 khách dùng chung mật khẩu của khach1):

| Vai trò | SĐT | Email |
|---|---|---|
| ADMIN | 0398514436 | admin@pamtravel.vn |
| ADMIN | 0943560104 | ckadmin@pamtravel.vn |
| DRIVER | 0912345678 | driver1@travel.vn |
| DRIVER | 0923456789 | driver2@travel.vn |
| CUSTOMER | 0956789012 | khach1@gmail.com |
| CUSTOMER | 0967890123 | khach2@gmail.com |
| CUSTOMER (VIP) | 0978901234 | khach3@gmail.com |

Mật khẩu được lưu dạng bcrypt hash nên không ghi ra đây. Nếu bạn không nhớ mật khẩu, có hai cách:

1. Hỏi người quản lý dự án.
2. Đăng ký tài khoản mới trên web, sau đó đổi vai trò bằng SQL:
   ```sql
   UPDATE users SET role = 'ADMIN' WHERE phone_number = '<SĐT vừa đăng ký>';   -- hoặc 'DRIVER'
   ```

Chuyến trong seed được dời theo ngày chạy seed (chuyến 1 và 4 thành chuyến đã chạy, còn lại từ ngày mai trở đi — giờ VN). Ngoài ra `TripGeneratorScheduler` tự sinh chuyến 60 ngày tới từ `trip_schedules`. Nếu tìm chuyến không ra kết quả, xem các ngày đang có chuyến bằng:
`SELECT DISTINCT DATE(CONVERT_TZ(departure_time, '+00:00', '+07:00')) AS ngay FROM trips ORDER BY ngay;`

### Bước 5 — Views và công thức (tuỳ chọn)

```powershell
Get-ChildItem views\*.sql, congthuctinhtoan\*.sql | Sort-Object FullName | ForEach-Object {
  $f = $_.FullName -replace '\\', '/'
  mariadb -u root --default-character-set=utf8mb4 pam_travel -e "source $f"
}
```

### Bước 6 — Kiểm tra

```sql
-- Đủ 21 bảng
SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'pam_travel' AND table_type = 'BASE TABLE';

-- Có dữ liệu (sau Bước 4)
SELECT (SELECT COUNT(*) FROM users) AS users, (SELECT COUNT(*) FROM trips) AS trips, (SELECT COUNT(*) FROM seats) AS seats;

-- Tiếng Việt không lỗi font
SELECT name FROM provinces;

-- Công thức (sau Bước 5)
SELECT fn_booking_total(250000, 2, TRUE);   -- 400000  (BR-08: VIP × 0,8)
SELECT fn_refund_amount(333333);            -- 299999  (BR-04: làm tròn xuống 90 %)
SELECT * FROM v_trip_seat_summary ORDER BY departure_time LIMIT 10;
```

### Dùng DataGrip / HeidiSQL thay cho dòng lệnh

**DataGrip:**

1. `+` → *Data Source* → **MariaDB**.
2. Bấm *Download* nếu driver chưa có.
3. Điền Host `localhost`, Port `3306`, User `root`, Password là mật khẩu root.
4. Để trống Database lúc đầu để tạo DB ở Bước 2. Tạo xong thì chọn `pam_travel`.

**HeidiSQL** cài sẵn cùng MariaDB trên Windows. Dùng *File → Run SQL file…*.

Với cả hai công cụ: mở từng file theo đúng thứ tự Bước 3 → 4 → 5 và chạy **toàn bộ file**. Trong DataGrip là `Ctrl+Shift+F10` → *Run file*, trên database `pam_travel`.

---

## Khi cần đổi schema

1. Thêm file mới vào `DDL/` theo mẫu tên `NN_YYYY-MM-DD_<mo-ta>.sql`. Viết sao cho chạy lại nhiều lần không lỗi, dùng cú pháp MariaDB:
   - `ALTER TABLE t ADD COLUMN IF NOT EXISTS ...`
   - `CREATE INDEX IF NOT EXISTS ...`
   - `ALTER TABLE t ADD CONSTRAINT c FOREIGN KEY IF NOT EXISTS (...) REFERENCES ...`
2. Cột thời gian dùng `DATETIME(6)` và lưu UTC. Mặc định là `DEFAULT (UTC_TIMESTAMP(6))`.
3. Sửa entity JPA tương ứng trong `source_code/backend/pamGeneral/src/main/java/vn/pam/core/app/<domain>/entity/`.
4. Nếu đổi công thức nghiệp vụ: sửa **cả** `BusinessRule.java` / service Java **và** file trong `congthuctinhtoan/`.
5. Backup → chạy file mới → khởi động lại backend.

## Lỗi thường gặp

| Hiện tượng | Cách xử lý |
|---|---|
| `mariadb` không nhận lệnh | Thêm `C:\Program Files\MariaDB <phiên bản>\bin` vào PATH (Bước 0) |
| `Access denied for user 'root'@'localhost'` | Sai mật khẩu. Kiểm tra `$env:MYSQL_PWD`, hoặc thêm `-p` để client hỏi lại |
| `Can't connect to server on 'localhost'` | Dịch vụ MariaDB chưa chạy: `Start-Service MariaDB` |
| `Unknown database 'pam_travel'` | Chưa chạy Bước 2 |
| `Table 'pam_travel.xxx' doesn't exist` khi chạy DML/views | Chưa chạy đủ DDL. Chạy lại Bước 3 |
| Tiếng Việt thành `?` hoặc ký tự lạ | Thiếu `--default-character-set=utf8mb4`, hoặc DB không tạo bằng `utf8mb4`. Tạo lại DB như Bước 2 rồi nạp lại |
| `You have an error in your SQL syntax ... near 'IF NOT EXISTS'` | MariaDB quá cũ, hoặc đang dùng MySQL thay vì MariaDB. Cần MariaDB ≥ 10.6 |
| Script 4A báo `pg_dump lỗi` | PostgreSQL cũ chưa chạy, sai `$env:PGPASSWORD`, hoặc chưa có `pg_dump` trong PATH |
| Giờ chuyến hiển thị lệch 7 tiếng | Dữ liệu nhập tay theo giờ VN thay vì UTC. Xem mục **Quy ước thời gian** |

## Nguồn gốc

- `DDL/` ban đầu sinh từ `prisma/schema.prisma` cũ (bản PostgreSQL), rồi chuyển sang MariaDB ngày 2026-12-09:
  - `SERIAL` → `AUTO_INCREMENT`
  - `JSONB` → `JSON`
  - `TIMESTAMPTZ` → `DATETIME(6)` lưu UTC
- `DML/01_seed_data.sql` là `sql/seed_data_optimized.sql` cũ. Mọi mốc giờ trong file đã đổi từ `+07` sang UTC.
