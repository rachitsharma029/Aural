package app.aural.music.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import app.aural.music.model.AppIconStyle

/**
 * Safely switches the launcher app icon via activity-alias components.
 * Always keeps MainActivity as the default BLACK icon so updating over existing
 * installs never breaks the user's home screen shortcut.
 */
object AppIconManager {

    fun applyIcon(context: Context, style: AppIconStyle) {
        val pm = context.packageManager
        val pkg = context.packageName
        val targetName = ComponentName(pkg, style.componentClass)

        // Enable target component first so the launcher always sees at least one active icon
        runCatching {
            pm.setComponentEnabledSetting(
                targetName,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
        }

        // Disable all other launcher icon aliases / default entry
        for (other in AppIconStyle.entries) {
            if (other == style) continue
            runCatching {
                pm.setComponentEnabledSetting(
                    ComponentName(pkg, other.componentClass),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }
}
