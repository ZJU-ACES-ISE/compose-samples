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

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.example.compose.jetchat.MainViewModel
import com.example.compose.jetchat.R
import com.example.compose.jetchat.databinding.FragmentNativeAdBinding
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 展示 Google AdMob 原生广告的 Fragment。
 * 包含 SDK 初始化、广告加载、视图填充和资源管理的完整实现。
 */
class NativeAdFragment : Fragment() {

    private var _binding: FragmentNativeAdBinding? = null
    private val binding get() = _binding!!

    private val activityViewModel: MainViewModel by activityViewModels()

    private var currentNativeAd: NativeAd? = null
    private var adLoader: AdLoader? = null

    // 测试广告单元 ID - 发布前需要替换为实际 ID
    private val adUnitId = "ca-app-pub-3940256099942544/2247696110"

    companion object {
        private const val TAG = "NativeAdFragment"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentNativeAdBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 初始化 AdMob SDK
        initializeMobileAds()

        // 设置广告容器
        setupAdContainer()
    }

    /**
     * 初始化 Mobile Ads SDK
     */
    private fun initializeMobileAds() {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    MobileAds.initialize(requireContext()) { initializationStatus ->
                        val statusMap = initializationStatus.adapterStatusMap
                        for (adapterClass in statusMap.keys) {
                            val status = statusMap[adapterClass]
                            Log.d(TAG, "Adapter: $adapterClass, Status: ${status?.initializationState}")
                        }

                        // SDK 初始化完成后加载广告
                        // 简化检查：只要初始化完成就加载广告
                        loadNativeAd()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error initializing Mobile Ads SDK", e)
            }
        }
    }

    /**
     * 设置广告容器
     */
    private fun setupAdContainer() {
        // 广告容器已通过布局文件设置
        // 这里可以添加其他初始化逻辑
    }

    /**
     * 加载原生广告
     */
    private fun loadNativeAd() {
        // 如果已有广告，先销毁
        currentNativeAd?.destroy()

        val videoOptions = VideoOptions.Builder()
            .setStartMuted(true)
            .build()

        val adOptions = NativeAdOptions.Builder()
            .setVideoOptions(videoOptions)
            .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
            .build()

        adLoader = AdLoader.Builder(requireContext(), adUnitId)
            .forNativeAd { nativeAd ->
                // 在后台线程返回，需要切换到主线程更新 UI
                lifecycleScope.launch {
                    if (isAdded && view != null) {
                        populateNativeAdView(nativeAd)
                    } else {
                        // Fragment 已销毁，立即销毁广告
                        nativeAd.destroy()
                    }
                }
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    val error = "Code: ${loadAdError.code}, Message: ${loadAdError.message}"
                    Log.e(TAG, "Failed to load native ad: $error")
                    // 可以在这里显示错误提示给用户
                }

                override fun onAdClicked() {
                    Log.d(TAG, "Native ad clicked")
                }

                override fun onAdImpression() {
                    Log.d(TAG, "Native ad impression recorded")
                }

                override fun onAdOpened() {
                    Log.d(TAG, "Native ad opened")
                }

                override fun onAdClosed() {
                    Log.d(TAG, "Native ad closed")
                }
            })
            .withNativeAdOptions(adOptions)
            .build()

        val adRequest = AdRequest.Builder()
            .build()

        adLoader?.loadAd(adRequest)
    }

    /**
     * 填充原生广告视图
     */
    private fun populateNativeAdView(nativeAd: NativeAd) {
        // 通过 findViewById 获取包含的 NativeAdView
        val adView = view?.findViewById<NativeAdView>(R.id.ad_unified)
            ?: return

        // 销毁之前的广告
        currentNativeAd?.destroy()
        currentNativeAd = nativeAd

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
                    Log.d(TAG, "Video playback finished")
                    super.onVideoEnd()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // 销毁广告，防止内存泄漏
        currentNativeAd?.destroy()
        currentNativeAd = null
        adLoader = null
        _binding = null
    }
}

