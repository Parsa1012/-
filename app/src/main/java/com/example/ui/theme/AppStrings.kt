package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.model.DateFilter
import com.example.data.model.FileCategory
import com.example.data.model.SizeFilter
import com.example.data.model.SortOption
import com.example.data.model.ThemeMode
import com.example.data.model.TransferOperation
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class AppStrings(
    val isPersian: Boolean,
    val appName: String,
    val offlineBadge: String,
    // Bottom nav
    val tabHome: String,
    val tabFiles: String,
    val tabCategories: String,
    val tabTools: String,
    val tabSettings: String,
    // Common
    val cancel: String,
    val confirm: String,
    val save: String,
    val ok: String,
    val close: String,
    val delete: String,
    val restore: String,
    val share: String,
    val openWith: String,
    val details: String,
    val rename: String,
    val copy: String,
    val move: String,
    val pasteHere: String,
    val createZip: String,
    val extractZip: String,
    val extractSelected: String,
    val extractAll: String,
    val selectAll: String,
    val deselectAll: String,
    val selectedCount: (Int) -> String,
    val itemsCount: (Int) -> String,
    val addFavorite: String,
    val removeFavorite: String,
    val refresh: String,
    val back: String,
    val emptyFolderTitle: String,
    val emptyFolderDesc: String,
    val scanNow: String,
    val scanning: String,
    val indexedFiles: (Int) -> String,
    val loading: String,
    val error: String,
    val success: String,
    // Permissions
    val permTitle: String,
    val permDesc: String,
    val permAllFilesBtn: String,
    val permMediaBtn: String,
    val permGranted: String,
    val permNotGranted: String,
    val permFullAccess: String,
    val permMediaOnly: String,
    val permNoAccess: String,
    val pickFolderSaf: String,
    val safAddedFolders: String,
    // Home
    val searchHint: String,
    val storageStatus: String,
    val internalStorage: String,
    val sdCard: String,
    val usedOf: (String, String) -> String,
    val freeSpace: (String) -> String,
    val quickCategories: String,
    val seeAll: String,
    val recentFiles: String,
    val favoriteFolders: String,
    val noRecentFiles: String,
    val noFavorites: String,
    val organizerShortcuts: String,
    val quickFolders: String,
    // Files
    val newFolder: String,
    val newFolderHint: String,
    val renameHint: String,
    val showHidden: String,
    val listView: String,
    val gridView: String,
    val sortBy: String,
    val sortAsc: String,
    val sortDesc: String,
    val folderTree: String,
    val rootStorage: String,
    val copyToHere: String,
    val moveToHere: String,
    val clipboardLabel: (Int, Boolean) -> String,
    val deleteConfirmTitle: String,
    val deleteConfirmTrash: (Int) -> String,
    val deleteConfirmPerm: (Int) -> String,
    val zipNameHint: String,
    val pickDestination: String,
    // Categories
    val catImages: String,
    val catVideos: String,
    val catAudio: String,
    val catDocuments: String,
    val catPdf: String,
    val catArchives: String,
    val catApks: String,
    val catDownloads: String,
    val catLarge: String,
    val catRecent: String,
    val catFavorites: String,
    val catOther: String,
    // Search
    val searchTitle: String,
    val searchHistory: String,
    val clearHistory: String,
    val filterExtension: String,
    val filterDate: String,
    val filterSize: String,
    val filterType: String,
    val includeFolders: String,
    val allTypes: String,
    val noSearchResults: String,
    val resultsCount: (Int) -> String,
    val dateAny: String,
    val dateToday: String,
    val dateWeek: String,
    val dateMonth: String,
    val dateOlder3m: String,
    val sizeAny: String,
    val sizeSmall: String,
    val sizeMedium: String,
    val sizeLarge: String,
    val sizeHuge: String,
    // Sort
    val sortName: String,
    val sortDate: String,
    val sortSize: String,
    val sortType: String,
    // Tools
    val toolsTitle: String,
    val toolAnalyzer: String,
    val toolAnalyzerDesc: String,
    val toolDuplicates: String,
    val toolDuplicatesDesc: String,
    val toolLargeFiles: String,
    val toolLargeFilesDesc: String,
    val toolLargeFolders: String,
    val toolLargeFoldersDesc: String,
    val toolUnorganized: String,
    val toolUnorganizedDesc: String,
    val toolOldFiles: String,
    val toolOldFilesDesc: String,
    val toolSuggestions: String,
    val toolSuggestionsDesc: String,
    val toolRecycleBin: String,
    val toolRecycleBinDesc: String,
    val toolZipManager: String,
    val toolZipManagerDesc: String,
    val totalCapacity: String,
    val usedSpaceLabel: String,
    val freeSpaceLabel: String,
    val tapCategoryHint: String,
    val wastedSpace: (String) -> String,
    val noDuplicates: String,
    val noLargeFiles: String,
    val noOldFiles: String,
    val noUnorganized: String,
    val organizeNow: String,
    val moveSelectedToFolder: String,
    val deleteDuplicatesKeepOldest: String,
    val trashEmpty: String,
    val emptyTrash: String,
    val emptyTrashConfirm: String,
    val restoreSuccess: String,
    val zipArchivesOnDevice: String,
    val noZipFiles: String,
    val pickFilesToZip: String,
    // Preview
    val previewTitle: String,
    val previewUnsupported: String,
    val previewPage: (Int, Int) -> String,
    val apkAppName: String,
    val apkPackage: String,
    val apkVersion: String,
    val apkSize: String,
    val apkSdk: String,
    val zipContents: String,
    val zipEntriesCount: (Int) -> String,
    val detailName: String,
    val detailPath: String,
    val detailSize: String,
    val detailModified: String,
    val detailMime: String,
    val detailExtension: String,
    val detailType: String,
    val detailFolder: String,
    val detailFile: String,
    // Transfer
    val opCopy: String,
    val opMove: String,
    val opDelete: String,
    val opTrash: String,
    val opRestore: String,
    val opZipCreate: String,
    val opZipExtract: String,
    val operationDone: String,
    // Settings
    val settingsTitle: String,
    val sectionAppearance: String,
    val sectionFiles: String,
    val sectionStoragePerm: String,
    val sectionDataPrivacy: String,
    val languageLabel: String,
    val themeLabel: String,
    val themeSystem: String,
    val themeLight: String,
    val themeDark: String,
    val defaultViewLabel: String,
    val defaultSortLabel: String,
    val hiddenFilesLabel: String,
    val hiddenFilesDesc: String,
    val managePermissionsLabel: String,
    val useRecycleBinLabel: String,
    val useRecycleBinDesc: String,
    val clearCacheLabel: String,
    val clearCacheDesc: String,
    val clearSearchHistoryLabel: String,
    val resetSettingsLabel: String,
    val resetConfirmTitle: String,
    val resetConfirmDesc: String,
    val privacyCardTitle: String,
    val privacyCardDesc: String,
    val cacheCleared: (String) -> String,
    val settingsResetDone: String,
    val searchHistoryCleared: String
)

val PersianStrings = AppStrings(
    isPersian = true,
    appName = "Smart File Manager",
    offlineBadge = "کاملاً آفلاین",
    tabHome = "خانه",
    tabFiles = "پوشه‌ها",
    tabCategories = "دسته‌بندی",
    tabTools = "ابزارها",
    tabSettings = "تنظیمات",
    cancel = "لغو",
    confirm = "تأیید",
    save = "ذخیره",
    ok = "باشه",
    close = "بستن",
    delete = "حذف",
    restore = "بازیابی",
    share = "اشتراک‌گذاری",
    openWith = "باز کردن با برنامه دیگر",
    details = "جزئیات",
    rename = "تغییر نام",
    copy = "کپی",
    move = "انتقال",
    pasteHere = "جای‌گذاری اینجا",
    createZip = "ساخت ZIP",
    extractZip = "استخراج ZIP",
    extractSelected = "استخراج موارد انتخاب‌شده",
    extractAll = "استخراج همه",
    selectAll = "انتخاب همه",
    deselectAll = "لغو انتخاب",
    selectedCount = { "${localizeDigits(it.toString(), true)} مورد انتخاب شده" },
    itemsCount = { "${localizeDigits(it.toString(), true)} مورد" },
    addFavorite = "افزودن به علاقه‌مندی‌ها",
    removeFavorite = "حذف از علاقه‌مندی‌ها",
    refresh = "اسکن مجدد",
    back = "بازگشت",
    emptyFolderTitle = "این پوشه خالی است",
    emptyFolderDesc = "فایل یا زیرپوشه‌ای در این مسیر وجود ندارد.",
    scanNow = "اسکن حافظه",
    scanning = "در حال اسکن حافظه…",
    indexedFiles = { "${localizeDigits(it.toString(), true)} فایل نمایه‌سازی شده" },
    loading = "در حال بارگذاری…",
    error = "خطا",
    success = "انجام شد",
    permTitle = "دسترسی به حافظه دستگاه",
    permDesc = "برای مدیریت کامل پوشه‌ها، جابه‌جایی، ساخت ZIP و نظم‌دهی کاملاً آفلاین فایل‌ها، مجوز دسترسی به فایل‌ها را فعال کنید. هیچ اطلاعاتی از دستگاه خارج نمی‌شود.",
    permAllFilesBtn = "فعال‌سازی دسترسی کامل به فایل‌ها",
    permMediaBtn = "دسترسی به رسانه (تصویر/ویدئو/صدا)",
    permGranted = "فعال",
    permNotGranted = "غیرفعال",
    permFullAccess = "دسترسی کامل به حافظه فعال است",
    permMediaOnly = "فقط دسترسی به رسانه‌ها فعال است",
    permNoAccess = "مجوز دسترسی به حافظه هنوز داده نشده است",
    pickFolderSaf = "انتخاب پوشه (SAF)",
    safAddedFolders = "پوشه‌های اضافه‌شده با SAF",
    searchHint = "جست‌وجوی نام فایل، پسوند یا پوشه…",
    storageStatus = "وضعیت حافظه",
    internalStorage = "حافظه داخلی",
    sdCard = "کارت حافظه",
    usedOf = { used, total -> "$used از $total" },
    freeSpace = { free -> "فضای آزاد: $free" },
    quickCategories = "دسته‌بندی‌های سریع",
    seeAll = "مشاهده همه",
    recentFiles = "فایل‌های اخیر",
    favoriteFolders = "پوشه‌های موردعلاقه",
    noRecentFiles = "هنوز فایلی باز نشده است.",
    noFavorites = "پوشه یا فایل موردعلاقه‌ای ثبت نشده است.",
    organizerShortcuts = "ابزارهای نظم‌دهی",
    quickFolders = "پوشه‌های اصلی گوشی",
    newFolder = "پوشه جدید",
    newFolderHint = "نام پوشه را وارد کنید",
    renameHint = "نام جدید",
    showHidden = "نمایش فایل‌های مخفی",
    listView = "نمایش فهرستی",
    gridView = "نمایش شبکه‌ای",
    sortBy = "مرتب‌سازی",
    sortAsc = "صعودی",
    sortDesc = "نزولی",
    folderTree = "مسیر و درخت پوشه‌ها",
    rootStorage = "حافظه",
    copyToHere = "کپی به اینجا",
    moveToHere = "انتقال به اینجا",
    clipboardLabel = { count, isCut ->
        val action = if (isCut) "انتقال" else "کپی"
        "${localizeDigits(count.toString(), true)} مورد آماده $action"
    },
    deleteConfirmTitle = "تأیید حذف",
    deleteConfirmTrash = { count -> "${localizeDigits(count.toString(), true)} مورد انتخاب‌شده به سطل زباله داخلی منتقل شود؟ بعداً قابل بازیابی است." },
    deleteConfirmPerm = { count -> "${localizeDigits(count.toString(), true)} مورد انتخاب‌شده به‌صورت دائمی حذف شود؟ این عمل قابل بازگشت نیست." },
    zipNameHint = "نام فایل فشرده (بدون .zip)",
    pickDestination = "انتخاب پوشه مقصد",
    catImages = "تصاویر",
    catVideos = "ویدئوها",
    catAudio = "صوت و موسیقی",
    catDocuments = "اسناد",
    catPdf = "فایل‌های PDF",
    catArchives = "فایل‌های فشرده",
    catApks = "نصب اندروید (APK)",
    catDownloads = "دانلودشده‌ها",
    catLarge = "فایل‌های حجیم",
    catRecent = "فایل‌های اخیر",
    catFavorites = "موردعلاقه‌ها",
    catOther = "سایر فایل‌ها",
    searchTitle = "جست‌وجوی پیشرفته آفلاین",
    searchHistory = "تاریخچه جست‌وجو",
    clearHistory = "پاک کردن تاریخچه",
    filterExtension = "پسوند (مثلاً pdf, jpg)",
    filterDate = "بازه تاریخ",
    filterSize = "محدوده حجم",
    filterType = "نوع فایل",
    includeFolders = "جست‌وجو در نام پوشه‌ها",
    allTypes = "همه",
    noSearchResults = "هیچ فایل یا پوشه‌ای با این مشخصات پیدا نشد.",
    resultsCount = { "${localizeDigits(it.toString(), true)} نتیجه" },
    dateAny = "همه زمان‌ها",
    dateToday = "امروز",
    dateWeek = "۷ روز اخیر",
    dateMonth = "۳۰ روز اخیر",
    dateOlder3m = "قدیمی‌تر از ۹۰ روز",
    sizeAny = "همه حجم‌ها",
    sizeSmall = "کمتر از ۱ مگابایت",
    sizeMedium = "۱ تا ۱۰ مگابایت",
    sizeLarge = "۱۰ تا ۱۰۰ مگابایت",
    sizeHuge = "بیشتر از ۱۰۰ مگابایت",
    sortName = "نام",
    sortDate = "تاریخ",
    sortSize = "حجم",
    sortType = "نوع / پسوند",
    toolsTitle = "ابزارهای نظم‌دهی و تحلیل",
    toolAnalyzer = "تحلیل فضای ذخیره‌سازی",
    toolAnalyzerDesc = "نمودار مصرف حافظه و دسترسی مستقیم به هر دسته",
    toolDuplicates = "فایل‌های تکراری",
    toolDuplicatesDesc = "مقایسه دقیق حجم و هش SHA-256 برای آزادسازی فضا",
    toolLargeFiles = "فایل‌های حجیم",
    toolLargeFilesDesc = "فایل‌های بزرگ‌تر از ۲۵ مگابایت",
    toolLargeFolders = "پوشه‌های حجیم",
    toolLargeFoldersDesc = "پرمصرف‌ترین پوشه‌های گوشی به ترتیب حجم",
    toolUnorganized = "فایل‌های بدون پوشه‌بندی",
    toolUnorganizedDesc = "فایل‌های پراکنده در مسیرهای اصلی و دانلود",
    toolOldFiles = "فایل‌های قدیمی",
    toolOldFilesDesc = "فایل‌های تغییرنیافته بیش از ۹۰ روز",
    toolSuggestions = "پیشنهاد دسته‌بندی هوشمند",
    toolSuggestionsDesc = "مرتب‌سازی و انتقال گروهی بر اساس نوع فایل",
    toolRecycleBin = "سطل زباله داخلی",
    toolRecycleBinDesc = "بازیابی یا حذف دائمی فایل‌های پاک‌شده",
    toolZipManager = "مدیریت فایل‌های ZIP",
    toolZipManagerDesc = "مشاهده محتوا، استخراج انتخابی و ساخت فایل فشرده",
    totalCapacity = "ظرفیت کل",
    usedSpaceLabel = "استفاده‌شده",
    freeSpaceLabel = "فضای آزاد",
    tapCategoryHint = "برای مشاهده فایل‌های هر دسته، روی آن ضربه بزنید.",
    wastedSpace = { "فضای قابل آزادسازی: $it" },
    noDuplicates = "هیچ فایل تکراری پیدا نشد.",
    noLargeFiles = "فایل حجیمی (بالای ۲۵ مگابایت) یافت نشد.",
    noOldFiles = "فایل قدیمی‌تر از ۹۰ روز یافت نشد.",
    noUnorganized = "همه فایل‌ها منظم و در پوشه‌های خود هستند.",
    organizeNow = "مرتب‌سازی گروهی",
    moveSelectedToFolder = "انتقال به پوشه پیشنهادی",
    deleteDuplicatesKeepOldest = "حذف نسخه‌های اضافه (نگهداری قدیمی‌ترین)",
    trashEmpty = "سطل زباله خالی است.",
    emptyTrash = "خالی کردن سطل زباله",
    emptyTrashConfirm = "تمام فایل‌های داخل سطل زباله به‌صورت دائمی حذف شوند؟",
    restoreSuccess = "فایل با موفقیت بازیابی شد",
    zipArchivesOnDevice = "فایل‌های ZIP روی دستگاه",
    noZipFiles = "فایل فشرده ZIP یافت نشد.",
    pickFilesToZip = "برای ساخت ZIP، از تب پوشه‌ها فایل‌ها را انتخاب و گزینه ساخت ZIP را بزنید.",
    previewTitle = "پیش‌نمایش فایل",
    previewUnsupported = "پیش‌نمایش داخلی برای این فرمت پشتیبانی نمی‌شود. می‌توانید آن را با برنامه‌های نصب‌شده روی گوشی باز کنید.",
    previewPage = { cur, total -> "صفحه ${localizeDigits(cur.toString(), true)} از ${localizeDigits(total.toString(), true)}" },
    apkAppName = "نام برنامه",
    apkPackage = "نام پکیج",
    apkVersion = "نسخه",
    apkSize = "حجم فایل",
    apkSdk = "سطح SDK (حداقل / هدف)",
    zipContents = "محتوای فایل فشرده",
    zipEntriesCount = { "${localizeDigits(it.toString(), true)} فایل / پوشه" },
    detailName = "نام",
    detailPath = "مسیر کامل",
    detailSize = "حجم دقیق",
    detailModified = "آخرین تغییر",
    detailMime = "MIME Type",
    detailExtension = "پسوند",
    detailType = "نوع",
    detailFolder = "پوشه",
    detailFile = "فایل",
    opCopy = "در حال کپی…",
    opMove = "در حال انتقال…",
    opDelete = "در حال حذف…",
    opTrash = "در حال انتقال به سطل زباله…",
    opRestore = "در حال بازیابی…",
    opZipCreate = "در حال ساخت فایل ZIP…",
    opZipExtract = "در حال استخراج فایل ZIP…",
    operationDone = "عملیات با موفقیت انجام شد",
    settingsTitle = "تنظیمات و شخصی‌سازی",
    sectionAppearance = "ظاهر و زبان",
    sectionFiles = "مدیریت فایل‌ها",
    sectionStoragePerm = "حافظه و مجوزها",
    sectionDataPrivacy = "داده‌ها و حریم خصوصی",
    languageLabel = "زبان برنامه",
    themeLabel = "پوسته (تم)",
    themeSystem = "مطابق سیستم",
    themeLight = "روشن",
    themeDark = "تاریک",
    defaultViewLabel = "حالت نمایش پیش‌فرض",
    defaultSortLabel = "مرتب‌سازی پیش‌فرض",
    hiddenFilesLabel = "نمایش فایل‌های مخفی",
    hiddenFilesDesc = "فایل‌ها و پوشه‌هایی که با نقطه (.) شروع می‌شوند",
    managePermissionsLabel = "مدیریت مجوزهای حافظه",
    useRecycleBinLabel = "سطل زباله داخلی امن",
    useRecycleBinDesc = "انتقال فایل‌های حذف‌شده به سطل زباله به‌جای حذف دائمی فوری",
    clearCacheLabel = "پاک‌سازی داده‌های موقت",
    clearCacheDesc = "حذف کش و بازسازی نمایه محلی فایل‌ها",
    clearSearchHistoryLabel = "پاک کردن تاریخچه جست‌وجو",
    resetSettingsLabel = "بازنشانی تنظیمات",
    resetConfirmTitle = "بازنشانی تنظیمات",
    resetConfirmDesc = "تمام تنظیمات ظاهری و پیش‌فرض‌های نمایش به حالت اولیه برگردند؟",
    privacyCardTitle = "حریم خصوصی ۱۰۰٪ آفلاین",
    privacyCardDesc = "این برنامه بدون مجوز اینترنت ساخته شده است. هیچ فایل، نام پوشه یا گزارشی به هیچ سرور خارجی ارسال نمی‌شود و تمام پایگاه داده روی دستگاه شما نگهداری می‌شود.",
    cacheCleared = { "داده‌های موقت پاک شد ($it)" },
    settingsResetDone = "تنظیمات به حالت پیش‌فرض بازگشت",
    searchHistoryCleared = "تاریخچه جست‌وجو پاک شد"
)

val EnglishStrings = AppStrings(
    isPersian = false,
    appName = "Smart File Manager",
    offlineBadge = "100% Offline",
    tabHome = "Home",
    tabFiles = "Folders",
    tabCategories = "Categories",
    tabTools = "Tools",
    tabSettings = "Settings",
    cancel = "Cancel",
    confirm = "Confirm",
    save = "Save",
    ok = "OK",
    close = "Close",
    delete = "Delete",
    restore = "Restore",
    share = "Share",
    openWith = "Open with another app",
    details = "Details",
    rename = "Rename",
    copy = "Copy",
    move = "Move",
    pasteHere = "Paste here",
    createZip = "Create ZIP",
    extractZip = "Extract ZIP",
    extractSelected = "Extract selected",
    extractAll = "Extract all",
    selectAll = "Select all",
    deselectAll = "Deselect",
    selectedCount = { "$it selected" },
    itemsCount = { "$it items" },
    addFavorite = "Add to favorites",
    removeFavorite = "Remove favorite",
    refresh = "Rescan",
    back = "Back",
    emptyFolderTitle = "This folder is empty",
    emptyFolderDesc = "There are no files or subfolders in this path.",
    scanNow = "Scan storage",
    scanning = "Scanning storage…",
    indexedFiles = { "$it files indexed" },
    loading = "Loading…",
    error = "Error",
    success = "Done",
    permTitle = "Storage Access",
    permDesc = "Grant file access to browse folders, move/copy files, manage ZIP archives, and organize storage completely offline. Nothing ever leaves your device.",
    permAllFilesBtn = "Grant All Files Access",
    permMediaBtn = "Allow Media Access (Photos/Video/Audio)",
    permGranted = "Granted",
    permNotGranted = "Not granted",
    permFullAccess = "Full storage access is active",
    permMediaOnly = "Media-only access is active",
    permNoAccess = "No storage permission granted yet",
    pickFolderSaf = "Pick Folder (SAF)",
    safAddedFolders = "Added SAF Folders",
    searchHint = "Search file name, extension, or folder…",
    storageStatus = "Storage Status",
    internalStorage = "Internal Storage",
    sdCard = "SD Card",
    usedOf = { used, total -> "$used of $total" },
    freeSpace = { free -> "Free: $free" },
    quickCategories = "Quick Categories",
    seeAll = "See all",
    recentFiles = "Recent Files",
    favoriteFolders = "Favorite Folders",
    noRecentFiles = "No recently opened files yet.",
    noFavorites = "No favorite folders or files yet.",
    organizerShortcuts = "Organizer Tools",
    quickFolders = "Quick Folders",
    newFolder = "New folder",
    newFolderHint = "Enter folder name",
    renameHint = "New name",
    showHidden = "Show hidden files",
    listView = "List view",
    gridView = "Grid view",
    sortBy = "Sort by",
    sortAsc = "Ascending",
    sortDesc = "Descending",
    folderTree = "Path & Folder Tree",
    rootStorage = "Storage",
    copyToHere = "Copy here",
    moveToHere = "Move here",
    clipboardLabel = { count, isCut ->
        val action = if (isCut) "move" else "copy"
        "$count item(s) ready to $action"
    },
    deleteConfirmTitle = "Confirm Delete",
    deleteConfirmTrash = { count -> "Move $count selected item(s) to the internal Recycle Bin? You can restore them later." },
    deleteConfirmPerm = { count -> "Permanently delete $count selected item(s)? This cannot be undone." },
    zipNameHint = "Archive name (without .zip)",
    pickDestination = "Pick destination folder",
    catImages = "Images",
    catVideos = "Videos",
    catAudio = "Audio & Music",
    catDocuments = "Documents",
    catPdf = "PDF Files",
    catArchives = "Archives",
    catApks = "Android APKs",
    catDownloads = "Downloads",
    catLarge = "Large Files",
    catRecent = "Recent Files",
    catFavorites = "Favorites",
    catOther = "Other Files",
    searchTitle = "Advanced Offline Search",
    searchHistory = "Search History",
    clearHistory = "Clear history",
    filterExtension = "Extension (e.g. pdf, jpg)",
    filterDate = "Date range",
    filterSize = "Size range",
    filterType = "File type",
    includeFolders = "Match folder names",
    allTypes = "All",
    noSearchResults = "No files or folders match your search.",
    resultsCount = { "$it results" },
    dateAny = "Any time",
    dateToday = "Today",
    dateWeek = "Last 7 days",
    dateMonth = "Last 30 days",
    dateOlder3m = "Older than 90 days",
    sizeAny = "Any size",
    sizeSmall = "Under 1 MB",
    sizeMedium = "1 – 10 MB",
    sizeLarge = "10 – 100 MB",
    sizeHuge = "Over 100 MB",
    sortName = "Name",
    sortDate = "Date",
    sortSize = "Size",
    sortType = "Type / Ext",
    toolsTitle = "Organizer & Storage Tools",
    toolAnalyzer = "Storage Analyzer",
    toolAnalyzerDesc = "Visual breakdown with direct jump to each category",
    toolDuplicates = "Duplicate Finder",
    toolDuplicatesDesc = "Compare file size and SHA-256 hash to reclaim space",
    toolLargeFiles = "Large Files",
    toolLargeFilesDesc = "Files larger than 25 MB",
    toolLargeFolders = "Large Folders",
    toolLargeFoldersDesc = "Biggest folders ranked by total space",
    toolUnorganized = "Unorganized Files",
    toolUnorganizedDesc = "Loose files sitting in root or Downloads",
    toolOldFiles = "Old Files",
    toolOldFilesDesc = "Files untouched for more than 90 days",
    toolSuggestions = "Smart Sort Suggestions",
    toolSuggestionsDesc = "Batch organize loose files into category folders",
    toolRecycleBin = "Recycle Bin",
    toolRecycleBinDesc = "Restore or permanently delete trashed items",
    toolZipManager = "ZIP Archive Manager",
    toolZipManagerDesc = "Inspect, selectively extract, and create ZIP files",
    totalCapacity = "Total",
    usedSpaceLabel = "Used",
    freeSpaceLabel = "Free",
    tapCategoryHint = "Tap any category to browse its files.",
    wastedSpace = { "Reclaimable: $it" },
    noDuplicates = "No duplicate files found.",
    noLargeFiles = "No files larger than 25 MB found.",
    noOldFiles = "No files older than 90 days found.",
    noUnorganized = "Everything looks neatly organized.",
    organizeNow = "Organize batch",
    moveSelectedToFolder = "Move to suggested folder",
    deleteDuplicatesKeepOldest = "Remove extras (keep oldest)",
    trashEmpty = "Recycle Bin is empty.",
    emptyTrash = "Empty Recycle Bin",
    emptyTrashConfirm = "Permanently delete all items in the Recycle Bin?",
    restoreSuccess = "File restored successfully",
    zipArchivesOnDevice = "ZIP archives on device",
    noZipFiles = "No ZIP archives found.",
    pickFilesToZip = "Select files in the Folders tab and tap Create ZIP to compress them.",
    previewTitle = "File Preview",
    previewUnsupported = "Built-in preview isn't available for this format. Open it with an installed app.",
    previewPage = { cur, total -> "Page $cur of $total" },
    apkAppName = "App name",
    apkPackage = "Package",
    apkVersion = "Version",
    apkSize = "File size",
    apkSdk = "SDK (min / target)",
    zipContents = "Archive contents",
    zipEntriesCount = { "$it entries" },
    detailName = "Name",
    detailPath = "Full path",
    detailSize = "Exact size",
    detailModified = "Last modified",
    detailMime = "MIME Type",
    detailExtension = "Extension",
    detailType = "Type",
    detailFolder = "Folder",
    detailFile = "File",
    opCopy = "Copying…",
    opMove = "Moving…",
    opDelete = "Deleting…",
    opTrash = "Moving to Recycle Bin…",
    opRestore = "Restoring…",
    opZipCreate = "Creating ZIP…",
    opZipExtract = "Extracting ZIP…",
    operationDone = "Operation completed",
    settingsTitle = "Settings & Customization",
    sectionAppearance = "Appearance & Language",
    sectionFiles = "File Handling",
    sectionStoragePerm = "Storage & Permissions",
    sectionDataPrivacy = "Data & Privacy",
    languageLabel = "App language",
    themeLabel = "Theme",
    themeSystem = "System default",
    themeLight = "Light",
    themeDark = "Dark",
    defaultViewLabel = "Default view mode",
    defaultSortLabel = "Default sort order",
    hiddenFilesLabel = "Show hidden files",
    hiddenFilesDesc = "Display files and folders starting with a dot (.)",
    managePermissionsLabel = "Manage storage permissions",
    useRecycleBinLabel = "Safe Recycle Bin",
    useRecycleBinDesc = "Move deleted items to internal trash instead of deleting immediately",
    clearCacheLabel = "Clear temporary cache",
    clearCacheDesc = "Delete temp files and local file index cache",
    clearSearchHistoryLabel = "Clear search history",
    resetSettingsLabel = "Reset settings",
    resetConfirmTitle = "Reset settings",
    resetConfirmDesc = "Restore theme, view mode, and sort preferences to defaults?",
    privacyCardTitle = "100% Offline Privacy",
    privacyCardDesc = "This app has no INTERNET permission. No files, folder names, or usage data ever leave your device. Everything is stored locally with Room.",
    cacheCleared = { "Temporary cache cleared ($it)" },
    settingsResetDone = "Settings restored to defaults",
    searchHistoryCleared = "Search history cleared"
)

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { PersianStrings }
val LocalIsPersian = staticCompositionLocalOf { true }

fun localizeDigits(input: String, isPersian: Boolean): String {
    if (!isPersian) return input
    val map = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    val sb = StringBuilder(input.length)
    for (ch in input) {
        if (ch in '0'..'9') sb.append(map[ch - '0']) else sb.append(ch)
    }
    return sb.toString()
}

fun formatFileSize(bytes: Long, isPersian: Boolean): String {
    if (bytes <= 0L) return if (isPersian) "۰ بایت" else "0 B"
    val unitsEn = arrayOf("B", "KB", "MB", "GB", "TB")
    val unitsFa = arrayOf("بایت", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var idx = 0
    while (value >= 1024.0 && idx < unitsEn.lastIndex) {
        value /= 1024.0
        idx++
    }
    val formatted = if (idx == 0) {
        String.format(Locale.US, "%d", bytes)
    } else if (value >= 100) {
        String.format(Locale.US, "%.0f", value)
    } else {
        String.format(Locale.US, "%.1f", value)
    }
    val unit = if (isPersian) unitsFa[idx] else unitsEn[idx]
    return "${localizeDigits(formatted, isPersian)} $unit"
}

fun formatExactBytes(bytes: Long, isPersian: Boolean): String {
    val pretty = formatFileSize(bytes, isPersian)
    val raw = localizeDigits(String.format(Locale.US, "%,d", bytes), isPersian)
    val unit = if (isPersian) "بایت" else "bytes"
    return "$pretty ($raw $unit)"
}

fun formatTimestamp(millis: Long, isPersian: Boolean): String {
    if (millis <= 0L) return "—"
    val sdf = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US)
    return localizeDigits(sdf.format(Date(millis)), isPersian)
}

fun AppStrings.categoryLabel(category: FileCategory): String = when (category) {
    FileCategory.IMAGES -> catImages
    FileCategory.VIDEOS -> catVideos
    FileCategory.AUDIO -> catAudio
    FileCategory.DOCUMENTS -> catDocuments
    FileCategory.PDF -> catPdf
    FileCategory.ARCHIVES -> catArchives
    FileCategory.APKS -> catApks
    FileCategory.DOWNLOADS -> catDownloads
    FileCategory.LARGE -> catLarge
    FileCategory.RECENT -> catRecent
    FileCategory.FAVORITES -> catFavorites
    FileCategory.OTHER -> catOther
}

fun categoryColor(category: FileCategory): Color = when (category) {
    FileCategory.IMAGES -> CatImages
    FileCategory.VIDEOS -> CatVideos
    FileCategory.AUDIO -> CatAudio
    FileCategory.DOCUMENTS -> CatDocuments
    FileCategory.PDF -> CatPdf
    FileCategory.ARCHIVES -> CatArchives
    FileCategory.APKS -> CatApks
    FileCategory.DOWNLOADS -> CatDownloads
    FileCategory.LARGE -> CatLarge
    FileCategory.RECENT -> CatRecent
    FileCategory.FAVORITES -> CatFavorites
    FileCategory.OTHER -> CatOther
}

fun AppStrings.sortLabel(option: SortOption): String = when (option) {
    SortOption.NAME -> sortName
    SortOption.DATE -> sortDate
    SortOption.SIZE -> sortSize
    SortOption.TYPE -> sortType
}

fun AppStrings.dateFilterLabel(filter: DateFilter): String = when (filter) {
    DateFilter.ANY -> dateAny
    DateFilter.TODAY -> dateToday
    DateFilter.WEEK -> dateWeek
    DateFilter.MONTH -> dateMonth
    DateFilter.OLDER_THAN_3_MONTHS -> dateOlder3m
}

fun AppStrings.sizeFilterLabel(filter: SizeFilter): String = when (filter) {
    SizeFilter.ANY -> sizeAny
    SizeFilter.SMALL -> sizeSmall
    SizeFilter.MEDIUM -> sizeMedium
    SizeFilter.LARGE -> sizeLarge
    SizeFilter.HUGE -> sizeHuge
}

fun AppStrings.themeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> themeSystem
    ThemeMode.LIGHT -> themeLight
    ThemeMode.DARK -> themeDark
}

fun AppStrings.operationLabel(op: TransferOperation): String = when (op) {
    TransferOperation.COPY -> opCopy
    TransferOperation.MOVE -> opMove
    TransferOperation.DELETE -> opDelete
    TransferOperation.TRASH -> opTrash
    TransferOperation.RESTORE -> opRestore
    TransferOperation.ZIP_CREATE -> opZipCreate
    TransferOperation.ZIP_EXTRACT -> opZipExtract
}
