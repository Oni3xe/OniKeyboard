# OniKeyboard

A private, offline Android keyboard with a cyberpunk HUD look. It never sends, stores or learns what you type.

OniKeyboard is part of the **Oni suite**, a set of Android apps built on [ChromeKit](https://github.com/Oni3xe/ChromeKit), so it shares its look and themes with OniLauncher and the other Oni apps.

<p align="center"><img src="docs/screenshots/keyboard.webp" alt="OniKeyboard" width="320"></p>

## Features

- **QWERTY** with two symbol pages and number hints on the top row. Long-press a letter for accents and symbols.
- **Smart Shift and Enter**: tap Shift once for one capital, twice for caps lock. Enter becomes Go, Search, Send, Next or Done to match the field.
- **English and French suggestions** from offline word lists. Tap the `EN`/`FR` box to switch.
- **Emoji panel** using your system's emoji.
- **Clipboard panel**: up to 10 recent text clips, kept on the device. Pin the ones you want to keep; the rest expire after an hour. Passwords and sensitive copies are never recorded.
- **Themes, glass and shadow** in Settings, or follow the theme of OniLauncher.

## Privacy

- No internet permission and no permissions of its own. No ads, analytics or crash reporting.
- Keystrokes go to the field you're typing in and nothing is kept: no history, no personal dictionary, no learning.
- Suggestions are hidden in password, number and phone fields.
- Settings and kept clips stay on the device and are excluded from backups.

## Install

Download the latest APK from the [GitHub releases page](https://github.com/Oni3xe/OniKeyboard/releases/latest). F-Droid and Play Store releases are planned.

Runs on Android 8.0+ (minSdk 26). After installing:

1. Open OniKeyboard and tap **Enable** to turn it on in the system keyboard settings.
2. Tap **Switch** to make it your current keyboard.
3. Try it in the test field, or in any app.

## Build

Requirements: JDK 21 and Android SDK platform 37.

```bash
git clone --recurse-submodules https://github.com/Oni3xe/OniKeyboard.git
cd OniKeyboard
./gradlew assembleDebug         # APK in app/build/outputs/apk/debug/
./gradlew testDebugUnitTest     # unit tests
./gradlew lintDebug             # lint
```

Already cloned without submodules? Run `git submodule update --init`.

### ChromeKit

[ChromeKit](https://github.com/Oni3xe/ChromeKit) is a git submodule at `chromekit/`, pinned to v1.6.0. It provides the design tokens, themes, fonts and shared HUD components. The token files listed in [`chromekit.json`](chromekit.json) are generated, so don't edit them by hand:

```bash
python3 chromekit/tools/gen_tokens.py --config chromekit.json --root .            # regenerate
python3 chromekit/tools/gen_tokens.py --config chromekit.json --root . --check    # verify
python3 chromekit/tools/check_standard.py --config chromekit.json --root .        # design rules
```

## License

OniKeyboard is free software under the [GNU General Public License v3.0](LICENSE).

The English and French word lists are the 12,000 most frequent words of the [Leipzig Corpora Collection](https://wortschatz.uni-leipzig.de) news lists (`eng_news_2020_100K`, `fra_news_2020_100K`), © Universität Leipzig, under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). See [NOTICE](NOTICE).

The Rajdhani and JetBrains Mono fonts come with ChromeKit under the SIL Open Font License 1.1 (see `chromekit/fonts/`).

The OniKeyboard name and logo are not covered by the licence. If you publish a fork, please give it a different name and icon.
