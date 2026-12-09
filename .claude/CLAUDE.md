# Pam Travel — Ngữ cảnh dự án cho Claude

Website đặt vé xe khách trực tuyến: tìm chuyến → chọn ghế (sơ đồ thời gian thực) → đặt vé → thanh toán → vé QR. 3 vai trò: `CUSTOMER`, `DRIVER`, `ADMIN`.

> Dự án đã tái cấu trúc: backend Express/Prisma cũ (`js/`, `prisma/`), `docs/` và prototype HTML tĩnh **đã bị xoá**. Bản đồ cũ → mới: [tai_lieu/02_giai_phap/GIAI_PHAP_THIET_KE.md](../tai_lieu/02_giai_phap/GIAI_PHAP_THIET_KE.md) §2–§3. Đừng tìm hay tạo lại các đường dẫn cũ.

## Stack công nghệ

- **Backend:** [source_code/backend](../source_code/backend) — **Java 21 · Spring Boot 3.4.11** · Spring Data JPA (Hibernate 6) · Spring Security (JWT, jjwt 0.12) · springdoc-openapi · Lombok. Maven multi-module, cổng `3001`, mọi API dưới `/api`.
  - `pamGeneral` (thư viện nghiệp vụ): `vn.pam.core.app.<domain>.{entity,repo,model,mapper,service}`, `vn.pam.common.{constant,exception,model,util}`, `vn.pam.config.security(.jwt)`.
  - `pamApp` (ứng dụng chạy): `vn.pam.web.controller(.admin)`, `vn.pam.scheduler`, `vn.pam.config.GlobalExceptionHandler`, `application.yml`.
  - Đặt tên: `XxxRepo` (JpaRepository), `XxxRepoCustom/Impl` (native query), `XxxSdi`/`XxxSdo` (record input/output), `XxxService` + `XxxServiceImpl`, mapper `@Component` viết tay.
  - Lỗi: `BusinessException(HttpStatus, msg)` → `GlobalExceptionHandler` → `{ "error": "..." }`. Hằng số BR: `common/constant/BusinessRule.java`; trạng thái: `AppStatus.java`.
  - Scheduler: `SeatUnlockerScheduler` (60 giây — BR-01), `TripCloserScheduler` (5 phút — BR-06).
  - Bảo mật: `JwtAuthenticationFilter` + `SecurityConfig` (quy tắc theo role) + `CurrentUser.assertSelf/assertSelfOrAdmin` (chống IDOR).
  - `ddl-auto: none`, `open-in-view: false`. `.env` ở `source_code/backend/.env` (mẫu `.env.example`). Swagger: `http://localhost:3001/swagger-ui.html`.
- **Frontend:** [source_code/frontend](../source_code/frontend) — **Vue 3.5 + Vite 8 + Pinia 3**, **JavaScript thuần (KHÔNG TypeScript)**, Composition API, **không** UI framework.
  - `src/views/{home,user,booking,admin,driver}/`, `components/GlobalHeader|GlobalFooter/`.
  - Gọi API: `services/app/<domain>.js` → re-export ở `domains/pam/<domain>/index.js`; view import `import * as bookingApi from '@/domains/pam/booking'`.
  - axios instance duy nhất: `utils/http/axios.js` (baseURL `VITE_API_BASE_URL`, gắn `Bearer`, 401 → `/login`).
  - Store: `store/modules/{auth,booking,ui}.js`. Router: `router/index.js` + `router/routerGuards.js`.
  - `constants/businessRules.js` (khớp `BusinessRule.java`), `locales/{vi,en}.js`, `style/global.css`. Alias `@` → `src/` **đã cấu hình**.
  - `.env`: `source_code/frontend/.env` (`VITE_API_BASE_URL=http://localhost:3001/api`).
- **Database:** MariaDB ≥ 10.6 (InnoDB, `utf8mb4` / `utf8mb4_unicode_ci`) `pam_travel`, cổng 3306, 21 bảng. Driver `org.mariadb.jdbc:mariadb-java-client` (JDBC `jdbc:mariadb://...`). Đã chuyển từ PostgreSQL ngày 2026-12-09 (QĐ-11). Script: [source_code/sql](../source_code/sql/README.md) — `DDL/`, `DML/`, `views/`, `congthuctinhtoan/`. Không còn Prisma.
- **Tài liệu (nguồn chuẩn):** [tai_lieu/](../tai_lieu/README.md)
  - Nghiệp vụ: `tai_lieu/00_dau_vao/{BRD,SRS,TONG_QUAN_DU_LIEU}.md`.
  - Kiến trúc: `tai_lieu/00_dau_vao/kien_truc/{KIEN_TRUC_BACKEND,KIEN_TRUC_FRONTEND,KIEN_TRUC_CSDL}.md`.
  - Giải pháp: `tai_lieu/02_giai_phap/GIAI_PHAP_THIET_KE.md` (§5 thay đổi hành vi), `PHU_LUC_NGHIEP_VU.md` (BR → vị trí code).
  - Thiết kế: `tai_lieu/04_thiet_ke/TKCT.md` (60 endpoint + phân quyền), `TKCSDL.md`, `tasks/_TEMPLATE_system-design.md`.
  - Kiểm thử: `tai_lieu/05_kiem_thu/{KE_HOACH_KIEM_THU,NHAT_KY_LOI}.md`. Cài đặt: `tai_lieu/06_ban_giao/HUONG_DAN_CAI_DAT.md`.

## Môi trường

Chạy local trên **Windows** (PowerShell). Không VPN, không Docker, không CI. Máy mặc định JDK 17 → phải đặt `JAVA_HOME` sang JDK 21 trước khi build:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.11"
```

| Lệnh | Ở đâu | Mục đích |
|---|---|---|
| `mvn -B -q compile` | `source_code/backend` | Kiểm biên dịch nhanh |
| `mvn -B -DskipTests package` | `source_code/backend` | Build `pamApp/target/pam-travel.jar` |
| `java -jar pamApp\target\pam-travel.jar` | `source_code/backend` | Chạy backend (đọc `.env` ở thư mục hiện tại) |
| `npm run dev` | `source_code/frontend` | Vite dev server (cổng 5173) |
| `npm run build` | `source_code/frontend` | Build production / kiểm compile |

`.mvn/maven.config` ép dùng `.mvn/settings.xml` (Maven Central) — chạy `mvn` **trong** `source_code/backend`.

**Được phép tự chạy:** `mvn -B -q compile`, `mvn -B -DskipTests package`, `npm run build` / `npm run dev` trong `source_code/frontend`, `git` read-only.

**KHÔNG tự chạy:** `mariadb`/`mysql`, `psql`, chạy file `.sql`, hay bất cứ lệnh nào ghi vào DB. DB là dữ liệu thật của user → **sinh file SQL để user tự chạy** (skill `db-change`). Không đọc nội dung file `.env`.

## ⚠️ Nợ kỹ thuật phải biết trước khi code

(Lỗi đã biết ghi ở `tai_lieu/05_kiem_thu/NHAT_KY_LOI.md`.) Lỗ hổng "backend không verify token / IDOR" của bản Express **đã được sửa** — đừng mô tả lại như nợ hiện hành.

1. **Không có rate limiting** cho đăng nhập / OTP / PIN (L-08) → brute-force được. Nêu khi sửa luồng auth/thanh toán.
2. **OTP lưu plaintext** trong `notifications.content` (JSON) (L-09). `OTP_EXPOSE_IN_RESPONSE` mặc định `true` (dev) — production phải `false`.
3. **Phiên + JWT ở `sessionStorage`** (`pam_user`) (L-10) → XSS đọc được token.
4. **Ảnh QR vé lấy từ `api.qrserver.com`** (L-05, CH-06) → mã vé gửi ra bên thứ ba; repo đã có `qrcode`.
5. **Chưa có test tự động, chưa có lint** (Java: chưa có `src/test`). Build/compile sạch **không phải** "đã test" — nói rõ là review tĩnh + compile.
6. **BR-07 lệch BRD:** `LoyaltyServiceImpl.evaluateByTrips` còn xét `total_trips ≥ 10` (L-06, câu hỏi mở CH-05). Đừng tự "sửa" khi chưa có quyết định.
7. **SeatMapView** gửi `pickupStopId`/`dropoffStopId` mặc định `1`/`2` khi tuyến không có điểm dừng → backend trả 400 (L-07).
8. **Múi giờ:** client gửi ngày `YYYY-MM-DD` theo giờ VN. Backend parse bằng `DateUtil.startOfVnDay(...)` / `DateUtil.parseDateTime(...)` (`Asia/Ho_Chi_Minh`); DB lưu `DATETIME(6)` **luôn là UTC** (`hibernate.jdbc.time_zone: UTC`) ↔ `Instant`; SQL tính ngày VN bằng `CONVERT_TZ(col, '+00:00', '+07:00')`, so với cột lưu trữ dùng `UTC_TIMESTAMP(6)` (không `now()`). Đừng dùng `LocalDate.atStartOfDay()` không zone hay `ZoneId.systemDefault()`.
9. **View frontend quá lớn:** `AdminView.vue` (~2200 dòng), `DriverView.vue`, `LandingView.vue`, `MyTicketsView.vue` > 800 dòng. Thêm tính năng lớn → tách component thay vì nối tiếp.

## Business Rules (BR) — nguồn chuẩn: [tai_lieu/00_dau_vao/BRD.md](../tai_lieu/00_dau_vao/BRD.md) §5

Code tham chiếu BR bằng comment/Javadoc (`// BR-04 ...`); vị trí từng BR trong code: `tai_lieu/02_giai_phap/PHU_LUC_NGHIEP_VU.md`. Khi sửa logic nghiệp vụ, **đọc BR tương ứng trước**:

| Mã | Tóm tắt |
|---|---|
| BR-01 | Lock ghế 5 phút, hết hạn tự nhả về `AVAILABLE` |
| BR-02 | Tối đa 5 ghế/lần đặt |
| BR-03 | Chống double booking (`TripSeatStatusRepo.tryLockSeat`: `INSERT IGNORE` + `UPDATE` có điều kiện, + unique `(trip_id, seat_id)` → 409) |
| BR-04 | Hủy vé: phí 10%, hoàn 90% vào ví |
| BR-05 | Cảnh báo mất 10% trước khi confirm thanh toán |
| BR-06 | Đóng bán vé trước giờ khởi hành 60 phút |
| BR-07 | VIP: nạp tích lũy ≥ 10.000.000 VNĐ **HOẶC** ≥ 10 vé `CONFIRMED` |
| BR-08 | VIP giảm 20% giá vé |
| BR-09 | Số dư ví không được âm |
| BR-10 | Booking `CASH_PENDING` chỉ DRIVER được phân công mới confirm |
| BR-11 | PIN 6 số, bcrypt hash |
| BR-12 | OTP 6 số, hiệu lực 5 phút, lưu ở `notifications` |
| BR-13 | ADMIN không được đặt vé |
| BR-14 | Admin chỉ CRUD user `CUSTOMER`/`DRIVER` |
| BR-15 | Vé `CASH_PENDING` phải hiện booking ID ngay |
| BR-16 | Chỉ đánh giá khi trip `COMPLETED` và booking `CONFIRMED` |
| BR-17 | Driver không cài PIN thanh toán |
| BR-18 | Avatar hiện ở header cho mọi vai trò |

`CASH_PENDING` không phải giá trị cột: là booking `PENDING` + `payment_method = 'CASH'` (`Booking.isCashPending()`).

## ⭐ Quy trình chuẩn xử lý task

Áp dụng cho task có nghiệp vụ (thêm/sửa luồng đặt vé, thanh toán, ví, phân quyền...). Task nhỏ (sửa UI, fix lỗi 1 file) làm trực tiếp, không cần pipeline.

1. **BA** (`ba-analyst`): đọc `tai_lieu/00_dau_vao/BRD.md` + `SRS.md` (+ `TKCT.md`, `TKCSDL.md`) → viết System Design vào `tai_lieu/04_thiet_ke/tasks/<Task-ID>-<slug>/system-design.md` theo [tai_lieu/04_thiet_ke/tasks/_TEMPLATE_system-design.md](../tai_lieu/04_thiet_ke/tasks/_TEMPLATE_system-design.md).
2. **Leader chốt** (`team-lead-reviewer`): soát System Design, giải quyết BLOCKER với user. Còn BLOCKER → chưa cho Dev code.
3. **Dev** (`java-senior-dev`): đọc rules + skills trước, implement theo System Design. Đổi schema → sinh file SQL idempotent `source_code/sql/DDL/NN_YYYY-MM-DD_<slug>.sql` + sửa entity JPA, user tự chạy SQL.
4. **Leader review** (`team-lead-reviewer`): review tổng thể task + đối sánh BR/SRS → báo Dev sửa ngay → review lại tới khi APPROVE.

Đụng Vue SFC → thêm `vue-reviewer`. Đụng danh sách endpoint / `SecurityConfig` → thêm `api-route-keeper`. Thêm/đổi endpoint → cập nhật `tai_lieu/04_thiet_ke/TKCT.md`.

## Ngôn ngữ

UI, thông báo lỗi trả về client, comment/Javadoc trong code và tài liệu: **tiếng Việt**. Giữ tone nhất quán với code hiện có.

Lỗi API: `throw BusinessException.badRequest("Thông báo tiếng Việt")` (hoặc `forbidden/notFound/conflict/unauthorized`) → client nhận `{ "error": "..." }`. Thành công: `SuccessSdo.ok(...)` (`{ success: true, message? }`) hoặc record `XxxSdo` mang `success` + dữ liệu.

Sai PIN / OTP / mật khẩu hiện tại → **400**, không phải 401 (frontend coi 401 là hết phiên và đăng xuất).

## Comment code

Codebase **có comment tiếng Việt** và đó là style của dự án — giữ nguyên. Quy tắc:

- Comment nêu **tại sao** / tham chiếu BR (`// BR-06: không cho đặt chuyến khởi hành trong vòng 60 phút`), không diễn giải lại điều code đã nói rõ.
- Mỗi handler controller mới: 1 dòng comment `// GET /api/trips/search?originId=&destinationId=&departureDate=` ngay trên annotation + `@Operation(summary = "...")` tiếng Việt (đúng convention hiện có).
- Javadoc ngắn `/** ... */` cho method interface service / repo có ý nghĩa nghiệp vụ.
- Không để lại comment chết (code đã comment-out), `TODO` không người nhận, hay comment mô tả sai code.

## Format code

**CHỈ format code mới vừa viết/sửa.** KHÔNG format lại code cũ xung quanh.

- Không auto-format toàn file (kể cả IDE "Reformat Code"), không reflow indent của block ngoài phạm vi sửa.
- Không đổi quote style, không sắp xếp lại import của code cũ, không xoá dòng trắng của code cũ.
- Java: thụt 4 dấu cách; frontend: 2 dấu cách, phần lớn không dấu `;` — theo đúng file đang sửa. Một số chỗ dùng **cột căn chỉnh** (getter trong `store/modules/auth.js`, biến `ref` ở đầu view) — giữ style đó khi sửa trong cùng block.
- Diff phải tối thiểu — reviewer cần thấy ngay phần mới, không bị nhiễu format noise.

## Memory

**BẮT BUỘC**: sau khi xong mỗi việc (sửa code/cấu hình/tài liệu), ghi tóm tắt vào [.claude/memory/memory.md](./memory/memory.md) trước khi báo "đã xong".

```
## YYYY-MM-DD — <tiêu đề ngắn>

- **Phạm vi**: file/đường dẫn đã thay đổi.
- **Thay đổi chính**: 1-3 gạch đầu dòng.
- **Lý do**: ngắn gọn (BR nào, fix lỗi gì, refactor...).
- **Ghi chú** (tuỳ chọn): rủi ro, TODO, lệnh/SQL user cần chạy.
```

- Append vào cuối file, KHÔNG ghi đè entry cũ.
- Nhiều lần sửa cùng task cùng ngày → gom 1 entry.
- Chỉ đọc/khảo sát, không sửa file → không cần ghi.
- User huỷ thay đổi → ghi entry note "rolled back" để trace.

## Quy tắc nội bộ

### Rules ([.claude/rules/](./rules/))

Riêng dự án:
- [java-spring-style.md](./rules/java-spring-style.md) — convention backend `source_code/backend`.
- [vue-style.md](./rules/vue-style.md) — convention frontend `source_code/frontend`.
- [dependency-hygiene.md](./rules/dependency-hygiene.md) — version đang dùng (`pom.xml`, `package.json`), cách thêm deps.

Chung mọi ngôn ngữ:
- [common/coding-style.md](./rules/common/coding-style.md), [common/code-review.md](./rules/common/code-review.md), [common/testing.md](./rules/common/testing.md), [common/security.md](./rules/common/security.md), [common/patterns.md](./rules/common/patterns.md)

Frontend JavaScript / Vue (`source_code/frontend/**`):
- [javascript/coding-style.md](./rules/javascript/coding-style.md), [javascript/security.md](./rules/javascript/security.md), [javascript/testing.md](./rules/javascript/testing.md), [javascript/patterns.md](./rules/javascript/patterns.md)

### Agents ([.claude/agents/](./agents/))

- [ba-analyst](./agents/ba-analyst.md) — BA: BRD/SRS → System Design.
- [java-senior-dev](./agents/java-senior-dev.md) — Dev: implement Spring Boot + Vue.
- [team-lead-reviewer](./agents/team-lead-reviewer.md) — Leader: điều phối + review trước merge.
- [vue-reviewer](./agents/vue-reviewer.md) — review Vue 3 SFC.
- [api-route-keeper](./agents/api-route-keeper.md) — soát controller `@*Mapping` + `SecurityConfig` ↔ `services/app/*.js`.
- [vite-build-doctor](./agents/vite-build-doctor.md) — chẩn đoán lỗi Vite.

### Skills ([.claude/skills/](./skills/))

Riêng dự án:
- [run-dev](./skills/run-dev/SKILL.md) — chạy backend (JDK 21 + Maven) + frontend trên Windows.
- [add-api-route](./skills/add-api-route/SKILL.md) — thêm endpoint đúng convention (entity/repo → Sdi/Sdo → service → controller → SecurityConfig → service FE → view).
- [db-change](./skills/db-change/SKILL.md) — đổi schema an toàn: file SQL trong `source_code/sql/DDL` + entity JPA, user tự chạy.
- [fix-vite-deps](./skills/fix-vite-deps/SKILL.md) — fix lỗi Vite dep-scan.

Workflow chung:
- [spring-boot-patterns](./skills/spring-boot-patterns/SKILL.md) — pattern backend Spring Boot + JPA của dự án.
- [frontend-patterns](./skills/frontend-patterns/SKILL.md) — pattern Vue 3 + Pinia.
- [api-design](./skills/api-design/SKILL.md) — thiết kế REST API.
- [security-review](./skills/security-review/SKILL.md) — checklist bảo mật.
- [search-first](./skills/search-first/SKILL.md) — tìm giải pháp có sẵn trước khi tự code.
- [codebase-onboarding](./skills/codebase-onboarding/SKILL.md) — onboard repo, sinh `CLAUDE.md`.
