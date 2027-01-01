# UIMode persists by name in Preferences DataStore and lives in :core:ui commonMain, where
# androidx.annotation.Keep is unavailable.
-keep enum com.axondragonscale.commons.UIMode { *; }

# protobuf-javalite ships no consumer rules and generated messages can't carry @Keep; MessageSchema
# reflects on their fields by name.
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageLite {
    <fields>;
}
