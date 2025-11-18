# AdMob 日志筛选指南

本文档说明如何在 Android Studio 的 Logcat 中筛选 AdMob 相关的日志，以便快速定位问题。

## 日志标签（TAG）说明

所有 AdMob 相关的日志都使用统一的 `AdMob:` 前缀，方便筛选：

- `AdMob:Application` - Application 级别的日志（SDK 初始化）
- `AdMob:MainActivity` - MainActivity 的生命周期日志
- `AdMob:ConsentManager` - 用户同意管理相关日志
- `AdMob:NativeAdManager` - 原生广告管理器日志（加载、填充、销毁）
- `AdMob:NativeAdComposable` - Compose 组件相关日志

## Logcat 筛选关键字

### 1. 查看所有 AdMob 相关日志

**筛选关键字：**
```
tag:AdMob
```

**说明：** 显示所有以 `AdMob:` 开头的日志，包括所有模块的日志。

---

### 2. 查看 SDK 初始化相关日志

**筛选关键字：**
```
tag:AdMob:Application | tag:AdMob:NativeAdManager | tag:AdMob:MainActivity
```

**或者更精确：**
```
tag:AdMob:Application | tag:AdMob:NativeAdManager | tag:AdMob:MainActivity | 初始化
```

**说明：** 查看 SDK 初始化流程，包括 Application 启动、SDK 初始化、Activity 创建等。

---

### 3. 查看广告加载相关日志

**筛选关键字：**
```
tag:AdMob:NativeAdManager | tag:AdMob:NativeAdComposable | 加载
```

**说明：** 查看广告加载的完整流程，包括：
- 开始加载
- 加载成功/失败
- 错误详情

---

### 4. 查看广告显示相关日志

**筛选关键字：**
```
tag:AdMob:NativeAdManager | tag:AdMob:NativeAdComposable | 视图
```

**说明：** 查看广告视图填充和显示相关的日志，包括：
- 视图组件检查
- 广告内容设置
- 视图绑定

---

### 5. 查看用户交互相关日志

**筛选关键字：**
```
tag:AdMob:NativeAdManager | 交互
```

**说明：** 查看用户与广告的交互，包括：
- 广告点击
- 广告打开/关闭
- 广告展示（Impression）

---

### 6. 查看视频广告相关日志

**筛选关键字：**
```
tag:AdMob:NativeAdManager | 视频
```

**说明：** 查看视频广告的生命周期，包括：
- 视频开始播放
- 视频播放中
- 视频结束
- 视频静音状态

---

### 7. 查看用户同意相关日志

**筛选关键字：**
```
tag:AdMob:ConsentManager | tag:AdMob:MainActivity | 同意
```

**说明：** 查看用户同意流程，包括：
- 同意状态检查
- 同意表单显示/关闭
- 同意信息更新

---

### 8. 查看错误日志

**筛选关键字：**
```
tag:AdMob | level:ERROR
```

**或者：**
```
tag:AdMob | ❌
```

**说明：** 查看所有 AdMob 相关的错误日志，快速定位问题。

---

### 9. 查看生命周期相关日志

**筛选关键字：**
```
tag:AdMob | 生命周期
```

**说明：** 查看广告和组件的生命周期，包括：
- SDK 初始化
- 广告创建/销毁
- 组件创建/销毁

---

### 10. 查看完整的广告流程（推荐）

**筛选关键字：**
```
tag:AdMob
```

**然后按时间排序，可以看到完整的流程：**

1. `[应用] Application onCreate 开始`
2. `[应用] 开始初始化 AdMob SDK`
3. `[Activity] onCreate 开始`
4. `[Activity] 检查用户同意状态`
5. `[同意] 检查同意状态`
6. `[初始化] 开始初始化 AdMob SDK`
7. `[初始化] ✅ SDK 初始化成功`
8. `[加载] 开始加载原生广告`
9. `[加载] ✅ 原生广告加载成功`
10. `[视图] 开始填充原生广告视图`
11. `[视图] ✅ 原生广告视图填充完成`
12. `[显示] 📊 广告展示已记录（Impression）`

---

## 常用筛选组合

### 快速定位问题

**问题：广告加载失败**
```
tag:AdMob | 加载 | level:ERROR
```

**问题：SDK 初始化失败**
```
tag:AdMob | 初始化 | level:ERROR
```

**问题：用户同意流程问题**
```
tag:AdMob:ConsentManager | tag:AdMob:MainActivity
```

**问题：广告显示问题**
```
tag:AdMob | 视图
```

---

## 日志级别说明

- **DEBUG (D)** - 详细信息，用于调试
- **ERROR (E)** - 错误信息，需要关注
- **WARNING (W)** - 警告信息，可能存在问题

---

## 在 Android Studio 中使用

1. 打开 **Logcat** 窗口（View → Tool Windows → Logcat）
2. 在筛选框中输入上述关键字
3. 可以选择日志级别（Verbose/Debug/Info/Warn/Error）
4. 可以按时间排序，查看完整流程

---

## 示例日志输出

### 正常流程示例：

```
D/AdMob:Application: [应用] Application onCreate 开始
D/AdMob:Application: [应用] 开始初始化 AdMob SDK
D/AdMob:NativeAdManager: [初始化] 开始初始化 AdMob SDK
D/AdMob:NativeAdManager: [初始化] ✅ SDK 初始化成功
D/AdMob:Application: [应用] ✅ AdMob SDK 初始化完成
D/AdMob:MainActivity: [Activity] onCreate 开始
D/AdMob:MainActivity: [Activity] 检查用户同意状态
D/AdMob:ConsentManager: [同意] 检查同意状态: 不需要同意
D/AdMob:MainActivity: [Activity] 不需要用户同意，直接初始化应用
D/AdMob:NativeAdComposable: [Compose] NativeAdComposable 开始加载广告
D/AdMob:NativeAdManager: [加载] 开始加载原生广告，广告单元 ID: ca-app-pub-3940256099942544/2247696110
D/AdMob:NativeAdManager: [加载] ✅ 原生广告加载成功
D/AdMob:NativeAdComposable: [Compose] ✅ 广告加载成功回调
D/AdMob:NativeAdManager: [视图] 开始填充原生广告视图
D/AdMob:NativeAdManager: [视图] ✅ 原生广告视图填充完成
D/AdMob:NativeAdManager: [显示] 📊 广告展示已记录（Impression）
```

### 错误示例：

```
E/AdMob:NativeAdManager: [加载] ❌ 原生广告加载失败
E/AdMob:NativeAdManager: [加载] 错误代码: 3
E/AdMob:NativeAdManager: [加载] 错误域: com.google.android.gms.ads
E/AdMob:NativeAdManager: [加载] 错误消息: No fill
```

---

## 提示

- 使用 `tag:AdMob` 可以查看所有相关日志
- 使用 `level:ERROR` 可以快速定位错误
- 使用 `|` 可以组合多个筛选条件
- 建议保存常用的筛选条件，方便快速切换

