# Converte tutte le anteprime PNG dei mod in JPEG leggeri per la galleria di pixepoly.com/minecraft:
#   sito/minecraft/img/galleria/<nome>-m.jpg  (miniatura, 480 px)
#   sito/minecraft/img/galleria/<nome>.jpg    (grande, 1280 px)
# e scrive galleria.json con sezione e didascalia di ogni foto.
# Uso:  powershell -ExecutionPolicy Bypass -File pixepoly-minecraft\make-galleria.ps1
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$root = Split-Path -Parent $PSScriptRoot
$out = Join-Path $PSScriptRoot 'sito\minecraft\img\galleria'
New-Item -ItemType Directory -Force $out | Out-Null

# prefisso del file -> [sezione, etichetta]
$pref = [ordered]@{
  'pistone_lungo' = @('redstone','Pistone 1-2-3-4'); 'pistone_girevole' = @('redstone','Pistone girevole')
  'galeone_volante' = @('mezzi','Galeone volante'); 'mago' = @('gadget','Mago'); 'mare' = @('amici','Spiaggia')
  'pirati' = @('abitanti','Pirati'); 'tesoro' = @('abitanti','Tesoro dei pirati'); 'grotta' = @('abitanti','Grotta dei pirati')
  'lastreverticali_e' = @('costruzioni','Albero nascosto'); 'lastreverticali_cubi' = @('costruzioni','Albero nascosto'); 'arredamento_y' = @('casa','Divani e trono')
  'pistoni' = @('redstone','Super pistoni'); 'ascensore' = @('redstone','Ascensore')
  'auto' = @('mezzi','Automobili'); 'nave' = @('mezzi','Navi')
  'cubocasa' = @('gadget','Cubo Casa'); 'cubocastello' = @('gadget','Cubo Castello'); 'cubodelgiorno' = @('gadget','Cubo del Giorno')
  'rotellino' = @('amici','Gattodoro'); 'coniglio' = @('amici','Coniglio Magichino')
  'persona' = @('abitanti','Persone'); 'natale' = @('abitanti','Natale')
  'asfalto' = @('costruzioni','Strade'); 'nuvole' = @('costruzioni','Nuvole'); 'lastreverticali' = @('costruzioni','Lastre verticali')
  'arredamento' = @('casa','Arredamento'); 'persiane' = @('casa','Persiane')
}
$gadgetGattodoro = @('rotellino_f_portali','rotellino_g_cappello')

# didascalie scritte a mano (le foto nuove senza voce qui prendono una didascalia dal nome del file)
$did = @{
  ascensore_a_piano1 = 'La cabina al piano terra'; ascensore_b_chiamato = 'Chiamato dal piano di sopra'; ascensore_c_piano2 = 'Arrivato al secondo piano'
  ascensore_d_cabina_completa = 'La cabina completa nel vano di vetro'; ascensore_e_porta_aperta = 'La porta della cabina al piano terra'; ascensore_f_dentro_pulsante_su = 'Dentro la cabina: il pulsante Su'
  ascensore_g_in_salita = 'La cabina sale'; ascensore_h_secondo_piano = 'La cabina arrivata al secondo piano'; ascensore_i_dall_alto = 'Il tetto della cabina, visto dall''alto'; ascensore_j_in_discesa_da_dentro = 'In discesa, visto da dentro la cabina'
  pistone_lungo_a_spenti = 'Spenti'; pistone_lungo_b_accesi = 'Il braccio si allunga di 1, 2, 3 o 4 blocchi'
  pistone_girevole_a_fermi = 'Ruota panoramica e mulino, fermi'; pistone_girevole_b_girano = 'La ruota panoramica e il mulino girano'; pistone_girevole_c_pistoni = 'Le quattro velocità'; pistone_girevole_d_cabina = 'In una cabina della ruota'
  galeone_volante_a_in_cielo = 'Il galeone in cielo'; galeone_volante_b_vola = 'In volo'; galeone_volante_c_cannoni_in_cielo = 'Cannoni in cielo'; galeone_volante_d_ormeggiato_in_cielo = 'Ormeggiato in cielo'
  mago_f_cupola = 'I cubi si alzano intorno al mago'; mago_e_bastone = 'Il bastone magico'; mago_a_davanti = 'Cappello, barba e vestito'; mago_b_guarda_in_basso = 'Da vicino'
  mare_a_in_fila = 'Paguro, aragosta e granchio'; mare_h_cavalluccio_vicino = 'I cavallucci marini'; mare_i_palma = 'La palma con le noci di cocco'; mare_d_paguro = 'Il paguro'
  pirati_a_ciurma = 'La ciurma'; pirati_e_ponte = 'I pirati vanno per mare'; pirati_f_falo = 'Di notte intorno al falò'; pirati_b_isola = 'La loro isola'
  tesoro_d_aperto = 'Il baule con le monete d''oro'; tesoro_f_taverna = 'La taverna costruita dai pirati'; tesoro_l_nave_dentro = 'Dentro la casa a forma di nave'; tesoro_k_torre = 'La torre'
  grotta_a_dal_mare = 'La grotta vista dal mare'; grotta_b_dentro = 'La nave ormeggiata dentro'; grotta_d_nascondiglio = 'Il nascondiglio segreto'; grotta_g_collina = 'Scavata nella collina'
  lastreverticali_e_albero_nascosto = 'La casa nell''albero cavo'; lastreverticali_cubi_cavi_lana = 'I cubi cavi di lana'
  arredamento_y_trono = 'Il trono'; arredamento_y_salotto = 'I divani del salotto'; arredamento_y_re_sul_trono = 'Il re sul trono'
  pistoni_vetrina_accesi = 'Tutti i super pistoni accesi'
  auto_a_parcheggiata = 'Parcheggiata'; auto_b_dietro = 'Vista da dietro'; auto_c_sportelli_aperti = 'Con gli sportelli aperti'; auto_d_al_volante = 'Al volante'; auto_e_curva = 'In curva'; auto_f_parcheggiata_dopo = 'Parcheggiata dopo il giro'
  nave_a_galeone = 'Il galeone'; nave_b_fianco = 'Il galeone di fianco'; nave_c_poppa = 'La poppa'; nave_d_ponte = 'Sul ponte'; nave_e_barchetta = 'La barchetta'; nave_f_al_timone = 'Al timone'; nave_g_naviga = 'In navigazione'; nave_h_cannoni = 'Fuoco con i cannoni'; nave_i_ormeggiata = 'Ormeggiata'; nave_j_scimmia_si_arrampica = 'La Scimmietta si arrampica'; nave_k_scimmia_sul_pennone = 'La Scimmietta sul pennone'
  cubocasa_a_via = 'Una via di case'; cubocasa_b_via_sinistra = 'La via, lato sinistro'; cubocasa_c_via_destra = 'La via, lato destro'
  cubocasa_d_baita = 'La baita'; cubocasa_d_casale = 'Il casale'; cubocasa_d_ciliegio = 'La casa di ciliegio'; cubocasa_d_mattoni = 'La casa di mattoni'; cubocasa_d_moderna = 'La casa moderna'; cubocasa_d_villetta = 'La villetta'
  cubocasa_e_dentro_baita = 'Dentro la baita'; cubocasa_e_dentro_casale = 'Dentro il casale'; cubocasa_e_dentro_ciliegio = 'Dentro la casa di ciliegio'; cubocasa_e_dentro_mattoni = 'Dentro la casa di mattoni'; cubocasa_e_dentro_moderna = 'Dentro la casa moderna'; cubocasa_e_dentro_villetta = 'Dentro la villetta'
  cubocasa_f_sopra_ciliegio = 'La casa di ciliegio dall''alto'; cubocasa_f_sopra_mattoni = 'La casa di mattoni dall''alto'; cubocasa_f_sopra_moderna = 'La casa moderna dall''alto'; cubocasa_f_sopra_villetta = 'La villetta dall''alto'; cubocasa_g_notte = 'La via di notte'
  cubocastello_a_bodiam = 'Bodiam'; cubocastello_b_bodiam = 'Bodiam, seconda vista'; cubocastello_c_bodiam = 'Bodiam, terza vista'; cubocastello_d_bodiam_scala = 'Bodiam, la scala a gradini'
  cubocastello_a_carcassonne = 'Carcassonne'; cubocastello_b_carcassonne = 'Carcassonne, seconda vista'; cubocastello_c_carcassonne = 'Carcassonne, terza vista'
  cubocastello_a_fenis = 'Fénis'; cubocastello_b_fenis = 'Fénis, seconda vista'; cubocastello_c_fenis = 'Fénis, terza vista'
  cubocastello_a_sirmione = 'Sirmione'; cubocastello_b_sirmione = 'Sirmione, seconda vista'; cubocastello_c_sirmione = 'Sirmione, terza vista'; cubocastello_d_sirmione_chiocciola = 'Sirmione, la scala a chiocciola'
  cubodelgiorno_a_prima_tramonto = 'Prima del tramonto'; cubodelgiorno_b_giorno = 'Il sole resta a mezzogiorno'; cubodelgiorno_c_notte = 'Sempre mezzanotte'; cubodelgiorno_d_notte_cielo = 'Il cielo di notte'; cubodelgiorno_e_dopo_tramonto = 'Dopo il tramonto'
  rotellino_f_portali = 'I portali Chissàdove'; rotellino_g_cappello = 'Il cappello a elica'
  rotellino_a_gruppo = 'Gattodoro saluta gli amici'; rotellino_b_primo_piano = 'Primo piano'; rotellino_c_dietro = 'Da dietro, con lo zainetto'; rotellino_d_notte = 'Di notte gli brillano gli occhi'; rotellino_e_uovo = 'L''uovo di Gattodoro'; rotellino_h_magliette = 'Con le magliette'
  coniglio_a_gruppo = 'Il Coniglio Magichino e un amico'; coniglio_b_primo_piano = 'Primo piano'; coniglio_c_dietro = 'Da dietro'; coniglio_d_magia = 'Una magia'; coniglio_e_sorpresa = 'Sorpresa dal cappello'; coniglio_f_cappello = 'Il cappello magico'; coniglio_g_in_testa = 'Il cappello in testa'; coniglio_h_inventario = 'Nell''inventario'; coniglio_i_magliette = 'Con le magliette'
  natale_a_slitta = 'La slitta'; natale_b_babbo_ed_elfo = 'Babbo Natale e un elfo'; natale_c_renne = 'Le renne'; natale_d_regali = 'I regali'; natale_e_in_volo = 'In volo'; natale_f_in_volo_di_fianco = 'In volo, di fianco'
  persona_a_fila = 'Tutte diverse'; persona_b_vicino = 'Da vicino'; persona_c_vicino = 'Ancora da vicino'; persona_d_dietro = 'Da dietro'; persona_e_bambini = 'I bambini'
  asfalto_a_incrocio = 'Un incrocio'; asfalto_b_al_volante = 'In macchina sulla strada'; asfalto_c_dall_alto = 'La strada dall''alto'; asfalto_d_cartelli = 'I cartelli'; asfalto_e_jersey = 'I jersey'; asfalto_f_notte = 'Lampioni accesi di notte'; asfalto_g_notte_dall_alto = 'Di notte dall''alto'
  lastreverticali_a_muro = 'Un muro di lastre'; lastreverticali_b_muro_di_lato = 'Il muro di lato'; lastreverticali_c_stanzetta = 'Una stanzetta'; lastreverticali_d_stanzetta_retro = 'La stanzetta da dietro'
  nuvole_a_clic_nel_vuoto = 'Un clic nel vuoto'; nuvole_b_due_nuvole_sospese = 'Due nuvole sospese'; nuvole_c_isola = 'Un''isola nel cielo'; nuvole_d_tempio = 'Il tempio greco'; nuvole_e_colonne = 'Le colonne'; nuvole_f_castello = 'Un castello tra le nuvole'; nuvole_g_da_sotto = 'Viste da sotto'
  arredamento_a_cucina = 'La cucina'; arredamento_b_soggiorno = 'Il soggiorno'; arredamento_c_camera_bagno = 'Camera e bagno'; arredamento_d_panoramica = 'Tutta la casa'; arredamento_e_notte = 'Di notte'; arredamento_f_soggiorno_notte = 'Il soggiorno di notte'; arredamento_g_oggetti = 'Tutti i mobili'; arredamento_h_seduto = 'Seduto a tavola'
  arredamento_i_frigo_lavandino = 'Frigo e lavandino'; arredamento_j_bagno = 'Il bagno'; arredamento_k_armadio_comodino = 'Armadio e comodino'; arredamento_l_tavolo_sedie = 'Tavolo e sedie'; arredamento_m_fornello = 'Il fornello'; arredamento_n_specchio = 'Lo specchio'; arredamento_o_specchio_di_lato = 'Lo specchio di lato'
  arredamento_p_lavanderia = 'La lavanderia'; arredamento_q_lavatrice_da_vicino = 'La lavatrice da vicino'; arredamento_r_vestiti = 'I vestiti'; arredamento_s_vestiti_dietro = 'I vestiti da dietro'; arredamento_t_regali = 'I regali'; arredamento_u_giocattoli = 'I giocattoli'; arredamento_w_due_alberi = 'Due alberi di Natale'; arredamento_x_alberi_di_notte = 'Gli alberi di notte'
  persiane_a_facciata = 'Una facciata'; persiane_b_di_lato = 'Di lato'; persiane_c_vicino_chiuse = 'Chiuse, da vicino'; persiane_d_vicino_aperte = 'Aperte, da vicino'; persiane_e_da_dentro = 'Da dentro casa'; persiane_f_incassate = 'Incassate nel muro'; persiane_g_dopo_il_clic = 'Dopo il clic'; persiane_h_facciata_dopo = 'La facciata dopo'
}

$enc = [System.Drawing.Imaging.ImageCodecInfo]::GetImageEncoders() | Where-Object { $_.MimeType -eq 'image/jpeg' }
function Save-Jpeg($src, $dst, $w, $q) {
  $img = [System.Drawing.Image]::FromFile($src)
  $h = [int][math]::Round($img.Height * $w / $img.Width)
  if ($img.Width -lt $w) { $w = $img.Width; $h = $img.Height }
  $bmp = New-Object System.Drawing.Bitmap $w, $h
  $g = [System.Drawing.Graphics]::FromImage($bmp); $g.InterpolationMode = 'HighQualityBicubic'; $g.DrawImage($img, 0, 0, $w, $h); $g.Dispose()
  $ep = New-Object System.Drawing.Imaging.EncoderParameters 1
  $ep.Param[0] = New-Object System.Drawing.Imaging.EncoderParameter ([System.Drawing.Imaging.Encoder]::Quality), ([long]$q)
  $bmp.Save($dst, $enc, $ep); $bmp.Dispose(); $img.Dispose()
  return @($w, $h)
}

$files = @(Get-ChildItem "$root\anteprime" -Filter *.png) + @(Get-ChildItem $root -Directory | Where-Object { Test-Path "$($_.FullName)\anteprime" } | ForEach-Object { Get-ChildItem "$($_.FullName)\anteprime" -Filter *.png })
$lista = @()
foreach ($f in $files) {
  $base = $f.BaseName -replace '^\d{4}_', ''
  $p = $null; foreach ($k in $pref.Keys) { if ($base -like "$k`_*") { $p = $k; break } }
  if (-not $p) { Write-Warning "salto $($f.Name)"; continue }
  $sez = $pref[$p][0]; $lab = $pref[$p][1]
  if ($gadgetGattodoro -contains $base) { $sez = 'gadget' }
  $resto = $base.Substring($p.Length + 1) -replace '^[a-z]_', ''
  $testo = if ($did.ContainsKey($base)) { $did[$base] } else { $t = ($resto -replace '_', ' ') -replace '\bdall ', "dall'"; $t.Substring(0,1).ToUpper() + $t.Substring(1) }
  $lista += [pscustomobject]@{ file = $base; sez = $sez; lab = $lab; did = $testo; src = $f.FullName }
}
# al massimo 4 foto per tipo: queste sono le scelte (in quest'ordine); un tipo senza scelte prende le prime 4
$scelte = @(
  'pistone_lungo_b_accesi','pistone_lungo_a_spenti','pistone_girevole_b_girano','pistone_girevole_c_pistoni','pistone_girevole_d_cabina','pistone_girevole_a_fermi',
  'galeone_volante_a_in_cielo','galeone_volante_b_vola','galeone_volante_c_cannoni_in_cielo','galeone_volante_d_ormeggiato_in_cielo',
  'mago_f_cupola','mago_e_bastone','mago_a_davanti','mago_b_guarda_in_basso',
  'mare_a_in_fila','mare_h_cavalluccio_vicino','mare_i_palma','mare_d_paguro',
  'pirati_a_ciurma','pirati_e_ponte','pirati_f_falo','pirati_b_isola',
  'tesoro_d_aperto','tesoro_f_taverna','tesoro_l_nave_dentro','tesoro_k_torre',
  'grotta_a_dal_mare','grotta_b_dentro','grotta_d_nascondiglio','grotta_g_collina',
  'lastreverticali_e_albero_nascosto','lastreverticali_cubi_cavi_lana','arredamento_y_re_sul_trono','arredamento_y_salotto','arredamento_y_trono',
  'ascensore_h_secondo_piano','ascensore_g_in_salita','ascensore_d_cabina_completa','ascensore_j_in_discesa_da_dentro',
  'auto_c_sportelli_aperti','auto_e_curva','auto_a_parcheggiata','auto_d_al_volante',
  'nave_a_galeone','nave_b_fianco','nave_k_scimmia_sul_pennone','nave_c_poppa',
  'cubocasa_b_via_sinistra','cubocasa_d_villetta','cubocasa_e_dentro_villetta','cubocasa_f_sopra_moderna',
  'cubocastello_b_carcassonne','cubocastello_b_bodiam','cubocastello_c_fenis','cubocastello_d_bodiam_scala',
  'cubodelgiorno_a_prima_tramonto','cubodelgiorno_b_giorno','cubodelgiorno_c_notte','cubodelgiorno_e_dopo_tramonto',
  'rotellino_b_primo_piano','rotellino_a_gruppo','rotellino_f_portali','rotellino_g_cappello',
  'coniglio_b_primo_piano','coniglio_f_cappello','coniglio_e_sorpresa','coniglio_d_magia',
  'natale_b_babbo_ed_elfo','natale_c_renne','natale_d_regali','natale_f_in_volo_di_fianco',
  'persona_e_bambini','persona_b_vicino','persona_c_vicino','persona_a_fila',
  'asfalto_d_cartelli','asfalto_b_al_volante','asfalto_a_incrocio','asfalto_f_notte',
  'nuvole_d_tempio','nuvole_e_colonne','nuvole_f_castello','nuvole_c_isola',
  'arredamento_a_cucina','arredamento_q_lavatrice_da_vicino','arredamento_u_giocattoli','arredamento_m_fornello',
  'persiane_c_vicino_chiuse','persiane_d_vicino_aperte','persiane_e_da_dentro','persiane_a_facciata'
)
$MAX = 4
$tenute = @()
foreach ($gruppo in ($lista | Group-Object lab)) {
  $ord = $gruppo.Group | Sort-Object @{ e = { $i = [array]::IndexOf($scelte, $_.file); if ($i -lt 0) { 10000 } else { $i } } }, file
  $tenute += @($ord | Select-Object -First $MAX)
}
$tolte = $lista | Where-Object { $tenute.file -notcontains $_.file }
foreach ($t in $tolte) { Remove-Item "$out\$($t.file).jpg", "$out\$($t.file)-m.jpg" -ErrorAction SilentlyContinue }
$lista = $tenute
foreach ($t in $lista) {
  $grande = "$out\$($t.file).jpg"
  if (-not (Test-Path $grande) -or (Get-Item $grande).LastWriteTime -lt (Get-Item $t.src).LastWriteTime) {
    [void](Save-Jpeg $t.src $grande 1280 82)
    [void](Save-Jpeg $t.src "$out\$($t.file)-m.jpg" 480 78)
  }
}
$lista = $lista | Select-Object file, sez, lab, did

$ordine = @('redstone','mezzi','gadget','amici','abitanti','costruzioni','casa')
$lista = $lista | Sort-Object @{ e = { $ordine.IndexOf($_.sez) } }, lab, @{ e = { $i = [array]::IndexOf($scelte, $_.file); if ($i -lt 0) { 10000 } else { $i } } }, file
$lista | ConvertTo-Json | Set-Content "$PSScriptRoot\galleria.json" -Encoding UTF8
$tot = (Get-ChildItem $out | Measure-Object Length -Sum).Sum
"foto: $($lista.Count)  peso totale: $([math]::Round($tot/1MB,1)) MB"
$lista | Group-Object sez | ForEach-Object { "  $($_.Name): $($_.Count)" }
