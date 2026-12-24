package com.smsshield.bomberprotection;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.provider.Telephony;
import android.text.format.DateFormat;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Displays recent SMS threads from {@link Telephony.Sms#CONTENT_URI} off the main thread.
 */
public class InboxActivity extends AppCompatActivity {
    private ListView listView;
    private final List<String> threadAddresses = new ArrayList<>();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inbox);

        listView = findViewById(R.id.listInbox);
        Button composeButton = findViewById(R.id.buttonNewSms);

        composeButton.setOnClickListener(v -> startActivity(new Intent(this, ComposeSmsActivity.class)));

        listView.setOnItemClickListener((parent, view, position, id) -> {
            if (position < 0 || position >= threadAddresses.size()) {
                return;
            }
            Intent intent = new Intent(this, ConversationActivity.class);
            intent.putExtra(ConversationActivity.EXTRA_ADDRESS, threadAddresses.get(position));
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadThreadsAsync();
    }

    private void loadThreadsAsync() {
        AppExecutors.io().execute(() -> {
            Map<String, String> latestPreview = new LinkedHashMap<>();
            String[] projection = new String[]{
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE
            };
            try (Cursor cursor = getContentResolver().query(
                Telephony.Sms.CONTENT_URI,
                projection,
                null,
                null,
                Telephony.Sms.DATE + " DESC LIMIT 200"
            )) {
                if (cursor != null) {
                    int addrIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS);
                    int bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY);
                    int dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE);
                    while (cursor.moveToNext()) {
                        String addr = addrIdx >= 0 ? cursor.getString(addrIdx) : "";
                        String body = bodyIdx >= 0 ? cursor.getString(bodyIdx) : "";
                        long date = dateIdx >= 0 ? cursor.getLong(dateIdx) : 0L;
                        String safeAddr = (addr == null || addr.trim().isEmpty()) ? "UNKNOWN" : addr.trim();
                        if (!latestPreview.containsKey(safeAddr)) {
                            String when = DateFormat.format("dd MMM HH:mm", new Date(date)).toString();
                            String snippet = body == null ? "" : body.trim();
                            if (snippet.length() > 80) {
                                snippet = snippet.substring(0, 80) + "...";
                            }
                            latestPreview.put(safeAddr, safeAddr + " (" + when + ")\n" + snippet);
                        }
                    }
                }
            } catch (Exception ignored) {
            }

            List<String> addresses = new ArrayList<>(latestPreview.keySet());
            List<String> rows = new ArrayList<>(latestPreview.values());
            if (rows.isEmpty()) {
                rows.add(getString(R.string.inbox_empty));
            }

            AppExecutors.mainThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                threadAddresses.clear();
                threadAddresses.addAll(addresses);
                listView.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, rows));
            });
        });
    }
}
