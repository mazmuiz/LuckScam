package com.fgcam.app.ui.screen

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.foundation.Image
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.fgcam.app.ui.components.GlassButton
import com.fgcam.app.ui.components.liquidGlass
import com.fgcam.app.ui.components.glassPressable
import com.fgcam.app.ui.theme.FgCamAccent
import com.fgcam.app.ui.theme.FgCamBackground
import com.fgcam.app.ui.theme.FgCamTextPrimary
import com.fgcam.app.ui.theme.FgCamTextSecondary
import com.fgcam.app.ui.theme.FgCamTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Satu item galeri: foto, video, atau foto Live (foto utama dengan klip pendamping). */
internal data class GalleryItem(
    val uri: String,
    val displayName: String,
    val isVideo: Boolean,
    val isLive: Boolean,
    val dateAdded: Long,
    val info: String
)

/** Filter jenis media. */
private enum class MediaFilter(val label: String) {
    ALL("Semua"), PHOTO("Foto"), VIDEO("Video"), LIVE("Live")
}

private const val LIVE_PREFIX = "FGCAM_LIVE_"
private const val MAX_ITEMS = 200

@Composable
fun GalleryScreen(
    onClose: () -> Unit,
    activeLut: com.fgcam.app.domain.model.Lut? = null,
    lutIntensity: Float = 0.8f,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf(MediaFilter.ALL) }
    var selected by remember { mutableStateOf<GalleryItem?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }

    BackHandler {
        if (selected != null) selected = null else onClose()
    }

    val allItems by produceState(initialValue = emptyList<GalleryItem>(), refreshKey) {
        value = withContext(Dispatchers.IO) { queryMedia(context) }
    }
    val shownItems = remember(allItems, filter) {
        when (filter) {
            MediaFilter.ALL -> allItems
            MediaFilter.PHOTO -> allItems.filter { !it.isVideo }
            MediaFilter.VIDEO -> allItems.filter { it.isVideo }
            MediaFilter.LIVE -> allItems.filter { it.isLive }
        }
    }

    selected?.let { item ->
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { selected = null },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            LutPreviewContent(
                uri = item.uri,
                lut = activeLut,
                intensity = lutIntensity,
                isVideo = item.isVideo,
                info = item.info,
                onClose = { selected = null },
                onShare = { shareMedia(context, item) },
                onDelete = {
                    val ok = deleteMedia(context, item)
                    message = if (ok) "Media dihapus" else "Gagal menghapus media"
                    selected = null
                    refreshKey++
                }
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FgCamBackground)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = "Galeri", style = FgCamTypography.titleSmall, color = FgCamTextPrimary)
                Text(
                    text = "${allItems.size} media PHOTONIX",
                    style = FgCamTypography.labelSmall,
                    color = FgCamTextSecondary
                )
            }
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Navigasi kembali",
                    tint = FgCamTextPrimary
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MediaFilter.entries.forEach { f ->
                GlassButton(
                    text = f.label,
                    active = filter == f,
                    onClick = { filter = f }
                )
            }
        }

        message?.let {
            Text(text = it, style = FgCamTypography.labelSmall, color = FgCamAccent)
        }

        if (shownItems.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Belum ada media di filter ini",
                    style = FgCamTypography.bodyMedium,
                    color = FgCamTextSecondary
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(items = shownItems, key = { it.uri }) { item ->
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .glassPressable(cornerRadius = 14.dp) { selected = item }
                    ) {
                        if (item.isVideo) {
                            // Video tidak di-decode sebagai thumbnail; ditandai dengan label.
                            Text(
                                text = "VIDEO",
                                style = FgCamTypography.labelSmall,
                                color = FgCamTextSecondary,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else {
                            Image(
                                painter = rememberAsyncImagePainter(model = item.uri),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (item.isLive) {
                            Text(
                                text = "LIVE",
                                style = FgCamTypography.labelSmall,
                                color = FgCamAccent,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp)
                                    .liquidGlass(cornerRadius = 6.dp)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Ambil foto dan video FGCAM. Klip pendamping Live disembunyikan dari daftar video. */
private fun queryMedia(context: Context): List<GalleryItem> {
    val result = mutableListOf<GalleryItem>()
    val imageCols = arrayOf(
        MediaStore.MediaColumns._ID,
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.DATE_ADDED,
        MediaStore.MediaColumns.WIDTH,
        MediaStore.MediaColumns.HEIGHT,
        MediaStore.MediaColumns.SIZE
    )
    val videoCols = imageCols + MediaStore.Video.Media.DURATION
    context.contentResolver.query(
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI, imageCols, null, null,
        "${MediaStore.MediaColumns.DATE_ADDED} DESC"
    )?.use { c ->
        while (c.moveToNext() && result.size < MAX_ITEMS) {
            val name = c.getString(1).orEmpty()
            val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, c.getLong(0))
            val dateAdded = c.getLong(2)
            result.add(
                GalleryItem(
                    uri = uri.toString(),
                    displayName = name,
                    isVideo = false,
                    isLive = name.startsWith(LIVE_PREFIX),
                    dateAdded = dateAdded,
                    info = formatInfo(c.getInt(3), c.getInt(4), c.getLong(5), dateAdded, null)
                )
            )
        }
    }
    context.contentResolver.query(
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI, videoCols, null, null,
        "${MediaStore.MediaColumns.DATE_ADDED} DESC"
    )?.use { c ->
        while (c.moveToNext() && result.size < MAX_ITEMS) {
            val name = c.getString(1).orEmpty()
            if (name.startsWith(LIVE_PREFIX)) continue
            val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, c.getLong(0))
            val dateAdded = c.getLong(2)
            result.add(
                GalleryItem(
                    uri = uri.toString(),
                    displayName = name,
                    isVideo = true,
                    isLive = false,
                    dateAdded = dateAdded,
                    info = formatInfo(c.getInt(3), c.getInt(4), c.getLong(5), dateAdded, c.getLong(6))
                )
            )
        }
    }
    return result.sortedByDescending { it.dateAdded }
}

/** Ringkasan metadata: resolusi, ukuran, tanggal, dan durasi (video). */
private fun formatInfo(width: Int, height: Int, sizeBytes: Long, dateAddedSec: Long, durationMs: Long?): String {
    val parts = mutableListOf<String>()
    if (width > 0 && height > 0) parts.add("${width}×${height}")
    if (sizeBytes > 0) parts.add(String.format(java.util.Locale.US, "%.1f MB", sizeBytes / (1024.0 * 1024.0)))
    if (dateAddedSec > 0) {
        val fmt = java.text.SimpleDateFormat("d MMM yyyy, HH:mm", java.util.Locale("id", "ID"))
        parts.add(fmt.format(java.util.Date(dateAddedSec * 1000L)))
    }
    if (durationMs != null && durationMs > 0) {
        val total = durationMs / 1000
        parts.add(String.format(java.util.Locale.US, "%d:%02d", total / 60, total % 60))
    }
    return parts.joinToString(" · ")
}

/** Bagikan hanya media utama. Klip pendamping Live tidak ikut dikirim. */
private fun shareMedia(context: Context, item: GalleryItem) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = if (item.isVideo) "video/*" else "image/*"
        putExtra(Intent.EXTRA_STREAM, Uri.parse(item.uri))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
        Intent.createChooser(intent, "Bagikan").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

/** Hapus media. Untuk foto Live, klip pendampingnya ikut dihapus. */
private fun deleteMedia(context: Context, item: GalleryItem): Boolean = runCatching {
    context.contentResolver.delete(Uri.parse(item.uri), null, null)
    if (item.isLive) {
        val clipName = item.displayName.removeSuffix(".jpg") + ".mp4"
        context.contentResolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Video.Media._ID),
            "${MediaStore.Video.Media.DISPLAY_NAME} = ?",
            arrayOf(clipName),
            null
        )?.use { c ->
            while (c.moveToNext()) {
                val clip = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, c.getLong(0))
                context.contentResolver.delete(clip, null, null)
            }
        }
    }
    true
}.getOrElse { false }
