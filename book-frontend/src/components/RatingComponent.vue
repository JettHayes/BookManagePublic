<!-- Frontend component for RatingComponent. -->
<template>
  <div class="rating-component">
    <el-rate v-model="currentScore" :disabled="disabled" :show-score="true" class="tech-rate" score-template="{value}"
      @change="handleRateChange" />
    <div v-if="showTip" class="rating-tip">
      {{ ratingTip }}
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import request from '@/utils/request'

const props = defineProps({
  bookId: {
    type: Number,
    required: true
  },
  disabled: {
    type: Boolean,
    default: false
  },
  showTip: {
    type: Boolean,
    default: true
  }
})

const emit = defineEmits(['rated'])

const currentScore = ref(0)
const loading = ref(false)

const ratingTip = computed(() => {
  if (currentScore.value === 0) return '点击星星进行评分'
  if (currentScore.value === 1) return '很差'
  if (currentScore.value === 2) return '较差'
  if (currentScore.value === 3) return '一般'
  if (currentScore.value === 4) return '较好'
  if (currentScore.value === 5) return '很好'
  return ''
})

const getUserRating = async () => {
  try {
    const res = await request.get(`/rating/user?bookId=${props.bookId}`)
    if (res !== null) {
      currentScore.value = res
    }
  } catch (error) {
    console.error('获取评分失败:', error)
  }
}

const handleRateChange = async (value) => {
  if (props.disabled) return

  loading.value = true
  try {
    await request.post('/rating/add', {
      bookId: props.bookId,
      score: value
    }, {
      successMsg: '评分成功'
    })

    
    emit('rated', value)
  } catch (error) {
    console.error('评分失败:', error)
    
    getUserRating()
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  getUserRating()
})
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;

.rating-component {
  display: flex;
  flex-direction: column;
  align-items: flex-start;

  .tech-rate {
    --el-rate-fill-color: #{$color-warning};
    --el-rate-disabled-void-color: #{rgba($color-text-tertiary, 0.35)};
    --el-rate-void-color: #{rgba($color-text-tertiary, 0.35)};
  }

  .rating-tip {
    margin-top: $space-xs;
    font-size: $text-xs;
    color: $color-text-tertiary;
  }
}
</style>
