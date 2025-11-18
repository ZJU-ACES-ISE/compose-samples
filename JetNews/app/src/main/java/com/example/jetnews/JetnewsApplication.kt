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
import com.example.jetnews.ads.GoogleMobileAdsConsentManager
import com.example.jetnews.ads.NativeAdManager
import com.example.jetnews.data.AppContainer
import com.example.jetnews.data.AppContainerImpl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class JetnewsApplication : Application() {
    companion object {
        private const val TAG = "AdMob:Application"
        const val JETNEWS_APP_URI = "https://developer.android.com/jetnews"
    }

    // AppContainer instance used by the rest of classes to obtain dependencies
    lateinit var container: AppContainer

    // AdMob 相关管理器
    val nativeAdManager: NativeAdManager by lazy { NativeAdManager(this) }
    val consentManager: GoogleMobileAdsConsentManager by lazy { GoogleMobileAdsConsentManager.getInstance() }

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "[应用] Application onCreate 开始")
        container = AppContainerImpl(this)

        // 初始化 AdMob SDK
        initializeAdMob()
    }

    private fun initializeAdMob() {
        Log.d(TAG, "[应用] 开始初始化 AdMob SDK")
        applicationScope.launch {
            try {
                nativeAdManager.initialize {
                    Log.d(TAG, "[应用] ✅ AdMob SDK 初始化完成")
                }
            } catch (e: Exception) {
                Log.e(TAG, "[应用] ❌ AdMob SDK 初始化异常", e)
            }
        }
    }
}
