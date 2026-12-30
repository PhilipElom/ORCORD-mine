package com.music.ochord

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * The home-screen icon choices for OCHORD. Each is an `<activity-alias>` in
 * the manifest carrying the launcher intent filter; exactly one is enabled at
 * a time. Crimson Red is the default launcher icon.
 */
enum class AppIcon(val alias: String, val iconRes: Int, val labelRes: Int, val previewRes: Int) {
    Default("LauncherDefault", R.mipmap.ic_custom_ochord_red, R.string.app_icon_ochord_red, R.drawable.ic_icon_preview_ochord_red),
    Obsidian("LauncherOchordBlack", R.mipmap.ic_custom_ochord_black, R.string.app_icon_ochord_black, R.drawable.ic_icon_preview_ochord_black),
    Navy("LauncherOchordNavy", R.mipmap.ic_custom_ochord_navy, R.string.app_icon_ochord_navy, R.drawable.ic_icon_preview_ochord_navy),
    Forest("LauncherOchordGreen", R.mipmap.ic_custom_ochord_green, R.string.app_icon_ochord_green, R.drawable.ic_icon_preview_ochord_green),
    Olive("LauncherOchordOlive", R.mipmap.ic_custom_ochord_olive, R.string.app_icon_ochord_olive, R.drawable.ic_icon_preview_ochord_olive),
    Purple("LauncherOchordPurple", R.mipmap.ic_custom_ochord_purple, R.string.app_icon_ochord_purple, R.drawable.ic_icon_preview_ochord_purple),
    Amber("LauncherOchordAmber", R.mipmap.ic_custom_ochord_amber, R.string.app_icon_ochord_amber, R.drawable.ic_icon_preview_ochord_amber);

    private fun component(context: Context) =
        ComponentName(context.packageName, "com.music.ochord.$alias")

    companion object {
        fun current(context: Context): AppIcon {
            val pm = context.packageManager
            return entries.firstOrNull {
                pm.getComponentEnabledSetting(it.component(context)) ==
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } ?: Default
        }

        /** Enables [icon] before disabling the rest so there is never a moment with no launcher entry. */
        fun apply(context: Context, icon: AppIcon) {
            val pm = context.packageManager
            pm.setComponentEnabledSetting(
                icon.component(context),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
            entries.filter { it != icon }.forEach {
                pm.setComponentEnabledSetting(
                    it.component(context),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
    }
}
