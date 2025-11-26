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

package com.example.jetsnack.ui

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.example.jetsnack.JetsnackApplication
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : ComponentActivity() {

    private var startTime: Long = 0
    private var isAdShowing = false
    private val minSplashTime = 3000L // 3 seconds
    private val maxSplashTime = 5000L // 5 seconds

    companion object {
        private const val TAG = "OpenAdLifecycle"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        startTime = System.currentTimeMillis()

        setContent {
            MaterialTheme {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }

        initializeMobileAdsSdk()
    }

    private fun initializeMobileAdsSdk() {
        Log.d(TAG, "Initializing Mobile Ads SDK")

        // Set test device ID
        val testDeviceIds = listOf("TEST-DEVICE-ID")
        val configuration = RequestConfiguration.Builder()
            .setTestDeviceIds(testDeviceIds)
            .build()
        MobileAds.setRequestConfiguration(configuration)

        // Initialize MobileAds SDK
        MobileAds.initialize(this) { initializationStatus ->
            Log.d(TAG, "MobileAds SDK initialized")
            val app = application as JetsnackApplication
            app.appOpenAdManager.loadAd { success ->
                Log.d(TAG, "Ad load result: $success")
                checkAndShowAd()
            }
        }
    }

    private fun checkAndShowAd() {
        val elapsedTime = System.currentTimeMillis() - startTime
        val remainingMinTime = minSplashTime - elapsedTime

        lifecycleScope.launch {
            // Wait for minimum splash time
            if (remainingMinTime > 0) {
                delay(remainingMinTime)
            }

            val app = application as JetsnackApplication
            if (app.appOpenAdManager.isAdAvailable()) {
                Log.d(TAG, "Showing app open ad")
                isAdShowing = true
                app.showAdIfAvailable(this@SplashActivity) {
                    Log.d(TAG, "Ad dismissed, navigating to MainActivity")
                    isAdShowing = false
                    navigateToMainActivity()
                }
            } else {
                Log.d(TAG, "Ad not available, navigating to MainActivity")
                navigateToMainActivity()
            }
        }

        // Timeout protection - navigate after max time only if ad is not showing
        lifecycleScope.launch {
            val elapsedTimeAtStart = System.currentTimeMillis() - startTime
            val remainingMaxTime = maxSplashTime - elapsedTimeAtStart
            if (remainingMaxTime > 0) {
                delay(remainingMaxTime)
                // Only force navigation if ad is not showing
                if (!isFinishing && !isAdShowing) {
                    Log.d(TAG, "Timeout reached, forcing navigation to MainActivity")
                    navigateToMainActivity()
                }
            }
        }
    }

    private fun navigateToMainActivity() {
        if (isFinishing) {
            return
        }
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }
}

