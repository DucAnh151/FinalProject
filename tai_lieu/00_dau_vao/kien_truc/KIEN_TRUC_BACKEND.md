# Kiến trúc Backend — `source_code/backend`

Java 21 · Spring Boot 3.4.11 · Spring Data JPA (Hibernate 6) · Spring Security (JWT, jjwt 0.12) ·
springdoc-openapi 2.8 · Lombok · MariaDB (driver `mariadb-java-client`). Tổ chức theo mẫu `tpbh_service` của PBH.

## 1. Module Maven

| Module | Vai trò | Phụ thuộc chính |
|---|---|---|
| `pom.xml` (parent `vn.pam:pam-travel-ws`) | Khai báo version, 2 module con | spring-boot-starter-parent 3.4.11 |
| `pamGeneral` | Thư viện nghiệp vụ: entity, repo, service, mapper, security, tiện ích | web, data-jpa, security, jjwt, lombok |
| `pamApp` | Ứng dụng chạy: `PamApplication`, controller, scheduler, `application.yml` | pamGeneral, springdoc, mariadb-java-client |

Build ra `pamApp/target/pam-travel.jar`. `.mvn/maven.config` ép dùng `.mvn/settings.xml` (Maven Central) để
không bị `~/.m2/settings.xml` của máy công ty chuyển hướng sang repo nội bộ.

## 2. Package

```
vn.pam
├── PamApplication                       (pamApp) @EnableScheduling
├── config/GlobalExceptionHandler        (pamApp) mọi lỗi → { error }
├── scheduler/                           (pamApp) SeatUnlockerScheduler, TripCloserScheduler
├── web/controller/                      (pamApp) Auth, Trip, Booking, Payment, Ticket, Wallet, Review, Landing, Driver
│   └── admin/                           AdminTrip, AdminUser, AdminFleet, AdminReport
├── common/                              (pamGeneral)
│   ├── constant/BusinessRule            hằng số BR (5 phút, 5 ghế, 0.9, 60 phút, 10tr, 10 vé, 0.8 ...)
│   ├── constant/AppStatus               mọi chuỗi trạng thái (Role, Trip, Seat, Booking, Payment, ...)
│   ├── exception/BusinessException      (HttpStatus, message tiếng Việt)
│   ├── model/SuccessSdo, PatchBody      PatchBody: PUT cập nhật một phần (has/hasValue/getLong...)
│   └── util/DateUtil, OtpUtil, TextUtil, MoneyUtil
├── config/security/                     (pamGeneral) SecurityConfig, CurrentUser, AuthUser, RestSecurityHandlers
│   └── jwt/                             JwtProperties, JwtTokenProvider, JwtAuthenticationFilter
└── core/app/<domain>/                   (pamGeneral)
    ├── entity/   @Entity map đúng bảng snake_case
    ├── repo/     XxxRepo (JpaRepository) · XxxRepoCustom/Impl cho native query
    ├── model/    XxxSdi (input) / XxxSdo (output) — Java record
    ├── mapper/   @Component viết tay: entity → Sdo, ép kiểu tường minh
    └── service/  XxxService (interface) + XxxServiceImpl
```

Domain: `route`, `fleet`, `user`, `trip`, `booking`, `payment`, `ticket`, `review`, `wallet`, `notification`,
`landing`, `driver`, `admin`.

## 3. Luồng một request

```
HTTP → JwtAuthenticationFilter (đọc Bearer, nạp lại user từ DB, kiểm is_active)
     → SecurityConfig (quy tắc theo role, xem TKCT §1)
     → Controller   (nhận body/query, gọi CurrentUser.assertSelf(...) khi có userId)
     → Service      (@Transactional, kiểm BR, ném BusinessException)
     → Repo / Mapper → ResponseEntity
Lỗi → GlobalExceptionHandler → { "error": "Thông báo tiếng Việt" } (500 không lộ chi tiết)
```

## 4. Bảo mật

- Login/register trả token trong `user.token` (giữ tương thích frontend cũ). Token HS256, hạn `JWT_EXPIRATION_MINUTES`.
- `JwtTokenProvider` **dừng khởi động** nếu `JWT_SECRET` < 32 byte.
- Filter nạp lại user mỗi request → khoá tài khoản / đổi role có hiệu lực ngay, không đợi token hết hạn.
- **Chống IDOR:** API cũ nhận `userId` trong body/query; giữ nguyên hợp đồng nhưng `CurrentUser.assertSelf(userId)`
  bắt buộc `userId` trùng người trong token (`assertSelfOrAdmin` cho chỗ admin được xem hộ).
- Sai PIN / OTP / mật khẩu hiện tại → **400** (không phải 401) vì frontend coi 401 là hết phiên và đăng xuất.
- Mật khẩu & PIN: `BCryptPasswordEncoder(10)` — đọc được hash `$2b$` do bản Node cũ tạo.

## 5. Giao dịch & đồng thời

| Tình huống | Cách xử lý |
|---|---|
| Hai người giữ cùng ghế (BR-03) | `TripSeatStatusRepo.tryLockSeat` (`default` method, 2 bước native): `INSERT IGNORE` (0 nếu dòng `(trip_id, seat_id)` đã có) rồi `UPDATE … WHERE status='AVAILABLE' OR (status='LOCKED' AND locked_until <= UTC_TIMESTAMP(6))`; trả 0 dòng → 409 |
| Trừ/cộng ví (BR-09) | `UserRepo.findByIdForUpdate` (khóa bi quan `SELECT … FOR UPDATE`) trước khi đổi số dư |
| Xác nhận thanh toán 2 lần | Khóa bi quan booking + payment, kiểm trạng thái trong cùng transaction |
| Nhả ghế hết hạn (BR-01) | `SeatUnlockerScheduler` 60 giây, mỗi booking hết hạn một transaction riêng (`BookingExpiryService`) |
| Đóng bán trước 60 phút (BR-06) | `TripCloserScheduler` 5 phút, điều kiện trạng thái nằm trong `WHERE` → chạy lại an toàn |

## 6. Quy ước JPA

- `open-in-view: false`, `ddl-auto: none`, `default_batch_fetch_size: 50`, `@EntityGraph` cho đường ToOne → tránh N+1.
- Khoá ngoại: field id có `@Column(name="x_id")` + quan hệ `@ManyToOne(LAZY) @JoinColumn(insertable=false, updatable=false)` chỉ đọc.
- Thời gian `DATETIME(6)` luôn lưu UTC (`hibernate.jdbc.time_zone: UTC`) ↔ `Instant`; JSON `seat_layout_json` ↔ `@JdbcTypeCode(SqlTypes.JSON)`.
- Cột trùng từ khoá `seats.row_number` → `` @Column(name = "`row_number`") ``.
- Giá trị mặc định của DB khai báo lại bằng field initializer / `@PrePersist` (vì Hibernate insert cả cột null).

## 7. Cấu hình

`application.yml` đọc `.env` cạnh thư mục chạy lệnh (`spring.config.import: optional:file:.env[.properties]`).
Biến: `DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASSWORD, JWT_SECRET, JWT_EXPIRATION_MINUTES, PORT,
CORS_ALLOWED_ORIGINS, OTP_EXPOSE_IN_RESPONSE` — mẫu ở `source_code/backend/.env.example`.
