package vn.pam.core.app.booking.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.common.constant.BusinessRule;
import vn.pam.common.exception.BusinessException;
import vn.pam.common.model.PageSdo;
import vn.pam.common.util.ImageFileUtil;
import vn.pam.common.util.MoneyUtil;
import vn.pam.common.util.PageUtil;
import vn.pam.core.app.booking.entity.Booking;
import vn.pam.core.app.booking.entity.Complaint;
import vn.pam.core.app.booking.mapper.ComplaintMapper;
import vn.pam.core.app.booking.model.ComplaintApproveSdi;
import vn.pam.core.app.booking.model.ComplaintCreateSdi;
import vn.pam.core.app.booking.model.ComplaintRejectSdi;
import vn.pam.core.app.booking.model.ComplaintSdo;
import vn.pam.core.app.booking.repo.BookingRepo;
import vn.pam.core.app.booking.repo.ComplaintRepo;
import vn.pam.core.app.notification.service.NotificationService;
import vn.pam.core.app.payment.entity.Payment;
import vn.pam.core.app.payment.entity.Refund;
import vn.pam.core.app.payment.repo.RefundRepo;
import vn.pam.core.app.user.entity.User;
import vn.pam.core.app.user.service.LoyaltyService;
import vn.pam.core.app.wallet.service.WalletService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static vn.pam.common.util.TextUtil.isBlank;

@Slf4j
@Service
@RequiredArgsConstructor
public class ComplaintServiceImpl implements ComplaintService {

    private static final String BOOKING_NOT_FOUND = "Không tìm thấy đơn đặt vé";
    private static final String COMPLAINT_NOT_FOUND = "Không tìm thấy khiếu nại";
    private static final String ALREADY_HANDLED = "Khiếu nại đã được xử lý";
    private static final Set<String> TYPES = Set.of(AppStatus.ComplaintType.PAID_BUT_PENDING,
            AppStatus.ComplaintType.TRIP_CANCELLED_BY_OPERATOR, AppStatus.ComplaintType.FORCE_MAJEURE);

    private final ComplaintRepo complaintRepo;
    private final BookingRepo bookingRepo;
    private final RefundRepo refundRepo;
    private final BookingReleaser bookingReleaser;
    private final WalletService walletService;
    private final LoyaltyService loyaltyService;
    private final NotificationService notificationService;
    private final ComplaintMapper complaintMapper;

    @Override
    @Transactional
    public ComplaintSdo create(Long userId, ComplaintCreateSdi sdi) {
        if (sdi == null || sdi.bookingId() == null) {
            throw BusinessException.badRequest("Thiếu mã đơn đặt vé");
        }
        if (sdi.type() == null || !TYPES.contains(sdi.type())) {
            throw BusinessException.badRequest("Loại khiếu nại không hợp lệ");
        }
        String reason = sdi.reason() == null ? "" : sdi.reason().trim();
        if (reason.isEmpty()) {
            throw BusinessException.badRequest("Vui lòng nhập lý do khiếu nại");
        }
        if (reason.length() > BusinessRule.COMPLAINT_REASON_MAX) {
            throw BusinessException.badRequest("Lý do tối đa " + BusinessRule.COMPLAINT_REASON_MAX + " ký tự");
        }
        // Khoá đơn: hai request song song của cùng đơn không cùng qua được kiểm "đã có khiếu nại PENDING"
        Booking booking = bookingRepo.findByIdForUpdate(sdi.bookingId())
                .orElseThrow(() -> BusinessException.notFound(BOOKING_NOT_FOUND));
        if (!booking.getUserId().equals(userId)) {
            throw BusinessException.forbidden("Bạn không có quyền khiếu nại đơn này");
        }
        if (complaintRepo.existsByBookingIdAndStatus(booking.getId(), AppStatus.Complaint.PENDING)) {
            throw BusinessException.conflict("Đơn này đã có khiếu nại đang chờ xử lý");
        }
        Integer claimed = checkEligibility(booking, sdi);
        // Ảnh minh chứng chuyển khoản là bắt buộc với PAID_BUT_PENDING; hai loại còn lại tuỳ chọn
        String image = ImageFileUtil.validatePathOrNull(sdi.imageUrl());
        if (image == null && AppStatus.ComplaintType.PAID_BUT_PENDING.equals(sdi.type())) {
            throw BusinessException.badRequest("Vui lòng đính kèm ảnh chứng từ đã thanh toán");
        }

        Complaint c = new Complaint();
        c.setBookingId(booking.getId());
        c.setUserId(userId);
        c.setType(sdi.type());
        c.setReason(reason);
        c.setImageUrl(image);
        c.setClaimedAmount(claimed);
        c.setBooking(booking);
        complaintRepo.save(c);
        log.info("[Complaint] Khách {} gửi khiếu nại {} cho đơn {} loại {}", userId, c.getId(), booking.getId(), c.getType());
        return complaintMapper.toSdo(c);
    }

    /** Kiểm điều kiện theo loại (BR-20, D-4); trả số tiền khách khai (chỉ PAID_BUT_PENDING, ngược lại null). */
    private Integer checkEligibility(Booking booking, ComplaintCreateSdi sdi) {
        String tripStatus = booking.getTrip().getStatus();
        switch (sdi.type()) {
            case AppStatus.ComplaintType.PAID_BUT_PENDING -> {
                // D-10: đơn đã bị hủy do hết hạn giữ ghế mà khách có giao dịch thanh toán cổng ngoài cũng được khiếu nại
                boolean pending = AppStatus.Booking.PENDING.equals(booking.getStatus());
                boolean expiredPaid = isExpiredWithExternalPayment(booking)
                        && !complaintRepo.existsByBookingIdAndStatus(booking.getId(), AppStatus.Complaint.APPROVED);
                if (!pending && !expiredPaid) {
                    throw BusinessException.badRequest("Chỉ khiếu nại loại này khi vé đang chờ thanh toán hoặc đã bị hủy do hết hạn giữ ghế sau khi bạn đã thanh toán");
                }
                Integer claimed = sdi.claimedAmount();
                if (claimed == null || claimed <= 0) {
                    throw BusinessException.badRequest("Vui lòng nhập số tiền bạn đã thanh toán");
                }
                if (claimed > booking.getTotalAmount()) {
                    throw BusinessException.badRequest("Số tiền đã thanh toán không được vượt giá trị đơn");
                }
                return claimed;
            }
            case AppStatus.ComplaintType.TRIP_CANCELLED_BY_OPERATOR -> {
                if (!AppStatus.Trip.CANCELLED.equals(tripStatus)) {
                    throw BusinessException.badRequest("Chuyến xe này không bị hủy");
                }
                requirePaidConfirmed(booking);
            }
            default -> {
                if (AppStatus.Trip.COMPLETED.equals(tripStatus)) {
                    throw BusinessException.badRequest("Chuyến xe đã hoàn thành, không thể khiếu nại hủy vé");
                }
                if (booking.getTickets().stream().anyMatch(t -> AppStatus.Ticket.USED.equals(t.getStatus()))) {
                    throw BusinessException.badRequest("Vé đã sử dụng, không thể khiếu nại");
                }
                requirePaidConfirmed(booking);
            }
        }
        return null;
    }

    /**
     * D-10: đơn đã CANCELLED, không phải tiền mặt, có giao dịch qua cổng ngoài (không phải ví) nhưng chưa có SUCCESS —
     * tức đơn bị job hết hạn hủy trong lúc khách có thể đã chuyển tiền.
     */
    private static boolean isExpiredWithExternalPayment(Booking booking) {
        if (!AppStatus.Booking.CANCELLED.equals(booking.getStatus())
                || AppStatus.PaymentMethod.CASH.equals(booking.getPaymentMethod())) {
            return false;
        }
        boolean hasExternal = booking.getPayments().stream().anyMatch(p ->
                !AppStatus.Gateway.CASH.equals(p.getGateway()) && !AppStatus.Gateway.WALLET.equals(p.getGateway()));
        return hasExternal && paidAmount(booking) == 0;
    }

    @Override
    @Transactional(readOnly = true)
    public Set<Long> complainableBookingIds(List<Booking> bookings) {
        if (bookings.isEmpty()) {
            return Set.of();
        }
        List<Long> ids = bookings.stream().map(Booking::getId).toList();
        Set<Long> open = Set.copyOf(complaintRepo.findBookingIdsByStatuses(ids, List.of(AppStatus.Complaint.PENDING)));
        Set<Long> approved = Set.copyOf(complaintRepo.findBookingIdsByStatuses(ids, List.of(AppStatus.Complaint.APPROVED)));
        return bookings.stream()
                .filter(b -> !open.contains(b.getId()) && canComplain(b, approved.contains(b.getId())))
                .map(Booking::getId)
                .collect(java.util.stream.Collectors.toSet());
    }

    /** Khớp checkEligibility: có ít nhất 1 trong 3 loại BR-20 hợp lệ. */
    private static boolean canComplain(Booking b, boolean alreadyApproved) {
        String tripStatus = b.getTrip().getStatus();
        switch (b.getStatus()) {
            case AppStatus.Booking.PENDING:
                return !b.isCashPending();
            case AppStatus.Booking.CANCELLED:
                return !alreadyApproved && isExpiredWithExternalPayment(b);
            case AppStatus.Booking.CONFIRMED:
                if (paidAmount(b) <= 0) {
                    return false;
                }
                if (AppStatus.Trip.CANCELLED.equals(tripStatus)) {
                    return true;
                }
                return !AppStatus.Trip.COMPLETED.equals(tripStatus)
                        && b.getTickets().stream().noneMatch(t -> AppStatus.Ticket.USED.equals(t.getStatus()));
            default:
                return false;
        }
    }

    private void requirePaidConfirmed(Booking booking) {
        if (!AppStatus.Booking.CONFIRMED.equals(booking.getStatus()) || paidAmount(booking) <= 0) {
            throw BusinessException.badRequest("Chỉ khiếu nại loại này với vé đã thanh toán và được xác nhận");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<ComplaintSdo> mine(Long userId) {
        return complaintRepo.findTop50ByUserIdOrderByCreatedAtDescIdDesc(userId).stream()
                .map(complaintMapper::toSdo).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageSdo<ComplaintSdo> list(Integer page, Integer size, String q, String status) {
        int p = PageUtil.page(page);
        int s = PageUtil.size(size);
        Page<Complaint> result = complaintRepo.searchForAdmin(PageUtil.orEmpty(status), PageUtil.likePattern(q), PageUtil.of(p, s));
        return PageSdo.of(result, result.map(complaintMapper::toSdo).getContent(), p, s);
    }

    @Override
    @Transactional(readOnly = true)
    public ComplaintSdo detail(Long id) {
        return complaintMapper.toDetailSdo(complaintRepo.findWithDetailById(id)
                .orElseThrow(() -> BusinessException.notFound(COMPLAINT_NOT_FOUND)));
    }

    @Override
    @Transactional
    public ComplaintSdo approve(Long adminId, Long id, ComplaintApproveSdi sdi) {
        if (sdi == null || sdi.refundAmount() == null || sdi.refundAmount() <= 0) {
            throw BusinessException.badRequest("Số tiền hoàn phải lớn hơn 0");
        }
        String note = trimNote(sdi.adminNote(), false);
        Complaint c = lockPending(id);
        // Khoá đơn rồi kiểm lại trạng thái (BR-03): tránh hoàn tiền chồng với hủy vé / thanh toán đang diễn ra
        Booking booking = bookingRepo.findByIdForUpdate(c.getBookingId())
                .orElseThrow(() -> BusinessException.notFound(BOOKING_NOT_FOUND));
        long cap = refundCap(c, booking);
        if (sdi.refundAmount() > cap) {
            throw BusinessException.badRequest("Số tiền hoàn tối đa là " + MoneyUtil.format(cap) + "đ");
        }
        long amount = sdi.refundAmount();

        User customer = walletService.credit(c.getUserId(), amount, AppStatus.WalletTxn.REFUND,
                "Hoàn tiền theo khiếu nại #" + c.getId() + " (đơn #" + booking.getId() + ")", booking.getId());
        recordRefund(booking, amount);
        // D-8 (BR-07): đơn CONFIRMED đã được cộng vé → trừ lại; đơn PENDING chưa cộng nên không trừ
        if (AppStatus.Booking.CONFIRMED.equals(booking.getStatus())) {
            loyaltyService.removeTickets(customer, booking.getBookingSeats().size());
        }
        // Đơn còn hiệu lực (PENDING/CONFIRMED — đã kiểm ở refundCap) → hủy + nhả ghế, dùng lại logic hủy sẵn có
        // D-10: đơn đã CANCELLED do hết hạn giữ ghế thì ghế đã được nhả — không nhả lần nữa (tránh nhả nhầm ghế người khác vừa giữ)
        if (!AppStatus.Booking.CANCELLED.equals(booking.getStatus())) {
            bookingReleaser.release(booking);
        }

        c.setStatus(AppStatus.Complaint.APPROVED);
        c.setRefundAmount(sdi.refundAmount());
        c.setAdminNote(note);
        c.setHandledBy(adminId);
        c.setHandledAt(Instant.now());
        notificationService.notifyUser(c.getUserId(), AppStatus.NotificationType.COMPLAINT, "Khiếu nại được chấp nhận",
                "Khiếu nại #" + c.getId() + " (đơn #" + booking.getId() + ") đã được chấp nhận. Đã hoàn "
                        + MoneyUtil.format(amount) + "đ vào ví." + (note == null ? "" : " Ghi chú: " + note));
        log.info("[Complaint] Admin {} duyệt khiếu nại {} hoàn {}đ", adminId, c.getId(), amount);
        return complaintMapper.toSdo(c);
    }

    @Override
    @Transactional
    public ComplaintSdo reject(Long adminId, Long id, ComplaintRejectSdi sdi) {
        String note = trimNote(sdi == null ? null : sdi.adminNote(), true);
        Complaint c = lockPending(id);
        c.setStatus(AppStatus.Complaint.REJECTED);
        c.setAdminNote(note);
        c.setHandledBy(adminId);
        c.setHandledAt(Instant.now());
        notificationService.notifyUser(c.getUserId(), AppStatus.NotificationType.COMPLAINT, "Khiếu nại bị từ chối",
                "Khiếu nại #" + c.getId() + " (đơn #" + c.getBookingId() + ") đã bị từ chối. Lý do: " + note);
        log.info("[Complaint] Admin {} từ chối khiếu nại {}", adminId, c.getId());
        return complaintMapper.toSdo(c);
    }

    /** Khoá dòng khiếu nại và kiểm lại trạng thái PENDING sau khi khoá. */
    private Complaint lockPending(Long id) {
        Complaint c = complaintRepo.findByIdForUpdate(id)
                .orElseThrow(() -> BusinessException.notFound(COMPLAINT_NOT_FOUND));
        if (!AppStatus.Complaint.PENDING.equals(c.getStatus())) {
            throw BusinessException.conflict(ALREADY_HANDLED);
        }
        return c;
    }

    /** Trần số tiền hoàn: PAID_BUT_PENDING = số khách khai; loại khác = tổng đã thanh toán (SUCCESS). Kiểm lại trạng thái đơn. */
    private long refundCap(Complaint c, Booking booking) {
        boolean paidButPending = AppStatus.ComplaintType.PAID_BUT_PENDING.equals(c.getType());
        // D-10: PAID_BUT_PENDING chấp nhận cả đơn đã CANCELLED do hết hạn giữ ghế
        boolean statusOk = paidButPending
                ? AppStatus.Booking.PENDING.equals(booking.getStatus()) || AppStatus.Booking.CANCELLED.equals(booking.getStatus())
                : AppStatus.Booking.CONFIRMED.equals(booking.getStatus());
        if (!statusOk) {
            throw BusinessException.conflict("Đơn #" + booking.getId() + " đã đổi trạng thái ("
                    + booking.getStatus() + "), không còn phù hợp để hoàn tiền theo loại khiếu nại này — hãy từ chối");
        }
        if (paidButPending) {
            return c.getClaimedAmount() == null ? 0 : c.getClaimedAmount();
        }
        return paidAmount(booking);
    }

    private static long paidAmount(Booking booking) {
        return booking.getPayments().stream()
                .filter(p -> AppStatus.Payment.SUCCESS.equals(p.getStatus()))
                .mapToLong(p -> p.getAmount() == null ? 0 : p.getAmount())
                .sum();
    }

    /** Ghi refunds COMPLETED; payment_id = giao dịch SUCCESS (hoặc giao dịch gần nhất, hoặc null nếu chưa có). */
    private void recordRefund(Booking booking, long amount) {
        Payment ref = booking.getPayments().stream()
                .filter(p -> AppStatus.Payment.SUCCESS.equals(p.getStatus()))
                .findFirst()
                .orElseGet(() -> booking.getPayments().isEmpty() ? null
                        : booking.getPayments().get(booking.getPayments().size() - 1));
        BigDecimal total = BigDecimal.valueOf(Math.max(1, booking.getTotalAmount()));
        BigDecimal rate = BigDecimal.valueOf(amount).divide(total, 2, RoundingMode.HALF_UP).min(BigDecimal.ONE);

        Refund r = new Refund();
        r.setBookingId(booking.getId());
        r.setPaymentId(ref == null ? null : ref.getId());
        r.setAmount((int) amount);
        r.setRefundRate(rate);
        r.setStatus(AppStatus.RefundStatus.COMPLETED);
        r.setProcessedAt(Instant.now());
        refundRepo.save(r);
    }

    private static String trimNote(String note, boolean required) {
        String value = isBlank(note) ? null : note.trim();
        if (value == null && required) {
            throw BusinessException.badRequest("Vui lòng nhập lý do từ chối");
        }
        if (value != null && value.length() > BusinessRule.COMPLAINT_ADMIN_NOTE_MAX) {
            throw BusinessException.badRequest("Ghi chú tối đa " + BusinessRule.COMPLAINT_ADMIN_NOTE_MAX + " ký tự");
        }
        return value;
    }
}
