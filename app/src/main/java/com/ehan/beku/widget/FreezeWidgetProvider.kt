package com.ehan.beku.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.core.graphics.drawable.toBitmap
import com.ehan.beku.MainActivity
import com.ehan.beku.R
import com.ehan.beku.data.BekuSettings
import com.ehan.beku.data.SettingsStore

/**
 * 4x2 favorites widget. It deliberately uses a fixed set of RemoteViews slots
 * instead of a collection because widgets cannot scroll and a folder-like grid
 * is enough for the eight favorites.
 */
class FreezeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pending = goAsync()
        Thread {
            try {
                updateIds(context, appWidgetManager, appWidgetIds)
            } finally {
                pending.finish()
            }
        }.start()
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) {
        val pending = goAsync()
        Thread {
            try {
                updateIds(context, appWidgetManager, intArrayOf(appWidgetId))
            } finally {
                pending.finish()
            }
        }.start()
    }

    companion object {
        fun updateAll(context: Context) {
            val appContext = context.applicationContext
            Thread {
                val manager = AppWidgetManager.getInstance(appContext) ?: return@Thread
                val ids = manager.getAppWidgetIds(
                    ComponentName(appContext, FreezeWidgetProvider::class.java),
                )
                if (ids.isEmpty()) return@Thread
                updateIds(appContext, manager, ids)
            }.start()
        }

        private fun updateIds(
            context: Context,
            manager: AppWidgetManager,
            ids: IntArray,
        ) {
            val views = buildViews(context)
            ids.forEach { id ->
                runCatching { manager.updateAppWidget(id, views) }
            }
        }

        private fun buildViews(context: Context): RemoteViews {
            val settings = SettingsStore(context).load()
            val favorites = settings.widgetFavorites.take(BekuSettings.MAX_WIDGET_FAVORITES)
            val entries = favorites.mapNotNull { packageName ->
                loadEntry(context, packageName)
            }

            val views = RemoteViews(context.packageName, R.layout.widget_freezer)
            val settingsIntent = settingsPendingIntent(context)
            views.setOnClickPendingIntent(R.id.widget_header, settingsIntent)
            views.setOnClickPendingIntent(R.id.widget_empty, settingsIntent)

            if (entries.isEmpty()) {
                views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
                views.setViewVisibility(R.id.widget_row_1, View.GONE)
                views.setViewVisibility(R.id.widget_row_2, View.GONE)
                views.setTextViewText(R.id.widget_count, "Pilih favorit")
                return views
            }

            views.setViewVisibility(R.id.widget_empty, View.GONE)
            views.setViewVisibility(R.id.widget_row_1, View.VISIBLE)
            views.setViewVisibility(R.id.widget_row_2, View.VISIBLE)
            views.setTextViewText(R.id.widget_count, "${entries.size} favorit")

            for (index in 0 until BekuSettings.MAX_WIDGET_FAVORITES) {
                val iconId = ICON_IDS[index]
                val plusId = PLUS_IDS[index]
                val slotId = SLOT_IDS[index]
                val entry = entries.getOrNull(index)

                if (entry == null) {
                    views.setViewVisibility(iconId, View.GONE)
                    views.setViewVisibility(plusId, View.VISIBLE)
                    views.setContentDescription(slotId, "Tambah favorit")
                    views.setOnClickPendingIntent(slotId, settingsIntent)
                } else {
                    views.setViewVisibility(iconId, View.VISIBLE)
                    views.setViewVisibility(plusId, View.GONE)
                    views.setImageViewBitmap(iconId, entry.icon)
                    views.setInt(iconId, "setAlpha", if (entry.frozen) 199 else 255)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        views.setContentDescription(
                            slotId,
                            "${entry.label}${if (entry.frozen) ", dibekukan" else ""}",
                        )
                    }
                    views.setOnClickPendingIntent(slotId, launchPendingIntent(context, entry.packageName))
                }
            }
            return views
        }

        private fun loadEntry(context: Context, packageName: String): WidgetEntry? = runCatching {
            val pm = context.packageManager
            val info = pm.getApplicationInfoCompat(packageName, PackageManager.MATCH_DISABLED_COMPONENTS)
            val frozen = !info.enabled
            val rawIcon = pm.getApplicationIcon(info).toBitmap(width = 96, height = 96)
            WidgetEntry(
                packageName = packageName,
                label = pm.getApplicationLabel(info).toString().ifBlank { packageName },
                frozen = frozen,
                icon = if (frozen) rawIcon.toGrayscale() else rawIcon,
            )
        }.getOrNull()

        /** Frozen entries are shown grayscale so their state is obvious at a glance. */
        private fun Bitmap.toGrayscale(): Bitmap {
            val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val paint = Paint().apply {
                colorFilter = ColorMatrixColorFilter(
                    ColorMatrix().apply { setSaturation(0f) },
                )
            }
            canvas.drawBitmap(this, 0f, 0f, paint)
            return output
        }

        private fun launchPendingIntent(context: Context, packageName: String): PendingIntent {
            val intent = Intent(context, FreezerLaunchActivity::class.java)
                .putExtra(FreezerLaunchActivity.EXTRA_PACKAGE, packageName)
            return PendingIntent.getActivity(
                context,
                packageName.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun settingsPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN_SETTINGS, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            return PendingIntent.getActivity(
                context,
                SETTINGS_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private const val SETTINGS_REQUEST_CODE = 9001

        private val SLOT_IDS = intArrayOf(
            R.id.widget_slot_1,
            R.id.widget_slot_2,
            R.id.widget_slot_3,
            R.id.widget_slot_4,
            R.id.widget_slot_5,
            R.id.widget_slot_6,
            R.id.widget_slot_7,
            R.id.widget_slot_8,
        )
        private val ICON_IDS = intArrayOf(
            R.id.widget_icon_1,
            R.id.widget_icon_2,
            R.id.widget_icon_3,
            R.id.widget_icon_4,
            R.id.widget_icon_5,
            R.id.widget_icon_6,
            R.id.widget_icon_7,
            R.id.widget_icon_8,
        )
        private val PLUS_IDS = intArrayOf(
            R.id.widget_plus_1,
            R.id.widget_plus_2,
            R.id.widget_plus_3,
            R.id.widget_plus_4,
            R.id.widget_plus_5,
            R.id.widget_plus_6,
            R.id.widget_plus_7,
            R.id.widget_plus_8,
        )

        private data class WidgetEntry(
            val packageName: String,
            val label: String,
            val frozen: Boolean,
            val icon: Bitmap,
        )
    }
}

@Suppress("DEPRECATION")
private fun PackageManager.getApplicationInfoCompat(
    packageName: String,
    flags: Int,
): ApplicationInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(flags.toLong()))
} else {
    getApplicationInfo(packageName, flags)
}
