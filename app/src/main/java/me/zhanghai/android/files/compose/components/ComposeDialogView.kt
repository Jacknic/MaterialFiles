/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.compose.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import me.zhanghai.android.files.compose.theme.MaterialFilesTheme

fun Fragment.createComposeView(content: @Composable () -> Unit): ComposeView =
    ComposeView(requireContext()).apply {
        setViewTreeLifecycleOwner(this@createComposeView)
        setViewTreeSavedStateRegistryOwner(this@createComposeView)
        setViewTreeViewModelStoreOwner(this@createComposeView)
        setContent {
            MaterialFilesTheme {
                content()
            }
        }
    }

fun Fragment.createComposeDialogView(content: @Composable () -> Unit): ComposeView =
    createComposeView(content)
