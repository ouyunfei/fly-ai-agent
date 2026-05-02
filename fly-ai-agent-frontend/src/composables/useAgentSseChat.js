import { ref } from 'vue'

/**
 * 封装带「思考过程 + 最终答」两路 SSE 的 Agent 对话.
 *
 * 与 useSseChat 的差异:
 *   - useSseChat 只有一路 data 流, 所有 chunk 都往 AI 消息的 text 字段拼.
 *   - useAgentSseChat 区分 progress / answer / done 三类 event:
 *       progress → 追加到 AI 消息的 progress[] 列表, 前端折叠"思考过程"展示
 *       answer   → 逐 token 推到 AI 消息的 text, 用打字机效果渲染
 *       done     → 结束, 停止打字机, 切换 thinking 状态
 *
 * AI 消息数据结构:
 *   {
 *     type: 'ai',
 *     text: string,               // 最终答 (markdown)
 *     progress: [                 // 思考过程列表 (ThinkingPanel 展示)
 *       { time: number, text: string }
 *     ],
 *     thinking: boolean,          // true = progress 阶段, false = 已开始/完成 answer
 *     time: string                // 显示时间
 *   }
 *
 * @param {Function} fluxSseCall
 *   签名: (text, chatId, { onProgress, onAnswer, onDone, onError }) => EventSource
 *   直接复用 api/request.js 的 chatWithManusFluxSse.
 */
export function useAgentSseChat(fluxSseCall) {
  const isLoading = ref(false)
  let eventSource = null
  let typewriter  = null

  const stop = () => {
    if (eventSource) { eventSource.close(); eventSource = null }
    if (typewriter)  { clearInterval(typewriter);  typewriter = null }
    isLoading.value = false
  }

  /**
   * 发送一条消息.
   *
   * @param {Object}   params
   * @param {string}   params.text        用户输入
   * @param {string}   params.chatId      会话 id
   * @param {Array}    params.messages    响应式消息数组, 会被原地 push
   * @param {Function} [params.onStart]   开始回调 (滚动/更新标题)
   * @param {Function} [params.onFinish]  全部完成回调
   */
  const send = ({ text, chatId, messages, onStart, onFinish }) => {
    if (!text || isLoading.value) return
    const t = text.trim()
    if (!t) return

    // 1. 追加 user 消息
    messages.push({
      type: 'user',
      text: t,
      time: new Date().toLocaleTimeString()
    })
    isLoading.value = true
    onStart && onStart()

    // 2. 追加占位 AI 消息 (含 progress[] 和 thinking 标记)
    const aiIndex = messages.length
    messages.push({
      type: 'ai',
      text: '',
      progress: [],
      thinking: true,
      time: new Date().toLocaleTimeString()
    })

    // 3. 打字机: 用 buffer 接答案, 用 display 光标逐字输出
    let buffer  = ''
    let display = 0

    const startTypewriter = () => {
      if (typewriter) clearInterval(typewriter)
      typewriter = setInterval(() => {
        if (display < buffer.length) {
          // 一次推进 2~4 个字符, 既流畅又不卡
          const step = Math.min(buffer.length - display, 3)
          display += step
          messages[aiIndex].text = buffer.slice(0, display)
        }
      }, 20)
    }

    // 4. 启动 SSE
    let sawAnswer = false
    eventSource = fluxSseCall(t, chatId, {
      onProgress: (line) => {
        messages[aiIndex].progress.push({
          time: Date.now(),
          text: line
        })
      },
      onAnswer: (chunk) => {
        // 首次收到 answer → 退出 thinking 状态
        if (messages[aiIndex].thinking) {
          messages[aiIndex].thinking = false
        }
        sawAnswer = true
        buffer += chunk
        if (!typewriter) startTypewriter()
      },
      onDone: () => {
        // 等打字机赶上 buffer 末尾再标记完成
        const flush = () => {
          if (display < buffer.length) {
            // 还有缓冲未输出, 直接全部 flush
            messages[aiIndex].text = buffer
            display = buffer.length
          }
          if (typewriter) { clearInterval(typewriter); typewriter = null }
          messages[aiIndex].thinking = false
          isLoading.value = false
          eventSource = null
          onFinish && onFinish()
        }
        // 稍微延迟 80ms, 让 buffer 里最后几个 token 有机会到达
        setTimeout(flush, 80)
      },
      onError: (err) => {
        // 连接失败 / 中途断开:把错误信息呈现在气泡里,避免用户面对空白
        console.error('Agent SSE error:', err)
        messages[aiIndex].thinking = false
        if (!sawAnswer) {
          // 一帧 answer 都没收到时才覆盖,避免误抹掉已经流出的内容
          messages[aiIndex].text = '抱歉,连接服务器失败,请确认后端是否启动后再试。'
        }
      }
    })
  }

  return { isLoading, send, stop }
}
