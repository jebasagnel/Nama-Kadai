package com.example.ui.orders

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Search
import com.example.ui.theme.AppIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.data.model.DiningTable
import com.example.data.model.MenuItem
import com.example.data.model.OrderLine
import com.example.data.model.OrderType
import com.example.data.model.RestaurantOrder
import com.example.data.model.TableSeatAllocation
import com.example.i18n.UiStrings
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.InteractiveChairPicker
import com.example.ui.components.ItemThumbnail
import com.example.ui.components.MergeTablesDialog
import com.example.ui.components.QuantityStepper
import com.example.ui.components.TableSeatCard
import com.example.ui.theme.BananaLeaf
import com.example.ui.theme.BananaLeafSoft
import com.example.ui.theme.Chilli
import com.example.ui.theme.FilterCoffee
import com.example.ui.theme.FilterCoffeeMuted
import com.example.ui.theme.KolamWhite
import com.example.ui.theme.Steel
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TurmericSoft
import com.example.util.BusinessDayUtils

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NewOrderScreen(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onOpenSettings: () -> Unit,
    onOrderSaved: () -> Unit,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val activeItems = remember(snapshot.items) { snapshot.items.filter { it.active && !it.archived } }
    val hasValidMenu = remember(snapshot.categories, activeItems) {
        snapshot.categories.isNotEmpty() && activeItems.isNotEmpty()
    }

    var step by remember { mutableIntStateOf(1) }
    var orderType by remember { mutableStateOf<OrderType?>(null) }
    var selectedTable by remember { mutableStateOf<DiningTable?>(null) }
    var selectedChairIndices by remember { mutableStateOf(emptySet<Int>()) }
    var peopleCount by remember { mutableIntStateOf(1) }
    var mergedSeatsByTable by remember { mutableStateOf<Map<String, Set<Int>>>(emptyMap()) }
    var showMergeTablesDialog by remember { mutableStateOf(false) }
    var customerName by remember { mutableStateOf("") }

    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    val cartQuantities = remember { mutableStateMapOf<String, Int>() }

    var showDiscardDialog by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var conflictOrder by remember { mutableStateOf<RestaurantOrder?>(null) }

    val mergedAllocations = remember(snapshot.tables, snapshot.orders, mergedSeatsByTable, selectedTable?.id) {
        snapshot.tables.mapNotNull { tbl ->
            if (tbl.id == selectedTable?.id) return@mapNotNull null
            val free = snapshot.freeSeatsForTable(tbl)
            val count = (mergedSeatsByTable[tbl.id]?.size ?: 0).coerceAtMost(free)
            if (count > 0) {
                TableSeatAllocation(tableId = tbl.id, tableName = tbl.name, seatsCount = count.toLong())
            } else {
                null
            }
        }
    }
    val totalGuestsWithMerged = if (orderType == OrderType.DINE_IN) {
        peopleCount + mergedAllocations.sumOf { it.seatsCount.toInt() }
    } else {
        0
    }

    val hasCartItems by remember { derivedStateOf { cartQuantities.values.any { it > 0 } } }

    val handleBack: () -> Unit = {
        if (step > 1) {
            if (step == 3 && hasCartItems) {
                showDiscardDialog = true
            } else {
                step -= 1
            }
        } else {
            onExit()
        }
    }

    BackHandler(onBack = handleBack)

    val cartLines by remember(snapshot.items, snapshot.categories) {
        derivedStateOf {
            val catNames = snapshot.categories.associate { it.id to it.name }
            val itemsById = snapshot.items.associateBy { it.id }
            cartQuantities.entries
                .filter { it.value > 0 }
                .mapNotNull { (itemId, qty) ->
                    val item = itemsById[itemId] ?: return@mapNotNull null
                    OrderLine(
                        itemId = item.id,
                        itemName = item.name,
                        categoryId = item.categoryId,
                        categoryName = catNames[item.categoryId].orEmpty(),
                        unitPricePaise = item.pricePaise,
                        quantity = qty.toLong()
                    )
                }
        }
    }
    val cartTotalPaise by remember { derivedStateOf { cartLines.sumOf { it.lineTotalPaise } } }
    val cartItemCount by remember { derivedStateOf { cartLines.sumOf { it.quantity.toInt() } } }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Scaffold(
            containerColor = KolamWhite,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BananaLeaf,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(onClick = handleBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = {
                    Text(
                        text = if (step == 4) strings.reviewOrderTitle else strings.newOrder,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            if (!hasValidMenu) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, Steel),
                        modifier = Modifier.widthIn(max = 460.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = strings.setupNeedsMenuMsg,
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center,
                                color = FilterCoffee
                            )
                            Button(
                                onClick = onOpenSettings,
                                colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf)
                            ) {
                                Text(strings.navSettings)
                            }
                        }
                    }
                }
            } else {
                when (step) {
                    1 -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 560.dp)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = strings.chooseOrderType,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = FilterCoffee
                                )
                                OrderTypeCard(
                                    icon = AppIcons.Restaurant,
                                    title = strings.dineInLabel,
                                    subtitle = strings.dineInSub,
                                    tint = BananaLeaf,
                                    bg = BananaLeafSoft,
                                    onClick = {
                                        orderType = OrderType.DINE_IN
                                        step = 2
                                    },
                                    testTag = "order_type_dine_in"
                                )
                                OrderTypeCard(
                                    icon = AppIcons.TakeoutDining,
                                    title = strings.takeawayLabel,
                                    subtitle = strings.takeawaySub,
                                    tint = FilterCoffee,
                                    bg = TurmericSoft,
                                    onClick = {
                                        orderType = OrderType.TAKEAWAY
                                        step = 2
                                    },
                                    testTag = "order_type_takeaway"
                                )
                            }
                        }
                    }

                    2 -> {
                        if (orderType == OrderType.DINE_IN) {
                            if (snapshot.tables.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = MaterialTheme.shapes.large,
                                        color = SurfaceWhite,
                                        border = BorderStroke(1.dp, Steel),
                                        modifier = Modifier.widthIn(max = 460.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            Text(
                                                text = strings.addTableInSettingsMsg,
                                                style = MaterialTheme.typography.bodyLarge,
                                                textAlign = TextAlign.Center,
                                                color = FilterCoffee
                                            )
                                            Button(
                                                onClick = onOpenSettings,
                                                colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf)
                                            ) {
                                                Text(strings.navSettings)
                                            }
                                        }
                                    }
                                }
                            } else {
                                val currentSelected = selectedTable?.let { sel ->
                                    snapshot.tables.firstOrNull { it.id == sel.id }
                                }
                                val currentTotalSeats = currentSelected?.totalSeats?.toInt()?.coerceAtLeast(1) ?: 0
                                val currentFree = currentSelected?.let { snapshot.freeSeatsForTable(it) } ?: 0
                                val currentTaken = (currentTotalSeats - currentFree).coerceIn(0, currentTotalSeats)
                                val nameBringIntoView = remember { BringIntoViewRequester() }

                                Column(modifier = Modifier.fillMaxSize()) {
                                    Surface(
                                        color = SurfaceWhite,
                                        border = BorderStroke(1.dp, Steel),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                color = BananaLeafSoft,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = strings.availableSeatsCountLabel.format(snapshot.freeSeats),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = BananaLeaf,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                            Surface(
                                                color = SurfaceMuted,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = strings.occupiedSeatsCountLabel.format(snapshot.occupiedSeats),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = FilterCoffeeMuted,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }

                                    BoxWithConstraints(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 140.dp)
                                    ) {
                                        val cols = when {
                                            maxWidth >= 900.dp -> 4
                                            maxWidth >= 560.dp -> 3
                                            else -> 2
                                        }
                                        LazyVerticalGrid(
                                            columns = GridCells.Fixed(cols),
                                            contentPadding = PaddingValues(16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            items(snapshot.tables, key = { it.id }, contentType = { "table_card" }) { table ->
                                                val free = snapshot.freeSeatsForTable(table)
                                                val total = table.totalSeats.toInt().coerceAtLeast(1)
                                                val taken = (total - free).coerceIn(0, total)
                                                val mergedCount = if (currentSelected?.id != table.id) {
                                                    (mergedSeatsByTable[table.id]?.size ?: 0).coerceAtMost(free)
                                                } else {
                                                    0
                                                }
                                                TableSeatCard(
                                                    table = table,
                                                    freeSeats = free,
                                                    selected = currentSelected?.id == table.id,
                                                    strings = strings,
                                                    mergedSelectedSeats = mergedCount,
                                                    onClick = {
                                                        selectedTable = table
                                                        if (mergedSeatsByTable.containsKey(table.id)) {
                                                            mergedSeatsByTable = mergedSeatsByTable - table.id
                                                        }
                                                        if (free > 0) {
                                                            selectedChairIndices = setOf(taken)
                                                            peopleCount = 1
                                                        } else {
                                                            selectedChairIndices = emptySet()
                                                            peopleCount = 0
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    Surface(
                                        color = SurfaceWhite,
                                        border = BorderStroke(1.dp, Steel),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 400.dp)
                                                .verticalScroll(rememberScrollState())
                                                .padding(16.dp)
                                                .widthIn(max = 600.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            if (currentSelected != null && currentFree > 0) {
                                                InteractiveChairPicker(
                                                    totalSeats = currentTotalSeats,
                                                    takenSeats = currentTaken,
                                                    selectedIndices = selectedChairIndices,
                                                    strings = strings,
                                                    onToggleSeat = { seatIdx ->
                                                        if (seatIdx >= currentTaken && seatIdx < currentTotalSeats) {
                                                            val nextSet = selectedChairIndices.toMutableSet()
                                                            if (nextSet.contains(seatIdx)) {
                                                                nextSet.remove(seatIdx)
                                                            } else {
                                                                nextSet.add(seatIdx)
                                                            }
                                                            selectedChairIndices = nextSet
                                                            peopleCount = nextSet.size
                                                        }
                                                    }
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = strings.howManyPeople,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    QuantityStepper(
                                                        quantity = peopleCount.coerceIn(0, currentFree),
                                                        onDecrement = {
                                                            val nextCount = (peopleCount - 1).coerceAtLeast(1)
                                                            peopleCount = nextCount
                                                            selectedChairIndices = (currentTaken until currentTotalSeats)
                                                                .take(nextCount)
                                                                .toSet()
                                                        },
                                                        onIncrement = {
                                                            val nextCount = (peopleCount + 1).coerceAtMost(currentFree)
                                                            peopleCount = nextCount
                                                            selectedChairIndices = (currentTaken until currentTotalSeats)
                                                                .take(nextCount)
                                                                .toSet()
                                                        },
                                                        canDecrement = peopleCount > 1,
                                                        canIncrement = peopleCount < currentFree,
                                                        testTagPrefix = "dinein_people"
                                                    )
                                                }
                                                val hasOtherFreeTables = remember(snapshot.tables, snapshot.orders, currentSelected.id) {
                                                    snapshot.tables.any {
                                                        it.id != currentSelected.id && snapshot.freeSeatsForTable(it) > 0
                                                    }
                                                }
                                                if (hasOtherFreeTables || mergedAllocations.isNotEmpty()) {
                                                    OutlinedButton(
                                                        onClick = { showMergeTablesDialog = true },
                                                        border = BorderStroke(1.dp, BananaLeaf),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(48.dp)
                                                            .testTag("merge_table_button")
                                                    ) {
                                                        Icon(
                                                            imageVector = AppIcons.TableRestaurant,
                                                            contentDescription = null,
                                                            tint = BananaLeaf,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Spacer(Modifier.width(8.dp))
                                                        Text(
                                                            text = strings.mergeTableButton,
                                                            color = BananaLeaf,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                }
                                                if (mergedAllocations.isNotEmpty()) {
                                                    val combinedSummary = (listOf(
                                                        TableSeatAllocation(
                                                            currentSelected.id,
                                                            currentSelected.name,
                                                            peopleCount.toLong()
                                                        )
                                                    ) + mergedAllocations).joinToString(" + ") { "${it.tableName} (${it.seatsCount})" }
                                                    Surface(
                                                        shape = MaterialTheme.shapes.small,
                                                        color = BananaLeafSoft,
                                                        border = BorderStroke(1.dp, BananaLeaf.copy(alpha = 0.4f)),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = strings.mergedTotalGuestsLabel.format(totalGuestsWithMerged),
                                                                    style = MaterialTheme.typography.labelLarge,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = BananaLeaf
                                                                )
                                                                Text(
                                                                    text = combinedSummary,
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = FilterCoffee
                                                                )
                                                            }
                                                            TextButton(
                                                                onClick = { mergedSeatsByTable = emptyMap() },
                                                                modifier = Modifier.testTag("clear_merge_button")
                                                            ) {
                                                                Text(strings.clearMerge, color = Chilli)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            OutlinedTextField(
                                                value = customerName,
                                                onValueChange = { if (it.length <= 30) customerName = it },
                                                label = { Text(strings.customerNameOptional) },
                                                placeholder = { Text(strings.customerNameHint) },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .bringIntoViewRequester(nameBringIntoView)
                                                    .onFocusEvent { state ->
                                                        if (state.isFocused) {
                                                            scope.launch { nameBringIntoView.bringIntoView() }
                                                        }
                                                    }
                                                    .testTag("dinein_customer_name")
                                            )
                                            Button(
                                                onClick = { step = 3 },
                                                enabled = currentSelected != null && currentFree > 0 && peopleCount in 1..currentFree,
                                                colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(52.dp)
                                                    .testTag("dinein_continue_button")
                                            ) {
                                                Text(strings.continueLabel)
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            val bizDate = remember(snapshot.profile) {
                                BusinessDayUtils.currentBusinessDate(snapshot.profile)
                            }
                            val previewId = remember(snapshot.orders, bizDate, customerName) {
                                snapshot.formatTakeawayPreview(bizDate, customerName)
                            }
                            val takeawayNameBringIntoView = remember { BringIntoViewRequester() }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 520.dp)
                                        .fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = TurmericSoft,
                                        border = BorderStroke(1.dp, Steel),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Text(
                                                text = strings.takeawayPreviewLabel,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = FilterCoffeeMuted
                                            )
                                            Text(
                                                text = previewId,
                                                style = MaterialTheme.typography.headlineMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = FilterCoffee
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = customerName,
                                        onValueChange = { if (it.length <= 30) customerName = it },
                                        label = { Text(strings.customerNameOptional) },
                                        placeholder = { Text(strings.customerNameHint) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .bringIntoViewRequester(takeawayNameBringIntoView)
                                            .onFocusEvent { state ->
                                                if (state.isFocused) {
                                                    scope.launch { takeawayNameBringIntoView.bringIntoView() }
                                                }
                                            }
                                            .testTag("takeaway_customer_name")
                                    )
                                    Button(
                                        onClick = { step = 3 },
                                        colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("takeaway_continue_button")
                                    ) {
                                        Text(strings.continueLabel)
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        val filteredItems = remember(activeItems, selectedCategoryId, searchQuery) {
                            activeItems.filter { item ->
                                val matchesCat = selectedCategoryId == null || item.categoryId == selectedCategoryId
                                val matchesSearch = searchQuery.isBlank() ||
                                    item.name.contains(searchQuery.trim(), ignoreCase = true)
                                matchesCat && matchesSearch
                            }
                        }
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = selectedCategoryId == null,
                                    onClick = { selectedCategoryId = null },
                                    label = { Text(strings.allChip) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BananaLeafSoft,
                                        selectedLabelColor = BananaLeaf
                                    )
                                )
                                snapshot.categories.forEach { cat ->
                                    key(cat.id) {
                                        FilterChip(
                                            selected = selectedCategoryId == cat.id,
                                            onClick = { selectedCategoryId = cat.id },
                                            label = { Text(cat.name) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = BananaLeafSoft,
                                                selectedLabelColor = BananaLeaf
                                            )
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text(strings.searchMenuHint) },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .testTag("menu_search_input")
                            )

                            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                                val cols = when {
                                    maxWidth >= 900.dp -> 4
                                    maxWidth >= 560.dp -> 3
                                    else -> 2
                                }
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(cols),
                                    contentPadding = PaddingValues(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(filteredItems, key = { it.id }, contentType = { "menu_tile" }) { item ->
                                        val qty = cartQuantities[item.id] ?: 0
                                        MenuTile(
                                            item = item,
                                            quantity = qty,
                                            onTapTile = {
                                                val nextQty = (qty + 1).coerceAtMost(99)
                                                cartQuantities[item.id] = nextQty
                                            },
                                            onDecrement = {
                                                if (qty <= 1) cartQuantities.remove(item.id)
                                                else cartQuantities[item.id] = qty - 1
                                            },
                                            onIncrement = {
                                                cartQuantities[item.id] = (qty + 1).coerceAtMost(99)
                                            }
                                        )
                                    }
                                }
                            }

                            Surface(
                                color = SurfaceWhite,
                                border = BorderStroke(1.dp, Steel),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${strings.itemsCountShort.format(cartItemCount)} · ${BusinessDayUtils.formatRupees(cartTotalPaise)}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = FilterCoffee
                                    )
                                    Button(
                                        onClick = { step = 4 },
                                        enabled = cartItemCount > 0,
                                        colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("menu_review_button")
                                    ) {
                                        Text(strings.reviewOrder)
                                    }
                                }
                            }
                        }
                    }

                    4 -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(cartLines, key = { it.itemId }, contentType = { "cart_line" }) { line ->
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = SurfaceWhite,
                                        border = BorderStroke(1.dp, Steel),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = line.itemName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = BusinessDayUtils.formatRupees(line.lineTotalPaise),
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                                    color = BananaLeaf
                                                )
                                            }
                                            QuantityStepper(
                                                quantity = line.quantity.toInt(),
                                                onDecrement = {
                                                    val q = line.quantity.toInt()
                                                    if (q <= 1) cartQuantities.remove(line.itemId)
                                                    else cartQuantities[line.itemId] = q - 1
                                                },
                                                onIncrement = {
                                                    val q = line.quantity.toInt()
                                                    cartQuantities[line.itemId] = (q + 1).coerceAtMost(99)
                                                },
                                                testTagPrefix = "review_${line.itemId}"
                                            )
                                            IconButton(
                                                onClick = { cartQuantities.remove(line.itemId) },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(AppIcons.DeleteOutline, contentDescription = strings.remove, tint = Chilli)
                                            }
                                        }
                                    }
                                }
                            }

                            if (errorMessage != null) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    color = Chilli,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }

                            Surface(
                                color = SurfaceWhite,
                                border = BorderStroke(1.dp, Steel),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = strings.totalLabel,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = BusinessDayUtils.formatRupees(cartTotalPaise),
                                            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold,
                                            color = BananaLeaf
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            isSubmitting = true
                                            errorMessage = null
                                            viewModel.placeOrder(
                                                snapshot = snapshot,
                                                orderType = orderType ?: OrderType.TAKEAWAY,
                                                table = selectedTable,
                                                peopleCount = peopleCount,
                                                customerName = customerName,
                                                lines = cartLines,
                                                mergedAllocations = mergedAllocations,
                                                onSuccess = {
                                                    isSubmitting = false
                                                    onOrderSaved()
                                                },
                                                onSeatConflict = { pending ->
                                                    isSubmitting = false
                                                    conflictOrder = pending
                                                },
                                                onError = { err ->
                                                    isSubmitting = false
                                                    errorMessage = err
                                                }
                                            )
                                        },
                                        enabled = cartLines.isNotEmpty() && !isSubmitting,
                                        colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .testTag("confirm_order_button")
                                    ) {
                                        Text(strings.confirmOrder, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (showMergeTablesDialog && selectedTable != null) {
        val currentPrimary = snapshot.tables.firstOrNull { it.id == selectedTable?.id } ?: selectedTable!!
        MergeTablesDialog(
            tables = snapshot.tables,
            freeSeatsForTable = { snapshot.freeSeatsForTable(it) },
            baseAllocations = listOf(
                TableSeatAllocation(
                    tableId = currentPrimary.id,
                    tableName = currentPrimary.name,
                    seatsCount = peopleCount.coerceAtLeast(1).toLong()
                )
            ),
            initialExtraSeatsByTable = mergedSeatsByTable,
            excludedTableIds = setOf(currentPrimary.id),
            strings = strings,
            onDismiss = { showMergeTablesDialog = false },
            onApply = { selectedMap ->
                mergedSeatsByTable = selectedMap
                showMergeTablesDialog = false
            }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(strings.discardOrderTitle) },
            text = { Text(strings.discardOrderMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardDialog = false
                        onExit()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Chilli)
                ) {
                    Text(strings.discard)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(strings.stay)
                }
            }
        )
    }

    conflictOrder?.let { pending ->
        val candidateTables = remember(snapshot.tables, snapshot.orders, pending.peopleCount) {
            snapshot.tables.filter {
                snapshot.freeSeatsForTable(it) >= pending.peopleCount.toInt()
            }
        }
        AlertDialog(
            onDismissRequest = { conflictOrder = null },
            title = { Text(strings.seatConflictMsg, color = Chilli) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.pickAnotherTable, style = MaterialTheme.typography.bodyLarge)
                    candidateTables.forEach { table ->
                        key(table.id) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.resolveConflictWithTable(
                                        pendingOrder = pending,
                                        newTable = table,
                                        onSuccess = {
                                            conflictOrder = null
                                            onOrderSaved()
                                        },
                                        onSeatConflict = { errorMessage = strings.seatConflictMsg },
                                        onError = {
                                            conflictOrder = null
                                            errorMessage = it
                                        }
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${table.name} · ${strings.freeLabel.format(snapshot.freeSeatsForTable(table))}")
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            conflictOrder = null
                            step = 2
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.pickTablesAgain)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { conflictOrder = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun OrderTypeCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    bg: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = SurfaceWhite,
        border = BorderStroke(1.dp, Steel),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bg,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
                }
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = FilterCoffee)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = FilterCoffeeMuted)
            }
        }
    }
}

@Composable
fun MenuTile(
    item: MenuItem,
    quantity: Int,
    onTapTile: () -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (quantity > 0) BananaLeafSoft else SurfaceWhite,
        border = BorderStroke(if (quantity > 0) 2.dp else 1.dp, if (quantity > 0) BananaLeaf else Steel),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onTapTile)
            .testTag("menu_tile_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ItemThumbnail(item.name, item.photoBase64, size = 48.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = BusinessDayUtils.formatRupees(item.pricePaise),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = BananaLeaf
                    )
                }
            }
            if (quantity > 0) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    QuantityStepper(
                        quantity = quantity,
                        onDecrement = onDecrement,
                        onIncrement = onIncrement,
                        canDecrement = true,
                        canIncrement = quantity < 99,
                        testTagPrefix = "tile_${item.id}"
                    )
                }
            }
        }
    }
}
