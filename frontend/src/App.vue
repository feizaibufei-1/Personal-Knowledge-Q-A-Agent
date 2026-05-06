<template>
  <div class="app" :class="{ 'dark-mode': isDarkMode }">
    <div class="sidebar">
      <div class="logo">
        <div class="logo-icon">🧠</div>
        <h1>知识库助手</h1>
        <p>AI驱动的智能问答</p>
      </div>
      
      <div class="sidebar-section">
        <button class="new-chat-btn" @click="startNewChat">
          <span class="btn-icon">✨</span>
          新建对话
        </button>
      </div>

      <div class="sidebar-section">
        <div class="section-title">对话历史</div>
        <div class="conversation-list">
          <div 
            v-for="conv in conversations" 
            :key="conv.id"
            :class="['conversation-item', { active: currentConversationId === conv.id }]"
            @click="loadConversation(conv.id)"
          >
            <span class="conv-icon">💬</span>
            <span class="conv-title">{{ conv.title || '新对话' }}</span>
            <button class="delete-conv" @click.stop="deleteConversation(conv.id)">×</button>
          </div>
          <div v-if="conversations.length === 0" class="empty-history">
            暂无对话记录
          </div>
        </div>
      </div>

      <div class="sidebar-section">
        <div class="section-title">导航</div>
        <nav>
          <button 
            :class="['nav-btn', { active: currentView === 'chat' }]" 
            @click="currentView = 'chat'"
          >
            <span class="nav-icon">💬</span>
            智能问答
          </button>
          <button 
            :class="['nav-btn', { active: currentView === 'docs' }]" 
            @click="currentView = 'docs'"
          >
            <span class="nav-icon">📚</span>
            文档管理
          </button>
        </nav>
      </div>

      <div class="sidebar-footer">
        <button class="theme-toggle" @click="isDarkMode = !isDarkMode">
          {{ isDarkMode ? '☀️ 浅色模式' : '🌙 深色模式' }}
        </button>
        <p class="version">v1.0.0 · RAG Agent</p>
      </div>
    </div>

    <div class="main-content">
      <ChatInterface 
        v-if="currentView === 'chat'" 
        ref="chatInterface"
        :conversationId="currentConversationId"
        @new-conversation="handleNewConversation"
        @conversation-updated="loadConversations"
      />
      <DocumentManager 
        v-else-if="currentView === 'docs'"
        @documents-changed="loadConversations"
      />
    </div>
  </div>
</template>

<script>
import ChatInterface from './components/ChatInterface.vue'
import DocumentManager from './components/DocumentManager.vue'
import { chatApi } from './api'

export default {
  name: 'App',
  components: {
    ChatInterface,
    DocumentManager
  },
  data() {
    return {
      currentView: 'chat',
      isDarkMode: false,
      currentConversationId: null,
      conversations: []
    }
  },
  mounted() {
    this.loadConversations()
    const savedTheme = localStorage.getItem('darkMode')
    if (savedTheme) {
      this.isDarkMode = savedTheme === 'true'
    }
  },
  watch: {
    isDarkMode(val) {
      localStorage.setItem('darkMode', val)
    }
  },
  methods: {
    async loadConversations() {
      try {
        const res = await chatApi.getConversations()
        this.conversations = res.data || []
      } catch (e) {
        console.error('加载对话列表失败:', e)
      }
    },
    startNewChat() {
      this.currentConversationId = null
      this.currentView = 'chat'
      if (this.$refs.chatInterface) {
        this.$refs.chatInterface.resetChat()
      }
    },
    loadConversation(id) {
      this.currentConversationId = id
      this.currentView = 'chat'
      if (this.$refs.chatInterface) {
        this.$refs.chatInterface.loadConversation(id)
      }
    },
    handleNewConversation(conv) {
      this.currentConversationId = conv.id
      this.loadConversations()
    },
    async deleteConversation(id) {
      try {
        await chatApi.deleteConversation(id)
        if (this.currentConversationId === id) {
          this.currentConversationId = null
        }
        await this.loadConversations()
      } catch (e) {
        console.error('删除对话失败:', e)
      }
    }
  }
}
</script>

<style>
@import url('https://fonts.googleapis.com/css2?family=Inter:wght@300;400;500;600;700&display=swap');

:root {
  --primary: #6366f1;
  --primary-light: #818cf8;
  --primary-dark: #4f46e5;
  --bg-primary: #ffffff;
  --bg-secondary: #f8fafc;
  --bg-tertiary: #f1f5f9;
  --text-primary: #0f172a;
  --text-secondary: #475569;
  --text-tertiary: #94a3b8;
  --border: #e2e8f0;
  --shadow-sm: 0 1px 2px rgba(0,0,0,0.05);
  --shadow-md: 0 4px 6px -1px rgba(0,0,0,0.1);
  --shadow-lg: 0 10px 15px -3px rgba(0,0,0,0.1);
  --radius-sm: 6px;
  --radius-md: 10px;
  --radius-lg: 16px;
  --sidebar-width: 280px;
}

.dark-mode {
  --bg-primary: #0f172a;
  --bg-secondary: #1e293b;
  --bg-tertiary: #334155;
  --text-primary: #f1f5f9;
  --text-secondary: #cbd5e1;
  --text-tertiary: #64748b;
  --border: #334155;
  --shadow-sm: 0 1px 2px rgba(0,0,0,0.2);
  --shadow-md: 0 4px 6px -1px rgba(0,0,0,0.3);
  --shadow-lg: 0 10px 15px -3px rgba(0,0,0,0.4);
}

* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  font-family: 'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif;
  background: var(--bg-secondary);
  color: var(--text-primary);
  height: 100vh;
  overflow: hidden;
}

#app {
  height: 100vh;
}

.app {
  display: flex;
  height: 100vh;
  transition: all 0.3s ease;
}

.sidebar {
  width: var(--sidebar-width);
  background: var(--bg-primary);
  border-right: 1px solid var(--border);
  display: flex;
  flex-direction: column;
  padding: 20px 16px;
  overflow-y: auto;
}

.logo {
  text-align: center;
  padding: 20px 0;
  margin-bottom: 20px;
}

.logo-icon {
  font-size: 40px;
  margin-bottom: 12px;
}

.logo h1 {
  font-size: 20px;
  font-weight: 700;
  color: var(--text-primary);
  margin-bottom: 4px;
}

.logo p {
  font-size: 12px;
  color: var(--text-tertiary);
}

.sidebar-section {
  margin-bottom: 24px;
}

.section-title {
  font-size: 11px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.5px;
  color: var(--text-tertiary);
  padding: 0 12px;
  margin-bottom: 8px;
}

.new-chat-btn {
  width: 100%;
  padding: 12px 16px;
  background: linear-gradient(135deg, var(--primary) 0%, var(--primary-dark) 100%);
  color: white;
  border: none;
  border-radius: var(--radius-md);
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  transition: all 0.2s ease;
  box-shadow: var(--shadow-md);
}

.new-chat-btn:hover {
  transform: translateY(-1px);
  box-shadow: var(--shadow-lg);
}

.btn-icon {
  font-size: 16px;
}

.conversation-list {
  max-height: 300px;
  overflow-y: auto;
}

.conversation-item {
  display: flex;
  align-items: center;
  padding: 10px 12px;
  margin-bottom: 4px;
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: all 0.2s ease;
  gap: 10px;
}

.conversation-item:hover {
  background: var(--bg-tertiary);
}

.conversation-item.active {
  background: var(--primary);
  color: white;
}

.conv-icon {
  font-size: 16px;
  flex-shrink: 0;
}

.conv-title {
  flex: 1;
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.delete-conv {
  opacity: 0;
  background: none;
  border: none;
  color: inherit;
  cursor: pointer;
  font-size: 18px;
  padding: 0 4px;
  transition: opacity 0.2s;
}

.conversation-item:hover .delete-conv {
  opacity: 0.7;
}

.delete-conv:hover {
  opacity: 1 !important;
}

.empty-history {
  text-align: center;
  padding: 20px;
  color: var(--text-tertiary);
  font-size: 13px;
}

nav {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.nav-btn {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px;
  background: transparent;
  color: var(--text-secondary);
  border: none;
  border-radius: var(--radius-sm);
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
  transition: all 0.2s ease;
}

.nav-btn:hover {
  background: var(--bg-tertiary);
  color: var(--text-primary);
}

.nav-btn.active {
  background: var(--bg-tertiary);
  color: var(--primary);
}

.nav-icon {
  font-size: 18px;
}

.sidebar-footer {
  margin-top: auto;
  padding-top: 20px;
  border-top: 1px solid var(--border);
  text-align: center;
}

.theme-toggle {
  width: 100%;
  padding: 10px;
  background: var(--bg-tertiary);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  cursor: pointer;
  font-size: 13px;
  color: var(--text-secondary);
  transition: all 0.2s;
  margin-bottom: 12px;
}

.theme-toggle:hover {
  background: var(--bg-secondary);
  border-color: var(--primary);
}

.version {
  font-size: 11px;
  color: var(--text-tertiary);
}

.main-content {
  flex: 1;
  padding: 20px;
  overflow: hidden;
  background: var(--bg-secondary);
}

::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}

::-webkit-scrollbar-track {
  background: transparent;
}

::-webkit-scrollbar-thumb {
  background: var(--text-tertiary);
  border-radius: 3px;
}

::-webkit-scrollbar-thumb:hover {
  background: var(--text-secondary);
}
</style>
