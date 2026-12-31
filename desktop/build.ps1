param([string]$Nsis = "${env:ProgramFiles(x86)}\NSIS\makensis.exe", [switch]$UseBuiltWorker)
$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
if (!$UseBuiltWorker) {
    rustc --edition 2021 -O -C strip=symbols worker.rs -o BoyaWorker.exe
    if ($LASTEXITCODE) { throw "Rust build failed" }
}
& "$env:windir\Microsoft.NET\Framework64\v4.0.30319\csc.exe" /nologo /optimize+ /target:winexe /out:BoyaDesk.exe Core.cs Panel.cs
if ($LASTEXITCODE) { throw "Control panel build failed" }
& $Nsis /V2 setup.nsi
if ($LASTEXITCODE) { throw "NSIS build failed" }
Get-FileHash .\BoyaDesk-Setup.exe
