# Read-only, local report. Run in Windows PowerShell 5.1.
param([ValidateSet('unplugged','inserted','headset')][string]$State='inserted')
$ErrorActionPreference='Stop'
$report=Join-Path ([Environment]::GetFolderPath('DesktopDirectory')) "MiD-$State.txt"
$bin=Join-Path $PSScriptRoot 'MiDFixer.exe'
Get-CimInstance Win32_ComputerSystem | Select-Object Manufacturer,Model | Format-List | Out-File $report
Get-CimInstance Win32_OperatingSystem | Select-Object Caption,BuildNumber | Format-List | Out-File $report -Append
Get-CimInstance Win32_PnPSignedDriver -Filter "DeviceClass='MEDIA'" |
    Select-Object DeviceName,HardwareID,DriverProviderName,DriverVersion,InfName |
    Format-List | Out-File $report -Append -Width 4096
$temp=[IO.Path]::GetTempFileName()
try {
    $p=Start-Process -FilePath $bin -ArgumentList '--probe' -NoNewWindow -Wait -PassThru -RedirectStandardOutput $temp
    Get-Content $temp -Encoding Unicode | Out-File $report -Append -Width 4096
    if ($p.ExitCode) {throw "Probe failed with exit code $($p.ExitCode)"}
} finally {Remove-Item -LiteralPath $temp}
Write-Output $report
