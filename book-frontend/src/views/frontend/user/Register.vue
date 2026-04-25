<!-- Frontend component for Register. -->
<template>
  <div class="register-container">
    <div class="floating-shapes">
      <div class="shape shape-1"></div>
      <div class="shape shape-2"></div>
      <div class="shape shape-3"></div>
      <div class="shape shape-4"></div>
    </div>

    <div class="register-wrapper">
      <div class="brand-section">
        <div class="brand-content">
          <h1 class="site-name">图书管理模板</h1>
          <div class="slogan-wrapper">
            <p class="site-slogan">注册入口示例，可按实际项目替换文案与字段。</p>
          </div>

          <div class="features-list">
            <div class="feature-item">
              <div class="feature-icon">
                <el-icon>
                  <Collection />
                </el-icon>
              </div>
              <div class="feature-text">
                <h3>图书浏览</h3>
                <p>展示图书列表、详情与分类入口</p>
              </div>
            </div>

            <div class="feature-item">
              <div class="feature-icon">
                <el-icon>
                  <StarFilled />
                </el-icon>
              </div>
              <div class="feature-text">
                <h3>借阅管理</h3>
                <p>展示借阅、归还和记录管理流程</p>
              </div>
            </div>

            <div class="feature-item">
              <div class="feature-icon">
                <el-icon>
                  <Connection />
                </el-icon>
              </div>
              <div class="feature-text">
                <h3>阅读助手</h3>
                <p>展示问答、推荐和功能引导示例</p>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="form-section">
        <div class="form-container">
          <div class="register-header">
            <h2>创建账号</h2>
            <p>填写示例信息完成注册流程</p>
          </div>

          <el-form :model="registerForm" :rules="rules" ref="registerFormRef" class="register-form">
            <div class="form-row">
              <el-form-item prop="username">
                <div class="input-wrapper">
                  <el-icon>
                    <User />
                  </el-icon>
                  <el-input v-model="registerForm.username" placeholder="用户名" class="custom-input">
                  </el-input>
                </div>
              </el-form-item>

              <el-form-item prop="name">
                <div class="input-wrapper">
                  <el-icon>
                    <UserFilled />
                  </el-icon>
                  <el-input v-model="registerForm.name" placeholder="显示名称（选填）" class="custom-input">
                  </el-input>
                </div>
              </el-form-item>
            </div>

            <div class="form-row">
              <el-form-item prop="password">
                <div class="input-wrapper">
                  <el-icon>
                    <Lock />
                  </el-icon>
                  <el-input
                    v-model="registerForm.password"
                    type="password"
                    placeholder="密码"
                    class="custom-input"
                    show-password
                  />
                </div>
              </el-form-item>

              <el-form-item prop="confirmPassword">
                <div class="input-wrapper">
                  <el-icon>
                    <Lock />
                  </el-icon>
                  <el-input
                    v-model="registerForm.confirmPassword"
                    type="password"
                    placeholder="确认密码"
                    class="custom-input"
                    show-password
                  />
                </div>
              </el-form-item>
            </div>

            <div class="form-row">
              <el-form-item prop="email">
                <div class="input-wrapper">
                  <el-icon>
                    <Message />
                  </el-icon>
                  <el-input v-model="registerForm.email" placeholder="电子邮箱" class="custom-input">
                  </el-input>
                </div>
              </el-form-item>

              <el-form-item prop="phone">
                <div class="input-wrapper">
                  <el-icon>
                    <Phone />
                  </el-icon>
                  <el-input v-model="registerForm.phone" placeholder="手机号（选填）" class="custom-input">
                  </el-input>
                </div>
              </el-form-item>
            </div>

            <div v-if="captchaSiteKey" class="captcha-row">
              <vue-captcha
                :sitekey="captchaSiteKey"
                @verify="t => { registerCaptchaToken = t }"
                @expired="registerCaptchaToken = ''"
                @error="registerCaptchaToken = ''"
              />
              <p class="captcha-legal">
                已启用人机验证，请按模板说明接入对应服务。
              </p>
            </div>

            <div class="terms-agreement">
              <el-checkbox v-model="agreement">我已阅读并同意</el-checkbox>
              <a href="#" class="terms-link">用户协议</a>和<a href="#" class="terms-link">隐私政策</a>
            </div>

            <el-button type="primary" :loading="loading" @click="handleRegister" class="register-button">
              注册账号
            </el-button>

            <div class="login-cta">
              <p>已有账号？</p>
              <router-link to="/login" class="login-link">立即登录</router-link>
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
import { useRouter } from 'vue-router'
import { User, Lock, Message, Phone, UserFilled, Collection, StarFilled, Connection } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import VueCaptcha from '@hcaptcha/vue3-hcaptcha'
import { resolveCaptchaSiteKey } from '@/utils/captchaSiteKey'

const captchaSiteKey = resolveCaptchaSiteKey()
const registerCaptchaToken = ref('')

const router = useRouter()
const registerFormRef = ref(null)
const loading = ref(false)
const agreement = ref(false)

const registerForm = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  email: '',
  phone: '',
  name: '',
  roleType: 'USER',
})

const validatePass2 = (rule, value, callback) => {
  if (value !== registerForm.password) {
    callback(new Error('两次输入密码不一致!'))
  } else {
    callback()
  }
}

const validateEmail = (rule, value, callback) => {
  const emailRegex = /^[a-zA-Z0-9_-]+(\.[a-zA-Z0-9_-]+)*@[a-zA-Z0-9_-]+(\.[a-zA-Z0-9_-]+)+$/
  if (!emailRegex.test(value)) {
    callback(new Error('邮箱格式不正确'))
  } else {
    callback()
  }
}

const validatePhone = (rule, value, callback) => {
  if (value && !/^1[3-9]\d{9}$/.test(value)) {
    callback(new Error('手机号格式不正确'))
  } else {
    callback()
  }
}

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 50, message: '用户名长度必须在3到50个字符之间', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 100, message: '密码长度必须在6到100个字符之间', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: validatePass2, trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { validator: validateEmail, trigger: 'blur' }
  ],
  phone: [
    { validator: validatePhone, trigger: 'blur' }
  ],

  name: [
    { required: false }
  ]
}

const handleRegister = () => {
  if (!agreement.value) {
    ElMessage.warning('请先阅读并同意用户协议和隐私政策');
    return;
  }
  if (captchaSiteKey && !registerCaptchaToken.value) {
    ElMessage.warning('请完成人机验证')
    return
  }

  registerFormRef.value.validate(async valid => {
    if (valid) {
      loading.value = true
      try {
        await request.post("/user/register", {
          ...registerForm,
          captchaToken: registerCaptchaToken.value || ''
        }, {
          successMsg: "注册成功",
          showDefaultMsg: true,
          onSuccess: () => {
            router.push('/login')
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

.register-container {
  position: relative;
  min-height: 100vh;
  width: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, $color-bg-page 0%, $color-bg-subtle 100%);
  overflow: hidden;
  padding: $space-xl 0;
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

.register-wrapper {
  position: relative;
  z-index: 5;
  width: 90%;
  max-width: 1260px;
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
  width: 100%;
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
  text-align: center;
}

.slogan-wrapper {
  position: relative;
  margin-bottom: $space-xl;
  text-align: center;

  &::before,
  &::after {
    content: '';
    position: absolute;
    height: 2px;
    width: 60px;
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

.features-list {
  margin-top: $space-xl;
}

.feature-item {
  display: flex;
  align-items: center;
  margin-bottom: $space-lg;
  background: rgba($color-bg-card, 0.08);
  border: 1px solid rgba($color-primary-light, 0.16);
  border-radius: $radius-lg;
  padding: $space-lg;
  transition: all $duration-normal $ease-default;
  opacity: 0;
  animation: fadeInUpSoft 560ms cubic-bezier(0.22, 1, 0.36, 1) both;

  &:hover {
    transform: translateY(-2px);
    background: rgba($color-bg-card, 0.12);
    box-shadow: 0 12px 28px rgba(15, 23, 42, 0.18);
  }

  .feature-icon {
    flex-shrink: 0;
    width: 60px;
    height: 60px;
    background: linear-gradient(135deg, rgba($color-primary-light, 0.22), rgba($color-accent, 0.18));
    border-radius: $radius-md;
    display: flex;
    align-items: center;
    justify-content: center;
    margin-right: $space-lg;

    .el-icon {
      font-size: 28px;
    }
  }

  .feature-text {
    h3 {
      font-size: $text-md;
      font-weight: 600;
      margin-bottom: $space-xs;
      color: #E2E8F0;
    }

    p {
      font-size: $text-base;
      line-height: 1.5;
      color: #94A3B8;
      opacity: 1;
    }
  }
}

.feature-item:nth-child(1) { animation-delay: 180ms; }
.feature-item:nth-child(2) { animation-delay: 260ms; }
.feature-item:nth-child(3) { animation-delay: 340ms; }

.form-section {
  flex: 1.2;
  background: rgba($color-bg-card, 0.96);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: $space-xl $space-xl;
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
  max-width: 600px;
  padding: $space-lg;
  border-radius: $radius-xl;
  background: rgba($color-bg-card, 0.78);
  box-shadow: 0 18px 40px rgba(15, 23, 42, 0.06);
  animation: fadeInUpSoft 620ms cubic-bezier(0.22, 1, 0.36, 1) 140ms both;
}

.register-header {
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

.register-form {
  margin-bottom: $space-lg;

  .form-row,
  .terms-agreement,
  .register-button,
  .login-cta {
    opacity: 0;
    animation: fadeInUpSoft 520ms cubic-bezier(0.22, 1, 0.36, 1) both;
  }

  .form-row:nth-of-type(1) { animation-delay: 200ms; }
  .form-row:nth-of-type(2) { animation-delay: 280ms; }
  .form-row:nth-of-type(3) { animation-delay: 360ms; }
  .terms-agreement { animation-delay: 420ms; }
  .register-button { animation-delay: 480ms; }
  .login-cta { animation-delay: 540ms; }
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 15px;
  margin-bottom: 15px;
}

.input-wrapper {
  position: relative;
  display: flex;
  align-items: center;
  background-color: $color-bg-subtle;
  border-radius: $radius-md;
  overflow: hidden;
  width: 100%;
  transition: all $duration-normal $ease-default;
  border: 2px solid transparent;
  height: 54px;

  .el-icon {
    padding: 0 15px;
    font-size: $text-md;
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

:deep(.custom-input) {
  .el-input__wrapper {
    box-shadow: none !important;
    padding: 0;
    padding-inline-end: 10px; 
    background-color: transparent;
  }

  .el-input__inner {
    height: 50px;
    font-size: $text-sm;
  }
}

.captcha-row {
  margin: $space-md 0 $space-lg;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: $space-sm;
}

.captcha-legal {
  font-size: 12px;
  color: $color-text-tertiary;
  line-height: 1.5;
  text-align: center;
  margin: 0;

  a {
    color: $color-primary;
    text-decoration: none;

    &:hover {
      text-decoration: underline;
    }
  }
}

.terms-agreement {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  margin: $space-lg 0;
  font-size: $text-base;
  color: $color-text-secondary;

  .terms-link {
    color: $color-primary;
    margin: 0 4px;
    text-decoration: none;
    font-weight: 500;

    &:hover {
      text-decoration: underline;
    }
  }
}

.register-button {
  width: 100%;
  height: 54px;
  border-radius: $radius-md;
  font-size: $text-md;
  font-weight: 600;
  @include btn-primary;

  &:hover {
    transform: translateY(-1px);
    box-shadow: 0 6px 16px rgba($color-primary, 0.3);
  }

  &:active {
    transform: translateY(0);
  }
}

.login-cta {
  display: flex;
  align-items: center;
  justify-content: center;
  margin-top: $space-lg;

  p {
    color: $color-text-secondary;
    margin-right: $space-sm;
    font-size: $text-sm;
  }

  .login-link {
    color: $color-primary;
    font-weight: 600;
    font-size: $text-md;
    text-decoration: none;
    transition: all $duration-normal $ease-default;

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
  .register-wrapper,
  .brand-content,
  .feature-item,
  .form-container,
  .register-form .form-row,
  .register-form .terms-agreement,
  .register-form .register-button,
  .register-form .login-cta,
  .site-footer {
    animation: none !important;
    opacity: 1 !important;
  }
}

@media (max-width: 1200px) {
  .register-wrapper {
    max-width: 1000px;
  }

  .feature-item {
    padding: 15px;

    .feature-icon {
      width: 50px;
      height: 50px;
      margin-right: 15px;

      .el-icon {
        font-size: 24px;
      }
    }
  }
}

@media (max-width: 992px) {
  .register-wrapper {
    flex-direction: column;
    max-width: 600px;
  }

  .brand-section,
  .form-section {
    padding: $space-xl $space-lg;
  }

  .site-name {
    font-size: 42px;
  }

  .features-list {
    margin-top: $space-lg;
  }

  .form-container {
    max-width: 100%;
  }
}

@media (max-width: 576px) {
  .register-container {
    padding: $space-lg 0;
  }

  .register-wrapper {
    width: 95%;
    border-radius: $radius-lg;
  }

  .brand-section,
  .form-section {
    padding: $space-lg $space-md;
  }

  .site-name {
    font-size: 36px;
  }

  .slogan-wrapper {
    margin-bottom: $space-lg;

    &::before,
    &::after {
      width: 40px;
    }
  }

  .feature-item {
    padding: $space-md;

    .feature-icon {
      width: 40px;
      height: 40px;
      margin-right: $space-sm;

      .el-icon {
        font-size: 20px;
      }
    }

    .feature-text {
      h3 {
        font-size: $text-md;
      }

      p {
        font-size: $text-xs;
      }
    }
  }

  .register-header h2 {
    font-size: 28px;
  }

  .form-row {
    grid-template-columns: 1fr;
  }

  .register-button {
    height: 50px;
  }
}
</style>
