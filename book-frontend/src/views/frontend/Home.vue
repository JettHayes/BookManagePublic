<!-- Frontend component for Home. -->
<template>
  <div class="home-container">
    
    <div class="main-content">
      
      <div class="hero-section">
        <div class="hero-content">
          <div class="hero-eyebrow">图书借阅 · 热门榜单 · AI 助手</div>
          <h1 class="hero-title">图书管理模板</h1>
          <p class="hero-subtitle">用于展示图书浏览、借阅、推荐和阅读助手的前端模板首页。</p>
          <div class="hero-actions">
            <el-button type="primary" size="large" class="primary-action" @click="$router.push('/book/list')">
              <el-icon>
                <Collection />
              </el-icon>
              浏览图书
            </el-button>
            <el-button size="large" class="secondary-action" @click="$router.push('/ranking')">
              <el-icon>
                <StarFilled />
              </el-icon>
              热门榜单
            </el-button>
          </div>
        </div>

        
        <div class="stats-cards">
          <div class="stat-card">
            <div class="stat-icon">
              <el-icon>
                <Reading />
              </el-icon>
            </div>
            <div class="stat-content">
              <div class="stat-number">{{ stats.bookCount || 0 }}</div>
              <div class="stat-label">馆藏图书</div>
            </div>
          </div>

          <div class="stat-card">
            <div class="stat-icon">
              <el-icon>
                <Folder />
              </el-icon>
            </div>
            <div class="stat-content">
              <div class="stat-number">{{ stats.categoryCount || 0 }}</div>
              <div class="stat-label">图书分类</div>
            </div>
          </div>

          <div class="stat-card">
            <div class="stat-icon">
              <el-icon>
                <Paperclip />
              </el-icon>
            </div>
            <div class="stat-content">
              <div class="stat-number">{{ stats.borrowCount || 0 }}</div>
              <div class="stat-label">借阅次数</div>
            </div>
          </div>

          <div class="stat-card">
            <div class="stat-icon">
              <el-icon>
                <User />
              </el-icon>
            </div>
            <div class="stat-content">
              <div class="stat-number">{{ stats.userCount || 0 }}</div>
              <div class="stat-label">注册用户</div>
            </div>
          </div>
        </div>
      </div>

      
      <div class="featured-books">
        <div class="section-title">
          <h2>热门图书</h2>
          <router-link to="/book/list?sort=borrowedCount" class="view-all">
            查看全部 <el-icon>
              <ArrowRight />
            </el-icon>
          </router-link>
        </div>

        <div class="books-carousel" v-if="!hotBooksLoading">
          <div v-if="hotBooks.length" class="stage-carousel" @mouseenter="pauseHotBooksAutoPlay"
            @mouseleave="startHotBooksAutoPlay">
            <button class="carousel-control prev" type="button" aria-label="上一组热门图书" @click="goHotBooks('prev')">
              <el-icon>
                <ArrowLeft />
              </el-icon>
            </button>

            <div class="carousel-stage">
              <article v-for="(book, index) in hotBooks" :key="book.id" class="stage-card"
                :class="getHotBookCardClass(index)" @click="handleHotBookCardClick(index)">
                <div class="stage-cover">
                  <img :src="book.coverUrl ? ('/api' + book.coverUrl) : defaultCover" :alt="book.title" />
                  <div class="stage-cover-overlay"></div>
                  <div class="stage-badge" :class="{ available: book.status === 1 }">
                    {{ book.status === 1 ? '馆藏可借' : '当前已借出' }}
                  </div>
                </div>

                <div class="stage-content">
                  <div class="stage-meta-top">
                    <span class="stage-chip">热门借阅</span>
                    <span class="stage-borrow-count">
                      <el-icon>
                        <Reading />
                      </el-icon>
                      {{ book.borrowedCount || 0 }} 次借阅
                    </span>
                  </div>

                  <h4 class="stage-title" :title="book.title">{{ book.title }}</h4>
                  <p class="stage-author" v-if="book.author">{{ book.author }}</p>

                  <div class="stage-rating-row">
                    <el-rate v-if="book.avgScore" v-model="book.avgScore" disabled :max="5" :allow-half="true"
                      class="book-rate tech-rate" />
                    <span class="stage-rating-value">{{ Number(book.avgScore || 0).toFixed(1) }}</span>
                  </div>
                </div>
              </article>
            </div>

            <div class="carousel-footer">
              <div class="carousel-dots">
                <button v-for="(book, index) in hotBooks" :key="book.id" type="button" class="carousel-dot"
                  :class="{ active: index === activeHotBookIndex }" :aria-label="`切换到 ${book.title}`"
                  @click="setActiveHotBook(index)"></button>
              </div>
            </div>

            <button class="carousel-control next" type="button" aria-label="下一组热门图书" @click="goHotBooks('next')">
              <el-icon>
                <ArrowRight />
              </el-icon>
            </button>
          </div>

          <el-empty v-else description="暂无热门图书" :image-size="120" />
        </div>

        <div class="loading-skeleton" v-else>
          <el-skeleton :rows="2" animated />
        </div>
      </div>

      
      <div class="recommendations-section" v-if="isLoggedIn">
        <div class="section-title">
          <h2>为您推荐</h2>
          <span class="recommendation-description">根据您的阅读喜好，为您精选的图书</span>
        </div>

        <div v-if="recommendationsLoading" class="loading-skeleton">
          <el-skeleton :rows="2" animated>
            <template #template>
              <div class="recommendation-skeleton">
                <el-skeleton-item v-for="i in 5" :key="i" variant="image" class="recommendation-card-skeleton" />
              </div>
            </template>
          </el-skeleton>
        </div>

        <div v-else-if="recommendations.length === 0" class="empty-recommendations">
          <el-empty description="暂无推荐图书" :image-size="150" />
        </div>

        <div v-else class="recommendation-cards">
          <div v-for="item in recommendations.slice(0, 5)" :key="item.bookId" class="recommendation-card"
            @click="viewBookDetail(item.bookId)">
            <div class="recommendation-cover">
              <img :src="item.coverUrl ? ('/api' + item.coverUrl) : defaultCover" :alt="item.title" />
              <div class="recommendation-badge" :class="getRecommendationTypeClass(item.recommendationType)">
                {{ item.recommendationTypeDesc }}
              </div>
            </div>
            <div class="recommendation-info">
              <h4 class="recommendation-title">{{ item.title }}</h4>
              <p class="recommendation-author">{{ item.author }}</p>
              <div class="recommendation-rating">
                <el-rate v-model="item.avgScore" disabled :max="5" :allow-half="true" class="rating-stars tech-rate" />
                <span class="rating-value">{{ item.avgScore.toFixed(1) }}</span>
              </div>
            </div>
          </div>
        </div>

        <div class="view-more-recommendations">
          <el-button type="primary" plain @click="$router.push('/all-recommendations')">
            查看更多推荐 <el-icon>
              <ArrowRight />
            </el-icon>
          </el-button>
        </div>
      </div>

      
      <div class="login-prompt-section" v-else>
        <div class="login-prompt-card">
          <h2>登录获取个性化推荐</h2>
          <p>登录后系统将根据您的阅读历史和兴趣为您推荐图书</p>
          <el-button type="primary" size="large" @click="$router.push('/login')">立即登录</el-button>
        </div>
      </div>

      
      <div class="categories-section">
        <div class="section-title">
          <h2>分类浏览</h2>
          <router-link to="/book/list" class="view-all">
            查看全部 <el-icon>
              <ArrowRight />
            </el-icon>
          </router-link>
        </div>

        <div class="categories-wrapper" v-if="!categoriesLoading">
          <div class="category-card" v-for="category in categories" :key="category.id"
            @click="navigateToCategory(category.id)">
            <div class="category-icon">
              <el-icon>
                <Folder />
              </el-icon>
            </div>
            <div class="category-info">
              <h3 class="category-name">{{ category.name }}</h3>
              <span class="category-count">{{ category.bookCount }}本图书</span>
            </div>
            <el-icon class="category-arrow">
              <ArrowRight />
            </el-icon>
          </div>
        </div>

        <div class="loading-skeleton" v-else>
          <el-skeleton :rows="1" animated />
        </div>
      </div>
    </div>

    
    <div class="floating-action-button">
      <el-tooltip content="返回顶部" placement="left" :show-after="500">
        <el-button circle type="primary" class="back-to-top" @click="scrollToTop"
          :style="{ opacity: showBackToTop ? 1 : 0 }">
          <el-icon>
            <Top />
          </el-icon>
        </el-button>
      </el-tooltip>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed, onBeforeUnmount } from "vue";
import { useRouter } from "vue-router";
import { useUserStore } from "@/store/user";
import {
  ArrowRight,
  ArrowLeft,
  Folder,
  Collection,
  StarFilled,
  Reading,
  User,
  Top,
  Paperclip
} from "@element-plus/icons-vue";
import request from "@/utils/request";

const router = useRouter();
const userStore = useUserStore();
const isLoggedIn = computed(() => userStore.isLoggedIn);

const defaultCover = '/vite.svg';

const stats = ref({
  bookCount: 0,
  categoryCount: 0,
  borrowCount: 0,
  userCount: 0
})

const fetchStats = async () => {
  try {
    const res = await request.get('/system/stats', null, {
      showDefaultMsg: false,
      redirectOn401: false,
      showAuthExpiredMsg: true,
      authExpiredMsg: '登录已失效，已切换为未登录状态'
    })
    stats.value = res || {
      bookCount: 0,
      categoryCount: 0,
      borrowCount: 0,
      userCount: 0
    }
  } catch (error) {
    console.error('获取统计数据失败:', error)
    
    stats.value = {
      bookCount: 256,
      categoryCount: 12,
      borrowCount: 384,
      userCount: 128
    }
  }
}

const categories = ref([]);
const categoriesLoading = ref(false);

const fetchCategories = async () => {
  categoriesLoading.value = true;
  try {
    await request.get("/book/category/with-books?limit=6", null, {
      showDefaultMsg: false,
      redirectOn401: false,
      showAuthExpiredMsg: true,
      authExpiredMsg: '登录已失效，已切换为未登录状态',
      onSuccess: (res) => {
        categories.value = (res || []).slice(0, 6);
      },
    });
  } catch (error) {
    console.error("获取分类数据失败:", error);
  } finally {
    categoriesLoading.value = false;
  }
};

const hotBooks = ref([]);
const hotBooksLoading = ref(false);
const activeHotBookIndex = ref(0);
let hotBooksAutoPlayTimer = null;

const normalizeHotBookIndex = (index) => {
  const total = hotBooks.value.length;
  if (!total) {
    return 0;
  }
  return (index + total) % total;
};

const getHotBookRelativeIndex = (index) => {
  const total = hotBooks.value.length;
  if (!total) {
    return 0;
  }

  let offset = index - activeHotBookIndex.value;
  if (offset > total / 2) {
    offset -= total;
  } else if (offset < -total / 2) {
    offset += total;
  }
  return offset;
};

const getHotBookCardClass = (index) => {
  const offset = getHotBookRelativeIndex(index);
  if (offset === 0) {
    return 'is-active';
  }
  if (offset === -3) {
    return 'is-edge-prev';
  }
  if (offset === -2) {
    return 'is-far-prev';
  }
  if (offset === -1) {
    return 'is-prev';
  }
  if (offset === 1) {
    return 'is-next';
  }
  if (offset === 2) {
    return 'is-far-next';
  }
  if (offset === 3) {
    return 'is-edge-next';
  }
  return 'is-hidden';
};

const clearHotBooksAutoPlay = () => {
  if (hotBooksAutoPlayTimer) {
    window.clearInterval(hotBooksAutoPlayTimer);
    hotBooksAutoPlayTimer = null;
  }
};

const startHotBooksAutoPlay = () => {
  clearHotBooksAutoPlay();
  if (hotBooks.value.length <= 1) {
    return;
  }
  hotBooksAutoPlayTimer = window.setInterval(() => {
    activeHotBookIndex.value = normalizeHotBookIndex(activeHotBookIndex.value + 1);
  }, 4800);
};

const pauseHotBooksAutoPlay = () => {
  clearHotBooksAutoPlay();
};

const setActiveHotBook = (index) => {
  activeHotBookIndex.value = normalizeHotBookIndex(index);
  startHotBooksAutoPlay();
};

const goHotBooks = (direction) => {
  activeHotBookIndex.value = normalizeHotBookIndex(
    activeHotBookIndex.value + (direction === 'next' ? 1 : -1)
  );
  startHotBooksAutoPlay();
};

const handleHotBookCardClick = (index) => {
  if (index === activeHotBookIndex.value) {
    viewBookDetail(hotBooks.value[index].id);
    return;
  }
  setActiveHotBook(index);
};

const fetchHotBooks = async () => {
  hotBooksLoading.value = true;
  try {
    await request.get("/book/hot?limit=12", null, {
      showDefaultMsg: false,
      redirectOn401: false,
      showAuthExpiredMsg: true,
      authExpiredMsg: '登录已失效，已切换为未登录状态',
      onSuccess: (res) => {
        hotBooks.value = (res || []).map(book => ({
          ...book,
          avgScore: book.avgScore || 0,
          status: Math.random() > 0.3 ? 1 : 0 
        }));
        activeHotBookIndex.value = 0;
        startHotBooksAutoPlay();
      },
    });
  } catch (error) {
    console.error("获取热门图书失败:", error);
  } finally {
    hotBooksLoading.value = false;
  }
};

const recommendations = ref([]);
const recommendationsLoading = ref(false);

const fetchRecommendations = async () => {
  if (!isLoggedIn.value) return;

  const userId = userStore.userInfo?.id;
  if (!userId) return;

  recommendationsLoading.value = true;
  try {
    await request.get(`/recommendation/hybrid?userId=${userId}&limit=10`, null, {
      showDefaultMsg: false,
      redirectOn401: false,
      showAuthExpiredMsg: true,
      authExpiredMsg: '登录已失效，已切换为未登录状态',
      onSuccess: (res) => {
        recommendations.value = (res || []).map(item => ({
          ...item,
          avgScore: item.avgScore || 3.5 
        }));
      },
    });
  } catch (error) {
    console.error("获取推荐图书失败:", error);
  } finally {
    recommendationsLoading.value = false;
  }
};

const getRecommendationTypeClass = (type) => {
  switch (type) {
    case 1: return 'badge-user-cf';
    case 2: return 'badge-item-cf';
    case 3: return 'badge-content';
    case 4: return 'badge-hot';
    case 5: return 'badge-new';
    case 6: return 'badge-similar';
    default: return '';
  }
};

const viewBookDetail = (bookId) => {
  router.push(`/book/detail/${bookId}`);
};

const showBackToTop = ref(false);

const handleScroll = () => {
  showBackToTop.value = window.scrollY > 300;
};

const scrollToTop = () => {
  window.scrollTo({
    top: 0,
    behavior: 'smooth'
  });
};

const navigateToCategory = (categoryId) => {
  router.push({
    path: '/book/list',
    query: { categoryId: categoryId }
  });
};

onMounted(() => {
  fetchStats();
  fetchCategories();
  fetchHotBooks();
  fetchRecommendations();

  window.addEventListener('scroll', handleScroll);
});

onBeforeUnmount(() => {
  clearHotBooksAutoPlay();
  window.removeEventListener('scroll', handleScroll);
});
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;
@use '@/assets/style/mixins' as *;

.home-container {
  min-height: 100vh;
  background: linear-gradient(135deg, $color-bg-page 0%, $color-bg-subtle 100%);
  position: relative;
  padding-bottom: $space-2xl;
}

.main-content {
  max-width: 1280px;
  margin: 0 auto;
  padding: $space-lg;
  display: flex;
  flex-direction: column;
  gap: $space-xl;
}

.hero-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  margin: $space-lg 0 $space-xl;

  .hero-content {
    max-width: 700px;
    margin-bottom: $space-xl;

    .hero-eyebrow {
      display: inline-flex;
      align-items: center;
      margin-bottom: $space-md;
      padding: 6px 12px;
      border-radius: $radius-full;
      background: rgba($color-primary, 0.08);
      color: $color-primary;
      font-size: $text-sm;
      font-weight: 600;
      letter-spacing: 0.04em;
    }

    .hero-title {
      font-size: $text-3xl;
      font-weight: 700;
      margin-bottom: $space-md;
      background: linear-gradient(45deg, $color-primary-light, $color-primary-dark);
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
    }

    .hero-subtitle {
      font-size: $text-lg;
      color: $color-text-secondary;
      margin-bottom: $space-lg;
      line-height: 1.5;
    }

    .hero-actions {
      display: flex;
      justify-content: center;
      gap: $space-md;

      .primary-action,
      .secondary-action {
        min-width: 150px;
        height: 48px;
        font-size: $text-md;
        border-radius: $radius-full;
        display: flex;
        align-items: center;
        justify-content: center;
        gap: $space-sm;
        transition: all $duration-normal $ease-default;

        .el-icon {
          font-size: $text-md;
        }
      }

      .primary-action {
        @include btn-primary;
        border-radius: $radius-full;
      }

      .secondary-action {
        border: 2px solid $color-primary;
        color: $color-primary;

        &:hover {
          background-color: rgba($color-primary, 0.08);
          transform: translateY(-1px);
        }
      }
    }

  }
}

.stats-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: $space-lg;
  width: 100%;
  max-width: 1200px;
  margin: $space-xl auto 0;
  padding: 0 $space-lg;

  @media (max-width: 1200px) {
    grid-template-columns: repeat(2, 1fr);
  }

  @media (max-width: 768px) {
    grid-template-columns: 1fr;
  }

  .stat-card {
    @include card;
    display: flex;
    align-items: center;
    padding: $space-lg;
    @include glass(0.92);

    .stat-icon {
      width: 60px;
      height: 60px;
      display: flex;
      align-items: center;
      justify-content: center;
      border-radius: $radius-lg;
      margin-right: $space-lg;
      transition: all $duration-normal $ease-default;

      .el-icon {
        font-size: 30px;
        transition: all $duration-normal $ease-default;
      }
    }

    .stat-content {
      flex: 1;

      .stat-number {
        font-size: $text-2xl;
        font-weight: 700;
        margin-bottom: $space-sm;
        background: linear-gradient(135deg, $color-primary-light, $color-primary-dark);
        -webkit-background-clip: text;
        -webkit-text-fill-color: transparent;
      }

      .stat-label {
        font-size: $text-sm;
        color: $color-text-secondary;
        font-weight: 500;
      }
    }

    &:nth-child(1) .stat-icon {
      background-color: rgba($color-primary, 0.1);

      .el-icon {
        color: $color-primary;
      }
    }

    &:nth-child(2) .stat-icon {
      background-color: rgba($color-success, 0.1);

      .el-icon {
        color: $color-success;
      }
    }

    &:nth-child(3) .stat-icon {
      background-color: rgba($color-warning, 0.1);

      .el-icon {
        color: $color-warning;
      }
    }

    &:nth-child(4) .stat-icon {
      background-color: rgba($color-danger, 0.1);

      .el-icon {
        color: $color-danger;
      }
    }

    &:hover {
      transform: translateY(-2px);

      .stat-icon {
        transform: scale(1.1);
      }
    }
  }
}

.section-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: $space-lg;
  padding-bottom: $space-sm;
  border-bottom: 1px solid rgba($color-primary, 0.08);

  h2 {
    position: relative;
    margin: 0;
    padding-left: 0;
    border-left: none;
    box-shadow: none;
    font-size: $text-lg;
    font-weight: 700;
    color: $color-text-primary;
    line-height: 1.3;
    letter-spacing: 0.01em;

    &::after {
      content: '';
      position: absolute;
      left: 0;
      bottom: -$space-sm;
      width: 42px;
      height: 3px;
      border-radius: $radius-full;
      background: linear-gradient(90deg, $color-primary, rgba($color-accent, 0.72));
    }
  }

  .view-all {
    display: flex;
    align-items: center;
    color: $color-primary;
    font-size: $text-sm;
    font-weight: 500;
    text-decoration: none;
    transition: all $duration-fast $ease-default;

    .el-icon {
      margin-left: $space-xs;
      transition: all $duration-fast $ease-default;
    }

    &:hover {
      color: $color-primary-dark;

      .el-icon {
        transform: translateX(4px);
      }
    }
  }

  .recommendation-description {
    font-size: $text-sm;
    color: $color-text-secondary;
    margin-left: $space-md;
  }
}

.loading-skeleton {
  padding: $space-lg;
  border-radius: $radius-lg;
  background-color: $color-bg-card;
  box-shadow: $shadow-sm;
}

.categories-section {
  .categories-wrapper {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
    gap: $space-lg;
  }

  .category-card {
    @include card;
    display: flex;
    align-items: center;
    padding: $space-lg;
    cursor: pointer;

    .category-icon {
      width: 50px;
      height: 50px;
      border-radius: $radius-md;
      background-color: $color-primary-lighter;
      display: flex;
      align-items: center;
      justify-content: center;
      margin-right: $space-md;

      .el-icon {
        font-size: $text-xl;
        color: $color-primary;
      }
    }

    .category-info {
      flex: 1;

      .category-name {
        font-size: $text-md;
        font-weight: 500;
        color: $color-text-primary;
        margin: 0 0 $space-xs;
      }

      .category-count {
        font-size: $text-base;
        color: $color-text-secondary;
      }
    }

    .category-arrow {
      font-size: $text-md;
      color: $color-text-tertiary;
      transition: all $duration-fast $ease-default;
    }

    &:hover .category-arrow {
      transform: translateX(5px);
      color: $color-primary;
    }
  }
}

.featured-books {
  .books-carousel {
    position: relative;
    min-height: 500px;
  }

  .stage-carousel {
    position: relative;
    padding: $space-sm 36px $space-xl;
    border-radius: calc($radius-xl + 4px);
    background:
      radial-gradient(circle at top, rgba($color-primary, 0.08), transparent 38%),
      linear-gradient(180deg, rgba(255, 255, 255, 0.78) 0%, rgba(255, 255, 255, 0.46) 100%);
    border: 1px solid rgba($color-primary, 0.08);
    overflow: hidden;

    &::before {
      content: '';
      position: absolute;
      inset: 20px 16%;
      border-radius: 50%;
      background: radial-gradient(circle, rgba($color-primary-light, 0.12), transparent 70%);
      filter: blur(24px);
      pointer-events: none;
    }
  }

  .carousel-stage {
    position: relative;
    height: 380px;
    perspective: 1600px;
  }

  .stage-card {
    position: absolute;
    top: 50%;
    left: 50%;
    width: 244px;
    border-radius: calc($radius-xl + 2px);
    overflow: hidden;
    cursor: pointer;
    background: rgba(255, 255, 255, 0.86);
    border: 1px solid rgba(255, 255, 255, 0.52);
    box-shadow: 0 20px 50px rgba(15, 23, 42, 0.12);
    transition:
      transform 420ms cubic-bezier(0.22, 1, 0.36, 1),
      opacity 320ms ease,
      box-shadow 320ms ease,
      filter 320ms ease;
    transform-origin: center center;
    backdrop-filter: blur(18px);

    &.is-active {
      z-index: 3;
      opacity: 1;
      transform: translate(-50%, -50%) scale(0.95);
      box-shadow: 0 20px 48px rgba(37, 99, 235, 0.14);

      .stage-cover img {
        transform: scale(1.01);
      }
    }

    &.is-prev {
      z-index: 2;
      opacity: 0.84;
      transform: translate(calc(-50% - 138px), -49%) scale(0.82) rotateY(9deg);
      filter: saturate(0.82);
    }

    &.is-next {
      z-index: 2;
      opacity: 0.84;
      transform: translate(calc(-50% + 138px), -49%) scale(0.82) rotateY(-9deg);
      filter: saturate(0.82);
    }

    &.is-far-prev {
      z-index: 1;
      opacity: 0.58;
      transform: translate(calc(-50% - 250px), -49%) scale(0.72) rotateY(13deg);
      filter: saturate(0.72);
    }

    &.is-far-next {
      z-index: 1;
      opacity: 0.58;
      transform: translate(calc(-50% + 250px), -49%) scale(0.72) rotateY(-13deg);
      filter: saturate(0.82);
    }

    &.is-edge-prev {
      z-index: 0;
      opacity: 0.32;
      transform: translate(calc(-50% - 330px), -49%) scale(0.62) rotateY(16deg);
      filter: saturate(0.58);
    }

    &.is-edge-next {
      z-index: 0;
      opacity: 0.32;
      transform: translate(calc(-50% + 330px), -49%) scale(0.62) rotateY(-16deg);
      filter: saturate(0.58);
    }

    &.is-hidden {
      z-index: 1;
      opacity: 0;
      pointer-events: none;
      transform: translate(-50%, -50%) scale(0.72);
    }

    &:hover {
      box-shadow: 0 24px 56px rgba(37, 99, 235, 0.2);
    }

    &.is-active:hover {
      transform: translate(-50%, calc(-50% - 4px)) scale(0.965);

      .stage-cover img {
        transform: scale(1.035);
      }

      .stage-badge {
        transform: translateY(-2px);
      }

      .stage-title {
        color: $color-primary-dark;
      }
    }

    &.is-prev:hover {
      transform: translate(calc(-50% - 138px), calc(-49% - 3px)) scale(0.835) rotateY(8deg);
    }

    &.is-next:hover {
      transform: translate(calc(-50% + 138px), calc(-49% - 3px)) scale(0.835) rotateY(-8deg);
    }

    &.is-far-prev:hover {
      transform: translate(calc(-50% - 250px), calc(-49% - 2px)) scale(0.735) rotateY(12deg);
    }

    &.is-far-next:hover {
      transform: translate(calc(-50% + 250px), calc(-49% - 2px)) scale(0.735) rotateY(-12deg);
    }
  }

  .stage-cover {
    position: relative;
    height: 196px;
    overflow: hidden;

    img {
      width: 100%;
      height: 100%;
      object-fit: cover;
      transition: transform 420ms cubic-bezier(0.22, 1, 0.36, 1);
    }
  }

  .stage-cover-overlay {
    position: absolute;
    inset: auto 0 0;
    height: 55%;
    background: linear-gradient(180deg, transparent 0%, rgba(15, 23, 42, 0.16) 100%);
    transition: opacity 260ms cubic-bezier(0.22, 1, 0.36, 1);
  }

  .stage-badge {
    position: absolute;
    top: $space-md;
    right: $space-md;
    padding: 6px 12px;
    border-radius: $radius-full;
    font-size: $text-xs;
    font-weight: 600;
    color: $color-text-inverse;
    background: rgba($color-danger, 0.92);
    box-shadow: 0 10px 18px rgba($color-danger, 0.22);
    transition: transform 260ms cubic-bezier(0.22, 1, 0.36, 1), box-shadow 260ms cubic-bezier(0.22, 1, 0.36, 1);

    &.available {
      background: rgba($color-success, 0.92);
      box-shadow: 0 10px 18px rgba($color-success, 0.22);
    }
  }

  .stage-content {
    padding: $space-md;
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .stage-meta-top {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: $space-sm;
  }

  .stage-chip,
  .stage-borrow-count {
    display: inline-flex;
    align-items: center;
    gap: $space-xs;
    min-width: 0;
    font-size: $text-xs;
    color: $color-text-secondary;
  }

  .stage-chip {
    padding: 4px 10px;
    border-radius: $radius-full;
    background: rgba($color-primary, 0.08);
    color: $color-primary-dark;
    font-weight: 600;
  }

  .stage-title {
    margin: 0;
    font-size: clamp(1.05rem, 1rem + 0.18vw, 1.2rem);
    font-weight: 700;
    color: $color-text-primary;
    letter-spacing: 0.01em;
    @include line-clamp(1);
    transition: color 220ms cubic-bezier(0.22, 1, 0.36, 1), transform 220ms cubic-bezier(0.22, 1, 0.36, 1);
  }

  .stage-author {
    margin: 0;
    font-size: $text-xs;
    color: $color-text-secondary;
    @include line-clamp(1);
  }

  .stage-rating-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: $space-sm;
    margin-top: $space-xs;

    .book-rate {
      font-size: $text-xs;

      :deep(.el-rate__item) {
        margin-right: 1px;
      }
    }
  }

  .stage-rating-value {
    font-size: $text-xs;
    font-weight: 700;
    color: $color-primary-dark;
  }

  .carousel-control {
    position: absolute;
    top: 50%;
    z-index: 4;
    width: 52px;
    height: 52px;
    border: none;
    border-radius: 50%;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    color: $color-primary;
    background: rgba(255, 255, 255, 0.88);
    box-shadow: 0 14px 30px rgba(15, 23, 42, 0.1);
    transform: translateY(-50%);
    transition: transform $duration-fast $ease-default, box-shadow $duration-fast $ease-default,
      background-color $duration-fast $ease-default;

    &.prev {
      left: $space-lg;
    }

    &.next {
      right: $space-lg;
    }

    &:hover {
      transform: translateY(calc(-50% - 2px));
      background: rgba(255, 255, 255, 0.96);
      box-shadow: 0 18px 34px rgba(37, 99, 235, 0.18);
    }

    .el-icon {
      font-size: $text-lg;
    }
  }

  .carousel-footer {
    position: relative;
    z-index: 4;
    display: flex;
    align-items: center;
    justify-content: center;
    margin-top: $space-xl;
  }

  .carousel-dots {
    display: inline-flex;
    align-items: center;
    gap: $space-xs;
  }

  .carousel-dot {
    width: 8px;
    height: 8px;
    padding: 0;
    border: none;
    border-radius: 999px;
    background: rgba($color-primary, 0.18);
    transition: width $duration-fast $ease-default, background-color $duration-fast $ease-default,
      transform $duration-fast $ease-default;

    &.active {
      width: 20px;
      background: $color-primary;
    }

    &:hover {
      transform: scale(1.08);
    }
  }

  @media (prefers-reduced-motion: reduce) {
    .stage-card,
    .stage-cover img,
    .stage-cover-overlay,
    .stage-badge,
    .stage-title,
    .carousel-control,
    .carousel-dot,
    .recommendation-card,
    .recommendation-card::before,
    .recommendation-cover::after,
    .recommendation-cover img,
    .recommendation-badge,
    .recommendation-title,
    .rating-value {
      transition: none !important;
    }
  }
}

.recommendations-section {
  margin-bottom: $space-lg;

  .recommendation-cards {
    display: grid;
    grid-template-columns: repeat(5, minmax(0, 1fr));
    gap: $space-lg;
    padding: $space-sm 0;

    @media (max-width: 1400px) {
      grid-template-columns: repeat(4, minmax(0, 1fr));
    }

    @media (max-width: 1100px) {
      grid-template-columns: repeat(3, minmax(0, 1fr));
    }

    @media (max-width: 768px) {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }

    @media (max-width: 520px) {
      grid-template-columns: 1fr;
      gap: $space-md;
    }
  }

  .recommendation-card {
    @include card;
    min-width: 0;
    cursor: pointer;
    position: relative;
    overflow: hidden;
    transition: transform 320ms cubic-bezier(0.22, 1, 0.36, 1), box-shadow 320ms cubic-bezier(0.22, 1, 0.36, 1),
      border-color 320ms cubic-bezier(0.22, 1, 0.36, 1);

    &::before {
      content: '';
      position: absolute;
      inset: 0;
      background: linear-gradient(180deg, rgba(255, 255, 255, 0) 0%, rgba($color-primary, 0.08) 100%);
      opacity: 0;
      transition: opacity 300ms cubic-bezier(0.22, 1, 0.36, 1);
      pointer-events: none;
    }

    .recommendation-cover {
      position: relative;
      height: 280px;
      overflow: hidden;

      &::after {
        content: '';
        position: absolute;
        inset: auto 0 0;
        height: 42%;
        background: linear-gradient(180deg, transparent 0%, rgba(15, 23, 42, 0.12) 100%);
        opacity: 0.7;
        transition: opacity 300ms cubic-bezier(0.22, 1, 0.36, 1);
      }

      img {
        width: 100%;
        height: 100%;
        object-fit: cover;
        transition: transform 360ms cubic-bezier(0.22, 1, 0.36, 1), filter 360ms cubic-bezier(0.22, 1, 0.36, 1);
      }

      .recommendation-badge {
        position: absolute;
        top: $space-sm;
        right: $space-sm;
        padding: 3px $space-sm;
        border-radius: $radius-sm;
        font-size: $text-xs;
        color: $color-text-inverse;
        background-color: $color-accent;
        transition: transform 260ms cubic-bezier(0.22, 1, 0.36, 1), box-shadow 260ms cubic-bezier(0.22, 1, 0.36, 1);

        &.badge-user-cf {
          background-color: $color-primary-light;
        }

        &.badge-item-cf {
          background-color: $color-success;
        }

        &.badge-content {
          background-color: $color-accent;
        }

        &.badge-hot {
          background-color: $color-danger;
        }

        &.badge-new {
          background-color: $color-warning;
        }

        &.badge-similar {
          background-color: $color-primary-dark;
        }
      }
    }

    .recommendation-info {
      padding: $space-md;
      position: relative;
      z-index: 1;

      .recommendation-title {
        font-size: $text-md;
        font-weight: 500;
        color: $color-text-primary;
        margin: 0 0 $space-xs;
        @include line-clamp(1);
        transition: color 240ms cubic-bezier(0.22, 1, 0.36, 1), transform 240ms cubic-bezier(0.22, 1, 0.36, 1);
      }

      .recommendation-author {
        font-size: $text-base;
        color: $color-text-secondary;
        margin: 0 0 $space-sm;
        @include line-clamp(1);
      }

      .recommendation-rating {
        display: flex;
        align-items: center;

        .rating-stars {
          margin-right: $space-sm;
        }

        .rating-value {
          font-size: $text-base;
          font-weight: 500;
          color: $color-text-primary;
          transition: color 240ms cubic-bezier(0.22, 1, 0.36, 1);
        }
      }
    }

    &:hover {
      transform: translateY(-8px);
      border-color: rgba($color-primary, 0.18);
      box-shadow: 0 24px 48px rgba(15, 23, 42, 0.14);

      &::before {
        opacity: 1;
      }

      .recommendation-cover {
        &::after {
          opacity: 0.95;
        }

        img {
          transform: scale(1.045);
          filter: saturate(1.04);
        }
      }

      .recommendation-badge {
        transform: translateY(-2px);
        box-shadow: 0 12px 22px rgba(15, 23, 42, 0.14);
      }

      .recommendation-title {
        color: $color-primary-dark;
        transform: translateY(-1px);
      }

      .rating-value {
        color: $color-primary;
      }
    }
  }

  .view-more-recommendations {
    display: flex;
    justify-content: center;
    margin-top: $space-lg;

    .el-button {
      font-size: $text-sm;
      padding: $space-md $space-lg;
      border-radius: $radius-full;

      .el-icon {
        margin-left: $space-xs;
        transition: all $duration-fast $ease-default;
      }

      &:hover .el-icon {
        transform: translateX(4px);
      }
    }
  }

  .recommendation-skeleton {
    display: flex;
    gap: $space-lg;
    padding: $space-sm 0;

    .recommendation-card-skeleton {
      width: 220px;
      height: 320px;
      flex: 0 0 auto;
    }
  }
}

.tech-rate {
  --el-rate-fill-color: #{$color-warning};
  --el-rate-disabled-void-color: #{rgba($color-text-tertiary, 0.35)};
  --el-rate-void-color: #{rgba($color-text-tertiary, 0.35)};
}

.login-prompt-section {
  .login-prompt-card {
    @include glass;
    text-align: center;
    padding: $space-xl $space-lg;
    border-radius: $radius-lg;
    box-shadow: $shadow-md;

    h2 {
      font-size: $text-xl;
      color: $color-text-primary;
      margin-bottom: $space-md;
    }

    p {
      font-size: $text-md;
      color: $color-text-secondary;
      margin-bottom: $space-lg;
      max-width: 500px;
      margin-left: auto;
      margin-right: auto;
    }

    .el-button {
      min-width: 150px;
      height: 44px;
      font-size: $text-md;
      border-radius: $radius-full;
      @include btn-primary;
      border-radius: $radius-full;

      &:hover {
        transform: translateY(-1px);
        box-shadow: 0 6px 16px rgba($color-primary, 0.3);
      }
    }
  }
}

.floating-action-button {
  position: fixed;
  bottom: $space-lg;
  right: $space-lg;
  z-index: 90;

  .back-to-top {
    width: 50px;
    height: 50px;
    @include btn-primary;
    border-radius: 50%;
    opacity: 0;

    &:hover {
      transform: translateY(-2px);
      box-shadow: 0 8px 20px rgba($color-primary, 0.35);
    }

    .el-icon {
      font-size: $text-lg;
    }
  }
}

.empty-recommendations {
  background-color: $color-bg-card;
  border-radius: $radius-lg;
  padding: $space-lg;
  text-align: center;
  box-shadow: $shadow-sm;
}

@media (max-width: 992px) {
  .hero-section .hero-content .hero-title {
    font-size: 36px;
  }

  .categories-section .categories-wrapper {
    grid-template-columns: repeat(auto-fill, minmax(250px, 1fr));
  }

  .featured-books {
    .stage-carousel {
      padding-left: 44px;
      padding-right: 44px;
    }

    .stage-card {
      width: 220px;

      &.is-edge-prev,
      &.is-edge-next,
      &.is-far-prev,
      &.is-far-next {
        display: none;
      }

      &.is-prev {
        transform: translate(calc(-50% - 126px), -49%) scale(0.8);
      }

      &.is-next {
        transform: translate(calc(-50% + 126px), -49%) scale(0.8);
      }
    }
  }
}

@media (max-width: 768px) {
  .hero-section .hero-content {
    .hero-title {
      font-size: 32px;
    }

    .hero-subtitle {
      font-size: $text-md;
    }

    .hero-actions {
      flex-direction: column;
      width: 100%;

      .primary-action,
      .secondary-action {
        width: 100%;
      }
    }

  }

  .section-title {
    flex-direction: column;
    align-items: flex-start;
    gap: $space-sm;

    .recommendation-description {
      margin-left: 0;
      margin-top: $space-xs;
    }
  }

  .categories-section .categories-wrapper {
    grid-template-columns: 1fr;
  }

  .featured-books {
    .books-carousel {
      min-height: 500px;
    }

    .stage-carousel {
      padding: $space-md 0 $space-xl;
      background: transparent;
      border: none;

      &::before {
        display: none;
      }
    }

    .carousel-stage {
      height: auto;
      display: flex;
      justify-content: center;
    }

    .stage-card {
      position: relative;
      top: auto;
      left: auto;
      width: min(100%, 360px);
      transform: none !important;

      &.is-prev,
      &.is-next,
      &.is-far-prev,
      &.is-far-next,
      &.is-hidden {
        display: none;
      }
    }

    .carousel-control {
      top: 170px;
    }

    .carousel-footer {
      flex-direction: column;
      align-items: stretch;
    }
  }
}

@media (max-width: 480px) {
  .hero-section .hero-content .hero-title {
    font-size: 28px;
  }

  .featured-books {
    .carousel-control {
      width: 44px;
      height: 44px;

      &.prev {
        left: 0;
      }

      &.next {
        right: 0;
      }
    }

    .stage-content {
      padding: $space-md;
    }

    .stage-meta-top,
    .stage-rating-row {
      flex-direction: column;
      align-items: flex-start;
    }
  }

  .floating-action-button {
    bottom: $space-lg;
    right: $space-lg;

    .back-to-top {
      width: 45px;
      height: 45px;
    }
  }
}
</style>
