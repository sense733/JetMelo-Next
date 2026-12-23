package com.rcmiku.music.ui.screen

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.paging.compose.collectAsLazyPagingItems
import com.rcmiku.music.R
import com.rcmiku.music.ui.components.AlbumListItem
import com.rcmiku.music.ui.components.ListThumbnailImage
import com.rcmiku.music.ui.components.pagedListItems
import com.rcmiku.music.ui.navigation.AlbumNav
import com.rcmiku.music.ui.theme.JetMeloShapes
import com.rcmiku.music.viewModel.AlbumSublistScreenViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun AlbumSublistScreen(
    navController: NavHostController,
    albumSublistScreenViewModel: AlbumSublistScreenViewModel = hiltViewModel(),
    sharedTransitionScope: SharedTransitionScope,
    animatedContentScope: AnimatedContentScope,
    bottomContentPadding: Dp = 0.dp
) {
    val albumSublist = albumSublistScreenViewModel.albumSublist.collectAsLazyPagingItems()

    Scaffold(topBar = {
        TopAppBar(
            title = {
                Text(
                    text = stringResource(R.string.my_album),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(onClick = {
                    navController.navigateUp()
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null
                    )
                }
            },
        )
    }) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding(),
                bottom = bottomContentPadding
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            pagedListItems(
                items = albumSublist,
                itemId = { it.id }
            ) { album ->
                AlbumListItem(
                    album = album,
                    thumbnailContent = {
                        ListThumbnailImage(url = album.picUrl)
                    },
                    modifier = Modifier
                        .clip(JetMeloShapes.medium)
                        .clickable(role = Role.Button) {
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
}