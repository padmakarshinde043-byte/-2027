package com.bachatgat.app.data.security

import com.bachatgat.app.data.local.MemberEntity

/**
 * Auto-generates deterministic 3-initial + "2027" member login passwords from Marathi or English names.
 * Example: "श्री. पद्माकर चंद्रकांत शिंदे" -> "pcs2027".
 */
object MemberPasswordGenerator {

    private const val PASSWORD_SUFFIX = "2027"

    private val HONORIFICS = setOf(
        "श्री", "सौ", "श्रीमती", "श्रीमान", "कु", "कुमारी", "डॉ", "कै", "अॅड", "प्रा", "मा", "हभप",
        "shri", "smt", "sau", "mr", "mrs", "ms", "miss", "dr", "adv", "prof", "late"
    )

    private val LEADING_HONORIFIC_REGEX = Regex(
        """^\s*((?:श्री|सौ|श्रीमती|श्रीमान|कुमारी|कु|डॉ|कै|अॅड|प्रा|मा|ह\.?भ\.?प|shri|smt|sau|mr|mrs|ms|miss|dr|adv|prof|late)\.?\s*)+""",
        RegexOption.IGNORE_CASE
    )

    fun defaultPasswordForMember(rawName: String): String {
        val initials = extractThreeInitials(rawName)
        return "$initials$PASSWORD_SUFFIX"
    }

    fun hashMemberDefaultPassword(rawName: String): String {
        val chars = defaultPasswordForMember(rawName).toCharArray()
        return try {
            PasswordHasher.hashPassword(chars)
        } finally {
            chars.fill('\u0000')
        }
    }

    fun verifyMemberPassword(inputPassword: String, member: MemberEntity): Boolean {
        val trimmed = inputPassword.trim()
        if (trimmed.isEmpty()) return false
        if (member.passwordHash.isNotBlank()) {
            val chars = trimmed.toCharArray()
            return try {
                PasswordHasher.verifyPassword(chars, member.passwordHash)
            } finally {
                chars.fill('\u0000')
            }
        }
        return trimmed.equals(defaultPasswordForMember(member.name), ignoreCase = true)
    }

    fun extractThreeInitials(rawName: String): String {
        val stripped = rawName.trim().replace(LEADING_HONORIFIC_REGEX, "")
        val tokens = stripped
            .split(Regex("""[\s.,/\\\-_()]+"""))
            .map { it.trim() }
            .filter { token ->
                token.isNotEmpty() && token.lowercase() !in HONORIFICS
            }

        if (tokens.isEmpty()) return "mbr"

        val initials = mutableListOf<Char>()
        for (token in tokens) {
            val ch = firstAsciiInitial(token) ?: continue
            initials += ch
            if (initials.size == 3) break
        }

        // If fewer than 3 tokens (e.g., First + Last only), derive remaining chars from tokens deterministically
        if (initials.size < 3) {
            val fallbackSource = tokens.joinToString("")
            for (i in fallbackSource.indices) {
                if (initials.size >= 3) break
                val ch = transliterateCharOrNull(fallbackSource[i]) ?: continue
                if (initials.isEmpty() || (i > 0 && initials.size < 3)) {
                    initials += ch
                }
            }
        }

        while (initials.size < 3) {
            initials += initials.lastOrNull() ?: 'm'
        }

        return initials.take(3).joinToString("")
    }

    private fun firstAsciiInitial(token: String): Char? {
        if (token.isEmpty()) return null
        // Special Marathi conjuncts at start of word: ज्ञ (Dnyaneshwar -> d), क्ष (Kshirsagar -> k)
        if (token.startsWith("\u091C\u094D\u091E")) return 'd' // ज्ञ
        if (token.startsWith("\u0915\u094D\u0937")) return 'k' // क्ष

        for (ch in token) {
            val mapped = transliterateCharOrNull(ch)
            if (mapped != null) return mapped
        }
        return null
    }

    private fun transliterateCharOrNull(ch: Char): Char? {
        if (ch in 'a'..'z') return ch
        if (ch in 'A'..'Z') return ch.lowercaseChar()
        return when (ch) {
            'अ', 'आ', 'ऐ', 'औ', 'अ', 'ॲ', 'ऑ' -> 'a'
            'इ', 'ई' -> 'i'
            'उ', 'ऊ' -> 'u'
            'ऋ' -> 'r'
            'ए' -> 'e'
            'ओ' -> 'o'
            'क', 'ख', 'क़', 'ख़' -> 'k'
            'ग', 'घ', 'ग़' -> 'g'
            'ङ', 'ण', 'न', 'ञ' -> 'n'
            'च', 'छ' -> 'c'
            'ज', 'झ', 'ज़' -> 'j'
            'ट', 'ठ', 'त', 'थ' -> 't'
            'ड', 'ढ', 'द', 'ध', 'ड़', 'ढ़' -> 'd'
            'प', 'फ', 'फ़' -> 'p'
            'ब', 'भ' -> 'b'
            'म' -> 'm'
            'य' -> 'y'
            'र' -> 'r'
            'ल', 'ळ' -> 'l'
            'व' -> 'v'
            'श', 'ष', 'स' -> 's'
            'ह' -> 'h'
            else -> null
        }
    }
}
