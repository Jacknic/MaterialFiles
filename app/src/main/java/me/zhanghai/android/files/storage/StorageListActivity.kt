/*
 * Copyright (c) 2019 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.storage

import me.zhanghai.android.files.app.ComposeHostActivity
import me.zhanghai.android.files.compose.navigation.AppRoute

class StorageListActivity : ComposeHostActivity() {
    override val startRoute: String = AppRoute.StorageList.route
}
