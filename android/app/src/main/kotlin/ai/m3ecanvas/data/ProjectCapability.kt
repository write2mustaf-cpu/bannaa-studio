package ai.m3ecanvas.data

/**
 * What this device can actually do with a kind of project. The honest answer today is that none of
 * the six source kinds can be compiled on the phone: the app carries no Kotlin compiler, no javac and
 * no d8, and Android runs DEX on ART rather than JVM bytecode. The reasons live here, in one place,
 * so the screen and the tests cannot drift from the truth.
 */
data class ProjectCapability(
    val buildHere: Boolean,
    val short: String,
    val why: String,
    val fix: String,
)

object ProjectCapabilities {

    private const val NO_COMPILER =
        "الهاتف لا يحمل مترجم Kotlin ولا javac ولا d8، فلا سبيل لتحويل ملفات المصدر إلى dex. " +
            "محرّك البناء داخل التطبيق يبني تصاميم M3E فقط (يعيد تغليف dex جاهز مضمّن مع الموارد)، " +
            "ولا يترجم مشاريع مصادر."

    fun of(kind: ProjectKind): ProjectCapability = when (kind) {
        ProjectKind.Compose, ProjectKind.AndroidXml, ProjectKind.MaterialYou -> ProjectCapability(
            buildHere = false,
            short = "تصدير فقط: لا مترجم على الهاتف",
            why = NO_COMPILER,
            fix = "صدّر المشروع (ZIP) وابنِه على حاسوب بـ ./gradlew assembleDebug. " +
                "أو استخدم المصمم المرئي: هو يبني APK على الهاتف لأنه لا يترجم شيئاً.",
        )

        ProjectKind.LibraryAar -> ProjectCapability(
            buildHere = false,
            short = "تصدير فقط: AAR يحتاج aapt2 وd8",
            why = "بناء AAR يحتاج aapt2 لدمج الموارد وd8 لتحويل الأصناف، وكلاهما غير موجود داخل التطبيق. $NO_COMPILER",
            fix = "صدّر المشروع وابنِه بـ ./gradlew assembleRelease على حاسوب.",
        )

        ProjectKind.JavaLib -> ProjectCapability(
            buildHere = false,
            short = "تصدير فقط: JAR يحتاج javac",
            why = "صنع JAR يحتاج تجميع Java أولاً، ولا يوجد javac في أندرويد. $NO_COMPILER",
            fix = "صدّر المشروع وابنِه بـ ./gradlew jar على حاسوب.",
        )

        ProjectKind.JavaConsole -> ProjectCapability(
            buildHere = false,
            short = "تصدير فقط: لا JVM على أندرويد",
            why = "تشغيل صنف Java يحتاج آلة جافا افتراضية. أندرويد يشغّل ART على dex لا JVM، " +
                "ولا يمكن تحويل الصنف إلى dex بدون d8. $NO_COMPILER",
            fix = "صدّر المشروع وشغّله بـ java على حاسوب، أو استخدم الطرفية الخارجية.",
        )
    }

    /** one sentence for the top of the picker, so nobody expects a build that cannot happen */
    const val BANNER =
        "هذه الأنواع تُنشأ وتُصدَّر من الهاتف، لكن تجميعها إلى APK/AAR/JAR يحتاج مترجماً غير موجود في التطبيق. " +
            "للبناء على الهاتف استخدم المصمم المرئي."
}
