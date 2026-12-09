package com.rcmiku.music.ui.screen

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import com.kyant.capsule.ContinuousRoundedRectangle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import android.text.format.Formatter
import com.rcmiku.music.R
import com.rcmiku.music.cache.LyricDiskCache
import com.rcmiku.music.cache.SongCacheLimit
import com.rcmiku.music.cache.SongCacheManager
import com.rcmiku.music.constants.SettingItemCorner
import com.rcmiku.music.constants.SettingItemHeight
import com.rcmiku.music.constants.SettingItemSubCorner
import com.rcmiku.music.constants.accountVipTierKey
import com.rcmiku.music.constants.allowMixWithOtherAppsKey
import com.rcmiku.music.constants.audioQualityKey
import com.rcmiku.music.constants.autoSkipNextOnErrorKey
import com.rcmiku.music.constants.dynamicColorKey
import com.rcmiku.music.constants.ncmCookieKey
import com.rcmiku.music.constants.songCacheLimitKey
import com.rcmiku.music.constants.themeModeKey
import com.rcmiku.music.constants.use40DpIconKey
import com.rcmiku.music.constants.userIdKey
import com.rcmiku.music.data.favoriteSongIdsDatastore
import com.rcmiku.music.utils.clearDeviceId
import com.rcmiku.ncmapi.api.account.AccountApi
import com.rcmiku.ncmapi.model.AccountVipTier
import com.rcmiku.ncmapi.utils.CookieProvider
import android.webkit.CookieManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.rcmiku.music.ui.components.Dialog
import com.rcmiku.music.ui.components.SongQualityDialog
import com.rcmiku.music.ui.icons.AudioLines
import com.rcmiku.music.ui.icons.DarkMode

import com.rcmiku.music.ui.icons.GraphicEq
import com.rcmiku.music.ui.icons.Login
import com.rcmiku.music.ui.icons.Logout
import com.rcmiku.music.ui.icons.Palette
import com.rcmiku.music.ui.icons.PlayPause
import com.rcmiku.music.ui.icons.SkipNext
import com.rcmiku.music.ui.icons.UserRound
import com.rcmiku.music.ui.navigation.Screen
import com.rcmiku.music.ui.theme.LocalThemeTransitionController
import com.rcmiku.music.ui.theme.ThemeMode
import com.rcmiku.music.update.AppUpdateManager
import com.rcmiku.music.update.UpdateState
import com.rcmiku.music.utils.getItemShape
import com.rcmiku.music.utils.rememberEnumPreference
import com.rcmiku.music.utils.rememberPreference
import com.rcmiku.ncmapi.api.player.SongLevel

import androidx.annotation.OptIn as AndroidOptIn
import androidx.media3.common.util.UnstableApi

@AndroidOptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavHostController,
    bottomContentPadding: Dp = 0.dp
) {
    val uriHandler = LocalUriHandler.current
    val updateState by AppUpdateManager.state.collectAsStateWithLifecycle()

    var themeMode by rememberEnumPreference(themeModeKey, defaultValue = ThemeMode.SYSTEM)
    val themeTransitionController = LocalThemeTransitionController.current
    val displayedThemeMode = themeTransitionController?.currentThemeMode ?: themeMode
    var dynamicColor by rememberPreference(dynamicColorKey, true)
    var showThemeDialog by remember { mutableStateOf(false) }

    var use40DpIcon by rememberPreference(use40DpIconKey, false)
    var audioQuality by rememberEnumPreference(audioQualityKey, defaultValue = SongLevel.STANDARD)
    var accountVipTier by rememberEnumPreference(accountVipTierKey, defaultValue = AccountVipTier.NONE)
    var showQualityDialog by remember { mutableStateOf(false) }
    var autoSkipNextOnError by rememberPreference(autoSkipNextOnErrorKey, false)
    var allowMixWithOtherApps by rememberPreference(allowMixWithOtherAppsKey, false)
    var songCacheLimit by rememberEnumPreference(songCacheLimitKey, defaultValue = SongCacheLimit.GB_1)
    var showCacheLimitDialog by remember { mutableStateOf(false) }
    var showClearCacheDialog by remember { mutableStateOf(false) }
    var cachedBytes by remember { mutableLongStateOf(0L) }
    var logout by rememberSaveable { mutableStateOf(false) }
    var ncmCookie by rememberPreference(ncmCookieKey, "")
    var userId by rememberPreference(userIdKey, 0L)
    val coroutineScope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(songCacheLimit) {
        cachedBytes = withContext(Dispatchers.IO) {
            SongCacheManager.getUsedBytes(context)
        }
    }

    val isLoggedIn = remember(ncmCookie) {
        CookieProvider.hasValidSession(ncmCookie)
    }

    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn) {
            withContext(Dispatchers.IO) {
                AccountApi.accountInfo().getOrNull()?.let { info ->
                    accountVipTier = info.account.effectiveVipTier
                }
            }
        } else {
            accountVipTier = AccountVipTier.NONE
        }
    }

    val availableQualityLevels = remember(accountVipTier, isLoggedIn) {
        if (!isLoggedIn || accountVipTier == AccountVipTier.NONE) {
            setOf(SongLevel.STANDARD, SongLevel.HIGHER, SongLevel.EXHIGH)
        } else if (accountVipTier == AccountVipTier.VIP) {
            setOf(
                SongLevel.STANDARD,
                SongLevel.HIGHER,
                SongLevel.EXHIGH,
                SongLevel.LOSSLESS,
                SongLevel.HIRES
            )
        } else {
            SongLevel.entries.toSet()
        }
    }

    LaunchedEffect(availableQualityLevels, audioQuality) {
        if (audioQuality !in availableQualityLevels) {
            val fallback = when {
                SongLevel.HIRES in availableQualityLevels -> SongLevel.HIRES
                SongLevel.LOSSLESS in availableQualityLevels -> SongLevel.LOSSLESS
                SongLevel.EXHIGH in availableQualityLevels -> SongLevel.EXHIGH
                else -> SongLevel.STANDARD
            }
            audioQuality = fallback
        }
    }

    val appearanceSettingItems = buildList {
        add(
            SettingItemData(
                title = stringResource(R.string.theme_mode),
                subtitle = when (displayedThemeMode) {
                    ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                    ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                    ThemeMode.DARK -> stringResource(R.string.theme_dark)
                },
                imageVector = DarkMode,
                onClick = { showThemeDialog = true }
            )
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(
                SettingItemData(
                    title = stringResource(R.string.dynamic_color),
                    subtitle = stringResource(R.string.dynamic_color_subtitle),
                    imageVector = Palette,
                    trailingContent = {
                        Switch(
                            checked = dynamicColor,
                            onCheckedChange = { dynamicColor = it }
                        )
                        Spacer(Modifier.width(12.dp))
                    },
                    onClick = { dynamicColor = !dynamicColor }
                )
            )
        }
    }

    val baseSettingItems = listOf(
        SettingItemData(
            title = stringResource(if (isLoggedIn) R.string.logout else R.string.login),
            imageVector = if (isLoggedIn) Logout else Login,
            onClick = {
                if (isLoggedIn)
                    logout = true
                else
                    navController.navigate(Screen.Login.route)
            }
        ),
        SettingItemData(
            title = stringResource(R.string.command_button),
            subtitle = stringResource(R.string.command_button_subtitle),
            imageVector = PlayPause,
            trailingContent = {
                Switch(
                    checked = use40DpIcon,
                    onCheckedChange = {
                        use40DpIcon = it
                    }
                )
                Spacer(Modifier.width(12.dp))
            },
            onClick = {
                use40DpIcon = !use40DpIcon
            }
        ),
        SettingItemData(
            title = stringResource(R.string.audio_quality),
            subtitle = when (audioQuality) {
                SongLevel.STANDARD -> stringResource(R.string.standard)
                SongLevel.HIGHER -> stringResource(R.string.higer)
                SongLevel.EXHIGH -> stringResource(R.string.exhigh)
                SongLevel.LOSSLESS -> stringResource(R.string.lossless)
                SongLevel.HIRES -> stringResource(R.string.hi_res)
                SongLevel.SKY -> stringResource(R.string.sky)
            },
            imageVector = GraphicEq,
            onClick = {
                showQualityDialog = true
            }
        ),
        SettingItemData(
            title = stringResource(R.string.auto_skip),
            imageVector = SkipNext,
            trailingContent = {
                Switch(
                    checked = autoSkipNextOnError,
                    onCheckedChange = {
                        autoSkipNextOnError = it
                    }
                )
                Spacer(Modifier.width(12.dp))
            },
            onClick = {
                autoSkipNextOnError = !autoSkipNextOnError
            }
        ),
        SettingItemData(
            title = stringResource(R.string.allow_mix_with_other_apps),
            subtitle = stringResource(R.string.allow_mix_with_other_apps_subtitle),
            imageVector = AudioLines,
            trailingContent = {
                Switch(
                    checked = allowMixWithOtherApps,
                    onCheckedChange = {
                        allowMixWithOtherApps = it
                    }
                )
                Spacer(Modifier.width(12.dp))
            },
            onClick = {
                allowMixWithOtherApps = !allowMixWithOtherApps
            }
        ),
        SettingItemData(
            title = stringResource(R.string.song_cache_limit),
            subtitle = stringResource(
                R.string.song_cache_limit_subtitle,
                songCacheLimit.label,
                Formatter.formatShortFileSize(context, cachedBytes)
            ),
            imageVector = GraphicEq,
            onClick = { showCacheLimitDialog = true }
        ),
        SettingItemData(
            title = stringResource(R.string.clear_song_cache),
            subtitle = stringResource(
                R.string.clear_song_cache_subtitle,
                Formatter.formatShortFileSize(context, cachedBytes)
            ),
            imageVector = Icons.Outlined.Delete,
            onClick = { showClearCacheDialog = true }
        )
    )

    val appVersion = remember(context) { context.appVersionName() }
    val checkUpdateSubtitle = when (val state = updateState) {
        is UpdateState.Checking -> stringResource(R.string.checking_update)
        is UpdateState.UpToDate -> stringResource(R.string.already_latest_version)
        is UpdateState.Available -> stringResource(R.string.new_version_found, state.info.versionName)
        is UpdateState.Downloading -> stringResource(R.string.downloading_update)
        is UpdateState.ReadyToInstall -> stringResource(R.string.install_now)
        else -> stringResource(R.string.check_update_subtitle)
    }

    val settingsItems = listOf(
        SettingItemData(
            title = stringResource(R.string.version),
            subtitle = appVersion,
            imageVector = Icons.Outlined.Info,
        ),
        SettingItemData(
            title = stringResource(R.string.check_update),
            subtitle = checkUpdateSubtitle,
            imageVector = Icons.Outlined.Refresh,
            trailingContent = {
                if (updateState is UpdateState.Checking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                }
            },
            onClick = { AppUpdateManager.showDialogIfPending(context) }
        ),
        SettingItemData(
            title = stringResource(R.string.original_author),
            subtitle = "rcmiku",
            imageVector = UserRound,
            onClick = { uriHandler.openUri("https://github.com/rcmiku") }
        ),
        SettingItemData(
            title = stringResource(R.string.maintainer),
            subtitle = "sense733",
            imageVector = UserRound,
            onClick = { uriHandler.openUri("https://github.com/sense733") }
        ),
        SettingItemData(
            title = stringResource(R.string.source_code),
            imageVector = com.rcmiku.music.ui.icons.Code,
            onClick = { uriHandler.openUri("https://github.com/sense733/JetMelo-Next") }
        )
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = {
                        navController.navigateUp()
                    }) {
                        androidx.compose.material3.Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null
                        )
                    }
                },
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding(),
                bottom = bottomContentPadding
            )
        ) {
            item {
                Text(
                    stringResource(R.string.appearance_settings),
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.titleSmall
                )
            }

            itemsIndexed(appearanceSettingItems, key = { _, item -> item.title }) { index, item ->
                val shape = getItemShape(
                    prevItem = appearanceSettingItems.getOrNull(index - 1),
                    nextItem = appearanceSettingItems.getOrNull(index + 1),
                    corner = SettingItemCorner,
                    subCorner = SettingItemSubCorner,
                )

                SettingCard(
                    title = item.title,
                    description = item.subtitle,
                    shape = shape,
                    leadingContent = {
                        Image(
                            imageVector = item.imageVector,
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface)
                        )
                    },
                    trailingContent = item.trailingContent,
                    onClick = item.onClick,
                )
            }

            item {
                Text(
                    stringResource(R.string.basic_settings),
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.titleSmall
                )
            }

            itemsIndexed(baseSettingItems, key = { _, item -> item.title }) { index, item ->
                val shape = getItemShape(
                    prevItem = baseSettingItems.getOrNull(index - 1),
                    nextItem = baseSettingItems.getOrNull(index + 1),
                    corner = SettingItemCorner,
                    subCorner = SettingItemSubCorner,
                )

                SettingCard(
                    title = item.title,
                    description = item.subtitle,
                    shape = shape,
                    leadingContent = {
                        Image(
                            imageVector = item.imageVector,
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface)
                        )
                    },
                    trailingContent = item.trailingContent,
                    onClick = item.onClick,
                )
            }

            item {
                Text(
                    stringResource(R.string.about),
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.titleSmall
                )
            }

            itemsIndexed(settingsItems, key = { _, item -> item.title }) { index, item ->
                val shape = getItemShape(
                    prevItem = settingsItems.getOrNull(index - 1),
                    nextItem = settingsItems.getOrNull(index + 1),
                    corner = SettingItemCorner,
                    subCorner = SettingItemSubCorner,
                )

                SettingCard(
                    title = item.title,
                    description = item.subtitle,
                    shape = shape,
                    leadingContent = {
                        Image(
                            imageVector = item.imageVector,
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface)
                        )
                    },
                    trailingContent = item.trailingContent,
                    onClick = item.onClick,
                )
            }
        }
    }

    if (showThemeDialog) {
        ThemeSelectionDialog(
            currentMode = displayedThemeMode,
            onModeSelect = { selectedMode, originOnScreen ->
                showThemeDialog = false
                if (themeTransitionController != null) {
                    themeTransitionController.requestThemeChange(selectedMode, originOnScreen)
                } else {
                    themeMode = selectedMode
                }
            },
            onDismissRequest = { showThemeDialog = false }
        )
    }

    if (showQualityDialog) {
        SongQualityDialog(
            currentLevel = audioQuality,
            availableLevels = availableQualityLevels,
            onDismiss = { showQualityDialog = false },
            onQualitySelected = {
                audioQuality = it
                showQualityDialog = false
            }
        )
    }

    if (showCacheLimitDialog) {
        SongCacheLimitDialog(
            currentLimit = songCacheLimit,
            onLimitSelected = { limit ->
                songCacheLimit = limit
                showCacheLimitDialog = false
                coroutineScope.launch(Dispatchers.IO) {
                    SongCacheManager.updateLimit(context, limit)
                    val used = SongCacheManager.getUsedBytes(context)
                    withContext(Dispatchers.Main) {
                        cachedBytes = used
                    }
                }
            },
            onDismissRequest = { showCacheLimitDialog = false }
        )
    }

    if (showClearCacheDialog) {
        Dialog(
            onConfirmation = {
                showClearCacheDialog = false
                coroutineScope.launch(Dispatchers.IO) {
                    SongCacheManager.clearAll(context)
                    LyricDiskCache.clear()
                    val used = SongCacheManager.getUsedBytes(context)
                    withContext(Dispatchers.Main) {
                        cachedBytes = used
                    }
                }
            },
            onDismissRequest = { showClearCacheDialog = false },
            dialogTitle = stringResource(R.string.clear_song_cache),
            dialogText = stringResource(R.string.clear_song_cache_confirm)
        )
    }

    if (logout) {
        Dialog(
            onConfirmation = {
                ncmCookie = ""
                userId = 0L
                accountVipTier = AccountVipTier.NONE
                CookieProvider.clear()
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                clearDeviceId(context)
                coroutineScope.launch {
                    runCatching {
                        context.favoriteSongIdsDatastore.updateData {
                            it.toBuilder().clear().build()
                        }
                    }
                }
                logout = false
            },
            onDismissRequest = {
                logout = false
            },
            dialogTitle = stringResource(R.string.logout),
        )
    }
}

@Composable
fun ThemeSelectionDialog(
    currentMode: ThemeMode,
    onModeSelect: (ThemeMode, Offset?) -> Unit,
    onDismissRequest: () -> Unit
) {
    val modes = listOf(
        ThemeMode.SYSTEM to stringResource(R.string.theme_system),
        ThemeMode.LIGHT to stringResource(R.string.theme_light),
        ThemeMode.DARK to stringResource(R.string.theme_dark)
    )

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(R.string.theme_mode)) },
        text = {
            Column(modifier = Modifier.selectableGroup()) {
                modes.forEach { (mode, label) ->
                    val selected = currentMode == mode
                    var rowCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
                    var lastLocalTapOffset by remember { mutableStateOf<Offset?>(null) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { rowCoordinates = it }
                            .pointerInput(mode) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull() ?: continue
                                        if (change.pressed) {
                                            lastLocalTapOffset = change.position
                                        } else if (change.previousPressed && !change.pressed) {
                                            val pos = change.position
                                            val inBounds = pos.x in 0f..size.width.toFloat() &&
                                                pos.y in 0f..size.height.toFloat()
                                            lastLocalTapOffset = if (inBounds) pos else null
                                        }
                                    }
                                }
                            }
                            .selectable(
                                selected = selected,
                                onClick = {
                                    val coords = rowCoordinates?.takeIf { it.isAttached }
                                    val tapOffset = lastLocalTapOffset
                                    lastLocalTapOffset = null
                                    val screenOrigin = coords?.let {
                                        val localOrigin = tapOffset ?: Offset(
                                            it.size.width / 2f,
                                            it.size.height / 2f
                                        )
                                        it.localToScreen(localOrigin)
                                    }
                                    onModeSelect(mode, screenOrigin)
                                },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = null
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

@Composable
fun SongCacheLimitDialog(
    currentLimit: SongCacheLimit,
    onLimitSelected: (SongCacheLimit) -> Unit,
    onDismissRequest: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(R.string.song_cache_limit)) },
        text = {
            Column(modifier = Modifier.selectableGroup()) {
                SongCacheLimit.entries.forEach { limit ->
                    val selected = currentLimit == limit
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selected,
                                onClick = { onLimitSelected(limit) },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = null
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = limit.label,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SettingCard(
    modifier: Modifier = Modifier,
    title: String,
    description: String? = null,
    shape: Shape = ContinuousRoundedRectangle(SettingItemCorner),
    leadingContent: @Composable () -> Unit = {},
    trailingContent: @Composable () -> Unit = {},
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SettingItemHeight),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SettingItemHeight)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                leadingContent()
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    description?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            trailingContent()
        }
    }
}

data class SettingItemData(
    val title: String,
    val subtitle: String? = null,
    val imageVector: ImageVector,
    val trailingContent: @Composable () -> Unit = {},
    val onClick: () -> Unit = {},
)

private fun Context.appVersionName(): String = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0)).versionName
    } else {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0).versionName
    }
}.getOrNull().orEmpty()
