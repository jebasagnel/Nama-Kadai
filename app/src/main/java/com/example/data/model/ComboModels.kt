package com.example.data.model

const val COMBOS_CATEGORY_ID = "__combos__"

data class ComboIncludedItem(
    val itemId: String = "",
    val itemName: String = "",
    val quantity: Int = 1,
    val unitPricePaise: Long = 0L
) {
    val lineSubtotalPaise: Long
        get() = unitPricePaise * quantity.coerceAtLeast(1)
}

data class ComboSyncStatus(
    val hasUpdated: Boolean = false,
    val hasRemoved: Boolean = false
) {
    val needsAttention: Boolean get() = hasUpdated || hasRemoved
}

data class MenuCombo(
    val id: String = "",
    val name: String = "",
    val customPricePaise: Long = 0L,
    val active: Boolean = true,
    val photoBase64: String = "",
    val includedItems: List<ComboIncludedItem> = emptyList(),
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
) {
    val categoryId: String get() = COMBOS_CATEGORY_ID

    val individualTotalPaise: Long
        get() = includedItems.sumOf { it.lineSubtotalPaise }

    val savingsPaise: Long
        get() = (individualTotalPaise - customPricePaise).coerceAtLeast(0L)

    fun formattedBreakdown(): String =
        includedItems
            .filter { it.quantity > 0 && it.itemName.isNotBlank() }
            .joinToString(" • ") { "${it.quantity}x ${it.itemName}" }

    fun matchesSearch(query: String): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return true
        if (name.contains(trimmed, ignoreCase = true)) return true
        return includedItems.any { it.itemName.contains(trimmed, ignoreCase = true) }
    }

    fun evaluateSyncStatus(currentItems: List<MenuItem>): ComboSyncStatus {
        if (includedItems.isEmpty()) return ComboSyncStatus(hasRemoved = true)
        val byId = currentItems.associateBy { it.id }
        var hasUpdated = false
        var hasRemoved = false
        for (inc in includedItems) {
            val live = byId[inc.itemId]
            if (live == null || live.archived) {
                hasRemoved = true
            } else if (live.name.trim() != inc.itemName.trim() || live.pricePaise != inc.unitPricePaise) {
                hasUpdated = true
            }
        }
        return ComboSyncStatus(hasUpdated = hasUpdated, hasRemoved = hasRemoved)
    }

    fun toOrderLine(categoryLabel: String, quantity: Int): OrderLine = OrderLine(
        itemId = id,
        itemName = name,
        categoryId = COMBOS_CATEGORY_ID,
        categoryName = categoryLabel,
        unitPricePaise = customPricePaise,
        quantity = quantity.toLong(),
        comboBreakdown = formattedBreakdown()
    )
}
