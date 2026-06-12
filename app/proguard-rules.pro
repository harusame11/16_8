# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in the SDK tools.

# Keep Room entities
-keepclassmembers class com.example.fastingguardian.data.local.db.entity.** { *; }

# Keep data classes used in DataStore
-keepclassmembers class com.example.fastingguardian.data.local.datastore.** { *; }
