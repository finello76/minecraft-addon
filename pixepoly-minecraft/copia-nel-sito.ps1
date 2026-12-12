# Copia le pagine generate (sito\) dentro il sito Pixepoly sul PC: C:\Progetti\Pixepoly\sito\www
#   www/minecraft/            pagina, galleria, immagini e zip (rimpiazzata ogni volta)
#   www/img/og/minecraft.png  immagine per i social
# e aggiunge /minecraft/ e /minecraft/galleria/ alla sitemap (sitemap.xml e la lista in tools/en.js che la rigenera).
# Prima di toccare file del sito ne salva una copia in pixepoly-minecraft\backup\.
# Uso:  powershell -ExecutionPolicy Bypass -File pixepoly-minecraft\copia-nel-sito.ps1
$ErrorActionPreference = 'Stop'
$here = $PSScriptRoot
$sito = 'C:\Progetti\Pixepoly\sito'
$www = Join-Path $sito 'www'
if (-not (Test-Path $www)) { throw "Non trovo il sito Pixepoly in $www" }

$backup = Join-Path $here ('backup\' + (Get-Date -Format 'yyyyMMdd-HHmmss'))
New-Item -ItemType Directory -Force $backup | Out-Null
foreach ($f in "$www\sitemap.xml", "$sito\tools\en.js") { Copy-Item $f $backup }

# pagine
$dest = Join-Path $www 'minecraft'
if (Test-Path $dest) { Remove-Item $dest -Recurse -Force }
Copy-Item "$here\sito\minecraft" $dest -Recurse
# versione inglese (usa le stesse immagini e gli stessi zip di /minecraft/)
$destEn = Join-Path $www 'en\minecraft'
if (Test-Path $destEn) { Remove-Item $destEn -Recurse -Force }
Copy-Item "$here\sito\en\minecraft" $destEn -Recurse
New-Item -ItemType Directory -Force "$www\img\og" | Out-Null
Copy-Item "$here\sito\img\og\minecraft.png" "$www\img\og\minecraft.png" -Force

# sitemap: la lista GAMES di en.js (cosi' resta anche quando en.js rigenera la sitemap) e sitemap.xml di adesso
$utf8 = New-Object Text.UTF8Encoding $false
$pagine = @('/minecraft/', '/minecraft/galleria/', '/en/minecraft/', '/en/minecraft/galleria/')
$en = [IO.File]::ReadAllText("$sito\tools\en.js", [Text.Encoding]::UTF8)
$riga = [regex]::Match($en, "const GAMES = \[[^\]]*\];")
if (-not $riga.Success) { Write-Warning ('en.js: non ho trovato la riga GAMES, aggiungi a mano ' + ($pagine -join ' ')) }
else {
  $nuova = $riga.Value
  foreach ($u in $pagine) { if (-not $nuova.Contains("'$u'")) { $nuova = $nuova.Replace('];', ", '$u'];") } }
  if ($nuova -ne $riga.Value) { [IO.File]::WriteAllText("$sito\tools\en.js", $en.Replace($riga.Value, $nuova), $utf8) }
}
$sm = [IO.File]::ReadAllText("$www\sitemap.xml", [Text.Encoding]::UTF8)
foreach ($u in $pagine) {
  $loc = "<loc>https://pixepoly.com$u</loc>"
  if (-not $sm.Contains($loc)) { $sm = $sm.Replace('</urlset>', "  <url>`n    $loc`n  </url>`n</urlset>") }
}
[IO.File]::WriteAllText("$www\sitemap.xml", $sm, $utf8)

$peso = (Get-ChildItem $dest -Recurse -File | Measure-Object Length -Sum).Sum
"Copiato in $dest ($([math]::Round($peso/1MB,1)) MB). Copia di sicurezza in $backup"
"Prova:  node $sito\tools\serve.js  e apri http://localhost:8770/minecraft/"
