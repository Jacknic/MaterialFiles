/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import me.zhanghai.android.files.compose.navigation.AppNavHost
import me.zhanghai.android.files.compose.theme.MaterialFilesTheme
import me.zhanghai.android.files.storage.AddStorageDialogActivity
import me.zhanghai.android.files.ui.LicensesDialogFragment
import me.zhanghai.android.files.util.createIntent
import me.zhanghai.android.files.util.createViewIntent
import me.zhanghai.android.files.util.startActivitySafe

abstract class ComposeHostActivity : AppActivity() {
    protected abstract val startRoute: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialFilesTheme {
                AppNavHost(
                    startDestination = startRoute,
                    onFinish = { finish() },
                    onOpenUrl = { uri: Uri -> startActivitySafe(uri.createViewIntent()) },
                    onShowLicenses = {
                        LicensesDialogFragment().show(supportFragmentManager, "licenses")
                    },
                    onAddStorage = {
                        startActivitySafe(AddStorageDialogActivity::class.createIntent())
                    }
                )
            }
        }
    }
}
