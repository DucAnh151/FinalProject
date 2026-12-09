package vn.pam.core.app.review.service;

import vn.pam.core.app.review.model.*;

import java.util.List;

public interface ReviewService {

    ReviewCreatedSdo create(Long userId, ReviewSdi sdi);

    List<RecentReviewSdo> recent(Integer limit);
}
