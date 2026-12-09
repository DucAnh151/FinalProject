# SQL — Pam Travel

PostgreSQL · database `pam_travel` · schema `public` · 21 bảng.

Backend chạy với `ddl-auto: none`: nó **không** tự tạo hay sửa bảng. Mọi file ở đây do bạn tự chạy.

## Nội dung thư mục

| Thư mục | Nội dung | Chạy lại được? |
|---|---|---|
| `DDL/` | `01_create_tables.sql` (21 bảng) · `02_create_indexes.sql` · `03_foreign_keys.sql` | Có (`IF NOT EXISTS`) |
| `DML/` | `01_seed_data.sql` — dữ liệu demo | Có, nhưng **TRUNCATE toàn bộ 21 bảng** trước khi nạp |
| `views/` | `v_trip_seat_summary`, `v_booking_detail`, `v_revenue_by_day`, `v_operator_rating` | Có (`CREATE OR REPLACE`) |
| `congthuctinhtoan/` | `fn_trip_price`, `fn_booking_total` (BR-08) · `fn_refund_amount`, `fn_cancel_fee` (BR-04) · `v_vip_eligibility` (BR-07) | Có (`CREATE OR REPLACE`) |

Backend không phụ thuộc vào `views/` và `congthuctinhtoan/`. Hai thư mục này dùng để tra cứu và đối soát, nên chạy hay không đều được.

---

## Cài đặt

### Bước 0 — Chuẩn bị

- PostgreSQL 14 trở lên đang chạy. Kiểm tra trong `services.msc` (dịch vụ `postgresql-x64-<phiên bản>`).
- Có `psql` trong PATH, hoặc dùng DataGrip / pgAdmin.
  Nếu chưa có `psql` trong PATH: `$env:Path += ";C:\Program Files\PostgreSQL\<phiên bản>\bin"`.
- Mở PowerShell tại thư mục `source_code\sql`.

```powershell
cd source_code\sql
$env:PGCLIENTENCODING = "UTF8"   # để dữ liệu tiếng Việt trong seed không lỗi font
```

### Bước 1 — Backup (bắt buộc nếu DB đã có dữ liệu)

```powershell
pg_dump -U postgres -d pam_travel -F c -f "pam_travel_$(Get-Date -Format yyyyMMdd_HHmm).backup"
```

Khôi phục khi cần: `pg_restore -U postgres -d pam_travel --clean <file>.backup`.

### Bước 2 — Tạo database (chỉ khi chưa có)

```powershell
psql -U postgres -c "CREATE DATABASE pam_travel ENCODING 'UTF8';"
```

### Bước 3 — Tạo bảng (DDL)

Chạy đúng thứ tự:

```powershell
psql -U postgres -d pam_travel -v ON_ERROR_STOP=1 -f DDL/01_create_tables.sql
psql -U postgres -d pam_travel -v ON_ERROR_STOP=1 -f DDL/02_create_indexes.sql
psql -U postgres -d pam_travel -v ON_ERROR_STOP=1 -f DDL/03_foreign_keys.sql
```

Nếu DB đã có bảng sẵn, các lệnh trên bỏ qua phần đã tồn tại. Chúng **không** sửa được cột đã có nhưng sai kiểu.

### Bước 4 — Nạp dữ liệu demo (DML)

> ⚠️ Lệnh này **XOÁ SẠCH** dữ liệu của cả 21 bảng (TRUNCATE … RESTART IDENTITY). Chỉ chạy trên DB mới hoặc DB demo.

```powershell
psql -U postgres -d pam_travel -v ON_ERROR_STOP=1 -f DML/01_seed_data.sql
```

Seed tạo 5 nhà xe, 6 tuyến, chuyến xe, booking mẫu, banner, FAQ và 5 tài khoản:

| Vai trò | SĐT | Email |
|---|---|---|
| ADMIN | 0398514436 | admin@pamtravel.vn |
| ADMIN | 0943560104 | ckadmin@pamtravel.vn |
| DRIVER | 0912345678 | driver1@travel.vn |
| DRIVER | 0923456789 | driver2@travel.vn |
| CUSTOMER | 0956789012 | khach1@gmail.com |

Mật khẩu được lưu dạng bcrypt hash nên không ghi ra đây. Nếu bạn không nhớ mật khẩu, có hai cách:

1. Hỏi người quản lý dự án.
2. Đăng ký tài khoản mới trên web, sau đó đổi vai trò bằng SQL:
   ```sql
   UPDATE users SET role = 'ADMIN' WHERE phone_number = '<SĐT vừa đăng ký>';   -- hoặc 'DRIVER'
   ```

Chuyến trong seed có giờ cố định. Nếu tìm chuyến không ra kết quả, xem các ngày đang có chuyến bằng:
`SELECT DISTINCT DATE(departure_time AT TIME ZONE 'Asia/Ho_Chi_Minh') FROM trips ORDER BY 1;`

### Bước 5 — Views và công thức (tuỳ chọn)

```powershell
Get-ChildItem views\*.sql, congthuctinhtoan\*.sql | Sort-Object FullName | ForEach-Object {
  psql -U postgres -d pam_travel -v ON_ERROR_STOP=1 -f $_.FullName
}
```

### Bước 6 — Kiểm tra

```sql
-- Đủ 21 bảng
SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'public' AND table_type = 'BASE TABLE';

-- Có dữ liệu (sau khi chạy Bước 4)
SELECT (SELECT COUNT(*) FROM users) AS users, (SELECT COUNT(*) FROM trips) AS trips, (SELECT COUNT(*) FROM seats) AS seats;

-- Công thức (sau khi chạy Bước 5)
SELECT fn_booking_total(250000, 2, true);   -- 400000  (BR-08: VIP × 0,8)
SELECT fn_refund_amount(333333);            -- 299999  (BR-04: làm tròn xuống 90 %)
SELECT * FROM v_trip_seat_summary ORDER BY departure_time LIMIT 10;
```

### Dùng DataGrip / pgAdmin thay cho psql

Mở từng file theo đúng thứ tự Bước 3 → 4 → 5 và chạy toàn bộ file (DataGrip: `Ctrl+Shift+F10` → *Run file*). Chọn đúng database `pam_travel`.

---

## Khi cần đổi schema

1. Thêm file mới vào `DDL/` theo mẫu tên `NN_YYYY-MM-DD_<mo-ta>.sql`, viết sao cho chạy lại nhiều lần không lỗi
   (`ADD COLUMN IF NOT EXISTS`, `CREATE INDEX IF NOT EXISTS`, khối `DO $$ … IF NOT EXISTS (SELECT 1 FROM pg_constraint …) … $$`).
2. Sửa entity JPA tương ứng trong `source_code/backend/pamGeneral/src/main/java/vn/pam/core/app/<domain>/entity/`.
3. Nếu đổi công thức nghiệp vụ: sửa **cả** `BusinessRule.java` / service Java **và** file trong `congthuctinhtoan/`.
4. Backup → chạy file mới → khởi động lại backend.

## Lỗi thường gặp

| Hiện tượng | Cách xử lý |
|---|---|
| `psql: command not found` / không nhận lệnh | Thêm `C:\Program Files\PostgreSQL\<phiên bản>\bin` vào PATH |
| `password authentication failed` | Sai mật khẩu user `postgres`. Thêm `-W` để psql hỏi lại, hoặc đặt `$env:PGPASSWORD` cho phiên hiện tại |
| Tiếng Việt bị lỗi font sau khi seed | Thiếu `$env:PGCLIENTENCODING = "UTF8"` lúc chạy. Đặt lại biến rồi chạy lại Bước 4 |
| `relation "..." does not exist` khi chạy DML/views | Chưa chạy đủ DDL. Chạy lại Bước 3 |
| `TRUNCATE` báo lỗi khoá ngoại | Có bảng lạ ngoài 21 bảng tham chiếu tới. Kiểm tra lại trước khi xoá |

## Nguồn gốc

- `DDL/` được sinh từ `prisma/schema.prisma` cũ (bản đã `db pull` từ DB thật) mà không kết nối DB, sau đó thêm `IF NOT EXISTS`.
- `DML/01_seed_data.sql` là `sql/seed_data_optimized.sql` cũ, đã bỏ phần `ALTER/CREATE` (phần này giờ nằm trong DDL).
