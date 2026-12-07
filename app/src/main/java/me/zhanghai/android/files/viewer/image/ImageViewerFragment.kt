/*
 * Copyright (c) 2019 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.viewer.image

import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import coil.compose.AsyncImage
import com.davemorrissey.labs.subscaleview.ImageSource
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView
import java8.nio.file.Path
import java8.nio.file.attribute.BasicFileAttributes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.parcelize.Parcelize
import kotlinx.parcelize.WriteWith
import me.zhanghai.android.files.R
import me.zhanghai.android.files.compose.components.createComposeView
import me.zhanghai.android.files.file.MimeType
import me.zhanghai.android.files.file.asMimeType
import me.zhanghai.android.files.file.asMimeTypeOrNull
import me.zhanghai.android.files.file.fileProviderUri
import me.zhanghai.android.files.provider.common.AndroidFileTypeDetector
import me.zhanghai.android.files.provider.common.delete
import me.zhanghai.android.files.provider.common.newInputStream
import me.zhanghai.android.files.provider.common.readAttributes
import me.zhanghai.android.files.util.ParcelableArgs
import me.zhanghai.android.files.util.ParcelableListParceler
import me.zhanghai.android.files.util.ParcelableState
import me.zhanghai.android.files.util.args
import me.zhanghai.android.files.util.createSendImageIntent
import me.zhanghai.android.files.util.extraPath
import me.zhanghai.android.files.util.extraPathList
import me.zhanghai.android.files.util.finish
import me.zhanghai.android.files.util.getState
import me.zhanghai.android.files.util.putState
import me.zhanghai.android.files.util.showToast
import me.zhanghai.android.files.util.startActivitySafe
import me.zhanghai.android.files.util.withChooser
import me.zhanghai.android.systemuihelper.SystemUiHelper
import java.io.IOException

class ImageViewerFragment : Fragment(), ConfirmDeleteDialogFragment.Listener {
    private val args by args<Args>()
    private val argsPaths by lazy { args.intent.extraPathList }

    private lateinit var paths: MutableList<Path>
    private var isUiVisible by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        paths = (savedInstanceState?.getState<State>()?.paths ?: argsPaths).toMutableList()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        if (paths.isEmpty()) {
            finish()
            return View(requireContext())
        }
        val activity = requireActivity() as AppCompatActivity
        activity.window.statusBarColor = Color.TRANSPARENT
        val systemUiHelper = SystemUiHelper(
            activity, SystemUiHelper.LEVEL_IMMERSIVE, SystemUiHelper.FLAG_IMMERSIVE_STICKY
        ) { visible -> isUiVisible = visible }
        systemUiHelper.show()
        return createComposeView {
            ImageViewerScreen(
                paths = paths,
                initialPage = args.position.coerceIn(0, paths.lastIndex.coerceAtLeast(0)),
                isUiVisible = isUiVisible,
                onToggleUi = { systemUiHelper.toggle() },
                onNavigateUp = { finish() },
                onDelete = { confirmDelete() },
                onShare = { share() }
            )
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        outState.putState(State(paths))
    }

    private fun confirmDelete() {
        ConfirmDeleteDialogFragment.show(currentPath, this)
    }

    override fun delete(path: Path) {
        try {
            path.delete()
        } catch (e: IOException) {
            e.printStackTrace()
            showToast(e.toString())
            return
        }
        paths.removeAll(listOf(path))
        if (paths.isEmpty()) {
            finish()
        }
    }

    private fun share() {
        val path = currentPath
        val intent = path.fileProviderUri.createSendImageIntent()
            .apply { extraPath = path }
            .withChooser()
        startActivitySafe(intent)
    }

    private val currentPath: Path
        get() = paths.first()

    @Parcelize
    class Args(val intent: Intent, val position: Int) : ParcelableArgs

    @Parcelize
    private class State(val paths: @WriteWith<ParcelableListParceler> List<Path>) : ParcelableState
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ImageViewerScreen(
    paths: List<Path>,
    initialPage: Int,
    isUiVisible: Boolean,
    onToggleUi: () -> Unit,
    onNavigateUp: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit
) {
    if (paths.isEmpty()) {
        return
    }
    val pagerState = rememberPagerState(initialPage = initialPage) { paths.size }
    val alpha by animateFloatAsState(if (isUiVisible) 1f else 0f, label = "appBarAlpha")
    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(state = pagerState) { page ->
            ImagePage(path = paths[page.coerceIn(paths.indices)], onTap = onToggleUi)
        }
        TopAppBar(
            modifier = Modifier.alpha(alpha),
            title = {
                Column {
                    Text(paths.getOrNull(pagerState.currentPage)?.fileName?.toString().orEmpty())
                    if (paths.size > 1) {
                        Text(
                            text = stringResource(
                                R.string.image_viewer_subtitle_format,
                                pagerState.currentPage + 1,
                                paths.size
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = onNavigateUp) {
                    Text(stringResource(R.string.close))
                }
            },
            actions = {
                TextButton(onClick = onShare) { Text(stringResource(R.string.share)) }
                TextButton(onClick = onDelete) { Text(stringResource(R.string.remove)) }
            }
        )
    }
}

@Composable
private fun ImagePage(path: Path, onTap: () -> Unit) {
    val imageInfo by produceState<ImageInfo?>(initialValue = null, path) {
        value = withContext(Dispatchers.IO) { path.loadImageInfo() }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onTap),
        contentAlignment = Alignment.Center
    ) {
        val info = imageInfo
        if (info == null) {
            CircularProgressIndicator()
        } else if (info.shouldUseLargeImageView) {
            LargeImageView(path = path, onTap = onTap)
        } else {
            AsyncImage(
                model = path to info.attributes,
                contentDescription = null,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun LargeImageView(path: Path, onTap: () -> Unit) {
    val context = LocalContext.current
    var scale by remember { mutableStateOf(1f) }
    AndroidView(
        factory = {
            SubsamplingScaleImageView(it).apply {
                setDoubleTapZoomDuration(300)
                orientation = SubsamplingScaleImageView.ORIENTATION_USE_EXIF
                setOnClickListener { onTap() }
            }
        },
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer(scaleX = scale, scaleY = scale),
        update = { view ->
            view.setImage(ImageSource.uri(path.fileProviderUri))
        }
    )
}

private data class ImageInfo(
    val attributes: BasicFileAttributes,
    val width: Int,
    val height: Int,
    val mimeType: MimeType
)

private fun Path.loadImageInfo(): ImageInfo {
    val attributes = readAttributes(BasicFileAttributes::class.java)
    val mimeType = AndroidFileTypeDetector.getMimeType(this, attributes).asMimeType()
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    newInputStream().use { BitmapFactory.decodeStream(it, null, options) }
    return ImageInfo(
        attributes,
        options.outWidth,
        options.outHeight,
        options.outMimeType?.asMimeTypeOrNull() ?: mimeType
    )
}

private val ImageInfo.shouldUseLargeImageView: Boolean
    get() {
        if (mimeType == MimeType.IMAGE_GIF) {
            return false
        }
        if (width <= 0 || height <= 0) {
            return false
        }
        if (width * height * 4 > 100 * 1024 * 1024) {
            return true
        }
        if (width > 2048 || height > 2048) {
            val ratio = width.toFloat() / height
            if (ratio < 0.5f || ratio > 2f) {
                return true
            }
        }
        return false
    }
