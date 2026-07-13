package com.anto426.glo

import android.app.Application
import com.anto426.glo.data.display.DisplayMessageRepository
import com.anto426.glo.data.session.SessionHistoryRepository
import com.anto426.glo.sdk.android.AndroidGloSdk
import com.anto426.glo.sdk.api.GloDeviceManager
import com.anto426.glo.sdk.api.cloud.GloCloudClient
import com.anto426.glo.sdk.cloud.android.AndroidGloCloud

class GlowApplication : Application() {
    private val managerDelegate = lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AndroidGloSdk.create(this)
    }
    val deviceManager: GloDeviceManager
        get() = managerDelegate.value

    private val cloudDelegate = lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AndroidGloCloud.create(this)
    }
    val cloudClient: GloCloudClient
        get() = cloudDelegate.value

    val sessionHistoryRepository: SessionHistoryRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        SessionHistoryRepository(this)
    }

    val displayMessageRepository: DisplayMessageRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        DisplayMessageRepository(this)
    }

    override fun onTerminate() {
        if (managerDelegate.isInitialized()) deviceManager.close()
        if (cloudDelegate.isInitialized()) cloudClient.close()
        super.onTerminate()
    }
}
