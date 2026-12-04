# Smart Reel Scroller v2 — Android 7+

Source project, not a compiled APK. Replaces timed scrolling with evidence-based reel completion. The default mode does not guess video duration or use a fixed scroll interval.

## Build
Open this folder in Android Studio. Install SDK platform 35 and JDK 17. Android Gradle Plugin 8.7.3 requires Gradle 8.9; choose an installed distribution or generate the wrapper using `gradle wrapper --gradle-version 8.9`. Build > Build APK(s), or `gradle :app:assembleDebug`. APK path: `app/build/outputs/apk/debug/app-debug.apk`.
Alternatively, upload the project contents (including hidden `.github`) to your own private GitHub repository. Run Actions > Build Android APK > Run workflow. Download the Smart-Auto-Scroller-APK artifact and extract app-debug.apk.

## Use
1. Install the APK you build and trust. Open Smart Auto Scroller; enable its Accessibility Service. Android may require allowing restricted settings for sideloaded apps.
2. Optional: enable Smart Reel Playback Access under notification access. This grants broad notification access at OS level; the app uses it only to query media playback sessions and does not inspect or store notifications. Leave it off if not needed.
3. Open the target reel app and start a reel. Press Start on the floating controller. It locks to the chosen package.
4. It watches accessible video progress or a matching media session in a recognizable player UI. It advances on observed full completion, an explicit end marker following observed playback, or a near-end to near-start loop transition. The service checks for ads first: waits for a recognized enabled skip/close control, then resets reel detection and waits for content again. Sponsored feed cards with an exposed sponsored label and recognizable reel UI can be skipped. Next manually advances when needed. Pause stops automation; switching apps/locking the phone pauses; X disables the service.

## Limitations and privacy
No internet permission, screenshots, screen recording, or persistent content collection. UI labels and transient media identifiers are processed locally. This is a prototype, not an app-specific integration or a Play Store approved app. It has not been compiled or tested on a device. Pure Java logic smoke tests passed. Some apps (including reel feeds) may not expose accessible video progress, replay signals, media sessions, or ad buttons. In that case use Next/manual ad dismissal; the app deliberately does not use timed scrolling as fallback. A looping reel may briefly restart before a loop is recognized. Seeking from near end to beginning can resemble completion; stale or ambiguous progress can prevent advancing. After a swipe it requires evidence of a changed reel identity or reset progress; if identity is hidden it may wait for manual Next. Ad markers can be misidentified; in-feed sponsored labels are heuristics, not verified app-specific signals. Generic Play/Close/Continue is only considered near a recognized ad marker; use caution. The optional media session might correspond to other playback within the same app. No ad timers are bypassed. No guarantee of detection on Instagram/Facebook/YouTube or another app. Avoid payment or sensitive screens. A gesture in flight may finish after pausing. 

## Pure Java tests
`javac -d /tmp/reel-tests app/src/main/java/in/smartscroll/app/{AdRules,ReelDetector}.java tests/ReelDetectorTest.java` then `java -cp /tmp/reel-tests in.smartscroll.app.ReelDetectorTest` (Bash, JDK 17).
