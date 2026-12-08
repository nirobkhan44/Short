package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TemplateCatalog
import com.example.model.EditorUiState
import com.example.model.TextEffect
import com.example.ui.theme.EditorFont
import com.example.ui.theme.SignalRed
import com.example.viewmodel.EditorViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InspectorTextTab(
    uiState: EditorUiState,
    vm: EditorViewModel,
    onAutoSpeechClick: () -> Unit,
) {
    val project = uiState.project
    val selectedSub = project.subtitles.firstOrNull { it.id == project.selectedSubId }
    val selectedOv = project.textOverlays.firstOrNull { it.id == project.selectedOverlayId }
    val filteredTemplates = remember(uiState.captionCategoryFilter) {
        if (uiState.captionCategoryFilter == "All") {
            TemplateCatalog.captionTemplates
        } else {
            TemplateCatalog.captionTemplates.filter { it.category == uiState.captionCategoryFilter }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Subtitles & 72 Caption Templates
        StudioSectionCard(title = "Subtitles & Caption Templates (72)", initiallyExpanded = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Button(
                    onClick = onAutoSpeechClick,
                    shape = MaterialTheme.shapes.extraSmall,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (uiState.isListeningSpeech) SignalRed else MaterialTheme.colorScheme.primary,
                    ),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).testTag("auto_subtitles_button"),
                ) {
                    Text(
                        text = if (uiState.isListeningSpeech) "Listening… Tap Stop" else "Auto-Generate (Speech)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                StudioPill(
                    text = "+ Add Line",
                    selected = false,
                    onClick = { vm.addSubtitleAtPlayhead() },
                    testTagName = "add_subtitle_button",
                )
            }

            // Category chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                TemplateCatalog.captionCategories.forEach { cat ->
                    val short = if (cat == "All") "All (72)" else cat.substringBefore(" ")
                    StudioPill(
                        text = short,
                        selected = uiState.captionCategoryFilter == cat,
                        onClick = { vm.setCaptionCategoryFilter(cat) },
                    )
                }
            }

            // 2-Column Caption Template Grid (non-lazy inside scrollable inspector)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                filteredTemplates.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        pair.forEach { tpl ->
                            val active = tpl.id == project.captionTemplateId
                            val fontFam = remember(tpl.fontName) { EditorFont.fromName(tpl.fontName).fontFamily }
                            Surface(
                                onClick = { vm.selectCaptionTemplate(tpl.id, tpl.name, tpl.num) },
                                shape = MaterialTheme.shapes.extraSmall,
                                color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = "#${tpl.num} · ${tpl.category.substringBefore(" ")}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                if (tpl.boxColor == android.graphics.Color.TRANSPARENT) Color(0x55000000) else Color(tpl.boxColor),
                                                RoundedCornerShape(4.dp),
                                            )
                                            .padding(horizontal = 5.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = tpl.name,
                                            fontFamily = fontFam,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.5.sp,
                                            color = Color(tpl.activeColor),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Box(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            StudioSubheader("Selected Subtitle Clip")
            StudioTextField(
                value = selectedSub?.text ?: "",
                onValueChange = vm::updateSelectedSubtitleText,
                label = if (selectedSub != null) "Edit caption text" else "Select a blue clip on timeline",
                singleLine = false,
                minLines = 2,
                testTagName = "selected_subtitle_input",
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                StudioPill("Split at Playhead", false, vm::splitSelectedSubtitleAtPlayhead, testTagName = "split_subtitle_button")
                StudioPill("Delete Clip", false, vm::deleteSelectedSubtitle, testTagName = "delete_subtitle_button")
            }
        }

        // Text Overlays
        StudioSectionCard(title = "Text Overlays", initiallyExpanded = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                StudioPill("+ Add Text Overlay", true, vm::addTextOverlay, testTagName = "add_text_overlay_button")
                StudioPill("Delete", false, vm::removeSelectedOverlay, testTagName = "delete_text_overlay_button")
            }

            if (project.textOverlays.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    project.textOverlays.forEachIndexed { idx, ov ->
                        StudioPill(
                            text = ov.text.take(12).ifBlank { "Text ${idx + 1}" },
                            selected = ov.id == project.selectedOverlayId,
                            onClick = { vm.selectOverlay(ov.id) },
                        )
                    }
                }
            }

            if (selectedOv != null) {
                StudioTextField(
                    value = selectedOv.text,
                    onValueChange = vm::setOverlayText,
                    label = "Overlay text",
                    testTagName = "overlay_text_input",
                )

                var fontMenu by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Font", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Box {
                        StudioPill(selectedOv.fontName, true, { fontMenu = true })
                        DropdownMenu(expanded = fontMenu, onDismissRequest = { fontMenu = false }) {
                            EditorFont.entries.forEach { f ->
                                DropdownMenuItem(
                                    text = { Text(f.displayName) },
                                    onClick = { vm.setOverlayFont(f.displayName); fontMenu = false },
                                )
                            }
                        }
                    }
                }

                StudioColorPickerRow("Color", selectedOv.color, onColorSelected = vm::setOverlayColor)
                StudioSliderRow("Size", selectedOv.size, 16f..76f, "${selectedOv.size.roundToInt()}px", vm::setOverlaySize)
                StudioSliderRow("Pos X", selectedOv.xPct, 5f..95f, "${selectedOv.xPct.roundToInt()}%") {
                    vm.setOverlayPosition(selectedOv.id, it, selectedOv.yPct)
                }
                StudioSliderRow("Pos Y", selectedOv.yPct, 5f..95f, "${selectedOv.yPct.roundToInt()}%") {
                    vm.setOverlayPosition(selectedOv.id, selectedOv.xPct, it)
                }

                StudioSubheader("One-Click Effects")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TextEffect.entries.forEach { fx ->
                        StudioPill(
                            text = fx.label,
                            selected = fx in selectedOv.effects,
                            onClick = { vm.toggleOverlayEffect(fx) },
                        )
                    }
                }
            }
        }
    }
}
