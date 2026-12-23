package com.rcmiku.music.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.rcmiku.music.LocalPlayerState
import com.rcmiku.music.R
import com.rcmiku.music.ui.icons.SongListAdd
import com.rcmiku.music.ui.icons.Timelapse
import com.rcmiku.music.ui.icons.Timer
import com.rcmiku.ncmapi.model.Song
import kotlin.time.DurationUnit
import kotlin.time.toDuration

@Composable
fun PlayerMenuBottomSheet(
    currentSong: Song? = null,
    openBottomSheet: Boolean,
    onDismiss: () -> Unit,
) {
    val playerState = LocalPlayerState.current
    val isSleepTimerSet = playerState?.isSleepTimerSet == true
    var activeDialog by rememberSaveable { mutableStateOf<String?>(null) }
    var openSongListBottomSheet by rememberSaveable { mutableStateOf(false) }

    val remainingTimeText by remember(playerState) {
        derivedStateOf {
            val seconds = playerState?.remainingTime ?: return@derivedStateOf null
            seconds.toDuration(DurationUnit.SECONDS).toComponents { hours, minutes, secs, _ ->
                if (hours > 0) {
                    "%02d:%02d:%02d".format(hours, minutes, secs)
                } else {
                    "%02d:%02d".format(minutes, secs)
                }
            }
        }
    }

    SongMenuSheetContainer(
        openBottomSheet = openBottomSheet,
        onDismiss = onDismiss,
        overlayContent = {
            when (activeDialog) {
                "TIME_PICKER" -> {
                    TimePickerDialog(
                        onDismiss = { activeDialog = null },
                        onTimeSet = {
                            playerState?.startTimer(it)
                            activeDialog = null
                        }
                    )
                }
                "CANCEL" -> {
                    Dialog(
                        onConfirmation = {
                            playerState?.cancelTimer()
                            activeDialog = null
                        },
                        onDismissRequest = { activeDialog = null },
                        dialogTitle = stringResource(R.string.sleep_timer_cancel),
                    )
                }
            }
        }
    ) {
        item {
            SongMenuActionRow(
                icon = if (isSleepTimerSet) Timelapse else Timer,
                label = stringResource(if (isSleepTimerSet) R.string.remaining_time else R.string.sleep_timer),
                position = MenuItemPosition.First,
                suffix = if (isSleepTimerSet) remainingTimeText else null,
                onClick = {
                    activeDialog = if (isSleepTimerSet) "CANCEL" else "TIME_PICKER"
                }
            )
        }

        item {
            SongMenuActionRow(
                icon = SongListAdd,
                label = stringResource(R.string.add_to_songList),
                onClick = {
                    openSongListBottomSheet = true
                    onDismiss()
                }
            )
        }

        item {
            SongShareMenuRow(songId = currentSong?.id)
        }
    }

    SongListBottomSheet(
        song = currentSong,
        onDismiss = { openSongListBottomSheet = false },
        openBottomSheet = openSongListBottomSheet
    )
}
