package ai.m3ecanvas

import ai.m3ecanvas.core.Action
import ai.m3ecanvas.core.CONTENT_W
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.FRAME_GAP
import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.Group
import ai.m3ecanvas.core.HALF_W
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.core.NavTab
import ai.m3ecanvas.core.PHONE_H
import ai.m3ecanvas.core.PHONE_MARGIN
import ai.m3ecanvas.core.PHONE_W
import ai.m3ecanvas.core.ShapeAxis
import ai.m3ecanvas.core.Strings
import ai.m3ecanvas.core.ThemeDoc
import ai.m3ecanvas.core.Transition
import ai.m3ecanvas.core.Variant
import ai.m3ecanvas.core.makeItem
import ai.m3ecanvas.core.stringsOf
import ai.m3ecanvas.core.uid

/**
 * The Pantry design the acceptance tests walk through, built here rather than shipped as a template.
 * The app has no built-in projects any more, so the fixture lives with the tests.
 */
object PantryFixture {

    private const val BACK_TARGET = "back"

    fun design(lang: Lang = Lang.En): Doc = pantry(lang)

    private fun item(kind: Kind, strings: Strings, block: (Item) -> Item = { it }): Item = block(makeItem(kind, strings))

    private class Screen(val frame: Frame, val groups: MutableList<Group>) {
        val left get() = frame.x + PHONE_MARGIN
        val top get() = frame.y
        fun add(item: Item, x: Int = left, y: Int) {
            groups += Group(uid(), x, y, ShapeAxis.X, listOf(item))
        }

        fun run(items: List<Item>, x: Int = left, y: Int, axis: ShapeAxis = ShapeAxis.X) {
            groups += Group(uid(), x, y, axis, items)
        }
    }

    private fun screen(index: Int, name: String, groups: MutableList<Group>, y: Int = 0): Screen {
        val frame = Frame(uid(), name, index * (PHONE_W + FRAME_GAP), y)
        return Screen(frame, groups)
    }

    private fun doc(title: String, palette: String, frames: List<Frame>, groups: List<Group>) = Doc(
        groups = groups, frames = frames, paletteKey = palette, title = title, theme = ThemeDoc(),
    )

    /* ---------------- Pantry ---------------- */
    fun pantry(lang: Lang = Lang.En): Doc {
        val s = stringsOf(lang)
        val groups = mutableListOf<Group>()
        val frames = mutableListOf<Frame>()

        val home = screen(0, if (lang == Lang.Ar) "الرئيسية" else "Home", groups)
        val recipe = screen(1, if (lang == Lang.Ar) "الوصفة" else "Recipe", groups)
        val cooking = screen(2, if (lang == Lang.Ar) "الطهي" else "Cooking", groups)
        frames += home.frame; frames += recipe.frame; frames += cooking.frame

        fun t(text: String, size: Int, y: Int, x: Int = home.left, bold: Boolean = false) {
            groups += Group(uid(), x, y, ShapeAxis.X, listOf(item(Kind.Text, s) { it.copy(label = text, size = size, bold = bold, id = uid()) }))
        }

        /* Home */
        home.add(item(Kind.TopAppBar, s) { it.copy(label = "What's for dinner", icon = "menu", icon2 = "more_vert", size = PHONE_W, size2 = 64, id = uid()) }, x = home.frame.x, y = home.top)
        home.add(item(Kind.SearchBar, s) { it.copy(label = "Search recipes", icon = "search", icon2 = "mic", size = CONTENT_W, id = uid()) }, y = home.top + 88)
        home.run(
            listOf("All", "Quick", "Vegetarian", "Dessert").map { label ->
                item(Kind.Chip, s) { it.copy(label = label, checked = label == "All", variant = if (label == "All") Variant.Tonal else Variant.Outlined, id = uid()) }
            }, y = home.top + 160,
        )
        t("Today's picks", 22, home.top + 216)
        home.run(
            listOf(
                item(Kind.Card, s) { it.copy(label = "Roast tomato pasta", supporting = "30 min · Italian", size = HALF_W, size2 = 188, variant = Variant.Elevated, id = uid()) },
                item(Kind.Card, s) { it.copy(label = "Lemon chickpeas", supporting = "20 min · Vegan", size = HALF_W, size2 = 188, variant = Variant.Elevated, id = uid()) },
            ), y = home.top + 252,
        )
        t("Recently viewed", 22, home.top + 464)
        home.run(
            listOf(
                item(Kind.ListItem, s) { it.copy(label = "Garlic butter shrimp", supporting = "Last opened yesterday", icon = "restaurant", size = CONTENT_W, id = uid()) },
                item(Kind.ListItem, s) { it.copy(label = "Sheet-pan vegetables", supporting = "Last opened 3 days ago", icon = "eco", size = CONTENT_W, id = uid()) },
                item(Kind.ListItem, s) { it.copy(label = "Overnight oats", supporting = "Last opened last week", icon = "breakfast_dining", size = CONTENT_W, id = uid()) },
            ), axis = ShapeAxis.Y, y = home.top + 510,
        )
        home.add(
            item(Kind.ExtendedFab, s) {
                it.copy(label = "New recipe", icon = "add", size2 = 56, variant = Variant.Filled,
                    action = Action(recipe.frame.id, Transition.SlideUp), id = uid())
            },
            x = home.frame.x + PHONE_W - PHONE_MARGIN - 160, y = home.top + PHONE_H - 104 - 72,
        )
        home.add(
            item(Kind.BottomNav, s) {
                it.copy(size = PHONE_W, selected = 0, tabs = listOf(
                    NavTab("home", "Home"), NavTab("menu_book", "Recipes"), NavTab("favorite", "Saved"), NavTab("settings", "Settings"),
                ), actions = mapOf("tab:1" to Action(recipe.frame.id), "tab:0" to Action(BACK_TARGET)), id = uid())
            }, x = home.frame.x, y = home.top + PHONE_H - 104,
        )

        /* Recipe */
        recipe.add(item(Kind.TopAppBar, s) { it.copy(label = "Roast tomato pasta", icon = "arrow_back", icon2 = "favorite", size = PHONE_W, size2 = 64, action = Action(BACK_TARGET, Transition.SlideLeft), actions = mapOf("icon" to Action(BACK_TARGET, Transition.SlideLeft)), id = uid()) }, x = recipe.frame.x, y = recipe.top)
        recipe.add(
            item(Kind.Tabs, s) {
                it.copy(size = PHONE_W, selected = 0, tabs = listOf(NavTab("", "Ingredients"), NavTab("", "Steps"), NavTab("", "Notes")), id = uid())
            }, x = recipe.frame.x, y = recipe.top + 64,
        )
        recipe.add(item(Kind.Image, s) { it.copy(size = CONTENT_W, size2 = 220, icon = "ramen_dining", id = uid()) }, y = recipe.top + 128)
        recipe.add(item(Kind.Text, s) { it.copy(label = "25 min · Easy · 4 servings", size = 16, id = uid()) }, y = recipe.top + 368)
        recipe.run(
            listOf("400 g rigatoni", "2 tbsp olive oil", "3 garlic cloves", "1 can tomatoes", "A handful of basil").map { label ->
                item(Kind.ListItem, s) { it.copy(label = label, icon = "check_circle", size = CONTENT_W, supporting = null, id = uid()) }
            }, axis = ShapeAxis.Y, y = recipe.top + 412,
        )
        recipe.add(
            item(Kind.Button, s) {
                it.copy(label = "Start cooking", icon = "play_arrow", variant = Variant.Filled, size = CONTENT_W, action = Action(cooking.frame.id, Transition.SlideUp), id = uid())
            }, y = recipe.top + 412 + 5 * 75 + 16,
        )

        /* Cooking */
        cooking.add(item(Kind.TopAppBar, s) { it.copy(label = "Cooking", icon = "close", size = PHONE_W, size2 = 64, action = Action(BACK_TARGET, Transition.SlideDown), actions = mapOf("icon" to Action(BACK_TARGET, Transition.SlideDown)), id = uid()) }, x = cooking.frame.x, y = cooking.top)
        cooking.add(item(Kind.LinearProgress, s) { it.copy(size = CONTENT_W, value = 40, wavy = true, id = uid()) }, y = cooking.top + 88)
        cooking.add(item(Kind.Text, s) { it.copy(label = "Step 2 of 5", size = 16, id = uid()) }, y = cooking.top + 124)
        cooking.add(item(Kind.Text, s) { it.copy(label = "Simmer the sauce", size = 28, bold = true, id = uid()) }, y = cooking.top + 168)
        cooking.add(item(Kind.Text, s) { it.copy(label = "Lower the heat, add the tomatoes and let the sauce bubble gently for ten minutes, stirring now and then.", size = 16, id = uid()) }, y = cooking.top + 220)
        cooking.add(item(Kind.Text, s) { it.copy(label = "04:32", size = 45, bold = true, id = uid()) }, x = cooking.frame.x + 150, y = cooking.top + 330)
        cooking.run(
            listOf(
                item(Kind.IconButton, s) { it.copy(icon = "pause", variant = Variant.Tonal, size = 64, id = uid()) },
                item(Kind.IconButton, s) { it.copy(icon = "refresh", variant = Variant.Outlined, size = 64, id = uid()) },
            ), x = cooking.frame.x + PHONE_W / 2 - 72, y = cooking.top + 410,
        )
        cooking.run(
            listOf(
                item(Kind.Button, s) { it.copy(label = "Back", icon = "arrow_back", variant = Variant.Outlined, size = HALF_W, action = Action(recipe.frame.id, Transition.SlideDown), id = uid()) },
                item(Kind.Button, s) { it.copy(label = "Next step", icon = "arrow_forward", icon2 = null, variant = Variant.Filled, size = HALF_W, id = uid()) },
            ), y = cooking.top + PHONE_H - 104 - 72,
        )

        return doc(if (lang == Lang.Ar) "المطبخ" else "Pantry", "purple", frames, groups)
    }
}
