# KidsPlay APK: recovered behavior notes

These notes are based on the JADX output and APKTool Smali recovered from the original `kidsplay.apk`. They document behavior confirmed in bytecode; they are not a claim that the original source project has been reconstructed.

## Confirmed runtime and platform facts

- The recovered APK metadata reports `minSdkVersion: 24` and `targetSdkVersion: 36`.
- The APK is Kotlin + Jetpack Compose, not the Java/API 13 implementation described by `agent.md`.
- The manifest contains no INTERNET permission.
- The APK uses SharedPreferences for preferences and parental-control state.
- The application package contains a playback service, a boot receiver, a screen-time clock, a media library scanner, player screens, and a photo viewer.

## Recovered coroutine behavior

### MainActivity.KidsPlay screen-time loop

Smali: `smali_classes7/com/agon/app/MainActivity$KidsPlay$2$1.smali`

- If the clock is already blocked, calls `MainActivity.stopForLimit()`.
- While the UI is resumed, waits for `ScreenClock.nextTick(counting)`.
- Calls `ScreenClock.sync(counting)` after each wait.
- If the clock becomes blocked, stops playback.
- Exits the loop when the UI is no longer resumed.

### Gallery photo viewer slideshow

Smali: `smali_classes5/com/agon/app/ui/screens/GalleryKt$PhotoViewer$3$1.smali`

- Runs only while slideshow state is enabled, the viewer is active, and the item count is greater than one.
- Waits for the configured period on an active coroutine scope.
- Advances the pager with a 250 ms tween animation.
- Uses an anchor/offset calculation and the item count to wrap around the pager's duplicated boundary pages, implementing continuous looping.

### PIN lock countdown

Smali: `smali_classes5/com/agon/app/ui/screens/PinScreenKt$PinScreen$2$1.smali`

- While the lock countdown state is positive, delays 200 ms and refreshes it from `KidPrefs.secondsLocked`.
- When the countdown ends, clears the wrong-PIN error state if the attempts counter has returned to five.

### Playback progress gesture

Smali: `smali_classes5/com/agon/app/ui/screens/PlayersKt$Progress$1$2$1$1.smali`

- Waits for the first pointer-down event and consumes it.
- Converts the pointer's horizontal coordinate to a normalized fraction of the control width, clamped to 0..1.
- Updates the progress preview during pointer movement and invokes the progress tick callback.
- When the pointer is released, calls `PlaybackService.seek(fraction)` and clears the temporary touch state.

## ScreenClock behavior

Recovered from `ScreenClock.java`:

- Stores elapsed screen time, bonus minutes, and the day key in SharedPreferences.
- Uses monotonic elapsed realtime for measuring durations and wall-clock time for local midnight rollover.
- The allowance is `(dailyLimitMinutes + bonusMinutes) * 60,000`.
- The clock blocks when the configured limit is enabled and spent time reaches the allowance.
- While active, ticks at up to one-second intervals; while inactive and not blocked, it can sleep for up to 30 seconds.
- At local midnight, spent time and bonus time reset.
- The extension operation clamps the requested extension to 1..360 minutes.

## KidPrefs and PIN storage

Recovered from `KidPrefs.java`:

- Preferences use the SharedPreferences file named `kidsplay`.
- Defaults visible in the constructor: magic=false, immersive=true, sounds=true, boot=false, orientation=0, slideshow interval=5, daily limit=0, language=`ru`.
- PIN material is stored as Base64-encoded salt and derived hash, together with a KDF identifier; saving a PIN clears prior mistake/lockout fields.
- The implementation uses Java cryptography APIs, including PBKDF2-related classes in the recovered imports and method body.

## Recovery implications

1. These behaviors can be ported to Java without reproducing Compose coroutine machinery.
2. The screen-time and PIN rules should be covered by unit tests before UI work.
3. The photo slideshow should be implemented as an explicit index that wraps modulo the number of photos; this is simpler and safer than reproducing the Compose pager's sentinel pages.
4. The seek bar should preview the normalized position while dragging and commit the seek on release.
5. The recovered APK itself cannot satisfy the API 13 requirement: its declared minimum is API 24 and its UI depends on modern Compose/AndroidX. Meeting `agent.md` therefore requires a separate legacy-compatible Java implementation, not merely rebuilding JADX output.

## Outstanding work

- Inspect the remaining PIN verification and lockout methods end-to-end, including exact KDF parameters and lock duration.
- Map the library scanner and URI/path handling against the API 13 and SAF requirements.
- Map PlaybackService state transitions, audio focus, repeat behavior, and error recovery.
- Create a clean Gradle project with a Java-only, API-13-compatible UI and storage layer.
- Build and test on API 13, 19, 29, 34, and 35. The original APK's successful decompilation is not evidence that such a port already builds.

### Exact PIN derivation and lockout parameters

Further inspection of the complete `KidPrefs` methods confirmed:

- A PIN must be exactly four decimal digits.
- A fresh 24-byte cryptographically random salt is generated for each saved PIN.
- PBKDF2 derives a 256-bit hash with 85,000 iterations.
- The algorithm is `PBKDF2WithHmacSHA256` on API 26+ and `PBKDF2WithHmacSHA1` on earlier Android versions.
- Hash comparison uses `MessageDigest.isEqual`.
- After the fifth failed attempt, the app starts a 30-second lockout and clears the mistake counter. Both wall-clock and monotonic deadlines are stored; the monotonic deadline is preferred when it is within a 30-second tolerance.
- A successful verification clears the failure and lockout fields.


## PlaybackService behavior

Recovered from `player/PlaybackService.java` and `player/PlayState.java`:

- Playback uses the platform `MediaPlayer` in a bound Android `Service`. Observable state includes the current entry, queue index/size, prepared/ready, playing, position, duration, progress ratio, and failure.
- `open(kind, number)` loads the selected catalog list for video or audio; photo is ignored. Empty queues set the failure state.
- `step(delta)` wraps the index modulo queue size, so previous/next navigation loops at both ends.
- The service remembers the last position per media-entry key in a SharedPreferences file named `positions`. It restores the saved position after preparation and removes the saved position at completion or when the position is zero.
- Seeking clamps the fraction to 0..1 and converts it to a millisecond offset using the known duration.
- The service requests audio focus, pauses on focus loss and noisy-audio/screen-off broadcasts, and can restore playback after focus gain when appropriate.
- Video playback requires a valid attached `Surface`; detaching it pauses playback and remembers whether it should resume.
- On successful completion, the service clears the remembered position and automatically loads the next queue item, wrapping to the first.
- On media errors or unsupported items, it skips to the next item after 90 ms. After every queue entry has failed, it exposes a failure state and pauses.
- Playback is prevented when the parental screen-time clock is blocked.
- On API 26+, the service promotes itself to a foreground service with a media notification while visible playback is active. Audio-focus APIs have an older-platform fallback.

## BootReceiver behavior

Recovered from `parental/BootReceiver.java`:

- Handles only `BOOT_COMPLETED`.
- Starts the app only when a PIN exists and the parent-enabled boot option is true.
- Below API 29 it attempts to launch the activity directly. On API 29+, direct launch is attempted only when the app is device owner.
- If direct launch is not permitted, it posts a notification that opens the app, provided notifications are enabled and notification channels are supported.
- The receiver does not start the app unconditionally; both the PIN and boot preference are gates.

## Recovery implications and next implementation steps

1. These behaviors can be ported to Java without reproducing Compose coroutine machinery.
2. Unit-test screen-time and PIN rules before UI work.
3. Implement slideshow as an explicit index that wraps modulo photo count.
4. The seek bar should preview normalized position while dragging and commit the seek on release.
5. The recovered APK cannot satisfy API 13: its declared minimum is API 24 and its UI depends on modern Compose/AndroidX. Meeting `agent.md` requires a separate legacy-compatible Java implementation, not merely rebuilding JADX output.
6. Next inspect the library scanner and URI/path handling against API 13 and SAF requirements, then inspect media-open timeout/state transitions before implementing the Java player.

