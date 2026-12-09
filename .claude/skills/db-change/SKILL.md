---
name: db-change
description: Đổi schema PostgreSQL của Pam Travel an toàn — sinh file SQL idempotent mới trong source_code/sql/DDL để user tự chạy, rồi sửa entity JPA tương ứng. Dùng khi task cần thêm bảng/cột/index/constraint, đổi kiểu dữ liệu, hoặc backfill dữ liệu. KHÔNG tự chạy lệnh ghi DB.
---

# Đổi schema database

## ⛔ Nguyên tắc tối cao

Database `pam_travel` chứa **dữ liệu thật của user**. Agent **KHÔNG BAO GIỜ** tự chạy:

- `psql ...`, chạy file `.sql` (kể cả qua DataGrip / IDE / script tạm)
- `DML/01_seed_data.sql` — file này **TRUNCATE toàn bộ dữ liệu**
- bật `spring.jpa.hibernate.ddl-auto: update/create/create-drop` để "Hibernate tự sửa"
- bất kỳ đoạn Java/script nào chạy DDL/DML lên DB thật

Backend chạy với `ddl-auto: none` — Hibernate **không** tạo/sửa bảng. Dự án **không dùng** Flyway/Liquibase/Prisma; schema là các file trong [source_code/sql](../../../source_code/sql/README.md), user tự chạy. Đừng đề xuất thêm công cụ migration khi chưa hỏi user.

Được phép tự chạy (không đụng DB): `mvn -B -q compile` (kiểm entity compile), đọc file, `grep`.

## Quy trình 5 bước

### Bước 1 — Đọc schema hiện tại

Nguồn, theo thứ tự tin cậy:

1. `source_code/sql/DDL/01_create_tables.sql` (bảng), `02_create_indexes.sql` (index/unique), `03_foreign_keys.sql` (khoá ngoại) + mọi file `DDL/NN_YYYY-MM-DD_*.sql` đã thêm sau.
2. Entity JPA: `source_code/backend/pamGeneral/src/main/java/vn/pam/core/app/<domain>/entity/*.java`.
3. Mô tả: `tai_lieu/04_thiet_ke/TKCSDL.md`, `tai_lieu/00_dau_vao/kien_truc/KIEN_TRUC_CSDL.md`.

```bash
grep -n 'CREATE TABLE IF NOT EXISTS "<bảng>"' -A30 source_code/sql/DDL/01_create_tables.sql
grep -rn '"<bảng>"' source_code/sql/DDL/
```

Ghi nhận: tên cột (`snake_case`), kiểu, `NOT NULL`, `DEFAULT`, index/unique, khoá ngoại.

Lưu ý schema này:
- Khoá chính: `SERIAL` (danh mục: `provinces`, `operators`...) hoặc `BIGSERIAL` (giao dịch: `bookings`, `payments`...) — entity tương ứng `Integer`/`Long`. Xem đúng kiểu trước khi thêm FK.
- Cột thời gian là `TIMESTAMPTZ` ↔ `Instant`.
- `vehicle_types.seat_layout_json` là `JSONB` ↔ `@JdbcTypeCode(SqlTypes.JSON)`.
- Trạng thái là `VARCHAR`, giá trị khai báo ở `AppStatus.java`. File DDL trong repo **không** khai báo CHECK constraint (sinh từ Prisma, vốn bỏ qua CHECK), nhưng DB thật **có thể** có — xem mục cuối.
- Khoá ngoại `ON DELETE NO ACTION` toàn bộ.

### Bước 2 — Viết file SQL mới cho user chạy

```
source_code/sql/DDL/NN_YYYY-MM-DD_<mo-ta-ngan>.sql
```

- `NN` = số kế tiếp sau file lớn nhất đang có trong `DDL/` (hiện có `01`–`03` → file đầu tiên là `04_...`).
- Ngày: `Get-Date -Format yyyy-MM-dd` (PowerShell) hoặc `date +%F` (Git Bash).
- **Không sửa** `01`–`03` để thêm thay đổi mới — DB đang chạy sẽ không nhận được (user chỉ chạy file mới).

Yêu cầu bắt buộc: **idempotent** — chạy 2 lần cho cùng kết quả, không lỗi. Theo header + style của các file DDL hiện có:

```sql
-- ============================================================
-- Pam Travel — DDL 04: ghi nhận đơn được đổi từ đơn nào
-- Task      : Task-10 — Đổi vé
-- Database  : pam_travel, schema public (PostgreSQL)
-- Idempotent: chạy lại nhiều lần không lỗi, không mất dữ liệu.
-- Chạy      : 1 lần trên mỗi môi trường, SAU DDL/01 → 03.
-- Rollback  : xem cuối file
-- ============================================================

SET search_path TO public;

BEGIN;

-- 1. Thêm cột (nullable vì bảng đã có dữ liệu)
ALTER TABLE "bookings" ADD COLUMN IF NOT EXISTS "exchanged_from_id" BIGINT;

-- 2. Khoá ngoại (ADD CONSTRAINT không có IF NOT EXISTS → kiểm pg_constraint)
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'bookings_exchanged_from_id_fkey') THEN
        ALTER TABLE "bookings" ADD CONSTRAINT "bookings_exchanged_from_id_fkey"
            FOREIGN KEY ("exchanged_from_id") REFERENCES "bookings"("id") ON DELETE NO ACTION ON UPDATE NO ACTION;
    END IF;
END $$;

-- 3. Index
CREATE INDEX IF NOT EXISTS "idx_bookings_exchanged_from" ON "bookings"("exchanged_from_id");

COMMIT;

-- ============================================================
-- ROLLBACK (chạy thủ công nếu cần quay lại)
-- ALTER TABLE "bookings" DROP CONSTRAINT IF EXISTS "bookings_exchanged_from_id_fkey";
-- DROP INDEX IF EXISTS "idx_bookings_exchanged_from";
-- ALTER TABLE "bookings" DROP COLUMN IF EXISTS "exchanged_from_id";
-- ============================================================
```

Mẫu idempotent theo loại thao tác:

| Thao tác | Cách viết |
|---|---|
| Thêm cột | `ALTER TABLE ... ADD COLUMN IF NOT EXISTS` |
| Xoá cột | `ALTER TABLE ... DROP COLUMN IF EXISTS` (**hỏi user trước — mất dữ liệu**) |
| Thêm bảng | `CREATE TABLE IF NOT EXISTS` (kèm `CONSTRAINT "<bảng>_pkey" PRIMARY KEY`) |
| Thêm index / unique | `CREATE [UNIQUE] INDEX IF NOT EXISTS` |
| Thêm constraint | bọc `DO $$ ... IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = ...) $$` |
| Đổi kiểu cột | `ALTER COLUMN ... TYPE ... USING ...` — **luôn** hỏi user trước, nêu rõ rủi ro mất dữ liệu |
| Seed/backfill | `INSERT ... WHERE NOT EXISTS (...)` hoặc `ON CONFLICT DO NOTHING` |
| Backfill giá trị | `UPDATE ... WHERE <cột> IS NULL` (chỉ sửa hàng chưa có giá trị) |

Quy tắc viết SQL:
- `SET search_path TO public;` + tên bảng/cột trong nháy kép như file hiện có.
- Bọc `BEGIN; ... COMMIT;` để lỗi giữa đường không để lại trạng thái nửa vời.
- Cột mới trên bảng có dữ liệu: nullable hoặc có `DEFAULT`. Thêm `NOT NULL` không default trên bảng đã có hàng → lỗi.
- Cần `NOT NULL` → 3 bước: thêm cột nullable → backfill `UPDATE` → `ALTER COLUMN SET NOT NULL`. Nói rõ cho user.
- Luôn có phần ROLLBACK ở cuối (dạng comment).
- Đụng công thức nghiệp vụ (giá vé, hoàn tiền, VIP) → sửa cả file tương ứng trong `source_code/sql/congthuctinhtoan/` (`CREATE OR REPLACE`), và view trong `source_code/sql/views/` nếu view đọc cột vừa đổi.

### Bước 3 — Sửa entity JPA khớp SQL

```java
// pamGeneral/.../core/app/booking/entity/Booking.java
@Column(name = "exchanged_from_id")
private Long exchangedFromId;
```

- Cột thường: field `camelCase` tự map `snake_case`; khoá ngoại khai `@Column(name = "...")` tường minh, quan hệ (nếu cần) là `@ManyToOne(fetch = LAZY) @JoinColumn(name = "...", insertable = false, updatable = false)`.
- Kiểu khớp SQL: `BIGINT`→`Long`, `INTEGER`→`Integer`, `TIMESTAMPTZ`→`Instant`, `BOOLEAN`→`Boolean`, `JSONB`→`@JdbcTypeCode(SqlTypes.JSON)`.
- Cột có `DEFAULT` ở DB → khai field initializer / `@PrePersist` (Hibernate insert cả null, sẽ đè default).
- Trạng thái mới → thêm hằng vào `AppStatus.java`; số BR mới → `BusinessRule.java`.
- Cập nhật mapper/Sdo nếu cột cần trả ra API.

Verify (không đụng DB):
```powershell
cd source_code\backend
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.11"
mvn -B -q compile
```

Lưu ý: `ddl-auto: none` nên Hibernate **không** kiểm entity khớp DB lúc khởi động — sai tên cột chỉ lộ ra khi query chạy (`column ... does not exist`). Đối chiếu tay entity ↔ SQL thật kỹ.

### Bước 4 — Cập nhật tài liệu

- `tai_lieu/04_thiet_ke/TKCSDL.md` — bảng/cột mới.
- `source_code/sql/README.md` — nếu thứ tự chạy thay đổi (thêm dòng cho file DDL mới).

### Bước 5 — Báo cho user

Mục "Cần user chạy" trong báo cáo, theo đúng thứ tự:

```
1. Backup DB (khuyến nghị, bắt buộc nếu có drop/đổi kiểu):
   pg_dump -U <user> -d pam_travel -f backup_<ngày>.sql

2. Chạy SQL (DataGrip hoặc psql):
   psql -U <user> -d pam_travel -f source_code/sql/DDL/04_2026-12-09_doi-ve.sql

3. Build + restart backend:
   cd source_code\backend; mvn -B -DskipTests package; java -jar pamApp\target\pam-travel.jar

4. Thử tay: <endpoint/URL> với <dữ liệu> → mong đợi <kết quả>
```

Thao tác có rủi ro mất dữ liệu (drop cột/bảng, đổi kiểu) → **bắt buộc** nhắc backup và nêu rõ rủi ro ngay đầu mục.

## Thêm giá trị trạng thái mới

`AppStatus.java` ghi chú cột trạng thái "có CHECK constraint", nhưng `DDL/01_create_tables.sql` không khai báo CHECK nào. Trước khi thêm giá trị mới (vd. booking `EXCHANGED`):

1. Nhờ user chạy câu **chỉ đọc** sau và gửi kết quả:
   ```sql
   SELECT conrelid::regclass AS bang, conname, pg_get_constraintdef(oid)
     FROM pg_constraint WHERE contype = 'c' AND connamespace = 'public'::regnamespace;
   ```
2. Có CHECK trên cột đó → file SQL phải DROP + ADD lại constraint với danh sách giá trị mới:
   ```sql
   DO $$
   BEGIN
       IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'bookings_status_check') THEN
           ALTER TABLE "bookings" DROP CONSTRAINT "bookings_status_check";
       END IF;
       ALTER TABLE "bookings" ADD CONSTRAINT "bookings_status_check"
           CHECK ("status" IN ('PENDING','CONFIRMED','CANCELLED','COMPLETED','EXCHANGED'));
   END $$;
   ```
3. Cập nhật `AppStatus.java` + logic code + SQL trong **cùng một lần**. Thiếu bước 2 → runtime lỗi `violates check constraint`.

## Checklist trước khi báo xong

- [ ] Đã đọc DDL + entity của bảng liên quan, không đoán tên cột.
- [ ] File mới `source_code/sql/DDL/NN_YYYY-MM-DD_<slug>.sql` có header, `SET search_path`, `BEGIN/COMMIT`, idempotent, phần ROLLBACK; không sửa `01`–`03`.
- [ ] Cột mới trên bảng có dữ liệu là nullable hoặc có DEFAULT.
- [ ] Giá trị trạng thái mới → đã xử lý CHECK constraint (hoặc đã hỏi user xác nhận không có).
- [ ] Entity JPA khớp SQL; `AppStatus`/`BusinessRule` cập nhật nếu cần; `mvn -B -q compile` sạch.
- [ ] `congthuctinhtoan/`, `views/`, `TKCSDL.md` cập nhật nếu bị ảnh hưởng.
- [ ] **Chưa** chạy bất kỳ lệnh ghi DB nào.
- [ ] Báo cáo có mục "Cần user chạy" đầy đủ thứ tự, kèm nhắc backup nếu có rủi ro mất dữ liệu.
- [ ] Đã ghi entry vào `.claude/memory/memory.md` (ghi rõ tên file SQL để trace).
