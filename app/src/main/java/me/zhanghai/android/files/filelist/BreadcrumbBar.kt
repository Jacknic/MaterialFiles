/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.filelist

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java8.nio.file.Path
import me.zhanghai.android.files.R
import me.zhanghai.android.files.compose.theme.MaterialFilesTheme

fun ComposeView.setBreadcrumbData(data: BreadcrumbData, listener: BreadcrumbListener) {
    setContent {
        MaterialFilesTheme {
            BreadcrumbBar(data = data, listener = listener)
        }
    }
}

interface BreadcrumbListener {
    fun navigateTo(path: Path)
    fun copyPath(path: Path)
    fun openInNewTask(path: Path)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BreadcrumbBar(
    data: BreadcrumbData,
    listener: BreadcrumbListener,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    Row(
        modifier = modifier
            .height(dimensionResource(R.dimen.tab_layout_height))
            .horizontalScroll(scrollState),
        verticalAlignment = Alignment.CenterVertically
    ) {
        data.paths.forEachIndexed { index, path ->
            var expanded by remember { mutableStateOf(false) }
            Box {
                Row(
                    modifier = Modifier
                        .combinedClickable(
                            onClick = {
                                if (data.selectedIndex == index) {
                                    listener.navigateTo(path)
                                } else {
                                    listener.navigateTo(path)
                                }
                            },
                            onLongClick = { expanded = true }
                        )
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = data.nameProducers[index](context),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (index == data.selectedIndex) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    if (index != data.paths.lastIndex) {
                        Text(
                            text = "/",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.file_list_breadcrumb_action_copy_path)) },
                        onClick = {
                            listener.copyPath(path)
                            expanded = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.file_list_breadcrumb_action_open_in_new_task)) },
                        onClick = {
                            listener.openInNewTask(path)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
