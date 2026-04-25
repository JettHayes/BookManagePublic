<!-- Frontend component for 404. -->
<template>
  <div class="not-found">
    <div class="content">
      <h1>404</h1>
      <h2>页面未找到</h2>
      <p>抱歉，您访问的页面不存在</p>
      <router-link to="/" class="back-home">
        返回首页
      </router-link>
    </div>
  </div>
</template>

<script setup>
</script>

<style lang="scss" scoped>
@use "@/assets/style/tokens" as *;
@use "@/assets/style/mixins" as *;

.not-found {
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  text-align: center;
  background-color: $color-bg-page;
}

.content {
  padding: $space-xl;
  @include card;
}

h1 {
  font-size: 120px;
  margin: 0;
  color: $color-primary;
}

h2 {
  font-size: $text-3xl;
  margin: $space-lg 0;
  color: $color-text-primary;
}

p {
  color: $color-text-secondary;
  margin-bottom: $space-xl;
}

.back-home {
  display: inline-block;
  padding: $space-sm $space-lg;
  @include btn-primary;
  text-decoration: none;
}
</style>