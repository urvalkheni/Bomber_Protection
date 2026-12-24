package com.smsshield.bomberprotection;

import android.app.Application;

public class ShieldApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        RetentionJobService.schedule(this);
    }
}
