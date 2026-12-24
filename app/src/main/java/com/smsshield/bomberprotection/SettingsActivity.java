package com.smsshield.bomberprotection;

import android.app.role.RoleManager;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.smsshield.core.policy.CompanionProtectionPolicy;

/**
 * Protection settings, call-screening toggles, device diagnostics, and DPDP data erasure.
 */
public class SettingsActivity extends AppCompatActivity {
    private TextView diagnosticsText;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        Switch fraudAlertSwitch = findViewById(R.id.switchFraudAlerts);
        Switch callScreeningSwitch = findViewById(R.id.switchCallScreening);
        Switch rejectCallsSwitch = findViewById(R.id.switchRejectCallsDuringFlood);
        Switch emergencyCallSwitch = findViewById(R.id.switchEmergencyCallLockdown);
        Switch companionModeSwitch = findViewById(R.id.switchCompanionMode);
        diagnosticsText = findViewById(R.id.textDiagnostics);
        Button requestCallRoleBtn = findViewById(R.id.buttonRequestCallRole);
        Button wipeDataBtn = findViewById(R.id.buttonWipeData);

        fraudAlertSwitch.setChecked(SettingsStore.isFraudAlertEnabled(this));
        callScreeningSwitch.setChecked(SettingsStore.isCallScreeningEnabled(this));
        rejectCallsSwitch.setChecked(SettingsStore.isRejectCallsDuringFlood(this));
        emergencyCallSwitch.setChecked(SettingsStore.isEmergencyCallLockdown(this));
        companionModeSwitch.setChecked(
            SettingsStore.getProtectionMode(this) == CompanionProtectionPolicy.ProtectionMode.COMPANION_NOTIFICATION
        );

        fraudAlertSwitch.setOnCheckedChangeListener((b, checked) -> SettingsStore.setFraudAlertEnabled(this, checked));
        callScreeningSwitch.setOnCheckedChangeListener((b, checked) -> SettingsStore.setCallScreeningEnabled(this, checked));
        rejectCallsSwitch.setOnCheckedChangeListener((b, checked) -> SettingsStore.setRejectCallsDuringFlood(this, checked));
        emergencyCallSwitch.setOnCheckedChangeListener((b, checked) -> SettingsStore.setEmergencyCallLockdown(this, checked));
        companionModeSwitch.setOnCheckedChangeListener((b, checked) ->
            SettingsStore.setProtectionMode(
                this,
                checked
                    ? CompanionProtectionPolicy.ProtectionMode.COMPANION_NOTIFICATION
                    : CompanionProtectionPolicy.ProtectionMode.FULL_DEFAULT_SMS
            )
        );

        requestCallRoleBtn.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                RoleManager rm = getSystemService(RoleManager.class);
                if (rm != null && !rm.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
                    startActivity(rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING));
                } else {
                    Toast.makeText(this, R.string.call_role_already_held, Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, R.string.call_role_api29_required, Toast.LENGTH_SHORT).show();
            }
        });

        wipeDataBtn.setOnClickListener(v -> new AlertDialog.Builder(this)
            .setTitle(R.string.wipe_data_title)
            .setMessage(R.string.wipe_data_confirm)
            .setPositiveButton(R.string.wipe_data_proceed, (dialog, which) ->
                AppExecutors.io().execute(() -> {
                    boolean erased = PrivacyPolicyManager.wipeAllUserData(getApplicationContext());
                    AppExecutors.mainThread(() -> {
                        if (!isFinishing() && !isDestroyed()) {
                            Toast.makeText(this, erased ? R.string.wipe_data_done : R.string.wipe_data_failed, Toast.LENGTH_SHORT).show();
                            refreshDiagnostics();
                        }
                    });
                })
            )
            .setNegativeButton(android.R.string.cancel, null)
            .show());

        refreshDiagnostics();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshDiagnostics();
    }

    private void refreshDiagnostics() {
        DeviceCapabilityDiagnostics.Report report = DeviceCapabilityDiagnostics.inspect(this);
        String summary = getString(
            R.string.diagnostics_template,
            report.healthStatus.name(),
            report.effectiveMode.name(),
            report.oemFamily.name(),
            report.apiLevel,
            report.defaultSmsRoleHeld ? getString(R.string.default_sms_yes) : getString(R.string.default_sms_no),
            report.callScreeningRoleHeld ? getString(R.string.default_sms_yes) : getString(R.string.default_sms_no),
            report.notificationListenerEnabled ? getString(R.string.default_sms_yes) : getString(R.string.default_sms_no),
            report.ignoringBatteryOptimizations ? getString(R.string.default_sms_yes) : getString(R.string.default_sms_no),
            report.guidance.isEmpty() ? getString(R.string.diagnostics_all_ok) : report.guidance
        );
        diagnosticsText.setText(summary);
    }
}
