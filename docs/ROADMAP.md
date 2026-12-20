# Roadmap

Stato a v0.10.0 (2026-12-14); la v0.11.0 è in corso. ✅ fatto e verificato · 🟡 parziale · ⏳ da fare.

Le fasi 9-17 vengono dagli studi del 14 dicembre 2026 in [docs/studi](studi/): i numeri tra parentesi quadre rimandano alle idee numerate di ciascuno studio. La qualità finale, prima fase 18, è ora l'ultima, la fase 33: il collaudo con l'autotest si fa alla fine di tutto. Le fasi 19-32 vengono dai quattordici studi del 20 dicembre 2026 (strade e logistica, provincia viva, casa, commercio, chiese e Caritas, politica, terra e impresa, vigili del fuoco, ospedali e 118, forze armate, armi civili, droghe e dipendenze, Capodanno, vita di tutti i giorni): 719 idee numerate, da fare dopo le fasi in corso. La roadmap si segue per intero: le fasi aggiunte non sostituiscono nessuna voce precedente.

## Fase 0 — Analisi e base tecnica ✅
Napulicraft analizzato (architettura, API 26.4), versioni verificate (MC 26.4, Loader 0.20.1, Loom 1.19.7, Fabric API 0.169.4+26.4, Gradle 9.8.2, Java 25 via toolchain), progetto a feature, test JUnit, autotest client. ⏳ server dedicato (serve accettazione EULA da parte del proprietario).

## Fase 1 — Nucleo della città ✅🟡
✅ dimensione e generatore, importer OSM riproducibile, 5.306 edifici in 11.038 lotti, 4.914 tratti di strada, aree, mura, POI, porto, saline, monumenti riconoscibili, accesso alla città, report e mappe di controllo.
✅ insegne dei negozi con i nomi reali, targhe di vie e monumenti (v0.2.0).
✅ paline alle fermate reali con i numeri delle linee, campane delle chiese del centro a mezzogiorno e alle 19, mulini a vento delle saline, barche ormeggiate lungo i moli reali (v0.3.0).
⏳ DEM e Monte Erice, cartelli stradali, stanze negli interni (scale e arredi fatti nella v0.2.0), modelli fatti a mano dei monumenti principali (Blockbench/strutture NBT), riempimento procedurale dichiarato per le zone periferiche senza edifici in OSM, exclave rurale del comune.

## Fase 2 — Popolazione ✅🟡
✅ censimento, identità, famiglie, professioni, routine, dialetto con sottotitoli, relazioni, persistenza, NPC autonomi che conversano.
✅ eventi cittadini: Processione dei Misteri e festa della Madonna (v0.2.0).
⏳ eventi familiari (pranzi della domenica, compleanni, matrimoni), invecchiamento, nascite e morti, amicizie e rivalità che evolvono tra NPC, turisti con comportamenti propri, animazioni (mangiare, telefono; sedersi sulle panchine c'è dalla v0.3.0), varianti di corporatura.

## Fase 3 — Vita economica ✅🟡
✅ portafoglio, registro, negozi con scorte e incassi, cibo, bancomat, lavori di consegna; stipendi per ruolo, case in affitto o acquisto su lotti reali con protezione, attività commerciali rilevabili con incasso (v0.2.0).
✅ mutui per le case (v0.2.0).
⏳ gestione attiva delle attività, appalti per imprenditori, NPC imprenditori.

## Fase 4 — Telefono e vita sociale ✅🟡
✅ smartphone, messaggi, contatti, portafoglio, mappa, notizie, missioni, inviti della famiglia.
✅ messaggi tra giocatori e telefonate ai contatti (v0.2.0).
⏳ chiamate dei cittadini al giocatore, agenda, gruppi, fotocamera, pizzini archiviati in un'app.

## Fase 5 — Organizzazioni e narrativa ✅🟡
✅ scelta iniziale, 4 organizzazioni fittizie, gradi, reputazioni, relazioni dinamiche, prima missione con alternativa morale; "Sistema della Busta" con comitati di strada e possibilità di pagare al posto dei commercianti, carriera per gradi (appalto, riunione delle famiglie, voci, bivio) e tre finali (v0.2.0).
✅ sezione documentaria Memoria con fonti (v0.2.0).
✅ beni confiscati restituiti alla città con volontariato (v0.3.0; vedi CIVIC.md).
⏳ mercato clandestino astratto, rivalità con conseguenze sul quartiere, personaggio femminile originale ispirato alle fiction (non Rosy Abate).

## Fase 6 — Forze dell'ordine e giustizia ✅🟡
✅ professioni, turni, ruolo con primo turno, reputazione con la giustizia, denuncia; reati con testimoni (omertà dei membri delle organizzazioni), livello di ricerca, inseguimento e fermo non violento, consegna spontanea, centrale reale, avvocato del censimento, oblazione, processo per direttissima con dichiarazioni, multe, lavori di pubblica utilità, pena sospesa, cella con modalità Avventura, cauzione con obbligo di firma, casellario nel telefono; indagini procedurali con bacheca per forze dell'ordine e giornalisti (v0.2.0).
✅ pattuglie senza ricercati (v0.2.0).
✅ truffe online della Polizia Postale tra i casi d'indagine (v0.2.0).
⏳ casi in più fasi, udienze rinviate.

## Fase 7 — Veicoli e mobilità ✅🟡
✅ motorino, motocarro e utilitaria guidabili con chiavi vendute dai concessionari reali; traffico di auto, motorini e motocarri sulla rete stradale reale (corsia di destra, sensi unici, incroci); autobus che si fermano alle fermate reali e accettano passeggeri; reato di investimento (v0.2.0).
✅ auto parcheggiate lungo le vie (v0.2.0).
✅ taxi dal telefono con percorsi stradali reali (v0.2.0).
✅ semafori nelle posizioni reali (v0.2.0).
✅ linee reali degli autobus dai dati OSM, sorpasso dei veicoli lenti (v0.3.0).
⏳ precedenze agli incroci senza semaforo, carburante; i pedoni che aspettano il verde (la lanterna per loro c'è, dalla v0.11.0, sul palo di ogni semaforo).

## Orientarsi in città (richiesta del 14 dicembre 2026) ✅
✅ (v0.6.0) Comando per andare in un punto preciso di Trapani: una via (con il **numero civico**, o il più vicino se quel civico non c'è), una **piazza**, un **quartiere** o una borgata, con i suggerimenti dei nomi mentre si scrive e la ricerca tollerante (maiuscole, accenti, «via» sottinteso); se ci sono vie omonime in altri comuni vince quella di Trapani. Configurabile per i server.
✅ (v0.6.0) **HUD del luogo**: un riquadro discreto e attivabile con un tasto che mostra dove ti trovi: via e civico più vicino, quartiere e comune, l'edificio o il luogo in cui sei o davanti al quale ti trovi (monumento, chiesa, negozio con il nome reale, piazza, giardino, porto, saline, mare) con le sue caratteristiche (tipo, piani, altezza, aperto o chiuso).

## Fase 8 — Completamento del territorio 🟡
✅ Copertura verificata del territorio comunale (v0.11.0, `TerritorioTest`, [rapporto](../reports/copertura-territorio.md)): il corpo principale del comune (35,5 km²) è tutto nella regione generata; l'exclave di Fulgatore (145 km², nell'interno a est) resta fuori ed è nella fase 12.
✅ Audit delle strade percorribili (v0.11.0): il 99,9% dei chilometri che si guidano nel comune è un'unica rete; un solo pezzo staccato più lungo di 50 m.
⏳ Dettagli architettonici: continuano nelle fasi 14 e 15.

## Fase 9 — Trapani viva ⏳ (da [studi/TRAPANI.md](studi/TRAPANI.md))
✅ Misteri: chiesa di partenza configurabile, Purgatorio o Collegio dei Gesuiti come nel 2026 (v0.3.0) [5].
✅ Settimana Santa completa (v0.11.0) [5]: le due Madri Pietà del martedì e del mercoledì con lo scambio del cero, i venti gruppi dei Misteri con i loro ceti sugli itinerari ufficiali del 2025 e del 2026 (6 km), la sosta di notte in piazza Vittorio Emanuele, il rientro dalle 8:30, la ciaccula, l'annacata, la vutata, Pasqua. Codice completo, da guardare nel gioco.
✅ Agosto della Madonna: processione serale e fuochi a mezzanotte (v0.3.0-0.4.0), Sant'Alberto patrono (v0.5.0); la quindicina, con i fedeli che la sera salgono all'Annunziata, e la notizia della festa gemella di La Goulette (v0.11.0) [6].
✅ Saline al lavoro (v0.11.0) [3]: l'anno del sale in cinque stagioni (`SaltYear`): i cumuli crescono sulle aie a luglio e agosto, in autunno si coprono di tegole un pezzo al giorno, d'inverno si vendono; le file di mucchietti avanzano nelle caselle; annate buone e magre secondo il vento, sulla Gazzetta; il turno da salinaro per il giocatore, con la *mamma caura* da non bucare. Museo del Sale, mulini e fenicotteri c'erano già. Da guardare nel gioco.
✅ Marineria: i pescherecci escono all'alba con un pescatore ai remi e tornano a metà mattina, fermi col maestrale (v0.5.0) [8].
✅ Vendita del pesce al rientro sulla banchina, controlli della Capitaneria, prezzo che segue il mare, fermo per il caro gasolio con il presidio e le firme (v0.11.0) [8]. Da guardare nel gioco.
✅ Rete degli autobus completa (v0.11.0) [4]: 17 linee vere con le loro vie, orari invernali, estivi e festivi, minibus elettrici sulle linee del centro, terminal con gli stalli, gente a bordo e alle fermate, paline con gli orari, linee 2 e 10 gratis la notte dei Misteri. In più i parcheggi con gli stalli e le auto. Da guardare nel gioco.
✅ Giornate di crociera e aeroporto di Birgi (v0.11.0) [9, 10]: la nave di 148 m che entra in porto, accosta e riparte; banchina con passerella, banchi, pullman e taxi; il giocatore che fa da guida; aerei in cielo, navetta per Birgi, turisti con la valigia. Da guardare nel gioco.
✅ Quartieri con un carattere e lavoro realistico (v0.11.0) [7]: dodici quartieri con famiglie, età e mestieri propri, quello che ne dicono i loro abitanti, il bosco dei cento bambini a Fontanelle Sud; occupazione al 46%, 34% tra le donne; 3.600 cittadini.
✅ Figli lontani (v0.11.0) [20]: i genitori ne parlano, loro tornano per la Madonna e a Natale, e si può aiutare con il pacco da giù. Da guardare nel gioco.
✅ Orologi sulla Torre dell'Orologio che segnano l'ora del gioco (v0.3.0) [11].
✅ Mura di Tramontana come bastione sul mare: camminamento a livello della città, parapetto, scogli più in basso, scalette verso il mare, panchine che guardano il mare; la passeggiata della sera ci passa già (v0.7.0) [12].
✅ Quadrante della Luna che segue la fase lunare del gioco (c'era già) [11]; estate a Villa Margherita (v0.11.0) [13]: l'opera del Luglio Musicale nel teatro della Villa con tre cantanti, il pubblico sulle panche e una musica nostra, la fiera di Trapani Comix & Games a maggio, gli anziani all'ombra dei ficus nella controra d'estate; cantiere della Colombaia (v0.11.0) [14]: ponteggi sulla torre e la scheda nell'app Storia sul carcere chiuso nel 1965. Restano le barche di servizio e il museo a lavori finiti. Da guardare nel gioco.
✅ Funivia Trapani–Erice (v0.11.0) [1, 16]: la linea di OpenStreetMap con i suoi diciassette piloni, la fune che li scavalca, quarantasette cabine da otto posti che seguono l'orologio, le due stazioni con la ruota, il magazzino e la terrazza sulla piana; orari 2026, chiusa con il maestrale e per i lavori alla fune; biglietti alla macchinetta, si sale, si arriva o si chiudono gli occhi. Da guardare nel gioco.
✅ Aliscafi per le Egadi (v0.11.0) [2]: sette corse al giorno tra il bacino del terzo pontile e Favignana, nessuna con il maestrale; si sale con il biglietto sul ponte di poppa e, fuori dal porto, la giornata sull'isola scelta si racconta su una cartolina (salto di tempo dichiarato; le isole costruite restano nella fase 12). Da guardare nel gioco.
✅ Treni per Marsala (v0.11.0) [18]: la ferrovia della mappa da Trapani a Paceco e oltre, un binario solo con l'incrocio a Paceco, tre corse al giorno di un treno regionale inventato; si sale con il biglietto, si scende a Paceco o si prosegue per Marsala (giornata raccontata su una cartolina, come le Egadi). Da guardare nel gioco.
✅ Paesaggio sonoro e giornate di vento (v0.11.0) [26, 27]: le sirene degli aliscafi agli orari, l'opera dalla Villa, i cori dallo stadio la domenica, i rulli della funivia, le pale dei mulini che scricchiolano; con il maestrale le onde si rompono sulle Mura di Tramontana e funivia, aliscafi e pescherecci restano fermi. Da guardare nel gioco.
✅ Misiliscemi (v0.11.0) [22]: i cartelli all'ingresso delle sue borgate con il nome del comune, e nel riquadro del luogo Salinagrande o Pietretagliate «comune di Misiliscemi» invece di «fuori dal comune». Restano il lido di Marausa e il punto del relitto romano.
✅ "Trapani che non c'è più": app Storia con dieci schede e fonti (v0.4.0) [28].
⏳ Misiliscemi: cartelli di confine, Rilievo, Locogrande e Marausa indicati come altro comune [22].

## Fase 10 — Società civile e antimafia ✅ (da [studi/MAFIA_E_ANTIMAFIA.md](studi/MAFIA_E_ANTIMAFIA.md))
✅ beni confiscati restituiti alla città: targa, volontari, volontariato del giocatore (v0.3.0).
✅ termini corretti: «collaboratore di giustizia» per l'ex affiliato che parla, testata di fantasia per le notizie (v0.3.0).
✅ Le fasi vere della confisca: sigilli, amministratore giudiziario, confisca, bando, cantiere, apertura, con l'uso scelto secondo i bisogni del quartiere (v0.3.0) [1].
✅ Proposte dei giocatori al bando del Comune dall'app «Comune» (v0.4.0) [2].
✅ Senza proposte il bene si degrada: bando aperto, poi abbandono con cartello e ragnatele finché arriva un progetto (v0.8.0) [2].
✅ Memoria: i luoghi reali della città intitolati alle vittime, con l'indicazione per andarci (v0.3.0).
✅ Beni che diventano presidi pubblici (v0.11.0): nei quartieri a più di 900 blocchi da ogni caserma il bene confiscato diventa un presidio della Polizia Municipale, con due vigili dentro, e lì intorno le pattuglie passano il doppio delle volte [3]. Campo di volontariato (v0.11.0) sulla tenuta confiscata nel grande uliveto a est della città, affidata alla cooperativa immaginaria «Terra Ritrovata»: due giorni per il grano e due per le olive, i ragazzi della città al lavoro con chi li guida; il giocatore lavora con loro una mattina e riceve solo il saluto di chi gli era accanto, mai denaro [4].
✅ L'impresa confiscata che resiste al boicottaggio (v0.11.0): la «Calcestruzzi Falce Nuova», inventata, in un lotto industriale senza nome sulla Strada Mazara-Erice (silos, torre di betonaggio, nastro, box degli inerti, ufficio con la targa); servono cinque ordini a ciclo: i carichi comprati dai giocatori, i muratori convinti a rifornirsi lì (contano a ogni ciclo), il Comune quando il comitato è forte. Un ciclo che regge e gli ex dipendenti fondano la cooperativa: l'impianto passa al riciclo degli inerti, la targa cambia, il giornale lo racconta [5].
✅ Commercio libero: vetrofania sui negozi del comitato con effetto soglia; chi rifiuta la busta aderisce (v0.5.0) [6, 8].
✅ Accompagnare chi denuncia: associazione antiracket di fantasia, sostegno con la spesa e le visite, accompagnamento al Palazzo di Giustizia il giorno dell'udienza, denuncia confermata o ritirata (v0.7.0) [8].
✅ Adesivi all'alba: evento unico, adesivi listati a lutto con slogan originali per cinque giorni, il comitato cresce, la città ne parla, i giocatori ne attaccano altri (v0.8.0) [7].
✅ Testimoni protetti (v0.11.0): un commerciante su tre che conferma la denuncia parte con tutta la famiglia per un ciclo, con il programma di protezione; il numero non risponde, la casa resta buia, la bottega chiusa; poi il ritorno, raccontato dal giornale. Un costo, non un premio [9]. Collaboratori di giustizia (v0.11.0): pena ridotta di due terzi, ma un nome di copertura, il verbale da rendere a un magistrato entro tre giorni, due cicli lontano dalle strade dell'organizzazione, messaggi ostili (solo parole); chi commette altro, rientra in un gruppo o non rende il verbale perde i benefici e la pena condonata torna come accusa [10].
✅ Inchiesta giornalistica in più puntate (v0.11.0): per i giornalisti, tre puntate su un appalto immaginario vinto da una ditta inventata (prestanome di un'organizzazione del gioco); per ognuna un atto pubblico da un impiegato e due conferme da fonti fidate, mai si pubblica senza; rischi: telefonate anonime, querela temeraria che fa aspettare la puntata dopo, pubblicità ritirata; aiuti: l'avvocato, i colleghi che rilanciano quando la città si fida; dopo la terza la Prefettura chiede gli atti [11]. Radio Tramontana (v0.11.0), la radio di quartiere inventata: in onda ogni sera dalle 18 alle 20, cronaca e satira sui capi inventati sempre con una contro-voce; il giocatore va in onda una volta al giorno; per una settimana i commercianti rifiutano la busta più spesso; il rischio è un'antenna danneggiata o una scritta sulla saracinesca, mai violenza mostrata, e la città paga la riparazione [12].
✅ 21 marzo: giornata senza incarichi delle organizzazioni, corteo silenzioso da Piazza Garibaldi a Piazza Vittorio Emanuele, minuto di silenzio, invito ad aprire la Memoria, nessun premio (v0.3.0) [13].
✅ La scuola che fa memoria (v0.11.0): al giorno 8 del ciclo una quinta del liceo va con l'insegnante a un bene confiscato aperto (o allo sportello antiracket, se non ce n'è ancora); il giocatore può raccontare ai ragazzi cos'era quel posto, e allora nessuna organizzazione li convincerà più [14]. Reclutamento e alternative (v0.11.0): una volta a ciclo ogni organizzazione con meno di dieci membri cerca un giovane senza lavoro o di scuola nel suo distretto; dove ci sono doposcuola, biblioteche e centri giovanili nei beni confiscati e palestre della mappa ne trova meno; l'app «Comune» mostra il rischio quartiere per quartiere [15].
✅ Il prezzo dell'appalto (v0.11.0): ogni appalto vinto con la busta costa dopo: tre giorni dopo Via Fardella è di nuovo in cantiere, sei giorni dopo il tetto della scuola perde e i ragazzi restano a casa; con prove alla Prefettura (la terza puntata di un'inchiesta, un sequestro) e due appalti truccati arrivano gli ispettori per una settimana, poi lo scioglimento: commissione straordinaria per due cicli, niente concerti né mostre, pratiche del Comune lente [16]. Interdittiva antimafia (v0.11.0): la ditta dell'inchiesta è interdetta per due cicli, nessun funzionario firma più per la sua organizzazione e chi ne fa parte incassa meno dalle sue attività [17]. Segui il denaro (v0.11.0): per le forze dell'ordine, redditi e visura dei beni da due impiegati, il parente prestanome che ammette, il magistrato che chiede il sequestro se i beni superano di molto dieci anni di redditi; la casa entra nel percorso dei beni confiscati [18].
✅ Lenzuola ai balconi dopo un tentativo di estorsione denunciato (v0.5.0) [19].
✅ Casi irrisolti che si riaprono (v0.11.0): un caso fallito va in archivio e torna sulla bacheca da due a quattro settimane dopo, quando emerge un documento, o prima, quando un collaboratore di giustizia comincia a parlare, con un elemento in più [20]. Targhe civiche a personaggi immaginari (v0.11.0): Largo Nunzia Maltese, la tabaccaia che disse no alla busta (alla prima denuncia confermata, accanto allo sportello antiracket), Piazzetta Salvo Barbera, l'operaio che non lasciò la sua impresa (quando nasce la cooperativa della Falce Nuova), Largo Ignazio Sammartano, l'impiegato che non firmò (quando un funzionario rifiuta la busta di un appalto, accanto al municipio); le vittime reali restano nella Memoria [21].
✅ Età consigliata 14+ nella schermata iniziale e modalità scuola con le organizzazioni spente (v0.3.0).
✅ Lista di blocco dei nomi reali (v0.11.0): i nomi dei boss veri non passano nella chat del server né nei messaggi del telefono; il mod ne porta solo l'impronta SHA-256, mai il nome, e solo i nomi interi (`NomiBloccati`). Controllo dei contenuti prima di ogni rilascio (v0.11.0): [CONTROLLO_CONTENUTI.md](CONTROLLO_CONTENUTI.md) risponde alle cinque domande dello studio (sezione 5.7) e `ContenutiTest` cerca in tutti i testi nomi reali, gerghi di affiliazione, armi e droghe; restano da fare a mano la revisione del siciliano da un parlante trapanese e il ricontrollo delle fonti della Memoria.
✅ Nessuna attività reale tra i beni confiscati: solo edifici senza attività con nome (v0.8.0).
✅ Negozi reali nelle storie di pizzo (v0.11.0): l'incarico della busta dice solo la via della bottega, mai il nome del negozio vero; le denunce dell'associazione dicevano già solo il tipo di negozio.

## Fase 11 — Cultura siciliana ✅ (da [studi/CULTURA_SICILIANA.md](studi/CULTURA_SICILIANA.md))
✅ Calendario completo nel ciclo di 28 giorni (v0.11.0): Carnevale (giorno 1: maschere dei bambini, coriandoli, cassatelle), la scinnuta di un gruppo dei Misteri ogni venerdì di Quaresima (giorno 2), San Giuseppe con la questua e l'alloro (giorno 3), i Morti con il cannistru dei bambini e il cimitero (giorno 23), Natale con gli zampognari e la ciaramedda; con la Settimana Santa, Santu Patri, Sant'Alberto e la quindicina della fase 9, ognuno con la sua notizia; cinque accessori nuovi fatti in Blockbench (maschera, cannistru, crisantemi, ramo d'alloro, ciaramedda) [1, 13, 18, 19].
✅ Fuochi della Madonna a mezzanotte, dopo la processione (v0.3.0) [2].
✅ Processione serale della Madonna dal Santuario dell'Annunziata con la banda (v0.4.0) [2].
✅ Pellegrinaggio all'alba del 15 agosto (v0.11.0): una settantina di pellegrini a piedi dalla Cattedrale al Santuario dell'Annunziata, a gruppi, lungo la via del carro di Sant'Alberto al contrario; la quindicina e Sant'Alberto c'erano già [6, 15].
✅ Vento del giorno: scirocco con sabbia nell'aria e controra fino alle 18, maestrale con le folate (v0.4.0) [3].
✅ Foschia vera nel cielo con lo scirocco (v0.11.0): negli strati dell'atmosfera del client (lo stesso aggancio della nebbia di Erice) la sabbia nell'aria accorcia la vista fino a 150 blocchi nelle ore calde e tinge nebbia e cielo di un ocra lattiginoso; le onde sulle mura con il maestrale, gli aliscafi e la funivia fermi c'erano già (fase 9) [3].
✅ Saluto di rispetto «Sabbinirica» agli anziani, che rispondono «Santu e riccu» (v0.3.0) [4].
✅ Il *vossìa* (v0.11.0): «Comu sta, vossìa?» agli anziani dai 70 anni, che ne sono contenti perché i giovani non lo usano più. Gesti (v0.11.0): `/trapani gesto nzu|carciofo|saluto`, visti da chi è intorno, e il cittadino più vicino risponde allo stesso modo. Il colpetto di clacson (v0.11.0): un'auto che passa piano davanti a un bar con gente seduta fuori dà due colpetti (suono fatto da zero) e qualcuno alza la mano. Proverbi al momento giusto (v0.11.0): «Comu dici u muttu?» a chi ha più di sessant'anni; il proverbio dipende dalla festa, dal vento, dall'ora, da quello che fa, da un figlio lontano, dal Comune commissariato, con i sottotitoli [10, 28].
✅ Abbanniate al mercato (v0.3.0) [11].
✅ Bar per stagione (v0.11.0): d'estate la brioche col tuppo per la granita, d'inverno il cornetto, la scursunera (granita al gelsomino e cannella) solo in un bar su nove, da scoprire; i pupi di zucchero e la frutta di Martorana in pasticceria nei giorni dei Morti, il buccellato a Natale; la contesa su chi paga il caffè (un amico protesta due volte e cede alla terza, oppure offre lui). Cibo di strada a orario: brioche e cornetti la mattina, arancine dalle 10:30, rianata la sera. Il minigioco del cùscusu c'era già (v0.11.0, gli arredi che si usano). Sei dolci nuovi con l'icona e il modello in mano fatto in Blockbench [5, 12, 17].
✅ Pranzo dalla mamma con la guantiera di dolci (v0.5.0) [6].
✅ Onomastici: promemoria del telefono, auguri di persona o con una telefonata (v0.7.0) [25].
✅ Lutto rispettoso con il *cunsolo* (v0.11.0): al giorno 21 del ciclo la persona più anziana della città con una famiglia (dagli 85 anni) si spegne nel sonno; tre manifesti funebri listati a lutto accanto alla sua porta (un pezzo nuovo, scritto dal gioco), il funerale il giorno dopo alle 10 nella chiesa più vicina con la campana a morto, i familiari a casa per tre giorni; il giocatore porta il *cunsolo* (un cibo in mano) o le condoglianze; nessuna battuta, niente da vincere [24].
✅ Missione «A Cena di San Giuseppe» (v0.11.0): al giorno 3 del ciclo, dalle 9 alle 12, una delle donne che hanno fatto voto (diciotto in città) chiede aiuto; la questua nel suo quartiere («San Giusippuzzu, ci dati nenti?», tre offerte), il ramo d'alloro appeso sulla sua porta (pezzo nuovo), il pranzo dei tre santi all'una con tre bambini del vicinato e il grido «Viva Gesù, Giuseppe e Maria!»; in cambio il pane benedetto e la gratitudine di una casa [7].
✅ Misteri più ricchi e sempre astratti: colpi di *ciaccula* per l'*aisata*, *vutata* della vara, rientro all'alba (v0.11.0, con la Settimana Santa della fase 9) [8].
✅ Memoria della tonnara nei racconti degli anziani pescatori (v0.5.0) [21].
✅ Mestieri: salinaro d'estate (v0.11.0, con le saline della fase 9) [9]; la bottega del corallaro (v0.11.0) nel centro storico, con il maestro che racconta il corallo di Trapani, vende il ramo di corallo e la lamina di rame dorato e lascia provare il *retroincastro* al suo banco: sette fori a fiore, ogni perla limata alla misura del suo foro e incastrata da dietro; il ciondolo esce come sono state le mani (tre oggetti nuovi con icona e modello in Blockbench) [20].
✅ Feste di paese come gite (v0.11.0): nel giorno della festa un pullman parte accanto alla stazione e l'autista vende il biglietto: San Vito Lo Capo per lo Sbarco dei Santi (giorno 12), Castellammare per la Madonna del Soccorso (15), Mazara del Vallo di notte per il Festino di San Vito (18), il presepe vivente di Custonaci a Natale; la giornata è raccontata da una cartolina dipinta per il gioco, si torna con il pullman della sera [22, 18]. Cous Cous Fest (v0.11.0, giorno 19) con la gara: il cùscusu incocciato davanti alla giuria, primo e terzo premio [23].
✅ Squadra granata di fantasia (v0.11.0): la «Granata Falce», inventata come le sue avversarie (Atletico Scirocco, Sporting Maestrale, Virtus Saline…), gioca ogni domenica fuori dall'estate, in casa una volta su due; i cori dallo stadio solo in casa, il risultato al fischio finale, il lunedì il giornale; i tifosi in giro con la sciarpa granata (accessorio nuovo in Blockbench) [26]. Folclore del vento (v0.11.0): in un giorno di vento su quattro, il pomeriggio, una tromba marina si forma in mare a nord delle mura (disegnata dal client, visibile da lontano), va con il vento e dopo un'ora si rompe; poco prima il pescatore più vecchio della città va sulle mura e la «taglia» con il segno della croce e le parole della notte di Natale (le nostre, scritte per il gioco) [27].

## Fase 12 — La provincia di Trapani ⏳ (richiesta del 14 dicembre 2026)
Tutti i comuni della provincia, con frazioni e borgate, ciascuno con le sue caratteristiche: storia, paesaggio, monumenti, lavoro, cibo, feste, dialetto, persone, trasporti, e la storia documentata della mafia e dell'antimafia del luogo. Studi: [agro ericino ed Egadi](studi/PROVINCIA_AGRO_ERICINO.md) [AE], [sud-ovest](studi/PROVINCIA_SUD_OVEST.md) [SO], [est e Valle del Belice](studi/PROVINCIA_EST_BELICE.md) [EB], [mafia e antimafia nella provincia](studi/MAFIA_PROVINCIA_TRAPANI.md) [MP]. Un paese non è mai «il paese della mafia»: prima vengono la sua storia, il lavoro, le feste; la mafia è una sezione tra le altre, sempre accanto alla risposta antimafia.

**Base tecnica**
⏳ Regione generata più grande: oggi il comune di Trapani con 800 m di margine (19 × 10,8 km; Casa Santa, la vetta di Erice, Paceco, Valderice e Napola ci sono già, in piano; 9.360 edifici del riquadro OSM restano fuori). Poi l'agro ericino e Misiliscemi, poi il resto della provincia a gruppi; il file OSM locale copre già tutta la Sicilia. Servono misure di prestazioni e memoria a ogni allargamento [AE].
🟡 Rilievo del terreno: in scala 1:1 la vetta di Erice va a Y ≈ 813 e Monte Cofano a Y ≈ 721, quindi la dimensione deve superare i 900 blocchi di altezza (il limite per le dimensioni è 4.064, da verificare sulla 26.4). Serve un modello digitale del terreno con licenza compatibile, da scaricare solo con il permesso del proprietario del progetto; finché manca, una vetta costruita a mano fuori scala e dichiarata come tale [AE 1, 2]. Fatto (v0.11.0, TF-16): la dimensione alta 960 e il rilievo vero della regione della città, Erice compresa (vetta a Y 814). Manca Monte Cofano, fuori dalla regione: arriverà con la provincia a tappe.
🟡 I comuni nei dati: il riquadro del luogo mostra il comune vero di frazioni e borgate (Erice, Paceco, Valderice, Misiliscemi) e ci sono i cartelli di Misiliscemi (v0.11.0, fase 9); `/trapani vai comune <nome>` per i comuni sulla mappa (v0.11.0). Da fare: i confini veri di tutti i comuni dai dati, il censimento per comune, le caserme dei paesi tra le centrali [AE 10, 32].
🟡 Isole e luoghi lontani (Egadi, Pantelleria): aree separate o viaggio con salto di tempo dichiarato [AE 23-25]. Fatto (v0.11.0): le Egadi con gli aliscafi e la giornata raccontata su una cartolina (fase 9); Pantelleria con il traghetto di notte e il salto di tempo dichiarato (si torna la mattina dopo).
🟡 Trasporti della provincia: autobus extraurbani di una compagnia immaginaria sulle fermate reali, treno da Paceco e per Marsala, aliscafi per le Egadi, funivia Trapani-Erice (riapre il 17 dicembre 2026), aeroporto di Birgi; i pendolari dei paesi che lavorano a Trapani [AE 3, 11, 33]. Fatto (v0.11.0): il treno per Paceco e Marsala, gli aliscafi, la funivia (fase 9); le corriere e i treni per diciassette comuni dall'app Provincia, con il biglietto e il ritorno la sera. Restano l'aeroporto di Birgi e i pendolari.

**Agro ericino ed Egadi** (Erice e le sue frazioni, Valderice, Paceco, Misiliscemi, le frazioni rimaste a Trapani, Custonaci, Buseto Palizzolo, San Vito Lo Capo, Favignana, Levanzo, Marettimo)
🟡 Erice in verticale: mura con le quote vere (da 682 a 727 m), Porta Trapani, campanile del Duomo con 110 gradini, castello sulla rupe, giardino del Balio, quartiere spagnolo; meteo d'altura con la nebbia del mattino [AE 1, 2, 35]. Fatto (v0.11.0, con TF-23): tutto tranne il quartiere spagnolo, che nei dati è un gruppo di case come le altre; da guardare nel gioco.
⏳ I Misteri di Erice (sei vare, lo stesso pomeriggio di quelli di Trapani, sul percorso reale), la patrona dell'agro (Madonna di Custonaci, con lo sbarco a Cornino), il calendario dei paesi nel ciclo di 28 giorni [AE 4, 5, 34].
🟡 Lavoro e cibo: le trecce d'aglio rosso di Nubia appese accanto alle porte d'estate e i meloni gialli di Paceco appesi da ottobre a Natale lungo le strade di Paceco, Nubia e Dattilo (v0.11.0, due pezzi nuovi). Da fare: la raccolta dell'aglio di sera, il cannolo di Dattilo, le busiate al Molino, il marmo di Custonaci con le notizie sull'export, la tonnara di Bonagia raccontata dal rais senza mostrare la mattanza [AE 12-15, 17].
⏳ Feste ed eventi: carri di Valderice, cronoscalata del Monte Erice, presepe vivente nella Grotta Mangiapane, antenna a mare e sbarco dei santi a San Vito, il Cous Cous Fest come ondata di visitatori, la Duminiara di Marettimo e la Tuppuliata di Favignana [AE 16, 18, 20, 21, 26].
⏳ Natura e isole: Monte Cofano e la torre, Bosco Scorace, la marcia del 1980 per lo Zingaro nell'app Storia, Favignana in bici con lo stabilimento Florio, la grotta di Levanzo su prenotazione, Marettimo senza auto e i parenti emigrati in California e in Alaska [AE 19, 22-25, 36].
⏳ La Memoria dell'agro: nuove schede e luoghi (Antonino Scuderi e Sebastiano Bonfiglio nel 1922, Gian Giacomo Ciaccio Montalto nel 1983, Pietro Morici con Mario D'Aleo e Giuseppe Bommarito, la strage di Pizzolungo del 2 aprile 1985, Alberto Giacomelli nel 1988, Mauro Rostagno nel 1988, Giuseppe Montalto nel 1995, Giuseppe Di Matteo); la settimana della Memoria a Pizzolungo con le scuole; anniversari solo nell'app, senza eventi né premi [AE 6-9].
⏳ Antimafia nei paesi: l'albergo confiscato sul mare e il suo bando conteso, le terre confiscate con i volontari, il negozio libero in paese (dove tutti si conoscono), gli aiuti contesi durante una crisi, le lenzuola lungo la provinciale [AE 27-31]. Le organizzazioni immaginarie non vanno mai collocate nei paesi che la DIA usa come etichette delle famiglie reali.

**Sud-ovest** (Marsala, Petrosino, Mazara del Vallo, Campobello di Mazara, Castelvetrano, Pantelleria: 185.102 abitanti, il 45% della provincia)
⏳ Marsala seconda città: centro, porto, Capo Boeo e Stagnone con un secondo blocco di censimento, Porta Garibaldi come ingresso; il treno navetta con le fermate di Mozia-Birgi e Spagnuola; la strada del sale tra saline e mulini; la barca per Mozia con il Museo Whitaker; il mulino a stella e il salinaro dello Stagnone; i kitesurf con il maestrale [SO 1-6].
⏳ Feste e memoria a Marsala: l'11 maggio senza armi, la Madonna della Cava, vendemmia e cantine (si guadagna lavorando, senza meccaniche legate al bere); il museo Borsellino nell'ex Palazzo di Giustizia (procuratore a Marsala dall'agosto 1986 al marzo 1992) e la scheda di Vito Pipitone nella Memoria; il processo simulato delle scuole nell'aula «P. Borsellino»; il Tribunale di Marsala per i fermati del circondario e i giudici di pace [SO 7-13].
⏳ Mazara: i pescatori d'altura che restano fuori settimane e chiamano a casa la domenica, il fermo in porto per il caro gasolio, gli equipaggi misti e la Kasbah (saluti in arabo tunisino solo dopo la revisione di parlanti), il consigliere straniero aggiunto nell'app Comune, il Satiro danzante raccontato da un vecchio pescatore, il caso del gambero «fresco» sulla bacheca [SO 14-19].
⏳ Beni confiscati e vita civica: la raccolta della Nocellara su un fondo confiscato, l'interdittiva come fase tra bando e lavori, la terra confiscata che diventa caserma dei Vigili del fuoco o commissariato, le case per persone fragili che non si segnano sulla mappa, la marcia tra due paesi dopo un arresto, il Comune sciolto solo per amministrazioni di fantasia, le ruspe sulla costa, il comitato dei negozi liberi che arriva a Marsala [SO 20-27].
🟡 Pantelleria: il traghetto di notte come salto di tempo, l'aliscafo solo d'estate, il vento che cancella le corse; dammusi, giardini panteschi e la raccolta dei capperi prima dell'alba [SO 28, 29]. Fatto (v0.11.0): il traghetto di notte come salto di tempo, con la cartolina dei dammusi.
⏳ Il calendario del sud-ovest nel ciclo di 28 giorni (tabella nello studio) [SO 30]. Il rifugio del latitante arrestato nel 2023 non diventa mai un'attrazione di gioco.

**Est e Valle del Belice** (Alcamo, Castellammare del Golfo, Calatafimi-Segesta, Vita, Salemi, Gibellina, Santa Ninfa, Partanna, Poggioreale, Salaparuta)
🟡 Una provincia a tappe: ogni paese è un'area generata a sé, collegata a Trapani da un viaggio con salto di tempo; si comincia da Segesta e Calatafimi, con Vita come prova del rilievo; linee provinciali di fantasia e taxi fuori città; il treno della linea via Milo che torna (riapertura prevista nel 2028) con gli autobus sostitutivi fino ad allora; la rubrica «Dalla provincia» sulla Gazzetta [EB 1-5]. Fatto (v0.11.0): le pagine di tutti i 24 comuni nell'app Provincia (storia, lo sapevi, paesaggio, cibo, dialetto, feste, mafia e antimafia, con fonti; dagli studi, senza nomi di capi o famiglie), e diciassette viaggi con salto di tempo dichiarato e la cartolina dipinta del paese (`tools/sync_provincia.py`). Resta ogni paese come area generata a sé.
⏳ La memoria del terremoto del gennaio 1968, con le cinque regole di rispetto dello studio: la notte del Belìce (fiaccolata dalla chiesa nuova ai ruderi, minuto di silenzio, nessun incarico delle organizzazioni), il Cretto di Burri come zona di silenzio, la torre civica di Gibellina con i suoni della vita quotidiana, Gibellina capitale italiana dell'arte contemporanea 2026 e le sere delle Orestiadi, il percorso di Poggioreale vecchia, il museo della ricostruzione a Salaparuta [EB 6-11].
⏳ Lotte nonviolente e giornalismo: la radio dei poveri cristi (sul modello di Danilo Dolci, 1970), lo sciopero alla rovescia su una strada verso un terreno confiscato, la diga e gli appalti come caso per giornalisti con due conferme prima di pubblicare [EB 12-14].
⏳ Mafia e antimafia, con organizzazioni sempre immaginarie: una rosa per Rita Atria, testimone di giustizia di Partanna, sulla targa del cimitero; testimone, non premio; la revisione ispirata al caso di Alcamo Marina (la notte tra il 26 e il 27 gennaio 1976 furono uccisi l'appuntato Salvatore Falcetta e il carabiniere Carmine Apuzzo; Giuseppe Gulotta, condannato da innocente, fu assolto in revisione nel 2012); le terre restituite e la «cantina libera»; le lenzuola sull'intera piazza di un paese; il 21 marzo nei paesi; nuovi luoghi della Memoria; il Comune sciolto solo per amministrazioni di fantasia, mai per i paesi reali con il loro nome [EB 15-23].
⏳ Feste e mestieri: le Cene di San Giuseppe di Salemi con l'altare e le «Parti», i cavadduzzi e cuddureddi di San Biagio, il Crocifisso di Calatafimi che si fa solo quando la comunità riesce a pagarlo, il 14 e il 15 maggio a Salemi e a Pianto Romano senza battaglie con le armi, Segesta all'alba, lo Zingaro a piedi, le famiglie di Castellammare con i parenti a Brooklyn, i mestieri della valle (vastedda, Catarratto, Nocellara), le case a 1 euro di Salemi, il mercato del bestiame di Partanna, una sera di jazz a Salaparuta [EB 24-34].

**Mafia e antimafia nella provincia** ([MP]: struttura descritta dalle fonti ufficiali, cronologia, vittime con i luoghi a loro intitolati, consigli comunali sciolti, beni confiscati, antimafia, zona grigia)
✅ Decisione del 14 dicembre 2026: nella provincia ci sono gruppi immaginari con una loro zona, autonomi, alleati delle organizzazioni di Trapani o in reti di gruppi che collaborano, come nella storia documentata dagli studi, con le tutele di [FACTIONS.md](FACTIONS.md) (nomi e capi inventati, zone descritte senza nomi di paesi, nessun capo latitante nella valle, presenza minima, nessuna violenza mostrata) [MP 1].
✅ Sette gruppi provinciali e due reti, con relazioni che cambiano ogni giorno, alleanze e rotture, operazioni di fantasia una volta per ciclo, la rubrica «Dalla provincia» sulla Gazzetta e `/trapani provincia` (v0.9.0).
✅ Il messaggio per la provincia: una volta a settimana il capo manda una lettera sigillata a un gruppo (la rete con cui lavora, l'alleato o un gruppo libero); la macchina aspetta al confine del comune, in un posto scelto lontano da vie intitolate a vittime e da nomi di paesi; consegnarla sigillata avvicina il gruppo, aprirla lo offende, portarla ai Carabinieri chiude la carriera e fa partire un'operazione della DDA; chi viene fermato con la lettera se la vede sequestrare (v0.10.0).
✅ Le reti sulla bacheca: dopo due casi chiusi, investigatori e giornalisti ricevono il caso «La rete» (tabulati, registro della Capitaneria, pratiche allo sportello imprese, due testimoni), segnano chi è nella rete sui fili rossi della bacheca e mandano l'informativa alla DDA (operazione contro la rete) o pubblicano l'inchiesta (i membri smettono di fidarsi l'uno dell'altro) (v0.10.0).
⏳ Poi: i membri dei gruppi tra i residenti dei paesi quando verranno generati; la lettera che arriva in paese invece che al confine.
⏳ L'anticorpo di ogni paese prima dei segni delle organizzazioni (presìdi civili sulla mappa del telefono); i comitati dei negozi liberi in ogni paese con il conteggio provinciale; il termometro delle denunce nell'app Comune; il Fondo che si apre solo denunciando [MP 2, 5-7].
⏳ Satira e procedure: la quota del club, la busta leggera e il fornitore imposto (nessun dettaglio su come si chiede), il Circolo degli Ottimati senza simboli reali, il voto di scambio con il processo (nessun modo di comprare voti), il favore del professionista, la statua kitsch del capo [MP 3, 4, 14, 15, 26, 29].
⏳ Beni e imprese: il bene inoptato con fino a cinque tentativi di bando (estende l'abbandono della v0.8.0), la tenuta del Belice con i volontari, l'impianto confiscato che resiste al boicottaggio e diventa cooperativa, il prefetto trasferito, interdittiva e prevenzione collaborativa, il Comune sciolto [MP 8-13].
🟡 Indagini e giustizia su più cicli: fatte le operazioni con nomi in codice di fantasia annunciate dalla Gazzetta (v0.9.0) e la rete da ricostruire sulla bacheca (v0.10.0); da fare i favoreggiatori come schede da «tagliare», primo grado, appello e Cassazione distribuiti su più cicli, il mare dei controlli con la motovedetta (solo il lato del controllo) [MP 16-18, 28]. Vedi anche la fase 13.
⏳ Comunità e memoria: lanterne bianche dopo un grande arresto, il funerale negato a un capo di fantasia, la Memoria in tutta la provincia con i luoghi verificati e gli anniversari discreti nel ciclo, la redazione della scuola, la televisione locale che dava fastidio (sul modello di RTC), la testimone e la rete civica, le storie dei nonni sui capilega uccisi, la pagina «Lo sapevi?» per ogni paese, la settimana della memoria di aprile a Pizzolungo [MP 19-25, 27, 30, 31].
⏳ Prima di portare i fatti nel gioco: ricontrollare i punti «da verificare» di ogni studio (date discordanti, dediche di vie e piazze, scioglimenti, numeri dei beni confiscati per comune).

## Fase 13 — Lo Stato contro le mafie ⏳ (richiesta del 14 dicembre 2026; da [studi/STATO_ANTIMAFIA_E_PROCESSI.md](studi/STATO_ANTIMAFIA_E_PROCESSI.md))
Collaboratori e testimoni di giustizia, processi completi, la DDA di Palermo (da cui dipende Trapani) e le altre 25 Direzioni distrettuali antimafia, la DIA e la Procura nazionale, i reparti specializzati di Carabinieri, Polizia e Guardia di Finanza, le misure di prevenzione, il carcere. Le istituzioni hanno il loro nome vero, le persone sono inventate; le organizzazioni restano immaginarie; i tempi compressi sono dichiarati al giocatore; mai uno scontro tra guardie e ladri da vincere.

**Il processo**
✅ Processo completo per i reati delle organizzazioni (v0.11.0), in diciotto giorni di gioco dichiarati: l'estorsione e la corruzione non vanno più per direttissima; il GIP convalida l'arresto e si torna a casa; il Riesame (accolto con un avvocato di fiducia); l'avviso di conclusione delle indagini (con l'avvocato, la memoria difensiva); l'udienza preliminare al Palazzo di Giustizia, dove si sceglie tra rito abbreviato (sconto di un terzo, sentenza subito), patteggiamento (pena concordata ridotta di un terzo, senza appello) e dibattimento; due udienze del dibattimento convocate sul telefono, mai nei giorni di tutta la città né il pomeriggio dei Misteri; la sentenza di primo grado, l'appello a Palermo e la Cassazione a Roma raccontati dal telefono; la sentenza definitiva si sconta come le altre (`Processo`). Testo originale della voce: Processo completo per i reati delle organizzazioni, in diciotto giorni di gioco dichiarati: arresto e convalida, Riesame, indagini, avviso di conclusione con le opzioni vere della difesa, udienza preliminare con rito abbreviato e patteggiamento, dibattimento in più udienze convocate sul telefono (mai il pomeriggio dei Misteri né a Sant'Alberto), appello a Palermo e Cassazione a Roma fuori mappa; condanna definitiva solo dopo la Cassazione [1-6]. Completa le voci «casi in più fasi, udienze rinviate» della fase 6.
✅ Parti civili in aula (v0.11.0): alla condanna definitiva del processo lungo l'imputato paga il risarcimento al Comune, all'associazione antiracket e alle vittime (fino a quanto ha), e il Comune lo usa per riaprire i lavori di un bene confiscato abbandonato; i reati più gravi vanno davanti alla Corte d'Assise con sei giudici popolari [7, 8].

**Uffici e investigatori**
🟡 Quando la bacheca collega un caso a un'organizzazione il fascicolo passa alla «DDA di Palermo»: fatto per le reti della provincia (l'informativa della v0.10.0) e, dalla v0.11.0, per ogni caso il cui colpevole è affiliato (reato aggravato dal metodo mafioso, la DDA coordina l'arresto). Uffici veri sulle sedi reali di Trapani: Procura, Tribunale con Corte d'Assise e sezione misure di prevenzione, Questura con la Squadra mobile, Comando provinciale dei Carabinieri con il Nucleo investigativo, Guardia di Finanza, sezione operativa DIA, Prefettura, Casa circondariale «Pietro Cerulli» [9, 10].
🟡 Mestieri e ruoli nuovi (v0.11.0): i ruoli dentro le istituzioni, mostrati nel dialogo e nel telefono, sempre le stesse persone: tra i magistrati GIP, pubblico ministero, GUP e i presidenti (in quest'ordine, la città ne ha pochi); tra i poliziotti la sezione catturandi della Squadra Mobile, lo SCO e la polizia penitenziaria che fa il turno alla Casa circondariale; tra i carabinieri il Nucleo investigativo, il ROS e i Cacciatori «Sicilia»; il GICO della Finanza; i cancellieri negli uffici vicino al Tribunale e i funzionari della Prefettura. Da fare: le squadre con procedure e limiti propri [11].
🟡 Indagine in più fasi visibili sulla bacheca (v0.11.0): notizia di reato, primi elementi, richiesta al GIP, riscontri, informativa, misura cautelare, in una striscia sotto il titolo con i nomi al passaggio del mouse; al terzo elemento il decreto di intercettazione come carta (numero del procedimento, durata quindici giorni, scadenza), solo procedura: ogni mattina finché vale porta un elemento mancante. Da fare: il falso collaboratore, con assoluzione e revisione [12-14].
✅ Segui il denaro: Finanza e DIA confrontano redditi e beni intestati ad affiliati e prestanome immaginari; con la sproporzione provata la proposta va alla sezione misure di prevenzione e partono le fasi della confisca già nel gioco. Sorveglianza speciale; white list e interdittiva per il giocatore imprenditore; accesso agli atti e scioglimento del Comune con la procedura vera; ogni quattordici giorni la «relazione della DIA» sulla Gazzetta con i dati del mondo [15-19]. Fatto nella v0.11.0 (fase 10 [16-18]): la sproporzione tra redditi e beni con il prestanome e il sequestro che avvia le fasi della confisca, l'interdittiva per il giocatore affiliato con un'attività, la commissione d'accesso e lo scioglimento del Comune. Fatto anche (v0.11.0): la sorveglianza speciale per due cicli dopo la condanna definitiva del processo lungo, con la firma in caserma ogni quattro giorni; la white list della Prefettura chiesta a un funzionario per l'impresa del giocatore (negata ad affiliati e condannati, un decimo in più dagli incassi); ogni quattordici giorni la relazione della DIA sul telefono e sulla Gazzetta, con i numeri del mondo (affiliati e gruppi, beni confiscati aperti, denunce confermate).

**Collaboratori e testimoni di giustizia**
🟡 Il finale da «collaboratore di giustizia» per gli ex affiliati c'è dalla v0.3.0. Da fare: il verbale dei 180 giorni con l'obbligo di dire tutto (ciò che si omette e poi emerge fa perdere i benefici), la Commissione centrale e la località protetta con il nome di copertura, la famiglia che segue o resta, revoca e revisione, il referente del Servizio centrale di protezione tra i contatti [20-23, 25]. Fatto nella v0.11.0 (fase 10 [10]): il verbale della collaborazione entro tre giorni con l'obbligo di dire tutto, il nome di copertura, la distanza dai luoghi di prima, la revoca dei benefici per chi mente; il referente della Procura sul telefono. Restano la Commissione centrale, la famiglia che segue o resta e la revisione.
✅ Il testimone di giustizia (v0.11.0): chi ha denunciato con «Spalla a Spalla» e non deve partire resta nel negozio con due agenti di scorta davanti alla porta per un ciclo, senza attentati; il Fondo di solidarietà per le vittime dell'estorsione riconosce quello che ha perso; l'associazione chiede alla città di comprare da lui [24, 26, 27].

**Latitanti e carcere**
✅ Il latitante immaginario (v0.11.0): ogni due cicli il capo dell'organizzazione più debole sfugge al mandato e sparisce dalle strade, la Gazzetta lo mette nell'elenco immaginario dei più ricercati; per le forze dell'ordine tre favoreggiatori da scoprire chiedendo ai vicini (mai medici, sacerdoti, insegnanti, infermieri), poi il casolare inventato nel campo più grande della mappa, la cattura con i Cacciatori senza conflitto né trionfo [28-31].
✅ Il 41-bis raccontato con sobrietà (v0.11.0): il capo arrestato sparisce dal mondo di gioco, la sua organizzazione perde coesione (due affiliati se ne vanno); «Liberi di scegliere» per i ragazzi delle famiglie, nella notizia, con il doposcuola di un bene confiscato. Fatto anche (v0.11.0): la detenzione che guarda alla rieducazione, con il leggio della biblioteca in cella (il corso vale una volta la liberazione anticipata, un sesto del tempo rimasto), il telaio del laboratorio (turni pagati sul conto, qualche secondo in meno, al massimo dieci) e i giorni di colloquio con un messaggio da fuori [32-34].

**Città, memoria, dibattito**
✅ Il segnalante del Comune che si rivolge all'ANAC e il dovere di riservatezza del giornalista; nella Memoria le cronologie giudiziarie dei casi Ciaccio Montalto, Pizzolungo e Rostagno, con il ruolo dei familiari parte civile e senza i nomi degli imputati; una pagina «A confronto» sulla Gazzetta su ergastolo ostativo e 41-bis, senza verdetto; la Commissione parlamentare antimafia in città [35-38]. Fatto nella v0.11.0: il segnalante all'ANAC tra le fonti dell'inchiesta, con il dovere di riservatezza del giornalista (chi fa il nome espone la fonte e perde la fiducia della città); la pagina «A confronto» su ergastolo ostativo e 41-bis, senza verdetto; la Commissione parlamentare antimafia in Prefettura una volta a ciclo, con i giornalisti fuori. E le cronologie giudiziarie nella Memoria (v0.11.0): sotto le schede di Ciaccio Montalto, Pizzolungo e Rostagno otto tappe ciascuna (indagini, processi, assoluzioni, riaperture, sentenze definitive) con il ruolo dei familiari e le fonti, senza i nomi degli imputati (`memoria/cronologie.json`).
🟡 I 16 punti «da verificare» dello studio: 13 verificati con le fonti il 20 dicembre 2026 (il procuratore nazionale antimafia in carica, i centri DIA, l'art. 94-bis, le compagnie dei Carabinieri della provincia, i Nuclei PEF, le origini del GOM, le proroghe delle intercettazioni, gli sconti per i collaboratori — da un terzo alla metà: il gioco ora dà la metà —, la Cassazione del 2023, le regole sequestrate nel 2007, le carceri del 41-bis, la legge «Liberi di scegliere» n. 131/2026, la liberazione anticipata); restano aperti il centro da cui dipende la sezione DIA di Trapani, la sezione catturandi della Squadra mobile di Trapani e l'anno di nascita dello SCICO.

## Fase 14 — Trapani com'è davvero ⏳ (richiesta del 14 dicembre 2026; da [studi/TRAPANI_FEDELTA_VISIVA.md](studi/TRAPANI_FEDELTA_VISIVA.md) [TF] e [studi/NAPULICRAFT_ANALISI.md](studi/NAPULICRAFT_ANALISI.md) [NC])
Il proprietario del progetto non si riconosce nella Trapani generata: «non è in scala 1:1, non rappresenta com'è dal vivo». Lo studio lo spiega: in pianta la città è già 1:1 (1 blocco = 1 metro, il Corso largo 11 m come dal vivo), ma le altezze sono stimate per il 97,7% degli edifici con piani tutti di 4 blocchi, il terreno è piatto con Erice al livello del mare, le facciate sono tutte uguali, i materiali sono quelli di Minecraft (la faccia del creeper sulle chiese), mancano marciapiedi, lampioni, alberi veri e interni. Questa fase rifà l'aspetto della città con misure, materiali e colori veri, senza togliere nulla di ciò che c'è.

**Il metodo**
⏳ Banco di prova: screenshot dagli stessi punti di foto reali e confronto a ogni versione; report di fedeltà e versione del generatore [TF-1, TF-26].
⏳ Passate di rifinitura per chunk con la loro versione, così ogni miglioramento arriva anche nei mondi esistenti, e un registro dei blocchi posati o tolti dai giocatori che le passate non toccano mai [NC-7, NC-8].

**Altezze e volumi**
✅ Importer e dati in un formato nuovo [TF-2]; profili di piano per epoca: 3 blocchi nei condomini del dopoguerra, 4 o 5 nei palazzi [TF-3]; zone ed epoche (Giudecca medievale, Corso barocco, Ottocento, Novecento, periferie, Casa Santa) [TF-4]. Codice completo, provato sui dati; da guardare nel gioco alla prossima esecuzione dell'autotest. Fatto (v0.11.0): formato 5 con l'altezza di ogni lotto e l'epoca di ogni edificio, `Zones`, `Storeys`.
✅ Altezze vere edificio per edificio dal LiDAR (DSM meno DTM, CC BY 4.0) e regole per zona dove il dato manca [TF-15]. Fatto (v0.11.0): il LiDAR del MASE dal portale SIM per la costa e Trapani, la carta tecnica 1:2000 della Regione per l'interno; 5.763 edifici misurati dal laser, 13.081 dalla carta, 7.267 dedotti dai vicini.
✅ Le case che OSM non ha (voce nuova, nata dal confronto con il laser): 13.780 dalla carta 1:2000 e 7.070 dalle impronte di Microsoft; la città passa da 5.306 a 26.156 edifici e da 11.038 a 36.531 lotti (v0.11.0). Nuove voci: i residenti e le attività abitano ancora le zone di prima, da estendere a Casa Santa, Paceco e alle borgate; i numeri civici del SITR, quando la licenza sarà chiara.
🟡 Facciate oblique e impronte ruotate senza pareti a gradini; tetti e cupole [TF-6, TF-14]. Fatto (v0.11.0): i fronti quasi in asse raddrizzati (10.611 edifici), un muro di sbieco è un fronte solo con finestre e balconi in ordine, i fianchi scoperti chiusi dalla fodera dello stesso intonaco; sulle terrazze cisterne, antenne, panni stesi, torrino della scala, copertina del parapetto; tetti a falde dove il laser li vede, a Erice e in campagna; i non finiti con i ferri d'attesa. Manca: i muri inclinati davvero (modelli ruotati) per i fronti più in vista oltre gli undici gradi, che oggi restano a gradini.

**Facciate, materiali, interni**
✅ Grammatica di facciata: campate, piano nobile, cornicioni, lesene, portoni, botteghe, persiane o tapparelle; balconi in ferro battuto su mensole e terrazze piane sui lati che danno sulle strade [TF-5, NC-1]. Codice completo, provato su tutti i fronti della città; da guardare nel gioco alla prossima esecuzione dell'autotest. Fatto (v0.11.0): `Fronts` e `Facades`, una grammatica per ogni epoca, dai palazzi barocchi ai condomini, alle case di Erice, ai non finiti.
✅ Il kit dei materiali trapanesi: tufo e calcarenite, intonaci chiari, basole, niente arenaria a strisce né faccia del creeper; pezzi architettonici fatti in Blockbench (cornici, mensole, portali, balconi) [TF-7, TF-8, NC-2]. Fatto (v0.11.0): tufo, pietra da taglio e otto intonaci, tre graffiati, bugnato, klinker, piastrelle, cemento, mattoni forati, terrazze, solai, tre porte; le pavimentazioni; trentotto pezzi di facciata in Blockbench. Nuova voce: i portali dei palazzi più noti come pezzi unici (fatti quelli di Palazzo Milo, Riccio di Morana, delle trifore e di Palazzo Lucatelli; gli altri sono conci di pietra intorno al portone).
🟡 Cortili, androni e isolati; botteghe al piano terra con le vetrine vere; gli interni con l'architettura degli spazi e le stanze (gli arredi sono nella fase 15) [TF-9, TF-10, TF-24, NC-5, NC-6]. Fatto (v0.11.0): le botteghe, con la merce del loro mestiere in vetrina; 1.450 cortili visti dal laser, ciascuno con la sua uscita dall'androne e i vasi di gerani; **gli interni**: scale vere, androni e pianerottoli, stanze, corridoi, ascensori, pavimenti e soffitti per epoca in 36.127 lotti; la facciata degli edifici pubblici. Da guardare nel gioco. Fatti il 16 dicembre: le volte nei palazzi (IN-05) e il soppalco delle botteghe alte (IN-07). Mancano gli isolati interi che OSM disegna come un edificio solo dove il laser non arriva.

**Strade, luce, verde**
🟡 Sezioni stradali vere (marciapiedi, sosta, spartitraffico al posto delle strisce d'erba) e pavimentazioni (basolato, asfalto) [TF-11]. Fatto (v0.11.0): sette pavimentazioni disegnate apposta, ciascuna con la sua mezza lastra per i gradini: lastre grigie sfalsate del Corso e delle piazze, basole dritte e in diagonale di Via Garibaldi e dei vicoli, ciottoli delle gradinate, riquadri di Erice, asfalto con la grana, lastre chiare dei marciapiedi della città nuova; scelte dalla superficie OSM della via, dal centro storico e dalla quota (Erice). Fatto anche: il cordolo di granito lungo le carreggiate e il lastricato fino alle facciate e sugli spartitraffico, al posto delle strisce d'erba. Fatto il 15 dicembre: il gradino del marciapiede in tutta la città (la carreggiata sta dodici centimetri più in basso, `StradaBlock`), le rampe al posto dei gradoni dove una via sale, la sosta disegnata con le auto dentro gli stalli, gli spartitraffico con l'aiuola e il filare (`Viali`), le banchine e il centro storico lastricati dove la mappa taceva (`Piazzali`). Mancano: gli scivoli per le carrozzine agli attraversamenti (nuova voce), i marciapiedi che salgono con la stessa rampa della via.
🟡 Gli archi: le vie che passano sotto le case (`tunnel=building_passage`, `covered`) aperte al piano terra degli edifici, lastricate, con le lanterne (v0.11.0; nuova voce nata dall'audit degli ingressi di Erice). Mancano la volta ad arco vera fatta in Blockbench e i sottopassi su più piani.
🟡 Illuminazione pubblica anche nel centro pedonale e nelle zone residenziali, con i lampioni e le lanterne del catalogo [TF-12]. Fatto (v0.11.0): dove il generatore mette un lampione ora c'è il lampione storico di ghisa nel centro storico (a ovest di Via Trenta Gennaio) e il lampione stradale di acciaio con lo sbraccio sulla carreggiata nella città nuova, tutti e due fatti in Blockbench; i lampioni lungo le carreggiate nascono ora anche nelle zone residenziali, commerciali, pedonali, nei parcheggi e al porto. Fatto anche: i lampioni di ghisa sul bordo del selciato delle vie pedonali larghe del centro storico, mai davanti a una porta, e le lanterne di ferro sui muri dei vicoli. E i grandi pali a più bracci delle banchine del porto (E-03), fatti in Blockbench.
🟡 Il verde vero: i 536 alberi e i 31 filari mappati in OSM con le loro specie (ficus della Villa Margherita, palme, oleandri) [TF-13]; luce, cielo e stagioni [TF-25]. Fatto (v0.11.0): dati in formato 4 con 1.213 alberi della regione (alberi singoli e filari, con specie, genere o tipo di foglia) [TF-2, in parte]; quattordici forme per specie (eritrine, grande ficus con radici aeree, ficus dei filari, Washingtonia, palme delle Canarie e da dattero, olivi, pini a ombrello, oleandri, araucarie, cipressi, agrumi) con otto foglie proprie; gli alberi dei parchi, degli orti, dei boschi e dei cimiteri per specie al posto di querce e palme di giungla. Fatto anche: l'erba verde oliva secca dell'estate siciliana. Fatto il 15 dicembre: i ficus potati dello spartitraffico di Via Fardella, il giardino di Viale Regina Elena, la Casina delle Palme, Piazza Lucatelli, Piazza Umberto I (`Giardini`, solo dove una foto mostra le piante); **le palme rifatte** con le fronde in Blockbench e i tronchi sottili (VE-04…VE-06, e la palma nana); ficus tondi nelle piazze; siepi di pittosforo; formelle e aiuole nel lastricato. Mancano: Viale Duca d'Aosta e il lungomare, dove nessuna foto trovata mostra alberi; le eritrine potate d'inverno come nelle foto di Piazza Vittorio Veneto (nuova voce, con le stagioni); luce, cielo e stagioni [TF-25].
🟡 Strade a gradoni dove c'è il rilievo; ogni ingresso raggiungibile a piedi, verificato da un test [NC-9, NC-10]. Fatto (v0.11.0): le strade tagliate nel pendio (in piano di traverso, il terreno lungo l'asse, i marciapiedi alla quota della carreggiata, `StreetLevels`), le mezze lastre sul lato basso di ogni gradino, ogni palazzina alla quota della strada davanti alla sua porta, le porte dei lotti anche sugli angoli; `StreetLevelsTest` sulla continuità delle strade e la verifica degli ingressi nell'autotest intorno al Corso e nelle vie di Erice, con l'esito porta per porta in `accessibilita-ingressi.csv`. Fatto anche: le gradinate vere dei vicoli (`highway=steps`), uno scalino per gradino; le vie che passano sotto le case aperte negli archi. Mancano: la verifica su tutte le porte della città, i portoni delle chiese, le fermate e i luoghi della Memoria, nel pacchetto dei report; le porte vere dei dati (nuova voce: i nodi `entrance` di OSM e le vie che finiscono sul contorno di un edificio dicono dov'è l'ingresso, come alla Torre di Ligny, mentre oggi la porta di un lotto è il punto del contorno più vicino a una via; cambia le porte nei dati, quindi va fatto insieme a una migrazione delle case dei residenti nei mondi salvati); i cancelli veri dei muri (nuova voce: a Erice due porte su 115 erano chiuse dietro i muri di OSM, che il generatore disegnava continui; ora ogni muro ha un varco nel punto più vicino a ogni porta entro sette blocchi, ma i cancelli e i portali mappati andrebbero letti dai dati e disegnati in Blockbench). L'autotest scrive la mappa dei dislivelli intorno alle porte che non raggiunge in `accessibilita-mappe.txt`.

**Terreno, mare, orizzonte** (ogni download solo con il permesso del proprietario: file, fonte, licenza e dimensione sono nello studio, sezione 7)
✅ Rilievo e dimensione alta (960 blocchi), dal DTM LiDAR a 2 m del SITR (CC BY 4.0) che copre città e monte senza cuciture [TF-16]. Fatto (v0.11.0): dati scaricati (SITR 2 m, TINITALY 10 m, EMODnet, Copernicus GLO-30), terreno della regione in `trapani_terrain.tpth` (celle di 4 m, 2,8 MB) e `TerrainModel`; la città costruita sul rilievo con `CityTerrain` come sola fonte della quota del suolo (circa 180 usi del terreno piatto sostituiti in 44 file), la dimensione alta 960 con le nuvole a Y 640, i fondali veri, Erice a Y 814; `TerrainEra` avvisa chi entra in una città nata piatta. Prima di un rilascio con il file: confermare con il SITR la licenza del livello MDT 2013.
✅ Lo sfondo lontano: Erice e le Egadi all'orizzonte, oltre i 512 m che Minecraft disegna [TF-17, NC-21]. Codice completo, da guardare nel gioco alla prossima esecuzione dell'autotest: è la prima cosa da controllare, perché è codice grafico. Fatto (v0.11.0): il paesaggio vero fino a 45 km (`trapani_orizzonte.tphz`, 109 KB, dal Copernicus DEM) con Monte Erice, Monte Cofano, le tre Egadi e la piana con le saline; la curva della Terra, la foschia, le luci dei paesi di notte, il cappello di nuvola su Erice; `HorizonModel`, `Panorama`, `FarBackdrop`.
✅ Mare e coste con i fondali veri (EMODnet) e il centro a 4,5 m sopra l'acqua invece di 2; le Mura di Tramontana e la costa nord dopo il rilievo; il porto; le saline con le vasche, che sembravano mare aperto; Erice borgo dopo il rilievo [TF-18, TF-20-TF-23]. Codice completo, da guardare nel gioco alla prossima esecuzione dell'autotest. Fatto (v0.11.0):
   - il mare [TF-18]: fondali di EMODnet, otto biomi per il colore dell'acqua (turchese sulla sabbia, blu al largo, verde nel porto), posidonia, lastre di calcarenite e fango sul fondo;
   - le Mura di Tramontana [TF-20]: il camminamento in cima, a sei metri sul mare, con la Porta delle Botteghelle e la Porta sul Mare sotto, le scale di OSM, la spiaggia, i bastioni Conca e Imperiale;
   - il porto [TF-21]: traghetto su cui si sale, aliscafi, dieci pescherecci, schifazzo, bacino galleggiante con le navi in secca, carroponti, gru, fanali, container, pontili galleggianti con i gozzi dipinti, banchine con bitte, cime e reti;
   - le saline [TF-22]: le vasche vere di OSM con i colori della salamoia, 132 chiuse con la paratoia, i cumuli sotto le tegole, i sette mulini con le pale che girano al vento, il Museo del Sale;
   - Erice [TF-23]: i tre castelli, il Duomo con la torre, quattro chiese, le mura elimo-puniche con le porte e le torri, le case basse con i tetti di coppi, il Giardino del Balio, la nebbia del mattino.
   Nuove voci nate dal lavoro: misurare sul posto le quote del camminamento delle Mura; chiedere a un salinaro quali vasche sono fridde, ruffiane e caselle; le navi che arrivano e partono (oggi stanno ferme); l'interno visitabile degli aliscafi. I fenicotteri (E-70) sono nella fase 15.

**Monumenti**
✅ Monumenti fatti a mano, ognuno con il suo dettaglio riconoscibile e le misure vere dello studio (sezione 4): la Cattedrale con la cupola e il campanile, la Torre di Ligny senza merli, la Colombaia, la Torre dell'Orologio, Palazzo Senatorio; stampi per vestirli [TF-19, NC-3, NC-4]. Codice completo, da guardare nel gioco alla prossima esecuzione dell'autotest. Fatto (v0.11.0): la Torre di Ligny alta 12 m invece di 17, con i muri a scarpa che rientrano salendo, la balaustra al posto dei merli, le quattro garitte agli angoli, la porta dove arriva la via, tre piani e la scala fino in terrazza, il lastricato e gli scogli intorno al posto del prato; l'ex Mercato del Pesce con l'esedra dei quindici archi, il portico con i banchi del pesce e la fontana della Venere al centro della piazza (Blockbench); la Porta Oscura aperta sotto la Torre dell'Orologio. Fatti anche: Cattedrale, Purgatorio, Collegio, Annunziata, Sant'Agostino, San Domenico, San Francesco, San Pietro, Santa Maria di Gesù; Palazzo Senatorio e Torre dell'Orologio con i quadranti dalle lancette vere; Colombaia con la torre sul suo contorno; Palazzo delle Poste, Palazzo D'Alì, Palazzo della Giudecca, Lazzaretto; fontane del Tritone e di Saturno, statua del Re; la Villa Margherita con viali, cancelli, teatro, laghetto e voliere (`world/gen/monument`, `VillaMargherita`). Fatti con le voci del terreno e del mare, qui sopra: i mulini con le pale che girano (E-69), le Mura e i bastioni, i monumenti di Erice. Restano le altezze misurate con il LiDAR (TF-15).

**Orientarsi e vivere la città**
Codice completo (v0.11.0), provato senza il gioco; da guardare nel gioco alla prossima esecuzione dell'autotest.
✅ Atlante delle mete trapanesi, indicazioni a svolta con i nomi veri delle vie, minimappa nell'angolo, guida della città con ricerca e preferiti [NC-11, NC-12, NC-13, NC-96].
✅ Finestre accese la sera, panni stesi e tracce della vita, mercato settimanale con le bancarelle che si montano e si smontano, scene di luogo, eventi del giorno che cambiano la città [NC-15-19].
✅ Viaggi astratti con la posizione unica di ogni cittadino; visitatori e turisti nella popolazione; un'opzione «calendario reale» per la Settimana Santa [NC-20, NC-22, NC-23]. I viaggi verso i luoghi fuori mappa arrivano con le fasi 9 e 12.
🟡 Trapani come mondo principale del server dedicato, con il primo accesso davanti a casa [NC-14]: scritto, da avviare quando il proprietario del progetto accetterà l'EULA.
   Nuove voci nate dal lavoro: la nave da crociera vera in porto (fase 9; oggi ci sono i suoi passeggeri); gli strumenti in mano ai musicisti; la Villa Pepoli davanti all'Annunziata con i suoi viali; i banchi del mercato spostati a Fontanelle Sud quando il Comune finirà il trasloco; un parlante che riveda le nuove abbanniate e le domande.

## Fase 15 — Arredi, oggetti e personaggi su misura ⏳ (richiesta del 14 dicembre 2026; da [studi/BLOCCHI_ARREDI_PERSONAGGI.md](studi/BLOCCHI_ARREDI_PERSONAGGI.md) [BA] e [NC])
Oggi la mod non ha blocchi propri: panchine, tavolini, balconi, lampioni e semafori sono blocchi di Minecraft usati come segnaposto. Ogni nuovo modello nasce in Blockbench, con il Blockbench MCP, da misure e foto di riferimento reali, nella cartella `art/blockbench`; niente segnaposto primitivi. Il catalogo dello studio ha 228 voci con misure, riferimenti, forma tecnica, interazioni, colori, priorità e complessità.

**Strumenti e prerequisiti**
✅ Blockbench MCP nella sessione di lavoro (v0.11.0, server senza interfaccia 1.10.1 registrato; manca solo il plugin dentro l'app Blockbench): il plugin per Blockbench (copia controllata della versione 1.10.1) e il server senza interfaccia, che crea, controlla, renderizza ed esporta i modelli (JSON dei blocchi, classi dei modelli delle entità); validatore dei file; anteprime nei report; uno screenshot dell'autotest per ogni gruppo di modelli [BA 6.10, 6.11].
🟡 La feature `arredi` (v0.11.0; i tag `sedute` e `ringhiere_balcone` ci sono): blocchi orientabili con la forma di collisione del volume vero e il loro oggetto; pezzi più grandi di un blocco (`MultiArredoBlock`: si posano solo se tutte le celle sono libere, rompendone una parte cade tutto il pezzo e ne resta uno solo); luce del blocco ed elementi luminosi di notte (`light_emission`); `tools/sync_arredi.py` porta i modelli esportati nel gioco e divide per parti quelli grandi; un test controlla i file di ogni pezzo. Anche i giocatori si siedono, su ogni sedia, divano e panca (v0.11.0). Manca il tag `pali_semaforo` al posto del controllo sui blocchi vanilla che oggi fa funzionare i semafori [BA 6.4-6.7, 7.4].
🟡 I primi 20 modelli, in quest'ordine: vaso di gerani (collaudo dell'intera catena), sedia impagliata, tavolino e bancone del bar, macchina del caffè a leva, vetrina dei dolci, panchina della villa, lampione storico, lanterna a muro, ringhiera a petto d'oca, lastra del balcone, persiana, portone del palazzo, saracinesca, croce della farmacia, banco e cassetta del pesce, bitta, coppola, Zu Gerlando Coppolone [BA 8]. Fatti e nel gioco (18 arredi dei primi 20 e Zu Gerlando; in più ringhiera da balcone, lampione stradale moderno, paletto e cestino dei rifiuti): i sei del bar, panchina della villa, lampione storico, lanterna a muro, ringhiera a petto d'oca, lastra del balcone, persiana, portone del palazzo, saracinesca (le ultime tre si aprono e si chiudono), croce della farmacia, banco e cassetta del pesce, bitta; provati nell'autotest al bar di Piazza Vittorio Emanuele e davanti al Mercato del Pesce. Zu Gerlando Coppolone ha modello, texture, animazione in codice e battute; la coppola (A-01) è un oggetto da mettere in testa. I primi 20 sono tutti fatti.
🟡 Gli arredi nella città generata: al posto dei segnaposto (lampioni, panchine), negli interni (`InteriorPlan`, sotto) e sulle facciate (fase 14). Fatto (v0.11.0): lampioni (storici e moderni, il grande palo del porto e i lampioni pedonali del centro), balconi, persiane, lanterne a muro, portoni dei palazzi (aperti), saracinesche delle botteghe, serbatoi e antenne sulle terrazze, stendibiancheria, cornicioni, cordoli e le 74 panchine reali (panchina della Villa, con il tag `sedute` per sedersi), gli interni.

**Interni** (96 voci) [BA 3, 7.2]
✅ Bar, caffè, pasticceria e gelateria; panificio; pescheria, macelleria, alimentari e fruttivendolo; tabaccheria, farmacia, ferramenta, barbiere e botteghe; ristorante, trattoria e pizzeria; circolo dei pensionati; casa trapanese; uffici del Comune, aula del Tribunale, caserma dei Carabinieri e Questura; redazione, associazione antiracket; chiesa, solo con arredi decorativi e con rispetto (v0.11.0): 201 pezzi, 147 modelli in Blockbench, 36 mestieri. Da guardare nel gioco.
✅ Il piano degli interni (`world/gen/interior`, puro e coperto da test): allestimento scelto dal luogo nei dati o dal tipo di edificio, tavoli e sedute con i passaggi liberi, controllo che da ogni sedia si arrivi alla porta, il posto del commerciante dietro il bancone, stanze nei piani alti (v0.11.0).
✅ Il bene confiscato riusato con gli arredi del suo nuovo uso (v0.11.0, da guardare nel gioco): doposcuola, biblioteca, centro giovanile, centro anziani, sportello antiracket, cooperativa; il piano terra si taglia e si arreda di nuovo quando il progetto apre, e ci va la gente del quartiere; accanto alla porta, la targa di marmo ([CIVIC.md](CIVIC.md)).
✅ Le interazioni degli arredi (BA, colonna «Interazioni»; v0.11.0, da guardare nel gioco): il caffè dalla macchina, la briscola, la scopa e il biliardo al circolo, il cùscusu da incocciare, la cucina di casa, il giornale, la bacheca, la palina, gli sportelli, il bancomat, il barbiere, i cestini, la bitta ([USI.md](USI.md)).
   Nuove voci nate dal lavoro: il laboratorio del retroincastro al banco del corallaro (idea 20 dello studio); la lavagna di scuola su cui scrivere; la tenda della cucina che si apre; il torneo del circolo; l'estintore dei luoghi pubblici; la deposizione al banco del testimone (fase 13).
✅ Le vetrine con la merce vera del negozio dell'economia, con prezzi e scorte, e il soppalco nelle botteghe alte (v0.11.0, da guardare nel gioco).

**Esterni** (70 voci) [BA 4, 7.3]
🟡 Luce (lampioni storici, lanterne a muro, lampioni del porto); sedute e arredo urbano; facciate, porte e balconi (ringhiere a petto d'oca, persiane, portoni, saracinesche, citofoni); insegne e segnaletica (croce della farmacia, la T dei tabacchi, targhe delle vie, paline, semafori); commercio di strada e mercato; porto e pesca (bitte, nasse, reti); spiaggia e lidi; saline con i cumuli e i mulini rifatti; fontane; Villa Margherita. Fatti (v0.11.0): le luci, la facciata del centro, il porto e la pesca (E-50…E-58, gozzi e schifazzo compresi), le saline (E-64…E-69), le fontane e la Villa, il commercio di strada e il mercato (E-44…E-49, con il palco, il cantiere e il mercatino di Natale). Il 15 dicembre, per finire: l'insegna di ogni negozio con il suo nome, targhe, numeri civici e citofoni che rispondono (E-28…E-31, E-35, E-38…E-40), cartelli, paline e semafori (E-41…E-43), fontanelle, cestini, mastelli, cassonetti, rastrelliere, fioriere, panca di arenaria, edicole votive (E-07…E-19, E-37), la spiaggia e i sei lidi d'estate (E-59…E-63), i fenicotteri e in più i gabbiani (E-70). Tutte le settanta voci sono scritte e provate senza il gioco; da guardare in partita. Restano le interazioni di priorità C: ormeggiare alla bitta, rammendare le reti, gettare nel cestino.
✅ Dati in più dal file OSM locale (v0.11.0, formato 6): 289 oggetti di strada, tra cui fontanelle, cestini, edicole votive, paletti, stop, limiti, inizio dei centri abitati, pietre miliari, passaggi a livello, colonnine. I lampioni reali non ci sono: in tutta la zona OpenStreetMap ne ha uno solo.
✅ Il Lungomare Dante Alighieri come nelle foto (v0.11.0): carreggiata larga, marciapiede rosso, balaustra di pilastrini, massi.
🟡 **Confronto con le foto, luogo per luogo**: il lungomare sembrava a posto nei dati ed era sbagliato dal vero. Le foto geolocalizzate di Wikimedia Commons (decine lungo Via Garibaldi, Via Fardella, il porto, la stazione) si confrontano con la stessa vista della città generata, e ciò che non torna si corregge. Si guardano soltanto, non entrano nella mod. Fatti (v0.11.0): Via Fardella, il porto da Viale Regina Elena a Via Ammiraglio Staiti, Piazza Garibaldi con il monumento e il Grand Hotel, il Palazzo del Governo, la stazione e Piazza Umberto I, la Casina delle Palme, Piazza Lucatelli, il terminal e le Vele, le luci del Corso; il 16 dicembre la Questura, la Dogana, Palazzo Lucatelli con la scalinata, il palazzo chiaro accanto al Grand Hotel, la stazione marittima, in Via Garibaldi il palazzo delle trifore, Palazzo Milo e Palazzo Riccio di Morana, l'arco del Vescovado, una casa di Via Ammiraglio Staiti. Resta tutta la città nuova, dove le foto sono poche.
   Nuove voci nate dal lavoro: i giorni veri della raccolta differenziata, quartiere per quartiere, se il Comune li pubblica; le tariffe e gli orari veri della spiaggia libera attrezzata; gli altri uccelli delle saline (cavaliere d'Italia, avocetta, spatola, garzetta: la checklist del 2018 ne conta 229 specie); un venditore ai casotti del lido; una registrazione con licenza libera dei fenicotteri e dei gabbiani di Trapani.

**Personaggi** (34, più 28 accessori) [BA 5, NC-31, NC-32]
✅ I capi inventati delle quattro organizzazioni e dei sette gruppi della provincia, in caricatura: la satira colpisce i capi, nessuna somiglianza con persone reali, nessuna uniforme con stemmi veri. Fatti tutti e undici (v0.11.0), con le scene: la riunione delle famiglie sul lungomare, il capo accanto all'auto del messaggio per la provincia, i finali della carriera in prima pagina, le fotografie stilizzate della Gazzetta. Da guardare nel gioco.
✅ Le 23 figure della vita trapanese, anche bizzarre (v0.11.0, da guardare nel gioco): il pescivendolo che abbannìa, la signora che cala il panaru dal balcone, i pensionati del circolo, l'ambulante con il motocarro, il vigile agli incroci, il parroco sul sagrato, il maresciallo Lo Cascio in caserma, il giornalista, l'avvocato, il turista, lo studente, il pescatore che rammenda, il salinaro della raccolta, il barista, la nonna, u zu al fresco, il venditore di calia, la banda, i volontari di «Spalla a Spalla» e della cooperativa, i portatori.
   Nuove voci nate dal lavoro: la lenza del pescatore a riposo; la cartina del turista al contrario; il vigile che scrive la multa a chi parcheggia male (serve la sosta vietata, fase 7); il presepe di Natale e il banditore del pesce all'asta come altre scene a ora fissa.
✅ Accessori in mano e in testa (v0.11.0): 54 oggetti in Blockbench, tutti e ventotto quelli dello studio più gli altri che servivano, portati secondo mestiere, età, ora e stagione; 51 gesti e animazioni sul modello nuovo dei cittadini; volti e corporature tutti diversi, composti strato per strato [NC-31, NC-32].
✅ Mobili funzionali per la casa del giocatore [NC-58]: armadi, credenze, comò, dispensa e frigorifero tengono le cose, sul letto si dorme e nella controra si fa la pennichella (v0.11.0, da guardare nel gioco).
✅ Oggetti in 3D in mano, con l'icona 2D nell'inventario [NC-101] (v0.11.0, da guardare nel gioco): cinquantaquattro accessori e trentacinque oggetti da mangiare, regalare, portare. Le icone restano quelle disegnate a sedici pixel, più leggibili di una fotografia del modello.
✅ **Veicoli** (voce nata dal lavoro): motorino, utilitaria, motocarro e autobus rifatti in Blockbench, con i vetri trasparenti, l'abitacolo che si vede dal posto di guida e i fari accesi la sera (v0.11.0, da guardare nel gioco). Restano: gli sportelli che si aprono, la piega del motorino in curva, le ruote che sterzano, i suoni (fase 16).

**Regole**: ciò che sta fermo è un modello JSON; il renderer serve solo per ciò che si muove o cambia; personaggi, barche e pale dei mulini sono entità; un chunk resta sotto i 2 ms in media (oggi è così nei quartieri nuovi; nel centro fitto 4-5, vedi [PERFORMANCE.md](PERFORMANCE.md)); chiese, edicole e processioni chiedono rispetto e nessuna immagine sacra.

## Fase 16 — Idee da NapuliCraft ⏳ (richiesta del 14 dicembre 2026; da [studi/NAPULICRAFT_ANALISI.md](studi/NAPULICRAFT_ANALISI.md) [NC])
NapuliCraft (licenza MIT per il codice) usa le nostre stesse versioni: ne prendiamo solo le idee e le soluzioni tecniche, con contenuti, nomi e grafica nostri. Le voci su città, arredi e lingua sono nelle fasi 14, 15 e 17; i contenuti incompatibili con le nostre tutele restano fuori (sezione 8 dello studio: persone reali come esattrici, mercati di droga e armi, colpi e pizzo ricompensati, marchi reali, stereotipi).

**Cittadini** [NC-24-39]
🟡 Voci di quartiere con la loro fonte e una credibilità che cala a ogni passaggio (v0.11.0: un fatto della città — un reato, un borseggio, un fermo al posto di blocco, la cattura del latitante — lo vede chi abita più vicino, che lo racconta a due amici al giorno, fino a tre passaggi e per una settimana; «Che si dice in giro?» risponde come lo si sa: «l'ho visto con i miei occhi», «me l'ha detto X, che c'era», «si dice», «chiacchiere», con la credibilità 100, 70, 40, 10%). Testimoni che sanno solo ciò che hanno visto: così erano già i testimoni delle indagini. ✅ «Chiedi in siciliano» (v0.11.0): nel dialogo una riga per scrivere una domanda libera in siciliano, italiano o inglese; senza IA, sul server, le parole portano a ciò che il cittadino può rispondere in quel momento (nome, voci, novità, proverbi, leggende, visita, favori, saluti…), e quello che non si capisce riceve un onesto «Nun capìvi».
🟡 La parola data e le richieste dei vicini (v0.11.0: chi ha simpatia per il giocatore accetta una mano con la spesa — semola, sale delle saline, caffè macinato, ricotta… — da portare entro domani; chi mantiene la parola è rimborsato e guadagna fiducia, chi la manca viene ricordato; un favore alla volta). Obiettivi personali 🟡 (v0.11.0: chi ha simpatia per il giocatore racconta il suo sogno, sempre lo stesso e suo: la laurea restando a Trapani, la bottega senza dare niente a nessuno, il nipote lontano da certa gente, la vara con i nipoti sotto; il gioco non li realizza ancora). Il prezzo dell'amicizia ✅ (v0.11.0: un amico a corto di soldi chiede sul telefono € 50 «te li ridò sabato»; di persona si presta o si dice di no; il sabato quattro volte su cinque tornano, con più fiducia, e quando non tornano l'amicizia resta). ⏳ scenette di strada con le nuvolette e piccole scene di vicinato 🟡 (v0.11.0: due vicini che si incontrano accanto al giocatore recitano una scena in quattro battute — i panni che sgocciolano, il motorino davanti al portone, il gatto e le sarde, chi porta la vara, la radio nella controra —; dalla v0.11.0 anche le scene a tre voci, in sei battute, quando un terzo vicino è lì accanto: la doppia fila, il pacco del corriere, la partita, lo scirocco, il mercato, il cane del terzo piano).
🟡 Il pranzo della domenica (v0.11.0: la mamma che chiama, vedi la voce del telefono); il lutto di chi muore di vecchiaia (v0.11.0, fase 11). I punti d'uso in casa ✅ (v0.11.0, fase 15: la cucina di casa, armadi e letti, gli arredi che si usano); le prenotazioni ✅ (v0.11.0: un tavolo per stasera alle nove chiesto al ristoratore, prima delle otto; chi arriva entro la mezz'ora cena con il cùscusu di pesce, chi non viene è ricordato dalla casa); le code ✅ (v0.11.0, fase 15: l'eliminacode agli sportelli di posta, banche e Comune, il numero chiamato con il campanello, la pazienza che finisce). ⏳ Ciclo di vita del censimento; nomi e origini della Trapani di oggi; le «donne di fora» come folklore benevolo e le leggende raccontate sulle Mura ✅ (v0.11.0: ogni sera dalle 17:30 un anziano del centro storico siede al Bastione Conca e racconta a chi lo chiede la falce di Cerere, i buoi della Madonna, Erice figlio di Venere, le «belle signore» che di notte visitano le case pulite, la sentinella delle notti di tramontana).

**Lavoro, economia e cucina** [NC-40-57]
🟡 Mestieri trapanesi (v0.11.0): l'apprendistato a bottega dal mastro (fornaio, pasticcere, barista, pescivendolo, corallaro), la carriera in tre gradi con gli attrezzi numerati che il mastro consegna, il catalogo dei mestieri in dati (`data/trapani_mafia/mestieri/catalogo.json`); il turno è due ore di gioco in bottega col mastro, pagato per grado, uno al giorno. Il lavoro fisico gesto per gesto 🟡 (v0.11.0: durante il turno ogni gesto sugli arredi del mestiere — la madia e il banco del pane, la macchina del caffè, il banco del pesce… scritti nel catalogo — vale sei minuti di turno; i gesti con un esito proprio, come il retroincastro del corallo, restano quelli della fase 11).
Cooperativa sul bene confiscato ✅ (v0.11.0: il negozio con i prodotti delle terre confiscate e chi ci lavora; le terre e il lavoro dei giocatori: chi chiede a uno dei soci diventa socio lavoratore di «Terra Ritrovata», la mattina dei giorni feriali dalle 7 alle 12:30 si lavora nell'uliveto confiscato con il lavoro della stagione — potatura, orto, mietitura, orto d'estate, vendemmia, olive — e a fine turno la paga sociale di € 35, uguale per tutti, va sul conto; chi sta con un'organizzazione non è preso e non è pagato; nei giorni del campo la mattina si regala). Attività con dipendenti NPC ✅ (v0.11.0: chi ha una bottega assume un disoccupato della città; al banco negli orari di bottega, incassi più alti di un quarto, stipendio di € 25 al giorno, e chi non lo paga lo perde). Filiera del pesce e del pane ✅ (v0.11.0: i giorni del fermo per il gasolio e del maestrale le barche restano in porto e in pescheria e al mercato il pesce fresco è finito; il pane si impasta di notte, esce dal forno alle cinque, alle sette il fornaio più giovane porta la cesta al negozio di alimentari più vicino, dove c'è dalle otto, la città lo compra quasi tutto entro mezzogiorno, la domenica si sforna la metà e il pane rimasto diventa la muddica del giorno dopo, per la pasta ca' muddica; il turno di notte dell'apprendista fornaio mette dodici pagnotte sul banco); bilancio del Comune trasparente ✅ (v0.11.0: nell'app Comune le entrate e le uscite del mese ricavate dal mondo: tributi degli adulti, Regione, risarcimenti dei condannati; autobus, beni confiscati aperti, feste del mese, scuole, manutenzione, la commissione quando il Comune è sciolto; il saldo); scambio sicuro tra giocatori ✅ (v0.11.0: `/trapani vendi <giocatore> <euro>` con la cosa in mano, l'altro accetta con un clic entro un minuto e a meno di sedici blocchi; soldi e cosa si spostano insieme, o non si sposta niente); guasti in città da riparare ✅ (v0.11.0: ogni mattina una tubatura si rompe sotto due vie del centro, l'acqua scorre sul basolato; chi passa la segnala al Comune con un clic e due operai arrivano entro l'ora; chi segnala guadagna la gratitudine della città).
🟡 Catalogo della cucina trapanese con le postazioni e cùscusu di famiglia (v0.11.0: sette ricette, [USI.md](USI.md)). La Cena di San Giuseppe ✅ (v0.11.0, fase 11); lo scirocco con la foschia ✅ (fase 11). Il calore ✅ (v0.11.0: d'estate e con lo scirocco, all'ora della controra, sotto il cielo aperto ci si stanca e viene fame; ombra, interni, mare o una granita lo tolgono); le ricette con la lista della spesa ✅ (v0.11.0: se ai fornelli manca qualcosa, il telefono riceve la lista di tutto quello che manca, con le quantità e i negozi che lo vendono); l'ambulatorio ✅ (v0.11.0: medici e infermieri visitano chi lo chiede, curano chi ne ha bisogno con il ticket di € 18, esente chi non può, rimandano a casa chi sta bene). Cibo di strada 🟡 (c'è: arancine e pane cunzato nelle friggitorie, calia e simenza del venditore ambulante, rianata nei forni, granita d'estate, le consegne a domicilio). L'enigma del cùscusu ✅ (v0.11.0: una nonna di San Pietro non dice il segreto, ma la vicina, un pescivendolo e il parroco ne sanno un pezzo ciascuno — il brodo di scorfano, la cannella, l'alloro tolto prima di servire —; chi li raccoglie e glieli ripete ha una pentola di cùscusu e la sua benedizione). ⏳ la scuola che funziona davvero 🟡 (v0.11.0: la campanella alle 8:30 e alle 13 dal lunedì al venerdì, e all'una davanti a ogni scuola un genitore per ogni bambino tra i 6 e gli 11 anni, sempre lo stesso, ad aspettare l'uscita); ospiti, coinquilini e permessi (🟡 le chiavi date agli altri giocatori, vedi la voce delle case).

**Case e telefono** [NC-59-65]
🟡 Morosità, sfratto e Fondo antiusura (v0.11.0: lo sfratto dopo tre giorni c'era; al primo pagamento mancato di casa o mutuo il Fondo antiusura dell'associazione offre € 600 senza interessi, restituiti a rate da € 30 la mattina quando c'è abbastanza). Campanello e chiavi ✅ (v0.11.0: `/trapani casa chiavi <giocatore>` dà le chiavi di case e botteghe, `riprendi` le toglie; chi non ha le chiavi non apre porte, botole e cancelli dei lotti di un altro giocatore e suona il campanello, che arriva sul telefono del padrone). Casa piena ✅ (v0.11.0: tre o più giocatori nella casa di uno di loro fanno la tavolata: tutti sfamati, e la casa di chi ospita ricordata come accogliente, una volta al giorno).
🟡 Numero antiracket e 112 con una risposta fisica (v0.11.0: il 112 manda la pattuglia a chi chiama; lo Sportello antiracket «Spalla a Spalla» manda un volontario in pensione che raggiunge a piedi il punto della chiamata e, se c'è una bottega vicina, la porta nel comitato); la chiamata della mamma con il conto alla rovescia (v0.11.0: la domenica alle 10:30 il pranzo alle due a casa sua, una barra che si consuma, busiate e cannoli a chi arriva in tempo). Lo scambio dei contatti tra giocatori (v0.11.0): di persona, entro sei blocchi, con `/trapani numero <giocatore>` e un clic per accettare; il contatto apre i messaggi. Servizi con consegna fisica ✅ (v0.11.0: `/trapani ordina arancine|pane_cunzato|busiate|cannoli`, pagato subito, dalle 11 alle 21:30; un fattorino della città arriva a piedi dove sei, seguendoti; se non ti trova in due ore, i soldi tornano). Fotocamera e taccuino ✅ (v0.11.0: la fotocamera si compra nei negozi di elettronica e l'hanno giornalisti e forze dell'ordine dal primo giorno; ogni scatto stampa una foto con via, giorno, ora e le persone inquadrate; per chi indaga, la foto della scena dove c'è un indizio del proprio caso lo rivela; il taccuino è il libro con penna, in vendita in libreria).

**Mobilità** [NC-66-73]
⏳ Orari deterministici per autobus, treno e aliscafi, con mezzi virtuali quando nessuno guarda (autobus fatti nella fase 9 [4]); la funivia Trapani–Erice ✅ (NC-67, v0.11.0).
Pedoni che si scansano ✅ (v0.11.0: davanti a chi guida la gente si sposta di lato, prima se si va forte, e ogni tanto dice la sua). ⏳ Precedenze agli incroci; danni, guasti e guida prudente; carro attrezzi, rimozione e depositeria ✅ (v0.11.0: il mezzo di un giocatore lasciato un giorno intero in mezzo alla strada va alla depositeria comunale, il parcheggio grande vicino al Borgo; l'avviso arriva dalla Polizia Municipale, e si riprende pagando € 75 di spese); fari, clacson e motori 🟡 (v0.11.0: il clacson di chi guida sul tasto H, il colpetto trapanese che saluta e dice «spostati», uno al secondo; i fari accesi c'erano dalla fase 15); a bordo con corridoio, posti in piedi e salita animata; casco e codice della strada ✅ (v0.11.0: in motorino o in motocarro senza niente in testa, sotto gli occhi di un poliziotto, un carabiniere o un vigile, la prima volta un avviso, poi la multa di € 83 una volta al giorno).

**Giustizia e ordine pubblico** [NC-74-82]
🟡 La denuncia ritardata e la paura della vittima (v0.11.0: il negoziante a cui un giocatore chiede la busta denuncia dopo uno-tre giorni, meno se la radio ha reso la via più coraggiosa o la bottega è nel comitato; un altro giocatore che entra e gli dice «Lei non è solo» lo fa denunciare subito). Notifica a mano degli atti (v0.11.0: l'avviso di conclusione delle indagini del processo lungo lo porta a piedi un cancelliere del Tribunale, dovunque sia il giocatore; chi non si trova in un'ora e mezza lo riceve per compiuta giacenza); posto di blocco (v0.11.0: il martedì e il sabato dalle 21 a mezzanotte due carabinieri su Via Giovanbattista Fardella o Viale Regina Margherita fermano chi passa guidando; chi è ricercato scende dal mezzo e viene fermato); borseggiatori da fermare (v0.11.0: il giovedì mattina al mercato e il sabato alla passeggiata due giovani cercano tasche distratte; chi li prende e ci parla entro novanta secondi riavrà i soldi, la polizia li può fermare prima). Centrale operativa con caposquadra ✅ (v0.11.0: ogni reato segnalato arriva sul telefono dei giocatori delle forze dell'ordine con la via e la distanza; il caposquadra di turno è chi ha la migliore reputazione con la giustizia, e per i reati gravi gli altri aspettano la sua parola). Una fuga equa ✅ (c'era dalla v0.3: gli agenti inseguono a piedi senza armi, quanti ne servono per il livello di ricerca, e chi rompe la linea di vista e corre lontano fa calare il livello); prove e sequestri che diventano beni confiscati 🟡 (v0.11.0, fase 10: segui il denaro, il sequestro e le fasi della confisca). La traduzione alla Casa circondariale 🟡 (v0.11.0: prima della cella dieci secondi all'ingresso del carcere vero, l'ufficio matricola con le impronte e la polizia penitenziaria; il tempo della pena comincia in cella. Il tragitto a piedi con la scorta è da fare). Si scava solo nei blocchi dei giocatori ✅ (v0.11.0: in città, in sopravvivenza, si rompe quello che hanno messo i giocatori — scritto nel suo chunk —, quello dei propri lotti o di chi ci ha dato le chiavi, e quello che cresce; mura, strade e palazzi restano come li hanno fatti i dati; `gameplay.protectCity`).

**Media, vita sociale e sport** [NC-83-93]
🟡 Radio di quartiere satirica (v0.11.0, fase 10: Radio Tramontana); una TV locale inventata (v0.11.0: l'app «Tele Drepano» con il palinsesto del giorno che segue la città — la partita del Granata, lo scirocco, la notte della festa — e il telegiornale che legge i titoli della Gazzetta); chat di prossimità (v0.11.0: `gameplay.proximityChat` nella configurazione, 0 spenta; in città la chat arriva solo a chi è entro quei blocchi); la movida analcolica della Marina (v0.11.0: il venerdì e il sabato sera un giovane su tre, tra i 16 e i 30 anni, al Lungomare Dante Alighieri e in fondo a Via Torrearsa, a gruppetti). Uscire in comitiva 🟡 (la sera della Marina, a gruppetti, e la passeggiata); la vetrina ✅ (dalla fase 15 le vetrine mostrano la merce davvero in vendita; v0.11.0: chi ha una bottega scrive con `/trapani vetrina <testo>` il cartellino a penna attaccato al vetro, fino a quaranta lettere, che vedono tutti quelli che si fermano a guardare; senza testo lo toglie). ⏳ Colonna sonora per situazioni; la propria musica sull'autoradio.
🟡 Il torneo dei rioni (v0.11.0: il giorno 20 di ogni ciclo, dalle 15:30 alle 19, i ragazzi di quattro quartieri sul campo più grande della città, i vicini intorno, il risultato la sera sul telefono e la notizia sulla Gazzetta; si gioca per il quartiere, non per soldi); la palestra popolare nel bene confiscato (v0.11.0: un uso nuovo dei beni, aperta la sera dal lunedì al sabato, seguita da pensionati in forma, studenti e disoccupati, conta tra i servizi che tengono i ragazzi lontani dalle organizzazioni). Il basket 🟡 (v0.11.0: il Drepanum Basket, squadra inventata, gioca la domenica fuori dall'estate e il lunedì la Gazzetta racconta come è andata). La regata ✅ (v0.11.0: il giorno 14 di ogni ciclo, senza maestrale, la regata dei gozzi degli equipaggi dei quartieri, la gente sul Lungomare e la notizia sulla Gazzetta; le barche in gara: quattro gozzi da sei metri fatti nel MCP di Blockbench, nei colori dei quartieri, con quattro vogatori e il timoniere e le clip della voga, si allineano alle 17:45 sul percorso di 200 blocchi in mare davanti al Lungomare, partono alle 18 e si sorpassano a tre metri al secondo; chi arriva primo alza i remi e i telefoni dicono quale quartiere ha vinto). Il campetto restituito ✅ (v0.11.0: un uso nuovo dei beni confiscati, la scuola calcio popolare: i locali a piano terra fanno da spogliatoi e il campo più vicino, entro trecento blocchi, riceve due porte da calcetto, una per lato, che si guardano, e le righe bianche dipinte (lati, linee di porta, metà campo, angoli: pezzi fatti nel MCP di Blockbench); i campi su cui i dati mettono una casa sono esclusi; dal lunedì al sabato dalle 16 alle 19:30, d'estate anche la mattina, una quindicina di bambini tra i 7 e i 14 anni corrono per il campo con l'allenatore a bordo; conta tra i servizi che tengono i ragazzi lontani dalle organizzazioni).

**Interfaccia e qualità** [NC-94-104]
🟡 Primi passi legati ad azioni vere (v0.11.0): l'app «Primi passi» con sei cose che si spuntano facendole davvero (il caffè al bar, presentarsi a qualcuno, la passeggiata sul Corso, l'arancina, l'autobus, il mare dalle Mura di Tramontana) e una cassatella di benvenuto alla fine. Da fare: opzioni di accessibilità ✅ (v0.11.0: `accessibility.reduceEffects` toglie i coriandoli di Carnevale e alleggerisce la foschia di scirocco; l'italiano accanto al siciliano sempre visibile c'era già, `sicilian.italianBeside`, e il tasto I); diario come proiezione dello stato del gioco ✅ (v0.11.0: l'app Diario racconta chi sei in città e con quale famiglia, la stima della città e della giustizia, le cose fatte e andate storte, la parola mantenuta e mancata, condanne, sorveglianza, debiti col Fondo, white list, primi passi e gli ultimi movimenti del portafoglio, leggendo solo quello che il gioco sa già); scelte rapide con i dialoghi vanilla e token monouso; souvenir onesti ✅ (v0.11.0: il negozio di souvenir vende pupi, strummula, coffa, sale delle saline e il ciondolo di corallo; `SouvenirTest` controlla che nessun souvenir venda la mafia).
🟡 Provenienza di ogni asset e controllo automatico delle licenze (v0.11.0: `docs/PROVENIENZA.json` con una regola per ogni sorgente, la licenza tra quelle ammesse; `ProvenienzaTest` fallisce se un file distribuito non ha la sua regola). La batteria di verifica c'è (gli autotest del gioco, `docs/TESTING.md`). Telemetria locale ✅ (`performance.telemetry`: popolazione e vita della città scrivono i loro tempi nel log, niente esce dal computer).

## Fase 17 — Il siciliano dappertutto 🟡 (richiesta del 14 dicembre 2026; da [studi/SICILIANIZZAZIONE.md](studi/SICILIANIZZAZIONE.md))
Le persone parlano siciliano; i documenti ufficiali restano in italiano.
🟡 Lingua «Sicilianu» (v0.11.0): 941 voci dell'interfaccia in siciliano (le 913 preparate più 28 nuove); 84 restano in italiano per un motivo scritto (atti giudiziari, Memoria e 21 marzo, nomi propri, avvisi su età e modalità scuola, testi per gli operatori, sottotitoli).
🟡 L'italiano su richiesta: al passaggio del mouse su ogni messaggio della mod in chat, sui pulsanti, sulle voci delle app (63 punti in 14 schermate) e sulle descrizioni degli oggetti, arredi compresi; sotto il siciliano nel telefono (pastiglia «IT» o tasto I); sempre affiancato nella scelta del ruolo. Sulla bacheca solo al passaggio del mouse, perché le righe hanno altezza fissa.
🟡 19 alias siciliani dei comandi accanto a quelli italiani (13 di primo livello: `trasi`, `nesci`, `unni`, `genti`, `sordi`, `telefunu`, `fazzioni`, `ruolu`, `ncarichi`, `giustizzia`, `ndagini`, `famigghia`, `pruvincia`; 6 di secondo: `vai strata`, `vai chiazza`, `vai quarteri`, `sordi pigghia`, `sordi metti`, `genti talia`); con «Sicilianu» i menu di Minecraft in italiano invece che in inglese.
🟡 29 messaggi del telefono nella lingua di chi li legge, anche su un server dedicato, col sottotitolo italiano; 27 battute dei dialoghi normalizzate nell'ortografia.
⏳ Revisione del siciliano con parlanti trapanesi (interfaccia, messaggi nuovi, battute normalizzate); dopo, togliere «sperimintali» dal nome della lingua. L'esportazione dei testi per la revisione c'è (v0.11.0: `tools/esporta_siciliano.py` scrive `reports/revisione-siciliano.csv`, 3.986 righe tra interfaccia e battute, con italiano, inglese, certezza e una colonna per la correzione del revisore). ⏳ Siciliano anche per i testi del gioco base [NC-97, NC-98].
✅ Sottotitoli inglesi (v0.11.0): `sicilian.besideLanguage = "en_us"` mette l'inglese al posto dell'italiano accanto e sotto il siciliano, al passaggio del mouse, nel telefono e sugli oggetti, per chi non legge l'italiano. I messaggi scritti con il sottotitolo italiano fisso restano in italiano.
✅ Le controparti del registro dei movimenti (Fondo antiusura, Polizia Municipale, parti civili, Casa circondariale) sono chiavi tradotte da chi legge, nel portafoglio e nel diario; «Negozio» nell'app Comune e sulla mappa del telefono pure (v0.11.0). I nomi propri (la Gazzetta della Falce, il Cous Cous Fest, il taxi) restano come sono.

## Fase 19 — Trapani che funziona: strade, servizi, logistica ⏳ (richiesta del 20 dicembre 2026; da [studi/URBANISTICA_LOGISTICA.md](studi/URBANISTICA_LOGISTICA.md) [UL])
Le cose di tutti i giorni che fanno una città vera: il camion dei rifiuti, l'acqua a turni, il furgone in doppia fila, il pacco che non trova nessuno, il cantiere che chiude mezza via, la ZTL del centro. Ditte, corrieri e mezzi sono inventati e senza marchi; le istituzioni hanno il loro nome vero e le persone sono inventate; i disservizi non hanno colpevoli con nome. Ogni voce ha una classe pura con il suo test; i dati reali ancora «da verificare» (calendari, tariffe, orari) restano di fantasia dichiarata.

**Servizi urbani**
⏳ Calendario della raccolta differenziata con cinque contenitori e giri del camion all'alba [UL-1, UL-2]; il sacco fuori orario e il cumulo abusivo con la segnalazione al Comune [UL-4]; il giocatore operatore ecologico per quattro ore all'alba con gli adesivi sui mastelli sbagliati [UL-3].
⏳ Turni dell'acqua per quartiere, serbatoio sul tetto con livello, cisterna di casa e autoclave, autobotte e coda alla fontanella, la crisi idrica come evento di ciclo con le fasi allerta, turni, rientro [UL-5, UL-6, UL-7, UL-8].
⏳ Luci che si guastano e squadra degli elettricisti, spazzatrice e divieti di sosta per la pulizia, potatura degli alberi, cimitero con orari e giorni speciali (rispetto assoluto, nessuna battuta) [UL-33, UL-34, UL-35, UL-32].

**Strade, traffico e sosta**
⏳ App «Viabilità» e ordinanze del Comune (chiusure, divieti per i mezzi pesanti d'estate sul lungomare) [UL-13, UL-14]; precedenze agli incroci senza semaforo e rotatorie (chiude il limite scritto in VEHICLES.md) [UL-15]; ore di punta e traffico scolastico [UL-16].
⏳ Doppia fila e multa del vigile, strisce blu con ausiliari e abbonamenti dei residenti, ZTL del centro con i permessi [UL-17, UL-18, UL-26]; cantieri stradali con sensi alternati, buche con segnalazione e rattoppo [UL-19, UL-20].
⏳ Carburante e distributori, patente e autoscuola, guasti e officine, tamponamenti con la constatazione amichevole, bici a noleggio sulla ciclabile del lungomare [UL-21, UL-22, UL-23, UL-24, UL-25].

**Logistica e posta**
⏳ Corrieri con ditte inventate e furgoni in doppia fila, armadietti dei ritiri, ufficio postale e postino, rifornimenti ai negozi del mattino [UL-9, UL-10, UL-11, UL-12].
⏳ Traffico del porto con camion e traghetti, asta del pesce all'alba, grossista di frutta, zona industriale di via Culcasi con i capannoni da affittare, Birgi come nodo di navette e taxi [UL-27, UL-28, UL-29, UL-30, UL-31].

**Architettura**
⏳ Percorso Liberty e Novecento nell'app Storia; i profili dei quartieri (portici di Cappuccinelli, verande di Fontanelle Sud, Casa Santa, Villa Rosina) come urbanistica rispettosa; ponteggi e restauri; scivoli e ascensori con il percorso senza gradini [UL-36, UL-37, UL-38, UL-39].

**Mestieri del giocatore e governo della mobilità**
⏳ Corriere, autista di autobus, navetta e taxi, camionista del porto, operaio stradale, vigile urbano come turni con gesti numerati e paga per grado [UL-40, UL-41, UL-42, UL-43, UL-44]; la giornata di un cittadino nel Diario [UL-45]; il piano urbano del traffico come gioco di governo per chi è eletto [UL-46].

## Fase 20 — La provincia viva ⏳ (richiesta del 20 dicembre 2026; da [studi/PROVINCIA_VIVA.md](studi/PROVINCIA_VIVA.md) [PV])
Ogni comune della provincia come luogo da abitare: area generata, stile urbano, strade, collegamenti, vita civica inventata, problemi veri, lavori di stagione. Un paese non è mai «il paese della mafia»: prima vengono la sua gente, il lavoro e le feste. Il numero della fase va assegnato dal coordinatore.

**Fondamenta in dati**
⏳ Profilo di ogni comune in un file di dati (abitanti, patrono, giorno nel ciclo, problemi, filiere, associazioni, testata, linee) con test di coerenza e controllo dei contenuti [PV-1].
⏳ Tre taglie di area generata (grande, media, piccola) con budget di blocchi ed entità, punti di arrivo su strada e ordine di costruzione: Marsala, Mazara, Alcamo, Castelvetrano, poi gli altri [PV-2]. Le porte del paese con i cartelli giusti [PV-3].
⏳ Manuale degli stili urbani e profili stradali per comune (pianta, materiali, facciate, vicoli, fondi) [PV-4, PV-5].

**Spostarsi**
⏳ Corriere di linea con orari veri e pendolari tra i paesi e Trapani, ferrovia con bus sostitutivi e riapertura, collegamenti marittimi che saltano col vento, porti minori, strada vera tra due paesi, mappa e agenda della provincia sul telefono [PV-6, PV-8, PV-9, PV-37, PV-38, PV-39]. Bollettino della viabilità provinciale [PV-7].

**Vita civica inventata**
⏳ Sindaco, giunta e consiglio inventati per ogni comune, elezioni comunali nel ciclo con soglia al 40%, Libero Consorzio con assemblea dei 25 sindaci, sei giornali e radio di zona, seduta del consiglio, sportello del Comune, rifiuti e decoro, cantieri [PV-10, PV-11, PV-12, PV-13, PV-31, PV-32, PV-33, PV-41].

**I problemi veri**
⏳ Acqua con turni e autobotti; stagione degli incendi dal lato del soccorso; spopolamento e rinascita (case a 1 euro, nuovi abitanti); turismo sotto pressione; allerte meteo e protezione civile; scuola e medico di paese; isole dipendenti dal mare [PV-14, PV-15, PV-16, PV-17, PV-18, PV-29, PV-30, PV-36, PV-40].

**Lavoro, cibo e stagioni**
⏳ Filiere in dati (vino, olio, pesce, sale, marmo, aglio, melone, capperi, formaggio), cantina sociale, frantoio, asta del pesce, marmo, mercato settimanale, corrieri e merce tra paesi, case e affitti per comune [PV-19, PV-20, PV-21, PV-22, PV-23, PV-24, PV-34, PV-35].

**Feste e comunità**
⏳ La festa patronale come modello per tutti i 25 comuni, associazioni (banda, pro loco, confraternita, squadra), sagre, derby dei paesi, figli lontani in provincia [PV-25, PV-26, PV-27, PV-28, PV-42].

**Il mondo più grande**
⏳ Simulazione aggregata dei cittadini della provincia (`ProvinciaSim`) e rilievo di tutta la provincia con il permesso del proprietario [PV-43, PV-44].

## Fase 21 — Casa, condominio e immobili ⏳ (richiesta del 20 dicembre 2026; da [studi/CASA_E_IMMOBILI.md](studi/CASA_E_IMMOBILI.md) [CI])

**Comprare casa**
⏳ Bacheca degli annunci con prezzi per zona (quotazioni OMI verificate), scheda e fascicolo dell'immobile [CI-1, CI-2]; la visita con l'agente e la trattativa [CI-3, CI-4].
⏳ Preliminare con caparra e trascrizione, rogito dal notaio con le imposte della prima casa, agevolazioni e decadenza [CI-5, CI-6, CI-7].
⏳ Mutuo con la perizia della banca [CI-8]; i controlli prima di firmare (visura, ipoteche, urbanistica, APE) e gli abusi con la sanatoria [CI-9, CI-10].

**Abitare**
⏳ Trasloco, arredo e utenze [CI-11, CI-12, CI-13]; l'acqua a turni di Trapani [CI-14]; rifiuti e TARI [CI-15].
⏳ Guasti e manutenzione, ristrutturazioni con CILA e SCIA, detrazioni edilizie [CI-16, CI-17, CI-18].

**Condominio e vicinato**
⏳ Il palazzo come condominio con i millesimi, l'amministratore, l'assemblea, le liti e la mediazione, il portiere [CI-19-CI-23].
⏳ Saluti, favori, rumori e feste, liti tra vicini, pettegolezzo e reputazione del palazzo [CI-24-CI-27].

**Affittare**
⏳ I tipi di contratto, la registrazione e il deposito, il giocatore proprietario, la morosità e lo sfratto con la procedura, gli studenti [CI-28-CI-32].
⏳ Affitti brevi, CIN e centro storico turistico [CI-33].

**Fare l'agente e le agenzie**
⏳ Il percorso per diventare agente, incarico, stima e provvigione, visite e reputazione [CI-34-CI-36]; il catalogo delle agenzie del territorio con nomi inventati [CI-37].

**Raggiri da riconoscere**
⏳ Annunci fantasma, falso proprietario, doppia vendita, abusi, ipoteche e stanze affittate a più persone, con i controlli per smascherarli e la segnalazione [CI-38-CI-42].

**Case pubbliche e borghi**
⏳ Case popolari e IACP, beni confiscati abitativi (se il proprietario lo vuole), case a un euro nel Belice, eredità, vendita della propria casa [CI-43-CI-47].

**Mercato e convivenza**
⏳ Il mercato che si muove con la città, la convivenza tra giocatori, il portafoglio di più case [CI-48-CI-50].

## Fase 22 — Il commercio, gli orari e le botteghe ⏳ (richiesta del 20 dicembre 2026; da [studi/COMMERCIO_ORARI_NEGOZI.md](studi/COMMERCIO_ORARI_NEGOZI.md) [CO])

**Il tempo delle serrande** [CO-1-17]
⏳ Tabella degli orari per tipo di bottega con pausa, riposo, stagione e festivi (`OpeningPlan`, dati in `data/trapani_mafia/orari`), la saracinesca che si alza e si abbassa con l'orologio, il cartello sulla porta con ferie e lutti [CO-1, CO-2]. La controra delle botteghe, l'alba dei forni e dei bar, il forno con lo sportello di notte, domenica e festivi, estate e inverno [CO-3, CO-4, CO-5, CO-6, CO-7].
⏳ Le farmacie di turno con il cartello e il campanello (app nel telefono), il negozio automatico h24 e i distributori senza farmaci, le edicole e i chioschi, la sera nelle vie del commercio [CO-8, CO-9, CO-10, CO-11].
⏳ La Marina di notte, il piano acustico con il comitato dei residenti, le gelaterie dopo cena, i locali serali, i lidi d'estate e la discoteca (solo 14+ nelle modalità previste) [CO-12, CO-13, CO-14, CO-15, CO-16, CO-17].

**Vestiti e botteghe di stoffa** [CO-18-26]
⏳ Catalogo dell'abbigliamento per categorie (uomo, donna, bambini, intimo, sportivo, cerimonia, pelletteria, scarpe, merceria, outlet), camerino con specchio, vestiti che si indossano e guardaroba dei cittadini per stagione, mestiere e festa [CO-18, CO-19, CO-20].
⏳ I saldi con le date ufficiali (inverno dal 5 gennaio al 15 marzo, estate dal 3 luglio al 15 settembre 2027) e la regola del prezzo più basso dei 30 giorni, l'atelier da cerimonia, il sarto, la merceria, il calzolaio, il centro commerciale di periferia [CO-21, CO-22, CO-23, CO-24, CO-25, CO-26].

**Le botteghe specializzate** [CO-27-43]
⏳ Ferramenta, duplicato delle chiavi (solo le proprie), ottico, gioielliere e corallaro, orologiaio, profumeria ed erboristeria senza consigli medici [CO-27, CO-28, CO-29, CO-30, CO-31, CO-32].
⏳ Cartoleria e rientro a scuola, giocattoli, nautica e pesca, casalinghi, elettronica e riparazione del telefono, fotografo, fiorista, ceramiche e usato con origine dichiarata, barbiere, parrucchiere ed estetista, lavanderia, tappezziere e corniciaio, tabaccheria come sportello senza lotto né scommesse [CO-33, CO-34, CO-35, CO-36, CO-37, CO-38, CO-39, CO-40, CO-41, CO-42, CO-43].

**Clienti, mercato e conto** [CO-44-46]
⏳ Il cliente abituale con lista della spesa, budget e fedeltà, il mercato con la contrattazione (piazzale Ilio e il trasferimento a Fontanelle Sud), il conto segnato sul quaderno senza interessi [CO-44, CO-45, CO-46].

**Il mestiere del bottegaio e gli anni** [CO-47-55]
⏳ La vita del bottegaio NPC, la gestione attiva della propria attività (orari, prezzi, assortimento, personale, saldi), il ciclo dei negozi che chiudono e aprono negli anni, gli affitti commerciali con contratto di 6 anni [CO-47, CO-48, CO-49, CO-50].
⏳ I controlli su scontrino, prezzi e igiene, i fornitori all'alba, il Natale e i mesi del commercio, il commesso che ti guarda (furto con ripresa e testimoni), la giornata del commercio libero [CO-51, CO-52, CO-53, CO-54, CO-55].

## Fase 23 — Chiese, clero, Caritas e la vita intorno a loro ⏳ (richiesta del 20 dicembre 2026; da [studi/CHIESA_CLERO_CARITAS.md](studi/CHIESA_CLERO_CARITAS.md) [CC])

**Le chiese e il clero ogni giorno**
⏳ Orari delle messe, campane e portoni: ogni chiesa ha il suo orario feriale e festivo (verosimile, da verificare), tre tipi di campana (a distesa, a rintocchi, a morto), il portone che si apre solo nelle ore di apertura, il galateo della chiesa (silenzio, passo lento, nessun mob ostile, nessun incarico delle organizzazioni) [CC-1, CC-2].
⏳ Il parroco inventato e la sua giornata (messe, confessioni, ufficio parrocchiale, visite, spostamenti tra più parrocchie), l'ufficio parrocchiale con i certificati e le messe in suffragio, il sacrestano come lavoro del giocatore, i diaconi, le suore e i frati carmelitani con il chiostro dell'Annunziata [CC-3, CC-4, CC-6, CC-27, CC-28, CC-47].
⏳ La messa della domenica come evento di quartiere, con la colletta per la Caritas, il caffè sul sagrato, la confessione senza contenuto (si vede solo la fila), il calendario liturgico (Ceneri, via crucis, veglia, Corpus Domini, Immacolata, Tutti i Santi) e il bollettino parrocchiale sul telefono [CC-5, CC-13, CC-22, CC-48].

**I sacramenti nella vita del censimento**
⏳ Battesimo, prima comunione, cresima, matrimonio e funerale completo (veglia, corteo, sepoltura, cunsolo, trigesimo) come eventi delle famiglie con inviti sul telefono, regali, pranzi e lavori per il giocatore (fioraio, fotografo, impresa funebre, organista); onomastici e messe in suffragio; la visita ai malati e il cimitero con le lampade [CC-7, CC-8, CC-9, CC-10, CC-11, CC-12, CC-31, CC-32, CC-33].

**Confraternite, ceti e feste**
⏳ Le confraternite oltre i Misteri (sede, statuto, quota, cassa, mutuo soccorso, nessun giuramento), la vita dei ceti durante l'anno (prove della banda, restauro degli argenti, sottoscrizioni), le feste patronali di quartiere, la quindicina vissuta da pellegrino all'Annunziata, la benedizione delle barche, i presepi delle chiese, i concerti d'organo e il museo diocesano [CC-23, CC-24, CC-25, CC-26, CC-34, CC-35, CC-36, CC-29].
⏳ L'archivio diocesano e le radici (ricerca genealogica sintetica per i figli lontani), il restauro di una chiesa con la raccolta di fondi, le parrocchie che si accorpano e il calo dei sacerdoti [CC-30, CC-45, CC-46].

**Caritas, povertà e volontariato**
⏳ La Caritas diocesana a Erice Casa Santa (centro di ascolto, sportello psicologico, percorsi), il pacco viveri delle parrocchie, l'invenduto di forni e ristoranti, il pranzo della Giornata mondiale dei poveri, il guardaroba, l'oratorio con catechismo e Grest, gli scout [CC-14, CC-15, CC-16, CC-17, CC-18, CC-20, CC-21].
⏳ La povertà come la vive la città (indice di fragilità per famiglia, aiuti discreti, notti di freddo e senza fissa dimora) e la «rete della speranza» di un quartiere come dinamica di lungo periodo [CC-19, CC-37, CC-50].

**Migranti, altre fedi e dialogo**
⏳ L'accoglienza e l'integrazione con rispetto (tappe, scuola di italiano, doposcuola, casa e lavoro), la comunità musulmana (venerdì, Ramadan, festa; sala di preghiera solo se verificata), la comunità ortodossa romena e le altre chiese cristiane, il dialogo interreligioso fra Trapani e La Goulette, i cappellani di ospedale, carcere e caserme, il parroco di frontiera e il bene confiscato [CC-38, CC-39, CC-40, CC-41, CC-42, CC-43, CC-44, CC-49].

## Fase 24 — Politica locale ed elezioni ⏳ (richiesta del 20 dicembre 2026; da [studi/POLITICA_ELEZIONI.md](studi/POLITICA_ELEZIONI.md) [PE])
Il sindaco eletto dai giocatori e dai cittadini, i consigli, le campagne, il voto nelle scuole, la prima seduta, il bilancio, l'albo online, le petizioni e i comitati di quartiere, in tutti i 24 Comuni della provincia, con persone, liste e partiti sempre inventati e satirici. Le regole elettorali siciliane stanno in un file di configurazione, con i valori ancora da verificare segnati; nessuna persona vera; il voto di scambio c'è solo come reato con conseguenze.

**Fondamenta**
⏳ Registro politico di ogni Comune (sindaco, giunta, consiglio, regole per fascia di abitanti), liste e simboli inventati, temi del quartiere, comportamento dell'elettore e calendario elettorale con i giorni protetti [PE-1, 2, 3, 4, 5].

**Candidarsi e fare campagna**
⏳ Requisiti, firme, programma in tre promesse, preferenze e percorso verso la carica di sindaco; manifesti negli spazi ufficiali, comizi, porta a porta, cene di quartiere con tetto di spesa, confronti alla radio e silenzio elettorale [PE-6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16].

**Il voto**
⏳ Seggio nella scuola, scrutatori e rappresentanti di lista, spoglio, ballottaggio e reati elettorali con le loro conseguenze [PE-17, 18, 19, 20, 21].

**Governare**
⏳ Insediamento, giunta, bilancio, sedute con il numero legale, ordinanze, albo online, gare e cantieri, opposizione, bilancio di mandato [PE-22, 23, 24, 25, 26, 27, 28, 29, 30].

**Antimafia e anticorruzione**
⏳ Accesso civico, incandidabilità, Prefettura e scioglimento con il giocatore al centro, il segnalante in Comune [PE-31, 32, 33, 34].

**Partecipazione**
⏳ Petizioni, comitati di quartiere, consulta dei giovani, bilancio partecipato [PE-35, 36, 37, 38].

**Sopra il Comune e nella provincia**
⏳ Libero Consorzio con il voto di secondo livello, elezioni esterne e referendum come sfondo, ordine pubblico dei seggi, i Comuni della provincia con il loro carattere, satira, sindaci NPC con routine e vicesindaco [PE-39, 40, 41, 42, 43, 44, 45].

## Fase 25 — Terra, orto e impresa ⏳ (richiesta del 20 dicembre 2026; da [studi/IMPRESA_TERRA_LAVORO.md](studi/IMPRESA_TERRA_LAVORO.md) [IT])

**Orto, acqua e attrezzi** [IT-1-8]
⏳ L'orto di casa con aiuole, semina, annaffiatura e raccolta, con il calendario delle colture dell'ovest siciliano in dati (`CropCalendar`) [IT-1, IT-2]; l'acqua come risorsa (rubinetto, cisterna, pozzo, autobotte, razionamento) e il ciclo di siccità [IT-3, IT-4]; gli attrezzi con usura e il capanno [IT-5]; parassiti, erbacce e rimedi semplici senza nomi di prodotti [IT-6]; compostiera [IT-7]; qualità dei raccolti che arrivano in cucina e sul banco [IT-8].

**Comprare, affittare e coltivare la terra** [IT-9-15]
⏳ La scheda catastale dei terreni, i prezzi per coltura in file configurabile (scala di gioco, da verificare) [IT-9]; il confinante e la prelazione con i trenta giorni [IT-10]; il notaio e il rogito [IT-11]; l'affitto del fondo [IT-12]; il pozzo con l'autorizzazione e i tempi [IT-13]; il consorzio di irrigazione e i turni dell'acqua [IT-14]; la terra abbandonata e il bando comunale [IT-15].

**Frutteto, uliveto, vigna** [IT-16-21]
⏳ Alberi che crescono in cicli e la potatura [IT-16]; la raccolta delle olive di ottobre-novembre con i raccoglitori stagionali [IT-17]; il frantoio e l'olio nuovo [IT-18]; la vigna e la vendemmia [IT-19]; la cantina e il vino liquoroso [IT-20]; i capperi a scalare e le erbe [IT-21].

**Trasformare** [IT-22-27]
⏳ La salsa di pomodoro d'estate in famiglia come rito e minigioco di tempi [IT-22]; *u strattu* al sole con i giorni di sole del meteo [IT-23]; pomodori secchi, conserve e dispensa [IT-24]; mandorle, fico d'India, marmellate, torrone [IT-25]; il laboratorio a norma con l'ispezione [IT-27]. (La voce IT-26 è scartata.)

**Vendere** [IT-28-33]
⏳ Il banco del produttore al mercato con prezzi e domanda [IT-28]; le regole della vendita diretta [IT-29]; la vendita in azienda e la cassetta settimanale [IT-30]; ristoranti e negozi che ordinano dal telefono [IT-31]; la cooperativa dei produttori [IT-32]; agriturismo, B&B e cena in campagna [IT-33].

**L'impresa** [IT-34-41]
⏳ La scelta della forma giuridica [IT-34]; la pratica di apertura con partita IVA, Comunicazione Unica e SCIA [IT-35]; il regime forfettario o ordinario con le scadenze [IT-36]; il commercialista, le fatture e la contabilità [IT-37]; l'ufficio in affitto con gli arredi e la targa [IT-38]; più dipendenti con contratti, turni e ferie [IT-39]; la banca, il fido e il prestito d'impresa [IT-40]; fallire e ripartire [IT-41].

**I settori del territorio** [IT-42-47]
⏳ Il sale come azienda [IT-42]; l'azienda agricola completa con olio, vino e conserve [IT-43]; la pesca e il laboratorio del pesce [IT-44]; il laboratorio del corallo, con l'avvertenza sulle regole [IT-45]; il marmo di Custonaci [IT-46]; il cantiere e il noleggio di barche [IT-47].

**Legge, antimafia e città** [IT-48-55]
⏳ Il racket sulle campagne e la via legale [IT-48]; l'usura e il Fondo di solidarietà [IT-49]; la white list e le gare del Comune [IT-50]; il lavoro dei giocatori nella cooperativa «Terra Ritrovata» [IT-51]; le società tra giocatori [IT-52]; il mercato locale che reagisce ai prezzi del giocatore [IT-53]; il Consorzio agrario e le fiere [IT-54]; le colture e i prezzi di ogni comune della provincia [IT-55].

**Regole**: ogni valore economico e fiscale è in un file di dati con il campo `verificato`; nessun marchio, nessuna persona o azienda reale; il caporalato non è un mestiere; le conserve sono un rito, senza istruzioni; le organizzazioni restano fittizie e mai in un comune vero.

## Fase 26 — I Vigili del fuoco di Trapani e il soccorso tecnico urgente ⏳ (richiesta del 20 dicembre 2026; da [studi/VIGILI_DEL_FUOCO.md](studi/VIGILI_DEL_FUOCO.md) [VF])
La caserma di contrada Milo con tutti i suoi mezzi, i distaccamenti, la sala operativa, gli incendi veri sopra una città che non brucia mai, il soccorso a persone e animali, le indagini, la carriera, la festa di Santa Barbara. Le persone sono inventate, le istituzioni hanno il nome vero, i mezzi non hanno marche.

**Caserma, chiamata, uscite**
⏳ Sede centrale di contrada Milo completa (rimessa, aula magna, dormitorio, palestra, cucina, officina, monumento ai caduti) e una caserma per ogni sede della provincia [VF-1, VF-32].
⏳ Il 112 con scheda e mappa, la sala operativa, il piano di partenza, le uscite sulle strade vere con la precedenza ai mezzi di soccorso e le radio [VF-2, VF-3, VF-4, VF-21].
⏳ La flotta completa con modelli generici: autopompa serbatoio, autobotte, autoscala, autogru, mezzo soccorso, fuoristrada antincendio boschivo, nautici, cinofili, aerei ed elicotteri [VF-5, VF-14].

**Fuoco e acqua**
⏳ Livello del fuoco con celle, luoghi protetti, vento e siccità, bollettino del rischio, mai blocchi distrutti [VF-6, VF-7].
⏳ Acqua (idranti, cisterne, autobotti, mare), manichette, lance, schiuma, estintori, controlli alle botteghe [VF-8, VF-9, VF-10].
⏳ Incendi di sterpaglie, incendio di appartamento con autorespiratore e termocamera, incendio boschivo di Erice, Cofano e Zingaro con Corpo forestale, volontari e mezzi aerei, evacuazioni, il giorno dopo con i vincoli di legge [VF-11, VF-12, VF-13, VF-15, VF-16, VF-20, VF-22].
⏳ Le cause come reperti e l'indagine, senza istruzioni [VF-17].

**Soccorso**
⏳ Gattini, cani, cavalli, serpenti e uccelli, il veterinario e le adozioni [VF-18, VF-19].
⏳ Incidenti stradali con le lamiere, gas, auto in fiamme, persone bloccate, alberi caduti e allagamenti, dissesti, persone scomparse, mare e porto, aeroporto di Birgi, Pantelleria [VF-23, VF-24, VF-25, VF-26, VF-27, VF-28, VF-29, VF-30, VF-31].

**Territorio, prevenzione e persone**
⏳ Tempi di arrivo nei comuni, richiesta di una caserma, ordinanze di pulizia dei terreni, divieto di fuochi, ufficio di prevenzione, vigilanza agli eventi [VF-32, VF-33, VF-34, VF-35, VF-36, VF-37].
⏳ Carriera, vita in caserma, sala operativa giocabile, manutenzione, esercitazioni [VF-38, VF-39, VF-40, VF-41, VF-42].
⏳ Santa Barbara, porte aperte, ringraziamenti, rapporti, danni e assicurazioni, droni, ruoli per più giocatori, accessibilità [VF-43, VF-44, VF-45, VF-46, VF-47, VF-48, VF-49, VF-50].

## Fase 27 — Ospedali, 118 ed elisoccorso ⏳ (richiesta del 20 dicembre 2026; da [studi/OSPEDALI_118_ELISOCCORSO.md](studi/OSPEDALI_118_ELISOCCORSO.md) [OS])

La sanità trapanese come la vive chi ci abita: il 118, il pronto soccorso del Sant'Antonio Abate a Casa Santa e il «Paolo Borsellino» di Marsala, le ambulanze con la sirena sulle strade vere, l'elisoccorso e le isole. Medicina solo al livello di quello che vede il pubblico: niente protocolli, farmaci o dosi; chirurgia ed esami sono momenti sobri e mai cruenti; persone tutte inventate, istituzioni con il loro nome vero, niente marchi, soccorso che arriva sempre.

**Salute e chiamata** [OS-1…OS-3]
⏳ La salute del giocatore: poche condizioni generiche (ferito, malessere, intossicazione da cibo, colpo di calore, malore da sostanze) con la gravità da 1 a 5 come i codici del pronto soccorso e i sintomi che il gioco mostra senza terapie [OS-1]. Il 118 dal telefono accanto al 112, con la posizione e la richiesta in due tocchi e una regola contro gli scherzi [OS-2]. La centrale operativa Palermo-Trapani che sceglie codice e mezzo (base, medicalizzato, auto medica, elicottero), con il tempo d'arrivo dichiarato e le postazioni declassate quando manca il medico [OS-3].

**Ambulanze e strada** [OS-4, OS-5, OS-18, OS-19]
⏳ Postazioni e ambulanze che partono davvero lungo il percorso stradale reale, con sirena e lampeggianti [OS-4]; l'equipaggio che valuta, carica e trasporta, con la scena in prima persona [OS-5]; le ambulanze che lavorano anche senza giocatori vicini [OS-18]; il traffico che si apre e i giocatori avvisati se bloccano il passaggio [OS-19].

**Il pronto soccorso e le cure** [OS-6…OS-12]
⏳ La destinazione giusta per ogni condizione, con i ripieghi quando un reparto è fuori servizio [OS-6]; il pronto soccorso con triage a numeri, sala d'attesa e ticket del codice bianco [OS-7]; la sala d'attesa viva e gli otto posti di osservazione breve [OS-8]; visita ed esami (radiografia, prelievo, ecografia, TAC) come momenti rispettosi [OS-9]; l'app Salute con i referti in parole semplici [OS-10]; dimissione, ricetta generica e farmacia di turno [OS-11]; il ricovero in reparto con gli orari di visita [OS-12].

**Gli edifici** [OS-13…OS-16]
⏳ La vita dell'ospedale: parcheggio, bar, cappella, volontari [OS-13]; il Sant'Antonio Abate fuori e dentro, con il pronto soccorso nell'ex chiesa e il cantiere dell'ampliamento [OS-14]; il «Paolo Borsellino» di Marsala con il nome trattato come la Memoria richiede, cartello e scheda con le fonti [OS-15]; i presìdi di Mazara, Castelvetrano, Alcamo, Salemi e Pantelleria [OS-16].

**La città che produce pazienti** [OS-17, OS-29…OS-33]
⏳ I casi di ogni giorno generati dalla vita della città: cadute, scooter, caldo, nascite, malori [OS-17]; l'intossicazione da cibo e la qualità del cibo, con i controlli dell'ASP [OS-29]; caldo, meduse e ricci in spiaggia con i bagnini [OS-30]; gli incidenti stradali [OS-31]; Capodanno e i feriti lievi, in collegamento con lo studio dei fuochi [OS-32]; il malore da sostanze senza istruzioni, con il servizio per le dipendenze [OS-33].

**Reparti e reti** [OS-20…OS-24]
⏳ La chirurgia come momento rispettoso, dal punto di vista del paziente [OS-20]; nascere a Trapani [OS-21]; la rete dell'infarto con l'elettrocardiogramma a bordo e la UTIC [OS-22]; l'ictus e la stroke unit [OS-23]; il trauma grave e il trasferimento all'hub di Palermo [OS-24].

**Elisoccorso, isole e mare** [OS-25…OS-27]
⏳ L'elisoccorso con base, decollo, volo e atterraggio all'elisuperficie, come passeggero [OS-25]; le isole: Egadi, Pantelleria e l'ambulanza marina dell'ASP [OS-26]; il volo di notte, il vento e il ripiego con l'aereo militare [OS-27].

**Il giocatore paziente** [OS-28]
⏳ Dal malore al risveglio: chi lo vede chiama il 118, il soccorso arriva sempre, nessun permadeath e nessuna perdita di progresso [OS-28].

**Servizi e rete di cura** [OS-34…OS-38]
⏳ Medico di famiglia, guardia medica e ambulatorio [OS-34]; CUP, prenotazioni, liste d'attesa e ticket [OS-35]; laboratorio, prelievi e donazione del sangue [OS-36]; dialisi, oncologia e day hospital con il rispetto del caso [OS-37]; volontari del soccorso e trasporto sociale [OS-38].

**Carriere** [OS-39…OS-42]
⏳ Infermiere, OSS e portantino [OS-39]; medico di guardia e medico del 118 con decisioni solo narrative [OS-40]; autista-soccorritore [OS-41]; l'equipaggio dell'elicottero e il pilotaggio semplificato [OS-42].

**Voce della città** [OS-43…OS-48]
⏳ Il personale che manca e la voce dei lavoratori, raccontati con le fonti [OS-43]; la sanità nelle elezioni [OS-44]; il lutto e la camera ardente senza mai vedere il corpo [OS-45]; il referto, la polizia e le indagini [OS-46]; le maxi-emergenze [OS-47]; la sanità alle feste [OS-48].

**Tutele e strumenti** [OS-49, OS-50]
⏳ Accessibilità e avvisi sulle scene sensibili [OS-49]; l'anteprima della sanità senza il gioco (mappe, simulatore del pronto soccorso, rotte dell'elicottero) [OS-50].

## Fase 28 — Forze armate, servizio militare e servizio civile ⏳ (richiesta del 20 dicembre 2026; da [studi/FORZE_ARMATE_SERVIZIO.md](studi/FORZE_ARMATE_SERVIZIO.md) [FA])

**Fondamenta e zone militari**
⏳ Interruttori e modalità scuola: sezione `forze` nella configurazione con un interruttore per ogni sistema (zone, suoni da fuori, cerimonie, carriera, servizio civile, emergenze, mezzi, poligono, voli) e comandi per gli amministratori; con la modalità scuola mezzi, poligono e voli sono spenti [FA-1].
⏳ Zone militari come aree riservate sulla mappa: i contorni pubblici di OpenStreetMap diventano recinti generici con cartelli e cancello, interno identico e inventato per tutte le zone, nessuna pianta e nessuna sentinella in posizioni reali; la sentinella al cancello avvisa, richiama e accompagna fuori senza forza [FA-2, FA-5].
⏳ Vita della caserma sentita da fuori: gli squilli di tromba a orari di gioco (sveglia, alzabandiera, adunata, ammainabandiera, silenzio), il rumore di voci, passo e motori attutito dal maestrale, i bar e le camere in affitto intorno, i militari inventati tra i residenti e la libera uscita serale [FA-3, FA-4, FA-6, FA-7, FA-8, FA-9].

**Ricorrenze, cerimonie e fanfara**
⏳ Calendario delle ricorrenze e cerimonie sobrie: 4 novembre e 2 giugno in piazza con scuole e onorificenze, giorno delle caserme aperte nel piazzale pubblico, giuramento di fine corso con le famiglie, ricordo dei caduti e dei reduci, la «naia» raccontata dai cittadini che hanno fatto la leva sospesa dal 2005 [FA-10, FA-11, FA-12, FA-14, FA-15, FA-16, FA-17].
⏳ La fanfara dei bersaglieri in corsa con il cappello piumato, tre brani originali, per il 18 giugno e le cerimonie, con le strade chiuse come per le processioni [FA-13].

**Il giocatore e il servizio volontario**
⏳ Carriera militare volontaria: bando nell'app Concorsi con blocchi di domanda, prove a punteggio (corsa, flessioni, colloquio), corso di formazione di base di dodici settimane, gradi con distintivi, turni di servizio, trasferimenti e licenze; tutte le cifre sono di gioco e le età e le durate reali sono da verificare sul bando [FA-18, FA-19, FA-20, FA-21, FA-22, FA-24, FA-26].
⏳ Poligono di addestramento inventato: ore fissate, bandiera rossa, strada chiusa, tiro con un fucile da addestramento generico a sagome di carta, mai fuori dall'area e mai contro persone o edifici [FA-23].
⏳ Partenze e ritorni dei contingenti, solo come momento civile delle famiglie, senza combattimento [FA-25].

**Servizio civile e protezione civile**
⏳ Servizio civile universale: bando in primavera con proroga, domanda e graduatoria, progetti in otto enti di fantasia (Comune, casa di riposo, biblioteca, ambiente, museo, scuola, protezione civile), giornata tipo di venticinque ore, assegno di 519,47 € (da verificare l'importo del prossimo bando), formazione generale e specifica [FA-27, FA-28, FA-29].
⏳ Volontariato di protezione civile e antincendio: associazioni di fantasia, esercitazione di fine maggio a Valderice ed Erice, pick-up generico, colonna mobile e centro di accoglienza a Calatafimi-Segesta [FA-30, FA-31].

**Le forze armate aiutano la città**
⏳ Pattugliamenti «Strade sicure» a Trapani, Erice, Marsala e Petrosino, in coppie con la Polizia, anche la sera e la notte in centro e alla stazione, sempre in appoggio e mai per giudicare (da verificare lo stato attuale) [FA-32].
⏳ Emergenze: alluvione con allerte gialle, arancioni e rosse, sacchi di sabbia e pompe, ricordo del 1976; incendi d'estate con elicottero militare dalla base di Birgi nei casi gravi; esercitazione con le scuole [FA-33, FA-34, FA-36].
⏳ Ordigno bellico ritrovato in un cantiere come evento civico: zona sgomberata, strade chiuse, autobus deviati, la città aspetta in un bar o in una sala parrocchiale e riapre nel pomeriggio, senza nessun dettaglio tecnico [FA-35].

**Aeronautica e Marina**
⏳ Voli militari da Birgi a orari fissi, con due caccia **inventati** sul golfo e il rombo che si sente in città, più fitti durante l'esercitazione internazionale annuale; giornata dell'aria con una pattuglia acrobatica inventata; navi della Marina in porto con visita a bordo e la Guardia Costiera al lavoro [FA-37, FA-38, FA-39, FA-40].

**Mezzi militari di gioco (solo dentro una carriera, un'esercitazione o una zona riservata)**
⏳ Parco mezzi e blindato a ruote generico con motore sintetizzato, convoglio settimanale in strada con vigili che fermano il traffico, mezzo cingolato con torretta su area di manovra senza rovinare il terreno [FA-41, FA-42, FA-43, FA-44].
⏳ Caccia di addestramento in spazio aereo riservato sul mare con carriera di volo e di bordo, antiaerea generica su bersagli radiocomandati, tiro dei mezzi ai soli bersagli del poligono, e una grande esercitazione interforze autunnale di tre giorni con ordinanze, strade chiuse, proteste dei contadini e risarcimenti [FA-45, FA-46, FA-47, FA-48, FA-49, FA-50].

## Fase 29 — Armi civili, licenze e caccia regolata ⏳ (richiesta del 20 dicembre 2026; da [studi/ARMI_E_LICENZE.md](studi/ARMI_E_LICENZE.md) [AR])
Un modulo con interruttori (`armi.*`, spento nella build pubblica e nella modalità scuola) per la parte civile e regolata delle armi: licenze, poligono, caccia, vigilanza e conseguenze. Gli oggetti sono inventati, senza modelli né dati reali; nessun colpo contro le persone; le organizzazioni non hanno armi; nessun esplosivo (i simulacri inerti dell'addestramento militare a parte).

**Base e documenti**
⏳ Interruttori, catalogo e documenti: la sezione `armi` della configurazione con `dannoAPersone=false` come default [AR-1, AR-3]; il catalogo delle armi in dati e le munizioni come conteggi [AR-2, AR-7]; i documenti nel telefono (porto di fucile per caccia e per uso sportivo, certificato di idoneità, tesserino) con scadenza di cinque cicli [AR-4]; la tabella di chi può portare cosa [AR-5]; i suoni sintetizzati [AR-6].

**Il percorso verso la licenza**
⏳ L'esame di abilitazione venatoria, la visita medica, la pratica in Questura con gli accertamenti dei Carabinieri [AR-8, AR-9, AR-10]; la catena dell'uso sportivo con la sezione del Tiro a Segno, il corso di sicurezza e il certificato [AR-11, AR-16].

**I luoghi**
⏳ L'armeria con licenza, il registro e gli orari [AR-12]; la sezione del Tiro a Segno e il poligono con il direttore di tiro [AR-13]; le gare di tiro a segno e il campo di tiro a volo [AR-14, AR-15].

**Casa, trasporto, famiglia**
⏳ La denuncia di detenzione entro tre giorni, la custodia in casa, il trasporto con il posto di blocco [AR-17, AR-18, AR-19]; il fucile del nonno e il prestito tra amici [AR-20, AR-21].

**La caccia**
⏳ Il calendario venatorio in dati, la fauna cacciabile e quella tutelata, gli ATC e le zone vietate, il mattino della caccia, la cacciagione in cucina e la battuta a squadre [AR-22, AR-23, AR-24, AR-25, AR-26, AR-27]; la sospensione del calendario [AR-43].

**Bracconaggio, vigilanza e giustizia**
⏳ I reati del modulo con le gravità, la guardia forestale, il caso del bracconaggio, la perquisizione e il sequestro, la revoca della licenza [AR-28, AR-29, AR-30, AR-31, AR-32].

**I cittadini**
⏳ Paura, fuga e saracinesche; mai i colpi di Capodanno; la memoria e i giorni di sospensione [AR-33, AR-34, AR-35].

**Protezioni e forze armate**
⏳ Protezioni come oggetti semplici, il fodero degli agenti, i simulacri e l'esercitazione a fuoco simulato dell'addestramento militare [AR-36, AR-37, AR-38, AR-39].

**Società e mestieri**
⏳ L'armiere e la guardia giurata, le associazioni dei cacciatori e quelle ambientaliste, la stagione in tutta la provincia, l'elicottero della Forestale, la storia del tiro a segno nel bene confiscato [AR-40, AR-41, AR-42, AR-44, AR-45, AR-46].

## Fase 30 — Droghe e dipendenze ⏳ (richiesta del 20 dicembre 2026; da [studi/DROGHE_DIPENDENZE.md](studi/DROGHE_DIPENDENZE.md) [DD])

**Interruttori, stato e regole** [DD-1-12]
⏳ Livelli di contenuto e modulo separato «Ombre»: Spento, Racconto (predefinito), Film, Pieno; conferma e avviso di tema; modalità scuola sempre spenta [DD-1]. Catalogo di sostanze inventate in tre famiglie di gioco, solo dati ammessi: nessuna dose, via o composizione [DD-2]. Stato di dipendenza con tolleranza, bisogno, astinenza e giorni puliti, sempre con una via d'uscita [DD-3]. Effetti di gioco e crollo, mai un bonus stabile, ridotti dall'opzione di accessibilità [DD-4]. Nessun mercato: le sostanze si incontrano (offerte, ritrovate, sequestrate), mai comprate né vendute [DD-5]. Scene d'uso con stacco in stile cinematografico, mai il gesto dettagliato [DD-6]. L'offerta tra pari con la possibilità di dire di no, che dà fiducia [DD-7]. Il costo in denaro e debiti, mai un profitto [DD-8]. Il lavoro perso con tre avvisi [DD-9]. La famiglia e gli amici che reagiscono, fino alla scena di intervento [DD-10]. Voci del quartiere con la loro credibilità [DD-11]. Overdose, 118 e fiala di soccorso generica, in appoggio allo studio Ospedali [DD-12].

**Dopo l'uso: pronto soccorso, polizia, Prefettura** [DD-13-20]
⏳ Notte in osservazione e dimissione con l'indirizzo del SerD [DD-13]. Controlli con unità cinofila a posti di blocco, porto e Birgi [DD-14]. Procedimento amministrativo della Prefettura con colloquio e programma [DD-15]. Guida sotto effetto con verbale e sequestro del mezzo [DD-16]. Detenzione e cessione come reati che non convengono mai [DD-17]. Il percorso al SerD nelle cinque sedi dell'ASP [DD-18]. L'app «Aiuto» con servizi verificati [DD-19]. La telefonata di ascolto [DD-20].

**Recupero: comunità, gruppi, lavoro** [DD-21-26]
⏳ La comunità terapeutica inventata [DD-21]. La ricaduta con il progresso che resta [DD-22]. Il gruppo di mutuo aiuto [DD-23]. Il reinserimento al lavoro con la borsa lavoro [DD-24]. Lo sportello per i familiari [DD-25]. Il centro di ascolto della Caritas [DD-26].

**Prevenzione e ruoli** [DD-27-33]
⏳ Incontri nelle scuole [DD-27]. Il camper della prevenzione [DD-28]. La campagna su manifesti, Tele Drepano e radio [DD-29]. La Giornata contro la droga [DD-30]. L'operatore di strada [DD-31]. Il ruolo di operatore del SerD [DD-32]. Il soccorritore del 118 e il corso di primo soccorso [DD-33].

**La città e lo Stato** [DD-34-42]
⏳ Cittadini con una storia di dipendenza, senza stigma sui quartieri [DD-34]. Stigma e compassione nei dialoghi [DD-35]. Lutti con rispetto [DD-36]. Notizie e radio [DD-37]. La parrocchia come ponte [DD-38]. L'inchiesta sul traffico delle organizzazioni fittizie, un tema della polizia e non un lavoro del giocatore [DD-39]. Controlli al porto e all'aeroporto [DD-40]. Le organizzazioni: nessuna missione con le sostanze [DD-41]. I minori tenuti lontani [DD-42].

**Dipendenze senza sostanza, qualità e pubblicazione** [DD-43-48]
⏳ L'app «Tempo» per l'uso del telefono [DD-43]. L'azzardo solo come storia e cura [DD-44]. Alcol e fumo legale (solo se il proprietario lo vuole) [DD-45]. Simulatore di equilibrio: nessuna strategia con uso è mai la migliore [DD-46]. `ContenutiTest` ampliato per il nuovo catalogo [DD-47]. Modulo separato e parere preventivo alle piattaforme [DD-48].

## Fase 31 — La notte di San Silvestro ⏳ (richiesta del 20 dicembre 2026; da [studi/CAPODANNO_BOTTI.md](studi/CAPODANNO_BOTTI.md) [CB])

**Catalogo, regole e negozi**

⏳ Il catalogo dei prodotti pirotecnici con nomi inventati: una trentina di articoli (petardi per classe sonora, stelline, fontane, bengala, candele, batterie, razzetti, girandole, fumogeni, lancia-coriandoli), con categoria, età, distanza, miccia e comportamento; nessuna F4, nessun marchio vero, nomi bloccati nei test [CB-1]. L'etichetta con distanza, età, avvertenze e fabbricante inventato [CB-2].

⏳ I controlli di vendita: età, categoria e documento al banco; le licenze e le scorte dei negozi autorizzati; lo scaffale piccolo ai supermercati; la stagione di vendita dal 26 al 31 dicembre [CB-3, CB-6].

⏳ L'ordinanza del sindaco: periodo dal 31 dicembre al 6 gennaio, prodotti ammessi e vietati, sanzioni e sequestro, configurabile; il calendario del 31 dicembre nel ciclo o con la data vera [CB-4, CB-5].

**Suoni, luci e opzioni**

⏳ Le accensioni in mano al giocatore: stelline, fontane e bengala; i botti a terra con miccia e distanza; nessun danno e nessun blocco modificato [CB-7, CB-8, CB-11]. La sintesi dei suoni da zero, con eco nei vicoli e ritardo con la distanza [CB-9]; fumo e luce che seguono il vento [CB-10].

⏳ Le impostazioni: volume massimo, particelle, lampi (al più tre al secondo), «solo luci», «Notte tranquilla»; le didascalie dei suoni; il legame con `accessibility.reduceEffects` [CB-12, CB-13].

**La città nel giorno e nella notte**

⏳ La giornata dei preparativi (code, spesa, chiusure anticipate), il cenone nelle case, il discorso in tv, il Te Deum e le messe del primo dell'anno [CB-14, CB-15, CB-16, CB-23].

⏳ La piazza: concerto, conto alla rovescia, spettacolo professionale dal mare; la curva dei botti di mezzanotte; i cittadini sui balconi e in strada, i bambini con le stelline, gli anziani che si lamentano; il brindisi, gli auguri sul telefono e i locali aperti [CB-17, CB-18, CB-19, CB-20, CB-21, CB-24, CB-25, CB-26].

⏳ Gli animali: cani che si nascondono, uccelli che si alzano, il cane scappato da ritrovare [CB-22, CB-33].

**Controlli, notizie e collegamenti**

⏳ Le pattuglie e le multe; il venditore abusivo e i sequestri come fenomeno, senza clan; la Gazzetta del primo gennaio con il bilancio della notte [CB-27, CB-28, CB-29].

⏳ Gli agganci con ospedale e vigili del fuoco: le ustioni lievi che portano al pronto soccorso, l'ambulanza di guardia, le sterpaglie [CB-30, CB-31, CB-32].

**La mattina dopo**

⏳ I resti per strada, la scopa dei netturbini, i volontari, la città che dorme, i conti di fine anno, l'Epifania e la fine dell'ordinanza [CB-34, CB-35, CB-36, CB-37, CB-38, CB-39].

**Più ambizioso**

⏳ Il cordone di sicurezza dello spettacolo, la grammatica dei fuochi professionali, i fuochi nei comuni della provincia, la nottata sicura con l'etilometro, la «Notte tranquilla» di quartiere [CB-40, CB-41, CB-42, CB-43, CB-44].

## Fase 32 — La vita di tutti i giorni ⏳ (richiesta del 20 dicembre 2026; da [studi/ALTRE_DINAMICHE.md](studi/ALTRE_DINAMICHE.md) [AD])

**Emergenze e servizi**
⏳ L'avviso a colori della Protezione civile con scuole, mercato e aliscafi che reagiscono, pioggia forte con strade basse allagate, blackout, turni dell'acqua con le autobotti, ondate di calore con il controllo degli anziani, esercitazione di protezione civile [AD-1, 2, 3, 4, 5, 65, 80].

**Sportelli e burocrazia**
⏳ Il sistema del numerino, la carta d'identità elettronica, residenza e certificati, la tabaccheria dei servizi, l'identità digitale con il nipote tuttofare, il CAF, la pensione alla Posta, il concorso pubblico [AD-7, 8, 9, 10, 11, 12, 13, 64].

**Mobilità**
⏳ Esame di teoria e guide, revisione, assicurazione e bollo, distributore con prezzo che cambia, strisce blu, bici e monopattino, meccanico di quartiere [AD-14, 15, 16, 17, 18, 19, 20].

**Mare e ambiente**
⏳ Le bandiere del mare, il conteggio dei fenicotteri, pulizia delle spiagge, stagionalità della città, tartarughe, mareggiata d'inverno, regate e pesca dal molo [AD-21, 22, 23, 24, 40, 39, 73, 74].

**Casa e famiglia**
⏳ Condominio, compleanni e onomastici, fiocco, corteo nuziale, comunione e cresima, cimitero, conto in salumeria, assistente familiare, centro anziani [AD-28, 48, 49, 50, 51, 52, 82, 6, 44].

**Studio, svago, sport**
⏳ Polo universitario e proclamazione, maturità, biblioteca, cinema e teatro, banda e filodrammatica, calcetto, campionato di calcio e basket, corsa podistica, carte, bocce, vasca della domenica, giochi di strada, centro estivo, Pasquetta e Ferragosto, gare di presepi, luminarie, raduno d'auto [AD-29 … 47, 54, 75, 76, 77].

**Animali**
⏳ Veterinario, gattare, canile, gabbiani [AD-55, 56, 57, 58].

**Lavoro e comunità**
⏳ Centro per l'impiego, lavoro stagionale in regola, sindacato, ambulanti, barbiere, rete che non va, inaugurazioni, corso di italiano [AD-61, 62, 63, 68, 69, 70, 71, 72].

**Notizie e satira**
⏳ Recensioni online, chat di quartiere, edicola, cronista della TV, lunario, cartoline, granita [AD-26, 27, 66, 67, 83, 84, 85].

## Fase 33 — Qualità finale e collaudo 🟡 (era la fase 18: il controllo qualità con l'autotest si fa alla fine di tutto, dopo la fase 32)
✅ test unitari e d'integrazione, report.
✅ Migrazioni tra versioni (v0.11.0: `MigrazioniTest` controlla che i campi obbligatori dei dati salvati dei giocatori e del mondo siano solo quelli delle prime versioni, così i salvataggi vecchi si caricano). ✅ Accessibilità (fase 16: effetti ridotti, inglese o italiano accanto al siciliano). 🟡 Packaging per Modrinth/CurseForge: testi, categorie, file e controlli pronti in [PUBBLICAZIONE.md](PUBBLICAZIONE.md); il caricamento lo fa il proprietario con i suoi account. 🟡 Revisione del siciliano con parlanti trapanesi: il foglio da compilare c'è (fase 17). ⏳ Server dedicato e multiplayer reale, test di carico: servono l'EULA di Minecraft accettata dal proprietario.
⏳ Collaudo finale, quando tutte le altre fasi sono fatte: l'autotest nel gioco su ogni fase, la batteria completa dei test, le anteprime confrontate con le foto, il server dedicato con la prova di carico (serve l'EULA di Minecraft, che accetta il proprietario) e i report di rilascio.
