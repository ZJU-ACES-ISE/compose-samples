/*
 * Copyright 2020-2025 The Android Open Source Project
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

package com.example.jetsnack.ui

import android.appwidget.AppWidgetManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.lifecycleScope
import com.example.jetsnack.ads.InterstitialAdManager
import com.example.jetsnack.widget.RecentOrdersWidgetReceiver
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    
    companion object {
        private const val TAG = "MainActivity"
        
        // TODO: 替换为您的测试设备 ID
        // 获取方式：运行应用后查看 Logcat，搜索 "To get test ads on this device"
        // 示例：["33BE2250B18B5ADECBFF7E63B2E4D873"]
        private val TEST_DEVICE_IDS = listOf<String>(
            // 添加您的测试设备 ID 到这里
        )
        
        @Volatile
        private var isMobileAdsInitialized = false
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        
        // 初始化 MobileAds SDK（每个应用会话只初始化一次）
        if (!isMobileAdsInitialized) {
            initializeMobileAds()
            isMobileAdsInitialized = true
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            lifecycleScope.launch(Dispatchers.Default) {
                setWidgetPreviews()
            }
        }
        setContent { JetsnackApp() }
    }
    
    /**
     * 初始化 MobileAds SDK
     * 
     * 注意：每个应用会话只应初始化一次
     */
    private fun initializeMobileAds() {
        // 配置测试设备（仅用于调试）
        if (TEST_DEVICE_IDS.isNotEmpty()) {
            val requestConfiguration = RequestConfiguration.Builder()
                .setTestDeviceIds(TEST_DEVICE_IDS)
                .build()
            MobileAds.setRequestConfiguration(requestConfiguration)
        }
        
        // 初始化 MobileAds SDK
        MobileAds.initialize(this) { initializationStatus ->
            val statusMap = initializationStatus.adapterStatusMap
            for (adapterClass in statusMap.keys) {
                val status = statusMap[adapterClass]
                android.util.Log.d(
                    TAG,
                    "广告适配器: $adapterClass, 状态: ${status?.initializationState}, " +
                        "描述: ${status?.description}"
                )
            }
            
            // 记录 SDK 版本
            android.util.Log.d(TAG, "MobileAds SDK 版本: ${MobileAds.getVersion()}")
            
            // SDK 初始化完成后，预加载插页式广告
            android.util.Log.d(TAG, "预加载插页式广告")
            InterstitialAdManager.getInstance().loadAd(this@MainActivity)
        }
    }
    
    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    suspend fun setWidgetPreviews() {
        val receiver = RecentOrdersWidgetReceiver::class
        val installedProviders = getSystemService(AppWidgetManager::class.java).installedProviders
        val providerInfo = installedProviders.firstOrNull {
            it.provider.className ==
                receiver.qualifiedName
        }
        providerInfo?.generatedPreviewCategories.takeIf { it == 0 }?.let {
            // Set previews if this provider if unset
            GlanceAppWidgetManager(this).setWidgetPreviews(receiver)
        }
    }
}
