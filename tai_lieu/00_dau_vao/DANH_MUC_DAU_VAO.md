# Danh mục đầu vào

## 1. Tài liệu nghiệp vụ (nguồn chuẩn)

| # | Tài liệu | File | Ghi chú |
|---|---|---|---|
| 1 | BRD — yêu cầu nghiệp vụ, BR-01…BR-21, AC-01…AC-25 | [BRD.md](BRD.md) · [BRD.pdf](BRD.pdf) | §5 Business Rules là căn cứ chính khi code |
| 2 | SRS — đặc tả chức năng | [SRS.md](SRS.md) · [SRS.pdf](SRS.pdf) | |
| 3 | Tổng quan dữ liệu | [TONG_QUAN_DU_LIEU.md](TONG_QUAN_DU_LIEU.md) · [.pdf](TONG_QUAN_DU_LIEU.pdf) | Đổi tên từ `Tổng quan dữ liệu .md` (bỏ dấu cách cuối tên) |
| 4 | README gốc của dự án (bản PDF) | [README_goc.pdf](README_goc.pdf) | Bản chụp README cũ — lộ trình 9 task frontend |
| 5 | Kiến trúc hiện tại | [kien_truc/](kien_truc/README.md) | Viết lại sau khi chuyển sang Spring Boot |

## 2. Tóm tắt dự án

- **Mục tiêu:** website đặt vé xe khách — tìm chuyến, chọn ghế thời gian thực, đặt vé, thanh toán (tiền mặt / ví / online giả lập), vé QR.
- **Vai trò:** CUSTOMER (đặt vé, ví, đánh giá), DRIVER (manifest, check-in QR, xác nhận tiền mặt, hoàn thành chuyến), ADMIN (quản trị chuyến/xe/nhà xe/người dùng, báo cáo).
- **Ngoài phạm vi (BRD §7):** cổng thanh toán thật, SMS OTP thật (kênh gửi OTP để sau), GPS, mobile app.

## 3. Lưu ý về độ lệch tài liệu ↔ hệ thống

- BRD §7/§8 ghi “Spring Boot backend” là hướng tương lai (Phase 3) — **đã thực hiện** trong đợt tái cấu trúc này (xem [../01_phan_tich/MO_TA_YEU_CAU_THAY_DOI.md](../01_phan_tich/MO_TA_YEU_CAU_THAY_DOI.md)).
- BR-07: PYC-01 đã chốt “nạp ≥ 10 triệu **hoặc** ≥ 100 vé CONFIRMED” và bỏ điều kiện `total_trips ≥ 10` trong code (đóng L-06, CH-05) — xem [../05_kiem_thu/NHAT_KY_LOI.md](../05_kiem_thu/NHAT_KY_LOI.md).
- `TONG_QUAN_DU_LIEU.md` là tài liệu đầu vào gốc: các mã BR-19/20/21 trong đó (nâng VIP tay, nạp hộ, CRUD admin) **khác nghĩa** với BR-19/20/21 của PYC-01 trong BRD §5. Khi lệch, BRD §5 là chuẩn.
