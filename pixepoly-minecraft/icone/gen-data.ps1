$here = $PSScriptRoot
$map = Get-Content "$here\atlas.json" -Raw -Encoding UTF8 | ConvertFrom-Json
$all = @{}; foreach ($p in $map.PSObject.Properties) { $all[$p.Name] = $p.Value }
function Short($n) {
  $n = $n -replace '^Uovo generatore (di |del |della |dell'')', 'Uovo di '
  $n = $n -replace '^Lastra verticale (di )?', ''
  return $n
}
$sez = [ordered]@{}
function Add($sec, $grp, $keys) {
  if (-not $sez.Contains($sec)) { $sez[$sec] = [ordered]@{} }
  if (-not $sez[$sec].Contains($grp)) { $sez[$sec][$grp] = New-Object System.Collections.ArrayList }
  foreach ($k in $keys) { if ($all.ContainsKey($k)) { [void]$sez[$sec][$grp].Add($k); $all.Remove($k) } else { Write-Warning "manca $k" } }
}
function Pid($ids) { return ,@($ids | ForEach-Object { "superpistoni:$_" }) }
function Like($pat) { return @($map.PSObject.Properties.Name | Where-Object { $_ -like $pat }) }
Add 'redstone' 'Pistoni' (Pid 'pistone_tre_lati','pistone_due_lati','pistone_angolo','pistone_delicato','pistone_lungo','pistone_girevole','super_colla')
Add 'redstone' 'Ascensore a piani' (Pid 'cabina_ascensore','piano_ascensore','pulsante_su','pulsante_giu')
Add 'mezzi' 'Automobili' ((Pid 'ruota','volante','sedile_nero','sedile_crema') + (Like 'superpistoni:sportello_*') + (Like 'superpistoni:portabagagli_*') + (Pid 'vetro_auto'))
Add 'mezzi' 'Navi e galeoni' ((Like 'superpistoni:*galleggiant*') + (Pid 'oblo','timone','albero','parapetto') + (Like 'superpistoni:vela_*') + (Pid 'sartiame','bandiera_pirata','bandiera_italiana','ancora','cannone','palla_di_cannone','cappello_pirata'))
Add 'mezzi' 'Galeone volante' (Like 'superpistoni:cubo_volante*')
Add 'gadget' 'Dallo zainetto di Gattodoro' (Pid 'pompa_gonfiacubi','pompa_sgonfiacubi','timbro_copiaincolla','portale_chissadove','cappello_elica','mattone_segreto')
Add 'gadget' 'Il mago' (Pid 'bastone_magico','cappello_mago','vestito_mago')
Add 'gadget' 'Cubi costruttori' (Pid 'cubo_casa','cubo_castello')
Add 'gadget' 'Tempo' (Like 'cubodeltempo:*')
Add 'amici' 'Amici' (Pid 'uovo_rotellino','uovo_coniglio_magichino','uovo_scimmia','cappello_magico')
Add 'amici' 'Spiaggia' (Pid 'uovo_granchio','uovo_aragosta','uovo_paguro','uovo_cavalluccio_marino','tronco_di_palma','cima_di_palma','foglia_di_palma','noce_di_cocco')
Add 'abitanti' 'Persone' (Pid 'uovo_persona','uovo_bambino')
Add 'abitanti' 'Pirati e tesoro' ((Pid 'uovo_pirata','baule_del_tesoro','moneta_d_oro','moneta_di_bronzo','moneta_di_rame') + (Like 'superpistoni:blocco_monete_*'))
Add 'abitanti' 'Natale' (Pid 'uovo_babbo_natale','uovo_elfo','uovo_renna','slitta')
Add 'costruzioni' 'Strade' (Like 'asfalto:*')
Add 'costruzioni' 'Nuvole e colonne greche' (Like 'nuvole:*')
Add 'costruzioni' '101 lastre verticali' (Like 'lastreverticali:lastra_*')
Add 'costruzioni' 'Cubi cavi per l''albero nascosto' ((Like 'lastreverticali:tronco_cavo_*') + (Like 'lastreverticali:cubo_cavo_*'))
$A = { param($ids) ,@($ids | ForEach-Object { "arredamento:$_" }) }
Add 'casa' 'Mobili' ((Like 'arredamento:sedia_*') + (Like 'arredamento:tavolo_*') + (& $A 'comodino','cassettiera','armadio','specchio'))
Add 'casa' 'Divani e trono del re' ((Like 'arredamento:divano_*') + (& $A 'trono','corona'))
Add 'casa' 'Luci' (& $A 'abat_jour','lampada_da_terra','lampadario','interruttore')
Add 'casa' 'Cucina e bagno' (& $A 'frigorifero','fornello','padella','lavandino','lavandino_bagno','water','lavatrice','televisore')
Add 'casa' 'Vestiti da indossare' ((Like 'arredamento:maglietta_*') + (Like 'arredamento:pantaloni_*') + (Like 'arredamento:calzini_*'))
Add 'casa' 'Regali e giocattoli' ((& $A 'pacco_regalo') + (Like 'arredamento:mattoncino_*') + (& $A 'orsacchiotto','bambola','macchinina','pappagallo_di_peluche','matite_colorate') + (Like 'arredamento:adesivo_*'))
Add 'casa' 'Natale' (& $A 'pacco_di_natale','albero_di_natale')
Add 'casa' 'Persiane' (Like 'persiane:*')
if ($all.Count) { Write-Warning ("non assegnati: " + ($all.Keys -join ', ')) }
$sb = New-Object System.Text.StringBuilder
foreach ($s in $sez.Keys) {
  [void]$sb.Append("$($s): [")
  $gs = @()
  foreach ($g in $sez[$s].Keys) {
    $its = ($sez[$s][$g] | ForEach-Object { "[" + $map.$_.i + ",'" + ((Short $map.$_.name) -replace "'", "\'") + "']" }) -join ','
    $gs += "{ nome: '$($g -replace "'", "\'")', ico: $(if ($g -like '101*') { 'true' } else { 'false' }), o: [$its] }"
  }
  [void]$sb.Append(($gs -join ",`n")); [void]$sb.Append("],`n")
}
$sb.ToString() | Set-Content "$here\data.js" -Encoding UTF8
foreach ($s in $sez.Keys) { $n = 0; foreach ($g in $sez[$s].Keys) { $n += $sez[$s][$g].Count }; "$s $n" }

# elenco per il generatore delle pagine (build-sito.ps1)
$json = [ordered]@{}
foreach ($s in $sez.Keys) {
  $json[$s] = @(foreach ($g in $sez[$s].Keys) { [ordered]@{ nome = $g; soloIcone = ($g -like '101*'); o = @($sez[$s][$g] | ForEach-Object { [ordered]@{ i = [int]$map.$_.i; nome = (Short $map.$_.name) } }) } })
}
$json | ConvertTo-Json -Depth 6 | Set-Content "$here\oggetti.json" -Encoding UTF8