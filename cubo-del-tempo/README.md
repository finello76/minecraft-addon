# Cubo del Tempo — mod per Minecraft Java 26.3 (Fabric)

Due cubi di vetro per comandare il cielo. Il **Cubo del Tempo** mostra che tempo fa nel mondo e lo cambia col tasto
destro: sole, pioggia, temporale e neve, anche in pianura. Il **Cubo del Giorno** ferma il sole: finché è nel mondo è
sempre giorno (o sempre notte, se lo premi), e quando lo togli torna l'ora di prima.

Con [Super Pistoni](../README.md) installato i due cubi stanno nella scheda **Gattodoro** dell'inventario creativo,
insieme ai gadget di Gattodoro. Da solo, il mod li mette nella scheda **Redstone**, subito dopo il sensore di luce
diurna (oppure cerca "cubo").

| Blocco | Ricetta |
|---|---|
| **Cubo del Tempo** | vetro ai lati (6), in colonna al centro: palla di neve, sensore di luce diurna, secchio d'acqua |
| **Cubo del Giorno** | vetro ai lati (6), in colonna al centro: pietra luminosa, orologio, sensore di luce diurna |

## Cubo del Tempo

- Il cubo **mostra il tempo che fa** con un disegno animato: sole, luna (di notte, col sereno), pioggia, temporale o
  neve. Ogni mezzo secondo ricontrolla il cielo, così se il tempo cambia da solo il cubo si aggiorna.
- **Tasto destro**: cambia il tempo di tutto il mondo, in giro: sole → pioggia → temporale → neve → sole.
  Il cambio fa un suono e una spruzzata di particelle; poi, come col comando `/weather`, dopo un po' il tempo cambia
  da solo.
- **Neve ovunque**: scegliendo la neve nevica in tutti i biomi dove può piovere, anche in pianura (i deserti e le
  savane restano asciutti). Quando smette di nevicare, la neve posata nei biomi caldi si scioglie al sole, uno strato
  alla volta, di giorno e all'aperto; nei biomi freddi e sotto un tetto resta. Se esci dal mondo mentre nevica,
  quando rientri nevica ancora.
- Intorno al cubo girano le particelle del tempo che fa (fiocchi, gocce, scintille, lucciole). Col sole fa luce,
  con la luna un po' meno.
- **Comparatore**: attaccato al cubo dà un segnale da 1 a 5: 1 sole, 2 notte serena, 3 pioggia, 4 temporale, 5 neve.

## Cubo del Giorno

- **Mettilo** e il sole corre veloce fino a **mezzogiorno** (in 3 secondi, per la strada più corta: se lo metti di
  pomeriggio il sole torna indietro) e lì si ferma.
- **Tasto destro**: diventa **notte** (il sole tramonta veloce) e resta notte finché non lo premi di nuovo; un altro
  clic fa tornare il giorno con l'alba. Il cubo suona come una campana e fa scintille dorate di giorno, lucciole e
  stelline di notte.
- Finché c'è il cubo l'ora non si muove: se qualcuno la cambia (letto, `/time`) torna subito com'era.
- Con più cubi nel mondo comandano tutti insieme: conta quando togli **l'ultimo**. Allora l'orologio torna all'ora
  che c'era prima di mettere il primo cubo e riparte come prima (anche se era in pausa o andava a un'altra
  velocità).
- I pistoni non lo spostano.

## Installazione

Nella cartella `%APPDATA%\.minecraft\mods`, insieme a `fabric-api-0.166.2+26.3.jar`, metti `cubodeltempo-1.0.0.jar`
e avvia il profilo **fabric-loader-26.3**. Il mod funziona anche da solo, senza gli altri di questo repository.

Tutta la collezione è presentata su <https://pixepoly.com/minecraft/>.

## Per sviluppatori

Richiede JDK 25.

```bash
./gradlew build             # crea build/libs/cubodeltempo-1.0.0.jar
./gradlew runGameTest       # test automatici in un server Minecraft
./gradlew runClientGameTest # apre il gioco e salva degli screenshot
```

Le texture animate del Cubo del Tempo (una striscia di fotogrammi per ogni tempo, con il suo `.mcmeta`) e l'icona del
mod sono generate da `tools/GenTextureMeteo.java`:

```bash
java tools/GenTextureMeteo.java src/main/resources/assets/cubodeltempo
```

Le anteprime sono in `anteprime/`:

| Prima del tramonto | Sempre giorno | Sempre notte |
|---|---|---|
| ![](anteprime/0006_cubodelgiorno_a_prima_tramonto.png) | ![](anteprime/0007_cubodelgiorno_b_giorno.png) | ![](anteprime/0008_cubodelgiorno_c_notte.png) |

Mod non ufficiale. NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.
