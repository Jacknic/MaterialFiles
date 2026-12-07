/*
 * Copyright (c) 2018 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.fileproperties

import android.app.Dialog
import android.os.Bundle
import android.view.WindowManager
import androidx.appcompat.app.AppCompatDialogFragment
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.fragment.app.Fragment
import androidx.fragment.compose.AndroidFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import kotlinx.parcelize.Parcelize
import me.zhanghai.android.files.R
import me.zhanghai.android.files.compose.components.createComposeDialogView
import me.zhanghai.android.files.file.FileItem
import me.zhanghai.android.files.filelist.name
import me.zhanghai.android.files.fileproperties.apk.FilePropertiesApkTabFragment
import me.zhanghai.android.files.fileproperties.audio.FilePropertiesAudioTabFragment
import me.zhanghai.android.files.fileproperties.basic.FilePropertiesBasicTabFragment
import me.zhanghai.android.files.fileproperties.checksum.FilePropertiesChecksumTabFragment
import me.zhanghai.android.files.fileproperties.image.FilePropertiesImageTabFragment
import me.zhanghai.android.files.fileproperties.permission.FilePropertiesPermissionTabFragment
import me.zhanghai.android.files.fileproperties.video.FilePropertiesVideoTabFragment
import me.zhanghai.android.files.util.ParcelableArgs
import me.zhanghai.android.files.util.args
import me.zhanghai.android.files.util.putArgs
import me.zhanghai.android.files.util.show
import me.zhanghai.android.files.util.viewModels
import kotlin.reflect.KClass

class FilePropertiesDialogFragment : AppCompatDialogFragment() {
    private val args by args<Args>()

    private val viewModel by viewModels { { FilePropertiesFileViewModel(args.file) } }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        viewModel.fileLiveData
        val tabs = buildTabs()
        val content = createComposeDialogView {
            FilePropertiesTabs(tabs)
        }
        return MaterialAlertDialogBuilder(requireContext(), theme)
            .setTitle(getString(R.string.file_properties_title_format, args.file.name))
            .setView(content)
            .setPositiveButton(android.R.string.ok, null)
            .create()
            .apply {
                setOnShowListener {
                    window!!.clearFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM)
                }
            }
    }

    private fun buildTabs(): List<TabSpec> = buildList {
        add(TabSpec(getString(R.string.file_properties_basic), FilePropertiesBasicTabFragment::class, null))
        if (FilePropertiesPermissionTabFragment.isAvailable(args.file)) {
            add(
                TabSpec(
                    getString(R.string.file_properties_permission),
                    FilePropertiesPermissionTabFragment::class,
                    null
                )
            )
        }
        if (FilePropertiesImageTabFragment.isAvailable(args.file)) {
            add(
                TabSpec(
                    getString(R.string.file_properties_image),
                    FilePropertiesImageTabFragment::class,
                    Bundle().putArgs(
                        FilePropertiesImageTabFragment.Args(args.file.path, args.file.mimeType)
                    )
                )
            )
        }
        if (FilePropertiesAudioTabFragment.isAvailable(args.file)) {
            add(
                TabSpec(
                    getString(R.string.file_properties_audio),
                    FilePropertiesAudioTabFragment::class,
                    Bundle().putArgs(FilePropertiesAudioTabFragment.Args(args.file.path))
                )
            )
        }
        if (FilePropertiesVideoTabFragment.isAvailable(args.file)) {
            add(
                TabSpec(
                    getString(R.string.file_properties_video),
                    FilePropertiesVideoTabFragment::class,
                    Bundle().putArgs(FilePropertiesVideoTabFragment.Args(args.file.path))
                )
            )
        }
        if (FilePropertiesApkTabFragment.isAvailable(args.file)) {
            add(
                TabSpec(
                    getString(R.string.file_properties_apk),
                    FilePropertiesApkTabFragment::class,
                    Bundle().putArgs(FilePropertiesApkTabFragment.Args(args.file.path))
                )
            )
        }
        if (FilePropertiesChecksumTabFragment.isAvailable(args.file)) {
            add(
                TabSpec(
                    getString(R.string.file_properties_checksum),
                    FilePropertiesChecksumTabFragment::class,
                    Bundle().putArgs(FilePropertiesChecksumTabFragment.Args(args.file.path))
                )
            )
        }
    }

    companion object {
        fun show(file: FileItem, fragment: Fragment) {
            FilePropertiesDialogFragment().putArgs(Args(file)).show(fragment)
        }
    }

    @Parcelize
    class Args(val file: FileItem) : ParcelableArgs

    internal data class TabSpec(
        val label: String,
        val fragmentClass: KClass<out Fragment>,
        val arguments: Bundle?
    )
}

@OptIn(ExperimentalFoundationApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun FilePropertiesTabs(tabs: List<FilePropertiesDialogFragment.TabSpec>) {
    val pagerState = rememberPagerState { tabs.size }
    val coroutineScope = rememberCoroutineScope()
    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(
            selectedTabIndex = pagerState.currentPage,
            modifier = Modifier.fillMaxWidth()
        ) {
            tabs.forEachIndexed { index, tab ->
                Tab(
                    selected = pagerState.currentPage == index,
                    onClick = {
                        coroutineScope.launch { pagerState.animateScrollToPage(index) }
                    },
                    text = { Text(tab.label) }
                )
            }
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { page ->
            val tab = tabs[page]
            AndroidFragment(
                clazz = tab.fragmentClass.java,
                arguments = tab.arguments ?: Bundle(),
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
