// Frontend source file for index.
import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/store/user'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

export const constantRoutes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/frontend/user/Login.vue'),
    meta: { title: '登录', isPublic: true }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/frontend/user/Register.vue'),
    meta: { title: '注册', isPublic: true }
  },
  {
    path: '/forget',
    name: 'ForgetPassword',
    component: () => import('@/views/frontend/user/ForgetPassword.vue'),
    meta: { title: '忘记密码', isPublic: true }
  },
  {
    path: '/404',
    name: '404',
    component: () => import('@/views/error/404.vue'),
    meta: { title: '404' }
  },
]

const frontendRoutes = [
  {
    path: '/',
    component: () => import('@/layouts/FrontendLayout.vue'),
    children: [
      {
        path: '',
        name: 'Home',
        component: () => import('@/views/frontend/Home.vue'),
        meta: { title: '首页' }
      },
      {
        path: 'about',
        name: 'About',
        component: () => import('@/views/frontend/About.vue'),
        meta: { title: '关于我们', isPublic: true }
      },
      {
        path: 'book/list',
        name: 'FrontendBookList',
        component: () => import('@/views/frontend/book/BookList.vue'),
        meta: { title: '图书列表' }
      },
      {
        path: 'ai-chat',
        name: 'AiChat',
        component: () => import('@/views/frontend/ai/AiChat.vue'),
        meta: { title: 'AI助手', requiresAuth: true }
      },
      {
        path: 'book/detail/:id',
        name: 'FrontendBookDetail',
        component: () => import('@/views/frontend/book/BookDetail.vue'),
        meta: { title: '图书详情' }
      },
      {
        path: 'ranking',
        name: 'RankingList',
        component: () => import('@/views/frontend/RankingList.vue'),
        meta: { title: '图书榜单' }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/frontend/user/Profile.vue'),
        meta: { title: '个人信息', requiresAuth: true }
      },
      {
        path: 'book/borrow/:id',
        name: 'BorrowConfirm',
        component: () => import('@/views/frontend/borrow/BorrowConfirm.vue'),
        meta: { title: '借阅确认', requiresAuth: true }
      },
      {
        path: 'user/borrow',
        name: 'UserBorrow',
        component: () => import('@/views/frontend/user/UserBorrow.vue'),
        meta: { title: '我的借阅', requiresAuth: true }
      },
      {
        path: 'recommendation',
        name: 'UserRecommendation',
        component: () => import('@/views/frontend/recommendation/UserRecommendation.vue'),
        meta: { title: '个性化推荐', requiresAuth: true }
      },
      {
        path: 'all-recommendations',
        name: 'AllRecommendations',
        component: () => import('@/views/frontend/recommendation/UserRecommendation.vue'),
        meta: { title: '全部推荐', requiresAuth: true }
      },
      {
        path: 'user/collection',
        name: 'UserCollection',
        component: () => import('@/views/frontend/user/UserCollection.vue'),
        meta: { title: '我的收藏', requiresAuth: true }
      },
      {
        path: 'user/comment',
        name: 'UserComment',
        component: () => import('@/views/frontend/user/UserComment.vue'),
        meta: { title: '我的评论', requiresAuth: true }
      },
    ]
  }
]

const backendRoutes = [
  {
    path: '/back',
    component: () => import('@/layouts/BackendLayout.vue'),
    redirect: '/back/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/backend/Dashboard.vue'),
        meta: { title: '控制台', requiresAuth: true }
      },
      {
        path: 'user-management',
        name: 'UserManagement',
        component: () => import('@/views/backend/user/UserManagement.vue'),
        meta: { title: '用户管理', requiresAuth: true, roles: ['ADMIN'] }
      },
      {
        path: 'book/management',
        name: 'BookManagement',
        component: () => import('@/views/backend/book/BookManagement.vue'),
        meta: { title: '图书管理', requiresAuth: true, roles: ['ADMIN', 'LIBRARIAN'] }
      },
      {
        path: 'book/category',
        name: 'CategoryManagement',
        component: () => import('@/views/backend/book/CategoryManagement.vue'),
        meta: { title: '分类管理', requiresAuth: true, roles: ['ADMIN', 'LIBRARIAN'] }
      },
      {
        path: 'borrow/management',
        name: 'BorrowManagement',
        component: () => import('@/views/backend/borrow/BorrowManagement.vue'),
        meta: { title: '借阅管理', requiresAuth: true, roles: ['ADMIN', 'LIBRARIAN'] }
      },
      {
        path: 'comment/management',
        name: 'CommentManagement',
        component: () => import('@/views/backend/comment/CommentManagement.vue'),
        meta: { title: '评论管理', requiresAuth: true, roles: ['ADMIN', 'LIBRARIAN'] }
      },
      {
        path: 'system/config',
        name: 'ConfigManagement',
        component: () => import('@/views/backend/system/ConfigManagement.vue'),
        meta: { title: '系统配置', requiresAuth: true, roles: ['ADMIN'] }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) {
      return savedPosition
    }
    return { top: 0, left: 0 }
  },
  routes: [
    ...frontendRoutes,
    ...backendRoutes,
    ...constantRoutes,
    
    {
      path: '/:pathMatch(.*)*',
      redirect: '/404'
    }
  ]
})

async function validateCurrentUser(userStore, redirectPath) {
  const currentToken = userStore.token
  const data = await request.get('/user/current', null, {
    showDefaultMsg: false,
    authRedirectPath: redirectPath
  })

  userStore.setUserInfo({
    ...data,
    token: currentToken
  })
}

router.beforeEach(async (to, from, next) => {
  
  if (to.meta.title) {
    document.title = `${to.meta.title} - Book Management Template`
  }

  const userStore = useUserStore();
  
  
  if (to.meta.isPublic) {
    next();
    return;
  }

  
  if (to.matched.some(record => record.meta.requiresAuth) && !userStore.isLoggedIn) {
    ElMessage.warning(to.path === '/ai-chat' ? '请先登录后再使用 AI 助手' : '请先登录后再访问该页面')

    next({
      path: '/login',
      query: { redirect: to.fullPath }
    });
    return;
  }

  if (to.matched.some(record => record.meta.requiresAuth)) {
    try {
      await validateCurrentUser(userStore, to.fullPath)
    } catch (error) {
      if (String(error?.code) === '401' || error?.code === 401) {
        next(false)
        return
      }
    }
  }

  
  if (to.meta.roles && to.meta.roles.length > 0) {
  
    const hasRole = to.meta.roles.includes(userStore.roleType);
    if (!hasRole) {
      console.log("无权限，"+userStore.roleType)
      ElMessage.warning('权限不足，无法访问该版块')
      next(to.path.startsWith('/back') ? '/back/dashboard' : '/');
      return;
    }
  }

  
  if (userStore.isLoggedIn && (to.path === '/login' || to.path === '/register' || to.path === '/forget')) {
    next('/');
    return;
  }

  next();
})

router.afterEach(() => {
  document.body.style.overflow = ''
  document.documentElement.style.overflow = ''
  
  document.body.classList.remove('el-popup-parent--hidden')
})

export default router
