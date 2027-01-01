package ai.m3ecanvas.core


/** The interface languages the app ships: English, Arabic (right-to-left), Russian, Hindi, Japanese, Korean and Simplified Chinese. */
enum class Lang(val code: String, val label: String, val rtl: Boolean) {
    En("en", "English", false),
    Ar("ar", "العربية", true),
    Ru("ru", "Русский", false),
    Hi("hi", "हिन्दी", false),
    Ja("ja", "日本語", false),
    Ko("ko", "한국어", false),
    Zh("zh-CN", "简体中文", false);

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

    /**
     * The same word in the five shipped languages. Hindi and Japanese are keyed by the English text
     * (see [hiStrings] and [jaStrings]) so a new string costs one line here and two lines there, and
     * a string that has not been translated yet falls back to English rather than to another
     * language the reader may not know.
     */
    fun t(en: String, ar: String, ru: String): String = when (lang) {
        Lang.En -> en
        Lang.Ar -> ar
        Lang.Ru -> ru
        Lang.Hi -> hiStrings[en] ?: en
        Lang.Ja -> jaStrings[en] ?: en
        Lang.Ko -> koStrings[en] ?: en
        Lang.Zh -> zhStrings[en] ?: en
    }

    /** the words this language still shows in English: the parity test fails while this is not empty */
    companion object {
        fun missing(lang: Lang): List<String> = when (lang) {
            Lang.Hi -> hiStrings.missing
            Lang.Ja -> jaStrings.missing
            Lang.Ko -> koStrings.missing
            Lang.Zh -> zhStrings.missing
            else -> emptyList()
        }
    }

    /* ---------- identity ---------- */
    val appName = t("Bannaa Studio", "بنّاء ستوديو", "Bannaa Studio")
    val tagline = t("Sketch Material 3 Expressive screens, then turn them into an app", "ارسم شاشات Material 3 Expressive ثم حوّلها إلى تطبيق", "Рисуйте экраны Material 3 Expressive и превращайте их в приложение")
    val welcomeTitle = t("How do you want to start?", "كيف تريد أن تبدأ؟", "С чего начнём?")
    val codeEditor = t("Code editor", "محرر الأكواد", "Редактор кода")
    val codeEditorBody = t("Write and edit the project's files as text — the same document the designer sees.", "اكتب وعدّل ملفات المشروع نصياً — نفس المستند الذي يراه المصمم.", "Пишите и правьте файлы проекта как текст — тот же документ, что видит дизайнер.")
    val visualDesigner = t("Visual designer", "المصمم المرئي", "Визуальный дизайнер")
    val codeScreenHint = t("Edit the project document as text, then apply it.", "حرّر مستند المشروع كنص ثم طبّقه.", "Отредактируйте документ проекта как текст и примените.")
    val applyCode = t("Apply changes", "تطبيق التعديلات", "Применить изменения")
    val invalidJson = t("That is not valid JSON", "صيغة JSON غير صالحة", "Это не корректный JSON")
    val format = t("Format", "تنسيق", "Форматировать")
    val welcomeBody = t("Three ways into one project: a code editor, a visual designer, and the settings.", "ثلاثة أبواب إلى المشروع نفسه: محرر أكواد، مصمم مرئي، وإعدادات.", "Три входа в один проект: редактор кода, визуальный дизайнер и настройки.")
    val visualDesignerBody = t("Drag parts onto phone frames and arrange the screens.", "اسحب المكوّنات إلى إطارات الهاتف ورتّب الشاشات.", "Перетаскивайте компоненты на рамки телефона и упорядочивайте экраны.")
    val settings = t("Settings", "الإعدادات", "Настройки")
    val settingsBody = t("Language, the AI key, and building an APK.", "اللغة، مفتاح الذكاء الاصطناعي، وبناء الـAPK.", "Язык, ключ ИИ и сборка APK.")
    val getStarted = t("Get started", "ابدأ", "Начать")
    val skip = t("Skip", "تخطٍ", "Пропустить")

    /* ---------- shared ---------- */
    val projects = t("Projects", "المشاريع", "Проекты")
    val project = t("Project", "مشروع", "Проект")
    val back = t("Back", "رجوع", "Назад")
    val close = t("Close", "إغلاق", "Закрыть")
    val exit = t("Exit", "خروج", "Выход")
    val exitHint = t("Saves the project and returns to the projects", "يحفظ المشروع ويعود إلى المشاريع", "Сохраняет проект и возвращает к проектам")
    val cancel = t("Cancel", "إلغاء", "Отмена")
    val save = t("Save", "حفظ", "Сохранить")
    val now = t("now", "الآن", "сейчас")
    val delete = t("Delete", "حذف", "Удалить")
    val deleteProjectTitle = t("Delete this project?", "حذف المشروع؟", "Удалить этот проект?")
    val deleteProjectBody = t("The project leaves the library. A copy stays in the backups on this device.", "سيخرج المشروع من المكتبة. تبقى نسخة منه في النسخ الاحتياطية على هذا الجهاز.", "Проект покинет библиотеку. Копия останется в резервных копиях на этом устройстве.")
    val library = t("Library", "المكتبة", "Библиотека")
    val restoredFromBackup = t("The project came back from a backup: its file was unreadable.", "استُعيد المشروع من نسخة احتياطية لأن ملفه تالف.", "Проект восстановлен из резервной копии: его файл не читался.")
    val cannotDropHere = t(
        "This layer cannot be dropped there.",
        "لا يمكن إسقاط هذه الطبقة هناك.",
        "Этот слой нельзя перетащить сюда.",
    )
    val lock = t("Lock", "قفل", "Заблокировать")
    val unlock = t("Unlock", "فتح القفل", "Разблокировать")
    val recentParts = t("Recent", "الأخيرة", "Недавние")
    val duplicate = t("Duplicate", "تكرار", "Дублировать")
    val rename = t("Rename", "إعادة تسمية", "Переименовать")
    val export = t("Export", "تصدير", "Экспорт")
    val more = t("More", "المزيد", "Ещё")
    val done = t("Done", "تم", "Готово")
    val clear = t("Clear", "مسح", "Очистить")
    val up = t("Move up", "أعلى", "Вверх")
    val down = t("Move down", "أسفل", "Вниз")
    val search = t("Search", "بحث", "Поиск")
    val loading = t("Preparing…", "جارٍ التحضير…", "Подготовка…")
    val files = t("Files", "الملفات", "Файлы")
    val newFile = t("New file", "ملف جديد", "Новый файл")
    val filePathHint = t("Path, e.g. app/src/main/README.md", "المسار، مثل app/src/main/README.md", "Путь, например app/src/main/README.md")
    val find = t("Find", "ابحث", "Найти")
    val replace = t("Replace", "استبدل", "Заменить")
    val replaceAllAction = t("Replace all", "استبدل الكل", "Заменить всё")
    val previous = t("Previous", "السابق", "Предыдущий")
    val next = t("Next", "التالي", "Следующий")
    val savedState = t("Saved", "محفوظ", "Сохранено")
    val unsavedState = t("Not saved yet", "لم يُحفظ بعد", "Ещё не сохранено")
    val regenerate = t("Regenerate files from the design", "أعد توليد الملفات من التصميم", "Пересоздать файлы из дизайна")
    val regenerateBody = t("The project's files are rewritten from the design. What you wrote is kept in a zip first.", "سيُعاد كتابة ملفات المشروع من التصميم. تُحفظ نسخة مما كتبته في ملف zip أولاً.", "Файлы проекта перезаписываются из дизайна. Написанное вами сначала сохраняется в zip.")
    val shareZip = t("Share the project as a zip", "شارك المشروع كملف zip", "Поделиться проектом как zip")
    val noMatches = t("No matches", "لا نتائج", "Нет совпадений")
    val filesReady = t("The project's files on this device", "ملفات المشروع على هذا الجهاز", "Файлы проекта на этом устройстве")
    val undo = t("Undo", "تراجع", "Отменить")
    val redo = t("Redo", "إعادة", "Повторить")
    val open = t("Open", "فتح", "Открыть")
    val add = t("Add", "إضافة", "Добавить")
    val edit = t("Edit", "تعديل", "Изменить")
    val copy = t("Copy", "نسخ", "Копировать")
    val copied = t("Copied", "تم النسخ", "Скопировано")
    val expand = t("Expand", "توسيع", "Развернуть")
    val collapse = t("Collapse", "تصغير", "Свернуть")
    val language = t("Language", "اللغة", "Язык")
    val arabic = "العربية"
    val english = "English"
    val theme = t("Theme", "الثيم", "Тема")
    val apply = t("Apply", "تطبيق", "Применить")
    val yes = t("Yes", "نعم", "Да")
    val no = t("No", "لا", "Нет")
    val learnMore = t("Learn more", "اعرف المزيد", "Подробнее")
    val github = "GitHub"
    val retry = t("Retry", "إعادة المحاولة", "Повторить")
    val name = t("Name", "الاسم", "Название")
    val untitled = t("Untitled", "بدون عنوان", "Без названия")

    /* ---------- projects screen ---------- */
    val searchProjects = t("Search projects", "ابحث في المشاريع", "Поиск проектов")
    val createProject = t("Create project", "إنشاء مشروع", "Создать проект")
    val blankProject = t("Blank project", "مشروع فارغ", "Пустой проект")
    val blankProjectBody = t("One empty screen", "شاشة واحدة بيضاء", "Один пустой экран")
    val newProject = t("New project", "مشروع جديد", "Новый проект")
    val untitledProject = t("Untitled project", "مشروع بدون عنوان", "Проект без названия")
    val screensOne = t("1 screen", "شاشة واحدة", "1 экран")
    fun screensMany(n: Int) = when (lang) {
        Lang.En -> "$n screens"
        Lang.Ar -> "$n شاشات"
        Lang.Hi -> "$n स्क्रीन"
        Lang.Ja -> "$n 画面"
        Lang.Ko -> "$n 화면"
        Lang.Zh -> "$n 个界面"
        Lang.Ru -> "$n " + when {
            n % 10 == 1 && n % 100 != 11 -> "экран"
            n % 10 in 2..4 && n % 100 !in 12..14 -> "экрана"
            else -> "экранов"
        }
    }
    val lastOpened = t("Last opened", "آخر ما فُتح", "Последнее открытие")
    val openProjectAction = t("Open", "فتح", "Открыть")
    /* ---------- the create menu, and moving a project in and out ---------- */
    val importProjectOption = t("Import project", "استيراد مشروع", "Импорт проекта")
    val exportProjectOption = t("Export project", "تصدير مشروع", "Экспорт проекта")
    val importFromZip = t("From a zip file", "من ملف مضغوط (ZIP)", "Из zip-файла")
    val importFromCode = t("Paste the project code", "بلصق شيفرة المشروع", "Вставьте код проекта")
    val importFromBnaa = t("From a Bannaa package (.bnaa)", "من حزمة بنّاء (.bnaa)", "Из пакета Bannaa (.bnaa)")
    val importFromZipBody = t("A zip Bannaa exported", "ملف ZIP صدّرته بنّاء", "Zip, экспортированный Bannaa")
    val importFromCodeBody = t("The code text you copied", "نص الشيفرة كما نسخته", "Текст кода, который вы скопировали")
    val importFromBnaaBody = t("Opens here exactly as it was saved", "يُفتح مباشرة هنا كما حُفظ", "Откроется здесь точно таким, каким было сохранено")
    val exportZip = t("Zip file", "ملف مضغوط (ZIP)", "Zip-файл")
    val exportZipBody = t("The whole project, every screen and file", "المشروع كاملاً بكل شاشاته وملفاته", "Весь проект, каждый экран и файл")
    val exportCode = t("Project code", "شيفرة المشروع", "Код проекта")
    val exportCodeBody = t("Text code you can copy or share", "كود نصي تنسخه أو تشاركه", "Текстовый код, который можно скопировать или передать")
    val exportBnaa = t("Bannaa package (.bnaa)", "حزمة بنّاء (.bnaa)", "Пакет Bannaa (.bnaa)")
    val exportBnaaBody = t("A Bannaa file that opens in the studio", "ملف خاص يُفتح في بنّاء ستوديو", "Файл Bannaa, который открывается в студии")
    val pasteCodeHint = t("Paste the project code here", "الصق شيفرة المشروع هنا", "Вставьте код проекта здесь")
    val pickProjectToExport = t("Choose a project to export", "اختر مشروعاً لتصديره", "Выберите проект для экспорта")
    val exportReady = t("The file is ready", "الملف جاهز", "Файл готов")
    val importFailed = t("That file could not be read as a project", "تعذّرت قراءة الملف: ليس مشروعاً صالحاً", "Этот файл не удалось прочитать как проект")
    val nothingToExport = t("There is no project to export", "لا مشروع لتصديره", "Нет проекта для экспорта")
    val noScreensYet = t("No screens yet — add one first", "لا شاشات بعد — أضف شاشة أولاً", "Экранов пока нет — сначала добавьте экран")
    val storedHere = t("Stored on this device", "محفوظة على هذا الجهاز", "Хранится на этом устройстве")
    val projectsEmptyTitle = t("No projects yet", "لا مشاريع بعد", "Проектов пока нет")
    val projectsEmptyBody = t("Create one, import a file, or paste a link.", "أنشئ مشروعاً، أو استورد ملفاً، أو الصق رابطاً.", "Создайте проект, импортируйте файл или вставьте ссылку.")
    val noProjectMatches = t("No matches", "لا نتائج", "Нет совпадений")
    fun noProjectMatchesBody(q: String) = t("No project matches \u201C$q\u201D.", "لا مشروع باسم «$q».", "Нет проекта с именем «$q».")
    val clearSearch = t("Clear search", "مسح البحث", "Очистить поиск")
    val projectDeleted = t("Project deleted", "تم حذف المشروع", "Проект удалён")
    val projectAdded = t("Project added", "تمت إضافة المشروع", "Проект добавлен")
    val invalidProject = t("That file is not an Bannaa Studio project", "الملف ليس مشروع Bannaa Studio", "Этот файл не является проектом Bannaa Studio")
    val exportedAll = t("Projects exported", "تم تصدير المشاريع", "Проекты экспортированы")
    val saveFailed = t("Could not save", "تعذّر الحفظ", "Не удалось сохранить")
    val copyOf = t("Copy of", "نسخة من", "Копия")
    val backToEditor = t("Back to the designer", "العودة إلى المصمم", "Назад в дизайнер")
    val newDesign = t("New project", "مشروع جديد", "Новый проект")
    val screenWord = t("screen", "شاشة", "экран")

    /* ---------- designer ---------- */
    val parts = t("Parts", "المكونات", "Компоненты")
    val layers = t("Layers", "الطبقات", "Слои")
    val ai = t("AI", "AI", "ИИ")
    val prompt = t("Prompt", "الموجّه", "Запрос")
    val favorites = t("Favorites", "المفضلة", "Избранное")
    val addFavorite = t("Add to favorites", "أضف إلى المفضلة", "Добавить в избранное")
    val removeFavorite = t("Remove from favorites", "أزل من المفضلة", "Убрать из избранного")
    val noMatch = t("No part by that name", "لا مكوّن بهذا الاسم", "Нет компонента с таким именем")
    val catActions = t("Actions", "الإجراءات", "Действия")
    val catNavigation = t("Navigation", "التنقل", "Навигация")
    val catContainment = t("Containment", "الحاويات", "Контейнеры")
    val catInputs = t("Inputs", "المدخلات", "Ввод")
    val catContent = t("Content", "المحتوى", "Содержимое")
    val catProgress = t("Progress", "التقدم", "Прогресс")
    val selectTool = t("Pointer", "مؤشر", "Указатель")
    val handTool = t("Hand", "يد", "Рука")
    val addScreen = t("Add screen", "إضافة شاشة", "Добавить экран")
    val preview = t("Preview", "تشغيل", "Просмотр")
    val fit = t("Fit", "الملاءمة", "Вписать")
    val zoomIn = t("Zoom in", "تكبير", "Увеличить")
    val zoomOut = t("Zoom out", "تصغير", "Уменьшить")
    val askAi = t("Ask an AI", "اسأل الذكاء الاصطناعي", "Спросить ИИ")
    val tidy = t("Tidy", "ترتيب", "Выровнять")
    val undoTidy = t("Undo tidy", "تراجع عن الترتيب", "Отменить выравнивание")
    val tidied = t("Tidied", "تم الترتيب", "Выровнено")
    val placeTop = t("Top", "من الأعلى", "Сверху")
    val placeCenter = t("Center", "توسيط", "По центру")
    val placeBottom = t("Bottom", "من الأسفل", "Снизу")
    val placeSpread = t("Spread", "توزيع", "Распределить")
    val phone = t("Phone", "هاتف", "Телефон")
    val desktop = t("Desktop", "سطح مكتب", "Компьютер")
    val properties = t("Properties", "الخصائص", "Свойства")
    val design = t("Design", "التصميم", "Дизайн")
    val trigger = t("Trigger", "التشغيل", "Событие")
    val items = t("Items", "العناصر", "Элементы")
    val addTab = t("Add a tab", "إضافة تبويب", "Добавить вкладку")
    val itemIcon = t("Icon", "الأيقونة", "Значок")
    val dragToReorder = t("Drag to reorder", "اسحب للترتيب", "Перетащите для порядка")
    val select = t("Select", "تحديد", "Выбрать")
    val textSection = t("Text", "النص", "Текст")

    /* the inspector's five folds, and the words its pickers and badges need */
    val sectionContent = t("Content", "المحتوى", "Содержимое")
    val sizePosSection = t("Size and position", "الحجم والموضع", "Размер и положение")
    val lookSection = t("Appearance", "المظهر", "Внешний вид")
    val eventsSection = t("Events", "الأحداث", "События")
    val recentColors = t("Recent colours", "الألوان الأخيرة", "Недавние цвета")
    val pickColor = t("Colour", "اللون", "Цвет")
    val textColorField = t("Text colour", "لون النص", "Цвет текста")
    val testEvent = t("Try the event", "جرّب الحدث", "Проверить событие")
    val hasEvent = t("This part has an event", "هذا المكوّن له حدث", "У элемента есть событие")
    val favorite = t("Add to favourites", "أضف إلى المفضلة", "В избранное")
    val unfavorite = t("Remove from favourites", "أزل من المفضلة", "Убрать из избранного")
    val addToCanvas = t("Add to the canvas", "أضف إلى اللوحة", "Добавить на холст")
    val halfSheet = t("Half", "نصف", "Половинка")
    val fullSheet = t("Full", "كامل", "Полностью")
    val bold = t("Bold", "عريض", "Жирный")
    val labelField = t("Label", "النص الأساسي", "Надпись")
    val supportingField = t("Supporting text", "النص الفرعي", "Вспомогательный текст")
    val startIcon = t("Start icon", "أيقونة البداية", "Значок в начале")
    val endIcon = t("End icon", "أيقونة النهاية", "Значок в конце")
    val styleSection = t("Style", "الشكل", "Стиль")
    val scrollingSection = t("Scrolling", "التمرير", "Прокрутка")
    val hideOnScroll = t("Hide on scroll", "الإخفاء عند التمرير", "Скрывать при прокрутке")
    val collapseOnScroll = t("Collapse on scroll", "الطي عند التمرير", "Сворачивать при прокрутке")
    val sizeSection = t("Size", "المقاس", "Размер")
    val width = t("Width", "العرض", "Ширина")
    val height = t("Height", "الارتفاع", "Высота")
    val half = t("Half", "نصف", "Половина")
    val standard = t("Standard", "قياسي", "Обычный")
    val full = t("Full", "كامل", "Полный")
    val cornerTop = t("Top corners", "الزوايا العلوية", "Верхние углы")
    val cornerBottom = t("Bottom corners", "الزوايا السفلية", "Нижние углы")
    val spacingSection = t("Spacing", "المسافات", "Отступы")
    val marginsLabel = t("Margins", "الهوامش", "Поля")
    val paddingLabel = t("Padding", "الحشو", "Внутренние отступы")
    val horizontal = t("Horizontal", "أفقي", "По горизонтали")
    val vertical = t("Vertical", "رأسي", "По вертикали")
    val borderSection = t("Border", "الحدود", "Рамка")
    val borderWidth = t("Width", "العرض", "Толщина")
    val borderNone = t("None", "بلا", "Нет")
    val shadowSection = t("Shadow", "الظل", "Тень")
    val elevation = t("Elevation", "الارتفاع", "Высота")
    val fontsSection = t("Font", "الخط", "Шрифт")
    val familyDefault = t("Default", "افتراضي", "Обычный")
    val familySerif = t("Serif", "مُذيّل", "С засечками")
    val familyMono = t("Monospace", "ثابت العرض", "Моноширинный")
    val positionSection = t("Position", "الموضع", "Положение")
    val resetSpacing = t("Reset", "إعادة ضبط", "Сбросить")
    val alignSection = t("Align", "المحاذاة", "Выравнивание")
    val alignPosition = t("Position", "الموضع", "Положение")
    val alignTopStart = t("Top start", "أعلى البداية", "Сверху в начале")
    val alignTopEnd = t("Top end", "أعلى النهاية", "Сверху в конце")
    val alignStart = t("Start", "البداية", "Начало")
    val alignEnd = t("End", "النهاية", "Конец")
    val alignBottomStart = t("Bottom start", "أسفل البداية", "Снизу в начале")
    val alignBottomEnd = t("Bottom end", "أسفل النهاية", "Снизу в конце")
    val alignLeft = t("Left", "يسار", "Слева")
    val alignCenterH = t("Center", "وسط", "По центру")
    val alignRight = t("Right", "يمين", "Справа")
    val alignTop = t("Top", "أعلى", "Сверху")
    val alignCenterV = t("Middle", "وسط", "Середина")
    val alignBottom = t("Bottom", "أسفل", "Снизу")
    val fillColor = t("Fill", "اللون", "Заливка")
    val value = t("Value", "القيمة", "Значение")
    val wavy = t("Wavy", "متموج", "Волнистый")
    val rail = t("Rail", "الشريط الجانبي", "Боковая панель")
    val expanded = t("Expanded", "موسّع", "Развёрнутый")
    val modal = t("Modal", "نافذة", "Модальное")
    val layoutSection = t("Layout", "التخطيط", "Макет")
    val transitionSection = t("Transition", "الانتقال", "Переход")
    val fontSize = t("Font size", "حجم الخط", "Размер шрифта")

    /** picker layouts are stored by key, so the label is translated but the document stays stable */
    fun layoutOption(key: String): String = when (key) {
        "dial" -> t("Dial", "قرص", "Циферблат")
        "input" -> t("Input", "إدخال", "Ввод")
        "inline" -> t("Inline", "مدمج", "Встроенный")
        "docked" -> t("Docked", "مثبّت", "Прикреплённый")
        else -> t("Modal", "نافذة", "Модальное")
    }
    val none = t("None", "بدون", "Нет")
    val on = t("On", "مفعّل", "Вкл.")
    val off = t("Off", "متوقف", "Выкл.")
    val note = t("Note", "ملاحظة", "Заметка")
    val image = t("Image", "صورة", "Изображение")
    val layersEmpty = t("No layers on this screen yet", "لا طبقات على هذه الشاشة بعد", "На этом экране пока нет слоёв")
    val locked = t("Locked", "مقفل", "Закреплено")
    val group = t("Group", "مجموعة", "Группа")
    val screenName = t("Screen name", "اسم الشاشة", "Название экрана")
    val screenNote = t("What this screen is for", "الغرض من الشاشة", "Для чего этот экран")
    val duplicateScreen = t("Duplicate screen", "تكرار الشاشة", "Дублировать экран")
    val deleteScreen = t("Delete screen", "حذف الشاشة", "Удалить экран")
    val askAnAi = t("Ask an AI", "اسأل الذكاء الاصطناعي", "Спросить ИИ")
    val aiPlaceholder = t("Describe the app or what to change", "صِف التطبيق أو ما تريد تغييره", "Опишите приложение или что изменить")
    val aiSend = t("Send", "إرسال", "Отправить")
    val aiStop = t("Stop", "إيقاف", "Остановить")

    /* ---------- the assistant: what a turn is, and what went wrong ---------- */
    val aiModelNotCompatible = t("This model does not support the current way of chatting. Please choose a compatible model to continue.", "هذا النموذج لا يدعم طريقة المحادثة الحالية. يرجى اختيار نموذج متوافق للمتابعة.", "Эта модель не поддерживает текущий способ общения. Выберите совместимую модель.")
    val aiChangeModel = t("Change model", "تغيير النموذج", "Сменить модель")
    val aiOpsRefused = t(
        "I could not apply that change, so the project is untouched.",
        "لم أستطع تطبيق التعديل، فلم يتغير المشروع.",
        "Я не смог применить изменение, проект не тронут.",
    )

    val aiNoChange = t(
        "Nothing changed. Say what should be different.",
        "لم يتغير شيء. قل ما الذي يجب أن يكون مختلفاً.",
        "Ничего не изменилось. Скажите, что должно быть иначе.",
    )

    val aiChanges = t("Changes", "التغييرات", "Изменения")

    val aiAdded = t("added", "أُضيف", "добавлено")

    val aiUpdated = t("edited", "عُدّل", "изменено")

    val aiDeleted = t("deleted", "حُذف", "удалено")

    val aiMoved = t("moved", "نُقل", "перемещено")

    val aiParts = t("parts", "مكونات", "элементов")

    val hexColor = t("Hex colour", "لون HEX", "Цвет HEX")

    val aiView = t("View", "عرض", "Открыть")

    val aiEmptyReply = t("The model returned nothing. Try again, or choose another model.", "لم يُرجع النموذج أي نص. أعد المحاولة أو اختر نموذجاً آخر.", "Модель ничего не вернула. Повторите или выберите другую модель.")
    val aiStopped = t("Stopped", "أُوقف", "Остановлено")
    val aiRetry = t("Try again", "إعادة المحاولة", "Повторить")
    val aiDetails = t("Details", "التفاصيل", "Подробности")
    val aiCopy = t("Copy", "نسخ", "Копировать")
    val aiBadKey = t("The key was rejected. Check it in Manage keys.", "رُفض المفتاح. تحقق منه في «إدارة المفاتيح».", "Ключ отклонён. Проверьте его в «Ключи».")
    val aiRateLimited = t("Too many requests right now. Wait a moment and try again.", "طلبات كثيرة الآن. انتظر لحظة ثم أعد المحاولة.", "Слишком много запросов. Подождите и повторите.")
    val aiProviderDown = t("The provider is having trouble. Try again shortly.", "المزوّد يواجه مشكلة. أعد المحاولة بعد قليل.", "У провайдера проблема. Повторите позже.")
    val aiFailedWith = t("The request failed: %s", "فشل الطلب: %s", "Запрос не выполнен: %s")
    val aiHistory = t("History", "السجل", "История")
    val aiManageKeys = t("Manage keys", "إدارة المفاتيح", "Ключи")
    val aiThinking = t("Thinking…", "يفكّر…", "Думаю…")
    val aiDesigns = t("Designing…", "يصمّم…", "Проектирую…")
    val aiNewChat = t("New chat", "محادثة جديدة", "Новый чат")
    val aiClearChat = t("Clear chat", "مسح المحادثة", "Очистить чат")
    val aiGreeting = t("Hi! Describe the app you want, or ask for a change, and I will sketch the screens here.", "مرحباً! صِف التطبيق الذي تريده أو اطلب تعديلاً، وسأرسم الشاشات هنا.", "Привет! Опишите нужное приложение или попросите изменение — и я нарисую экраны здесь.")
    val aiApplyDesign = t("Apply design", "تطبيق التصميم", "Применить дизайн")
    val aiDesignReady = t("A design is ready", "التصميم جاهز", "Дизайн готов")
    val aiUndoDesign = t("Undo", "تراجع", "Отменить")
    val aiNotJson = t("The server answered with something that is not JSON. Check the endpoint: it usually ends in /v1.", "أعاد الخادم ردًّا ليس JSON. تحقّق من نقطة النهاية: غالباً تنتهي بـ /v1.", "Сервер ответил не JSON. Проверьте адрес: обычно он оканчивается на /v1.")
    val aiTimeout = t("The provider did not answer before the timeout. Raise the timeout or check the endpoint.", "لم يُجب المزوّد قبل انتهاء المهلة. ارفع المهلة أو تحقّق من نقطة النهاية.", "Провайдер не ответил до истечения тайм-аута. Увеличьте его или проверьте адрес.")
    val aiUndone = t("The change was undone", "تم التراجع عن التغيير", "Изменение отменено")
    val aiRegenerate = t("Regenerate", "إعادة التوليد", "Сгенерировать заново")
    val aiEditMessage = t("Edit", "تعديل", "Изменить")
    val aiAttach = t("Attach", "إرفاق", "Прикрепить")
    val aiDictate = t("Dictate", "إملاء صوتي", "Надиктовать")
    val aiWelcomeTitle = t("How can I help?", "كيف أساعدك؟", "Чем помочь?")
    val aiRetriesLabel = t("Retries", "عدد المحاولات", "Повторы")
    val aiFallbackLabel = t("Fallback model", "نموذج احتياطي", "Запасная модель")
    val aiNotTested = t("Not tested", "لم يُختبر", "Не проверено")
    val aiAgentNotice = t("Gemini agents such as antigravity use the Interactions API, not chat. Pick a chat model such as gemini-2.5-flash.", "وكلاء Gemini مثل antigravity يستخدمون Interactions API لا المحادثة. اختر نموذج محادثة مثل gemini-2.5-flash.", "Агенты Gemini (например, antigravity) используют Interactions API, а не чат. Выберите чат-модель, например gemini-2.5-flash.")
    val aiStatusLabel = t("Status code", "رمز الحالة", "Код состояния")
    val aiVoiceUnavailable = t("Voice input is not available on this device.", "الإدخال الصوتي غير متاح على هذا الجهاز.", "Голосовой ввод недоступен на этом устройстве.")
    val aiFileUnreadable = t("That file has no readable text.", "لا نص مقروء في هذا الملف.", "В этом файле нет читаемого текста.")

    /* ---------- the assistant, as a screen of its own ---------- */
    val aiTitle = t("AI assistant", "مساعد الذكاء الاصطناعي", "Помощник ИИ")
    val aiAgentTitle = t("AI coding agent", "وكيل البرمجة بالذكاء الاصطناعي", "ИИ-агент для кода")
    val aiAgentBody = t(
        "Describe the app you want, or ask for a change, and the screens are drawn for you.",
        "صِف التطبيق الذي تريده أو اطلب تعديلاً، وتُرسم لك الشاشات.",
        "Опишите приложение или изменение — экраны нарисуются сами.",
    )
    val aiAddKeyToStart = t("Add an API key to start chatting", "أضف مفتاح API لبدء الدردشة", "Добавьте ключ API, чтобы начать")
    val aiAddKey = t("Add API key", "إضافة مفتاح API", "Добавить ключ API")
    val aiAskMode = t("Ask", "سؤال", "Спросить")
    val aiAskModeOn = t("Ask only — the design is not changed", "وضع السؤال — التصميم لا يتغيّر", "Только вопрос — дизайн не меняется")

    /* ---------- the code editor's own chrome ---------- */
    val codeLabel = t("Code", "الكود", "Код")
    val editorSearch = t("Search in file", "بحث في الملف", "Поиск в файле")
    val allOpenFiles = t("All open files", "كل الملفات المفتوحة", "Все открытые файлы")

    /* ---------- theme panel ---------- */
    val colors = t("Colors", "الألوان", "Цвета")
    val shape = t("Shape", "الأشكال", "Форма")
    val typography = t("Typography", "الخطوط", "Типографика")
    val motion = t("Motion", "الحركة", "Движение")
    val brightness = t("Brightness", "السطوع", "Яркость")
    val light = t("Light", "فاتح", "Светлая")
    val dark = t("Dark", "داكن", "Тёмная")
    val bothModes = t("Both", "الوضعان", "Обе")
    val contrast = t("Contrast", "التباين", "Контраст")
    val contrastStandard = t("Standard", "قياسي", "Обычный")
    val contrastMedium = t("Medium", "متوسط", "Средний")
    val contrastHigh = t("High", "عالي", "Высокий")
    val palettes = t("Palettes", "اللوحات", "Палитры")
    val customColor = t("Custom", "مخصص", "Своя")
    val seedColor = t("Seed color", "لون البذرة", "Исходный цвет")
    val useThis = t("Use this", "استخدم هذا", "Использовать")
    val seedHint = t("One colour generates a full Material 3 scheme, role by role.", "يولّد من لون واحد لوحة كاملة بأدوار Material 3.", "Один цвет создаёт полную схему Material 3, роль за ролью.")
    val fineTune = t("Fine tune", "ضبط الأدوار", "Точная настройка")
    val dynamicColor = t("Dynamic color", "لون ديناميكي", "Динамический цвет")
    val libraries = t("Libraries", "المكتبات", "Библиотеки")
    val librariesNote = t(
        "A library is written into the project you export. Its code is also merged into the APK this phone assembles, as long as the device has a dexer — the build log says which happened.",
        "المكتبة تُكتب في المشروع الذي تصدّره. الـAPK الذي يبنيه هذا الهاتف لا يستطيع دمج SDK، ويقول ذلك في سجل البناء بدل أن يدّعي غير ذلك.",
        "Библиотека записывается в проект, который вы экспортируете. APK, который собирает этот телефон, не может встроить SDK и говорит об этом в журнале сборки, а не делает вид.",
    )

    val librariesSearch = t("Search Google Maven and Maven Central", "ابحث في Google Maven وMaven Central", "Поиск в Google Maven и Maven Central")
    val librariesAddedSection = t("Added", "المضافة", "Добавленные")
    val librariesResults = t("Results", "النتائج", "Результаты")
    val librariesEmpty = t("Nothing found — try another word.", "لا شيء — جرّب كلمة أخرى.", "Ничего не найдено — попробуйте другое слово.")
    val librariesNoVersion = t("Pick a version first.", "اختر إصداراً أولاً.", "Сначала выберите версию.")
    val librariesAdded = t("Added to the project.", "أُضيفت إلى المشروع.", "Добавлено в проект.")
    val librariesRemoved = t("Removed from the project.", "أُزيلت من المشروع.", "Удалено из проекта.")
    val librariesUpdated = t("Updated to the newest version.", "حُدِّثت إلى أحدث إصدار.", "Обновлено до последней версии.")
    val libraryConfigure = t("Configure", "إعداد", "Настроить")
    val libraryUpdate = t("Update", "تحديث", "Обновить")
    val libraryRemove = t("Remove", "إزالة", "Удалить")
    val libraryExample = t("Example", "مثال", "Пример")
    val librarySize = t("Size", "الحجم", "Размер")
    val libraryVersion = t("Version", "الإصدار", "Версия")
    val dynamicOnHint = t("On Android 12+ the app takes its colours from the user's wallpaper; the palette below is the fallback.", "على أندرويد 12+ يأخذ التطبيق ألوانه من خلفية المستخدم؛ اللوحة أدناه بديل.", "В Android 12+ приложение берёт цвета с обоев пользователя; палитра ниже — запасной вариант.")
    val dynamicOffHint = t("Turned off, the chosen palette is used exactly as it is.", "عند التشغيل تستخدم اللوحة المختارة كما هي.", "Если выключено, выбранная палитра используется как есть.")
    val shapeScale = t("Shape scale", "مقياس الأشكال", "Шкала форм")
    val shapeSquare = t("Square", "مربع", "Прямые")
    val shapeRounded = t("Rounded", "دائري", "Скруглённые")
    val shapeFull = t("Full", "كامل الاستدارة", "Полный")
    val shapeHint = t("Sets every corner in the design at once.", "يضبط كل زاوية في التصميم دفعة واحدة.", "Задаёт все углы в дизайне сразу.")
    val fontFamily = t("Font family", "نوع الخط", "Семейство шрифтов")
    val emphasized = t("Emphasized type", "خطوط مؤكدة", "Выразительный шрифт")
    val emphasizedHint = t("Headings and labels take the heavier M3 Expressive weights.", "عناوين وأزرار بأوزان M3 Expressive الأثقل.", "Заголовки и надписи получают более тяжёлые начертания M3 Expressive.")
    val motionScheme = t("Motion scheme", "نمط الحركة", "Схема движения")
    val motionStandard = t("Standard", "قياسي", "Обычный")
    val motionExpressive = t("Expressive", "تعبيري", "Выразительная")
    val motionHint = t("Expressive motion uses faster, longer-travelling springs.", "الحركة التعبيرية تستخدم نوابض أسرع وأبعد مدى.", "Выразительное движение использует более быстрые и далёкие пружины.")
    val tryIt = t("Try it", "جرّبها", "Попробовать")

    /* ---------- preview ---------- */
    val previewHint = t("Tap the buttons to move between screens", "المس الأزرار للتنقل بين الشاشات", "Нажимайте кнопки, чтобы переходить между экранами")
    val tapEvent = t("On tap", "عند النقر", "При нажатии")
    val longPressEvent = t("On long press", "عند الضغط المطول", "При долгом нажатии")
    val eventNavigate = t("Go to a page", "انتقال إلى صفحة", "Перейти на страницу")
    val eventBack = t("Go back", "رجوع", "Назад")
    val eventLink = t("Open a link", "فتح رابط", "Открыть ссылку")
    val eventMessage = t("Short message", "رسالة قصيرة", "Короткое сообщение")
    val eventDialog = t("Dialog", "نافذة حوار", "Диалог")
    val eventCall = t("Call", "اتصال", "Звонок")
    val eventShare = t("Share", "مشاركة", "Поделиться")
    val eventPickImage = t("Pick an image", "اختيار صورة", "Выбрать изображение")
    val eventSend = t("Send", "إرسال", "Отправить")
    val eventUrl = t("Link", "الرابط", "Ссылка")
    val eventPhone = t("Phone number", "رقم الهاتف", "Номер телефона")
    val eventMessageText = t("Message text", "نص الرسالة", "Текст сообщения")
    val eventDialogTitle = t("Dialog title", "عنوان النافذة", "Заголовок диалога")
    val eventDialogText = t("Dialog text", "نص النافذة", "Текст диалога")
    val eventTarget = t("Page", "الصفحة", "Страница")
    val eventNewPage = t("New page, linked", "صفحة جديدة وربطها", "Новая страница, связана")
    val eventHint = t("Every event works here and in the built app", "كل حدث يعمل هنا وفي التطبيق المبني", "Каждое событие работает здесь и в собранном приложении")
    val eventNeedsValue = t("Fill the field so the event can work", "أكمل الحقل ليعمل الحدث", "Заполните поле, чтобы событие работало")
    val eventAdded = t("The page was created and linked", "أُنشئت الصفحة ورُبطت", "Страница создана и связана")
    val eventUnset = t("No event", "بلا حدث", "Без события")
    val eventKind = t("Event type", "نوع الحدث", "Тип события")
    val eventValueNavigate = t("Screen name or id", "اسم الشاشة أو معرّفها", "Название или id экрана")
    val eventValueShare = t("Text to share", "نص المشاركة", "Текст для отправки")
    val eventValueSend = t("Text to send", "نص الإرسال", "Текст для сообщения")
    val eventNeedsNoValue = t("This event needs no value", "لا قيمة مطلوبة لهذا الحدث", "Этому событию значение не нужно")
    val eventNoScreen = t("No screen has that name", "لا توجد شاشة بهذا الاسم", "Экрана с таким названием нет")
    val navBarItems = t("Bottom bar items", "عناصر الشريط السفلي", "Элементы нижней панели")
    val navTabPage = t("Item page", "صفحة العنصر", "Страница элемента")
    val messageCopied = t("Copied", "نُسخ", "Скопировано")
    val previewClose = t("Close", "إغلاق", "Закрыть")

    /* ---------- prompt ---------- */
    val targetAndroid = t("Native Android target", "هدف أندرويد الأصلي", "Цель: Android")
    val targetWeb = t("Web target", "هدف الويب", "Цель: веб")
    val copyPrompt = t("Copy prompt", "نسخ الموجّه", "Копировать запрос")
    val promptCopied = t("Prompt copied", "تم نسخ الموجّه", "Запрос скопирован")
    val promptIntro = t("The full prompt generated from the design", "الموجّه الكامل المولّد من التصميم", "Полный запрос, созданный из дизайна")
    val promptOptions = t("Extra guidance", "أسطر إضافية", "Дополнительные указания")
    val promptOptionDeliverable = t("No verification, deliverable only", "بدون تحقق، التسليم فقط", "Без проверки, только результат")
    val promptOptionTests = t("Write tests", "كتابة اختبارات", "Писать тесты")
    val promptOptionDarkMode = t("Dark mode", "الوضع الداكن", "Тёмный режим")
    val promptOptionLanguages = t("Arabic and English", "العربية والإنجليزية", "Арабский и английский")
    val promptOptionOffline = t("Works offline", "العمل دون إنترنت", "Работает офлайн")

    /* ---------- settings ---------- */
    val provider = t("Provider", "المزوّد", "Провайдер")
    val apiKey = t("API key (stored encrypted)", "المفتاح (يُخزَّن مشفّراً)", "Ключ API (хранится в зашифрованном виде)")
    val model = t("Model", "الموديل", "Модель")
    val baseUrl = t("Base URL", "العنوان الأساسي", "Базовый URL")
    val getKey = t("Get a key", "احصل على مفتاح", "Получить ключ")
    val keyStoredEncrypted = t("The key is kept in the Android keystore, encrypted with a key that never leaves this device.", "المفتاح محفوظ في مخزن مفاتيح أندرويد، مشفّراً بمفتاح لا يخرج من الجهاز.", "Ключ хранится в Android keystore и зашифрован ключом, который не покидает это устройство.")
    val keyMissing = t("Add a key in Settings first.", "أضف مفتاحاً في الإعدادات أولاً.", "Сначала добавьте ключ в настройках.")
    val testConnection = t("Test connection", "اختبار الاتصال", "Проверить соединение")
    val connectionOk = t("Connection works", "الاتصال يعمل", "Соединение работает")
    val connectionFailed = t("Connection failed", "تعذّر الاتصال", "Соединение не удалось")
    val codeEditorCreateBody = t(
        "Start blank and write the project as files, with the editor open.",
        "ابدأ فارغاً واكتب المشروع كملفات، والمحرر مفتوح.",
        "Начните с пустого проекта и пишите его файлами — редактор уже открыт.",
    )
    fun problemAt(line: Int, message: String) = when (lang) {
        Lang.En -> "Line $line · $message"
        Lang.Ar -> "السطر $line · $message"
        Lang.Ru -> "Строка $line · $message"
        Lang.Hi -> "पंक्ति $line · $message"
        Lang.Ja -> "$line 行目 · $message"
        Lang.Ko -> "${line}줄 · $message"
        Lang.Zh -> "第 $line 行 · $message"
    }
    val azureDeploymentHint = t(
        "Put the deployment name in Model, and the resource address in Endpoint.",
        "ضع اسم النشر في «النموذج»، وعنوان المورد في «نقطة النهاية».",
        "Укажите имя развёртывания в поле «Модель», а адрес ресурса — в «Конечная точка».",
    )
    val apiVersionLabel = t("API version", "إصدار API", "Версия API")
    val quickSwitch = t("Switch provider", "تبديل المزود", "Сменить провайдера")
    val setUpProvider = t("Set up", "إعداد", "Настроить")
    val providerUnsetHint = t(
        "This provider has no key or address yet.",
        "هذا المزود بلا مفتاح أو عنوان بعد.",
        "У этого провайдера ещё нет ключа или адреса.",
    )
    val localServerHint = t(
        "On a phone, localhost is the phone itself. Enter the computer's address on the same Wi-Fi — for example http://192.168.1.20:1234/v1 — turn on “Serve on Local Network” in LM Studio (Ollama: set OLLAMA_HOST=0.0.0.0), and keep the /v1 suffix.",
        "على الهاتف، localhost هو الهاتف نفسه. أدخل عنوان الكمبيوتر على نفس شبكة Wi-Fi — مثلاً http://192.168.1.20:1234/v1 — وفعّل «Serve on Local Network» في LM Studio (وفي Ollama اضبط OLLAMA_HOST=0.0.0.0)، وأبقِ اللاحقة /v1.",
        "На телефоне localhost — это сам телефон. Введите адрес компьютера в той же сети Wi-Fi, например http://192.168.1.20:1234/v1, включите «Serve on Local Network» в LM Studio (в Ollama задайте OLLAMA_HOST=0.0.0.0) и сохраните суффикс /v1.",
    )
    val lanRefused = t(
        "The address points at this phone, not at your computer.",
        "العنوان يشير إلى هذا الهاتف لا إلى حاسوبك.",
        "Адрес указывает на этот телефон, а не на ваш компьютер.",
    )
    val tamperedTitle = t("This copy is not the signed one", "هذه النسخة ليست النسخة الموقّعة", "Эта копия не подписана официальным ключом")
    val tamperedBody = t(
        "The certificate of this app does not match the key it was built with. Install the official APK before trusting what it builds.",
        "شهادة هذا التطبيق لا تطابق المفتاح الذي بُني به. ثبّت الـAPK الرسمي قبل الوثوق بما يبنيه.",
        "Сертификат приложения не совпадает с ключом, которым оно собрано. Установите официальный APK, прежде чем доверять тому, что оно собирает.",
    )
    val aiNoModel = t(
        "No model is set — pick one from Models.",
        "لم يُحدَّد نموذج — اختر واحداً من «النماذج».",
        "Модель не задана — выберите её в разделе «Модели».",
    )
    val aiNoEndpoint = t(
        "No address is set — fill in the endpoint above.",
        "لا يوجد عنوان — املأ حقل العنوان أعلاه.",
        "Адрес не задан — заполните поле адреса выше.",
    )
    val aiInsecure = t(
        "The address must start with https:// (plain http is only allowed for localhost).",
        "يجب أن يبدأ العنوان بـ https:// (يُسمح بـ http للمضيف المحلي فقط).",
        "Адрес должен начинаться с https:// (обычный http разрешён только для localhost).",
    )
    val appearance = t("Appearance", "المظهر", "Оформление")
    val useSystemLanguage = t("System language", "لغة النظام", "Системный язык")

    /* ---------- build ---------- */
    val buildApk = t("Build APK", "بناء APK", "Собрать APK")
    val buildTitle = t("Build on this device", "بناء داخل الجهاز", "Сборка на этом устройстве")
    val buildSubtitle = t("The APK is assembled and signed on the device: no compiler, no aapt2, no internet. An Android Studio project is always written first.", "يُجمَّع APK ويُوقَّع على الجهاز: بلا مترجم، بلا aapt2، بلا إنترنت. ويُكتب مشروع Android Studio أولاً دائماً.", "APK собирается и подписывается на устройстве: без компилятора, без aapt2, без интернета. Проект для Android Studio пишется всегда.")
    val buildVariant = t("Variant", "النوع", "Вариант")
    val debug = t("Debug", "تصحيح", "Отладочный")
    val release = t("Release", "إصدار", "Релизный")
    val startBuild = t("Start build", "ابدأ البناء", "Начать сборку")
    val building = t("Building…", "جارٍ البناء…", "Сборка…")
    val buildLog = t("Log", "السجل", "Журнал")
    val buildProgress = t("Progress", "التقدم", "Прогресс")
    val cancelBuild = t("Cancel build", "إلغاء البناء", "Отменить сборку")
    val buildDone = t("APK built", "تم بناء APK", "APK собран")
    val buildFailed = t("Build failed", "فشل البناء", "Сборка не удалась")
    val buildCancelled = t("Build cancelled", "أُلغي البناء", "Сборка отменена")
    val openNotInstalled = t("Install it first: the installer has not reported success yet.", "ثبّته أولاً: لم يبلغ المثبّت بالنجاح بعد.", "Сначала установите: установщик ещё не сообщил об успехе.")
    val openNoLauncher = t("Installed, but it has no screen to open.", "ثُبّت، لكن ليست له شاشة تُفتح.", "Установлено, но открывать нечего.")
    val openRefused = t("Android refused to start it.", "رفض أندرويد تشغيله.", "Android отказался его запускать.")
    val install = t("Install", "تثبيت", "Установить")
    val installPreparing = t("Preparing the installer…", "يُجهَّز ملف التثبيت…", "Подготовка установщика…")
    val installPermissionTitle = t("Allow installing apps", "السماح بتثبيت التطبيقات", "Разрешить установку приложений")
    val installPermissionBody =
        t(
            "Android needs one permission for this app. A single settings screen opens; the install carries on by itself when you come back.",
            "أندرويد يحتاج إلى إذن واحد لهذا التطبيق. سيُفتح إعداد واحد، ثم يكمل التثبيت تلقائيًا عند الرجوع.",
            "Android нужно одно разрешение для этого приложения. Откроется один экран настроек, и установка продолжится сама, когда вы вернётесь.",
        )
    val installAskingUser = t("The system install dialog is open", "نافذة التثبيت مفتوحة فوق الشاشة", "Системный диалог установки открыт")
    val installCopying = t("Copying the APK to the installer", "يُنسخ الـAPK إلى المُثبِّت", "Копирование APK в установщик")
    val installDone = t("Installed", "تم التثبيت", "Установлено")
    val installFailed = t("The install did not finish", "لم يكتمل التثبيت", "Установка не завершилась")
    val installRetry = t("Try again", "إعادة المحاولة", "Повторить попытку")
    val shareSources = t("Share the generated project", "مشاركة المشروع المولّد", "Поделиться созданным проектом")
    val clearCanvasLabel = t("Clear canvas", "مسح اللوحة", "Очистить холст")
    val share = t("Share", "مشاركة", "Поделиться")
    val signedWithDebugKey = t("Signed with the local debug key", "موقّع بمفتاح التصحيح المحلي", "Подписано локальным отладочным ключом")
    val buildSteps = t("Steps", "الخطوات", "Шаги")
    val apkOutput = t("APK file", "ملف APK", "Файл APK")


    /* ---------- build details ---------- */
    val buildSettings = t("App settings", "إعدادات التطبيق", "Настройки приложения")
    val create = t("Create", "إنشاء", "Создать")
    val kindApk = t("APK", "APK", "APK")
    val kindProject = t("Studio project", "مشروع Studio", "Проект для Studio")
    val kindBundle = t("AAB", "AAB", "AAB")
    val packageName = t("Package name", "اسم الحزمة", "Имя пакета")
    val versionName = t("Version name", "اسم الإصدار", "Название версии")
    val versionCode = t("Version code", "رقم الإصدار", "Код версии")
    val orientation = t("Orientation", "الاتجاه", "Ориентация")
    val orientationAuto = t("Auto", "تلقائي", "Авто")
    val orientationPortrait = t("Portrait", "عمودي", "Портрет")
    val orientationLandscape = t("Landscape", "أفقي", "Альбом")
    val iconMark = t("Icon", "الأيقونة", "Значок")
    val markGearLayers = t("Gear", "دائرة مسننة", "Шестерня")
    val markLayers = t("Layers", "طبقات", "Слои")
    val markCircle = t("Circle", "دائرة", "Круг")
    val signingKey = t("Signing key", "مفتاح التوقيع", "Ключ подписи")
    val noKeyDebugHint = t("No key chosen: signed with the local debug key.", "بلا مفتاح: يُوقَّع بمفتاح التصحيح المحلي.", "Ключ не выбран: подписано локальным отладочным ключом.")
    val createKey = t("Create key", "إنشاء مفتاح", "Создать ключ")
    val keyAlias = t("Key alias", "اسم المفتاح", "Псевдоним ключа")
    val protectTitle = t("Package protection", "حماية الحزمة", "Защита пакета")
    val protectToggle = t("Encrypt the resources and refuse tampering", "تشفير الموارد وحماية التلاعب", "Шифровать ресурсы и отвергать подмену")
    val protectStrength = t(
        "Strongest available: AES‑256‑GCM over the content, HKDF‑SHA256 for the key, a SHA‑256 digest of every file in the package.",
        "أقصى قوة: AES‑256‑GCM للمحتوى، HKDF‑SHA256 للمفتاح، وبصمة SHA‑256 لكل ملف داخل الحزمة.",
        "Максимально доступная: AES‑256‑GCM для содержимого, HKDF‑SHA256 для ключа, отпечаток SHA‑256 каждого файла в пакете.",
    )
    val protectLimit = t(
        "The code stays readable because Android only runs a readable dex; it is protected by a digest that exposes any change, not by hiding it.",
        "الأكواد تبقى قابلة للقراءة لأن أندرويد لا يشغّل إلا dex مقروءاً؛ لذلك تُحمى ببصمة تُكشف أي تعديل، لا تُخفى.",
        "Код остаётся читаемым, потому что Android запускает только читаемый dex; его защищает отпечаток, который выявляет любое изменение, а не скрывает его.",
    )
    val keySource = t("Key source", "مصدر المفتاح", "Источник ключа")
    val keySignature = t("Bound to the signature", "مرتبط بالتوقيع", "Привязан к подписи")
    val keyEmbedded = t("Embedded key", "مفتاح مضمّن", "Встроенный ключ")
    val onTamper = t("On tampering", "عند التلاعب", "При подмене")
    val tamperLog = t("Log only", "التسجيل فقط", "Только в журнал")
    val tamperSilent = t("Silent exit", "الخروج الصامت", "Тихий выход")
    val tamperCrash = t("Random crash", "الانهيار العشوائي", "Случайное падение")
    val keyPassword = t("Key password", "كلمة المرور", "Пароль ключа")
    val keyCreated = t("Key created", "أُنشئ المفتاح", "Ключ создан")
    val keyFailed = t("The key could not be created", "تعذّر إنشاء المفتاح", "Ключ не удалось создать")
    val capabilities = t("What this device can build", "ما يستطيع هذا الجهاز بناءه", "Что может собрать это устройство")
    val capApk = t("A complete APK, signed, installable from here", "APK كامل، موقّع، يُثبَّت من هنا", "Полный APK, подписанный, устанавливается отсюда")
    val capCheck = t("The APK is read back: manifest, table, design, signature", "يُقرأ الـAPK بعد بنائه: البيان والجدول والتصميم والتوقيع", "APK читается обратно: манифест, таблица, дизайн, подпись")
    val capProject = t("A complete Gradle project for Android Studio", "مشروع Gradle كامل يُفتح في Android Studio", "Полный проект Gradle для Android Studio")
    val capBundle = t("An AAB needs bundletool on a JVM; the exported project builds it", "AAB يحتاج bundletool على JVM؛ المشروع المصدَّر يبنيه", "Для AAB нужен bundletool на JVM; экспортированный проект его соберёт")
    val copyLog = t("Copy log", "نسخ السجل", "Копировать журнал")
    val artifact = t("File", "الملف", "Файл")
    val signedWithKey = t("Signed with the key", "موقّع بالمفتاح", "Подписано ключом")
    val packageInvalid = t("That package name is not valid: lower case words separated by dots, like com.example.app", "اسم الحزمة غير صالح: كلمات صغيرة تفصلها نقاط، مثل com.example.app", "Такое имя пакета недопустимо: слова в нижнем регистре через точки, например com.example.app")

    /* ---------- editor messages ---------- */
    val needsScreen = t("Add a screen first", "أضف شاشة أولاً", "Сначала добавьте экран")
    val partAdded = t("Part added", "تمت إضافة المكوّن", "Компонент добавлен")
    val screenAdded = t("Screen added", "تمت إضافة شاشة", "Экран добавлен")
    val nothingToUndo = t("Nothing to undo", "لا شيء للتراجع عنه", "Нечего отменять")
    val designEmpty = t("The design is empty", "التصميم فارغ", "Дизайн пуст")
    val tapToAdd = t("Tap a part to add it to the selected screen", "المس مكوّناً لإضافته إلى الشاشة المحددة", "Нажмите компонент, чтобы добавить его на выбранный экран")

    /* ---------- defaults inside parts ---------- */
    val navTabs: List<NavTab> = when (lang) {
        Lang.En -> listOf(NavTab("home", "Home"), NavTab("search", "Search"), NavTab("favorite", "Saved"), NavTab("settings", "Settings"))
        Lang.Ar -> listOf(NavTab("home", "الرئيسية"), NavTab("search", "بحث"), NavTab("favorite", "المحفوظة"), NavTab("settings", "الإعدادات"))
        Lang.Ru -> listOf(NavTab("home", "Главная"), NavTab("search", "Поиск"), NavTab("favorite", "Сохранённое"), NavTab("settings", "Настройки"))
        Lang.Hi -> listOf(NavTab("home", "होम"), NavTab("search", "खोज"), NavTab("favorite", "सहेजे"), NavTab("settings", "सेटिंग्स"))
        Lang.Ja -> listOf(NavTab("home", "ホーム"), NavTab("search", "検索"), NavTab("favorite", "保存済み"), NavTab("settings", "設定"))
        Lang.Ko -> listOf(NavTab("home", "홈"), NavTab("search", "검색"), NavTab("favorite", "저장됨"), NavTab("settings", "설정"))
        Lang.Zh -> listOf(NavTab("home", "首页"), NavTab("search", "搜索"), NavTab("favorite", "已保存"), NavTab("settings", "设置"))
    }
    val tabLabels: List<String> = when (lang) {
        Lang.En -> listOf("For you", "Following", "Trending", "New", "Saved")
        Lang.Ar -> listOf("لك", "تتابع", "رائج", "جديد", "محفوظ")
        Lang.Ru -> listOf("Для вас", "Подписки", "В тренде", "Новое", "Сохранённое")
        Lang.Hi -> listOf("आपके लिए", "फ़ॉलोइंग", "ट्रेंडिंग", "नया", "सहेजे")
        Lang.Ja -> listOf("あなた向け", "フォロー中", "急上昇", "新着", "保存済み")
        Lang.Ko -> listOf("추천", "팔로잉", "인기", "새 소식", "저장됨")
        Lang.Zh -> listOf("为你推荐", "关注", "热门", "最新", "已保存")
    }
    val selectOptions: List<String> = when (lang) {
        Lang.En -> listOf("Option 1", "Option 2", "Option 3")
        Lang.Ar -> listOf("خيار 1", "خيار 2", "خيار 3")
        Lang.Ru -> listOf("Вариант 1", "Вариант 2", "Вариант 3")
        Lang.Hi -> listOf("विकल्प 1", "विकल्प 2", "विकल्प 3")
        Lang.Ja -> listOf("選択肢 1", "選択肢 2", "選択肢 3")
        Lang.Ko -> listOf("옵션 1", "옵션 2", "옵션 3")
        Lang.Zh -> listOf("选项 1", "选项 2", "选项 3")
    }
    val fabMenuTabs: List<NavTab> = when (lang) {
        Lang.En -> listOf(NavTab("edit", "Note"), NavTab("photo_camera", "Photo"), NavTab("mic", "Audio"), NavTab("attach_file", "File"), NavTab("event", "Event"))
        Lang.Ar -> listOf(NavTab("edit", "ملاحظة"), NavTab("photo_camera", "صورة"), NavTab("mic", "صوت"), NavTab("attach_file", "ملف"), NavTab("event", "موعد"))
        Lang.Ru -> listOf(NavTab("edit", "Заметка"), NavTab("photo_camera", "Фото"), NavTab("mic", "Звук"), NavTab("attach_file", "Файл"), NavTab("event", "Событие"))
        Lang.Hi -> listOf(NavTab("edit", "नोट"), NavTab("photo_camera", "फ़ोटो"), NavTab("mic", "ऑडियो"), NavTab("attach_file", "फ़ाइल"), NavTab("event", "ईवेंट"))
        Lang.Ja -> listOf(NavTab("edit", "メモ"), NavTab("photo_camera", "写真"), NavTab("mic", "音声"), NavTab("attach_file", "ファイル"), NavTab("event", "予定"))
        Lang.Ko -> listOf(NavTab("edit", "메모"), NavTab("photo_camera", "사진"), NavTab("mic", "오디오"), NavTab("attach_file", "파일"), NavTab("event", "일정"))
        Lang.Zh -> listOf(NavTab("edit", "备注"), NavTab("photo_camera", "照片"), NavTab("mic", "音频"), NavTab("attach_file", "文件"), NavTab("event", "日程"))
    }
    val splitMenuTabs: List<NavTab> = when (lang) {
        Lang.En -> listOf(NavTab("schedule_send", "Schedule send"), NavTab("save", "Save draft"), NavTab("share", "Share"))
        Lang.Ar -> listOf(NavTab("schedule_send", "جدولة الإرسال"), NavTab("save", "حفظ مسودة"), NavTab("share", "مشاركة"))
        Lang.Ru -> listOf(NavTab("schedule_send", "Отложенная отправка"), NavTab("save", "Сохранить черновик"), NavTab("share", "Поделиться"))
        Lang.Hi -> listOf(NavTab("schedule_send", "बाद में भेजें"), NavTab("save", "ड्राफ़्ट सहेजें"), NavTab("share", "साझा करें"))
        Lang.Ja -> listOf(NavTab("schedule_send", "後で送信"), NavTab("save", "下書きを保存"), NavTab("share", "共有"))
        Lang.Ko -> listOf(NavTab("schedule_send", "예약 전송"), NavTab("save", "임시 저장"), NavTab("share", "공유"))
        Lang.Zh -> listOf(NavTab("schedule_send", "定时发送"), NavTab("save", "保存草稿"), NavTab("share", "分享"))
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
        Variant.Filled -> t("Filled", "ممتلئ", "Заполненный")
        Variant.Tonal -> t("Tonal", "نغمي", "Тональный")
        Variant.Elevated -> t("Elevated", "مرتفع", "Приподнятый")
        Variant.Outlined -> t("Outlined", "محدّد", "Контурный")
        Variant.Text -> t("Text", "نصي", "Текстовый")
    }

    fun transitionLabel(move: Transition): String = when (move) {
        Transition.Slide -> t("Slide from the right", "انزلاق من اليمين", "Сдвиг справа")
        Transition.SlideLeft -> t("Slide from the left", "انزلاق من اليسار", "Сдвиг слева")
        Transition.SlideUp -> t("Slide up", "انزلاق من الأسفل", "Сдвиг снизу")
        Transition.SlideDown -> t("Slide down", "انزلاق من الأعلى", "Сдвиг сверху")
        Transition.Fade -> t("Fade", "تلاشٍ", "Затухание")
        Transition.Expand -> t("Expand", "توسّع", "Раскрытие")
        Transition.None -> t("No animation", "بدون حركة", "Без анимации")
    }

    /** the catalogue's own names in English; Hindi and Japanese read them through the same dictionary */
    private val englishKindLabels: Map<Kind, String> = mapOf(
        Kind.Box to "Box", Kind.BottomSheet to "Bottom Sheet", Kind.Button to "Button", Kind.IconButton to "Icon Button",
        Kind.Fab to "FAB", Kind.ExtendedFab to "Extended FAB", Kind.Chip to "Chip", Kind.TopAppBar to "Top App Bar",
        Kind.BottomNav to "Navigation Bar", Kind.NavRail to "Navigation Rail", Kind.SearchBar to "Search Bar", Kind.Card to "Card",
        Kind.ListItem to "List Item", Kind.Dialog to "Dialog", Kind.Snackbar to "Snackbar", Kind.TextField to "Text Field",
        Kind.Select to "Dropdown", Kind.Switch to "Switch", Kind.Checkbox to "Checkbox", Kind.Slider to "Slider",
        Kind.Text to "Text", Kind.Image to "Image", Kind.Camera to "Camera", Kind.Map to "Map", Kind.Divider to "Divider",
        Kind.LoadingIndicator to "Loading", Kind.LinearProgress to "Progress", Kind.CircularProgress to "Progress",
        Kind.SplitButton to "Split Button", Kind.FabMenu to "FAB Menu", Kind.Toolbar to "Toolbar", Kind.Tabs to "Tabs",
        Kind.Radio to "Radio Button", Kind.Carousel to "Carousel", Kind.DatePicker to "Date Picker", Kind.TimePicker to "Time Picker",
        Kind.Rating to "Rating", Kind.Quantity to "Quantity", Kind.Skeleton to "Loading Placeholder",
        Kind.Spacer to "Spacer", Kind.Accordion to "Accordion",
    )

    private val kindLabels: Map<Kind, String>
        get() = when (lang) {
            Lang.Hi -> englishKindLabels.mapValues { (_, v) -> hiStrings[v] ?: v }
            Lang.Ja -> englishKindLabels.mapValues { (_, v) -> jaStrings[v] ?: v }
            Lang.Ko -> englishKindLabels.mapValues { (_, v) -> koStrings[v] ?: v }
            Lang.Zh -> englishKindLabels.mapValues { (_, v) -> zhStrings[v] ?: v }
            Lang.Ar -> mapOf(
            Kind.Box to "صندوق", Kind.BottomSheet to "ورقة سفلية", Kind.Button to "زر", Kind.IconButton to "زر أيقونة",
            Kind.Fab to "زر عائم", Kind.ExtendedFab to "زر عائم ممتد", Kind.Chip to "شريحة", Kind.TopAppBar to "شريط علوي",
            Kind.BottomNav to "شريط تنقل", Kind.NavRail to "شريط جانبي", Kind.SearchBar to "شريط بحث", Kind.Card to "بطاقة",
            Kind.ListItem to "عنصر قائمة", Kind.Dialog to "حوار", Kind.Snackbar to "شريط تنبيه", Kind.TextField to "حقل نص",
            Kind.Select to "قائمة منسدلة", Kind.Switch to "مفتاح", Kind.Checkbox to "مربع اختيار", Kind.Slider to "منزلق",
            Kind.Text to "نص", Kind.Image to "صورة", Kind.Camera to "كاميرا", Kind.Map to "خريطة", Kind.Divider to "فاصل",
            Kind.LoadingIndicator to "مؤشر تحميل", Kind.LinearProgress to "تقدم", Kind.CircularProgress to "تقدم دائري",
            Kind.SplitButton to "زر منقسم", Kind.FabMenu to "قائمة الزر العائم", Kind.Toolbar to "شريط أدوات", Kind.Tabs to "تبويبات",
            Kind.Radio to "زر اختيار", Kind.Carousel to "عرض شرائح", Kind.DatePicker to "منتقي التاريخ", Kind.TimePicker to "منتقي الوقت",
        )
            Lang.En -> mapOf(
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
            Lang.Ru -> mapOf(
            Kind.Box to "Контейнер", Kind.BottomSheet to "Нижняя панель", Kind.Button to "Кнопка", Kind.IconButton to "Кнопка-значок",
            Kind.Fab to "Плавающая кнопка", Kind.ExtendedFab to "Расширенная плавающая кнопка", Kind.Chip to "Чип", Kind.TopAppBar to "Верхняя панель",
            Kind.BottomNav to "Панель навигации", Kind.NavRail to "Боковая навигация", Kind.SearchBar to "Строка поиска", Kind.Card to "Карточка",
            Kind.ListItem to "Элемент списка", Kind.Dialog to "Диалог", Kind.Snackbar to "Снекбар", Kind.TextField to "Текстовое поле",
            Kind.Select to "Выпадающий список", Kind.Switch to "Переключатель", Kind.Checkbox to "Флажок", Kind.Slider to "Ползунок",
            Kind.Text to "Текст", Kind.Image to "Изображение", Kind.Camera to "Камера", Kind.Map to "Карта", Kind.Divider to "Разделитель",
            Kind.LoadingIndicator to "Индикатор загрузки", Kind.LinearProgress to "Прогресс", Kind.CircularProgress to "Круговой прогресс",
            Kind.SplitButton to "Разделённая кнопка", Kind.FabMenu to "Меню плавающей кнопки", Kind.Toolbar to "Панель инструментов", Kind.Tabs to "Вкладки",
            Kind.Radio to "Переключатель-радио", Kind.Carousel to "Карусель", Kind.DatePicker to "Выбор даты", Kind.TimePicker to "Выбор времени",
        )
        }

    private val englishKindSupportings: Map<Kind, String> = mapOf(
                Kind.Card to "Supporting text goes here.",
                Kind.ListItem to "Subtext",
                Kind.Dialog to "Do you want to do this?",
                Kind.Snackbar to "Undo",
                Kind.TextField to "",
                Kind.Select to "",
    )

    private val kindSupportings: Map<Kind, String>
        get() = when (lang) {
            Lang.Hi -> englishKindSupportings.mapValues { (_, v) -> hiStrings[v] ?: v }
            Lang.Ja -> englishKindSupportings.mapValues { (_, v) -> jaStrings[v] ?: v }
            Lang.Ko -> englishKindSupportings.mapValues { (_, v) -> koStrings[v] ?: v }
            Lang.Zh -> englishKindSupportings.mapValues { (_, v) -> zhStrings[v] ?: v }
            Lang.En -> englishKindSupportings
            Lang.Ar -> mapOf(
                Kind.Card to "نص فرعي يشرح البطاقة.",
                Kind.ListItem to "نص فرعي",
                Kind.Dialog to "هل تريد تنفيذ هذا الإجراء؟",
                Kind.Snackbar to "تراجع",
                Kind.TextField to "",
                Kind.Select to "",
            )
            Lang.Ru -> mapOf(
                Kind.Card to "Здесь вспомогательный текст.",
                Kind.ListItem to "Подпись",
                Kind.Dialog to "Вы хотите это сделать?",
                Kind.Snackbar to "Отменить",
                Kind.TextField to "",
                Kind.Select to "",
            )
        }

    /* ---------- prompt generators' words ---------- */
    fun quote(s: String) = t("\"$s\"", "\u201C$s\u201D", "«$s»")

    /* ---------- settings, as cards ---------- */
    val languageBody = t("The language of the whole interface, applied at once.", "لغة الواجهة كلها، تُطبَّق فوراً.", "Язык всего интерфейса, применяется сразу.")
    val chooseLanguage = t("Choose a language", "اختر اللغة", "Выберите язык")
    val searchLanguages = t("Search languages", "ابحث في اللغات", "Поиск языков")
    val appearanceBody = t("The palette, light or dark, and the dynamic colour the device takes from its wallpaper.", "اللوحة والوضع الفاتح أو الداكن، واللون الديناميكي من خلفية الجهاز.", "Палитра, светлая или тёмная, и динамический цвет, который устройство берёт с обоев.")
    val followSystemLabel = t("Follow the system", "AT اتبع النظام", "Как в системе")
    val aiSectionBody = t("Your key, your endpoint, your model — each provider keeps its own.", "مفتاحك، ونقطتك، ونموذجك — ولكل مزوّد إعداداته المحفوظة.", "Ваш ключ, ваш адрес, ваша модель — у каждого провайдера свои.")
    val mcpSectionBody = t("Tool servers the assistant can reach, reading and writing only what you allow.", "خوادم أدوات يتصل بها المساعد، فتقرأ وتكتب ما تسمح به أنت.", "Серверы инструментов, доступные ассистенту: он читает и пишет только то, что вы разрешите.")
    val developerTitle = t("Developer: support and contact", "المطوّر: الدعم والتواصل", "Разработчик: поддержка и связь")
    val developerName = t("Mustafa Abu Muhammad", "مصطفى أبو محمد", "Мустафа Абу Мухаммад")
    val developerBody = t("A question, a bug, or an idea: from here.", "أسئلة، عطل، أو فكرة: من هنا.", "Вопрос, ошибка или идея — отсюда.")
    val contactEmail = t("Email", "البريد", "Эл. почта")
    val contactUpdates = t("Source Forging updates", "قناة التحديثات Source Forging", "Обновления Source Forging")
    val contactChannel = t("Telegram channel", "قناة تيليجرام", "Канал в Telegram")
    val contactGroup = t("Support group", "مجموعة الدعم", "Группа поддержки")
    val contactFacebook = t("Facebook", "فيسبوك", "Facebook")
    val contactShamCash = t("Sham Cash", "شام كاش", "Sham Cash")
    val copyAction = t("Copy", "نسخ", "Копировать")
    val openAction = t("Open", "فتح", "Открыть")

    /* ---------- the providers ---------- */
    val searchProviders = t("Search providers", "ابحث في المزوّدين", "Поиск провайдеров")
    val providerConnected = t("Connected", "متصل", "Подключено")
    val providerNotSet = t("Not set up", "غير مُعد", "Не настроено")
    val providerErrorState = t("Error", "خطأ", "Ошибка")
    val endpointLabel = t("Endpoint", "نقطة النهاية", "Адрес")
    val showKey = t("Show the key", "إظهار المفتاح", "Показать ключ")
    val hideKey = t("Hide the key", "إخفاء المفتاح", "Скрыть ключ")
    val pasteKey = t("Paste", "لصق", "Вставить")
    val resetEndpoint = t("Default endpoint", "الرابط الافتراضي", "Адрес по умолчанию")
    val advancedSettings = t("Advanced", "إعدادات متقدمة", "Дополнительно")
    val temperatureLabel = t("Temperature", "الحرارة", "Температура")
    val maxTokensLabel = t("Max tokens", "أقصى طول", "Максимум токенов")
    val timeoutLabel = t("Timeout (seconds)", "المهلة (ثانية)", "Тайм-аут (секунды)")
    val streamingLabel = t("Stream the answer", "البث المباشر", "Потоковый ответ")
    val streamingBody = t("Words appear as they are written instead of waiting for the end.", "تظهر الكلمات وهي تُكتب بدل انتظار النهاية.", "Слова появляются по мере написания, а не после завершения.")
    val systemPromptLabel = t("System instructions", "تعليمات النظام", "Системные инструкции")
    val modelsTitle = t("Models", "النماذج", "Модели")
    val fetchModels = t("Fetch models", "جلب النماذج", "Загрузить модели")
    val searchModels = t("Search models", "ابحث في النماذج", "Поиск моделей")
    val manualModel = t("Type a model name", "أدخل اسم النموذج يدوياً", "Введите название модели")
    val noModels = t("The provider returned no model", "لم يُرجع المزوّد أي نموذج", "Провайдер не вернул моделей")
    val contextLabel = t("Context", "السياق", "Контекст")
    val imagesLabel = t("Images", "صور", "Изображения")
    val toolsCapLabel = t("Tools", "أدوات", "Инструменты")
    val favoriteModels = t("Favourites", "المفضلة", "Избранное")
    val latencyLabel = t("Latency", "زمن الاستجابة", "Задержка")
    fun millisText(ms: Long) = t("$ms ms", "$ms مللي ثانية", "$ms мс")
    val keyNotNeeded = t("This provider needs no key", "هذا المزوّد لا يحتاج مفتاحاً", "Этому провайдеру ключ не нужен")
    val modelsNeedsEndpoint = t("Add the endpoint first", "أدخل نقطة النهاية أولاً", "Сначала добавьте адрес")

    /* ---------- MCP ---------- */
    val mcpTitle = t("MCP servers", "خوادم MCP", "Серверы MCP")
    val noServersYet = t("No servers yet. Add one so the assistant can use its tools.", "لا خوادم بعد. أضف خادماً ليعمل المساعد بأدواته.", "Серверов пока нет. Добавьте, чтобы ассистент использовал его инструменты.")
    val addServer = t("Add a server", "إضافة خادم", "Добавить сервер")
    val editServer = t("Edit the server", "تعديل الخادم", "Изменить сервер")
    val serverName = t("Name", "الاسم", "Название")
    val serverUrl = t("URL", "العنوان", "URL")
    val transportLabel = t("Transport", "النقل", "Транспорт")
    val transportHttp = t("Streamable HTTP", "Streamable HTTP", "Streamable HTTP")
    val transportSse = t("SSE (older servers)", "SSE (خوادم قديمة)", "SSE (старые серверы)")
    val authLabel = t("Authentication", "المصادقة", "Аутентификация")
    val authNone = t("None", "بلا", "Нет")
    val authBearer = t("Bearer", "Bearer", "Bearer")
    val authHeaders = t("Custom headers", "ترويسات مخصصة", "Свои заголовки")
    val authOauth = t("OAuth 2.1", "OAuth 2.1 (رمز)", "OAuth 2.1")
    val headersLabel = t("Headers", "الترويسات", "Заголовки")
    val headerName = t("Name", "الاسم", "Название")
    val headerValue = t("Value", "القيمة", "Значение")
    val addHeader = t("Add a header", "إضافة ترويسة", "Добавить заголовок")
    val oauthTokenUrl = t("Token URL", "رابط الرمز", "Адрес токена")
    val oauthClientId = t("Client ID", "معرّف العميل", "Client ID")
    val oauthClientSecret = t("Client secret", "سرّ العميل", "Client secret")
    val oauthScope = t("Scope", "النطاق", "Область")
    val oauthGetToken = t("Get a token", "جلب رمز", "Получить токен")
    val connectNow = t("Connect", "اتصال", "Подключить")
    val disconnectNow = t("Disconnect", "قطع", "Отключить")
    val statusOffline = t("Offline", "غير متصل", "Офлайн")
    val statusConnecting = t("Connecting…", "يتصل…", "Подключение…")
    val statusReady = t("Ready", "جاهز", "Готово")
    val statusFailed = t("Failed", "فشل", "Не удалось")
    val toolsLabel = t("Tools", "الأدوات", "Инструменты")
    val resourcesLabel = t("Resources", "الموارد", "Ресурсы")
    val promptsLabel = t("Prompts", "القوالب", "Запросы")
    val approveTool = t("Allow", "سماح", "Разрешить")
    val denyTool = t("Deny", "منع", "Запретить")
    val alwaysAllow = t("Always allow this tool", "اسمح دائماً بهذه الأداة", "Всегда разрешать этот инструмент")
    val mcpLog = t("Log", "السجل", "Журнал")
    val clearLog = t("Clear the log", "مسح السجل", "Очистить журнал")
    val noMcpLog = t("No calls yet", "لا استدعاءات بعد", "Вызовов пока нет")
    val serverSaved = t("Server saved", "حُفظ الخادم", "Сервер сохранён")
    val serverDeleted = t("Server deleted", "حُذف الخادم", "Сервер удалён")
    val needsApproval = t("Waiting for your approval", "ينتظر موافقتك", "Ожидание вашего разрешения")
    val toolRan = t("Tool ran", "نُفّذت الأداة", "Инструмент выполнен")
    val toolFailed = t("The tool failed", "فشلت الأداة", "Инструмент не сработал")
    val readResource = t("Read", "قراءة", "Чтение")
    val usePrompt = t("Use", "استخدام", "Использование")
    val enabledLabel = t("Enabled", "مفعّل", "Включено")
    val mcpToolsHint = t("Allowed tools travel with every message to the assistant.", "تُرسل الأدوات المسموح بها إلى المساعد مع كل رسالة.", "Разрешённые инструменты передаются с каждым сообщением ассистенту.")

    val promptScreenWord = t("screen", "شاشة", "экран")
    val promptSections = when (lang) {
        Lang.En -> PromptWordsEn
        Lang.Ar -> PromptWordsAr
        Lang.Ru -> PromptWordsRu
        Lang.Hi -> PromptWordsHi
        Lang.Ja -> PromptWordsJa
        Lang.Ko -> PromptWordsKo
        Lang.Zh -> PromptWordsZh
    }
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

val PromptWordsHi = PromptWords(
    colorHeading = "## रंग",
    themeHeading = "## आकृति, टाइप और गति",
    layoutHeading = "## स्क्रीन की संरचना",
    behaviorHeading = "## व्यवहार और नेविगेशन",
    styleHeading = "## घटकों पर टिप्पणियाँ",
    generalHeading = "## सामान्य मार्गदर्शन",
    empty = "स्क्रीन पर अभी कोई भाग नहीं रखा गया।",
    styleIntro = "इस्तेमाल किए गए घटकों के संदर्भ-नोट। संख्याएँ M3 Expressive की डिफ़ॉल्ट हैं; मानक घटकों का अपना व्यवहार अपनाएँ और सामग्री के अनुसार समायोजित करें।",
    loose = "वे भाग जो स्क्रीन से बाहर हैं (साझा टुकड़े या संदर्भ):",
    placementTop = "सामग्री ऊपर से नीचे जमाई गई है।",
    placementCenter = "सामग्री ऊर्ध्वाधर रूप से मध्य में है।",
    placementBottom = "सामग्री नीचे, नेविगेशन पट्टी के ऊपर टिकी है।",
    placementSpread = "पंक्तियाँ सामग्री-क्षेत्र में समान रूप से फैली हैं।",
)

val PromptWordsJa = PromptWords(
    colorHeading = "## 色",
    themeHeading = "## 形・書体・モーション",
    layoutHeading = "## 画面の構成",
    behaviorHeading = "## 動作とナビゲーション",
    styleHeading = "## コンポーネントの注記",
    generalHeading = "## 全体の指針",
    empty = "画面にはまだ何も配置されていません。",
    styleIntro = "使用したコンポーネントの参考メモ。数値は M3 Expressive の既定値です。標準コンポーネント本来の動作を使い、内容に合わせて調整してください。",
    loose = "画面の外にあるパーツ（共有部品や参照）:",
    placementTop = "本文は内容領域の上から積み上げられます。",
    placementCenter = "本文は内容領域の中央に置かれます。",
    placementBottom = "本文は内容領域の下端、ナビゲーションバーの上に固定されます。",
    placementSpread = "本文の行は内容領域に均等に配置されます。",
)

val PromptWordsRu = PromptWords(
    colorHeading = "## Цвета",
    themeHeading = "## Форма, шрифт и движение",
    layoutHeading = "## Структура экранов",
    behaviorHeading = "## Поведение и навигация",
    styleHeading = "## Заметки о компонентах",
    generalHeading = "## Общие указания",
    empty = "На экранах пока нет ни одного компонента.",
    styleIntro = "Справочные заметки по использованным компонентам. Числа — значения по умолчанию Material 3 Expressive; используйте собственное поведение стандартных компонентов и подстраивайте под содержимое.",
    loose = "Компоненты вне экранов (общие части или ссылки):",
    placementTop = "Содержимое укладывается сверху области содержимого.",
    placementCenter = "Содержимое центрируется по вертикали в области содержимого.",
    placementBottom = "Содержимое прижато к низу области содержимого, над панелью навигации.",
    placementSpread = "Строки содержимого распределяются равномерно по области содержимого.",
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

val PromptWordsKo = PromptWords(
    colorHeading = "## 색상",
    themeHeading = "## 모양, 글꼴, 움직임",
    layoutHeading = "## 화면 구성",
    behaviorHeading = "## 동작과 탐색",
    styleHeading = "## 구성 요소 참고",
    generalHeading = "## 일반 지침",
    empty = "아직 화면에 배치된 부품이 없습니다.",
    styleIntro = "사용한 구성 요소의 참고 사항입니다. 숫자는 M3 Expressive 기본값입니다. 표준 구성 요소의 고유 동작을 따르고 내용에 맞게 조정하세요.",
    loose = "화면 밖에 있는 부품(공용 조각이나 참조):",
    placementTop = "본문은 콘텐츠 영역 위쪽부터 쌓입니다.",
    placementCenter = "본문은 콘텐츠 영역의 세로 가운데에 놓입니다.",
    placementBottom = "본문은 콘텐츠 영역 아래, 내비게이션 바 위에 붙습니다.",
    placementSpread = "본문 행은 콘텐츠 영역에 고르게 퍼집니다.",
)

val PromptWordsZh = PromptWords(
    colorHeading = "## 颜色",
    themeHeading = "## 形状、字体与动效",
    layoutHeading = "## 界面结构",
    behaviorHeading = "## 行为与导航",
    styleHeading = "## 组件说明",
    generalHeading = "## 通用指引",
    empty = "界面上还没有放置任何组件。",
    styleIntro = "所用组件的参考说明。数字是 M3 Expressive 的默认值；请遵循标准组件自身的行为，并按内容调整。",
    loose = "位于界面之外的组件（共享片段或引用）：",
    placementTop = "正文从内容区顶部向下堆叠。",
    placementCenter = "正文在内容区中垂直居中。",
    placementBottom = "正文固定在内容区底部，位于导航栏之上。",
    placementSpread = "正文各行在内容区中均匀分布。",
)
