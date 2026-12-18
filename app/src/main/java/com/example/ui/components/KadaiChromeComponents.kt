package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.UiStrings
import com.example.ui.theme.AppIcons
import com.example.ui.theme.BananaLeaf
import com.example.ui.theme.BananaLeafSoft
import com.example.ui.theme.FilterCoffee
import com.example.ui.theme.FilterCoffeeMuted
import com.example.ui.theme.KolamWhite
import com.example.ui.theme.Steel
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Turmeric

data class SegmentedTabOption(
    val label: String,
    val testTag: String? = null
)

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
                color = FilterCoffeeMuted
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = FilterCoffeeMuted,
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
                        tint = FilterCoffeeMuted,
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
            focusedContainerColor = SurfaceWhite,
            unfocusedContainerColor = SurfaceWhite,
            focusedBorderColor = BananaLeaf,
            unfocusedBorderColor = Steel,
            focusedTextColor = FilterCoffee,
            unfocusedTextColor = FilterCoffee,
            cursorColor = BananaLeaf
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
    Surface(
        shape = CircleShape,
        color = SurfaceMuted,
        border = BorderStroke(1.dp, Steel),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, option ->
                val selected = index == selectedIndex
                val bgColor by animateColorAsState(
                    targetValue = if (selected) BananaLeaf else Color.Transparent,
                    animationSpec = tween(160),
                    label = "segBg_$index"
                )
                val textColor by animateColorAsState(
                    targetValue = if (selected) Color.White else FilterCoffee,
                    animationSpec = tween(160),
                    label = "segFg_$index"
                )

                val horizontalPadding = if (options.size >= 3) 6.dp else 10.dp
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(CircleShape)
                        .drawBehind { drawRect(bgColor) }
                        .clickable { onSelect(index) }
                        .then(if (option.testTag != null) Modifier.testTag(option.testTag) else Modifier)
                        .padding(horizontal = horizontalPadding, vertical = 8.dp)
                ) {
                    Text(
                        text = option.label,
                        style = if (options.size >= 3) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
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
                color = FilterCoffee,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = CircleShape,
                    color = BananaLeafSoft,
                    border = BorderStroke(1.dp, BananaLeaf.copy(alpha = 0.35f)),
                    modifier = if (badgeTestTag != null) Modifier.testTag(badgeTestTag) else Modifier
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = BananaLeaf,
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
                    color = BananaLeaf
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = BananaLeaf,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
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
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .background(KolamWhite)
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, Steel),
            shadowElevation = 4.dp,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BottomDockItem(
                    icon = Icons.Rounded.Home,
                    label = strings.navHome,
                    selected = isHomeSelected,
                    onClick = onSelectHome,
                    tag = "bottom_nav_home",
                    modifier = Modifier.weight(1f)
                )
                BottomDockItem(
                    icon = AppIcons.ReceiptLong,
                    label = strings.navOrders,
                    selected = isOrdersSelected,
                    badgeCount = activeOrdersCount,
                    onClick = onSelectOrders,
                    tag = "bottom_nav_orders",
                    modifier = Modifier.weight(1f)
                )
                if (showNewOrderAction) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Turmeric,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onOpenNewOrder)
                                .semantics { contentDescription = strings.newOrder }
                                .testTag("bottom_nav_new_order")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = FilterCoffee,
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
                    onClick = onSelectSales,
                    tag = "bottom_nav_sales",
                    modifier = Modifier.weight(1f)
                )
                BottomDockItem(
                    icon = Icons.Rounded.Settings,
                    label = strings.navSettings,
                    selected = isSettingsSelected,
                    onClick = onSelectSettings,
                    tag = "bottom_nav_settings",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BottomDockItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0
) {
    val tintColor by animateColorAsState(
        targetValue = if (selected) BananaLeaf else FilterCoffeeMuted,
        animationSpec = tween(150),
        label = "dockTint_$tag"
    )
    val pillColor by animateColorAsState(
        targetValue = if (selected) BananaLeafSoft else Color.Transparent,
        animationSpec = tween(150),
        label = "dockPill_$tag"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(20.dp))
            .drawBehind { drawRect(pillColor) }
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = label }
            .testTag(tag)
            .padding(vertical = 5.dp, horizontal = 4.dp)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tintColor,
                modifier = Modifier.size(22.dp)
            )
            if (badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = BananaLeaf,
                    modifier = Modifier.offset(x = 7.dp, y = (-4).dp)
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                        color = Color.White,
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tintColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
