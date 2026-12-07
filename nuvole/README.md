# Nuvole — mod per Minecraft Java 26.3 (Fabric)

Il **cubo delle nuvole**: non ha bisogno di appoggiarsi a niente, compare davanti a te e resta sospeso in aria, così
puoi costruire castelli e templi fra le nuvole. Con la **lastra** e gli **scalini di nuvola**, e i pezzi di **marmo**
per le colonne dei templi greci: base, fusto, capitello e la trabeazione da metterci sopra.

Con [Lastre verticali](../lastre-verticali/README.md) installato i blocchi stanno in cima alla scheda **Costruzioni**
dell'inventario creativo. Da solo, il mod ha una scheda tutta sua, **Nuvole**.

| Blocco | Ricetta | Tagliapietre |
|---|---|---|
| **Cubo delle nuvole** | lana bianca, piuma, lana bianca in fila → 3 nuvole | |
| **Lastra di nuvola** | 3 cubi delle nuvole in fila → 6 lastre | |
| **Scalini di nuvola** | 6 cubi delle nuvole a scala → 4 scalini | |
| **Base di colonna** | pilastro di quarzo sopra 3 lastre di quarzo → 2 basi | 1 blocco di quarzo → 1 |
| **Fusto di colonna** | 2 pilastri di quarzo uno sopra l'altro → 2 fusti | 1 blocco di quarzo → 1 |
| **Capitello** | 3 lastre di quarzo sopra un pilastro di quarzo → 2 capitelli | 1 blocco di quarzo → 1 |
| **Trabeazione** | 3 lastre di quarzo sopra 3 blocchi di quarzo → 3 | 1 blocco di quarzo → 1 |
| **Blocco di marmo** | 8 blocchi di quarzo intorno a un colorante bianco → 8 | 1 blocco di quarzo → 1 |

## Le nuvole

- **Tasto destro nel vuoto**: la nuvola compare **3 blocchi davanti ai tuoi occhi**, nella direzione in cui guardi,
  e resta sospesa lì, anche se intorno non c'è niente.
- **Tasto destro su un blocco**: si mette come un blocco normale.
- Vale per tutti e tre i pezzi: cubo, lastra e scalini (gli scalini servono anche per il tetto a punta dei templi).
- Sono **morbide**: cadendoci sopra non ti fai male. Si rompono subito anche a mani nude, come la lana.
- Ogni tanto dai lati scoperti si stacca piano piano un ciuffetto di nuvola, così sembra che fluttuino.

## Le colonne greche

Una colonna si fa impilando: una **base** (plinto quadrato e anello rotondo), tanti **fusti** rotondi con le
scanalature, e in cima il **capitello** con le volute. Sopra i capitelli va la **trabeazione**, con la cornice, la
fascia con la greca e i dentelli. Il **blocco di marmo** è lo stesso marmo liscio, senza greca, per muri e
riempimenti. I pezzi di marmo sono duri come il quarzo: serve il piccone.

## Installazione

Nella cartella `%APPDATA%\.minecraft\mods`, insieme a `fabric-api-0.166.2+26.3.jar`, metti `nuvole-1.0.0.jar`
e avvia il profilo **fabric-loader-26.3**. Il mod funziona anche da solo, senza gli altri di questo repository.

Tutta la collezione è presentata su <https://pixepoly.com/minecraft/>.

## Per sviluppatori

Richiede JDK 25.

```bash
./gradlew build             # crea build/libs/nuvole-1.0.0.jar
./gradlew runGameTest       # test automatici in un server Minecraft
./gradlew runClientGameTest # apre il gioco e salva degli screenshot
```

Texture, stati, modelli, oggetti, loot table e ricette sono generati da `tools/GenNuvole.java` (le forme delle
colonne in `ColonnaBlock.java` corrispondono ai modelli del generatore: se cambi uno, cambia anche l'altro):

```bash
java tools/GenNuvole.java
```

Le anteprime sono in `anteprime/`:

| Clic nel vuoto | Isola volante | Tempio | Castello |
|---|---|---|---|
| ![](anteprime/0000_nuvole_a_clic_nel_vuoto.png) | ![](anteprime/0002_nuvole_c_isola.png) | ![](anteprime/0003_nuvole_d_tempio.png) | ![](anteprime/0005_nuvole_f_castello.png) |

Mod non ufficiale. NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.
