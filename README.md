# Smart Reel Scroller V3 (Android source)

For personal hands-free reel viewing. Do not use to generate artificial ad traffic or revenue.

## Update an existing V2 repository
1. Extract this ZIP. Open the existing Smart-Reel-Scroller repository in GitHub Desktop (Show in Explorer).
2. Copy the contents of the extracted folder (not the outer folder) into that repository. Replace existing files, including `.github/workflows/build.yml`. Do not delete the repository's hidden `.git` directory.
3. Commit to main and Push origin. GitHub Actions → Build Android APK → latest successful run → Artifacts → Smart-Auto-Scroller-APK. Extract and install app-debug.apk.
4. A fresh GitHub runner may produce a differently signed debug APK. If Android refuses the update, uninstall the V2 app and install V3; enable accessibility again. Uninstalling removes old settings.

## Use
- Open V3, choose Smart mode (default), Fixed timer (1–300 seconds), or Smart + timer fallback. Timer modes may scroll before a reel ends. Timer fallback is used only when reliable progress is missing.
- Enable accessibility. Optional notification listener access enables playback metadata; no notification content is stored.
- Open the intended reel screen, press Start on the floating controller. Pause/Next are available. X disables the service. Switching apps pauses. Settings apply on the next Start.
- Smart mode first uses named accessibility playback controls or media session data. If unavailable, Android 11+ screenshot analysis looks for a thin bright played segment and darker remaining track in the lower portion of a recognizable reel UI. The detector looks for repeated forward movement and completion/loop evidence. A static line is not sufficient.
- Recognized ads pause scrolling; enabled Skip/Close actions with explicit ad labels, or generic Close/Continue/Play labels in a nearby ad context, may be tapped. Sponsored feed cards may be swiped in recognizable reel context. Unlabeled/hidden controls may need manual action. No forced skip of unskippable ads, no advertiser link clicks.

## Limitations
Visual line recognition is experimental and not calibrated against actual Instagram/Facebook/other app screenshots. It only supports a specific bright-on-dark, near-full-width horizontal track and may miss some reels, short loops, colored progress bars, hidden progress bars or screenshot-protected content. Reel context must be recognizable through Android accessibility. No guarantee of 100% detection. Fixed timer is not a proof of completion; it may scroll early. Timer pauses for recognized ads and explicit paused/buffering UI labels; undetected pauses/ads cannot be reliably handled. Screen pixels are processed in RAM, not stored or transmitted. No internet permission. Android SDK build and real-device testing were not performed here.

## Local pure Java checks
```
javac -d out app/src/main/java/in/smartscroll/app/{ReelDetector,VisualProgress,AdRules}.java tests/*.java
java -cp out in.smartscroll.app.ReelDetectorTest
java -cp out in.smartscroll.app.VisualProgressTest
```
14 previous checks and 17 synthetic visual checks passed. These are not Android integration tests.
