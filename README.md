# 📺 CUSTOM FIRE LAUNCHER with CLAUD (`FIRE TV CUSTOM HS VER3`)

A fast, lightweight, ad-free custom Home Screen Launcher built for Amazon Fire TV (`com.prasad.firehome` — **Version 3.0**).

[![Download APK](https://img.shields.io/badge/Download_APK-FIRE__TV__CUSTOM__HS__VER3.apk-2ea44f?style=for-the-badge&logo=android)](https://github.com/Manju5555/CUSTOM-FIRE-LAUNCHER-with-CLAUD/releases/download/v3.0.0/FIRE_TV_CUSTOM_HS_VER3.apk)

---

## 🖼️ Home Screen Preview

![Fire Home Screen](HOME_SCREEN_PREVIEW.png)

---

## 📊 Performance Comparison: Fire Home (Ver 3.0) vs. Stock Amazon Fire TV Launcher

*Real benchmarks measured directly on Amazon Fire TV (Fire OS 11 / Android 11):*

| Feature / Metric | 🚀 **Fire Home Ver 3.0 (`com.prasad.firehome`)** | 🐢 **Stock Fire TV Launcher (`com.amazon.tv.launcher`)** | 🏆 Winner / Difference |
| :--- | :--- | :--- | :--- |
| **APK Size on Disk** | **`225 KB`** (`0.22 MB` incl. custom clock font) | **`27,000 KB`** (`27 MB` base APK + >100 MB ad modules) | **120× smaller** |
| **RAM Usage (PSS)** | **`~52 MB`** | **`~133 MB – 220+ MB`** | **Saves ~80–160 MB of RAM** |
| **Home Screen Load Speed** | **`~50 ms` (Instant)** | **`800 ms – 2,500 ms`** | **15× to 40× faster** |
| **Ads & Video Banners** | **0 Ads** (100% clean) | **60–70% of screen is ads** + auto-playing trailers | **Zero clutter or bandwidth waste** |
| **Apps Visible at Once** | **15 large 16:9 cards** (`5 × 3` full grid on 1 screen) | **Only 6 tiny square icons** in a single cramped row | **2.5× more apps visible immediately** |
| **Live System Telemetry** | **Live RAM % & Free Storage Pill + 5G/2.4G Wi-Fi Signal** | None | **Instant system health at a glance** |
| **Weather & Live Cricket** | **Interactive 3-Day Weather Popup + ESPN Live Cricket Pill** | None | **Built-in zero-bloat widgets** |
| **Sleep Timer & Fire TV Settings** | **15–120m Auto-Sleep + 1-Click Box-Type Fire TV Settings** | Buried in menus | **1-click direct access** |
| **Physical Netflix Remote Button** | **Remapped to `NetMirrorTV` (`app.netmirror.newtv`)** | Hard-locked to Netflix / Appstore | **1-click custom streaming launch** |

---

## ✨ What's New in Version 3 (`FIRE TV CUSTOM HS VER3`)
- **Frosted Glass Thick Clock Widget with Seconds (`h:mm:ss a`)**: Crisp ticking clock in a bundled thick display font (`clock_thick.ttf`) inside a rounded frosted glass card.
- **Live RAM & Storage Pill**: Real-time `RAM XX% • X.XGB` pill right next to `🧹 Clean RAM` with smart color alerts (Green `<78%`, Amber `78%–89%`, Red `≥90%`).
- **Interactive 3-Day Weather Popup**: Click `23°C Mysore` on the top bar to open a dark-glass forecast card with **Feels Like**, **💧 Humidity %**, **💨 Wind km/h**, and **3-Day High/Low + ☔ Rain Chance %**.
- **Live Wi-Fi Band & Signal Badge (`📶 5G ••`)**: Shows live `5G` / `2.4G` / `LAN` band and signal strength dots; clicking opens Wi-Fi Settings.
- **1-Click Box-Type Fire TV Settings (`🔧 Fire TV`)**: Opens Amazon's original box-type Settings grid (`MainSettingsActivity`) directly without bouncing back to Home.
- **Sleep Timer (`🌙 Sleep Timer`)**: Set a `15 / 30 / 60 / 90 / 120 minute` auto-sleep timer in `⚙️ Settings` that puts the TV to sleep even while watching inside another app.
- **Per-App Quick Menu (`Hold OK`)**: Adds **`ℹ️ App Info / Clear Cache / Force Stop`** alongside **Move left/right** and **Hide**.
- **ESPN / Cricinfo Live Cricket Pill (Optional Toggle)**: Bottom-right collapsible pill showing Cricinfo-featured live & recent matches (prioritizing India first), with a scoreboard popup and **`📺 CRICFy TV`** / **`🌐 Cricinfo`** shortcuts.

---

## 🚀 Quick Install on Fire TV
1. **Enable ADB Debugging** on your Fire TV (*Settings → My Fire TV → Developer Options → ADB Debugging*).
2. Double-click **`INSTALL_ON_FIRETV.bat`** (or run `install_to_firetv.ps1 -FireTvIp <YOUR_FIRE_TV_IP>:5555`).
