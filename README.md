# Powerline
<p align="center">
  <img src="docs/Header.jpg" alt="Powerline — A command launcher for Android" width="100%">
</p>

## Overview
- A command launcher for Android, inspired by Spotlight.
- Keyboard first: open it with Alt+Space.
- Works in desktop mode too.

## Features
- **Apps**: lists your apps and finds them by any text in the app name or package name.
- **Bookmarks**: give an app, a link (any scheme: `https:`, `spotify:`, `mailto:`) or an intent an alias (`gd` for Google Drive, `wf` for `intent:#Intent;action=android.settings.WIFI_SETTINGS;end`); typing exactly that alias puts it first.
- **Calculator**: `12*3`, `200*10%`, `(1+2)/4`. Enter copies the result.
- **System**: Android settings pages by name (`wifi`, `battery`, `developer`). Two aliases are reserved for it: `set wifi` (settings pages only) and `info chrome` (an app's App info). Only pages your device has are listed.
- **Web search**: search engines defined by a URL query, so you can add your own. Each is reachable by its alias.
- **Share**: create your own aliases for sharing text to an app.
- **Chips and aliases**: reach each feature from its chip or by typing its alias.

## How to Use
1. Install the app.
2. Open Powerline and allow the accessibility permission.
3. Press Alt+Space on a physical keyboard.

## If it doesn't work
- On OSs with strict task management such as Xiaomi HyperOS, even accessibility services may be automatically killed. You may need to uncheck 'Pause app activity if unused' in App Info or set battery restrictions to 'No restrictions'.

## Support for non-Latin users(Optional)
- Search also matches package names, so Powerline is easy to use with an IME.
  - For example, an app named 「電話」 can be found by typing "Phone", from its package name `com.example.phone`.
- Powerline turns the IME off automatically when it opens.
  - Note: tested only with Gboard!

## Supported environments
### Requirements
- Android 8.0 or later
- A physical keyboard (USB or Bluetooth). On-screen keyboards cannot open Powerline.

### Tested on
- Android Studio emulator (virtual)
  - Desktop setup (like Pixel for desktop)
  - Android XR (the search panel floats in your space)
- Xiaomi Pad Mini (physical)
  - Tablet mode and Workstation mode
  - Gboard (US and Japanese)
- That is all so far. If something goes wrong on your device, please report it in [Issues](https://github.com/quartz1216/powerline/issues).

## Privacy
- The accessibility permission is used only to catch Alt+Space, to show the search panel on top of other apps, and to close it when you switch apps (it sees only the package name of the app in front).
- Powerline does not have the `INTERNET` permission. It cannot send anything anywhere.
- It does not read screen content and does not record keystrokes.
- The only data it keeps is your Powerline launch history and search settings, stored on the device.
- It shows no ads and contains no analytics or tracking SDKs.
- See [PRIVACY.md](PRIVACY.md) for details.

## Development
- The code of this app is written with [Claude Code](https://claude.com/claude-code).
- Powerline is an open project. Forks and pull requests are welcome, and you are welcome to use AI for them too.
- For bugs and ideas, open an [issue](https://github.com/quartz1216/powerline/issues).

## Publishing a GitHub Release

Configure the following repository secrets under **Settings → Secrets and variables → Actions**.

- `RELEASE_KEYSTORE_BASE64` — the release keystore encoded as base64.
- `RELEASE_STORE_PASSWORD` — the keystore password.
- `RELEASE_KEY_ALIAS` — the signing key alias.
- `RELEASE_KEY_PASSWORD` — the signing key password.

Use the same signing key as previous GitHub APKs so users can update in place.
Set `versionName` and increment `versionCode` in `app/build.gradle.kts` before tagging a release.
Once the workflow is on the commit to release, push a version tag such as `v2.1.0` to GitHub.
The workflow tests the app, builds and verifies a signed `Powerline.apk`, and attaches it to the
tag's GitHub Release. It creates the release with generated notes if needed.

## License
Copyright 2026 quxomiya

Licensed under the [Apache License, Version 2.0](LICENSE). The name "Powerline" and its logo are not covered by the license: if you publish a fork, please give it a different name and icon.
