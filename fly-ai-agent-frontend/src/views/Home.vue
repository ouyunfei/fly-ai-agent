<template>
  <div class="home">
    <div class="header">
      <h1>AI Agent 应用中心</h1>
      <p class="subtitle">选择您想要使用的 AI 应用</p>
    </div>

    <div class="app-grid">
      <div class="app-card" @click="goToLoveApp">
        <div class="app-icon love-icon">💕</div>
        <h2>AI 恋爱大师</h2>
        <p>专业的情感顾问，为您解答恋爱困惑，提供情感建议</p>
        <div class="app-tag">情感咨询</div>
      </div>

      <div class="app-card" @click="goToManus">
        <div class="app-icon manus-icon">🤖</div>
        <h2>AI 超级智能体</h2>
        <p>强大的通用 AI 助手，帮您处理各种复杂任务</p>
        <div class="app-tag">通用助手</div>
      </div>
    </div>

    <!-- 底部版权信息 -->
    <div class="footer">
      <div class="footer-content">
        <div class="footer-brand">
          <span class="brand-name">Fly AI Agent</span>
          <span class="brand-slogan">智能助手，贴心服务</span>
        </div>
        <div class="footer-links">
          <a href="#" class="footer-link">关于我们</a>
          <a href="#" class="footer-link">使用条款</a>
          <a href="#" class="footer-link">隐私政策</a>
          <a href="#" class="footer-link">联系我们</a>
        </div>
        <div class="footer-copyright">
          <p>© 2024 Fly AI Agent. All rights reserved.</p>
          <p>Powered by Vue3 & AI Technology</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()

const goToLoveApp = () => {
  router.push('/love-app')
}

const goToManus = () => {
  router.push('/manus')
}
</script>

<style scoped>
.home {
  min-height: 100vh;
  padding: 30px 16px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.header {
  text-align: center;
  margin-bottom: 30px;
  color: white;
}

.header h1 {
  font-size: 1.8rem;
  margin-bottom: 8px;
  text-shadow: 1px 1px 2px rgba(0, 0, 0, 0.2);
}

.subtitle {
  font-size: 0.75rem;
  opacity: 0.9;
}

.app-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 16px;
  max-width: 600px;
  margin: 0 auto;
  padding: 0 12px;
}

.app-card {
  background: white;
  border-radius: 12px;
  padding: 24px 20px;
  text-align: center;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.15);
}

.app-card:hover {
  transform: translateY(-6px);
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.25);
}

.app-icon {
  font-size: 2.5rem;
  margin-bottom: 12px;
}

.app-card h2 {
  font-size: 1rem;
  color: #333;
  margin-bottom: 10px;
}

.app-card p {
  color: #666;
  font-size: 0.7rem;
  line-height: 1.5;
  margin-bottom: 14px;
}

.app-tag {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 0.65rem;
  font-weight: 500;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

/* 底部版权信息 */
.footer {
  margin-top: 40px;
  padding: 24px 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.footer-content {
  max-width: 600px;
  margin: 0 auto;
  text-align: center;
}

.footer-brand {
  margin-bottom: 16px;
}

.brand-name {
  font-size: 0.9rem;
  font-weight: 600;
  color: white;
  margin-right: 8px;
}

.brand-slogan {
  font-size: 0.65rem;
  color: rgba(255, 255, 255, 0.7);
}

.footer-links {
  margin-bottom: 16px;
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 12px;
}

.footer-link {
  font-size: 0.6rem;
  color: rgba(255, 255, 255, 0.8);
  text-decoration: none;
  transition: color 0.3s;
}

.footer-link:hover {
  color: white;
}

.footer-copyright {
  font-size: 0.55rem;
  color: rgba(255, 255, 255, 0.6);
  line-height: 1.6;
}

.footer-copyright p {
  margin: 2px 0;
}

@media (max-width: 768px) {
  .header h1 {
    font-size: 1.5rem;
  }

  .app-grid {
    grid-template-columns: 1fr;
    padding: 0 8px;
  }

  .app-card {
    padding: 20px 16px;
  }

  .footer {
    margin-top: 30px;
    padding: 20px 12px;
  }

  .footer-links {
    gap: 8px;
  }
}
</style>
