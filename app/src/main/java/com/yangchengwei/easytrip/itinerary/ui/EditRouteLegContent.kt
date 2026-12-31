package com.yangchengwei.easytrip.itinerary.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.yangchengwei.easytrip.core.model.CustomTransportModes
import com.yangchengwei.easytrip.core.model.TransportMode
import com.yangchengwei.easytrip.core.ui.component.CompactPrimaryButton
import com.yangchengwei.easytrip.core.ui.component.CompactSecondaryButton
import com.yangchengwei.easytrip.core.ui.component.SelectablePill

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditRouteLegContent(
    draft: RouteModeEditDraft,
    onSelectMode: (TransportMode) -> Unit,
    onClearSelectedModeOverride: () -> Unit,
    onDurationMinutesChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onExpenseChange: (String) -> Unit = {},
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var customModes by remember { mutableStateOf(CustomTransportModes.load(context)) }
    var showCustomDialog by remember { mutableStateOf(false) }
    val options = TransportMode.BUILT_IN + customModes
    val activeMode = draft.selectedModeOverride ?: draft.selectedMode

    Column(
        modifier.imePadding().testTag("route-leg-editor"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("交通路段编辑", style = MaterialTheme.typography.titleMedium)
            com.yangchengwei.easytrip.expense.ExpenseField(draft.expenseText, onExpenseChange, !draft.isSaving)
            if (draft.fromPlaceName.isNotBlank() && draft.toPlaceName.isNotBlank()) {
                Text(
                    "${draft.fromPlaceName} → ${draft.toPlaceName}",
                    modifier = Modifier.testTag("route-endpoints"),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            Text(
                buildList {
                    add("当前路线")
                    add("已规划")
                    draft.distanceMeters?.let { add(formatDistance(it)) }
                    draft.plannedDurationSeconds?.let { add("预计 ${formatDuration(it)}") }
                }.joinToString(" · "),
                modifier = Modifier.testTag("route-current-context"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                options.forEach { mode ->
                    val isSelected = activeMode == mode
                    Surface(
                        modifier = Modifier.height(48.dp).testTag("route-mode-option-${mode.key}")
                            .selectable(isSelected, enabled = !draft.isSaving, role = Role.RadioButton, onClick = { onSelectMode(mode) }),
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background,
                        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                        border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            Text(mode.label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Surface(
                    modifier = Modifier.height(48.dp).testTag("route-mode-add-custom")
                        .selectable(false, enabled = !draft.isSaving, role = Role.Button, onClick = { showCustomDialog = true }),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.primary,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                        Text("+ 自定义", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            if (!activeMode.isSdkRouted) {
                Text(
                    "${activeMode.label}按距离与平均速度估算耗时（约 ${(activeMode.speedMetersPerMinute * 60 / 1000).toInt()} km/h，固定开销 ${activeMode.overheadMinutes} 分钟），可手动修改下方预计耗时。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SelectablePill(
                selected = draft.selectedModeOverride == null,
                onClick = onClearSelectedModeOverride,
                enabled = !draft.isSaving,
                label = { Text("使用推荐方式") },
                role = Role.RadioButton,
                modifier = Modifier.testTag("route-mode-auto"),
            )
            OutlinedTextField(
                value = draft.durationMinutesText,
                onValueChange = onDurationMinutesChange,
                label = { Text("预计耗时（分钟）") },
                supportingText = { Text("留空使用路线预计耗时${draft.plannedDurationSeconds?.let { "（${it / 60} 分钟）" }.orEmpty()}") },
                isError = !draft.isValid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                enabled = !draft.isSaving,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().testTag("route-duration-minutes-input"),
            )
            OutlinedTextField(
                value = draft.noteText,
                onValueChange = onNoteChange,
                label = { Text("补充说明") },
                enabled = !draft.isSaving,
                modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).testTag("route-note-input"),
            )
            draft.saveError?.let { Text(it) }
        }
        CompactPrimaryButton(
            onClick = onSave,
            enabled = draft.isValid && !draft.isSaving,
            modifier = Modifier.fillMaxWidth().testTag("save-route"),
        ) {
            val recalculates = draft.selectedModeOverride != draft.originalSelectedModeOverride
            Text(
                when {
                    draft.isSaving -> "保存中…"
                    recalculates -> "保存并重新计算路线"
                    else -> "保存路段"
                },
            )
        }
        CompactSecondaryButton(onClick = onCancel, enabled = !draft.isSaving, modifier = Modifier.fillMaxWidth()) { Text("取消") }
    }

    if (showCustomDialog) {
        CustomTransportModeDialog(
            customModes = customModes,
            onDismiss = { showCustomDialog = false },
            onAdd = { name, speedKmh, overheadMinutes ->
                val mode = TransportMode.custom(name, speedKmh, overheadMinutes)
                CustomTransportModes.add(context, mode)
                customModes = CustomTransportModes.load(context)
                onSelectMode(mode)
                showCustomDialog = false
            },
            onRemove = { mode ->
                CustomTransportModes.remove(context, mode)
                customModes = CustomTransportModes.load(context)
                if (activeMode == mode) onClearSelectedModeOverride()
            },
        )
    }
}

@Composable
private fun CustomTransportModeDialog(
    customModes: List<TransportMode>,
    onDismiss: () -> Unit,
    onAdd: (String, Double, Int) -> Unit,
    onRemove: (TransportMode) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var speed by remember { mutableStateOf("30") }
    var overhead by remember { mutableStateOf("10") }
    var error by remember { mutableStateOf<String?>(null) }

    val submit: () -> Unit = {
        val speedValue = speed.toDoubleOrNull()
        val overheadValue = overhead.toIntOrNull()
        when {
            name.isBlank() -> error = "请输入名称"
            speedValue == null || speedValue <= 0.0 -> error = "请输入有效平均速度（km/h）"
            overheadValue == null || overheadValue < 0 -> error = "请输入有效固定耗时（分钟）"
            else -> runCatching { onAdd(name, speedValue, overheadValue) }
                .onFailure { error = it.message ?: "保存失败" }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("自定义交通方式") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("名称，如 轮渡 / 摩托车") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom-mode-name"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = speed,
                        onValueChange = { speed = it },
                        label = { Text("平均速度 km/h") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f).testTag("custom-mode-speed"),
                    )
                    OutlinedTextField(
                        value = overhead,
                        onValueChange = { overhead = it },
                        label = { Text("固定耗时 分") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("custom-mode-overhead"),
                    )
                }
                Text(
                    "耗时按 直线距离 × 1.2 ÷ 平均速度 + 固定耗时 估算，可在路段编辑中手动覆盖。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (customModes.isNotEmpty()) {
                    Text("已添加：", style = MaterialTheme.typography.labelMedium)
                    customModes.forEach { mode ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${mode.label}（${(mode.speedMetersPerMinute * 60 / 1000).toInt()} km/h + ${mode.overheadMinutes} 分）")
                            TextButton(onClick = { onRemove(mode) }) { Text("删除") }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = submit, modifier = Modifier.testTag("custom-mode-save")) { Text("添加并选用") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("关闭") } },
    )
}
