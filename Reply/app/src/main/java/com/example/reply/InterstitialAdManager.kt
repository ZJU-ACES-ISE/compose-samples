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

import android.app.Activity
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

/**
 * 插页式广告管理器
 * 
 * 负责加载和显示插页式广告，确保：
 * 1. 避免重复加载
 * 2. 妥善处理加载回调
 * 3. 在所有路径中清空广告引用
 * 4. 提供可调试的错误信息
 * 
 * 使用说明：
 * 1. 在合适的业务触发点调用 loadAd() 加载广告
 * 2. 在合适的时机调用 showAd() 显示广告
 * 3. 如果广告未准备好，showAd() 会返回 false，应继续正常流程
 * 
 * TODO: 替换示例广告位 ID
 * - 当前使用的是 Google 测试广告位 ID: ca-app-pub-3940256099942544/1033173712
 * - 在 AdMob 控制台创建插页式广告单元后，替换为您的实际广告位 ID
 * - 格式：ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX
 */
class InterstitialAdManager private constructor() {

    companion object {
        private const val TAG = "InterstitialAdManager"
        
        // TODO: 替换为您的实际插页式广告位 ID
        // 当前为 Google 测试广告位 ID，仅用于开发和测试
        private const val AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
        
        @Volatile
        private var INSTANCE: InterstitialAdManager? = null

        fun getInstance(): InterstitialAdManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: InterstitialAdManager().also { INSTANCE = it }
            }
        }
    }

    private var interstitialAd: InterstitialAd? = null
    private var isLoadingAd = false
    private var onAdLoadedCallback: (() -> Unit)? = null
    private var onAdDismissedCallback: (() -> Unit)? = null

    /**
     * 设置广告加载完成回调
     * 
     * @param callback 当广告加载完成时调用的回调函数
     */
    fun setOnAdLoadedCallback(callback: (() -> Unit)?) {
        onAdLoadedCallback = callback
    }

    /**
     * 设置广告关闭回调
     * 
     * @param callback 当广告关闭时调用的回调函数
     */
    fun setOnAdDismissedCallback(callback: (() -> Unit)?) {
        onAdDismissedCallback = callback
    }

    /**
     * 加载插页式广告
     * 
     * 注意：避免重复加载。如果已有广告正在加载或已加载，则不会重复加载。
     * 
     * @param activity 当前 Activity（用于创建 AdRequest）
     */
    fun loadAd(activity: Activity) {
        // 如果已有广告或正在加载，则不重复加载
        if (interstitialAd != null || isLoadingAd) {
            Log.d(TAG, "Ad already loaded or loading. Skipping load request.")
            return
        }

        isLoadingAd = true
        Log.d(TAG, "Loading interstitial ad...")

        val adRequest = AdRequest.Builder().build()

        InterstitialAd.load(
            activity,
            AD_UNIT_ID,
            adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    Log.d(TAG, "Interstitial ad loaded successfully")
                    interstitialAd = ad
                    isLoadingAd = false

                    // 通知广告加载完成
                    onAdLoadedCallback?.invoke()

                    // 设置全屏内容回调，处理广告显示生命周期
                    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdDismissedFullScreenContent() {
                            Log.d(TAG, "Ad dismissed full screen content")
                            // 广告关闭后，清空引用以便下次加载
                            interstitialAd = null
                            // 执行广告关闭回调
                            onAdDismissedCallback?.invoke()
                            // 清空回调，避免重复调用
                            onAdDismissedCallback = null
                        }

                        override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                            Log.e(TAG, "Ad failed to show full screen content: ${adError.message}, " +
                                    "Error code: ${adError.code}, " +
                                    "Error domain: ${adError.domain}, " +
                                    "Cause: ${adError.cause}")
                            // 显示失败后，清空引用以便下次加载
                            interstitialAd = null
                        }

                        override fun onAdShowedFullScreenContent() {
                            Log.d(TAG, "Ad showed full screen content")
                        }

                        override fun onAdImpression() {
                            Log.d(TAG, "Ad impression recorded")
                        }

                        override fun onAdClicked() {
                            Log.d(TAG, "Ad clicked")
                        }
                    }
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    Log.e(TAG, "Failed to load interstitial ad: ${loadAdError.message}, " +
                            "Error code: ${loadAdError.code}, " +
                            "Error domain: ${loadAdError.domain}, " +
                            "Response info: ${loadAdError.responseInfo}, " +
                            "Cause: ${loadAdError.cause}")
                    isLoadingAd = false
                    interstitialAd = null

                    // 根据错误代码提供更详细的调试信息
                    when (loadAdError.code) {
                        AdRequest.ERROR_CODE_NETWORK_ERROR -> {
                            Log.e(TAG, "Network error - check internet connection")
                        }
                        AdRequest.ERROR_CODE_NO_FILL -> {
                            Log.e(TAG, "No fill - ad request successful but no ad available")
                        }
                        AdRequest.ERROR_CODE_INTERNAL_ERROR -> {
                            Log.e(TAG, "Internal error - invalid ad request")
                        }
                        AdRequest.ERROR_CODE_INVALID_REQUEST -> {
                            Log.e(TAG, "Invalid request - ad unit ID may be incorrect")
                        }
                        else -> {
                            Log.e(TAG, "Unknown error code: ${loadAdError.code}")
                        }
                    }
                }
            }
        )
    }

    /**
     * 显示插页式广告
     * 
     * @param activity 当前 Activity（用于显示广告）
     * @return true 如果广告已显示，false 如果广告未准备好
     */
    fun showAd(activity: Activity): Boolean {
        val ad = interstitialAd
        return if (ad != null) {
            Log.d(TAG, "Showing interstitial ad")
            ad.show(activity)
            true
        } else {
            Log.d(TAG, "Interstitial ad not ready. Cannot show ad.")
            false
        }
    }

    /**
     * 检查广告是否已准备好
     */
    fun isAdReady(): Boolean {
        return interstitialAd != null
    }

    /**
     * 清空当前广告引用（用于重置状态）
     */
    fun clearAd() {
        Log.d(TAG, "Clearing interstitial ad reference")
        interstitialAd = null
        isLoadingAd = false
    }
}

