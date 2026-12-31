package ai.m3ecanvas.core

import kotlin.math.roundToInt

/* The prompt generator. Its shape follows lib/prompt.ts: the same section order, the same facts
 * (target, platform, colours by role, shape/type/motion, each screen's parts top to bottom, the
 * taps that lead between screens, the notes for the components used) and the same optional
 * guidance lines. Colours and measurements are read off the document, never invented. */

data class PromptOption(val key: String, val icon: String)

val PROMPT_OPTIONS = listOf(
    PromptOption("deliverable", "package_2"),
    PromptOption("tests", "science"),
    PromptOption("darkMode", "dark_mode"),
    PromptOption("languages", "translate"),
    PromptOption("offline", "cloud_off"),
)

fun promptOptionLabel(key: String, s: Strings): String = when (key) {
    "tests" -> s.promptOptionTests
    "darkMode" -> s.promptOptionDarkMode
    "languages" -> s.promptOptionLanguages
    "offline" -> s.promptOptionOffline
    else -> s.promptOptionDeliverable
}

private fun pick(lang: Lang, en: String, ar: String, ru: String): String = when (lang) {
    Lang.En -> en
    Lang.Ar -> ar
    Lang.Ru -> ru
    Lang.Hi -> hiStrings[en] ?: en
    Lang.Ja -> jaStrings[en] ?: en
    Lang.Ko -> koStrings[en] ?: en
    Lang.Zh -> zhStrings[en] ?: en
}

private fun sizeLabel(f: Frame, platform: String, lang: Lang): String {
    val (w, h) = frameSizeOf(f)
    if (isPhoneFrame(f)) return "$w×$h dp"
    val suffix = if (platform == "web") {
        pick(lang, " browser window", " نافذة متصفح", " окно браузера")
    } else {
        pick(lang, " landscape tablet", " تابلت أفقية", " альбомный планшет")
    }
    return "$w×$h dp" + suffix
}

fun buildPrompt(doc: Doc, s: Strings, lang: Lang): String {
    val th = doc.themeOrDefault
    val pal = paletteOf(doc.paletteKey, doc.customPalette, th)
    val platform = doc.platform
    val phone = doc.frame == "phone"
    val frames = if (phone) doc.frames else emptyList()
    val widths = estimatedWidths(doc.groups, th.emphasized)
    val words = s.promptSections
    val q = { v: String -> s.quote(v) }
    val out = mutableListOf<String>()

    val title = doc.title.trim().ifEmpty { if (frames.size > 1) s.t("this app", "هذا التطبيق", "это приложение") else s.t("this screen", "هذه الشاشة", "этот экран") }
    out += pick(
        lang,
        "Build this with Material 3 Expressive: $title." + (if (doc.brief.isNotBlank()) " ${doc.brief.trim()}" else ""),
        "صمّم هذا بـ Material 3 Expressive: ${q(title)}." + (if (doc.brief.isNotBlank()) " ${doc.brief.trim()}" else ""),
        "Сделай это в Material 3 Expressive: $title." + (if (doc.brief.isNotBlank()) " ${doc.brief.trim()}" else ""),
    )

    val viewport = when {
        frames.isEmpty() -> "free"
        frames.all { isPhoneFrame(it) } -> "phone"
        frames.none { isPhoneFrame(it) } -> "desktop"
        else -> "mixed"
    }
    val target = when (viewport) {
        "phone" -> pick(lang, "a portrait phone screen (412×892dp)", "شاشة هاتف عمودية (412×892dp)", "портретный экран телефона (412×892dp)")
        "desktop" -> pick(
            lang,
            "a ${if (platform == "web") "desktop browser window" else "landscape tablet"} (1280×800dp)",
            "شاشة ${if (platform == "web") "متصفح سطح مكتب" else "تابلت أفقية"} (1280×800dp)",
            "${if (platform == "web") "окно браузера на компьютере" else "альбомный планшет"} (1280×800dp)",
        )
        "mixed" -> pick(
            lang,
            "a portrait phone (412×892) and a ${if (platform == "web") "desktop browser" else "landscape tablet"} (1280×800), with same-named screens responsive",
            "هاتف عمودي 412×892 وشاشة ${if (platform == "web") "متصفح" else "تابلت"} 1280×800، والشاشات المتشابهة في الاسم هي الشاشة نفسها بعرضين",
            "портретный телефон (412×892) и ${if (platform == "web") "окно браузера" else "альбомный планшет"} (1280×800); экраны с одинаковым именем — один экран в двух ширинах",
        )
        else -> pick(lang, "a free-form layout", "تخطيط حر", "свободный макет")
    }
    val mode = if (th.bothModes) {
        pick(lang, "supporting both light and dark mode, following the system setting", "مع دعم الوضعين الفاتح والداكن واتباع إعداد النظام", "с поддержкой светлой и тёмной темы и следованием настройке системы")
    } else if (th.dark) {
        pick(lang, "in dark mode only", "في الوضع الداكن فقط", "только в тёмной теме")
    } else {
        pick(lang, "in light mode only", "في الوضع الفاتح فقط", "только в светлой теме")
    }
    out += when (lang) {
        Lang.Ar -> "الهدف: $target، $mode."
        Lang.Ru -> "Цель: $target, $mode."
        Lang.En -> "Target: $target, $mode."
        Lang.Hi -> "लक्ष्य: $target, $mode."
        Lang.Ja -> "対象: $target、$mode。"
        Lang.Ko -> "목표: $target, $mode."
        Lang.Zh -> "目标：$target，$mode。"
    }
    out += if (platform == "web") {
        pick(lang, "Implement it as a web app that runs in the browser.", "نفّذه كتطبيق ويب يعمل في المتصفح.", "Сделай это веб-приложением, которое работает в браузере.")
    } else {
        pick(lang, "Implement it as a native Android app (Kotlin + Jetpack Compose + Material 3).", "نفّذه كتطبيق أندرويد أصلي (Kotlin + Jetpack Compose + Material 3).", "Сделай это нативным приложением Android (Kotlin + Jetpack Compose + Material 3).")
    }
    out += pick(
        lang,
        "The screen layout below is a sketch that carries the intent, not a finished specification. Do not copy it as a static picture; make it a real, usable app with the functions this kind of product normally needs.",
        "التخطيط أدناه رسم تقريبي ينقل النية وليس مواصفة نهائية. لا تنسخه كلوحة ثابتة؛ اكتب تطبيقاً حقيقياً يعمل بالوظائف المعتادة لهذا النوع من المنتجات.",
        "Схема экранов ниже передаёт замысел, а не готовую спецификацию. Не копируй её как статичную картинку; сделай настоящее работающее приложение с функциями, которые обычно нужны такому продукту.",
    )

    out += ""
    out += words.colorHeading
    if (doc.dynamicColor) {
        out += if (platform == "web") {
            pick(
                lang,
                "Use dynamic color: where the browser or OS offers the user's accent color, generate the Material 3 scheme from it; otherwise fall back to the colors below.",
                "استخدم الألوان الديناميكية: إن قدّم المتصفح أو النظام لوناً مميزاً للمستخدم فولّد منه لوحة Material 3، وإلا فاستخدم الألوان أدناه كبديل.",
                "Используй динамический цвет: если браузер или система даёт акцентный цвет пользователя, построй из него схему Material 3, иначе возьми цвета ниже как запасные.",
            )
        } else {
            pick(
                lang,
                "Use dynamic color: on Android 12+ apply the scheme generated from the user's wallpaper (dynamicLightColorScheme / dynamicDarkColorScheme), and fall back to the colors below where it is unavailable.",
                "استخدم الألوان الديناميكية: على أندرويد 12+ طبّق المخطط المولّد من خلفية المستخدم (dynamicLightColorScheme / dynamicDarkColorScheme)، وعلى الأجهزة غير المدعومة استخدم الألوان أدناه بديلاً.",
                "Используй динамический цвет: на Android 12+ примени схему, созданную из обоев пользователя (dynamicLightColorScheme / dynamicDarkColorScheme), а на неподдерживаемых устройствах возьми цвета ниже.",
            )
        }
    }
    val schemeName = if (th.bothModes) {
        pick(lang, "light and dark", "الفاتح والداكن", "светлой и тёмной")
    } else if (th.dark) {
        pick(lang, "dark", "الداكن", "тёмной")
    } else {
        pick(lang, "light", "الفاتح", "светлой")
    }
    val contrastNote = if (th.contrast == ColorScience.Contrast.Standard) {
        ""
    } else {
        val level = if (th.contrast == ColorScience.Contrast.High) {
            pick(lang, "high", "عالٍ", "высокий")
        } else {
            pick(lang, "medium", "متوسط", "средний")
        }
        pick(lang, " ($level contrast)", " (تباين $level)", " (контраст: $level)")
    }
    out += when (lang) {
        Lang.Ar -> "اللوحة ${pal.label}. اضبط الأدوار التالية في مخطط Material 3 $schemeName$contrastNote، وكل ألوان الواجهة تُقرأ من هذه الأدوار:"
        Lang.Ru -> "Тема — ${pal.label}. Задай эти роли в $schemeName схеме Material 3$contrastNote, и читай все цвета интерфейса из этих ролей:"
        Lang.En -> "The theme is ${pal.label}. Set these roles in the $schemeName Material 3 scheme$contrastNote, and read every color in the UI from these roles:"
        Lang.Hi -> "थीम ${pal.label} है। इन भूमिकाओं को $schemeName Material 3 स्कीम$contrastNote में सेट करें, और इंटरफ़ेस का हर रंग इन्हीं भूमिकाओं से पढ़ें:"
        Lang.Ja -> "テーマは ${pal.label} です。これらのロールを $schemeName の Material 3 スキーム$contrastNote に設定し、UI のすべての色をこのロールから取ってください："
        Lang.Ko -> "테마는 ${pal.label}입니다. 다음 역할을 $schemeName Material 3 배색$contrastNote 에 설정하고, UI의 모든 색을 이 역할에서 가져오세요:"
        Lang.Zh -> "主题为 ${pal.label}。在 $schemeName Material 3 配色$contrastNote 中设置以下角色，并让界面中的所有颜色都取自这些角色："
    }
    val roles = listOf(
        "primary" to pal.primary, "onPrimary" to pal.onPrimary, "primaryContainer" to pal.primaryContainer,
        "onPrimaryContainer" to pal.onPrimaryContainer, "secondary" to pal.secondary,
        "secondaryContainer" to pal.secondaryContainer, "onSecondaryContainer" to pal.onSecondaryContainer,
        "tertiaryContainer" to pal.tertiaryContainer, "onTertiaryContainer" to pal.onTertiaryContainer,
        "surface" to pal.surface, "surfaceContainerLow" to pal.surfaceContainerLow,
        "surfaceContainer" to pal.surfaceContainer, "surfaceContainerHigh" to pal.surfaceContainerHigh,
        "surfaceContainerHighest" to pal.surfaceContainerHighest, "onSurface" to pal.onSurface,
        "onSurfaceVariant" to pal.onSurfaceVariant, "outline" to pal.outline,
        "outlineVariant" to pal.outlineVariant, "inverseSurface" to pal.inverseSurface,
        "inverseOnSurface" to pal.inverseOnSurface, "error" to pal.error, "onError" to pal.onError,
        "errorContainer" to pal.errorContainer, "onErrorContainer" to pal.onErrorContainer,
    )
    for ((role, hex) in roles) out += "- $role $hex"

    out += ""
    out += words.themeHeading
    val shapeWord = when (th.shape) {
        ShapeScale.Square -> pick(lang, "square (sharp corners)", "مربع (زوايا حادة)", "прямая (острые углы)")
        ShapeScale.Rounded -> pick(lang, "rounded (the default)", "دائري (الافتراضي)", "скруглённая (по умолчанию)")
        ShapeScale.Full -> pick(lang, "full (pill-like)", "كامل الاستدارة", "полная (как пилюля)")
    }
    out += pick(lang, "- Shape: ", "- الشكل: ", "- Форма: ") + shapeWord
    val emphasis = if (th.emphasized) {
        pick(lang, ", with the heavier M3 Expressive weights on headings and labels", "، بأوزان M3 Expressive المؤكدة للعناوين والأزرار", ", с более тяжёлыми начертаниями M3 Expressive для заголовков и надписей")
    } else {
        ""
    }
    out += pick(lang, "- Type: ", "- الخطوط: ", "- Шрифт: ") + fontLabel(th.font, lang) + emphasis
    val motionWord = if (th.motion == MotionScheme.Expressive) {
        pick(lang, "expressive (faster, longer springs)", "تعبيرية (نوابض أسرع وأبعد مدى)", "выразительное (более быстрые и далёкие пружины)")
    } else {
        pick(lang, "standard (0.2, 0, 0, 1 easing)", "قياسية (منحنيات 0.2, 0, 0, 1)", "стандартное (кривая 0.2, 0, 0, 1)")
    }
    out += pick(lang, "- Motion: ", "- الحركة: ", "- Движение: ") + motionWord

    out += ""
    out += words.layoutHeading
    val groupsByFrame = mutableMapOf<String, MutableList<Group>>()
    val loose = mutableListOf<Group>()
    for (g in doc.groups) {
        val f = frameOfGroup(g, frames, widths)
        if (f != null && frames.any { it.id == f.id }) groupsByFrame.getOrPut(f.id) { mutableListOf() } += g else loose += g
    }
    if (doc.groups.isEmpty()) {
        out += words.empty
    } else if (frames.isNotEmpty()) {
        if (frames.size > 1) {
            out += pick(
                lang,
                "Screens (${frames.size}): ${frames.joinToString(", ") { q(it.name) }}.",
                "الشاشات (${frames.size}): ${frames.joinToString("، ") { q(it.name) }}.",
                "Экраны (${frames.size}): ${frames.joinToString(", ") { q(it.name) }}.",
            )
        }
        frames.forEach { f ->
            val gs = (groupsByFrame[f.id] ?: mutableListOf()).sortedBy { groupBounds(it, widths).t }
            out += ""
            val background = if (f.bg != null && f.bg != "surface") {
                pick(lang, ", background ${f.bg}", "، الخلفية ${f.bg}", ", фон ${f.bg}")
            } else {
                ""
            }
            out += "${q(f.name)} — ${sizeLabel(f, platform, lang)}" + background + ":"
            when (f.place ?: "top") {
                "center" -> out += words.placementCenter
                "bottom" -> out += words.placementBottom
                "spread" -> out += words.placementSpread
                else -> out += words.placementTop
            }
            if (scrollsOf(f)) {
                out += pick(
                    lang,
                    "The screen runs ${frameLengthOf(f)}dp, longer than the ${frameSizeOf(f).second}dp shown, so the body scrolls; bars and floating parts stay pinned.",
                    "طول الشاشة ${frameLengthOf(f)}dp أطول من ${frameSizeOf(f).second}dp الظاهرة، لذا يتمرر المحتوى؛ الأشرطة والعناصر العائمة تثبت في مواضعها.",
                    "Экран длиной ${frameLengthOf(f)}dp, длиннее видимых ${frameSizeOf(f).second}dp, поэтому содержимое прокручивается; панели и плавающие элементы остаются на месте.",
                )
            }
            if (gs.isEmpty()) out += pick(lang, "No parts yet.", "لا مكوّنات بعد.", "Компонентов пока нет.")
            for (g in gs) {
                val bb = groupBounds(g, widths)
                if (g.items.size > 1) {
                    out += pick(
                        lang,
                        "  a ${if (g.axis == ShapeAxis.X) "row" else "column"} of ${g.items.size} parts:",
                        "  صف/عمود يتضمن ${g.items.size} مكوّنات:",
                        "  ${if (g.axis == ShapeAxis.X) "строка" else "столбец"} из ${g.items.size} компонентов:",
                    )
                }
                for ((i, it) in g.items.withIndex()) {
                    val (w, h) = sizeOf(it, widths)
                    val at = if (g.items.size > 1) "" else pick(lang, " at (${bb.l - f.x}, ${bb.t - f.y})", " عند (${bb.l - f.x}, ${bb.t - f.y})", " в точке (${bb.l - f.x}, ${bb.t - f.y})")
                    out += "  - " + describe(it, w, h, widths, th, s, lang) + at
                }
            }
        }
    }
    if (loose.isNotEmpty()) {
        out += ""
        out += words.loose
        loose.forEach { g -> g.items.forEach { it -> out += "- " + describe(it, 0, 0, widths, th, s, lang) } }
    }

    out += ""
    out += words.behaviorHeading
    val links = mutableListOf<String>()
    for (g in doc.groups) for (it in g.items) {
        val acts = buildMap {
            it.action?.let { a -> put("tap", a) }
            putAll(it.actions)
        }
        for ((slot, a) in acts) {
            val target = when (a.to) {
                "back" -> pick(lang, "returning to the previous screen", "الرجوع إلى الشاشة السابقة", "возврат на предыдущий экран")
                "link" -> pick(lang, "opening a link", "فتح رابط", "открытие ссылки")
                else -> frames.firstOrNull { f -> f.id == a.to }?.let { f -> q(f.name) } ?: a.to
            }
            val from = frames.firstOrNull { f -> frameOfGroup(g, frames, widths)?.id == f.id }?.let { q(it.name) } ?: q(s.screenWord)
            val head = it.kind.specName + (it.label.takeIf { l -> l.isNotBlank() }?.let { l -> " ${q(l)}" } ?: "")
            val move = s.transitionLabel(a.transition).lowercase()
            links += pick(
                lang,
                "- $head: on tap, $move, leading to $target",
                "- $head ← $move، إلى $target",
                "- $head: по нажатию $move, ведёт к $target",
            )
        }
        if (it.kind == Kind.Chip || it.kind == Kind.Switch || it.kind == Kind.Checkbox || it.kind == Kind.Radio) {
            links += pick(
                lang,
                "- ${it.label}: starts ${if (it.checked) "selected" else "unselected"} and toggles in place.",
                "- ${it.label}: يبدأ ${if (it.checked) "محدداً" else "غير محدد"} ويتفاعل محلياً.",
                "- ${it.label}: начинается ${if (it.checked) "выбранным" else "невыбранным"} и переключается на месте.",
            )
        }
        if (it.kind == Kind.Tabs || it.kind == Kind.BottomNav || it.kind == Kind.NavRail || it.kind == Kind.Carousel) {
            val labels = if (it.kind == Kind.Carousel) carouselCardsOf(it).map { c -> c.label } else it.tabs.map { t -> t.label }
            if (labels.any { l -> l.isNotBlank() }) {
                links += pick(
                    lang,
                    "- ${it.kind.specName}: entries ${labels.filter { it.isNotBlank() }.joinToString(", ") { l -> q(l) }}.",
                    "- ${it.kind.specName}: العناصر ${labels.filter { l -> l.isNotBlank() }.joinToString("، ") { q(it) }}.",
                    "- ${it.kind.specName}: элементы ${labels.filter { it.isNotBlank() }.joinToString(", ") { l -> q(l) }}.",
                )
            }
        }
    }
    if (links.isEmpty()) {
        out += pick(lang, "- No taps lead between screens in this design.", "- لا تنقل بين الشاشات في هذا التصميم.", "- В этом дизайне нет переходов между экранами.")
    }
    else out += links

    val kindsUsed = mutableListOf<Kind>()
    doc.groups.forEach { g -> g.items.forEach { if (it.kind !in kindsUsed) kindsUsed += it.kind } }
    if (kindsUsed.isNotEmpty()) {
        out += ""
        out += words.styleHeading
        out += words.styleIntro
        kindsUsed.forEach { k -> out += styleNote(k, s, lang) }
    }

    out += ""
    out += words.generalHeading
    val chosen = doc.promptOptions ?: listOf("deliverable")
    out += when (lang) {
        Lang.Ar -> listOf(
            "- استخدم مكوّنات Material 3 القياسية حيث أمكن، وأضف حركة عند التنقل بين الشاشات.",
            "- اجعل كل هدف لمس 48dp على الأقل، واحترم WindowInsets مرة واحدة: لا محتوى تحت شريط الحالة أو شريط التنقل أو لوحة المفاتيح.",
            "- في الوضع العمودي استخدم الأوراق السفلية للوحات، وفي الأفقية والتابلت ثلاثة أعمدة.",
        )
        Lang.Ru -> listOf(
            "- Используй стандартные компоненты Material 3 везде, где они подходят, и анимируй переходы между экранами.",
            "- Держи каждый элемент нажатия не меньше 48dp и обработай WindowInsets один раз: ничего под строкой состояния, панелью навигации или клавиатурой.",
            "- В портретной ориентации панели — это нижние листы; в альбомной и на планшетах — три колонки.",
        )
        Lang.En -> listOf(
            "- Use the standard Material 3 components wherever they fit, and animate the moves between screens.",
            "- Keep every tap target at least 48dp, and handle WindowInsets once: nothing under the status bar, the navigation bar or the keyboard.",
            "- In portrait, panels are bottom sheets; in landscape and on tablets, three columns.",
        )
        Lang.Hi -> listOf(
            "- जहाँ संभव हो मानक Material 3 घटक इस्तेमाल करें, और स्क्रीन बदलते समय गति जोड़ें।",
            "- हर लक्ष्य कम से कम 48dp रखें, और WindowInsets का एक ही बार सम्मान करें: स्टेटस बार, नेविगेशन बार या कीबोर्ड के नीचे कोई सामग्री नहीं।",
            "- खड़े मोड में पैनल के लिए निचली शीट इस्तेमाल करें, और आड़े मोड व टैबलेट में तीन कॉलम।",
        )
        Lang.Ja -> listOf(
            "- 可能なところでは標準の Material 3 コンポーネントを使い、画面遷移にはモーションを付けます。",
            "- すべてのタップ領域は 48dp 以上にし、WindowInsets は一度だけ扱います：ステータスバー、ナビゲーションバー、キーボードの下に内容を置きません。",
            "- 縦向きではパネルをボトムシートに、横向きとタブレットでは 3 列にします。",
        )
        Lang.Ko -> listOf(
            "- 가능한 곳에서는 표준 Material 3 구성 요소를 사용하고, 화면 전환에 모션을 넣으세요.",
            "- 모든 탭 영역을 48dp 이상으로 유지하고 WindowInsets는 한 번만 처리하세요: 상태 표시줄, 내비게이션 바, 키보드 아래에 내용을 두지 않습니다.",
            "- 세로에서는 패널을 하단 시트로, 가로와 태블릿에서는 3열로 배치하세요.",
        )
        Lang.Zh -> listOf(
            "- 在合适的地方使用标准 Material 3 组件，并为界面切换加入动效。",
            "- 每个点击目标至少 48dp，并且只处理一次 WindowInsets：内容不放在状态栏、导航栏或键盘下方。",
            "- 竖屏时面板用底部工作表，横屏和平板时用三列。",
        )
    }
    if ("deliverable" in chosen) {
        out += pick(
            lang,
            "Do not verify ${if (platform == "web") "in a browser" else "on an emulator or a device"}. When the implementation is done, deliver ${if (platform == "web") "the production build output" else "a signed release APK"}.",
            "لا حاجة للتحقق ${if (platform == "web") "في المتصفح" else "على محاكٍ أو جهاز"}. عند الانتهاء قدّم ${if (platform == "web") "خرج production build" else "APK إصدار موقّعاً"} كتسليم.",
            "Проверка не нужна ${if (platform == "web") "в браузере" else "на эмуляторе или устройстве"}. Когда всё готово, отдай ${if (platform == "web") "результат production-сборки" else "подписанный релизный APK"}.",
        )
    }
    if ("tests" in chosen) {
        out += pick(lang, "Write unit tests for the main logic and hand it over with all of them passing.", "اكتب اختبارات وحدات للمنطق الأساسي وسلّمها وهي كلها ناجحة.", "Напиши модульные тесты для основной логики и передай работу со всеми проходящими тестами.")
    }
    if ("darkMode" in chosen) {
        out += pick(lang, "Support both the light and dark schemes, following the system setting.", "ادعم الوضعين الفاتح والداكن واتبع إعداد النظام.", "Поддержи светлую и тёмную схемы, следуя настройке системы.")
    }
    if ("languages" in chosen) {
        out += pick(lang, "Provide the UI text in both Arabic and English, following the device language, with RTL support.", "وفّر نصوص الواجهة بالعربية والإنجليزية واتبع لغة الجهاز، مع دعم RTL.", "Дай тексты интерфейса на арабском и английском, следуя языку устройства, с поддержкой RTL.")
    }
    if ("offline" in chosen) {
        out += pick(lang, "Keep the main features usable offline, syncing when the network returns if needed.", "أبقِ الوظائف الأساسية تعمل دون شبكة، وزامن عند عودتها إن لزم.", "Сохрани основные функции работающими без сети и синхронизируй при её появлении, если нужно.")
    }

    return out.joinToString("\n")
}

private fun fontLabel(f: FontKey, lang: Lang) = when (f) {
    FontKey.Roboto -> "Roboto"
    FontKey.RobotoFlex -> "Roboto Flex"
    FontKey.RobotoSerif -> "Roboto Serif"
    FontKey.System -> pick(lang, "the system font", "خط النظام", "системный шрифт")
    else -> BundledFonts.labelOf(f)
}

private fun describe(it: Item, w: Int, h: Int, widths: Map<String, Int>, th: Theme, s: Strings, lang: Lang): String {
    val k = it.kind
    val label = it.label.trim()
    val variant = s.variantLabel(it.variant).lowercase()
    val size = if (w > 0 && h > 0) "$w×$h dp" else ""
    val sb = StringBuilder()
    sb.append(s.kindLabel(k) ?: spec(k).label)
    if (label.isNotBlank()) sb.append(" ${s.quote(label)}")
    if (it.supporting?.isNotBlank() == true) {
        sb.append(pick(lang, " with supporting text ${s.quote(it.supporting)}", " مع نص فرعي ${s.quote(it.supporting)}", " с вспомогательным текстом ${s.quote(it.supporting)}"))
    }
    if (it.icon != null) sb.append(pick(lang, ", icon ${it.icon}", "، أيقونة ${it.icon}", ", значок ${it.icon}"))
    if (it.icon2 != null) sb.append(pick(lang, ", trailing icon ${it.icon2}", "، وأيقونة نهاية ${it.icon2}", ", и значок в конце ${it.icon2}"))
    if (k in listOf(Kind.Button, Kind.IconButton, Kind.Chip, Kind.Fab, Kind.ExtendedFab, Kind.Card, Kind.TextField, Kind.Select, Kind.SearchBar, Kind.SplitButton, Kind.FabMenu, Kind.Toolbar) && it.variant != Variant.Filled) {
        sb.append(", $variant")
    }
    if (size.isNotEmpty()) sb.append(", $size")
    if (it.size != null && k == Kind.Text) sb.append(pick(lang, ", font size ${it.size}", "، حجم الخط ${it.size}", ", размер шрифта ${it.size}"))
    if (it.checked && k !in listOf(Kind.Switch)) sb.append(pick(lang, ", selected", "، محدد", ", выбран"))
    if (it.checked && k == Kind.Switch) sb.append(pick(lang, ", on", "، مفعّل", ", включён"))
    if (it.value != null && (k == Kind.Slider || k == Kind.LinearProgress || k == Kind.CircularProgress)) sb.append(", value ${it.value}%")
    if (it.wavy && (k == Kind.LinearProgress || k == Kind.CircularProgress)) {
        sb.append(pick(lang, ", wavy track", "، مسار متموج", ", волнистый трек"))
    }
    if (k == Kind.Tabs || k == Kind.BottomNav || k == Kind.NavRail) {
        val labels = it.tabs.map { t -> t.label }.filter { l -> l.isNotBlank() }
        if (labels.isNotEmpty()) {
            sb.append(pick(lang, ", tabs ", "، التبويبات ", ", вкладки ") + labels.joinToString(pick(lang, ", ", "، ", ", ")) { l -> s.quote(l) })
        }
    }
    if (k == Kind.Carousel) sb.append(pick(lang, ", ${carouselCountOf(it)} cards", "، بطاقات ${carouselCountOf(it)}", ", карточек ${carouselCountOf(it)}"))
    if (k == Kind.Card && it.noImage) sb.append(pick(lang, ", no image", "، بدون صورة", ", без изображения"))
    val r = it.radiiOr
    if (r.tl > 0 && k !in listOf(Kind.Button, Kind.Chip, Kind.IconButton, Kind.Fab, Kind.ExtendedFab, Kind.ListItem)) {
        sb.append(pick(lang, ", ${r.tl}dp corners", "، زوايا ${r.tl}dp", ", углы ${r.tl}dp"))
    }
    if (it.fill != null) sb.append(pick(lang, ", fill ${it.fill}", "، تعبئة ${it.fill}", ", заливка ${it.fill}"))
    return sb.toString()
}

private fun styleNote(k: Kind, s: Strings, lang: Lang): String {
    val sp = spec(k)
    val note = when (k) {
        Kind.Button -> pick(
            lang,
            "The button stands 56dp tall (M), or 40dp (S) / 96dp (L); 24dp side padding, full corners, a 24dp icon with an 8dp gap.",
            "ارتفاع الزر القياسي 56dp (M) أو 40dp (S) أو 96dp (L)، حشو أفقي 24dp، زوايا كاملة، أيقونة 24dp بفجوة 8dp.",
            "Стандартная кнопка высотой 56dp (M), или 40dp (S) / 96dp (L); боковые отступы 24dp, полные скругления, значок 24dp с зазором 8dp.",
        )
        Kind.IconButton -> pick(
            lang,
            "A round icon button 48dp across, at least a 48dp tap target, with a 24dp icon.",
            "زر أيقونة دائري 48dp، هدف لمس 48dp على الأقل، أيقونة 24dp.",
            "Круглая кнопка-значок 48dp в диаметре, цель нажатия не меньше 48dp, значок 24dp.",
        )
        Kind.Chip -> pick(
            lang,
            "The chip is 32dp tall with 16dp padding, 8dp corners, and an 18dp icon when selected.",
            "الشريحة 32dp ارتفاعاً و16dp حشواً، زوايا 8dp، وأيقونة 18dp عند التحديد.",
            "Чип высотой 32dp с отступом 16dp, скругления 8dp и значок 18dp при выборе.",
        )
        Kind.Fab -> pick(
            lang,
            "A 56dp FAB with 16dp corners (sizes 40/56/96 take 12/16/28dp corners).",
            "زر عائم 56dp بزوايا 16dp (المقاسات 40/56/96 بزوايا 12/16/28).",
            "Плавающая кнопка 56dp со скруглением 16dp (размеры 40/56/96 берут скругления 12/16/28dp).",
        )
        Kind.ExtendedFab -> pick(
            lang,
            "An extended FAB 56dp tall, 20dp padding, a 24dp icon and a 12dp gap.",
            "زر عائم ممتد بارتفاع 56dp، حشو 20dp، أيقونة 24dp، فجوة 12dp.",
            "Расширенная плавающая кнопка высотой 56dp, отступ 20dp, значок 24dp и зазор 12dp.",
        )
        Kind.TopAppBar -> pick(
            lang,
            "A small top app bar is 64dp (medium 112, large 152), plus the status-bar inset.",
            "شريط علوي صغير 64dp (متوسط 112، كبير 152)، يضاف إليه ارتفاع شريط الحالة.",
            "Малая верхняя панель — 64dp (средняя 112, большая 152), плюс отступ строки состояния.",
        )
        Kind.BottomNav -> pick(
            lang,
            "A navigation bar 80dp tall above the gesture area, with a filled indicator on the selected destination.",
            "شريط تنقل 80dp فوق منطقة الإيماءات، مؤشر ممتلئ للمدخل المحدد.",
            "Панель навигации высотой 80dp над областью жестов, с заполненным индикатором выбранного пункта.",
        )
        Kind.NavRail -> pick(
            lang,
            "A navigation rail 80dp wide, a 56×32 indicator, 12dp between destinations.",
            "شريط جانبي 80dp، مؤشر 56×32، وفجوة 12dp بين المداخل.",
            "Боковая панель шириной 80dp, индикатор 56×32, зазор 12dp между пунктами.",
        )
        Kind.SearchBar -> pick(
            lang,
            "A search bar 56dp tall with 28dp corners, a search icon at the start and a mic at the end.",
            "شريط بحث 56dp بزوايا 28dp، وأيقونة بحث ثم ميكروفون.",
            "Строка поиска высотой 56dp со скруглением 28dp, значок поиска в начале и микрофон в конце.",
        )
        Kind.Card -> pick(
            lang,
            "A card with 20dp corners, an image on top and text below, 16dp padding.",
            "بطاقة بزوايا 20dp، صورة في الأعلى ونص تحتها، وحشو 16dp.",
            "Карточка со скруглением 20dp, изображение сверху и текст под ним, отступ 16dp.",
        )
        Kind.ListItem -> pick(
            lang,
            "A list item 72dp tall with full corners, a 40dp leading icon in a circle, a headline and supporting text.",
            "عنصر قائمة 72dp بزوايا كاملة، أيقونة أمامية في دائرة 40dp، ونص أساسي وفرعي.",
            "Элемент списка высотой 72dp с полными скруглениями, ведущий значок в круге 40dp, основной и вспомогательный текст.",
        )
        Kind.BottomSheet -> pick(
            lang,
            "A bottom sheet: a 32×4dp drag handle at the top, 28dp top corners, and its bottom flush with the edge.",
            "ورقة سفلية: مقبض سحب 32×4dp أعلاها، زوايا عليا 28dp، وأسفلها ملتصق بالحافة.",
            "Нижний лист: ручка перетаскивания 32×4dp сверху, верхние скругления 28dp, низ прижат к краю.",
        )
        Kind.TextField -> pick(
            lang,
            "A text field 56dp tall with 16dp corners, a floating or leading label and an optional icon.",
            "حقل نص 56dp بزوايا 16dp، تسمية داخلية أو أعلى الحقل، وأيقونة اختيارية.",
            "Текстовое поле высотой 56dp со скруглением 16dp, плавающая или ведущая подпись и необязательный значок.",
        )
        Kind.Switch -> pick(
            lang,
            "A switch 52×32dp with its label at the start, and a filled thumb when on.",
            "مفتاح 52×32dp مع تسمية على اليسار، وحالة تشغيل بمؤشر ممتلئ.",
            "Переключатель 52×32dp с подписью в начале и заполненным ползунком во включённом состоянии.",
        )
        Kind.Slider -> pick(
            lang,
            "A slider 44dp tall, a 4dp track, a 20dp handle, starting at 40%.",
            "منزلق 44dp، مسار 4dp، مقبض 20dp، وقيمة ابتدائية 40%.",
            "Ползунок высотой 44dp, трек 4dp, ручка 20dp, начальное значение 40%.",
        )
        Kind.LinearProgress -> pick(
            lang,
            "A progress bar with a 4dp track (8dp thick variant), and a wavy track where the expressive style fits.",
            "شريط تقدم 4dp (سميك 8dp)، ومسار متموج حيث يناسب التعبيري.",
            "Полоса прогресса с треком 4dp (толстый вариант 8dp) и волнистым треком там, где подходит выразительный стиль.",
        )
        Kind.Dialog -> pick(
            lang,
            "A dialog 312dp wide with 28dp corners, a title, body text and two buttons at the end.",
            "حوار 312dp بزوايا 28dp، عنوان ونص ثم زرّان في النهاية.",
            "Диалог шириной 312dp со скруглением 28dp, заголовок, текст и две кнопки в конце.",
        )
        Kind.Snackbar -> pick(
            lang,
            "A snackbar 48dp tall with 8dp corners above the navigation bar, with a text action.",
            "شريط تنبيه 48dp بزوايا 8dp، فوق شريط التنقل، مع إجراء نصي.",
            "Снекбар высотой 48dp со скруглением 8dp над панелью навигации, с текстовым действием.",
        )
        Kind.Tabs -> pick(
            lang,
            "Primary tabs 48dp tall with an underline indicator on the selected tab.",
            "تبويبات أساسية 48dp مع مؤشر سفلي للتبويب المحدد.",
            "Основные вкладки высотой 48dp с подчёркиванием выбранной вкладки.",
        )
        Kind.Carousel -> pick(
            lang,
            "A horizontal carousel of 16dp-corner cards with an 8dp gap, scrolled horizontally.",
            "عرض شرائح أفقي ببطاقات 16dp زوايا وفجوة 8dp، ويُمرَّر أفقياً.",
            "Горизонтальная карусель карточек со скруглением 16dp и зазором 8dp, прокручивается по горизонтали.",
        )
        Kind.DatePicker -> pick(
            lang,
            "A date picker with 28dp corners, a month header, a 7-column grid and Cancel / OK.",
            "منتقي تاريخ بزوايا 28dp، رأس الشهر ثم شبكة 7 أعمدة وزرّا إلغاء/موافق.",
            "Выбор даты со скруглением 28dp, заголовком месяца, сеткой из 7 столбцов и кнопками «Отмена» / «ОК».",
        )
        Kind.TimePicker -> pick(
            lang,
            "A time picker: a dial or typed fields, with a 24-hour mode where needed.",
            "منتقي وقت: قرص أو حقول، مع صيغة 24 ساعة عند الحاجة.",
            "Выбор времени: циферблат или поля ввода, с 24-часовым режимом где нужно.",
        )
        Kind.Text -> pick(
            lang,
            "Text at the M3 scale (14/16/22/28/32/45/57), heavier when emphasized.",
            "نص بأحجام سلّم M3 (14/16/22/28/32/45/57)، وأوزان أثقل عند التأكيد.",
            "Текст по шкале M3 (14/16/22/28/32/45/57), тяжелее при акценте.",
        )
        Kind.Image -> pick(
            lang,
            "An image with 20dp corners filling the content width or half of it, keeping its ratio.",
            "صورة بزوايا 20dp تملأ عرض المحتوى أو نصفه، بنسبة محفوظة.",
            "Изображение со скруглением 20dp на всю ширину содержимого или на половину, с сохранением пропорций.",
        )
        Kind.Divider -> pick(
            lang,
            "A divider 1dp thick in outlineVariant.",
            "فاصل بارتفاع 1dp بلون outlineVariant.",
            "Разделитель толщиной 1dp цветом outlineVariant.",
        )
        Kind.LoadingIndicator -> pick(
            lang,
            "A loading indicator drawn as morphing shapes, with no text.",
            "مؤشر تحميل على شكل فسيفساء متحركة، بلا نص.",
            "Индикатор загрузки в виде меняющихся фигур, без текста.",
        )
        else -> pick(
            lang,
            "${s.kindLabel(k) ?: sp.label} following the standard Material 3 measurements, ${sp.w}×${sp.h}dp where it is not content-sized.",
            "${s.kindLabel(k) ?: sp.label} وفق قياسات Material 3 القياسية، وبأبعاد ${sp.w}×${sp.h}dp حيث لا يتحدد بالحجم.",
            "${s.kindLabel(k) ?: sp.label} по стандартным размерам Material 3, ${sp.w}×${sp.h}dp там, где размер не задаётся содержимым.",
        )
    }
    return "- $note"
}
