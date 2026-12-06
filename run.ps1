$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

$jar = Join-Path $PSScriptRoot "lib\mysql-connector-j-9.5.0.jar"
if (-not (Test-Path $jar)) {
    $downloadJar = Get-ChildItem (Join-Path $env:USERPROFILE "Downloads") -Filter "mysql-connector-j-9.5.0*.jar" -File -ErrorAction SilentlyContinue | Select-Object -First 1
    if (-not $downloadJar) {
        Write-Host "Khong tim thay MySQL Connector/J. Dat mysql-connector-j-9.5.0.jar vao thu muc lib." -ForegroundColor Red
        exit 1
    }
    New-Item -ItemType Directory -Force (Join-Path $PSScriptRoot "lib") | Out-Null
    Copy-Item $downloadJar.FullName $jar -Force
    Write-Host "Da sao chep JDBC: $($downloadJar.Name)"
}

New-Item -ItemType Directory -Force (Join-Path $PSScriptRoot "out") | Out-Null
$files = Get-ChildItem -Path (Join-Path $PSScriptRoot "src") -Recurse -File -Filter *.java | ForEach-Object { $_.FullName }
if (-not $files) { Write-Host "Khong tim thay ma nguon Java trong src." -ForegroundColor Red; exit 1 }
javac -encoding UTF-8 -cp $jar -d (Join-Path $PSScriptRoot "out") $files
if ($LASTEXITCODE -ne 0) { Write-Host "Bien dich that bai. Sua loi javac truoc khi chay." -ForegroundColor Red; exit $LASTEXITCODE }
java -cp "$(Join-Path $PSScriptRoot 'out');$jar" server.Server
