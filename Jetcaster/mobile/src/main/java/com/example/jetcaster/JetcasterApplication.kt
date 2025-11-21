/*
 * Copyright 2020 The Android Open Source Project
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

package com.example.jetcaster

import android.app.Application
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.example.jetcaster.ads.GoogleMobileAdsConsentManager
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.initialization.InitializationStatus
import com.google.android.gms.ads.initialization.OnInitializationCompleteListener
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Application which sets up our dependency [Graph] with a context.
 */
@HiltAndroidApp
class JetcasterApplication :
    Application(),
    ImageLoaderFactory {

    @Inject lateinit var imageLoader: ImageLoader

    override fun onCreate() {
        super.onCreate()
        
        // 每次应用会话只初始化 MobileAds 一次
        initializeMobileAds()
    }

    override fun newImageLoader(): ImageLoader = imageLoader
    
    /**
     * 初始化 Google Mobile Ads SDK
     * 记录 SDK 版本，配置测试设备 ID
     */
    private fun initializeMobileAds() {
        MobileAds.initialize(this) { initializationStatus ->
            // 记录初始化状态
            val statusMap = initializationStatus.adapterStatusMap
            for (adapterClass in statusMap.keys) {
                val status = statusMap[adapterClass]
                Log.d("MobileAds", "Adapter: $adapterClass, Status: ${status?.initializationState}, " +
                    "Description: ${status?.description}")
            }
            
            // 记录 SDK 版本
            val versionInfo = MobileAds.getVersion()
            Log.d("MobileAds", "Google Mobile Ads SDK Version: ${versionInfo}")
            
            // 初始化同意管理器
            // 注意：在实际使用中，应该在 Activity 中调用，这里仅做初始化
            // GoogleMobileAdsConsentManager.getInstance().initialize(activity)
        }
        
        // TODO: 配置测试设备 ID
        // 在开发/测试阶段，添加您的测试设备 ID
        // 获取方式：运行应用后查看 logcat，搜索 "To get test ads on this device"
        // 示例：MobileAds.setRequestConfiguration(
        //     RequestConfiguration.Builder()
        //         .setTestDeviceIds(listOf("YOUR_TEST_DEVICE_ID"))
        //         .build()
        // )
    }
}
