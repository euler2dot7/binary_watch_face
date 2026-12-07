# Binary / Ternary Watch Face for Wear OS

[![CI](https://github.com/euler2dot7/binary_watch_face/actions/workflows/ci.yml/badge.svg)](https://github.com/euler2dot7/binary_watch_face/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/euler2dot7/binary_watch_face)](https://github.com/euler2dot7/binary_watch_face/releases/latest)
[![Watch Face Format](https://img.shields.io/badge/Watch%20Face%20Format-v1-34A853.svg)](https://developer.android.com/training/wearables/wff)
[![Wear OS](https://img.shields.io/badge/Wear%20OS-4%2B-4285F4.svg?logo=wearos&logoColor=white)](https://wearos.google.com)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE.md)

> There are 10 types of people in this world, those who understand Bin Watch Face and those who don't.

> «Perhaps the prettiest number system of all is the balanced ternary notation» (Donald E. Knuth)

![binary and ternary watch faces](img/bin_and_tern.png)

Hours, minutes and seconds in binary — or in balanced ternary, with the digits `+`, `0` and `-`.

- Battery level, in the same number system (can be hidden).
- Optional small normal time on top, for when you need it.
- White or green theme. Seconds hide in ambient mode.
- Round and square watches, Wear OS 4 and later.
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
| `wear/` | The watch face in [Watch Face Format](https://developer.android.com/training/wearables/wff): XML and the digital font, no code and no libraries (about 50 KB). |
| `mobile/` | A small phone companion: what the app is, and the privacy policy link. |
| `tools/gen_watchface.py` | Writes `wear/src/*/res/raw/watchface.xml` for both faces. Edit it, then run `python3 tools/gen_watchface.py`. |

Every digit is a small expression on the time, for example bit 3 of the hour is
`floor([HOUR_0_11] / 8) % 2`. Balanced ternary adds 1 + 3 + 9 + … to the value, reads it in plain ternary and
shifts each digit down by one (0 → `-`, 1 → `0`, 2 → `+`).

Settings are in the system watch face editor (long-press the face, then the pencil): colour, battery, normal time.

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
RELEASE_STORE_FILE=/path/to/release.jks
RELEASE_STORE_PASSWORD=...
RELEASE_KEY_ALIAS=...
RELEASE_KEY_PASSWORD=...
```

### On GitHub

- **CI** builds the debug APKs on every push and pull request.
- **Release**: pushing a tag `v*` (for example `git tag v0.1.9 && git push origin v0.1.9`) builds the four signed
  bundles (binary and ternary, watch and phone) and attaches them to a GitHub release. It can also be started by
  hand from the Actions tab (then the bundles are kept as a build artifact). It needs three repository secrets:
  - `ANDROID_KEYSTORE_BASE64` — the keystore, as `base64 -w0 release.jks`
  - `ANDROID_KEYSTORE_PASSWORD` — its password (store and key)
  - `ANDROID_KEY_ALIAS` — the key alias

Raise `versionPatch` in `build.gradle` before each new release.

## License

GNU General Public License v3.0 — see [LICENSE.md](LICENSE.md).
