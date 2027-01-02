# Island security and stability review

**Reviewed:** 2027-01-02. **Original version:** 2.0.9 (main snapshot `fb493096a3c76abf59a3ce61976cbc325ccf5fd5`). **Hardened version:** 2.0.10 (version code 22).

This is a source review, targeted secret and privacy scan, binary inspection, compiler/test run and a security-hardening pass. It is not a guarantee of absolute security or an independent penetration test.

## Findings and remediation

| Area | Finding in 2.0.9 | 2.0.10 mitigation |
| --- | --- | --- |
| Lock screen privacy | Media metadata and controls were visible by default. | Opt-in only, redacted generic indicators, non-touchable while locked; no metadata extraction or snooze on the lock screen. |
| Notification trust | General navigation/call/timer notifications could trigger an Island mode. | Navigation requires the Google Maps package; calls use the Android default dialer or Telecom state; timers use supported clock packages. Other Android profiles are excluded. The known package names rely on Android package identity; this does not authenticate a device owner's trusted apps against a compromised OS. |
| Action integrity | The cached notification and controller could become stale between the render and the tap. | Revalidate listener and overlay access, app state, device lock, attachment and current target. Notification actions must have the same creator package, UID and user. Commands are constrained to the active media session's declared actions, and the seek checks the current track. |
| UI protection | The overlay was capturable and some controls accepted obscured taps. | Secure-window flag, sensitive accessibility data on supported Android versions, and rejection of fully/partially obscured touches. |
| Data minimization | Whole notification objects could be cached; usage history was queried regularly. | Retain only bounded activity display fields and validated actions in RAM; clear data on disable, lock transition, disconnect and permission loss. Usage access is optional and queried only during active playback, with a shorter initial interval and throttling. |
| Backups | Application backup was disabled but explicit device-transfer rules were missing. | Explicit cloud and device-transfer exclusions; no personal content persisted. Cleartext traffic is disabled in addition to the absence of Internet permission. |
| Stability | Stale windows or controller state could persist after failures; untrusted notifications, extreme text or artwork and narrow displays needed more defensive handling. | Fail-closed cleanup, isolated notification parsing, bounded text and artwork, safe geometry, invalid-speed handling, and rate-limited verified media snoozing. |
| Build chain | Gradle 8.11.1 was affected by known build-tool security advisories. | Upgrade the wrapper distribution and official wrapper JAR to 8.14.9 with verified SHA-256 checksums. Constrain repository configuration and add source guardrails. |

The old Gradle version has high-severity build-tool advisories, including [GHSA-xwqc-3h47-hg64](https://github.com/gradle/gradle/security/advisories/GHSA-xwqc-3h47-hg64), [GHSA-mvvg-497x-hmj8](https://github.com/gradle/gradle/security/advisories/GHSA-mvvg-497x-hmj8), and [GHSA-j5m7-59rp-24f5](https://github.com/gradle/gradle/security/advisories/GHSA-j5m7-59rp-24f5). The critical [GHSA-586q-8676-p43g](https://github.com/gradle/gradle/security/advisories/GHSA-586q-8676-p43g) requires precompiled Kotlin DSL script plugins, which this project does not use; the wrapper is nevertheless updated to its patched version. The shipped 2.0.9 APK was built without Gradle. No critical **runtime** flaw or evidence of affected-binary compromise was identified.

## Privacy and artifact inspection

- All 54 files in the original repository snapshot were retrieved and their Git blob hashes checked. The three earlier commits added 14 distinct historical file versions, which were also inspected for sensitive strings. No hardcoded credentials, private signing key, private email, address or identifiable personal records were found. Public account aliases and ordinary commit metadata remain.
- The five existing PNG screenshots have no embedded metadata reported by the image decoder. They do show demonstration playback information, device status icons and times; these are not evidence of an app transmitting user data. Future screenshots should use fictional demonstration media and avoid personal context.
- The 2.0.9 APK's SHA-256 matches GitHub's published release digest. Its signature is valid. Its `classes.dex` was independently reproduced byte-for-byte from the reviewed Kotlin sources and the existing direct Android toolchain.
- The 2.0.10 APK has the same package ID and signing certificate as 2.0.9; version code 22 allows an in-place update. Its manifest grants only the same four declared permissions, not Internet, contacts, microphone, location or storage access. The DEX class inventory contains only Island and Kotlin standard-library classes.
- The notification listener and accessibility service are protected by Android signature-level binding permissions; the boot receiver is not exported. The accessibility service is configured without window content retrieval, gestures or key filtering.

## Checks completed

- Full Kotlin production source compiled against Android SDK 36.
- Seven existing deterministic test suites and the new security-policy suite passed: action policy, media filter (900 cases), fullscreen, placement, routes, session selection, timeline, and 157 authorization/source/text checks.
- `scripts/check-security.sh` passed (manifest, permissions, backup exclusions, accessibility configuration, and key-file guard).
- Official Gradle wrapper JAR checksum matched the Gradle 8.14.9 release-checksum table; the distribution checksum is pinned.
- The new APK was packaged with AAPT2/D8, aligned and signed with the established release certificate; APK signature, manifest and DEX contents were verified.
- Candidate APK SHA-256: `157c62fd4ba06b6d17ae3a4cce04d30471235809ae4c06cbc5ad031caafaf644`.

## Still required before store promotion

- Test on a real Android device (especially Android 17 / Pixel 10 and Android 11 minimum): music playback with and without usage access; accurate progress and actions; fullscreen and display changes; lock/unlock; notification, overlay and accessibility permission revocation; call actions with the default dialer; Google Maps and supported timers; media snoozing; headphones; reinstall/update and restart. Confirm secure windows and obscured controls work without blocking legitimate taps.
- Run a clean Gradle build, Android lint and a resolved dependency/SBOM vulnerability scan in an isolated build environment. The Android Gradle Plugin and its transitive **build-only** dependencies remain pinned at the existing versions pending a verified compatibility upgrade; public advisories may affect some build dependencies. They are not included in the audited APK. The complete Gradle dependency resolution and device checks could not be run in this review environment.
- Secure-window behavior and supported notification formats may vary across OEMs. Keep Android updated and grant only needed permissions. If a security-sensitive action is blocked, open the original app instead.

Run `./scripts/check-security.sh` and `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` with JDK 17 and Android SDK 36. Never commit signing material or credentials. Verify the release-signing certificate and the final APK SHA-256 before distribution.
