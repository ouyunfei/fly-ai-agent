<template>
  <div class="composer">
    <div class="composer-inner">
      <div class="composer-box" :class="{ focused: isFocused }">
        <textarea
          ref="taRef"
          v-model="inner"
          :placeholder="placeholder"
          :disabled="disabled"
          rows="1"
          @focus="isFocused = true"
          @blur="isFocused = false"
          @input="autoResize"
          @keydown.enter.exact.prevent="handleSend"
          @keydown.enter.shift.exact="() => {}"
        ></textarea>

        <div class="actions">
          <button
            v-if="!loading"
            class="btn-send"
            :class="{ enabled: canSend }"
            :disabled="!canSend"
            :aria-label="canSend ? '发送消息' : '请输入内容'"
            type="button"
            @click="handleSend"
          >
            <ArrowUp :size="18" strokeWidth="2.5" />
          </button>
          <button
            v-else
            class="btn-stop"
            type="button"
            aria-label="停止生成"
            @click="$emit('stop')"
          >
            <span class="stop-square"></span>
          </button>
        </div>
      </div>

      <p class="composer-hint">
        按 <kbd>Enter</kbd> 发送 · <kbd>Shift + Enter</kbd> 换行
      </p>
    </div>
  </div>
</template>

<script setup>
import { ref, watch, nextTick } from 'vue'
import { ArrowUp } from 'lucide-vue-next'

const props = defineProps({
  modelValue: { type: String, default: '' },
  placeholder: { type: String, default: '输入你的问题...' },
  loading: { type: Boolean, default: false },
  disabled: { type: Boolean, default: false }
})

const emit = defineEmits(['update:modelValue', 'send', 'stop'])

const taRef = ref(null)
const isFocused = ref(false)
const inner = ref(props.modelValue)

watch(() => props.modelValue, (v) => { inner.value = v })
watch(inner, (v) => { emit('update:modelValue', v); nextTick(autoResize) })

const canSend = ref(false)
watch(inner, (v) => { canSend.value = !!v.trim() && !props.loading }, { immediate: true })
watch(() => props.loading, () => { canSend.value = !!inner.value.trim() && !props.loading })

const autoResize = () => {
  const el = taRef.value
  if (!el) return
  el.style.height = 'auto'
  const h = Math.min(el.scrollHeight, 200)
  el.style.height = h + 'px'
}

const handleSend = () => {
  if (!canSend.value) return
  const text = inner.value.trim()
  emit('send', text)
  inner.value = ''
  nextTick(autoResize)
}

/** 父组件可调用: 外部填入一段 prompt 并聚焦 */
const focus = () => {
  nextTick(() => taRef.value && taRef.value.focus())
}
defineExpose({ focus })
</script>

<style scoped>
.composer {
  padding: var(--sp-3) var(--sp-4) var(--sp-4);
  background: var(--color-bg);
}
.composer-inner {
  max-width: var(--chat-max-w);
  margin: 0 auto;
}

.composer-box {
  display: flex;
  align-items: flex-end;
  gap: var(--sp-2);
  padding: var(--sp-3);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--rd-xl);
  box-shadow: var(--sh-sm);
  transition: all var(--dur-base) var(--ease-out);
}
.composer-box.focused {
  border-color: var(--color-primary);
  box-shadow: var(--sh-focus), var(--sh-md);
}

textarea {
  flex: 1;
  min-height: 24px;
  max-height: 200px;
  padding: 6px var(--sp-2);
  border: none;
  outline: none;
  resize: none;
  background: transparent;
  font-size: var(--fs-base);
  line-height: var(--lh-normal);
  color: var(--color-text);
  font-family: inherit;
  overflow-y: auto;
}
textarea::placeholder {
  color: var(--color-text-tertiary);
}
textarea:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.actions {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  flex-shrink: 0;
}

.btn-send {
  width: 36px;
  height: 36px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--rd-full);
  background: var(--color-text-disabled);
  color: #fff;
  transition: all var(--dur-base) var(--ease-out);
  cursor: not-allowed;
}
.btn-send.enabled {
  background: var(--color-text);
  cursor: pointer;
}
.btn-send.enabled:hover {
  transform: scale(1.05);
  box-shadow: var(--sh-sm);
}
.btn-send:disabled { cursor: not-allowed; }

.btn-stop {
  width: 36px;
  height: 36px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--rd-full);
  background: var(--color-surface-3);
  border: 1px solid var(--color-border);
  transition: all var(--dur-base) var(--ease-out);
}
.btn-stop:hover { background: var(--color-border); }
.stop-square {
  width: 10px;
  height: 10px;
  background: var(--color-text);
  border-radius: 2px;
}

.composer-hint {
  margin-top: var(--sp-2);
  text-align: center;
  font-size: var(--fs-xs);
  color: var(--color-text-tertiary);
}
kbd {
  display: inline-block;
  padding: 1px 5px;
  margin: 0 1px;
  font-family: inherit;
  font-size: 11px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--rd-xs);
}
</style>
