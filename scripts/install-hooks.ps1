# Installs EduCloud's version-controlled Git pre-commit secret-scanning hook locally.
$ErrorActionPreference = "Stop"

$repoRoot = (git rev-parse --show-toplevel).Trim()
$sourceHook = Join-Path $repoRoot "scripts\hooks\pre-commit"
$targetHook = Join-Path $repoRoot ".git\hooks\pre-commit"

if (-not (Test-Path $sourceHook)) {
    throw "Source hook not found: $sourceHook"
}

$content = [System.IO.File]::ReadAllText($sourceHook) -replace "`r`n", "`n"
[System.IO.File]::WriteAllText($targetHook, $content, [System.Text.UTF8Encoding]::new($false))
Write-Host "Installed pre-commit hook to $targetHook"

if (-not (Get-Command gitleaks -ErrorAction SilentlyContinue)) {
    Write-Host "Tip: Install Gitleaks for full secret scanning: winget install Gitleaks.Gitleaks"
}
