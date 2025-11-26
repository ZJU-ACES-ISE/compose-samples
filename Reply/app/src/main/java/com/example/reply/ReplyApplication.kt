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

package com.example.reply

import android.app.Application
import android.util.Log
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.initialization.InitializationStatus
import com.google.android.gms.ads.initialization.OnInitializationCompleteListener

/**
 * Application 类，负责初始化 MobileAds SDK。
 * 确保每个应用会话只初始化一次。
 */
class ReplyApplication : Application() {

    companion object {
        private const val TAG = "ReplyApplication"
        // TODO: 替换为您的测试设备 ID
        // 获取方式：运行应用后查看 Logcat，搜索 "To get test ads on this device"
        // 或使用 Ad Inspector 工具
        const val TEST_DEVICE_ID = "YOUR_TEST_DEVICE_ID_HERE"
    }

    override fun onCreate() {
        super.onCreate()

        // 初始化 MobileAds SDK（每个应用会话只初始化一次）
        MobileAds.initialize(this) { initializationStatus: InitializationStatus ->
            val statusMap = initializationStatus.adapterStatusMap
            for (adapterClass in statusMap.keys) {
                val status = statusMap[adapterClass]
                Log.d(TAG, "Adapter: $adapterClass, Status: ${status?.initializationState}, " +
                        "Description: ${status?.description}")
            }

            // 记录 SDK 版本
            val versionString = MobileAds.getVersion().toString()
            Log.d(TAG, "Google Mobile Ads SDK Version: $versionString")
        }

        // 配置测试设备（仅用于开发测试）
        // 注意：生产环境应移除或注释掉此代码
        if (TEST_DEVICE_ID != "YOUR_TEST_DEVICE_ID_HERE") {
            val requestConfiguration = MobileAds.getRequestConfiguration()
                .toBuilder()
                .setTestDeviceIds(listOf(TEST_DEVICE_ID))
                .build()
            MobileAds.setRequestConfiguration(requestConfiguration)
            Log.d(TAG, "Test device configured: $TEST_DEVICE_ID")
        }
    }
}

