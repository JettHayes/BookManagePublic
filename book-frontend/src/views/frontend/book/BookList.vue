<!-- Frontend component for BookList. -->
<template>
  <div class="book-list-container">
    
    <div class="top-section">
      <div class="search-wrapper">
        <el-input v-model="searchForm.keyword" placeholder="搜索书名、作者或关键词" :prefix-icon="Search" clearable
          @keyup.enter="handleSearch">
          <template #append>
            <el-button @click="handleSearch">
              <el-icon>
                <Search />
              </el-icon>
            </el-button>
          </template>
        </el-input>
      </div>

      <div class="sort-wrapper">
        <div class="total-label">
          <span class="total-icon">
            <el-icon>
              <Collection />
            </el-icon>
          </span>
          <span class="total-text">图书</span>
          <span class="total-count">{{ total }}</span>
        </div>

        <div class="sort-options">
          <span class="sort-label">排序:</span>
          <div class="sort-buttons">
            <button v-for="option in sortOptions" :key="option.value"
              :class="['sort-btn', { active: sortOption === option.value }]"
              @click="sortOption = option.value; handleSortChange()">
              {{ option.label }}
            </button>
          </div>
          <div class="sort-hint" v-if="sortOption === 'borrowedCount'">
            <el-icon>
              <InfoFilled />
            </el-icon>
            <span>默认按借阅人气排序</span>
          </div>
          <div class="sort-hint" v-if="sortOption === 'avgScore'">
            <el-icon>
              <InfoFilled />
            </el-icon>
            <span>按评分从高到低排序</span>
          </div>
          <div class="sort-hint" v-if="sortOption === 'createTime'">
            <el-icon>
              <InfoFilled />
            </el-icon>
            <span>按上架时间从新到旧排序</span>
          </div>
        </div>
      </div>
    </div>

    
    <div class="main-content-section">
      
      <div class="category-sidebar">
        <div class="category-header">
          <el-icon>
            <Menu />
          </el-icon>
          <span>图书分类</span>
        </div>

        <div class="category-tree-wrapper">
          <el-tree ref="categoryTreeRef" :data="categoryTree" :props="{ label: 'name', children: 'children' }"
            @node-click="handleCategorySelect" :expand-on-click-node="false" :highlight-current="true" node-key="id"
            :default-expanded-keys="[null]" :current-node-key="searchForm.categoryId">
            <template #default="{ node, data }">
              <div class="custom-tree-node">
                <div class="node-info">
                  <el-icon v-if="data.id === null">
                    <Collection />
                  </el-icon>
                  <el-icon v-else-if="!data.children || data.children.length === 0">
                    <Document />
                  </el-icon>
                  <el-icon v-else>
                    <Folder />
                  </el-icon>
                  <span>{{ node.label }}</span>
                </div>
                <span class="node-count" v-if="data.bookCount">{{ data.bookCount }}</span>
              </div>
            </template>
          </el-tree>

          <div class="reset-category">
            <el-button type="primary" text @click="handleResetCategory">
              <el-icon>
                <Refresh />
              </el-icon>
              <span>重置分类</span>
            </el-button>
          </div>
        </div>
      </div>

      
      <div class="book-content">
        <div class="book-grid" v-loading="loading">
          <el-empty v-if="bookList.length === 0" description="暂无相关图书" />

          <div v-else class="book-list">
            <div v-for="book in bookList" :key="book.id" class="book-card">
              <div class="book-card-inner">
                <div class="book-cover" @click="goToDetail(book.id)">
                  <img :src="book.coverUrl ? ('/api' + book.coverUrl) : defaultCover" :alt="book.title" />
                  <div class="book-rating">
                    <el-rate v-model="book.avgScore" disabled score-template="{value}" class="tech-rate" />
                  </div>
                </div>
                <div class="book-info">
                  <h3 class="book-title" @click="goToDetail(book.id)">{{ book.title }}</h3>
                  <div class="book-meta">
                    <span class="book-author">{{ book.author }}</span>
                    <span class="book-category">{{ book.categoryName }}</span>
                    <span class="book-borrowed">已借阅 {{ book.borrowedCount || 0 }} 次</span>
                  </div>
                  <div class="book-actions">
                    <BorrowButton :bookId="book.id" :stock="book.stock" />
                    <CollectionButton :bookId="book.id" />
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="pagination-container">
          <el-pagination background layout="total, prev, pager, next" :total="total" :page-size="searchForm.size"
            :current-page="searchForm.currentPage" @current-change="handlePageChange" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { Search, Menu, Collection, Document, Folder, Refresh, InfoFilled } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';
import request from '@/utils/request';
import CollectionButton from '@/components/CollectionButton.vue';
import BorrowButton from '@/components/BorrowButton.vue';

const router = useRouter();
const route = useRoute();
const categoryTreeRef = ref(null);
const loading = ref(false);
const bookList = ref([]);
const total = ref(0);
const categoryTree = ref([]);
const defaultCover = '/vite.svg';
const sortOption = ref('borrowedCount');

const sortOptions = [
  { label: '借阅最多', value: 'borrowedCount' },
  { label: '评分最高', value: 'avgScore' },
  { label: '最新上架', value: 'createTime' }
];

const searchForm = reactive({
  keyword: '',
  categoryId: null,
  currentPage: 1,
  size: 12
});

onMounted(() => {
  
  const urlParams = new URLSearchParams(window.location.search);
  const orderByParam = urlParams.get('orderBy');
  if (orderByParam && sortOptions.some(option => option.value === orderByParam)) {
    sortOption.value = orderByParam;
  }

  
  const categoryIdParam = route.query.categoryId;
  if (categoryIdParam) {
    searchForm.categoryId = categoryIdParam;
  }

  
  const keywordParam = route.query.keyword;
  if (keywordParam) {
    searchForm.keyword = keywordParam;
  }

  fetchCategories();
  fetchBooks();
});

watch(() => route.query, (newQuery) => {
  let needRefetch = false;

  if (newQuery.orderBy && sortOptions.some(option => option.value === newQuery.orderBy)) {
    sortOption.value = newQuery.orderBy;
    needRefetch = true;
  }

  if (newQuery.categoryId !== undefined && newQuery.categoryId !== searchForm.categoryId) {
    searchForm.categoryId = newQuery.categoryId || null;
    needRefetch = true;
  }

  if (newQuery.keyword !== undefined && newQuery.keyword !== searchForm.keyword) {
    searchForm.keyword = newQuery.keyword || '';
    needRefetch = true;
  }

  if (needRefetch) {
    searchForm.currentPage = 1;
    fetchBooks();
  }
}, { deep: true });

const fetchCategories = async () => {
  try {
    const res = await request.get('/book/category/tree');
    
    const categoriesWithBooks = await request.get('/book/category/with-books');

    
    const processCategories = (categories) => {
      if (!categories || categories.length === 0) return [];

      return categories.map(category => {
        
        const categoryWithCount = categoriesWithBooks.find(item => item.id === category.id);
        const bookCount = categoryWithCount ? categoryWithCount.bookCount : 0;

        return {
          ...category,
          bookCount,
          children: processCategories(category.children)
        };
      });
    };

    const processedCategories = processCategories(res);

    
    categoryTree.value = [
      {
        id: null,
        name: '全部分类',
        children: processedCategories || []
      }
    ];
  } catch (error) {
    console.error('获取分类失败:', error);
    ElMessage.error('获取分类失败');
  }
};

const fetchBooks = async () => {
  loading.value = true;
  try {
    const params = {
      ...searchForm,
      status: 1,
      broadKeyword: true,
      orderBy: sortOption.value  
    };
    const res = await request.get('/book/list', params);
    bookList.value = res.records || [];
    total.value = res.total || 0;
  } catch (error) {
    console.error('获取图书列表失败:', error);
  } finally {
    loading.value = false;
  }
};

const handleSearch = () => {
  searchForm.currentPage = 1;
  updateRouteQuery();
  fetchBooks();
};

const handleCategorySelect = (data) => {
  const hasChildren = Array.isArray(data.children) && data.children.length > 0;
  const hasDirectBooks = Number(data.bookCount || 0) > 0;

  if (hasChildren && !hasDirectBooks) {
    const treeNode = categoryTreeRef.value?.getNode(data.id);
    if (treeNode) {
      treeNode.expanded = !treeNode.expanded;
    }
    return;
  }

  if (searchForm.categoryId !== data.id) {
    searchForm.categoryId = data.id;
    searchForm.currentPage = 1;
    updateRouteQuery();
    fetchBooks();
  }
};

const handleResetCategory = () => {
  searchForm.categoryId = null;
  searchForm.currentPage = 1;
  updateRouteQuery();
  fetchBooks();
};

const updateRouteQuery = () => {
  const query = { ...route.query };

  
  if (searchForm.categoryId) {
    query.categoryId = searchForm.categoryId;
  } else {
    delete query.categoryId;
  }

  
  if (searchForm.keyword) {
    query.keyword = searchForm.keyword;
  } else {
    delete query.keyword;
  }

  
  query.orderBy = sortOption.value;

  router.push({ query });
};

const handleSortChange = () => {
  searchForm.currentPage = 1;
  updateRouteQuery();
  fetchBooks();
};

const handlePageChange = (page) => {
  searchForm.currentPage = page;
  fetchBooks();
};

const goToDetail = (id) => {
  router.push(`/book/detail/${id}`);
};
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;
@use '@/assets/style/mixins' as *;

.book-list-container {
  max-width: 1280px;
  margin: 0 auto;
  padding: $space-lg;
  background-color: transparent;
  min-height: calc(100vh - 60px);
}

.tech-rate {
  --el-rate-fill-color: #{$color-warning};
  --el-rate-disabled-void-color: #{rgba($color-text-tertiary, 0.35)};
  --el-rate-void-color: #{rgba($color-text-tertiary, 0.35)};
}

.top-section {
  margin-bottom: $space-lg;

  .search-wrapper {
    margin-bottom: $space-lg;

    .el-input {
      :deep(.el-input__wrapper) {
        border-radius: $radius-full;
        padding-left: $space-sm;
        box-shadow: $shadow-sm;
        transition: all $duration-fast $ease-default;
        border: none;

        &:hover,
        &:focus-within {
          box-shadow: 0 4px 12px rgba($color-primary, 0.15);
        }
      }

      :deep(.el-input__inner) {
        font-size: $text-sm;
        height: 44px;
      }

      :deep(.el-input-group__append) {
        border-top-right-radius: $radius-full;
        border-bottom-right-radius: $radius-full;
        padding: 0;
        background-color: transparent;
        border: none;
        box-shadow: none;
      }

      :deep(.el-button) {
        height: 44px;
        width: 44px;
        border-radius: 50%;
        color: $color-text-inverse;
        padding: 0;
        margin: 0 4px;
        background: linear-gradient(45deg, $color-primary, $color-primary-dark);
        border: none;
        box-shadow: 0 3px 6px rgba($color-primary, 0.2);
        transition: all $duration-normal $ease-default;

        &:hover {
          transform: translateY(-2px);
          box-shadow: 0 5px 12px rgba($color-primary, 0.3);
        }

        .el-icon {
          font-size: 18px;
        }
      }
    }
  }

  .sort-wrapper {
    @include card;
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: $space-md $space-lg;

    @media (max-width: 768px) {
      flex-direction: column;
      align-items: flex-start;

      .total-label {
        margin-bottom: $space-md;
      }
    }

    .total-label {
      display: flex;
      align-items: center;

      .total-icon {
        display: flex;
        align-items: center;
        justify-content: center;
        width: 36px;
        height: 36px;
        border-radius: 50%;
        background-color: $color-primary-lighter;
        margin-right: $space-md;

        .el-icon {
          font-size: 20px;
          color: $color-primary;
        }
      }

      .total-text {
        font-size: $text-md;
        font-weight: 500;
        color: $color-text-primary;
        margin-right: $space-sm;
      }

      .total-count {
        background-color: $color-primary-lighter;
        color: $color-primary;
        font-size: $text-sm;
        font-weight: 600;
        padding: $space-xs $space-md;
        border-radius: $radius-full;
      }
    }

    .sort-options {
      display: flex;
      align-items: center;
      flex-wrap: wrap;

      .sort-label {
        margin-right: $space-md;
        font-size: $text-sm;
        font-weight: 500;
        color: $color-text-primary;
      }

      .sort-buttons {
        display: flex;
        align-items: center;
        gap: $space-lg;
        margin-right: $space-md;

        .sort-btn {
          background: none;
          border: none;
          padding: 0;
          font: inherit;
          cursor: pointer;
          outline: inherit;
          color: $color-text-secondary;
          font-size: $text-sm;
          font-weight: 500;
          line-height: 1;
          transition: color $duration-normal $ease-default, transform $duration-normal $ease-default;
          position: relative;
          height: 28px;
          display: inline-flex;
          align-items: center;

          &:after {
            content: '';
            position: absolute;
            bottom: 0;
            left: 0;
            width: 0;
            height: 2px;
            background: linear-gradient(45deg, $color-primary, $color-primary-dark);
            transition: width $duration-normal $ease-default;
          }

          &:hover {
            color: $color-primary;
            transform: translateY(-1px);
          }

          &.active {
            color: $color-primary;

            &:after {
              width: 100%;
            }
          }
        }
      }

      .sort-hint {
        display: flex;
        align-items: center;
        font-size: $text-sm;
        color: $color-warning;
        margin-left: $space-md;
        line-height: 1;

        .el-icon {
          margin-right: $space-xs;
          font-size: $text-base;
        }
      }

      @media (max-width: 768px) {
        width: 100%;
        overflow-x: auto;
        white-space: nowrap;
        padding-bottom: $space-xs;

        .sort-hint {
          margin-top: $space-xs;
          margin-left: 0;
        }
      }
    }
  }
}

.main-content-section {
  display: grid;
  grid-template-columns: 250px 1fr;
  gap: $space-lg;

  @media (max-width: 992px) {
    grid-template-columns: 1fr;
  }

  .category-sidebar {
    @include card;
    overflow: hidden;

    .category-header {
      padding: $space-md $space-lg;
      font-size: $text-md;
      font-weight: 500;
      color: $color-text-primary;
      display: flex;
      align-items: center;
      background: linear-gradient(to right, $color-primary-lighter, $color-bg-card);
      border-bottom: 1px solid $color-border;

      .el-icon {
        margin-right: $space-sm;
        color: $color-primary;
        font-size: 18px;
      }
    }

    .category-tree-wrapper {
      padding: $space-md;

      .el-tree {
        :deep(.el-tree-node__content) {
          height: 38px;
          margin-bottom: 3px;
          border-radius: $radius-sm;
          transition: all $duration-fast $ease-default;

          &:hover {
            background-color: $color-primary-lighter;
          }
        }

        :deep(.el-tree-node.is-current > .el-tree-node__content) {
          background-color: $color-primary-lighter;
          color: $color-primary;
          font-weight: 500;
        }
      }

      .custom-tree-node {
        display: flex;
        justify-content: space-between;
        align-items: center;
        width: 100%;

        .node-info {
          display: flex;
          align-items: center;

          .el-icon {
            margin-right: $space-sm;
            font-size: $text-md;
            color: $color-primary;
          }
        }

        .node-count {
          font-size: $text-xs;
          background-color: $color-bg-page;
          color: $color-text-secondary;
          padding: 2px $space-sm;
          border-radius: $radius-full;
        }
      }

      .reset-category {
        margin-top: $space-lg;
        display: flex;
        justify-content: center;
        padding-top: $space-md;
        border-top: 1px solid $color-border;

        .el-button {
          display: flex;
          align-items: center;
          transition: all $duration-normal $ease-default;

          .el-icon {
            margin-right: $space-xs;
            font-size: $text-md;
          }

          &:hover {
            transform: translateY(-2px);
          }
        }
      }
    }

    @media (max-width: 992px) {
      .category-tree-wrapper {
        max-height: 300px;
        overflow-y: auto;
      }
    }
  }

  .book-content {
    .book-grid {
      min-height: 400px;
    }

    .book-list {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
      gap: $space-lg;
      margin-bottom: $space-lg;

      @media (max-width: 768px) {
        grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
        gap: $space-md;
      }
    }

    .book-card {
      &:hover {
        z-index: 1;
      }

      .book-card-inner {
        @include card;
        height: 100%;
        display: flex;
        flex-direction: column;

        .book-cover {
          position: relative;
          height: 240px;
          overflow: hidden;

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
            padding: $space-lg $space-md $space-sm;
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
            font-size: $text-md;
            font-weight: 500;
            color: $color-text-primary;
            @include line-clamp(1);
            cursor: pointer;
            transition: all $duration-fast $ease-default;

            &:hover {
              color: $color-primary;
            }
          }

          .book-meta {
            margin-bottom: $space-md;

            .book-author,
            .book-category,
            .book-borrowed {
              display: block;
              font-size: $text-base;
              color: $color-text-secondary;
              margin: 4px 0;
              @include line-clamp(1);
              position: relative;
              padding-left: $space-md;

              &::before {
                content: '';
                position: absolute;
                left: 0;
                top: 50%;
                transform: translateY(-50%);
                width: 4px;
                height: 4px;
                border-radius: 50%;
                background-color: $color-bg-subtle;
              }
            }

            .book-borrowed {
              color: $color-accent;

              &::before {
                background-color: $color-accent;
              }
            }
          }

          .book-actions {
            margin-top: auto;
            display: flex;
            gap: $space-sm;

            :deep(.el-button) {
              flex: 1;
              font-size: $text-base;
              border-radius: $radius-full;
              transition: all $duration-normal $ease-default;

              &:hover {
                transform: translateY(-2px);
              }

              &.el-button--primary {
                @include btn-primary;
                border: none;
              }

              &.el-button--small {
                padding: $space-sm $space-md;
                height: 36px;
                font-weight: normal;
              }
            }

            @media (max-width: 768px) {
              flex-direction: column;
              gap: $space-sm;
            }
          }
        }
      }
    }

    .pagination-container {
      display: flex;
      justify-content: center;
      margin: $space-xl 0 $space-lg;
    }
  }
}
</style>
