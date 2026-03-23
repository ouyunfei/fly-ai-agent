<template>
  <div class="app-wrapper">
    <!-- 左侧会话记录侧边栏 -->
    <div class="sidebar" :class="{ collapsed: sidebarCollapsed }">
      <div class="sidebar-header">
        <button class="new-chat-btn" @click="startNewChat">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M12 5v14M5 12h14"/>
          </svg>
          <span>新对话</span>
        </button>
        <button class="toggle-btn" @click="toggleSidebar">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M11 17l-5-5 5-5M18 17l-5-5 5-5"/>
          </svg>
        </button>
      </div>

      <div class="chat-list">
        <div class="list-section">
          <div class="section-title">最近对话</div>
          <div
            v-for="(session, index) in chatSessions"
            :key="index"
            :class="['chat-item', { active: currentSessionId === session.id }]"
            @click="switchSession(session.id)"
          >
            <span class="chat-title">{{ session.title }}</span>
            <button class="delete-btn" @click.stop="deleteSession(session.id)">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M6 18L18 6M6 6l12 12"/>
              </svg>
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- 主聊天区域 -->
    <div class="chat-container">
      <div class="chat-header">
        <button class="menu-btn" @click="toggleSidebar" v-if="sidebarCollapsed">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M4 6h16M4 12h16M4 18h16"/>
          </svg>
        </button>
        <button class="back-btn" @click="goBack">← 返回</button>
        <div class="header-title">
          <span>AI 超级智能体</span>
        </div>
        <div class="chat-id">会话ID: {{ chatId }}</div>
      </div>

      <div class="chat-messages" ref="messagesContainer">
        <div
          v-for="(message, index) in messages"
          :key="index"
          :class="['message', message.type]"
        >
          <!-- 用户问题 - 突出显示 -->
          <div v-if="message.type === 'user'" class="user-question">
            <div class="question-text">{{ message.text }}</div>
          </div>

          <!-- AI 回复 - 简洁段落 -->
          <div v-else class="ai-reply">
            <div class="reply-content" v-html="formatReply(message.text)"></div>
          </div>
        </div>

        <!-- 加载中 -->
        <div v-if="isLoading" class="message ai loading">
          <div class="ai-reply typing-only">
            <div class="typing-indicator">
              <span></span>
              <span></span>
              <span></span>
            </div>
          </div>
        </div>
      </div>

      <div class="chat-input-area">
        <div class="input-wrapper">
          <input
            v-model="inputMessage"
            type="text"
            placeholder="请输入您的问题..."
            @keyup.enter="sendMessage"
          />
          <button
            v-if="!isLoading"
            class="send-btn"
            @click="sendMessage"
            :disabled="!inputMessage.trim()"
          >
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5">
              <path d="M5 12h14M12 5l7 7-7 7"/>
            </svg>
          </button>
          <button
            v-else
            class="stop-btn-icon"
            @click="stopGenerating"
          >
            <div class="stop-square"></div>
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { chatWithManusSse } from '../api/request.js'

const router = useRouter()
const messagesContainer = ref(null)
const inputMessage = ref('')
const messages = ref([])
const isLoading = ref(false)
const chatId = ref('')
const sidebarCollapsed = ref(false)
const currentSessionId = ref('')
const chatSessions = ref([])

let eventSource = null
let typewriterInterval = null

// Storage keys
const STORAGE_KEY = 'manus_app_sessions'
const CURRENT_SESSION_KEY = 'manus_app_current_session'

const generateChatId = () => {
  return 'chat_' + Date.now() + '_' + Math.random().toString(36).substr(2, 9)
}

const scrollToBottom = () => {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}

// 格式化回复内容，高亮关键句，处理换行，过滤无用内容，美化显示
const formatReply = (text) => {
  if (!text) return ''
  
  let formatted = text
  
  // 1. 提取 Answer 部分（Tavily 返回的 AI 摘要）
  const answerMatch = formatted.match(/Answer:\s*([\s\S]*?)(?=Search Results:|$)/i)
  if (answerMatch && answerMatch[1].trim()) {
    formatted = answerMatch[1].trim()
  } else {
    // 如果没有 Answer，尝试提取思考结果（AI 的回复）
    const thinkMatch = formatted.match(/的思考[：:]\s*([\s\S]*?)(?=选择了 \d+ 个工具|工具名称|$)/)
    if (thinkMatch && thinkMatch[1].trim()) {
      formatted = thinkMatch[1].trim()
    }
  }
  
  // 2. 过滤掉所有工具调用相关的 Step 行和 Search Results
  formatted = formatted.replace(/Step \d+:\s*(工具\s+\w+\s+返回的结果|思考完成.*?|.*?工具.*?|doTerminate.*?).*?(\n|$)/gs, '')
  formatted = formatted.replace(/Search Results:[\s\S]*/i, '')
  formatted = formatted.replace(/工具\s+\w+\s+返回的结果[：:]\s*"?/g, '')
  formatted = formatted.replace(/任务结束/g, '')
  
  // 3. 过滤掉转义字符
  formatted = formatted.replace(/\\n/g, '\n')
  formatted = formatted.replace(/\\"/g, '"')
  formatted = formatted.replace(/\\'/g, "'")
  formatted = formatted.replace(/\\/g, '')
  
  // 4. 为天气信息添加表情符号和格式化
  formatted = formatted
    .replace(/天气状况[：:]/g, '🌤️ 天气状况：')
    .replace(/天气[：:]/g, '🌤️ 天气：')
    .replace(/气温[：:]/g, '🌡️ 气温：')
    .replace(/温度[：:]/g, '🌡️ 温度：')
    .replace(/风力[：:]/g, '💨 风力：')
    .replace(/风速[：:]/g, '💨 风速：')
    .replace(/湿度[：:]/g, '💧 湿度：')
    .replace(/空气质量[：:]/g, '😊 空气质量：')
    .replace(/穿衣[：:]/g, '👔 穿衣：')
    .replace(/建议[：:]/g, '💡 建议：')
    .replace(/Today in (\w+),/g, '今天 $1 ')
    .replace(/expect (\w+) weather/g, '预计 $1 ')
    .replace(/with temperatures ranging from/g, '气温范围')
    .replace(/Winds will be from the/g, '风向')
    .replace(/at (\d+) m\/s/g, '$1 米/秒')
    .replace(/Rain is (\w+)/g, '降雨 $1')
    
  // 5. 处理加粗
  formatted = formatted.replace(/\*\*(.+?)\*\*/g, '<span class="highlight">$1</span>')
  
  // 6. 处理换行
  formatted = formatted.replace(/\n/g, '<br>')
  formatted = formatted.replace(/(<br>){3,}/g, '<br><br>')
  
  // 7. 去除多余空白和引号
  formatted = formatted.replace(/^["']|["']$/g, '')
  formatted = formatted.trim()
  
  return formatted
}

// 切换侧边栏
const toggleSidebar = () => {
  sidebarCollapsed.value = !sidebarCollapsed.value
}

// 保存到 localStorage
const saveToStorage = () => {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(chatSessions.value))
  localStorage.setItem(CURRENT_SESSION_KEY, currentSessionId.value)
}

// 从 localStorage 加载
const loadFromStorage = () => {
  const saved = localStorage.getItem(STORAGE_KEY)
  if (saved) {
    chatSessions.value = JSON.parse(saved)
  }
}

// 开始新对话
const startNewChat = () => {
  // 保存当前会话
  if (messages.value.length > 0 && currentSessionId.value) {
    saveCurrentSession()
    const sessionData = {
      id: currentSessionId.value,
      title: chatSessions.value.find(s => s.id === currentSessionId.value)?.title || '新对话',
      messages: [...messages.value]
    }
    localStorage.setItem(`manus_session_${currentSessionId.value}`, JSON.stringify(sessionData))
  }
  messages.value = []
  chatId.value = generateChatId()
  currentSessionId.value = chatId.value
  messages.value.push({
    type: 'ai',
    text: '你好！我是 AI 超级智能体，可以帮你处理各种复杂任务。有什么我可以帮你的吗？',
    time: new Date().toLocaleTimeString()
  })
  addSessionToList(chatId.value, '新对话')
  saveToStorage()
}

// 保存当前会话
const saveCurrentSession = () => {
  const existingIndex = chatSessions.value.findIndex(s => s.id === currentSessionId.value)
  const firstUserMessage = messages.value.find(m => m.type === 'user')
  const title = firstUserMessage ? firstUserMessage.text.slice(0, 20) + '...' : '新对话'

  if (existingIndex >= 0) {
    chatSessions.value[existingIndex].title = title
  }
}

// 添加会话到列表
const addSessionToList = (id, title) => {
  const existingIndex = chatSessions.value.findIndex(s => s.id === id)
  if (existingIndex < 0) {
    chatSessions.value.unshift({ id, title })
  }
}

// 切换会话
const switchSession = (sessionId) => {
  // 保存当前会话消息
  if (currentSessionId.value && messages.value.length > 0) {
    const sessionData = {
      id: currentSessionId.value,
      title: chatSessions.value.find(s => s.id === currentSessionId.value)?.title || '新对话',
      messages: [...messages.value]
    }
    localStorage.setItem(`manus_session_${currentSessionId.value}`, JSON.stringify(sessionData))
  }
  
  currentSessionId.value = sessionId
  saveToStorage()
  
  // 加载目标会话消息
  const savedSession = localStorage.getItem(`manus_session_${sessionId}`)
  if (savedSession) {
    const sessionData = JSON.parse(savedSession)
    messages.value = sessionData.messages || []
  } else {
    messages.value = []
  }
}

// 删除会话
const deleteSession = (sessionId) => {
  const index = chatSessions.value.findIndex(s => s.id === sessionId)
  if (index >= 0) {
    chatSessions.value.splice(index, 1)
    localStorage.removeItem(`manus_session_${sessionId}`)
    saveToStorage()
  }
}

const sendMessage = () => {
  const text = inputMessage.value.trim()
  if (!text || isLoading.value) return

  messages.value.push({
    type: 'user',
    text: text,
    time: new Date().toLocaleTimeString()
  })

  inputMessage.value = ''
  isLoading.value = true
  scrollToBottom()

  const aiMessageIndex = messages.value.length
  let buffer = ''
  let displayIndex = 0

  messages.value.push({
    type: 'ai',
    text: '',
    time: new Date().toLocaleTimeString()
  })

  const startTypewriter = () => {
    if (typewriterInterval) {
      clearInterval(typewriterInterval)
    }
    typewriterInterval = setInterval(() => {
      if (displayIndex < buffer.length) {
        messages.value[aiMessageIndex].text = buffer.slice(0, displayIndex + 1)
        displayIndex++
        scrollToBottom()
      }
    }, 25)
  }

  eventSource = chatWithManusSse(
    text,
    (data) => {
      buffer += data
      if (!typewriterInterval) {
        startTypewriter()
      }
    },
    null,
    () => {
      isLoading.value = false
      if (typewriterInterval) {
        clearInterval(typewriterInterval)
        typewriterInterval = null
      }
      messages.value[aiMessageIndex].text = buffer
      scrollToBottom()
      saveCurrentSession()
      // 保存会话消息
      const sessionData = {
        id: currentSessionId.value,
        title: chatSessions.value.find(s => s.id === currentSessionId.value)?.title || '新对话',
        messages: [...messages.value]
      }
      localStorage.setItem(`manus_session_${currentSessionId.value}`, JSON.stringify(sessionData))
      saveToStorage()
    }
  )
}

const stopGenerating = () => {
  if (eventSource) {
    eventSource.close()
    eventSource = null
  }
  if (typewriterInterval) {
    clearInterval(typewriterInterval)
    typewriterInterval = null
  }
  isLoading.value = false
}

const goBack = () => {
  // 保存当前会话
  if (currentSessionId.value && messages.value.length > 0) {
    const sessionData = {
      id: currentSessionId.value,
      title: chatSessions.value.find(s => s.id === currentSessionId.value)?.title || '新对话',
      messages: [...messages.value]
    }
    localStorage.setItem(`manus_session_${currentSessionId.value}`, JSON.stringify(sessionData))
    saveToStorage()
  }
  router.push('/')
}

onMounted(() => {
  // 加载保存的会话列表
  loadFromStorage()
  
  const savedCurrent = localStorage.getItem(CURRENT_SESSION_KEY)
  if (savedCurrent && chatSessions.value.find(s => s.id === savedCurrent)) {
    // 恢复上次会话
    currentSessionId.value = savedCurrent
    const savedSession = localStorage.getItem(`manus_session_${savedCurrent}`)
    if (savedSession) {
      const sessionData = JSON.parse(savedSession)
      messages.value = sessionData.messages || []
      chatId.value = savedCurrent
    } else {
      initNewChat()
    }
  } else {
    initNewChat()
  }
})

const initNewChat = () => {
  chatId.value = generateChatId()
  currentSessionId.value = chatId.value
  messages.value = [{
    type: 'ai',
    text: '你好！我是 AI 超级智能体，可以帮你处理各种复杂任务。有什么我可以帮你的吗？',
    time: new Date().toLocaleTimeString()
  }]
  addSessionToList(chatId.value, '新对话')
  saveToStorage()
}

onUnmounted(() => {
  if (eventSource) {
    eventSource.close()
  }
  if (typewriterInterval) {
    clearInterval(typewriterInterval)
  }
})
</script>

<style scoped>
.app-wrapper {
  display: flex;
  height: 100vh;
  background: #fafafa;
}

/* 侧边栏 */
.sidebar {
  width: 140px;
  background: #f5f5f5;
  border-right: 1px solid #e8e8e8;
  display: flex;
  flex-direction: column;
  transition: width 0.3s ease;
  flex-shrink: 0;
}

.sidebar.collapsed {
  width: 0;
  overflow: hidden;
  border-right: none;
}

.sidebar-header {
  padding: 12px 16px;
  border-bottom: 1px solid #e8e8e8;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.new-chat-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 2px 4px;
  background: white;
  border: 1px solid #e0e0e0;
  border-radius: 3px;
  font-size: 0.55rem;
  color: #333;
  cursor: pointer;
  transition: all 0.2s;
  white-space: nowrap;
}

.new-chat-btn:hover {
  background: #fafafa;
  border-color: #d0d0d0;
}

.new-chat-btn svg {
  width: 14px;
  height: 14px;
}

.toggle-btn {
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: none;
  border: none;
  cursor: pointer;
  border-radius: 4px;
}

.toggle-btn:hover {
  background: #e8e8e8;
}

.toggle-btn svg {
  width: 16px;
  height: 16px;
  color: #666;
}

.chat-list {
  flex: 1;
  overflow-y: auto;
  padding: 12px 8px;
}

.list-section {
  margin-bottom: 16px;
}

.section-title {
  font-size: 0.55rem;
  color: #999;
  padding: 0 4px 6px;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.chat-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 2px 4px;
  margin-bottom: 2px;
  border-radius: 3px;
  cursor: pointer;
  transition: all 0.2s;
}

.chat-item:hover {
  background: #e8e8e8;
}

.chat-item.active {
  background: #e0e0e0;
}

.chat-title {
  font-size: 0.55rem;
  color: #333;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  flex: 1;
}

.delete-btn {
  width: 20px;
  height: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: none;
  border: none;
  cursor: pointer;
  opacity: 0;
  transition: opacity 0.2s;
  border-radius: 4px;
}

.chat-item:hover .delete-btn {
  opacity: 1;
}

.delete-btn:hover {
  background: #d0d0d0;
}

.delete-btn svg {
  width: 12px;
  height: 12px;
  color: #666;
}

/* 主聊天区域 */
.chat-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: #fafafa;
  max-width: none;
  margin: 0;
  box-shadow: none;
}

.chat-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 16px;
  background: white;
  border-bottom: 1px solid #eee;
}

.menu-btn {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: none;
  border: none;
  cursor: pointer;
  border-radius: 4px;
  margin-right: 8px;
}

.menu-btn:hover {
  background: #f5f5f5;
}

.menu-btn svg {
  width: 18px;
  height: 18px;
  color: #666;
}

.back-btn {
  background: none;
  border: none;
  font-size: 0.75rem;
  color: #666;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 4px;
  transition: all 0.2s;
}

.back-btn:hover {
  background: #f5f5f5;
}

.header-title {
  font-size: 0.85rem;
  font-weight: 500;
  color: #333;
}

.chat-id {
  font-size: 0.6rem;
  color: #bbb;
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 16px 20px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  background: #fafafa;
}

.message {
  display: flex;
  flex-direction: column;
}

.message.user {
  align-items: center;
}

.message.ai {
  align-items: flex-start;
}

/* 用户问题 - 突出显示 */
.user-question {
  background: linear-gradient(135deg, #e3f2fd 0%, #bbdefb 100%);
  border: 1px solid #64b5f6;
  border-radius: 4px;
  padding: 3px 6px;
  max-width: 65%;
  box-shadow: 0 1px 2px rgba(100, 181, 246, 0.1);
}

.question-text {
  font-size: 0.6rem;
  color: #333;
  line-height: 1.3;
  font-weight: 500;
}

/* AI 回复 - 简洁紧凑 */
.ai-reply {
  background: white;
  border-radius: 3px;
  padding: 3px 6px;
  max-width: 70%;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.04);
  border-left: 2px solid #11998e;
}

.reply-content {
  font-size: 0.6rem;
  color: #444;
  line-height: 1.6;
  word-wrap: break-word;
}

.reply-content :deep(br) {
  display: block;
  content: "";
  margin-top: 4px;
}

.reply-content :deep(.highlight) {
  background: linear-gradient(180deg, transparent 60%, #c8e6c9 60%);
  font-weight: 600;
  color: #2e7d32;
  padding: 0 2px;
}

/* 打字机效果 */
.ai-reply.typing-only {
  border-left: none;
  background: transparent;
  box-shadow: none;
  padding: 0;
}

.typing-indicator {
  display: flex;
  gap: 4px;
  padding: 4px 0;
}

.typing-indicator span {
  width: 6px;
  height: 6px;
  background: #ddd;
  border-radius: 50%;
  animation: typing 1.4s infinite ease-in-out both;
}

.typing-indicator span:nth-child(1) {
  animation-delay: -0.32s;
}

.typing-indicator span:nth-child(2) {
  animation-delay: -0.16s;
}

@keyframes typing {
  0%, 80%, 100% {
    transform: scale(0);
    opacity: 0.5;
  }
  40% {
    transform: scale(1);
    opacity: 1;
  }
}

/* 输入区域 */
.chat-input-area {
  padding: 10px 16px 12px;
  background: white;
  border-top: 1px solid #eee;
}

.input-wrapper {
  display: flex;
  gap: 10px;
  max-width: 800px;
  margin: 0 auto;
  align-items: center;
}

.input-wrapper input {
  flex: 1;
  padding: 8px 14px;
  border: 1px solid #e0e0e0;
  border-radius: 16px;
  font-size: 0.7rem;
  outline: none;
  transition: all 0.3s;
  background: #fafafa;
}

.input-wrapper input:focus {
  border-color: #64b5f6;
  background: white;
  box-shadow: 0 0 0 2px rgba(100, 181, 246, 0.1);
}

.input-wrapper input::placeholder {
  color: #bbb;
  font-size: 0.7rem;
}

.send-btn {
  width: 32px;
  height: 32px;
  background: linear-gradient(135deg, #11998e 0%, #38ef7d 100%);
  color: white;
  border: none;
  border-radius: 50%;
  cursor: pointer;
  transition: all 0.3s;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  box-shadow: 0 2px 5px rgba(17, 153, 142, 0.3);
}

.send-btn svg {
  width: 14px;
  height: 14px;
  transform: rotate(-90deg);
}

.send-btn:hover:not(:disabled) {
  transform: scale(1.05);
  box-shadow: 0 3px 8px rgba(17, 153, 142, 0.4);
}

.send-btn:disabled {
  opacity: 0.4;
  cursor: not-allowed;
  background: #e0e0e0;
  box-shadow: none;
}

.stop-btn-icon {
  width: 32px;
  height: 32px;
  background: #f5f5f5;
  border: 1px solid #e0e0e0;
  border-radius: 50%;
  cursor: pointer;
  transition: all 0.3s;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.stop-btn-icon:hover {
  background: #e8e8e8;
  border-color: #ccc;
}

.stop-square {
  width: 8px;
  height: 8px;
  background: #666;
  border-radius: 2px;
}

@media (max-width: 768px) {
  .sidebar {
    position: fixed;
    left: 0;
    top: 0;
    height: 100vh;
    z-index: 100;
    background: white;
  }

  .sidebar.collapsed {
    width: 0;
  }

  .chat-container {
    max-width: 100%;
    box-shadow: none;
  }

  .chat-messages {
    padding: 12px 16px;
    gap: 10px;
  }

  .user-question {
    max-width: 75%;
    padding: 3px 6px;
  }

  .ai-reply {
    max-width: 80%;
    padding: 3px 6px;
  }

  .question-text {
    font-size: 0.6rem;
  }

  .reply-content {
    font-size: 0.6rem;
  }
}
</style>
