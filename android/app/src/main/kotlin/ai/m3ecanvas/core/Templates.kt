package ai.m3ecanvas.core

/**
 * The six ready-made projects the Projects screen offers. Each one is a complete document — real
 * screens, real groups, actions that move between frames — so a person can open it and see a whole
 * design rather than an empty canvas.
 */
data class Template(
    val key: String,
    val paletteKey: String,
    val englishName: String,
    val arabicName: String,
    val build: (Lang) -> Doc,
) {
    fun name(lang: Lang): String = if (lang == Lang.Ar) arabicName else englishName
    fun doc(lang: Lang): Doc = build(lang)
}

object Templates {

    private const val BACK = "back"

    private fun s(lang: Lang) = stringsOf(lang)

    private fun item(kind: Kind, strings: Strings, block: (Item) -> Item = { it }): Item =
        block(makeItem(kind, strings).copy(id = uid()))

    private class Screen(val frame: Frame, val groups: MutableList<Group>) {
        val left get() = frame.x + PHONE_MARGIN
        val top get() = frame.y
        fun add(at: Item, x: Int = left, y: Int) { groups += Group(uid(), x, y, ShapeAxis.X, listOf(at)) }
        fun run(items: List<Item>, x: Int = left, y: Int, axis: ShapeAxis = ShapeAxis.X) {
            groups += Group(uid(), x, y, axis, items)
        }
    }

    private class Draft(val strings: Strings) {
        val groups = mutableListOf<Group>()
        val frames = mutableListOf<Frame>()

        fun screen(index: Int, name: String, y: Int = 0): Screen {
            val frame = Frame(uid(), name, index * (PHONE_W + FRAME_GAP), y)
            frames += frame
            return Screen(frame, groups)
        }

        fun text(at: Screen, text: String, size: Int, y: Int, bold: Boolean = false, x: Int = at.left) {
            groups += Group(uid(), x, y, ShapeAxis.X, listOf(item(Kind.Text, strings) { it.copy(label = text, size = size, bold = bold) }))
        }

        fun doc(title: String, palette: String) = Doc(
            groups = groups, frames = frames, paletteKey = palette, title = title, theme = ThemeDoc(),
        )
    }

    /* ---------------- Reading list ---------------- */
    fun readingList(lang: Lang): Doc {
        val d = Draft(s(lang)); val ar = lang == Lang.Ar
        val library = d.screen(0, if (ar) "المكتبة" else "Library")
        val book = d.screen(1, if (ar) "الكتاب" else "Book")

        library.add(item(Kind.TopAppBar, d.strings) {
            it.copy(label = if (ar) "قائمة القراءة" else "Reading list", icon = "menu", icon2 = "search", size = PHONE_W, size2 = 64)
        }, x = library.frame.x, y = library.top)
        library.add(item(Kind.SearchBar, d.strings) { it.copy(label = if (ar) "ابحث عن كتاب" else "Search books", icon = "search", size = CONTENT_W) }, y = library.top + 88)
        library.run(listOf("wantToRead", "reading", "finished").mapIndexed { i, tag ->
            item(Kind.Chip, d.strings) {
                it.copy(
                    label = if (ar) listOf("أريد قراءته", "أقرأه الآن", "أنهيته")[i] else listOf("Want to read", "Reading", "Finished")[i],
                    checked = i == 1, variant = if (i == 1) Variant.Tonal else Variant.Outlined,
                )
            }
        }, y = library.top + 160)
        library.run(listOf(
            item(Kind.Card, d.strings) { it.copy(label = if (ar) "ثلاثة عشر سبباً" else "Thirteen reasons", supporting = if (ar) "٣٤٠ صفحة" else "340 pages", size = HALF_W, size2 = 188, variant = Variant.Elevated) },
            item(Kind.Card, d.strings) { it.copy(label = if (ar) "مدينة بلا أسوار" else "A city without walls", supporting = if (ar) "٢١٠ صفحة" else "210 pages", size = HALF_W, size2 = 188, variant = Variant.Elevated) },
        ), y = library.top + 216)
        library.run(listOf(
            item(Kind.ListItem, d.strings) {
                it.copy(label = if (ar) "صبر الحجر" else "The patience of stone", supporting = if (ar) "الفصل ٤ · ٦٢٪" else "Chapter 4 · 62%", icon = "menu_book", size = CONTENT_W,
                    action = Action(book.frame.id, Transition.SlideLeft))
            },
            item(Kind.ListItem, d.strings) { it.copy(label = if (ar) "رسائل لم تُقرأ" else "Letters unread", supporting = if (ar) "لم أبدأ" else "Not started", icon = "bookmark", size = CONTENT_W) },
            item(Kind.ListItem, d.strings) { it.copy(label = if (ar) "غرفة صغيرة" else "A small room", supporting = if (ar) "أنهيته" else "Finished", icon = "check_circle", size = CONTENT_W) },
        ), axis = ShapeAxis.Y, y = library.top + 428)
        library.add(item(Kind.ExtendedFab, d.strings) {
            it.copy(label = if (ar) "أضف كتاباً" else "Add book", icon = "add", size2 = 56, variant = Variant.Filled, action = Action(book.frame.id, Transition.SlideLeft))
        }, x = library.frame.x + PHONE_W - PHONE_MARGIN - 150, y = library.top + PHONE_H - 104 - 72)
        library.add(item(Kind.BottomNav, d.strings) {
            it.copy(size = PHONE_W, selected = 0, tabs = listOf(
                NavTab("menu_book", if (ar) "الكتب" else "Books"), NavTab("bookmark", if (ar) "المحفوظ" else "Saved"),
                NavTab("person", if (ar) "أنا" else "Me"),
            ), actions = mapOf("tab:1" to Action(BACK), "tab:0" to Action(BACK)))
        }, x = library.frame.x, y = library.top + PHONE_H - 104)

        book.add(item(Kind.TopAppBar, d.strings) {
            it.copy(label = if (ar) "صبر الحجر" else "The patience of stone", icon = "arrow_back", icon2 = "favorite", size = PHONE_W, size2 = 64,
                actions = mapOf("icon" to Action(BACK, Transition.SlideLeft)))
        }, x = book.frame.x, y = book.top)
        book.add(item(Kind.Image, d.strings) { it.copy(size = CONTENT_W, size2 = 220, icon = "auto_stories") }, y = book.top + 88)
        d.text(book, if (ar) "صبر الحجر" else "The patience of stone", 28, book.top + 328, bold = true)
        d.text(book, if (ar) "رواية · ٣٤٠ صفحة · الفصل ٤" else "A novel · 340 pages · Chapter 4", 16, book.top + 376)
        d.text(book, if (ar) "قرأت ٢١٠ من ٣٤٠ صفحة" else "210 of 340 pages read", 16, book.top + 424)
        book.add(item(Kind.LinearProgress, d.strings) { it.copy(size = CONTENT_W, value = 62) }, y = book.top + 468)
        book.add(item(Kind.ListItem, d.strings) { it.copy(label = if (ar) "ملاحظاتي" else "My notes", supporting = if (ar) "٧ ملاحظات" else "7 notes", icon = "edit_note", size = CONTENT_W) }, y = book.top + 512)
        book.add(item(Kind.Button, d.strings) {
            it.copy(label = if (ar) "أكمل القراءة" else "Continue reading", icon = "play_arrow", variant = Variant.Filled, size = CONTENT_W, action = Action(BACK, Transition.SlideLeft))
        }, y = book.top + PHONE_H - 104 - 72)

        return d.doc(if (ar) "قائمة القراءة" else "Reading list", "amber")
    }

    /* ---------------- Budget ---------------- */
    fun budget(lang: Lang): Doc {
        val d = Draft(s(lang)); val ar = lang == Lang.Ar
        val month = d.screen(0, if (ar) "الشهر" else "This month")
        val expense = d.screen(1, if (ar) "مصروف" else "Expense")

        month.add(item(Kind.TopAppBar, d.strings) {
            it.copy(label = if (ar) "الميزانية" else "Budget", icon = "menu", icon2 = "more_vert", size = PHONE_W, size2 = 64)
        }, x = month.frame.x, y = month.top)
        d.text(month, if (ar) "بقي لك" else "Left to spend", 16, month.top + 88)
        d.text(month, if (ar) "٣٫٢٤٠ ر.س" else "SAR 3,240", 45, month.top + 120, bold = true)
        month.add(item(Kind.LinearProgress, d.strings) { it.copy(size = CONTENT_W, value = 46, wavy = true) }, y = month.top + 196)
        d.text(month, if (ar) "أُنفق ٥٤٪ من ميزانية الشهر" else "54% of the month spent", 16, month.top + 232)
        month.run(listOf("restaurant", "directions_bus", "home", "shopping_bag").mapIndexed { i, icon ->
            item(Kind.Card, d.strings) {
                it.copy(
                    label = if (ar) listOf("الطعام", "المواصلات", "البيت", "التسوّق")[i] else listOf("Food", "Transport", "Home", "Shopping")[i],
                    supporting = if (ar) listOf("٨٤٠ ر.س", "٢١٠ ر.س", "٢٫٥٠٠ ر.س", "٤٣٠ ر.س")[i] else listOf("SAR 840", "SAR 210", "SAR 2,500", "SAR 430")[i],
                    icon = icon, size = HALF_W, size2 = 168, variant = Variant.Filled, action = Action(expense.frame.id, Transition.SlideLeft),
                )
            }
        }.chunked(2).flatMap { it }, axis = ShapeAxis.Y, y = month.top + 288)
        month.add(item(Kind.ExtendedFab, d.strings) {
            it.copy(label = if (ar) "أضف مصروفاً" else "Add expense", icon = "add", size2 = 56, variant = Variant.Filled, action = Action(expense.frame.id, Transition.SlideLeft))
        }, x = month.frame.x + PHONE_W - PHONE_MARGIN - 170, y = month.top + PHONE_H - 104 - 72)

        expense.add(item(Kind.TopAppBar, d.strings) {
            it.copy(label = if (ar) "مصروف جديد" else "New expense", icon = "close", size = PHONE_W, size2 = 64, actions = mapOf("icon" to Action(BACK, Transition.SlideDown)))
        }, x = expense.frame.x, y = expense.top)
        d.text(expense, if (ar) "المبلغ" else "Amount", 16, expense.top + 88)
        d.text(expense, if (ar) "١٤٥٫٠٠ ر.س" else "SAR 145.00", 45, expense.top + 120, bold = true)
        expense.run(listOf("restaurant", "directions_bus", "home", "shopping_bag").mapIndexed { i, icon ->
            item(Kind.IconButton, d.strings) { it.copy(icon = icon, variant = if (i == 0) Variant.Filled else Variant.Outlined, size = 64) }
        }, y = expense.top + 216)
        d.text(expense, if (ar) "التفاصيل" else "Details", 22, expense.top + 312)
        expense.run(listOf(
            item(Kind.ListItem, d.strings) { it.copy(label = if (ar) "التاريخ" else "Date", supporting = if (ar) "اليوم" else "Today", icon = "calendar_today", size = CONTENT_W) },
            item(Kind.ListItem, d.strings) { it.copy(label = if (ar) "الحساب" else "Account", supporting = if (ar) "الراتب" else "Salary", icon = "account_balance_wallet", size = CONTENT_W) },
        ), axis = ShapeAxis.Y, y = expense.top + 356)
        expense.add(item(Kind.Button, d.strings) {
            it.copy(label = if (ar) "احفظ المصروف" else "Save expense", icon = "check", variant = Variant.Filled, size = CONTENT_W, action = Action(BACK, Transition.SlideDown))
        }, y = expense.top + PHONE_H - 104 - 72)

        return d.doc(if (ar) "الميزانية" else "Budget", "teal")
    }

    /* ---------------- Trips ---------------- */
    fun trips(lang: Lang): Doc {
        val d = Draft(s(lang)); val ar = lang == Lang.Ar
        val list = d.screen(0, if (ar) "رحلاتي" else "My trips")
        val trip = d.screen(1, if (ar) "الرحلة" else "Trip")

        list.add(item(Kind.TopAppBar, d.strings) {
            it.copy(label = if (ar) "رحلاتي" else "My trips", icon = "menu", icon2 = "search", size = PHONE_W, size2 = 64)
        }, x = list.frame.x, y = list.top)
        list.run(listOf(
            item(Kind.Card, d.strings) {
                it.copy(label = if (ar) "جورجيا · ٧ أيام" else "Georgia · 7 days", supporting = if (ar) "١٤ مايو" else "14 May", icon = "flight_takeoff", size = CONTENT_W, size2 = 200, variant = Variant.Elevated,
                    action = Action(trip.frame.id, Transition.SlideLeft))
            },
            item(Kind.Card, d.strings) {
                it.copy(label = if (ar) "صلالة · ٤ أيام" else "Salalah · 4 days", supporting = if (ar) "٢ أغسطس" else "2 August", icon = "beach_access", size = CONTENT_W, size2 = 200, variant = Variant.Filled)
            },
            item(Kind.Card, d.strings) {
                it.copy(label = if (ar) "إسطنبول · ٥ أيام" else "Istanbul · 5 days", supporting = if (ar) "٢٤ ديسمبر" else "24 December", icon = "mosque", size = CONTENT_W, size2 = 200, variant = Variant.Filled)
            },
        ), axis = ShapeAxis.Y, y = list.top + 88)
        list.add(item(Kind.ExtendedFab, d.strings) {
            it.copy(label = if (ar) "رحلة جديدة" else "New trip", icon = "add", size2 = 56, variant = Variant.Filled, action = Action(trip.frame.id, Transition.SlideLeft))
        }, x = list.frame.x + PHONE_W - PHONE_MARGIN - 150, y = list.top + PHONE_H - 104 - 72)

        trip.add(item(Kind.TopAppBar, d.strings) {
            it.copy(label = if (ar) "جورجيا" else "Georgia", icon = "arrow_back", icon2 = "share", size = PHONE_W, size2 = 64, actions = mapOf("icon" to Action(BACK, Transition.SlideLeft)))
        }, x = trip.frame.x, y = trip.top)
        trip.add(item(Kind.Image, d.strings) { it.copy(size = CONTENT_W, size2 = 240, icon = "landscape") }, y = trip.top + 88)
        d.text(trip, if (ar) "تبليسي · ٧ أيام · ٤ أشخاص" else "Tbilisi · 7 days · 4 people", 22, trip.top + 352, bold = true)
        d.text(trip, if (ar) "الخطة" else "The plan", 22, trip.top + 404)
        trip.run(listOf(
            item(Kind.ListItem, d.strings) { it.copy(label = if (ar) "اليوم ١ — الوصول" else "Day 1 — Arrival", supporting = if (ar) "فندق في البلدة القديمة" else "Hotel in the old town", icon = "hotel", size = CONTENT_W) },
            item(Kind.ListItem, d.strings) { it.copy(label = if (ar) "اليوم ٢ — الحمامات" else "Day 2 — The baths", supporting = if (ar) "جولة مشي" else "A walking tour", icon = "hot_tub", size = CONTENT_W) },
            item(Kind.ListItem, d.strings) { it.copy(label = if (ar) "اليوم ٣ — الجبال" else "Day 3 — The mountains", supporting = if (ar) "قطار الصعود" else "The funicular", icon = "terrain", size = CONTENT_W) },
        ), axis = ShapeAxis.Y, y = trip.top + 448)
        trip.add(item(Kind.Button, d.strings) {
            it.copy(label = if (ar) "افتح الجدول" else "Open itinerary", icon = "map", variant = Variant.Filled, size = CONTENT_W, action = Action(BACK, Transition.SlideLeft))
        }, y = trip.top + PHONE_H - 104 - 72)

        return d.doc(if (ar) "رحلاتي" else "Trips", "coral")
    }

    /* ---------------- Workout log ---------------- */
    fun workoutLog(lang: Lang): Doc {
        val d = Draft(s(lang)); val ar = lang == Lang.Ar
        val week = d.screen(0, if (ar) "الأسبوع" else "This week")
        val session = d.screen(1, if (ar) "التمرين" else "Workout")

        week.add(item(Kind.TopAppBar, d.strings) {
            it.copy(label = if (ar) "سجل التمارين" else "Workout log", icon = "menu", icon2 = "insights", size = PHONE_W, size2 = 64)
        }, x = week.frame.x, y = week.top)
        d.text(week, if (ar) "٤ تمارين · ٢ ساعة ٤٠ دقيقة" else "4 workouts · 2 h 40 min", 16, week.top + 96)
        week.add(item(Kind.LinearProgress, d.strings) { it.copy(size = CONTENT_W, value = 70, wavy = true) }, y = week.top + 136)
        week.run(listOf("fitness_center", "directions_run", "self_improvement").mapIndexed { i, icon ->
            item(Kind.Chip, d.strings) {
                it.copy(label = if (ar) listOf("قوة", "جري", "إطالة")[i] else listOf("Strength", "Run", "Stretch")[i], checked = i == 0,
                    variant = if (i == 0) Variant.Tonal else Variant.Outlined)
            }
        }, y = week.top + 192)
        week.run(listOf(
            item(Kind.ListItem, d.strings) {
                it.copy(label = if (ar) "الاثنين · دفع" else "Monday · Push", supporting = if (ar) "٨ تمارين · ٥٥ دقيقة" else "8 sets · 55 min", icon = "fitness_center", size = CONTENT_W,
                    action = Action(session.frame.id, Transition.SlideLeft))
            },
            item(Kind.ListItem, d.strings) { it.copy(label = if (ar) "الأربعاء · سحب" else "Wednesday · Pull", supporting = if (ar) "٨ تمارين · ٥٠ دقيقة" else "8 sets · 50 min", icon = "fitness_center", size = CONTENT_W) },
            item(Kind.ListItem, d.strings) { it.copy(label = if (ar) "الجمعة · أرجل" else "Friday · Legs", supporting = if (ar) "٦ تمارين · ٤٥ دقيقة" else "6 sets · 45 min", icon = "fitness_center", size = CONTENT_W) },
        ), axis = ShapeAxis.Y, y = week.top + 252)
        week.add(item(Kind.ExtendedFab, d.strings) {
            it.copy(label = if (ar) "سجّل تمريناً" else "Log workout", icon = "add", size2 = 56, variant = Variant.Filled, action = Action(session.frame.id, Transition.SlideLeft))
        }, x = week.frame.x + PHONE_W - PHONE_MARGIN - 180, y = week.top + PHONE_H - 104 - 72)

        session.add(item(Kind.TopAppBar, d.strings) {
            it.copy(label = if (ar) "دفع" else "Push", icon = "arrow_back", icon2 = "timer", size = PHONE_W, size2 = 64, actions = mapOf("icon" to Action(BACK, Transition.SlideLeft)))
        }, x = session.frame.x, y = session.top)
        d.text(session, if (ar) "٥٥ دقيقة" else "55 minutes", 45, session.top + 96, bold = true)
        session.add(item(Kind.Tabs, d.strings) {
            it.copy(size = PHONE_W, selected = 0, tabs = listOf(NavTab("", if (ar) "التمارين" else "Exercises"), NavTab("", if (ar) "المجموعات" else "Sets"), NavTab("", if (ar) "ملاحظات" else "Notes")))
        }, x = session.frame.x, y = session.top + 176)
        session.run(listOf(
            item(Kind.ListItem, d.strings) { it.copy(label = if (ar) "بنش برس" else "Bench press", supporting = "4 × 8 · 60 kg", icon = "fitness_center", size = CONTENT_W) },
            item(Kind.ListItem, d.strings) { it.copy(label = if (ar) "كتف أمامي" else "Shoulder press", supporting = "4 × 10 · 22 kg", icon = "fitness_center", size = CONTENT_W) },
            item(Kind.ListItem, d.strings) { it.copy(label = if (ar) "ترايسبس" else "Triceps rope", supporting = "3 × 12 · 20 kg", icon = "fitness_center", size = CONTENT_W) },
        ), axis = ShapeAxis.Y, y = session.top + 248)
        session.add(item(Kind.Button, d.strings) {
            it.copy(label = if (ar) "أنهِ التمرين" else "Finish workout", icon = "check", variant = Variant.Filled, size = CONTENT_W, action = Action(BACK, Transition.SlideLeft))
        }, y = session.top + PHONE_H - 104 - 72)

        return d.doc(if (ar) "سجل التمارين" else "Workout log", "blue")
    }

    /* ---------------- Plant care ---------------- */
    fun plantCare(lang: Lang): Doc {
        val d = Draft(s(lang)); val ar = lang == Lang.Ar
        val garden = d.screen(0, if (ar) "نباتاتي" else "My plants")
        val plant = d.screen(1, if (ar) "النبتة" else "Plant")

        garden.add(item(Kind.TopAppBar, d.strings) {
            it.copy(label = if (ar) "العناية بالنبات" else "Plant care", icon = "menu", icon2 = "notifications", size = PHONE_W, size2 = 64)
        }, x = garden.frame.x, y = garden.top)
        d.text(garden, if (ar) "٣ نباتات تحتاج ماء اليوم" else "3 plants need water today", 16, garden.top + 96)
        garden.run(listOf(
            item(Kind.ListItem, d.strings) {
                it.copy(label = if (ar) "المونستيرا" else "Monstera", supporting = if (ar) "اسقِها اليوم" else "Water today", icon = "water_drop", size = CONTENT_W,
                    action = Action(plant.frame.id, Transition.SlideLeft))
            },
            item(Kind.ListItem, d.strings) { it.copy(label = if (ar) "الصبار" else "Cactus", supporting = if (ar) "بعد ٥ أيام" else "In 5 days", icon = "eco", size = CONTENT_W) },
            item(Kind.ListItem, d.strings) { it.copy(label = if (ar) "السرخس" else "Fern", supporting = if (ar) "اسقِها اليوم" else "Water today", icon = "water_drop", size = CONTENT_W) },
            item(Kind.ListItem, d.strings) { it.copy(label = if (ar) "الريحان" else "Basil", supporting = if (ar) "بعد يومين" else "In 2 days", icon = "grass", size = CONTENT_W) },
        ), axis = ShapeAxis.Y, y = garden.top + 140)
        garden.add(item(Kind.ExtendedFab, d.strings) {
            it.copy(label = if (ar) "أضف نبتة" else "Add plant", icon = "add", size2 = 56, variant = Variant.Filled, action = Action(plant.frame.id, Transition.SlideLeft))
        }, x = garden.frame.x + PHONE_W - PHONE_MARGIN - 150, y = garden.top + PHONE_H - 104 - 72)

        plant.add(item(Kind.TopAppBar, d.strings) {
            it.copy(label = if (ar) "المونستيرا" else "Monstera", icon = "arrow_back", icon2 = "more_vert", size = PHONE_W, size2 = 64, actions = mapOf("icon" to Action(BACK, Transition.SlideLeft)))
        }, x = plant.frame.x, y = plant.top)
        plant.add(item(Kind.Image, d.strings) { it.copy(size = CONTENT_W, size2 = 220, icon = "local_florist") }, y = plant.top + 88)
        d.text(plant, if (ar) "مونستيرا دليسيوزا" else "Monstera deliciosa", 28, plant.top + 328, bold = true)
        d.text(plant, if (ar) "ضوء غير مباشر · رطوبة متوسطة" else "Indirect light · medium humidity", 16, plant.top + 376)
        plant.run(listOf(
            item(Kind.ListItem, d.strings) { it.copy(label = if (ar) "اسقِها كل ٣ أيام" else "Water every 3 days", icon = "water_drop", size = CONTENT_W) },
            item(Kind.ListItem, d.strings) { it.copy(label = if (ar) "سمّدها كل شهر" else "Feed once a month", icon = "compost", size = CONTENT_W) },
        ), axis = ShapeAxis.Y, y = plant.top + 424)
        plant.add(item(Kind.Button, d.strings) {
            it.copy(label = if (ar) "سجّل السقاية" else "Mark watered", icon = "water_drop", variant = Variant.Filled, size = CONTENT_W, action = Action(BACK, Transition.SlideLeft))
        }, y = plant.top + PHONE_H - 104 - 72)

        return d.doc(if (ar) "العناية بالنبات" else "Plant care", "green")
    }

    /* ---------------- Pantry ---------------- */
    fun pantry(lang: Lang): Doc {
        val d = Draft(s(lang)); val ar = lang == Lang.Ar
        val home = d.screen(0, if (ar) "الرئيسية" else "Home")
        val recipe = d.screen(1, if (ar) "الوصفة" else "Recipe")
        val cooking = d.screen(2, if (ar) "الطهي" else "Cooking")

        home.add(item(Kind.TopAppBar, d.strings) {
            it.copy(label = if (ar) "ماذا نطبخ اليوم؟" else "What's for dinner", icon = "menu", icon2 = "more_vert", size = PHONE_W, size2 = 64)
        }, x = home.frame.x, y = home.top)
        home.add(item(Kind.SearchBar, d.strings) {
            it.copy(label = if (ar) "ابحث عن وصفة" else "Search recipes", icon = "search", icon2 = "mic", size = CONTENT_W)
        }, y = home.top + 88)
        home.run(listOf("all", "quick", "veg", "dessert").mapIndexed { i, tag ->
            item(Kind.Chip, d.strings) {
                it.copy(
                    label = if (ar) listOf("الكل", "سريع", "نباتي", "حلويات")[i] else listOf("All", "Quick", "Vegetarian", "Dessert")[i],
                    checked = i == 0, variant = if (i == 0) Variant.Tonal else Variant.Outlined,
                )
            }
        }, y = home.top + 160)
        d.text(home, if (ar) "اختيارات اليوم" else "Today's picks", 22, home.top + 216)
        home.run(listOf(
            item(Kind.Card, d.strings) {
                it.copy(label = if (ar) "معكرونة بالطماطم" else "Roast tomato pasta", supporting = if (ar) "٣٠ دقيقة · إيطالي" else "30 min · Italian",
                    size = HALF_W, size2 = 188, variant = Variant.Elevated, action = Action(recipe.frame.id, Transition.SlideLeft))
            },
            item(Kind.Card, d.strings) {
                it.copy(label = if (ar) "حمّص بالليمون" else "Lemon chickpeas", supporting = if (ar) "٢٠ دقيقة · نباتي" else "20 min · Vegan",
                    size = HALF_W, size2 = 188, variant = Variant.Elevated, action = Action(recipe.frame.id, Transition.SlideLeft))
            },
        ), y = home.top + 252)
        d.text(home, if (ar) "شوهدت مؤخراً" else "Recently viewed", 22, home.top + 464)
        home.run(listOf(
            item(Kind.ListItem, d.strings) { it.copy(label = if (ar) "روبيان بالثوم" else "Garlic butter shrimp", supporting = if (ar) "فُتح أمس" else "Last opened yesterday", icon = "restaurant", size = CONTENT_W, action = Action(recipe.frame.id, Transition.SlideLeft)) },
            item(Kind.ListItem, d.strings) { it.copy(label = if (ar) "خضار بالفرن" else "Sheet-pan vegetables", supporting = if (ar) "فُتح قبل ٣ أيام" else "Last opened 3 days ago", icon = "eco", size = CONTENT_W) },
            item(Kind.ListItem, d.strings) { it.copy(label = if (ar) "شوفان الليل" else "Overnight oats", supporting = if (ar) "فُتح الأسبوع الماضي" else "Last opened last week", icon = "breakfast_dining", size = CONTENT_W) },
        ), axis = ShapeAxis.Y, y = home.top + 510)
        home.add(item(Kind.ExtendedFab, d.strings) {
            it.copy(label = if (ar) "وصفة جديدة" else "New recipe", icon = "add", size2 = 56, variant = Variant.Filled, action = Action(recipe.frame.id, Transition.SlideUp))
        }, x = home.frame.x + PHONE_W - PHONE_MARGIN - 160, y = home.top + PHONE_H - 104 - 72)
        home.add(item(Kind.BottomNav, d.strings) {
            it.copy(size = PHONE_W, selected = 0, tabs = listOf(
                NavTab("home", if (ar) "الرئيسية" else "Home"), NavTab("menu_book", if (ar) "الوصفات" else "Recipes"),
                NavTab("favorite", if (ar) "المحفوظ" else "Saved"), NavTab("settings", if (ar) "الإعدادات" else "Settings"),
            ), actions = mapOf("tab:1" to Action(recipe.frame.id), "tab:0" to Action(BACK)))
        }, x = home.frame.x, y = home.top + PHONE_H - 104)

        recipe.add(item(Kind.TopAppBar, d.strings) {
            it.copy(label = if (ar) "معكرونة بالطماطم" else "Roast tomato pasta", icon = "arrow_back", icon2 = "favorite", size = PHONE_W, size2 = 64,
                actions = mapOf("icon" to Action(BACK, Transition.SlideLeft)))
        }, x = recipe.frame.x, y = recipe.top)
        recipe.add(item(Kind.Tabs, d.strings) {
            it.copy(size = PHONE_W, selected = 0, tabs = listOf(
                NavTab("", if (ar) "المكوّنات" else "Ingredients"), NavTab("", if (ar) "الخطوات" else "Steps"), NavTab("", if (ar) "ملاحظات" else "Notes"),
            ))
        }, x = recipe.frame.x, y = recipe.top + 64)
        recipe.add(item(Kind.Image, d.strings) { it.copy(size = CONTENT_W, size2 = 220, icon = "ramen_dining") }, y = recipe.top + 128)
        d.text(recipe, if (ar) "٢٥ دقيقة · سهل · ٤ أشخاص" else "25 min · Easy · 4 servings", 16, recipe.top + 368)
        recipe.run(listOf("rigatoni", "oil", "garlic", "tomatoes", "basil").mapIndexed { i, _ ->
            item(Kind.ListItem, d.strings) {
                it.copy(label = if (ar) listOf("٤٠٠ غ معكرونة", "ملعقتان زيت زيتون", "٣ فصوص ثوم", "علبة طماطم", "حزمة ريحان")[i]
                else listOf("400 g rigatoni", "2 tbsp olive oil", "3 garlic cloves", "1 can tomatoes", "A handful of basil")[i],
                    icon = "check_circle", size = CONTENT_W, supporting = null)
            }
        }, axis = ShapeAxis.Y, y = recipe.top + 412)
        recipe.add(item(Kind.Button, d.strings) {
            it.copy(label = if (ar) "ابدأ الطهي" else "Start cooking", icon = "play_arrow", variant = Variant.Filled, size = CONTENT_W,
                action = Action(cooking.frame.id, Transition.SlideUp))
        }, y = recipe.top + 412 + 5 * 75 + 16)

        cooking.add(item(Kind.TopAppBar, d.strings) {
            it.copy(label = if (ar) "الطهي" else "Cooking", icon = "close", size = PHONE_W, size2 = 64, actions = mapOf("icon" to Action(BACK, Transition.SlideDown)))
        }, x = cooking.frame.x, y = cooking.top)
        cooking.add(item(Kind.LinearProgress, d.strings) { it.copy(size = CONTENT_W, value = 40, wavy = true) }, y = cooking.top + 88)
        d.text(cooking, if (ar) "الخطوة ٢ من ٥" else "Step 2 of 5", 16, cooking.top + 124)
        d.text(cooking, if (ar) "اترك الصلصة تنضج" else "Simmer the sauce", 28, cooking.top + 168, bold = true)
        d.text(cooking, if (ar) "خفّف النار، أضف الطماطم واتركها تنضج بهدوء عشر دقائق مع تحريكها أحياناً."
            else "Lower the heat, add the tomatoes and let the sauce bubble gently for ten minutes, stirring now and then.",
            16, cooking.top + 220)
        d.text(cooking, "04:32", 45, cooking.top + 330, bold = true, x = cooking.frame.x + 150)
        cooking.run(listOf(
            item(Kind.IconButton, d.strings) { it.copy(icon = "pause", variant = Variant.Tonal, size = 64) },
            item(Kind.IconButton, d.strings) { it.copy(icon = "refresh", variant = Variant.Outlined, size = 64) },
        ), x = cooking.frame.x + PHONE_W / 2 - 72, y = cooking.top + 410)
        cooking.run(listOf(
            item(Kind.Button, d.strings) { it.copy(label = if (ar) "رجوع" else "Back", icon = "arrow_back", variant = Variant.Outlined, size = HALF_W, action = Action(recipe.frame.id, Transition.SlideDown)) },
            item(Kind.Button, d.strings) { it.copy(label = if (ar) "الخطوة التالية" else "Next step", icon = "arrow_forward", icon2 = null, variant = Variant.Filled, size = HALF_W) },
        ), y = cooking.top + PHONE_H - 104 - 72)

        return d.doc(if (ar) "المطبخ" else "Pantry", "purple")
    }

    val all: List<Template> = listOf(
        Template("readingList", "amber", "Reading list", "قائمة القراءة", ::readingList),
        Template("budget", "teal", "Budget", "الميزانية", ::budget),
        Template("trips", "coral", "Trips", "رحلاتي", ::trips),
        Template("workoutLog", "blue", "Workout log", "سجل التمارين", ::workoutLog),
        Template("plantCare", "green", "Plant care", "العناية بالنبات", ::plantCare),
        Template("pantry", "purple", "Pantry", "المطبخ", ::pantry),
    )

    fun byKey(key: String): Template? = all.firstOrNull { it.key == key }
}
