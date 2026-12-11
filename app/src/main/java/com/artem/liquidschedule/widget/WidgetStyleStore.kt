package com.artem.liquidschedule.widget

import android.content.Context
import android.graphics.Color
import androidx.core.content.edit

enum class GlassPreset(
    val title: String,
    val baseHex: String,
    val glowStartHex: String,
    val glowEndHex: String,
    val highlightAlpha: Int
) {
    FROSTED_DARK("Frosted Dark", "#111622", "#38BDF8", "#818CF8", 48),
    AURORA_GLASS("Aurora Glass", "#0D1B2A", "#10B981", "#3B82F6", 62),
    NEON_PRISM("Neon Prism", "#1A1025", "#EC4899", "#8B5CF6", 70),
    CLEAR_MIST("Clear Mist", "#1E293B", "#F8FAFC", "#94A3B8", 85)
}

enum class WidgetAlignMode {
    LEFT,
    CENTER
}

data class LiquidCustomConfig(
    val preset: GlassPreset = GlassPreset.AURORA_GLASS,
    val glassAlpha: Float = 0.78f,
    val cornerRadiusPx: Float = 72f,
    val highlightAlpha: Int = 60,
    val glowIntensity: Float = 0.35f,
    val bgPhotoPath: String? = null,
    val bgPhotoDimAlpha: Float = 0.45f,
    val badgePhotoSizeDp: Int = 48,
    val badgeCornerRatio: Float = 0.24f,
    val preserveBadgeAspect: Boolean = true,
    val alignMode: WidgetAlignMode = WidgetAlignMode.LEFT,
    val titleSizeSp: Int = 17,
    val subtitleSizeSp: Int = 12,
    val showStatusTag: Boolean = true,
    val showSubtitle: Boolean = true,
    val showProgressBar: Boolean = false,
    val lessonAccentHex: String = "#38BDF8",
    val breakAccentHex: String = "#34D399",
    val restAccentHex: String = "#C084FC"
)

object WidgetStyleStore {
    private const val PREFS = "liquid_widget_custom_style_v2"

    fun load(context: Context): LiquidCustomConfig {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val presetName = p.getString("preset", GlassPreset.AURORA_GLASS.name) ?: GlassPreset.AURORA_GLASS.name
        val alignName = p.getString("alignMode", WidgetAlignMode.LEFT.name) ?: WidgetAlignMode.LEFT.name

        return LiquidCustomConfig(
            preset = runCatching { GlassPreset.valueOf(presetName) }.getOrDefault(GlassPreset.AURORA_GLASS),
            glassAlpha = p.getFloat("glassAlpha", 0.78f).coerceIn(0.15f, 1f),
            cornerRadiusPx = p.getFloat("cornerRadiusPx", 72f).coerceIn(0f, 140f),
            highlightAlpha = p.getInt("highlightAlpha", 60).coerceIn(0, 180),
            glowIntensity = p.getFloat("glowIntensity", 0.35f).coerceIn(0f, 1f),
            bgPhotoPath = p.getString("bgPhotoPath", null),
            bgPhotoDimAlpha = p.getFloat("bgPhotoDimAlpha", 0.45f).coerceIn(0f, 0.9f),
            badgePhotoSizeDp = p.getInt("badgePhotoSizeDp", 48).coerceIn(24, 96),
            badgeCornerRatio = p.getFloat("badgeCornerRatio", 0.24f).coerceIn(0f, 0.5f),
            preserveBadgeAspect = p.getBoolean("preserveBadgeAspect", true),
            alignMode = runCatching { WidgetAlignMode.valueOf(alignName) }.getOrDefault(WidgetAlignMode.LEFT),
            titleSizeSp = p.getInt("titleSizeSp", 17).coerceIn(13, 26),
            subtitleSizeSp = p.getInt("subtitleSizeSp", 12).coerceIn(10, 20),
            showStatusTag = p.getBoolean("showStatusTag", true),
            showSubtitle = p.getBoolean("showSubtitle", true),
            showProgressBar = p.getBoolean("showProgressBar", false),
            lessonAccentHex = p.getString("lessonAccentHex", "#38BDF8") ?: "#38BDF8",
            breakAccentHex = p.getString("breakAccentHex", "#34D399") ?: "#34D399",
            restAccentHex = p.getString("restAccentHex", "#C084FC") ?: "#C084FC"
        )
    }

    fun save(context: Context, cfg: LiquidCustomConfig) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            putString("preset", cfg.preset.name)
            putFloat("glassAlpha", cfg.glassAlpha)
            putFloat("cornerRadiusPx", cfg.cornerRadiusPx)
            putInt("highlightAlpha", cfg.highlightAlpha)
            putFloat("glowIntensity", cfg.glowIntensity)
            putString("bgPhotoPath", cfg.bgPhotoPath)
            putFloat("bgPhotoDimAlpha", cfg.bgPhotoDimAlpha)
            putInt("badgePhotoSizeDp", cfg.badgePhotoSizeDp)
            putFloat("badgeCornerRatio", cfg.badgeCornerRatio)
            putBoolean("preserveBadgeAspect", cfg.preserveBadgeAspect)
            putString("alignMode", cfg.alignMode.name)
            putInt("titleSizeSp", cfg.titleSizeSp)
            putInt("subtitleSizeSp", cfg.subtitleSizeSp)
            putBoolean("showStatusTag", cfg.showStatusTag)
            putBoolean("showSubtitle", cfg.showSubtitle)
            putBoolean("showProgressBar", cfg.showProgressBar)
            putString("lessonAccentHex", cfg.lessonAccentHex)
            putString("breakAccentHex", cfg.breakAccentHex)
            putString("restAccentHex", cfg.restAccentHex)
        }
    }

    fun applyAlpha(hex: String, alpha: Float, fallback: Int = Color.BLACK): Int {
        val base = WidgetBitmapFactory.parseColorSafe(hex, fallback)
        val a = (alpha.coerceIn(0f, 1f) * 255).toInt()
        return Color.argb(a, Color.red(base), Color.green(base), Color.blue(base))
    }
}
