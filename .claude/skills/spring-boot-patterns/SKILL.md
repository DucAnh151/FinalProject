---
name: spring-boot-patterns
description: Pattern backend cho Pam Travel — Spring Boot 3.4 / Java 21, Maven multi-module pamGeneral + pamApp, controller mỏng + CurrentUser, service @Transactional ném BusinessException, record Sdi/Sdo + mapper viết tay, giữ ghế bằng upsert có điều kiện, khoá bi quan cho ví/booking/payment, scheduler, giờ VN. Dùng khi làm việc trong source_code/backend.
---

# Spring Boot Patterns (Pam Travel)

Pattern cho `source_code/backend`. Đọc cùng [.claude/rules/java-spring-style.md](../../rules/java-spring-style.md) và [tai_lieu/00_dau_vao/kien_truc/KIEN_TRUC_BACKEND.md](../../../tai_lieu/00_dau_vao/kien_truc/KIEN_TRUC_BACKEND.md).

Đường dẫn rút gọn: `G/` = `pamGeneral/src/main/java/vn/pam/`, `A/` = `pamApp/src/main/java/vn/pam/`.

## Khi nào dùng

- Thêm/sửa endpoint (`A/web/controller/**`) và service (`G/core/app/<domain>/service/`).
- Thêm/sửa entity, repo, query.
- Xử lý đồng thời (ghế, ví, thanh toán).
- Thêm/sửa scheduler (`A/scheduler/`).

## Vòng đời 1 request

```
JwtAuthenticationFilter → SecurityConfig (role) → XxxController (CurrentUser) → XxxServiceImpl (@Transactional, BR)
  → XxxRepo / XxxMapper → record XxxSdo
Lỗi bất kỳ → GlobalExceptionHandler → { "error": "..." }
```

## Controller mỏng

```java
@RestController
@RequestMapping("/api/bookings")
@Tag(name = "Bookings", description = "Giữ ghế, khai báo hành khách, hủy / hoàn thành đơn")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;
    private final CurrentUser currentUser;

    // POST /api/bookings
    @PostMapping
    @Operation(summary = "Giữ ghế 5 phút và tạo đơn PENDING (BR-01, BR-02, BR-03, BR-13)")
    public ResponseEntity<CreateBookingSdo> create(@RequestBody CreateBookingSdi sdi) {
        Long userId = currentUser.assertSelf(sdi.userId());
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.create(userId, sdi));
    }

    // PUT /api/bookings/{id}/passengers
    @PutMapping("/{id}/passengers")
    @Operation(summary = "Khai báo hành khách cho từng ghế đang giữ")
    public SuccessSdo updatePassengers(@PathVariable Long id, @RequestBody PassengersSdi sdi) {
        bookingService.updatePassengers(id, currentUser.id(), sdi);
        return SuccessSdo.ok();
    }
}
```

- `assertSelf(userId)` trả về id **thật** của người gọi — dùng giá trị trả về, không dùng `sdi.userId()` nữa.
- Không nhận `userId` → truyền `currentUser.id()` để service kiểm bản ghi thuộc người gọi.
- Không `try/catch` trong controller — để exception lên `GlobalExceptionHandler`.

## Input / output là record

```java
public record CreateBookingSdi(Long userId, Long tripId, Integer pickupStopId,
                               Integer dropoffStopId, List<Long> selectedSeatIds) {
}

public record CreateBookingSdo(boolean success, Long bookingId, String status, Instant expiresAt) {
}
```

Field `camelCase` = tên JSON frontend đọc. Response chung: `SuccessSdo.ok()` / `SuccessSdo.ok("message")` (`message` null thì bị bỏ khỏi JSON).

## Service: validate → kiểm BR → ghi

```java
@Override
@Transactional
public CreateBookingSdo create(Long userId, CreateBookingSdi sdi) {
    List<Long> seatIds = validateCreate(sdi);                  // 400 nếu thiếu / > MAX_SEATS_PER_BOOKING (BR-02)

    User user = userRepo.findById(userId)
            .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
            .orElseThrow(() -> BusinessException.forbidden("Tài khoản không khả dụng"));
    // BR-13: ADMIN không được đặt vé
    if (AppStatus.Role.ADMIN.equals(user.getRole())) {
        throw BusinessException.forbidden("Admin không được đặt vé");
    }
    ...
    Instant expiresAt = now.plus(BusinessRule.SEAT_LOCK_MINUTES, ChronoUnit.MINUTES);
    lockSeats(trip.getId(), seatIds, userId, now, expiresAt);  // BR-03, 409 nếu ghế bị giữ
    ...
}
```

Mã lỗi: `badRequest` 400 (dữ liệu sai, **sai PIN/OTP/mật khẩu hiện tại**) · `unauthorized` 401 (chỉ khi đăng nhập sai / chưa đăng nhập) · `forbidden` 403 (sai quyền, tài khoản khoá, BR-13/14/17) · `notFound` 404 · `conflict` 409 (ghế bị giữ, SĐT/email trùng).

`DataIntegrityViolationException` (vi phạm unique/FK) được `GlobalExceptionHandler` đổi thành 409 chung — nếu cần message cụ thể, kiểm trước bằng `existsBy...` (xem `UserRepo.existsByPhoneNumber`).

## Giữ ghế chống double booking (BR-01, BR-03)

```java
// TripSeatStatusRepo — MariaDB không có ON CONFLICT ... WHERE → 2 bước native
default int tryLockSeat(Long tripId, Long seatId, Instant lockedUntil, Long userId) {
    int inserted = insertLockIfAbsent(tripId, seatId, lockedUntil, userId);
    return inserted > 0 ? inserted : lockIfFree(tripId, seatId, lockedUntil, userId);
}

@Modifying
@Query(nativeQuery = true, value = """
        INSERT IGNORE INTO trip_seat_status (trip_id, seat_id, status, locked_until, locked_by_user_id)
        VALUES (:tripId, :seatId, 'LOCKED', :lockedUntil, :userId)
        """)
int insertLockIfAbsent(...);   // 0 nếu dòng (trip_id, seat_id) đã tồn tại (unique)

@Modifying
@Query(nativeQuery = true, value = """
        UPDATE trip_seat_status
           SET status = 'LOCKED', locked_until = :lockedUntil, locked_by_user_id = :userId
         WHERE trip_id = :tripId AND seat_id = :seatId
           AND (status = 'AVAILABLE'
                OR (status = 'LOCKED' AND locked_until <= UTC_TIMESTAMP(6)))
        """)
int lockIfFree(...);           // locked_until lưu UTC → so với UTC_TIMESTAMP(6)

// BookingServiceImpl
for (Long seatId : seatIds) {
    if (tripSeatStatusRepo.tryLockSeat(tripId, seatId, expiresAt, userId) == 0) {
        throw BusinessException.conflict(SEAT_LOCKED);   // rollback cả các ghế đã giữ trước đó
    }
}
```

Điều kiện trạng thái nằm **trong câu ghi** — đừng `find` rồi kiểm rồi mới `save` (hai request cùng lúc đều qua bước kiểm).

## Khoá bi quan cho ví / booking / payment (BR-09)

```java
// UserRepo
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("select u from User u where u.id = :id")
Optional<User> findByIdForUpdate(@Param("id") Long id);

// WalletServiceImpl.debit — gọi trong transaction của caller
User user = userLookup.requireForUpdate(userId);
// BR-09: số dư không được âm
if (user.balance() < amount) {
    throw BusinessException.badRequest("Số dư ví không đủ");
}
user.setWalletBalance(user.balance() - amount);
record(user, type, amount, description, bookingId);   // ghi wallet_transactions kèm balance_after
```

- Mọi thay đổi số dư đi qua `WalletService.credit/debit/topup` — không `setWalletBalance` ở chỗ khác.
- Booking/payment: `findByIdForUpdate` rồi **kiểm lại trạng thái sau khi khoá** (đơn có thể vừa được thanh toán / vừa hết hạn).

## Tiền & làm tròn

```java
// BR-08: VIP trả 80%, làm tròn HALF_UP
total = total.multiply(BusinessRule.VIP_PRICE_FACTOR);
return total.setScale(0, RoundingMode.HALF_UP).intValueExact();

// BR-04: hoàn 90% số tiền đã thanh toán, làm tròn xuống
refundAmount = BigDecimal.valueOf(paid.get().getAmount())
        .multiply(BusinessRule.REFUND_RATE)
        .setScale(0, RoundingMode.FLOOR)
        .longValue();
```

Tiền là số nguyên VNĐ; không dùng `double` cho phép tính lưu DB.

## Giờ VN

```java
Instant from = DateUtil.startOfVnDay(departureDate);      // "YYYY-MM-DD" → 00:00 giờ VN; sai định dạng → 400
Instant to   = from.plus(1, ChronoUnit.DAYS);             // [đầu ngày, +1 ngày)
Instant at   = DateUtil.parseDateTime(value);             // không offset → hiểu là giờ VN
```

SQL native nhóm theo ngày: `DATE(CONVERT_TZ(paid_at, '+00:00', '+07:00'))` (cột `DATETIME(6)` luôn lưu UTC; so với hiện tại dùng `UTC_TIMESTAMP(6)`). Hibernate `jdbc.time_zone: UTC`, Jackson `time-zone: Asia/Ho_Chi_Minh`.

## Entity & tránh N+1

```java
@Entity
@Table(name = "bookings")
@Getter
@Setter
public class Booking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "trip_id")
    private Long tripId;

    private String status = AppStatus.Booking.PENDING;      // default của DB khai báo lại

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trip_id", insertable = false, updatable = false)
    private Trip trip;                                       // chỉ đọc
}

// BookingRepo
@EntityGraph(attributePaths = {"trip.route.originProvince", "trip.route.destinationProvince"})
List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);
```

- Ghi khoá ngoại qua field id (`setTripId`), đọc qua quan hệ LAZY.
- `open-in-view: false` → mapper phải chạy **trong** service `@Transactional` (kể cả `readOnly`).
- Danh sách: `findTop50By...` hoặc `Pageable`; đừng `findAll()` bảng lớn.

## Query native trả DTO

```java
public class PaymentRepoCustomImpl implements PaymentRepoCustom {
    @PersistenceContext
    private EntityManager em;

    @Override
    @SuppressWarnings("unchecked")
    public List<RevenueByDaySdo> revenueByDaySince(Instant since) {
        List<Object[]> rows = em.createNativeQuery(SQL)
                .setParameter("status", AppStatus.Payment.SUCCESS)
                .setParameter("since", since)
                .getResultList();
        return rows.stream()
                .map(r -> new RevenueByDaySdo(String.valueOf(r[0]), ((Number) r[1]).longValue(), ((Number) r[2]).intValue()))
                .toList();
    }
}
```

`XxxRepo extends JpaRepository<Xxx, Long>, XxxRepoCustom`. Luôn `setParameter`, `CAST` kiểu trong SQL để ép kiểu `Number` an toàn.

## Mapper viết tay

```java
@Component
public class WalletMapper {
    public WalletTxnSdo toSdo(WalletTransaction t) {
        return new WalletTxnSdo(t.getId(), t.getType(), t.getAmount(), t.getBalanceAfter(),
                t.getDescription(), t.getBookingId(), t.getCreatedAt());
    }
}
```

Không trả `passwordHash`, `paymentPin` ra Sdo.

## Cập nhật một phần (PUT)

```java
// AdminUserController
@PutMapping("/{id}")
public AdminUserSdo update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
    return adminUserService.update(id, new PatchBody(body));
}

// AdminUserServiceImpl.update(Long userId, PatchBody body)
if (body.has("fullName")) {
    String fullName = trimToNull(body.getString("fullName"));
    if (fullName == null) {
        throw BusinessException.badRequest("Họ tên là bắt buộc");
    }
    ...
}
```

`PatchBody.has(key)` = có gửi field (kể cả null); `hasValue(key)` = có gửi và khác null/rỗng.

## Scheduler

```java
/** BR-06: mỗi 5 phút đóng bán (OPEN → CLOSED) các chuyến khởi hành trong 60 phút tới. */
@Slf4j
@Component
@RequiredArgsConstructor
public class TripCloserScheduler {

    private static final long INTERVAL_MS = 5 * 60_000L;

    private final TripService tripService;

    @Scheduled(fixedDelay = INTERVAL_MS, initialDelay = 0)
    public void run() {
        try {
            int closed = tripService.closeUpcomingTrips();
            if (closed > 0) {
                log.info("[TripCloser] Đóng {} chuyến sắp khởi hành", closed);
            }
        } catch (RuntimeException e) {
            log.error("[TripCloser] Lỗi: {}", e.getMessage());
        }
    }
}
```

- Logic + transaction ở service; scheduler chỉ gọi và log.
- Xử lý nhiều bản ghi → mỗi bản ghi 1 transaction qua bean service khác (`SeatUnlockerScheduler` → `BookingExpiryService.expireBooking(id, now)`), bắt lỗi từng bản ghi.
- `@EnableScheduling` đã bật ở `PamApplication`.

## Những điều KHÔNG làm

- **Không** trả entity JPA từ controller.
- **Không** để logic/repo trong controller; không `@Autowired` field.
- **Không** bỏ `currentUser.assertSelf(...)` khi API nhận `userId`.
- **Không** trả 401 cho sai PIN/OTP/mật khẩu hiện tại.
- **Không** `ZoneId.systemDefault()`, `LocalDate.atStartOfDay()` không zone.
- **Không** nối chuỗi vào JPQL/SQL.
- **Không** bật `ddl-auto: update` hay chạy lệnh ghi DB — đổi schema theo skill `db-change`.
- **Không** log PIN/OTP/password/token; không `System.out.println`.
- **Không** nói "đã test" khi chỉ `mvn compile`/`package` (chưa có `src/test`).
