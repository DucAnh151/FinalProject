package vn.pam.core.app.trip.service;

/** Sinh chuyến cho MỘT lịch chạy trong transaction riêng của nó (BR-21). */
public interface TripScheduleGenerator {

    /**
     * Tạo các chuyến còn thiếu từ hôm nay (giờ VN) đến +60 ngày; bỏ qua chuyến khởi hành trong 60 phút tới (BR-06).
     * Idempotent: chuyến đã có (cùng lịch + giờ khởi hành) không sinh lại. Trả số chuyến mới.
     */
    int generate(Long scheduleId);
}
