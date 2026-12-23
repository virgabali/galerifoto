package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LocalAppStrings
import com.example.editor.RawDevelopParams
import com.example.editor.RawToneCurvePreset
import com.example.editor.RawWhiteBalancePreset
import com.example.media.RawContainerParser
import com.example.ui.theme.AmberGoldOnPrimary
import com.example.ui.theme.EditorAccentGold
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Rich RAW Develop Studio panel shown exclusively when editing RAW files
 * (.RAF, .NEF, .ARW, .CR2, .CR3, .ORF, .DNG).
 * Adapts to a crisp 2-column slider grid on wide tablet bottom docks.
 */
@Composable
fun RawDevelopPanel(
    rawExtension: String?,
    params: RawDevelopParams,
    isSideDock: Boolean,
    onLiveChange: (RawDevelopParams) -> Unit,
    onPushChange: (RawDevelopParams) -> Unit,
    onCommitStart: () -> Unit,
    onReset: () -> Unit,
) {
    val s = LocalAppStrings.current
    val formatLabel = remember(rawExtension) { RawContainerParser.describeRawFormat(rawExtension) }

    val sliderColors = SliderDefaults.colors(
        thumbColor = EditorAccentGold,
        activeTrackColor = EditorAccentGold,
        inactiveTrackColor = Color.White.copy(alpha = 0.22f),
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (isSideDock) 12.dp else 14.dp)
            .testTag("raw_develop_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header badge + Reset action
        Surface(
            color = if (params.isActive) Color(0xFF2B251B) else Color(0xFF242321),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(
                1.dp,
                if (params.isActive) EditorAccentGold.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = EditorAccentGold.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Camera,
                            contentDescription = s.rawDevelopTitle,
                            tint = EditorAccentGold,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = s.rawDevelopTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                        )
                        Surface(
                            color = EditorAccentGold.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = formatLabel,
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = EditorAccentGold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = s.rawDevelopSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.62f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TextButton(
                    onClick = onReset,
                    enabled = params.isActive,
                    modifier = Modifier.testTag("raw_reset_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = s.rawResetButton,
                        tint = if (params.isActive) EditorAccentGold else Color.White.copy(alpha = 0.35f),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = s.rawResetButton,
                        color = if (params.isActive) EditorAccentGold else Color.White.copy(alpha = 0.35f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }

        // White Balance presets row
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = s.rawWbPresetsLabel,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.68f),
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                RawWhiteBalancePreset.entries.forEach { preset ->
                    val selected = abs(params.tempKelvin - preset.tempKelvin) < 25f &&
                        abs(params.wbTint - preset.tint) < 1f
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onPushChange(
                                params.copy(
                                    tempKelvin = preset.tempKelvin,
                                    wbTint = preset.tint,
                                )
                            )
                        },
                        label = {
                            Text(
                                text = if (s.isIndonesian) preset.labelId else preset.labelEn,
                                fontSize = 12.sp,
                                maxLines = 1,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EditorAccentGold,
                            selectedLabelColor = AmberGoldOnPrimary,
                            containerColor = Color.White.copy(alpha = 0.06f),
                            labelColor = Color.White.copy(alpha = 0.85f),
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = Color.White.copy(alpha = 0.14f),
                            selectedBorderColor = EditorAccentGold,
                        ),
                    )
                }
            }
        }

        // Tone Curve presets row
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = s.rawToneCurveLabel,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.68f),
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                RawToneCurvePreset.entries.forEach { curve ->
                    val selected = params.toneCurve == curve
                    FilterChip(
                        selected = selected,
                        onClick = { onPushChange(params.copy(toneCurve = curve)) },
                        label = {
                            Text(
                                text = if (s.isIndonesian) curve.labelId else curve.labelEn,
                                fontSize = 12.sp,
                                maxLines = 1,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EditorAccentGold,
                            selectedLabelColor = AmberGoldOnPrimary,
                            containerColor = Color.White.copy(alpha = 0.06f),
                            labelColor = Color.White.copy(alpha = 0.85f),
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = Color.White.copy(alpha = 0.14f),
                            selectedBorderColor = EditorAccentGold,
                        ),
                    )
                }
            }
        }

        // Sliders (2-column grid on wide bottom docks, 1-column on phones/side docks)
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val useTwoColumns = !isSideDock && maxWidth >= 560.dp

            val tempSlider: @Composable (Modifier) -> Unit = { mod ->
                RawLabeledSlider(
                    label = if (s.isIndonesian) "Suhu WB" else "WB Temp",
                    valueText = "${params.tempKelvin.roundToInt()}K",
                    value = params.tempKelvin,
                    range = 2500f..10000f,
                    sliderColors = sliderColors,
                    onCommitStart = onCommitStart,
                    onValueChange = { onLiveChange(params.copy(tempKelvin = it)) },
                    testTag = "raw_slider_temp",
                    modifier = mod,
                )
            }
            val tintSlider: @Composable (Modifier) -> Unit = { mod ->
                val v = params.wbTint.roundToInt()
                RawLabeledSlider(
                    label = if (s.isIndonesian) "Rona WB" else "WB Tint",
                    valueText = if (v > 0) "+$v" else "$v",
                    value = params.wbTint,
                    range = -100f..100f,
                    sliderColors = sliderColors,
                    onCommitStart = onCommitStart,
                    onValueChange = { onLiveChange(params.copy(wbTint = it)) },
                    testTag = "raw_slider_tint",
                    modifier = mod,
                )
            }
            val hiRecSlider: @Composable (Modifier) -> Unit = { mod ->
                RawLabeledSlider(
                    label = if (s.isIndonesian) "Pulih Sorotan" else "Highlight Rec",
                    valueText = "${params.highlightRecovery.roundToInt()}%",
                    value = params.highlightRecovery,
                    range = 0f..100f,
                    sliderColors = sliderColors,
                    onCommitStart = onCommitStart,
                    onValueChange = { onLiveChange(params.copy(highlightRecovery = it)) },
                    testTag = "raw_slider_highlight_rec",
                    modifier = mod,
                )
            }
            val claritySlider: @Composable (Modifier) -> Unit = { mod ->
                val v = params.clarity.roundToInt()
                RawLabeledSlider(
                    label = if (s.isIndonesian) "Kejernihan" else "Clarity",
                    valueText = if (v > 0) "+$v" else "$v",
                    value = params.clarity,
                    range = -100f..100f,
                    sliderColors = sliderColors,
                    onCommitStart = onCommitStart,
                    onValueChange = { onLiveChange(params.copy(clarity = it)) },
                    testTag = "raw_slider_clarity",
                    modifier = mod,
                )
            }
            val vibranceSlider: @Composable (Modifier) -> Unit = { mod ->
                val v = params.vibrance.roundToInt()
                RawLabeledSlider(
                    label = if (s.isIndonesian) "Vibrance" else "Vibrance",
                    valueText = if (v > 0) "+$v" else "$v",
                    value = params.vibrance,
                    range = -100f..100f,
                    sliderColors = sliderColors,
                    onCommitStart = onCommitStart,
                    onValueChange = { onLiveChange(params.copy(vibrance = it)) },
                    testTag = "raw_slider_vibrance",
                    modifier = mod,
                )
            }
            val dehazeSlider: @Composable (Modifier) -> Unit = { mod ->
                RawLabeledSlider(
                    label = if (s.isIndonesian) "Hapus Kabut" else "Dehaze",
                    valueText = "${params.dehaze.roundToInt()}%",
                    value = params.dehaze,
                    range = 0f..100f,
                    sliderColors = sliderColors,
                    onCommitStart = onCommitStart,
                    onValueChange = { onLiveChange(params.copy(dehaze = it)) },
                    testTag = "raw_slider_dehaze",
                    modifier = mod,
                )
            }
            val lumaNrSlider: @Composable (Modifier) -> Unit = { mod ->
                RawLabeledSlider(
                    label = if (s.isIndonesian) "NR Luminans" else "Luma NR",
                    valueText = "${params.lumaNr.roundToInt()}%",
                    value = params.lumaNr,
                    range = 0f..100f,
                    sliderColors = sliderColors,
                    onCommitStart = onCommitStart,
                    onValueChange = { onLiveChange(params.copy(lumaNr = it)) },
                    testTag = "raw_slider_luma_nr",
                    modifier = mod,
                )
            }
            val chromaNrSlider: @Composable (Modifier) -> Unit = { mod ->
                RawLabeledSlider(
                    label = if (s.isIndonesian) "NR Warna" else "Chroma NR",
                    valueText = "${params.chromaNr.roundToInt()}%",
                    value = params.chromaNr,
                    range = 0f..100f,
                    sliderColors = sliderColors,
                    onCommitStart = onCommitStart,
                    onValueChange = { onLiveChange(params.copy(chromaNr = it)) },
                    testTag = "raw_slider_chroma_nr",
                    modifier = mod,
                )
            }

            if (useTwoColumns) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        tempSlider(Modifier.weight(1f))
                        tintSlider(Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        hiRecSlider(Modifier.weight(1f))
                        dehazeSlider(Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        claritySlider(Modifier.weight(1f))
                        vibranceSlider(Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        lumaNrSlider(Modifier.weight(1f))
                        chromaNrSlider(Modifier.weight(1f))
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    tempSlider(Modifier.fillMaxWidth())
                    tintSlider(Modifier.fillMaxWidth())
                    hiRecSlider(Modifier.fillMaxWidth())
                    dehazeSlider(Modifier.fillMaxWidth())
                    claritySlider(Modifier.fillMaxWidth())
                    vibranceSlider(Modifier.fillMaxWidth())
                    lumaNrSlider(Modifier.fillMaxWidth())
                    chromaNrSlider(Modifier.fillMaxWidth())
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))
    }
}

@Composable
private fun RawLabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    sliderColors: androidx.compose.material3.SliderColors,
    onCommitStart: () -> Unit,
    onValueChange: (Float) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    var committed by remember { mutableStateOf(false) }
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = EditorAccentGold,
                maxLines = 1,
            )
        }
        Slider(
            value = value,
            onValueChange = { next ->
                if (!committed) {
                    onCommitStart()
                    committed = true
                }
                onValueChange(next)
            },
            onValueChangeFinished = { committed = false },
            valueRange = range,
            colors = sliderColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
        )
    }
}
