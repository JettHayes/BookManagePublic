// Frontend source file for request.
import axios from 'axios'
import { ElMessage } from 'element-plus'

const rawBase = import.meta.env.VITE_BASE_API
const baseURL = (typeof rawBase === 'string' ? rawBase.trim() : '') || '/api'

const service = axios.create({
  baseURL,
  timeout: 15000, 
  headers: {
    'Content-Type': 'application/json;charset=utf-8'
  }
})

let isRedirectingToLogin = false
let hasShownAuthExpiredMessage = false

function clearAuthState() {
  localStorage.removeItem('token')
  localStorage.removeItem('userInfo')
  localStorage.removeItem('menus')

  Object.keys(sessionStorage).forEach(key => {
    if (key.startsWith('ai_chat_history_')) {
      sessionStorage.removeItem(key)
    }
  })

  window.dispatchEvent(new Event('auth-expired'))
}

function redirectToLogin(options = {}) {
  if (isRedirectingToLogin) return

  isRedirectingToLogin = true
  clearAuthState()

  const currentPath = options.redirectPath || `${window.location.pathname}${window.location.search}`
  const redirect = currentPath && currentPath !== '/login'
    ? `?redirect=${encodeURIComponent(currentPath)}`
    : ''

  window.setTimeout(() => {
    window.location.href = `/login${redirect}`
  }, 300)
}

function handleAuthExpired(message = '未登录或登录已过期，请重新登录', options = {}) {
  const { redirect = true, showMessage = true } = options

  if (!redirect) {
    clearAuthState()
  }

  if (showMessage && !hasShownAuthExpiredMessage) {
    hasShownAuthExpiredMessage = true
    ElMessage.error(message)
    window.setTimeout(() => {
      hasShownAuthExpiredMessage = false
    }, 1500)
  }

  if (redirect) {
    redirectToLogin(options)
  }
}

async function parseBlobJson(blob) {
  const contentType = blob?.type || ''
  if (!contentType.includes('json')) {
    return null
  }

  try {
    return JSON.parse(await blob.text())
  } catch (error) {
    return null
  }
}

function handleBusinessResponse(res, config = {}) {
  const authOptions = {
    redirect: config.redirectOn401 !== false,
    showMessage: config.showAuthExpiredMsg !== false,
    message: config.authExpiredMsg,
    redirectPath: config.authRedirectPath
  }

  if (res.code === "401") {
    handleAuthExpired(authOptions.message || '未登录或登录已过期，请重新登录', authOptions)
  }

  const showDefaultMsg = config.showDefaultMsg !== false

  if (res.code === "200") {
    try {
      if (config.successMsg) {
        ElMessage.success(config.successMsg)
      } else if (showDefaultMsg && config.method && config.method.toLowerCase() !== 'get') {
        ElMessage.success('操作成功')
      }

      if (typeof config.onSuccess === 'function') {
        config.onSuccess(res.data)
      }

      return res.data
    } catch (err) {
      console.error('Success handler error:', err)
      return res.data
    }
  }

  try {
    if (config.errorMsg) {
      ElMessage.error(config.errorMsg)
    } else if (showDefaultMsg) {
      let errorMessage = res.msg || '请求失败'

      switch (res.code) {
        case "401":
          errorMessage = '未登录或登录已过期，请重新登录'
          break
        case "403":
          errorMessage = '没有权限进行此操作'
          break
        case "404":
          errorMessage = '请求的资源不存在'
          break
        case "500":
          errorMessage = '服务器内部错误'
          break
        default:
          errorMessage = res.msg || `请求失败(${res.code})`
      }

      if (res.code !== "401") {
        ElMessage.error(errorMessage)
      }
    }

    if (typeof config.onError === 'function') {
      config.onError(res)
    }

    return Promise.reject({
      code: res.code,
      message: res.msg || '请求失败',
      data: res.data,
      type: 'business'
    })
  } catch (err) {
    console.error('Error handler error:', err)
    return Promise.reject(err)
  }
}

service.interceptors.request.use(
  config => {
    if (config.data instanceof FormData) {
      delete config.headers['Content-Type']
    }

    const token = localStorage.getItem('token')
    if (token) {
      
      config.headers['token'] = token
    }
    return config
  },
  error => {
    console.error('请求错误：', error)
    return Promise.reject(error)
  }
)

service.interceptors.response.use(
  async response => {
    const config = response.config || {}
    const res = response.data

    if (config.responseType === 'blob' && res instanceof Blob) {
      const json = await parseBlobJson(res)
      if (json) {
        return handleBusinessResponse(json, config)
      }

      return res
    }

    return handleBusinessResponse(res, config)
  },
  error => {
    const config = error.config || {}
    const authOptions = {
      redirect: config.redirectOn401 !== false,
      showMessage: config.showAuthExpiredMsg !== false,
      message: config.authExpiredMsg,
      redirectPath: config.authRedirectPath
    }

    if (error.response?.status === 401) {
      handleAuthExpired(authOptions.message || '未授权，请重新登录', authOptions)
    }
    
    
    if (typeof config.onError === 'function') {
      try {
        config.onError(error)
      } catch (err) {
        console.error('Error callback error:', err)
      }
    }
    
    
    if (config.showDefaultMsg !== false) {
      let message = config.errorMsg || '网络请求失败，请稍后重试'
      
      if (error.response) {
        switch (error.response.status) {
          case 400:
            message = '请求参数错误'
            break
          case 401:
            message = '未授权，请重新登录'
            handleAuthExpired(authOptions.message || message, authOptions)
            break
          case 403:
            message = '拒绝访问'
            break
          case 404:
            message = '请求的资源不存在'
            break
          case 408:
            message = '请求超时'
            break
          case 500:
            message = '服务器内部错误'
            break
          case 501:
            message = '服务未实现'
            break
          case 502:
            message = '网关错误'
            break
          case 503:
            message = '服务不可用'
            break
          case 504:
            message = '网关超时'
            break
          default:
            message = error.response.data?.msg || `请求失败(${error.response.status})`
        }
      } else if (error.code === 'ECONNABORTED') {
        message = '请求超时，请检查网络连接'
      } else if (error.message?.includes('Network Error')) {
        message = '网络连接失败，请检查网络设置'
      }
      
      
      if (error.response?.status !== 401) {
        ElMessage({
          message: message,
          type: 'error',
          duration: 5000,
          showClose: true
        })
      }
    }
    
    
    return Promise.reject({
      code: error.response?.status,
      message: error.message,
      data: error.response?.data,
      type: 'http', 
      originalError: error
    })
  }
)

const request = {
  get(url, params, config = {}) {
    return service.get(url, { params, ...config })
  },
  
  post(url, data, config = {}) {
    return service.post(url, data, config)
  },
  
  put(url, data, config = {}) {
    return service.put(url, data, config)
  },
  
  delete(url, config = {}) {
    return service.delete(url, config)
  }
}

export default request 
