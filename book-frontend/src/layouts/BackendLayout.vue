<!-- Frontend component for BackendLayout. -->
<template>
  <div class="backend-layout">
    
    <Sidebar />

    
    <div class="main-content">
      
      <Navbar />

      
      <div class="content-container">

        <router-view v-slot="{ Component, route }">
          <transition name="page-fade" mode="out-in" appear>
            <component :is="Component" :key="route.fullPath" />
          </transition>
        </router-view>
      </div>

      
      <div class="footer">
        <p>&copy; {{ currentYear }} Book Management Template</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import Sidebar from '@/components/backend/Sidebar.vue'
import Navbar from '@/components/backend/Navbar.vue'

const currentYear = new Date().getFullYear()
</script>

<style lang="scss" scoped>
@use "@/assets/style/tokens" as *;
@use "@/assets/style/mixins" as *;

.backend-layout {
  display: flex;
  min-height: 100vh;
  background: linear-gradient(180deg, $color-bg-page 0%, rgba($color-primary-lighter, 0.45) 100%);
  align-items: stretch;

  .sidebar-container {
    position: fixed;
    left: 0;
    top: 0;
    bottom: 0;
    z-index: 1001;
  }
}

.main-content {
  flex: 1;
  min-width: 0;
  display: flex;
  height: 100vh;
  flex-direction: column;
  margin-left: 250px;

  .content-container {
    flex: 1;
    padding: 0 $space-lg $space-lg;
    overflow-y: auto;
    background: linear-gradient(180deg, transparent 0, rgba($color-primary-lighter, 0.22) 100%);
    position: relative;

    @include custom-scrollbar;
  }

  .footer {
    padding: $space-md $space-lg;
    text-align: center;
    font-size: $text-sm;
    color: $color-text-secondary;
    background: rgba($color-bg-card, 0.92);
    backdrop-filter: blur(10px);
    border-top: 1px solid $color-border-light;
  }
}

:deep(.sidebar-container.is-collapsed)+.main-content {
  margin-left: 64px;
}

:deep(.page-fade-enter-active),
:deep(.page-fade-leave-active) {
  will-change: opacity, transform;
}

@media (max-width: 992px) {
  .backend-layout {
    flex-direction: column;

    .sidebar-container {
      position: sticky;
      top: 0;
      right: 0;
      bottom: auto;
      z-index: 1001;
      width: 100%;
    }
  }

  .main-content {
    height: auto;
    min-height: 0;
    margin-left: 0;

    .content-container {
      padding: 0 $space-md $space-md;
      overflow-x: auto;
      overflow-y: visible;
    }

    .footer {
      padding: $space-md;
    }
  }

  :deep(.sidebar-container.is-collapsed)+.main-content {
    margin-left: 0;
  }
}
</style>
