<!-- Frontend component for UserRecommendation. -->
<template>
  <div class="recommendation-page">
    <div class="page-header">
      <h1 class="page-title">{{ pageTitle }}</h1>
      <p class="page-description">根据您的阅读喜好和借阅历史，为您推荐以下图书</p>
    </div>

    <div v-loading="loading" class="recommendation-content">
      <template v-if="recommendationList.length > 0">
        <div class="book-grid">
          <div v-for="book in recommendationList" :key="book.id || book.bookId" class="book-card">
            <div class="book-cover-wrapper" @click="viewBookDetail(book.bookId)">
              <el-image :src="book.coverUrl ? ('/api' + book.coverUrl) : '/placeholder-cover.png'" fit="cover"
                class="book-cover">
                <template #error>
                  <div class="image-placeholder">
                    <el-icon>
                      <Picture />
                    </el-icon>
                  </div>
                </template>
              </el-image>
              <div class="recommendation-badge" :class="getRecommendationTypeClass(book.recommendationType)">
                {{ book.recommendationTypeDesc || '推荐' }}
              </div>
            </div>
            <div class="book-info">
              <h3 class="book-title" @click="viewBookDetail(book.bookId)">{{ book.title || '未知书名' }}</h3>
              <p class="book-author">{{ book.author || '未知作者' }}</p>
              <div class="book-rating">
                <el-rate v-model="book.avgScore" disabled score-template="{value}" class="tech-rate" />
                <span class="rating-value">{{ book.avgScore || '0' }}</span>
              </div>
              <div class="book-actions">
                <el-button type="primary" size="small" @click="viewBookDetail(book.bookId)">查看详情</el-button>
                <el-button v-if="book.isRead === 0" size="small" @click="markAsRead(book.id)">标记已读</el-button>
                <el-button v-else size="small" disabled>已读</el-button>
              </div>
            </div>
          </div>
        </div>

        
        <div class="pagination-container" v-if="showPagination">
          <el-pagination background layout="prev, pager, next" :total="total" :page-size="pageSize"
            :current-page="currentPage" @current-change="handleCurrentChange" />
        </div>
      </template>

      <el-empty v-else description="暂无推荐图书" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Picture } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { useUserStore } from '@/store/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const recommendationList = ref([])
const total = ref(0)
const loading = ref(false)
const currentPage = ref(1)
const pageSize = ref(20)

const showPagination = computed(() => {
  
  return false;
})

const isAllRecommendationsPage = computed(() => route.name === 'AllRecommendations')
const pageTitle = computed(() => isAllRecommendationsPage.value ? '全部推荐' : '个性化推荐')

const userId = computed(() => userStore.userInfo?.id)

const getRecommendationTypeClass = (type) => {
  switch (type) {
    case 1: return 'type-1';
    case 2: return 'type-2';
    case 3: return 'type-3';
    case 4: return 'type-4';
    case 5: return 'type-5';
    case 6: return 'type-6';
    default: return '';
  }
}

const fetchRecommendations = async () => {
  if (!userId.value) {
    ElMessage.warning('请先登录')
    const currentPath = isAllRecommendationsPage.value ? '/all-recommendations' : '/recommendation'
    router.push(`/login?redirect=${currentPath}`)
    return
  }

  loading.value = true;

  try {
    
    const endpoint = '/recommendation/hybrid';
    const params = {
      userId: userId.value,
      limit: pageSize.value
    };

    await request.get(endpoint, params, {
      showDefaultMsg: false,
      onSuccess: (res) => {
        recommendationList.value = (res || []).map(item => ({
          ...item,
          
          avgScore: item.avgScore || 0
        }));

        
        if (res && res.total !== undefined) {
          total.value = res.total || 0;
        }
      }
    });
  } catch (error) {
    console.error('获取推荐列表失败:', error);
    ElMessage.error('获取推荐列表失败');
  } finally {
    loading.value = false;
  }
}

const markAsRead = async (recommendationId) => {
  if (!recommendationId) {
    console.warn('标记已读失败: 缺少推荐ID');
    return;
  }

  try {
    await request.post('/recommendation/mark-read', { recommendationId }, {
      successMsg: '标记成功',
      showDefaultMsg: true
    })

    
    const index = recommendationList.value.findIndex(item => item.id === recommendationId)
    if (index !== -1) {
      recommendationList.value[index].isRead = 1
    }
  } catch (error) {
    console.error('标记已读失败:', error)
  }
}

const viewBookDetail = (bookId) => {
  router.push(`/book/detail/${bookId}`)
}

const handleCurrentChange = (page) => {
  currentPage.value = page
  fetchRecommendations()
}

watch(
  () => route.name,
  () => {
    
    fetchRecommendations()
  }
)

onMounted(() => {
  
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录查看推荐')
    const currentPath = isAllRecommendationsPage.value ? '/all-recommendations' : '/recommendation'
    router.push(`/login?redirect=${currentPath}`)
    return
  }

  fetchRecommendations()
})
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;
@use '@/assets/style/mixins' as *;

.recommendation-page {
  padding: $space-lg;
  max-width: 1280px;
  margin: 0 auto;
  min-height: 100vh;
  background: linear-gradient(135deg, $color-bg-page 0%, $color-bg-subtle 100%);
  position: relative;
}

.page-header {
  text-align: center;
  margin-bottom: $space-xl;
  position: relative;
  z-index: 1;
  padding: $space-xl 0;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.92) 0%, rgba($color-primary-lighter, 0.72) 100%);
  color: $color-text-primary;
  border-radius: $radius-lg;
  box-shadow: $shadow-lg;
  border: 1px solid rgba($color-primary, 0.08);

  .page-title {
    font-size: $text-3xl;
    margin-bottom: $space-md;
    font-weight: 700;
    color: $color-text-primary;

    &::after {
      content: '';
      display: block;
      width: 80px;
      height: 3px;
      background: linear-gradient(90deg, $color-primary, rgba($color-accent, 0.72));
      margin: $space-md auto 0;
      border-radius: 3px;
    }
  }

  .page-description {
    font-size: $text-md;
    color: $color-text-secondary;
    max-width: 600px;
    margin: 0 auto;
    font-weight: 400;
  }

}

.recommendation-content {
  position: relative;
  z-index: 1;
  min-height: 500px;
  margin-bottom: $space-xl;
}

.book-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(250px, 1fr));
  gap: $space-lg;
  margin-bottom: $space-lg;
}

.book-card {
  @include card;
  display: flex;
  flex-direction: column;
  height: 100%;

  &:hover .book-cover {
    transform: scale(1.05);
  }
}

.book-cover-wrapper {
  position: relative;
  padding-top: 140%;
  overflow: hidden;
  cursor: pointer;

  .book-cover {
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
    object-fit: cover;
    transition: all $duration-normal $ease-default;
  }
}

.recommendation-badge {
  position: absolute;
  top: $space-sm;
  right: $space-sm;
  padding: $space-xs $space-sm;
  border-radius: $radius-full;
  font-size: $text-xs;
  font-weight: 500;
  color: $color-text-inverse;
  z-index: 2;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
  text-shadow: 0 1px 2px rgba(15, 23, 42, 0.18);

  &.type-1 {
    background: linear-gradient(45deg, $color-accent, $color-primary);
  }

  &.type-2 {
    background: linear-gradient(45deg, $color-success, darken($color-success, 5%));
  }

  &.type-3 {
    background: linear-gradient(45deg, $color-primary-dark, $color-sidebar-bg-light);
  }

  &.type-4 {
    background: linear-gradient(45deg, $color-danger, darken($color-danger, 5%));
  }

  &.type-5 {
    background: linear-gradient(45deg, $color-warning, darken($color-warning, 5%));
  }

  &.type-6 {
    background: linear-gradient(45deg, $color-sidebar-bg-light, $color-sidebar-bg);
  }
}

.tech-rate {
  --el-rate-fill-color: #{$color-warning};
  --el-rate-disabled-void-color: #{rgba($color-text-tertiary, 0.35)};
  --el-rate-void-color: #{rgba($color-text-tertiary, 0.35)};
}

.image-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  width: 100%;
  background-color: $color-bg-page;
  color: $color-text-secondary;
  font-size: 40px;
}

.book-info {
  padding: $space-lg;
  flex: 1;
  display: flex;
  flex-direction: column;

  .book-title {
    margin: 0 0 $space-sm;
    font-size: $text-md;
    font-weight: 600;
    color: $color-text-primary;
    cursor: pointer;
    @include line-clamp(2);
    line-height: 1.4;
    height: 2.8em;

    &:hover {
      color: $color-primary;
    }
  }

  .book-author {
    margin: 0 0 $space-md;
    font-size: $text-base;
    color: $color-text-secondary;
    @include line-clamp(1);
  }

  .book-rating {
    display: flex;
    align-items: center;
    margin-bottom: $space-md;

    .rating-value {
      margin-left: $space-sm;
      font-size: $text-base;
      font-weight: 600;
      color: $color-primary-dark;
    }
  }

  .book-actions {
    margin-top: auto;
    display: flex;
    gap: $space-sm;

    .el-button {
      flex: 1;
      border-radius: $radius-full;
      font-size: $text-base;

      &.el-button--primary {
        @include btn-primary;
        border: none;

        &:hover {
          transform: translateY(-1px);
          box-shadow: $shadow-md;
        }
      }
    }
  }
}

.pagination-container {
  display: flex;
  justify-content: center;
  margin-top: $space-xl;
}

@media (max-width: 992px) {
  .page-header {
    padding: $space-lg 0;

    .page-title {
      font-size: $text-2xl;
    }

    .page-description {
      font-size: $text-md;
    }

  }

  .book-grid {
    grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
    gap: $space-lg;
  }
}

@media (max-width: 768px) {
  .page-header {
    padding: $space-lg 0;

    .page-title {
      font-size: $text-xl;
    }

    .page-description {
      font-size: $text-base;
    }

  }

  .book-grid {
    grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
    gap: $space-md;
  }

  .book-info {
    padding: $space-md;

    .book-title {
      font-size: $text-base;
    }

    .book-author {
      font-size: $text-xs;
    }

    .book-actions {
      flex-direction: column;
    }
  }
}
</style>
