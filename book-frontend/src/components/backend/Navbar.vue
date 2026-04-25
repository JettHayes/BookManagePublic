<!-- Frontend component for Navbar. -->
<template>
  <div class="navbar">
    <div class="left-menu">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/back/dashboard' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item v-if="route.meta.title">{{ route.meta.title }}</el-breadcrumb-item>
      </el-breadcrumb>
    </div>

    <div class="right-menu">
      <div class="right-menu-item" @click="toggleFullScreen">
        <el-icon :size="20">
          <component :is="isFullscreen ? Aim : FullScreen" />
        </el-icon>
      </div>

      <el-dropdown trigger="click">
        <div class="avatar-wrapper">
          <el-avatar :size="32" :src="'/api' + userInfo?.avatar">
            {{ userInfo?.name?.charAt(0)?.toUpperCase() || userInfo?.username?.charAt(0)?.toUpperCase() }}
          </el-avatar>
          <span class="user-name">{{ userInfo?.name || userInfo?.username }}</span>
          <el-icon class="el-icon--right">
            <ArrowDown />
          </el-icon>
        </div>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item @click="handleProfile">
              <el-icon>
                <User />
              </el-icon>
              个人信息
            </el-dropdown-item>
            <el-dropdown-item divided @click="handleLogout">
              <el-icon>
                <SwitchButton />
              </el-icon>
              退出登录
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/store/user'
import { ArrowDown, User, SwitchButton, FullScreen, Aim } from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const userInfo = computed(() => userStore.userInfo)
const isFullscreen = ref(false)

const toggleFullScreen = () => {
  if (!document.fullscreenElement) {
    document.documentElement.requestFullscreen()
    isFullscreen.value = true
  } else {
    if (document.exitFullscreen) {
      document.exitFullscreen()
      isFullscreen.value = false
    }
  }
}

onMounted(() => {
  document.addEventListener('fullscreenchange', handleFullscreenChange)
})

onUnmounted(() => {
  document.removeEventListener('fullscreenchange', handleFullscreenChange)
})

const handleFullscreenChange = () => {
  isFullscreen.value = !!document.fullscreenElement
}

const handleProfile = () => {
  router.push('/profile')
}

const handleLogout = () => {
  userStore.logout()
  router.push('/login')
}
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;

.navbar {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0;
  padding-right: $space-md;
  background-color: $color-bg-card;
  border-bottom: 1px solid $color-border-light;
  position: relative;
  animation: fadeInDown 420ms cubic-bezier(0.22, 1, 0.36, 1) both;

  &::after {
    content: '';
    position: absolute;
    bottom: -1px;
    left: 0;
    right: 0;
    height: 1px;
    background: linear-gradient(90deg, transparent, rgba($color-primary, 0.2), transparent);
  }

  .left-menu {
    display: flex;
    align-items: center;
    padding-left: $space-lg;
    height: 100%;

    :deep(.el-breadcrumb) {
      line-height: 60px;

      .el-breadcrumb__item {
        .el-breadcrumb__inner {
          color: $color-text-secondary;
          font-weight: normal;

          &.is-link {
            color: $color-text-tertiary;
            font-weight: normal;

            &:hover {
              color: $color-primary;
            }
          }
        }

        &:last-child .el-breadcrumb__inner {
          color: $color-text-primary;
          font-weight: 500;
        }
      }
    }
  }

  .right-menu {
    display: flex;
    align-items: center;
    gap: $space-sm;

    .right-menu-item {
      display: flex;
      align-items: center;
      justify-content: center;
      cursor: pointer;
      color: $color-text-secondary;
      border-radius: $radius-sm;
      transition: all $duration-normal;
      height: 32px;
      width: 32px;

      &:hover {
        background-color: $color-bg-page;
        color: $color-text-primary;
        transform: translateY(-1px);
      }
    }

    .avatar-wrapper {
      display: flex;
      align-items: center;
      padding: $space-xs $space-sm;
      height: 32px;
      cursor: pointer;
      border-radius: $radius-sm;
      transition: all $duration-normal;

      &:hover {
        background-color: $color-bg-page;
        transform: translateY(-1px);
      }

      .user-name {
        margin: 0 $space-sm;
        font-size: $text-base;
        color: $color-text-secondary;
        line-height: 32px;
      }

      .el-icon {
        color: $color-text-tertiary;
        display: flex;
        align-items: center;
      }
    }
  }

  :deep(.el-dropdown-menu__item) {
    display: flex;
    align-items: center;
    gap: $space-sm;
    padding: $space-sm $space-md;
    height: 40px;

    .el-icon {
      margin-right: $space-xs;
      display: flex;
      align-items: center;
    }
  }
}

@media (max-width: 992px) {
  .navbar {
    padding-right: $space-sm;

    .left-menu {
      padding-left: $space-md;
    }

    .right-menu {
      gap: $space-xs;
    }
  }
}

@media (max-width: 640px) {
  .navbar {
    .left-menu {
      min-width: 0;

      :deep(.el-breadcrumb) {
        overflow: hidden;
        white-space: nowrap;
        text-overflow: ellipsis;
      }
    }

    .right-menu {
      .avatar-wrapper {
        padding: $space-xs;

        .user-name,
        .el-icon--right {
          display: none;
        }
      }
    }
  }
}

@media (prefers-reduced-motion: reduce) {
  .navbar {
    animation: none !important;
  }

  .right-menu-item,
  .avatar-wrapper {
    transform: none !important;
  }
}
</style>
