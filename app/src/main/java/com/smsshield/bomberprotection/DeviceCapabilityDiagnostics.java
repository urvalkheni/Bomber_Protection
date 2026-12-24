package com.smsshield.bomberprotection;

import android.Manifest;
import android.app.role.RoleManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import android.provider.Telephony;

import androidx.core.content.ContextCompat;

import com.smsshield.core.policy.CompanionProtectionPolicy;

import java.util.Locale;

/**
 * Inspects runtime permissions, roles, listener availability, battery optimization,
 * and OEM family to report protection health without bypassing Android controls.
 */
public final class DeviceCapabilityDiagnostics {
    public enum OemFamily {
        XIAOMI_HYPEROS,
        SAMSUNG_ONEUI,
        OPPO_COLOROS,
        REALME,
        VIVO,
        GOOGLE_PIXEL,
        GENERIC_AOSP
    }

    public enum HealthStatus {
        HEALTHY,
        PARTIAL,
        DEGRADED
    }

    public static final class Report {
        public final int apiLevel;
        public final OemFamily oemFamily;
        public final boolean defaultSmsRoleHeld;
        public final boolean callScreeningRoleHeld;
        public final boolean readContactsGranted;
        public final boolean postNotificationsGranted;
        public final boolean notificationListenerEnabled;
        public final boolean ignoringBatteryOptimizations;
        public final CompanionProtectionPolicy.ProtectionMode effectiveMode;
        public final HealthStatus healthStatus;
        public final String guidance;

        Report(int apiLevel, OemFamily oemFamily, boolean defaultSmsRoleHeld,
               boolean callScreeningRoleHeld, boolean readContactsGranted,
               boolean postNotificationsGranted, boolean notificationListenerEnabled,
               boolean ignoringBatteryOptimizations,
               CompanionProtectionPolicy.ProtectionMode effectiveMode,
               HealthStatus healthStatus, String guidance) {
            this.apiLevel = apiLevel;
            this.oemFamily = oemFamily;
            this.defaultSmsRoleHeld = defaultSmsRoleHeld;
            this.callScreeningRoleHeld = callScreeningRoleHeld;
            this.readContactsGranted = readContactsGranted;
            this.postNotificationsGranted = postNotificationsGranted;
            this.notificationListenerEnabled = notificationListenerEnabled;
            this.ignoringBatteryOptimizations = ignoringBatteryOptimizations;
            this.effectiveMode = effectiveMode;
            this.healthStatus = healthStatus;
            this.guidance = guidance;
        }
    }

    private DeviceCapabilityDiagnostics() {
    }

    public static Report inspect(Context context) {
        Context app = context.getApplicationContext();
        OemFamily oem = detectOemFamily();
        boolean smsRole = isDefaultSmsRoleHeld(app);
        boolean callRole = isCallScreeningRoleHeld(app);
        boolean contacts = ContextCompat.checkSelfPermission(app, Manifest.permission.READ_CONTACTS)
            == PackageManager.PERMISSION_GRANTED;
        boolean postNotifs = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
            || ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS)
            == PackageManager.PERMISSION_GRANTED;
        boolean listener = isNotificationListenerEnabled(app);
        boolean batteryExempt = isIgnoringBatteryOptimizations(app);

        CompanionProtectionPolicy.ProtectionMode effectiveMode = smsRole
            ? CompanionProtectionPolicy.ProtectionMode.FULL_DEFAULT_SMS
            : CompanionProtectionPolicy.ProtectionMode.COMPANION_NOTIFICATION;

        HealthStatus health;
        StringBuilder guidance = new StringBuilder();
        if (smsRole && postNotifs) {
            health = (contacts && batteryExempt) ? HealthStatus.HEALTHY : HealthStatus.PARTIAL;
        } else if (listener && postNotifs) {
            health = HealthStatus.PARTIAL;
            guidance.append("Running in Companion Mode (reduced fidelity; set as Default SMS App for full quarantine). ");
        } else {
            health = HealthStatus.DEGRADED;
            guidance.append("Grant Default SMS App role or Notification Access to enable SMS filtering. ");
        }

        if (!batteryExempt) {
            guidance.append(oemBatteryGuidance(oem));
        }

        return new Report(
            Build.VERSION.SDK_INT,
            oem,
            smsRole,
            callRole,
            contacts,
            postNotifs,
            listener,
            batteryExempt,
            effectiveMode,
            health,
            guidance.toString().trim()
        );
    }

    public static OemFamily detectOemFamily() {
        String brand = Build.BRAND == null ? "" : Build.BRAND.toLowerCase(Locale.US);
        String manufacturer = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER.toLowerCase(Locale.US);
        String combined = brand + " " + manufacturer;
        if (combined.contains("xiaomi") || combined.contains("redmi") || combined.contains("poco")) {
            return OemFamily.XIAOMI_HYPEROS;
        }
        if (combined.contains("samsung")) {
            return OemFamily.SAMSUNG_ONEUI;
        }
        if (combined.contains("oppo")) {
            return OemFamily.OPPO_COLOROS;
        }
        if (combined.contains("realme")) {
            return OemFamily.REALME;
        }
        if (combined.contains("vivo") || combined.contains("iqoo")) {
            return OemFamily.VIVO;
        }
        if (combined.contains("google")) {
            return OemFamily.GOOGLE_PIXEL;
        }
        return OemFamily.GENERIC_AOSP;
    }

    private static String oemBatteryGuidance(OemFamily oem) {
        switch (oem) {
            case XIAOMI_HYPEROS:
                return "HyperOS/MIUI: Enable Autostart and set Battery Saver to No Restrictions for SMS Shield.";
            case SAMSUNG_ONEUI:
                return "One UI: Remove SMS Shield from Sleeping/Deep Sleeping apps.";
            case OPPO_COLOROS:
            case REALME:
                return "ColorOS/Realme UI: Allow background activity and Auto-launch in App Info.";
            case VIVO:
                return "Vivo Funtouch/OriginOS: Allow High Background Power Consumption in Battery settings.";
            default:
                return "Consider exempting SMS Shield from battery optimizations for reliable background state.";
        }
    }

    private static boolean isDefaultSmsRoleHeld(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            RoleManager roleManager = context.getSystemService(RoleManager.class);
            return roleManager != null && roleManager.isRoleHeld(RoleManager.ROLE_SMS);
        }
        return context.getPackageName().equals(Telephony.Sms.getDefaultSmsPackage(context));
    }

    private static boolean isCallScreeningRoleHeld(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            RoleManager roleManager = context.getSystemService(RoleManager.class);
            return roleManager != null && roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING);
        }
        return false;
    }

    private static boolean isNotificationListenerEnabled(Context context) {
        String flat = Settings.Secure.getString(context.getContentResolver(), "enabled_notification_listeners");
        if (flat == null || flat.isEmpty()) {
            return false;
        }
        ComponentName cn = new ComponentName(context, OemSmsNotificationListenerService.class);
        return flat.contains(cn.flattenToString()) || flat.contains(cn.flattenToShortString());
    }

    private static boolean isIgnoringBatteryOptimizations(Context context) {
        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        return pm != null && pm.isIgnoringBatteryOptimizations(context.getPackageName());
    }
}
