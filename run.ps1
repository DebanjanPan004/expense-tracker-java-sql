$ErrorActionPreference = "Stop"

if (-not (Test-Path "out")) {
    New-Item -ItemType Directory -Force -Path "out" | Out-Null
}

$files = Get-ChildItem -Path "src" -Recurse -Filter "*.java" | ForEach-Object { $_.FullName }
javac -cp "lib\mysql-connector-j-8.4.0.jar" -d "out" $files
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

java -cp "out;lib\mysql-connector-j-8.4.0.jar" com.expensetracker.cli.ExpenseTrackerApp
