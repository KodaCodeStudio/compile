[Setup]
AppId=KodaCodeStudio.MiDFixer
AppName=MiD Fixer
AppVersion=0.1.0
AppPublisher=KodaCodeStudio
DefaultDirName={autopf}\MiD Fixer
DisableDirPage=yes
DisableProgramGroupPage=yes
DisableWelcomePage=no
PrivilegesRequired=admin
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
MinVersion=10.0.22000
UninstallDisplayName=MiD Fixer
OutputDir=..\dist
OutputBaseFilename=MiD-Fixer-Setup
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
CloseApplications=no
InfoBeforeFile=notice.txt

[Files]
Source: "..\build\Release\MiDFixer.exe"; DestDir: "{app}"; Flags: ignoreversion
Source: "collect.ps1"; DestDir: "{app}"; Flags: ignoreversion

[Code]
function ServiceCommand(Args: String): Integer;
var
  Code: Integer;
begin
  if Exec(ExpandConstant('{app}\MiDFixer.exe'), Args, '', SW_HIDE, ewWaitUntilTerminated, Code) then
    Result := Code
  else
    Result := -1;
end;

function PrepareToInstall(var NeedsRestart: Boolean): String;
begin
  Result := '';
  if FileExists(ExpandConstant('{app}\MiDFixer.exe')) then
    if ServiceCommand('--stop') <> 0 then
      Result := 'Could not stop the existing MiD Fixer service.';
end;

procedure CurStepChanged(CurStep: TSetupStep);
var
  Code: Integer;
begin
  if CurStep = ssPostInstall then begin
    Code := ServiceCommand('--install');
    if Code <> 0 then
      RaiseException('MiD Fixer registration failed. Windows code ' + IntToStr(Code));
  end;
end;

function InitializeUninstall(): Boolean;
begin
  Result := ServiceCommand('--remove') = 0;
  if not Result then
    SuppressibleMsgBox('Could not remove MiD Fixer. Check service permissions.', mbError, MB_OK, IDOK);
end;
