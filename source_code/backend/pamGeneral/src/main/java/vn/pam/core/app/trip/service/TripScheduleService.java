package vn.pam.core.app.trip.service;

import vn.pam.core.app.trip.model.TripGeneratedSdo;
import vn.pam.core.app.trip.model.TripScheduleSdi;
import vn.pam.core.app.trip.model.TripScheduleSdo;

import java.util.List;

/** BR-21: lịch chạy cố định → hệ thống tự sinh chuyến trước 60 ngày. */
public interface TripScheduleService {

    List<TripScheduleSdo> list();

    /** Tạo lịch; nếu đang bật thì sinh chuyến ngay. */
    TripScheduleSdo create(TripScheduleSdi sdi);

    /** Thay toàn bộ cấu hình lịch. Chuyến đã sinh giữ nguyên. */
    TripScheduleSdo update(Long id, TripScheduleSdi sdi);

    /** Xoá lịch; chuyến đã sinh giữ nguyên (chỉ bỏ liên kết). */
    void delete(Long id);

    /** Sinh ngay các chuyến còn thiếu của một lịch đang bật. */
    TripGeneratedSdo generate(Long id);

    /** Cho scheduler: sinh cho mọi lịch đang bật, mỗi lịch một transaction; lỗi một lịch không chặn lịch khác. */
    int generateAllActive();
}
