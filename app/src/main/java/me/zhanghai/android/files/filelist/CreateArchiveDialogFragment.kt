/*
 * Copyright (c) 2019 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.filelist

import android.view.View
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import kotlinx.parcelize.Parcelize
import me.zhanghai.android.files.R
import me.zhanghai.android.files.settings.Settings
import me.zhanghai.android.files.util.ParcelableArgs
import me.zhanghai.android.files.util.args
import me.zhanghai.android.files.util.putArgs
import me.zhanghai.android.files.util.show
import me.zhanghai.android.files.util.takeIfNotEmpty
import me.zhanghai.android.files.util.valueCompat
import me.zhanghai.android.libarchive.Archive

class CreateArchiveDialogFragment : FileNameDialogFragment() {
    private val args by args<Args>()

    private var archiveType by mutableIntStateOf(
        Settings.CREATE_ARCHIVE_TYPE.valueCompat.takeIf(::isSupportedArchiveType)
            ?: R.id.zipRadio
    )
    private var password by mutableStateOf("")

    override val listener: Listener
        get() = super.listener as Listener

    @StringRes
    override val titleRes: Int = R.string.file_create_archive_title

    override val initialName: String?
        get() {
            val files = args.files
            if (files.size == 1) {
                return files.single().path.fileName.toString()
            }
            val parent = files.mapTo(mutableSetOf()) { it.path.parent }.singleOrNull()
            return parent?.takeIf { it.nameCount > 0 }?.fileName?.toString()
        }

    override val name: String
        get() = "${super.name}.$extension"

    private val extension: String
        get() = when (archiveType) {
            R.id.zipRadio -> "zip"
            R.id.tarXzRadio -> "tar.xz"
            R.id.sevenZRadio -> "7z"
            else -> throw AssertionError(archiveType)
        }

    private val isPasswordSupported: Boolean
        get() = archiveType == R.id.zipRadio

    override val additionalContent: @Composable () -> Unit = {
        val sevenZVisible = integerResource(R.integer.create_archive_type_seven_z_visibility) != View.GONE
        Row(modifier = Modifier.fillMaxWidth()) {
            ArchiveTypeButton(
                labelRes = R.string.file_create_archive_type_zip,
                selected = archiveType == R.id.zipRadio,
                onSelect = { selectType(R.id.zipRadio) },
                modifier = Modifier.weight(1f)
            )
            ArchiveTypeButton(
                labelRes = R.string.file_create_archive_type_tar_xz,
                selected = archiveType == R.id.tarXzRadio,
                onSelect = { selectType(R.id.tarXzRadio) },
                modifier = Modifier.weight(1f)
            )
            if (sevenZVisible) {
                ArchiveTypeButton(
                    labelRes = R.string.file_create_archive_type_7z,
                    selected = archiveType == R.id.sevenZRadio,
                    onSelect = { selectType(R.id.sevenZRadio) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (isPasswordSupported) {
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(stringResource(R.string.file_create_archive_password)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            )
        }
    }

    private fun selectType(type: Int) {
        archiveType = type
        Settings.CREATE_ARCHIVE_TYPE.putValue(type)
    }

    override fun onOk(name: String) {
        val (format, filter) = when (archiveType) {
            R.id.zipRadio -> Archive.FORMAT_ZIP to Archive.FILTER_NONE
            R.id.tarXzRadio -> Archive.FORMAT_TAR to Archive.FILTER_XZ
            R.id.sevenZRadio -> Archive.FORMAT_7ZIP to Archive.FILTER_NONE
            else -> throw AssertionError(archiveType)
        }
        listener.archive(
            args.files, name, format, filter,
            password.takeIfNotEmpty()?.takeIf { isPasswordSupported }
        )
    }

    companion object {
        fun show(files: FileItemSet, fragment: Fragment) {
            CreateArchiveDialogFragment().putArgs(Args(files)).show(fragment)
        }

        private fun isSupportedArchiveType(type: Int): Boolean =
            type == R.id.zipRadio || type == R.id.tarXzRadio || type == R.id.sevenZRadio
    }

    @Parcelize
    class Args(val files: FileItemSet) : ParcelableArgs

    interface Listener : FileNameDialogFragment.Listener {
        fun archive(files: FileItemSet, name: String, format: Int, filter: Int, password: String?)
    }
}

@Composable
private fun ArchiveTypeButton(
    @StringRes labelRes: Int,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Text(stringResource(labelRes))
    }
}
