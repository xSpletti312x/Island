# Dynamic Island for Android

Island puts playback controls, directions, calls and countdowns around the front camera. Tap the island to expand it. The app runs on Android 11 and newer without a server or a separate companion app.

**Version 2.0.10 (security update)** · [PolyForm Noncommercial 1.0.0](LICENSE) · [Privacy](PRIVACY.md) · [Test guide](REVIEW.md) · [Third-party notices](THIRD_PARTY.md)

## Screenshots

<p align="center">
  <img src="docs/screenshots/dark-theme.png" width="180" alt="dark theme">
  <img src="docs/screenshots/light-theme.png" width="180" alt="light theme">
  <img src="docs/screenshots/violet-theme.png" width="180" alt="violet theme">
  <img src="docs/screenshots/playback-settings.png" width="180" alt="playback settings">
  <img src="docs/screenshots/expanded-player.png" width="180" alt="expanded player">
</p>

## License and reuse

Starting with version 2.0.8, the original project is licensed under the [PolyForm Noncommercial License 1.0.0](LICENSE). You may study, modify, distribute and incorporate the code into your own projects for noncommercial purposes, subject to the license terms and required notices. Commercial use requires separate permission from the copyright holder. This is source-available software; it is not an OSI-approved open-source license. Copies of earlier versions received under the MIT license retain their original license. Third-party components retain their respective licenses.

## Changes in 2.0.10

- Lock screen activity is opt-in and generic, with no Island actions until unlocked.
- Limit notification sources for navigation, calls and timers; revalidate actions and permissions at the moment of use.
- Protect Island content from ordinary screen capture and obscured touches; limit and clear temporary data.
- Make usage access optional; further harden playback, media filtering, service cleanup and backup rules.
- Update the Gradle wrapper to the patched 8.14.9 distribution and add security regression checks.
- See [the security review](REVIEW.md) for verified checks and remaining device-test requirements.

## Changes in 2.0.9

- Center the collapsed island around the actual camera cutout, with equal left and right extent.
- Reduce default compact widths to reserve more status bar space.
- The fullscreen rule remains unchanged. Orion Store hides the status bar by default; turn off Full screen in its visual settings to keep Island visible.

## Changes in 2.0.8

- Switch the original project to PolyForm Noncommercial 1.0.0 and update the bundled license notice.

## Changes in 2.0.7

- Shift the collapsed island 10 dp left of center to leave additional room for status icons.
- Limit its width on narrow displays using estimated space for status icons. Expanded panels remain centered.

## Changes in 2.0.6

Island hides all overlay controls when Android hides the status bar and restores them after fullscreen ends. Apps that leave the status bar visible may still show the island. Lock screen behavior follows the separate playback setting.

This version uses the new application ID `app.dynamicisland.overlay`. Disable the old island before enabling this installation. Android keeps settings and permissions separate.

## Get started

1. Open **Island** and turn on **Enable Island**.
2. Allow **Notification access** and **Display over other apps**. **Usage access** is optional: grant it only if you want Island to hide while the music app is in the foreground.
3. If taps in the status bar do not register, enable the optional **Island – Tap controls** accessibility service.
4. Choose **Dark**, **Light** or **System** under **Appearance**. Eight accent colors are available. **Black & white** uses white controls on dark surfaces and black controls on light surfaces.

Island uses English for its interface. Song titles, lyrics, directions and Android system dialogs keep their original language.

## Activities

| Activity | Behavior |
| --- | --- |
| Music | Start playback and leave the player. Tap the island to expand, skip or pause. Drag the timeline to seek when the player supports it. A paused session stays visible until the player stops it or Android removes it. |
| Calls | Incoming and ongoing calls take priority. Grant phone status access for additional detection. Call buttons require an unlocked phone and compatible actions from the default dialer. |
| Headphones | Connecting or disconnecting an audio output briefly shows its status. Some Bluetooth speakers also trigger this alert. |
| Navigation | Start turn-by-turn navigation in Google Maps. Directions can appear while Maps is open. To avoid misleading instructions from unrelated notifications, navigation is limited to Google Maps. |
| Timer | A supported clock app must supply an ongoing countdown notification (Google/AOSP Clock, Samsung Clock or OnePlus Clock). |

### Troubleshoot Google Maps

Start a route instead of leaving it in preview. Check **Activities → Navigation** for the current detection status. Use **Google Maps notifications** to allow directions. If Maps supplies no readable directions, Island cannot reconstruct them. The lock screen is off by default; opting in shows a generic activity indicator with no route details or controls.

### Hide the media card

This optional setting asks Android to snooze a matching media notification for one minute at a time. Disable **All players** to limit the filter to Square. The app checks the player package, user profile, session token and media notification category or verified media style. It will not snooze while locked. Android can keep the system media panel visible or restore a notification. Turning the filter off does not immediately undo an existing snooze.

## Build from source

Install JDK 17 and Android SDK Platform 36. Open the repository in Android Studio or configure ANDROID_HOME. The first build downloads dependencies.

On macOS or Linux run (the wrapper distribution and JAR are checksum-pinned):

```sh
./scripts/check-security.sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

On Windows use PowerShell

```powershell
.\\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

The 2.0.10 source is prepared for device testing; a tagged store release should be published only after those checks pass. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Its package name is `app.dynamicisland.overlay.debug`, so it can coexist with the release app. Enable only one overlay at a time. Keep your release signing key outside the repository.
