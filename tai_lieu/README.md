# Tài liệu dự án Pam Travel

Tổ chức theo các bước của quy trình hồ sơ yêu cầu (mẫu PBH). Mỗi thư mục là đầu ra của một bước.

| Bước | Thư mục | Nội dung |
|---|---|---|
| 0 | [00_dau_vao](00_dau_vao/DANH_MUC_DAU_VAO.md) | BRD, SRS, tổng quan dữ liệu (nguồn chuẩn nghiệp vụ) + [kien_truc/](00_dau_vao/kien_truc/README.md) |
| 1 | [01_phan_tich](01_phan_tich/MO_TA_YEU_CAU_THAY_DOI.md) | Mô tả yêu cầu thay đổi (tái cấu trúc + chuyển backend sang Java), câu hỏi làm rõ |
| 2 | [02_giai_phap](02_giai_phap/GIAI_PHAP_THIET_KE.md) | Giải pháp, ánh xạ Express → Spring, thay đổi hành vi, phụ lục BR → code |
| 3 | [03_ke_hoach](03_ke_hoach/KE_HOACH_GIAO_VIEC.md) | Hạng mục công việc, trạng thái, việc còn lại |
| 4 | [04_thiet_ke](04_thiet_ke/TKCT.md) | TKCT (API + phân quyền), [TKCSDL](04_thiet_ke/TKCSDL.md), [mẫu System Design cho task mới](04_thiet_ke/tasks/_TEMPLATE_system-design.md) |
| 5 | [05_kiem_thu](05_kiem_thu/KE_HOACH_KIEM_THU.md) | Kịch bản kiểm thử thủ công theo BR/AC, [nhật ký lỗi & tồn đọng](05_kiem_thu/NHAT_KY_LOI.md), [tổng hợp xử lý lỗi PYC-02/03](05_kiem_thu/TONG_HOP_XU_LY_LOI.md) |
| 6 | [06_ban_giao](06_ban_giao/HUONG_DAN_CAI_DAT.md) | Hướng dẫn cài đặt & chạy, [biên bản bàn giao](06_ban_giao/BAN_GIAO_NGHIEM_THU.md) |
| — | [NHAT_KY_QUYET_DINH.md](NHAT_KY_QUYET_DINH.md) | Các quyết định đã chốt và lý do |

Task đã làm: [PYC-01 — nâng cấp nghiệp vụ & bảo mật](04_thiet_ke/tasks/PYC-01-nang-cap-nghiep-vu/system-design.md) (yêu cầu gốc `PYC/pyc_01.md`).

Task nghiệp vụ mới: tạo `04_thiet_ke/tasks/<Task-ID>-<slug>/system-design.md` từ mẫu.
