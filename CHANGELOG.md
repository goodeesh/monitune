# Changelog

All notable changes to MoniTune are recorded here. Versions before 1.0.0 were
development builds published to GitHub Releases; 1.0.0 is the first release
intended to sit and be used.

## 1.3.2

### Removed
- **Proportional density**: the option could not keep its promise. Any density change
  makes the HyperOS/MIUI launcher re-validate its icon grid and move icons to another page,
  even when the UI keeps its exact dp footprint, so the automatic mode is gone.
  Launcher-safe mode (density untouched) remains the way to keep icons in place; use the UI
  scale if you want a different density.

### Fixed
- **Fewer display changes when applying a profile**: the size and density are written in one
  step instead of going through a temporary intermediate size, so the screen no longer
  flashes a cramped layout while applying.

## 1.3.1

### Fixed
- **Display resets no longer run on the UI thread**: turning Force Landscape off, a
  safety-timeout revert and the screen-off revert now do their privileged work in the
  background, so the interface cannot stall while the rotation settings are written.
- **Root setups**: a failed `settings put` is reported as a failure instead of success, so
  a rotation restore that did not happen is retried on the next reset instead of being
  marked done.

## 1.3.0

### Added
- **Proportional density**: with launcher-safe mode on, density can now follow the
  resolution by the same factor (1440p @ 600 DPI becomes 1080p @ 450 DPI) instead
  of staying at the 1440p value, which kept the UI from cramping while still
  protecting the launcher grid.
- **Auto-reset on exit** now actually resets the display (it was only persisted).

### Fixed
- **Rotation lock was not restored**: resetting the display (manually, on
  disconnect, on exit, through the safety timeout, or by applying a profile with
  Force Landscape off) now puts back the auto-rotate/user-rotation settings that
  Force Landscape changed, instead of always leaving auto-rotate on. The
  previous values are captured before the lock is applied and restored exactly,
  including when the lock was applied through Shizuku without "Modify system
  settings".

Thanks to @foxsheep for the proportional density mode.

## 1.2.1

### Fixed
- **Crash on Disabling Auto-Apply**: Fixed crash when toggling off the Auto-apply switch.
- **Auto-Apply Re-Arm After Update**: Auto-apply now stays active automatically after updating the app.
- **Persistent "Update Available" Notice**: Fixed the update notice persisting after updating to the new release.
- **External Display Brightness**: Ensured phone dimming only adjusts the phone screen brightness so the external monitor/TV stays at full brightness.

### Changed
- **Dim Feature Description**: Updated feature title to "Dim phone screen" across all 18 languages to accurately reflect minimum brightness dimming rather than AMOLED-exclusive blackout.

## 1.2.0

### Added
- **Dim phone screen on connect**: Sub-option under **Auto-apply on connect** on the Home screen. When an external display is connected, phone screen brightness drops to minimum to reduce glare, save battery, and minimize heat while mirroring, without affecting external display brightness.
- **Brightness restoration failsafes**: Screen brightness automatically restores to its previous level when disconnecting, toggling the setting off, or rebooting.
- **Full localization**: The dimming sub-option is translated across all 18 supported languages.

## 1.1.0

### Added
- **Full Internationalization (i18n)**: MoniTune is now fully translated into 17 languages:
  - Brazilian Portuguese (`pt-BR`)
  - Simplified Chinese (`zh-CN`)
  - Traditional Chinese (`zh-TW`)
  - Spanish (`es`)
  - French (`fr`)
  - Italian (`it`)
  - German (`de`)
  - Dutch (`nl`)
  - Polish (`pl`)
  - Russian (`ru`)
  - Turkish (`tr`)
  - Japanese (`ja`)
  - Korean (`ko`)
  - Hindi (`hi`)
  - Arabic (`ar`, with full Right-to-Left layout support)
  - Indonesian (`id`)
  - Vietnamese (`vi`)
- **In-App Language Selector**: Under **Display → Appearance & Language**, select any language using native autonyms, or default to following system language.
- **Localized Background Notifications**: Android foreground service channels and notifications for external display detection and force-landscape overlays are now localized.

## 1.0.1

### Fixed
- The update check is now discoverable. It was a dim caption at the very
  bottom of the Home screen, which read as a label rather than something
  tappable. It is now a full-width **MoniTune <version>** row that says
  "Check for updates", plus a shortcut button in the app bar.
- After a check finds a newer version, the app bar button keeps a dot until
  you update, and the row highlights the available version.

### Added
- A test that fails the build if `lib/version.dart` and `pubspec.yaml` ever
  disagree about the version.

## 1.0.0

First stable release.

### Display
- Resolution presets (720p, 1080p, 1440p, 4K, ultrawide, native) plus a custom
  width/height.
- UI scale from 75% to 200%, with the resulting DPI shown live.
- **Launcher-safe mode** applies the resolution but leaves Android density
  untouched, so MIUI/HyperOS home-screen icons stay where they are.
- **Force Landscape** keeps the display in landscape over apps that lock
  themselves to portrait, including the HyperOS launcher and recents. Applied
  when you tap **Apply Test Profile**, never on the toggle.
- **Auto-apply on connect**: a background watcher applies the profile when a
  monitor connects and resets it when it disconnects.
- **15-second safety revert** unless you tap **Keep Settings**.

### Access
- Works with Shizuku (no root) or root (Magisk/KernelSU), and remembers a
  one-time permanent access grant so Shizuku is not needed afterwards.
- Battery-optimization exemption, to keep the auto-apply watcher reliable.

### Appearance
- Material 3 **expressive** theme generated from a single seed colour.
- **Material You**: on Android 12+ the app can take its colours from the
  wallpaper, re-read whenever the app returns to the foreground.
- Eight accent presets, three palette styles (Bold, Exact, Expressive) and a
  contrast boost, all under **Display → Appearance**.
- Themed (monochrome) launcher icon on Android 13+.
- Expressive motion: spring presses, a morphing selection control, spring page
  transitions and a morphing activity indicator — all respecting the system
  "remove animations" setting.
- Inter and JetBrains Mono bundled in-tree: no runtime font downloads.

### Updates
- **Check for updates** in the app (tap the version at the bottom of the Home
  screen) queries GitHub Releases. It is always manual: nothing is sent anywhere
  until you ask.

### Notes
- `INTERNET` is used only by that manual update check; see `NOTICE.md`.
- The test signing key is committed on purpose so that updates install over
  previous releases; it is not suitable for store publishing.
