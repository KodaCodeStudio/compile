# BOYA Route for Windows

**For the Latitude 5480 with a combined Realtek Speakers / Headphones output**, keep the laptop audio jack empty. Connect the BY-M1 to a USB sound adapter with a microphone-capable CTIA headset socket. Use Headset mode on that adapter if prompted. A headphone-only dongle cannot capture audio. Test the input meter in Windows Sound settings before installing.

The laptop's headset mode can electrically switch playback away from its speakers while Windows still shows the same output. This utility cannot override that switch or force jack recognition. If the driver exposes independent speakers and a jack mic, you can use those directly. A plain analog plug supplies no unique BOYA identifier.

## Install

1. Download [BoyaRoute.iso](https://github.com/KodaCodeStudio/compile/raw/refs/heads/main/BoyaRoute.iso) and double-click to mount it, or extract BoyaRoute.zip. This is a data disc, not bootable Windows media. The executables are unsigned. Source and build steps are included.
2. Run Check.cmd. Confirm your external input is active. The check reads device status and does not record sound.
3. Run Install.cmd. Pick the adapter microphone, then the laptop's Realtek speakers. Type YES. Use a dedicated adapter and unplug the USB end when finished if the input remains present without the mic.
4. Set apps to use system defaults. Play a quiet test sound and speak into the BOYA while checking the input meter. Restart apps that hold a previous device open. Eject the ISO after installation.
5. Run Remove.cmd from the package to stop the worker and remove login startup. If needed, reselect your previous defaults in Sound settings.

## Behavior

A per-user background process starts immediately and at sign-in via HKCU Run. It polls Core Audio about every 1.2 seconds. When both selected endpoint IDs become active it sets playback and recording defaults for console, multimedia and communications during a short settling period. This can replace virtual cable defaults. It leaves later manual changes alone. On disconnect or removal it attempts to restore still-available prior defaults it changed, if still selected. Windows may switch defaults before the worker sees the event. Reconfigure after device ID changes. No administrator rights, kernel driver, service changes, microphone recording or network connection are required.

Settings and last status are in %LOCALAPPDATA%\\BoyaRoute. Windows PolicyConfig is undocumented and may change. If routing fails, check the defaults manually. Missing jack prompts can also involve disabled Waves or Realtek services. Restoring prompts does not split a combined output.

## Build

On Windows with .NET Framework 4.x and Python 3, install pycdlib 1.23.0 with pip and run python build.py. The build compiles the setup console and windowless worker, runs a read-only endpoint check and verifies every packaged file.
