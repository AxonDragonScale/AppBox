package com.axondragonscale.respire.ui.practice

/** "1.4 L", "2.0 L", "1.25 L", "300 ml"; the unit never breaks onto its own line. */
internal fun formatVolume(ml: Int): String {
    if (ml < 1000) return "$ml\u00A0ml"
    val fraction = (ml % 1000).toString().padStart(3, '0').trimEnd('0')
    return if (fraction.isEmpty()) "${ml / 1000}.0\u00A0L" else "${ml / 1000}.$fraction\u00A0L"
}

/** "250 ml", "2,000 ml"; the unit stays on the same line as the number. */
internal fun formatMlAmount(ml: Int): String = "${grouped(ml)}\u00A0ml"

internal fun grouped(value: Int): String = value.toString()
    .reversed()
    .chunked(3)
    .joinToString(",")
    .reversed()

internal fun waterLogWord(count: Int): String = when (count) {
    1 -> "one log"
    2 -> "two logs"
    3 -> "three logs"
    4 -> "four logs"
    5 -> "five logs"
    6 -> "six logs"
    7 -> "seven logs"
    8 -> "eight logs"
    9 -> "nine logs"
    10 -> "ten logs"
    else -> "$count logs"
}

internal fun waterLogSupport(totalMl: Int, goalMl: Int, count: Int): String =
    "${formatVolume(totalMl)}\u00A0of\u00A0${formatVolume(goalMl)} · ${waterLogWord(count)}."
