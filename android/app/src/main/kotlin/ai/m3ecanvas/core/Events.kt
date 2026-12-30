package ai.m3ecanvas.core

/**
 * The events a part can carry. One vocabulary, three places that must agree: the inspector that
 * edits them, the preview that plays them, and the runtime that a built APK carries. Anything that
 * only exists in one of the three is a lie, so the kinds live here in the middle.
 */

/** what a tap or a long press means, in the interface language */
fun Action.summary(doc: Doc, s: Strings): String = when (kind) {
    EventKind.Navigate -> doc.frames.firstOrNull { it.id == to }?.name ?: s.eventTarget
    EventKind.Back -> s.eventBack
    EventKind.Link -> url?.takeIf { it.isNotBlank() } ?: s.eventLink
    EventKind.Message -> message?.takeIf { it.isNotBlank() } ?: s.eventMessage
    EventKind.Dialog -> title?.takeIf { it.isNotBlank() } ?: s.eventDialog
    EventKind.Call -> phone?.takeIf { it.isNotBlank() } ?: s.eventCall
    EventKind.Share -> s.eventShare
    EventKind.PickImage -> s.eventPickImage
    EventKind.Send -> s.eventSend
}

/** the kind's name as a chip shows it */
fun EventKind.label(s: Strings): String = when (this) {
    EventKind.Navigate -> s.eventNavigate
    EventKind.Back -> s.eventBack
    EventKind.Link -> s.eventLink
    EventKind.Message -> s.eventMessage
    EventKind.Dialog -> s.eventDialog
    EventKind.Call -> s.eventCall
    EventKind.Share -> s.eventShare
    EventKind.PickImage -> s.eventPickImage
    EventKind.Send -> s.eventSend
}

/** whether the event still lacks the one value it cannot work without */
fun Action.isIncomplete(): Boolean = when (kind) {
    EventKind.Navigate -> to.isBlank()
    EventKind.Link -> url.isNullOrBlank()
    EventKind.Message -> message.isNullOrBlank()
    EventKind.Dialog -> text.isNullOrBlank()
    EventKind.Call -> phone.isNullOrBlank()
    EventKind.Back, EventKind.Share, EventKind.PickImage, EventKind.Send -> false
}

/** switching the kind keeps the old payload but drops what no longer applies */
fun Action.asKind(kind: EventKind): Action = copy(
    kind = kind,
    to = if (kind == EventKind.Navigate) to else "",
    url = if (kind == EventKind.Link) url else null,
    message = if (kind == EventKind.Message) message else null,
    title = if (kind == EventKind.Dialog) title else null,
    text = if (kind == EventKind.Dialog) text else null,
    phone = if (kind == EventKind.Call) phone else null,
)

/**
 * What an event needs from wherever it is played. The preview answers with a snackbar and an in-app
 * dialog; the built app answers with a toast, an AlertDialog and real intents. Neither can skip one:
 * the interface is the contract, so a kind that the runtime forgets does not compile.
 */
interface EventHost {
    fun navigate(frameId: String, transition: Transition)
    fun back()
    fun openLink(url: String)
    fun showMessage(text: String)
    fun showDialog(title: String, text: String)
    fun call(phone: String)
    fun share(text: String)
    fun pickImage()
    fun send(text: String)
}

/** the one place that turns an event into a call on the host */
fun Action.play(host: EventHost) {
    when (kind) {
        EventKind.Navigate -> host.navigate(to, transition)
        EventKind.Back -> host.back()
        EventKind.Link -> host.openLink(url.orEmpty())
        EventKind.Message -> host.showMessage(message.orEmpty())
        EventKind.Dialog -> host.showDialog(title.orEmpty(), text.orEmpty())
        EventKind.Call -> host.call(phone.orEmpty())
        EventKind.Share -> host.share(text ?: message.orEmpty())
        EventKind.PickImage -> host.pickImage()
        EventKind.Send -> host.send(text ?: message.orEmpty())
    }
}

/** a nav bar item's own page: the event stored under `tab:<index>` */
fun Item.tabAction(index: Int): Action? = actions["tab:$index"]
