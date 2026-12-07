/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.compose.navigation

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import me.zhanghai.android.files.about.AboutScreen
import me.zhanghai.android.files.storage.StorageListScreen
import me.zhanghai.android.files.storage.Storages
import me.zhanghai.android.files.util.startActivitySafe

sealed interface AppRoute {
    val route: String

    data object About : AppRoute {
        override val route = "about"
    }

    data object StorageList : AppRoute {
        override val route = "storage_list"
    }
}

@Composable
fun AppNavHost(
    startDestination: String,
    onFinish: () -> Unit,
    onOpenUrl: (Uri) -> Unit,
    onShowLicenses: () -> Unit,
    onAddStorage: () -> Unit,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val context: Context = LocalContext.current
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(AppRoute.About.route) {
            AboutScreen(
                onNavigateUp = { navigateUpOrFinish(navController, onFinish) },
                onOpenUrl = onOpenUrl,
                onShowLicenses = onShowLicenses
            )
        }
        composable(AppRoute.StorageList.route) {
            StorageListScreen(
                onNavigateUp = { navigateUpOrFinish(navController, onFinish) },
                onAddStorage = onAddStorage,
                onEditStorage = { storage -> context.startActivitySafe(storage.createEditIntent()) },
                onMoveStorage = { from, to -> Storages.move(from, to) }
            )
        }
    }
}

private fun navigateUpOrFinish(navController: NavHostController, onFinish: () -> Unit) {
    if (!navController.navigateUp()) {
        onFinish()
    }
}
