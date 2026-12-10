package com.medexam.app.ui.components

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.medexam.app.domain.ClinicalIllustrationType
import com.medexam.app.domain.ClinicalMediaAsset
import com.medexam.app.domain.MediaContentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ClinicalMediaCard(
    media: ClinicalMediaAsset,
    onZoomClick: () -> Unit,
    modifier: Modifier = Modifier,
    showCaption: Boolean = true
) {
    val viewportHeight = if (media.contentType == MediaContentType.AUDIO) 128.dp else 210.dp

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp)),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(viewportHeight)
            ) {
                ClinicalMediaContent(
                    media = media,
                    modifier = Modifier.fillMaxSize()
                )
                if (media.contentType == MediaContentType.IMAGE) {
                    FilledTonalIconButton(
                        onClick = onZoomClick,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .size(48.dp)
                            .testTag("ibq_zoom_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = "Open full-screen radiology lightbox"
                        )
                    }
                }
            }
            if (showCaption) {
                Text(
                    text = "${media.modality.label} · ${media.caption}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
fun ClinicalMediaContent(
    media: ClinicalMediaAsset,
    modifier: Modifier = Modifier,
    colorFilter: ColorFilter? = null
) {
    when {
        media.contentType == MediaContentType.AUDIO && !media.imageUrl.isNullOrBlank() -> {
            ClinicalAudioPlayer(
                mediaUri = media.imageUrl,
                caption = media.caption,
                modifier = modifier
            )
        }
        media.contentType == MediaContentType.VIDEO && !media.imageUrl.isNullOrBlank() -> {
            ClinicalVideoPlayer(
                mediaUri = media.imageUrl,
                modifier = modifier
            )
        }
        !media.imageUrl.isNullOrBlank() -> {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(media.imageUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = media.caption,
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = modifier.background(Color(0xFF0E171A))
            )
        }
        media.drawableRes != null -> {
            Image(
                painter = painterResource(id = media.drawableRes),
                contentDescription = media.caption,
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = modifier
            )
        }
        else -> {
            ClinicalVectorIllustration(
                type = media.illustrationType,
                modifier = modifier
            )
        }
    }
}

private suspend fun resolveAssetToCacheFile(context: Context, assetUri: String): File? = withContext(Dispatchers.IO) {
    runCatching {
        val assetPath = assetUri.removePrefix("file:///android_asset/")
        val cacheDir = File(context.cacheDir, "medexam_media").apply { mkdirs() }
        val safeName = assetPath.replace('/', '_').replace('\\', '_')
        val outFile = File(cacheDir, safeName)
        if (!outFile.exists() || outFile.length() == 0L) {
            context.assets.open(assetPath).use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }
        outFile
    }.getOrNull()
}

@Composable
private fun ClinicalAudioPlayer(
    mediaUri: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isPlaying by remember(mediaUri) { mutableStateOf(false) }
    var statusLabel by remember(mediaUri) { mutableStateOf("Tap to play clinical audio") }
    val playerRef = remember(mediaUri) { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(mediaUri) {
        onDispose {
            runCatching {
                playerRef.value?.stop()
                playerRef.value?.release()
            }
            playerRef.value = null
            isPlaying = false
        }
    }

    fun togglePlayback() {
        val existing = playerRef.value
        if (existing != null) {
            if (existing.isPlaying) {
                existing.pause()
                isPlaying = false
                statusLabel = "Paused"
            } else {
                existing.start()
                isPlaying = true
                statusLabel = "Playing clinical audio..."
            }
            return
        }

        statusLabel = "Loading audio..."
        val mp = MediaPlayer()
        runCatching {
            if (mediaUri.startsWith("file:///android_asset/")) {
                val assetPath = mediaUri.removePrefix("file:///android_asset/")
                val loadedViaFd = runCatching {
                    context.assets.openFd(assetPath).use { afd ->
                        mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    }
                    true
                }.getOrDefault(false)
                if (!loadedViaFd) {
                    val cacheDir = File(context.cacheDir, "medexam_media").apply { mkdirs() }
                    val outFile = File(cacheDir, assetPath.replace('/', '_'))
                    if (!outFile.exists() || outFile.length() == 0L) {
                        context.assets.open(assetPath).use { input ->
                            outFile.outputStream().use { output -> input.copyTo(output) }
                        }
                    }
                    mp.setDataSource(outFile.absolutePath)
                }
                mp.prepare()
                mp.start()
                isPlaying = true
                statusLabel = "Playing clinical audio..."
            } else {
                mp.setDataSource(mediaUri)
                mp.setOnPreparedListener { prepared ->
                    prepared.start()
                    isPlaying = true
                    statusLabel = "Playing clinical audio..."
                }
                mp.prepareAsync()
            }
            mp.setOnCompletionListener {
                isPlaying = false
                statusLabel = "Playback complete · Tap to replay"
            }
            mp.setOnErrorListener { _, _, _ ->
                isPlaying = false
                statusLabel = "Unable to play audio clip"
                true
            }
            playerRef.value = mp
        }.onFailure {
            runCatching { mp.release() }
            isPlaying = false
            statusLabel = "Audio clip unavailable offline"
        }
    }

    Row(
        modifier = modifier
            .background(Color(0xFF0E1F24))
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FilledTonalIconButton(
            onClick = { togglePlayback() },
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ),
            modifier = Modifier
                .size(54.dp)
                .testTag("media_audio_play_button")
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause clinical audio" else "Play clinical audio",
                modifier = Modifier.size(28.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = Color(0xFF80D5D4),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = caption.ifBlank { "Clinical Audio Clip" },
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ClinicalVideoPlayer(
    mediaUri: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var resolvedUri by remember(mediaUri) { mutableStateOf<Uri?>(null) }
    var isPlaying by remember(mediaUri) { mutableStateOf(false) }
    var videoViewRef by remember(mediaUri) { mutableStateOf<VideoView?>(null) }

    LaunchedEffect(mediaUri) {
        resolvedUri = if (mediaUri.startsWith("file:///android_asset/")) {
            resolveAssetToCacheFile(context, mediaUri)?.let { Uri.fromFile(it) }
        } else {
            Uri.parse(mediaUri)
        }
    }

    DisposableEffect(mediaUri) {
        onDispose {
            runCatching { videoViewRef?.stopPlayback() }
            videoViewRef = null
        }
    }

    Box(
        modifier = modifier.background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        val uri = resolvedUri
        if (uri != null) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setVideoURI(uri)
                        setOnCompletionListener { isPlaying = false }
                        videoViewRef = this
                    }
                },
                update = { view ->
                    videoViewRef = view
                },
                modifier = Modifier.fillMaxSize()
            )
            FilledTonalIconButton(
                onClick = {
                    val v = videoViewRef ?: return@FilledTonalIconButton
                    if (v.isPlaying) {
                        v.pause()
                        isPlaying = false
                    } else {
                        v.start()
                        isPlaying = true
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .size(48.dp)
                    .testTag("media_video_play_button")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause clinical video" else "Play clinical video"
                )
            }
        } else {
            CircularProgressIndicator(color = Color(0xFF80D5D4))
        }
    }
}

@Composable
fun ClinicalVectorIllustration(
    type: ClinicalIllustrationType,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.background(Color(0xFF0E171A))) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val minDim = minOf(w, h)

        when (type) {
            ClinicalIllustrationType.LARYNGOSCOPE_MACINTOSH -> {
                // Dark teal clinical blueprint grid
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF1A343B), Color(0xFF0A1418)),
                        center = Offset(cx, cy),
                        radius = maxOf(w, h) * 0.7f
                    )
                )
                // Handle (vertical metallic cylinder)
                val handleLeft = cx - minDim * 0.30f
                val handleTop = cy - minDim * 0.25f
                val handleW = minDim * 0.14f
                val handleH = minDim * 0.58f
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFF94A3B8), Color(0xFFE2E8F0), Color(0xFF64748B))
                    ),
                    topLeft = Offset(handleLeft, handleTop),
                    size = Size(handleW, handleH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f, 14f)
                )
                // Knurled grip lines
                for (i in 1..6) {
                    val y = handleTop + handleH * (0.15f + i * 0.11f)
                    drawLine(
                        color = Color(0xFF475569),
                        start = Offset(handleLeft + 6f, y),
                        end = Offset(handleLeft + handleW - 6f, y),
                        strokeWidth = 2.5f
                    )
                }
                // Curved Macintosh blade sweeping right & slightly upward
                val bladePath = Path().apply {
                    moveTo(handleLeft + handleW * 0.85f, handleTop + 16f)
                    cubicTo(
                        cx + minDim * 0.05f, handleTop + 12f,
                        cx + minDim * 0.22f, cy - minDim * 0.02f,
                        cx + minDim * 0.42f, cy - minDim * 0.22f
                    )
                    lineTo(cx + minDim * 0.40f, cy - minDim * 0.13f)
                    cubicTo(
                        cx + minDim * 0.20f, cy + minDim * 0.08f,
                        cx + minDim * 0.02f, handleTop + 44f,
                        handleLeft + handleW * 0.85f, handleTop + 46f
                    )
                    close()
                }
                drawPath(
                    path = bladePath,
                    brush = Brush.linearGradient(listOf(Color(0xFFCBD5E1), Color(0xFFF8FAFC), Color(0xFF94A3B8)))
                )
                // Fiberoptic light tip glow
                drawCircle(
                    color = Color(0x99FEF08A),
                    radius = minDim * 0.07f,
                    center = Offset(cx + minDim * 0.34f, cy - minDim * 0.15f)
                )
                drawCircle(
                    color = Color(0xFFFEF9C3),
                    radius = minDim * 0.025f,
                    center = Offset(cx + minDim * 0.34f, cy - minDim * 0.15f)
                )
            }

            ClinicalIllustrationType.CHERRY_RED_SPOT_FUNDUS -> {
                drawRect(Color(0xFF0A0A0D))
                val fundusRadius = minDim * 0.44f
                // Pale ischemic milky-white retina
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFF5E6D3), Color(0xFFE7C7A5), Color(0xFFC98B63)),
                        center = Offset(cx, cy),
                        radius = fundusRadius
                    ),
                    radius = fundusRadius,
                    center = Offset(cx, cy)
                )
                // Optic disc (nasal side)
                val discCenter = Offset(cx - fundusRadius * 0.46f, cy - fundusRadius * 0.04f)
                drawCircle(
                    color = Color(0xFFFFF3CC),
                    radius = fundusRadius * 0.18f,
                    center = discCenter
                )
                // Attenuated retinal arterioles (cattle-trucking)
                val vesselColor = Color(0xFF9B2C2C)
                val paths = listOf(
                    Offset(cx + fundusRadius * 0.55f, cy - fundusRadius * 0.45f),
                    Offset(cx + fundusRadius * 0.58f, cy + fundusRadius * 0.42f),
                    Offset(cx - fundusRadius * 0.72f, cy - fundusRadius * 0.52f),
                    Offset(cx - fundusRadius * 0.68f, cy + fundusRadius * 0.54f)
                )
                paths.forEach { target ->
                    val p = Path().apply {
                        moveTo(discCenter.x, discCenter.y)
                        quadraticTo(
                            (discCenter.x + target.x) / 2f,
                            discCenter.y + (target.y - discCenter.y) * 0.2f,
                            target.x,
                            target.y
                        )
                    }
                    drawPath(p, color = vesselColor, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
                }
                // Classic central Cherry-Red Spot at macula/fovea
                val fovea = Offset(cx + fundusRadius * 0.18f, cy + fundusRadius * 0.04f)
                drawCircle(
                    color = Color(0x33D97706),
                    radius = fundusRadius * 0.19f,
                    center = fovea
                )
                drawCircle(
                    color = Color(0xFFD91E36),
                    radius = fundusRadius * 0.095f,
                    center = fovea
                )
                drawCircle(
                    color = Color(0xFFFF6B6B),
                    radius = fundusRadius * 0.03f,
                    center = Offset(fovea.x - 3f, fovea.y - 3f)
                )
            }

            ClinicalIllustrationType.KOCHERS_FORCEPS -> {
                drawRect(
                    brush = Brush.linearGradient(listOf(Color(0xFF0F2626), Color(0xFF193535)))
                )
                // Metallic scissor arms + finger rings
                val silver = Color(0xFFE2E8F0)
                val darkSilver = Color(0xFF94A3B8)
                // Finger rings (left)
                drawCircle(silver, radius = minDim * 0.11f, center = Offset(cx - minDim * 0.36f, cy - minDim * 0.14f), style = Stroke(width = 8f))
                drawCircle(silver, radius = minDim * 0.11f, center = Offset(cx - minDim * 0.36f, cy + minDim * 0.14f), style = Stroke(width = 8f))
                // Shanks meeting at box lock
                drawLine(silver, Offset(cx - minDim * 0.25f, cy - minDim * 0.12f), Offset(cx + minDim * 0.05f, cy), strokeWidth = 9f, cap = StrokeCap.Round)
                drawLine(silver, Offset(cx - minDim * 0.25f, cy + minDim * 0.12f), Offset(cx + minDim * 0.05f, cy), strokeWidth = 9f, cap = StrokeCap.Round)
                // Box joint pivot
                drawCircle(darkSilver, radius = minDim * 0.04f, center = Offset(cx + minDim * 0.05f, cy))
                // Serrated jaws (right)
                drawLine(silver, Offset(cx + minDim * 0.05f, cy - 3f), Offset(cx + minDim * 0.40f, cy - minDim * 0.05f), strokeWidth = 8f, cap = StrokeCap.Round)
                drawLine(silver, Offset(cx + minDim * 0.05f, cy + 3f), Offset(cx + minDim * 0.40f, cy + minDim * 0.05f), strokeWidth = 8f, cap = StrokeCap.Round)
                // Transverse serrations along jaw
                for (i in 1..7) {
                    val x = cx + minDim * (0.10f + i * 0.038f)
                    drawLine(Color(0xFF334155), Offset(x, cy - 8f), Offset(x, cy + 8f), strokeWidth = 2f)
                }
                // Highlighted 1-in-2 terminal interlocking tooth!
                drawLine(Color(0xFF5EEAD4), Offset(cx + minDim * 0.40f, cy - minDim * 0.06f), Offset(cx + minDim * 0.40f, cy + minDim * 0.06f), strokeWidth = 4.5f)
                drawCircle(Color(0x445EEAD4), radius = minDim * 0.09f, center = Offset(cx + minDim * 0.40f, cy))
            }

            ClinicalIllustrationType.TYMPANIC_MEMBRANE_AOM -> {
                drawRect(Color(0xFF140C0C))
                val r = minDim * 0.43f
                // Bulging erythematous tympanic membrane
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFF8A65), Color(0xFFD84315), Color(0xFF7F1D1D)),
                        center = Offset(cx + r * 0.1f, cy - r * 0.05f),
                        radius = r
                    ),
                    radius = r,
                    center = Offset(cx, cy)
                )
                // Malleus handle (obscured/reddened)
                drawLine(
                    color = Color(0xFFFFCCBC),
                    start = Offset(cx - r * 0.18f, cy - r * 0.62f),
                    end = Offset(cx, cy),
                    strokeWidth = 7f,
                    cap = StrokeCap.Round
                )
                // Engorged radial blood vessels
                val vesselAngles = listOf(-30f, 15f, 65f, 130f, 210f, 290f)
                vesselAngles.forEach { deg ->
                    val rad = Math.toRadians(deg.toDouble())
                    drawLine(
                        color = Color(0xFFB91C1C),
                        start = Offset(cx + (r * 0.92f * kotlin.math.cos(rad)).toFloat(), cy + (r * 0.92f * kotlin.math.sin(rad)).toFloat()),
                        end = Offset(cx + (r * 0.35f * kotlin.math.cos(rad)).toFloat(), cy + (r * 0.35f * kotlin.math.sin(rad)).toFloat()),
                        strokeWidth = 3f
                    )
                }
                // Dashed postero-inferior myringotomy reference arc (subtle clinical indicator)
                drawArc(
                    color = Color(0x99FFF59D),
                    startAngle = 110f,
                    sweepAngle = 55f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 0.68f, cy - r * 0.68f),
                    size = Size(r * 1.36f, r * 1.36f),
                    style = Stroke(width = 3.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
                )
            }

            ClinicalIllustrationType.NONE -> {
                drawRect(Color(0xFF1A2526))
            }
        }
    }
}

@Composable
fun RadiologyLightboxDialog(
    media: ClinicalMediaAsset,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var brightness by remember { mutableFloatStateOf(0f) } // -80 to +80
    var contrast by remember { mutableFloatStateOf(1f) } // 0.5 to 2.0

    val colorFilter = remember(brightness, contrast) {
        val translate = brightness + (1f - contrast) * 128f
        val matrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        ColorFilter.colorMatrix(matrix)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
            ) {
                // Top controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${media.modality.label} Lightbox",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Pinch to zoom · Adjust windowing below",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                    IconButton(
                        onClick = {
                            scale = 1f
                            offset = Offset.Zero
                            brightness = 0f
                            contrast = 1f
                        }
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset image adjustments", tint = Color.White)
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("lightbox_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close lightbox", tint = Color.White)
                    }
                }

                // Pinch-to-zoom viewport
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = newScale
                                offset = if (newScale > 1f) {
                                    Offset(
                                        (offset.x + pan.x).coerceIn(-600f, 600f),
                                        (offset.y + pan.y).coerceIn(-600f, 600f)
                                    )
                                } else {
                                    Offset.Zero
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    ClinicalMediaContent(
                        media = media,
                        colorFilter = colorFilter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                    )
                }

                // Radiology Brightness / Contrast M3 Slider Bar
                Surface(
                    color = Color(0xFF141B1B),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.LightMode, contentDescription = null, tint = Color(0xFF80D5D4), modifier = Modifier.size(20.dp))
                            Text("Brightness", style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.width(72.dp))
                            Slider(
                                value = brightness,
                                onValueChange = { brightness = it },
                                valueRange = -70f..70f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.Contrast, contentDescription = null, tint = Color(0xFF80D5D4), modifier = Modifier.size(20.dp))
                            Text("Contrast", style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.width(72.dp))
                            Slider(
                                value = contrast,
                                onValueChange = { contrast = it },
                                valueRange = 0.6f..1.8f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
