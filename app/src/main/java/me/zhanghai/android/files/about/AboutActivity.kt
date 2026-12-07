/*
 * Copyright (c) 2018 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.about

import me.zhanghai.android.files.app.ComposeHostActivity
import me.zhanghai.android.files.compose.navigation.AppRoute

class AboutActivity : ComposeHostActivity() {
    override val startRoute: String = AppRoute.About.route
}
