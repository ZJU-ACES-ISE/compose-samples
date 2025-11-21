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

package com.example.compose.jetchat.ads

import android.content.Context
import android.util.Log
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * 管理原生广告的单例类，确保 SDK 只初始化一次，广告只加载一次
 */
object NativeAdManager {
    private const val TAG = "NativeAdManager"
    private val initializationMutex = Mutex()
    private var isInitialized = false
    private var isInitializing = false

    /**
     * 初始化 Mobile Ads SDK（只初始化一次）
     */
    suspend fun initialize(context: Context, onInitialized: () -> Unit = {}) {
        initializationMutex.withLock {
            if (isInitialized) {
                Log.d(TAG, "Mobile Ads SDK already initialized")
                onInitialized()
                return@withLock
            }

            if (isInitializing) {
                Log.d(TAG, "Mobile Ads SDK is initializing, waiting...")
                // 等待初始化完成
                return@withLock
            }

            isInitializing = true
            try {
                MobileAds.initialize(context) {
                    isInitialized = true
                    isInitializing = false
                    Log.d(TAG, "Mobile Ads SDK initialized successfully")
                    onInitialized()
                }
            } catch (e: Exception) {
                isInitializing = false
                Log.e(TAG, "Error initializing Mobile Ads SDK", e)
            }
        }
    }

    /**
     * 检查 SDK 是否已初始化
     */
    fun isInitialized(): Boolean = isInitialized
}

