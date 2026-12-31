# MiD Fixer

Windows 11 x64 hardware evaluation build for analog headset microphones such as the BOYA BY-M1. One installer, a native Windows service, and an optional local diagnostic. No resident UI, audio capture, loopback, network access, virtual device, or unsigned driver.

**Hardware support is unverified.** This is a limited routing implementation. It cannot guarantee speaker playback or force a vendor's Headset mode on all laptops. No model is certified yet. Standard analog jack data does not provide a reliable BOYA product ID. A conventional headset can also trigger speaker playback. Test privately before deployment.

## Get the setup EXE

Open GitHub Actions → MiD Fixer Windows setup → successful run → Artifacts. Extract MiD-Fixer-Setup.exe and run as administrator. It installs under Program Files, starts the MiDFixer service under LocalService and enables delayed automatic start. Uninstall from Installed apps. The evaluation installer is unsigned. Verify its SHA-256 against the build log before running it.

For unattended deployment from an elevated command prompt or a Windows Setup specialize RunSynchronous command, stage the EXE under %WINDIR%\Setup\Scripts and run

```bat
"%WINDIR%\Setup\Scripts\MiD-Fixer-Setup.exe" /VERYSILENT /SUPPRESSMSGBOXES /NORESTART /SP- /LOG="%WINDIR%\Temp\MiDFixer.log"
```

Use deploy/specialize.xml as a component merge example for an existing amd64 answer file. Choose an unused Order. Keep the original signed audio package, OEM extensions, APOs, services and any required control app. No ISO or OEM driver is distributed. The installer can defer startup if the endpoint builder dependency is unavailable during setup. Verify service startup after boot.

## What the service actually controls

It monitors Core Audio endpoint notifications and reconciles after a short delay, with periodic re-enumeration for missed events. It reads connector metadata from the driver. On one adapter it requires exactly one active external mic and one connected headphone/headset playback jack at the same reported location, each reporting 3.5 mm and presence detection, and an active integrated speaker. It requires a two-way IAudioOutputSelector directly linking those playback connectors. If a directly linked input selector is present it must connect the external and integrated microphones. The service selects the external source and speakers, reads back the settings and attempts rollback if a write fails. No sample conversion, gain, enhancement, format or default device settings are changed.

The driver must already expose the headset mic. Selecting a source on a multiplexer cannot retask an OEM jack. A separate microphone must already be selected by Windows or the recording app. Shared endpoints with no public selector, hidden vendor switches, physical speaker cutoff and separate Windows defaults without a hardware selector are outside this implementation. Even a successful selector write does not establish that the amplifier is audible. Windows or the OEM can later override the route. The service does not fight later changes during the same connection.

On confirmed unplug the service restores a changed input if still owned and leaves playback on the speakers rather than selecting an empty jack. A normal stop while connected attempts to undo both changes. Ownership is in memory. Removal of a topology, a crash, missed unplug/replug or driver reset may prevent restoration. There is no persistent registry override.

## Check a laptop before deployment

In an elevated Windows PowerShell window stop the service to isolate the driver. Run each collection at the indicated point. The script reads local metadata and writes three Desktop reports. Review device identifiers and names before sharing privately. Do not commit reports.

```powershell
Stop-Service MiDFixer
Set-Location "$env:ProgramFiles\MiD Fixer"
# Jack empty
.\collect.ps1 unplugged
# Insert BOYA, before accepting a vendor prompt
.\collect.ps1 inserted
# Select Headset if prompted
.\collect.ps1 headset
Start-Service MiDFixer
```

The --probe switch on MiDFixer.exe also works directly. State 1 means active, 2 disabled, 4 absent, 8 unplugged. Flow 0 is playback and 1 capture. Classifications 1–4 mean integrated mic, jack mic, speaker, jack playback. An unavailable pin or no eligible route generally means more driver support is needed. Eligibility is a topology check only.

Record while rubbing the lavalier lightly away from the laptop and confirm the recording uses the external microphone. Play low-volume sound through both speakers simultaneously. Confirm removal, reconnect, cold boot with the plug inserted, sleep/resume, ordinary headphones and a wired headset, Bluetooth and USB devices, a driver restart and uninstall. Stop deployment if a private stream moves unexpectedly or if the OEM requires manual action. Record model, subsystem ID, Windows build and driver versions for every tested configuration.

## Build from source

Use Visual Studio 2022 C++ desktop tools, a Windows 11 SDK, CMake 3.23+ and Inno Setup 6.3+ on x64 Windows. The build statically links the MSVC runtime.

```powershell
cmake -S . -B build -A x64
cmake --build build --config Release
ctest --test-dir build -C Release --output-on-failure
& "${env:ProgramFiles(x86)}\Inno Setup 6\ISCC.exe" deploy\setup.iss
```

The workflow tests registration on a Windows Server runner. Policy tests exercise selection, ambiguous layouts, readback, ownership and rollback. Neither test validates real acoustic behavior.

## Technical references

- [Windows device topologies](https://learn.microsoft.com/windows/win32/coreaudio/device-topologies)
- [Read-only jack description](https://learn.microsoft.com/windows-hardware/drivers/audio/ksproperty-jack-description)
- [Jack presence detection](https://learn.microsoft.com/windows-hardware/drivers/audio/ksjack-description2)
- [Hardware selector constraints](https://learn.microsoft.com/windows/win32/api/devicetopology/nf-devicetopology-iaudiooutputselector-setselection)
- [Windows endpoint selection](https://learn.microsoft.com/windows-hardware/drivers/audio/default-audio-endpoint-selection)
- [Example OEM headset dependencies](https://www.dell.com/support/kbdoc/en-us/000183947/)
