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

private fun sizeLabel(f: Frame, platform: String): String {
    val (w, h) = frameSizeOf(f)
    return if (isPhoneFrame(f)) "$w×$h dp" else "$w×$h dp" + (if (platform == "web") " browser window" else " landscape tablet")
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

    val title = doc.title.trim().ifEmpty { if (frames.size > 1) (if (s.rtl) "هذا التطبيق" else "this app") else (if (s.rtl) "هذه الشاشة" else "this screen") }
    out += if (lang == Lang.Ar) {
        "صمّم هذا بـ Material 3 Expressive: ${q(title)}." + (if (doc.brief.isNotBlank()) " ${doc.brief.trim()}" else "")
    } else {
        "Build this with Material 3 Expressive: $title." + (if (doc.brief.isNotBlank()) " ${doc.brief.trim()}" else "")
    }

    val viewport = when {
        frames.isEmpty() -> "free"
        frames.all { isPhoneFrame(it) } -> "phone"
        frames.none { isPhoneFrame(it) } -> "desktop"
        else -> "mixed"
    }
    out += if (lang == Lang.Ar) {
        "الهدف: " + when (viewport) {
            "phone" -> "شاشة هاتف عمودية (412×892dp)"
            "desktop" -> "شاشة ${if (platform == "web") "متصفح سطح مكتب" else "تابلت أفقية"} (1280×800dp)"
            "mixed" -> "هاتف عمودي 412×892 وشاشة ${if (platform == "web") "متصفح" else "تابلت"} 1280×800، والشاشات المتشابهة في الاسم هي الشاشة نفسها بعرضين"
            else -> "تخطيط حر"
        } + "، " + if (th.bothModes) "مع دعم الوضعين الفاتح والداكن واتباع إعداد النظام" else if (th.dark) "في الوضع الداكن فقط" else "في الوضع الفاتح فقط" + "."
    } else {
        "Target: " + when (viewport) {
            "phone" -> "a portrait phone screen (412×892dp)"
            "desktop" -> "a ${if (platform == "web") "desktop browser window" else "landscape tablet"} (1280×800dp)"
            "mixed" -> "a portrait phone (412×892) and a ${if (platform == "web") "desktop browser" else "landscape tablet"} (1280×800), with same-named screens responsive"
            else -> "a free-form layout"
        } + ", " + if (th.bothModes) "supporting both light and dark mode, following the system setting" else if (th.dark) "in dark mode only" else "in light mode only" + "."
    }
    out += if (platform == "web") {
        if (lang == Lang.Ar) "نفّذه كتطبيق ويب يعمل في المتصفح." else "Implement it as a web app that runs in the browser."
    } else {
        if (lang == Lang.Ar) "نفّذه كتطبيق أندرويد أصلي (Kotlin + Jetpack Compose + Material 3)." else "Implement it as a native Android app (Kotlin + Jetpack Compose + Material 3)."
    }
    out += if (lang == Lang.Ar) {
        "التخطيط أدناه رسم تقريبي ينقل النية وليس مواصفة نهائية. لا تنسخه كلوحة ثابتة؛ اكتب تطبيقاً حقيقياً يعمل بالوظائف المعتادة لهذا النوع من المنتجات."
    } else {
        "The screen layout below is a sketch that carries the intent, not a finished specification. Do not copy it as a static picture; make it a real, usable app with the functions this kind of product normally needs."
    }

    out += ""
    out += words.colorHeading
    if (doc.dynamicColor) {
        out += if (platform == "web") {
            if (lang == Lang.Ar) "استخدم الألوان الديناميكية: إن قدّم المتصفح أو النظام لوناً مميزاً للمستخدم فولّد منه لوحة Material 3، وإلا فاستخدم الألوان أدناه كبديل."
            else "Use dynamic color: where the browser or OS offers the user's accent color, generate the Material 3 scheme from it; otherwise fall back to the colors below."
        } else {
            if (lang == Lang.Ar) "استخدم الألوان الديناميكية: على أندرويد 12+ طبّق المخطط المولّد من خلفية المستخدم (dynamicLightColorScheme / dynamicDarkColorScheme)، وعلى الأجهزة غير المدعومة استخدم الألوان أدناه بديلاً."
            else "Use dynamic color: on Android 12+ apply the scheme generated from the user's wallpaper (dynamicLightColorScheme / dynamicDarkColorScheme), and fall back to the colors below where it is unavailable."
        }
    }
    out += if (lang == Lang.Ar) {
        "اللوحة ${pal.label}. اضبط الأدوار التالية في مخطط Material 3 ${if (th.bothModes) "الفاتح والداكن" else if (th.dark) "الداكن" else "الفاتح"}${if (th.contrast != ColorScience.Contrast.Standard) " (تباين ${if (th.contrast == ColorScience.Contrast.High) "عالٍ" else "متوسط"})" else ""}، وكل ألوان الواجهة تُقرأ من هذه الأدوار:"
    } else {
        "The theme is ${pal.label}. Set these roles in the ${if (th.bothModes) "light and dark" else if (th.dark) "dark" else "light"} Material 3 scheme${if (th.contrast != ColorScience.Contrast.Standard) " (${if (th.contrast == ColorScience.Contrast.High) "high" else "medium"} contrast)" else ""}, and read every color in the UI from these roles:"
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
    out += if (lang == Lang.Ar) {
        "- الشكل: ${when (th.shape) { ShapeScale.Square -> "مربع (زوايا حادة)" ; ShapeScale.Rounded -> "دائري (الافتراضي)" ; ShapeScale.Full -> "كامل الاستدارة" }}"
    } else {
        "- Shape: ${when (th.shape) { ShapeScale.Square -> "square (sharp corners)"; ShapeScale.Rounded -> "rounded (the default)"; ShapeScale.Full -> "full (pill-like)" }}"
    }
    out += if (lang == Lang.Ar) {
        "- الخطوط: ${fontLabel(th.font)}${if (th.emphasized) "، بأوزان M3 Expressive المؤكدة للعناوين والأزرار" else ""}"
    } else {
        "- Type: ${fontLabel(th.font)}${if (th.emphasized) ", with the heavier M3 Expressive weights on headings and labels" else ""}"
    }
    out += if (lang == Lang.Ar) {
        "- الحركة: ${if (th.motion == MotionScheme.Expressive) "تعبيرية (نوابض أسرع وأبعد مدى)" else "قياسية (منحنيات 0.2, 0, 0, 1)"}"
    } else {
        "- Motion: ${if (th.motion == MotionScheme.Expressive) "expressive (faster, longer springs)" else "standard (0.2, 0, 0, 1 easing)"}"
    }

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
            out += if (lang == Lang.Ar) "الشاشات (${frames.size}): ${frames.joinToString("، ") { q(it.name) }}."
            else "Screens (${frames.size}): ${frames.joinToString(", ") { q(it.name) }}."
        }
        frames.forEach { f ->
            val gs = (groupsByFrame[f.id] ?: mutableListOf()).sortedBy { groupBounds(it, widths).t }
            out += ""
            out += if (lang == Lang.Ar) {
                "${q(f.name)} — ${sizeLabel(f, platform)}" + (if (f.bg != null && f.bg != "surface") "، الخلفية ${f.bg}" else "") + ":"
            } else {
                "${q(f.name)} — ${sizeLabel(f, platform)}" + (if (f.bg != null && f.bg != "surface") ", background ${f.bg}" else "") + ":"
            }
            when (f.place ?: "top") {
                "center" -> out += words.placementCenter
                "bottom" -> out += words.placementBottom
                "spread" -> out += words.placementSpread
                else -> out += words.placementTop
            }
            if (scrollsOf(f)) {
                out += if (lang == Lang.Ar) {
                    "طول الشاشة ${frameLengthOf(f)}dp أطول من ${frameSizeOf(f).second}dp الظاهرة، لذا يتمرر المحتوى؛ الأشرطة والعناصر العائمة تثبت في مواضعها."
                } else {
                    "The screen runs ${frameLengthOf(f)}dp, longer than the ${frameSizeOf(f).second}dp shown, so the body scrolls; bars and floating parts stay pinned."
                }
            }
            if (gs.isEmpty()) out += if (lang == Lang.Ar) "لا مكوّنات بعد." else "No parts yet."
            for (g in gs) {
                val bb = groupBounds(g, widths)
                if (g.items.size > 1) {
                    out += if (lang == Lang.Ar) "  صف/عمود يتضمن ${g.items.size} مكوّنات:" else "  a ${if (g.axis == ShapeAxis.X) "row" else "column"} of ${g.items.size} parts:"
                }
                for ((i, it) in g.items.withIndex()) {
                    val (w, h) = sizeOf(it, widths)
                    val at = if (g.items.size > 1) "" else if (lang == Lang.Ar) " عند (${bb.l - f.x}, ${bb.t - f.y})" else " at (${bb.l - f.x}, ${bb.t - f.y})"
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
                "back" -> if (lang == Lang.Ar) "الرجوع إلى الشاشة السابقة" else "returning to the previous screen"
                "link" -> if (lang == Lang.Ar) "فتح رابط" else "opening a link"
                else -> frames.firstOrNull { f -> f.id == a.to }?.let { f -> q(f.name) } ?: a.to
            }
            val from = frames.firstOrNull { f -> frameOfGroup(g, frames, widths)?.id == f.id }?.let { q(it.name) } ?: q(s.screenWord)
            links += if (lang == Lang.Ar) {
                "- ${it.kind.specName}${it.label.takeIf { l -> l.isNotBlank() }?.let { l -> " ${q(l)}" } ?: ""} ← ${s.transitionLabel(a.transition)}، إلى $target"
            } else {
                "- ${it.kind.specName}${it.label.takeIf { l -> l.isNotBlank() }?.let { l -> " ${q(l)}" } ?: ""}: on tap, ${s.transitionLabel(a.transition).lowercase()}, leading to $target"
            }
        }
        if (it.kind == Kind.Chip || it.kind == Kind.Switch || it.kind == Kind.Checkbox || it.kind == Kind.Radio) {
            links += if (lang == Lang.Ar) "- ${it.label}: يبدأ ${if (it.checked) "محدداً" else "غير محدد"} ويتفاعل محلياً."
            else "- ${it.label}: starts ${if (it.checked) "selected" else "unselected"} and toggles in place."
        }
        if (it.kind == Kind.Tabs || it.kind == Kind.BottomNav || it.kind == Kind.NavRail || it.kind == Kind.Carousel) {
            val labels = if (it.kind == Kind.Carousel) carouselCardsOf(it).map { c -> c.label } else it.tabs.map { t -> t.label }
            if (labels.any { l -> l.isNotBlank() }) {
                links += if (lang == Lang.Ar) "- ${it.kind.specName}: العناصر ${labels.filter { l -> l.isNotBlank() }.joinToString("، ") { q(it) }}."
                else "- ${it.kind.specName}: entries ${labels.filter { it.isNotBlank() }.joinToString(", ") { l -> q(l) }}."
            }
        }
    }
    if (links.isEmpty()) out += if (lang == Lang.Ar) "- لا تنقل بين الشاشات في هذا التصميم." else "- No taps lead between screens in this design."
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
    if (lang == Lang.Ar) {
        out += "- استخدم مكوّنات Material 3 القياسية حيث أمكن، وأضف حركة عند التنقل بين الشاشات."
        out += "- اجعل كل هدف لمس 48dp على الأقل، واحترم WindowInsets مرة واحدة: لا محتوى تحت شريط الحالة أو شريط التنقل أو لوحة المفاتيح."
        out += "- في الوضع العمودي استخدم الأوراق السفلية للوحات، وفي الأفقية والتابلت ثلاثة أعمدة."
    } else {
        out += "- Use the standard Material 3 components wherever they fit, and animate the moves between screens."
        out += "- Keep every tap target at least 48dp, and handle WindowInsets once: nothing under the status bar, the navigation bar or the keyboard."
        out += "- In portrait, panels are bottom sheets; in landscape and on tablets, three columns."
    }
    if ("deliverable" in chosen) out += if (lang == Lang.Ar) {
        "لا حاجة للتحقق ${if (platform == "web") "في المتصفح" else "على محاكٍ أو جهاز"}. عند الانتهاء قدّم ${if (platform == "web") "خرج production build" else "APK إصدار موقّعاً"} كتسليم."
    } else {
        "Do not verify ${if (platform == "web") "in a browser" else "on an emulator or a device"}. When the implementation is done, deliver ${if (platform == "web") "the production build output" else "a signed release APK"}."
    }
    if ("tests" in chosen) out += if (lang == Lang.Ar) "اكتب اختبارات وحدات للمنطق الأساسي وسلّمها وهي كلها ناجحة." else "Write unit tests for the main logic and hand it over with all of them passing."
    if ("darkMode" in chosen) out += if (lang == Lang.Ar) "ادعم الوضعين الفاتح والداكن واتبع إعداد النظام." else "Support both the light and dark schemes, following the system setting."
    if ("languages" in chosen) out += if (lang == Lang.Ar) "وفّر نصوص الواجهة بالعربية والإنجليزية واتبع لغة الجهاز، مع دعم RTL." else "Provide the UI text in both Arabic and English, following the device language, with RTL support."
    if ("offline" in chosen) out += if (lang == Lang.Ar) "أبقِ الوظائف الأساسية تعمل دون شبكة، وزامن عند عودتها إن لزم." else "Keep the main features usable offline, syncing when the network returns if needed."

    return out.joinToString("\n")
}

private fun fontLabel(f: FontKey) = when (f) {
    FontKey.Roboto -> "Roboto"
    FontKey.RobotoFlex -> "Roboto Flex"
    FontKey.RobotoSerif -> "Roboto Serif"
    FontKey.System -> "the system font"
}

private fun describe(it: Item, w: Int, h: Int, widths: Map<String, Int>, th: Theme, s: Strings, lang: Lang): String {
    val k = it.kind
    val label = it.label.trim()
    val variant = s.variantLabel(it.variant).lowercase()
    val size = if (w > 0 && h > 0) "$w×$h dp" else ""
    val sb = StringBuilder()
    sb.append(s.kindLabel(k) ?: spec(k).label)
    if (label.isNotBlank()) sb.append(" ${s.quote(label)}")
    if (it.supporting?.isNotBlank() == true) sb.append(if (lang == Lang.Ar) " مع نص فرعي ${s.quote(it.supporting)}" else " with supporting text ${s.quote(it.supporting)}")
    if (it.icon != null) sb.append(if (lang == Lang.Ar) "، أيقونة ${it.icon}" else ", icon ${it.icon}")
    if (it.icon2 != null) sb.append(if (lang == Lang.Ar) "، وأيقونة نهاية ${it.icon2}" else ", trailing icon ${it.icon2}")
    if (k in listOf(Kind.Button, Kind.IconButton, Kind.Chip, Kind.Fab, Kind.ExtendedFab, Kind.Card, Kind.TextField, Kind.Select, Kind.SearchBar, Kind.SplitButton, Kind.FabMenu, Kind.Toolbar) && it.variant != Variant.Filled) {
        sb.append(", $variant")
    }
    if (size.isNotEmpty()) sb.append(", $size")
    if (it.size != null && k == Kind.Text) sb.append(if (lang == Lang.Ar) "، حجم الخط ${it.size}" else ", font size ${it.size}")
    if (it.checked && k !in listOf(Kind.Switch)) sb.append(if (lang == Lang.Ar) "، محدد" else ", selected")
    if (it.checked && k == Kind.Switch) sb.append(if (lang == Lang.Ar) "، مفعّل" else ", on")
    if (it.value != null && (k == Kind.Slider || k == Kind.LinearProgress || k == Kind.CircularProgress)) sb.append(", value ${it.value}%")
    if (it.wavy && (k == Kind.LinearProgress || k == Kind.CircularProgress)) sb.append(if (lang == Lang.Ar) "، مسار متموج" else ", wavy track")
    if (k == Kind.Tabs || k == Kind.BottomNav || k == Kind.NavRail) {
        val labels = it.tabs.map { t -> t.label }.filter { l -> l.isNotBlank() }
        if (labels.isNotEmpty()) sb.append((if (lang == Lang.Ar) "، التبويبات " else ", tabs ") + labels.joinToString(if (lang == Lang.Ar) "، " else ", ") { l -> s.quote(l) })
    }
    if (k == Kind.Carousel) sb.append(if (lang == Lang.Ar) "، بطاقات ${carouselCountOf(it)}" else ", ${carouselCountOf(it)} cards")
    if (k == Kind.Card && it.noImage) sb.append(if (lang == Lang.Ar) "، بدون صورة" else ", no image")
    val r = it.radiiOr
    if (r.tl > 0 && k !in listOf(Kind.Button, Kind.Chip, Kind.IconButton, Kind.Fab, Kind.ExtendedFab, Kind.ListItem)) {
        sb.append(if (lang == Lang.Ar) "، زوايا ${r.tl}dp" else ", ${r.tl}dp corners")
    }
    if (it.fill != null) sb.append(if (lang == Lang.Ar) "، تعبئة ${it.fill}" else ", fill ${it.fill}")
    return sb.toString()
}

private fun styleNote(k: Kind, s: Strings, lang: Lang): String {
    val sp = spec(k)
    val note = when (k) {
        Kind.Button -> if (lang == Lang.Ar) "ارتفاع الزر القياسي 56dp (M) أو 40dp (S) أو 96dp (L)، حشو أفقي 24dp، زوايا كاملة، أيقونة 24dp بفجوة 8dp." else "The button stands 56dp tall (M), or 40dp (S) / 96dp (L); 24dp side padding, full corners, a 24dp icon with an 8dp gap."
        Kind.IconButton -> if (lang == Lang.Ar) "زر أيقونة دائري 48dp، هدف لمس 48dp على الأقل، أيقونة 24dp." else "A round icon button 48dp across, at least a 48dp tap target, with a 24dp icon."
        Kind.Chip -> if (lang == Lang.Ar) "الشريحة 32dp ارتفاعاً و16dp حشواً، زوايا 8dp، وأيقونة 18dp عند التحديد." else "The chip is 32dp tall with 16dp padding, 8dp corners, and an 18dp icon when selected."
        Kind.Fab -> if (lang == Lang.Ar) "زر عائم 56dp بزوايا 16dp (المقاسات 40/56/96 بزوايا 12/16/28)." else "A 56dp FAB with 16dp corners (sizes 40/56/96 take 12/16/28dp corners)."
        Kind.ExtendedFab -> if (lang == Lang.Ar) "زر عائم ممتد بارتفاع 56dp، حشو 20dp، أيقونة 24dp، فجوة 12dp." else "An extended FAB 56dp tall, 20dp padding, a 24dp icon and a 12dp gap."
        Kind.TopAppBar -> if (lang == Lang.Ar) "شريط علوي صغير 64dp (متوسط 112، كبير 152)، يضاف إليه ارتفاع شريط الحالة." else "A small top app bar is 64dp (medium 112, large 152), plus the status-bar inset."
        Kind.BottomNav -> if (lang == Lang.Ar) "شريط تنقل 80dp فوق منطقة الإيماءات، مؤشر ممتلئ للمدخل المحدد." else "A navigation bar 80dp tall above the gesture area, with a filled indicator on the selected destination."
        Kind.NavRail -> if (lang == Lang.Ar) "شريط جانبي 80dp، مؤشر 56×32، وفجوة 12dp بين المداخل." else "A navigation rail 80dp wide, a 56×32 indicator, 12dp between destinations."
        Kind.SearchBar -> if (lang == Lang.Ar) "شريط بحث 56dp بزوايا 28dp، وأيقونة بحث ثم ميكروفون." else "A search bar 56dp tall with 28dp corners, a search icon at the start and a mic at the end."
        Kind.Card -> if (lang == Lang.Ar) "بطاقة بزوايا 20dp، صورة في الأعلى ونص تحتها، وحشو 16dp." else "A card with 20dp corners, an image on top and text below, 16dp padding."
        Kind.ListItem -> if (lang == Lang.Ar) "عنصر قائمة 72dp بزوايا كاملة، أيقونة أمامية في دائرة 40dp، ونص أساسي وفرعي." else "A list item 72dp tall with full corners, a 40dp leading icon in a circle, a headline and supporting text."
        Kind.BottomSheet -> if (lang == Lang.Ar) "ورقة سفلية: مقبض سحب 32×4dp أعلاها، زوايا عليا 28dp، وأسفلها ملتصق بالحافة." else "A bottom sheet: a 32×4dp drag handle at the top, 28dp top corners, and its bottom flush with the edge."
        Kind.TextField -> if (lang == Lang.Ar) "حقل نص 56dp بزوايا 16dp، تسمية داخلية أو أعلى الحقل، وأيقونة اختيارية." else "A text field 56dp tall with 16dp corners, a floating or leading label and an optional icon."
        Kind.Switch -> if (lang == Lang.Ar) "مفتاح 52×32dp مع تسمية على اليسار، وحالة تشغيل بمؤشر ممتلئ." else "A switch 52×32dp with its label at the start, and a filled thumb when on."
        Kind.Slider -> if (lang == Lang.Ar) "منزلق 44dp، مسار 4dp، مقبض 20dp، وقيمة ابتدائية 40%." else "A slider 44dp tall, a 4dp track, a 20dp handle, starting at 40%."
        Kind.LinearProgress -> if (lang == Lang.Ar) "شريط تقدم 4dp (سميك 8dp)، ومسار متموج حيث يناسب التعبيري." else "A progress bar with a 4dp track (8dp thick variant), and a wavy track where the expressive style fits."
        Kind.Dialog -> if (lang == Lang.Ar) "حوار 312dp بزوايا 28dp، عنوان ونص ثم زرّان في النهاية." else "A dialog 312dp wide with 28dp corners, a title, body text and two buttons at the end."
        Kind.Snackbar -> if (lang == Lang.Ar) "شريط تنبيه 48dp بزوايا 8dp، فوق شريط التنقل، مع إجراء نصي." else "A snackbar 48dp tall with 8dp corners above the navigation bar, with a text action."
        Kind.Tabs -> if (lang == Lang.Ar) "تبويبات أساسية 48dp مع مؤشر سفلي للتبويب المحدد." else "Primary tabs 48dp tall with an underline indicator on the selected tab."
        Kind.Carousel -> if (lang == Lang.Ar) "عرض شرائح أفقي ببطاقات 16dp زوايا وفجوة 8dp، ويُمرَّر أفقياً." else "A horizontal carousel of 16dp-corner cards with an 8dp gap, scrolled horizontally."
        Kind.DatePicker -> if (lang == Lang.Ar) "منتقي تاريخ بزوايا 28dp، رأس الشهر ثم شبكة 7 أعمدة وزرّا إلغاء/موافق." else "A date picker with 28dp corners, a month header, a 7-column grid and Cancel / OK."
        Kind.TimePicker -> if (lang == Lang.Ar) "منتقي وقت: قرص أو حقول، مع صيغة 24 ساعة عند الحاجة." else "A time picker: a dial or typed fields, with a 24-hour mode where needed."
        Kind.Text -> if (lang == Lang.Ar) "نص بأحجام سلّم M3 (14/16/22/28/32/45/57)، وأوزان أثقل عند التأكيد." else "Text at the M3 scale (14/16/22/28/32/45/57), heavier when emphasized."
        Kind.Image -> if (lang == Lang.Ar) "صورة بزوايا 20dp تملأ عرض المحتوى أو نصفه، بنسبة محفوظة." else "An image with 20dp corners filling the content width or half of it, keeping its ratio."
        Kind.Divider -> if (lang == Lang.Ar) "فاصل بارتفاع 1dp بلون outlineVariant." else "A divider 1dp thick in outlineVariant."
        Kind.LoadingIndicator -> if (lang == Lang.Ar) "مؤشر تحميل على شكل فسيفساء متحركة، بلا نص." else "A loading indicator drawn as morphing shapes, with no text."
        else -> if (lang == Lang.Ar) "${s.kindLabel(k) ?: sp.label} وفق قياسات Material 3 القياسية، وبأبعاد ${sp.w}×${sp.h}dp حيث لا يتحدد بالحجم." else "${s.kindLabel(k) ?: sp.label} following the standard Material 3 measurements, ${sp.w}×${sp.h}dp where it is not content-sized."
    }
    return "- $note"
}
