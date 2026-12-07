/*
 * Copyright (c) 2019 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.fileproperties.permission

import android.app.Dialog
import android.os.Bundle
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDialogFragment
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java8.nio.file.Path
import kotlinx.parcelize.Parcelize
import me.zhanghai.android.files.R
import me.zhanghai.android.files.compose.components.createComposeDialogView
import me.zhanghai.android.files.file.FileItem
import me.zhanghai.android.files.provider.common.PosixFileAttributes
import me.zhanghai.android.files.provider.common.PosixPrincipal
import me.zhanghai.android.files.util.Failure
import me.zhanghai.android.files.util.Loading
import me.zhanghai.android.files.util.ParcelableArgs
import me.zhanghai.android.files.util.SelectionLiveData
import me.zhanghai.android.files.util.Success
import me.zhanghai.android.files.util.args
import me.zhanghai.android.files.util.valueCompat

abstract class SetPrincipalDialogFragment : AppCompatDialogFragment() {
    private val args by args<Args>()

    protected abstract val viewModel: SetPrincipalViewModel

    private var pendingScrollToId: Int? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val selectionLiveData = viewModel.selectionLiveData
        if (selectionLiveData.value == null) {
            val id = argsPrincipalId
            selectionLiveData.value = id
            pendingScrollToId = id
        }
        val isDirectory = args.file.attributes.isDirectory
        val content = createComposeDialogView {
            val filter by viewModel.filterLiveData.observeAsState(viewModel.filter)
            val stateful by viewModel.filteredPrincipalListLiveData.observeAsState(null)
            val selectedId by selectionLiveData.observeAsState(selectionLiveData.valueCompat)
            val listState = rememberLazyListState()
            LaunchedEffect(pendingScrollToId, stateful) {
                val id = pendingScrollToId ?: return@LaunchedEffect
                val index = (stateful as? Success)?.value?.indexOfFirst { it.id == id }
                if (index != null && index >= 0) {
                    listState.animateScrollToItem(index)
                    pendingScrollToId = null
                }
            }
            Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                OutlinedTextField(
                    value = filter,
                    onValueChange = { viewModel.filter = it },
                    label = { Text(stringResource(R.string.search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                when (stateful) {
                    is Loading -> CircularProgressIndicator(
                        modifier = Modifier.padding(16.dp)
                    )
                    is Failure -> Text(
                        text = (stateful as Failure).throwable.toString(),
                        color = androidx.compose.material3.MaterialTheme.colorScheme.error
                    )
                    is Success -> {
                        val principals = (stateful as Success).value
                        if (principals.isEmpty()) {
                            Text(stringResource(R.string.file_properties_permission_set_principal_system))
                        } else {
                            LazyColumn(state = listState) {
                                itemsIndexed(principals, key = { _, p -> p.id }) { _, principal ->
                                    PrincipalRow(
                                        principal = principal,
                                        iconRes = principalIconRes,
                                        selected = selectedId == principal.id,
                                        onSelect = { selectionLiveData.setValue(principal.id) }
                                    )
                                }
                            }
                        }
                    }
                    else -> Unit
                }
                if (isDirectory) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = recursive,
                            onCheckedChange = { recursive = it }
                        )
                        Text(stringResource(R.string.file_properties_permission_recursive))
                    }
                }
            }
        }
        return MaterialAlertDialogBuilder(requireContext(), theme)
            .setTitle(titleRes)
            .setView(content)
            .setPositiveButton(android.R.string.ok) { _, _ -> setPrincipal() }
            .setNegativeButton(android.R.string.cancel, null)
            .create()
    }

    private var recursive by mutableStateOf(false)

    @get:StringRes
    protected abstract val titleRes: Int

    @get:DrawableRes
    protected abstract val principalIconRes: Int

    private fun setPrincipal() {
        val id = viewModel.selectionLiveData.valueCompat
        val recursive = recursive
        if (!recursive) {
            if (id == argsPrincipalId) {
                return
            }
        }
        val principalListStateful = viewModel.principalListStateful
        if (principalListStateful !is Success) {
            return
        }
        val principal = principalListStateful.value.find { it.id == id } ?: return
        setPrincipal(args.file.path, principal, recursive)
    }

    private val argsPrincipalId: Int
        get() {
            val attributes = args.file.attributes as PosixFileAttributes
            return attributes.principal.id
        }

    protected abstract val PosixFileAttributes.principal: PosixPrincipal

    protected abstract fun setPrincipal(path: Path, principal: PrincipalItem, recursive: Boolean)

    @Parcelize
    class Args(val file: FileItem) : ParcelableArgs
}

@Composable
private fun PrincipalRow(
    principal: PrincipalItem,
    @DrawableRes iconRes: Int,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        val applicationInfo = principal.applicationInfos.firstOrNull()
        if (applicationInfo != null) {
            AsyncImage(
                model = applicationInfo,
                contentDescription = null,
                placeholder = painterResource(iconRes),
                error = painterResource(iconRes),
                modifier = Modifier.size(24.dp)
            )
        } else {
            androidx.compose.foundation.Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
        }
        Column(modifier = Modifier.padding(start = 12.dp)) {
            Text(
                if (principal.name != null) {
                    stringResource(
                        R.string.file_properties_permission_principal_format,
                        principal.name,
                        principal.id
                    )
                } else {
                    principal.id.toString()
                }
            )
            Text(
                principal.applicationLabels.firstOrNull()
                    ?: stringResource(R.string.file_properties_permission_set_principal_system)
            )
        }
    }
}
