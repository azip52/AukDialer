package auk.dialer.vroot.controller.util

import auk.dialer.vroot.modal.data.Contact
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactSearchTest {
    private fun contact(name: String) = SearchableContact(Contact(id = "1", name = name))

    private fun SearchableContact.finds(vararg queries: String) {
        for (query in queries) {
            assertTrue("${contact.name} should match $query", matchesDialled(query, byLetters = true))
        }
    }

    @Test
    fun matchesInitialsFullSyllablesAndMixedPrefixes() {
        val zhangSan = contact("张三")
        zhangSan.finds("97", "94264726", "942647", "9726", "9426472", "726")
        assertFalse(zhangSan.matchesDialled("4264", true)) // Inside a syllable
        assertFalse(zhangSan.matchesDialled("942647267", true))
        assertFalse(zhangSan.matchesDialled("", true))
        assertFalse(zhangSan.matchesDialled("*97#", true))
    }

    @Test
    fun supportsTraditionalCharactersAndMultipleReadingsWithoutTones() {
        contact("張三").finds("97", "94264726")
        contact("重庆").finds("27", "246647464", "97", "946647464") // chong/zhong + qing
        contact("单明").finds("76464", "74266464", "3266464") // shan/dan + ming
        contact("吕布").finds("5828") // lü + bu
    }

    @Test
    fun includesFormerlyMissingReadingsAndJapaneseSearchAliases() {
        contact("丆三").finds("47", "426726")
        contact("摗").finds("768", "7664")
        contact("烪").finds("9436")
        contact("桛").finds("5273", "52734")
        contact("瓧").finds("74492")
        contact("瓰").finds("33692")
        contact("瓱").finds("62692")
        contact("瓼").finds("5492")
        contact("甅").finds("54")
    }

    @Test
    fun everyDictionaryEntryHasSearchableReadings() {
        val stream = checkNotNull(javaClass.getResourceAsStream("/pinyindb/unicode_to_hanyu_pinyin.txt"))
        val characters = mutableSetOf<Char>()
        stream.bufferedReader().forEachLine { line ->
            val c = line.substringBefore(' ').toInt(16).toChar()
            assertTrue("Duplicate $c", characters.add(c))
            val index = checkNotNull(PinyinKeys.from(c.toString()))
            for (reading in line.substringAfter('(').substringBefore(')').split(',')) {
                val keys = dialPadKeys(reading.filter { it in 'a'..'z' })
                assertTrue(line, reading != "none0" && index.matches(keys))
            }
        }
        assertTrue(characters.contains('〇'))
        assertTrue(('\u4e00'..'\u9fa5').all { it in characters })
    }

    @Test
    fun handlesLatinWordsDigitsAndSeparatorsNextToChinese() {
        contact("Tom张-三").finds("86697", "86694264", "97")
        contact("张三A2").finds("9722", "72622", "22")
        contact("张 三").finds("97")
        val unknown = contact("张\u9fff三")
        assertFalse(unknown.matchesDialled("97", true))
        unknown.finds("726")
    }

    @Test
    fun searchesEachFieldSeparatelyAndRespectsTheDialPadSwitch() {
        val entry = SearchableContact(
            Contact("1", "王明", nickname = "小李", company = "中国银行", phoneNumbers = listOf("+33 6 11 22 33 44"))
        )
        entry.finds("96", "95", "942654", "94664486", "9494")
        assertFalse(entry.matchesDialled("9695", true))
        assertFalse(entry.matchesDialled("95", false))
        assertFalse(entry.matchesDialled("942654", false))
        assertTrue(entry.matchesDialled("0611", false))
        assertTrue(entry.matchesDialled("2233", false))
        assertTrue(entry.matches("小李"))
        assertFalse(entry.matches("942654"))
    }

    @Test
    fun keepsLatinWordBoundariesAndAccentFolding() {
        val entry = contact("Hélène-Lars")
        entry.finds("435363", "527", "435363527")
        assertFalse(entry.matchesDialled("353", true))
        assertTrue(entry.matches("helene"))
    }

    @Test
    fun longAmbiguousNamesDoNotRequireEveryReadingCombination() {
        val entry = contact("重".repeat(80))
        entry.finds("29".repeat(40))
        assertFalse(entry.matchesDialled("29".repeat(40) + "5", true))
    }
}
