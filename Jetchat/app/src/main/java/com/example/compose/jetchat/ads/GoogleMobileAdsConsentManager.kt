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

import android.app.Activity
import android.util.Log
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentForm
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

/**
 * 管理 Google Mobile Ads 用户同意（UMP SDK）的单例类。
 * 用于处理 GDPR 等隐私合规要求。
 */
class GoogleMobileAdsConsentManager private constructor() {
    private var consentInformation: ConsentInformation? = null
    private var consentForm: ConsentForm? = null

    companion object {
        private const val TAG = "ConsentManager"
        private const val DEBUG_DEVICE_HASHED_ID = "TEST-DEVICE-HASHED-ID"

        @Volatile
        private var INSTANCE: GoogleMobileAdsConsentManager? = null

        fun getInstance(): GoogleMobileAdsConsentManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: GoogleMobileAdsConsentManager().also { INSTANCE = it }
            }
        }
    }

    /**
     * 初始化同意信息管理器
     */
    fun initialize(activity: Activity, isDebug: Boolean = false) {
        val requestParameters = if (isDebug) {
            // 仅添加测试设备 ID，不设置调试地理位置（避免 API 兼容性问题）
            val debugSettings = ConsentDebugSettings.Builder(activity)
                .addTestDeviceHashedId(DEBUG_DEVICE_HASHED_ID)
                .build()
            
            ConsentRequestParameters.Builder()
                .setConsentDebugSettings(debugSettings)
                .build()
        } else {
            ConsentRequestParameters.Builder()
                .build()
        }

        consentInformation = UserMessagingPlatform.getConsentInformation(activity)
        consentInformation?.requestConsentInfoUpdate(
            activity,
            requestParameters,
            {
                // 同意信息更新成功
                Log.d(TAG, "Consent info updated successfully")
            },
            { formError ->
                // 同意信息更新失败
                Log.e(TAG, "Consent info update failed: ${formError.message}")
            }
        )
    }

    /**
     * 检查是否需要显示同意表单
     */
    fun isConsentFormAvailable(): Boolean {
        return consentInformation?.isConsentFormAvailable == true
    }

    /**
     * 检查是否可以加载广告
     */
    fun canRequestAds(): Boolean {
        return consentInformation?.canRequestAds() == true
    }

    /**
     * 检查是否需要收集同意
     */
    fun isConsentRequired(): Boolean {
        return consentInformation?.let {
            it.consentStatus == com.google.android.ump.ConsentInformation.ConsentStatus.REQUIRED
        } ?: false
    }

    /**
     * 加载并显示同意表单
     */
    fun loadAndShowConsentFormIfRequired(activity: Activity) {
        if (!isConsentFormAvailable()) {
            Log.d(TAG, "Consent form not available")
            return
        }

        UserMessagingPlatform.loadConsentForm(
            activity,
            { form ->
                consentForm = form
                if (canRequestAds()) {
                    Log.d(TAG, "Can request ads, no need to show form")
                    return@loadConsentForm
                }

                form.show(activity) { formError ->
                    if (formError != null) {
                        Log.e(TAG, "Error showing consent form: ${formError.message}")
                    } else {
                        Log.d(TAG, "Consent form shown and dismissed")
                    }
                }
            },
            { formError ->
                Log.e(TAG, "Error loading consent form: ${formError.message}")
            }
        )
    }

    /**
     * 重置同意状态（用于测试）
     */
    fun reset() {
        consentInformation?.reset()
        Log.d(TAG, "Consent information reset")
    }
}

