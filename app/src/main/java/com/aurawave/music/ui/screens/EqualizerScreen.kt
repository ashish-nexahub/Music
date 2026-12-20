package com.aurawave.music.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aurawave.music.model.AudioTelemetrySnapshot
import com.aurawave.music.model.EqualizerPreset
import com.aurawave.music.model.EqualizerState
import com.aurawave.music.model.ReverbMode
import com.aurawave.music.ui.components.GlassCircularIconButton
import com.aurawave.music.ui.theme.FigmaAmbientBackground
import com.aurawave.music.ui.theme.MonoMetaStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun EqualizerScreen(
    eqState: EqualizerState,
    telemetry: AudioTelemetrySnapshot,
    builtInPresets: List<EqualizerPreset>,
    customPresets: List<EqualizerPreset>,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqualizerPreset) -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onBandLevelChange: (Int, Int) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onLoudnessChange: (Int) -> Unit,
    onReverbChange: (ReverbMode) -> Unit,
    onPreAmpChange: (Float) -> Unit,
    onBalanceChange: (Float) -> Unit,
    onMonoToggle: (Boolean) -> Unit,
    onNormalizeToggle: (Boolean) -> Unit,
    onCrossfadeChange: (Int) -> Unit,
    bottomContentPadding: Dp,
    onClose: (() -> Unit)? = null
) {
    var showSaveDialog by remember { mutableStateOf(false) }

    if (onClose != null) {
        BackHandler(onBack = onClose)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        FigmaAmbientBackground()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            if (onClose != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassCircularIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onClose
                    )
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "MUSIC  /  AUDIO ENGINE",
                            style = MonoMetaStyle,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text("Equalizer & Sound Modes", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, top = 10.dp, end = 16.dp, bottom = bottomContentPadding),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
        // Master DSP Header & Audio Engine Telemetry
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Audiophile Sound Engine", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (eqState.enabled) "Equalizer & DSP Active" else "Bypass / Direct Output",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(checked = eqState.enabled, onCheckedChange = onToggleEnabled)
                    }

                    Spacer(Modifier.height(10.dp))

                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.HighQuality,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${if (telemetry.isFloatPipeline) "32-bit Float" else "16-bit PCM"} • ${telemetry.sampleRateHz / 1000f} kHz",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "Peak: ${String.format(Locale.US, "%.1f", telemetry.peakDb)} dBFS",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // EQ Modes / Presets
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Sound Modes & Presets", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { showSaveDialog = true }) {
                    Icon(Icons.Rounded.BookmarkAdd, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save Custom")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (builtInPresets + customPresets).forEach { preset ->
                    FilterChip(
                        selected = eqState.activePresetId == preset.id,
                        onClick = { onSelectPreset(preset) },
                        label = { Text(preset.name) },
                        trailingIcon = if (preset.isCustom) {
                            {
                                IconButton(
                                    onClick = { onDeleteCustomPreset(preset.id) },
                                    modifier = Modifier.size(18.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, "Delete preset", modifier = Modifier.size(14.dp))
                                }
                            }
                        } else null
                    )
                }
            }
        }

        // Frequency Curve + Graphic Equalizer Bands
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    EqCurvePreview(
                        bandLevelsMb = eqState.bandLevelsMb,
                        minMb = eqState.minLevelMb,
                        maxMb = eqState.maxLevelMb,
                        enabled = eqState.enabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                    )

                    Spacer(Modifier.height(12.dp))

                    val minDb = eqState.minLevelMb / 100f
                    val maxDb = eqState.maxLevelMb / 100f

                    eqState.bandLevelsMb.forEachIndexed { idx, levelMb ->
                        val freqHz = eqState.centerFreqsHz.getOrElse(idx) { 1000 }
                        val freqLabel = if (freqHz >= 1000) {
                            String.format(Locale.US, "%.1f kHz", freqHz / 1000f)
                        } else {
                            "$freqHz Hz"
                        }
                        val dbVal = levelMb / 100f
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = freqLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.width(68.dp)
                            )
                            Slider(
                                value = dbVal,
                                onValueChange = { newDb ->
                                    onBandLevelChange(idx, (newDb * 100f).roundToInt())
                                },
                                valueRange = minDb..maxDb,
                                enabled = eqState.enabled,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = String.format(Locale.US, "%+.1f dB", dbVal),
                                style = MaterialTheme.typography.labelMedium,
                                textAlign = TextAlign.End,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(56.dp)
                            )
                        }
                    }
                }
            }
        }

        // Spatial, Bass & Clarity Effects
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Acoustic Effects & Enhancement", style = MaterialTheme.typography.titleMedium)

                    LabeledSlider(
                        title = "Bass Boost",
                        valueLabel = "${eqState.bassBoostStrength / 10}%",
                        value = eqState.bassBoostStrength.toFloat(),
                        range = 0f..1000f,
                        enabled = eqState.enabled,
                        onValueChange = { onBassBoostChange(it.roundToInt()) }
                    )

                    LabeledSlider(
                        title = "3D Virtualizer / Surround",
                        valueLabel = "${eqState.virtualizerStrength / 10}%",
                        value = eqState.virtualizerStrength.toFloat(),
                        range = 0f..1000f,
                        enabled = eqState.enabled,
                        onValueChange = { onVirtualizerChange(it.roundToInt()) }
                    )

                    LabeledSlider(
                        title = "Loudness & Clarity Gain",
                        valueLabel = "+${String.format(Locale.US, "%.1f", eqState.loudnessGainMb / 100f)} dB",
                        value = eqState.loudnessGainMb.toFloat(),
                        range = 0f..2500f,
                        enabled = eqState.enabled,
                        onValueChange = { onLoudnessChange(it.roundToInt()) }
                    )

                    Text("Studio Reverb Mode", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReverbMode.entries.forEach { mode ->
                            FilterChip(
                                selected = eqState.reverbMode == mode,
                                onClick = { onReverbChange(mode) },
                                enabled = eqState.enabled,
                                label = { Text(mode.label) }
                            )
                        }
                    }
                }
            }
        }

        // Precision Output, Balance, Normalization & Crossfade
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Studio Output & Transitions", style = MaterialTheme.typography.titleMedium)

                    LabeledSlider(
                        title = "Pre-Amp Gain (with Soft Limiter)",
                        valueLabel = String.format(Locale.US, "%+.1f dB", eqState.preAmpDb),
                        value = eqState.preAmpDb,
                        range = -6f..6f,
                        enabled = eqState.enabled,
                        onValueChange = onPreAmpChange
                    )

                    val balLabel = when {
                        eqState.balance < -0.05f -> "L ${(-eqState.balance * 100).roundToInt()}%"
                        eqState.balance > 0.05f -> "R ${(eqState.balance * 100).roundToInt()}%"
                        else -> "Center"
                    }
                    LabeledSlider(
                        title = "Left / Right Channel Balance",
                        valueLabel = balLabel,
                        value = eqState.balance,
                        range = -1f..1f,
                        enabled = eqState.enabled,
                        onValueChange = onBalanceChange
                    )

                    LabeledSlider(
                        title = "Track Transition Crossfade",
                        valueLabel = if (eqState.crossfadeSeconds == 0) "Gapless" else "${eqState.crossfadeSeconds}s",
                        value = eqState.crossfadeSeconds.toFloat(),
                        range = 0f..10f,
                        enabled = true,
                        onValueChange = { onCrossfadeChange(it.roundToInt()) }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Smart Volume Normalization", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Balances loud & quiet tracks automatically",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = eqState.normalizeVolume, onCheckedChange = onNormalizeToggle)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Mono Audio Downmix", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Combines stereo channels for single-earbud listening",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = eqState.monoAudio, onCheckedChange = onMonoToggle)
                    }
                }
            }
        }
        }
        }
    }

    if (showSaveDialog) {
        var presetName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Custom EQ Mode") },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text("Mode Name (e.g., My Headphones)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = presetName.isNotBlank(),
                    onClick = {
                        onSaveCustomPreset(presetName)
                        showSaveDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun LabeledSlider(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(valueLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            enabled = enabled
        )
    }
}

@Composable
private fun EqCurvePreview(
    bandLevelsMb: List<Int>,
    minMb: Int,
    maxMb: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val outline = MaterialTheme.colorScheme.outline

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val midY = h / 2f

        // Zero dB center reference line
        drawLine(
            color = outline.copy(alpha = 0.45f),
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1.5.dp.toPx()
        )

        if (bandLevelsMb.isEmpty()) return@Canvas
        val span = (maxMb - minMb).coerceAtLeast(1).toFloat()
        val points = bandLevelsMb.mapIndexed { idx, lvl ->
            val x = if (bandLevelsMb.size == 1) w / 2f else (idx.toFloat() / (bandLevelsMb.size - 1)) * w
            val norm = ((lvl - minMb) / span).coerceIn(0f, 1f)
            val y = h - (norm * (h - 16f) + 8f)
            Offset(x, y)
        }

        val curvePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.lastIndex) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val cx = (p0.x + p1.x) / 2f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }

        val lineColor = if (enabled) primary else outline
        drawPath(
            path = curvePath,
            brush = Brush.horizontalGradient(listOf(lineColor, if (enabled) secondary else outline)),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        points.forEach { pt ->
            drawCircle(
                color = lineColor,
                radius = 5.dp.toPx(),
                center = pt
            )
        }
    }
}
