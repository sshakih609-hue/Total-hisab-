package com.example.data

object MessageParser {

    private val HINDI_RUPEE_DETECT = Regex("""(?:रू|रु|rs)\.?\s*\d+\s*(?:ने|से|रुपये|रूपये)""", RegexOption.IGNORE_CASE)
    private val HINDI_RUPEE_TOKEN = Regex("""(?:रू|रु|rs)\.?\s*(\d+)\s*(?:ने|से|रुपये|रूपये)?""", RegexOption.IGNORE_CASE)
    private val HINDI_TOTAL_CUT = Regex("""एक[ुू][नण][\s\S]*$""", RegexOption.IGNORE_CASE)
    private val EMPTY_EQ_LINE = Regex("""^([\d\s,.\-]+?)\s*[=:\-*xX+₹]\s*$""")
    private val RATE_ONLY_LINE = Regex("""^[=:\-*xX+₹]\s*(\d+)$""")
    private val PANNA_TYPE_LINE = Regex("""^(\d)[\s.,\-*+=]+(sp|dp|tp)[\s.,\-*+=₹rs]*(\d+)$""", RegexOption.IGNORE_CASE)
    private val FAMILY_LINE = Regex("""^(.*?)(?:fm|fam|family|फैमिली|फेमिली|फॅमिली)[\s.,\-*+=₹rs]*(\d+)$""", RegexOption.IGNORE_CASE)
    private val DIGITS_1_TO_3 = Regex("""\d{1,3}""")
    private val DIGITS_ANY = Regex("""\d+""")
    private val SINGLE_DOT_PAIR = Regex("""^\d{1,3}\.\d+$""")
    private val LEADING_AMOUNT_REGEX = Regex("""^(1000|[1-9]00|[1-9]50|[1-9]0|[1-9]5|[1-9]\d)""")

    private sealed interface ParseItem {
        data class Rated(val num: String, val amount: Int) : ParseItem
        data class Unrated(val nums: List<String>) : ParseItem
        data class RateMarker(val amount: Int) : ParseItem
    }

    fun jodiFamily(raw: String): List<String> {
        val s = if (raw.length < 2) "0$raw" else raw.take(2)
        val a = s[0]
        val b = s[1]
        val ca = HisabConstants.CUT[a] ?: a
        val cb = HisabConstants.CUT[b] ?: b
        return listOf(
            "$a$b", "$b$a",
            "$a$cb", "$cb$a",
            "$ca$b", "$b$ca",
            "$ca$cb", "$cb$ca",
        ).distinct()
    }

    fun pannaFamily(raw: String): List<String> {
        val s = raw.padStart(3, '0').takeLast(3)
        val a = listOf(s[0], HisabConstants.CUT[s[0]] ?: s[0])
        val b = listOf(s[1], HisabConstants.CUT[s[1]] ?: s[1])
        val c = listOf(s[2], HisabConstants.CUT[s[2]] ?: s[2])
        val out = LinkedHashSet<String>()
        for (i in a) {
            for (j in b) {
                for (k in c) {
                    val sorted = listOf(i, j, k)
                        .sortedBy { ch -> if (ch == '0') 10 else ch.digitToIntOrNull() ?: 0 }
                        .joinToString("")
                    out.add(sorted)
                }
            }
        }
        return out.toList()
    }

    private fun addEntry(
        m1: MutableMap<String, Int>,
        m2: MutableMap<String, Int>,
        m3: MutableMap<String, Int>,
        num: String,
        amount: Int,
    ) {
        if (num.isEmpty() || amount <= 0) return
        when (num.length) {
            1 -> m1[num] = (m1[num] ?: 0) + amount
            2 -> m2[num] = (m2[num] ?: 0) + amount
            3 -> m3[num] = (m3[num] ?: 0) + amount
        }
    }

    /**
     * Splits an unrated digit chunk into 1-ank, 2-ank (jodi), or 3-ank (panna) numbers.
     * - 1..3 digits (e.g. "3", "34", "128"): kept intact.
     * - 4+ digits (e.g. "3456"): split by hintWidth (2 or 3 when evenly divisible), else single digits.
     */
    private fun expandUnratedDigits(digits: String, hintWidth: Int = 1): List<String> {
        if (digits.isEmpty() || !digits.all(Char::isDigit)) return emptyList()
        if (digits.length <= 3) return listOf(digits)
        return when {
            hintWidth in 2..3 && digits.length % hintWidth == 0 -> digits.chunked(hintWidth)
            else -> digits.map { it.toString() }
        }
    }

    fun parse(text: String): ParsedResult {
        val m1 = LinkedHashMap<String, Int>()
        val m2 = LinkedHashMap<String, Int>()
        val m3 = LinkedHashMap<String, Int>()
        val skipped = ArrayList<String>()

        if (text.isBlank()) return ParsedResult()

        // 1) Marathi / Hindi "रु 50 ने" format
        if (HINDI_RUPEE_DETECT.containsMatchIn(text)) {
            val clean = text.replace(HINDI_TOTAL_CUT, " ")
            var lastIndex = 0
            for (match in HINDI_RUPEE_TOKEN.findAll(clean)) {
                val nums = DIGITS_1_TO_3.findAll(clean.substring(lastIndex, match.range.first))
                    .map { it.value }
                    .toList()
                val rate = match.groupValues[1].toIntOrNull() ?: 0
                if (rate > 0) {
                    for (n in nums) addEntry(m1, m2, m3, n, rate)
                }
                lastIndex = match.range.last + 1
            }
            return ParsedResult(m1, m2, m3, skipped)
        }

        // 2) First pass: collect rated entries, rate markers, and unrated numbers
        //    so any ank without paise inherits the paise from below/above.
        val items = ArrayList<ParseItem>()
        val lines = text.split(Regex("""\r?\n+"""))

        for (rawLine in lines) {
            val ln = rawLine.trim()
            if (ln.isEmpty()) continue

            // 2a) Rate-only line (e.g. "= 50", "₹50")
            val rateOnly = RATE_ONLY_LINE.matchEntire(ln)
            if (rateOnly != null) {
                val rate = rateOnly.groupValues[1].toIntOrNull() ?: 0
                if (rate > 0) items.add(ParseItem.RateMarker(rate))
                continue
            }

            // 2b) Unrated line ending with empty operator (e.g. "3 =", "3456 =")
            val emptyEq = EMPTY_EQ_LINE.matchEntire(ln)
            if (emptyEq != null) {
                val toks = DIGITS_ANY.findAll(emptyEq.groupValues[1]).map { it.value }.toList()
                val expanded = toks.flatMap { expandUnratedDigits(it) }
                if (expanded.isNotEmpty()) items.add(ParseItem.Unrated(expanded))
                continue
            }

            // 2c) SP / DP / TP format (e.g. "1 sp 50", "5-dp-20")
            val pm = PANNA_TYPE_LINE.matchEntire(ln)
            if (pm != null) {
                val digit = pm.groupValues[1].toIntOrNull() ?: -1
                val type = pm.groupValues[2].uppercase()
                val rate = pm.groupValues[3].toIntOrNull() ?: 0
                val list = when (type) {
                    "SP" -> HisabConstants.SP[digit]
                    "DP" -> HisabConstants.DP[digit]
                    else -> HisabConstants.TP[digit]
                }
                if (list != null && rate > 0) {
                    for (p in list) items.add(ParseItem.Rated(p, rate))
                }
                continue
            }

            // 2d) Family format (e.g. "12 fm 50", "128 family 10")
            val fm = FAMILY_LINE.matchEntire(ln)
            if (fm != null) {
                val nums = DIGITS_1_TO_3.findAll(fm.groupValues[1]).map { it.value }.toList()
                val rate = fm.groupValues[2].toIntOrNull() ?: 0
                if (nums.isNotEmpty() && rate > 0) {
                    for (n in nums) {
                        when (n.length) {
                            2 -> jodiFamily(n).forEach { items.add(ParseItem.Rated(it, rate)) }
                            3 -> pannaFamily(n).forEach { items.add(ParseItem.Rated(it, rate)) }
                            else -> {
                                items.add(ParseItem.Rated(n, rate))
                                val cut = HisabConstants.CUT[n[0]] ?: n[0]
                                items.add(ParseItem.Rated(cut.toString(), rate))
                            }
                        }
                    }
                }
                continue
            }

            // 2e) Space-separated multiple "num.amt" pairs with optional unrated middle tokens
            //     e.g. "2.50 3456 7.50" -> 2=50, unrated [3,4,5,6], 7=50 -> all get 50!
            if (ln.contains('.') && ln.any { it.isWhitespace() } && !ln.contains('=') && !ln.contains('₹')) {
                val parts = ln.split(Regex("""\s+""")).filter { it.isNotEmpty() }
                val dotPairs = parts.filter { SINGLE_DOT_PAIR.matches(it) }
                if (dotPairs.size >= 2) {
                    val hintWidth = dotPairs.first().substringBefore('.').length.coerceIn(1, 3)
                    for (part in parts) {
                        if (SINGLE_DOT_PAIR.matches(part)) {
                            val (n, aStr) = part.split('.')
                            val amt = aStr.toIntOrNull() ?: 0
                            if (amt > 0) items.add(ParseItem.Rated(n, amt))
                        } else if (part.all { it.isDigit() }) {
                            val expanded = expandUnratedDigits(part, hintWidth)
                            if (expanded.isNotEmpty()) items.add(ParseItem.Unrated(expanded))
                        }
                    }
                    continue
                }
            }

            // 2f) Glued dot-pair format (e.g. "2.5034567.50", "2.503456.7.50", "12.50345678.50")
            //     Splits top pair, unrated middle digits, and bottom pair so middle inherits top/bottom paise!
            val dotSegments = ln.split('.')
            if (!ln.contains('=') && !ln.contains('₹') && !ln.contains(' ') &&
                dotSegments.size >= 3 && dotSegments.all { it.isNotEmpty() && it.all(Char::isDigit) }
            ) {
                val hasGluedMiddle = dotSegments.subList(1, dotSegments.lastIndex).any { it.length >= 4 }
                if (hasGluedMiddle && dotSegments.first().length in 1..3) {
                    if (parseGluedDotLine(dotSegments, items)) continue
                }
            }

            // 2g) "=" or "₹" format
            if (ln.contains('"') || ln.contains('₹') || ln.contains('=')) {
                val split = ln.split('=', '₹')
                if (split.size >= 2) {
                    val rateStr = split.last().filter { it.isDigit() }
                    val rate = rateStr.toIntOrNull() ?: 0
                    val nums = DIGITS_1_TO_3.findAll(split.dropLast(1).joinToString(" "))
                        .map { it.value }
                        .toList()
                    if (nums.isNotEmpty() && rate > 0) {
                        for (n in nums) items.add(ParseItem.Rated(n, rate))
                        continue
                    }
                }
            }

            // 2h) Standard space / dot / dash / comma separated numbers with trailing rate
            val tokens = DIGITS_ANY.findAll(ln).map { it.value }.toList()
            if (tokens.size >= 2) {
                val rate = tokens.last().toIntOrNull() ?: 0
                if (rate > 0) {
                    for (i in 0 until tokens.lastIndex) {
                        if (tokens[i].length <= 3) {
                            items.add(ParseItem.Rated(tokens[i], rate))
                        } else {
                            items.add(ParseItem.Unrated(expandUnratedDigits(tokens[i])))
                        }
                    }
                }
            } else if (tokens.size == 1) {
                // Standalone number with NO paise (e.g. "3456", "34", "128", "5")
                // Inherits paise from below/above in pass 2!
                val expanded = expandUnratedDigits(tokens[0])
                if (expanded.isNotEmpty()) items.add(ParseItem.Unrated(expanded))
            }
        }

        // 3) Second pass: emit Rated entries, and resolve every Unrated ank using nearest paise below (or above)
        val rates: List<Int?> = items.map { item ->
            when (item) {
                is ParseItem.Rated -> item.amount
                is ParseItem.RateMarker -> item.amount
                is ParseItem.Unrated -> null
            }
        }

        for (i in items.indices) {
            when (val item = items[i]) {
                is ParseItem.Rated -> addEntry(m1, m2, m3, item.num, item.amount)
                is ParseItem.RateMarker -> Unit
                is ParseItem.Unrated -> {
                    val rateBelow = ((i + 1) until items.size).firstNotNullOfOrNull { rates[it] }
                    val rateAbove = ((i - 1) downTo 0).firstNotNullOfOrNull { rates[it] }
                    val effectiveRate = rateBelow ?: rateAbove
                    if (effectiveRate != null && effectiveRate > 0) {
                        for (n in item.nums) addEntry(m1, m2, m3, n, effectiveRate)
                    } else {
                        skipped.addAll(item.nums)
                    }
                }
            }
        }

        return ParsedResult(m1, m2, m3, skipped)
    }

    /**
     * Parses glued dot-separated strings such as `2.5034567.50` ->
     * Rated("2", 50), Unrated(["3","4","5","6"]), Rated("7", 50)
     * so pass 2 assigns the nearest top/bottom paise (`50`) to `3, 4, 5, 6` as well.
     */
    private fun parseGluedDotLine(
        segments: List<String>,
        out: MutableList<ParseItem>,
    ): Boolean {
        val firstNum = segments.first()
        val lastAmt = segments.last().toIntOrNull() ?: return false
        if (firstNum.length !in 1..3 || lastAmt <= 0) return false
        val hintWidth = firstNum.length

        // Single glued bridge: e.g. ["2", "5034567", "50"]
        if (segments.size == 3) {
            val middle = segments[1]
            val amtMatch = LEADING_AMOUNT_REGEX.find(middle) ?: return false
            val topAmt = amtMatch.value.toIntOrNull() ?: return false
            val remainder = middle.substring(amtMatch.value.length)
            if (remainder.isEmpty()) return false

            val bottomLen = if (firstNum.length <= 3 && remainder.length > firstNum.length) firstNum.length else 1
            val bottomNum = remainder.takeLast(bottomLen)
            val middleDigits = remainder.dropLast(bottomLen)

            out.add(ParseItem.Rated(firstNum, topAmt))
            if (middleDigits.isNotEmpty()) {
                out.add(ParseItem.Unrated(expandUnratedDigits(middleDigits, hintWidth)))
            }
            out.add(ParseItem.Rated(bottomNum, lastAmt))
            return true
        }

        // Multiple dot segments with a glued first bridge: e.g. ["2", "503456", "7", "50"]
        val bridge = segments[1]
        val amtMatch = LEADING_AMOUNT_REGEX.find(bridge) ?: return false
        val topAmt = amtMatch.value.toIntOrNull() ?: return false
        val middleStart = bridge.substring(amtMatch.value.length)

        out.add(ParseItem.Rated(firstNum, topAmt))
        if (middleStart.isNotEmpty()) {
            out.add(ParseItem.Unrated(expandUnratedDigits(middleStart, hintWidth)))
        }

        var idx = 2
        while (idx < segments.lastIndex) {
            val seg = segments[idx]
            if (idx == segments.lastIndex - 1) {
                val bottomNum = if (seg.length <= 3) seg else seg.takeLast(hintWidth)
                if (seg.length > bottomNum.length) {
                    out.add(ParseItem.Unrated(expandUnratedDigits(seg.dropLast(bottomNum.length), hintWidth)))
                }
                out.add(ParseItem.Rated(bottomNum, lastAmt))
                idx++
            } else {
                val nextSeg = segments[idx + 1]
                if (seg.length in 1..3 && nextSeg.length >= 4) {
                    val mAmt = LEADING_AMOUNT_REGEX.find(nextSeg)
                    if (mAmt != null) {
                        val aVal = mAmt.value.toIntOrNull() ?: 0
                        if (aVal > 0) out.add(ParseItem.Rated(seg, aVal))
                        val rest = nextSeg.substring(mAmt.value.length)
                        if (rest.isNotEmpty()) {
                            out.add(ParseItem.Unrated(expandUnratedDigits(rest, hintWidth)))
                        }
                        idx += 2
                        continue
                    }
                }
                out.add(ParseItem.Unrated(expandUnratedDigits(seg, hintWidth)))
                idx++
            }
        }
        return true
    }
}
