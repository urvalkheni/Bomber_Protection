# SMS Shield privacy

SMS Shield evaluates incoming messages on the device. The app declares no `INTERNET` permission. Reporting shortcuts open the selected system app only when requested.

## Local storage

- The system SMS inbox holds delivered messages. SMS Shield's separate local Room database holds detection metadata and recoverable quarantine entries.
- New filtered message bodies and pending delivery journal bodies use authenticated AES-GCM encryption with an Android Keystore key. Completed journal rows discard the body. New allowed-message log entries contain metadata only.
- Room upgrades encrypt older message bodies in a transaction. If the key is temporarily unavailable the migration can be retried. If the key is lost, affected encrypted bodies cannot be restored. When encryption or quarantine storage fails, the app attempts ordinary inbox delivery.
- Call history in Shield stores masked caller IDs. Contacts and allowlist data are used on the device.
- Daily retention maintenance applies a default 30-day cutoff to forensic history. The app also caps recent records by count. Pending delivery records remain eligible for recovery.

## Sharing and erasure

CSV and JSON exports contain metadata and mask phone numbers. They omit SMS bodies. Exports are written to private storage until you choose an app to share them with. Backup exclusions cover Shield's database, sidecar files, preferences and private exports.

The Settings erase action removes Shield's database, private exports, settings, and cached records. This action leaves the system SMS inbox and copies previously shared to other apps under their respective apps' control. Logical deletion cannot guarantee that earlier plaintext or filesystem blocks are physically overwritten on flash storage.
