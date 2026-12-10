package vn.pam.core.app.review.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.common.exception.BusinessException;
import vn.pam.common.util.TextUtil;
import vn.pam.core.app.booking.entity.Booking;
import vn.pam.core.app.booking.repo.BookingRepo;
import vn.pam.core.app.fleet.entity.Operator;
import vn.pam.core.app.fleet.repo.OperatorRepo;
import vn.pam.core.app.review.entity.Review;
import vn.pam.core.app.review.model.*;
import vn.pam.core.app.review.repo.ReviewRepo;
import vn.pam.core.app.trip.mapper.TripMapper;
import vn.pam.core.app.user.entity.User;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private static final int DEFAULT_LIMIT = 10;
    private static final int MAX_LIMIT = 20;
    private static final int MIN_RATING = 1;
    private static final int MAX_RATING = 5;

    private final ReviewRepo reviewRepo;
    private final BookingRepo bookingRepo;
    private final OperatorRepo operatorRepo;

    @Override
    @Transactional
    public ReviewCreatedSdo create(Long userId, ReviewSdi sdi) {
        if (sdi.bookingId() == null || sdi.rating() == null) {
            throw BusinessException.badRequest("Thiếu thông tin đánh giá");
        }
        if (sdi.rating() < MIN_RATING || sdi.rating() > MAX_RATING) {
            throw BusinessException.badRequest("Đánh giá phải từ 1 đến 5 sao");
        }
        Booking booking = bookingRepo.findWithTripById(sdi.bookingId())
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy đơn đặt vé"));
        if (!booking.getUserId().equals(userId)) {
            throw BusinessException.forbidden("Bạn không có quyền đánh giá đơn này");
        }
        // BR-16: chỉ đánh giá khi chuyến đã hoàn thành (khách đã bấm hoàn thành đơn)
        if (!AppStatus.Booking.COMPLETED.equals(booking.getStatus())
                || !AppStatus.Trip.COMPLETED.equals(booking.getTrip().getStatus())) {
            throw BusinessException.badRequest("Chỉ có thể đánh giá sau khi hoàn thành chuyến");
        }
        if (reviewRepo.existsByBookingIdAndUserId(booking.getId(), userId)) {
            throw BusinessException.conflict("Bạn đã đánh giá chuyến này rồi");
        }

        Review review = new Review();
        review.setTripId(booking.getTripId());
        review.setUserId(userId);
        review.setBookingId(booking.getId());
        review.setRating(sdi.rating());
        review.setComment(TextUtil.trimToNull(sdi.comment()));
        reviewRepo.save(review);
        refreshOperatorRating(booking.getTrip().getOperatorId());

        return new ReviewCreatedSdo(true, new ReviewCreatedSdo.Brief(review.getId(), review.getRating(), review.getComment()));
    }

    /** PYC-01 §3.6: rating = AVG(reviews.rating) làm tròn 1 chữ số, tính lại ngay trong transaction tạo review. */
    private void refreshOperatorRating(Integer operatorId) {
        Operator operator = operatorRepo.findByIdForUpdate(operatorId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy nhà xe"));
        Object[] row = reviewRepo.aggregateByOperator(operatorId).get(0);
        long count = ((Number) row[1]).longValue();
        operator.setReviewCount((int) count);
        operator.setRating(row[0] == null ? null
                : BigDecimal.valueOf(((Number) row[0]).doubleValue()).setScale(1, RoundingMode.HALF_UP));
    }

    @Override
    @Transactional(readOnly = true)
    public List<RecentReviewSdo> recent(Integer limit) {
        int size = limit == null || limit < 1 ? DEFAULT_LIMIT : Math.min(limit, MAX_LIMIT);
        return reviewRepo.findAllByOrderByCreatedAtDesc(PageRequest.of(0, size)).stream()
                .map(r -> {
                    User u = r.getUser();
                    return new RecentReviewSdo(
                            r.getId(),
                            r.getRating(),
                            r.getComment(),
                            r.getCreatedAt(),
                            u != null && u.getFullName() != null ? u.getFullName() : "Hành khách",
                            u != null ? u.getAvatarUrl() : null,
                            u != null && u.isVip(),
                            TripMapper.origin(r.getTrip()),
                            TripMapper.destination(r.getTrip()));
                })
                .toList();
    }
}
