package vn.pam.core.app.payment.repo;

import vn.pam.core.app.payment.model.RevenueByDaySdo;

import java.time.Instant;
import java.util.List;

/** Query thống kê cần SQL thuần (gom theo ngày giờ VN). */
public interface PaymentRepoCustom {

    List<RevenueByDaySdo> revenueByDaySince(Instant since);
}
