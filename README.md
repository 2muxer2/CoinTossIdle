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
- **5-Step Sequential Upgrade Progression (14 Upgrades + 10 Rebirth Perks)**: Reach **Lv 5** in each upgrade to unlock the next in Active (`Coin Value` → `Coins / Throw` → `High Toss` → `Tap Magnet` → `Combo Streak` → `Golden Coin %`) and Passive (`Throw Bonus +%` → `Lucky Click %` → `Auto-Thrower` → `Auto-Clicker` → `Bounce Pad` → `Cheap Tosses` → `Coin Rain` → `Super Bounce`). Auto-Clicker also inherits your Tap Magnet cluster radius!
- **Balanced Escalating Rebirth & Prestige Shop**: Rebirth starts at `$1,000,000` and scales per prestige (`$1M` → `$3M` → `$9M`...) with 10 permanent Rebirth perks (*Midas Touch*, *Hyper Springs*, *Turbo Auto*, *Starter Stash*, *Offline Vault*, *Mega Crits*, *Thrifty Upgrades*, *Magnet Overdrive*, *Golden Jackpot*, *RP Mastery*).
- **18 Achievements & Top HUD**: Live `$/sec` earnings rate, achievements (`+2%` global income each), and retro settings.
- **Playable Home Screen Widget**: Toss and tap coins right on your Android launcher without opening the app.
- **Phone & Tablet Ready**: Adaptive two-pane layout for tablets/landscape and an isolated 60fps canvas loop optimized for battery & low-end phones.
- **Built-In Free Update Notifications**: Checks GitHub Releases automatically so players can download and install newer APKs right inside the app.

---

## How to Install on Android (Free)

1. Open [**Latest Release**](https://github.com/2muxer2/CoinTossIdle/releases/latest) on your Android phone or tablet.
2. Tap the latest `.apk` file (e.g. **`CoinTossIdle-v1.1.0.apk`**) to download it.
3. Open the downloaded `.apk` and allow *"Install from this source"* if Android prompts you.
4. *(Optional)* Long-press your home screen → **Widgets** → **Coin Toss Idle** to add the playable mini-game widget!

---

## Building from Source

```bash
./gradlew testDebugUnitTest assembleDebug
```
