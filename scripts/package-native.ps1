param(
    [string]$AppVersion = "1.0.0"
)

$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $PSScriptRoot
Set-Location $ProjectRoot

$CleanVersion = ($AppVersion -replace '^v', '') -replace '-.*$', ''
if ($CleanVersion -match '^\d+$') {
    $CleanVersion = "$CleanVersion.0.0"
} elseif ($CleanVersion -match '^\d+\.\d+$') {
    $CleanVersion = "$CleanVersion.0"
}

$AppName = "TicTacToe"
$OutputName = "TicTacToe-Windows"
$IconPath = Join-Path $ProjectRoot "packaging\icons\icon.ico"

Write-Host "==> [1/4] Building modular JAR & staging runtime modules (version $CleanVersion)..."
mvn -B clean package -Pjpackage-prep -DskipTests

$ModsDir = Join-Path $ProjectRoot "target\jpackage-mods"
$DistDir = Join-Path $ProjectRoot "target\dist"
if (Test-Path $DistDir) {
    Remove-Item -Recurse -Force $DistDir
}
New-Item -ItemType Directory -Path $DistDir | Out-Null

Get-ChildItem -Path $ModsDir -Filter "javafx-*.jar" | Where-Object { $_.Length -lt 2048 } | Remove-Item -Force
Get-ChildItem -Path (Join-Path $ProjectRoot "target") -Filter "TicTacToe-*.jar" | Copy-Item -Destination $ModsDir -Force

$JPackageBin = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME "bin\jpackage.exe" } else { "jpackage" }

Write-Host "==> [2/4] Running jpackage (--type app-image)..."
& $JPackageBin `
    --type "app-image" `
    --name $AppName `
    --app-version $CleanVersion `
    --vendor "TicTacToe Tactical" `
    --description "Tactical Tic-Tac-Toe with Minimax AI, 3x3-7x7 Boards, Undo/Redo, and Match History" `
    --dest $DistDir `
    --module-path $ModsDir `
    --module "com.dkostin.tictactoe/com.dkostin.tictactoe.TicTacToeApplication" `
    --add-modules "ch.qos.logback.classic" `
    --java-options "--enable-native-access=javafx.graphics" `
    --icon $IconPath

Write-Host "==> [3/4] Smoke-checking launcher & creating portable .zip archive..."
$BuiltDir = Join-Path $DistDir $AppName
$RenamedDir = Join-Path $DistDir $OutputName
Rename-Item -Path $BuiltDir -NewName $OutputName

$ExePath = Join-Path $RenamedDir "$AppName.exe"
if (-not (Test-Path $ExePath)) {
    throw "Expected native launcher missing: $ExePath"
}

$ZipPath = Join-Path $DistDir "$OutputName-$CleanVersion.zip"
if (Get-Command 7z -ErrorAction SilentlyContinue) {
    Push-Location $DistDir
    try {
        & 7z a -tzip "$OutputName-$CleanVersion.zip" $OutputName | Out-Null
    } finally {
        Pop-Location
    }
} else {
    Compress-Archive -Path $RenamedDir -DestinationPath $ZipPath -Force
}

Write-Host "==> [4/4] Portable Windows archive ready: $ZipPath"
Get-Item $ZipPath
