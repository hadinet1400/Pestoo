package ir.pestoo.myket.ui.screens

import android.graphics.Bitmap
import android.media.MediaPlayer
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import ir.pestoo.myket.data.FileKind
import ir.pestoo.myket.data.VaultFile
import ir.pestoo.myket.data.detectKind
import ir.pestoo.myket.ui.LocalStrings
import ir.pestoo.myket.ui.VaultViewModel
import java.io.File

/**
 * Full-screen media viewer.
 *
 * Images can be pinched and dragged, and the pager moves between the media
 * files that were visible in the list. Video and audio are decrypted to the
 * app cache and played with the platform player, so no external app has to be
 * trusted with the decrypted bytes.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaViewer(
    vm: VaultViewModel,
    files: List<VaultFile>,
    startIndex: Int,
    onClose: () -> Unit,
    onShowDetails: (VaultFile) -> Unit,
) {
    val strings = LocalStrings.current
    if (files.isEmpty()) {
        onClose()
        return
    }

    val pagerState = rememberPagerState(initialPage = startIndex.coerceIn(0, files.lastIndex)) {
        files.size
    }
    val current = files.getOrNull(pagerState.currentPage) ?: files.first()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            pageSpacing = 8.dp,
        ) { page ->
            val file = files.getOrNull(page) ?: return@HorizontalPager
            when (detectKind(file.mime, file.name)) {
                FileKind.IMAGE -> ImagePage(vm, file)
                FileKind.VIDEO -> VideoPage(vm, file)
                FileKind.AUDIO -> AudioPage(vm, file)
                else -> UnsupportedPage(file)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = strings.cancel, tint = Color.White)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = current.name,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                )
                Text(
                    text = "${pagerState.currentPage + 1} / ${files.size}",
                    color = Color.White.copy(alpha = 0.6f),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            IconButton(onClick = { onShowDetails(current) }) {
                Icon(Icons.Filled.Info, contentDescription = strings.detailTitle, tint = Color.White)
            }
        }
    }
}

@Composable
private fun ImagePage(vm: VaultViewModel, file: VaultFile) {
    var bitmap by remember(file.id) { mutableStateOf<Bitmap?>(null) }
    var scale by remember(file.id) { mutableFloatStateOf(1f) }
    var offset by remember(file.id) { mutableStateOf(Offset.Zero) }

    LaunchedEffect(file.id) {
        vm.loadPreviewBytes(file) { bytes ->
            bitmap = bytes?.let { data ->
                runCatching {
                    android.graphics.BitmapFactory.decodeByteArray(data, 0, data.size)
                }.getOrNull()
            }
        }
    }

    val image = bitmap
    if (image == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color.White)
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(file.id) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(1f, 6f)
                    offset = if (scale <= 1f) {
                        Offset.Zero
                    } else {
                        Offset(offset.x + pan.x, offset.y + pan.y)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Image(
            bitmap = image.asImageBitmap(),
            contentDescription = file.name,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y,
                )
                .pointerInput(file.id) {
                    // Double tap toggles between fit and 2.5x.
                    detectTapGestures(
                        onDoubleTap = {
                            scale = if (scale > 1f) 1f else 2.5f
                            offset = Offset.Zero
                        },
                    )
                },
        )
    }
}

@Composable
private fun VideoPage(vm: VaultViewModel, file: VaultFile) {
    var cached by remember(file.id) { mutableStateOf<File?>(null) }
    LaunchedEffect(file.id) {
        vm.prepareForOpen(file) { cached = it }
    }

    val path = cached
    if (path == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color.White)
        }
        return
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            VideoView(context).apply {
                setVideoPath(path.absolutePath)
                val controller = MediaController(context)
                controller.setAnchorView(this)
                setMediaController(controller)
                setOnPreparedListener { it.isLooping = false; start() }
            }
        },
        onRelease = { view -> runCatching { view.stopPlayback() } },
    )
}

@Composable
private fun AudioPage(vm: VaultViewModel, file: VaultFile) {
    val strings = LocalStrings.current
    var cached by remember(file.id) { mutableStateOf<File?>(null) }
    var player by remember(file.id) { mutableStateOf<MediaPlayer?>(null) }
    var playing by remember { mutableStateOf(false) }
    var duration by remember { mutableFloatStateOf(1f) }
    var position by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(file.id) {
        vm.prepareForOpen(file) { cached = it }
    }

    DisposableEffect(file.id) {
        onDispose {
            player?.let { runCatching { it.release() } }
            player = null
        }
    }

    LaunchedEffect(cached) {
        val path = cached ?: return@LaunchedEffect
        val mp = MediaPlayer().apply {
            setDataSource(path.absolutePath)
            prepare()
        }
        duration = mp.duration.toFloat().coerceAtLeast(1f)
        player = mp
    }

    LaunchedEffect(playing) {
        while (playing) {
            player?.let { position = it.currentPosition.toFloat() }
            kotlinx.coroutines.delay(250)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("🎵", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(16.dp))
        Text(
            text = file.name,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
        Spacer(Modifier.height(24.dp))
        Slider(
            value = position.coerceIn(0f, duration),
            onValueChange = { value ->
                position = value
                player?.seekTo(value.toInt())
            },
            valueRange = 0f..duration,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            androidx.compose.material3.Button(
                onClick = {
                    val mp = player ?: return@Button
                    if (playing) {
                        mp.pause()
                    } else {
                        if (mp.currentPosition >= mp.duration - 500) mp.seekTo(0)
                        mp.start()
                    }
                    playing = !playing
                },
            ) {
                Text(if (playing) strings.timerStop else strings.timerStart)
            }
        }
    }
}

@Composable
private fun UnsupportedPage(file: VaultFile) {
    val strings = LocalStrings.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("📄", style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(12.dp))
            Text(
                text = file.name,
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = strings.openWith,
                color = Color.White.copy(alpha = 0.6f),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
