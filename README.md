# Boya Desk 2.0 for Windows x64

[Download the single NSIS installer](https://github.com/KodaCodeStudio/compile/raw/refs/heads/main/BoyaDesk-Setup.exe)

SHA-256 `201BB26F603289CC7ACE481216336653242994AF04789636B22900DCED61CF2F`

Run BoyaDesk-Setup.exe under your own account. It installs a native Rust background worker and a .NET Framework control panel. No ISO or separate Rust installation is needed. The installer is unsigned. Earlier BoyaRoute ISO and ZIP builds are superseded.

## Use

Choose Headset if your jack requires it. The installer migrates the previous BoyaRoute device pair and disables its login entry when recognized. Otherwise it looks for Realtek speakers and Jack Mic. Check the selected pair and choose Apply + auto-start if you want to change it. Use Refresh to discover newly added adapters. Pause stops automatic routing and removes its login entry. Closing the panel leaves routing active.

When both devices are active, the worker selects all Windows default playback and capture roles, including communications. This can replace virtual cable defaults. It checks about every 650 ms and allows manual changes after a short settling period. On disconnect or pause, it attempts to restore available previous defaults it changed. Per-app overrides still apply. The worker does not record audio. The panel reads peak levels and offers volume, mute, a Windows system sound test and links to Windows audio tools. The test may be silent if system sounds are disabled.

## Shared jacks

An analog mic has no unique BOYA ID. The worker matches Windows device IDs. If Speakers / Headphones is the only Realtek playback device, the driver may divert sound inside the codec while Windows reports success. The router cannot split that path, change jack wiring, or guarantee speaker playback. Check the microphone meter while speaking and listen at low volume. If the laptop goes silent, keep the laptop jack empty and use a USB adapter with a microphone-capable CTIA headset input. Choose its mic and the laptop Realtek output in Boya Desk. If the adapter always reports an active input, disconnect the USB end to trigger restoration.

## Maintenance

Close the panel before uninstalling through Windows Installed Apps. Removal restores a recognized previous router login entry if its files are still present. Configuration lives in %LOCALAPPDATA%\\BoyaDesk. No system services or kernel drivers are modified. The worker uses undocumented IPolicyConfig for default changes.

Build on Windows x64 with Rust stable, NSIS 3 and .NET Framework 4.x. Run desktop/build.ps1. On a machine with active playback and capture, use BoyaDesk-Setup.exe /S /VERIFY to extract to a temporary folder and probe both programs without installing. This checks API access, not acoustic playback.
