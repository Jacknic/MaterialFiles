/*
 * Copyright (c) 2018 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.filelist

import android.app.Dialog
import android.os.Bundle
import android.view.WindowManager
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDialogFragment
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import me.zhanghai.android.files.compose.components.createComposeDialogView

abstract class NameDialogFragment : AppCompatDialogFragment() {
    protected open val listener: Listener
        get() = requireParentFragment() as Listener

    private var nameText by mutableStateOf("")
    private var errorMessage by mutableStateOf<String?>(null)

    protected open val additionalContent: @Composable () -> Unit = {}

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        if (savedInstanceState == null) {
            initialName?.let { nameText = it }
        }
        val content = createComposeDialogView {
            Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                OutlinedTextField(
                    value = nameText,
                    onValueChange = {
                        nameText = it
                        errorMessage = null
                    },
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { message -> { Text(message) } },
                    modifier = Modifier.fillMaxWidth()
                )
                additionalContent()
            }
        }
        return MaterialAlertDialogBuilder(requireContext(), theme)
            .setTitle(titleRes)
            .setView(content)
            .setPositiveButton(android.R.string.ok, null)
            .setNegativeButton(android.R.string.cancel, null)
            .create()
            .apply {
                window!!.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE)
                setOnShowListener {
                    getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { onOk() }
                }
            }
    }

    @get:StringRes
    protected abstract val titleRes: Int

    protected open val initialName: String? = null

    protected open val name: String
        get() = nameText.trim()

    protected fun setError(@StringRes errorRes: Int) {
        errorMessage = getString(errorRes)
    }

    protected open fun isNameValid(name: String): Boolean {
        if (name == initialName) {
            dismiss()
            return false
        }
        return true
    }

    private fun onOk() {
        val name = name
        if (isNameValid(name)) {
            onOk(name)
            dismiss()
        }
    }

    protected abstract fun onOk(name: String)

    interface Listener
}
