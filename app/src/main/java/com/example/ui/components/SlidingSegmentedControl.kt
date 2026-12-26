package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.ui.theme.KadaiTheme
import kotlin.math.abs

data class SegmentedTabOption(
    val label: String,
    val testTag: String? = null,
    val icon: ImageVector? = null,
    val enabled: Boolean = true
)

internal fun clampSelectedSegmentIndex(selectedIndex: Int, optionCount: Int): Int {
    if (optionCount <= 0) return -1
    if (selectedIndex !in 0 until optionCount) return -1
    return selectedIndex
}

@Composable
fun SlidingTabIndicator(
    targetOffsetX: Dp,
    targetWidth: Dp,
    color: Color,
    shape: Shape = CircleShape,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    labelPrefix: String = "slidingPill"
) {
    val springSpec = remember {
        spring<Dp>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    }
    val pillOffsetX by animateDpAsState(
        targetValue = targetOffsetX,
        animationSpec = springSpec,
        label = "${labelPrefix}X"
    )
    val pillWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = springSpec,
        label = "${labelPrefix}Width"
    )

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .offset { IntOffset(pillOffsetX.roundToPx(), 0) }
                .width(pillWidth.coerceAtLeast(0.dp))
                .clip(shape)
                .background(color)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        )
    }
}

/**
 * Reusable sliding segmented-pill control.
 * When placed inside an already horizontally scrollable parent (e.g. a `Row(Modifier.horizontalScroll(...))`),
 * set [scrollable] = `true` and [enableHorizontalScroll] = `false` so the outer container owns scrolling
 * and Compose never throws an infinite-width nested scroll exception.
 */
@Composable
fun SlidingSegmentedControl(
    options: List<SegmentedTabOption>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false,
    enableHorizontalScroll: Boolean = scrollable,
    containerColor: Color = KadaiTheme.colors.surfaceMuted,
    borderColor: Color = KadaiTheme.colors.steel,
    indicatorColor: Color = KadaiTheme.colors.bananaLeaf,
    activeContentColor: Color = KadaiTheme.colors.onBananaLeaf,
    inactiveContentColor: Color = KadaiTheme.colors.filterCoffee,
    containerShape: Shape = CircleShape,
    indicatorShape: Shape = CircleShape,
    minSegmentHeight: Dp = 48.dp,
    segmentTextStyle: TextStyle? = null,
    scrollablePadding: PaddingValues = PaddingValues(0.dp),
    indicatorTestTag: String? = null,
    labelPrefix: String = "seg",
    hapticsEnabled: Boolean = true
) {
    if (options.isEmpty()) return

    val safeSelectedIndex = clampSelectedSegmentIndex(selectedIndex, options.size)
    val density = LocalDensity.current
    val itemCoordsMap = remember { mutableMapOf<Int, LayoutCoordinates>() }
    var trackCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val slotBoundsPx = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }

    SideEffect {
        val validIndices = options.indices.toSet()
        if (itemCoordsMap.keys.any { it !in validIndices }) {
            itemCoordsMap.keys.retainAll(validIndices)
        }
        if (slotBoundsPx.keys.any { it !in validIndices }) {
            slotBoundsPx.keys.retainAll(validIndices)
        }
    }

    fun updateSlotBound(index: Int, itemCoords: LayoutCoordinates, container: LayoutCoordinates?) {
        if (container == null || !container.isAttached || !itemCoords.isAttached) return
        val localX = runCatching { container.localPositionOf(itemCoords, Offset.Zero).x }.getOrNull() ?: return
        val widthPx = itemCoords.size.width.toFloat()
        if (!localX.isFinite() || !widthPx.isFinite() || widthPx <= 0f) return
        val safeLocalX = localX.coerceAtLeast(0f)
        val prev = slotBoundsPx[index]
        if (prev == null || abs(prev.first - safeLocalX) > 0.5f || abs(prev.second - widthPx) > 0.5f) {
            slotBoundsPx[index] = safeLocalX to widthPx
        }
    }

    val activeSlotPx = if (safeSelectedIndex >= 0) slotBoundsPx[safeSelectedIndex] else null
    val haptics = rememberKadaiHaptics(enabled = hapticsEnabled)

    val trackContent: @Composable () -> Unit = {
        Surface(
            shape = containerShape,
            color = containerColor,
            border = BorderStroke(0.75.dp, borderColor.copy(alpha = 0.7f)),
            modifier = if (scrollable) Modifier else Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .then(if (scrollable) Modifier else Modifier.fillMaxWidth())
                    .padding(4.dp)
                    .onGloballyPositioned { coords ->
                        trackCoords = coords
                        itemCoordsMap.forEach { (idx, childCoords) ->
                            updateSlotBound(idx, childCoords, coords)
                        }
                    }
            ) {
                if (activeSlotPx != null) {
                    val targetOffsetDp = with(density) { activeSlotPx.first.toDp() }
                    val targetWidthDp = with(density) { activeSlotPx.second.toDp() }
                    SlidingTabIndicator(
                        targetOffsetX = targetOffsetDp,
                        targetWidth = targetWidthDp,
                        color = indicatorColor,
                        shape = indicatorShape,
                        testTag = indicatorTestTag,
                        labelPrefix = "${labelPrefix}SlidingPill",
                        modifier = Modifier
                            .matchParentSize()
                            .zIndex(0f)
                    )
                }

                Row(
                    modifier = Modifier
                        .then(if (scrollable) Modifier else Modifier.fillMaxWidth())
                        .zIndex(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val resolvedStyle = segmentTextStyle ?: when {
                        scrollable -> MaterialTheme.typography.labelLarge
                        options.size >= 3 -> MaterialTheme.typography.labelMedium
                        else -> MaterialTheme.typography.labelLarge
                    }
                    val horizontalPadding = when {
                        scrollable -> 14.dp
                        options.size >= 3 -> 6.dp
                        else -> 10.dp
                    }

                    options.forEachIndexed { index, option ->
                        val isSelected = index == safeSelectedIndex
                        val targetFg = when {
                            !option.enabled -> inactiveContentColor.copy(alpha = 0.45f)
                            isSelected -> activeContentColor
                            else -> inactiveContentColor
                        }
                        val contentColor by animateColorAsState(
                            targetValue = targetFg,
                            animationSpec = tween(200),
                            label = "${labelPrefix}Fg_$index"
                        )

                        val segmentInteraction = remember(index) { MutableInteractionSource() }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .then(
                                    if (scrollable) {
                                        Modifier.widthIn(min = 48.dp)
                                    } else {
                                        Modifier.weight(1f)
                                    }
                                )
                                .heightIn(min = minSegmentHeight)
                                .tactilePressScale(segmentInteraction, pressedScale = 0.96f)
                                .clip(indicatorShape)
                                .onGloballyPositioned { coords ->
                                    itemCoordsMap[index] = coords
                                    updateSlotBound(index, coords, trackCoords)
                                }
                                .clickable(
                                    interactionSource = segmentInteraction,
                                    indication = androidx.compose.foundation.LocalIndication.current,
                                    enabled = option.enabled
                                ) {
                                    haptics.tick()
                                    onSelect(index)
                                }
                                .semantics {
                                    role = Role.Tab
                                    selected = isSelected
                                }
                                .then(if (option.testTag != null) Modifier.testTag(option.testTag) else Modifier)
                                .padding(horizontal = horizontalPadding, vertical = 8.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (option.icon != null) {
                                    Icon(
                                        imageVector = option.icon,
                                        contentDescription = null,
                                        tint = contentColor,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Text(
                                    text = option.label,
                                    style = resolvedStyle,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = contentColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (scrollable && enableHorizontalScroll) {
        Box(
            modifier = modifier
                .horizontalScroll(rememberScrollState())
                .padding(scrollablePadding)
        ) {
            trackContent()
        }
    } else if (scrollable) {
        Box(
            modifier = modifier.padding(scrollablePadding)
        ) {
            trackContent()
        }
    } else {
        Box(modifier = modifier.fillMaxWidth()) {
            trackContent()
        }
    }
}
