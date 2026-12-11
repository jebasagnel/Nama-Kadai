package com.example.util

import com.example.data.model.DietaryType
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItem
import com.example.security.InputSanitizer
import java.util.Locale
import java.util.UUID

data class ImportMenuBatchItem(
    val name: String,
    val pricePaise: Long,
    val dietaryType: DietaryType = DietaryType.VEG
)

enum class MenuImportFormat {
    PIPE_OR_TEXT,
    CSV,
    JSON
}

data class StagedMenuImportRow(
    val localId: String = UUID.randomUUID().toString(),
    val name: String,
    val priceText: String,
    val dietaryType: DietaryType = DietaryType.VEG,
    val selected: Boolean = true,
    val isDuplicateExisting: Boolean = false,
    val isDuplicateInBatch: Boolean = false,
    val isValidName: Boolean = true,
    val isValidPrice: Boolean = true,
    val suggestedRename: String = ""
) {
    val hasDuplicateFlag: Boolean get() = isDuplicateExisting || isDuplicateInBatch
    val isValid: Boolean get() = isValidName && isValidPrice
    val isReadyClean: Boolean get() = selected && isValid && !hasDuplicateFlag
    val isReadyToImport: Boolean get() = isReadyClean
    val sanitizedName: String get() = MenuImportParser.sanitizeMenuItemName(name)
    val parsedPricePaise: Long?
        get() = MenuImportParser.parsePriceInputToPaise(priceText)
}

data class MenuImportParseResult(
    val rows: List<StagedMenuImportRow>,
    val format: MenuImportFormat? = null,
    val errorMessage: String? = null
)

object MenuImportParser {

    const val AI_MENU_EXTRACTION_PROMPT: String =
        "Extract EVERY dish and drink item from all sections of this menu photo or text into ONE flat list.\n" +
            "Rules:\n" +
            "- Do NOT group by category, and do NOT include category headings, bullets, numbering, or explanations.\n" +
            "- Output ONLY one item per line formatted strictly as: Item Name | Price\n" +
            "- In Item Name: keep letters (A-Z, a-z), numbers (like 65), and single spaces only; remove symbols like /, @, ., ₹, $, *, #, commas, and quotes.\n" +
            "- In Price: output only the plain positive number (no ₹, Rs, or /-, e.g. 180 or 60.5).\n\n" +
            "Example:\n" +
            "Chicken 65 | 180\n" +
            "Chiku Shake | 60"

    private const val PRICE_TOKEN_PATTERN =
        "(?:₹|INR|Rs\\.?|\\$)?\\s*-?\\s*\\d[\\d,]*(?:\\.\\d{1,2})?(?:\\s*/[-=]?)?"

    private val flattenedPipePairRegex = Regex(
        """([^|]+?)\s*\|\s*($PRICE_TOKEN_PATTERN)(?=\s*[^|\d.\s/][^|]*?\||\s+\d[^|]*?\||\s*$)""",
        RegexOption.IGNORE_CASE
    )

    private val flattenedSepPairRegex = Regex(
        """([^:\-–—]+?)\s*(?::|\s+[-–—]+\s+)\s*($PRICE_TOKEN_PATTERN)(?=\s*[^:\-–—\d.\s/][^:\-–—]*?(?::|\s+[-–—]+\s+)|\s+\d[^:\-–—]*?(?::|\s+[-–—]+\s+)|\s*$)""",
        RegexOption.IGNORE_CASE
    )

    private val leadingPriceAndTrailingTextRegex = Regex(
        """^\s*((?:₹|\$|€|£|INR|Rs\.?)?\s*(?:-?\s*\d[\d,]*(?:\.\d{1,2})?|NaN|Infinity)\s*(?:/[-=]?)?(?:\s*(?:INR|Rs\.?)\b)?)(?:(?:\s+|(?=[^0-9.,/\-\s]))(.*))?$""",
        RegexOption.IGNORE_CASE
    )

    private val explicitPriceLikeTokenRegex = Regex(
        """^(?:₹|\$|€|£|INR|Rs\.?)?\s*(?:NaN|Infinity|-?\d[\d,]*(?:\.\d{1,2})?)\s*(?:/[-=]?)?(?:\s*(?:INR|Rs\.?))?$""",
        RegexOption.IGNORE_CASE
    )

    private val thousandsCommaAfterSepRegex = Regex(
        """(?:\s[-–—:]\s*|:\s*|₹|\$|€|£|\bINR\b|\bRs\.?)\s*(?:₹|\$|€|£|\bINR\b|\bRs\.?)?\s*-?\d{1,3}(?:,\d{3})+(?:\.\d{1,2})?""",
        RegexOption.IGNORE_CASE
    )

    private val markdownSeparatorRegex = Regex("^[|\\s\\-:]+$")

    /**
     * Deterministically sanitizes an imported menu item name:
     * strips quotes and special symbols (/, @, ., ₹, $, *, #, commas, slashes, brackets),
     * keeps letters (A-Z, a-z), numbers (0-9) such as "Chicken 65", and single spaces,
     * collapses whitespace, trims, and caps at 60 characters for Firestore compliance.
     */
    fun sanitizeMenuItemName(raw: String): String {
        val cleaned = InputSanitizer.sanitizeText(raw, maxLength = 200, singleLine = true)
            .replace(Regex("['\"`]"), "")
            .replace(Regex("[^A-Za-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return if (cleaned.length <= 60) cleaned else cleaned.take(60).trim()
    }

    fun normalizeMenuName(raw: String): String =
        sanitizeMenuItemName(raw).lowercase(Locale.ROOT)

    /**
     * Cleans currency symbols (₹, INR, Rs, $), slashes (/-, /), commas, and surrounding text;
     * rejects NaN, Infinity, negative numbers, zero, and values exceeding ₹99,999.99.
     */
    fun parsePriceInputToPaise(raw: String): Long? {
        val normalizedRaw = InputSanitizer.sanitizeText(raw, maxLength = 80, singleLine = true).trim()
        if (normalizedRaw.isEmpty()) return null
        if (normalizedRaw.contains("nan", ignoreCase = true) ||
            normalizedRaw.contains("infinity", ignoreCase = true)
        ) {
            return null
        }

        val withoutSlashSuffix = normalizedRaw
            .replace("/-", " ")
            .replace("/=", " ")
            .replace("/", " ")

        val withoutCurrencyAndSymbols = withoutSlashSuffix
            .replace("₹", " ")
            .replace("$", " ")
            .replace("€", " ")
            .replace("£", " ")
            .replace(Regex("(?i)\\b(?:inr|rs\\.?)\\b"), " ")
            .replace(Regex("(?i)rs\\.?"), " ")
            .replace(",", "")
            .replace("(", " ")
            .replace(")", " ")
            .trim()

        if (Regex("(?:^|\\s)-\\s*\\d").containsMatchIn(withoutCurrencyAndSymbols)) {
            return null
        }

        BusinessDayUtils.parseRupeesToPaise(withoutCurrencyAndSymbols)?.let { return it }

        val numberOnlySpace = withoutCurrencyAndSymbols.replace(Regex("[^0-9.\\s]"), " ").trim()
        val tokens = Regex("\\d+(?:\\.\\d+)?").findAll(numberOnlySpace).map { it.value }.toList()
        if (tokens.size == 1) {
            return BusinessDayUtils.parseRupeesToPaise(tokens.first())
        }
        return null
    }

    fun formatNormalizedPriceInput(paise: Long): String {
        if (paise <= 0L) return ""
        val rupees = paise / 100L
        val rem = paise % 100L
        return when {
            rem == 0L -> rupees.toString()
            rem % 10L == 0L -> "$rupees.${rem / 10L}"
            else -> String.format(Locale.US, "%d.%02d", rupees, rem)
        }
    }

    fun suggestUniqueMenuName(baseName: String, usedLowerNames: Set<String>): String {
        val cleanBase = sanitizeMenuItemName(baseName).ifBlank { "Item" }
        for (suffix in 2..999) {
            val suffixText = " $suffix"
            val maxPrefixLen = (60 - suffixText.length).coerceAtLeast(1)
            val prefix = cleanBase.take(maxPrefixLen).trimEnd()
            val candidate = sanitizeMenuItemName("$prefix$suffixText")
            if (candidate.isNotEmpty() && candidate.lowercase(Locale.ROOT) !in usedLowerNames) {
                return candidate
            }
        }
        return sanitizeMenuItemName("${cleanBase.take(54).trimEnd()} Alt")
    }

    /**
     * Normalizes all line-ending variants (\r\n, \r, Unicode line/paragraph separators)
     * before line splitting so pasted blocks never collapse unexpectedly.
     */
    fun normalizeLineEndings(raw: String): String =
        raw.removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .replace('\u2028', '\n')
            .replace('\u2029', '\n')
            .replace('\u0085', '\n')
            .replace('\u000B', '\n')

    /**
     * Parses pasted text or uploaded .txt/.csv/.json content into ONE flat list of menu rows
     * with deterministic name & price sanitization and zero silent item loss.
     */
    fun parseAndValidate(
        rawInput: String,
        existingItems: List<MenuItem>
    ): MenuImportParseResult {
        val normalized = normalizeLineEndings(rawInput).trim()
        val stripped = stripMarkdownFences(normalized)
        if (stripped.isEmpty()) {
            return MenuImportParseResult(
                rows = emptyList(),
                errorMessage = "Empty input"
            )
        }

        if (stripped.startsWith("[") || stripped.startsWith("{")) {
            val jsonResult = runCatching {
                parseFlatJsonCatalog(stripped)
            }
            if (jsonResult.isSuccess) {
                val parsedRows = jsonResult.getOrThrow()
                if (parsedRows.isNotEmpty()) {
                    val validated = revalidateRows(
                        rows = parsedRows,
                        existingItems = existingItems
                    )
                    return MenuImportParseResult(
                        rows = validated,
                        format = MenuImportFormat.JSON
                    )
                }
            }
        }

        val (lineRows, format) = parseFlatLines(stripped)
        if (lineRows.isEmpty()) {
            return MenuImportParseResult(
                rows = emptyList(),
                format = format,
                errorMessage = "No items found"
            )
        }

        val validated = revalidateRows(
            rows = lineRows,
            existingItems = existingItems
        )
        return MenuImportParseResult(
            rows = validated,
            format = format
        )
    }

    fun revalidateRows(
        rows: List<StagedMenuImportRow>,
        existingItems: List<MenuItem>
    ): List<StagedMenuImportRow> {
        val existingNormNames = existingItems
            .asSequence()
            .filter { !it.archived }
            .map { normalizeMenuName(it.name) }
            .filter { it.isNotEmpty() }
            .toSet()

        val allActiveNormNames = HashSet<String>(existingNormNames)
        rows.forEach { r ->
            if (r.selected) {
                val n = normalizeMenuName(r.name)
                if (n.isNotEmpty()) allActiveNormNames.add(n)
            }
        }

        val seenInBatch = HashSet<String>()
        return rows.map { row ->
            val sanitizedName = sanitizeMenuItemName(row.name)
            val validName = sanitizedName.length in 1..60
            val paise = parsePriceInputToPaise(row.priceText)
            val validPrice = paise != null

            val normName = sanitizedName.lowercase(Locale.ROOT)
            val dupExisting = normName.isNotEmpty() && normName in existingNormNames
            val dupBatch = if (normName.isNotEmpty() && row.selected) {
                !seenInBatch.add(normName)
            } else {
                false
            }
            val suggested = if ((dupExisting || dupBatch) && validName) {
                suggestUniqueMenuName(sanitizedName, allActiveNormNames)
            } else {
                ""
            }

            row.copy(
                isDuplicateExisting = dupExisting,
                isDuplicateInBatch = dupBatch,
                isValidName = validName,
                isValidPrice = validPrice,
                suggestedRename = suggested
            )
        }
    }

    private fun stripMarkdownFences(text: String): String {
        val lines = text.lines()
            .map { it.trim() }
            .filter { line ->
                line.isNotEmpty() &&
                    !line.startsWith("```") &&
                    !markdownSeparatorRegex.matches(line)
            }
        return lines.joinToString("\n").trim()
    }

    private fun parseFlatJsonCatalog(jsonText: String): List<StagedMenuImportRow> {
        val parsedRoot = SimpleJsonParser(jsonText).parse()
        val array = ArrayList<Any?>()
        collectFlatJsonEntries(parsedRoot, array)
        if (array.isEmpty()) {
            throw IllegalArgumentException("Missing items array")
        }

        val rows = ArrayList<StagedMenuImportRow>(array.size)
        for ((i, entry) in array.withIndex()) {
            when (entry) {
                is Map<*, *> -> {
                    val rawName = firstNonBlank(
                        entry.optNonNullString("name"),
                        entry.optNonNullString("itemName"),
                        entry.optNonNullString("title"),
                        entry.optNonNullString("dish")
                    )
                    val rawPrice = extractJsonPriceText(entry)
                    val dietary = extractJsonDietaryType(entry)
                    rows.add(
                        StagedMenuImportRow(
                            localId = "imp_${i}_${UUID.randomUUID().toString().take(8)}",
                            name = sanitizeMenuItemName(rawName),
                            priceText = cleanPriceDisplayOrRaw(rawPrice),
                            dietaryType = dietary
                        )
                    )
                }
                is String -> {
                    rows.addAll(parseSingleOrFlattenedLine(entry, baseIndex = i))
                }
                else -> {
                    val asText = entry?.toString()?.trim().orEmpty()
                    if (asText.isNotEmpty()) {
                        rows.add(
                            StagedMenuImportRow(
                                localId = "imp_${i}_${UUID.randomUUID().toString().take(8)}",
                                name = sanitizeMenuItemName(asText),
                                priceText = ""
                            )
                        )
                    }
                }
            }
        }
        return rows
    }

    private fun collectFlatJsonEntries(node: Any?, out: MutableList<Any?>) {
        when (node) {
            is List<*> -> {
                for (elem in node) {
                    if (elem is Map<*, *> && isCategoryContainerMap(elem)) {
                        collectFlatJsonEntries(elem, out)
                    } else if (elem != null) {
                        out.add(elem)
                    }
                }
            }
            is Map<*, *> -> {
                val directList = (node["menuItems"] as? List<*>)
                    ?: (node["items"] as? List<*>)
                    ?: (node["dishes"] as? List<*>)
                    ?: (node["products"] as? List<*>)
                if (directList != null && !hasDirectPriceKey(node)) {
                    collectFlatJsonEntries(directList, out)
                    return
                }
                val containerKeys = listOf("menu", "data", "categories", "sections")
                var foundContainer = false
                for (key in containerKeys) {
                    val child = node[key]
                    if (child is List<*> || child is Map<*, *>) {
                        foundContainer = true
                        collectFlatJsonEntries(child, out)
                    }
                }
                if (foundContainer) return
                if (looksLikeItemMap(node)) {
                    out.add(node)
                    return
                }
                for (value in node.values) {
                    if (value is List<*> || value is Map<*, *>) {
                        collectFlatJsonEntries(value, out)
                    }
                }
            }
        }
    }

    private fun hasDirectPriceKey(obj: Map<*, *>): Boolean =
        obj["pricePaise"] != null ||
            obj["price"] != null ||
            obj["priceRupees"] != null ||
            obj["amount"] != null ||
            obj["rate"] != null

    private fun looksLikeItemMap(obj: Map<*, *>): Boolean =
        hasDirectPriceKey(obj) ||
            obj["itemName"] != null ||
            obj["dish"] != null ||
            (obj["name"] != null && obj["items"] == null && obj["menuItems"] == null && obj["dishes"] == null)

    private fun isCategoryContainerMap(obj: Map<*, *>): Boolean =
        !hasDirectPriceKey(obj) &&
            (obj["items"] is List<*> || obj["menuItems"] is List<*> || obj["dishes"] is List<*> || obj["products"] is List<*>)

    private fun Map<*, *>.optNonNullString(key: String): String {
        val value = this[key] ?: return ""
        return value.toString().trim()
    }

    private fun extractJsonDietaryType(obj: Map<*, *>): DietaryType {
        val raw = obj["dietaryType"] ?: obj["dietary_type"] ?: obj["isVeg"] ?: obj["veg"]
        return DietaryType.fromRaw(raw)
    }

    private fun extractJsonPriceText(obj: Map<*, *>): String {
        val paiseVal = obj["pricePaise"]
        if (paiseVal != null) {
            val paise = when (paiseVal) {
                is Number -> paiseVal.toLong()
                else -> paiseVal.toString().trim().toLongOrNull() ?: -1L
            }
            if (paise in 1L..9_999_999L) {
                return formatNormalizedPriceInput(paise)
            }
        }
        val key = listOf("price", "priceRupees", "amount", "rate").firstOrNull { obj[it] != null }
            ?: return ""
        val rawVal = obj[key] ?: return ""
        return when (rawVal) {
            is Number -> {
                val d = rawVal.toDouble()
                if (!d.isFinite()) {
                    "NaN"
                } else {
                    val paise = kotlin.math.round(d * 100.0).toLong()
                    if (paise in 1L..9_999_999L) formatNormalizedPriceInput(paise) else rawVal.toString()
                }
            }
            else -> rawVal.toString().trim()
        }
    }

    private fun parseFlatLines(raw: String): Pair<List<StagedMenuImportRow>, MenuImportFormat> {
        val rawLines = normalizeLineEndings(raw)
            .split('\n')
            .map { it.trim() }
            .filter { line ->
                line.isNotEmpty() &&
                    !line.startsWith("```") &&
                    !markdownSeparatorRegex.matches(line)
            }

        // Expand lines joined by semicolons when a clipboard collapsed multiple Name|Price pairs with ';'
        val logicalLines = ArrayList<String>(rawLines.size)
        for (line in rawLines) {
            if (line.contains(';') && (line.contains('|') || line.contains(':') || line.contains(" - "))) {
                line.split(';').map { it.trim() }.filter { it.isNotEmpty() }.forEach { logicalLines.add(it) }
            } else {
                logicalLines.add(line)
            }
        }

        val rows = ArrayList<StagedMenuImportRow>(logicalLines.size)
        var detectedCsv = false

        for ((idx, originalLine) in logicalLines.withIndex()) {
            val line = stripLeadingListMarker(originalLine)
            if (line.isEmpty()) continue

            // Detect markdown-style outer pipes: "| Chicken 65 | 180 |" or "| Item 1 | 10 | Item 2 | 20 |"
            val pipeLine = line.trim('|').trim()
            if (pipeLine.isEmpty()) continue

            if (pipeLine.count { it == '|' } >= 2) {
                val multiRows = parseMultiPipeSegments(pipeLine, lineIdx = idx)
                if (multiRows != null) {
                    rows.addAll(multiRows)
                    continue
                }
            }

            val delimiter = when {
                pipeLine.contains('|') -> '|'
                pipeLine.contains('\t') -> '\t'
                pipeLine.contains(';') -> ';'
                pipeLine.contains(',') && !isOnlyThousandsCommaPriceLine(pipeLine) -> ','
                else -> null
            }

            if (delimiter == ',' || delimiter == ';' || delimiter == '\t') {
                detectedCsv = true
            }

            if (delimiter != null) {
                val fields = splitDelimitedLine(pipeLine, delimiter)
                if (looksLikeHeaderRow(fields)) {
                    continue
                }
                // Handle multi-pair tab/semicolon rows like "Idli\t40\tDosa\t80"
                if (fields.size >= 4 && fields.size % 2 == 0) {
                    val oddFieldsArePrices = (1 until fields.size step 2).all {
                        isPriceLikeToken(fields[it])
                    }
                    if (oddFieldsArePrices) {
                        var subIdx = 0
                        var fIdx = 0
                        while (fIdx + 1 < fields.size) {
                            rows.add(
                                StagedMenuImportRow(
                                    localId = "imp_${idx}_${subIdx}_${UUID.randomUUID().toString().take(8)}",
                                    name = sanitizeMenuItemName(fields[fIdx].trim()),
                                    priceText = cleanPriceDisplayOrRaw(fields[fIdx + 1].trim())
                                )
                            )
                            subIdx++
                            fIdx += 2
                        }
                        continue
                    }
                }

                val (rawName, rawPrice, dietary) = when {
                    fields.size >= 3 -> {
                        val f0 = fields[0].trim()
                        val f1 = fields[1].trim()
                        val f2 = fields[2].trim()
                        val dietaryCandidate = fields.drop(2)
                            .firstOrNull { col ->
                                val low = col.trim().lowercase(Locale.ROOT)
                                low == "veg" || low == "non-veg" || low == "non_veg" || low == "nonveg"
                            }
                        val parsedDietary = DietaryType.fromRaw(dietaryCandidate)
                        if (parsePriceInputToPaise(f1) != null) {
                            Triple(f0, f1, parsedDietary)
                        } else if (parsePriceInputToPaise(f2) != null) {
                            Triple(f1, f2, parsedDietary)
                        } else {
                            Triple(f0, f1, parsedDietary)
                        }
                    }
                    fields.size == 2 -> Triple(fields[0].trim(), fields[1].trim(), DietaryType.VEG)
                    fields.size == 1 -> Triple(fields[0].trim(), "", DietaryType.VEG)
                    else -> Triple("", "", DietaryType.VEG)
                }
                rows.add(
                    StagedMenuImportRow(
                        localId = "imp_${idx}_${UUID.randomUUID().toString().take(8)}",
                        name = sanitizeMenuItemName(rawName),
                        priceText = cleanPriceDisplayOrRaw(rawPrice),
                        dietaryType = dietary
                    )
                )
            } else {
                rows.addAll(parseSingleOrFlattenedLine(pipeLine, baseIndex = idx))
            }
        }

        return rows to if (detectedCsv) MenuImportFormat.CSV else MenuImportFormat.PIPE_OR_TEXT
    }

    private fun parseMultiPipeSegments(pipeLine: String, lineIdx: Int): List<StagedMenuImportRow>? {
        val segments = splitDelimitedLine(pipeLine, '|')
        if (segments.size < 3) return null

        val leadingPriceCount = segments.drop(1).count { seg ->
            splitLeadingPriceAndNextName(seg) != null || isPriceLikeToken(seg)
        }
        val evenPairsCount = if (segments.size >= 4 && segments.size % 2 == 0) {
            (1 until segments.size step 2).count { isPriceLikeToken(segments[it]) }
        } else {
            0
        }

        val isMultiItemLine = leadingPriceCount >= 2 || evenPairsCount >= 2
        if (!isMultiItemLine) {
            return null
        }

        val extracted = ArrayList<Pair<String, String>>()
        var currentName = segments[0].trim()
        var k = 1
        while (k < segments.size) {
            val seg = segments[k].trim()
            if (k == segments.lastIndex) {
                extracted.add(currentName to seg)
                break
            }
            val split = splitLeadingPriceAndNextName(seg)
            when {
                split != null && split.second.isNotEmpty() -> {
                    extracted.add(currentName to split.first)
                    currentName = split.second
                    k++
                }
                split != null -> {
                    extracted.add(currentName to split.first)
                    if (k + 1 < segments.size) {
                        currentName = segments[k + 1].trim()
                        if (k + 1 == segments.lastIndex) {
                            extracted.add(currentName to "")
                            break
                        }
                        k += 2
                    } else {
                        break
                    }
                }
                else -> {
                    if (k + 1 < segments.size) {
                        extracted.add(currentName to seg)
                        currentName = segments[k + 1].trim()
                        if (k + 1 == segments.lastIndex) {
                            extracted.add(currentName to "")
                            break
                        }
                        k += 2
                    } else {
                        extracted.add(currentName to seg)
                        break
                    }
                }
            }
        }

        val filtered = extracted.filterIndexed { subIdx, (rawName, rawPrice) ->
            val isHeader = looksLikeHeaderRow(listOf(rawName, rawPrice)) && parsePriceInputToPaise(rawPrice) == null
            !isHeader && (rawName.isNotBlank() || rawPrice.isNotBlank())
        }
        if (filtered.isEmpty()) return emptyList()

        return filtered.mapIndexed { subIdx, (rawName, rawPrice) ->
            StagedMenuImportRow(
                localId = "imp_${lineIdx}_${subIdx}_${UUID.randomUUID().toString().take(8)}",
                name = sanitizeMenuItemName(rawName),
                priceText = cleanPriceDisplayOrRaw(rawPrice)
            )
        }
    }

    private fun splitLeadingPriceAndNextName(segment: String): Pair<String, String>? {
        val trimmed = segment.trim()
        if (trimmed.isEmpty()) return null
        val match = leadingPriceAndTrailingTextRegex.find(trimmed) ?: return null
        val pricePart = match.groupValues[1].trim()
        val trailingPart = match.groupValues.getOrNull(2)?.trim().orEmpty()
        if (!isPriceLikeToken(pricePart)) return null
        val cleanTrailing = stripLeadingListMarker(trailingPart)
        return pricePart to cleanTrailing
    }

    private fun isPriceLikeToken(token: String): Boolean {
        val trimmed = token.trim()
        if (trimmed.isEmpty()) return false
        return parsePriceInputToPaise(trimmed) != null || explicitPriceLikeTokenRegex.matches(trimmed)
    }

    private fun isOnlyThousandsCommaPriceLine(line: String): Boolean {
        if (!line.contains(',')) return false
        if (!thousandsCommaAfterSepRegex.containsMatchIn(line)) return false
        val strippedThousands = line.replace(Regex("""(?<=\d),(?=\d{3}(?:[.\s/\-]|$))"""), "")
        return !strippedThousands.contains(',')
    }

    private fun parseSingleOrFlattenedLine(rawLine: String, baseIndex: Int): List<StagedMenuImportRow> {
        val line = stripLeadingListMarker(rawLine.trim())
        if (line.isEmpty()) return emptyList()

        // Split flattened multi-entry "Item 1 - 80 Item 2 - 60" or "Item 1 : 80 Item 2 : 60" lines
        val multiSepMatches = flattenedSepPairRegex.findAll(line).toList()
        if (multiSepMatches.size >= 2 &&
            multiSepMatches.first().range.first == 0 &&
            line.substring(multiSepMatches.last().range.last + 1).isBlank()
        ) {
            return multiSepMatches.mapIndexed { subIdx, match ->
                StagedMenuImportRow(
                    localId = "imp_${baseIndex}_${subIdx}_${UUID.randomUUID().toString().take(8)}",
                    name = sanitizeMenuItemName(match.groupValues[1].trim()),
                    priceText = cleanPriceDisplayOrRaw(match.groupValues[2].trim())
                )
            }
        }

        val sepMatch = Regex("^(.*)[\\-–—:]\\s*(.*)$").find(line)
        if (sepMatch != null) {
            val rawName = sepMatch.groupValues[1].trim()
            val rawPrice = sepMatch.groupValues[2].trim()
            return listOf(
                StagedMenuImportRow(
                    localId = "imp_${baseIndex}_${UUID.randomUUID().toString().take(8)}",
                    name = sanitizeMenuItemName(rawName),
                    priceText = cleanPriceDisplayOrRaw(rawPrice)
                )
            )
        }

        val trailingCurrencyMatch = Regex(
            "^(.*?)\\s+((?:₹|INR|Rs\\.?|\\$)\\s*-?\\s*\\S.*)$",
            RegexOption.IGNORE_CASE
        ).find(line)
        if (trailingCurrencyMatch != null) {
            return listOf(
                StagedMenuImportRow(
                    localId = "imp_${baseIndex}_${UUID.randomUUID().toString().take(8)}",
                    name = sanitizeMenuItemName(trailingCurrencyMatch.groupValues[1]),
                    priceText = cleanPriceDisplayOrRaw(trailingCurrencyMatch.groupValues[2])
                )
            )
        }

        val trailingNumberMatch = Regex(
            "^([A-Za-z].*?)\\s+(-?\\d[\\d,]*(?:\\.\\d{1,2})?(?:\\s*/[-=]?)?)\\s*$"
        ).find(line)
        if (trailingNumberMatch != null) {
            return listOf(
                StagedMenuImportRow(
                    localId = "imp_${baseIndex}_${UUID.randomUUID().toString().take(8)}",
                    name = sanitizeMenuItemName(trailingNumberMatch.groupValues[1]),
                    priceText = cleanPriceDisplayOrRaw(trailingNumberMatch.groupValues[2])
                )
            )
        }

        val priceOnlyPaise = parsePriceInputToPaise(line)
        if (priceOnlyPaise != null) {
            return listOf(
                StagedMenuImportRow(
                    localId = "imp_${baseIndex}_${UUID.randomUUID().toString().take(8)}",
                    name = "",
                    priceText = formatNormalizedPriceInput(priceOnlyPaise)
                )
            )
        }

        return listOf(
            StagedMenuImportRow(
                localId = "imp_${baseIndex}_${UUID.randomUUID().toString().take(8)}",
                name = sanitizeMenuItemName(line),
                priceText = ""
            )
        )
    }

    private fun stripLeadingListMarker(line: String): String {
        return line.replaceFirst(
            Regex("^\\s*(?:[-*•]+|\\d+[.)])\\s+(?=[A-Za-z0-9₹/\\(\\[@\"'])"),
            ""
        ).trim()
    }

    private fun cleanPriceDisplayOrRaw(raw: String): String {
        val trimmed = InputSanitizer.sanitizeText(raw, maxLength = 40, singleLine = true).trim()
        if (trimmed.isEmpty()) return ""
        val paise = parsePriceInputToPaise(trimmed)
        return if (paise != null) formatNormalizedPriceInput(paise) else trimmed.take(16)
    }

    private fun looksLikeHeaderRow(fields: List<String>): Boolean {
        val joined = fields.joinToString("|").lowercase(Locale.ROOT)
        return (joined.contains("name") || joined.contains("item") || joined.contains("dish")) &&
            (joined.contains("price") || joined.contains("rate") || joined.contains("amount"))
    }

    private fun splitDelimitedLine(line: String, delimiter: Char): List<String> {
        val result = ArrayList<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    result.add(current.toString().trim())
                    current.setLength(0)
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString().trim())
        return result
    }

    private fun firstNonBlank(vararg values: String): String =
        values.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
}

object MenuCatalogExporter {

    fun buildMenuJson(
        restaurantName: String,
        categories: List<MenuCategory>,
        items: List<MenuItem>
    ): String {
        val catNamesById = categories.associate { it.id to it.name }
        val activeItems = items.filter { !it.archived }
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"version\": 1,\n")
        sb.append("  \"restaurantName\": ").append(quoteJson(restaurantName)).append(",\n")
        sb.append("  \"exportedAtMillis\": ").append(System.currentTimeMillis()).append(",\n")
        sb.append("  \"categories\": [")
        if (categories.isNotEmpty()) sb.append('\n')
        categories.forEachIndexed { idx, cat ->
            sb.append("    {\n")
            sb.append("      \"id\": ").append(quoteJson(cat.id)).append(",\n")
            sb.append("      \"name\": ").append(quoteJson(cat.name)).append(",\n")
            sb.append("      \"sortOrder\": ").append(cat.sortOrder).append('\n')
            sb.append("    }")
            if (idx < categories.lastIndex) sb.append(',')
            sb.append('\n')
        }
        if (categories.isNotEmpty()) sb.append("  ")
        sb.append("],\n")
        sb.append("  \"menuItems\": [")
        if (activeItems.isNotEmpty()) sb.append('\n')
        activeItems.forEachIndexed { idx, item ->
            val catName = catNamesById[item.categoryId].orEmpty()
            val priceStr = MenuImportParser.formatNormalizedPriceInput(item.pricePaise)
            val priceNum = priceStr.toDoubleOrNull() ?: (item.pricePaise / 100.0)
            sb.append("    {\n")
            sb.append("      \"id\": ").append(quoteJson(item.id)).append(",\n")
            sb.append("      \"name\": ").append(quoteJson(item.name)).append(",\n")
            sb.append("      \"price\": ").append(priceNum).append(",\n")
            sb.append("      \"pricePaise\": ").append(item.pricePaise).append(",\n")
            sb.append("      \"category\": ").append(quoteJson(catName)).append(",\n")
            sb.append("      \"categoryId\": ").append(quoteJson(item.categoryId)).append(",\n")
            sb.append("      \"dietaryType\": ").append(quoteJson(item.dietaryEnum.wireValue)).append(",\n")
            sb.append("      \"active\": ").append(item.active).append('\n')
            sb.append("    }")
            if (idx < activeItems.lastIndex) sb.append(',')
            sb.append('\n')
        }
        if (activeItems.isNotEmpty()) sb.append("  ")
        sb.append("]\n")
        sb.append('}')
        return sb.toString()
    }

    internal fun quoteJson(value: String): String {
        val sb = StringBuilder(value.length + 2)
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append(String.format(Locale.US, "\\u%04x", ch.code))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    fun buildMenuCsv(
        categories: List<MenuCategory>,
        items: List<MenuItem>
    ): String {
        val catNamesById = categories.associate { it.id to it.name }
        val sb = StringBuilder()
        sb.appendLine("name,price,category,active,dietaryType")
        items.filter { !it.archived }.forEach { item ->
            val catName = catNamesById[item.categoryId].orEmpty()
            val price = MenuImportParser.formatNormalizedPriceInput(item.pricePaise)
            sb.append(escapeCsv(item.name)).append(',')
            sb.append(escapeCsv(price)).append(',')
            sb.append(escapeCsv(catName)).append(',')
            sb.append(item.active).append(',')
            sb.appendLine(item.dietaryEnum.wireValue)
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}

internal class SimpleJsonParser(private val src: String) {
    private var pos = 0

    fun parse(): Any? {
        skipWs()
        val value = parseValue(depth = 0)
        skipWs()
        if (pos < src.length) {
            throw IllegalArgumentException("Unexpected trailing JSON content at $pos")
        }
        return value
    }

    private fun parseValue(depth: Int): Any? {
        if (depth > 32) throw IllegalArgumentException("JSON nesting too deep")
        skipWs()
        if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
        return when (val ch = src[pos]) {
            '{' -> parseObject(depth + 1)
            '[' -> parseArray(depth + 1)
            '"' -> parseString()
            't', 'f' -> parseBoolean()
            'n' -> parseNull()
            '-', in '0'..'9' -> parseNumber()
            else -> throw IllegalArgumentException("Unexpected token '$ch' at $pos")
        }
    }

    private fun parseObject(depth: Int): Map<String, Any?> {
        expect('{')
        val map = LinkedHashMap<String, Any?>()
        skipWs()
        if (peek() == '}') {
            pos++
            return map
        }
        while (true) {
            skipWs()
            if (peek() == '}') {
                pos++
                break
            }
            val key = parseString()
            skipWs()
            expect(':')
            val value = parseValue(depth)
            map[key] = value
            skipWs()
            when (peek()) {
                ',' -> pos++
                '}' -> {
                    pos++
                    break
                }
                else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
            }
        }
        return map
    }

    private fun parseArray(depth: Int): List<Any?> {
        expect('[')
        val list = ArrayList<Any?>()
        skipWs()
        if (peek() == ']') {
            pos++
            return list
        }
        while (true) {
            skipWs()
            if (peek() == ']') {
                pos++
                break
            }
            list.add(parseValue(depth))
            skipWs()
            when (peek()) {
                ',' -> pos++
                ']' -> {
                    pos++
                    break
                }
                else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
            }
        }
        return list
    }

    private fun parseString(): String {
        expect('"')
        val sb = StringBuilder()
        while (pos < src.length) {
            val ch = src[pos++]
            when (ch) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (pos >= src.length) throw IllegalArgumentException("Unterminated escape")
                    when (val esc = src[pos++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 > src.length) throw IllegalArgumentException("Bad unicode escape")
                            val hex = src.substring(pos, pos + 4)
                            pos += 4
                            sb.append(hex.toInt(16).toChar())
                        }
                        else -> sb.append(esc)
                    }
                }
                else -> sb.append(ch)
            }
        }
        throw IllegalArgumentException("Unterminated JSON string")
    }

    private fun parseNumber(): Number {
        val start = pos
        if (src[pos] == '-') pos++
        while (pos < src.length && src[pos].isDigit()) pos++
        var isFloat = false
        if (pos < src.length && src[pos] == '.') {
            isFloat = true
            pos++
            while (pos < src.length && src[pos].isDigit()) pos++
        }
        if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
            isFloat = true
            pos++
            if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
            while (pos < src.length && src[pos].isDigit()) pos++
        }
        val numStr = src.substring(start, pos)
        return if (isFloat) {
            numStr.toDouble()
        } else {
            numStr.toLongOrNull() ?: numStr.toDouble()
        }
    }

    private fun parseBoolean(): Boolean {
        return if (src.startsWith("true", pos)) {
            pos += 4
            true
        } else if (src.startsWith("false", pos)) {
            pos += 5
            false
        } else {
            throw IllegalArgumentException("Invalid boolean at $pos")
        }
    }

    private fun parseNull(): Any? {
        if (src.startsWith("null", pos)) {
            pos += 4
            return null
        }
        throw IllegalArgumentException("Invalid null at $pos")
    }

    private fun skipWs() {
        while (pos < src.length && src[pos].isWhitespace()) pos++
    }

    private fun peek(): Char? = if (pos < src.length) src[pos] else null

    private fun expect(expected: Char) {
        if (pos >= src.length || src[pos] != expected) {
            throw IllegalArgumentException("Expected '$expected' at $pos")
        }
        pos++
    }
}
