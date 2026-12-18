package com.solosystem.app.theme

enum class AppThemeId(
    val storageKey: String,
    val titleEn: String,
    val titleFa: String,
    val subtitleFa: String
) {
    PURE_GLASS(
        storageKey = "pure_glass",
        titleEn = "Pure Glass",
        titleFa = "شیشه خالص",
        subtitleFa = "شیشه‌مات مینیمال و شفاف با نور نرم"
    ),
    GALAXY_GLASS(
        storageKey = "galaxy_glass",
        titleEn = "Galaxy Glass",
        titleFa = "شیشه کهکشانی",
        subtitleFa = "پنل‌های نیمه‌شفاف با نورپردازی آبی و بنفش"
    ),
    MIDNIGHT_GALAXY(
        storageKey = "midnight_galaxy",
        titleEn = "Midnight Galaxy",
        titleFa = "کهکشان نیمه‌شب",
        subtitleFa = "تاریک سرمه‌ای عمیق با ستاره‌های ظریف و نور آبی"
    );

    companion object {
        fun fromKey(key: String?): AppThemeId {
            return entries.firstOrNull { it.storageKey == key } ?: MIDNIGHT_GALAXY
        }
    }
}
