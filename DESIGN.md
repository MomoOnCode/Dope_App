# Dope — design notes

Personal Android ballistics app for a Samsung Galaxy Z Flip7, replacing `dope.py`.
Rifle: left-hand Remington 700, 7mm Remington Magnum, factory barrel (1:9.25" twist assumed).
Scope: Vortex Strike Eagle 5-25x56 FFP, EBR-7C MRAD reticle, 0.1 mrad clicks, 10 mrad per turret revolution.

## Stack

- Kotlin + Jetpack Compose, single module, `minSdk 34`, `targetSdk 36`. No backend, fully offline.
- Build with the Gradle wrapper and the Android command-line SDK (`%LOCALAPPDATA%\Android\Sdk`); no Android Studio.
  JDK 21 is pinned in `gradle.properties`. `./gradlew.bat :app:assembleDebug` then `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
- Persistence: one JSON file (`files/dope.json`) via kotlinx.serialization.

## Ballistics (`ballistics/`)

Point-mass 3-DOF RK4 solver written in Kotlin, mirroring py-ballisticcalc 3.1.1's RK4 engine:
standard G1/G7 drag tables with PCHIP interpolation, CIPM-2007 air density, lapse-rate density along the
trajectory, wind (clock direction → range + cross components), Miller stability + Litz spin drift, optional
Coriolis (needs latitude + azimuth), incline (look angle).

`tools/gen_reference.py` generates reference trajectories with py-ballisticcalc; `SolverReferenceTest` checks
the Kotlin solver against them (`./gradlew.bat :app:testDebugUnitTest`). Agreement is better than 0.001 mil.

Note: py-ballisticcalc's `Angular.Mil` is the NATO 6400 mil. The scope uses milliradians (`Angular.MRad`).
`dope.py` was fixed to use `MRad`; the old output was ~1.9 % high.

## Holds

- `elev = drop − zeroOffset` (zero offset = how high the group sits at zero range).
- Dial value = `elev / scopeTrackingFactor`, rounded to 0.1 mrad. Reticle holds are not tracking-corrected (etched glass).
- Drift (wind + spin + Coriolis) positive = bullet goes right → hold LEFT.
- Hold modes: dial elevation / hold wind (default), hold both on the tree, dial both.

## Truing (calibrating to real impacts)

1. Zero offset at 100 (group centre above/below aim in mils).
2. Muzzle velocity at mid range (500–700 yd, still well supersonic): enter the elevation that actually centred the group; the app back-solves MV.
3. BC factor at long range (900–1000+ yd), only after MV is trued.
4. Scope tracking factor from a tall-target test.
Each applied truing is logged on the profile with before/after values; "revert" clears all of them.

## Screens

1. **Solve** — profile + conditions strip, big distance (slider / ±10 / ±50 / type), ELEV and WIND holds in huge type, wind quick-adjust, secondary stats, hold-mode selector. In Flex mode (phone half folded, hinge horizontal) the reticle sits on the top half and the controls on the bottom.
2. **Reticle** — EBR-7C MRAD drawn to scale for the chosen magnification; orange marker = where to hold; tap reads a mil coordinate (for calling misses); pinch zoom; double-tap resets.
3. **Card** — dope table at a configurable step, tap a row to jump the solver there.
4. **Env** — temp / pressure / humidity / altitude / wind / incline / latitude / azimuth / Coriolis toggle; "read sensors" uses the barometer, GPS and compass; density altitude shown; save as the profile's zero conditions.
5. **More** — Rifle profiles (seeded with 7mm RM factory loads), Truing, Tools (mil ranging, mils↔inches, wind component), Settings.

## Not done yet / ideas

- Shot log that feeds truing.
- Export the card as an image.
- Cover-screen layout (needs Samsung Good Lock → MultiStar → "Launcher widget" to allow the app on the cover screen).
