package com.fgcam.app

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.fgcam.app.ui.theme.FgCamBackground
import com.fgcam.app.ui.theme.FgCamTextPrimary
import com.fgcam.app.ui.theme.FgCamTextSecondary
import com.fgcam.app.ui.theme.FgCamTypography

/** Layar penuh yang menampilkan error saat UI gagal dibangun. Bisa disalin. */
@Composable
fun ErrorScreen(error: Throwable, onClose: () -> Unit) {
    val context = LocalContext.current
    val report = buildString {
        append("FGCAM gagal dibuka\n\n")
        append(error.javaClass.name).append(": ").append(error.message ?: "-").append("\n\n")
        append(error.stackTraceToString())
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FgCamBackground)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = "FGCAM gagal dibuka", style = FgCamTypography.titleSmall, color = FgCamTextPrimary)
        Text(
            text = "${error.javaClass.simpleName}: ${error.message ?: "-"}",
            style = FgCamTypography.bodyMedium,
            color = Color(0xFFE57373)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Text(text = error.stackTraceToString(), style = FgCamTypography.labelSmall, color = FgCamTextSecondary)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = {
                context.getSystemService(ClipboardManager::class.java)
                    ?.setPrimaryClip(ClipData.newPlainText("FGCAM error", report))
            }) { Text("Salin laporan", color = FgCamTextPrimary) }
            TextButton(onClick = onClose) { Text("Tutup", color = Color(0xFF7AB8F5)) }
        }
    }
}

/**
 * Membungkus UI utama. Jika composable di dalamnya melempar exception, tampilkan
 * ErrorScreen dan catat ke log, alih-alih aplikasi langsung mati.
 */
@Composable
fun SafeHost(content: @Composable () -> Unit) {
    var error by remember { mutableStateOf<Throwable?>(null) }
    val e = error
    if (e != null) {
        ErrorScreen(error = e, onClose = { error = null })
    } else {
        try {
            content()
        } catch (t: Throwable) {
            CrashLogger.recordError(LocalContext.current, t)
            error = t
        }
    }
}
