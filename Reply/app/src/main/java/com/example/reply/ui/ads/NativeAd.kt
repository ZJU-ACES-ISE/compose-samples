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

import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.reply.R
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView

private const val TAG = "NativeAd"

/**
 * 原生广告 Composable
 *
 * @param adUnitId 广告单元 ID（测试 ID: "ca-app-pub-3940256099942544/2247696110"）
 * @param modifier Modifier
 */
@Composable
fun NativeAd(
    adUnitId: String,
    modifier: Modifier = Modifier,
) {
    android.util.Log.d(TAG, "========== NativeAd Composable 被调用 ==========")
    android.util.Log.d(TAG, "adUnitId: $adUnitId")
    
    val context = LocalContext.current
    val consentManager = remember { 
        android.util.Log.d(TAG, "获取合规管理器实例")
        GoogleMobileAdsConsentManager.getInstance() 
    }
    
    android.util.Log.d(TAG, "合规状态: canRequestAds=${consentManager.canRequestAds}")
    
    var nativeAd by remember { 
        android.util.Log.d(TAG, "初始化 nativeAd state")
        mutableStateOf<NativeAd?>(null) 
    }
    var isLoading by remember { 
        android.util.Log.d(TAG, "初始化 isLoading state")
        mutableStateOf(false) 
    }
    var loadError by remember { 
        android.util.Log.d(TAG, "初始化 loadError state")
        mutableStateOf<LoadAdError?>(null) 
    }
    val adManager = remember { 
        android.util.Log.d(TAG, "创建 NativeAdManager 实例")
        NativeAdManager(context) 
    }

    // 初始化 SDK 并加载广告
    LaunchedEffect(adUnitId) {
        android.util.Log.d(TAG, "开始加载原生广告，adUnitId: $adUnitId")
        android.util.Log.d(TAG, "合规状态检查: canRequestAds=${consentManager.canRequestAds}")
        
        // 即使合规检查未完成也尝试加载（测试环境通常不需要）
        // 如果合规检查失败，AdMob SDK 会处理
        isLoading = true
        adManager.initialize {
            android.util.Log.d(TAG, "AdMob SDK 初始化完成，开始加载原生广告")
            adManager.loadNativeAd(
                adUnitId = adUnitId,
                onAdLoaded = { ad ->
                    android.util.Log.d(TAG, "原生广告加载成功")
                    nativeAd = ad
                    isLoading = false
                    loadError = null
                },
                onAdFailedToLoad = { error ->
                    android.util.Log.e(
                        TAG,
                        "原生广告加载失败: code=${error.code}, " +
                            "message=${error.message}, " +
                            "domain=${error.domain}"
                    )
                    isLoading = false
                    loadError = error
                }
            )
        }
    }

    // 清理资源
    DisposableEffect(adUnitId) {
        onDispose {
            android.util.Log.d(TAG, "清理原生广告资源")
            nativeAd?.destroy()
            nativeAd = null
            adManager.destroy()
        }
    }

    // 显示广告视图
    when {
        nativeAd != null -> {
            android.util.Log.d(TAG, "显示原生广告视图")
            // 使用 Card 包裹，使其与邮件列表项样式一致
            Card(
                modifier = modifier,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
                shape = CardDefaults.shape
            ) {
                NativeAdView(
                    nativeAd = nativeAd!!,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        isLoading -> {
            android.util.Log.d(TAG, "广告加载中，显示占位符...")
            // 加载中状态：显示一个占位符，避免布局跳动
            Card(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "广告加载中...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
        loadError != null -> {
            android.util.Log.e(TAG, "广告加载失败: ${loadError?.message}")
            // 加载失败：可以选择显示错误信息或隐藏
            // 这里选择隐藏，不显示任何内容
        }
        else -> {
            android.util.Log.d(TAG, "广告状态未知")
        }
    }
}

/**
 * 原生广告视图
 */
@Composable
private fun NativeAdView(
    nativeAd: NativeAd,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val updatedNativeAd = rememberUpdatedState(nativeAd)

    AndroidView(
        factory = { ctx ->
            android.util.Log.d(TAG, "创建 NativeAdView")
            val layoutInflater = LayoutInflater.from(ctx)
            val adView = layoutInflater.inflate(
                R.layout.ad_unified,
                null
            ) as NativeAdView

            // 获取视图引用
            val mediaView = adView.findViewById<MediaView>(R.id.ad_media)
            val headlineView = adView.findViewById<TextView>(R.id.ad_headline)
            val bodyView = adView.findViewById<TextView>(R.id.ad_body)
            val callToActionView = adView.findViewById<Button>(R.id.ad_call_to_action)
            val iconView = adView.findViewById<ImageView>(R.id.ad_app_icon)
            val advertiserView = adView.findViewById<TextView>(R.id.ad_advertiser)
            val starRatingView = adView.findViewById<RatingBar>(R.id.ad_stars)
            val priceView = adView.findViewById<TextView>(R.id.ad_price)
            val storeView = adView.findViewById<TextView>(R.id.ad_store)

            // 填充广告数据
            populateNativeAdView(
                nativeAd = updatedNativeAd.value,
                adView = adView,
                mediaView = mediaView,
                headlineView = headlineView,
                bodyView = bodyView,
                callToActionView = callToActionView,
                iconView = iconView,
                advertiserView = advertiserView,
                starRatingView = starRatingView,
                priceView = priceView,
                storeView = storeView
            )

            adView
        },
        modifier = modifier
            .fillMaxWidth()
            .padding(8.dp),
        update = { view ->
            // 更新广告视图（如果需要）
            val currentAd = updatedNativeAd.value
            // NativeAdView 没有公开的 nativeAd 属性，所以直接更新
            android.util.Log.d(TAG, "更新 NativeAdView")
            val mediaView = view.findViewById<MediaView>(R.id.ad_media)
            val headlineView = view.findViewById<TextView>(R.id.ad_headline)
            val bodyView = view.findViewById<TextView>(R.id.ad_body)
            val callToActionView = view.findViewById<Button>(R.id.ad_call_to_action)
            val iconView = view.findViewById<ImageView>(R.id.ad_app_icon)
            val advertiserView = view.findViewById<TextView>(R.id.ad_advertiser)
            val starRatingView = view.findViewById<RatingBar>(R.id.ad_stars)
            val priceView = view.findViewById<TextView>(R.id.ad_price)
            val storeView = view.findViewById<TextView>(R.id.ad_store)

            populateNativeAdView(
                nativeAd = currentAd,
                adView = view,
                mediaView = mediaView,
                headlineView = headlineView,
                bodyView = bodyView,
                callToActionView = callToActionView,
                iconView = iconView,
                advertiserView = advertiserView,
                starRatingView = starRatingView,
                priceView = priceView,
                storeView = storeView
            )
        }
    )
}

/**
 * 填充原生广告视图
 */
private fun populateNativeAdView(
    nativeAd: NativeAd,
    adView: NativeAdView,
    mediaView: MediaView,
    headlineView: TextView,
    bodyView: TextView,
    callToActionView: Button,
    iconView: ImageView,
    advertiserView: TextView,
    starRatingView: RatingBar,
    priceView: TextView,
    storeView: TextView
) {
    // 设置 MediaView（必需）
    adView.mediaView = mediaView

    // 设置标题（必需）
    headlineView.text = nativeAd.headline
    adView.headlineView = headlineView

    // 设置正文（必需）
    bodyView.text = nativeAd.body
    adView.bodyView = bodyView

    // 设置行动号召按钮（必需）
    callToActionView.text = nativeAd.callToAction
    adView.callToActionView = callToActionView

    // 设置应用图标（可选）
    if (nativeAd.icon == null) {
        iconView.visibility = View.GONE
    } else {
        iconView.visibility = View.VISIBLE
        iconView.setImageDrawable(nativeAd.icon?.drawable)
        adView.iconView = iconView
    }

    // 设置广告主名称（可选）
    if (nativeAd.advertiser == null) {
        advertiserView.visibility = View.GONE
    } else {
        advertiserView.visibility = View.VISIBLE
        advertiserView.text = nativeAd.advertiser
        adView.advertiserView = advertiserView
    }

    // 设置评分（可选）
    if (nativeAd.starRating == null) {
        starRatingView.visibility = View.GONE
    } else {
        starRatingView.visibility = View.VISIBLE
        starRatingView.rating = nativeAd.starRating!!.toFloat()
        adView.starRatingView = starRatingView
    }

    // 设置价格（可选）
    if (nativeAd.price == null) {
        priceView.visibility = View.GONE
    } else {
        priceView.visibility = View.VISIBLE
        priceView.text = nativeAd.price
    }

    // 设置商店名称（可选）
    if (nativeAd.store == null) {
        storeView.visibility = View.GONE
    } else {
        storeView.visibility = View.VISIBLE
        storeView.text = nativeAd.store
    }

    // 绑定广告到视图
    adView.setNativeAd(nativeAd)

    android.util.Log.d(TAG, "原生广告视图填充完成")
}

