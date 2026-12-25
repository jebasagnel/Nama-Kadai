package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.i18n.UiStrings
import com.example.ui.theme.AppIcons
import com.example.ui.theme.KadaiTheme
import kotlin.math.abs

@Composable
fun KadaiPillSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    clearDescription: String,
    modifier: Modifier = Modifier,
    inputTestTag: String? = null
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = placeholder,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = KadaiTheme.colors.filterCoffeeMuted
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = KadaiTheme.colors.filterCoffeeMuted,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = clearDescription,
                        tint = KadaiTheme.colors.filterCoffeeMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else {
            null
        },
        singleLine = true,
        shape = CircleShape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = KadaiTheme.colors.surfaceWhite,
            unfocusedContainerColor = KadaiTheme.colors.surfaceWhite,
            focusedBorderColor = KadaiTheme.colors.bananaLeaf,
            unfocusedBorderColor = KadaiTheme.colors.steel,
            focusedTextColor = KadaiTheme.colors.filterCoffee,
            unfocusedTextColor = KadaiTheme.colors.filterCoffee,
            cursorColor = KadaiTheme.colors.bananaLeaf
        ),
        modifier = modifier
            .heightIn(min = 52.dp)
            .then(if (inputTestTag != null) Modifier.testTag(inputTestTag) else Modifier)
    )
}

@Composable
fun KadaiSegmentedTabs(
    options: List<SegmentedTabOption>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    SlidingSegmentedControl(
        options = options,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        modifier = modifier
    )
}

@Composable
fun SectionHeaderWithAction(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    actionTestTag: String? = null,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    badgeTestTag: String? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = KadaiTheme.colors.filterCoffee,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = CircleShape,
                    color = KadaiTheme.colors.bananaLeafSoft,
                    border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf.copy(alpha = 0.35f)),
                    modifier = if (badgeTestTag != null) Modifier.testTag(badgeTestTag) else Modifier
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = KadaiTheme.colors.bananaLeaf,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
        if (actionLabel != null && onActionClick != null) {
            TextButton(
                onClick = onActionClick,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .then(if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = KadaiTheme.colors.bananaLeaf
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = KadaiTheme.colors.bananaLeaf,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

val FloatingBottomBarClearance = 96.dp
val FloatingActionPillClearance = 104.dp
val FloatingDetailActionClearance = 152.dp
val LocalFloatingBottomBarInset = compositionLocalOf { 0.dp }

internal fun resolveDockTabIndex(
    isHomeSelected: Boolean,
    isOrdersSelected: Boolean,
    isSalesSelected: Boolean,
    isSettingsSelected: Boolean
): Int = when {
    isHomeSelected -> 0
    isOrdersSelected -> 1
    isSalesSelected -> 2
    isSettingsSelected -> 3
    else -> -1
}

@Composable
fun FloatingPillBottomBar(
    isHomeSelected: Boolean,
    isOrdersSelected: Boolean,
    isSalesSelected: Boolean,
    isSettingsSelected: Boolean,
    activeOrdersCount: Int,
    strings: UiStrings,
    onSelectHome: () -> Unit,
    onSelectOrders: () -> Unit,
    onOpenNewOrder: () -> Unit,
    onSelectSales: () -> Unit,
    onSelectSettings: () -> Unit,
    modifier: Modifier = Modifier,
    showNewOrderAction: Boolean = true
) {
    val barShape = RoundedCornerShape(34.dp)
    val isDark = KadaiTheme.colors.isDark
    val dockSurfaceColor = if (isDark) {
        KadaiTheme.colors.surfaceMuted.copy(alpha = 0.94f)
    } else {
        KadaiTheme.colors.surfaceWhite.copy(alpha = 0.93f)
    }
    val shadowAmbient = if (isDark) Color.Black.copy(alpha = 0.40f) else KadaiTheme.colors.filterCoffee.copy(alpha = 0.14f)
    val shadowSpot = if (isDark) Color.Black.copy(alpha = 0.55f) else KadaiTheme.colors.filterCoffee.copy(alpha = 0.18f)
    val haptics = rememberKadaiHaptics()

    val activeIndex = resolveDockTabIndex(
        isHomeSelected = isHomeSelected,
        isOrdersSelected = isOrdersSelected,
        isSalesSelected = isSalesSelected,
        isSettingsSelected = isSettingsSelected
    )
    val density = LocalDensity.current
    val itemCoordsMap = remember { mutableMapOf<Int, LayoutCoordinates>() }
    var trackCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val slotBoundsPx = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }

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

    val activeSlotPx = if (activeIndex >= 0) slotBoundsPx[activeIndex] else null

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp)
    ) {
        Surface(
            shape = barShape,
            color = dockSurfaceColor,
            border = BorderStroke(1.dp, KadaiTheme.colors.steel.copy(alpha = 0.9f)),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = 14.dp,
                    shape = barShape,
                    ambientColor = shadowAmbient,
                    spotColor = shadowSpot,
                    clip = false
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 7.dp)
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
                        color = KadaiTheme.colors.bananaLeafSoft,
                        shape = RoundedCornerShape(22.dp),
                        testTag = "bottom_nav_sliding_pill",
                        labelPrefix = "dockSlidingPill",
                        modifier = Modifier
                            .matchParentSize()
                            .zIndex(0f)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    BottomDockItem(
                        icon = Icons.Rounded.Home,
                        label = strings.navHome,
                        selected = isHomeSelected,
                        dockSurfaceColor = dockSurfaceColor,
                        onClick = onSelectHome,
                        tag = "bottom_nav_home",
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { coords ->
                                itemCoordsMap[0] = coords
                                updateSlotBound(0, coords, trackCoords)
                            }
                    )
                    BottomDockItem(
                        icon = AppIcons.ReceiptLong,
                        label = strings.navOrders,
                        selected = isOrdersSelected,
                        badgeCount = activeOrdersCount,
                        dockSurfaceColor = dockSurfaceColor,
                        onClick = onSelectOrders,
                        tag = "bottom_nav_orders",
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { coords ->
                                itemCoordsMap[1] = coords
                                updateSlotBound(1, coords, trackCoords)
                            }
                    )
                    if (showNewOrderAction) {
                        val fabInteraction = remember { MutableInteractionSource() }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .padding(horizontal = 6.dp)
                                .zIndex(2f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = KadaiTheme.colors.turmeric,
                                modifier = Modifier
                                    .size(54.dp)
                                    .tactilePressScale(fabInteraction, pressedScale = 0.92f)
                                    .shadow(
                                        elevation = 5.dp,
                                        shape = CircleShape,
                                        ambientColor = shadowAmbient,
                                        spotColor = shadowSpot,
                                        clip = false
                                    )
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = fabInteraction,
                                        indication = LocalIndication.current
                                    ) {
                                        haptics.tick()
                                        onOpenNewOrder()
                                    }
                                    .semantics { contentDescription = strings.newOrder }
                                    .testTag("bottom_nav_new_order")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = KadaiTheme.colors.onTurmeric,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                    }
                    BottomDockItem(
                        icon = AppIcons.BarChart,
                        label = strings.navSales,
                        selected = isSalesSelected,
                        dockSurfaceColor = dockSurfaceColor,
                        onClick = onSelectSales,
                        tag = "bottom_nav_sales",
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { coords ->
                                itemCoordsMap[2] = coords
                                updateSlotBound(2, coords, trackCoords)
                            }
                    )
                    BottomDockItem(
                        icon = Icons.Rounded.Settings,
                        label = strings.navSettings,
                        selected = isSettingsSelected,
                        dockSurfaceColor = dockSurfaceColor,
                        onClick = onSelectSettings,
                        tag = "bottom_nav_settings",
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { coords ->
                                itemCoordsMap[3] = coords
                                updateSlotBound(3, coords, trackCoords)
                            }
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomDockItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    dockSurfaceColor: Color,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0
) {
    val tintColor by animateColorAsState(
        targetValue = if (selected) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.filterCoffeeMuted,
        animationSpec = tween(220),
        label = "dockTint_$tag"
    )
    val badgeRingColor by animateColorAsState(
        targetValue = if (selected) KadaiTheme.colors.bananaLeafSoft else dockSurfaceColor,
        animationSpec = tween(220),
        label = "dockBadgeRing_$tag"
    )

    val haptics = rememberKadaiHaptics()
    val itemInteraction = remember { MutableInteractionSource() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        modifier = modifier
            .heightIn(min = 52.dp)
            .tactilePressScale(itemInteraction, pressedScale = 0.94f)
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = itemInteraction,
                indication = LocalIndication.current
            ) {
                haptics.tick()
                onClick()
            }
            .semantics(mergeDescendants = true) { contentDescription = label }
            .testTag(tag)
            .padding(vertical = 6.dp, horizontal = 4.dp)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tintColor,
                modifier = Modifier.size(23.dp)
            )
            if (badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = KadaiTheme.colors.bananaLeaf,
                    border = BorderStroke(1.5.dp, badgeRingColor),
                    modifier = Modifier
                        .offset(x = 9.dp, y = (-5).dp)
                        .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                            color = KadaiTheme.colors.onBananaLeaf,
                            fontSize = 10.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                lineHeight = 11.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                lineHeight = 13.sp
            ),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tintColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Shared floating pill container for bottom order-taking / review / payment actions.
 * Keeps outer area strictly transparent so list content scrolls smoothly underneath
 * instead of clipping against a solid docked bar.
 */
@Composable
fun FloatingOrderActionPill(
    containerColor: Color,
    borderColor: Color = Color.Transparent,
    shape: RoundedCornerShape = RoundedCornerShape(34.dp),
    maxWidth: androidx.compose.ui.unit.Dp = 700.dp,
    applyNavigationBarsPadding: Boolean = false,
    modifier: Modifier = Modifier,
    surfaceModifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isDark = KadaiTheme.colors.isDark
    val shadowAmbient = if (isDark) Color.Black.copy(alpha = 0.44f) else KadaiTheme.colors.filterCoffee.copy(alpha = 0.16f)
    val shadowSpot = if (isDark) Color.Black.copy(alpha = 0.58f) else KadaiTheme.colors.filterCoffee.copy(alpha = 0.22f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .then(if (applyNavigationBarsPadding) Modifier.navigationBarsPadding() else Modifier)
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp)
    ) {
        Surface(
            shape = shape,
            color = containerColor,
            border = if (borderColor.alpha > 0f) BorderStroke(1.dp, borderColor) else null,
            modifier = surfaceModifier
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .shadow(
                    elevation = 14.dp,
                    shape = shape,
                    ambientColor = shadowAmbient,
                    spotColor = shadowSpot,
                    clip = false
                )
        ) {
            content()
        }
    }
}
