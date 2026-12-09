package vn.pam.core.app.landing.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pam.common.constant.AppStatus;
import vn.pam.core.app.fleet.repo.OperatorRepo;
import vn.pam.core.app.landing.model.*;
import vn.pam.core.app.landing.repo.BannerRepo;
import vn.pam.core.app.landing.repo.PopularRouteRepo;
import vn.pam.core.app.route.entity.Route;
import vn.pam.core.app.trip.repo.TripRepo;
import vn.pam.core.app.user.repo.UserRepo;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LandingServiceImpl implements LandingService {

    /** Điểm hiển thị khi nhà xe chưa có rating / điểm trung bình toàn hệ thống trên trang chủ. */
    private static final double DEFAULT_RATING = 4.8;

    private final PopularRouteRepo popularRouteRepo;
    private final OperatorRepo operatorRepo;
    private final BannerRepo bannerRepo;
    private final TripRepo tripRepo;
    private final UserRepo userRepo;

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
                        o.getRating() != null ? o.getRating().doubleValue() : DEFAULT_RATING))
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
                DEFAULT_RATING);
    }
}
