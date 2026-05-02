<template>
  <div class="app-wrapper" :style="brandVars">
    <!-- 左侧会话列表 -->
    <ChatSidebar
      :sessions="sessions"
      :current-id="currentSessionId"
      :collapsed="sidebarCollapsed"
      @new-chat="onNewChat"
      @toggle="sidebarCollapsed = true"
      @switch="onSwitch"
      @delete="onDelete"
      @home="goHome"
    />

    <!-- 右侧主区 -->
    <section class="main">
      <!-- 顶栏 -->
      <header class="topbar">
        <div class="topbar-left">
          <button v-if="sidebarCollapsed" class="icon-btn" @click="sidebarCollapsed = false" aria-label="展开侧边栏">
            <PanelLeftOpen :size="18" />
          </button>
          <button class="icon-btn" @click="goHome" aria-label="返回首页">
            <ChevronLeft :size="18" />
          </button>
        </div>
        <h1 class="topbar-title">
          <span class="brand-dot" :style="{ background: brandGradient }"></span>
          {{ title }}
        </h1>
        <div class="topbar-right">
          <button class="icon-btn" @click="onNewChat" aria-label="新对话">
            <Plus :size="18" />
          </button>
        </div>
      </header>

      <!-- 消息流 -->
      <div class="messages" ref="scrollRef">
        <!-- 空对话: 显示欢迎页 + 推荐 prompts -->
        <WelcomeHero
          v-if="showWelcome"
          :variant="variant"
          :title="welcomeTitle"
          :subtitle="welcomeSubtitle"
          :prompts="prompts"
          @pick="onPickPrompt"
        />

        <!-- 对话消息 -->
        <div v-else class="messages-inner">
          <ChatMessage
            v-for="(m, i) in messages"
            :key="i"
            :message="m"
            :ai-avatar="variant === 'love' ? 'heart' : 'bot'"
            :ai-gradient="brandGradient"
          />
        </div>
      </div>

      <!-- 输入框 -->
      <ChatComposer
        ref="composerRef"
        v-model="input"
        :placeholder="composerPlaceholder"
        :loading="isLoading"
        @send="onSend"
        @stop="stop"
      />
    </section>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ChevronLeft, Plus, PanelLeftOpen } from 'lucide-vue-next'
import ChatSidebar from './ChatSidebar.vue'
import ChatMessage from './ChatMessage.vue'
import ChatComposer from './ChatComposer.vue'
import WelcomeHero from './WelcomeHero.vue'
import { useChatSessions }  from '../composables/useChatSessions.js'
import { useSseChat }       from '../composables/useSseChat.js'
import { useAgentSseChat }  from '../composables/useAgentSseChat.js'

const props = defineProps({
  /** 应用标题 */
  title:              { type: String, required: true },
  /** 'love' | 'bot' */
  variant:            { type: String, default: 'bot' },
  /** 欢迎大标题 */
  welcomeTitle:       { type: String, required: true },
  /** 欢迎副标题 */
  welcomeSubtitle:    { type: String, default: '' },
  /** 推荐 prompt 卡片 */
  prompts:            { type: Array,  default: () => [] },
  /** 输入框提示 */
  composerPlaceholder:{ type: String, default: '输入你的问题...' },
  /** localStorage 命名空间 */
  storageKey:         { type: String, required: true },
  /**
   * SSE 调用函数.
   * - agentMode=false (默认):
   *     (text, chatId, onMsg, onErr, onDone) => EventSource
   * - agentMode=true:
   *     (text, chatId, { onProgress, onAnswer, onDone, onError }) => EventSource
   */
  sseCall:            { type: Function, required: true },
  /** 是否在 SSE 调用时传 chatId (LoveApp=true, 旧 Manus=false) */
  useChatId:          { type: Boolean, default: true },
  /**
   * Agent 模式 (progress / answer / done 双路 SSE).
   * 为 true 时 ChatLayout 会:
   *   - 使用 useAgentSseChat 替代 useSseChat
   *   - AI 消息自带 progress[] 列表和 thinking 标志
   *   - ChatMessage 在气泡顶部渲染可折叠的"思考过程"面板
   */
  agentMode:          { type: Boolean, default: false },
  /** 首条欢迎语(AI 消息形式) */
  firstAssistantGreeting: { type: String, default: '你好,有什么可以帮你的?' }
})

const router = useRouter()
const input = ref('')
const sidebarCollapsed = ref(false)
const scrollRef   = ref(null)
const composerRef = ref(null)

const brandGradient = computed(() =>
  props.variant === 'love' ? 'var(--gradient-love)' : 'var(--gradient-bot)'
)
const brandVars = computed(() => ({
  '--brand-grad': brandGradient.value
}))

// 会话管理
const {
  sessions,
  currentSessionId,
  messages,
  init,
  startNew,
  switchTo,
  remove,
  persistCurrent,
  refreshTitleFromMessages
} = useChatSessions(props.storageKey)

// ============ SSE 适配 ============
// 两种模式的 sseCall 签名不同, 统一在这层适配, 下游 composable 只需接受标准形状
let isLoading, send, stop
if (props.agentMode) {
  // agentMode: 三路 event (progress / answer / done)
  const agentSseCall = (text, chatId, handlers) =>
    props.sseCall(text, chatId, handlers)
  const r = useAgentSseChat(agentSseCall)
  isLoading = r.isLoading
  send      = r.send
  stop      = r.stop
} else {
  // legacy: 单路 data
  const legacySseCall = (text, chatId, onMsg, onErr, onDone) =>
    props.useChatId
      ? props.sseCall(text, chatId, onMsg, onErr, onDone)
      : props.sseCall(text, onMsg, onErr, onDone)
  const r = useSseChat(legacySseCall)
  isLoading = r.isLoading
  send      = r.send
  stop      = r.stop
}

const showWelcome = computed(() => messages.value.length <= 1 && !isLoading.value && messages.value[0]?.type !== 'user')

const scrollBottom = () => {
  nextTick(() => {
    if (scrollRef.value) scrollRef.value.scrollTop = scrollRef.value.scrollHeight
  })
}

watch(messages, scrollBottom, { deep: true })

const onSend = (text) => {
  // 若当前是"空欢迎态", 则清掉首条欢迎 ai
  if (messages.value.length === 1 && messages.value[0].type === 'ai') {
    messages.value = []
  }
  send({
    text,
    chatId: currentSessionId.value,
    messages: messages.value,
    onStart: () => scrollBottom(),
    onFinish: () => {
      refreshTitleFromMessages()
      persistCurrent()
    }
  })
}

const onPickPrompt = (prompt) => {
  input.value = prompt
  composerRef.value && composerRef.value.focus()
}

const onNewChat = () => {
  stop()
  startNew(props.firstAssistantGreeting)
}

const onSwitch = (id) => {
  stop()
  switchTo(id)
}

const onDelete = (id) => {
  remove(id)
  if (sessions.value.length === 0) {
    startNew(props.firstAssistantGreeting)
  }
}

const goHome = () => {
  stop()
  persistCurrent()
  router.push('/')
}

onMounted(() => {
  init(props.firstAssistantGreeting)
  // 小屏默认收起 sidebar
  if (window.innerWidth < 768) sidebarCollapsed.value = true
  scrollBottom()
})

onBeforeUnmount(() => {
  stop()
  persistCurrent()
})
</script>

<style scoped>
.app-wrapper {
  display: flex;
  height: 100vh;
  height: 100dvh;
  background: var(--color-bg);
  overflow: hidden;
}

.main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

/* Topbar */
.topbar {
  height: var(--header-h);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--sp-4);
  background: rgba(255, 255, 255, 0.8);
  backdrop-filter: saturate(180%) blur(20px);
  -webkit-backdrop-filter: saturate(180%) blur(20px);
  border-bottom: 1px solid var(--color-border);
  flex-shrink: 0;
}
.topbar-left,
.topbar-right {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  min-width: 80px;
}
.topbar-right { justify-content: flex-end; }
.topbar-title {
  display: inline-flex;
  align-items: center;
  gap: var(--sp-2);
  font-size: var(--fs-base);
  font-weight: var(--fw-semibold);
  color: var(--color-text);
}
.brand-dot {
  width: 10px;
  height: 10px;
  border-radius: var(--rd-full);
}

.icon-btn {
  width: 36px;
  height: 36px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--rd-sm);
  color: var(--color-text-secondary);
  transition: all var(--dur-fast) var(--ease-out);
}
.icon-btn:hover {
  background: var(--color-surface-2);
  color: var(--color-text);
}

/* Messages scroll area */
.messages {
  flex: 1;
  overflow-y: auto;
  background: var(--color-bg);
}
.messages-inner {
  max-width: var(--chat-max-w);
  margin: 0 auto;
  padding: var(--sp-6) var(--sp-4);
  display: flex;
  flex-direction: column;
  gap: var(--sp-6);
}

/* Mobile sidebar overlay */
@media (max-width: 768px) {
  .app-wrapper {
    position: relative;
  }
  :deep(.sidebar) {
    position: absolute;
    z-index: var(--z-modal);
    height: 100%;
    box-shadow: var(--sh-lg);
  }
}
</style>
