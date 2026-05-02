# Fly AI Agent 前端 UI 重设计方案

> 文档目的:基于现有截图反馈,对照主流 AI 产品(ChatGPT / Qwen / Doubao / Gemini)的设计语言,提出系统化的前端重设计方案。
> 状态:**待确认**(等待用户拍板后再进入实施)
> 撰写时间:2025-05-02

---

## 一、现状诊断

### 1.1 技术栈(已确认,不变)

| 维度 | 现状 |
|---|---|
| 框架 | Vue 3 (`<script setup>` Composition API) |
| 构建 | Vite 5 |
| 路由 | Vue Router 4 |
| HTTP | Axios + 原生 EventSource(SSE) |
| UI 库 | **无**(纯手写 CSS) |
| 样式方案 | `<style scoped>` |
| 文件结构 | `src/views/{Home,LoveApp,ManusApp}.vue` 三个单文件组件 |

### 1.2 三个页面的核心问题

#### 📷 图一:首页 `Home.vue`

| 问题 | 证据 | 严重度 |
|---|---|---|
| **整体内容区过窄** | `.app-grid` `max-width: 600px`,在 1920×1080 屏上只占 31% 宽 | 🔴 严重 |
| **字号过小** | h1=`1.8rem`、subtitle=`0.75rem`(12px)、card 描述=`0.7rem`(11.2px)、footer=`0.55rem`(8.8px) | 🔴 严重 |
| **emoji 当主图标** | `💕`、`🤖` 直接写在 DOM 里 | 🟡 不专业 |
| **卡片只有 2 张,空间浪费** | 仅"恋爱大师/超级智能体",大屏幕显得空 | 🟡 |
| **没有头图/产品介绍** | 缺少 hero section 视觉吸引力 | 🟡 |
| **footer 链接是死链** | 关于我们/使用条款/隐私政策都是 `href="#"` | 🟢 |

#### 📷 图二/图三:对话页 `LoveApp.vue` / `ManusApp.vue`(结构几乎相同)

| 问题 | 证据 | 严重度 |
|---|---|---|
| **Sidebar 仅 140px,文字挤压** | `.sidebar { width: 140px }`、`.chat-title { font-size: 0.55rem }`(8.8px) | 🔴 严重 |
| **AI 回复字号 0.65rem** | `.reply-content { font-size: 0.65rem }`(10.4px) | 🔴 严重 |
| **用户消息样式像便利贴** | 黄色渐变背景 + 居中对齐(`align-items: center`)、`max-width: 65%` | 🔴 不符合主流 AI 对话气泡习惯(应右对齐) |
| **AI 回复像引用块** | 白底 + 左红边框,跟正常 AI 对话气泡完全不同 | 🔴 |
| **没有 Markdown 渲染** | `formatReply()` 只用 regex 处理 `**bold**`,代码块/列表/链接全不渲染 | 🟡 |
| **没有头像** | 用户/AI 都没有头像区分,纯靠位置识别 | 🟡 |
| **会话 ID 直接显示** | "会话ID: chat_177716446..." 是开发调试痕迹 | 🟡 不应给最终用户看到 |
| **空状态欠缺** | 进入只有一句欢迎语,没有 prompt 推荐卡片 | 🟡 |
| **代码大量重复** | LoveApp.vue 和 ManusApp.vue 几乎是 Ctrl+C/V,900+ 行代码 ×2 | 🟡 维护成本高 |

### 1.3 ui-ux-pro-max 关键检查项不达标

| 优先级 | 规则 | 当前是否达标 |
|---|---|---|
| 🔴 CRITICAL | `readable-font-size`:body 文字 ≥16px | ❌ 当前 8.8–11.2px |
| 🔴 CRITICAL | `color-contrast`:正文对比度 ≥4.5:1 | ⚠️ #bbb 灰色文字对比度不足 |
| 🔴 CRITICAL | `touch-target-size`:可点击 ≥44×44px | ❌ delete-btn 仅 20×20 |
| 🟠 HIGH | `container-width`:大屏 max-width 一致 | ❌ 600px 太窄 |
| 🟠 HIGH | `no-emoji-icons`:用 SVG 不用 emoji | ❌ 首页用 emoji |
| 🟠 HIGH | `visual-hierarchy`:层级靠尺寸/间距/对比度 | ⚠️ 字号差异不明显 |
| 🟡 MEDIUM | `color-semantic`:用语义色 token 而非 hex | ❌ 全是 hex 散布 |

---

## 二、对标主流 AI 产品

调研对象:**ChatGPT** / **Qwen Chat (通义千问)** / **Doubao (豆包)** / **Gemini**。

### 2.1 共性规律(All Big-4)

```
┌─────────────────────────────────────────────────────┐
│  Sidebar 240–280px      Main Chat 居中,max-w 768px  │
│ ┌────────┐  ┌──────────────────────────────────┐   │
│ │+ New   │  │  Header: 模型名 / 设置 / 头像     │   │
│ │        │  │ ┌─────────────────────────────┐  │   │
│ │最近    │  │ │  欢迎页: 大标题 + 推荐 prompts │  │   │
│ │  对话1 │  │ │                             │  │   │
│ │  对话2 │  │ │  对话:                      │  │   │
│ │  对话3 │  │ │    [👤] 你好                 │  │   │
│ │        │  │ │   [🤖] 你好,请问...         │  │   │
│ │        │  │ │                             │  │   │
│ │        │  │ └─────────────────────────────┘  │   │
│ │        │  │  ┌─────────── 输入框 ──────────┐ │   │
│ │用户头像│  │  │ 给 ___ 发送消息       附件 ⏵ │ │   │
│ └────────┘  └──┴───────────────────────────────┘   │
└─────────────────────────────────────────────────────┘
```

| 维度 | 主流统一规律 | 我们当前 |
|---|---|---|
| Sidebar 宽度 | 240–280px | ❌ 140px |
| 主区 max-width | 768px(ChatGPT)/ 800px(Qwen)/ 760px(Gemini) | ⚠️ 没限制 |
| Body 字号 | **15–16px** | ❌ 8–11px |
| 用户消息 | **靠右** + 浅灰/品牌色气泡 + 头像 | ❌ 居中黄底 |
| AI 消息 | **靠左** + 无背景 / 浅卡片 + Logo Avatar | ⚠️ 白底 + 红边框 |
| Markdown | **完整渲染**(代码块+列表+链接+表格) | ❌ 仅手写 regex |
| 欢迎页 | 大渐变 hero 标题 + 4 个推荐 prompt 卡 | ❌ 仅一句话 |

### 2.2 各家差异化

| 产品 | 主色 | 风格特征 | 我们可借鉴 |
|---|---|---|---|
| **ChatGPT** | 黑白 + 绿色 logo | 极简、克制、大量留白 | 对话气泡的克制风格 |
| **Qwen** | 紫蓝渐变(`#5C4FFF`) | 现代、品牌色强烈 | 渐变 hero 与紫色品牌色(已有基础) |
| **Doubao** | 橙红 + 卡通 IP | 年轻化、卡片式 prompts | **欢迎页推荐 prompts** 卡片 |
| **Gemini** | 蓝紫渐变 + Material 3 | 干净、动效自然、字号大 | 字号系统 + Material 状态层 |

---

## 三、目标设计

### 3.1 设计系统(基于 ui-ux-pro-max 规范)

#### Design Tokens(将集中维护到 `src/styles/tokens.css`)

```css
:root {
  /* 颜色 - 语义化 */
  --color-bg:           #fafafa;
  --color-surface:      #ffffff;
  --color-surface-2:    #f5f5f7;     /* sidebar bg */
  --color-border:       #e5e5e7;
  --color-text:         #1d1d1f;     /* AAA 对比度 */
  --color-text-secondary:#6e6e73;
  --color-text-tertiary: #98989d;
  --color-primary:       #5c4fff;    /* 紫色品牌色,继承现状 */
  --color-primary-hover: #4a3ff0;
  --color-accent-pink:   #ff5d8f;    /* 恋爱大师 */
  --color-accent-blue:   #2997ff;    /* 智能体 */
  --color-success:       #34c759;
  --color-error:         #ff3b30;

  /* 字号 - Material/iOS 双向参考 */
  --fs-xs:    12px;
  --fs-sm:    14px;
  --fs-base:  16px;   /* body */
  --fs-lg:    18px;
  --fs-xl:    20px;
  --fs-2xl:   24px;
  --fs-3xl:   32px;
  --fs-4xl:   48px;

  /* 行高 */
  --lh-tight:  1.25;
  --lh-normal: 1.5;
  --lh-relaxed:1.7;

  /* 间距 - 4/8 系统 */
  --sp-1: 4px;  --sp-2: 8px;  --sp-3: 12px;
  --sp-4: 16px; --sp-5: 20px; --sp-6: 24px;
  --sp-8: 32px; --sp-10:40px; --sp-12:48px;

  /* 圆角 */
  --rd-sm:  6px;
  --rd-md:  10px;
  --rd-lg:  16px;
  --rd-xl:  24px;
  --rd-full:9999px;

  /* 阴影 */
  --sh-sm: 0 1px 2px rgba(0,0,0,0.04);
  --sh-md: 0 4px 12px rgba(0,0,0,0.08);
  --sh-lg: 0 12px 40px rgba(0,0,0,0.12);

  /* 动画 */
  --ease-out: cubic-bezier(0.16, 1, 0.3, 1);
  --dur-fast: 150ms;
  --dur-base: 220ms;
  --dur-slow: 320ms;
}
```

### 3.2 页面 1:首页 `Home.vue`(对标 Qwen + Doubao 入口)

#### Layout

```
┌──────────────────────────────────────────────────────────┐
│              顶栏 60px:Logo  │  导航  │  设置/主题切换  │
├──────────────────────────────────────────────────────────┤
│                                                          │
│              [Hero Section, 高度 480px]                  │
│      ┌────────────────────────────────────────┐          │
│      │     Fly AI Agent                        │          │
│      │     一站式智能体应用中心                 │          │
│      │     [开始使用 → ]   [了解更多]           │          │
│      └────────────────────────────────────────┘          │
│              (背景:紫色渐变 + 微动效粒子)              │
├──────────────────────────────────────────────────────────┤
│                                                          │
│              选择您的 AI 应用                            │
│   ┌─────────┐  ┌─────────┐  ┌─────────┐  ┌─────────┐    │
│   │ [SVG]   │  │ [SVG]   │  │ [SVG]   │  │ [SVG]   │    │
│   │恋爱大师 │  │超级智能体│  │ 待开发  │  │ 待开发  │    │
│   │ 描述    │  │ 描述     │  │ 占位    │  │ 占位    │    │
│   │ Tag     │  │ Tag      │  │ Coming  │  │ Coming  │    │
│   └─────────┘  └─────────┘  └─────────┘  └─────────┘    │
│                                                          │
├──────────────────────────────────────────────────────────┤
│   [Feature 区: 3 列特性介绍 - 多模态 / RAG / 工具调用]   │
├──────────────────────────────────────────────────────────┤
│   Footer:Logo / 链接 / 版权                              │
└──────────────────────────────────────────────────────────┘
       页面 max-width: 1280px, 内容 max-w-1200, 居中
```

#### 关键变更

1. **移除 emoji,改用 lucide-vue-next 的 SVG 图标**(`Heart` / `Bot` / `Sparkles` / `Wand2`)
2. **字号系统化**:hero 标题 `48px`、副标题 `20px`、卡片标题 `18px`、描述 `15px`
3. **卡片网格**:`grid-template-columns: repeat(auto-fit, minmax(260px, 1fr))`,4 张并排;增加 2 张 "敬请期待" 占位卡(为后续扩展留入口)
4. **Hero CTA 按钮**:主按钮"开始使用"跳转到默认应用;次按钮"了解更多"滚动到 feature 区
5. **微动效**:卡片 hover 时 `translateY(-4px)` + 轻量阴影提升(220ms)
6. **暗色模式预留**:tokens 全用 CSS 变量,后续加 `[data-theme="dark"]` 即可

### 3.3 页面 2:对话页(`LoveApp.vue` + `ManusApp.vue` → 抽象为 `ChatLayout`)

#### 重大重构:DRY 化

把 `LoveApp.vue` 和 `ManusApp.vue` 共享的 ~85% 代码抽到一个布局组件 `ChatLayout.vue`,两个页面只传不同 props(品牌名、主题色、API 函数、placeholder)。

```
src/
  components/
    ChatLayout.vue       ← 新组件,核心布局
    ChatMessage.vue      ← 单条消息
    ChatComposer.vue     ← 底部输入框
    ChatSidebar.vue      ← 左侧会话列表
    WelcomeHero.vue      ← 空对话欢迎页
    MessageContent.vue   ← Markdown 渲染
  views/
    LoveApp.vue          ← 仅 30 行,传 props
    ManusApp.vue         ← 仅 30 行,传 props
  composables/
    useChatSessions.js   ← localStorage 会话管理
    useSseChat.js        ← SSE 连接管理
```

#### Layout

```
┌──────────────────────────────────────────────────────────────┐
│  [256px Sidebar]                  [Main Chat]                │
│  ┌──────────────┐  ┌─────────────────────────────────────┐   │
│  │ + 新对话     │  │ ← 返回   AI 恋爱大师   ⚙ 设置   ⊟  │ ← Header 56px
│  │              │  │─────────────────────────────────────│   │
│  │ 最近对话     │  │                                     │   │
│  │ ▸ 失恋怎么办  │  │   [空状态]                          │   │
│  │   昨天与 ... │  │   👋 你好,我是恋爱大师               │   │
│  │   暧昧期 ... │  │   有什么情感困扰可以聊聊?            │   │
│  │              │  │                                     │   │
│  │              │  │   [推荐 prompts 4 个卡片]            │   │
│  │              │  │   - 我喜欢的人 ...                   │   │
│  │              │  │   - 异地恋怎么办                     │   │
│  │              │  │   - 聊天没话题                       │   │
│  │              │  │   - 表白被拒了                       │   │
│  │              │  │                                     │   │
│  │              │  │   [对话状态:消息 max-w 768px 居中]  │   │
│  │              │  │                            你好  👤  │ ← 用户气泡(右对齐)
│  │              │  │  🤖 你好,我是 ...                   │ ← AI 消息(左对齐)
│  │              │  │                                     │
│  │              │  │  ┌───────────────────────────────┐  │
│  │              │  │  │ 描述你的情感困惑..      ↗     │  │ ← 输入框(圆角胶囊)
│  │  👤 用户菜单  │  │  └───────────────────────────────┘  │
│  └──────────────┘  └─────────────────────────────────────┘   │
└──────────────────────────────────────────────────────────────┘
```

#### 用户消息(对标 ChatGPT/Qwen)

```html
<div class="msg msg-user">
  <div class="msg-bubble">{{ text }}</div>
  <Avatar role="user" />
</div>
```

```css
.msg-user                { display: flex; justify-content: flex-end; gap: 12px; }
.msg-user .msg-bubble    {
  background: var(--color-surface-2);   /* #f5f5f7 浅灰 */
  color: var(--color-text);
  font-size: var(--fs-base);            /* 16px */
  line-height: 1.6;
  padding: 12px 16px;
  border-radius: 18px 18px 4px 18px;
  max-width: 75%;
}
```

#### AI 消息(对标 ChatGPT)

```html
<div class="msg msg-ai">
  <Avatar role="ai" :brand="brandColor" />
  <div class="msg-content">
    <MessageContent :markdown="text" />
  </div>
</div>
```

```css
.msg-ai                  { display: flex; gap: 12px; }
.msg-ai .msg-content     {
  flex: 1;
  font-size: var(--fs-base);
  line-height: 1.7;
  /* 无背景,直接在底色上展示 */
}
```

#### Markdown 渲染

引入 `markdown-it` + `highlight.js`(代码高亮),全面替换当前的 regex 拼装:
- ✅ 代码块(带语言标签 + 一键复制按钮)
- ✅ 有序/无序列表
- ✅ 表格
- ✅ 链接(target=_blank, rel=noopener)
- ✅ 标题层级 h1–h6
- ✅ 引用块
- ✅ 行内代码

#### 输入框(对标 ChatGPT 4o)

- 单行容器,自适应高度 24–200px
- 圆角胶囊 `border-radius: 24px`
- 字号 16px(输入框 ≥16px 可避免 iOS 自动放大)
- 右侧发送按钮:48×48 圆,主题色背景
- `Shift+Enter` 换行 / `Enter` 发送(保留现有逻辑)
- 灰色 placeholder 提示
- 加载中显示停止按钮(灰底圆 + 方形图标)

#### 欢迎页 / 空状态(对标 Doubao)

```
       👋 (大表情或品牌 SVG, 96×96)
       你好,我是 AI 恋爱大师
       专业的情感顾问,陪你走过每段感情

  ┌──────────────────┐  ┌──────────────────┐
  │ 💕 暧昧期        │  │ 💔 分手了         │
  │ 我喜欢的人最近...│  │ 怎么走出失恋阴霾  │
  └──────────────────┘  └──────────────────┘
  ┌──────────────────┐  ┌──────────────────┐
  │ 🎯 表白          │  │ 🌍 异地恋        │
  │ 怎样表白成功率高 │  │ 异地恋怎么经营    │
  └──────────────────┘  └──────────────────┘
```

每个 prompt 卡片点击 = 自动填入输入框并发送。

### 3.4 移除/隐藏的元素

| 元素 | 处理 | 原因 |
|---|---|---|
| 顶部右上角 "会话ID: chat_xxxx" | **移除显示**(保留作为内部状态) | 开发调试痕迹,污染 UX |
| 黄色用户消息背景 | **改为浅灰气泡** | 不符合主流 AI 对话视觉语言 |
| AI 消息红色左边框 | **移除** | 看起来像引用块,不像对话 |
| Footer 死链(关于我们等) | **保留但加注释**或改成真实文档 | 暂未实现的功能用 disabled 视觉 |
| `formatReply` 自写正则 | **替换为 markdown-it** | 解析能力极弱,容易踩坑 |

---

## 四、技术决策

### 4.1 是否引入 UI 库?

**结论:不引入完整 UI 库**(避免大幅改造现有结构),但精选 3 个微依赖:

| 库 | 用途 | 体积(gz) |
|---|---|---|
| **lucide-vue-next** | SVG 图标(替换 emoji) | ~2KB(按需) |
| **markdown-it** | Markdown 渲染 | ~30KB |
| **highlight.js**(按需 5 种语言) | 代码块高亮 | ~25KB |

总增量 ≈ **~57KB gz**,可接受。

### 4.2 是否改 Vue 3 → 加 TypeScript?

**结论:不动**。现有代码是纯 JS Vue 3,不引入 TS 以减少改造面。

### 4.3 暗色模式?

**结论:本期预留 token,不实现**。所有颜色用 CSS 变量,后续在 `<html data-theme="dark">` 下覆写即可。

### 4.4 响应式?

**结论:仍以桌面优先,但断点完善**。
- 桌面 ≥1024px:Sidebar 256px + 主区 max-768px 居中
- 平板 768–1023px:Sidebar 收起为图标栏
- 手机 <768px:Sidebar 浮层(已实现) + 全宽主区

---

## 五、改造计划(按阶段,**每阶段需用户确认**)

### Phase 1:基础设施(预计 30min)

- [ ] 新建 `src/styles/tokens.css`(设计 tokens)
- [ ] `App.vue` 引入 tokens
- [ ] 安装 `lucide-vue-next` / `markdown-it` / `highlight.js`(`npm install`)
- [ ] 新建 `src/components/MessageContent.vue`(markdown 渲染)

### Phase 2:首页(预计 1h)

- [ ] 重写 `Home.vue` 实现新布局(hero + 卡片网格 + features + footer)
- [ ] 替换所有 emoji 为 lucide SVG
- [ ] 字号 / 间距 / 颜色全部用 token

### Phase 3:抽出共享组件(预计 1.5h)

- [ ] 新建 `ChatLayout.vue`(主框架)
- [ ] 新建 `ChatSidebar.vue`、`ChatMessage.vue`、`ChatComposer.vue`、`WelcomeHero.vue`
- [ ] 新建 composables:`useChatSessions.js`、`useSseChat.js`
- [ ] `LoveApp.vue` 和 `ManusApp.vue` 改为 props 配置(每个 30 行)

### Phase 4:细节打磨(预计 30min)

- [ ] 推荐 prompt 卡片(每个应用 4 个)
- [ ] 加载态骨架屏 / 空状态优化
- [ ] 键盘 a11y(Tab 顺序、focus ring)
- [ ] 响应式断点验证

### Phase 5:测试 + 截图(预计 30min)

- [ ] 本地浏览三个页面截图,与原图对比
- [ ] 不同分辨率验证(1920 / 1366 / 768 / 375)
- [ ] 验证 SSE 对话功能不被破坏

**总计预估:4 小时**

---

## 六、风险与回退

| 风险 | 影响 | 缓解 |
|---|---|---|
| 重构组件过深导致 bug | 对话功能失效 | 每个 Phase 提交一次,git 可回滚 |
| `markdown-it` 渲染异常 AI 历史消息 | 旧 localStorage 数据兼容性 | 加 try/catch fallback 到 plain text |
| 新依赖打包体积变大 | 首屏稍慢 | 路由级懒加载 ChatLayout |
| 用户原 ID 显示功能被某些用户依赖 | 调试困难 | 改为 dev 环境下显示,prod 隐藏 |

---

## 七、需要你拍板的关键决策

请回答以下问题(可勾选 / 自由补充):

### Q1:整体范围
- [ ] **A1**. 完整执行 Phase 1–5(4 小时,推荐)
- [ ] **A2**. 只做样式优化(Phase 1+2 + 简化版 3),不抽组件(2 小时)
- [ ] **A3**. 只改首页字号和卡片大小,对话页保持不动(30 分钟最小修改)

### Q2:品牌色
- [ ] **B1**. 沿用现有紫色 `#667eea → #764ba2` 渐变
- [ ] **B2**. 改用 Qwen 风格 `#5C4FFF` 单一主色
- [ ] **B3**. 让恋爱大师用粉(`#ff5d8f`)、智能体用紫蓝(`#5c4fff`)双品牌(推荐)

### Q3:首页是否加"敬请期待"的占位卡(为未来扩展)?
- [ ] **C1**. 加 2 个占位 → 共 4 卡片,大屏更饱满
- [ ] **C2**. 不加,只显示真实可用的 2 个

### Q4:Markdown 渲染范围
- [ ] **D1**. 引入 `markdown-it` 完整渲染(代码块/表格/列表)(推荐)
- [ ] **D2**. 维持现状(只支持加粗+换行),减少依赖

### Q5:推荐 prompt 卡片
- [ ] **E1**. 每个应用做 4 个推荐 prompt(增强首次使用体验)
- [ ] **E2**. 暂不做,空对话只放欢迎语

### Q6:其他你想改 / 不想动的地方?

> ____(自由补充)

---

**确认完上述选择后,我将逐 Phase 实施,每完成一阶段截图给你检查再进入下一阶段。**
