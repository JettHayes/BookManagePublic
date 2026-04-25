<!-- Frontend component for UserCollection. -->
<template>
  <div class="user-collection-container">
    
    <div class="top-section">
      <div class="page-header">
        <div>
          <h1 class="page-title">我的收藏</h1>
          <p class="page-description">您收藏的书籍都在这里，随时可以查看和阅读。</p>
        </div>
        <span class="page-count">共 {{ total }} 本图书</span>
      </div>
    </div>

    
    <div class="collection-content">
      
      <div v-if="loading" class="loading-container">
        <el-skeleton :rows="5" animated />
      </div>

      
      <el-empty v-else-if="books.length === 0" description="您还没有收藏任何图书" :image-size="200" class="empty-collection">
        <el-button type="primary" @click="$router.push('/book/list')">去浏览图书</el-button>
      </el-empty>

      
      <div v-else class="book-list">
        <el-row :gutter="20">
          <el-col v-for="book in books" :key="book.id" :xs="24" :sm="12" :md="8" :lg="4.8" :xl="4.8">
            <div class="book-card-wrapper">
              <div class="book-card-inner">
                <div class="book-cover" @click="viewBookDetail(book.id)">
                  <img :src="book.coverUrl ? ('/api' + book.coverUrl) : defaultCover" alt="book cover" />
                  <div class="book-rating">
                    <el-rate v-model="book.avgScore" disabled score-template="{value}" class="tech-rate" />
                  </div>
                </div>
                <div class="book-info">
                  <h3 class="book-title" @click="viewBookDetail(book.id)">{{ book.title }}</h3>
                  <div class="book-meta">
                    <span class="book-author">{{ book.author || '未知作者' }}</span>
                    <span class="book-publisher">{{ book.publisher || '未知出版社' }}</span>
                  </div>
                  <div class="book-actions">
                    <el-button type="danger" size="small" @click.stop="cancelCollection(book.id, $event)"
                      class="uncollect-btn">
                      <el-icon>
                        <Delete />
                      </el-icon> 取消收藏
                    </el-button>
                    <el-button type="primary" size="small" @click.stop="viewBookDetail(book.id)" class="detail-btn">
                      <el-icon>
                        <View />
                      </el-icon> 查看详情
                    </el-button>
                  </div>
                </div>
              </div>
            </div>
          </el-col>
        </el-row>

        
        <div class="pagination-container" v-if="total > 0">
          <el-pagination background layout="total, prev, pager, next, jumper" :total="total" :page-size="pageSize"
            :current-page="currentPage" @current-change="handlePageChange" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { Delete, View } from '@element-plus/icons-vue'
import request from '@/utils/request'

const router = useRouter()
const defaultCover = '/vite.svg'

const books = ref([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(15) 
const loading = ref(false)

const fetchCollections = async () => {
  loading.value = true
  try {
    await request.get('/collection/list', {
      currentPage: currentPage.value,
      size: pageSize.value
    }, {
      showDefaultMsg: false,
      onSuccess: (res) => {
        books.value = res.records || []
        total.value = res.total || 0
      },
      onError: (error) => {
        console.error('获取收藏列表失败:', error)
      }
    })
  } catch (error) {
    console.error('获取收藏列表失败:', error)
  } finally {
    loading.value = false
  }
}

const cancelCollection = async (bookId, event) => {
  try {
    
    if (event) event.stopPropagation()

    await ElMessageBox.confirm('确定要取消收藏这本书吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    await request.post('/collection/cancel', { bookId }, {
      successMsg: '已取消收藏'
    })

    
    fetchCollections()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('取消收藏失败:', error)
    }
  }
}

const viewBookDetail = (bookId) => {
  router.push(`/book/detail/${bookId}`);
}

const handlePageChange = (page) => {
  currentPage.value = page
  fetchCollections()
}

onMounted(() => {
  fetchCollections()
})
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;
@use '@/assets/style/mixins' as *;

.user-collection-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: $space-lg;
  background-color: $color-bg-page;
  min-height: calc(100vh - 64px);
}

.top-section {
  margin-bottom: $space-lg;

  .page-header {
    margin-bottom: $space-lg;
    padding: 18px $space-lg;
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    gap: $space-md;
    @include section-title-bar;
    animation: fadeInUpSoft 420ms cubic-bezier(0.22, 1, 0.36, 1) both;

    .page-title {
      margin: 0;
      font-size: 24px;
      font-weight: 700;
      line-height: 1.3;
      color: $color-text-primary;
    }

    .page-description {
      font-size: $text-sm;
      color: $color-text-secondary;
      margin: $space-xs 0 0;
    }

    .page-count {
      flex-shrink: 0;
      padding: 8px 14px;
      border-radius: $radius-full;
      background: rgba($color-primary, 0.08);
      color: $color-primary;
      font-size: $text-sm;
      font-weight: 600;
    }
  }
}

.loading-container {
  padding: $space-lg;
  background-color: $color-bg-card;
  border-radius: $radius-md;
  box-shadow: $shadow-sm;
}

.empty-collection {
  padding: $space-xl 0;
  background-color: $color-bg-card;
  border-radius: $radius-md;
  box-shadow: $shadow-sm;
}

.book-list {
  .book-card-wrapper {
    margin-bottom: $space-lg;
    height: 100%;
  }

  .book-card-inner {
    @include card;
    border: 1px solid $color-border;
    height: 100%;
    display: flex;
    flex-direction: column;
    animation: fadeInUpSoft 520ms cubic-bezier(0.22, 1, 0.36, 1) both;

    .book-cover {
      position: relative;
      height: 210px;
      overflow: hidden;
      cursor: pointer;

      img {
        width: 100%;
        height: 100%;
        object-fit: cover;
        transition: transform $duration-normal $ease-default;
      }

      &:hover img {
        transform: scale(1.05);
      }

      .book-rating {
        position: absolute;
        bottom: 0;
        left: 0;
        right: 0;
        background: linear-gradient(to top, rgba(0, 0, 0, 0.7) 0%, transparent 100%);
        padding: $space-lg $space-sm $space-sm;
        z-index: 1;
      }
    }

    .book-info {
      padding: $space-md;
      flex-grow: 1;
      display: flex;
      flex-direction: column;

      .book-title {
        margin: 0 0 $space-sm;
        font-size: $text-sm;
        font-weight: 500;
        color: $color-text-primary;
        @include line-clamp(1);
        cursor: pointer;

        &:hover {
          color: $color-primary;
        }
      }

      .book-meta {
        margin-bottom: $space-md;

        .book-author,
        .book-publisher {
          display: block;
          font-size: $text-sm;
          color: $color-text-secondary;
          margin: 2px 0;
          @include line-clamp(1);
          position: relative;
          padding-left: $space-sm;

          &::before {
            content: '';
            position: absolute;
            left: 0;
            top: 50%;
            transform: translateY(-50%);
            width: 4px;
            height: 4px;
            border-radius: 50%;
            background-color: $color-border;
          }
        }
      }

      .book-actions {
        margin-top: auto;
        display: flex;
        gap: $space-sm;

        .el-button {
          flex: 1;
          font-size: $text-sm;
          border-radius: $radius-sm;

          &.el-button--small {
            padding: $space-sm $space-md;
            height: 32px;
            font-weight: normal;
          }

          .el-icon {
            margin-right: $space-xs;
          }
        }

        .uncollect-btn:hover {
          background-color: $color-danger;
          border-color: $color-danger;
          color: $color-text-inverse;
        }

        @media (max-width: 768px) {
          flex-direction: column;
          gap: $space-xs;
        }
      }
    }
  }
}

.book-card-wrapper:nth-child(1) .book-card-inner { animation-delay: 120ms; }
.book-card-wrapper:nth-child(2) .book-card-inner { animation-delay: 180ms; }
.book-card-wrapper:nth-child(3) .book-card-inner { animation-delay: 240ms; }
.book-card-wrapper:nth-child(4) .book-card-inner { animation-delay: 300ms; }

@media (prefers-reduced-motion: reduce) {
  .top-section .page-header,
  .book-card-inner {
    animation: none !important;
  }
}

.pagination-container {
  display: flex;
  justify-content: center;
  margin: $space-lg 0;
  background-color: $color-bg-card;
  padding: $space-md;
  border-radius: $radius-md;
  box-shadow: $shadow-sm;
}

.tech-rate {
  --el-rate-fill-color: #{$color-warning};
  --el-rate-disabled-void-color: #{rgba($color-text-tertiary, 0.35)};
  --el-rate-void-color: #{rgba($color-text-tertiary, 0.35)};
}

@media (max-width: 1200px) {
  .book-list .book-card-inner .book-cover {
    height: 200px;
  }
}

@media (max-width: 992px) {
  .book-list .book-card-inner .book-cover {
    height: 220px;
  }
}

@media (max-width: 768px) {
  .user-collection-container {
    padding: $space-md;
  }

  .top-section .page-header {
    flex-direction: column;

    .page-title {
      font-size: $text-lg;
    }

    .page-description {
      font-size: $text-base;
    }
  }

  .book-list .book-card-inner .book-cover {
    height: 180px;
  }
}
</style>
