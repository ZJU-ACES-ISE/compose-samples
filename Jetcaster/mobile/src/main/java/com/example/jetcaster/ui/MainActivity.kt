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

package com.example.jetcaster.ui

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import com.example.jetcaster.ads.GoogleMobileAdsConsentManager
import com.example.jetcaster.ads.InterstitialAdManager
import com.example.jetcaster.glancewidget.updateWidgetPreview
import com.example.jetcaster.ui.theme.JetcasterTheme
import com.google.accompanist.adaptive.calculateDisplayFeatures
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    
    private val consentManager = GoogleMobileAdsConsentManager.getInstance()
    private val adManager = InterstitialAdManager.getInstance()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 初始化 UMP 同意流程
        initializeConsent()
        
        // 预加载插页式广告
        if (consentManager.canRequestAds()) {
            adManager.loadAd(this)
        }

        enableEdgeToEdge()
        updateWidgetPreview(this)
        setContent {
            val displayFeatures = calculateDisplayFeatures(this)
            
            // 创建广告显示回调
            val onShowInterstitialAd = remember {
                {
                    // 在导航到播放器时显示插页式广告
                    showInterstitialAdIfReady()
                }
            }

            JetcasterTheme {
                JetcasterApp(
                    displayFeatures,
                    onShowInterstitialAd = onShowInterstitialAd
                )
            }
        }
    }
    
    /**
     * 初始化 UMP 同意流程
     */
    private fun initializeConsent() {
        consentManager.initialize(this)
        
        // 如果需要显示同意表单，加载并显示
        if (consentManager.isConsentFormAvailable()) {
            consentManager.loadConsentForm(
                activity = this,
                onConsentFormLoaded = {
                    consentManager.showConsentForm(
                        activity = this,
                        onConsentFormDismissed = {
                            // 同意表单关闭后，如果同意则加载广告
                            if (consentManager.canRequestAds()) {
                                adManager.loadAd(this)
                            }
                        }
                    )
                },
                onConsentFormError = { error ->
                    Log.e("MainActivity", error)
                }
            )
        } else if (consentManager.canRequestAds()) {
            // 如果不需要显示表单且已同意，直接加载广告
            adManager.loadAd(this)
        }
    }
    
    /**
     * 显示插页式广告（如果已准备好）
     * 若广告未准备好则恢复正常流程
     */
    private fun showInterstitialAdIfReady() {
        adManager.showAd(
            activity = this,
            onAdNotReady = {
                // 广告未准备好，继续正常流程
                Log.d("MainActivity", "Ad not ready, continuing normal flow")
            }
        )
    }
}
