---
paths:
  - "source_code/backend/**"
---
# Quy tắc backend Java / Spring Boot (riêng cho dự án)

Áp dụng cho `source_code/backend`. Rút ra từ code đang có — khi nghi ngờ, mở file cùng loại trong cùng domain và làm theo. Kiến trúc chi tiết: [tai_lieu/00_dau_vao/kien_truc/KIEN_TRUC_BACKEND.md](../../tai_lieu/00_dau_vao/kien_truc/KIEN_TRUC_BACKEND.md).

Đường dẫn rút gọn: `G/` = `pamGeneral/src/main/java/vn/pam/`, `A/` = `pamApp/src/main/java/vn/pam/`.

## Module & package

| Đặt gì | Ở đâu |
|---|---|
| Entity, repo, Sdi/Sdo, mapper, service | `G/core/app/<domain>/{entity,repo,model,mapper,service}` |
| Hằng số BR / trạng thái | `G/common/constant/BusinessRule.java`, `AppStatus.java` |
| Exception, model chung, tiện ích | `G/common/{exception,model,util}` (`BusinessException`, `SuccessSdo`, `PatchBody`, `DateUtil`, `MoneyUtil`, `OtpUtil`, `TextUtil`) |
| Security | `G/config/security/` (`SecurityConfig`, `CurrentUser`, `AuthUser`, `RestSecurityHandlers`, `jwt/`) |
| Controller | `A/web/controller/` (admin: `A/web/controller/admin/`) |
| Scheduler | `A/scheduler/` |
| Xử lý lỗi toàn cục | `A/config/GlobalExceptionHandler.java` |

Domain hiện có: `route`, `fleet`, `user`, `trip`, `booking`, `payment`, `ticket`, `review`, `wallet`, `notification`, `landing`, `driver`, `admin`. Thuộc domain đã có → thêm vào đó, đừng tạo domain mới.

## Đặt tên

- `XxxRepo` (interface `JpaRepository<Xxx, Long>`, có `@Repository`); query phức tạp/native trả DTO → `XxxRepoCustom` + `XxxRepoCustomImpl` (dùng `EntityManager`, xem `PaymentRepoCustomImpl`).
- `XxxSdi` = input (request body), `XxxSdo` = output — đều là **Java `record`**, field `camelCase` đúng tên JSON frontend đang dùng.
- `XxxService` (interface, Javadoc ngắn cho method có nghĩa nghiệp vụ) + `XxxServiceImpl` (`@Service`).
- Mapper: `XxxMapper` `@Component` viết tay (`toSdo(...)`), **không** dùng MapStruct.
- Controller: `XxxController`; admin: `AdminXxxController`.

## Controller

```java
@RestController
@RequestMapping("/api/wallet")
@Tag(name = "Wallet", description = "Số dư ví, lịch sử giao dịch, nạp tiền qua OTP")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;
    private final CurrentUser currentUser;

    // GET /api/wallet/{userId}
    @GetMapping("/{userId}")
    @Operation(summary = "Số dư + 50 giao dịch gần nhất")
    public WalletSdo getWallet(@PathVariable Long userId) {
        return walletService.getWallet(currentUser.assertSelfOrAdmin(userId));
    }
}
```

- Mỏng: nhận tham số → kiểm sở hữu bằng `CurrentUser` → gọi 1 method service → trả record. **Không** logic nghiệp vụ, không gọi repo trực tiếp.
- Mỗi handler: dòng comment `// METHOD /api/...` + `@Operation(summary = "<tiếng Việt, kèm mã BR nếu có>")`.
- Tạo mới → `ResponseEntity.status(HttpStatus.CREATED).body(...)`; còn lại trả thẳng record/`List`.
- Body tuỳ chọn: `@RequestBody(required = false)` + giá trị mặc định (xem `BookingController.EMPTY_ACTION`).
- PUT cập nhật một phần (cần phân biệt "không gửi" với "gửi null") → `@RequestBody Map<String, Object>` + `new PatchBody(body)` (xem `AdminUserController.update`).
- Inject bằng constructor qua `@RequiredArgsConstructor` + field `private final`. Không `@Autowired` field.

## Kiểm quyền (BẮT BUỘC)

JWT là thật: nằm trong **cookie HttpOnly `pam_token`** (không còn header Bearer, response không còn `token`); `JwtAuthenticationFilter` nạp lại user từ DB mỗi request và so claim `ver` với `users.token_version` (khoá tài khoản / đổi role / đăng xuất / đổi mật khẩu có hiệu lực ngay). Sai mật khẩu/PIN dùng `AttemptLimiter` (5 lần → khoá 15 phút, `BusinessException.tooManyRequests` → 429); OTP qua `OtpService` (hash, 1 lần). Ghi cookie qua `AuthCookie`.

- API nhận `userId` (body/query/path) → `currentUser.assertSelf(userId)` (khác người trong token → 403), dùng **giá trị trả về** làm userId thật. Chỗ admin được xem hộ → `assertSelfOrAdmin`.
- API không nhận `userId` → `currentUser.id()`; service phải kiểm bản ghi thuộc user đó (vd. `updatePassengers(id, currentUser.id(), sdi)`).
- Quy tắc theo role (đường dẫn công khai, `/api/admin/**`, `/api/driver/**`...) nằm ở `SecurityConfig.filterChain`. Thêm path mới ngoài các nhóm đó → cân nhắc thêm `requestMatchers` và cập nhật `tai_lieu/04_thiet_ke/TKCT.md` §1.
- BR theo role (BR-10, BR-13, BR-14, BR-17) kiểm trong **service** bằng `role` đọc từ DB, không tin client.

## Service

```java
@Override
@Transactional
public User debit(Long userId, long amount, String type, String description, Long bookingId) {
    User user = userLookup.requireForUpdate(userId);
    // BR-09: số dư không được âm
    if (user.balance() < amount) {
        throw BusinessException.badRequest("Số dư ví không đủ");
    }
    ...
}
```

- Validate input ở đầu method, ném `BusinessException.badRequest/forbidden/notFound/conflict/unauthorized("<tiếng Việt>")`. Không trả `null`/mã lỗi tự chế.
- Message lặp lại → hằng `private static final String` trong class (`BOOKING_NOT_FOUND`, `SEAT_LOCKED`).
- `@Transactional` cho method ghi; `@Transactional(readOnly = true)` cho method đọc. `BusinessException` là `RuntimeException` → ném ra là rollback toàn bộ.
- Lấy bản ghi hoặc 404 qua helper (`UserLookup.require/requireForUpdate`) thay vì lặp `orElseThrow` khắp nơi.
- Logic dùng chung giữa domain → service riêng (`BookingConfirmService`, `LoyaltyService`, `WalletService.credit/debit`), gọi qua interface. Không copy-paste.

## Đồng thời & tiền (BR-03, BR-09)

| Tình huống | Cách làm đang dùng |
|---|---|
| Giữ ghế | `TripSeatStatusRepo.tryLockSeat(...)` — `default` method 2 bước native: `INSERT IGNORE` (trả 0 nếu dòng `(trip_id, seat_id)` đã có) rồi `UPDATE … WHERE status='AVAILABLE' OR (status='LOCKED' AND locked_until <= UTC_TIMESTAMP(6))`; trả `0` → `BusinessException.conflict(...)` (409). **Không** check-trước-ghi-sau. |
| Đổi số dư ví | `UserRepo.findByIdForUpdate` (`@Lock(PESSIMISTIC_WRITE)`) qua `UserLookup.requireForUpdate`, rồi `WalletService.credit/debit` (ghi kèm `wallet_transactions`) |
| Xác nhận thanh toán / hủy / hết hạn booking | `BookingRepo.findByIdForUpdate`, `PaymentRepo.findByIdForUpdate`, rồi **kiểm lại trạng thái sau khi khoá** |
| Job xử lý nhiều bản ghi | Mỗi bản ghi 1 transaction riêng qua service (`BookingExpiryService.expireBooking`), lỗi 1 bản ghi không chặn bản khác |

Tiền là số nguyên VNĐ (`Integer`/`Long`). Nhân hệ số BR bằng `BigDecimal` với `RoundingMode` tường minh (BR-08 `HALF_UP`, BR-04 làm tròn xuống) — xem `BookingServiceImpl.calcTotal`, `cancel`.

## Entity & JPA

- `@Entity @Table(name = "<bảng snake_case>") @Getter @Setter`. Field `camelCase` → cột `snake_case` theo naming strategy mặc định; khoá ngoại khai báo `@Column(name = "x_id") private Long xId;` tường minh.
- Quan hệ chỉ đọc: `@ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "x_id", insertable = false, updatable = false)`. Ghi bằng field id, không bằng object.
- `@Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;`.
- `DATETIME(6)` (luôn lưu UTC) ↔ `Instant`; `JSON` ↔ `@JdbcTypeCode(SqlTypes.JSON)`.
- Cột trùng từ khoá MariaDB (`seats.row_number`) → bọc backtick trong SQL, entity `` @Column(name = "`row_number`") ``.
- Giá trị mặc định của DB phải khai báo lại bằng field initializer (`private String status = AppStatus.Booking.PENDING;`) hoặc `@PrePersist` — Hibernate insert cả cột null.
- Tránh N+1: `@EntityGraph(attributePaths = {...})` trên method repo cho đường ToOne; `default_batch_fetch_size: 50` lo phần còn lại. `open-in-view: false` → mọi truy cập LAZY phải nằm trong service `@Transactional`, mapper gọi trong service.
- Danh sách lớn phải giới hạn (`findTop50By...`, `Pageable`).
- Đổi entity = đổi schema → phải có file SQL (skill `db-change`). `ddl-auto: none`, **không** bật `update`/`create`.

## Query

- Ưu tiên derived query (`findByTripIdAndSeatIdIn`) → JPQL `@Query` → native `@Query(nativeQuery = true)` / `RepoCustomImpl`.
- **Luôn** tham số hoá (`:param` + `@Param` hoặc `setParameter`). Không nối chuỗi vào SQL/JPQL.
- Câu ghi: `@Modifying` + `@Query`, gọi trong service `@Transactional`.
- Tính "ngày" theo giờ VN trong SQL: `CONVERT_TZ(col, '+00:00', '+07:00')` (offset cố định, không cần bảng time zone — xem `PaymentRepoCustomImpl`); so với thời điểm hiện tại dùng `UTC_TIMESTAMP(6)`, không `now()`.

## Ngày giờ — luôn giờ VN

- `"YYYY-MM-DD"` từ client → `DateUtil.startOfVnDay(date)`; chuỗi ngày-giờ → `DateUtil.parseDateTime(value)` (không offset = giờ VN). Cả hai đã ném 400 khi sai định dạng.
- Không `LocalDate.atStartOfDay()` không zone, không `ZoneId.systemDefault()`, không `new Date()`.
- Jackson trả `Instant` dạng ISO (`write-dates-as-timestamps: false`).

## Hằng số & trạng thái

- Số đến từ BR → `BusinessRule.java` có Javadoc `/** BR-xx: ... */`. Frontend dùng cùng giá trị → cập nhật `source_code/frontend/src/constants/businessRules.js` cùng lúc; công thức có bản SQL → cập nhật `source_code/sql/congthuctinhtoan/`.
- Chuỗi trạng thái → `AppStatus.<Nhóm>.<GIÁ_TRỊ>`. Không viết literal `"PENDING"` trong service (ngoại lệ: native SQL).

## Lỗi & log

- `GlobalExceptionHandler` chuyển mọi lỗi thành `{ "error": "..." }`; 500 luôn là `"Lỗi server"`, chi tiết chỉ ở log. Không tự `try/catch` trong controller để dựng response lỗi.
- Log bằng `@Slf4j`, prefix module: `log.error("[SeatUnlocker] Lỗi: {}", e.getMessage())`. Dùng placeholder `{}`, không nối chuỗi.
- Không log password, PIN, OTP, token, hash. Không `System.out.println`.
- Sai PIN / OTP / mật khẩu hiện tại → `badRequest` (400), **không** `unauthorized` — 401 làm frontend tự đăng xuất.

## Scheduler

`@Component` trong `A/scheduler/`, `@Scheduled(fixedDelay = INTERVAL_MS, initialDelay = 0)`, hằng `INTERVAL_MS`. Thân job bọc `try/catch (RuntimeException e)` + log `[TênJob]`; logic + transaction nằm ở service. Điều kiện trạng thái đặt trong `WHERE` → chạy lại không sai dữ liệu.

## Cấu hình & secret

- Cấu hình ở `pamApp/src/main/resources/application.yml`, đọc biến từ `source_code/backend/.env` (`spring.config.import: optional:file:.env[.properties]`). Không hard-code host/port/password/secret.
- Thêm biến môi trường → cập nhật `source_code/backend/.env.example` (tên + giá trị mẫu không bí mật) và `tai_lieu/06_ban_giao/HUONG_DAN_CAI_DAT.md`.
- Không đọc/ghi nội dung `.env` thật.

## Verify

```powershell
cd source_code\backend
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.11"
mvn -B -q compile                # nhanh
mvn -B -DskipTests package       # đủ, ra pamApp\target\pam-travel.jar
```

Chưa có `src/test` → compile sạch **không** đồng nghĩa "đã test". Báo cáo phải tách "đã compile" và "review tĩnh", kèm bước user tự thử (Swagger `/swagger-ui.html` hoặc UI).
