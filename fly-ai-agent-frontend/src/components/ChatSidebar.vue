<template>
  <aside class="sidebar" :class="{ collapsed }" :aria-hidden="collapsed">
    <div class="sidebar-head">
      <button class="btn-new" @click="$emit('new-chat')" type="button">
        <Plus :size="16" />
        <span>新对话</span>
      </button>
      <button class="btn-icon" @click="$emit('toggle')" type="button" aria-label="收起侧边栏">
        <PanelLeftClose :size="18" />
      </button>
    </div>

    <div class="sidebar-body">
      <div class="list-title">最近对话</div>

      <div v-if="sessions.length === 0" class="empty">
        <MessageCircle :size="20" />
        <p>暂无对话记录</p>
      </div>

      <ul class="list" role="listbox">
        <li
          v-for="s in sessions"
          :key="s.id"
          :class="['list-item', { active: s.id === currentId }]"
          role="option"
          :aria-selected="s.id === currentId"
          tabindex="0"
          @click="$emit('switch', s.id)"
          @keydown.enter="$emit('switch', s.id)"
        >
          <MessageSquare :size="14" class="list-icon" />
          <span class="list-title-text">{{ s.title }}</span>
          <button
            class="btn-delete"
            type="button"
            aria-label="删除对话"
            @click.stop="confirmDelete(s.id)"
          >
            <Trash2 :size="14" />
          </button>
        </li>
      </ul>
    </div>

    <div class="sidebar-foot">
      <button class="user-chip" @click="$emit('home')" type="button">
        <div class="user-avatar">
          <Home :size="16" />
        </div>
        <div class="user-meta">
          <div class="user-name">返回首页</div>
          <div class="user-sub">应用中心</div>
        </div>
      </button>
    </div>
  </aside>
</template>

<script setup>
import { Plus, PanelLeftClose, MessageSquare, MessageCircle, Trash2, Home } from 'lucide-vue-next'

defineProps({
  sessions:  { type: Array,  required: true },
  currentId: { type: String, default: '' },
  collapsed: { type: Boolean, default: false }
})

const emit = defineEmits(['new-chat', 'toggle', 'switch', 'delete', 'home'])

const confirmDelete = (id) => {
  if (confirm('确定删除这个对话吗?')) emit('delete', id)
}
</script>

<style scoped>
.sidebar {
  width: var(--sidebar-w);
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: var(--color-surface-2);
  border-right: 1px solid var(--color-border);
  transition: width var(--dur-base) var(--ease-out);
  overflow: hidden;
}
.sidebar.collapsed {
  width: 0;
  border-right: none;
}

/* Head */
.sidebar-head {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  padding: var(--sp-3) var(--sp-3);
  border-bottom: 1px solid var(--color-border);
}
.btn-new {
  flex: 1;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: var(--sp-2);
  height: 40px;
  padding: 0 var(--sp-3);
  border-radius: var(--rd-sm);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  color: var(--color-text);
  font-size: var(--fs-sm);
  font-weight: var(--fw-medium);
  transition: all var(--dur-fast) var(--ease-out);
}
.btn-new:hover {
  background: var(--color-surface-3);
  border-color: var(--color-border-strong);
}
.btn-icon {
  width: 40px;
  height: 40px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--rd-sm);
  color: var(--color-text-secondary);
  transition: all var(--dur-fast) var(--ease-out);
}
.btn-icon:hover {
  background: var(--color-surface-3);
  color: var(--color-text);
}

/* Body */
.sidebar-body {
  flex: 1;
  overflow-y: auto;
  padding: var(--sp-3);
}
.list-title {
  font-size: var(--fs-xs);
  color: var(--color-text-tertiary);
  font-weight: var(--fw-semibold);
  letter-spacing: 0.04em;
  text-transform: uppercase;
  padding: 0 var(--sp-2) var(--sp-2);
}

.empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--sp-2);
  padding: var(--sp-8) var(--sp-2);
  color: var(--color-text-tertiary);
  font-size: var(--fs-xs);
}

.list {
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.list-item {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  padding: var(--sp-2) var(--sp-2);
  border-radius: var(--rd-sm);
  color: var(--color-text);
  font-size: var(--fs-sm);
  cursor: pointer;
  transition: background var(--dur-fast) var(--ease-out);
  outline: none;
}
.list-item:hover {
  background: var(--color-surface-3);
}
.list-item.active {
  background: var(--color-surface);
  box-shadow: var(--sh-xs);
}
.list-icon {
  flex-shrink: 0;
  color: var(--color-text-tertiary);
}
.list-title-text {
  flex: 1;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.btn-delete {
  width: 24px;
  height: 24px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--rd-xs);
  color: var(--color-text-tertiary);
  opacity: 0;
  transition: all var(--dur-fast) var(--ease-out);
}
.list-item:hover .btn-delete,
.list-item:focus-within .btn-delete {
  opacity: 1;
}
.btn-delete:hover {
  background: var(--color-surface-2);
  color: var(--color-error);
}

/* Foot */
.sidebar-foot {
  padding: var(--sp-3);
  border-top: 1px solid var(--color-border);
}
.user-chip {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  width: 100%;
  padding: var(--sp-2);
  border-radius: var(--rd-sm);
  transition: background var(--dur-fast) var(--ease-out);
}
.user-chip:hover {
  background: var(--color-surface-3);
}
.user-avatar {
  width: 32px;
  height: 32px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--rd-full);
  background: var(--gradient-brand);
  color: #fff;
  flex-shrink: 0;
}
.user-meta { text-align: left; line-height: 1.3; }
.user-name {
  font-size: var(--fs-sm);
  font-weight: var(--fw-medium);
  color: var(--color-text);
}
.user-sub {
  font-size: var(--fs-xs);
  color: var(--color-text-tertiary);
}
</style>
