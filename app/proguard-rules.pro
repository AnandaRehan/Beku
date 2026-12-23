# Project-specific R8 rules. Default Android and library consumer rules apply automatically.

# WorkManager 2.10.1 brings Room 2.6.1, whose consumer rule keeps RoomDatabase
# subclasses without their constructors. R8 full mode can therefore strip the
# reflective no-arg constructor of generated databases (e.g. WorkDatabase_Impl),
# crashing at startup with NoSuchMethodException. This is the Room 2.7+ rule.
-keep class * extends androidx.room.RoomDatabase { void <init>(); }

# Shizuku / Sui binder bridge. The provider is referenced from the manifest, but
# the server side interfaces are resolved by name at runtime, so keep them all.
-keep class rikka.shizuku.** { *; }
-keep class rikka.sui.** { *; }
-keep class moe.shizuku.** { *; }
