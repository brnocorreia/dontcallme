package io.github.brnocorreia.dontcallme

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import java.util.concurrent.TimeUnit

/** Verificação diária: avisa se outro app virou o filtro de chamadas. */
class ProtectionCheckService : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        if (isProtectionActive(this)) {
            ProtectionAlert.cancel(this)
        } else {
            ProtectionAlert.show(this)
        }
        PauseControl.checkProtection(this)
        PauseControl.remindEndlessPause(this)
        return false
    }

    override fun onStopJob(params: JobParameters): Boolean = false

    companion object {
        private const val JOB_ID = 1

        /** Agendar de novo recomeçaria a contagem de um dia, então só agenda se ainda não houver. */
        fun schedule(context: Context) {
            val scheduler = context.getSystemService(JobScheduler::class.java)
            if (scheduler.getPendingJob(JOB_ID) != null) return
            scheduler.schedule(
                JobInfo.Builder(JOB_ID, ComponentName(context, ProtectionCheckService::class.java))
                    .setPeriodic(TimeUnit.DAYS.toMillis(1))
                    .setPersisted(true) // continua após reiniciar o aparelho
                    .build(),
            )
        }
    }
}
