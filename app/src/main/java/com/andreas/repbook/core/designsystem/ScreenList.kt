package com.andreas.repbook.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * The scrolling column every screen is built on: 16dp side padding, 10dp between items,
 * and room for the status bar at the top (the app draws edge-to-edge).
 *
 * Set [padStatusBar] to false when the first item draws its own colored area behind the
 * status bar, like the workout band.
 */
@Composable
fun ScreenList(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    padStatusBar: Boolean = true,
    bottomPadding: Int = 32,
    content: LazyListScope.() -> Unit,
) {
    val top = if (padStatusBar) WindowInsets.statusBars.asPaddingValues().calculateTopPadding() else 0.dp
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = state,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top, bottom = bottomPadding.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}
