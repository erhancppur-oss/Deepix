# Deepix – 3D Parallax Live Wallpaper

Android live wallpaper that turns any photo into a 3D parallax scene that moves with the gyroscope.

- Kotlin + Jetpack Compose UI, OpenGL ES 3.0 relief-mapping renderer shared by the editor and the `WallpaperService`
- On-device depth estimation (sky/ground/focus cues + ML Kit subject segmentation in a separate `:seg` process)
- Depth-aware particle effects, colour looks, depth brush, six procedural 3D scenes
- AdMob (UMP consent) + one-time "Deepix Pro" purchase via Play Billing

Build: `./gradlew assembleRelease` (signing via `keystore.properties`, not committed).
Tools: `tools/strings.py` (14 languages), `tools/make_icon.py`, `tools/make_store_art.py`, `tools/capture_home.sh`.

Privacy policy: https://erhancppur-oss.github.io/Deepix/privacy.html
