package vn.pam.core.app.admin.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.common.constant.BusinessRule;
import vn.pam.common.exception.BusinessException;
import vn.pam.common.model.PageSdo;
import vn.pam.common.model.PatchBody;
import vn.pam.common.util.PageUtil;
import vn.pam.core.app.admin.mapper.AdminMapper;
import vn.pam.core.app.admin.model.*;
import vn.pam.core.app.booking.repo.BookingRepo;
import vn.pam.core.app.booking.repo.BookingSeatRepo;
import vn.pam.core.app.booking.repo.ComplaintRepo;
import vn.pam.core.app.file.service.FileStorageService;
import vn.pam.core.app.notification.repo.NotificationRepo;
import vn.pam.core.app.notification.repo.OtpCodeRepo;
import vn.pam.core.app.payment.repo.PaymentRepo;
import vn.pam.core.app.payment.repo.RefundRepo;
import vn.pam.core.app.review.repo.ReviewRepo;
import vn.pam.core.app.ticket.repo.TicketRepo;
import vn.pam.core.app.trip.repo.TripRepo;
import vn.pam.core.app.trip.repo.TripSeatStatusRepo;
import vn.pam.core.app.user.entity.User;
import vn.pam.core.app.user.repo.UserRepo;
import vn.pam.core.app.user.service.AttemptLimiter;
import vn.pam.core.app.wallet.model.WalletBalanceSdo;
import vn.pam.core.app.wallet.repo.WalletTransactionRepo;
import vn.pam.core.app.wallet.service.WalletService;

import java.util.List;
import java.util.Set;

import static vn.pam.common.util.TextUtil.isBlank;
import static vn.pam.common.util.TextUtil.trimToNull;

@Service
@RequiredArgsConstructor
public class AdminUserServiceImpl implements AdminUserService {

    private static final Set<String> MANAGEABLE_ROLES = Set.of(AppStatus.Role.CUSTOMER, AppStatus.Role.DRIVER);
    private static final List<String> ACTIVE_BOOKING_STATUSES = List.of(AppStatus.Booking.PENDING, AppStatus.Booking.CONFIRMED);
    private static final String USER_NOT_FOUND = "Không tìm thấy user";
    private static final String DUPLICATE = "SĐT hoặc email đã tồn tại";

    private final UserRepo userRepo;
    private final BookingRepo bookingRepo;
    private final BookingSeatRepo bookingSeatRepo;
    private final TicketRepo ticketRepo;
    private final PaymentRepo paymentRepo;
    private final RefundRepo refundRepo;
    private final ComplaintRepo complaintRepo;
    private final ReviewRepo reviewRepo;
    private final NotificationRepo notificationRepo;
    private final OtpCodeRepo otpCodeRepo;
    private final AttemptLimiter attemptLimiter;
    private final WalletTransactionRepo walletTransactionRepo;
    private final TripRepo tripRepo;
    private final TripSeatStatusRepo tripSeatStatusRepo;
    private final WalletService walletService;
    private final FileStorageService fileStorageService;
    private final PasswordEncoder passwordEncoder;
    private final AdminMapper adminMapper;

    @Override
    @Transactional(readOnly = true)
    public PageSdo<AdminUserSdo> list(Integer page, Integer size, String q, String role, String status) {
        int p = PageUtil.page(page);
        int s = PageUtil.size(size);
        Page<User> result = userRepo.searchForAdmin(PageUtil.orEmpty(role), PageUtil.orEmpty(status),
                PageUtil.likePattern(q), PageUtil.of(p, s));
        return PageSdo.of(result, result.map(adminMapper::toUser).getContent(), p, s);
    }

    @Override
    @Transactional
    public AdminUserSdo create(AdminUserSdi sdi) {
        if (isBlank(sdi.fullName())) {
            throw BusinessException.badRequest("Họ tên là bắt buộc");
        }
        String phone = trimToNull(sdi.phone());
        String email = trimToNull(sdi.email());
        if (phone == null && email == null) {
            throw BusinessException.badRequest("Cần SĐT hoặc email");
        }
        if (sdi.password() == null || sdi.password().length() < BusinessRule.MIN_PASSWORD_LENGTH) {
            throw BusinessException.badRequest("Mật khẩu tối thiểu 6 ký tự");
        }
        String role = isBlank(sdi.role()) ? AppStatus.Role.CUSTOMER : sdi.role();
        assertManageableRole(role);
        if ((phone != null && userRepo.existsByPhoneNumber(phone)) || (email != null && userRepo.existsByEmail(email))) {
            throw BusinessException.conflict(DUPLICATE);
        }

        User user = new User();
        user.setFullName(sdi.fullName().trim());
        user.setPhoneNumber(phone);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(sdi.password()));
        user.setRole(role);
        userRepo.save(user);
        return adminMapper.toUserBasic(user, true);
    }

    @Override
    @Transactional
    public AdminUserSdo update(Long userId, PatchBody body) {
        User user = requireManageable(userId);
        if (body.has("fullName")) {
            String fullName = trimToNull(body.getString("fullName"));
            if (fullName == null) {
                throw BusinessException.badRequest("Họ tên là bắt buộc");
            }
            user.setFullName(fullName);
        }
        if (body.has("phone")) {
            String phone = trimToNull(body.getString("phone"));
            if (phone != null && userRepo.existsByPhoneNumberAndIdNot(phone, userId)) {
                throw BusinessException.conflict(DUPLICATE);
            }
            user.setPhoneNumber(phone);
        }
        if (body.has("email")) {
            String email = trimToNull(body.getString("email"));
            if (email != null && userRepo.existsByEmailAndIdNot(email, userId)) {
                throw BusinessException.conflict(DUPLICATE);
            }
            user.setEmail(email);
        }
        if (user.getPhoneNumber() == null && user.getEmail() == null) {
            throw BusinessException.badRequest("Cần SĐT hoặc email");
        }
        if (body.has("isActive")) {
            user.setIsActive(Boolean.TRUE.equals(body.getBoolean("isActive")));
        }
        return adminMapper.toUserBasic(user, false);
    }

    @Override
    @Transactional
    public void resetPassword(Long userId, String newPassword) {
        if (newPassword == null || newPassword.length() < BusinessRule.MIN_PASSWORD_LENGTH) {
            throw BusinessException.badRequest("Mật khẩu tối thiểu 6 ký tự");
        }
        User user = requireManageable(userId);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        // Đặt lại mật khẩu → đăng xuất mọi phiên cũ, mở khoá đăng nhập (BR-19)
        user.setTokenVersion(user.tokenVer() + 1);
        attemptLimiter.reset(user, AttemptLimiter.Kind.LOGIN);
    }

    @Override
    @Transactional
    public UserRoleSdo changeRole(Long userId, String role) {
        assertManageableRole(role);
        User user = requireManageable(userId);
        String oldRole = user.getRole();
        user.setRole(role);
        if (!role.equals(oldRole)) {
            if (AppStatus.Role.DRIVER.equals(role)) {
                // BR-17: tài xế không có PIN thanh toán
                user.setPaymentPin(null);
            } else if (AppStatus.Role.DRIVER.equals(oldRole)) {
                // Rời DRIVER: bỏ gán khỏi các chuyến chưa chạy (chuyến đã COMPLETED/CANCELLED giữ nguyên lịch sử)
                tripRepo.clearDriverFromTrips(userId, List.of(AppStatus.Trip.OPEN, AppStatus.Trip.CLOSED));
            }
        }
        return new UserRoleSdo(user.getId(), user.getRole());
    }

    @Override
    @Transactional
    public WalletBalanceSdo topup(Long userId, Long amount) {
        if (amount == null || amount <= 0) {
            throw BusinessException.badRequest("Số tiền không hợp lệ");
        }
        requireManageable(userId);
        User user = walletService.topup(userId, amount, "Admin nạp hộ");
        return new WalletBalanceSdo(null, user.balance(), user.tier(), null);
    }

    @Override
    @Transactional
    public UserTierSdo upgradeVip(Long userId) {
        User user = requireManageable(userId);
        user.setLoyaltyTier(AppStatus.Loyalty.VIP);
        return new UserTierSdo(user.getId(), user.getLoyaltyTier());
    }

    @Override
    @Transactional
    public void delete(Long userId) {
        User target = userRepo.findById(userId).orElseThrow(() -> BusinessException.notFound(USER_NOT_FOUND));
        if (AppStatus.Role.ADMIN.equals(target.getRole())) {
            throw BusinessException.forbidden("Không thể xóa tài khoản ADMIN");
        }
        if (!AppStatus.Role.CUSTOMER.equals(target.getRole())) {
            throw BusinessException.badRequest("Chỉ có thể xóa tài khoản CUSTOMER");
        }
        long active = bookingRepo.countByUserIdAndStatusIn(userId, ACTIVE_BOOKING_STATUSES);
        if (active > 0) {
            throw BusinessException.conflict("Không thể xóa: user còn " + active + " đơn đặt vé đang hoạt động");
        }

        // Xoá theo thứ tự khoá ngoại
        notificationRepo.deleteByUserId(userId);
        otpCodeRepo.deleteByUserId(userId);
        walletTransactionRepo.deleteByUserId(userId);
        reviewRepo.deleteByUserId(userId);
        tripSeatStatusRepo.deleteByLockedByUserId(userId);
        List<Long> bookingIds = bookingRepo.findIdsByUserId(userId);
        if (!bookingIds.isEmpty()) {
            // Lấy ảnh khiếu nại trước khi xoá dòng, để dọn file trong UPLOAD_DIR sau khi commit
            complaintRepo.findImageUrlsByBookingIdIn(bookingIds).forEach(fileStorageService::deleteImageAfterCommit);
            // complaints / refunds tham chiếu bookings (và payments) → xoá trước, nếu không FK gây 500
            complaintRepo.deleteByBookingIdIn(bookingIds);
            refundRepo.deleteByBookingIdIn(bookingIds);
            ticketRepo.deleteByBookingIdIn(bookingIds);
            bookingSeatRepo.deleteByBookingIdIn(bookingIds);
            paymentRepo.deleteByBookingIdIn(bookingIds);
            bookingRepo.deleteByUserId(userId);
        }
        // Ảnh đại diện là file ngoài DB → xoá kèm để thư mục upload không giữ ảnh của tài khoản đã xoá
        fileStorageService.deleteImageAfterCommit(target.getAvatarUrl());
        userRepo.delete(target);
    }

    @Override
    @Transactional
    public AdminUserSdo unlock(Long userId) {
        User user = requireManageable(userId);
        attemptLimiter.unlockAll(user);
        return adminMapper.toUser(user);
    }

    /** BR-14: không cho admin sửa tài khoản ADMIN khác. */
    private User requireManageable(Long userId) {
        User user = userRepo.findById(userId).orElseThrow(() -> BusinessException.notFound(USER_NOT_FOUND));
        if (AppStatus.Role.ADMIN.equals(user.getRole())) {
            throw BusinessException.forbidden("Không thể thao tác trên tài khoản ADMIN");
        }
        return user;
    }

    private static void assertManageableRole(String role) {
        if (!MANAGEABLE_ROLES.contains(role)) {
            throw BusinessException.badRequest("Role không hợp lệ");
        }
    }
}
