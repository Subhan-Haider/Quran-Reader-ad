Add-Type -AssemblyName System.Drawing

$sourceImagePath = "C:\Users\setup\Videos\qqq\Quran-Reader\logo.png"
$iconPath = "C:\Users\setup\Videos\qqq\Quran-Reader\play_store_icon.png"
$featureGraphicPath = "C:\Users\setup\Videos\qqq\Quran-Reader\play_store_feature_graphic.png"

# Load source image
$sourceImage = [System.Drawing.Image]::FromFile($sourceImagePath)

# 1. Generate 512x512 App Icon
$iconBitmap = New-Object System.Drawing.Bitmap(512, 512)
$iconGraphics = [System.Drawing.Graphics]::FromImage($iconBitmap)
$iconGraphics.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
$iconGraphics.Clear([System.Drawing.Color]::White)
$iconGraphics.DrawImage($sourceImage, 0, 0, 512, 512)
$iconBitmap.Save($iconPath, [System.Drawing.Imaging.ImageFormat]::Png)

$iconGraphics.Dispose()
$iconBitmap.Dispose()

# 2. Generate 1024x500 Feature Graphic
$featureBitmap = New-Object System.Drawing.Bitmap(1024, 500)
$featureGraphics = [System.Drawing.Graphics]::FromImage($featureBitmap)
$featureGraphics.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
$featureGraphics.Clear([System.Drawing.Color]::White)

# Center the logo in the feature graphic (e.g. 400x400 size)
$logoSize = 400
$xPos = (1024 - $logoSize) / 2
$yPos = (500 - $logoSize) / 2
$featureGraphics.DrawImage($sourceImage, $xPos, $yPos, $logoSize, $logoSize)
$featureBitmap.Save($featureGraphicPath, [System.Drawing.Imaging.ImageFormat]::Png)

$featureGraphics.Dispose()
$featureBitmap.Dispose()
$sourceImage.Dispose()

Write-Host "Play Store assets generated successfully!"
