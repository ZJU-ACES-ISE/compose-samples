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

package com.example.jetnews.ui

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import com.example.jetnews.JetnewsApplication
import com.google.android.ump.ConsentForm
import com.google.android.ump.FormError

class MainActivity : ComponentActivity() {
    companion object {
        private const val TAG = "AdMob:MainActivity"
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        Log.d(TAG, "[Activity] onCreate 开始")
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // 检查并收集用户同意（如果需要）
        val application = application as JetnewsApplication
        val consentManager = application.consentManager

        Log.d(TAG, "[Activity] 检查用户同意状态")
        if (consentManager.isConsentRequired(this)) {
            Log.d(TAG, "[Activity] 需要收集用户同意")
            consentManager.collectConsent(
                this,
                object : ConsentForm.OnConsentFormDismissedListener {
                    override fun onConsentFormDismissed(formError: FormError?) {
                        if (formError != null) {
                            Log.e(TAG, "[Activity] ❌ 同意表单关闭时出错: ${formError.message}")
                        } else {
                            Log.d(TAG, "[Activity] ✅ 同意表单已关闭")
                        }
                        // 无论同意结果如何，都继续初始化应用
                        initializeApp(application)
                    }
                },
            )
        } else {
            // 不需要同意，直接初始化应用
            Log.d(TAG, "[Activity] 不需要用户同意，直接初始化应用")
            initializeApp(application)
        }
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    private fun initializeApp(application: JetnewsApplication) {
        Log.d(TAG, "[Activity] 初始化应用 UI")
        val appContainer = application.container
        setContent {
            val widthSizeClass = calculateWindowSizeClass(this).widthSizeClass
            JetnewsApp(appContainer, widthSizeClass)
        }
        Log.d(TAG, "[Activity] ✅ 应用 UI 初始化完成")
    }
}
