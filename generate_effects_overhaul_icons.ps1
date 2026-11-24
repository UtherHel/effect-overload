# Generate icons for Effects Overhaul mob effects.
# Output: 18x18 (vanilla mob effect texture size) PNGs in
#   common/src/main/resources/assets/effects_overhaul/textures/mob_effect/
#
# Visual language: each icon is an abstract pixel-art motif on a transparent
# background, in the spirit of vanilla mob effect icons. No literal shields or
# arrows — instead each effect has a distinctive curl / burst / shard shape and
# palette that reflects its semantics.
#
#   effect_resistance.png    - green inward-curling double swirl (a barrier closing in)
#   effect_immunity.png      - golden radiant starburst with halo (purification)
#   effect_vulnerability.png - red jagged broken shards radiating outward (cracked aura)
#   empowered_buffs.png      - upward golden flame ribbon with sparks (magnified buff)
#   weakened_buffs.png       - downward drooping purple wisp with falling drops (draining buff)

Add-Type -AssemblyName System.Drawing

$outputDir = "common/src/main/resources/assets/effects_overhaul/textures/mob_effect"
if (-not (Test-Path $outputDir)) { New-Item -ItemType Directory -Path $outputDir -Force | Out-Null }

$size = 18

# --------------------------------------------------------------------- helpers

function New-Bitmap {
    $bmp = New-Object System.Drawing.Bitmap($size, $size, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    for ($y = 0; $y -lt $size; $y++) {
        for ($x = 0; $x -lt $size; $x++) {
            $bmp.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(0,0,0,0))
        }
    }
    return $bmp
}

function Set-Px($bmp, $x, $y, $color) {
    $xi = [int]$x; $yi = [int]$y
    if ($xi -lt 0 -or $xi -ge $size -or $yi -lt 0 -or $yi -ge $size) { return }
    $bmp.SetPixel($xi, $yi, $color)
}

# Set pixel only if existing pixel is transparent or weaker.
function Layer-Px($bmp, $x, $y, $color, $priority) {
    $xi = [int]$x; $yi = [int]$y
    if ($xi -lt 0 -or $xi -ge $size -or $yi -lt 0 -or $yi -ge $size) { return }
    $existing = $bmp.GetPixel($xi, $yi)
    if ($existing.A -lt 200 -or $priority) {
        $bmp.SetPixel($xi, $yi, $color)
    }
}

function Save-Bitmap($bmp, $name) {
    $path = Join-Path $outputDir "$name.png"
    $bmp.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
    Write-Host "  generated $name.png" -ForegroundColor Green
}

function Paint-Grid($bmp, $rows, $palette) {
    for ($y = 0; $y -lt $rows.Count; $y++) {
        $row = $rows[$y]
        for ($x = 0; $x -lt $row.Length; $x++) {
            $ch = $row[$x]
            if ($ch -eq '.') { continue }
            $idx = [int][char]$ch - [int][char]'0'
            if ($idx -lt 0 -or $idx -ge $palette.Length) { continue }
            $color = $palette[$idx]
            if ($null -eq $color) { continue }
            Set-Px $bmp $x $y $color
        }
    }
}

# --------------------------------------------------------------------- palettes

function Palette([int[][]]$rgbList) {
    $arr = New-Object 'System.Drawing.Color[]' ($rgbList.Length + 1)
    $arr[0] = [System.Drawing.Color]::FromArgb(0, 0, 0, 0)
    for ($i = 0; $i -lt $rgbList.Length; $i++) {
        $rgb = $rgbList[$i]
        $arr[$i + 1] = [System.Drawing.Color]::FromArgb(255, $rgb[0], $rgb[1], $rgb[2])
    }
    return ,$arr
}

# --------------------------------------------------------------------- effect_resistance.png
# Two interlocking spirals coiling inward, like a layered ward.
$resistanceRows = @(
    '..................',
    '......111111......',
    '....1122222211....',
    '...112233332211...',
    '..1123344443321...',
    '..1234455544321...',
    '.11234555.4432211.',
    '.123455...5443211.',
    '.123455...5443221.',
    '.122344...5544321.',
    '.122344...5544321.',
    '.1122334555443211.',
    '.11234455554432111',
    '..1123344443321...',
    '..1112233332211...',
    '....1122222211....',
    '......111111......',
    '..................'
)
$resistancePalette = Palette @(
    @( 18,  46,  20),  # 1 outline (deep forest)
    @( 35,  90,  35),  # 2 dark green
    @( 60, 140,  55),  # 3 mid green
    @(110, 190,  85),  # 4 light green
    @(180, 235, 150)   # 5 highlight (pale lime)
)

# --------------------------------------------------------------------- effect_immunity.png
# 8-ray starburst with a halo, white-gold purifying aura.
$immunityRows = @(
    '..................',
    '........11........',
    '.....1..22..1.....',
    '..1..1..23..1..1..',
    '..11.11.34.11.11..',
    '...1.22.45.22.1...',
    '....1.234554.1....',
    '...122345554221...',
    '..1234555555432...',
    '..1234555555431...',
    '...122345554211...',
    '....1.234554.1....',
    '...1.22.45.22.1...',
    '..11.11.34.11.11..',
    '..1..1..23..1..1..',
    '.....1..22..1.....',
    '........11........',
    '..................'
)
$immunityPalette = Palette @(
    @(120,  90,  20),  # 1 dark gold outline
    @(190, 150,  50),  # 2 warm gold
    @(235, 200,  90),  # 3 bright gold
    @(255, 235, 150),  # 4 light gold
    @(255, 252, 230)   # 5 white-hot center
)

# --------------------------------------------------------------------- effect_vulnerability.png
# Four jagged red shards bursting outward from a cracked dark core.
$vulnerabilityRows = @(
    '..................',
    '..1...........1...',
    '.122.........221..',
    '.1234.......4321..',
    '..1234.....4321...',
    '...1234...4321....',
    '....12343332.1....',
    '.....12544521.....',
    '....1245555421....',
    '....1255555521....',
    '.....14555541.....',
    '....12344432.1....',
    '...1234...4321....',
    '..1234.....4321...',
    '.1234.......4321..',
    '.122.........221..',
    '..1...........1...',
    '..................'
)
$vulnerabilityPalette = Palette @(
    @( 30,   5,   5),  # 1 near-black outline
    @( 75,  15,  15),  # 2 deep blood
    @(140,  30,  30),  # 3 dark red
    @(195,  60,  50),  # 4 bright red
    @(245, 150, 110)   # 5 fiery highlight
)

# --------------------------------------------------------------------- empowered_buffs.png
# Tall upward flame ribbon with sparks above, golden — buffs are amplified.
$empoweredRows = @(
    '........11........',
    '........22........',
    '.......1331.......',
    '.......2442.......',
    '......133331......',
    '......244442......',
    '.....13355331.....',
    '.....24555542.....',
    '....1335555331....',
    '....2455555542....',
    '....2455555542....',
    '.....1334432......',
    '......122321......',
    '....1...11....1...',
    '...121.......121..',
    '....1.........1...',
    '..........1.......',
    '..................'
)
$empoweredPalette = Palette @(
    @(110,  60,  10),  # 1 deep amber outline
    @(180, 110,  20),  # 2 amber
    @(225, 165,  40),  # 3 mid gold
    @(250, 215,  90),  # 4 bright gold
    @(255, 250, 200)   # 5 incandescent core
)

# --------------------------------------------------------------------- weakened_buffs.png
# Drooping purple wisp with falling drops — buffs are draining away.
$weakenedRows = @(
    '..................',
    '......1......1....',
    '.....122....221...',
    '....12332..23321..',
    '....2344322443211.',
    '....2455442555221.',
    '....1245532455421.',
    '.....1233334554321',
    '......12233334432.',
    '.......1223334432.',
    '........122244321.',
    '.........11233211.',
    '..........122321..',
    '...........12211..',
    '............121...',
    '..1...........1...',
    '.121..............',
    '..1...............'
)
$weakenedPalette = Palette @(
    @( 35,  10,  55),  # 1 deep violet outline
    @( 70,  30,  95),  # 2 dark violet
    @(115,  60, 150),  # 3 mid violet
    @(165, 110, 200),  # 4 light violet
    @(220, 175, 230)   # 5 pale lilac highlight
)

# --------------------------------------------------------------------- generate

$bmp = New-Bitmap
Paint-Grid $bmp $resistanceRows $resistancePalette
Save-Bitmap $bmp "effect_resistance"

$bmp = New-Bitmap
Paint-Grid $bmp $immunityRows $immunityPalette
Save-Bitmap $bmp "effect_immunity"

$bmp = New-Bitmap
Paint-Grid $bmp $vulnerabilityRows $vulnerabilityPalette
Save-Bitmap $bmp "effect_vulnerability"

$bmp = New-Bitmap
Paint-Grid $bmp $empoweredRows $empoweredPalette
Save-Bitmap $bmp "empowered_buffs"

$bmp = New-Bitmap
Paint-Grid $bmp $weakenedRows $weakenedPalette
Save-Bitmap $bmp "weakened_buffs"

Write-Host ""
Write-Host "All Effects Overhaul mob effect icons generated in $outputDir" -ForegroundColor Cyan
