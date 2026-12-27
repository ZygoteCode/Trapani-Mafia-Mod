# La vita di tutti i giorni (fase 32)

Il numerino alla Posta, un'ora senza luce, il pieno dal benzinaio, la partita del giovedì, i gatti di Ligny. Quello che nessuna missione racconta. Viene dagli studi [ALTRE_DINAMICHE.md](studi/ALTRE_DINAMICHE.md) [AD] e [NAPULICRAFT_3_CITTA_DINAMICHE.md](studi/NAPULICRAFT_3_CITTA_DINAMICHE.md) [NC3], più la sala colloqui di [NAPULICRAFT.md](studi/NAPULICRAFT.md) [NC2]. Codice in `src/features/quotidiano`: è l'ultima feature, perché tocca un poco di tutto. **Niente di quello che è scritto qui è stato ancora visto nel gioco**: è provato senza il gioco, su regole, testi, disegni e mappa

## Regole che valgono ovunque

- **Niente è obbligatorio.** Chi non vuole la fila, i documenti o le scadenze li spegne ([interruttori](#interruttori)); benzinaio, partite e giochi si possono sempre saltare con un tasto.
- **Nessuno ci rimette per aver giocato.** Negli sport non girano soldi: si perde una granita.
- **La satira guarda in alto**: l'ufficio, il modulo, l'operatore. Mai chi aspetta.
- **Agli animali non succede mai niente di male**, e nessuno viene soppresso.
- **In carcere non passa niente di mano**, e nessun messaggio si scrive a mano: si sceglie tra le cose che si possono dire.
- **Le cifre stanno nei dati** (`data/trapani_mafia/quotidiano`), con «verificato» o «vero» dove c'è una fonte e il giorno in cui è stata letta.

## Sportelli e carte [AD-7 … 13, 61, 64]

| dove | che cosa si fa |
|---|---|
| Anagrafe (municipio) | carta d'identità elettronica, residenza, certificati |
| Posta | identità digitale, pensione per iniziale del cognome |
| CAF «Penna e Pazienza» (nostro) | ISEE e bonus in bolletta, dichiarazione dei redditi |
| Centro per l'impiego (una porta nostra) | curriculum, offerte in regola, firma del contratto |

- **Il numerino**: si prende dal totem, si aspetta la voce e il tabellone. Alle undici lo sportello 2 va a prendere il caffè. C'è chi prova a passare davanti: si può dire qualcosa, o fare passare.
- **La carta di carta** vale fino alla sua scadenza; con quella scaduta notaio e autoscuola aspettano la ricevuta. Quella nuova arriva dopo due giorni. Nell'app «Carte» c'è tutto quello che si ha, con le scadenze.
- **Il nipote tuttofare**: chi non sa usare l'identità digitale lo aspetta ogni pomeriggio. Si può fare il nipote.
- **Al posto dell'impiegato**: con un concorso vinto si passa dall'altra parte del vetro. Otto persone, una alla volta.
- **La signora al telefono**: qualcuno le chiede i soldi per il nipote in ospedale. Chi gioca se ne accorge; il raggiro non riesce mai.

Cifre vere e loro fonti in `sportelli.json`: 22,21 euro per la carta, soglia di 9.796 euro per il bonus, 19 per cento di detrazione, 10,33 euro per il concorso.

## Tempo, luce, portoni [AD-1, 3, 5, 6, 80, NC3-121]

- **L'app «Meteo»**: cinque giorni, con quanto ne sono sicuri. È il tempo vero della partita, con un errore che cresce: a volte si scusano.
- **Allerta arancione o rossa**: il mercato resta nei camion, la Villa chiude, sui portoni c'è l'avviso.
- **Un'ora senza luce**: semafori che lampeggiano, ascensori fermi, tutti giù in strada con le candele. Chi vende gelato preferisce regalarlo.
- **Giorni di gran caldo**: si va a bussare a chi è anziano e solo. A chi non risponde si telefona, e si scopre che era dalla vicina.
- **Chi assiste un anziano in casa**: la mattina fuori insieme, piano; la domenica con le altre alla Villa. Una mattina qualcuno chiede se resti tu.

## Si gioca davvero [NC3-101 … 117, 344]

Si va da chi gioca e gli si chiede il posto. I campi sono **447, quelli veri della mappa**, ognuno con il suo sport (`importCampi`): 213 di calcio, 174 di tennis, 18 di basket, 10 di padel, 6 di bocce, 2 sulla sabbia. Sulle 19 piste si corre e basta.

| gioco | come va |
|---|---|
| basket | uno contro uno, a undici; due punti da fuori; finta, blocco, rubata |
| tennis e padel | due giochi; nel padel la palla torna dal vetro |
| pallavolo e beach | a undici, tre tocchi; sulla sabbia c'è il vento |
| calcetto | due tempi da due minuti; si passa a chi si guarda |
| bocce | a undici, due a testa: si guarda dove, si tiene premuto quanto |
| judo | si tira quando il segno passa dal centro; due proiezioni. Nessuno regala la cintura nera |
| tiri liberi | da soli, contro il primato del campo |

- **Un tasto fa, l'altro cambia idea**: attacca e usa, con in mezzo un cerchio che si chiude. Quanto è largo il momento giusto lo sceglie ognuno.
- Gli altri si adattano alle ultime cinque partite: chi perde sempre trova qualcuno più comprensivo.
- **Il primato del quartiere** comincia con quello di qualcuno che abita lì, e batterlo vale due righe sulla Gazzetta.
- Il server decide, lo schermo di chi gioca rifà la stessa fisica: la palla non salta. Vale anche al banco del corallo: lo schermo manda i gesti, il ciondolo lo giudica il server.
- **Un campo di bocce è nostro** (`campi_nostri.json`): sul prato della Villa Margherita. Nella mappa, in città, non ce n'era nemmeno uno.

## Il mare [AD-21, 40, 73, NC3-111, 112, 118, 119]

- **Un remo nella regata**: il timoniere dà la voce, si tira in quattro.
- **La cialoma**: un vecchio della tonnara la insegna ai bambini. La rete che sale è vuota: si mostra come si tirava, poi si racconta perché è finita. Parole e melodia sono nostre, e c'è scritto.
- **La pesca dal molo**: che cosa abbocca dipende da posto, ora, mese e mare. Sotto misura si libera; più di cinque chili al giorno no; non si vende, si cucina o si regala. Il quaderno si apre appoggiando la canna a terra, accovacciati.
- **Le bandiere dei lidi**: verde, gialla, rossa, come sulle spiagge italiane dal 2025. Le decide il mare delle dodici, lo stesso dell'app Meteo; le dicono anche la radio e la Gazzetta. Con la gialla si resta dove si tocca, con la rossa non si entra: al terzo fischio un'onda riporta a riva. Nessuno affoga.
- **La scuola di vela**: d'estate, martedì, giovedì e sabato mattina. Tre lezioni sulla carta: vento di fianco, boa controvento, triangolo con il vento che gira. Il numero minimo di bordi è calcolato. A fine settembre, la settimana della vela, con due schede sulle regate del 2005.

## Strada, circoli, bambini [AD-22, 34, 35, 43, 44, 46, 67, 76]

Campana, nascondino e figurine («Facce da Corso», ventiquattro, e la tredici non si trova); tombola e valzer al centro anziani; la conta dei fenicotteri con il binocolo; il tamburo della banda, cinque marce; una commedia nostra in un atto, «U lustru astutatu», con una parte per chi la vuole; la giornalista della TV con la domanda del giorno, in onda alle 19:30; il raduno delle macchine di una volta. In calendario anche arrotino, rigattiere, laurea, notte degli esami, luminarie.

**La dama** ha due tavoli alla Villa, dal lunedì al sabato. Regole italiane: chi può mangiare deve, e deve prendere il più possibile. L'avversario pensa quanto si pensa a quell'età, e si sveglia un poco a ogni partita persa.

## La città d'estate e d'inverno [AD-24]

Una curva sola (`DailyEvents.turisti`, da 0 a 1 secondo il mese) decide quanta gente viene da fuori: due comitive al giorno a gennaio, dieci ad agosto, qualcuna in più a Pasqua e per la festa.

- **I negozi di ricordini** da novembre a marzo sono chiusi quasi a metà («Chiuso per inverno: si riapre con le rondini»); d'estate aprono anche la domenica, fino alle dieci di sera.
- **I lidi** sono aperti solo nella stagione dei bagni: prima risultavano aperti tutto l'anno.
- **Due giornate**: le lucine in piazza da giugno a settembre, i vecchi al sole di mezzogiorno d'inverno.
- C'erano già: botteghe stagionali nei paesi, ferie d'agosto, bar che d'estate chiudono a mezzanotte, voli e aliscafi in più.

## Motori [AD-15, 16, 17, 20, NC3-123, 124]

- **Il pieno, un gesto alla volta**: tappo, erogatore, litri, tappo. Oppure si resta seduti: arriva chi ci lavora, fa lui e pulisce il vetro. Costa quindici centesimi in più al litro. Tutto si può saltare.
- **Il prezzo cambia ogni giorno**, di un decimo in più o in meno; si parte da quello della Sicilia a dicembre 2026. Davanti a ogni distributore un totem dice i due prezzi: da soli e serviti.
- **Il sabato mattina** cercano una mano alla pompa: sei clienti, e chi si ferma al centesimo prende la mancia.
- **Revisione, polizza, bollo** nell'app Mezzi: senza polizza il mezzo resta dov'è, al posto di blocco si paga. La revisione è una prova di frenata.
- **Il meccanico** dice che cos'ha il mezzo, pezzo per pezzo. Si può fare tutto, solo l'urgente, dare una mano, o pagare di più per averlo subito.

## Animali [AD-55 … 58]

- **Quattro colonie di gatti** (Pescheria, Ligny, Villa, Borgo) e chi li conosce per nome. Si riempiono le ciotole, si contano, si porta una gatta dal veterinario e la si riporta. O ci si siede, fermi, finché una si avvicina.
- **Il rifugio «Quattro Cucce»**: un giro con un cane, oppure il colloquio. Cinque domande, e un cane adatto, o il consiglio di aspettare.
- **Il proprio cane o gatto** adesso viene dietro. Ha fame, si annoia, mette il muso. Non scappa e non si ammala per colpa di nessuno.
- **I gabbiani del porto** guardano i panini. Due secondi per accorgersene.

## Notizie e satira [AD-26, 27, 53, 66, 70, 83, 84, 85, NC3-128, 129]

- **La Gazzetta della Falce** ha quattro pagine: prima, cronaca e paesi, sport, tempo e appuntamenti. Le ultime tre si scrivono da sole: cantieri veri, giornate dei paesi, partite, primati, quattro giorni di previsioni. Un registro tiene al massimo ventiquattro fatti, per tre giorni; lo stesso argomento si aggiorna invece di ripetersi. **Nessun giocatore ci finisce con il suo nome se non ha detto di sì** (`/trapani gazzetta nome true|false`).
- **Tre Stelle** e **la chat del quartiere** (app): luoghi e persone inventati, mai un negozio vero. Ogni voce falsa ha la sua smentita.
- **Il lunario**, in fondo all'app Meteo: quattordici detti. Tre sono della tradizione, con la fonte; gli altri sono nostri, e la pagina lo dice.
- **Il cantiere** ha tre pensionati sul marciapiede, mai in strada, mai con caldo, pioggia o allerta.
- **Stagioni** (app): tre cose per mese (`stagioni.json`), che le botteghe mettono in vetrina in quel mese.
- **Filo Lento**: la linea di casa si guasta circa una volta l'anno. Chi preme tasti a caso ci arriva lo stesso; dopo tre visite a vuoto il guasto era in strada.
- **Le cartoline**: un anziano su undici, per qualche giorno, ne ha una in tasca. Otto città, tre modi di rispondere.
- **La granita**: quattro versioni, un rito, una discussione.

## Studiare, leggere [AD-29, 30, 32]

- **Il Polo universitario** ha una porta nostra vicino a Via dell'Università. Iscrizione 156 euro: quello che paga a Palermo chi è nella «no tax area» (`studi.json`). Sei esami, due lezioni per uno; lezioni nei giorni feriali, esami il mercoledì e il venerdì mattina.
- **Quello che si insegna è vero**: trentasei fatti sul territorio, presi da [studi/TRAPANI.md](studi/TRAPANI.md) con le loro fonti. Il corso e chi insegna sono inventati. All'orale si chiede solo quello che è stato detto a lezione: chi ascolta passa, chi tira a indovinare passa una volta su cinque.
- **La laurea** si discute nei giorni in cui in città si laurea qualcuno. Il papiro conta caffè, chilometri, arancine e sconfitte vere del giocatore.
- **Le biblioteche** sono quelle della mappa. Otto libri nostri, uno alla volta per una settimana; chi tarda non paga, aspetta. In sala si può ripassare una lezione.

## Serate e domeniche [AD-31, 33, 41, 45, 50]

- **Cinema**: dove la mappa ha una sala, dalle 20 alle 23. Tre film nostri di otto quadri, che cambiano ogni tre giorni; mercoledì ridotto. D'estate, dal venerdì alla domenica, gratis in piazza.
- **La vasca**: domenica 11–13 e 18–21, nelle strade del passeggio. Una vasca sono 230 blocchi, piano.
- **Il corteo**: alla fine dei matrimoni veri del calendario, dalla chiesa a un ristorante. Le macchine esistono solo dove qualcuno le vede.
- **La corsa del lungomare**: giorno 13 del ciclo, partenza alle 10, 1.140 blocchi. Correre consuma il fiato, camminare lo rende. Chi lo amministra arriva sul podio sei volte su dieci; chi parte a tutta arriva sesto.
- **La gita**: giorno 10, davanti alla scuola. Si conta due volte, poi ne manca uno.

## Chi esce [NC2-21, 22]

La sala colloqui: un tavolo, un orologio, mezz'ora che passa come le altre. Viene chi non ha mollato, o un amico che è in partita, se vuole. Si può promettere qualcosa: stare fuori dai guai, andare a chiedere scusa, cercare un lavoro. La promessa si mantiene o no, e chi ci ha creduto se ne ricorda. L'ultimo giorno al cancello c'è qualcuno.

## Interruttori

| chiave (`config/trapani-mafia.json`) | che cosa | alla partenza |
|---|---|---|
| `everyday.documents` | la carta d'identità che scade | sì |
| `everyday.queues` | la fila agli sportelli | sì |
| `everyday.timing` | quanto è largo il momento giusto: `largo`, `normale`, `stretto` | `normale` |
| `everyday.view` | come ci si vede giocare: `dietro` o `occhi` | `dietro` |
| `vehicles.papers` | revisione, polizza e bollo | sì |

Il nome sulla Gazzetta si cambia con `/trapani gazzetta nome true|false`.

Gli ultimi due di `everyday` valgono per lo schermo di ciascuno.

## Scelte prese, da confermare

Le otto domande dello studio e le altre decisioni, ognuna con la risposta che c'è adesso nel codice.

| domanda | risposta |
|---|---|
| Uffici veri con il loro nome? | Sì gli uffici pubblici; CAF, rifugio, veterinario, linea di casa, sindacato e squadre sono inventati |
| File lunghe come nella vita? | No: brevi, si possono saltare, e si spengono (`everyday.queues`) |
| Acqua e luce che mancano? | Sì, ma un'ora e senza danni |
| Riti di famiglia per tutti? | Comunioni e cresime solo dove si crede; i presepi per tutti |
| Animali di casa? | Due al massimo; seguono, mettono il muso, non muoiono |
| Lavoro stagionale? | Un sistema vero, con il contratto: c'era già |
| Sangue e farmacia di turno? | Stanno con la sanità (fase 27) |
| La carta d'identità scaduta ferma qualcosa? | Notaio e autoscuola, fino alla ricevuta; si spegne (`everyday.documents`) |
| Chi gioca può essere raggirato, o raggirare? | No, mai: la telefonata alla signora non riesce |
| Soldi nello sport? | Nessuno. Il primato vale due righe sul giornale |
| Cintura nera? | Non la dà un gioco |
| Il nome di chi gioca sulla Gazzetta? | Solo con un sì, che si può ritirare |
| Senza polizza? | Il mezzo resta dov'è; si spegne (`vehicles.papers`) |
| Il pesce pescato? | Si cucina o si regala, non si vende |
| Bandiera rossa? | Nessuno affoga: tre fischi e un'onda |

## Che cosa non sappiamo

- Quanto è divertente: gli avversari sono stati fatti giocare tra loro, non da una persona. Dove si può misurare: tre gol a partita nel calcetto, chi è più bravo vince quasi sempre a bocce, le tre lezioni di vela si fanno in 11-18 bordi.
- Quanti campi siano davvero praticabili. Nella mappa della città sono 65; quelli degli altri comuni si giudicano quando ci si arriva, e non sono stati contati.
- Misure minime dei pesci non segnate «verificate», pesi e stagioni.
- Il siciliano di queste pagine, non riletto da nessuno. Undici detti del lunario su quattordici sono nostri: servono quelli veri, da chi li sa.
- Se i mesi della dispensa sono quelli giusti per ogni famiglia.
- Gli orari veri degli sportelli e il numero delle persone in fila.

## Vederla senza il gioco

```powershell
.\gradlew.bat test --tests "*MotoriTest" --tests "*AnimaliTest" --tests "*PromessaTest" -q
python -X utf8 tools/preview_foglio.py motori pagine.png pompa,notte,officina
```

Per una giornata con la sua gente: `CityPreviewTest` e `GenteAnteprimaTest`, poi `tools/preview_gente.py` e `tools/preview_strada.py`, come per [le giornate](GIORNATE.md).
