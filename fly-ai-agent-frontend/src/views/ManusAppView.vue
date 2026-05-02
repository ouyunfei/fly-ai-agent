<template>
  <ChatLayout
    title="AI 超级智能体"
    variant="bot"
    storage-key="manus_app"
    welcome-title="你好,我是 AI 超级智能体"
    welcome-subtitle="我可以规划任务、调用工具、读写文件、查询信息,告诉我你想完成什么。"
    composer-placeholder="说说你想完成什么任务..."
    first-assistant-greeting="你好,我是 AI 超级智能体。我可以帮你规划任务、调用工具、查询信息,请告诉我你的需求。"
    :prompts="prompts"
    :agent-mode="true"
    :sse-call="chatWithManusFluxSse"
  />
</template>

<script setup>
import ChatLayout from '../components/ChatLayout.vue'
import { chatWithManusFluxSse } from '../api/request.js'

const prompts = [
  {
    emoji: '🧭',
    title: '行程规划',
    prompt: '帮我规划一份 5 天 4 晚的成都旅行行程,预算 4000 元,包含必去景点和小吃推荐。'
  },
  {
    emoji: '📄',
    title: '文档总结',
    prompt: '帮我总结《人月神话》这本书的核心观点,并用 5 条要点输出。'
  },
  {
    emoji: '💻',
    title: '编程问题',
    prompt: '用 Java 实现一个支持 LRU 淘汰策略的本地缓存,要求线程安全并附测试用例。'
  },
  {
    emoji: '🔎',
    title: '资料检索',
    prompt: '搜索 2024 年 GPT-4o 的核心技术亮点,整理成一份结构清晰的简报。'
  }
]
</script>
