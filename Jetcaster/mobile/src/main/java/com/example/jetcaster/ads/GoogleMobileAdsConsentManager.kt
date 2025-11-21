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

package com.example.jetcaster.ads

import android.app.Activity
import android.util.Log
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentForm
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.FormError
import com.google.android.ump.UserMessagingPlatform

/**
 * 管理 Google Mobile Ads 同意流程（UMP - User Messaging Platform）
 * 
 * 仅在 UMP 同意流程成功后才允许加载广告。
 * 如需隐私选项，提供入口供用户重新选择。
 */
class GoogleMobileAdsConsentManager private constructor() {
    
    private var consentInformation: ConsentInformation? = null
    private var consentForm: ConsentForm? = null
    
    companion object {
        private const val TAG = "ConsentManager"
        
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
    fun initialize(activity: Activity) {
        consentInformation = UserMessagingPlatform.getConsentInformation(activity)
        
        // 配置同意请求参数
        val params = ConsentRequestParameters.Builder().build()
        
        // 检查同意状态
        consentInformation?.requestConsentInfoUpdate(
            activity,
            params,
            {
                // 同意信息更新成功
                Log.d(TAG, "Consent info updated successfully")
                if (consentInformation?.canRequestAds() == true) {
                    Log.d(TAG, "Can request ads: true")
                }
            },
            { error ->
                // 同意信息更新失败
                Log.e(TAG, "Failed to update consent info: ${error.message}")
            }
        )
    }
    
    /**
     * 检查是否可以请求广告
     * 仅在 UMP 同意流程成功后才返回 true
     */
    fun canRequestAds(): Boolean {
        return consentInformation?.canRequestAds() == true
    }
    
    /**
     * 检查是否需要显示同意表单
     */
    fun isConsentFormAvailable(): Boolean {
        return consentInformation?.isConsentFormAvailable == true
    }
    
    /**
     * 加载同意表单
     */
    fun loadConsentForm(
        activity: Activity,
        onConsentFormLoaded: () -> Unit,
        onConsentFormError: (String) -> Unit
    ) {
        UserMessagingPlatform.loadConsentForm(
            activity,
            { form ->
                consentForm = form
                onConsentFormLoaded()
            },
            { error ->
                val errorMessage = "Error loading consent form: ${error.message}"
                Log.e(TAG, errorMessage)
                onConsentFormError(errorMessage)
            }
        )
    }
    
    /**
     * 显示同意表单
     */
    fun showConsentForm(
        activity: Activity,
        onConsentFormDismissed: () -> Unit
    ) {
        consentForm?.show(
            activity,
            { formError ->
                if (formError != null) {
                    Log.e(TAG, "Error showing consent form: ${formError.message}")
                }
                onConsentFormDismissed()
            }
        )
    }
    
    /**
     * 提供隐私选项入口
     * 允许用户重新选择隐私设置
     */
    fun showPrivacyOptionsForm(
        activity: Activity,
        onPrivacyOptionsFormDismissed: () -> Unit
    ) {
        if (consentInformation?.privacyOptionsRequirementStatus == 
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED) {
            UserMessagingPlatform.showPrivacyOptionsForm(
                activity,
                { formError ->
                    if (formError != null) {
                        Log.e(TAG, "Error showing privacy options form: ${formError.message}")
                    }
                    onPrivacyOptionsFormDismissed()
                }
            )
        } else {
            Log.d(TAG, "Privacy options form not required")
            onPrivacyOptionsFormDismissed()
        }
    }
    
    /**
     * 重置同意状态（用于测试）
     */
    fun reset() {
        consentInformation?.reset()
        consentForm = null
    }
}

