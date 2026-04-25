<!-- Frontend component for About. -->
<template>
  <div class="about-container">
    <div class="page-header">
      <h1 class="page-title">关于我们</h1>
      <div class="divider"></div>
    </div>

    <div class="about-content">
      <section class="about-section">
        <h2>模板说明</h2>
        <p>这是一个用于演示图书管理场景的前端模板，包含图书浏览、借阅管理、评论互动、统计展示和阅读助手等基础页面。</p>
        <p>页面中的文案、图标、配置和样式均可按你的项目需求替换，本仓库仅保留通用结构与交互示例。</p>
      </section>

      <section class="about-section">
        <h2>核心功能</h2>
          <div class="features-grid">
            <div class="feature-item">
              <el-icon class="feature-icon">
                <Search />
            </el-icon>
            <h3>图书浏览</h3>
            <p>展示图书列表、详情页与分类筛选等基础页面结构。</p>
          </div>

          <div class="feature-item">
            <el-icon class="feature-icon">
              <Notebook />
            </el-icon>
            <h3>借阅流程</h3>
            <p>展示借阅、归还和记录管理相关的前端交互示例。</p>
          </div>

          <div class="feature-item">
            <el-icon class="feature-icon">
              <Star />
            </el-icon>
            <h3>收藏与评论</h3>
            <p>展示用户收藏、评分和评论功能的界面组织方式。</p>
          </div>

            <div class="feature-item">
              <el-icon class="feature-icon">
                <ChatDotRound />
              </el-icon>
              <h3>后台管理</h3>
              <p>包含图书、分类、借阅和配置管理等后台页面入口。</p>
            </div>

            <div class="feature-item">
              <el-icon class="feature-icon">
                <DataAnalysis />
              </el-icon>
              <h3>数据展示</h3>
              <p>包含统计卡片、排行榜和趋势图等常见信息展示模块。</p>
            </div>

            <div class="feature-item">
              <el-icon class="feature-icon">
                <ChatLineRound />
              </el-icon>
              <h3>阅读助手</h3>
              <p>展示基于对话的推荐与问答界面，可接入任意兼容服务。</p>
            </div>
          </div>
        </section>
    </div>
  </div>
</template>

<script setup>
import { Search, Notebook, Star, ChatDotRound, DataAnalysis, ChatLineRound } from '@element-plus/icons-vue'
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;
@use '@/assets/style/mixins' as *;

.about-container {
  max-width: 1000px;
  margin: 0 auto;
  padding: $space-xl $space-xl $space-2xl;
  background-color: $color-bg-card;
  border-radius: $radius-lg;
  box-shadow: $shadow-md;
}

.page-header {
  margin-bottom: calc(#{$space-xl} + #{$space-sm});
  text-align: center;

  .page-title {
    font-size: $text-2xl;
    font-weight: 600;
    color: $color-text-primary;
    margin-bottom: $space-md;
  }

  .divider {
    width: 60px;
    height: 3px;
    background: linear-gradient(90deg, $color-primary, $color-primary-dark);
    margin: 0 auto;
    border-radius: 3px;
  }
}

.about-section {
  margin-bottom: calc(#{$space-xl} + #{$space-md});

  h2 {
    position: relative;
    padding-left: $space-md;
    font-size: $text-xl;
    font-weight: 700;
    line-height: 1.3;
    color: $color-text-primary;
    margin-bottom: $space-lg;

    &::before {
      content: '';
      position: absolute;
      left: 0;
      top: 50%;
      width: 3px;
      height: 1.1em;
      border-radius: 999px;
      background: linear-gradient(180deg, $color-primary-light, $color-primary-dark);
      transform: translateY(-50%);
    }
  }

  p {
    font-size: $text-md;
    line-height: 1.9;
    color: $color-text-secondary;
    margin-bottom: $space-lg;
    text-indent: 2em;
  }

  &:last-child {
    margin-bottom: 0;
  }
}

.features-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: calc(#{$space-lg} + #{$space-xs});
  margin-top: calc(#{$space-lg} + #{$space-xs});

  .feature-item {
    @include card;
    padding: $space-lg;
    background-color: $color-bg-subtle;
    border: none;

    .feature-icon {
      font-size: 30px;
      color: $color-primary;
      margin-bottom: $space-md;
    }

    h3 {
      font-size: $text-md;
      font-weight: 500;
      color: $color-text-primary;
      margin-bottom: $space-sm;
    }

    p {
      font-size: $text-base;
      color: $color-text-secondary;
      line-height: 1.6;
      text-indent: 0;
      margin-bottom: 0;
    }
  }
}

.contact-info {
  margin-top: $space-lg;

  .contact-item {
    margin-bottom: $space-md;
    font-size: $text-sm;
    color: $color-text-secondary;
  }
}

@media (max-width: 768px) {
  .about-container {
    padding: $space-lg $space-md $space-xl;
  }

  .features-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .page-header .page-title {
    font-size: $text-xl;
  }

  .about-section h2 {
    font-size: $text-lg;
  }
}

@media (max-width: 576px) {
  .features-grid {
    grid-template-columns: 1fr;
  }
}
</style>
