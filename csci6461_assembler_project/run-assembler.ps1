# run-assembler.ps1
# Runs the CSCI 6461 Assembler on a given .asm file.
# Usage: .\run-assembler.ps1 <path_to_asm_file>

param([string]$AsmFile)

$JDK_BIN = "C:\Program Files\Java\jdk-17\bin"
if ($env:JAVA_HOME) {
    $JDK_BIN = "$env:JAVA_HOME\bin"
}
$JAR = Join-Path $PSScriptRoot "simulator.jar"

if (-not (Test-Path $JAR)) {
    Write-Host "[ERROR] simulator.jar not found. Run build-simulator.ps1 first."
    exit 1
}

if ([string]::IsNullOrEmpty($AsmFile)) {
    Write-Host "Usage: .\run-assembler.ps1 <path_to_asm_file>"
    exit 1
}

if (-not (Test-Path $AsmFile)) {
    Write-Host "[ERROR] File not found: $AsmFile"
    exit 1
}

Write-Host "Assembling $AsmFile..."
if (Test-Path "$JDK_BIN\java.exe") {
    & "$JDK_BIN\java.exe" -cp $JAR com.csci6461.assembler.Assembler $AsmFile
} else {
    java -cp $JAR com.csci6461.assembler.Assembler $AsmFile
}