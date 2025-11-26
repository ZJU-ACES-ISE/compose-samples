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

import android.app.Activity
import android.util.Log
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentForm
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.FormError
import com.google.android.ump.UserMessagingPlatform

/**
 * Google Mobile Ads 合规授权管理器
 * 处理 GDPR/CCPA 等隐私合规要求
 */
class GoogleMobileAdsConsentManager private constructor() {
    private var consentInformation: ConsentInformation? = null
    private var consentForm: ConsentForm? = null

    companion object {
        private const val TAG = "AdMobConsent"
        
        @Volatile
        private var INSTANCE: GoogleMobileAdsConsentManager? = null

        fun getInstance(): GoogleMobileAdsConsentManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: GoogleMobileAdsConsentManager().also { INSTANCE = it }
            }
        }
    }

    /**
     * 是否可以请求广告
     */
    val canRequestAds: Boolean
        get() = consentInformation?.canRequestAds() == true

    /**
     * 初始化合规信息
     * @param activity 当前 Activity
     * @param testDeviceIds 测试设备 ID 列表
     */
    fun initialize(activity: Activity, testDeviceIds: List<String> = emptyList()) {
        Log.d(TAG, "初始化合规管理器")
        
        val debugSettings = ConsentDebugSettings.Builder(activity)
            .apply {
                // 添加测试设备 ID
                testDeviceIds.forEach { deviceId ->
                    addTestDeviceHashedId(deviceId)
                    Log.d(TAG, "添加测试设备: $deviceId")
                }
                // 调试模式：强制显示授权表单（仅用于测试）
                // setDebugGeography(ConsentDebugSettings.DebugGeography.EEA)
            }
            .build()

        val params = ConsentRequestParameters.Builder()
            .setConsentDebugSettings(debugSettings)
            .build()

        consentInformation = UserMessagingPlatform.getConsentInformation(activity)
        consentInformation?.requestConsentInfoUpdate(
            activity,
            params,
            {
                Log.d(TAG, "合规信息更新成功，canRequestAds: ${consentInformation?.canRequestAds()}")
                if (consentInformation?.isConsentFormAvailable() == true) {
                    loadConsentForm(activity)
                }
            },
            { requestConsentError ->
                Log.e(TAG, "合规信息更新失败: ${requestConsentError.message}")
            }
        )
    }

    /**
     * 加载授权表单
     */
    private fun loadConsentForm(activity: Activity) {
        Log.d(TAG, "加载授权表单")
        UserMessagingPlatform.loadConsentForm(
            activity,
            { form ->
                consentForm = form
                Log.d(TAG, "授权表单加载成功")
                if (consentInformation?.consentStatus == ConsentInformation.ConsentStatus.REQUIRED) {
                    showConsentForm(activity)
                }
            },
            { formError ->
                Log.e(TAG, "授权表单加载失败: ${formError.message}")
            }
        )
    }

    /**
     * 显示授权表单
     */
    fun showConsentForm(activity: Activity) {
        Log.d(TAG, "显示授权表单")
        consentForm?.show(
            activity,
            { formError ->
                formError?.let {
                    Log.e(TAG, "授权表单显示失败: ${it.message}")
                    handleFormError(it)
                } ?: Log.e(TAG, "授权表单显示失败: 未知错误")
            }
        )
    }

    /**
     * 处理表单错误
     */
    private fun handleFormError(formError: FormError) {
        when (formError.errorCode) {
            FormError.ErrorCode.INTERNAL_ERROR -> {
                Log.e(TAG, "内部错误: ${formError.message}")
            }
            FormError.ErrorCode.INTERNET_ERROR -> {
                Log.e(TAG, "网络错误: ${formError.message}")
            }
            else -> {
                Log.e(TAG, "未知错误: ${formError.message}")
            }
        }
    }

    /**
     * 打开隐私选项表单（用户可随时修改选择）
     */
    fun showPrivacyOptionsForm(activity: Activity) {
        Log.d(TAG, "打开隐私选项表单")
        UserMessagingPlatform.loadConsentForm(
            activity,
            { form ->
                form.show(
                    activity,
                    { formError ->
                        formError?.let {
                            Log.e(TAG, "隐私选项表单显示失败: ${it.message}")
                        } ?: Log.e(TAG, "隐私选项表单显示失败: 未知错误")
                    }
                )
            },
            { formError ->
                Log.e(TAG, "隐私选项表单加载失败: ${formError.message}")
            }
        )
    }

    /**
     * 获取当前授权状态
     */
    fun getConsentStatus(): Int? {
        return consentInformation?.consentStatus
    }
}

