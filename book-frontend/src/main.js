// Frontend source file for main.
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import { useUserStore } from '@/store/user'

import ElementPlus from 'element-plus'

import './assets/style/element-variables.scss'

import './assets/style/global.scss'

const app = createApp(App)
const pinia = createPinia()
const userStore = useUserStore(pinia)

window.addEventListener('auth-expired', () => {
  userStore.userInfo = {}
  userStore.token = ''
  userStore.expiryNotifications = []
  userStore.overdueNotifications = []
})

app.use(pinia)
app.use(router)
app.use(ElementPlus)
app.mount('#app')
