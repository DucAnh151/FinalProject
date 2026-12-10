<template>
  <div class="auth-page">
    <!-- LEFT PANEL — branding -->
    <div class="panel-left">
      <div class="brand">PAM TRAVEL</div>
      <div class="tagline">
        <h2>{{ ui.isEn ? 'SMART' : 'ĐẶT VÉ' }}<br><span>{{ ui.isEn ? 'TICKETING' : 'THÔNG MINH' }}</span></h2>
        <p>{{ ui.isEn ? 'Online bus ticketing system. Find trips, choose seats, pay securely.' : 'Hệ thống đặt vé xe khách trực tuyến. Tìm chuyến, chọn ghế, thanh toán an toàn.' }}</p>
      </div>
      <div class="features">
        <div class="feature"><span class="dot"></span> {{ ui.isEn ? 'Real-time seat map' : 'Sơ đồ ghế thời gian thực' }}</div>
        <div class="feature"><span class="dot"></span> {{ ui.isEn ? 'PIN + OTP checkout' : 'Thanh toán PIN + OTP' }}</div>
        <div class="feature"><span class="dot"></span> {{ ui.isEn ? 'QR code e-tickets' : 'Vé điện tử QR Code' }}</div>
        <div class="feature"><span class="dot"></span> {{ ui.isEn ? 'Automated check-in' : 'Soát vé tự động' }}</div>
      </div>
    </div>

    <!-- RIGHT PANEL — form -->
    <div class="panel-right">
      <div class="lang-switch">
        <button class="lang-btn" @click="ui.toggleLocale()">
          {{ ui.locale === 'vi' ? 'EN' : 'VI' }}
        </button>
        <button class="lang-btn theme-btn" @click="ui.toggleDark()">
          {{ ui.isDark ? '☀' : '◐' }}
        </button>
      </div>

      <div class="form-box">
        <div class="tabs">
          <div :class="['tab', { active: tab === 'login' }]"    @click="switchTab('login')">{{ ui.t.auth.login }}</div>
          <div :class="['tab', { active: tab === 'register' }]" @click="switchTab('register')">{{ ui.t.auth.register }}</div>
        </div>

        <!-- ── LOGIN ── -->
        <div v-if="tab === 'login'">
          <div class="form-title">{{ ui.t.auth.loginTitle }}</div>
          <div class="form-sub">{{ ui.t.auth.loginSub }}</div>

          <div v-if="error"   class="alert alert-error">{{ error }}</div>
          <div v-if="success" class="alert alert-success">{{ success }}</div>

          <div class="field">
            <label>{{ ui.t.auth.identifier }}</label>
            <input
              v-model.trim="loginForm.identifier"
              type="text"
              placeholder="abc@gmail.com"
              autocomplete="username"
              :disabled="loading"
              @keyup.enter="doLogin"
            />
          </div>
          <div class="field">
            <label>{{ ui.t.auth.password }}</label>
            <input
              v-model="loginForm.password"
              type="password"
              placeholder="••••"
              autocomplete="current-password"
              :disabled="loading"
              @keyup.enter="doLogin"
            />
          </div>

          <button class="btn-submit" :disabled="loading" @click="doLogin">
            <span v-if="loading" class="spinner"></span>
            <span>{{ loading ? ui.t.auth.loggingIn : ui.t.auth.loginBtn }}</span>
          </button>

          <div class="forgot-row">
            <a href="#" class="forgot-link" @click.prevent="openForgot">{{ ui.t.auth.forgotLink }}</a>
          </div>

          <div class="hint">
            <strong>{{ ui.isEn ? 'Test Accounts:' : 'Tài khoản thử nghiệm:' }}</strong><br>
            👤 admin@pamtravel.vn / admin123 (ADMIN)<br>
            👤 driver1@travel.vn / driver123 (DRIVER)<br>
            👤 khach1@gmail.com / customer123 (CUSTOMER)
          </div>
        </div>

        <!-- ── QUÊN MẬT KHẨU (PYC-01 §3.5): bước 1 nhập tài khoản, bước 2 nhập OTP + mật khẩu mới ── -->
        <div v-if="tab === 'forgot'">
          <div class="form-title">{{ ui.t.auth.forgotTitle }}</div>
          <div class="form-sub">{{ forgotStep === 1 ? ui.t.auth.forgotSub : ui.t.auth.forgotSubStep2 }}</div>

          <div v-if="error"   class="alert alert-error">{{ error }}</div>
          <div v-if="success" class="alert alert-success">{{ success }}</div>
          <div v-if="devOtp"  class="alert alert-success">{{ ui.t.auth.devOtp }} <strong>{{ devOtp }}</strong></div>

          <div class="field">
            <label>{{ ui.t.auth.identifier }}</label>
            <input
              v-model.trim="forgotForm.identifier"
              type="text"
              placeholder="abc@gmail.com"
              autocomplete="username"
              :disabled="loading || forgotStep === 2"
              @keyup.enter="doForgot"
            />
          </div>

          <template v-if="forgotStep === 2">
            <div class="field">
              <label>{{ ui.t.auth.otpLabel }}</label>
              <input v-model.trim="forgotForm.otp" type="text" inputmode="numeric" maxlength="6"
                placeholder="••••••" autocomplete="one-time-code" :disabled="loading" />
            </div>
            <div class="field-row" style="margin-top: 0">
              <div class="field">
                <label>{{ ui.t.auth.newPassword }}</label>
                <input v-model="forgotForm.newPassword" type="password" autocomplete="new-password" :disabled="loading" />
              </div>
              <div class="field">
                <label>{{ ui.t.auth.confirmPassword }}</label>
                <input v-model="forgotForm.confirm" type="password" autocomplete="new-password" :disabled="loading"
                  @keyup.enter="doReset" />
              </div>
            </div>
          </template>

          <button v-if="forgotStep === 1" class="btn-submit" :disabled="loading" @click="doForgot">
            <span v-if="loading" class="spinner"></span>
            <span>{{ loading ? ui.t.auth.sending : ui.t.auth.sendOtp }}</span>
          </button>
          <button v-else class="btn-submit" :disabled="loading" @click="doReset">
            <span v-if="loading" class="spinner"></span>
            <span>{{ loading ? ui.t.auth.resetting : ui.t.auth.resetBtn }}</span>
          </button>

          <div class="forgot-row">
            <a v-if="forgotStep === 2" href="#" class="forgot-link" @click.prevent="resendOtp">{{ ui.t.auth.resendOtp }}</a>
            <a href="#" class="forgot-link" @click.prevent="switchTab('login')">{{ ui.t.auth.backToLogin }}</a>
          </div>
        </div>

        <!-- ── REGISTER ── -->
        <div v-if="tab === 'register'">
          <div class="form-title">{{ ui.t.auth.registerTitle }}</div>
          <div class="form-sub">{{ ui.t.auth.registerSub }}</div>

          <div v-if="error"   class="alert alert-error">{{ error }}</div>
          <div v-if="success" class="alert alert-success">{{ success }}</div>

          <div class="field">
            <label>{{ ui.t.auth.fullName }} <span class="req">*</span></label>
            <input
              v-model.trim="regForm.fullName"
              type="text"
              placeholder="Nguyễn Văn A"
              :disabled="loading"
            />
          </div>
          <div class="field-row">
            <div class="field">
              <label>{{ ui.t.auth.phone }}</label>
              <input
                v-model.trim="regForm.phone"
                type="tel"
                placeholder="0901234567"
                :disabled="loading"
              />
            </div>
            <div class="field">
              <label>{{ ui.t.auth.email }}</label>
              <input
                v-model.trim="regForm.email"
                type="email"
                placeholder="email@gmail.com"
                :disabled="loading"
              />
            </div>
          </div>
          <div class="field-row" style="margin-top: 0">
            <div class="field">
              <label>{{ ui.t.auth.password }} <span class="req">*</span></label>
              <input
                v-model="regForm.password"
                type="password"
                placeholder="Tối thiểu 6 ký tự"
                :disabled="loading"
              />
            </div>
            <div class="field">
              <label>{{ ui.t.auth.confirmPassword }} <span class="req">*</span></label>
              <input
                v-model="regForm.confirm"
                type="password"
                placeholder="Nhập lại"
                :disabled="loading"
                @keyup.enter="doRegister"
              />
            </div>
          </div>

          <button class="btn-submit" :disabled="loading" @click="doRegister" style="margin-top:1.25rem">
            <span v-if="loading" class="spinner"></span>
            <span>{{ loading ? ui.t.auth.registering : ui.t.auth.registerBtn }}</span>
          </button>
        </div>

      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/store/modules/auth'
import * as authApi from '@/domains/pam/auth'
import { useUiStore } from '@/store/modules/ui'

const router = useRouter()
const route  = useRoute()
const auth   = useAuthStore()
const ui     = useUiStore()

const tab     = ref('login')
const loading = ref(false)
const error   = ref('')
const success = ref('')

const loginForm = ref({ identifier: '', password: '' })
const regForm   = ref({ fullName: '', phone: '', email: '', password: '', confirm: '' })

// Quên mật khẩu
const forgotStep = ref(1)
const devOtp     = ref('')
const forgotForm = ref({ identifier: '', otp: '', newPassword: '', confirm: '' })

// Chuyển tab từ query param (?tab=register)
onMounted(() => {
  if (route.query.tab === 'register') tab.value = 'register'

  // Hiển thị notice từ LandingView (khi guest tìm kiếm)
  const notice = sessionStorage.getItem('pam_login_notice')
  if (notice) {
    error.value = notice
    sessionStorage.removeItem('pam_login_notice')
  }
})

// Xoá thông báo khi đổi tab
function switchTab(newTab) {
  tab.value     = newTab
  error.value   = ''
  success.value = ''
}

function openForgot() {
  forgotForm.value = { identifier: loginForm.value.identifier, otp: '', newPassword: '', confirm: '' }
  forgotStep.value = 1
  devOtp.value = ''
  switchTab('forgot')
}

async function requestOtp() {
  const res = await authApi.forgotPassword({ identifier: forgotForm.value.identifier })
  success.value = res.data.message
  // Chỉ có khi backend bật pam.otp.expose-in-response (dev, chưa có kênh gửi SMS/email)
  devOtp.value = res.data.otp || ''
  forgotStep.value = 2
}

async function doForgot() {
  error.value = ''
  success.value = ''
  if (!forgotForm.value.identifier) { error.value = ui.t.auth.noIdentifier; return }
  loading.value = true
  try {
    await requestOtp()
  } catch (e) {
    error.value = e.response?.data?.error || ui.t.auth.forgotFailed
  } finally {
    loading.value = false
  }
}

async function resendOtp() {
  error.value = ''
  success.value = ''
  loading.value = true
  try {
    await requestOtp()
  } catch (e) {
    error.value = e.response?.data?.error || ui.t.auth.forgotFailed
  } finally {
    loading.value = false
  }
}

async function doReset() {
  error.value = ''
  success.value = ''
  const { identifier, otp, newPassword, confirm } = forgotForm.value
  if (!otp)                  { error.value = ui.t.auth.noOtp; return }
  if (newPassword.length < 6) { error.value = ui.t.auth.shortPassword; return }
  if (newPassword !== confirm) { error.value = ui.t.auth.passwordMismatch; return }

  loading.value = true
  try {
    await authApi.resetPassword({ identifier, otp, newPassword })
    loginForm.value = { identifier, password: '' }
    switchTab('login')
    success.value = ui.t.auth.resetSuccess
  } catch (e) {
    error.value = e.response?.data?.error || ui.t.auth.resetFailed
  } finally {
    loading.value = false
  }
}

watch(tab, () => {
  error.value   = ''
  success.value = ''
})

// Redirect về đúng trang sau login
function redirectAfterLogin() {
  const redirect = route.query.redirect
  if (redirect && redirect !== '/login') return router.push(redirect)
  if (auth.isAdmin)  return router.push('/admin')
  if (auth.isDriver) return router.push('/driver')
  router.push('/')  // Customer → LandingView (trang chủ thống nhất)
}

// ── ĐĂNG NHẬP ──
async function doLogin() {
  error.value   = ''
  success.value = ''

  const { identifier, password } = loginForm.value
  if (!identifier) { error.value = ui.t.auth.noIdentifier; return }
  if (!password)   { error.value = ui.t.auth.noPassword; return }

  loading.value = true
  try {
    await auth.login(identifier, password)
    const name = auth.user.fullName || auth.user.phone || auth.user.email
    success.value = ui.locale === 'vi' ? `✅ Xin chào ${name}! Đang chuyển trang...` : `✅ Hello ${name}! Redirecting...`
    setTimeout(redirectAfterLogin, 700)
  } catch (e) {
    error.value = e.response?.data?.error || (ui.locale === 'vi' ? 'Đăng nhập thất bại. Vui lòng thử lại.' : 'Login failed. Please try again.')
  } finally {
    loading.value = false
  }
}

// ── ĐĂNG KÝ ──
async function doRegister() {
  error.value   = ''
  success.value = ''

  const { fullName, phone, email, password, confirm } = regForm.value
  if (!fullName)            { error.value = ui.t.auth.noFullName; return }
  if (!phone && !email)     { error.value = ui.t.auth.noContact; return }
  if (password.length < 6)  { error.value = ui.t.auth.shortPassword; return }
  if (password !== confirm) { error.value = ui.t.auth.passwordMismatch; return }

  loading.value = true
  try {
    // Backend đặt cookie phiên ngay khi đăng ký → vào thẳng trang chủ, không bắt đăng nhập lại
    await auth.register(fullName, phone || null, email || null, password)
    success.value = ui.locale === 'vi' ? '✅ Tạo tài khoản thành công!' : '✅ Account created!'
    regForm.value = { fullName: '', phone: '', email: '', password: '', confirm: '' }
    setTimeout(redirectAfterLogin, 700)
  } catch (e) {
    error.value = e.response?.data?.error || (ui.locale === 'vi' ? 'Đăng ký thất bại. Vui lòng thử lại.' : 'Registration failed. Please try again.')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=Bebas+Neue&family=DM+Sans:wght@400;500;600&display=swap');

.auth-page {
  display: grid;
  grid-template-columns: 1fr 1fr;
  min-height: 100vh;
}

/* LEFT */
.panel-left {
  background: #0d0d0d;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 3rem;
  position: relative;
  overflow: hidden;
}
.panel-left::before {
  content: 'PAM';
  position: absolute;
  right: -2rem; top: -1rem;
  font-family: 'Bebas Neue', sans-serif;
  font-size: 14rem;
  color: rgba(255,255,255,0.03);
  pointer-events: none;
  line-height: 1;
}
.brand {
  font-family: 'Bebas Neue', sans-serif;
  font-size: 2rem;
  color: #e85d2f;
  letter-spacing: 3px;
}
.tagline h2 {
  font-family: 'Bebas Neue', sans-serif;
  font-size: 3.5rem;
  color: #fff;
  line-height: 1;
  letter-spacing: 1px;
  margin: 0 0 1rem;
}
.tagline h2 span { color: #e85d2f; }
.tagline p { color: #666; font-size: 0.9rem; line-height: 1.7; margin: 0; }
.features { display: flex; flex-direction: column; gap: 0.75rem; }
.feature { display: flex; align-items: center; gap: 0.75rem; color: #555; font-size: 0.82rem; }
.dot { width: 6px; height: 6px; background: #e85d2f; border-radius: 50%; flex-shrink: 0; }

/* RIGHT */
.panel-right {
  background: var(--page-bg);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 3rem 2rem;
  position: relative;
}
.lang-switch {
  position: absolute;
  top: 1.5rem;
  right: 1.5rem;
  display: flex;
  gap: 0.5rem;
}
.lang-btn {
  background: transparent;
  border: 1px solid var(--line);
  color: var(--text);
  border-radius: 6px;
  padding: 0.4rem 0.8rem;
  font-size: 0.82rem;
  font-weight: bold;
  cursor: pointer;
  transition: all 0.15s;
}
.lang-btn:hover {
  border-color: var(--accent);
  color: var(--accent);
}
.form-box { width: 100%; max-width: 400px; }

/* TABS */
.tabs { display: flex; border-bottom: 2px solid var(--line); margin-bottom: 2rem; }
.tab {
  padding: 0.75rem 1.5rem;
  font-size: 0.88rem;
  font-weight: 600;
  color: var(--muted);
  cursor: pointer;
  border-bottom: 2px solid transparent;
  margin-bottom: -2px;
  transition: all 0.15s;
  user-select: none;
}
.tab:hover:not(.active) { color: var(--text); }
.tab.active { color: var(--accent); border-bottom-color: var(--accent); }

/* FORM */
.form-title {
  font-family: 'Bebas Neue', sans-serif;
  font-size: 2rem;
  letter-spacing: 1px;
  margin-bottom: 0.35rem;
  color: var(--text);
}
.form-sub { font-size: 0.83rem; color: var(--muted); margin-bottom: 1.75rem; }
.req { color: var(--accent); }

.field { margin-bottom: 1.1rem; }
.field label {
  display: block;
  font-size: 0.72rem;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.8px;
  color: var(--muted);
  margin-bottom: 0.4rem;
}
.field input {
  width: 100%;
  border: 1.5px solid var(--line);
  border-radius: 8px;
  padding: 0.7rem 1rem;
  font-size: 0.9rem;
  font-family: 'DM Sans', sans-serif;
  background: var(--panel);
  color: var(--text);
  outline: none;
  transition: border-color 0.15s, box-shadow 0.15s;
}
.field input:focus {
  border-color: var(--accent);
  box-shadow: 0 0 0 3px rgba(232,93,47,0.1);
}
.field input:disabled { background: var(--page-bg); cursor: not-allowed; }
.field input::placeholder { color: #aaa; }
.field-row { display: grid; grid-template-columns: 1fr 1fr; gap: 0.75rem; }

/* BUTTON */
.btn-submit {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 0.5rem;
  background: var(--accent);
  color: #fff;
  border: none;
  border-radius: 8px;
  padding: 0.8rem;
  font-family: 'DM Sans', sans-serif;
  font-size: 0.95rem;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.15s, transform 0.1s;
  margin-top: 0.5rem;
}
.btn-submit:hover:not(:disabled) { background: var(--accent-hover); }
.btn-submit:active:not(:disabled) { transform: scale(0.99); }
.btn-submit:disabled { background: var(--line); cursor: not-allowed; }

/* SPINNER */
.spinner {
  width: 16px;
  height: 16px;
  border: 2px solid rgba(255,255,255,0.35);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.65s linear infinite;
  flex-shrink: 0;
}
@keyframes spin { to { transform: rotate(360deg); } }

/* ALERTS */
.alert {
  padding: 0.75rem 1rem;
  border-radius: 8px;
  font-size: 0.83rem;
  margin-bottom: 1.25rem;
  line-height: 1.5;
}
.alert-error   { background: #fdf0ef; color: #c0392b; border: 1px solid #f5c6c2; }
.alert-success { background: #edf7f1; color: #2d7a4f; border: 1px solid #b8dfc8; }

/* QUÊN MẬT KHẨU */
.forgot-row { display: flex; justify-content: space-between; margin-top: 1rem; }
.forgot-link { font-size: 0.82rem; color: var(--accent); text-decoration: none; }
.forgot-link:hover { text-decoration: underline; }

/* HINT */
.hint {
  margin-top: 1.5rem;
  padding: 1rem;
  background: var(--tag-bg);
  border-radius: 8px;
  font-size: 0.78rem;
  color: var(--muted);
  line-height: 1.8;
}
.hint strong { color: var(--text); }

/* RESPONSIVE */
@media (max-width: 720px) {
  .auth-page { grid-template-columns: 1fr; }
  .panel-left { display: none; }
}
</style>