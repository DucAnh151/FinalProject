# Frontend — Pam Travel

Vue 3.5 · Vite 8 · Pinia 3 · Vue Router 4 · Axios. Dùng JavaScript thuần (không TypeScript) và vanilla CSS.

---

## Cài đặt

### Bước 0 — Yêu cầu

- Node.js 18 LTS trở lên: kiểm tra bằng `node -v`.
- Backend đang chạy ở `http://localhost:3001`. Xem [../backend/README.md](../backend/README.md).

### Bước 1 — Tạo file `.env`

```powershell
cd source_code\frontend
copy .env.example .env
```

| Biến | Giá trị mặc định | Ghi chú |
|---|---|---|
| `VITE_API_BASE_URL` | `http://localhost:3001/api` | Phải có `/api` ở cuối. Đổi `PORT` của backend thì sửa theo |

Chỉ biến có tiền tố `VITE_` mới được đưa vào trình duyệt, nên không đặt bí mật nào vào đây. `.env` không commit.

### Bước 2 — Cài thư viện

```powershell
npm ci
```

`npm ci` cài đúng phiên bản ghi trong `package-lock.json`. Chỉ dùng `npm install` khi muốn thêm hoặc đổi thư viện.

### Bước 3 — Chạy môi trường dev

```powershell
npm run dev
```

Mở http://localhost:5173.

Nếu frontend chạy ở cổng khác 5173, phải thêm địa chỉ đó vào `CORS_ALLOWED_ORIGINS` trong `.env` của backend.

### Bước 4 — Build production

```powershell
npm run build      # kết quả nằm trong dist/
npm run preview    # xem thử bản build ở http://localhost:4173
```

Để xem bằng `preview`, phải thêm `http://localhost:4173` vào `CORS_ALLOWED_ORIGINS` của backend.

### Bước 5 — Kiểm tra nhanh

| Bước | Kết quả mong đợi |
|---|---|
| Mở trang chủ khi chưa đăng nhập | Hiện tuyến phổ biến, nhà xe, banner |
| Tìm chuyến theo tuyến + ngày có dữ liệu | Có danh sách chuyến |
| Đăng nhập bằng CUSTOMER / DRIVER / ADMIN | Lần lượt về trang chủ, `/driver`, `/admin` |
| F12 → Network | Các request tới `localhost:3001/api/...` có header `Authorization: Bearer ...` |

Kịch bản test đầy đủ: [tai_lieu/05_kiem_thu/KE_HOACH_KIEM_THU.md](../../tai_lieu/05_kiem_thu/KE_HOACH_KIEM_THU.md).

---

## Cấu trúc `src/`

| Thư mục | Nội dung |
|---|---|
| `views/<khu-vuc>/` | Màn hình: `home`, `user`, `booking`, `admin`, `driver` |
| `components/GlobalHeader`, `GlobalFooter` | Header và footer dùng chung |
| `services/app/<domain>.js` | Hàm gọi API theo domain. Đường dẫn viết tương đối và không có `/api` |
| `domains/pam/<domain>/` | Điểm import cho view, ví dụ `import * as bookingApi from '@/domains/pam/booking'` |
| `store/modules/` | Pinia store: `auth`, `booking`, `ui` |
| `utils/http/axios.js` | Axios instance duy nhất: tự gắn Bearer token, gặp 401 thì về `/login` |
| `router/` | `index.js` (khai báo route) và `routerGuards.js` (phân quyền phía giao diện) |
| `constants/businessRules.js` | Hằng số BR dùng ở UI, phải khớp với `BusinessRule.java` |
| `locales/` | Chuỗi giao diện tiếng Việt (`vi`) và tiếng Anh (`en`) |
| `style/global.css` | Biến màu, dark mode |

Alias `@` trỏ tới `src/`. Chi tiết: [tai_lieu/00_dau_vao/kien_truc/KIEN_TRUC_FRONTEND.md](../../tai_lieu/00_dau_vao/kien_truc/KIEN_TRUC_FRONTEND.md).

## Lỗi thường gặp

| Hiện tượng | Cách xử lý |
|---|---|
| Trang trắng, Console báo `Network Error` | Backend chưa chạy, hoặc `VITE_API_BASE_URL` sai. Sửa `.env` xong phải **khởi động lại** `npm run dev` |
| Console báo lỗi CORS | Thêm địa chỉ frontend vào `CORS_ALLOWED_ORIGINS` của backend |
| Vừa đăng nhập đã bị đá về `/login` | Token hết hạn, tài khoản bị khoá, hoặc backend đã đổi `JWT_SECRET`. Đăng nhập lại |
| `npm run dev` treo hoặc báo `Failed to scan for dependencies` | Xoá thư mục `node_modules\.vite` rồi chạy lại. Nếu vẫn lỗi, xoá `node_modules` rồi `npm ci` |
| `Port 5173 is in use` | Vite sẽ tự chuyển sang cổng khác; nhớ thêm cổng mới vào CORS của backend |
