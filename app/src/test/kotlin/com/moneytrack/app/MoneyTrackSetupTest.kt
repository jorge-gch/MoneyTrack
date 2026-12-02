package com.moneytrack.app

import com.moneytrack.app.data.preferences.PreferencesConfig
import com.moneytrack.app.domain.model.CurrencyCode
import com.moneytrack.app.ui.navigation.BottomNavDestination
import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyTrackSetupTest {
    @Test
    fun defaultCurrencyIsCop() {
        assertEquals(CurrencyCode.COP, PreferencesConfig.DEFAULT_CURRENCY)
    }

    @Test
    fun bottomNavigationHasFiveDestinations() {
        assertEquals(5, BottomNavDestination.entries.size)
    }
}
