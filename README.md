# Super Pistoni — mod per Minecraft Java 26.3 (Fabric)

Cinque nuovi blocchi per i circuiti di redstone. Li trovi nell'inventario creativo, scheda **Redstone**, subito dopo il pistone appiccicoso.

| # | Blocco | Cosa fa | Ricetta |
|---|--------|---------|---------|
| 1 | **Pistone appiccicoso a 3 lati** | Spinge e tira da avanti, sinistra e destra insieme | `_P_` / `PRP` |
| 2 | **Pistone appiccicoso sinistra-destra** | Spinge e tira da sinistra e destra | `PRP` |
| 3 | **Pistone appiccicoso ad angolo** | Spinge e tira da avanti e sinistra | `_P` / `PR` |
| 4 | **Super colla** | Come lo slime ma si attacca a tutto (anche al miele); con la colla un pistone muove fino a **64** blocchi invece di 12 | slime + bottiglia di miele → 4 |
| 5 | **Pistone appiccicoso delicato** | Come quello normale, ma torce, redstone, ripetitori, leve, pulsanti, binari, fiori... non si rompono: quelli appoggiati sopra il pistone vengono sollevati dalla testa e riportati giù, quelli appoggiati ai blocchi spostati viaggiano con loro | pistone appiccicoso + piuma |

`P` = pistone appiccicoso, `R` = polvere di redstone, `_` = casella vuota.

### Ascensore a piani

| Blocco | Cosa fa | Ricetta |
|--------|---------|---------|
| **Cabina ascensore** | Il blocco su cui sali. Porta su e giù te, gli animali, la piattaforma incollata e gli oggetti appoggiati | `III` / `_P_` (I = lingotto di ferro) |
| **Piano ascensore** | Si mette a ogni piano; chiama la cabina con un pulsante, una leva, una piastra o un clic. Si illumina finché la cabina non arriva | mattoni di pietra + torcia di redstone → 2 |
| **Pulsante Su** (verde) | Manda la cabina al piano successivo sopra | pulsante di pietra + colorante lime |
| **Pulsante Giù** (rosso) | Manda la cabina al piano successivo sotto | pulsante di pietra + colorante rosso |

Come costruirlo:
1. Scava un vano verticale e metti la **Cabina** in fondo.
2. A ogni piano metti un blocco **Piano** nella parete del vano, **un blocco più in alto della cabina**
   quando è ferma lì (all'altezza delle tue gambe), e un pulsante normale sul lato della stanza per chiamarla.
3. Per i comandi dentro la cabina: affianca alla cabina dei blocchi di **super colla** (diventano la piattaforma)
   e appoggiaci sopra un **Pulsante Su** e un **Pulsante Giù**. Viaggiano con la cabina.

Regole utili:
- La piattaforma si fa solo con super colla, slime o miele: non si attacca alle pareti né al pavimento.
- Tutto quello che **appoggi sopra la piattaforma** (legno, vetro, anche colonne di più blocchi) viaggia con lei,
  in salita e in discesa. Sopra la cabina invece non si mette niente: è il posto dove si sta in piedi.
- Il carico non tocca mai il soffitto: se sopra una colonna non resterebbe almeno 1 blocco libero, la cabina si ferma.
- La cabina non rompe e non spinge mai i blocchi che trova: se il vano è ostruito si ferma (e la chiamata si spegne).
- Sopra la cabina servono 2 blocchi liberi; la cabina fa un blocco ogni 3 tick (circa 6 blocchi al secondo).
- Se chiami da più piani, la cabina li serve uno dopo l'altro.

## Come si usano

- **Pistoni multi-lato (1, 2, 3)**: quando li piazzi, il lato "avanti" guarda verso di te (come il pistone normale) e
  "sinistra"/"destra" sono la tua sinistra e la tua destra. Funzionano solo in orizzontale; per avere gli altri
  abbinamenti basta girarli. I lati che spingono hanno la faccia verde appiccicosa.
- Tutti i bracci escono e rientrano **insieme**: se anche un solo lato è bloccato (ossidiana, più di 12 blocchi...) il
  pistone non si muove.
- Sono tutti **appiccicosi**: quando si spengono tirano indietro il blocco attaccato, come il pistone appiccicoso.
  Con un impulso brevissimo (1 tick) lasciano il blocco spinto, come quelli normali.
- La **super colla** funziona anche con i pistoni normali di Minecraft.
- Il **pistone delicato** (legno azzurro) si piazza in tutte e 6 le direzioni. Gli oggetti con un "contenitore"
  (cartelli, stendardi, comparatori) e quelli alti due blocchi (porte, fiori alti) si rompono ancora come in vanilla.

## Gattodoro, il gatto amico

Un gatto rosso tigrato che cammina in piedi, ti segue, parla con i fumetti e ti avvisa dei pericoli. Il suo uovo è il primo della scheda
**Gattodoro** dell'inventario creativo (la scheda tutta sua, con l'uovo e tutti i gadget), oppure si crafta:

| Ricetta | |
|---|---|
| `_R_` / `IUI` / `_C_` | R = polvere di redstone, I = lingotto di ferro, U = uovo, C = lingotto di rame |

- **Uovo**: usalo su un blocco e Gattodoro nasce già tuo amico e ti saluta per nome.
- **Clic destro sul davanti**: si siede e ti aspetta ("Ti aspetto qui!") / si rialza e ti segue. Se sta fermo e non ti segue, probabilmente è seduto: cliccalo di nuovo.
- **Redstone**: è la sua merenda e gli fa recuperare vita.
- **Tinture**: lo colori come vuoi (tutti i 16 colori).
- **Cartellino (name tag)**: gli dai un nome, e lui lo usa quando si presenta.
- **Accovacciato + clic destro a mani vuote**: torna nell'uovo (con nome e colore) e te lo ritrovi nell'inventario.
- Ogni tanto chiacchiera da solo e commenta: notte e giorno, pioggia, temporale, mostri vicini, pochi cuori, fame,
  grotte, nuotate. Se torni dopo un po' ti dà il bentornato.
- Non si fa male cadendo, il suo amico non può fargli male per sbaglio e si ripara da solo piano piano.
  Se si rompe lascia il suo uovo, così si può rimettere in piedi.
- Di notte i suoi occhi da gatto brillano.
- Quando metti il **Cappello a elica**, se lo mette anche lui e, se voli, ti vola accanto.

### I gadget dello zainetto

Mettiti **dietro** a Gattodoro e clicca sul suo **zainetto** (a mani vuote o con un gadget in mano): ogni volta tira
fuori un gadget che non hai ancora. Si trovano anche nella scheda **Gattodoro** dell'inventario creativo.

| Gadget | Come si usa | Ricetta |
|---|---|---|
| **Pompa Gonfiacubi** | Clic destro su un blocco = primo angolo, clic su un altro = secondo angolo (la zona brilla di arancione). Clic destro **nell'aria** = la zona raddoppia: ogni cubo diventa 2×2×2 (al massimo 16 blocchi per lato; cresce verso est, verso l'alto e verso sud). **Accovacciato + clic** = annulla l'ultima gonfiata. | pistone + palla di slime + lingotto di rame |
| **Pompa Sgonfiacubi** (azzurra) | Il contrario: segni la zona come con l'altra pompa, clic destro **nell'aria** e la costruzione si dimezza: ogni gruppo di 2×2×2 cubi diventa un cubo solo (vince il blocco che c'è di più; al massimo 32 blocchi per lato). Gli oggetti dei bauli che spariscono cadono per terra. **Accovacciato + clic** = annulla. Le due pompe usano la stessa zona segnata. | pistone appiccicoso + palla di slime + lingotto di rame |
| **Portale Chissàdove** | Piazzalo e passaci attraverso: ti porta in un posto a caso lontano 800-2500 blocchi, sulla terraferma. Lì compare un **portale di ritorno** (vortice dorato) che ti riporta a casa. Puoi fare avanti e indietro quante volte vuoi; Gattodoro (se non è seduto) viene con te. Se rompi il portale di casa e lo rimetti, la prossima volta porta in un posto nuovo. | `CCC` / `CEC` / `C_C`: C = lingotto di rame, E = perla di Ender |
| **Cappello a elica** | Mettilo in testa. In aria **tieni premuto salto** per salire (l'elica accelera piano piano), **lascia** per scendere planando, **accovacciati** per scendere più in fretta, avanti/indietro per spostarti. Non si prendono danni da caduta. | `_P_` / `LLL`: P = piuma, L = lana |

Il cappello in multiplayer funziona solo se nel server c'è `allow-flight=true` (in giocatore singolo va sempre).

#### Cubo Casa (per costruire le città)

Esce anche lui dallo zainetto di Gattodoro (ricetta: `_M_` / `PSP` / `_P_`, M = mattone, P = assi di legno, S = smeraldo).

- **Clic destro**: lo lanci. Dove cade nasce una casa arredata, che cresce dal basso in un secondo. La porta guarda verso
  di te e il gradino è proprio dove è caduto il cubo: stando sulla strada e lanciando verso il lato, le case vengono
  tutte con la porta sulla via. Il cubo resta in mano (un lancio al secondo).
- **Accovacciato + clic** (nell'aria): sceglie la prossima casa: *a sorpresa* (una a caso) oppure un tipo preciso.
  Nella scheda Gattodoro dell'inventario creativo c'è un cubo già pronto per ogni tipo.
- **Accovacciato + clic su una casa** fatta con il cubo: la casa sparisce e il posto torna com'era (le cose nei bauli
  cadono per terra). Vale per le ultime 32 case, finché non esci dal mondo.

| Casa | Colori | Piani |
|---|---|---|
| Baita di legno | marrone (abete), tetto scuro | 1 |
| Casa di mattoni | rossa, fasce di pietra, tetto di ardesia | 2 |
| Villetta al mare | bianca e turchese, tetto piatto, persiane | 2 |
| Casale giallo | gialla, tetto di coppi, persiane verdi | 1 |
| Casa moderna | grigia, tetto piatto, grandi vetrate | 2 |
| Casetta dei ciliegi | rosa (ciliegio), travi scure, tetto color lampone | 2 |

Dentro ognuna: letto, baule, banco da lavoro, fornace, tavolo con sedia, un vaso di fiori e una luce per piano (al buio
dentro casa non nascono mostri); al primo piano si sale con la scala a pioli. Se il terreno è in discesa o c'è
acqua la casa si appoggia su fondamenta; erba, fiori e alberi dove nasce la casa spariscono.

## Automobili

I pezzi per costruire le macchine sono nella scheda **Automobili** dell'inventario creativo. Sono tutti cubi:

| Pezzo | Cos'è | Ricetta |
|---|---|---|
| **Ruota** | Un cubo con una ruota su un lato. Mettine quante vuoi (di solito 4, agli angoli): la ruota va dalla parte di chi la piazza | `_C_` / `CIC` / `_C_` → 2 (C = carbone, I = lingotto di ferro) |
| **Volante** | Un cubo con il volante e il **clacson** al centro. Il volante si gira verso di te: tu ti siederai lì, dietro al volante | `III` / `INI` / `_I_` (N = blocco sonoro) |
| **Pulsante Avanti** (verde) | Serve per andare avanti | pulsante di pietra + lingotto di ferro + colorante lime |
| **Pulsante Indietro** (rosso) | Serve per andare indietro | pulsante di pietra + lingotto di ferro + colorante rosso |

Come si costruisce: metti le ruote, riempi in mezzo con i blocchi che vuoi (lana, legno, cemento, vetro...), metti il
**Volante** con lo spazio libero dietro per sederti, e vicino i due **Pulsanti**. Poi, **a mani vuote, clic destro sul
volante** (o su un pulsante): la macchina si accende e sei seduto al volante.

- **W** avanti (ci vuole il Pulsante Avanti), **S** indietro e freno (ci vuole il Pulsante Indietro), **A / D** per sterzare.
- **Spazio** = clacson (bip bip!).
- **Shift** = scendi: la macchina si raddrizza e si parcheggia, tornando fatta di blocchi (così la puoi modificare).
- Sale da sola sui gradini alti un blocco; contro un muro si ferma. Gli animali in mezzo alla strada vengono spinti via.
- La macchina è tutto quello che è attaccato al volante, dall'altezza delle ruote in su: il terreno, l'erba, gli alberi
  e la strada sotto non vengono mai presi. Al massimo 400 blocchi; se tocca una casa o un muro, staccala di un blocco.
- Per ora bauli, cartelli e altri blocchi "con dentro qualcosa" non viaggiano con la macchina.

## Installazione

Serve **Fabric** per Minecraft 26.3:

1. Profilo **fabric-loader-26.3** nel launcher (installato con l'installer ufficiale di Fabric).
2. Nella cartella `%APPDATA%\.minecraft\mods` devono esserci:
   - `superpistoni-1.0.0.jar` (questo mod)
   - `fabric-api-0.166.2+26.3.jar`
3. Avvia il launcher, scegli il profilo **fabric-loader-26.3** e gioca.

## Per sviluppatori

Richiede JDK 25.

```bash
./gradlew build             # crea build/libs/superpistoni-1.0.0.jar
./gradlew runGameTest       # 40 test automatici in un server Minecraft
./gradlew runClientGameTest # test visivo: apre il gioco e salva degli screenshot
./gradlew runClient         # avvia il gioco con il mod per provarlo
```

Le texture sono generate da `tools/GenTextures.java` partendo da quelle del pistone vanilla.
Quelle di Gattodoro (modello 64x64, espressioni, guscio da colorare, parti luminose e uovo) da `tools/GenRotellino.java`, quelle dei gadget da `tools/GenGadget.java`:

```bash
java tools/GenRotellino.java src/main/resources/assets/superpistoni/textures
java tools/GenGadget.java src/main/resources/assets/superpistoni/textures
```
"# minecraft-addon" 
