package ir.pestoo.vault.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Switches the launcher entry point.
 *
 * Android cannot change a live icon, so the app ships one `activity-alias` per
 * disguise and enables exactly one of them. The OS then shows that alias's icon
 * and label on the home screen, which is what makes the disguise convincing.
 *
 * The target alias is always enabled before the others are disabled, so there
 * is never a moment with zero launcher entries.
 */
object LauncherIcons {

    const val VAULT = "Vault"

    private val ALL =
        listOf(
            "Vault", "Calculator", "Calendar", "Notes",
            "Flashlight", "Timer", "Game", "Clock",
            "Converter", "Battery", "Invisible",
        )

    fun aliasFor(type: DisguiseType): String = when (type) {
        DisguiseType.CALCULATOR -> "Calculator"
        DisguiseType.CALENDAR -> "Calendar"
        DisguiseType.NOTES -> "Notes"
        DisguiseType.FLASHLIGHT -> "Flashlight"
        DisguiseType.TIMER -> "Timer"
        DisguiseType.GAME -> "Game"
        DisguiseType.CLOCK -> "Clock"
        DisguiseType.CONVERTER -> "Converter"
        DisguiseType.BATTERY -> "Battery"
        DisguiseType.HIDDEN -> "Invisible"
    }

    /** Applies the launcher entry that matches the current disguise state. */
    fun apply(context: Context, type: DisguiseType, disguiseEnabled: Boolean) {
        val target = if (disguiseEnabled) aliasFor(type) else VAULT
        val packageName = context.packageName
        val manager = context.packageManager

        // Enable first: disabling the current one before enabling the next
        // would briefly leave the app with no launcher icon at all.
        manager.setComponentEnabledSetting(
            ComponentName(packageName, "$packageName.Launcher$target"),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
        for (name in ALL) {
            if (name == target) continue
            manager.setComponentEnabledSetting(
                ComponentName(packageName, "$packageName.Launcher$name"),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
    }
}
