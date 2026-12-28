package auk.dialer.vroot.controller.util

/**
 * Each Han character can contribute either a whole syllable or its initial, in any of its
 * readings. A Latin word or digit run contributes its usual dial pad keys as a single unit.
 * As in Emerald Dialer, a search can start at any syllable and stop partway through the last.
 */
internal class PinyinKeys private constructor(private val units: List<Array<String>>) {
    private val maxDigits = units.sumOf { choices -> choices.maxOfOrNull { it.length } ?: 0 }

    fun matches(query: String): Boolean {
        if (query.isEmpty() || query.length > maxDigits) return false

        // Work backwards. At each unit, suffix[q] says whether the rest of the name can
        // match query[q..]. Reading larger offsets before overwriting them lets us use
        // one row, without enumerating combinations of readings for a long name.
        val suffix = BooleanArray(query.length + 1)
        suffix[query.length] = true
        for (i in units.indices.reversed()) {
            for (q in query.indices) {
                suffix[q] = units[i].any { keys ->
                    val count = minOf(keys.length, query.length - q)
                    suffix[q + count] && query.regionMatches(q, keys, 0, count)
                }
            }
            if (suffix[0]) return true
        }
        return false
    }

    companion object {
        private fun isHan(c: Char) = c == '〇' || c in '\u4e00'..'\u9fff'

        fun from(text: String): PinyinKeys? {
            if (text.none(::isHan)) return null
            val units = mutableListOf<Array<String>>()
            var i = 0
            while (i < text.length) {
                val c = text[i++]
                if (isDialPadSeparator(c)) continue
                if (isHan(c)) {
                    // An unknown character breaks a match, but the next one can still start it.
                    units.add(readings[c.code] ?: emptyArray())
                } else {
                    val start = i - 1
                    while (i < text.length && !isHan(text[i]) && !isDialPadSeparator(text[i])) i++
                    units.add(arrayOf(dialPadKeys(text.substring(start, i))))
                }
            }
            return PinyinKeys(units)
        }

        // Only load the offline pinyin4j table for contact lists containing Han characters.
        // Share choices for homophones across the whole address book.
        private val readings by lazy {
            val table = arrayOfNulls<Array<String>>(0xa000)
            val shared = mutableMapOf<String, Array<String>>()
            val stream = PinyinKeys::class.java.getResourceAsStream("/pinyindb/unicode_to_hanyu_pinyin.txt")
            stream?.bufferedReader()?.forEachLine { line ->
                val code = line.substringBefore(' ').toInt(16)
                val record = line.substringAfter('(').substringBefore(')')
                if (record != "none0") {
                    table[code] = shared.getOrPut(record) {
                        // Ignore tones and marks such as the colon in "lu:3" (ü, u and v share 8).
                        record.split(',').flatMap { reading ->
                            val keys = dialPadKeys(reading.filter { it in 'a'..'z' })
                            listOf(keys, keys.take(1))
                        }.distinct().toTypedArray()
                    }
                }
            }
            table
        }
    }
}
