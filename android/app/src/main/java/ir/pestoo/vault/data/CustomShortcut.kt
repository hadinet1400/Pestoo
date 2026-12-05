package ir.pestoo.vault.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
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
 */
object CustomShortcut {

    private const val SHORTCUT_ID = "pestoo.custom"
    private const val MAX_ICON_PX = 512

    fun iconFile(context: Context): File = File(context.filesDir, "custom-icon.png")

    /** Copies and downsamples the picked image so the launcher can render it. */
    fun saveIcon(context: Context, uri: Uri): Boolean = runCatching {
        val input = context.contentResolver.openInputStream(uri) ?: return false

        // Two passes: measure, then decode at a sane size.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        input.use { BitmapFactory.decodeStream(it, null, bounds) }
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

    /**
     * Asks the launcher to place a shortcut with the saved icon and [label].
     * Returns false when the launcher does not support pinning.
     */
    fun pin(context: Context, label: String): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
        val bitmap = loadIcon(context) ?: return false

        val launch = Intent(context, Class.forName("ir.pestoo.vault.MainActivity")).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val shortcut = ShortcutInfoCompat.Builder(context, SHORTCUT_ID)
            .setShortLabel(label.take(40).ifBlank { "Pestoo" })
            .setLongLabel(label.take(40).ifBlank { "Pestoo" })
            .setIcon(IconCompat.createWithAdaptiveBitmap(bitmap))
            .setIntent(launch)
            .build()

        // Publishing it as a dynamic shortcut first keeps the id stable, so a
        // second tap on "create" updates the same entry instead of adding one.
        runCatching { ShortcutManagerCompat.pushDynamicShortcut(context, shortcut) }

        return runCatching {
            ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
            true
        }.getOrDefault(false)
    }

    /** Removes the dynamic entry; a pinned icon stays until the user removes it. */
    fun forget(context: Context) {
        runCatching { ShortcutManagerCompat.removeLongLivedShortcuts(context, listOf(SHORTCUT_ID)) }
        runCatching { ShortcutManagerCompat.removeAllDynamicShortcuts(context) }
    }
}
