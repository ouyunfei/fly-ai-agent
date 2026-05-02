<template>
  <div class="md-content" v-html="html" @click="onClick"></div>
</template>

<script setup>
import { computed } from 'vue'
import MarkdownIt from 'markdown-it'
import hljs from 'highlight.js/lib/core'
import javascript from 'highlight.js/lib/languages/javascript'
import typescript from 'highlight.js/lib/languages/typescript'
import python from 'highlight.js/lib/languages/python'
import java from 'highlight.js/lib/languages/java'
import bash from 'highlight.js/lib/languages/bash'
import json from 'highlight.js/lib/languages/json'
import xml from 'highlight.js/lib/languages/xml'
import css from 'highlight.js/lib/languages/css'
import sql from 'highlight.js/lib/languages/sql'
import 'highlight.js/styles/atom-one-light.css'

hljs.registerLanguage('javascript', javascript)
hljs.registerLanguage('js', javascript)
hljs.registerLanguage('typescript', typescript)
hljs.registerLanguage('ts', typescript)
hljs.registerLanguage('python', python)
hljs.registerLanguage('py', python)
hljs.registerLanguage('java', java)
hljs.registerLanguage('bash', bash)
hljs.registerLanguage('sh', bash)
hljs.registerLanguage('shell', bash)
hljs.registerLanguage('json', json)
hljs.registerLanguage('xml', xml)
hljs.registerLanguage('html', xml)
hljs.registerLanguage('css', css)
hljs.registerLanguage('sql', sql)

const props = defineProps({
  text: { type: String, default: '' }
})

const md = new MarkdownIt({
  html: false,
  linkify: true,
  breaks: true,
  typographer: false,
  highlight: (code, lang) => {
    const language = (lang || '').toLowerCase().trim()
    const displayLang = language || 'text'
    let highlighted = ''
    try {
      if (language && hljs.getLanguage(language)) {
        highlighted = hljs.highlight(code, { language, ignoreIllegals: true }).value
      } else {
        highlighted = md.utils.escapeHtml(code)
      }
    } catch (_) {
      highlighted = md.utils.escapeHtml(code)
    }
    const escapedCode = encodeURIComponent(code)
    return (
      `<div class="md-code-wrap">` +
        `<div class="md-code-head">` +
          `<span class="md-code-lang">${displayLang}</span>` +
          `<button class="md-code-copy" type="button" data-code="${escapedCode}" aria-label="复制代码">` +
            `<svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2">` +
              `<rect x="9" y="9" width="13" height="13" rx="2"/>` +
              `<path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/>` +
            `</svg>` +
            `<span>复制</span>` +
          `</button>` +
        `</div>` +
        `<pre class="md-code"><code class="hljs language-${displayLang}">${highlighted}</code></pre>` +
      `</div>`
    )
  }
})

// 默认 link 添加 target=_blank + rel
const defaultLinkRender = md.renderer.rules.link_open ||
  function (tokens, idx, opts, env, self) { return self.renderToken(tokens, idx, opts) }
md.renderer.rules.link_open = function (tokens, idx, opts, env, self) {
  tokens[idx].attrSet('target', '_blank')
  tokens[idx].attrSet('rel', 'noopener noreferrer')
  return defaultLinkRender(tokens, idx, opts, env, self)
}

// AI 原始输出中可能带有 agent 思考步骤, 清洗掉
const cleanAgentTrace = (raw) => {
  if (!raw) return ''
  let s = String(raw)
  // 处理转义
  s = s.replace(/\\n/g, '\n').replace(/\\"/g, '"').replace(/\\'/g, "'")
  // 过滤 Agent 执行痕迹
  s = s.replace(/Step \d+:\s*工具\s+\w+\s+返回的结果[：:]\s*/g, '')
  s = s.replace(/Step \d+:\s*思考完成.*?\n/g, '')
  s = s.replace(/Step \d+:\s*工具 doTerminate.*?\n/g, '')
  // 文件输出格式: 取出实际内容
  const fileMatch = s.match(/文件已生成[：:]\s*[^\n]+\n\n([\s\S]*?)(?=Step \d+:|$)/i)
  if (fileMatch && fileMatch[1].trim()) {
    s = fileMatch[1].trim()
  }
  return s.trim()
}

const html = computed(() => {
  try {
    return md.render(cleanAgentTrace(props.text))
  } catch (_) {
    // 回退: 纯文本 + 换行
    const safe = (props.text || '').replace(/[&<>"']/g, (c) => ({
      '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    })[c])
    return `<p>${safe.replace(/\n/g, '<br>')}</p>`
  }
})

// 事件委托: 代码块复制按钮
const onClick = (e) => {
  const btn = e.target.closest('.md-code-copy')
  if (!btn) return
  const raw = btn.getAttribute('data-code')
  if (!raw) return
  const text = decodeURIComponent(raw)
  const done = () => {
    const label = btn.querySelector('span')
    if (label) {
      const prev = label.textContent
      label.textContent = '已复制'
      setTimeout(() => { label.textContent = prev }, 1500)
    }
  }
  if (navigator.clipboard && navigator.clipboard.writeText) {
    navigator.clipboard.writeText(text).then(done).catch(() => {
      // 兼容回退
      const ta = document.createElement('textarea')
      ta.value = text
      document.body.appendChild(ta); ta.select()
      try { document.execCommand('copy') } catch (_) {}
      document.body.removeChild(ta)
      done()
    })
  }
}
</script>

<style scoped>
.md-content {
  font-size: var(--fs-base);
  line-height: var(--lh-relaxed);
  color: var(--color-text);
  word-wrap: break-word;
  overflow-wrap: break-word;
}

.md-content :deep(p) {
  margin: 0 0 var(--sp-3);
}
.md-content :deep(p:last-child) { margin-bottom: 0; }

.md-content :deep(h1),
.md-content :deep(h2),
.md-content :deep(h3),
.md-content :deep(h4),
.md-content :deep(h5),
.md-content :deep(h6) {
  margin: var(--sp-5) 0 var(--sp-2);
  font-weight: var(--fw-semibold);
  line-height: var(--lh-snug);
  color: var(--color-text);
}
.md-content :deep(h1) { font-size: var(--fs-xl); }
.md-content :deep(h2) { font-size: var(--fs-lg); }
.md-content :deep(h3) { font-size: var(--fs-md); }
.md-content :deep(h4),
.md-content :deep(h5),
.md-content :deep(h6) { font-size: var(--fs-base); }

.md-content :deep(ul),
.md-content :deep(ol) {
  margin: 0 0 var(--sp-3);
  padding-left: var(--sp-6);
}
.md-content :deep(li) {
  margin-bottom: var(--sp-1);
}
.md-content :deep(li > p) { margin: 0; }

.md-content :deep(strong) {
  font-weight: var(--fw-semibold);
  color: var(--color-text);
}
.md-content :deep(em) {
  font-style: italic;
}

.md-content :deep(a) {
  color: var(--color-primary);
  text-decoration: underline;
  text-underline-offset: 2px;
  transition: color var(--dur-fast) var(--ease-out);
}
.md-content :deep(a:hover) {
  color: var(--color-primary-hover);
}

.md-content :deep(blockquote) {
  margin: var(--sp-3) 0;
  padding: var(--sp-2) var(--sp-4);
  border-left: 3px solid var(--color-border-strong);
  color: var(--color-text-secondary);
  background: var(--color-surface-2);
  border-radius: var(--rd-xs);
}

/* 行内代码 */
.md-content :deep(code) {
  padding: 2px 6px;
  font-size: 0.92em;
  font-family: 'SFMono-Regular', 'Menlo', 'Consolas', 'Liberation Mono', monospace;
  background: var(--color-surface-2);
  color: #d14;
  border-radius: var(--rd-xs);
}

/* 代码块容器 */
.md-content :deep(.md-code-wrap) {
  margin: var(--sp-3) 0;
  border: 1px solid var(--color-border);
  border-radius: var(--rd-md);
  overflow: hidden;
  background: var(--color-surface);
}
.md-content :deep(.md-code-head) {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--sp-2) var(--sp-3);
  background: var(--color-surface-2);
  border-bottom: 1px solid var(--color-border);
  font-size: var(--fs-xs);
}
.md-content :deep(.md-code-lang) {
  color: var(--color-text-secondary);
  text-transform: lowercase;
  font-weight: var(--fw-medium);
  letter-spacing: 0.02em;
}
.md-content :deep(.md-code-copy) {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 8px;
  border-radius: var(--rd-xs);
  color: var(--color-text-secondary);
  font-size: var(--fs-xs);
  font-weight: var(--fw-medium);
  transition: all var(--dur-fast) var(--ease-out);
}
.md-content :deep(.md-code-copy:hover) {
  background: var(--color-surface-3);
  color: var(--color-text);
}
.md-content :deep(pre.md-code) {
  margin: 0;
  padding: var(--sp-4);
  overflow-x: auto;
  font-size: var(--fs-sm);
  line-height: var(--lh-normal);
  background: var(--color-surface);
}
.md-content :deep(pre.md-code code) {
  padding: 0;
  background: transparent;
  color: var(--color-text);
  font-family: 'SFMono-Regular', 'Menlo', 'Consolas', 'Liberation Mono', monospace;
}

/* 表格 */
.md-content :deep(table) {
  width: 100%;
  margin: var(--sp-3) 0;
  border-collapse: collapse;
  font-size: var(--fs-sm);
}
.md-content :deep(thead) {
  background: var(--color-surface-2);
}
.md-content :deep(th),
.md-content :deep(td) {
  padding: var(--sp-2) var(--sp-3);
  border: 1px solid var(--color-border);
  text-align: left;
}
.md-content :deep(th) {
  font-weight: var(--fw-semibold);
  color: var(--color-text);
}

.md-content :deep(hr) {
  margin: var(--sp-5) 0;
  border: none;
  border-top: 1px solid var(--color-border);
}

.md-content :deep(img) {
  max-width: 100%;
  height: auto;
  border-radius: var(--rd-sm);
}
</style>
