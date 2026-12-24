package com.smsshield.bomberprotection;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

/**
 * Functional SMS compose screen handling {@code sms:}/{@code smsto:} intents
 * and in-app message composition.
 */
public class ComposeSmsActivity extends AppCompatActivity {
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_compose_sms);

        EditText recipientInput = findViewById(R.id.inputRecipient);
        EditText bodyInput = findViewById(R.id.inputMessageBody);
        Button sendButton = findViewById(R.id.buttonSendSms);

        prefillFromIntent(getIntent(), recipientInput, bodyInput);

        sendButton.setOnClickListener(v -> {
            String recipient = recipientInput.getText().toString().trim();
            String body = bodyInput.getText().toString().trim();
            if (TextUtils.isEmpty(recipient) || TextUtils.isEmpty(body)) {
                Toast.makeText(this, R.string.compose_missing_fields, Toast.LENGTH_SHORT).show();
                return;
            }
            sendButton.setEnabled(false);
            AppExecutors.io().execute(() -> {
                boolean ok = SmsSender.sendSms(getApplicationContext(), recipient, body);
                AppExecutors.mainThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    sendButton.setEnabled(true);
                    Toast.makeText(
                        this,
                        ok ? R.string.sms_sent_ok : R.string.sms_sent_fail,
                        Toast.LENGTH_SHORT
                    ).show();
                    if (ok) {
                        finish();
                    }
                });
            });
        });
    }

    private static void prefillFromIntent(Intent intent, EditText recipientInput, EditText bodyInput) {
        if (intent == null) {
            return;
        }
        Uri data = intent.getData();
        if (data != null && data.getSchemeSpecificPart() != null) {
            String part = data.getSchemeSpecificPart();
            int queryIdx = part.indexOf('?');
            String number = queryIdx >= 0 ? part.substring(0, queryIdx) : part;
            recipientInput.setText(number.trim());
        }
        String extraText = intent.getStringExtra(Intent.EXTRA_TEXT);
        if (extraText == null) {
            extraText = intent.getStringExtra("sms_body");
        }
        if (extraText != null) {
            bodyInput.setText(extraText);
        }
    }
}
