package com.akenory.personalka.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.akenory.personalka.ui.theme.PersonalkaTheme
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class LegacyMatchingUiTest{
    @Test fun matchingOnlyOffersExplicitConfirmation()=runComposeUiTest{
        val matching=mutableStateOf(false);val confirmed=AtomicBoolean(false)
        setContent{
            PersonalkaTheme(dark=false){Column{
                LegacyMatchingCard("2026-12-26T19:00","2026-12-26T19:00","Local fixture",if(matching.value)"Local fixture" else "Canonical fixture",matching.value,{confirmed.set(true)},{})
            }}
        }
        onNodeWithText("Ваш план: Local fixture").assertExists()
        onNodeWithText("План на сервере: Canonical fixture").assertExists()
        onNodeWithTag("sync-legacy-mismatch").assertExists()
        onNodeWithTag("sync-legacy-confirm").assertDoesNotExist()
        assertFalse(confirmed.get())
        runOnIdle{matching.value=true}
        onNodeWithTag("sync-legacy-confirm").performClick()
        assertTrue(confirmed.get())
    }
}
