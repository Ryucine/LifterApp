# Compile and run Lifter (Windows PowerShell).
$ErrorActionPreference = "Stop"
$root = $PSScriptRoot

$sources = Get-ChildItem -Path (Join-Path $root "src") -Recurse -Filter *.java |
    ForEach-Object { $_.FullName }

javac -d (Join-Path $root "out") $sources
if ($?) {
    java -cp (Join-Path $root "out") lifter.Main
}
