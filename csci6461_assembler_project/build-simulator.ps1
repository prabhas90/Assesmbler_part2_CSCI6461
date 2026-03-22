# build-simulator.ps1
# Compiles and packages the CSCI 6461 Machine Simulator.

$JDK_BIN = "C:\Program Files\Java\jdk-17\bin"
if ($env:JAVA_HOME) {
    $JDK_BIN = "$env:JAVA_HOME\bin"
}
$ROOT = $PSScriptRoot

Write-Host "=== CSCI 6461 Simulator Build ==="

# 1. Compile
Write-Host "[1/2] Compiling sources..."
$sources = (Get-ChildItem "$ROOT\src\main\java\com\csci6461\assembler\*.java",
    "$ROOT\src\main\java\com\csci6461\simulator\*.java" |
    Select-Object -ExpandProperty FullName)

New-Item -ItemType Directory -Force -Path "$ROOT\target\classes" | Out-Null

if (Test-Path "$JDK_BIN\javac.exe") {
    & "$JDK_BIN\javac.exe" -encoding UTF-8 -d "$ROOT\target\classes" -sourcepath "$ROOT\src\main\java" $sources 2>&1
} else {
    javac -encoding UTF-8 -d "$ROOT\target\classes" -sourcepath "$ROOT\src\main\java" $sources 2>&1
}

if ($LASTEXITCODE -ne 0) { Write-Host "[ERROR] Compilation failed."; exit 1 }

# 2. Package JAR
Write-Host "[2/2] Packaging simulator.jar..."
$mf = "Manifest-Version: 1.0`r`nMain-Class: com.csci6461.simulator.SimulatorMain`r`n`r`n"
[System.IO.File]::WriteAllText("$ROOT\_sim_mf.txt", $mf, [System.Text.Encoding]::ASCII)

if (Test-Path "$JDK_BIN\jar.exe") {
    & "$JDK_BIN\jar.exe" cfm "$ROOT\simulator.jar" "$ROOT\_sim_mf.txt" -C "$ROOT\target\classes" .
} else {
    jar cfm "$ROOT\simulator.jar" "$ROOT\_sim_mf.txt" -C "$ROOT\target\classes" .
}

Remove-Item "$ROOT\_sim_mf.txt" -ErrorAction SilentlyContinue

if ($LASTEXITCODE -ne 0) { Write-Host "[ERROR] JAR creation failed."; exit 1 }

$size = (Get-Item "$ROOT\simulator.jar").Length
Write-Host "[SUCCESS] simulator.jar created ($size bytes)"
Write-Host ""
Write-Host "Run with:  .\run-simulator.ps1"
Write-Host "       or: java -jar simulator.jar"
