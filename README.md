# GPT-8BP-Line

External Android screen-reader and overlay prototype for 8 Ball Pool.

## Build an APK
Push the project to the `main` branch or open **Actions → Android APK → Run workflow**. When the run completes, download the `GPT-8BP-Line-debug` artifact.

## Current status
- Kotlin Android application scaffold.
- Android MediaProjection capture with explicit user approval.
- Foreground capture service and transparent overlay.
- OpenCV line-candidate detection prototype.

## Development roadmap
1. Calibrate the table geometry for the S25 FE landscape layout.
2. Isolate the actual game-rendered guideline and anchor it to the cue ball.
3. Detect and track balls and pocket centres across frames.
4. Extend the actual guideline and simulate ball-to-ball and cushion collisions.
5. Add calibration controls and confidence indicators.

**Important:** the current line detector is only a prototype. It can select unrelated table edges or artwork and must not be treated as an accurate aiming guide. No collision or pocket prediction is implemented yet.
