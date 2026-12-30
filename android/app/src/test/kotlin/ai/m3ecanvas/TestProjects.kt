package ai.m3ecanvas

import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.ui.AppModel

/** opens a document as a project, which is all the tests need now that the app ships no templates */
fun AppModel.openProjectFrom(title: String, doc: Doc) {
    val created = store.create(doc.copy(title = title), title)
    refresh()
    open(created.id)
}
