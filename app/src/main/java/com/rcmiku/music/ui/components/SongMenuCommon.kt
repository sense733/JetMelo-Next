package com.rcmiku.music.ui.components

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kyant.capsule.ContinuousRoundedRectangle
import com.rcmiku.music.R
import kotlinx.coroutines.CancellationException

internal enum class MenuItemPosition {
    First,
    Middle,
    Last,
}

private fun MenuItemPosition.toCardShape(): Shape = when (this) {
    MenuItemPosition.First -> ContinuousRoundedRectangle(
        topStart = 16.dp,
        topEnd = 16.dp,
        bottomStart = 8.dp,
        bottomEnd = 8.dp
    )
    MenuItemPosition.Middle -> ContinuousRoundedRectangle(8.dp)
    MenuItemPosition.Last -> ContinuousRoundedRectangle(
        topStart = 8.dp,
        topEnd = 8.dp,
        bottomStart = 16.dp,
        bottomEnd = 16.dp
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SongMenuSheetContainer(
    openBottomSheet: Boolean,
    onDismiss: () -> Unit,
    overlayContent: @Composable () -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val bottomSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(openBottomSheet) {
        try {
            if (openBottomSheet) {
                if (!bottomSheetState.isVisible) {
                    bottomSheetState.show()
                }
            } else {
                if (bottomSheetState.isVisible) {
                    bottomSheetState.hide()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
        }
    }

    if (openBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = bottomSheetState,
        ) {
            LazyColumn(
                Modifier.padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                content()
                item {
                    Spacer(Modifier.height(12.dp))
                }
            }
            overlayContent()
        }
    }
}

@Composable
internal fun SongMenuActionRow(
    icon: ImageVector,
    label: String,
    position: MenuItemPosition = MenuItemPosition.Middle,
    suffix: String? = null,
    onClick: () -> Unit,
) {
    Card(
        shape = position.toCardShape(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clickable(role = Role.Button, onClick = onClick),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium
            )
            if (suffix != null) {
                Text(
                    text = " $suffix",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
internal fun SongShareMenuRow(
    songId: Long?,
    position: MenuItemPosition = MenuItemPosition.Last,
) {
    val context = LocalContext.current
    SongMenuActionRow(
        icon = Icons.Outlined.Share,
        label = stringResource(R.string.share),
        position = position,
        onClick = {
            songId?.let {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "https://music.163.com/#/song?id=${it}"
                    )
                }
                context.startActivity(
                    Intent.createChooser(
                        shareIntent,
                        context.getString(R.string.share_link)
                    )
                )
            }
        }
    )
}
