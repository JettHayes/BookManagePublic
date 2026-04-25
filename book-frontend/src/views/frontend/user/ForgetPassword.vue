<!-- Frontend component for ForgetPassword. -->
<template>
  <div class="forget-container">
    <div class="floating-shapes">
      <div class="shape shape-1"></div>
      <div class="shape shape-2"></div>
      <div class="shape shape-3"></div>
      <div class="shape shape-4"></div>
    </div>

    <div class="forget-wrapper">
      <div class="brand-section">
        <div class="brand-content">
          <h1 class="site-name">图书管理模板</h1>
          <div class="slogan-wrapper">
            <p class="site-slogan">密码重置流程示例，可按实际项目接入邮件验证服务。</p>
          </div>
          <div class="brand-image">
            <div class="floating-books">
              <div class="book book-1"></div>
              <div class="book book-2"></div>
              <div class="book book-3"></div>
            </div>
          </div>
        </div>
      </div>

      <div class="form-section">
        <div class="form-container">
          <div class="forget-header">
            <h2>找回密码</h2>
            <p>{{ step === 1 ? '请输入注册邮箱获取验证码' : '请输入收到的验证码并设置新密码' }}</p>
          </div>

          <div class="step-indicator">
            <div class="step" :class="{ active: step >= 1, done: step > 1 }">
              <span class="step-num">1</span>
              <span class="step-label">验证邮箱</span>
            </div>
            <div class="step-line" :class="{ active: step > 1 }"></div>
            <div class="step" :class="{ active: step >= 2 }">
              <span class="step-num">2</span>
              <span class="step-label">重置密码</span>
            </div>
          </div>

          <el-form
            v-if="step === 1"
            :model="emailForm"
            :rules="emailRules"
            ref="emailFormRef"
            class="forget-form"
            @submit.prevent
          >
            <el-form-item prop="email">
              <div class="input-wrapper">
                <el-icon><Message /></el-icon>
                <el-input
                  v-model="emailForm.email"
                  placeholder="请输入注册邮箱"
                  class="custom-input"
                  @keyup.enter="handleSendCode"
                />
              </div>
            </el-form-item>

            <el-button
              type="primary"
              :loading="sending"
              @click="handleSendCode"
              class="primary-button"
            >
              发送验证码
            </el-button>

            <div class="back-cta">
              <p>想起密码了？<router-link to="/login" class="back-link">返回登录</router-link></p>
            </div>
          </el-form>

          <el-form
            v-else
            :model="resetForm"
            :rules="resetRules"
            ref="resetFormRef"
            class="forget-form"
            @submit.prevent
          >
            <el-form-item prop="email">
              <div class="input-wrapper readonly">
                <el-icon><Message /></el-icon>
                <el-input v-model="resetForm.email" readonly class="custom-input" />
              </div>
            </el-form-item>

            <el-form-item prop="code">
              <div class="input-wrapper code-wrapper">
                <el-icon><Key /></el-icon>
                <el-input
                  v-model="resetForm.code"
                  placeholder="6 位邮箱验证码"
                  maxlength="6"
                  class="custom-input"
                />
                <el-button
                  text
                  :disabled="countdown > 0 || sending"
                  :loading="sending"
                  class="resend-button"
                  @click="handleSendCode"
                >
                  {{ countdown > 0 ? `${countdown}s 后重发` : '重新发送' }}
                </el-button>
              </div>
            </el-form-item>

            <el-form-item prop="newPassword">
              <div class="input-wrapper">
                <el-icon><Lock /></el-icon>
                <el-input
                  v-model="resetForm.newPassword"
                  type="password"
                  show-password
                  placeholder="新密码（至少 6 位）"
                  class="custom-input"
                />
              </div>
            </el-form-item>

            <el-form-item prop="confirmPassword">
              <div class="input-wrapper">
                <el-icon><Lock /></el-icon>
                <el-input
                  v-model="resetForm.confirmPassword"
                  type="password"
                  show-password
                  placeholder="确认新密码"
                  class="custom-input"
                />
              </div>
            </el-form-item>

            <el-button
              type="primary"
              :loading="resetting"
              @click="handleReset"
              class="primary-button"
            >
              重置密码
            </el-button>

            <div class="back-cta">
              <a href="javascript:void(0)" class="back-link" @click="goBackStep">更换邮箱</a>
              <span class="divider">|</span>
              <router-link to="/login" class="back-link">返回登录</router-link>
            </div>
          </el-form>
        </div>
      </div>
    </div>

    <vue-captcha
      v-if="captchaSiteKey"
      ref="forgetCaptchaRef"
      :sitekey="captchaSiteKey"
      size="invisible"
      @verify="onForgetCaptchaVerify"
      @expired="onForgetCaptchaExpired"
      @error="onForgetCaptchaError"
    />

    <footer class="site-footer">
      <p>Book Management Template © {{ new Date().getFullYear() }}</p>
    </footer>
  </div>
</template>

<script setup>
import { ref, reactive, onBeforeUnmount } from 'vue'
import { Message, Lock, Key } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import VueCaptcha from '@hcaptcha/vue3-hcaptcha'
import { resolveCaptchaSiteKey } from '@/utils/captchaSiteKey'

const captchaSiteKey = resolveCaptchaSiteKey()
const forgetCaptchaRef = ref(null)
const forgetCaptchaPending = ref(null)

const step = ref(1)
const sending = ref(false)
const resetting = ref(false)
const countdown = ref(0)
let countdownTimer = null

const emailFormRef = ref(null)
const resetFormRef = ref(null)

const emailForm = reactive({
  email: ''
})

const resetForm = reactive({
  email: '',
  code: '',
  newPassword: '',
  confirmPassword: ''
})

const emailRules = {
  email: [
    { required: true, message: '请输入注册邮箱', trigger: 'blur' },
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
  ]
}

const resetRules = {
  code: [
    { required: true, message: '请输入验证码', trigger: 'blur' },
    { len: 6, message: '验证码为 6 位数字', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 100, message: '密码长度需在 6 到 100 位之间', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== resetForm.newPassword) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}

const startCountdown = (seconds = 60) => {
  countdown.value = seconds
  if (countdownTimer) clearInterval(countdownTimer)
  countdownTimer = setInterval(() => {
    countdown.value -= 1
    if (countdown.value <= 0) {
      clearInterval(countdownTimer)
      countdownTimer = null
    }
  }, 1000)
}

const runSendCodeWithToken = async (captchaToken) => {
  const email = step.value === 1 ? emailForm.email : resetForm.email
  await request.post('/user/forget/send-code', { email: email.trim(), captchaToken }, {
    showDefaultMsg: true,
    onSuccess: () => {
      if (step.value === 1) {
        resetForm.email = email.trim()
        step.value = 2
      }
      startCountdown(60)
    }
  })
}

const onForgetCaptchaVerify = async (token) => {
  const kind = forgetCaptchaPending.value
  forgetCaptchaPending.value = null
  try {
    if (kind === 'send') {
      await runSendCodeWithToken(token)
    } else if (kind === 'reset') {
      await request.post('/user/forget/reset', {
        email: resetForm.email.trim(),
        code: resetForm.code.trim(),
        newPassword: resetForm.newPassword,
        confirmPassword: resetForm.confirmPassword,
        captchaToken: token
      }, {
        successMsg: '密码重置成功，请使用新密码登录',
        showDefaultMsg: true,
        onSuccess: () => {
          if (countdownTimer) {
            clearInterval(countdownTimer)
            countdownTimer = null
          }
          window.location.href = '/login'
        }
      })
    }
  } finally {
    sending.value = false
    resetting.value = false
    forgetCaptchaRef.value?.reset()
  }
}

const onForgetCaptchaExpired = () => {
  forgetCaptchaPending.value = null
  sending.value = false
  resetting.value = false
  forgetCaptchaRef.value?.reset()
}

const onForgetCaptchaError = () => {
  forgetCaptchaPending.value = null
  sending.value = false
  resetting.value = false
  ElMessage.error('人机验证加载失败，请刷新页面重试')
  forgetCaptchaRef.value?.reset()
}

const handleSendCode = async () => {
  if (countdown.value > 0 || sending.value) return

  const targetForm = step.value === 1 ? emailFormRef.value : null
  const email = step.value === 1 ? emailForm.email : resetForm.email

  if (targetForm) {
    const valid = await targetForm.validate().catch(() => false)
    if (!valid) return
  }
  if (!email) return

  if (captchaSiteKey) {
    sending.value = true
    forgetCaptchaPending.value = 'send'
    forgetCaptchaRef.value?.execute()
    return
  }

  sending.value = true
  try {
    await runSendCodeWithToken('')
  } finally {
    sending.value = false
  }
}

const handleReset = () => {
  resetFormRef.value.validate(async valid => {
    if (!valid) return
    if (captchaSiteKey) {
      resetting.value = true
      forgetCaptchaPending.value = 'reset'
      forgetCaptchaRef.value?.execute()
      return
    }
    resetting.value = true
    try {
      await request.post('/user/forget/reset', {
        email: resetForm.email.trim(),
        code: resetForm.code.trim(),
        newPassword: resetForm.newPassword,
        confirmPassword: resetForm.confirmPassword,
        captchaToken: ''
      }, {
        successMsg: '密码重置成功，请使用新密码登录',
        showDefaultMsg: true,
        onSuccess: () => {
          if (countdownTimer) {
            clearInterval(countdownTimer)
            countdownTimer = null
          }
          window.location.href = '/login'
        }
      })
    } finally {
      resetting.value = false
    }
  })
}

const goBackStep = () => {
  step.value = 1
  resetForm.code = ''
  resetForm.newPassword = ''
  resetForm.confirmPassword = ''
}

onBeforeUnmount(() => {
  if (countdownTimer) {
    clearInterval(countdownTimer)
    countdownTimer = null
  }
})
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;
@use '@/assets/style/mixins' as *;

.forget-container {
  position: relative;
  min-height: 100vh;
  width: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, $color-bg-page 0%, $color-bg-subtle 100%);
  overflow: hidden;
}

.floating-shapes {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  z-index: 1;
  pointer-events: none;

  .shape {
    position: absolute;
    border-radius: 50%;
    opacity: 0.12;

    &.shape-1 {
      top: 10%;
      left: 5%;
      width: 250px;
      height: 250px;
      background: linear-gradient(120deg, $color-primary-light, $color-primary);
      animation: float 20s infinite alternate ease-in-out;
    }

    &.shape-2 {
      bottom: 10%;
      right: 10%;
      width: 350px;
      height: 350px;
      background: linear-gradient(120deg, $color-primary, $color-primary-dark);
      animation: float 25s infinite alternate-reverse ease-in-out;
    }

    &.shape-3 {
      top: 60%;
      left: 15%;
      width: 150px;
      height: 150px;
      background: linear-gradient(120deg, $color-primary-dark, $color-primary-light);
      animation: float 18s infinite alternate ease-in-out 2s;
    }

    &.shape-4 {
      top: 20%;
      right: 20%;
      width: 200px;
      height: 200px;
      background: linear-gradient(120deg, $color-primary-light, $color-primary-dark);
      animation: float 22s infinite alternate-reverse ease-in-out 3s;
    }
  }
}

@keyframes float {
  0% { transform: translate(0, 0) rotate(0deg); }
  50% { transform: translate(20px, 30px) rotate(4deg); }
  100% { transform: translate(-20px, -15px) rotate(-4deg); }
}

.forget-wrapper {
  position: relative;
  z-index: 5;
  width: 85%;
  max-width: 1160px;
  min-height: 600px;
  display: flex;
  border-radius: $radius-xl;
  overflow: hidden;
  @include glass(0.92);
  box-shadow: $shadow-xl;
  border: 1px solid rgba($color-border, 0.72);
  animation: fadeInUpSoft 620ms cubic-bezier(0.22, 1, 0.36, 1) both;
}

.brand-section {
  flex: 1;
  background: linear-gradient(160deg, rgba($color-sidebar-bg, 0.98) 0%, rgba($color-primary-dark, 0.95) 58%, rgba($color-primary, 0.9) 100%);
  color: $color-text-inverse;
  padding: $space-2xl $space-xl;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  overflow: hidden;
  border-right: 1px solid rgba($color-primary-light, 0.18);

  background-image:
    linear-gradient(rgba($color-primary-light, 0.06) 1px, transparent 1px),
    linear-gradient(90deg, rgba($color-primary-light, 0.06) 1px, transparent 1px),
    linear-gradient(160deg, rgba($color-sidebar-bg, 0.98) 0%, rgba($color-primary-dark, 0.95) 58%, rgba($color-primary, 0.9) 100%);
  background-size: 48px 48px, 48px 48px, auto;

  &::before,
  &::after {
    content: '';
    position: absolute;
    border-radius: 50%;
    background: radial-gradient(circle, rgba($color-accent, 0.18) 0%, rgba($color-accent, 0) 70%);
  }

  &::before {
    width: 400px;
    height: 400px;
    bottom: -200px;
    right: -200px;
  }

  &::after {
    width: 300px;
    height: 300px;
    top: -150px;
    left: -150px;
  }
}

.brand-content {
  position: relative;
  z-index: 2;
  text-align: center;
  max-width: 500px;
  animation: fadeInUpSoft 680ms cubic-bezier(0.22, 1, 0.36, 1) 80ms both;
}

.site-name {
  font-size: $text-3xl;
  font-weight: 700;
  margin-bottom: $space-lg;
  letter-spacing: 2px;
  text-shadow: 0 4px 16px rgba(15, 23, 42, 0.28);
  color: $color-text-inverse;
}

.slogan-wrapper {
  position: relative;
  margin-bottom: $space-xl;

  &::before,
  &::after {
    content: '';
    position: absolute;
    height: 2px;
    width: 80px;
    background: linear-gradient(90deg, rgba($color-accent, 0.5), rgba($color-primary-light, 0.1));
    top: 50%;
    transform: translateY(-50%);
  }

  &::before { left: 0; }
  &::after { right: 0; }
}

.site-slogan {
  font-size: $text-md;
  line-height: 1.6;
  font-weight: 400;
  color: #CBD5E1;
  margin: 0 auto;
  max-width: 84%;
}

.brand-image {
  margin-top: $space-xl;
  height: 200px;
  position: relative;
}

.floating-books {
  position: relative;
  height: 100%;
  animation: fadeIn 760ms cubic-bezier(0.22, 1, 0.36, 1) 160ms both;

  .book {
    position: absolute;
    border-radius: $radius-sm;
    border: 1px solid rgba($color-primary-light, 0.18);
    box-shadow: 0 10px 24px rgba(15, 23, 42, 0.16);

    &::before {
      content: '';
      position: absolute;
      height: 80%;
      width: 2px;
      background: rgba($color-accent-light, 0.45);
      left: 15%;
      top: 10%;
    }

    &.book-1 {
      height: 160px;
      width: 120px;
      transform: rotate(-15deg);
      left: 30%;
      top: 10%;
      animation: float-book 6s infinite ease-in-out;
      background: linear-gradient(120deg, rgba($color-primary-light, 0.3), rgba($color-accent, 0.08));
    }

    &.book-2 {
      height: 140px;
      width: 105px;
      transform: rotate(5deg);
      right: 25%;
      top: 20%;
      animation: float-book 8s infinite ease-in-out 1s;
      background: linear-gradient(120deg, rgba($color-accent, 0.22), rgba($color-primary-light, 0.04));
    }

    &.book-3 {
      height: 120px;
      width: 90px;
      transform: rotate(20deg);
      left: 15%;
      bottom: 15%;
      animation: float-book 7s infinite ease-in-out 0.5s;
      background: linear-gradient(120deg, rgba($color-primary-light, 0.16), rgba($color-accent, 0.03));
    }
  }
}

@keyframes float-book {
  0%, 100% { transform: translateY(0) rotate(-15deg); }
  50% { transform: translateY(-15px) rotate(-10deg); }
}

.form-section {
  flex: 1;
  background: rgba($color-bg-card, 0.96);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: $space-xl;
  position: relative;

  &::before {
    content: '';
    position: absolute;
    top: $space-xl;
    bottom: $space-xl;
    left: 0;
    width: 1px;
    background: linear-gradient(180deg, transparent, rgba($color-primary, 0.16), transparent);
  }
}

.form-container {
  width: 100%;
  max-width: 450px;
  padding: $space-lg;
  border-radius: $radius-xl;
  background: rgba($color-bg-card, 0.78);
  box-shadow: 0 18px 40px rgba(15, 23, 42, 0.06);
  animation: fadeInUpSoft 620ms cubic-bezier(0.22, 1, 0.36, 1) 140ms both;
}

.forget-header {
  margin-bottom: $space-lg;
  text-align: center;

  h2 {
    font-size: $text-2xl;
    font-weight: 600;
    color: $color-text-primary;
    margin-bottom: $space-sm;
  }

  p {
    font-size: $text-md;
    color: $color-text-secondary;
    line-height: 1.5;
  }
}

.step-indicator {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: $space-sm;
  margin-bottom: $space-xl;

  .step {
    display: flex;
    align-items: center;
    gap: $space-xs;
    color: $color-text-tertiary;
    transition: color $duration-normal $ease-default;

    .step-num {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      width: 28px;
      height: 28px;
      border-radius: 50%;
      background: $color-bg-subtle;
      border: 1px solid $color-border;
      font-size: $text-sm;
      font-weight: 600;
      transition: all $duration-normal $ease-default;
    }

    .step-label {
      font-size: $text-base;
      font-weight: 500;
    }

    &.active {
      color: $color-primary;

      .step-num {
        background: $color-primary;
        color: $color-text-inverse;
        border-color: $color-primary;
        box-shadow: 0 4px 10px rgba($color-primary, 0.25);
      }
    }

    &.done .step-num {
      background: $color-primary-light;
      border-color: $color-primary-light;
      color: $color-text-inverse;
    }
  }

  .step-line {
    flex-shrink: 0;
    width: 48px;
    height: 2px;
    background: $color-border;
    transition: background $duration-normal $ease-default;

    &.active {
      background: $color-primary-light;
    }
  }
}

.forget-form {
  margin-bottom: $space-md;

  :deep(.el-form-item) {
    opacity: 0;
    animation: fadeInUpSoft 520ms cubic-bezier(0.22, 1, 0.36, 1) both;
  }

  :deep(.el-form-item:nth-of-type(1)) { animation-delay: 160ms; }
  :deep(.el-form-item:nth-of-type(2)) { animation-delay: 220ms; }
  :deep(.el-form-item:nth-of-type(3)) { animation-delay: 280ms; }
  :deep(.el-form-item:nth-of-type(4)) { animation-delay: 340ms; }
}

.input-wrapper {
  position: relative;
  display: flex;
  align-items: center;
  background-color: $color-bg-subtle;
  border-radius: $radius-md;
  overflow: hidden;
  transition: all $duration-normal $ease-default;
  border: 2px solid transparent;
  height: 56px;
  margin-bottom: $space-lg;

  .el-icon {
    padding: 0 15px;
    font-size: $text-lg;
    color: $color-text-tertiary;
  }

  &:hover,
  &:focus-within {
    background-color: $color-bg-card;
    border-color: $color-primary-light;
    box-shadow: 0 4px 12px rgba($color-primary, 0.12);

    .el-icon {
      color: $color-primary-light;
    }
  }

  &.readonly {
    background-color: rgba($color-bg-subtle, 0.6);

    &:hover,
    &:focus-within {
      border-color: transparent;
      box-shadow: none;

      .el-icon {
        color: $color-text-tertiary;
      }
    }
  }

  &.code-wrapper {
    padding-right: $space-xs;

    .resend-button {
      flex-shrink: 0;
      height: 36px;
      padding: 0 12px;
      font-size: $text-base;
      color: $color-primary;

      &:hover:not(:disabled) {
        color: $color-primary-light;
        background: rgba($color-primary, 0.06);
      }

      &:disabled {
        color: $color-text-tertiary;
      }
    }
  }
}

:deep(.input-wrapper) {
  width: 100% !important;
}

:deep(.custom-input) {
  .el-input__wrapper {
    box-shadow: none !important;
    padding: 0;
    width: 100% !important;
    background-color: transparent;
  }

  .el-input__inner {
    height: 52px;
    font-size: $text-md;
    width: 100% !important;
    padding-right: 15px;
  }
}

.primary-button {
  width: 100%;
  height: 56px;
  border-radius: $radius-md;
  font-size: $text-md;
  font-weight: 600;
  @include btn-primary;
  margin-top: $space-xs;
  margin-bottom: $space-lg;
  opacity: 0;
  animation: fadeInUpSoft 520ms cubic-bezier(0.22, 1, 0.36, 1) 400ms both;

  &:hover {
    transform: translateY(-1px);
    box-shadow: 0 6px 16px rgba($color-primary, 0.3);
  }

  &:active {
    transform: translateY(0);
  }
}

.back-cta {
  text-align: center;
  margin-top: $space-md;
  opacity: 0;
  animation: fadeInUpSoft 520ms cubic-bezier(0.22, 1, 0.36, 1) 460ms both;

  p {
    color: $color-text-secondary;
    font-size: $text-md;
    margin: 0;
  }

  .back-link {
    color: $color-primary;
    font-weight: 600;
    font-size: $text-md;
    text-decoration: none;
    transition: all $duration-normal $ease-default;
    margin-left: $space-xs;

    &:hover {
      color: $color-primary-light;
      text-decoration: underline;
    }
  }

  .divider {
    margin: 0 $space-sm;
    color: $color-text-tertiary;
  }
}

.site-footer {
  position: relative;
  z-index: 5;
  margin-top: $space-lg;
  text-align: center;
  color: $color-text-tertiary;
  font-size: $text-base;
  padding: $space-sm 0;
  animation: fadeIn 520ms cubic-bezier(0.22, 1, 0.36, 1) 320ms both;
}

@media (prefers-reduced-motion: reduce) {
  .forget-wrapper,
  .brand-content,
  .floating-books,
  .form-container,
  .forget-form :deep(.el-form-item),
  .primary-button,
  .back-cta,
  .site-footer {
    animation: none !important;
    opacity: 1 !important;
  }
}

@media (max-width: 992px) {
  .forget-wrapper {
    flex-direction: column;
    min-height: auto;
    max-width: 600px;
  }

  .brand-section { padding: $space-lg; }
  .site-name { font-size: 42px; }
  .brand-image { margin-top: $space-lg; height: 150px; }
  .form-section { padding: $space-lg; }
  .form-container { max-width: 100%; }
}

@media (max-width: 576px) {
  .forget-wrapper {
    width: 95%;
    border-radius: $radius-lg;
  }

  .brand-section { padding: $space-lg $space-md; }
  .site-name { font-size: 36px; }
  .site-slogan { font-size: $text-md; }

  .slogan-wrapper {
    &::before, &::after { width: 40px; }
  }

  .brand-image { height: 120px; }
  .form-section { padding: $space-lg $space-md; }
  .forget-header h2 { font-size: 28px; }
  .primary-button { height: 50px; }
  .form-container { padding: 0; }
  .input-wrapper { height: 52px; }

  :deep(.custom-input) {
    .el-input__inner { height: 48px; }
  }

  .step-indicator .step-line { width: 32px; }
}
</style>
