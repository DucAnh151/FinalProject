---
name: security-review
description: Checklist bảo mật toàn diện cho code đụng đến auth, input người dùng, secret, API endpoint, dữ liệu nhạy cảm. Dùng khi thêm authentication, xử lý upload, viết endpoint mới, hoặc làm tính năng tài chính.
---

# Security Review

Đảm bảo code tuân thủ best practice bảo mật và phát hiện lỗ hổng tiềm tàng.

## Khi nào dùng

- Cài đặt authentication / authorization.
- Xử lý input từ user, file upload.
- Tạo endpoint mới.
- Làm việc với secret / credential.
- Tính năng thanh toán.
- Lưu / truyền dữ liệu nhạy cảm.
- Tích hợp API bên thứ ba.

## Checklist 9 mục

### 1. Quản lý secret

#### SAI
```js
const apiKey = "sk-proj-xxxxx"
const dbPassword = "password123"
```

#### ĐÚNG
```js
const apiKey = process.env.API_KEY
if (!apiKey) throw new Error('API_KEY chưa được cấu hình')
```

```js
String apiKey = System.getenv("API_KEY");
Objects.requireNonNull(apiKey, "API_KEY chưa được set");
```

#### Bước verify
- [ ] Không hard-code API key, token, password.
- [ ] Mọi secret trong env var.
- [ ] `.env.local` đã trong `.gitignore`.
- [ ] Không có secret trong lịch sử git.
- [ ] Production secret nằm trong secret manager / hosting platform.

### 2. Validate input

```js
import { z } from 'zod'

const CreateUserSchema = z.object({
  email: z.string().email(),
  name: z.string().min(1).max(100),
  age: z.number().int().min(0).max(150)
})

export async function createUser(input: unknown) {
  const validated = CreateUserSchema.parse(input)
  return db.users.create(validated)
}
```

#### Validate file upload
```js
function validateFileUpload(file: File) {
  const maxSize = 5 * 1024 * 1024
  if (file.size > maxSize) throw new Error('File quá lớn (tối đa 5MB)')

  const allowedTypes = ['image/jpeg', 'image/png', 'image/gif']
  if (!allowedTypes.includes(file.type)) throw new Error('Sai định dạng file')

  const extension = file.name.toLowerCase().match(/\.[^.]+$/)?.[0]
  const allowedExt = ['.jpg', '.jpeg', '.png', '.gif']
  if (!extension || !allowedExt.includes(extension)) throw new Error('Sai phần mở rộng')
}
```

#### Bước verify
- [ ] Mọi input user validate bằng schema.
- [ ] File upload giới hạn (size, type, extension).
- [ ] Không nhúng input user trực tiếp vào query.
- [ ] Whitelist (không phải blacklist).
- [ ] Thông báo lỗi không lộ thông tin nhạy cảm.

### 3. Phòng SQL injection

#### SAI
```js
const query = `SELECT * FROM users WHERE email = '${userEmail}'`
```

#### ĐÚNG
```js
await db.query('SELECT * FROM users WHERE email = $1', [userEmail])
```

```js
PreparedStatement ps = conn.prepareStatement("SELECT * FROM users WHERE email = ?");
ps.setString(1, userEmail);
```

#### Bước verify
- [ ] Mọi query DB dùng parameterized.
- [ ] Không nối chuỗi vào SQL.
- [ ] Dùng ORM/query builder đúng cách.

### 4. Authentication & Authorization

#### Lưu token an toàn
```js
// SAI: localStorage (dễ bị XSS)
localStorage.setItem('token', token)

// ĐÚNG: httpOnly cookie từ server
res.setHeader('Set-Cookie',
  `token=${token}; HttpOnly; Secure; SameSite=Strict; Max-Age=3600`)
```

#### Check authorization
```js
export async function deleteUser(userId: string, requesterId: string) {
  const requester = await db.users.findUnique({ where: { id: requesterId } })
  if (requester.role !== 'admin') {
    return { error: 'Unauthorized', status: 403 }
  }
  await db.users.delete({ where: { id: userId } })
}
```

#### Bước verify
- [ ] Token nhạy cảm trong httpOnly cookie (không phải localStorage).
- [ ] Có check authorization trước khi thực hiện thao tác nhạy cảm.
- [ ] Phân quyền theo role.
- [ ] Session được quản lý an toàn.

### 5. Phòng XSS

#### Sanitize HTML
```js
import DOMPurify from 'dompurify'

function renderUserContent(html: string) {
  return DOMPurify.sanitize(html, {
    ALLOWED_TAGS: ['b', 'i', 'em', 'strong', 'p'],
    ALLOWED_ATTR: []
  })
}
```

Vue: `v-html` chỉ dùng sau khi sanitize.

#### Content Security Policy
```js
const securityHeaders = [{
  key: 'Content-Security-Policy',
  value: `default-src 'self'; script-src 'self'; img-src 'self' data: https:;`
}]
```

#### Bước verify
- [ ] HTML từ user đã sanitize.
- [ ] Đã cấu hình CSP header.
- [ ] Không render dynamic content chưa kiểm chứng.

### 6. Phòng CSRF

```js
// CSRF token trên thao tác state-changing
const token = request.headers.get('X-CSRF-Token')
if (!csrf.verify(token)) {
  return { error: 'Invalid CSRF token', status: 403 }
}

// SameSite cookie
res.setHeader('Set-Cookie', `session=${id}; HttpOnly; Secure; SameSite=Strict`)
```

#### Bước verify
- [ ] CSRF token cho thao tác state-changing.
- [ ] `SameSite=Strict` trên cookie.

### 7. Rate Limiting

Backend Spring Boot: dùng filter đếm request theo IP + user cho endpoint nhạy cảm (đăng nhập, OTP, PIN), ví dụ với thư viện `bucket4j` — **thêm dependency phải hỏi user** (xem `dependency-hygiene.md`).

```java
// Phác thảo: OncePerRequestFilter giới hạn POST /api/auth/login theo IP
@Component
public class LoginRateLimitFilter extends OncePerRequestFilter {
    @Override
    protected boolean shouldNotFilter(HttpServletRequest req) {
        return !("POST".equals(req.getMethod()) && "/api/auth/login".equals(req.getRequestURI()));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        if (!bucketFor(req.getRemoteAddr()).tryConsume(1)) {
            res.setStatus(429);
            res.setContentType("application/json;charset=UTF-8");
            res.getWriter().write("{\"error\":\"Thao tác quá nhiều lần, vui lòng thử lại sau\"}");
            return;
        }
        chain.doFilter(req, res);
    }
}
```

#### Bước verify
- [ ] Có rate limit trên mọi API endpoint.
- [ ] Endpoint đắt có limit chặt hơn.
- [ ] Rate limit theo IP (anonymous) và theo user (authenticated).

### 8. Lộ dữ liệu nhạy cảm

#### Logging
```js
// SAI
console.log('User login:', { email, password })
console.log('Payment:', { cardNumber, cvv })

// ĐÚNG
console.log('User login:', { email, userId })
console.log('Payment:', { last4: card.last4, userId })
```

#### Thông báo lỗi
```js
// SAI
catch (error) {
  return { error: error.message, stack: error.stack }
}

// ĐÚNG
catch (error) {
  console.error('Lỗi nội bộ:', error)
  return { error: 'Có lỗi xảy ra. Vui lòng thử lại.' }
}
```

#### Bước verify
- [ ] Không log password, token, secret.
- [ ] Thông báo lỗi cho user là generic.
- [ ] Lỗi chi tiết chỉ ở server log.
- [ ] Không lộ stack trace ra client.

### 9. Bảo mật dependency

```powershell
# Backend (source_code/backend) — xem cây dependency, version do spring-boot-starter-parent quản lý
mvn -B dependency:tree
mvn -B versions:display-dependency-updates   # plugin tải từ Maven Central khi chạy

# Frontend (source_code/frontend)
npm audit
npm outdated
```

Quét CVE cho Maven (OWASP `dependency-check-maven`) chưa cấu hình — muốn thêm thì hỏi user.

#### Bước verify
- [ ] Dependency được cập nhật.
- [ ] `npm audit` (frontend) / OWASP dependency-check (backend, nếu đã cấu hình) không có CVE nghiêm trọng.
- [ ] `package-lock.json` đã commit; version Maven khai báo cố định ở parent `pom.xml`.
- [ ] Bật Dependabot.

## Test bảo mật tự động

```js
test('yêu cầu authentication', async () => {
  const res = await fetch('/api/protected')
  expect(res.status).toBe(401)
})

test('yêu cầu role admin', async () => {
  const res = await fetch('/api/admin', {
    headers: { Authorization: `Bearer ${userToken}` }
  })
  expect(res.status).toBe(403)
})

test('reject input không hợp lệ', async () => {
  const res = await fetch('/api/users', {
    method: 'POST',
    body: JSON.stringify({ email: 'sai-format' })
  })
  expect(res.status).toBe(400)
})

test('enforce rate limit', async () => {
  const requests = Array(101).fill(null).map(() => fetch('/api/endpoint'))
  const responses = await Promise.all(requests)
  expect(responses.some(r => r.status === 429)).toBe(true)
})
```

## Checklist trước khi deploy production

- [ ] **Secret**: không hard-code, đều ở env var.
- [ ] **Validate**: mọi input user đã validate.
- [ ] **SQL injection**: query đều parameterized.
- [ ] **XSS**: content user đã sanitize.
- [ ] **CSRF**: đã bật protection.
- [ ] **Auth**: token được xử lý an toàn.
- [ ] **Authorization**: có check role.
- [ ] **Rate limit**: đã bật trên mọi endpoint.
- [ ] **HTTPS**: enforce ở production.
- [ ] **Security header**: CSP, X-Frame-Options.
- [ ] **Error**: không lộ dữ liệu nhạy cảm.
- [ ] **Logging**: không log secret.
- [ ] **Dependency**: cập nhật, không có CVE.
- [ ] **CORS**: cấu hình đúng.
- [ ] **File upload**: validate (size, type).

## Tham khảo

- [OWASP Top 10](https://owasp.org/www-project-top-ten/)
- [Web Security Academy](https://portswigger.net/web-security)

**Lưu ý**: Bảo mật không phải tuỳ chọn. 1 lỗ hổng có thể phá toàn bộ hệ thống. Khi nghi ngờ, chọn cách an toàn hơn.

## Bối cảnh Pam Travel — đọc trước khi áp checklist

Checklist trên là chuẩn chung. Trạng thái thật của dự án (backend Spring Boot, frontend Vue):

| Mục | Hiện trạng | Hành động |
|---|---|---|
| 1. Secret | `source_code/backend/.env` (đã `.gitignore`), đọc qua `application.yml`; `JwtTokenProvider` dừng app nếu `JWT_SECRET` < 32 byte | Biến mới → cập nhật `.env.example`. Không đặt secret vào `VITE_*` |
| 2. Validate input | Trong service, ném `BusinessException.badRequest(...)` | Luôn validate ở service, không chỉ UI |
| 3. SQL injection | Spring Data JPA (derived query/JPQL/native có `:param`); route `POST /query` cũ **đã bỏ** | Không nối chuỗi vào `@Query`/`createNativeQuery` |
| 4. Auth/Authz | **Có** JWT (`JwtAuthenticationFilter` nạp lại user mỗi request), role ở `SecurityConfig`, chống IDOR bằng `CurrentUser.assertSelf/assertSelfOrAdmin` | Endpoint mới: kiểm path rơi vào quy tắc nào; API nhận `userId` phải `assertSelf`; BR theo role kiểm trong service bằng role từ DB |
| 5. XSS | Vue escape mặc định; JWT ở cookie HttpOnly nên XSS không đọc được token (L-10 đã sửa) nhưng vẫn gọi được API bằng cookie của nạn nhân | Không `v-html` dữ liệu user chưa sanitize |
| 6. CSRF | `csrf.disable()` nhưng phiên là cookie → giảm thiểu bằng `SameSite=Strict` + CORS chỉ cho origin cấu hình (PYC-01 §3.1) | Không hạ `SameSite`, không mở CORS `*`; thêm origin → cân nhắc lại CSRF |
| 7. Rate limiting | Có khoá theo tài khoản (BR-19: 5 lần → 15 phút) và OTP (5 lần huỷ mã, chờ 60 giây); **chưa** theo IP (L-08 còn một phần) | Đề xuất filter / `bucket4j` theo IP khi user muốn siết |
| 8. Lộ dữ liệu | Response là record `XxxSdo` qua mapper; 500 → `"Lỗi server"` | Không trả entity JPA (lộ `passwordHash`, `paymentPin`); không log PIN/OTP/token |
| 9. Dependency | Maven (parent pom) + npm (`source_code/frontend`) | Không tự nâng major (xem `dependency-hygiene.md`) |

Thêm cho dự án này:
- **PIN / OTP** (BR-11, BR-12): PIN bcrypt (`BCryptPasswordEncoder(10)`, đọc được hash `$2b$` cũ); OTP 6 số từ `OtpUtil` (SecureRandom, so sánh hằng thời gian), hạn 5 phút theo **giờ server**. OTP lưu bcrypt-hash ở `otp_codes`, dùng 1 lần, sai 5 lần huỷ mã, chờ 60 giây giữa 2 lần xin (L-09 đã sửa). `OTP_EXPOSE_IN_RESPONSE` phải `false` ở production (khi đó chưa có kênh gửi OTP — D-1).
- **Sai PIN/OTP/mật khẩu hiện tại → 400**, không 401 (401 làm frontend đăng xuất). Đăng nhập sai vẫn là 401.
- **Tiền** (BR-04, BR-09): mọi thay đổi số dư đi qua `WalletService.credit/debit` sau `UserRepo.findByIdForUpdate`, trong `@Transactional`; giữ ghế bằng `TripSeatStatusRepo.tryLockSeat`.
- **CORS**: giới hạn theo `CORS_ALLOWED_ORIGINS` (mặc định `http://localhost:5173`).
- **QR vé**: sinh tại trình duyệt bằng `qrcode` (`components/TicketQr`, L-05 đã sửa) — không gửi mã vé ra ngoài.
- **Upload ảnh**: `POST /api/files/images` chỉ PNG/JPEG/WebP ≤ 2 MB, kiểm magic bytes; không tin Content-Type/đuôi file; file ở `UPLOAD_DIR`.
- **Đăng nhập** phân biệt "Tài khoản không tồn tại" / "Mật khẩu không đúng" (`AuthServiceImpl.login`) → dò được user tồn tại; gộp message là thay đổi hành vi UI, hỏi user trước.

Sửa những mục kiến trúc trên là thay đổi lớn → **hỏi user trước**, nhưng **phải nêu** khi làm việc trong phạm vi liên quan.
