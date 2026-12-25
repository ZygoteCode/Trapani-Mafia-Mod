# Vigili del fuoco (fase 26)

Codice in `src/features/provincia/main/java/it/trapanimafia/provincia/pompieri`. Studio: [studi/VIGILI_DEL_FUOCO.md](studi/VIGILI_DEL_FUOCO.md). Gli incendi di campagna sono in [PROVINCIA.md](PROVINCIA.md) (`provincia/fuoco`).

## Una chiamata, dall'inizio alla fine
1. **Il giorno** (`Uscite`). Ogni comune ha le sue chiamate, uguali per tutti e calcolate dal giorno: circa 0,35 più una ogni 26.000 abitanti. Su 280 giorni: Trapani 2,8 al giorno, Marsala 3,7, Poggioreale 0,4. Con il maestrale cadono i rami, oltre 18 mm di pioggia si allagano le cantine.
2. **Il posto** (`Posto`). Quando l'ora arriva e qualcuno è in quel comune, si cerca un posto vero fra 20 e 88 blocchi: un albero vicino a una strada, un portone, un pezzo di marciapiede. Mai in vie più strette di 4,2 metri. La ricerca gira fuori dal tick: circa 270 ms in città, meno di 25 nei paesi provati.
3. **La telefonata**. Il giocatore chiama il 112 entro 140 blocchi; se non lo fa, dopo un minuto telefona un vicino.
4. **La scheda** (`Scheda112`). Poco dopo la telefonata si apre un foglio: dove, che cosa, quali mezzi, da quale sede. L'operatore fa tre domande; ogni risposta utile fa guadagnare quattro secondi alla squadra, le altre non tolgono niente.
5. **L'arrivo** (`Convoglio`). I mezzi compaiono lungo le strade, dal lato della loro caserma, dopo 16-60 secondi secondo i chilometri: è un parametro di gioco, non un tempo reale. Uno dietro l'altro, con i lampeggianti; la sirena suona solo quando c'è pericolo (con il gatto no). Il primo si ferma accanto al posto, gli altri in fila a dieci blocchi e mezzo.
   Le squadre sono contate (`core/Coda`): due al comando, una in ogni altra sede. Se sono tutte fuori la chiamata aspetta, e a chi ha telefonato lo dicono, con il posto in coda. Prima chi è in pericolo, poi gli altri, per ultimi gli animali; a pari gravità il più vicino, ma dopo mezzo minuto conta chi aspetta da più tempo, e dopo due minuti viene prima di tutti. Una squadra già partita non torna mai indietro.
6. **Il lavoro** (`Lavoro`, `Scena`). Tre vigili dal primo mezzo, due da ognuno degli altri, 28-74 secondi in tutto. Molti interventi hanno più passi: il capo squadra dice che cosa si fa adesso, e serve il pezzo di quel passo. Ogni mano vale 2,5 secondi, al massimo otto a testa. Chi clicca al momento sbagliato, o sul pezzo sbagliato, legge perché no. Con il gatto chi corre lo fa risalire.
7. **La fine**. La scala si ripiega, i mezzi ripartono, la strada torna com'era. Chi ha aiutato o chiamato viene ringraziato (reputazione in città, una volta al giorno), e il nome va sul registro.

| Caso | Cosa succede | Mezzi | Passi, e pezzo con cui si aiuta |
|---|---|---|---|
| `gatto` | un gatto sotto la chioma di un albero | furgone | gabbietta |
| `ramo` | un ramo in strada, solo con il maestrale | autopompa | il ramo |
| `pentola` | fumo da una cucina | autopompa | manichetta |
| `auto` | un'auto ferma che fuma | autopompa | estintore |
| `porta` | una persona anziana che non apre | autopompa | scala |
| `cantina` | una cantina allagata, solo dopo un nubifragio | autopompa | manichetta |
| `incidente` | due auto, una persona che non riesce a uscire | autopompa, carro soccorso | coni, cunei, cesoia, barella |
| `gas` | odore di gas nel portone | autopompa | nastro, rilevatore, contatore |
| `cornicione` | un cornicione che cade a pezzi (case di almeno sette blocchi) | autoscala, autopompa | nastro, calcinacci, puntelli |
| `albero` | un albero intero sulla strada, solo con il maestrale | autogrù, autopompa | nastro, albero, brache |
| `cassonetto` | un cassonetto che brucia | autopompa | manichetta, cassonetto |
| `ascensore` | persone ferme fra due piani (case di almeno tredici blocchi) | furgone | cassetta degli attrezzi |
| `chiusa` | un bambino chiuso in auto con le chiavi | furgone | cassetta degli attrezzi |
| `appartamento` | un appartamento che brucia, dal primo al terzo piano | autoscala, autopompa, autobotte | autorespiratori, manichetta, ventilatore, coperte |
| `pozzo` | un cane in fondo a un pozzo asciutto, in campagna | autopompa | nastro, treppiede, cesta |
| `cavallo` | un cavallo nel fango fino alla pancia | autogrù, autopompa | nastro, brache, manichetta |
| `riccio` | un riccio nella rete di un orto | furgone | rete, cesta |
| `biscia` | una biscia davanti a una porta | furgone | cesta |
| `gabbiano` | un gabbiano con la lenza alla zampa, solo nei comuni di mare | furgone | cesta |
| `sciame` | uno sciame d'api su un ramo | furgone | arnia |
| `disperso` | una persona che non è tornata dalla campagna | furgone cinofili, autopompa | mappa, zaino, coperte |
| `mare` | una persona portata al largo dal vento, solo nei comuni di mare e mai con il maestrale | furgone sommozzatori, gommone | cima, salvagente, coperte |
| `crepa` | una casa vecchia con le crepe, mai una chiesa, una scuola, un monumento o un ospedale | autopompa, carro soccorso | nastro, vetrini, puntoni, ordinanza |
| `fondale` | una cosa caduta in mare che serve a qualcuno, solo nei comuni di mare e mai con il maestrale | furgone sommozzatori | autorespiratori, boa, coperte |

Nessuno muore, nessun blocco viene distrutto, gli animali non muoiono, e niente spiega come nasce un incendio.

## Gli animali (`Bestie`, `Ospiti`)
Pozzo, cavallo e riccio stanno solo su terra o erba ai margini dei paesi (`Posto.terra`), il gabbiano sul bordo di una strada accanto al mare. L'animale fa quello che succede: il cane sale con la corda, il cavallo si alza con le brache della gru e poi si scrolla, la biscia entra nella cesta, il gabbiano vola via, le api vanno nell'arnia una dopo l'altra. Con tutti, tranne il cane nel pozzo, **chi corre rallenta il lavoro**.

**Dopo** (pulsante «Animali salvati» alla bacheca di ogni sede): un giorno dal veterinario, poi gatto e cane vanno al rifugio e cercano casa; cavallo, riccio, biscia e gabbiano tornano dove vivono. Chi ha una casa, anche in affitto, può adottarne al massimo due pagando visita e microchip (45 €, valore di gioco): l'animale aspetta davanti alla porta. L'elenco tiene gli ultimi ventiquattro, ma chi ha trovato casa non si dimentica mai. Modelli in `tools/gen_soccorsi.py`.

## Le persone disperse (`Ricerca`, `Dispersi`, `PaginaRicerca`)
Ai margini di un paese qualcuno non è tornato: d'inverno e primavera cercava asparagi, d'estate origano, in autunno un sentiero. È un residente vero della simulazione, con nome ed età.
1. **La mappa.** Un clic sul tavolo apre il piano: due testimoni escludono due lati, il terzo lo guarda il **drone** (un clic sulla pedana, 22 secondi di volo; con il maestrale resta a terra e parla un pastore). Il lato che resta è quello giusto. Chi sbaglia aspetta otto secondi.
2. **Il cane.** Un clic sullo zaino e si parte dietro al cane, che corre se lo si segue, si siede ad aspettare oltre 13 blocchi, annusa ogni tanto. La traccia ha tre tratti, 70-120 passi in linea d'aria: `Ricerca.di` la cerca a piedi sul terreno vero, un gradino al massimo, mai su un marciapiede. Alla fine dei primi due c'è una cosa di chi si è perso.
3. **Il ritorno.** Chi è perso saluta da lontano; un clic, una coperta, e si torna insieme fino ai mezzi.

Chi ha fatto il corso può anche pilotare il drone di persona: dall'alto si guardano i quattro lati della mappa, e su tre ci sono solo conigli. Sul quarto la macchia è troppo fitta: lì va il cane.

Chi non va con il cane non perde niente: la squadra va da sola, e **trova sempre tutti**. Provato in dieci paesi: posti in otto, venti tracce percorribili. Pezzi in `tools/gen_ricerca.py`, cane e drone in `tools/gen_soccorsi.py`.

## Il drone si pilota (`provincia/fuoco/PianoDrone`, `PilotaDrone`, `client/fuoco/DroneScreen`, `VistaDrone`, `Rilievo`)
Al posto di comando di un grande incendio e nelle ricerche in campagna, dal foglio accanto alla pedana, chi ha fatto il corso prende il radiocomando. Chi pilota resta fermo dov'è: si apre lo schermo del telecomando.

- **Il volo** (`PianoDrone`, puro): tasti di movimento, Salto e Accovacciati per la quota, mouse o frecce per guardare, clic o T per la termocamera, R per rientrare. Il drone tiene da solo sette metri da terra, alberi e tetti, e non passa i 95. La batteria dura 170 secondi: sulla barra c'è il segno di quanta ne serve per tornare, e quando ci arriva rientra da solo, dritto sopra quello che c'è in mezzo oppure per la strada da cui è venuto, se è più corta. È un parametro di gioco, non una scheda tecnica.
- **L'immagine** (`Rilievo`, `VistaDrone`, puri): la fa la mod punto per punto dalla mappa, con il terreno, i campi, gli alberi dove li pianta il generatore, strade e case; sopra, le fiamme, il bosco bruciato e il fumo. Il mondo lontano non viene caricato. Le tessere del terreno si preparano a parte (circa 16 millesimi di secondo l'una), un'immagine costa 13-20 millesimi, anche lei a parte.
- **La termocamera** passa il fumo: per leggere un fronte, una casa o un lato bisogna tenerlo al centro un secondo e mezzo con la termocamera accesa.
- **Il server** (`PilotaDrone`) crede solo a posizioni possibili, muove il drone che vedono gli altri e lo riporta a casa se chi pilota lascia il telecomando o esce dal gioco.

Con gli effetti ridotti le fiamme sullo schermo stanno ferme. Il radiocomando in mano a chi sta alla pedana è fatto con il MCP di Blockbench (`tools/gen_accessori.py`). Anteprime: `tools/preview_drone.py`.

## Il soccorso in mare (`SoccorsoMare`, `InMare`, `GommoneEntity`, `client/GommoneRenderer`)
D'estate un fenicottero gonfiabile o un materassino, negli altri mesi una canoa senza pagaia: il vento di terra ci ha portato qualcuno 60-110 blocchi al largo. Il furgone si ferma dietro la spiaggia, la squadra vara il gommone.
- **Chi ha fatto il corso** clicca sul salvagente e sta al timone: è una barca vera del gioco. Ci si avvicina, si rallenta (oltre 3 blocchi al secondo l'onda ribalterebbe tutto), un clic e parte il salvagente con la sua cima. Poi si torna, con il fenicottero a rimorchio.
- **Chi non l'ha fatto** sale come passeggero e guidano loro.
- **Senza nessuno** fa tutto la squadra. Se chi guida scende o sparisce, dopo sei secondi il timone torna a loro. Nessuno resta in mare.

`SoccorsoMare` calcola la rotta sull'acqua: non attraversa mai la terra e resta a due blocchi da moli e scogli. Provato su tutti i comuni di costa: c'è una riva da cui partire in undici su dodici (manca Misiliscemi). Un gommone è ormeggiato davanti al nucleo nautico del porto. Gonfiabili e canoa in `tools/gen_soccorsi.py`, pezzi sulla riva in `tools/gen_mare.py`.

### Che cosa c'è sul fondo (`RicercaFondo`, `SulFondo`)
Una cassetta di attrezzi, la campana di una barca, un motorino che nessuno ha mai richiesto. La squadra mette una boa sull'acqua; chi ha fatto il corso indossa le bombole (otto minuti d'aria) e scende. Più si avvicina, più i messaggi si fanno precisi: sabbia e alghe, una riga, un'ombra, eccola. Dalla superficie si vede poco. Trovata la cosa la si lega al pallone di sollevamento, che la porta su da solo. Se nessuno scende la trovano loro. Il mare vero qui è basso: si cerca da 14 a 78 blocchi dalla riva, su fondali da 2 a 14 blocchi. Provato in otto comuni di mare: posti in sei.

## La prova sulla pista di Birgi (`ProvaPista`, `PistaBirgi`)
Accanto alla sede dell'aeroporto c'è una sagoma d'aereo di ferro. Alla bacheca un volontario chiede la prova: al gong sale sul mezzo aeroportuale, percorre una sessantina di metri, si ferma entro 30 blocchi e **l'acqua del cannone sul tetto va dove guarda**. Tre fuochi, 4,5 secondi ciascuno, 45 secondi di serbatoio; quello lasciato a metà riprende piano. I tempi migliori vanno sulla bacheca. Ogni due settimane, alle 10:30 e mai con il maestrale, la fa la squadra e si guarda dalla recinzione. Solo particelle: nessun blocco brucia. **La sagoma e il prato sono inventati**, il percorso è verificato sul terreno vero.

## I rinforzi di Pantelleria (`Rinforzi`)
Da giugno a settembre quattro vigili in più, con il fuoristrada dei boschi. Arrivano con il traghetto da Trapani (`Mari`): se il mare lo tiene in porto aspettano, e la bacheca dell'isola lo dice.

## L'incendio in appartamento (`Appartamento`, `Fumo`, `InCasa`, `client/FumoClient`, `client/Termocamera`)
**La casa è quella vera.** `Appartamento.di` prende la pianta dell'edificio dietro un portone (`world/gen/interior`), sceglie un appartamento fra il primo e il terzo piano con almeno tre stanze raggiungibili a piedi, decide quale stanza brucia (di solito la cucina), chi è ancora dentro e da quale finestra sulla strada esce il fumo. Provato in 9 luoghi di Trapani, Marsala, Mazara, Alcamo e Castelvetrano: 19 appartamenti diversi; la persona più lontana è a 22 passi dalla porta. Nei centri di Erice, Salemi e Gibellina non se ne trovano, perché le strade sono strette o le case basse.

**Nessun blocco cambia.** Il fumo è un livello sopra le stanze: `Fumo` lo fa passare da una stanza all'altra per le porte, il client lo rende come nebbia (`Atmosphere.fumo`), e chi si abbassa vede quasi il doppio.

**Chi entra**: solo chi ha fatto il corso da volontario. Un clic sugli autorespiratori apre un foglio: che cosa brucia, quante persone mancano, che cosa si porta.
- *Lancia, estintore a polvere o coperta antifiamma* (`Estinguente`): l'acqua sull'olio o su un apparecchio in tensione fa una fiammata; dopo tre errori un collega passa l'oggetto giusto.
- *Aria*: 210 secondi, meno se si corre; a 50 la bombola fischia; quando finisce un collega accompagna fuori. Senza autorespiratore, dopo cinque secondi nel fumo si viene riportati in strada.
- *Termocamera*: tenuta in mano mostra un'immagine calcolata raggio per raggio, 80 × 60 punti: chi è nel fumo, il muro caldo con il fuoco dall'altra parte. Un'immagine intera costa circa 1,5 millesimi di secondo, divisi in tre tick.
- *Persone*: un clic, mettono la mano sulla spalla e seguono il giocatore fuori. Quelle che il giocatore non trova le porta fuori la squadra: **nessuno resta dentro, mai**, e il lavoro finisce anche se non entra nessuno.

Quello che dice il gioco è cultura della sicurezza per tutti (non acqua sull'olio, porte accostate, bassi nel fumo, niente ascensore); non dice mai come nasce un incendio.

## La casa con le crepe (`Dissesto`, `Sgomberi`)
Una crepa che sale lungo la facciata. Prima il nastro, poi due vetrini murati a cavallo della crepa (se il vetro si rompe, il muro si muove ancora), poi i puntoni di legno contro il muro, poi l'ordinanza del Comune sulla porta. **Non crolla niente**, e una chiesa, una scuola, un monumento o un ospedale non sono mai tra le case scelte.

- **Chi ci abita va a dormire altrove, sempre**: dai parenti, in parrocchia, in un albergo se ce n'è uno vicino, o in un alloggio del Comune. Per dieci giorni quelle persone escono davvero da un'altra porta (`Programme.altrove`) e, se glielo si chiede, raccontano com'è.
- Puntoni, vetrini, nastro e ordinanza restano per i giorni dei lavori; la bacheca della sede dice quali case sono chiuse e fino a quando. Una casa di un giocatore non viene mai chiusa.
- Provato in 25 comuni: 44 case; la crepa si vede sempre, i vetrini 42 volte, l'ordinanza 37.

## Acqua e idranti (`Idranti`, `world/signals/StreetThings.hydrants`)
La mappa non segna idranti: il generatore ne mette uno circa ogni cento metri sulle strade con case, sul marciapiede. Nel riquadro della città sono 3.173, e il 98% delle porte provate ne ha uno entro 150 blocchi. **La posizione è inventata.** Durante un incendio il capo squadra dice a quanti metri e verso dove è il più vicino: un clic lo attacca alla manichetta. Senza idrante l'autopompa finisce l'acqua e la squadra aspetta l'autobotte. Litri e portate sono numeri di gioco.

## Le caserme
`data/trapani_mafia/pompieri/sedi.json`, scritto da `PompieriTest.theStations` con `TRAPANI_SEDI=1`. Cinque sono nella mappa: comando di contrada Milo, nucleo nautico del porto, aeroporto di Birgi, Marsala, Castelvetrano. **Alcamo, Mazara, Pantelleria e i volontari di Salemi esistono ma la mappa non li segna: stanno in un piazzale libero del comune, il posto vero è da verificare.** Porto e Birgi non coprono i paesi. Davanti a ciascuna: un'autopompa che aspetta e la bacheca con turno, uscite di oggi e di ieri, chi ha dato una mano, tempi per ogni comune.

### Dentro le altre caserme (`world/gen/interior/Caserma`, `Edifici`, `Modulo`, 25 dicembre 2026)
- **Marsala, Castelvetrano, il porto e Birgi** hanno un edificio sulla mappa: ci si entra. Il generatore divide i piani come in ogni casa e poi dà le stanze per grandezza: ingresso con il banco e la bacheca, attrezzature (divise, bombole, manichette), sala radio, palestra, mensa con la cucina, camerate con gli armadietti, ufficio di chi comanda, spogliatoi. Prima dentro c'era l'arredo di un commissariato. **La pianta esterna è vera, le stanze sono inventate.** A Marsala la mappa disegna la caserma come un cortile: l'interno sta nell'edificio principale.
- **Alcamo, Mazara, Pantelleria e i presidi** stanno in un piazzale: accanto c'è un modulo prefabbricato di nove blocchi per sei, con due letti a castello, gli armadietti e la radio. `ModuloTest` con `TRAPANI_MODULI=1` cerca il posto e scrive `moduli.json`: lo hanno tutti i 21 piazzali. A Salemi e a Partanna c'è una cabina più piccola, sei blocchi per cinque; quella di Partanna è a 84 blocchi dalla bacheca, prima non c'è spazio. Il posto si prova sul terreno costruito dalla mod, con i pali e gli alberi: prima cinque cabine erano nei dati ma nel gioco non sarebbero comparse.
- **Qualcuno c'è sempre**: alla radio giorno e notte, al banco dalle sette alle ventuno. Un clic sul banco apre la stessa pagina della bacheca, anche a Milo.

### I presidi nei paesi lontani (`Presidi`, `NastroPresidio`)
Sulla carta della provincia nove sedi sono poche: da quella più vicina ci vogliono circa 30 minuti fino a San Vito, 29 fino a Poggioreale, 27 fino a Salaparuta (minuti di gioco, 2 più 1,25 per chilometro). Perciò esistono i presidi: un mezzo, cinque persone, la bacheca.

- **Custonaci d'estate**, da giugno a settembre, come il presidio rurale vero aperto nel 2024. Quando è in servizio copre anche San Vito, che scende da 30 a 16 minuti, e le chiamate di quella zona passano sulla sua bacheca.
- **Il sindaco giocatore** trova nel suo ufficio il foglio «Vigili del fuoco»: chi viene, in quanto, quante chiamate all'anno. Se la caserma è a 13 minuti o più può chiedere il presidio estivo (20.000 €) e poi quello di tutto l'anno (45.000 €). La risposta arriva dopo nove giorni; una volta su quattro è «non ci sono uomini», i soldi tornano in cassa e la seconda volta è sì.
- **L'inaugurazione**: nastro tricolore, vigili in divisa da cerimonia, gente che applaude. Se governa un giocatore il nastro lo taglia lui, con un clic; se no, a mezzogiorno, chi governa. Poi una benedizione breve, senza immagini, e il coro dei bambini della scuola: una melodia breve, scritta per la mod.
- I piazzali (`presidi.json`, uno per ognuno dei diciassette comuni senza caserma) sono posti liberi trovati sulla mappa da `PresidiTest` con `TRAPANI_PRESIDI=1`: **dove sarebbe davvero un presidio non lo sappiamo**. La sala operativa si gioca sempre con le sedi di sempre.
- Nell'app Provincia la pagina di ogni comune dice da dove vengono i vigili e in quanto, e la carta degli incendi elenca chi aspetta di più.

### Il comando di contrada Milo (`world/gen/monument/CasermaMilo`)
Costruito sulla pianta vera dell'edificio, più la torre di addestramento, su un piazzale spianato (`world/Spianate`, quota 99). Dentro: rimessa con otto porte, sala operativa con la vetrata sui mezzi, atrio, prevenzione incendi, ufficio del comandante, mensa e cucina, spogliatoi, palestra, magazzino, autorespiratori, officina; al primo piano camerate, sala ricreativa e il palo per scendere. In cortile la stele per i caduti, con la lampada sempre accesa. **La forma è vera, la disposizione delle stanze è inventata**: nessuna fonte la descrive. I 15 pezzi d'arredo sono in `tools/gen_caserma.py`.

- **I mezzi escono davvero** (`Rimessa`): se una squadra è fuori per una delle chiamate del giorno, il suo posto in rimessa è vuoto; se qualcuno è nel cortile quando suona il gong, li vede partire. Se il mezzo giusto manca va il sostituto (`Flotta.vale`): autopompa al posto del furgone o del carro soccorso; per la scala e la gru non c'è sostituto.
- **La giornata** (`VitaCaserma`): cambio turno in cortile alle 8 e alle 20, controlli ai mezzi, addestramento alla torre, pranzo, officina, palestra; due sempre in sala operativa, uno di guardia la notte. Nelle altre sedi uno davanti alla bacheca, due al cambio.
- **Si toccano**: il gong (una volta al minuto), la vetrina con l'elmo antico, la stele.

### La sala operativa si gioca (`Centrale`, `SalaOperativa`, `client/SalaScreen`)
Un clic sulla consolle o sulla mappa, dopo il corso da volontario, una volta al giorno. Un turno va dalle 8 alle 20 a due minuti al secondo: sei minuti veri, da 15 a 19 chiamate in tutta la terraferma. Si sceglie la chiamata, poi la sede: accanto a ognuna i minuti di strada, in verde se parte il mezzo giusto, in giallo il sostituto. Chi è fuori non c'è, e ogni tanto un mezzo è in officina. Punti: 100 se parte subito la sede migliore, tre in meno per ogni minuto in più; dopo 45 minuti ci va un altro comando.

Il client gioca, il server rigioca tutto dalle scelte (`Centrale.rigioca`) e solo allora paga: una media falsa non passa. Provato su 40 turni: chi risponde subito fa in media 99, chi aspetta un quarto d'ora 62, chi non fa niente 0. **I minuti di strada sono un parametro di gioco** (2 più 1,25 per chilometro), non tempi reali di soccorso.

### La radio, quando in strada ci sono altri giocatori (`Radio`)
Se qualcuno ha preso il turno e guida un'autopompa, chi siede in sala operativa può prendere la radio (pulsante sulla stessa consolle). Quando arriva una chiamata per una squadra di giocatori la scheda compare a chi è alla radio, con le squadre libere e i loro chilometri: sceglie chi mandare, entro trenta secondi. Se non risponde va la più vicina, come sempre. Ogni chiamata assegnata vale 3,50 €.

**I mezzi di ogni sede** stanno in `data/trapani_mafia/pompieri/flotta.json`, con targhe inventate: la bacheca li elenca e dice quali sono in strada. Quali e quanti ne abbia davvero ogni sede non è stato trovato (`verificato: false`).

Turni: dodici ore di giorno, la notte del giorno dopo, poi riposo; quattro squadre, A-D.

## Il giocatore volontario (`Volontario`, `TurnoVolontario`)
Alla bacheca di una caserma che esce per i paesi: quattro lezioni, una al giorno, una domanda ciascuna su che cosa si fa davvero (112, olio che brucia, odore di gas, filo della luce). Chi sbaglia riprova il giorno dopo con la stessa domanda. Poi, con la patente B e fra le 8 e le 18, un turno al giorno:
1. l'autopompa aspetta sulla strada davanti alla caserma, affidata al giocatore, che riceve anche l'elmo;
2. suona il gong, il posto della chiamata compare sulla mappa, fra 220 e 780 blocchi; tre chiamate per turno;
3. il tasto del clacson comanda la sirena: accesa, solo lampeggianti, spenta;
4. ci si ferma entro 26 blocchi, la squadra scende; senza le mani del giocatore il lavoro dura il doppio;
5. finito il giro si riporta il mezzo in caserma.

Dopo dodici interventi si diventa capo squadra volontario. Paga, lezioni, orari e gradi stanno in `data/trapani_mafia/pompieri/volontari.json` con `verificato: false`: **il corso vero dura molto di più e la paga vera è a ore**. Chi esce dal gioco durante il turno perde il turno, non il grado.

## Vigile di mestiere (`Carriera`, `Concorso`, `Carriere`, `PaginaCarriera`)
Pulsante «Vigile di mestiere» alla bacheca di ogni sede. I numeri stanno in `data/trapani_mafia/pompieri/carriera.json` con `verificato: false`.

1. **Il bando** esce due volte per ciclo (giorni 5 e 19) e resta aperto cinque giorni. Serve la fedina penale pulita.
2. **La prova scritta** in aula magna, dalle 9 alle 13: dieci domande su ventidue, sette giuste. In sala ci sono altri otto candidati.
3. **Il percorso** della torre entro 60 secondi, quante volte si vuole.
4. **Il colloquio** con chi comanda, nel suo ufficio: tre domande, nessuna risposta sbagliata ma alcune valgono di più.
5. **La graduatoria** esce il giorno dopo: 58 concorrenti inventati, sei posti. Chi è idoneo aspetta che scorra, otto nomi a settimana. Chi è già volontario ha qualche punto in più.
6. **Il corso**: quattro giornate. Lezione in aula, tre fuochi da spegnere nel piazzale (olio, quadro elettrico, legna: ognuno con la cosa giusta), il percorso, il giuramento. Il testo del giuramento è inventato.
7. **Il servizio**: una delle quattro squadre, A-D, con il turno di giorno, la notte dopo e due giorni di riposo. Tre chiamate per turno, la paga alla fine. Il turno di notte passa la mezzanotte.

Chi lascia passare più di sei giorni senza presentarsi perde il posto e aspetta il bando dopo.

| Grado | Turni | Interventi | Rapporti | Altro | Paga per turno |
|---|---|---|---|---|---|
| vigile | - | - | - | il corso | 100 € |
| vigile esperto | 4 | 10 | - | - | 106 € |
| capo squadra | 8 | 22 | - | percorso entro 45 s, esame | 133 € |
| capo reparto | 14 | 38 | 10 | percorso entro 45 s, esame | 145 € |
| ispettore | 20 | 52 | 20 | esame | 156 € |

**Quello che è vero e quello che no.** Il concorso vero ha quiz, prove motorie e titoli, chiede il diploma e ha un'età massima (nel bando del 2026 ventisei anni, trentasette per i volontari, secondo la stampa di settore); i turni 12/24 e 12/48 e le fasce 8-20 e 20-8 sono quelli veri. Il colloquio con il comandante, i tempi e le soglie sono del gioco. I gradi veri sono di più (vigile esperto e coordinatore, capo squadra esperto e così via) e i passaggi durano anni.

- **Da capo squadra in su** dopo ogni intervento si compila il rapporto (`Rapporto`): che cosa è stato, a chi va la copia, che cosa si raccomanda. Conta per il grado solo se è tutto giusto.
- **L'ispettore** trova ogni giorno una pratica sulla scrivania della prevenzione (`Istruttoria`): metri, persone, uscite, estintori, due foto. Segna che cosa non va e firma. Le regole sono del gioco e la pagina lo dice.

Provato: chi sa il 95% delle risposte e corre in 30 secondi vince quasi sempre; con l'80% e 42 secondi vince una volta su cinque e nelle altre aspetta in media una settimana e mezza; dal giuramento all'ispettore servono circa 37 giorni di gioco senza saltare un turno.

## Il percorso della torre (`Percorso`, `CampoProve`)
Nel cortile interno di Milo, dalle 8 alle 19, da chi tiene il cronometro: due sacchi di sabbia fino al segno, il muro da scavalcare, la trave senza toccare terra, il manichino in spalla fin dentro la torre, sedici blocchi di scala e la campana. Il tempo parte al fischio. Chi salta qualcosa viene richiamato e torna indietro; volare ferma il cronometro. I tempi migliori vanno alla bacheca insieme a quelli di tre colleghi inventati. Una corsa perfetta calcolata sul terreno vero dura 20 secondi. Pezzi in `tools/gen_esercitazioni.py`; anteprima con `TRAPANI_PAESE="vvf/percorso"`.

### La calata con la corda (`Calata`, `CalataTorre`)
Sulla cima della stessa torre c'è un imbraco. Prima tre domande (che cosa si guarda dell'imbraco, chi controlla il nodo, che cosa si dice prima di scavalcare), poi due corde: dalla cima al tetto della caserma, dal tetto al cortile. A metà della seconda pende un manichino: ci si ferma accanto, un clic, e si scende in due. **Chi lascia la corda non si fa male**: lo tiene la seconda corda, e ricomincia quel tratto. Il voto va da 2 a 10: meno un punto e mezzo per ogni risposta sbagliata, due per ogni scivolata, e qualcosa oltre i 50 secondi. Sono giochi di attenzione, non istruzioni per calarsi davvero.

## I ringraziamenti (`Grazie`, `Ringraziamenti`, `PaginaGrazie`)
Chi dà una mano in un intervento, anche da passante, trova qualcosa alla bacheca di una sede dal giorno dopo: il biglietto di un bambino la prima volta, una torta alla quarta, una lettera alla Gazzetta all'ottava, un disegno in cornice alla tredicesima, la targa del Comune alla venticinquesima; poi una cosa piccola ogni dieci interventi. Le parole dipendono da che cosa è successo e da dove. La torta si taglia per tutti: otto fette, una a testa, e anche la squadra mangia. Disegno e targa si appendono in casa. **Mai soldi**: un test controlla che il codice dei ringraziamenti non tocchi l'economia.

## In quattro sull'autopompa (`Equipaggio`, `TurnoVolontario`)
Chi ha fatto il corso e sale sull'autopompa di un altro giocatore entra nell'equipaggio, da volontario o di mestiere. Chi guida guida; capo squadra è il grado più alto a bordo e, a pari grado, non chi è al volante; i posti vuoti sono di colleghi della sede. Ogni intervento conta per chi era sul posto e ha dato almeno una mano. Se chi guida esce dal gioco il volante passa al primo degli altri e il turno continua. Chi non ha il corso resta ospite.

## Effetti e luci (`core/Effetti`, `world/client/EffettiClient`)
Fiamme e fumo hanno un tetto per tutti: 64 particelle per tick, da qualunque parte arrivino. Con `accessibility.reduceEffects` della mod, o con «Nascondi lampi dei fulmini» nelle opzioni di accessibilità del gioco, se ne disegna una su tre e i lampeggianti fanno luce a turno senza lampeggiare. Per tutti gli altri i lampi non sono mai più di tre al secondo; prima erano cinque.

## Santa Barbara, 4 dicembre (`SantaBarbara`, `InFesta`, `PaginaFesta`)
Giorno 25 del ciclo, sul programma vero pubblicato dal Comando: messa in Cattedrale, corona alla stele dei caduti alle 11:30, bilancio dell'anno in aula magna, pranzo con famiglie e pensionati. Un'ora di gioco dura cinquanta secondi, quindi le parti della mattina sono allungate.

- **In Cattedrale** dieci vigili in divisa da cerimonia e quattro marinai della Capitaneria si schierano sul sagrato, entrano, escono. Si sente l'organo; del rito non si mostra niente.
- **La corona** aspetta nel cortile di Milo. Chi ha fatto il corso la può portare fino alla stele; se nessuno lo fa la posano in due.
- **Il silenzio**: mezzo minuto e tre rintocchi. Chi resta fermo ha fatto la sua parte. Si ricordano i caduti in servizio e i quattro vigili del fuoco uccisi da una replica a Gibellina il 25 gennaio 1968 (fonti nello [studio](studi/PROVINCIA_EST_BELICE.md)). Nessuna battuta. La corona resta tre giorni.
- **Il bilancio** conta tutte le chiamate dell'anno di gioco nei venticinque comuni, circa 650, e si può rileggere alla bacheca fino a fine ciclo. Il numero vero del 2024 è 7.707.

La divisa e il berretto da cerimonia sono inventati, senza stemma.

## Porte aperte (`PorteAperte`, `InFesta`)
Un sabato di giugno, giorno 12 del ciclo, dalle 9 alle 13 nel piazzale di Milo: otto bambini con l'elmo troppo grande si mettono in fila per buttare giù le fiamme dipinte della casetta di Pompieropoli, i genitori fotografano, un vigile mostra come si spegne una catasta di legna, dietro i coni. Il giocatore prova la lancia (sei getti, un cappellino) e, se è della squadra, distribuisce gli elmetti.

## La prova a scuola (`ProvaScuola`, `InScuola`)
Due mattine l'anno, una in primavera e una in autunno (giorni 10 e 22, per metà dei comuni 11 e 24), dalle 9 alle 12. Sul prato o sul marciapiede davanti a una scuola c'è il cartello verde del punto di raccolta, una vigile o un vigile con il cronometro, la maestra.

1. Chi clicca sul cartello **dà il via**; se nessuno lo fa, alle 11:12 comincia da sola. Tre squilli lunghi.
2. Undici bambini escono uno dietro l'altro e si mettono in due file davanti al cartello.
3. **La conta**: «In classe erano dodici, quanti ce ne sono qui?» Chi sbaglia riconta, la seconda volta la maestra conta con lui.
4. **Ne manca sempre uno.** Uno solo va a prenderlo alla porta. Aveva le sue ragioni: la merenda, il bagno, un problema da finire, la porta tenuta aperta agli altri.
5. Il tempo totale, un applauso. Niente soldi: due punti di stima in città e, prima o poi, un disegno alla bacheca. Se il giocatore se ne va fa tutto la maestra.

**La strada è vera**: si esce dalla porta dell'edificio della scuola e si cammina solo su marciapiedi e cortili, mai attraverso una carreggiata, un recinto o uno scalino alto (`ProvaScuola.davanti` la cerca passo per passo). Funziona in 21 comuni; in Valderice, Buseto Palizzolo, Calatafimi e Vita la mappa non segna scuole. In un caso (Campobello) si esce dal cortile, da una porta con il maniglione. I giorni compaiono tra gli appuntamenti dell'app Provincia. Nella realtà le prove le organizza la scuola: orari, distanze e domande sono del gioco.

## La manutenzione (`Manutenzione`, `Officina`, `PaginaOfficina`)
- **Il controllo del mattino**: dalle 7 alle 12, alla bacheca di ogni sede, per chi ha fatto il corso o è di mestiere, una volta al giorno. Sette strumenti da leggere sull'autopompa, ognuno con il suo intervallo: si segna che cosa è fuori e si firma. **Gli intervalli sono numeri di gioco.** Tre mattine su cinque c'è qualcosa che non va.
- **Trovato**: il mezzo va in officina per quel giorno e il suo posto davanti alla caserma resta vuoto. Un controllo giusto vale 9 €.
- **Sfuggito**: salta fuori nel turno dello stesso giorno. Dopo il primo intervento il mezzo si ferma, e il turno finisce lì.
- **Gli altri mezzi**: da soli finiscono in officina circa 13 giorni su cento, 21 a Pantelleria, dove sono più vecchi. La bacheca dice quale; a Milo lo si vede in officina con due vigili che ci lavorano, e alle chiamate va il sostituto. Una sede con un solo mezzo non lo perde mai.

### Usura, tagliando e lavaggio (`Usura`, `Usure`)
Ogni autopompa ricorda i chilometri fatti dai giocatori, le ore di pompa e i giorni passati. A 900 chilometri, 30 ore o 56 giorni (**numeri di gioco**) andrebbe in officina: dal 60% la bacheca lo dice, dall'85% rischia di fermarsi per strada. Il pulsante «Chiedi il tagliando per domani» la manda in officina per un giorno. Si sporca di più con il fuoco e in campagna; un pulsante alla bacheca mette quattro secchi intorno al mezzo: a ogni lato sapone, spazzola e acqua, in quest'ordine. Un mezzo pulito dura un poco di più.

## La falegnameria bruciata (`Ricostruzione`, `Capannoni`, `Capannone`, `PaginaCapannone`)
In dieci comuni, dove la mappa segna una zona di lavoro o ai margini del paese, c'è una falegnameria inventata: pilastri di mattoni, tetto di lamiera, sega da banco, porte finite che aspettano le case. Una volta l'anno, nella notte del giorno 13 del ciclo, **una** brucia, ogni anno in un comune diverso. Dentro non c'è mai nessuno, e perché sia bruciata non si dice.

- **Le tre carte**: il rapporto, da chiedere alla bacheca della sede che è intervenuta; tre foto, alla trave caduta, alle lamiere e a quel che era pronto; la perizia, cioè la somma dei danni da fare giusta. Con le carte i lavori cominciano anche cinque giorni prima.
- **I conti tornano sempre**: cinque voci di danno, il 10% di franchigia, tre decimi del resto subito, il saldo alla fine. Sono numeri di gioco.
- **I lavori** durano otto giorni: muri, tetto, intonaco, con il ponteggio e la betoniera. Chi vuole porta i mattoni dal bancale al muratore, quattro viaggi, 35 €, una volta al giorno: ogni turno è un giorno in meno, al massimo tre.
- **La riapertura**: il paese davanti alla porta, chi ha aiutato riceve un messaggio, la Gazzetta ne scrive. Provato: da sola riapre dopo 14 giorni, con una mano dopo 6.

I posti (`capannoni.json`) li cerca `RicostruzioneTest` con `TRAPANI_CAPANNONI=1`.

## La prevenzione (`provincia/prevenzione`)
Costi, multe e scadenze stanno in `data/trapani_mafia/pompieri/prevenzione.json` con `verificato: false`: **sono numeri di gioco**, quelli veri dipendono dall'attività e dal Comune.

- **La bottega del giocatore** (`Antincendio`, pulsante «Antincendio» nel registro del negozio): estintori (45 €) da far revisionare ogni quattordici giorni, che nel calendario del gioco sono sei mesi, cartelli delle uscite, pratica da presentare all'ufficio prevenzione, polizza facoltativa. Estintore e cartello verde compaiono davvero accanto alla porta. Ogni tanto passa l'ispettore: chi non è in regola ha sette giorni, poi 150 € di multa.
- **Il cestino che prende fuoco**: di rado, davanti alla porta. Tre sbuffi con l'estintore in regola e il danno è piccolo; senza, si aspetta il secchio di un vicino e si paga di più. Chi è lontano lo viene a sapere dal messaggio.
- **Rapporto e assicurazione**: il danno si paga subito; con il rapporto chiesto alla scrivania entro dieci giorni la polizza ne restituisce il 90%.
- **L'ufficio** è la stanza della prevenzione al comando di Milo: un clic sulla scrivania, dalle 8 alle 13:30 nei giorni feriali. Dice anche se vale il divieto di fuochi e dove c'è vigilanza oggi.
- **Il divieto di accendere fuochi** (`Divieto`): dal giorno 12 al 20 del ciclo, cioè da giugno a ottobre. **Il periodo vero cambia ogni anno con il decreto regionale.** Un cartello sta sulla strada più vicina a ognuno dei sette boschi.
- **I campi puliti** (`Pulizia`): quattro giorni prima del divieto arriva l'ordinanza del Comune. Chi falcia ha il campo che non brucia più (`Terreno.pulito`); chi non lo fa riceve la diffida, dopo tre giorni la multa, e il Comune pulisce a sue spese. Vedi [TERRA.md](TERRA.md).
- **La vigilanza alle feste** (`Vigilanza`, `Presidio`): ai Misteri, alla Madonna, a Carnevale, alle feste patronali e alle sagre c'è un mezzo con due vigili, da due ore prima. Un volontario può chiedere loro di fare il giro dei quattro estintori della piazza: 26 €.

Provato: quaranta botteghe per 280 giorni, 89 piccoli fuochi; chi è in regola spende circa 251 € e non prende multe, chi non fa niente circa 5.497 €. In un ciclo ci sono cinquanta servizi di vigilanza in venticinque comuni, tutti con il mezzo e 41 con quattro estintori.

## Precedenza (`vehicles/Precedenza`)
Un mezzo con `Precedenza.accende(v, 2)` ha lampeggianti e sirena. Le auto del traffico che gli vanno davanti nello stesso verso, entro 42 blocchi, accostano a destra fin dove la strada lo permette e si fermano, poi ripartono una alla volta; quelle in senso opposto proseguono e liberano la corsia. Con `PathDriver.urgent` passa con il rosso, ma piano.

## I mezzi (`tools/mezzi_vvf.py`)
Una cabina rossa sola, la classe `Rossa`, e dietro quello che serve: `autopompa`, `autoscala`, `autobottepompa`, `autogru`, `carro_soccorso`, `mezzo_aeroportuale`; più `furgone_vvf` (squadra, cinofili, sommozzatori, comando), `fuoristrada_vvf` e `gommone`. Nessuno stemma del Corpo, nessun marchio.

Quello che si muove (`vehicles/Opera`, `vehicles/client/Attrezzi`):
- **Autoscala e autogrù**: prima i piedi stabilizzatori, poi il braccio sale, gira e si allunga; dieci secondi in tutto, e altrettanti per ripiegarsi. `Opera.verso` calcola angoli e lunghezza per arrivare a un punto: la cesta arriva dove serve, mai oltre il muro. Portata: circa 17 blocchi la scala, 15 la gru. `Posto` sceglie solo posti dove il braccio arriva.
- **Carro soccorso**: le serrande si arrotolano sugli attrezzi, la torre faro sale.
- Il server manda solo il punto e l'istante in cui comincia; il movimento lo calcola il client.

Altri modelli: corda, imbraco, boa, crepa, puntoni, porta antipanico, falegnameria `tools/gen_soccorsi_pezzi.py` (24 pezzi); gatto `tools/gen_gatto.py`; attrezzi in strada `tools/gen_pompieri.py` (31 pezzi); divisa `gen_aspetti.py`; elmo `gen_accessori.py`; sirena, gong, miagolii, cesoia e braccio idraulico `gen_suoni.py`.

## Provarla
`/trapani pompieri <caso>` (operatori) la fa succedere vicino. Nell'incendio in appartamento lo schermo della maschera si disegna con `TermocameraTest` e `tools/preview_sala.py ... maschera su=immagine.png`. Anteprima fuori dal gioco: `TRAPANI_PAESE="vvf/<caso>/<x>/<z>/<seme>[/<passo>]"` con `CityPreviewTest`, che scrive anche dove si fermano i mezzi e gli angoli del braccio. Bacheca di una sede: `vvf/sede/<id>`; torre con le corde: `vvf/percorso`; scuola: `vvf/scuola/<comune>`; falegnameria: `vvf/capannone/<comune>/<INTERO|BRUCIATO|CANTIERE>/<0-3>` (con `TRAPANI_ORA`). Il comando: `TRAPANI_ANTEPRIMA="caserma:5636,772,5764,900"`. La sala operativa: `SalaScreenTest`, poi `tools/preview_sala.py`, che disegna quello che disegna il gioco. **Non è mai stata vista nel gioco**: da controllare per primi la corsa dei mezzi nel traffico e la loro fila, i vigili che raggiungono il loro posto, la scala che sale, la guida e l'altezza del sedile.
