# Binary / Ternary Watch Face for Wear OS

[![CI](https://github.com/euler2dot7/binary_watch_face/actions/workflows/ci.yml/badge.svg)](https://github.com/euler2dot7/binary_watch_face/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/euler2dot7/binary_watch_face)](https://github.com/euler2dot7/binary_watch_face/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-built--in-7F52FF.svg?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Wear OS](https://img.shields.io/badge/Wear%20OS-2%E2%80%934-4285F4.svg?logo=wearos&logoColor=white)](https://wearos.google.com)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE.md)

> There are 10 types of people in this world, those who understand Bin Watch Face and those who don't.

> «Perhaps the prettiest number system of all is the balanced ternary notation» (Donald E. Knuth)

![binary and ternary watch faces](img/bin_and_tern.png)

Hours, minutes and seconds in binary — or in balanced ternary, with the digits `+`, `0` and `-`.

- Tap the face to see the normal time for a few seconds.
- Battery level, in the same number system (can be hidden).
- White or green theme.
- No ads, no tracking, no data collected. [Privacy policy](https://gist.github.com/euler2dot7/60763c8ad4093e5e53bf525ff7ac57fb).

## Get it on Google Play

| Binary | Ternary |
|---|---|
| [<img alt="Get it on Google Play" src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" height="60">](https://play.google.com/store/apps/details?id=it.golovchenko.binwatch) | [<img alt="Get it on Google Play" src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" height="60">](https://play.google.com/store/apps/details?id=it.golovchenko.terwatch) |

## Reading the face

Three rows: hours (12-hour), minutes, seconds.

| | 7 | 55 | 29 |
|---|---|---|---|
| Binary | `0111` | `110111` | `011101` |
| Balanced ternary | `+-+` (9 − 3 + 1) | `+-00+` (81 − 27 + 1) | `0+0+-` (27 + 3 − 1) |

## Project layout

| Module | What |
|---|---|
| `wear/` | The watch face (Kotlin, `CanvasWatchFaceService`) and its settings screen. |
| `mobile/` | A small phone companion: what the app is, and the privacy policy link. |

One code base, two apps, chosen by build type:

| Build type | Application id | Face |
|---|---|---|
| `release` | `it.golovchenko.binwatch` | binary |
| `releaseTernary` | `it.golovchenko.terwatch` | balanced ternary |
| `debug` | `it.golovchenko.binwatch` | binary |

## Build

Needs JDK 17+ and the Android SDK (platform 36).

```sh
./gradlew assembleDebug                          # debug APKs
./gradlew bundleRelease bundleReleaseTernary     # signed bundles for Google Play
```

Release signing is never in the repository. Locally it comes from `~/.gradle/gradle.properties`:

```properties
RELEASE_STORE_FILE=/path/to/upload-keystore.jks
RELEASE_STORE_PASSWORD=...
RELEASE_KEY_ALIAS=upload
RELEASE_KEY_PASSWORD=...
```

### On GitHub

- **CI** builds the debug APKs on every push and pull request.
- **Release**: pushing a tag `v*` (for example `git tag v0.1.9 && git push origin v0.1.9`) builds the four signed
  bundles (binary and ternary, watch and phone) and attaches them to a GitHub release. It can also be started by
  hand from the Actions tab. It needs two repository secrets:
  - `UPLOAD_KEYSTORE_BASE64` — the keystore, as `base64 -w0 upload-keystore.jks`
  - `UPLOAD_KEYSTORE_PASSWORD` — its password

Raise `versionPatch` in `build.gradle` before each new release.

## Note on Wear OS 5 and later

This face uses the classic watch face API. Wear OS 5 and newer only run faces made with the
[Watch Face Format](https://developer.android.com/training/wearables/wff), and Google Play no longer accepts
updates to classic faces. The face works on Wear OS 2 to 4.

## License

GNU General Public License v3.0 — see [LICENSE.md](LICENSE.md).
