# Binary & Ternary Watch Face

[![CI](https://github.com/euler2dot7/binary_watch_face/actions/workflows/ci.yml/badge.svg)](https://github.com/euler2dot7/binary_watch_face/actions/workflows/ci.yml)
[![Wear OS](https://img.shields.io/badge/Wear%20OS-4%2B-4285F4.svg?logo=wearos&logoColor=white)](https://wearos.google.com)
[![Watch Face Format](https://img.shields.io/badge/Watch%20Face%20Format-v1-34A853.svg)](https://developer.android.com/training/wearables/wff)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE.md)

> There are 10 types of people in this world: those who understand binary, and those who don't.

A minimalist digital watch face for Wear OS that tells the time in **binary** — or, for the truly curious, in
**balanced ternary**.

![The binary and ternary watch faces on round and square watches](img/faces.png)

## Features

- **Two number systems** — binary (`0` `1`) or balanced ternary (`-` `0` `+`), each as its own app.
- **Hours, minutes and seconds** on three clean rows, in a classic seven-segment font.
- **Battery level**, written in the same number system. Can be turned off.
- **Normal time on demand** — an optional small `08:12` above the digits, for the days you are in a hurry.
- **White or green** theme.
- **Battery friendly** — seconds disappear in ambient mode, and the face is drawn by the system itself.
- **Round and square** watches.
- **Private by design** — no ads, no tracking, no data collected
  ([privacy policy](https://gist.github.com/euler2dot7/60763c8ad4093e5e53bf525ff7ac57fb)).

## Get it on Google Play

| Binary | Ternary |
|:---:|:---:|
| [<img alt="Get it on Google Play" src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" height="60">](https://play.google.com/store/apps/details?id=it.golovchenko.binwatch) | [<img alt="Get it on Google Play" src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" height="60">](https://play.google.com/store/apps/details?id=it.golovchenko.terwatch) |

## How to read it

The three rows are **hours** (12-hour clock), **minutes** and **seconds**. The small row below is the battery.

### Binary

Each digit is a power of two, from right to left: 1, 2, 4, 8, 16, 32. Add up the places that show `1`.

```
  1000     →  8                 hours
001110     →  8 + 4 + 2 = 14    minutes
000001     →  1                 seconds      →  8:14:01
```

### Balanced ternary

> «Perhaps the prettiest number system of all is the balanced ternary notation.» — Donald E. Knuth

Each digit is a power of three, from right to left: 1, 3, 9, 27, 81. A `+` adds that value, a `-` subtracts it,
and a `0` is nothing.

```
  +0-      →  9 − 1 = 8                     hours
00+++      →  9 + 3 + 1 = 13                minutes
0++++      →  27 + 9 + 3 + 1 = 40           seconds      →  8:13:40
```

No sign is needed for negative numbers, and rounding is just cutting off digits — which is why Knuth called it
the prettiest.

## Settings

Long-press the watch face and tap the pencil:

| Setting | Options |
|---|---|
| Colour | White, Green |
| Battery | On / Off |
| Normal time | On / Off |

## How it works

The watch face is written in Google's [Watch Face Format](https://developer.android.com/training/wearables/wff):
a declarative XML description that the watch renders itself. There is no code and no library in the watch app,
which keeps it at about 50 KB and gentle on the battery.

Every digit is a small expression on the current time. Bit 3 of the hour, for example, is

```
floor([HOUR_0_11] / 8) % 2
```

For balanced ternary, the value is shifted by 1 + 3 + 9 + …, read as ordinary ternary, and each digit is moved
down by one: `0 → -`, `1 → 0`, `2 → +`.

| Folder | Contents |
|---|---|
| `wear/` | The watch face: `res/raw/watchface.xml`, the font and the preview. |
| `mobile/` | A small phone companion with a short description and the privacy policy. |
| `tools/gen_watchface.py` | Generates the watch face XML for both faces. |

## Building

Requires JDK 17+ and the Android SDK (platform 36).

```sh
python3 tools/gen_watchface.py   # after changing the face layout
./gradlew assembleDebug          # binary face, debug build
```

The binary and ternary apps share one code base and differ by build type: `release` builds
`it.golovchenko.binwatch`, `releaseTernary` builds `it.golovchenko.terwatch`.

## License

Released under the [GNU General Public License v3.0](LICENSE.md).
