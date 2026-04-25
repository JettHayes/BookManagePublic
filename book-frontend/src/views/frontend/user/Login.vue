<!-- Frontend component for Login. -->
<template>
  <div class="login-container">
    <div class="floating-shapes">
      <div class="shape shape-1"></div>
      <div class="shape shape-2"></div>
      <div class="shape shape-3"></div>
      <div class="shape shape-4"></div>
    </div>

    <div class="login-wrapper">
      <div class="brand-section">
        <div class="brand-content">
          <h1 class="site-name">图书管理模板</h1>
          <div class="slogan-wrapper">
            <p class="site-slogan">用于展示图书浏览、借阅管理与阅读助手的前端模板。</p>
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
          <div class="login-header">
            <h2>欢迎回来</h2>
            <p>登录您的账号，继续您的阅读之旅</p>
          </div>

          <el-form :model="loginForm" :rules="rules" ref="loginFormRef" class="login-form">
            <el-form-item prop="username">
              <div class="input-wrapper">
                <el-icon>
                  <User />
                </el-icon>
                <el-input v-model="loginForm.username" placeholder="用户名" class="custom-input">
                </el-input>
              </div>
            </el-form-item>

            <el-form-item prop="password">
              <div class="input-wrapper">
                <el-icon>
                  <Lock />
                </el-icon>
                <el-input v-model="loginForm.password" type="password" placeholder="密码" class="custom-input">
                </el-input>
              </div>
            </el-form-item>

            <div class="action-row">
              <el-checkbox v-model="rememberMe">记住我</el-checkbox>
              <router-link to="/forget" class="forget-link">忘记密码?</router-link>
            </div>

            <vue-captcha
              v-if="captchaSiteKey"
              ref="captchaRef"
              :sitekey="captchaSiteKey"
              size="invisible"
              @verify="onCaptchaVerify"
              @expired="onCaptchaExpired"
              @error="onCaptchaError"
            />

            <el-button type="primary" :loading="loading" @click="handleLogin" class="login-button">
              登录
            </el-button>

            <p v-if="captchaSiteKey" class="captcha-legal">
              已启用人机验证，请按模板说明接入对应服务。
            </p>

            <div class="register-cta">
              <p>还没有账号？<router-link to="/register" class="register-link">立即注册</router-link></p>
            </div>
          </el-form>
        </div>
      </div>
    </div>

    <footer class="site-footer">
      <p>Book Management Template © {{ new Date().getFullYear() }}</p>
    </footer>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/store/user'
import request from '@/utils/request'
import { User, Lock } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import VueCaptcha from '@hcaptcha/vue3-hcaptcha'
import { resolveCaptchaSiteKey } from '@/utils/captchaSiteKey'

const captchaSiteKey = resolveCaptchaSiteKey()
const captchaRef = ref(null)

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const loginFormRef = ref(null)
const loading = ref(false)
const rememberMe = ref(false)

const loginForm = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' }
  ]
}

const afterLoginSuccess = async (data) => {
  userStore.setUserInfo(data)
  if (data.roleType !== 'USER') {
    await router.isReady()
    router.push(route.query.redirect || '/back/dashboard')
  } else {
    const redirect = route.query.redirect || '/'
    router.push(redirect)
  }
}

const onCaptchaVerify = async (token) => {
  try {
    await request.post('/user/login', {
      username: loginForm.username,
      password: loginForm.password,
      captchaToken: token
    }, {
      successMsg: '登录成功',
      showDefaultMsg: true,
      onSuccess: async (data) => {
        await afterLoginSuccess(data)
      },
      onError: (error) => {
        console.error('登录失败:', error)
      }
    })
  } finally {
    loading.value = false
    captchaRef.value?.reset()
  }
}

const onCaptchaExpired = () => {
  captchaRef.value?.reset()
  loading.value = false
}

const onCaptchaError = () => {
  ElMessage.error('人机验证加载失败，请刷新页面重试')
  loading.value = false
}

const handleLogin = () => {
  loginFormRef.value.validate(async valid => {
    if (!valid) return
    loading.value = true
    if (captchaSiteKey) {
      captchaRef.value?.execute()
    } else {
      try {
        await request.post('/user/login', {
          username: loginForm.username,
          password: loginForm.password,
          captchaToken: ''
        }, {
          successMsg: '登录成功',
          showDefaultMsg: true,
          onSuccess: async (data) => {
            await afterLoginSuccess(data)
          },
          onError: (error) => {
            console.error('登录失败:', error)
          }
        })
      } finally {
        loading.value = false
      }
    }
  })
}
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;
@use '@/assets/style/mixins' as *;

.login-container {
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
  0% {
    transform: translate(0, 0) rotate(0deg);
  }

  50% {
    transform: translate(20px, 30px) rotate(4deg);
  }

  100% {
    transform: translate(-20px, -15px) rotate(-4deg);
  }
}

.login-wrapper {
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

  &::before {
    left: 0;
  }

  &::after {
    right: 0;
  }
}

.site-slogan {
  font-size: $text-md;
  line-height: 1.6;
  font-weight: 400;
  color: #CBD5E1;
  opacity: 1;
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

  0%,
  100% {
    transform: translateY(0) rotate(-15deg);
  }

  50% {
    transform: translateY(-15px) rotate(-10deg);
  }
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

.login-header {
  margin-bottom: $space-xl;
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

.login-form {
  margin-bottom: $space-lg;

  :deep(.el-form-item) {
    opacity: 0;
    animation: fadeInUpSoft 520ms cubic-bezier(0.22, 1, 0.36, 1) both;
  }

  :deep(.el-form-item:nth-of-type(1)) { animation-delay: 200ms; }
  :deep(.el-form-item:nth-of-type(2)) { animation-delay: 280ms; }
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

.action-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: $space-lg 0 $space-lg;
  padding: 0 $space-xs;
  opacity: 0;
  animation: fadeInUpSoft 520ms cubic-bezier(0.22, 1, 0.36, 1) 340ms both;

  .forget-link {
    color: $color-primary;
    font-size: $text-base;
    font-weight: 500;
    text-decoration: none;
    transition: all $duration-fast $ease-default;

    &:hover {
      color: $color-primary-light;
      text-decoration: underline;
    }
  }
}

.login-button {
  width: 100%;
  height: 56px;
  border-radius: $radius-md;
  font-size: $text-md;
  font-weight: 600;
  @include btn-primary;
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

.captcha-legal {
  font-size: 12px;
  color: $color-text-tertiary;
  line-height: 1.5;
  text-align: center;
  margin: (-$space-md) 0 $space-lg;

  a {
    color: $color-primary;
    text-decoration: none;

    &:hover {
      text-decoration: underline;
    }
  }
}

.register-cta {
  text-align: center;
  margin-top: $space-lg;
  opacity: 0;
  animation: fadeInUpSoft 520ms cubic-bezier(0.22, 1, 0.36, 1) 460ms both;

  p {
    color: $color-text-secondary;
    font-size: $text-md;
  }

  .register-link {
    color: $color-primary;
    font-weight: 600;
    font-size: $text-md;
    text-decoration: none;
    transition: all $duration-normal $ease-default;
    margin-left: $space-sm;

    &:hover {
      color: $color-primary-light;
      text-decoration: underline;
    }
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
  .login-wrapper,
  .brand-content,
  .floating-books,
  .form-container,
  .login-form :deep(.el-form-item),
  .action-row,
  .login-button,
  .register-cta,
  .site-footer {
    animation: none !important;
    opacity: 1 !important;
  }
}

@media (max-width: 992px) {
  .login-wrapper {
    flex-direction: column;
    min-height: auto;
    max-width: 600px;
  }

  .brand-section {
    padding: $space-lg;
  }

  .site-name {
    font-size: 42px;
  }

  .brand-image {
    margin-top: $space-lg;
    height: 150px;
  }

  .form-section {
    padding: $space-lg;
  }

  .form-container {
    max-width: 100%;
  }
}

@media (max-width: 576px) {
  .login-wrapper {
    width: 95%;
    border-radius: $radius-lg;
  }

  .brand-section {
    padding: $space-lg $space-md;
  }

  .site-name {
    font-size: 36px;
  }

  .site-slogan {
    font-size: $text-md;
  }

  .slogan-wrapper {

    &::before,
    &::after {
      width: 40px;
    }
  }

  .brand-image {
    height: 120px;
  }

  .form-section {
    padding: $space-lg $space-md;
  }

  .login-header h2 {
    font-size: 28px;
  }

  .login-button {
    height: 50px;
  }

  .form-container {
    padding: 0;
  }

  .input-wrapper {
    height: 52px;
  }

  :deep(.custom-input) {
    .el-input__inner {
      height: 48px;
    }
  }
}
</style>
