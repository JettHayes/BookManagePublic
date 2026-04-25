<!-- Frontend component for CollectionButton. -->
<template>
  <el-button :type="isCollected ? 'danger' : 'warning'" :icon="isCollected ? Star : StarFilled" :loading="loading"
    @click="toggleCollection" class="collection-btn" size="small">
    {{ isCollected ? '已收藏' : '收藏' }}
  </el-button>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Star, StarFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useRouter, useRoute } from 'vue-router'
import request from '@/utils/request'

const props = defineProps({
  bookId: {
    type: Number,
    required: true
  }
})

const router = useRouter()
const route = useRoute()
const isCollected = ref(false)
const loading = ref(false)

const checkCollection = async () => {
  
  if (!localStorage.getItem('token')) {
    return
  }

  try {
    const res = await request.get(`/collection/check?bookId=${props.bookId}`)
    isCollected.value = res
  } catch (error) {
    console.error('检查收藏状态失败:', error)
  }
}

const toggleCollection = async () => {
  if (!props.bookId) return

  
  if (!localStorage.getItem('token')) {
    ElMessage.warning('请先登录再进行收藏')
    router.push('/login?redirect=' + encodeURIComponent(route.fullPath))
    return
  }

  loading.value = true
  try {
    if (isCollected.value) {
      
      await request.post('/collection/cancel', { bookId: props.bookId }, {
        successMsg: '已取消收藏'
      })
      isCollected.value = false
    } else {
      
      await request.post('/collection/add', { bookId: props.bookId }, {
        successMsg: '收藏成功'
      })
      isCollected.value = true
    }
  } catch (error) {
    console.error('操作收藏失败:', error)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  checkCollection()
})
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;
@use '@/assets/style/mixins' as *;

.collection-btn {
  border-radius: $radius-sm;
  transition: all $duration-fast $ease-default;
  box-shadow: $shadow-sm;

  &.el-button--warning {
    background: linear-gradient(135deg, $color-warning, rgba($color-primary-dark, 0.9));
    border: none;
    color: $color-text-inverse;
  }

  &:hover {
    transform: translateY(-1px);
  }

  &:active {
    transform: translateY(0);
  }

  &.el-button--danger {
    background: linear-gradient(135deg, $color-danger, rgba($color-primary-dark, 0.9));
    border: none;
    color: $color-text-inverse;
  }
}
</style>
