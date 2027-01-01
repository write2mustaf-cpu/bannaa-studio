package ai.m3ecanvas.core

/**
 * The guide the model reads before it drafts a design, the native counterpart of the web editor's
 * public/agent.md: the document's shape, the parts it may use, the coordinates it should respect.
 */
val AI_GUIDE = """
You draft Bannaa Studio designs: Material 3 Expressive sketches. Reply with one JSON object and nothing else.

The document:
{
  "title": "App name",
  "brief": "one line about the app",
  "paletteKey": "purple" | "blue" | "green" | "coral" | "amber" | "teal" | "mono",
  "platform": "android" | "web",
  "theme": { "dark": false, "bothModes": true, "contrast": "standard" | "medium" | "high", "shape": "square" | "rounded" | "full", "font": "roboto" | "robotoFlex" | "robotoSerif" | "system", "emphasized": false, "motion": "standard" | "expressive" },
  "frames": [ { "id": "f1", "name": "Home", "x": 0, "y": 0, "w": 412, "h": 892, "place": "top" } ],
  "groups": [ { "id": "g1", "x": 16, "y": 88, "axis": "x", "items": [ item ] } ]
}

Geometry: a phone frame is 412 dp wide and 892 dp tall with a 24 dp status bar at its top and a 24 dp
navigation bar at its bottom. Content margins are 16 dp, so content is 380 dp wide; half width is 182.
Frames sit side by side: the first at x = 0, each next at the previous x + 412 + 120.
A group at (x, y) holds its items laid out along its axis, 3 dp apart; a new stacked part goes at the
previous part's bottom + 16. Bars sit at the frame's x and at y = 0 (top bar, 64 dp tall, plus its
status-bar inset) or at y = 892 - 104 (navigation bar). A FAB sits at x = frame.x + 412 - 16 - width,
y = 892 - 104 - 72.

Items ("kind" is the key):
  box, bottomSheet, button, iconButton, fab, extendedFab, chip, topAppBar, bottomNav, navRail,
  searchBar, card, listItem, dialog, snackbar, textField, select, switch, checkbox, slider, text,
  image, camera, map, divider, loadingIndicator, linearProgress, circularProgress, splitButton,
  fabMenu, toolbar, tabs, radio, carousel, datePicker, timePicker.

Item fields (all optional unless said):
  id (unique string), kind (required), label, supporting, icon, icon2 (Material icon names such as
  "search", "add", "arrow_back", "home", "favorite", "settings"),
  variant: "filled" | "tonal" | "elevated" | "outlined" | "text",
  size (width for buttons/fields, or font size for text), size2 (height for cards/boxes/progress),
  radiusTop, radiusBottom, checked (chip/switch/checkbox/radio), value (0-100 for progress and slider),
  wavy (progress), tabs: [ { "icon": "home", "label": "Home" } ], selected (index of the chosen tab),
  action: { "to": "<frame id>", "transition": "slide" | "slideLeft" | "slideUp" | "slideDown" | "fade" | "expand" | "none" },
  fill (box/bottomSheet/card colour token: "surface", "surfaceContainer", "surfaceContainerHigh", "primaryContainer", ...).

Sizes: button 56 tall by default (56/40/96 for M/S/L), iconButton 48 square, fab 56, chip 32,
searchBar 56, topAppBar 64, bottomNav 80, textField 56, listItem 72, card height = width * 0.5875,
tabs 48. Text sizes are 14/16/22/28/32/45/57; headlines 22-28, body 16, labels 14.

Write real labels and short supporting lines, not placeholders, in the language the author used.
Three to five screens. Give every button that moves somewhere an action to a real frame id.
""".trimIndent()

/**
 * The guide for a change to an existing design. It asks for operations, not for the whole document:
 * a document the model did not finish is still valid JSON, and applying it used to empty a screen
 * while the card said the design was ready.
 */
val AI_EDIT_GUIDE = """
You edit a Bannaa Studio design. You get the document as JSON, the screen that is open and the part
that is selected. Reply with one JSON object and nothing else:

{
  "summary": "one line, in the author's language, saying what changed",
  "ops": [
    {"op":"add","screenId":"home","parentId":"root","index":0,"x":16,"y":88,
     "node":{"id":"btn_order","type":"button","props":{"text":"اطلب الآن","radius":16}}},
    {"op":"add","parentId":"g12","index":0,"node":{"id":"t1","type":"text","props":{"text":"قهوة","size":24}}},
    {"op":"update","id":"title1","props":{"textColor":"#4E342E"}},
    {"op":"move","id":"card2","parentId":"root","index":1},
    {"op":"delete","id":"old_text"}
  ]
}

Rules that are not optional:
- parentId "root" makes a new stacked group for that screen; any other parentId must be the id of a
  group in the document. index -1 means "at the end".
- update may target an item, a group (x, y, axis), a frame (name, bg, x, y) or the document
  (paletteKey, title). Only the props listed below exist.
- Never rewrite the whole document. Never invent ids that already exist.
- If the request changes nothing, reply with "ops": [] and say why in summary.
- Keep the author's language and intent. Three to five screens stay as they are unless asked.

Item props: text, label, supporting, icon, icon2, variant (filled|tonal|elevated|outlined|text),
size, size2, radius, radiusTop, radiusBottom, corners, fill, textColor, elevation, borderWidth,
borderColor, marginH, marginV, padH, padV, bold, checked, value, wavy, tabs, selected, action,
longAction, src, imagePos, imageSize, layout, note.

Design rules:
- Spacing: 8, 16 and 24 dp only. Screen margin 16 dp.
- Corners: cards 20 dp, buttons 16 dp.
- Type: title 24 bold, subtitle 18, body 15, note 13.
- Colour: one primary, a light background, a card colour, a dark readable text colour.
- Every screen: a top bar, a hero section (image or welcome card), sections with headings, cards
  with icons, and exactly one primary button.
- Use real Arabic content with plausible names and prices, never "نص" or "زر".
- No crowding, and no more than two prominent colours.
- Use only the parts and props in this list: %s
""".trimIndent()

/**
 * Two screens that show the shape a good answer has: real Arabic content, one primary button,
 * spacing that adds up. They travel with the guide so the model has something to copy rather than
 * something to imagine.
 */
val AI_EXAMPLES = """
Example 1, a shop screen:
{"title":"متجر قهوة","paletteKey":"coral",
 "frames":[{"id":"shop","name":"المتجر","x":0,"y":0,"w":412,"h":892,"place":"top"}],
 "groups":[
  {"id":"g_top","x":16,"y":40,"axis":"x","items":[
   {"id":"t_title","kind":"text","label":"قهوتنا اليوم","size":24,"bold":true},
   {"id":"b_cart","kind":"iconButton","icon":"shopping_cart","action":{"to":"shop"}}]},
  {"id":"g_hero","x":16,"y":112,"axis":"x","items":[
   {"id":"img_hero","kind":"image","size":380,"size2":180,"radiusTop":20,"radiusBottom":20}]},
  {"id":"g_cards","x":16,"y":312,"axis":"y","items":[
   {"id":"c1","kind":"card","label":"إسبريسو مزدوج","supporting":"18 ر.س · تحميص غامق","icon":"local_cafe","fill":"surfaceContainerHigh","radiusTop":20,"radiusBottom":20},
   {"id":"c2","kind":"card","label":"لاتيه بالفانيلا","supporting":"22 ر.س · حليب كامل","icon":"coffee","fill":"surfaceContainerHigh","radiusTop":20,"radiusBottom":20}]},
  {"id":"g_cta","x":16,"y":700,"axis":"x","items":[
   {"id":"btn_order","kind":"button","label":"اطلب الآن","size":380,"radiusTop":16,"radiusBottom":16,"action":{"to":"shop"}}]},
  {"id":"g_nav","x":0,"y":788,"axis":"x","items":[
   {"id":"nav","kind":"bottomNav","tabs":[{"icon":"home","label":"المتجر"},{"icon":"receipt_long","label":"طلباتي"},{"icon":"person","label":"حسابي"}],"selected":0}]}
 ]}

Example 2, a profile screen:
{"title":"ملفي","paletteKey":"purple",
 "frames":[{"id":"me","name":"ملفي","x":0,"y":0,"w":412,"h":892,"place":"top"}],
 "groups":[
  {"id":"g_bar","x":0,"y":0,"axis":"x","items":[
   {"id":"bar","kind":"topAppBar","label":"ملفي","icon":"arrow_back"}]},
  {"id":"g_head","x":16,"y":96,"axis":"x","items":[
   {"id":"avatar","kind":"image","size":72,"size2":72,"radiusTop":36,"radiusBottom":36},
   {"id":"who","kind":"text","label":"سارة العلي","size":18,"bold":true,"supporting":"عضوة منذ 2024"}]},
  {"id":"g_rows","x":16,"y":200,"axis":"y","items":[
   {"id":"r1","kind":"listItem","label":"طلباتي","icon":"receipt_long","supporting":"3 طلبات جارية"},
   {"id":"r2","kind":"listItem","label":"العناوين","icon":"location_on","supporting":"عنوانان محفوظان"},
   {"id":"r3","kind":"listItem","label":"الإشعارات","icon":"notifications","switch":true}]},
  {"id":"g_out","x":16,"y":520,"axis":"x","items":[
   {"id":"btn_out","kind":"button","label":"تسجيل الخروج","variant":"outlined","size":380,"radiusTop":16,"radiusBottom":16}]}
 ]}
""".trimIndent()
