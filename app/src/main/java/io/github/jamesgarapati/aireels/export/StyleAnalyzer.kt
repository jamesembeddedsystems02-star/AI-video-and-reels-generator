package io.github.jamesgarapati.aireels.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import io.github.jamesgarapati.aireels.model.Filter
import io.github.jamesgarapati.aireels.model.Pace
import kotlin.math.abs

/**
 * Offline "match this example" analysis. Samples small frames from an example reel and estimates:
 *  - how often it cuts (to choose a pace),
 *  - its colour look (to choose a filter).
 * No network or ML model needed.
 */
object StyleAnalyzer {

    data class Result(
        val pace: Pace,
        val filter: Filter,
        val cutsPerMinute: Int,
        val summary: String,
    )

    private const val SAMPLE_MS = 333L
    private const val MAX_SAMPLES = 90 // about 30 seconds
    private const val SIZE = 48

    fun analyze(context: Context, uri: Uri): Result {
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(context, uri)
            val durationMs = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val samples = (durationMs / SAMPLE_MS).toInt().coerceIn(2, MAX_SAMPLES)

            var prev: IntArray? = null
            var cuts = 0
            var sumSat = 0.0
            var sumLum = 0.0
            var sumWarm = 0.0
            var sumLumSq = 0.0
            var frames = 0

            for (i in 0 until samples) {
                val bmp = frameAt(r, i * SAMPLE_MS * 1000) ?: continue
                val px = IntArray(SIZE * SIZE)
                bmp.getPixels(px, 0, SIZE, 0, 0, SIZE, SIZE)
                bmp.recycle()

                val hsv = FloatArray(3)
                var sat = 0.0
                var lum = 0.0
                var lumSq = 0.0
                var warm = 0.0
                for (c in px) {
                    val rr = Color.red(c)
                    val gg = Color.green(c)
                    val bb = Color.blue(c)
                    Color.RGBToHSV(rr, gg, bb, hsv)
                    sat += hsv[1]
                    val l = (0.299 * rr + 0.587 * gg + 0.114 * bb) / 255.0
                    lum += l
                    lumSq += l * l
                    warm += (rr - bb) / 255.0
                }
                val n = px.size
                sumSat += sat / n
                sumLum += lum / n
                sumLumSq += lumSq / n
                sumWarm += warm / n
                frames++

                prev?.let { p ->
                    var diff = 0L
                    for (k in px.indices) {
                        diff += abs(Color.red(px[k]) - Color.red(p[k])) +
                            abs(Color.green(px[k]) - Color.green(p[k])) +
                            abs(Color.blue(px[k]) - Color.blue(p[k]))
                    }
                    val meanDiff = diff.toDouble() / (px.size * 3)
                    if (meanDiff > 38) cuts++
                }
                prev = px
            }
            if (frames == 0) error("Could not read frames from the example video")

            val analysedMs = (samples * SAMPLE_MS).coerceAtLeast(1)
            val cpm = (cuts * 60_000L / analysedMs).toInt()
            val avgShotSec = if (cuts == 0) analysedMs / 1000f else analysedMs / 1000f / (cuts + 1)
            val pace = when {
                avgShotSec < 1.1f -> Pace.HYPER
                avgShotSec < 2.0f -> Pace.FAST
                avgShotSec < 3.2f -> Pace.NORMAL
                avgShotSec < 5f -> Pace.SLOW
                else -> Pace.VERY_SLOW
            }

            val sat = sumSat / frames
            val lum = sumLum / frames
            val contrast = kotlin.math.sqrt((sumLumSq / frames - lum * lum).coerceAtLeast(0.0))
            val warm = sumWarm / frames
            val filter = when {
                sat < 0.08 && contrast > 0.22 -> Filter.NOIR
                sat < 0.08 -> Filter.BW
                lum < 0.3 && contrast > 0.18 -> Filter.MOODY
                lum > 0.62 && sat < 0.35 -> Filter.BRIGHT
                contrast < 0.13 -> Filter.FADE
                sat > 0.5 -> Filter.VIVID
                warm > 0.12 && sat < 0.3 -> Filter.VINTAGE
                warm > 0.08 -> Filter.GOLDEN
                warm < -0.06 -> Filter.COOL
                else -> Filter.NONE
            }
            val summary = "About %.1f s per shot (%d cuts/min), look: %s".format(avgShotSec, cpm, filter.label)
            return Result(pace, filter, cpm, summary)
        } finally {
            r.release()
        }
    }

    private fun frameAt(r: MediaMetadataRetriever, timeUs: Long): Bitmap? {
        val opt = MediaMetadataRetriever.OPTION_CLOSEST
        val raw = if (Build.VERSION.SDK_INT >= 27) {
            r.getScaledFrameAtTime(timeUs, opt, SIZE, SIZE)
        } else {
            r.getFrameAtTime(timeUs, opt)
        } ?: return null
        if (raw.width == SIZE && raw.height == SIZE && raw.config == Bitmap.Config.ARGB_8888) return raw
        val scaled = Bitmap.createScaledBitmap(raw, SIZE, SIZE, true)
        if (scaled !== raw) raw.recycle()
        return scaled
    }
}
