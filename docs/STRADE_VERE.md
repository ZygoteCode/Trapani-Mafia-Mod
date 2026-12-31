# Strade vere (fase 32-bis)

Da [studi/NAPULICRAFT.md](studi/NAPULICRAFT.md): [NC2-12], [NC2-13], [NC2-14], [NC2-15], [NC2-23], [NC2-29]. Tocca il disegno di tutto il mondo: perciò muri e salite partono **in prova**, su un tratto solo, e si allargano quando il proprietario li ha visti nel gioco. Visto nel gioco il 30 e 31 dicembre 2026, sul tratto in prova e con `tutto`: le facciate stanno in fila, le piazze in pendenza sono un piano solo. Lo stesso posto prima e dopo, a Marsala, Pantelleria, Partanna e in piazza Garibaldi: [le fotografie](../reports/strade-vere/prima-e-dopo.jpg). Le buche a triangolo agli angoli non ci sono più, e i lampioni in salita poggiano su uno zoccolo (`VentaglioTest`; un mondo già cominciato li ha dove la città è ancora da costruire). **Con `tutto` restano da limare**: accanto ai portoni il pianterreno resta a scalini, sotto un piano di sopra dritto; e nei pezzi di mondo nuovi una decina di prove sui posti lungo i muri chiede di cercarli di nuovo.

## Che cosa si vede

Le figure: [i muri](../reports/strade-vere/muri.jpg), [la salita e i materiali](../reports/strade-vere/salita.jpg).

| | dove, alla partenza | come si allarga |
|---|---|---|
| I muri storti corrono dritti sulla loro linea vera | le case del Corso Vittorio Emanuele tra la Cattedrale e il mare | `graphics.trueWalls: "tutto"` |
| Le vie in salita sono salite, non scalette | una via sotto Erice, intorno a (3812, 10) | `graphics.trueSlopes: "tutto"` |
| I mezzi puntano il muso in su, e chi c'è sopra con loro | dappertutto | sempre |
| Intonaci, tufo, asfalto e pavimenti con un disegno largo quattro metri | dappertutto | `graphics.wideMaterials: false` per tornare a com'era |

`trueWalls` e `trueSlopes` valgono `"no"`, `"prova"`, `"tutto"`, in `config/trapani-mafia.json`. Decide il server e lo dice agli schermi (`MuriVeri`): da una parte e dall'altra si deve sbattere nello stesso muro. Con `"no"` nella propria configurazione uno spegne solo il disegno.

**Per guardare nel gioco** c'è un comando, che cambia le cose mentre si guarda:

| comando | che cosa fa |
|---|---|
| `/trapani disegno guarda muri` · `guarda salita` | porta dove si vede la prova |
| `/trapani disegno muri no\|prova\|tutto` | i muri com'erano, in prova, dappertutto |
| `/trapani disegno salite no\|prova\|tutto` | lo stesso per le vie in salita |
| `/trapani disegno materiali larghi\|piccoli` | il disegno largo quattro metri, o quello di prima |

Nel proprio mondo lo usa chi gioca; su un server chi lo amministra. Con `muri tutto` i cunei ai capi delle facciate nascono solo nei pezzi di mondo nuovi: in quelli già visti qualche scalino resta, al pianterreno. Vale anche per la prova: in un mondo dove il Corso è già stato visitato, `/trapani rifinisci 4` lo rifà dove nessuno ha toccato niente (serve chi amministra, cioè i comandi accesi).

## Il muro sulla sua linea vera [NC2-12]

I blocchi del mondo restano dove sono. Cambia come si disegnano.

- **La linea** (`world/gen/Fronts`): ogni colonna di un fronte sa dove passa il lato vero della casa, al principio e alla fine. La linea sta davanti agli scalini della griglia, mai dietro: così due case in fila stanno su un piano solo. Sotto un quinto di blocco a blocco (undici gradi) il muro è dritto per la griglia e resta com'è.
- **La piega** (`world/gen/Pieghe`, pura): per ogni blocco dice dove finiscono i quattro angoli della sua cella. Il muro si ingrossa fino alla linea, la finestra va in fuori con il muro, quello che pende (pluviali, lesene, targhe, balconi, insegne) gira con lui, i cunei spariscono. Agli spigoli della casa le due linee si incontrano; la cornice gira l'angolo con un taglio.
- **Dove non si sposta niente**: davanti alle porte e alle finestre del pianterreno, che restano rientrate; nei vicoli sotto i quattro blocchi fino all'altezza della testa; dove c'è un'impalcatura o qualcosa messo da un giocatore. Un blocco tolto o cambiato spegne la linea in quel metro.
- **Si sbatte dove si vede** (`Pieghe.urto`): cunei, pluviali, lesene, targhe, solette e ringhiere hanno il corpo dove sono disegnati. Chi si affaccia sta sul suo balcone, il panaro scende dalla ringhiera giusta.
- **La luce** (`MuriSbiechi.Luce`): quattro sguardi nell'aria davanti al muro, non nelle celle della griglia; altrimenti gli scalini che non ci sono più farebbero ancora ombra.
- **Cunei nuovi**: nelle case della prova anche il primo e l'ultimo scalino di ogni facciata hanno il loro cuneo, nei pezzi di mondo nuovi. Altrove la città è, blocco per blocco, quella di prima.
- **Quanto costa**: 0,31 millesimi di secondo per una sezione piena di muri storti, per sapere che cosa si sposta. Il tempo di costruzione delle sezioni nel gioco lo scrive l'autotest («walls on their true line»).
- I monumenti hanno piante loro e restano sulla griglia.

`PiegheTest`: un muro solo da un capo all'altro (4.270 giunti), nessuna cella rovesciata, nessun buco nel corpo del muro, la linea che si spegne con un blocco mancante, la gente al centro del proprio balcone. `CuneiTest`.

## La strada che sale davvero [NC2-13]

Dove una via sale, il generatore posa pezzi alti quattro, otto e dodici pixel. `world/Pendio` (pura) dà a ogni pavimento quattro angoli: ogni angolo è alto quanto la media dei pavimenti che ha intorno, ma solo di quelli che si raggiungono a piedi l'uno dall'altro. Così un muro di sostegno resta un muro e un cordolo resta un cordolo. Nessun pavimento si sposta più di mezzo blocco.

- La stessa altezza la usano chi disegna (`Pendii`), chi cammina (il corpo dei pezzi, a strisce di un quarto di blocco) e le ruote (`CityTerrain.surfaceY`). La vernice si inclina con l'asfalto.
- Restano a gradini le scale, i ciottoli e i riquadri di Erice.
- Misura sulla via di prova: camminando a passi di cinque centimetri il salto più grande è di 1,7 centimetri; sui blocchi era di un quarto di metro. Restano sei gradini interi, dove il generatore non ha messo la rampa.

`PendioTest`: 9.447 giunti con la stessa altezza da una parte e dall'altra, 79 gradini rimasti negli angoli più ripidi, muri, cordoli e ciottoli al loro posto.

**Quello che non fa.** La pendenza segue i pezzi posati: in una via che sale poco si alternano un tratto in piano e una rampa di quattro blocchi. Per averla continua bisognerebbe spostare anche tutto quello che sta sulla strada (lampioni, panchine, porte): è un'altra prova, da decidere dopo aver visto questa.

## I mezzi inclinati [NC2-14]

`Assetto` (core client), nato per i corazzati della fase 28, ora è di tutti: automobili, autobus, Ape, trattori, furgoni e camion. Sente il suolo sotto le quattro ruote, inclina il muso fino a 0,6 radianti e il fianco fino a 0,4, piano piano. Due ruote sul marciapiede e la macchina pende. Scooter e bici non pendono di lato: stanno su da soli. Chi c'è sopra gira con il mezzo; fari, frecce, numeri e insegne pure. Un'auto caricata su un camion o su una nave resta com'è. `AssettoTest`: piano, salita, dosso, cordolo.

## Materiali larghi quattro metri [NC2-15]

`tools/gen_materiali_larghi.py` disegna ventitré materiali di 64×64 pixel, sempre sedici per blocco: sette intonaci, l'intonaco scrostato, tre graffiati, tufo, asfalto, battuto, cemento, lastre, basole, marciapiedi, autobloccanti, ciottoli. Macchie larghe, mai puntini. Quello che l'occhio riconoscerebbe (una crepa, una colatura, una toppa) sta in un riquadro ogni cinque. Il colore medio è quello di prima.

I modelli non cambiano. Dove una faccia porta il disegno piccolo, `world/client/Larghi` le dà il sedicesimo del disegno largo che tocca a quel posto. Accanto a un blocco c'è sempre il pezzo dopo, anche dove il muro sale la griglia a scatti. `LarghiTest`: bordi che combaciano, stesso pezzo nello stesso posto.

## La prova di camminata [NC2-23]

`CamminataTest` costruisce un quartiere e ci cammina dentro con le regole di chi gioca: un gradino o un salto di un blocco e un quarto, la testa libera, le scale a pioli. Parte dalla mezzeria delle vie, apre le porte, e conta quante case si salgono fino all'ultimo piano, quante ali restano chiuse, quante botteghe si raggiungono fino al banco. Un quartiere per ogni età di Trapani (centro storico, Ottocento, condomini, Casa Santa, Erice) e quattro paesi; con `TRAPANI_CAMMINATA=tutte` tutti i venticinque comuni, e l'elenco di quello che manca va in [`reports/camminata`](../reports/camminata).

Esito del 28 dicembre 2026, su ventisette quartieri con case (nelle piazze di Favignana e Pantelleria la mappa non ha case con le stanze): **1.066 case, 1.048 si salgono fino all'ultimo piano** (98 su cento); **venticinque botteghe su venticinque fino al banco**. Diciotto case no: otto perché non si entra, quattro delle quali a Erice con la porta su un cortile chiuso; dieci perché la scala non arriva in cima, quasi tutte a Campobello e Castelvetrano. In più una su dieci delle ali secondarie, le parti di una casa senza porta propria, resta chiusa. Sono tutte nell'elenco, una per una: da correggere quando si rimette mano al generatore.

## Il cambio d'era [NC2-29]

La mod si ricorda anche di cose posate per terra: un mastello, una toppa, un avviso di lutto su un muro. Finché i pezzi di mondo dove stanno ci sono, ci sono anche loro, e l'elenco serve a toglierli: non si tocca niente. Quando invece il terreno della città viene buttato e rifatto da capo, quei posti non vogliono dire più nulla. Casa, soldi, amici, carriera sì.

- **L'elenco** (`sessione/salvati.txt`): tutto quello che la mod salva, 279 voci, ognuna `luogo`, `casa` o `persona`. Prima, per saperlo, bisognava leggere tutto il codice. `SalvatiTest` non lascia aggiungere niente senza dirlo.
- **I luoghi** si dichiarano nel codice (`Era.luogo`): sono diciotto. Di sette si toglie solo il posto e resta il resto: il comitato antiracket tiene i suoi negozi, non i volantini attaccati.
- **Quando si azzerano**: all'apertura di un mondo in cui la cartella della città (`dimensions/trapani_mafia/trapani/region`) non ha più nessun pezzo, perché qualcuno l'ha tolta per rifarla con la mappa di oggi. Con quella cartella se ne va anche quello che i giocatori hanno costruito e arredato in città: chi la toglie la tenga da parte. Si azzerano solo i luoghi; chi rientra se lo sente dire in una riga, e se il terreno è salito sopra la sua testa viene messo in piedi lì accanto.
- **La copia**: prima di azzerare, e ogni volta che la mod ha spostato il terreno o le case della sua mappa (`Era.ADESSO` sale di uno), i file dei giocatori e i registri si copiano in `<mondo>/trapani_mafia/ere/`. Il segno «fatto» si scrive per ultimo. Senza copia non si tocca niente.
- **Se va via la luce** a metà della copia, alla riapertura si ricomincia da capo; se il segno c'è, non si rifà.
- **Chi rifà la mappa** se ne accorge: `EraTest` confronta la firma dei file del terreno e chiede se è cambiata l'era.
- I pezzi vecchi si portano alla città di oggi, dove nessuno ha toccato niente, con `/trapani rifinisci` ([CITY_GENERATION.md](CITY_GENERATION.md)).

## Che cosa resta

- Guardare tutto nel gioco. Prima di tutto: la luce sui muri spostati di sera, le scritte sulle insegne, chi si affaccia ai balconi, chi guida sulla via in salita.
- Decidere se allargare muri e salite. Con `tutto` conviene rifare le ricerche dei posti lungo i muri (`TRAPANI_GIORNATE` e simili): i cunei nuovi ai capi delle facciate ne occupano qualcuno. Nella prova larga, con i cunei dappertutto, dieci prove su duemila si lamentavano: officine, sedi e panchine da spostare di un passo in dieci paesi.
- I monumenti con le facciate storte (Via Garibaldi), che oggi restano a scalini accanto a case dritte.
- I quadri e le cornici che un giocatore appende fuori, su un muro della prova, finiscono dietro il muro disegnato.
