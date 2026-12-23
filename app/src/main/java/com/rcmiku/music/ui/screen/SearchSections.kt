package com.rcmiku.music.ui.screen

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.rcmiku.music.R
import com.rcmiku.music.constants.ListItemHeight
import com.rcmiku.music.ui.design.ShimmerAsyncImage
import com.rcmiku.music.ui.design.SkeletonBlurInBox
import com.rcmiku.music.ui.design.SkeletonDefaults
import com.rcmiku.music.ui.design.SkeletonShimmerContainer
import com.rcmiku.music.ui.icons.Album
import com.rcmiku.music.ui.icons.ArrowInsert
import com.rcmiku.music.ui.icons.AudioLines
import com.rcmiku.music.ui.icons.History
import com.rcmiku.music.ui.icons.LocalFireDepartment
import com.rcmiku.music.ui.icons.Search
import com.rcmiku.music.ui.icons.TrendingUp
import com.rcmiku.music.ui.icons.UserRound
import com.rcmiku.music.ui.theme.JetMeloShapes
import com.rcmiku.music.ui.theme.LocalJetMeloExtendedColors
import com.rcmiku.music.utils.ImagePreloadUtil
import com.rcmiku.music.viewModel.SearchSuggestion
import com.rcmiku.ncmapi.api.search.SearchType

enum class SearchContentMode { DISCOVERY, SUGGESTIONS, RESULTS }

internal fun resolveSearchContentMode(
    isEditing: Boolean,
    inputQuery: String,
    submittedQuery: String
): SearchContentMode = when {
    !isEditing && submittedQuery.isNotBlank() -> SearchContentMode.RESULTS
    inputQuery.isNotBlank() -> SearchContentMode.SUGGESTIONS
    else -> SearchContentMode.DISCOVERY
}

internal fun shouldPopOnBack(
    mode: SearchContentMode,
    cameFromAutoSubmit: Boolean
): Boolean = !(mode == SearchContentMode.RESULTS && !cameFromAutoSubmit)

private val SEARCH_WHITESPACE_REGEX = Regex("\\s+")

fun highlightSearchKeyword(
    text: String,
    query: String,
    highlightColor: Color
): AnnotatedString {
    if (query.isBlank()) return AnnotatedString(text)
    val tokens = query.trim().split(SEARCH_WHITESPACE_REGEX).filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return AnnotatedString(text)
    val regex = Regex(tokens.joinToString("|") { Regex.escape(it) }, RegexOption.IGNORE_CASE)
    val matches = regex.findAll(text).toList()
    if (matches.isEmpty()) return AnnotatedString(text)

    return buildAnnotatedString {
        var lastIndex = 0
        for (match in matches) {
            if (match.range.first > lastIndex) append(text.substring(lastIndex, match.range.first))
            withStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.Bold)) {
                append(match.value)
            }
            lastIndex = match.range.last + 1
        }
        if (lastIndex < text.length) append(text.substring(lastIndex))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchDiscoveryContent(
    searchHistory: List<String>,
    hotSearches: List<String>,
    isHotLoading: Boolean,
    bottomContentPadding: Dp,
    onHistoryClick: (String) -> Unit,
    onHistoryDelete: (String) -> Unit,
    onClearHistory: () -> Unit,
    onHotSearchClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val emberAccent = LocalJetMeloExtendedColors.current.emberAccent
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp + bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (searchHistory.isNotEmpty()) {
            item(key = "recent_header") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.recent_searches),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = onClearHistory,
                        shape = JetMeloShapes.full,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.clear_all),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            itemsIndexed(
                items = searchHistory,
                key = { index, item -> "history_${item}_$index" }
            ) { _, historyItem ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .clip(JetMeloShapes.medium)
                        .clickable { onHistoryClick(historyItem) }
                        .height(48.dp)
                        .padding(start = 8.dp, end = 2.dp)
                ) {
                    Icon(History, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = historyItem,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onHistoryDelete(historyItem) }, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.delete),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        item(key = "hot_searches_section") {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(LocalFireDepartment, null, tint = emberAccent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.hot_searches),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(12.dp))
                SkeletonBlurInBox(
                    isLoading = isHotLoading && hotSearches.isEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    skeleton = {
                        val baseColor = SkeletonDefaults.baseColor()
                        SkeletonShimmerContainer(modifier = Modifier.fillMaxWidth()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                listOf(80.dp, 110.dp, 90.dp, 120.dp, 85.dp, 100.dp).forEach { w ->
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 44.dp)
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Box(
                                            Modifier
                                                .width(w)
                                                .height(36.dp)
                                                .clip(JetMeloShapes.full)
                                                .background(baseColor)
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        hotSearches.forEachIndexed { index, tag ->
                            key("hot_${tag}_$index") {
                                HotSearchChip(tag = tag, isTop = index < 2, emberAccent = emberAccent) {
                                    onHotSearchClick(tag)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HotSearchChip(tag: String, isTop: Boolean, emberAccent: Color, onClick: () -> Unit) {
    val containerColor = if (isTop) emberAccent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh
    val border = if (isTop) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f))
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(JetMeloShapes.full)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Surface(
            shape = JetMeloShapes.full,
            color = containerColor,
            border = border,
            modifier = Modifier.defaultMinSize(minHeight = 36.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                if (isTop) {
                    Icon(TrendingUp, null, tint = emberAccent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(text = tag, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
internal fun SearchSuggestionsContent(
    suggestions: List<SearchSuggestion>,
    query: String,
    bottomContentPadding: Dp,
    onSelectQuery: (String) -> Unit,
    onInsertQuery: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val keywords = remember(suggestions) { suggestions.filterIsInstance<SearchSuggestion.Keyword>() }
    val artists = remember(suggestions) { suggestions.filterIsInstance<SearchSuggestion.Artist>() }
    val songs = remember(suggestions) { suggestions.filterIsInstance<SearchSuggestion.Song>() }
    val albums = remember(suggestions) { suggestions.filterIsInstance<SearchSuggestion.Album>() }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp + bottomContentPadding)
    ) {
        itemsIndexed(keywords, key = { index, kw -> "kw_${kw.keyword}_$index" }) { _, kw ->
            SuggestionRow(kw.keyword, null, null, query, { onSelectQuery(kw.keyword) }, { onInsertQuery(kw.keyword) }) {
                TonalIconBox(40.dp, MaterialTheme.colorScheme.surfaceContainerHighest) {
                    Icon(Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                }
            }
        }
        itemsIndexed(artists, key = { index, artist -> "artist_${artist.id}_$index" }) { _, artist ->
            val label = stringResource(R.string.artist)
            SuggestionRow(artist.name, label, label, query, { onSelectQuery(artist.name) }, { onInsertQuery(artist.name) }) {
                if (!artist.avatarUrl.isNullOrEmpty()) {
                    SuggestionArtwork(
                        url = artist.avatarUrl,
                        contentDescription = artist.name,
                        shape = CircleShape
                    )
                } else {
                    Box(
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(UserRound, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
        itemsIndexed(songs, key = { index, song -> "song_${song.id}_$index" }) { _, song ->
            SuggestionRow(
                title = song.name,
                subtitle = song.artistName.takeIf { it.isNotBlank() },
                badgeText = stringResource(R.string.song),
                query = query,
                onSelect = { onSelectQuery(song.name) },
                onInsert = { onInsertQuery(song.name) }
            ) {
                if (!song.coverUrl.isNullOrEmpty()) {
                    SuggestionArtwork(
                        url = song.coverUrl,
                        contentDescription = song.name,
                        shape = JetMeloShapes.small
                    )
                } else {
                    TonalIconBox(44.dp, MaterialTheme.colorScheme.primaryContainer) {
                        Icon(AudioLines, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
        itemsIndexed(albums, key = { index, album -> "album_${album.id}_$index" }) { _, album ->
            SuggestionRow(
                title = album.name,
                subtitle = album.artistName.takeIf { it.isNotBlank() },
                badgeText = stringResource(R.string.album),
                query = query,
                onSelect = { onSelectQuery(album.name) },
                onInsert = { onInsertQuery(album.name) }
            ) {
                if (!album.coverUrl.isNullOrEmpty()) {
                    SuggestionArtwork(
                        url = album.coverUrl,
                        contentDescription = album.name,
                        shape = JetMeloShapes.small
                    )
                } else {
                    TonalIconBox(44.dp, MaterialTheme.colorScheme.tertiaryContainer) {
                        Icon(Album, null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestionArtwork(
    url: String,
    contentDescription: String?,
    shape: Shape,
    size: Dp = 44.dp
) {
    val context = LocalContext.current
    val imageRequest = remember(context, url) {
        ImageRequest.Builder(context)
            .data(url)
            .size(ImagePreloadUtil.ThumbnailRequestSizePx)
            .crossfade(false)
            .build()
    }
    ShimmerAsyncImage(
        model = imageRequest,
        contentDescription = contentDescription,
        shape = shape,
        modifier = Modifier.size(size)
    )
}

@Composable
private fun TonalIconBox(size: Dp, containerColor: Color, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.size(size).clip(JetMeloShapes.small).background(containerColor),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun SuggestBadge(text: String, modifier: Modifier = Modifier) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = JetMeloShapes.extraSmall, modifier = modifier) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun SuggestionRow(
    title: String,
    subtitle: String?,
    badgeText: String?,
    query: String,
    onSelect: () -> Unit,
    onInsert: () -> Unit,
    leadingContent: @Composable () -> Unit
) {
    val highlightColor = MaterialTheme.colorScheme.primary
    val highlightedTitle = remember(title, query, highlightColor) { highlightSearchKeyword(title, query, highlightColor) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .clip(JetMeloShapes.medium)
            .height(ListItemHeight)
            .clickable(onClick = onSelect)
            .padding(start = 8.dp, end = 4.dp)
    ) {
        leadingContent()
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = highlightedTitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (badgeText != null) SuggestBadge(badgeText, Modifier.padding(start = 6.dp))
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(onClick = onInsert) {
            Icon(ArrowInsert, stringResource(R.string.insert_query), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun SearchCategoryPillRow(
    tabs: List<Pair<SearchType, String>>,
    selectedTabIndex: Int,
    onSelectType: (SearchType) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorSpec = remember { tween<Color>(200) }

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(tabs, key = { index, item -> "tab_${item.first}_$index" }) { index, item ->
            val isSelected = index == selectedTabIndex
            val containerColor by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                animationSpec = colorSpec,
                label = "search_pill_container"
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = colorSpec,
                label = "search_pill_text"
            )
            val border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.24f))

            Surface(
                shape = JetMeloShapes.full,
                color = containerColor,
                border = border,
                modifier = Modifier
                    .defaultMinSize(minHeight = 36.dp)
                    .clip(JetMeloShapes.full)
                    .semantics { selected = isSelected }
                    .clickable(role = Role.Tab) { onSelectType(item.first) }
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(
                        text = item.second,
                        style = MaterialTheme.typography.labelLarge,
                        color = textColor,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}
