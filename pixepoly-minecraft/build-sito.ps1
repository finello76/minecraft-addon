# Genera le pagine HTML di pixepoly.com/minecraft/ in italiano e in inglese, nella cartella pixepoly-minecraft\sito\:
#   sito/minecraft/index.html               pagina principale (IT)    sito/en/minecraft/index.html             (EN)
#   sito/minecraft/galleria/index.html      galleria (IT)             sito/en/minecraft/galleria/index.html    (EN)
#   sito/minecraft/img/                     icone e foto (le foto le prepara make-galleria.ps1)
#   sito/minecraft/download/                gli zip (li prepara make-zip.ps1)
#   sito/img/og/minecraft.png               immagine per i social
# Stile "Banco modulare": fondo grigio chiaro, pannelli bianchi arrotondati, un solo accento arancio,
# ogni sezione e' un modulo con la sua linguetta (MOD 01/07). Caratteri: Inter ospitato su pixepoly.com (/fonts/fonts.css).
# Le pagine usano indirizzi assoluti (/minecraft/img/...), quindi funzionano dalla radice del sito.
# Uso:  powershell -ExecutionPolicy Bypass -File pixepoly-minecraft\build-sito.ps1
$ErrorActionPreference = 'Stop'
$here = $PSScriptRoot
$root = Split-Path -Parent $here
$sito = Join-Path $here 'sito'
$mc = Join-Path $sito 'minecraft'
foreach ($d in "$mc\img", "$mc\galleria", "$mc\download", "$sito\en\minecraft\galleria", "$sito\img\og") { New-Item -ItemType Directory -Force $d | Out-Null }
Copy-Item "$here\icone\atlas.png" "$mc\img\icone.png" -Force
Copy-Item "$here\minecraft-og.png" "$sito\img\og\minecraft.png" -Force
if (Test-Path "$here\download") { Copy-Item "$here\download\*.zip" "$mc\download\" -Force }

$oggetti = Get-Content "$here\icone\oggetti.json" -Raw -Encoding UTF8 | ConvertFrom-Json
$foto = Get-Content "$here\galleria.json" -Raw -Encoding UTF8 | ConvertFrom-Json
$atlante = Get-Content "$here\icone\atlas.json" -Raw -Encoding UTF8 | ConvertFrom-Json
function E($s) { return [System.Net.WebUtility]::HtmlEncode([string]$s) }

# nomi inglesi degli oggetti, dai file en_us.json dei mod
$res = @{ superpistoni = 'src'; arredamento = 'arredamento\src'; asfalto = 'asfalto\src'; cubodeltempo = 'cubo-del-tempo\src'; lastreverticali = 'lastre-verticali\src'; nuvole = 'nuvole\src'; persiane = 'persiane\src' }
$en = @{}
foreach ($ns in $res.Keys) {
  $j = Get-Content "$root\$($res[$ns])\main\resources\assets\$ns\lang\en_us.json" -Raw -Encoding UTF8 | ConvertFrom-Json
  foreach ($p in $j.PSObject.Properties) { $en[$p.Name] = $p.Value }
}
$nomeEn = @{}
foreach ($p in $atlante.PSObject.Properties) {
  $ns, $id = $p.Name.Split(':')
  $n = $en["item.$ns.$id"]; if (-not $n) { $n = $en["block.$ns.$id"] }
  if (-not $n) { $n = $p.Value.name }
  $n = $n -replace ' Spawn Egg$', ' egg' -replace ' Vertical Slab$', ''
  $nomeEn[[int]$p.Value.i] = $n
}

$GITHUB = 'https://github.com/finello76/minecraft-addon'
$README = "$GITHUB#readme"
function Doc($cartella) { return "$GITHUB/blob/master/$cartella/README.md" }
$A = '/minecraft/'   # radice delle immagini e degli zip (comune alle due lingue)

# testo nella lingua della pagina: T 'italiano' 'english'
$script:L = 'it'
function T($it, $en) { if ($script:L -eq 'en') { return $en } else { return $it } }

$sezioni = @(
  @{ id='redstone'; it='Redstone'; en='Redstone'; zip='pixepoly-minecraft-redstone.zip'; foto='pistoni_vetrina_accesi'
     dit='Pistoni che spingono da più lati, si allungano o girano come un mulino, super colla e un ascensore vero con i piani.'
     den='Pistons that push from several sides, reach further or spin like a windmill, super glue and a real elevator with floors.' },
  @{ id='mezzi'; it='Mezzi'; en='Vehicles'; zip='pixepoly-minecraft-mezzi.zip'; foto='auto_c_sportelli_aperti'
     dit='Costruisci l’’auto o il galeone blocco per blocco, poi sali al volante o al timone e parti. Il galeone può anche volare.'
     den='Build your car or your galleon block by block, then take the wheel or the helm and go. The galleon can fly too.' },
  @{ id='gadget'; it='Gadget'; en='Gadgets'; zip='pixepoly-minecraft-gadget.zip'; foto='cubocasa_e_dentro_villetta'
     dit='Lo zainetto di Gattodoro, il bastone del mago che solleva i cubi, i cubi che costruiscono case e castelli, e il tempo che cambia con un clic.'
     den='Gattodoro’’s backpack, the wizard’’s staff that lifts blocks, cubes that build houses and castles, and weather that changes with a click.' },
  @{ id='amici'; it='Amici'; en='Friends'; zip='pixepoly-minecraft-amici.zip'; foto='rotellino_b_primo_piano'; mezzo=$true
     dit='Gattodoro, il Coniglio Magichino e la Scimmietta ti seguono e parlano. In spiaggia: granchi, aragoste, cavallucci e palme.'
     den='Gattodoro, the Magic Bunny and the Little Monkey follow you and talk. On the beach: crabs, lobsters, seahorses and palm trees.' },
  @{ id='abitanti'; it='Abitanti'; en='People'; zip='pixepoly-minecraft-abitanti.zip'; foto='pirati_a_ciurma'; mezzo=$true
     dit='Persone tutte diverse, pirati che vanno per mare e col tesoro costruiscono case e grotte. E a Natale arriva Babbo Natale.'
     den='People, all different, and pirates who sail the sea and build houses and caves with their treasure. And at Christmas comes Santa Claus.' },
  @{ id='costruzioni'; it='Costruzioni'; en='Building'; zip='pixepoly-minecraft-costruzioni.zip'; foto='asfalto_d_cartelli'
     dit='Strade con le righe, cartelli e lampioni, nuvole sospese, colonne greche e 101 lastre in piedi.'
     den='Roads with lines, signs and street lamps, floating clouds, Greek columns and 101 standing slabs.' },
  @{ id='casa'; it='Casa'; en='Home'; zip='pixepoly-minecraft-casa.zip'; foto='arredamento_q_lavatrice_da_vicino'
     dit='Mobili che funzionano, divani e il trono del re, luci con l’’interruttore, lavatrice e vestiti, giocattoli, regali e persiane.'
     den='Furniture that works, sofas and a king’’s throne, lights with a switch, a washing machine and clothes, toys, gifts and shutters.' }
)
$gruppiEn = @{
  'Galeone volante' = 'Flying galleon'; 'Il mago' = 'The wizard'; 'Spiaggia' = 'Beach'; 'Pirati e tesoro' = 'Pirates and treasure'; 'Divani e trono del re' = 'Sofas and king’’s throne'
  "Cubi cavi per l'albero nascosto" = 'Hollow cubes for the hidden tree'
  'Pistoni' = 'Pistons'; 'Ascensore a piani' = 'Elevator with floors'; 'Automobili' = 'Cars'; 'Navi e galeoni' = 'Ships and galleons'
  'Dallo zainetto di Gattodoro' = 'From Gattodoro’’s backpack'; 'Cubi costruttori' = 'Builder cubes'; 'Tempo' = 'Weather and time'
  'Amici' = 'Friends'; 'Persone' = 'People'; 'Natale' = 'Christmas'; 'Strade' = 'Roads'; 'Nuvole e colonne greche' = 'Clouds and Greek columns'
  '101 lastre verticali' = '101 vertical slabs'; 'Mobili' = 'Furniture'; 'Luci' = 'Lights'; 'Cucina e bagno' = 'Kitchen and bathroom'
  'Vestiti da indossare' = 'Clothes to wear'; 'Regali e giocattoli' = 'Gifts and toys'; 'Persiane' = 'Shutters'
}
# istruzioni di ogni sezione: [italiano, inglese, link al README su GitHub]
$istruzioni = @{
  redstone    = @(@('Super pistoni','Super pistons',"$GITHUB#super-pistoni"), @('Pistone girevole','Rotating piston',"$GITHUB#pistone-appiccicoso-girevole"), @('Ascensore a piani','Elevator with floors',"$GITHUB#ascensore-a-piani"))
  mezzi       = @(@('Automobili','Cars',"$GITHUB#automobili"), @('Navi e galeoni','Ships and galleons',"$GITHUB#navi-e-galeoni"))
  gadget      = @(@('Gadget dello zainetto','Backpack gadgets',"$GITHUB#i-gadget-dello-zainetto"), @('Il mago','The wizard',"$GITHUB#il-mago-bastone-magico-cappello-con-la-barba-e-vestito"), @('Cubo Casa','House Cube',"$GITHUB#cubo-casa-per-costruire-le-citt%C3%A0"), @('Cubo Castello','Castle Cube',"$GITHUB#cubo-castello"), @('Cubo del Tempo','Weather Cube',(Doc 'cubo-del-tempo')))
  amici       = @(@('Gattodoro','Gattodoro',"$GITHUB#gattodoro-il-gatto-amico"), @('Coniglio Magichino','Magic Bunny',"$GITHUB#coniglio-magichino"), @('Scimmietta','Little Monkey',"$GITHUB#la-scimmietta-amica-dei-marinai"), @('La spiaggia','The beach',"$GITHUB#la-spiaggia-animali-di-mare-e-palma"))
  abitanti    = @(@('Persone e bambini','People and children',"$GITHUB#persone-e-bambini"), @('I pirati','The pirates',"$GITHUB#i-pirati"), @('Il tesoro dei pirati','The pirates’’ treasure',"$GITHUB#il-tesoro-dei-pirati"), @('Babbo Natale','Santa Claus',"$GITHUB#babbo-natale-gli-elfi-le-renne-e-la-slitta"))
  costruzioni = @(@('Asfalto e cartelli','Asphalt and signs',(Doc 'asfalto')), @('Nuvole e colonne','Clouds and columns',(Doc 'nuvole')), @('Lastre verticali','Vertical slabs',(Doc 'lastre-verticali')))
  casa        = @(@('Arredamento','Furniture',(Doc 'arredamento')), @('Persiane','Shutters',(Doc 'persiane')))
}
# didascalie inglesi della galleria
$labEn = @{ 'Pistone 1-2-3-4'='1-2-3-4 piston'; 'Pistone girevole'='Rotating piston'; 'Galeone volante'='Flying galleon'; 'Mago'='Wizard'; 'Spiaggia'='Beach'; 'Pirati'='Pirates'; 'Tesoro dei pirati'='Pirate treasure'; 'Grotta dei pirati'='Pirate cave'; 'Albero nascosto'='Hidden tree'; 'Divani e trono'='Sofas and throne'; 'Ascensore'='Elevator'; 'Super pistoni'='Super pistons'; 'Automobili'='Cars'; 'Navi'='Ships'; 'Cubo Casa'='House Cube'; 'Cubo Castello'='Castle Cube'; 'Cubo del Giorno'='Day Cube'; 'Gattodoro'='Gattodoro'; 'Coniglio Magichino'='Magic Bunny'; 'Natale'='Christmas'; 'Persone'='People'; 'Lastre verticali'='Vertical slabs'; 'Nuvole'='Clouds'; 'Strade'='Roads'; 'Arredamento'='Furniture'; 'Persiane'='Shutters' }
$didEn = @{
  pistone_lungo_a_spenti = 'Switched off'; pistone_lungo_b_accesi = 'The arm reaches 1, 2, 3 or 4 blocks'
  pistone_girevole_a_fermi = 'Ferris wheel and windmill, at rest'; pistone_girevole_b_girano = 'The Ferris wheel and the windmill turning'; pistone_girevole_c_pistoni = 'The four speeds'; pistone_girevole_d_cabina = 'In a cabin of the wheel'
  galeone_volante_a_in_cielo = 'The galleon in the sky'; galeone_volante_b_vola = 'Flying'; galeone_volante_c_cannoni_in_cielo = 'Cannons in the sky'; galeone_volante_d_ormeggiato_in_cielo = 'Moored in the sky'
  mago_f_cupola = 'Blocks rise around the wizard'; mago_e_bastone = 'The magic staff'; mago_a_davanti = 'Hat, beard and robe'; mago_b_guarda_in_basso = 'Up close'
  mare_a_in_fila = 'Hermit crab, lobster and crab'; mare_h_cavalluccio_vicino = 'The seahorses'; mare_i_palma = 'The palm tree with coconuts'; mare_d_paguro = 'The hermit crab'
  pirati_a_ciurma = 'The crew'; pirati_e_ponte = 'The pirates out at sea'; pirati_f_falo = 'At night around the campfire'; pirati_b_isola = 'Their island'
  tesoro_d_aperto = 'The chest full of gold coins'; tesoro_f_taverna = 'The tavern built by the pirates'; tesoro_l_nave_dentro = 'Inside the ship-shaped house'; tesoro_k_torre = 'The tower'
  grotta_a_dal_mare = 'The cave seen from the sea'; grotta_b_dentro = 'The ship moored inside'; grotta_d_nascondiglio = 'The secret hideout'; grotta_g_collina = 'Dug into the hill'
  lastreverticali_e_albero_nascosto = 'The house in the hollow tree'; lastreverticali_cubi_cavi_lana = 'The hollow wool cubes'
  arredamento_y_trono = 'The throne'; arredamento_y_salotto = 'The sofas in the living room'; arredamento_y_re_sul_trono = 'The king on the throne'
  ascensore_h_secondo_piano = 'The cabin has reached the second floor'; ascensore_g_in_salita = 'The cabin going up'; ascensore_d_cabina_completa = 'The complete cabin in the glass shaft'; ascensore_j_in_discesa_da_dentro = 'Going down, seen from inside the cabin'
  pistoni_vetrina_accesi = 'All the super pistons powered'
  auto_c_sportelli_aperti = 'With the doors open'; auto_e_curva = 'Taking a bend'; auto_a_parcheggiata = 'Parked'; auto_d_al_volante = 'At the wheel'
  nave_a_galeone = 'The galleon'; nave_b_fianco = 'The galleon from the side'; nave_k_scimmia_sul_pennone = 'The Little Monkey up on the yard'; nave_c_poppa = 'The stern'
  cubocasa_b_via_sinistra = 'The street, left side'; cubocasa_d_villetta = 'The cottage'; cubocasa_e_dentro_villetta = 'Inside the cottage'; cubocasa_f_sopra_moderna = 'The modern house from above'
  cubocastello_b_carcassonne = 'Carcassonne, second view'; cubocastello_b_bodiam = 'Bodiam, second view'; cubocastello_c_fenis = 'Fénis, third view'; cubocastello_d_bodiam_scala = 'Bodiam, the staircase'
  cubodelgiorno_a_prima_tramonto = 'Before sunset'; cubodelgiorno_b_giorno = 'The sun stays at noon'; cubodelgiorno_c_notte = 'Always midnight'; cubodelgiorno_e_dopo_tramonto = 'After sunset'
  rotellino_f_portali = 'The Who-Knows-Where portals'; rotellino_g_cappello = 'The propeller cap'; rotellino_b_primo_piano = 'Close-up'; rotellino_a_gruppo = 'Gattodoro waves to the friends'
  coniglio_b_primo_piano = 'Close-up'; coniglio_f_cappello = 'The magic hat'; coniglio_e_sorpresa = 'A surprise from the hat'; coniglio_d_magia = 'A magic trick'
  natale_b_babbo_ed_elfo = 'Santa Claus and an elf'; natale_c_renne = 'The reindeer'; natale_d_regali = 'The presents'; natale_f_in_volo_di_fianco = 'Flying, from the side'
  persona_e_bambini = 'The children'; persona_b_vicino = 'Up close'; persona_c_vicino = 'Up close again'; persona_a_fila = 'All different'
  lastreverticali_a_muro = 'A wall of slabs'; lastreverticali_b_muro_di_lato = 'The wall from the side'; lastreverticali_c_stanzetta = 'A small room'; lastreverticali_d_stanzetta_retro = 'The small room from behind'
  nuvole_d_tempio = 'The Greek temple'; nuvole_e_colonne = 'The columns'; nuvole_f_castello = 'A castle in the clouds'; nuvole_c_isola = 'An island in the sky'
  asfalto_d_cartelli = 'The signs'; asfalto_b_al_volante = 'Driving on the road'; asfalto_a_incrocio = 'A crossroads'; asfalto_f_notte = 'Street lamps on at night'
  arredamento_a_cucina = 'The kitchen'; arredamento_q_lavatrice_da_vicino = 'The washing machine up close'; arredamento_u_giocattoli = 'The toys'; arredamento_m_fornello = 'The stove'
  persiane_c_vicino_chiuse = 'Closed, up close'; persiane_d_vicino_aperte = 'Open, up close'; persiane_e_da_dentro = 'From inside the house'; persiane_a_facciata = 'A façade'
}
function Lab($f) { if ($script:L -eq 'en' -and $labEn[$f.lab]) { return $labEn[$f.lab] } else { return $f.lab } }
function Did($f) { if ($script:L -eq 'en' -and $didEn[$f.file]) { return $didEn[$f.file] } else { return $f.did } }

function Peso($zip) {
  $p = Join-Path "$here\download" $zip
  if (-not (Test-Path $p)) { return '' }
  $s = '{0:N1} MB' -f ((Get-Item $p).Length / 1MB)
  if ($script:L -eq 'en') { return $s.Replace(',', '.') } else { return $s.Replace('.', ',') }
}
$totale = 0; foreach ($s in $sezioni) { $n = 0; foreach ($g in $oggetti.($s.id)) { $n += @($g.o).Count }; $s.n = $n; $totale += $n }
$nFoto = @($foto).Count

$svgGiu = '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="square" aria-hidden="true"><path d="M12 3v12"/><path d="m7 10 5 5 5-5"/><path d="M4 21h16"/></svg>'
$svgCaffe = '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="square" aria-hidden="true"><path d="M17 9h2a3 3 0 0 1 0 6h-2"/><path d="M3 9h14v7a5 5 0 0 1-5 5H8a5 5 0 0 1-5-5z"/><path d="M7 2v3M11 2v3M15 2v3"/></svg>'
$svgDoc = '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="square" aria-hidden="true"><path d="M6 2h9l5 5v15H6z"/><path d="M14 2v6h6"/><path d="M9 13h7M9 17h7"/></svg>'
$svgCodice = '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="square" aria-hidden="true"><path d="m16 18 6-6-6-6"/><path d="m8 6-6 6 6 6"/></svg>'
$svgFreccia = '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="square" aria-hidden="true"><path d="M4 12h15"/><path d="m13 6 6 6-6 6"/></svg>'

# --- stile comune: PC prima, poi tablet (<= 960 px) e telefono (<= 600 px) -----------------------
$css = @'
*{box-sizing:border-box}
html{scroll-behavior:smooth;scroll-padding-top:120px}
body{margin:0;background:#E3E6EA;color:#17191D;font:16px/1.55 Inter,system-ui,-apple-system,"Segoe UI",Roboto,Helvetica,Arial,sans-serif}
h1,h2,h3,p{margin:0}
a{color:#B53C08}a:hover{color:#8F2F06}
.wrap{max-width:1320px;margin:0 auto;padding:0 24px}
.mono,.tab,.gl,.spec .k,.pg-code{font-family:ui-monospace,"SF Mono","Cascadia Mono",Consolas,"Liberation Mono",monospace}
.btn{display:inline-flex;align-items:center;justify-content:center;gap:10px;min-height:48px;padding:0 20px;border-radius:10px;font-weight:600;font-size:15px;text-decoration:none;white-space:nowrap;text-align:center}
.btn-a{background:#FF6B1A;color:#17191D;box-shadow:inset 0 -2px 0 rgba(23,25,29,.18)}.btn-a:hover{background:#FF8A47;color:#17191D}
.btn-b{background:#fff;border:1px solid #AEB4BC;color:#17191D}.btn-b:hover{border-color:#FF6B1A;color:#17191D}
.lk{display:inline-flex;align-items:center;gap:8px;min-height:44px;font-weight:600;font-size:15px;color:#B53C08;text-decoration:none}.lk:hover{color:#8F2F06}
.top{position:sticky;top:0;z-index:20;background:rgba(255,255,255,.96);border-bottom:1px solid #C3C8CF}
.top .wrap{display:flex;flex-wrap:wrap;align-items:center;gap:0 28px;min-height:64px}
.marchio{display:flex;align-items:center;gap:10px}
.logo{display:inline-flex;align-items:center;min-height:40px;padding:0 16px;border-radius:999px;background:#fff;color:#15172B;text-decoration:none;font-family:Bungee,"Arial Black",sans-serif;font-size:17px;line-height:1;border:1px solid #15172B;box-shadow:0 3px 0 #15172B}
.logo:hover{color:#15172B;box-shadow:0 3px 0 #FF6B1A}.sezlogo{display:flex;align-items:center;min-height:44px;font-size:13px;color:#4A4F57;text-decoration:none}.sezlogo:hover{color:#B53C08}
nav.menu{display:flex;gap:4px 22px;flex:1 1 auto;justify-content:flex-end;align-items:center;scrollbar-width:none}
nav.menu a{color:#3A3E45;text-decoration:none;padding:12px 0;white-space:nowrap;font-size:14px}nav.menu a:hover{color:#B53C08}
nav.menu .lingua{border:1px solid #AEB4BC;border-radius:8px;padding:5px 9px;font-weight:600;font-size:13px}
.cof{min-height:44px;padding:0 16px;font-size:14px}.cof svg{color:#B53C08}.cof .s{display:none}
.card{background:#fff;border:1px solid #C3C8CF;box-shadow:0 1px 0 rgba(23,25,29,.04),0 8px 20px -14px rgba(23,25,29,.35)}
.intro{display:flex;flex-wrap:wrap;gap:24px 36px;align-items:center;padding:28px;border-radius:16px}
.h1{font-weight:600;font-size:34px;line-height:1.1;letter-spacing:-.025em}
.spec{list-style:none;margin:0;padding:0;flex:1 1 380px;max-width:520px;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:8px}
.spec li{display:flex;flex-direction:column;gap:2px;padding:12px 14px;background:#F1F3F5;border:1px solid #CBD0D6;border-radius:10px;font-size:15px;line-height:1.35}
.spec .k{font-size:11px;letter-spacing:.1em;text-transform:uppercase;color:#5A5F68}.spec .no{background:#fff;border:1px dashed #9AA0A8}
.sec{padding-top:72px}
.sh{display:flex;flex-wrap:wrap;gap:16px 24px;align-items:flex-end;justify-content:space-between;margin-bottom:28px}
.h2{font-weight:600;font-size:40px;line-height:1.08;letter-spacing:-.025em}.sub{margin-top:8px;color:#4A4F57;max-width:62ch}
.mods{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:56px 24px;padding-top:30px;background:linear-gradient(#AEB4BC,#AEB4BC) 31px 0/2px 100% no-repeat}
.mod{grid-column:span 2;position:relative;border-radius:0 16px 16px 16px;scroll-margin-top:150px}.mod.half{grid-column:span 1;display:flex;flex-direction:column}.half .mb{flex:1}
.tab{position:absolute;left:-1px;bottom:calc(100% - 1px);display:flex;gap:8px;align-items:center;height:31px;padding:0 14px;background:#fff;border:1px solid #C3C8CF;border-bottom:0;border-radius:10px 10px 0 0;font-size:12px;font-weight:500;letter-spacing:.08em;color:#5A5F68}
.mh{display:flex;flex-wrap:wrap;gap:16px 28px;align-items:center;padding:24px;border-bottom:1px solid #D5D9DE}
.ph{display:block;width:208px;height:auto;aspect-ratio:16/10;object-fit:cover;border-radius:10px;background:#E3E6EA}
.inf{flex:1 1 320px;min-width:0}.mt{font-weight:600;font-size:32px;line-height:1.08;letter-spacing:-.02em}
.act{flex:none;display:flex;flex-direction:column;align-items:flex-end;gap:2px}
.mb{padding:20px 24px 24px;display:flex;flex-direction:column;gap:18px;background:#EEF0F3;border-radius:0 0 15px 15px}
.gl{display:flex;gap:10px;margin-bottom:8px;font-size:12px;font-weight:500;line-height:1.2;letter-spacing:.08em;text-transform:uppercase;color:#4A4F57}
.its{list-style:none;margin:0;padding:0;display:grid;grid-template-columns:repeat(auto-fill,minmax(188px,1fr));gap:6px}
.it{display:flex;align-items:center;gap:10px;min-height:52px;padding:2px 10px 2px 2px;background:#fff;border:1px solid #C3C8CF;border-radius:8px;box-shadow:0 1px 2px rgba(23,25,29,.08);font-size:13.5px;line-height:1.25}
.it:hover{border-color:#FF6B1A}
.ico{flex:none;width:48px;height:48px;background:url(/minecraft/img/icone.png) no-repeat;background-size:768px auto}
.sl{list-style:none;margin:0;padding:0;display:flex;flex-wrap:wrap;gap:4px}
.sl li{width:52px;height:52px;display:grid;place-items:center;background:#fff;border:1px solid #C3C8CF;border-radius:8px;box-shadow:0 1px 2px rgba(23,25,29,.08)}.sl li:hover{border-color:#FF6B1A}
.gal{list-style:none;margin:0;padding:0;display:grid;grid-template-columns:repeat(4,minmax(0,1fr));grid-auto-rows:168px;gap:8px}.gal .big{grid-column:span 2;grid-row:span 2}
.gal a{position:relative;display:block;height:100%;overflow:hidden;border:1px solid #C3C8CF;border-radius:12px;background:#fff;text-decoration:none;color:#17191D}
.gal img{display:block;width:100%;height:100%;object-fit:cover;transition:transform .25s}.gal a:hover img{transform:scale(1.03)}
.cap{position:absolute;left:0;right:0;bottom:0;display:flex;flex-direction:column;padding:8px 12px;background:rgba(255,255,255,.94);font-size:13px;line-height:1.35}
.cap .mono,.fotos small{font-size:11px;font-weight:600;letter-spacing:.08em;text-transform:uppercase;color:#B53C08}
.gal .more{display:flex;flex-direction:column;justify-content:space-between;padding:16px;border:2px solid #FF6B1A}
.fotos{list-style:none;margin:0;padding:0;display:grid;grid-template-columns:repeat(auto-fill,minmax(250px,1fr));gap:12px}
.fotos a{display:block;overflow:hidden;background:#fff;border:1px solid #C3C8CF;border-radius:12px;text-decoration:none;color:#17191D;box-shadow:0 8px 20px -14px rgba(23,25,29,.35)}
.fotos img{display:block;width:100%;height:auto;aspect-ratio:16/10;object-fit:cover;background:#E3E6EA}
.fotos span{display:block;padding:8px 12px 10px;font-size:14px}.fotos small{display:block;font-family:ui-monospace,"SF Mono",Consolas,monospace}
.steps{list-style:none;margin:0;padding:0;display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:10px}
.step{position:relative;padding:22px 24px 24px;border-radius:14px}
.step+.step::before{content:"";position:absolute;left:-11px;top:30px;width:12px;height:12px;border-radius:3px;background:#FF6B1A}
code{font-family:ui-monospace,"SF Mono",Consolas,monospace;font-size:13px;color:#17191D;background:#E6E9ED;border-radius:4px;padding:1px 5px}
.docs{display:grid;grid-template-columns:repeat(auto-fill,minmax(min(270px,100%),1fr));gap:8px}
.doc{padding:16px 18px 8px;border-radius:14px}.dh{display:flex;gap:10px;align-items:baseline;font-size:18px;font-weight:600;margin-bottom:6px}
.doc a{display:flex;justify-content:space-between;align-items:center;gap:12px;min-height:44px;border-top:1px solid #E1E4E8;color:#17191D;text-decoration:none;font-size:15px}.doc a:hover{color:#B53C08}
.endrow{display:grid;grid-template-columns:minmax(0,1.6fr) minmax(0,1fr);gap:24px;align-items:start}
details{border-radius:12px}details+details{margin-top:6px}
summary{display:flex;justify-content:space-between;align-items:center;gap:16px;min-height:56px;padding:12px 18px;font-weight:600;cursor:pointer;list-style:none}
summary::-webkit-details-marker{display:none}summary::after{content:"+";flex:none;font:500 20px/1 ui-monospace,Consolas,monospace;color:#B53C08}details[open] summary::after{content:"\2013"}
.caffe{background:#FF6B1A;color:#17191D;border-radius:16px;box-shadow:0 8px 20px -14px rgba(23,25,29,.45);padding:32px 30px 30px;display:flex;flex-direction:column;gap:14px;justify-content:center}
.caffe .btn{align-self:flex-start;background:#fff;color:#17191D;min-height:52px;padding:0 24px}.caffe .btn:hover{background:#FFF4EC}
footer{border-top:1px solid #C3C8CF}
footer .wrap{display:flex;flex-wrap:wrap;gap:12px 32px;align-items:center;justify-content:space-between;padding-top:24px;padding-bottom:28px}
dialog.visore{border:0;padding:0;background:transparent;max-width:min(1280px,96vw);width:100%}
dialog.visore::backdrop{background:rgba(23,25,29,.88)}
.visore figure{margin:0;background:#fff;border-radius:14px;overflow:hidden}
.visore img{display:block;width:100%;height:auto;max-height:80vh;object-fit:contain;background:#17191D}
.visore figcaption{display:flex;flex-wrap:wrap;gap:8px 16px;align-items:center;justify-content:space-between;padding:10px 14px}
.visore .tasti{display:flex;gap:8px}
.visore button{min-width:44px;min-height:44px;background:#fff;color:#17191D;border:1px solid #AEB4BC;border-radius:10px;font-size:20px;cursor:pointer}.visore button:hover{border-color:#FF6B1A}
@media (min-width:961px){.half .ph{width:150px}.half .act{flex:1 1 100%;flex-direction:row;flex-wrap:wrap;justify-content:space-between;align-items:center;gap:8px 16px}}
@media (max-width:1100px){
  .cof{order:2;margin-left:auto}
  nav.menu{order:3;flex:1 1 100%;justify-content:flex-start;flex-wrap:nowrap;overflow-x:auto;border-top:1px solid #E1E4E8}
  nav.menu::-webkit-scrollbar{display:none}
}
@media (max-width:960px){
  .mod.half{grid-column:span 2}
  .ph{width:150px}
  .act{flex:1 1 100%;flex-direction:row;flex-wrap:wrap;justify-content:space-between;align-items:center;gap:8px 16px}
  .endrow{grid-template-columns:minmax(0,1fr)}
  .gal{grid-template-columns:repeat(3,minmax(0,1fr))}
  .steps{grid-template-columns:minmax(0,1fr)}
  .step+.step::before{left:30px;top:-11px}
  .spec{max-width:none}
}
@media (max-width:600px){
  .wrap{padding-left:16px;padding-right:16px}
  .top .wrap{gap:0 12px}
  .logo{font-size:15px;padding:0 12px}.marchio{gap:6px}
  .cof .l{display:none}.cof .s{display:inline}
  .intro{padding:20px}.h1{font-size:28px}
  .ib .btn{flex:1 1 100%}
  .sec{padding-top:56px}.h2{font-size:30px}
  .mods{gap:52px 0}
  .mh{padding:16px}.mh>a{width:100%}.ph{width:100%;aspect-ratio:16/8}
  .act .btn{flex:1 1 100%;white-space:normal}
  .mb{padding:16px}.mt{font-size:28px}
  .its{grid-template-columns:repeat(auto-fill,minmax(136px,1fr))}
  .sl li{width:44px;height:44px}.sl .ico{transform:scale(.8)}
  .gal{grid-template-columns:repeat(2,minmax(0,1fr));grid-auto-rows:124px}
  .fotos{grid-template-columns:repeat(2,minmax(0,1fr));gap:8px}.fotos span{padding:6px 8px 8px;font-size:13px}
  .caffe{padding:24px 20px}
}
@media (max-width:380px){.sezlogo{display:none}}
'@

function Testa($titolo, $descr, $url, $altro, $extraHead) {
  # $url = questa pagina, $altro = la stessa pagina nell'altra lingua
  $it = if ($script:L -eq 'it') { $url } else { $altro }
  $enU = if ($script:L -eq 'en') { $url } else { $altro }
  return @"
<!doctype html>
<html lang="$($script:L)">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>$(E $titolo)</title>
<meta name="description" content="$(E $descr)">
<meta name="theme-color" content="#FFFFFF">
<meta name="robots" content="index, follow, max-image-preview:large">
<link rel="canonical" href="$url">
<link rel="alternate" hreflang="it" href="$it">
<link rel="alternate" hreflang="en" href="$enU">
<link rel="alternate" hreflang="x-default" href="$enU">
<meta property="og:type" content="website">
<meta property="og:site_name" content="PIXEPOLY">
<meta property="og:title" content="$(E $titolo)">
<meta property="og:description" content="$(E $descr)">
<meta property="og:url" content="$url">
<meta property="og:image" content="https://pixepoly.com/img/og/minecraft.png">
<meta property="og:image:width" content="1200">
<meta property="og:image:height" content="630">
<meta property="og:image:alt" content="$(T 'Gattodoro e i suoi amici in Minecraft' 'Gattodoro and friends in Minecraft')">
<meta property="og:locale" content="$(T 'it_IT' 'en_US')">
<meta property="og:locale:alternate" content="$(T 'en_US' 'it_IT')">
<meta name="twitter:card" content="summary_large_image">
<link rel="icon" href="/favicon.svg" type="image/svg+xml">
<link rel="stylesheet" href="/fonts/fonts.css">
$extraHead
<script>
// statistiche anonime di pixepoly.com (stesso contatore del resto del sito, niente cookie)
(function(){try{
var L=location,n=navigator;
if(L.hostname!=='pixepoly.com'||n.webdriver||/bot|crawl|spider|slurp|lighthouse|headless|preview/i.test(n.userAgent||''))return;
var p=L.pathname.replace(/index\.html$/,''),r='',f=document.referrer;
if(f){var u=new URL(f);r=u.hostname===L.hostname?'interno':u.hostname.replace(/^www\./,'')}
var go=function(p,r){var q='/hit?p='+encodeURIComponent(p)+'&r='+encodeURIComponent(r)+'&l='+((n.language||'').slice(0,2).toLowerCase())+'&d='+(matchMedia('(pointer:coarse)').matches?'touch':'desk');
if(!(n.sendBeacon&&n.sendBeacon(q)))fetch(q,{method:'POST',keepalive:true,credentials:'omit'})};
go(p,r);
// download: un segnale per clic su "Scarica" con p=/scarica/minecraft/<pacchetto>/ (la pagina /stats/ li conta a parte)
document.addEventListener('click',function(e){try{var a=e.target.closest&&e.target.closest('a[href]'),m=a&&a.pathname.match(/\/download\/(?:pixepoly-minecraft-)?([\w-]+)\.zip/);
if(m)go('/scarica/minecraft/'+m[1]+'/',L.pathname.indexOf('/en/')===0?'en':'it')}catch(x){}},true);
}catch(e){}})();
</script>
<style>
$css
</style>
</head>
<body>
"@
}

function Menu($base, $altraLingua) {
  $caffe = T '/dona/' '/en/donate/'
  return @"
<header class="top"><div class="wrap">
<div class="marchio"><a class="logo" href="$(T '/' '/en/')" title="$(T 'Vai al sito pixepoly.com' 'Go to pixepoly.com')">PIXEPOLY</a><a class="sezlogo mono" href="$base">/minecraft</a></div>
<nav class="menu" aria-label="$(T 'Pagina' 'Page')">
<a href="$($base)#oggetti">$(T 'Oggetti' 'Items')</a>
<a href="$($base)galleria/">$(T 'Galleria' 'Gallery')</a>
<a href="$($base)#installa">$(T 'Installazione' 'Install')</a>
<a href="$($base)#istruzioni">$(T 'Istruzioni' 'Instructions')</a>
<a href="$($base)#domande">$(T 'Domande' 'FAQ')</a>
<a href="$GITHUB">GitHub</a>
<a class="lingua" href="$altraLingua" hreflang="$(T 'en' 'it')" lang="$(T 'en' 'it')" title="$(T 'English version' 'Versione italiana')">$(T 'EN' 'IT')</a>
</nav>
<a class="btn btn-b cof" href="$caffe">$svgCaffe<span class="l">$(T 'Offrimi un caffè' 'Buy me a coffee')</span><span class="s">$(T 'Caffè' 'Coffee')</span></a>
</div></header>
"@
}
function Piede() {
  return @"
<footer><div class="wrap">
<p class="mono" style="font-size:12px;line-height:1.6;color:#4A4F57;max-width:820px">© Pixepoly · NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.</p>
<div style="display:flex;flex-wrap:wrap;gap:0 24px"><a class="lk" href="$(T '/' '/en/')">$(T 'Sito ufficiale: pixepoly.com' 'Official site: pixepoly.com')</a><a class="lk" href="$GITHUB">$svgCodice<span>$(T 'Codice su GitHub' 'Code on GitHub')</span></a></div>
</div></footer>
"@
}
function Caffe() {
  $caffe = T '/dona/' '/en/donate/'
  return @"
<div class="caffe">
<span style="display:flex">$($svgCaffe.Replace('width="18" height="18"', 'width="36" height="36"'))</span>
<h2 style="font-weight:600;font-size:30px;line-height:1.1;letter-spacing:-.02em">$(T 'Ti piacciono? Offrimi un caffè' 'Do you like them? Buy me a coffee')</h2>
<p style="color:#1E1408">$(T 'I mod restano gratis. Un caffè mi aiuta a trovare il tempo per il prossimo gadget di Gattodoro.' 'The mods stay free. A coffee helps me find the time for Gattodoro’’s next gadget.')</p>
<a class="btn" href="$caffe">$svgCaffe<span>$(T 'Supportami su Ko-fi' 'Support me on Ko-fi')</span></a>
</div>
"@
}
function Visore() {
  return @"
<dialog class="visore" id="visore" aria-label="$(T 'Foto a schermo intero' 'Full screen photo')">
<figure><img id="v-img" alt=""><figcaption><span id="v-did"></span><span class="tasti"><button type="button" id="v-prec" aria-label="$(T 'Foto precedente' 'Previous photo')">&#8249;</button><button type="button" id="v-succ" aria-label="$(T 'Foto successiva' 'Next photo')">&#8250;</button><button type="button" id="v-chiudi" aria-label="$(T 'Chiudi' 'Close')">&#215;</button></span></figcaption></figure>
</dialog>
<script>
(function(){
var d=document.getElementById('visore');if(!d||!d.showModal)return;
var l=[].slice.call(document.querySelectorAll('a[data-did]')),k=0,img=document.getElementById('v-img'),did=document.getElementById('v-did');
function vai(i){k=(i+l.length)%l.length;var a=l[k];img.src=a.href;img.alt=a.querySelector('img').alt;did.textContent=a.getAttribute('data-did');}
l.forEach(function(a,i){a.addEventListener('click',function(e){e.preventDefault();vai(i);d.showModal();});});
document.getElementById('v-prec').onclick=function(){vai(k-1)};
document.getElementById('v-succ').onclick=function(){vai(k+1)};
document.getElementById('v-chiudi').onclick=function(){d.close()};
d.addEventListener('click',function(e){if(e.target===d)d.close();});
d.addEventListener('keydown',function(e){if(e.key==='ArrowLeft')vai(k-1);if(e.key==='ArrowRight')vai(k+1);});
})();
</script>
"@
}
function TestoFoto($f) { return (Lab $f) + ': ' + (Did $f) }
# una foto della pagina galleria (didascalia sotto)
function Foto($f) {
  $t = TestoFoto $f
  return "<li><a href=""$($A)img/galleria/$($f.file).jpg"" data-did=""$(E $t)""><img src=""$($A)img/galleria/$($f.file)-m.jpg"" alt=""$(E $t)"" width=""480"" height=""300"" loading=""lazy"" decoding=""async""><span><small>$(E (Lab $f))</small>$(E (Did $f))</span></a></li>"
}
function Pos($i) { return "background-position:-$(($i % 16) * 48)px -$([math]::Floor($i / 16) * 48)px" }
function Nome($o) { if ($script:L -eq 'en') { return $nomeEn[[int]$o.i] } else { return $o.nome } }
function Scrivi($file, $sb) { New-Item -ItemType Directory -Force (Split-Path $file) | Out-Null; [IO.File]::WriteAllText($file, $sb.ToString(), (New-Object Text.UTF8Encoding $false)) }

# un modulo (una sezione con tutti i suoi oggetti)
function Modulo($s, $k, $base) {
  $fs = $foto | Where-Object { $_.file -eq $s.foto } | Select-Object -First 1
  $num = '{0:D2}' -f ($k + 1)
  $mezzo = if ($s.mezzo) { ' half' } else { '' }
  $h = New-Object System.Text.StringBuilder
  [void]$h.Append(@"
<section id="$($s.id)" class="mod card$mezzo">
<div class="tab"><span>MOD</span><span style="color:#B53C08">$num</span><span style="color:#6B707A">/ 07</span></div>
<div class="mh">
<a href="$($base)galleria/#$($s.id)" style="display:block;flex:none" title="$(T 'Foto' 'Photos'): $(T $s.it $s.en)"><img class="ph" src="$($A)img/galleria/$($s.foto)-m.jpg" alt="$(E (TestoFoto $fs))" width="480" height="300" loading="lazy"></a>
<div class="inf">
<div style="display:flex;flex-wrap:wrap;align-items:baseline;gap:4px 14px"><h2 class="mt">$(T $s.it $s.en)</h2><span class="mono" style="font-size:13px;color:#B53C08;letter-spacing:.06em">$($s.n) $(T 'OGGETTI' 'ITEMS')</span></div>
<p style="margin-top:6px;color:#4A4F57;font-size:15px;max-width:60ch">$(E (T $s.dit $s.den))</p>
</div>
<div class="act">
<a class="btn btn-a" href="$($A)download/$($s.zip)" download>$svgGiu<span>$(T 'Scarica' 'Download') $(T $s.it $s.en) · $(Peso $s.zip)</span></a>
<a class="lk" href="$($istruzioni[$s.id][0][2])">$svgDoc<span>$(T 'Istruzioni' 'Instructions')</span></a>
</div>
</div>
<div class="mb">

"@)
  foreach ($g in $oggetti.($s.id)) {
    $gn = if ($script:L -eq 'en' -and $gruppiEn[$g.nome]) { $gruppiEn[$g.nome] } else { $g.nome }
    [void]$h.Append("<div><h3 class=""gl""><span>$(E $gn)</span><span style=""color:#B53C08"">$('{0:D2}' -f @($g.o).Count)</span></h3>`n")
    if ($g.soloIcone) {
      [void]$h.Append("<ul class=""sl"">")
      foreach ($o in $g.o) { [void]$h.Append("<li title=""$(E (Nome $o))""><span class=""ico"" role=""img"" aria-label=""$(E (Nome $o))"" style=""$(Pos $o.i)""></span></li>") }
    } else {
      [void]$h.Append("<ul class=""its"">")
      foreach ($o in $g.o) { [void]$h.Append("<li class=""it""><span class=""ico"" aria-hidden=""true"" style=""$(Pos $o.i)""></span><span>$(E (Nome $o))</span></li>") }
    }
    [void]$h.Append("</ul></div>`n")
  }
  [void]$h.Append("</div>`n</section>`n`n")
  return $h.ToString()
}

# ------------------------------------------------------------------------------------- pagina principale
function Principale() {
  $base = T '/minecraft/' '/en/minecraft/'
  $url = "https://pixepoly.com$base"
  $altro = T 'https://pixepoly.com/en/minecraft/' 'https://pixepoly.com/minecraft/'
  $ld = [ordered]@{
    '@context' = 'https://schema.org'; '@type' = 'CollectionPage'; name = (T 'Mod per Minecraft gratis' 'Free Minecraft mods'); url = $url; inLanguage = $script:L
    isPartOf = [ordered]@{ '@type' = 'WebSite'; name = 'PIXEPOLY'; url = 'https://pixepoly.com/' }
    primaryImageOfPage = 'https://pixepoly.com/img/og/minecraft.png'
    mainEntity = [ordered]@{ '@type' = 'ItemList'; itemListElement = @() }
  }
  $pos = 1
  foreach ($s in $sezioni) {
    $ld.mainEntity.itemListElement += [ordered]@{ '@type' = 'ListItem'; position = $pos; item = [ordered]@{ '@type' = 'SoftwareApplication'; name = "Pixepoly $(T $s.it $s.en) $(T 'per Minecraft' 'for Minecraft')"; description = (T $s.dit $s.den); applicationCategory = 'GameApplication'; operatingSystem = 'Windows, macOS, Linux'; downloadUrl = "https://pixepoly.com/minecraft/download/$($s.zip)"; offers = [ordered]@{ '@type' = 'Offer'; price = '0'; priceCurrency = 'EUR' } } }
    $pos++
  }
  $ldJson = ($ld | ConvertTo-Json -Depth 8 -Compress).Replace('</', '<\/')

  $h = New-Object System.Text.StringBuilder
  [void]$h.Append((Testa (T 'Mod per Minecraft gratis: Gattodoro, case e navi – PIXEPOLY' 'Free Minecraft mods: Gattodoro, houses and ships – PIXEPOLY') (T "Mod Fabric gratuiti per Minecraft Java 26.3: $totale oggetti nuovi. Gattodoro, case e castelli da un cubo, navi, auto, ascensori, mobili, Babbo Natale." "Free Fabric mods for Minecraft Java 26.3: $totale new items. Gattodoro, houses and castles from a cube, ships, cars, elevators, furniture, Santa Claus.") $url $altro "<script type=""application/ld+json"">$ldJson</script>"))
  [void]$h.Append((Menu $base $(T '/en/minecraft/' '/minecraft/')))
  [void]$h.Append(@"

<section id="inizio" class="wrap" style="padding-top:32px">
<div class="intro card">
<div style="flex:1 1 440px;min-width:0;display:flex;flex-direction:column;gap:10px">
<p class="mono" style="font-size:12px;letter-spacing:.12em;color:#B53C08;text-transform:uppercase">$(T 'Mod gratuiti · Fabric' 'Free mods · Fabric')</p>
<h1 class="h1">$(T 'Mod per Minecraft Java con Fabric' 'Minecraft Java mods for Fabric')</h1>
<p style="color:#4A4F57;max-width:64ch">$(T 'Fabric è il caricatore di mod gratuito per Minecraft Java: lo installi una volta con un doppio clic, poi metti i mod nella cartella <code>mods</code>. Questi sono fatti per Minecraft Java 26.3 e funzionano solo su computer.' 'Fabric is the free mod loader for Minecraft Java: you install it once with a double click, then put the mods in the <code>mods</code> folder. These are made for Minecraft Java 26.3 and only work on a computer.')</p>
<div class="ib" style="display:flex;flex-wrap:wrap;align-items:center;gap:8px 22px;margin-top:4px">
<a class="btn btn-a" href="$($A)download/pixepoly-minecraft-tutto.zip" download style="min-height:52px;padding:0 24px;font-size:16px">$svgGiu<span>$(T 'Scarica tutto' 'Download everything') · $(Peso 'pixepoly-minecraft-tutto.zip')</span></a>
<a class="lk" href="#installa"><span>$(T 'Come si installa, in 3 passi' 'How to install, in 3 steps')</span>$svgFreccia</a>
</div>
</div>
<ul class="spec" aria-label="$(T 'Requisiti' 'Requirements')">
<li><span class="k">$(T 'Gioco' 'Game')</span><b>Minecraft Java 26.3</b></li>
<li><span class="k">$(T 'Caricatore' 'Loader')</span><b>Fabric</b></li>
<li><span class="k">$(T 'Computer' 'Computer')</span><b>Windows, Mac, Linux</b></li>
<li class="no"><span class="k">$(T 'Non funziona su' 'Doesn’’t work on')</span><b>$(T 'Bedrock, console, telefono' 'Bedrock, consoles, phones')</b></li>
</ul>
</div>
</section>

<main id="oggetti" class="wrap sec">
<div class="sh"><div><h2 class="h2">$(T "7 moduli, $totale oggetti" "7 modules, $totale items")</h2><p class="sub">$(T 'Ogni sezione è un pacchetto a sé: scarica solo quelle che ti interessano e mettile insieme, i file in comune sono identici. Oppure prendi tutto in un colpo.' 'Each section is a pack of its own: download only the ones you want and combine them, the shared files are identical. Or grab everything in one go.')</p></div></div>
<div class="mods">

"@)
  $k = 0
  foreach ($s in $sezioni) { [void]$h.Append((Modulo $s $k $base)); $k++ }
  [void]$h.Append("</div>`n</main>`n`n")

  # galleria: una foto grande e sette piccole (al massimo due per tipo), poi il link a tutte le foto
  $scelte = @('nave_a_galeone','ascensore_j_in_discesa_da_dentro','cubocastello_b_carcassonne','rotellino_a_gruppo','coniglio_f_cappello','natale_b_babbo_ed_elfo','nuvole_d_tempio','arredamento_a_cucina')
  [void]$h.Append(@"
<section id="galleria" class="wrap sec">
<div class="sh"><div><h2 class="h2">$(T 'Galleria' 'Gallery')</h2><p class="sub">$(T 'Foto vere dal gioco, scattate con i mod installati.' 'Real screenshots from the game, taken with the mods installed.')</p></div><a class="btn btn-b" href="galleria/"><span>$(T "Tutte le $nFoto foto" "All $nFoto photos")</span>$svgFreccia</a></div>
<ul class="gal">

"@)
  $prima = $true
  foreach ($n in $scelte) {
    $f = $foto | Where-Object { $_.file -eq $n } | Select-Object -First 1
    if (-not $f) { continue }
    $t = TestoFoto $f
    $cls = if ($prima) { ' class="big"' } else { '' }
    $src = if ($prima) { "$($A)img/galleria/$($f.file).jpg" } else { "$($A)img/galleria/$($f.file)-m.jpg" }
    [void]$h.Append("<li$cls><a href=""$($A)img/galleria/$($f.file).jpg"" data-did=""$(E $t)""><img src=""$src"" alt=""$(E $t)"" loading=""lazy"" decoding=""async""><span class=""cap""><span class=""mono"">$(E (Lab $f))</span><span>$(E (Did $f))</span></span></a></li>`n")
    $prima = $false
  }
  [void]$h.Append(@"
<li><a class="more" href="galleria/"><span class="mono" style="font-size:12px;letter-spacing:.1em;color:#4A4F57">$(T 'GALLERIA COMPLETA' 'FULL GALLERY')</span><span><span style="display:block;font-weight:600;font-size:48px;line-height:1;letter-spacing:-.03em;color:#B53C08">$nFoto</span><span style="display:flex;align-items:center;gap:8px;font-weight:600;margin-top:4px">$(T 'foto da vedere' 'photos to see') $svgFreccia</span></span></a></li>
</ul>
</section>

<section id="installa" class="wrap sec">
<div class="sh"><h2 class="h2">$(T 'Installazione in 3 passi' 'Install in 3 steps')</h2></div>
<ol class="steps">
<li class="step card"><p class="mono" style="font-size:12px;letter-spacing:.1em;color:#B53C08">$(T 'PASSO 01' 'STEP 01')</p><h3 style="font-size:20px;font-weight:600;margin:8px 0 6px">$(T 'Installa Fabric' 'Install Fabric')</h3><p style="color:#4A4F57;font-size:15px">$(T 'Nello zip c’’è <code>fabric-installer</code>: aprilo con un doppio clic, scegli Minecraft 26.3 e premi Installa.' 'Each zip contains <code>fabric-installer</code>: open it with a double click, choose Minecraft 26.3 and press Install.')</p></li>
<li class="step card"><p class="mono" style="font-size:12px;letter-spacing:.1em;color:#B53C08">$(T 'PASSO 02' 'STEP 02')</p><h3 style="font-size:20px;font-weight:600;margin:8px 0 6px">$(T 'Copia la cartella mods' 'Copy the mods folder')</h3><p style="color:#4A4F57;font-size:15px">$(T 'Premi Win+R, scrivi <code>%APPDATA%\.minecraft</code> e incolla lì dentro la cartella <code>mods</code> dello zip.' 'Press Win+R, type <code>%APPDATA%\.minecraft</code> and paste the <code>mods</code> folder from the zip in there.')</p></li>
<li class="step card"><p class="mono" style="font-size:12px;letter-spacing:.1em;color:#B53C08">$(T 'PASSO 03' 'STEP 03')</p><h3 style="font-size:20px;font-weight:600;margin:8px 0 6px">$(T 'Gioca' 'Play')</h3><p style="color:#4A4F57;font-size:15px">$(T 'Nel launcher scegli il profilo <code>fabric-loader-26.3</code>. Trovi tutto nelle nuove schede dell’’inventario creativo.' 'In the launcher pick the <code>fabric-loader-26.3</code> profile. You’’ll find everything in the new tabs of the creative inventory.')</p></li>
</ol>
</section>

<section id="istruzioni" class="wrap sec">
<div class="sh"><div><h2 class="h2">$(T 'Istruzioni' 'Instructions')</h2><p class="sub">$(T 'Come si usa ogni oggetto, le ricette e i trucchi: è tutto scritto nei README su GitHub, insieme al codice dei mod.' 'How every item works, the recipes and the tricks are all written in the README files on GitHub, next to the code of the mods. For now they are in Italian.')</p></div>
<div style="display:flex;flex-wrap:wrap;gap:10px"><a class="btn btn-a" href="$README">$svgDoc<span>$(T 'Leggi le istruzioni' 'Read the instructions')</span></a><a class="btn btn-b" href="$GITHUB">$svgCodice<span>$(T 'Codice su GitHub' 'Code on GitHub')</span></a></div></div>
<div class="docs">

"@)
  $k = 1
  foreach ($s in $sezioni) {
    [void]$h.Append("<div class=""doc card""><h3 class=""dh""><span class=""mono"" style=""color:#B53C08;font-size:12px"">$('{0:D2}' -f $k)</span>$(T $s.it $s.en)</h3>")
    foreach ($l in $istruzioni[$s.id]) { [void]$h.Append("<a href=""$($l[2])""><span>$(E (T $l[0] $l[1]))</span>$svgFreccia</a>") }
    [void]$h.Append("</div>`n")
    $k++
  }
  [void]$h.Append("<div class=""doc card""><h3 class=""dh""><span class=""mono"" style=""color:#B53C08;font-size:12px"">+</span>$(T 'Installazione' 'Install')</h3><a href=""$GITHUB#installazione""><span>$(T 'Installare Fabric e i mod' 'Installing Fabric and the mods')</span>$svgFreccia</a><a href=""$GITHUB#gli-altri-mod-di-questo-repository""><span>$(T 'Le schede dell’’inventario' 'The inventory tabs')</span>$svgFreccia</a></div>`n")
  [void]$h.Append(@"
</div>
</section>

<section id="domande" class="wrap sec" style="padding-bottom:72px">
<div class="endrow">
<div><h2 class="h2" style="margin-bottom:24px">$(T 'Domande frequenti' 'Frequently asked questions')</h2>

"@)
  $faq = @(
    @((T 'Funziona su Bedrock, console o telefono?' 'Do they work on Bedrock, consoles or phones?'), (T 'No. Sono mod per Minecraft Java Edition 26.3 su computer (Windows, Mac o Linux), con Fabric.' 'No. These are mods for Minecraft Java Edition 26.3 on a computer (Windows, Mac or Linux), with Fabric.')),
    @((T 'Costano qualcosa?' 'Do they cost anything?'), (T 'No, sono gratis e il codice è aperto su GitHub. Se ti piacciono puoi offrirmi un caffè, ma non è obbligatorio.' 'No, they are free and the code is open on GitHub. If you like them you can buy me a coffee, but you don’’t have to.')),
    @((T 'Posso installare solo alcune sezioni?' 'Can I install only some sections?'), (T 'Sì. Scarica solo i pacchetti che ti interessano: i file con lo stesso nome sono identici e si possono sovrascrivere.' 'Yes. Download only the packs you want: files with the same name are identical and can be overwritten.')),
    @((T 'Funzionano in multiplayer?' 'Do they work in multiplayer?'), (T 'Sì, ma i mod vanno installati sia sul server sia su ogni computer che si collega. Il Cappello a elica sul server richiede allow-flight=true.' 'Yes, but the mods must be installed on the server and on every computer that joins. On a server the Propeller Cap needs allow-flight=true.')),
    @((T 'I mondi salvati si rovinano?' 'Will my saved worlds break?'), (T 'Se togli un mod, i suoi blocchi spariscono da quel mondo ma il resto rimane. Prima di provare qualcosa di nuovo, fai sempre una copia del mondo.' 'If you remove a mod, its blocks disappear from that world but everything else stays. Before trying something new, always make a copy of your world.'))
  )
  if ($script:L -eq 'en') { $faq += ,@('Are the mods in English?', 'Yes: in the game every item has its English name. The detailed instructions on GitHub and the LEGGIMI.txt file inside the zips are in Italian for now.') }
  foreach ($q in $faq) { [void]$h.Append("<details class=""card""><summary>$(E $q[0])</summary><p style=""padding:0 18px 16px;color:#4A4F57;font-size:15px"">$(E $q[1])</p></details>`n") }
  [void]$h.Append("</div>`n")
  [void]$h.Append((Caffe))
  [void]$h.Append("</div>`n</section>`n`n")
  [void]$h.Append((Piede))
  [void]$h.Append((Visore))
  [void]$h.Append("</body>`n</html>`n")
  return $h
}

# ------------------------------------------------------------------------------------- galleria
function PaginaGalleria() {
  $base = T '/minecraft/' '/en/minecraft/'
  $url = "https://pixepoly.com$($base)galleria/"
  $altro = T 'https://pixepoly.com/en/minecraft/galleria/' 'https://pixepoly.com/minecraft/galleria/'
  $g2 = New-Object System.Text.StringBuilder
  [void]$g2.Append((Testa (T "Galleria: $nFoto foto dei mod Minecraft – PIXEPOLY" "Gallery: $nFoto photos of the Minecraft mods – PIXEPOLY") (T 'Le foto dei mod gratuiti per Minecraft Java: ascensore, navi, auto, Cubo Casa e Cubo Castello, Gattodoro, Babbo Natale, strade, nuvole e mobili.' 'Photos of the free mods for Minecraft Java: elevator, ships, cars, House Cube and Castle Cube, Gattodoro, Santa Claus, roads, clouds and furniture.') $url $altro ''))
  [void]$g2.Append((Menu $base $(T '/en/minecraft/galleria/' '/minecraft/galleria/')))
  [void]$g2.Append(@"
<main class="wrap" style="padding-top:32px;padding-bottom:72px;display:flex;flex-direction:column;gap:48px">
<div class="intro card">
<div style="flex:1 1 440px;min-width:0;display:flex;flex-direction:column;gap:8px">
<p class="mono" style="font-size:12px;letter-spacing:.12em;color:#B53C08;text-transform:uppercase">$(T 'Mod Fabric per Minecraft Java' 'Fabric mods for Minecraft Java')</p>
<h1 class="h1">$(T "Galleria: $nFoto foto" "Gallery: $nFoto photos")</h1>
<p style="color:#4A4F57">$(T 'Foto vere dal gioco. Clicca una foto per vederla grande, con le frecce passi alla successiva.' 'Real screenshots from the game. Click a photo to see it big, use the arrows to go to the next one.')</p>
</div>
<div class="ib" style="display:flex;flex-wrap:wrap;gap:8px 20px;align-items:center"><a class="btn btn-a" href="$($A)download/pixepoly-minecraft-tutto.zip" download style="min-height:52px">$svgGiu<span>$(T 'Scarica tutti i mod' 'Download all the mods') · $(Peso 'pixepoly-minecraft-tutto.zip')</span></a><a class="lk" href="$base">$(T 'Tutti gli oggetti' 'All the items') $svgFreccia</a></div>
</div>

"@)
  $k = 1
  foreach ($s in $sezioni) {
    $lista = @($foto | Where-Object { $_.sez -eq $s.id })
    if (-not $lista.Count) { continue }
    [void]$g2.Append(@"
<section id="$($s.id)" style="scroll-margin-top:130px">
<div style="display:flex;flex-wrap:wrap;gap:8px 20px;align-items:baseline;justify-content:space-between;margin-bottom:14px">
<h2 style="display:flex;flex-wrap:wrap;align-items:baseline;gap:4px 14px;font-weight:600;font-size:30px;letter-spacing:-.02em"><span class="mono" style="font-size:13px;color:#B53C08;letter-spacing:.06em">$('{0:D2}' -f $k)</span>$(T $s.it $s.en)<span class="mono" style="font-size:13px;color:#4A4F57;letter-spacing:.06em">$($lista.Count) $(T 'FOTO' 'PHOTOS')</span></h2>
<a class="lk" href="$($A)download/$($s.zip)" download>$svgGiu<span>$(T 'Scarica' 'Download') $(T $s.it $s.en) · $(Peso $s.zip)</span></a>
</div>
<ul class="fotos">

"@)
    foreach ($f in $lista) { [void]$g2.Append((Foto $f) + "`n") }
    [void]$g2.Append("</ul>`n</section>`n`n")
    $k++
  }
  [void]$g2.Append((Caffe))
  [void]$g2.Append("</main>`n`n")
  [void]$g2.Append((Piede))
  [void]$g2.Append((Visore))
  [void]$g2.Append("</body>`n</html>`n")
  return $g2
}

foreach ($lingua in 'it', 'en') {
  $script:L = $lingua
  $dir = if ($lingua -eq 'it') { $mc } else { "$sito\en\minecraft" }
  Scrivi "$dir\index.html" (Principale)
  Scrivi "$dir\galleria\index.html" (PaginaGalleria)
}
$peso = (Get-ChildItem $sito -Recurse -File | Measure-Object Length -Sum).Sum
"Pagine create (IT + EN): minecraft/, minecraft/galleria/, en/minecraft/, en/minecraft/galleria/ - $totale oggetti, $nFoto foto"
"Cartella sito: $([math]::Round($peso/1MB,1)) MB"
