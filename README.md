<p align="center">
  <img src="docs/icon.png" width="128" height="128" alt="Coin Toss Idle Icon" />
</p>

<h1 align="center">Coin Toss Idle</h1>

<p align="center">
  <strong>Retro pixel-art Android idle coin-tossing game for phones, tablets, and your home screen widget.</strong>
</p>

<p align="center">
  <a href="https://github.com/2muxer2/CoinTossIdle/releases/latest">
    <strong>⬇️ Download Latest Free APK (Android 7.0+)</strong>
  </a>
</p>

---

## Features

- **Strategic Coin Tosses**: Start with **$10**; each toss costs a small fee (starting at **$1**, creeping up as coins and volley size grow), with an automatic free rescue toss if you ever run out of cash with an empty sky.
- **12 Dynamic Coin Tiers (5 Levels per Tier)**: Every 5 upgrades of **Coin Value** unlocks the next coin texture (`$2` Copper → `$5` Silver → `$10` Teal → `$25` Gold → `$50` Rose Gold → `$100` Emerald → `$500` Sapphire → `$1K` Ruby → `$5K` Amethyst → `$25K` Diamond → `$100K` Obsidian → `$1M+` Cosmic).
- **Active vs. Passive Upgrade Organization (15 Upgrades + 10 Rebirth Perks)**:
  - **Active (Actions & Playfield Systems)**: `Coin Value` → `Coins / Throw` → `High Toss` → `Tap Magnet` → `Auto-Thrower` → `Auto-Clicker` → `Bounce Pads` (up to **9 pads**: 3 bottom + 3 left + 3 right) → `Coin Rain`.
  - **Passive (Multipliers & Modifiers)**: `Throw Bonus +%` → `Lucky Click %` → `Combo Multiplier` → `Golden Coin %` → `Cheap Tosses` → `Bounce Multiplier` → `Super Bounce`.
- **Steep Rebirth Scaling & Prestige Shop**: Rebirth starts at `$2.5M` and scales `10x` per prestige (`$2.5M` → `$25M` → `$250M`...) with steep multi-RP scaling and 10 permanent Rebirth perks.
- **18 Achievements & Top HUD**: Live `$/sec` earnings rate, achievements (`+2%` global income each), and retro settings.
- **Playable Home Screen Widget**: Toss and tap coins right on your Android launcher without opening the app.
- **Phone & Tablet Ready**: Adaptive two-pane layout for tablets/landscape and an isolated 60fps canvas loop optimized for battery & low-end phones.
- **Built-In Free Update Notifications**: Checks GitHub Releases automatically so players can download and install newer APKs right inside the app.

---

## How to Install on Android (Free)

1. Open [**Latest Release**](https://github.com/2muxer2/CoinTossIdle/releases/latest) on your Android phone or tablet.
2. Tap the latest `.apk` file (e.g. **`CoinTossIdle-v1.2.0.apk`**) to download it.
3. Open the downloaded `.apk` and allow *"Install from this source"* if Android prompts you.
4. *(Optional)* Long-press your home screen → **Widgets** → **Coin Toss Idle** to add the playable mini-game widget!

---

## Building from Source

```bash
./gradlew testDebugUnitTest assembleDebug
```
