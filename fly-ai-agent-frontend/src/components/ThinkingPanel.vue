<template>
  <div class="thinking-panel" v-if="items && items.length">
    <button
      class="thinking-head"
      :class="{ expanded, active: thinking }"
      @click="expanded = !expanded"
      type="button"
      :aria-expanded="expanded"
      aria-label="思考过程"
    >
      <span class="thinking-icon" aria-hidden="true">
        <Loader2 v-if="thinking" :size="14" class="spin" />
        <CheckCircle2 v-else :size="14" />
      </span>
      <span class="thinking-title">
        {{ thinking ? '正在思考' : '思考过程' }}
      </span>
      <span class="thinking-meta">{{ items.length }} 步</span>
      <ChevronDown :size="14" class="thinking-chev" :class="{ expanded }" />
    </button>

    <transition name="collapse">
      <ul v-if="expanded" class="thinking-list">
        <li
          v-for="(it, i) in items"
          :key="it.time + '-' + i"
          class="thinking-item"
        >
          <span class="thinking-dot" aria-hidden="true"></span>
          <span class="thinking-text">{{ it.text }}</span>
        </li>
      </ul>
    </transition>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { Loader2, CheckCircle2, ChevronDown } from 'lucide-vue-next'

defineProps({
  /** [{ time: number, text: string }] */
  items:    { type: Array,   default: () => [] },
  /** 是否仍在思考中 (控制 spinner 和颜色) */
  thinking: { type: Boolean, default: false }
})

const expanded = ref(false)
</script>

<style scoped>
.thinking-panel {
  margin-bottom: var(--sp-3);
  font-size: var(--fs-xs);
}

.thinking-head {
  display: inline-flex;
  align-items: center;
  gap: var(--sp-2);
  padding: 5px 10px 5px 8px;
  background: var(--color-surface-2);
  border: 1px solid var(--color-border);
  border-radius: var(--rd-full);
  color: var(--color-text-secondary);
  font-size: var(--fs-xs);
  cursor: pointer;
  transition: all var(--dur-fast) var(--ease-out);
}
.thinking-head:hover {
  background: var(--color-surface-3);
  color: var(--color-text);
}
.thinking-head.active {
  background: var(--color-primary-light);
  color: var(--color-primary);
  border-color: color-mix(in srgb, var(--color-primary) 40%, transparent);
}

.thinking-icon {
  display: inline-flex;
  align-items: center;
  color: inherit;
}
.spin {
  animation: spin 1s linear infinite;
}
@keyframes spin {
  to { transform: rotate(360deg); }
}

.thinking-title {
  font-weight: var(--fw-medium);
}
.thinking-meta {
  color: var(--color-text-tertiary);
  font-size: 11px;
}
.thinking-chev {
  transition: transform var(--dur-fast) var(--ease-out);
}
.thinking-chev.expanded {
  transform: rotate(180deg);
}

/* 展开区 */
.thinking-list {
  list-style: none;
  margin: var(--sp-2) 0 0;
  padding: var(--sp-3) var(--sp-3) var(--sp-3) 22px;
  background: var(--color-surface-2);
  border: 1px solid var(--color-border);
  border-radius: var(--rd-md);
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
  position: relative;
}
.thinking-list::before {
  /* 左侧竖向时间线 */
  content: '';
  position: absolute;
  left: 14px;
  top: 14px;
  bottom: 14px;
  width: 1px;
  background: var(--color-border-strong);
}
.thinking-item {
  position: relative;
  color: var(--color-text-secondary);
  line-height: var(--lh-relaxed);
  padding-left: var(--sp-3);
}
.thinking-dot {
  position: absolute;
  left: -9px;
  top: 6px;
  width: 8px;
  height: 8px;
  border-radius: var(--rd-full);
  background: var(--color-primary);
  box-shadow: 0 0 0 2px var(--color-surface-2);
}
.thinking-text {
  word-break: break-word;
}

/* 折叠动画 */
.collapse-enter-active,
.collapse-leave-active {
  transition: all var(--dur-base) var(--ease-out);
  overflow: hidden;
}
.collapse-enter-from,
.collapse-leave-to {
  opacity: 0;
  max-height: 0;
  margin-top: 0;
  padding-top: 0;
  padding-bottom: 0;
}
.collapse-enter-to,
.collapse-leave-from {
  opacity: 1;
  max-height: 420px;
}
</style>
