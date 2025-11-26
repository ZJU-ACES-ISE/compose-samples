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

package com.example.reply.ui

import android.app.Activity
import android.app.Application
import android.util.Log
import com.example.reply.ui.ads.GoogleMobileAdsConsentManager
import com.google.android.gms.ads.MobileAds

private const val TAG = "OpenAdLifecycle"

class ReplyApplication : Application() {

    val appOpenAdManager: AppOpenAdManager by lazy {
        Log.d(TAG, "ReplyApplication: Initializing AppOpenAdManager")
        AppOpenAdManager(this)
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "ReplyApplication: onCreate")
        
        // 初始化 AdMob SDK
        MobileAds.initialize(this) { initializationStatus ->
            val statusMap = initializationStatus.adapterStatusMap
            for (adapterClass in statusMap.keys) {
                val status = statusMap[adapterClass]
                Log.d(
                    TAG,
                    "AdMob Adapter: $adapterClass, Status: ${status?.initializationState}, " +
                        "Description: ${status?.description}"
                )
            }
            Log.d(TAG, "AdMob SDK 初始化完成")
        }
        
        // 注意：合规管理器需要在 Activity 中初始化，因为需要 Activity 上下文
        // 可以在 MainActivity 的 onCreate 中调用 GoogleMobileAdsConsentManager.getInstance().initialize(this)
        
        appOpenAdManager
    }

    fun showAdIfAvailable(activity: Activity, onAdDismissed: (() -> Unit)? = null) {
        appOpenAdManager.setCurrentActivity(activity)
        appOpenAdManager.showAdIfAvailable(activity, onAdDismissed)
    }
}

