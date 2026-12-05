package ir.pestoo.vault.data

import android.content.Context

/**
 * Non-secret settings.
 *
 * Nothing here is sensitive: the lock method, whether biometric is enrolled,
 * and the disguise code. The disguise code is not the vault key — it only
 * navigates from the cover screen to the lock — so storing it in plain
 * preferences does not weaken the vault. It still lives in app-private
 * storage that no other app can read.
 */
enum class LockMethod { PIN, PATTERN }

enum class DisguiseType(val labelFa: String, val labelEn: String) {
    CALCULATOR("ماشین‌حساب", "Calculator"),
    CALENDAR("تقویم", "Calendar"),
    NOTES("یادداشت", "Notes"),
    FLASHLIGHT("چراغ‌قوه", "Flashlight"),
    TIMER("تایمر", "Timer"),
    HIDDEN("آیکون نامرئی", "Invisible icon"),
}

class LockPrefs(context: Context) {

    private val prefs = context.getSharedPreferences("pestoo.settings", Context.MODE_PRIVATE)

    var lockMethod: LockMethod
        get() = if (prefs.getString(KEY_METHOD, null) == LockMethod.PATTERN.name) {
            LockMethod.PATTERN
        } else {
            LockMethod.PIN
        }
        set(value) = prefs.edit().putString(KEY_METHOD, value.name).apply()

    var biometricEnabled: Boolean
        get() = prefs.getBoolean(KEY_BIOMETRIC, false)
        set(value) = prefs.edit().putBoolean(KEY_BIOMETRIC, value).apply()

    var disguiseType: DisguiseType
        get() = runCatching {
            DisguiseType.valueOf(prefs.getString(KEY_DISGUISE_TYPE, null) ?: "")
        }.getOrDefault(DisguiseType.CALCULATOR)
        set(value) = prefs.edit().putString(KEY_DISGUISE_TYPE, value.name).apply()

    var disguiseEnabled: Boolean
        get() = prefs.getBoolean(KEY_DISGUISE_ON, false)
        set(value) = prefs.edit().putBoolean(KEY_DISGUISE_ON, value).apply()

    var disguiseCode: String
        get() = prefs.getString(KEY_DISGUISE_CODE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_DISGUISE_CODE, value).apply()

    /** True until the owner has seen the "how to reach the lock" guide. */
    fun guideSeen(type: DisguiseType): Boolean =
        prefs.getBoolean("guide.${type.name}", false)

    fun markGuideSeen(type: DisguiseType) {
        prefs.edit().putBoolean("guide.${type.name}", true).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val KEY_METHOD = "lock.method"
        const val KEY_BIOMETRIC = "lock.biometric"
        const val KEY_DISGUISE_ON = "disguise.on"
        const val KEY_DISGUISE_CODE = "disguise.code"
        const val KEY_DISGUISE_TYPE = "disguise.type"
    }
}
