# SEO per pixepoly.com/minecraft

Tutto quello che serve per far trovare la pagina dei mod su Google e Bing, nello stesso stile delle altre
pagine di pixepoly.com (stessi tag che usa già la home).

La pagina **non va nel menu** del sito, ma **deve essere indicizzata**: quindi niente `noindex`, e va nella sitemap.

> **Le pagine sono già pronte** con tutti questi tag dentro: `build-sito.ps1` crea `sito/minecraft/index.html`
> e `sito/minecraft/galleria/index.html`. Prima si lanciano `make-zip.ps1` e `make-galleria.ps1`, poi
> `build-sito.ps1`, e il contenuto di `sito/` va copiato nella radice di pixepoly.com.
> Per provarle in locale: `node anteprima-server.js` e apri <http://localhost:8137/minecraft/>.
> Le sezioni qui sotto restano come riferimento.

---

## 1. Il `<head>` della pagina

Da mettere in `sito/minecraft/index.html` (o dove il generatore crea le pagine).

```html
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Mod per Minecraft gratis: Gattodoro, case e navi – PIXEPOLY</title>
<meta name="description" content="Mod Fabric gratuiti per Minecraft Java 26.3: Gattodoro il gatto amico, case e castelli che nascono da un cubo, navi, auto, ascensori e super pistoni.">
<meta name="theme-color" content="#121418">
<meta name="robots" content="index, follow, max-image-preview:large">
<link rel="canonical" href="https://pixepoly.com/minecraft/">

<meta property="og:type" content="website">
<meta property="og:site_name" content="PIXEPOLY">
<meta property="og:title" content="Mod per Minecraft gratis: Gattodoro, case e navi">
<meta property="og:description" content="Gattodoro, il Coniglio Magichino, case e castelli da un cubo, navi, auto e ascensori. Mod Fabric gratuiti per Minecraft Java.">
<meta property="og:url" content="https://pixepoly.com/minecraft/">
<meta property="og:image" content="https://pixepoly.com/img/og/minecraft.png">
<meta property="og:image:width" content="1200">
<meta property="og:image:height" content="630">
<meta property="og:image:alt" content="Gattodoro e due amici gatti in Minecraft">
<meta property="og:locale" content="it_IT">
<meta name="twitter:card" content="summary_large_image">
```

- L'immagine social è pronta: [minecraft-og.png](minecraft-og.png) (1200×630) → caricala in `/img/og/minecraft.png`.
- Usa sempre l'indirizzo **con la barra finale** (`/minecraft/`), come `/retro/` e `/edu/`. Se qualcuno apre
  `/minecraft` senza barra, il server deve fare un redirect 301 a `/minecraft/`.
- Non mettere i tag `hreflang`: per ora la pagina esiste solo in italiano. Se un giorno fai `/en/minecraft/`,
  aggiungili come nelle altre pagine.

### Attenzione allo script della lingua

Nella home c'è lo script che manda chi non ha il browser in italiano su `/en/...`. Su questa pagina **non deve
redirigere** (non esiste `/en/minecraft/`): o non lo includi, o lo escludi per `/minecraft/`.
Lo script delle statistiche (`/hit`) invece può restare.

## 2. Dati strutturati (JSON-LD)

Da mettere nel `<head>`, subito dopo i meta. Descrivono la pagina come raccolta di mod gratuiti.
Non contengono voti o recensioni: Google le vieta se non sono vere, e i mod non ne hanno.

```html
<script type="application/ld+json">
{
  "@context": "https://schema.org",
  "@type": "CollectionPage",
  "name": "Mod per Minecraft gratis",
  "url": "https://pixepoly.com/minecraft/",
  "inLanguage": "it",
  "isPartOf": { "@type": "WebSite", "name": "PIXEPOLY", "url": "https://pixepoly.com/" },
  "primaryImageOfPage": "https://pixepoly.com/img/og/minecraft.png",
  "mainEntity": {
    "@type": "ItemList",
    "itemListElement": [
      { "@type": "ListItem", "position": 1, "item": { "@type": "SoftwareApplication", "name": "Ascensore a piani e Super Pistoni", "description": "Ascensore con piani e pulsanti, pistoni a 3 lati, ad angolo, delicati e super colla.", "applicationCategory": "GameApplication", "operatingSystem": "Windows, macOS, Linux", "offers": { "@type": "Offer", "price": "0", "priceCurrency": "EUR" }, "downloadUrl": "https://github.com/finello76/minecraft-addon" } },
      { "@type": "ListItem", "position": 2, "item": { "@type": "SoftwareApplication", "name": "Navi, galeoni e automobili", "description": "Cubi galleggianti, vele e timone per costruire navi; ruote e volante per costruire auto.", "applicationCategory": "GameApplication", "operatingSystem": "Windows, macOS, Linux", "offers": { "@type": "Offer", "price": "0", "priceCurrency": "EUR" }, "downloadUrl": "https://github.com/finello76/minecraft-addon" } },
      { "@type": "ListItem", "position": 3, "item": { "@type": "SoftwareApplication", "name": "Cubo Casa e Cubo Castello", "description": "Lanci un cubo e nasce una casa arredata o un castello medievale vero.", "applicationCategory": "GameApplication", "operatingSystem": "Windows, macOS, Linux", "offers": { "@type": "Offer", "price": "0", "priceCurrency": "EUR" }, "downloadUrl": "https://github.com/finello76/minecraft-addon" } },
      { "@type": "ListItem", "position": 4, "item": { "@type": "SoftwareApplication", "name": "Gattodoro e Coniglio Magichino", "description": "Due amici che camminano in piedi, ti seguono, parlano e hanno gadget magici.", "applicationCategory": "GameApplication", "operatingSystem": "Windows, macOS, Linux", "offers": { "@type": "Offer", "price": "0", "priceCurrency": "EUR" }, "downloadUrl": "https://github.com/finello76/minecraft-addon" } },
      { "@type": "ListItem", "position": 5, "item": { "@type": "SoftwareApplication", "name": "Persone e bambini", "description": "Abitanti con facce alla Steve e Alex, ognuno diverso, con cui commerciare.", "applicationCategory": "GameApplication", "operatingSystem": "Windows, macOS, Linux", "offers": { "@type": "Offer", "price": "0", "priceCurrency": "EUR" }, "downloadUrl": "https://github.com/finello76/minecraft-addon" } }
    ]
  }
}
</script>
```

## 3. Sitemap e robots.txt

- **Sitemap**: aggiungi questa voce in `sitemap.xml` (la genera `sito/tools/en.js`, quindi va aggiunta lì):

  ```xml
  <url>
    <loc>https://pixepoly.com/minecraft/</loc>
  </url>
  <url>
    <loc>https://pixepoly.com/minecraft/galleria/</loc>
  </url>
  ```

- **robots.txt**: non serve cambiare niente, `/minecraft/` è già permessa.

## 4. Dentro la pagina

Il design li ha già quasi tutti; da controllare quando diventa HTML vero:

- **Un solo `<h1>`**: "Mod Minecraft fatti in casa, per giocare insieme". Le sezioni sono `<h2>`, i mod `<h3>`.
- **Testo alternativo** su ogni immagine (già scritto nel design, es. "Gattodoro, gatto rosso tigrato in piedi").
- **Immagini leggere**: converti le anteprime in WebP a 800 px di larghezza e metti `loading="lazy"` a tutte tranne
  quella in alto. Ora sono PNG da 100–550 KB: la pagina pesa troppo sul telefono.
- **Avviso Mojang**: le regole d'uso del marchio Minecraft chiedono questa frase esatta, in inglese, nel footer:
  `NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.`
- **Un link interno** aiuta Google a fidarsi di una pagina: anche se non va nel menu, puoi metterne uno piccolo
  in fondo a `/chi-sono/` ("Faccio anche mod per Minecraft"). Facoltativo.
- **Link dal README su GitHub** a `https://pixepoly.com/minecraft/`: è un link esterno vero, e porta visite.

---

## 5. Google (Search Console)

1. Vai su <https://search.google.com/search-console> e scegli la proprietà di **pixepoly.com**
   (se non c'è: *Aggiungi proprietà → Dominio → pixepoly.com* e verifica con il record TXT nel DNS di OVH).
2. **Sitemap** (menu a sinistra): se `sitemap.xml` c'è già, premi *Invia* di nuovo per fargli rileggere la nuova voce.
3. **Controllo URL** (barra in alto): incolla `https://pixepoly.com/minecraft/` →
   *Testa URL live* → se è tutto verde, **Richiedi indicizzazione**.
4. Controlla i dati strutturati con <https://search.google.com/test/rich-results> (incolla l'indirizzo della pagina):
   non deve dare errori.
5. Controlla l'anteprima per i social e la velocità su telefono con <https://pagespeed.web.dev/>.
6. Dopo 3–7 giorni cerca su Google `site:pixepoly.com/minecraft` per vedere se è entrata.
   In Search Console, *Rendimento* mostra con che parole la trovano.

## 6. Microsoft (Bing Webmaster Tools)

Bing serve anche per DuckDuckGo, Yahoo, Ecosia e le risposte di Copilot.

1. Vai su <https://www.bing.com/webmasters> e accedi con un account Microsoft.
2. Se pixepoly.com non c'è ancora: **Importa da Google Search Console** (un clic, si porta dietro sito e sitemap).
   Altrimenti *Aggiungi sito* e verifica con il record nel DNS.
3. **Sitemaps** → *Invia sitemap* → `https://pixepoly.com/sitemap.xml`.
4. **Invio URL** (URL Submission) → incolla `https://pixepoly.com/minecraft/` → *Invia*.
5. **IndexNow** (facoltativo, ma fa arrivare Bing in poche ore a ogni pubblicazione):
   - in Bing Webmaster Tools apri *IndexNow* e genera una chiave;
   - salva il file `<chiave>.txt` (che contiene solo la chiave) nella radice del sito;
   - dopo ogni pubblicazione apri, o fai chiamare da `pubblica_sito.bat`:
     `https://api.indexnow.org/indexnow?url=https://pixepoly.com/minecraft/&key=<chiave>`
6. *Strumento di controllo URL* → controlla che la pagina risulti indicizzabile.

## Parole chiave a cui punta la pagina

mod minecraft gratis · mod minecraft italiano · mod fabric minecraft · gatto amico minecraft ·
case minecraft automatiche · castelli medievali minecraft · navi minecraft mod · ascensore minecraft mod
