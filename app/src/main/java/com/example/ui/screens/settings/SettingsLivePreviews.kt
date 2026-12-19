package com.example.ui.screens.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.domain.model.ReaderToolbarAction

fun iconForToolbarAction(action: ReaderToolbarAction, rounded: Boolean = true): ImageVector {
  return when (action) {
    ReaderToolbarAction.THUMBNAILS -> if (rounded) Icons.Rounded.ViewCarousel else Icons.Outlined.ViewCarousel
    ReaderToolbarAction.DIRECTION -> Icons.Rounded.SwapVert
    ReaderToolbarAction.LAYOUT -> Icons.Rounded.SwapHoriz
    ReaderToolbarAction.ZOOM -> if (rounded) Icons.Rounded.ZoomIn else Icons.Outlined.ZoomIn
    ReaderToolbarAction.BOOKMARK -> if (rounded) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder
    ReaderToolbarAction.SEARCH -> if (rounded) Icons.Rounded.Search else Icons.Outlined.Search
    ReaderToolbarAction.EDIT -> if (rounded) Icons.Rounded.Edit else Icons.Outlined.Edit
    ReaderToolbarAction.ROTATE -> if (rounded) Icons.Rounded.RotateRight else Icons.Outlined.RotateRight
    ReaderToolbarAction.FULLSCREEN -> Icons.Rounded.Fullscreen
    ReaderToolbarAction.PRINT -> if (rounded) Icons.Rounded.Print else Icons.Outlined.Print
    ReaderToolbarAction.SHARE -> if (rounded) Icons.Rounded.Share else Icons.Outlined.Share
  }
}
