<!-- Frontend component for Sidebar. -->
<template>
  <div class="sidebar-container">
    <div class="logo">
      <div class="logo-icon">
        <el-icon>
          <component :is="resolveIcon('Reading')" />
        </el-icon>
      </div>
      <span class="logo-text">后台管理</span>
    </div>
    <div class="menu-wrapper">
      <el-menu :default-active="activeMenu" mode="vertical" class="sidebar-menu" unique-opened router>
        <template v-for="menu in menus">
          
          <el-menu-item v-if="!menu.children?.length" :index="'/back' + menu.path" :key="menu.path + '-item'">
            <el-icon v-if="menu.icon">
              <component :is="resolveIcon(menu.icon)" />
            </el-icon>
            <template #title>{{ menu.name }}</template>
          </el-menu-item>

          
          <el-sub-menu v-else :index="'/back' + menu.path" :key="menu.path + '-sub'">
            <template #title>
              <el-icon v-if="menu.icon">
                <component :is="resolveIcon(menu.icon)" />
              </el-icon>
              <span>{{ menu.name }}</span>
            </template>

            
            <template v-for="child in menu.children">
              <template v-if="!child.children?.length">
                <el-menu-item :index="'/back' + child.path" :key="child.path + '-item'">
                  <el-icon v-if="child.icon">
                    <component :is="resolveIcon(child.icon)" />
                  </el-icon>
                  <template #title>{{ child.name }}</template>
                </el-menu-item>
              </template>

              <el-sub-menu v-else :index="'/back' + child.path" :key="child.path + '-sub'">
                <template #title>
                  <el-icon v-if="child.icon">
                    <component :is="resolveIcon(child.icon)" />
                  </el-icon>
                  <span>{{ child.name }}</span>
                </template>

                <el-menu-item v-for="grandChild in child.children" :key="grandChild.path"
                  :index="'/back' + grandChild.path">
                  <el-icon v-if="grandChild.icon">
                    <component :is="resolveIcon(grandChild.icon)" />
                  </el-icon>
                  <template #title>{{ grandChild.name }}</template>
                </el-menu-item>
              </el-sub-menu>
            </template>
          </el-sub-menu>
        </template>

        
        <template v-if="!menus || menus.length === 0">
          <el-menu-item index="/back/dashboard">
            <el-icon>
              <component :is="resolveIcon('Odometer')" />
            </el-icon>
            <template #title>控制台</template>
          </el-menu-item>

          <el-sub-menu index="/back/book">
            <template #title>
              <el-icon>
                <component :is="resolveIcon('Reading')" />
              </el-icon>
              <span>图书管理</span>
            </template>
            <el-menu-item index="/back/book/management">
              <el-icon>
                <component :is="resolveIcon('List')" />
              </el-icon>
              <template #title>图书列表</template>
            </el-menu-item>
            <el-menu-item index="/back/book/category">
              <el-icon>
                <component :is="resolveIcon('Folder')" />
              </el-icon>
              <template #title>分类管理</template>
            </el-menu-item>
          </el-sub-menu>

          <el-menu-item index="/back/user-management">
            <el-icon>
              <component :is="resolveIcon('User')" />
            </el-icon>
            <template #title>用户管理</template>
          </el-menu-item>

          <el-menu-item index="/back/borrow/management">
            <el-icon>
              <component :is="resolveIcon('Document')" />
            </el-icon>
            <template #title>借阅管理</template>
          </el-menu-item>

          <el-menu-item index="/back/comment/management">
            <el-icon>
              <component :is="resolveIcon('ChatDotRound')" />
            </el-icon>
            <template #title>评论管理</template>
          </el-menu-item>

          <el-menu-item index="/back/system/config">
            <el-icon>
              <component :is="resolveIcon('Setting')" />
            </el-icon>
            <template #title>系统配置</template>
          </el-menu-item>
        </template>
      </el-menu>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'

const route = useRoute()
const resolveIcon = name => ElementPlusIconsVue[name] || ElementPlusIconsVue.Reading

const menus = JSON.parse(localStorage.getItem('menus') || '[]')

const activeMenu = computed(() => {
  const { meta, path } = route
  if (meta.activeMenu) {
    return meta.activeMenu
  }
  return path
})

onMounted(() => {
  
  setTimeout(() => {
    window.dispatchEvent(new Event('resize'))
  }, 300)
})
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;
@use '@/assets/style/mixins' as *;

.sidebar-container {
  height: 100vh;
  background: linear-gradient(180deg, $color-sidebar-bg 0%, $color-sidebar-bg-light 100%);
  display: flex;
  flex-direction: column;
  width: 250px;
  transition: all $duration-normal $ease-default;
  position: relative;
  overflow: hidden;
  box-shadow: 2px 0 12px rgba(0, 0, 0, 0.15);
  animation: fadeInDown 460ms cubic-bezier(0.22, 1, 0.36, 1) both;

  .logo {
    height: 70px;
    flex-shrink: 0;
    display: flex;
    align-items: center;
    padding: 0 $space-lg;
    overflow: hidden;
    transition: all $duration-normal $ease-default;
    position: relative;
    z-index: 2;
    border-bottom: 1px solid rgba(255, 255, 255, 0.06);

    .logo-icon {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 40px;
      height: 40px;
      background: linear-gradient(135deg, $color-primary-light, $color-primary);
      border-radius: $radius-md;
      margin-right: $space-md;
      box-shadow: 0 4px 12px rgba($color-primary, 0.35);
      transition: all $duration-normal $ease-default;
      flex-shrink: 0;

      &:hover {
        transform: translateY(-1px) scale(1.03);
      }

      :deep(.el-icon) {
        font-size: 22px;
        color: $color-text-inverse;
        filter: drop-shadow(0 1px 2px rgba(0, 0, 0, 0.15));
      }
    }

    .logo-text {
      font-size: $text-lg;
      font-weight: 600;
      white-space: nowrap;
      overflow: hidden;
      transition: all $duration-normal $ease-default;
      color: $color-sidebar-text-active;
      letter-spacing: 1px;
    }
  }

  .menu-wrapper {
    flex: 1;
    overflow-y: auto;
    overflow-x: hidden;
    position: relative;
    z-index: 1;
    padding: $space-sm 0;

    &::-webkit-scrollbar {
      width: 4px;
    }

    &::-webkit-scrollbar-thumb {
      background: rgba(255, 255, 255, 0.1);
      border-radius: 3px;
    }

    &::-webkit-scrollbar-track {
      background: transparent;
    }
  }

  :deep(.sidebar-menu) {
    border: none;
    background: transparent;
    transition: all $duration-normal $ease-default;
    width: 100% !important;

    .el-menu-item,
    .el-sub-menu__title {
      height: 50px;
      line-height: 50px;
      color: $color-sidebar-text;
      background: transparent;
      transition: all $duration-normal $ease-default;
      margin: $space-xs $space-sm;
      border-radius: $radius-md;

      .el-icon {
        margin-right: $space-sm;
        width: 24px;
        text-align: center;
        color: inherit;
        font-size: 18px;
        transition: all $duration-normal $ease-default;
      }

      span {
        transition: all $duration-normal $ease-default;
      }

      &:hover {
        background: $color-sidebar-hover !important;
        color: $color-sidebar-text-active;
      }
    }

    .el-menu-item.is-active {
      background: $color-sidebar-active !important;
      color: $color-sidebar-text-active !important;
      box-shadow: inset 3px 0 0 $color-primary-light;
      font-weight: 500;
    }

    .el-sub-menu {
      &.is-opened>.el-sub-menu__title {
        color: $color-sidebar-text-active;
        background: rgba(255, 255, 255, 0.04) !important;
      }

      .el-menu {
        background-color: rgba(0, 0, 0, 0.15);
        padding: $space-xs;
        border-radius: $radius-md;
        margin: 0 $space-sm;

        .el-menu-item {
          background: transparent;
          margin: $space-xs 0;
          height: 44px;
          line-height: 44px;
          border-radius: $radius-sm;

          &:hover {
            background: $color-sidebar-hover !important;
          }

          &.is-active {
            background: $color-sidebar-active !important;
            color: $color-sidebar-text-active !important;
            box-shadow: inset 3px 0 0 $color-primary-light;
          }
        }
      }
    }

    &.el-menu--collapse {
      width: 64px !important;

      .el-sub-menu,
      .el-menu-item {
        justify-content: center;
        padding: 0 $space-lg !important;
      }

      .el-sub-menu__title {
        padding: 0 !important;
        display: flex;
        justify-content: center;

        .el-icon {
          margin: 0 !important;
          width: auto !important;
          font-size: 18px !important;
        }
      }

      .el-menu-item {
        padding: 0 !important;
        display: flex;
        justify-content: center;

        .el-icon {
          margin: 0 !important;
          width: auto !important;
          font-size: 18px !important;
        }
      }
    }
  }

  span {
    vertical-align: middle;
    font-size: $text-base;
    letter-spacing: 0.3px;
  }
}

@media (max-width: 992px) {
  .sidebar-container {
    width: 100%;
    height: auto;
    box-shadow: 0 8px 20px rgba(15, 23, 42, 0.08);

    .logo {
      height: 56px;
      padding: 0 $space-md;

      .logo-icon {
        width: 34px;
        height: 34px;
      }

      .logo-text {
        font-size: $text-base;
      }
    }

    .menu-wrapper {
      max-height: 220px;
      padding: $space-xs 0 $space-sm;
    }

    :deep(.sidebar-menu) {
      .el-menu-item,
      .el-sub-menu__title {
        margin: 4px $space-sm;
      }
    }
  }
}

@media (max-width: 640px) {
  .sidebar-container {
    .logo {
      .logo-text {
        letter-spacing: 0;
      }
    }

    :deep(.sidebar-menu) {
      .el-menu-item,
      .el-sub-menu__title {
        height: 46px;
        line-height: 46px;
      }
    }
  }
}

@media (prefers-reduced-motion: reduce) {
  .sidebar-container {
    animation: none !important;
  }

  .logo-icon {
    transform: none !important;
  }
}

:deep(.el-menu--popup) {
  background-color: $color-sidebar-bg-light;
  border-radius: $radius-md;
  padding: $space-xs;
  min-width: 180px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.25);
  border: 1px solid rgba(255, 255, 255, 0.06);

  .el-menu-item {
    height: 44px;
    line-height: 44px;
    border-radius: $radius-sm;
    color: $color-sidebar-text;
    transition: all $duration-normal $ease-default;

    &:hover {
      background: $color-sidebar-hover !important;
      color: $color-sidebar-text-active;
    }

    &.is-active {
      background: $color-sidebar-active !important;
      color: $color-sidebar-text-active !important;
      box-shadow: inset 3px 0 0 $color-primary-light;
    }

    .el-icon {
      font-size: 18px;
      width: 24px;
      text-align: center;
      margin-right: $space-xs;
    }
  }
}
</style>
