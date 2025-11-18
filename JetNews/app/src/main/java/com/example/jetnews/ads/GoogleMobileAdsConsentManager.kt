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

package com.example.jetnews.ads

import android.app.Activity
import android.util.Log
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentForm
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.FormError
import com.google.android.ump.UserMessagingPlatform

/**
 * 管理 Google Mobile Ads 用户同意状态
 *
 * 使用 UMP SDK 处理 GDPR 等隐私合规要求
 */
class GoogleMobileAdsConsentManager private constructor() {
    private var consentForm: ConsentForm? = null

    companion object {
        private const val TAG = "AdMob:ConsentManager"
        private const val TEST_DEBUG_GEOGRAPHY = ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA

        @Volatile
        private var instance: GoogleMobileAdsConsentManager? = null

        fun getInstance(): GoogleMobileAdsConsentManager {
            return instance ?: synchronized(this) {
                instance ?: GoogleMobileAdsConsentManager().also { instance = it }
            }
        }
    }

    /**
     * 检查同意状态
     *
     * @return true 如果用户已经同意或不需要同意，false 如果需要显示同意表单
     */
    fun isConsentRequired(activity: Activity): Boolean {
        val consentInformation = UserMessagingPlatform.getConsentInformation(activity)
        val isRequired = consentInformation.consentStatus == ConsentInformation.ConsentStatus.REQUIRED
        Log.d(TAG, "[同意] 检查同意状态: ${if (isRequired) "需要同意" else "不需要同意"}")
        Log.d(TAG, "[同意] 当前同意状态: ${consentInformation.consentStatus}")
        return isRequired
    }

    /**
     * 是否可以请求广告
     *
     * @return true 如果可以请求广告
     */
    fun canRequestAds(activity: Activity): Boolean {
        val consentInformation = UserMessagingPlatform.getConsentInformation(activity)
        val canRequest = consentInformation.canRequestAds()
        Log.d(TAG, "[同意] 是否可以请求广告: $canRequest")
        return canRequest
    }

    /**
     * 收集同意信息
     *
     * @param activity 当前 Activity
     * @param onConsentFormDismissedListener 同意表单关闭时的回调
     */
    fun collectConsent(
        activity: Activity,
        onConsentFormDismissedListener: ConsentForm.OnConsentFormDismissedListener,
    ) {
        Log.d(TAG, "[同意] 开始收集用户同意信息")
        val consentRequestParameters = ConsentRequestParameters
            .Builder()
            .build()

        val consentInformation = UserMessagingPlatform.getConsentInformation(activity)
        consentInformation.requestConsentInfoUpdate(
            activity,
            consentRequestParameters,
            {
                // 同意信息更新成功
                Log.d(TAG, "[同意] ✅ 同意信息更新成功")
                Log.d(TAG, "[同意] 当前同意状态: ${consentInformation.consentStatus}")
                if (consentInformation.consentStatus == ConsentInformation.ConsentStatus.REQUIRED) {
                    // 需要显示同意表单
                    Log.d(TAG, "[同意] 需要显示同意表单")
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                        if (error != null) {
                            Log.e(TAG, "[同意] ❌ 同意表单显示失败: ${error.message}")
                        } else {
                            Log.d(TAG, "[同意] ✅ 同意表单已关闭")
                        }
                        onConsentFormDismissedListener.onConsentFormDismissed(error)
                    }
                } else {
                    // 不需要显示同意表单
                    Log.d(TAG, "[同意] 不需要显示同意表单，直接继续")
                    onConsentFormDismissedListener.onConsentFormDismissed(null)
                }
            },
            { formError ->
                // 同意信息更新失败
                Log.e(TAG, "[同意] ❌ 同意信息更新失败: ${formError?.message ?: "未知错误"}")
                onConsentFormDismissedListener.onConsentFormDismissed(formError)
            },
        )
    }

    /**
     * 显示隐私选项表单（用于用户更改同意设置）
     */
    fun showPrivacyOptionsForm(
        activity: Activity,
        onConsentFormDismissedListener: ConsentForm.OnConsentFormDismissedListener,
    ) {
        Log.d(TAG, "[同意] 显示隐私选项表单")
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
            if (error != null) {
                Log.e(TAG, "[同意] ❌ 隐私选项表单显示失败: ${error.message}")
            } else {
                Log.d(TAG, "[同意] ✅ 隐私选项表单已关闭")
            }
            onConsentFormDismissedListener.onConsentFormDismissed(error)
        }
    }

    /**
     * 重置同意状态（仅用于测试）
     */
    fun resetConsent(activity: Activity) {
        Log.d(TAG, "[同意] 🔄 重置同意状态（仅用于测试）")
        val consentInformation = UserMessagingPlatform.getConsentInformation(activity)
        consentInformation.reset()
        Log.d(TAG, "[同意] ✅ 同意状态已重置")
    }
}

