package com.flashbulb.liquidglass.data

enum class BoothMode(
    val id: String,
    val label: String,
    val shotCount: Int,
    val subtitle: String
) {
    SINGLE("single", "Single", 1, "One classic print"),
    DUO("duo", "Duo Strip", 2, "Two-frame vertical strip"),
    STRIP4("strip4", "4-Shot Strip", 4, "Classic booth strip"),
    GRID("grid", "2×2 Grid", 4, "Square four-up collage")
}

enum class FrameStyle(
    val id: String,
    val label: String
) {
    GLASS("glass", "Liquid Glass"),
    CREAM("cream", "Polaroid"),
    OBSIDIAN("obsidian", "Obsidian"),
    WARM_FILM("warm_film", "Warm Film"),
    NONE("none", "Borderless")
}

enum class AspectPreset(
    val id: String,
    val label: String,
    val widthRatio: Float,
    val heightRatio: Float
) {
    PORTRAIT_3_4("3:4", "3:4", 3f, 4f),
    PORTRAIT_4_5("4:5", "4:5", 4f, 5f),
    SQUARE_1_1("1:1", "1:1", 1f, 1f),
    TALL_9_16("9:16", "9:16", 9f, 16f)
}

enum class FlashOption(val label: String) {
    OFF("Off"),
    SCREEN("Screen"),
    AUTO("Auto"),
    ON("On")
}

enum class BoothPhase {
    READY,
    COUNTDOWN,
    FLASH,
    PROCESSING
}

data class PrintItem(
    val id: String,
    val filePath: String,
    val createdAt: Long,
    val filterId: String,
    val modeId: String,
    val frameId: String,
    val isFavorite: Boolean = false,
    val shotCount: Int = 1,
    val width: Int = 0,
    val height: Int = 0
)
