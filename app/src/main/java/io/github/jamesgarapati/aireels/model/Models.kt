package io.github.jamesgarapati.aireels.model

import android.net.Uri

/** Anything that can be shown in a dropdown. */
interface Labeled {
    val label: String
}

enum class AspectRatio(override val label: String, val width: Int, val height: Int) : Labeled {
    REEL("9:16 Reel / Short", 1080, 1920),
    PORTRAIT("4:5 Portrait post", 1080, 1350),
    SQUARE("1:1 Square", 1080, 1080),
    LANDSCAPE("16:9 YouTube", 1920, 1080),
}

enum class Quality(override val label: String, val scale: Float) : Labeled {
    HD("720p (fastest)", 2f / 3f),
    FHD("1080p (best)", 1f),
}

enum class TargetLength(override val label: String, val seconds: Int?) : Labeled {
    AUTO("Auto (from pace)", null),
    S10("10 s", 10),
    S15("15 s", 15),
    S30("30 s", 30),
    S45("45 s", 45),
    S60("60 s", 60),
    S90("90 s", 90),
    FIT_MUSIC("Fit to music length", null),
}

enum class Pace(override val label: String, val photoSec: Float, val videoCapSec: Float) : Labeled {
    VERY_SLOW("Very slow", 5f, 10f),
    SLOW("Slow", 3.5f, 7f),
    NORMAL("Normal", 2.5f, 5f),
    FAST("Fast", 1.5f, 3f),
    HYPER("Hyper (quick cuts)", 0.8f, 1.6f),
}

enum class Filter(override val label: String) : Labeled {
    NONE("None"),
    WARM("Warm"),
    COOL("Cool"),
    GOLDEN("Golden hour"),
    VINTAGE("Vintage film"),
    VIVID("Vivid pop"),
    FADE("Faded matte"),
    BRIGHT("Bright & airy"),
    MOODY("Moody dark"),
    BW("Black & white"),
    NOIR("Noir (high contrast)"),
    INVERT("Negative"),
}

enum class Motion(override val label: String) : Labeled {
    NONE("None (static)"),
    ZOOM_IN("Slow zoom in"),
    ZOOM_OUT("Slow zoom out"),
    PAN_LEFT("Pan left"),
    PAN_RIGHT("Pan right"),
    PUNCH("Punch zoom (fast)"),
    MIXED("Mixed (auto)"),
}

enum class Speed(override val label: String, val value: Float) : Labeled {
    X050("0.5× slow-mo", 0.5f),
    X075("0.75×", 0.75f),
    X100("1× normal", 1f),
    X125("1.25×", 1.25f),
    X150("1.5×", 1.5f),
    X200("2× fast", 2f),
}

enum class ClipAudio(override val label: String, val volume: Float) : Labeled {
    KEEP("Keep clip sound", 1f),
    LOWER("Lower clip sound (30%)", 0.3f),
    MUTE("Mute clips", 0f),
}

enum class MusicVolume(override val label: String, val volume: Float) : Labeled {
    V100("Music 100%", 1f),
    V70("Music 70%", 0.7f),
    V40("Music 40%", 0.4f),
    V20("Music 20% (background)", 0.2f),
}

enum class TextMode(override val label: String) : Labeled {
    PER_SCENE("One line per scene"),
    TITLE_ONLY("First line as title only"),
    TITLE_AND_CAPTIONS("Title + captions"),
    ALL("Same text on every scene"),
    NONE("No text"),
}

enum class TextPosition(override val label: String, val anchorY: Float) : Labeled {
    TOP("Top", 0.72f),
    UPPER("Upper third", 0.35f),
    CENTER("Center", 0f),
    LOWER("Lower third", -0.4f),
    BOTTOM("Bottom", -0.72f),
}

enum class TextSize(override val label: String, val px: Int) : Labeled {
    S("Small", 44),
    M("Medium", 64),
    L("Large", 88),
    XL("Extra large", 120),
}

enum class TextColor(override val label: String, val argb: Int) : Labeled {
    WHITE("White", 0xFFFFFFFF.toInt()),
    YELLOW("Yellow", 0xFFFFE04B.toInt()),
    BLACK("Black", 0xFF000000.toInt()),
    PINK("Pink", 0xFFFF4FA3.toInt()),
    CYAN("Cyan", 0xFF4FE3FF.toInt()),
    ORANGE("Orange", 0xFFFF9A3C.toInt()),
}

enum class TextBackground(override val label: String, val argb: Int?) : Labeled {
    NONE("No background", null),
    DARK("Dark box", 0xB0000000.toInt()),
    LIGHT("Light box", 0xD0FFFFFF.toInt()),
    BRAND("Purple box", 0xD07C4DFF.toInt()),
}

enum class TextWeight(override val label: String) : Labeled {
    BOLD("Bold"),
    REGULAR("Regular"),
    ITALIC("Italic"),
}

enum class Order(override val label: String) : Labeled {
    AS_ADDED("As added"),
    REVERSE("Reverse"),
    SHUFFLE("Shuffle"),
    PHOTOS_FIRST("Photos first"),
    VIDEOS_FIRST("Videos first"),
}

/** A style preset fills in the dropdowns; the user can still change any of them afterwards. */
enum class StylePreset(
    override val label: String,
    val pace: Pace,
    val filter: Filter,
    val motion: Motion,
    val speed: Speed,
    val textPosition: TextPosition,
    val textSize: TextSize,
    val textColor: TextColor,
    val textBackground: TextBackground,
    val textMode: TextMode,
) : Labeled {
    CINEMATIC("Cinematic", Pace.SLOW, Filter.MOODY, Motion.ZOOM_IN, Speed.X100,
        TextPosition.LOWER, TextSize.M, TextColor.WHITE, TextBackground.NONE, TextMode.TITLE_AND_CAPTIONS),
    VLOG("Daily vlog", Pace.NORMAL, Filter.WARM, Motion.MIXED, Speed.X100,
        TextPosition.BOTTOM, TextSize.M, TextColor.WHITE, TextBackground.DARK, TextMode.PER_SCENE),
    HYPE("Hype / energetic", Pace.HYPER, Filter.VIVID, Motion.PUNCH, Speed.X125,
        TextPosition.CENTER, TextSize.XL, TextColor.YELLOW, TextBackground.NONE, TextMode.PER_SCENE),
    TRAVEL("Travel", Pace.NORMAL, Filter.GOLDEN, Motion.MIXED, Speed.X100,
        TextPosition.TOP, TextSize.L, TextColor.WHITE, TextBackground.NONE, TextMode.TITLE_AND_CAPTIONS),
    RETRO("Retro film", Pace.NORMAL, Filter.VINTAGE, Motion.ZOOM_OUT, Speed.X100,
        TextPosition.BOTTOM, TextSize.M, TextColor.ORANGE, TextBackground.NONE, TextMode.PER_SCENE),
    NOIR("Noir drama", Pace.SLOW, Filter.NOIR, Motion.ZOOM_IN, Speed.X075,
        TextPosition.CENTER, TextSize.L, TextColor.WHITE, TextBackground.NONE, TextMode.TITLE_ONLY),
    ROMANTIC("Soft / romantic", Pace.SLOW, Filter.FADE, Motion.ZOOM_OUT, Speed.X075,
        TextPosition.CENTER, TextSize.M, TextColor.PINK, TextBackground.NONE, TextMode.PER_SCENE),
    MINIMAL("Clean minimal", Pace.NORMAL, Filter.BRIGHT, Motion.NONE, Speed.X100,
        TextPosition.BOTTOM, TextSize.S, TextColor.BLACK, TextBackground.LIGHT, TextMode.PER_SCENE),
    DREAMY("Slow-mo dreamy", Pace.VERY_SLOW, Filter.COOL, Motion.ZOOM_IN, Speed.X050,
        TextPosition.CENTER, TextSize.M, TextColor.WHITE, TextBackground.NONE, TextMode.TITLE_ONLY),
    PROMO("Product promo", Pace.FAST, Filter.BRIGHT, Motion.PUNCH, Speed.X100,
        TextPosition.UPPER, TextSize.L, TextColor.WHITE, TextBackground.BRAND, TextMode.PER_SCENE),
    TUTORIAL("Tutorial / steps", Pace.SLOW, Filter.NONE, Motion.NONE, Speed.X100,
        TextPosition.TOP, TextSize.M, TextColor.WHITE, TextBackground.DARK, TextMode.PER_SCENE),
}

data class Scene(
    val id: Long,
    val uri: Uri,
    val mimeType: String,
    val isVideo: Boolean,
    /** Natural length of a video in ms; 0 for photos. */
    val durationMs: Long,
    val trimStartMs: Long = 0,
    val trimEndMs: Long = durationMs,
    /** Optional text for this scene only; overrides the text mode. */
    val captionOverride: String? = null,
) {
    val trimmedMs: Long get() = (trimEndMs - trimStartMs).coerceAtLeast(0)
}

data class ReelSettings(
    val style: StylePreset = StylePreset.VLOG,
    val aspect: AspectRatio = AspectRatio.REEL,
    val quality: Quality = Quality.HD,
    val length: TargetLength = TargetLength.AUTO,
    val pace: Pace = StylePreset.VLOG.pace,
    val filter: Filter = StylePreset.VLOG.filter,
    val motion: Motion = StylePreset.VLOG.motion,
    val speed: Speed = StylePreset.VLOG.speed,
    val clipAudio: ClipAudio = ClipAudio.KEEP,
    val musicVolume: MusicVolume = MusicVolume.V70,
    val textMode: TextMode = StylePreset.VLOG.textMode,
    val textPosition: TextPosition = StylePreset.VLOG.textPosition,
    val textSize: TextSize = StylePreset.VLOG.textSize,
    val textColor: TextColor = StylePreset.VLOG.textColor,
    val textBackground: TextBackground = StylePreset.VLOG.textBackground,
    val textWeight: TextWeight = TextWeight.BOLD,
    val order: Order = Order.AS_ADDED,
) {
    fun withStyle(p: StylePreset) = copy(
        style = p,
        pace = p.pace,
        filter = p.filter,
        motion = p.motion,
        speed = p.speed,
        textMode = p.textMode,
        textPosition = p.textPosition,
        textSize = p.textSize,
        textColor = p.textColor,
        textBackground = p.textBackground,
    )
}
