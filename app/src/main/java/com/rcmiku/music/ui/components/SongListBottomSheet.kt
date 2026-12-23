package com.rcmiku.music.ui.components

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import com.kyant.capsule.ContinuousRoundedRectangle
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rcmiku.music.R
import com.rcmiku.music.constants.userIdKey
import com.rcmiku.music.di.RepositoryEntryPoint
import com.rcmiku.music.utils.rememberPreference
import com.rcmiku.ncmapi.api.account.AccountApi
import com.rcmiku.ncmapi.api.playlist.PlaylistApi
import com.rcmiku.ncmapi.model.Song
import dagger.hilt.android.EntryPointAccessors
import com.rcmiku.ncmapi.model.UserPlaylistV1Response
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongListBottomSheet(
    song: Song?,
    onDismiss: () -> Unit,
    openBottomSheet: Boolean,
) {
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    var playlistResponse by remember { mutableStateOf<UserPlaylistV1Response?>(null) }
    var loadFailed by remember { mutableStateOf(false) }
    var retryTrigger by remember { mutableIntStateOf(0) }
    var isSubmitting by remember { mutableStateOf(false) }
    val userId by rememberPreference(userIdKey, 0L)
    val selectedPlaylistId = remember { mutableStateOf<Long?>(null) }
    val selectedRemovePlaylistId = remember { mutableStateOf<Long?>(null) }
    var pendingRemoveName by remember { mutableStateOf<String?>(null) }
    var removeSong by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(song, openBottomSheet, userId, retryTrigger) {
        if (openBottomSheet && song != null && userId != 0L) {
            loadFailed = false
            AccountApi.userPlaylistV1(userId = userId, trackIds = listOf(song.id))
                .onSuccess {
                    playlistResponse = it
                    loadFailed = false
                }
                .onFailure {
                    loadFailed = true
                }
        } else if (!openBottomSheet) {
            playlistResponse = null
            loadFailed = false
            isSubmitting = false
            selectedPlaylistId.value = null
            selectedRemovePlaylistId.value = null
            pendingRemoveName = null
            removeSong = false
        }
    }

    if (openBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
        ) {
            Column {
                Text(
                    text = stringResource(R.string.add_to_songList),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )

                val playlist = playlistResponse?.playlist
                when {
                    userId == 0L -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.login_prompt),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    loadFailed -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.operation_failed),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = { retryTrigger++ }) {
                                Text(text = stringResource(R.string.retry))
                            }
                        }
                    }
                    playlistResponse == null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    playlist.isNullOrEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.no_brief),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(playlist, key = { index, item -> "${item.id}_$index" }) { _, item ->
                                val isSelected = selectedPlaylistId.value == item.id
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(ContinuousRoundedRectangle(12.dp))
                                        .clickable {
                                            if (item.containsTracks) {
                                                selectedRemovePlaylistId.value = item.id
                                                pendingRemoveName = item.name
                                                removeSong = true
                                            } else {
                                                selectedPlaylistId.value = if (isSelected) null else item.id
                                            }
                                        },
                                    shape = ContinuousRoundedRectangle(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected)
                                            MaterialTheme.colorScheme.primaryContainer
                                        else
                                            MaterialTheme.colorScheme.surfaceContainer
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        if (item.containsTracks) {
                                            Badge(
                                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                            ) {
                                                Text(stringResource(R.string.collected))
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Button(
                                        onClick = {
                                            selectedPlaylistId.value = null
                                            onDismiss()
                                        },
                                    ) {
                                        Text(text = stringResource(R.string.cancel))
                                    }

                                    Spacer(Modifier.width(12.dp))

                                    Button(
                                        onClick = {
                                            if (isSubmitting) return@Button
                                            val selectedId = selectedPlaylistId.value
                                            val songId = song?.id
                                            if (selectedId != null && songId != null) {
                                                isSubmitting = true
                                                scope.launch {
                                                    try {
                                                        PlaylistApi.playlistTracksManipulate(
                                                            op = "add",
                                                            pid = selectedId,
                                                            trackIds = listOf(songId)
                                                        ).onSuccess {
                                                            EntryPointAccessors.fromApplication(
                                                                context.applicationContext,
                                                                RepositoryEntryPoint::class.java
                                                            ).playlistRepository().invalidate(selectedId)
                                                            Toast.makeText(
                                                                context,
                                                                context.getText(R.string.add_success),
                                                                Toast.LENGTH_LONG
                                                            ).show()
                                                        }.onFailure {
                                                            Toast.makeText(
                                                                context,
                                                                context.getText(R.string.add_fail),
                                                                Toast.LENGTH_LONG
                                                            ).show()
                                                        }
                                                        onDismiss()
                                                    } finally {
                                                        isSubmitting = false
                                                    }
                                                }
                                            }
                                        },
                                        enabled = selectedPlaylistId.value != null && !isSubmitting,
                                    ) {
                                        Text(text = stringResource(R.string.confirm))
                                    }
                                }
                            }
                        }
                    }
                }

                if (removeSong) {
                    Dialog(
                        onConfirmation = {
                            removeSong = false
                            scope.launch {
                                val selectedId = selectedRemovePlaylistId.value
                                val songId = song?.id
                                if (selectedId != null && songId != null) {
                                    PlaylistApi.playlistTracksManipulate(
                                        op = "del",
                                        pid = selectedId,
                                        trackIds = listOf(songId)
                                    ).onSuccess {
                                        EntryPointAccessors.fromApplication(
                                            context.applicationContext,
                                            RepositoryEntryPoint::class.java
                                        ).playlistRepository().invalidate(selectedId)
                                        onDismiss()
                                    }.onFailure {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.operation_failed),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }
                        },
                        onDismissRequest = {
                            removeSong = false
                        },
                        dialogTitle = stringResource(R.string.remove_from_songList),
                        dialogText = pendingRemoveName,
                    )
                }
            }
        }
    }
}