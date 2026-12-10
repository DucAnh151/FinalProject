package vn.pam.core.app.landing.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.core.app.fleet.repo.OperatorRepo;
import vn.pam.core.app.landing.model.*;
import vn.pam.core.app.landing.repo.BannerRepo;
import vn.pam.core.app.landing.repo.PopularRouteRepo;
import vn.pam.core.app.review.repo.ReviewRepo;
import vn.pam.core.app.route.entity.Route;
import vn.pam.core.app.trip.repo.TripRepo;
import vn.pam.core.app.user.repo.UserRepo;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LandingServiceImpl implements LandingService {

    private final PopularRouteRepo popularRouteRepo;
    private final OperatorRepo operatorRepo;
    private final BannerRepo bannerRepo;
    private final TripRepo tripRepo;
    private final UserRepo userRepo;
    private final ReviewRepo reviewRepo;

    @Override
    @Transactional(readOnly = true)
    public List<PopularRouteSdo> popularRoutes() {
        return popularRouteRepo.findByIsActiveTrueOrderByDisplayOrderAsc().stream()
                .map(p -> {
                    Route r = p.getRoute();
                    return new PopularRouteSdo(
                            p.getId(),
                            p.getImageUrl(),
                            p.getDescription(),
                            r.getOriginProvince().getName(),
                            r.getDestinationProvince().getName(),
                            r.getOriginProvinceId(),
                            r.getDestinationProvinceId(),
                            r.getBasePrice(),
                            p.getRouteId());
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<LandingOperatorSdo> operators() {
        return operatorRepo.findTop6ByIsActiveTrueOrderByRatingDescIdAsc().stream()
                .map(o -> new LandingOperatorSdo(
                        o.getId(),
                        o.getName(),
                        o.getHotline(),
                        o.getLogoUrl(),
                        o.getBannerUrl(),
                        o.getDescription(),
                        o.getRating() != null ? o.getRating().doubleValue() : null))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BannerSdo> banners() {
        return bannerRepo.findByIsActiveTrueOrderByDisplayOrderAsc().stream()
                .map(b -> new BannerSdo(
                        b.getId(),
                        b.getTitle(),
                        b.getImageUrl(),
                        b.getLinkUrl(),
                        b.getOperatorId(),
                        b.getOperator() != null ? b.getOperator().getName() : null))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public LandingStatsSdo stats() {
        return new LandingStatsSdo(
                tripRepo.count(),
                operatorRepo.countByIsActiveTrue(),
                userRepo.countByRole(AppStatus.Role.CUSTOMER),
                roundOneDecimal(reviewRepo.averageAll()));
    }

    /** Chưa có đánh giá nào → null (giao diện hiện "Chưa có đánh giá", không dùng số giả). */
    private static Double roundOneDecimal(Double value) {
        return value == null ? null : Math.round(value * 10) / 10.0;
    }
}
