<!-- Frontend component for UserBorrow. -->
<template>
  <div class="user-borrow-container">
    <div class="page-header">
      <div>
        <h1 class="page-title">我的借阅</h1>
        <p class="page-subtitle">集中查看借阅状态、到期时间和续借操作。</p>
      </div>
      <span class="page-count">共 {{ total }} 条记录</span>
    </div>

    <div class="filter-section">
      <el-tabs v-model="activeTab" @tab-click="handleTabClick" class="custom-tabs">
        <el-tab-pane label="待审核" name="pending"></el-tab-pane>
        <el-tab-pane label="借阅中" name="borrowing"></el-tab-pane>
        <el-tab-pane label="已归还" name="returned"></el-tab-pane>
        <el-tab-pane label="已逾期" name="overdue"></el-tab-pane>
        <el-tab-pane label="全部记录" name="all"></el-tab-pane>
      </el-tabs>
    </div>

    <div class="borrow-list" v-loading="loading">
      <el-empty v-if="borrowList.length === 0" description="暂无借阅记录"></el-empty>

      <div v-else class="borrow-cards">
        <div v-for="borrow in borrowList" :key="borrow.id" class="borrow-card">
          <div class="book-cover">
            <img :src="borrow.coverUrl ? ('/api' + borrow.coverUrl) : defaultCover" :alt="borrow.bookTitle" />
          </div>
          <div class="borrow-info">
            <h3 class="book-title">{{ borrow.bookTitle }}</h3>
            <p class="book-author">作者: {{ borrow.author }}</p>
            <div class="borrow-details">
              <p><span class="label">借阅日期:</span> {{ formatDateTime(borrow.borrowTime) }}</p>
              <p><span class="label">应还日期:</span> {{ formatDateTime(borrow.planReturnTime) }}</p>
              <p v-if="borrow.status === 2">
                <span class="label">到期倒计时:</span>
                <span :class="getExpiryCountdownClass(borrow.planReturnTime)">
                  {{ getExpiryCountdown(borrow.planReturnTime) }}
                </span>
              </p>
              <p v-if="borrow.actualReturnTime">
                <span class="label">实际归还:</span> {{ formatDateTime(borrow.actualReturnTime) }}
              </p>
              <p><span class="label">续借次数:</span> {{ borrow.renewCount }} 次</p>
              <p><span class="label">状态:</span> <span :class="'status-' + getStatusClass(borrow.status)">{{
                getStatusText(borrow.status) }}</span></p>
            </div>
            <div v-if="borrow.status === 1" class="borrow-tip">
              <el-alert title="借阅申请正在审核中，请耐心等待" type="info" :closable="false" show-icon />
            </div>
            <div v-if="borrow.status === 5" class="borrow-tip">
              <el-alert title="很抱歉，您的借阅申请被拒绝" type="error" :closable="false" show-icon />
            </div>
            <div v-if="borrow.status === 2 && isAboutToExpire(borrow.planReturnTime)" class="borrow-tip">
              <el-alert :title="`该书将于 ${formatDateTime(borrow.planReturnTime)} 到期，请及时归还或续借`" type="warning"
                :closable="false" show-icon />
            </div>
            <div v-if="borrow.status === 4" class="borrow-tip">
              <el-alert title="该书已逾期，请尽快归还！" type="error" :closable="false" show-icon />
            </div>
            <div class="borrow-actions">
              <el-button v-if="borrow.status === 1" type="danger" class="cancel-btn" @click="handleCancel(borrow)">
                取消申请
              </el-button>
              <el-button v-if="borrow.status === 2" type="primary" class="return-btn" @click="handleReturn(borrow)">
                归还图书
              </el-button>
              <el-button v-if="borrow.status === 2 && borrow.renewCount < maxRenewCount" type="success"
                class="renew-btn" @click="handleRenew(borrow)">
                续借
              </el-button>
              <el-button v-if="borrow.status === 4" type="warning" class="overdue-btn" @click="handleReturn(borrow)">
                立即归还
              </el-button>
            </div>
          </div>
        </div>
      </div>

      <div class="pagination">
        <el-pagination background layout="prev, pager, next" :total="total" :page-size="pageSize"
          :current-page="currentPage" @current-change="handlePageChange" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { useUserStore } from '@/store/user'

const loading = ref(false)
const borrowList = ref([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(10)
const activeTab = ref('borrowing')
const defaultCover = '/vite.svg'
const maxRenewCount = ref(2) 
const userStore = useUserStore()
const expiryThreshold = ref(7) 
let timerInterval = null 

const fetchBorrowRecords = async () => {
  loading.value = true
  try {
    const status = getStatusByTab()
    const res = await request.get('/borrow/user/records', {
      userId: userStore.userId,
      status,
      currentPage: currentPage.value,
      size: pageSize.value
    })
    borrowList.value = res.records || []
    total.value = res.total || 0
  } catch (error) {
    console.error('获取借阅记录失败:', error)
    ElMessage.error('获取借阅记录失败')
  } finally {
    loading.value = false
  }
}

const fetchSystemConfig = async () => {
  try {
    const res = await request.get('/system/config/borrow.expiry_reminder_days', {}, {
      showDefaultMsg: false
    })
    if (res && res.configValue) {
      expiryThreshold.value = parseInt(res.configValue) || 7
    }

    const renewRes = await request.get('/system/config/borrow.max_renew', {}, {
      showDefaultMsg: false
    })
    if (renewRes && renewRes.configValue) {
      maxRenewCount.value = parseInt(renewRes.configValue) || 2
    }
  } catch (error) {
    console.error('获取系统配置失败:', error)
  }
}

const getStatusByTab = () => {
  switch (activeTab.value) {
    case 'pending':
      return 1
    case 'borrowing':
      return 2
    case 'returned':
      return 3
    case 'overdue':
      return 4
    default:
      return undefined
  }
}

const handleTabClick = () => {
  currentPage.value = 1
  fetchBorrowRecords()
}

const handlePageChange = (page) => {
  currentPage.value = page
  fetchBorrowRecords()
}

const formatDateTime = (dateTime) => {
  if (!dateTime) return '无'

  const date = new Date(dateTime)

  
  if (isNaN(date.getTime())) return dateTime

  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')

  return `${year}-${month}-${day} ${hours}:${minutes}`
}

const isAboutToExpire = (planReturnTime) => {
  if (!planReturnTime) return false

  const now = new Date()
  const returnDate = new Date(planReturnTime)
  const diffTime = returnDate - now
  const diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24))

  return diffDays >= 0 && diffDays <= expiryThreshold.value
}

const getExpiryCountdown = (planReturnTime) => {
  if (!planReturnTime) return '未知'

  const now = new Date()
  const returnDate = new Date(planReturnTime)
  const diffTime = returnDate - now

  if (diffTime <= 0) {
    return '已逾期'
  }

  const diffDays = Math.floor(diffTime / (1000 * 60 * 60 * 24))
  const diffHours = Math.floor((diffTime % (1000 * 60 * 60 * 24)) / (1000 * 60 * 60))

  return `${diffDays}天${diffHours}小时`
}

const getExpiryCountdownClass = (planReturnTime) => {
  if (!planReturnTime) return ''

  const now = new Date()
  const returnDate = new Date(planReturnTime)
  const diffTime = returnDate - now
  const diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24))

  if (diffDays <= 0) {
    return 'countdown-expired'
  } else if (diffDays <= 3) {
    return 'countdown-urgent'
  } else if (diffDays <= 7) {
    return 'countdown-warning'
  } else {
    return 'countdown-normal'
  }
}

const getStatusText = (status) => {
  switch (status) {
    case 0:
      return '已取消'
    case 1:
      return '待审核'
    case 2:
      return '借阅中'
    case 3:
      return '已归还'
    case 4:
      return '已逾期'
    case 5:
      return '审核拒绝'
    default:
      return '未知'
  }
}

const getStatusClass = (status) => {
  switch (status) {
    case 0:
      return 'canceled'
    case 1:
      return 'pending'
    case 2:
      return 'borrowing'
    case 3:
      return 'returned'
    case 4:
      return 'overdue'
    case 5:
      return 'rejected'
    default:
      return ''
  }
}

const handleReturn = (borrow) => {
  ElMessageBox.confirm('确定要归还图书《' + borrow.bookTitle + '》吗?', '归还确认', {
    confirmButtonText: '确定归还',
    cancelButtonText: '取消',
    type: 'info'
  }).then(async () => {
    try {
      await request.post('/borrow/return', { id: borrow.id }, {
        params: {
          userId: userStore.userId
        },
        successMsg: '归还成功',
        onSuccess: () => {
          fetchBorrowRecords()
        }
      })
    } catch (error) {
      console.error('归还图书失败:', error)
    }
  }).catch(() => { })
}

const handleRenew = (borrow) => {
  ElMessageBox.confirm('确定要续借图书《' + borrow.bookTitle + '》吗?', '续借确认', {
    confirmButtonText: '确定续借',
    cancelButtonText: '取消',
    type: 'info'
  }).then(async () => {
    try {
      await request.post('/borrow/renew', { id: borrow.id }, {
        params: {
          userId: userStore.userId
        },
        successMsg: '续借成功',
        onSuccess: () => {
          fetchBorrowRecords()
        }
      })
    } catch (error) {
      console.error('续借图书失败:', error)
    }
  }).catch(() => { })
}

const handleCancel = (borrow) => {
  ElMessageBox.confirm('确定要取消借阅图书《' + borrow.bookTitle + '》吗?', '取消确认', {
    confirmButtonText: '确定取消',
    cancelButtonText: '返回',
    type: 'warning'
  }).then(async () => {
    try {
      await request.post('/borrow/cancel', { id: borrow.id }, {
        params: {
          userId: userStore.userId
        },
        successMsg: '取消借阅成功',
        onSuccess: () => {
          fetchBorrowRecords()
        }
      })
    } catch (error) {
      console.error('取消借阅失败:', error)
    }
  }).catch(() => { })
}

const updateCountdowns = () => {
  
  borrowList.value = [...borrowList.value]
}

onMounted(() => {
  fetchBorrowRecords()
  fetchSystemConfig()

  
  timerInterval = setInterval(updateCountdowns, 60000)

  
  userStore.fetchAllNotifications()
})

onUnmounted(() => {
  
  if (timerInterval) {
    clearInterval(timerInterval)
  }
})
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;
@use '@/assets/style/mixins' as *;

.user-borrow-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: $space-lg;
  background-color: $color-bg-page;
  min-height: calc(100vh - 64px);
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

.filter-section {
  margin-bottom: $space-lg;
  @include card($radius-lg, false);
  padding: $space-md $space-lg;
  animation: fadeInUpSoft 480ms cubic-bezier(0.22, 1, 0.36, 1) 80ms both;
}

.borrow-list {
  min-height: 300px;

  :deep(.el-alert) {
    border-radius: $radius-md;
  }
}

.borrow-cards {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(500px, 1fr));
  gap: $space-lg;
  margin-bottom: $space-lg;
}

.borrow-card {
  @include card;
  display: flex;
  overflow: hidden;
  animation: fadeInUpSoft 520ms cubic-bezier(0.22, 1, 0.36, 1) both;
}

.borrow-card:nth-child(1) { animation-delay: 120ms; }
.borrow-card:nth-child(2) { animation-delay: 180ms; }
.borrow-card:nth-child(3) { animation-delay: 240ms; }
.borrow-card:nth-child(4) { animation-delay: 300ms; }

@media (prefers-reduced-motion: reduce) {
  .page-header,
  .filter-section,
  .borrow-card {
    animation: none !important;
  }
}

@media (max-width: 768px) {
  .page-header {
    flex-direction: column;
  }
}

.book-cover {
  width: 120px;
  height: 180px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: $color-bg-subtle;
  align-self: center;
  margin: $space-lg;
  border-radius: $radius-md;
  overflow: hidden;
  box-shadow: $shadow-md;

  img {
    width: 100%;
    height: 100%;
    object-fit: cover;
    transition: transform $duration-normal $ease-default;

    &:hover {
      transform: scale(1.05);
    }
  }
}

.borrow-info {
  flex-grow: 1;
  padding: $space-lg;
  display: flex;
  flex-direction: column;

  .book-title {
    font-size: $text-md;
    margin: 0 0 $space-sm;
    color: $color-text-primary;
    font-weight: 600;
  }

  .book-author {
    font-size: $text-base;
    color: $color-text-secondary;
    margin-bottom: $space-md;
  }
}

.borrow-details {
  flex-grow: 1;

  p {
    margin: $space-sm 0;
    font-size: $text-base;
    color: $color-text-secondary;

    .label {
      color: $color-text-primary;
      font-weight: 500;
      margin-right: $space-sm;
      min-width: 80px;
      display: inline-block;
    }
  }

  .status-pending {
    color: $color-warning;
    font-weight: 500;
  }

  .status-approved {
    color: $color-success;
    font-weight: 500;
  }

  .status-borrowing {
    color: $color-primary;
    font-weight: 500;
  }

  .status-returned {
    color: $color-success;
    font-weight: 500;
  }

  .status-overdue {
    color: $color-danger;
    font-weight: 500;
  }

  .status-canceled {
    color: $color-text-tertiary;
    font-weight: 500;
  }

  .status-rejected {
    color: $color-danger;
    font-weight: 500;
  }
}

.borrow-actions {
  margin-top: $space-lg;
  display: flex;
  gap: $space-md;
  flex-wrap: wrap;
}

.return-btn {
  @include btn-primary;
  padding: $space-sm $space-md;
  font-size: $text-base;
  font-weight: 600;
  border-radius: $radius-md;
}

.renew-btn {
  background: linear-gradient(135deg, $color-success 0%, darken($color-success, 5%) 100%);
  border: none;
  color: $color-text-inverse;
  padding: $space-sm $space-md;
  font-size: $text-base;
  font-weight: 600;
  border-radius: $radius-md;
  transition: all $duration-normal $ease-default;
  box-shadow: 0 4px 12px rgba($color-success, 0.2);

  &:hover {
    transform: translateY(-1px);
    box-shadow: 0 6px 15px rgba($color-success, 0.3);
  }

  &:active {
    transform: translateY(0);
  }
}

.cancel-btn {
  background: linear-gradient(135deg, $color-danger 0%, darken($color-danger, 10%) 100%);
  border: none;
  color: $color-text-inverse;
  padding: $space-sm $space-md;
  font-size: $text-base;
  font-weight: 600;
  border-radius: $radius-md;
  transition: all $duration-normal $ease-default;
  box-shadow: 0 4px 12px rgba($color-danger, 0.2);

  &:hover {
    transform: translateY(-1px);
    box-shadow: 0 6px 15px rgba($color-danger, 0.3);
  }

  &:active {
    transform: translateY(0);
  }
}

.overdue-btn {
  background: linear-gradient(135deg, $color-warning 0%, $color-danger 100%);
  border: none;
  color: $color-text-inverse;
  padding: $space-sm $space-md;
  font-size: $text-base;
  font-weight: 600;
  border-radius: $radius-md;
  transition: all $duration-normal $ease-default;
  box-shadow: 0 4px 12px rgba($color-warning, 0.2);

  &:hover {
    transform: translateY(-1px);
    box-shadow: 0 6px 15px rgba($color-warning, 0.3);
  }

  &:active {
    transform: translateY(0);
  }
}

.pagination {
  display: flex;
  justify-content: center;
  margin-top: $space-lg;
}

.borrow-tip {
  margin-top: $space-md;
  margin-bottom: $space-lg;
}

@media (max-width: 768px) {
  .borrow-cards {
    grid-template-columns: 1fr;
  }

  .borrow-card {
    flex-direction: column;
  }

  .book-cover {
    width: 140px;
    height: 210px;
    margin: $space-lg auto;
    align-self: center;
  }

  .borrow-info {
    padding: 0 $space-md $space-lg;
  }

  .borrow-actions {
    justify-content: center;
  }
}

:deep(.el-tabs__item) {
  font-size: $text-md;
  padding: 0 $space-lg;
  height: 50px;
  line-height: 50px;
}

:deep(.el-tabs__active-bar) {
  height: 3px;
  border-radius: 3px;
  background: linear-gradient(90deg, $color-primary 0%, $color-primary-dark 100%);
}

:deep(.el-tabs__item.is-active) {
  color: $color-primary;
  font-weight: 600;
}

.countdown-normal {
  color: $color-success;
  font-weight: 500;
}

.countdown-warning {
  color: $color-warning;
  font-weight: 500;
}

.countdown-urgent {
  color: $color-danger;
  font-weight: 600;
  animation: pulse 2s infinite;
}

.countdown-expired {
  color: $color-danger;
  font-weight: 700;
}

@keyframes pulse {
  0% {
    opacity: 1;
  }

  50% {
    opacity: 0.5;
  }

  100% {
    opacity: 1;
  }
}
</style>
