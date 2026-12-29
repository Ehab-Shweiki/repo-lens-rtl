package io.github.ehabshweiki.repolens.core

/**
 * كم زرّاً يتسع له الشريط العلوي في الهاتف (P4.54). شريط Material لا يصغّر أزراره: إن زادت مع الرجوع
 * والتقدّم على عرض الشاشة رُسمت فوقهما. فتُحسب الأماكن من العرض، وما لا يتسع ينتقل إلى ⋮.
 */
object BarFit {
    /** عرض زرّ الرمز. */
    const val BUTTON_DP = 48

    /** حاشيتا الشريط (4 من كل جانب). */
    const val EDGES_DP = 8

    /** أقل ما يُترك للعنوان، فيُقرأ أوله ويُلمس لعرضه كاملاً. */
    const val TITLE_MIN_DP = 64

    /**
     * أماكن أزرار الشاشة في شريط بعرض [widthDp]، بعد [fixedButtons] زرّاً حاضراً دائماً (الرجوع، والتقدّم،
     * والتبويبات). واحد على الأقل، فيبقى مكان ⋮.
     */
    fun slots(widthDp: Int, fixedButtons: Int): Int =
        ((widthDp - EDGES_DP - TITLE_MIN_DP - fixedButtons * BUTTON_DP) / BUTTON_DP).coerceAtLeast(1)

    /**
     * كم من [count] زرّاً يظهر في [slots] مكاناً، بالترتيب، والباقي في ⋮ وهو يأخذ مكاناً. [menu]: في الشاشة
     * ⋮ على كل حال (لعناصر مكانها القائمة دائماً)، فيأخذ مكانه ولو اتسع الشريط لها كلها.
     */
    fun shown(count: Int, slots: Int, menu: Boolean = false): Int =
        if (!menu && count <= slots) count else minOf(count, (slots - 1).coerceAtLeast(0))
}
