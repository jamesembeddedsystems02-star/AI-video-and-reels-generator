package io.github.jamesgarapati.aireels

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import coil.ImageLoader
import coil.decode.VideoFrameDecoder
import io.github.jamesgarapati.aireels.ui.AppTheme
import io.github.jamesgarapati.aireels.ui.EditorScreen
import io.github.jamesgarapati.aireels.ui.ResultScreen

class MainActivity : ComponentActivity() {

    private val vm: EditorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val imageLoader = ImageLoader.Builder(this)
            .components { add(VideoFrameDecoder.Factory()) }
            .crossfade(true)
            .build()

        setContent {
            AppTheme {
                Surface(Modifier.fillMaxSize()) {
                    Box(Modifier.safeDrawingPadding()) {
                        when (val state = vm.exportState) {
                            is ExportState.Done -> {
                                BackHandler { vm.backToEditor() }
                                ResultScreen(
                                    file = state.file,
                                    onBack = vm::backToEditor,
                                    onRegenerate = {
                                        vm.reshuffle()
                                        vm.generate()
                                    },
                                )
                            }
                            else -> EditorScreen(vm, imageLoader)
                        }
                    }
                }
            }
        }
    }
}
