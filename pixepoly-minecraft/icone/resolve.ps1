$root = 'C:\Progetti\MinecraftAddOn'
$mods = @(
  @{ ns='superpistoni'; res="$root\src\main\resources" },
  @{ ns='arredamento'; res="$root\arredamento\src\main\resources" },
  @{ ns='asfalto'; res="$root\asfalto\src\main\resources" },
  @{ ns='cubodeltempo'; res="$root\cubo-del-tempo\src\main\resources" },
  @{ ns='lastreverticali'; res="$root\lastre-verticali\src\main\resources" },
  @{ ns='nuvole'; res="$root\nuvole\src\main\resources" },
  @{ ns='persiane'; res="$root\persiane\src\main\resources" }
)
function Get-Tex($res, $ref) {
  # ref like "ns:block/foo" or "minecraft:block/x"
  if ($ref -notmatch ':') { $ref = "minecraft:$ref" }
  $ns, $p = $ref.Split(':', 2)
  $f = Join-Path $res "assets\$ns\textures\$($p.Replace('/','\')).png"
  if (Test-Path $f) { return $f }
  if ($ns -eq 'minecraft') { $v = Join-Path $PSScriptRoot "vanilla\assets\minecraft\textures\$($p.Replace('/','\')).png"; if (Test-Path $v) { return $v } }
  return $null
}
function Get-ModelTex($res, $modelRef, $depth) {
  if ($depth -gt 4 -or -not $modelRef) { return $null }
  if ($modelRef -notmatch ':') { $modelRef = "minecraft:$modelRef" }
  $ns, $p = $modelRef.Split(':', 2)
  $f = Join-Path $res "assets\$ns\models\$($p.Replace('/','\')).json"
  if (-not (Test-Path $f)) { return $null }
  $j = Get-Content $f -Raw | ConvertFrom-Json
  if ($j.textures) {
    $prefs = @('layer0','all','front','side','particle','top','texture')
    foreach ($k in $prefs) { if ($j.textures.$k -and $j.textures.$k -notmatch '^#') { $t = Get-Tex $res $j.textures.$k; if ($t) { return $t } } }
    foreach ($pr in $j.textures.PSObject.Properties) { if ($pr.Value -notmatch '^#') { $t = Get-Tex $res $pr.Value; if ($t) { return $t } } }
  }
  if ($j.parent) { return Get-ModelTex $res $j.parent ($depth + 1) }
  return $null
}
$out = @()
foreach ($m in $mods) {
  $lang = Get-Content "$($m.res)\assets\$($m.ns)\lang\it_it.json" -Raw -Encoding UTF8 | ConvertFrom-Json
  foreach ($pr in $lang.PSObject.Properties) {
    $parts = $pr.Name.Split('.')
    if ($parts.Count -ne 3 -or $parts[0] -notin @('item','block')) { continue }
    $id = $parts[2]; $tex = $null
    $t = Get-Tex $m.res "$($m.ns):item/$id"; if ($t) { $tex = $t }
    if (-not $tex) {
      $itemDef = "$($m.res)\assets\$($m.ns)\items\$id.json"
      if (Test-Path $itemDef) {
        $raw = Get-Content $itemDef -Raw
        $mm = [regex]::Match($raw, '"model"\s*:\s*"([^"]+)"')
        if ($mm.Success) { $tex = Get-ModelTex $m.res $mm.Groups[1].Value 0 }
      }
    }
    if (-not $tex) { $t = Get-Tex $m.res "$($m.ns):block/$id"; if ($t) { $tex = $t } }
    if (-not $tex) { $tex = Get-ModelTex $m.res "$($m.ns):block/$id" 0 }
    $out += [pscustomobject]@{ key = "$($m.ns):$id"; name = $pr.Value; tex = $tex }
  }
}
$out | Export-Csv -Path "$PSScriptRoot\items.csv" -NoTypeInformation -Encoding UTF8
"totale: $($out.Count)  senza texture: $(($out | Where-Object { -not $_.tex }).Count)"
$out | Where-Object { -not $_.tex } | ForEach-Object { "  - $($_.key)  $($_.name)" }
