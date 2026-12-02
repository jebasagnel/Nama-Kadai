package com.example.i18n

import com.example.data.model.AppLanguage

interface UiStrings {
    val appTitle: String
    val tagline: String
    val signInWithGoogle: String
    val signingIn: String
    val signInSubtitle: String
    val offlineBanner: String
    val tryAgain: String
    val loading: String
    val next: String
    val back: String
    val skip: String
    val finish: String
    val save: String
    val cancel: String
    val delete: String
    val remove: String
    val add: String
    val edit: String
    val done: String
    val confirm: String
    val discard: String
    val closeAppTitle: String
    val closeAppMessage: String
    val stay: String
    val close: String
    val discardChangesTitle: String
    val discardChangesMessage: String
    val discardOrderTitle: String
    val discardOrderMessage: String

    // Navigation & Drawer
    val navHome: String
    val navOrders: String
    val navSales: String
    val navSettings: String
    val navLogOut: String
    val openMenuDesc: String

    // Guided Setup
    val setupTitle: String
    val setupStepOf: String
    val setupLangTitle: String
    val setupLangWhy: String
    val setupAccountTitle: String
    val setupAccountWhy: String
    val ownerNameLabel: String
    val ownerNameExample: String
    val restaurantNameLabel: String
    val restaurantNameExample: String
    val mobileNumberLabel: String
    val mobileNumberExample: String
    val settingsPasscodeLabel: String
    val settingsPasscodeHint: String
    val setupBizDayTitle: String
    val setupBizDayWhy: String
    val businessDayEndsAt: String
    val setupCategoriesTitle: String
    val setupCategoriesWhy: String
    val categoryNameLabel: String
    val categoryExample: String
    val setupItemsTitle: String
    val setupItemsWhy: String
    val addItem: String
    val setupTablesTitle: String
    val setupTablesWhy: String
    val tableNameLabel: String
    val tableExample: String
    val seatsLabel: String
    val addTable: String
    val setupReviewTitle: String
    val setupReviewWhy: String
    val categoriesCountLabel: String
    val itemsCountLabel: String
    val tablesCountLabel: String

    // Home
    val kpiSalesToday: String
    val kpiOrdersCompleted: String
    val kpiActiveOrders: String
    val kpiSeatsFree: String
    val ofTotalSeats: String
    val newOrder: String
    val activeOrdersTitle: String
    val emptyActiveOrders: String
    val peopleCountShort: String
    val itemsCountShort: String
    val takeawayLabel: String
    val dineInLabel: String
    val fullLabel: String
    val freeLabel: String

    // New Order
    val chooseOrderType: String
    val dineInSub: String
    val takeawaySub: String
    val pickTableTitle: String
    val howManyPeople: String
    val customerNameOptional: String
    val customerNameHint: String
    val continueLabel: String
    val addTableInSettingsMsg: String
    val takeawayPreviewLabel: String
    val allChip: String
    val searchMenuHint: String
    val noMenuItemsYet: String
    val addItemsInSettingsMsg: String
    val reviewOrder: String
    val reviewOrderTitle: String
    val totalLabel: String
    val confirmOrder: String
    val orderSavedMsg: String
    val seatConflictMsg: String
    val pickAnotherTable: String

    // Orders & Detail
    val tabActive: String
    val tabCompleted: String
    val searchOrdersHint: String
    val noOrdersFound: String
    val selectOrderPrompt: String
    val orderLabel: String
    val statusOrdered: String
    val statusCompleted: String
    val addItems: String
    val cancelOrder: String
    val cancelOrderConfirmTitle: String
    val cancelOrderConfirmMsg: String
    val takePayment: String
    val paidViaCash: String
    val paidViaUpi: String

    // Payment
    val paymentTitle: String
    val cashLabel: String
    val upiLabel: String
    val amountReceivedOptional: String
    val changeToReturn: String
    val amountLessError: String
    val noQrMessage: String
    val paymentReceived: String
    val paymentRecorded: String

    // Analytics
    val salesTitle: String
    val todayLabel: String
    val yesterdayLabel: String
    val pickDateLabel: String
    val last7DaysTitle: String
    val totalSalesLabel: String
    val guestsServedLabel: String
    val averageBillLabel: String
    val vsYesterday: String
    val paymentSplitTitle: String
    val typeSplitTitle: String
    val salesByCategoryTitle: String
    val itemsSoldTitle: String
    val noSalesForDay: String

    // Settings
    val unlockSettingsTitle: String
    val unlockSettingsPrompt: String
    val setPasscodeTitle: String
    val setPasscodePrompt: String
    val enterPasscodeLabel: String
    val unlockButton: String
    val wrongPasscodeError: String
    val settingsAccount: String
    val settingsSecurity: String
    val settingsMenu: String
    val settingsTables: String
    val settingsPayments: String
    val settingsLanguage: String
    val settingsBusinessDay: String
    val settingsAbout: String
    val settingsDeleteAccount: String
    val categoriesTab: String
    val itemsTab: String
    val moveOrDeleteItemsFirst: String
    val itemNameLabel: String
    val itemPriceLabel: String
    val itemCategoryLabel: String
    val itemActiveLabel: String
    val pickPhoto: String
    val removePhoto: String
    val saveItem: String
    val deleteItem: String
    val deleteItemConfirm: String
    val addNewCategoryInline: String
    val priceChangeNewOrdersNote: String
    val tableInUseNoDelete: String
    val seatsBelowInUse: String
    val uploadQrButton: String
    val replaceQrButton: String
    val removeQrButton: String
    val qrHelperText: String
    val bizDayNextDayNote: String
    val currentPasscodeLabel: String
    val newPasscodeLabel: String
    val confirmPasscodeLabel: String
    val passcodeUpdatedMsg: String
    val appVersionLabel: String
    val privacyPolicyLabel: String
    val privacyPolicyText: String
    val deleteAccountWarning: String
    val typeDeleteHint: String
    val deleteKeyword: String
    val deleteAccountButton: String

    // Validations
    val errOwnerName: String
    val errRestaurantName: String
    val errMobileNumber: String
    val errPasscodeRule: String
    val errPasscodeMismatch: String
    val errCategoryEmpty: String
    val errCategoryDuplicate: String
    val errItemName: String
    val errItemDuplicate: String
    val errItemPrice: String
    val errTableName: String
    val errTableDuplicate: String
    val errImageTooLarge: String
    val errImageInvalid: String
    val setupNeedsMenuMsg: String
    val needPasscodeForSettings: String
    val noPasscodeForgotHint: String
    val mobileLockedNote: String

    // Improvements (Password visibility, Chairs, Dynamic QR, Biometrics, Backup, Range)
    val showPasswordDesc: String
    val hidePasswordDesc: String
    val setupConfirmPasscodeLabel: String
    val availableSeatsCountLabel: String
    val occupiedSeatsCountLabel: String
    val tapChairsToSelect: String
    val seatSelectedCountMsg: String
    val upiIdLabel: String
    val upiIdPlaceholder: String
    val upiIdHelperText: String
    val errUpiIdInvalid: String
    val saveUpiIdButton: String
    val enterUpiIdQuickPrompt: String
    val forgotGooglePassword: String
    val forgotPasscode: String
    val resetPasscodeViaGoogle: String
    val unlockWithFingerprint: String
    val useFingerprintLabel: String
    val biometricPromptTitle: String
    val biometricPromptSubtitle: String
    val biometricUsePasscode: String
    val showSalesDesc: String
    val hideSalesDesc: String
    val salesHiddenMask: String
    val settingsBackup: String
    val cloudBackupActiveMsg: String
    val syncedStatusLabel: String
    val pendingSyncStatusLabel: String
    val verifySyncButton: String
    val syncVerifiedMsg: String
    val backupStatsSummary: String
    val customRangeLabel: String
    val fromDateLabel: String
    val toDateLabel: String
    val vsPreviousPeriod: String
    val selectedRangeDaysTitle: String
    val generatedQrToggle: String
    val backupQrImageToggle: String
    val noBackupQrHint: String
    val syncingChangesLabel: String
    val unsyncedLogoutTitle: String
    val unsyncedLogoutOnlineMsg: String
    val unsyncedLogoutOfflineMsg: String
    val syncAndLogOut: String
    val discardAndLogOut: String
    val mergeTableButton: String
    val mergeTablesTitle: String
    val mergeTablesHint: String
    val noOtherFreeTablesMsg: String
    val applyMerge: String
    val clearMerge: String
    val mergedBadgeLabel: String
    val mergedTotalGuestsLabel: String
    val pickTablesAgain: String
    val linkSeatsButton: String
    val linkSeatsTitle: String
    val linkSeatsHint: String
    val linkedSeatsCountLabel: String
    val linkedChairOwnedByMsg: String
    val openPrimaryBill: String
    val unlinkThisSeat: String
    val applyLinkedSeats: String
    val noOtherTablesToLinkMsg: String
    val unlockSessionSubtitle: String
    val signedInAsLabel: String
    val enterPasswordLabel: String
    val enterPasswordOption: String
    val useFingerprintOption: String
    val forgotPasswordLink: String
    val verifyingIdentity: String
    val switchAccountSignOut: String
    val deviceLockUnavailableMsg: String
    val deviceLockPromptTitle: String
    val deviceLockPromptSubtitle: String
    val wrongGoogleAccountError: String
    val resetAppPasswordPromptTitle: String
    val resetAppPasswordPromptMsg: String
    val skipForNow: String
    val saveNewPassword: String
    val viewAll: String
    val clearSearchDesc: String
    val settingsFilterAll: String
    val settingsFilterStore: String
    val settingsFilterApp: String
    val settingsGroupStore: String
    val settingsGroupAccount: String
    val upiConfiguredStatus: String
    val upiNotConfiguredStatus: String
}

object AppStrings {
    fun get(language: AppLanguage): UiStrings = when (language) {
        AppLanguage.ENGLISH -> EnglishStrings
        AppLanguage.TANGLISH -> TanglishStrings
        AppLanguage.HINGLISH -> HinglishStrings
    }
}

private object EnglishStrings : UiStrings {
    override val appTitle = "KadaiOrder"
    override val tagline = "Calm, fast order and daily sales tracking for your restaurant."
    override val signInWithGoogle = "Sign in with Google"
    override val signingIn = "Signing in..."
    override val signInSubtitle = "Sign in with your Google account to sync orders and daily sales across phones."
    override val offlineBanner = "No internet. Orders will sync later"
    override val tryAgain = "Try again"
    override val loading = "Loading..."
    override val next = "Next"
    override val back = "Back"
    override val skip = "Skip"
    override val finish = "Finish"
    override val save = "Save"
    override val cancel = "Cancel"
    override val delete = "Delete"
    override val remove = "Remove"
    override val add = "Add"
    override val edit = "Edit"
    override val done = "Done"
    override val confirm = "Confirm"
    override val discard = "Discard"
    override val closeAppTitle = "Close the app?"
    override val closeAppMessage = "Press Close to exit KadaiOrder."
    override val stay = "Stay"
    override val close = "Close"
    override val discardChangesTitle = "Discard changes?"
    override val discardChangesMessage = "Your unsaved edits will be lost."
    override val discardOrderTitle = "Discard this order?"
    override val discardOrderMessage = "Items in this order have not been saved yet."

    override val navHome = "Home"
    override val navOrders = "Orders"
    override val navSales = "Sales"
    override val navSettings = "Settings"
    override val navLogOut = "Log out"
    override val openMenuDesc = "Open navigation menu"

    override val setupTitle = "Guided setup"
    override val setupStepOf = "Step %1\$d of 6"
    override val setupLangTitle = "Choose your language"
    override val setupLangWhy = "Pick the script your team reads fastest during rush hours."
    override val setupAccountTitle = "Your restaurant details"
    override val setupAccountWhy = "Used on the menu drawer and to protect Settings."
    override val ownerNameLabel = "Owner name"
    override val ownerNameExample = "Example: Karthik"
    override val restaurantNameLabel = "Restaurant name"
    override val restaurantNameExample = "Example: Mylapore Tiffin Centre"
    override val mobileNumberLabel = "Mobile number"
    override val mobileNumberExample = "Example: 9840012345"
    override val settingsPasscodeLabel = "Settings passcode (4 to 20 characters)"
    override val settingsPasscodeHint = "Asked each time Settings is opened"
    override val setupBizDayTitle = "When does your business day end?"
    override val setupBizDayWhy = "Payments after midnight count toward the same business day until this time."
    override val businessDayEndsAt = "Business day ends at"
    override val setupCategoriesTitle = "Add menu categories"
    override val setupCategoriesWhy = "Group dishes so servers find them in one tap."
    override val categoryNameLabel = "Category name"
    override val categoryExample = "Example: Veg curry"
    override val setupItemsTitle = "Add menu items"
    override val setupItemsWhy = "Create dishes with prices and optional square photos."
    override val addItem = "Add item"
    override val setupTablesTitle = "Add tables and seats"
    override val setupTablesWhy = "Track free seats and share tables cleanly."
    override val tableNameLabel = "Table name"
    override val tableExample = "Example: Table 1"
    override val seatsLabel = "Seats"
    override val addTable = "Add table"
    override val setupReviewTitle = "Ready to take orders"
    override val setupReviewWhy = "Review your setup. You can edit anything later in Settings."
    override val categoriesCountLabel = "Categories"
    override val itemsCountLabel = "Menu items"
    override val tablesCountLabel = "Tables"

    override val kpiSalesToday = "Sales today"
    override val kpiOrdersCompleted = "Orders completed"
    override val kpiActiveOrders = "Active orders"
    override val kpiSeatsFree = "Seats free"
    override val ofTotalSeats = "%1\$d of %2\$d"
    override val newOrder = "New order"
    override val activeOrdersTitle = "Active orders"
    override val emptyActiveOrders = "No active orders. Tap New order to start."
    override val peopleCountShort = "%1\$d guests"
    override val itemsCountShort = "%1\$d items"
    override val takeawayLabel = "Takeaway"
    override val dineInLabel = "Dine-in"
    override val fullLabel = "Full"
    override val freeLabel = "%1\$d free"

    override val chooseOrderType = "Choose order type"
    override val dineInSub = "Pick a table and seat count"
    override val takeawaySub = "Parcel counter order"
    override val pickTableTitle = "Pick a table"
    override val howManyPeople = "How many people?"
    override val customerNameOptional = "Customer name (optional)"
    override val customerNameHint = "Up to 30 characters"
    override val continueLabel = "Continue"
    override val addTableInSettingsMsg = "Add a table in Settings to take dine-in orders"
    override val takeawayPreviewLabel = "Takeaway ID preview"
    override val allChip = "All"
    override val searchMenuHint = "Search dishes"
    override val noMenuItemsYet = "No active menu items yet."
    override val addItemsInSettingsMsg = "Add categories and items in Settings before taking orders."
    override val reviewOrder = "Review"
    override val reviewOrderTitle = "Review order"
    override val totalLabel = "Total"
    override val confirmOrder = "Confirm order"
    override val orderSavedMsg = "Order saved"
    override val seatConflictMsg = "Seats are no longer free. Pick another table"
    override val pickAnotherTable = "Pick another table"

    override val tabActive = "Active"
    override val tabCompleted = "Completed"
    override val searchOrdersHint = "Search table, T-ID, or customer"
    override val noOrdersFound = "No orders match this view."
    override val selectOrderPrompt = "Select an order to view details."
    override val orderLabel = "Order %1\$d"
    override val statusOrdered = "Ordered"
    override val statusCompleted = "Completed"
    override val addItems = "Add items"
    override val cancelOrder = "Cancel order"
    override val cancelOrderConfirmTitle = "Cancel this order?"
    override val cancelOrderConfirmMsg = "Seats will be freed and this order will not count in sales."
    override val takePayment = "Take payment"
    override val paidViaCash = "Paid by Cash"
    override val paidViaUpi = "Paid by UPI"

    override val paymentTitle = "Take payment"
    override val cashLabel = "Cash"
    override val upiLabel = "UPI"
    override val amountReceivedOptional = "Amount received (₹, optional)"
    override val changeToReturn = "Change to return"
    override val amountLessError = "Amount received must be at least the bill total."
    override val noQrMessage = "Add your QR in Settings, or collect on any QR and choose UPI"
    override val paymentReceived = "Payment received"
    override val paymentRecorded = "Payment recorded"

    override val salesTitle = "Sales analytics"
    override val todayLabel = "Today"
    override val yesterdayLabel = "Yesterday"
    override val pickDateLabel = "Pick date"
    override val last7DaysTitle = "Last 7 days"
    override val totalSalesLabel = "Total sales"
    override val guestsServedLabel = "Guests served"
    override val averageBillLabel = "Average bill"
    override val vsYesterday = "vs prev day"
    override val paymentSplitTitle = "Cash vs UPI"
    override val typeSplitTitle = "Dine-in vs Takeaway"
    override val salesByCategoryTitle = "Sales by category"
    override val itemsSoldTitle = "Items sold"
    override val noSalesForDay = "No completed orders for this business day."

    override val unlockSettingsTitle = "Enter Settings passcode"
    override val unlockSettingsPrompt = "Unlock with fingerprint or passcode. Access stays valid for 15 minutes."
    override val setPasscodeTitle = "Set Settings passcode"
    override val setPasscodePrompt = "Protect prices, tables, and account settings from accidental edits."
    override val enterPasscodeLabel = "Passcode"
    override val unlockButton = "Unlock Settings"
    override val wrongPasscodeError = "Passcode is wrong. Try again."
    override val settingsAccount = "Account"
    override val settingsSecurity = "Security"
    override val settingsMenu = "Menu"
    override val settingsTables = "Tables and seats"
    override val settingsPayments = "Payments"
    override val settingsLanguage = "Language"
    override val settingsBusinessDay = "Business day"
    override val settingsAbout = "About and privacy"
    override val settingsDeleteAccount = "Delete account"
    override val categoriesTab = "Categories"
    override val itemsTab = "Items"
    override val moveOrDeleteItemsFirst = "Move or delete its items first"
    override val itemNameLabel = "Item name"
    override val itemPriceLabel = "Price (₹)"
    override val itemCategoryLabel = "Category"
    override val itemActiveLabel = "Available for new orders"
    override val pickPhoto = "Choose photo"
    override val removePhoto = "Remove photo"
    override val saveItem = "Save item"
    override val deleteItem = "Delete item"
    override val deleteItemConfirm = "Delete this item? Past order history keeps its name and price."
    override val addNewCategoryInline = "New category"
    override val priceChangeNewOrdersNote = "Price changes apply to new orders only."
    override val tableInUseNoDelete = "Finish or cancel active orders on this table before deleting."
    override val seatsBelowInUse = "Seats cannot be less than %1\$d seats currently in use."
    override val uploadQrButton = "Upload UPI QR"
    override val replaceQrButton = "Replace UPI QR"
    override val removeQrButton = "Remove QR"
    override val qrHelperText = "Shown on the UPI payment screen. Image up to 10 MB."
    override val bizDayNextDayNote = "Changes to business day end time apply from tomorrow."
    override val currentPasscodeLabel = "Current passcode"
    override val newPasscodeLabel = "New passcode"
    override val confirmPasscodeLabel = "Confirm new passcode"
    override val passcodeUpdatedMsg = "Passcode updated"
    override val appVersionLabel = "App version"
    override val privacyPolicyLabel = "Privacy policy"
    override val privacyPolicyText = "KadaiOrder stores your restaurant menu, tables, and order records securely in your signed-in account for multi-phone sync. No customer phone numbers or payment card data are collected."
    override val deleteAccountWarning = "This permanently deletes your restaurant profile, menu, tables, and all order history. This cannot be undone."
    override val typeDeleteHint = "Type DELETE to confirm"
    override val deleteKeyword = "DELETE"
    override val deleteAccountButton = "Delete all data"

    override val errOwnerName = "Owner name must be 2 to 60 characters."
    override val errRestaurantName = "Restaurant name must be 2 to 80 characters."
    override val errMobileNumber = "Enter a valid 10-digit mobile number starting with 6, 7, 8, or 9."
    override val errPasscodeRule = "Passcode must be 4 to 20 characters with no leading or trailing spaces."
    override val errPasscodeMismatch = "Passcodes do not match."
    override val errCategoryEmpty = "Enter a category name (1 to 40 characters)."
    override val errCategoryDuplicate = "Category already exists."
    override val errItemName = "Item name must be 1 to 60 characters."
    override val errItemDuplicate = "This item name already exists in this category."
    override val errItemPrice = "Enter a valid price above ₹0 up to ₹99,999.99."
    override val errTableName = "Table name must be 1 to 20 characters."
    override val errTableDuplicate = "Table name already exists."
    override val errImageTooLarge = "Image must be 10 MB or smaller."
    override val errImageInvalid = "Could not read that image. Pick a JPG, PNG, or WebP."
    override val setupNeedsMenuMsg = "Add at least 1 category and 1 active item in Settings first."
    override val needPasscodeForSettings = "Set a passcode to lock Settings."
    override val noPasscodeForgotHint = "Signed-in Google account owners can reset the passcode from Account sign-in."
    override val mobileLockedNote = "Mobile number cannot be changed in this version."

    override val showPasswordDesc = "Show passcode"
    override val hidePasswordDesc = "Hide passcode"
    override val setupConfirmPasscodeLabel = "Re-enter settings passcode"
    override val availableSeatsCountLabel = "Available: %1\$d"
    override val occupiedSeatsCountLabel = "Occupied: %1\$d"
    override val tapChairsToSelect = "Tap chairs to select seats"
    override val seatSelectedCountMsg = "%1\$d seats selected"
    override val upiIdLabel = "Merchant UPI ID (optional for auto QR)"
    override val upiIdPlaceholder = "e.g. kadai@okicici"
    override val upiIdHelperText = "Used to generate exact bill-amount UPI QR codes automatically during payment."
    override val errUpiIdInvalid = "Enter a valid UPI ID (e.g. name@bank)."
    override val saveUpiIdButton = "Save UPI ID"
    override val enterUpiIdQuickPrompt = "Enter your Merchant UPI ID to auto-generate exact bill QR codes, or upload a QR in Settings."
    override val forgotGooglePassword = "Forgot Google password?"
    override val forgotPasscode = "Forgot passcode?"
    override val resetPasscodeViaGoogle = "Verify your Google account to reset the Settings passcode"
    override val unlockWithFingerprint = "Unlock with fingerprint"
    override val useFingerprintLabel = "Unlock with fingerprint"
    override val biometricPromptTitle = "Unlock Settings"
    override val biometricPromptSubtitle = "Touch the fingerprint sensor to continue"
    override val biometricUsePasscode = "Use passcode"
    override val showSalesDesc = "Show sales today"
    override val hideSalesDesc = "Hide sales today"
    override val salesHiddenMask = "₹ •••••"
    override val settingsBackup = "Backup & sync"
    override val cloudBackupActiveMsg = "Your menu, tables, and all historical orders are automatically backed up to your Google account in the cloud. Signing in on any phone or after reinstalling restores everything."
    override val syncedStatusLabel = "Cloud backup up to date"
    override val pendingSyncStatusLabel = "Waiting for internet to finish syncing"
    override val verifySyncButton = "Verify cloud backup now"
    override val syncVerifiedMsg = "All data verified and synced with cloud"
    override val backupStatsSummary = "%1\$d categories · %2\$d menu items · %3\$d tables · %4\$d orders"
    override val customRangeLabel = "Custom range"
    override val fromDateLabel = "From"
    override val toDateLabel = "To"
    override val vsPreviousPeriod = "vs previous period"
    override val selectedRangeDaysTitle = "Daily breakdown"
    override val generatedQrToggle = "Generated QR"
    override val backupQrImageToggle = "Backup QR Image"
    override val noBackupQrHint = "No backup QR image saved yet. Upload one from your gallery."
    override val syncingChangesLabel = "Syncing offline changes..."
    override val unsyncedLogoutTitle = "Offline changes waiting to sync"
    override val unsyncedLogoutOnlineMsg = "You have orders or edits saved locally that are still uploading to your Google cloud backup. Sync before logging out so nothing is lost."
    override val unsyncedLogoutOfflineMsg = "You are currently offline and have unsynced orders or edits. Logging out now will clear unsynced local data from this device."
    override val syncAndLogOut = "Sync & Log out"
    override val discardAndLogOut = "Log out & discard"
    override val mergeTableButton = "Merge table"
    override val mergeTablesTitle = "Merge tables for same bill"
    override val mergeTablesHint = "Pick free seats from other tables to add guests to this same bill."
    override val noOtherFreeTablesMsg = "No free seats are available on other tables right now."
    override val applyMerge = "Apply merge"
    override val clearMerge = "Clear"
    override val mergedBadgeLabel = "+%1\$d merged"
    override val mergedTotalGuestsLabel = "Combined: %1\$d seats"
    override val pickTablesAgain = "Pick tables again"
    override val linkSeatsButton = "Link Seats"
    override val linkSeatsTitle = "Link seats to %1\$s"
    override val linkSeatsHint = "Multi-select free chairs from other tables to share this single bill."
    override val linkedSeatsCountLabel = "+%1\$d linked"
    override val linkedChairOwnedByMsg = "This chair is currently linked to %1\$s's bill."
    override val openPrimaryBill = "Open %1\$s bill"
    override val unlinkThisSeat = "Unlink this seat"
    override val applyLinkedSeats = "Save linked seats"
    override val noOtherTablesToLinkMsg = "No other tables available to link seats."
    override val unlockSessionSubtitle = "Confirm your identity to open your restaurant orders and sales."
    override val signedInAsLabel = "Signed in account"
    override val enterPasswordLabel = "Enter Password"
    override val enterPasswordOption = "Enter Password"
    override val useFingerprintOption = "Use Fingerprint"
    override val forgotPasswordLink = "Forgot password?"
    override val verifyingIdentity = "Verifying..."
    override val switchAccountSignOut = "Switch Account / Sign Out"
    override val deviceLockUnavailableMsg = "Fingerprint biometric is not enrolled on this phone. Please use your password or Forgot password."
    override val deviceLockPromptTitle = "Unlock KadaiOrder"
    override val deviceLockPromptSubtitle = "Touch the fingerprint sensor to continue"
    override val wrongGoogleAccountError = "Please choose the signed-in Google account (%1\$s)"
    override val resetAppPasswordPromptTitle = "Reset App Password?"
    override val resetAppPasswordPromptMsg = "Google verified your account. You can set a new app password now or tap Skip to continue."
    override val skipForNow = "Skip"
    override val saveNewPassword = "Save Password"
    override val viewAll = "View all"
    override val clearSearchDesc = "Clear search"
    override val settingsFilterAll = "All"
    override val settingsFilterStore = "Store"
    override val settingsFilterApp = "Account"
    override val settingsGroupStore = "Store & operations"
    override val settingsGroupAccount = "Account & system"
    override val upiConfiguredStatus = "UPI ready"
    override val upiNotConfiguredStatus = "Tap to set UPI ID or QR"
}

private object TanglishStrings : UiStrings {
    override val appTitle = "கடைஆர்டர்"
    override val tagline = "உங்கள் ரெஸ்டாரன்ட் ஆர்டர் மற்றும் டெய்லி சேல்ஸ் ஆப்."
    override val signInWithGoogle = "கூகுள் சைன் இன்"
    override val signingIn = "சைன் இன் ஆகிறது..."
    override val signInSubtitle = "பல போன்களில் ஆர்டர் மற்றும் சேல்ஸ் சிங்க் ஆக கூகுள் அக்கவுண்ட் மூலம் சைன் இன் செய்யவும்."
    override val offlineBanner = "இன்டர்நெட் இல்லை. ஆர்டர்ஸ் பிறகு சிங்க் ஆகும்"
    override val tryAgain = "ட்ரை அகைன்"
    override val loading = "லோடிங்..."
    override val next = "நெக்ஸ்ட்"
    override val back = "பேக்"
    override val skip = "ஸ்கிப்"
    override val finish = "பினிஷ்"
    override val save = "சேவ்"
    override val cancel = "கேன்சல்"
    override val delete = "டெலீட்"
    override val remove = "ரிமூவ்"
    override val add = "ஆட்"
    override val edit = "எடிட்"
    override val done = "டன்"
    override val confirm = "கன்பார்ம்"
    override val discard = "டிஸ்கார்ட்"
    override val closeAppTitle = "ஆப் க்ளோஸ் செய்யவா?"
    override val closeAppMessage = "ஆப்பிலிருந்து வெளியேற க்ளோஸ் அழுத்தவும்."
    override val stay = "ஸ்டே"
    override val close = "க்ளோஸ்"
    override val discardChangesTitle = "மாற்றங்களை டிஸ்கார்ட் செய்யவா?"
    override val discardChangesMessage = "சேவ் செய்யாத தகவல்கள் போய்விடும்."
    override val discardOrderTitle = "இந்த ஆர்டரை டிஸ்கார்ட் செய்யவா?"
    override val discardOrderMessage = "இந்த ஆர்டர் இன்னும் சேவ் ஆகவில்லை."

    override val navHome = "ஹோம்"
    override val navOrders = "ஆர்டர்ஸ்"
    override val navSales = "சேல்ஸ்"
    override val navSettings = "செட்டிங்ஸ்"
    override val navLogOut = "லாக் அவுட்"
    override val openMenuDesc = "மெனு ஓபன்"

    override val setupTitle = "கைடட் செட்டப்"
    override val setupStepOf = "ஸ்டெப் %1\$d / 6"
    override val setupLangTitle = "லாங்குவேஜ் தேர்வு செய்யவும்"
    override val setupLangWhy = "உங்கள் ஸ்டாஃப் வேகமாகப் படிக்கும் மொழியைத் தேர்ந்தெடுக்கவும்."
    override val setupAccountTitle = "ரெஸ்டாரன்ட் விவரம்"
    override val setupAccountWhy = "மெனு மற்றும் செட்டிங்ஸ் பாதுகாப்பிற்கு இது பயன்படும்."
    override val ownerNameLabel = "ஓனர் பெயர்"
    override val ownerNameExample = "உதாரணம்: Karthik"
    override val restaurantNameLabel = "ரெஸ்டாரன்ட் பெயர்"
    override val restaurantNameExample = "உதாரணம்: Mylapore Tiffin Centre"
    override val mobileNumberLabel = "மொபைல் நம்பர்"
    override val mobileNumberExample = "உதாரணம்: 9840012345"
    override val settingsPasscodeLabel = "செட்டிங்ஸ் பாஸ்கோட் (4 - 20 எழுத்து)"
    override val settingsPasscodeHint = "செட்டிங்ஸ் ஓபன் செய்யும்போதெல்லாம் கேட்கும்"
    override val setupBizDayTitle = "பிசினஸ் டே எண்ட் டைம்"
    override val setupBizDayWhy = "நள்ளிரவு தாண்டிய பேமெண்ட்கள் இந்த நேரம் வரை இன்றைய சேல்ஸில் சேரும்."
    override val businessDayEndsAt = "பிசினஸ் டே முடியும் நேரம்"
    override val setupCategoriesTitle = "மெனு கேட்டகரி ஆட் செய்யவும்"
    override val setupCategoriesWhy = "சர்வர் ஒரு டேப்பில் டிஷ்களை கண்டுபிடிக்க உதவும்."
    override val categoryNameLabel = "கேட்டகரி பெயர்"
    override val categoryExample = "உதாரணம்: Veg curry"
    override val setupItemsTitle = "மெனு ஐட்டம்ஸ் ஆட் செய்யவும்"
    override val setupItemsWhy = "விலை மற்றும் விருப்பமான போட்டோவுடன் டிஷ்களை சேர்க்கவும்."
    override val addItem = "ஆட் ஐட்டம்"
    override val setupTablesTitle = "டேபிள் மற்றும் சீட்ஸ் சேர்க்கவும்"
    override val setupTablesWhy = "ஃப்ரீ சீட்ஸ் மற்றும் டேபிள் ஷேரிங் எளிதாகும்."
    override val tableNameLabel = "டேபிள் பெயர்"
    override val tableExample = "உதாரணம்: Table 1"
    override val seatsLabel = "சீட்ஸ்"
    override val addTable = "ஆட் டேபிள்"
    override val setupReviewTitle = "ஆர்டர் எடுக்க ரெடி"
    override val setupReviewWhy = "செட்டப்பை சரிபார்க்கவும். பிறகு செட்டிங்ஸில் மாற்றலாம்."
    override val categoriesCountLabel = "கேட்டகரி"
    override val itemsCountLabel = "மெனு ஐட்டம்ஸ்"
    override val tablesCountLabel = "டேபிள்ஸ்"

    override val kpiSalesToday = "இன்றைய சேல்ஸ்"
    override val kpiOrdersCompleted = "கம்ப்ளீட் ஆர்டர்ஸ்"
    override val kpiActiveOrders = "ஆக்டிவ் ஆர்டர்ஸ்"
    override val kpiSeatsFree = "சீட்ஸ் ஃப்ரீ"
    override val ofTotalSeats = "%1\$d / %2\$d"
    override val newOrder = "நியூ ஆர்டர்"
    override val activeOrdersTitle = "ஆக்டிவ் ஆர்டர்ஸ்"
    override val emptyActiveOrders = "ஆக்டிவ் ஆர்டர்ஸ் இல்லை. நியூ ஆர்டர் டேப் செய்யவும்."
    override val peopleCountShort = "%1\$d பேர்"
    override val itemsCountShort = "%1\$d ஐட்டம்"
    override val takeawayLabel = "டேக்அவே"
    override val dineInLabel = "டைன்-இன்"
    override val fullLabel = "புல்"
    override val freeLabel = "%1\$d ஃப்ரீ"

    override val chooseOrderType = "ஆர்டர் டைப் தேர்வு"
    override val dineInSub = "டேபிள் மற்றும் சீட்ஸ் தேர்வு"
    override val takeawaySub = "பார்சல் கவுண்டர் ஆர்டர்"
    override val pickTableTitle = "டேபிள் தேர்வு செய்யவும்"
    override val howManyPeople = "எத்தனை பேர்?"
    override val customerNameOptional = "கஸ்டமர் பெயர் (ஆப்ஷனல்)"
    override val customerNameHint = "அதிகபட்சம் 30 எழுத்துகள்"
    override val continueLabel = "கன்டினியூ"
    override val addTableInSettingsMsg = "டைன்-இன் ஆர்டருக்கு செட்டிங்ஸில் டேபிள் ஆட் செய்யவும்"
    override val takeawayPreviewLabel = "டேக்அவே ஐடி"
    override val allChip = "ஆல்"
    override val searchMenuHint = "டிஷ் தேடவும்"
    override val noMenuItemsYet = "ஆக்டிவ் மெனு ஐட்டம்ஸ் இல்லை."
    override val addItemsInSettingsMsg = "ஆர்டர் எடுக்க செட்டிங்ஸில் கேட்டகரி மற்றும் ஐட்டம் ஆட் செய்யவும்."
    override val reviewOrder = "ரிவ்யூ"
    override val reviewOrderTitle = "ஆர்டர் ரிவ்யூ"
    override val totalLabel = "டோட்டல்"
    override val confirmOrder = "கன்பார்ம் ஆர்டர்"
    override val orderSavedMsg = "ஆர்டர் சேவ் ஆனது"
    override val seatConflictMsg = "சீட்ஸ் ஃப்ரீ இல்லை. வேறு டேபிள் தேர்வு செய்யவும்"
    override val pickAnotherTable = "வேறு டேபிள் தேர்வு"

    override val tabActive = "ஆக்டிவ்"
    override val tabCompleted = "கம்ப்ளீட்டட்"
    override val searchOrdersHint = "டேபிள், T-ID அல்லது பெயர் தேடவும்"
    override val noOrdersFound = "ஆர்டர்ஸ் இல்லை."
    override val selectOrderPrompt = "விவரம் பார்க்க ஒரு ஆர்டரை டேப் செய்யவும்."
    override val orderLabel = "ஆர்டர் %1\$d"
    override val statusOrdered = "ஆர்டர்டு"
    override val statusCompleted = "கம்ப்ளீட்டட்"
    override val addItems = "ஆட் ஐட்டம்ஸ்"
    override val cancelOrder = "கேன்சல் ஆர்டர்"
    override val cancelOrderConfirmTitle = "ஆர்டரை கேன்சல் செய்யவா?"
    override val cancelOrderConfirmMsg = "சீட்ஸ் ஃப்ரீ ஆகும், இது சேல்ஸில் சேராது."
    override val takePayment = "டேக் பேமெண்ட்"
    override val paidViaCash = "கேஷ் பேமெண்ட்"
    override val paidViaUpi = "யுபிஐ பேமெண்ட்"

    override val paymentTitle = "டேக் பேமெண்ட்"
    override val cashLabel = "கேஷ்"
    override val upiLabel = "யுபிஐ"
    override val amountReceivedOptional = "பெற்ற தொகை (₹, ஆப்ஷனல்)"
    override val changeToReturn = "மீதி சில்லறை"
    override val amountLessError = "பெற்ற தொகை பில் டோட்டலை விட குறைவாக இருக்கக்கூடாது."
    override val noQrMessage = "செட்டிங்ஸில் க்யூஆர் சேர்க்கவும், அல்லது எந்த க்யூஆரிலும் வாங்கி யுபிஐ தேர்வு செய்யவும்"
    override val paymentReceived = "பேமெண்ட் ரிசீவ்டு"
    override val paymentRecorded = "பேமெண்ட் ரெக்கார்டட்"

    override val salesTitle = "சேல்ஸ் அனலிட்டிக்ஸ்"
    override val todayLabel = "டுடே"
    override val yesterdayLabel = "எஸ்டர்டே"
    override val pickDateLabel = "தேதி தேர்வு"
    override val last7DaysTitle = "கடந்த 7 நாட்கள்"
    override val totalSalesLabel = "டோட்டல் சேல்ஸ்"
    override val guestsServedLabel = "கெஸ்ட்ஸ்"
    override val averageBillLabel = "ஆவரேஜ் பில்"
    override val vsYesterday = "நேற்றுடன் ஒப்பீடு"
    override val paymentSplitTitle = "கேஷ் vs யுபிஐ"
    override val typeSplitTitle = "டைன்-இன் vs டேக்அவே"
    override val salesByCategoryTitle = "கேட்டகரி வாரியான சேல்ஸ்"
    override val itemsSoldTitle = "விற்பனையான ஐட்டம்ஸ்"
    override val noSalesForDay = "இந்த நாளுக்கு கம்ப்ளீட் ஆர்டர்ஸ் இல்லை."

    override val unlockSettingsTitle = "செட்டிங்ஸ் பாஸ்கோட் உள்ளிடவும்"
    override val unlockSettingsPrompt = "ஃபிங்கர்பிரிண்ட் அல்லது பாஸ்கோட் மூலம் திறக்கவும். 15 நிமிடங்களுக்கு அன்லாக் இருக்கும்."
    override val setPasscodeTitle = "செட்டிங்ஸ் பாஸ்கோட் செட் செய்யவும்"
    override val setPasscodePrompt = "விலை மற்றும் டேபிள் மாற்றங்களைப் பாதுகாக்கவும்."
    override val enterPasscodeLabel = "பாஸ்கோட்"
    override val unlockButton = "அன்லாக் செட்டிங்ஸ்"
    override val wrongPasscodeError = "பாஸ்கோட் தவறு. மீண்டும் முயற்சிக்கவும்."
    override val settingsAccount = "அக்கவுண்ட்"
    override val settingsSecurity = "செக்யூரிட்டி"
    override val settingsMenu = "மெனு"
    override val settingsTables = "டேபிள் மற்றும் சீட்ஸ்"
    override val settingsPayments = "பேமெண்ட்ஸ்"
    override val settingsLanguage = "லாங்குவேஜ்"
    override val settingsBusinessDay = "பிசினஸ் டே"
    override val settingsAbout = "அபவுட் மற்றும் பிரைவசி"
    override val settingsDeleteAccount = "டெலீட் அக்கவுண்ட்"
    override val categoriesTab = "கேட்டகரீஸ்"
    override val itemsTab = "ஐட்டம்ஸ்"
    override val moveOrDeleteItemsFirst = "முதலில் இதன் ஐட்டம்களை மாற்றவும் அல்லது டெலீட் செய்யவும்"
    override val itemNameLabel = "ஐட்டம் பெயர்"
    override val itemPriceLabel = "விலை (₹)"
    override val itemCategoryLabel = "கேட்டகரி"
    override val itemActiveLabel = "நியூ ஆர்டரில் காட்டு"
    override val pickPhoto = "போட்டோ தேர்வு"
    override val removePhoto = "போட்டோ நீக்கு"
    override val saveItem = "சேவ் ஐட்டம்"
    override val deleteItem = "டெலீட் ஐட்டம்"
    override val deleteItemConfirm = "இந்த ஐட்டமை நீக்கவா? பழைய பில்களில் பெயரும் விலையும் இருக்கும்."
    override val addNewCategoryInline = "நியூ கேட்டகரி"
    override val priceChangeNewOrdersNote = "விலை மாற்றம் புதிய ஆர்டர்களுக்கு மட்டுமே பொருந்தும்."
    override val tableInUseNoDelete = "ஆக்டிவ் ஆர்டர் உள்ள டேபிளை டெலீட் செய்ய முடியாது."
    override val seatsBelowInUse = "பயன்பாட்டில் உள்ள %1\$d சீட்டுகளுக்குக் கீழ் குறைக்க முடியாது."
    override val uploadQrButton = "அப்லோட் யுபிஐ க்யூஆர்"
    override val replaceQrButton = "மாற்று யுபிஐ க்யூஆர்"
    override val removeQrButton = "ரிமூவ் க்யூஆர்"
    override val qrHelperText = "யுபிஐ பேமெண்ட் திரையில் காட்டப்படும். 10 MB வரை."
    override val bizDayNextDayNote = "புதிய நேரம் நாளையிலிருந்து அமலுக்கு வரும்."
    override val currentPasscodeLabel = "தற்போதைய பாஸ்கோட்"
    override val newPasscodeLabel = "புதிய பாஸ்கோட்"
    override val confirmPasscodeLabel = "பாஸ்கோட் கன்பார்ம்"
    override val passcodeUpdatedMsg = "பாஸ்கோட் அப்டேட் ஆனது"
    override val appVersionLabel = "ஆப் வெர்ஷன்"
    override val privacyPolicyLabel = "பிரைவசி பாலிசி"
    override val privacyPolicyText = "கடைஆர்டர் உங்கள் மெனு, டேபிள் மற்றும் ஆர்டர் விவரங்களை சிங்க் செய்ய பாதுகாப்பாக சேமிக்கிறது."
    override val deleteAccountWarning = "உங்கள் அக்கவுண்ட், மெனு, டேபிள் மற்றும் அனைத்து ஆர்டர் விவரங்களும் நிரந்தரமாக அழிக்கப்படும்."
    override val typeDeleteHint = "உறுதிப்படுத்த DELETE என டைப் செய்யவும்"
    override val deleteKeyword = "DELETE"
    override val deleteAccountButton = "டெலீட் ஆல் டேட்டா"

    override val errOwnerName = "ஓனர் பெயர் 2 முதல் 60 எழுத்துகள் இருக்க வேண்டும்."
    override val errRestaurantName = "ரெஸ்டாரன்ட் பெயர் 2 முதல் 80 எழுத்துகள் இருக்க வேண்டும்."
    override val errMobileNumber = "6, 7, 8 அல்லது 9-ல் தொடங்கும் 10 இலக்க நம்பர் உள்ளிடவும்."
    override val errPasscodeRule = "பாஸ்கோட் 4 முதல் 20 எழுத்துகள் (முன்/பின் ஸ்பேஸ் இல்லாமல்) இருக்க வேண்டும்."
    override val errPasscodeMismatch = "பாஸ்கோட் பொருந்தவில்லை."
    override val errCategoryEmpty = "கேட்டகரி பெயர் உள்ளிடவும் (1 - 40 எழுத்து)."
    override val errCategoryDuplicate = "இந்த கேட்டகரி ஏற்கனவே உள்ளது."
    override val errItemName = "ஐட்டம் பெயர் 1 முதல் 60 எழுத்துகள் இருக்க வேண்டும்."
    override val errItemDuplicate = "இந்த கேட்டகரியில் இதே பெயர் ஏற்கனவே உள்ளது."
    override val errItemPrice = "₹0 மேல் ₹99,999.99 வரை சரியான விலை உள்ளிடவும்."
    override val errTableName = "டேபிள் பெயர் 1 முதல் 20 எழுத்துகள் இருக்க வேண்டும்."
    override val errTableDuplicate = "இந்த டேபிள் பெயர் ஏற்கனவே உள்ளது."
    override val errImageTooLarge = "போட்டோ 10 MB அல்லது அதற்கும் குறைவாக இருக்க வேண்டும்."
    override val errImageInvalid = "போட்டோ படிக்க முடியவில்லை. JPG, PNG அல்லது WebP தேர்வு செய்யவும்."
    override val setupNeedsMenuMsg = "ஆர்டர் எடுக்க முதலில் செட்டிங்ஸில் 1 கேட்டகரி மற்றும் 1 ஐட்டம் சேர்க்கவும்."
    override val needPasscodeForSettings = "செட்டிங்ஸ் லாக் செய்ய பாஸ்கோட் செட் செய்யவும்."
    override val noPasscodeForgotHint = "கூகுள் அக்கவுண்ட் மூலம் சைன்-இன் செய்துள்ள ஓனர் செட்டிங்ஸ் பாஸ்கோடை மாற்றலாம்."
    override val mobileLockedNote = "இந்த வெர்ஷனில் மொபைல் நம்பரை மாற்ற முடியாது."

    override val showPasswordDesc = "பாஸ்கோடை காட்டு"
    override val hidePasswordDesc = "பாஸ்கோடை மறை"
    override val setupConfirmPasscodeLabel = "பாஸ்கோடை மீண்டும் உள்ளிடவும்"
    override val availableSeatsCountLabel = "காலி: %1\$d"
    override val occupiedSeatsCountLabel = "நிரம்பியது: %1\$d"
    override val tapChairsToSelect = "சீட் தேர்வு செய்ய நாற்காலியை தட்டவும்"
    override val seatSelectedCountMsg = "%1\$d சீட்டுகள் தேர்வு"
    override val upiIdLabel = "யுபிஐ ஐடி (ஆட்டோ க்யூஆர்-க்கு)"
    override val upiIdPlaceholder = "உதாரணம்: kadai@okicici"
    override val upiIdHelperText = "பில் தொகைக்கு ஏற்ப தானாக யுபிஐ க்யூஆர் உருவாக்க பயன்படும்."
    override val errUpiIdInvalid = "சரியான யுபிஐ ஐடி உள்ளிடவும் (உ-ம்: name@bank)."
    override val saveUpiIdButton = "யுபிஐ ஐடி சேவ்"
    override val enterUpiIdQuickPrompt = "பில் தொகைக்கான க்யூஆர் தானாக உருவாக்க யுபிஐ ஐடி உள்ளிடவும்."
    override val forgotGooglePassword = "கூகுள் பாஸ்வேர்ட் மறந்துவிட்டதா?"
    override val forgotPasscode = "பாஸ்கோட் மறந்துவிட்டதா?"
    override val resetPasscodeViaGoogle = "பாஸ்கோடை மாற்ற கூகுள் அக்கவுண்டை சரிபார்க்கவும்"
    override val unlockWithFingerprint = "ஃபிங்கர்பிரிண்ட் மூலம் திறக்கவும்"
    override val useFingerprintLabel = "ஃபிங்கர்பிரிண்ட் அன்லாக்"
    override val biometricPromptTitle = "செட்டிங்ஸ் அன்லாக்"
    override val biometricPromptSubtitle = "தொடர ஃபிங்கர்பிரிண்ட் சென்சாரை தொடவும்"
    override val biometricUsePasscode = "பாஸ்கோட் பயன்படுத்து"
    override val showSalesDesc = "இன்றைய சேல்ஸ் காட்டு"
    override val hideSalesDesc = "இன்றைய சேல்ஸ் மறை"
    override val salesHiddenMask = "₹ •••••"
    override val settingsBackup = "பேக்கப் மற்றும் சிங்க்"
    override val cloudBackupActiveMsg = "உங்கள் மெனு, டேபிள் மற்றும் அனைத்து ஆர்டர் விவரங்களும் கூகுள் அக்கவுண்ட் கிளவுட்டில் பாதுகாப்பாக சேமிக்கப்படுகின்றன. ஆப்பை நீக்கி மீண்டும் இன்ஸ்டால் செய்தாலும் தரவு திரும்ப வரும்."
    override val syncedStatusLabel = "கிளவுட் பேக்கப் அப்டேட் ஆகியுள்ளது"
    override val pendingSyncStatusLabel = "இன்டர்நெட் வந்ததும் சிங்க் ஆகும்"
    override val verifySyncButton = "கிளவுட் பேக்கப் சரிபார்"
    override val syncVerifiedMsg = "அனைத்து தரவும் கிளவுட்டில் சேமிக்கப்பட்டது"
    override val backupStatsSummary = "%1\$d கேட்டகரி · %2\$d ஐட்டம் · %3\$d டேபிள் · %4\$d ஆர்டர்"
    override val customRangeLabel = "தேதி வரம்பு"
    override val fromDateLabel = "முதல்"
    override val toDateLabel = "வரை"
    override val vsPreviousPeriod = "முந்தைய காலம் ஒப்பீடு"
    override val selectedRangeDaysTitle = "தினசரி விற்பனை"
    override val generatedQrToggle = "ஆட்டோ க்யூஆர்"
    override val backupQrImageToggle = "பேக்கப் க்யூஆர் படம்"
    override val noBackupQrHint = "பேக்கப் க்யூஆர் படம் சேமிக்கப்படவில்லை. கேலரியில் இருந்து சேர்க்கவும்."
    override val syncingChangesLabel = "ஆஃப்லைன் மாற்றங்கள் சிங்க் ஆகின்றன..."
    override val unsyncedLogoutTitle = "சிங்க் ஆகாத ஆஃப்லைன் மாற்றங்கள் உள்ளன"
    override val unsyncedLogoutOnlineMsg = "கிளவுட்டில் சேமிக்கப்படாத ஆர்டர்கள் அல்லது மாற்றங்கள் உள்ளன. தரவு இழப்பைத் தவிர்க்க சிங்க் செய்துவிட்டு லாக் அவுட் செய்யவும்."
    override val unsyncedLogoutOfflineMsg = "நீங்கள் ஆஃப்லைனில் உள்ளீர்கள். இப்போது லாக் அவுட் செய்தால் சிங்க் ஆகாத லோக்கல் மாற்றங்கள் அழிக்கப்படும்."
    override val syncAndLogOut = "சிங்க் செய்து லாக் அவுட்"
    override val discardAndLogOut = "அழித்து லாக் அவுட்"
    override val mergeTableButton = "டேபிள் மெர்ஜ்"
    override val mergeTablesTitle = "ஒரே பில்லுக்கு டேபிள் மெர்ஜ்"
    override val mergeTablesHint = "இந்த பில்லில் கூடுதல் நபர்களைச் சேர்க்க மற்ற டேபிள்களில் காலியான சீட்களைத் தேர்வு செய்யவும்."
    override val noOtherFreeTablesMsg = "மற்ற டேபிள்களில் இப்போது காலி சீட்கள் இல்லை."
    override val applyMerge = "மெர்ஜ் சேர்"
    override val clearMerge = "நீக்கு"
    override val mergedBadgeLabel = "+%1\$d மெர்ஜ்"
    override val mergedTotalGuestsLabel = "மொத்தம்: %1\$d சீட்ஸ்"
    override val pickTablesAgain = "டேபிள் மீண்டும் தேர்வு"
    override val linkSeatsButton = "சீட்ஸ் லிங்க்"
    override val linkSeatsTitle = "%1\$s உடன் சீட்ஸ் லிங்க்"
    override val linkSeatsHint = "இந்த ஒரே பில்லில் சேர்க்க மற்ற டேபிள்களில் காலி சீட்களைத் தேர்வு செய்யவும்."
    override val linkedSeatsCountLabel = "+%1\$d லிங்க்"
    override val linkedChairOwnedByMsg = "இந்த சீட் %1\$s பில்லுடன் இணைக்கப்பட்டுள்ளது."
    override val openPrimaryBill = "%1\$s பில் திற"
    override val unlinkThisSeat = "சீட் அன்லிங்க்"
    override val applyLinkedSeats = "லிங்க் சேவ்"
    override val noOtherTablesToLinkMsg = "சீட்ஸ் லிங்க் செய்ய வேறு டேபிள்கள் இல்லை."
    override val unlockSessionSubtitle = "உங்கள் ரெஸ்டாரன்ட் ஆர்டர் மற்றும் சேல்ஸை திறக்க சரிபார்க்கவும்."
    override val signedInAsLabel = "சைன் இன் செய்த அக்கவுண்ட்"
    override val enterPasswordLabel = "பாஸ்வேர்ட் உள்ளிடவும்"
    override val enterPasswordOption = "பாஸ்வேர்ட் உள்ளிடவும்"
    override val useFingerprintOption = "ஃபிங்கர்பிரிண்ட் பயன்படுத்து"
    override val forgotPasswordLink = "பாஸ்வேர்ட் மறந்துவிட்டதா?"
    override val verifyingIdentity = "சரிபார்க்கிறது..."
    override val switchAccountSignOut = "அக்கவுண்ட் மாற்று / சைன் அவுட்"
    override val deviceLockUnavailableMsg = "இந்த போனில் ஃபிங்கர்பிரிண்ட் செட் செய்யப்படவில்லை. பாஸ்வேர்ட் அல்லது பாஸ்வேர்ட் மறந்துவிட்டதா என்பதைப் பயன்படுத்தவும்."
    override val deviceLockPromptTitle = "கடைஆர்டர் அன்லாக்"
    override val deviceLockPromptSubtitle = "தொடர ஃபிங்கர்பிரிண்ட் சென்சாரை தொடவும்"
    override val wrongGoogleAccountError = "தயவுசெய்து சைன் இன் செய்த கூகுள் அக்கவுண்டைத் (%1\$s) தேர்ந்தெடுக்கவும்"
    override val resetAppPasswordPromptTitle = "ஆப் பாஸ்வேர்டை மாற்றவா?"
    override val resetAppPasswordPromptMsg = "உங்கள் கூகுள் அக்கவுண்ட் சரிபார்க்கப்பட்டது. புதிய பாஸ்வேர்ட் அமைக்கலாம் அல்லது Skip அழுத்தலாம்."
    override val skipForNow = "தவிர்"
    override val saveNewPassword = "பாஸ்வேர்ட் சேவ்"
    override val viewAll = "அனைத்தும் பார்"
    override val clearSearchDesc = "தேடலை அழி"
    override val settingsFilterAll = "ஆல்"
    override val settingsFilterStore = "கடை"
    override val settingsFilterApp = "அக்கவுண்ட்"
    override val settingsGroupStore = "கடை மற்றும் மெனு"
    override val settingsGroupAccount = "அக்கவுண்ட் மற்றும் சிஸ்டம்"
    override val upiConfiguredStatus = "யுபிஐ ரெடி"
    override val upiNotConfiguredStatus = "யுபிஐ ஐடி அல்லது க்யூஆர் சேர்க்கவும்"
}

private object HinglishStrings : UiStrings {
    override val appTitle = "कड़ाईऑर्डर"
    override val tagline = "आपके रेस्टोरेंट के लिए आसान ऑर्डर और डेली सेल्स ऐप।"
    override val signInWithGoogle = "गूगल साइन इन"
    override val signingIn = "साइन इन हो रहा है..."
    override val signInSubtitle = "कई फ़ोन पर ऑर्डर और सेल्स सिंक करने के लिए गूगल अकाउंट से साइन इन करें।"
    override val offlineBanner = "इंटरनेट नहीं है। ऑर्डर्स बाद में सिंक होंगे"
    override val tryAgain = "ट्राई अगेन"
    override val loading = "लोडिंग..."
    override val next = "नेक्स्ट"
    override val back = "बैक"
    override val skip = "स्किप"
    override val finish = "फिनिश"
    override val save = "सेव"
    override val cancel = "कैंसल"
    override val delete = "डिलीट"
    override val remove = "रिमूव"
    override val add = "ऐड"
    override val edit = "एडिट"
    override val done = "डन"
    override val confirm = "कन्फर्म"
    override val discard = "डिस्कार्ड"
    override val closeAppTitle = "ऐप क्लोज़ करें?"
    override val closeAppMessage = "बाहर निकलने के लिए क्लोज़ दबाएं।"
    override val stay = "स्टे"
    override val close = "क्लोज़"
    override val discardChangesTitle = "बदलाव डिस्कार्ड करें?"
    override val discardChangesMessage = "बिना सेव किया डेटा खो जाएगा।"
    override val discardOrderTitle = "यह ऑर्डर डिस्कार्ड करें?"
    override val discardOrderMessage = "इस ऑर्डर के आइटम्स अभी सेव नहीं हुए हैं।"

    override val navHome = "होम"
    override val navOrders = "ऑर्डर्स"
    override val navSales = "सेल्स"
    override val navSettings = "सेटिंग्स"
    override val navLogOut = "लॉग आउट"
    override val openMenuDesc = "मेनू खोलें"

    override val setupTitle = "गाइडेड सेटअप"
    override val setupStepOf = "स्टेप %1\$d / 6"
    override val setupLangTitle = "लैंग्वेज चुनें"
    override val setupLangWhy = "वह स्क्रिप्ट चुनें जिसे आपका स्टाफ सबसे तेज़ पढ़ सके।"
    override val setupAccountTitle = "रेस्टोरेंट डिटेल्स"
    override val setupAccountWhy = "मेनू ड्रॉअर और सेटिंग्स सुरक्षा के लिए।"
    override val ownerNameLabel = "ओनर नाम"
    override val ownerNameExample = "उदाहरण: Karthik"
    override val restaurantNameLabel = "रेस्टोरेंट नाम"
    override val restaurantNameExample = "उदाहरण: Mylapore Tiffin Centre"
    override val mobileNumberLabel = "मोबाइल नंबर"
    override val mobileNumberExample = "उदाहरण: 9840012345"
    override val settingsPasscodeLabel = "सेटिंग्स पासकोड (4 से 20 अक्षर)"
    override val settingsPasscodeHint = "हर बार सेटिंग्स खोलने पर पूछा जाएगा"
    override val setupBizDayTitle = "बिज़नेस डे एंड टाइम"
    override val setupBizDayWhy = "रात 12 बजे के बाद के पेमेंट इस समय तक आज की सेल्स में जुड़ेंगे।"
    override val businessDayEndsAt = "बिज़नेस डे खत्म होने का समय"
    override val setupCategoriesTitle = "मेनू कैटेगरी जोड़ें"
    override val setupCategoriesWhy = "सर्वर एक टैप में डिश ढूंढ सकेगा।"
    override val categoryNameLabel = "कैटेगरी नाम"
    override val categoryExample = "उदाहरण: Veg curry"
    override val setupItemsTitle = "मेनू आइटम्स जोड़ें"
    override val setupItemsWhy = "दाम और वैकल्पिक फोटो के साथ डिश बनाएं।"
    override val addItem = "ऐड आइटम"
    override val setupTablesTitle = "टेबल और सीट्स जोड़ें"
    override val setupTablesWhy = "फ्री सीट्स ट्रैक करें और टेबल शेयर करें।"
    override val tableNameLabel = "टेबल नाम"
    override val tableExample = "उदाहरण: Table 1"
    override val seatsLabel = "सीट्स"
    override val addTable = "ऐड टेबल"
    override val setupReviewTitle = "ऑर्डर लेने के लिए तैयार"
    override val setupReviewWhy = "सेटअप चेक करें। बाद में सेटिंग्स में बदल सकते हैं।"
    override val categoriesCountLabel = "कैटेगरी"
    override val itemsCountLabel = "मेनू आइटम्स"
    override val tablesCountLabel = "टेबल्स"

    override val kpiSalesToday = "आज की सेल्स"
    override val kpiOrdersCompleted = "कम्पलीट ऑर्डर्स"
    override val kpiActiveOrders = "एक्टिव ऑर्डर्स"
    override val kpiSeatsFree = "सीट्स फ्री"
    override val ofTotalSeats = "%1\$d / %2\$d"
    override val newOrder = "न्यू ऑर्डर"
    override val activeOrdersTitle = "एक्टिव ऑर्डर्स"
    override val emptyActiveOrders = "कोई एक्टिव ऑर्डर नहीं। शुरू करने के लिए न्यू ऑर्डर दबाएं।"
    override val peopleCountShort = "%1\$d गेस्ट्स"
    override val itemsCountShort = "%1\$d आइटम"
    override val takeawayLabel = "टेकअवे"
    override val dineInLabel = "डाइन-इन"
    override val fullLabel = "फुल"
    override val freeLabel = "%1\$d फ्री"

    override val chooseOrderType = "ऑर्डर टाइप चुनें"
    override val dineInSub = "टेबल और सीट्स चुनें"
    override val takeawaySub = "पार्सल काउंटर ऑर्डर"
    override val pickTableTitle = "टेबल चुनें"
    override val howManyPeople = "कितने लोग?"
    override val customerNameOptional = "कस्टमर नाम (ऑप्शनल)"
    override val customerNameHint = "अधिकतम 30 अक्षर"
    override val continueLabel = "कंटिन्यू"
    override val addTableInSettingsMsg = "डाइन-इन ऑर्डर के लिए सेटिंग्स में टेबल जोड़ें"
    override val takeawayPreviewLabel = "टेकअवे आईडी प्रीव्यू"
    override val allChip = "ऑल"
    override val searchMenuHint = "डिश सर्च करें"
    override val noMenuItemsYet = "अभी कोई एक्टिव आइटम नहीं है।"
    override val addItemsInSettingsMsg = "ऑर्डर लेने से पहले सेटिंग्स में कैटेगरी और आइटम जोड़ें।"
    override val reviewOrder = "रिव्यू"
    override val reviewOrderTitle = "ऑर्डर रिव्यू"
    override val totalLabel = "टोटल"
    override val confirmOrder = "कन्फर्म ऑर्डर"
    override val orderSavedMsg = "ऑर्डर सेव हो गया"
    override val seatConflictMsg = "सीट्स अब फ्री नहीं हैं। दूसरा टेबल चुनें"
    override val pickAnotherTable = "दूसरा टेबल चुनें"

    override val tabActive = "एक्टिव"
    override val tabCompleted = "कम्पलीटेड"
    override val searchOrdersHint = "टेबल, T-ID या कस्टमर खोजें"
    override val noOrdersFound = "कोई ऑर्डर नहीं मिला।"
    override val selectOrderPrompt = "डिटेल्स देखने के लिए ऑर्डर चुनें।"
    override val orderLabel = "ऑर्डर %1\$d"
    override val statusOrdered = "ऑर्डर्ड"
    override val statusCompleted = "कम्पलीटेड"
    override val addItems = "ऐड आइटम्स"
    override val cancelOrder = "कैंसल ऑर्डर"
    override val cancelOrderConfirmTitle = "यह ऑर्डर कैंसल करें?"
    override val cancelOrderConfirmMsg = "सीट्स फ्री हो जाएंगी और यह सेल्स में नहीं जुड़ेगा।"
    override val takePayment = "टेक पेमेंट"
    override val paidViaCash = "कैश पेमेंट"
    override val paidViaUpi = "यूपीआई पेमेंट"

    override val paymentTitle = "टेक पेमेंट"
    override val cashLabel = "कैश"
    override val upiLabel = "यूपीआई"
    override val amountReceivedOptional = "मिला कैश (₹, ऑप्शनल)"
    override val changeToReturn = "वापस करने वाला चेंज"
    override val amountLessError = "मिला कैश बिल टोटल से कम नहीं हो सकता।"
    override val noQrMessage = "सेटिंग्स में क्यूआर जोड़ें, या किसी भी क्यूआर पर लेकर यूपीआई चुनें"
    override val paymentReceived = "पेमेंट रिसीव्ड"
    override val paymentRecorded = "पेमेंट रिकॉर्डेड"

    override val salesTitle = "सेल्स एनालिटिक्स"
    override val todayLabel = "टुडे"
    override val yesterdayLabel = "यस्टरडे"
    override val pickDateLabel = "डेट चुनें"
    override val last7DaysTitle = "पिछले 7 दिन"
    override val totalSalesLabel = "टोटल सेल्स"
    override val guestsServedLabel = "गेस्ट्स"
    override val averageBillLabel = "एवरेज बिल"
    override val vsYesterday = "पिछले दिन से"
    override val paymentSplitTitle = "कैश vs यूपीआई"
    override val typeSplitTitle = "डाइन-इन vs टेकअवे"
    override val salesByCategoryTitle = "कैटेगरी के अनुसार सेल्स"
    override val itemsSoldTitle = "बिके हुए आइटम्स"
    override val noSalesForDay = "इस दिन के लिए कोई कम्पलीट ऑर्डर नहीं।"

    override val unlockSettingsTitle = "सेटिंग्स पासकोड डालें"
    override val unlockSettingsPrompt = "फिंगरप्रिंट या पासकोड से अनलॉक करें। यह 15 मिनट तक अनलॉक रहेगा।"
    override val setPasscodeTitle = "सेटिंग्स पासकोड सेट करें"
    override val setPasscodePrompt = "दाम, टेबल और अकाउंट सेटिंग्स को सुरक्षित रखें।"
    override val enterPasscodeLabel = "पासकोड"
    override val unlockButton = "अनलॉक सेटिंग्स"
    override val wrongPasscodeError = "पासकोड गलत है। फिर से कोशिश करें।"
    override val settingsAccount = "अकाउंट"
    override val settingsSecurity = "सिक्योरिटी"
    override val settingsMenu = "मेनू"
    override val settingsTables = "टेबल और सीट्स"
    override val settingsPayments = "पेमेंट्स"
    override val settingsLanguage = "लैंग्वेज"
    override val settingsBusinessDay = "बिज़नेस डे"
    override val settingsAbout = "अबाउट और प्राइवेसी"
    override val settingsDeleteAccount = "डिलीट अकाउंट"
    override val categoriesTab = "कैटेगरीज़"
    override val itemsTab = "आइटम्स"
    override val moveOrDeleteItemsFirst = "पहले इसके आइटम्स हटाएं या बदलें"
    override val itemNameLabel = "आइटम नाम"
    override val itemPriceLabel = "दाम (₹)"
    override val itemCategoryLabel = "कैटेगरी"
    override val itemActiveLabel = "नए ऑर्डर के लिए उपलब्ध"
    override val pickPhoto = "फोटो चुनें"
    override val removePhoto = "फोटो हटाएं"
    override val saveItem = "सेव आइटम"
    override val deleteItem = "डिलीट आइटम"
    override val deleteItemConfirm = "यह आइटम हटाएं? पुराने ऑर्डर्स में इसका नाम और दाम रहेगा।"
    override val addNewCategoryInline = "नई कैटेगरी"
    override val priceChangeNewOrdersNote = "दाम में बदलाव सिर्फ नए ऑर्डर्स पर लागू होगा।"
    override val tableInUseNoDelete = "एक्टिव ऑर्डर वाले टेबल को डिलीट नहीं कर सकते।"
    override val seatsBelowInUse = "अभी उपयोग में %1\$d सीट्स से कम नहीं कर सकते।"
    override val uploadQrButton = "यूपीआई क्यूआर अपलोड"
    override val replaceQrButton = "यूपीआई क्यूआर बदलें"
    override val removeQrButton = "क्यूआर हटाएं"
    override val qrHelperText = "यूपीआई पेमेंट स्क्रीन पर दिखेगा। 10 MB तक।"
    override val bizDayNextDayNote = "नया बिज़नेस डे टाइम कल से लागू होगा।"
    override val currentPasscodeLabel = "मौजूदा पासकोड"
    override val newPasscodeLabel = "नया पासकोड"
    override val confirmPasscodeLabel = "नया पासकोड कन्फर्म करें"
    override val passcodeUpdatedMsg = "पासकोड अपडेट हो गया"
    override val appVersionLabel = "ऐप वर्जन"
    override val privacyPolicyLabel = "प्राइवेसी पॉलिसी"
    override val privacyPolicyText = "कड़ाईऑर्डर आपके मेनू, टेबल और ऑर्डर्स को मल्टी-फ़ोन सिंक के लिए सुरक्षित स्टोर करता है।"
    override val deleteAccountWarning = "आपका रेस्टोरेंट प्रोफ़ाइल, मेनू, टेबल और सभी ऑर्डर्स हमेशा के लिए डिलीट हो जाएंगे।"
    override val typeDeleteHint = "कन्फर्म करने के लिए DELETE लिखें"
    override val deleteKeyword = "DELETE"
    override val deleteAccountButton = "सभी डेटा डिलीट करें"

    override val errOwnerName = "ओनर नाम 2 से 60 अक्षर का होना चाहिए।"
    override val errRestaurantName = "रेस्टोरेंट नाम 2 से 80 अक्षर का होना चाहिए।"
    override val errMobileNumber = "6, 7, 8 या 9 से शुरू होने वाला 10 अंकों का नंबर डालें।"
    override val errPasscodeRule = "पासकोड 4 से 20 अक्षर का हो और आगे/पीछे स्पेस न हो।"
    override val errPasscodeMismatch = "पासकोड मैच नहीं हो रहा।"
    override val errCategoryEmpty = "कैटेगरी नाम डालें (1 से 40 अक्षर)।"
    override val errCategoryDuplicate = "यह कैटेगरी पहले से मौजूद है।"
    override val errItemName = "आइटम नाम 1 से 60 अक्षर का होना चाहिए।"
    override val errItemDuplicate = "इस कैटेगरी में यह आइटम नाम पहले से है।"
    override val errItemPrice = "₹0 से अधिक और ₹99,999.99 तक सही दाम डालें।"
    override val errTableName = "टेबल नाम 1 से 20 अक्षर का होना चाहिए।"
    override val errTableDuplicate = "यह टेबल नाम पहले से मौजूद है।"
    override val errImageTooLarge = "फोटो 10 MB या उससे कम होनी चाहिए।"
    override val errImageInvalid = "फोटो पढ़ी नहीं जा सकी। JPG, PNG या WebP चुनें।"
    override val setupNeedsMenuMsg = "ऑर्डर लेने से पहले सेटिंग्स में कम से कम 1 कैटेगरी और 1 आइटम जोड़ें।"
    override val needPasscodeForSettings = "सेटिंग्स लॉक करने के लिए पासकोड सेट करें।"
    override val noPasscodeForgotHint = "गूगल अकाउंट से लॉग-इन ओनर अकाउंट में पासकोड अपडेट कर सकते हैं।"
    override val mobileLockedNote = "इस वर्जन में मोबाइल नंबर बदला नहीं जा सकता।"

    override val showPasswordDesc = "पासकोड दिखाएं"
    override val hidePasswordDesc = "पासकोड छुपाएं"
    override val setupConfirmPasscodeLabel = "सेटिंग्स पासकोड फिर से डालें"
    override val availableSeatsCountLabel = "उपलब्ध: %1\$d"
    override val occupiedSeatsCountLabel = "भरी हुई: %1\$d"
    override val tapChairsToSelect = "सीट चुनने के लिए कुर्सी पर टैप करें"
    override val seatSelectedCountMsg = "%1\$d सीट चुनी गईं"
    override val upiIdLabel = "मर्चेंट यूपीआई आईडी (ऑटो क्यूआर के लिए)"
    override val upiIdPlaceholder = "उदाहरण: kadai@okicici"
    override val upiIdHelperText = "पेमेंट पर सटीक बिल राशि का यूपीआई क्यूआर अपने आप बनाने के लिए उपयोग होगा।"
    override val errUpiIdInvalid = "सही यूपीआई आईडी डालें (जैसे name@bank)।"
    override val saveUpiIdButton = "यूपीआई आईडी सेव करें"
    override val enterUpiIdQuickPrompt = "बिल राशि का ऑटो क्यूआर बनाने के लिए अपना मर्चेंट यूपीआई आईडी डालें।"
    override val forgotGooglePassword = "गूगल पासवर्ड भूल गए?"
    override val forgotPasscode = "पासकोड भूल गए?"
    override val resetPasscodeViaGoogle = "पासकोड रीसेट करने के लिए गूगल अकाउंट सत्यापित करें"
    override val unlockWithFingerprint = "फिंगरप्रिंट से अनलॉक करें"
    override val useFingerprintLabel = "फिंगरप्रिंट अनलॉक"
    override val biometricPromptTitle = "सेटिंग्स अनलॉक करें"
    override val biometricPromptSubtitle = "जारी रखने के लिए फिंगरप्रिंट सेंसर छुएं"
    override val biometricUsePasscode = "पासकोड उपयोग करें"
    override val showSalesDesc = "आज की सेल्स दिखाएं"
    override val hideSalesDesc = "आज की सेल्स छुपाएं"
    override val salesHiddenMask = "₹ •••••"
    override val settingsBackup = "बैकअप और सिंक"
    override val cloudBackupActiveMsg = "आपका मेनू, टेबल और पुराने सभी ऑर्डर्स आपके गूगल अकाउंट के क्लाउड में सुरक्षित रहते हैं। ऐप अनइंस्टॉल करके दोबारा डालने पर सब डेटा वापस आ जाएगा।"
    override val syncedStatusLabel = "क्लाउड बैकअप अपडेट है"
    override val pendingSyncStatusLabel = "इंटरनेट मिलने पर सिंक होगा"
    override val verifySyncButton = "अभी क्लाउड बैकअप जांचें"
    override val syncVerifiedMsg = "सारा डेटा क्लाउड में सुरक्षित सिंक हो गया है"
    override val backupStatsSummary = "%1\$d कैटेगरी · %2\$d आइटम · %3\$d टेबल · %4\$d ऑर्डर"
    override val customRangeLabel = "कस्टम रेंज"
    override val fromDateLabel = "कब से"
    override val toDateLabel = "कब तक"
    override val vsPreviousPeriod = "पिछली अवधि से"
    override val selectedRangeDaysTitle = "दैनिक बिक्री"
    override val generatedQrToggle = "जनरेटेड क्यूआर"
    override val backupQrImageToggle = "बैकअप क्यूआर इमेज"
    override val noBackupQrHint = "अभी कोई बैकअप क्यूआर इमेज सेव नहीं है। गैलरी से चुनें।"
    override val syncingChangesLabel = "ऑफलाइन बदलाव सिंक हो रहे हैं..."
    override val unsyncedLogoutTitle = "बिना सिंक हुए ऑफलाइन बदलाव"
    override val unsyncedLogoutOnlineMsg = "कुछ ऑर्डर या बदलाव अभी क्लाउड बैकअप में अपलोड हो रहे हैं। डेटा सुरक्षित रखने के लिए लॉग आउट से पहले सिंक करें।"
    override val unsyncedLogoutOfflineMsg = "आप अभी ऑफलाइन हैं और कुछ बदलाव सिंक नहीं हुए हैं। अभी लॉग आउट करने पर इस डिवाइस से बिना सिंक हुआ डेटा हट जाएगा।"
    override val syncAndLogOut = "सिंक करके लॉग आउट करें"
    override val discardAndLogOut = "डेटा हटाकर लॉग आउट करें"
    override val mergeTableButton = "टेबल मर्ज करें"
    override val mergeTablesTitle = "एक ही बिल के लिए टेबल मर्ज करें"
    override val mergeTablesHint = "इसी बिल में और गेस्ट्स जोड़ने के लिए दूसरे टेबल से खाली सीटें चुनें।"
    override val noOtherFreeTablesMsg = "अभी दूसरे टेबल पर कोई खाली सीट उपलब्ध नहीं है।"
    override val applyMerge = "मर्ज लागू करें"
    override val clearMerge = "हटाएं"
    override val mergedBadgeLabel = "+%1\$d मर्ज"
    override val mergedTotalGuestsLabel = "कुल: %1\$d सीट्स"
    override val pickTablesAgain = "टेबल फिर चुनें"
    override val linkSeatsButton = "सीट्स लिंक करें"
    override val linkSeatsTitle = "%1\$s से सीट्स लिंक करें"
    override val linkSeatsHint = "इस एक ही बिल में जोड़ने के लिए दूसरे टेबल से खाली कुर्सियां चुनें।"
    override val linkedSeatsCountLabel = "+%1\$d लिंक"
    override val linkedChairOwnedByMsg = "यह कुर्सी अभी %1\$s के बिल से जुड़ी है।"
    override val openPrimaryBill = "%1\$s का बिल खोलें"
    override val unlinkThisSeat = "सीट अनलिंक करें"
    override val applyLinkedSeats = "लिंक सेव करें"
    override val noOtherTablesToLinkMsg = "सीट्स लिंक करने के लिए कोई अन्य टेबल उपलब्ध नहीं है।"
    override val unlockSessionSubtitle = "अपने रेस्टोरेंट ऑर्डर और सेल्स खोलने के लिए पहचान कन्फर्म करें।"
    override val signedInAsLabel = "साइन इन अकाउंट"
    override val enterPasswordLabel = "पासवर्ड दर्ज करें"
    override val enterPasswordOption = "पासवर्ड दर्ज करें"
    override val useFingerprintOption = "फिंगरप्रिंट उपयोग करें"
    override val forgotPasswordLink = "पासवर्ड भूल गए?"
    override val verifyingIdentity = "सत्यापन हो रहा है..."
    override val switchAccountSignOut = "अकाउंट बदलें / साइन आउट"
    override val deviceLockUnavailableMsg = "इस फ़ोन में फिंगरप्रिंट सेट नहीं है। कृपया पासवर्ड या पासवर्ड भूल गए विकल्प का उपयोग करें।"
    override val deviceLockPromptTitle = "कड़ाईऑर्डर अनलॉक करें"
    override val deviceLockPromptSubtitle = "जारी रखने के लिए फिंगरप्रिंट सेंसर छुएं"
    override val wrongGoogleAccountError = "कृपया साइन इन किया हुआ गूगल अकाउंट (%1\$s) चुनें"
    override val resetAppPasswordPromptTitle = "ऐप पासवर्ड रीसेट करें?"
    override val resetAppPasswordPromptMsg = "आपका गूगल अकाउंट सत्यापित हो गया है। नया पासवर्ड सेट करें या आगे बढ़ने के लिए स्किप करें।"
    override val skipForNow = "स्किप करें"
    override val saveNewPassword = "पासवर्ड सेव करें"
    override val viewAll = "सभी देखें"
    override val clearSearchDesc = "सर्च हटाएं"
    override val settingsFilterAll = "ऑल"
    override val settingsFilterStore = "स्टोर"
    override val settingsFilterApp = "अकाउंट"
    override val settingsGroupStore = "स्टोर और मेन्यू"
    override val settingsGroupAccount = "अकाउंट और सिस्टम"
    override val upiConfiguredStatus = "यूपीआई तैयार"
    override val upiNotConfiguredStatus = "यूपीआई आईडी या क्यूआर जोड़ें"
}
