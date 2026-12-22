# La provincia viva

La fase 20 della roadmap ([ROADMAP.md](ROADMAP.md)), dallo studio [studi/PROVINCIA_VIVA.md](studi/PROVINCIA_VIVA.md) (idee `[PV-n]`): i venticinque comuni del Libero Consorzio di Trapani che vivono anche quando nessuno li guarda, con chi li governa, le loro strade, i loro problemi. Feature `provincia` (l'ultima dell'ordine), dati e mappa nella feature `core`.

**Regole dei contenuti.** Persone, liste civiche, decisioni, chiusure e guasti sono inventati; istituzioni e luoghi hanno il nome vero. Nessuna organizzazione immaginaria sta in un comune reale. Nessuno può comprare voti, accendere un fuoco o avvelenare l'acqua: il gioco non ne ha il modo.

## I dati

| File | Che cosa c'è | Come si rifà |
|---|---|---|
| `data/trapani_mafia/comuni/<id>.json` (25) | codice ISTAT, abitanti al 1° gennaio 2026, km², quota, nome degli abitanti, zona, patrono con data e giorno del ciclo, stile urbano, filiere, peso dei problemi (0-3), viaggio, fonti | `python -P -E tools/gen_comuni.py` |
| `data/trapani_mafia/comuni/provincia.json` | confini veri dei comuni, 2.140 km di strade come rete (3.150 nodi), ferrovia, 17 stazioni, 175 località, la terra oltre il confine | `./gradlew importProvincia` (dall'estratto OSM delle isole) |

- La somma degli abitanti è 410.602; le aree dei confini tornano con quelle ufficiali (scarto massimo 3%).
- I **pesi dei problemi** (acqua, incendi, strade, spopolamento, turismo) sono scelte del gioco fatte su quello che gli studi raccontano, non misure.
- `core/provincia/Comuni` legge i profili, `Mappa` i confini e la rete: `comuneAt(x, z)`, `via(a, b, chiuse)`, `albero(da, chiuse)` per chiedere molti tempi in una volta. Le velocità per tipo di strada sono tarate sui tempi di un router vero (OSRM) verso dodici paesi: scarto medio circa un decimo.
- `core/provincia/Tempo`: il mese di ogni giorno del ciclo, il vento della città, la pioggia e la temperatura della provincia.

## I luoghi: tutta la provincia a scala 1:1 [PV-2, PV-3, PV-4, PV-44]

Si cammina da Trapani a Pantelleria senza cambiare dimensione: 70 riquadri con 352.285 edifici, le strade vere, i campi veri della carta regionale, le quote. Come sono fatti: [CITY_GENERATION.md](CITY_GENERATION.md#la-provincia-v0110-fase-20-pv-2-pv-3-pv-4-pv-44); da dove vengono: [CITY_DATA_SOURCES.md](CITY_DATA_SOURCES.md#tutta-la-provincia-a-scala-11-v0110-fase-20-pv-2). Le tre taglie di area dello studio non servono più: ogni comune c'è tutto. 

## La gente dei paesi [PV-2, PV-43]

`residents/sim/Paesani`: dove arriva un giocatore, i numeri dei registri diventano persone. Una ogni undici alloggi, al massimo 2.600 in un riquadro: circa 24.000 in tutta la provincia (le prove: da 114 a Misiliscemi a 3.600 a Castelvetrano), con casa, famiglia, bar, chiesa e corso del loro paese, lavoro nei negozi, nelle scuole e nei campi della mappa. Il mestiere viene dalle filiere del comune: pescatori a Mazara, contadini nel Belice, cavatori a Custonaci; dove la gente parte ci sono più anziani e più case chiuse, a San Vito e alle Egadi molte case aprono solo d'estate.
- Nascono su un filo a parte (da 0,1 a 2 secondi a riquadro), sempre le stesse nello stesso mondo, e non si salvano; si salva chi ha conosciuto chi (`paesani_legami`). Restano in memoria gli ultimi nove riquadri.
- Il direttore della popolazione muove solo chi ha casa, lavoro, bar o passeggio entro 460 blocchi da un giocatore.
- I contadini vanno nei vigneti, negli uliveti e nei frutteti veri, a squadre fino a nove: zappa in spalla all'alba, controra d'estate, ceste di uva a settembre.
- La sera della festa del patrono il paese è davanti alla sua chiesa.
- A chi vive in un paese si può chiedere com'è viverci (due risposte per ognuno dei venticinque comuni), che cosa c'è di nuovo, com'è il sindaco, e farsi prestare il giornale di zona (`Compaesani`).

## Lo stato

`StatoProvincia` (puro) è la provincia di oggi: per ogni comune chi lo governa, il consenso, cinque indici da 0 a 100 (100 nessun problema), poi le strade, il Consorzio e i fatti degli ultimi quattordici giorni. Vive un giorno alla volta con `fino(day)`; si salva come testo nel mondo (`ProvinciaServer.STATO`) e si manda al telefono di chi apre l'app. Un mondo che lo incontra per la prima volta trova una provincia che ha già vissuto un ciclo.

### Chi governa [PV-10, PV-11]
- `Amministrazione`: sindaco con uno di otto modi di fare (il costruttore, la maestra in pensione, il giovane laureato tornato…), ognuno bravo su un problema e distratto su un altro; giunta da tre a sette con dieci deleghe; consiglio da 10 a 24 seggi (fasce della legge regionale ridotte di un quinto: la fascia più alta ha una fonte, le altre sono da verificare).
- I nomi escono da `NameBank`; un nome che è di un boss (`NomiBloccati`) o di un amministratore vero della provincia (`core/provincia/NomiVeri`, solo impronte SHA-256) viene scartato. Le liste civiche hanno nomi di cose del posto e nessuno richiama un partito (test).
- `Elezioni`: ogni cinque cicli, cinque comuni a ciclo, una domenica di giugno (in autunno dove quel giorno è la festa del patrono); sindaco al primo turno col 40%, altrimenti ballottaggio la domenica dopo; una settimana di campagna; chi ha governato bene viene riconfermato, una volta sola; sei seggi su dieci alla lista del sindaco.

### Il Libero Consorzio [PV-12]
- `Consorzio`: l'assemblea dei venticinque sindaci, il presidente (uno dei sindaci inventati) e dodici consiglieri scelti ogni quattro cicli da sindaci e consiglieri con voto ponderato per fasce di abitanti (nessuna fascia oltre il 35%).
- Tre casse (strade, scuole, ambiente) riempite a ogni ciclo secondo le priorità di chi presiede; ogni mercoledì una proposta, che passa con un terzo dei comuni e più di metà degli abitanti. Le strade che decide di rifare sono quelle del bollettino.

### Il bollettino delle strade [PV-7]
- `Tratte`: provinciali, regionali e statali tagliate in 256 tratti con un nome («SP21, tra Palma e Marausa»).
- `Strade`: con le piogge forti gli allagamenti in pianura e le frane in collina, i cedimenti dove il fondo è finito, i lavori del Consorzio; chiuse o a senso unico alternato, con la data che slitta; il fondo che si consuma e che solo i lavori rimettono a posto. Nessun paese resta isolato (se succederebbe, il tratto resta aperto a senso alternato). `ritardo(comune)` dice quanti minuti in più ci vogliono da Trapani.

- **Si vede per strada** (`ChiusureInStrada`): dove il bollettino dice chiuso c'è davvero qualcosa, cercato sulla strada vera del tratto, lontano dalle case e in piano: la frana sotto il pendio più ripido con terra, ghiaia e massi, l'acqua ferma nel punto più basso, il fondo ceduto, lo scavo dei lavori. Prima, da tutti e due i lati, il cartello del pericolo, le transenne e «Strada chiusa»; dove si passa uno alla volta, i semafori sul carrello. Le auto tornano indietro, aspettano il verde o passano sull'altra metà (`TrafficDirector.ostacoli`).
- **L'asfalto consumato** [PV-5] (`AsfaltoConsumato`): sotto 42 di fondo compaiono buche e rattoppi, sempre negli stessi posti, di più quanto peggio è il tratto; sotto 30 le auto rallentano. Dopo i lavori del Consorzio non ne resta nessuna.

### Le allerte meteo e la Protezione civile [PV-40]
- `core/provincia/Allerte` (puro): gialla, arancione, rossa per la pioggia (14, 28, 45 mm), per il maestrale e per il caldo (35, 38, 41 gradi); con arancione e rossa di pioggia o vento le scuole restano chiuse (circa un giorno a ciclo). Le soglie sono del gioco.
- La pioggia del giorno cade davvero, dall'ora all'ora che dice `Allerte.pioggia` (`events/MeteoDelGiorno`), con i tuoni sopra i 28 mm; `/trapani pioggia <mm>` la cambia a mano per oggi.
- Le parole (`AllerteMeteo`): sul telefono alle 16 del giorno prima e la mattina del giorno, a Radio Ficodindia, sulla prima pagina dei sei giornali, in un riquadro colorato nell'app Provincia, in bocca alla gente. Dicono che cosa fare: dove non passare, che cosa ritirare, a chi bussare.
- **Le strade che si allagano** (`Allagamenti`): in città e nei paesi, sempre le stesse, dove la via è più bassa o quasi al livello del mare e piana per una dozzina di blocchi. L'acqua arriva un'ora dopo la pioggia e se ne va tre ore dopo; transenne e cartelli ai due capi; chi ci passa schizza (`Guadi`).
- **I volontari** (`Volontari`, abito `PROTEZIONE_CIVILE`): tre vicini di casa col giubbotto giallo riempiono i sacchi e li mettono accanto alle porte. Il giocatore può dare una mano (`Sacchi`): quattro sacchi alla volta dal mucchio, accanto alle porte che luccicano; niente soldi, la fiducia di chi abita lì.
- Nessuna simulazione di terremoto, nessun nome di vittime, nessuna alluvione vera ricostruita.

### L'acqua dei paesi [PV-14]
- `Acquedotto` (puro, in `StatoProvincia.acqua`): l'invaso del grande acquedotto che si riempie con le piogge dell'inverno (ci sono annate buone e cattive) e si svuota d'estate, i pozzi, il dissalatore di Trapani che ogni tanto si ferma, quello delle isole. Da qui la pressione ai rubinetti di ogni comune, con le perdite dei tubi e la sete dell'estate; l'indice dell'acqua la segue. Sotto 43 l'acqua va a turni (tre giorni su sette senza, quattro quando è peggio; nei giorni buoni dalle 6 alle 14) finché non risale sopra 52. In 28 cicli un paese è a turni un giorno su dieci.
- **Si vede e si sente**: rubinetti delle case e fontanelle a secco (`Acqua.fuori`, `FontanellaBlock.secca`); sotto 37, nei giorni senza acqua, la **grande autobotte** della Protezione civile (`VehicleType.CISTERNA`, Blockbench) in una via larga e piana vicino alla piazza (`Piazze`), con la coda dei vicini e le taniche delle regole di `civic/Autobotte`: venti litri a testa, l'aiuto ai vecchi per le scale.
- **Il tubo rotto**: ogni tanto scoppia una condotta sotto una via del paese, con il getto, la strada allagata, transenne; con una mano nell'acqua si telefona al servizio guasti e la squadra arriva il giorno dopo con lo scavo e i tubi.
- **Portare l'autobotte** (`GiroAutobotte`): nei giorni asciutti in cui manca chi la guida, dalla pagina del comune un giocatore con la patente la prende a Trapani e la porta fino alla piazza sulle strade vere; benzina rimborsata, stima, la coda che si forma. Nessuno può sporcare o avvelenare l'acqua: il gioco non ne ha il modo.
- Trapani città resta con i suoi turni a quartieri (`civic/TurniIdrici`, fase 19).
- Tutti i numeri sono del gioco. Che Trapani e una ventina di comuni dipendano da un grande acquedotto alimentato da un invaso, e che in città ci sia un dissalatore, viene dagli studi.

### La stagione degli incendi [PV-15] (e base della fase 26 [VF-6, VF-7, VF-14, VF-15])
Pacchetto `provincia/fuoco`. Gli incendi sono eventi del mondo: nessuno nel gioco può accenderne uno e nessun testo dice come si fa. Nessun incendio vero viene ricostruito.
- `Rischio` (puro): il pericolo del giorno da 0 a 100 da stagione, giorni senza pioggia, caldo e vento; per comune conta anche quanto sono puliti i margini. Basso, medio, alto, estremo: nell'app (mappa, tema incendi), alla radio, sul telefono nei giorni estremi.
- `Incendio` (puro): un quadrato di 96 celle di quattro blocchi, ognuna con quello che può bruciare; va col vento e in salita, salta con le faville, rallenta di notte e **finisce sempre da solo**. Con lo stesso seme e lo stesso aiuto è sempre lo stesso.
- `Terreno` legge le mappe: macchia, bosco, incolto, pascolo e grano maturo bruciano; vigne e uliveti quasi niente; case (con otto metri attorno), strade, acqua, terra arata, giardini, parchi e cimiteri mai. Un incendio comincia sempre a più di novanta metri da una casa.
- `Fuochi` decide ogni giorno dove e quando, al massimo due insieme; dopo un po' qualcuno chiama, o chiama il giocatore dal **112**; arrivano le squadre, poi l'elicottero col secchio e, sui più grandi, l'aereo anfibio che viene dal mare (`Volo`, funzione pura dell'orologio, uguale per chi bagna e per chi disegna).
- **Nessun blocco del mondo cambia**: fiamme e fumo li disegna `FuocoClient` (la colonna si vede da chilometri), il terreno bruciato è una tinta sul verde (`Bruciato`) che diventa cenere e poi germogli in quattordici giorni. `tools/tinte_fuoco.py` dà la tinta alle piante del mod, all'erba secca e ai fiori.
- `Squadre`: volontari e forestali con il fuoristrada nuovo (Blockbench, quattro livree) battono il bordo col **flabello**; chi chiede se serve una mano ne riceve uno: tre colpi per chiazza, chi sta nelle fiamme si scotta. Alla fine il grazie conta i metri quadri spenti a mano.
- `Margini`: a maggio e giugno le sterpaglie lungo le strade di campagna, tante quanto il comune è tenuto male; si strappano a mani nude e il pericolo di quel comune scende.
- `/trapani incendio` ne prova uno vicino, `/trapani incendio spegni` li spegne. Con la fase 26 arrivano caserme, evacuazioni, indagini e il grande evento.

### Chi parte e chi resta [PV-16] (con la parte in dati di [PV-29, PV-30, PV-35])
- `Demografia` (puro, in `StatoProvincia.demografia`): un ciclo del calendario è un anno. Ogni giorno, comune per comune, nati, morti, chi parte per il nord o per un paese della costa, chi torna; i numeri si parte da quelli veri dei residenti, i ritmi sono del gioco. In dieci anni i paesi con spopolamento forte perdono circa il 10%, quelli della costa crescono di qualche punto. La somma cambia solo per nascite, morti e viaggi veri (`DemografiaTest`).
- Da lì vengono le **case chiuse** e le **serrande abbassate** (su mille), i **medici** che vanno in pensione e quelli che arrivano, lo **sportello della banca**, la **scuola primaria** rifatta ogni settembre con le regole del DPR 81/2009: classi da 15 a 26 alunni, 10 sulle isole e in montagna, pluriclassi da 8 a 18, altrimenti in deroga. Tutto questo pesa sull'indice dello spopolamento e quindi su chi parte domani.
- **Quali case** (`CaseVuote`): ogni casa ha un suo posto fisso tra mille; quando una famiglia parte se ne chiude un'altra, quando qualcuno torna se ne riapre una, e quelle già chiuse restano chiuse. `LotLife` lo chiede per ogni casa dei paesi: persiane chiuse, nessuna luce, niente panni, serranda giù. Una casa piccola si chiude tutta, un palazzo un appartamento alla volta. In città valgono le abitudini di sempre.
- **Quello che si vede dalla strada** (pezzi della cartella `paese`, `tools/gen_paese.py`, Blockbench): il cartello «Vendesi» o il cartone «Vendo», le assi inchiodate alle porte più vecchie, la cassetta della posta piena di volantini, parietaria, gramigna e capperi ai piedi del muro, «Affittasi» sulle botteghe. Sono allestimenti (`SetUps.Around`): nel mondo non resta scritto niente.
- **Al mare** (`Demografia.seconde`, `stagionale`): una casa su tre a San Vito e a Favignana si apre solo d'estate, poche a Pasqua e a Natale; gelaterie, negozi di ricordi, ristoranti e alberghi in parte chiudono da novembre a marzo con il foglio «si riapre a Pasqua», e chi ci lavora d'inverno è altrove.
- **Chi vive fuori** (`Partiti`): una parte dei giovani tra 19 e 35 anni senza un posto in paese non si incontra per quasi tutto l'anno; torna ad agosto e a Natale, il primo e l'ultimo giorno con la valigia, e racconta dove sta.
- **I servizi** (`Servizi`): dove la banca ha chiuso passa un piccolo autobus una mattina a settimana, con gli anziani in fila prima che apra; sotto i 3.000 abitanti la posta apre lunedì, mercoledì e venerdì; senza medico l'ambulatorio apre due giorni. Chi abita lì lo racconta con i numeri di oggi.
- Nell'app: il tema «chi parte» sulla mappa con chi si svuota e chi cresce in dodici anni, e nella pagina di ogni comune «Chi ci vive» con il grafico degli anni. Nei giornali c'è una nuova materia, la gente.
- Nessun giudizio su chi parte o chi resta, nessun dato personale: le cifre dei residenti sono quelle pubbliche per comune, tutto il resto è inventato.

### Le case a un euro [PV-17] e il prezzo delle case [PV-35]
- `Rinascita` (puro, in `StatoProvincia.rinascita`): nei comuni con spopolamento forte e un centro antico (Buseto Palizzolo, Calatafimi Segesta, Castelvetrano, Partanna, Salemi, Santa Ninfa, Vita) il Comune mette in bando quattro case alla volta, fino a dodici. Prezzo un euro, cauzione che torna, progetto entro un anno e lavori entro tre (un anno è un ciclo): chi non ce la fa la perde. Le prendono anche dieci storie di nuovi arrivati; ogni casa finita porta gente, alza l'indice, chiude una finestra buia in meno. Bandi così ci sono stati davvero a [Salemi](https://livesicilia.it/?p=763982) e a [Calatafimi Segesta](https://www.greenme.it/news/case-a-un-euro-calatafimi-segesta/); prezzi, tempi e persone qui sono del gioco.
- `CaseAntiche`: dodici case vere per comune, scelte dalla mappa: piccole, di una famiglia, vicino alla piazza, con la porta su un tratto di strada piano. Sempre le stesse. Nessuno del paese ci abita e l'app Immobiliare non le offre. Un paese può stare a cavallo di due riquadri di dati: la casa si legge sempre da quello della sua piazza (`CaseAntiche.dati`).
- `Restauro`: la casa blocco per blocco. In rovina le stanze sono vuote, dieci mucchi di macerie al piano terra, un buco nel tetto con il cielo, l'intonaco che cade. Tutto quello che si toglie viene scritto com'era (`case_euro`) e torna al suo posto fase dopo fase; alla fine la facciata prende il colore scelto tra sei. `CaseEuroTest` controlla che della casa non si perda un blocco.
- `Cantiere`: quello che c'è in strada in ogni fase: il cartello «Casa a 1 €» e le assi, poi «Casa assegnata», il cassone, il ponteggio con calce, tegole e betoniera, alla fine due vasi di gerani.
- `CantieriEuro`: la casa si prende dall'app davanti alla porta; una mano su un mucchio riempie un secchio (tre alla volta), il cassone li svuota; le altre fasi si ordinano e si pagano; due muratori del paese lavorano dalle 7:30 alle 16:30; i vicini cambiano tono man mano che la casa va avanti.
- `CenaVicini`: la prima sera asciutta dopo la fine tre tavoli in strada, busiate e cuscus, cinque vicini e una sedia vuota. Chi si ferma mezzo minuto è del paese: stima, confidenza dei vicini, un punto in più a chi resta.
- `Listino`: sei fasce, dalla collina belicina a San Vito e Favignana, messe nell'ordine dei prezzi richiesti per comune su un [osservatorio privato](https://www.mercato-immobiliare.info/sicilia/trapani.html) letto il 21 dicembre 2026 (nessuna tabella copiata; per Gibellina, Poggioreale, Salaparuta, Santa Ninfa e Vita la fonte non dà un valore e la fascia è una scelta del gioco). Gli affitti al mare salgono d'estate. L'app Immobiliare ora funziona in tutta la provincia; postino, corrieri e taxi pensano solo alle case in città.

### La scuola, il medico, le isole: quello che può fare il giocatore [PV-29, PV-30, PV-36]
- **La scuola di ogni paese** (`ScuolaPlan`, dalla mappa): la primaria più vicina alla piazza, il posto dell'autobus davanti, quattro angoli del paese lontani tra loro dove abita qualcuno, ognuno raggiunto da una strada vera, in giro e non avanti e indietro (da 4 a 11 km). Diciassette comuni; a Erice, Valderice, Buseto Palizzolo, San Vito Lo Capo, Favignana, Calatafimi Segesta e Vita i dati della mappa non hanno una scuola vicino alla piazza, e lo scuolabus per ora non c'è: è un limite dei dati, non della realtà.
- **Lo scuolabus** (`Scuolabus`): nei giorni di scuola, dalle 6:20 alle 7:35, chi ha la patente lo prende davanti alla scuola dalla pagina del comune. A ogni fermata aspettano due o tre bambini del quartiere, salgono e restano seduti; la campanella è alle 8:15. Se nessuno lo chiede lo guida l'autista del Comune e si vede davanti alla scuola all'entrata e all'uscita (fino a 13.000 abitanti).
- **«La scuola non si tocca!»** (`ScuolaInStrada`): nei primi giorni di lezione, dove due anni dovrebbero stare nella stessa classe, i genitori appendono un lenzuolo al muro della scuola e mettono tre banchi in strada. Chi passa firma; con le firme il settembre dopo le classi restano intere (`Demografia.Vita.firme`).
- **Le commissioni** (`Commissioni`): a volte una persona anziana ha bisogno delle medicine (la farmacia di turno può essere a due paesi di distanza) o della spesa. Se ne tiene una alla volta, salvata sul giocatore; la busta è un oggetto vero nella borsa, il segnalino è sulla mappa e nell'app c'è il riquadro con la strada. In cambio la benzina, qualcosa dalla dispensa e la stima; chi resta ha un motivo in più per restare.
- **L'ambulatorio** (`Servizi.daldottore`): dove il medico manca, nelle due mattine del sostituto gli anziani del paese sono davanti alla porta.
- **Le isole** (`Isole`): quando la nave non parte, i negozi di Favignana e Pantelleria ricevono ogni giorno meno merce (tutti tranne la pescheria), fino a un ventesimo. La mattina in cui torna mezzo paese è al molo tra le cassette, e la merce è negli scaffali dal giorno dopo; chi porta le cassette del pane da Trapani con la prima corsa le fa aprire subito.
- **Le botteghe dei paesi** (`world/guide/Luoghi`): negozi, bancomat, orari in vetrina, lavoro e insegne ora valgono in tutta la provincia, non solo in città. Un negozio segnato nel fondo del suo edificio si raggiunge dal punto all'aperto più vicino (`Luoghi.davanti`).

### Il turismo sotto pressione [PV-18]
- **Quanta gente** (`core/provincia/Folla`, pura): cento è un paese con letti, parcheggi e spiagge pieni. Ogni comune ha il suo giorno più pieno, poi contano il mese, il giorno della settimana, la pioggia, il maestrale e il patrono; tra luglio e agosto arriva circa il 38% delle presenze dell'anno, come nei dati provinciali. I picchi comune per comune sono del gioco.
- **La marina di ogni comune** (`Marine`, `data/comuni/marine.json`): il punto di mezzo della spiaggia più grande, ricavato dalla mappa: per Castelvetrano, Alcamo, Campobello e Marsala è un paese a parte, chilometri più in là. Si rifà con `TRAPANI_MARINE=1` e `TurismoTest.theSeaOfEveryTown`.
- **Le spiagge** (`world/live/Lidi`): quello che c'era a San Giuliano ora c'è su ogni spiaggia di sabbia della provincia: 247 lidi con ombrelloni, cabine, passerella, bagnino e bandiera, il tratto libero con i teli e le borse frigo, pedalò e canoe, il carretto delle granite, la rete da beach volley dove c'è posto. Sulle spiagge lunghe dei comuni affollati i lidi sono più di quelli segnati sulla mappa. Quanti ombrelloni del tratto libero si aprono lo dice la folla del giorno.
- **Chi viene** (`residents/sim/Villeggianti`): chi ha la casa per l'estate, chi sta in albergo una settimana e chi arriva la mattina con la borsa frigo e riparte al tramonto; sempre gli stessi nello stesso giorno, mai salvati. Fuori stagione e nell'interno poche coppie che guardano le chiese. Anche chi abita nei paesi va al mare vicino a casa, e i ragazzi senza lavoro fanno i bagnini e vendono le granite.
- **Che cosa fa il sindaco** (`Turismo`, puro): il primo giorno pieno decide secondo il suo stile: la navetta dal parcheggio, i posti contati in spiaggia, tutti e due, o niente. In autunno si ripone tutto. Le misure alleggeriscono l'indice, la folla lo pesa.
- **La navetta** (`NavettaPlan`, `Navetta`): dieci linee vere, da un parcheggio lontano dal mare alla spiaggia passando per la piazza. Dalle 9:00 alle 17:30 la può guidare il giocatore: tre giri, chi aspetta alla palina sale e scende davvero.
- **I cartelli** (`AlMare`): «Completo» ai parcheggi, «Oggi posti finiti» all'ingresso dei lidi dalle 10 alle 17. Le auto in sosta e i posti occupati seguono la folla, ora per ora.
- **Un giorno al mare**: l'ombrellone si affitta toccando un lettino (il prezzo segue la folla e il paese), la granita si compra al carretto, a chi è in vacanza si chiede com'è andata e a chi ci vive quanta gente c'è.
- **Il fresco la sera** (`FrescoPaesi`): nei paesi, d'estate, gli anziani portano le sedie davanti alle porte come in città.
- Nell'app: «Quanta gente c'è» in ogni comune con la coda per arrivarci, il tema «turismo» sulla mappa con i paesi più pieni di oggi. In radio le due code più lunghe, nei giornali una nuova materia.

### I raccolti, le cantine e i frantoi [PV-19, PV-20, PV-21]
- **Le filiere** (`Filiera`, `data/comuni/filiere.json`): vino, olio, grano, melone giallo, aglio rosso, capperi, sale, pesce, formaggio, marmo, ortaggi, agrumi. Di ognuna: quando si raccoglie e quando si lavora, che cosa teme (secco, vento, pioggia in vendemmia), quali comuni ne vivono e quanto. L'annata (`annata`) esce dal tempo dei mesi prima; il prezzo (`quota`) va al contrario, così un anno ricco non arricchisce nessuno. Prezzi e pesi dei comuni sono del gioco; i mesi seguono il calendario agricolo.
- **Dove** (`Opificio`, `data/comuni/opifici.json`): 13 cantine nei cortili accanto ai silos che la mappa segna davvero e 12 frantoi accanto a capannoni ai margini dei paesi. Nessuna azienda vera è nominata. Per rifare i dati: `TRAPANI_OPIFICI=1` (o `=coda` solo per i posti in fila) con `FiliereTest.theWorkshops`, poi `build/opifici.json`.
- **Il cortile** (`Opifici`): serbatoi e cartello tutto l'anno; nella stagione pesa a ponte con la colonnina, cassoni e cassette, o macine, pressa, fusti e fari per lavorare di notte. Ci lavorano operai del paese, i contadini arrivano con il raccolto, i trattori aspettano in fila lungo la strada. La cantina chiude alle 19, il frantoio alle 23:30.
- **Una giornata nei campi** (`Raccolta`): si chiede a chi sta lavorando in un campo. Dodici piante a cesta, la cesta si svuota nel cassone, 7,20 € l'una e al massimo dieci: il minimo di una giornata agricola, e chi assume dice subito che il contratto è regolare. Ogni pianta si coglie una volta sola. Chi esce dal gioco viene pagato per le ceste già svuotate.
- **Il conferimento** (`Conferimento`): dalla campagna, ad almeno 800 metri, si chiede il trattore col rimorchio pieno e lo si porta alla pesa. Le curve prese forte fanno perdere un po' di carico. La bolletta dice lordo, tara, netto, gradi zuccherini o resa in olio, e il valore, che va al socio; a chi guida va la giornata.
- Nell'app: «Raccolti», con i dodici mesi di ogni filiera, il prezzo di oggi e gli otto cortili più vicini; in ogni comune di che cosa si vive. I giornali hanno la materia «terra»; ai contadini si chiede com'è l'annata.

### I mercati dei paesi [PV-24]
- **Quali e quando** (`world/live/Mercati`, `data/comuni/mercati.json`): diciotto comuni, una mattina a settimana dalle 7:24 alle 13:12, non a Pasqua né nel giorno del patrono. Il giorno è quello vero per Erice (lunedì), Marsala e Castelvetrano (martedì), Mazara e Alcamo (mercoledì), San Vito e Calatafimi (venerdì), Salemi e Castellammare (sabato), secondo un elenco pubblico con schede dal 2021 al 2026; per gli altri nove è del gioco (`"vero": false`). I giorni veri possono essere cambiati nel frattempo.
- **Dove**: la fila migliore di posti piani su piazze e parcheggi vicino al centro, cercata una volta con `TRAPANI_MERCATI=1` (o il nome di un comune) e `MercatiTest.whereTheyStand`; poi `TRAPANI_MERCATI=libera` toglie i banchi che finirebbero su un lampione o un albero. Il risultato è `build/mercati.json`. I parcheggi si liberano dalla sera prima.
- **Gli ambulanti** (`residents/sim/Ambulanti`): tre compagnie, ognuna in un paese diverso ogni giorno e mai in due posti insieme. Chi vende formaggi il lunedì a Partanna li vende il martedì a Castelvetrano: è la stessa persona, ricorda il giocatore, dice dove sarà domani e di dove è. Il terzo banco è di uno del posto e vende i prodotti del paese (`ShopCatalog.tipici`).
- **Chi compra**: la gente del paese che ha la mattina libera, entro 1.700 blocchi.
- **Il banco del giocatore** (`BancoMercato`): dalla pagina del comune, 15 € per la mattina. Quattro tipi di merce, 64 pezzi l'uno. Si vende finché si resta vicini e c'è gente. Il prezzo: sotto il valore dove quella cosa si produce, dal 20 all'80% in più altrove, secondo la distanza; più se ne vende e meno la pagano. Merce e incasso sono salvati nel mondo e tornano sempre al proprietario.
- Prodotti nuovi: olio nuovo, melone giallo, capperi sotto sale, arance, mostarda di mosto, mortaio di marmo.

### Mazara del Vallo, la flotta e l'asta [PV-22]
- **La flotta** (`world/live/Flotta`, pura): tre gruppi di pescherecci d'altura, sei giorni fuori e tre a casa; col maestrale il rientro slitta. Una volta l'anno il fermo biologico (tre giorni nel gioco). La durata delle uscite è del gioco. I pescatori di un gruppo che è fuori non si incontrano in paese.
- **Il rientro** (`RitornoInPorto`): dalle 15:18 le famiglie aspettano sulla banchina, alle 15:54 gli equipaggi scendono con la borsa, alle 17:06 si va a casa insieme. A chi aspetta, a chi torna e a chi riparte si può parlare.
- **L'asta** (`events/pesce/Asta`, `Banchine`): la stessa di Trapani, ma dalle 16:30 alle 18:00 e con la gente di Mazara; quando rientra un gruppo ci sono più lotti anche col mare mosso. La cassetta si rivende a pescherie e ristoranti di tutta la provincia.

### Il marmo di Custonaci [PV-23]
- La segheria (`Opificio` con cosa `segheria`, `Marmo`) è in un cortile vero accanto ai capannoni della provinciale. Telaio multilame, blocchi, rastrelliera, cassone degli scarti, cartello delle protezioni: otto pezzi in Blockbench (`tools/gen_marmo.py`).
- **Il turno**: si chiede a chi ci lavora, da lunedì a venerdì. Dieci lastre, una alla volta sul cavalletto: le sane sulla rastrelliera, anche con le vene, le crepate nel cassone. 6,80 € per ognuna giusta. Senza casco in testa non si tocca niente; il casco lo dà il capo e resta al giocatore.

### I pacchi tra i paesi [PV-34]
- Dalla pagina del comune in cui ci si trova, dalle 8 alle 17 nei giorni di lavoro (`Commissioni`, tipo `pacco`): si ritira allo sportello e si consegna in giornata a un negozio di un altro paese, tra 4 e 26 km. Il compenso segue la distanza; con le strade chiuse un quarto in più. La destinazione cambia ogni due ore. Nessuna isola.

### La festa del patrono in ogni paese [PV-25]
- **Lo stesso motore di Trapani** (`events/processioni`): `Rito` ora comprende, oltre alle processioni della città, una per ognuno degli altri 24 comuni, nel giorno del suo patrono (`Rito.paesi`). La vara esce alle 19 d'estate e alle 16:30 d'inverno, la portano otto del paese, dietro c'è la banda, e chi guarda aspetta lungo i muri. Nessuna immagine sacra: forme coperte da un panno, come per i Misteri. Quattro vare: santo, santa, Madonna, Crocifisso.
- **Il giro** (`processioni/paesi.json`): dalla chiesa più grande vicino al centro, attorno al paese e ritorno, da 480 a 1.230 metri sulle strade vere. È del gioco, non è l'itinerario della processione vera. A Vita e Misiliscemi, dove la mappa non ha chiese vicine, parte dalla piazza. Si rifà con `TRAPANI_FESTE=1` e `FestaPaeseTest.theWays`.
- **Le luminarie** (`FestaPaese`): fino a undici archi sul giro, accesi dalle 17 della vigilia; nei vicoli la fila va da muro a muro, nelle strade larghe ci sono i pali e il rosone. Vicino alla chiesa la cassa armonica e quattro banchi; la calia si compra toccando il banco.
- Campane alle 8 e prima dell'uscita, fuochi un quarto d'ora dopo il rientro.

### Il torneo dei paesi [PV-28]
- **Il calendario** (`Torneo`, puro): quattro gironi da sei, cinque giornate, semifinali e finale tra ottobre e giugno; gli stessi risultati in ogni mondo. Le squadre sono tutte inventate. È derby quando i due paesi distano meno di 9,5 km.
- **La partita** (`Partita`): alle 15:30 sul campo della mappa più vicino al centro di chi gioca in casa, con porte e righe; sei contro sei in maglia, il pallone, il pubblico del paese, le reti annunciate a chi è lì. Chi gioca abita sempre nel paese di casa: è un limite.
- Nell'app la pagina «Torneo» con giornate e classifiche, e la squadra in ogni comune. Derby, semifinali e finale finiscono sui giornali.

### Associazioni e sagre [PV-26, PV-27]
- **Le associazioni** (`Soci` i fatti, `Associazioni` il gioco): in ogni paese Pro Loco, banda, portatori del patrono e squadra. Nomi e presidenti sono inventati. Dalla pagina del comune si prende la tessera, al massimo sei; la mattina dell'impegno arriva un messaggio. Nessuna paga: si diventa conosciuti, da socio a colonna.
- **Gli impegni**: alla sagra si servono dieci piatti, tre alla volta, passando vicino alla gente; la domenica mattina si batte il tempo con la banda, chinandosi quando compare la nota (almeno 9 su 14); il giorno del patrono si cammina 75 secondi accanto alla vara; quando la squadra gioca in casa si sta a bordo campo. Chi non è socio può farli lo stesso.
- **Le sagre** (`Sagre`): ventitré, una per paese in un fine settimana, dalle 18:30 alle 23:12, di quello che il posto coltiva o cucina. Giorni e nomi sono del gioco. San Vito Lo Capo non ne ha: ha già il suo festival. Pentolone, tavolate con le panche, un banco, cassa armonica, tre ai fornelli e le famiglie attorno. Un piatto costa 4 €.

### Il municipio, il voto, i figli lontani [PV-31, PV-42]
- **Lo sportello** (`Pratica` i tempi, `Municipio` il gioco): davanti al municipio di ogni paese, dal lunedì al venerdì 9-13 e il giovedì anche 15-17. Residenza (serve una casa lì), posto fisso al mercato per un anno (serve una marca da bollo da 16 €, dal tabaccaio), segnalazione all'ufficio tecnico. Una pratica su tre ritarda di un giorno, con la sua scusa. I giorni d'attesa sono del gioco. Nessuna scorciatoia.
- **Il voto**: chi è residente vota al municipio dalle 7 alle 22, al primo turno e al ballottaggio. Si salva solo che ha votato, mai per chi. I voti si contano nella notte: il risultato si sa la mattina dopo (prima il gioco lo diceva la mattina stessa del voto).
- **I figli lontani** (`Partiti`): a un genitore si chiede dei figli che vivono fuori e, quando non sono tornati, si porta alla posta il loro pacco; uno a settimana.

### Le corriere e i pendolari [PV-6]
- `core/provincia/Corriere` (`comuni/corriere.json`, da `tools/gen_orari_corriere.py`): dieci linee delle «Autolinee Poiana» (inventate, C1-C10) con tappe, minuti sulla rete vera, prezzi e partenze per inverno, estate e festivi, più la S1 che sostituisce il treno. Dentro la città sono linee di `Linee` come gli autobus (`city-data/atm/corriere.json` + `./gradlew importBus`): si vedono arrivare al Terminal, stanno sui tabelloni e nell'app Partenze, scioperano, fanno ritardo.
- Il mezzo è `VehicleType.CORRIERA` (Blockbench, `tools/gen_veicoli.py`): quattro livree, compagnia dei paesi, navetta di Birgi, gite, sostitutivi.
- `core/provincia/Pendolari` (`comuni/pendolari.json`, da `tools/gen_pendolari.py`): gli spostamenti tra i 25 comuni per studio e lavoro dal censimento ISTAT 2011 (15.397 persone verso Trapani). I pendolari di `Visitors` vengono dai paesi in queste proporzioni, con la loro corsa e il ritardo di oggi; `Compaesani` li fa parlare del viaggio e del paese.
- `viaggi/Rotte` (puro): da ogni fermata a ogni altra, con corriere, treni e navi, andata e ritorno; `qui(x, z)` dice a quali fermate si è, `prossima(...)` la prossima corsa.
- **Si arriva davvero** (`viaggi/Provincia`, `Gite`, `Arrivi`): il biglietto si compra dall'app a una fermata, in stazione o al porto; vale per la prossima corsa e passa a quella dopo se non ci si è; chi gioca da solo può sedersi ad aspettare. Durante il viaggio si legge la pagina del paese con la sua cartolina, poi si scende alla sua fermata vera, con l'orologio dove la corsa arriva. Da lì si torna, o si va avanti.
- `core/provincia/Fermate` (`comuni/fermate.json`, da `tools/gen_fermate.py`): la fermata di ogni comune servito, quella vera di OpenStreetMap quando c'è, sulla strada più larga e piana vicino al centro; le stazioni; i moli delle isole; e per ogni linea la strada per cui la corriera entra ed esce dal paese.
- `viaggi/CorriereInPaese`: all'ora dell'orario, col ritardo di oggi, la corriera si vede entrare in paese, si ferma con le porte aperte e riparte; chi sale paga a bordo. Il palo della fermata porta il numero della linea e, letto, le prossime corse (`usi/Palina`).

### Le strade tra i paesi [PV-38]
- **Il traffico** (`vehicles/TrafficDirector`) segue le strade dell'insieme di dati in cui si trova e passa dall'uno all'altro. Fuori dalle case la velocità dipende dalla strada (da 0,36 blocchi a tick sulle strade comunali a 1,05 in autostrada) e dalle curve; chi sta dietro a un mezzo lento lo sorpassa se per novanta blocchi non arriva nessuno. `ParkedCars` mette le auto in sosta nei paesi, anche nelle vie strette a senso unico, con due ruote sul marciapiede.
- **Il trattore** (`VehicleType.TRATTORE`, `tools/gen_veicoli.py`): di giorno, in campagna, mai nella controra d'estate; il rimorchio gira sul gancio e porta fieno da maggio a luglio, uva a fine agosto e settembre, olive da ottobre a dicembre.
- **Le greggi** (`personaggi/fauna/Greggi`, `tools/gen_gregge.py`): in un quadrato di un chilometro e mezzo su tre o quattro c'è un gregge, con un pascolo per la mattina e uno per il pomeriggio, trovati sulla mappa; alle 10:36 e alle 16:24 si sposta, se può attraverso una strada. Il pastore è un contadino del paese più vicino.
- **Il navigatore** (`world/route/GrandeVia`): vie del paese, poi la rete della provincia (`Mappa.via`, senza i tratti chiusi oggi), poi le vie dell'arrivo; dice solo dove la strada cambia nome o gira.

### I porti minori [PV-37]
- `world/gen/Porti` (`provincia/porti.json`): sedici porti, da Mazara a Scauri. Vicino all'acqua il terreno è banchina, con il cordolo, le bitte, i copertoni e, dove ci sono i pescatori, reti, nasse e ancore; lungo le banchine stanno i gozzi e **i pescherecci d'altura** (Blockbench, `tools/gen_navi.py`), ventotto lungo il porto canale di Mazara e una ventina nel porto nuovo. Ci si può salire: il ponte è fatto di blocchi che non si vedono, la barca la disegna `PescherecciRenderer`.
- `Foci` (importatore): dove un fiume o un canale della mappa arriva al mare alla sua stessa quota, il mare ci entra: il Mazaro, il Belice, il Modione.

### La ferrovia e il mare [PV-8, PV-9, PV-36]
- `Milo`: i lavori della linea via Milo giorno per giorno, con gli intoppi; il collaudo; la riapertura di sabato. `gameplay.miloCycles` dice quanto dura (0: mai). Finché è chiusa gira la S1, che quattro volte su dieci è puntuale e una su dodici non passa.
- `Mari`: sei collegamenti con la loro stagione e il vento che li ferma; le scorte di Favignana e Pantelleria, che senza nave calano.
- `Testate`: i sei giornali di zona, tutti inventati (nomi cercati sul web il 21 dicembre 2026). La prima pagina nasce dai fatti degli ultimi tre giorni della sua zona, il più importante davanti; il commento è nel tono della testata; due cittadini rispondono alla domanda del giorno. Senza notizie c'è sempre una notizia. Testate disegnate da `tools/gen_testate.py`; schermo `GiornaleZonaScreen`.
- `Bollettino` e `RadioFicodindia`: strade fuori posto, mare e una chiusura, alle 7:30, alle 13 e alle 18:15 per chi è su un mezzo, con la sigla composta da zero; le stesse parole nella pagina Strade.
- `Sedute` [PV-32]: una seduta ogni quattro settimane per comune, di giovedì alle 18:30 (o il giorno buono più vicino), con i due problemi più pesanti, a volte il bilancio e sempre una curiosità; senza metà dei consiglieri non comincia. I punti approvati aiutano il problema di cui parlano. Nell'app si segue in diretta.
- `Opere` [PV-41, PV-33]: undici tipi di opera con progetto, gara, lavori, fermi, collaudo e inaugurazione; il decoro delle strade e i giorni senza raccolta.
- `Agenda`: patroni, votazioni, sedute, inaugurazioni, assemblee e inaugurazioni dei prossimi giorni.

## Sul telefono

L'app **Provincia** (`provincia/client/ProvinciaApp`) ha sette pagine, con l'**edicola** dei sei giornali: la **mappa** disegnata dai dati (`CartaProvincia`: zone o un problema a colori, strade, ferrovia, tratti chiusi, il giocatore; si tocca un comune per aprirlo), le **strade**, gli **orari** di corriere, treni e mare, l'**agenda** delle due settimane, il **Consorzio** con l'emiciclo, le casse e le delibere, i **comuni**. La pagina di un comune comincia da oggi (abitanti, patrono, problemi, sindaco, voto, giunta e consiglio, ultime notizie) e continua con le pagine degli studi (`memoria/client/PagineProvincia`).

## Prove e anteprime

- `TurismoTest`: la curva dell'anno, le misure dei sindaci in otto anni, le spiagge e la marina di ogni comune, la navetta e i cartelli sulle strade vere. `VilleggiantiTest`: la giornata di chi viene. `TRAPANI_PAESE="estate/san_vito_lo_capo"` e `TRAPANI_ESTATE=1` mettono cartelli e bagnanti nelle anteprime.
- `ServiziDiPaeseTest`: i giri degli scuolabus, il lenzuolo e i banchi sul muro di 14 scuole su 17, le porte di 329 farmacie e negozi, le cassette sui moli delle isole. `CityPreviewTest` con `TRAPANI_PAESE="scuola/santa_ninfa;molo/favignana"` li mette nelle anteprime; `GenteAnteprimaTest` con `TRAPANI_GRUPPO="x,z,verso,da,a,quanti,attività;..."` ci mette un gruppo di persone.
- `ComuniProfiliTest`, `ProvinciaVivaTest` (28 cicli simulati in due secondi: nessun paese isolato, casse mai sotto zero, sindaci che cambiano, stato che si salva e riprende uguale).
- `ProvinciaAnteprimaTest` scrive lo stato di un giorno in `build/anteprime-provincia`; `tools/preview_provincia.py` ne disegna la mappa e le pagine del telefono con le misure e i caratteri del gioco (`tools/telefono.py`): `reports/provincia/`.
- Niente di questo è ancora stato visto dentro il gioco.
