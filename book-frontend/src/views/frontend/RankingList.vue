<!-- Frontend component for RankingList. -->
<template>
  <div class="ranking-container">
    <div class="page-header">
      <div class="container">
        <h1>图书榜单</h1>
        <p>发现最受欢迎和最新的优质图书</p>
      </div>
    </div>

    <div class="ranking-content">
      <div class="container">
        <div class="ranking-section">
          
          <div class="ranking-row">
            
            <div class="ranking-block">
              <div class="section-header">
                <h2>新书排行</h2>
                <router-link to="/book/list?orderBy=createTime" class="more-link">
                  查看更多 <el-icon>
                    <ArrowRight />
                  </el-icon>
                </router-link>
              </div>

              <div v-if="newBooksLoading" class="loading-container">
                <el-skeleton :rows="10" animated />
              </div>

              <div v-else class="ranking-list">
                <div class="ranking-title">
                  <span>排名</span>
                  <span>书名</span>
                  <span>上架时间</span>
                </div>
                <div v-for="(book, index) in newBooks" :key="book.id" class="ranking-item"
                  @click="viewBookDetail(book.id)">
                  <div class="book-rank" :class="[
                    { 'top-three': index < 3 },
                    { 'rank-first': index === 0 },
                    { 'rank-second': index === 1 },
                    { 'rank-third': index === 2 }
                  ]">
                    {{ index + 1 }}
                  </div>
                  <div class="book-info">
                    <span class="book-title" :title="book.title">{{ book.title }}</span>
                    <span class="book-meta">{{ formatDate(book.createTime) }}</span>
                  </div>
                </div>
              </div>
            </div>

            
            <div class="ranking-block">
              <div class="section-header">
                <h2>热门借阅</h2>
                <router-link to="/book/list?orderBy=borrowedCount" class="more-link">
                  查看更多 <el-icon>
                    <ArrowRight />
                  </el-icon>
                </router-link>
              </div>

              <div v-if="hotBorrowLoading" class="loading-container">
                <el-skeleton :rows="10" animated />
              </div>

              <div v-else class="ranking-list">
                <div class="ranking-title">
                  <span>排名</span>
                  <span>书名</span>
                  <span>借阅量</span>
                </div>
                <div v-for="(book, index) in hotBorrowBooks" :key="book.id" class="ranking-item"
                  @click="viewBookDetail(book.id)">
                  <div class="book-rank" :class="[
                    { 'top-three': index < 3 },
                    { 'rank-first': index === 0 },
                    { 'rank-second': index === 1 },
                    { 'rank-third': index === 2 }
                  ]">
                    {{ index + 1 }}
                  </div>
                  <div class="book-info">
                    <span class="book-title" :title="book.title">{{ book.title }}</span>
                    <span class="book-meta">{{ book.borrowedCount || 0 }}次</span>
                  </div>
                </div>
              </div>
            </div>
          </div>

          
          <div class="ranking-row">
            
            <div class="ranking-block">
              <div class="section-header">
                <h2>热门收藏</h2>
                <router-link to="/book/list?orderBy=collectionCount" class="more-link">
                  查看更多 <el-icon>
                    <ArrowRight />
                  </el-icon>
                </router-link>
              </div>

              <div v-if="hotCollectionLoading" class="loading-container">
                <el-skeleton :rows="10" animated />
              </div>

              <div v-else class="ranking-list">
                <div class="ranking-title">
                  <span>排名</span>
                  <span>书名</span>
                  <span>收藏量</span>
                </div>
                <div v-for="(book, index) in hotCollectionBooks" :key="book.id" class="ranking-item"
                  @click="viewBookDetail(book.id)">
                  <div class="book-rank" :class="[
                    { 'top-three': index < 3 },
                    { 'rank-first': index === 0 },
                    { 'rank-second': index === 1 },
                    { 'rank-third': index === 2 }
                  ]">
                    {{ index + 1 }}
                  </div>
                  <div class="book-info">
                    <span class="book-title" :title="book.title">{{ book.title }}</span>
                    <span class="book-meta">{{ book.collectionCount || 0 }}次</span>
                  </div>
                </div>
              </div>
            </div>

            
            <div class="ranking-block">
              <div class="section-header">
                <h2>评价最高</h2>
                <router-link to="/book/list?orderBy=avgScore" class="more-link">
                  查看更多 <el-icon>
                    <ArrowRight />
                  </el-icon>
                </router-link>
              </div>

              <div v-if="topRatedLoading" class="loading-container">
                <el-skeleton :rows="10" animated />
              </div>

              <div v-else class="ranking-list">
                <div class="ranking-title">
                  <span>排名</span>
                  <span>书名</span>
                  <span>评分</span>
                </div>
                <div v-for="(book, index) in topRatedBooks" :key="book.id" class="ranking-item"
                  @click="viewBookDetail(book.id)">
                  <div class="book-rank" :class="[
                    { 'top-three': index < 3 },
                    { 'rank-first': index === 0 },
                    { 'rank-second': index === 1 },
                    { 'rank-third': index === 2 }
                  ]">
                    {{ index + 1 }}
                  </div>
                  <div class="book-info">
                    <span class="book-title" :title="book.title">{{ book.title }}</span>
                    <div class="book-rating">
                      <el-rate v-model="book.avgScore" disabled size="small" :max="5" :allow-half="true"
                        class="tech-rate" />
                      <span class="score-text">{{ book.avgScore.toFixed(1) }}</span>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { ArrowRight } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';
import request from '@/utils/request';

const router = useRouter();

const newBooks = ref([]);
const newBooksLoading = ref(false);

const hotBorrowBooks = ref([]);
const hotBorrowLoading = ref(false);

const hotCollectionBooks = ref([]);
const hotCollectionLoading = ref(false);

const topRatedBooks = ref([]);
const topRatedLoading = ref(false);

onMounted(() => {
  fetchNewBooks();
  fetchHotBorrowBooks();
  fetchHotCollectionBooks();
  fetchTopRatedBooks();
});

const fetchNewBooks = async () => {
  newBooksLoading.value = true;
  try {
    const res = await request.get('/book/new?limit=15');
    newBooks.value = res || [];
  } catch (error) {
    console.error('获取新书排行失败:', error);
    ElMessage.error('获取新书排行失败');
  } finally {
    newBooksLoading.value = false;
  }
};

const fetchHotBorrowBooks = async () => {
  hotBorrowLoading.value = true;
  try {
    const res = await request.get('/book/hot?limit=15');
    hotBorrowBooks.value = res || [];
  } catch (error) {
    console.error('获取热门借阅失败:', error);
    ElMessage.error('获取热门借阅失败');
  } finally {
    hotBorrowLoading.value = false;
  }
};

const fetchHotCollectionBooks = async () => {
  hotCollectionLoading.value = true;
  try {
    const res = await request.get('/book/hot-collection?limit=15');
    hotCollectionBooks.value = res || [];
  } catch (error) {
    console.error('获取热门收藏失败:', error);
    ElMessage.error('获取热门收藏失败');
  } finally {
    hotCollectionLoading.value = false;
  }
};

const fetchTopRatedBooks = async () => {
  topRatedLoading.value = true;
  try {
    const res = await request.get('/book/top-rated?limit=15');
    topRatedBooks.value = res || [];
  } catch (error) {
    console.error('获取评分最高图书失败:', error);
    ElMessage.error('获取评分最高图书失败');
  } finally {
    topRatedLoading.value = false;
  }
};

const formatDate = (dateString) => {
  if (!dateString) return '';
  const date = new Date(dateString);
  return `${date.getFullYear()}-${(date.getMonth() + 1).toString().padStart(2, '0')}-${date.getDate().toString().padStart(2, '0')}`;
};

const viewBookDetail = (bookId) => {
  router.push(`/book/detail/${bookId}`);
};
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;
@use '@/assets/style/mixins' as *;

.ranking-container {
  min-height: 100vh;
  background: linear-gradient(135deg, $color-bg-page 0%, $color-bg-subtle 100%);
  position: relative;
  padding-bottom: $space-xl;
}

.container {
  max-width: 1280px;
  margin: 0 auto;
  padding: 0 $space-lg;
  position: relative;
  z-index: 2;
}

.page-header {
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.94) 0%, rgba($color-primary-lighter, 0.72) 100%);
  color: $color-text-primary;
  padding: $space-2xl 0;
  text-align: center;
  margin-bottom: $space-xl;
  position: relative;
  overflow: hidden;
  box-shadow: $shadow-lg;
  border: 1px solid rgba($color-primary, 0.08);

  &::before,
  &::after {
    content: '';
    position: absolute;
    width: 300px;
    height: 300px;
    border-radius: 50%;
    background: rgba($color-primary, 0.08);
  }

  &::before {
    top: -150px;
    right: -50px;
  }

  &::after {
    bottom: -200px;
    left: -100px;
    width: 400px;
    height: 400px;
  }

  h1 {
    font-size: $text-3xl;
    margin: 0 0 $space-md;
    font-weight: 700;
    position: relative;
    display: inline-block;
    z-index: 1;
    color: $color-text-primary;

    &::after {
      content: '';
      position: absolute;
      bottom: -8px;
      left: 50%;
      transform: translateX(-50%);
      width: 80px;
      height: 3px;
      background: linear-gradient(90deg, $color-primary, rgba($color-accent, 0.72));
      border-radius: 3px;
    }
  }

  p {
    font-size: $text-md;
    color: $color-text-secondary;
    margin: 0;
    font-weight: 400;
  }
}

.ranking-section {
  margin-bottom: $space-xl;
}

.ranking-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: $space-lg;
  margin-bottom: $space-lg;

  @media (max-width: 992px) {
    grid-template-columns: 1fr;
  }
}

.ranking-block {
  @include card;
  padding: 0;

  &:hover {
    transform: none;
  }
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: $space-lg $space-lg;
  border-bottom: 1px solid $color-border;
  background: linear-gradient(to right, $color-primary-lighter, $color-bg-card);

  h2 {
    @include section-title-bar;
    margin: 0;
  }

  .more-link {
    display: flex;
    align-items: center;
    color: $color-primary;
    font-size: $text-base;
    text-decoration: none;
    font-weight: 500;
    transition: all $duration-fast $ease-default;
    padding: $space-xs $space-md;
    border-radius: $radius-full;

    &:hover {
      background-color: $color-primary-lighter;
      transform: translateX(3px);
    }

    .el-icon {
      margin-left: $space-xs;
      transition: all $duration-fast $ease-default;
    }

    &:hover .el-icon {
      transform: translateX(3px);
    }
  }
}

.ranking-list {
  padding: $space-sm 0;

  .ranking-title {
    display: flex;
    justify-content: space-between;
    padding: $space-sm $space-lg;
    font-size: $text-sm;
    color: $color-text-secondary;
    border-bottom: 1px solid $color-border;
    margin-bottom: $space-xs;
    font-weight: 500;

    span:first-child {
      flex-shrink: 0;
      width: 34px;
    }

    span:nth-child(2) {
      flex: 1;
      text-align: left;
      padding-left: $space-md;
    }

    span:last-child {
      flex-shrink: 0;
      width: 80px;
      text-align: right;
    }
  }

  .ranking-item {
    display: flex;
    align-items: center;
    padding: $space-md $space-lg;
    border-bottom: 1px solid $color-bg-page;
    cursor: pointer;
    transition: all $duration-normal $ease-default;
    position: relative;

    &:last-child {
      border-bottom: none;
    }

    &:hover {
      background-color: $color-bg-page;
      transform: translateX(4px);
    }

    .book-rank {
      width: 30px;
      height: 30px;
      line-height: 30px;
      text-align: center;
      background-color: $color-bg-subtle;
      color: $color-text-secondary;
      border-radius: $radius-sm;
      font-size: $text-base;
      margin-right: $space-md;
      flex-shrink: 0;
      font-weight: bold;
      box-shadow: $shadow-sm;
      transition: all $duration-normal $ease-default;

      &.top-three {
        color: $color-text-inverse;
      }

      &.rank-first {
        background: linear-gradient(45deg, $color-danger, rgba($color-warning, 0.9));
        box-shadow: 0 4px 10px rgba($color-danger, 0.3);
      }

      &.rank-second {
        background: linear-gradient(45deg, $color-warning, rgba($color-primary-light, 0.88));
        box-shadow: 0 4px 10px rgba($color-warning, 0.3);
      }

      &.rank-third {
        background: linear-gradient(45deg, $color-primary, $color-primary-light);
        box-shadow: 0 4px 10px rgba($color-primary, 0.3);
      }
    }

    .book-info {
      flex: 1;
      display: flex;
      justify-content: space-between;
      align-items: center;
      min-width: 0;
      overflow: hidden;

      .book-title {
        font-size: $text-sm;
        color: $color-text-primary;
        @include line-clamp(1);
        max-width: 65%;
        transition: all $duration-fast $ease-default;
        font-weight: 500;
      }

      .book-meta {
        font-size: $text-xs;
        color: $color-text-secondary;
        flex-shrink: 0;
        background-color: $color-bg-page;
        padding: 3px $space-sm;
        border-radius: $radius-full;
        min-width: 50px;
        text-align: center;
        transition: all $duration-fast $ease-default;
      }

      .book-rating {
        display: flex;
        align-items: center;
        gap: $space-xs;
        background-color: rgba($color-accent, 0.1);
        padding: 3px $space-sm;
        border-radius: $radius-full;

        .score-text {
          font-size: $text-xs;
          color: $color-accent;
          font-weight: bold;
        }
      }
    }

    &:hover .book-title {
      color: $color-primary;
    }

    &:hover .book-meta {
      background-color: $color-primary-lighter;
      color: $color-primary-dark;
    }
  }
}

.tech-rate {
  --el-rate-fill-color: #{$color-warning};
  --el-rate-disabled-void-color: #{rgba($color-text-tertiary, 0.35)};
  --el-rate-void-color: #{rgba($color-text-tertiary, 0.35)};
}

.loading-container {
  padding: $space-lg;
}

@media (max-width: 768px) {
  .page-header {
    padding: $space-xl 0;

    h1 {
      font-size: $text-2xl;
    }

    p {
      font-size: $text-md;
    }
  }

  .section-header {
    padding: $space-md $space-lg;

    h2 {
      font-size: $text-md;
    }
  }

  .ranking-list .ranking-item {
    padding: $space-sm $space-lg;

    .book-rank {
      width: 26px;
      height: 26px;
      line-height: 26px;
      font-size: $text-xs;
      margin-right: $space-sm;
    }

    .book-info .book-title {
      font-size: $text-base;
    }

    .book-info .book-meta {
      padding: 2px $space-sm;
      font-size: $text-xs;
      min-width: 40px;
    }

    .book-info .book-rating .score-text {
      font-size: $text-xs;
    }
  }

  .ranking-list .ranking-title {
    padding: $space-sm $space-lg;
    font-size: $text-xs;
  }

  .loading-container {
    padding: $space-md $space-lg;
  }
}
</style>
