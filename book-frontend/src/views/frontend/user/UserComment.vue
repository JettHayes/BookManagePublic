<!-- Frontend component for UserComment. -->
<template>
  <div class="user-comment">
    <div class="page-header">
      <div>
        <h1 class="page-title">我的评论</h1>
        <p class="page-subtitle">统一查看自己发表过的评论记录并快速管理。</p>
      </div>
      <span class="page-count">共 {{ total }} 条评论</span>
    </div>
    
    <div class="comment-content">
      
      <div v-if="loading" class="loading-container">
        <el-skeleton :rows="5" animated />
      </div>
      
      
      <el-empty 
        v-else-if="comments.length === 0" 
        description="您还没有发表任何评论" 
        :image-size="200"
      >
        <el-button type="primary" @click="$router.push('/')">去浏览图书</el-button>
      </el-empty>
      
      
      <div v-else class="comment-list">
        <el-card v-for="comment in comments" :key="comment.id" class="comment-item" shadow="hover">
          <div class="comment-header">
            <div class="comment-info">
              <span class="comment-time">{{ formatDateTime(comment.createTime) }}</span>
              <el-tag size="small" effect="plain" class="book-tag" @click="viewBookDetail(comment.bookId)">
                查看图书
              </el-tag>
            </div>
            <div class="comment-actions">
              <el-button type="danger" size="small" @click="deleteComment(comment.id)">
                <el-icon><Delete /></el-icon> 删除
              </el-button>
            </div>
          </div>
          
          <div class="comment-content-text">{{ comment.content }}</div>
          
          <div v-if="comment.parentId" class="reply-info">
            <el-tag size="small" effect="plain" type="info">回复评论</el-tag>
          </div>
        </el-card>
        
        
        <div class="pagination-container" v-if="total > 0">
          <el-pagination
            background
            layout="prev, pager, next"
            :total="total"
            :page-size="pageSize"
            :current-page="currentPage"
            @current-change="handlePageChange"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { Delete } from '@element-plus/icons-vue'
import request from '@/utils/request'

const router = useRouter()

const comments = ref([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(10)
const loading = ref(false)

const fetchComments = async () => {
  loading.value = true
  try {
    await request.get('/comment/user', {
  
        currentPage: currentPage.value,
        size: pageSize.value
        },{
          showDefaultMsg: false,
          onSuccess: (res) => {
            comments.value = res.records || []
            total.value = res.total || 0
          },
          onError: (error) => {
            console.error('获取评论列表失败:', error)
          }
        })
    
  } catch (error) {
    console.error('获取评论列表失败:', error)
  } finally {
    loading.value = false
  }
}

const deleteComment = async (commentId) => {
  try {
    await ElMessageBox.confirm('确定要删除这条评论吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    await request.post('/comment/delete', { commentId }, {
      successMsg: '删除成功'
    })
    
    
    fetchComments()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除评论失败:', error)
    }
  }
}

const viewBookDetail = (bookId) => {
  router.push(`/book/detail/${bookId}`)
}

const handlePageChange = (page) => {
  currentPage.value = page
  fetchComments()
}

const formatDateTime = (dateTime) => {
  if (!dateTime) return ''
  
  const date = new Date(dateTime)
  if (isNaN(date.getTime())) return dateTime
  
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  const seconds = String(date.getSeconds()).padStart(2, '0')
  
  return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`
}

onMounted(() => {
  fetchComments()
})
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;
@use '@/assets/style/mixins' as *;

.user-comment {
  padding: $space-lg;
  max-width: 1000px;
  margin: 0 auto;
  min-height: calc(100vh - 64px);
  background-color: $color-bg-page;
}

.page-header {
  margin-bottom: $space-lg;
  padding: 18px $space-lg;
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: $space-md;
  @include section-title-bar;
  animation: fadeInUpSoft 420ms cubic-bezier(0.22, 1, 0.36, 1) both;
}

.page-title {
  margin: 0 0 $space-xs;
  font-size: 24px;
  font-weight: 700;
  line-height: 1.3;
  color: $color-text-primary;
}

.page-subtitle {
  margin: 0;
  font-size: $text-sm;
  color: $color-text-secondary;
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

.loading-container {
  padding: $space-lg;
}

.comment-list {
  .comment-item {
    margin-bottom: $space-md;
    border-radius: $radius-lg;
    animation: fadeInUpSoft 520ms cubic-bezier(0.22, 1, 0.36, 1) both;

    :deep(.el-card__body) {
      padding: $space-lg;
    }

    .comment-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: $space-sm;

      .comment-info {
        display: flex;
        align-items: center;

        .comment-time {
          font-size: $text-sm;
          color: $color-text-tertiary;
          margin-right: $space-sm;
        }

        .book-tag { cursor: pointer; }
      }

      .comment-actions :deep(.el-button) {
        border-radius: $radius-md;
      }
    }

    .comment-content-text {
      line-height: 1.6;
      font-size: $text-base;
      margin-bottom: $space-sm;
      word-break: break-word;
    }

    .reply-info {
      margin-top: $space-sm;
    }
  }
}

.comment-item:nth-child(1) { animation-delay: 120ms; }
.comment-item:nth-child(2) { animation-delay: 180ms; }
.comment-item:nth-child(3) { animation-delay: 240ms; }
.comment-item:nth-child(4) { animation-delay: 300ms; }

@media (prefers-reduced-motion: reduce) {
  .page-header,
  .comment-item {
    animation: none !important;
  }
}

.pagination-container {
  display: flex;
  justify-content: center;
  margin-top: $space-lg;
}

@media (max-width: 768px) {
  .page-header {
    flex-direction: column;
  }
}
</style>

