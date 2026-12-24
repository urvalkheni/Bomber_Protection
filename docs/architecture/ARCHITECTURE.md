# Bomber_Protection — Modular Architecture

## 1. Gradle Modules

1. **`shield-core` (Pure Java 17 `java-library`, zero Android dependencies):**
   - `com.smsshield.core.config`: `DetectionConfig`
   - `com.smsshield.core.model`: `SmsEvent`, `ShieldDecision`, `DetectionContext`
   - `com.smsshield.core.ports`: `TrustContextPort`, `ReputationRepository`, `CampaignRepository`, `TimeProvider`
   - `com.smsshield.core.normalization`: `SenderNormalizer`, `TemplateHasher`
   - `com.smsshield.core.state`: `SlidingWindow` (`SenderEvent`, `TokenBucket`)
   - `com.smsshield.core.detection`: `BurstDetector`, `EntropyAnalyzer`, `SenderAnalyzer`, `TemplateAnalyzer`, `CampaignDetector`
   - `com.smsshield.core.otp`: `OtpClassifier`, `OtpGroupManager`, `PrimaryOtpSelector`
   - `com.smsshield.core.scoring`: `RiskScorer`, `TrustScorer`
   - `com.smsshield.core.policy`: `EscalationPolicy`, `DecisionPolicy`
   - `com.smsshield.core.engine`: `CoreShieldEngine`

2. **`app` (Android Application Module, depends on `:shield-core`):**
   - `ShieldEngine` acts as a thin Android adapter implementing `TrustContextPort`, `ReputationRepository`, and `CampaignRepository` backed by `SettingsStore`, `ContactsContract`, `PhoneNumberUtils`, and `ShieldDatabase`.
   - `SmsReceiver`, `SmsDeliveryCoordinator`, `SmsInboxWriter`, `IncomingSmsNotifier`, `OemSmsNotificationListenerService`, `SuppressedNotificationRegistry`, `AttackLogStore`, and UI activities remain isolated from detection math.

## 2. Dependency Rule
`app` → `shield-core`. `shield-core` has **zero** imports from `android.*` or `androidx.*` and builds/tests independently on a standard JVM via `./gradlew :shield-core:test`.

## 3. Android maintenance and incident state

`ShieldApplication` registers a persisted daily job to close idle incidents and expire aged forensic and completed delivery records. Pending deliveries remain eligible for reconciliation. The Android engine adapter persists incident lifecycle by template and SIM, and saves the adaptive baseline's bounded calm sample history. Reporting options in Attack Logs open user-selected system apps without attaching private logs.
