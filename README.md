# Pam Travel — Hệ thống đặt vé xe khách trực tuyến

Tìm chuyến → chọn ghế (sơ đồ thời gian thực) → đặt vé → thanh toán → vé QR.
3 vai trò: `CUSTOMER`, `DRIVER`, `ADMIN`.

| Thành phần | Công nghệ | Thư mục |
|---|---|---|
| Backend | Java 21 · Spring Boot 3.4 · Spring Data JPA · Spring Security (JWT) · Maven multi-module | [source_code/backend](source_code/backend) |
| Frontend | Vue 3.5 · Vite 8 · Pinia 3 · Axios · JavaScript thuần | [source_code/frontend](source_code/frontend) |
| CSDL | MariaDB ≥ 10.6 (InnoDB, utf8mb4) — DB `pam_travel`, 21 bảng | [source_code/sql](source_code/sql) |
| Tài liệu | BRD/SRS, phân tích, giải pháp, thiết kế, kiểm thử, bàn giao | [tai_lieu](tai_lieu) |

## Cấu trúc thư mục

```
FinalProject/
├── source_code/
│   ├── backend/                 # Spring Boot (kiểu tpbh_service)
│   │   ├── pom.xml              # parent: pamGeneral + pamApp
│   │   ├── pamGeneral/          # thư viện: entity, repo, service, security, common
│   │   │   └── src/main/java/vn/pam/
│   │   │       ├── common/{constant,exception,model,util}
│   │   │       ├── config/security/{jwt}
│   │   │       └── core/app/<domain>/{entity,repo,model,mapper,service}
│   │   └── pamApp/              # ứng dụng chạy: controller, scheduler, application.yml
│   │       └── src/main/java/vn/pam/{web/controller(/admin),scheduler,config}
│   ├── frontend/                # Vue 3 (kiểu tpbh_web)
│   │   └── src/{views/<khu-vuc>,components,services/app,domains/pam,store/modules,
│   │            router,utils/http,constants,locales,style}
│   └── sql/{DDL,DML,views,congthuctinhtoan}
├── tai_lieu/
│   ├── 00_dau_vao/              # BRD, SRS, tổng quan dữ liệu + kien_truc/
│   ├── 01_phan_tich/ … 06_ban_giao/
│   └── NHAT_KY_QUYET_DINH.md
└── .claude/                     # cấu hình Claude Code cho dự án
```

## Chạy nhanh (Windows)

Yêu cầu: **JDK 21**, Maven 3.9+, Node.js ≥ 18, MariaDB ≥ 10.6 có DB `pam_travel` (utf8mb4).

```powershell
# 1. CSDL — chỉ lần đầu, DB trống (xem source_code/sql/README.md)
#    chạy DDL/01 → 03, rồi DML/01 nếu cần dữ liệu demo
#    (hoặc DML/02_chuyen_du_lieu_tu_postgres.ps1 để chuyển dữ liệu cũ từ PostgreSQL)

# 2. Backend — cổng 3001
cd source_code\backend
copy .env.example .env          # điền DB_PASSWORD, JWT_SECRET (≥ 32 ký tự)
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.11"   # nếu JAVA_HOME mặc định là JDK 17
mvn -B -DskipTests package
java -jar pamApp\target\pam-travel.jar
# Swagger: http://localhost:3001/swagger-ui.html

# 3. Frontend — cổng 5173
cd source_code\frontend
copy .env.example .env          # VITE_API_BASE_URL=http://localhost:3001/api
npm ci
npm run dev
```

Chi tiết cài đặt, biến môi trường, xử lý lỗi thường gặp:
[tai_lieu/06_ban_giao/HUONG_DAN_CAI_DAT.md](tai_lieu/06_ban_giao/HUONG_DAN_CAI_DAT.md).

## Tài liệu

- Nghiệp vụ (nguồn chuẩn): [BRD](tai_lieu/00_dau_vao/BRD.md) · [SRS](tai_lieu/00_dau_vao/SRS.md) · [Tổng quan dữ liệu](tai_lieu/00_dau_vao/TONG_QUAN_DU_LIEU.md)
- Kiến trúc: [tai_lieu/00_dau_vao/kien_truc](tai_lieu/00_dau_vao/kien_truc/README.md)
- Danh sách API + phân quyền: [tai_lieu/04_thiet_ke/TKCT.md](tai_lieu/04_thiet_ke/TKCT.md)
- Thay đổi hành vi so với bản Express cũ: [tai_lieu/02_giai_phap/GIAI_PHAP_THIET_KE.md](tai_lieu/02_giai_phap/GIAI_PHAP_THIET_KE.md#5-thay-đổi-hành-vi-so-với-bản-express)
