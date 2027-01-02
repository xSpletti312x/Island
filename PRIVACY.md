# Privacy and permissions

Island needs no account, has no Internet permission, has cleartext network traffic disabled, and includes no advertising, analytics or crash-reporting SDK. It does not write song titles, artwork, lyrics, calls, notifications, routes, or usage history to disk. Only settings and generic media-filter status are stored in private app preferences. Cloud backup and device-transfer backup are excluded.

| Access | What Island does |
| --- | --- |
| Notification access | Android grants broad access that can include private messages. Island processes current-profile media activity, supported clock notifications, Google Maps navigation and the default dialer. Only bounded display fields, active notification identifiers and validated actions are kept transiently. It does not retain whole notification objects. |
| Display over other apps | Draws the island over other windows. Some apps block overlays. Sensitive Island windows use Android's secure-window flag and reject obscured touch events. |
| Usage access, optional | Reads recent app transitions only during active media playback, to hide Island when the player is in the foreground. |
| Phone status, optional | Detects ringing and active calls. Island requests no microphone, contacts, SMS, or call log permissions. |
| Accessibility, optional | Enables taps within the island in the status bar. Reading window contents, performing gestures and filtering key events are disabled in the service configuration. The service does not process accessibility events. |
| Boot completed | Requests reconnection to the Android notification listener after a restart or update only when Island is enabled and authorized. |

Lock screen display is **off by default**. If explicitly enabled, only generic activity indicators are shown; media title, lyrics, artwork, route details, call details, timer values and Island controls remain hidden until unlocked. Island does not snooze notifications while locked. Previously saved opt-in settings are respected, but the display is still redacted.

Users must grant sensitive Android permissions themselves. Turning Island off stops its rendering and clears transient activity state; it does not revoke Android's underlying permissions. Revoke them in Android settings at any time.

When an activity needs Island, a transparent, non-interactive one-pixel window observes system bar visibility. It does not record screen content or receive touches. Island does not fetch provided artwork URLs. Opening the original app, or controlling a streaming app, may cause that separate app to access its own network service.

Clear app storage or uninstall Island to erase local settings. No application can guarantee protection on a compromised or rooted device; operating-system permissions, accessibility tools and the user's device security also matter.
