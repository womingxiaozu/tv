package com.zhuiju.tv

import android.app.Application
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.zhuiju.tv.data.DailySyncWorker
import com.zhuiju.tv.data.TvSettingsStore
import java.util.concurrent.TimeUnit

class ZhuijuTvApp : Application() {

    override fun onCreate() {
        super.onCreate()
        TvSettingsStore(this).loadIntoRuntime()
        scheduleDailySync()
    }

    private fun scheduleDailySync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<DailySyncWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "daily_zhuiju_sync",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
