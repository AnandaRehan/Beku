package com.ehan.beku

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ehan.beku.ui.main.MainScreen
import com.ehan.beku.ui.main.sampleMainUiState
import com.ehan.beku.ui.main.sampleSearchUiState
import com.ehan.beku.ui.main.sampleSelectionUiState
import com.ehan.beku.ui.theme.BekuTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// SDK 35 runs on JDK 17+; SDK 36 would require JDK 21.
@Config(sdk = [35], qualifiers = "w360dp-h780dp-xxhdpi")
class MainScreenScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mainScreen() {
        composeRule.setContent {
            // Disable dynamic color so the screenshot is deterministic across devices
            // and Robolectric versions.
            BekuTheme(dynamicColor = false) {
                MainScreen(uiState = sampleMainUiState)
            }
        }
        // Saved to app/src/test/screenshots/<package>.<class>.<method>.png
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun mainScreenSelection() {
        composeRule.setContent {
            BekuTheme(dynamicColor = false) {
                MainScreen(uiState = sampleSelectionUiState)
            }
        }
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun mainScreenSearch() {
        composeRule.setContent {
            BekuTheme(dynamicColor = false) {
                MainScreen(uiState = sampleSearchUiState)
            }
        }
        composeRule.onRoot().captureRoboImage()
    }
}
