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

package com.example.reply.ui.ads

import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.VideoOptions
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions

private const val TAG = "NativeAdManager"

/**
 * 原生广告管理器
 * 负责加载和管理原生广告
 */
class NativeAdManager(private val context: Context) {

    private var currentNativeAd: NativeAd? = null
    private var isLoading = false
    private var isInitialized = false

    /**
     * 初始化 AdMob SDK
     */
    fun initialize(onInitialized: (() -> Unit)? = null) {
        if (isInitialized) {
            Log.d(TAG, "AdMob SDK 已经初始化")
            onInitialized?.invoke()
            return
        }

        Log.d(TAG, "开始初始化 AdMob SDK")
        // MobileAds.initialize 在主线程调用，回调也在主线程执行
        MobileAds.initialize(context) { initializationStatus ->
            val statusMap = initializationStatus.adapterStatusMap
            for (adapterClass in statusMap.keys) {
                val status = statusMap[adapterClass]
                Log.d(
                    TAG,
                    "Adapter: $adapterClass, Status: ${status?.initializationState}, " +
                        "Description: ${status?.description}"
                )
            }
            isInitialized = true
            Log.d(TAG, "AdMob SDK 初始化完成")
            onInitialized?.invoke()
        }
    }

    /**
     * 加载原生广告
     *
     * @param adUnitId 广告单元 ID（测试 ID: "ca-app-pub-3940256099942544/2247696110"）
     * @param onAdLoaded 广告加载成功回调
     * @param onAdFailedToLoad 广告加载失败回调
     */
    fun loadNativeAd(
        adUnitId: String,
        onAdLoaded: (NativeAd) -> Unit,
        onAdFailedToLoad: ((LoadAdError) -> Unit)? = null
    ) {
        Log.d(TAG, "========== loadNativeAd 被调用 ==========")
        Log.d(TAG, "adUnitId: $adUnitId")
        Log.d(TAG, "isLoading: $isLoading")
        Log.d(TAG, "isInitialized: $isInitialized")
        
        // 检查是否可以请求广告（如果合规未完成，仍然尝试加载，让 AdMob SDK 处理）
        val consentManager = GoogleMobileAdsConsentManager.getInstance()
        val canRequest = consentManager.canRequestAds
        Log.d(TAG, "加载原生广告，合规状态: canRequestAds=$canRequest")
        
        // 注意：即使合规检查未完成，也尝试加载广告
        // 在测试环境中，AdMob 通常会允许请求

        if (isLoading) {
            Log.d(TAG, "广告正在加载中，跳过重复请求")
            return
        }

        if (!isInitialized) {
            Log.w(TAG, "AdMob SDK 尚未初始化，先初始化再加载广告")
            initialize {
                Log.d(TAG, "初始化完成回调执行，重新调用 loadNativeAd")
                loadNativeAd(adUnitId, onAdLoaded, onAdFailedToLoad)
            }
            return
        }

        // 销毁旧广告
        currentNativeAd?.destroy()
        currentNativeAd = null

        isLoading = true
        Log.d(TAG, "开始创建 AdLoader，adUnitId: $adUnitId")

        val adLoader = AdLoader.Builder(context, adUnitId)
            .also { 
                Log.d(TAG, "AdLoader.Builder 创建完成") 
            }
            .forNativeAd { nativeAd ->
                isLoading = false
                Log.d(TAG, "原生广告加载成功")
                
                // 如果 Activity 已销毁，立即销毁广告
                if (context is android.app.Activity && context.isDestroyed) {
                    Log.w(TAG, "Activity 已销毁，销毁广告")
                    nativeAd.destroy()
                    return@forNativeAd
                }

                currentNativeAd = nativeAd
                onAdLoaded(nativeAd)
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    isLoading = false
                    Log.e(
                        TAG,
                        "原生广告加载失败: code=${loadAdError.code}, " +
                            "message=${loadAdError.message}, " +
                            "domain=${loadAdError.domain}"
                    )
                    onAdFailedToLoad?.invoke(loadAdError)
                }

                override fun onAdClicked() {
                    Log.d(TAG, "原生广告被点击")
                }

                override fun onAdImpression() {
                    Log.d(TAG, "原生广告展示")
                }
            })
            .withNativeAdOptions(
                NativeAdOptions.Builder()
                    .setVideoOptions(
                        VideoOptions.Builder()
                            .setStartMuted(true) // 视频广告静音开始
                            .build()
                    )
                    .setRequestMultipleImages(false) // 只请求单张图片
                    .build()
            )
            .build()

        val adRequest = AdRequest.Builder().build()
        Log.d(TAG, "开始调用 adLoader.loadAd()")
        adLoader.loadAd(adRequest)
        Log.d(TAG, "adLoader.loadAd() 调用完成")
    }

    /**
     * 获取当前加载的广告
     */
    fun getCurrentNativeAd(): NativeAd? = currentNativeAd

    /**
     * 销毁当前广告
     */
    fun destroy() {
        Log.d(TAG, "销毁原生广告")
        currentNativeAd?.destroy()
        currentNativeAd = null
        isLoading = false
    }
}

