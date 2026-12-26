package app.aural.music.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.aural.music.model.EqPreset
import app.aural.music.model.EqState
import app.aural.music.ui.components.AuralDotBadge
import app.aural.music.ui.components.GlassCard
import app.aural.music.ui.components.GlassPill
import app.aural.music.ui.theme.LocalAuralColors
import java.util.Locale

@Composable
fun EqualizerSheet(
    eqState: EqState,
    customPresets: List<EqPreset>,
    normalizationEnabled: Boolean,
    onDismiss: () -> Unit,
    onUpdateEq: ((EqState) -> EqState) -> Unit,
    onApplyPreset: (EqPreset) -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onToggleNormalization: (Boolean) -> Unit
) {
    val colors = LocalAuralColors.current
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetName by remember { mutableStateOf("") }

    val allPresets = remember(customPresets) { EqPreset.BUILT_IN + customPresets }
    val tenLabels = listOf("31", "62", "125", "250", "500", "1K", "2K", "4K", "8K", "16K")
    val fiveLabels = listOf("60", "230", "910", "3.6K", "14K")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (colors.isAmoled) Color(0xFF000000) else if (colors.isDark) Color(0xF512121A) else Color(0xFAFFFFFF)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    AuralDotBadge(
                        text = if (eqState.useTenBands && eqState.tenBandSupported) "10-Band DSP" else "${eqState.hwEqBandCount}-Band AudioFX",
                        isLive = eqState.enabled
                    )
                    Text("Equalizer", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
                }
                Switch(
                    checked = eqState.enabled,
                    onCheckedChange = { on -> onUpdateEq { it.copy(enabled = on) } },
                    colors = SwitchDefaults.colors(checkedTrackColor = colors.accent)
                )
            }

            // Live EQ Frequency Response Curve Card
            GlassCard(
                tinted = eqState.enabled,
                shape = RoundedCornerShape(24.dp),
                padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
            ) {
                EqCurveCanvas(
                    bandsMb = eqState.bandLevelsMb,
                    minMb = eqState.hwMinLevelMb,
                    maxMb = eqState.hwMaxLevelMb,
                    enabled = eqState.enabled,
                    modifier = Modifier.fillMaxWidth().height(92.dp)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassPill("5-Band", selected = !eqState.useTenBands, onClick = { onUpdateEq { it.copy(useTenBands = false) } })
                GlassPill(
                    label = if (eqState.tenBandSupported) "10-Band DSP" else "10-Band",
                    selected = eqState.useTenBands,
                    onClick = { onUpdateEq { it.copy(useTenBands = true) } }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("PRESETS", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    GlassPill("Save", leadingIcon = Icons.Rounded.Add, onClick = { showSaveDialog = true })
                    if (customPresets.any { it.id == eqState.activePresetId }) {
                        IconButton(onClick = { onDeleteCustomPreset(eqState.activePresetId) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete preset", tint = colors.danger, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(allPresets, key = { it.id }) { preset ->
                    GlassPill(preset.name, selected = eqState.activePresetId == preset.id, onClick = { onApplyPreset(preset) })
                }
            }

            GlassCard(shape = RoundedCornerShape(24.dp), padding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (eqState.useTenBands) {
                        tenLabels.forEachIndexed { idx, freq ->
                            val mb = eqState.bandLevelsMb.getOrElse(idx) { 0 }
                            BandRow(
                                label = "${freq}Hz",
                                valueMb = mb,
                                minMb = eqState.hwMinLevelMb,
                                maxMb = eqState.hwMaxLevelMb,
                                enabled = eqState.enabled,
                                onChange = { newMb ->
                                    val next = eqState.bandLevelsMb.toMutableList()
                                    if (idx < next.size) next[idx] = newMb
                                    onUpdateEq { it.copy(activePresetId = "custom", bandLevelsMb = next) }
                                }
                            )
                        }
                    } else {
                        fiveLabels.forEachIndexed { b, freq ->
                            val startIdx = b * 2
                            val mb = ((eqState.bandLevelsMb.getOrElse(startIdx) { 0 } +
                                eqState.bandLevelsMb.getOrElse(startIdx + 1) { 0 }) / 2)
                            BandRow(
                                label = "${freq}Hz",
                                valueMb = mb,
                                minMb = eqState.hwMinLevelMb,
                                maxMb = eqState.hwMaxLevelMb,
                                enabled = eqState.enabled,
                                onChange = { newMb ->
                                    val next = eqState.bandLevelsMb.toMutableList()
                                    next[startIdx] = newMb
                                    next[startIdx + 1] = newMb
                                    onUpdateEq { it.copy(activePresetId = "custom", bandLevelsMb = next) }
                                }
                            )
                        }
                    }
                }
            }

            GlassCard(shape = RoundedCornerShape(24.dp), padding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FxSlider(
                        label = if (eqState.bassSupported) "Bass Boost" else "Bass Boost (unsupported)",
                        valueText = "${eqState.bassBoostStrength / 10}%",
                        value = eqState.bassBoostStrength.toFloat(),
                        range = 0f..1000f,
                        enabled = eqState.enabled,
                        onChange = { v -> onUpdateEq { it.copy(bassBoostStrength = v.toInt()) } }
                    )
                    FxSlider(
                        label = "Treble Control",
                        valueText = String.format(Locale.US, "%+.1f dB", eqState.trebleGainMb / 100f),
                        value = eqState.trebleGainMb.toFloat(),
                        range = -1000f..1000f,
                        enabled = eqState.enabled,
                        onChange = { v -> onUpdateEq { it.copy(trebleGainMb = v.toInt()) } }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Spatial Virtualizer", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(
                                if (eqState.virtualizerSupported) "Wide stereo stage" else "Not reported by device HAL",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary
                            )
                        }
                        Switch(
                            checked = eqState.virtualizerEnabled,
                            onCheckedChange = { on -> onUpdateEq { it.copy(virtualizerEnabled = on) } },
                            colors = SwitchDefaults.colors(checkedTrackColor = colors.accent)
                        )
                    }
                    if (eqState.virtualizerEnabled) {
                        FxSlider(
                            label = "Spatial Width",
                            valueText = "${eqState.virtualizerStrength / 10}%",
                            value = eqState.virtualizerStrength.toFloat(),
                            range = 0f..1000f,
                            enabled = eqState.enabled,
                            onChange = { v -> onUpdateEq { it.copy(virtualizerStrength = v.toInt()) } }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Volume Normalization", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("ReplayGain tags + LoudnessEnhancer", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        }
                        Switch(
                            checked = normalizationEnabled,
                            onCheckedChange = onToggleNormalization,
                            colors = SwitchDefaults.colors(checkedTrackColor = colors.accent)
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = if (colors.isAmoled) Color(0xFF0A0A0E) else if (colors.isDark) Color(0xFF151519) else Color.White,
            title = { Text("Save Custom Preset", color = colors.textPrimary) },
            text = {
                OutlinedTextField(value = presetName, onValueChange = { presetName = it }, label = { Text("Preset name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("Cancel", color = colors.textSecondary) } },
            confirmButton = {
                Button(
                    enabled = presetName.isNotBlank(),
                    onClick = { onSaveCustomPreset(presetName); presetName = ""; showSaveDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                ) { Text("Save") }
            }
        )
    }
}

@Composable
private fun EqCurveCanvas(
    bandsMb: List<Int>,
    minMb: Int,
    maxMb: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalAuralColors.current
    val span = (maxMb - minMb).coerceAtLeast(1).toFloat()
    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        drawLine(colors.divider, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 2f)
        if (bandsMb.size < 2) return@Canvas
        val path = Path()
        val points = bandsMb.mapIndexed { idx, mb ->
            val x = size.width * (idx.toFloat() / (bandsMb.size - 1))
            val norm = ((mb - minMb).toFloat() / span).coerceIn(0f, 1f)
            val y = size.height * (1f - norm)
            Offset(x, y)
        }
        path.moveTo(points.first().x, points.first().y)
        for (i in 0 until points.lastIndex) {
            val p0 = points[i]
            val p1 = points[i + 1]
            val cx = (p0.x + p1.x) / 2f
            path.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
        }
        val activeBrush = Brush.horizontalGradient(
            listOf(
                if (enabled) colors.accent else colors.textTertiary,
                if (enabled) colors.accentSecondary else colors.textTertiary
            )
        )
        drawPath(path = path, brush = activeBrush, style = Stroke(width = 7f, cap = StrokeCap.Round))
        points.forEach { pt ->
            drawCircle(
                color = if (enabled) Color.White else colors.textTertiary,
                radius = 5.5f,
                center = pt
            )
        }
    }
}

@Composable
private fun BandRow(
    label: String,
    valueMb: Int,
    minMb: Int,
    maxMb: Int,
    enabled: Boolean,
    onChange: (Int) -> Unit
) {
    val colors = LocalAuralColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, modifier = Modifier.fillMaxWidth(0.16f))
        Slider(
            value = valueMb.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = minMb.toFloat()..maxMb.toFloat(),
            enabled = enabled,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = colors.accent),
            modifier = Modifier.weight(1f)
        )
        Text(
            String.format(Locale.US, "%+.0f", valueMb / 100f),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = colors.textPrimary,
            modifier = Modifier.fillMaxWidth(0.11f)
        )
    }
}

@Composable
private fun FxSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onChange: (Float) -> Unit
) {
    val colors = LocalAuralColors.current
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = colors.accent)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            enabled = enabled,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = colors.accent)
        )
    }
}
