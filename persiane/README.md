# Persiane — mod per Minecraft Java 26.3 (Fabric)

Persiane alte **due blocchi** da appendere fuori dalle finestre. Col tasto destro si aprono e si chiudono come le
botole: da chiuse coprono la finestra, da aperte si ribaltano sul cardine e restano piatte contro il muro accanto,
come le persiane vere. Le stecche sono inclinate in 3D e da dentro casa, a persiane chiuse, passa un po' di luce.

Le trovi nell'inventario creativo, scheda **Blocchi da costruzione**, subito dopo la botola di quercia
(oppure cerca "persiana").

| Blocco | Ricetta (senza forma) |
|---|---|
| **Persiana verde** | 2 botole di legno qualsiasi + colorante verde → 2 persiane |
| **Persiana marrone** | 2 botole di legno qualsiasi + colorante marrone → 2 persiane |
| **Persiana bianca** | 2 botole di legno qualsiasi + colorante bianco → 2 persiane |

## Come si mettono

- **Sul vetro della finestra** (finestra alta 2 con vetri o lastre di vetro): clicca sul vetro, la persiana si appende
  davanti chiusa. I cardini vanno da soli dalla parte dove c'è muro libero su cui aprirsi.
- **Finestra larga 2**: metti una persiana per colonna. La seconda prende i cardini dall'altra parte e diventano una
  persiana a **due ante**: un clic le apre e le chiude tutte e due. Accovacciato se ne muove una sola.
- **Sul muro accanto alla finestra**: la persiana viene messa già aperta, e cliccandola si chiude sulla finestra.
- **Nel buco della finestra senza vetro**: clicca il fondo del buco. La persiana si incastra a filo del muro
  (dalla parte da cui la metti) e aprendosi va piatta sul muro di fianco.
- Se la persiana non avrebbe posto per aprirsi, non si mette e compare un avviso.

## Redstone e pulsanti

Oltre che a mano, le persiane si aprono con la redstone:

- **Pulsante**: un colpo apre, un altro colpo chiude.
- **Leva** (o sensore di luce diurna, o qualsiasi segnale che resta acceso più di 2 secondi): accesa = aperta,
  spenta = chiusa. Col sensore di luce diurna le persiane si aprono la mattina e si chiudono la sera.
- Il pulsante o la leva vanno vicino alla persiana, chiusa o aperta: anche **dentro casa**, sul muro accanto alla
  finestra o sotto la finestra. Con le persiane a due ante basta un pulsante per tutte e due.

Accanto alla finestra serve spazio libero (aria, erba, neve...) per la persiana aperta: se c'è qualcosa in mezzo,
per esempio una torcia sul muro, la persiana non si apre e lo dice.
Se rompi una persiana ti ridà l'oggetto, una volta sola. Si rompe prima con l'ascia, brucia come il legno e se un
pistone la spinge si stacca.

## Installazione

Nella cartella `%APPDATA%\.minecraft\mods`, insieme a `fabric-api-0.166.2+26.3.jar`, metti `persiane-1.0.0.jar`
e avvia il profilo **fabric-loader-26.3**.

## Per sviluppatori

Richiede JDK 25.

```bash
./gradlew build             # crea build/libs/persiane-1.0.0.jar (e fa girare i test automatici)
./gradlew runGameTest       # test automatici in un server Minecraft
./gradlew runClientGameTest # apre il gioco, costruisce una facciata e salva gli screenshot
```

Texture, modelli, blockstate, ricette e loot table sono generati da `tools/GenPersiane.java`:

```bash
java tools/GenPersiane.java src/main/resources
```

Le anteprime sono in `anteprime/`.
