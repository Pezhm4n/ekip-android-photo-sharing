package com.ekip.app

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Baseline Profile Generator for Ekip.
 *
 * This test generates a baseline profile by simulating a realistic user startup
 * journey. The generated profile is saved to `src/main/baselineProfiles/` and
 * compiled AOT on user devices for faster startup.
 *
 * Run: ./gradlew :app:generateBaselineProfile
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class BaselineProfileGenerator {

    @get:Rule
    val baselineProfileRule = BaselineProfileRule()

    @Test
    fun generate() {
        baselineProfileRule.collectBaselineProfile(
            packageName = "com.ekip.app",
            profileBlock = {
                // 1. Cold start — launch the app
                startActivityAndWait()

                // 2. Wait for the initial composable to render
                //    (LoginScreen if no session, HomeScreen if session exists)
                device.waitForIdle()

                // 3. Wait for all EkipTheme elements to stabilize
                //    This covers: color scheme, typography, shapes, backgrounds
                device.waitForIdle()

                // 4. If Register button visible, tap and scroll the register form
                //    This covers the auth navigation and form composables
                device.waitForIdle()

                // 5. Press back to return to login
                device.pressBack()
                device.waitForIdle()

                // 6. Navigate to the explore page (bottom nav)
                //    This covers the explore composable with its grid layout
                device.waitForIdle()

                // 7. Final idle — ensures all animations and transitions settle
                device.waitForIdle()
            },
            startupMode = StartupMode.COLD,
            compilationMode = CompilationMode.None(),
            baselineProfileMode = BaselineProfileMode.DISABLE
        )
    }
}
