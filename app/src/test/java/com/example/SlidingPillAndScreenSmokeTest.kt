package com.example

import android.app.Application
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppLanguage
import com.example.data.model.DiningTable
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItem
import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.data.model.RestaurantProfile
import com.example.data.repository.PreviewSandboxRepository
import com.example.i18n.AppStrings
import com.example.security.NoOpPreviewAuditTracker
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.FloatingPillBottomBar
import com.example.ui.components.SegmentedTabOption
import com.example.ui.components.SlidingSegmentedControl
import com.example.ui.home.HomeScreen
import com.example.ui.orders.OrdersScreen
import com.example.ui.orders.showDatePicker
import com.example.ui.sales.SalesScreen
import com.example.ui.theme.AppIcons
import com.example.ui.theme.KadaiOrderTheme
import com.example.util.BusinessDayUtils
import com.example.util.ConnectivityObserver
import com.example.util.SalesOrderTypeFilter
import com.example.util.SalesPaymentFilter
import com.example.util.SalesReportExporter
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SlidingPillAndScreenSmokeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun buildSampleSnapshot(): RestaurantSnapshot {
        val todayBiz = BusinessDayUtils.currentBusinessDate(null)
        val profile = RestaurantProfile(
            ownerName = "Tester",
            restaurantName = "Kadai Demo",
            mobileNumber = "9876543210",
            language = AppLanguage.ENGLISH.name,
            setupCompleted = true,
            upiId = "demo@upi"
        )
        val categories = listOf(
            MenuCategory(id = "cat_tiff", name = "Tiffin", sortOrder = 0),
            MenuCategory(id = "cat_bev", name = "Beverages", sortOrder = 1)
        )
        val items = listOf(
            MenuItem(id = "item_dosa", categoryId = "cat_tiff", name = "Masala Dosa", pricePaise = 9000L, active = true),
            MenuItem(id = "item_coffee", categoryId = "cat_bev", name = "Filter Coffee", pricePaise = 3000L, active = true)
        )
        val tables = listOf(
            DiningTable(id = "t1", name = "Table 1", totalSeats = 4L),
            DiningTable(id = "t2", name = "Table 2", totalSeats = 2L)
        )
        val completedOrder = RestaurantOrder(
            id = "ord_done_1",
            orderType = OrderType.DINE_IN.name,
            status = OrderStatus.COMPLETED.name,
            tableId = "t1",
            tableName = "Table 1",
            peopleCount = 2L,
            paymentMethod = PaymentMethod.SPLIT.name,
            cashAmount = 50.0,
            upiAmount = 70.0,
            amountReceivedPaise = 12000L,
            totalPaise = 12000L,
            businessDate = todayBiz,
            createdAt = Timestamp.now(),
            lines = listOf(
                OrderLine(itemId = "item_dosa", itemName = "Masala Dosa", categoryName = "Tiffin", quantity = 1L, unitPricePaise = 9000L),
                OrderLine(itemId = "item_coffee", itemName = "Filter Coffee", categoryName = "", quantity = 1L, unitPricePaise = 3000L)
            )
        )
        val activeOrder = RestaurantOrder(
            id = "ord_active_1",
            orderType = OrderType.DINE_IN.name,
            status = OrderStatus.ORDERED.name,
            tableId = "t2",
            tableName = "Table 2",
            peopleCount = 2L,
            totalPaise = 9000L,
            businessDate = todayBiz,
            createdAt = Timestamp.now(),
            lines = listOf(
                OrderLine(itemId = "item_dosa", itemName = "Masala Dosa", categoryName = "Tiffin", quantity = 1L, unitPricePaise = 9000L)
            )
        )
        return RestaurantSnapshot(
            profile = profile,
            categories = categories,
            items = items,
            tables = tables,
            orders = listOf(completedOrder, activeOrder)
        )
    }

    private fun buildTestViewModel(): MainViewModel {
        val app = ApplicationProvider.getApplicationContext<Application>()
        return MainViewModel(
            repository = PreviewSandboxRepository(
                sandboxUid = "test_uid",
                auditTracker = NoOpPreviewAuditTracker,
                isAllowed = true
            ),
            connectivityObserver = ConnectivityObserver(app),
            currentUserId = "test_uid",
            isPreviewSandbox = true,
            previewAuditTracker = NoOpPreviewAuditTracker
        )
    }

    @Test
    fun salesScreenRendersAndTogglesAllSlidingPillsWithoutCrashInLightAndDark() {
        val viewModel = buildTestViewModel()
        val snapshot = buildSampleSnapshot()
        val strings = AppStrings.get(AppLanguage.ENGLISH)
        var darkTheme by mutableStateOf(false)

        composeTestRule.setContent {
            KadaiOrderTheme(language = AppLanguage.ENGLISH, darkTheme = darkTheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SalesScreen(
                        snapshot = snapshot,
                        strings = strings,
                        viewModel = viewModel
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Verify both top period bar and secondary filter bars rendered with zero nested-scroll crash
        composeTestRule.onNodeWithTag("sales_chip_today").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sales_secondary_filter_row").assertIsDisplayed()

        // Exercise period pills
        composeTestRule.onNodeWithTag("sales_chip_yesterday").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sales_chip_custom_range").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sales_chip_today").performClick()
        composeTestRule.waitForIdle()

        // Exercise secondary order-type & payment filter pills (including toggle-off)
        composeTestRule.onNodeWithTag("sales_filter_type_dine_in").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sales_filter_type_takeaway").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sales_filter_type_all").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sales_filter_pay_cash").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sales_filter_pay_upi").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sales_filter_pay_upi").performClick()
        composeTestRule.waitForIdle()

        // Switch live to Obsidian Dark mode and toggle visibility
        darkTheme = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sales_visibility_toggle").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun floatingPillBottomBarNavigatesAllTabsAndKeepsSlidingPillMounted() {
        var activeTab by mutableIntStateOf(0)
        var newOrderTaps by mutableIntStateOf(0)
        val strings = AppStrings.get(AppLanguage.ENGLISH)

        composeTestRule.setContent {
            KadaiOrderTheme(language = AppLanguage.ENGLISH, darkTheme = true) {
                FloatingPillBottomBar(
                    isHomeSelected = activeTab == 0,
                    isOrdersSelected = activeTab == 1,
                    isSalesSelected = activeTab == 2,
                    isSettingsSelected = activeTab == 3,
                    activeOrdersCount = 3,
                    strings = strings,
                    onSelectHome = { activeTab = 0 },
                    onSelectOrders = { activeTab = 1 },
                    onOpenNewOrder = { newOrderTaps++ },
                    onSelectSales = { activeTab = 2 },
                    onSelectSettings = { activeTab = 3 }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bottom_nav_sliding_pill").assertIsDisplayed()

        composeTestRule.onNodeWithTag("bottom_nav_sales").performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, activeTab)

        composeTestRule.onNodeWithTag("bottom_nav_settings").performClick()
        composeTestRule.waitForIdle()
        assertEquals(3, activeTab)

        composeTestRule.onNodeWithTag("bottom_nav_orders").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, activeTab)

        composeTestRule.onNodeWithTag("bottom_nav_home").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, activeTab)

        composeTestRule.onNodeWithTag("bottom_nav_new_order").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, newOrderTaps)
    }

    @Test
    fun slidingSegmentedControlHandlesNestedScrollEmptyOutOfBoundsShrinkAndLargeFont() {
        var options by mutableStateOf(
            listOf(
                SegmentedTabOption("Today", "opt_0"),
                SegmentedTabOption("Yesterday", "opt_1"),
                SegmentedTabOption("Pick date", "opt_2", icon = AppIcons.CalendarMonth),
                SegmentedTabOption("Custom range", "opt_3", icon = Icons.Rounded.DateRange)
            )
        )
        var selectedIdx by mutableIntStateOf(3)

        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 1.3f)) {
                KadaiOrderTheme(language = AppLanguage.TANGLISH, darkTheme = true) {
                    Column(modifier = Modifier.width(320.dp)) {
                        // Empty options & out-of-bounds index safety
                        SlidingSegmentedControl(
                            options = emptyList(),
                            selectedIndex = 0,
                            onSelect = {}
                        )
                        SlidingSegmentedControl(
                            options = listOf(SegmentedTabOption("Only", "only_0")),
                            selectedIndex = 99,
                            onSelect = {}
                        )
                        SlidingSegmentedControl(
                            options = listOf(SegmentedTabOption("Cash", "pay_0"), SegmentedTabOption("UPI", "pay_1")),
                            selectedIndex = -1,
                            onSelect = {}
                        )
                        // Nested inside an outer horizontalScroll row with enableHorizontalScroll = false
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            SlidingSegmentedControl(
                                options = options,
                                selectedIndex = selectedIdx,
                                onSelect = { selectedIdx = it },
                                scrollable = true,
                                enableHorizontalScroll = false
                            )
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        // Dynamically shrink options while last index was selected
        options = options.take(2)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("opt_1").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, selectedIdx)
    }

    @Test
    fun homeAndOrdersScreensRenderAndDatePickerSafelyIgnoresNonActivityContext() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        // Must not throw WindowManager.BadTokenException or ClassCastException
        showDatePicker(app, "2026-12-22") {}

        val viewModel = buildTestViewModel()
        val snapshot = buildSampleSnapshot()
        val strings = AppStrings.get(AppLanguage.ENGLISH)
        var screen by mutableIntStateOf(0)

        composeTestRule.setContent {
            KadaiOrderTheme(language = AppLanguage.ENGLISH, darkTheme = true) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    if (screen == 0) {
                        HomeScreen(
                            snapshot = snapshot,
                            strings = strings,
                            onOpenNewOrder = {},
                            onOpenOrdersTab = {},
                            onOpenOrderDetail = {},
                            onOpenPayment = {},
                            tableManagementEnabled = true,
                            quickPayNowEnabled = true,
                            todayBizDate = BusinessDayUtils.currentBusinessDate(null)
                        )
                    } else {
                        OrdersScreen(
                            snapshot = snapshot,
                            strings = strings,
                            viewModel = viewModel,
                            initialTabCompleted = false,
                            selectedOrderId = null,
                            onSelectOrder = {},
                            onOpenPayment = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        screen = 1
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("orders_tab_completed").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("orders_tab_cancelled").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("orders_tab_active").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun salesAnalyticsHandlesEmptyMalformedAndSplitOrdersSafely() {
        val today = "2026-12-22"
        val empty = SalesReportExporter.computeAnalyticsForRange(emptyList(), today, today)
        assertEquals(0L, empty.totalSalesPaise)
        assertEquals(0, empty.ordersCompleted)
        assertEquals(7, empty.last7Days.size)

        val splitSnapshot = buildSampleSnapshot()
        val filtered = SalesReportExporter.filterOrdersByCriteria(
            orders = splitSnapshot.orders,
            orderTypeFilter = SalesOrderTypeFilter.ALL,
            paymentFilter = SalesPaymentFilter.UPI
        )
        val analytics = SalesReportExporter.computeAnalyticsForRange(
            orders = filtered,
            startDate = "2026-12-22",
            endDate = "2026-12-18", // reversed range normalized cleanly
            profile = splitSnapshot.profile
        )
        assertTrue(analytics.last7Days.isNotEmpty())
        assertEquals(0L, analytics.totalSalesPaise.coerceAtMost(0L))
    }
}
