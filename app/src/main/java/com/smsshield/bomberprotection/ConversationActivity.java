package com.smsshield.bomberprotection;

import android.database.Cursor;
import android.os.Bundle;
import android.provider.Telephony;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * Displays chronological messages for a single conversation and allows quick reply.
 */
public class ConversationActivity extends AppCompatActivity {
    public static final String EXTRA_ADDRESS = "address";

    private String address = "";
    private ListView listView;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_conversation);

        address = getIntent() != null ? getIntent().getStringExtra(EXTRA_ADDRESS) : "";
        if (address == null) {
            address = "";
        }

        TextView header = findViewById(R.id.textConversationAddress);
        header.setText(address.isEmpty() ? getString(R.string.unknown_sender_label) : address);

        listView = findViewById(R.id.listConversation);
        EditText replyInput = findViewById(R.id.inputReply);
        Button sendButton = findViewById(R.id.buttonSendReply);

        sendButton.setOnClickListener(v -> {
            String reply = replyInput.getText().toString().trim();
            if (TextUtils.isEmpty(address) || TextUtils.isEmpty(reply)) {
                return;
            }
            sendButton.setEnabled(false);
            AppExecutors.io().execute(() -> {
                boolean ok = SmsSender.sendSms(getApplicationContext(), address, reply);
                AppExecutors.mainThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    sendButton.setEnabled(true);
                    if (ok) {
                        replyInput.setText("");
                        loadMessagesAsync();
                    } else {
                        Toast.makeText(this, R.string.sms_sent_fail, Toast.LENGTH_SHORT).show();
                    }
                });
            });
        });

        loadMessagesAsync();
    }

    private void loadMessagesAsync() {
        AppExecutors.io().execute(() -> {
            List<String> rows = new ArrayList<>();
            String[] projection = new String[]{
                Telephony.Sms.BODY,
                Telephony.Sms.DATE,
                Telephony.Sms.TYPE
            };
            String selection = Telephony.Sms.ADDRESS + " = ?";
            String[] args = new String[]{address};

            try (Cursor cursor = getContentResolver().query(
                Telephony.Sms.CONTENT_URI,
                projection,
                selection,
                args,
                Telephony.Sms.DATE + " DESC LIMIT 100"
            )) {
                if (cursor != null) {
                    int bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY);
                    int dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE);
                    int typeIdx = cursor.getColumnIndex(Telephony.Sms.TYPE);
                    while (cursor.moveToNext()) {
                        String body = bodyIdx >= 0 ? cursor.getString(bodyIdx) : "";
                        long date = dateIdx >= 0 ? cursor.getLong(dateIdx) : 0L;
                        int type = typeIdx >= 0 ? cursor.getInt(typeIdx) : Telephony.Sms.MESSAGE_TYPE_INBOX;
                        String dir = type == Telephony.Sms.MESSAGE_TYPE_SENT ? "You" : address;
                        String when = DateFormat.format("dd MMM HH:mm", new Date(date)).toString();
                        rows.add(dir + " (" + when + ")\n" + (body == null ? "" : body));
                    }
                }
            } catch (Exception ignored) {
            }

            Collections.reverse(rows);
            if (rows.isEmpty()) {
                rows.add(getString(R.string.conversation_empty));
            }

            AppExecutors.mainThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                listView.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, rows));
            });
        });
    }
}
