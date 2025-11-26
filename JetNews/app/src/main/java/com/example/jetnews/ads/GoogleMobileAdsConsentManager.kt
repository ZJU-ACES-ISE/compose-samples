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
import com.google.android.ump.UserMessagingPlatform

/**
 * 管理 Google Mobile Ads 用户同意（UMP - User Messaging Platform）
 *
 * 仅在用户同意后才允许加载广告。如果用户需要隐私选项，提供入口。
 */
class GoogleMobileAdsConsentManager private constructor() {
    private var consentForm: ConsentForm? = null
    private var consentInformation: ConsentInformation? = null

    companion object {
        private const val TAG = "AdMob:Consent"
        // Logcat 搜索关键字: AdMob:Consent

        @Volatile
        private var instance: GoogleMobileAdsConsentManager? = null

        fun getInstance(): GoogleMobileAdsConsentManager {
            return instance ?: synchronized(this) {
                instance ?: GoogleMobileAdsConsentManager().also { instance = it }
            }
        }
    }

    /**
     * 初始化同意信息并请求同意
     *
     * @param activity 用于显示同意表单的 Activity
     * @param isDebugMode 是否为调试模式（用于测试）
     * @param testDeviceId 测试设备 ID（仅在调试模式下使用）
     * @param skipConsent 是否跳过同意请求（仅在调试模式下有效，直接绕过同意流程）
     * @param onConsentFormDismissedListener 同意表单关闭时的回调
     */
    fun gatherConsent(
        activity: Activity,
        isDebugMode: Boolean = false,
        testDeviceId: String? = null,
        skipConsent: Boolean = false,
        onConsentFormDismissedListener: () -> Unit = {},
    ) {
        Log.d(TAG, "[LIFECYCLE] gatherConsent() called")
        Log.d(TAG, "[CONFIG] Debug mode: $isDebugMode, Test device ID: ${testDeviceId ?: "Not set"}, Skip consent: $skipConsent")
        
        // 如果设置了跳过同意，直接触发回调（仅在调试模式下）
        if (skipConsent && isDebugMode) {
            Log.w(TAG, "[CONFIG] Skipping consent flow - bypassing user consent request")
            consentInformation = UserMessagingPlatform.getConsentInformation(activity)
            // 在调试模式下，设置同意状态为已同意（通过设置非 EEA 地理区域）
            val params = ConsentRequestParameters.Builder().apply {
                val debugSettingsBuilder = ConsentDebugSettings.Builder(activity)
                // 设置调试地理区域为非 EEA（非欧洲经济区），这样就不需要同意请求
                debugSettingsBuilder.setDebugGeography(
                    ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_NOT_EEA,
                )
                Log.d(TAG, "[CONFIG] Debug geography set to NOT_EEA to bypass consent")
                
                testDeviceId?.let {
                    debugSettingsBuilder.addTestDeviceHashedId(it)
                    Log.d(TAG, "[CONFIG] Added test device ID: $it")
                }
                
                val debugSettings = debugSettingsBuilder.build()
                setConsentDebugSettings(debugSettings)
            }.build()
            
            // 请求一次以更新状态，但不会显示表单
            consentInformation?.requestConsentInfoUpdate(
                activity,
                params,
                {
                    Log.i(TAG, "[CONFIG] Consent bypassed - status updated")
                    onConsentFormDismissedListener()
                },
                {
                    // 即使失败也继续，因为我们要绕过同意
                    Log.w(TAG, "[CONFIG] Consent bypassed despite error: ${it.message}")
                    onConsentFormDismissedListener()
                },
            )
            return
        }
        
        val params = ConsentRequestParameters.Builder().apply {
            if (isDebugMode) {
                // 调试模式：配置测试设备
                Log.d(TAG, "[CONFIG] Setting up debug consent settings")
                val debugSettingsBuilder = ConsentDebugSettings.Builder(activity)
                
                // 设置调试地理区域为 EEA（欧洲经济区）
                // UMP SDK 2.0.0 使用 DEBUG_GEOGRAPHY_EEA
                // 如果编译错误提示 "Unresolved reference 'DEBUG_GEOGRAPHY_EEA'",
                // 请检查 UMP SDK 版本，或尝试以下替代方案：
                // 1. 使用 ConsentDebugSettings.DebugGeography.EEA (如果存在)
                // 2. 暂时注释掉 setDebugGeography 这行，只使用测试设备 ID
                debugSettingsBuilder.setDebugGeography(
                    ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA,
                )
                Log.d(TAG, "[CONFIG] Debug geography set to EEA")
                
                // 如果提供了测试设备 ID，则添加
                testDeviceId?.let {
                    debugSettingsBuilder.addTestDeviceHashedId(it)
                    Log.d(TAG, "[CONFIG] Added test device ID: $it")
                }
                
                val debugSettings = debugSettingsBuilder.build()
                setConsentDebugSettings(debugSettings)
                Log.d(TAG, "[CONFIG] Debug settings configured")
            }
        }.build()

        consentInformation = UserMessagingPlatform.getConsentInformation(activity)
        
        // 先检查当前同意状态，如果已经同意则立即触发回调（无需等待网络请求）
        val currentStatus = consentInformation?.consentStatus
        val canRequestNow = currentStatus == ConsentInformation.ConsentStatus.OBTAINED ||
            currentStatus == ConsentInformation.ConsentStatus.NOT_REQUIRED
        
        if (canRequestNow) {
            Log.i(TAG, "[LIFECYCLE] User already consented (status: $currentStatus), triggering callback immediately")
            Log.d(TAG, "[LIFECYCLE] This allows first ad to load immediately on app start")
            // 用户已经同意，立即触发回调，无需等待网络请求
            onConsentFormDismissedListener()
            return
        }
        
        Log.d(TAG, "[LIFECYCLE] Requesting consent info update from UMP SDK")
        consentInformation?.requestConsentInfoUpdate(
            activity,
            params,
            {
                // 同意信息更新成功
                Log.i(TAG, "[LIFECYCLE] Consent info update successful")
                val updatedStatus = consentInformation?.consentStatus
                Log.d(TAG, "[CONSENT] Current consent status: $updatedStatus")
                Log.d(TAG, "[CONSENT] Consent form available: ${consentInformation?.isConsentFormAvailable}")
                
                if (consentInformation?.isConsentFormAvailable == true) {
                    Log.d(TAG, "[LIFECYCLE] Loading and showing consent form")
                    loadAndShowConsentForm(activity, onConsentFormDismissedListener)
                } else {
                    // 不需要显示同意表单，直接继续
                    Log.i(TAG, "[LIFECYCLE] Consent form not available, proceeding without form")
                    onConsentFormDismissedListener()
                }
            },
            {
                // 同意信息更新失败
                Log.e(TAG, "[ERROR] Failed to request consent info update")
                Log.e(TAG, "[ERROR] Error message: ${it.message}")
                Log.e(TAG, "[ERROR] Error code: ${it.errorCode}")
                onConsentFormDismissedListener()
            },
        )
    }

    /**
     * 加载并显示同意表单
     */
    private fun loadAndShowConsentForm(
        activity: Activity,
        onConsentFormDismissedListener: () -> Unit,
    ) {
        Log.d(TAG, "[LIFECYCLE] loadAndShowConsentForm() - Loading consent form from UMP SDK")
        UserMessagingPlatform.loadConsentForm(
            activity,
            { form ->
                Log.i(TAG, "[LIFECYCLE] Consent form loaded successfully")
                consentForm = form
                val status = consentInformation?.consentStatus
                Log.d(TAG, "[CONSENT] Consent status before showing form: $status")
                
                if (consentInformation?.consentStatus == ConsentInformation.ConsentStatus.REQUIRED) {
                    Log.i(TAG, "[LIFECYCLE] Showing consent form to user")
                    form.show(activity) {
                        // 同意表单关闭
                        val finalStatus = consentInformation?.consentStatus
                        Log.i(TAG, "[LIFECYCLE] Consent form dismissed")
                        Log.d(TAG, "[CONSENT] Final consent status: $finalStatus")
                        Log.d(TAG, "[CONSENT] Can request ads: ${canRequestAds()}")
                        onConsentFormDismissedListener()
                    }
                } else {
                    // 不需要显示表单
                    Log.d(TAG, "[LIFECYCLE] Consent form not required (status: $status), skipping display")
                    onConsentFormDismissedListener()
                }
            },
            {
                // 加载同意表单失败
                Log.e(TAG, "[ERROR] Failed to load consent form")
                Log.e(TAG, "[ERROR] Error message: ${it.message}")
                Log.e(TAG, "[ERROR] Error code: ${it.errorCode}")
                onConsentFormDismissedListener()
            },
        )
    }

    /**
     * 检查是否可以加载广告
     *
     * @return true 如果可以加载广告，false 否则
     */
    fun canRequestAds(): Boolean {
        val result = consentInformation?.let {
            val status = it.consentStatus
            val canRequest = status == ConsentInformation.ConsentStatus.OBTAINED ||
                status == ConsentInformation.ConsentStatus.NOT_REQUIRED
            Log.v(TAG, "[CONSENT] canRequestAds() - Status: $status, Can request: $canRequest")
            canRequest
        } ?: run {
            Log.w(TAG, "[CONSENT] canRequestAds() - ConsentInformation is null, returning false")
            false
        }
        return result
    }

    /**
     * 检查是否需要显示隐私选项表单
     *
     * @return true 如果需要显示隐私选项，false 否则
     */
    fun isPrivacyOptionsRequired(): Boolean {
        return consentInformation?.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }

    /**
     * 显示隐私选项表单
     *
     * @param activity 用于显示表单的 Activity
     */
    fun showPrivacyOptionsForm(activity: Activity) {
        Log.d(TAG, "[LIFECYCLE] showPrivacyOptionsForm() called")
        if (consentForm != null) {
            Log.i(TAG, "[LIFECYCLE] Showing privacy options form")
            consentForm?.show(activity) {
                // 隐私选项表单关闭
                val status = consentInformation?.consentStatus
                Log.i(TAG, "[LIFECYCLE] Privacy options form dismissed")
                Log.d(TAG, "[CONSENT] Consent status after privacy options: $status")
            }
        } else {
            Log.w(TAG, "[ERROR] Privacy options form not available (consentForm is null)")
        }
    }

    /**
     * 重置同意状态（用于测试）
     */
    fun resetConsent() {
        Log.d(TAG, "[LIFECYCLE] resetConsent() - Resetting consent information")
        consentInformation?.reset()
        Log.d(TAG, "[LIFECYCLE] Consent information reset completed")
    }
}

