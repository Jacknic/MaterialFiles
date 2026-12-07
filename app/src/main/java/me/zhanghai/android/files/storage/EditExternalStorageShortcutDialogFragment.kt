/*
 * Copyright (c) 2023 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.storage

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.WindowManager
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDialogFragment
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.parcelize.Parcelize
import me.zhanghai.android.files.R
import me.zhanghai.android.files.compat.DocumentsContractCompat
import me.zhanghai.android.files.compose.components.createComposeDialogView
import me.zhanghai.android.files.file.ExternalStorageUri
import me.zhanghai.android.files.file.displayName
import me.zhanghai.android.files.util.ParcelableArgs
import me.zhanghai.android.files.util.args
import me.zhanghai.android.files.util.finish
import me.zhanghai.android.files.util.takeIfNotEmpty

class EditExternalStorageShortcutDialogFragment : AppCompatDialogFragment() {
    private val args by args<Args>()

    private var name by mutableStateOf("")
    private var rootId by mutableStateOf("")
    private var path by mutableStateOf("")
    private var rootIdError by mutableStateOf<String?>(null)

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        if (savedInstanceState == null) {
            val externalStorageShortcut = args.externalStorageShortcut
            name = externalStorageShortcut.getName(requireContext())
            rootId = externalStorageShortcut.uri.rootId
            path = externalStorageShortcut.uri.path
        }
        val content = createComposeDialogView {
            Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.storage_edit_document_tree_name)) },
                    placeholder = { Text(namePlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rootId,
                    onValueChange = {
                        rootId = it
                        rootIdError = null
                    },
                    label = {
                        Text(
                            stringResource(
                                R.string.storage_edit_external_storage_shortcut_root_id
                            )
                        )
                    },
                    isError = rootIdError != null,
                    supportingText = rootIdError?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = path,
                    onValueChange = { path = it },
                    label = {
                        Text(stringResource(R.string.storage_edit_external_storage_shortcut_path))
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        return MaterialAlertDialogBuilder(requireContext(), theme)
            .setTitle(R.string.storage_edit_external_storage_shortcut_title)
            .setView(content)
            .setPositiveButton(android.R.string.ok, null)
            .setNegativeButton(android.R.string.cancel) { dialog, _ -> dialog.cancel() }
            .setNeutralButton(R.string.remove) { _, _ -> remove() }
            .create()
            .apply {
                window!!.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE)
                setOnShowListener {
                    getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { save() }
                }
            }
    }

    private val namePlaceholder: String
        get() = ExternalStorageUri(
            rootId.takeIfNotEmpty()
                ?: DocumentsContractCompat.EXTERNAL_STORAGE_PRIMARY_EMULATED_ROOT_ID,
            path.dropWhile { it == '/' }
        ).displayName

    private fun save() {
        val rootId = rootId.takeIfNotEmpty()
        if (rootId == null) {
            rootIdError = getString(
                R.string.storage_edit_external_storage_shortcut_root_id_error_empty
            )
            return
        }
        val customName = name.takeIf { it.isNotEmpty() && it != namePlaceholder }
        val uri = ExternalStorageUri(rootId, path.dropWhile { it == '/' })
        Storages.replace(ExternalStorageShortcut(args.externalStorageShortcut.id, customName, uri))
        finish()
    }

    private fun remove() {
        Storages.remove(args.externalStorageShortcut)
        finish()
    }

    override fun onCancel(dialog: DialogInterface) {
        super.onCancel(dialog)

        finish()
    }

    @Parcelize
    class Args(val externalStorageShortcut: ExternalStorageShortcut) : ParcelableArgs
}
