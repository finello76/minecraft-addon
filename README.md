# Super Pistoni — mod per Minecraft Java 26.3 (Fabric)

> **Scarica i mod già pronti:** <https://pixepoly.com/minecraft/>, uno zip per ogni sezione (Redstone, Mezzi, Gadget,
> Amici, Abitanti, Costruzioni, Casa) oppure tutto insieme. In ogni zip ci sono i jar, Fabric API, l'installer di Fabric
> e un LEGGIMI con le istruzioni. Ti piacciono? [Offrimi un caffè](https://pixepoly.com/dona/).

Questo repository contiene più mod. Il più grande è **Super Pistoni** (questa pagina), con dentro i pistoni, l'ascensore,
le automobili, le navi, Gattodoro e i suoi gadget, il Coniglio Magichino, la Scimmietta, le persone, Babbo Natale e la spiaggia.
Gli altri sono in cartelle a parte: [Cubo del Tempo](cubo-del-tempo/README.md), [Persiane](persiane/README.md),
[Lastre verticali](lastre-verticali/README.md), [Asfalto](asfalto/README.md), [Nuvole](nuvole/README.md),
[Arredamento](arredamento/README.md).

## Super pistoni

Sette nuovi blocchi per i circuiti di redstone. Li trovi nell'inventario creativo, nella scheda **Pistoni, ascensore, auto e navi**, insieme ai blocchi dell'ascensore e ai pezzi della macchina.

| # | Blocco | Cosa fa | Ricetta |
|---|--------|---------|---------|
| 1 | **Pistone appiccicoso a 3 lati** | Spinge e tira da avanti, sinistra e destra insieme | `_P_` / `PRP` |
| 2 | **Pistone appiccicoso sinistra-destra** | Spinge e tira da sinistra e destra | `PRP` |
| 3 | **Pistone appiccicoso ad angolo** | Spinge e tira da avanti e sinistra | `_P` / `PR` |
| 4 | **Super colla** | Come lo slime ma si attacca a tutto (anche al miele); con la colla un pistone muove fino a **64** blocchi invece di 12 | slime + bottiglia di miele → 4 |
| 5 | **Pistone appiccicoso delicato** | Come quello normale, ma torce, redstone, ripetitori, leve, pulsanti, binari, fiori... non si rompono: quelli appoggiati sopra il pistone vengono sollevati dalla testa e riportati giù, quelli appoggiati ai blocchi spostati viaggiano con loro | pistone appiccicoso + piuma |
| 6 | **Pistone appiccicoso 1-2-3-4** | Come quello normale, ma il braccio si allunga di 1, 2, 3 o 4 blocchi: la lunghezza si sceglie con un clic | pistone appiccicoso + lingotto di ferro |
| 7 | **Pistone appiccicoso girevole** | Invece di uscire gira, a 4 velocità, e fa girare tutto quello che ha attaccato davanti: mulini a vento, ruote panoramiche, giostre | pistone appiccicoso + lingotto di rame |

`P` = pistone appiccicoso, `R` = polvere di redstone, `_` = casella vuota.

![I pistoni accesi: a 3 lati, sinistra-destra, ad angolo, delicato e con la super colla](anteprime/pistoni_vetrina_accesi.png)

### Pistone appiccicoso 1-2-3-4

| Leva spenta | Leva accesa |
|---|---|
| ![](anteprime/pistone_lungo_a_spenti.png) | ![](anteprime/pistone_lungo_b_accesi.png) |

- Si piazza e si accende come il pistone normale (leva, pulsante, redstone), in tutte e 6 le direzioni.
- **Clic destro a mani vuote**: cambia la lunghezza, 1 → 2 → 3 → 4 → 1. Il numero scelto si legge sui lati.
- **Acceso** il braccio esce un blocco alla volta e spinge quello che ha davanti; **spento** rientra e, siccome è
  appiccicoso, si riporta indietro il blocco attaccato alla testa.
- Le leve e i pulsanti attaccati ai lati del pistone non si staccano quando si apre.
- Se trova un ostacolo (ossidiana, bauli, più di 12 blocchi) si ferma lì; quando la strada si libera finisce di allungarsi.
- Con slime, miele o super colla sulla testa muove anche i blocchi attaccati a loro.

### Pistone appiccicoso girevole

| Leva spenta | Leva accesa |
|---|---|
| ![](anteprime/pistone_girevole_a_fermi.png) | ![](anteprime/pistone_girevole_b_girano.png) |
| **I pistoni accesi, da vicino** | **In cabina** |
| ![](anteprime/pistone_girevole_c_pistoni.png) | ![](anteprime/pistone_girevole_d_cabina.png) |

- Si piazza e si accende come il pistone normale, in tutte e 6 le direzioni: verso di te per un mulino o una ruota panoramica,
  verso l'alto per una giostra.
- **Clic destro a mani vuote**: cambia la velocità, 1 → 2 → 3 → 4 → 1 (un giro in 32, 16, 8 o 4 secondi). Il numero si legge sui lati.
- **Accovacciato + clic destro a mani vuote**: cambia il verso.
- **Acceso** fa girare tutti i blocchi attaccati davanti alla testa, anche quelli che si toccano solo per uno spigolo (le pale in
  diagonale), fino a 1500. Quello che sta di fianco o dietro al pistone, come la torre del mulino, resta fermo. Non serve la colla.
- **Spento** finisce il giro e si ferma dritto: ogni blocco torna esattamente dov'era. Con un pulsante fa un giro solo.
- **Cabine**: quello che pende da una **catena verticale** resta sempre dritto. Lascia un blocco di spazio intorno a ogni cabina.
  Anche i sedili, le sedie e i divani restano dritti, senza bisogno della catena.
- Chi è seduto o in piedi sulla ruota quando parte gira con lei. Sui sedili liberi si può salire con un clic anche mentre gira.
  Per scendere ci si accovaccia; dall'alto si cade piano.
- **Ruota con due sostegni**: metti un pistone girevole anche sul secondo sostegno, rivolto verso il primo, così il sostegno resta
  fermo. Basta accenderne uno.
- Mentre gira passa attraverso gli altri blocchi: lascia un po' di spazio sotto. Terra, erba e sabbia non vengono mai prese.
  Quadri e cornici appesi alla ruota cadono.

### Ascensore a piani

| Blocco | Cosa fa | Ricetta |
|--------|---------|---------|
| **Cabina ascensore** | Il blocco su cui sali. Porta su e giù te, gli animali, la piattaforma incollata e gli oggetti appoggiati | `III` / `_P_` (I = lingotto di ferro) |
| **Piano ascensore** | Si mette a ogni piano; chiama la cabina con un pulsante, una leva, una piastra o un clic. Si illumina finché la cabina non arriva | mattoni di pietra + torcia di redstone → 2 |
| **Pulsante Su** (verde) | Manda la cabina al piano successivo sopra | pulsante di pietra + colorante lime |
| **Pulsante Giù** (rosso) | Manda la cabina al piano successivo sotto | pulsante di pietra + colorante rosso |

| 1. Cabina al piano terra | 2. Chiamata dal piano di sopra | 3. Arrivata al piano 2 |
|---|---|---|
| ![](anteprime/ascensore_a_piano1.png) | ![](anteprime/ascensore_b_chiamato.png) | ![](anteprime/ascensore_c_piano2.png) |
| La cabina (al centro, con le frecce) e ai lati due blocchi di super colla con sopra i pulsanti Su (verde) e Giù (rosso). Dietro, la colonna con i due blocchi **Piano** | Il blocco **Piano** in alto si accende: la cabina è stata chiamata | La cabina è salita portandosi dietro colla e pulsanti; la luce si è spenta |

**Schema** (lo stesso ascensore delle foto):

```
  Vista di fronte (la colonna dei piani è DIETRO la cabina)

  y+6            [ mattoni ]
  y+5            [ PIANO 2 ]            ← chiamata da qui: la cabina sale e si ferma a y+4
  y+4            [ mattoni ]
  y+3            [ mattoni ]
  y+2            [ mattoni ]
  y+1   [  Su ]  [ PIANO 1 ]  [ Giù ]   ← i pulsanti sono appoggiati sulla colla
  y 0   [colla]  [ CABINA  ]  [colla]   ← tu stai in piedi sulla cabina
```

```
  Vista dall'alto

               [  PIANO  ]               ← parete del vano (un Piano per ogni piano)
  [colla+Su]   [ CABINA  ]   [colla+Giù]
                    ▲
               tu entri da qui
```

Il blocco **Piano** va sempre **un blocco più in alto** di dove vuoi che si fermi la cabina: la cabina si ferma con il
suo pavimento all'altezza delle tue gambe davanti al Piano.

**Come funziona:**

```
  pulsante / leva / piastra / clic ──► sul PIANO ──► il Piano si accende ──► la cabina parte
                                                                                  │
         sale o scende di 1 blocco ogni 3 tick, con colla, pulsanti e tutto ◄─────┘
         quello che c'è appoggiato sopra (ma non sopra la cabina: lì stai tu)
                                                                                  │
  la cabina arriva 1 blocco sotto il Piano ──► luce spenta ──► prossima chiamata ◄┘

  Pulsante Su / Giù (viaggiano con la cabina) ──► il Piano subito sopra / subito sotto
```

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

![Gattodoro che saluta, con due amici colorati con le tinture e dietro i portali Chissàdove](anteprime/rotellino_a_gruppo.png)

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
| **Timbro Copiaincolla** | **Accovacciato + clic** su un blocco = primo angolo, poi sull'angolo opposto = la zona viene copiata (al massimo 48 blocchi per lato). **Clic su un blocco** = incolla: la copia parte da quel blocco (al suo livello, centrata) e si allunga **davanti a te**; se ti giri, gira anche lei (comodo per strade e curve). Mentre lo tieni in mano, un riquadro azzurro mostra dove finirà. **Accovacciato + clic nell'aria** = annulla l'ultima incollata. | sacca d'inchiostro + carta + lingotto di rame |
| **Portale Chissàdove** | Piazzalo e passaci attraverso: ti porta in un posto a caso lontano 800-2500 blocchi, sulla terraferma. Lì compare un **portale di ritorno** (vortice dorato) che ti riporta a casa. Puoi fare avanti e indietro quante volte vuoi; Gattodoro (se non è seduto) viene con te. Se rompi il portale di casa e lo rimetti, la prossima volta porta in un posto nuovo. | `CCC` / `CEC` / `C_C`: C = lingotto di rame, E = perla di Ender |
| **Cappello a elica** | Mettilo in testa. In aria **tieni premuto salto** per salire (l'elica accelera piano piano), **lascia** per scendere planando, **accovacciati** per scendere più in fretta, avanti/indietro per spostarti. Non si prendono danni da caduta. | `_P_` / `LLL`: P = piuma, L = lana |
| **Mattone segreto** | Sembra un normale blocco di mattoni (con qualche scintilla dorata), ma **i giocatori ci passano attraverso**: i mostri e gli animali no. Ci si può stare sopra come su un pavimento; **accovacciati** e ci cadi dentro, come una botola segreta. Perfetto per porte e passaggi nascosti. Dallo zainetto ne escono 16 alla volta | `BBB` / `BEB` / `BBB`: B = blocco di mattoni, E = perla di Ender → 8 |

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

![Una via con le 6 case, tutte con la porta sulla strada](anteprime/cubocasa_a_via.png)

Dentro ognuna: letto, baule, banco da lavoro, fornace, tavolo con sedia, un vaso di fiori e una luce per piano (al buio
dentro casa non nascono mostri); al primo piano si sale con una scala a gradini (nella Casetta dei ciliegi con
la scala a pioli). Se il terreno è in discesa o c'è
acqua la casa si appoggia su fondamenta; erba, fiori e alberi dove nasce la casa spariscono.

#### Cubo Castello

Funziona come il Cubo Casa (lancio, accovacciato + clic per cambiare castello o per toglierlo), ma costruisce quattro
castelli medievali veri, rifatti in piccolo partendo dalle loro piante. Esce anche lui dallo zainetto di Gattodoro
(ricetta: `B_B` / `BSB` / `BBB`, B = mattoni di pietra, S = smeraldo).

| Castello | Com'è | Misura |
|---|---|---|
| Bodiam (Inghilterra) | arenaria chiara, su un'isola nel fossato, 4 torri tonde, ponte e saracinesca, stanze intorno al cortile col pozzo | 31×31 |
| Rocca di Sirmione (Garda) | pietra grigia nel lago, merli a coda di rondine, mastio alto 23 con 4 piani, darsena murata | 31×31 |
| Castello di Fénis (Aosta) | bianco, corpo a pentagono con cortile, torri tonde e quadre coi tetti di ardesia, doppia cinta | 31×29 |
| Carcassonne in piccolo | doppie mura con le torri a punta, quattro casette e il castello del conte | 35×32 |

Dentro: salone con tavolata e trono, cucina, camere da letto, bauli, lanterne; si sale con le scale a gradini (a Bodiam e a
Sirmione fino al cammino di ronda sulle mura) e nel mastio di Sirmione con la scala a chiocciola fino in cima. Il castello nasce davanti a te: il gradino d'ingresso è dove cade il cubo.

## Il mago: bastone magico, cappello con la barba e vestito

Tre oggetti nella scheda **Gattodoro** (in fondo): **Bastone magico**, **Cappello da mago con la barba**, **Vestito da mago**.

- **Bastone magico**: basta tenerlo in mano (destra o sinistra) e camminare. I cubi del terreno intorno a te si alzano e
  formano una **cupola** che ti segue; sotto i piedi il terreno resta. Anche muri, alberi e colline si aprono al tuo
  passaggio e si richiudono dietro di te. Appena ti allontani, o metti via il bastone, ogni cubo torna **al suo posto**.
- Arriva a 4 blocchi e mezzo da te. Per salire su una collina invece di attraversarla, **salta**: sui cubi alzati si sta in piedi.
- **Non si muovono**: bauli, fornaci, letti, porte, torce, redstone, banchi da lavoro, campi coltivati, acqua, lava, bedrock,
  i pezzi di questo mod (ascensori, auto, navi) e i cubi a cui queste cose sono attaccate.
- Se qualcuno è fermo dove deve tornare un cubo, il cubo aspetta che si sposti. Se chiudi il gioco con i cubi in aria,
  alla riapertura tornano giù da soli.
- Funziona anche a cavallo, non mentre guidi auto, navi o slitta.
- **Cappello**: cappello a punta, capelli, baffi e barba lunga tutto insieme. **Vestito**: tunica, maniche larghe e mantello.

| Oggetto | Ricetta |
|---|---|
| Bastone magico | `_A_` / `LBL` / `_B_`: A = scheggia di ametista, L = lapislazzuli, B = bastone |
| Cappello da mago con la barba | `_G_` / `GGG` / `BBB`: G = lana grigia, B = lana bianca |
| Vestito da mago | `G_G` / `GNG` / `GNG`: G = lana grigia, N = lana nera |

## Coniglio Magichino

Un coniglio bianco di peluche con il papillon nero e la bacchetta magica, che cammina in piedi come Gattodoro: ti segue,
parla con i fumetti, si siede, si colora con le tinture, prende un nome con il cartellino e torna nell'uovo
(accovacciato + clic a mani vuote). Al posto della redstone mangia le **carote**. Il suo uovo e il **Cappello magico**
sono nella scheda **Gattodoro**, subito dopo l'uovo di Gattodoro.

| Ricetta | |
|---|---|
| Uovo: `_C_` / `LUL` / `_N_` | C = carota, L = lana bianca, U = uovo, N = lana nera |
| Cappello: `N_N` / `NRN` / `NNN` | N = lana nera, R = lana rossa |

![Il Coniglio Magichino con un amico rosa e il cappello magico per terra](anteprime/coniglio_a_gruppo.png)

Ha il musetto da coniglio: un nasino rosa a bottone, la bocca nera a "w" e il mento che scende e risale mentre
parla. Il papillon è un fiocco in rilievo, con le due ali e il nodino che sporge.

![Il muso del Coniglio Magichino da vicino: nasino a bottone, bocca a "w" e papillon](anteprime/coniglio_b_primo_piano.png)

Il **cappello a cilindro** è un oggetto a parte (quando nasce, il coniglio te ne regala uno se non ce l'hai):

- **In testa** (clic destro nell'aria): è solo un bel cappello, non succede niente.
- **Per terra** (clic destro su un blocco): il cappello si appoggia a testa in giù e il Coniglio Magichino più vicino
  (fino a 24 blocchi) corre lì, agita la bacchetta dicendo le parole magiche e... puff! Dal cappello esce una sorpresa.
- **Clic sul cappello per terra**: un'altra magia. Se lì vicino non c'è il coniglio, il cappello aspetta.
- Per riprenderlo basta romperlo (si rompe subito, anche a mani nude).

| Sorpresa | Quanto spesso |
|---|---|
| Un animale a caso (maiale, mucca, pecora, gallina, gatto, pappagallo, rana, cavallo, asino, lama, panda, tartaruga, armadillo, muucca, sniffer, cammello... e a volte un coniglio vero, "mio cugino!"), qualche volta cucciolo | spesso |
| Un mazzo di fiori che salta fuori dal cappello | a volte |
| Un giardino: fiori che spuntano sull'erba intorno al cappello | a volte |
| Dolcetti: biscotti e una torta, una crostata, una mela o le bacche | a volte |
| Un tesoro: un diamante, uno smeraldo o un lingotto d'oro | raramente |
| "Ops!": la magia non riesce, solo una nuvoletta di fumo | ogni tanto |

Gli animali grandi escono solo se sopra il cappello c'è abbastanza spazio, e quando intorno ce ne sono già 30 il
coniglio fa uscire altre cose (per non riempire il mondo).

## Persone e bambini

Due uova nella scheda **Gattodoro** (dopo il Cappello magico): **Uovo generatore della persona** e **Uovo generatore del
bambino**. Le persone vivono come i villici (girano, vanno a dormire, si prendono un mestiere e allora ci puoi
commerciare) ma hanno la faccia come Steve e Alex, senza nasone.

Ogni persona che nasce è diversa, scelta a caso:

- **maschio** (braccia larghe, come Steve) o **femmina** (braccia sottili, come Alex, con le ciglia e le guance rosa);
- **pelle** di 6 colori, **occhi** marroni, azzurri, verdi, scuri o nocciola, qualche volta gli **occhiali**
  (neri, rossi o da sole);
- **capelli** neri, castani, biondi, rossi o grigi (i grigi solo ai grandi), corti, rasati, ricci o col ciuffo per i
  maschi; lunghi, a coda di cavallo, a caschetto o con le trecce per le femmine;
- **vestiti** di 12 colori: maglietta, maniche lunghe, felpa col cappuccio, canottiera o vestito; pantaloni,
  pantaloncini o gonna; scarpe di 5 colori, a volte la maglia a righe.

Il **bambino** è piccolo con la testa grande e resta bambino per sempre (con il dente di leone d'oro lo lasci crescere).
La pelle si disegna da sola nel gioco: non serve nessun file di texture.

![Una fila di persone tutte diverse, con i bambini davanti](anteprime/persona_a_fila.png)

## Babbo Natale, gli elfi, le renne e la slitta

Nella scheda **Gattodoro** (dopo l'uovo del bambino): **Uovo generatore di Babbo Natale**, **dell'elfo**, **della
renna** e la **Slitta di Babbo Natale** (click su un blocco per metterla giù, girata come guardi tu).

- **Renne**: sono cavalli con le corna (si sellano, si cavalcano, si addomesticano). Col **guinzaglio**: tieni una renna
  al guinzaglio e fai **click** su un'altra renna per legarla a lei, oppure **click sulla slitta** (anche sui pattini) per
  attaccarla alla slitta. Le renne attaccate (anche in catena, una dietro l'altra) si mettono a coppie davanti alla slitta.
- **Slitta**: due posti, davanti chi guida e dietro un passeggero. **Shift + click** apre il cassone dei regali (27
  posti); i pacchi colorati nel cassone si vedono. Vola solo con le renne attaccate. Se la guidi tu: **W** vola dove
  guardi (guarda in su per salire), **S** indietro, **spazio** su, **Shift** scendi. Se scendi in aria, le renne la
  portano giù piano piano.
- **Elfi**: stanno vicino a Babbo Natale e di giorno costruiscono giocattoli (pacchi regalo, orsacchiotti, bambole,
  macchinine, mattoncini del mod Arredamento) e li mettono nel cassone della slitta finché c'è posto.
- **Babbo Natale**: di giorno passeggia e parla nel fumetto (dagli un biscotto o il latte!). Di **notte**, se c'è una
  slitta vicina con le renne e i regali e ci sono **bambini che dormono**, sale sulla slitta e fa il giro: vola sopra la
  casa di ogni bambino, scende "dal camino", lascia un regalo accanto al letto e risale. Ai bambini svegli niente
  regalo! Quando ha finito torna dove ha preso la slitta. **Puoi salire dietro di lui** e fare il giro insieme.
  I bambini vanno a letto da soli quando fa buio, se hanno un letto libero vicino (come i bambini dei villici).

![Babbo Natale in volo con le renne, e il giocatore seduto dietro](anteprime/natale_f_in_volo_di_fianco.png)
![Babbo Natale e l'elfo accanto alla slitta piena di regali](anteprime/natale_b_babbo_ed_elfo.png)

## Automobili

I pezzi per costruire le macchine sono nella scheda **Pistoni, ascensore, auto e navi** dell'inventario creativo.

| Pezzo | Cos'è | Ricetta |
|---|---|---|
| **Ruota** | Un cubo con una ruota su un lato. Mettine quante vuoi (di solito 4, agli angoli): la ruota va dalla parte di chi la piazza | `_C_` / `CIC` / `_C_` → 2 (C = carbone, I = lingotto di ferro) |
| **Volante** | Un cubo con il volante e il **clacson** al centro. Il volante si gira verso di te: tu ti siederai lì, dietro al volante | `III` / `INI` / `_I_` (N = blocco sonoro) |
| **Sedile** nero / crema | Cuscino, schienale e poggiatesta. Clic destro: ti siedi. Si gira dalla parte dove guardi quando lo piazzi | 2 lana nera (o bianca) + lingotto di ferro |
| **Sportello** rosso / blu / giallo | Pannello con il finestrino e la maniglia. Clic destro: si apre e si chiude. Piazzalo stando **fuori** dalla macchina | 2 lingotti di ferro + pannello di vetro + colorante |
| **Portabagagli** rosso / blu / giallo | Si apre come un baule (27 caselle) e il contenuto viaggia con la macchina | baule + lingotto di ferro + colorante |
| **Vetro per auto** | Parabrezza (o lunotto) un po' inclinato. Piazzalo stando **dentro** la macchina: la parte alta pende verso di te | 2 pannelli di vetro + pepita di ferro → 2 |

**I pezzi uguali messi di fianco si uniscono**, come i tavoli:
- due **sportelli** diventano uno sportello doppio (i cardini vanno alle estremità e si aprono insieme);
- due **sedili** diventano un divanetto (i braccioli restano solo alle estremità);
- due **portabagagli** diventano un baule grande da 54 caselle;
- più **vetri** in fila diventano un parabrezza unico, senza cornici in mezzo.

Si uniscono solo i pezzi dello stesso colore girati dalla stessa parte.

| Davanti | Da dietro | Sportelli aperti | In curva |
|---|---|---|---|
| ![](anteprime/auto_a_parcheggiata.png) | ![](anteprime/auto_b_dietro.png) | ![](anteprime/auto_c_sportelli_aperti.png) | ![](anteprime/auto_e_curva.png) |

**Schema** della macchina delle foto (3 blocchi di larghezza, 6 di lunghezza):

```
  Pianale (y 0)                  Piano di sopra (y +1)                         Vetri (y +2)

     davanti ▲                        davanti ▲
  [Ruota][rosso][Ruota]      [ giallo  ][ rosso    ][ giallo  ]   ← cofano e fari      [vetro][vetro][vetro]
  [rosso][rosso][rosso]      [ rosso   ][ VOLANTE  ][ rosso   ]   ← cruscotto
  [rosso][rosso][rosso]      [sportello][sedile nero][sportello]  ← chi guida
  [rosso][rosso][rosso]      [sportello][sedile crema][sportello] ← passeggero
  [rosso][rosso][rosso]      [portabag.][portabag. ][portabag.]   ← portabagagli       [vetro][vetro][vetro]
  [Ruota][rosso][Ruota]      [ rosso   ][ rosso    ][ rosso   ]   ← retro
```

- Il **Volante** guarda verso il posto di chi guida (con o senza sedile), e la macchina va avanti dalla parte opposta.
- Le **ruote** e gli **sportelli** si piazzano stando **fuori** dalla macchina; i **vetri** stando **dentro**.
- Il resto (rosso, giallo) sono normali blocchi di cemento: puoi usare qualsiasi blocco, anche lana o legno.

**Come si guida:**

```
   macchina fatta di blocchi ──► clic destro a mani vuote sul Volante ──► sei seduto, la macchina si muove
             ▲                                                                       │
             └────────── Shift: scendi, si raddrizza e torna fatta di blocchi ◄──────┘
```

| Tasto | Cosa fa |
|---|---|
| **W** | avanti |
| **S** | indietro (e freno) |
| **A / D** | sterza a sinistra / destra (il volante gira davvero) |
| **Spazio** | clacson (bip bip!) |
| **Shift** | scendi: la macchina si parcheggia e torna fatta di blocchi, così la puoi modificare |

**Passeggeri:** gli amici si siedono sui sedili (clic destro) prima di partire, e quando chi guida parte viaggiano con
lui, ognuno sul suo sedile. Si può anche salire mentre la macchina è ferma ma accesa: clic destro sulla macchina vicino
al sedile libero. Quando scende chi guida, scendono tutti e la macchina si parcheggia; un passeggero che scende da solo
si ritrova di fianco alla macchina.

Altre regole:
- Sale da sola sui gradini alti un blocco; contro un muro si ferma. Gli animali in mezzo alla strada vengono spinti via.
- La macchina è tutto quello che è attaccato al volante, dall'altezza delle ruote in su: il terreno, l'erba, gli alberi
  e la strada sotto non vengono mai presi. Al massimo 400 blocchi; se tocca una casa o un muro, staccala di un blocco.
- Quando parte, gli sportelli si chiudono da soli.
- Il contenuto dei portabagagli (e di barili, fornaci...) viaggia con la macchina; i bauli normali e i cartelli invece no.

## Navi e galeoni

I pezzi per costruire barche, velieri e galeoni sono nella scheda **Pistoni, ascensore, auto e navi** dell'inventario
creativo. Si naviga come si guida la macchina: clic destro sul **timone**.

| Pezzo | Cos'è | Ricetta |
|---|---|---|
| **Cubo galleggiante** (legno, rosso, blu, bianco, nero) | Il fasciame dello scafo. **Si piazza direttamente sull'acqua**: guardando il mare fai clic destro e il cubo prende il posto dell'acqua della superficie. Da lì costruisci lo scafo | 8 assi intorno ad alga secca → 8 (colorati: 8 cubi intorno a un colorante) |
| **Lastra** e **Scalini galleggianti** (stessi colori) | Per la prua a punta, la poppa e i ponti | `CCC` → 6 lastre; scalini a gradino → 4 |
| **Oblò** | Fasciame con la finestrella rotonda d'ottone | cubo galleggiante + pannello di vetro |
| **Timone** | La ruota con le maniglie. Si gira verso di te: il capitano sta dietro | 4 bastoni intorno a un cubo galleggiante |
| **Albero della nave** | Palo di legno. In piedi è l'**albero maestro**; cliccando sul fianco di un blocco si corica e diventa il **pennone** che regge le vele (o il bompresso a prua) | 3 tronchi di abete scortecciati in colonna → 6 |
| **Vela** bianca / rossa / a strisce / nera | Telo sottile: le vele vicine formano una vela unica. **Più vele ha la nave, più va veloce** | 6 lana (bianca, rossa, nera; per le strisce rossa-bianca-rossa) → 6 |
| **Sartiame** | La rete di corde per **arrampicarsi** sugli alberi (come una scala a pioli) | 5 fili a X → 4 |
| **Bandiera dei pirati** / **Bandiera italiana** | Si mette in cima all'albero e sventola di lato | bastone + lana (nera + osso, oppure verde, bianca e rossa) |
| **Ancora** | Si appoggia al fianco della nave | 6 lingotti di ferro |
| **Cannone** | Sull'affusto con le ruote, punta dove guardi. Clic destro: **BUM!** (palla di cannone, fumo e fiammata: dove arriva scoppia e rompe i blocchi, fa male solo ai mostri) | 3 lingotti di ferro sopra, tronco-polvere da sparo-tronco sotto |
| **Parapetto** | La staccionata di bordo, si unisce come le staccionate | cubo-bastone-cubo, 2 righe → 3 |
| **Palla di cannone** | Quella che vola dal cannone | lingotto di ferro + polvere da sparo → 4 |

| Il galeone | Di fianco | La poppa | Il ponte | Scimmietta sul pennone |
|---|---|---|---|---|
| ![](anteprime/nave_a_galeone.png) | ![](anteprime/nave_b_fianco.png) | ![](anteprime/nave_c_poppa.png) | ![](anteprime/nave_d_ponte.png) | ![](anteprime/nave_k_scimmia_sul_pennone.png) |

**Come si costruisce:** metti i cubi galleggianti sull'acqua per il fondo dello scafo (la **linea di galleggiamento**),
poi alza i fianchi e il ponte con qualsiasi blocco. Sul ponte metti il timone, gli alberi con i pennoni, le vele, il
sartiame, i cannoni sui fianchi e la bandiera in cima.

```
  Il galeone delle foto, visto di fianco (poppa a sinistra, prua a destra):

                            🏴 bandiera dei pirati
       albero di mezzana    │                    🇮🇹
             │          ════╪════  pennone       │   trinchetto
         ════╪════      [  vela  ]           ═══╪═══
         [ vela  ]      [  vela  ]           [ vela ]
             │          ════╪════            ═══╪═══
   lanterna  │          [ vela a ]           [ vela ]
   [  cassero  ] timone [strisce ] cannone   [castello]═══ bompresso
   [ponte ══════════════════════════════════════════════]
   [fasciame rosso   ○ oblò     ○      ○      ○        ] ⚓ ancora
 ~~[~~~~~~~ chiglia nera: cubi galleggianti ~~~~~~~~~~~]~~~~~~~ mare
```

**Come si naviga:**

```
   nave fatta di blocchi ──► clic destro sul Timone ──► sei al timone, la nave salpa
             ▲                                                       │
             └──── Shift: scendi, la nave ormeggia e torna fatta di blocchi ◄──┘
```

| Tasto | Cosa fa |
|---|---|
| **W** | avanti (senza vele piano, come a remi; con tante vele molto veloce) |
| **S** | indietro (e freno) |
| **A / D** | gira il timone a sinistra / destra |
| **Spazio** | **fuoco!** sparano tutti i cannoni, ognuno dalla sua parte (senza cannoni suona la campana) |
| **Shift** | scendi: la nave ormeggia e torna fatta di blocchi |

Altre regole:
- La nave è tutto quello che è attaccato al timone, dalla linea di galleggiamento in su (al massimo 4000 blocchi). Il
  fondale, le alghe e i pali del molo non vengono presi; se la nave tocca il molo o una casa, staccala di un blocco.
- Deve toccare l'acqua per salpare. Dove c'era la nave torna il mare.
- **La stiva resta asciutta**: se la chiglia va sotto il pelo dell'acqua, lo spazio chiuso dentro lo scafo viaggia con la
  nave; mentre navighi il mare non si vede dentro e quando ormeggi la stiva e' asciutta (una nave costruita gia'
  allagata si asciuga la prima volta che salpi e ormeggi). Se c'e' un buco nei fianchi sotto il pelo dell'acqua, entra
  l'acqua.
- **Alberi e pennoni si collegano** in orizzontale, come le staccionate: il pennone si attacca all'albero maestro e i
  pennoni incrociati si uniscono.
- Naviga solo dove sotto lo scafo c'è acqua: non si arena sulla spiaggia e si ferma contro i blocchi. Mentre naviga
  dondola piano sulle onde e fa gli spruzzi.
- Come in macchina, gli amici seduti sui **sedili** possono viaggiare come passeggeri.
- **Chi sta sul ponte viaggia con la nave**: persone, bambini, animali (e le scimmiette sedute) che hanno i piedi sulla
  nave quando salpi si siedono dove sono e vengono con te; quando ormeggi si ritrovano in piedi nello stesso punto del
  ponte, invece di restare in mare.
- **Cornici e quadri** appesi alla nave viaggiano con lei (con dentro quello che c'e') e si riappendono al loro posto
  quando ormeggi. Vale anche per le macchine.
- Anche i **tronchi** fanno parte della nave (alberi maestri, coffe...); un albero vero sulla riva, piantato nella terra,
  no.
- I **cannoni** sparano palle che dove arrivano scoppiano e rompono i blocchi (come un creeper); fanno male solo ai
  mostri, non a te, alle persone o agli animali. In acqua non rompono niente.

### La Scimmietta, amica dei marinai

Un'amica come Gattodoro: l'**Uovo generatore della Scimmietta** (nella scheda di Gattodoro e in quella delle navi) la
fa nascere gia' tua amica.

- Ti segue dappertutto. **Clic destro**: si siede e aspetta, un altro clic e riparte.
- **Naviga con te**: quando salpi, le tue scimmiette li' vicino salgono a bordo e stanno sedute in cima agli alberi o sui
  pennoni (quelle a cui hai detto di sedersi restano ad aspettarti a terra, o sedute sul ponte se ci sono gia'). Quando ormeggi restano un po' lassu', poi
  scendono arrampicandosi.
- **Si arrampica su qualsiasi blocco**, come i ragni: muri, alberi della nave, sartiame. Ogni tanto (non troppo spesso), per gioco, va in
  cima all'albero o sul pennone piu' alto li' vicino e resta un po' lassu' a guardare il mare.
- Non si fa mai male cadendo. Mangia **mele, bacche e fette di anguria** (le curano; con due scimmiette piene nasce un
  cucciolo).

| Si arrampica sull'albero | Seduta sul pennone |
|---|---|
| ![](anteprime/nave_j_scimmia_si_arrampica.png) | ![](anteprime/nave_k_scimmia_sul_pennone.png) |

### I pirati

L'**Uovo generatore del pirata** (nella scheda di Gattodoro, dopo il bambino, e in quella delle navi) fa nascere un pirata,
ogni volta diverso: maglia a righe, bandana o cappello col teschio, benda sull'occhio, barba, quasi sempre la sciabola.

- **La sua isola la scegli tu**: casa sua è il punto dove lo fai nascere, e gira lì intorno (24 blocchi). Per traslocarlo
  portalo al **guinzaglio** su un'altra isola e staccalo: da quel momento abita lì.
- Con te è amico. **Scaccia i mostri** (non i creeper).
- **Di notte** dorme in un letto libero dell'isola; se non ce n'è si siede intorno a un **falò** acceso.
- **Di giorno va per mare**: ogni tanto la ciurma sale su una nave, esce, fa un giro, spara a salve (solo fumo, non rompe
  niente) e torna. La nave si riormeggia **esattamente dov'era**. Se i pirati sono almeno quattro, uno resta di guardia.
- **Clic destro su un pirata**: "Ciurma, si salpa!". Hai 8 secondi per salire sul ponte: chi è sul ponte parte con loro.
  Shift per scendere (la nave va avanti senza di te).
- **Se cadono in mare** nuotano verso riva; se non ce la fanno (la fiancata di una nave, uno scoglio) dopo 8 secondi saltano
  sul posto asciutto più vicino. Chi aspetta di salpare in acqua accanto alla nave salta sul ponte.

Quali navi usano: **solo quelle con la bandiera dei pirati**, in acqua, a meno di 48 blocchi da casa loro. Senza quella
bandiera una nave non la toccano mai. Se non salpano, cliccane uno e te lo spiega:

| Cosa dice | Cosa fare |
|---|---|
| Ci serve una nave... | serve una nave in acqua con timone e bandiera dei pirati, vicino all'isola |
| La nave è attaccata al molo o a una casa | staccala di un blocco |
| Qui la nave non riesce a girare | serve più mare libero intorno: la nave deve poter girare su se stessa |

Da soli non salpano se c'è un giocatore sulla nave (magari la stai costruendo). Se ti allontani tanto mentre sono in mare,
la nave ti aspetta ferma e riparte quando torni vicino.

| La ciurma | L'isola | In mare | Intorno al falò |
|---|---|---|---|
| ![](anteprime/pirati_a_ciurma.png) | ![](anteprime/pirati_b_isola.png) | ![](anteprime/pirati_e_ponte.png) | ![](anteprime/pirati_f_falo.png) |

### Il tesoro dei pirati

Nella scheda delle navi, dopo l'uovo del pirata: il **Baule del tesoro** e la **Moneta d'oro**.

1. Metti il baule **all'aperto** dove vuoi, anche su un'altra isola, e riempilo di monete.
2. I pirati lo trovano: **dal mare**, se la nave gli passa entro 40 blocchi (navigano fino a 240 blocchi dall'ormeggio e, se c'è un tesoro, fanno rotta da
   quella parte), oppure **a piedi**: lo vedono da 120 blocchi e ci vanno camminando. Se non ci arrivano, lo cercheranno con la nave.
3. Se lì **non c'è posto per costruire** (un isolotto piccolo), la nave si ferma, i pirati saltano giù, prendono le monete e le
   portano nel baule di casa; se non ne hanno uno, ne mettono uno loro vicino a dove abitano.
4. Se invece c'è posto, traslocano lì e si costruiscono la casa accanto al baule. Il timoniere prima riporta la nave al suo ormeggio, poi li
   raggiunge. **Ogni moneta vale 10 cubi**, mobili compresi, e sparisce man mano che costruiscono.

| Monete | Che cosa costruiscono |
|---|---|
| 1-3 | una tenda a strisce |
| 4-9 | una tettoia con le cuccette |
| 10 o più | una **taverna**, sempre più grande e con più piani; con circa 20 può essere una **torre di vedetta**, con circa 50 una **casa a forma di nave** |

Quando le monete bastano per più tipi, scelgono a caso. Dentro ci sono cuccette, botti, tavolini, teschi, oblò, lanterne e
la **mappa del tesoro** con la forma vera dell'isola e la X rossa. Con i cubi che avanzano fanno falò, bandiera e recinto.

- Lavorano di giorno, un po' distanti tra loro; salgono ai piani alti per la scala a pioli e alla fine scendono tutti.
- Se togli le monete i lavori si fermano, se le rimetti ripartono. Clic destro su un pirata: ti dice quanti cubi mancano.
- Costruiscono solo su terreno naturale, libero e quasi piatto: **quello che hai costruito tu non lo toccano**.
- Finita la casa puoi **aggiungere altre monete**, anche poche: chiuso il baule, costruiscono qualcos'altro lì vicino.
- **Blocchi di monete** da 10, 20 e 50, d'oro, di bronzo e di rame: si piazzano per bellezza, oppure si mettono nel baule
  (100, 200 e 500 cubi); i pirati li cambiano e lasciano il resto in monete.
- Un baule sepolto o sotto un tetto non si trova.

Ricette: baule = 4 lingotti di ferro agli angoli, 4 assi e un lingotto d'oro in mezzo; 4 pepite d'oro → 4 monete; un lingotto + una pepita d'oro →
blocco d'oro da 10 (di rame: lo stesso col rame; di bronzo: un lingotto di rame + 2 pepite d'oro); 2 blocchi da 10 → 20;
5 da 10 → 50. Ogni blocco rimesso da solo nel banco torna in monete.

| Il baule | I lavori | La taverna | La torre | La casa-nave |
|---|---|---|---|---|
| ![](anteprime/tesoro_d_aperto.png) | ![](anteprime/tesoro_e_lavori_b.png) | ![](anteprime/tesoro_f_taverna.png) | ![](anteprime/tesoro_k_torre.png) | ![](anteprime/tesoro_l_nave.png) |

### Monete di bronzo e di rame: grotte e navi

Nello stesso Baule del tesoro si possono mettere tre tipi di monete; ognuna vale 10 cubi.

| Moneta | Che cosa costruiscono | Ricetta |
|---|---|---|
| **Oro** | le case (vedi sopra) | 4 pepite d'oro → 4 |
| **Bronzo** | le **grotte** | 3 pepite di rame + 1 d'oro → 4 |
| **Rame** | le **navi** | 4 pepite di rame → 4 |

- **Grotta:** se vicino al baule c'è già una **collina**, la scavano lì dentro e usano la terra e la roccia che ci sono
  (scavare è gratis: ne bastano 30-40). Se il terreno è piatto le costruiscono intorno un **monte** con terra, erba, fiori e
  alberi: da 10 monete una piccola caverna, da circa 60 una **grotta sul mare** col canale e il molo per una barchetta, da
  circa 150 per un veliero, da circa 300 per un galeone. Con più monete i fianchi sono più dolci. Se sull'isola non c'è
  posto la fanno in mare, lì accanto.
- **Nascondiglio segreto:** in fondo alla grotta (non nelle caverne più piccole), al centro della parete, due pietre sono
  finte: ci passi attraverso. Dietro ci sono due bauli con dentro qualcosa.
- **Nave:** da 3 monete una barchetta, con circa 15 un veliero, con 35 un galeone, con 60 uno a due alberi. Se c'è la grotta
  la costruiscono lì dentro. Anche le navi con la bandiera dei pirati ormeggiate fuori, **al ritorno da un giro vanno nella
  grotta**, se è libera e ci stanno.
- **Passaggio segreto:** se hanno una casa col pavimento di legno e una grotta, le collegano sotto terra (servono 5-15 monete
  di bronzo o d'oro). In casa cerca nel pavimento l'asse che ogni tanto luccica: ci sali sopra, premi **Shift** e poi lo
  lasci, e scendi per la scala a pioli. Il cunicolo sbuca nel molo in fondo alla grotta. Per risalire basta arrampicarsi.

| In una collina | Col monte fatto dai pirati | Dentro | Il nascondiglio | Il cunicolo |
|---|---|---|---|---|
| ![](anteprime/grotta_g_collina.png) | ![](anteprime/grotta_a_dal_mare.png) | ![](anteprime/grotta_b_dentro.png) | ![](anteprime/grotta_d_nascondiglio.png) | ![](anteprime/grotta_f_cunicolo.png) |

## La spiaggia: animali di mare e palma

Quattro animaletti (le uova sono nella scheda **Gattodoro**, dopo quella della Scimmietta). Non attaccano e non spariscono;
cliccali **a mano vuota** e fanno il loro gesto:

| Animale | Cosa fa | Se lo tocchi |
|---|---|---|
| **Granchio** | cammina di lato, muove gli occhi e ogni tanto pizzica con le chele | alza le chele e le fa schioccare |
| **Aragosta** | cammina, muove le antenne e la coda | sbatte la coda a ventaglio |
| **Paguro** | si porta dietro la conchiglia a chiocciola | si chiude nella conchiglia per 3 secondi (anche se lo colpisci: chiuso, si fa molto meno male) |
| **Cavalluccio marino** | nuota dritto con la pinna che vibra; nasce giallo, arancione, rosa o azzurro | fa una giravolta |

Granchio, aragosta e paguro vanno bene sulla sabbia e anche sul fondo del mare. Il cavalluccio va messo in acqua (fuori
saltella come un pesce, ma non muore).

### La palma a pezzi

I pezzi sono nella scheda **Costruzioni** (senza il mod Lastre verticali: in quella dei pistoni e delle navi).

1. Impila i **Tronchi di palma**, alti quanto vuoi.
2. In punta metti la **Cima di palma**, che ha già 3 noci di cocco appese.
3. Attacca le **Foglie di palma** ai 4 fianchi della cima.

**Tocca la palma 3 volte** (clic destro, o un pugno, su un pezzo qualunque): al terzo tocco cade una **noce di cocco**.
Raccoglila e mangiala tenendo premuto il clic destro lontano dalla palma: vale come una mela, e si mangia anche a pancia
piena. Con un blocco in mano il clic costruisce e non scuote la palma.

**Ogni palma ha solo 3 noci.** Quando sono cadute tutte, al tocco dopo **cade la palma**: si rovescia dalla parte opposta a te e
lascia a terra tutti i suoi pezzi. Raccoglili e rimontala: la cima ha di nuovo 3 noci. Cade solo la palma toccata, non quelle
vicine; i tronchi coricati restano al loro posto.

Ricette: 2 tronchi della giungla in colonna = 4 tronchi di palma; 3 foglie della giungla e sotto un bastone = 4 foglie di
palma; 3 foglie di palma, 3 fave di cacao e sotto un tronco di palma = la cima.

| Gli animali | I cavallucci | La palma | Al terzo tocco | Senza noci cade |
|---|---|---|---|---|
| ![](anteprime/mare_a_in_fila.png) | ![](anteprime/mare_g_cavallucci.png) | ![](anteprime/mare_i_palma.png) | ![](anteprime/mare_l_noce_che_cade.png) | ![](anteprime/mare_n_palma_che_cade.png) |

## Installazione

Serve **Fabric** per Minecraft 26.3:

1. Profilo **fabric-loader-26.3** nel launcher (installato con l'installer ufficiale di Fabric).
2. Nella cartella `%APPDATA%\.minecraft\mods` devono esserci:
   - `superpistoni-1.0.0.jar` (questo mod)
   - `fabric-api-0.166.2+26.3.jar`
   - e, se li vuoi, gli altri mod di questo repository (vedi sotto): `cubodeltempo-1.0.0.jar`, `persiane-1.0.0.jar`,
     `lastreverticali-1.0.0.jar`, `asfalto-1.0.0.jar`, `nuvole-1.0.0.jar`, `arredamento-1.0.0.jar`. Ognuno funziona
     anche da solo.
3. Avvia il launcher, scegli il profilo **fabric-loader-26.3** e gioca.

## Gli altri mod di questo repository

Ognuno ha la sua cartella con un progetto Gradle a parte e crea il suo jar.

Per non riempire l'inventario creativo di pagine, con tutti i mod installati le schede aggiunte sono solo 4:

| Scheda | Cosa c'è |
|---|---|
| **Gattodoro** | uovo, gli altri amici, animali di mare, gadget dello zainetto, Cubo Casa e Cubo Castello, Cubo del Tempo e Cubo del Giorno |
| **Pistoni, ascensore e auto** | pistoni, super colla, ascensore e pezzi della macchina |
| **Costruzioni** | palma a pezzi e noce di cocco, nuvole e colonne greche, asfalto, cartelli, jersey e lampioni, e le 101 lastre verticali |
| **Casa** | mobili, regali e persiane |

Se un mod è installato senza quello che possiede la scheda, i suoi oggetti tornano nella loro scheda di prima.

| Mod | Cartella | Cosa c'è |
|---|---|---|
| **Cubo del Tempo** | [`cubo-del-tempo/`](cubo-del-tempo/README.md) | Cubo del Tempo (sole, pioggia, temporale, neve) e Cubo del Giorno (blocca il sole a mezzogiorno o a mezzanotte). Con Super Pistoni installato stanno nella scheda **Gattodoro**, altrimenti in Redstone |
| **Persiane** | [`persiane/`](persiane/README.md) | Persiane alte 2 blocchi che si aprono come le botole e si appoggiano al muro, in vari colori |
| **Lastre verticali** | [`lastre-verticali/`](lastre-verticali/README.md) | 101 lastre messe in piedi, per muri sottili e stanzette |
| **Asfalto** | [`asfalto/`](asfalto/README.md) | Asfalto pieno, con riga tratteggiata o continua, cartelli stradali, jersey e lampioni |
| **Nuvole** | [`nuvole/`](nuvole/README.md) | Cubo, lastra e scalini di nuvola che restano sospesi in aria (clic destro verso il cielo), colonne greche di marmo (base, fusto, capitello) e trabeazione |
| **Arredamento** | [`arredamento/`](arredamento/README.md) | Scheda "Casa" con 22 mobili (e le persiane, se installate): sedie (ci si siede, accovacciati per alzarti) e tavoli che si uniscono in 4 legni; abat-jour, lampada da terra e lampadario che si accendono col clic o con l'interruttore della luce (accende tutte le lampade entro 8 blocchi); comodino e cassettiera coi cassetti che escono, armadio (54 caselle) e frigorifero che aprono le ante; lavandino della cucina e del bagno (acqua che scorre, riempi secchi e bottiglie); fornello a 4 fuochi con le fiamme azzurre (ci metti le padelle, nelle padelle il cibo crudo, lo accendi e il cibo cotto salta fuori); specchio da muro (i pezzi vicini si uniscono in uno specchio grande) in cui vedi riflessi te stesso e gli animali; water con lo sciacquone (clic da seduto); televisore con 4 canali animati; **pacco regalo** col fiocco (ogni pacco una carta diversa) che col clic destro si apre e lascia mattoncini da costruzione, un orsacchiotto, una bambola, una macchinina, un pappagallo di peluche, le matite colorate o 3 adesivi; la **macchinina** col clic fa "bip bip" e va avanti di un blocco (accovacciato si gira), il **pappagallo** fa il verso, le **matite** stanno nel loro barattolo; i **mattoncini** (4 colori) si impilano, l'orsacchiotto e la bambola si appoggiano dove vuoi e fanno i cuoricini se li coccoli, gli **adesivi** (stella, cuore, arcobaleno, fiore, gattino, faccina) si attaccano su qualunque faccia di qualunque blocco; **pacco di Natale** di cartone alto 3 blocchi con l'etichetta della posta (da Babbo Natale, per te): rompilo e al suo posto c'e' un **albero di Natale** addobbato con palline, lucine che lampeggiano e la stella |

| Cubo del Giorno | Persiane | Lastre verticali |
|---|---|---|
| ![](cubo-del-tempo/anteprime/0008_cubodelgiorno_c_notte.png) | ![](persiane/anteprime/persiane_a_facciata.png) | ![](lastre-verticali/anteprime/0002_lastreverticali_c_stanzetta.png) |

| Asfalto | Nuvole |
|---|---|
| ![](asfalto/anteprime/0000_asfalto_a_incrocio.png) | ![](nuvole/anteprime/0002_nuvole_c_isola.png) |

| Arredamento: la casa | Fornello con le padelle | Specchio | Armadio aperto |
|---|---|---|---|
| ![](arredamento/anteprime/0003_arredamento_d_panoramica.png) | ![](arredamento/anteprime/0005_arredamento_m_fornello.png) | ![](arredamento/anteprime/0007_arredamento_n_specchio.png) | ![](arredamento/anteprime/0009_arredamento_k_armadio_comodino.png) |

| Regali | Giocattoli e adesivi | Pacco di Natale aperto | Alberi di notte |
|---|---|---|---|
| ![](arredamento/anteprime/0013_arredamento_t_regali.png) | ![](arredamento/anteprime/0014_arredamento_u_giocattoli.png) | ![](arredamento/anteprime/0016_arredamento_w_due_alberi.png) | ![](arredamento/anteprime/0017_arredamento_x_alberi_di_notte.png) |

## Per sviluppatori

Richiede JDK 25.

```bash
./gradlew build             # crea build/libs/superpistoni-1.0.0.jar
./gradlew runGameTest       # 96 test automatici in un server Minecraft
./gradlew runClientGameTest # test visivo: apre il gioco e salva degli screenshot
./gradlew runClient         # avvia il gioco con il mod per provarlo
```

Le texture sono generate da `tools/GenTextures.java` partendo da quelle del pistone vanilla.
Quelle di Gattodoro (modello 64x64, espressioni, guscio da colorare, parti luminose e uovo) da `tools/GenRotellino.java`, quelle dei gadget da `tools/GenGadget.java`:

```bash
java tools/GenRotellino.java src/main/resources/assets/superpistoni/textures
java tools/GenGadget.java src/main/resources/assets/superpistoni/textures
```

Il codice Java è nel package `it.finello76.minecraft.addon`; l'id del mod resta `superpistoni`, così i mondi già salvati
continuano a riconoscere blocchi e gadget.

Gli zip per [pixepoly.com/minecraft](https://pixepoly.com/minecraft/) si rifanno con
`powershell -ExecutionPolicy Bypass -File pixepoly-minecraft\make-zip.ps1` (dopo `gradlew build` in ogni mod);
in [`pixepoly-minecraft/`](pixepoly-minecraft/SEO.md) ci sono anche i tag SEO della pagina.

---

Mod non ufficiale. NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.
