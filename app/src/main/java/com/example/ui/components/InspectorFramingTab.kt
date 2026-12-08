package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.EditorUiState
import com.example.model.LayoutMode
import com.example.model.PipCorner
import com.example.model.PipShape
import com.example.model.SocialPlatform
import com.example.model.WatermarkLayout
import com.example.model.WatermarkMode
import com.example.model.WatermarkStyle
import com.example.ui.theme.EditorFont
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.SignalRed
import com.example.viewmodel.EditorViewModel
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InspectorFramingTab(
    uiState: EditorUiState,
    vm: EditorViewModel,
    onPickBgm: () -> Unit,
    onPickSfx: () -> Unit,
) {
    val project = uiState.project
    val pip = project.pip
    val framing = project.framing
    val pb = project.progressBar
    val wm = project.watermark

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Position & Scale / PIP Mode & Style
        StudioSectionCard(title = "Position & Scale", initiallyExpanded = true) {
            StudioSubheader("PIP Mode & Style")

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Mode", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudioPill("Single PIP", project.layoutMode == LayoutMode.PIP, { vm.setLayoutMode(LayoutMode.PIP) })
                    StudioPill("Split", project.layoutMode == LayoutMode.SPLIT, { vm.setLayoutMode(LayoutMode.SPLIT) })
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Shape", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudioPill("Circle", pip.shape == PipShape.CIRCLE, { vm.setPipShape(PipShape.CIRCLE) })
                    StudioPill("Rounded", pip.shape == PipShape.ROUNDED, { vm.setPipShape(PipShape.ROUNDED) })
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Corners", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PipCorner.entries.forEach { corner ->
                        StudioPill(
                            text = corner.label,
                            selected = pip.corner == corner,
                            onClick = { vm.setPipCorner(corner) },
                        )
                    }
                }
            }

            StudioSliderRow("PIP Size", pip.sizePct, 14f..55f, "${pip.sizePct.roundToInt()}%", vm::setPipSize)
            StudioSliderRow("Roundness", pip.roundness, 0f..50f, "${pip.roundness.roundToInt()}px", vm::setPipRoundness)
            StudioSliderRow("Border", pip.borderWidth, 0f..12f, "${pip.borderWidth.roundToInt()}px", vm::setPipBorderWidth)
            StudioColorPickerRow("Border Colour", pip.borderColor, onColorSelected = vm::setPipBorderColor)
            StudioSwitchRow("Mirror Facecam", pip.mirror, vm::setPipMirror, testTagName = "mirror_facecam_switch")
            StudioSwitchRow("Drop Shadow", pip.shadow, vm::setPipShadow, testTagName = "pip_shadow_switch")
        }

        // Corners & Slot Framing
        StudioSectionCard(title = "Corners & Slot Framing", initiallyExpanded = false) {
            StudioSubheader("Main Video")
            StudioSliderRow("Scale", framing.mainScale, 0.5f..2.5f, String.format(Locale.US, "%.2fx", framing.mainScale), vm::setMainScale)
            StudioSliderRow("Pos X", framing.mainPosX, -50f..50f, "${framing.mainPosX.roundToInt()}%", vm::setMainPosX)
            StudioSliderRow("Pos Y", framing.mainPosY, -50f..50f, "${framing.mainPosY.roundToInt()}%", vm::setMainPosY)

            StudioSubheader("Facecam Source")
            StudioSliderRow("Scale", framing.faceScale, 0.5f..2.5f, String.format(Locale.US, "%.2fx", framing.faceScale), vm::setFaceScale)
            StudioSliderRow("Pos X", framing.facePosX, -50f..50f, "${framing.facePosX.roundToInt()}%", vm::setFacePosX)
            StudioSliderRow("Pos Y", framing.facePosY, -50f..50f, "${framing.facePosY.roundToInt()}%", vm::setFacePosY)

            StudioSubheader("Frame & Corners")
            StudioSliderRow("Split Ratio", framing.splitRatio, 25f..65f, "${framing.splitRatio.roundToInt()}%") { vm.setSplitRatio(it, false) }
            StudioSliderRow("Frame Round", framing.frameCorner, 0f..36f, "${framing.frameCorner.roundToInt()}px", vm::setFrameCorner)
        }

        // Progress Bar
        StudioSectionCard(title = "Progress Bar", initiallyExpanded = false) {
            StudioSwitchRow("Show Progress Bar", pb.enabled, vm::setProgressEnabled, testTagName = "progress_bar_switch")
            StudioColorPickerRow("Color", pb.color, onColorSelected = vm::setProgressColor)
            StudioSliderRow("Corner Radius", pb.radius, 0f..12f, "${pb.radius.roundToInt()}px", vm::setProgressRadius)
            StudioSliderRow("Pos X", pb.xPct, 0f..40f, "${pb.xPct.roundToInt()}%") { vm.setProgressPosition(it, pb.yPct) }
            StudioSliderRow("Pos Y", pb.yPct, 2f..98f, "${pb.yPct.roundToInt()}%") { vm.setProgressPosition(pb.xPct, it) }
            Text(
                text = "Tip: Drag the progress bar directly on the preview stage.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Logo & Watermark · Social Template
        StudioSectionCard(
            title = "Logo & Watermark · Social Template",
            initiallyExpanded = true,
            statusDotColor = if (wm.mode == WatermarkMode.NONE) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f) else EmeraldGreen,
        ) {
            Text(
                text = "A green dot means it shows on the video.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                WatermarkMode.entries.forEach { mode ->
                    StudioPill(mode.label, wm.mode == mode, { vm.setWatermarkMode(mode) })
                }
            }

            if (wm.mode == WatermarkMode.SOCIAL || wm.mode == WatermarkMode.BOTH) {
                StudioTextField(
                    value = wm.headerText,
                    onValueChange = vm::setWatermarkHeader,
                    label = "Header text",
                )

                // Style Dropdown
                var styleMenu by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Style", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Box {
                        StudioPill(wm.style.label, true, { styleMenu = true })
                        DropdownMenu(expanded = styleMenu, onDismissRequest = { styleMenu = false }) {
                            WatermarkStyle.entries.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st.label) },
                                    onClick = { vm.setWatermarkStyle(st); styleMenu = false },
                                )
                            }
                        }
                    }
                }

                // Layout
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Layout", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WatermarkLayout.entries.forEach { l ->
                            StudioPill(l.label, wm.layout == l, { vm.setWatermarkLayout(l) })
                        }
                    }
                }

                // Account Groups
                wm.groups.forEach { grp ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            grp.platforms.forEachIndexed { pIdx, plat ->
                                var platMenu by remember(grp.id, pIdx) { mutableStateOf(false) }
                                Box {
                                    StudioPill(plat.displayName, true, { platMenu = true })
                                    DropdownMenu(expanded = platMenu, onDismissRequest = { platMenu = false }) {
                                        SocialPlatform.entries.forEach { opt ->
                                            DropdownMenuItem(
                                                text = { Text(opt.displayName) },
                                                onClick = {
                                                    vm.cyclePlatformInGroup(grp.id, pIdx, opt)
                                                    platMenu = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                            StudioPill("+ Icon", false, { vm.addPlatformToGroup(grp.id) })
                            if (wm.groups.size > 1) {
                                IconButton(
                                    onClick = { vm.removeWatermarkGroup(grp.id) },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove group", tint = SignalRed, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        StudioTextField(
                            value = grp.handle,
                            onValueChange = { vm.updateWatermarkGroupHandle(grp.id, it) },
                            label = "Handle",
                        )
                    }
                }

                Surface(
                    onClick = vm::addWatermarkGroup,
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text(" Add another group", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (wm.mode == WatermarkMode.HASHTAG || wm.mode == WatermarkMode.BOTH) {
                StudioTextField(
                    value = wm.hashtag,
                    onValueChange = vm::setWatermarkHashtag,
                    label = "Hashtag",
                )
            }

            // Font dropdown
            var wmFontMenu by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Font", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box {
                    StudioPill(wm.fontName, true, { wmFontMenu = true })
                    DropdownMenu(expanded = wmFontMenu, onDismissRequest = { wmFontMenu = false }) {
                        EditorFont.entries.forEach { f ->
                            DropdownMenuItem(
                                text = { Text(f.displayName) },
                                onClick = { vm.setWatermarkFont(f.displayName); wmFontMenu = false },
                            )
                        }
                    }
                }
            }

            StudioColorPickerRow("Color", wm.color, onColorSelected = vm::setWatermarkColor)
            StudioSliderRow("Size", wm.size, 12f..42f, "${wm.size.roundToInt()}px", vm::setWatermarkSize)
            StudioSliderRow("Pos X", wm.xPct, 2f..85f, "${wm.xPct.roundToInt()}%") { vm.setWatermarkPosition(it, wm.yPct) }
            StudioSliderRow("Pos Y", wm.yPct, 5f..95f, "${wm.yPct.roundToInt()}%") { vm.setWatermarkPosition(wm.xPct, it) }
            StudioSliderRow("Opacity", wm.opacity, 10f..100f, "${wm.opacity.roundToInt()}%", vm::setWatermarkOpacity)
        }

        // Master Video Audio
        StudioSectionCard(title = "Master Video Audio", initiallyExpanded = false) {
            StudioSliderRow("Volume", project.audio.masterVol, 0f..150f, "${project.audio.masterVol.roundToInt()}%", vm::setMasterVolume)
        }

        // Background Music
        StudioSectionCard(title = "Background Music", initiallyExpanded = false) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StudioPill("Upload Music (.mp3, .wav)", false, onPickBgm, testTagName = "upload_bgm_button")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = project.audio.bgmName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            StudioSliderRow("Volume", project.audio.bgmVol, 0f..100f, "${project.audio.bgmVol.roundToInt()}%", vm::setBgmVolume)
        }

        // Sound Effects (SFX)
        StudioSectionCard(title = "Sound Effects (SFX)", initiallyExpanded = false) {
            StudioPill("Import Custom SFX (.mp3, .wav)", false, onPickSfx, testTagName = "import_sfx_button")
            if (project.audio.sfx.isEmpty()) {
                Text(
                    text = "No sound effects imported yet",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                project.audio.sfx.forEach { fx ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.extraSmall)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${fx.name} (${formatTimecode(fx.cueTime)})",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = { vm.playSfx(fx.id) }, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Preview SFX", modifier = Modifier.size(15.dp))
                            }
                            StudioPill("@Now", false, { vm.setSfxCueNow(fx.id) })
                            IconButton(onClick = { vm.removeSfx(fx.id) }, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Delete SFX", tint = SignalRed, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
            Text(
                text = "Note: SFX trigger automatically at their cue time during Final Preview and Export.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
