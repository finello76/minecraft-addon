# Asfalto — mod per Minecraft Java 26.3 (Fabric)

Tutto per fare le strade: cubi di **asfalto** (pieno, con la riga bianca tratteggiata o continua), **cartelli
stradali**, **jersey** spartitraffico e **lampioni** che si accendono da soli quando fa buio.

Con [Lastre verticali](../lastre-verticali/README.md) installato i blocchi stanno in cima alla scheda **Costruzioni**
dell'inventario creativo. Da solo, il mod ha una scheda tutta sua, **Strade**.

| Blocco | Ricetta |
|---|---|
| **Asfalto** | 2 ghiaia + 2 carbone a scacchiera (2x2) → 4 asfalto |
| **Asfalto con riga continua** | 3 coloranti bianchi sopra 3 asfalto → 3 |
| **Asfalto con riga tratteggiata** | 2 coloranti bianchi (ai lati, col buco in mezzo) sopra 3 asfalto → 3 |
| **Cartello curva pericolosa** | in colonna: colorante rosso, lingotto di ferro, bastone |
| **Cartello divieto di accesso** | rosso, bianco, rosso in alto; sotto in colonna lingotto di ferro e bastone |
| **Cartello parcheggio** | in colonna: colorante blu, lingotto di ferro, bastone |
| **Cartello senso unico** | blu, bianco, blu in alto; sotto in colonna lingotto di ferro e bastone |
| **Jersey di cemento** | 4 pietre lisce (1 sopra, 3 sotto) → 4 jersey |
| **Jersey rosso** | 4 calcestruzzi rossi (1 sopra, 3 sotto) → 4 jersey |
| **Jersey bianco** | 4 calcestruzzi bianchi (1 sopra, 3 sotto) → 4 jersey |
| **Lampione** | 3 lingotti di ferro in colonna, con la pietra luminosa accanto a quello in alto |

## Asfalto

- L'asfalto è duro come la pietra e va rotto col **piccone**, se no non lascia niente.
- Nei cubi con la riga, la riga segue la **direzione in cui guardi** quando lo piazzi: camminando lungo la strada che
  stai costruendo la riga viene dritta.

## Cartelli stradali

- Sono alti **2 blocchi**: il palo sotto e il cartello sopra. Il disegno guarda verso chi lo mette.
- **Curva pericolosa** e **senso unico** col **tasto destro** girano il disegno: la curva o la freccia passa da
  sinistra a destra e viceversa.
- Rompendo una metà sparisce tutto il cartello. I pistoni non lo spostano.

## Jersey

Gli spartitraffico, larghi in basso e stretti in alto, alti poco meno di un blocco come quelli veri. Come le righe
dell'asfalto si allungano nella direzione in cui guardi, così tanti jersey in fila fanno un muretto continuo. Quello
grigio è di cemento (serve il piccone), il rosso e il bianco sono di plastica.

## Lampione

- È alto **4 blocchi** (base, due pezzi di palo e la testa col braccio e la lampada) e si mette tutto con un clic:
  sopra servono 3 blocchi liberi. Il braccio va verso chi lo mette, così la lampada sta sopra la strada.
- Ogni 2 secondi la testa controlla se fuori è **buio** (notte o temporale) e si accende, con luce piena; quando torna
  il giorno si spegne.
- Rompendo un pezzo qualsiasi sparisce tutto il lampione e ne cade uno solo. I pistoni non lo spostano.

## Installazione

Nella cartella `%APPDATA%\.minecraft\mods`, insieme a `fabric-api-0.166.2+26.3.jar`, metti `asfalto-1.0.0.jar`
e avvia il profilo **fabric-loader-26.3**. Il mod funziona anche da solo, senza gli altri di questo repository.

Tutta la collezione è presentata su <https://pixepoly.com/minecraft/>.

## Per sviluppatori

Richiede JDK 25.

```bash
./gradlew build             # crea build/libs/asfalto-1.0.0.jar
./gradlew runGameTest       # test automatici in un server Minecraft
./gradlew runClientGameTest # apre il gioco e salva degli screenshot
```

Texture, stati, modelli, oggetti, loot table, ricette e il tag del piccone sono generati da `tools/GenAsfalto.java`:

```bash
java tools/GenAsfalto.java
```

Le anteprime sono in `anteprime/`:

| Incrocio | Cartelli | Jersey | Di notte |
|---|---|---|---|
| ![](anteprime/0000_asfalto_a_incrocio.png) | ![](anteprime/0003_asfalto_d_cartelli.png) | ![](anteprime/0004_asfalto_e_jersey.png) | ![](anteprime/0005_asfalto_f_notte.png) |

Mod non ufficiale. NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.
