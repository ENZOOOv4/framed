package com.example.data

import androidx.annotation.DrawableRes
import androidx.room.Embedded
import com.example.R

enum class AspectRatioOption(val label: String, val ratio: Float) {
    RATIO_3_4("3:4", 3f / 4f),
    RATIO_4_5("4:5", 4f / 5f),
    RATIO_1_1("1:1", 1f),
    RATIO_9_16("9:16", 9f / 16f)
}

enum class GridMode(val label: String) {
    OFF("Off"),
    THIRDS("3×3"),
    GOLDEN("Golden"),
    CROSS("Cross")
}

enum class FlashModeOption(val label: String) {
    OFF("Off"),
    AUTO("Auto"),
    ON("On")
}

enum class BorderStyle(val label: String) {
    PLAIN("Plain"),
    WHITE("White"),
    PAPER("Paper"),
    BLACK("Black"),
    NEGATIVE("Negative"),
    SPECS("Specs")
}

enum class DateStampStyle(val label: String) {
    OFF("Off"),
    ORANGE("Classic '98"),
    AMBER("Warm Amber"),
    MONO("Clean Mono")
}

enum class LightLeakStyle(val label: String) {
    OFF("Off"),
    AMBER("Amber Edge"),
    CRIMSON("Red Burn"),
    SUNSET("Golden Leak")
}

enum class SplitTonePreset(val label: String, val shadowTint: Long, val highlightTint: Long) {
    NONE("Neutral", 0x00000000L, 0x00000000L),
    TEAL_ORANGE("Teal / Gold", 0xFF1A4B5C, 0xFFE8A455),
    COOL_CREAM("Slate / Cream", 0xFF283747, 0xFFF2DEC1),
    ROSE_SHADOW("Plum / Warm", 0xFF3E2733, 0xFFF5B88E),
    EMERALD_GOLD("Cine Green", 0xFF1E3A32, 0xFFDCC38B)
}

enum class FilmLook(
    val displayName: String,
    val stockCode: String,
    val tagline: String,
    val exposure: Float,
    val contrast: Float,
    val saturation: Float,
    val warmth: Float,
    val tint: Float,
    val fade: Float,
    val grain: Float,
    val halation: Float,
    val vignette: Float,
    val accentHex: Long
) {
    ORIGINAL(
        "Original", "RAW", "True sensor response",
        0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0xFFA8A59E
    ),
    PORTRA_400(
        "Portra 400", "P400", "Creamy skin & warm light",
        0.12f, 0.06f, -0.06f, 0.22f, 0.05f, 0.14f, 0.22f, 0.08f, 0.12f, 0xFFE8B88A
    ),
    GOLD_200(
        "Gold 200", "G200", "Golden afternoon nostalgia",
        0.08f, 0.14f, 0.16f, 0.34f, -0.02f, 0.08f, 0.28f, 0.10f, 0.18f, 0xFFE8A849
    ),
    CINESTILL_800T(
        "Cine 800T", "800T", "Tungsten night & halation",
        -0.05f, 0.18f, 0.10f, -0.28f, -0.06f, 0.10f, 0.32f, 0.58f, 0.24f, 0xFFD94B3D
    ),
    SUPERIA_400(
        "Superia 400", "S400", "Emerald shadows & punch",
        0.04f, 0.16f, 0.08f, -0.06f, -0.18f, 0.12f, 0.26f, 0.05f, 0.20f, 0xFF5FA38B
    ),
    TRIX_400(
        "Tri-X 400", "TX4", "Timeless high-contrast B&W",
        0.06f, 0.34f, -1.0f, 0f, 0f, 0.14f, 0.42f, 0f, 0.28f, 0xFFD8D5CE
    ),
    EKTACHROME(
        "Ektachrome", "E100", "Crisp slide blues & chrome",
        0.02f, 0.24f, 0.22f, -0.16f, 0.04f, 0.02f, 0.16f, 0.06f, 0.16f, 0xFF6BA6D6
    ),
    POLAROID_SX(
        "Instant SX", "SX70", "Soft lifted blacks & haze",
        0.10f, -0.10f, -0.14f, 0.18f, 0.10f, 0.30f, 0.20f, 0.18f, 0.32f, 0xFFCDBFA3
    ),
    NOIR_1600(
        "Noir 1600", "N16", "Moody cinema monochrome",
        -0.18f, 0.48f, -1.0f, 0f, 0f, 0.08f, 0.52f, 0f, 0.42f, 0xFF7D7B76
    ),
    WARM_LINEN(
        "Warm Linen", "L24", "Editorial muted pastels",
        0.16f, -0.06f, -0.22f, 0.20f, 0.08f, 0.24f, 0.14f, 0.12f, 0.10f, 0xFFDCC7B0
    )
}

data class EditRecipe(
    val filmLook: FilmLook = FilmLook.ORIGINAL,
    val lookIntensity: Float = 1.0f,
    val exposure: Float = 0f,         // -1.0 .. 1.0
    val contrast: Float = 0f,         // -1.0 .. 1.0
    val highlights: Float = 0f,       // -1.0 .. 1.0
    val shadows: Float = 0f,          // -1.0 .. 1.0
    val fade: Float = 0f,             // 0.0 .. 1.0
    val saturation: Float = 0f,       // -1.0 .. 1.0
    val warmth: Float = 0f,           // -1.0 .. 1.0
    val tint: Float = 0f,             // -1.0 .. 1.0
    val grain: Float = 0f,            // 0.0 .. 1.0
    val halation: Float = 0f,         // 0.0 .. 1.0
    val glow: Float = 0f,             // 0.0 .. 1.0
    val vignette: Float = 0f,         // 0.0 .. 1.0
    val dustScratches: Float = 0f,    // 0.0 .. 1.0
    val lightLeakStyle: LightLeakStyle = LightLeakStyle.OFF,
    val splitTonePreset: SplitTonePreset = SplitTonePreset.NONE,
    val splitToneStrength: Float = 0.35f,
    val borderStyle: BorderStyle = BorderStyle.PLAIN,
    val dateStampStyle: DateStampStyle = DateStampStyle.OFF,
    val cropAspect: AspectRatioOption = AspectRatioOption.RATIO_3_4,
    val specsCaption: String = ""
) {
    val isModified: Boolean
        get() = this != EditRecipe()
}

data class PhotoRecord(
    val id: Long = 0,
    val title: String,
    val filePath: String? = null,
    @DrawableRes val sampleResId: Int? = null,
    val capturedAtMillis: Long = System.currentTimeMillis(),
    val lensLabel: String = "24mm",
    val apertureLabel: String = "f/1.8",
    val shutterLabel: String = "1/125s",
    val isoValue: Int = 100,
    val evValue: Float = 0f,
    val isRaw: Boolean = false,
    val isFavorite: Boolean = false,
    @Embedded val recipe: EditRecipe = EditRecipe()
) {
    val specsSummary: String
        get() = "$lensLabel  $apertureLabel  $shutterLabel  ISO $isoValue"

    val hasEdits: Boolean
        get() = recipe.isModified
}

data class AutoFrameResult(
    val headline: String,
    val directionTip: String,
    val lightingNote: String,
    val boxLeft: Float,
    val boxTop: Float,
    val boxRight: Float,
    val boxBottom: Float,
    val recommendedAspect: AspectRatioOption,
    val recommendedZoom: Float,
    val recommendedEv: Float,
    val recommendedLook: FilmLook,
    val confidenceScore: Int
)

data class TargetFrameRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val isAiGenerated: Boolean = false,
    val label: String = "Custom Frame"
)

data class CameraSettings(
    val aspectRatio: AspectRatioOption = AspectRatioOption.RATIO_3_4,
    val gridMode: GridMode = GridMode.THIRDS,
    val flashMode: FlashModeOption = FlashModeOption.OFF,
    val filmLook: FilmLook = FilmLook.PORTRA_400,
    val isFrontCamera: Boolean = false,
    val rawEnabled: Boolean = false,
    val dateStampOnCapture: DateStampStyle = DateStampStyle.OFF,
    val evCompensation: Float = 0f,
    val isoValue: Int = 100,
    val shutterLabel: String = "1/125s",
    val whiteBalanceKelvin: Int = 5500,
    val zoomRatio: Float = 1.0f,
    val showHorizonLevel: Boolean = true
)

enum class PoseCategory(val label: String) {
    PORTRAIT("Portrait"),
    CAFE("Lifestyle"),
    FULL_BODY("Full Body"),
    MIRROR("Mirror"),
    TRAVEL("Travel"),
    DUO("Duo")
}

data class PoseGuide(
    val id: String,
    val name: String,
    val category: PoseCategory,
    val tip: String
)

object PoseCatalog {
    val allPoses: List<PoseGuide> = listOf(
        PoseGuide("p_shoulder", "Over Shoulder", PoseCategory.PORTRAIT, "Look back gently, chin slightly down"),
        PoseGuide("p_profile", "Side Profile", PoseCategory.PORTRAIT, "Align nose along upper-right third"),
        PoseGuide("p_close", "Editorial Close", PoseCategory.PORTRAIT, "Soft hand near jaw, eyes on lens"),
        PoseGuide("p_seated_tilt", "Window Light", PoseCategory.PORTRAIT, "Angle shoulders 45° toward light"),
        PoseGuide("c_latte", "Cafe Flatlay", PoseCategory.CAFE, "Place cup at lower-left intersection"),
        PoseGuide("c_table", "Across Table", PoseCategory.CAFE, "Rest elbows lightly, soft gaze off-frame"),
        PoseGuide("c_toast", "Hand Hold", PoseCategory.CAFE, "Frame glass with soft background bokeh"),
        PoseGuide("f_stride", "Walking Away", PoseCategory.FULL_BODY, "Mid-stride on center vertical line"),
        PoseGuide("f_lean", "Wall Lean", PoseCategory.FULL_BODY, "Cross ankles, weight on back foot"),
        PoseGuide("f_low", "Low Angle Hero", PoseCategory.FULL_BODY, "Tilt slightly upward for tall lines"),
        PoseGuide("f_sit", "Steps Seated", PoseCategory.FULL_BODY, "Stagger knees diagonally down stairs"),
        PoseGuide("m_classic", "Mirror Classic", PoseCategory.MIRROR, "Phone at chest height, tilted 10°"),
        PoseGuide("m_crop", "Fit Check", PoseCategory.MIRROR, "Keep feet near bottom frame edge"),
        PoseGuide("t_horizon", "Horizon Back", PoseCategory.TRAVEL, "Set horizon on lower third line"),
        PoseGuide("t_arch", "Arch Frame", PoseCategory.TRAVEL, "Center subject inside natural doorway"),
        PoseGuide("t_balcony", "Viewpoint Lean", PoseCategory.TRAVEL, "One arm along rail looking outward"),
        PoseGuide("d_walk", "Duo Stroll", PoseCategory.DUO, "Stagger shoulders slightly closer"),
        PoseGuide("d_laugh", "Candid Duo", PoseCategory.DUO, "Lean foreheads softly inward")
    )
}

object SamplePhotos {
    fun initialRecords(): List<PhotoRecord> = listOf(
        PhotoRecord(
            title = "Morning Cafe",
            sampleResId = R.drawable.img_sample_cafe_1798400667469,
            capturedAtMillis = System.currentTimeMillis() - 86_400_000L * 3,
            lensLabel = "28mm",
            apertureLabel = "f/1.8",
            shutterLabel = "1/250s",
            isoValue = 100,
            isRaw = true,
            isFavorite = true,
            recipe = EditRecipe(
                filmLook = FilmLook.PORTRA_400,
                borderStyle = BorderStyle.SPECS,
                specsCaption = "MARAIS · GOLDEN HOUR"
            )
        ),
        PhotoRecord(
            title = "Travertine Light",
            sampleResId = R.drawable.img_sample_architecture_1798400668520,
            capturedAtMillis = System.currentTimeMillis() - 86_400_000L * 2,
            lensLabel = "35mm",
            apertureLabel = "f/2.8",
            shutterLabel = "1/500s",
            isoValue = 80,
            isRaw = true,
            recipe = EditRecipe(
                filmLook = FilmLook.GOLD_200,
                borderStyle = BorderStyle.PAPER,
                grain = 0.2f
            )
        ),
        PhotoRecord(
            title = "Quiet Horizon",
            sampleResId = R.drawable.img_sample_coast_1798400668560,
            capturedAtMillis = System.currentTimeMillis() - 86_400_000L,
            lensLabel = "50mm",
            apertureLabel = "f/2.0",
            shutterLabel = "1/1000s",
            isoValue = 100,
            isFavorite = true,
            recipe = EditRecipe(
                filmLook = FilmLook.WARM_LINEN,
                borderStyle = BorderStyle.WHITE,
                dateStampStyle = DateStampStyle.AMBER
            )
        ),
        PhotoRecord(
            title = "Rain Alley",
            sampleResId = R.drawable.img_sample_night_1798400667520,
            capturedAtMillis = System.currentTimeMillis() - 3_600_000L * 5,
            lensLabel = "24mm",
            apertureLabel = "f/1.5",
            shutterLabel = "1/30s",
            isoValue = 800,
            isRaw = true,
            recipe = EditRecipe(
                filmLook = FilmLook.CINESTILL_800T,
                borderStyle = BorderStyle.NEGATIVE,
                halation = 0.65f,
                grain = 0.35f
            )
        )
    )
}
