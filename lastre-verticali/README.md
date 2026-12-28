# Lastre verticali — mod per Minecraft Java 26.3 (Fabric)

Le lastre di Minecraft, ma **in piedi**: mezzo blocco verticale appoggiato su un lato, per rivestire i muri, fare
pareti sottili, stanzette e tramezzi. Ci sono **101 materiali**, e come con le lastre normali due lastre nello stesso
blocco fanno un blocco intero.

Le trovi nell'inventario creativo, scheda **Costruzioni** (la porta questo mod: se installi anche Asfalto e Nuvole,
i loro blocchi finiscono nella stessa scheda), oppure cerca "lastra verticale".

## I materiali

Ogni lastra prende da un blocco di Minecraft la texture, la durezza, il suono e l'attrezzo giusto per romperla.

- **Legni** (12): quercia, abete, betulla, giungla, acacia, quercia scura, mangrovia, ciliegio, quercia pallida,
  bambù, cremisi e distorto. Bruciano come il legno.
- **Pietre**: pietra, pietrisco (anche muschioso), pietra liscia, mattoni di pietra (anche muschiosi), granito,
  diorite e andesite (anche levigati), ardesia profonda (pietrisco, levigata, mattoni, piastrelle), tufo (anche
  levigato e a mattoni), mattoni, mattoni di fango, mattoni di resina, arenaria e arenaria rossa (normale, intagliata,
  liscia), prismarino (anche a mattoni e scuro), mattoni del Nether (anche rossi), pietra nera (anche levigata e a
  mattoni), mattoni di pietra dell'End, purpur, quarzo e quarzo liscio.
- **Calcestruzzo** in tutti i 16 colori.
- **Lana** in tutti i 16 colori. Brucia come la lana.
- **Terracotta**: quella normale e i 16 colori.

## Come si mettono

- **Sul fianco di un blocco**: la lastra si appoggia a quel blocco. È il modo più comodo per rivestire un muro.
- **Sopra o sotto un blocco**: la lastra va verso il bordo più vicino al punto che hai cliccato; cliccando proprio al
  centro va sul lato lontano da te.
- **Seconda lastra nello stesso blocco**: clicca la faccia interna della lastra (o la metà vuota del blocco) con la
  stessa lastra in mano e diventano un blocco intero.
- Una lastra singola si può mettere nell'acqua e trattiene l'acqua, come le lastre normali.

## Cubi cavi per l'albero nascosto

Un cubo da un blocco solo, **vuoto dentro** e aperto sopra e sotto, con pareti di 2 pixel: ci stai dentro. Impilandoli viene
un tronco (o un camino) cavo, senza il trucco delle botole e delle porte. Visti dall'alto:

```
  chiuso        con entrata
   XXX             XXX
   X X             X
   XXX             XXX
```

- **Tronco cavo di quercia**, **Cubo cavo di mattoni**, **di lana bianca** e **di lana rossa**: chiusi sui quattro lati.
- **... con entrata**: manca un lato, quello verso di te quando lo piazzi. Per entrare in piedi mettine **due**, uno sull'altro.
- **La porta**: con due cubi con entrata uno sull'altro, clicca il buco con una **porta di legno** qualsiasi (tutte e 13):
  si attacca proprio lì, chiude il tronco e si apre e si chiude con un clic, da fuori e da dentro. Se rompi uno dei due
  cubi la porta cade a terra.
- Dentro non c'è scala: si cade giù. Si può però riempire d'acqua col secchio.
- Da fuori si impilano cliccando sopra, come un blocco normale; chi è dentro può scavare il blocco sotto i piedi.
- Le foglie vicino al tronco cavo non cadono.
- La lana brucia come la lana normale: attenti al fuoco.
- Ricette: 4 tronchi di quercia (o 4 blocchi di mattoni, o 4 lane bianche o rosse) a rombo fanno 4 cubi chiusi; un cubo chiuso da solo nel banco
  diventa con entrata, e viceversa.

![](anteprime/0004_lastreverticali_e_albero_nascosto.png)

![](anteprime/0007_lastreverticali_cubi_cavi_lana.png)

| Porta chiusa | Porta aperta |
|---|---|
| ![](anteprime/0005_lastreverticali_porta_chiusa.png) | ![](anteprime/0006_lastreverticali_porta_aperta.png) |

## Ricette

Lo stesso schema per tutti i 101 materiali:

| Ricetta | Risultato |
|---|---|
| 3 blocchi del materiale **in colonna** (per esempio 3 assi di quercia, 3 mattoni, 3 lane bianche) | 6 lastre verticali |
| **Tagliapietre**: 1 blocco del materiale (pietre, mattoni, calcestruzzo e terracotta) | 2 lastre verticali |
| 1 lastra normale di Minecraft (senza forma), per i 52 materiali che ce l'hanno | 1 lastra verticale |
| 1 lastra verticale (senza forma), per gli stessi 52 materiali | 1 lastra normale |

Così con le lastre normali si passa avanti e indietro: la lastra verticale si rimette orizzontale nel banco da lavoro.

## Installazione

Nella cartella `%APPDATA%\.minecraft\mods`, insieme a `fabric-api-0.166.2+26.3.jar`, metti
`lastreverticali-1.0.0.jar` e avvia il profilo **fabric-loader-26.3**. Il mod funziona anche da solo, senza gli altri
di questo repository.

Tutta la collezione è presentata su <https://pixepoly.com/minecraft/>.

## Per sviluppatori

Richiede JDK 25.

```bash
./gradlew build             # crea build/libs/lastreverticali-1.0.0.jar
./gradlew runGameTest       # test automatici in un server Minecraft
./gradlew runClientGameTest # apre il gioco e salva degli screenshot
```

Stati, modelli, oggetti, loot table, ricette, tag, nomi e la classe `Materiali.java` sono generati da
`tools/GenLastre.java` (le texture sono quelle di Minecraft, niente immagini nuove). Per aggiungere un materiale si
cambia la tabella nel generatore e lo si rilancia:

```bash
java tools/GenLastre.java <jar client di Minecraft> <en_us.json> <it_it.json>
```

Il jar serve a controllare che texture e modelli esistano; i due file di lingua danno i nomi giusti dei blocchi.

Le anteprime sono in `anteprime/`:

| Muro rivestito | Stanzetta |
|---|---|
| ![](anteprime/0000_lastreverticali_a_muro.png) | ![](anteprime/0002_lastreverticali_c_stanzetta.png) |

Mod non ufficiale. NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.
