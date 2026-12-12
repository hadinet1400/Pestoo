package ir.pestoo.myket.data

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

/**
 * How long the vault may stay unlocked after the app leaves the foreground.
 *
 * IMMEDIATE is the default because a vault that can be reopened from recents
 * without a passcode is not a vault.
 */
enum class AutoLockDelay(val millis: Long) {
    IMMEDIATE(0L),
    THIRTY_SECONDS(30_000L),
    ONE_MINUTE(60_000L),
}

enum class DisguiseType(val labelFa: String, val labelEn: String) {
    CALCULATOR("ماشین‌حساب", "Calculator"),
    CALENDAR("تقویم", "Calendar"),
    NOTES("یادداشت", "Notes"),
    FLASHLIGHT("چراغ‌قوه", "Flashlight"),
    TIMER("تایمر", "Timer"),
    GAME("بازی ۲۰۴۸", "2048 game"),
    CLOCK("ساعت جهانی", "World clock"),
    CONVERTER("مبدل واحد", "Unit converter"),
    BATTERY("باتری", "Battery"),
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

    var autoLockDelay: AutoLockDelay
        get() = runCatching {
            AutoLockDelay.valueOf(prefs.getString(KEY_AUTO_LOCK, null) ?: "")
        }.getOrDefault(AutoLockDelay.IMMEDIATE)
        set(value) = prefs.edit().putString(KEY_AUTO_LOCK, value.name).apply()

    /**
     * Whether Pestoo appears in other apps' share sheets.
     *
     * On by default: sharing a photo from a gallery straight into the vault is
     * the main way files get in. It can be turned off because the share sheet
     * shows the app's name to anyone looking at the phone.
     */
    var shareTargetEnabled: Boolean
        get() = prefs.getBoolean(KEY_SHARE_TARGET, true)
        set(value) = prefs.edit().putBoolean(KEY_SHARE_TARGET, value).apply()

    /**
     * Screenshot allowance, used only to capture store screenshots.
     *
     * While it is on, FLAG_SECURE is lifted so the app can be captured by the
     * screenshot tool. It is deliberately temporary: the vault is visible to
     * any screen recorder during that time, so it switches itself off after
     * [SCREENSHOT_WINDOW_MILLIS].
     */
    var screenshotsAllowed: Boolean
        get() = prefs.getBoolean(KEY_SCREENSHOTS, false)
        set(value) = prefs.edit()
            .putBoolean(KEY_SCREENSHOTS, value)
            .putLong(KEY_SCREENSHOTS_AT, if (value) System.currentTimeMillis() else 0L)
            .apply()

    val screenshotsRemainingMillis: Long
        get() {
            if (!screenshotsAllowed) return 0L
            val allowedAt = prefs.getLong(KEY_SCREENSHOTS_AT, 0L)
            return (allowedAt + SCREENSHOT_WINDOW_MILLIS - System.currentTimeMillis())
                .coerceAtLeast(0L)
        }

    /** Turns the allowance off once its window has passed; true when it did. */
    fun expireScreenshots(): Boolean {
        if (!screenshotsAllowed) return false
        if (screenshotsRemainingMillis > 0L) return false
        screenshotsAllowed = false
        return true
    }

    /**
     * Whether the gallery copy is deleted after a file enters the vault.
     *
     * On by default: a vault that leaves every photo visible in the gallery
     * protects nothing. The old build kept this as screen-local state that
     * reset on every start and defaulted to off, so most users never found it.
     */
    var deleteOriginals: Boolean
        get() = prefs.getBoolean(KEY_DELETE_ORIGINALS, true)
        set(value) = prefs.edit().putBoolean(KEY_DELETE_ORIGINALS, value).apply()

    /** True once the first-run explanation of the above has been shown. */
    var deleteOriginalsHintSeen: Boolean
        get() = prefs.getBoolean(KEY_DELETE_HINT, false)
        set(value) = prefs.edit().putBoolean(KEY_DELETE_HINT, value).apply()

    fun clear() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val KEY_METHOD = "lock.method"
        const val KEY_BIOMETRIC = "lock.biometric"
        const val KEY_DISGUISE_ON = "disguise.on"
        const val KEY_DISGUISE_CODE = "disguise.code"
        const val KEY_DISGUISE_TYPE = "disguise.type"
        const val KEY_AUTO_LOCK = "lock.auto.delay"
        const val KEY_SCREENSHOTS = "lock.screenshots"
        const val KEY_SCREENSHOTS_AT = "lock.screenshots.at"
        const val KEY_DELETE_ORIGINALS = "import.delete.originals"
        const val KEY_DELETE_HINT = "import.delete.hint"
        const val KEY_SHARE_TARGET = "share.target"
        const val SCREENSHOT_WINDOW_MILLIS = 10 * 60 * 1000L
    }
}
