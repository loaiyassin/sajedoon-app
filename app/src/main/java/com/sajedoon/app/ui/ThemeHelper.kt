package com.sajedoon.app.ui

import android.content.Context
import android.graphics.Color
import android.util.TypedValue
import androidx.annotation.AttrRes
import androidx.annotation.StyleRes
import com.sajedoon.app.R

data class AppThemeOption(
    val index: Int,
    val nameAr: String,
    val nameEn: String,
    @StyleRes val styleRes: Int,
    val isLight: Boolean,
    val previewSurface: Int,
    val previewCard: Int,
    val previewAccent: Int
)

object ThemeHelper {
    val themes: List<AppThemeOption> = listOf(
        AppThemeOption(
            index = 0,
            nameAr = "الزمردي الكلاسيكي",
            nameEn = "Classic Emerald",
            styleRes = R.style.Theme_Sajedoon,
            isLight = false,
            previewSurface = Color.parseColor("#071A1C"),
            previewCard = Color.parseColor("#0F2B2E"),
            previewAccent = Color.parseColor("#D4AF37")
        ),
        AppThemeOption(
            index = 1,
            nameAr = "الأزرق الليلي",
            nameEn = "Midnight Navy",
            styleRes = R.style.Theme_Sajedoon_Navy,
            isLight = false,
            previewSurface = Color.parseColor("#0A1628"),
            previewCard = Color.parseColor("#132440"),
            previewAccent = Color.parseColor("#E0B85C")
        ),
        AppThemeOption(
            index = 2,
            nameAr = "الزيتوني الهادئ",
            nameEn = "Calm Olive",
            styleRes = R.style.Theme_Sajedoon_Olive,
            isLight = false,
            previewSurface = Color.parseColor("#131C14"),
            previewCard = Color.parseColor("#1E2C20"),
            previewAccent = Color.parseColor("#D4AF37")
        ),
        AppThemeOption(
            index = 3,
            nameAr = "الفحمي الأنيق",
            nameEn = "Obsidian Dark",
            styleRes = R.style.Theme_Sajedoon_Charcoal,
            isLight = false,
            previewSurface = Color.parseColor("#121316"),
            previewCard = Color.parseColor("#1C1E24"),
            previewAccent = Color.parseColor("#E0BC64")
        ),
        AppThemeOption(
            index = 4,
            nameAr = "الرملي الفاتح",
            nameEn = "Warm Light",
            styleRes = R.style.Theme_Sajedoon_Light,
            isLight = true,
            previewSurface = Color.parseColor("#F5F0E6"),
            previewCard = Color.parseColor("#FFFFFF"),
            previewAccent = Color.parseColor("#0F5C52")
        )
    )

    fun optionFor(index: Int): AppThemeOption =
        themes[index.coerceIn(0, themes.lastIndex)]

    fun resolveAttrColor(context: Context, @AttrRes attr: Int): Int {
        val tv = TypedValue()
        context.theme.resolveAttribute(attr, tv, true)
        return tv.data
    }
}
