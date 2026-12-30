package com.example.keyboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.DangerRose
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCanvas
import com.example.ui.theme.SlateObsidian
import com.example.ui.theme.SlatePanel
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TerminalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun KeyboardCustomizerDialog(
    keyboardState: KeyboardStateHolder,
    onDismiss: () -> Unit,
) {
    val cfg = keyboardState.config
    val accent = MaterialTheme.colorScheme.primary
    var activeTab by remember { mutableIntStateOf(0) } // 0=Layout, 1=Keys, 2=Macros

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .widthIn(min = 300.dp, max = 560.dp)
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .testTag("kb_customizer_dialog"),
            shape = RoundedCornerShape(16.dp),
            color = SlatePanel,
            border = BorderStroke(1.dp, SlateBorder),
            tonalElevation = 14.dp,
            shadowElevation = 24.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SlateObsidian)
                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Keyboard, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Keyboard Customizer",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close customizer", tint = TextSecondary)
                    }
                }

                // Tab Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SlateCanvas)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("Layout & Size", "Keys & Remap", "Macros").forEachIndexed { idx, title ->
                        val selected = idx == activeTab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) accent.copy(alpha = 0.22f) else SlateSurface)
                                .border(
                                    1.dp,
                                    if (selected) accent.copy(alpha = 0.7f) else SlateBorder.copy(alpha = 0.5f),
                                    RoundedCornerShape(8.dp),
                                )
                                .clickable { activeTab = idx },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) accent else TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                HorizontalDivider(color = SlateBorder.copy(alpha = 0.55f))

                // Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when (activeTab) {
                        0 -> LayoutSettingsTab(keyboardState = keyboardState, accent = accent)
                        1 -> KeyRemapTab(keyboardState = keyboardState, accent = accent)
                        else -> MacrosTab(keyboardState = keyboardState, accent = accent)
                    }
                }

                HorizontalDivider(color = SlateBorder.copy(alpha = 0.55f))

                // Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SlateObsidian)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { keyboardState.resetDefaults() },
                        border = BorderStroke(1.dp, SlateBorder),
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset Defaults", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = SlateObsidian),
                    ) {
                        Text("Done", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun LayoutSettingsTab(
    keyboardState: KeyboardStateHolder,
    accent: Color,
) {
    val cfg = keyboardState.config

    Text("Layout Mode", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        KeyboardLayoutMode.entries.forEach { mode ->
            val selected = cfg.layoutMode == mode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) accent.copy(alpha = 0.16f) else SlateSurface)
                    .border(
                        1.dp,
                        if (selected) accent else SlateBorder.copy(alpha = 0.6f),
                        RoundedCornerShape(10.dp),
                    )
                    .clickable { keyboardState.setLayoutMode(mode) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(mode.label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    Text(
                        when (mode) {
                            KeyboardLayoutMode.COMPACT_QWERTY -> "Symbol strip + QWERTY + Ctrl, Tab, Arrows, Enter"
                            KeyboardLayoutMode.ONE_HANDED_MINI -> "Narrow thumb pad cycling ABC / 123 / SYM layers"
                            KeyboardLayoutMode.SYMBOL_NAV_PAD -> "Full coding symbols, Esc/Tab/Ctrl/Alt & D-Pad Arrows"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                    )
                }
                if (selected) {
                    Text("ACTIVE", style = monoLabelStyle(accent))
                }
            }
        }
    }

    Text("Snap Position", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        listOf(
            KeyboardSnapCorner.TOP_LEFT,
            KeyboardSnapCorner.TOP_RIGHT,
            KeyboardSnapCorner.BOTTOM_LEFT,
            KeyboardSnapCorner.BOTTOM_CENTER,
            KeyboardSnapCorner.BOTTOM_RIGHT,
        ).forEach { corner ->
            val active = cfg.snapCorner == corner
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (active) accent.copy(alpha = 0.22f) else SlateSurface)
                    .border(1.dp, if (active) accent else SlateBorder, RoundedCornerShape(8.dp))
                    .clickable { keyboardState.snapTo(corner) },
                contentAlignment = Alignment.Center,
            ) {
                Text(corner.shortLabel, style = monoLabelStyle(if (active) accent else TextSecondary))
            }
        }
    }

    HorizontalDivider(color = SlateBorder.copy(alpha = 0.4f))

    SettingSliderRow(
        label = "Width",
        valueText = "${(cfg.widthFraction * 100).roundToInt()}%",
        value = cfg.widthFraction,
        range = 0.26f..0.96f,
        accent = accent,
        onChange = { keyboardState.setSize(it, cfg.heightFraction) },
    )
    SettingSliderRow(
        label = "Height",
        valueText = "${(cfg.heightFraction * 100).roundToInt()}%",
        value = cfg.heightFraction,
        range = 0.26f..0.78f,
        accent = accent,
        onChange = { keyboardState.setSize(cfg.widthFraction, it) },
    )
    SettingSliderRow(
        label = "Opacity",
        valueText = "${(cfg.opacity * 100).roundToInt()}%",
        value = cfg.opacity,
        range = 0.40f..1.0f,
        accent = accent,
        onChange = { keyboardState.setOpacity(it) },
    )
    SettingSliderRow(
        label = "Key Spacing",
        valueText = "${cfg.keySpacingDp.roundToInt()} dp",
        value = cfg.keySpacingDp,
        range = 1f..8f,
        accent = accent,
        onChange = { keyboardState.setKeySpacing(it) },
    )
    SettingSliderRow(
        label = "Key Font Size",
        valueText = "${(cfg.keyFontScale * 100).roundToInt()}%",
        value = cfg.keyFontScale,
        range = 0.80f..1.35f,
        accent = accent,
        onChange = { keyboardState.setKeyFontScale(it) },
    )

    HorizontalDivider(color = SlateBorder.copy(alpha = 0.4f))

    ToggleRow(
        title = "Suppress System Android Keyboard",
        subtitle = "Keep the bulky default keyboard hidden while floating keyboard is active",
        checked = cfg.suppressSystemIme,
        accent = accent,
        onCheckedChange = { keyboardState.setSuppressSystemIme(it) },
    )
    ToggleRow(
        title = "Auto-show on Input Focus",
        subtitle = "Automatically open floating keyboard when tapping Code Editor or Terminal inputs",
        checked = cfg.autoShowOnFocus,
        accent = accent,
        onCheckedChange = { keyboardState.setAutoShowOnFocus(it) },
    )
}

@Composable
private fun KeyRemapTab(
    keyboardState: KeyboardStateHolder,
    accent: Color,
) {
    val cfg = keyboardState.config
    var newSymbol by remember { mutableStateOf("") }
    var selectedSymbolIdx by remember { mutableIntStateOf(-1) }
    var editSymbolText by remember { mutableStateOf("") }

    var selectedSlotKey by remember { mutableStateOf<String?>(null) }
    var slotEditText by remember { mutableStateOf("") }

    Text("Custom Coding Symbol Row", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
    Text(
        "Tap a symbol chip to edit, reorder left/right, or remove it.",
        style = MaterialTheme.typography.bodySmall,
        color = TextMuted,
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        cfg.customSymbolRow.forEachIndexed { idx, sym ->
            val selected = idx == selectedSymbolIdx
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .widthIn(min = 38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) accent.copy(alpha = 0.24f) else SlateSurface)
                    .border(1.dp, if (selected) accent else SlateBorder, RoundedCornerShape(8.dp))
                    .clickable {
                        selectedSymbolIdx = idx
                        editSymbolText = sym
                    }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(sym, style = monoLabelStyle(if (selected) accent else TextPrimary))
            }
        }
    }

    if (selectedSymbolIdx in cfg.customSymbolRow.indices) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedTextField(
                value = editSymbolText,
                onValueChange = { editSymbolText = it },
                singleLine = true,
                label = { Text("Edit slot ${selectedSymbolIdx + 1}", style = MaterialTheme.typography.labelSmall) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = SlateBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = {
                keyboardState.moveSymbol(selectedSymbolIdx, -1)
                selectedSymbolIdx = (selectedSymbolIdx - 1).coerceAtLeast(0)
            }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Move left", tint = TextSecondary)
            }
            IconButton(onClick = {
                keyboardState.moveSymbol(selectedSymbolIdx, 1)
                selectedSymbolIdx = (selectedSymbolIdx + 1).coerceAtMost(cfg.customSymbolRow.lastIndex)
            }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Move right", tint = TextSecondary)
            }
            Button(
                onClick = {
                    keyboardState.updateSymbolAt(selectedSymbolIdx, editSymbolText)
                    selectedSymbolIdx = -1
                },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = SlateObsidian),
            ) {
                Text("Save")
            }
            IconButton(onClick = {
                keyboardState.removeSymbolAt(selectedSymbolIdx)
                selectedSymbolIdx = -1
            }) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove symbol", tint = DangerRose)
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = newSymbol,
            onValueChange = { newSymbol = it },
            singleLine = true,
            placeholder = { Text("Add symbol (e.g. != or ::)", style = MaterialTheme.typography.bodySmall, color = TextMuted) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accent,
                unfocusedBorderColor = SlateBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
            ),
            modifier = Modifier.weight(1f),
        )
        Button(
            onClick = {
                keyboardState.addCustomSymbol(newSymbol)
                newSymbol = ""
            },
            colors = ButtonDefaults.buttonColors(containerColor = TerminalEmerald, contentColor = SlateObsidian),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add")
        }
    }

    HorizontalDivider(color = SlateBorder.copy(alpha = 0.4f))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Remap QWERTY Key Slots", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        if (cfg.customRowOverrides.isNotEmpty()) {
            Text(
                text = "Reset Keys",
                style = monoLabelStyle(DangerRose),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { keyboardState.clearRowOverrides() }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
    }

    defaultQwertyRows().forEachIndexed { rIdx, row ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            row.forEachIndexed { cIdx, defaultChar ->
                val slotKey = "qwerty_${rIdx}_$cIdx"
                val shown = cfg.customRowOverrides[slotKey] ?: defaultChar
                val overridden = cfg.customRowOverrides.containsKey(slotKey)
                val selected = selectedSlotKey == slotKey
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            when {
                                selected -> accent.copy(alpha = 0.25f)
                                overridden -> TerminalEmerald.copy(alpha = 0.16f)
                                else -> SlateSurface
                            },
                        )
                        .border(
                            1.dp,
                            when {
                                selected -> accent
                                overridden -> TerminalEmerald.copy(alpha = 0.7f)
                                else -> SlateBorder
                            },
                            RoundedCornerShape(6.dp),
                        )
                        .clickable {
                            selectedSlotKey = slotKey
                            slotEditText = shown
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = shown,
                        style = monoLabelStyle(if (overridden) TerminalEmerald else TextPrimary),
                        maxLines = 1,
                    )
                }
            }
        }
    }

    selectedSlotKey?.let { slot ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = slotEditText,
                onValueChange = { slotEditText = it },
                singleLine = true,
                label = { Text("New output for key", style = MaterialTheme.typography.labelSmall) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = SlateBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    keyboardState.setRowKeyOverride(slot, slotEditText)
                    selectedSlotKey = null
                },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = SlateObsidian),
            ) {
                Text("Remap")
            }
        }
    }
}

@Composable
private fun MacrosTab(
    keyboardState: KeyboardStateHolder,
    accent: Color,
) {
    val cfg = keyboardState.config
    var editingId by remember { mutableStateOf<String?>(null) }
    var macroLabel by remember { mutableStateOf("") }
    var macroText by remember { mutableStateOf("") }

    Text("Custom Developer Macros", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
    Text(
        "Macros appear in the quick bar on top of the floating keyboard for one-tap code insertion.",
        style = MaterialTheme.typography.bodySmall,
        color = TextMuted,
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        cfg.macros.forEach { macro ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(SlateSurface)
                    .border(1.dp, SlateBorder.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(TerminalEmerald.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(macro.label, style = monoLabelStyle(TerminalEmerald))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = macro.text,
                    style = monoLabelStyle(TextSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = {
                    editingId = macro.id
                    macroLabel = macro.label
                    macroText = macro.text
                }) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit macro", tint = accent, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = { keyboardState.deleteMacro(macro.id) }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete macro", tint = DangerRose, modifier = Modifier.size(16.dp))
                }
            }
        }
    }

    HorizontalDivider(color = SlateBorder.copy(alpha = 0.4f))

    Text(
        text = if (editingId == null) "Add New Macro" else "Edit Macro",
        style = MaterialTheme.typography.labelLarge,
        color = TextPrimary,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = macroLabel,
            onValueChange = { macroLabel = it },
            singleLine = true,
            label = { Text("Button Label") },
            placeholder = { Text("fn()") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accent,
                unfocusedBorderColor = SlateBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
            ),
            modifier = Modifier.weight(0.9f),
        )
        OutlinedTextField(
            value = macroText,
            onValueChange = { macroText = it },
            singleLine = true,
            label = { Text("Inserted Code") },
            placeholder = { Text("println(\"\")") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accent,
                unfocusedBorderColor = SlateBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
            ),
            modifier = Modifier.weight(1.3f),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = {
                val id = editingId
                if (id == null) {
                    keyboardState.addMacro(macroLabel, macroText)
                } else {
                    keyboardState.updateMacro(id, macroLabel, macroText)
                }
                editingId = null
                macroLabel = ""
                macroText = ""
            },
            colors = ButtonDefaults.buttonColors(containerColor = TerminalEmerald, contentColor = SlateObsidian),
        ) {
            Text(if (editingId == null) "Add Macro" else "Update Macro", fontWeight = FontWeight.Bold)
        }
        if (editingId != null) {
            OutlinedButton(onClick = {
                editingId = null
                macroLabel = ""
                macroText = ""
            }) {
                Text("Cancel", color = TextSecondary)
            }
        }
    }
}

@Composable
private fun SettingSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text(valueText, style = monoLabelStyle(accent))
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = SlateBorder,
            ),
            modifier = Modifier.height(26.dp),
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SlateSurface)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SlateObsidian,
                checkedTrackColor = accent,
            ),
        )
    }
}

private fun monoLabelStyle(color: Color): TextStyle = TextStyle(
    fontFamily = JetBrainsMonoFontFamily,
    fontSize = 10.5.sp,
    fontWeight = FontWeight.Bold,
    color = color,
)
