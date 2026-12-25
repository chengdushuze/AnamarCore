# Anamar Core — Game Space & System Optimizer

**Anamar Core** (`com.anamar.core`) is a free, ad-free, 100% local Android Game Space, performance tuner, and real-time hardware HUD built with an Obsidian/Cyan/Purple cyber UI. It runs entirely on-device with **no backend, no account, and no ads**, and works across almost all chipsets (**Snapdragon, MediaTek, Exynos, Tensor, and Unisoc**).

> **Version:** `1.0.1` (`versionCode = 2`)  
> **Official Website:** [anamarcore.chengdushuze.com](https://anamarcore.chengdushuze.com)  
> **Support & Updates:** [Telegram — @muhammad_abdullah_amir](https://t.me/muhammad_abdullah_amir)  
> **A Project By Chengdu Shuze International** · **Created with ❤️ by AnamarAPK**

---

## SAFE vs. FULL — Which APK Should You Download?

We release **two identical signed versions** of every update so everyone can install smoothly:

| Version | File Name | Accessibility Service | Best For |
| :--- | :--- | :--- | :--- |
| **SAFE** | `AnamarCore-v1.0.1-SAFE-signed.apk` | **Removed** (`TouchMappingAccessibilityService` excluded) | Users who want **hassle-free installation** without Google Play Protect blocking sideloaded APKs. |
| **FULL** | `AnamarCore-v1.0.1-FULL-signed.apk` | **Included** (`TouchMappingAccessibilityService` enabled) | Users who want hardware key & Bluetooth gamepad **TouchMapping**, **combo macros**, and **analog right-stick camera aiming**. |

### Why is one named SAFE and one named FULL?
Google Play Protect's **Enhanced Fraud Protection** automatically blocks sideloaded APKs that declare `BIND_ACCESSIBILITY_SERVICE` in `AndroidManifest.xml`, warning *"This app can request access to sensitive data."*

Anamar Core does **not** scrape screen content or collect any data—`TouchMappingAccessibilityService` is only used to dispatch synthetic touch taps for mapped hardware keys and gamepads. To give users a choice:
- **SAFE** removes `TouchMappingAccessibilityService` from the manifest so it installs cleanly without Play Protect blocking it. **Every other feature** (Game Space, FPS/HW Monitor HUD, Sparkline graph, Crosshair, Screen Recorder, Footstep EQ, Light Texture presets, Shizuku tweaks, App Freezer, Samsung One UI tweaks, etc.) works **100% identically**.
- **FULL** keeps `TouchMappingAccessibilityService` so you can bind volume/controller buttons to touch zones, trigger multi-touch combo macros, and use analog right-stick aiming. (You may need to temporarily pause Play Protect or choose *"Install anyway"* when sideloading FULL.)

---

## Features

### Game Library & Turbo Optimizer
- Auto-detects installed games and lets you manually add/remove any app.
- **Turbo Optimizer Card** with live RAM usage bar, battery temperature badge, and quick action chips (**Boost**, **Cache**, **fstrim**, **HW HUD**).
- Auto-applies each game's saved profile (**Game Mode**, **Downscale**, **FPS limit**, **Light Texture**) and runs **Game Boost** when launched.

### Per-Game Profiles & Light Texture Presets
- **Game Mode:** `Standard`, `Performance`, `Battery`
- **Resolution Downscale** & **FPS Limit** controls
- **ART Compile** (`speed-profile`) for faster loading
- **Light Texture Rendering Presets:** `Off`, `Soft`, `Pixel`, `Flat`, `Flat Plain`, `Retro`, and `Custom` (scale, mipmap level, LOD bias, filter mode, post-process toggle, low shadow toggle, and ANGLE driver detection) + **Reset Graphics**.

### Enhanced In-Game Overlay
- Automatically appears **only** inside games added to your library (hides automatically on your launcher and other apps).
- **3 Panel Styles:**
  - **Side Rail** (always used in portrait/vertical orientation)
  - **Cockpit** (angled landscape deck with live CPU/RAM diagonal bars)
  - **Core** (centered classic card)
- Spring edge-snapping floating orb, smooth fade/scale open animation, cutout/notch-safe layout (`layoutInDisplayCutoutMode`), and automatic **screen-off polling pause** to save battery & RAM.
- Quick tiles: **Hz**, **Aim**, **Sens**, **TouchMapping**, **Step**, **DND**, **Net+**, **Rec**, **Snap**, **Boost**, **Lock**, **Auto**, **Rotate**, **Awake**, **Coords**, **Touch**, **FixedPerf**, **ThermalOff**, **Focus**, **NoBlurs**, **Res Cycle (`100% → 75% → 50%`)**, and **Stop Game**.

### Real-Time FPS & Hardware Monitor HUD
- Rolling 60-sample window filter with duplicate/spike rejection (`FpsSamplingEngine`) preferring `SurfaceFlinger --latency` with `gfxinfo` fallback.
- Tracks live color-coded **FPS** (Green/Amber/Red), **Average FPS**, **1% Low FPS**, CPU usage & clock (**MHz**), CPU & battery temperature, RAM %, and live network **TX/RX KB/s**.
- Built-in compact **Canvas sparkline graph** inside both the floating HUD and the **Specs** tab.
- Automatically saves per-session summaries (**Avg FPS**, **1% Low**, peak temp, duration) locally when exiting a game.

### System Tweaks (Shizuku)
- Guided step-by-step **Shizuku** onboarding with OEM instructions (Samsung, Xiaomi/HyperOS, OPPO/Realme/OnePlus, Vivo/iQOO, Huawei/Honor, Stock) and automatic reconnection with exponential backoff.
- **Fixed Performance Mode**, **Thermal Override**, **Focus Mode** (heads-up off), **Disable Window Blurs**.
- **Refresh Rate lock** up to `240 Hz`.
- **Global Resolution Scale** (`100% / 85% / 75% / 60% / 50%` via `wm size`).
- **Smallest Width (DPI)** safely capped at `520 dp`.
- **Private / Custom DNS:** `Off`, `Automatic`, `AdGuard`, `Cloudflare 1.1.1.1`, `Google`, `Quad9`, or custom hostname.
- **RAM Booster**, **Cache Cleaner**, **Storage `fstrim`**, searchable **App Freezer**, **Animation Speed**, **Network Focus**, **Stop Background Scan**, **Turn Off Vibration**, and **Reset All System Tweaks**.

### Samsung One UI Section
- **One UI Max Boost**, **Disable/Restore GOS** (`com.samsung.android.game.gos`), **Disable RAM Plus**, **Freeze Logging Daemons**, **Freeze Device Security**, **Freeze Samsung Bloatware**, and **Restore All Samsung Defaults**.
- Shows a friendly compatibility notice on non-Samsung devices.

### Built-In Utilities
- **Custom Crosshair** (`Scope`, `Dot`, `Classic`, `Chevron` with size, thickness, opacity, outline, and colors)
- **Screen Recorder** (`Auto` / `720p` / `1080p`, `4` / `8` / `12` Mbps bitrate)
- **Footstep Boost Audio EQ** (6 presets tuned for 2–6 kHz footsteps)
- **Device Specs & Compatibility Checker**
- **9 Languages:** System, English, Bahasa Indonesia, Português (Brasil), Español, Tiếng Việt, ภาษาไทย, Urdu, Hindi
- **10-Card Interactive Tutorial** + **Master Power Off** button

---

## Building from Source
1. Open the project in Android Studio (JDK 17, Android SDK 34, Gradle 8.7).
2. Configure your own signing keystore in `keystore/` (never commit private release keys to a public repository).
3. Run:
   ```bash
   ./gradlew assembleRelease
   ```

---

## License & Credits
- **Created with ❤️ by AnamarAPK**
- Help, updates & bug reports: https://t.me/muhammad_abdullah_amir
