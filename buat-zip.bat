@echo off
REM ============================================================
REM  Membuat ATLAS.zip dari isi folder ini (Windows)
REM  Cukup klik dua kali file ini.
REM ============================================================
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "$src = '%~dp0';" ^
  "$parent = Split-Path -Parent $src.TrimEnd('\');" ^
  "$out = Join-Path $parent 'ATLAS.zip';" ^
  "if (Test-Path $out) { Remove-Item $out };" ^
  "Compress-Archive -Path (Join-Path $src '*') -DestinationPath $out -CompressionLevel Optimal;" ^
  "Write-Host ''; Write-Host ('Selesai: ' + $out)"
echo.
pause
