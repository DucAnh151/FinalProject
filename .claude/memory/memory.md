# Memory — Pam Travel

Nhật ký công việc đã làm, append-only. Format và quy tắc: xem mục "Memory" trong [.claude/CLAUDE.md](../CLAUDE.md).

Entry mới thêm vào **cuối file**. Không ghi đè entry cũ.

---

## 2026-11-09 — Khởi tạo bộ cấu hình `.claude/` cho Pam Travel

- **Phạm vi**: `.claude/` (toàn bộ), `docs/tasks/_TEMPLATE_system-design.md`.
- **Thay đổi chính**:
  - Thay bộ `.claude/` của dự án khác (CRM PAKD — Java 8/Spring Boot + Vue TS) bằng bộ viết riêng cho Pam Travel: `CLAUDE.md`, 12 rules, 6 agents, 10 skills, `settings.local.json`.
  - Bỏ toàn bộ phần Java/Maven/Spring/Solr/Handsontable/Ant Design, phần VPN, Figma, Excel tracker, và thư mục `__MACOSX` (môi trường là Windows).
  - Thêm nội dung đặc thù dự án: bảng BR-01→BR-18, nợ kỹ thuật (backend chưa verify token, BigInt, timezone +07:00, PrismaClient mỗi route, chưa có test/lint), convention response `{ error }` / `{ success: true }`, ranh giới code legacy.
  - Agent: `java-senior-dev` → `node-senior-dev`; `api-route-keeper` chuyển từ gác `defineRouting.ts` sang soát endpoint backend ↔ lời gọi frontend. Skill: `springboot-patterns` → `express-prisma-patterns`, thêm `db-change`.
  - Đảo quy tắc comment: dự án cũ cấm comment, Pam Travel giữ comment tiếng Việt + tham chiếu mã BR theo style codebase hiện có.
  - Bỏ yêu cầu coverage 80% / TDD bắt buộc vì dự án chưa có test runner; thay bằng quy trình verify tĩnh (`node --check`, `npm run build`, đối sánh BR) và yêu cầu không được tuyên bố "đã test" khi chưa chạy gì.
- **Lý do**: folder `.claude` trong repo đang là bản giải nén của dự án khác, mọi hướng dẫn đều sai stack.
- **Ghi chú**:
  - Bản gốc nằm ở `Claude/.claude` (git-tracked, commit `b45374a`) — đã xoá khỏi working tree, phục hồi được bằng `git checkout -- Claude`.
  - Nợ kỹ thuật được ghi lại trong `CLAUDE.md` và `rules/common/security.md` là **mô tả hiện trạng**, chưa fix gì. Cần quyết định của user trước khi thêm middleware auth / rate limiting / dọn `POST /query`.

## 2026-12-09 — Tái cấu trúc theo mẫu PBH, chuyển backend sang Spring Boot

- **Phạm vi**: toàn repo — `source_code/{backend,frontend,sql}`, `tai_lieu/`, `README.md`, `.gitignore`, `.claude/`.
- **Thay đổi chính**:
  - Backend viết lại bằng Java 21 + Spring Boot 3.4 (Maven `pamGeneral` + `pamApp`), 60 endpoint + 2 scheduler, giữ nguyên hợp đồng JSON; thêm JWT thật + kiểm sở hữu `userId`. Xoá `js/`, `package.json` gốc, `prisma/`.
  - Frontend chuyển sang `source_code/frontend`, tổ chức kiểu `tpbh_web` (`views/<khu-vuc>`, `services/app`, `domains/pam`, `store/modules`, `utils/http`, `locales`, `constants`, alias `@`). Xoá prototype HTML (`index.html`, `login.html`, `pages/`, `css/`, `update-trip.js`), `assets/` trùng, file template Vite.
  - SQL tách `DDL` (sinh offline từ schema cũ, idempotent) / `DML` (seed) / `views` / `congthuctinhtoan` (BR-04, BR-07, BR-08). Tài liệu `docs/` → `tai_lieu/00_dau_vao`, viết mới `tai_lieu/00…06`.
- **Lý do**: yêu cầu user — thống nhất cấu trúc với dự án PBH, BE dùng Java.
- **Ghi chú**:
  - Đã verify: `mvn package` (JDK 21), khởi động với DB giả, `npm run build`. **Chưa** chạy backend với DB thật, **chưa** chạy file SQL nào.
  - Thay đổi hành vi so với Express: `tai_lieu/02_giai_phap/GIAI_PHAP_THIET_KE.md` §5. Lỗi/tồn đọng: `tai_lieu/05_kiem_thu/NHAT_KY_LOI.md`.
  - User cần: tạo `.env` cho backend/frontend; cập nhật `.claude/settings.local.json` (đường dẫn `.env` mới, bỏ quyền prisma, thêm `mvn`); quyết định thư mục `PBH/` (đang `.gitignore`).
  - Viết hướng dẫn setup từng bước (Windows) trong `source_code/sql/README.md`, `source_code/backend/README.md`, `source_code/frontend/README.md`.

## 2026-12-09 — Chuyển CSDL từ PostgreSQL sang MariaDB

- **Phạm vi**: `source_code/sql/**` (DDL, DML, views, congthuctinhtoan, README, mới `DML/02_chuyen_du_lieu_tu_postgres.ps1`), `source_code/backend/{pamApp/pom.xml, application.yml, .env.example}`, `TripSeatStatusRepo`, `PaymentRepoCustomImpl`, `Seat`, `.gitignore`, tài liệu `tai_lieu/` + `.claude/` + README.
- **Thay đổi chính**:
  - SQL viết lại theo MariaDB ≥ 10.6: `AUTO_INCREMENT`, `JSON`, `DATETIME(6)` lưu **UTC**, FK `FOREIGN KEY IF NOT EXISTS`, hàm 1 câu `RETURN`, view bỏ `FILTER`/`::`; seed đổi mốc giờ +07 → UTC.
  - Backend: driver `mariadb-java-client`, JDBC `jdbc:mariadb://…:3306`; `tryLockSeat` (BR-03) = `INSERT IGNORE` + `UPDATE` có điều kiện (default method); doanh thu theo ngày dùng `CONVERT_TZ(...,'+07:00')`; `seats.row_number` quote backtick.
  - Script PowerShell chỉ-đọc PostgreSQL (pg_dump) → sinh `DML/pam_travel_du_lieu_cu.mariadb.sql` để giữ dữ liệu cũ (gitignore `*.mariadb.sql`).
- **Lý do**: yêu cầu user — dùng MariaDB, setup DB lại từ đầu, giữ dữ liệu cũ (QĐ-11).
- **Ghi chú**: Đã verify `mvn -DskipTests package` (JDK 21) + parse script PS + test regex đổi giờ. **Chưa** chạy SQL nào trên MariaDB, chưa chạy backend với MariaDB thật. User tự chạy theo `source_code/sql/README.md`.

## 2026-12-09 — Backend đọc được .env khi chạy từ IntelliJ

- **Phạm vi**: `source_code/backend/pamApp/src/main/resources/application.yml`.
- **Thay đổi chính**: `spring.config.import` đọc thêm `../.env` (working dir = `pamApp`, mặc định của IntelliJ) ngoài `.env` ở thư mục hiện tại.
- **Lý do**: user chạy từ IntelliJ bị `JWT_SECRET chưa cấu hình` vì không tìm thấy `source_code/backend/.env`.
