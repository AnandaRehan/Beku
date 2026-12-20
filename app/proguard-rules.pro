# Project-specific R8 rules. Default Android and library consumer rules apply automatically.

# Shizuku / Sui binder bridge. The provider is referenced from the manifest, but
# the server side interfaces are resolved by name at runtime, so keep them all.
-keep class rikka.shizuku.** { *; }
-keep class rikka.sui.** { *; }
-keep class moe.shizuku.** { *; }
