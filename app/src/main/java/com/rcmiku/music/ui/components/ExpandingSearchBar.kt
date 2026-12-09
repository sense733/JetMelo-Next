package com.rcmiku.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.rcmiku.music.R
import com.rcmiku.music.ui.icons.Search
import com.rcmiku.music.ui.theme.JetMeloShapes

/**
 * Top-bar search trigger that hands off to SearchScreen via shared bounds.
 */
@Composable
fun ExpandingSearchTrigger(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerReveal: Float = 0f
) {
    val reveal = containerReveal.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(JetMeloShapes.full)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = reveal))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.24f * reveal),
                shape = JetMeloShapes.full
            )
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Search,
            contentDescription = stringResource(R.string.search),
            tint = LocalContentColor.current,
            modifier = Modifier.size(24.dp)
        )
    }
}
