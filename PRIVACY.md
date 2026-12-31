# Privacy and permissions

Island has no Internet permission and requires no account. Preferences and a short media filter status are stored locally. The app does not write song lyrics, call logs or routes to disk. Opening another app through a notification may cause that app to go online.

| Access | What Island does |
| --- | --- |
| Notification access | Android grants broad access that can include private messages. Island looks for media sessions, calls, directions and timers. It temporarily retains selected notification objects in memory. Turning off an activity does not revoke the Android permission. |
| Display over other apps | Draws the island over other windows. Some apps block overlays. |
| Usage access | Reads app transitions to detect the foreground player. Navigation can work without this access. |
| Phone status, optional | Detects ringing and active calls. Island requests no microphone, contacts or call log permissions. |
| Accessibility, optional | Receives taps within the island in the status bar. Reading window contents, performing gestures and filtering key events are disabled in the service configuration. |
| Boot completed | Requests reconnection to the notification listener after a restart or update when Island is enabled and authorized. |

Lock screen display is enabled by default. People nearby may see titles, cover art, call status and timers and can control playback. Island hides route details and call buttons while locked. Turn off **Playback → Show on lock screen** to disable the display.

Revoke access in Android settings. Clear app storage or uninstall Island to erase local settings.

When an activity needs the island, a transparent, non-interactive one-pixel window observes system bar visibility. It does not record screen content or receive touches.
