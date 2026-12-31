package com.yangchengwei.easytrip.itinerary.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.ComposeTestRule

fun ComposeTestRule.selectArrivalTime(hour: Int, minute: Int) {
    expandTimingIfNeeded()
    require(hour in 0..23)
    require(minute in 0..59)
    onNodeWithTag("arrival-hour-picker").performSemanticsAction(SemanticsActions.SetProgress) { it((hour + 1).toFloat()) }
    onNodeWithTag("arrival-minute-picker").performSemanticsAction(SemanticsActions.SetProgress) { it(minute.toFloat()) }
}

fun ComposeTestRule.selectStayHours(hours: Int) {
    expandTimingIfNeeded()
    require(hours in 0..23)
    // Index 0 is "未设置", so hour h lives at h + 1.
    onNodeWithTag("stay-hours-picker").performSemanticsAction(SemanticsActions.SetProgress) { it((hours + 1).toFloat()) }
}

fun ComposeTestRule.selectStayMinutes(minutes: Int) {
    expandTimingIfNeeded()
    require(minutes in 0..60)
    onNodeWithTag("stay-minutes-picker").performSemanticsAction(SemanticsActions.SetProgress) { it(minutes.toFloat()) }
}

fun ComposeTestRule.assertArrivalTime(hour: Int, minute: Int) {
    expandTimingIfNeeded()
    onNodeWithTag("arrival-hour-picker").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, hour.toString().padStart(2, '0')))
    onNodeWithTag("arrival-minute-picker").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, minute.toString().padStart(2, '0')))
}

fun ComposeTestRule.assertStayHours(hours: String) {
    expandTimingIfNeeded()
    onNodeWithTag("stay-hours-picker").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, hours))
}

fun ComposeTestRule.expandTimingIfNeeded() {
    if (onAllNodesWithTag("arrival-hour-picker").fetchSemanticsNodes().isEmpty() &&
        onAllNodesWithTag("itinerary-timing-toggle").fetchSemanticsNodes().isNotEmpty()) {
        onNodeWithTag("itinerary-timing-toggle").performScrollTo().performClick()
    }
}
