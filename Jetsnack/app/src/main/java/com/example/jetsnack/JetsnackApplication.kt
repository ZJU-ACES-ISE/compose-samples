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

package com.example.jetsnack

import android.app.Activity
import android.app.Application
import android.util.Log

/**
 * Application class for Jetsnack app.
 */
class JetsnackApplication : Application() {

    val appOpenAdManager: AppOpenAdManager by lazy {
        AppOpenAdManager(this)
    }

    companion object {
        private const val TAG = "OpenAdLifecycle"
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "JetsnackApplication onCreate")
        // AppOpenAdManager is initialized lazily when first accessed
    }

    /**
     * Show app open ad if available.
     */
    fun showAdIfAvailable(activity: Activity, onAdDismissed: (() -> Unit)? = null) {
        appOpenAdManager.showAdIfAvailable(activity, onAdDismissed)
    }
}

