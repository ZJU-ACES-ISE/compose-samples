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

import android.content.Context
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import com.example.jetnews.R
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.VideoController
import com.google.android.gms.ads.VideoOptions
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 管理原生广告的加载和显示
 */
class NativeAdManager(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var currentNativeAd: NativeAd? = null
    private var isInitialized = false

    companion object {
        private const val TAG = "AdMob:NativeAdManager"
        // 测试广告单元 ID，发布前需要替换为实际 ID
        private const val TEST_AD_UNIT_ID = "ca-app-pub-3940256099942544/2247696110"
    }

    /**
     * 初始化 AdMob SDK
     */
    fun initialize(onInitialized: () -> Unit = {}) {
        if (isInitialized) {
            Log.d(TAG, "[生命周期] SDK 已初始化，跳过重复初始化")
            onInitialized()
            return
        }

        Log.d(TAG, "[初始化] 开始初始化 AdMob SDK")
        scope.launch(Dispatchers.IO) {
            try {
                MobileAds.initialize(context) { initializationStatus ->
                    Log.d(TAG, "[初始化] ✅ SDK 初始化成功")
                    Log.d(TAG, "[初始化] 适配器状态: ${initializationStatus.adapterStatusMap}")
                    isInitialized = true
                    onInitialized()
                }
            } catch (e: Exception) {
                Log.e(TAG, "[初始化] ❌ SDK 初始化失败", e)
                onInitialized()
            }
        }
    }

    /**
     * 加载原生广告
     *
     * @param adUnitId 广告单元 ID，如果为 null 则使用测试 ID
     * @param onAdLoaded 广告加载成功回调
     * @param onAdFailed 广告加载失败回调
     */
    fun loadNativeAd(
        adUnitId: String? = null,
        onAdLoaded: (NativeAd) -> Unit,
        onAdFailed: (String) -> Unit = {},
    ) {
        val finalAdUnitId = adUnitId ?: TEST_AD_UNIT_ID
        Log.d(TAG, "[加载] 开始加载原生广告，广告单元 ID: $finalAdUnitId")

        if (!isInitialized) {
            Log.d(TAG, "[加载] SDK 未初始化，先初始化 SDK")
            initialize {
                loadNativeAd(adUnitId, onAdLoaded, onAdFailed)
            }
            return
        }

        // 销毁旧广告
        if (currentNativeAd != null) {
            Log.d(TAG, "[生命周期] 销毁旧广告")
            currentNativeAd?.destroy()
            currentNativeAd = null
        }

        val adLoader = AdLoader.Builder(context, finalAdUnitId)
            .forNativeAd { nativeAd ->
                // 检查 Activity 是否已销毁
                if (context is android.app.Activity && context.isDestroyed) {
                    Log.w(TAG, "[加载] ⚠️ Activity 已销毁，立即销毁广告")
                    nativeAd.destroy()
                    return@forNativeAd
                }

                currentNativeAd = nativeAd
                Log.d(TAG, "[加载] ✅ 原生广告加载成功")
                Log.d(TAG, "[加载] 广告标题: ${nativeAd.headline}")
                Log.d(TAG, "[加载] 广告主: ${nativeAd.advertiser}")
                Log.d(TAG, "[加载] 行动号召: ${nativeAd.callToAction}")
                Log.d(TAG, "[加载] 是否有视频: ${nativeAd.mediaContent?.hasVideoContent() == true}")
                onAdLoaded(nativeAd)
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    val errorCode = loadAdError.code
                    val errorDomain = loadAdError.domain
                    val errorMessage = loadAdError.message
                    val cause = loadAdError.cause
                    Log.e(TAG, "[加载] ❌ 原生广告加载失败")
                    Log.e(TAG, "[加载] 错误代码: $errorCode")
                    Log.e(TAG, "[加载] 错误域: $errorDomain")
                    Log.e(TAG, "[加载] 错误消息: $errorMessage")
                    if (cause != null) {
                        Log.e(TAG, "[加载] 错误原因: ${cause.message}")
                    }
                    val fullErrorMessage = "加载失败 [代码:$errorCode, 域:$errorDomain]: $errorMessage"
                    onAdFailed(fullErrorMessage)
                }

                override fun onAdClicked() {
                    Log.d(TAG, "[交互] 👆 用户点击了广告")
                }

                override fun onAdImpression() {
                    Log.d(TAG, "[显示] 📊 广告展示已记录（Impression）")
                }

                override fun onAdOpened() {
                    Log.d(TAG, "[交互] 🔓 广告已打开")
                }

                override fun onAdClosed() {
                    Log.d(TAG, "[交互] 🔒 广告已关闭")
                }
            })
            .withNativeAdOptions(
                NativeAdOptions.Builder()
                    .setVideoOptions(
                        VideoOptions.Builder()
                            .setStartMuted(true)
                            .build(),
                    )
                    .build(),
            )
            .build()

        Log.d(TAG, "[加载] 发送广告请求")
        adLoader.loadAd(AdRequest.Builder().build())
    }

    /**
     * 填充原生广告视图
     *
     * @param nativeAd 原生广告对象
     * @param nativeAdView 原生广告视图容器
     */
    fun populateNativeAdView(nativeAd: NativeAd, nativeAdView: NativeAdView) {
        Log.d(TAG, "[视图] 开始填充原生广告视图")

        // 获取布局中的视图
        val headlineView = nativeAdView.findViewById<TextView>(R.id.ad_headline)
        val bodyView = nativeAdView.findViewById<TextView>(R.id.ad_body)
        val callToActionView = nativeAdView.findViewById<Button>(R.id.ad_call_to_action)
        val iconView = nativeAdView.findViewById<ImageView>(R.id.ad_app_icon)
        val mediaView = nativeAdView.findViewById<MediaView>(R.id.ad_media)
        val advertiserView = nativeAdView.findViewById<TextView>(R.id.ad_advertiser)
        val starRatingView = nativeAdView.findViewById<RatingBar>(R.id.ad_stars)
        val storeView = nativeAdView.findViewById<TextView>(R.id.ad_store)
        val priceView = nativeAdView.findViewById<TextView>(R.id.ad_price)

        Log.d(TAG, "[视图] 视图组件检查 - 标题:${headlineView != null}, 正文:${bodyView != null}, CTA:${callToActionView != null}, 图标:${iconView != null}, 媒体:${mediaView != null}")

        // 设置标题
        headlineView?.text = nativeAd.headline
        nativeAdView.setHeadlineView(headlineView)

        // 设置正文
        bodyView?.text = nativeAd.body
        nativeAdView.setBodyView(bodyView)

        // 设置行动号召按钮
        callToActionView?.text = nativeAd.callToAction
        nativeAdView.setCallToActionView(callToActionView)

        // 设置应用图标
        if (nativeAd.icon == null) {
            Log.d(TAG, "[视图] 应用图标为空，隐藏图标视图")
            iconView?.visibility = View.GONE
        } else {
            Log.d(TAG, "[视图] 设置应用图标")
            iconView?.visibility = View.VISIBLE
            iconView?.setImageDrawable(nativeAd.icon?.drawable)
            nativeAdView.setIconView(iconView)
        }

        // 设置媒体视图（必需）
        if (mediaView != null) {
            Log.d(TAG, "[视图] 设置媒体视图")
            nativeAdView.setMediaView(mediaView)
        } else {
            Log.w(TAG, "[视图] ⚠️ MediaView 为空，这是必需的组件")
        }

        // 设置广告主
        advertiserView?.text = nativeAd.advertiser
        nativeAdView.setAdvertiserView(advertiserView)
        Log.d(TAG, "[视图] 广告主: ${nativeAd.advertiser}")

        // 设置评分
        if (nativeAd.starRating == null) {
            Log.d(TAG, "[视图] 评分为空，隐藏评分视图")
            starRatingView?.visibility = View.GONE
        } else {
            Log.d(TAG, "[视图] 设置评分: ${nativeAd.starRating}")
            starRatingView?.visibility = View.VISIBLE
            starRatingView?.rating = nativeAd.starRating!!.toFloat()
            nativeAdView.setStarRatingView(starRatingView)
        }

        // 设置商店名称
        storeView?.text = nativeAd.store
        nativeAdView.setStoreView(storeView)
        Log.d(TAG, "[视图] 商店: ${nativeAd.store}")

        // 设置价格
        priceView?.text = nativeAd.price
        nativeAdView.setPriceView(priceView)
        Log.d(TAG, "[视图] 价格: ${nativeAd.price}")

        // 处理视频广告
        val videoController = nativeAd.mediaContent?.videoController
        if (videoController != null && videoController.hasVideoContent()) {
            Log.d(TAG, "[视频] 检测到视频广告，设置视频生命周期回调")
            videoController.videoLifecycleCallbacks = object : VideoController.VideoLifecycleCallbacks() {
                override fun onVideoStart() {
                    Log.d(TAG, "[视频] ▶️ 视频开始播放")
                }

                override fun onVideoPlay() {
                    Log.d(TAG, "[视频] ▶️ 视频正在播放")
                }

                override fun onVideoEnd() {
                    Log.d(TAG, "[视频] ⏹️ 视频播放结束")
                }

                override fun onVideoMute(isMuted: Boolean) {
                    Log.d(TAG, "[视频] ${if (isMuted) "🔇 视频静音" else "🔊 视频取消静音"}")
                }
            }
        } else {
            Log.d(TAG, "[视频] 非视频广告或视频控制器不可用")
        }

        // 绑定广告到视图
        Log.d(TAG, "[视图] 绑定广告到 NativeAdView")
        nativeAdView.setNativeAd(nativeAd)
        Log.d(TAG, "[视图] ✅ 原生广告视图填充完成")
    }

    /**
     * 销毁当前广告
     */
    fun destroy() {
        if (currentNativeAd != null) {
            Log.d(TAG, "[生命周期] 🗑️ 销毁当前广告")
            currentNativeAd?.destroy()
            currentNativeAd = null
        } else {
            Log.d(TAG, "[生命周期] 没有需要销毁的广告")
        }
    }
}

