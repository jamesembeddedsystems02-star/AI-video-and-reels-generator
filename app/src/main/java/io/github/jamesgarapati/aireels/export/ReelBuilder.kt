package io.github.jamesgarapati.aireels.export

import android.graphics.Matrix
import android.graphics.Typeface
import android.net.Uri
import android.text.SpannableString
import android.text.Spanned
import android.text.style.AbsoluteSizeSpan
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.RgbFilter
import androidx.media3.effect.SpeedChangeEffect
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.effect.TextOverlay
import androidx.media3.effect.TextureOverlay
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import com.google.common.collect.ImmutableList
import io.github.jamesgarapati.aireels.model.ClipAudio
import io.github.jamesgarapati.aireels.model.Filter
import io.github.jamesgarapati.aireels.model.Motion
import io.github.jamesgarapati.aireels.model.Order
import io.github.jamesgarapati.aireels.model.ReelSettings
import io.github.jamesgarapati.aireels.model.Scene
import io.github.jamesgarapati.aireels.model.TargetLength
import io.github.jamesgarapati.aireels.model.TextMode
import io.github.jamesgarapati.aireels.model.TextWeight
import kotlin.math.roundToInt
import kotlin.random.Random

/** One scene after planning: what to take from the source and how long it lasts in the reel. */
data class PlannedScene(
    val scene: Scene,
    /** Source time used from a video (ms); for photos equals [outputMs]. */
    val sourceMs: Long,
    /** Length in the finished reel (ms). */
    val outputMs: Long,
    val caption: String?,
    val motion: Motion,
)

/**
 * Turns scenes + text + music + dropdown settings into a Media3 [Composition].
 * Everything here runs on the device; nothing is uploaded.
 */
object ReelBuilder {

    fun outputSize(s: ReelSettings): Pair<Int, Int> {
        fun even(v: Float) = (v.roundToInt() / 2) * 2
        return even(s.aspect.width * s.quality.scale) to even(s.aspect.height * s.quality.scale)
    }

    fun plan(
        scenes: List<Scene>,
        text: String,
        musicDurationMs: Long?,
        s: ReelSettings,
        seed: Long,
    ): List<PlannedScene> {
        if (scenes.isEmpty()) return emptyList()
        val ordered = when (s.order) {
            Order.AS_ADDED -> scenes
            Order.REVERSE -> scenes.reversed()
            Order.SHUFFLE -> scenes.shuffled(Random(seed))
            Order.PHOTOS_FIRST -> scenes.sortedBy { it.isVideo }
            Order.VIDEOS_FIRST -> scenes.sortedBy { !it.isVideo }
        }
        val speed = s.speed.value

        // Natural plan from the pace.
        val baseSource = ordered.map { sc ->
            if (sc.isVideo) minOf(sc.trimmedMs, (s.pace.videoCapSec * 1000).toLong()).coerceAtLeast(300)
            else (s.pace.photoSec * 1000).toLong()
        }
        val baseOutput = ordered.mapIndexed { i, sc ->
            if (sc.isVideo) (baseSource[i] / speed).toLong() else baseSource[i]
        }
        val target: Long? = when (s.length) {
            TargetLength.AUTO -> null
            TargetLength.FIT_MUSIC -> musicDurationMs
            else -> s.length.seconds!! * 1000L
        }
        val scale = target?.let { it.toDouble() / baseOutput.sum().coerceAtLeast(1) } ?: 1.0

        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val mixed = listOf(Motion.ZOOM_IN, Motion.PAN_LEFT, Motion.ZOOM_OUT, Motion.PAN_RIGHT)

        return ordered.mapIndexed { i, sc ->
            val sourceMs: Long
            val outputMs: Long
            if (sc.isVideo) {
                sourceMs = (baseSource[i] * scale).toLong().coerceIn(300, sc.trimmedMs.coerceAtLeast(300))
                outputMs = (sourceMs / speed).toLong()
            } else {
                sourceMs = (baseSource[i] * scale).toLong().coerceAtLeast(500)
                outputMs = sourceMs
            }
            val caption = sc.captionOverride?.takeIf { it.isNotBlank() } ?: when (s.textMode) {
                TextMode.NONE -> null
                TextMode.PER_SCENE -> lines.getOrNull(i)
                TextMode.TITLE_ONLY -> if (i == 0) lines.firstOrNull() else null
                TextMode.TITLE_AND_CAPTIONS -> lines.getOrNull(i)
                TextMode.ALL -> lines.joinToString("\n").ifEmpty { null }
            }
            val motion = if (s.motion == Motion.MIXED) mixed[i % mixed.size] else s.motion
            PlannedScene(sc, sourceMs, outputMs, caption, motion)
        }
    }

    fun build(
        planned: List<PlannedScene>,
        music: Uri?,
        s: ReelSettings,
    ): Composition {
        require(planned.isNotEmpty()) { "Add at least one photo or video" }
        val (w, h) = outputSize(s)
        val textScale = w / 1080f
        val speed = s.speed.value

        val items = planned.mapIndexed { index, p ->
            val sc = p.scene
            val video = mutableListOf<Effect>()
            val audio = mutableListOf<AudioProcessor>()

            if (sc.isVideo && speed != 1f) {
                video += SpeedChangeEffect(speed)
                audio += SonicAudioProcessor().apply { setSpeed(speed); setPitch(1f) }
            }
            video += Presentation.createForWidthAndHeight(w, h, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)
            motionEffect(p.motion, p.outputMs * 1000)?.let { video += it }
            video += filterEffects(s.filter)
            p.caption?.let { cap ->
                val big = s.textMode == TextMode.TITLE_AND_CAPTIONS && index == 0
                video += OverlayEffect(ImmutableList.of<TextureOverlay>(textOverlay(cap, s, textScale, big)))
            }
            if (sc.isVideo && s.clipAudio == ClipAudio.LOWER) audio += volume(s.clipAudio.volume)

            val mediaItem = if (sc.isVideo) {
                MediaItem.Builder()
                    .setUri(sc.uri)
                    .setMimeType(sc.mimeType)
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(sc.trimStartMs)
                            .setEndPositionMs(sc.trimStartMs + p.sourceMs)
                            .build()
                    )
                    .build()
            } else {
                MediaItem.Builder()
                    .setUri(sc.uri)
                    .setMimeType(sc.mimeType)
                    .setImageDurationMs(p.outputMs)
                    .build()
            }
            EditedMediaItem.Builder(mediaItem)
                .setEffects(Effects(audio, video))
                .apply {
                    if (!sc.isVideo) setFrameRate(30)
                    if (sc.isVideo && s.clipAudio == ClipAudio.MUTE) setRemoveAudio(true)
                }
                .build()
        }

        val sequences = mutableListOf(EditedMediaItemSequence(items))
        if (music != null) {
            val musicItem = EditedMediaItem.Builder(MediaItem.fromUri(music))
                .setRemoveVideo(true)
                .setEffects(Effects(listOf(volume(s.musicVolume.volume)), emptyList()))
                .build()
            // Looping: short songs repeat; the reel ends when the scenes end.
            sequences += EditedMediaItemSequence(listOf(musicItem), /* isLooping= */ true)
        }
        return Composition.Builder(sequences)
            .experimentalSetForceAudioTrack(true)
            .build()
    }

    private fun volume(v: Float): ChannelMixingAudioProcessor = ChannelMixingAudioProcessor().apply {
        putChannelMixingMatrix(ChannelMixingMatrix(1, 1, floatArrayOf(v)))
        putChannelMixingMatrix(ChannelMixingMatrix(2, 2, floatArrayOf(v, 0f, 0f, v)))
    }

    /** Ken Burns style motion. Progress is measured from the first frame this scene sees. */
    private fun motionEffect(kind: Motion, durationUs: Long): MatrixTransformation? {
        if (kind == Motion.NONE || durationUs <= 0) return null
        var firstUs = Long.MIN_VALUE
        return MatrixTransformation { tUs ->
            if (firstUs == Long.MIN_VALUE) firstUs = tUs
            val p = ((tUs - firstUs).toFloat() / durationUs).coerceIn(0f, 1f)
            Matrix().apply {
                when (kind) {
                    Motion.ZOOM_IN -> (1f + 0.15f * p).let { postScale(it, it) }
                    Motion.ZOOM_OUT -> (1.15f - 0.15f * p).let { postScale(it, it) }
                    Motion.PAN_LEFT -> { postScale(1.2f, 1.2f); postTranslate(0.15f - 0.3f * p, 0f) }
                    Motion.PAN_RIGHT -> { postScale(1.2f, 1.2f); postTranslate(-0.15f + 0.3f * p, 0f) }
                    Motion.PUNCH -> {
                        // Quick pop in over the first 20%, then hold.
                        val k = (p / 0.2f).coerceAtMost(1f)
                        val sc = 1.25f - 0.17f * k
                        postScale(sc, sc)
                    }
                    else -> Unit
                }
            }
        }
    }

    private fun filterEffects(f: Filter): List<Effect> = when (f) {
        Filter.NONE -> emptyList()
        Filter.WARM -> listOf(rgb(1.12f, 1.03f, 0.85f))
        Filter.COOL -> listOf(rgb(0.88f, 1.0f, 1.12f))
        Filter.GOLDEN -> listOf(rgb(1.15f, 1.05f, 0.8f), saturation(15f))
        Filter.VINTAGE -> listOf(rgb(1.1f, 0.98f, 0.78f), Contrast(-0.12f), saturation(-15f))
        Filter.VIVID -> listOf(saturation(35f), Contrast(0.12f))
        Filter.FADE -> listOf(Contrast(-0.3f), Brightness(0.08f))
        Filter.BRIGHT -> listOf(Brightness(0.1f), Contrast(-0.06f))
        Filter.MOODY -> listOf(Brightness(-0.08f), Contrast(0.2f), saturation(-25f), rgb(0.96f, 1.0f, 1.06f))
        Filter.BW -> listOf(RgbFilter.createGrayscaleFilter())
        Filter.NOIR -> listOf(RgbFilter.createGrayscaleFilter(), Contrast(0.4f))
        Filter.INVERT -> listOf(RgbFilter.createInvertedFilter())
    }

    private fun rgb(r: Float, g: Float, b: Float): Effect =
        RgbAdjustment.Builder().setRedScale(r).setGreenScale(g).setBlueScale(b).build()

    private fun saturation(delta: Float): Effect = HslAdjustment.Builder().adjustSaturation(delta).build()

    private fun textOverlay(text: String, s: ReelSettings, scale: Float, big: Boolean): TextOverlay {
        val span = SpannableString(text)
        val end = text.length
        val px = ((if (big) s.textSize.px * 1.35f else s.textSize.px.toFloat()) * scale).roundToInt()
        span.setSpan(ForegroundColorSpan(s.textColor.argb), 0, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        span.setSpan(AbsoluteSizeSpan(px), 0, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        when (s.textWeight) {
            TextWeight.BOLD -> span.setSpan(StyleSpan(Typeface.BOLD), 0, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            TextWeight.ITALIC -> span.setSpan(StyleSpan(Typeface.ITALIC), 0, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            TextWeight.REGULAR -> Unit
        }
        s.textBackground.argb?.let {
            span.setSpan(BackgroundColorSpan(it), 0, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        val settings = StaticOverlaySettings.Builder()
            .setBackgroundFrameAnchor(0f, s.textPosition.anchorY)
            .build()
        return TextOverlay.createStaticTextOverlay(span, settings)
    }
}
