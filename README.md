# 个人学习智能问答 Agent

基于本地文档的个人学习智能问答系统，支持Markdown、PDF、Word文档的上传和智能问答。

## 功能特性

- **多格式文档支持**: Markdown、PDF、Word、TXT
- **智能文本分块**: 自动将文档分割为语义完整的片段
- **向量化存储**: 使用Chroma向量数据库存储文档embedding
- **RAG问答**: 基于检索增强生成技术，提供准确回答
- **多轮对话**: 支持上下文理解的连续问答
- **来源标注**: 回答时标注信息来源文档

## 技术栈

- **后端**: Java 17 + Spring Boot 3.2
- **前端**: Vue.js 3 + Vite
- **AI模型**: 智谱AI (GLM-4)
- **向量数据库**: Chroma
- **文档解析**: Apache PDFBox, Apache POI, CommonMark

## 前置要求

1. **Java 17+**
2. **Maven 3.8+**
3. **Node.js 18+** (前端)
4. **Chroma向量数据库**

### 安装Chroma

```bash
# 使用pip安装
pip install chromadb

# 启动Chroma服务
chroma run --path /data/chroma
```

## 快速开始

### 1. 配置API Key

编辑 `src/main/resources/application.yml`:

```yaml
zhipu:
  api-key: your-zhipu-api-key-here
```

### 2. 构建项目

```bash
mvn clean package
```

### 3. 启动后端

```bash
java -jar target/knowledge-agent-1.0.0.jar
```

后端将在 `http://localhost:8080` 启动。

### 4. 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端将在 `http://localhost:5173` 启动，打开浏览器访问即可使用。

## API使用指南

### 上传文档

```bash
curl -X POST http://localhost:8080/api/documents/upload \
  -F "file=@/path/to/your/document.pdf"
```

### 查看文档列表

```bash
curl http://localhost:8080/api/documents
```

### 智能问答

```bash
curl -X POST http://localhost:8080/api/chat \
  -H "Content-Type: application/json" \
  -d '{"question": "什么是机器学习?"}'
```

### 带上下文的多轮对话

```bash
# 第一轮对话
curl -X POST http://localhost:8080/api/chat \
  -H "Content-Type: application/json" \
  -d '{"question": "什么是机器学习?"}'

# 返回的conversationId用于后续对话
curl -X POST http://localhost:8080/api/chat \
  -H "Content-Type: application/json" \
  -d '{"question": "它的主要算法有哪些?", "conversationId": "返回的conversationId"}'
```

### 查看对话历史

```bash
curl http://localhost:8080/api/chat/conversations
```

### 删除文档

```bash
curl -X DELETE http://localhost:8080/api/documents/{documentId}
```

## 配置说明

| 配置项 | 说明 | 默认值 |
|--------|------|--------|
| `zhipu.api-key` | 智谱AI API Key | - |
| `zhipu.model` | 对话模型 | glm-4 |
| `zhipu.embedding-model` | Embedding模型 | embedding-3 |
| `chroma.host` | Chroma服务地址 | localhost |
| `chroma.port` | Chroma服务端口 | 8000 |
| `document.chunk-size` | 文本分块大小 | 500 |
| `document.chunk-overlap` | 分块重叠长度 | 50 |

## 项目结构

```
Personal-Knowledge-Agent/
├── src/main/java/com/personal/knowledge/   # 后端
│   ├── KnowledgeAgentApplication.java
│   ├── config/
│   ├── controller/
│   ├── service/
│   ├── model/
│   └── dto/
├── frontend/                               # 前端Vue项目
│   └── src/
│       ├── api/index.js                    # API服务
│       ├── components/
│       │   ├── ChatInterface.vue           # 聊天界面
│       │   └── DocumentManager.vue         # 文档管理
│       └── App.vue                         # 主布局
└── README.md
```

## 常见问题

### Q: Chroma连接失败怎么办?

确保Chroma服务已启动，默认端口为8000。可以使用以下命令检查:

```bash
curl http://localhost:8000/api/v1/heartbeat
```

### Q: 如何更换AI模型?

在 `application.yml` 中修改 `zhipu.model` 配置项，支持智谱AI的所有对话模型。

### Q: 文档上传大小限制?

默认限制为50MB，可在 `application.yml` 中修改 `spring.servlet.multipart.max-file-size` 配置。
