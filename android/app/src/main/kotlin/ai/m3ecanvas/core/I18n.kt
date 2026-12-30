package ai.m3ecanvas.core


/** The interface languages the app ships: English and Arabic, the Arabic interface right-to-left. */
enum class Lang(val code: String, val label: String, val rtl: Boolean) {
    En("en", "English", false),
    Ar("ar", "العربية", true);

    companion object {
        fun of(code: String?) = entries.firstOrNull { it.code == code } ?: En
    }
}

/**
 * Every word the interface says. A plain value class rather than resources so the language can
 * be switched inside the app on the spot, and so the same text can be handed to the prompt
 * generator and the canvas without a Context.
 */
class Strings(val lang: Lang) {

    val rtl get() = lang.rtl

    /* ---------- identity ---------- */
    val appName = if (rtl) "بنّاء ستوديو" else "Bannaa Studio"
    val tagline = if (rtl) "ارسم شاشات Material 3 Expressive ثم حوّلها إلى تطبيق" else "Sketch Material 3 Expressive screens, then turn them into an app"
    val welcomeTitle = if (rtl) "كيف تريد أن تبدأ؟" else "How do you want to start?"
    val codeEditor = if (rtl) "محرر الأكواد" else "Code editor"
    val codeEditorBody = if (rtl) "اكتب وعدّل ملفات المشروع نصياً — نفس المستند الذي يراه المصمم." else "Write and edit the project's files as text — the same document the designer sees."
    val visualDesigner = if (rtl) "المصمم المرئي" else "Visual designer"
    val codeScreenHint = if (rtl) "حرّر مستند المشروع كنص ثم طبّقه." else "Edit the project document as text, then apply it."
    val applyCode = if (rtl) "تطبيق التعديلات" else "Apply changes"
    val invalidJson = if (rtl) "صيغة JSON غير صالحة" else "That is not valid JSON"
    val format = if (rtl) "تنسيق" else "Format"
    val welcomeBody = if (rtl) "ثلاثة أبواب إلى المشروع نفسه: محرر أكواد، مصمم مرئي، وإعدادات." else "Three ways into one project: a code editor, a visual designer, and the settings."
    val visualDesignerBody = if (rtl) "اسحب المكوّنات إلى إطارات الهاتف ورتّب الشاشات." else "Drag parts onto phone frames and arrange the screens."
    val settings = if (rtl) "الإعدادات" else "Settings"
    val settingsBody = if (rtl) "اللغة، مفتاح الذكاء الاصطناعي، وبناء الـAPK." else "Language, the AI key, and building an APK."
    val getStarted = if (rtl) "ابدأ" else "Get started"
    val skip = if (rtl) "تخطٍ" else "Skip"

    /* ---------- shared ---------- */
    val projects = if (rtl) "المشاريع" else "Projects"
    val project = if (rtl) "مشروع" else "Project"
    val back = if (rtl) "رجوع" else "Back"
    val close = if (rtl) "إغلاق" else "Close"
    val exit = if (rtl) "خروج" else "Exit"
    val exitHint = if (rtl) "يحفظ المشروع ويعود إلى المشاريع" else "Saves the project and returns to the projects"
    val cancel = if (rtl) "إلغاء" else "Cancel"
    val save = if (rtl) "حفظ" else "Save"
    val now = if (rtl) "الآن" else "now"
    val delete = if (rtl) "حذف" else "Delete"
    val deleteProjectTitle = if (rtl) "حذف المشروع؟" else "Delete this project?"
    val deleteProjectBody = if (rtl) "سيخرج المشروع من المكتبة. تبقى نسخة منه في النسخ الاحتياطية على هذا الجهاز." else "The project leaves the library. A copy stays in the backups on this device."
    val library = if (rtl) "المكتبة" else "Library"
    val restoredFromBackup = if (rtl) "استُعيد المشروع من نسخة احتياطية لأن ملفه تالف." else "The project came back from a backup: its file was unreadable."
    val duplicate = if (rtl) "تكرار" else "Duplicate"
    val rename = if (rtl) "إعادة تسمية" else "Rename"
    val export = if (rtl) "تصدير" else "Export"
    val more = if (rtl) "المزيد" else "More"
    val done = if (rtl) "تم" else "Done"
    val clear = if (rtl) "مسح" else "Clear"
    val up = if (rtl) "أعلى" else "Move up"
    val down = if (rtl) "أسفل" else "Move down"
    val search = if (rtl) "بحث" else "Search"
    val loading = if (rtl) "جارٍ التحضير…" else "Preparing…"
    val files = if (rtl) "الملفات" else "Files"
    val newFile = if (rtl) "ملف جديد" else "New file"
    val filePathHint = if (rtl) "المسار، مثل app/src/main/README.md" else "Path, e.g. app/src/main/README.md"
    val find = if (rtl) "ابحث" else "Find"
    val replace = if (rtl) "استبدل" else "Replace"
    val replaceAllAction = if (rtl) "استبدل الكل" else "Replace all"
    val previous = if (rtl) "السابق" else "Previous"
    val next = if (rtl) "التالي" else "Next"
    val savedState = if (rtl) "محفوظ" else "Saved"
    val unsavedState = if (rtl) "لم يُحفظ بعد" else "Not saved yet"
    val regenerate = if (rtl) "أعد توليد الملفات من التصميم" else "Regenerate files from the design"
    val regenerateBody = if (rtl) "سيُعاد كتابة ملفات المشروع من التصميم. تُحفظ نسخة مما كتبته في ملف zip أولاً." else "The project's files are rewritten from the design. What you wrote is kept in a zip first."
    val shareZip = if (rtl) "شارك المشروع كملف zip" else "Share the project as a zip"
    val noMatches = if (rtl) "لا نتائج" else "No matches"
    val filesReady = if (rtl) "ملفات المشروع على هذا الجهاز" else "The project's files on this device"
    val undo = if (rtl) "تراجع" else "Undo"
    val redo = if (rtl) "إعادة" else "Redo"
    val open = if (rtl) "فتح" else "Open"
    val add = if (rtl) "إضافة" else "Add"
    val edit = if (rtl) "تعديل" else "Edit"
    val copy = if (rtl) "نسخ" else "Copy"
    val copied = if (rtl) "تم النسخ" else "Copied"
    val expand = if (rtl) "توسيع" else "Expand"
    val collapse = if (rtl) "تصغير" else "Collapse"
    val language = if (rtl) "اللغة" else "Language"
    val arabic = "العربية"
    val english = "English"
    val theme = if (rtl) "الثيم" else "Theme"
    val apply = if (rtl) "تطبيق" else "Apply"
    val yes = if (rtl) "نعم" else "Yes"
    val no = if (rtl) "لا" else "No"
    val learnMore = if (rtl) "اعرف المزيد" else "Learn more"
    val github = "GitHub"
    val retry = if (rtl) "إعادة المحاولة" else "Retry"
    val name = if (rtl) "الاسم" else "Name"
    val untitled = if (rtl) "بدون عنوان" else "Untitled"

    /* ---------- projects screen ---------- */
    val searchProjects = if (rtl) "ابحث في المشاريع" else "Search projects"
    val createProject = if (rtl) "إنشاء مشروع" else "Create project"
    val blankProject = if (rtl) "مشروع فارغ" else "Blank project"
    val blankProjectBody = if (rtl) "شاشة واحدة بيضاء" else "One empty screen"
    val newProject = if (rtl) "مشروع جديد" else "New project"
    val untitledProject = if (rtl) "مشروع بدون عنوان" else "Untitled project"
    val screensOne = if (rtl) "شاشة واحدة" else "1 screen"
    fun screensMany(n: Int) = if (rtl) "$n شاشات" else "$n screens"
    val lastOpened = if (rtl) "آخر ما فُتح" else "Last opened"
    val openProjectAction = if (rtl) "فتح" else "Open"
    /* ---------- the create menu, and moving a project in and out ---------- */
    val importProjectOption = if (rtl) "استيراد مشروع" else "Import project"
    val exportProjectOption = if (rtl) "تصدير مشروع" else "Export project"
    val importFromZip = if (rtl) "من ملف مضغوط (ZIP)" else "From a zip file"
    val importFromCode = if (rtl) "بلصق شيفرة المشروع" else "Paste the project code"
    val importFromBnaa = if (rtl) "من حزمة بنّاء (.bnaa)" else "From a Bannaa package (.bnaa)"
    val importFromZipBody = if (rtl) "ملف ZIP صدّرته بنّاء" else "A zip Bannaa exported"
    val importFromCodeBody = if (rtl) "نص الشيفرة كما نسخته" else "The code text you copied"
    val importFromBnaaBody = if (rtl) "يُفتح مباشرة هنا كما حُفظ" else "Opens here exactly as it was saved"
    val exportZip = if (rtl) "ملف مضغوط (ZIP)" else "Zip file"
    val exportZipBody = if (rtl) "المشروع كاملاً بكل شاشاته وملفاته" else "The whole project, every screen and file"
    val exportCode = if (rtl) "شيفرة المشروع" else "Project code"
    val exportCodeBody = if (rtl) "كود نصي تنسخه أو تشاركه" else "Text code you can copy or share"
    val exportBnaa = if (rtl) "حزمة بنّاء (.bnaa)" else "Bannaa package (.bnaa)"
    val exportBnaaBody = if (rtl) "ملف خاص يُفتح في بنّاء ستوديو" else "A Bannaa file that opens in the studio"
    val pasteCodeHint = if (rtl) "الصق شيفرة المشروع هنا" else "Paste the project code here"
    val pickProjectToExport = if (rtl) "اختر مشروعاً لتصديره" else "Choose a project to export"
    val exportReady = if (rtl) "الملف جاهز" else "The file is ready"
    val importFailed = if (rtl) "تعذّرت قراءة الملف: ليس مشروعاً صالحاً" else "That file could not be read as a project"
    val nothingToExport = if (rtl) "لا مشروع لتصديره" else "There is no project to export"
    val noScreensYet = if (rtl) "لا شاشات بعد — أضف شاشة أولاً" else "No screens yet — add one first"
    val storedHere = if (rtl) "محفوظة على هذا الجهاز" else "Stored on this device"
    val projectsEmptyTitle = if (rtl) "لا مشاريع بعد" else "No projects yet"
    val projectsEmptyBody = if (rtl) "أنشئ مشروعاً، أو استورد ملفاً، أو الصق رابطاً." else "Create one, import a file, or paste a link."
    val noProjectMatches = if (rtl) "لا نتائج" else "No matches"
    fun noProjectMatchesBody(q: String) = if (rtl) "لا مشروع باسم «$q»." else "No project matches \u201C$q\u201D."
    val clearSearch = if (rtl) "مسح البحث" else "Clear search"
    val projectDeleted = if (rtl) "تم حذف المشروع" else "Project deleted"
    val projectAdded = if (rtl) "تمت إضافة المشروع" else "Project added"
    val invalidProject = if (rtl) "الملف ليس مشروع Bannaa Studio" else "That file is not an Bannaa Studio project"
    val exportedAll = if (rtl) "تم تصدير المشاريع" else "Projects exported"
    val saveFailed = if (rtl) "تعذّر الحفظ" else "Could not save"
    val copyOf = if (rtl) "نسخة من" else "Copy of"
    val backToEditor = if (rtl) "العودة إلى المصمم" else "Back to the designer"
    val newDesign = if (rtl) "مشروع جديد" else "New project"
    val screenWord = if (rtl) "شاشة" else "screen"

    /* ---------- designer ---------- */
    val parts = if (rtl) "المكونات" else "Parts"
    val layers = if (rtl) "الطبقات" else "Layers"
    val ai = "AI"
    val prompt = if (rtl) "الموجّه" else "Prompt"
    val favorites = if (rtl) "المفضلة" else "Favorites"
    val addFavorite = if (rtl) "أضف إلى المفضلة" else "Add to favorites"
    val removeFavorite = if (rtl) "أزل من المفضلة" else "Remove from favorites"
    val noMatch = if (rtl) "لا مكوّن بهذا الاسم" else "No part by that name"
    val catActions = if (rtl) "الإجراءات" else "Actions"
    val catNavigation = if (rtl) "التنقل" else "Navigation"
    val catContainment = if (rtl) "الحاويات" else "Containment"
    val catInputs = if (rtl) "المدخلات" else "Inputs"
    val catContent = if (rtl) "المحتوى" else "Content"
    val catProgress = if (rtl) "التقدم" else "Progress"
    val selectTool = if (rtl) "مؤشر" else "Pointer"
    val handTool = if (rtl) "يد" else "Hand"
    val addScreen = if (rtl) "إضافة شاشة" else "Add screen"
    val preview = if (rtl) "تشغيل" else "Preview"
    val fit = if (rtl) "الملاءمة" else "Fit"
    val zoomIn = if (rtl) "تكبير" else "Zoom in"
    val zoomOut = if (rtl) "تصغير" else "Zoom out"
    val askAi = if (rtl) "اسأل الذكاء الاصطناعي" else "Ask an AI"
    val tidy = if (rtl) "ترتيب" else "Tidy"
    val undoTidy = if (rtl) "تراجع عن الترتيب" else "Undo tidy"
    val tidied = if (rtl) "تم الترتيب" else "Tidied"
    val placeTop = if (rtl) "من الأعلى" else "Top"
    val placeCenter = if (rtl) "توسيط" else "Center"
    val placeBottom = if (rtl) "من الأسفل" else "Bottom"
    val placeSpread = if (rtl) "توزيع" else "Spread"
    val phone = if (rtl) "هاتف" else "Phone"
    val desktop = if (rtl) "سطح مكتب" else "Desktop"
    val properties = if (rtl) "الخصائص" else "Properties"
    val design = if (rtl) "التصميم" else "Design"
    val trigger = if (rtl) "التشغيل" else "Trigger"
    val items = if (rtl) "العناصر" else "Items"
    val addTab = if (rtl) "إضافة تبويب" else "Add a tab"
    val itemIcon = if (rtl) "الأيقونة" else "Icon"
    val dragToReorder = if (rtl) "اسحب للترتيب" else "Drag to reorder"
    val select = if (rtl) "تحديد" else "Select"
    val textSection = if (rtl) "النص" else "Text"
    val labelField = if (rtl) "النص الأساسي" else "Label"
    val supportingField = if (rtl) "النص الفرعي" else "Supporting text"
    val startIcon = if (rtl) "أيقونة البداية" else "Start icon"
    val endIcon = if (rtl) "أيقونة النهاية" else "End icon"
    val styleSection = if (rtl) "الشكل" else "Style"
    val scrollingSection = if (rtl) "التمرير" else "Scrolling"
    val hideOnScroll = if (rtl) "الإخفاء عند التمرير" else "Hide on scroll"
    val collapseOnScroll = if (rtl) "الطي عند التمرير" else "Collapse on scroll"
    val sizeSection = if (rtl) "المقاس" else "Size"
    val width = if (rtl) "العرض" else "Width"
    val height = if (rtl) "الارتفاع" else "Height"
    val half = if (rtl) "نصف" else "Half"
    val standard = if (rtl) "قياسي" else "Standard"
    val full = if (rtl) "كامل" else "Full"
    val cornerTop = if (rtl) "الزوايا العلوية" else "Top corners"
    val cornerBottom = if (rtl) "الزوايا السفلية" else "Bottom corners"
    val alignSection = if (rtl) "المحاذاة" else "Align"
    val alignPosition = if (rtl) "الموضع" else "Position"
    val alignTopStart = if (rtl) "أعلى البداية" else "Top start"
    val alignTopEnd = if (rtl) "أعلى النهاية" else "Top end"
    val alignStart = if (rtl) "البداية" else "Start"
    val alignEnd = if (rtl) "النهاية" else "End"
    val alignBottomStart = if (rtl) "أسفل البداية" else "Bottom start"
    val alignBottomEnd = if (rtl) "أسفل النهاية" else "Bottom end"
    val alignLeft = if (rtl) "يسار" else "Left"
    val alignCenterH = if (rtl) "وسط" else "Center"
    val alignRight = if (rtl) "يمين" else "Right"
    val alignTop = if (rtl) "أعلى" else "Top"
    val alignCenterV = if (rtl) "وسط" else "Middle"
    val alignBottom = if (rtl) "أسفل" else "Bottom"
    val fillColor = if (rtl) "اللون" else "Fill"
    val value = if (rtl) "القيمة" else "Value"
    val wavy = if (rtl) "متموج" else "Wavy"
    val rail = if (rtl) "الشريط الجانبي" else "Rail"
    val expanded = if (rtl) "موسّع" else "Expanded"
    val modal = if (rtl) "نافذة" else "Modal"
    val layoutSection = if (rtl) "التخطيط" else "Layout"
    val transitionSection = if (rtl) "الانتقال" else "Transition"
    val fontSize = if (rtl) "حجم الخط" else "Font size"

    /** picker layouts are stored by key, so the label is translated but the document stays stable */
    fun layoutOption(key: String): String = when (key) {
        "dial" -> if (rtl) "قرص" else "Dial"
        "input" -> if (rtl) "إدخال" else "Input"
        "inline" -> if (rtl) "مدمج" else "Inline"
        "docked" -> if (rtl) "مثبّت" else "Docked"
        else -> if (rtl) "نافذة" else "Modal"
    }
    val none = if (rtl) "بدون" else "None"
    val on = if (rtl) "مفعّل" else "On"
    val off = if (rtl) "متوقف" else "Off"
    val note = if (rtl) "ملاحظة" else "Note"
    val image = if (rtl) "صورة" else "Image"
    val layersEmpty = if (rtl) "لا طبقات على هذه الشاشة بعد" else "No layers on this screen yet"
    val locked = if (rtl) "مقفل" else "Locked"
    val group = if (rtl) "مجموعة" else "Group"
    val screenName = if (rtl) "اسم الشاشة" else "Screen name"
    val screenNote = if (rtl) "الغرض من الشاشة" else "What this screen is for"
    val duplicateScreen = if (rtl) "تكرار الشاشة" else "Duplicate screen"
    val deleteScreen = if (rtl) "حذف الشاشة" else "Delete screen"
    val askAnAi = if (rtl) "اسأل الذكاء الاصطناعي" else "Ask an AI"
    val aiPlaceholder = if (rtl) "صِف التطبيق أو ما تريد تغييره" else "Describe the app or what to change"
    val aiSend = if (rtl) "إرسال" else "Send"
    val aiStop = if (rtl) "إيقاف" else "Stop"
    val aiThinking = if (rtl) "يفكّر…" else "Thinking…"
    val aiDesigns = if (rtl) "يصمّم…" else "Designing…"
    val aiNewChat = if (rtl) "محادثة جديدة" else "New chat"
    val aiClearChat = if (rtl) "مسح المحادثة" else "Clear chat"
    val aiGreeting = if (rtl) "مرحباً! صِف التطبيق الذي تريده أو اطلب تعديلاً، وسأرسم الشاشات هنا." else "Hi! Describe the app you want, or ask for a change, and I will sketch the screens here."
    val aiApplyDesign = if (rtl) "تطبيق التصميم" else "Apply design"
    val aiDesignReady = if (rtl) "التصميم جاهز" else "A design is ready"
    val aiUndoDesign = if (rtl) "تراجع" else "Undo"

    /* ---------- theme panel ---------- */
    val colors = if (rtl) "الألوان" else "Colors"
    val shape = if (rtl) "الأشكال" else "Shape"
    val typography = if (rtl) "الخطوط" else "Typography"
    val motion = if (rtl) "الحركة" else "Motion"
    val brightness = if (rtl) "السطوع" else "Brightness"
    val light = if (rtl) "فاتح" else "Light"
    val dark = if (rtl) "داكن" else "Dark"
    val bothModes = if (rtl) "الوضعان" else "Both"
    val contrast = if (rtl) "التباين" else "Contrast"
    val contrastStandard = if (rtl) "قياسي" else "Standard"
    val contrastMedium = if (rtl) "متوسط" else "Medium"
    val contrastHigh = if (rtl) "عالي" else "High"
    val palettes = if (rtl) "اللوحات" else "Palettes"
    val customColor = if (rtl) "مخصص" else "Custom"
    val seedColor = if (rtl) "لون البذرة" else "Seed color"
    val useThis = if (rtl) "استخدم هذا" else "Use this"
    val seedHint = if (rtl) "يولّد من لون واحد لوحة كاملة بأدوار Material 3." else "One colour generates a full Material 3 scheme, role by role."
    val fineTune = if (rtl) "ضبط الأدوار" else "Fine tune"
    val dynamicColor = if (rtl) "لون ديناميكي" else "Dynamic color"
    val dynamicOnHint = if (rtl) "على أندرويد 12+ يأخذ التطبيق ألوانه من خلفية المستخدم؛ اللوحة أدناه بديل." else "On Android 12+ the app takes its colours from the user's wallpaper; the palette below is the fallback."
    val dynamicOffHint = if (rtl) "عند التشغيل تستخدم اللوحة المختارة كما هي." else "Turned off, the chosen palette is used exactly as it is."
    val shapeScale = if (rtl) "مقياس الأشكال" else "Shape scale"
    val shapeSquare = if (rtl) "مربع" else "Square"
    val shapeRounded = if (rtl) "دائري" else "Rounded"
    val shapeFull = if (rtl) "كامل الاستدارة" else "Full"
    val shapeHint = if (rtl) "يضبط كل زاوية في التصميم دفعة واحدة." else "Sets every corner in the design at once."
    val fontFamily = if (rtl) "نوع الخط" else "Font family"
    val emphasized = if (rtl) "خطوط مؤكدة" else "Emphasized type"
    val emphasizedHint = if (rtl) "عناوين وأزرار بأوزان M3 Expressive الأثقل." else "Headings and labels take the heavier M3 Expressive weights."
    val motionScheme = if (rtl) "نمط الحركة" else "Motion scheme"
    val motionStandard = if (rtl) "قياسي" else "Standard"
    val motionExpressive = if (rtl) "تعبيري" else "Expressive"
    val motionHint = if (rtl) "الحركة التعبيرية تستخدم نوابض أسرع وأبعد مدى." else "Expressive motion uses faster, longer-travelling springs."
    val tryIt = if (rtl) "جرّبها" else "Try it"

    /* ---------- preview ---------- */
    val previewHint = if (rtl) "المس الأزرار للتنقل بين الشاشات" else "Tap the buttons to move between screens"
    val tapEvent = if (rtl) "عند النقر" else "On tap"
    val longPressEvent = if (rtl) "عند الضغط المطول" else "On long press"
    val eventNavigate = if (rtl) "انتقال إلى صفحة" else "Go to a page"
    val eventBack = if (rtl) "رجوع" else "Go back"
    val eventLink = if (rtl) "فتح رابط" else "Open a link"
    val eventMessage = if (rtl) "رسالة قصيرة" else "Short message"
    val eventDialog = if (rtl) "نافذة حوار" else "Dialog"
    val eventCall = if (rtl) "اتصال" else "Call"
    val eventShare = if (rtl) "مشاركة" else "Share"
    val eventPickImage = if (rtl) "اختيار صورة" else "Pick an image"
    val eventSend = if (rtl) "إرسال" else "Send"
    val eventUrl = if (rtl) "الرابط" else "Link"
    val eventPhone = if (rtl) "رقم الهاتف" else "Phone number"
    val eventMessageText = if (rtl) "نص الرسالة" else "Message text"
    val eventDialogTitle = if (rtl) "عنوان النافذة" else "Dialog title"
    val eventDialogText = if (rtl) "نص النافذة" else "Dialog text"
    val eventTarget = if (rtl) "الصفحة" else "Page"
    val eventNewPage = if (rtl) "صفحة جديدة وربطها" else "New page, linked"
    val eventHint = if (rtl) "كل حدث يعمل هنا وفي التطبيق المبني" else "Every event works here and in the built app"
    val eventNeedsValue = if (rtl) "أكمل الحقل ليعمل الحدث" else "Fill the field so the event can work"
    val eventAdded = if (rtl) "أُنشئت الصفحة ورُبطت" else "The page was created and linked"
    val eventUnset = if (rtl) "بلا حدث" else "No event"
    val eventKind = if (rtl) "نوع الحدث" else "Event type"
    val eventValueNavigate = if (rtl) "اسم الشاشة أو معرّفها" else "Screen name or id"
    val eventValueShare = if (rtl) "نص المشاركة" else "Text to share"
    val eventValueSend = if (rtl) "نص الإرسال" else "Text to send"
    val eventNeedsNoValue = if (rtl) "لا قيمة مطلوبة لهذا الحدث" else "This event needs no value"
    val eventNoScreen = if (rtl) "لا توجد شاشة بهذا الاسم" else "No screen has that name"
    val navBarItems = if (rtl) "عناصر الشريط السفلي" else "Bottom bar items"
    val navTabPage = if (rtl) "صفحة العنصر" else "Item page"
    val messageCopied = if (rtl) "نُسخ" else "Copied"
    val previewClose = if (rtl) "إغلاق" else "Close"

    /* ---------- prompt ---------- */
    val targetAndroid = if (rtl) "هدف أندرويد الأصلي" else "Native Android target"
    val targetWeb = if (rtl) "هدف الويب" else "Web target"
    val copyPrompt = if (rtl) "نسخ الموجّه" else "Copy prompt"
    val promptCopied = if (rtl) "تم نسخ الموجّه" else "Prompt copied"
    val promptIntro = if (rtl) "الموجّه الكامل المولّد من التصميم" else "The full prompt generated from the design"
    val promptOptions = if (rtl) "أسطر إضافية" else "Extra guidance"
    val promptOptionDeliverable = if (rtl) "بدون تحقق، التسليم فقط" else "No verification, deliverable only"
    val promptOptionTests = if (rtl) "كتابة اختبارات" else "Write tests"
    val promptOptionDarkMode = if (rtl) "الوضع الداكن" else "Dark mode"
    val promptOptionLanguages = if (rtl) "العربية والإنجليزية" else "Arabic and English"
    val promptOptionOffline = if (rtl) "العمل دون إنترنت" else "Works offline"

    /* ---------- settings ---------- */
    val provider = if (rtl) "المزوّد" else "Provider"
    val apiKey = if (rtl) "المفتاح (يُخزَّن مشفّراً)" else "API key (stored encrypted)"
    val model = if (rtl) "الموديل" else "Model"
    val baseUrl = if (rtl) "العنوان الأساسي" else "Base URL"
    val getKey = if (rtl) "احصل على مفتاح" else "Get a key"
    val keyStoredEncrypted = if (rtl) "المفتاح محفوظ في مخزن مفاتيح أندرويد، مشفّراً بمفتاح لا يخرج من الجهاز." else "The key is kept in the Android keystore, encrypted with a key that never leaves this device."
    val keyMissing = if (rtl) "أضف مفتاحاً في الإعدادات أولاً." else "Add a key in Settings first."
    val testConnection = if (rtl) "اختبار الاتصال" else "Test connection"
    val connectionOk = if (rtl) "الاتصال يعمل" else "Connection works"
    val connectionFailed = if (rtl) "تعذّر الاتصال" else "Connection failed"
    val appearance = if (rtl) "المظهر" else "Appearance"
    val useSystemLanguage = if (rtl) "لغة النظام" else "System language"

    /* ---------- build ---------- */
    val buildApk = if (rtl) "بناء APK" else "Build APK"
    val buildTitle = if (rtl) "بناء داخل الجهاز" else "Build on this device"
    val buildSubtitle = if (rtl) "يُجمَّع APK ويُوقَّع على الجهاز: بلا مترجم، بلا aapt2، بلا إنترنت. ويُكتب مشروع Android Studio أولاً دائماً." else "The APK is assembled and signed on the device: no compiler, no aapt2, no internet. An Android Studio project is always written first."
    val buildVariant = if (rtl) "النوع" else "Variant"
    val debug = if (rtl) "تصحيح" else "Debug"
    val release = if (rtl) "إصدار" else "Release"
    val startBuild = if (rtl) "ابدأ البناء" else "Start build"
    val building = if (rtl) "جارٍ البناء…" else "Building…"
    val buildLog = if (rtl) "السجل" else "Log"
    val buildProgress = if (rtl) "التقدم" else "Progress"
    val cancelBuild = if (rtl) "إلغاء البناء" else "Cancel build"
    val buildDone = if (rtl) "تم بناء APK" else "APK built"
    val buildFailed = if (rtl) "فشل البناء" else "Build failed"
    val buildCancelled = if (rtl) "أُلغي البناء" else "Build cancelled"
    val install = if (rtl) "تثبيت" else "Install"
    val installPreparing = if (rtl) "يُجهَّز ملف التثبيت…" else "Preparing the installer…"
    val installPermissionTitle = if (rtl) "السماح بتثبيت التطبيقات" else "Allow installing apps"
    val installPermissionBody =
        if (rtl) "أندرويد يحتاج إلى إذن واحد لهذا التطبيق. سيُفتح إعداد واحد، ثم يكمل التثبيت تلقائيًا عند الرجوع."
        else "Android needs one permission for this app. A single settings screen opens; the install carries on by itself when you come back."
    val installAskingUser = if (rtl) "نافذة التثبيت مفتوحة فوق الشاشة" else "The system install dialog is open"
    val installCopying = if (rtl) "يُنسخ الـAPK إلى المُثبِّت" else "Copying the APK to the installer"
    val installDone = if (rtl) "تم التثبيت" else "Installed"
    val installFailed = if (rtl) "لم يكتمل التثبيت" else "The install did not finish"
    val installRetry = if (rtl) "إعادة المحاولة" else "Try again"
    val shareSources = if (rtl) "مشاركة المشروع المولّد" else "Share the generated project"
    val clearCanvasLabel = if (rtl) "مسح اللوحة" else "Clear canvas"
    val share = if (rtl) "مشاركة" else "Share"
    val signedWithDebugKey = if (rtl) "موقّع بمفتاح التصحيح المحلي" else "Signed with the local debug key"
    val buildSteps = if (rtl) "الخطوات" else "Steps"
    val apkOutput = if (rtl) "ملف APK" else "APK file"


    /* ---------- build details ---------- */
    val buildSettings = if (rtl) "إعدادات التطبيق" else "App settings"
    val create = if (rtl) "إنشاء" else "Create"
    val kindApk = if (rtl) "APK" else "APK"
    val kindProject = if (rtl) "مشروع Studio" else "Studio project"
    val kindBundle = if (rtl) "AAB" else "AAB"
    val packageName = if (rtl) "اسم الحزمة" else "Package name"
    val versionName = if (rtl) "اسم الإصدار" else "Version name"
    val versionCode = if (rtl) "رقم الإصدار" else "Version code"
    val orientation = if (rtl) "الاتجاه" else "Orientation"
    val orientationAuto = if (rtl) "تلقائي" else "Auto"
    val orientationPortrait = if (rtl) "عمودي" else "Portrait"
    val orientationLandscape = if (rtl) "أفقي" else "Landscape"
    val iconMark = if (rtl) "الأيقونة" else "Icon"
    val markGearLayers = if (rtl) "دائرة مسننة" else "Gear"
    val markLayers = if (rtl) "طبقات" else "Layers"
    val markCircle = if (rtl) "دائرة" else "Circle"
    val signingKey = if (rtl) "مفتاح التوقيع" else "Signing key"
    val noKeyDebugHint = if (rtl) "بلا مفتاح: يُوقَّع بمفتاح التصحيح المحلي." else "No key chosen: signed with the local debug key."
    val createKey = if (rtl) "إنشاء مفتاح" else "Create key"
    val keyAlias = if (rtl) "اسم المفتاح" else "Key alias"
    val protectTitle = if (rtl) "حماية الحزمة" else "Package protection"
    val protectToggle = if (rtl) "تشفير الموارد وحماية التلاعب" else "Encrypt the resources and refuse tampering"
    val protectStrength = if (rtl) {
        "أقصى قوة: AES‑256‑GCM للمحتوى، HKDF‑SHA256 للمفتاح، وبصمة SHA‑256 لكل ملف داخل الحزمة."
    } else {
        "Strongest available: AES‑256‑GCM over the content, HKDF‑SHA256 for the key, a SHA‑256 digest of every file in the package."
    }
    val protectLimit = if (rtl) {
        "الأكواد تبقى قابلة للقراءة لأن أندرويد لا يشغّل إلا dex مقروءاً؛ لذلك تُحمى ببصمة تُكشف أي تعديل، لا تُخفى."
    } else {
        "The code stays readable because Android only runs a readable dex; it is protected by a digest that exposes any change, not by hiding it."
    }
    val keySource = if (rtl) "مصدر المفتاح" else "Key source"
    val keySignature = if (rtl) "مرتبط بالتوقيع" else "Bound to the signature"
    val keyEmbedded = if (rtl) "مفتاح مضمّن" else "Embedded key"
    val onTamper = if (rtl) "عند التلاعب" else "On tampering"
    val tamperLog = if (rtl) "التسجيل فقط" else "Log only"
    val tamperSilent = if (rtl) "الخروج الصامت" else "Silent exit"
    val tamperCrash = if (rtl) "الانهيار العشوائي" else "Random crash"
    val keyPassword = if (rtl) "كلمة المرور" else "Key password"
    val keyCreated = if (rtl) "أُنشئ المفتاح" else "Key created"
    val keyFailed = if (rtl) "تعذّر إنشاء المفتاح" else "The key could not be created"
    val capabilities = if (rtl) "ما يستطيع هذا الجهاز بناءه" else "What this device can build"
    val capApk = if (rtl) "APK كامل، موقّع، يُثبَّت من هنا" else "A complete APK, signed, installable from here"
    val capCheck = if (rtl) "يُقرأ الـAPK بعد بنائه: البيان والجدول والتصميم والتوقيع" else "The APK is read back: manifest, table, design, signature"
    val capProject = if (rtl) "مشروع Gradle كامل يُفتح في Android Studio" else "A complete Gradle project for Android Studio"
    val capBundle = if (rtl) "AAB يحتاج bundletool على JVM؛ المشروع المصدَّر يبنيه" else "An AAB needs bundletool on a JVM; the exported project builds it"
    val copyLog = if (rtl) "نسخ السجل" else "Copy log"
    val artifact = if (rtl) "الملف" else "File"
    val signedWithKey = if (rtl) "موقّع بالمفتاح" else "Signed with the key"
    val packageInvalid = if (rtl) "اسم الحزمة غير صالح: كلمات صغيرة تفصلها نقاط، مثل com.example.app" else "That package name is not valid: lower case words separated by dots, like com.example.app"

    /* ---------- editor messages ---------- */
    val needsScreen = if (rtl) "أضف شاشة أولاً" else "Add a screen first"
    val partAdded = if (rtl) "تمت إضافة المكوّن" else "Part added"
    val screenAdded = if (rtl) "تمت إضافة شاشة" else "Screen added"
    val nothingToUndo = if (rtl) "لا شيء للتراجع عنه" else "Nothing to undo"
    val designEmpty = if (rtl) "التصميم فارغ" else "The design is empty"
    val tapToAdd = if (rtl) "المس مكوّناً لإضافته إلى الشاشة المحددة" else "Tap a part to add it to the selected screen"

    /* ---------- defaults inside parts ---------- */
    val navTabs: List<NavTab> = if (rtl) {
        listOf(NavTab("home", "الرئيسية"), NavTab("search", "بحث"), NavTab("favorite", "المحفوظة"), NavTab("settings", "الإعدادات"))
    } else {
        listOf(NavTab("home", "Home"), NavTab("search", "Search"), NavTab("favorite", "Saved"), NavTab("settings", "Settings"))
    }
    val tabLabels: List<String> = if (rtl) listOf("لك", "تتابع", "رائج", "جديد", "محفوظ") else listOf("For you", "Following", "Trending", "New", "Saved")
    val selectOptions: List<String> = if (rtl) listOf("خيار 1", "خيار 2", "خيار 3") else listOf("Option 1", "Option 2", "Option 3")
    val fabMenuTabs: List<NavTab> = if (rtl) {
        listOf(NavTab("edit", "ملاحظة"), NavTab("photo_camera", "صورة"), NavTab("mic", "صوت"), NavTab("attach_file", "ملف"), NavTab("event", "موعد"))
    } else {
        listOf(NavTab("edit", "Note"), NavTab("photo_camera", "Photo"), NavTab("mic", "Audio"), NavTab("attach_file", "File"), NavTab("event", "Event"))
    }
    val splitMenuTabs: List<NavTab> = if (rtl) {
        listOf(NavTab("schedule_send", "جدولة الإرسال"), NavTab("save", "حفظ مسودة"), NavTab("share", "مشاركة"))
    } else {
        listOf(NavTab("schedule_send", "Schedule send"), NavTab("save", "Save draft"), NavTab("share", "Share"))
    }

    fun categoryLabel(c: Category): String = when (c) {
        Category.Actions -> catActions
        Category.Navigation -> catNavigation
        Category.Containment -> catContainment
        Category.Inputs -> catInputs
        Category.Content -> catContent
        Category.Progress -> catProgress
    }

    fun kindLabel(k: Kind): String? = kindLabels[k]

    fun kindSupporting(k: Kind): String? = kindSupportings[k]

    fun variantLabel(v: Variant): String = when (v) {
        Variant.Filled -> if (rtl) "ممتلئ" else "Filled"
        Variant.Tonal -> if (rtl) "نغمي" else "Tonal"
        Variant.Elevated -> if (rtl) "مرتفع" else "Elevated"
        Variant.Outlined -> if (rtl) "محدّد" else "Outlined"
        Variant.Text -> if (rtl) "نصي" else "Text"
    }

    fun transitionLabel(t: Transition): String = when (t) {
        Transition.Slide -> if (rtl) "انزلاق من اليمين" else "Slide from the right"
        Transition.SlideLeft -> if (rtl) "انزلاق من اليسار" else "Slide from the left"
        Transition.SlideUp -> if (rtl) "انزلاق من الأسفل" else "Slide up"
        Transition.SlideDown -> if (rtl) "انزلاق من الأعلى" else "Slide down"
        Transition.Fade -> if (rtl) "تلاشٍ" else "Fade"
        Transition.Expand -> if (rtl) "توسّع" else "Expand"
        Transition.None -> if (rtl) "بدون حركة" else "No animation"
    }

    private val kindLabels: Map<Kind, String>
        get() = if (rtl) mapOf(
            Kind.Box to "صندوق", Kind.BottomSheet to "ورقة سفلية", Kind.Button to "زر", Kind.IconButton to "زر أيقونة",
            Kind.Fab to "زر عائم", Kind.ExtendedFab to "زر عائم ممتد", Kind.Chip to "شريحة", Kind.TopAppBar to "شريط علوي",
            Kind.BottomNav to "شريط تنقل", Kind.NavRail to "شريط جانبي", Kind.SearchBar to "شريط بحث", Kind.Card to "بطاقة",
            Kind.ListItem to "عنصر قائمة", Kind.Dialog to "حوار", Kind.Snackbar to "شريط تنبيه", Kind.TextField to "حقل نص",
            Kind.Select to "قائمة منسدلة", Kind.Switch to "مفتاح", Kind.Checkbox to "مربع اختيار", Kind.Slider to "منزلق",
            Kind.Text to "نص", Kind.Image to "صورة", Kind.Camera to "كاميرا", Kind.Map to "خريطة", Kind.Divider to "فاصل",
            Kind.LoadingIndicator to "مؤشر تحميل", Kind.LinearProgress to "تقدم", Kind.CircularProgress to "تقدم دائري",
            Kind.SplitButton to "زر منقسم", Kind.FabMenu to "قائمة الزر العائم", Kind.Toolbar to "شريط أدوات", Kind.Tabs to "تبويبات",
            Kind.Radio to "زر اختيار", Kind.Carousel to "عرض شرائح", Kind.DatePicker to "منتقي التاريخ", Kind.TimePicker to "منتقي الوقت",
        ) else mapOf(
            Kind.Box to "Box", Kind.BottomSheet to "Bottom Sheet", Kind.Button to "Button", Kind.IconButton to "Icon Button",
            Kind.Fab to "FAB", Kind.ExtendedFab to "Extended FAB", Kind.Chip to "Chip", Kind.TopAppBar to "Top App Bar",
            Kind.BottomNav to "Navigation Bar", Kind.NavRail to "Navigation Rail", Kind.SearchBar to "Search Bar", Kind.Card to "Card",
            Kind.ListItem to "List Item", Kind.Dialog to "Dialog", Kind.Snackbar to "Snackbar", Kind.TextField to "Text Field",
            Kind.Select to "Dropdown", Kind.Switch to "Switch", Kind.Checkbox to "Checkbox", Kind.Slider to "Slider",
            Kind.Text to "Text", Kind.Image to "Image", Kind.Camera to "Camera", Kind.Map to "Map", Kind.Divider to "Divider",
            Kind.LoadingIndicator to "Loading", Kind.LinearProgress to "Progress", Kind.CircularProgress to "Progress",
            Kind.SplitButton to "Split Button", Kind.FabMenu to "FAB Menu", Kind.Toolbar to "Toolbar", Kind.Tabs to "Tabs",
            Kind.Radio to "Radio Button", Kind.Carousel to "Carousel", Kind.DatePicker to "Date Picker", Kind.TimePicker to "Time Picker",
        )

    private val kindSupportings: Map<Kind, String>
        get() = if (rtl) mapOf(
            Kind.Card to "نص فرعي يشرح البطاقة.",
            Kind.ListItem to "نص فرعي",
            Kind.Dialog to "هل تريد تنفيذ هذا الإجراء؟",
            Kind.Snackbar to "تراجع",
            Kind.TextField to "",
            Kind.Select to "",
        ) else mapOf(
            Kind.Card to "Supporting text goes here.",
            Kind.ListItem to "Subtext",
            Kind.Dialog to "Do you want to do this?",
            Kind.Snackbar to "Undo",
            Kind.TextField to "",
            Kind.Select to "",
        )

    /* ---------- prompt generators' words ---------- */
    fun quote(s: String) = if (rtl) "\u201C$s\u201D" else "\"$s\""

    /* ---------- settings, as cards ---------- */
    val languageBody = if (rtl) "لغة الواجهة كلها، تُطبَّق فوراً." else "The language of the whole interface, applied at once."
    val chooseLanguage = if (rtl) "اختر اللغة" else "Choose a language"
    val searchLanguages = if (rtl) "ابحث في اللغات" else "Search languages"
    val appearanceBody = if (rtl) "اللوحة والوضع الفاتح أو الداكن، واللون الديناميكي من خلفية الجهاز." else "The palette, light or dark, and the dynamic colour the device takes from its wallpaper."
    val followSystemLabel = if (rtl) "AT اتبع النظام" else "Follow the system"
    val aiSectionBody = if (rtl) "مفتاحك، ونقطتك، ونموذجك — ولكل مزوّد إعداداته المحفوظة." else "Your key, your endpoint, your model — each provider keeps its own."
    val mcpSectionBody = if (rtl) "خوادم أدوات يتصل بها المساعد، فتقرأ وتكتب ما تسمح به أنت." else "Tool servers the assistant can reach, reading and writing only what you allow."
    val developerTitle = if (rtl) "المطوّر: الدعم والتواصل" else "Developer: support and contact"
    val developerName = if (rtl) "مصطفى أبو محمد" else "Mustafa Abu Muhammad"
    val developerBody = if (rtl) "أسئلة، عطل، أو فكرة: من هنا." else "A question, a bug, or an idea: from here."
    val contactEmail = if (rtl) "البريد" else "Email"
    val contactUpdates = if (rtl) "قناة التحديثات Source Forging" else "Source Forging updates"
    val contactChannel = if (rtl) "قناة تيليجرام" else "Telegram channel"
    val contactGroup = if (rtl) "مجموعة الدعم" else "Support group"
    val contactFacebook = if (rtl) "فيسبوك" else "Facebook"
    val contactShamCash = if (rtl) "شام كاش" else "Sham Cash"
    val copyAction = if (rtl) "نسخ" else "Copy"
    val openAction = if (rtl) "فتح" else "Open"

    /* ---------- the providers ---------- */
    val searchProviders = if (rtl) "ابحث في المزوّدين" else "Search providers"
    val providerConnected = if (rtl) "متصل" else "Connected"
    val providerNotSet = if (rtl) "غير مُعد" else "Not set up"
    val providerErrorState = if (rtl) "خطأ" else "Error"
    val endpointLabel = if (rtl) "نقطة النهاية" else "Endpoint"
    val showKey = if (rtl) "إظهار المفتاح" else "Show the key"
    val hideKey = if (rtl) "إخفاء المفتاح" else "Hide the key"
    val pasteKey = if (rtl) "لصق" else "Paste"
    val resetEndpoint = if (rtl) "الرابط الافتراضي" else "Default endpoint"
    val advancedSettings = if (rtl) "إعدادات متقدمة" else "Advanced"
    val temperatureLabel = if (rtl) "الحرارة" else "Temperature"
    val maxTokensLabel = if (rtl) "أقصى طول" else "Max tokens"
    val timeoutLabel = if (rtl) "المهلة (ثانية)" else "Timeout (seconds)"
    val streamingLabel = if (rtl) "البث المباشر" else "Stream the answer"
    val streamingBody = if (rtl) "تظهر الكلمات وهي تُكتب بدل انتظار النهاية." else "Words appear as they are written instead of waiting for the end."
    val systemPromptLabel = if (rtl) "تعليمات النظام" else "System instructions"
    val modelsTitle = if (rtl) "النماذج" else "Models"
    val fetchModels = if (rtl) "جلب النماذج" else "Fetch models"
    val searchModels = if (rtl) "ابحث في النماذج" else "Search models"
    val manualModel = if (rtl) "أدخل اسم النموذج يدوياً" else "Type a model name"
    val noModels = if (rtl) "لم يُرجع المزوّد أي نموذج" else "The provider returned no model"
    val contextLabel = if (rtl) "السياق" else "Context"
    val imagesLabel = if (rtl) "صور" else "Images"
    val toolsCapLabel = if (rtl) "أدوات" else "Tools"
    val favoriteModels = if (rtl) "المفضلة" else "Favourites"
    val latencyLabel = if (rtl) "زمن الاستجابة" else "Latency"
    fun millisText(ms: Long) = if (rtl) "$ms مللي ثانية" else "$ms ms"
    val keyNotNeeded = if (rtl) "هذا المزوّد لا يحتاج مفتاحاً" else "This provider needs no key"
    val modelsNeedsEndpoint = if (rtl) "أدخل نقطة النهاية أولاً" else "Add the endpoint first"

    /* ---------- MCP ---------- */
    val mcpTitle = if (rtl) "خوادم MCP" else "MCP servers"
    val noServersYet = if (rtl) "لا خوادم بعد. أضف خادماً ليعمل المساعد بأدواته." else "No servers yet. Add one so the assistant can use its tools."
    val addServer = if (rtl) "إضافة خادم" else "Add a server"
    val editServer = if (rtl) "تعديل الخادم" else "Edit the server"
    val serverName = if (rtl) "الاسم" else "Name"
    val serverUrl = if (rtl) "العنوان" else "URL"
    val transportLabel = if (rtl) "النقل" else "Transport"
    val transportHttp = if (rtl) "Streamable HTTP" else "Streamable HTTP"
    val transportSse = if (rtl) "SSE (خوادم قديمة)" else "SSE (older servers)"
    val authLabel = if (rtl) "المصادقة" else "Authentication"
    val authNone = if (rtl) "بلا" else "None"
    val authBearer = if (rtl) "Bearer" else "Bearer"
    val authHeaders = if (rtl) "ترويسات مخصصة" else "Custom headers"
    val authOauth = if (rtl) "OAuth 2.1 (رمز)" else "OAuth 2.1"
    val headersLabel = if (rtl) "الترويسات" else "Headers"
    val headerName = if (rtl) "الاسم" else "Name"
    val headerValue = if (rtl) "القيمة" else "Value"
    val addHeader = if (rtl) "إضافة ترويسة" else "Add a header"
    val oauthTokenUrl = if (rtl) "رابط الرمز" else "Token URL"
    val oauthClientId = if (rtl) "معرّف العميل" else "Client ID"
    val oauthClientSecret = if (rtl) "سرّ العميل" else "Client secret"
    val oauthScope = if (rtl) "النطاق" else "Scope"
    val oauthGetToken = if (rtl) "جلب رمز" else "Get a token"
    val connectNow = if (rtl) "اتصال" else "Connect"
    val disconnectNow = if (rtl) "قطع" else "Disconnect"
    val statusOffline = if (rtl) "غير متصل" else "Offline"
    val statusConnecting = if (rtl) "يتصل…" else "Connecting…"
    val statusReady = if (rtl) "جاهز" else "Ready"
    val statusFailed = if (rtl) "فشل" else "Failed"
    val toolsLabel = if (rtl) "الأدوات" else "Tools"
    val resourcesLabel = if (rtl) "الموارد" else "Resources"
    val promptsLabel = if (rtl) "القوالب" else "Prompts"
    val approveTool = if (rtl) "سماح" else "Allow"
    val denyTool = if (rtl) "منع" else "Deny"
    val alwaysAllow = if (rtl) "اسمح دائماً بهذه الأداة" else "Always allow this tool"
    val mcpLog = if (rtl) "السجل" else "Log"
    val clearLog = if (rtl) "مسح السجل" else "Clear the log"
    val noMcpLog = if (rtl) "لا استدعاءات بعد" else "No calls yet"
    val serverSaved = if (rtl) "حُفظ الخادم" else "Server saved"
    val serverDeleted = if (rtl) "حُذف الخادم" else "Server deleted"
    val needsApproval = if (rtl) "ينتظر موافقتك" else "Waiting for your approval"
    val toolRan = if (rtl) "نُفّذت الأداة" else "Tool ran"
    val toolFailed = if (rtl) "فشلت الأداة" else "The tool failed"
    val readResource = if (rtl) "قراءة" else "Read"
    val usePrompt = if (rtl) "استخدام" else "Use"
    val enabledLabel = if (rtl) "مفعّل" else "Enabled"
    val mcpToolsHint = if (rtl) "تُرسل الأدوات المسموح بها إلى المساعد مع كل رسالة." else "Allowed tools travel with every message to the assistant."

    val promptScreenWord = if (rtl) "شاشة" else "screen"
    val promptSections = if (rtl) PromptWordsAr else PromptWordsEn
}

/** the headings and skeleton sentences of the generated prompt */
data class PromptWords(
    val colorHeading: String,
    val themeHeading: String,
    val layoutHeading: String,
    val behaviorHeading: String,
    val styleHeading: String,
    val generalHeading: String,
    val empty: String,
    val styleIntro: String,
    val loose: String,
    val placementTop: String,
    val placementCenter: String,
    val placementBottom: String,
    val placementSpread: String,
)

val PromptWordsEn = PromptWords(
    colorHeading = "## Colours",
    themeHeading = "## Shape, type and motion",
    layoutHeading = "## Screen structure",
    behaviorHeading = "## Behavior and navigation",
    styleHeading = "## Component notes",
    generalHeading = "## General guidance",
    empty = "No parts have been placed on the screens yet.",
    styleIntro = "Reference notes for the components used. The numbers are M3 Expressive defaults; use the standard components' own behavior and adjust to the content.",
    loose = "Parts that sit off the screens (shared pieces or references):",
    placementTop = "The body is stacked from the top of the content area.",
    placementCenter = "The body is centered vertically in the content area.",
    placementBottom = "The body is pinned to the bottom of the content area, above the navigation bar.",
    placementSpread = "The body rows are spread evenly through the content area.",
)

val PromptWordsAr = PromptWords(
    colorHeading = "## الألوان",
    themeHeading = "## الأشكال والخطوط والحركة",
    layoutHeading = "## بنية الشاشات",
    behaviorHeading = "## السلوك والتنقل",
    styleHeading = "## ملاحظات المكوّنات",
    generalHeading = "## إرشادات عامة",
    empty = "لم تُوضع أي مكوّنات على الشاشات بعد.",
    styleIntro = "مراجع للمكوّنات المستخدمة. الأرقام هي قيم Material 3 Expressive الافتراضية؛ استخدم سلوك المكوّنات القياسية وعدّل بما يناسب المحتوى.",
    loose = "مكوّنات خارج الشاشات (أجزاء مشتركة أو مراجع):",
    placementTop = "المحتوى يُرصف من أعلى منطقة المحتوى.",
    placementCenter = "المحتوى يتوسّط منطقة المحتوى عمودياً.",
    placementBottom = "المحتوى يلتصق بأسفل منطقة المحتوى فوق شريط التنقل.",
    placementSpread = "صفوف المحتوى تُوزّع بالتساوي في منطقة المحتوى.",
)

/** the strings a language is read by, built once */
fun stringsOf(lang: Lang): Strings = Strings(lang)
