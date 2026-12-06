# Glass Player 1.1

A local Android music player built with Kotlin, Jetpack Compose and AndroidX Media3.

## Improvements in this revision

- Added persistent Favorites, available from the home screen and song rows.
- Added song sorting by recently added, title, artist and duration.
- Search now also matches album names.
- Added a one-tap shuffle action on the home screen.
- Hardened MediaStore scanning against permission revocation and vendor-provider query errors.
- Ensured LRCLIB HTTP connections are disconnected and response streams are closed.
- Made album-art cache access thread-safe.
- Fixed end-of-track fade behavior so a new track starts at normal volume.
- Added bounds checks before starting playback and improved empty search/library feedback.
- Updated app version to 1.1.

## Build

Open the `GlassPlayer` folder in Android Studio with JDK 17 and Android SDK 35 installed.

The repository's GitHub Actions workflow builds the debug APK with Gradle 8.9 using `gradle assembleDebug`.

## Notes

- The app reads local audio through MediaStore and does not modify music files.
- Lyrics are optionally fetched from LRCLIB.
- Audio effects depend on the Android device and its audio-effect implementation.
- A full Android build was not run in this editing environment because the Android SDK and Gradle installation are not available here. Please run the Gradle build or the included GitHub Actions workflow before release.
