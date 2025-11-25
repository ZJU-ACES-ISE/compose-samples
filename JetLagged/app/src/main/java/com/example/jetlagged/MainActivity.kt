/*
 * Copyright 2022 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.example.jetlagged

import android.content.res.Configuration
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import com.example.jetlagged.ui.theme.JetLaggedTheme
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.initialization.InitializationStatus
import com.google.android.gms.ads.initialization.OnInitializationCompleteListener

class MainActivity : ComponentActivity() {

    private val interstitialAdManager = InterstitialAdManager.getInstance()
    private var isMobileAdsInitialized = false

    companion object {
        private const val TAG = "MainActivity"
        
        // TODO: 替换为您的测试设备 ID
        // 获取测试设备 ID：运行应用后查看 logcat，搜索 "Use RequestConfiguration.Builder().setTestDeviceIds"
        private val TEST_DEVICE_IDS: List<String> = listOf(
            // 添加您的测试设备 ID，例如：
            // "33BE2250B43518CCDA7DE426D04EE231"
        )
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        
        // 初始化 MobileAds SDK（每个应用会话只初始化一次）
        if (!isMobileAdsInitialized) {
            initializeMobileAds()
        }
        
        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            JetLaggedTheme {
                HomeScreenDrawer(
                    windowSizeClass = windowSizeClass,
                    onScreenChanged = { screen ->
                        // 当用户切换到非 Home 屏幕时，显示插页式广告
                        if (screen != Screen.Home && interstitialAdManager.isAdReady()) {
                            interstitialAdManager.showAd(this)
                        }
                    }
                )
            }
        }
    }

    /**
     * 初始化 MobileAds SDK
     */
    private fun initializeMobileAds() {
        MobileAds.initialize(this) { initializationStatus: InitializationStatus ->
            val adapterStatusMap = initializationStatus.adapterStatusMap
            Log.d(TAG, "MobileAds SDK 初始化完成")
            Log.d(TAG, "SDK 版本: ${MobileAds.getVersion()}")
            
            // 记录所有适配器的状态
            for ((adapterClass, status) in adapterStatusMap) {
                Log.d(
                    TAG,
                    "适配器: $adapterClass, 状态: ${status.description}, 延迟: ${status.latency}ms"
                )
            }
            
            // 配置测试设备 ID
            if (TEST_DEVICE_IDS.isNotEmpty()) {
                val configuration = RequestConfiguration.Builder()
                    .setTestDeviceIds(TEST_DEVICE_IDS)
                    .build()
                MobileAds.setRequestConfiguration(configuration)
                Log.d(TAG, "已配置测试设备 ID: $TEST_DEVICE_IDS")
            }
            
            isMobileAdsInitialized = true
            
            // 初始化完成后加载插页式广告
            interstitialAdManager.loadAd(this)
        }
    }

    override fun onResume() {
        super.onResume()
        // 在合适的业务触发点显示插页式广告
        // 例如：应用从后台恢复、用户完成某个操作等
        // 这里作为示例，在 onResume 时检查并显示广告（实际应用中应根据业务逻辑调整）
        // showInterstitialAdIfReady()
    }

    /**
     * 显示插页式广告（如果已准备好）
     * 在实际应用中，应在合适的业务触发点调用此方法
     */
    private fun showInterstitialAdIfReady() {
        if (interstitialAdManager.isAdReady()) {
            interstitialAdManager.showAd(this)
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Changing the theme doesn't recreate the activity, so set the E2E values again
        enableEdgeToEdge()
    }
}
