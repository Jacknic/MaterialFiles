/*
 * Copyright (c) 2019 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.viewer.text

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ScrollView
import androidx.activity.OnBackPressedCallback
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kotlinx.parcelize.Parcelize
import me.zhanghai.android.files.R
import me.zhanghai.android.files.compose.components.ScreenScaffold
import me.zhanghai.android.files.compose.components.createComposeView
import me.zhanghai.android.files.ui.ThemedFastScroller
import me.zhanghai.android.files.util.ActionState
import me.zhanghai.android.files.util.DataState
import me.zhanghai.android.files.util.ParcelableArgs
import me.zhanghai.android.files.util.addOnBackPressedCallback
import me.zhanghai.android.files.util.args
import me.zhanghai.android.files.util.extraPath
import me.zhanghai.android.files.util.finish
import me.zhanghai.android.files.util.isReady
import me.zhanghai.android.files.util.showToast
import me.zhanghai.android.files.util.viewModels
import java.nio.charset.Charset

class TextEditorFragment : Fragment(), ConfirmReloadDialogFragment.Listener,
    ConfirmCloseDialogFragment.Listener {
    private val args by args<Args>()
    private lateinit var argsFile: java8.nio.file.Path

    private val viewModel by viewModels { { TextEditorViewModel(argsFile) } }

    private lateinit var onBackPressedCallback: OnBackPressedCallback
    private lateinit var editText: EditText

    private var isSettingText = false
    private var title by mutableStateOf("")
    private var textState by mutableStateOf<DataState<String>>(DataState.Loading())
    private var encoding by mutableStateOf<Charset>(Charset.defaultCharset())
    private var isSaveEnabled by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        argsFile = args.intent.extraPath ?: run {
            finish()
            return
        }

        lifecycleScope.launchWhenStarted {
            onBackPressedCallback = object : OnBackPressedCallback(false) {
                override fun handleOnBackPressed() {
                    ConfirmCloseDialogFragment.show(this@TextEditorFragment)
                }
            }
            launch {
                viewModel.isTextChanged.collect {
                    onBackPressedCallback.isEnabled = it
                    updateTitle()
                }
            }
            addOnBackPressedCallback(onBackPressedCallback)

            launch { viewModel.encoding.collect { encoding = it; updateTitle() } }
            launch { viewModel.textState.collect { onTextStateChanged(it) } }
            launch { viewModel.writeFileState.collect { onWriteFileStateChanged(it) } }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = createComposeView {
        ScreenScaffold(
            title = title,
            onNavigateUp = { onSupportNavigateUp() },
            actions = {
                TextButton(
                    onClick = { onReload() },
                    enabled = textState is DataState.Success
                ) {
                    Text(stringResource(R.string.reload))
                }
                EncodingMenu()
                TextButton(onClick = { save() }, enabled = isSaveEnabled) {
                    Text(stringResource(R.string.save))
                }
            }
        ) {
            when (val state = textState) {
                is DataState.Loading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
                is DataState.Error -> Text(
                    text = state.throwable.toString(),
                    modifier = Modifier.padding(16.dp)
                )
                is DataState.Success -> EditorView()
            }
        }
    }

    @Composable
    private fun EncodingMenu() {
        var expanded by androidx.compose.runtime.remember { mutableStateOf(false) }
        Box {
            TextButton(onClick = { expanded = true }) {
                Text(encoding.displayName())
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                Charset.availableCharsets().forEach { (name, charset) ->
                    DropdownMenuItem(
                        text = { Text(name) },
                        onClick = {
                            viewModel.encoding.value = charset
                            expanded = false
                        }
                    )
                }
            }
        }
    }

    @Composable
    private fun EditorView() {
        AndroidView(
            factory = { context ->
                ScrollView(context).apply {
                    ThemedFastScroller.create(this)
                    editText = EditText(context).apply {
                        isSaveEnabled = false
                        doAfterTextChanged {
                            if (isSettingText) {
                                return@doAfterTextChanged
                            }
                            if (viewModel.textState.value !is DataState.Success) {
                                return@doAfterTextChanged
                            }
                            viewModel.isTextChanged.value = true
                        }
                    }
                    addView(editText)
                    viewModel.removeEditTextSavedState()?.let { editText.onRestoreInstanceState(it) }
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        if (this::editText.isInitialized) {
            viewModel.setEditTextSavedState(editText.onSaveInstanceState())
        }
    }

    fun onSupportNavigateUp(): Boolean {
        if (this::onBackPressedCallback.isInitialized && onBackPressedCallback.isEnabled) {
            onBackPressedCallback.handleOnBackPressed()
            return true
        }
        return false
    }

    override fun finish() {
        requireActivity().finish()
    }

    private fun updateTitle() {
        val fileName = viewModel.file.value.fileName.toString()
        val changed = viewModel.isTextChanged.value
        title = getString(
            if (changed) R.string.text_editor_title_changed_format
            else R.string.text_editor_title_format,
            fileName
        )
    }

    private fun onTextStateChanged(state: DataState<String>) {
        textState = state
        updateTitle()
        if (state is DataState.Success && !viewModel.isTextChanged.value) {
            setText(state.data)
        }
    }

    private fun setText(text: String?) {
        if (!this::editText.isInitialized) {
            return
        }
        isSettingText = true
        editText.setText(text)
        isSettingText = false
        viewModel.isTextChanged.value = false
    }

    private fun onReload() {
        if (viewModel.isTextChanged.value) {
            ConfirmReloadDialogFragment.show(this)
        } else {
            reload()
        }
    }

    override fun reload() {
        viewModel.isTextChanged.value = false
        viewModel.reload()
    }

    private fun save() {
        if (!this::editText.isInitialized) {
            return
        }
        viewModel.writeFile(argsFile, editText.text.toString(), requireContext())
    }

    private fun onWriteFileStateChanged(state: ActionState<Pair<java8.nio.file.Path, String>, Unit>) {
        isSaveEnabled = state.isReady
        if (state is ActionState.Success) {
            showToast(R.string.text_editor_save_success)
            viewModel.finishWritingFile()
            viewModel.isTextChanged.value = false
        } else if (state is ActionState.Error) {
            viewModel.finishWritingFile()
        }
    }

    @Parcelize
    class Args(val intent: Intent) : ParcelableArgs
}
