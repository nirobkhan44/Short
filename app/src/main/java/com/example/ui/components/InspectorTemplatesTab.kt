package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.TemplateCatalog
import com.example.model.EditorUiState
import com.example.ui.theme.EditorFont
import com.example.viewmodel.EditorViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InspectorTemplatesTab(
    uiState: EditorUiState,
    vm: EditorViewModel,
    onPickCustomSocialImage: () -> Unit,
    onPickOutroPicture: () -> Unit,
) {
    val sc = uiState.project.socialCard
    val outro = uiState.project.outro

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Social-Post Card Templates
        StudioSectionCard(title = "Social-Post Card Templates", initiallyExpanded = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudioPill("Template Off", !sc.enabled, { vm.setSocialCardEnabled(false) })
                    StudioPill("Enabled", sc.enabled, { vm.setSocialCardEnabled(true) })
                }
                StudioPill("Preview", sc.previewForce, vm::toggleSocialCardPreview)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StudioPill("Custom File", sc.hasCustomImage, onPickCustomSocialImage)
                StudioPill("Clear Custom", false, vm::clearCustomSocialCardImage)
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TemplateCatalog.socialPostCards.forEach { card ->
                    val selected = sc.selectedId == card.id && !sc.hasCustomImage
                    Surface(
                        onClick = { vm.selectSocialCard(card.id) },
                        shape = MaterialTheme.shapes.small,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(9.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${card.name}  ${card.handle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    Text(
                                        text = card.platform,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = "“${card.comment}”",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Outro Template
        StudioSectionCard(title = "Outro Template", initiallyExpanded = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudioPill("Off", !outro.enabled, { vm.setOutroEnabled(false) })
                    StudioPill("Enabled", outro.enabled, { vm.setOutroEnabled(true) })
                }
                StudioPill("Preview Outro", outro.previewForce, vm::toggleOutroPreview)
            }

            StudioSubheader("Picture & Canvas")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StudioPill("Upload Picture", false, onPickOutroPicture)
                StudioPill("Default Picture", false, vm::restoreDefaultOutroPicture)
            }
            StudioSliderRow("Picture Size", outro.picSize, 18f..65f, "${outro.picSize.roundToInt()}%", vm::setOutroPicSize)
            StudioSliderRow("Roundness", outro.picRoundness, 0f..50f, "${outro.picRoundness.roundToInt()}%", vm::setOutroPicRoundness)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Presets", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudioPill("White", outro.bgColor == Color.White.toArgb(), { vm.setOutroBgColor(Color.White.toArgb()) })
                    StudioPill("Black", outro.bgColor == Color(0xFF0B0D12).toArgb(), { vm.setOutroBgColor(Color(0xFF0B0D12).toArgb()) })
                    StudioPill("Gray", outro.bgColor == Color(0xFF4B5563).toArgb(), { vm.setOutroBgColor(Color(0xFF4B5563).toArgb()) })
                }
            }
            StudioColorPickerRow(
                label = "Custom Canvas Color",
                selectedColor = outro.bgColor,
                swatches = listOf(
                    Color(0xFF0B0D12).toArgb(),
                    Color.White.toArgb(),
                    Color(0xFF4B5563).toArgb(),
                    Color(0xFF1E1B4B).toArgb(),
                    Color(0xFF2F6BFF).toArgb(),
                    Color(0xFF831843).toArgb(),
                ),
                onColorSelected = vm::setOutroBgColor,
            )

            StudioSubheader("Text & Word Color")
            StudioTextField(
                value = outro.rawText,
                onValueChange = vm::setOutroRawText,
                label = "Outro text (Enter for new line)",
                singleLine = false,
                minLines = 2,
            )

            // Word-by-word color customizer
            val words = remember(outro.rawText) {
                outro.rawText.ifBlank { "Follow for more" }
                    .replace("\n", " ")
                    .split(Regex("\\s+"))
                    .filter { it.isNotEmpty() }
            }
            var selectedWordIdx by remember(words.size) { mutableIntStateOf(0) }
            if (words.isNotEmpty()) {
                Text(
                    text = "Tap a word below, then pick a color to highlight it:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    words.forEachIndexed { idx, w ->
                        val wCol = outro.wordColors[idx] ?: outro.defaultColor
                        val active = idx == selectedWordIdx
                        Box(
                            modifier = Modifier
                                .background(
                                    if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    MaterialTheme.shapes.extraSmall,
                                )
                                .border(
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    MaterialTheme.shapes.extraSmall,
                                )
                                .clickable { selectedWordIdx = idx }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = w,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(wCol),
                            )
                        }
                    }
                }
                StudioColorPickerRow(
                    label = "Selected Word Color",
                    selectedColor = outro.wordColors[selectedWordIdx] ?: outro.defaultColor,
                    onColorSelected = { col -> vm.setOutroWordColor(selectedWordIdx, col) },
                )
            }

            // Font selector
            var outroFontMenu by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Font", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box {
                    StudioPill(outro.fontName, true, { outroFontMenu = true })
                    DropdownMenu(expanded = outroFontMenu, onDismissRequest = { outroFontMenu = false }) {
                        EditorFont.entries.forEach { f ->
                            DropdownMenuItem(
                                text = { Text(f.displayName) },
                                onClick = { vm.setOutroFont(f.displayName); outroFontMenu = false },
                            )
                        }
                    }
                }
            }

            StudioSliderRow("Font Size", outro.fontSize, 18f..72f, "${outro.fontSize.roundToInt()}px", vm::setOutroFontSize)
        }
    }
}
