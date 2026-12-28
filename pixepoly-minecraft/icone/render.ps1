# Disegna un'icona 3D isometrica (o piatta) per ogni oggetto dei mod e crea un atlante unico.
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$here = $PSScriptRoot
$root = 'C:\Progetti\MinecraftAddOn'
$res = @{
  superpistoni = "$root\src\main\resources"; arredamento = "$root\arredamento\src\main\resources"
  asfalto = "$root\asfalto\src\main\resources"; cubodeltempo = "$root\cubo-del-tempo\src\main\resources"
  lastreverticali = "$root\lastre-verticali\src\main\resources"; nuvole = "$root\nuvole\src\main\resources"
  persiane = "$root\persiane\src\main\resources"
}
$vanilla = "$here\vanilla"
$S = 96

function Split-Ref($ref) { if ($ref -notmatch ':') { $ref = "minecraft:$ref" }; return $ref.Split(':', 2) }
function Find-Asset($kind, $ref, $ext) {
  $ns, $p = Split-Ref $ref
  $rel = "assets\$ns\$kind\$($p.Replace('/','\')).$ext"
  if ($ns -eq 'minecraft') { $f = Join-Path $vanilla $rel; if (Test-Path $f) { return $f } }
  foreach ($r in $res.Values) { $f = Join-Path $r $rel; if (Test-Path $f) { return $f } }
  return $null
}
$texCache = @{}
function Get-Bitmap($ref) {
  if ($texCache.ContainsKey($ref)) { return $texCache[$ref] }
  $f = Find-Asset 'textures' $ref 'png'; $bmp = $null
  if ($f) {
    $b = [System.Drawing.Bitmap]::FromFile($f)
    if ($b.Height -gt $b.Width -and ($b.Height % $b.Width) -eq 0 -and (Test-Path "$f.mcmeta")) {
      $c = New-Object System.Drawing.Bitmap $b.Width, $b.Width
      $g = [System.Drawing.Graphics]::FromImage($c); $g.DrawImage($b, (New-Object System.Drawing.Rectangle 0,0,$b.Width,$b.Width), (New-Object System.Drawing.Rectangle 0,0,$b.Width,$b.Width), 'Pixel'); $g.Dispose(); $bmp = $c
    } else { $bmp = $b }
  }
  $texCache[$ref] = $bmp; return $bmp
}
function Load-Model($ref) {
  $tex = @{}; $elements = $null; $flat = $false; $chain = @(); $cur = $ref; $guard = 0
  while ($cur -and $guard -lt 10) {
    $guard++
    $n = (Split-Ref $cur)[1]
    if ($n -match '^(item/generated|item/handheld|builtin/generated)$') { $flat = $true; break }
    $f = Find-Asset 'models' $cur 'json'; if (-not $f) { break }
    $j = Get-Content $f -Raw | ConvertFrom-Json; $chain += $j
    if ($null -eq $elements -and $j.elements) { $elements = $j.elements }
    $cur = $j.parent
  }
  [array]::Reverse($chain)
  foreach ($j in $chain) { if ($j.textures) { foreach ($p in $j.textures.PSObject.Properties) { $tex[$p.Name] = $p.Value } } }
  if ($elements) { $flat = $false }
  return @{ tex = $tex; elements = $elements; flat = $flat }
}
function Resolve-Var($tex, $v) {
  $g = 0
  while ($v -and $v.StartsWith('#') -and $g -lt 8) { $v = $tex[$v.Substring(1)]; $g++ }
  return $v
}
$c30 = 0.8660254; $s30 = 0.5
function Proj($x, $y, $z) { $a = ([double]$z - $x) * $c30; $b = (-[double]$y) - ([double]$x + $z) * $s30; return @($a, $b) }

function Draw-Face($g, $bmp, $uv, $rot, $pTL, $pTR, $pBL, $shade, $T) {
  $k = $bmp.Width / 16.0
  $u1 = $uv[0]*$k; $v1 = $uv[1]*$k; $u2 = $uv[2]*$k; $v2 = $uv[3]*$k
  $fx = $u1 -gt $u2; $fy = $v1 -gt $v2
  $x0 = [math]::Floor([math]::Min($u1,$u2)); $y0 = [math]::Floor([math]::Min($v1,$v2))
  $w = [math]::Max(1, [math]::Round([math]::Abs($u2-$u1))); $h = [math]::Max(1, [math]::Round([math]::Abs($v2-$v1)))
  if ($x0 + $w -gt $bmp.Width) { $w = $bmp.Width - $x0 }; if ($y0 + $h -gt $bmp.Height) { $h = $bmp.Height - $y0 }
  if ($w -le 0 -or $h -le 0) { return }
  if ($x0 -lt 0 -or $y0 -lt 0) { return }
  try { $sub = $bmp.Clone((New-Object System.Drawing.Rectangle ([int]$x0),([int]$y0),([int]$w),([int]$h)), $bmp.PixelFormat) } catch { return }
  if ($fx -and $fy) { $sub.RotateFlip('RotateNoneFlipXY') } elseif ($fx) { $sub.RotateFlip('RotateNoneFlipX') } elseif ($fy) { $sub.RotateFlip('RotateNoneFlipY') }
  switch ([int]$rot) { 90 { $sub.RotateFlip('Rotate90FlipNone') } 180 { $sub.RotateFlip('Rotate180FlipNone') } 270 { $sub.RotateFlip('Rotate270FlipNone') } }
  $pts = [System.Drawing.PointF[]]@(
    (New-Object System.Drawing.PointF ([float](& $T $pTL)[0]), ([float](& $T $pTL)[1])),
    (New-Object System.Drawing.PointF ([float](& $T $pTR)[0]), ([float](& $T $pTR)[1])),
    (New-Object System.Drawing.PointF ([float](& $T $pBL)[0]), ([float](& $T $pBL)[1])))
  $cm = New-Object System.Drawing.Imaging.ColorMatrix
  $cm.Matrix00 = $shade; $cm.Matrix11 = $shade; $cm.Matrix22 = $shade
  $ia = New-Object System.Drawing.Imaging.ImageAttributes; $ia.SetColorMatrix($cm)
  $ia.SetWrapMode('TileFlipXY')
  $g.DrawImage($sub, $pts, (New-Object System.Drawing.RectangleF 0,0,$sub.Width,$sub.Height), 'Pixel', $ia)
  $sub.Dispose(); $ia.Dispose()
}

function Render-Icon($key, $fallbackTex) {
  $ns, $id = $key.Split(':')
  $out = New-Object System.Drawing.Bitmap $S, $S
  $g = [System.Drawing.Graphics]::FromImage($out)
  $g.InterpolationMode = 'NearestNeighbor'; $g.PixelOffsetMode = 'Half'; $g.SmoothingMode = 'None'
  $model = $null
  $def = Join-Path $res[$ns] "assets\$ns\items\$id.json"
  if (Test-Path $def) { $m = [regex]::Match((Get-Content $def -Raw), '"model"\s*:\s*"([^"]+)"'); if ($m.Success) { $model = Load-Model $m.Groups[1].Value } }
  if (-not $model -or (-not $model.elements -and -not $model.flat)) { $alt = Load-Model "$($ns):block/$id"; if ($alt.elements) { $model = $alt } }
  $drawn = $false
  if ($model -and $model.elements) {
    $faces = @()
    foreach ($e in $model.elements) {
      $f = $e.from; $t = $e.to
      $cx = ($f[0]+$t[0])/2; $cz = ($f[2]+$t[2])/2; $cy = ($f[1]+$t[1])/2
      foreach ($side in 'up','north','west') {
        $fc = $e.faces.$side; if (-not $fc) { continue }
        $ref = Resolve-Var $model.tex $fc.texture; if (-not $ref -or $ref.StartsWith('#')) { continue }
        $bmp = Get-Bitmap $ref; if (-not $bmp) { continue }
        switch ($side) {
          'up'    { $tl = @($f[0],$t[1],$f[2]); $tr = @($t[0],$t[1],$f[2]); $bl = @($f[0],$t[1],$t[2]); $uv = @($f[0],$f[2],$t[0],$t[2]); $sh = 1.0 }
          'north' { $tl = @($t[0],$t[1],$f[2]); $tr = @($f[0],$t[1],$f[2]); $bl = @($t[0],$f[1],$f[2]); $uv = @((16-$t[0]),(16-$t[1]),(16-$f[0]),(16-$f[1])); $sh = 0.82 }
          'west'  { $tl = @($f[0],$t[1],$f[2]); $tr = @($f[0],$t[1],$t[2]); $bl = @($f[0],$f[1],$f[2]); $uv = @($f[2],(16-$t[1]),$t[2],(16-$f[1])); $sh = 0.64 }
        }
        if ($fc.uv) { $uv = @($fc.uv[0],$fc.uv[1],$fc.uv[2],$fc.uv[3]) }
        $faces += ,@{ bmp=$bmp; uv=$uv; rot=$(if ($fc.rotation) { $fc.rotation } else { 0 }); tl=(Proj $tl[0] $tl[1] $tl[2]); tr=(Proj $tr[0] $tr[1] $tr[2]); bl=(Proj $bl[0] $bl[1] $bl[2]); sh=$sh; d=($cx+$cz); y=$cy; side=$side }
      }
    }
    if ($faces.Count -gt 0) {
      $xs = @(); $ys = @()
      foreach ($fa in $faces) { foreach ($p in $fa.tl,$fa.tr,$fa.bl) { $xs += $p[0]; $ys += $p[1] }; $xs += ($fa.tr[0] + $fa.bl[0] - $fa.tl[0]); $ys += ($fa.tr[1] + $fa.bl[1] - $fa.tl[1]) }
      $minX = ($xs | Measure-Object -Minimum).Minimum; $maxX = ($xs | Measure-Object -Maximum).Maximum
      $minY = ($ys | Measure-Object -Minimum).Minimum; $maxY = ($ys | Measure-Object -Maximum).Maximum
      $sc = [math]::Min(($S-10)/[math]::Max(1,$maxX-$minX), ($S-10)/[math]::Max(1,$maxY-$minY))
      $offX = ($S - ($maxX-$minX)*$sc)/2 - $minX*$sc; $offY = ($S - ($maxY-$minY)*$sc)/2 - $minY*$sc
      $T = { param($p) $a = $p[0]*$sc + $offX; $b = $p[1]*$sc + $offY; @($a, $b) }.GetNewClosure()
      $order = @{ 'west' = 0; 'north' = 1; 'up' = 2 }
      foreach ($fa in ($faces | Sort-Object @{e={$_.d};Descending=$true}, @{e={$_.y}}, @{e={$order[$_.side]}})) {
        Draw-Face $g $fa.bmp $fa.uv $fa.rot $fa.tl $fa.tr $fa.bl $fa.sh $T
      }
      $drawn = $true
    }
  }
  if (-not $drawn) {
    $b = $null
    if ($model -and $model.flat -and $model.tex['layer0']) { $b = Get-Bitmap $model.tex['layer0'] }
    if (-not $b -and $fallbackTex) { $b = [System.Drawing.Bitmap]::FromFile($fallbackTex) }
    if ($b) { $m = 12; $g.DrawImage($b, (New-Object System.Drawing.Rectangle $m,$m,($S-2*$m),($S-2*$m)), (New-Object System.Drawing.Rectangle 0,0,$b.Width,([math]::Min($b.Width,$b.Height))), 'Pixel'); $drawn = $true }
  }
  $g.Dispose()
  return $out
}

$items = Import-Csv "$here\items.csv" | Where-Object { $_.key -notin @('superpistoni:testa_pistone','superpistoni:portale_ritorno','superpistoni:braccio_pistone_lungo','superpistoni:cubo_fluttuante','superpistoni:timone_di_casa','superpistoni:pietra_segreta','superpistoni:asse_segreta_quercia','superpistoni:asse_segreta_abete','superpistoni:blocco_monete_100','arredamento:luce_diffusa','asfalto:luce_diffusa') }
$cols = 16; $rows = [math]::Ceiling($items.Count / $cols)
$atlas = New-Object System.Drawing.Bitmap ($cols*$S), ($rows*$S)
$ga = [System.Drawing.Graphics]::FromImage($atlas)
$map = [ordered]@{}; $i = 0
New-Item -ItemType Directory -Force "$here\out" | Out-Null
foreach ($it in $items) {
  try { $ic = Render-Icon $it.key $it.tex } catch { Write-Warning "$($it.key): $_"; $ic = New-Object System.Drawing.Bitmap $S,$S }
  $x = ($i % $cols) * $S; $y = [math]::Floor($i / $cols) * $S
  $ga.DrawImageUnscaled($ic, $x, $y)
  $ic.Save("$here\out\$($it.key.Replace(':','_')).png", [System.Drawing.Imaging.ImageFormat]::Png); $ic.Dispose()
  $map[$it.key] = @{ i = $i; name = $it.name }; $i++
}
$ga.Dispose()
$atlas.Save("$here\atlas.png", [System.Drawing.Imaging.ImageFormat]::Png); $atlas.Dispose()
$map | ConvertTo-Json -Depth 3 | Set-Content "$here\atlas.json" -Encoding UTF8
"icone: $i  atlante: $($cols*$S)x$($rows*$S)  peso: $([math]::Round((Get-Item "$here\atlas.png").Length/1KB)) KB"
