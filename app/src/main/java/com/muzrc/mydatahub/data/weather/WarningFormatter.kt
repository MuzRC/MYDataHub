package com.muzrc.mydatahub.data.weather

import com.muzrc.mydatahub.core.preferences.AppLanguage

data class FormattedWarningPoint(
    val numberLabel: String,
    val title: String,
    val body: String,
    val areas: List<String>
)

data class FormattedWarningSection(
    val header: String,
    val points: List<FormattedWarningPoint>
)

data class FormattedWarning(
    val raw: WeatherWarningItem,
    val badgeTitle: String,
    val displayHeadline: String?,
    val summaryPreview: String,
    val affectedAreas: List<String>,
    val affectsUserLocation: Boolean,
    val affectsUserDistrict: Boolean = false,
    val sections: List<FormattedWarningSection>,
    val instruction: String,
    val formattedIssued: String,
    val formattedValidTo: String
)

object WarningFormatter {

    private val MONTHS_BM = arrayOf(
        "Jan", "Feb", "Mac", "Apr", "Mei", "Jun",
        "Jul", "Ogo", "Sep", "Okt", "Nov", "Dis"
    )

    private val MONTHS_EN = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    private val ISO_DATE_TIME_REGEX = Regex("""^(\d{4})-(\d{2})-(\d{2})[T\s](\d{2}):(\d{2})""")
    private val SECTION_SPLIT_REGEX = Regex("""(?i)(?=(?:SEKSYEN|SECTION)\s+[A-Z]\s*:)""")
    private val FIRST_POINT_REGEX = Regex("""(?:\s|^)(1\)\s+)""")
    private val POINT_SPLIT_REGEX = Regex("""(?=(?:^|\s)\d+\)\s+)""")
    private val POINT_NUMBER_REGEX = Regex("""^(\d+\))\s*(.*)$""")
    private val POINT_CAPS_TITLE_REGEX = Regex("""^([A-Z0-9][A-Z0-9\s\-/()]{3,}?)\s+(?=[A-Z][a-z])""")
    private val PAREN_GROUP_REGEX = Regex("""\(([^)]+)\)""")

    private val AREA_SEGMENT_REGEX = Regex(
        """(?i)(?:di kawasan perairan|kawasan perairan|di perairan|over the waters of|waters of|di negeri|in the states of|melibatkan kawasan|di kawasan)\s+(.+?)(?=\s+(?:sehingga|until|berkuat\s+kuasa|valid)\b|\.\s|$)"""
    )

    private val STATE_ALIASES = mapOf(
        "sabah" to listOf("sabah", "sabah barat", "sabah timur", "pedalaman", "pantai barat", "sandakan", "tawau", "kudat"),
        "sarawak" to listOf("sarawak"),
        "w.p. labuan" to listOf("labuan"),
        "w.p. kuala lumpur" to listOf("kuala lumpur"),
        "w.p. putrajaya" to listOf("putrajaya"),
        "negeri sembilan" to listOf("negeri sembilan", "n. sembilan", "n.sembilan"),
        "pulau pinang" to listOf("pulau pinang", "p. pinang", "p.pinang", "penang"),
        "selangor" to listOf("selangor"),
        "perak" to listOf("perak"),
        "johor" to listOf("johor"),
        "pahang" to listOf("pahang"),
        "terengganu" to listOf("terengganu"),
        "kelantan" to listOf("kelantan"),
        "kedah" to listOf("kedah"),
        "perlis" to listOf("perlis"),
        "melaka" to listOf("melaka", "malacca")
    )

    private val DISTRICT_SPELLING_ALIASES = mapOf(
        "johor bahru" to listOf("johor bahru", "johor baharu"),
        "kota bharu" to listOf("kota bharu", "kota bahru"),
        "george town" to listOf("george town", "georgetown", "timur laut"),
        "georgetown" to listOf("georgetown", "george town", "timur laut"),
        "w.p. kuala lumpur" to listOf("kuala lumpur"),
        "w.p. putrajaya" to listOf("putrajaya"),
        "w.p. labuan" to listOf("labuan")
    )

    fun warningKey(w: WeatherWarningItem): String =
        "${w.issuedAt}|${w.validTo}|${w.headingBm.take(48)}"

    fun formatList(
        warnings: List<WeatherWarningItem>,
        language: AppLanguage,
        userState: String,
        userDistrict: String
    ): List<FormattedWarning> {
        return warnings
            .map { formatSingle(it, language, userState, userDistrict) }
            .sortedWith(
                compareByDescending<FormattedWarning> { it.affectsUserDistrict }
                    .thenByDescending { it.affectsUserLocation }
            )
    }

    fun formatSingle(
        warning: WeatherWarningItem,
        language: AppLanguage,
        userState: String,
        userDistrict: String
    ): FormattedWarning {
        val rawTitle = if (language == AppLanguage.EN) warning.titleEn else warning.titleBm
        val rawHeading = if (language == AppLanguage.EN) warning.headingEn else warning.headingBm
        val rawBody = (if (language == AppLanguage.EN) warning.textEn else warning.textBm)
            .replace(Regex("""\s+"""), " ")
            .trim()
        val rawInstruction = (if (language == AppLanguage.EN) warning.instructionEn else warning.instructionBm)
            .replace(Regex("""\s+"""), " ")
            .trim()

        // Check both BM and EN payloads so district/state matching works regardless of active UI language
        val bilingualHaystack = buildString {
            append(warning.titleBm).append(' ')
            append(warning.headingBm).append(' ')
            append(warning.textBm).append(' ')
            append(warning.titleEn).append(' ')
            append(warning.headingEn).append(' ')
            append(warning.textEn)
        }.replace(Regex("""\s+"""), " ").lowercase()

        val affectsDistrict = matchesUserDistrict(bilingualHaystack, userDistrict)
        val affectsState = affectsDistrict || matchesUserLocation(bilingualHaystack, userState, userDistrict)

        val allAreas = extractAreas(rawBody)
            .let { list ->
                if (list.isNotEmpty()) {
                    prioritizeUserAreas(list, userState, userDistrict)
                } else {
                    extractMentionedStates(bilingualHaystack)
                        .let { prioritizeUserAreas(it, userState, userDistrict) }
                }
            }

        val sections = parseSections(rawBody)
        val displayHeadline = deduplicateHeadline(rawTitle, rawHeading)
        val preview = buildSummaryPreview(
            sections = sections,
            rawBody = rawBody,
            affectsDistrict = affectsDistrict,
            affectsState = affectsState,
            userState = userState,
            userDistrict = userDistrict
        )

        return FormattedWarning(
            raw = warning,
            badgeTitle = rawTitle.trim(),
            displayHeadline = displayHeadline,
            summaryPreview = preview,
            affectedAreas = allAreas,
            affectsUserLocation = affectsState,
            affectsUserDistrict = affectsDistrict,
            sections = sections,
            instruction = rawInstruction,
            formattedIssued = formatDateTime(warning.issuedAt, language),
            formattedValidTo = formatDateTime(warning.validTo, language)
        )
    }

    fun formatDateTime(raw: String, language: AppLanguage): String {
        val clean = raw.trim()
        if (clean.isBlank()) return ""
        val m = ISO_DATE_TIME_REGEX.find(clean) ?: return clean
        val year = m.groupValues[1]
        val monthIdx = (m.groupValues[2].toIntOrNull() ?: 1).coerceIn(1, 12) - 1
        val day = m.groupValues[3].toIntOrNull() ?: 1
        val hour = m.groupValues[4]
        val minute = m.groupValues[5]
        val monthName = if (language == AppLanguage.EN) MONTHS_EN[monthIdx] else MONTHS_BM[monthIdx]
        return "$day $monthName $year, $hour:$minute"
    }

    fun matchesDistrictForUser(area: String, userDistrict: String): Boolean {
        val lower = area.lowercase()
        val tokens = districtTokensFor(userDistrict)
        return tokens.any { token -> containsWholeToken(lower, token) }
    }

    fun matchesAreaForUser(area: String, userState: String, userDistrict: String): Boolean {
        if (matchesDistrictForUser(area, userDistrict)) return true
        val lower = area.lowercase()
        val aliases = aliasesForUser(userState, userDistrict)
        return aliases.any { alias -> containsWholeToken(lower, alias) }
    }

    private fun matchesUserDistrict(haystackLower: String, userDistrict: String): Boolean {
        val tokens = districtTokensFor(userDistrict)
        if (tokens.isEmpty()) return false
        return tokens.any { token -> containsWholeToken(haystackLower, token) }
    }

    private fun districtTokensFor(userDistrict: String): List<String> {
        val raw = userDistrict.trim().lowercase()
        if (raw.length < 3) return emptyList()

        val stripped = raw
            .removePrefix("w.p. ")
            .removePrefix("wp ")
            .removePrefix("daerah ")
            .removePrefix("bandar ")
            .trim()

        val aliases = DISTRICT_SPELLING_ALIASES[raw]
            ?: DISTRICT_SPELLING_ALIASES[stripped]
            ?: emptyList()

        return (listOf(raw, stripped) + aliases)
            .map { it.trim() }
            .filter { it.length >= 3 }
            .distinct()
    }

    private fun containsWholeToken(haystackLower: String, tokenLower: String): Boolean {
        if (tokenLower.isBlank() || !haystackLower.contains(tokenLower)) return false
        val pattern = Regex("""(?<![a-z0-9])${Regex.escape(tokenLower)}(?![a-z0-9])""")
        return pattern.containsMatchIn(haystackLower)
    }

    private fun matchesUserLocation(haystackLower: String, userState: String, userDistrict: String): Boolean {
        val aliases = aliasesForUser(userState, userDistrict)
        return aliases.any { alias -> containsWholeToken(haystackLower, alias) }
    }

    private fun aliasesForUser(userState: String, userDistrict: String): List<String> {
        val stateLower = userState.trim().lowercase()
        val base = STATE_ALIASES[stateLower] ?: listOf(stateLower.removePrefix("w.p. ").trim())
        return (base + districtTokensFor(userDistrict)).filter { it.length >= 3 }.distinct()
    }

    private fun prioritizeUserAreas(
        areas: List<String>,
        userState: String,
        userDistrict: String
    ): List<String> {
        val districtMatched = areas.filter { matchesDistrictForUser(it, userDistrict) }
        val stateMatched = areas.filter { !matchesDistrictForUser(it, userDistrict) && matchesAreaForUser(it, userState, userDistrict) }
        val others = areas.filterNot { matchesAreaForUser(it, userState, userDistrict) }
        return districtMatched + stateMatched + others
    }

    private fun deduplicateHeadline(title: String, heading: String): String? {
        val tNorm = title.trim().lowercase().replace(Regex("""[^a-z0-9]+"""), " ").trim()
        val hNorm = heading.trim().lowercase().replace(Regex("""[^a-z0-9]+"""), " ").trim()
        if (hNorm.isBlank() || hNorm == tNorm) return null
        return toReadableCase(heading.trim())
    }

    private fun toReadableCase(input: String): String {
        val upperLetters = input.count { it.isUpperCase() }
        val totalLetters = input.count { it.isLetter() }
        if (totalLetters == 0 || upperLetters.toFloat() / totalLetters < 0.75f) {
            return input
        }
        val minorWords = setOf("dan", "di", "ke", "dari", "yang", "untuk", "pada", "dalam", "of", "and", "the", "for", "in", "to")
        return input.lowercase()
            .split(" ")
            .mapIndexed { idx, word ->
                if (idx > 0 && word in minorWords) {
                    word
                } else {
                    word.replaceFirstChar { ch ->
                        if (ch.isLowerCase()) ch.titlecase() else ch.toString()
                    }
                }
            }
            .joinToString(" ")
    }

    private fun parseSections(rawBody: String): List<FormattedWarningSection> {
        if (rawBody.isBlank()) return emptyList()

        val rawBlocks = SECTION_SPLIT_REGEX.split(rawBody)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        return rawBlocks.map { block ->
            val hasSectionHeader = block.startsWith("SEKSYEN", ignoreCase = true) ||
                block.startsWith("SECTION", ignoreCase = true)

            if (hasSectionHeader) {
                val firstPointMatch = FIRST_POINT_REGEX.find(block)
                val splitIdx = firstPointMatch?.groups?.get(1)?.range?.first
                val headerRaw = if (splitIdx != null) {
                    block.substring(0, splitIdx).trim()
                } else {
                    ""
                }
                val content = if (splitIdx != null) {
                    block.substring(splitIdx).trim()
                } else {
                    block
                }
                FormattedWarningSection(
                    header = formatSectionHeader(headerRaw),
                    points = parsePoints(content)
                )
            } else {
                FormattedWarningSection(
                    header = "",
                    points = parsePoints(block)
                )
            }
        }
    }

    private fun formatSectionHeader(rawHeader: String): String {
        if (rawHeader.isBlank()) return ""
        return toReadableCase(rawHeader)
            .replace("Seksyen a:", "Seksyen A:")
            .replace("Seksyen b:", "Seksyen B:")
            .replace("Seksyen c:", "Seksyen C:")
            .replace("Section a:", "Section A:")
            .replace("Section b:", "Section B:")
            .replace("Section c:", "Section C:")
    }

    private fun parsePoints(content: String): List<FormattedWarningPoint> {
        val splitParts = POINT_SPLIT_REGEX.split(content)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        return splitParts.map { part ->
            val numMatch = POINT_NUMBER_REGEX.find(part)
            val numLabel = numMatch?.groupValues?.get(1).orEmpty()
            val rest = numMatch?.groupValues?.get(2)?.trim() ?: part

            val titleMatch = POINT_CAPS_TITLE_REGEX.find(rest)
            val pointTitle = if (titleMatch != null) {
                toReadableCase(titleMatch.groupValues[1].trim())
            } else {
                ""
            }
            val rawPointBody = if (titleMatch != null) {
                rest.substring(titleMatch.range.last + 1).trim()
            } else {
                rest
            }

            val pointAreas = extractAreas(rawPointBody)
            val cleanProse = rawPointBody
                .replace(Regex("""\s*•\s*"""), ", ")
                .replace(Regex("""\s{2,}"""), " ")
                .trim()

            FormattedWarningPoint(
                numberLabel = numLabel,
                title = pointTitle,
                body = cleanProse,
                areas = pointAreas
            )
        }
    }

    private fun extractAreas(text: String): List<String> {
        if (text.isBlank()) return emptyList()

        val norm = text
            .replace(Regex("""\bN\.\s*Sembilan\b""", RegexOption.IGNORE_CASE), "Negeri Sembilan")
            .replace(Regex("""\bP\.\s*Pinang\b""", RegexOption.IGNORE_CASE), "Pulau Pinang")
            .replace(Regex("""\bW\.P\.\s*""", RegexOption.IGNORE_CASE), "WP ")

        val found = LinkedHashSet<String>()

        for (match in AREA_SEGMENT_REGEX.findAll(norm)) {
            val segment = match.groupValues[1].trim()
            segment.split(Regex("""[•;]""")).forEach { part ->
                addCleanAreaTokens(part, found)
            }
        }
        return found.toList()
    }

    private fun addCleanAreaTokens(rawPart: String, out: MutableSet<String>) {
        if (rawPart.isBlank()) return

        // Preserve district names listed inside parentheses in MET warnings (e.g., Sabah: Pedalaman (Beaufort, Tenom))
        for (parenMatch in PAREN_GROUP_REGEX.findAll(rawPart)) {
            val inside = parenMatch.groupValues[1].trim()
            if (inside.isNotBlank() && !inside.any { it.isDigit() }) {
                addSplitPlaceTokens(inside, out)
            }
        }

        val outer = rawPart.replace(PAREN_GROUP_REGEX, " ").trim()
        if (outer.contains(":")) {
            val statePart = outer.substringBefore(":").trim()
            val detailPart = outer.substringAfter(":").trim()
            addSplitPlaceTokens(statePart, out)
            addSplitPlaceTokens(detailPart, out)
        } else {
            addSplitPlaceTokens(outer, out)
        }
    }

    private fun addSplitPlaceTokens(text: String, out: MutableSet<String>) {
        if (text.isBlank()) return
        text.split(",").forEach { commaPart ->
            commaPart.split(Regex("""\s+(?:dan|and)\s+""", RegexOption.IGNORE_CASE)).forEach { sub ->
                val token = sub.trim(' ', '.', ',', ';', ':', '-', '(', ')')
                if (token.length in 2..35 && !token.any { it.isDigit() }) {
                    out.add(token)
                }
            }
        }
    }

    private fun extractMentionedStates(haystackLower: String): List<String> {
        val displayNames = listOf(
            "Sabah" to listOf("sabah"),
            "Sarawak" to listOf("sarawak"),
            "Labuan" to listOf("labuan"),
            "Kuala Lumpur" to listOf("kuala lumpur"),
            "Putrajaya" to listOf("putrajaya"),
            "Selangor" to listOf("selangor"),
            "Johor" to listOf("johor"),
            "Perak" to listOf("perak"),
            "Pahang" to listOf("pahang"),
            "Pulau Pinang" to listOf("pulau pinang", "p. pinang", "penang"),
            "Kedah" to listOf("kedah"),
            "Perlis" to listOf("perlis"),
            "Kelantan" to listOf("kelantan"),
            "Terengganu" to listOf("terengganu"),
            "Negeri Sembilan" to listOf("negeri sembilan", "n. sembilan"),
            "Melaka" to listOf("melaka", "malacca")
        )
        return displayNames.mapNotNull { (label, keys) ->
            if (keys.any { containsWholeToken(haystackLower, it) }) label else null
        }
    }

    private fun buildSummaryPreview(
        sections: List<FormattedWarningSection>,
        rawBody: String,
        affectsDistrict: Boolean,
        affectsState: Boolean,
        userState: String,
        userDistrict: String
    ): String {
        val allPoints = sections.flatMap { it.points }

        // Prioritize the point or sentence mentioning the user's active district first, then state
        val districtMatchedPoint = if (affectsDistrict) {
            allPoints.firstOrNull { pt -> matchesUserDistrict(pt.body.lowercase(), userDistrict) }
        } else {
            null
        }
        val stateMatchedPoint = if (districtMatchedPoint == null && affectsState) {
            allPoints.firstOrNull { pt -> matchesUserLocation(pt.body.lowercase(), userState, userDistrict) }
        } else {
            null
        }

        val cleanedRaw = rawBody.replace(Regex("""\s*•\s*"""), ", ")
        val sentences = cleanedRaw.split(Regex("""\.\s+""")).map { it.trim() }.filter { it.isNotBlank() }

        val candidate = when {
            districtMatchedPoint != null && districtMatchedPoint.body.isNotBlank() -> districtMatchedPoint.body
            affectsDistrict -> {
                sentences.firstOrNull { matchesUserDistrict(it.lowercase(), userDistrict) }
                    ?: stateMatchedPoint?.body?.ifBlank { null }
                    ?: allPoints.firstOrNull()?.body?.ifBlank { null }
                    ?: cleanedRaw
            }
            stateMatchedPoint != null && stateMatchedPoint.body.isNotBlank() -> stateMatchedPoint.body
            affectsState -> {
                sentences.firstOrNull { matchesUserLocation(it.lowercase(), userState, userDistrict) }
                    ?: allPoints.firstOrNull()?.body?.ifBlank { null }
                    ?: cleanedRaw
            }
            else -> allPoints.firstOrNull()?.body?.ifBlank { null } ?: cleanedRaw
        }

        val firstSentence = candidate.substringBefore(". ").trim()
        return if (firstSentence.length in 25..220) {
            if (firstSentence.endsWith(".")) firstSentence else "$firstSentence."
        } else if (candidate.length > 160) {
            candidate.take(157).trimEnd() + "..."
        } else {
            candidate
        }
    }
}
