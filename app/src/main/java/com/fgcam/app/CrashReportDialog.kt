package com.fgcam.app

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.fgcam.app.ui.theme.FgCamCharcoal
import com.fgcam.app.ui.theme.FgCamTextPrimary
import com.fgcam.app.ui.theme.FgCamTextSecondary
import com.fgcam.app.ui.theme.FgCamTypography

/** Menampilkan log crash terakhir di layar, dengan tombol salin. Tidak perlu PC atau izin file. */
@Composable
fun CrashReportDialog(text: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FgCamCharcoal,
        title = {
            Text("FGCAM berhenti tak terduga", style = FgCamTypography.titleSmall, color = FgCamTextPrimary)
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(end = 4.dp)) {
                Text(text = text, style = FgCamTypography.labelSmall, color = FgCamTextSecondary)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cm = context.getSystemService(ClipboardManager::class.java)
                cm?.setPrimaryClip(ClipData.newPlainText("FGCAM log", text))
            }) { Text("Salin", color = FgCamTextPrimary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup", color = Color(0xFF7AB8F5)) }
        }
    )
}
