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
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.lifecycleScope
import com.example.jetsnack.ads.GoogleMobileAdsConsentManager
import com.example.jetsnack.widget.RecentOrdersWidgetReceiver
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val TAG = "MainActivity"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        
        // 初始化 AdMob SDK
        initializeAdMob()
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            lifecycleScope.launch(Dispatchers.Default) {
                setWidgetPreviews()
            }
        }
        setContent { JetsnackApp() }
    }

    /**
     * 初始化 AdMob SDK
     */
    private fun initializeAdMob() {
        Log.d(TAG, "开始初始化 AdMob SDK")
        
        // 配置测试设备（请替换为您的实际测试设备 ID）
        // 获取测试设备 ID：运行应用后查看 logcat，搜索 "To get test ads on this device"
        val testDeviceIds = listOf<String>(
            // 示例：添加您的测试设备 ID
            // "33BE2250B43518CCDA7DE426D04EE231" // 示例设备 ID
        )
        
        val requestConfiguration = RequestConfiguration.Builder()
            .setTestDeviceIds(testDeviceIds)
            .build()
        MobileAds.setRequestConfiguration(requestConfiguration)
        
        // 初始化 MobileAds SDK
        MobileAds.initialize(this) { initializationStatus ->
            val statusMap = initializationStatus.adapterStatusMap
            Log.d(TAG, "AdMob SDK 初始化完成")
            statusMap.forEach { (adapter, status) ->
                Log.d(
                    TAG,
                    "广告适配器: $adapter, 状态: ${status.initializationState}, " +
                        "描述: ${status.description}"
                )
            }
            
            // 初始化合规管理器
            val consentManager = GoogleMobileAdsConsentManager.getInstance()
            consentManager.initialize(
                activity = this@MainActivity,
                testDeviceIds = testDeviceIds
            )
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
