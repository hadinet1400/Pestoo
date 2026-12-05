package ir.pestoo.vault.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.net.Uri
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.graphics.drawable.toBitmap
import java.io.File

/**
 * Custom launcher icon and name.
 *
 * Android does not let an app swap its own launcher icon for an arbitrary
 * image at runtime — the icon is fixed at build time per activity-alias. The
 * supported way to give the user their own photo and label is a *pinned
 * shortcut*: the launcher draws the icon we supply, and tapping it opens
 * Pestoo. The bitmap is copied into app-private storage so the launcher can
 * read it without holding a gallery Uri grant.
 *
 * The name is remembered so the settings screen can show what is currently
 * pinned, and a new pin with the same id replaces the old one instead of
 * piling up shortcuts.
 */
object CustomShortcut {

    private const val SHORTCUT_ID = "pestoo.custom"
    private const val PREFS = "pestoo_custom_shortcut"
    private const val KEY_NAME = "name"
    private const val MAX_ICON_PX = 512
    private const val MAX_LABEL = 40

    enum class PinResult { REQUESTED, UNSUPPORTED, FAILED }

    fun iconFile(context: Context): File = File(context.filesDir, "custom-icon.png")

    /** Copies and downsamples the picked image so the launcher can render it. */
    fun saveIcon(context: Context, uri: Uri): Boolean = runCatching {
        // Two passes: measure, then decode at a sane size.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        } ?: return false
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false

        var sample = 1
        while (bounds.outWidth / (sample * 2) >= MAX_ICON_PX) sample *= 2

        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return false

        iconFile(context).outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        true
    }.getOrDefault(false)

    fun loadIcon(context: Context): Bitmap? {
        val file = iconFile(context)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    /** The label the user last pinned, or null when nothing was pinned yet. */
    fun savedName(context: Context): String? = context
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getString(KEY_NAME, null)
        ?.takeIf { it.isNotBlank() }

    fun clear(context: Context) {
        runCatching { iconFile(context).delete() }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY_NAME).apply()
        runCatching { ShortcutManagerCompat.removeAllDynamicShortcuts(context) }
    }

    /**
     * Asks the launcher to place a shortcut. A photo is optional: without one
     * the current cover icon is used, so a user can change just the name.
     */
    fun pin(
        context: Context,
        label: String,
        bitmap: Bitmap? = loadIcon(context),
    ): PinResult {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            return PinResult.UNSUPPORTED
        }
        val icon = bitmap ?: currentLauncherIcon(context) ?: return PinResult.FAILED
        val clean = label.trim()
            .replace('\n', ' ')
            .replace('\r', ' ')
            .take(MAX_LABEL)
            .ifBlank { currentLauncherLabel(context) ?: "Pestoo" }

        val launch = Intent(context, Class.forName("ir.pestoo.vault.MainActivity")).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val shortcut = ShortcutInfoCompat.Builder(context, SHORTCUT_ID)
            .setShortLabel(clean)
            .setLongLabel(clean)
            .setIcon(IconCompat.createWithAdaptiveBitmap(icon))
            .setIntent(launch)
            .build()

        // Publishing it as a dynamic shortcut first keeps the id stable, so a
        // second tap on "create" updates the same entry instead of adding one.
        runCatching { ShortcutManagerCompat.pushDynamicShortcut(context, shortcut) }

        val requested = runCatching {
            ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
        }.getOrDefault(false)
        if (!requested) return PinResult.FAILED

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_NAME, clean).apply()
        return PinResult.REQUESTED
    }

    /** The icon of the currently enabled launcher entry (the active disguise). */
    private fun currentLauncherIcon(context: Context): Bitmap? {
        val drawable: Drawable = runCatching {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setPackage(context.packageName)
            val resolved = context.packageManager
                .queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
                .firstOrNull { it.activityInfo.packageName == context.packageName }
            if (resolved != null) resolved.loadIcon(context.packageManager)
            else context.packageManager.getApplicationIcon(context.packageName)
        }.getOrNull() ?: return null
        return runCatching { drawable.toBitmap(192, 192) }.getOrNull()
    }

    private fun currentLauncherLabel(context: Context): String? = runCatching {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .setPackage(context.packageName)
        context.packageManager
            .queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            .firstOrNull { it.activityInfo.packageName == context.packageName }
            ?.loadLabel(context.packageManager)
            ?.toString()
    }.getOrNull()
}
