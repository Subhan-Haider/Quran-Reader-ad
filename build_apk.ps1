$ErrorActionPreference = 'Stop'
$jdkUrl = "https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.11%2B9/OpenJDK17U-jdk_x64_windows_hotspot_17.0.11_9.zip"
$jdkZip = "$env:TEMP\jdk17.zip"
$jdkDir = "$env:TEMP\jdk17"

if (-not (Test-Path "$jdkDir\jdk-17.0.11+9")) {
    Write-Host "Downloading JDK 17..."
    Invoke-WebRequest -Uri $jdkUrl -OutFile $jdkZip
    Write-Host "Extracting JDK 17..."
    Expand-Archive -Path $jdkZip -DestinationPath $jdkDir -Force
}

$env:JAVA_HOME = "$jdkDir\jdk-17.0.11+9"
Write-Host "JAVA_HOME set to $env:JAVA_HOME"

$gradleUrl = "https://services.gradle.org/distributions/gradle-9.3.1-bin.zip"
$gradleZip = "$env:TEMP\gradle931.zip"
$gradleDir = "$env:TEMP\gradle931"

if (-not (Test-Path "$gradleDir\gradle-9.3.1")) {
    Write-Host "Downloading Gradle 9.3.1..."
    Invoke-WebRequest -Uri $gradleUrl -OutFile $gradleZip
    Write-Host "Extracting Gradle..."
    Expand-Archive -Path $gradleZip -DestinationPath $gradleDir -Force
}

Write-Host "Starting Gradle Build..."
& "$gradleDir\gradle-9.3.1\bin\gradle.bat" assembleDebug
