# Python 编程基础笔记

## 1. 变量和数据类型

### 基本数据类型
- **整数 (int)**: 如 `42`, `-10`, `0`
- **浮点数 (float)**: 如 `3.14`, `-0.5`
- **字符串 (str)**: 如 `"Hello"`, `'World'`
- **布尔值 (bool)**: `True` 或 `False`
- **空值 (None)**: 表示"没有值"

### 变量命名规则
1. 只能包含字母、数字和下划线
2. 不能以数字开头
3. 区分大小写
4. 不能使用Python关键字

```python
# 正确的命名
user_name = "Alice"
_count = 100
myVar = 3.14

# 错误的命名
# 2name = "Bob"  # 不能以数字开头
# my-var = 10    # 不能包含连字符
```

## 2. 控制流程

### 条件语句
```python
score = 85

if score >= 90:
    grade = "A"
elif score >= 80:
    grade = "B"
elif score >= 70:
    grade = "C"
else:
    grade = "D"
```

### 循环语句
```python
# for循环
for i in range(5):
    print(i)  # 输出 0, 1, 2, 3, 4

# while循环
count = 0
while count < 3:
    print(count)
    count += 1
```

## 3. 函数定义

```python
def greet(name, greeting="Hello"):
    """打招呼函数"""
    return f"{greeting}, {name}!"

# 调用函数
message = greet("Alice")  # "Hello, Alice!"
message = greet("Bob", "Hi")  # "Hi, Bob!"
```

## 4. 列表和字典

### 列表操作
```python
fruits = ["apple", "banana", "cherry"]

fruits.append("orange")  # 添加元素
fruits.remove("banana")  # 删除元素
first = fruits[0]        # 访问元素
length = len(fruits)     # 获取长度
```

### 字典操作
```python
student = {
    "name": "Alice",
    "age": 20,
    "grades": [85, 90, 78]
}

student["email"] = "alice@example.com"  # 添加键值对
name = student["name"]                  # 访问值
```

## 5. 文件操作

```python
# 读取文件
with open("file.txt", "r", encoding="utf-8") as f:
    content = f.read()

# 写入文件
with open("output.txt", "w", encoding="utf-8") as f:
    f.write("Hello, World!")
```

## 6. 异常处理

```python
try:
    result = 10 / 0
except ZeroDivisionError:
    print("不能除以零")
except Exception as e:
    print(f"发生错误: {e}")
finally:
    print("总是执行")
```

## 7. 列表推导式

```python
# 创建平方数列表
squares = [x**2 for x in range(10)]

# 带条件的列表推导式
even_squares = [x**2 for x in range(10) if x % 2 == 0]
```

## 8. 类和对象

```python
class Dog:
    def __init__(self, name, age):
        self.name = name
        self.age = age
    
    def bark(self):
        return f"{self.name} says Woof!"

# 创建对象
my_dog = Dog("Buddy", 3)
print(my_dog.bark())  # "Buddy says Woof!"
```

---

# 学习要点
1. Python语法简洁，适合初学者
2. 缩进非常重要，表示代码块
3. 动态类型语言，变量不需要声明类型
4. 丰富的标准库和第三方库
