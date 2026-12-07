/*
 * Copyright (c) 2019 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.ftpserver

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.Fragment
import androidx.fragment.compose.AndroidFragment
import me.zhanghai.android.files.R
import me.zhanghai.android.files.compose.components.ScreenScaffold
import me.zhanghai.android.files.compose.components.createComposeView
import me.zhanghai.android.files.util.finish

class FtpServerFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = createComposeView {
        ScreenScaffold(
            title = stringResource(R.string.ftp_server_title),
            onNavigateUp = { finish() }
        ) {
            AndroidFragment(
                clazz = FtpServerPreferenceFragment::class.java,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
