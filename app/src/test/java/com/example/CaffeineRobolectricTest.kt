package com.example

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.service.CaffeineKeepAwakeService
import com.example.service.CaffeineStateHolder
import com.example.system.LauncherVisibilityManager
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CaffeineRobolectricTest {

    @After
    fun tearDown() {
        CaffeineStateHolder.markInactive()
    }

    @Test
    fun `state holder tracks indefinite and timed activation`() {
        assertFalse(CaffeineStateHolder.isActive)

        CaffeineStateHolder.markActive(
            dimDisplayMode = false,
            timeoutMinutes = 0,
            nowElapsedMs = 10_000L,
        )
        assertTrue(CaffeineStateHolder.isActive)
        assertEquals(10_000L, CaffeineStateHolder.state.value.activatedAtElapsedMs)
        assertNull(CaffeineStateHolder.state.value.expiresAtElapsedMs)

        CaffeineStateHolder.markActive(
            dimDisplayMode = true,
            timeoutMinutes = 15,
            nowElapsedMs = 20_000L,
        )
        assertTrue(CaffeineStateHolder.state.value.dimDisplayMode)
        assertEquals(20_000L + 15 * 60_000L, CaffeineStateHolder.state.value.expiresAtElapsedMs)

        CaffeineStateHolder.markInactive()
        assertFalse(CaffeineStateHolder.isActive)
    }

    @Test
    fun `launcher visibility defaults to hidden and toggles cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(LauncherVisibilityManager.isLauncherIconHidden(context))

        LauncherVisibilityManager.setLauncherIconHidden(context, hidden = false)
        assertFalse(LauncherVisibilityManager.isLauncherIconHidden(context))

        LauncherVisibilityManager.setLauncherIconHidden(context, hidden = true)
        assertTrue(LauncherVisibilityManager.isLauncherIconHidden(context))
    }

    @Test
    fun `keep awake service starts and stops cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val controller = Robolectric.buildService(
            CaffeineKeepAwakeService::class.java,
            Intent(context, CaffeineKeepAwakeService::class.java).apply {
                action = CaffeineKeepAwakeService.ACTION_START
            },
        ).create().startCommand(0, 1)

        assertNotNull(controller.get())

        controller.get().onStartCommand(
            Intent(context, CaffeineKeepAwakeService::class.java).apply {
                action = CaffeineKeepAwakeService.ACTION_STOP
            },
            0,
            2,
        )
        controller.destroy()
        assertFalse(CaffeineStateHolder.isActive)
    }
}
