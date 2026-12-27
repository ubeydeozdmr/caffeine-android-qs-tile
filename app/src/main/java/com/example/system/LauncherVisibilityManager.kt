package com.example.system

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.R
import com.example.tile.CaffeineTileService

enum class TileAddStatus {
    IDLE,
    ADDED,
    ALREADY_ADDED,
    DISMISSED,
    MANUAL_REQUIRED,
    ERROR,
}

/**
 * Controls visibility of the app drawer launcher icon via the .LauncherAlias component
 * and provides native Android 13+ Quick Settings tile placement requests.
 */
object LauncherVisibilityManager {

    private const val LAUNCHER_ALIAS_CLASS = "com.example.LauncherAlias"

    private fun aliasComponent(context: Context): ComponentName =
        ComponentName(context.applicationContext, LAUNCHER_ALIAS_CLASS)

    fun isLauncherIconHidden(context: Context): Boolean {
        val state = context.applicationContext.packageManager.getComponentEnabledSetting(
            aliasComponent(context),
        )
        return state != PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    }

    fun setLauncherIconHidden(context: Context, hidden: Boolean) {
        val newState = if (hidden) {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        }
        context.applicationContext.packageManager.setComponentEnabledSetting(
            aliasComponent(context),
            newState,
            PackageManager.DONT_KILL_APP,
        )
    }

    fun supportsOneTapTilePlacement(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun requestAddQuickSettingsTile(
        context: Context,
        onResult: (TileAddStatus) -> Unit,
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            onResult(TileAddStatus.MANUAL_REQUIRED)
            return
        }

        val statusBarManager = context.getSystemService(StatusBarManager::class.java)
        if (statusBarManager == null) {
            onResult(TileAddStatus.MANUAL_REQUIRED)
            return
        }

        val tileComponent = ComponentName(context.applicationContext, CaffeineTileService::class.java)
        val icon = Icon.createWithResource(context, R.drawable.ic_qs_caffeine_on)
        val executor = ContextCompat.getMainExecutor(context)

        runCatching {
            statusBarManager.requestAddTileService(
                tileComponent,
                context.getString(R.string.tile_label),
                icon,
                executor,
            ) { resultCode ->
                val mapped = when (resultCode) {
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> TileAddStatus.ADDED
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                        TileAddStatus.ALREADY_ADDED
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> TileAddStatus.DISMISSED
                    else -> TileAddStatus.ERROR
                }
                onResult(mapped)
            }
        }.onFailure {
            onResult(TileAddStatus.ERROR)
        }
    }
}
