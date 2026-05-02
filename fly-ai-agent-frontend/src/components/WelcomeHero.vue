<template>
  <div class="welcome">
    <div class="welcome-logo" :style="{ background: gradient }">
      <component :is="iconCmp" :size="40" />
    </div>
    <h2 class="welcome-title">{{ title }}</h2>
    <p class="welcome-sub">{{ subtitle }}</p>

    <div v-if="prompts && prompts.length" class="prompts">
      <button
        v-for="(p, i) in prompts"
        :key="i"
        class="prompt-card"
        type="button"
        @click="$emit('pick', p.prompt)"
      >
        <div class="prompt-emoji" aria-hidden="true">{{ p.emoji }}</div>
        <div class="prompt-content">
          <div class="prompt-title">{{ p.title }}</div>
          <div class="prompt-desc">{{ p.prompt }}</div>
        </div>
      </button>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { Heart, Bot } from 'lucide-vue-next'

const props = defineProps({
  variant:  { type: String, default: 'bot' },   // 'love' | 'bot'
  title:    { type: String, required: true },
  subtitle: { type: String, default: '' },
  prompts:  { type: Array,  default: () => [] } // [{ emoji, title, prompt }]
})

defineEmits(['pick'])

const iconCmp = computed(() => props.variant === 'love' ? Heart : Bot)
const gradient = computed(() => props.variant === 'love' ? 'var(--gradient-love)' : 'var(--gradient-bot)')
</script>

<style scoped>
.welcome {
  max-width: var(--chat-max-w);
  margin: 0 auto;
  padding: var(--sp-12) var(--sp-4);
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
}
.welcome-logo {
  width: 84px;
  height: 84px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  border-radius: var(--rd-xl);
  box-shadow: var(--sh-md);
  margin-bottom: var(--sp-5);
}
.welcome-title {
  font-size: var(--fs-2xl);
  font-weight: var(--fw-bold);
  letter-spacing: -0.01em;
  margin-bottom: var(--sp-2);
}
.welcome-sub {
  font-size: var(--fs-base);
  color: var(--color-text-secondary);
  line-height: var(--lh-relaxed);
  margin-bottom: var(--sp-10);
  max-width: 480px;
}

.prompts {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: var(--sp-3);
  width: 100%;
  max-width: 640px;
}
.prompt-card {
  display: flex;
  align-items: flex-start;
  gap: var(--sp-3);
  padding: var(--sp-4);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--rd-md);
  text-align: left;
  transition: all var(--dur-base) var(--ease-out);
  cursor: pointer;
}
.prompt-card:hover {
  transform: translateY(-2px);
  border-color: var(--color-border-strong);
  box-shadow: var(--sh-md);
}
.prompt-emoji {
  font-size: 20px;
  line-height: 1;
  flex-shrink: 0;
}
.prompt-content {
  flex: 1;
  min-width: 0;
}
.prompt-title {
  font-size: var(--fs-sm);
  font-weight: var(--fw-semibold);
  color: var(--color-text);
  margin-bottom: 2px;
}
.prompt-desc {
  font-size: var(--fs-xs);
  color: var(--color-text-secondary);
  line-height: var(--lh-snug);
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

@media (max-width: 640px) {
  .prompts { grid-template-columns: 1fr; }
  .welcome { padding: var(--sp-8) var(--sp-3); }
  .welcome-title { font-size: var(--fs-xl); }
}
</style>
