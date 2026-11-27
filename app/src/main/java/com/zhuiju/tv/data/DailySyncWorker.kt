package com.zhuiju.tv.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class DailySyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repository = ResourceRepository(applicationContext)
        val syncResult = repository.refreshFromRemote()
        return if (syncResult.errorMessage == null) {
            Result.success()
        } else {
            Result.retry()
        }
    }
}
