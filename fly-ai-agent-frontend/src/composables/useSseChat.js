import { ref } from 'vue'

/**
 * 封装 SSE 流式对话 + 打字机效果.
 *
 * @param {Function} sseCall  签名: (text, chatId, onMessage, onError, onComplete) => EventSource
 *                            直接复用 api/request.js 的导出函数.
 */
export function useSseChat(sseCall) {
  const isLoading = ref(false)
  let eventSource = null
  let typewriter  = null

  const stop = () => {
    if (eventSource) { eventSource.close(); eventSource = null }
    if (typewriter)  { clearInterval(typewriter); typewriter = null }
    isLoading.value = false
  }

  /**
   * 发送一条消息, 组件只需提供 messages 数组和回调.
   *
   * @param {Object}   params
   * @param {string}   params.text          用户输入
   * @param {string}   params.chatId        后端会话 id
   * @param {Array}    params.messages      响应式消息数组, 会被原地 push
   * @param {Function} [params.onStart]     消息开始推入后的回调 (便于更新标题/滚动)
   * @param {Function} [params.onFinish]    全部完成后回调
   */
  const send = ({ text, chatId, messages, onStart, onFinish }) => {
    if (!text || isLoading.value) return
    const t = text.trim()
    if (!t) return

    messages.push({ type: 'user', text: t, time: new Date().toLocaleTimeString() })
    isLoading.value = true
    onStart && onStart()

    // 占位 AI 消息
    const aiIndex = messages.length
    messages.push({ type: 'ai', text: '', time: new Date().toLocaleTimeString() })

    let buffer  = ''
    let display = 0

    const startTypewriter = () => {
      if (typewriter) clearInterval(typewriter)
      typewriter = setInterval(() => {
        if (display < buffer.length) {
          messages[aiIndex].text = buffer.slice(0, display + 1)
          display++
        }
      }, 25)
    }

    eventSource = sseCall(
      t,
      chatId,
      (data) => {
        buffer += data
        if (!typewriter) startTypewriter()
      },
      null,
      () => {
        if (typewriter) { clearInterval(typewriter); typewriter = null }
        messages[aiIndex].text = buffer
        isLoading.value = false
        eventSource = null
        onFinish && onFinish()
      }
    )
  }

  return { isLoading, send, stop }
}
