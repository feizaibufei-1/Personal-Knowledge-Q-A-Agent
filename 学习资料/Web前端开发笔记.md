# Web前端开发笔记

## 1. HTML基础

### HTML文档结构
```html
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>页面标题</title>
</head>
<body>
    <h1>标题</h1>
    <p>段落</p>
</body>
</html>
```

### 常用标签
```html
<!-- 标题 -->
<h1>一级标题</h1>
<h2>二级标题</h2>

<!-- 文本 -->
<p>段落</p>
<span>行内元素</span>
<strong>粗体</strong>
<em>斜体</em>

<!-- 链接和图片 -->
<a href="https://example.com">链接</a>
<img src="image.jpg" alt="描述">

<!-- 列表 -->
<ul>
    <li>无序列表项</li>
</ul>
<ol>
    <li>有序列表项</li>
</ol>

<!-- 表格 -->
<table>
    <tr>
        <th>表头</th>
    </tr>
    <tr>
        <td>单元格</td>
    </tr>
</table>

<!-- 表单 -->
<form>
    <input type="text" placeholder="输入框">
    <select>
        <option>选项1</option>
    </select>
    <button type="submit">提交</button>
</form>
```

## 2. CSS基础

### 选择器
```css
/* 元素选择器 */
p { color: blue; }

/* 类选择器 */
.highlight { background: yellow; }

/* ID选择器 */
#header { height: 60px; }

/* 后代选择器 */
.container p { font-size: 16px; }

/* 伪类 */
a:hover { color: red; }
```

### 盒模型
```css
.box {
    width: 200px;
    height: 100px;
    padding: 20px;
    border: 1px solid #ccc;
    margin: 10px;
    box-sizing: border-box;  /* 宽度包含padding和border */
}
```

### Flex布局
```css
.container {
    display: flex;
    justify-content: center;    /* 水平居中 */
    align-items: center;        /* 垂直居中 */
    flex-direction: row;        /* 主轴方向 */
    gap: 10px;                  /* 间距 */
}

.item {
    flex: 1;                    /* 占据剩余空间 */
}
```

### Grid布局
```css
.grid {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    grid-gap: 20px;
}

.item {
    grid-column: span 2;  /* 占2列 */
}
```

## 3. JavaScript基础

### 变量声明
```javascript
var name = "Alice";    // 函数作用域
let age = 25;          // 块级作用域
const PI = 3.14;       // 常量
```

### 函数
```javascript
// 函数声明
function greet(name) {
    return `Hello, ${name}!`;
}

// 箭头函数
const add = (a, b) => a + b;

// 默认参数
function sayHello(name = "World") {
    console.log(`Hello, ${name}!`);
}
```

### 数组方法
```javascript
const numbers = [1, 2, 3, 4, 5];

// map: 映射
const doubled = numbers.map(n => n * 2);

// filter: 过滤
const evens = numbers.filter(n => n % 2 === 0);

// reduce: 归约
const sum = numbers.reduce((acc, n) => acc + n, 0);

// find: 查找
const found = numbers.find(n => n > 3);
```

### 对象解构
```javascript
const person = { name: "Alice", age: 25, city: "Beijing" };

const { name, age } = person;
console.log(name);  // "Alice"
```

### Promise和异步
```javascript
// Promise
const fetchData = () => {
    return new Promise((resolve, reject) => {
        setTimeout(() => resolve("数据"), 1000);
    });
};

// async/await
async function getData() {
    try {
        const data = await fetchData();
        console.log(data);
    } catch (error) {
        console.error(error);
    }
}
```

## 4. Vue.js基础

### 组件结构
```vue
<template>
    <div>
        <h1>{{ title }}</h1>
        <button @click="increment">点击 {{ count }}</button>
    </div>
</template>

<script>
export default {
    data() {
        return {
            title: 'Hello Vue',
            count: 0
        }
    },
    methods: {
        increment() {
            this.count++;
        }
    }
}
</script>

<style scoped>
h1 {
    color: #42b983;
}
</style>
```

### 常用指令
```vue
<!-- 数据绑定 -->
<p>{{ message }}</p>
<input v-model="message">

<!-- 条件渲染 -->
<div v-if="show">显示</div>
<div v-else>隐藏</div>

<!-- 列表渲染 -->
<ul>
    <li v-for="item in items" :key="item.id">
        {{ item.name }}
    </li>
</ul>

<!-- 事件处理 -->
<button @click="handleClick">点击</button>
<form @submit.prevent="handleSubmit">提交</form>
```

### 组件通信
```vue
<!-- 父传子：props -->
<ChildComponent :message="parentMessage" />

<!-- 子传父：emit -->
this.$emit('update', newValue);

<!-- 兄弟通信：EventBus或Vuex -->
```

## 5. CSS框架

### Tailwind CSS
```html
<div class="bg-blue-500 text-white p-4 rounded-lg shadow-md">
    <h1 class="text-2xl font-bold mb-2">标题</h1>
    <p class="text-gray-200">内容</p>
</div>
```

### Bootstrap
```html
<div class="container">
    <div class="row">
        <div class="col-md-6">
            <div class="card">
                <div class="card-body">
                    <h5 class="card-title">卡片标题</h5>
                    <p class="card-text">内容</p>
                </div>
            </div>
        </div>
    </div>
</div>
```

## 6. 响应式设计

```css
/* 移动优先 */
.container {
    width: 100%;
    padding: 10px;
}

/* 平板 */
@media (min-width: 768px) {
    .container {
        width: 750px;
        padding: 20px;
    }
}

/* 桌面 */
@media (min-width: 1024px) {
    .container {
        width: 1000px;
        padding: 30px;
    }
}
```

## 7. 性能优化

1. **减少HTTP请求**
2. **使用CDN**
3. **压缩代码**
4. **图片懒加载**
5. **使用缓存**
6. **代码分割**

---

# 学习路径
1. HTML/CSS基础 → 2周
2. JavaScript基础 → 4周
3. ES6+新特性 → 2周
4. Vue/React框架 → 4周
5. 构建工具 → 1周
6. 项目实战 → 持续
