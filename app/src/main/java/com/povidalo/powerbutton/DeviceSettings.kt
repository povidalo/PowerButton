package com.povidalo.powerbutton

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * Resolves the best available settings screen for OEM-specific "keep running"
 * options.
 *
 * On ColorOS / OxygenOS / realme UI the per-app power page and the auto-launch
 * list live in OPLUS packages whose activities are usually protected by
 * `oplus.permission.OPLUS_COMPONENT_SAFE`, which third-party apps cannot hold.
 * We still attempt those deep links (they work on some builds), but always fall
 * back to a reachable standard screen:
 *
 *  - background activity -> App info (contains "Battery usage")
 *  - auto launch         -> Apps settings (contains the "Auto launch" row)
 */
object DeviceSettings {

    private const val PKG_OPLUS_BATTERY = "com.oplus.battery"
    private const val PKG_COLOROS_SAFECENTER = "com.coloros.safecenter"
    private const val PKG_OPPO_SAFE = "com.oppo.safe"

    /** True on OPPO / OnePlus / realme or any device running the ColorOS stack. */
    fun isColorOs(context: Context): Boolean {
        val brand = (Build.BRAND + " " + Build.MANUFACTURER).lowercase()
        if (brand.contains("oppo") || brand.contains("oneplus") || brand.contains("realme")) {
            return true
        }
        return isInstalled(context, PKG_OPLUS_BATTERY) &&
            (isInstalled(context, PKG_COLOROS_SAFECENTER) || isInstalled(context, PKG_OPPO_SAFE))
    }

    /** Opens the closest screen to "Allow background activity". */
    fun openBackgroundActivity(context: Context) {
        val pkg = context.packageName
        val attempts = listOf(
            componentIntent(
                "com.oplus.battery",
                "com.oplus.powermanager.fuelgaue.PowerControlActivity",
                pkg
            ),
            componentIntent(
                "com.oplus.battery",
                "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity",
                pkg
            ),
            componentIntent(
                "com.coloros.oppoguardelf",
                "com.coloros.powermanager.fuelgaue.PowerUsageModelActivity",
                pkg
            )
        )
        if (startFirst(context, attempts)) return
        start(context, appInfoIntent(context))
    }

    /** Opens the closest screen to "Allow auto launch". */
    fun openAutoLaunch(context: Context) {
        val attempts = listOf(
            plainIntent("com.oplus.battery", "com.oplus.startupapp.view.StartupAppListActivity"),
            plainIntent(
                "com.oplus.battery",
                "com.oplus.battery.permission.startup.StartupAppListActivity"
            ),
            plainIntent(
                "com.coloros.safecenter",
                "com.coloros.safecenter.permission.startup.StartupAppListActivity"
            ),
            plainIntent(
                "com.coloros.safecenter",
                "com.coloros.safecenter.startupapp.StartupAppListActivity"
            ),
            plainIntent(
                "com.oppo.safe",
                "com.oppo.safe.permission.startup.StartupAppListActivity"
            ),
            plainIntent(
                "com.oneplus.security",
                "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity"
            ),
            actionIntent("com.android.settings.action.BACKGROUND_OPTIMIZE")
        )
        if (startFirst(context, attempts)) return
        // On ColorOS the "Auto launch" list is a signature-protected activity, so
        // open Settings where the user can reach Apps -> Auto launch.
        if (isColorOs(context)) {
            start(context, Intent(Settings.ACTION_SETTINGS))
        } else {
            start(context, appInfoIntent(context))
        }
    }

    fun openBatteryOptimizationList(context: Context) {
        start(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }

    fun appInfoIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        )

    private fun componentIntent(pkg: String, activity: String, appPackage: String): Intent =
        Intent().apply {
            component = ComponentName(pkg, activity)
            putExtra("android.intent.extra.PACKAGE_NAME", appPackage)
            putExtra("pkg_name", appPackage)
        }

    private fun plainIntent(pkg: String, activity: String): Intent =
        Intent().apply { component = ComponentName(pkg, activity) }

    private fun actionIntent(action: String): Intent =
        Intent().apply { this.action = action }

    private fun startFirst(context: Context, intents: List<Intent>): Boolean {
        for (intent in intents) {
            if (start(context, intent)) return true
        }
        return false
    }

    private fun start(context: Context, intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            // Activity missing, not exported, or protected by an OEM permission.
            false
        }
    }

    private fun isInstalled(context: Context, pkg: String): Boolean = try {
        context.packageManager.getPackageInfo(pkg, 0)
        true
    } catch (e: Exception) {
        false
    }
}