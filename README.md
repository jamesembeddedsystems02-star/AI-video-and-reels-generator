# AI Reels Studio — Offline Android Reels and Shorts Video Editor

An open-source, **fully offline** Android Reels and YouTube Shorts video editor that turns your photos, videos, text and music into Reels/Shorts in one tap. Pick a style, adjust the dropdowns, and press **Generate reel**. Nothing is uploaded; all rendering runs on the phone with Jetpack Media3 Transformer (hardware video encoding + OpenGL effects).

## Features (v0.1)

- **Inputs:** multiple photos and videos (system photo picker), multi-line text, a music track from your files.
- **11 style presets:** Cinematic, Daily vlog, Hype, Travel, Retro film, Noir, Soft/romantic, Clean minimal, Slow-mo dreamy, Product promo, Tutorial. A preset fills in every dropdown, and you can change any of them afterwards.
- **Match style from an example video:** samples frames from a reel you like, measures its cut rate and colour look, and sets the pace and filter to match. This runs offline, with no model download.
- **Dropdowns for everything:**
  - Pace, filter/look (12), camera motion (zoom in/out, pan, punch, mixed), video speed (0.5×–2×)
  - Scene order (as added / reverse / shuffle / photos first / videos first)
  - Target length (auto, 10–90 s, fit to music)
  - Text mode, position, size, colour, background box, weight
  - Music volume, clip sound (keep / lower / mute)
  - Format (9:16, 4:5, 1:1, 16:9) and quality (720p / 1080p)
- **Per-scene editing:** trim videos, set a caption for one scene, reorder, remove.
- **Result screen:** looping preview, save to `Movies/AI Reels Studio`, share straight to Instagram, YouTube, WhatsApp, etc.

## Install

Download the latest APK from [Releases](../../releases) and open it on your phone. You may need to allow "Install unknown apps". Requires Android 8.0+.

## Build

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

CI builds an APK on every push (Actions → *Android build* → artifact). Pushing a tag such as `v0.2.0` publishes a GitHub Release with the APK attached.

## Project layout

```
app/src/main/java/io/github/jamesgarapati/aireels/
  model/Models.kt          dropdown options, style presets, scene + settings models
  export/ReelBuilder.kt    plans scene timing and builds the Media3 Composition (effects, text, music)
  export/ReelExporter.kt   runs Transformer and reports progress
  export/StyleAnalyzer.kt  offline "match this example" analysis
  export/MediaUtils.kt     durations, save to gallery, share
  ui/                      Compose screens (editor, dropdowns, result)
```

## Roadmap

- Transitions between scenes (crossfade, slide, zoom-through)
- Beat detection so cuts land on the music beat
- Animated text (typewriter, pop, slide-in) and stickers
- Live timeline preview before export, and saved projects
- On-device auto-captions (speech-to-text) and background removal
- Hindi and Italian UI

## License

Apache License 2.0. See [LICENSE](LICENSE).

## Related projects

- [Knowledge Universe Offline Video Studio for Android](https://github.com/jamesembeddedsystems02-star/Video-generator-app)
