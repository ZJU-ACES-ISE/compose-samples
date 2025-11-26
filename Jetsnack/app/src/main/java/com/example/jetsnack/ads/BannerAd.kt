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

package com.example.jetsnack.ads

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import kotlinx.coroutines.delay

private const val TAG = "BannerAd"
private const val BANNER_HEIGHT_DP = 50

/**
 * Banner 广告 Composable
 * 
 * @param adUnitId 广告位 ID（示例：ca-app-pub-3940256099942544/6300978111）
 * @param modifier Modifier
 * @param onAdLoaded 广告加载成功回调
 * @param onAdFailedToLoad 广告加载失败回调
 */
@Composable
fun BannerAd(
    adUnitId: String,
    modifier: Modifier = Modifier,
    onAdLoaded: (() -> Unit)? = null,
    onAdFailedToLoad: ((LoadAdError) -> Unit)? = null,
) {
    val context = LocalContext.current
    val consentManager = remember { GoogleMobileAdsConsentManager.getInstance() }
    var canLoadAd by remember { mutableStateOf(consentManager.canRequestAds) }

    // 持续监听授权状态变化（授权是异步完成的）
    LaunchedEffect(Unit) {
        // 初始检查
        canLoadAd = consentManager.canRequestAds
        Log.d(TAG, "初始检查授权状态，canLoadAd: $canLoadAd")
        
        // 轮询检查授权状态，直到授权完成或超时
        var attempts = 0
        val maxAttempts = 10 // 最多检查10次（5秒）
        while (attempts < maxAttempts && !canLoadAd) {
            kotlinx.coroutines.delay(500)
            val newCanLoadAd = consentManager.canRequestAds
            if (newCanLoadAd != canLoadAd) {
                canLoadAd = newCanLoadAd
                Log.d(TAG, "授权状态更新，canLoadAd: $canLoadAd (尝试 ${attempts + 1})")
                break
            }
            attempts++
        }
        
        if (!canLoadAd && attempts >= maxAttempts) {
            Log.w(TAG, "授权检查超时，canLoadAd 仍为 false")
        }
    }

    // 使用 AndroidView 托管 AdView
    var adView by remember(adUnitId) { mutableStateOf<AdView?>(null) }
    var hasLoadedAd by remember(adUnitId) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(BANNER_HEIGHT_DP.dp)
    ) {
        AndroidView(
            factory = { ctx ->
                Log.d(TAG, "创建 AdView，adUnitId: $adUnitId")
                AdView(ctx).apply {
                    setAdSize(AdSize.BANNER)
                    this.adUnitId = adUnitId
                    // 设置背景为透明
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    adListener = object : AdListener() {
                        override fun onAdLoaded() {
                            Log.d(TAG, "广告加载成功: $adUnitId")
                            super.onAdLoaded()
                            onAdLoaded?.invoke()
                        }

                        override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                            Log.e(
                                TAG,
                                "广告加载失败: $adUnitId, errorCode: ${loadAdError.code}, " +
                                    "message: ${loadAdError.message}, " +
                                    "domain: ${loadAdError.domain}, " +
                                    "cause: ${loadAdError.cause}"
                            )
                            super.onAdFailedToLoad(loadAdError)
                            onAdFailedToLoad?.invoke(loadAdError)
                        }

                        override fun onAdOpened() {
                            Log.d(TAG, "广告被打开: $adUnitId")
                            super.onAdOpened()
                        }

                        override fun onAdClosed() {
                            Log.d(TAG, "广告被关闭: $adUnitId")
                            super.onAdClosed()
                        }

                        override fun onAdClicked() {
                            Log.d(TAG, "广告被点击: $adUnitId")
                            super.onAdClicked()
                        }

                        override fun onAdImpression() {
                            Log.d(TAG, "广告展示: $adUnitId")
                            super.onAdImpression()
                        }
                    }
                    adView = this
                }
            },
            modifier = Modifier.fillMaxWidth(),
            update = { view ->
                // 更新时检查是否需要重新加载
                if (view.adUnitId != adUnitId) {
                    Log.d(TAG, "更新 AdView，新的 adUnitId: $adUnitId")
                    view.adUnitId = adUnitId
                }
            }
        )
    }

    // 当授权状态变为可用时加载广告
    LaunchedEffect(adUnitId, canLoadAd, adView) {
        val currentAdView = adView
        if (currentAdView != null && canLoadAd && !hasLoadedAd) {
            Log.d(TAG, "开始加载广告: $adUnitId")
            val adRequest = AdRequest.Builder().build()
            currentAdView.loadAd(adRequest)
            hasLoadedAd = true
        } else if (!canLoadAd && currentAdView != null) {
            Log.w(TAG, "跳过广告加载，canLoadAd 为 false")
        }
    }

    // 控制广告生命周期：在清理时释放资源
    DisposableEffect(adUnitId) {
        onDispose {
            Log.d(TAG, "清理 AdView 资源: $adUnitId")
            adView?.destroy()
            adView = null
            hasLoadedAd = false
        }
    }
}

