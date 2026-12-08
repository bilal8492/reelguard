package com.reelguard

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.reelguard.billing.BillingRepository
import com.reelguard.data.datastore.SettingsRepository
import com.reelguard.data.repo.ClockEvents
import com.reelguard.data.repo.UsageStats
import com.reelguard.detection.DetectionEngine
import com.reelguard.di.ApplicationScope
import com.reelguard.widget.GlanceWidgetRefresher
import com.reelguard.work.WorkScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class ReelGuardApp : Application(), Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory

    @Inject lateinit var engine: DetectionEngine

    @Inject lateinit var scheduler: WorkScheduler

    @Inject lateinit var clock: ClockEvents

    @Inject lateinit var widgetRefresher: GlanceWidgetRefresher

    @Inject lateinit var usageStats: UsageStats

    @Inject lateinit var settings: SettingsRepository

    @Inject lateinit var billing: BillingRepository

    @Inject
    @ApplicationScope
    lateinit var appScope: CoroutineScope

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        appScope.launch { settings.markEarlyUserOnce() }
        billing.refresh()
        clock.start()
        engine.start()
        widgetRefresher.start()
        usageStats.start()
        scheduler.schedule()
    }
}
