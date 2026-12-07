/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.storage

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import me.zhanghai.android.files.R
import me.zhanghai.android.files.compose.components.ScreenScaffold
import me.zhanghai.android.files.compose.theme.MaterialFilesTheme
import me.zhanghai.android.files.settings.Settings
import me.zhanghai.android.files.util.valueCompat

@Composable
fun StorageListScreen(
    onNavigateUp: () -> Unit,
    onAddStorage: () -> Unit,
    onEditStorage: (Storage) -> Unit,
    onMoveStorage: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val storages by Settings.STORAGES.observeAsState(Settings.STORAGES.valueCompat)
    StorageListContent(
        storages = storages,
        onNavigateUp = onNavigateUp,
        onAddStorage = onAddStorage,
        onEditStorage = onEditStorage,
        onMoveStorage = onMoveStorage,
        modifier = modifier
    )
}

@Composable
private fun StorageListContent(
    storages: List<Storage>,
    onNavigateUp: () -> Unit,
    onAddStorage: () -> Unit,
    onEditStorage: (Storage) -> Unit,
    onMoveStorage: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    ScreenScaffold(
        title = stringResource(R.string.storage_list_title),
        onNavigateUp = onNavigateUp,
        modifier = modifier,
        floatingActionButton = {
            FloatingActionButton(onClick = onAddStorage) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = stringResource(R.string.storage_add_storage_title)
                )
            }
        }
    ) {
        if (storages.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.storage_list_empty),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            return@ScreenScaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 88.dp)
        ) {
            itemsIndexed(storages, key = { _, storage -> storage.id }) { index, storage ->
                StorageItem(
                    storage = storage,
                    onEdit = { onEditStorage(storage) },
                    onMove = { from, to -> onMoveStorage(from, to) },
                    index = index,
                    lastIndex = storages.lastIndex
                )
            }
        }
    }
}

@Composable
private fun StorageItem(
    storage: Storage,
    onEdit: () -> Unit,
    onMove: (Int, Int) -> Unit,
    index: Int,
    lastIndex: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var itemHeight by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .graphicsLayer {
                translationY = dragOffset
                shadowElevation = if (isDragging) 8f else 0f
            }
            .onSizeChanged { itemHeight = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(storage.id) {
                detectDragGestures(
                    onDragStart = { isDragging = true },
                    onDragEnd = {
                        val delta = (dragOffset / itemHeight).roundToInt()
                        if (delta != 0) {
                            onMove(index, (index + delta).coerceIn(0, lastIndex))
                        }
                        dragOffset = 0f
                        isDragging = false
                    },
                    onDragCancel = {
                        dragOffset = 0f
                        isDragging = false
                    }
                ) { change, dragAmount ->
                    change.consume()
                    dragOffset += dragAmount.y
                }
            }
            .clickable(onClick = onEdit)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(storage.iconRes),
            contentDescription = null,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = storage.getName(context),
                style = MaterialTheme.typography.bodyLarge,
                color = if (storage.isVisible) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = storage.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(12.dp))
        Image(
            painter = painterResource(R.drawable.drag_handle_icon_white_24dp),
            contentDescription = null,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Preview(showBackground = true)
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun StorageListScreenPreview() {
    MaterialFilesTheme {
        StorageListContent(
            storages = listOf(
                FileSystemRoot(null, true),
                PrimaryStorageVolume(null, true)
            ),
            onNavigateUp = {},
            onAddStorage = {},
            onEditStorage = {},
            onMoveStorage = { _, _ -> }
        )
    }
}
