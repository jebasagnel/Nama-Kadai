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
    val pendingSyncQueueTitle: String
    val pendingSyncQueueEmpty: String
    val pendingSyncRetryAll: String
    val pendingSyncRetryItem: String
    val pendingSyncAuthBanner: String
    val pendingSyncSignInAgain: String
    val syncStatusNeedsAttention: String
    val syncStatusPendingRetry: String
    val syncAttemptsLabel: String
    val syncQueueOpenDesc: String
    val verifySyncButton: String
    val syncVerifiedMsg: String
    val settingsKds: String
    val settingsKdsDesc: String
    val kdsEnableTitle: String
    val kdsEnableSubtitle: String
    val kdsDeviceRoleTitle: String
    val kdsRoleCounter: String
    val kdsRoleKitchen: String
    val kdsRoleSubtitle: String
    val kdsOwnerPinGuardTitle: String
    val kdsOwnerPinGuardSubtitle: String
    val kdsOwnerPinNotSetHint: String
    val kdsChimeTitle: String
    val kdsChimeSubtitle: String
    val kdsStockoutBannerTitle: String
    val kdsStockoutBannerSubtitle: String
    val kdsStockoutMutateMenuTitle: String
    val kdsStockoutMutateMenuSubtitle: String
    val kdsSendToKitchenCta: String
    val kdsOpenKitchenDesc: String
    val kdsActiveTab: String
    val kdsHistoryTab: String
    val kdsEmptyActive: String
    val kdsEmptyHistory: String
    val kdsStatusNew: String
    val kdsStatusPreparing: String
    val kdsStatusReady: String
    val kdsStatusServed: String
    val kdsStatusCancelled: String
    val kdsItemQueued: String
    val kdsItemCooking: String
    val kdsItemDone: String
    val kdsItemOutOfStock: String
    val kdsActionStartPrep: String
    val kdsActionMarkReady: String
    val kdsActionMarkServed: String
    val kdsActionRecall: String
    val kdsActionUndo: String
    val kdsActionCancelTicket: String
    val kdsActionAcknowledge: String
    val kdsActionSwitchToCounter: String
    val kdsDeltaUpdatedBadge: String
    val kdsNeedsAckBadge: String
    val kdsReasonOutOfStock: String
    val kdsReasonDuplicate: String
    val kdsReasonCustomerChange: String
    val kdsCancelDialogTitle: String
    val kdsCancelItemDialogTitle: String
    val kdsChefCancelledTitle: String
    val kdsChefCancelledMsg: String
    val kdsShiftStockoutBannerPrefix: String
    val kdsPinPromptTitle: String
    val kdsPinPromptSubtitle: String
    val kdsPinPromptConfirm: String
    val kdsPinWrongError: String
    val kdsTicketShortLabel: String
    val kdsMuteChimeDesc: String
    val kdsUnmuteChimeDesc: String
    val kdsMarkItemCancelDesc: String
    val kdsRemovedByKitchenTitle: String
    val kdsOrderCancelledByKitchenMsg: String
    val kdsPinRecoveryOwnerOnlyNote: String
    val kdsReinstallProtectionActiveTitle: String
    val kdsReinstallProtectionActiveSubtitle: String
    val kdsReinstallProtectionNeedsPinSubtitle: String
    val kdsItemAddOnNew: String
    val kdsNotifNewOrderTitle: String
    val kdsNotifAddOnTitle: String
    val kdsNotifMultipleOrdersTitle: String
    val kdsNotifOrderBody: String
    val kdsChimeOwnerOnlyNote: String
    val kdsSoundOwnerOnStatus: String
    val kdsSoundOwnerOffStatus: String
    val kdsSoundOwnerOnlyHint: String
    val kdsHapticsTitle: String
    val kdsHapticsOnDesc: String
    val kdsHapticsOffDesc: String
    val kdsHapticsOnBadge: String
    val kdsHapticsOffBadge: String
    val kdsNotifPermissionBanner: String
    val kdsNotifPermissionAllowBtn: String
    val securityVerifyOfflineTitle: String
    val securityVerifyOfflineBody: String
    val retryVerificationButton: String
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
    val liveFloorTitle: String
    val staleOrderBadge: String
    val staleOrdersBannerTitle: String
    val staleOrderDetailWarning: String
    val settleActionLabel: String
    val settingsTableManagementTitle: String
    val settingsTableManagementOnSub: String
    val settingsTableManagementOffSub: String
    val homeQuickModeBannerTitle: String
    val homeQuickModeBannerSub: String
    val addButtonLabel: String
    val placeOrderCta: String
    val quickCheckoutBarSub: String
    val tableQueueBarSub: String
    val quickCheckoutLabel: String
    val editAmountButton: String
    val finalBillAmountLabel: String
    val calculatedSubtotalLabel: String
    val resetAmountButton: String
    val errBillAmountInvalid: String
    val adjustedBadgeLabel: String
    val combosLabel: String
    val enableCombosTitle: String
    val enableCombosOnSub: String
    val enableCombosOffSub: String
    val manageCombosTitle: String
    val manageCombosSub: String
    val manageCombosEmptyTitle: String
    val manageCombosEmptySub: String
    val createComboCta: String
    val editComboTitle: String
    val comboStepIndicator: String
    val comboStep1Title: String
    val comboStep2Title: String
    val comboSelectedSummary: String
    val comboIndividualTotalLabel: String
    val comboSavingsBadge: String
    val comboNameLabel: String
    val comboCustomPriceLabel: String
    val comboActiveLabel: String
    val saveComboCta: String
    val deleteComboCta: String
    val deleteComboConfirm: String
    val comboItemUpdatedBadge: String
    val comboItemRemovedBadge: String
    val comboRemovedSnapshotHint: String
    val errComboName: String
    val errComboDuplicate: String
    val errComboPrice: String
    val errComboItemsRequired: String
    val comboLabelPrefix: String
    val exportStoreBackup: String
    val saveBackupFileButton: String
    val shareBackupFileButton: String
    val restoreBackupButton: String
    val backupSavedMsg: String
    val restorePreviewTitle: String
    val restorePreviewMeta: String
    val restorePreviewRowNewAndSkip: String
    val restorePreviewRowNewOnly: String
    val restorePreviewInvalidSkipped: String
    val restorePreviewNothingNew: String
    val restorePreviewSafeNote: String
    val restoreConfirmButton: String
    val restoringBackupLabel: String
    val readingBackupLabel: String
    val restoreSuccessMsg: String
    val salesFilterAll: String
    val salesFilterCash: String
    val salesFilterUpi: String
    val salesShareSummaryButton: String
    val salesExportCsvButton: String
    val salesExportCsvTitle: String
    val salesSaveCsvButton: String
    val salesShareCsvButton: String
    val salesCsvSavedMsg: String
    val salesNoMatchingToExport: String
    val salesSummaryTitle: String
    val salesSummaryDiscount: String
    val salesSummaryPaymentSplit: String
    val salesSummaryOrderTypeSplit: String
    val salesSummaryTopItems: String
    val salesSummaryFilters: String
    val errTooManyPinAttempts: String
    val addItemsEmptySearchMsg: String
    val tabCancelled: String
    val statusCancelled: String
    val cancelledExcludedBanner: String
    val businessDayActiveLabel: String
    val daytimeCutoffWarning: String
    val importMenuButton: String
    val importMenuTitle: String
    val importCopyPromptButton: String
    val importPromptCopiedMsg: String
    val importPromptHint: String
    val importPasteLabel: String
    val importPasteClipboardButton: String
    val importLiveDetectedCount: String
    val importUploadFileButton: String
    val importParsePreviewButton: String
    val importBackToInput: String
    val importSkipDuplicates: String
    val importConfirmSingleButton: String
    val importConfirmButton: String
    val importReadyBadge: String
    val importDuplicateBadge: String
    val importDuplicateBatchBadge: String
    val importSkippedBadge: String
    val importInvalidNameBadge: String
    val importInvalidPriceBadge: String
    val importInvalidBadge: String
    val importRenameDuplicateAction: String
    val importSkipAction: String
    val importIncludeAction: String
    val importSummaryCounts: String
    val importEmptyError: String
    val importSuccessMsg: String
    val importInsertOneAction: String
    val importSingleSuccessMsg: String
    val importFileReadError: String
    val bulkMoveButton: String
    val bulkSelectCountLabel: String
    val bulkSelectAll: String
    val bulkClearSelection: String
    val bulkMoveToCategoryTitle: String
    val bulkMoveSuccessMsg: String
    val exportMenuButton: String
    val exportMenuTitle: String
    val exportJsonFormat: String
    val exportCsvFormat: String
    val exportShareAction: String
    val exportSaveFileAction: String
    val exportMenuSuccessMsg: String
    val editCategoryTitle: String
    val assignedItemsHeader: String
    val categoryItemCountLabel: String
    val categorySingleItemCountLabel: String
    val addItemsPickerTitle: String
    val searchItemsPlaceholder: String
    val noAssignedItemsMsg: String
    val noAssignableItemsMsg: String
    val unassignedCategoryLabel: String
    val removeFromCategoryDesc: String
    val categorySavedMsg: String
    val vegLabel: String
    val nonVegLabel: String
    val dietaryTypeLabel: String
    val settingsQuickPayNowTitle: String
    val settingsQuickPayNowOnSub: String
    val settingsQuickPayNowOffSub: String
    val settingsQuickPayNowAppliesNote: String
    val quickModePayNowPill: String
    val quickModePayLaterPill: String
    val eatThenPayQueueBarSub: String
    val eatThenPayReviewSub: String
    val fixToMidnightNowButton: String
    val dateLagWarningMessage: String
    val daytimeCutoffImmediateNote: String
    val continueWithGoogleButton: String
    val enableDietaryBadgesTitle: String
    val enableDietaryBadgesOnSub: String
    val enableDietaryBadgesOffSub: String
    val adjustDiscountRupeesChip: String
    val adjustDiscountPercentChip: String
    val discountAmountLabel: String
    val discountPercentLabel: String
    val discountSavedSummary: String
    val errDiscountExceedsSubtotal: String
    val errDiscountPercentInvalid: String
    val zeroBillUpiNotice: String
    val settingsMenuCatalogTitle: String
    val settingsTablesOrderFlowTitle: String
    val settingsBillingBizDayTitle: String
    val settingsDataBackupSyncTitle: String
    val settingsAccountSecurityAppTitle: String
    val settingsDefaultAdjustModeTitle: String
    val settingsDefaultAdjustModeSub: String
    val settingsSavedTablesHeader: String
    val settingsTablesCollapsedHint: String
    val settingsQuickOrderFlowHeader: String
    val settingsLocalBackupNote: String
    val settingsTabProfile: String
    val settingsTabSecurity: String
    val settingsTabLanguageApp: String
    val itemsSoldCountLabel: String
    val quickSalesSummaryTitle: String
    val directBillsLabel: String
    val avgItemsPerOrderLabel: String
    val quickModeSalesSubtitle: String
    val menuHubItemsCategoriesTitle: String
    val menuHubPrefsDataTitle: String
    val menuHubPrefsDataSub: String
    val catalogTogglesSectionHeader: String
    val catalogDataSectionHeader: String
    val menuImportRowSub: String
    val menuExportRowSub: String
    val menuExportEmptySub: String
    val menuItemsEmptySearchMsg: String
    val appUpdateCardTitle: String
    val appUpdateAvailableTitle: String
    val appUpdateAvailableSub: String
    val installUpdateButton: String
    val checkForUpdatesButton: String
    val checkingForUpdatesLabel: String
    val appUpToDateMsg: String
    val appUpdateDownloadingMsg: String
    val appUpdateDownloadingUnknownMsg: String
    val appUpdatePermissionTitle: String
    val appUpdatePermissionMsg: String
    val allowInstallPermissionButton: String
    val updateSourceNotConfiguredMsg: String
    val appUpdateWhatsNewTitle: String
    val appUpdateReadyInstallerMsg: String
    val appUpdateBadgeLabel: String
    val dismissLabel: String
    val smartAlertsSectionTitle: String
    val smartAlertsToggleTitle: String
    val smartAlertsToggleOnSub: String
    val smartAlertsToggleOffSub: String
    val openingTimeLabel: String
    val closingTimeLabel: String
    val smartAlertsSavedMsg: String
    val notifPermissionNeededMsg: String
    val allowNotificationsButton: String
    val notifPreOpenTitle: String
    val notifPreOpenBodyFull: String
    val notifPreOpenBodyItems: String
    val notifPreOpenBodyFallback: String
    val notifOpeningTitle: String
    val notifOpeningBody: String
    val notifShiftPulseTitle: String
    val notifPulseStatsOrdersAndTokens: String
    val notifPulseStatsOrdersAndOpen: String
    val notifPulseStatsOrdersOnly: String
    val notifPulseStatsOpenOnly: String
    val notifPulseStatsZeroFallback: String
    val notifPulseTipCombos: String
    val notifPulseTipQuickBill: String
    val notifPulseTipSettleOpen: String
    val notifPulseTipStockCheck: String
    val notifUnsettledGuardTitle: String
    val notifUnsettledGuardBodyWithTokens: String
    val notifUnsettledGuardBody: String
    val notifPreCloseTitle: String
    val notifPreCloseBodyOpenWithTokens: String
    val notifPreCloseBodyOpen: String
    val notifPreCloseBodyClear: String
    val notifDayEndTitle: String
    val notifDayEndBodyWithOrders: String
    val notifDayEndBodyFallback: String
    val updateNowButton: String
    val remindMeLaterButton: String
    val updateGraceBannerSub: String
    val updateMandatoryTitle: String
    val updateReadyMandatoryBody: String
    val updateDownloadingMandatoryBody: String
    val updateDataSafeNote: String
    val retryDownloadButton: String
    val notifUpdateReminderTitle: String
    val notifUpdateReminderBody: String
    val unfinishedOrderTitle: String
    val unfinishedOrderSub: String
    val resumeOrderButton: String
    val discardDraftButton: String
    val updateQueuedNotice: String
    val splitLabel: String
    val splitUpiAmountLabel: String
    val splitCashBadgeFormat: String
    val splitEnterUpiHint: String
    val paidViaSplit: String
    val homeWidgetsCardTitle: String
    val homeWidgetsCardSub: String
    val homeWidgetQuickBillTitle: String
    val homeWidgetQuickBillSub: String
    val homeWidgetSalesPulseTitle: String
    val homeWidgetSalesPulseSub: String
    val homeWidgetActiveFloorTitle: String
    val homeWidgetActiveFloorSub: String
    val homeWidgetKitchenQueueTitle: String
    val homeWidgetKitchenQueueSub: String
    val homeWidgetsKitchenLockedNote: String
    val homeWidgetPinButton: String
    val homeWidgetPinRequestedMsg: String
    val homeWidgetPinUnsupportedMsg: String
    val settingsThemeTitle: String
    val themeModeLight: String
    val themeModeDark: String
    val themeModeSystem: String
    val floorBillAndMinsShort: String
    val floorMultiBillsAndAmountShort: String
    val directTableSelectedSub: String
    val switchTableDraftTitle: String
    val switchTableDraftMessage: String
    val switchTableDraftConfirm: String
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
    override val businessDayEndsAt = "Day ends at"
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
    override val searchMenuHint = "Search items"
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
    override val paymentReceived = "Confirm payment"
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
    override val deleteAccountButton = "Delete account & data"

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
    override val pendingSyncQueueTitle = "Pending sync queue"
    override val pendingSyncQueueEmpty = "All settled bills are backed up to the cloud."
    override val pendingSyncRetryAll = "Retry all"
    override val pendingSyncRetryItem = "Retry"
    override val pendingSyncAuthBanner = "Your session needs verification before pending bills can upload."
    override val pendingSyncSignInAgain = "Sign in again"
    override val syncStatusNeedsAttention = "Needs attention"
    override val syncStatusPendingRetry = "Pending retry"
    override val syncAttemptsLabel = "Attempts: %1\$d"
    override val syncQueueOpenDesc = "Open pending sync queue"
    override val verifySyncButton = "Verify cloud sync"
    override val syncVerifiedMsg = "All data verified and synced with cloud"
    override val settingsKds = "Kitchen Display"
    override val settingsKdsDesc = "Counter ↔ Kitchen tickets & stockouts"
    override val kdsEnableTitle = "Enable Kitchen Display"
    override val kdsEnableSubtitle = "Off by default for retail/Quick-Pay shops. Quick-Pay never sends kitchen tickets."
    override val kdsDeviceRoleTitle = "Device role"
    override val kdsRoleCounter = "Counter"
    override val kdsRoleKitchen = "Kitchen"
    override val kdsRoleSubtitle = "Counter takes orders & settles bills. Kitchen shows the prep queue only."
    override val kdsOwnerPinGuardTitle = "Owner PIN guardrail"
    override val kdsOwnerPinGuardSubtitle = "Require 4-digit PIN for Reports, Menu Master, Settings, and exiting Kitchen Mode."
    override val kdsOwnerPinNotSetHint = "Set a 4-digit passcode in Security first to activate the PIN guardrail."
    override val kdsChimeTitle = "New ticket chime"
    override val kdsChimeSubtitle = "Play a short alert sound when new tickets or updates arrive."
    override val kdsStockoutBannerTitle = "Out-of-stock warning banner"
    override val kdsStockoutBannerSubtitle = "Show a warning on Counter menus today when the kitchen marks an item out of stock."
    override val kdsStockoutMutateMenuTitle = "Auto-pause out-of-stock items"
    override val kdsStockoutMutateMenuSubtitle = "Off by default so marking an item out of stock in the kitchen doesn't hide it from your menu."
    override val kdsSendToKitchenCta = "Send to Kitchen"
    override val kdsOpenKitchenDesc = "Open Kitchen Queue"
    override val kdsActiveTab = "Active"
    override val kdsHistoryTab = "History"
    override val kdsEmptyActive = "No active tickets for this shift."
    override val kdsEmptyHistory = "No completed or cancelled tickets yet."
    override val kdsStatusNew = "New"
    override val kdsStatusPreparing = "Preparing"
    override val kdsStatusReady = "Ready"
    override val kdsStatusServed = "Served"
    override val kdsStatusCancelled = "Cancelled"
    override val kdsItemQueued = "Queued"
    override val kdsItemCooking = "Cooking"
    override val kdsItemDone = "Done"
    override val kdsItemOutOfStock = "Out of stock"
    override val kdsActionStartPrep = "Start prep"
    override val kdsActionMarkReady = "Ready"
    override val kdsActionMarkServed = "Served"
    override val kdsActionRecall = "Recall"
    override val kdsActionUndo = "Undo"
    override val kdsActionCancelTicket = "Cancel ticket"
    override val kdsActionAcknowledge = "Acknowledge"
    override val kdsActionSwitchToCounter = "Counter"
    override val kdsDeltaUpdatedBadge = "Updated"
    override val kdsNeedsAckBadge = "Needs ack"
    override val kdsReasonOutOfStock = "Out of stock"
    override val kdsReasonDuplicate = "Duplicate"
    override val kdsReasonCustomerChange = "Customer change"
    override val kdsCancelDialogTitle = "Cancel kitchen ticket"
    override val kdsCancelItemDialogTitle = "Cancel or mark out of stock"
    override val kdsChefCancelledTitle = "Chef cancelled item(s)"
    override val kdsChefCancelledMsg = "Acknowledge chef cancellations before settling this bill so totals stay accurate."
    override val kdsShiftStockoutBannerPrefix = "Out of stock today: %1\$s"
    override val kdsPinPromptTitle = "Owner PIN required"
    override val kdsPinPromptSubtitle = "Enter your 4-digit passcode to continue."
    override val kdsPinPromptConfirm = "Unlock"
    override val kdsPinWrongError = "Incorrect PIN. Try again."
    override val kdsTicketShortLabel = "Ticket %1\$s"
    override val kdsMuteChimeDesc = "Mute kitchen chime"
    override val kdsUnmuteChimeDesc = "Unmute kitchen chime"
    override val kdsMarkItemCancelDesc = "Cancel or mark item out of stock"
    override val kdsRemovedByKitchenTitle = "Removed from bill by kitchen"
    override val kdsOrderCancelledByKitchenMsg = "Order cancelled by kitchen"
    override val kdsPinRecoveryOwnerOnlyNote = "Owner 4-digit passcode required. Biometric unlock and Gmail reset are disabled on locked Kitchen handsets."
    override val kdsReinstallProtectionActiveTitle = "Cloud Reinstall Lock Active"
    override val kdsReinstallProtectionActiveSubtitle = "Kitchen phones keep their Kitchen-only lock even after uninstalling or reinstalling with the same Gmail."
    override val kdsReinstallProtectionNeedsPinSubtitle = "Set an Owner passcode in Security and enable Owner PIN guardrail to lock reinstalled phones to Kitchen."
    override val kdsItemAddOnNew = "+%1\$d new"
    override val kdsNotifNewOrderTitle = "New order %1\$s"
    override val kdsNotifAddOnTitle = "Add-on %1\$s"
    override val kdsNotifMultipleOrdersTitle = "%1\$d new kitchen updates"
    override val kdsNotifOrderBody = "%1\$s · %2\$s"
    override val kdsChimeOwnerOnlyNote = "Owner/Counter controls this sound for all kitchen devices."
    override val kdsSoundOwnerOnStatus = "Sound ON (Owner)"
    override val kdsSoundOwnerOffStatus = "Sound OFF (Owner)"
    override val kdsSoundOwnerOnlyHint = "Only the Owner/Counter view can turn kitchen sound on or off."
    override val kdsHapticsTitle = "Kitchen haptic feedback"
    override val kdsHapticsOnDesc = "Vibrate on ticket taps and incoming kitchen orders."
    override val kdsHapticsOffDesc = "Vibration feedback disabled on this device."
    override val kdsHapticsOnBadge = "Haptics ON"
    override val kdsHapticsOffBadge = "Haptics OFF"
    override val kdsNotifPermissionBanner = "Allow notifications so this kitchen phone alerts you for new orders."
    override val kdsNotifPermissionAllowBtn = "Allow"
    override val securityVerifyOfflineTitle = "Internet needed to verify shop lock"
    override val securityVerifyOfflineBody = "Connect to the internet once after signing in so KadaiOrder can verify whether this handset is Counter or Kitchen locked."
    override val retryVerificationButton = "Try verification again"
    override val backupStatsSummary = "%1\$d categories · %2\$d menu items · %3\$d tables · %4\$d orders"
    override val customRangeLabel = "Custom range"
    override val fromDateLabel = "From"
    override val toDateLabel = "To"
    override val vsPreviousPeriod = "vs prev"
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
    override val liveFloorTitle = "Live floor status"
    override val staleOrderBadge = "Open from %1\$s"
    override val staleOrdersBannerTitle = "%1\$d order(s) open past business day"
    override val staleOrderDetailWarning = "This order has remained open since %1\$s (past your business day cutoff). Settle or cancel it when done."
    override val settleActionLabel = "Settle"
    override val settingsTableManagementTitle = "Table Management"
    override val settingsTableManagementOnSub = "Dine-in tables, seat linking, and active kitchen queue are enabled."
    override val settingsTableManagementOffSub = "Quick counter mode: skip tables & go straight from items to payment."
    override val homeQuickModeBannerTitle = "Quick counter mode active"
    override val homeQuickModeBannerSub = "Table management is off. New orders go straight to payment."
    override val addButtonLabel = "Add"
    override val placeOrderCta = "Place Order"
    override val quickCheckoutBarSub = "Direct to payment"
    override val tableQueueBarSub = "Review before confirming"
    override val quickCheckoutLabel = "Quick Counter"
    override val editAmountButton = "Edit amount"
    override val finalBillAmountLabel = "Final bill amount (₹)"
    override val calculatedSubtotalLabel = "Calculated items total: %1\$s"
    override val resetAmountButton = "Reset"
    override val errBillAmountInvalid = "Enter a valid bill amount above ₹0 up to ₹999,999.99."
    override val adjustedBadgeLabel = "Adjusted"
    override val combosLabel = "Combos"
    override val enableCombosTitle = "Enable Combos"
    override val enableCombosOnSub = "Combos category & builder are enabled for ordering."
    override val enableCombosOffSub = "Turn on to bundle multiple items at a custom combo price."
    override val manageCombosTitle = "Manage Combos"
    override val manageCombosSub = "%1\$d active · %2\$d saved combos"
    override val manageCombosEmptyTitle = "No combos created yet"
    override val manageCombosEmptySub = "Tap + Create Combo to bundle dishes across categories at a special price."
    override val createComboCta = "Create Combo"
    override val editComboTitle = "Edit Combo"
    override val comboStepIndicator = "Step %1\$d of 2"
    override val comboStep1Title = "Select items across categories"
    override val comboStep2Title = "Set combo price & details"
    override val comboSelectedSummary = "%1\$d selected · Individual total %2\$s"
    override val comboIndividualTotalLabel = "Individual items total"
    override val comboSavingsBadge = "Save %1\$s"
    override val comboNameLabel = "Combo name"
    override val comboCustomPriceLabel = "Custom combo price (₹)"
    override val comboActiveLabel = "Available for new orders"
    override val saveComboCta = "Save combo"
    override val deleteComboCta = "Delete combo"
    override val deleteComboConfirm = "Delete this combo? Past orders and bills keep the combo name and items."
    override val comboItemUpdatedBadge = "Item updated"
    override val comboItemRemovedBadge = "Item removed"
    override val comboRemovedSnapshotHint = "Removed from main menu (tap × to drop)"
    override val errComboName = "Combo name must be 1 to 60 characters."
    override val errComboDuplicate = "A combo with this name already exists."
    override val errComboPrice = "Enter a valid combo price above ₹0 up to ₹99,999.99."
    override val errComboItemsRequired = "Select at least 1 menu item to include in this combo."
    override val comboLabelPrefix = "Combo: %1\$s"
    override val exportStoreBackup = "Export store backup"
    override val saveBackupFileButton = "Save backup file"
    override val shareBackupFileButton = "Share backup file"
    override val restoreBackupButton = "Restore from backup"
    override val backupSavedMsg = "Backup file saved."
    override val restorePreviewTitle = "Restore backup"
    override val restorePreviewMeta = "%1\$s · %2\$s"
    override val restorePreviewRowNewAndSkip = "+%1\$d new · %2\$d already exist"
    override val restorePreviewRowNewOnly = "+%1\$d new"
    override val restorePreviewInvalidSkipped = "%1\$d invalid or incomplete entries were skipped."
    override val restorePreviewNothingNew = "Everything in this backup is already in your store."
    override val restorePreviewSafeNote = "Only missing items and orders are added. Existing records and settings will not be overwritten."
    override val restoreConfirmButton = "Restore"
    override val restoringBackupLabel = "Restoring…"
    override val readingBackupLabel = "Reading backup…"
    override val restoreSuccessMsg = "Restored %1\$d record(s) from backup."
    override val salesFilterAll = "All"
    override val salesFilterCash = "Cash"
    override val salesFilterUpi = "UPI"
    override val salesShareSummaryButton = "Share summary"
    override val salesExportCsvButton = "Export CSV"
    override val salesExportCsvTitle = "Export sales CSV"
    override val salesSaveCsvButton = "Save CSV file"
    override val salesShareCsvButton = "Share CSV file"
    override val salesCsvSavedMsg = "Sales CSV saved."
    override val salesNoMatchingToExport = "No completed orders match the selected filters."
    override val salesSummaryTitle = "Sales Summary"
    override val salesSummaryDiscount = "Discounts"
    override val salesSummaryPaymentSplit = "Payment Breakdown"
    override val salesSummaryOrderTypeSplit = "Order Type Breakdown"
    override val salesSummaryTopItems = "Top Items"
    override val salesSummaryFilters = "Filters"
    override val errTooManyPinAttempts = "Too many wrong attempts. Wait %1\$d seconds and try again."
    override val addItemsEmptySearchMsg = "No matching items found."
    override val tabCancelled = "Cancelled"
    override val statusCancelled = "Cancelled"
    override val cancelledExcludedBanner = "Cancelled orders are excluded from sales totals."
    override val businessDayActiveLabel = "Business day: %1\$s"
    override val daytimeCutoffWarning = "Tip: Setting a daytime cutoff (6 AM–11:59 PM) shifts morning orders before that time into the previous business day."
    override val importMenuButton = "Import"
    override val importMenuTitle = "Import menu"
    override val importCopyPromptButton = "Copy AI prompt"
    override val importPromptCopiedMsg = "AI prompt copied. Send a menu photo with it to any AI app, then paste the flat list here."
    override val importPromptHint = "Have a menu photo? Copy the prompt, paste it with your photo into an AI chat, then paste the flat 'Item Name | Price' list or upload a file below."
    override val importPasteLabel = "Paste Item Name | Price, CSV, JSON, or lines (e.g. Chicken 65 | 180)"
    override val importPasteClipboardButton = "Paste"
    override val importLiveDetectedCount = "%1\$d items detected in pasted list"
    override val importUploadFileButton = "Upload file"
    override val importParsePreviewButton = "Preview items"
    override val importBackToInput = "Back to input"
    override val importSkipDuplicates = "Remove All Duplicates"
    override val importConfirmSingleButton = "Import 1 Item"
    override val importConfirmButton = "Import %1\$d Items"
    override val importReadyBadge = "Ready"
    override val importDuplicateBadge = "Duplicate (In Menu)"
    override val importDuplicateBatchBadge = "Duplicate (In List)"
    override val importSkippedBadge = "Skipped"
    override val importInvalidNameBadge = "Check Name"
    override val importInvalidPriceBadge = "Check Price"
    override val importInvalidBadge = "Check Name & Price"
    override val importRenameDuplicateAction = "Auto-Rename (%1\$s)"
    override val importSkipAction = "Skip"
    override val importIncludeAction = "Include"
    override val importSummaryCounts = "Total Detected: %1\$d • Ready: %2\$d • Duplicates: %3\$d • Needs Fix: %4\$d"
    override val importEmptyError = "No lines found. Paste 'Item Name | Price', CSV, or JSON."
    override val importSuccessMsg = "Imported %1\$d items"
    override val importInsertOneAction = "Insert"
    override val importSingleSuccessMsg = "Added \"%1\$s\" to menu"
    override val importFileReadError = "Could not read the selected file."
    override val bulkMoveButton = "Bulk move"
    override val bulkSelectCountLabel = "%1\$d selected"
    override val bulkSelectAll = "Select all"
    override val bulkClearSelection = "Clear"
    override val bulkMoveToCategoryTitle = "Move %1\$d items to category"
    override val bulkMoveSuccessMsg = "Moved %1\$d items"
    override val exportMenuButton = "Export"
    override val exportMenuTitle = "Export menu catalog"
    override val exportJsonFormat = "JSON (re-importable)"
    override val exportCsvFormat = "CSV (spreadsheet)"
    override val exportShareAction = "Share"
    override val exportSaveFileAction = "Save file"
    override val exportMenuSuccessMsg = "Menu catalog saved"
    override val editCategoryTitle = "Edit Category"
    override val assignedItemsHeader = "Assigned Items (%1\$d)"
    override val categoryItemCountLabel = "%1\$d items"
    override val categorySingleItemCountLabel = "1 item"
    override val addItemsPickerTitle = "Add items to category"
    override val searchItemsPlaceholder = "Search items..."
    override val noAssignedItemsMsg = "No items in this category yet. Tap + Add to assign items."
    override val noAssignableItemsMsg = "All menu items are already assigned to this category."
    override val unassignedCategoryLabel = "Uncategorized"
    override val removeFromCategoryDesc = "Remove %1\$s from category"
    override val categorySavedMsg = "Category updated"
    override val vegLabel = "Veg"
    override val nonVegLabel = "Non-Veg"
    override val dietaryTypeLabel = "Dietary type"
    override val settingsQuickPayNowTitle = "Quick Billing (Pay-Now)"
    override val settingsQuickPayNowOnSub = "Skip review & go straight from item selection to payment."
    override val settingsQuickPayNowOffSub = "Eat-Then-Pay: review & save order to Active Orders, collect payment later."
    override val settingsQuickPayNowAppliesNote = "Applies when Table Management is turned OFF."
    override val quickModePayNowPill = "Quick: Pay-Now"
    override val quickModePayLaterPill = "Quick: Eat-Then-Pay"
    override val eatThenPayQueueBarSub = "Review & save to Active Orders"
    override val eatThenPayReviewSub = "Eat-Then-Pay · Pay later"
    override val fixToMidnightNowButton = "Fix to 12:00 AM now"
    override val dateLagWarningMessage = "Today's calendar date appears shifted by 1 day because Business Day End Time is set to %1\$s (PM/daytime). Switch back to 12:00 AM or an early-morning hour (e.g. 2:00 AM) to record today under today's date."
    override val daytimeCutoffImmediateNote = "Business day end time updated to %1\$s and applied immediately."
    override val continueWithGoogleButton = "Verify with Google"
    override val enableDietaryBadgesTitle = "Veg / Non-Veg Badges"
    override val enableDietaryBadgesOnSub = "Dietary selectors and green/red marks are shown across menus and orders."
    override val enableDietaryBadgesOffSub = "Hidden for retail, supply, or non-restaurant shops. Saved tags are kept."
    override val adjustDiscountRupeesChip = "₹ Off"
    override val adjustDiscountPercentChip = "% Off"
    override val discountAmountLabel = "Discount (₹)"
    override val discountPercentLabel = "Discount (%)"
    override val discountSavedSummary = "Discount: %1\$s (%2\$s%%)"
    override val errDiscountExceedsSubtotal = "Discount cannot exceed item subtotal."
    override val errDiscountPercentInvalid = "Enter a percentage between 0 and 100."
    override val zeroBillUpiNotice = "₹0 final bill — no UPI payment needed. Confirm settlement or adjust amount."
    override val settingsMenuCatalogTitle = "Menu & Catalog"
    override val settingsTablesOrderFlowTitle = "Tables & Order Flow"
    override val settingsBillingBizDayTitle = "Billing & Business Day"
    override val settingsDataBackupSyncTitle = "Data, Backup & Sync"
    override val settingsAccountSecurityAppTitle = "Shop Profile, Security & App"
    override val settingsDefaultAdjustModeTitle = "Default Bill Adjustment"
    override val settingsDefaultAdjustModeSub = "Pre-select ₹ Off or % Off when adjusting a bill total."
    override val settingsSavedTablesHeader = "Dining Tables (%1\$d)"
    override val settingsTablesCollapsedHint = "Table setup is collapsed while Table Management is OFF."
    override val settingsQuickOrderFlowHeader = "Quick Order Flow"
    override val settingsLocalBackupNote = "Dietary tags and custom combos are also saved privately on this device."
    override val settingsTabProfile = "Profile"
    override val settingsTabSecurity = "Security"
    override val settingsTabLanguageApp = "App & Lang"
    override val itemsSoldCountLabel = "Items sold"
    override val quickSalesSummaryTitle = "Quick Billing Summary"
    override val directBillsLabel = "Direct & Counter Bills"
    override val avgItemsPerOrderLabel = "Items / Order"
    override val quickModeSalesSubtitle = "Table management OFF · %1\$s"
    override val menuHubItemsCategoriesTitle = "Items & Categories"
    override val menuHubPrefsDataTitle = "Catalog Preferences & Data"
    override val menuHubPrefsDataSub = "Combos, Veg/Non-Veg badges, import & export"
    override val catalogTogglesSectionHeader = "Catalog & Ordering"
    override val catalogDataSectionHeader = "Menu Import & Export"
    override val menuImportRowSub = "Paste AI list, CSV, or JSON to bulk-add items"
    override val menuExportRowSub = "Share or save %1\$d items as JSON or CSV"
    override val menuExportEmptySub = "Add at least one item to export"
    override val menuItemsEmptySearchMsg = "No matching items found"
    override val appUpdateCardTitle = "App Updates"
    override val appUpdateAvailableTitle = "Update available: v%1\$s"
    override val appUpdateAvailableSub = "New release ready to install · Keeps all store data"
    override val installUpdateButton = "Install Update"
    override val checkForUpdatesButton = "Check for Updates"
    override val checkingForUpdatesLabel = "Checking…"
    override val appUpToDateMsg = "You're up to date (%1\$s)"
    override val appUpdateDownloadingMsg = "Downloading update… %1\$d%%"
    override val appUpdateDownloadingUnknownMsg = "Downloading update…"
    override val appUpdatePermissionTitle = "Allow app installs"
    override val appUpdatePermissionMsg = "Allow KadaiOrder to install app updates in Android Settings, then return here to install."
    override val allowInstallPermissionButton = "Allow & Continue"
    override val updateSourceNotConfiguredMsg = "In-app updates are not configured for this build."
    override val appUpdateWhatsNewTitle = "What's new"
    override val appUpdateReadyInstallerMsg = "Update downloaded. Opening Android installer…"
    override val appUpdateBadgeLabel = "Update v%1\$s available"
    override val dismissLabel = "Dismiss"
    override val smartAlertsSectionTitle = "Business Hours & Smart Alerts"
    override val smartAlertsToggleTitle = "Smart Shift Alerts"
    override val smartAlertsToggleOnSub = "Opening, 2-hr pulse, open bills & day-end wrap"
    override val smartAlertsToggleOffSub = "Turn ON for shop-specific shift & unsettled order reminders"
    override val openingTimeLabel = "Opening Time"
    override val closingTimeLabel = "Closing Time"
    override val smartAlertsSavedMsg = "Business hours & smart alerts updated"
    override val notifPermissionNeededMsg = "Allow notifications in Android Settings to show lock-screen & shift alerts."
    override val allowNotificationsButton = "Allow Notifications"
    override val notifPreOpenTitle = "%1\$s opens at %2\$s"
    override val notifPreOpenBodyFull = "1 hour to open: %1\$d menu items & %2\$d combos ready. Check cash float & counter prep!"
    override val notifPreOpenBodyItems = "1 hour to open: %1\$d menu items ready. Check item stock, UPI QR & cash float!"
    override val notifPreOpenBodyFallback = "1 hour to open: Review menu availability, UPI QR & opening cash drawer."
    override val notifOpeningTitle = "%1\$s is open for service!"
    override val notifOpeningBody = "Shift hours %1\$s – %2\$s started. Tap to take your first order cleanly."
    override val notifShiftPulseTitle = "%1\$s · Shift Pulse"
    override val notifPulseStatsOrdersAndTokens = "Today: %1\$d orders · %2\$d open (%3\$s)."
    override val notifPulseStatsOrdersAndOpen = "Today: %1\$d orders · %2\$d open bills waiting settlement."
    override val notifPulseStatsOrdersOnly = "Today: %1\$d orders recorded so far, all bills settled."
    override val notifPulseStatsOpenOnly = "%1\$d active open bill still waiting at counter."
    override val notifPulseStatsZeroFallback = "Counter is synced and ready for the next rush."
    override val notifPulseTipCombos = "Tip: Suggest combos to lift average bill value."
    override val notifPulseTipQuickBill = "Tip: Keep top sellers stocked for fast counter billing."
    override val notifPulseTipSettleOpen = "Tip: Tap open Eat-Then-Pay cards when tables finish."
    override val notifPulseTipStockCheck = "Tip: Toggle out-of-stock dishes off so staff never mis-order."
    override val notifUnsettledGuardTitle = "%1\$d open bill(s) awaiting payment"
    override val notifUnsettledGuardBodyWithTokens = "%1\$s: %2\$d unpaid order(s) (%3\$s). Tap to review and settle before customers leave."
    override val notifUnsettledGuardBody = "%1\$s: %2\$d open Dine-In / Eat-Then-Pay order(s) still unpaid. Tap to settle."
    override val notifPreCloseTitle = "%1\$s closes in 30 mins (%2\$s)"
    override val notifPreCloseBodyOpenWithTokens = "Settle %1\$d open order(s) (%2\$s) before closing counter."
    override val notifPreCloseBodyOpen = "Reminder: %1\$d open order(s) still unpaid before closing."
    override val notifPreCloseBodyClear = "All bills clear across %1\$d orders today! Prep final counter tally."
    override val notifDayEndTitle = "%1\$s · Day-End Wrap-Up"
    override val notifDayEndBodyWithOrders = "Great shift (%1\$d orders)! Share today's WhatsApp sales summary & save a store backup."
    override val notifDayEndBodyFallback = "Closing time reached. Review today's Sales tab & save a quick store backup before heading out."
    override val updateNowButton = "Update Now"
    override val remindMeLaterButton = "Remind Me Later"
    override val updateGraceBannerSub = "Auto-installs in %1\$d day(s) · Tap to update"
    override val updateMandatoryTitle = "Update Ready to Install (v%1\$s)"
    override val updateReadyMandatoryBody = "This update has been waiting for 6+ days. Install v%1\$s now so your POS stays up to date."
    override val updateDownloadingMandatoryBody = "Downloading required update v%1\$s (%2\$s)..."
    override val updateDataSafeNote = "All your shop data, orders, tables, backups, and login session stay 100% safe."
    override val retryDownloadButton = "Retry Download"
    override val notifUpdateReminderTitle = "%1\$s update v%2\$s available"
    override val notifUpdateReminderBody = "%1\$d day(s) left before auto-install. Tap to update KadaiOrder without losing any shop data."
    override val unfinishedOrderTitle = "Unfinished draft order"
    override val unfinishedOrderSub = "%1\$s · %2\$d item(s) saved safely"
    override val resumeOrderButton = "Resume Order"
    override val discardDraftButton = "Discard"
    override val updateQueuedNotice = "Update ready — will prompt once this bill finishes"
    override val splitLabel = "Split"
    override val splitUpiAmountLabel = "UPI Amount (₹)"
    override val splitCashBadgeFormat = "Cash: %1\$s"
    override val splitEnterUpiHint = "Enter UPI amount above for QR"
    override val paidViaSplit = "Split Payment"
    override val homeWidgetsCardTitle = "Home Screen Widgets"
    override val homeWidgetsCardSub = "Pin quick shortcuts & live counters to your Android home screen"
    override val homeWidgetQuickBillTitle = "Quick Bill (2×1)"
    override val homeWidgetQuickBillSub = "One-tap New Order & Tables"
    override val homeWidgetSalesPulseTitle = "Today's Pulse (2×2)"
    override val homeWidgetSalesPulseSub = "Live sales, Cash/UPI & privacy toggle"
    override val homeWidgetActiveFloorTitle = "Active Floor (4×2)"
    override val homeWidgetActiveFloorSub = "Up to 3 open bills & pending sync dot"
    override val homeWidgetKitchenQueueTitle = "Kitchen Queue (4×2)"
    override val homeWidgetKitchenQueueSub = "Live NEW / PREP counts & oldest order timer"
    override val homeWidgetsKitchenLockedNote = "Sales & floor widgets are hidden while Kitchen Mode is active on this device."
    override val homeWidgetPinButton = "Pin"
    override val homeWidgetPinRequestedMsg = "Confirm the Android prompt to add %1\$s to your home screen."
    override val homeWidgetPinUnsupportedMsg = "You can drag KadaiOrder widgets onto your home screen from the Android Widgets tray."
    override val settingsThemeTitle = "Appearance"
    override val themeModeLight = "Light"
    override val themeModeDark = "Dark"
    override val themeModeSystem = "System"
    override val floorBillAndMinsShort = "%1\$s · %2\$dm"
    override val floorMultiBillsAndAmountShort = "%1\$d bills · %2\$s"
    override val directTableSelectedSub = "%1\$s · Tap Back to change seats"
    override val switchTableDraftTitle = "Switch to %1\$s?"
    override val switchTableDraftMessage = "You have an unfinished order draft (%1\$s). Discard it and start a new order for %2\$s?"
    override val switchTableDraftConfirm = "Start %1\$s"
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
    override val businessDayEndsAt = "நாள் முடிவு நேரம்"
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
    override val seatsLabel = "சீட்"
    override val addTable = "ஆட் டேபிள்"
    override val setupReviewTitle = "ஆர்டர் எடுக்க ரெடி"
    override val setupReviewWhy = "செட்டப்பை சரிபார்க்கவும். பிறகு செட்டிங்ஸில் மாற்றலாம்."
    override val categoriesCountLabel = "கேட்டகரி"
    override val itemsCountLabel = "மெனு ஐட்டம்ஸ்"
    override val tablesCountLabel = "டேபிள்"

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
    override val searchMenuHint = "ஐட்டம் தேடவும்"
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
    override val paymentReceived = "பேமெண்ட் கன்பார்ம்"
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
    override val categoriesTab = "வகை"
    override val itemsTab = "ஐட்டம்"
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
    override val deleteAccountButton = "அக்கவுண்ட் மற்றும் டேட்டா நீக்கு"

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
    override val pendingSyncQueueTitle = "சிங்க் ஆகாத பில்கள்"
    override val pendingSyncQueueEmpty = "எல்லா பில்களும் கிளவுட்டில் பாதுகாப்பாக சேமிக்கப்பட்டுள்ளன."
    override val pendingSyncRetryAll = "எல்லாம் முயற்சி செய்"
    override val pendingSyncRetryItem = "மீண்டும்"
    override val pendingSyncAuthBanner = "பில்களை பதிவேற்ற மீண்டும் சைன்-இன் செய்யவும்."
    override val pendingSyncSignInAgain = "மீண்டும் சைன்-இன்"
    override val syncStatusNeedsAttention = "கவனம் தேவை"
    override val syncStatusPendingRetry = "காத்திருக்கிறது"
    override val syncAttemptsLabel = "முயற்சிகள்: %1\$d"
    override val syncQueueOpenDesc = "சிங்க் பட்டியலைத் திற"
    override val verifySyncButton = "கிளவுட் சிங்க் சரிபார்"
    override val syncVerifiedMsg = "அனைத்து தரவும் கிளவுட்டில் சேமிக்கப்பட்டது"
    override val settingsKds = "கிச்சன் டிஸ்ப்ளே"
    override val settingsKdsDesc = "கவுண்டர் ↔ கிச்சன் டிக்கெட் மற்றும் ஸ்டாக்அவுட்"
    override val kdsEnableTitle = "கிச்சன் டிஸ்ப்ளே ஆன் செய்"
    override val kdsEnableSubtitle = "ரீடெய்ல்/Quick-Pay கடைகளுக்கு ஆஃப் இருக்கும். Quick-Pay டிக்கெட் அனுப்பாது."
    override val kdsDeviceRoleTitle = "இந்த போன் பங்கு"
    override val kdsRoleCounter = "கவுண்டர்"
    override val kdsRoleKitchen = "கிச்சன்"
    override val kdsRoleSubtitle = "கவுண்டர் ஆர்டர் & பில் எடுக்கும். கிச்சன் சமையல் வரிசை மட்டும் காட்டும்."
    override val kdsOwnerPinGuardTitle = "ஓனர் PIN பாதுகாப்பு"
    override val kdsOwnerPinGuardSubtitle = "சேல்ஸ், மெனு மாஸ்டர், செட்டிங்ஸ் மற்றும் கிச்சன் மோட் வெளியேற PIN கேட்கும்."
    override val kdsOwnerPinNotSetHint = "முதலில் Security பிரிவில் 4-இலக்க பாஸ்கோட் அமைக்கவும்."
    override val kdsChimeTitle = "புதிய டிக்கெட் சத்தம்"
    override val kdsChimeSubtitle = "புதிய ஆர்டர் அல்லது மாற்றம் வரும்போது சிறிய சத்தம் ஒலிக்கும்."
    override val kdsStockoutBannerTitle = "ஸ்டாக் இல்லை எச்சரிக்கை"
    override val kdsStockoutBannerSubtitle = "கிச்சனில் ஸ்டாக் இல்லை என குறித்த ஐட்டங்களை இன்று கவுண்டர் மெனுவில் எச்சரிக்கையாகக் காட்டும்."
    override val kdsStockoutMutateMenuTitle = "ஸ்டாக் இல்லாத ஐட்டத்தை மெனுவில் நிறுத்து"
    override val kdsStockoutMutateMenuSubtitle = "இயல்பாக ஆஃப் இருக்கும்; ரீடெய்ல் மெனு தானாக மாறாது."
    override val kdsSendToKitchenCta = "கிச்சனுக்கு அனுப்பு"
    override val kdsOpenKitchenDesc = "கிச்சன் வரிசையைத் திற"
    override val kdsActiveTab = "நடப்பு"
    override val kdsHistoryTab = "முடிந்தவை"
    override val kdsEmptyActive = "இந்த ஷிப்டில் நடப்பு டிக்கெட்கள் இல்லை."
    override val kdsEmptyHistory = "முடிந்த அல்லது ரத்தான டிக்கெட்கள் இல்லை."
    override val kdsStatusNew = "புதியது"
    override val kdsStatusPreparing = "தயாராகிறது"
    override val kdsStatusReady = "ரெடி"
    override val kdsStatusServed = "வழங்கப்பட்டது"
    override val kdsStatusCancelled = "ரத்து"
    override val kdsItemQueued = "வரிசையில்"
    override val kdsItemCooking = "சமைக்கிறது"
    override val kdsItemDone = "முடிந்தது"
    override val kdsItemOutOfStock = "ஸ்டாக் இல்லை"
    override val kdsActionStartPrep = "தொடங்கு"
    override val kdsActionMarkReady = "ரெடி"
    override val kdsActionMarkServed = "வழங்கு"
    override val kdsActionRecall = "திரும்ப எடு"
    override val kdsActionUndo = "மாற்று"
    override val kdsActionCancelTicket = "டிக்கெட் ரத்து"
    override val kdsActionAcknowledge = "உறுதி செய்"
    override val kdsActionSwitchToCounter = "கவுண்டர்"
    override val kdsDeltaUpdatedBadge = "மாற்றம்"
    override val kdsNeedsAckBadge = "கவனம்"
    override val kdsReasonOutOfStock = "ஸ்டாக் இல்லை"
    override val kdsReasonDuplicate = "இரட்டை ஆர்டர்"
    override val kdsReasonCustomerChange = "கஸ்டமர் மாற்றம்"
    override val kdsCancelDialogTitle = "கிச்சன் டிக்கெட் ரத்து"
    override val kdsCancelItemDialogTitle = "ஐட்டம் ரத்து / ஸ்டாக் இல்லை"
    override val kdsChefCancelledTitle = "ஷெஃப் ரத்து செய்த ஐட்டம்"
    override val kdsChefCancelledMsg = "பில் முடிக்கும் முன் ஷெஃப் ரத்து செய்ததை உறுதி செய்யவும்."
    override val kdsShiftStockoutBannerPrefix = "இன்று ஸ்டாக் இல்லை: %1\$s"
    override val kdsPinPromptTitle = "ஓனர் PIN தேவை"
    override val kdsPinPromptSubtitle = "தொடர 4-இலக்க பாஸ்கோட் உள்ளிடவும்."
    override val kdsPinPromptConfirm = "திற"
    override val kdsPinWrongError = "தவறான PIN. மீண்டும் முயற்சிக்கவும்."
    override val kdsTicketShortLabel = "டிக்கெட் %1\$s"
    override val kdsMuteChimeDesc = "சத்தத்தை நிறுத்து"
    override val kdsUnmuteChimeDesc = "சத்தத்தை ஆன் செய்"
    override val kdsMarkItemCancelDesc = "ஐட்டத்தை ரத்து செய் அல்லது ஸ்டாக் இல்லை என குறி"
    override val kdsRemovedByKitchenTitle = "கிச்சனில் பில்லில் இருந்து நீக்கப்பட்டது"
    override val kdsOrderCancelledByKitchenMsg = "கிச்சனில் ஆர்டர் ரத்து செய்யப்பட்டது"
    override val kdsPinRecoveryOwnerOnlyNote = "ஓனர் 4-இலக்க பாஸ்கோட் தேவை. கிச்சன் போனில் ஃபிங்கர்பிரிண்ட் மற்றும் Gmail ரீசெட் நிறுத்தப்பட்டுள்ளது."
    override val kdsReinstallProtectionActiveTitle = "ரீ-இன்ஸ்டால் பாதுகாப்பு ஆன்"
    override val kdsReinstallProtectionActiveSubtitle = "அதே Gmail-ல் ஆப்பை நீக்கி மீண்டும் இன்ஸ்டால் செய்தாலும் கிச்சன் போன்கள் கிச்சன் லாக்கிலேயே இருக்கும்."
    override val kdsReinstallProtectionNeedsPinSubtitle = "ரீ-இன்ஸ்டால் செய்யப்பட்ட போன்களை கிச்சனில் லாக் செய்ய Security-ல் பாஸ்கோட் மற்றும் ஓனர் PIN கார்ட் ஆன் செய்யவும்."
    override val kdsItemAddOnNew = "+%1\$d புதுசு"
    override val kdsNotifNewOrderTitle = "புதிய ஆர்டர் %1\$s"
    override val kdsNotifAddOnTitle = "கூடுதல் ஐட்டம் %1\$s"
    override val kdsNotifMultipleOrdersTitle = "%1\$d புதிய கிச்சன் அப்டேட்கள்"
    override val kdsNotifOrderBody = "%1\$s · %2\$s"
    override val kdsChimeOwnerOnlyNote = "எல்லா கிச்சன் போன்களுக்கும் இந்த சத்தத்தை ஓனர்/கவுண்டர் மட்டுமே மாற்ற முடியும்."
    override val kdsSoundOwnerOnStatus = "சத்தம் ON (ஓனர்)"
    override val kdsSoundOwnerOffStatus = "சத்தம் OFF (ஓனர்)"
    override val kdsSoundOwnerOnlyHint = "கிச்சன் சத்தத்தை ஓனர்/கவுண்டர் மட்டுமே ஆன் அல்லது ஆஃப் செய்ய முடியும்."
    override val kdsHapticsTitle = "கிச்சன் வைப்ரேஷன்"
    override val kdsHapticsOnDesc = "டிக்கெட் தட்டும்போதும் புதிய ஆர்டர் வரும்போதும் வைப்ரேட் ஆகும்."
    override val kdsHapticsOffDesc = "இந்த போனில் வைப்ரேஷன் நிறுத்தப்பட்டுள்ளது."
    override val kdsHapticsOnBadge = "வைப்ரேஷன் ON"
    override val kdsHapticsOffBadge = "வைப்ரேஷன் OFF"
    override val kdsNotifPermissionBanner = "புதிய ஆர்டர்கள் வரும்போது உடனே தெரிய நோட்டிஃபிகேஷன் அனுமதிக்கவும்."
    override val kdsNotifPermissionAllowBtn = "அனுமதி"
    override val securityVerifyOfflineTitle = "கடை பாதுகாப்பை சரிபார்க்க இன்டர்நெட் தேவை"
    override val securityVerifyOfflineBody = "இந்த போன் கவுண்டரா அல்லது கிச்சன் லாக்கா என்பதை சரிபார்க்க சைன்-இன் செய்த பின் ஒருமுறை இன்டர்நெட்டுடன் இணைக்கவும்."
    override val retryVerificationButton = "மீண்டும் சரிபார்"
    override val backupStatsSummary = "%1\$d கேட்டகரி · %2\$d ஐட்டம் · %3\$d டேபிள் · %4\$d ஆர்டர்"
    override val customRangeLabel = "தேதி வரம்பு"
    override val fromDateLabel = "முதல்"
    override val toDateLabel = "வரை"
    override val vsPreviousPeriod = "முன் ஒப்பீடு"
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
    override val upiConfiguredStatus = "யுபிஐ தயார்"
    override val upiNotConfiguredStatus = "யுபிஐ ஐடி அல்லது க்யூஆர் சேர்க்கவும்"
    override val liveFloorTitle = "லைவ் டேபிள் நிலை"
    override val staleOrderBadge = "%1\$s முதல் ஓபன்"
    override val staleOrdersBannerTitle = "பிசினஸ் டே முடிந்த %1\$d ஆர்டர் ஓபன்"
    override val staleOrderDetailWarning = "இந்த ஆர்டர் %1\$s முதல் (பிசினஸ் டே நேரம் முடிந்தும்) ஓபனில் உள்ளது. முடிந்ததும் செட்டில் அல்லது கேன்சல் செய்யவும்."
    override val settleActionLabel = "செட்டில்"
    override val settingsTableManagementTitle = "டேபிள் மேனேஜ்மென்ட்"
    override val settingsTableManagementOnSub = "டைன்-இன் டேபிள், சீட் லிங்க் மற்றும் ஆக்டிவ் ஆர்டர் வரிசை இயக்கத்தில் உள்ளது."
    override val settingsTableManagementOffSub = "விரைவு கவுண்டர் முறை: டேபிள் இல்லாமல் நேரடியாக பேமெண்ட் செல்லும்."
    override val homeQuickModeBannerTitle = "விரைவு கவுண்டர் முறை"
    override val homeQuickModeBannerSub = "டேபிள் மேனேஜ்மென்ட் ஆஃப் உள்ளது. புதிய ஆர்டர்கள் நேரடியாக பேமெண்ட் செல்லும்."
    override val addButtonLabel = "ஆட்"
    override val placeOrderCta = "ஆர்டர் செய்"
    override val quickCheckoutBarSub = "நேரடி பேமெண்ட்"
    override val tableQueueBarSub = "உறுதிசெய்ய ரிவ்யூ"
    override val quickCheckoutLabel = "விரைவு கவுண்டர்"
    override val editAmountButton = "தொகை மாற்று"
    override val finalBillAmountLabel = "இறுதி பில் தொகை (₹)"
    override val calculatedSubtotalLabel = "ஐட்டம்ஸ் மொத்தம்: %1\$s"
    override val resetAmountButton = "ரீசெட்"
    override val errBillAmountInvalid = "₹0 மேல் ₹999,999.99 வரை சரியான பில் தொகை உள்ளிடவும்."
    override val adjustedBadgeLabel = "மாற்றப்பட்டது"
    override val combosLabel = "காம்போஸ்"
    override val enableCombosTitle = "காம்போஸ் ஆன் செய்யவும்"
    override val enableCombosOnSub = "ஆர்டரில் காம்போஸ் கேட்டகரி மற்றும் பில்டர் ஆன் உள்ளது."
    override val enableCombosOffSub = "பல ஐட்டங்களை சிறப்பு காம்போ விலையில் விற்க ஆன் செய்யவும்."
    override val manageCombosTitle = "காம்போஸ் மேனேஜ்"
    override val manageCombosSub = "%1\$d ஆக்டிவ் · %2\$d சேவ் காம்போஸ்"
    override val manageCombosEmptyTitle = "இன்னும் காம்போஸ் உருவாக்கவில்லை"
    override val manageCombosEmptySub = "பல கேட்டகரி டிஷ்களை சிறப்பு விலையில் இணைக்க + Create Combo தட்டவும்."
    override val createComboCta = "காம்போ உருவாக்கு"
    override val editComboTitle = "காம்போ எடிட்"
    override val comboStepIndicator = "ஸ்டெப் %1\$d / 2"
    override val comboStep1Title = "பல கேட்டகரியில் ஐட்டம் தேர்வு"
    override val comboStep2Title = "காம்போ விலை மற்றும் பெயர்"
    override val comboSelectedSummary = "%1\$d தேர்வு · தனித்தனி மொத்தம் %2\$s"
    override val comboIndividualTotalLabel = "தனித்தனி ஐட்டங்கள் மொத்தம்"
    override val comboSavingsBadge = "%1\$s சேமிப்பு"
    override val comboNameLabel = "காம்போ பெயர்"
    override val comboCustomPriceLabel = "சிறப்பு காம்போ விலை (₹)"
    override val comboActiveLabel = "புதிய ஆர்டர்களுக்கு கிடைக்கும்"
    override val saveComboCta = "காம்போ சேவ்"
    override val deleteComboCta = "காம்போ டெலீட்"
    override val deleteComboConfirm = "இந்த காம்போவை நீக்கவா? பழைய ஆர்டர் மற்றும் பில்களில் விவரம் இருக்கும்."
    override val comboItemUpdatedBadge = "ஐட்டம் மாறியுள்ளது"
    override val comboItemRemovedBadge = "ஐட்டம் நீக்கப்பட்டது"
    override val comboRemovedSnapshotHint = "மெயின் மெனுவிலிருந்து நீக்கப்பட்டது (நீக்க × தட்டவும்)"
    override val errComboName = "காம்போ பெயர் 1 முதல் 60 எழுத்துகள் இருக்க வேண்டும்."
    override val errComboDuplicate = "இந்த பெயரில் ஏற்கனவே காம்போ உள்ளது."
    override val errComboPrice = "₹0 மேல் ₹99,999.99 வரை சரியான காம்போ விலை உள்ளிடவும்."
    override val errComboItemsRequired = "காம்போவில் சேர்க்க குறைந்தது 1 ஐட்டம் தேர்வு செய்யவும்."
    override val comboLabelPrefix = "காம்போ: %1\$s"
    override val exportStoreBackup = "ஸ்டோர் பேக்கப் ஏற்று"
    override val saveBackupFileButton = "பேக்கப் ஃபைல் சேமி"
    override val shareBackupFileButton = "பேக்கப் ஃபைல் பகிர்"
    override val restoreBackupButton = "பேக்கப்பிலிருந்து மீட்டெடு"
    override val backupSavedMsg = "பேக்கப் ஃபைல் சேமிக்கப்பட்டது."
    override val restorePreviewTitle = "பேக்கப் மீட்டெடு"
    override val restorePreviewMeta = "%1\$s · %2\$s"
    override val restorePreviewRowNewAndSkip = "+%1\$d புதியது · %2\$d ஏற்கனவே உள்ளது"
    override val restorePreviewRowNewOnly = "+%1\$d புதியது"
    override val restorePreviewInvalidSkipped = "%1\$d தவறான அல்லது முழுமையற்ற பதிவுகள் தவிர்க்கப்பட்டன."
    override val restorePreviewNothingNew = "இந்த பேக்கப்பில் உள்ள அனைத்தும் ஏற்கனவே உங்கள் கடையில் உள்ளன."
    override val restorePreviewSafeNote = "இல்லாத ஐட்டங்கள் மற்றும் ஆர்டர்கள் மட்டுமே சேர்க்கப்படும். ஏற்கனவே உள்ளவை மாறாது."
    override val restoreConfirmButton = "மீட்டெடு"
    override val restoringBackupLabel = "மீட்டெடுக்கிறது…"
    override val readingBackupLabel = "பேக்கப் படிக்கிறது…"
    override val restoreSuccessMsg = "பேக்கப்பிலிருந்து %1\$d பதிவுகள் மீட்டெடுக்கப்பட்டன."
    override val salesFilterAll = "அனைத்தும்"
    override val salesFilterCash = "Cash"
    override val salesFilterUpi = "UPI"
    override val salesShareSummaryButton = "சுருக்கம் பகிர்"
    override val salesExportCsvButton = "CSV ஏற்று"
    override val salesExportCsvTitle = "சேல்ஸ் CSV ஏற்று"
    override val salesSaveCsvButton = "CSV சேமி"
    override val salesShareCsvButton = "CSV பகிர்"
    override val salesCsvSavedMsg = "சேல்ஸ் CSV சேமிக்கப்பட்டது."
    override val salesNoMatchingToExport = "தேர்ந்தெடுத்த ஃபில்டரில் முடிந்த ஆர்டர்கள் இல்லை."
    override val salesSummaryTitle = "விற்பனை சுருக்கம்"
    override val salesSummaryDiscount = "தள்ளுபடி"
    override val salesSummaryPaymentSplit = "பேமெண்ட் விவரம்"
    override val salesSummaryOrderTypeSplit = "ஆர்டர் வகை விவரம்"
    override val salesSummaryTopItems = "அதிகம் விற்றவை"
    override val salesSummaryFilters = "ஃபில்டர்கள்"
    override val errTooManyPinAttempts = "பல தவறான முயற்சிகள். %1\$d வினாடிகள் கழித்து முயற்சிக்கவும்."
    override val addItemsEmptySearchMsg = "பொருந்தும் ஐட்டங்கள் இல்லை."
    override val tabCancelled = "கேன்சல்"
    override val statusCancelled = "கேன்சல் ஆனது"
    override val cancelledExcludedBanner = "கேன்சல் ஆன ஆர்டர்கள் சேல்ஸ் கணக்கில் சேராது."
    override val businessDayActiveLabel = "பிசினஸ் நாள்: %1\$s"
    override val daytimeCutoffWarning = "குறிப்பு: காலை 6–இரவு 11:59 நேரம் வைத்தால், அதற்கு முன் வரும் காலை ஆர்டர்கள் முந்தைய நாளில் சேரும்."
    override val importMenuButton = "இம்போர்ட்"
    override val importMenuTitle = "மெனு இம்போர்ட்"
    override val importCopyPromptButton = "AI பிராம்ப்ட் காப்பி"
    override val importPromptCopiedMsg = "AI பிராம்ப்ட் காப்பி ஆனது. மெனு போட்டோவுடன் AI ஆப்பில் அனுப்பி, வரும் பட்டியலை இங்கே பேஸ்ட் செய்யவும்."
    override val importPromptHint = "மெனு போட்டோ உள்ளதா? பிராம்ப்டை காப்பி செய்து AI-யில் போட்டோவுடன் அனுப்பி, கிடைக்கும் 'பெயர் | விலை' பட்டியலை கீழே பேஸ்ட் அல்லது அப்லோட் செய்யவும்."
    override val importPasteLabel = "'பெயர் | விலை', CSV, JSON அல்லது வரிகள் பேஸ்ட் செய்யவும் (எ.கா. Chicken 65 | 180)"
    override val importPasteClipboardButton = "பேஸ்ட்"
    override val importLiveDetectedCount = "பட்டியலில் %1\$d ஐட்டங்கள் கண்டறியப்பட்டன"
    override val importUploadFileButton = "ஃபைல் அப்லோட்"
    override val importParsePreviewButton = "பிரிவியூ பார்"
    override val importBackToInput = "பின்னால் செல்"
    override val importSkipDuplicates = "அனைத்து டூப்ளிகேட்டும் நீக்கு"
    override val importConfirmSingleButton = "1 ஐட்டம் சேர்"
    override val importConfirmButton = "%1\$d ஐட்டங்கள் சேர்"
    override val importReadyBadge = "தயார்"
    override val importDuplicateBadge = "டூப்ளிகேட் (மெனுவில்)"
    override val importDuplicateBatchBadge = "டூப்ளிகேட் (பட்டியலில்)"
    override val importSkippedBadge = "தவிர்க்கப்பட்டது"
    override val importInvalidNameBadge = "பெயர் சரிபார்"
    override val importInvalidPriceBadge = "விலை சரிபார்"
    override val importInvalidBadge = "பெயர் & விலை சரிபார்"
    override val importRenameDuplicateAction = "பெயர் மாற்று (%1\$s)"
    override val importSkipAction = "தவிர்"
    override val importIncludeAction = "சேர்"
    override val importSummaryCounts = "கண்டறிந்தது: %1\$d • தயார்: %2\$d • டூப்ளிகேட்: %3\$d • திருத்தம்: %4\$d"
    override val importEmptyError = "வரிகள் இல்லை. 'பெயர் | விலை', CSV அல்லது JSON இடவும்."
    override val importSuccessMsg = "%1\$d ஐட்டங்கள் சேர்க்கப்பட்டன"
    override val importInsertOneAction = "சேர்"
    override val importSingleSuccessMsg = "\"%1\$s\" மெனுவில் சேர்க்கப்பட்டது"
    override val importFileReadError = "தேர்ந்தெடுத்த ஃபைலை படிக்க முடியவில்லை."
    override val bulkMoveButton = "மொத்தமாக மாற்று"
    override val bulkSelectCountLabel = "%1\$d தேர்வு"
    override val bulkSelectAll = "அனைத்தும்"
    override val bulkClearSelection = "நீக்கு"
    override val bulkMoveToCategoryTitle = "%1\$d ஐட்டங்களை எந்த பிரிவுக்கு மாற்ற?"
    override val bulkMoveSuccessMsg = "%1\$d ஐட்டங்கள் மாற்றப்பட்டன"
    override val exportMenuButton = "எக்ஸ்போர்ட்"
    override val exportMenuTitle = "மெனு பட்டியல் எக்ஸ்போர்ட்"
    override val exportJsonFormat = "JSON (மீண்டும் சேர்க்க)"
    override val exportCsvFormat = "CSV (ஷீட்)"
    override val exportShareAction = "பகிர்"
    override val exportSaveFileAction = "ஃபைல் சேமி"
    override val exportMenuSuccessMsg = "மெனு பட்டியல் சேமிக்கப்பட்டது"
    override val editCategoryTitle = "கேட்டகரி எடிட்"
    override val assignedItemsHeader = "இணைந்த ஐட்டங்கள் (%1\$d)"
    override val categoryItemCountLabel = "%1\$d ஐட்டங்கள்"
    override val categorySingleItemCountLabel = "1 ஐட்டம்"
    override val addItemsPickerTitle = "கேட்டகரியில் ஐட்டம் சேர்"
    override val searchItemsPlaceholder = "ஐட்டங்களைத் தேடு..."
    override val noAssignedItemsMsg = "இந்த கேட்டகரியில் ஐட்டங்கள் இல்லை. + ஆட் தட்டி சேர்க்கவும்."
    override val noAssignableItemsMsg = "அனைத்து மெனு ஐட்டங்களும் ஏற்கனவே இந்த கேட்டகரியில் உள்ளன."
    override val unassignedCategoryLabel = "கேட்டகரி இல்லாதவை"
    override val removeFromCategoryDesc = "%1\$s ஐ கேட்டகரியில் இருந்து நீக்கு"
    override val categorySavedMsg = "கேட்டகரி அப்டேட் ஆனது"
    override val vegLabel = "வெஜ்"
    override val nonVegLabel = "நான்-வெஜ்"
    override val dietaryTypeLabel = "உணவு வகை"
    override val settingsQuickPayNowTitle = "குவிக் பில்லிங் (Pay-Now)"
    override val settingsQuickPayNowOnSub = "ரிவ்யூ தவிர்த்து ஐட்டம் தேர்விலிருந்து நேரடியாக பேமெண்ட் செல்லும்."
    override val settingsQuickPayNowOffSub = "சாப்பிட்டு பின் பேமெண்ட்: ஆர்டரை சேவ் செய்து பின்னர் பில் வசூலிக்கலாம்."
    override val settingsQuickPayNowAppliesNote = "டேபிள் மேனேஜ்மென்ட் ஆஃப் ஆகும்போது பொருந்தும்."
    override val quickModePayNowPill = "குவிக்: Pay-Now"
    override val quickModePayLaterPill = "குவிக்: Eat-Then-Pay"
    override val eatThenPayQueueBarSub = "ரிவ்யூ செய்து ஆக்டிவ் ஆர்டரில் சேமி"
    override val eatThenPayReviewSub = "பின்னர் பேமெண்ட் · ஆக்டிவ் ஆர்டர்"
    override val fixToMidnightNowButton = "இப்போதே 12:00 AM என மாற்று"
    override val dateLagWarningMessage = "பிசினஸ் நாள் முடியும் நேரம் %1\$s (பகல்/இரவு) என உள்ளதால் இன்றைய தேதி 1 நாள் பின்னால் தெரிகிறது. இன்றைய தேதியில் பதிவு செய்ய 12:00 AM அல்லது அதிகாலை நேரத்திற்கு (எ.கா. 2:00 AM) மாற்றவும்."
    override val daytimeCutoffImmediateNote = "பிசினஸ் நாள் முடியும் நேரம் %1\$s என உடனடியாக மாற்றப்பட்டது."
    override val continueWithGoogleButton = "கூகுள் மூலம் உறுதிப்படுத்து"
    override val enableDietaryBadgesTitle = "வெஜ் / நான்-வெஜ் பேட்ஜ்"
    override val enableDietaryBadgesOnSub = "மெனு மற்றும் ஆர்டர்களில் வெஜ் / நான்-வெஜ் அடையாளம் காட்டப்படும்."
    override val enableDietaryBadgesOffSub = "மற்ற கடைகளுக்கு மறைக்கப்பட்டுள்ளது. பழைய தகவல்கள் அழியாது."
    override val adjustDiscountRupeesChip = "₹ தள்ளுபடி"
    override val adjustDiscountPercentChip = "% தள்ளுபடி"
    override val discountAmountLabel = "தள்ளுபடி (₹)"
    override val discountPercentLabel = "தள்ளுபடி (%)"
    override val discountSavedSummary = "தள்ளுபடி: %1\$s (%2\$s%%)"
    override val errDiscountExceedsSubtotal = "தள்ளுபடி மொத்த தொகையை விட அதிகமாக இருக்கக்கூடாது."
    override val errDiscountPercentInvalid = "0 முதல் 100 வரை சதவீதம் உள்ளிடவும்."
    override val zeroBillUpiNotice = "₹0 பில் — யுபிஐ தேவையில்லை. கன்பார்ம் செய்யவும் அல்லது தொகையை மாற்றவும்."
    override val settingsMenuCatalogTitle = "மெனு & கேட்டலாக்"
    override val settingsTablesOrderFlowTitle = "டேபிள் & ஆர்டர் முறை"
    override val settingsBillingBizDayTitle = "பில்லிங் & பிசினஸ் டே"
    override val settingsDataBackupSyncTitle = "டேட்டா, பேக்கப் & சிங்க்"
    override val settingsAccountSecurityAppTitle = "கடை விவரம், பாதுகாப்பு & ஆப்"
    override val settingsDefaultAdjustModeTitle = "இயல்பு பில் தள்ளுபடி முறை"
    override val settingsDefaultAdjustModeSub = "பில் மாற்றும்போது ₹ அல்லது % முதலில் தேர்வு ஆகும்."
    override val settingsSavedTablesHeader = "டைனிங் டேபிள் (%1\$d)"
    override val settingsTablesCollapsedHint = "டேபிள் மேனேஜ்மென்ட் ஆஃப் ஆகும்போது டேபிள் பட்டியல் சுருக்கப்படும்."
    override val settingsQuickOrderFlowHeader = "குவிக் ஆர்டர் முறை"
    override val settingsLocalBackupNote = "உணவு வகை & காம்போ விவரங்கள் போனிலும் பாதுகாக்கப்படும்."
    override val settingsTabProfile = "கடை விவரம்"
    override val settingsTabSecurity = "பாதுகாப்பு"
    override val settingsTabLanguageApp = "ஆப் & மொழி"
    override val itemsSoldCountLabel = "விற்ற ஐட்டம்ஸ்"
    override val quickSalesSummaryTitle = "குவிக் பில்லிங் சுருக்கம்"
    override val directBillsLabel = "நேரடி & கவுண்டர் பில்"
    override val avgItemsPerOrderLabel = "ஐட்டம் / பில்"
    override val quickModeSalesSubtitle = "டேபிள் மேனேஜ்மென்ட் ஆஃப் · %1\$s"
    override val menuHubItemsCategoriesTitle = "ஐட்டம்ஸ் & கேட்டகரி"
    override val menuHubPrefsDataTitle = "கேட்டலாக் விருப்பம் & டேட்டா"
    override val menuHubPrefsDataSub = "காம்போ, வெஜ் பேட்ஜ், இம்போர்ட் & எக்ஸ்போர்ட்"
    override val catalogTogglesSectionHeader = "கேட்டலாக் & ஆர்டர்"
    override val catalogDataSectionHeader = "மெனு இம்போர்ட் & எக்ஸ்போர்ட்"
    override val menuImportRowSub = "லிஸ்ட், CSV அல்லது JSON மூலம் ஐட்டம்ஸ் சேர்க்கவும்"
    override val menuExportRowSub = "%1\$d ஐட்டம்ஸை JSON அல்லது CSV ஆக சேமி / பகிர்"
    override val menuExportEmptySub = "எக்ஸ்போர்ட் செய்ய குறைந்தது 1 ஐட்டம் சேர்க்கவும்"
    override val menuItemsEmptySearchMsg = "பொருந்தும் ஐட்டம் இல்லை"
    override val appUpdateCardTitle = "ஆப் அப்டேட்ஸ்"
    override val appUpdateAvailableTitle = "புதிய அப்டேட்: v%1\$s"
    override val appUpdateAvailableSub = "இன்ஸ்டால் செய்ய தயார் · பழைய டேட்டா பாதுகாக்கப்படும்"
    override val installUpdateButton = "அப்டேட் இன்ஸ்டால்"
    override val checkForUpdatesButton = "அப்டேட் செக் செய்"
    override val checkingForUpdatesLabel = "சரிபார்க்கிறது…"
    override val appUpToDateMsg = "சமீபத்திய வெர்ஷன் உள்ளது (%1\$s)"
    override val appUpdateDownloadingMsg = "டவுன்லோட் ஆகிறது… %1\$d%%"
    override val appUpdateDownloadingUnknownMsg = "டவுன்லோட் ஆகிறது…"
    override val appUpdatePermissionTitle = "ஆப் இன்ஸ்டால் அனுமதி"
    override val appUpdatePermissionMsg = "ஆண்ட்ராய்டு செட்டிங்ஸில் KadaiOrder-க்கு ஆப் அப்டேட் இன்ஸ்டால் அனுமதி அளித்து திரும்பவும்."
    override val allowInstallPermissionButton = "அனுமதி & தொடர்"
    override val updateSourceNotConfiguredMsg = "இந்த பில்டில் ஆப் அப்டேட் அமைக்கப்படவில்லை."
    override val appUpdateWhatsNewTitle = "புதிய மாற்றங்கள்"
    override val appUpdateReadyInstallerMsg = "அப்டேட் டவுன்லோட் ஆனது. இன்ஸ்டாலர் திறக்கிறது…"
    override val appUpdateBadgeLabel = "அப்டேட் v%1\$s உள்ளது"
    override val dismissLabel = "மறை"
    override val smartAlertsSectionTitle = "கடை நேரம் & ஸ்மார்ட் அலர்ட்ஸ்"
    override val smartAlertsToggleTitle = "ஸ்மார்ட் ஷிப்ட் அலர்ட்ஸ்"
    override val smartAlertsToggleOnSub = "திறப்பு, 2-மணி, திறந்த பில் & முடிவு"
    override val smartAlertsToggleOffSub = "கடைக்கான ஷிப்ட் & பில் நினைவூட்டல்களுக்கு ஆன் செய்யவும்"
    override val openingTimeLabel = "திறக்கும் நேரம்"
    override val closingTimeLabel = "மூடும் நேரம்"
    override val smartAlertsSavedMsg = "கடை நேரம் & அலர்ட்ஸ் சேமிக்கப்பட்டது"
    override val notifPermissionNeededMsg = "லாக்-ஸ்கிரீன் அலர்ட்ஸ் பெற நோட்டிபிகேஷன் அனுமதி அளிக்கவும்."
    override val allowNotificationsButton = "அனுமதி அளி"
    override val notifPreOpenTitle = "%1\$s %2\$s மணிக்கு திறக்கிறது"
    override val notifPreOpenBodyFull = "திறக்க 1 மணி நேரம் உள்ளது: %1\$d ஐட்டம்ஸ் & %2\$d காம்போஸ் தயார். கேஷ் & கவுண்டர் சரிபார்க்கவும்!"
    override val notifPreOpenBodyItems = "திறக்க 1 மணி நேரம் உள்ளது: %1\$d மெனு ஐட்டம்ஸ் தயார். ஸ்டாக் & கேஷ் சரிபார்க்கவும்!"
    override val notifPreOpenBodyFallback = "திறக்க 1 மணி நேரம் உள்ளது: மெனு, யுபிஐ QR & கேஷ் பாக்ஸ் சரிபார்க்கவும்."
    override val notifOpeningTitle = "%1\$s சேவைக்கு தயார்!"
    override val notifOpeningBody = "இன்றைய ஷிப்ட் (%1\$s – %2\$s) தொடங்கியது. முதல் ஆர்டரை எடுக்க தட்டவும்."
    override val notifShiftPulseTitle = "%1\$s · ஷிப்ட் நிலவரம்"
    override val notifPulseStatsOrdersAndTokens = "இன்று: %1\$d ஆர்டர் · %2\$d பில் நிலுவை (%3\$s)."
    override val notifPulseStatsOrdersAndOpen = "இன்று: %1\$d ஆர்டர் · %2\$d பில் இன்னும் செட்டில் ஆகவில்லை."
    override val notifPulseStatsOrdersOnly = "இன்று: இதுவரை %1\$d ஆர்டர், அனைத்து பில்லும் முடிந்தது."
    override val notifPulseStatsOpenOnly = "கவுண்டரில் %1\$d ஆக்டிவ் பில் இன்னும் நிலுவையில் உள்ளது."
    override val notifPulseStatsZeroFallback = "கவுண்டர் தயாராக உள்ளது. அடுத்த ஆர்டருக்கு ரெடி!"
    override val notifPulseTipCombos = "டிப்: ஆவரேஜ் பில் உயர காம்போக்களை பரிந்துரையுங்கள்."
    override val notifPulseTipQuickBill = "டிப்: வேகமான பில்லிங்கிற்கு முக்கிய ஐட்டம்ஸ் தயாராக வைக்கவும்."
    override val notifPulseTipSettleOpen = "டிப்: டேபிள் முடிந்தவுடன் திறந்த பில்களை செட்டில் செய்யவும்."
    override val notifPulseTipStockCheck = "டிப்: தீர்ந்த ஐட்டங்களை ஆஃப் செய்தால் தவறான ஆர்டர் தவிர்க்கலாம்."
    override val notifUnsettledGuardTitle = "%1\$d திறந்த பில் பேமெண்ட் நிலுவையில்"
    override val notifUnsettledGuardBodyWithTokens = "%1\$s: %2\$d பில் (%3\$s) பேமெண்ட் பாக்கி. கஸ்டமர் செல்லும் முன் செட்டில் செய்யவும்."
    override val notifUnsettledGuardBody = "%1\$s: %2\$d டைன்-இன் / பில் இன்னும் செட்டில் ஆகவில்லை. பார்க்க தட்டவும்."
    override val notifPreCloseTitle = "%1\$s மூட 30 நிமிடம் (%2\$s)"
    override val notifPreCloseBodyOpenWithTokens = "கடை மூடும் முன் %1\$d திறந்த பில் (%2\$s) செட்டில் செய்யவும்."
    override val notifPreCloseBodyOpen = "நினைவூட்டல்: கடை மூடும் முன் %1\$d பில் இன்னும் பாக்கி."
    override val notifPreCloseBodyClear = "இன்றைய %1\$d ஆர்டரின் அனைத்து பில்லும் முடிந்தது! இறுதி கணக்கு தயார் செய்யவும்."
    override val notifDayEndTitle = "%1\$s · நாள் முடிவு"
    override val notifDayEndBodyWithOrders = "சிறப்பான நாள் (%1\$d ஆர்டர்)! இன்றைய வாட்ஸ்அப் சேல்ஸ் சுருக்கம் பகிர்ந்து பேக்கப் சேமிக்கவும்."
    override val notifDayEndBodyFallback = "மூடும் நேரம் வந்தது. சேல்ஸ் டேப் பார்த்து ஸ்டோர் பேக்கப் சேமிக்கவும்."
    override val updateNowButton = "இப்போது அப்டேட்"
    override val remindMeLaterButton = "பிறகு நினைவூட்டு"
    override val updateGraceBannerSub = "%1\$d நாளில் ஆட்டோ-இன்ஸ்டால் · அப்டேட் செய்ய தட்டவும்"
    override val updateMandatoryTitle = "அப்டேட் இன்ஸ்டால் தயார் (v%1\$s)"
    override val updateReadyMandatoryBody = "இந்த அப்டேட் 6+ நாட்களாக உள்ளது. உங்கள் பிஓஎஸ் சிறப்பாக இயங்க v%1\$s இப்போது இன்ஸ்டால் செய்யவும்."
    override val updateDownloadingMandatoryBody = "அவசியமான அப்டேட் v%1\$s பதிவிறக்குகிறது (%2\$s)..."
    override val updateDataSafeNote = "உங்கள் கடை டேட்டா, ஆர்டர், பேக்கப் மற்றும் லாகின் 100% பாதுகாப்பாக இருக்கும்."
    override val retryDownloadButton = "மீண்டும் பதிவிறக்கு"
    override val notifUpdateReminderTitle = "%1\$s புதிய அப்டேட் v%2\$s தயார்"
    override val notifUpdateReminderBody = "ஆட்டோ-இன்ஸ்டாலுக்கு இன்னும் %1\$d நாள் உள்ளது. டேட்டா இழப்பின்றி அப்டேட் செய்ய தட்டவும்."
    override val unfinishedOrderTitle = "முடிக்காத ஆர்டர் டிராஃப்ட்"
    override val unfinishedOrderSub = "%1\$s · %2\$d ஐட்டம் பாதுகாப்பாக சேமிக்கப்பட்டது"
    override val resumeOrderButton = "தொடரவும்"
    override val discardDraftButton = "நீக்கு"
    override val updateQueuedNotice = "அப்டேட் தயார் — இந்த பில் முடிந்ததும் காட்டும்"
    override val splitLabel = "ஸ்ப்ளிட்"
    override val splitUpiAmountLabel = "யுபிஐ தொகை (₹)"
    override val splitCashBadgeFormat = "கேஷ்: %1\$s"
    override val splitEnterUpiHint = "QR காட்ட யுபிஐ தொகை உள்ளிடவும்"
    override val paidViaSplit = "ஸ்ப்ளிட் பேமெண்ட்"
    override val homeWidgetsCardTitle = "ஹோம் ஸ்கிரீன் விட்ஜெட்கள்"
    override val homeWidgetsCardSub = "ஹோம் ஸ்கிரீனில் விரைவு ஷார்ட்கட் & சேல்ஸ் விட்ஜெட்களை பின் செய்யவும்"
    override val homeWidgetQuickBillTitle = "குயிக் பில் (2×1)"
    override val homeWidgetQuickBillSub = "நியூ ஆர்டர் & டேபிள் ஷார்ட்கட்"
    override val homeWidgetSalesPulseTitle = "இன்றைய பல்ஸ் (2×2)"
    override val homeWidgetSalesPulseSub = "இன்றைய சேல்ஸ், கேஷ்/யுபிஐ & மறைப்பு"
    override val homeWidgetActiveFloorTitle = "ஆக்டிவ் ஃப்ளோர் (4×2)"
    override val homeWidgetActiveFloorSub = "3 திறந்த பில் & சிங்க் பாக்கி"
    override val homeWidgetKitchenQueueTitle = "கிச்சன் கியூ (4×2)"
    override val homeWidgetKitchenQueueSub = "புதிய / சமையல் எண்ணிக்கை & அடுத்த ஆர்டர்"
    override val homeWidgetsKitchenLockedNote = "கிச்சன் மோடு ஆன் உள்ளதால் சேல்ஸ் விட்ஜெட்கள் மறைக்கப்பட்டுள்ளன."
    override val homeWidgetPinButton = "பின்"
    override val homeWidgetPinRequestedMsg = "%1\$s விட்ஜெட்டை ஹோம் ஸ்கிரீனில் சேர்க்க உறுதி செய்யவும்."
    override val homeWidgetPinUnsupportedMsg = "ஆண்ட்ராய்டு விட்ஜெட்ஸ் பட்டியலில் இருந்து KadaiOrder விட்ஜெட்களை சேர்க்கலாம்."
    override val settingsThemeTitle = "தீம் / தோற்றம்"
    override val themeModeLight = "லைட்"
    override val themeModeDark = "டார்க்"
    override val themeModeSystem = "சிஸ்டம்"
    override val floorBillAndMinsShort = "%1\$s · %2\$dநி"
    override val floorMultiBillsAndAmountShort = "%1\$d பில் · %2\$s"
    override val directTableSelectedSub = "%1\$s · சீட் மாற்ற Back தட்டவும்"
    override val switchTableDraftTitle = "%1\$s-க்கு மாற்றவா?"
    override val switchTableDraftMessage = "முடிக்காத ஆர்டர் டிராஃப்ட் (%1\$s) உள்ளது. அதை நீக்கிவிட்டு %2\$s-க்கு புதிய ஆர்டர் தொடங்கவா?"
    override val switchTableDraftConfirm = "%1\$s தொடங்கு"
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
    override val businessDayEndsAt = "डे-एंड समय"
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
    override val searchMenuHint = "आइटम सर्च करें"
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
    override val paymentReceived = "पेमेंट कन्फर्म करें"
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
    override val deleteAccountButton = "अकाउंट और डेटा डिलीट करें"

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
    override val pendingSyncQueueTitle = "पेंडिंग सिंक कतार"
    override val pendingSyncQueueEmpty = "सभी बिल क्लाउड में सुरक्षित सिंक हैं।"
    override val pendingSyncRetryAll = "सभी दोबारा भेजें"
    override val pendingSyncRetryItem = "दोबारा"
    override val pendingSyncAuthBanner = "पेंडिंग बिल अपलोड करने के लिए दोबारा साइन-इन करें।"
    override val pendingSyncSignInAgain = "दोबारा साइन-इन"
    override val syncStatusNeedsAttention = "ध्यान दें"
    override val syncStatusPendingRetry = "कतार में"
    override val syncAttemptsLabel = "कोशिशें: %1\$d"
    override val syncQueueOpenDesc = "पेंडिंग सिंक कतार खोलें"
    override val verifySyncButton = "क्लाउड सिंक जांचें"
    override val syncVerifiedMsg = "सारा डेटा क्लाउड में सुरक्षित सिंक हो गया है"
    override val settingsKds = "किचन डिस्प्ले"
    override val settingsKdsDesc = "काउंटर ↔ किचन टिकट और स्टॉकआउट"
    override val kdsEnableTitle = "किचन डिस्प्ले चालू करें"
    override val kdsEnableSubtitle = "रिटेल/Quick-Pay दुकानों के लिए डिफ़ॉल्ट बंद। Quick-Pay टिकट नहीं भेजेगा।"
    override val kdsDeviceRoleTitle = "डिवाइस रोल"
    override val kdsRoleCounter = "काउंटर"
    override val kdsRoleKitchen = "किचन"
    override val kdsRoleSubtitle = "काउंटर ऑर्डर और बिल लेता है। किचन केवल तैयारी कतार दिखाता है।"
    override val kdsOwnerPinGuardTitle = "ओनर PIN सुरक्षा"
    override val kdsOwnerPinGuardSubtitle = "रिपोर्ट, मेनू मास्टर, सेटिंग्स और किचन मोड से बाहर जाने के लिए PIN जरूरी।"
    override val kdsOwnerPinNotSetHint = "PIN गार्ड चालू करने के लिए पहले Security में 4-अंकों का पासकोड सेट करें।"
    override val kdsChimeTitle = "नए टिकट की घंटी"
    override val kdsChimeSubtitle = "नए टिकट या बदलाव आने पर हल्की ध्वनि बजाएं।"
    override val kdsStockoutBannerTitle = "स्टॉक खत्म चेतावनी बैनर"
    override val kdsStockoutBannerSubtitle = "किचन में कोई आइटम खत्म मार्क होने पर आज काउंटर मेनू पर चेतावनी दिखाएं।"
    override val kdsStockoutMutateMenuTitle = "स्टॉक खत्म होने पर मेनू में बंद करें"
    override val kdsStockoutMutateMenuSubtitle = "डिफ़ॉल्ट बंद ताकि किचन में खत्म करने से रिटेल मेनू अपने आप न बदले।"
    override val kdsSendToKitchenCta = "किचन में भेजें"
    override val kdsOpenKitchenDesc = "किचन कतार खोलें"
    override val kdsActiveTab = "चालू"
    override val kdsHistoryTab = "इतिहास"
    override val kdsEmptyActive = "इस शिफ्ट में कोई चालू टिकट नहीं है।"
    override val kdsEmptyHistory = "कोई पूरा या रद्द टिकट नहीं है।"
    override val kdsStatusNew = "नया"
    override val kdsStatusPreparing = "बन रहा है"
    override val kdsStatusReady = "तैयार"
    override val kdsStatusServed = "सर्व किया"
    override val kdsStatusCancelled = "रद्द"
    override val kdsItemQueued = "कतार में"
    override val kdsItemCooking = "पक रहा है"
    override val kdsItemDone = "तैयार"
    override val kdsItemOutOfStock = "स्टॉक खत्म"
    override val kdsActionStartPrep = "शुरू करें"
    override val kdsActionMarkReady = "तैयार"
    override val kdsActionMarkServed = "सर्व करें"
    override val kdsActionRecall = "वापस लें"
    override val kdsActionUndo = "बदलें"
    override val kdsActionCancelTicket = "टिकट रद्द करें"
    override val kdsActionAcknowledge = "स्वीकार करें"
    override val kdsActionSwitchToCounter = "काउंटर"
    override val kdsDeltaUpdatedBadge = "अपडेट"
    override val kdsNeedsAckBadge = "ध्यान दें"
    override val kdsReasonOutOfStock = "स्टॉक खत्म"
    override val kdsReasonDuplicate = "डुप्लीकेट"
    override val kdsReasonCustomerChange = "ग्राहक बदलाव"
    override val kdsCancelDialogTitle = "किचन टिकट रद्द करें"
    override val kdsCancelItemDialogTitle = "आइटम रद्द / स्टॉक खत्म"
    override val kdsChefCancelledTitle = "शेफ द्वारा रद्द आइटम"
    override val kdsChefCancelledMsg = "बिल पूरा करने से पहले शेफ द्वारा रद्द आइटम स्वीकार करें।"
    override val kdsShiftStockoutBannerPrefix = "आज स्टॉक खत्म: %1\$s"
    override val kdsPinPromptTitle = "ओनर PIN आवश्यक"
    override val kdsPinPromptSubtitle = "आगे बढ़ने के लिए 4-अंकों का पासकोड दर्ज करें।"
    override val kdsPinPromptConfirm = "खोलें"
    override val kdsPinWrongError = "गलत PIN। फिर कोशिश करें।"
    override val kdsTicketShortLabel = "टिकट %1\$s"
    override val kdsMuteChimeDesc = "घंटी बंद करें"
    override val kdsUnmuteChimeDesc = "घंटी चालू करें"
    override val kdsMarkItemCancelDesc = "आइटम रद्द या स्टॉक खत्म मार्क करें"
    override val kdsRemovedByKitchenTitle = "किचन द्वारा बिल से हटाया गया"
    override val kdsOrderCancelledByKitchenMsg = "किचन द्वारा ऑर्डर रद्द किया गया"
    override val kdsPinRecoveryOwnerOnlyNote = "ओनर 4-अंकों का पासकोड जरूरी है। किचन फोन पर फिंगरप्रिंट और Gmail रीसेट बंद है।"
    override val kdsReinstallProtectionActiveTitle = "री-इंस्टॉल सुरक्षा चालू"
    override val kdsReinstallProtectionActiveSubtitle = "एक ही Gmail से ऐप अनइंस्टॉल करके दोबारा इंस्टॉल करने पर भी किचन फोन किचन लॉक में ही रहेंगे।"
    override val kdsReinstallProtectionNeedsPinSubtitle = "री-इंस्टॉल फोन को किचन में लॉक रखने के लिए Security में पासकोड और ओनर PIN गार्ड चालू करें।"
    override val kdsItemAddOnNew = "+%1\$d नया"
    override val kdsNotifNewOrderTitle = "नया ऑर्डर %1\$s"
    override val kdsNotifAddOnTitle = "अतिरिक्त आइटम %1\$s"
    override val kdsNotifMultipleOrdersTitle = "%1\$d नए किचन अपडेट"
    override val kdsNotifOrderBody = "%1\$s · %2\$s"
    override val kdsChimeOwnerOnlyNote = "सभी किचन डिवाइस के लिए यह आवाज़ केवल ओनर/काउंटर नियंत्रित करता है।"
    override val kdsSoundOwnerOnStatus = "साउंड ON (ओनर)"
    override val kdsSoundOwnerOffStatus = "साउंड OFF (ओनर)"
    override val kdsSoundOwnerOnlyHint = "किचन की आवाज़ केवल ओनर/काउंटर व्यू से चालू या बंद की जा सकती है।"
    override val kdsHapticsTitle = "किचन वाइब्रेशन फीडबैक"
    override val kdsHapticsOnDesc = "टिकट टैप और नए ऑर्डर आने पर वाइब्रेट करें।"
    override val kdsHapticsOffDesc = "इस डिवाइस पर वाइब्रेशन बंद है।"
    override val kdsHapticsOnBadge = "वाइब्रेशन ON"
    override val kdsHapticsOffBadge = "वाइब्रेशन OFF"
    override val kdsNotifPermissionBanner = "नए ऑर्डर के अलर्ट पाने के लिए नोटिफिकेशन की अनुमति दें।"
    override val kdsNotifPermissionAllowBtn = "अनुमति दें"
    override val securityVerifyOfflineTitle = "दुकान लॉक जांचने के लिए इंटरनेट जरूरी"
    override val securityVerifyOfflineBody = "साइन-इन के बाद यह फोन काउंटर है या किचन लॉक, यह जांचने के लिए एक बार इंटरनेट से कनेक्ट करें।"
    override val retryVerificationButton = "फिर से जांचें"
    override val backupStatsSummary = "%1\$d कैटेगरी · %2\$d आइटम · %3\$d टेबल · %4\$d ऑर्डर"
    override val customRangeLabel = "कस्टम रेंज"
    override val fromDateLabel = "कब से"
    override val toDateLabel = "कब तक"
    override val vsPreviousPeriod = "पिछले से"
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
    override val liveFloorTitle = "लाइव टेबल स्टेटस"
    override val staleOrderBadge = "%1\$s से खुला है"
    override val staleOrdersBannerTitle = "बिज़नेस डे के बाद %1\$d ऑर्डर खुले हैं"
    override val staleOrderDetailWarning = "यह ऑर्डर %1\$s से (बिज़नेस डे खत्म होने के बाद भी) खुला है। पूरा होने पर सेटल या कैंसल करें।"
    override val settleActionLabel = "सेटल"
    override val settingsTableManagementTitle = "टेबल मैनेजमेंट"
    override val settingsTableManagementOnSub = "डाइन-इन टेबल, सीट लिंक और एक्टिव ऑर्डर क्यू चालू है।"
    override val settingsTableManagementOffSub = "क्विक काउंटर मोड: टेबल छोड़कर आइटम्स से सीधे पेमेंट पर जाएं।"
    override val homeQuickModeBannerTitle = "क्विक काउंटर मोड चालू"
    override val homeQuickModeBannerSub = "टेबल मैनेजमेंट बंद है। नए ऑर्डर सीधे पेमेंट पर जाएंगे।"
    override val addButtonLabel = "जोड़ें"
    override val placeOrderCta = "ऑर्डर करें"
    override val quickCheckoutBarSub = "सीधे पेमेंट"
    override val tableQueueBarSub = "कन्फर्म करने से पहले रिव्यू"
    override val quickCheckoutLabel = "क्विक काउंटर"
    override val editAmountButton = "राशि बदलें"
    override val finalBillAmountLabel = "अंतिम बिल राशि (₹)"
    override val calculatedSubtotalLabel = "आइटम्स का कुल योग: %1\$s"
    override val resetAmountButton = "रीसेट"
    override val errBillAmountInvalid = "₹0 से अधिक और ₹999,999.99 तक सही बिल राशि डालें।"
    override val adjustedBadgeLabel = "बदली गई राशि"
    override val combosLabel = "कॉम्बोज़"
    override val enableCombosTitle = "कॉम्बो चालू करें"
    override val enableCombosOnSub = "ऑर्डरिंग के लिए कॉम्बो कैटेगरी और बिल्डर चालू है।"
    override val enableCombosOffSub = "कई आइटम्स को खास कॉम्बो दाम पर बेचने के लिए चालू करें।"
    override val manageCombosTitle = "कॉम्बो मैनेज करें"
    override val manageCombosSub = "%1\$d एक्टिव · %2\$d सेव कॉम्बो"
    override val manageCombosEmptyTitle = "अभी कोई कॉम्बो नहीं बनाया गया"
    override val manageCombosEmptySub = "अलग-अलग कैटेगरी के आइटम्स को खास दाम में जोड़ने के लिए + Create Combo दबाएं।"
    override val createComboCta = "कॉम्बो बनाएं"
    override val editComboTitle = "कॉम्बो एडिट करें"
    override val comboStepIndicator = "स्टेप %1\$d / 2"
    override val comboStep1Title = "कैटेगरी से आइटम्स चुनें"
    override val comboStep2Title = "कॉम्बो दाम और नाम सेट करें"
    override val comboSelectedSummary = "%1\$d चुने गए · अलग कुल दाम %2\$s"
    override val comboIndividualTotalLabel = "आइटम्स का कुल दाम"
    override val comboSavingsBadge = "%1\$s बचत"
    override val comboNameLabel = "कॉम्बो नाम"
    override val comboCustomPriceLabel = "कॉम्बो का दाम (₹)"
    override val comboActiveLabel = "नए ऑर्डर के लिए उपलब्ध"
    override val saveComboCta = "कॉम्बो सेव करें"
    override val deleteComboCta = "कॉम्बो डिलीट करें"
    override val deleteComboConfirm = "यह कॉम्बो हटाएं? पुराने ऑर्डर और बिल में इसका नाम और आइटम्स सुरक्षित रहेंगे।"
    override val comboItemUpdatedBadge = "आइटम अपडेट हुआ"
    override val comboItemRemovedBadge = "आइटम हटाया गया"
    override val comboRemovedSnapshotHint = "मेन मेनू से हटाया गया (हटाने के लिए × दबाएं)"
    override val errComboName = "कॉम्बो नाम 1 से 60 अक्षर का होना चाहिए।"
    override val errComboDuplicate = "इस नाम का कॉम्बो पहले से मौजूद है।"
    override val errComboPrice = "₹0 से अधिक और ₹99,999.99 तक सही कॉम्बो दाम डालें।"
    override val errComboItemsRequired = "कॉम्बो में जोड़ने के लिए कम से कम 1 आइटम चुनें।"
    override val comboLabelPrefix = "कॉम्बो: %1\$s"
    override val exportStoreBackup = "स्टोर बैकअप एक्सपोर्ट करें"
    override val saveBackupFileButton = "बैकअप फ़ाइल सेव करें"
    override val shareBackupFileButton = "बैकअप फ़ाइल शेयर करें"
    override val restoreBackupButton = "बैकअप से रीस्टोर करें"
    override val backupSavedMsg = "बैकअप फ़ाइल सेव हो गई।"
    override val restorePreviewTitle = "बैकअप रीस्टोर करें"
    override val restorePreviewMeta = "%1\$s · %2\$s"
    override val restorePreviewRowNewAndSkip = "+%1\$d नए · %2\$d पहले से हैं"
    override val restorePreviewRowNewOnly = "+%1\$d नए"
    override val restorePreviewInvalidSkipped = "%1\$d अमान्य या अधूरी प्रविष्टियाँ छोड़ दी गईं।"
    override val restorePreviewNothingNew = "इस बैकअप का सारा डेटा पहले से आपके स्टोर में मौजूद है।"
    override val restorePreviewSafeNote = "केवल नए आइटम और ऑर्डर जोड़े जाएंगे। मौजूदा रिकॉर्ड और सेटिंग्स नहीं बदलेंगी।"
    override val restoreConfirmButton = "रीस्टोर करें"
    override val restoringBackupLabel = "रीस्टोर हो रहा है…"
    override val readingBackupLabel = "बैकअप पढ़ा जा रहा है…"
    override val restoreSuccessMsg = "बैकअप से %1\$d रिकॉर्ड रीस्टोर हुए।"
    override val salesFilterAll = "सभी"
    override val salesFilterCash = "कैश"
    override val salesFilterUpi = "UPI"
    override val salesShareSummaryButton = "समरी शेयर करें"
    override val salesExportCsvButton = "CSV एक्सपोर्ट"
    override val salesExportCsvTitle = "सेल्स CSV एक्सपोर्ट"
    override val salesSaveCsvButton = "CSV सेव करें"
    override val salesShareCsvButton = "CSV शेयर करें"
    override val salesCsvSavedMsg = "सेल्स CSV सेव हो गई।"
    override val salesNoMatchingToExport = "चुने गए फ़िल्टर में कोई पूरा हुआ ऑर्डर नहीं है।"
    override val salesSummaryTitle = "सेल्स समरी"
    override val salesSummaryDiscount = "डिस्काउंट"
    override val salesSummaryPaymentSplit = "पेमेंट विवरण"
    override val salesSummaryOrderTypeSplit = "ऑर्डर प्रकार"
    override val salesSummaryTopItems = "टॉप आइटम"
    override val salesSummaryFilters = "फ़िल्टर"
    override val errTooManyPinAttempts = "कई गलत प्रयास। %1\$d सेकंड बाद फिर कोशिश करें।"
    override val addItemsEmptySearchMsg = "कोई मिलता-जुलता आइटम नहीं मिला।"
    override val tabCancelled = "कैंसिल"
    override val statusCancelled = "कैंसिल हुआ"
    override val cancelledExcludedBanner = "कैंसिल किए गए ऑर्डर सेल्स टोटल में नहीं जुड़ते।"
    override val businessDayActiveLabel = "बिज़नेस दिन: %1\$s"
    override val daytimeCutoffWarning = "नोट: दिन का समय (6 AM–11:59 PM) रखने पर उससे पहले के सुबह के ऑर्डर पिछले बिज़नेस दिन में गिने जाएंगे।"
    override val importMenuButton = "इम्पोर्ट"
    override val importMenuTitle = "मेनू इम्पोर्ट करें"
    override val importCopyPromptButton = "AI प्रॉम्प्ट कॉपी करें"
    override val importPromptCopiedMsg = "AI प्रॉम्प्ट कॉपी हो गया। किसी भी AI ऐप में मेनू फोटो के साथ भेजें, फिर मिली लिस्ट यहाँ पेस्ट करें।"
    override val importPromptHint = "मेनू फोटो है? प्रॉम्प्ट कॉपी करें, AI चैट में फोटो के साथ भेजें, और मिली 'नाम | दाम' लिस्ट नीचे पेस्ट या फाइल अपलोड करें।"
    override val importPasteLabel = "'नाम | दाम', CSV, JSON या लाइनें पेस्ट करें (उदा. Chicken 65 | 180)"
    override val importPasteClipboardButton = "पेस्ट करें"
    override val importLiveDetectedCount = "लिस्ट में %1\$d आइटम मिले"
    override val importUploadFileButton = "फ़ाइल अपलोड करें"
    override val importParsePreviewButton = "प्रिव्यू देखें"
    override val importBackToInput = "इनपुट पर वापस जाएं"
    override val importSkipDuplicates = "सभी डुप्लिकेट हटाएं"
    override val importConfirmSingleButton = "1 आइटम इम्पोर्ट करें"
    override val importConfirmButton = "%1\$d आइटम इम्पोर्ट करें"
    override val importReadyBadge = "तैयार"
    override val importDuplicateBadge = "डुप्लिकेट (मेनू में)"
    override val importDuplicateBatchBadge = "डुप्लिकेट (लिस्ट में)"
    override val importSkippedBadge = "छोड़ा गया"
    override val importInvalidNameBadge = "नाम जांचें"
    override val importInvalidPriceBadge = "दाम जांचें"
    override val importInvalidBadge = "नाम और दाम जांचें"
    override val importRenameDuplicateAction = "नाम बदलें (%1\$s)"
    override val importSkipAction = "छोड़ें"
    override val importIncludeAction = "शामिल करें"
    override val importSummaryCounts = "कुल मिले: %1\$d • तैयार: %2\$d • डुप्लिकेट: %3\$d • सुधारें: %4\$d"
    override val importEmptyError = "कोई लाइन नहीं मिली। 'नाम | दाम', CSV या JSON डालें।"
    override val importSuccessMsg = "%1\$d आइटम इम्पोर्ट हो गए"
    override val importInsertOneAction = "जोड़ें"
    override val importSingleSuccessMsg = "\"%1\$s\" मेनू में जुड़ गया"
    override val importFileReadError = "चुनी हुई फ़ाइल पढ़ी नहीं जा सकी।"
    override val bulkMoveButton = "बल्क मूव"
    override val bulkSelectCountLabel = "%1\$d चुने गए"
    override val bulkSelectAll = "सभी चुनें"
    override val bulkClearSelection = "साफ़ करें"
    override val bulkMoveToCategoryTitle = "%1\$d आइटम किस कैटेगरी में भेजें?"
    override val bulkMoveSuccessMsg = "%1\$d आइटम शिफ्ट हो गए"
    override val exportMenuButton = "एक्सपोर्ट"
    override val exportMenuTitle = "मेनू कैटलॉग एक्सपोर्ट"
    override val exportJsonFormat = "JSON (दोबारा इम्पोर्ट योग्य)"
    override val exportCsvFormat = "CSV (स्प्रेडशीट)"
    override val exportShareAction = "शेयर करें"
    override val exportSaveFileAction = "फ़ाइल सेव करें"
    override val exportMenuSuccessMsg = "मेनू कैटलॉग सेव हो गया"
    override val editCategoryTitle = "कैटेगरी एडिट करें"
    override val assignedItemsHeader = "जुड़े आइटम्स (%1\$d)"
    override val categoryItemCountLabel = "%1\$d आइटम"
    override val categorySingleItemCountLabel = "1 आइटम"
    override val addItemsPickerTitle = "कैटेगरी में आइटम जोड़ें"
    override val searchItemsPlaceholder = "आइटम्स खोजें..."
    override val noAssignedItemsMsg = "इस कैटेगरी में कोई आइटम नहीं है। जोड़ने के लिए + ऐड दबाएं।"
    override val noAssignableItemsMsg = "सभी मेनू आइटम पहले से इस कैटेगरी में हैं।"
    override val unassignedCategoryLabel = "बिना कैटेगरी"
    override val removeFromCategoryDesc = "%1\$s को कैटेगरी से हटाएं"
    override val categorySavedMsg = "कैटेगरी अपडेट हो गई"
    override val vegLabel = "वेज"
    override val nonVegLabel = "नॉन-वेज"
    override val dietaryTypeLabel = "फूड टाइप"
    override val settingsQuickPayNowTitle = "क्विक बिलिंग (Pay-Now)"
    override val settingsQuickPayNowOnSub = "रिव्यू छोड़कर आइटम चुनते ही सीधे पेमेंट स्क्रीन खुलेगी."
    override val settingsQuickPayNowOffSub = "ईट-देन-पे: ऑर्डर रिव्यू करके एक्टिव ऑर्डर्स में सेव करें और बाद में पेमेंट लें."
    override val settingsQuickPayNowAppliesNote = "टेबल मैनेजमेंट बंद होने पर लागू होता है."
    override val quickModePayNowPill = "क्विक: Pay-Now"
    override val quickModePayLaterPill = "क्विक: Eat-Then-Pay"
    override val eatThenPayQueueBarSub = "रिव्यू करके एक्टिव ऑर्डर्स में सेव करें"
    override val eatThenPayReviewSub = "ईट-देन-पे · बाद में पेमेंट"
    override val fixToMidnightNowButton = "अभी 12:00 AM पर ठीक करें"
    override val dateLagWarningMessage = "बिज़नेस डे खत्म होने का समय %1\$s (दिन/रात) सेट होने के कारण आज की तारीख 1 दिन पीछे दिख रही है। आज की तारीख में रिकॉर्ड करने के लिए 12:00 AM या सुबह जल्दी का समय (जैसे 2:00 AM) चुनें।"
    override val daytimeCutoffImmediateNote = "बिज़नेस डे समय %1\$s पर तुरंत अपडेट हो गया है।"
    override val continueWithGoogleButton = "गूगल से सत्यापित करें"
    override val enableDietaryBadgesTitle = "वेज / नॉन-वेज बैज"
    override val enableDietaryBadgesOnSub = "मेनू और ऑर्डर्स में वेज / नॉन-वेज निशान दिखते हैं।"
    override val enableDietaryBadgesOffSub = "रिटेल या गैर-फूड शॉप्स के लिए छुपाया गया। सेव डेटा सुरक्षित है।"
    override val adjustDiscountRupeesChip = "₹ छूट"
    override val adjustDiscountPercentChip = "% छूट"
    override val discountAmountLabel = "छूट राशि (₹)"
    override val discountPercentLabel = "छूट (%)"
    override val discountSavedSummary = "छूट: %1\$s (%2\$s%%)"
    override val errDiscountExceedsSubtotal = "छूट आइटम्स के कुल योग से अधिक नहीं हो सकती।"
    override val errDiscountPercentInvalid = "0 से 100 के बीच प्रतिशत दर्ज करें।"
    override val zeroBillUpiNotice = "₹0 अंतिम बिल — यूपीआई की आवश्यकता नहीं। पेमेंट कन्फर्म करें या राशि बदलें।"
    override val settingsMenuCatalogTitle = "मेनू और कैटलॉग"
    override val settingsTablesOrderFlowTitle = "टेबल और ऑर्डर फ़्लो"
    override val settingsBillingBizDayTitle = "बिलिंग और बिज़नेस डे"
    override val settingsDataBackupSyncTitle = "डेटा, बैकअप और सिंक"
    override val settingsAccountSecurityAppTitle = "शॉप प्रोफ़ाइल, सुरक्षा और ऐप"
    override val settingsDefaultAdjustModeTitle = "डिफ़ॉल्ट बिल छूट मोड"
    override val settingsDefaultAdjustModeSub = "बिल बदलते समय पहले ₹ या % छूट चुनें।"
    override val settingsSavedTablesHeader = "डाइनिंग टेबल्स (%1\$d)"
    override val settingsTablesCollapsedHint = "टेबल मैनेजमेंट बंद होने पर टेबल लिस्ट छुपी रहती है।"
    override val settingsQuickOrderFlowHeader = "क्विक ऑर्डर फ़्लो"
    override val settingsLocalBackupNote = "डायटरी टैग और कॉम्बो इस डिवाइस पर भी सुरक्षित रहते हैं।"
    override val settingsTabProfile = "प्रोफ़ाइल"
    override val settingsTabSecurity = "सुरक्षा"
    override val settingsTabLanguageApp = "ऐप & भाषा"
    override val itemsSoldCountLabel = "बिके आइटम्स"
    override val quickSalesSummaryTitle = "क्विक बिलिंग सारांश"
    override val directBillsLabel = "डायरेक्ट व काउंटर बिल"
    override val avgItemsPerOrderLabel = "आइटम / ऑर्डर"
    override val quickModeSalesSubtitle = "टेबल मैनेजमेंट बंद · %1\$s"
    override val menuHubItemsCategoriesTitle = "आइटम्स और कैटेगरी"
    override val menuHubPrefsDataTitle = "कैटलॉग सेटिंग्स और डेटा"
    override val menuHubPrefsDataSub = "कॉम्बो, वेज बैज, इम्पोर्ट और एक्सपोर्ट"
    override val catalogTogglesSectionHeader = "कैटलॉग और ऑर्डर"
    override val catalogDataSectionHeader = "मेनू इम्पोर्ट और एक्सपोर्ट"
    override val menuImportRowSub = "लिस्ट, CSV या JSON से आइटम्स एक साथ जोड़ें"
    override val menuExportRowSub = "%1\$d आइटम्स को JSON या CSV में सेव या शेयर करें"
    override val menuExportEmptySub = "एक्सपोर्ट के लिए कम से कम 1 आइटम जोड़ें"
    override val menuItemsEmptySearchMsg = "कोई मिलता आइटम नहीं मिला"
    override val appUpdateCardTitle = "ऐप अपडेट्स"
    override val appUpdateAvailableTitle = "नया अपडेट उपलब्ध: v%1\$s"
    override val appUpdateAvailableSub = "इंस्टॉल के लिए तैयार · आपका डेटा सुरक्षित रहेगा"
    override val installUpdateButton = "अपडेट इंस्टॉल करें"
    override val checkForUpdatesButton = "अपडेट चेक करें"
    override val checkingForUpdatesLabel = "चेक हो रहा है…"
    override val appUpToDateMsg = "आप लेटेस्ट वर्ज़न पर हैं (%1\$s)"
    override val appUpdateDownloadingMsg = "अपडेट डाउनलोड हो रहा है… %1\$d%%"
    override val appUpdateDownloadingUnknownMsg = "अपडेट डाउनलोड हो रहा है…"
    override val appUpdatePermissionTitle = "ऐप इंस्टॉल अनुमति दें"
    override val appUpdatePermissionMsg = "एंड्रॉइड सेटिंग्स में KadaiOrder को ऐप अपडेट इंस्टॉल करने की अनुमति दें, फिर यहाँ लौटें।"
    override val allowInstallPermissionButton = "अनुमति दें"
    override val updateSourceNotConfiguredMsg = "इस बिल्ड के लिए इन-ऐप अपडेट कॉन्फ़िगर नहीं है।"
    override val appUpdateWhatsNewTitle = "नया क्या है"
    override val appUpdateReadyInstallerMsg = "अपडेट डाउनलोड हो गया। इंस्टॉलर खुल रहा है…"
    override val appUpdateBadgeLabel = "अपडेट v%1\$s उपलब्ध"
    override val dismissLabel = "बंद करें"
    override val smartAlertsSectionTitle = "बिज़नेस घंटे और स्मार्ट अलर्ट्स"
    override val smartAlertsToggleTitle = "स्मार्ट शिफ़्ट अलर्ट्स"
    override val smartAlertsToggleOnSub = "ओपनिंग, 2-घंटे, खुला बिल & डे-एंड"
    override val smartAlertsToggleOffSub = "शॉप शिफ़्ट और पेंडिंग बिल अलर्ट के लिए चालू करें"
    override val openingTimeLabel = "खुलने का समय"
    override val closingTimeLabel = "बंद होने का समय"
    override val smartAlertsSavedMsg = "बिज़नेस घंटे और अलर्ट्स अपडेट हो गए"
    override val notifPermissionNeededMsg = "लॉक-स्क्रीन अलर्ट्स पाने के लिए नोटिफ़िकेशन अनुमति दें।"
    override val allowNotificationsButton = "अनुमति दें"
    override val notifPreOpenTitle = "%1\$s %2\$s बजे खुल रहा है"
    override val notifPreOpenBodyFull = "खुलने में 1 घंटा बाकी: %1\$d आइटम्स और %2\$d कॉम्बो तैयार। कैश व काउंटर चेक करें!"
    override val notifPreOpenBodyItems = "खुलने में 1 घंटा बाकी: %1\$d मेनू आइटम तैयार। स्टॉक, यूपीआई QR और कैश चेक करें!"
    override val notifPreOpenBodyFallback = "खुलने में 1 घंटा बाकी: मेनू, यूपीआई QR और कैश ड्रॉअर चेक करें।"
    override val notifOpeningTitle = "%1\$s ऑर्डर्स के लिए खुल गया है!"
    override val notifOpeningBody = "आज की शिफ़्ट (%1\$s – %2\$s) शुरू हो गई है। पहला ऑर्डर लेने के लिए टैप करें।"
    override val notifShiftPulseTitle = "%1\$s · शिफ़्ट पल्स"
    override val notifPulseStatsOrdersAndTokens = "आज: %1\$d ऑर्डर · %2\$d ओपन बिल (%3\$s)."
    override val notifPulseStatsOrdersAndOpen = "आज: %1\$d ऑर्डर · %2\$d ओपन बिल पेमेंट बाकी हैं।"
    override val notifPulseStatsOrdersOnly = "आज: अब तक %1\$d ऑर्डर दर्ज हुए, सभी बिल सेटल हैं।"
    override val notifPulseStatsOpenOnly = "%1\$d एक्टिव ओपन बिल अभी काउंटर पर पेंडिंग है।"
    override val notifPulseStatsZeroFallback = "काउंटर सिंक और तैयार है—अगले रश के लिए रेडी!"
    override val notifPulseTipCombos = "टिप: औसत बिल बढ़ाने के लिए कॉम्बो सुझाएं।"
    override val notifPulseTipQuickBill = "टिप: तेज़ बिलिंग के लिए पॉपुलर आइटम्स स्टॉक में रखें।"
    override val notifPulseTipSettleOpen = "टिप: खाना खत्म होते ही ओपन ईट-देन-पे कार्ड सेटल करें।"
    override val notifPulseTipStockCheck = "टिप: खत्म आइटम ऑफ कर दें ताकि गलत ऑर्डर न लगे।"
    override val notifUnsettledGuardTitle = "%1\$d ओपन बिल पेमेंट बाकी है"
    override val notifUnsettledGuardBodyWithTokens = "%1\$s: %2\$d बकाया ऑर्डर (%3\$s)। ग्राहक के जाने से पहले बिल सेटल करें।"
    override val notifUnsettledGuardBody = "%1\$s: %2\$d ओपन ऑर्डर अभी अनपेड हैं। सेटल करने के लिए टैप करें।"
    override val notifPreCloseTitle = "%1\$s बंद होने में 30 मिनट (%2\$s)"
    override val notifPreCloseBodyOpenWithTokens = "बंद करने से पहले %1\$d ओपन ऑर्डर (%2\$s) सेटल कर लें।"
    override val notifPreCloseBodyOpen = "रिमाइंडर: बंद होने से पहले %1\$d ओपन बिल अभी बाकी हैं।"
    override val notifPreCloseBodyClear = "आज के %1\$d ऑर्डर के सभी बिल सेटल हैं! क्लोज़िंग टैली तैयार करें।"
    override val notifDayEndTitle = "%1\$s · डे-एंड रैप-अप"
    override val notifDayEndBodyWithOrders = "शानदार शिफ़्ट (%1\$d ऑर्डर)! आज की व्हाट्सऐप सेल्स समरी शेयर करें और बैकअप सेव करें।"
    override val notifDayEndBodyFallback = "बंद होने का समय हो गया। सेल्स टैब चेक करें और जाने से पहले स्टोर बैकअप सेव करें।"
    override val updateNowButton = "अभी अपडेट करें"
    override val remindMeLaterButton = "बाद में याद दिलाएं"
    override val updateGraceBannerSub = "%1\$d दिन में ऑटो-इंस्टॉल · अपडेट करने के लिए टैप करें"
    override val updateMandatoryTitle = "अपडेट इंस्टॉल के लिए तैयार (v%1\$s)"
    override val updateReadyMandatoryBody = "यह अपडेट 6+ दिनों से लंबित है। पीओएस को सुचारू रखने के लिए v%1\$s अभी इंस्टॉल करें।"
    override val updateDownloadingMandatoryBody = "जरूरी अपडेट v%1\$s डाउनलोड हो रहा है (%2\$s)..."
    override val updateDataSafeNote = "आपका सारा शॉप डेटा, ऑर्डर्स, बैकअप और लॉगिन सेशन 100% सुरक्षित रहेगा।"
    override val retryDownloadButton = "फिर से डाउनलोड करें"
    override val notifUpdateReminderTitle = "%1\$s अपडेट v%2\$s उपलब्ध है"
    override val notifUpdateReminderBody = "ऑटो-इंस्टॉल में %1\$d दिन बाकी हैं। बिना डेटा खोए अपडेट करने के लिए टैप करें।"
    override val unfinishedOrderTitle = "अधूरा ड्राफ्ट ऑर्डर"
    override val unfinishedOrderSub = "%1\$s · %2\$d आइटम सुरक्षित सेव हैं"
    override val resumeOrderButton = "जारी रखें"
    override val discardDraftButton = "हटाएं"
    override val updateQueuedNotice = "अपडेट तैयार है — इस बिल के बाद प्रॉम्प्ट आएगा"
    override val splitLabel = "स्प्लिट"
    override val splitUpiAmountLabel = "UPI राशि (₹)"
    override val splitCashBadgeFormat = "कैश: %1\$s"
    override val splitEnterUpiHint = "QR के लिए ऊपर UPI राशि दर्ज करें"
    override val paidViaSplit = "स्प्लिट पेमेंट"
    override val homeWidgetsCardTitle = "होम स्क्रीन विजेट्स"
    override val homeWidgetsCardSub = "एंड्रॉइड होम स्क्रीन पर क्विक शॉर्टकट और लाइव काउंट पिन करें"
    override val homeWidgetQuickBillTitle = "क्विक बिल (2×1)"
    override val homeWidgetQuickBillSub = "नया ऑर्डर और टेबल शॉर्टकट"
    override val homeWidgetSalesPulseTitle = "आज की पल्स (2×2)"
    override val homeWidgetSalesPulseSub = "आज की सेल, कैश/UPI व प्राइवेसी टॉगल"
    override val homeWidgetActiveFloorTitle = "एक्टिव फ्लोर (4×2)"
    override val homeWidgetActiveFloorSub = "3 खुले बिल और पेंडिंग सिंक स्टेटस"
    override val homeWidgetKitchenQueueTitle = "किचन क्यू (4×2)"
    override val homeWidgetKitchenQueueSub = "लाइव नया / तैयारी काउंट और अगला ऑर्डर"
    override val homeWidgetsKitchenLockedNote = "किचन मोड चालू होने के कारण सेल विजेट्स इस फोन पर छिपे हैं।"
    override val homeWidgetPinButton = "पिन"
    override val homeWidgetPinRequestedMsg = "होम स्क्रीन पर %1\$s जोड़ने के लिए एंड्रॉइड प्रॉम्प्ट कन्फ़र्म करें।"
    override val homeWidgetPinUnsupportedMsg = "आप एंड्रॉइड विजेट्स ट्रे से कड़ाईऑर्डर विजेट्स को अपनी होम स्क्रीन पर जोड़ सकते हैं।"
    override val settingsThemeTitle = "थीम / लुक"
    override val themeModeLight = "लाइट"
    override val themeModeDark = "डार्क"
    override val themeModeSystem = "सिस्टम"
    override val floorBillAndMinsShort = "%1\$s · %2\$dm"
    override val floorMultiBillsAndAmountShort = "%1\$d बिल · %2\$s"
    override val directTableSelectedSub = "%1\$s · सीट बदलने के लिए Back दबाएँ"
    override val switchTableDraftTitle = "%1\$s पर स्विच करें?"
    override val switchTableDraftMessage = "आपके पास अधूरा ऑर्डर ड्राफ़्ट (%1\$s) है। इसे हटाकर %2\$s के लिए नया ऑर्डर शुरू करें?"
    override val switchTableDraftConfirm = "%1\$s शुरू करें"
}
