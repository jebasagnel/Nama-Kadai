package com.example

import com.example.data.model.AppLanguage
import com.example.i18n.AppStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM sanity tests for localized strings and app metadata invariants
 * (runs offline without requiring external Android SDK sandbox jars).
 */
class ExampleRobolectricTest {

    @Test
    fun `app localization bundles provide 15-minute settings unlock prompts`() {
        assertEquals("KadaiOrder", AppStrings.get(AppLanguage.ENGLISH).appTitle)
        listOf(AppLanguage.ENGLISH, AppLanguage.TANGLISH, AppLanguage.HINGLISH).forEach { lang ->
            val strings = AppStrings.get(lang)
            assertFalse(strings.appTitle.isBlank())
            assertTrue(
                "Prompt for $lang should mention 15",
                strings.unlockSettingsPrompt.contains("15")
            )
            assertFalse(strings.showSalesDesc.isBlank())
            assertFalse(strings.hideSalesDesc.isBlank())
            assertTrue(strings.salesHiddenMask.contains("₹"))
            assertFalse(strings.syncingChangesLabel.isBlank())
            assertFalse(strings.unsyncedLogoutTitle.isBlank())
            assertFalse(strings.syncAndLogOut.isBlank())
            assertFalse(strings.discardAndLogOut.isBlank())
            assertFalse(strings.linkSeatsButton.isBlank())
            assertFalse(strings.linkSeatsTitle.isBlank())
            assertFalse(strings.applyLinkedSeats.isBlank())
            assertFalse(strings.unlinkThisSeat.isBlank())
            assertFalse(strings.openPrimaryBill.isBlank())
            assertFalse(strings.viewAll.isBlank())
            assertFalse(strings.clearSearchDesc.isBlank())
            assertFalse(strings.settingsFilterAll.isBlank())
            assertFalse(strings.settingsFilterStore.isBlank())
            assertFalse(strings.settingsFilterApp.isBlank())
            assertFalse(strings.settingsGroupStore.isBlank())
            assertFalse(strings.settingsGroupAccount.isBlank())
            assertFalse(strings.upiConfiguredStatus.isBlank())
            assertFalse(strings.upiNotConfiguredStatus.isBlank())
        }
    }
}
