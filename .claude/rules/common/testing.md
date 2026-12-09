# Yêu cầu Testing

## Thực tế dự án: chưa có hạ tầng test

Backend Java không có `src/test`, không test dependency; frontend không có test runner, không `test` script. Vì vậy **test không chặn merge** ở dự án này, và tuyệt đối không được báo "đã test" khi chỉ đọc code hoặc chỉ compile/build sạch.

Kiểm thử hiện là **thủ công** theo kịch bản [tai_lieu/05_kiem_thu/KE_HOACH_KIEM_THU.md](../../../tai_lieu/05_kiem_thu/KE_HOACH_KIEM_THU.md); lỗi ghi vào `NHAT_KY_LOI.md`. Mẫu test frontend: [javascript/testing.md](../javascript/testing.md).

## Cách verify thay thế (bắt buộc làm trước khi báo xong)

1. **Review tĩnh** — đọc lại toàn bộ luồng vừa sửa, `grep` các call site bị ảnh hưởng.
2. **Kiểm compile** — backend: `mvn -B -q compile` trong `source_code/backend` (`JAVA_HOME` = JDK 21); frontend: `npm run build` trong `source_code/frontend`.
3. **Đối sánh BR** — mở `tai_lieu/00_dau_vao/BRD.md` §5 (và `tai_lieu/02_giai_phap/GIAI_PHAP_THIET_KE.md` §5 nếu đụng hành vi đã đổi so với bản Express), xác nhận từng rule liên quan được code đúng.
4. **Liệt kê bước user tự thử** — nêu rõ endpoint (Swagger `http://localhost:3001/swagger-ui.html`) / URL UI, tài khoản role nào, dữ liệu mẫu, kết quả mong đợi (mã HTTP + `error`). Báo cáo phải có mục này nếu thay đổi chạm luồng chạy được.

Nói rõ trong báo cáo đâu là điều đã **verify** và đâu là điều mới **review tĩnh**.

## Khi user yêu cầu viết test

Thứ tự ưu tiên (giá trị cao nhất trước):

1. **Logic nghiệp vụ thuần** — tính phí hủy (BR-04, `BookingServiceImpl.cancel`), giá VIP (BR-08, `calcTotal`), điều kiện lên VIP (BR-07, `LoyaltyServiceImpl`), giới hạn ghế (BR-02). Không cần DB, dễ sai nhất → JUnit 5 + Mockito (đã có sẵn khi thêm `spring-boot-starter-test`).
2. **Tiện ích dùng chung** — `common/util/*` (`DateUtil`, `OtpUtil`, `MoneyUtil`), `CurrentUser`.
3. **Endpoint** booking / payment / wallet — `@SpringBootTest` + `MockMvc` với database test **riêng**, không bao giờ chạy trên `pam_travel` thật.
4. **Frontend** — composable/view có timer/polling: kiểm cleanup (Vitest, xem `javascript/testing.md`).

Thêm test là thêm dependency (`spring-boot-starter-test`, `vitest`) + thư mục `src/test` → hỏi user trước.

## TDD khi làm logic nghiệp vụ mới

Nếu đang viết hàm tính toán nghiệp vụ và đã có test runner:

1. Viết test trước (RED — fail).
2. Chạy → phải FAIL.
3. Implement tối thiểu để pass (GREEN).
4. Chạy → phải PASS.
5. Refactor.

Không áp TDD cho việc dựng UI hay sửa endpoint CRUD đơn giản — không đáng chi phí ở giai đoạn này.

## Khi test fail

1. Kiểm tra test isolation (test này có phụ thuộc test khác / dữ liệu seed không?).
2. Verify mock đã đúng chưa.
3. Sửa **implementation**, KHÔNG sửa test — trừ khi chứng minh được test sai.

## Cấu trúc test (AAA Pattern)

Arrange → Act → Assert:

```java
@Test
@DisplayName("Hoàn 90% làm tròn xuống khi hủy vé đã thanh toán (BR-04)")
void refundNinetyPercentFloor() {
    // Arrange
    BigDecimal total = BigDecimal.valueOf(333_333);

    // Act
    long refund = total.multiply(BusinessRule.REFUND_RATE).setScale(0, RoundingMode.FLOOR).longValue();

    // Assert
    assertEquals(299_999, refund);
}
```

(Ví dụ minh hoạ — muốn test được gọn, tách phép tính trong service ra method/tiện ích thuần trước.)

## Đặt tên test

Mô tả hành vi, kèm mã BR khi là rule nghiệp vụ:

```java
@DisplayName("Không cho đặt quá 5 ghế trong 1 lần (BR-02)")
@DisplayName("Trả 403 khi ADMIN gọi POST /api/bookings (BR-13)")
@DisplayName("Nhả ghế về AVAILABLE khi lock quá 5 phút (BR-01)")
```

Tránh tên kiểu `test1`, `should work`, `correct case`.
