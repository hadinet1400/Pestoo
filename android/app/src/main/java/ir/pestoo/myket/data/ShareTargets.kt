package ir.pestoo.myket.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * The share target ("Save to Pestoo") that other apps see.
 *
 * It is a separate activity-alias so it can be switched off without touching
 * the launcher entry. The share sheet shows this label to every app on the
 * phone, so someone using a disguise may want it off.
 */
object ShareTargets {

    private fun component(context: Context) =
        ComponentName(context.packageName, "${context.packageName}.ShareTarget")

    fun apply(context: Context, enabled: Boolean) {
        runCatching {
            context.packageManager.setComponentEnabledSetting(
                component(context),
                if (enabled) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                },
                PackageManager.DONT_KILL_APP,
            )
        }
    }

    /** True when the alias is enabled or was never touched (the default). */
    fun isEnabled(context: Context): Boolean = runCatching {
        val state = context.packageManager.getComponentEnabledSetting(component(context))
        state != PackageManager.COMPONENT_ENABLED_STATE_DISABLED
    }.getOrDefault(true)
}
