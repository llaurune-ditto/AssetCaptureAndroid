package live.ditto.assetcapture

import androidx.compose.ui.graphics.Color

enum class Condition(val label: String, val color: Color) {
    USABLE("Usable",      Color(0xFF34C759)),
    REPAIRABLE("Repairable", Color(0xFFFF9500)),
    SCRAP("Scrap",        Color(0xFFFF3B30));

    companion object {
        val all get() = entries.toList()
    }
}

object AppColors {
    val accent = Color(0xFF007AFF)
}
