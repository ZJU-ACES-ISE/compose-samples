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

package com.example.jetnews.ads

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

/**
 * 管理插页式广告的加载和显示
 *
 * 避免重复加载，妥善处理回调，并在所有路径中清空广告引用。
 */
class InterstitialAdManager private constructor() {
    private var interstitialAd: InterstitialAd? = null
    private var isLoadingAd = false
    private var onAdDismissedCallback: (() -> Unit)? = null
    private var onAdLoadedCallbacks = mutableListOf<() -> Unit>()
    private val handler = Handler(Looper.getMainLooper())

    companion object {
        private const val TAG = "AdMob:Interstitial"
        // Logcat 搜索关键字: AdMob:Interstitial

        // TODO: 替换为您的实际插页式广告单元 ID
        // 当前使用的是 Google 测试广告单元 ID
        private const val AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"

        @Volatile
        private var instance: InterstitialAdManager? = null

        fun getInstance(): InterstitialAdManager {
            return instance ?: synchronized(this) {
                instance ?: InterstitialAdManager().also { instance = it }
            }
        }
    }

    /**
     * 加载插页式广告
     *
     * 如果广告已经在加载中或已加载，则不会重复加载。
     *
     * @param activity 用于加载广告的 Activity
     */
    fun loadAd(activity: Activity) {
        Log.d(TAG, "[LIFECYCLE] loadAd() called - AD_UNIT_ID: $AD_UNIT_ID")
        
        // 如果广告已加载或正在加载，则不重复加载
        if (interstitialAd != null || isLoadingAd) {
            val state = when {
                interstitialAd != null -> "already loaded"
                isLoadingAd -> "already loading"
                else -> "unknown"
            }
            Log.w(TAG, "[LIFECYCLE] loadAd() skipped - Ad $state")
            return
        }

        // 检查是否可以请求广告（需要用户同意）
        val canRequest = GoogleMobileAdsConsentManager.getInstance().canRequestAds()
        if (!canRequest) {
            Log.w(TAG, "[LIFECYCLE] loadAd() blocked - User consent not obtained")
            return
        }

        Log.d(TAG, "[LIFECYCLE] loadAd() starting - Requesting ad from AdMob")
        isLoadingAd = true
        val adRequest = AdRequest.Builder().build()

        InterstitialAd.load(
            activity,
            AD_UNIT_ID,
            adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    Log.i(TAG, "[LIFECYCLE] onAdLoaded() - Ad loaded successfully")
                    Log.d(TAG, "[LIFECYCLE] Ad details - AD_UNIT_ID: $AD_UNIT_ID, ResponseInfo: ${ad.responseInfo?.responseId}")
                    interstitialAd = ad
                    isLoadingAd = false

                    // 通知所有等待广告加载的回调
                    synchronized(onAdLoadedCallbacks) {
                        Log.d(TAG, "[LIFECYCLE] Notifying ${onAdLoadedCallbacks.size} waiting callbacks")
                        onAdLoadedCallbacks.forEach { it.invoke() }
                        onAdLoadedCallbacks.clear()
                    }

                    // 设置全屏内容回调
                    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdDismissedFullScreenContent() {
                            Log.i(TAG, "[LIFECYCLE] onAdDismissedFullScreenContent() - User dismissed ad")
                            interstitialAd = null
                            Log.d(TAG, "[LIFECYCLE] Ad reference cleared after dismissal")
                            // 执行广告关闭后的回调（用于预加载下一个广告）
                            onAdDismissedCallback?.invoke()
                            onAdDismissedCallback = null
                        }

                        override fun onAdFailedToShowFullScreenContent(error: AdError) {
                            Log.e(TAG, "[LIFECYCLE] onAdFailedToShowFullScreenContent() - Failed to show")
                            Log.e(TAG, "[ERROR] Error code: ${error.code}, Error domain: ${error.domain}, Message: ${error.message}")
                            Log.e(TAG, "[ERROR] Cause: ${error.cause?.message ?: "N/A"}")
                            interstitialAd = null
                            Log.d(TAG, "[LIFECYCLE] Ad reference cleared after show failure")
                        }

                        override fun onAdShowedFullScreenContent() {
                            Log.i(TAG, "[LIFECYCLE] onAdShowedFullScreenContent() - Ad displayed to user")
                            // 广告显示后立即清空引用，避免重复显示
                            interstitialAd = null
                            Log.d(TAG, "[LIFECYCLE] Ad reference cleared after show (preventing duplicate shows)")
                        }

                        override fun onAdClicked() {
                            Log.i(TAG, "[LIFECYCLE] onAdClicked() - User clicked on ad")
                        }

                        override fun onAdImpression() {
                            Log.i(TAG, "[LIFECYCLE] onAdImpression() - Ad impression recorded by AdMob")
                        }
                    }
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.e(TAG, "[LIFECYCLE] onAdFailedToLoad() - Ad load failed")
                    Log.e(TAG, "[ERROR] Error code: ${error.code}, Error domain: ${error.domain}")
                    Log.e(TAG, "[ERROR] Error message: ${error.message}")
                    Log.e(TAG, "[ERROR] ResponseInfo: ${error.responseInfo?.responseId ?: "N/A"}")
                    error.cause?.let {
                        Log.e(TAG, "[ERROR] Cause: ${it.message}")
                    }
                    Log.e(TAG, "[ERROR] AD_UNIT_ID: $AD_UNIT_ID")
                    interstitialAd = null
                    isLoadingAd = false
                    
                    // 清除所有等待的回调（广告加载失败）
                    synchronized(onAdLoadedCallbacks) {
                        Log.w(TAG, "[LIFECYCLE] Clearing ${onAdLoadedCallbacks.size} waiting callbacks due to load failure")
                        onAdLoadedCallbacks.clear()
                    }
                    
                    Log.d(TAG, "[LIFECYCLE] Ad reference cleared, loading flag reset")
                }
            },
        )
    }

    /**
     * 显示插页式广告
     *
     * 如果广告未准备好，则返回 false 并继续正常流程。
     * 注意：每个插页式广告对象只能显示一次，显示后会自动清空引用。
     *
     * @param activity 用于显示广告的 Activity
     * @param onDismissed 广告关闭后的回调（可选，用于预加载下一个广告）
     * @return true 如果广告已显示，false 如果广告未准备好
     */
    fun showAd(activity: Activity, onDismissed: (() -> Unit)? = null): Boolean {
        Log.d(TAG, "[LIFECYCLE] showAd() called - Activity: ${activity.javaClass.simpleName}")
        val ad = interstitialAd
        return if (ad != null) {
            Log.i(TAG, "[LIFECYCLE] showAd() - Ad is ready, calling show()")
            Log.d(TAG, "[IMPORTANT] Note: Each InterstitialAd can only be shown once!")
            
            // 保存回调，在广告关闭时执行
            onAdDismissedCallback = onDismissed
            
            try {
                ad.show(activity)
                Log.i(TAG, "[LIFECYCLE] showAd() - show() called successfully")
                // 注意：广告引用会在 onAdShowedFullScreenContent() 中清空
                true
            } catch (e: Exception) {
                Log.e(TAG, "[ERROR] showAd() - Exception while showing ad: ${e.message}")
                Log.e(TAG, "[ERROR] Exception stack trace", e)
                interstitialAd = null
                onAdDismissedCallback = null
                false
            }
        } else {
            Log.w(TAG, "[LIFECYCLE] showAd() - Ad is not ready (ad=null, isLoading=$isLoadingAd)")
            Log.w(TAG, "[IMPORTANT] Cannot show ad - must load a new ad first!")
            false
        }
    }

    /**
     * 检查广告是否已准备好显示
     *
     * @return true 如果广告已准备好，false 否则
     */
    fun isAdReady(): Boolean {
        val ready = interstitialAd != null
        Log.v(TAG, "[LIFECYCLE] isAdReady() - Result: $ready (ad=${interstitialAd != null}, isLoading=$isLoadingAd)")
        return ready
    }

    /**
     * 检查广告是否正在加载
     *
     * @return true 如果广告正在加载，false 否则
     */
    fun isAdLoading(): Boolean {
        return isLoadingAd
    }

    /**
     * 等待广告加载完成（最多等待指定时间）
     *
     * @param activity 用于加载广告的 Activity（如果广告还没开始加载）
     * @param maxWaitTimeMs 最大等待时间（毫秒），默认 3000ms
     * @param onReady 广告准备好时的回调
     * @param onTimeout 超时时的回调（可选）
     */
    fun waitForAdReady(
        activity: Activity,
        maxWaitTimeMs: Long = 3000,
        onReady: () -> Unit,
        onTimeout: (() -> Unit)? = null,
    ) {
        Log.d(TAG, "[LIFECYCLE] waitForAdReady() called - maxWaitTime: ${maxWaitTimeMs}ms")
        
        // 如果广告已经准备好，立即执行回调
        if (interstitialAd != null) {
            Log.d(TAG, "[LIFECYCLE] Ad already ready, executing callback immediately")
            onReady()
            return
        }

        // 如果广告还没开始加载，立即开始加载
        if (!isLoadingAd) {
            Log.d(TAG, "[LIFECYCLE] Ad not loading, starting load now")
            loadAd(activity)
        } else {
            Log.d(TAG, "[LIFECYCLE] Ad already loading, waiting for completion")
        }

        // 添加回调到等待列表
        var callbackExecuted = false
        synchronized(onAdLoadedCallbacks) {
            onAdLoadedCallbacks.add {
                if (!callbackExecuted) {
                    callbackExecuted = true
                    Log.d(TAG, "[LIFECYCLE] Ad ready callback executed")
                    onReady()
                }
            }
        }

        // 设置超时
        handler.postDelayed({
            if (!callbackExecuted) {
                callbackExecuted = true
                Log.w(TAG, "[LIFECYCLE] waitForAdReady() timeout after ${maxWaitTimeMs}ms")
                synchronized(onAdLoadedCallbacks) {
                    onAdLoadedCallbacks.removeAll { true }
                }
                onTimeout?.invoke()
            }
        }, maxWaitTimeMs)
    }

    /**
     * 清空当前广告引用（用于测试或重置）
     */
    fun clearAd() {
        Log.d(TAG, "[LIFECYCLE] clearAd() - Clearing ad reference and resetting loading flag")
        interstitialAd = null
        isLoadingAd = false
        Log.d(TAG, "[LIFECYCLE] clearAd() - Ad cleared successfully")
    }
}

