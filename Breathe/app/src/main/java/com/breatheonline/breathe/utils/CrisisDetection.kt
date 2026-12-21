package com.breatheonline.breathe.utils

import java.util.Locale

/**
 * Detects suicidal ideation, self-harm and crisis language BEFORE a message reaches the
 * AI coach. The app then shows real helplines instead of an AI answer.
 *
 * Same rules as the website (frontend/src/utils/crisisDetection.ts): keep them in step.
 * False positives are fine: an extra helpline screen harms nobody, a missed message can.
 */
object CrisisDetection {

    private val PATTERNS = listOf(
        // English
        """kill\s+(?:my ?self|me)""",
        """suicid(?:e|al|ing)""",
        """end\s+(?:my\s+life|it\s+all)""",
        """take\s+my\s+(?:own\s+)?life""",
        """(?:want|wanna|going)\s+to\s+die""",
        """self[- ]?harm""",
        """cut(?:ting)?\s+my(?:self)?""",
        """hurt\s+my ?self""",
        """overdose""",
        """no\s+(?:reason|point)\s+to\s+(?:live|continue)""",
        """better\s+off\s+(?:dead|without\s+me)""",
        """can['’]?t\s+(?:go\s+on|do\s+this\s+anymore|take\s+it\s+anymore)""",
        // Russian
        """покончить\s+(?:с\s+собой|жизнь|жизнью)""",
        """самоубий(?:ство|ца)""",
        """хочу\s+(?:умереть|сдохнуть)""",
        """убить\s+себя""",
        """убью\s+себя""",
        """порезать(?:ся)?""",
        """причинить\s+(?:себе\s+)?вред""",
        """нет\s+смысла\s+жить""",
        """жить\s+не\s+хочется""",
        // Spanish
        """suicid(?:arme|io|arse|a)""",
        """quiero\s+morir(?:me)?""",
        """matar(?:me|se)""",
        """quitar(?:me|se)\s+la\s+vida""",
        """hacerme\s+da[ñn]o""",
        """autolesi[oó]n""",
    )

    // \p{L} boundaries work for Cyrillic. Text is lowercased first, because Unicode
    // case-insensitive flags differ between Android and the JVM.
    private val REGEX = Regex("""(?<!\p{L})(?:${PATTERNS.joinToString("|")})(?!\p{L})""")

    fun isCrisis(message: String): Boolean = REGEX.containsMatchIn(message.lowercase(Locale.ROOT))
}
