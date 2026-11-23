# PURE — Minimal Launcher

A quiet Android home screen. **Quiet by default. Ready when needed.**

PURE replaces the usual grid of icons with a calm home: the time, the date, four favorite
apps, and nothing else unless you ask for it. Everything else (app list, search, widgets,
weather) is one gesture away and out of sight until then.

> **Get the app:** install the official build from Google Play —
> <https://play.google.com/store/apps/details?id=com.pure.launcher>
>
> This repository is the source code of PURE's base edition. It is not distributed as an APK
> here; please use Google Play for the signed, auto-updating build.

## Features

- **CALM home** — large time/date, 4 favorite apps, an optional one-line "Personal Line".
  Tap the time to open your clock app, tap the date to open your calendar.
- **SPACE pages** — up to two optional pages beside CALM that hold your own widgets.
- **App drawer** (swipe up) — alphabetical list with a fast index, including Korean initial
  consonants (초성).
- **Universal search** (swipe down) — fuzzy matching across Korean and English app names, with a
  web-search fallback.
- **Ambient info** (optional, off by default) — weather and air quality from
  [Open-Meteo](https://open-meteo.com/). Manual location needs no permission; "current location"
  asks for coarse location only when you tap it.
- **Settings** (long-press empty space) — System / Light / Dark theme, three home sizes,
  page layout.

## Privacy

No account, no server of ours, no ads, no analytics, no crash reporting. The only network
traffic is the optional weather lookup to Open-Meteo, and only when you turn it on. Settings
live in the app's private storage and are deleted when you uninstall. Details and the exact
code paths: [docs/PRIVACY.md](docs/PRIVACY.md).

## Build

Requirements: JDK 17, Android SDK with platform 36 (Android Studio recommended).

```bash
./gradlew assembleDebug         # debug APK -> app/build/outputs/apk/debug/
./gradlew testDebugUnitTest     # unit tests
```

Needs Android 9 (API 28) or newer. Open the project in Android Studio and run the `app`
configuration; set PURE as your default home app to try it as a launcher.

### Signing a release build (optional)

Debug builds need no setup. To sign a release build with your own key, copy
`app/keystore.properties.example` to `app/keystore.properties`, fill in your keystore, and run
`./gradlew assembleRelease`. `keystore.properties` and `*.jks` are git-ignored — never commit them.

## Project layout

```
app/src/main/java/com/pure/launcher/
  data/         settings (DataStore), app repository, weather client, widget host
  designsystem/ colors, typography, spacing, motion tokens, theme
  icon/         icon rendering modes and glyphs
  search/       normalization, Korean/English matching, ranking
  ui/           home (CALM/SPACE), app drawer, search, settings screens
  util/         small helpers
app/src/test/   unit tests
```

Built with Kotlin, Jetpack Compose, Material 3, Navigation 3 and DataStore.

## License

Copyright (C) 2026 Art Gourmet.

- **Code:** [GNU GPL v3.0 or later](LICENSE).
- **Name and artwork:** the "PURE" name, the app icon (`app/src/main/res/mipmap-*/`) and related
  graphics are **not** under the GPL and may not be used commercially — see
  [BRANDING.md](BRANDING.md). Forks must use their own name, `applicationId` and icon.
- **Intended use:** PURE is made for personal use. Please build and use it for yourself rather
  than repackaging it for sale or ad-supported distribution. Note that the GPL itself does not
  forbid commercial use of the code (it requires you to share your source), so this is a
  request, not a license condition — the binding restrictions are the branding ones above.

---

## 한국어

**PURE**는 조용한 안드로이드 홈 화면(런처)입니다. 시간·날짜·즐겨찾기 4개만 보이고, 앱 목록·검색·위젯·날씨는
필요할 때 제스처 한 번으로 나타납니다.

- **앱은 Google Play에서 설치하세요:** <https://play.google.com/store/apps/details?id=com.pure.launcher>
  (이 저장소는 소스 코드이며 APK는 따로 배포하지 않습니다.)
- 계정·광고·분석·크래시 수집이 없습니다. 선택 기능인 날씨(Open-Meteo)를 켰을 때만 네트워크를 씁니다.
  자세한 내용은 [docs/PRIVACY.md](docs/PRIVACY.md) (정식 개인정보처리방침: <https://artgourmet.cloud/privacy/pure>).
- 빌드: JDK 17 + Android SDK 36, `./gradlew assembleDebug`.
- **라이선스:** 코드는 [GPL-3.0 이상](LICENSE). "PURE" 이름과 앱 아이콘은 GPL 대상이 아니며 상업적으로 쓸 수 없습니다
  ([BRANDING.md](BRANDING.md)). PURE는 **개인용**으로 만든 앱이니 직접 빌드해서 개인적으로 사용해 주세요. 다만 GPL 자체는
  코드의 상업적 사용을 막지 않으므로(소스 공개 의무만 있음) 이 부분은 부탁이고, 법적으로 구속되는 제한은 이름·아이콘
  조항뿐입니다.
- 포크해서 배포할 경우 앱 이름, `applicationId`, 아이콘을 바꿔 주세요.
