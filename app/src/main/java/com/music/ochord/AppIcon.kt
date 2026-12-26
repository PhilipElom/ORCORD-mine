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
    LiquidGlassSilver("LauncherLiquidGlassSilver", R.mipmap.ic_custom_liquid_glass_silver, R.string.app_icon_liquid_glass_silver, R.drawable.ic_icon_preview_liquid_glass_silver),
    LiquidGlassObsidian("LauncherLiquidGlassObsidian", R.mipmap.ic_custom_liquid_glass_obsidian, R.string.app_icon_liquid_glass_obsidian, R.drawable.ic_icon_preview_liquid_glass_obsidian),
    LiquidGlassFrost("LauncherLiquidGlassFrost", R.mipmap.ic_custom_liquid_glass_frost, R.string.app_icon_liquid_glass_frost, R.drawable.ic_icon_preview_liquid_glass_frost),
    LiquidGlassRuby("LauncherLiquidGlassRuby", R.mipmap.ic_custom_liquid_glass_ruby, R.string.app_icon_liquid_glass_ruby, R.drawable.ic_icon_preview_liquid_glass_ruby),
    OchordBlack("LauncherOchordBlack", R.mipmap.ic_custom_ochord_black, R.string.app_icon_ochord_black, R.drawable.ic_icon_preview_ochord_black),
    OchordRed("LauncherOchordRed", R.mipmap.ic_custom_ochord_red, R.string.app_icon_ochord_red, R.drawable.ic_icon_preview_ochord_red),
    OchordYellow("LauncherOchordYellow", R.mipmap.ic_custom_ochord_yellow, R.string.app_icon_ochord_yellow, R.drawable.ic_icon_preview_ochord_yellow),
    OchordBlue("LauncherOchordBlue", R.mipmap.ic_custom_ochord_blue, R.string.app_icon_ochord_blue, R.drawable.ic_icon_preview_ochord_blue),
    OchordOrange("LauncherOchordOrange", R.mipmap.ic_custom_ochord_orange, R.string.app_icon_ochord_orange, R.drawable.ic_icon_preview_ochord_orange),
    OchordGreen("LauncherOchordGreen", R.mipmap.ic_custom_ochord_green, R.string.app_icon_ochord_green, R.drawable.ic_icon_preview_ochord_green),
    OchordPink("LauncherOchordPink", R.mipmap.ic_custom_ochord_pink, R.string.app_icon_ochord_pink, R.drawable.ic_icon_preview_ochord_pink),
    OchordPurple("LauncherOchordPurple", R.mipmap.ic_custom_ochord_purple, R.string.app_icon_ochord_purple, R.drawable.ic_icon_preview_ochord_purple),
    OchordNeonCyan("LauncherOchordNeonCyan", R.mipmap.ic_custom_ochord_neon_cyan, R.string.app_icon_ochord_neon_cyan, R.drawable.ic_icon_preview_ochord_neon_cyan),
    OchordNeonPink("LauncherOchordNeonPink", R.mipmap.ic_custom_ochord_neon_pink, R.string.app_icon_ochord_neon_pink, R.drawable.ic_icon_preview_ochord_neon_pink),
    OchordNeonPurple("LauncherOchordNeonPurple", R.mipmap.ic_custom_ochord_neon_purple, R.string.app_icon_ochord_neon_purple, R.drawable.ic_icon_preview_ochord_neon_purple),
    OchordNeonLime("LauncherOchordNeonLime", R.mipmap.ic_custom_ochord_neon_lime, R.string.app_icon_ochord_neon_lime, R.drawable.ic_icon_preview_ochord_neon_lime),
    // Official Apple Music-style icons placed at the very end of the picker.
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
