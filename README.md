# msgRelay

An open-source messaging companion linking Google Voice to Samsung Wear OS.

Unofficial, independent project. Not affiliated with Google or Samsung. Apache-2.0 licensed.

## Prototype v0.1.0

Two native Kotlin Android applications, one for the phone and one for the watch. The phone reads Google Voice notifications with user-granted notification access and sends snapshots to the paired watch using the Wear OS Data Layer. Experimental replies use the original notification's reply action while it remains available.

## Build and install

Use Android Studio, JDK 17, Android SDK 35 and Gradle 8.9 (no wrapper included), or the GitHub Actions debug build. Run `gradle :phone:assembleDebug :watch:assembleDebug`. Both APKs must share the same application ID and signing certificate. Install both from the same build. Use ADB or Android Studio to install the watch APK. Debug APKs are for testing only; upgrades across CI runs may require uninstalling and losing local history because debug keys can change.

## First tests

1. Install both APKs and open both apps. Tap Send test to watch on the phone. Verify the test entry appears.
2. Grant msgRelay notification access on the phone. Android may require allowing restricted settings from the app info screen for sideloaded apps.
3. Have someone send a Google Voice text. Verify sender and body on the watch.
4. If Reply appears, send a harmless test reply while the original notification is still active. Confirm receipt independently; dispatch is not a delivery receipt.
5. Test dismissal, disconnection and multiple messages. Never post actual message content or phone numbers in issues.

Initial hardware targets: Galaxy Watch7 (SM-L300) and Galaxy S23 Ultra (SM-S918U). Compatibility not yet hardware-tested.

## Privacy and limitations

No analytics, developer server or Google credentials. Data Layer uses Google Play services and may use network transport. Notification access is broad at the OS level; msgRelay processes only Google Voice notifications. Watch history is stored in private app storage (not separately encrypted); clear history on the watch and revoke notification access on the phone to stop relaying.

Prototype: native views and recent notification snapshots, not full conversation threads. No existing inbox import, offline queue, MMS, watch alerts or reliable delivery confirmation. Notification parsing is heuristic; non-text Google Voice notifications may appear. Reply tokens are temporary and single-use; updated or dismissed notifications invalidate them. Reply functionality depends on Google Voice exposing a usable action. The project is not yet hardware-tested.
