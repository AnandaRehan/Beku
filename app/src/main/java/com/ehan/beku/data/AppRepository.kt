package com.ehan.beku.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

class AppRepository(context: Context) {
    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager
    private val ownPackage = appContext.packageName

    /**
     * Reads installed apps. Icons are decoded only for [iconPackages] so the
     * home screen pays for the apps it actually shows; the picker loads the rest
     * lazily via [loadIcons].
     */
    suspend fun loadApps(iconPackages: Set<String> = emptySet()): List<AppItem> =
        withContext(Dispatchers.IO) {
            val installed = runCatching {
                packageManager.getInstalledApplicationsCompat(INSTALLED_FLAGS)
            }.getOrDefault(emptyList())

            val launcherPackages = runCatching { loadLauncherPackages() }.getOrDefault(emptySet())
            val protectedPackages = protectedPackages()

            val apps = installed.mapNotNull { info ->
                val packageName = info.packageName
                if (packageName in protectedPackages) {
                    return@mapNotNull null
                }
                if ((info.flags and ApplicationInfo.FLAG_INSTALLED) == 0) {
                    return@mapNotNull null
                }

                val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val isFrozen = !info.enabled
                // Focus on launchable apps, but never hide a frozen one (otherwise it
                // could not be unfrozen from here).
                if (packageName !in launcherPackages && !isFrozen) {
                    return@mapNotNull null
                }

                AppItem(
                    packageName = packageName,
                    label = info.loadLabel(packageManager).toString().ifBlank { packageName },
                    isSystem = isSystem,
                    isFrozen = isFrozen,
                    icon = if (packageName in iconPackages) loadIcon(info) else null,
                )
            }

            val collator = Collator.getInstance(Locale.getDefault())
            apps.sortedWith { first, second -> collator.compare(first.label, second.label) }
        }

    /** Lazily decodes icons for the requested packages (used by the picker). */
    suspend fun loadIcons(packages: Collection<String>): Map<String, ImageBitmap> =
        withContext(Dispatchers.IO) {
            buildMap {
                for (packageName in packages) {
                    runCatching {
                        packageManager.getApplicationInfoCompat(packageName, INSTALLED_FLAGS)
                    }.getOrNull()?.let { info ->
                        loadIcon(info)?.let { icon -> put(packageName, icon) }
                    }
                }
            }
        }

    suspend fun refreshStates(apps: List<AppItem>): List<AppItem> = withContext(Dispatchers.IO) {
        apps.map { app ->
            val isFrozen = runCatching {
                val info = packageManager.getApplicationInfoCompat(app.packageName, INSTALLED_FLAGS)
                !info.enabled
            }.getOrDefault(app.isFrozen)

            if (isFrozen == app.isFrozen) app else app.copy(isFrozen = isFrozen)
        }
    }

    /**
     * Packages that must never be frozen: Beku itself, Shizuku, SystemUI, and the
     * current default launcher / keyboard (freezing them could lock the user out).
     */
    private fun protectedPackages(): Set<String> = buildSet {
        add(ownPackage)
        addAll(PROTECTED_PACKAGES)

        runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo?.packageName
        }.getOrNull()?.let(::add)

        runCatching {
            Settings.Secure.getString(
                appContext.contentResolver,
                Settings.Secure.DEFAULT_INPUT_METHOD,
            )?.substringBefore('/')?.takeIf { it.isNotBlank() }
        }.getOrNull()?.let(::add)
    }

    private fun loadLauncherPackages(): Set<String> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val flags = INSTALLED_FLAGS or PackageManager.MATCH_ALL
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(flags.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, flags)
        }
        return resolved.mapNotNull { it.activityInfo?.packageName }.toSet()
    }

    private fun loadIcon(info: ApplicationInfo): ImageBitmap? = runCatching {
        packageManager.getApplicationIcon(info)
            .toBitmap(width = ICON_SIZE_PX, height = ICON_SIZE_PX)
            .asImageBitmap()
    }.getOrNull()

    companion object {
        private const val ICON_SIZE_PX = 128
        private const val INSTALLED_FLAGS =
            PackageManager.MATCH_DISABLED_COMPONENTS or PackageManager.MATCH_UNINSTALLED_PACKAGES

        /**
         * Apps that must never be frozen from Beku: freezing SystemUI or Shizuku
         * would make the device / the freezer itself unusable.
         */
        private val PROTECTED_PACKAGES = setOf(
            "android",
            "com.android.systemui",
            ShizukuController.SHIZUKU_PACKAGE,
        )
    }
}

@Suppress("DEPRECATION")
private fun PackageManager.getInstalledApplicationsCompat(flags: Int): List<ApplicationInfo> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getInstalledApplications(PackageManager.ApplicationInfoFlags.of(flags.toLong()))
    } else {
        getInstalledApplications(flags)
    }

@Suppress("DEPRECATION")
private fun PackageManager.getApplicationInfoCompat(packageName: String, flags: Int): ApplicationInfo =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(flags.toLong()))
    } else {
        getApplicationInfo(packageName, flags)
    }
