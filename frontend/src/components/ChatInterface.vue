<template>
  <div class="chat-container">
    <div class="chat-header">
      <div class="header-left">
        <h2>{{ currentTitle }}</h2>
        <span class="message-count" v-if="messages.length > 0">{{ messages.length }} 条消息</span>
      </div>
      <div class="header-actions">
        <select class="doc-select" v-model="selectedDocumentId" @change="onDocumentChange">
          <option value="">📚 全部文档</option>
          <option v-for="doc in documents" :key="doc.id" :value="doc.id">
            {{ getFileIcon(doc.fileType) }} {{ doc.fileName }}
          </option>
        </select>
        <button class="action-btn" @click="clearChat" title="清空对话">
          🗑️
        </button>
      </div>
    </div>

    <div class="messages-area" ref="messagesContainer">
      <div v-if="messages.length === 0" class="welcome-screen">
        <div class="welcome-animation">
          <div class="floating-icons">
            <span>📝</span>
            <span>📚</span>
            <span>🤖</span>
          </div>
        </div>
        <h2>欢迎使用知识库助手</h2>
        <p>上传学习资料，然后向我提问吧！</p>
        
        <div class="quick-upload">
          <input 
            type="file" 
            ref="quickFileInput" 
            @change="handleQuickUpload" 
            accept=".md,.markdown,.pdf,.docx,.doc,.txt"
            style="display: none"
          />
          <button class="upload-chip" @click="$refs.quickFileInput.click()" :disabled="uploading">
            <span v-if="uploading">⏳ 上传中...</span>
            <span v-else>📤 上传文档</span>
          </button>
        </div>

        <div v-if="documents.length > 0" class="doc-hint">
          已上传 {{ documents.length }} 个文档，可在上方选择特定文档提问
        </div>

        <div class="suggestion-chips">
          <button 
            v-for="(suggestion, index) in suggestions" 
            :key="index"
            class="chip"
            @click="sendMessage(suggestion)"
          >
            {{ suggestion }}
          </button>
        </div>
      </div>

      <div 
        v-for="(msg, index) in messages" 
        :key="index" 
        :class="['message-wrapper', msg.role]"
      >
        <div class="message-avatar">
          {{ msg.role === 'user' ? '👤' : '🤖' }}
        </div>
        <div class="message-content">
          <div class="message-bubble">
            <div class="message-text" v-html="formatMessage(msg.content)"></div>
          </div>
          <div class="message-meta">
            <span class="message-time">{{ formatTime(msg.timestamp) }}</span>
            <button 
              v-if="msg.role === 'assistant'" 
              class="copy-btn" 
              @click="copyMessage(msg.content)"
              title="复制"
            >
              📋
            </button>
          </div>
        </div>
      </div>

      <div v-if="loading" class="message-wrapper assistant">
        <div class="message-avatar">🤖</div>
        <div class="message-content">
          <div class="message-bubble typing">
            <div class="typing-indicator">
              <span></span>
              <span></span>
              <span></span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div v-if="uploadMessage" :class="['upload-toast', uploadMessageType]">
      {{ uploadMessage }}
    </div>

    <div class="input-area">
      <div class="input-wrapper">
        <input 
          type="file" 
          ref="fileInput" 
          @change="handleFileUpload" 
          accept=".md,.markdown,.pdf,.docx,.doc,.txt"
          style="display: none"
        />
        <button 
          class="upload-btn" 
          @click="$refs.fileInput.click()"
          :disabled="uploading"
          title="上传文档"
        >
          <span v-if="uploading">⏳</span>
          <span v-else>📎</span>
        </button>
        <textarea 
          ref="inputField"
          v-model="inputText" 
          @keydown.enter.exact.prevent="sendMessage()"
          @input="autoResize"
          :placeholder="inputPlaceholder"
          rows="1"
          :disabled="loading"
        ></textarea>
        <button 
          class="send-btn" 
          @click="sendMessage()" 
          :disabled="!inputText.trim() || loading"
        >
          <span v-if="loading" class="loading-spinner"></span>
          <span v-else>发送</span>
        </button>
      </div>
      <div class="input-hint">
        <span v-if="selectedDocumentId">🎯 当前仅搜索: {{ selectedDocName }}</span>
        <span v-else>📎 上传文档 · Enter 发送问题</span>
      </div>
    </div>
  </div>
</template>

<script>
import { chatApi, documentApi } from '../api'

export default {
  name: 'ChatInterface',
  props: {
    conversationId: {
      type: String,
      default: null
    }
  },
  emits: ['new-conversation', 'conversation-updated'],
  data() {
    return {
      inputText: '',
      messages: [],
      loading: false,
      uploading: false,
      uploadMessage: '',
      uploadMessageType: 'success',
      currentSources: [],
      currentTitle: '新建对话',
      documents: [],
      selectedDocumentId: '',
      suggestions: [
        '帮我总结一下最近上传的文档',
        '这些知识点之间有什么联系？',
        '有哪些重要的概念需要重点复习？',
        '解释一下文档中的核心观点'
      ]
    }
  },
  computed: {
    selectedDocName() {
      const doc = this.documents.find(d => d.id === this.selectedDocumentId)
      return doc ? doc.fileName : ''
    },
    inputPlaceholder() {
      if (this.selectedDocumentId) {
        return `针对「${this.selectedDocName}」提问...`
      }
      return '输入你的问题... (Enter 发送)'
    }
  },
  mounted() {
    this.loadDocuments()
  },
  watch: {
    conversationId(newId) {
      if (newId) {
        this.loadConversation(newId)
      }
    }
  },
  methods: {
    async loadDocuments() {
      try {
        const res = await documentApi.list()
        this.documents = res.data || []
      } catch (e) {
        console.error('加载文档列表失败:', e)
      }
    },
    onDocumentChange() {
      this.messages = []
      this.currentSources = []
      this.currentTitle = this.selectedDocumentId 
        ? '关于「' + this.selectedDocName + '」的对话'
        : '新建对话'
    },
    async sendMessage(text) {
      const message = text || this.inputText.trim()
      if (!message || this.loading) return

      this.messages.push({
        role: 'user',
        content: message,
        timestamp: new Date()
      })
      this.inputText = ''
      this.resetTextareaHeight()
      this.loading = true
      this.currentSources = []

      this.$nextTick(() => this.scrollToBottom())

      try {
        const res = await chatApi.send(message, this.conversationId, this.selectedDocumentId || null)
        const data = res.data

        this.messages.push({
          role: 'assistant',
          content: data.answer,
          timestamp: new Date()
        })

        this.currentSources = data.sources || []

        if (!this.conversationId && data.conversationId) {
          this.$emit('new-conversation', {
            id: data.conversationId,
            title: this.selectedDocumentId 
              ? this.selectedDocName + ': ' + message.substring(0, 20)
              : message.substring(0, 30)
          })
        }

        this.$emit('conversation-updated')
        this.$nextTick(() => this.scrollToBottom())
      } catch (e) {
        this.messages.push({
          role: 'assistant',
          content: '抱歉，处理您的问题时出错了。请检查网络连接或稍后重试。',
          timestamp: new Date()
        })
      } finally {
        this.loading = false
      }
    },
    async handleQuickUpload(e) {
      const file = e.target.files[0]
      if (file) {
        await this.uploadFile(file)
      }
    },
    async handleFileUpload(e) {
      const file = e.target.files[0]
      if (file) {
        await this.uploadFile(file)
      }
    },
    async uploadFile(file) {
      this.uploading = true
      this.uploadMessage = ''
      
      try {
        await documentApi.upload(file)
        this.showUploadMessage('文档上传成功！现在可以提问了', 'success')
        await this.loadDocuments()
        this.$emit('conversation-updated')
      } catch (e) {
        this.showUploadMessage('上传失败: ' + (e.response?.data?.error || e.message), 'error')
      } finally {
        this.uploading = false
        if (this.$refs.fileInput) this.$refs.fileInput.value = ''
        if (this.$refs.quickFileInput) this.$refs.quickFileInput.value = ''
      }
    },
    showUploadMessage(msg, type) {
      this.uploadMessage = msg
      this.uploadMessageType = type
      setTimeout(() => { this.uploadMessage = '' }, 3000)
    },
    async loadConversation(id) {
      try {
        const res = await chatApi.getConversation(id)
        const conv = res.data
        this.messages = conv.messages || []
        this.currentTitle = conv.title || '对话'
        this.currentSources = []
        this.$nextTick(() => this.scrollToBottom())
      } catch (e) {
        console.error('加载对话失败:', e)
      }
    },
    resetChat() {
      this.messages = []
      this.currentSources = []
      this.currentTitle = '新建对话'
    },
    clearChat() {
      if (this.messages.length === 0) return
      if (confirm('确定清空当前对话？')) {
        this.resetChat()
      }
    },
    copyMessage(content) {
      navigator.clipboard.writeText(content).then(() => {
        alert('已复制到剪贴板')
      })
    },
    getFileIcon(type) {
      const icons = { pdf: '📕', md: '📝', markdown: '📝', docx: '📘', doc: '📘', txt: '📄' }
      return icons[type] || '📄'
    },
    formatMessage(text) {
      if (!text) return ''
      return text
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/\n/g, '<br>')
        .replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>')
        .replace(/`(.*?)`/g, '<code>$1</code>')
    },
    formatTime(timestamp) {
      if (!timestamp) return ''
      const date = new Date(timestamp)
      return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
    },
    scrollToBottom() {
      const container = this.$refs.messagesContainer
      if (container) {
        container.scrollTop = container.scrollHeight
      }
    },
    autoResize() {
      const textarea = this.$refs.inputField
      if (textarea) {
        textarea.style.height = 'auto'
        textarea.style.height = Math.min(textarea.scrollHeight, 150) + 'px'
      }
    },
    resetTextareaHeight() {
      const textarea = this.$refs.inputField
      if (textarea) {
        textarea.style.height = 'auto'
      }
    }
  }
}
</script>

<style scoped>
.chat-container {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: var(--bg-primary);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-lg);
  overflow: hidden;
  position: relative;
}

.chat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 24px;
  background: var(--bg-primary);
  border-bottom: 1px solid var(--border);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.header-left h2 {
  font-size: 18px;
  font-weight: 600;
  color: var(--text-primary);
}

.message-count {
  font-size: 12px;
  color: var(--text-tertiary);
  background: var(--bg-tertiary);
  padding: 2px 8px;
  border-radius: 10px;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.doc-select {
  padding: 8px 12px;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-tertiary);
  color: var(--text-primary);
  font-size: 13px;
  cursor: pointer;
  min-width: 180px;
  max-width: 250px;
}

.doc-select:focus {
  outline: none;
  border-color: var(--primary);
}

.action-btn {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--bg-tertiary);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  cursor: pointer;
  font-size: 16px;
  transition: all 0.2s;
}

.action-btn:hover {
  background: var(--bg-secondary);
  border-color: var(--primary);
}

.messages-area {
  flex: 1;
  overflow-y: auto;
  padding: 24px;
  scroll-behavior: smooth;
}

.welcome-screen {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  text-align: center;
  padding: 40px;
}

.welcome-animation {
  margin-bottom: 24px;
}

.floating-icons {
  display: flex;
  gap: 20px;
  font-size: 40px;
  animation: float 3s ease-in-out infinite;
}

.floating-icons span:nth-child(2) {
  animation-delay: 0.5s;
}

.floating-icons span:nth-child(3) {
  animation-delay: 1s;
}

@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-10px); }
}

.welcome-screen h2 {
  font-size: 28px;
  font-weight: 700;
  color: var(--text-primary);
  margin-bottom: 8px;
}

.welcome-screen p {
  font-size: 16px;
  color: var(--text-secondary);
  margin-bottom: 24px;
}

.quick-upload {
  margin-bottom: 16px;
}

.upload-chip {
  padding: 12px 24px;
  background: linear-gradient(135deg, var(--primary) 0%, var(--primary-dark) 100%);
  color: white;
  border: none;
  border-radius: 24px;
  cursor: pointer;
  font-size: 15px;
  font-weight: 500;
  transition: all 0.2s;
  box-shadow: var(--shadow-md);
}

.upload-chip:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: var(--shadow-lg);
}

.upload-chip:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}

.doc-hint {
  font-size: 13px;
  color: var(--text-tertiary);
  margin-bottom: 24px;
}

.suggestion-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  justify-content: center;
  max-width: 600px;
}

.chip {
  padding: 10px 18px;
  background: var(--bg-tertiary);
  border: 1px solid var(--border);
  border-radius: 20px;
  cursor: pointer;
  font-size: 14px;
  color: var(--text-secondary);
  transition: all 0.2s;
}

.chip:hover {
  background: var(--primary);
  color: white;
  border-color: var(--primary);
  transform: translateY(-2px);
}

.message-wrapper {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;
  max-width: 85%;
  animation: fadeIn 0.3s ease;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(10px); }
  to { opacity: 1; transform: translateY(0); }
}

.message-wrapper.user {
  margin-left: auto;
  flex-direction: row-reverse;
}

.message-avatar {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--bg-tertiary);
  border-radius: 50%;
  font-size: 18px;
  flex-shrink: 0;
}

.message-wrapper.user .message-avatar {
  background: linear-gradient(135deg, var(--primary) 0%, var(--primary-dark) 100%);
}

.message-content {
  display: flex;
  flex-direction: column;
}

.message-bubble {
  padding: 14px 18px;
  border-radius: var(--radius-lg);
  line-height: 1.6;
  font-size: 14px;
  word-break: break-word;
}

.message-wrapper.user .message-bubble {
  background: linear-gradient(135deg, var(--primary) 0%, var(--primary-dark) 100%);
  color: white;
  border-bottom-right-radius: 4px;
}

.message-wrapper.assistant .message-bubble {
  background: var(--bg-tertiary);
  color: var(--text-primary);
  border-bottom-left-radius: 4px;
}

.message-text :deep(code) {
  background: rgba(0,0,0,0.1);
  padding: 2px 6px;
  border-radius: 4px;
  font-family: 'Monaco', 'Consolas', monospace;
  font-size: 13px;
}

.message-text :deep(strong) {
  font-weight: 600;
}

.message-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 6px;
  padding: 0 4px;
}

.message-time {
  font-size: 11px;
  color: var(--text-tertiary);
}

.copy-btn {
  background: none;
  border: none;
  cursor: pointer;
  font-size: 14px;
  opacity: 0;
  transition: opacity 0.2s;
}

.message-wrapper:hover .copy-btn {
  opacity: 0.7;
}

.copy-btn:hover {
  opacity: 1 !important;
}

.typing {
  padding: 18px 24px;
}

.typing-indicator {
  display: flex;
  gap: 6px;
}

.typing-indicator span {
  width: 8px;
  height: 8px;
  background: var(--text-tertiary);
  border-radius: 50%;
  animation: typing 1.4s infinite both;
}

.typing-indicator span:nth-child(2) {
  animation-delay: 0.2s;
}

.typing-indicator span:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes typing {
  0%, 80%, 100% { transform: scale(0.6); opacity: 0.6; }
  40% { transform: scale(1); opacity: 1; }
}

.sources-bar {
  padding: 12px 24px;
  background: var(--bg-tertiary);
  border-top: 1px solid var(--border);
}

.sources-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  font-weight: 600;
  color: var(--text-secondary);
  margin-bottom: 8px;
}

.sources-icon {
  font-size: 14px;
}

.sources-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.source-tag {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  background: var(--bg-primary);
  border: 1px solid var(--border);
  border-radius: 16px;
  font-size: 12px;
}

.source-icon {
  font-size: 14px;
}

.source-name {
  color: var(--text-primary);
  max-width: 150px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.source-score {
  color: var(--primary);
  font-weight: 600;
}

.upload-toast {
  position: absolute;
  top: 80px;
  left: 50%;
  transform: translateX(-50%);
  padding: 12px 24px;
  border-radius: var(--radius-md);
  font-size: 14px;
  font-weight: 500;
  z-index: 100;
  animation: slideDown 0.3s ease;
  box-shadow: var(--shadow-lg);
}

@keyframes slideDown {
  from { transform: translateX(-50%) translateY(-20px); opacity: 0; }
  to { transform: translateX(-50%) translateY(0); opacity: 1; }
}

.upload-toast.success {
  background: #ecfdf5;
  color: #065f46;
  border: 1px solid #a7f3d0;
}

.upload-toast.error {
  background: #fef2f2;
  color: #991b1b;
  border: 1px solid #fecaca;
}

.input-area {
  padding: 16px 24px;
  background: var(--bg-primary);
  border-top: 1px solid var(--border);
}

.input-wrapper {
  display: flex;
  gap: 10px;
  align-items: flex-end;
}

.upload-btn {
  width: 46px;
  height: 46px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--bg-tertiary);
  border: 2px solid var(--border);
  border-radius: var(--radius-md);
  cursor: pointer;
  font-size: 20px;
  transition: all 0.2s;
  flex-shrink: 0;
}

.upload-btn:hover:not(:disabled) {
  background: var(--bg-secondary);
  border-color: var(--primary);
}

.upload-btn:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}

.input-wrapper textarea {
  flex: 1;
  padding: 12px 16px;
  background: var(--bg-tertiary);
  border: 2px solid transparent;
  border-radius: var(--radius-md);
  font-size: 14px;
  font-family: inherit;
  line-height: 1.5;
  resize: none;
  color: var(--text-primary);
  transition: all 0.2s;
}

.input-wrapper textarea:focus {
  outline: none;
  border-color: var(--primary);
  background: var(--bg-primary);
}

.input-wrapper textarea::placeholder {
  color: var(--text-tertiary);
}

.send-btn {
  padding: 12px 24px;
  background: linear-gradient(135deg, var(--primary) 0%, var(--primary-dark) 100%);
  color: white;
  border: none;
  border-radius: var(--radius-md);
  cursor: pointer;
  font-size: 14px;
  font-weight: 600;
  transition: all 0.2s;
  min-width: 80px;
  height: 46px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.send-btn:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: var(--shadow-md);
}

.send-btn:disabled {
  background: var(--text-tertiary);
  cursor: not-allowed;
}

.loading-spinner {
  width: 18px;
  height: 18px;
  border: 2px solid rgba(255,255,255,0.3);
  border-top-color: white;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.input-hint {
  text-align: center;
  font-size: 11px;
  color: var(--text-tertiary);
  margin-top: 8px;
}
</style>
