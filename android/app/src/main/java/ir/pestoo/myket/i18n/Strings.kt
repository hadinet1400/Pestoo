package ir.pestoo.myket.i18n

/**
 * Strings are a typed interface rather than a key/value map, so a missing
 * translation is a compile error instead of a blank label at runtime.
 */
interface Strings {
    val appName: String
    val appTagline: String

    val onboardingTitle1: String
    val onboardingBody1: String
    val onboardingTitle2: String
    val onboardingBody2: String
    val onboardingTitle3: String
    val onboardingBody3: String
    val onboardingNext: String
    val onboardingStart: String

    val createTitle: String
    val createBody: String
    val passcodeLabel: String
    val confirmLabel: String
    val createButton: String
    val passcodeTooShort: String
    val passcodeMismatch: String

    val recoveryTitle: String
    val recoveryBody: String
    val recoveryWarning: String
    val copy: String
    val copied: String
    val recoverySaved: String

    val unlockTitle: String
    val unlockButton: String
    val wrongPasscode: String
    val forgotPasscode: String
    val recoveryLabel: String
    val unlockWithCode: String
    val back: String

    val home: String
    val searchPlaceholder: String
    val allFiles: String
    val trash: String
    val folders: String
    val newFolder: String
    val folderName: String
    val create: String
    val cancel: String
    val save: String
    val delete: String
    val restore: String
    val moveTo: String
    val rootFolder: String

    val emptyTitle: String
    val emptyBody: String
    val emptySearch: String
    val emptyTrash: String

    val addFiles: String
    val deleteOriginals: String
    val deleteOriginalsOn: String
    val deleteOriginalsOff: String
    val manualDeleteHint: String
    val sortBy: String
    val sortName: String
    val sortSize: String
    val sortDate: String
    val filterImages: String
    val filterVideos: String
    val filterAudio: String
    val filterDocs: String
    val filterArchives: String

    val detailTitle: String
    val fieldName: String
    val fieldType: String
    val fieldSize: String
    val fieldCreated: String
    val fieldModified: String
    val fieldFolder: String
    val fieldStorage: String
    val storageEncrypted: String
    val favoriteAdd: String
    val favoriteRemove: String
    val openWith: String

    // --- setup finish ---
    val setupDoneTitle: String
    val setupDoneBody: String
    val enterVault: String
    val enableFingerprintNow: String
    val skipForNow: String
    val fingerprintReady: String
    val fingerprintSkipped: String

    // --- disguise ---
    val disguiseTypeLabel: String
    val secretCodeWrong: String
    val secretCodePrompt: String
    val notesTitle: String
    val notesHint: String
    val calendarTitle: String

    // --- about ---
    val buildLabel: String

    // --- about & privacy (store ready) ---
    val aboutDev: String
    val supportTitle: String
    val autoLockDelay: String
    val autoLockImmediate: String
    val autoLock30: String
    val autoLock60: String
    val autoLockHint: String
    val supportEmail: String
    val supportEmailBody: String
    val supportChannel: String
    val supportBody: String
    val supportEitaa: String
    val setupFailed: String
    val aboutContact: String
    val aboutFeatures: String
    val aboutFeature1: String
    val aboutFeature2: String
    val aboutFeature3: String
    val aboutFeature4: String
    val aboutFeature5: String
    val aboutFeature6: String
    val aboutCopyright: String
    val privacySectionData: String
    val privacySectionEncryption: String
    val privacyEncryptionBody: String
    val privacySectionChildren: String
    val privacyChildrenBody: String
    val privacySectionChanges: String
    val privacyChangesBody: String
    val privacyDataBody: String
    val privacySectionPerms: String
    val privacyPermsBody: String
    val privacySectionBackup: String
    val privacyBackupBody: String
    val privacySectionDelete: String
    val privacyDeleteBody: String
    val privacySectionContact: String
    val privacyContactBody: String
    val privacyUpdated: String

    // --- in-disguise guide ---
    val checking: String
    val newPasscodeLabel: String
    val next: String
    val passcodeChanged: String
    val passcodeWrongCurrent: String
    val passcodeChangeFailed: String
    val moreActions: String
    val openFile: String
    val gameTitle: String
    val gameNew: String
    val gameScore: String
    val gameOver: String
    val clockTitle: String
    val converterTitle: String
    val converterValue: String
    val converterFrom: String
    val converterTo: String
    val converterResult: String
    val batteryTitle: String
    val batteryStatus: String
    val batteryCharging: String
    val batteryDischarging: String
    val batteryNotCharging: String
    val batteryFull: String
    val batteryUnknown: String
    val batteryTemperature: String
    val batteryVoltage: String
    val batteryHealth: String
    val batteryHealthGood: String
    val batteryHealthOverheat: String
    val batteryHealthCold: String
    val batteryHealthDead: String
    val batteryTechnology: String
    val torchPermissionNeeded: String
    val torchPermissionBody: String
    val torchGrant: String
    val torchScreenLight: String
    val torchScreenLightOn: String
    val customIcon: String
    val customIconBody: String
    val customIconPick: String
    val customIconName: String
    val customIconCreate: String
    val customIconCreated: String
    val customIconFailed: String
    val customIconUnsupported: String
    val customIconNameOnly: String
    val customIconHideMain: String
    val customIconHideMainHint: String
    val shareTargetTitle: String
    val shareTargetHint: String
    val screenshotAccess: String
    val screenshotActive: String
    val screenshotActiveBody: (Int) -> String
    val screenshotTurnOnBody: String
    val screenshotTurnOffBody: String
    val screenshotOn: String
    val screenshotOff: String
    val guideTitle: String
    val guideNote: String
    val guideCalcSteps: String
    val guideCalendarSteps: String
    val guideNotesSteps: String
    val guideFlashlightSteps: String
    val guideTimerSteps: String
    val guideGameSteps: String
    val guideClockSteps: String
    val guideConverterSteps: String
    val guideBatterySteps: String
    val guideHiddenSteps: String
    val guideDismiss: String
    val guideReopen: String
    val hiddenIconTitle: String
    val hiddenIconBody: String

    // --- viewer & transfer ---
    val viewGrid: String
    val viewList: String
    val transfer: String
    val transferTitle: String
    val transferBody: String
    val transferPassphrase: String
    val transferPassphraseHint: String
    val exportPackage: String
    val importPackage: String
    val importPicked: String
    val transferWrongPass: String
    val transferDone: String
    val transferFailed: String
    val transferSharedNote: String
    val receiveFile: String
    val viewerHint: String

    // --- back & navigation ---
    val backAgainToExit: String

    // --- disguise guidance ---
    val disguiseActivatedTitle: String
    val disguiseHowCalculator: String
    val disguiseHowCalendar: String
    val disguiseHowNotes: String
    val disguiseHowFlashlight: String
    val disguiseHowTimer: String
    val iconChangedNote: String
    val gotIt: String

    // --- extra disguises ---
    val flashlight: String
    val timer: String
    val torchOn: String
    val torchOff: String
    val torchUnavailable: String
    val timerStart: String
    val timerStop: String
    val timerReset: String
    val recoveryVerifyHint: String

    // --- lock methods ---
    val lockMethod: String
    val methodPin: String
    val methodPattern: String
    val methodFingerprint: String
    val patternHint: String
    val patternTooShort: String
    val confirmPattern: String
    val biometricPrompt: String
    val biometricFailed: String
    val biometricExpired: String
    val methodChanged: String
    val switchMethodTitle: String
    val switchMethodVerify: String
    val switchMethodNew: String
    val enableBiometric: String
    val disableBiometric: String
    val biometricUnavailable: String
    val biometricNeedsPasscode: String

    // --- recovery ---
    val recoveryWhereTitle: String
    val recoveryWhereBody: String
    val share: String
    val newRecoveryCode: String
    val newRecoveryBody: String
    val currentPasscodeLabel: String
    val wrongPasscodeShort: String
    val keyStorageTitle: String
    val keyStorageBody: String

    // --- disguise ---
    val disguise: String
    val disguiseBody: String
    val disguiseCodeLabel: String
    val disguiseCodeHint: String
    val disguiseSave: String
    val disguiseDisabled: String

    // --- ui ---
    val filters: String
    val favorites: String
    val clearFilters: String
    val moveMode: String
    val moveModeHint: String
    val deleteOriginalFailed: String
    val deleteOriginalDone: String
    val deleteOriginalManual: String
    val importDoneTitle: String
    val importFailed: String
    val importOriginalsKept: String
    val importNoOriginals: String
    val importDeletePending: String
    val importDeleteFailed: String
    val deleteOriginalsIntroTitle: String
    val deleteOriginalsIntroBody: String
    val deleteOriginalsKeep: String
    val deleteOriginalsBanner: String
    val deleteOriginalsEnable: String
    val done: String
    val storageLocation: String

    val settings: String
    val language: String
    val languageFa: String
    val languageEn: String
    val security: String
    val changePasscode: String
    val privacy: String
    val about: String
    val lockNow: String
    val storageUsed: String
    val deleteAll: String
    val deleteAllConfirm: String
    val yesDelete: String

    val privacyTitle: String
    val privacyIntro: String
    val privacyNoNetwork: String
    val privacyNoKey: String
    val privacyNoAds: String
    val privacyMinimalAccess: String
    val privacyDeleteAnytime: String

    val aboutTitle: String
    val aboutBody: String
    val version: String

    val encrypting: String
    val addFileError: String
    val openFileError: String

    fun fileCount(count: Int): String
    fun addedCount(count: Int): String
    fun itemsCount(count: Int): String
}

object Fa : Strings {
    override val appName = "پستو"
    override val appTagline = "گالری و فایل خصوصی"

    override val onboardingTitle1 = "فایل‌هایت روی گوشی خودت رمز می‌شوند"
    override val onboardingBody1 =
        "پیش از هر ذخیره‌سازی، محتوا با AES-256 رمز می‌شود. کلید فقط روی همین گوشی می‌ماند."
    override val onboardingTitle2 = "بدون اینترنت هم کامل کار می‌کند"
    override val onboardingBody2 =
        "پستو برای باز کردن و مرتب‌کردن فایل‌ها به هیچ سروری نیاز ندارد. برنامه اصلاً اجازهٔ اینترنت ندارد."
    override val onboardingTitle3 = "ما کلید نداریم"
    override val onboardingBody3 =
        "اگر رمزت را فراموش کنی، هیچ‌کس — حتی ما — نمی‌تواند فایل‌ها را باز کند. کد بازیابی را جای مطمئن نگه دار."
    override val onboardingNext = "بعدی"
    override val onboardingStart = "شروع"

    override val createTitle = "یک رمز ورود بساز"
    override val createBody = "حداقل ۶ نویسه. این رمز، کلید مخزن توست."
    override val passcodeLabel = "رمز"
    override val confirmLabel = "تکرار رمز"
    override val createButton = "ساختن مخزن"
    override val passcodeTooShort = "رمز باید حداقل ۶ نویسه باشد."
    override val passcodeMismatch = "دو رمز یکسان نیستند."

    override val recoveryTitle = "کد بازیابی"
    override val recoveryBody =
        "این کد را روی کاغذ بنویس و جای مطمئن نگه دار. تنها راه باز کردن مخزن در صورت فراموشی رمز است."
    override val recoveryWarning = "اگر هم رمز و هم این کد را گم کنی، فایل‌ها برای همیشه از دست می‌روند."
    override val copy = "کپی"
    override val copied = "کپی شد"
    override val recoverySaved = "نوشتم، ادامه"

    override val unlockTitle = "رمز را وارد کن"
    override val unlockButton = "باز کردن"
    override val wrongPasscode = "رمز درست نیست."
    override val forgotPasscode = "رمز را فراموش کردم"
    override val recoveryLabel = "کد بازیابی"
    override val unlockWithCode = "باز کردن با کد"
    override val back = "بازگشت"

    override val home = "مخزن"
    override val searchPlaceholder = "جست‌وجوی نام یا برچسب…"
    override val allFiles = "همهٔ فایل‌ها"
    override val trash = "سطل زباله"
    override val folders = "پوشه‌ها"
    override val newFolder = "پوشهٔ جدید"
    override val folderName = "نام پوشه"
    override val create = "ساختن"
    override val cancel = "لغو"
    override val save = "ذخیره"
    override val delete = "حذف"
    override val restore = "بازگردانی"
    override val moveTo = "انتقال به…"
    override val rootFolder = "مخزن"

    override val emptyTitle = "هنوز چیزی اینجا نیست"
    override val emptyBody = "با دکمهٔ + فایل اضافه کن. فایل‌ها پیش از ذخیره رمز می‌شوند."
    override val emptySearch = "چیزی پیدا نشد"
    override val emptyTrash = "سطل زباله خالی است"

    override val addFiles = "افزودن فایل"
    override val deleteOriginals = "حذف اصل فایل"
    override val deleteOriginalsOn = "جابه‌جایی: روشن"
    override val deleteOriginalsOff = "جابه‌جایی: خاموش"
    override val manualDeleteHint = "فایل داخل مخزن ذخیره شد. برای پاک‌کردن اصل آن، خودت از گالری حذفش کن."
    override val sortBy = "مرتب‌سازی"
    override val sortName = "نام"
    override val sortSize = "حجم"
    override val sortDate = "تاریخ"
    override val filterImages = "عکس"
    override val filterVideos = "ویدیو"
    override val filterAudio = "صدا"
    override val filterDocs = "سند"
    override val filterArchives = "فشرده"

    override val detailTitle = "جزئیات فایل"
    override val fieldName = "نام"
    override val fieldType = "نوع"
    override val fieldSize = "حجم"
    override val fieldCreated = "تاریخ افزودن"
    override val fieldModified = "آخرین تغییر"
    override val fieldFolder = "پوشه"
    override val fieldStorage = "محل ذخیره"
    override val storageEncrypted = "رمزگذاری‌شده روی این دستگاه"
    override val favoriteAdd = "افزودن به علاقه‌مندی"
    override val favoriteRemove = "حذف از علاقه‌مندی"
    override val openWith = "باز کردن با برنامهٔ دیگر"
    override val setupDoneTitle = "مخزن آماده شد"
    override val setupDoneBody =
        "رمز شما تنظیم شد و کلید رمزنگاری روی همین گوشی ساخته شد. کد بازیابی هم ذخیره شد؛ همان را جای مطمئن نگه دار. از این لحظه هر فایلی که اضافه کنی، پیش از ذخیره رمز می‌شود و هیچ‌جا جز این گوشی نمی‌رود."
    override val enterVault = "ورود به مخزن"
    override val enableFingerprintNow = "فعال‌کردن اثر انگشت"
    override val skipForNow = "فعلاً نه"
    override val fingerprintReady = "اثر انگشت فعال شد"
    override val fingerprintSkipped = "می‌توانی بعداً از تنظیمات فعالش کنی"

    override val disguiseTypeLabel = "ظاهر برنامه"
    override val secretCodeWrong = "کد درست نیست"
    override val secretCodePrompt = "کد مخفی"
    override val notesTitle = "یادداشت"
    override val notesHint = "اینجا بنویس…"
    override val calendarTitle = "تقویم"

    override val buildLabel = "ساخت"
    override val aboutDev = "سازنده"
    override val supportTitle = "تماس و پشتیبانی"
    override val autoLockDelay = "قفل خودکار"
    override val autoLockImmediate = "فوری"
    override val autoLock30 = "۳۰ ثانیه"
    override val autoLock60 = "۱ دقیقه"
    override val autoLockHint =
        "پیش‌فرض «فوری» است: به‌محض رفتن برنامه به پس‌زمینه یا خاموش‌شدن صفحه، مخزن قفل می‌شود و برای دیدن دوباره باید رمز بزنی."
    override val supportEmail = "پشتیبانی با ایمیل"
    override val supportEmailBody =
        "می‌توانی مشکل یا پیشنهادت را با ایمیل هم بفرستی. هر پیام خوانده و پاسخ داده می‌شود."
    override val supportChannel = "کانال ایتا"

    override val supportBody =
        "برای پرسش، پیشنهاد یا گزارش مشکل از کانال ایتای پستو پیام بده. پاسخ در همان کانال داده می‌شود."
    override val supportEitaa = "کانال ایتا"
    override val setupFailed =
        "ساختن مخزن کامل نشد. برنامه را یک بار ببند و دوباره باز کن و رمز را از نو بزن."
    override val aboutContact = "تماس و پشتیبانی"
    override val aboutFeatures = "امکانات"
    override val aboutFeature1 = "مخزن رمزگذاری‌شده با AES-256 و کلید مخصوص همین گوشی"
    override val aboutFeature2 = "پوشه، برچسب، جست‌وجوی فارسی و نمایش تمام‌صفحه"
    override val aboutFeature3 = "پنج ظاهر استتار با تغییر آیکون صفحهٔ گوشی"
    override val aboutFeature4 = "قفل با پین، الگو یا اثر انگشت"
    override val aboutFeature5 = "ارسال فایل به کاربر دیگر با بستهٔ رمزشده"
    override val aboutFeature6 = "کاملاً آفلاین؛ برنامه هیچ دسترسی اینترنتی ندارد"
    override val aboutCopyright = "© ۱۴۰۵ پستو — ساخته‌شده با عشق برای کاربران."
    override val privacySectionData = "چه داده‌ای جمع می‌کنیم؟"
    override val privacySectionEncryption = "رمزنگاری"
    override val privacyEncryptionBody =
        "همهٔ فایل‌ها با AES-256-GCM و کلیدی که فقط روی همین گوشی ساخته می‌شود رمز می‌شوند. کلید هیچ‌جا فرستاده نمی‌شود و ما نسخه‌ای از آن نداریم؛ اگر رمز و کد بازیابی را گم کنی، بازیابی ممکن نیست."
    override val privacySectionChildren = "کودکان"
    override val privacyChildrenBody =
        "پستو هیچ داده‌ای جمع نمی‌کند و تبلیغی نشان نمی‌دهد، پس برای هیچ گروه سنی خطری ندارد. با این حال ابزار نگه‌داری فایل خصوصی است و برای کودک طراحی نشده."
    override val privacySectionChanges = "تغییر این سیاست"
    override val privacyChangesBody =
        "اگر این سیاست تغییر کند، نسخهٔ جدید همراه به‌روزرسانی برنامه منتشر می‌شود و تاریخ بالای صفحه عوض می‌شود. چون داده‌ای جمع نمی‌کنیم، تغییر هم چیزی برای از دست دادن ندارد."

    override val privacyDataBody =
        "هیچ. پستو نه حساب کاربری می‌سازد، نه فایل را تحلیل می‌کند، نه آماری می‌فرستد. فایل‌ها فقط روی همین گوشی و به‌صورت رمزشده ذخیره می‌شوند.\n\nپستو جلوی عکس‌گرفتن و ضبط صفحه را می‌گیرد. تنها راه بازکردن موقت آن، دکمهٔ «اجازهٔ عکس صفحه» در تنظیمات است که با رمز ورود تأیید می‌شود و پس از ۱۰ دقیقه خودش خاموش می‌شود."
    override val privacySectionPerms = "دسترسی‌هایی که می‌گیریم"
    override val privacyPermsBody =
        "انتخاب فایل از پنجرهٔ خود اندروید (بدون دسترسی به کل حافظه)، اثر انگشت، و مجوز دوربین که فقط برای روشن‌کردن چراغ فلاش در ظاهر استتار «چراغ‌قوه» لازم است. پستو هرگز دوربین را باز نمی‌کند و عکسی نمی‌گیرد. برنامه مجوز اینترنت، مخاطبین یا موقعیت ندارد."
    override val privacySectionBackup = "پشتیبان‌گیری و ابر"
    override val privacyBackupBody =
        "پشتیبان‌گیری خودکار گوگل برای این برنامه خاموش است تا نسخه‌ای از مخزن در فضای ابری ساخته نشود. اگر روزی همگام‌سازی ابری اضافه شود، اختیاری و پیش‌فرض خاموش خواهد بود."
    override val privacySectionDelete = "حذف داده"
    override val privacyDeleteBody =
        "با «پاک کردن همهٔ داده‌ها» کلید، فایل‌ها و تنظیمات برای همیشه حذف می‌شوند. این کار قابل بازگشت نیست. حذف برنامه هم همهٔ داده‌های داخل آن را پاک می‌کند."
    override val privacySectionContact = "ارتباط با ما"
    override val privacyContactBody =
        "برای هر پرسشی دربارهٔ حریم خصوصی از مسیر «تنظیمات ← درباره» و ایمیل پشتیبانی با ما در تماس باش."
    override val privacyUpdated = "آخرین به‌روزرسانی: آذر ۱۴۰۵"
    override val checking = "در حال بررسی…"
    override val newPasscodeLabel = "رمز جدید"
    override val next = "بعدی"
    override val passcodeChanged = "رمز با موفقیت تغییر کرد"
    override val passcodeWrongCurrent = "رمز فعلی درست نیست"
    override val passcodeChangeFailed = "تغییر رمز انجام نشد"
    override val moreActions = "کارهای بیشتر"
    override val openFile = "باز کردن"
    override val gameTitle = "۲۰۴۸"
    override val gameNew = "بازی جدید"
    override val gameScore = "امتیاز"
    override val gameOver = "بازی تمام شد"
    override val clockTitle = "ساعت جهانی"
    override val converterTitle = "مبدل واحد"
    override val converterValue = "مقدار"
    override val converterFrom = "از"
    override val converterTo = "به"
    override val converterResult = "نتیجه"
    override val batteryTitle = "باتری"
    override val batteryStatus = "وضعیت"
    override val batteryCharging = "در حال شارژ"
    override val batteryDischarging = "در حال مصرف"
    override val batteryNotCharging = "شارژ نمی‌شود"
    override val batteryFull = "پر"
    override val batteryUnknown = "نامشخص"
    override val batteryTemperature = "دما"
    override val batteryVoltage = "ولتاژ"
    override val batteryHealth = "سلامت"
    override val batteryHealthGood = "سالم"
    override val batteryHealthOverheat = "خیلی گرم"
    override val batteryHealthCold = "خیلی سرد"
    override val batteryHealthDead = "از کار افتاده"
    override val batteryTechnology = "فناوری"
    override val torchPermissionNeeded = "برای روشن‌کردن چراغ گوشی"
    override val torchPermissionBody =
        "اندروید برای کنترل چراغ فلاش، مجوز دوربین می‌خواهد. پستو هیچ‌وقت دوربین را باز نمی‌کند و عکسی نمی‌گیرد؛ این مجوز فقط برای روشن‌کردن چراغ است."
    override val torchGrant = "اجازه می‌دهم"
    override val torchScreenLight = "نور صفحه"
    override val torchScreenLightOn = "نور صفحه روشن است"
    override val customIcon = "آیکون و نام دلخواه"
    override val customIconBody =
        "یک عکس از گالری انتخاب کن و یک نام بنویس. برنامه با همان عکس و نام روی صفحهٔ گوشی ساخته می‌شود."
    override val customIconPick = "انتخاب عکس"
    override val customIconName = "نام روی آیکون"
    override val customIconCreate = "ساختن آیکون"
    override val customIconCreated =
        "درخواست ساخت آیکون فرستاده شد. اگر پیام اندروید آمد، تأیید کن تا آیکون روی صفحه بیاید."
    override val customIconFailed = "ساختن آیکون ممکن نشد. دوباره تلاش کن."
    override val customIconUnsupported =
        "لانچر گوشی این قابلیت را ندارد. می‌توانی آیکون را دستی از گالری به صفحه اضافه کنی، یا استتار آماده را انتخاب کنی."
    override val customIconNameOnly =
        "عکس اختیاری است. اگر عکسی انتخاب نکنی، آیکون همان استتار فعلی استفاده می‌شود و فقط نام عوض می‌شود."
    override val customIconHideMain = "پنهان‌کردن آیکون اصلی"
    override val customIconHideMainHint =
        "اگر روشن باشد، فقط آیکون دلخواه روی صفحه می‌ماند. مطمئن شو آیکون ساخته شده، وگرنه برنامه را از تنظیمات گوشی باز کن."
    override val shareTargetTitle = "دریافت فایل از همهٔ برنامه‌ها"
    override val shareTargetHint =
        "پستو در منوی «اشتراک‌گذاری» همهٔ برنامه‌ها دیده می‌شود: گالری، پیام‌رسان، مرورگر و مدیریت فایل. اگر استتار روشن است و نمی‌خواهی اسم پستو در آن منو دیده شود، خاموشش کن."
    override val screenshotAccess = "اجازهٔ عکس صفحه"
    override val screenshotActive = "فعال است"
    override val screenshotActiveBody: (Int) -> String = { minutes ->
        "عکس گرفتن از برنامه $minutes دقیقهٔ دیگر خودکار بسته می‌شود. تا آن موقع محتوای مخزن هم قابل عکس‌برداری است، پس عکس‌ها را همین حالا بگیر."
    }
    override val screenshotTurnOnBody =
        "برای گذاشتن عکس در مایکت باید بتوانی از صفحهٔ برنامه عکس بگیری. پستو معمولاً جلوی عکس و ضبط صفحه را می‌گیرد. با روشن‌کردن این گزینه، ۱۰ دقیقه می‌توانی عکس بگیری و بعد خودکار خاموش می‌شود تا محتوای مخزن لو نرود."
    override val screenshotTurnOffBody =
        "با خاموش‌کردن این گزینه، عکس‌برداری و ضبط صفحه از پستو دوباره بسته می‌شود."
    override val screenshotOn = "عکس‌برداری از برنامه تا ۱۰ دقیقه آزاد شد."
    override val screenshotOff = "عکس‌برداری از برنامه بسته شد."
    override val guideTitle = "چطور وارد مخزن شوی؟"
    override val guideNote = "این راهنما فقط یک بار نشان داده می‌شود. رمز ورودت را جدا نگه دار."
    override val guideCalcSteps =
        "۱) کد مخفی را با دکمه‌های ماشین‌حساب بزن.\n۲) دکمهٔ = را فشار بده.\n۳) صفحهٔ رمز باز می‌شود."
    override val guideCalendarSteps =
        "۱) سه ضربهٔ پشت سر هم روی نام ماه بزن.\n۲) کد مخفی را وارد کن.\n۳) صفحهٔ رمز باز می‌شود."
    override val guideNotesSteps =
        "۱) سه ضربهٔ پشت سر هم روی عنوان «یادداشت» بزن.\n۲) کد مخفی را وارد کن.\n۳) صفحهٔ رمز باز می‌شود."
    override val guideFlashlightSteps =
        "۱) سه ضربهٔ پشت سر هم روی دایرهٔ چراغ‌قوه بزن.\n۲) کد مخفی را وارد کن.\n۳) صفحهٔ رمز باز می‌شود."
    override val guideGameSteps =
        "۱) سه ضربهٔ پشت سر هم روی عنوان «۲۰۴۸» بزن.\n۲) کد مخفی را وارد کن.\n۳) صفحهٔ رمز باز می‌شود."
    override val guideClockSteps =
        "۱) سه ضربهٔ پشت سر هم روی عنوان «ساعت جهانی» بزن.\n۲) کد مخفی را وارد کن.\n۳) صفحهٔ رمز باز می‌شود."
    override val guideTimerSteps =
        "۱) سه ضربهٔ پشت سر هم روی عدد زمان‌سنج بزن.\n۲) کد مخفی را وارد کن.\n۳) صفحهٔ رمز باز می‌شود."
    override val guideConverterSteps =
        "۱) سه ضربهٔ پشت سر هم روی عنوان «مبدل واحد» بزن.\n۲) کد مخفی را وارد کن.\n۳) صفحهٔ رمز باز می‌شود."
    override val guideBatterySteps =
        "۱) سه ضربهٔ پشت سر هم روی عنوان «باتری» بزن.\n۲) کد مخفی را وارد کن.\n۳) صفحهٔ رمز باز می‌شود."
    override val guideHiddenSteps =
        "آیکون برنامه در صفحهٔ گوشی دیده نمی‌شود. با هر بار باز کردن، مستقیم صفحهٔ رمز می‌آید."
    override val guideDismiss = "متوجه شدم"
    override val guideReopen = "راهنمای استتار"
    override val hiddenIconTitle = "آیکون نامرئی"
    override val hiddenIconBody =
        "برنامه هیچ آیکون قابل‌دیدن روی صفحهٔ گوشی ندارد. برای باز کردنش باید جای خالی آن را در صفحهٔ برنامه‌ها پیدا کنی. اگر گم شد، از تنظیمات گوشی برنامه را پیدا کن یا استتار را از داخل برنامه عوض کن."
    override val viewGrid = "نمایش شبکه‌ای"
    override val viewList = "نمایش فهرستی"
    override val transfer = "ارسال امن"
    override val transferTitle = "ارسال فایل به کاربر دیگر"
    override val transferBody =
        "فایل با یک رمز که خودت انتخاب می‌کنی قفل می‌شود و به شکل یک فایل .pestoo درمی‌آید. آن را با تلگرام یا هر برنامهٔ دیگری بفرست و رمز را جداگانه به گیرنده بگو. بدون رمز، فایل قابل باز کردن نیست — حتی برای ما."
    override val transferPassphrase = "رمز انتقال"
    override val transferPassphraseHint = "حداقل ۶ نویسه"
    override val exportPackage = "ساختن فایل و ارسال"
    override val importPackage = "دریافت فایل .pestoo"
    override val importPicked = "فایل انتخاب شد. رمز انتقالی را که فرستنده داده وارد کن."
    override val transferWrongPass = "رمز درست نیست یا فایل آسیب دیده است."
    override val transferDone = "فایل با موفقیت داخل مخزن ذخیره شد"
    override val transferFailed = "این فایل قابل خواندن نبود."
    override val transferSharedNote = "فایل آماده شد. حالا برنامه‌ای را انتخاب کن که آن را بفرستد."
    override val receiveFile = "دریافت"
    override val viewerHint = "با دو انگشت بزرگ کن؛ برای عکس بعدی بکش"
    override val backAgainToExit = "برای خروج، یک بار دیگر دکمهٔ برگشت را بزن"
    override val disguiseActivatedTitle = "استتار فعال شد"
    override val disguiseHowCalculator = "برای رسیدن به قفل: کد مخفی را بزن و بعد دکمهٔ = را فشار بده."
    override val disguiseHowCalendar = "برای رسیدن به قفل: سه ضربهٔ پشت سر هم روی نام ماه بزن، بعد کد مخفی را وارد کن."
    override val disguiseHowNotes = "برای رسیدن به قفل: سه ضربهٔ پشت سر هم روی عنوان «یادداشت» بزن، بعد کد مخفی را وارد کن."
    override val disguiseHowFlashlight = "برای رسیدن به قفل: سه ضربهٔ پشت سر هم روی عنوان بزن، بعد کد مخفی را وارد کن."
    override val disguiseHowTimer = "برای رسیدن به قفل: سه ضربهٔ پشت سر هم روی عدد زمان‌سنج بزن، بعد کد مخفی را وارد کن."
    override val iconChangedNote = "آیکون و نام برنامه در صفحهٔ گوشی هم عوض شد."
    override val gotIt = "متوجه شدم"
    override val flashlight = "چراغ‌قوه"
    override val timer = "تایمر"
    override val torchOn = "روشن"
    override val torchOff = "خاموش"
    override val torchUnavailable = "این گوشی چراغ‌قوه ندارد."
    override val timerStart = "شروع"
    override val timerStop = "توقف"
    override val timerReset = "صفر"
    override val recoveryVerifyHint = "برای تأیید، همان رمزی را که موقع ساخت گذاشتی وارد کن."
    override val lockMethod = "روش قفل"
    override val methodPin = "پین"
    override val methodPattern = "الگو"
    override val methodFingerprint = "اثر انگشت"
    override val patternHint = "حداقل ۴ نقطه را به هم وصل کن"
    override val patternTooShort = "الگو باید حداقل ۴ نقطه باشد."
    override val confirmPattern = "الگو را تکرار کن"
    override val biometricPrompt = "برای باز کردن، اثر انگشت بگذار"
    override val biometricFailed = "تشخیص اثر انگشت انجام نشد."
    override val biometricExpired =
        "اثر انگشت این گوشی عوض شده و دیگر باز نمی‌کند. با رمز وارد شو و بعد از تنظیمات دوباره روشنش کن."
    override val methodChanged = "روش قفل و رمز تازه ذخیره شد."
    override val switchMethodTitle = "عوض کردن روش قفل"
    override val switchMethodVerify = "اول رمز فعلی را با روش فعلی بزن."
    override val switchMethodNew = "حالا رمز تازه را با روش جدید بساز. از این به بعد با همین وارد می‌شوی."
    override val enableBiometric = "فعال‌کردن اثر انگشت"
    override val disableBiometric = "خاموش‌کردن اثر انگشت"
    override val biometricUnavailable = "این گوشی اثر انگشت فعال ندارد."
    override val biometricNeedsPasscode = "برای فعال‌کردن اثر انگشت اول با رمز وارد شو."

    override val recoveryWhereTitle = "کد بازیابی کجاست؟"
    override val recoveryWhereBody =
        "پستو کد بازیابی را ذخیره نمی‌کند؛ فقط نسخهٔ رمزشدهٔ کلید در حافظهٔ خصوصی برنامه است. پس تنها نسخهٔ قابل‌استفاده از این کد، همان چیزی است که خودت نگه می‌داری."
    override val share = "ذخیره یا ارسال"
    override val newRecoveryCode = "ساخت کد بازیابی جدید"
    override val newRecoveryBody = "کد جدید جای کد قبلی را می‌گیرد. برای تأیید، رمز فعلی را وارد کن."
    override val currentPasscodeLabel = "رمز فعلی"
    override val wrongPasscodeShort = "رمز درست نیست."
    override val keyStorageTitle = "کلید کجا ذخیره می‌شود؟"
    override val keyStorageBody =
        "کلید رمزشده در حافظهٔ خصوصی برنامه ذخیره می‌شود (پوشهٔ vault در فضای مخصوص پستو) و هیچ برنامهٔ دیگری به آن دسترسی ندارد. خود رمز هرگز ذخیره نمی‌شود."

    override val disguise = "استتار"
    override val disguiseBody =
        "با فعال‌کردن استتار، برنامه با ظاهر یک ماشین‌حساب باز می‌شود. برای رسیدن به قفل، کد مخفی را بزن و = را فشار بده."
    override val disguiseCodeLabel = "کد مخفی ماشین‌حساب"
    override val disguiseCodeHint = "۶ رقم"
    override val disguiseSave = "ذخیرهٔ استتار"
    override val disguiseDisabled = "استتار خاموش شد"

    override val filters = "فیلتر"
    override val favorites = "علاقه‌مندی"
    override val clearFilters = "حذف فیلترها"
    override val moveMode = "حذف اصل فایل"
    override val moveModeHint = "بعد از اینکه فایل داخل مخزن ذخیره شد، اصل آن از گالری حذف شود"
    override val deleteOriginalFailed = "اندروید اجازهٔ حذف این فایل را نداد؛ خودت از گالری پاکش کن."
    override val deleteOriginalDone = "اصل فایل‌ها از گالری پاک شد."
    override val deleteOriginalManual =
        "این نسخهٔ اندروید پنجرهٔ حذف خودکار ندارد؛ فایل‌ها را از گالری گوشی پاک کن."
    override val importDoneTitle = "فایل‌ها اضافه شدند"
    override val importFailed = "هیچ فایلی اضافه نشد. شاید فایل قابل خواندن نبود؛ دوباره امتحان کن."
    override val importOriginalsKept =
        "اصل این فایل‌ها هنوز در گالری گوشی است و هر کسی می‌تواند ببیندشان. حالا پاکشان کنیم؟"
    override val importNoOriginals =
        "این فایل‌ها از برنامهٔ دیگری فرستاده شدند و در گالری گوشی نبودند؛ فقط داخل مخزن هستند."
    override val importDeletePending =
        "پنجرهٔ اندروید باز شد؛ برای پاک‌کردن اصل فایل‌ها تأیید کن."
    override val importDeleteFailed =
        "اصل فایل‌ها پاک نشد. اگر پنجره را لغو کردی، دوباره امتحان کن."
    override val deleteOriginalsIntroTitle = "اصل فایل‌ها را از گالری پاک کنیم؟"
    override val deleteOriginalsIntroBody =
        "پستو می‌تواند بعد از اینکه فایل را داخل مخزن ذخیره کرد، اصل آن را از گالری گوشی پاک کند. بدون این کار، عکس‌ها و ویدیوها همان‌جا می‌مانند و هر کسی می‌تواند ببیندشان.\n\nاندروید قبل از حذف، یک پنجرهٔ تأیید نشان می‌دهد؛ پستو هیچ‌وقت خودش چیزی را بی‌اجازه پاک نمی‌کند."
    override val deleteOriginalsKeep = "فعلاً نگه دار"
    override val deleteOriginalsBanner = "اصل فایل‌ها در گالری گوشی می‌ماند"
    override val deleteOriginalsEnable = "روشن کن"
    override val done = "بستن"
    override val storageLocation = "محل ذخیره"

    override val settings = "تنظیمات"
    override val language = "زبان"
    override val languageFa = "فارسی"
    override val languageEn = "English"
    override val security = "امنیت"
    override val changePasscode = "تغییر رمز"
    override val privacy = "حریم خصوصی"
    override val about = "درباره"
    override val lockNow = "قفل کردن"
    override val storageUsed = "فضای مصرف‌شده"
    override val deleteAll = "پاک کردن همهٔ داده‌ها"
    override val deleteAllConfirm = "همهٔ فایل‌ها و پوشه‌ها برای همیشه پاک می‌شوند. مطمئنی؟"
    override val yesDelete = "بله، پاک کن"

    override val privacyTitle = "حریم خصوصی"
    override val privacyIntro = "این صفحه دقیقاً می‌گوید پستو چه کاری می‌کند و چه کاری نمی‌کند."
    override val privacyNoNetwork = "برنامه هیچ مجوز اینترنتی ندارد؛ سیستم‌عامل اجازهٔ اتصال نمی‌دهد."
    override val privacyNoKey = "کلید رمز فقط روی گوشی ساخته می‌شود و هرگز از آن خارج نمی‌شود."
    override val privacyNoAds = "هیچ SDK تبلیغاتی یا ردیاب تحلیلی در برنامه نیست."
    override val privacyMinimalAccess =
        "پستو فقط فایل‌هایی را می‌بیند که خودت با انتخاب‌گر سیستم انتخاب می‌کنی."
    override val privacyDeleteAnytime = "هر لحظه می‌توانی همهٔ داده‌ها را برای همیشه پاک کنی."

    override val aboutTitle = "درباره"
    override val aboutBody =
        "پستو یک مخزن رمزگذاری‌شدهٔ آفلاین است. محتوای فایل‌ها هرگز از گوشی خارج نمی‌شود."
    override val version = "نسخه"

    override val encrypting = "در حال رمزگذاری…"
    override val addFileError = "خواندن این فایل ممکن نشد."
    override val openFileError = "باز کردن این فایل ممکن نشد."

    override fun fileCount(count: Int) = "${toFa(count)} فایل"
    override fun addedCount(count: Int) = "${toFa(count)} فایل اضافه شد"
    override fun itemsCount(count: Int) = "${toFa(count)} مورد"

    private fun toFa(value: Int): String =
        value.toString().map { if (it in '0'..'9') '۰' + (it - '0') else it }.joinToString("")
}

object En : Strings {
    override val appName = "Pestoo"
    override val appTagline = "Private gallery and files"

    override val onboardingTitle1 = "Your files are encrypted on your phone"
    override val onboardingBody1 =
        "Content is encrypted with AES-256 before it is stored. The key never leaves this device."
    override val onboardingTitle2 = "Works fully offline"
    override val onboardingBody2 =
        "Pestoo needs no server to open or organise files. The app has no internet permission at all."
    override val onboardingTitle3 = "We do not hold the key"
    override val onboardingBody3 =
        "If you forget your passcode, nobody — including us — can open your files. Keep the recovery code safe."
    override val onboardingNext = "Next"
    override val onboardingStart = "Get started"

    override val createTitle = "Create a passcode"
    override val createBody = "At least 6 characters. This passcode is the key to your vault."
    override val passcodeLabel = "Passcode"
    override val confirmLabel = "Repeat passcode"
    override val createButton = "Create vault"
    override val passcodeTooShort = "Passcode must be at least 6 characters."
    override val passcodeMismatch = "The two passcodes do not match."

    override val recoveryTitle = "Recovery code"
    override val recoveryBody =
        "Write this down and keep it somewhere safe. It is the only way back in if you forget your passcode."
    override val recoveryWarning = "Lose both the passcode and this code and your files are gone for good."
    override val copy = "Copy"
    override val copied = "Copied"
    override val recoverySaved = "I saved it, continue"

    override val unlockTitle = "Enter your passcode"
    override val unlockButton = "Unlock"
    override val wrongPasscode = "Wrong passcode."
    override val forgotPasscode = "I forgot my passcode"
    override val recoveryLabel = "Recovery code"
    override val unlockWithCode = "Unlock with code"
    override val back = "Back"

    override val home = "Vault"
    override val searchPlaceholder = "Search name or tag…"
    override val allFiles = "All files"
    override val trash = "Trash"
    override val folders = "Folders"
    override val newFolder = "New folder"
    override val folderName = "Folder name"
    override val create = "Create"
    override val cancel = "Cancel"
    override val save = "Save"
    override val delete = "Delete"
    override val restore = "Restore"
    override val moveTo = "Move to…"
    override val rootFolder = "Vault"

    override val emptyTitle = "Nothing here yet"
    override val emptyBody = "Tap + to add files. Everything is encrypted before it is stored."
    override val emptySearch = "No matches"
    override val emptyTrash = "Trash is empty"

    override val addFiles = "Add files"
    override val deleteOriginals = "Remove originals"
    override val deleteOriginalsOn = "Move: on"
    override val deleteOriginalsOff = "Move: off"
    override val manualDeleteHint = "Saved to the vault. Delete the original from your gallery yourself."
    override val sortBy = "Sort"
    override val sortName = "Name"
    override val sortSize = "Size"
    override val sortDate = "Date"
    override val filterImages = "Images"
    override val filterVideos = "Videos"
    override val filterAudio = "Audio"
    override val filterDocs = "Documents"
    override val filterArchives = "Archives"

    override val detailTitle = "File details"
    override val fieldName = "Name"
    override val fieldType = "Type"
    override val fieldSize = "Size"
    override val fieldCreated = "Added"
    override val fieldModified = "Modified"
    override val fieldFolder = "Folder"
    override val fieldStorage = "Storage"
    override val storageEncrypted = "Encrypted on this device"
    override val favoriteAdd = "Add to favourites"
    override val favoriteRemove = "Remove from favourites"
    override val openWith = "Open with another app"
    override val setupDoneTitle = "Your vault is ready"
    override val setupDoneBody =
        "Your passcode is set and the encryption key was created on this phone. The recovery code is saved too — keep it somewhere safe. From now on every file you add is encrypted before it is stored and never leaves this device."
    override val enterVault = "Enter vault"
    override val enableFingerprintNow = "Enable fingerprint"
    override val skipForNow = "Not now"
    override val fingerprintReady = "Fingerprint enabled"
    override val fingerprintSkipped = "You can enable it later in settings"

    override val disguiseTypeLabel = "Cover screen"
    override val secretCodeWrong = "Wrong code"
    override val secretCodePrompt = "Secret code"
    override val notesTitle = "Notes"
    override val notesHint = "Write something…"
    override val calendarTitle = "Calendar"

    override val buildLabel = "Build"
    override val aboutDev = "Developer"
    override val supportTitle = "Contact and support"
    override val autoLockDelay = "Auto-lock"
    override val autoLockImmediate = "Immediately"
    override val autoLock30 = "30 seconds"
    override val autoLock60 = "1 minute"
    override val autoLockHint =
        "The default is immediate: as soon as the app goes to the background or the screen turns off, the vault locks and the passcode is required again."
    override val supportEmail = "Email support"
    override val supportEmailBody =
        "You can also send a problem or suggestion by email. Every message is read and answered."
    override val supportChannel = "Eitaa channel"

    override val supportBody =
        "For questions, suggestions or bug reports, message the Pestoo Eitaa channel. Replies are posted there."
    override val supportEitaa = "Eitaa channel"
    override val setupFailed =
        "The vault could not be finished. Close the app, open it again and set the passcode once more."
    override val aboutContact = "Contact and support"
    override val aboutFeatures = "Features"
    override val aboutFeature1 = "AES-256 vault with a key unique to this phone"
    override val aboutFeature2 = "Folders, tags, Persian search and full-screen viewing"
    override val aboutFeature3 = "Five cover screens that change the home-screen icon"
    override val aboutFeature4 = "Lock with PIN, pattern or fingerprint"
    override val aboutFeature5 = "Send files to another person as an encrypted package"
    override val aboutFeature6 = "Fully offline; the app has no internet permission"
    override val aboutCopyright = "© 2026 Pestoo — made with love for our users."
    override val privacySectionData = "What data do we collect?"
    override val privacySectionEncryption = "Encryption"
    override val privacyEncryptionBody =
        "Every file is encrypted with AES-256-GCM using a key created only on this phone. The key is never transmitted and we hold no copy; if you lose the passcode and the recovery code, recovery is impossible."
    override val privacySectionChildren = "Children"
    override val privacyChildrenBody =
        "Pestoo collects no data and shows no advertising, so it poses no risk to any age group. It is a private file tool, however, and is not designed for children."
    override val privacySectionChanges = "Changes to this policy"
    override val privacyChangesBody =
        "If this policy changes, the new version ships with an app update and the date above changes. Since we collect no data, there is nothing to lose either way."

    override val privacyDataBody =
        "None. Pestoo creates no account, analyses no files and sends no analytics. Files are stored only on this phone, encrypted.\n\nPestoo blocks screenshots and screen recording. The only way to lift that briefly is the \"Allow screenshots\" button in Settings, which asks for your passcode and switches itself off after 10 minutes."
    override val privacySectionPerms = "Permissions we request"
    override val privacyPermsBody =
        "Picking files through Android's own picker (no access to all storage), fingerprint, and the camera permission, which is needed only to drive the flash LED in the flashlight cover screen. Pestoo never opens the camera and never takes a picture. The app has no internet, contacts or location permission."
    override val privacySectionBackup = "Backup and cloud"
    override val privacyBackupBody =
        "Google automatic backup is disabled for this app, so no copy of the vault is created in the cloud. If cloud sync is added later it will be optional and off by default."
    override val privacySectionDelete = "Deleting data"
    override val privacyDeleteBody =
        "Delete all data removes the key, files and settings permanently. This cannot be undone. Uninstalling the app also deletes everything inside it."
    override val privacySectionContact = "Contact us"
    override val privacyContactBody =
        "For any privacy question, reach us from Settings → About or the support email."
    override val privacyUpdated = "Last updated: December 2026"
    override val checking = "Checking…"
    override val newPasscodeLabel = "New passcode"
    override val next = "Next"
    override val passcodeChanged = "Passcode changed"
    override val passcodeWrongCurrent = "Current passcode is wrong"
    override val passcodeChangeFailed = "Could not change the passcode"
    override val moreActions = "More actions"
    override val openFile = "Open"
    override val gameTitle = "2048"
    override val gameNew = "New game"
    override val gameScore = "Score"
    override val gameOver = "Game over"
    override val clockTitle = "World clock"
    override val converterTitle = "Unit converter"
    override val converterValue = "Value"
    override val converterFrom = "From"
    override val converterTo = "To"
    override val converterResult = "Result"
    override val batteryTitle = "Battery"
    override val batteryStatus = "Status"
    override val batteryCharging = "Charging"
    override val batteryDischarging = "Discharging"
    override val batteryNotCharging = "Not charging"
    override val batteryFull = "Full"
    override val batteryUnknown = "Unknown"
    override val batteryTemperature = "Temperature"
    override val batteryVoltage = "Voltage"
    override val batteryHealth = "Health"
    override val batteryHealthGood = "Good"
    override val batteryHealthOverheat = "Overheating"
    override val batteryHealthCold = "Too cold"
    override val batteryHealthDead = "Dead"
    override val batteryTechnology = "Technology"
    override val torchPermissionNeeded = "To turn on the phone light"
    override val torchPermissionBody =
        "Android requires the camera permission to control the flash LED. Pestoo never opens the camera and never takes a picture; the permission is used only for the torch."
    override val torchGrant = "Allow"
    override val torchScreenLight = "Screen light"
    override val torchScreenLightOn = "Screen light is on"
    override val customIcon = "Custom icon and name"
    override val customIconBody =
        "Pick a photo from your gallery and type a name. The app appears on your home screen with that photo and name."
    override val customIconPick = "Choose photo"
    override val customIconName = "Name on the icon"
    override val customIconCreate = "Create icon"
    override val customIconCreated =
        "Icon request sent. If Android shows a prompt, confirm it to place the icon."
    override val customIconFailed = "Could not create the icon. Please try again."
    override val customIconUnsupported =
        "This launcher does not support it. You can add the icon to your home screen manually from the gallery, or pick one of the ready disguises."
    override val customIconNameOnly =
        "The photo is optional. Without one, the current disguise icon is used and only the name changes."
    override val customIconHideMain = "Hide the main icon"
    override val customIconHideMainHint =
        "When on, only the custom icon remains. Make sure it was created first, otherwise open the app from system settings."
    override val shareTargetTitle = "Receive files from any app"
    override val shareTargetHint =
        "Pestoo appears in the share sheet of every app: gallery, messengers, browsers and file managers. Turn it off if a disguise is active and you do not want the name visible there."
    override val screenshotAccess = "Allow screenshots"
    override val screenshotActive = "On"
    override val screenshotActiveBody: (Int) -> String = { minutes ->
        "Screenshots stay allowed for $minutes more minutes, then switch off automatically. The vault contents can be captured during that time, so take the photos now."
    }
    override val screenshotTurnOnBody =
        "Myket needs screenshots of the app, but Pestoo normally blocks screenshots and screen recording. Turning this on allows them for 10 minutes; then it switches itself off so the vault is never left exposed."
    override val screenshotTurnOffBody =
        "Turning this off blocks screenshots and screen recording of Pestoo again."
    override val screenshotOn = "Screenshots are allowed for the next 10 minutes."
    override val screenshotOff = "Screenshots are blocked again."
    override val guideTitle = "How to open the vault"
    override val guideNote = "This guide is shown once. Keep your passcode somewhere separate."
    override val guideCalcSteps =
        "1) Type your secret code on the keypad.\n2) Press =.\n3) The lock screen opens."
    override val guideCalendarSteps =
        "1) Tap the month name three times.\n2) Enter your secret code.\n3) The lock screen opens."
    override val guideNotesSteps =
        "1) Tap the Notes title three times.\n2) Enter your secret code.\n3) The lock screen opens."
    override val guideFlashlightSteps =
        "1) Tap the flashlight circle three times.\n2) Enter your secret code.\n3) The lock screen opens."
    override val guideGameSteps =
        "1) Tap the 2048 title three times.\n2) Enter your secret code.\n3) The lock screen opens."
    override val guideClockSteps =
        "1) Tap the World clock title three times.\n2) Enter your secret code.\n3) The lock screen opens."
    override val guideTimerSteps =
        "1) Tap the timer reading three times.\n2) Enter your secret code.\n3) The lock screen opens."
    override val guideConverterSteps =
        "1) Tap the Unit converter title three times.\n2) Enter your secret code.\n3) The lock screen opens."
    override val guideBatterySteps =
        "1) Tap the Battery title three times.\n2) Enter your secret code.\n3) The lock screen opens."
    override val guideHiddenSteps =
        "The app has no visible icon. Opening it goes straight to the lock screen."
    override val guideDismiss = "Got it"
    override val guideReopen = "Cover screen guide"
    override val hiddenIconTitle = "Invisible icon"
    override val hiddenIconBody =
        "The app has no visible icon on your home screen. To open it, find the empty spot in your app drawer. If you lose it, find Pestoo in the system settings, or change the cover from inside the app."
    override val viewGrid = "Grid view"
    override val viewList = "List view"
    override val transfer = "Secure share"
    override val transferTitle = "Send a file to another person"
    override val transferBody =
        "The file is locked with a passphrase you choose and saved as a .pestoo file. Send it over Telegram or any other app, and tell the recipient the passphrase separately. Without it the file cannot be opened — not even by us."
    override val transferPassphrase = "Transfer passphrase"
    override val transferPassphraseHint = "At least 6 characters"
    override val exportPackage = "Create and send"
    override val importPackage = "Receive a .pestoo file"
    override val importPicked = "File selected. Enter the transfer passphrase from the sender."
    override val transferWrongPass = "Wrong passphrase, or the file is damaged."
    override val transferDone = "File saved into your vault"
    override val transferFailed = "This file could not be read."
    override val transferSharedNote = "Package ready. Choose an app to send it with."
    override val receiveFile = "Receive"
    override val viewerHint = "Pinch to zoom; swipe for the next photo"
    override val backAgainToExit = "Press back again to exit"
    override val disguiseActivatedTitle = "Cover screen enabled"
    override val disguiseHowCalculator = "To reach the lock: type your secret code, then press =."
    override val disguiseHowCalendar = "To reach the lock: tap the month name three times, then enter your secret code."
    override val disguiseHowNotes = "To reach the lock: tap the Notes title three times, then enter your secret code."
    override val disguiseHowFlashlight = "To reach the lock: tap the title three times, then enter your secret code."
    override val disguiseHowTimer = "To reach the lock: tap the timer reading three times, then enter your secret code."
    override val iconChangedNote = "The app icon and name on your home screen changed too."
    override val gotIt = "Got it"
    override val flashlight = "Flashlight"
    override val timer = "Timer"
    override val torchOn = "On"
    override val torchOff = "Off"
    override val torchUnavailable = "This device has no flashlight."
    override val timerStart = "Start"
    override val timerStop = "Stop"
    override val timerReset = "Reset"
    override val recoveryVerifyHint = "Enter the same passcode you created the vault with."
    override val lockMethod = "Lock method"
    override val methodPin = "PIN"
    override val methodPattern = "Pattern"
    override val methodFingerprint = "Fingerprint"
    override val patternHint = "Connect at least 4 dots"
    override val patternTooShort = "Pattern must use at least 4 dots."
    override val confirmPattern = "Repeat pattern"
    override val biometricPrompt = "Touch the sensor to unlock"
    override val biometricFailed = "Fingerprint was not recognised."
    override val biometricExpired =
        "The fingerprints on this phone changed and can no longer unlock. Sign in with your passcode, then turn it on again in Settings."
    override val methodChanged = "The lock method and new passcode were saved."
    override val switchMethodTitle = "Change lock method"
    override val switchMethodVerify = "First enter your current passcode the current way."
    override val switchMethodNew = "Now create the new passcode with the new method. From now on this is what you use."
    override val enableBiometric = "Enable fingerprint"
    override val disableBiometric = "Disable fingerprint"
    override val biometricUnavailable = "This device has no enrolled fingerprint."
    override val biometricNeedsPasscode = "Unlock with your passcode first to enable fingerprint."

    override val recoveryWhereTitle = "Where is the recovery code?"
    override val recoveryWhereBody =
        "Pestoo does not store the recovery code. Only an encrypted copy of the key sits in the app's private storage, so the only usable copy of the code is the one you keep yourself."
    override val share = "Save or share"
    override val newRecoveryCode = "Create a new recovery code"
    override val newRecoveryBody = "The new code replaces the old one. Enter your current passcode to confirm."
    override val currentPasscodeLabel = "Current passcode"
    override val wrongPasscodeShort = "Wrong passcode."
    override val keyStorageTitle = "Where is the key stored?"
    override val keyStorageBody =
        "The wrapped key is stored in the app's private storage (the vault folder inside Pestoo's own data) and no other app can reach it. The passcode itself is never stored."

    override val disguise = "Disguise"
    override val disguiseBody =
        "With disguise on, the app opens as a calculator. Enter your secret code and press = to reach the lock."
    override val disguiseCodeLabel = "Calculator secret code"
    override val disguiseCodeHint = "6 digits"
    override val disguiseSave = "Save disguise"
    override val disguiseDisabled = "Disguise turned off"

    override val filters = "Filter"
    override val favorites = "Favourites"
    override val clearFilters = "Clear filters"
    override val moveMode = "Remove originals"
    override val moveModeHint = "After a file is saved in the vault, delete the original from your gallery"
    override val deleteOriginalFailed = "Android refused to delete this file; remove it from your gallery yourself."
    override val deleteOriginalDone = "The originals were removed from your gallery."
    override val deleteOriginalManual =
        "This version of Android has no automatic delete prompt; remove the files from your gallery."
    override val importDoneTitle = "Files added"
    override val importFailed = "No file was added. The file may be unreadable; please try again."
    override val importOriginalsKept =
        "The originals are still in your gallery, where anyone can see them. Remove them now?"
    override val importNoOriginals =
        "These files were shared from another app and were not in your gallery; they exist only in the vault."
    override val importDeletePending =
        "The Android dialog is open; confirm it to remove the originals."
    override val importDeleteFailed =
        "The originals were not removed. If you cancelled the dialog, try again."
    override val deleteOriginalsIntroTitle = "Remove originals from the gallery?"
    override val deleteOriginalsIntroBody =
        "After a file is saved in the vault, Pestoo can delete its copy from your gallery. Without that, the photo or video stays visible to anyone holding your phone.\n\nAndroid always shows its own confirmation first; Pestoo never deletes anything silently."
    override val deleteOriginalsKeep = "Keep them for now"
    override val deleteOriginalsBanner = "Originals stay in your gallery"
    override val deleteOriginalsEnable = "Turn on"
    override val done = "Close"
    override val storageLocation = "Stored in"

    override val settings = "Settings"
    override val language = "Language"
    override val languageFa = "فارسی"
    override val languageEn = "English"
    override val security = "Security"
    override val changePasscode = "Change passcode"
    override val privacy = "Privacy"
    override val about = "About"
    override val lockNow = "Lock now"
    override val storageUsed = "Storage used"
    override val deleteAll = "Delete all data"
    override val deleteAllConfirm = "All files and folders will be permanently deleted. Are you sure?"
    override val yesDelete = "Yes, delete"

    override val privacyTitle = "Privacy"
    override val privacyIntro = "This page states exactly what Pestoo does and does not do."
    override val privacyNoNetwork = "The app has no internet permission; the OS will not allow a connection."
    override val privacyNoKey = "The encryption key is created on your phone and never leaves it."
    override val privacyNoAds = "There is no advertising SDK and no analytics tracker in the app."
    override val privacyMinimalAccess = "Pestoo only sees the files you pick through the system picker."
    override val privacyDeleteAnytime = "You can permanently delete everything at any time."

    override val aboutTitle = "About"
    override val aboutBody =
        "Pestoo is an offline encrypted vault. File content never leaves your phone."
    override val version = "Version"

    override val encrypting = "Encrypting…"
    override val addFileError = "This file could not be read."
    override val openFileError = "This file could not be opened."

    override fun fileCount(count: Int) = if (count == 1) "1 file" else "$count files"
    override fun addedCount(count: Int) = if (count == 1) "1 file added" else "$count files added"
    override fun itemsCount(count: Int) = if (count == 1) "1 item" else "$count items"
}

enum class AppLocale(val strings: Strings, val isRtl: Boolean, val tag: String) {
    FA(Fa, true, "fa"),
    EN(En, false, "en"),
}
