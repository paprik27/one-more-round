# Builds the Google Play graphics from raw emulator screenshots.
# Usage (Windows PowerShell):  powershell -ExecutionPolicy Bypass -File release\make-graphics.ps1 <folder with raw shots>
# Raw shots: 1080x2400 PNGs named 01-home.png, 02-poker.png ... (adb shell screencap).
# Output: release\screenshots\*.png (1080x1920), release\graphics\icon-512.png, feature-graphic-1024x500.png
param([string]$Raw = "$PSScriptRoot\..\backup\raw-shots")
Add-Type -AssemblyName System.Drawing
$ErrorActionPreference = 'Stop'

$bg     = [System.Drawing.ColorTranslator]::FromHtml('#0E0F14')
$amber  = [System.Drawing.ColorTranslator]::FromHtml('#F0BD7A')
$cream  = [System.Drawing.ColorTranslator]::FromHtml('#FFF4DC')
$red    = [System.Drawing.ColorTranslator]::FromHtml('#D9433B')
$navy   = [System.Drawing.ColorTranslator]::FromHtml('#1A1A22')
$white  = [System.Drawing.Color]::FromArgb(235, 236, 245)
$grey   = [System.Drawing.Color]::FromArgb(150, 155, 175)

function New-Canvas($w, $h) {
    $b = New-Object System.Drawing.Bitmap $w, $h, ([System.Drawing.Imaging.PixelFormat]::Format24bppRgb)
    $g = [System.Drawing.Graphics]::FromImage($b)
    $g.SmoothingMode = 'AntiAlias'; $g.InterpolationMode = 'HighQualityBicubic'
    $g.TextRenderingHint = 'AntiAliasGridFit'; $g.PixelOffsetMode = 'HighQuality'
    return $b, $g
}
function RoundRect($x, $y, $w, $h, $r) {
    $p = New-Object System.Drawing.Drawing2D.GraphicsPath
    $d = 2 * $r
    $p.AddArc($x, $y, $d, $d, 180, 90); $p.AddArc($x + $w - $d, $y, $d, $d, 270, 90)
    $p.AddArc($x + $w - $d, $y + $h - $d, $d, $d, 0, 90); $p.AddArc($x, $y + $h - $d, $d, $d, 90, 90)
    $p.CloseFigure(); return $p
}
# Draws the launcher icon (same shapes as res/drawable/ic_launcher_foreground.xml, 108-unit grid).
function Draw-Logo($g, $cx, $cy, $size) {
    $s = $size / 108.0
    $state = $g.Save()
    $g.TranslateTransform($cx - 54 * $s, $cy - 54 * $s); $g.ScaleTransform($s, $s)
    $pen = New-Object System.Drawing.Pen $amber, 5; $pen.StartCap = 'Round'; $pen.EndCap = 'Round'
    # arc from (67.5,30.62) the long way round to (37.8,32.4), radius 27 around (54,54)
    $a1 = [Math]::Atan2(30.62 - 54, 67.5 - 54) * 180 / [Math]::PI
    $a2 = [Math]::Atan2(32.4 - 54, 37.8 - 54) * 180 / [Math]::PI
    $sweep = $a2 - $a1; if ($sweep -lt 0) { $sweep += 360 }
    $g.DrawArc($pen, 27, 27, 54, 54, [single]$a1, [single]$sweep)
    $tri = [System.Drawing.PointF[]]@((New-Object System.Drawing.PointF 43.2, 28.0), (New-Object System.Drawing.PointF 32.2, 27.6), (New-Object System.Drawing.PointF 38.9, 38.6))
    $g.FillPolygon((New-Object System.Drawing.SolidBrush $amber), $tri)
    $g.TranslateTransform(54, 54); $g.RotateTransform(-12); $g.TranslateTransform(-54, -54)
    $g.FillPath((New-Object System.Drawing.SolidBrush $cream), (RoundRect 39 39 30 30 6))
    $g.FillEllipse((New-Object System.Drawing.SolidBrush $red), 49.5, 49.5, 9, 9)
    $g.Restore($state)
}

$out = Join-Path $PSScriptRoot 'screenshots'; New-Item -ItemType Directory -Force $out | Out-Null
$gfx = Join-Path $PSScriptRoot 'graphics';    New-Item -ItemType Directory -Force $gfx | Out-Null

# ---- Phone screenshots 1080x1920 with a caption ----
$shots = @(
    @('01-home',     'All your game night tools',      'Score counters, life totals, chips and dice'),
    @('02-poker',    'Poker chips on every phone',     'The table sees your bet, you see your stack'),
    @('03-dice',     'Roll any mix of dice',           'Coin, d4 to d100, every die and the total'),
    @('04-life',     'Life counter for 2 to 10',       'Everyone reads their own side of the phone'),
    @('05-bela',     'Bela score sheet',               'Mi : Vi, zvanja, bela, štiglja and pad'),
    @('06-settings', 'Make it yours',                  'Fonts, colours, game order, Do Not Disturb')
)
$titleFont = New-Object System.Drawing.Font 'Segoe UI Semibold', 60, ([System.Drawing.FontStyle]::Regular), ([System.Drawing.GraphicsUnit]::Pixel)
$subFont   = New-Object System.Drawing.Font 'Segoe UI', 36, ([System.Drawing.FontStyle]::Regular), ([System.Drawing.GraphicsUnit]::Pixel)
$center = New-Object System.Drawing.StringFormat; $center.Alignment = 'Center'
foreach ($s in $shots) {
    $src = Join-Path $Raw ($s[0] + '.png'); if (-not (Test-Path $src)) { Write-Host "skip $src"; continue }
    $img = [System.Drawing.Image]::FromFile((Resolve-Path $src))
    $b, $g = New-Canvas 1080 1920
    $g.Clear($bg)
    $g.DrawString($s[1], $titleFont, (New-Object System.Drawing.SolidBrush $white), (New-Object System.Drawing.RectangleF 0, 70, 1080, 90), $center)
    $g.DrawString($s[2], $subFont, (New-Object System.Drawing.SolidBrush $grey), (New-Object System.Drawing.RectangleF 0, 160, 1080, 60), $center)
    # crop status bar (0-130) and nav bar (2270-2400): 1080x2140, scale to height 1620
    $srcRect = New-Object System.Drawing.Rectangle 0, 130, 1080, 2140
    $h = 1620; $w = [int](1080 * $h / 2140); $x = [int]((1080 - $w) / 2); $y = 260
    $clip = RoundRect $x $y $w $h 40
    $g.FillPath((New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(60, 64, 80))), (RoundRect ($x - 6) ($y - 6) ($w + 12) ($h + 12) 46))
    $g.SetClip($clip)
    $g.DrawImage($img, (New-Object System.Drawing.Rectangle $x, $y, $w, $h), $srcRect, 'Pixel')
    $g.ResetClip()
    $b.Save((Join-Path $out ($s[0] + '.png')), [System.Drawing.Imaging.ImageFormat]::Png)
    $g.Dispose(); $b.Dispose(); $img.Dispose()
    Write-Host "made $($s[0])"
}

# ---- App icon 512x512 (Play adds its own rounded mask) ----
$b, $g = New-Canvas 512 512
$g.Clear($navy); Draw-Logo $g 256 256 (512 * 1.25)
$b.Save((Join-Path $gfx 'icon-512.png'), [System.Drawing.Imaging.ImageFormat]::Png); $g.Dispose(); $b.Dispose()

# ---- Feature graphic 1024x500 ----
$b, $g = New-Canvas 1024 500
$g.Clear($navy)
Draw-Logo $g 250 250 430
$big = New-Object System.Drawing.Font 'Segoe UI Semibold', 78, ([System.Drawing.FontStyle]::Regular), ([System.Drawing.GraphicsUnit]::Pixel)
$mid = New-Object System.Drawing.Font 'Segoe UI', 34, ([System.Drawing.FontStyle]::Regular), ([System.Drawing.GraphicsUnit]::Pixel)
$g.DrawString('One More', $big, (New-Object System.Drawing.SolidBrush $white), 450, 120)
$g.DrawString('Round', $big, (New-Object System.Drawing.SolidBrush $amber), 450, 210)
$g.DrawString('Scores, life, chips and dice', $mid, (New-Object System.Drawing.SolidBrush $grey), 456, 320)
$b.Save((Join-Path $gfx 'feature-graphic-1024x500.png'), [System.Drawing.Imaging.ImageFormat]::Png); $g.Dispose(); $b.Dispose()
Write-Host 'done'
