# Testing Island

## Automated checks

Run `./gradlew :app:testDebugUnitTest` with JDK 17 and SDK 36. The tests in `tests/` cover media filtering, session selection, timeline math, notification action checks and route recognition. German and English notification samples exercise both input languages. The interface stays in English.

## Device checks

- Install the new package and grant permissions. Disable the old overlay first.
- Start playback, expand the player, then enter an immersive video or game. Verify that the island and touch targets disappear and return after leaving fullscreen. Check both orientations, a paused session and the lock screen.
- Try both themes, all accent colors, large and small islands and the compact player. Changing lyrics should leave the controls in place.
- Play a song, leave the player, pause for several minutes and unlock the device. Resume playback, seek and stop the session. Repeat with a second player.
- Connect headphones, start a timer and place a call. Verify that calls take priority. Check that call actions disappear on the lock screen.
- Start navigation in Google Maps, check the status in Island, return to Maps, then lock the phone. Check that directions are hidden while locked and disappear when navigation ends.
- Revoke notification access and overlay access separately. Verify that Island stops displaying protected content.

## Release notes

The APK was built with the Kotlin compiler, AAPT2, D8, zipalign and apksigner. The Kotlin checks were run separately. A clean Gradle build, Android lint and device testing remain to be verified. The source review is limited to the project files and does not constitute a full security audit.

Keep signing keys, local SDK paths and credentials out of commits. Review store requirements for accessibility and sensitive permissions before distribution.
