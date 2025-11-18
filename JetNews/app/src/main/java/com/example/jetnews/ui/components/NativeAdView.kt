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

package com.example.jetnews.ui.components

import android.util.Log
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.jetnews.JetnewsApplication
import com.example.jetnews.R
import com.example.jetnews.ads.NativeAdManager
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "AdMob:NativeAdComposable"

/**
 * Compose 组件：显示原生广告
 *
 * @param adUnitId 广告单元 ID，如果为 null 则使用测试 ID
 * @param modifier Modifier
 * @param onAdLoaded 广告加载成功回调（可选）
 * @param onAdFailed 广告加载失败回调（可选）
 */
@Composable
fun NativeAdComposable(
    adUnitId: String? = null,
    modifier: Modifier = Modifier,
    onAdLoaded: ((NativeAd) -> Unit)? = null,
    onAdFailed: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val application = context.applicationContext as JetnewsApplication
    val nativeAdManager = application.nativeAdManager

    var nativeAd by remember { mutableStateOf<NativeAd?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // 加载广告
    LaunchedEffect(adUnitId) {
        Log.d(TAG, "[Compose] NativeAdComposable 开始加载广告，adUnitId: ${adUnitId ?: "使用默认测试ID"}")
        withContext(Dispatchers.Main) {
            isLoading = true
            errorMessage = null

            nativeAdManager.loadNativeAd(
                adUnitId = adUnitId,
                onAdLoaded = { ad ->
                    Log.d(TAG, "[Compose] ✅ 广告加载成功回调")
                    nativeAd = ad
                    isLoading = false
                    onAdLoaded?.invoke(ad)
                },
                onAdFailed = { error ->
                    Log.e(TAG, "[Compose] ❌ 广告加载失败回调: $error")
                    errorMessage = error
                    isLoading = false
                    onAdFailed?.invoke(error)
                },
            )
        }
    }

    // 清理资源
    DisposableEffect(Unit) {
        onDispose {
            Log.d(TAG, "[Compose] 🗑️ NativeAdComposable 组件销毁，清理广告资源")
            nativeAd?.destroy()
            nativeAd = null
        }
    }

    // 显示广告视图
    AndroidView(
        factory = { ctx ->
            Log.d(TAG, "[Compose] 创建 AndroidView，加载布局文件")
            val layoutInflater = android.view.LayoutInflater.from(ctx)
            val adView = layoutInflater.inflate(
                R.layout.ad_unified,
                null,
            ) as NativeAdView
            Log.d(TAG, "[Compose] AndroidView 创建完成")
            adView
        },
        update = { view ->
            // 当 nativeAd 更新时，重新填充视图
            if (view is NativeAdView) {
                // 如果新广告已加载，填充新广告
                nativeAd?.let { ad ->
                    Log.d(TAG, "[Compose] 更新 AndroidView，填充新广告")
                    // populateNativeAdView 内部会调用 setNativeAd，会自动替换旧广告
                    nativeAdManager.populateNativeAdView(ad, view)
                } ?: run {
                    // 如果没有新广告，保持当前状态
                    // populateNativeAdView 会在有新广告时自动替换，所以这里不需要清除
                    Log.d(TAG, "[Compose] 广告尚未加载，保持视图当前状态")
                }
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight(),
    )
}

