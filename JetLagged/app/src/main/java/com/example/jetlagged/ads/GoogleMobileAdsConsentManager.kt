/*
 * Copyright 2022 The Android Open Source Project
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

package com.example.jetlagged.ads

import android.app.Activity
import android.util.Log
import com.example.jetlagged.BuildConfig
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentForm
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.FormError
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * 管理 Google Mobile Ads 同意表单（UMP）
 * 负责在应用启动时显示同意表单，并检查是否可以请求广告
 */
class GoogleMobileAdsConsentManager(private val activity: Activity) {
    companion object {
        private const val TAG = "AdMob_UMP"
        
        // 测试设备 ID，用于调试同意表单
        // 在真实设备上，可以通过 logcat 查看 "To get test ads on this device, set" 获取设备 ID
        private const val TEST_DEVICE_ID = "YOUR_TEST_DEVICE_ID"
    }

    private var consentInformation: ConsentInformation? = null
    private var consentForm: ConsentForm? = null

    /**
     * 检查是否可以请求广告
     */
    val canRequestAds: Boolean
        get() {
            val info = consentInformation ?: return false
            val status = info.consentStatus
            val canRequest = status == ConsentInformation.ConsentStatus.OBTAINED ||
                    status == ConsentInformation.ConsentStatus.NOT_REQUIRED
            Log.d(TAG, "canRequestAds: $canRequest (status: $status)")
            return canRequest
        }

    /**
     * 初始化同意信息并请求同意表单
     * @param onConsentFormLoaded 同意表单加载成功回调
     * @param onConsentFormError 同意表单加载失败回调
     */
    suspend fun requestConsentInfoUpdate(
        onConsentFormLoaded: () -> Unit = {},
        onConsentFormError: (FormError) -> Unit = {}
    ) = suspendCancellableCoroutine<Unit> { continuation ->
        Log.d(TAG, "requestConsentInfoUpdate: 开始请求同意信息")

        // 创建同意请求参数
        val params = ConsentRequestParameters.Builder()
            .apply {
                // 调试设置（仅在调试构建中使用）
                if (BuildConfig.DEBUG) {
                    val debugSettings = ConsentDebugSettings.Builder(activity)
                        .setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
                        .addTestDeviceHashedId(TEST_DEVICE_ID)
                        .build()
                    setConsentDebugSettings(debugSettings)
                    Log.d(TAG, "requestConsentInfoUpdate: 使用调试模式")
                }
            }
            .build()

        consentInformation = UserMessagingPlatform.getConsentInformation(activity)

        consentInformation?.requestConsentInfoUpdate(
            activity,
            params,
            object : ConsentInformation.OnConsentInfoUpdateSuccessListener {
                override fun onConsentInfoUpdateSuccess() {
                    Log.d(TAG, "requestConsentInfoUpdate: 同意信息更新成功")
                    continuation.resume(Unit)
                    onConsentFormLoaded()
                }
            },
            object : ConsentInformation.OnConsentInfoUpdateFailureListener {
                override fun onConsentInfoUpdateFailure(formError: FormError) {
                    Log.e(TAG, "requestConsentInfoUpdate: 同意信息更新失败 - ${formError.message} (code: ${formError.errorCode})")
                    continuation.resume(Unit)
                    onConsentFormError(formError)
                }
            }
        )
    }

    /**
     * 加载并显示同意表单
     * @param onConsentFormDismissed 表单关闭回调，参数表示用户是否同意
     */
    suspend fun loadAndShowConsentForm(
        onConsentFormDismissed: (Boolean) -> Unit = {}
    ) = suspendCancellableCoroutine<Unit> { continuation ->
        val info = consentInformation ?: run {
            Log.e(TAG, "loadAndShowConsentForm: consentInformation 为空")
            continuation.resume(Unit)
            return@suspendCancellableCoroutine
        }

        // 检查是否需要显示同意表单
        if (info.consentStatus == ConsentInformation.ConsentStatus.NOT_REQUIRED) {
            Log.d(TAG, "loadAndShowConsentForm: 不需要显示同意表单")
            continuation.resume(Unit)
            onConsentFormDismissed(true)
            return@suspendCancellableCoroutine
        }

        Log.d(TAG, "loadAndShowConsentForm: 开始加载同意表单")

        UserMessagingPlatform.loadConsentForm(
            activity,
            object : UserMessagingPlatform.OnConsentFormLoadSuccessListener {
                override fun onConsentFormLoadSuccess(form: ConsentForm) {
                    Log.d(TAG, "loadAndShowConsentForm: 同意表单加载成功")
                    consentForm = form
                    form.show(
                        activity,
                        object : ConsentForm.OnConsentFormDismissedListener {
                            override fun onConsentFormDismissed(formError: FormError?) {
                                if (formError != null) {
                                    Log.e(TAG, "loadAndShowConsentForm: 表单显示错误 - ${formError.message} (code: ${formError.errorCode})")
                                } else {
                                    val status = info.consentStatus
                                    val hasConsent = status == ConsentInformation.ConsentStatus.OBTAINED
                                    Log.d(TAG, "loadAndShowConsentForm: 表单已关闭，用户同意状态: $hasConsent (status: $status)")
                                    onConsentFormDismissed(hasConsent)
                                }
                                continuation.resume(Unit)
                            }
                        }
                    )
                }
            },
            object : UserMessagingPlatform.OnConsentFormLoadFailureListener {
                override fun onConsentFormLoadFailure(formError: FormError) {
                    Log.e(TAG, "loadAndShowConsentForm: 同意表单加载失败 - ${formError.message} (code: ${formError.errorCode})")
                    continuation.resume(Unit)
                    onConsentFormDismissed(false)
                }
            }
        )
    }

    /**
     * 重置同意状态（用于测试）
     */
    fun resetConsentState() {
        Log.d(TAG, "resetConsentState: 重置同意状态")
        consentInformation?.reset()
    }

    /**
     * 获取当前同意状态
     * 注意：由于 UMP API 的类型推断问题，这里需要进行类型转换
     */
    @Suppress("UNCHECKED_CAST")
    fun getConsentStatus(): ConsentInformation.ConsentStatus? {
        val info = consentInformation ?: return null
        // consentStatus 属性在某些情况下被推断为 Int，但实际应该是枚举类型
        // 直接进行类型转换
        return info.consentStatus as? ConsentInformation.ConsentStatus
    }
}

