/*
 * Copyright (c) 2022 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.storage

import android.app.Activity
import android.os.Bundle
import android.view.View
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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kotlinx.parcelize.Parcelize
import me.zhanghai.android.files.R
import me.zhanghai.android.files.compose.components.ScreenScaffold
import me.zhanghai.android.files.compose.components.createComposeView
import me.zhanghai.android.files.provider.ftp.client.Authority
import me.zhanghai.android.files.provider.ftp.client.Mode
import me.zhanghai.android.files.provider.ftp.client.Protocol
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

class EditFtpServerFragment : Fragment() {
    private val args by args<Args>()

    private val viewModel by viewModels { { EditFtpServerViewModel() } }

    private var host by mutableStateOf("")
    private var port by mutableStateOf("")
    private var path by mutableStateOf("")
    private var name by mutableStateOf("")
    private var username by mutableStateOf("")
    private var password by mutableStateOf("")
    private var protocolIndex by mutableIntStateOf(Protocol.FTP.ordinal)
    private var authenticationTypeIndex by mutableIntStateOf(0)
    private var modeIndex by mutableIntStateOf(Authority.DEFAULT_MODE.ordinal)
    private var charsetIndex by mutableIntStateOf(0)
    private var errors by mutableStateOf(emptyMap<String, String?>())
    private var isConnecting by mutableStateOf(false)

    private val protocol: Protocol
        get() = Protocol.entries[protocolIndex]
    private val authenticationType: AuthenticationType
        get() = AuthenticationType.entries[authenticationTypeIndex]
    private val mode: Mode
        get() = Mode.entries[modeIndex]
    private val encoding: String
        get() = viewModel.charsets[charsetIndex].name()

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
                if (authority.username == Authority.ANONYMOUS_USERNAME
                    && server.password == Authority.ANONYMOUS_PASSWORD
                ) {
                    authenticationTypeIndex = AuthenticationType.ANONYMOUS.ordinal
                } else {
                    authenticationTypeIndex = AuthenticationType.PASSWORD.ordinal
                    username = authority.username
                    password = server.password
                }
                path = server.relativePath
                name = server.customName.orEmpty()
                modeIndex = authority.mode.ordinal
                charsetIndex = viewModel.charsets.indexOfFirst { it.name() == authority.encoding }
                    .coerceAtLeast(0)
            } else {
                host = args.host.orEmpty()
            }
        }
    }

    override fun onCreateView(
        inflater: android.view.LayoutInflater,
        container: android.view.ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val activity = requireActivity() as AppCompatActivity
        activity.setTitle(
            if (args.server != null) {
                R.string.storage_edit_ftp_server_title_edit
            } else {
                R.string.storage_edit_ftp_server_title_add
            }
        )
        val encodingEntries = viewModel.charsets.map { it.displayName() }
        val isEdit = args.server != null
        return createComposeView {
            ScreenScaffold(
                title = stringResource(
                    if (args.server != null) {
                        R.string.storage_edit_ftp_server_title_edit
                    } else {
                        R.string.storage_edit_ftp_server_title_add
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
                    FtpServerForm(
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
                        onProtocolChange = { protocolIndex = it },
                        authenticationTypeIndex = authenticationTypeIndex,
                        onAuthenticationTypeChange = { authenticationTypeIndex = it },
                        username = username,
                        onUsernameChange = { username = it; errors = errors - "username" },
                        password = password,
                        onPasswordChange = { password = it },
                        modeIndex = modeIndex,
                        onModeChange = { modeIndex = it },
                        charsetIndex = charsetIndex,
                        encodingEntries = encodingEntries,
                        onCharsetChange = { charsetIndex = it },
                        errors = errors,
                        onSaveOrConnect = {
                            if (args.server != null) saveOrAdd() else connectAndAdd()
                        },
                        onCancel = { finish() },
                        onRemoveOrAdd = {
                            if (args.server != null) remove() else saveOrAdd()
                        }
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
            val username = if (authenticationType == AuthenticationType.PASSWORD) {
                username
            } else {
                Authority.ANONYMOUS_USERNAME
            }
            return if (host != null) {
                val authority = Authority(protocol, host, port, username, mode, encoding)
                if (path.isNotEmpty()) "$authority/$path" else authority.toString()
            } else {
                getString(R.string.storage_edit_ftp_server_name_placeholder)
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

    private fun onConnectStateChanged(state: ActionState<FtpServer, Unit>) {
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

    private fun getServerOrSetError(): FtpServer? {
        val newErrors = mutableMapOf<String, String?>()
        val host = host.takeIfNotEmpty()?.let { URI::class.canonicalizeHost(it) }
        if (host == null) {
            newErrors["host"] = getString(R.string.storage_edit_ftp_server_host_error_empty)
        } else if (!URI::class.isValidHost(host)) {
            newErrors["host"] = getString(R.string.storage_edit_ftp_server_host_error_invalid)
        }
        val port = port.takeIfNotEmpty()
            .let { if (it != null) it.toIntOrNull() else protocol.defaultPort }
        if (port == null) {
            newErrors["port"] = getString(R.string.storage_edit_ftp_server_port_error_invalid)
        }
        val path = path.trim()
        val name = name.takeIfNotEmpty()
        val username: String?
        val password: String
        when (authenticationType) {
            AuthenticationType.PASSWORD -> {
                username = this@EditFtpServerFragment.username.takeIfNotEmpty()
                if (username == null) {
                    newErrors["username"] =
                        getString(R.string.storage_edit_ftp_server_username_error_empty)
                }
                password = this@EditFtpServerFragment.password
            }
            AuthenticationType.ANONYMOUS -> {
                username = Authority.ANONYMOUS_USERNAME
                password = Authority.ANONYMOUS_PASSWORD
            }
        }
        errors = newErrors
        if (newErrors.isNotEmpty()) {
            return null
        }
        val authority = Authority(protocol, host!!, port!!, username!!, mode, encoding)
        return FtpServer(args.server?.id, name, authority, password, path)
    }

    @Parcelize
    class Args(
        val server: FtpServer? = null,
        val host: String? = null
    ) : ParcelableArgs

    private enum class AuthenticationType {
        PASSWORD,
        ANONYMOUS
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FtpServerForm(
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
    onProtocolChange: (Int) -> Unit,
    authenticationTypeIndex: Int,
    onAuthenticationTypeChange: (Int) -> Unit,
    username: String,
    onUsernameChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    modeIndex: Int,
    onModeChange: (Int) -> Unit,
    charsetIndex: Int,
    encodingEntries: List<String>,
    onCharsetChange: (Int) -> Unit,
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
            labelRes = R.string.storage_edit_ftp_server_host,
            error = errors["host"]
        )
        FormField(
            value = port,
            onValueChange = onPortChange,
            labelRes = R.string.storage_edit_ftp_server_port,
            placeholder = stringResource(R.string.storage_edit_ftp_server_port_placeholder),
            error = errors["port"],
            keyboardType = KeyboardType.Number
        )
        FormField(
            value = path,
            onValueChange = onPathChange,
            labelRes = R.string.storage_edit_ftp_server_path,
            placeholder = stringResource(R.string.storage_edit_ftp_server_path_placeholder)
        )
        FormField(
            value = name,
            onValueChange = onNameChange,
            labelRes = R.string.storage_edit_ftp_server_name,
            placeholder = namePlaceholder
        )
        FormDropdown(
            labelRes = R.string.storage_edit_ftp_server_protocol,
            selectedIndex = protocolIndex,
            entries = stringArrayResource(R.array.storage_edit_ftp_server_protocol_entries).toList(),
            onSelect = onProtocolChange
        )
        FormDropdown(
            labelRes = R.string.storage_edit_ftp_server_authentication_type,
            selectedIndex = authenticationTypeIndex,
            entries = stringArrayResource(
                R.array.storage_edit_ftp_server_authentication_type_entries
            ).toList(),
            onSelect = onAuthenticationTypeChange
        )
        if (authenticationTypeIndex == 0) {
            FormField(
                value = username,
                onValueChange = onUsernameChange,
                labelRes = R.string.storage_edit_ftp_server_username,
                error = errors["username"]
            )
            FormField(
                value = password,
                onValueChange = onPasswordChange,
                labelRes = R.string.storage_edit_ftp_server_password,
                password = true
            )
        }
        FormDropdown(
            labelRes = R.string.storage_edit_ftp_server_mode,
            selectedIndex = modeIndex,
            entries = stringArrayResource(R.array.storage_edit_ftp_server_mode_entries).toList(),
            onSelect = onModeChange
        )
        FormDropdown(
            labelRes = R.string.storage_edit_ftp_server_encoding,
            selectedIndex = charsetIndex,
            entries = encodingEntries,
            onSelect = onCharsetChange
        )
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
                        if (isEdit) R.string.remove else R.string.storage_edit_ftp_server_add
                    )
                )
            }
            Button(onClick = onSaveOrConnect) {
                Text(
                    stringResource(
                        if (isEdit) {
                            R.string.save
                        } else {
                            R.string.storage_edit_ftp_server_connect_and_add
                        }
                    )
                )
            }
        }
    }
}

@Composable
internal fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    labelRes: Int,
    placeholder: String? = null,
    error: String? = null,
    password: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(labelRes)) },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        visualTransformation = if (password) PasswordVisualTransformation() else
            androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = Modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FormDropdown(
    labelRes: Int,
    selectedIndex: Int,
    entries: List<String>,
    onSelect: (Int) -> Unit
) {
    var expanded by androidx.compose.runtime.remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = entries.getOrNull(selectedIndex).orEmpty(),
            onValueChange = {},
            label = { Text(stringResource(labelRes)) },
            readOnly = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            entries.forEachIndexed { index, entry ->
                DropdownMenuItem(
                    text = { Text(entry) },
                    onClick = {
                        onSelect(index)
                        expanded = false
                    }
                )
            }
        }
    }
}
