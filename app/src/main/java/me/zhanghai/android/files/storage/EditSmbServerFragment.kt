/*
 * Copyright (c) 2019 Hai Zhang <dreaming.in.code.zh@gmail.com>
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
import com.hierynomus.smbj.auth.AuthenticationContext
import kotlinx.coroutines.launch
import kotlinx.parcelize.Parcelize
import me.zhanghai.android.files.R
import me.zhanghai.android.files.compose.components.ScreenScaffold
import me.zhanghai.android.files.compose.components.createComposeView
import me.zhanghai.android.files.provider.smb.client.Authority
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

class EditSmbServerFragment : Fragment() {
    private val args by args<Args>()

    private val viewModel by viewModels { { EditSmbServerViewModel() } }

    private var host by mutableStateOf("")
    private var port by mutableStateOf("")
    private var path by mutableStateOf("")
    private var name by mutableStateOf("")
    private var username by mutableStateOf("")
    private var domain by mutableStateOf("")
    private var password by mutableStateOf("")
    private var authenticationTypeIndex by mutableIntStateOf(0)
    private var errors by mutableStateOf(emptyMap<String, String?>())
    private var isConnecting by mutableStateOf(false)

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
                if (authority.port != Authority.DEFAULT_PORT) {
                    port = authority.port.toString()
                }
                when {
                    AuthenticationContext.guest().let {
                        authority.username == it.username && authority.domain == it.domain
                                && server.password == it.password.concatToString()
                    } -> authenticationTypeIndex = AuthenticationType.GUEST.ordinal
                    AuthenticationContext.anonymous().let {
                        authority.username == it.username && authority.domain == it.domain
                                && server.password == it.password.concatToString()
                    } -> authenticationTypeIndex = AuthenticationType.ANONYMOUS.ordinal
                    else -> {
                        authenticationTypeIndex = AuthenticationType.PASSWORD.ordinal
                        username = authority.username
                        domain = authority.domain.orEmpty()
                        password = server.password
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
                R.string.storage_edit_smb_server_title_edit
            } else {
                R.string.storage_edit_smb_server_title_add
            }
        )
        val isEdit = args.server != null
        return createComposeView {
            ScreenScaffold(
                title = stringResource(
                    if (isEdit) {
                        R.string.storage_edit_smb_server_title_edit
                    } else {
                        R.string.storage_edit_smb_server_title_add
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
                    SmbServerForm(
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
                        authenticationTypeIndex = authenticationTypeIndex,
                        authenticationEntries = stringArrayResource(
                            R.array.storage_edit_smb_server_authentication_type_entries
                        ).toList(),
                        onAuthenticationTypeChange = { authenticationTypeIndex = it },
                        username = username,
                        onUsernameChange = { username = it; errors = errors - "username" },
                        domain = domain,
                        onDomainChange = { domain = it },
                        password = password,
                        onPasswordChange = { password = it },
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
            val port = port.takeIfNotEmpty()?.toIntOrNull() ?: Authority.DEFAULT_PORT
            val path = path.trim()
            val username: String
            val domain: String?
            when (authenticationType) {
                AuthenticationType.PASSWORD -> {
                    username = this@EditSmbServerFragment.username
                    domain = this@EditSmbServerFragment.domain.takeIfNotEmpty()
                }
                AuthenticationType.GUEST -> {
                    AuthenticationContext.guest().let {
                        username = it.username
                        domain = it.domain
                    }
                }
                AuthenticationType.ANONYMOUS -> {
                    AuthenticationContext.anonymous().let {
                        username = it.username
                        domain = it.domain
                    }
                }
            }
            return if (host != null) {
                val authority = Authority(host, port, username, domain)
                if (path.isNotEmpty()) "$authority/$path" else authority.toString()
            } else {
                getString(R.string.storage_edit_smb_server_name_placeholder)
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

    private fun onConnectStateChanged(state: ActionState<SmbServer, Unit>) {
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

    private fun getServerOrSetError(): SmbServer? {
        val newErrors = mutableMapOf<String, String?>()
        val host = host.takeIfNotEmpty()?.let { URI::class.canonicalizeHost(it) }
        if (host == null) {
            newErrors["host"] = getString(R.string.storage_edit_smb_server_host_error_empty)
        } else if (!URI::class.isValidHost(host)) {
            newErrors["host"] = getString(R.string.storage_edit_smb_server_host_error_invalid)
        }
        val port = port.takeIfNotEmpty()
            .let { if (it != null) it.toIntOrNull() else Authority.DEFAULT_PORT }
        if (port == null) {
            newErrors["port"] = getString(R.string.storage_edit_smb_server_port_error_invalid)
        }
        val path = path.trim()
        val name = name.takeIfNotEmpty()
        val username: String?
        val domain: String?
        val password: String
        when (authenticationType) {
            AuthenticationType.PASSWORD -> {
                username = this@EditSmbServerFragment.username.takeIfNotEmpty()
                if (username == null) {
                    newErrors["username"] =
                        getString(R.string.storage_edit_smb_server_username_error_empty)
                }
                domain = this@EditSmbServerFragment.domain.takeIfNotEmpty()
                password = this@EditSmbServerFragment.password
            }
            AuthenticationType.GUEST -> {
                AuthenticationContext.guest().let {
                    username = it.username
                    domain = it.domain
                    password = it.password.concatToString()
                }
            }
            AuthenticationType.ANONYMOUS -> {
                AuthenticationContext.anonymous().let {
                    username = it.username
                    domain = it.domain
                    password = it.password.concatToString()
                }
            }
        }
        errors = newErrors
        if (newErrors.isNotEmpty()) {
            return null
        }
        val authority = Authority(host!!, port!!, username!!, domain)
        return SmbServer(args.server?.id, name, authority, password, path)
    }

    @Parcelize
    class Args(
        val server: SmbServer? = null,
        val host: String? = null
    ) : ParcelableArgs

    private enum class AuthenticationType {
        PASSWORD,
        GUEST,
        ANONYMOUS
    }
}

@Composable
private fun SmbServerForm(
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
    authenticationTypeIndex: Int,
    authenticationEntries: List<String>,
    onAuthenticationTypeChange: (Int) -> Unit,
    username: String,
    onUsernameChange: (String) -> Unit,
    domain: String,
    onDomainChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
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
            labelRes = R.string.storage_edit_smb_server_host,
            error = errors["host"]
        )
        FormField(
            value = port,
            onValueChange = onPortChange,
            labelRes = R.string.storage_edit_smb_server_port,
            placeholder = stringResource(R.string.storage_edit_smb_server_port_placeholder),
            error = errors["port"],
            keyboardType = KeyboardType.Number
        )
        FormField(
            value = path,
            onValueChange = onPathChange,
            labelRes = R.string.storage_edit_smb_server_path,
            placeholder = stringResource(R.string.storage_edit_smb_server_path_placeholder)
        )
        FormField(
            value = name,
            onValueChange = onNameChange,
            labelRes = R.string.storage_edit_smb_server_name,
            placeholder = namePlaceholder
        )
        FormDropdown(
            labelRes = R.string.storage_edit_smb_server_authentication_type,
            selectedIndex = authenticationTypeIndex,
            entries = authenticationEntries,
            onSelect = onAuthenticationTypeChange
        )
        if (authenticationTypeIndex == 0) {
            FormField(
                value = username,
                onValueChange = onUsernameChange,
                labelRes = R.string.storage_edit_smb_server_username,
                error = errors["username"]
            )
            FormField(
                value = domain,
                onValueChange = onDomainChange,
                labelRes = R.string.storage_edit_smb_server_domain
            )
            FormField(
                value = password,
                onValueChange = onPasswordChange,
                labelRes = R.string.storage_edit_smb_server_password,
                password = true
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
                        if (isEdit) R.string.remove else R.string.storage_edit_smb_server_add
                    )
                )
            }
            Button(onClick = onSaveOrConnect) {
                Text(
                    stringResource(
                        if (isEdit) {
                            R.string.save
                        } else {
                            R.string.storage_edit_smb_server_connect_and_add
                        }
                    )
                )
            }
        }
    }
}
