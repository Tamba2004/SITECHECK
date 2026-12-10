package com.sitecheck.sync

import android.app.Application
import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class SyncWorker(contexte: Context, params: WorkerParameters) : CoroutineWorker(contexte, params) {

    override suspend fun doWork(): Result {
        val r = Synchro.envoyerTout(applicationContext as Application)
        // S'il reste des erreurs, WorkManager réessaie plus tard tout seul
        return if (r.erreurs > 0) Result.retry() else Result.success()
    }
}

// Demande un envoi dès qu'une connexion réseau est disponible
fun planifierSynchro(contexte: Context) {
    val contraintes = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()
    val demande = OneTimeWorkRequestBuilder<SyncWorker>()
        .setConstraints(contraintes)
        .setBackoffCriteria(BackoffPolicy.LINEAR, 30, TimeUnit.SECONDS)
        .build()
    WorkManager.getInstance(contexte)
        .enqueueUniqueWork("synchro", ExistingWorkPolicy.KEEP, demande)
}