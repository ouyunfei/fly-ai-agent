import axios from 'axios'

const BASE_URL = 'http://localhost:8123/api'

const instance = axios.create({
  baseURL: BASE_URL,
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json'
  }
})

export const chatWithLoveAppSse = (message, chatId, onMessage, onError, onComplete) => {
  const url = `${BASE_URL}/ai/love_app/chat/sse?message=${encodeURIComponent(message)}&chatId=${encodeURIComponent(chatId)}`

  const eventSource = new EventSource(url)
  let hasReceivedData = false
  let finished = false

  const finish = () => {
    if (finished) return
    finished = true
    eventSource.close()
    onComplete && onComplete()
  }

  eventSource.onmessage = (event) => {
    if (event.data) {
      hasReceivedData = true
      onMessage(event.data)
    }
  }

  eventSource.onerror = (error) => {
    // EventSource 在服务器主动 complete 后也会触发一次 onerror,需要靠
    // hasReceivedData 区分:
    //   - 已收到过数据 → 视为正常关闭,不再向上报错
    //   - 一条数据都没收到 → 视为真错误,把信息推到消息流让用户看到
    if (!hasReceivedData) {
      console.error('SSE Error (no data received):', error)
      onError && onError(error)
      onMessage && onMessage('\n\n抱歉,连接服务器失败,请确认后端是否启动后再试。')
    }
    finish()
  }

  return eventSource
}

export const chatWithManusSse = (message, onMessage, onError, onComplete) => {
  const url = `${BASE_URL}/ai/manus/chat?message=${encodeURIComponent(message)}`

  const eventSource = new EventSource(url)

  eventSource.onmessage = (event) => {
    if (event.data) {
      onMessage(event.data)
    }
  }

  eventSource.onerror = (error) => {
    console.error('SSE Error:', error)
    eventSource.close()
    if (onComplete) {
      onComplete()
    }
  }

  return eventSource
}

/**
 * 调用 Manus 超级智能体 (新协议 /ai/manus/chat/sse, Flux<ServerSentEvent>).
 * 后端区分 3 种 event: progress / answer / done.
 *
 * @param {string} message 用户输入
 * @param {string} [chatId] 会话 id (目前仅用于后端日志追踪)
 * @param {Object} handlers
 * @param {(text: string) => void} [handlers.onProgress] 每次思考/工具调用状态
 * @param {(chunk: string) => void} [handlers.onAnswer]  最终回答的流式 token
 * @param {() => void}              [handlers.onDone]    结束信号
 * @param {(err: any) => void}      [handlers.onError]   网络/服务异常
 * @returns {EventSource}
 */
export const chatWithManusFluxSse = (message, chatId, handlers = {}) => {
  const { onProgress, onAnswer, onDone, onError } = handlers
  const qs = new URLSearchParams({ message })
  if (chatId) qs.set('chatId', chatId)
  const url = `${BASE_URL}/ai/manus/chat/sse?${qs.toString()}`

  const es = new EventSource(url)
  let finished = false

  const finish = () => {
    if (finished) return
    finished = true
    es.close()
    onDone && onDone()
  }

  es.addEventListener('progress', (e) => {
    if (e.data && onProgress) onProgress(e.data)
  })
  es.addEventListener('answer', (e) => {
    if (e.data && onAnswer) onAnswer(e.data)
  })
  es.addEventListener('done', () => {
    finish()
  })
  es.onerror = (err) => {
    // EventSource 在服务端 complete 后会自动 error 一次,需要靠 done 事件去重
    if (!finished) {
      console.warn('Agent SSE onerror (may be normal stream close):', err)
      onError && onError(err)
    }
    finish()
  }

  return es
}

export default instance
