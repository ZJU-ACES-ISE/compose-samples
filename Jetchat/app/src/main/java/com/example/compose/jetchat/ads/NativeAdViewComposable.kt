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

import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.compose.jetchat.R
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 可在 Compose 中使用的原生广告组件
 * 使用稳定的 key 和单例管理器确保广告只加载一次
 */
@Composable
fun NativeAdViewComposable(
    modifier: Modifier = Modifier,
    adUnitId: String = "ca-app-pub-3940256099942544/2247696110",
) {
    val context = LocalContext.current
    val nativeAdView = remember(adUnitId) { 
        android.view.LayoutInflater.from(context).inflate(
            R.layout.ad_unified,
            null
        ) as NativeAdView
    }
    
    val currentNativeAd = remember(adUnitId) { mutableStateOf<NativeAd?>(null) }
    val isAdLoaded = remember(adUnitId) { mutableStateOf(false) }

    // 初始化并加载广告（只执行一次）
    LaunchedEffect(adUnitId) {
        // 如果广告已加载，不再重新加载
        if (isAdLoaded.value) {
            Log.d("NativeAdView", "Ad already loaded, skipping reload")
            return@LaunchedEffect
        }

        try {
            withContext(Dispatchers.IO) {
                // 使用单例管理器确保 SDK 只初始化一次
                NativeAdManager.initialize(context) {
                    // SDK 初始化完成后加载广告
                    loadNativeAd(context, adUnitId) { nativeAd ->
                        // 检查是否已有广告，避免重复设置
                        if (!isAdLoaded.value) {
                            currentNativeAd.value?.destroy() // 销毁旧广告（如果有）
                            currentNativeAd.value = nativeAd
                            populateNativeAdView(nativeAdView, nativeAd)
                            isAdLoaded.value = true
                            Log.d("NativeAdView", "Ad loaded and displayed")
                        } else {
                            // 如果已加载，销毁新加载的广告
                            nativeAd.destroy()
                            Log.d("NativeAdView", "Ad already loaded, destroying duplicate")
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("NativeAdView", "Error loading ad", e)
        }
    }

    // 清理资源
    DisposableEffect(adUnitId) {
        onDispose {
            if (isAdLoaded.value) {
                currentNativeAd.value?.destroy()
                currentNativeAd.value = null
                isAdLoaded.value = false
                Log.d("NativeAdView", "Ad destroyed on dispose")
            }
        }
    }

    AndroidView(
        factory = { nativeAdView },
        modifier = modifier.fillMaxWidth(),
        update = { view ->
            // 如果广告已加载但视图被重新创建，重新填充
            // 检查视图是否已经有广告，如果没有且广告已加载，则重新填充
            if (isAdLoaded.value && currentNativeAd.value != null) {
                // 检查标题是否为空，如果为空说明视图可能被重置了
                val headlineView = view.findViewById<TextView>(R.id.ad_headline)
                if (headlineView?.text.isNullOrEmpty()) {
                    populateNativeAdView(view, currentNativeAd.value!!)
                }
            }
        }
    )
}

/**
 * 加载原生广告
 */
private fun loadNativeAd(
    context: android.content.Context,
    adUnitId: String,
    onAdLoaded: (NativeAd) -> Unit
) {
    val videoOptions = VideoOptions.Builder()
        .setStartMuted(true)
        .build()

    val adOptions = NativeAdOptions.Builder()
        .setVideoOptions(videoOptions)
        .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
        .build()

    val adLoader = AdLoader.Builder(context, adUnitId)
        .forNativeAd { nativeAd ->
            onAdLoaded(nativeAd)
        }
        .withAdListener(object : AdListener() {
            override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                val error = "Code: ${loadAdError.code}, Message: ${loadAdError.message}"
                Log.e("NativeAdView", "Failed to load native ad: $error")
            }

            override fun onAdClicked() {
                Log.d("NativeAdView", "Native ad clicked")
            }

            override fun onAdImpression() {
                Log.d("NativeAdView", "Native ad impression recorded")
            }
        })
        .withNativeAdOptions(adOptions)
        .build()

    val adRequest = AdRequest.Builder().build()
    adLoader.loadAd(adRequest)
}

/**
 * 填充原生广告视图
 */
private fun populateNativeAdView(adView: NativeAdView, nativeAd: NativeAd) {
    // 设置 MediaView
    val mediaView = adView.findViewById<MediaView>(R.id.ad_media)
    adView.mediaView = mediaView

    // 设置标题
    val headlineView = adView.findViewById<TextView>(R.id.ad_headline)
    headlineView.text = nativeAd.headline
    adView.headlineView = headlineView

    // 设置正文
    val bodyView = adView.findViewById<TextView>(R.id.ad_body)
    if (nativeAd.body == null) {
        bodyView.visibility = View.GONE
    } else {
        bodyView.visibility = View.VISIBLE
        bodyView.text = nativeAd.body
    }
    adView.bodyView = bodyView

    // 设置行动号召按钮
    val callToActionView = adView.findViewById<Button>(R.id.ad_call_to_action)
    if (nativeAd.callToAction == null) {
        callToActionView.visibility = View.GONE
    } else {
        callToActionView.visibility = View.VISIBLE
        callToActionView.text = nativeAd.callToAction
    }
    adView.callToActionView = callToActionView

    // 设置应用图标（可选）
    val iconView = adView.findViewById<ImageView>(R.id.ad_app_icon)
    if (nativeAd.icon == null) {
        iconView.visibility = View.GONE
    } else {
        iconView.visibility = View.VISIBLE
        iconView.setImageDrawable(nativeAd.icon?.drawable)
    }
    adView.iconView = iconView

    // 设置广告主名称（可选）
    val advertiserView = adView.findViewById<TextView>(R.id.ad_advertiser)
    if (nativeAd.advertiser == null) {
        advertiserView.visibility = View.GONE
    } else {
        advertiserView.visibility = View.VISIBLE
        advertiserView.text = nativeAd.advertiser
    }
    adView.setAdvertiserView(advertiserView)

    // 设置评分（可选）
    val starRatingView = adView.findViewById<RatingBar>(R.id.ad_stars)
    if (nativeAd.starRating == null) {
        starRatingView.visibility = View.GONE
    } else {
        starRatingView.visibility = View.VISIBLE
        starRatingView.rating = nativeAd.starRating!!.toFloat()
    }
    adView.setStarRatingView(starRatingView)

    // 设置价格（可选）
    val priceView = adView.findViewById<TextView>(R.id.ad_price)
    if (nativeAd.price == null) {
        priceView.visibility = View.GONE
    } else {
        priceView.visibility = View.VISIBLE
        priceView.text = nativeAd.price
    }
    adView.setPriceView(priceView)

    // 设置商店名称（可选）
    val storeView = adView.findViewById<TextView>(R.id.ad_store)
    if (nativeAd.store == null) {
        storeView.visibility = View.GONE
    } else {
        storeView.visibility = View.VISIBLE
        storeView.text = nativeAd.store
    }
    adView.setStoreView(storeView)

    // 绑定广告到视图
    adView.setNativeAd(nativeAd)

    // 处理视频广告的生命周期
    val videoController = nativeAd.mediaContent?.videoController
    if (videoController != null && videoController.hasVideoContent()) {
        videoController.videoLifecycleCallbacks = object : VideoController.VideoLifecycleCallbacks() {
            override fun onVideoEnd() {
                Log.d("NativeAdView", "Video playback finished")
                super.onVideoEnd()
            }
        }
    }
}

