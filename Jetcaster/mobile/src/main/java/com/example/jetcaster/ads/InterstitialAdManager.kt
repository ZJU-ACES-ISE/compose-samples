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

package com.example.jetcaster.ads

import android.app.Activity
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
 * 采用 InterstitialAd.load 加载插页式广告，避免重复加载，
 * 妥善处理 InterstitialAdLoadCallback，并输出可调试的错误信息。
 * 在 FullScreenContentCallback 的所有路径中清空广告引用。
 */
class InterstitialAdManager private constructor() {
    
    private var interstitialAd: InterstitialAd? = null
    private var isLoading = false
    
    companion object {
        private const val TAG = "InterstitialAd"
        
        // TODO: 替换为您的实际插页式广告位 ID
        // 测试广告位 ID：ca-app-pub-3940256099942544/1033173712
        private const val AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
        
        @Volatile
        private var INSTANCE: InterstitialAdManager? = null
        
        fun getInstance(): InterstitialAdManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: InterstitialAdManager().also { INSTANCE = it }
            }
        }
    }
    
    /**
     * 加载插页式广告
     * 避免重复加载：如果正在加载或已加载，则不重复加载
     */
    fun loadAd(activity: Activity) {
        // 检查是否已加载或正在加载
        if (interstitialAd != null || isLoading) {
            Log.d(TAG, "Ad already loaded or loading, skipping load request")
            return
        }
        
        // 检查是否可以请求广告（UMP 同意流程）
        val consentManager = GoogleMobileAdsConsentManager.getInstance()
        if (!consentManager.canRequestAds()) {
            Log.w(TAG, "Cannot request ads: UMP consent not obtained")
            return
        }
        
        isLoading = true
        
        val adRequest = AdRequest.Builder().build()
        
        InterstitialAd.load(
            activity,
            AD_UNIT_ID,
            adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    Log.d(TAG, "Interstitial ad loaded successfully")
                    interstitialAd = ad
                    isLoading = false
                    
                    // 设置全屏内容回调
                    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdDismissedFullScreenContent() {
                            Log.d(TAG, "Ad dismissed full screen content")
                            // 在所有路径中清空广告引用
                            interstitialAd = null
                            // 可以在这里预加载下一个广告
                            loadAd(activity)
                        }
                        
                        override fun onAdFailedToShowFullScreenContent(error: AdError) {
                            Log.e(TAG, "Ad failed to show full screen content: ${error.message} (code: ${error.code})")
                            // 在所有路径中清空广告引用
                            interstitialAd = null
                        }
                        
                        override fun onAdShowedFullScreenContent() {
                            Log.d(TAG, "Ad showed full screen content")
                            // 清空引用，避免重复显示
                            interstitialAd = null
                        }
                        
                        override fun onAdClicked() {
                            Log.d(TAG, "Ad clicked")
                        }
                        
                        override fun onAdImpression() {
                            Log.d(TAG, "Ad impression recorded")
                        }
                    }
                }
                
                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    // 输出可调试的错误信息
                    val errorCode = loadAdError.code
                    val errorDomain = loadAdError.domain
                    val errorMessage = loadAdError.message
                    val responseInfo = loadAdError.responseInfo
                    
                    Log.e(TAG, "Interstitial ad failed to load: $errorMessage (code: $errorCode, domain: $errorDomain)")
                    Log.e(TAG, "Response info: $responseInfo")
                    
                    interstitialAd = null
                    isLoading = false
                }
            }
        )
    }
    
    /**
     * 显示插页式广告
     * 若广告未准备好则恢复正常流程
     * 
     * @param activity 显示广告的 Activity
     * @param onAdNotReady 当广告未准备好时的回调
     */
    fun showAd(activity: Activity, onAdNotReady: (() -> Unit)? = null) {
        val ad = interstitialAd
        if (ad != null) {
            ad.show(activity)
        } else {
            Log.d(TAG, "Interstitial ad not ready, resuming normal flow")
            onAdNotReady?.invoke()
        }
    }
    
    /**
     * 检查广告是否已准备好
     */
    fun isAdReady(): Boolean {
        return interstitialAd != null
    }
    
    /**
     * 清空当前广告引用（用于测试或重置）
     */
    fun clearAd() {
        interstitialAd = null
        isLoading = false
    }
}

