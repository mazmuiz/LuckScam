package com.fgcam.app.ui.screen

import android.content.ContentUris
import androidx.activity.compose.BackHandler
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.rememberAsyncImagePainter
import com.fgcam.app.domain.model.DeviceTier
import com.fgcam.app.domain.model.Lut
import com.fgcam.app.processing.BitmapPool
import com.fgcam.app.processing.LutApplier
import com.fgcam.app.ui.components.GlassButton
import com.fgcam.app.ui.theme.FgCamCharcoal
import com.fgcam.app.ui.theme.FgCamTextPrimary
import com.fgcam.app.ui.theme.FgCamTextSecondary
import com.fgcam.app.ui.theme.FgCamTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pratinjau media. Foto Live diputar selama layar ditekan dan kembali ke foto diam
 * saat sentuhan dilepas. Video diputar langsung. Berbagi hanya mengirim media utama.
 */
@Composable
fun LutPreviewContent(
    uri: String,
    lut: Lut?,
    intensity: Float,
    onClose: () -> Unit,
    isVideo: Boolean = false,
    info: String = "",
    onShare: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    val context = LocalContext.current
    var showLut by remember { mutableStateOf(lut != null && !isVideo) }
    var showLive by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    BackHandler { if (confirmDelete) confirmDelete = false else onClose() }
    val applier = remember { LutApplier(context.applicationContext, BitmapPool()) }
    val videoRef = remember { mutableStateOf<VideoView?>(null) }

    val clipUri by produceState<String?>(initialValue = null, uri, isVideo) {
        value = if (isVideo) null else withContext(Dispatchers.IO) { findLiveClip(context, uri) }
    }

    val lutBitmap by produceState<Bitmap?>(initialValue = null, uri, lut, intensity, showLut) {
        value = null
        if (showLut && lut != null && !isVideo) {
            val src = withContext(Dispatchers.IO) { decodePreview(context, uri) }
            if (src != null) {
                value = applier.apply(src, lut, intensity, DeviceTier.STANDARD)
            }
        }
    }

    // Hentikan pemutaran saat Live dilepas atau layar ditutup.
    LaunchedEffect(showLive) {
        if (!showLive) videoRef.value?.stopPlayback()
    }
    DisposableEffect(Unit) {
        onDispose { videoRef.value?.stopPlayback() }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = FgCamCharcoal,
            title = { Text("Hapus media?", style = FgCamTypography.titleSmall, color = FgCamTextPrimary) },
            text = {
                Text(
                    text = if (clipUri != null) {
                        "Foto dan video pendamping Live akan dihapus permanen."
                    } else {
                        "Media ini akan dihapus permanen."
                    },
                    style = FgCamTypography.bodyMedium,
                    color = FgCamTextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("Hapus", color = Color(0xFFE57373)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Batal", color = FgCamTextPrimary)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isVideo) {
                GlassButton(text = "Asli", active = !showLut, onClick = { showLut = false })
                GlassButton(
                    text = "+ LUT",
                    active = showLut && lut != null,
                    onClick = { if (lut != null) showLut = true }
                )
            }
            GlassButton(text = "Bagikan", active = false, onClick = onShare)
            GlassButton(text = "Hapus", active = false, onClick = { confirmDelete = true })
            GlassButton(text = "Navigasi", active = false, onClick = onClose)
        }

        // Area media. Foto Live: tekan dan tahan untuk memutar klip pendamping.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(clipUri, isVideo) {
                    if (!isVideo && clipUri != null) {
                        detectTapGestures(
                            onPress = {
                                showLive = true
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    showLive = false
                                }
                            }
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val shown = lutBitmap
            val clip = clipUri
            when {
                isVideo -> AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setVideoURI(Uri.parse(uri))
                            setOnPreparedListener { player ->
                                player.isLooping = true
                                start()
                            }
                            videoRef.value = this
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                showLive && clip != null -> AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setVideoURI(Uri.parse(clip))
                            setOnPreparedListener { player ->
                                player.isLooping = true
                                start()
                            }
                            videoRef.value = this
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                showLut && lut != null && shown != null -> Image(
                    bitmap = shown.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                else -> Image(
                    painter = rememberAsyncImagePainter(model = uri),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = when {
                isVideo -> "Video"
                clipUri != null -> "Foto Live. Tahan layar untuk memutar gerakan."
                showLut && lut != null -> "LUT: ${lut.name} (${(intensity * 100).toInt()}%)"
                else -> "Foto"
            },
            style = FgCamTypography.labelSmall,
            color = FgCamTextSecondary
        )
        if (info.isNotBlank()) {
            Text(
                text = info,
                style = FgCamTypography.labelSmall,
                color = FgCamTextSecondary
            )
        }
    }
}

/** Decode versi kecil agar pratinjau ringan di HP RAM kecil. */
private fun decodePreview(context: Context, uri: String): Bitmap? = runCatching {
    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
    context.contentResolver.openInputStream(Uri.parse(uri))?.use { stream ->
        BitmapFactory.decodeStream(stream, null, opts)
    }
}.getOrNull()

/** Cari klip live yang berpasangan dengan foto (nama dasar sama). */
internal fun findLiveClip(context: Context, photoUri: String): String? = runCatching {
    val photo = Uri.parse(photoUri)
    val displayName = context.contentResolver.query(
        photo, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null
    )?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: return@runCatching null
    if (!displayName.startsWith("FGCAM_LIVE_") || !displayName.endsWith(".jpg")) return@runCatching null
    val clipName = displayName.removeSuffix(".jpg") + ".mp4"
    context.contentResolver.query(
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
        arrayOf(MediaStore.Video.Media._ID),
        "${MediaStore.Video.Media.DISPLAY_NAME} = ?",
        arrayOf(clipName),
        null
    )?.use { c ->
        if (c.moveToFirst()) {
            ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, c.getLong(0)).toString()
        } else {
            null
        }
    }
}.getOrNull()
