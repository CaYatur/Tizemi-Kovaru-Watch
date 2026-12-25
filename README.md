<div align="center">

<img src="docs/icon.png" alt="Tizemi and Kovaru" width="120">

# Tizemi & Kovaru

**Two characters who live on top of your Wear OS watch face and your Android phone screen.**

Carry them, throw them, pat them, let them race for a toy, and watch them dance to your music. No root needed.

[Türkçe](README.tr.md)

</div>

| Watch, both | Watch, Kovaru | Settings, Tizemi | Settings, Kovaru |
| :---: | :---: | :---: | :---: |
| <img src="docs/watch-duo.png" alt="Both characters on a watch face" width="200"> | <img src="docs/watch-kovaru.png" alt="Kovaru with headphones" width="200"> | <img src="docs/settings-tizemi.png" alt="Settings in Tizemi's colours" width="200"> | <img src="docs/settings-kovaru.png" alt="Settings in Kovaru's colours" width="200"> |

<p align="center"><img src="docs/phone.webp" alt="On a phone: both in a large size, Kovaru at 150%, the 3D mini pair and Kovaru as a 3D model" width="820"></p>

## Characters

- **Tizemi** is quick and lively. She throws a stage microphone and wears cat ears on her headphones as an accessory.
- **Kovaru** is calm and does fewer tricks. He throws a vinyl record and puts on headphones.
- **Both** puts them on screen together: they walk up to each other, wave and high five, dance side by side, cheer during games and race for every toy you throw. The settings screen keeps the score.

Each has five outfits (Stage, Midnight, Daylight, Neon, Golden Encore) and 16 drawings per outfit. The settings screen, the floating clock, the speech bubbles, the watch tile and the effects take the colours of the chosen character and outfit.

## What they do

- **Size:** from a small companion to a character taller than the phone is wide. Five named sizes, and a slider for everything in between. On a phone, each of the two can be as tall as the screen is wide.
- **2D or 3D:** drawings, or their own 3D models, as **3D mini** with the big heads of the drawings or as **3D model** with real proportions. Jacket, coat, skirt and hair swing with the movement. A phone draws them live; a watch films the movements once and plays them as short loops, which saves battery. If 3D cannot start, the drawings are shown.
- **Touch:** tap to poke, double-tap for hearts, rub the head to pat, drag to carry, flick to throw. Hold a character and it throws its toy.
- **Clock:** a floating clock in 6 designs and 5 fonts that they push, steal and sit on. You can drag it too.
- **Games:** Toy Rain, Hide and Seek, Hoop Throw and Tap to the Beat, with best scores.
- **Music:** they dance while music plays, on the watch or on the paired phone.
- **More:** concert show, focus timer, tricks, fortunes, hourly mini show, step milestones, twin times such as 11:11, New Year and World Music Day.

## Switching them off

**Show on Screen** at the top of the settings switches everything off, and it stays off after the screen wakes, after the app is closed and after a restart. While off, there are no windows, no animation, no sensors and no events; only the idle accessibility service remains.

Quick ways: the watch tile or the "T & K On/Off" entry in the watch's app list, the Quick Settings tile on a phone, or a long press on the app icon.

## Installing

Needs Wear OS 3 or newer (API 30), or Android 11 or newer.

1. Get the APK from [Releases](../../releases), or build it (below).
2. On a phone, open the file. For a watch: `adb install -r Tizemi-Kovaru-1.2.0.apk`. Before that, turn on Wireless debugging in the watch's Developer options and connect with `adb pair` and `adb connect`.
3. Open the app and turn on **Tizemi & Kovaru Overlay** under Accessibility.

Releases are signed with one key, so a newer one installs over an older one. A build of your own, or the test version 1.0.0, has another signature: uninstall it first.

The app has no internet permission, so nothing it sees can leave the device. The accessibility service is used to draw above other apps and to know when the watch face or home screen is showing.

## Building

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

JDK 17 and Android SDK 34 are needed. The emulator check in `.github/scripts/smoke-test.sh` installs the APK on a phone and a watch emulator, switches it on and off, changes characters and plays the games. Start it from Actions with **Run workflow**.

### Releases

[Release](../../actions/workflows/release.yml) builds, tests and signs the version in `app/build.gradle.kts` and prepares a draft with the notes from `docs/releases`. It needs four repository secrets: `SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS` and `SIGNING_KEY_PASSWORD`. Without them the draft has no APK. It also stops if the APK is signed with another key than before.

SHA-256 of the signing certificate, to check a download with `apksigner verify --print-certs`:

```
8ac2e3ff7d0bd6a46bb6d8202f93df7ad222209a420513dcdd10b355de642e61
```

## Credits and licences

- **Code:** [MIT](LICENSE), © 2026 Çağan Turgut (CaYaDev). It grew out of [MikuWatch](https://github.com/CaYatur/MikuWatch), by the same author and under the same licence. That project stays separate and none of its artwork is here.
- **Characters:** the drawings, the 3D models and the app icon are not under the MIT licence. They are licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). When you reuse them, credit:
  - Kovaru, Çağan Turgut, CC BY 4.0, https://github.com/CaYatur/Kovaru
  - Tizemi, Çağan Turgut, CC BY 4.0, https://github.com/CaYatur/Tizemi

  The drawings here were rendered from those models, and the 3D models in `app/src/main/assets/3d` are lighter copies of them (about 78,000 and 71,000 triangles) with the bodies, outfits, faces and movements by the same author. The author asks that both, adult stage performers, not be used in sexual or hateful content, or presented as speaking for him.
- **Fonts:** CaYa Font by Çağan Turgut; Pixelify Sans under the [SIL Open Font License 1.1](https://scripts.sil.org/OFL).
