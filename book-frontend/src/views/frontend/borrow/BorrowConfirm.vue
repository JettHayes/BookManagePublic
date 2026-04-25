<!-- Frontend component for BorrowConfirm. -->
<template>
  <div class="borrow-container">
    <div class="back-navigation">
      <el-button @click="goBack" :icon="ArrowLeft">返回</el-button>
    </div>
    
    <div class="borrow-content">
      <div class="borrow-left">
        <div class="book-info" v-if="book">
          <div class="book-cover">
            <img :src="book.coverUrl ? ('/api' + book.coverUrl) : defaultCover" :alt="book.title" />
          </div>
          <div class="book-rating">
            <el-rate v-model="book.avgScore" disabled score-template="{value}" class="tech-rate" />
            <span class="rating-value">{{ book.avgScore }}</span>
          </div>
        </div>
      </div>
      
      <div class="borrow-right">
        <div class="borrow-box">
          <div class="borrow-header">
            <h2 class="section-title">借阅确认</h2>
          </div>
          
          <el-form :model="borrowForm" :rules="rules" ref="borrowFormRef" class="borrow-form" v-loading="loading">
            <div class="book-details">
              <h3 class="book-title">{{ book?.title }}</h3>
              <p><span class="label">作者:</span> {{ book?.author }}</p>
              <p><span class="label">出版社:</span> {{ book?.publisher }}</p>
              <p><span class="label">分类:</span> {{ book?.categoryName }}</p>
              <p><span class="label">库存:</span> {{ book?.stock }} 本</p>
            </div>
            
            <el-divider />
            
            <el-form-item label="借阅天数" prop="days">
              <el-select v-model="borrowForm.days" placeholder="请选择借阅天数">
                <el-option :value="7" label="7天"></el-option>
                <el-option :value="14" label="14天"></el-option>
                <el-option :value="21" label="21天"></el-option>
                <el-option :value="30" label="30天"></el-option>
              </el-select>
            </el-form-item>
            
            <div class="borrow-summary">
              <p><strong>借阅日期:</strong> {{ formatDate(new Date()) }}</p>
              <p><strong>应还日期:</strong> {{ calculateReturnDate() }}</p>
            </div>
            
            <div class="borrow-notice">
              <p>借阅须知：</p>
              <ol>
                <li>借阅申请提交后，需等待管理员审核。审核通过后即可开始借阅。</li>
                <li>请在借阅期限内归还图书，逾期将影响您的借阅信用。</li>
                <li>爱护图书，如有损坏需照价赔偿。</li>
                <li>借阅期间可申请续借，每本书最多可续借2次。</li>
              </ol>
            </div>
            
            <el-form-item>
              <el-button type="primary" :loading="submitting" @click="handleBorrow" class="borrow-button">
                提交借阅申请
              </el-button>
              <el-button @click="goBack" class="cancel-button">
                取消
              </el-button>
            </el-form-item>
          </el-form>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { useUserStore } from '@/store/user'

const router = useRouter()
const route = useRoute()
const bookId = route.params.id
const borrowFormRef = ref(null)
const loading = ref(false)
const submitting = ref(false)
const book = ref(null)
const defaultCover = '/vite.svg'

const borrowForm = reactive({
  bookId: bookId,
  days: 14
})

const rules = {
  days: [
    { required: true, message: '请选择借阅天数', trigger: 'change' }
  ]
}

const fetchBookDetail = async () => {
  loading.value = true
  try {
    const res = await request.get(`/book/${bookId}`)
    book.value = res
    
    
    if (book.value.stock <= 0) {
      ElMessage.warning('该图书当前无库存，无法借阅')
      setTimeout(() => {
        router.push('/book/detail/' + bookId)
      }, 1500)
    }
  } catch (error) {
    console.error('获取图书详情失败:', error)
    ElMessage.error('获取图书详情失败')
    router.push('/book/list')
  } finally {
    loading.value = false
  }
}

const formatDate = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

const calculateReturnDate = () => {
  const date = new Date()
  date.setDate(date.getDate() + borrowForm.days)
  return formatDate(date)
}

const handleBorrow = () => {
  borrowFormRef.value.validate(async valid => {
    if (valid) {
      submitting.value = true
      try {
        const userStore = useUserStore();
        await request.post('/borrow/book', borrowForm, {
          params: {
            userId: userStore.userId
          },
          successMsg: '借阅成功',
          onSuccess: () => {
            ElMessage.success('借阅申请已提交，请等待审核')
            router.push('/user/borrow')
          },
          onError: (error) => {
            console.error('借阅失败:', error)
          }
        })
      } finally {
        submitting.value = false
      }
    }
  })
}

const goBack = () => {
  router.back()
}

onMounted(() => {
  fetchBookDetail()
})
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;
@use '@/assets/style/mixins' as *;

.borrow-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: $space-lg;
  background-color: $color-bg-page;
  min-height: 100vh;
}

.back-navigation { margin-bottom: $space-lg; }

.borrow-content {
  display: flex;
  background-color: $color-bg-card;
  border-radius: $radius-lg;
  overflow: hidden;
  box-shadow: $shadow-lg;
}

.borrow-left {
  flex: 0 0 300px;
  padding: $space-lg;
  background: linear-gradient(135deg, $color-bg-page 0%, $color-bg-subtle 100%);
  display: flex;
  align-items: center;
  justify-content: center;
}

.book-info {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 100%;
}

.book-cover {
  width: 200px;
  height: 300px;
  border-radius: $radius-md;
  overflow: hidden;
  box-shadow: $shadow-lg;
  margin-bottom: $space-lg;

  img {
    width: 100%;
    height: 100%;
    object-fit: cover;
    transition: transform $duration-normal $ease-default;
    &:hover { transform: scale(1.02); }
  }
}

.book-rating {
  display: flex;
  align-items: center;
  margin-top: $space-sm;

  .rating-value {
    margin-left: $space-sm;
    color: $color-accent;
    font-weight: bold;
  }
}

.borrow-right {
  flex: 1;
  padding: $space-lg;
}

.borrow-box { max-width: 700px; }

.section-title {
  @include section-title-bar;
  margin: 0 0 $space-lg;
  display: flex;
  align-items: center;
}

.borrow-form { margin-top: $space-lg; }

.book-details {
  margin-bottom: $space-lg;

  .book-title {
    font-size: $text-lg;
    margin-bottom: $space-md;
    color: $color-text-primary;
  }

  p {
    margin: $space-sm 0;
    font-size: $text-sm;
    color: $color-text-secondary;
    display: flex;
    align-items: center;
  }

  .label {
    color: $color-text-primary;
    font-weight: 500;
    min-width: 80px;
    display: inline-block;
  }
}

.borrow-summary {
  margin: $space-lg 0;
  padding: $space-md;
  background-color: $color-bg-page;
  border-radius: $radius-md;

  p {
    margin: $space-sm 0;
    color: $color-text-primary;
  }
}

.borrow-notice {
  margin: $space-lg 0;
  padding: $space-md;
  background: linear-gradient(135deg, rgba($color-warning, 0.14) 0%, rgba($color-bg-card, 0.96) 100%);
  border-radius: $radius-md;
  border-left: 4px solid $color-warning;

  p {
    margin: $space-xs 0;
    color: $color-text-primary;
    font-weight: bold;
  }

  ol {
    margin: $space-sm 0 0 $space-lg;
    padding: 0;
    li {
      margin-bottom: $space-xs;
      color: $color-text-secondary;
    }
  }
}

.borrow-button {
  @include btn-primary;
  padding: $space-md $space-lg;
  font-size: $text-sm;
  font-weight: 600;
  border-radius: $radius-md;

  &:hover {
    transform: translateY(-1px);
    box-shadow: 0 6px 16px rgba($color-primary, 0.3);
  }

  &:active { transform: translateY(0); }
}

.cancel-button { margin-left: $space-md; }

.tech-rate {
  --el-rate-fill-color: #{$color-warning};
  --el-rate-disabled-void-color: #{rgba($color-text-tertiary, 0.35)};
  --el-rate-void-color: #{rgba($color-text-tertiary, 0.35)};
}

@media (max-width: 768px) {
  .borrow-content { flex-direction: column; }
  .borrow-left { flex: 0 0 auto; width: 100%; padding: $space-lg; }
  .borrow-right { padding: $space-lg; }
  .book-cover { width: 150px; height: 225px; }
}
</style>

