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

package com.example.jetnews

import android.app.Application
import android.util.Log
import com.example.jetnews.data.AppContainer
import com.example.jetnews.data.AppContainerImpl
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException

class JetnewsApplication : Application() {
    companion object {
        const val JETNEWS_APP_URI = "https://developer.android.com/jetnews"
        const val TEST_DEVICE_HASHED_ID = "33BE2250B43518CCDA7DE426D04EE231"
        private const val LOG_TAG = "JetnewsApplication"
    }

    // AppContainer instance used by the rest of classes to obtain dependencies
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainerImpl(this)
        
        // Initialize Mobile Ads SDK
        initializeMobileAds()
    }
    
    private fun initializeMobileAds() {
        Log.d(LOG_TAG, "[AD_INIT] Starting Mobile Ads SDK initialization...")
        
        // Set test device IDs
        Log.d(LOG_TAG, "[AD_INIT] Setting test device ID: $TEST_DEVICE_HASHED_ID")
        MobileAds.setRequestConfiguration(
            RequestConfiguration.Builder()
                .setTestDeviceIds(listOf(TEST_DEVICE_HASHED_ID))
                .build()
        )
        Log.d(LOG_TAG, "[AD_INIT] RequestConfiguration set successfully")
        
        // Initialize Mobile Ads SDK
        Log.d(LOG_TAG, "[AD_INIT] Calling MobileAds.initialize()...")
        MobileAds.initialize(this) { initializationStatus ->
            Log.d(LOG_TAG, "[AD_INIT] ✅ Mobile Ads SDK initialization callback received")
            Log.d(LOG_TAG, "[AD_INIT] Adapter Status Map: ${initializationStatus.adapterStatusMap}")
            
            // Log adapter statuses
            initializationStatus.adapterStatusMap.forEach { (adapter, status) ->
                val state = status.initializationState
                val stateName = state.name
                when {
                    stateName == "READY" -> {
                        Log.d(LOG_TAG, "[AD_INIT] ✅ Adapter '$adapter' is READY (latency: ${status.latency}ms)")
                    }
                    stateName == "NOT_READY" -> {
                        Log.w(LOG_TAG, "[AD_INIT] ⚠️ Adapter '$adapter' is NOT_READY: ${status.description}")
                    }
                    else -> {
                        Log.w(LOG_TAG, "[AD_INIT] ⚠️ Adapter '$adapter' has state: $stateName - ${status.description}")
                    }
                }
            }
            
            Log.d(LOG_TAG, "[AD_INIT] Initialization complete - SDK ready for ad requests")
        }
    }
    
    /**
     * Get the test device ID hash for debugging.
     */
    fun getTestDeviceId(): String {
        val androidId = android.provider.Settings.Secure.getString(
            contentResolver,
            android.provider.Settings.Secure.ANDROID_ID
        )
        return hashDeviceId(androidId)
    }
    
    private fun hashDeviceId(deviceId: String): String {
        return try {
            val md = MessageDigest.getInstance("MD5")
            val hashBytes = md.digest(deviceId.toByteArray())
            hashBytes.joinToString("") { "%02X".format(it) }
        } catch (e: NoSuchAlgorithmException) {
            Log.e(LOG_TAG, "Error hashing device ID", e)
            ""
        }
    }
}
