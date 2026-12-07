/*
 * Copyright (c) 2024 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.storage

import android.app.Activity
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kotlinx.parcelize.Parcelize
import me.zhanghai.android.files.R
import me.zhanghai.android.files.compose.components.ScreenScaffold
import me.zhanghai.android.files.compose.components.createComposeView
import me.zhanghai.android.files.provider.webdav.client.AccessTokenAuthentication
import me.zhanghai.android.files.provider.webdav.client.Authentication
import me.zhanghai.android.files.provider.webdav.client.Authority
import me.zhanghai.android.files.provider.webdav.client.NoneAuthentication
import me.zhanghai.android.files.provider.webdav.client.PasswordAuthentication
import me.zhanghai.android.files.provider.webdav.client.Protocol
import me.zhanghai.android.files.util.ActionState
import me.zhanghai.android.files.util.ParcelableArgs
import me.zhanghai.android.files.util.args
import me.zhanghai.android.files.util.finish
import me.zhanghai.android.files.util.isReady
import me.zhanghai.android.files.util.setResult
import me.zhanghai.android.files.util.showToast
import me.zhanghai.android.files.util.takeIfNotEmpty
import me.zhanghai.android.files.util.viewModels
import java.net.URI

class EditWebDavServerFragment : Fragment() {
    private val args by args<Args>()

    private val viewModel by viewModels { { EditWebDavServerViewModel() } }

    private var host by mutableStateOf("")
    private var port by mutableStateOf("")
    private var path by mutableStateOf("")
    private var name by mutableStateOf("")
    private var username by mutableStateOf("")
    private var password by mutableStateOf("")
    private var accessToken by mutableStateOf("")
    private var protocolIndex by mutableIntStateOf(Protocol.DAVS.ordinal)
    private var authenticationTypeIndex by mutableIntStateOf(0)
    private var errors by mutableStateOf(emptyMap<String, String?>())
    private var isConnecting by mutableStateOf(false)

    private val protocol: Protocol
        get() = Protocol.entries[protocolIndex]
    private val authenticationType: AuthenticationType
        get() = AuthenticationType.entries[authenticationTypeIndex]

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        lifecycleScope.launchWhenStarted {
            launch { viewModel.connectState.collect { onConnectStateChanged(it) } }
        }
        if (savedInstanceState == null) {
            val server = args.server
            if (server != null) {
                val authority = server.authority
                host = authority.host
                protocolIndex = authority.protocol.ordinal
                if (authority.port != protocol.defaultPort) {
                    port = authority.port.toString()
                }
                when (val authentication = server.authentication) {
                    is PasswordAuthentication -> {
                        authenticationTypeIndex = AuthenticationType.PASSWORD.ordinal
                        username = authority.username
                        password = authentication.password
                    }
                    is AccessTokenAuthentication -> {
                        authenticationTypeIndex = AuthenticationType.ACCESS_TOKEN.ordinal
                        accessToken = authentication.accessToken
                    }
                    is NoneAuthentication -> {
                        authenticationTypeIndex = AuthenticationType.NONE.ordinal
                    }
                }
                path = server.relativePath
                name = server.customName.orEmpty()
            } else {
                host = args.host.orEmpty()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        (requireActivity() as AppCompatActivity).setTitle(
            if (args.server != null) {
                R.string.storage_edit_webdav_server_title_edit
            } else {
                R.string.storage_edit_webdav_server_title_add
            }
        )
        val isEdit = args.server != null
        return createComposeView {
            ScreenScaffold(
                title = stringResource(
                    if (isEdit) {
                        R.string.storage_edit_webdav_server_title_edit
                    } else {
                        R.string.storage_edit_webdav_server_title_add
                    }
                ),
                onNavigateUp = { finish() }
            ) {
                if (isConnecting) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    WebDavServerForm(
                        isEdit = isEdit,
                        host = host,
                        onHostChange = { host = it; errors = errors - "host" },
                        port = port,
                        onPortChange = { port = it; errors = errors - "port" },
                        path = path,
                        onPathChange = { path = it },
                        name = name,
                        onNameChange = { name = it },
                        namePlaceholder = namePlaceholder,
                        protocolIndex = protocolIndex,
                        protocolEntries = stringArrayResource(
                            R.array.storage_edit_webdav_server_protocol_entries
                        ).toList(),
                        onProtocolChange = { protocolIndex = it },
                        authenticationTypeIndex = authenticationTypeIndex,
                        authenticationEntries = stringArrayResource(
                            R.array.storage_edit_webdav_server_authentication_type_entries
                        ).toList(),
                        onAuthenticationTypeChange = { authenticationTypeIndex = it },
                        username = username,
                        onUsernameChange = { username = it; errors = errors - "username" },
                        password = password,
                        onPasswordChange = { password = it },
                        accessToken = accessToken,
                        onAccessTokenChange = {
                            accessToken = it
                            errors = errors - "accessToken"
                        },
                        errors = errors,
                        onSaveOrConnect = { if (isEdit) saveOrAdd() else connectAndAdd() },
                        onCancel = { finish() },
                        onRemoveOrAdd = { if (isEdit) remove() else saveOrAdd() }
                    )
                }
            }
        }
    }

    private val namePlaceholder: String
        get() {
            val host = host.takeIfNotEmpty()
            val port = port.takeIfNotEmpty()?.toIntOrNull() ?: protocol.defaultPort
            val path = path.trim()
            val username = if (authenticationType == AuthenticationType.PASSWORD) username else ""
            return if (host != null) {
                val authority = Authority(protocol, host, port, username)
                if (path.isNotEmpty()) "$authority/$path" else authority.toString()
            } else {
                getString(R.string.storage_edit_webdav_server_name_placeholder)
            }
        }

    private fun saveOrAdd() {
        val server = getServerOrSetError() ?: return
        Storages.addOrReplace(server)
        setResult(Activity.RESULT_OK)
        finish()
    }

    private fun connectAndAdd() {
        if (!viewModel.connectState.value.isReady) {
            return
        }
        val server = getServerOrSetError() ?: return
        viewModel.connect(server)
    }

    private fun onConnectStateChanged(state: ActionState<WebDavServer, Unit>) {
        when (state) {
            is ActionState.Ready, is ActionState.Running -> {
                isConnecting = state is ActionState.Running
            }
            is ActionState.Success -> {
                Storages.addOrReplace(state.argument)
                setResult(Activity.RESULT_OK)
                finish()
            }
            is ActionState.Error -> {
                val throwable = state.throwable
                throwable.printStackTrace()
                showToast(throwable.toString())
                viewModel.finishConnecting()
            }
        }
    }

    private fun remove() {
        Storages.remove(args.server!!)
        setResult(Activity.RESULT_OK)
        finish()
    }

    private fun getServerOrSetError(): WebDavServer? {
        val newErrors = mutableMapOf<String, String?>()
        val host = host.takeIfNotEmpty()?.let { URI::class.canonicalizeHost(it) }
        if (host == null) {
            newErrors["host"] = getString(R.string.storage_edit_webdav_server_host_error_empty)
        } else if (!URI::class.isValidHost(host)) {
            newErrors["host"] = getString(R.string.storage_edit_webdav_server_host_error_invalid)
        }
        val port = port.takeIfNotEmpty()
            .let { if (it != null) it.toIntOrNull() else protocol.defaultPort }
        if (port == null) {
            newErrors["port"] = getString(R.string.storage_edit_webdav_server_port_error_invalid)
        }
        val path = path.trim()
        val name = name.takeIfNotEmpty()
        val username: String
        val authentication: Authentication
        when (authenticationType) {
            AuthenticationType.PASSWORD -> {
                username = this@EditWebDavServerFragment.username.takeIfNotEmpty().orEmpty()
                if (username.isEmpty()) {
                    newErrors["username"] =
                        getString(R.string.storage_edit_webdav_server_username_error_empty)
                }
                authentication = PasswordAuthentication(password)
            }
            AuthenticationType.ACCESS_TOKEN -> {
                username = ""
                val accessToken = accessToken.takeIfNotEmpty()
                if (accessToken == null) {
                    newErrors["accessToken"] =
                        getString(R.string.storage_edit_webdav_server_access_token_error_empty)
                }
                authentication = accessToken?.let { AccessTokenAuthentication(it) } ?: NoneAuthentication
            }
            AuthenticationType.NONE -> {
                username = ""
                authentication = NoneAuthentication
            }
        }
        errors = newErrors
        if (newErrors.isNotEmpty()) {
            return null
        }
        val authority = Authority(protocol, host!!, port!!, username)
        return WebDavServer(args.server?.id, name, authority, authentication, path)
    }

    @Parcelize
    class Args(
        val server: WebDavServer? = null,
        val host: String? = null
    ) : ParcelableArgs

    private enum class AuthenticationType {
        PASSWORD,
        ACCESS_TOKEN,
        NONE
    }
}

@Composable
private fun WebDavServerForm(
    isEdit: Boolean,
    host: String,
    onHostChange: (String) -> Unit,
    port: String,
    onPortChange: (String) -> Unit,
    path: String,
    onPathChange: (String) -> Unit,
    name: String,
    onNameChange: (String) -> Unit,
    namePlaceholder: String,
    protocolIndex: Int,
    protocolEntries: List<String>,
    onProtocolChange: (Int) -> Unit,
    authenticationTypeIndex: Int,
    authenticationEntries: List<String>,
    onAuthenticationTypeChange: (Int) -> Unit,
    username: String,
    onUsernameChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    accessToken: String,
    onAccessTokenChange: (String) -> Unit,
    errors: Map<String, String?>,
    onSaveOrConnect: () -> Unit,
    onCancel: () -> Unit,
    onRemoveOrAdd: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FormField(
            value = host,
            onValueChange = onHostChange,
            labelRes = R.string.storage_edit_webdav_server_host,
            error = errors["host"]
        )
        FormField(
            value = port,
            onValueChange = onPortChange,
            labelRes = R.string.storage_edit_webdav_server_port,
            placeholder = stringResource(R.string.storage_edit_webdav_server_port_placeholder),
            error = errors["port"],
            keyboardType = KeyboardType.Number
        )
        FormField(
            value = path,
            onValueChange = onPathChange,
            labelRes = R.string.storage_edit_webdav_server_path,
            placeholder = stringResource(R.string.storage_edit_webdav_server_path_placeholder)
        )
        FormField(
            value = name,
            onValueChange = onNameChange,
            labelRes = R.string.storage_edit_webdav_server_name,
            placeholder = namePlaceholder
        )
        FormDropdown(
            labelRes = R.string.storage_edit_webdav_server_protocol,
            selectedIndex = protocolIndex,
            entries = protocolEntries,
            onSelect = onProtocolChange
        )
        FormDropdown(
            labelRes = R.string.storage_edit_webdav_server_authentication_type,
            selectedIndex = authenticationTypeIndex,
            entries = authenticationEntries,
            onSelect = onAuthenticationTypeChange
        )
        if (authenticationTypeIndex == 0) {
            FormField(
                value = username,
                onValueChange = onUsernameChange,
                labelRes = R.string.storage_edit_webdav_server_username,
                error = errors["username"]
            )
            FormField(
                value = password,
                onValueChange = onPasswordChange,
                labelRes = R.string.storage_edit_webdav_server_password,
                password = true
            )
        } else if (authenticationTypeIndex == 1) {
            FormField(
                value = accessToken,
                onValueChange = onAccessTokenChange,
                labelRes = R.string.storage_edit_webdav_server_access_token,
                error = errors["accessToken"]
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onCancel) {
                Text(stringResource(android.R.string.cancel))
            }
            TextButton(onClick = onRemoveOrAdd) {
                Text(
                    stringResource(
                        if (isEdit) R.string.remove else R.string.storage_edit_webdav_server_add
                    )
                )
            }
            Button(onClick = onSaveOrConnect) {
                Text(
                    stringResource(
                        if (isEdit) {
                            R.string.save
                        } else {
                            R.string.storage_edit_webdav_server_connect_and_add
                        }
                    )
                )
            }
        }
    }
}
