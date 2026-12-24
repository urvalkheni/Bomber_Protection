# Keep Room entities, DAOs, and core decision models intact under R8
-keep class com.smsshield.bomberprotection.*Entity { *; }
-keep class com.smsshield.bomberprotection.*Dao { *; }
-keep class com.smsshield.core.model.** { *; }
-keep class com.smsshield.core.state.** { *; }
