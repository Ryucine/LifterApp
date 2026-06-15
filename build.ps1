# Compile and package Lifter into an executable jar (Windows PowerShell).
$ErrorActionPreference = "Stop"
$root = $PSScriptRoot

$sources = Get-ChildItem -Path (Join-Path $root "src") -Recurse -Filter *.java |
    ForEach-Object { $_.FullName }

# compile to out/ (UTF-8 so the Korean format names compile correctly)
javac -encoding UTF-8 -d (Join-Path $root "out") $sources
if ($?) {
    # bundle the compiled classes with lifter.Main as the entry point
    jar --create --file (Join-Path $root "lifter.jar") --main-class lifter.Main -C (Join-Path $root "out") .
    if ($?) { "Built lifter.jar  ->  run it with:  java -jar lifter.jar" }
}
