<template>
  <div class="home">
    <!-- 顶部导航 -->
    <header class="nav">
      <div class="nav-inner">
        <a class="brand" href="/" aria-label="Fly AI Agent">
          <span class="brand-logo" aria-hidden="true">
            <Sparkles :size="20" />
          </span>
          <span class="brand-name">Fly AI Agent</span>
        </a>
        <nav class="nav-links" aria-label="主导航">
          <a href="#apps" class="nav-link">应用</a>
          <a href="#features" class="nav-link">能力</a>
          <a href="https://github.com" target="_blank" rel="noopener" class="nav-link">GitHub</a>
        </nav>
      </div>
    </header>

    <!-- Hero 区 -->
    <section class="hero">
      <div class="hero-bg" aria-hidden="true"></div>
      <div class="hero-inner">
        <div class="hero-badge">
          <span class="pulse"></span>
          <span>由阿里云通义千问驱动</span>
        </div>
        <h1 class="hero-title">
          一站式 <span class="grad-text">AI 智能体</span><br />应用中心
        </h1>
        <p class="hero-subtitle">
          集成情感咨询、通用智能体、RAG 检索与工具调用,让 AI 为你解决真实问题。
        </p>
        <div class="hero-cta">
          <button class="btn btn-primary" @click="goToManus">
            <span>立即体验</span>
            <ArrowRight :size="18" />
          </button>
          <a href="#features" class="btn btn-ghost">了解能力</a>
        </div>
      </div>
    </section>

    <!-- 应用卡片网格 -->
    <section id="apps" class="apps-section">
      <div class="section-header">
        <h2 class="section-title">选择你的 AI 应用</h2>
        <p class="section-subtitle">每个智能体都专注特定场景,更懂你的需求</p>
      </div>

      <div class="app-grid">
        <!-- 恋爱大师 -->
        <article class="app-card love" @click="goToLoveApp" tabindex="0" @keydown.enter="goToLoveApp">
          <div class="app-card-icon love">
            <Heart :size="28" />
          </div>
          <h3 class="app-card-title">AI 恋爱大师</h3>
          <p class="app-card-desc">专业的情感顾问,为你解答恋爱困惑,陪你走过每段感情旅程。</p>
          <div class="app-card-meta">
            <span class="app-tag love">情感咨询</span>
            <span class="app-tag-arrow">
              <ArrowRight :size="16" />
            </span>
          </div>
        </article>

        <!-- 超级智能体 -->
        <article class="app-card manus" @click="goToManus" tabindex="0" @keydown.enter="goToManus">
          <div class="app-card-icon manus">
            <Bot :size="28" />
          </div>
          <h3 class="app-card-title">AI 超级智能体</h3>
          <p class="app-card-desc">强大的通用 AI 助手,具备规划、工具调用、文件读写等高级能力。</p>
          <div class="app-card-meta">
            <span class="app-tag manus">通用助手</span>
            <span class="app-tag-arrow">
              <ArrowRight :size="16" />
            </span>
          </div>
        </article>

        <!-- 占位: 图像搜索 -->
        <article class="app-card coming">
          <div class="app-card-icon coming">
            <ImageIcon :size="28" />
          </div>
          <h3 class="app-card-title">AI 图像搜索</h3>
          <p class="app-card-desc">基于自然语言的图片资源检索,快速找到你需要的素材。</p>
          <div class="app-card-meta">
            <span class="app-tag coming">敬请期待</span>
          </div>
        </article>

        <!-- 占位: 知识库问答 -->
        <article class="app-card coming">
          <div class="app-card-icon coming">
            <BookOpen :size="28" />
          </div>
          <h3 class="app-card-title">AI 知识库</h3>
          <p class="app-card-desc">上传你的文档,基于 RAG 向量检索快速问答,让 AI 懂你的业务。</p>
          <div class="app-card-meta">
            <span class="app-tag coming">敬请期待</span>
          </div>
        </article>
      </div>
    </section>

    <!-- 特性区 -->
    <section id="features" class="features-section">
      <div class="section-header">
        <h2 class="section-title">核心能力</h2>
        <p class="section-subtitle">强大底座,灵活扩展</p>
      </div>

      <div class="feature-grid">
        <div class="feature-item">
          <div class="feature-icon">
            <Brain :size="24" />
          </div>
          <h4 class="feature-title">大模型驱动</h4>
          <p class="feature-desc">基于通义千问 Qwen-Max,中文场景下响应准确,理解力强。</p>
        </div>
        <div class="feature-item">
          <div class="feature-icon">
            <Database :size="24" />
          </div>
          <h4 class="feature-title">RAG 知识增强</h4>
          <p class="feature-desc">支持向量检索与本地知识库,让 AI 回答有据可依。</p>
        </div>
        <div class="feature-item">
          <div class="feature-icon">
            <Wrench :size="24" />
          </div>
          <h4 class="feature-title">工具与 MCP</h4>
          <p class="feature-desc">集成文件读写、PDF、网页抓取、图像搜索等多种工具。</p>
        </div>
        <div class="feature-item">
          <div class="feature-icon">
            <MessageSquare :size="24" />
          </div>
          <h4 class="feature-title">多轮会话</h4>
          <p class="feature-desc">本地持久化会话记录,随时切换/删除,隐私可控。</p>
        </div>
        <div class="feature-item">
          <div class="feature-icon">
            <Zap :size="24" />
          </div>
          <h4 class="feature-title">流式响应</h4>
          <p class="feature-desc">SSE 流式输出,打字机体验,无需漫长等待。</p>
        </div>
        <div class="feature-item">
          <div class="feature-icon">
            <ShieldCheck :size="24" />
          </div>
          <h4 class="feature-title">私有化部署</h4>
          <p class="feature-desc">Spring Boot + Vue 全栈开源,可自部署到任意服务器。</p>
        </div>
      </div>
    </section>

    <!-- Footer -->
    <footer class="footer">
      <div class="footer-inner">
        <div class="footer-brand">
          <div class="footer-brand-name">
            <Sparkles :size="18" />
            <span>Fly AI Agent</span>
          </div>
          <p class="footer-slogan">智能助手,贴心服务</p>
        </div>
        <div class="footer-links">
          <a href="#apps" class="footer-link">应用中心</a>
          <a href="#features" class="footer-link">核心能力</a>
          <a href="https://github.com" target="_blank" rel="noopener" class="footer-link">GitHub</a>
          <a href="mailto:hello@example.com" class="footer-link">联系我们</a>
        </div>
        <p class="footer-copyright">
          © {{ year }} Fly AI Agent · Powered by Spring AI & Vue 3
        </p>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import {
  Sparkles,
  ArrowRight,
  Heart,
  Bot,
  Image as ImageIcon,
  BookOpen,
  Brain,
  Database,
  Wrench,
  MessageSquare,
  Zap,
  ShieldCheck
} from 'lucide-vue-next'

const router = useRouter()
const year = computed(() => new Date().getFullYear())

const goToLoveApp = () => router.push('/love-app')
const goToManus   = () => router.push('/manus')
</script>

<style scoped>
.home {
  min-height: 100vh;
  background: var(--color-bg);
  color: var(--color-text);
}

/* ============ Nav ============ */
.nav {
  position: sticky;
  top: 0;
  z-index: var(--z-sticky);
  background: rgba(255, 255, 255, 0.82);
  backdrop-filter: saturate(180%) blur(20px);
  -webkit-backdrop-filter: saturate(180%) blur(20px);
  border-bottom: 1px solid var(--color-border);
}
.nav-inner {
  max-width: var(--page-max-w);
  margin: 0 auto;
  padding: 0 var(--sp-6);
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.brand {
  display: inline-flex;
  align-items: center;
  gap: var(--sp-2);
  color: var(--color-text);
  font-weight: var(--fw-semibold);
  font-size: var(--fs-md);
}
.brand-logo {
  width: 32px;
  height: 32px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--rd-sm);
  background: var(--gradient-brand);
  color: #fff;
  box-shadow: var(--sh-sm);
}
.nav-links {
  display: flex;
  gap: var(--sp-6);
}
.nav-link {
  color: var(--color-text-secondary);
  font-size: var(--fs-sm);
  font-weight: var(--fw-medium);
  padding: var(--sp-2) var(--sp-3);
  border-radius: var(--rd-sm);
  transition: all var(--dur-fast) var(--ease-out);
}
.nav-link:hover {
  color: var(--color-text);
  background: var(--color-surface-2);
}

/* ============ Hero ============ */
.hero {
  position: relative;
  overflow: hidden;
  padding: var(--sp-20) var(--sp-6) var(--sp-16);
}
.hero-bg {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(ellipse at 20% 10%, rgba(92, 79, 255, 0.18) 0%, transparent 50%),
    radial-gradient(ellipse at 80% 30%, rgba(255, 93, 143, 0.16) 0%, transparent 50%),
    radial-gradient(ellipse at 50% 80%, rgba(109, 171, 255, 0.14) 0%, transparent 60%);
  pointer-events: none;
}
.hero-inner {
  position: relative;
  max-width: 880px;
  margin: 0 auto;
  text-align: center;
}
.hero-badge {
  display: inline-flex;
  align-items: center;
  gap: var(--sp-2);
  padding: 6px 14px;
  border-radius: var(--rd-full);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  font-size: var(--fs-sm);
  color: var(--color-text-secondary);
  box-shadow: var(--sh-xs);
  margin-bottom: var(--sp-6);
}
.pulse {
  width: 8px;
  height: 8px;
  border-radius: var(--rd-full);
  background: var(--color-success);
  box-shadow: 0 0 0 0 rgba(52, 199, 89, 0.45);
  animation: pulse-ring 1.8s ease-out infinite;
}
@keyframes pulse-ring {
  0%   { box-shadow: 0 0 0 0 rgba(52, 199, 89, 0.45); }
  100% { box-shadow: 0 0 0 10px rgba(52, 199, 89, 0); }
}
.hero-title {
  font-size: var(--fs-4xl);
  font-weight: var(--fw-bold);
  line-height: var(--lh-tight);
  letter-spacing: -0.02em;
  margin-bottom: var(--sp-5);
}
.grad-text {
  background: var(--gradient-brand);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
  -webkit-text-fill-color: transparent;
}
.hero-subtitle {
  font-size: var(--fs-lg);
  color: var(--color-text-secondary);
  line-height: var(--lh-relaxed);
  max-width: 640px;
  margin: 0 auto var(--sp-8);
}
.hero-cta {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: var(--sp-3);
}

/* ============ Buttons ============ */
.btn {
  display: inline-flex;
  align-items: center;
  gap: var(--sp-2);
  height: 48px;
  padding: 0 var(--sp-6);
  border-radius: var(--rd-full);
  font-size: var(--fs-base);
  font-weight: var(--fw-semibold);
  line-height: 1;
  transition: all var(--dur-base) var(--ease-out);
}
.btn-primary {
  background: var(--gradient-brand);
  color: var(--color-primary-text);
  box-shadow: 0 6px 20px rgba(92, 79, 255, 0.35);
}
.btn-primary:hover {
  transform: translateY(-1px);
  box-shadow: 0 10px 28px rgba(92, 79, 255, 0.45);
}
.btn-primary:active {
  transform: translateY(0);
}
.btn-ghost {
  color: var(--color-text);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
}
.btn-ghost:hover {
  background: var(--color-surface-2);
  border-color: var(--color-border-strong);
}

/* ============ Section Header ============ */
.section-header {
  text-align: center;
  max-width: 680px;
  margin: 0 auto var(--sp-10);
}
.section-title {
  font-size: var(--fs-2xl);
  font-weight: var(--fw-bold);
  letter-spacing: -0.01em;
  margin-bottom: var(--sp-3);
}
.section-subtitle {
  font-size: var(--fs-base);
  color: var(--color-text-secondary);
  line-height: var(--lh-relaxed);
}

/* ============ Apps Section ============ */
.apps-section {
  padding: var(--sp-16) var(--sp-6);
  max-width: var(--page-max-w);
  margin: 0 auto;
}
.app-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(260px, 1fr));
  gap: var(--sp-6);
}
.app-card {
  position: relative;
  padding: var(--sp-8);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--rd-lg);
  cursor: pointer;
  transition: all var(--dur-base) var(--ease-out);
  outline: none;
}
.app-card:hover,
.app-card:focus-visible {
  transform: translateY(-4px);
  box-shadow: var(--sh-lg);
  border-color: var(--color-border-strong);
}
.app-card.coming {
  cursor: default;
  opacity: 0.7;
}
.app-card.coming:hover {
  transform: none;
  box-shadow: var(--sh-sm);
}
.app-card-icon {
  width: 56px;
  height: 56px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--rd-md);
  margin-bottom: var(--sp-5);
  color: #fff;
}
.app-card-icon.love   { background: var(--gradient-love); }
.app-card-icon.manus  { background: var(--gradient-bot);  }
.app-card-icon.coming {
  background: var(--color-surface-2);
  color: var(--color-text-tertiary);
  border: 1px dashed var(--color-border-strong);
}
.app-card-title {
  font-size: var(--fs-xl);
  font-weight: var(--fw-semibold);
  margin-bottom: var(--sp-2);
  letter-spacing: -0.01em;
}
.app-card-desc {
  color: var(--color-text-secondary);
  font-size: var(--fs-sm);
  line-height: var(--lh-relaxed);
  margin-bottom: var(--sp-5);
  min-height: 42px;
}
.app-card-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.app-tag {
  display: inline-flex;
  align-items: center;
  padding: 4px 10px;
  border-radius: var(--rd-full);
  font-size: var(--fs-xs);
  font-weight: var(--fw-medium);
}
.app-tag.love {
  background: var(--color-love-light);
  color: var(--color-love);
}
.app-tag.manus {
  background: var(--color-primary-light);
  color: var(--color-primary);
}
.app-tag.coming {
  background: var(--color-surface-2);
  color: var(--color-text-tertiary);
}
.app-tag-arrow {
  width: 28px;
  height: 28px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--rd-full);
  color: var(--color-text-tertiary);
  transition: all var(--dur-base) var(--ease-out);
}
.app-card:hover .app-tag-arrow {
  color: var(--color-primary);
  background: var(--color-primary-light);
  transform: translateX(2px);
}
.app-card.love:hover .app-tag-arrow {
  color: var(--color-love);
  background: var(--color-love-light);
}

/* ============ Features Section ============ */
.features-section {
  padding: var(--sp-16) var(--sp-6);
  max-width: var(--page-max-w);
  margin: 0 auto;
  background: var(--color-surface);
  border-top: 1px solid var(--color-border);
  border-bottom: 1px solid var(--color-border);
}
.feature-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(260px, 1fr));
  gap: var(--sp-8);
}
.feature-item {
  padding: var(--sp-2);
}
.feature-icon {
  width: 44px;
  height: 44px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--rd-md);
  background: var(--color-primary-light);
  color: var(--color-primary);
  margin-bottom: var(--sp-4);
}
.feature-title {
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
  margin-bottom: var(--sp-2);
}
.feature-desc {
  font-size: var(--fs-sm);
  color: var(--color-text-secondary);
  line-height: var(--lh-relaxed);
}

/* ============ Footer ============ */
.footer {
  padding: var(--sp-10) var(--sp-6);
  background: var(--color-bg);
}
.footer-inner {
  max-width: var(--page-max-w);
  margin: 0 auto;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-6);
}
.footer-brand-name {
  display: inline-flex;
  align-items: center;
  gap: var(--sp-2);
  font-size: var(--fs-base);
  font-weight: var(--fw-semibold);
  color: var(--color-text);
  margin-bottom: var(--sp-1);
}
.footer-slogan {
  font-size: var(--fs-sm);
  color: var(--color-text-tertiary);
}
.footer-links {
  display: flex;
  flex-wrap: wrap;
  gap: var(--sp-5);
}
.footer-link {
  font-size: var(--fs-sm);
  color: var(--color-text-secondary);
  transition: color var(--dur-fast) var(--ease-out);
}
.footer-link:hover {
  color: var(--color-text);
}
.footer-copyright {
  font-size: var(--fs-xs);
  color: var(--color-text-tertiary);
  flex-basis: 100%;
  text-align: center;
  padding-top: var(--sp-5);
  border-top: 1px solid var(--color-border);
  margin-top: var(--sp-3);
}

/* ============ Responsive ============ */
@media (max-width: 768px) {
  .nav-inner { padding: 0 var(--sp-4); }
  .nav-links { gap: var(--sp-3); }
  .nav-link  { padding: var(--sp-1) var(--sp-2); }

  .hero       { padding: var(--sp-12) var(--sp-4) var(--sp-10); }
  .hero-title { font-size: 36px; }
  .hero-subtitle { font-size: var(--fs-base); }

  .apps-section,
  .features-section { padding: var(--sp-10) var(--sp-4); }
  .app-grid,
  .feature-grid { grid-template-columns: 1fr; gap: var(--sp-4); }

  .section-title    { font-size: var(--fs-xl); }
  .section-subtitle { font-size: var(--fs-sm); }

  .footer-inner { flex-direction: column; text-align: center; }
}
</style>
