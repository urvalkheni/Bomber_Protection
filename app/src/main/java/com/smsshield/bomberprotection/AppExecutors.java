package com.smsshield.bomberprotection;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Shared bounded executors for off-main-thread Room, Contacts, and SMS receiver work.
 */
public final class AppExecutors {
    private static final int RECEIVER_QUEUE_CAPACITY = 200;

    private static final ExecutorService IO_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "shield-io");
        t.setDaemon(true);
        return t;
    });

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private AppExecutors() {
    }

    public static ExecutorService io() {
        return IO_EXECUTOR;
    }

    public static void mainThread(Runnable runnable) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runnable.run();
        } else {
            MAIN_HANDLER.post(runnable);
        }
    }

    public static ThreadPoolExecutor createBoundedSmsExecutor(RejectedExecutionHandler overflowHandler) {
        return new ThreadPoolExecutor(
            1,
            1,
            60L,
            TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(RECEIVER_QUEUE_CAPACITY),
            r -> {
                Thread t = new Thread(r, "shield-sms-worker");
                t.setDaemon(true);
                return t;
            },
            overflowHandler
        );
    }
}
