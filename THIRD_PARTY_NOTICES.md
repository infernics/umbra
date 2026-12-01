# Third-party notices for Umbra

This file records third-party components declared directly by the current Gradle build. Transitive artifacts may also be brought in by these components; the release APK is built from the resolved dependency graph in GitHub Actions.

## Components shipped with the application — Apache License 2.0

The following direct runtime dependencies are distributed under Apache License 2.0:

- AndroidX Core KTX (`androidx.core:core-ktx:1.13.1`)
- AndroidX ExifInterface (`androidx.exifinterface:exifinterface:1.3.7`)
- AndroidX Activity Compose (`androidx.activity:activity-compose:1.9.2`)
- AndroidX Fragment KTX (`androidx.fragment:fragment-ktx:1.8.3`)
- AndroidX Biometric (`androidx.biometric:biometric:1.1.0`)
- AndroidX Lifecycle Runtime Compose and KTX (`2.8.7`)
- AndroidX CameraX Core, Video, Camera2, Lifecycle and View (`1.5.3`)
- AndroidX Media3 ExoPlayer and UI (`1.5.1`)
- Jetpack Compose UI and UI Tooling Preview, Material 3 and Material Icons Extended (Compose BOM `2024.09.00`)
- Kotlin standard library and Kotlin Android runtime components
- Kotlin Coroutines Android (`org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1`)

The complete Apache License 2.0 text is in `LICENSES/Apache-2.0.txt` and is also made available in the app under Settings → Open-source licenses.

## Build and test dependencies

- Android Gradle Plugin `8.6.1` and Kotlin Gradle Plugin `1.9.24`: Apache License 2.0.
- JUnit `4.13.2` (`testImplementation` only): Eclipse Public License 1.0. JUnit is used for local/CI unit tests and is not packaged into the release APK. The license text is available at <https://github.com/junit-team/junit4/blob/r4.13.2/LICENSE-junit.txt>.
- Gradle `8.7` is a CI build tool and is not bundled into the application APK.

## Umbra project license

This notice does not grant an open-source license to Umbra's own source code or artwork. No new license for the Umbra project is declared by this file. Third-party components remain subject to their own licenses.
