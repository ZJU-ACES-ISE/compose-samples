# AdMob 日志查询指南

本文档说明如何在 logcat 中使用关键字查询 AdMob 广告生命周期日志，以便快速定位问题。

## Logcat 搜索关键字

### 统一前缀
所有 AdMob 相关日志都使用 `AdMob:` 前缀，可以通过以下方式快速过滤：

**Android Studio Logcat 过滤器**:
```
tag:AdMob
```

**命令行 adb logcat**:
```bash
adb logcat -s AdMob:*
```

---

## 各模块日志标签

### 1. SDK 初始化日志
**标签**: `AdMob:Init`  
**搜索关键字**: `AdMob:Init`

**关键日志**:
- `[LIFECYCLE] initializeMobileAds() called` - SDK 初始化开始
- `[CONFIG] Mobile Ads SDK version: X.X.X` - SDK 版本信息
- `[INIT] Adapter: ...` - 适配器初始化状态
- `[LIFECYCLE] MobileAds initialization completed` - 初始化完成

**查询示例**:
```bash
adb logcat -s AdMob:Init
```

---

### 2. 用户同意（UMP）日志
**标签**: `AdMob:Consent`  
**搜索关键字**: `AdMob:Consent`

**关键日志**:
- `[LIFECYCLE] gatherConsent() called` - 同意流程开始
- `[CONFIG] Debug mode: true/false` - 调试模式状态
- `[CONSENT] Current consent status: ...` - 当前同意状态
- `[LIFECYCLE] Consent form dismissed` - 同意表单关闭
- `[CONSENT] Can request ads: true/false` - 是否可以请求广告

**查询示例**:
```bash
adb logcat -s AdMob:Consent
```

---

### 3. 插页式广告日志
**标签**: `AdMob:Interstitial`  
**搜索关键字**: `AdMob:Interstitial`

**关键日志**:
- `[LIFECYCLE] loadAd() called` - 广告加载开始
- `[LIFECYCLE] onAdLoaded() - Ad loaded successfully` - 广告加载成功
- `[LIFECYCLE] onAdFailedToLoad() - Ad load failed` - 广告加载失败
- `[LIFECYCLE] showAd() called` - 广告显示尝试
- `[LIFECYCLE] onAdShowedFullScreenContent() - Ad displayed to user` - 广告已显示
- `[LIFECYCLE] onAdDismissedFullScreenContent() - User dismissed ad` - 广告已关闭
- `[LIFECYCLE] onAdClicked() - User clicked on ad` - 用户点击广告
- `[LIFECYCLE] onAdImpression() - Ad impression recorded` - 广告展示记录

**查询示例**:
```bash
adb logcat -s AdMob:Interstitial
```

---

### 4. MainActivity 日志
**标签**: `AdMob:MainActivity`  
**搜索关键字**: `AdMob:MainActivity`

**关键日志**:
- `[LIFECYCLE] initializeConsentAndAds() called` - 同意和广告初始化开始
- `[CONFIG] Starting consent flow` - 同意流程配置
- `[LIFECYCLE] Consent flow completed` - 同意流程完成
- `[LIFECYCLE] Preloading interstitial ad after consent` - 预加载广告

**查询示例**:
```bash
adb logcat -s AdMob:MainActivity
```

---

### 5. HomeRoute 日志
**标签**: `AdMob:HomeRoute`  
**搜索关键字**: `AdMob:HomeRoute`

**关键日志**:
- `[LIFECYCLE] onSelectPost() called - Post ID: ...` - 用户选择文章
- `[LIFECYCLE] Ad ready status: true/false` - 广告准备状态
- `[LIFECYCLE] Attempting to show interstitial ad` - 尝试显示广告
- `[LIFECYCLE] Ad shown successfully` - 广告显示成功

**查询示例**:
```bash
adb logcat -s AdMob:HomeRoute
```

---

## 日志级别说明

### 日志级别标记
- `[LIFECYCLE]` - 生命周期事件（重要流程节点）
- `[CONFIG]` - 配置信息（初始化配置、设置等）
- `[CONSENT]` - 同意相关状态
- `[INIT]` - 初始化相关信息
- `[ERROR]` - 错误信息（需要重点关注）

### 日志级别
- `Log.i()` - INFO 级别，重要事件
- `Log.d()` - DEBUG 级别，调试信息
- `Log.w()` - WARN 级别，警告信息
- `Log.e()` - ERROR 级别，错误信息
- `Log.v()` - VERBOSE 级别，详细信息

---

## 常见问题排查

### 问题 1: 广告不加载

**搜索关键字**: `AdMob:Interstitial` + `loadAd`

**查看日志**:
1. 检查是否有 `[LIFECYCLE] loadAd() called`
2. 检查是否有 `[LIFECYCLE] loadAd() blocked - User consent not obtained`
3. 检查是否有 `[ERROR] onAdFailedToLoad()`

**示例查询**:
```bash
adb logcat -s AdMob:Interstitial | grep -E "loadAd|ERROR"
```

---

### 问题 2: 广告不显示

**搜索关键字**: `AdMob:Interstitial` + `showAd`

**查看日志**:
1. 检查是否有 `[LIFECYCLE] showAd() called`
2. 检查是否有 `[LIFECYCLE] showAd() - Ad is not ready`
3. 检查是否有 `[ERROR] showAd() - Exception`

**示例查询**:
```bash
adb logcat -s AdMob:Interstitial | grep -E "showAd|ERROR"
```

---

### 问题 3: 同意流程问题

**搜索关键字**: `AdMob:Consent`

**查看日志**:
1. 检查是否有 `[LIFECYCLE] gatherConsent() called`
2. 检查是否有 `[ERROR] Failed to request consent info update`
3. 检查 `[CONSENT] Can request ads: true/false`

**示例查询**:
```bash
adb logcat -s AdMob:Consent | grep -E "ERROR|CONSENT"
```

---

### 问题 4: SDK 初始化问题

**搜索关键字**: `AdMob:Init`

**查看日志**:
1. 检查是否有 `[LIFECYCLE] initializeMobileAds() called`
2. 检查是否有 `[LIFECYCLE] MobileAds initialization completed`
3. 检查 `[CONFIG] Mobile Ads SDK version`

**示例查询**:
```bash
adb logcat -s AdMob:Init
```

---

## 完整生命周期追踪

### 正常流程日志序列

1. **应用启动**:
```
AdMob:Init [LIFECYCLE] initializeMobileAds() called
AdMob:Init [CONFIG] Test device IDs: [...]
AdMob:Init [LIFECYCLE] Calling MobileAds.initialize()
AdMob:Init [LIFECYCLE] MobileAds initialization completed
AdMob:Init [CONFIG] Mobile Ads SDK version: X.X.X
```

2. **同意流程**:
```
AdMob:MainActivity [LIFECYCLE] initializeConsentAndAds() called
AdMob:Consent [LIFECYCLE] gatherConsent() called
AdMob:Consent [CONFIG] Debug mode: true/false
AdMob:Consent [LIFECYCLE] Consent info update successful
AdMob:Consent [CONSENT] Current consent status: ...
AdMob:Consent [LIFECYCLE] Consent form dismissed
AdMob:Consent [CONSENT] Can request ads: true
```

3. **广告加载**:
```
AdMob:MainActivity [LIFECYCLE] Preloading interstitial ad after consent
AdMob:Interstitial [LIFECYCLE] loadAd() called - AD_UNIT_ID: ...
AdMob:Interstitial [LIFECYCLE] loadAd() starting - Requesting ad from AdMob
AdMob:Interstitial [LIFECYCLE] onAdLoaded() - Ad loaded successfully
```

4. **广告显示**:
```
AdMob:HomeRoute [LIFECYCLE] onSelectPost() called - Post ID: ...
AdMob:HomeRoute [LIFECYCLE] Ad ready status: true
AdMob:Interstitial [LIFECYCLE] showAd() called
AdMob:Interstitial [LIFECYCLE] showAd() - Ad is ready, calling show()
AdMob:Interstitial [LIFECYCLE] onAdShowedFullScreenContent() - Ad displayed to user
AdMob:Interstitial [LIFECYCLE] onAdDismissedFullScreenContent() - User dismissed ad
```

---

## Android Studio Logcat 过滤器配置

### 方法 1: 使用标签过滤器

1. 打开 Logcat
2. 在过滤器下拉菜单中选择 "Edit Filter Configuration"
3. 创建新过滤器：
   - **Filter Name**: `AdMob All`
   - **Log Tag**: `AdMob:.*` (使用正则表达式)
   - **Log Level**: `Debug` 或更高

### 方法 2: 使用包名过滤器

创建多个过滤器：
- `AdMob:Init` - 初始化日志
- `AdMob:Consent` - 同意流程日志
- `AdMob:Interstitial` - 插页式广告日志
- `AdMob:MainActivity` - MainActivity 日志
- `AdMob:HomeRoute` - HomeRoute 日志

### 方法 3: 使用搜索框

在 Logcat 搜索框中输入：
- `AdMob:` - 查看所有 AdMob 日志
- `[LIFECYCLE]` - 查看所有生命周期事件
- `[ERROR]` - 查看所有错误
- `[CONSENT]` - 查看所有同意相关日志

---

## 命令行工具使用

### 查看所有 AdMob 日志
```bash
adb logcat -s AdMob:*
```

### 查看错误日志
```bash
adb logcat -s AdMob:* | grep ERROR
```

### 查看生命周期事件
```bash
adb logcat -s AdMob:* | grep LIFECYCLE
```

### 保存日志到文件
```bash
adb logcat -s AdMob:* > admob_logs.txt
```

### 实时监控特定标签
```bash
adb logcat -s AdMob:Interstitial AdMob:Consent
```

---

## 日志分析技巧

### 1. 时间戳分析
查看日志时间戳，了解各步骤耗时：
- SDK 初始化耗时
- 同意流程耗时
- 广告加载耗时

### 2. 错误代码分析
当看到 `[ERROR] Error code: XXX` 时，参考 AdMob 错误代码文档：
- 错误代码 0-3: 内部错误
- 错误代码 8: 无效请求
- 错误代码 16: 网络错误

### 3. 状态追踪
追踪广告状态变化：
- `isLoadingAd` 状态
- `interstitialAd` 是否为 null
- `consentStatus` 变化

---

## 快速诊断命令

### 检查广告加载问题
```bash
adb logcat -s AdMob:Interstitial AdMob:Consent | grep -E "loadAd|ERROR|blocked"
```

### 检查广告显示问题
```bash
adb logcat -s AdMob:Interstitial AdMob:HomeRoute | grep -E "showAd|ready|ERROR"
```

### 检查同意流程问题
```bash
adb logcat -s AdMob:Consent AdMob:MainActivity | grep -E "consent|ERROR"
```

### 完整诊断（所有相关日志）
```bash
adb logcat -s AdMob:* | grep -E "LIFECYCLE|ERROR|CONFIG|CONSENT"
```

---

## 注意事项

1. **生产环境**: 建议将详细日志级别降低，避免泄露敏感信息
2. **性能影响**: 过多的日志可能影响性能，建议在调试时使用
3. **隐私保护**: 日志中可能包含设备信息，注意保护用户隐私
4. **日志清理**: 定期清理旧日志，避免占用过多存储空间

---

## 参考资源

- [Android Logcat 官方文档](https://developer.android.com/studio/command-line/logcat)
- [AdMob 错误代码参考](https://developers.google.com/admob/android/error-codes)
- [UMP SDK 文档](https://developers.google.com/admob/android/privacy/ump)

