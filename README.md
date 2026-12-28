# Flashbulb Liquid Glass (Android)

Standalone native Kotlin + Jetpack Compose + CameraX Photo Booth app redesigned with a specular Liquid Glass UI for Android 14 (tuned for 120 Hz IPS displays such as Infinix Hot 50i / Helio G81).

## What Was Upgraded From the Web App
- **Native CameraX 1.3.4 engine**: Live edge-to-edge viewfinder, front/back lens flip, tap-to-focus reticle, pinch-to-zoom + quick `1.0×` / `2.0×` toggle, front mirror toggle, rule-of-thirds grid, and front **Screen Flash** burst.
- **12 Optical Looks + Intensity Slider**: Original 8 (`Clean`, `Honey`, `Ice`, `Noir`, `Fade`, `Pop`, `Amber`, `Silver`) + 4 new (`Aurora`, `Velvet`, `Matcha`, `Chrome`), live preview tint, and real `ColorMatrix` JPEG export blended by intensity (`0%–100%`).
- **Multi-Shot Photo Booth Modes**: `Single`, `Duo Strip` (2-shot), `4-Shot Strip`, and `2×2 Grid` collage with automatic countdown between frames.
- **5 Print Frame Styles**: `Liquid Glass`, `Polaroid`, `Obsidian`, `Warm Film` (with sprocket holes), and `Borderless`.
- **Studio Toggles**: `3:4` / `4:5` / `1:1` / `9:16` aspect ratio, optional Film Grain, Vignette, Date Stamp, `Off/3s/5s/10s` timer, and synthesized shutter/countdown sound with mute toggle.
- **Persistent Gallery & Sharing**: Unlimited internal storage (`filesDir/prints/index.json`), Favorites filter, pinch-to-zoom Print Viewer, one-tap export to `Pictures/Flashbulb` via `MediaStore`, and `FileProvider` sharing.

## Build via Termux + GitHub Actions

```bash
# 1. Extract the unique archive into a clean folder
mkdir -p ~/flashbulb-liquidglass
unzip -o ~/storage/downloads/Flashbulb-LiquidGlass-v1.0.0-20261229.zip -d ~/flashbulb-liquidglass
cd ~/flashbulb-liquidglass

# 2. Push to your GitHub repo
git init -b main
git add .
git commit -m "Initial Flashbulb Liquid Glass v1.0.0"
git remote add origin https://github.com/<YOUR_USER>/flashbulb-liquidglass.git
git push -u origin main
```

GitHub Actions (`.github/workflows/build-apk.yml`) automatically runs `gradle assembleDebug --stacktrace --no-daemon` and uploads `Flashbulb-LiquidGlass-APK` (`app-debug.apk`).
