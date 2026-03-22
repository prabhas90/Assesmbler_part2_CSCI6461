# run-simulator.ps1
# Launches the CSCI 6461 Machine Simulator GUI.
# Usage: .\run-simulator.ps1

$JDK_BIN = "C:\Program Files\Java\jdk-17\bin"
if ($env:JAVA_HOME) {
    $JDK_BIN = "$env:JAVA_HOME\bin"
}
$JAR = Join-Path $PSScriptRoot "simulator.jar"

if (-not (Test-Path $JAR)) {
    Write-Host "[ERROR] simulator.jar not found. Run build-simulator.ps1 first."
    exit 1
}

Write-Host "Starting CSCI 6461 Simulator..."
if (Test-Path "$JDK_BIN\java.exe") {
    & "$JDK_BIN\java.exe" -jar $JAR
} else {
    java -jar $JAR
}
