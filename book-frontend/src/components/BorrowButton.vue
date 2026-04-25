<!-- Frontend component for BorrowButton. -->
<template>
  <el-button type="primary" :disabled="disabled || stock <= 0" @click="handleBorrow" class="borrow-btn" size="small">
    <span v-if="loading">提交中...</span>
    <span v-else-if="stock <= 0">暂无库存</span>
    <span v-else>申请借阅</span>
  </el-button>
</template>

<script setup>
import { ref } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { ElMessage } from 'element-plus';

const props = defineProps({
  bookId: {
    type: [Number, String],
    required: true
  },
  stock: {
    type: Number,
    default: 1
  },
  disabled: {
    type: Boolean,
    default: false
  }
});

const router = useRouter();
const route = useRoute();
const loading = ref(false);

const handleBorrow = () => {
  
  if (!localStorage.getItem('token')) {
    ElMessage.warning('请先登录再进行借阅');
    router.push('/login?redirect=' + encodeURIComponent(route.fullPath));
    return;
  }

  
  router.push(`/book/borrow/${props.bookId}`);
};
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;

.borrow-btn {
  background-color: $color-primary;
  border: none;
  border-radius: $radius-sm;
  transition: all $duration-fast $ease-default;

  &:hover {
    opacity: 0.9;
  }

  &:active {
    opacity: 0.8;
  }

  &:disabled {
    background-color: $color-primary-light;
    opacity: 0.7;
  }
}
</style>
