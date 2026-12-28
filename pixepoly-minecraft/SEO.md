# SEO per pixepoly.com/minecraft

Come la pagina dei mod si fa trovare su Google e Bing, e cosa fare dopo ogni pubblicazione.
La pagina **non è nel menu** del sito ma **deve essere indicizzata**: niente `noindex`, e sta nella sitemap.

## Le pagine

| Indirizzo | Lingua | Cosa |
|---|---|---|
| https://pixepoly.com/minecraft/ | italiano | pagina dei mod: 7 moduli, 292 oggetti, galleria scelta, installazione, istruzioni, domande |
| https://pixepoly.com/minecraft/galleria/ | italiano | tutte le 96 foto |
| https://pixepoly.com/en/minecraft/ | inglese | la stessa pagina in inglese |
| https://pixepoly.com/en/minecraft/galleria/ | inglese | la galleria in inglese |

Le genera `build-sito.ps1` (stile "Banco modulare": fondo grigio chiaro, pannelli bianchi, accento arancio,
logo PIXEPOLY che porta alla home). `copia-nel-sito.ps1` le copia in `C:\Progetti\Pixepoly\sito\www` e
aggiunge i 4 indirizzi alla sitemap; poi si pubblica il sito con `pubblica_sito.bat`.

## Cosa c'è già dentro ogni pagina (lo scrive `build-sito.ps1`)

- **`<title>` e `description`** diversi per ogni pagina e lingua, con le parole che la gente cerca
  ("mod Minecraft gratis", "Fabric", "Minecraft Java 26.3", Gattodoro, case, navi...).
- **`canonical`** sull'indirizzo con la barra finale (`/minecraft/`).
- **`hreflang`** it / en / x-default: Google mostra la versione giusta a chi cerca in italiano o in inglese.
- **Open Graph e Twitter**: titolo, descrizione e immagine `/img/og/minecraft.png` (1200×630) per WhatsApp,
  Facebook, Telegram, X.
- **`robots`**: `index, follow, max-image-preview:large` (anteprime grandi delle foto nei risultati).
- **Dati strutturati JSON-LD** (pagine principali): `CollectionPage` con le 7 sezioni come
  `SoftwareApplication` gratuite (prezzo 0, Windows/macOS/Linux, link allo zip). Niente voti o recensioni:
  Google le vieta se non sono vere.
- **Un solo `<h1>`** per pagina ("Mod per Minecraft Java con Fabric" / "Minecraft Java mods for Fabric"),
  sezioni in `<h2>`, gruppi in `<h3>`.
- **Testo alternativo** su tutte le foto, miniature JPG leggere con `loading="lazy"`, icone tutte in un'unica
  immagine.
- **Avviso Mojang** nel piede, con la frase esatta richiesta dalle regole del marchio Minecraft.
- **Link interni**: il logo PIXEPOLY e "Sito ufficiale: pixepoly.com" portano alla home, il pulsante EN/IT
  passa all'altra lingua.

`robots.txt` non va toccato: `/minecraft/` e `/en/minecraft/` sono già permessi.

## Dopo ogni pubblicazione

### 1. Controllo veloce (2 minuti)

1. Apri https://pixepoly.com/minecraft/ e https://pixepoly.com/en/minecraft/ sul PC e sul telefono.
2. Prova i dati strutturati: https://search.google.com/test/rich-results → incolla `https://pixepoly.com/minecraft/`.
   Non deve dare errori (gli avvisi "facoltativo" vanno bene).
3. Prova l'anteprima social incollando il link in una chat di WhatsApp o Telegram.

### 2. Google (Search Console)

1. Vai su https://search.google.com/search-console e scegli la proprietà **pixepoly.com**.
2. **Sitemap** (menu a sinistra): nel campo *Aggiungi una nuova sitemap* scrivi **solo `sitemap.xml`**
   (l'indirizzo completo è `https://pixepoly.com/sitemap.xml`) e premi *Invia*: Google rilegge i 4 indirizzi.
   Gli indirizzi delle pagine (`/minecraft/`, `/en/minecraft/`) **non vanno qui**, vanno nel *Controllo URL*
   (punto 3): se ne metti uno tra le sitemap, Search Console risponde "La Sitemap è in formato HTML".
   Se nell'elenco *Sitemap inviate* c'è una voce del genere, aprila, premi i tre puntini in alto a destra →
   *Rimuovi sitemap*.
3. **Controllo URL** (barra in alto): incolla `https://pixepoly.com/minecraft/` → *Testa URL live* → se è verde,
   **Richiedi indicizzazione**. Ripeti per `https://pixepoly.com/en/minecraft/`
   (le gallerie le trova da sole dai link, ma puoi chiederle anche loro).
4. Dopo 3–7 giorni cerca su Google `site:pixepoly.com/minecraft` e `site:pixepoly.com/en/minecraft`.
   In *Rendimento* vedi con quali parole la trovano; in *Pagine* controlla che risultino "Indicizzate".

### 3. Bing (e quindi DuckDuckGo, Yahoo, Ecosia, Copilot)

Il sito è già verificato su Bing Webmaster Tools (`BingSiteAuth.xml`) e ha la chiave IndexNow in `www/`.

1. Dopo la pubblicazione, da Git Bash:

   ```bash
   cd /c/Progetti/Pixepoly/sito
   MSYS_NO_PATHCONV=1 node tools/indexnow.js /minecraft/ /minecraft/galleria/ /en/minecraft/ /en/minecraft/galleria/
   ```

   Deve rispondere `IndexNow: 200` o `202`. Bing passa di solito in poche ore.
2. Su https://www.bing.com/webmasters → *Sitemaps* controlla che `https://pixepoly.com/sitemap.xml` sia "Riuscita";
   con *Controllo URL* verifica che `/minecraft/` sia indicizzabile.

### 4. Link che aiutano

- Nel README su GitHub metti in alto un link a `https://pixepoly.com/minecraft/` (porta visite vere e Google
  si fida di più della pagina).
- Facoltativo: un link piccolo da `/chi-sono/` ("Faccio anche mod per Minecraft").

## Parole chiave a cui punta la pagina

mod minecraft gratis · mod minecraft italiano · mod fabric minecraft · minecraft java mod 26.3 ·
gatto amico minecraft · case minecraft automatiche · castelli medievali minecraft · navi minecraft mod ·
ascensore minecraft mod · free minecraft mods fabric (EN)
