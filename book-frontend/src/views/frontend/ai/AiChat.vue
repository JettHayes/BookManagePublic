<!-- Frontend component for AiChat. -->
<template>
  <div class="ai-chat-container">
    
    <div class="chat-header">
      <div class="header-left">
        <div class="avatar-wrapper">
          <span class="avatar-icon">🤖</span>
        </div>
        <div class="header-info">
          <h3 class="assistant-name">AI助手</h3>
          <span class="assistant-status">
            <span class="status-dot" :class="{ active: isStreaming }"></span>
            {{ isStreaming ? '正在思考...' : '在线' }}
          </span>
        </div>
      </div>
      <div class="header-right">
        <el-tooltip :content="enableThinking ? '已开启深度思考' : '开启后回答更深入'" placement="bottom">
          <div class="header-toggle" :class="{ active: enableThinking }" @click="enableThinking = !enableThinking">
            <el-icon>
              <MagicStick />
            </el-icon>
            <span>深度思考</span>
          </div>
        </el-tooltip>
        <el-tooltip :content="enableWebSearch ? '已开启联网搜索' : '开启后可补充外部信息'" placement="bottom">
          <div class="header-toggle" :class="{ active: enableWebSearch }" @click="enableWebSearch = !enableWebSearch">
            <el-icon>
              <Search />
            </el-icon>
            <span>联网搜索</span>
          </div>
        </el-tooltip>
        <el-button text class="clear-button" @click="clearHistory" :icon="Delete">清空</el-button>
      </div>
    </div>

    
    <div class="chat-messages" ref="messagesContainer">
      
      <div v-if="showWelcomeSection" class="welcome-section">
        <div class="welcome-avatar">🤖</div>
        <h2 class="welcome-title">你好，我是AI助手 👋</h2>
        <p class="welcome-desc">
          这是图书管理模板的阅读助手示例，可用于图书推荐、阅读问答和功能引导。
        </p>
        
        <div class="quick-questions">
          <div v-for="(q, i) in quickQuestions" :key="i" class="quick-question-btn" @click="sendQuickQuestion(q.text)">
            <span class="quick-icon">{{ q.icon }}</span>
            <span class="quick-text">{{ q.text }}</span>
          </div>
        </div>
      </div>

      
      <template v-for="(msg, index) in messages">
        
        <div v-if="msg.role === 'user'" :key="'user-' + index" class="message-row user-message">
          <div class="message-bubble user-bubble">
            <p>{{ msg.content }}</p>
          </div>
          <el-avatar class="user-avatar" :src="userAvatar">
            {{ userAvatarText }}
          </el-avatar>
        </div>

        
        <div v-else :key="'ai-' + index" class="message-row ai-message">
          <div class="ai-avatar">🤖</div>
          <div class="message-bubble ai-bubble">
            
            <div v-if="msg.thinking" class="thinking-block">
              <div class="thinking-header" @click="msg.thinkingExpanded = !msg.thinkingExpanded">
                <div class="thinking-title-group">
                  <el-icon>
                    <MagicStick />
                  </el-icon>
                  <div>
                    <span class="thinking-title">深度思考</span>
                    <span class="thinking-subtitle">{{ msg.thinkingExpanded ? '已展开推理过程' : '点击查看推理过程' }}</span>
                  </div>
                </div>
                <el-icon class="expand-icon" :class="{ expanded: msg.thinkingExpanded }">
                  <ArrowDown />
                </el-icon>
              </div>
              
              <div v-show="msg.thinkingExpanded" class="thinking-content" v-html="renderMarkdown(msg.thinking)"></div>
            </div>
            
            
            <div class="ai-content" v-html="renderMarkdown(msg.content)"></div>
          </div>
        </div>
      </template>

      
      <div v-if="isStreaming" class="message-row ai-message">
        <div class="ai-avatar">🤖</div>
        <div class="message-bubble ai-bubble">
          
          <div v-if="currentThinking" class="thinking-block">
            <div class="thinking-header" @click="streamThinkingExpanded = !streamThinkingExpanded">
              <div class="thinking-title-group">
                <el-icon>
                  <MagicStick />
                </el-icon>
                <div>
                  <span class="thinking-title">正在深度思考</span>
                  <span class="thinking-subtitle">实时展示推理过程</span>
                </div>
              </div>
              <span class="thinking-live-badge">思考中</span>
              <el-icon class="expand-icon" :class="{ expanded: streamThinkingExpanded }">
                <ArrowDown />
              </el-icon>
            </div>
            <div v-show="streamThinkingExpanded" class="thinking-content" v-html="renderMarkdown(currentThinking)">
            </div>
          </div>
          
          
          <div v-if="currentReply" class="ai-content" v-html="renderMarkdown(currentReply)"></div>
          
          <div v-if="!currentReply && !currentThinking" class="typing-indicator">
            <span class="dot"></span>
            <span class="dot"></span>
            <span class="dot"></span>
          </div>
        </div>
      </div>

      
      <div v-if="errorMsg" class="error-tip">
        <el-icon>
          <WarningFilled />
        </el-icon>
        {{ errorMsg }}
      </div>
    </div>

    
    <div class="chat-input-area">
      <div class="input-wrapper">
        <el-input v-model="userInput" :placeholder="isStreaming ? 'AI助手正在回复中...' : '输入你的问题...'" :disabled="isStreaming"
          :autosize="{ minRows: 1, maxRows: 4 }" type="textarea" resize="none"
          @keydown.enter.exact.prevent="sendMessage" />
        <el-button class="send-btn" :icon="isStreaming ? CloseBold : Promotion"
          :disabled="!isStreaming && !userInput.trim()" @click="isStreaming ? stopStream() : sendMessage()"
          circle type="primary" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, nextTick, onMounted, watch } from 'vue'
import { useUserStore } from '@/store/user'
import { marked } from 'marked'
import DOMPurify from 'dompurify'
import { Delete, Promotion, MagicStick, ArrowDown, WarningFilled, Search, CloseBold } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const userStore = useUserStore()
const userAvatar = computed(() => userStore.userInfo?.avatar ? `/api${userStore.userInfo.avatar}` : '')
const userAvatarText = computed(() => {
  const name = userStore.userInfo?.name || userStore.userInfo?.username || 'U'
  return String(name).trim().charAt(0).toUpperCase()
})
const showWelcomeSection = computed(() => !messages.value.some(m => m.role === 'user'))

const messages = ref([])           
const userInput = ref('')          
const isStreaming = ref(false)     
const enableThinking = ref(false)  
const enableWebSearch = ref(false) 
const currentReply = ref('')       
const currentThinking = ref('')    
const errorMsg = ref('')           
const messagesContainer = ref(null)
const streamThinkingExpanded = ref(true) 
const streamAbortController = ref(null)
const isManualStop = ref(false)

marked.setOptions({
  breaks: true,
  gfm: true
})

const quickQuestions = [
  { icon: '📚', text: '推荐几本书' },
  { icon: '🔥', text: '热门图书有哪些' },
  { icon: '🆕', text: '最近有什么新书' },
  { icon: '💡', text: '给我一些阅读建议' }
]

function getCacheKey() {
  const userId = userStore.userId || 'guest'
  return `ai_chat_history_${userId}`
}

function clearAiChatCache() {
  Object.keys(sessionStorage).forEach(key => {
    if (key.startsWith('ai_chat_history_')) {
      sessionStorage.removeItem(key)
    }
  })
}

function saveHistory() {
  try {
    
    const data = messages.value.map(m => ({
      role: m.role,
      content: m.content,
      thinking: m.thinking || ''
    }))
    sessionStorage.setItem(getCacheKey(), JSON.stringify(data))
  } catch (e) {
    console.warn('保存对话历史失败', e)
  }
}

function loadHistory() {
  try {
    const raw = sessionStorage.getItem(getCacheKey())
    if (!raw) {
      messages.value = []
      return
    }

    const data = JSON.parse(raw)
    messages.value = data.map(m => ({
      ...m,
      thinkingExpanded: false
    }))
  } catch (e) {
    console.warn('恢复对话历史失败', e)
    messages.value = []
  }
}

function normalizeBookTitleBold(text) {
  return text.replace(/\*\*([^*]*?)\*\*/g, (match, content) => {
    const titles = content.match(/《[^》]+》/g)
    if (!titles || titles.length === 0) {
      return match
    }

    return content.replace(/《[^》]+》/g, title => `**${title}**`)
  })
}

function normalizeMarkdownSyntax(text) {
  return text
    .split(/\r?\n/)
    .map(line => {
      let normalizedLine = line

      normalizedLine = normalizedLine.replace(/^(#{1,6})([^\s#])/u, '$1 $2')
      normalizedLine = normalizedLine.replace(/^(\s*[-+*])([^\s])/u, '$1 $2')
      normalizedLine = normalizedLine.replace(/^(\s*\d+\.)([^\s])/u, '$1 $2')

      return normalizedLine
    })
    .join('\n')
}

function renderMarkdown(text) {
  if (!text) return ''
  return DOMPurify.sanitize(marked(normalizeMarkdownSyntax(normalizeBookTitleBold(text))))
}

async function scrollToBottom() {
  await nextTick()
  if (messagesContainer.value) {
    messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
  }
}

function getUserToken() {
  return userStore.token || localStorage.getItem('token') || ''
}

async function sendMessage(options = {}) {
  const { presetText = '', silentUser = false } = options
  const text = (presetText || userInput.value).trim()
  if (!text || isStreaming.value) return

  const token = getUserToken()
  if (!token) {
    errorMsg.value = '请先登录后再使用 AI 助手'
    ElMessage.warning('请先登录后再使用 AI 助手')
    return
  }

  errorMsg.value = ''
  if (!silentUser) {
    messages.value.push({ role: 'user', content: text })
  }
  userInput.value = ''
  scrollToBottom()

  
  isStreaming.value = true
  currentReply.value = ''
  currentThinking.value = ''
  streamThinkingExpanded.value = true
  isManualStop.value = false
  streamAbortController.value = new AbortController()

  try {
    const userId = userStore.userId || ''
    
    const historyForApi = messages.value
      .filter(m => m.role === 'user' || m.role === 'assistant')
      .slice(-20)
      .map(m => ({ role: m.role, content: m.content }))
    
    if (!silentUser) {
      historyForApi.pop()
    }

    
    const requestBody = {
      message: text,
      userId: userId ? parseInt(userId) : null,
      thinking: enableThinking.value,
      webSearch: enableWebSearch.value
    }
    if (historyForApi.length > 0) {
      
      requestBody.history = JSON.stringify(historyForApi)
    }

    const response = await fetch('/api/ai/stream', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Accept': 'text/event-stream',
        'token': token
      },
      body: JSON.stringify(requestBody),
      signal: streamAbortController.value.signal
    })

    if (!response.ok) {
      if (response.status === 401) {
        throw new Error('UNAUTHORIZED')
      }
      throw new Error(`HTTP ${response.status}`)
    }

    const reader = response.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''

    let streamEnded = false
    while (!streamEnded) {
      const { done, value } = await reader.read()
      if (done) {
        streamEnded = true
        break
      }

      buffer += decoder.decode(value, { stream: true })

      
      let eventEnd
      while ((eventEnd = buffer.indexOf('\n\n')) !== -1) {
        const eventBlock = buffer.slice(0, eventEnd).trim()
        buffer = buffer.slice(eventEnd + 2)

        if (!eventBlock) continue

        
        const lines = eventBlock.split('\n')
        for (const rawLine of lines) {
          const line = rawLine.trim()
          if (!line) continue

          if (line.startsWith('data:')) {
            const data = line.startsWith('data: ') ? line.slice(6) : line.slice(5)

            if (data === '[DONE]') {
              finishStream()
              return
            }
            if (data === '[RATE_LIMIT]') {
              errorMsg.value = '当前请求过于频繁，请稍后再试'
              finishStream()
              return
            }
            if (data === '[ERROR]') {
              errorMsg.value = '抱歉，AI 回复出现异常，请重试'
              finishStream()
              return
            }

            
            if (data.startsWith('【think】')) {
              currentThinking.value += data.slice(7).replace(/\\n/g, '\n')
              scrollToBottom()
            } else {
              currentReply.value += data.replace(/\\n/g, '\n')
              scrollToBottom()
            }
          }
        }
      }
    }

    
    finishStream()
  } catch (e) {
    if (e.name === 'AbortError' || isManualStop.value) {
      finishStream()
      return
    }

    console.error('SSE 请求失败:', e)
    if (e.message === 'UNAUTHORIZED') {
      errorMsg.value = '登录已过期，请重新登录后再使用 AI 助手'
      ElMessage.error('登录已过期，请重新登录')
    } else {
      errorMsg.value = '网络异常，请检查连接后重试'
    }
    finishStream()
  }
}

function finishStream() {
  if (currentReply.value || currentThinking.value) {
    messages.value.push({
      role: 'assistant',
      content: currentReply.value,
      thinking: currentThinking.value || '',
      thinkingExpanded: false
    })
  }
  streamAbortController.value = null
  isManualStop.value = false
  currentReply.value = ''
  currentThinking.value = ''
  isStreaming.value = false
  saveHistory()
  scrollToBottom()
}

function stopStream() {
  if (!isStreaming.value || !streamAbortController.value) return
  isManualStop.value = true
  streamAbortController.value.abort()
}

function sendQuickQuestion(text) {
  sendMessage({ presetText: text })
}

async function clearHistory() {
  try {
    await ElMessageBox.confirm('确定清空所有对话记录？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    messages.value = []
    sessionStorage.removeItem(getCacheKey())
    ElMessage.success('对话已清空')
  } catch {
    
  }
}

onMounted(() => {
  loadHistory()
  scrollToBottom()
})

watch(messages, () => {
  saveHistory()
}, { deep: true })

watch(() => userStore.userId, () => {
  clearAiChatCache()
  messages.value = []
  currentReply.value = ''
  currentThinking.value = ''
  errorMsg.value = ''
  scrollToBottom()
})
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;
@use '@/assets/style/mixins' as *;

$primary-gradient: linear-gradient(135deg, $color-primary, $color-primary-dark);
$ease: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);

:global(.main-content:has(.ai-chat-container)) {
  display: flex;
  align-items: flex-start;
  justify-content: center;
  padding: $space-lg $space-lg;
}

.ai-chat-container {
  display: flex;
  flex-direction: column;
  min-height: 620px;
  height: min(780px, calc(100vh - 190px));
  width: 100%;
  max-width: 960px;
  position: relative;
  overflow: hidden;
  border-radius: $radius-lg;
  box-shadow: $shadow-lg;
  background: linear-gradient(160deg, $color-bg-page 0%, rgba($color-primary-lighter, 0.92) 40%, rgba($color-accent-light, 0.72) 100%);
}

.chat-header {
  @include glass;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: $space-md $space-lg;
  border-bottom: 1px solid rgba($color-primary, 0.08);
  box-shadow: 0 2px 16px rgba(31, 38, 135, 0.06);
  z-index: 10;
  flex-shrink: 0;

  .header-left {
    display: flex;
    align-items: center;
    gap: $space-md;

    .avatar-wrapper {
      width: 42px;
      height: 42px;
      border-radius: 50%;
      background: $primary-gradient;
      display: flex;
      align-items: center;
      justify-content: center;
      box-shadow: 0 4px 12px rgba($color-primary, 0.3);

      .avatar-icon {
        font-size: 22px;
        filter: drop-shadow(0 1px 2px rgba(0, 0, 0, 0.1));
      }
    }

    .header-info {
      .assistant-name {
        font-size: $text-md;
        font-weight: 700;
        color: $color-text-primary;
        margin: 0;
        line-height: 1.3;
      }

      .assistant-status {
        font-size: $text-xs;
        color: $color-text-tertiary;
        display: flex;
        align-items: center;
        gap: 5px;

        .status-dot {
          width: 7px;
          height: 7px;
          border-radius: 50%;
          background-color: $color-success;
          display: inline-block;

          &.active {
            background-color: $color-primary;
            animation: pulse-dot 1.5s infinite;
          }
        }
      }
    }
  }

  .header-right {
    display: flex;
    align-items: center;
    gap: $space-sm;

    .header-toggle {
      display: flex;
      align-items: center;
      gap: $space-sm;
      padding: 8px 12px;
      border-radius: $radius-full;
      cursor: pointer;
      font-size: $text-sm;
      font-weight: 500;
      color: $color-text-secondary;
      background: rgba(255, 255, 255, 0.78);
      border: 1px solid rgba($color-primary, 0.08);
      box-shadow: 0 6px 18px rgba(15, 23, 42, 0.06);
      transition: $ease;
      user-select: none;

      &:hover {
        background: rgba($color-primary, 0.08);
        color: $color-primary;
        border-color: rgba($color-primary, 0.18);
        transform: translateY(-1px);
      }

      &.active {
        background: linear-gradient(135deg, rgba($color-primary, 0.14), rgba($color-primary, 0.22));
        color: $color-primary;
        border-color: rgba($color-primary, 0.24);
      }

      .el-icon {
        font-size: $text-base;
        transition: $ease;
        flex-shrink: 0;
      }

      span {
        line-height: 1;
        white-space: nowrap;
        color: $color-text-primary;
      }
    }

    .clear-button {
      padding: 8px 10px;
      border-radius: $radius-full;
      color: $color-text-secondary;
    }
  }
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: $space-lg $space-lg $space-md;
  scroll-behavior: smooth;
  scrollbar-width: none;
  -ms-overflow-style: none;

  &::-webkit-scrollbar {
    display: none;
  }
}

.welcome-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 60px $space-lg $space-lg;
  animation: fadeInUp 0.6s ease-out;

  .welcome-avatar {
    font-size: 56px;
    margin-bottom: $space-md;
    animation: float 3s ease-in-out infinite;
  }

  .welcome-title {
    font-size: $text-2xl;
    font-weight: 700;
    color: $color-text-primary;
    margin: 0 0 $space-sm;
    background: $primary-gradient;
    -webkit-background-clip: text;
    -webkit-text-fill-color: transparent;
  }

  .welcome-desc {
    font-size: $text-base;
    color: $color-text-secondary;
    line-height: 1.7;
    max-width: 420px;
    margin: 0 0 $space-xl;
  }
}

.quick-questions {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: $space-md;
  width: min(560px, 100%);

  .quick-question-btn {
    @include glass;
    display: flex;
    align-items: center;
    justify-content: flex-start;
    gap: $space-sm;
    min-height: 52px;
    padding: 0 $space-md;
    border-radius: 18px;
    cursor: pointer;
    font-size: $text-sm;
      color: $color-text-secondary;
    transition: $ease;
    box-shadow: 0 8px 20px rgba(31, 38, 135, 0.08);
    background: rgba(255, 255, 255, 0.82);
    border: 1px solid rgba(255, 255, 255, 0.72);

    .quick-icon {
      width: 28px;
      height: 28px;
      border-radius: 50%;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      font-size: $text-base;
      background: rgba($color-primary, 0.1);
      color: $color-primary;
      flex-shrink: 0;
      transition: $ease;
    }

    .quick-text {
      font-weight: 500;
      line-height: 1.35;
      text-align: left;
    }

    &:hover {
      background: $primary-gradient;
      color: $color-text-inverse;
      transform: translateY(-2px);
      box-shadow: 0 6px 20px rgba($color-primary, 0.3);
      border-color: transparent;

      .quick-icon {
        background: rgba(255, 255, 255, 0.18);
        color: $color-text-inverse;
        transform: scale(1.15);
      }
    }
  }
}

.message-row {
  display: flex;
  align-items: flex-start;
  gap: $space-sm;
  margin-bottom: $space-lg;
  animation: fadeInUp 0.35s ease-out;

  &.user-message {
    justify-content: flex-end;
  }

  &.ai-message {
    justify-content: flex-start;
  }
}

.ai-avatar,
.user-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  flex-shrink: 0;
  margin-top: 2px;
}

.ai-avatar {
  background: $primary-gradient;
  box-shadow: 0 3px 10px rgba($color-primary, 0.25);
}

.user-avatar {
  background: linear-gradient(135deg, $color-accent, $color-primary-dark);
  box-shadow: 0 3px 10px rgba($color-primary, 0.25);
  color: $color-text-inverse;
  font-weight: 600;
  overflow: hidden;

  :deep(img) {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }
}

.message-bubble {
  max-width: 75%;
  padding: $space-md $space-md;
  border-radius: $radius-lg;
  line-height: 1.6;
  font-size: $text-base;
  word-break: break-word;
  position: relative;

  &.user-bubble {
    background: linear-gradient(135deg, $color-primary 0%, #1e40af 100%);
    color: $color-text-inverse;
    border: 1px solid rgba(255, 255, 255, 0.18);
    border-bottom-right-radius: 4px;
    box-shadow: 0 8px 18px rgba($color-primary-dark, 0.28);

    p {
      margin: 0;
      color: $color-text-inverse;
      font-weight: 600;
      text-shadow: 0 1px 2px rgba(15, 23, 42, 0.18);
      white-space: pre-wrap;
    }
  }

  &.ai-bubble {
    @include glass;
    background: rgba(248, 250, 252, 0.94);
    border: 1px solid rgba($color-primary, 0.08);
    border-bottom-left-radius: 4px;
    box-shadow: $shadow-lg;
    color: $color-text-primary;
  }
}

.thinking-block {
  background: linear-gradient(180deg, rgba($color-warning, 0.1), rgba($color-bg-card, 0.9));
  border: 1px solid rgba($color-warning, 0.22);
  border-radius: $radius-lg;
  margin-bottom: $space-sm;
  overflow: hidden;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.55);

  .thinking-header {
    display: flex;
    align-items: center;
    gap: $space-sm;
    padding: $space-sm $space-md;
    cursor: pointer;
    font-size: $text-xs;
    font-weight: 600;
    color: $color-warning;
    user-select: none;
    transition: $ease;

    &:hover {
      background: rgba($color-warning, 0.06);
    }

    .thinking-title-group {
      display: flex;
      align-items: center;
      gap: $space-sm;
      min-width: 0;

      >div {
        display: flex;
        flex-direction: column;
        min-width: 0;
      }
    }

    .thinking-title {
      color: darken($color-warning, 4%);
      line-height: 1.2;
    }

    .thinking-subtitle {
      margin-top: 2px;
      font-size: 11px;
      font-weight: 500;
      color: rgba($color-warning, 0.78);
      line-height: 1.2;
    }

    .thinking-live-badge {
      padding: 3px $space-sm;
      border-radius: $radius-full;
      font-size: 10px;
      line-height: 1;
      color: $color-text-inverse;
      background: linear-gradient(135deg, $color-warning, rgba($color-primary-dark, 0.9));
      box-shadow: 0 4px 10px rgba($color-warning, 0.22);
      animation: pulse-badge 1.4s ease-in-out infinite;
    }

    .expand-icon {
      margin-left: auto;
      transition: transform $duration-normal $ease-default;
      font-size: $text-xs;

      &.expanded {
        transform: rotate(180deg);
      }
    }
  }

  .thinking-content {
    padding: 0 $space-md $space-md;
    font-size: $text-sm;
    color: rgba($color-warning, 0.92);
    line-height: 1.7;
    border-top: 1px dashed rgba($color-warning, 0.15);
    animation: fadeIn 0.25s ease;
  }
}

.ai-content {
  :deep(p) {
    margin: 0 0 $space-sm;

    &:last-child {
      margin-bottom: 0;
    }
  }

  :deep(ul),
  :deep(ol) {
    padding-left: $space-lg;
    margin: $space-xs 0;
  }

  :deep(li) {
    margin-bottom: $space-xs;
  }

  :deep(strong) {
    color: $color-text-primary;
    font-weight: 600;
  }

  :deep(h1),
  :deep(h2),
  :deep(h3),
  :deep(h4) {
    margin: $space-md 0 $space-xs;
    color: $color-text-primary;
    font-weight: 700;
  }

  :deep(h3) {
    font-size: $text-sm;
  }

  :deep(h4) {
    font-size: $text-base;
  }

  :deep(blockquote) {
    border-left: 3px solid $color-primary;
    padding: $space-xs $space-md;
    margin: $space-sm 0;
    background: rgba($color-primary, 0.04);
    border-radius: 0 $radius-sm $radius-sm 0;
    color: $color-text-secondary;
    font-size: $text-sm;
  }

  :deep(code) {
    font-family: 'JetBrains Mono', 'Fira Code', 'Consolas', monospace;
    background: $color-sidebar-bg;
    color: $color-primary-lighter;
    padding: 2px 6px;
    border-radius: 4px;
    font-size: 12.5px;
  }

  :deep(pre) {
    background: $color-sidebar-bg;
    border-radius: $radius-md;
    padding: $space-md;
    margin: $space-sm 0;
    overflow-x: auto;
    box-shadow: inset 0 2px 8px rgba(0, 0, 0, 0.2);

    code {
      background: none;
      padding: 0;
      color: $color-primary-lighter;
      font-size: $text-sm;
      line-height: 1.6;
    }

    &::-webkit-scrollbar {
      height: 4px;
    }

    &::-webkit-scrollbar-thumb {
      background: rgba($color-primary-light, 0.28);
      border-radius: 4px;
    }
  }

  :deep(table) {
    width: 100%;
    border-collapse: collapse;
    margin: $space-sm 0;
    font-size: $text-sm;

    th,
    td {
      border: 1px solid $color-border;
      padding: $space-sm;
      text-align: left;
    }

    th {
      background: rgba($color-primary, 0.06);
      font-weight: 600;
      color: $color-text-primary;
    }

    tr:hover td {
      background: rgba($color-primary, 0.03);
    }
  }

  :deep(a) {
    color: $color-primary;
    text-decoration: none;

    &:hover {
      text-decoration: underline;
    }
  }

  :deep(hr) {
    border: none;
    border-top: 1px solid $color-border;
    margin: $space-md 0;
  }
}

.typing-indicator {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: $space-xs 0;

  .dot {
    width: 8px;
    height: 8px;
    background-color: $color-primary;
    border-radius: 50%;
    animation: bounce 1.4s infinite ease-in-out both;
    opacity: 0.7;

    &:nth-child(1) {
      animation-delay: 0s;
    }

    &:nth-child(2) {
      animation-delay: 0.16s;
    }

    &:nth-child(3) {
      animation-delay: 0.32s;
    }
  }
}

@keyframes bounce {

  0%,
  80%,
  100% {
    transform: scale(0.6);
    opacity: 0.4;
  }

  40% {
    transform: scale(1);
    opacity: 1;
  }
}

.error-tip {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: $space-xs;
  padding: $space-sm $space-md;
  margin: $space-sm auto;
  max-width: 400px;
  background: rgba($color-danger, 0.08);
  border: 1px solid rgba($color-danger, 0.2);
  border-radius: $radius-md;
  color: $color-danger;
  font-size: $text-sm;
  animation: fadeIn 0.3s ease;
}

.chat-input-area {
  @include glass;
  padding: $space-md $space-lg $space-md;
  border-top: 1px solid rgba($color-primary, 0.08);
  box-shadow: 0 -4px 20px rgba(31, 38, 135, 0.05);
  flex-shrink: 0;

  .input-wrapper {
    display: flex;
    align-items: flex-end;
    gap: $space-sm;

    :deep(.el-textarea__inner) {
      border-radius: $radius-full;
      padding: $space-sm $space-md;
      font-size: $text-base;
      line-height: 1.5;
      resize: none;
      box-shadow: 0 2px 12px rgba(31, 38, 135, 0.06);
      border: 1.5px solid $color-border;
      transition: $ease;

      &:focus {
        border-color: $color-primary;
        box-shadow: 0 4px 16px rgba($color-primary, 0.12);
      }
    }

    .send-btn {
      width: 40px;
      height: 40px;
      flex-shrink: 0;
      background: $primary-gradient;
      border: none;
      box-shadow: 0 4px 14px rgba($color-primary, 0.3);
      transition: $ease;

      &:hover:not(:disabled) {
        transform: translateY(-2px);
        box-shadow: 0 6px 20px rgba($color-primary, 0.4);
      }

      &:disabled {
        opacity: 0.5;
        cursor: not-allowed;
      }
    }
  }
}

@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(12px);
  }

  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes fadeIn {
  from {
    opacity: 0;
  }

  to {
    opacity: 1;
  }
}

@keyframes float {

  0%,
  100% {
    transform: translateY(0);
  }

  50% {
    transform: translateY(-8px);
  }
}

@keyframes pulse-dot {

  0%,
  100% {
    opacity: 1;
    transform: scale(1);
  }

  50% {
    opacity: 0.5;
    transform: scale(1.4);
  }
}

@keyframes icon-glow {

  0%,
  100% {
    opacity: 1;
  }

  50% {
    opacity: 0.5;
    transform: scale(1.15);
  }
}

@keyframes pulse-badge {

  0%,
  100% {
    transform: scale(1);
    opacity: 1;
  }

  50% {
    transform: scale(1.05);
    opacity: 0.88;
  }
}

@media (max-width: 768px) {
  .ai-chat-container {
    height: 100vh;
  }

  .chat-header {
    padding: $space-sm $space-md;

    .header-left .avatar-wrapper {
      width: 36px;
      height: 36px;

      .avatar-icon {
        font-size: 18px;
      }
    }

    .header-info .assistant-name {
      font-size: $text-base;
    }

    .header-right {
      width: 100%;
      justify-content: space-between;
      flex-wrap: wrap;

      .header-toggle {
        flex: 1;
        min-width: 0;
        justify-content: center;
        padding: $space-xs $space-sm;

        span {
          font-size: 11px;
        }
      }
    }
  }

  .chat-messages {
    padding: $space-md $space-md;
  }

  .message-bubble {
    max-width: 85%;
    padding: $space-sm $space-md;
    font-size: $text-sm;
  }

  .welcome-section {
    padding: $space-xl $space-md $space-lg;

    .welcome-avatar {
      font-size: 44px;
    }

    .welcome-title {
      font-size: $text-xl;
    }

    .welcome-desc {
      font-size: $text-sm;
    }
  }

  .quick-questions {
    grid-template-columns: 1fr;
    gap: $space-sm;

    .quick-question-btn {
      min-height: 46px;
      padding: 0 $space-md;
      font-size: $text-xs;
    }
  }

  .chat-input-area {
    padding: $space-sm $space-md $space-md;

    .input-wrapper {
      gap: $space-sm;

      :deep(.el-textarea__inner) {
        padding: $space-sm $space-md;
        font-size: $text-sm;
      }

      .send-btn {
        width: 36px;
        height: 36px;
      }
    }
  }
}
</style>
