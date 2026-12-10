package vn.pam.core.app.booking.service;

import vn.pam.common.model.PageSdo;
import vn.pam.core.app.booking.model.ComplaintApproveSdi;
import vn.pam.core.app.booking.model.ComplaintCreateSdi;
import vn.pam.core.app.booking.model.ComplaintRejectSdi;
import vn.pam.core.app.booking.model.ComplaintSdo;

import java.util.List;

/** Khiếu nại hoàn tiền (BR-20): khách gửi, admin duyệt / từ chối. */
public interface ComplaintService {

    /** Khách khiếu nại đơn của chính mình; kiểm điều kiện theo loại, mỗi đơn chỉ một khiếu nại PENDING (409). */
    ComplaintSdo create(Long userId, ComplaintCreateSdi sdi);

    /** 50 khiếu nại gần nhất của chính mình. */
    List<ComplaintSdo> mine(Long userId);

    /** Admin: phân trang + tìm + lọc status ('' = tất cả); không kèm ảnh. */
    PageSdo<ComplaintSdo> list(Integer page, Integer size, String q, String status);

    /** Admin: chi tiết, kèm ảnh. */
    ComplaintSdo detail(Long id);

    /** Duyệt: cộng ví + ghi refunds + hủy đơn/nhả ghế + báo khách. Chỉ khi đang PENDING. */
    ComplaintSdo approve(Long adminId, Long id, ComplaintApproveSdi sdi);

    /** Từ chối (bắt buộc ghi chú) + báo khách. Chỉ khi đang PENDING. */
    ComplaintSdo reject(Long adminId, Long id, ComplaintRejectSdi sdi);
}
