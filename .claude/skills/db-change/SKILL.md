---
name: db-change
description: Đổi schema MariaDB của Pam Travel an toàn — sinh file SQL idempotent mới trong source_code/sql/DDL để user tự chạy, rồi sửa entity JPA tương ứng. Dùng khi task cần thêm bảng/cột/index/constraint, đổi kiểu dữ liệu, hoặc backfill dữ liệu. KHÔNG tự chạy lệnh ghi DB.
---

# Đổi schema database

## ⛔ Nguyên tắc tối cao

Database `pam_travel` chứa **dữ liệu thật của user**. Agent **KHÔNG BAO GIỜ** tự chạy:

- `mariadb ...` / `mysql ...` / `psql ...`, chạy file `.sql` (kể cả qua HeidiSQL / DataGrip / IDE / script tạm)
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
grep -n 'CREATE TABLE IF NOT EXISTS `<bảng>`' -A30 source_code/sql/DDL/01_create_tables.sql
grep -rn '`<bảng>`' source_code/sql/DDL/
```

Ghi nhận: tên cột (`snake_case`), kiểu, `NOT NULL`, `DEFAULT`, index/unique, khoá ngoại.

Lưu ý schema này:
- Khoá chính: `INT AUTO_INCREMENT` (danh mục: `provinces`, `operators`...) hoặc `BIGINT AUTO_INCREMENT` (giao dịch: `bookings`, `payments`...) — entity tương ứng `Integer`/`Long`. Cột FK phải **cùng kiểu** (kể cả signed/unsigned) với cột được tham chiếu, nếu không InnoDB báo `errno: 150`. Xem đúng kiểu trước khi thêm FK.
- Cột thời gian là `DATETIME(6)` **luôn lưu UTC** ↔ `Instant` (`hibernate.jdbc.time_zone: UTC`). Muốn ra giờ VN trong SQL: `CONVERT_TZ(col, '+00:00', '+07:00')`; so với hiện tại dùng `UTC_TIMESTAMP(6)`, không `now()`.
- `vehicle_types.seat_layout_json` là `JSON` ↔ `@JdbcTypeCode(SqlTypes.JSON)`.
- Bảng `ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci`. Tên bảng/cột bọc backtick; cột trùng từ khoá (`seats.row_number`) **bắt buộc** backtick.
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
-- Database  : pam_travel (MariaDB ≥ 10.6, InnoDB, utf8mb4)
-- Idempotent: chạy lại nhiều lần không lỗi, không mất dữ liệu.
-- Chạy      : 1 lần trên mỗi môi trường, SAU DDL/01 → 03.
-- Rollback  : xem cuối file
-- ============================================================

-- 1. Thêm cột (nullable vì bảng đã có dữ liệu)
ALTER TABLE `bookings` ADD COLUMN IF NOT EXISTS `exchanged_from_id` BIGINT;

-- 2. Index
CREATE INDEX IF NOT EXISTS `idx_bookings_exchanged_from` ON `bookings`(`exchanged_from_id`);

-- 3. Khoá ngoại (cú pháp riêng MariaDB: FOREIGN KEY IF NOT EXISTS)
ALTER TABLE `bookings` ADD CONSTRAINT `bookings_exchanged_from_id_fkey`
    FOREIGN KEY IF NOT EXISTS (`exchanged_from_id`) REFERENCES `bookings` (`id`) ON DELETE NO ACTION ON UPDATE NO ACTION;

-- ============================================================
-- ROLLBACK (chạy thủ công nếu cần quay lại)
-- ALTER TABLE `bookings` DROP FOREIGN KEY IF EXISTS `bookings_exchanged_from_id_fkey`;
-- DROP INDEX IF EXISTS `idx_bookings_exchanged_from` ON `bookings`;
-- ALTER TABLE `bookings` DROP COLUMN IF EXISTS `exchanged_from_id`;
-- ============================================================
```

Mẫu idempotent theo loại thao tác:

| Thao tác | Cách viết |
|---|---|
| Thêm cột | `ALTER TABLE ... ADD COLUMN IF NOT EXISTS` |
| Xoá cột | `ALTER TABLE ... DROP COLUMN IF EXISTS` (**hỏi user trước — mất dữ liệu**) |
| Thêm bảng | `CREATE TABLE IF NOT EXISTS` (kèm `PRIMARY KEY (id)`, `ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci`) |
| Thêm index / unique | `CREATE [UNIQUE] INDEX IF NOT EXISTS` |
| Thêm khoá ngoại | `ALTER TABLE t ADD CONSTRAINT c FOREIGN KEY IF NOT EXISTS (...) REFERENCES ...` |
| Đổi kiểu cột | `ALTER TABLE ... MODIFY COLUMN ...` — **luôn** hỏi user trước, nêu rõ rủi ro mất dữ liệu |
| Seed/backfill | `INSERT ... SELECT ... WHERE NOT EXISTS (...)` hoặc `INSERT IGNORE` (dựa trên unique key) |
| Backfill giá trị | `UPDATE ... WHERE <cột> IS NULL` (chỉ sửa hàng chưa có giá trị) |

Quy tắc viết SQL:
- Tên bảng/cột bọc backtick như file hiện có (không dùng nháy kép — MariaDB mặc định hiểu `"..."` là chuỗi).
- MariaDB **tự COMMIT ngầm** sau mỗi câu DDL → `BEGIN; ... COMMIT;` không bảo vệ được DDL. Vì vậy từng câu phải tự idempotent (`IF NOT EXISTS`) để chạy lại sau khi lỗi giữa đường. `BEGIN/COMMIT` chỉ có tác dụng với khối DML (backfill).
- Cột mới trên bảng có dữ liệu: nullable hoặc có `DEFAULT`. Thêm `NOT NULL` không default trên bảng đã có hàng → lỗi.
- Cần `NOT NULL` → 3 bước: thêm cột nullable → backfill `UPDATE` → `ALTER TABLE ... MODIFY COLUMN ... NOT NULL`. Nói rõ cho user.
- Luôn có phần ROLLBACK ở cuối (dạng comment).
- Đụng công thức nghiệp vụ (giá vé, hoàn tiền, VIP) → sửa cả file tương ứng trong `source_code/sql/congthuctinhtoan/` (`CREATE OR REPLACE FUNCTION ... RETURN ...` một câu), và view trong `source_code/sql/views/` nếu view đọc cột vừa đổi.

### Bước 3 — Sửa entity JPA khớp SQL

```java
// pamGeneral/.../core/app/booking/entity/Booking.java
@Column(name = "exchanged_from_id")
private Long exchangedFromId;
```

- Cột thường: field `camelCase` tự map `snake_case`; khoá ngoại khai `@Column(name = "...")` tường minh, quan hệ (nếu cần) là `@ManyToOne(fetch = LAZY) @JoinColumn(name = "...", insertable = false, updatable = false)`.
- Kiểu khớp SQL: `BIGINT`→`Long`, `INT`→`Integer`, `DATETIME(6)` (UTC)→`Instant`, `BOOLEAN`/`TINYINT(1)`→`Boolean`, `JSON`→`@JdbcTypeCode(SqlTypes.JSON)`.
- Cột trùng từ khoá → `` @Column(name = "`row_number`") `` (Hibernate hiểu backtick là tên cần quote).
- Cột có `DEFAULT` ở DB → khai field initializer / `@PrePersist` (Hibernate insert cả null, sẽ đè default).
- Trạng thái mới → thêm hằng vào `AppStatus.java`; số BR mới → `BusinessRule.java`.
- Cập nhật mapper/Sdo nếu cột cần trả ra API.

Verify (không đụng DB):
```powershell
cd source_code\backend
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.11"
mvn -B -q compile
```

Lưu ý: `ddl-auto: none` nên Hibernate **không** kiểm entity khớp DB lúc khởi động — sai tên cột chỉ lộ ra khi query chạy (`Unknown column ... in 'field list'`). Đối chiếu tay entity ↔ SQL thật kỹ.

### Bước 4 — Cập nhật tài liệu

- `tai_lieu/04_thiet_ke/TKCSDL.md` — bảng/cột mới.
- `source_code/sql/README.md` — nếu thứ tự chạy thay đổi (thêm dòng cho file DDL mới).

### Bước 5 — Báo cho user

Mục "Cần user chạy" trong báo cáo, theo đúng thứ tự:

```
1. Backup DB (khuyến nghị, bắt buộc nếu có drop/đổi kiểu):
   mariadb-dump -u root -p --default-character-set=utf8mb4 --result-file=backup_<ngày>.sql pam_travel

2. Chạy SQL (HeidiSQL / DataGrip, hoặc MariaDB client — PowerShell không hỗ trợ `<`):
   cmd /c "mariadb -u root -p --default-character-set=utf8mb4 pam_travel < source_code\sql\DDL\04_2026-12-09_doi-ve.sql"

3. Build + restart backend:
   cd source_code\backend; mvn -B -DskipTests package; java -jar pamApp\target\pam-travel.jar

4. Thử tay: <endpoint/URL> với <dữ liệu> → mong đợi <kết quả>
```

Thao tác có rủi ro mất dữ liệu (drop cột/bảng, đổi kiểu) → **bắt buộc** nhắc backup và nêu rõ rủi ro ngay đầu mục.

## Thêm giá trị trạng thái mới

`AppStatus.java` ghi chú cột trạng thái "có CHECK constraint", nhưng `DDL/01_create_tables.sql` không khai báo CHECK nào. Trước khi thêm giá trị mới (vd. booking `EXCHANGED`):

1. Nhờ user chạy câu **chỉ đọc** sau và gửi kết quả:
   ```sql
   SELECT TABLE_NAME AS bang, CONSTRAINT_NAME, CHECK_CLAUSE
     FROM information_schema.CHECK_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = 'pam_travel';
   ```
2. Có CHECK trên cột đó → file SQL phải DROP + ADD lại constraint với danh sách giá trị mới:
   ```sql
   ALTER TABLE `bookings` DROP CONSTRAINT IF EXISTS `bookings_status_check`;
   ALTER TABLE `bookings` ADD CONSTRAINT `bookings_status_check`
       CHECK (`status` IN ('PENDING','CONFIRMED','CANCELLED','COMPLETED','EXCHANGED'));
   ```
3. Cập nhật `AppStatus.java` + logic code + SQL trong **cùng một lần**. Thiếu bước 2 → runtime lỗi `CONSTRAINT ... failed`.

## Checklist trước khi báo xong

- [ ] Đã đọc DDL + entity của bảng liên quan, không đoán tên cột.
- [ ] File mới `source_code/sql/DDL/NN_YYYY-MM-DD_<slug>.sql` có header, từng câu idempotent (`IF NOT EXISTS`), backtick, phần ROLLBACK; không sửa `01`–`03`.
- [ ] Cột mới trên bảng có dữ liệu là nullable hoặc có DEFAULT.
- [ ] Giá trị trạng thái mới → đã xử lý CHECK constraint (hoặc đã hỏi user xác nhận không có).
- [ ] Entity JPA khớp SQL; `AppStatus`/`BusinessRule` cập nhật nếu cần; `mvn -B -q compile` sạch.
- [ ] `congthuctinhtoan/`, `views/`, `TKCSDL.md` cập nhật nếu bị ảnh hưởng.
- [ ] **Chưa** chạy bất kỳ lệnh ghi DB nào.
- [ ] Báo cáo có mục "Cần user chạy" đầy đủ thứ tự, kèm nhắc backup nếu có rủi ro mất dữ liệu.
- [ ] Đã ghi entry vào `.claude/memory/memory.md` (ghi rõ tên file SQL để trace).
