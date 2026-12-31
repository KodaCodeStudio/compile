Unicode True
!include "MUI2.nsh"
!include "FileFunc.nsh"
!include "x64.nsh"
Name "Boya Desk"
OutFile "BoyaDesk-Setup.exe"
InstallDir "$LOCALAPPDATA\BoyaDesk"
RequestExecutionLevel user
SetCompressor /SOLID lzma
VIProductVersion "2.0.0.0"
VIAddVersionKey "FileDescription" "Boya Desk audio routing setup"
VIAddVersionKey "ProductName" "Boya Desk"
VIAddVersionKey "FileVersion" "2.0.0"
VIAddVersionKey "LegalCopyright" "KodaCodeStudio"
!define MUI_WELCOMEPAGE_TITLE "Set up Boya Desk"
!define MUI_WELCOMEPAGE_TEXT "Install the Rust background router and volume controls for your Windows account.$\r$\n$\r$\nSetup replaces the previous BoyaRoute startup entry and reuses its devices, or looks for Realtek speakers and Jack Mic. When both are active, all Windows default audio roles will switch to this pair.$\r$\n$\r$\nA shared headset jack may still mute the laptop speakers. Setup does not replace drivers."
!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_INSTFILES
!define MUI_FINISHPAGE_RUN "$INSTDIR\BoyaDesk.exe"
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "English"
!define KEY "Software\Microsoft\Windows\CurrentVersion\Uninstall\BoyaDesk"
Section "Boya Desk"
 ${IfNot} ${RunningX64}
  MessageBox MB_OK "64-bit Windows is required." /SD IDOK
  Abort
 ${EndIf}
 ${GetParameters} $0
 ClearErrors
 ${GetOptions} $0 "/VERIFY" $1
 ${IfNot} ${Errors}
  InitPluginsDir
  SetOutPath "$PLUGINSDIR"
  File "BoyaDesk.exe"
  File "BoyaWorker.exe"
  SetErrorLevel 7
  ExecWait '"$PLUGINSDIR\BoyaWorker.exe" --probe' $2
  IfErrors failed
  StrCmp $2 0 +2
  Goto failed
  ExecWait '"$PLUGINSDIR\BoyaDesk.exe" probe' $2
  IfErrors failed
  SetErrorLevel $2
  failed:
  Quit
 ${EndIf}
 StrCpy $INSTDIR "$LOCALAPPDATA\BoyaDesk"
 IfFileExists "$INSTDIR\BoyaDesk.exe" 0 fresh
 ExecWait '"$INSTDIR\BoyaDesk.exe" stop' $0
 StrCmp $0 0 fresh
 Abort "Close Boya Desk before upgrading."
 fresh:
 SetOutPath "$INSTDIR"
 File "BoyaDesk.exe"
 File "BoyaWorker.exe"
 WriteUninstaller "$INSTDIR\Uninstall.exe"
 CreateShortcut "$SMPROGRAMS\Boya Desk.lnk" "$INSTDIR\BoyaDesk.exe"
 CreateShortcut "$DESKTOP\Boya Desk.lnk" "$INSTDIR\BoyaDesk.exe"
 WriteRegStr HKCU "${KEY}" "DisplayName" "Boya Desk"
 WriteRegStr HKCU "${KEY}" "DisplayVersion" "2.0.0"
 WriteRegStr HKCU "${KEY}" "DisplayIcon" "$INSTDIR\BoyaDesk.exe"
 WriteRegStr HKCU "${KEY}" "UninstallString" '"$INSTDIR\Uninstall.exe"'
 ExecWait '"$INSTDIR\BoyaDesk.exe" setup' $0
 StrCmp $0 0 done
 MessageBox MB_OK "Automatic setup was unavailable. Choose your input and output in Boya Desk and click Apply + auto-start." /SD IDOK
 done:
SectionEnd
Section "Uninstall"
 ExecWait '"$INSTDIR\BoyaDesk.exe" remove' $0
 StrCmp $0 0 clean
 Abort "Unable to stop routing. Close Boya Desk and retry."
 clean:
 Delete "$SMPROGRAMS\Boya Desk.lnk"
 Delete "$DESKTOP\Boya Desk.lnk"
 Delete "$INSTDIR\BoyaDesk.exe"
 Delete "$INSTDIR\BoyaWorker.exe"
 Delete "$INSTDIR\route.txt"
 Delete "$INSTDIR\status.txt"
 Delete "$INSTDIR\legacy"
 Delete "$INSTDIR\stop"
 Delete "$INSTDIR\Uninstall.exe"
 RMDir "$INSTDIR"
 DeleteRegKey HKCU "${KEY}"
SectionEnd
