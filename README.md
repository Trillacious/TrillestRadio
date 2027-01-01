# Trill Neighborhood Informer

**Trill Neighborhood Informer** is the Cleveland, Tennessee receiver branded as an official **Trill Productions** experience. It retains the existing HLS feed playback, on-device transcription, transcript review, clips, jail-report viewer, incident map, and opt-in LAN transcript casting.

## Android

- Open the project in Android Studio with an Android SDK and JDK 17+ available.
- Set `BROADCASTIFY_FEED_URL` in the environment (or the `broadcastifyFeedUrl` Gradle property), then build with `./gradlew :app:assembleDebug` or run local unit tests with `./gradlew :app:testDebugUnitTest`.
- The GitHub Actions workflow reads the repository Actions secret named `BROADCASTIFY_FEED_URL`.
- The first launch presents the Trill Productions 3D intro, then the truck animation and terms gate. Skipping the intro does not bypass consent.
- **Speed** is a new bottom-navigation tab. Allow location for live speed/direction and the faint map. Tap the dial for units, double-tap to follow, and swipe vertically for details.
- **More → Guide** contains the in-app quick start, gesture reference, privacy notes, and production branding.
- Release signing uses the existing `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables. No APK is included in this source tree unless one is explicitly generated and retained.

## Web edition

The separate [`website/`](website/) folder is a no-build static browser companion. See [`website/README.md`](website/README.md) for local serving, temporary cloudflared quick tunnels, permanent named-tunnel configuration, and tutorial details.

## Safety and privacy

This is not an emergency dispatch service. Follow local laws and the terms of every stream you add. Transcription uses the selected on-device model by default. LAN casting is off until explicitly enabled and exposes current transcripts to devices that can reach that LAN address. Browser geolocation in the web edition is used locally for the HUD.
