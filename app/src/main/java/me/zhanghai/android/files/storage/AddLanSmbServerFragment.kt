/*
 * Copyright (c) 2021 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.storage

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import me.zhanghai.android.files.R
import me.zhanghai.android.files.compose.components.ScreenScaffold
import me.zhanghai.android.files.compose.components.createComposeView
import me.zhanghai.android.files.util.Loading
import me.zhanghai.android.files.util.finish
import me.zhanghai.android.files.util.launchSafe
import me.zhanghai.android.files.util.viewModels

class AddLanSmbServerFragment : Fragment() {
    private val addSmbServerLauncher = registerForActivityResult(
        EditSmbServerActivity.Contract(), this::onAddSmbServerResult
    )

    private val viewModel by viewModels { { AddLanSmbServerViewModel() } }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = createComposeView {
        val stateful by viewModel.lanSmbServerListLiveData.observeAsState()
        val isLoading = stateful is Loading
        val servers = stateful?.value ?: emptyList()
        ScreenScaffold(
            title = stringResource(R.string.storage_add_lan_smb_server_title),
            onNavigateUp = { finish() },
            actions = {
                TextButton(onClick = { viewModel.reload() }, enabled = !isLoading) {
                    Text(stringResource(R.string.refresh))
                }
            }
        ) {
            LazyColumn {
                if (isLoading && servers.isEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = stringResource(R.string.storage_add_lan_smb_server_loading),
                                modifier = Modifier.padding(start = 16.dp)
                            )
                        }
                    }
                }
                items(servers, key = { it.host }) { server ->
                    LanSmbServerItem(
                        host = server.host,
                        address = server.address.hostAddress,
                        onClick = { addSmbServer(server) }
                    )
                    HorizontalDivider()
                }
                item {
                    Text(
                        text = stringResource(R.string.storage_add_lan_smb_server_add),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { addSmbServer(null) }
                            .padding(16.dp)
                    )
                }
            }
        }
    }

    private fun addSmbServer(server: LanSmbServer?) {
        addSmbServerLauncher.launchSafe(EditSmbServerFragment.Args(host = server?.host), this)
    }

    private fun onAddSmbServerResult(result: Boolean) {
        if (result) {
            finish()
        }
    }
}

@Composable
private fun LanSmbServerItem(
    host: String,
    address: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Text(host)
        if (address != null) {
            Text(address)
        }
    }
}
