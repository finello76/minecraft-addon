# Crea gli zip da scaricare per pixepoly.com/minecraft/ (uno per sezione + uno con tutto).
# Uso:  powershell -ExecutionPolicy Bypass -File pixepoly-minecraft\make-zip.ps1
# Prende i jar da build\libs di ogni mod: compila prima con gradlew build.
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$root = Split-Path -Parent $PSScriptRoot
$out  = Join-Path $PSScriptRoot 'download'
$jar = @{
  superpistoni    = "$root\build\libs\superpistoni-1.0.0.jar"
  cubodeltempo    = "$root\cubo-del-tempo\build\libs\cubodeltempo-1.0.0.jar"
  arredamento     = "$root\arredamento\build\libs\arredamento-1.0.0.jar"
  persiane        = "$root\persiane\build\libs\persiane-1.0.0.jar"
  asfalto         = "$root\asfalto\build\libs\asfalto-1.0.0.jar"
  nuvole          = "$root\nuvole\build\libs\nuvole-1.0.0.jar"
  lastreverticali = "$root\lastre-verticali\build\libs\lastreverticali-1.0.0.jar"
}
$fabricApi = "$root\da-installare\mods\fabric-api-0.166.2+26.3.jar"
$installer = "$root\da-installare\fabric-installer-1.1.2.jar"

$pacchetti = [ordered]@{
  'redstone'    = @{ titolo = 'Redstone: super pistoni, pistone girevole e ascensore'; mods = @('superpistoni') }
  'mezzi'       = @{ titolo = 'Mezzi: automobili, navi e galeoni';   mods = @('superpistoni') }
  'gadget'      = @{ titolo = 'Gadget: zainetto di Gattodoro, mago, Cubo Casa, Cubo Castello, Cubo del Tempo'; mods = @('superpistoni','cubodeltempo') }
  'amici'       = @{ titolo = 'Amici: Gattodoro, Coniglio Magichino, Scimmietta, animali della spiaggia'; mods = @('superpistoni') }
  'abitanti'    = @{ titolo = 'Abitanti: persone, bambini, pirati col tesoro, Babbo Natale, elfi e renne'; mods = @('superpistoni','arredamento') }
  'costruzioni' = @{ titolo = 'Costruzioni: asfalto e cartelli, nuvole e colonne, 101 lastre verticali'; mods = @('asfalto','nuvole','lastreverticali') }
  'casa'        = @{ titolo = 'Casa: mobili, vestiti, regali e persiane'; mods = @('arredamento','persiane') }
  'tutto'       = @{ titolo = 'Tutti i mod'; mods = @('superpistoni','cubodeltempo','arredamento','persiane','asfalto','nuvole','lastreverticali') }
}

New-Item -ItemType Directory -Force $out | Out-Null
foreach ($nome in $pacchetti.Keys) {
  $p = $pacchetti[$nome]
  $tmp = Join-Path $env:TEMP "pxmc-$nome"
  if (Test-Path $tmp) { Remove-Item -Recurse -Force $tmp }
  New-Item -ItemType Directory -Force "$tmp\mods" | Out-Null
  Copy-Item $fabricApi "$tmp\mods\"
  Copy-Item $installer "$tmp\"
  foreach ($m in $p.mods) { Copy-Item $jar[$m] "$tmp\mods\" }
  $lista = ($p.mods | ForEach-Object { "   - " + (Split-Path -Leaf $jar[$_]) }) -join "`r`n"
  $leggimi = @"
PIXEPOLY - Mod per Minecraft Java 26.3 (Fabric)
$($p.titolo)
https://pixepoly.com/minecraft/

COME SI INSTALLA
1. Se non hai ancora Fabric: apri fabric-installer-1.1.2.jar (doppio clic),
   scegli Minecraft 26.3 e premi Installa. Nel launcher compare il profilo
   fabric-loader-26.3.
2. Copia TUTTI i file della cartella "mods" di questo zip in
   %APPDATA%\.minecraft\mods   (su Windows: Win+R, scrivi %APPDATA%\.minecraft)
   Se la cartella mods non c'e', creala.
3. Avvia il launcher, scegli il profilo fabric-loader-26.3 e gioca.
   Trovi tutto nell'inventario creativo, nelle nuove schede.

Nella cartella mods ci sono:
   - fabric-api-0.166.2+26.3.jar (serve a tutti i mod)
$lista

Ogni mod funziona anche da solo. Se scarichi piu' pacchetti, i file con lo
stesso nome sono identici: puoi sovrascriverli.

Codice e istruzioni complete: https://github.com/finello76/minecraft-addon
Ti piacciono? Offrimi un caffe': https://pixepoly.com/dona/

Mod non ufficiale. NOT AN OFFICIAL MINECRAFT PRODUCT.
NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.
Fabric API e Fabric Installer: licenza Apache 2.0, https://fabricmc.net
"@
  Set-Content -Path "$tmp\LEGGIMI.txt" -Value $leggimi -Encoding UTF8
  $zip = Join-Path $out "pixepoly-minecraft-$nome.zip"
  if (Test-Path $zip) { Remove-Item $zip }
  # Percorsi con "/" dentro lo zip, cosi' si apre bene anche su Mac e Linux
  $za = [System.IO.Compression.ZipFile]::Open($zip, 'Create')
  try {
    Get-ChildItem $tmp -Recurse -File | ForEach-Object {
      $rel = $_.FullName.Substring($tmp.Length + 1).Replace('\', '/')
      [void][System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($za, $_.FullName, $rel, 'Optimal')
    }
  } finally { $za.Dispose() }
  Remove-Item -Recurse -Force $tmp
  "{0,-48} {1,8:N0} KB" -f (Split-Path -Leaf $zip), ((Get-Item $zip).Length / 1KB)
}
