import axios from 'axios'

const api = axios.create({
  baseURL: 'http://localhost:8080/api',
  timeout: 300000
})

api.interceptors.response.use(
  response => response,
  error => {
    console.error('API Error:', error)
    return Promise.reject(error)
  }
)

export const documentApi = {
  upload(file) {
    const formData = new FormData()
    formData.append('file', file)
    return api.post('/documents/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
      onUploadProgress: (e) => {
        if (e.total) {
          const percent = Math.round((e.loaded * 100) / e.total)
          console.log(`Upload progress: ${percent}%`)
        }
      }
    })
  },
  list() {
    return api.get('/documents')
  },
  delete(id) {
    return api.delete(`/documents/${id}`)
  }
}

export const chatApi = {
  send(question, conversationId, documentId) {
    return api.post('/chat', { question, conversationId, documentId })
  },
  getConversations() {
    return api.get('/chat/conversations')
  },
  getConversation(id) {
    return api.get(`/chat/conversations/${id}`)
  },
  deleteConversation(id) {
    return api.delete(`/chat/conversations/${id}`)
  }
}

export default api
