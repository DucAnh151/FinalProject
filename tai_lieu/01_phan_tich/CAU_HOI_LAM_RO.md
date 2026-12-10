# Câu hỏi làm rõ

## Đợt 1 — 2026-12-09 (đã trả lời)

| Mã | Câu hỏi | Phương án | Trả lời |
|---|---|---|---|
| CH-01 | Port bao nhiêu domain sang Java? | A. Toàn bộ 10 domain · B. Một phần, Express chạy song song | **A** |
| CH-02 | Phiên bản Java / Spring? | A. Java 21 + Spring Boot 3.x · B. Java 17 + Spring Boot 3.x · C. Java 8 + Spring Boot 2 (như PBH cũ) | **A** |
| CH-03 | Xử lý backend Express cũ? | A. Xoá hẳn · B. Giữ làm tham chiếu trong thư mục riêng | **A** — xoá |

## Đợt 2 — còn mở

| Mã | Mức | Câu hỏi | Phương án | Đề xuất | Mặc định nếu không trả lời |
|---|---|---|---|---|---|
| CH-04 | Thường | Thư mục `PBH/` (bản sao dự án công ty khác) nằm trong repo — xử lý thế nào? | A. Xoá khỏi máy · B. Chuyển ra ngoài repo · C. Giữ, đã `.gitignore` | B | C (đang áp dụng) |
| CH-05 | Quan trọng | BR-07: có giữ điều kiện “`total_trips ≥ 10` cũng lên VIP” (bản Express có) hay chỉ theo BRD (nạp ≥ 10 triệu **hoặc** ≥ 10 vé)? | A. Theo BRD, bỏ điều kiện số chuyến · B. Giữ như cũ, sửa BRD | A | B (đang chạy như cũ) — **ĐÃ CHỐT 2026-12-10 (PYC-01, D-3):** nạp ≥ 10 triệu **hoặc ≥ 100 vé CONFIRMED**; bỏ điều kiện số chuyến |
| CH-06 | Quan trọng | Ảnh QR vé đang sinh qua `api.qrserver.com` (lộ mã vé ra bên thứ ba). Chuyển sang thư viện `qrcode` có sẵn? | A. Chuyển · B. Giữ | A | B — **ĐÃ LÀM (PYC-01):** chuyển sang `qrcode` (A) |
| CH-07 | Thường | Mật khẩu các tài khoản mẫu trong `DML/01_seed_data.sql` — ghi ở đâu cho người chấm/kiểm thử? | A. Tài liệu nội bộ ngoài repo · B. Ghi vào `06_ban_giao` | A | A |
