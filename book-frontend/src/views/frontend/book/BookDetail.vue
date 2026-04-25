<!-- Frontend component for BookDetail. -->
<template>
  <div class="book-detail-container" v-loading="loading">
    <div class="back-navigation">
      <el-button @click="goBack">
        <el-icon>
          <ArrowLeft />
        </el-icon>
        返回
      </el-button>
    </div>

    <div v-if="book" class="book-detail">
      <div class="book-header">
        <div class="book-cover">
          <img :src="book.coverUrl ? ('/api' + book.coverUrl) : defaultCover" :alt="book.title" />
        </div>

        <div class="book-info">
          <h1 class="book-title">{{ book.title }}</h1>
          <div class="book-meta">
            <p><span class="label">作者：</span>{{ book.author }}</p>
            <p><span class="label">出版社：</span>{{ book.publisher }}</p>
            <p><span class="label">出版日期：</span>{{ formatDate(book.publishDate) }}</p>
            <p><span class="label">ISBN：</span>{{ book.isbn }}</p>
            <p><span class="label">分类：</span>{{ book.categoryName }}</p>
          </div>

          <div class="book-rating">
            <span class="label">评分：</span>
            <el-rate v-model="book.avgScore" disabled allow-half class="tech-rate" />
            <span class="score-text">{{ book.avgScore ? book.avgScore.toFixed(1) : '暂无评分' }}</span>
          </div>

          <div class="book-status">
            <p class="stock"><span class="label">库存：</span>{{ book.stock }} 本</p>
            <p class="borrowed"><span class="label">借阅次数：</span>{{ book.borrowedCount }} 次</p>
          </div>

          <div class="book-actions">
            <BorrowButton :bookId="book.id" :stock="book.stock" />
            <CollectionButton :bookId="book.id" />
            <el-button v-if="isLoggedIn" type="success" @click="handleRate" class="rate-btn" size="small">评分</el-button>
          </div>
        </div>
      </div>

      <div class="book-content">
        <h2 class="section-title">内容简介</h2>
        <div class="book-description">
          <p>{{ book.description || '暂无简介' }}</p>
        </div>
      </div>

      <div class="book-comments">
        <h2 class="section-title">读者评论</h2>

        <div v-if="isLoggedIn" class="comment-form">
          <el-input v-model="commentContent" type="textarea" :rows="3" placeholder="写下你的评论..." maxlength="500"
            show-word-limit />
          <div class="form-actions">
            <el-button type="primary" @click="submitComment" :disabled="!commentContent.trim()">
              <el-icon class="el-icon--left">
                <ChatDotRound />
              </el-icon>
              发表评论
            </el-button>
          </div>
        </div>

        <div v-else class="login-tip">
          <el-alert type="info" show-icon :closable="false">
            <template #title>
              请先<el-button type="text" @click="goToLogin">登录</el-button>后发表评论
            </template>
          </el-alert>
        </div>

        <div class="comment-list">
          <el-empty v-if="comments.length === 0" description="暂无评论"></el-empty>

          <div v-else>
            <div v-for="comment in comments" :key="comment.id" class="comment-item">
              <div class="comment-avatar">
                <el-avatar :src="comment.avatar ? ('/api' + comment.avatar) : defaultAvatar">
                  {{ comment.username?.[0]?.toUpperCase() || 'U' }}
                </el-avatar>
              </div>
              <div class="comment-content">
                <div class="comment-header">
                  <span class="comment-author">{{ comment.username }}</span>
                  <span class="comment-time">{{ formatDateTime(comment.createTime) }}</span>
                </div>
                <div class="comment-text">{{ comment.content }}</div>
                <div class="comment-actions">
                  <el-button type="text" @click="replyToComment(comment)">
                    <el-icon>
                      <ChatDotRound />
                    </el-icon> 回复
                  </el-button>
                  
                  <el-button v-if="isCurrentUserComment(comment)" type="text" @click="handleDeleteComment(comment)"
                    class="delete-btn">
                    <el-icon>
                      <Delete />
                    </el-icon> 删除
                  </el-button>
                </div>

                
                <div v-if="comment.replies && comment.replies.length > 0" class="reply-list">
                  <div v-for="reply in comment.replies" :key="reply.id" class="reply-item">
                    <div class="reply-avatar">
                      <el-avatar :src="reply.avatar ? ('/api' + reply.avatar) : defaultAvatar" size="small">
                        {{ reply.username?.[0]?.toUpperCase() || 'U' }}
                      </el-avatar>
                    </div>
                    <div class="reply-content">
                      <div class="reply-header">
                        <span class="reply-author">{{ reply.username }}</span>
                        <span class="reply-time">{{ formatDateTime(reply.createTime) }}</span>
                      </div>
                      <div class="reply-text">{{ reply.content }}</div>
                      
                      <div v-if="isCurrentUserComment(reply)" class="reply-actions">
                        <el-button type="text" @click="handleDeleteComment(reply)" class="delete-btn">
                          <el-icon>
                            <Delete />
                          </el-icon> 删除
                        </el-button>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="related-books">
        <h2 class="section-title">相关推荐</h2>
        <div class="related-books-list">
          <el-empty v-if="relatedBooks.length === 0" description="暂无相关推荐"></el-empty>

          <div v-else class="book-carousel">
            <div v-for="relatedBook in relatedBooks" :key="relatedBook.bookId" class="related-book-card">
              <div class="related-book-cover" @click="goToBookDetail(relatedBook.bookId)">
                <img :src="relatedBook.coverUrl ? ('/api' + relatedBook.coverUrl) : defaultCover"
                  :alt="relatedBook.title" />
              </div>
              <div class="related-book-info">
                <h3 class="related-book-title" @click="goToBookDetail(relatedBook.bookId)">
                  {{ relatedBook.title }}
                </h3>
                <p class="related-book-author">{{ relatedBook.author }}</p>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <el-empty v-else-if="!loading" description="图书不存在或已下架"></el-empty>

    
    <el-dialog v-model="ratingDialogVisible" title="图书评分" width="30%">
      <div class="rate-dialog-content">
        <p class="rate-book-title">《{{ book?.title }}》</p>
        <RatingComponent :bookId="book?.id" @rated="handleRatedSuccess" />
      </div>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="ratingDialogVisible = false">关闭</el-button>
        </span>
      </template>
    </el-dialog>

    
    <el-dialog v-model="replyDialogVisible" title="回复评论" width="40%">
      <div class="reply-dialog-content">
        <p class="quoted-comment">{{ currentComment?.content }}</p>
        <el-input v-model="replyContent" type="textarea" :rows="3" placeholder="写下你的回复..." maxlength="500"
          show-word-limit />
      </div>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="replyDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="submitReply">确认</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { ArrowLeft, ChatDotRound, Delete } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';
import request from '@/utils/request';
import DateUtils from '@/utils/dateUtils';
import RatingComponent from '@/components/RatingComponent.vue';
import CollectionButton from '@/components/CollectionButton.vue';
import BorrowButton from '@/components/BorrowButton.vue';

const router = useRouter();
const route = useRoute();
const loading = ref(false);
const book = ref(null);
const comments = ref([]);
const relatedBooks = ref([]);
const commentContent = ref('');
const ratingDialogVisible = ref(false);
const replyDialogVisible = ref(false);
const replyContent = ref('');
const currentComment = ref(null);
const defaultCover = '/vite.svg';
const defaultAvatar = '/vite.svg';

const isLoggedIn = computed(() => {
  return !!localStorage.getItem('token');
});

onMounted(() => {
  window.scrollTo(0, 0);
  const bookId = route.params.id;
  if (bookId) {
    fetchBookDetail(bookId);
    fetchComments(bookId);
    fetchRelatedBooks(bookId);
  }
});

const fetchBookDetail = async (id) => {
  loading.value = true;
  try {
    await request.get(`/book/${id}`, null, {
      showDefaultMsg: false,
      onSuccess: (res) => {
        book.value = res;
      }
    });
  } catch (error) {
    console.error('获取图书详情失败:', error);
  } finally {
    loading.value = false;
  }
};

const fetchComments = async (id) => {
  try {
    await request.get(`/comment/book?bookId=${id}`, null, {
      showDefaultMsg: false,
      onSuccess: (res) => {
        
        if (res && res.records) {
          
          comments.value = res.records || [];
        } else if (Array.isArray(res)) {
          
          comments.value = res;
        } else {
          comments.value = [];
        }

        
        comments.value.forEach(comment => {
          if (!comment.username) comment.username = '匿名用户';
          
          if (!comment.replies) comment.replies = [];
          
          comment.replies.forEach(reply => {
            if (!reply.username) reply.username = '匿名用户';
          });
        });
      }
    });
  } catch (error) {
    console.error('获取评论失败:', error);
    comments.value = [];
  }
};

const fetchRelatedBooks = async (id) => {
  try {
    await request.get(`/recommendation/similar?bookId=${id}&limit=6`, null, {
      showDefaultMsg: false,
      onSuccess: (res) => {
        
        if (Array.isArray(res)) {
          relatedBooks.value = res.map(book => {
            
            return {
              ...book,
              bookId: book.bookId || book.id, 
              title: book.title || '未知书名',
              author: book.author || '未知作者',
              coverUrl: book.coverUrl || null
            };
          });
        } else {
          relatedBooks.value = [];
        }
      }
    });
  } catch (error) {
    console.error('获取相关推荐失败:', error);
    relatedBooks.value = [];
  }
};

const goBack = () => {
  router.back();
};

const goToBookDetail = (id) => {
  router.push(`/book/detail/${id}`);
};

const formatDate = (date) => {
  if (!date) return '未知';
  return DateUtils.formatDate(date);
};

const formatDateTime = (datetime) => {
  if (!datetime) return '未知';
  return DateUtils.formatDateTime(datetime);
};

const handleRate = () => {
  
  if (!localStorage.getItem('token')) {
    ElMessage.warning('请先登录再进行评分');
    router.push('/login?redirect=' + encodeURIComponent(router.currentRoute.value.fullPath));
    return;
  }

  ratingDialogVisible.value = true;
};

const handleRatedSuccess = () => {
  
  ratingDialogVisible.value = false;
  
  fetchBookDetail(book.value.id);
};

const submitComment = async () => {
  
  if (!localStorage.getItem('token')) {
    ElMessage.warning('请先登录再发表评论');
    router.push('/login?redirect=' + encodeURIComponent(router.currentRoute.value.fullPath));
    return;
  }

  if (!commentContent.value.trim()) {
    ElMessage.warning('评论内容不能为空');
    return;
  }

  try {
    await request.post('/comment/add', {
      bookId: book.value.id,
      content: commentContent.value.trim(),
      parentId: null
    }, {
      successMsg: '评论成功',
      onSuccess: () => {
        commentContent.value = '';
        
        fetchComments(book.value.id);
      }
    });
  } catch (error) {
    console.error('评论失败:', error);
  }
};

const replyToComment = (comment) => {
  
  if (!localStorage.getItem('token')) {
    ElMessage.warning('请先登录再回复评论');
    router.push('/login?redirect=' + encodeURIComponent(router.currentRoute.value.fullPath));
    return;
  }

  currentComment.value = comment;
  replyDialogVisible.value = true;
};

const submitReply = async () => {
  if (!replyContent.value.trim()) {
    ElMessage.warning('回复内容不能为空');
    return;
  }

  try {
    await request.post('/comment/add', {
      bookId: book.value.id,
      content: replyContent.value.trim(),
      parentId: currentComment.value.id
    }, {
      successMsg: '回复成功',
      onSuccess: () => {
        replyContent.value = '';
        replyDialogVisible.value = false;
        
        fetchComments(book.value.id);
      }
    });
  } catch (error) {
    console.error('回复失败:', error);
  }
};

const isCurrentUserComment = (comment) => {
  
  const userInfo = localStorage.getItem('userInfo');
  if (!userInfo) return false;

  try {
    const user = JSON.parse(userInfo);
    return comment.userId && user.id && comment.userId.toString() === user.id.toString();
  } catch (error) {
    console.error('解析用户信息失败:', error);
    return false;
  }
};

const handleDeleteComment = async (comment) => {
  
  if (!localStorage.getItem('token')) {
    ElMessage.warning('请先登录再删除评论');
    router.push('/login?redirect=' + encodeURIComponent(router.currentRoute.value.fullPath));
    return;
  }

  try {
    await request.post('/comment/delete', {
      commentId: comment.id
    }, {
      successMsg: '删除成功',
      onSuccess: () => {
        
        fetchComments(book.value.id);
      }
    });
  } catch (error) {
    console.error('删除评论失败:', error);
  }
};

const goToLogin = () => {
  router.push('/login?redirect=' + encodeURIComponent(router.currentRoute.value.fullPath));
};
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;
@use '@/assets/style/mixins' as *;

.book-detail-container {
  max-width: 1280px;
  margin: 0 auto;
  padding: $space-lg;
  background-color: transparent;
  min-height: calc(100vh - 60px);
}

.back-navigation {
  margin-bottom: $space-lg;

  .el-button {
    background-color: $color-bg-card;
    border: none;
    border-radius: $radius-full;
    padding: $space-sm $space-lg;
    color: $color-text-primary;
    font-weight: 500;
    box-shadow: $shadow-sm;
    transition: all $duration-normal $ease-default;

    .el-icon {
      margin-right: $space-sm;
    }

    &:hover {
      background-color: $color-primary-lighter;
      color: $color-primary;
      transform: translateY(-2px);
      box-shadow: $shadow-md;
    }
  }
}

.book-detail {
  @include card;
  overflow: visible;
  transform: none;

  &:hover {
    transform: none;
  }
}

.book-header {
  display: flex;
  padding: $space-xl;
  background: linear-gradient(135deg, $color-primary-lighter 0%, $color-bg-card 100%);
  border-radius: $radius-lg $radius-lg 0 0;
  position: relative;
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    width: 300px;
    height: 300px;
    background: radial-gradient(circle, rgba($color-primary, 0.2) 0%, rgba($color-primary, 0) 70%);
    top: -150px;
    right: -150px;
    border-radius: 50%;
  }

  .book-cover {
    flex: 0 0 240px;
    margin-right: $space-xl;
    position: relative;
    z-index: 2;

    img {
      width: 100%;
      height: auto;
      object-fit: cover;
      border-radius: $radius-lg;
      box-shadow: $shadow-xl;
      transition: all $duration-normal $ease-default;

      &:hover {
        transform: scale(1.02) translateY(-5px);
        box-shadow: 0 15px 30px rgba(0, 0, 0, 0.2);
      }
    }
  }

  .book-info {
    flex: 1;
    position: relative;
    z-index: 2;

    .book-title {
      font-size: $text-3xl;
      font-weight: 600;
      margin: 0 0 $space-lg;
      color: $color-text-primary;
      line-height: 1.3;
    }

    .book-meta {
      margin-bottom: $space-lg;
      background: rgba(255, 255, 255, 0.6);
      padding: $space-md;
      border-radius: $radius-lg;
      backdrop-filter: blur(5px);

      p {
        margin: $space-sm 0;
        font-size: $text-sm;
        color: $color-text-secondary;
        display: flex;
        align-items: center;
      }
    }

    .label {
      color: $color-primary-dark;
      font-weight: 500;
      min-width: 90px;
      display: inline-block;
    }

    .book-rating {
      display: flex;
      align-items: center;
      margin-bottom: $space-lg;

      .el-rate {
        margin: 0 $space-md;
      }

      .score-text {
        font-size: $text-sm;
        color: $color-accent;
        font-weight: 500;
        background: rgba($color-accent, 0.1);
        padding: $space-xs $space-sm;
        border-radius: $radius-full;
      }
    }

    .book-status {
      margin-bottom: $space-lg;
      @include glass;
      padding: $space-md;
      border-radius: $radius-lg;

      p {
        margin: $space-sm 0;
        font-size: $text-sm;
        display: flex;
        align-items: center;
      }

      .stock {
        color: $color-primary;
      }

      .borrowed {
        color: $color-success;
      }
    }

    .book-actions {
      display: flex;
      gap: $space-md;
      align-items: center;

      :deep(.el-button) {
        border-radius: $radius-full;
        padding: $space-sm $space-lg;
        font-size: $text-base;
        font-weight: 500;
        height: auto;
        transition: all $duration-normal $ease-default;

        &:hover {
          transform: translateY(-3px);
          box-shadow: $shadow-md;
        }

        &.el-button--primary {
          @include btn-primary;
          border: none;
        }

        &.el-button--success {
          background: linear-gradient(45deg, $color-success, darken($color-success, 10%));
          border: none;
        }

        &.el-button--danger {
          background: linear-gradient(45deg, $color-danger, darken($color-danger, 10%));
          border: none;
        }
      }
    }
  }
}

.book-content,
.book-comments,
.related-books {
  padding: $space-xl;
  border-top: 1px solid $color-border;
}

.section-title {
  @include section-title-bar;
  margin: 0 0 $space-lg;
  display: flex;
  align-items: center;
  position: relative;
}

.book-description {
  color: $color-text-secondary;
  line-height: 1.7;
  font-size: $text-md;
  background-color: $color-bg-page;
  border-radius: $radius-lg;
  padding: $space-lg;
}

.comment-form {
  margin-bottom: $space-xl;
  background-color: $color-bg-page;
  padding: $space-lg;
  border-radius: $radius-lg;
  box-shadow: $shadow-sm;

  :deep(.el-textarea) {
    margin-bottom: $space-md;

    .el-textarea__inner {
      border: 1px solid $color-border;
      border-radius: $radius-lg;
      transition: all $duration-fast $ease-default;

      &:focus {
        border-color: $color-primary;
        box-shadow: 0 0 0 2px rgba($color-primary, 0.2);
      }
    }
  }

  .form-actions {
    margin-top: $space-md;
    display: flex;
    justify-content: flex-end;

    .el-button {
      border-radius: $radius-full;
      @include btn-primary;
      border: none;
      padding: $space-sm $space-lg;
      transition: all $duration-normal $ease-default;

      &:hover {
        transform: translateY(-2px);
        box-shadow: $shadow-md;
      }
    }
  }
}

.login-tip {
  margin-bottom: $space-xl;

  :deep(.el-alert) {
    background-color: $color-bg-page;
    border-radius: $radius-lg;
    padding: $space-md;
    border: none;
    box-shadow: $shadow-sm;

    .el-alert__icon {
      color: $color-primary;
    }

    .el-alert__title {
      font-size: $text-base;
      color: $color-text-secondary;
    }

    .el-button--text {
      padding: 0 $space-xs;
      color: $color-primary;
      font-weight: 500;

      &:hover {
        color: $color-primary-dark;
      }
    }
  }
}

.comment-list {
  .comment-item {
    display: flex;
    margin-bottom: $space-lg;
    padding-bottom: $space-md;
    border-bottom: 1px solid $color-border;

    &:last-child {
      border-bottom: none;
    }

    .comment-avatar {
      flex: 0 0 50px;
      margin-right: $space-lg;

      :deep(.el-avatar) {
        border: 2px solid $color-bg-card;
        box-shadow: $shadow-sm;
      }
    }

    .comment-content {
      flex: 1;

      .comment-header {
        display: flex;
        justify-content: space-between;
        margin-bottom: $space-sm;

        .comment-author {
          font-weight: 500;
          color: $color-text-primary;
          font-size: $text-md;
        }

        .comment-time {
          font-size: $text-base;
          color: $color-text-secondary;
        }
      }

      .comment-text {
        margin-bottom: $space-md;
        color: $color-text-secondary;
        line-height: 1.6;
        font-size: $text-sm;
        background-color: $color-bg-page;
        padding: $space-md;
        border-radius: $radius-lg;
      }

      .comment-actions {
        margin-bottom: $space-md;
        display: flex;
        gap: $space-md;

        :deep(.el-button) {
          &:hover {
            color: $color-primary;
          }

          &.delete-btn {
            color: $color-danger;

            &:hover {
              color: darken($color-danger, 10%);
            }
          }
        }
      }
    }
  }

  .reply-list {
    background-color: $color-bg-page;
    padding: $space-md;
    border-radius: $radius-lg;
    margin-top: $space-sm;

    .reply-item {
      display: flex;
      margin-bottom: $space-md;

      &:last-child {
        margin-bottom: 0;
      }

      .reply-avatar {
        flex: 0 0 32px;
        margin-right: $space-md;

        :deep(.el-avatar) {
          border: 1px solid $color-bg-card;
          box-shadow: $shadow-sm;
        }
      }

      .reply-content {
        flex: 1;

        .reply-header {
          display: flex;
          justify-content: space-between;
          margin-bottom: $space-sm;

          .reply-author {
            font-weight: 500;
            font-size: $text-base;
            color: $color-text-primary;
          }

          .reply-time {
            font-size: $text-xs;
            color: $color-text-secondary;
          }
        }

        .reply-text {
          font-size: $text-base;
          color: $color-text-secondary;
          line-height: 1.5;
          margin-bottom: $space-sm;
          background-color: $color-bg-card;
          padding: $space-sm $space-md;
          border-radius: $radius-md;
        }

        .reply-actions {
          display: flex;
          justify-content: flex-end;

          :deep(.el-button) {
            &.delete-btn {
              color: $color-danger;
              font-size: $text-xs;

              &:hover {
                color: darken($color-danger, 10%);
              }
            }
          }
        }
      }
    }
  }
}

.book-carousel {
  display: flex;
  overflow-x: auto;
  gap: $space-lg;
  padding: $space-xs $space-xs $space-lg;

  &::-webkit-scrollbar {
    height: 6px;
  }

  &::-webkit-scrollbar-thumb {
    background-color: $color-bg-subtle;
    border-radius: 6px;

    &:hover {
      background-color: $color-text-secondary;
    }
  }

  .related-book-card {
    flex: 0 0 180px;
    transition: all $duration-normal $ease-default;

    &:hover {
      transform: translateY(-5px);
    }

    .related-book-cover {
      height: 240px;
      overflow: hidden;
      border-radius: $radius-lg;
      cursor: pointer;
      box-shadow: $shadow-sm;

      img {
        width: 100%;
        height: 100%;
        object-fit: cover;
        transition: transform $duration-normal;
      }

      &:hover img {
        transform: scale(1.08);
      }
    }

    .related-book-info {
      padding: $space-md $space-xs;

      .related-book-title {
        margin: 0 0 $space-sm;
        font-size: $text-sm;
        font-weight: 500;
        @include line-clamp(1);
        cursor: pointer;
        color: $color-text-primary;

        &:hover {
          color: $color-primary;
        }
      }

      .related-book-author {
        margin: 0;
        font-size: $text-sm;
        color: $color-text-secondary;
        @include line-clamp(1);
      }
    }
  }
}

.rate-dialog-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: $space-lg 0;

  .rate-book-title {
    margin-bottom: $space-lg;
    font-size: $text-md;
    font-weight: 500;
    color: $color-text-primary;
    padding: $space-sm $space-lg;
    background-color: $color-primary-lighter;
    border-radius: $radius-full;
  }
}

.reply-dialog-content {
  .quoted-comment {
    padding: $space-md;
    margin-bottom: $space-lg;
    background-color: $color-bg-page;
    border-left: 4px solid $color-primary;
    color: $color-text-secondary;
    font-size: $text-sm;
    line-height: 1.6;
    border-radius: 0 $radius-lg $radius-lg 0;
  }

  :deep(.el-textarea) {
    .el-textarea__inner {
      border: 1px solid $color-border;
      border-radius: $radius-lg;
      transition: all $duration-fast $ease-default;

      &:focus {
        border-color: $color-primary;
        box-shadow: 0 0 0 2px rgba($color-primary, 0.2);
      }
    }
  }
}

:deep(.el-dialog) {
  border-radius: $radius-lg;
  overflow: hidden;
  box-shadow: $shadow-xl;

  .el-dialog__header {
    background: linear-gradient(135deg, $color-primary-lighter 0%, $color-bg-card 100%);
    padding: $space-lg;
    margin: 0;

    .el-dialog__title {
      color: $color-text-primary;
      font-weight: 600;
    }

    .el-dialog__headerbtn:hover .el-dialog__close {
      color: $color-primary;
    }
  }

  .el-dialog__body {
    padding: $space-lg;
  }

  .el-dialog__footer {
    padding: $space-md $space-lg $space-lg;
    border-top: 1px solid $color-border;

    .el-button {
      border-radius: $radius-full;
      padding: $space-sm $space-lg;
      transition: all $duration-normal $ease-default;

      &:hover {
        transform: translateY(-2px);
      }

      &.el-button--primary {
        @include btn-primary;
        border: none;
      }
    }
  }
}

.tech-rate {
  --el-rate-fill-color: #{$color-warning};
  --el-rate-disabled-void-color: #{rgba($color-text-tertiary, 0.35)};
  --el-rate-void-color: #{rgba($color-text-tertiary, 0.35)};
}

@media (max-width: 768px) {
  .book-header {
    flex-direction: column;

    .book-cover {
      flex: 0 0 auto;
      margin-right: 0;
      margin-bottom: $space-lg;
      max-width: 220px;
      align-self: center;
    }
  }

  .book-info .book-actions {
    flex-wrap: wrap;
    gap: $space-md;

    .el-button {
      flex: 1;
      min-width: 120px;
    }
  }

  .book-content,
  .book-comments,
  .related-books {
    padding: $space-lg $space-lg;
  }

  .comment-item .comment-avatar {
    flex: 0 0 40px;
    margin-right: $space-md;
  }
}
</style>
