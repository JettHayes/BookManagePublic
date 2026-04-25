<!-- Frontend component for FrontendLayout. -->
<template>
  <el-container class="frontend-layout">
    
    <el-header class="header" height="64px">
      <div class="header-container">
        <div class="logo">
          <router-link to="/">
            <el-icon class="logo-icon"><Reading /></el-icon>
            <span class="logo-text">图书管理模板</span>
          </router-link>
        </div>
        <nav class="main-nav">
          <router-link to="/" exact>首页</router-link>
          <router-link to="/book/list">图书浏览</router-link>
          <router-link to="/ai-chat">AI助手</router-link>
          <router-link to="/about">关于我们</router-link>
        </nav>
        <div class="user-actions">
          <template v-if="isLoggedIn">
            
            <el-badge :value="allNotifications.length" :hidden="allNotifications.length === 0" class="notification-badge">
              <el-popover
                placement="bottom"
                :width="320"
                trigger="click"
                @show="loadAllNotifications"
              >
                <template #reference>
                  <el-button class="notification-btn" :type="allNotifications.length > 0 ? 'danger' : 'info'" circle>
                    <el-icon><Bell /></el-icon>
                  </el-button>
                </template>
                
                <div class="notification-header">
                  <h3>借阅提醒</h3>
                </div>
                
                <el-divider />
                
                <div class="notification-list" v-if="allNotifications.length > 0">
                  
                  <template v-if="overdueNotifications.length > 0">
                    <div class="notification-category overdue">已逾期</div>
                    <div v-for="item in overdueNotifications" :key="item.id" class="notification-item overdue-item">
                      <el-avatar :size="40" :src="item.coverUrl ? ('/api' + item.coverUrl) : ''" class="book-avatar">
                        {{ item.bookTitle ? item.bookTitle[0] : '书' }}
                      </el-avatar>
                      <div class="notification-content">
                        <div class="notification-title">《{{ item.bookTitle }}》已逾期</div>
                        <div class="notification-info">
                          应还日期: {{ formatDate(item.planReturnTime) }}
                        </div>
                      </div>
                    </div>
                  </template>
                  
                  
                  <template v-if="expiryNotifications.length > 0">
                    <div class="notification-category expiry">即将到期</div>
                    <div v-for="item in expiryNotifications" :key="item.id" class="notification-item">
                      <el-avatar :size="40" :src="item.coverUrl ? ('/api' + item.coverUrl) : ''" class="book-avatar">
                        {{ item.bookTitle ? item.bookTitle[0] : '书' }}
                      </el-avatar>
                      <div class="notification-content">
                        <div class="notification-title">《{{ item.bookTitle }}》即将到期</div>
                        <div class="notification-info">
                          应还日期: {{ formatDate(item.planReturnTime) }}
                        </div>
                      </div>
                    </div>
                  </template>
                </div>
                
                <div v-else class="notification-empty">
                  <el-empty description="暂无借阅提醒" :image-size="60" />
                </div>
                
                <template v-if="allNotifications.length > 0">
                  <el-divider />
                  <div class="notification-footer">
                    <router-link to="/user/borrow">
                      <el-button type="primary" size="small">查看全部借阅</el-button>
                    </router-link>
                  </div>
                </template>
              </el-popover>
            </el-badge>
            
            <el-dropdown trigger="click" @command="handleCommand">
              <span class="user-dropdown">
                <el-avatar 
                  :size="36" 
                  :src="userInfo?.avatar ? ('/api' + userInfo.avatar) : ''" 
                  class="user-avatar"
                >
                  {{ getAvatarText() }}
                </el-avatar>
                <span class="username">{{ userInfo?.name || userInfo?.username }}</span>
                <el-icon><ArrowDown /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="profile">
                    <el-icon><User /></el-icon>个人信息
                  </el-dropdown-item>
                  <el-dropdown-item command="borrow">
                    <el-icon><Notebook /></el-icon>我的借阅
                  </el-dropdown-item>
                  <el-dropdown-item command="collection">
                    <el-icon><Star /></el-icon>我的收藏
                  </el-dropdown-item>
                  <el-dropdown-item command="comment">
                    <el-icon><ChatDotRound /></el-icon>我的评论
                  </el-dropdown-item>
                  <el-dropdown-item v-if="canAccessBackend" command="admin" divided>
                    <el-icon><Setting /></el-icon>进入后台
                  </el-dropdown-item>
                  <el-dropdown-item :divided="!canAccessBackend" command="logout">
                    <el-icon><SwitchButton /></el-icon>退出登录
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <router-link to="/login" class="login-btn">
              <el-button type="primary" plain size="small">登录</el-button>
            </router-link>
            <router-link to="/register" class="register-btn">
              <el-button type="primary" size="small">注册</el-button>
            </router-link>
          </template>
        </div>
      </div>
    </el-header>

    
    <el-main class="main-content">
      <router-view v-slot="{ Component, route }">
        <transition name="page-fade" mode="out-in" appear>
          <component :is="Component" :key="route.fullPath" />
        </transition>
      </router-view>
    </el-main>

    
    <el-footer class="footer" height="auto">
      <div class="footer-container">
        <div class="footer-content">
          <div class="footer-logo">
            <el-icon class="logo-icon"><Reading /></el-icon>
            <span class="logo-text">图书管理模板</span>
          </div>
        </div>
        <div class="copyright">
          <p>&copy; 2026 Book Management Template</p>
        </div>
      </div>
    </el-footer>
  </el-container>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useUserStore } from '@/store/user'
import { useRouter } from 'vue-router'
import { 
  ArrowDown, 
  Reading, 
  User, 
  Notebook, 
  Star, 
  ChatDotRound, 
  SwitchButton,
  Setting,
  Bell
} from '@element-plus/icons-vue'

const userStore = useUserStore()
const router = useRouter()

const isLoggedIn = computed(() => userStore.isLoggedIn)
const userInfo = computed(() => userStore.userInfo)
const canAccessBackend = computed(() => ['ADMIN', 'LIBRARIAN'].includes(userStore.roleType))
const expiryNotifications = computed(() => userStore.expiryNotifications)
const overdueNotifications = computed(() => userStore.overdueNotifications)
const allNotifications = computed(() => userStore.allNotifications)

const getAvatarText = () => {
  if (userInfo.value?.name) return userInfo.value.name[0]
  if (userInfo.value?.username) return userInfo.value.username[0]
  return 'U'
}

const handleCommand = (command) => {
  switch (command) {
    case 'profile':
      router.push('/profile')
      break
    case 'borrow':
      router.push('/user/borrow')
      break
    case 'collection':
      router.push('/user/collection')
      break
    case 'comment':
      router.push('/user/comment')
      break
    case 'admin':
      router.push('/back/dashboard')
      break
    case 'logout':
      userStore.logout()
      router.push('/login')
      break
  }
}

const loadAllNotifications = () => {
  if (userStore.isLoggedIn) {
    userStore.fetchAllNotifications();
  }
}

const formatDate = (dateTime) => {
  if (!dateTime) return '无';
  
  const date = new Date(dateTime);
  
  
  if (isNaN(date.getTime())) return dateTime;
  
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  
  return `${year}-${month}-${day}`;
}

onMounted(() => {
  if (userStore.isLoggedIn) {
    userStore.fetchAllNotifications();
  }
})
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;
@use '@/assets/style/mixins' as *;

$background-gradient: linear-gradient(135deg, $color-bg-page 0%, $color-bg-subtle 100%);

.frontend-layout {
  min-height: 100vh;
  background: $background-gradient;
  position: relative;

  &::before {
    content: '';
    position: fixed;
    inset: 0;
    pointer-events: none;
    background-image: linear-gradient(rgba($color-primary, 0.03) 1px, transparent 1px),
      linear-gradient(90deg, rgba($color-primary, 0.03) 1px, transparent 1px);
    background-size: 40px 40px;
    mask-image: linear-gradient(180deg, rgba(0, 0, 0, 0.28), transparent 70%);
  }
}

.main-content {
  position: relative;
}

:deep(.page-fade-enter-active),
:deep(.page-fade-leave-active) {
  will-change: opacity, transform;
}

.header {
  @include glass(0.85);
  box-shadow: $shadow-sm;
  position: sticky;
  top: 0;
  z-index: 100;
  padding: 0;
  height: 70px;
  transition: all $duration-normal $ease-default;
  border-bottom: 1px solid rgba($color-border, 0.72);

  &::after {
    content: '';
    position: absolute;
    left: 0;
    right: 0;
    bottom: 0;
    height: 1px;
    background: linear-gradient(90deg, transparent, rgba($color-primary, 0.45), transparent);
  }
  
  &:hover {
    box-shadow: $shadow-md;
  }
}

.header-container {
  max-width: 1400px;
  margin: 0 auto;
  padding: 0 24px;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.logo {
  a {
    display: flex;
    align-items: center;
    text-decoration: none;
    color: $color-text-primary;
    transition: all $duration-normal $ease-default;
    
    &:hover {
      transform: translateY(-1px);
    }
  }
  
  .logo-icon {
    font-size: 28px;
    margin-right: 12px;
    color: $color-primary;
    filter: drop-shadow(0 4px 10px rgba($color-primary, 0.2));
  }
  
  .logo-text {
    font-size: 22px;
    font-weight: 600;
    background: linear-gradient(135deg, $color-primary-light, $color-primary);
    -webkit-background-clip: text;
    -webkit-text-fill-color: transparent;
    letter-spacing: 1px;
  }
}

.main-nav {
  display: flex;
  gap: 32px;
  
  a {
    color: $color-text-secondary;
    text-decoration: none;
    font-size: 16px;
    font-weight: 500;
    padding: 8px 4px;
    position: relative;
    transition: all $duration-normal $ease-default;
    
    &::after {
      content: '';
      position: absolute;
      bottom: 0;
      left: 50%;
      width: 0;
      height: 2px;
      background: linear-gradient(135deg, $color-primary-light, $color-primary);
      transition: all 0.3s ease;
      transform: translateX(-50%);
    }
    
    &:hover, &.router-link-exact-active {
      color: $color-primary;
      
      &::after {
        width: 100%;
      }
    }
  }
}

.user-actions {
  display: flex;
  align-items: center;
  gap: 16px;
  
  .user-dropdown {
    display: flex;
    align-items: center;
    cursor: pointer;
    transition: all $duration-normal $ease-default;
    padding: 6px 12px;
    border-radius: 24px;
    @include glass(0.85);
    
    &:hover {
      transform: translateY(-1px);
      box-shadow: $shadow-sm;
    }
    
    .user-avatar {
      border: 2px solid rgba($color-bg-card, 0.92);
      box-shadow: $shadow-sm;
      background: linear-gradient(135deg, $color-primary-light, $color-primary);
      color: $color-text-inverse;
      font-weight: 600;
      transition: all $duration-normal $ease-default;
      
      &:hover {
        transform: scale(1.05);
      }
    }
    
    .username {
      margin: 0 8px;
      max-width: 120px;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
      font-weight: 500;
    }
  }
  
  .login-btn, .register-btn {
    text-decoration: none;
    
    .el-button {
      border-radius: 20px;
      padding: 8px 20px;
      font-weight: 500;
      transition: all $duration-normal $ease-default;
      
      &:hover {
        transform: translateY(-1px);
        box-shadow: $shadow-sm;
      }
    }
  }
}

.main-content {
  padding: 24px;
  min-height: calc(100vh - 70px - 200px);
}

.footer {
  position: relative;
  background: linear-gradient(180deg, $color-sidebar-bg 0%, $color-sidebar-bg-light 100%);
  color: $color-text-inverse;
  padding: 40px 0 20px;
  margin-top: auto;

  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    height: 1px;
    background: linear-gradient(90deg, transparent, rgba($color-primary-light, 0.6), transparent);
  }
}

.footer-container {
  max-width: 1400px;
  margin: 0 auto;
  padding: 0 24px;
}

.footer-content {
  display: flex;
  justify-content: center;
  margin-bottom: 30px;
}

.footer-logo {
  display: flex;
  align-items: center;
  
  .logo-icon {
    font-size: 28px;
    margin-right: 12px;
    color: $color-primary-light;
    filter: drop-shadow(0 2px 6px rgba($color-primary, 0.28));
  }
  
  .logo-text {
    font-size: 22px;
    font-weight: 600;
    letter-spacing: 1px;
  }
}

.copyright {
  text-align: center;
  padding-top: 20px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
  font-size: 14px;
  color: rgba($color-text-inverse, 0.72);
}

@media (max-width: 768px) {
  .header {
    height: auto;
  }
  
  .header-container {
    flex-wrap: wrap;
    padding: 12px 20px;
  }
  
  .main-nav {
    order: 3;
    width: 100%;
    justify-content: space-between;
    margin-top: 12px;
    gap: 20px;
    
    a {
      font-size: 14px;
    }
  }
  
  .logo {
    .logo-text {
      font-size: 18px;
    }
    
    .logo-icon {
      font-size: 24px;
    }
  }
  
  .user-actions {
    .user-dropdown {
      padding: 4px 8px;
      
      .username {
        max-width: 80px;
      }
    }
  }
  
  .footer-content {
    flex-direction: column;
    align-items: center;
    text-align: center;
  }
}

.notification-badge {
  margin-right: 16px;
}

.notification-btn {
  :deep(.el-button) {
    border-color: rgba($color-border, 0.8);
    background: rgba($color-bg-card, 0.88);
    color: $color-text-secondary;
    box-shadow: $shadow-sm;
  }

  transition: all $duration-normal $ease-default;
  
  &:hover {
    transform: scale(1.1);
  }
}

.notification-header {
  text-align: center;
  padding: 0 0 10px;
  
  h3 {
    margin: 0;
    font-size: 16px;
    font-weight: 600;
    color: $color-text-primary;
  }
}

.notification-list {
  max-height: 300px;
  overflow-y: auto;
}

.notification-item {
  display: flex;
  padding: 12px 0;
  border-bottom: 1px solid $color-border-light;
  
  &:last-child {
    border-bottom: none;
  }
  
  .book-avatar {
    margin-right: 12px;
    background: linear-gradient(135deg, $color-primary-light, $color-primary);
    color: $color-text-inverse;
    font-weight: 600;
  }
  
  .notification-content {
    flex: 1;
    
    .notification-title {
      font-size: 14px;
      font-weight: 500;
      margin-bottom: 4px;
      color: $color-text-primary;
    }
    
    .notification-info {
      font-size: 12px;
      color: $color-text-tertiary;
    }
  }
}

.notification-empty {
  padding: 20px 0;
  text-align: center;
}

.notification-footer {
  text-align: center;
  padding: 10px 0 0;
}

.notification-category {
  font-size: 16px;
  font-weight: 600;
  margin: 10px 0;
  padding: 5px 10px;
  color: $color-text-primary;
  border-radius: 4px;
}

.notification-category.overdue {
  color: $color-danger;
  background-color: rgba($color-danger, 0.1);
}

.notification-category.expiry {
  color: $color-warning;
  background-color: rgba($color-warning, 0.1);
}

.overdue-item {
  background-color: rgba($color-danger, 0.08);
  border-radius: 4px;
}

.overdue-item .notification-title {
  color: $color-danger;
  font-weight: 600;
}

.overdue-item .book-avatar {
  background: linear-gradient(135deg, rgba($color-danger, 0.92) 0%, rgba($color-primary-dark, 0.92) 100%);
}
</style>
