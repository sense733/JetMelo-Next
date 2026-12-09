package com.rcmiku.music.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.rcmiku.music.ui.screen.SearchContentMode
import com.rcmiku.music.ui.screen.highlightSearchKeyword
import com.rcmiku.music.ui.screen.resolveSearchContentMode
import com.rcmiku.music.ui.screen.shouldPopOnBack
import com.rcmiku.music.viewModel.SearchSuggestion
import com.rcmiku.music.viewModel.mapSearchSuggestions
import com.rcmiku.ncmapi.model.Artist
import com.rcmiku.ncmapi.model.SearchSuggestKeywordResult
import com.rcmiku.ncmapi.model.SearchSuggestMatch
import com.rcmiku.ncmapi.model.SongAlbum
import com.rcmiku.ncmapi.model.SuggestAlbum
import com.rcmiku.ncmapi.model.SuggestSong
import com.rcmiku.ncmapi.model.WebSearchSuggestResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchScreenStateTest {

    @Test
    fun resolveSearchContentMode_handlesAllCombinations() {
        assertEquals(
            SearchContentMode.RESULTS,
            resolveSearchContentMode(isEditing = false, inputQuery = "周杰伦", submittedQuery = "周杰伦")
        )
        assertEquals(
            SearchContentMode.RESULTS,
            resolveSearchContentMode(isEditing = false, inputQuery = "", submittedQuery = "周杰伦")
        )
        assertEquals(
            SearchContentMode.SUGGESTIONS,
            resolveSearchContentMode(isEditing = true, inputQuery = "周杰", submittedQuery = "周杰伦")
        )
        assertEquals(
            SearchContentMode.SUGGESTIONS,
            resolveSearchContentMode(isEditing = false, inputQuery = "周杰", submittedQuery = "")
        )
        assertEquals(
            SearchContentMode.DISCOVERY,
            resolveSearchContentMode(isEditing = true, inputQuery = "", submittedQuery = "周杰伦")
        )
        assertEquals(
            SearchContentMode.DISCOVERY,
            resolveSearchContentMode(isEditing = false, inputQuery = "   ", submittedQuery = "   ")
        )
    }

    @Test
    fun shouldPopOnBack_returnsFalseOnlyForNonAutoSubmittedResults() {
        assertFalse(shouldPopOnBack(SearchContentMode.RESULTS, cameFromAutoSubmit = false))
        assertTrue(shouldPopOnBack(SearchContentMode.RESULTS, cameFromAutoSubmit = true))
        assertTrue(shouldPopOnBack(SearchContentMode.DISCOVERY, cameFromAutoSubmit = false))
        assertTrue(shouldPopOnBack(SearchContentMode.DISCOVERY, cameFromAutoSubmit = true))
        assertTrue(shouldPopOnBack(SearchContentMode.SUGGESTIONS, cameFromAutoSubmit = false))
        assertTrue(shouldPopOnBack(SearchContentMode.SUGGESTIONS, cameFromAutoSubmit = true))
    }

    @Test
    fun shouldPopOnBack_discoveryAndSuggestionsAlwaysPopDirectly() {
        val discoveryMode = resolveSearchContentMode(
            isEditing = true,
            inputQuery = "",
            submittedQuery = ""
        )
        val suggestionsMode = resolveSearchContentMode(
            isEditing = true,
            inputQuery = "周杰",
            submittedQuery = ""
        )

        assertEquals(SearchContentMode.DISCOVERY, discoveryMode)
        assertEquals(SearchContentMode.SUGGESTIONS, suggestionsMode)
        assertTrue(shouldPopOnBack(discoveryMode, cameFromAutoSubmit = false))
        assertTrue(shouldPopOnBack(discoveryMode, cameFromAutoSubmit = true))
        assertTrue(shouldPopOnBack(suggestionsMode, cameFromAutoSubmit = false))
        assertTrue(shouldPopOnBack(suggestionsMode, cameFromAutoSubmit = true))
    }

    @Test
    fun highlightSearchKeyword_blankOrNoMatchProducesUnstyledText() {
        val highlight = Color.Red
        val blankResult = highlightSearchKeyword("夜曲 - 周杰伦", "   ", highlight)
        assertEquals("夜曲 - 周杰伦", blankResult.text)
        assertTrue(blankResult.spanStyles.isEmpty())

        val noMatchResult = highlightSearchKeyword("夜曲 - 周杰伦", "Taylor", highlight)
        assertEquals("夜曲 - 周杰伦", noMatchResult.text)
        assertTrue(noMatchResult.spanStyles.isEmpty())
    }

    @Test
    fun highlightSearchKeyword_highlightsMultiTokenCaseInsensitiveMatches() {
        val highlight = Color.Cyan
        val text = "Jay Chou - 夜曲 (Live)"
        val result = highlightSearchKeyword(text, "  jay   live ", highlight)

        assertEquals(text, result.text)
        assertEquals(2, result.spanStyles.size)

        val firstSpan = result.spanStyles[0]
        assertEquals("Jay", text.substring(firstSpan.start, firstSpan.end))
        assertEquals(highlight, firstSpan.item.color)
        assertEquals(FontWeight.Bold, firstSpan.item.fontWeight)

        val secondSpan = result.spanStyles[1]
        assertEquals("Live", text.substring(secondSpan.start, secondSpan.end))
        assertEquals(highlight, secondSpan.item.color)
        assertEquals(FontWeight.Bold, secondSpan.item.fontWeight)
    }

    @Test
    fun highlightSearchKeyword_escapesRegexMetacharactersSafely() {
        val highlight = Color.Magenta
        val text = "Track [1] (Remix) + \$9.99?"
        val result = highlightSearchKeyword(text, "[1] \$9.99?", highlight)

        assertEquals(text, result.text)
        assertEquals(2, result.spanStyles.size)
        assertEquals("[1]", text.substring(result.spanStyles[0].start, result.spanStyles[0].end))
        assertEquals("\$9.99?", text.substring(result.spanStyles[1].start, result.spanStyles[1].end))
    }

    @Test
    fun mapSearchSuggestions_derivesRealCoversFromPicIdAndFallsBackToNull() {
        val webResult = WebSearchSuggestResult(
            artists = listOf(
                Artist(
                    id = 6452,
                    name = "周杰伦",
                    picUrl = null,
                    picId = 109951171072769603L
                )
            ),
            songs = listOf(
                SuggestSong(
                    id = 1,
                    name = "富士山下",
                    artists = listOf(Artist(id = 2116, name = "陈奕迅")),
                    album = SongAlbum(id = 6451, name = "What's Going On…?", picId = 109951171844247587L)
                ),
                SuggestSong(
                    id = 2,
                    name = "无封面歌曲",
                    artists = listOf(Artist(id = 1, name = "未知")),
                    album = SongAlbum(id = 2, name = "无图专辑")
                )
            ),
            albums = listOf(
                SuggestAlbum(
                    id = 6341,
                    name = "认了吧",
                    artist = Artist(id = 2116, name = "陈奕迅"),
                    picId = 18546562139313276L
                )
            )
        )
        val keywordResult = SearchSuggestKeywordResult(
            allMatch = listOf(
                SearchSuggestMatch(keyword = "周杰伦"),
                SearchSuggestMatch(keyword = "周杰伦新歌")
            )
        )

        val mapped = mapSearchSuggestions(webResult, keywordResult)

        val artist = mapped.filterIsInstance<SearchSuggestion.Artist>().single()
        assertEquals(
            "https://p1.music.126.net/DHFeOZ7tjcDSY-oapbCcxg==/109951171072769603.jpg",
            artist.avatarUrl
        )

        val songs = mapped.filterIsInstance<SearchSuggestion.Song>()
        assertEquals(2, songs.size)
        assertEquals(
            "https://p1.music.126.net/oSMs7RzJFx0TgWCqRC8XjA==/109951171844247587.jpg",
            songs[0].coverUrl
        )
        assertNull(songs[1].coverUrl)

        val album = mapped.filterIsInstance<SearchSuggestion.Album>().single()
        assertEquals(
            "https://p1.music.126.net/Po0tJTtv4aBaYozWlnojHg==/18546562139313276.jpg",
            album.coverUrl
        )

        val keywords = mapped.filterIsInstance<SearchSuggestion.Keyword>()
        assertEquals(listOf("周杰伦新歌"), keywords.map { it.keyword })

        val emptyWebMapped = mapSearchSuggestions(
            WebSearchSuggestResult(
                albums = listOf(SuggestAlbum(id = 99, name = "空封面专辑"))
            ),
            null
        )
        val emptyAlbum = emptyWebMapped.filterIsInstance<SearchSuggestion.Album>().single()
        assertNull(emptyAlbum.coverUrl)
    }
}
