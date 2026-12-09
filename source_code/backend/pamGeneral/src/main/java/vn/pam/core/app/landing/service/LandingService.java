package vn.pam.core.app.landing.service;

import vn.pam.core.app.landing.model.*;

import java.util.List;

public interface LandingService {

    List<PopularRouteSdo> popularRoutes();

    List<LandingOperatorSdo> operators();

    List<BannerSdo> banners();

    LandingStatsSdo stats();
}
