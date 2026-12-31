package com.yangchengwei.easytrip.itinerary.ui

import android.os.Build
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.NumberPicker
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import java.time.LocalTime
import kotlin.math.roundToInt

private val arrivalMinuteLabels = (0..60).map { it.toString().padStart(2, '0') }
private val stayMinuteLabels = (0..60).map { it.toString().padStart(2, '0') }

/**
 * 24-hour arrival wheels plus a stay duration split into hours and minutes.
 * The draft still stores a single total-minute value, so no database migration is needed.
 */
@Composable
internal fun ItineraryTimingPickers(
    draft: ItineraryEditDraft,
    onArrivalTimeChange: (String) -> Unit,
    onStayMinutesChange: (String) -> Unit,
) {
    val time = draft.arrivalTime
    val enabled = !draft.isSaving

    // Capture once for the edit session so a historical value stays selectable after scrolling away.
    val originalStayMinutes = remember(draft.itemId, draft.generation) { draft.stayMinutes }
    val stayHours = remember(originalStayMinutes, draft.stayMinutes) {
        val legacy = listOfNotNull(originalStayMinutes, draft.stayMinutes)
            .filter { it >= 0 }
            .map { it / 60 }
            .filter { it > 23 }
        (listOf<Int?>(null) + (0..23).map { it as Int? } + legacy.map { it as Int? })
            .distinct().sortedWith(nullsFirst())
    }
    val stayHourLabels = stayHours.map { it?.toString() ?: "未设置" }
    val currentStayMinutes = draft.stayMinutes
    val selectedStayHour = currentStayMinutes?.let { (it / 60).coerceAtLeast(0) }
    val selectedStayMinute = currentStayMinutes?.let { (it % 60).coerceAtLeast(0) } ?: 0
    val hourLabels = listOf("待定") + (0..23).map { it.toString().padStart(2, '0') }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("到达时间", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center)
            Text("停留时长", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                // Discard a previous hour wheel's fling when the edit session changes.
                key(draft.itemId, draft.generation) {
                    TimingWheel("时", "到达小时", hourLabels, time?.hour?.plus(1) ?: 0, enabled,
                        Modifier.weight(1f).testTag("arrival-hour-picker")) { index ->
                        onArrivalTimeChange(
                            if (index == 0) "" else LocalTime.of(index - 1, time?.minute ?: 0).toString()
                        )
                    }
                }
                TimingWheel("分", "到达分钟", arrivalMinuteLabels, (time?.minute ?: 0).coerceIn(0, 60),
                    enabled && time != null, Modifier.weight(1f).testTag("arrival-minute-picker")) { index ->
                    time?.let {
                        // "60" carries into the next hour instead of producing an invalid LocalTime.
                        if (index == 60) onArrivalTimeChange(LocalTime.of((it.hour + 1) % 24, 0).toString())
                        else onArrivalTimeChange(LocalTime.of(it.hour, index).toString())
                    }
                }
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                key(draft.itemId, draft.generation) {
                    TimingWheel("时", "停留小时", stayHourLabels,
                        stayHours.indexOf(selectedStayHour).coerceAtLeast(0), enabled,
                        Modifier.weight(1f).testTag("stay-hours-picker")) { index ->
                        val hours = stayHours[index]
                        if (hours == null) onStayMinutesChange("")
                        else onStayMinutesChange((hours * 60 + selectedStayMinute).toString())
                    }
                }
                TimingWheel("分", "停留分钟", stayMinuteLabels, selectedStayMinute.coerceIn(0, 60), enabled,
                    Modifier.weight(1f).testTag("stay-minutes-picker")) { index ->
                    val hours = selectedStayHour ?: 0
                    onStayMinutesChange((hours * 60 + index).toString())
                }
            }
        }
    }
}

@Composable
private fun TimingWheel(
    unit: String,
    label: String,
    values: List<String>,
    selected: Int,
    enabled: Boolean,
    modifier: Modifier,
    onSelected: (Int) -> Unit,
) {
    val currentOnSelected = rememberUpdatedState(onSelected)
    val currentEnabled = rememberUpdatedState(enabled)
    val color = MaterialTheme.colorScheme.primary.toArgb()
    val textSize = with(LocalDensity.current) { 16.sp.toPx() }
    val selectionHeight = with(LocalDensity.current) { (16.sp.toDp() + 8.dp).coerceAtLeast(32.dp) }
    val wheelHeight = selectionHeight * 3
    Column(modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(unit, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box(Modifier.fillMaxWidth().height(wheelHeight).semantics {
            contentDescription = label
            stateDescription = values[selected]
            progressBarRangeInfo = ProgressBarRangeInfo(selected.toFloat(), 0f..values.lastIndex.toFloat(), values.size - 2)
            if (!enabled) disabled()
            setProgress { requested ->
                if (enabled && requested.isFinite()) {
                    onSelected(requested.roundToInt().coerceIn(values.indices)); true
                } else false
            }
            customActions = if (!enabled) emptyList() else listOf(
                CustomAccessibilityAction("增加$label") { onSelected((selected + 1).coerceAtMost(values.lastIndex)); true },
                CustomAccessibilityAction("减少$label") { onSelected((selected - 1).coerceAtLeast(0)); true },
            )
        }, contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxWidth().height(selectionHeight).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp)))
            AndroidView(
                modifier = Modifier.fillMaxWidth().height(wheelHeight).padding(horizontal = 2.dp),
                factory = { context ->
                    object : NumberPicker(context) {
                        override fun dispatchTouchEvent(event: MotionEvent): Boolean {
                            if (event.actionMasked == MotionEvent.ACTION_DOWN) parent?.requestDisallowInterceptTouchEvent(true)
                            val result = super.dispatchTouchEvent(event)
                            if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
                                parent?.requestDisallowInterceptTouchEvent(false)
                            }
                            return result
                        }
                    }.apply {
                        descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                        wrapSelectorWheel = false
                        setOnValueChangedListener { _, _, value ->
                            if (currentEnabled.value) currentOnSelected.value(value)
                        }
                    }
                },
                onRelease = { picker -> picker.setOnValueChangedListener(null) },
                update = { picker ->
                    if (picker.displayedValues?.toList() != values) {
                        picker.displayedValues = null
                        picker.minValue = 0
                        picker.maxValue = values.lastIndex
                        picker.displayedValues = values.toTypedArray()
                        picker.wrapSelectorWheel = false
                    }
                    if (picker.value != selected) picker.value = selected
                    picker.isEnabled = enabled
                    picker.alpha = if (enabled) 1f else 0.4f
                    if (Build.VERSION.SDK_INT >= 29) {
                        picker.textColor = color
                        picker.textSize = textSize
                        picker.selectionDividerHeight = 0
                    }
                },
            )
        }
    }
}
