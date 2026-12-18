package io.github.jamesgarapati.aireels.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import io.github.jamesgarapati.aireels.EditorViewModel
import io.github.jamesgarapati.aireels.ExportState
import io.github.jamesgarapati.aireels.model.AspectRatio
import io.github.jamesgarapati.aireels.model.ClipAudio
import io.github.jamesgarapati.aireels.model.Filter
import io.github.jamesgarapati.aireels.model.Motion
import io.github.jamesgarapati.aireels.model.MusicVolume
import io.github.jamesgarapati.aireels.model.Order
import io.github.jamesgarapati.aireels.model.Pace
import io.github.jamesgarapati.aireels.model.Quality
import io.github.jamesgarapati.aireels.model.Scene
import io.github.jamesgarapati.aireels.model.Speed
import io.github.jamesgarapati.aireels.model.StylePreset
import io.github.jamesgarapati.aireels.model.TargetLength
import io.github.jamesgarapati.aireels.model.TextBackground
import io.github.jamesgarapati.aireels.model.TextColor
import io.github.jamesgarapati.aireels.model.TextMode
import io.github.jamesgarapati.aireels.model.TextPosition
import io.github.jamesgarapati.aireels.model.TextSize
import io.github.jamesgarapati.aireels.model.TextWeight

@Composable
fun EditorScreen(vm: EditorViewModel, imageLoader: ImageLoader) {
    val pickMedia = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(50)) {
        vm.addMedia(it)
    }
    val pickMusic = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.setMusic(uri)
    }
    val pickExample = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.matchExample(uri)
    }
    var editing by remember { mutableStateOf<Scene?>(null) }
    val s = vm.settings

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text("AI Reels Studio", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(
            "Offline reel maker — nothing leaves your phone",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
        )
        if (vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp))

        // 1. Media
        Section("1 · Photos & videos (${vm.scenes.size})") {
            Text(
                "Tap a scene to trim, add its own caption, reorder or remove it.",
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(vm.scenes, key = { _, sc -> sc.id }) { i, sc ->
                    SceneThumb(i, sc, imageLoader) { editing = sc }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                Button(onClick = {
                    pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                }) {
                    Icon(Icons.Default.AddPhotoAlternate, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add media")
                }
                if (vm.scenes.isNotEmpty()) OutlinedButton(onClick = vm::clearScenes) { Text("Clear") }
            }
        }

        // 2. Text
        Section("2 · Text & captions") {
            OutlinedTextField(
                value = vm.text,
                onValueChange = { vm.text = it },
                label = { Text("One line per scene (first line = title)") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )
            DropdownRow(
                { m -> LabeledDropdown("Text mode", TextMode.entries, s.textMode, { vm.settings = s.copy(textMode = it) }, m) },
                { m -> LabeledDropdown("Position", TextPosition.entries, s.textPosition, { vm.settings = s.copy(textPosition = it) }, m) },
            )
            DropdownRow(
                { m -> LabeledDropdown("Size", TextSize.entries, s.textSize, { vm.settings = s.copy(textSize = it) }, m) },
                { m -> LabeledDropdown("Colour", TextColor.entries, s.textColor, { vm.settings = s.copy(textColor = it) }, m) },
            )
            DropdownRow(
                { m -> LabeledDropdown("Background", TextBackground.entries, s.textBackground, { vm.settings = s.copy(textBackground = it) }, m) },
                { m -> LabeledDropdown("Weight", TextWeight.entries, s.textWeight, { vm.settings = s.copy(textWeight = it) }, m) },
            )
        }

        // 3. Music
        Section("3 · Music") {
            val m = vm.music
            Text(
                if (m == null) "No music — clips keep their own sound."
                else "${m.name} · ${"%.0f".format(m.durationMs / 1000f)} s",
                modifier = Modifier.padding(vertical = 6.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { pickMusic.launch(arrayOf("audio/*")) }) {
                    Icon(Icons.Default.MusicNote, null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (m == null) "Pick music" else "Change")
                }
                if (m != null) OutlinedButton(onClick = { vm.setMusic(null) }) { Text("Remove") }
            }
            DropdownRow(
                { mod -> LabeledDropdown("Music volume", MusicVolume.entries, s.musicVolume, { vm.settings = s.copy(musicVolume = it) }, mod) },
                { mod -> LabeledDropdown("Clip sound", ClipAudio.entries, s.clipAudio, { vm.settings = s.copy(clipAudio = it) }, mod) },
            )
        }

        // 4. Style
        Section("4 · Style") {
            LabeledDropdown("Style preset", StylePreset.entries, s.style, vm::applyStyle, Modifier.fillMaxWidth())
            OutlinedButton(
                onClick = { pickExample.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.VideoLibrary, null)
                Spacer(Modifier.width(6.dp))
                Text("Match style from an example video")
            }
            vm.styleNote?.let { Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp)) }
            DropdownRow(
                { m -> LabeledDropdown("Pace", Pace.entries, s.pace, { vm.settings = s.copy(pace = it) }, m) },
                { m -> LabeledDropdown("Filter / look", Filter.entries, s.filter, { vm.settings = s.copy(filter = it) }, m) },
            )
            DropdownRow(
                { m -> LabeledDropdown("Camera motion", Motion.entries, s.motion, { vm.settings = s.copy(motion = it) }, m) },
                { m -> LabeledDropdown("Video speed", Speed.entries, s.speed, { vm.settings = s.copy(speed = it) }, m) },
            )
            DropdownRow(
                { m -> LabeledDropdown("Scene order", Order.entries, s.order, { vm.settings = s.copy(order = it) }, m) },
                { m -> LabeledDropdown("Length", TargetLength.entries, s.length, { vm.settings = s.copy(length = it) }, m) },
            )
            if (s.order == Order.SHUFFLE) {
                TextButton(onClick = vm::reshuffle) {
                    Icon(Icons.Default.Shuffle, null)
                    Spacer(Modifier.width(4.dp))
                    Text("Shuffle again")
                }
            }
        }

        // 5. Output
        Section("5 · Output") {
            DropdownRow(
                { m -> LabeledDropdown("Format", AspectRatio.entries, s.aspect, { vm.settings = s.copy(aspect = it) }, m) },
                { m -> LabeledDropdown("Quality", Quality.entries, s.quality, { vm.settings = s.copy(quality = it) }, m) },
            )
            if (vm.scenes.isNotEmpty()) {
                Text(
                    "Estimated length: ${"%.1f".format(vm.estimatedSeconds)} s",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        val state = vm.exportState
        when (state) {
            is ExportState.Running -> {
                Text("Generating… ${state.percent}%", modifier = Modifier.padding(top = 8.dp))
                LinearProgressIndicator(
                    progress = { state.percent / 100f },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                )
                OutlinedButton(onClick = vm::cancelExport, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
            }
            else -> {
                if (state is ExportState.Failed) {
                    Text(
                        "Export failed: ${state.message}",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                Button(
                    onClick = vm::generate,
                    enabled = vm.scenes.isNotEmpty() && !vm.busy,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).height(54.dp),
                ) {
                    Icon(Icons.Default.AutoAwesome, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Generate reel", fontSize = 18.sp)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    editing?.let { sc ->
        SceneDialog(
            scene = sc,
            onDismiss = { editing = null },
            onSave = { vm.updateScene(it); editing = null },
            onRemove = { vm.removeScene(sc.id); editing = null },
            onMove = { vm.moveScene(sc.id, it) },
        )
    }
}

/** Two dropdowns side by side. */
@Composable
private fun DropdownRow(left: @Composable (Modifier) -> Unit, right: @Composable (Modifier) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        left(Modifier.weight(1f))
        right(Modifier.weight(1f))
    }
}

@Composable
private fun SceneThumb(index: Int, scene: Scene, imageLoader: ImageLoader, onClick: () -> Unit) {
    Box(
        Modifier
            .size(width = 78.dp, height = 120.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.DarkGray)
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = scene.uri,
            imageLoader = imageLoader,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Text(
            "${index + 1}",
            color = Color.White,
            fontSize = 12.sp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .background(Color(0x99000000), RoundedCornerShape(bottomEnd = 8.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )
        if (scene.isVideo) {
            Text(
                "%.1fs".format(scene.trimmedMs / 1000f),
                color = Color.White,
                fontSize = 11.sp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .background(Color(0x99000000), RoundedCornerShape(topStart = 8.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SceneDialog(
    scene: Scene,
    onDismiss: () -> Unit,
    onSave: (Scene) -> Unit,
    onRemove: () -> Unit,
    onMove: (Int) -> Unit,
) {
    var caption by remember { mutableStateOf(scene.captionOverride ?: "") }
    var range by remember {
        mutableStateOf(scene.trimStartMs / 1000f..scene.trimEndMs.coerceAtLeast(1) / 1000f)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (scene.isVideo) "Video scene" else "Photo scene") },
        text = {
            Column {
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Caption for this scene (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (scene.isVideo && scene.durationMs > 0) {
                    Spacer(Modifier.height(12.dp))
                    Text("Trim: ${"%.1f".format(range.start)} s – ${"%.1f".format(range.endInclusive)} s")
                    RangeSlider(
                        value = range,
                        onValueChange = { range = it },
                        valueRange = 0f..scene.durationMs / 1000f,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onMove(-1) }) { Text("◀ Earlier") }
                    OutlinedButton(onClick = { onMove(1) }) { Text("Later ▶") }
                }
                TextButton(onClick = onRemove) { Text("Remove scene", color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val start = (range.start * 1000).toLong()
                val end = (range.endInclusive * 1000).toLong().coerceAtLeast(start + 300)
                onSave(
                    scene.copy(
                        captionOverride = caption.ifBlank { null },
                        trimStartMs = if (scene.isVideo) start else 0,
                        trimEndMs = if (scene.isVideo) end.coerceAtMost(scene.durationMs) else scene.trimEndMs,
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
