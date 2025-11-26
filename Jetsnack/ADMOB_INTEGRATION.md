# Google AdMob 插页式广告集成说明

本文档说明如何测试和验证 Google AdMob 插页式广告的集成。

**注意：** 本集成已跳过 UMP（User Messaging Platform）同意流程，广告将直接加载和显示。

## 配置说明

### 1. Gradle 依赖

已在 `app/build.gradle.kts` 中添加以下依赖：

```kotlin
implementation("com.google.android.gms:play-services-ads:24.4.0")
```

**注意：** 未包含 UMP SDK，广告将直接加载，无需用户同意流程。

### 2. AndroidManifest.xml 配置

已在 `app/src/main/AndroidManifest.xml` 中添加 AdMob App ID：

```xml
<meta-data
    android:name="com.google.android.gms.ads.APPLICATION_ID"
    android:value="ca-app-pub-3940256099942544~3347511713" />
```

**⚠️ 重要：** 这是 Google 提供的测试 App ID。生产环境必须替换为您在 AdMob 控制台创建的实际 App ID。

### 3. 广告位 ID 配置

插页式广告位 ID 配置在 `InterstitialAdManager.kt` 中：

```kotlin
private const val AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
```

**⚠️ 重要：** 这是 Google 提供的测试广告位 ID。生产环境必须替换为您在 AdMob 控制台创建的实际插页式广告位 ID。

## 需要替换的配置项

### 生产环境配置清单

1. **AdMob App ID**
   - 位置：`app/src/main/AndroidManifest.xml` 第 30-32 行
   - 当前值：`ca-app-pub-3940256099942544~3347511713`（测试 ID）
   - 操作：替换为您的实际 App ID

2. **插页式广告位 ID**
   - 位置：`app/src/main/java/com/example/jetsnack/ads/InterstitialAdManager.kt` 第 35 行
   - 当前值：`ca-app-pub-3940256099942544/1033173712`（测试 ID）
   - 操作：替换为您的实际广告位 ID

3. **测试设备 ID**（可选，仅用于调试）
   - 位置：`app/src/main/java/com/example/jetsnack/ui/MainActivity.kt` 第 44-46 行
   - 操作：添加您的测试设备 ID 到列表中

## 功能说明

### 1. MobileAds SDK 初始化

- **位置**：`MainActivity.initializeMobileAds()`
- **特点**：
  - 每个应用会话只初始化一次
  - 记录 SDK 版本到 Logcat
  - 配置测试设备 ID（如果提供）
  - 初始化完成后，自动预加载第一个插页式广告

### 2. 插页式广告管理器（InterstitialAdManager）

- **加载**：避免重复加载，直接加载广告（无需同意检查）
- **显示**：在用户从商品详情页返回时触发显示
- **回调处理**：在所有 `FullScreenContentCallback` 路径中清空广告引用
- **错误处理**：输出详细的错误信息到 Logcat

### 3. 广告显示触发点

- **位置**：`app/src/main/java/com/example/jetsnack/ui/JetsnackApp.kt`
- **触发时机**：用户从商品详情页（SnackDetail）返回主页时
- **逻辑**：
  1. 尝试显示插页式广告
  2. 如果广告已准备好，显示广告
  3. 如果广告未准备好，直接返回主页（正常流程）

## QA 验证步骤

### 1. 测试设备配置

#### 获取测试设备 ID

1. 运行应用
2. 查看 Logcat，搜索 "To get test ads on this device"
3. 复制设备 ID（格式类似：`33BE2250B18B5ADECBFF7E63B2E4D873`）
4. 将设备 ID 添加到 `MainActivity.kt` 的 `TEST_DEVICE_IDS` 列表中

#### 在 AdMob 控制台添加测试设备

1. 登录 [AdMob 控制台](https://apps.admob.com/)
2. 进入 **应用** > 选择您的应用
3. 进入 **设置** > **测试设备**
4. 添加测试设备的广告 ID

### 2. 使用 Ad Inspector 验证

Ad Inspector 是 AdMob 提供的实时调试工具：

1. 在测试设备上运行应用
2. 在应用中触发广告显示
3. 在 AdMob 控制台进入 **应用** > **Ad Inspector**
4. 输入您的应用包名和测试设备 ID
5. 查看广告请求和展示情况

### 3. 手动验证步骤

#### 测试广告加载和显示

1. **首次启动应用**
   - 查看 Logcat，搜索 "预加载插页式广告"
   - 确认广告加载成功

2. **测试广告显示**
   - 导航到商品详情页
   - 点击返回按钮
   - 应该显示插页式广告
   - 关闭广告后，应该返回主页

4. **测试广告未准备好**
   - 如果广告未加载完成，返回操作应该正常执行
   - 查看 Logcat 确认 "插页式广告未准备好，无法显示"

#### 测试错误处理

1. **网络断开**
   - 断开网络连接
   - 尝试触发广告显示
   - 应该正常返回，不崩溃

2. **广告加载失败**
   - 查看 Logcat 确认错误信息
   - 应用应该继续正常运行

### 4. Logcat 日志关键字

使用以下关键字过滤日志：

- `MainActivity` - MobileAds SDK 初始化日志
- `InterstitialAdManager` - 插页式广告管理器日志

### 5. 验证清单

- [ ] 应用启动时广告可以正常加载
- [ ] 从商品详情页返回时显示插页式广告
- [ ] 广告关闭后正常返回主页
- [ ] 广告未准备好时不影响正常流程
- [ ] 所有错误情况都有适当的日志输出
- [ ] 测试设备可以正常接收测试广告
- [ ] Ad Inspector 可以正常查看广告请求

## 常见问题

### Q: 为什么看不到广告？

A: 检查以下几点：
1. 确认已替换为实际的 App ID 和广告位 ID（测试环境可使用测试 ID）
2. 确认测试设备已添加到 AdMob 控制台
3. 查看 Logcat 确认广告加载状态
4. 确认网络连接正常

### Q: 广告显示频率如何控制？

A: 当前实现在每次从商品详情页返回时都会尝试显示广告。如需控制频率，可以在 `InterstitialAdManager` 中添加计数器或时间间隔逻辑。

## 参考资源

- [Google AdMob 快速入门](https://developers.google.com/admob/android/quick-start)
- [插页式广告指南](https://developers.google.com/admob/android/interstitial)
- [测试广告](https://developers.google.com/admob/android/test-ads)

## 技术支持

如有问题，请查看：
1. Logcat 日志输出
2. AdMob 控制台的 Ad Inspector
3. Google AdMob 官方文档

