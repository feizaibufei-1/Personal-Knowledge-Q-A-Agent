<template>
  <div class="docs-container">
    <div class="docs-header">
      <div class="header-left">
        <h2>📚 文档管理</h2>
        <span class="doc-count">{{ documents.length }} 个文档</span>
      </div>
    </div>

    <div class="upload-section">
      <div 
        class="upload-zone"
        :class="{ 'drag-over': isDragOver, 'uploading': uploading }"
        @dragover.prevent="isDragOver = true"
        @dragleave="isDragOver = false"
        @drop.prevent="handleDrop"
        @click="$refs.fileInput.click()"
      >
        <input 
          type="file" 
          ref="fileInput" 
          @change="handleFileSelect" 
          accept=".md,.markdown,.pdf,.docx,.doc,.txt"
          style="display: none"
        />
        <div v-if="uploading" class="upload-progress">
          <div class="progress-bar">
            <div class="progress-fill" :style="{ width: uploadProgress + '%' }"></div>
          </div>
          <span class="progress-text">上传中... {{ uploadProgress }}%</span>
        </div>
        <div v-else class="upload-content">
          <div class="upload-icon">📤</div>
          <p class="upload-text">
            {{ isDragOver ? '释放文件以上传' : '点击或拖拽文件到此处上传' }}
          </p>
          <p class="upload-hint">支持 Markdown、PDF、Word、TXT 格式</p>
        </div>
      </div>
    </div>

    <div v-if="message" :class="['toast', messageType]">
      <span class="toast-icon">{{ messageType === 'success' ? '✅' : '❌' }}</span>
      {{ message }}
    </div>

    <div class="docs-list">
      <div class="list-header">
        <h3>已上传文档</h3>
        <div class="list-filters">
          <button 
            v-for="type in ['全部', 'pdf', 'md', 'docx', 'txt']" 
            :key="type"
            :class="['filter-btn', { active: filterType === type }]"
            @click="filterType = type"
          >
            {{ type === '全部' ? '📁' : getFileIcon(type) }} {{ type }}
          </button>
        </div>
      </div>

      <div v-if="filteredDocuments.length === 0" class="empty-state">
        <div class="empty-icon">📭</div>
        <h3>暂无文档</h3>
        <p>上传你的学习资料，开始构建个人知识库</p>
      </div>

      <div class="documents-grid">
        <div 
          v-for="doc in filteredDocuments" 
          :key="doc.id" 
          class="doc-card"
        >
          <div class="doc-card-header">
            <span class="doc-type-icon">{{ getFileIcon(doc.fileType) }}</span>
            <button class="doc-delete" @click="deleteDocument(doc.id, doc.fileName)" title="删除">
              🗑️
            </button>
          </div>
          <div class="doc-card-body">
            <h4 class="doc-name" :title="doc.fileName">{{ doc.fileName }}</h4>
            <div class="doc-meta">
              <span class="meta-item">
                <span class="meta-icon">📊</span>
                {{ formatSize(doc.fileSize) }}
              </span>
              <span class="meta-item">
                <span class="meta-icon">✂️</span>
                {{ doc.chunkCount }} 个分块
              </span>
            </div>
          </div>
          <div class="doc-card-footer">
            <span class="doc-time">{{ formatDate(doc.uploadTime) }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { documentApi } from '../api'

export default {
  name: 'DocumentManager',
  emits: ['documents-changed'],
  data() {
    return {
      documents: [],
      uploading: false,
      uploadProgress: 0,
      message: '',
      messageType: 'info',
      isDragOver: false,
      filterType: '全部'
    }
  },
  computed: {
    filteredDocuments() {
      if (this.filterType === '全部') return this.documents
      return this.documents.filter(d => d.fileType === this.filterType)
    }
  },
  mounted() {
    this.loadDocuments()
  },
  methods: {
    async loadDocuments() {
      try {
        const res = await documentApi.list()
        this.documents = res.data || []
      } catch (e) {
        this.showToast('加载文档列表失败', 'error')
      }
    },
    handleDrop(e) {
      this.isDragOver = false
      const files = e.dataTransfer.files
      if (files.length > 0) {
        this.uploadFile(files[0])
      }
    },
    handleFileSelect(e) {
      const file = e.target.files[0]
      if (file) {
        this.uploadFile(file)
      }
    },
    async uploadFile(file) {
      const allowedTypes = ['md', 'markdown', 'pdf', 'docx', 'doc', 'txt']
      const ext = file.name.split('.').pop().toLowerCase()
      
      if (!allowedTypes.includes(ext)) {
        this.showToast('不支持的文件格式', 'error')
        return
      }

      this.uploading = true
      this.uploadProgress = 0

      const progressInterval = setInterval(() => {
        if (this.uploadProgress < 90) {
          this.uploadProgress += Math.random() * 20
        }
      }, 200)

      try {
        await documentApi.upload(file)
        this.uploadProgress = 100
        this.showToast('文档上传成功！', 'success')
        await this.loadDocuments()
        this.$emit('documents-changed')
      } catch (e) {
        this.showToast('上传失败: ' + (e.response?.data?.error || e.message), 'error')
      } finally {
        clearInterval(progressInterval)
        setTimeout(() => {
          this.uploading = false
          this.uploadProgress = 0
        }, 500)
        this.$refs.fileInput.value = ''
      }
    },
    async deleteDocument(id, name) {
      if (!confirm(`确定删除文档 "${name}"？`)) return
      try {
        await documentApi.delete(id)
        this.showToast('文档已删除', 'success')
        await this.loadDocuments()
        this.$emit('documents-changed')
      } catch (e) {
        this.showToast('删除失败', 'error')
      }
    },
    showToast(msg, type) {
      this.message = msg
      this.messageType = type
      setTimeout(() => { this.message = '' }, 3000)
    },
    getFileIcon(type) {
      const icons = {
        pdf: '📕',
        md: '📝',
        markdown: '📝',
        docx: '📘',
        doc: '📘',
        txt: '📄'
      }
      return icons[type] || '📄'
    },
    formatSize(bytes) {
      if (!bytes) return '0B'
      if (bytes < 1024) return bytes + 'B'
      if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + 'KB'
      return (bytes / (1024 * 1024)).toFixed(1) + 'MB'
    },
    formatDate(date) {
      if (!date) return ''
      const d = new Date(date)
      const now = new Date()
      const diff = now - d
      
      if (diff < 60000) return '刚刚'
      if (diff < 3600000) return Math.floor(diff / 60000) + ' 分钟前'
      if (diff < 86400000) return Math.floor(diff / 3600000) + ' 小时前'
      if (diff < 604800000) return Math.floor(diff / 86400000) + ' 天前'
      
      return d.toLocaleDateString('zh-CN')
    }
  }
}
</script>

<style scoped>
.docs-container {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: var(--bg-primary);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-lg);
  overflow: hidden;
}

.docs-header {
  padding: 20px 24px;
  border-bottom: 1px solid var(--border);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.docs-header h2 {
  font-size: 20px;
  font-weight: 700;
  color: var(--text-primary);
}

.doc-count {
  font-size: 12px;
  color: var(--text-tertiary);
  background: var(--bg-tertiary);
  padding: 4px 10px;
  border-radius: 12px;
}

.upload-section {
  padding: 24px;
}

.upload-zone {
  border: 2px dashed var(--border);
  border-radius: var(--radius-lg);
  padding: 40px;
  text-align: center;
  cursor: pointer;
  transition: all 0.3s ease;
  background: var(--bg-secondary);
}

.upload-zone:hover {
  border-color: var(--primary);
  background: var(--bg-tertiary);
}

.upload-zone.drag-over {
  border-color: var(--primary);
  background: rgba(99, 102, 241, 0.1);
  transform: scale(1.02);
}

.upload-zone.uploading {
  border-color: var(--primary);
  cursor: default;
}

.upload-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
}

.upload-icon {
  font-size: 48px;
  margin-bottom: 8px;
}

.upload-text {
  font-size: 16px;
  font-weight: 500;
  color: var(--text-primary);
}

.upload-hint {
  font-size: 13px;
  color: var(--text-tertiary);
}

.upload-progress {
  width: 100%;
  max-width: 300px;
  margin: 0 auto;
}

.progress-bar {
  height: 8px;
  background: var(--bg-tertiary);
  border-radius: 4px;
  overflow: hidden;
  margin-bottom: 12px;
}

.progress-fill {
  height: 100%;
  background: linear-gradient(90deg, var(--primary) 0%, var(--primary-light) 100%);
  border-radius: 4px;
  transition: width 0.3s ease;
}

.progress-text {
  font-size: 14px;
  color: var(--primary);
  font-weight: 500;
}

.toast {
  position: fixed;
  top: 24px;
  right: 24px;
  padding: 14px 20px;
  border-radius: var(--radius-md);
  font-size: 14px;
  font-weight: 500;
  display: flex;
  align-items: center;
  gap: 10px;
  z-index: 1000;
  animation: slideIn 0.3s ease;
  box-shadow: var(--shadow-lg);
}

@keyframes slideIn {
  from { transform: translateX(100%); opacity: 0; }
  to { transform: translateX(0); opacity: 1; }
}

.toast.success {
  background: #ecfdf5;
  color: #065f46;
  border: 1px solid #a7f3d0;
}

.toast.error {
  background: #fef2f2;
  color: #991b1b;
  border: 1px solid #fecaca;
}

.toast-icon {
  font-size: 18px;
}

.docs-list {
  flex: 1;
  padding: 0 24px 24px;
  overflow-y: auto;
}

.list-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.list-header h3 {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}

.list-filters {
  display: flex;
  gap: 8px;
}

.filter-btn {
  padding: 6px 14px;
  background: var(--bg-tertiary);
  border: 1px solid var(--border);
  border-radius: 16px;
  cursor: pointer;
  font-size: 12px;
  color: var(--text-secondary);
  transition: all 0.2s;
}

.filter-btn:hover {
  background: var(--bg-secondary);
  border-color: var(--primary);
}

.filter-btn.active {
  background: var(--primary);
  color: white;
  border-color: var(--primary);
}

.empty-state {
  text-align: center;
  padding: 60px 20px;
  color: var(--text-secondary);
}

.empty-icon {
  font-size: 64px;
  margin-bottom: 16px;
}

.empty-state h3 {
  font-size: 18px;
  margin-bottom: 8px;
  color: var(--text-primary);
}

.empty-state p {
  font-size: 14px;
  color: var(--text-tertiary);
}

.documents-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 16px;
}

.doc-card {
  background: var(--bg-primary);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  overflow: hidden;
  transition: all 0.2s ease;
}

.doc-card:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
  border-color: var(--primary-light);
}

.doc-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 16px 0;
}

.doc-type-icon {
  font-size: 32px;
}

.doc-delete {
  background: none;
  border: none;
  cursor: pointer;
  font-size: 18px;
  opacity: 0;
  transition: opacity 0.2s;
  padding: 4px;
}

.doc-card:hover .doc-delete {
  opacity: 0.7;
}

.doc-delete:hover {
  opacity: 1 !important;
}

.doc-card-body {
  padding: 12px 16px;
}

.doc-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.doc-meta {
  display: flex;
  gap: 16px;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: var(--text-tertiary);
}

.meta-icon {
  font-size: 14px;
}

.doc-card-footer {
  padding: 12px 16px;
  border-top: 1px solid var(--border);
}

.doc-time {
  font-size: 11px;
  color: var(--text-tertiary);
}
</style>
