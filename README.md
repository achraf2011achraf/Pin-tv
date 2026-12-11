# PinTV: a Pinterest viewer for Android TV

A personal-use TV app that shows pinterest.com with a remote-friendly interface:
D-pad navigation between pins, dark mode, a pin screen with a QR code for your phone,
downloads to the TV, a slideshow, and a side menu.

> For personal use (sideloading). It isn't affiliated with Pinterest.

## Build the APK

1. Install **Android Studio** (Ladybug 2024.2 or newer).
2. **File → Open** and select the `PinTV` folder. Wait for Gradle sync (first time takes a few minutes).
3. Build: **Build → Build App Bundle(s) / APK(s) → Build APK(s)**
   or in a terminal: `./gradlew assembleDebug` (Windows: `gradlew.bat assembleDebug`)
4. The APK is at `app/build/outputs/apk/debug/app-debug.apk`

To test without a TV: **Tools → Device Manager → Create device → TV → 1080p**, then press **Run ▶**.

## Install on your TV

**Option A: ADB over Wi-Fi**
1. On the TV: Settings → Device Preferences → About → click **Build** 7 times (developer mode).
2. Settings → Developer options → turn on **USB debugging / Network debugging**.
3. On your PC: `adb connect <TV-IP-address>` then `adb install app-debug.apk`

**Option B: no PC needed**
Upload the APK to Google Drive, install the **Downloader** app on the TV, open the link, and install
(allow "Install unknown apps" for Downloader).

## Remote controls

| Button | Action |
|---|---|
| Arrows | Move between pins (red glow shows the selected pin) |
| OK | Open the pin screen (big image + QR code + download) |
| Left on the first column | Open the side menu (Home, Search, Downloads, Settings) |
| Hold OK / Menu button | Quick menu: cursor mode, dark mode, reload… |
| Back | Previous page · twice on the first page = exit |
| Channel + / − | Fast scroll |

**First login:** hold OK → turn on **Cursor mode**, then move the pointer to the
login fields and press OK to type. Turn cursor mode off afterwards for pin navigation.
Email and password login works best; "Continue with Google" is often blocked inside apps by Google.

## Features

- **Remote navigation:** injected JavaScript makes pins selectable with the arrows (`assets/pintv.js`)
- **Cursor mode:** a mouse pointer moved with the arrows, for login and menus
- **Dark mode:** WebView's native darkening (Android 13+ WebView), with a CSS fallback
- **Pin screen:** full-size image, a **QR code** to open the pin on any phone, and Download / Open page / Back buttons
- **Downloads:** saved to `Pictures/PinTV`, with a gallery, a full-screen viewer, a **slideshow** and delete
- **Search:** TV keyboard, **voice search** from the remote's mic, and suggestion chips
- **Design:** dark glass look, red accent, expanding side menu, focus animations, splash screen

## Project structure

```
app/src/main/
├── assets/pintv.js, pintv.css      ← injected into Pinterest (focus, click capture, dark CSS)
└── java/com/pintv/app/
    ├── MainActivity.kt             ← remote key handling (D-pad, OK long-press, Back, cursor)
    ├── AppController.kt            ← app state + actions
    ├── bridge/PinBridge.kt         ← JavaScript → Kotlin (pin clicked)
    ├── webview/PinWebController.kt ← WebView setup, user-agent, injection, dark mode, taps
    ├── download/ImageStore.kt      ← download, list, delete images
    ├── settings/Prefs.kt
    └── ui/                         ← Compose screens (NavRail, PinDetail, Downloads, Search, Settings…)
```

## If something breaks

Pinterest changes its website often.
- **Arrows don't select pins:** check in `pintv.js` that pins are still links containing `/pin/`.
- **An "open the app" banner appears:** add its `data-test-id` to `pintv.css`.
- **The page looks too small or too big:** change `DESKTOP_UA` in `PinWebController.kt`
  (a desktop user-agent gives the large layout).
