# Dope

Personal Android ballistics app for a Samsung Galaxy Z Flip7: dope solver, EBR-7C MRAD reticle hold view, dope card,
environment with phone sensors, and truing (calibrating predictions to real impacts). Replaces `dope.py`.
See `DESIGN.md` for the design and the physics notes.

## Build and install

```powershell
# first time only: Android command-line SDK lives in %LOCALAPPDATA%\Android\Sdk (see local.properties)
.\gradlew.bat :app:assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

Unit tests (solver vs py-ballisticcalc reference trajectories):

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Regenerate the reference trajectories and drag tables (needs the `.venv` with py-ballisticcalc):

```powershell
.venv\Scripts\python.exe tools\gen_reference.py
```

## dope.py (original CLI)

```powershell
.venv\Scripts\python.exe dope.py --name "7mm RM 162 ELD-X" --g7 0.318 --weight 162 --diameter 0.284 --length 1.478 --mv 2975 --twist 9.25
```
