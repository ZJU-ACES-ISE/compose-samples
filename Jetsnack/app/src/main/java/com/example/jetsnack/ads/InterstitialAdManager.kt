/*
 * Copyright 2020-2025 The Android Open Source Project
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

package com.example.jetsnack.ads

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
 * - 避免重复加载
 * - 妥善处理所有回调路径
 * - 在所有情况下清空广告引用
 * 
 * 使用说明：
 * 1. 在应用启动时调用 loadAd() 加载广告
 * 2. 在合适的业务触发点调用 show() 显示广告
 * 3. 如果广告未准备好，show() 会返回 false，应用应继续正常流程
 */
class InterstitialAdManager private constructor() {
    
    private var interstitialAd: InterstitialAd? = null
    private var isLoading = false
    private var onAdDismissedCallback: (() -> Unit)? = null
    private var lastActivity: Activity? = null // 保存最后一个 Activity，用于加载下一个广告
    
    companion object {
        private const val TAG = "InterstitialAdManager"
        
        // TODO: 替换为您的实际插页式广告位 ID
        // 测试广告位 ID：ca-app-pub-3940256099942544/1033173712
        // 生产环境请使用 AdMob 后台获取的真实广告位 ID
        private const val AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
        
        @Volatile
        private var instance: InterstitialAdManager? = null
        
        /**
         * 获取单例实例
         */
        fun getInstance(): InterstitialAdManager {
            return instance ?: synchronized(this) {
                instance ?: InterstitialAdManager().also { instance = it }
            }
        }
    }
    
    /**
     * 加载插页式广告
     * 
     * @param activity 当前 Activity（用于构建 AdRequest）
     * 
     * 注意：此方法会检查是否已有广告或正在加载，避免重复加载
     */
    fun loadAd(activity: Activity) {
        // 保存 Activity 引用，用于后续加载
        lastActivity = activity
        
        // 检查是否已有广告或正在加载
        if (interstitialAd != null || isLoading) {
            Log.d(TAG, "广告已存在或正在加载，跳过重复加载")
            return
        }
        
        isLoading = true
        Log.d(TAG, "开始加载插页式广告，广告位 ID: $AD_UNIT_ID")
        
        val adRequest = AdRequest.Builder().build()
        
        InterstitialAd.load(
            activity,
            AD_UNIT_ID,
            adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    Log.d(TAG, "插页式广告加载成功")
                    interstitialAd = ad
                    isLoading = false
                    
                    // 设置全屏内容回调
                    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdDismissedFullScreenContent() {
                            Log.d(TAG, "广告已关闭")
                            // 清空广告引用，允许加载下一个广告
                            interstitialAd = null
                            // 执行广告关闭回调
                            val callback = onAdDismissedCallback
                            onAdDismissedCallback = null
                            // 立即加载下一个广告，确保下次有广告可用
                            lastActivity?.let {
                                Log.d(TAG, "广告关闭后立即加载下一个广告")
                                loadAd(it)
                            }
                            callback?.invoke()
                        }
                        
                        override fun onAdFailedToShowFullScreenContent(error: AdError) {
                            Log.e(TAG, "广告显示失败: ${error.message} (错误代码: ${error.code})")
                            // 清空广告引用
                            interstitialAd = null
                            // 执行回调（广告显示失败时也需要执行导航）
                            val callback = onAdDismissedCallback
                            onAdDismissedCallback = null
                            // 立即加载下一个广告
                            lastActivity?.let {
                                Log.d(TAG, "广告显示失败后立即加载下一个广告")
                                loadAd(it)
                            }
                            callback?.invoke()
                        }
                        
                        override fun onAdShowedFullScreenContent() {
                            Log.d(TAG, "广告已显示")
                        }
                        
                        override fun onAdClicked() {
                            Log.d(TAG, "用户点击了广告")
                        }
                        
                        override fun onAdImpression() {
                            Log.d(TAG, "广告展示已记录")
                        }
                    }
                }
                
                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.e(
                        TAG,
                        "插页式广告加载失败: ${error.message} (错误代码: ${error.code}, " +
                            "响应码: ${error.responseInfo?.responseId})"
                    )
                    isLoading = false
                    // 注意：这里不清空 interstitialAd，因为它本来就是 null
                }
            }
        )
    }
    
    /**
     * 显示插页式广告
     * 
     * @param activity 当前 Activity
     * @param onAdDismissed 广告关闭时的回调（可选）
     * @return true 如果广告已显示，false 如果广告未准备好
     * 
     * 注意：如果广告未准备好，此方法会返回 false，应用应继续正常流程
     */
    fun show(activity: Activity, onAdDismissed: (() -> Unit)? = null): Boolean {
        val ad = interstitialAd
        return if (ad != null) {
            Log.d(TAG, "显示插页式广告")
            // 保存 Activity 引用和回调
            lastActivity = activity
            onAdDismissedCallback = onAdDismissed
            // 显示广告后立即开始加载下一个广告（预加载）
            ad.show(activity)
            // 立即开始加载下一个广告，这样即使当前广告还没关闭，也能提前准备好
            preloadNextAd(activity)
            true
        } else {
            Log.d(TAG, "插页式广告未准备好，无法显示")
            // 即使没有广告，也尝试加载一个，为下次做准备
            lastActivity = activity
            preloadNextAd(activity)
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
     * 预加载下一个广告（在显示当前广告后调用）
     */
    fun preloadNextAd(activity: Activity) {
        // 如果当前没有广告且未在加载，则加载新广告
        if (interstitialAd == null && !isLoading) {
            loadAd(activity)
        }
    }
}

