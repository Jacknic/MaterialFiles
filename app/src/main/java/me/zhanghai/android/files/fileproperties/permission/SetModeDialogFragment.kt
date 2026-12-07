/*
 * Copyright (c) 2019 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.fileproperties.permission

import android.app.Dialog
import android.os.Bundle
import androidx.appcompat.app.AppCompatDialogFragment
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.parcelize.Parcelize
import me.zhanghai.android.files.R
import me.zhanghai.android.files.compat.ListFormatterCompat
import me.zhanghai.android.files.compose.components.createComposeDialogView
import me.zhanghai.android.files.file.FileItem
import me.zhanghai.android.files.filejob.FileJobService
import me.zhanghai.android.files.provider.common.PosixFileAttributes
import me.zhanghai.android.files.provider.common.PosixFileModeBit
import me.zhanghai.android.files.util.ParcelableArgs
import me.zhanghai.android.files.util.args
import me.zhanghai.android.files.util.putArgs
import me.zhanghai.android.files.util.show
import me.zhanghai.android.files.util.viewModels

class SetModeDialogFragment : AppCompatDialogFragment() {
    private val args by args<Args>()

    private val viewModel by viewModels { { SetModeViewModel(argsMode) } }

    private var recursive by mutableStateOf(false)
    private var uppercaseX by mutableStateOf(true)

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val isDirectory = args.file.attributes.isDirectory
        val content = createComposeDialogView {
            val normalModeBitNames = stringArrayResource(
                if (isDirectory) {
                    R.array.file_properties_permission_set_mode_normal_mode_bits_directory
                } else {
                    R.array.file_properties_permission_set_mode_normal_mode_bits_file
                }
            )
            val specialModeBitNames =
                stringArrayResource(R.array.file_properties_permission_set_mode_special_mode_bits)
            val mode by viewModel.modeLiveData.observeAsState(viewModel.mode)
            Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                ModeDropdown(
                    label = stringResource(R.string.file_properties_permission_owner),
                    modeBits = OWNER_MODE_BITS,
                    names = normalModeBitNames,
                    mode = mode,
                    onToggle = { viewModel.toggleModeBit(it) }
                )
                ModeDropdown(
                    label = stringResource(R.string.file_properties_permission_group),
                    modeBits = GROUP_MODE_BITS,
                    names = normalModeBitNames,
                    mode = mode,
                    onToggle = { viewModel.toggleModeBit(it) }
                )
                ModeDropdown(
                    label = stringResource(R.string.file_properties_permission_set_mode_others),
                    modeBits = OTHERS_MODE_BITS,
                    names = normalModeBitNames,
                    mode = mode,
                    onToggle = { viewModel.toggleModeBit(it) }
                )
                ModeDropdown(
                    label = stringResource(R.string.file_properties_permission_set_mode_special),
                    modeBits = SPECIAL_MODE_BITS,
                    names = specialModeBitNames,
                    mode = mode,
                    onToggle = { viewModel.toggleModeBit(it) }
                )
                if (isDirectory) {
                    CheckboxRow(
                        label = stringResource(R.string.file_properties_permission_recursive),
                        checked = recursive,
                        onCheckedChange = { recursive = it }
                    )
                    CheckboxRow(
                        label = stringResource(
                            R.string.file_properties_permission_set_mode_uppercase_x
                        ),
                        checked = uppercaseX,
                        enabled = recursive,
                        onCheckedChange = { uppercaseX = it }
                    )
                }
            }
        }
        return MaterialAlertDialogBuilder(requireContext(), theme)
            .setTitle(R.string.file_properties_permission_set_mode_title)
            .setView(content)
            .setPositiveButton(android.R.string.ok) { _, _ -> setMode() }
            .setNegativeButton(android.R.string.cancel, null)
            .create()
    }

    private fun setMode() {
        val mode = viewModel.mode
        if (!recursive && mode == argsMode) {
            return
        }
        FileJobService.setMode(args.file.path, mode, recursive, uppercaseX, requireContext())
    }

    private val argsMode: Set<PosixFileModeBit>
        get() {
            val attributes = args.file.attributes as PosixFileAttributes
            return attributes.mode()!!
        }

    companion object {
        private val OWNER_MODE_BITS = listOf(
            PosixFileModeBit.OWNER_READ,
            PosixFileModeBit.OWNER_WRITE,
            PosixFileModeBit.OWNER_EXECUTE
        )
        private val GROUP_MODE_BITS = listOf(
            PosixFileModeBit.GROUP_READ,
            PosixFileModeBit.GROUP_WRITE,
            PosixFileModeBit.GROUP_EXECUTE
        )
        private val OTHERS_MODE_BITS = listOf(
            PosixFileModeBit.OTHERS_READ,
            PosixFileModeBit.OTHERS_WRITE,
            PosixFileModeBit.OTHERS_EXECUTE
        )
        private val SPECIAL_MODE_BITS = listOf(
            PosixFileModeBit.SET_USER_ID,
            PosixFileModeBit.SET_GROUP_ID,
            PosixFileModeBit.STICKY
        )

        fun show(file: FileItem, fragment: Fragment) {
            SetModeDialogFragment().putArgs(Args(file)).show(fragment)
        }
    }

    @Parcelize
    class Args(val file: FileItem) : ParcelableArgs
}

@Composable
private fun CheckboxRow(
    label: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
        Text(label)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModeDropdown(
    label: String,
    modeBits: List<PosixFileModeBit>,
    names: Array<String>,
    mode: Set<PosixFileModeBit>,
    onToggle: (PosixFileModeBit) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val checkedNames = modeBits.indices
        .filter { modeBits[it] in mode }
        .mapNotNull { names.getOrNull(it) }
    val summary = if (checkedNames.isEmpty()) {
        stringResource(R.string.none)
    } else {
        ListFormatterCompat.format(checkedNames)
    }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = summary,
            onValueChange = {},
            label = { Text(label) },
            readOnly = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            modeBits.forEachIndexed { index, bit ->
                DropdownMenuItem(
                    text = {
                        androidx.compose.foundation.layout.Row(
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Checkbox(checked = bit in mode, onCheckedChange = null)
                            Text(names.getOrNull(index).orEmpty())
                        }
                    },
                    onClick = { onToggle(bit) }
                )
            }
        }
    }
}
