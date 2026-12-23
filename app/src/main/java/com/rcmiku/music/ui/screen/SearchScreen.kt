package com.rcmiku.music.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.OverlayClip
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.rcmiku.music.LocalPlayerController
import com.rcmiku.music.LocalPlayerState
import com.rcmiku.music.R
import com.rcmiku.music.data.favoriteSongIdsDatastore
import com.rcmiku.music.extensions.addSong
import com.rcmiku.music.ui.components.AlbumListItem
import com.rcmiku.music.ui.components.ArtistListItem
import com.rcmiku.music.ui.components.PlaylistListItem
import com.rcmiku.music.ui.components.SongListItem
import com.rcmiku.music.ui.components.SongMenuBottomSheet
import com.rcmiku.music.ui.components.VoiceListItem
import androidx.compose.foundation.shape.CircleShape
import com.rcmiku.music.ui.design.EmptyState
import com.rcmiku.music.ui.design.SearchListItemSkeleton
import com.rcmiku.music.ui.design.SkeletonBlurInBox
import com.rcmiku.music.ui.design.SkeletonShimmerContainer
import com.rcmiku.music.ui.design.TopFogOverlay
import com.rcmiku.music.ui.design.blurInReveal
import com.rcmiku.music.ui.design.rememberBlurInEffects
import com.rcmiku.music.ui.design.rememberSkeletonBlurInProgress
import com.rcmiku.music.ui.icons.Search
import com.rcmiku.music.ui.navigation.AlbumNav
import com.rcmiku.music.ui.navigation.ArtistNav
import com.rcmiku.music.ui.navigation.ExpandingSearchEasing
import com.rcmiku.music.ui.navigation.PlaylistNav
import com.rcmiku.music.ui.navigation.RadioNav
import com.rcmiku.music.ui.navigation.SHARED_SEARCH_BAR_KEY
import com.rcmiku.music.ui.navigation.Screen
import com.rcmiku.music.ui.navigation.SearchBarBoundsTransform
import com.rcmiku.music.ui.navigation.shouldHandleSearchEscape
import com.rcmiku.music.ui.theme.JetMeloShapes
import com.rcmiku.music.viewModel.SearchViewModel
import com.rcmiku.ncmapi.api.search.SearchType
import com.rcmiku.ncmapi.model.Album
import com.rcmiku.ncmapi.model.Playlist
import com.rcmiku.ncmapi.model.SearchArtist
import com.rcmiku.ncmapi.model.SearchResources
import com.rcmiku.ncmapi.model.Song
import com.rcmiku.ncmapi.model.VoiceBaseInfo
import com.rcmiku.ncmapi.model.toAlbumList
import com.rcmiku.ncmapi.model.toPlaylist
import com.rcmiku.ncmapi.model.toSearchArtist
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    navController: NavHostController,
    searchViewModel: SearchViewModel = hiltViewModel(),
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedContentScope: AnimatedContentScope? = null,
    bottomContentPadding: Dp = 0.dp,
    initialQuery: String = "",
    autoSubmit: Boolean = false,
    fromHomeExpandingBar: Boolean = false
) {
    var initialQueryConsumed by rememberSaveable { mutableStateOf(false) }
    var cameFromAutoSubmit by rememberSaveable { mutableStateOf(false) }
    var searchValue by rememberSaveable { mutableStateOf("") }
    var textFieldValue by remember {
        mutableStateOf(TextFieldValue(text = searchValue, selection = TextRange(searchValue.length)))
    }
    var isEditing by rememberSaveable { mutableStateOf(!(autoSubmit && initialQuery.isNotBlank())) }
    var isInputFocused by remember { mutableStateOf(false) }

    val currentSubmittedKeyword by searchViewModel.searchValue.collectAsStateWithLifecycle()
    val searchType by searchViewModel.searchType.collectAsStateWithLifecycle()
    val searchResults = searchViewModel.searchResults.collectAsLazyPagingItems()
    val searchHistoryState by searchViewModel.searchHistory.collectAsStateWithLifecycle(initialValue = emptyList())
    val suggestions by searchViewModel.suggestions.collectAsStateWithLifecycle()
    val hotSearches by searchViewModel.hotSearches.collectAsStateWithLifecycle()
    val isHotLoading by searchViewModel.isHotLoading.collectAsStateWithLifecycle()

    val mediaController = LocalPlayerController.current.controller
    val playerState = LocalPlayerState.current
    val isPlaying = playerState?.isPlaying == true
    val currentMediaId = playerState?.currentMediaItem?.mediaId?.toLongOrNull()

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    val context = LocalContext.current
    val songIds by remember(context) {
        context.favoriteSongIdsDatastore.data.map { it.songIdsList.toSet() }
    }.collectAsStateWithLifecycle(emptySet())

    val songLabel = stringResource(R.string.song)
    val playlistLabel = stringResource(R.string.playlists)
    val voiceListLabel = stringResource(R.string.voice_list)
    val artistLabel = stringResource(R.string.artist)
    val albumLabel = stringResource(R.string.album)
    val tabList = remember(songLabel, playlistLabel, voiceListLabel, artistLabel, albumLabel) {
        listOf(
            SearchType.Song to songLabel,
            SearchType.Playlist to playlistLabel,
            SearchType.VoiceList to voiceListLabel,
            SearchType.Artist to artistLabel,
            SearchType.Album to albumLabel
        )
    }
    val selectedTabIndex = remember(searchType, tabList) {
        tabList.indexOfFirst { it.first == searchType }.coerceAtLeast(0)
    }

    var openBottomSheet by rememberSaveable { mutableStateOf(false) }
    var selectSong by remember { mutableStateOf<Song?>(null) }

    LaunchedEffect(openBottomSheet, selectSong) {
        if (openBottomSheet && selectSong == null) {
            openBottomSheet = false
        }
    }

    LaunchedEffect(Unit) {
        if (!initialQueryConsumed) {
            initialQueryConsumed = true
            if (initialQuery.isNotBlank()) {
                searchValue = initialQuery
                textFieldValue = TextFieldValue(
                    text = initialQuery,
                    selection = TextRange(initialQuery.length)
                )
                searchViewModel.onInputQueryChange(initialQuery)
                if (autoSubmit) {
                    cameFromAutoSubmit = true
                    isEditing = false
                    searchViewModel.updateSearchValue(initialQuery)
                }
            }
        }
        if (isEditing) {
            val focusDelay = if (fromHomeExpandingBar) 360L else 120L
            delay(focusDelay)
            runCatching {
                focusRequester.requestFocus()
                keyboardController?.show()
            }
        }
    }

    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val isReturningToHome = fromHomeExpandingBar &&
        currentBackStackEntry?.destination?.route == Screen.Home.route &&
        animatedContentScope?.transition?.targetState == EnterExitState.PostExit

    val entranceProgress = remember { Animatable(0f) }
    LaunchedEffect(isReturningToHome) {
        if (isReturningToHome) {
            entranceProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = 240,
                    easing = ExpandingSearchEasing
                )
            )
        } else {
            entranceProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = 340f
                )
            )
        }
    }

    val contentMode = resolveSearchContentMode(
        isEditing = isEditing,
        inputQuery = searchValue,
        submittedQuery = currentSubmittedKeyword
    )

    val setQueryText: (String) -> Unit = { query ->
        searchValue = query
        textFieldValue = TextFieldValue(text = query, selection = TextRange(query.length))
        searchViewModel.onInputQueryChange(query)
    }

    val submitQuery: (String) -> Unit = { rawQuery ->
        val normalized = rawQuery.trim()
        if (normalized.isNotBlank()) {
            setQueryText(normalized)
            isEditing = false
            cameFromAutoSubmit = false
            searchViewModel.updateSearchValue(normalized)
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    val clearToEditing: () -> Unit = {
        setQueryText("")
        searchViewModel.updateSearchValue("")
        cameFromAutoSubmit = false
        isEditing = true
    }

    val enterEditingMode: () -> Unit = {
        isEditing = true
        textFieldValue = textFieldValue.copy(selection = TextRange(textFieldValue.text.length))
        runCatching {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    BackHandler(enabled = !shouldPopOnBack(contentMode, cameFromAutoSubmit)) {
        keyboardController?.hide()
        focusManager.clearFocus()
        clearToEditing()
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val topAmbientBrush = remember(primaryColor) {
        Brush.verticalGradient(
            colors = listOf(primaryColor.copy(alpha = 0.06f), Color.Transparent)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(topAmbientBrush)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .semantics { isTraversalGroup = true }
        ) {
            SearchTopHeader(
                textFieldValue = textFieldValue,
                isEditing = isEditing,
                isInputFocused = isInputFocused,
                fromHomeExpandingBar = fromHomeExpandingBar,
                entranceProgress = entranceProgress.value,
                focusRequester = focusRequester,
                sharedTransitionScope = sharedTransitionScope,
                animatedContentScope = animatedContentScope,
                onEscapeBack = {
                    if (shouldPopOnBack(contentMode, cameFromAutoSubmit)) {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        navController.navigateUp()
                    } else {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        clearToEditing()
                    }
                },
                onValueChange = { updated ->
                    textFieldValue = updated
                    if (updated.text != searchValue) {
                        searchValue = updated.text
                        searchViewModel.onInputQueryChange(updated.text)
                    }
                    if (!isEditing) isEditing = true
                },
                onFocusChanged = { focused ->
                    isInputFocused = focused
                    if (focused && !isEditing) isEditing = true
                },
                onSearchSubmit = { submitQuery(searchValue) },
                onClearClick = {
                    clearToEditing()
                    runCatching {
                        focusRequester.requestFocus()
                        keyboardController?.show()
                    }
                },
                onCapsuleTapInResults = enterEditingMode
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .graphicsLayer {
                        val p = entranceProgress.value
                        translationY = 44.dp.toPx() * (1f - p)
                        val s = 0.96f + 0.04f * p
                        scaleX = s
                        scaleY = s
                        alpha = p.coerceIn(0f, 1f)
                    }
            ) {
                AnimatedContent(
                    targetState = contentMode,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        fadeIn(tween(200, easing = ExpandingSearchEasing)) togetherWith
                            fadeOut(tween(150, easing = ExpandingSearchEasing))
                    },
                    label = "search_content_mode"
                ) { mode ->
                    when (mode) {
                        SearchContentMode.DISCOVERY -> {
                            SearchDiscoveryContent(
                                searchHistory = searchHistoryState,
                                hotSearches = hotSearches,
                                isHotLoading = isHotLoading,
                                bottomContentPadding = bottomContentPadding,
                                onHistoryClick = submitQuery,
                                onHistoryDelete = { searchViewModel.deleteSearchQuery(it) },
                                onClearHistory = { searchViewModel.clearSearchHistory() },
                                onHotSearchClick = submitQuery,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        SearchContentMode.SUGGESTIONS -> {
                            SearchSuggestionsContent(
                                suggestions = suggestions,
                                query = searchValue,
                                bottomContentPadding = bottomContentPadding,
                                onSelectQuery = submitQuery,
                                onInsertQuery = { query ->
                                    setQueryText(query)
                                    enterEditingMode()
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        SearchContentMode.RESULTS -> {
                            SearchResultsContent(
                                tabList = tabList,
                                selectedTabIndex = selectedTabIndex,
                                searchType = searchType,
                                searchResults = searchResults,
                                isPlaying = isPlaying,
                                currentMediaId = currentMediaId,
                                favoriteSongIds = songIds,
                                bottomContentPadding = bottomContentPadding,
                                onSelectType = { searchViewModel.updateSearchType(it) },
                                onPlaySong = { mediaController?.addSong(it) },
                                onOpenSongMenu = { song ->
                                    selectSong = song
                                    openBottomSheet = true
                                },
                                onOpenPlaylist = { playlist ->
                                    navController.navigate(
                                        PlaylistNav(
                                            playlistId = playlist.id,
                                            limit = playlist.trackCount.takeIf { it > 0 } ?: 999,
                                            coverImgUrl = playlist.cover,
                                            title = playlist.name
                                        )
                                    )
                                },
                                onOpenVoice = { navController.navigate(RadioNav(radioId = it.id)) },
                                onOpenArtist = { navController.navigate(ArtistNav(artistId = it.id)) },
                                onOpenAlbum = { album ->
                                    navController.navigate(
                                        AlbumNav(
                                            albumId = album.id,
                                            coverImgUrl = album.picUrl,
                                            title = album.name
                                        )
                                    )
                                }
                            )
                        }
                    }
                }

                TopFogOverlay(
                    height = 16.dp,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }
    }

    SongMenuBottomSheet(
        navController = navController,
        song = selectSong,
        onDismiss = {
            openBottomSheet = false
            selectSong = null
        },
        openBottomSheet = openBottomSheet && selectSong != null
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SearchTopHeader(
    textFieldValue: TextFieldValue,
    isEditing: Boolean,
    isInputFocused: Boolean,
    fromHomeExpandingBar: Boolean,
    entranceProgress: Float,
    focusRequester: FocusRequester,
    sharedTransitionScope: SharedTransitionScope?,
    animatedContentScope: AnimatedContentScope?,
    onEscapeBack: () -> Unit,
    onValueChange: (TextFieldValue) -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    onSearchSubmit: () -> Unit,
    onClearClick: () -> Unit,
    onCapsuleTapInResults: () -> Unit
) {
    val borderColor by animateColorAsState(
        targetValue = if (isInputFocused) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.24f)
        },
        animationSpec = tween(durationMillis = 180),
        label = "search_capsule_border"
    )

    val capsuleSharedModifier =
        if (sharedTransitionScope != null && animatedContentScope != null && fromHomeExpandingBar) {
            with(sharedTransitionScope) {
                Modifier.sharedBounds(
                    rememberSharedContentState(SHARED_SEARCH_BAR_KEY),
                    animatedVisibilityScope = animatedContentScope,
                    enter = fadeIn(tween(durationMillis = 140, easing = ExpandingSearchEasing)),
                    exit = fadeOut(tween(durationMillis = 240, delayMillis = 60, easing = ExpandingSearchEasing)),
                    boundsTransform = SearchBarBoundsTransform,
                    zIndexInOverlay = 2f,
                    resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                    clipInOverlayDuringTransition = OverlayClip(JetMeloShapes.full)
                )
            }
        } else {
            Modifier
        }

    val inputReveal = if (fromHomeExpandingBar) {
        ((entranceProgress - 0.30f) / 0.70f).coerceIn(0f, 1f)
    } else {
        1f
    }
    val inputLookaheadModifier =
        if (sharedTransitionScope != null && fromHomeExpandingBar) {
            with(sharedTransitionScope) { Modifier.skipToLookaheadSize() }
        } else {
            Modifier
        }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(64.dp)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .then(capsuleSharedModifier)
                .fillMaxWidth()
                .height(48.dp)
                .clip(JetMeloShapes.full)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(width = 1.dp, color = borderColor, shape = JetMeloShapes.full)
                .clickable(
                    enabled = !isEditing,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onCapsuleTapInResults
                )
                .padding(start = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .then(inputLookaheadModifier)
                    .graphicsLayer { alpha = inputReveal },
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = textFieldValue,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { onFocusChanged(it.isFocused) }
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown &&
                                event.key == Key.Escape &&
                                shouldHandleSearchEscape(isComposing = textFieldValue.composition != null)
                            ) {
                                onEscapeBack()
                                true
                            } else {
                                false
                            }
                        },
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (textFieldValue.text.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_placeholder),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        }
                    }
                )
            }

            AnimatedVisibility(
                visible = textFieldValue.text.isNotEmpty(),
                enter = fadeIn(tween(150)) + scaleIn(tween(150)),
                exit = fadeOut(tween(120)) + scaleOut(tween(120))
            ) {
                IconButton(
                    onClick = onClearClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.clear),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultsContent(
    tabList: List<Pair<SearchType, String>>,
    selectedTabIndex: Int,
    searchType: SearchType,
    searchResults: LazyPagingItems<SearchResources>,
    isPlaying: Boolean,
    currentMediaId: Long?,
    favoriteSongIds: Set<Long>,
    bottomContentPadding: Dp,
    onSelectType: (SearchType) -> Unit,
    onPlaySong: (Song) -> Unit,
    onOpenSongMenu: (Song) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onOpenVoice: (VoiceBaseInfo) -> Unit,
    onOpenArtist: (SearchArtist) -> Unit,
    onOpenAlbum: (Album) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        SearchCategoryPillRow(
            tabs = tabList,
            selectedTabIndex = selectedTabIndex,
            onSelectType = onSelectType
        )

        val refreshState = searchResults.loadState.refresh
        SkeletonBlurInBox(
            isLoading = refreshState is LoadState.Loading && searchResults.itemCount == 0,
            key = searchType,
            modifier = Modifier.fillMaxSize(),
            skeleton = {
                SkeletonShimmerContainer(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize().padding(top = 4.dp)) {
                        repeat(8) { index ->
                            SearchResultSkeletonRow(
                                searchType = searchType,
                                rowIndex = index,
                                shimmerEnabled = false
                            )
                        }
                    }
                }
            }
        ) {
            if (refreshState is LoadState.Error && searchResults.itemCount == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = bottomContentPadding),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = stringResource(R.string.operation_failed),
                        actionText = stringResource(R.string.retry),
                        onActionClick = { searchResults.retry() }
                    )
                }
            } else if (refreshState is LoadState.NotLoading && searchResults.itemCount == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = bottomContentPadding),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = stringResource(R.string.search_empty_title),
                        description = stringResource(R.string.search_empty_subtitle),
                        icon = Search
                    )
                }
            } else {
                val baseRowModifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 2.dp)
                    .clip(JetMeloShapes.medium)
                val isAppendLoading = searchResults.loadState.append is LoadState.Loading
                var appendBatchStartIndex by remember(searchType) { mutableIntStateOf(0) }
                LaunchedEffect(searchType, refreshState, isAppendLoading, searchResults.itemCount) {
                    if (refreshState is LoadState.Loading && searchResults.itemCount == 0) {
                        appendBatchStartIndex = 0
                    } else if (isAppendLoading && searchResults.itemCount > 0) {
                        appendBatchStartIndex = searchResults.itemCount
                    }
                }
                val appendBlurInProgress = rememberSkeletonBlurInProgress(
                    isSkeletonVisible = isAppendLoading,
                    key = searchType to appendBatchStartIndex
                )
                val appendBlurEffects = rememberBlurInEffects(edgeTreatment = TileMode.Decal)
                fun rowModifierFor(index: Int): Modifier =
                    if (appendBatchStartIndex > 0 && index >= appendBatchStartIndex) {
                        baseRowModifier.blurInReveal(
                            progressProvider = { appendBlurInProgress.value },
                            blurEffects = appendBlurEffects
                        )
                    } else {
                        baseRowModifier
                    }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp + bottomContentPadding)
                ) {
                    when (searchType) {
                        SearchType.Song -> {
                            items(
                                count = searchResults.itemCount,
                                key = { index -> "${searchResults.peek(index)?.song?.id ?: "loading"}_$index" }
                            ) { index ->
                                searchResults[index]?.song?.let { song ->
                                    val isActive = currentMediaId == song.id
                                    SongListItem(
                                        isPlaying = isPlaying,
                                        isActive = isActive,
                                        showLikedIcon = song.id in favoriteSongIds,
                                        song = song,
                                        songIndex = index + 1,
                                        modifier = rowModifierFor(index)
                                            .background(
                                                if (isActive) {
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
                                                } else {
                                                    Color.Transparent
                                                }
                                            )
                                            .clickable { onPlaySong(song) },
                                        trailingContent = {
                                            IconButton(onClick = { onOpenSongMenu(song) }) {
                                                Icon(
                                                    imageVector = Icons.Default.MoreVert,
                                                    contentDescription = stringResource(R.string.more)
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        SearchType.Playlist -> {
                            items(
                                count = searchResults.itemCount,
                                key = { index -> "${searchResults.peek(index)?.toPlaylist()?.id ?: "loading"}_$index" }
                            ) { index ->
                                searchResults[index]?.toPlaylist()?.let { playlist ->
                                    PlaylistListItem(
                                        playlist = playlist,
                                        modifier = rowModifierFor(index).clickable { onOpenPlaylist(playlist) }
                                    )
                                }
                            }
                        }

                        SearchType.VoiceList -> {
                            items(
                                count = searchResults.itemCount,
                                key = { index -> "${searchResults.peek(index)?.baseInfo?.id ?: "loading"}_$index" }
                            ) { index ->
                                searchResults[index]?.baseInfo?.let { voice ->
                                    VoiceListItem(
                                        voice = voice,
                                        modifier = rowModifierFor(index).clickable { onOpenVoice(voice) }
                                    )
                                }
                            }
                        }

                        SearchType.Artist -> {
                            items(
                                count = searchResults.itemCount,
                                key = { index -> "${searchResults.peek(index)?.toSearchArtist()?.id ?: "loading"}_$index" }
                            ) { index ->
                                searchResults[index]?.toSearchArtist()?.let { artist ->
                                    ArtistListItem(
                                        artist = artist,
                                        modifier = rowModifierFor(index).clickable { onOpenArtist(artist) }
                                    )
                                }
                            }
                        }

                        SearchType.Album -> {
                            items(
                                count = searchResults.itemCount,
                                key = { index -> "${searchResults.peek(index)?.toAlbumList()?.id ?: "loading"}_$index" }
                            ) { index ->
                                searchResults[index]?.toAlbumList()?.let { album ->
                                    AlbumListItem(
                                        album = album,
                                        modifier = rowModifierFor(index).clickable { onOpenAlbum(album) }
                                    )
                                }
                            }
                        }
                    }

                    if (isAppendLoading) {
                        item(key = "append_loading") {
                            SearchResultSkeletonRow(
                                searchType = searchType,
                                rowIndex = searchResults.itemCount,
                                shimmerEnabled = true
                            )
                        }
                    } else if (searchResults.loadState.append is LoadState.Error) {
                        item(key = "append_error") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Button(
                                    onClick = { searchResults.retry() },
                                    shape = JetMeloShapes.full
                                ) {
                                    Text(text = stringResource(R.string.retry))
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
private fun SearchResultSkeletonRow(
    searchType: SearchType,
    rowIndex: Int,
    shimmerEnabled: Boolean
) {
    when (searchType) {
        SearchType.Song -> SearchListItemSkeleton(
            rowIndex = rowIndex,
            showSubtitle = true,
            showTrailingAction = true,
            shimmerEnabled = shimmerEnabled
        )
        SearchType.Artist -> SearchListItemSkeleton(
            rowIndex = rowIndex,
            thumbnailShape = CircleShape,
            showSubtitle = false,
            showTrailingAction = false,
            shimmerEnabled = shimmerEnabled
        )
        SearchType.Playlist,
        SearchType.VoiceList,
        SearchType.Album -> SearchListItemSkeleton(
            rowIndex = rowIndex,
            showSubtitle = true,
            showTrailingAction = false,
            shimmerEnabled = shimmerEnabled
        )
    }
}
