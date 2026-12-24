package com.music.ochord

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * The home-screen icon choices. Each is an `<activity-alias>` in the manifest
 * carrying the launcher intent filter; exactly one is enabled at a time.
 *
 * [previewRes] points to a crisp 256×256 PNG in `drawable-nodpi` so Compose
 * renders the exact uploaded icon shape inside Settings → Appearance → App icon.
 */
enum class AppIcon(val alias: String, val iconRes: Int, val labelRes: Int, val previewRes: Int) {
    Default("LauncherDefault", R.mipmap.ic_custom_red_white, R.string.app_icon_red_white, R.drawable.ic_icon_preview_red_white),
    WhiteRed("LauncherWhiteRed", R.mipmap.ic_custom_white_red, R.string.app_icon_white_red, R.drawable.ic_icon_preview_white_red),
    RoyalBlue("LauncherRoyalBlue", R.mipmap.ic_custom_royal_blue, R.string.app_icon_royal_blue, R.drawable.ic_icon_preview_royal_blue),
    DarkRed("LauncherDarkRed", R.mipmap.ic_custom_dark_red, R.string.app_icon_dark_red, R.drawable.ic_icon_preview_dark_red),
    NavySilver("LauncherNavySilver", R.mipmap.ic_custom_navy_silver, R.string.app_icon_navy_silver, R.drawable.ic_icon_preview_navy_silver),
    DarkSilver("LauncherDarkSilver", R.mipmap.ic_custom_dark_silver, R.string.app_icon_dark_silver, R.drawable.ic_icon_preview_dark_silver),
    PurpleGlow("LauncherPurpleGlow", R.mipmap.ic_custom_purple_glow, R.string.app_icon_purple_glow, R.drawable.ic_icon_preview_purple_glow),
    BlueGlow("LauncherBlueGlow", R.mipmap.ic_custom_blue_glow, R.string.app_icon_blue_glow, R.drawable.ic_icon_preview_blue_glow),
    CircleDark("LauncherCircleDark", R.mipmap.ic_custom_circle_dark, R.string.app_icon_circle_dark, R.drawable.ic_icon_preview_circle_dark),
    CircleBlue("LauncherCircleBlue", R.mipmap.ic_custom_circle_blue, R.string.app_icon_circle_blue, R.drawable.ic_icon_preview_circle_blue),
    CircleRed("LauncherCircleRed", R.mipmap.ic_custom_circle_red, R.string.app_icon_circle_red, R.drawable.ic_icon_preview_circle_red),
    EmberGlow("LauncherEmberGlow", R.mipmap.ic_custom_ember_glow, R.string.app_icon_ember_glow, R.drawable.ic_icon_preview_ember_glow),
    TealGlow("LauncherTealGlow", R.mipmap.ic_custom_teal_glow, R.string.app_icon_teal_glow, R.drawable.ic_icon_preview_teal_glow),
    GreenGlow("LauncherGreenGlow", R.mipmap.ic_custom_green_glow, R.string.app_icon_green_glow, R.drawable.ic_icon_preview_green_glow),
    LimeGlow("LauncherLimeGlow", R.mipmap.ic_custom_lime_glow, R.string.app_icon_lime_glow, R.drawable.ic_icon_preview_lime_glow),
    AppleGlassPrism("LauncherAppleGlassPrism", R.mipmap.ic_custom_apple_glass_prism, R.string.app_icon_apple_glass_prism, R.drawable.ic_icon_preview_apple_glass_prism),
    AppleWhiteBlack("LauncherAppleWhiteBlack", R.mipmap.ic_custom_apple_white_black, R.string.app_icon_apple_white_black, R.drawable.ic_icon_preview_apple_white_black),
    AppleDarkPink("LauncherAppleDarkPink", R.mipmap.ic_custom_apple_dark_pink, R.string.app_icon_apple_dark_pink, R.drawable.ic_icon_preview_apple_dark_pink),
    AppleRedGlass("LauncherAppleRedGlass", R.mipmap.ic_custom_apple_red_glass, R.string.app_icon_apple_red_glass, R.drawable.ic_icon_preview_apple_red_glass);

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
