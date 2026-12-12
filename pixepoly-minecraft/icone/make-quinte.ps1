# Disegna le "quinte" ai lati della pagina con i cubetti 3x3 del logo (erba, terra, pietra, tronco, foglie):
#   quinta-sx.png  collina a gradini con un albero, alta verso il bordo sinistro dello schermo
#   quinta-dx.png  scogliera con un albero e un'isoletta sospesa, alta verso il bordo destro
# Sfondo trasparente: il grigio lo mette il CSS. Uso:  powershell -ExecutionPolicy Bypass -File make-quinte.ps1
Add-Type -AssemblyName System.Drawing
$C = 7; $S = 2; $P = 3 * $C + 2 * $S + 2   # cella, spazio tra le celle, passo tra un cubetto e l'altro (27 px)
$COLS = 11; $ROWS = 40
function Col($r, $g, $b) { New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(255, $r, $g, $b)) }
$tinte = @{
  erba   = @((Col 111 211 75), (Col 92 182 60))
  terra  = @((Col 139 90 43), (Col 110 69 34))
  pietra = @((Col 96 99 106), (Col 80 83 90))
  tronco = @((Col 110 78 44), (Col 84 58 32))
  foglie = @((Col 76 160 52), (Col 58 132 42))
}
function Cubo($g, $col, $riga, $tipo) {
  # riga 0 = in basso; il disegno parte dal basso
  $x0 = $col * $P; $y0 = ($ROWS - 1 - $riga) * $P
  for ($r = 0; $r -lt 3; $r++) { for ($k = 0; $k -lt 3; $k++) {
    $t = $tipo
    if ($tipo -eq 'erba' -and $r -gt 0) { $t = 'terra' }
    if ($tipo -eq 'tronco') { $b = $tinte.tronco[$k % 2] } else { $b = $tinte[$t][($r + $k) % 2] }
    $g.FillRectangle($b, $x0 + $k * ($C + $S), $y0 + $r * ($C + $S), $C, $C)
  } }
}
function Quinta($file, $altezze, $alberi, $isole, $specchio) {
  $bmp = New-Object System.Drawing.Bitmap ($COLS * $P), ($ROWS * $P)
  $g = [System.Drawing.Graphics]::FromImage($bmp); $g.Clear([System.Drawing.Color]::Transparent)
  for ($colonna = 0; $colonna -lt $COLS; $colonna++) {
    $h = $altezze[$colonna]
    for ($r = 0; $r -lt $h; $r++) {
      $tipo = if ($r -eq $h - 1) { 'erba' } elseif ($r -lt 3 -or $r -lt $h - 6) { 'pietra' } else { 'terra' }
      Cubo $g $colonna $r $tipo
    }
  }
  foreach ($a in $alberi) {
    $ca = $a[0]; $base = $altezze[$ca]; $tr = $a[1]
    for ($i = 0; $i -lt $tr; $i++) { Cubo $g $ca ($base + $i) 'tronco' }
    for ($dc = -1; $dc -le 1; $dc++) { for ($dr = 0; $dr -lt 2; $dr++) { if ($ca + $dc -ge 0 -and $ca + $dc -lt $COLS) { Cubo $g ($ca + $dc) ($base + $tr + $dr) 'foglie' } } }
    Cubo $g $ca ($base + $tr + 2) 'foglie'
  }
  foreach ($is in $isole) {
    $c0 = $is[0]; $r0 = $is[1]; $w = $is[2]
    for ($k = 0; $k -lt $w; $k++) { Cubo $g ($c0 + $k) $r0 'erba' }
    for ($k = 1; $k -lt $w - 1; $k++) { Cubo $g ($c0 + $k) ($r0 - 1) 'terra' }
  }
  $g.Dispose()
  if ($specchio) { $bmp.RotateFlip('RotateNoneFlipX') }
  $bmp.Save((Join-Path $PSScriptRoot $file), [System.Drawing.Imaging.ImageFormat]::Png); $bmp.Dispose()
}
# colonne dal bordo dello schermo verso il contenuto
Quinta 'quinta-sx.png' @(24, 21, 19, 16, 13, 10, 8, 6, 4, 2, 1) @(,@(6, 3)) @(,@(5, 34, 3)) $false
Quinta 'quinta-dx.png' @(29, 27, 23, 20, 15, 12, 9, 6, 3, 2, 1) @(,@(5, 4)) @(@(4, 37, 4), @(8, 29, 2)) $true
"quinte: $($COLS * $P) x $($ROWS * $P) px"
