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

package com.example.jetnews

import android.app.Application
import android.util.Log
import com.example.jetnews.data.AppContainer
import com.example.jetnews.data.AppContainerImpl
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.initialization.InitializationStatus

class JetnewsApplication : Application() {
    companion object {
        private const val TAG = "AdMob:Init"
        // Logcat 搜索关键字: AdMob:Init
        const val JETNEWS_APP_URI = "https://developer.android.com/jetnews"

        // TODO: 替换为您的测试设备 ID
        // 获取测试设备 ID：运行应用后查看 logcat，搜索 "Use RequestConfiguration.Builder().setTestDeviceIds"
        private val TEST_DEVICE_IDS = listOf("TEST_DEVICE_ID_HERE")
    }

    // AppContainer instance used by the rest of classes to obtain dependencies
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()

        // 初始化 AppContainer
        container = AppContainerImpl(this)

        // 初始化 MobileAds SDK（每个应用会话只初始化一次）
        initializeMobileAds()
    }

    /**
     * 初始化 Google Mobile Ads SDK
     * 记录 SDK 版本，配置测试设备 ID
     */
    private fun initializeMobileAds() {
        Log.d(TAG, "[LIFECYCLE] initializeMobileAds() called")
        Log.d(TAG, "[CONFIG] Test device IDs: $TEST_DEVICE_IDS")
        
        // 配置测试设备 ID
        val configuration = RequestConfiguration.Builder()
            .setTestDeviceIds(TEST_DEVICE_IDS)
            .build()
        MobileAds.setRequestConfiguration(configuration)
        Log.d(TAG, "[CONFIG] RequestConfiguration set with test device IDs")

        // 初始化 MobileAds
        Log.d(TAG, "[LIFECYCLE] Calling MobileAds.initialize()")
        MobileAds.initialize(this) { initializationStatus: InitializationStatus ->
            Log.i(TAG, "[LIFECYCLE] MobileAds initialization completed")
            
            // 记录初始化状态
            val adapterStatusMap = initializationStatus.adapterStatusMap
            Log.d(TAG, "[INIT] Adapter status count: ${adapterStatusMap.size}")
            for ((adapterClass, status) in adapterStatusMap) {
                Log.d(
                    TAG,
                    "[INIT] Adapter: $adapterClass, Description: ${status.description}, " +
                        "Latency: ${status.latency}, State: ${status.initializationState}",
                )
            }

            // 记录 SDK 版本
            val versionString = MobileAds.getVersion().toString()
            Log.i(TAG, "[CONFIG] Mobile Ads SDK version: $versionString")
        }
    }
}
