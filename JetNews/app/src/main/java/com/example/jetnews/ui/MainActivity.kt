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

package com.example.jetnews.ui

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import com.example.jetnews.JetnewsApplication
import com.example.jetnews.ads.GoogleMobileAdsConsentManager
import com.example.jetnews.ads.InterstitialAdManager

class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // 初始化 UMP 同意流程（仅在用户同意后才加载广告）
        initializeConsentAndAds()

        val appContainer = (application as JetnewsApplication).container
        setContent {
            val widthSizeClass = calculateWindowSizeClass(this).widthSizeClass
            JetnewsApp(appContainer, widthSizeClass)
        }
    }

    /**
     * 初始化用户同意流程，并在同意后预加载广告
     * 
     * 优化：应用启动时立即检查同意状态，如果已同意则立即加载第一个广告
     */
    private fun initializeConsentAndAds() {
        val TAG = "AdMob:MainActivity"
        // Logcat 搜索关键字: AdMob:MainActivity
        
        Log.d(TAG, "[LIFECYCLE] initializeConsentAndAds() called")
        val consentManager = GoogleMobileAdsConsentManager.getInstance()
        val adManager = InterstitialAdManager.getInstance()

        // TODO: 在生产环境中，将 isDebugMode 设置为 false
        // TODO: 将 testDeviceId 替换为您的实际测试设备 ID
        // 注意：在生产环境中应设置为 false
        val isDebugMode = true // 用于测试，生产环境应设置为 false
        val skipConsent = true // 设置为 true 以绕过用户同意请求（仅在调试模式下有效）
        val testDeviceId: String? = if (isDebugMode) {
            // 在调试模式下，可以从 logcat 获取测试设备 ID
            // 运行应用后查看 logcat，搜索 "Use RequestConfiguration.Builder().setTestDeviceIds"
            null // 设置为 null 以使用默认测试设备设置，或提供实际的测试设备 ID
        } else {
            null
        }

        Log.d(TAG, "[CONFIG] Starting consent flow - Debug mode: $isDebugMode, Skip consent: $skipConsent")
        consentManager.gatherConsent(
            activity = this,
            isDebugMode = isDebugMode,
            testDeviceId = testDeviceId,
            skipConsent = skipConsent,
        ) {
            // 同意流程完成后，检查是否可以加载广告
            Log.d(TAG, "[LIFECYCLE] Consent flow completed")
            val canRequestAds = consentManager.canRequestAds()
            Log.d(TAG, "[CONSENT] Can request ads: $canRequestAds")
            
            if (canRequestAds) {
                // 用户已同意，立即加载第一个广告
                Log.i(TAG, "[LIFECYCLE] User consented, loading first interstitial ad immediately")
                Log.d(TAG, "[LIFECYCLE] Preloading first ad on app start")
                adManager.loadAd(this)
            } else {
                Log.w(TAG, "[LIFECYCLE] Skipping ad preload - User consent not obtained")
            }
        }
        
        // 注意：gatherConsent() 会先检查现有同意状态
        // 如果用户之前已经同意过，同意流程会立即完成并触发回调
        // 这样第一个广告会在应用启动时尽快加载
    }
}
