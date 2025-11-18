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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

private const val LOG_TAG = "BannerAd"

/**
 * A Composable that displays a Banner Ad using AdMob.
 *
 * @param adUnitId The Ad Unit ID for the banner ad
 * @param modifier Modifier to be applied to the banner ad
 * @param canRequestAds Whether ads can be requested (based on consent status)
 */
@Composable
fun BannerAd(
    adUnitId: String,
    modifier: Modifier = Modifier,
    canRequestAds: Boolean = true,
) {
    val context = LocalContext.current
    
    // Remember the AdView to maintain state across recompositions
    val adView = remember {
        Log.d(LOG_TAG, "[LIFECYCLE] Creating AdView with adUnitId: $adUnitId")
        AdView(context).apply {
            setAdSize(AdSize.BANNER)
            this.adUnitId = adUnitId
            Log.d(LOG_TAG, "[LIFECYCLE] AdView created - AdSize: BANNER, AdUnitId: $adUnitId")
        }
    }
    
    Box(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight()
    ) {
        AndroidView(
            factory = { 
                Log.d(LOG_TAG, "[LIFECYCLE] AndroidView factory called - attaching AdView to UI")
                adView 
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
    
    // Handle ad lifecycle with DisposableEffect
    DisposableEffect(adView, canRequestAds) {
        Log.d(LOG_TAG, "[LIFECYCLE] DisposableEffect started - canRequestAds: $canRequestAds")
        
        if (canRequestAds) {
            Log.d(LOG_TAG, "[LIFECYCLE] Building AdRequest...")
            val adRequest = AdRequest.Builder().build()
            
            adView.adListener = object : com.google.android.gms.ads.AdListener() {
                override fun onAdLoaded() {
                    Log.d(LOG_TAG, "[LIFECYCLE] ✅ onAdLoaded() - Ad successfully loaded and ready to display")
                    Log.d(LOG_TAG, "[LIFECYCLE] AdUnitId: $adUnitId")
                }
                
                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    Log.e(LOG_TAG, "[LIFECYCLE] ❌ onAdFailedToLoad() - Ad failed to load")
                    Log.e(LOG_TAG, "[LIFECYCLE] Error Code: ${loadAdError.code}")
                    Log.e(LOG_TAG, "[LIFECYCLE] Error Domain: ${loadAdError.domain}")
                    Log.e(LOG_TAG, "[LIFECYCLE] Error Message: ${loadAdError.message}")
                    Log.e(LOG_TAG, "[LIFECYCLE] AdUnitId: $adUnitId")
                    
                    // Detailed error code explanation
                    when (loadAdError.code) {
                        AdRequest.ERROR_CODE_INTERNAL_ERROR -> {
                            Log.e(LOG_TAG, "[LIFECYCLE] ERROR_CODE_INTERNAL_ERROR (0): Internal error occurred")
                        }
                        AdRequest.ERROR_CODE_INVALID_REQUEST -> {
                            Log.e(LOG_TAG, "[LIFECYCLE] ERROR_CODE_INVALID_REQUEST (1): Invalid ad request")
                            Log.e(LOG_TAG, "[LIFECYCLE] Check if AdUnitId is correct: $adUnitId")
                        }
                        AdRequest.ERROR_CODE_NETWORK_ERROR -> {
                            Log.e(LOG_TAG, "[LIFECYCLE] ERROR_CODE_NETWORK_ERROR (2): Network error - check internet connection")
                        }
                        AdRequest.ERROR_CODE_NO_FILL -> {
                            Log.e(LOG_TAG, "[LIFECYCLE] ERROR_CODE_NO_FILL (3): Ad request successful but no ad available")
                        }
                        else -> {
                            Log.e(LOG_TAG, "[LIFECYCLE] Unknown error code: ${loadAdError.code}")
                        }
                    }
                    
                    // Log response info if available
                    loadAdError.responseInfo?.let { responseInfo ->
                        Log.d(LOG_TAG, "[LIFECYCLE] Response Info - Response ID: ${responseInfo.responseId}")
                        Log.d(LOG_TAG, "[LIFECYCLE] Response Info - Mediation Adapter Class Name: ${responseInfo.mediationAdapterClassName}")
                    }
                }
                
                override fun onAdOpened() {
                    Log.d(LOG_TAG, "[LIFECYCLE] 👆 onAdOpened() - User clicked on ad, ad overlay opened")
                }
                
                override fun onAdClosed() {
                    Log.d(LOG_TAG, "[LIFECYCLE] 👋 onAdClosed() - User closed the ad overlay")
                }
                
                override fun onAdClicked() {
                    Log.d(LOG_TAG, "[LIFECYCLE] 🖱️ onAdClicked() - User clicked on ad")
                }
                
                override fun onAdImpression() {
                    Log.d(LOG_TAG, "[LIFECYCLE] 👁️ onAdImpression() - Ad impression recorded")
                }
            }
            
            Log.d(LOG_TAG, "[LIFECYCLE] Starting ad load request...")
            adView.loadAd(adRequest)
            Log.d(LOG_TAG, "[LIFECYCLE] loadAd() called - waiting for response")
        } else {
            Log.w(LOG_TAG, "[LIFECYCLE] ⚠️ Skipping ad load - canRequestAds is false (consent not granted)")
        }
        
        onDispose {
            Log.d(LOG_TAG, "[LIFECYCLE] 🗑️ onDispose() - Cleaning up AdView")
            Log.d(LOG_TAG, "[LIFECYCLE] Calling adView.destroy()...")
            adView.destroy()
            Log.d(LOG_TAG, "[LIFECYCLE] ✅ AdView destroyed successfully")
        }
    }
}

