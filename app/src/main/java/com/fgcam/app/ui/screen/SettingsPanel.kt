package com.fgcam.app.ui.screen

import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.automirrored.filled.ArrowBack

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.navigationBarsPadding
import com.fgcam.app.R
import com.fgcam.app.domain.model.CameraSettings
import com.fgcam.app.domain.model.Lut
import com.fgcam.app.domain.model.NoiseLevel
import com.fgcam.app.domain.model.Preset
import com.fgcam.app.domain.model.VideoBitrate
import com.fgcam.app.ui.components.FeatureSliderTile
import com.fgcam.app.ui.components.FeatureTile
import com.fgcam.app.ui.components.GlassButton
import com.fgcam.app.ui.components.liquidGlass
import com.fgcam.app.ui.components.SectionHeader
import com.fgcam.app.ui.theme.FgCamAccent
import com.fgcam.app.ui.theme.FgCamBackground
import com.fgcam.app.ui.theme.FgCamTextPrimary
import com.fgcam.app.ui.theme.FgCamTextSecondary
import com.fgcam.app.ui.theme.FgCamTypography
import kotlin.math.roundToInt
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.foundation.layout.size
import com.fgcam.app.ui.components.glassPressable

@Composable
fun SettingsPanel(
    settings: CameraSettings,
    luts: List<Lut>,
    presets: List<Preset>,
    onClose: () -> Unit,
    onToggleHdrUltra: (Boolean) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onCycleGrid: () -> Unit,
    onCycleFlash: () -> Unit = {},
    onCycleAspectRatio: () -> Unit = {},
    onCycleVideoResolution: () -> Unit,
    onCycleTimer: () -> Unit,
    onCyclePhotoSize: () -> Unit,
    onToggleAudio: (Boolean) -> Unit,
    onToggleEis: (Boolean) -> Unit,
    onToggleOis: (Boolean) -> Unit,
    onSharpeningChange: (Float) -> Unit,
    onCameraSharpnessChange: (Float) -> Unit,
    onNoiseReductionChange: (NoiseLevel) -> Unit,
    onToggleWalkStab: (Boolean) -> Unit,
    onWalkStabIntensityChange: (Float) -> Unit,
    onToggleAntiShake: (Boolean) -> Unit,
    onAntiShakeIntensityChange: (Float) -> Unit,
    onBitrateChange: (VideoBitrate) -> Unit,
    onToggle10BitHdr: (Boolean) -> Unit,
    onToggleLog: (Boolean) -> Unit,
    onToggleGlassFrame: (Boolean) -> Unit,
    onTogglePeaking: (Boolean) -> Unit,
    onSetVideoFps: (Int) -> Unit,
    onSetExposureEv: (Float) -> Unit,
    onApplyLook: () -> Unit,
    onClarityChange: (Float) -> Unit,
    onToggleSmooth: (Boolean) -> Unit,
    onSmoothIntensityChange: (Float) -> Unit,
    onContrastChange: (Float) -> Unit,
    onToggleLive: (Boolean) -> Unit,
    onSetLiveSeconds: (Int) -> Unit,
    onToggleAiBokeh: (Boolean) -> Unit,
    onBokehStrength: (Float) -> Unit,
    onSetStabilization: (com.fgcam.app.domain.model.StabilizationMode) -> Unit,
    onApplyDeviceProfile: () -> Unit,
    onSelectLut: (Lut) -> Unit,
    onLutIntensityChange: (Float) -> Unit,
    onRequestImportLut: () -> Unit,
    onApplyPreset: (Preset) -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        stringResource(id = R.string.tab_camera),
        stringResource(id = R.string.tab_video),
        stringResource(id = R.string.tab_photo),
        stringResource(id = R.string.tab_lut),
        stringResource(id = R.string.tab_preset)
    )
    var customPresetName by remember { mutableStateOf("") }
    val fullWidth: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

    val panelShape = RoundedCornerShape(28.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight(0.88f)
            .shadow(24.dp, panelShape, clip = false)
            .clip(panelShape)
            // Opaque dark glass base: camera controls must never bleed through the sheet.
            .background(Color(0xF20F141E), panelShape)
            .border(1.dp, Color(0x66FFFFFF), panelShape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Navigasi kembali",
                    tint = FgCamAccent
                )
            }
            Text(
                text = "ALAT",
                style = FgCamTypography.titleSmall,
                color = FgCamTextPrimary
            )
            Box(modifier = Modifier.width(48.dp))
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(tabs.indices.toList()) { idx ->
                GlassButton(
                    text = tabs[idx],
                    active = selectedTab == idx,
                    onClick = { selectedTab = idx }
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 20.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item(span = fullWidth) { SectionHeader(text = "Kamera") }
                    item {
                        FeatureTile(
                            title = "Resolusi video",
                            description = "Kualitas video sesuai dukungan perangkat.",
                            status = settings.videoResolution.label,
                            active = true,
                            onClick = onCycleVideoResolution
                        )
                    }
                    item {
                        FeatureTile(
                            title = "Resolusi foto",
                            description = "Ukuran JPEG kamera belakang.",
                            status = if (settings.photoSize.isBlank()) "OTOMATIS" else settings.photoSize.replace("x", " × "),
                            active = settings.photoSize.isNotBlank(),
                            onClick = onCyclePhotoSize
                        )
                    }
                    item(span = fullWidth) {
                        Column(
                            modifier = Modifier.fillMaxWidth().liquidGlass(cornerRadius = 20.dp, activeGlow = true).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Frame per detik", style = FgCamTypography.labelMedium, color = FgCamTextPrimary)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color(0xE61B2430))
                                    .border(1.dp, Color(0x44777777), RoundedCornerShape(18.dp))
                                    .padding(5.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(24, 30, 60).forEach { fps ->
                                    GlassButton(
                                        text = "$fps FPS",
                                        active = settings.videoFps == fps,
                                        onClick = { onSetVideoFps(fps) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                    item(span = fullWidth) {
                        Column(
                            modifier = Modifier.fillMaxWidth().liquidGlass(cornerRadius = 24.dp).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Pengaturan Cepat",
                                style = FgCamTypography.labelMedium,
                                color = FgCamTextPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                QuickRoundTool(
                                    icon = Icons.Filled.FlashOn,
                                    label = settings.flashMode.label,
                                    active = settings.flashMode.name != "OFF",
                                    onClick = onCycleFlash
                                )
                                QuickRoundTool(
                                    icon = Icons.Filled.Timer,
                                    label = settings.timerSeconds.label,
                                    active = settings.timerSeconds.seconds > 0,
                                    onClick = onCycleTimer
                                )
                                QuickRoundTool(
                                    icon = Icons.Filled.GridOn,
                                    label = settings.gridStyle.label,
                                    active = settings.gridStyle != com.fgcam.app.domain.model.GridStyle.OFF,
                                    onClick = onCycleGrid
                                )
                                QuickRoundTool(
                                    icon = Icons.Filled.AspectRatio,
                                    label = settings.aspectRatio.label,
                                    active = false,
                                    onClick = onCycleAspectRatio
                                )
                            }
                        }
                    }
                    item {
                        FeatureTile(
                            title = "Timer",
                            description = "Tunda jepretan setelah tombol ditekan.",
                            status = settings.timerSeconds.label,
                            active = settings.timerSeconds != com.fgcam.app.domain.model.TimerSeconds.OFF,
                            onClick = onCycleTimer
                        )
                    }
                    item {
                        FeatureTile(
                            title = "Foto Live",
                            description = "Simpan video singkat pendamping foto.",
                            status = if (settings.liveEnabled) "AKTIF" else "NONAKTIF",
                            active = settings.liveEnabled,
                            onClick = { onToggleLive(!settings.liveEnabled) }
                        )
                    }
                    item {
                        FeatureTile(
                            title = "Grid",
                            description = "Garis bantu komposisi 3x3, 4x4, atau silang.",
                            status = settings.gridStyle.label,
                            active = settings.gridStyle != com.fgcam.app.domain.model.GridStyle.OFF,
                            onClick = onCycleGrid
                        )
                    }
                    item(span = fullWidth) {
                        Column(
                            modifier = Modifier.fillMaxWidth().liquidGlass(cornerRadius = 20.dp, activeGlow = true).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SectionHeader(text = "Stabilisasi")
                            Text(
                                text = "Pilih karakter stabilisasi sesuai gerakan dan kemampuan perangkat.",
                                style = FgCamTypography.labelSmall,
                                color = FgCamTextSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val current = com.fgcam.app.domain.model.StabilizationMode.detect(settings)
                                com.fgcam.app.domain.model.StabilizationMode.values().forEach { mode ->
                                    GlassButton(text = mode.label, active = current == mode, onClick = { onSetStabilization(mode) })
                                }
                            }
                        }
                    }
                    item(span = fullWidth) {
                        FeatureTile(
                            title = "HDR Ultra",
                            description = "Menggabungkan beberapa exposure untuk detail area terang dan gelap.",
                            status = if (settings.hdrUltraEnabled) "AKTIF" else "NONAKTIF",
                            active = settings.hdrUltraEnabled,
                            onClick = { onToggleHdrUltra(!settings.hdrUltraEnabled) }
                        )
                    }
                    item {
                        FeatureTile(
                            title = "Getaran tombol",
                            description = "Getaran halus saat shutter ditekan.",
                            status = if (settings.hapticEnabled) "AKTIF" else "NONAKTIF",
                            active = settings.hapticEnabled,
                            onClick = { onToggleHaptic(!settings.hapticEnabled) }
                        )
                    }
                    item {
                        FeatureTile(
                            title = "Rekam audio",
                            description = "Rekam suara bersama video.",
                            status = if (settings.audioRecordingEnabled) "AKTIF" else "NONAKTIF",
                            active = settings.audioRecordingEnabled,
                            onClick = { onToggleAudio(!settings.audioRecordingEnabled) }
                        )
                    }
                    item {
                        FeatureTile(
                            title = "Stabilizer EIS",
                            description = "Stabilisasi digital untuk mengurangi guncangan.",
                            status = if (settings.eisEnabled) "AKTIF" else "NONAKTIF",
                            active = settings.eisEnabled,
                            onClick = { onToggleEis(!settings.eisEnabled) }
                        )
                    }
                    item {
                        FeatureTile(
                            title = "Stabilizer OIS",
                            description = "Stabilisasi optik jika lensa mendukung.",
                            status = if (settings.oisEnabled) "AKTIF" else "NONAKTIF",
                            active = settings.oisEnabled,
                            onClick = { onToggleOis(!settings.oisEnabled) }
                        )
                    }
                    item {
                        FeatureTile(
                            title = "Walking Stabilization",
                            description = "Meredam guncangan saat berjalan.",
                            status = if (settings.walkingStabilizationEnabled) "AKTIF" else "NONAKTIF",
                            active = settings.walkingStabilizationEnabled,
                            onClick = { onToggleWalkStab(!settings.walkingStabilizationEnabled) }
                        )
                    }
                    item(span = fullWidth) {
                        FeatureSliderTile(
                            label = "Walking Stabilizer Intensity",
                            hint = "Kekuatan peredaman saat berjalan.",
                            valueText = "${(settings.walkingStabilizationIntensity * 100).roundToInt()}%",
                            value = settings.walkingStabilizationIntensity,
                            onValueChange = onWalkStabIntensityChange
                        )
                    }
                    item {
                        FeatureTile(
                            title = "Anti-Shake",
                            description = "Mengurangi getaran tangan saat memotret.",
                            status = if (settings.antiShakeEnabled) "AKTIF" else "NONAKTIF",
                            active = settings.antiShakeEnabled,
                            onClick = { onToggleAntiShake(!settings.antiShakeEnabled) }
                        )
                    }
                    item(span = fullWidth) {
                        FeatureSliderTile(
                            label = "Anti-Shake Intensity",
                            hint = "Kekuatan pengurangan getaran tangan.",
                            valueText = "${(settings.antiShakeIntensity * 100).roundToInt()}%",
                            value = settings.antiShakeIntensity,
                            onValueChange = onAntiShakeIntensityChange
                        )
                    }
                    item {
                        FeatureTile(
                            title = "Peaking fokus",
                            description = "Menandai tepi tajam untuk fokus manual.",
                            status = if (settings.peakingEnabled) "AKTIF" else "NONAKTIF",
                            active = settings.peakingEnabled,
                            onClick = { onTogglePeaking(!settings.peakingEnabled) }
                        )
                    }
                    item(span = fullWidth) {
                        FeatureSliderTile(
                            label = "Kompensasi EV",
                            hint = "Membuat gambar lebih terang (+) atau lebih gelap (−).",
                            valueText = String.format("%+.1f EV", settings.exposureEv),
                            value = settings.exposureEv,
                            valueRange = -2f..2f,
                            onValueChange = onSetExposureEv
                        )
                    }
                }
                1 -> {
                                        item(span = fullWidth) {
                        Text(
                            text = "Bitrate video: makin tinggi makin tajam, tapi file makin besar.",
                            style = FgCamTypography.labelSmall,
                            color = FgCamTextSecondary
                        )
                    }
item(span = fullWidth) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            VideoBitrate.entries.forEach { br ->
                                GlassButton(
                                    text = "${br.mbps}M (~${br.estimatedMbPerMinute}MB/m)",
                                    active = settings.videoBitrate == br,
                                    onClick = { onBitrateChange(br) }
                                )
                            }
                        }
                    }
                    item {
                        FeatureTile(
                            title = "10-bit HDR Video",
                            description = "Video 10-bit HDR: warna lebih luas, file lebih besar.",

                            status = if (settings.hdr10BitVideoEnabled) "10-BIT HDR" else "8-BIT",
                            active = settings.hdr10BitVideoEnabled,
                            onClick = { onToggle10BitHdr(!settings.hdr10BitVideoEnabled) }
                        )
                    }
                    item {
                        FeatureTile(
                            title = "LOG Profile",
                            description = "Profil LOG untuk diedit: gambar datar, tone lebih fleksibel.",

                            status = if (settings.logProfileEnabled) "AKTIF" else "NONAKTIF",
                            active = settings.logProfileEnabled,
                            onClick = { onToggleLog(!settings.logProfileEnabled) }
                        )
                    }
                    item {
                        FeatureTile(
                            title = "Bingkai kaca",
                            description = "Membungkus foto dengan bingkai kaca saat disimpan.",

                            status = if (settings.glassFrameEnabled) "AKTIF" else "NONAKTIF",
                            active = settings.glassFrameEnabled,
                            onClick = { onToggleGlassFrame(!settings.glassFrameEnabled) }
                        )
                    }
                }
                2 -> {
                    item {
                        FeatureTile(
                            title = "Full Smooth",
                            description = "Menghaluskan noise/tekstur secara ringan pada foto tersimpan sambil menjaga tepi. Tidak mengubah preview langsung.",
                            active = settings.smoothEnabled,
                            onClick = { onToggleSmooth(!settings.smoothEnabled) },
                            status = if (settings.smoothEnabled) "AKTIF" else "NONAKTIF"
                        )
                    }
                    item(span = fullWidth) {
                        FeatureSliderTile(
                            label = "Smooth Intensity",
                            hint = "Atur kelembutan seluruh foto. Nilai tinggi memberi efek lebih kuat.",
                            valueText = "${(settings.smoothIntensity * 100).roundToInt()}%",
                            value = settings.smoothIntensity,
                            onValueChange = onSmoothIntensityChange
                        )
                    }
                    item {
                        val modelReady = com.fgcam.app.processing.DepthBokeh.isAvailable()
                        FeatureTile(
                            title = "Bokeh AI (latar buram)",
                            description = if (modelReady) {
                                "Peta kedalaman AI dipakai saat foto disimpan. Kamera juga dapat memakai Bokeh bawaan perangkat jika didukung."
                            } else {
                                "Model depth AI belum disertakan; saat perangkat mendukung, gunakan efek Bokeh bawaan CameraX sebagai fallback."
                            },
                            active = settings.aiBokehEnabled,
                            onClick = { onToggleAiBokeh(!settings.aiBokehEnabled) },
                            status = if (settings.aiBokehEnabled) {
                                if (modelReady) "AI AKTIF" else "AKTIF · FALLBACK PERANGKAT"
                            } else "NONAKTIF"
                        )
                    }
                    item(span = fullWidth) {
                        FeatureSliderTile(
                            label = "Kekuatan Bokeh",
                            valueText = "${(settings.bokehStrength * 100).roundToInt()}%",
                            value = settings.bokehStrength,
                            onValueChange = onBokehStrength,
                            hint = "Seberapa buram latar di luar objek fokus."
                        )
                    }
                    item(span = fullWidth) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(3, 6, 10).forEach { sec ->
                                GlassButton(
                                    text = "$sec DETIK",
                                    active = settings.liveSeconds == sec,
                                    onClick = { onSetLiveSeconds(sec) }
                                )
                            }
                        }
                    }
                    item(span = fullWidth) {
                        FeatureSliderTile(
                            label = "Adaptive Sharpening",
                            hint = "Menajamkan tepi. Terlalu tinggi bisa muncul halo.",
                            valueText = "${(settings.sharpeningAmount * 100).roundToInt()}%",
                            value = settings.sharpeningAmount,
                            onValueChange = onSharpeningChange
                        )
                    }
                    item(span = fullWidth) {
                        FeatureSliderTile(
                            label = "Ketajaman Camera",
                            hint = "Ketajaman tambahan yang digabung dengan sharpening untuk memperjelas tepi objek.",
                            valueText = "${(settings.cameraSharpness * 100).roundToInt()}%",
                            value = settings.cameraSharpness,
                            onValueChange = onCameraSharpnessChange
                        )
                    }
                    item(span = fullWidth) {
                        FeatureSliderTile(
                            label = "Kejernihan",
                            valueText = "${(settings.clarityAmount * 100).roundToInt()}%",
                            value = settings.clarityAmount,
                            onValueChange = onClarityChange,
                            hint = "Kontras lokal: detail sedang tampak lebih jelas tanpa halo kuat."
                        )
                    }
                    item(span = fullWidth) {
                        FeatureSliderTile(
                            label = "Kontras",
                            valueText = "${(settings.contrastAmount * 100).roundToInt()}%",
                            value = settings.contrastAmount,
                            valueRange = -1f..1f,
                            onValueChange = onContrastChange,
                            hint = "Selisih terang dan gelap. Naikkan untuk lebih tegas, turunkan untuk lebih datar."
                        )
                    }
                                        item(span = fullWidth) {
                        Text(
                            text = "Noise reduction: meredam bintik, tapi detail ikut berkurang.",
                            style = FgCamTypography.labelSmall,
                            color = FgCamTextSecondary
                        )
                    }
item(span = fullWidth) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NoiseLevel.entries.forEach { level ->
                                GlassButton(
                                    text = "NR ${level.label}",
                                    active = settings.noiseReduction == level,
                                    onClick = { onNoiseReductionChange(level) }
                                )
                            }
                        }
                    }
                                    }
                3 -> {
                                        item(span = fullWidth) {
                        Text(
                            text = "Tambah file LUT .cube sendiri untuk gaya warna kustom.",
                            style = FgCamTypography.labelSmall,
                            color = FgCamTextSecondary
                        )
                    }
item(span = fullWidth) {
                        GlassButton(
                            text = "IMPORT .CUBE LUT",
                            active = false,
                            onClick = onRequestImportLut
                        )
                    }
                    item(span = fullWidth) {
                        FeatureSliderTile(
                            label = "LUT Intensity",
                            hint = "Seberapa kuat gaya warna LUT diterapkan.",
                            valueText = "${(settings.lutIntensity * 100).roundToInt()}%",
                            value = settings.lutIntensity,
                            onValueChange = onLutIntensityChange
                        )
                    }
                    gridItems(items = luts, key = { it.id }) { lut ->
                        FeatureTile(
                            title = "${lut.name} (${lut.cubeSize}³)",
                            description = "Gaya warna yang diterapkan ke gambar.",

                            status = if (lut.isBuiltIn) "BAWAAN" else "KUSTOM",
                            active = settings.activeLutId == lut.id && settings.lutEnabled,
                            onClick = { onSelectLut(lut) }
                        )
                    }
                }
                4 -> {
                                        item(span = fullWidth) {
                        Text(
                            text = "Simpan pengaturan saat ini sebagai preset baru.",
                            style = FgCamTypography.labelSmall,
                            color = FgCamTextSecondary
                        )
                    }
item(span = fullWidth) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = customPresetName,
                                onValueChange = { customPresetName = it },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                label = { Text("Nama Preset", style = FgCamTypography.labelSmall) }
                            )
                            Button(
                                onClick = {
                                    onSaveCustomPreset(customPresetName.ifBlank { "Custom" })
                                    customPresetName = ""
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FgCamAccent,
                                    contentColor = FgCamBackground
                                )
                            ) {
                                Text("SIMPAN", style = FgCamTypography.labelSmall)
                            }
                        }
                    }
                    item(span = fullWidth) {
                        FeatureTile(
                            title = "Gaya iPhone (netral)",
                            description = "Warna lebih natural, detail lembut",
                            active = false,
                            onClick = onApplyLook
                        )
                    }
                    item(span = fullWidth) {
                        FeatureTile(
                            title = "Profil perangkat",
                            description = "Sesuaikan default untuk HP ini",
                            active = false,
                            onClick = onApplyDeviceProfile
                        )
                    }
                    presets.forEach { preset ->
                        item(span = fullWidth) {
                            FeatureTile(
                                title = "${preset.name}${if (preset.isBuiltIn) "" else " [CUSTOM]"}",
                                description = "Ganti pengaturan ke kombinasi preset ini.",
                                active = false,
                                onClick = { onApplyPreset(preset) }
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun QuickRoundTool(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .glassPressable(cornerRadius = 26.dp, active = active, growOnActive = false, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) FgCamTextPrimary else FgCamTextSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = label,
            style = FgCamTypography.labelSmall,
            color = if (active) FgCamTextPrimary else FgCamTextSecondary
        )
    }
}
