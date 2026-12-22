package com.ehan.beku.data

/**
 * Pure eligibility rule for auto-freeze. Kept outside [AutoFreezeRunner] so it
 * can be unit tested without Android framework classes.
 *
 * An app is only frozen when it is managed by Beku, not already frozen, not a
 * system app, not excluded by the user, has a known usage timestamp older than
 * [cutoff], and is not currently running.
 */
internal fun shouldAutoFreeze(
    app: AppItem,
    managedPackages: Set<String>,
    excludedPackages: Set<String>,
    lastUsed: Long?,
    cutoff: Long,
    isRunning: Boolean,
): Boolean {
    if (app.packageName !in managedPackages) return false
    if (app.isFrozen) return false
    if (app.isSystem) return false
    if (app.packageName in excludedPackages) return false
    if (lastUsed == null || lastUsed <= 0L) return false
    if (lastUsed >= cutoff) return false
    if (isRunning) return false
    return true
}
