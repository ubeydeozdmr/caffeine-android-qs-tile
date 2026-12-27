package com.example.tile

import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.R
import com.example.service.CaffeineKeepAwakeService
import com.example.service.CaffeineStateHolder

/**
 * Quick Settings Tile that toggles Caffeine keep-screen-awake mode in a single tap.
 *
 * Uses ACTIVE_TILE=true in AndroidManifest.xml so Android does not bind this service
 * unnecessarily when idle, minimizing memory and battery footprint.
 */
class CaffeineTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        syncTileVisuals(isActive = CaffeineStateHolder.isActive)
    }

    override fun onTileAdded() {
        super.onTileAdded()
        syncTileVisuals(isActive = CaffeineStateHolder.isActive)
    }

    override fun onTileRemoved() {
        super.onTileRemoved()
        // Never leave the screen stuck awake if the user removes the Quick Settings tile.
        if (CaffeineStateHolder.isActive) {
            CaffeineKeepAwakeService.stop(applicationContext)
        }
    }

    override fun onClick() {
        super.onClick()
        val currentlyActive = CaffeineStateHolder.isActive
        if (currentlyActive) {
            CaffeineKeepAwakeService.stop(applicationContext)
            syncTileVisuals(isActive = false)
        } else {
            val started = CaffeineKeepAwakeService.start(applicationContext)
            syncTileVisuals(isActive = started)
        }
    }

    private fun syncTileVisuals(isActive: Boolean) {
        val tile = qsTile ?: return
        val runtime = CaffeineStateHolder.state.value

        tile.state = if (isActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.tile_label)
        tile.icon = Icon.createWithResource(
            this,
            if (isActive) R.drawable.ic_qs_caffeine_on else R.drawable.ic_qs_caffeine_off,
        )
        tile.contentDescription = getString(
            if (isActive) {
                R.string.tile_content_description_active
            } else {
                R.string.tile_content_description_inactive
            },
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                !isActive -> getString(R.string.tile_subtitle_off)
                runtime.dimDisplayMode -> getString(R.string.tile_subtitle_awake_dim)
                else -> getString(R.string.tile_subtitle_awake)
            }
        }
        tile.updateTile()
    }

    companion object {
        fun requestTileSync(context: Context) {
            runCatching {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, CaffeineTileService::class.java),
                )
            }
        }
    }
}
