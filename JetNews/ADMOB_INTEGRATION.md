# AdMob 插页式广告集成说明

本文档说明如何完成 AdMob 插页式广告的集成和验证。

## 需要替换的配置

### 1. AdMob App ID

**位置**: `app/src/main/AndroidManifest.xml`

```xml
<meta-data
    android:name="com.google.android.gms.ads.APPLICATION_ID"
    android:value="ca-app-pub-3940256099942544~3347511713" />
```

**操作**: 将 `ca-app-pub-3940256099942544~3347511713` 替换为您的实际 AdMob App ID。

**获取方式**: 
1. 登录 [AdMob 控制台](https://apps.admob.com/)
2. 选择您的应用（或创建新应用）
3. 在应用设置中查看 App ID（格式：`ca-app-pub-XXXXXXXXXXXXXXXX~XXXXXXXXXX`）

---

### 2. 插页式广告单元 ID

**位置**: `app/src/main/java/com/example/jetnews/ads/InterstitialAdManager.kt`

```kotlin
private const val AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
```

**操作**: 将 `ca-app-pub-3940256099942544/1033173712` 替换为您的实际插页式广告单元 ID。

**获取方式**:
1. 在 AdMob 控制台中，选择您的应用
2. 点击"广告单元" → "创建广告单元"
3. 选择"插页式广告"
4. 填写广告单元名称并创建
5. 复制生成的广告单元 ID（格式：`ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX`）

---

### 3. 测试设备 ID

**位置**: `app/src/main/java/com/example/jetnews/JetnewsApplication.kt`

```kotlin
private val TEST_DEVICE_IDS = listOf("TEST_DEVICE_ID_HERE")
```

**操作**: 将 `TEST_DEVICE_ID_HERE` 替换为您的实际测试设备 ID。

**获取方式**:
1. 运行应用
2. 查看 logcat，搜索以下日志：
   ```
   Use RequestConfiguration.Builder().setTestDeviceIds(Arrays.asList("XXXXXXXXXXXXX"))
   ```
3. 复制引号中的设备 ID（`XXXXXXXXXXXXX`）
4. 将设备 ID 添加到 `TEST_DEVICE_IDS` 列表中

**注意**: 可以添加多个测试设备 ID，例如：
```kotlin
private val TEST_DEVICE_IDS = listOf(
    "DEVICE_ID_1",
    "DEVICE_ID_2"
)
```

---

### 4. UMP 调试模式设置

**位置**: `app/src/main/java/com/example/jetnews/ui/MainActivity.kt`

```kotlin
val isDebugMode = true // 用于测试，生产环境应设置为 false
```

**操作**: 
- **测试阶段**: 保持 `true` 以启用调试模式
- **生产环境**: 必须设置为 `false`

---

## QA 验证步骤

### 1. 测试设备配置

1. **获取测试设备 ID**:
   - 运行应用
   - 查看 logcat，搜索 "Use RequestConfiguration.Builder().setTestDeviceIds"
   - 复制设备 ID 并更新 `JetnewsApplication.kt` 中的 `TEST_DEVICE_IDS`

2. **验证测试设备**:
   - 在测试设备上运行应用
   - 确保 logcat 中显示测试设备已配置
   - 广告应显示测试广告（标注为"测试广告"）

---

### 2. UMP 同意流程测试

1. **首次启动测试**:
   - 清除应用数据（设置 → 应用 → JetNews → 存储 → 清除数据）
   - 重新启动应用
   - 应显示 UMP 同意表单
   - 测试"同意"和"拒绝"两种场景

2. **同意后测试**:
   - 同意后，应用应正常加载广告
   - 查看 logcat，确认广告加载成功

3. **隐私选项测试**:
   - 如果应用需要隐私选项入口，确保用户可以访问
   - 测试修改同意状态后广告行为

---

### 3. 插页式广告显示测试

1. **广告加载测试**:
   - 启动应用并完成同意流程
   - 查看 logcat，确认广告加载成功：
     ```
     InterstitialAdManager: Interstitial ad loaded successfully
     ```

2. **广告显示测试**:
   - 点击文章列表中的任意文章
   - 应显示插页式广告（全屏）
   - 广告关闭后，应正常显示文章详情页

3. **广告未准备好测试**:
   - 清除应用数据，快速点击文章（在广告加载完成前）
   - 应直接显示文章详情页，不阻塞用户
   - 查看 logcat，确认有相应日志：
     ```
     InterstitialAdManager: Interstitial ad is not ready yet
     ```

4. **广告关闭后流程测试**:
   - 显示广告后，点击关闭按钮
   - 应正常返回文章详情页
   - 查看 logcat，确认广告引用已清空：
     ```
     InterstitialAdManager: Interstitial ad dismissed
     ```

---

### 4. Ad Inspector 验证

1. **启用 Ad Inspector**:
   - 在测试设备上，打开"设置" → "Google" → "广告"
   - 启用"Ad Inspector"（广告检查器）

2. **验证广告**:
   - 运行应用并触发广告
   - 长按广告，应显示 Ad Inspector 菜单
   - 可以查看广告详情、报告问题等

3. **检查广告信息**:
   - 确认广告单元 ID 正确
   - 确认广告网络信息
   - 确认广告格式（插页式）

---

### 5. 日志验证

运行应用时，应看到以下关键日志：

**初始化日志**:
```
JetnewsApplication: Mobile Ads SDK version: X.X.X
JetnewsApplication: Adapter: com.google.ads..., Description: ..., Latency: ...
```

**同意流程日志**:
```
ConsentManager: Consent form not available, proceeding
或
ConsentManager: Interstitial ad loaded successfully
```

**广告加载日志**:
```
InterstitialAdManager: Interstitial ad loaded successfully
```

**广告显示日志**:
```
InterstitialAdManager: Interstitial ad showed
InterstitialAdManager: Interstitial ad dismissed
```

**错误日志**（如有）:
```
InterstitialAdManager: Failed to load interstitial ad: XXX - Error message
```

---

### 6. 性能测试

1. **内存泄漏测试**:
   - 多次打开和关闭广告
   - 使用 Android Studio Profiler 检查内存
   - 确认广告引用已正确清空

2. **重复加载测试**:
   - 快速多次点击文章
   - 确认不会重复加载广告
   - 查看 logcat，确认有"Ad already loaded or loading"日志

3. **网络异常测试**:
   - 断开网络连接
   - 尝试加载广告
   - 确认应用不会崩溃，正常显示错误日志

---

## 常见问题排查

### 问题 1: 广告不显示

**可能原因**:
- 广告单元 ID 未正确配置
- 用户未同意隐私政策
- 网络连接问题
- 广告未加载完成

**排查步骤**:
1. 检查 logcat 中的错误日志
2. 确认广告单元 ID 已替换
3. 确认 UMP 同意流程已完成
4. 检查网络连接

---

### 问题 2: 测试广告不显示

**可能原因**:
- 测试设备 ID 未配置
- 使用了生产环境的广告单元 ID

**排查步骤**:
1. 确认测试设备 ID 已正确配置
2. 确认使用的是测试广告单元 ID（格式：`ca-app-pub-3940256099942544/...`）
3. 查看 logcat，确认测试设备已识别

---

### 问题 3: 应用崩溃

**可能原因**:
- AdMob App ID 未配置或配置错误
- 依赖版本不兼容
- Activity 上下文问题

**排查步骤**:
1. 检查 AndroidManifest.xml 中的 App ID
2. 确认依赖版本正确
3. 查看崩溃堆栈跟踪
4. 确认 Activity 上下文可用

---

## 生产环境检查清单

在发布到生产环境前，请确认：

- [ ] AdMob App ID 已替换为生产环境 ID
- [ ] 插页式广告单元 ID 已替换为生产环境 ID
- [ ] UMP 调试模式已设置为 `false`
- [ ] 测试设备 ID 列表已清空或仅包含必要的测试设备
- [ ] 已测试同意流程的所有场景
- [ ] 已测试广告显示和关闭流程
- [ ] 已使用 Ad Inspector 验证广告
- [ ] 已检查日志，确认无错误
- [ ] 已进行性能测试，确认无内存泄漏

---

## 参考资源

- [AdMob 快速入门指南](https://developers.google.com/admob/android/quick-start)
- [插页式广告指南](https://developers.google.com/admob/android/interstitial)
- [UMP 用户同意指南](https://developers.google.com/admob/android/privacy/ump)
- [Ad Inspector 使用指南](https://developers.google.com/admob/android/test-ads#enable_ad_inspector)

---

## 技术支持

如有问题，请参考：
- [AdMob 官方文档](https://developers.google.com/admob/android)
- [AdMob 社区论坛](https://support.google.com/admob/community)
- [GitHub 示例代码](https://github.com/googleads/googleads-mobile-android-examples)

