Add-Type -AssemblyName System.Drawing

$sourcePath = "C:\Users\setup\Videos\qqq\Quran-Reader\logo.png"
if (-Not (Test-Path $sourcePath)) {
    Write-Host "Source image not found!"
    exit 1
}

$img = [System.Drawing.Image]::FromFile($sourcePath)

$sizes = @{
    "mdpi"    = 48
    "hdpi"    = 72
    "xhdpi"   = 96
    "xxhdpi"  = 144
    "xxxhdpi" = 192
}

$baseRes = "C:\Users\setup\Videos\qqq\Quran-Reader\app\src\main\res"

# Generate mipmaps
foreach ($key in $sizes.Keys) {
    $size = $sizes[$key]
    $dir = "$baseRes\mipmap-$key"
    
    if (-Not (Test-Path $dir)) {
        New-Item -ItemType Directory -Path $dir | Out-Null
    }
    
    # Square icon
    $bmp = New-Object System.Drawing.Bitmap $size, $size
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g.DrawImage($img, 0, 0, $size, $size)
    $bmp.Save("$dir\ic_launcher.png", [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Save("$dir\ic_launcher_round.png", [System.Drawing.Imaging.ImageFormat]::Png)
    $g.Dispose()
    $bmp.Dispose()

    # Remove old webp icons
    if (Test-Path "$dir\ic_launcher.webp") { Remove-Item "$dir\ic_launcher.webp" }
    if (Test-Path "$dir\ic_launcher_round.webp") { Remove-Item "$dir\ic_launcher_round.webp" }
}

# Generate splash screen logo (288x288) in drawable
$drawableDir = "$baseRes\drawable"
if (-Not (Test-Path $drawableDir)) {
    New-Item -ItemType Directory -Path $drawableDir | Out-Null
}
$splashSize = 288
$bmp = New-Object System.Drawing.Bitmap $splashSize, $splashSize
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
$g.DrawImage($img, 0, 0, $splashSize, $splashSize)
$bmp.Save("$drawableDir\splash_logo.png", [System.Drawing.Imaging.ImageFormat]::Png)
$g.Dispose()
$bmp.Dispose()

$img.Dispose()

# Remove adaptive icons to use the generated PNGs for now
$anyDpiDir = "$baseRes\mipmap-anydpi-v26"
if (Test-Path "$anyDpiDir\ic_launcher.xml") { Remove-Item "$anyDpiDir\ic_launcher.xml" }
if (Test-Path "$anyDpiDir\ic_launcher_round.xml") { Remove-Item "$anyDpiDir\ic_launcher_round.xml" }

Write-Host "Icons generated successfully!"
