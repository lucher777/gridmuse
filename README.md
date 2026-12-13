# GridMuse (格韵数独)

**English** | **[简体中文](README_zh.md)**

An offline-first, tactile logic Sudoku app built natively with **Kotlin** & **Jetpack Compose**.

- **Website**: [https://gridmuse.pages.dev](https://gridmuse.pages.dev)
- **Download APK (Direct · In-App Updates & Leaderboard)**: [GridMuse-v0.1.0-direct.apk](https://github.com/lucher777/gridmuse/releases/download/v0.1.0/GridMuse-v0.1.0-direct.apk) (`1.64 MB`)
- **Download APK (Store · Pure Offline)**: [GridMuse-v0.1.0-store.apk](https://github.com/lucher777/gridmuse/releases/download/v0.1.0/GridMuse-v0.1.0-store.apk) (`1.61 MB`)
- **Privacy Policy**: [https://gridmuse.pages.dev/privacy](https://gridmuse.pages.dev/privacy)
- **Contact**: [lucherzhou@gmail.com](mailto:lucherzhou@gmail.com)

<p align="center">
  <img src="docs/screenshots/home.png" width="22%" />
  <img src="docs/screenshots/game-light.png" width="22%" />
  <img src="docs/screenshots/game-dark.png" width="22%" />
  <img src="docs/screenshots/challenge.png" width="22%" />
</p>

## Highlights

- **Pure Kotlin Sudoku Engine (`:core:sudoku`)**
  - Fast backtracking + MRV uniqueness solver & generator for `4×4`, `6×6`, and `9×9` boards across 6 difficulty tiers (`Novice` to `Master`).
  - Human-logic step hint solver (`Naked Single`, `Hidden Single`, `Pointing / Claiming`, `Naked Pair`, `Chain Deduction`) with animated laser elimination rays on the grid.
- **Challenge Hub**
  - `Rank Trial` tier progression, `3-min Speed Blitz`, `One Life` sudden death, verified minimal `17-Clue Devil` puzzles, and seeded `Daily Peak`.
- **Fluid Craft & Adaptive UI (`:app`)**
  - Four smooth animated palettes (`Mist Blue`, `Parchment`, `Matcha Sage`, `Obsidian Gold`).
  - Live in-app **Chinese / English** switching (`中文` / `EN`) with zero activity restart.
  - Responsive dual-pane layout (floating capsule nav rail + right-hand 3×3 keypad) for **foldables, wide screens, and tablets**, plus state continuity across folds/rotations.
  - **Six game-inspired procedural sound packs (`44.1 kHz`)**: `Jump Bounce`, `Bubble Pop`, `Switch Snap`, `Go & Zen`, `Rhodes Keys`, and `Arcade Coin`, featuring rising pentatonic combo melodies and live preview.
  - Compact miniature board skin showcase cards (`v0.1.0`) with smooth animated palette transitions.
  - Elastic rightward swipe-back gesture, `BackHandler` navigation, and bespoke capsule top-bar icons.
- **Dual-Flavor Architecture & Privacy**
  - `store` flavor requests **only `VIBRATE`** (`0` network permission, no ads, no analytics SDKs) — built for Google Play, F-Droid, IzzyOnDroid, and Galaxy Store.
  - `direct` flavor adds optional in-app update checking, toggleable anonymous play statistics, and an opt-in **Global Leaderboard** with unique nicknames and Top-3 Crown Podium (`v0.1.0`).

## Build & Run

```bash
# Run core Sudoku engine & solver unit tests
./gradlew :core:sudoku:test

# Build debug APKs (direct & store flavors)
./gradlew :app:assembleDirectDebug :app:assembleStoreDebug
```

### Signed Release Build

Provide signing credentials via environment variables (`GRIDMUSE_KEYSTORE_PROPS` pointing to a standard properties file) or a gitignored `keystore.properties` in the project root (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`):

```bash
./gradlew :app:assembleDirectRelease :app:assembleStoreRelease
```

## License

Released under the [MIT License](LICENSE).
