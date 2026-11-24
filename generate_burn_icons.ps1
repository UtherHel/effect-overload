# Generate burn effect icon: two dark background flames + bright foreground flame, scaled 1.5x
Add-Type -AssemblyName System.Drawing

$outputDir = "common/src/main/resources/assets/burn_overhaul/textures/mob_effect"
if (-not (Test-Path $outputDir)) { New-Item -ItemType Directory -Path $outputDir -Force | Out-Null }

$size = 32
$bmp = New-Object System.Drawing.Bitmap($size, $size, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
for ($y = 0; $y -lt $size; $y++) { for ($x = 0; $x -lt $size; $x++) { $bmp.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(0,0,0,0)) } }

# --- Dark palette (background flames) ---
$dkTip    = [System.Drawing.Color]::FromArgb(255, 40, 5, 0)
$dkDark   = [System.Drawing.Color]::FromArgb(255, 70, 10, 0)
$dkRed    = [System.Drawing.Color]::FromArgb(255, 100, 20, 0)
$dkDeep   = [System.Drawing.Color]::FromArgb(255, 120, 40, 0)
$dkOrange = [System.Drawing.Color]::FromArgb(255, 140, 60, 0)
$dkYellow = [System.Drawing.Color]::FromArgb(255, 160, 80, 10)
$dkWhite  = [System.Drawing.Color]::FromArgb(255, 180, 100, 20)

# --- Bright palette (foreground flame) ---
$brTip    = [System.Drawing.Color]::FromArgb(255, 90, 10, 0)
$brDark   = [System.Drawing.Color]::FromArgb(255, 140, 20, 0)
$brRed    = [System.Drawing.Color]::FromArgb(255, 200, 40, 0)
$brDeep   = [System.Drawing.Color]::FromArgb(255, 230, 100, 0)
$brOrange = [System.Drawing.Color]::FromArgb(255, 255, 160, 20)
$brYellow = [System.Drawing.Color]::FromArgb(255, 255, 240, 80)
$brWhite  = [System.Drawing.Color]::FromArgb(255, 255, 255, 230)

# Three-tongue flame shape data (variant 10 original coords)
# Each entry: x, y, colorIndex (0=tip,1=dark,2=red,3=deep,4=orange,5=yellow,6=white)
$flameShape = @(
    @(11,5,0),@(16,3,0),@(20,5,0),
    @(11,6,1),@(12,6,1),@(15,4,1),@(16,4,1),@(19,6,1),@(20,6,1),
    @(11,7,2),@(12,7,2),@(13,7,2),@(15,5,2),@(16,5,2),@(17,5,2),@(18,7,2),@(19,7,2),@(20,7,2),@(12,8,2),@(13,8,2),@(15,6,2),@(16,6,2),@(17,6,2),@(18,8,2),@(19,8,2),
    @(12,9,3),@(13,9,3),@(14,9,3),@(15,7,3),@(16,7,3),@(17,7,3),@(18,9,3),@(19,9,3),@(12,10,3),@(13,10,3),@(15,8,3),@(16,8,3),@(17,8,3),@(18,10,3),@(19,10,3),@(11,11,3),@(12,11,3),@(13,11,3),@(14,11,3),@(15,9,3),@(16,9,3),@(17,9,3),@(18,11,3),@(19,11,3),@(20,11,3),
    @(11,12,4),@(12,12,4),@(13,12,4),@(14,12,4),@(15,10,4),@(16,10,4),@(17,10,4),@(18,12,4),@(19,12,4),@(20,12,4),@(11,13,4),@(12,13,4),@(13,13,4),@(14,13,4),@(15,11,4),@(16,11,4),@(17,11,4),@(18,13,4),@(19,13,4),@(20,13,4),@(12,14,4),@(13,14,4),@(14,14,4),@(15,12,4),@(16,12,4),@(17,12,4),@(18,14,4),@(19,14,4),
    @(12,15,5),@(13,15,5),@(14,15,5),@(15,13,5),@(16,13,5),@(17,13,5),@(18,15,5),@(19,15,5),@(13,16,5),@(14,16,5),@(15,14,5),@(16,14,5),@(17,14,5),@(18,16,5),@(14,17,5),@(15,15,5),@(16,15,5),@(17,15,5),@(17,17,5),@(15,16,5),@(16,16,5),
    @(15,17,6),@(16,17,6),@(15,18,6),@(16,18,6)
)

# Function to draw flame with given palette, scale, center offset, and vertical squish
function Draw-Flame($bmp, $palette, $shape, $scale, $offsetX, $offsetY, $squishY) {
    $cx = 15.5; $cy = 11.0
    $ncx = 16.0 + $offsetX
    $ncy = 16.0 + $offsetY
    
    foreach ($p in $shape) {
        $ox = $p[0]; $oy = $p[1]; $ci = $p[2]
        $col = $palette[$ci]
        
        $sx = ($ox - $cx) * $scale
        $sy = ($oy - $cy) * $scale * $squishY
        
        $nx = [int]([Math]::Round($ncx + $sx))
        $ny = [int]([Math]::Round($ncy + $sy))
        
        # Draw 2x2 block
        for ($dy = 0; $dy -le 1; $dy++) {
            for ($dx = 0; $dx -le 1; $dx++) {
                $px = $nx + $dx; $py = $ny + $dy
                if ($px -ge 0 -and $px -lt $size -and $py -ge 0 -and $py -lt $size) {
                    $bmp.SetPixel($px, $py, $col)
                }
            }
        }
    }
}

$darkPalette = @($dkTip, $dkDark, $dkRed, $dkDeep, $dkOrange, $dkYellow, $dkWhite)
$brightPalette = @($brTip, $brDark, $brRed, $brDeep, $brOrange, $brYellow, $brWhite)

# Layer 1: Left dark flame (squished vertically 0.7, offset left)
Draw-Flame $bmp $darkPalette $flameShape 1.5 -5 2 0.7

# Layer 2: Right dark flame (squished vertically 0.7, offset right)
Draw-Flame $bmp $darkPalette $flameShape 1.5 5 2 0.7

# Layer 3: Bright foreground flame (full height, centered)
Draw-Flame $bmp $brightPalette $flameShape 1.5 0 0 1.0

# --- Add glow at the bottom (around white/yellow base pixels) ---
$ref = $bmp.Clone()
$glowColor = [System.Drawing.Color]::FromArgb(255, 255, 255, 200)

for ($y = 0; $y -lt $size; $y++) {
    for ($x = 0; $x -lt $size; $x++) {
        $px = $ref.GetPixel($x, $y)
        if ($px.A -lt 10) { continue }
        # Only glow from bright pixels (yellow/white base area)
        $brightness = $px.R * 0.3 + $px.G * 0.3 + $px.B * 0.1
        if ($brightness -lt 120) { continue }
        
        for ($gy = -3; $gy -le 3; $gy++) {
            for ($gx = -3; $gx -le 3; $gx++) {
                if ($gx -eq 0 -and $gy -eq 0) { continue }
                $tx = $x + $gx; $ty = $y + $gy
                if ($tx -lt 0 -or $tx -ge $size -or $ty -lt 0 -or $ty -ge $size) { continue }
                
                $target = $bmp.GetPixel($tx, $ty)
                if ($target.A -gt 100) { continue }
                
                $dist = [Math]::Sqrt($gx*$gx + $gy*$gy)
                if ($dist -gt 3.5) { continue }
                
                $alpha = [int](160 * (1.0 - $dist / 4.0))
                if ($alpha -lt 10) { continue }
                if ($target.A -ge $alpha) { continue }
                
                $bmp.SetPixel($tx, $ty, [System.Drawing.Color]::FromArgb($alpha, $glowColor.R, $glowColor.G, $glowColor.B))
            }
        }
    }
}
$ref.Dispose()

# Save
$outPath = Join-Path $outputDir "burn.png"
$bmp.Save($outPath, [System.Drawing.Imaging.ImageFormat]::Png)
$bmp.Dispose()

Write-Host "Generated: burn.png" -ForegroundColor Green
Write-Host "  - 2 dark squished flames (background, left+right)" -ForegroundColor DarkYellow
Write-Host "  - 1 bright flame (foreground, centered)" -ForegroundColor Yellow
Write-Host "Location: $outPath" -ForegroundColor Cyan
