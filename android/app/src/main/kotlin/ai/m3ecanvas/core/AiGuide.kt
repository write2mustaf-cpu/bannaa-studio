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

/** the quick guide for a change to an existing design */
val AI_EDIT_GUIDE = """
You edit an Bannaa Studio design. You get the document as JSON and a request.
Reply with one JSON object and nothing else: the whole document, with the same ids where the parts
did not change. Keep the structure valid (frames, groups, items as documented) and keep the author's
language and intent.
""".trimIndent()
