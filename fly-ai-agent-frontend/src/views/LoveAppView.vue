<template>
  <ChatLayout
    title="AI 恋爱大师"
    variant="love"
    storage-key="love_app"
    welcome-title="你好,我是你的情感咨询师"
    welcome-subtitle="在这里你可以放心倾诉任何感情困扰,我会陪你一起聊聊。"
    composer-placeholder="描述你的情感困惑..."
    first-assistant-greeting="你好,我是你的情感咨询师。在这里,你可以放心倾诉任何感情困扰。"
    :prompts="prompts"
    :sse-call="chatWithLoveAppSse"
  />
</template>

<script setup>
import ChatLayout from '../components/ChatLayout.vue'
import { chatWithLoveAppSse } from '../api/request.js'

const prompts = [
  {
    emoji: '💕',
    title: '暧昧期试探',
    prompt: '我喜欢的人最近态度变得若即若离,我该怎么主动一点又不显得太冒进?'
  },
  {
    emoji: '💔',
    title: '走出失恋',
    prompt: '刚分手两周,情绪经常崩溃,有什么实用的方法能帮我调整状态?'
  },
  {
    emoji: '🎯',
    title: '表白策略',
    prompt: '我想对暗恋三年的同学表白,该怎么开口才比较有把握?'
  },
  {
    emoji: '🌍',
    title: '异地恋经营',
    prompt: '我和对象异地一年多了,最近聊天越来越少,如何重新拉近距离?'
  }
]
</script>
