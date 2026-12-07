# Genera le pagine HTML di pixepoly.com/minecraft/ nella cartella pixepoly-minecraft\sito\:
#   sito/minecraft/index.html            la pagina principale (tutti gli oggetti, galleria, installazione, domande)
#   sito/minecraft/galleria/index.html   tutte le foto, divise per sezione, con visore a schermo intero
#   sito/minecraft/img/                  icone e foto (le foto le prepara make-galleria.ps1)
#   sito/minecraft/download/             gli zip (li prepara make-zip.ps1)
#   sito/img/og/minecraft.png            immagine per i social
# Basta copiare il contenuto di sito\ nella radice di pixepoly.com.
# Uso:  powershell -ExecutionPolicy Bypass -File pixepoly-minecraft\build-sito.ps1
$ErrorActionPreference = 'Stop'
$here = $PSScriptRoot
$sito = Join-Path $here 'sito'
$mc = Join-Path $sito 'minecraft'
foreach ($d in "$mc\img", "$mc\galleria", "$mc\download", "$sito\img\og") { New-Item -ItemType Directory -Force $d | Out-Null }
Copy-Item "$here\icone\atlas.png" "$mc\img\icone.png" -Force
Copy-Item "$here\minecraft-og.png" "$sito\img\og\minecraft.png" -Force
if (Test-Path "$here\download") { Copy-Item "$here\download\*.zip" "$mc\download\" -Force }

$oggetti = Get-Content "$here\icone\oggetti.json" -Raw -Encoding UTF8 | ConvertFrom-Json
$foto = Get-Content "$here\galleria.json" -Raw -Encoding UTF8 | ConvertFrom-Json
function E($s) { return [System.Net.WebUtility]::HtmlEncode([string]$s) }

$CAFFE = '/dona/'
$GITHUB = 'https://github.com/finello76/minecraft-addon'
$README = "$GITHUB#readme"
function Doc($cartella) { return "$GITHUB/blob/master/$cartella/README.md" }
# istruzioni di ogni sezione: [testo, link] ai README su GitHub (le ancore sono i titoli del README principale)
$istruzioni = @{
  redstone    = @(@('Super pistoni', "$GITHUB#super-pistoni"), @('Ascensore a piani', "$GITHUB#ascensore-a-piani"))
  mezzi       = @(@('Automobili', "$GITHUB#automobili"), @('Navi e galeoni', "$GITHUB#navi-e-galeoni"))
  gadget      = @(@('Gadget dello zainetto', "$GITHUB#i-gadget-dello-zainetto"), @('Cubo Casa', "$GITHUB#cubo-casa-per-costruire-le-citt%C3%A0"), @('Cubo Castello', "$GITHUB#cubo-castello"), @('Cubo del Tempo', (Doc 'cubo-del-tempo')))
  amici       = @(@('Gattodoro', "$GITHUB#gattodoro-il-gatto-amico"), @('Coniglio Magichino', "$GITHUB#coniglio-magichino"), @('Scimmietta', "$GITHUB#la-scimmietta-amica-dei-marinai"))
  abitanti    = @(@('Persone e bambini', "$GITHUB#persone-e-bambini"), @('Babbo Natale', "$GITHUB#babbo-natale-gli-elfi-le-renne-e-la-slitta"))
  costruzioni = @(@('Asfalto e cartelli', (Doc 'asfalto')), @('Nuvole e colonne', (Doc 'nuvole')), @('Lastre verticali', (Doc 'lastre-verticali')))
  casa        = @(@('Arredamento', (Doc 'arredamento')), @('Persiane', (Doc 'persiane')))
}
$svgLibro = '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/></svg>'
$svgCodice = '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m16 18 6-6-6-6"/><path d="m8 6-6 6 6 6"/></svg>'
$sezioni = @(
  @{ id='redstone'; nome='Redstone'; zip='pixepoly-minecraft-redstone.zip'; desc='Pistoni che spingono da più lati, super colla che muove 64 blocchi e un ascensore vero con i piani.' },
  @{ id='mezzi'; nome='Mezzi'; zip='pixepoly-minecraft-mezzi.zip'; desc='Costruisci l’’auto o il galeone blocco per blocco, poi sali al volante o al timone e parti.' },
  @{ id='gadget'; nome='Gadget'; zip='pixepoly-minecraft-gadget.zip'; desc='Lo zainetto di Gattodoro, i cubi che costruiscono case e castelli, e il tempo che cambia con un clic.' },
  @{ id='amici'; nome='Amici'; zip='pixepoly-minecraft-amici.zip'; desc='Gattodoro, il Coniglio Magichino e la Scimmietta: ti seguono, parlano e si colorano.' },
  @{ id='abitanti'; nome='Abitanti'; zip='pixepoly-minecraft-abitanti.zip'; desc='Persone e bambini tutti diversi. E a Natale arrivano Babbo Natale, gli elfi, le renne e la slitta.' },
  @{ id='costruzioni'; nome='Costruzioni'; zip='pixepoly-minecraft-costruzioni.zip'; desc='Strade con le righe, cartelli e lampioni, nuvole sospese, colonne greche e 101 lastre in piedi.' },
  @{ id='casa'; nome='Casa'; zip='pixepoly-minecraft-casa.zip'; desc='Mobili che funzionano, luci con l’’interruttore, lavatrice e vestiti, giocattoli, regali e persiane.' }
)
function Peso($zip) {
  $p = Join-Path "$here\download" $zip
  if (Test-Path $p) { return ('{0:N1} MB' -f ((Get-Item $p).Length / 1MB)).Replace('.', ',') } else { return '' }
}
$totale = 0; foreach ($s in $sezioni) { foreach ($g in $oggetti.($s.id)) { $totale += @($g.o).Count } }
$nFoto = @($foto).Count

$svgGiu = '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 3v12"/><path d="m7 10 5 5 5-5"/><path d="M5 21h14"/></svg>'
$svgCaffe = '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M17 8h1a4 4 0 0 1 0 8h-1"/><path d="M3 8h14v9a4 4 0 0 1-4 4H7a4 4 0 0 1-4-4Z"/><path d="M7 2v2M11 2v2M15 2v2"/></svg>'

# --- stile comune ---------------------------------------------------------------------------
$css = @'
*{box-sizing:border-box}
html{scroll-behavior:smooth;scroll-padding-top:80px}
body{margin:0;background:#101216;color:#E9ECF1;font:16px/1.5 Inter,system-ui,-apple-system,"Segoe UI",Roboto,Helvetica,Arial,sans-serif}
a{color:#8BE06A}a:hover{color:#B5F09C}
h1,h2,h3{line-height:1.1;margin:0}
.wrap{max-width:1240px;margin:0 auto;padding-left:24px;padding-right:24px}
.pixel{font-family:"Press Start 2P",ui-monospace,Consolas,monospace;letter-spacing:.02em;text-transform:uppercase;line-height:1.4}
.doc{display:inline-flex;align-items:center;gap:6px;min-height:44px;color:#8BE06A;font-weight:600;font-size:15px}
.btn{display:inline-flex;align-items:center;gap:8px;min-height:44px;padding:0 18px;font-weight:600;text-decoration:none;border:0;cursor:pointer;transition:transform .08s}
.btn:hover{transform:translate(-2px,-2px)}
.verde{background:#6FD34B;color:#0E1A09;box-shadow:4px 4px 0 #000}.verde:hover{color:#0E1A09}
.giallo{background:#FFC24B;color:#1A1206;box-shadow:4px 4px 0 #000}.giallo:hover{color:#1A1206}
.bordo{color:#E9ECF1;border:2px solid #3A404C}.bordo:hover{color:#fff}
header.top{position:sticky;top:0;z-index:10;background:rgba(16,18,22,.95);border-bottom:1px solid #23272F}
header.top .wrap{display:flex;flex-wrap:wrap;gap:12px;align-items:center;justify-content:space-between;padding-top:10px;padding-bottom:10px}
.logo{display:flex;align-items:center;gap:10px;text-decoration:none;color:#E9ECF1;font-weight:700;font-size:20px}.logo:hover{color:#fff}
.logo i{display:grid;grid-template-columns:repeat(3,7px);gap:2px}.logo i b{height:7px;background:#8B5A2B}.logo i b:nth-child(-n+3){background:#6FD34B}
.logo span{color:#8A93A3}
nav.menu{display:flex;flex-wrap:wrap;gap:4px 20px;align-items:center;font-size:15px}
nav.menu a:not(.btn){color:#C4CAD4;text-decoration:none;padding:10px 0}nav.menu a:not(.btn):hover{color:#fff}
.scatola{background:#15181E;border:2px solid #000;box-shadow:6px 6px 0 #000}
.ico{flex:none;width:48px;height:48px;background:url(IMG/icone.png) no-repeat;background-size:768px 768px;image-rendering:pixelated}
footer{border-top:1px solid #23272F;margin-top:24px}
footer .wrap{display:flex;flex-wrap:wrap;gap:12px 32px;justify-content:space-between;padding-top:24px;padding-bottom:24px;font-size:14px;color:#8A93A3}
.foto{display:grid;grid-template-columns:repeat(auto-fill,minmax(250px,1fr));gap:12px;list-style:none;margin:0;padding:0}
.foto a{display:block;background:#1A1D24;border:2px solid #000;box-shadow:4px 4px 0 #000;text-decoration:none;transition:transform .1s}
.foto a:hover{transform:translateY(-3px)}
.foto img{display:block;width:100%;height:auto;aspect-ratio:16/10;object-fit:cover;border-bottom:2px solid #000;background:#1A1D24}
.foto span{display:block;padding:8px 12px 10px;font-size:14px;color:#E2E6EC}
.foto small{display:block;font-size:12px;font-weight:600;letter-spacing:.05em;text-transform:uppercase;color:#8BE06A}
dialog.visore{border:0;padding:0;background:transparent;max-width:min(1280px,96vw);width:100%}
dialog.visore::backdrop{background:rgba(5,6,8,.92)}
.visore figure{margin:0;background:#101216;border:3px solid #000}
.visore img{display:block;width:100%;height:auto;max-height:80vh;object-fit:contain;background:#000}
.visore figcaption{display:flex;flex-wrap:wrap;gap:8px 16px;align-items:center;justify-content:space-between;padding:10px 14px;color:#E9ECF1}
.visore .tasti{display:flex;gap:8px}
.visore button{min-width:44px;min-height:44px;background:#1A1D24;color:#E9ECF1;border:2px solid #3A404C;font-size:20px;cursor:pointer}
.visore button:hover{border-color:#6FD34B}
@media (max-width:620px){.wrap{padding-left:16px;padding-right:16px}}
'@

function Testa($titolo, $descr, $url, $img, $prefissoImg, $extraHead) {
  $c = $css.Replace('IMG/', $prefissoImg)
  return @"
<!doctype html>
<html lang="it">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>$(E $titolo)</title>
<meta name="description" content="$(E $descr)">
<meta name="theme-color" content="#101216">
<meta name="robots" content="index, follow, max-image-preview:large">
<link rel="canonical" href="$url">
<meta property="og:type" content="website">
<meta property="og:site_name" content="PIXEPOLY">
<meta property="og:title" content="$(E $titolo)">
<meta property="og:description" content="$(E $descr)">
<meta property="og:url" content="$url">
<meta property="og:image" content="$img">
<meta property="og:image:width" content="1200">
<meta property="og:image:height" content="630">
<meta property="og:locale" content="it_IT">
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
var q='/hit?p='+encodeURIComponent(p)+'&r='+encodeURIComponent(r)+'&l='+((n.language||'').slice(0,2).toLowerCase())+'&d='+(matchMedia('(pointer:coarse)').matches?'touch':'desk');
if(!(n.sendBeacon&&n.sendBeacon(q)))fetch(q,{method:'POST',keepalive:true,credentials:'omit'});
}catch(e){}})();
</script>
<style>
$c
</style>
</head>
"@
}

function Menu($base) {
  return @"
<header class="top"><div class="wrap">
<a class="logo" href="$base"><i aria-hidden="true"><b></b><b></b><b></b><b></b><b></b><b></b><b></b><b></b><b></b></i>pixepoly<span>/minecraft</span></a>
<nav class="menu" aria-label="Pagina">
<a href="$($base)#oggetti">Oggetti</a>
<a href="$($base)galleria/">Galleria</a>
<a href="$($base)#installa">Installazione</a>
<a href="$($base)#istruzioni">Istruzioni</a>
<a href="$($base)#domande">Domande</a>
<a href="$GITHUB">GitHub</a>
<a class="btn giallo" href="$CAFFE">$svgCaffe Offrimi un caffè</a>
</nav>
</div></header>
"@
}
$piede = @"
<footer><div class="wrap">
<span>© Pixepoly · NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.</span>
<span><a href="$GITHUB">Codice su GitHub</a></span>
</div></footer>
"@

function Visore() {
  return @'
<dialog class="visore" id="visore" aria-label="Foto a schermo intero">
<figure><img id="v-img" src="" alt=""><figcaption><span id="v-did"></span><span class="tasti"><button type="button" id="v-prec" aria-label="Foto precedente">&#8249;</button><button type="button" id="v-succ" aria-label="Foto successiva">&#8250;</button><button type="button" id="v-chiudi" aria-label="Chiudi">&#215;</button></span></figcaption></figure>
</dialog>
<script>
(function(){
var d=document.getElementById('visore');if(!d||!d.showModal)return;
var l=[].slice.call(document.querySelectorAll('.foto a')),k=0,img=document.getElementById('v-img'),did=document.getElementById('v-did');
function vai(i){k=(i+l.length)%l.length;var a=l[k];img.src=a.href;img.alt=a.querySelector('img').alt;did.textContent=a.getAttribute('data-did');}
l.forEach(function(a,i){a.addEventListener('click',function(e){e.preventDefault();vai(i);d.showModal();});});
document.getElementById('v-prec').onclick=function(){vai(k-1)};
document.getElementById('v-succ').onclick=function(){vai(k+1)};
document.getElementById('v-chiudi').onclick=function(){d.close()};
d.addEventListener('click',function(e){if(e.target===d)d.close();});
d.addEventListener('keydown',function(e){if(e.key==='ArrowLeft')vai(k-1);if(e.key==='ArrowRight')vai(k+1);});
})();
</script>
'@
}

function Foto($f, $prefisso) {
  return "<li><a href=""$($prefisso)$($f.file).jpg"" data-did=""$(E ($f.lab + ': ' + $f.did))""><img src=""$($prefisso)$($f.file)-m.jpg"" alt=""$(E ($f.lab + ': ' + $f.did))"" width=""480"" height=""300"" loading=""lazy"" decoding=""async""><span><small>$(E $f.lab)</small>$(E $f.did)</span></a></li>"
}

# --- pagina principale -----------------------------------------------------------------------
$ld = [ordered]@{
  '@context' = 'https://schema.org'; '@type' = 'CollectionPage'; name = 'Mod per Minecraft gratis'; url = 'https://pixepoly.com/minecraft/'; inLanguage = 'it'
  isPartOf = [ordered]@{ '@type' = 'WebSite'; name = 'PIXEPOLY'; url = 'https://pixepoly.com/' }
  primaryImageOfPage = 'https://pixepoly.com/img/og/minecraft.png'
  mainEntity = [ordered]@{ '@type' = 'ItemList'; itemListElement = @() }
}
$pos = 1
foreach ($s in $sezioni) {
  $ld.mainEntity.itemListElement += [ordered]@{ '@type' = 'ListItem'; position = $pos; item = [ordered]@{ '@type' = 'SoftwareApplication'; name = "Pixepoly $($s.nome) per Minecraft"; description = $s.desc; applicationCategory = 'GameApplication'; operatingSystem = 'Windows, macOS, Linux'; downloadUrl = "https://pixepoly.com/minecraft/download/$($s.zip)"; offers = [ordered]@{ '@type' = 'Offer'; price = '0'; priceCurrency = 'EUR' } } }
  $pos++
}
$ldJson = ($ld | ConvertTo-Json -Depth 8 -Compress).Replace('</', '<\/')

$h = New-Object System.Text.StringBuilder
[void]$h.Append((Testa 'Mod per Minecraft gratis: Gattodoro, case e navi – PIXEPOLY' "Mod Fabric gratuiti per Minecraft Java 26.3: $totale oggetti nuovi. Gattodoro, case e castelli da un cubo, navi, auto, ascensori, mobili, Babbo Natale." 'https://pixepoly.com/minecraft/' 'https://pixepoly.com/img/og/minecraft.png' 'img/' "<script type=""application/ld+json"">$ldJson</script>"))
[void]$h.Append("<body>`n")
[void]$h.Append((Menu './'))
[void]$h.Append(@"
<section class="wrap" style="padding-top:32px;padding-bottom:8px;display:flex;flex-wrap:wrap;gap:24px 40px;align-items:stretch">
<div style="flex:999 1 560px;min-width:0;display:flex;flex-direction:column;gap:14px;justify-content:center">
<h1 style="font-size:clamp(32px,4.4vw,52px);letter-spacing:-.02em">Mod Minecraft gratis: $totale oggetti nuovi</h1>
<p style="margin:0;font-size:17px;color:#B4BBC7">Per <b style="color:#E9ECF1">Minecraft Java 26.3 con Fabric</b>, su computer. Non funzionano su Bedrock, console o telefono. Scegli una sezione o scarica tutto.</p>
<div style="display:flex;flex-wrap:wrap;gap:10px;align-items:center">
<a class="btn verde" style="min-height:52px;padding:0 24px;font-size:17px" href="download/pixepoly-minecraft-tutto.zip" download>$svgGiu Scarica tutto · $(Peso 'pixepoly-minecraft-tutto.zip')</a>
<a class="btn bordo" style="min-height:52px" href="$README">$svgCodice Istruzioni e codice su GitHub</a>
</div>
<div style="display:flex;flex-wrap:wrap;gap:8px;align-items:center">

"@)
foreach ($s in $sezioni) {
  $n = 0; foreach ($g in $oggetti.($s.id)) { $n += @($g.o).Count }
  $s.n = $n
  [void]$h.Append("<a href=""#$($s.id)"" style=""display:inline-flex;align-items:center;gap:6px;min-height:40px;padding:0 12px;background:#1A1D24;border:1px solid #2C313C;color:#E9ECF1;text-decoration:none;font-size:14px;font-weight:600"">$($s.nome) <span style=""color:#8A93A3;font-weight:500"">$n</span></a>`n")
}
[void]$h.Append(@"
</div>
</div>
<a href="#redstone" style="flex:1 1 300px;min-width:0;max-width:420px;position:relative;display:block;min-height:200px;border:3px solid #000;box-shadow:6px 6px 0 #6FD34B;text-decoration:none">
<img src="img/galleria/ascensore_h_secondo_piano.jpg" alt="La cabina dell’ascensore arrivata al secondo piano" style="position:absolute;inset:0;width:100%;height:100%;object-fit:cover;display:block">
<span style="position:absolute;left:0;right:0;bottom:0;padding:10px 14px;background:rgba(16,18,22,.88);display:flex;flex-direction:column"><span class="pixel" style="font-size:12px;color:#8BE06A">In evidenza</span><span style="font-weight:700;font-size:20px;color:#fff">Ascensore a piani</span></span>
</a>
</section>

<main id="oggetti" class="wrap" style="padding-top:24px;padding-bottom:16px;display:flex;flex-direction:column;gap:28px">

"@)
foreach ($s in $sezioni) {
  [void]$h.Append(@"
<section id="$($s.id)" class="scatola">
<div style="padding:16px 20px;border-bottom:2px solid #000;display:flex;flex-wrap:wrap;gap:12px 24px;align-items:center;justify-content:space-between">
<div style="display:flex;flex-direction:column;gap:2px;min-width:0;flex:1 1 380px">
<div style="display:flex;align-items:baseline;gap:12px;flex-wrap:wrap"><h2 style="font-size:28px">$($s.nome)</h2><span class="pixel" style="font-size:13px;color:#8BE06A">$($s.n) oggetti</span></div>
<p style="margin:0;font-size:15px;color:#B4BBC7">$(E $s.desc)</p>
</div>
<div style="display:flex;flex-wrap:wrap;gap:8px 18px;align-items:center">
<a class="doc" href="$($istruzioni[$s.id][0][1])">$svgLibro Istruzioni</a>
<a class="btn verde" href="download/$($s.zip)" download>$svgGiu Scarica $($s.nome) · $(Peso $s.zip)</a>
</div>
</div>
<div style="padding:14px 20px 20px;display:flex;flex-direction:column;gap:14px">

"@)
  foreach ($g in $oggetti.($s.id)) {
    [void]$h.Append("<div style=""display:flex;flex-direction:column;gap:8px""><h3 style=""font-size:14px;font-weight:600;color:#8A93A3;text-transform:uppercase;letter-spacing:.05em"">$(E $g.nome)</h3>`n")
    if ($g.soloIcone) {
      [void]$h.Append("<ul style=""list-style:none;margin:0;padding:0;display:flex;flex-wrap:wrap;gap:4px"">")
      foreach ($o in $g.o) { [void]$h.Append("<li title=""$(E $o.nome)"" style=""width:52px;height:52px;display:grid;place-items:center;background:#1A1D24;border:1px solid #000""><span class=""ico"" role=""img"" aria-label=""$(E $o.nome)"" style=""background-position:-$(($o.i % 16) * 48)px -$([math]::Floor($o.i / 16) * 48)px""></span></li>") }
    } else {
      [void]$h.Append("<ul style=""list-style:none;margin:0;padding:0;display:grid;grid-template-columns:repeat(auto-fill,minmax(168px,1fr));gap:6px"">")
      foreach ($o in $g.o) { [void]$h.Append("<li style=""display:flex;align-items:center;gap:8px;padding:4px 10px 4px 4px;background:#1A1D24;border:1px solid #000;min-height:56px""><span class=""ico"" aria-hidden=""true"" style=""background-position:-$(($o.i % 16) * 48)px -$([math]::Floor($o.i / 16) * 48)px""></span><span style=""font-size:14px;line-height:1.25;color:#E2E6EC"">$(E $o.nome)</span></li>") }
    }
    [void]$h.Append("</ul></div>`n")
  }
  [void]$h.Append("</div>`n</section>`n`n")
}
[void]$h.Append("</main>`n`n")

# galleria: una foto per sezione più alcune scelte
$scelte = @('ascensore_h_secondo_piano','ascensore_g_in_salita','ascensore_j_in_discesa_da_dentro','ascensore_d_cabina_completa','nave_a_galeone','auto_c_sportelli_aperti','cubocasa_e_dentro_villetta','cubocastello_b_carcassonne','rotellino_b_primo_piano','coniglio_f_cappello','natale_c_renne','natale_b_babbo_ed_elfo','asfalto_d_cartelli','nuvole_d_tempio','arredamento_q_lavatrice_da_vicino','persiane_d_vicino_aperte')
[void]$h.Append(@"
<section id="galleria" class="wrap" style="padding-top:48px;padding-bottom:16px">
<div style="display:flex;flex-wrap:wrap;gap:12px 24px;align-items:end;justify-content:space-between;margin-bottom:20px">
<div><h2 style="font-size:36px">Galleria</h2><p style="margin:4px 0 0;color:#B4BBC7;font-size:15px">Foto vere dal gioco, scattate con i mod installati.</p></div>
<a class="btn bordo" href="galleria/">Vedi tutte le $nFoto foto</a>
</div>
<ul class="foto">

"@)
foreach ($n in $scelte) { $f = $foto | Where-Object { $_.file -eq $n } | Select-Object -First 1; if ($f) { [void]$h.Append((Foto $f 'img/galleria/') + "`n") } }
[void]$h.Append("</ul>`n</section>`n`n")

[void]$h.Append(@"
<section id="installa" class="wrap" style="padding-top:48px;padding-bottom:16px">
<h2 style="font-size:36px;margin-bottom:20px">Installazione in 3 passi</h2>
<ol style="list-style:none;margin:0;padding:0;display:grid;grid-template-columns:repeat(auto-fit,minmax(280px,1fr));gap:16px">
<li class="scatola" style="padding:22px;background:#1A1D24"><div class="pixel" style="font-size:30px;color:#6FD34B">1</div><b style="font-size:18px">Installa Fabric</b><p style="margin:6px 0 0;color:#B4BBC7;font-size:15px">Nello zip c’è fabric-installer: aprilo con un doppio clic, scegli Minecraft 26.3 e premi Installa.</p></li>
<li class="scatola" style="padding:22px;background:#1A1D24"><div class="pixel" style="font-size:30px;color:#6FD34B">2</div><b style="font-size:18px">Copia la cartella mods</b><p style="margin:6px 0 0;color:#B4BBC7;font-size:15px">Premi Win+R, scrivi %APPDATA%\.minecraft e incolla lì dentro la cartella mods dello zip.</p></li>
<li class="scatola" style="padding:22px;background:#1A1D24"><div class="pixel" style="font-size:30px;color:#6FD34B">3</div><b style="font-size:18px">Gioca</b><p style="margin:6px 0 0;color:#B4BBC7;font-size:15px">Nel launcher scegli il profilo fabric-loader-26.3. Trovi tutto nelle nuove schede dell’inventario creativo.</p></li>
</ol>
</section>

<section id="istruzioni" class="wrap" style="padding-top:48px;padding-bottom:16px">
<div style="display:flex;flex-wrap:wrap;gap:12px 24px;align-items:end;justify-content:space-between;margin-bottom:20px">
<div style="flex:1 1 420px;min-width:0"><h2 style="font-size:36px">Istruzioni</h2><p style="margin:6px 0 0;color:#B4BBC7;font-size:15px">Come si usa ogni oggetto, le ricette e i trucchi: è tutto scritto nei README su GitHub, insieme al codice dei mod.</p></div>
<div style="display:flex;flex-wrap:wrap;gap:10px">
<a class="btn verde" href="$README">$svgLibro Leggi le istruzioni</a>
<a class="btn bordo" href="$GITHUB">$svgCodice Codice su GitHub</a>
</div>
</div>
<div style="display:grid;grid-template-columns:repeat(auto-fill,minmax(260px,1fr));gap:12px">

"@)
foreach ($s in $sezioni) {
  [void]$h.Append("<div class=""scatola"" style=""padding:16px 18px;background:#1A1D24""><h3 style=""font-size:18px;margin-bottom:6px"">$($s.nome)</h3><ul style=""list-style:none;margin:0;padding:0"">")
  foreach ($l in $istruzioni[$s.id]) { [void]$h.Append("<li><a class=""doc"" style=""min-height:36px"" href=""$($l[1])"">$(E $l[0]) &#8250;</a></li>") }
  [void]$h.Append("</ul></div>`n")
}
[void]$h.Append("<div class=""scatola"" style=""padding:16px 18px;background:#1A1D24""><h3 style=""font-size:18px;margin-bottom:6px"">Installazione</h3><ul style=""list-style:none;margin:0;padding:0""><li><a class=""doc"" style=""min-height:36px"" href=""$GITHUB#installazione"">Installare Fabric e i mod &#8250;</a></li><li><a class=""doc"" style=""min-height:36px"" href=""$GITHUB#gli-altri-mod-di-questo-repository"">Le schede dell’inventario &#8250;</a></li></ul></div>`n")
[void]$h.Append(@"
</div>
</section>

<section id="domande" class="wrap" style="padding-top:48px;padding-bottom:16px;display:flex;flex-wrap:wrap;gap:24px">
<h2 style="flex:1 1 260px;font-size:36px">Domande frequenti</h2>
<div style="flex:999 1 560px;min-width:0;display:flex;flex-direction:column;gap:8px">

"@)
$faq = @(
  @('Funziona su Bedrock, console o telefono?', 'No. Sono mod per Minecraft Java Edition 26.3 su computer (Windows, Mac o Linux), con Fabric.'),
  @('Costano qualcosa?', 'No, sono gratis e il codice è aperto su GitHub. Se ti piacciono puoi offrirmi un caffè, ma non è obbligatorio.'),
  @('Posso installare solo alcune sezioni?', 'Sì. Scarica solo i pacchetti che ti interessano: i file con lo stesso nome sono identici e si possono sovrascrivere.'),
  @('Funzionano in multiplayer?', 'Sì, ma i mod vanno installati sia sul server sia su ogni computer che si collega. Il Cappello a elica sul server richiede allow-flight=true.'),
  @('I mondi salvati si rovinano?', 'Se togli un mod, i suoi blocchi spariscono da quel mondo ma il resto rimane. Prima di provare qualcosa di nuovo, fai sempre una copia del mondo.')
)
foreach ($q in $faq) { [void]$h.Append("<details style=""background:#1A1D24;border:2px solid #000""><summary style=""padding:14px 18px;font-weight:600;cursor:pointer;min-height:44px"">$(E $q[0])</summary><p style=""margin:0;padding:0 18px 16px;color:#B4BBC7"">$(E $q[1])</p></details>`n") }
[void]$h.Append(@"
</div>
</section>

<section class="wrap" style="padding-top:48px;padding-bottom:48px">
<div style="background:#FFC24B;color:#1A1206;border:3px solid #000;box-shadow:8px 8px 0 #000;padding:32px 36px;display:flex;flex-wrap:wrap;gap:20px 32px;align-items:center;justify-content:space-between">
<div style="flex:1 1 420px;min-width:0"><h2 style="font-size:38px">Ti piacciono? Offrimi un caffè</h2><p style="margin:8px 0 0;font-size:17px">I mod restano gratis. Un caffè mi aiuta a trovare il tempo per il prossimo gadget di Gattodoro.</p></div>
<a class="btn" style="min-height:56px;padding:0 28px;background:#1A1206;color:#FFC24B;font-size:18px;box-shadow:5px 5px 0 #6B4A0E" href="$CAFFE">$svgCaffe Supportami su Ko-fi</a>
</div>
</section>

"@)
[void]$h.Append($piede)
[void]$h.Append((Visore))
[void]$h.Append("</body>`n</html>`n")
[IO.File]::WriteAllText("$mc\index.html", $h.ToString(), (New-Object Text.UTF8Encoding $false))

# --- pagina galleria -------------------------------------------------------------------------
$g2 = New-Object System.Text.StringBuilder
[void]$g2.Append((Testa "Galleria: $nFoto foto dei mod Minecraft – PIXEPOLY" "Le foto dei mod gratuiti per Minecraft Java: ascensore, navi, auto, Cubo Casa e Cubo Castello, Gattodoro, Babbo Natale, strade, nuvole e mobili." 'https://pixepoly.com/minecraft/galleria/' 'https://pixepoly.com/img/og/minecraft.png' '../img/' ''))
[void]$g2.Append("<body>`n")
[void]$g2.Append((Menu '../'))
[void]$g2.Append(@"
<main class="wrap" style="padding-top:32px;padding-bottom:24px;display:flex;flex-direction:column;gap:36px">
<div style="display:flex;flex-wrap:wrap;gap:12px 24px;align-items:end;justify-content:space-between">
<div><h1 style="font-size:clamp(32px,4.4vw,48px)">Galleria: $nFoto foto</h1><p style="margin:8px 0 0;color:#B4BBC7">Clicca una foto per vederla grande. Con le frecce passi alla successiva.</p></div>
<a class="btn verde" href="../download/pixepoly-minecraft-tutto.zip" download>$svgGiu Scarica tutti i mod · $(Peso 'pixepoly-minecraft-tutto.zip')</a>
</div>

"@)
foreach ($s in $sezioni) {
  $lista = @($foto | Where-Object { $_.sez -eq $s.id })
  if (-not $lista.Count) { continue }
  [void]$g2.Append(@"
<section id="$($s.id)">
<div style="display:flex;flex-wrap:wrap;gap:8px 20px;align-items:baseline;justify-content:space-between;margin-bottom:14px">
<h2 style="font-size:28px">$($s.nome) <span class="pixel" style="font-size:13px;color:#8BE06A;vertical-align:middle">$($lista.Count) foto</span></h2>
<a href="../download/$($s.zip)" download style="font-size:15px">Scarica $($s.nome) · $(Peso $s.zip)</a>
</div>
<ul class="foto">

"@)
  foreach ($f in $lista) { [void]$g2.Append((Foto $f '../img/galleria/') + "`n") }
  [void]$g2.Append("</ul>`n</section>`n`n")
}
[void]$g2.Append(@"
<div style="background:#FFC24B;color:#1A1206;border:3px solid #000;box-shadow:8px 8px 0 #000;padding:24px 28px;display:flex;flex-wrap:wrap;gap:16px 24px;align-items:center;justify-content:space-between">
<b style="font-size:22px">Ti piacciono? Offrimi un caffè</b>
<a class="btn" style="background:#1A1206;color:#FFC24B;box-shadow:4px 4px 0 #6B4A0E" href="$CAFFE">$svgCaffe Supportami su Ko-fi</a>
</div>
</main>

"@)
[void]$g2.Append($piede)
[void]$g2.Append((Visore))
[void]$g2.Append("</body>`n</html>`n")
[IO.File]::WriteAllText("$mc\galleria\index.html", $g2.ToString(), (New-Object Text.UTF8Encoding $false))

$peso = (Get-ChildItem $sito -Recurse -File | Measure-Object Length -Sum).Sum
"Pagine create: minecraft/index.html ($totale oggetti), minecraft/galleria/index.html ($nFoto foto)"
"Cartella sito: $([math]::Round($peso/1MB,1)) MB"
