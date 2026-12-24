package com.smsshield.bomberprotection;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;

import java.util.concurrent.TimeUnit;

/** Runs local retention cleanup daily, subject to Android job scheduling. */
public final class RetentionJobService extends JobService {
    static final int JOB_ID = 6401;
    private JobParameters activeJob;

    static void schedule(Context context) {
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        if (scheduler == null || scheduler.getPendingJob(JOB_ID) != null) {
            return;
        }
        JobInfo job = new JobInfo.Builder(JOB_ID, new ComponentName(context, RetentionJobService.class))
            .setPeriodic(TimeUnit.DAYS.toMillis(1))
            .setPersisted(true)
            .build();
        if (scheduler.schedule(job) != JobScheduler.RESULT_SUCCESS) {
            ShieldLogger.d("RetentionJobService", "Retention job could not be scheduled");
        }
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        activeJob = params;
        AppExecutors.io().execute(() -> {
            try {
                AttackLogStore.enforceRetention(getApplicationContext(), System.currentTimeMillis());
            } catch (RuntimeException failure) {
                ShieldLogger.d("RetentionJobService", "Retention cleanup will retry at the next scheduled run");
            } finally {
                AppExecutors.mainThread(() -> {
                    if (activeJob == params) {
                        activeJob = null;
                        jobFinished(params, false);
                    }
                });
            }
        });
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        if (activeJob == params) {
            activeJob = null;
        }
        return true;
    }
}
