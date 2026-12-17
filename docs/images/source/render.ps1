# Renders the README images from the HTML sources in this folder.
# Usage (from this folder):  powershell -ExecutionPolicy Bypass -File .\render.ps1
# Needs Microsoft Edge (installed on Windows by default) and Python with Pillow.

$ErrorActionPreference = "Stop"
$here = $PSScriptRoot
$out  = Split-Path $here -Parent
$edge = "${env:ProgramFiles(x86)}\Microsoft\Edge\Application\msedge.exe"

$images = @(
    @{ name = "banner";       w = 1280; h = 640 },
    @{ name = "features";     w = 1280; h = 700 },
    @{ name = "how-it-works"; w = 1280; h = 380 }
)

foreach ($img in $images) {
    $src  = Join-Path $here "$($img.name).html"
    $dest = Join-Path $out  "$($img.name).png"
    $url  = "file:///" + ($src -replace '\\', '/')
    & $edge --headless=new --disable-gpu --hide-scrollbars --force-device-scale-factor=2 `
        --default-background-color=00000000 `
        --window-size="$($img.w),$($img.h)" --screenshot="$dest" $url | Out-Null
    Write-Host "rendered $dest"
}

# Small app icon for the README header
python -c "from PIL import Image; im=Image.open(r'$here\..\..\..\D-Zelo.png'); im.thumbnail((256,256)); im.save(r'$out\icon.png', optimize=True)"
Write-Host "rendered $out\icon.png"
