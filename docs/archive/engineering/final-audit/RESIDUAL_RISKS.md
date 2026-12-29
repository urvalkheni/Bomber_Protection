# Residual Risks & Limitations

1. **Android `:app` Build & Robolectric Suite Not Executed Locally:** Host lacks `ANDROID_HOME`; must pass in GitHub Actions `android-ci.yml` before tagging `v3.0`.
2. **Physical Device & OEM Testing Pending:** HyperOS/OneUI/ColorOS notification and background-kill behavior require physical-device validation.
3. **MMS Filtering Unsupported:** `MmsReceiver` explicitly discloses that MMS payload parsing/filtering is not implemented.
4. **Cross-Prefix DLT Cold-Start Window:** In `03_dlt_sender_rotation.tsv`, the first ~6 messages across distinct 2-letter prefixes (`VM-`, `JK-`, `BZ-`, ...) pass before `CAMPAIGN_LOCK_MIN_EVENTS = 7` engages (`Recall = 0.8462`), trading slightly lower recall on the first 6 events for `0.00%` false-positive rate.
5. **Cross-Broadcast Multipart Reassembly:** `SmsReceiver` concatenates PDUs delivered in a single `SMS_DELIVER` intent; multi-intent carrier splits are not buffered across intents.
