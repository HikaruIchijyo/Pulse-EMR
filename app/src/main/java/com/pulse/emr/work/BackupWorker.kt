package com.pulse.emr.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.pulse.emr.data.BackupFrequency
import com.pulse.emr.data.SettingsStore
import com.pulse.emr.util.BackupManager
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/** Periodic, fully-offline backup of the local database into the user's chosen folder. */
class BackupWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settings = SettingsStore(applicationContext)
        val current = settings.settings.first()
        if (!current.autoBackup || current.backupFolderUri.isBlank()) return Result.success()

        val uri = runCatching { android.net.Uri.parse(current.backupFolderUri) }.getOrNull()
            ?: return Result.success()

        val result = BackupManager.backupNow(applicationContext, uri, settings, BackupManager.BackupSource.AUTO)
        return if (result.ok) Result.success() else Result.retry()
    }
}

object BackupScheduler {
    private const val WORK_NAME = "pulse_auto_backup"

    fun apply(context: Context, enabled: Boolean, frequency: BackupFrequency) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_NAME)
            return
        }
        val request = PeriodicWorkRequestBuilder<BackupWorker>(frequency.days, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
            .build()
        wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }
}
