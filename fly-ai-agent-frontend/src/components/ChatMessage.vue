<template>
  <div :class="['msg', 'msg-' + message.type]">
    <!-- AI 头像 在左 -->
    <div v-if="message.type === 'ai'" class="avatar ai" :style="avatarStyle" aria-hidden="true">
      <component :is="avatarIcon" :size="18" />
    </div>

    <!-- 消息主体 -->
    <div class="bubble-wrap">
      <!-- 用户消息: 纯文本气泡 -->
      <div v-if="message.type === 'user'" class="bubble user">
        {{ message.text }}
      </div>

      <!-- AI 消息: [可选] 思考过程折叠 + Markdown 渲染 或 打字光标 -->
      <template v-else>
        <ThinkingPanel
          v-if="message.progress && message.progress.length"
          :items="message.progress"
          :thinking="!!message.thinking"
        />
        <div class="bubble ai">
          <MessageContent v-if="message.text" :text="message.text" />
          <div v-else class="typing">
            <span></span><span></span><span></span>
          </div>
        </div>
      </template>
    </div>

    <!-- 用户头像 在右 -->
    <div v-if="message.type === 'user'" class="avatar user" aria-hidden="true">
      <User :size="18" />
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { User, Bot, Heart } from 'lucide-vue-next'
import MessageContent from './MessageContent.vue'
import ThinkingPanel  from './ThinkingPanel.vue'

const props = defineProps({
  message: {
    type: Object,
    required: true
    // { type: 'user' | 'ai', text: string, time: string }
  },
  aiAvatar: {
    type: String,
    default: 'bot'  // 'bot' | 'heart'
  },
  aiGradient: {
    type: String,
    default: 'var(--gradient-bot)'
  }
})

const avatarIcon = computed(() => (props.aiAvatar === 'heart' ? Heart : Bot))
const avatarStyle = computed(() => ({ background: props.aiGradient }))
</script>

<style scoped>
.msg {
  display: flex;
  gap: var(--sp-3);
  align-items: flex-start;
}
.msg-user {
  justify-content: flex-end;
}

.avatar {
  width: 32px;
  height: 32px;
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--rd-full);
  color: #fff;
  box-shadow: var(--sh-xs);
}
.avatar.user {
  background: var(--color-surface-3);
  color: var(--color-text-secondary);
}

.bubble-wrap {
  max-width: min(72%, 680px);
  display: flex;
  flex-direction: column;
}
.msg-user .bubble-wrap { align-items: flex-end; }
.msg-ai   .bubble-wrap { align-items: flex-start; flex: 1; }

.bubble {
  font-size: var(--fs-base);
  line-height: var(--lh-relaxed);
  word-wrap: break-word;
  overflow-wrap: break-word;
}

/* 用户气泡 */
.bubble.user {
  padding: var(--sp-3) var(--sp-4);
  background: var(--color-surface-2);
  color: var(--color-text);
  border-radius: 18px 18px 4px 18px;
  white-space: pre-wrap;
}

/* AI 气泡: 无背景, 仅内容 */
.bubble.ai {
  padding: var(--sp-1) 0;
  color: var(--color-text);
  width: 100%;
}

/* 打字光标 */
.typing {
  display: inline-flex;
  gap: 6px;
  padding: var(--sp-2) 0;
}
.typing span {
  width: 6px;
  height: 6px;
  background: var(--color-text-tertiary);
  border-radius: var(--rd-full);
  animation: typing 1.2s ease-in-out infinite;
}
.typing span:nth-child(1) { animation-delay: -0.24s; }
.typing span:nth-child(2) { animation-delay: -0.12s; }
@keyframes typing {
  0%, 60%, 100% { transform: scale(0.6); opacity: 0.4; }
  30% { transform: scale(1); opacity: 1; }
}

@media (max-width: 768px) {
  .bubble-wrap { max-width: 86%; }
}
</style>
