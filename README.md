[![Android CI](https://github.com/olekstomek/PERT/actions/workflows/android.yml/badge.svg)](https://github.com/olekstomek/PERT/actions/workflows/android.yml)
# PERT
Program Evaluation and Review Technique

You can estimate the time according to PERT by entering an optimistic, most likely and pessimistic time to complete the task.
The app shows the expected duration `E = (O + 4M + P) / 6`, the standard deviation `σ = (P − O) / 6` and the range `E ± 2σ`, which holds the real duration with about 95% probability.

![PERT_android](https://user-images.githubusercontent.com/26818304/63643447-8cd86580-c6d0-11e9-9f1e-4859b4ba8785.png)

App idea from the book "The Clean Coder" (polish version "Mistrz czystego kodu") Robert C. Martin.

The values must satisfy `optimistic ≤ most likely ≤ pessimistic` (equal values are allowed, e.g. a task that always takes 2 h).
Both `1.5` and `1,5` are accepted.
You can add results to a task list: the app sums the expected durations and combines the standard deviations as `sqrt(σ1² + σ2² + …)`, as PERT does for a sequence of independent tasks.
You can remove the last task from the list or all of them.

How it works: [YouTube](https://www.youtube.com/watch?v=_EP-miF6iFY)

[Download from Google Play](https://play.google.com/store/apps/details?id=pl.olekstomek.pert)

## Build

Requirements: JDK 17+ and the Android SDK (API 37).

```
./gradlew testDebugUnitTest lintDebug assembleDebug
```

Stack: Kotlin 2.5, Jetpack Compose + Material 3, AndroidX ViewModel with `SavedStateHandle`, Gradle 9.9 with a version catalog (`gradle/libs.versions.toml`), Android Gradle Plugin 9.5 with built-in Kotlin.

## Release APK

Every release on the [Releases](https://github.com/olekstomek/PERT/releases) page has a signed APK to download.
To make one, push a tag (`git tag v2.0 && git push origin v2.0`) or run the "Release APK" workflow from the Actions tab.

Signing uses these repository secrets (Settings > Secrets and variables > Actions):

| Secret | Value |
|---|---|
| `PERT_KEYSTORE_BASE64` | the keystore file in base64 (`base64 -w 0 pert-release.jks`) |
| `PERT_KEYSTORE_PASSWORD` | keystore password |
| `PERT_KEY_ALIAS` | key alias |
| `PERT_KEY_PASSWORD` | key password (if empty, the keystore password is used) |

Without them, the workflow signs the APK with a throwaway debug key and marks the release as a pre-release.
To sign locally, export `PERT_KEYSTORE_FILE` (path to the keystore) and the three other variables without the `PERT_KEYSTORE_BASE64` one, then run `./gradlew assembleRelease`.
