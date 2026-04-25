<!-- Frontend component for Dashboard. -->
<template>
  <div class="dashboard">
    <el-card class="welcome-card">
      <template #header>
        <div class="welcome-header">
          <el-avatar :size="64" :src="'/api' + userInfo?.avatar">
            {{ userInfo?.name?.charAt(0) }}
          </el-avatar>
          <div class="welcome-info">
            <h2>欢迎回来, {{ userInfo?.name || userInfo?.username }}</h2>
            <p>{{ currentTime }}</p>
          </div>
        </div>
      </template>
      <div class="role-info">
        <el-tag>{{ roleLabel }}</el-tag>
      </div>
      <div class="overview-strip">
        <div class="overview-item">
          <span class="overview-label">当前重点</span>
          <strong>馆藏概览</strong>
        </div>
        <div class="overview-item">
          <span class="overview-label">本页结构</span>
          <strong>指标 / 趋势 / 热门</strong>
        </div>
        <div class="overview-item">
          <span class="overview-label">建议先看</span>
          <strong>借阅趋势与热门图书</strong>
        </div>
      </div>
    </el-card>

    <div class="stat-cards">
      <el-card class="stat-card" shadow="hover">
        <template #header>
          <div class="card-header">
            <span>图书总数</span>
            <el-icon>
              <Reading />
            </el-icon>
          </div>
        </template>
        <div class="card-content">
          <div class="stat-number">{{ stats.bookCount || 0 }}</div>
          <div class="stat-desc">系统中的图书总数量</div>
        </div>
      </el-card>

      <el-card class="stat-card" shadow="hover">
        <template #header>
          <div class="card-header">
            <span>分类数量</span>
            <el-icon>
              <Folder />
            </el-icon>
          </div>
        </template>
        <div class="card-content">
          <div class="stat-number">{{ stats.categoryCount || 0 }}</div>
          <div class="stat-desc">系统中的分类总数量</div>
        </div>
      </el-card>

      <el-card class="stat-card" shadow="hover">
        <template #header>
          <div class="card-header">
            <span>借阅总数</span>
            <el-icon>
              <Paperclip />
            </el-icon>
          </div>
        </template>
        <div class="card-content">
          <div class="stat-number">{{ stats.borrowCount || 0 }}</div>
          <div class="stat-desc">系统中的借阅总次数</div>
        </div>
      </el-card>

      <el-card class="stat-card" shadow="hover">
        <template #header>
          <div class="card-header">
            <span>用户总数</span>
            <el-icon>
              <User />
            </el-icon>
          </div>
        </template>
        <div class="card-content">
          <div class="stat-number">{{ stats.userCount || 0 }}</div>
          <div class="stat-desc">系统中的注册用户数</div>
        </div>
      </el-card>
    </div>

    <div class="section-heading">
      <span class="section-heading__eyebrow">核心趋势</span>
      <h3 class="section-heading__title">借阅趋势与用户活跃概览</h3>
    </div>

    <div class="chart-container">
      <el-card class="chart-card" shadow="hover">
        <template #header>
          <div class="card-header">
            <span>借阅趋势</span>
            <el-icon>
              <TrendCharts />
            </el-icon>
          </div>
        </template>
        <div id="borrow-trend-chart" class="chart-box"></div>
      </el-card>

      <el-card class="chart-card" shadow="hover">
        <template #header>
          <div class="card-header">
            <span>用户增长与活跃</span>
            <el-icon>
              <DataAnalysis />
            </el-icon>
          </div>
        </template>
        <div id="user-growth-activity-chart" class="chart-box"></div>
      </el-card>
    </div>

    <div class="section-heading">
      <span class="section-heading__eyebrow">热门分析</span>
      <h3 class="section-heading__title">借阅状态、高峰时段与热门图书分析</h3>
    </div>

    <div class="chart-container">
      <el-card class="chart-card" shadow="hover">
        <template #header>
          <div class="card-header">
            <span>借阅状态分布</span>
            <el-icon>
              <Tickets />
            </el-icon>
          </div>
        </template>
        <div id="borrow-status-chart" class="chart-box"></div>
      </el-card>

      <el-card class="chart-card" shadow="hover">
        <template #header>
          <div class="card-header">
            <span>借阅高峰时段</span>
            <el-icon>
              <Calendar />
            </el-icon>
          </div>
        </template>
        <div id="borrow-heatmap-chart" class="chart-box"></div>
      </el-card>
    </div>

    <div class="section-heading">
      <span class="section-heading__eyebrow">馆藏结构</span>
      <h3 class="section-heading__title">图书分类分布与热门分类概览</h3>
    </div>

    <div class="chart-container">
      <el-card class="chart-card" shadow="hover">
        <template #header>
          <div class="card-header">
            <span>热门图书排行</span>
            <el-icon>
              <Medal />
            </el-icon>
          </div>
        </template>
        <div id="hot-books-chart" class="chart-box"></div>
      </el-card>

      <el-card class="chart-card" shadow="hover">
        <template #header>
          <div class="card-header">
            <span>高分图书</span>
            <el-icon>
              <Star />
            </el-icon>
          </div>
        </template>
        <div id="top-rated-books-chart" class="chart-box"></div>
      </el-card>
    </div>

    <div class="chart-container">
      <el-card class="chart-card" shadow="hover">
        <template #header>
          <div class="card-header">
            <span>图书分类分布</span>
            <el-icon>
              <PieChart />
            </el-icon>
          </div>
        </template>
        <div class="category-distribution-layout">
          <div class="category-chart-stage">
            <div id="category-pie-chart" class="chart-box chart-box--category"></div>
          </div>
          <div class="category-insight-panel" v-if="categoryFocus">
            <div class="category-insight-panel__eyebrow">联动概览</div>
            <div class="category-insight-panel__title">{{ categoryFocus.name }}</div>
            <div class="category-insight-panel__meta">
              <span>{{ categoryFocus.levelLabel }}</span>
              <span>{{ categoryFocus.value }}本</span>
              <span v-if="isCategoryFocusPinned">已选中</span>
            </div>
            <div class="category-insight-panel__path">{{ categoryFocus.path }}</div>
            <div class="category-insight-panel__hint">{{ categoryFocus.hint }}</div>
            <div v-if="categoryFocus.relatedTitle" class="category-insight-panel__section-title">{{ categoryFocus.relatedTitle }}</div>
            <div v-if="categoryFocus.relatedItems.length" class="category-insight-panel__list">
              <div v-for="item in categoryFocus.relatedItems" :key="item.id || item.name"
                class="category-insight-panel__item">
                <div class="category-insight-panel__item-top">
                  <span>{{ item.name }}</span>
                  <span>{{ item.value }}本</span>
                </div>
                <div class="category-insight-panel__item-bar">
                  <span :style="{ width: `${item.ratio}%` }"></span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </el-card>

      <el-card class="chart-card" shadow="hover">
        <template #header>
          <div class="card-header">
            <span>热门分类词云</span>
            <el-icon>
              <Cloudy />
            </el-icon>
          </div>
        </template>
        <div id="word-cloud-chart" class="chart-box"></div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, onMounted, onUnmounted, nextTick } from 'vue'
import { useUserStore } from '@/store/user'
import request from '@/utils/request'
import {
  PieChart,
  TrendCharts,
  DataAnalysis,
  Medal,
  User,
  Folder,
  Paperclip,
  Reading,
  Star,
  Tickets,
  Calendar,
  Cloudy
} from '@element-plus/icons-vue'

let echarts = null
let echartsLoader = null
let wordCloudLoader = null

const ensureEcharts = async () => {
  if (echarts) return echarts
  if (!echartsLoader) {
    echartsLoader = import('echarts').then(module => {
      echarts = module
      return module
    })
  }
  return echartsLoader
}

const ensureWordCloud = async () => {
  await ensureEcharts()
  if (!wordCloudLoader) {
    wordCloudLoader = import('echarts-wordcloud')
  }
  await wordCloudLoader
}

const userStore = useUserStore()
const userInfo = computed(() => userStore.userInfo)
const currentTime = ref('')

const roleLabel = computed(() => {
  const roleMap = {
    ADMIN: '系统管理员',
    USER: '普通用户',
    LIBRARIAN: '图书管理员'
  }
  return roleMap[userInfo.value?.roleType] || '未知角色'
})

const stats = ref({
  bookCount: 0,
  categoryCount: 0,
  borrowCount: 0,
  userCount: 0
})

const charts = {
  categoryPieChart: null,
  borrowTrendChart: null,
  topRatedBooksChart: null,
  hotBooksChart: null,
  borrowStatusChart: null,
  borrowHeatmapChart: null,
  userGrowthActivityChart: null,
  wordCloudChart: null
}

const chartData = ref({
  categoryData: [],
  borrowTrendData: { months: [], borrowData: [], returnData: [] },
  topRatedBooksData: [],
  hotBooksData: [],
  borrowStatusData: [],
  borrowHeatmapData: [],
  userGrowthTrendData: { months: [], newUserData: [] },
  userActivityDistributionData: [],
  wordCloudData: []
})

const tooltipBaseConfig = {
  backgroundColor: '#FFFFFF',
  borderColor: '#E2E8F0',
  textStyle: {
    color: '#0F172A'
  },
  extraCssText: 'border-radius: 12px; box-shadow: 0 10px 24px rgba(64, 104, 180, 0.18); overflow: hidden;'
}

const buildTooltipMetric = (label, value, unit = '', color = '#2563EB') => `
  <div style="margin-top: 8px; font-size: 13px; color: #64748B;">
    ${label}
    <span style="margin-left: 6px; color: ${color}; font-size: 18px; font-weight: 700;">
      ${value ?? 0}
    </span>
    ${unit ? `<span style="margin-left: 2px; color: #94A3B8;">${unit}</span>` : ''}
  </div>
`

const buildTooltipCard = (tag, title, metrics) => `
  <div style="min-width: 140px; border-radius: 6px; overflow: hidden; box-shadow: 0 4px 12px rgba(15, 23, 42, 0.08); background: #FFFFFF; border: 1px solid #E2E8F0;">
    <div style="padding: 10px 14px; background: linear-gradient(135deg, #3B82F6 0%, #2563EB 100%); color: #F8FAFC; font-size: 12px; letter-spacing: 1px;">
      ${tag}
    </div>
    <div style="padding: 12px 14px;">
      <div style="font-size: 14px; font-weight: 600; color: #0F172A; line-height: 1.5; word-break: break-all;">
        ${title}
      </div>
      ${metrics}
    </div>
  </div>
`

const categoryFocus = ref(null)
const defaultCategoryFocus = ref(null)
const selectedCategoryFocus = ref(null)
const isCategoryFocusPinned = ref(false)

const getCategoryLevelLabel = level => {
  const labels = {
    1: '一级分类',
    2: '二级分类',
    3: '三级分类'
  }
  return labels[level] || `${level}级分类`
}

const buildCategoryRelatedItems = (items = []) => {
  const normalizedItems = items
    .filter(item => (item?.value || 0) > 0)
    .map(item => ({
      id: item.id,
      name: item.name,
      value: item.value || 0
    }))
    .sort((a, b) => b.value - a.value)

  const maxValue = normalizedItems.length ? Math.max(...normalizedItems.map(item => item.value), 1) : 1

  return normalizedItems.map(item => ({
    ...item,
    ratio: Math.max(18, Math.round((item.value / maxValue) * 100))
  }))
}

const buildCategoryFocusState = (item, pathNodes = [], siblings = []) => {
  if (!item) return null

  const visibleChildren = (item.children || []).filter(child => (child?.value || 0) > 0)
  const relatedItems = visibleChildren.length
    ? visibleChildren
    : siblings.filter(sibling => sibling?.id !== item.id && (sibling?.value || 0) > 0)
  const displayedItems = buildCategoryRelatedItems(relatedItems)

  return {
    id: item.id,
    name: item.name,
    value: item.value || 0,
    path: pathNodes.map(node => node.name).join(' / '),
    levelLabel: getCategoryLevelLabel(pathNodes.length || 1),
    hint: visibleChildren.length
      ? (isCategoryFocusPinned.value
        ? `当前分类下共有 ${visibleChildren.length} 个直接子分类，右侧可滚动查看，点击其他分类可切换。`
        : `当前分类下共有 ${visibleChildren.length} 个直接子分类，移动鼠标可预览，点击可固定，再次点击可取消选中。`)
      : (isCategoryFocusPinned.value
        ? '当前为末级分类，已固定选中，可点击其他分类切换。'
        : '当前为末级分类，移动鼠标可预览，点击可固定，再次点击可取消选中。'),
    relatedTitle: visibleChildren.length
      ? '直接子分类'
      : relatedItems.length
        ? '同级分类'
        : '',
    relatedItems: displayedItems
  }
}

const buildDefaultCategoryFocus = categoryData => {
  if (!categoryData?.length) return null
  const rootCategory = [...categoryData].sort((a, b) => (b.value || 0) - (a.value || 0))[0]
  return buildCategoryFocusState(rootCategory, [rootCategory], [])
}

const formatCategoryCenterName = name => {
  if (!name) return '图书分类'
  const chars = Array.from(name)
  if (chars.length <= 4) return name
  const lines = []
  for (let i = 0; i < chars.length && lines.length < 2; i += 4) {
    lines.push(chars.slice(i, i + 4).join(''))
  }
  return lines.join('\n')
}

const buildCategoryCenterGraphic = focus => {
  const currentFocus = focus || defaultCategoryFocus.value
  if (!currentFocus) return []

  const chartDom = document.getElementById('category-pie-chart')
  const centerX = chartDom ? chartDom.clientWidth * 0.5 : 0
  const centerY = chartDom ? chartDom.clientHeight * 0.46 : 0

  return [{
    id: 'category-center-focus',
    type: 'group',
    x: centerX,
    y: centerY,
    silent: true,
    children: [
      {
        type: 'text',
        style: {
          x: 0,
          y: -18,
          text: formatCategoryCenterName(currentFocus.name),
          fill: '#0F172A',
          font: '600 16px sans-serif',
          align: 'center',
          verticalAlign: 'middle',
          lineHeight: 18
        }
      },
      {
        type: 'text',
        style: {
          x: 0,
          y: 20,
          text: `${currentFocus.value || 0}本`,
          fill: '#2563EB',
          font: '700 18px sans-serif',
          align: 'center',
          verticalAlign: 'middle'
        }
      }
    ]
  }]
}

const updateCategoryCenterGraphic = focus => {
  if (!charts.categoryPieChart) return
  charts.categoryPieChart.setOption(
    {
      graphic: buildCategoryCenterGraphic(focus)
    },
    {
      replaceMerge: ['graphic']
    }
  )
}

const updateTime = () => {
  currentTime.value = new Date().toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

const fetchStats = async () => {
  try {
    const res = await request.get('/system/stats')
    stats.value = res || stats.value
  } catch (error) {
    console.error('获取统计数据失败:', error)
  }
}

const fetchChartData = async () => {
  try {
    const [categoryRes, borrowTrendRes, topRatedBooksRes, hotBooksRes, borrowStatusRes, heatmapRes, userGrowthRes, userActivityRes, wordCloudRes] = await Promise.all([
      request.get('/system/chart/category-distribution'),
      request.get('/system/chart/borrow-trend'),
      request.get('/system/chart/top-rated-books'),
      request.get('/system/chart/hot-books'),
      request.get('/system/chart/borrow-status'),
      request.get('/system/chart/heatmap'),
      request.get('/system/chart/user-growth'),
      request.get('/system/chart/user-activity-distribution'),
      request.get('/system/chart/word-cloud')
    ])

    chartData.value.categoryData = categoryRes || []
    chartData.value.borrowTrendData = borrowTrendRes || { months: [], borrowData: [], returnData: [] }
    chartData.value.topRatedBooksData = topRatedBooksRes || []
    chartData.value.hotBooksData = hotBooksRes || []
    chartData.value.borrowStatusData = borrowStatusRes || []
    chartData.value.borrowHeatmapData = heatmapRes || []
    chartData.value.userGrowthTrendData = userGrowthRes || { months: [], newUserData: [] }
    chartData.value.userActivityDistributionData = userActivityRes || []
    chartData.value.wordCloudData = wordCloudRes || []
  } catch (error) {
    console.error('获取图表数据失败:', error)
  }

  nextTick(async () => {
    await initCharts()
  })
}

const initCharts = async () => {
  await ensureEcharts()
  initCategoryPieChart()
  initBorrowTrendChart()
  initTopRatedBooksChart()
  initHotBooksChart()
  initBorrowStatusChart()
  initBorrowHeatmapChart()
  initUserGrowthActivityChart()
  await initWordCloudChart()
}

const initCategoryPieChart = () => {
  const chartDom = document.getElementById('category-pie-chart')
  if (!chartDom) return
  charts.categoryPieChart?.dispose()
  charts.categoryPieChart = echarts.init(chartDom)
  const categoryData = chartData.value.categoryData || []
  defaultCategoryFocus.value = buildDefaultCategoryFocus(categoryData)
  selectedCategoryFocus.value = defaultCategoryFocus.value
  categoryFocus.value = selectedCategoryFocus.value
  isCategoryFocusPinned.value = false
  charts.categoryPieChart.setOption({
    tooltip: {
      ...tooltipBaseConfig,
      trigger: 'item',
      formatter: params => {
        const treePath = (params.treePathInfo || []).slice(1).map(item => item.name).join(' / ')
        return buildTooltipCard('图书分类', treePath || params.name, buildTooltipMetric('图书数量', params.value, '本'))
      }
    },
    graphic: buildCategoryCenterGraphic(categoryFocus.value),
    series: [{
      name: '图书分类',
      type: 'sunburst',
      radius: ['28%', '90%'],
      center: ['50%', '46%'],
      sort: null,
      nodeClick: false,
      emphasis: {
        focus: 'ancestor'
      },
      itemStyle: {
        borderColor: '#FFFFFF',
        borderWidth: 2
      },
      label: {
        show: false,
        color: '#475569',
        fontSize: 12,
        rotate: 0,
        minAngle: 180,
        formatter: params => params.name
      },
      levels: [
        {
          itemStyle: {
            borderWidth: 2
          }
        },
        {
          r0: '28%',
          r: '52%',
          label: {
            show: true,
            rotate: 0,
            fontSize: 12,
            fontWeight: 600,
            minAngle: 18,
            formatter: params => params.name
          },
          itemStyle: {
            borderWidth: 2
          }
        },
        {
          r0: '52%',
          r: '72%',
          colorSaturation: [0.35, 0.7],
          label: {
            show: false
          },
          itemStyle: {
            borderWidth: 2
          }
        },
        {
          r0: '72%',
          r: '90%',
          colorSaturation: [0.45, 0.75],
          label: {
            show: false
          }
        }
      ],
      data: categoryData
    }]
  })

  charts.categoryPieChart.on('mouseover', params => {
    if (isCategoryFocusPinned.value) return
    const pathNodes = (params.treePathInfo || []).slice(1).map(item => item.data || item)
    const currentItem = params.data || {}
    const parentItem = pathNodes.length > 1 ? pathNodes[pathNodes.length - 2] : null
    const siblings = parentItem?.children || []
    categoryFocus.value = buildCategoryFocusState(currentItem, pathNodes, siblings)
    updateCategoryCenterGraphic(categoryFocus.value)
  })

  charts.categoryPieChart.on('click', params => {
    const pathNodes = (params.treePathInfo || []).slice(1).map(item => item.data || item)
    const currentItem = params.data || {}
    const parentItem = pathNodes.length > 1 ? pathNodes[pathNodes.length - 2] : null
    const siblings = parentItem?.children || []
    const nextFocus = buildCategoryFocusState(currentItem, pathNodes, siblings)

    if (isCategoryFocusPinned.value && selectedCategoryFocus.value?.id === nextFocus?.id) {
      isCategoryFocusPinned.value = false
      selectedCategoryFocus.value = defaultCategoryFocus.value
      categoryFocus.value = nextFocus
      updateCategoryCenterGraphic(categoryFocus.value)
      return
    }

    isCategoryFocusPinned.value = true
    selectedCategoryFocus.value = nextFocus
    categoryFocus.value = selectedCategoryFocus.value
    updateCategoryCenterGraphic(categoryFocus.value)
  })

  charts.categoryPieChart.on('globalout', () => {
    categoryFocus.value = selectedCategoryFocus.value || defaultCategoryFocus.value
    updateCategoryCenterGraphic(categoryFocus.value)
  })

}

const initBorrowTrendChart = () => {
  const chartDom = document.getElementById('borrow-trend-chart')
  if (!chartDom) return
  charts.borrowTrendChart?.dispose()
  charts.borrowTrendChart = echarts.init(chartDom)
  const { months, borrowData, returnData } = chartData.value.borrowTrendData
  charts.borrowTrendChart.setOption({
    color: ['#2563EB', '#06B6D4'],
    tooltip: {
      ...tooltipBaseConfig,
      trigger: 'axis',
      formatter: params => buildTooltipCard('借阅趋势', params[0]?.axisValue || '', params.map((item, index) => buildTooltipMetric(item.seriesName, item.value, '次', index === 0 ? '#2563EB' : '#06B6D4')).join(''))
    },
    legend: { data: ['借出', '归还'] },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: { type: 'category', boundaryGap: false, data: months },
    yAxis: { type: 'value' },
    series: [
      { name: '借出', type: 'line', smooth: true, lineStyle: { width: 3 }, data: borrowData },
      { name: '归还', type: 'line', smooth: true, lineStyle: { width: 3 }, data: returnData }
    ]
  })
}

const getRatingColor = rating => {
  if (rating >= 4.5) {
    return new echarts.graphic.LinearGradient(0, 0, 0, 1, [{ offset: 0, color: '#FDE68A' }, { offset: 0.5, color: '#F59E0B' }, { offset: 1, color: '#D97706' }])
  }
  if (rating >= 4.0) {
    return new echarts.graphic.LinearGradient(0, 0, 0, 1, [{ offset: 0, color: '#A7F3D0' }, { offset: 0.5, color: '#059669' }, { offset: 1, color: '#047857' }])
  }
  if (rating >= 3.5) {
    return new echarts.graphic.LinearGradient(0, 0, 0, 1, [{ offset: 0, color: '#93C5FD' }, { offset: 0.5, color: '#3B82F6' }, { offset: 1, color: '#2563EB' }])
  }
  return new echarts.graphic.LinearGradient(0, 0, 0, 1, [{ offset: 0, color: '#E2E8F0' }, { offset: 0.5, color: '#94A3B8' }, { offset: 1, color: '#475569' }])
}

const initTopRatedBooksChart = () => {
  const chartDom = document.getElementById('top-rated-books-chart')
  if (!chartDom) return
  charts.topRatedBooksChart?.dispose()
  charts.topRatedBooksChart = echarts.init(chartDom)
  if (!chartData.value.topRatedBooksData.length) {
    charts.topRatedBooksChart.setOption({ title: { text: '暂无数据', left: 'center', top: 'center' } })
    return
  }
  const data = [...chartData.value.topRatedBooksData].sort((a, b) => b.rating - a.rating).slice(0, 10)
  const ratings = data.map(item => Number(item.rating))
  charts.topRatedBooksChart.setOption({
    tooltip: {
      ...tooltipBaseConfig,
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      formatter: params => {
        const item = params[0] || {}
        return buildTooltipCard('图书评分', item.name || '', buildTooltipMetric('评分', item.value, '分'))
      }
    },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: [{
      type: 'category',
      data: data.map(item => item.name),
      axisTick: { alignWithLabel: true },
      axisLabel: {
        interval: 0,
        width: 110,
        lineHeight: 16,
        overflow: 'break',
        formatter: value => {
          if (!value) return ''
          const chars = Array.from(value)
          const lines = []
          for (let i = 0; i < chars.length; i += 6) {
            lines.push(chars.slice(i, i + 6).join(''))
          }
          return lines.join('\n')
        }
      }
    }],
    yAxis: [{ type: 'value', min: Math.max(0, Math.floor(Math.min(...ratings) * 0.9)), max: Math.min(5, Math.ceil(Math.max(...ratings) * 1.05)), name: '评分', nameLocation: 'end', axisLabel: { formatter: '{value} 分' } }],
    series: [{ name: '图书评分', type: 'bar', barWidth: '60%', data: data.map(item => ({ value: Number(item.rating), itemStyle: { color: getRatingColor(Number(item.rating)) } })), label: { show: true, position: 'top', formatter: '{c} 分' } }]
  })
}

const initHotBooksChart = () => {
  const chartDom = document.getElementById('hot-books-chart')
  if (!chartDom) return
  charts.hotBooksChart?.dispose()
  charts.hotBooksChart = echarts.init(chartDom)
  const reversedData = [...chartData.value.hotBooksData].sort((a, b) => b.count - a.count).reverse()
  const maxBorrowCount = reversedData.length ? Math.max(...reversedData.map(item => Number(item.count) || 0)) : 0
  charts.hotBooksChart.setOption({
    tooltip: {
      ...tooltipBaseConfig,
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      formatter: params => {
        const item = params[0] || {}
        return buildTooltipCard('热门图书', item.name || '', buildTooltipMetric('借阅次数', item.value, '次'))
      }
    },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: {
      type: 'value',
      boundaryGap: [0, 0.01],
      minInterval: 1,
      max: Math.max(1, Math.ceil(maxBorrowCount)),
      axisLabel: {
        formatter: value => Number.isInteger(value) ? `${value}` : ''
      }
    },
    yAxis: { type: 'category', data: reversedData.map(item => item.name), axisLabel: { interval: 0, width: 100, overflow: 'truncate' } },
    series: [{ name: '借阅次数', type: 'bar', data: reversedData.map(item => item.count), itemStyle: { color: params => ['#DC2626', '#DC2626', '#D97706', '#D97706', '#2563EB', '#2563EB', '#2563EB', '#2563EB'][params.dataIndex] || '#2563EB' } }]
  })
}

const initBorrowStatusChart = () => {
  const chartDom = document.getElementById('borrow-status-chart')
  if (!chartDom) return
  charts.borrowStatusChart?.dispose()
  charts.borrowStatusChart = echarts.init(chartDom)
  charts.borrowStatusChart.setOption({
    color: ['#2563EB', '#06B6D4', '#059669', '#D97706', '#DC2626'],
    tooltip: {
      ...tooltipBaseConfig,
      trigger: 'item',
      formatter: params => buildTooltipCard('借阅状态', params.name, [buildTooltipMetric('记录数', params.value, '条'), buildTooltipMetric('占比', params.percent, '%', '#06B6D4')].join(''))
    },
    legend: { orient: 'vertical', right: 10, top: 'center' },
    series: [{
      name: '借阅状态',
      type: 'pie',
      radius: ['40%', '70%'],
      avoidLabelOverlap: true,
      itemStyle: { borderRadius: 10, borderColor: '#F8FAFC', borderWidth: 2 },
      label: {
        show: true,
        color: '#606266',
        fontSize: 12,
        formatter: params => `${params.name}\n${params.value}条`
      },
      labelLine: {
        show: true,
        length: 10,
        length2: 12,
        lineStyle: {
          color: '#c0c4cc'
        }
      },
      data: chartData.value.borrowStatusData
    }]
  })
}

const initBorrowHeatmapChart = () => {
  const chartDom = document.getElementById('borrow-heatmap-chart')
  if (!chartDom) return
  charts.borrowHeatmapChart?.dispose()
  charts.borrowHeatmapChart = echarts.init(chartDom)
  const days = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
  const hours = Array.from({ length: 24 }, (_, i) => `${i}时`)
  const data = chartData.value.borrowHeatmapData.map(item => {
    const dayIndex = item.weekday === 0 ? 6 : item.weekday - 1
    return [item.hour, dayIndex, item.count]
  })
  charts.borrowHeatmapChart.setOption({
    tooltip: {
      ...tooltipBaseConfig,
      position: 'top',
      formatter: params => buildTooltipCard('借阅热力', `${days[params.data[1]]} ${params.data[0]}时`, buildTooltipMetric('借阅次数', params.data[2], '次'))
    },
    grid: { height: '70%', top: '10%', bottom: '12%' },
    xAxis: { type: 'category', data: hours, splitArea: { show: true } },
    yAxis: { type: 'category', data: days, splitArea: { show: true } },
    visualMap: { min: 0, max: chartData.value.borrowHeatmapData.length ? Math.max(...chartData.value.borrowHeatmapData.map(item => item.count)) : 10, calculable: true, orient: 'horizontal', left: 'center', bottom: 0, inRange: { color: ['#EFF6FF', '#3B82F6', '#1D4ED8'] } },
    series: [{ name: '借阅热力', type: 'heatmap', data, label: { show: false }, emphasis: { itemStyle: { shadowBlur: 10, shadowColor: 'rgba(0, 0, 0, 0.4)' } } }]
  })
}

const initUserGrowthActivityChart = () => {
  const chartDom = document.getElementById('user-growth-activity-chart')
  if (!chartDom) return
  charts.userGrowthActivityChart?.dispose()
  charts.userGrowthActivityChart = echarts.init(chartDom)
  const growthData = chartData.value.userGrowthTrendData || { months: [], newUserData: [] }
  const activityData = chartData.value.userActivityDistributionData || []
  const growthMax = Math.max(...(growthData.newUserData || [0]), 0)
  const activityMax = Math.max(...activityData.map(item => item.value || 0), 0)
  const activityAxisMax = Math.max(4, activityMax + 1)
  const maxAxisDigits = Math.max(String(growthMax).length, String(activityMax).length, 1)
  const gridLeft = 108 + Math.max(0, maxAxisDigits - 1) * 10
  const axisLabelLeft = 24

  charts.userGrowthActivityChart.setOption({
    tooltip: {
      ...tooltipBaseConfig,
      trigger: 'item',
      formatter: params => params.seriesType === 'line'
        ? buildTooltipCard('用户增长', params.name, buildTooltipMetric('新增用户', params.value, '人', '#2563EB'))
        : buildTooltipCard('活跃分层', `借阅${params.name}`, buildTooltipMetric('用户数', params.value, '人', '#06B6D4'))
    },
    legend: { data: ['新增用户', '活跃用户分层'], top: 0 },
    grid: [
      { left: gridLeft, right: '5%', top: 44, height: '30%', containLabel: true },
      { left: gridLeft, right: '5%', top: '60%', height: '30%', containLabel: true }
    ],
    xAxis: [{ type: 'category', gridIndex: 0, data: growthData.months || [], axisLabel: { interval: 1 } }, { type: 'category', gridIndex: 1, data: activityData.map(item => item.name) }],
    yAxis: [{ type: 'value', gridIndex: 0, minInterval: 1 }, { type: 'value', gridIndex: 1, min: 0, max: activityAxisMax, minInterval: 1, splitNumber: activityAxisMax }],
    series: [
      { name: '新增用户', type: 'line', xAxisIndex: 0, yAxisIndex: 0, smooth: true, data: growthData.newUserData || [], lineStyle: { width: 3, color: '#2563EB' }, itemStyle: { color: '#2563EB' }, areaStyle: { color: 'rgba(37, 99, 235, 0.15)' } },
      { name: '活跃用户分层', type: 'bar', xAxisIndex: 1, yAxisIndex: 1, data: activityData.map(item => item.value), label: { show: true, position: 'top' }, itemStyle: { color: '#06B6D4', borderRadius: [6, 6, 0, 0] }, barMaxWidth: 42 }
    ],
    graphic: [
      { type: 'text', left: axisLabelLeft, top: 66, style: { text: '月度新增人数', fill: '#606266', fontSize: 12 } },
      { type: 'text', left: axisLabelLeft, top: '75%', style: { text: '活跃用户人数', fill: '#606266', fontSize: 12 } }
    ]
  })
}

const initWordCloudChart = async () => {
  const chartDom = document.getElementById('word-cloud-chart')
  if (!chartDom) return
  try {
    await ensureWordCloud()
    charts.wordCloudChart?.dispose()
    charts.wordCloudChart = echarts.init(chartDom)
    charts.wordCloudChart.setOption({
      tooltip: {
        ...tooltipBaseConfig,
        show: true,
        formatter: params => buildTooltipCard('热门分类', params.name, buildTooltipMetric('累计借阅次数', params.value, '次'))
      },
      series: [{
        type: 'wordCloud',
        shape: 'circle',
        left: 'center',
        top: 'center',
        width: '90%',
        height: '90%',
        sizeRange: [12, 56],
        rotationRange: [-45, 45],
        rotationStep: 15,
        gridSize: 10,
        textStyle: {
          fontFamily: 'sans-serif',
          fontWeight: 'bold',
          color() {
            return `rgb(${Math.round(Math.random() * 160)}, ${Math.round(Math.random() * 160)}, ${Math.round(Math.random() * 160)})`
          }
        },
        data: chartData.value.wordCloudData.map(item => ({ name: item.name, value: item.value }))
      }]
    })
  } catch (error) {
    console.error('初始化词云图失败:', error)
  }
}

const handleResize = () => {
  Object.values(charts).forEach(chart => {
    chart?.resize()
  })
  updateCategoryCenterGraphic(categoryFocus.value)
}

let timer = null

onMounted(() => {
  updateTime()
  timer = setInterval(updateTime, 60000)
  fetchStats()
  fetchChartData()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
  window.removeEventListener('resize', handleResize)
  Object.keys(charts).forEach(key => {
    charts[key]?.dispose()
    charts[key] = null
  })
})
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;
@use '@/assets/style/mixins' as *;

.dashboard {
  padding: $space-lg;

  
  :deep(.el-card) {
    @include card($radius-xl);
  }

  :deep(.el-card__header) {
    padding: $space-lg $space-xl;
    @include section-title-bar;
  }

  :deep(.el-card__body) {
    padding: $space-lg;
  }

  .welcome-card {
    margin-bottom: $space-lg;
    padding: 0;
    @include glass;
    transition: transform $duration-normal $ease-default, box-shadow $duration-normal $ease-default;
    animation: fadeInUpSoft 480ms cubic-bezier(0.22, 1, 0.36, 1) both, panelGlow 5s ease-in-out 1.2s infinite;

    &:hover {
      transform: translateY(-3px);
      box-shadow: 0 18px 36px rgba(64, 104, 180, 0.08) !important;
    }

    .welcome-header {
      display: flex;
      align-items: center;
      gap: $space-lg;
      padding: $space-xs 0;

      .el-avatar {
        transition: transform $duration-normal $ease-default;

        &:hover {
          transform: scale(1.1);
        }
      }

      .welcome-info {
        h2 {
          margin: 0 0 $space-sm 0;
          font-size: 24px;
          font-weight: 600;
          color: $color-text-primary;
        }

        p {
          margin: 0;
          color: $color-text-secondary;
        }
      }
    }

    .role-info {
      margin-top: $space-md;
    }

    .overview-strip {
      margin-top: $space-lg;
      display: grid;
      grid-template-columns: repeat(3, minmax(0, 1fr));
      gap: $space-md;

      @media (max-width: 900px) {
        grid-template-columns: 1fr;
      }

      .overview-item {
        padding: 14px $space-md;
        border-radius: $radius-lg;
        background: rgba($color-bg-card, 0.7);
        border: 1px solid rgba($color-primary, 0.08);
        display: flex;
        flex-direction: column;
        gap: $space-xs;

        strong {
          font-size: $text-base;
          color: $color-text-primary;
        }
      }

      .overview-label {
        font-size: $text-xs;
        color: $color-text-tertiary;
        letter-spacing: 0.04em;
      }
    }
  }

  .section-heading {
    margin: 0 0 $space-md;
    display: flex;
    flex-direction: column;
    gap: $space-xs;

    &__eyebrow {
      font-size: $text-xs;
      color: $color-primary;
      font-weight: 600;
      letter-spacing: 0.08em;
    }

    &__title {
      margin: 0;
      font-size: 20px;
      font-weight: 600;
      color: $color-text-primary;
    }
  }

  .stat-cards {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: $space-lg;
    margin-bottom: $space-lg;

    @media (max-width: 1200px) {
      grid-template-columns: repeat(2, 1fr);
    }

    @media (max-width: 768px) {
      grid-template-columns: 1fr;
    }

    .stat-card {
      @include glass;
      transition: transform $duration-normal $ease-default, box-shadow $duration-normal $ease-default;
      animation: fadeInUpSoft 520ms cubic-bezier(0.22, 1, 0.36, 1) both;

      &:hover {
        transform: translateY(-4px);
        box-shadow: 0 18px 34px rgba(64, 104, 180, 0.08) !important;
      }

      .card-header {
        display: flex;
        justify-content: space-between;
        align-items: center;

        .el-icon {
          font-size: $text-lg;
          color: $color-primary;
        }
      }

      .card-content {
        text-align: left;
        padding: 6px 0 2px;

        .stat-number {
          font-size: 38px;
          font-weight: 700;
          color: $color-text-primary;
          margin-bottom: $space-sm;
          line-height: 1;
        }

        .stat-desc {
          font-size: $text-base;
          color: $color-text-tertiary;
          line-height: 1.5;
        }
      }

      &:nth-child(1) {
        .el-icon {
          color: $color-primary;
        }

        .stat-number {
          color: $color-primary;
        }
      }

      &:nth-child(2) {
        .el-icon {
          color: $color-success;
        }

        .stat-number {
          color: $color-success;
        }
      }

      &:nth-child(3) {
        .el-icon {
          color: $color-warning;
        }

        .stat-number {
          color: $color-warning;
        }
      }

      &:nth-child(4) {
        .el-icon {
          color: $color-danger;
        }

        .stat-number {
          color: $color-danger;
        }
      }
    }
  }

  .stat-card:nth-child(1) { animation-delay: 100ms; }
  .stat-card:nth-child(2) { animation-delay: 170ms; }
  .stat-card:nth-child(3) { animation-delay: 240ms; }
  .stat-card:nth-child(4) { animation-delay: 310ms; }

  @media (max-width: 900px) {
    .welcome-card .welcome-header {
      align-items: center;
    }
  }

  @media (max-width: 640px) {
    .welcome-card .welcome-header {
      align-items: flex-start;
    }
  }

  .chart-container {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
    gap: $space-lg;
    margin-bottom: $space-lg;

    @media (max-width: 992px) {
      grid-template-columns: 1fr;
    }

    .chart-card {
      @include glass;
      transition: transform $duration-normal $ease-default, box-shadow $duration-normal $ease-default;
      animation: fadeInUpSoft 560ms cubic-bezier(0.22, 1, 0.36, 1) both;

      &:hover {
        transform: translateY(-4px);
        box-shadow: 0 18px 34px rgba(64, 104, 180, 0.08) !important;
      }

      .card-header {
        display: flex;
        justify-content: space-between;
        align-items: center;

        span {
          font-weight: 600;
          color: $color-text-primary;
        }

        .el-icon {
          font-size: $text-base;
          color: $color-primary;
        }
      }

      .chart-box {
        height: 350px;
        width: 100%;
      }

      .chart-box--category {
        height: 390px;
      }

      .category-distribution-layout {
        display: flex;
        align-items: stretch;
        gap: $space-md;

        @media (max-width: 1280px) {
          flex-direction: column;
        }
      }

      .category-chart-stage {
        flex: 1;
        min-width: 0;
      }

      .category-insight-panel {
        width: 220px;
        flex-shrink: 0;
        height: 390px;
        padding: $space-md 14px;
        border-radius: $radius-xl;
        border: 1px solid rgba($color-primary, 0.12);
        background: linear-gradient(180deg, transparent 0%, rgba($color-primary-lighter, 0.5) 100%);
        display: flex;
        flex-direction: column;
        gap: $space-sm;
        overflow: hidden;
        position: relative;
        z-index: 2;
        pointer-events: auto;

        @media (max-width: 1280px) {
          width: 100%;
          height: auto;
        }

        &__eyebrow {
          font-size: $text-xs;
          color: $color-text-tertiary;
          letter-spacing: 1px;
        }

        &__title {
          font-size: 22px;
          font-weight: 600;
          line-height: 1.2;
          color: $color-text-primary;
        }

        &__meta {
          display: flex;
          gap: $space-sm;
          flex-wrap: wrap;

          span {
            padding: 4px $space-sm;
            border-radius: 999px;
            background: rgba($color-primary, 0.12);
            color: $color-primary;
            font-size: $text-xs;
            font-weight: 500;
          }
        }

        &__path {
          min-height: 42px;
          font-size: $text-sm;
          line-height: 1.6;
          color: $color-text-secondary;
          word-break: break-all;
        }

        &__hint {
          min-height: 42px;
          font-size: $text-sm;
          line-height: 1.6;
          color: $color-text-tertiary;
        }

        &__section-title {
          margin-top: 2px;
          font-size: $text-sm;
          font-weight: 600;
          color: $color-text-primary;
        }

        &__list {
          flex: 1;
          min-height: 0;
          display: flex;
          flex-direction: column;
          gap: $space-sm;
          overflow-y: auto;
          overflow-x: hidden;
          overscroll-behavior: contain;
          -webkit-overflow-scrolling: touch;
          padding-right: 4px;

          &::-webkit-scrollbar {
            width: 6px;
          }

          &::-webkit-scrollbar-thumb {
            background: rgba($color-primary, 0.28);
            border-radius: 999px;
          }

          &::-webkit-scrollbar-track {
            background: transparent;
          }
        }

        &__item-top {
          display: flex;
          justify-content: space-between;
          align-items: center;
          gap: $space-sm;
          font-size: $text-sm;
          color: $color-text-secondary;
        }

        &__item-bar {
          margin-top: 6px;
          height: 6px;
          border-radius: 999px;
          background: rgba($color-primary, 0.1);
          overflow: hidden;

          span {
            display: block;
            height: 100%;
            border-radius: inherit;
            background: linear-gradient(90deg, $color-primary-light, $color-primary);
          }
        }
      }

      .chart-note {
        margin-top: $space-sm;
        font-size: $text-xs;
        color: $color-text-tertiary;
        line-height: 1.5;
      }
    }
  }

  .chart-container:nth-of-type(1) .chart-card:nth-child(1) { animation-delay: 220ms; }
  .chart-container:nth-of-type(1) .chart-card:nth-child(2) { animation-delay: 300ms; }
  .chart-container:nth-of-type(2) .chart-card:nth-child(1) { animation-delay: 280ms; }
  .chart-container:nth-of-type(2) .chart-card:nth-child(2) { animation-delay: 360ms; }
  .chart-container:nth-of-type(3) .chart-card:nth-child(1) { animation-delay: 340ms; }
  .chart-container:nth-of-type(3) .chart-card:nth-child(2) { animation-delay: 420ms; }
  .chart-container:nth-of-type(4) .chart-card:nth-child(1) { animation-delay: 400ms; }
  .chart-container:nth-of-type(4) .chart-card:nth-child(2) { animation-delay: 480ms; }

  @media (prefers-reduced-motion: reduce) {
    .welcome-card,
    .stat-card,
    .chart-card {
      animation: none !important;
    }
  }
}
</style>
