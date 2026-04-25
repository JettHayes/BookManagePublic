// Frontend source file for user.
import { defineStore } from 'pinia'
import { ElMessage } from 'element-plus'
import { ref, computed } from 'vue'
import request from '@/utils/request'

export const useUserStore = defineStore('user', () => {
  const AI_CHAT_HISTORY_KEY_PREFIX = 'ai_chat_history_'

  
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || '{}'))
  const token = ref(localStorage.getItem('token') || '')
  const expiryNotifications = ref([])
  const overdueNotifications = ref([])
  
  
  const isLoggedIn = computed(() => Boolean(token.value))
  const roleType = computed(() => userInfo.value.roleType || '')
  const userId = computed(() => userInfo.value.id)
  
  const allNotifications = computed(() => [...expiryNotifications.value, ...overdueNotifications.value])
  
  
  

  function setUserInfo(info) {
    userInfo.value = info
    localStorage.setItem('userInfo', JSON.stringify(info))
    
    if (info.token) {
      token.value = info.token
      localStorage.setItem('token', info.token)
    }
  }
  
  

  async function fetchExpiryNotifications() {
    if (!isLoggedIn.value || !userId.value) return;
    
    try {
      const res = await request.get('/borrow/soon-to-expire', {
        userId: userId.value
      }, {
        showDefaultMsg: false,
        redirectOn401: false,
        showAuthExpiredMsg: true,
        authExpiredMsg: '登录已失效，已切换为未登录状态'
      });
      
      if (res && Array.isArray(res)) {
        expiryNotifications.value = res;
      } else {
        expiryNotifications.value = [];
      }
    } catch (error) {
      console.error('获取借阅到期提醒失败:', error);
      expiryNotifications.value = [];
    }
  }
  
  

  async function fetchOverdueNotifications() {
    if (!isLoggedIn.value || !userId.value) return;
    
    try {
      const res = await request.get('/borrow/overdue', {
        userId: userId.value
      }, {
        showDefaultMsg: false,
        redirectOn401: false,
        showAuthExpiredMsg: true,
        authExpiredMsg: '登录已失效，已切换为未登录状态'
      });
      
      if (res && Array.isArray(res)) {
        overdueNotifications.value = res;
      } else {
        overdueNotifications.value = [];
      }
    } catch (error) {
      console.error('获取已逾期借阅提醒失败:', error);
      overdueNotifications.value = [];
    }
  }
  
  

  async function fetchAllNotifications() {
    await Promise.all([
      fetchExpiryNotifications(),
      fetchOverdueNotifications()
    ]);
  }
  
  

  async function logout() {
    try {
      
      userInfo.value = {}
      token.value = ''
      expiryNotifications.value = []
      overdueNotifications.value = []
      
      
      localStorage.removeItem('userInfo')
      localStorage.removeItem('token')

      
      Object.keys(sessionStorage).forEach(key => {
        if (key.startsWith(AI_CHAT_HISTORY_KEY_PREFIX)) {
          sessionStorage.removeItem(key)
        }
      })

      ElMessage.success('退出登录成功')
      return true
    } catch (error) {
      console.error('退出登录失败:', error)
      return false
    }
  }
  
  return {
    userInfo,
    token,
    isLoggedIn,
    roleType,
    userId,
    expiryNotifications,
    overdueNotifications,
    allNotifications,
    setUserInfo,
    fetchExpiryNotifications,
    fetchOverdueNotifications,
    fetchAllNotifications,
    logout
  }
}, {
  persist: true
})
