---
name: fix-vite-deps
description: Chẩn đoán và fix nhanh lỗi Vite dep-scan / dep-optimize cho source_code/frontend của Pam Travel. Dùng khi npm run dev treo, báo "Missing specifier", "could not be resolved", hoặc esbuild fail — kể cả khi lỗi xuất hiện sau khi pull code.
---

# Fix lỗi Vite dependency scan

Mọi lệnh chạy trong `source_code/frontend` (Vite 8, Vue 3.5, JavaScript thuần, alias `@` → `src/`).

## Bước 1 — Đọc thông báo lỗi đầy đủ

Vite luôn in 3 thứ:
- **Plugin:** thường `vite:dep-scan` hoặc `vite:esbuild`.
- **File:** đường dẫn tuyệt đối tới file gây lỗi.
- **Lý do:** `Missing specifier`, `could not be resolved`, hoặc thông báo esbuild.

Đừng đoán — đọc đúng 3 mục đó trước.

## Bước 2 — Phân loại

### Loại A: Path import không tồn tại

```
Missing "./dist/some.css" specifier in "<pkg>" package
```

Xác minh path:
```bash
ls source_code/frontend/node_modules/<pkg>/<path>
cat source_code/frontend/node_modules/<pkg>/package.json | grep '"version"'
```

Không có → tra field `exports` trong `package.json` của package đó để tìm path đúng, rồi sửa import. **Không** hạ version package để né.

### Loại B: Import thừa do IDE auto-import

```
<đường dẫn lạ> (imported by .../SomeView.vue)
```

Mở file, kiểm tra biến import có được dùng không:
```bash
grep -n "<tênBiến>" source_code/frontend/src/views/<khu-vuc>/SomeView.vue
```

Chỉ xuất hiện ở dòng `import` → xoá cả dòng. Đây là nguyên nhân phổ biến nhất.

### Loại B2: Sai đường dẫn alias `@/` sau khi tái cấu trúc

```
Failed to resolve import "@/stores/authStore" from "src/views/..."
```

Alias `@` → `source_code/frontend/src` (khai báo trong `vite.config.js`). Đường dẫn trước khi tái cấu trúc không còn:

| Cũ (đã xoá) | Mới |
|---|---|
| `../stores/authStore`, `bookingStore`, `uiStore` | `@/store/modules/auth`, `booking`, `ui` |
| `../services/api` | `@/domains/pam/<domain>` (view/store) · `@/utils/http/axios` (chỉ trong `services/app`) |
| `../style.css` | `@/style/global.css` (đã import trong `main.js`) |
| `views/XxxView.vue` | `views/<khu-vuc>/XxxView.vue` (`home`, `user`, `booking`, `admin`, `driver`) |

```bash
grep -rnoE "from '@/[^']+'" source_code/frontend/src
```

Kiểm từng path có file thật trong `src/`.

### Loại C: Nhầm module system

```
Cannot use 'import.meta' outside a module
ReferenceError: require is not defined
```

`source_code/frontend/package.json` có `"type": "module"` → file trong đó phải dùng `import`/`export`. Code CommonJS (`require`) copy từ đâu đó lọt vào `src/` là root cause:

```bash
grep -rn "require(" source_code/frontend/src --include="*.js" --include="*.vue"
```

### Loại D: Top-level `await`

Đã từng gây lỗi ở `LandingView` (git log `d3c7029`).

```bash
grep -rnE "^\s*await |^\s*const .* = await " source_code/frontend/src --include="*.vue" --include="*.js"
```

Fix: gói vào function, gọi trong `onMounted`.

### Loại E: Plugin không tương thích Vite 8

```bash
cat source_code/frontend/package.json | grep -A5 devDependencies
```

`@vitejs/plugin-vue` phải khớp major (dự án dùng `^6.x`). Plugin cho Vite 4/5 sẽ fail ở hook `configResolved` hoặc báo API không tồn tại. Cần đổi version → **hỏi user**, đừng tự nâng/hạ.

### Loại F: Cache `.vite` cũ

Sau khi `npm install` hoặc đổi nhánh:
```bash
rm -rf source_code/frontend/node_modules/.vite
cd source_code/frontend && npx vite --force
```
PowerShell: `Remove-Item -Recurse -Force source_code\frontend\node_modules\.vite`

Dự án **không có** script `clean-dev` — dùng `npx vite --force`.

### Loại G: Thiếu dependency sau khi pull

```bash
cd source_code/frontend && npm ci
```

Nhớ: `package.json` duy nhất của dự án nằm ở `source_code/frontend` (gốc repo không còn `package.json`; backend dùng Maven).

## Bước 3 — Verify

```bash
cd source_code/frontend && npm run build
```

Build sạch là tín hiệu chắc chắn nhất. Hoặc `npm run dev` và đợi `ready in ... ms`.

Còn lỗi mới → quay lại Bước 1 cho lỗi đó.

## Nguyên tắc

- **Một fix một vấn đề.** Đừng nâng version package để "tiện".
- **Không thêm TypeScript** để sửa lỗi type — dự án là JS thuần.
- **Không thêm UI framework / dependency mới** mà chưa hỏi user.
- **Không tắt dep-scan** (`optimizeDeps.exclude` toàn cục) để né lỗi — phải tìm root cause.
- Vượt ngoài các loại trên → dùng agent `vite-build-doctor`.
