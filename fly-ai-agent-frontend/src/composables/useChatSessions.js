import { ref } from 'vue'

/**
 * 会话管理 composable, 每个应用通过 storageKey 获得独立命名空间.
 *
 * 存储结构:
 *   localStorage[`${storageKey}_sessions`]       = [{ id, title }, ...]
 *   localStorage[`${storageKey}_current`]        = <sessionId>
 *   localStorage[`${storageKey}_session_<id>`]   = { id, title, messages: [...] }
 *
 * @param {string} storageKey  命名空间, 例如 'love_app' 或 'manus_app'
 */
export function useChatSessions(storageKey) {
  const SESSIONS_KEY = `${storageKey}_sessions`
  const CURRENT_KEY  = `${storageKey}_current`
  const sessionKey   = (id) => `${storageKey}_session_${id}`

  const sessions         = ref([])     // [{ id, title }]
  const currentSessionId = ref('')
  const messages         = ref([])

  const generateId = () =>
    'chat_' + Date.now() + '_' + Math.random().toString(36).slice(2, 11)

  const loadSessionList = () => {
    try {
      const raw = localStorage.getItem(SESSIONS_KEY)
      sessions.value = raw ? JSON.parse(raw) : []
    } catch { sessions.value = [] }
  }

  const saveSessionList = () => {
    localStorage.setItem(SESSIONS_KEY, JSON.stringify(sessions.value))
    localStorage.setItem(CURRENT_KEY, currentSessionId.value)
  }

  const persistCurrent = () => {
    if (!currentSessionId.value) return
    const title = sessions.value.find(s => s.id === currentSessionId.value)?.title || '新对话'
    const data = { id: currentSessionId.value, title, messages: [...messages.value] }
    localStorage.setItem(sessionKey(currentSessionId.value), JSON.stringify(data))
  }

  const upsertSession = (id, title) => {
    const idx = sessions.value.findIndex(s => s.id === id)
    if (idx < 0) sessions.value.unshift({ id, title })
  }

  const refreshTitleFromMessages = () => {
    const idx = sessions.value.findIndex(s => s.id === currentSessionId.value)
    if (idx < 0) return
    const firstUser = messages.value.find(m => m.type === 'user')
    if (firstUser) {
      const t = firstUser.text.trim()
      sessions.value[idx].title = t.length > 18 ? t.slice(0, 18) + '…' : t
    }
  }

  const startNew = (welcomeText) => {
    persistCurrent()
    const id = generateId()
    currentSessionId.value = id
    messages.value = welcomeText
      ? [{ type: 'ai', text: welcomeText, time: new Date().toLocaleTimeString() }]
      : []
    upsertSession(id, '新对话')
    saveSessionList()
    persistCurrent()
    return id
  }

  /**
   * 反序列化后修正陈旧状态:历史 AI 消息持久化时可能带 thinking=true,
   * 加载回来后应当视为"已完成",避免 UI 持续显示"正在思考..."。
   */
  const normalizeLoaded = (list) => {
    if (!Array.isArray(list)) return []
    return list.map(m => (m && m.type === 'ai' && m.thinking)
      ? { ...m, thinking: false }
      : m
    )
  }

  const switchTo = (id) => {
    if (id === currentSessionId.value) return
    persistCurrent()
    currentSessionId.value = id
    saveSessionList()
    try {
      const raw = localStorage.getItem(sessionKey(id))
      messages.value = raw ? normalizeLoaded(JSON.parse(raw).messages) : []
    } catch { messages.value = [] }
  }

  const remove = (id) => {
    const idx = sessions.value.findIndex(s => s.id === id)
    if (idx < 0) return
    sessions.value.splice(idx, 1)
    localStorage.removeItem(sessionKey(id))
    if (id === currentSessionId.value) {
      // 当前会话被删, 切到第一个或新建
      if (sessions.value.length > 0) {
        switchTo(sessions.value[0].id)
      } else {
        currentSessionId.value = ''
        messages.value = []
      }
    }
    saveSessionList()
  }

  /**
   * 初始化: 恢复历史 / 新建
   * @param {string} welcomeText  新建时的欢迎消息
   */
  const init = (welcomeText) => {
    loadSessionList()
    const saved = localStorage.getItem(CURRENT_KEY)
    if (saved && sessions.value.find(s => s.id === saved)) {
      currentSessionId.value = saved
      try {
        const raw = localStorage.getItem(sessionKey(saved))
        messages.value = raw ? normalizeLoaded(JSON.parse(raw).messages) : []
        if (messages.value.length === 0 && welcomeText) {
          messages.value = [{ type: 'ai', text: welcomeText, time: new Date().toLocaleTimeString() }]
        }
      } catch { messages.value = [] }
    } else {
      startNew(welcomeText)
    }
  }

  return {
    sessions,
    currentSessionId,
    messages,
    init,
    startNew,
    switchTo,
    remove,
    persistCurrent,
    refreshTitleFromMessages,
    saveSessionList
  }
}
