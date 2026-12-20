# Terra, orto, vendita dei propri prodotti, impresa e ufficio

**Studio per il design** · compilato il 20 dicembre 2026 · area: Trapani e provincia · argomento: comprare un pezzo di terra, coltivare un orto e un frutteto veri, trasformare e vendere quello che si raccoglie, aprire una propria impresa con un ufficio e dei dipendenti, i settori tipici del territorio, la via legale contro racket e usura, la cooperativa sulle terre confiscate.

Sigla delle citazioni di questo studio: **[IT]**. I numeri tra parentesi quadre nella sezione 3 rimandano alle fonti della sezione 8. Quello che non si è potuto verificare è segnato «da verificare».

---

## 1. Scopo e confini

**Scopo.** Dare al giocatore una vita di campagna e d'impresa che somigli a quella vera: sporcarsi le mani nell'orto, aspettare che il pomodoro maturi, fare la salsa con la famiglia, portare le olive al frantoio, vendere al mercato e ai ristoranti, e poi, volendo, mettere su una ditta con un ufficio, un commercialista, dei dipendenti e delle tasse. Tutto deve intrecciarsi con i cittadini simulati (clienti, dipendenti, vicini, fornitori) e con l'economia già nel gioco.

**Confini.**
- Le regole reali (prelazione, vendita diretta, regime forfettario, SCIA, fondo antiusura) si usano **come ispirazione di gioco**, semplificate; lo studio non è una guida legale e il gioco non dà istruzioni per eludere nulla. Dove un dato di legge è dubbio è segnato «da verificare» e prima dell'implementazione va riletto su Normattiva e sui siti degli enti.
- I **prezzi** sono una scala di gioco. I valori fondiari veri per ettaro nella provincia di Trapani non si sono trovati in una fonte pubblica leggibile (vedi fatti 8 e 9): le cifre del gioco partono da un ordine di grandezza dichiarato e vanno rese configurabili.
- **Regole dei contenuti** (CONTROLLO_CONTENUTI.md): le organizzazioni criminali sono inventate e satiriche; nessun nome reale di boss o clan; nessun accostamento tra un paese vero e un gruppo criminale; nessun marchio (prodotti, ditte, negozi e banche inventati; le denominazioni protette come «Marsala», «Valli Trapanesi», «sale di Trapani» sono nomi di prodotto tutelati, non marchi commerciali, e si usano solo come tali); nessuna impresa reale in contesti criminali; nessun agricoltore, sindaco, commerciante reale con il nome; nessuna violenza esaltata; rispetto per la religione e per le vittime.
- Niente istruzioni dannose: la **conserva in casa** si racconta come rito di famiglia e come minigioco di tempi, non come procedura di sicurezza alimentare reale; nessuna ricetta di pesticidi o prodotti chimici, nessun consiglio per aggirare controlli.
- Fuori tema: armi, droghe, fuochi d'artificio, caserme, ospedali (altri studi).

---

## 2. Cosa c'è già nella mod

Dalla ROADMAP.md, ECONOMY.md, CIVIC.md, USI.md (v0.11.0):

- **Economia**: portafoglio e conto, registro dei movimenti, `EconomyService` unico punto che muove il denaro; negozi con scorte e incassi per attività OSM, banchi del mercato con scorte proprie, prezzi in centesimi con moltiplicatore; scambio sicuro tra giocatori (`/trapani vendi`); stipendi per ruolo.
- **Case e attività**: affitto, acquisto e mutuo su lotti reali; acquisto di una **attività commerciale** (da € 9.000 a € 25.000) con incasso giornaliero e 30% di quanto spendono i giocatori; **un dipendente NPC** per bottega (€ 25 al giorno, un quarto in più di incasso, se non lo paghi se ne va); chiavi e campanello; sfratto; Fondo antiusura da € 600 senza interessi.
- **Mestieri** (v0.11.0): apprendistato a bottega, catalogo dei mestieri in dati, gesti sugli arredi; filiera del pane (impasto di notte, ceste alle 7, muddica); catalogo della cucina trapanese e ricette con lista della spesa; salinaro d'estate e anno del sale in cinque stagioni; corallaro; pescherecci e fermo per il gasolio.
- **Territorio**: grande uliveto a est della città affidato alla cooperativa immaginaria **«Terra Ritrovata»** con il campo di volontariato (giorni 12-13 il grano, 23-24 le olive; premio solo relazionale, mai denaro); negozio della cooperativa con i prodotti delle terre confiscate; **Calcestruzzi Falce Nuova** che diventa cooperativa dopo cinque ordini; trecce di aglio rosso di Nubia e meloni appesi come oggetti stagionali; mercato settimanale con bancarelle.
- **Antimafia**: comitati del commercio libero, associazione antiracket «Spalla a Spalla», **white list** (+10% degli incassi giornalieri se fuori dalle organizzazioni e senza condanne), interdittiva, relazione della DIA ogni 14 giorni, segui il denaro, beni confiscati con bando e riuso.
- **Tempo**: ciclo di 28 giorni di gioco come anno compresso (estate giorni 12-19, Morti 21-23, inverno 24-3, olive 23-24).
- **Pianificato e non fatto**: gestione attiva delle attività (prezzi, personale, scorte), appalti per imprenditori, NPC imprenditori, le «terre» della cooperativa e il lavoro dei giocatori, Pantelleria e Marsala come seconda città, aglio di Nubia da raccogliere la sera, marmo di Custonaci con l'export, tonnara di Bonagia, raccolta delle fasi 12-13.

**Questo studio non ripropone** ciò che è fatto: aggiunge la terra come proprietà, l'orto e il frutteto coltivabili, la trasformazione e la vendita, l'impresa in forme giuridiche diverse con ufficio e adempimenti, i settori del territorio come imprese giocabili, e il filo che li lega all'economia dei cittadini.

---

## 3. La realtà: i fatti

**Terra, acqua, siccità**
1. La Regione Siciliana ha semplificato nel periodo della crisi idrica le procedure per il prelievo di acqua non potabile, con un tetto di un litro al secondo per pozzo e salvaguardia del deflusso minimo dei corsi d'acqua [1].
2. La Regione ha previsto nuovi pozzi irrigui in circa cento siti, vicino a condotte e linee elettriche, per risparmiare gli invasi per l'acqua potabile [2].
3. I verbali regionali dell'aprile 2024 riportano ritardi di mesi per riattivare l'energia elettrica di vecchi pozzi recuperati [3].
4. A dicembre 2025 l'Osservatorio regionale segnalava uno stato di stress idrico alto per la Sicilia dal febbraio 2024 e la siccità sulle falde sotterranee per il terzo anno consecutivo [4].
5. Prelazione agraria: il coltivatore diretto affittuario o proprietario confinante ha diritto di prelazione sul fondo messo in vendita (l. 590/1965 art. 8, estesa dalla l. 817/1971); il termine è di 30 giorni a pena di decadenza; la prelazione del confinante esiste solo se sul fondo non c'è un coltivatore diretto insediato; la qualifica va provata in concreto (coltivazione abituale, almeno un terzo della forza lavoro di famiglia) [5][6][7]. Da quando decorrono i 30 giorni: da verificare.
6. Un acquisto fatto in assenza dei requisiti di chi esercita la prelazione può essere nullo o riscattato secondo la giurisprudenza citata [7]. Dettagli: da verificare.
7. Il codice dei contratti agrari e il catasto (particelle, foglio, mappale, redditi dominicale e agrario) sono la base di ogni compravendita di terreno: la descrizione per particelle è reale, i numeri di gioco sono inventati. Fonte specifica: da verificare.

**Prezzi**
8. Prezzi medi dei terreni agricoli in Italia: l'indagine CREA 2024 indica circa 47.100 € per ettaro nel Nord-Est, circa 35.200 nel Nord-Ovest, meno di 16.000 al Centro e al Sud, e meno di 9.000 per le isole [8]. Vigneti di pregio siciliani (Etna, Pantelleria) fino a 100.000-140.000 € per ettaro [8]. Un articolo regionale titola che la terra in Sicilia «vale ancora poco» [9].
9. Per Trapani il valore agricolo medio per tipo di coltura (vigneto, uliveto, seminativo) lo pubblica la Commissione provinciale / l'Agenzia delle Entrate; la tabella aggiornata non si è trovata: **da verificare** [10]. Un'asta giudiziaria cita circa 11.400 € per ettaro di un lotto misto: solo un ordine di grandezza, non un dato di mercato [10].

**Colture e prodotti del territorio**
10. La provincia di Trapani è indicata come la più vitata d'Italia; la DOC Marsala copre l'intero territorio provinciale tranne Pantelleria, Favignana e Alcamo [11][12]. Date di vendemmia: i produttori citano la fine di agosto per il Grillo e dopo il 20 settembre per i vini più tardivi: da verificare per una data unica [11].
11. L'olio Valli Trapanesi DOP si fa con Nocellara del Belice e Cerasuola (la Biancolilla in quota minore, le percentuali variano per fonte); raccolta tra inizio ottobre e inizio novembre, a mano o con agevolatori, con molitura entro 12-24 ore; il disciplinare limita la resa a 8 tonnellate di olive per ettaro e al 22% di olio [13].
12. Lo *strattu* (estratto di pomodoro) è il rito estivo siciliano tra fine luglio e metà agosto: salsa cotta e poi asciugata al sole per almeno tre giorni, rimescolata, protetta dagli insetti; ne servono circa 30 kg di pomodoro per 1 kg; si conserva in vasetto con un velo d'olio; il rito è in calo perché oggi si compra [14][15][16].
13. Il pomodoro «siccagno» (coltivato senza irrigazione) dà estratti pregiati; la varietà tipica trapanese (pizzutello) non è stata verificata come adatta [16]. La nota sul seccagno di Paceco è già in PROVINCIA_AGRO_ERICINO.md.
14. Capperi di Pantelleria IGP: raccolta a mano a scalare dal 1° maggio al 31 ottobre secondo il disciplinare, ogni 8-10 giorni, spesso all'alba; salatura a secco con sale marino per otto-dieci giorni circa; la produzione IGP è calata per mancanza di raccoglitori e per un parassita [17].
15. Aglio rosso di Nubia (presidio Slow Food), sale di Trapani IGP (raccolta luglio-settembre), meloni di Paceco, marmo Perlato di Custonaci con circa 200 cave: già descritti in CULTURA_SICILIANA.md e PROVINCIA_AGRO_ERICINO.md.
16. Cooperative su terre confiscate: dal 1996 la legge consente il riuso sociale con affidamento a cooperative e associazioni; la prima cooperativa di Libera Terra è del 2001 (San Giuseppe Jato); in anni recenti le cooperative gestivano circa 1.400 ettari in quattro regioni; tra le difficoltà ricorrenti, incendi e furti e beni confiscati in cattivo stato [18]. Numeri aggiornati: da verificare.

**Vendere**
17. Vendita diretta: gli imprenditori agricoli iscritti al Registro delle imprese possono vendere al dettaglio i prodotti provenienti in prevalenza dalle proprie aziende, in tutto il territorio nazionale; la vendita si svolge senza cambio di destinazione d'uso; per la vendita itinerante serve una comunicazione al Comune; se i ricavi da prodotti acquistati da terzi superano 160.000 € (imprese individuali) o 4 milioni (società) si applica il commercio ordinario [19][20]. Il limite di 40.000 € citato nelle richieste non si è trovato: da verificare.
18. Per le attività agrituristiche la Sicilia ha una legge propria (l.r. 3/2010); per case vacanza e B&B esistono un codice regionale (CIR) e uno nazionale (CIN) da esporre negli annunci; la normativa regionale è stata modificata nel 2025 e le date di adeguamento vanno verificate [21][22][23].

**Impresa**
19. Regime forfettario: soglia di ricavi 85.000 €, tolleranza fino a 100.000 € nell'anno; imposta sostitutiva del 15% sul reddito calcolato con un coefficiente di redditività per attività, ridotta al 5% per i primi cinque anni di una nuova attività (requisiti: nessuna attività nei tre anni precedenti, e altri). Soglie per i redditi da lavoro dipendente per il 2026: fonti discordi, da verificare [24][25].
20. L'avvio di un'impresa si fa con la **Comunicazione Unica** al Registro delle imprese e la **SCIA** allo sportello SUAP; se contestuali, la SCIA viaggia in allegato alla Comunicazione Unica e l'attività comincia alla data di presentazione; la procedura «impresa in un giorno» è l'unica via telematica [26][27]. Capitale minimo della SRL semplificata, INPS (gestioni artigiani e commercianti, agricola) e INAIL: **da verificare** (i risultati trovati non li coprivano).
21. Il Fondo di solidarietà per le vittime delle richieste estorsive e dell'usura (d.P.R. 455/1999, l. 108/1996 e 44/1999) dà alle vittime di estorsione un contributo non da restituire e alle vittime di usura un mutuo senza interessi di dieci anni per rilanciare l'attività; domande alla Prefettura, decide il Comitato presieduto dal Commissario antiracket [28][29].
22. La white list delle imprese non soggette a infiltrazione mafiosa è tenuta dalle Prefetture ed è già nel gioco (CIVIC.md); le regole sono nella l. 190/2012 (da verificare i dettagli su iscrizione e durata).

*Nota di metodo*: ricerche di dicembre 2026 con strumenti che restituiscono sintesi; tutte le cifre e le date sopra sono da riconfermare sulla fonte primaria prima di scriverle nei dati.

---

## 4. Le dinamiche proposte

Premessa tecnica comune. **Tempo**: il ciclo di 28 giorni è l'anno; crescita e stagioni si misurano in giorni di gioco con tabelle in dati (`data/trapani_mafia/terra/*.json`). **Classi pure da testare con JUnit** (nello stile di `Forno`, `Mortgage`, `SaltYear`): niente `Level` nelle regole, solo stato in, stato out. **Anteprime** senza gioco: lo stesso strumento che disegna le strade (stampa PNG di una pianta del podere, di un ufficio, di un grafico dei conti). **Grafica**: modelli in Blockbench, trame in Python, suoni sintetizzati da zero.

Legenda di ogni voce: **Vede e fa** · **Il paese** · **Regole e dati** · **Prove** · **Grafica e suoni** · **Si appoggia a**.

### Gruppo A — La terra e l'orto (le più realizzabili)

**[IT-1] L'orto di casa: un lotto, quattro aiuole.**
- *Vede e fa*: chi ha una casa con cortile o un lotto affittato trova nell'app Immobiliare l'opzione «Orto»; con la zappa (un attrezzo che compare nei mestieri) prepara aiuole di terra smossa, semina con i sacchetti del consorzio agrario (negozio inventato «Consorzio Terra Nostra»), annaffia e raccoglie.
- *Il paese*: la vicina anziana guarda dalla ringhiera e dà un consiglio una volta a ciclo (basilico vicino al pomodoro, la luna): simpatia +1; la domenica i vicini si scambiano le primizie.
- *Regole e dati*: `GardenPlot` (4-16 celle); ogni cella ha coltura, giorno di semina, acqua (0-100), salute; la crescita si legge da `CropCalendar` (dati: giorni minimi di crescita, finestra di semina e raccolta, acqua al giorno, resa in pezzi).
- *Prove*: `GardenPlotTest` (semina fuori stagione non cresce, senz'acqua per tre giorni la pianta soffre, raccolta una sola volta, salvataggio e caricamento); anteprima PNG dell'orto a tre momenti del ciclo.
- *Grafica e suoni*: modelli a stadi per pomodoro, melanzana, zucchina, basilico, fava, lattuga (4 stadi, trame in Python); zappa, annaffiatoio, cassetta; suono della zappa, dell'acqua, della cassetta posata.
- *Si appoggia a*: `realestate` (lotti), `food` (ingredienti), `world` (blocchi che crescono: il `CityGuard` già protegge raccolti e germogli), `usi`.

**[IT-2] Il calendario dell'orto trapanese.**
- *Vede e fa*: la tabella delle colture per stagione, nell'app Primi passi/Taccuino come «Calendario dell'ortolano»: ogni coltura con la sua finestra; consultabile da un anziano del paese.
- *Il paese*: nei mercati e dai fruttivendoli le primizie del giocatore e le merci di stagione combaciano con il calendario (di inverno le cime di rapa e i carciofi, di estate pomodori e melanzane).
- *Regole e dati*: inverno (giorni 24-3): fave, cavolfiori, finocchi, carciofi, piselli; primavera (giorni 4-10): lattughe, zucchine, aglio da raccogliere a maggio-giugno [fatto 15]; estate (12-19): pomodori, melanzane, peperoni, cetrioli, basilico, meloni; autunno: zucca, cavoli, aglio da seminare tra novembre e gennaio, olive. Elenco colture da verificare con un'agronoma/o locale.
- *Prove*: `CropCalendarTest` (ogni coltura ha almeno una finestra non vuota, nessuna sovrapposizione impossibile, ogni raccolta è in vendita in un negozio).
- *Grafica e suoni*: la pagina del calendario con le icone delle verdure.
- *Si appoggia a*: `core` (ciclo), `phone`, `food`.

**[IT-3] Acqua: annaffiare, il pozzo, la cisterna, l'autobotte.**
- *Vede e fa*: l'acqua è una risorsa vera: dal rubinetto di casa (costa in bolletta), dalla cisterna del cortile (si riempie con la pioggia e con l'autobotte), dal pozzo (serve il permesso).
- *Il paese*: nei giorni di crisi idrica [fatti 1-4] il Comune annuncia turni dell'acqua, le autobotti arrivano nei quartieri, i vicini si dividono un'autobotte.
- *Regole e dati*: `WaterBudget`: consumo per cella e per coltura; fonti con capienza e rifornimento; razionamento a giorni alterni quando l'evento «Siccità» è attivo; il pozzo dà fino a un tetto in litri al giorno (ispirato al tetto reale di 1 litro al secondo [fatto 1]) e si ferma se la falda è bassa.
- *Prove*: `WaterBudgetTest` (la cisterna si svuota e si ricarica, razionamento, tetto del pozzo, falda bassa blocca l'estrazione).
- *Grafica e suoni*: cisterna in cemento, pozzo con carrucola, autobotte, rubinetto, contatore; gocce, il rumore della pompa.
- *Si appoggia a*: `events`, `civic` (bilancio del Comune), `vehicles`, `economy`.

**[IT-4] La siccità come ciclo di vita del territorio.**
- *Vede e fa*: anni di gioco più secchi di altri (un ciclo ogni quattro è «magro»): la campagna ingiallisce, i prezzi dei prodotti salgono, il notiziario parla dei bacini [fatto 4]; il giocatore può investire in irrigazione a goccia e in cisterne.
- *Il paese*: gli agricoltori NPC vendono meno, i mercati hanno meno merce, qualcuno si lamenta in Consiglio; il sindaco e il consigliere agricolo chiedono un incontro.
- *Regole e dati*: `DroughtIndex` (0-3) deciso dal seme del mondo e dal giorno del ciclo; modifica rese, consumo e prezzi; mai randomico senza seme.
- *Prove*: `DroughtIndexTest` (la sequenza è riproducibile, i prezzi seguono l'indice, la goccia dimezza il consumo).
- *Grafica e suoni*: erba secca, colori più caldi sul verde (per il bioma), vento caldo.
- *Si appoggia a*: `events`, `core` (calendario), `economy`.

**[IT-5] Gli attrezzi e il piccolo capanno.**
- *Vede e fa*: zappa, vanga, rastrello, forbici da potatura, annaffiatoio, cesto, carriola, trattorino; un capanno (modello in Blockbench) dove riporli.
- *Il paese*: il ferramenta di quartiere e il consorzio agrario vendono e affilano; il fabbro del paese ripara.
- *Regole e dati*: attrezzi con usura (30 usi) e riparazione a € 2-8; i migliori accorciano i tempi di lavoro del 10-20%; gli attrezzi appartengono al giocatore e non si rubano nelle zone protette.
- *Prove*: `ToolWearTest`.
- *Grafica e suoni*: sette modelli, suono di metallo sulla terra.
- *Si appoggia a*: `economy` (ferramenta), `arredi`, `usi`, `core` (inventario).

**[IT-6] Parassiti, erbacce e la «cura» senza chimica pesante.**
- *Vede e fa*: cavolaie, afidi, muffa dopo giorni di pioggia; il giocatore controlla le foglie e interviene con rimedi semplici (sapone, pacciamatura, raccolta a mano, nemici naturali come le coccinelle).
- *Il paese*: il vicino che «ci sa fare» insegna un trucco; un negozio di agraria dà consigli generici.
- *Regole e dati*: `PestEvent` con probabilità dipendente da stagione, umidità e densità; ogni parassita ha uno o due rimedi; nessun nome di prodotti chimici né dosi reali.
- *Prove*: `PestEventTest` (determinismo, la pacciamatura riduce le erbacce).
- *Grafica e suoni*: foglie bucate, coccinelle, il ronzio.
- *Si appoggia a*: `world`, `dialogue` (consigli), `food`.

**[IT-7] La compostiera e il concime di casa.**
- *Vede e fa*: gli scarti di cucina, la paglia e gli sfalci vanno nella compostiera; dopo dodici giorni diventano terriccio.
- *Il paese*: la vicina passa a chiederne un secchio per i gerani.
- *Regole e dati*: `Compost` con ingredienti, giorni e resa; più terriccio, più resa dell'aiuola (+15%).
- *Prove*: `CompostTest`.
- *Grafica e suoni*: cassa di legno, vapore leggero.
- *Si appoggia a*: `food` (scarti), `usi`.

**[IT-8] I raccolti veri: dal campo alla cucina e al banco.**
- *Vede e fa*: ciò che si raccoglie finisce nella cassetta, nella dispensa, in cucina (le ricette del catalogo della cucina trapanese chiedono gli ingredienti) o sul banco.
- *Il paese*: un vicino scambia i tuoi pomodori con le sue uova; il fornaio prende le zucchine per la scarpetta del giorno.
- *Regole e dati*: la qualità del prodotto (1-3 stelle) dipende da acqua, salute e giorno di raccolta; la qualità sposta prezzo e simpatia.
- *Prove*: `HarvestTest` (qualità e rese).
- *Grafica e suoni*: cassette di legno con le verdure; il suono del cesto.
- *Si appoggia a*: `food`, `economy`, `residents`.

### Gruppo B — Comprare, affittare, coltivare la terra

**[IT-9] Il catasto e l'annuncio: una particella.**
- *Vede e fa*: nell'app Immobiliare nasce una scheda «Terreni»: foglio, particella, superficie in ettari, coltura in atto, acqua (pozzo? consorzio?), accesso (strada bianca?), vincoli (zona di rispetto, paesaggistico), prezzo chiesto.
- *Il paese*: l'agente immobiliare o il notaio spiegano; il vicino mugugna.
- *Regole e dati*: `ParcelRegistry` (dati: terreni distribuiti per comune dalle aree OSM `landuse=farmland/orchard/vineyard/olive` e dal riempimento procedurale della fase 8; il catasto di gioco è inventato); prezzi per coltura configurabili con una scala dichiarata: seminativo da € 5.000 a € 9.000 per ettaro, uliveto da € 8.000 a € 14.000, vigneto da € 12.000 a € 30.000, orto irriguo vicino al paese più alto; **tutti i valori da verificare** [fatti 8, 9].
- *Prove*: `ParcelRegistryTest` (una particella è di un solo proprietario, non si sovrappongono, i confini sono chiusi).
- *Grafica e suoni*: cartello «Vendesi» di legno; mappa catastale in PNG nel telefono.
- *Si appoggia a*: `realestate`, `phone`, `world`, `core` (dati OSM).

**[IT-10] Il confinante e la prelazione.**
- *Vede e fa*: prima di comprare, il notaio dice che c'è un confinante coltivatore diretto con diritto di prelazione, e che ha trenta giorni per decidere; il giocatore può aspettare, offrire un premio, o rinunciare.
- *Il paese*: il confinante NPC (un coltivatore con la sua storia di famiglia) risponde o non risponde in base ai soldi e al carattere; a volte esercita il diritto e il giocatore resta a mani vuote ma con un'altra proposta.
- *Regole e dati*: `PreemptionRule` (30 giorni di gioco compressi in 3; il confinante esiste se la particella confina con altre di un NPC che «coltiva abitualmente»; se sul fondo c'è un affittuario, è lui che ha la prelazione) [fatto 5]; se il giocatore stesso confina con una particella in vendita ha lui il diritto, e lo scopre dal telefono (messaggio del notaio).
- *Prove*: `PreemptionRuleTest` (chi ha il diritto, i termini, nessuna prelazione senza confine, vince l'affittuario).
- *Grafica e suoni*: lettera raccomandata in carta, timbri, il campanello della porta.
- *Si appoggia a*: `residents`, `justice` (notaio/avvocato), `realestate`, `dialogue`.

**[IT-11] Il notaio e il rogito.**
- *Vede e fa*: si fissa l'appuntamento dal notaio (uno studio nel centro, arredi della fase 15), si firma, si pagano imposte e spese (percentuali di gioco), si ritira la visura.
- *Il paese*: il notaio e la segretaria sono cittadini inventati; la coda esiste (eliminacode).
- *Regole e dati*: `Conveyance` calcola spese notarili, imposte di registro semplificate e rate; solo giorni feriali 9-13.
- *Prove*: `ConveyanceTest` (somma, nessun doppio pagamento, passaggio di proprietà atomico con il `claimOnce`).
- *Grafica e suoni*: scrivania, penna stilografica, timbro, tintinnio.
- *Si appoggia a*: `economy`, `realestate`, `civic`.

**[IT-12] L'affitto del fondo e la mezzadria di una volta.**
- *Vede e fa*: chi non ha soldi affitta un fondo (canone annuo, quattro cicli o più), con un contratto in cui sono scritti colture permesse e miglioramenti; il giocatore può anche prendere in affitto da un NPC anziano che ha smesso.
- *Il paese*: il proprietario NPC passa a vedere, si lamenta se il fondo è mal tenuto.
- *Regole e dati*: `FarmLease` con canone, durata, obbligo di coltivazione, penale; alla scadenza si rinnova o ci si lascia; il diritto di prelazione dell'affittuario se il proprietario vende [fatto 5].
- *Prove*: `FarmLeaseTest`.
- *Grafica e suoni*: contratto, cartello «Affittasi».
- *Si appoggia a*: `realestate`, `residents`, `economy`.

**[IT-13] Il pozzo e i diritti sull'acqua.**
- *Vede e fa*: per scavare un pozzo si chiede l'autorizzazione all'ufficio competente (Genio Civile in gioco, inventato nella pratica ma con il nome dell'istituzione), si aspetta, si scava con una ditta, si allaccia la corrente (e in tempi di crisi ci vogliono mesi [fatto 3]).
- *Il paese*: il vicino ha già un pozzo e lo vende a ore, o litiga per il livello della falda.
- *Regole e dati*: `WellPermit` con stato (richiesta, istruttoria, rilasciata, negata), tempi di gioco in giorni, tetto in litri; abusivi scoperti pagano la multa e perdono il pozzo (non c'è violenza: solo sanzione e sequestro).
- *Prove*: `WellPermitTest` (stati, tempi, tetto, sanzione).
- *Grafica e suoni*: trivella, pompa sommersa, quadro elettrico.
- *Si appoggia a*: `civic`, `justice`, `realestate`, `events`.

**[IT-14] Il consorzio di bonifica e l'acqua irrigua.**
- *Vede e fa*: chi ha un fondo vicino a una condotta può iscriversi al consorzio di irrigazione; a turno arriva l'acqua nel canale e bisogna aprire la paratoia all'ora giusta.
- *Il paese*: il «guardiano delle acque» (NPC) tiene il turno e litiga per i furti d'acqua.
- *Regole e dati*: `IrrigationTurn` con orari e quote per particella; chi apre fuori turno è richiamato (una volta), poi multato.
- *Prove*: `IrrigationTurnTest`.
- *Grafica e suoni*: canale in cemento, paratoia, scorrere dell'acqua.
- *Si appoggia a*: `world`, `civic`, `residents`, `events`.

**[IT-15] La terra abbandonata e il bando comunale.**
- *Vede e fa*: terreni incolti del Comune o di eredi lontani che si possono ottenere con il bando di assegnazione; il giocatore presenta un piano di coltivazione e aspetta la graduatoria.
- *Il paese*: altri candidati NPC (giovani agricoltori) con punteggi; il consiglio vota.
- *Regole e dati*: `LandBid` con punteggi (residenza, età, piano), tempi, ricorso; si lega ai beni confiscati già nel gioco (stesso schema del bando di CIVIC.md).
- *Prove*: `LandBidTest` (graduatoria determinista, parità risolta con criteri scritti).
- *Grafica e suoni*: avviso all'albo, graduatoria stampata.
- *Si appoggia a*: `civic`, `residents`, `justice`.

### Gruppo C — Il frutteto, l'uliveto, la vigna

**[IT-16] Il frutteto di famiglia: alberi che crescono davvero.**
- *Vede e fa*: si piantano alberi (mandorlo, fico, fico d'India, limone, arancio, melograno, nespolo, gelso), che impiegano più cicli a dare frutto; si pota in inverno, si raccoglie in stagione.
- *Il paese*: i meli o le arance del vicino sono sfruttati per una sagra (da calibrare con il calendario).
- *Regole e dati*: `TreeCrop` con anni di gioco (età in cicli) e produzione per età; potare nel mese giusto aumenta la resa del 10%.
- *Prove*: `TreeCropTest`.
- *Grafica e suoni*: alberi a quattro età; il suono delle forbici.
- *Si appoggia a*: `world`, `food`, `usi`.

**[IT-17] L'uliveto e la raccolta delle olive (ottobre-novembre).**
- *Vede e fa*: cura di Nocellara, Cerasuola e Biancolilla; raccolta a mano su teli o con l'agevolatore, cassette, trasporto al frantoio entro la sera.
- *Il paese*: squadre di raccoglitori NPC (stagionali, studenti) da assumere a giornata; il campo di volontariato di «Terra Ritrovata» ne è il modello civile.
- *Regole e dati*: `OliveHarvest` con 8 tonnellate/ettaro massime e 22% di resa come limite [fatto 11]; consegna al frantoio entro 12 ore dalla raccolta o la qualità cala.
- *Prove*: `OliveHarvestTest` (limiti, qualità col tempo).
- *Grafica e suoni*: teli verdi, scalette, cassette forate, il rumore delle olive nelle cassette.
- *Si appoggia a*: `world`, `residents`, `economy`, `civic` (campo).

**[IT-18] Il frantoio: l'olio nuovo.**
- *Vede e fa*: il frantoio (edificio, modello e interno) spreme le olive; il giocatore assiste, porta le sue, oppure conferisce; esce l'olio nuovo, da assaggiare su una fetta di pane.
- *Il paese*: il frantoiano NPC (un artigiano inventato) racconta del conto lavoro; l'olio nuovo di novembre è un evento (ROADMAP già ricorda «olio nuovo» come oggetto stagionale).
- *Regole e dati*: `Mill` con conto lavoro (percentuale trattenuta o spesa a litro), resa, lotti separati; l'olio del giocatore è tracciato nel lotto per chiedere poi la denominazione.
- *Prove*: `MillTest` (lotti, resa, rimborsi, nessuna mescolanza tra proprietari).
- *Grafica e suoni*: macina in pietra, gramolatrici, tini in acciaio, rumore delle presse.
- *Si appoggia a*: `economy`, `usi`, `arredi`, `food`.

**[IT-19] La vigna e la vendemmia.**
- *Vede e fa*: filari di Grillo, Catarratto, Inzolia, Nero d'Avola; potatura invernale, sfogliatura, vendemmia tra fine agosto e settembre [fatto 10].
- *Il paese*: i vendemmiatori NPC lavorano all'alba; il sindacato dei lavoratori agricoli (inventato) vigila sui turni e sulla paga.
- *Regole e dati*: `Vineyard` con maturazione (zuccheri) che cresce nei giorni; vendemmiare presto = più acidità, tardi = più alcol; la resa per ettaro è un tetto.
- *Prove*: `VineyardTest`.
- *Grafica e suoni*: filari, cassette gialle, forbici.
- *Si appoggia a*: `world`, `economy`, `residents`.

**[IT-20] La cantina: il vino e il vino liquoroso della zona.**
- *Vede e fa*: la cantina (edificio con vasche e botti) riceve le uve, il giocatore decide tra vino fermo e vino liquoroso d'invecchiamento; i vini dal San Martino («ogni mosto diventa vino», già nel gioco).
- *Il paese*: l'enologo (NPC inventato) consiglia; la denominazione è un nome di prodotto, non una marca [fatto 10].
- *Regole e dati*: `Winery` con fasi (mosto, fermentazione, travaso, invecchiamento in cicli); i controlli di qualità per la denominazione sono una prova di assaggio.
- *Prove*: `WineryTest` (tempi, qualità, scarti).
- *Grafica e suoni*: botti in rovere, tino, il glu-glu del travaso.
- *Si appoggia a*: `food`, `economy`, `events` (San Martino).

**[IT-21] I capperi, l'origano, le erbe e gli agrumi piccoli.**
- *Vede e fa*: raccolta a mano all'alba dei capperi (a scalare, ogni 8-10 giorni), salatura a secco in recipienti [fatto 14]; origano e finocchietto selvatico di campagna; le piccole rese per cassetta.
- *Il paese*: le raccoglitrici NPC lamentano la fatica e il poco personale [fatto 14]; un'iniziativa di cooperativa per pagare meglio.
- *Regole e dati*: `ScaleHarvest` per colture che si raccolgono a più riprese (capperi, pomodori, zucchine).
- *Prove*: `ScaleHarvestTest`.
- *Grafica e suoni*: pianta del cappero con fiore, vaso di vetro con il sale, i rami che si piegano.
- *Si appoggia a*: `food`, `world`, `viaggi` (Pantelleria), `economy`.

### Gruppo D — Trasformare: la casa e la campagna

**[IT-22] La salsa di pomodoro d'estate in famiglia (il rito).**
- *Vede e fa*: nel cortile, tra fine luglio e metà agosto (giorni 14-16), la famiglia (la mamma, la zia, i vicini) lava i pomodori, li taglia, li passa, riempie le bottiglie; il giocatore partecipa con compiti (lavare, tagliare, passare, bollire) in turni di pochi minuti.
- *Il paese*: nei cortili ci sono più fuochi accesi; alla sera ci si scambiano bottiglie; chi non ha famiglia ne riceve una da un vicino se è in confidenza.
- *Regole e dati*: `HomePreserve` come minigioco di tempi (quando fermarsi, quando passare, quando riempire), esito = bottiglie di salsa (da 3 a 12); nessuna procedura di sicurezza alimentare reale: il gioco dice soltanto «bottiglie ben sterilizzate e chiuse» e le bottiglie fatte male si rovinano a caso, con l'avvertenza di chiedere agli anziani.
- *Prove*: `HomePreserveTest` (rese, rovinate, tempi).
- *Grafica e suoni*: bottiglie di vetro con tappo, passapomodoro a manovella, pentolone sul fuoco, ceste di pomodori; il ribollire.
- *Si appoggia a*: `food`, `residents` (famiglia), `usi`, `events`, `phone` (la chiamata della mamma).

**[IT-23] *U strattu* al sole.**
- *Vede e fa*: la salsa si stende sulle tavole di legno ("scannaturi") coperte con un velo per gli insetti, si gira due volte al giorno; dopo tre giorni di sole bello diventa estratto scuro, da riporre sotto un velo d'olio [fatti 12, 14].
- *Il paese*: l'anziana del cortile controlla; se piove si perde un giorno e se c'è scirocco si asciuga più in fretta; il giocatore impara che ne servono circa 30 kg di pomodoro per 1 kg.
- *Regole e dati*: `SunDrying` con giorni di sole letti dal meteo del gioco, ritorno al ricovero in caso di pioggia, rese per giorno.
- *Prove*: `SunDryingTest` (piove = si ferma, resa 30:1).
- *Grafica e suoni*: tavole, tulle, mosche, cielo.
- *Si appoggia a*: `world` (meteo), `food`, `events`.

**[IT-24] I pomodori secchi, le conserve sott'olio, i capperi sotto sale.**
- *Vede e fa*: pomodori secchi sulle graticce; melanzane e peperoni sott'olio nei vasetti (conservazione presentata come tradizione: «come usava la nonna»); capperi salati.
- *Il paese*: la dispensa di casa mostra gli scaffali pieni; le conserve fanno regalo e baratto.
- *Regole e dati*: `Pantry` con data di scadenza e durata (cicli), prezzo di vendita e valore affettivo (regalo = simpatia +3).
- *Prove*: `PantryTest`.
- *Grafica e suoni*: vasetti, etichette scritte a mano (senza marchi), graticce.
- *Si appoggia a*: `food`, `economy`, `arredi` (la dispensa), `residents`.

**[IT-25] La mandorla, il fico d'India, la marmellata e il torrone.**
- *Vede e fa*: raccolta e sgusciatura delle mandorle (agosto-settembre), fichi d'India sbucciati con guanti, marmellate di agrumi, il torrone di Natale; c'è già nel catalogo il torrone e il fico d'India come merci: qui si fanno.
- *Il paese*: la sagra del paese, un banco per un sabato.
- *Regole e dati*: `RecipeChain` da materia prima a prodotto con rese.
- *Prove*: `RecipeChainTest`.
- *Grafica e suoni*: sgusciatore, pentola di rame, fico d'India con le spine.
- *Si appoggia a*: `food`, `economy`, `events`.

**[IT-26] La macellazione del maiale e la salumeria rurale: non c'è.** *(esplicitamente scartata, per rispetto di una scena cruenta: il maiale non si mostra; resta il banco del salumiere con i salumi del territorio, come fornitore del giocatore)*

**[IT-27] Il laboratorio di trasformazione a norma.**
- *Vede e fa*: per vendere salse e conserve non basta la cucina di casa: serve un piccolo laboratorio con la sua pratica sanitaria; il giocatore sceglie tra affittare un laboratorio condiviso, entrare in una cooperativa o comprare un capannone.
- *Il paese*: l'ispettore dell'ASP (istituzione reale, persona inventata) passa a controllare; la prima volta avvisa, poi multa.
- *Regole e dati*: `FoodWorkshop` con requisiti (superfici lavabili, lavandino, cella), ispezione con esiti; chi vende senza laboratorio paga una sanzione e perde le conserve.
- *Prove*: `FoodWorkshopTest` (requisiti, esito dell'ispezione).
- *Grafica e suoni*: laboratorio in acciaio, cella, camici.
- *Si appoggia a*: `civic`, `justice`, `economy`, `arredi`.

### Gruppo E — Vendere quello che si fa

**[IT-28] Il banco del produttore al mercato.**
- *Vede e fa*: il giorno del mercato (giovedì) si affitta un posto, si monta il banco con le cassette, si fissano i prezzi, si abbanna a voce (c'è già l'abbanniata nel gioco).
- *Il paese*: chi passa compra secondo prezzo, qualità e simpatia; il vicino di banco commenta; il vigile chiede se hai il permesso.
- *Regole e dati*: `ProducerStall` (si appoggia a `ShopCatalog.stall`): il prezzo lo fissa il giocatore entro una banda di +/-40% dal prezzo di riferimento; domanda `DemandCurve` per prodotto, giorno, meteo e festa; commissione del mercato.
- *Prove*: `ProducerStallTest` (domanda e prezzo, invenduto, la banda).
- *Grafica e suoni*: banco con cassette, bilancia a due piatti, ombrellone; le voci.
- *Si appoggia a*: `economy`, `residents`, `events`, `usi`.

**[IT-29] Le regole del produttore diretto.**
- *Vede e fa*: per vendere i propri prodotti bisogna essere iscritti come imprenditore agricolo (o con un'impresa) e vendere in prevalenza i propri prodotti [fatto 17]; chi rivende merce comprata altrove senza essere in regola viene richiamato.
- *Il paese*: il vigile del mercato controlla i banchi; i concorrenti NPC segnalano.
- *Regole e dati*: `DirectSaleRule` (quota di prodotto proprio ≥ 50%, comunicazione al Comune per il banco itinerante, soglia economica per passare al commercio ordinario) con valori configurabili e segnati «da verificare»; sanzioni crescenti.
- *Prove*: `DirectSaleRuleTest` (prevalenza, soglia, sanzione).
- *Grafica e suoni*: tesserino appeso al banco.
- *Si appoggia a*: `justice` (Polizia Municipale), `civic`, `economy`.

**[IT-30] Il mercato contadino, la cassetta settimanale e la vendita in azienda.**
- *Vede e fa*: oltre al banco, il giocatore apre una piccola vendita davanti al fondo (cartello «ortaggi del giorno»), o un abbonamento settimanale con cassetta (ritiro il sabato).
- *Il paese*: sei-dodici famiglie NPC si abbonano se fiducia e qualità lo permettono; la domenica le famiglie vengono a ritirare.
- *Regole e dati*: `Subscription` con clienti, cassetta, puntualità; chi manca perde fiducia.
- *Prove*: `SubscriptionTest`.
- *Grafica e suoni*: cartello di legno, cassette numerate.
- *Si appoggia a*: `residents`, `phone` (messaggi), `economy`.

**[IT-31] Ristoranti, bar e negozi che comprano da te.**
- *Vede e fa*: il cuoco di una trattoria o il gestore di un alimentari ordina dal telefono «dieci chili di pomodori entro venerdì»; il giocatore consegna con una cassetta o un veicolo.
- *Il paese*: i ristoratori NPC hanno ordini ricorrenti; preferiscono chi è puntuale; il menu del giorno cambia con quello che si consegna.
- *Regole e dati*: `SupplyContract` (prodotto, quantità, prezzo, scadenza, penale); si appoggia agli ordini e alle scorte di `ShopStock`.
- *Prove*: `SupplyContractTest` (consegna parziale, ritardo, penale, qualità).
- *Grafica e suoni*: cassetta con bolla di consegna (anonima).
- *Si appoggia a*: `economy`, `food`, `phone`, `vehicles`.

**[IT-32] La cooperativa dei produttori e il marchio collettivo.**
- *Vede e fa*: il giocatore può unirsi a una cooperativa di conferimento (olio, vino, ortaggi) e portare lì il prodotto, ricevendo un prezzo medio e il saldo a fine ciclo, oppure fondarne una con altri giocatori e NPC.
- *Il paese*: il presidente NPC e il consiglio; l'assemblea dei soci vota prezzi e investimenti.
- *Regole e dati*: `Cooperative` con quote (testa = un voto), ristorno, fondi di riserva; sostituisce il «premio solo relazionale» per le cooperative create dai giocatori (diversa dalla confiscata: lì mai denaro al singolo).
- *Prove*: `CooperativeTest` (voto per testa, ristorno proporzionale ai conferimenti, perdite).
- *Grafica e suoni*: sala assemblea, sedie, bacheca.
- *Si appoggia a*: `civic`, `economy`, `factions` (white list), `residents`.

**[IT-33] Vendere ai turisti: l'azienda agricola con l'agriturismo, il B&B e la cena in campagna.**
- *Vede e fa*: nella casa colonica ristrutturata si apre una stanza per ospiti; si cucina con i prodotti propri; il codice regionale e nazionale va esposto sugli annunci [fatto 18].
- *Il paese*: turisti NPC arrivano con prenotazioni dal telefono; le recensioni dipendono da pulizia, colazione e cortesia.
- *Regole e dati*: `Hospitality` con camere, tariffa, occupazione per stagione (estate +, inverno -), voto; requisiti e codici da verificare.
- *Prove*: `HospitalityTest` (occupazione, voto, codice richiesto).
- *Grafica e suoni*: camera di casa colonica, tavolata, cartello.
- *Si appoggia a*: `viaggi`, `economy`, `realestate`, `food`.

### Gruppo F — L'impresa, l'ufficio, i dipendenti

**[IT-34] Scegliere la forma: ditta individuale, società, cooperativa.**
- *Vede e fa*: l'app «Impresa» mostra la scelta con pro e contro in una pagina semplice: ditta individuale (tu e la tua responsabilità), società di persone, società a responsabilità limitata anche semplificata (capitale basso, scrittura dal notaio), cooperativa (testa = un voto, almeno tre soci: da verificare).
- *Il paese*: il commercialista (NPC) spiega con un esempio; ogni forma cambia tasse, responsabilità e velocità.
- *Regole e dati*: `LegalForm` con capitale minimo, responsabilità limitata sì/no, regime fiscale, adempimenti; le soglie sono tabellate e marcate «da verificare».
- *Prove*: `LegalFormTest` (se fallisce una ditta individuale paga il patrimonio personale, una SRL no, tranne fideiussioni).
- *Grafica e suoni*: schermata con tre biglietti da visita.
- *Si appoggia a*: `phone`, `economy`, `justice`.

**[IT-35] L'apertura: partita IVA, Comunicazione Unica, SCIA, previdenza.**
- *Vede e fa*: una sequenza di adempimenti in un'unica pratica sul telefono («impresa in un giorno» [fatto 20]): codice di attività, Comunicazione Unica, SCIA allo sportello SUAP, previdenza e assicurazione sul lavoro; compare un elenco da spuntare.
- *Il paese*: l'impiegato dello sportello, la coda, il documento mancante; la Camera di Commercio ha uno sportello.
- *Regole e dati*: `StartupFile` con elenco di passi, tempi (in giorni di gioco), costi (diritti, marche), esito; chi apre senza SCIA riceve una sanzione. Importi e iscrizioni (INPS, INAIL): da verificare [fatto 20].
- *Prove*: `StartupFileTest` (ordine dei passi, rifiuto per documento mancante, ripetizione).
- *Grafica e suoni*: sportello, timbro, stampante.
- *Si appoggia a*: `civic`, `economy`, `phone`, `justice`.

**[IT-36] Il regime forfettario o ordinario: le tasse vere (semplificate).**
- *Vede e fa*: a fine anno (ciclo) arriva il calcolo: ricavi, costi, imposta; il forfettario è conveniente fino a una soglia [fatto 19]; il giocatore sceglie e paga in due acconti.
- *Il paese*: il commercialista manda un messaggio, l'ufficio delle Entrate chiama se c'è una incongruenza.
- *Regole e dati*: `TaxRegime` con soglia di 85.000 €, 15% o 5% per i primi cinque anni sul reddito ottenuto con il coefficiente [fatto 19]; per ordinario: IVA al 22% (aliquote semplificate) con liquidazione trimestrale; tutto in classi pure.
- *Prove*: `TaxRegimeTest` (soglie, uscita dal forfettario oltre 100.000 €, IVA a credito).
- *Grafica e suoni*: prospetti in PNG nel telefono.
- *Si appoggia a*: `economy`, `civic` (bilancio del Comune alimentato dal gettito), `phone`.

**[IT-37] Il commercialista e la contabilità.**
- *Vede e fa*: si affida la contabilità a uno studio (costo mensile) o la si tiene da sé (rischio di errori); fatture emesse e ricevute in un registro.
- *Il paese*: il commercialista è un NPC con orari, ricorda scadenze e fa battute; se lo si ignora i ritardi si pagano.
- *Regole e dati*: `Ledger` per giorno; `Invoice` con numero progressivo, cliente, importo, scadenza; ritardi → mora semplificata.
- *Prove*: `LedgerTest` (numerazione, saldi, mora).
- *Grafica e suoni*: scrivania, registratore di cassa, stampante a margherita (voce di arredo).
- *Si appoggia a*: `economy`, `phone`, `residents`.

**[IT-38] L'ufficio: affitto, arredo, targa.**
- *Vede e fa*: si prende in affitto un ufficio nel centro o in zona industriale (da un lotto reale non residenziale), lo si arreda con scrivanie, scaffali, computer, sala d'attesa e si appende la targa.
- *Il paese*: clienti NPC entrano, aspettano il turno, fanno domande; un vicino di pianerottolo vende il caffè.
- *Regole e dati*: `Office` con canone, superficie, posti di lavoro; ogni scrivania aumenta la capacità; arredi dal catalogo della fase 15 (il bene confiscato riusato mostra già come si taglia il piano terra).
- *Prove*: `OfficeTest` (capacità = scrivanie, canone, penale per disdetta).
- *Grafica e suoni*: scrivania, sedia girevole, archivio, plastificatrice, targa di ottone; telefono fisso, tastiera.
- *Si appoggia a*: `realestate`, `arredi`, `residents`, `economy`.

**[IT-39] Assumere: il contratto, il turno, le ferie.**
- *Vede e fa*: l'estensione dell'attuale dipendente unico: più dipendenti, ruoli (commessa, magazziniere, autista, impiegata), contratto a tempo determinato o indeterminato, apprendistato, stagionali per la vendemmia.
- *Il paese*: gli NPC cercano lavoro con curriculum e carattere; qualcuno è puntuale, qualcuno chiede aumenti, qualcuno si ammala; i sindacalisti NPC passano.
- *Regole e dati*: `Employment` con stipendio per ruolo, contributi a carico del datore (percentuale di gioco), ferie, malattia, licenziamento con preavviso; il lavoro in nero non esiste come opzione premiata: chi lo prova riceve la visita dell'Ispettorato.
- *Prove*: `EmploymentTest` (costo dell'azienda, preavviso, ferie).
- *Grafica e suoni*: busta paga come foglio nel taccuino.
- *Si appoggia a*: `residents`, `economy`, `justice`, `civic`.

**[IT-40] La banca, il fido e il prestito per l'impresa.**
- *Vede e fa*: il direttore della Banca del Mediterraneo (già inventata) valuta un piano; mutuo d'impresa, fido, fideiussione; i tassi cambiano con il rischio.
- *Il paese*: la banca chiede garanzie, un cittadino NPC può fare da garante; i Confidi (consorzi di garanzia, istituzione reale) sono un'alternativa.
- *Regole e dati*: `BusinessLoan` estende `Mortgage` con piano di rientro, covenant semplificati, mora, procedura se non si paga; **mai** usura: il tasso massimo è limitato per legge.
- *Prove*: `BusinessLoanTest` (rate, mora, escussione della garanzia).
- *Grafica e suoni*: scrivania del direttore, stampante.
- *Si appoggia a*: `economy` (`Mortgage`), `justice`, `civic`.

**[IT-41] Fallire, chiudere, ricominciare.**
- *Vede e fa*: se l'impresa non regge si va al concordato o alla liquidazione; il giocatore perde l'attività ma non la dignità: c'è un percorso di ripartenza con un consulente.
- *Il paese*: i fornitori NPC non vengono pagati; i dipendenti perdono il lavoro e si trasferiscono; il giornale scrive un articolo; il Fondo antiusura offre il prestito già in gioco.
- *Regole e dati*: `Insolvency` con gradini (ritardo, diffida, sospensione, liquidazione), priorità dei creditori (dipendenti, fisco, banca, fornitori), residuo per la ditta individuale; per una SRL il residuo non passa al socio.
- *Prove*: `InsolvencyTest` (ordine dei creditori, residuo, nuova partenza).
- *Grafica e suoni*: cartello «Cessata attività», serranda abbassata.
- *Si appoggia a*: `economy`, `justice`, `residents`, `civic`.

### Gruppo G — I settori tipici di Trapani come imprese giocabili

**[IT-42] Il sale: dalla salina alla bottega.**
- *Vede e fa*: oltre al salinaro d'estate (già nel gioco), il giocatore può prendere in gestione una salina o una vasca, vendere sale grosso, fino, fior di sale, e imbustare per negozi e ristoranti.
- *Il paese*: salinari NPC; il Museo del Sale organizza visite; i cumuli sotto le tegole sono già un oggetto.
- *Regole e dati*: `SaltBusiness` si innesta in `SaltYear` (raccolta luglio-settembre) con quote di produzione e vendita nel periodo di inverno.
- *Prove*: `SaltBusinessTest` (rese per stagione, imbustamento).
- *Grafica e suoni*: sacchetti di tela, bilance, carretti.
- *Si appoggia a*: `world`, `economy`, `viaggi` (Marsala, Nubia), `food`.

**[IT-43] Il vino e l'olio come aziende: l'azienda agricola completa.**
- *Vede e fa*: chi ha vigna e uliveto e cantina e frantoio (o li affitta) può vendere vino e olio nei negozi, alle fiere, ai ristoranti; la denominazione richiede controlli (lotti, assaggio).
- *Il paese*: ristoratori NPC, un enologo, un importatore straniero (turista) con un ordine grosso ogni anno.
- *Regole e dati*: `AgriCompany` aggrega `Vineyard`, `OliveHarvest`, `Winery`, `Mill`, `Pantry` con conto economico a ciclo.
- *Prove*: `AgriCompanyTest` (un conto economico torna).
- *Grafica e suoni*: etichette generiche (nessun marchio), casse di legno.
- *Si appoggia a*: tutti i moduli dei gruppi A-E, `economy`, `viaggi`.

**[IT-44] La pesca e la lavorazione del pesce.**
- *Vede e fa*: comprare quote di una barca da pesca o fare il rivenditore all'ingrosso; la pescheria con il suo banco, l'asta del pesce all'alba, il laboratorio di lavorazione (filetti, salatura, acciughe sotto sale), la vendita ai ristoranti.
- *Il paese*: flotta di pescherecci già in gioco, fermo per il gasolio e per il maestrale; gli equipaggi; la cooperativa dei pescatori.
- *Regole e dati*: `FishTrade` con quote di pescato per barca e per giorno, deperimento in ore, ghiaccio.
- *Prove*: `FishTradeTest` (maestrale = niente pesce, deperimento).
- *Grafica e suoni*: casse di polistirolo anonime, bilancia, il banditore.
- *Si appoggia a*: `world` (porto), `economy` (filiera del pesce), `residents`.

**[IT-45] Il corallo e l'artigianato.**
- *Vede e fa*: oltre alla bottega del corallaro (già nel gioco), il giocatore apre un proprio laboratorio con un apprendista; si vendono lavori fatti al retroincastro nel negozio e ai turisti.
- *Il paese*: il maestro NPC fa da consulente; le regole sul corallo (specie protetta oggi, uso di materiale storico o di imitazione) sono spiegate con rispetto: **da verificare** prima di scrivere cosa si può vendere.
- *Regole e dati*: `CraftWorkshop` con ordini, tempi e qualità.
- *Prove*: `CraftWorkshopTest`.
- *Grafica e suoni*: banco da lavoro, lima, lamina dorata.
- *Si appoggia a*: `economy`, `world`, `viaggi`.

**[IT-46] Il marmo di Custonaci.**
- *Vede e fa*: una piccola impresa di lavorazione del marmo (segheria, laboratorio di lastre), con ordini di architetti e di cantieri; il giocatore può avere un banco di vendita con campioni.
- *Il paese*: lavoratori NPC con sicurezza sul lavoro; il rumore e la polvere sono temi del Comune; l'export è nelle notizie [fatto 15].
- *Regole e dati*: `StoneTrade` con blocchi, lastre, scarti, trasporto, sicurezza.
- *Prove*: `StoneTradeTest`.
- *Grafica e suoni*: blocco squadrato, filo diamantato, sega a disco (suono sintetico).
- *Si appoggia a*: `world`, `economy`, `vehicles` (camion).

**[IT-47] La barca, il cantiere navale e il turismo di mare.**
- *Vede e fa*: costruire e riparare una piccola barca in legno (gozzo) con un mastro d'ascia; noleggiare giri in barca, gite alle Egadi, snorkeling con guide.
- *Il paese*: turisti NPC nel porto; il vento decide le uscite.
- *Regole e dati*: `BoatYard` e `BoatCharter` con tempi di costruzione, capacità e prezzo, permessi della Capitaneria (istituzione) da verificare.
- *Prove*: `BoatCharterTest` (meteo, capienza).
- *Grafica e suoni*: gozzo in costruzione, scafo, vela, il cigolio.
- *Si appoggia a*: `world` (porto), `viaggi`, `economy`, `vehicles`.

### Gruppo H — Il filo legale e la città

**[IT-48] Il racket sulle imprese e sulle campagne: la via di uscita legale.**
- *Vede e fa*: quando una busta o un'avance arriva all'impresa (il giocatore la rifiuta o la porta all'associazione «Spalla a Spalla», che esiste), si apre il percorso già nel gioco, esteso ai fondi agricoli: danni al raccolto, furti di attrezzi, avvisi; il giocatore denuncia, entra nel comitato.
- *Il paese*: i vicini agricoltori si mettono insieme, i consorzi di sorveglianza; la città risponde con presenza e con acquisti in solidarietà.
- *Regole e dati*: nessuna scena violenta: eventi di danno astratti (furto d'attrezzi, incendio doloso di sterpaglie con intervento dei pompieri) con il costo del danno e il rimborso dal Fondo; le organizzazioni restano fittizie e non si collocano mai in un comune reale [CONTROLLO_CONTENUTI].
- *Prove*: `RacketOnFarmTest` (nessun danno premia chi paga, il Fondo copre solo chi denuncia).
- *Grafica e suoni*: terreno bruciacchiato, adesivi del comitato.
- *Si appoggia a*: `racket`, `factions`, `justice`, `civic`.

**[IT-49] L'usura e il Fondo: dalle rate impossibili al mutuo senza interessi.**
- *Vede e fa*: un prestatore fittizio offre soldi «senza carte» con rate che crescono; il giocatore o un NPC finisce nel giro; l'uscita passa dalla Prefettura e dal Fondo di solidarietà (mutuo senza interessi di dieci anni [fatto 21]).
- *Il paese*: l'associazione antiusura accompagna; il giornale racconta il caso senza nomi reali.
- *Regole e dati*: `UsuryTrap` con tasso crescente, pressione sul bilancio, scelte; il Fondo antiusura già nel gioco (€ 600) diventa il primo gradino, il mutuo del Fondo il secondo.
- *Prove*: `UsuryTrapTest` (la scelta di denunciare riduce il rischio, tassi sopra soglia = reato).
- *Grafica e suoni*: contratti, busta senza intestazione.
- *Si appoggia a*: `racket`, `economy`, `justice`, `civic`.

**[IT-50] L'impresa onesta: white list, interdittiva, appalto vero.**
- *Vede e fa*: il giocatore imprenditore iscritto alla white list (già nel gioco) può partecipare a gare vere del Comune (pavimentazione, manutenzione verde, forniture alle scuole), con il bando e il confronto delle offerte.
- *Il paese*: le imprese NPC concorrenti; il Comune verifica; l'interdittiva esiste per chi ha rapporti con le organizzazioni.
- *Regole e dati*: `Tender` con base d'asta, offerte, criterio di aggiudicazione (prezzo, qualità, tempi); il ribasso anomalo viene verificato.
- *Prove*: `TenderTest` (aggiudicazione, anomalia, esclusione per interdittiva).
- *Grafica e suoni*: busta chiusa, verbale di gara.
- *Si appoggia a*: `civic`, `justice`, `factions` (white list), `economy`.

**[IT-51] La cooperativa sulle terre confiscate: il lavoro dei giocatori.**
- *Vede e fa*: oggi il campo di volontariato dà solo simpatia e grazie; con questa voce un giocatore può diventare **socio lavoratore** di «Terra Ritrovata»: turni veri, una paga base della cooperativa (non un premio dell'impresa confiscata: la regola «mai denaro» vale per il volontariato, qui è lavoro con contratto), e le terre aumentano a ogni bando riuscito.
- *Il paese*: i soci NPC, il presidente, i ragazzi del campo; il negozio della cooperativa [già nel gioco] vende i frutti; gli incendi e i furti fanno parte della storia [fatto 16] e si raccontano con la risposta della comunità.
- *Regole e dati*: `ConfiscatedFarm` con terra, lavoro, mercato e rischio; la paga è sociale e uguale per tutti; la cooperativa reinveste.
- *Prove*: `ConfiscatedFarmTest` (nessun singolo si arricchisce, il bilancio è pubblico).
- *Grafica e suoni*: cassette, trattore, tenda, il canto del lavoro.
- *Si appoggia a*: `civic`, `economy`, `factions`, `racket`.

**[IT-52] I giocatori che fanno impresa insieme.**
- *Vede e fa*: due o più giocatori fondano una società (ditta, SRL, cooperativa), con quote e un amministratore; riunioni, voto sulle decisioni, conti comuni.
- *Il paese*: i dipendenti notano se i soci litigano; lo scioglimento è una procedura.
- *Regole e dati*: `Partnership` con quote, voto, cassa comune, uscita del socio.
- *Prove*: `PartnershipTest` (voto, quote, recesso).
- *Grafica e suoni*: sala riunioni.
- *Si appoggia a*: `economy`, `civic`, `justice`, multi-giocatore.

**[IT-53] L'impresa dei giocatori dentro l'economia dei cittadini.**
- *Vede e fa*: i prezzi del giocatore spostano i prezzi della città (se vende il pane a metà prezzo, il fornaio se ne accorge); i cittadini cambiano abitudini; l'occupazione cambia.
- *Il paese*: i NPC disoccupati si propongono, i commercianti protestano al Comune o si adeguano.
- *Regole e dati*: `LocalMarket` con quota di mercato per prodotto e quartiere; elasticità; regola contro il monopolio assoluto (il Comune interviene).
- *Prove*: `LocalMarketTest` (quote, elasticità).
- *Grafica e suoni*: grafico della quota nel telefono.
- *Si appoggia a*: `economy`, `residents`, `civic`, `events`.

**[IT-54] Il Consorzio agrario, la camera di commercio e le fiere.**
- *Vede e fa*: il consorzio vende sementi, piantine, attrezzi e consiglia; la Camera di Commercio ha uno sportello per l'avvio e per le denominazioni; le fiere (olio, vino, agricoltura) sono eventi con stand.
- *Il paese*: i NPC visitano gli stand, assaggiano, comprano; i premi sono diplomi e visibilità, mai denaro in più.
- *Regole e dati*: `TradeFair` come evento del ciclo con premio qualitativo.
- *Prove*: `TradeFairTest`.
- *Grafica e suoni*: stand, striscioni.
- *Si appoggia a*: `events`, `civic`, `economy`.

**[IT-55] Il mercato delle terre in provincia: ogni paese ha la sua campagna.**
- *Vede e fa*: Marsala vigne e saline, Paceco aglio e meloni, Custonaci marmo e mandorle, Castelvetrano olive da tavola, Pantelleria capperi e passito, Favignana tonnare e orti: ogni comune ha il suo catalogo di colture e di prezzi.
- *Il paese*: i NPC dei paesi vendono la propria terra; il sindaco di ciascun paese ha un'idea diversa.
- *Regole e dati*: `ProvinceCropMap` per comune (dati dallo studio della fase 12).
- *Prove*: `ProvinceCropMapTest` (ogni comune ha almeno una coltura e un prezzo).
- *Grafica e suoni*: mappa del telefono con i colori delle colture.
- *Si appoggia a*: `viaggi`, `world`, `civic`.

---

## 5. Rischi e tutele

- **Prezzi e leggi**: i valori fondiari e le soglie fiscali in questo studio sono scale di gioco: tenerli in file di dati con campo `verificato` (sì/no) e rileggerli sulla fonte primaria prima di dire che sono «reali».
- **Nessun consiglio reale**: il gioco non è consulenza fiscale, legale, agronomica; una nota dentro l'app Impresa dice di rivolgersi a un professionista.
- **Sicurezza alimentare**: le conserve sono presentate come rito, senza procedure; nessuna indicazione di dosi, pH o tempi che possano essere copiati per fare conserve in casa.
- **Agricoltura e chimica**: nessun nome di prodotti fitosanitari né dosi; solo rimedi semplici.
- **Marchi**: tutti i negozi, consorzi, banche, etichette sono inventati; le denominazioni protette sono nomi di prodotto.
- **Persone e luoghi reali**: il notaio, il commercialista, il confinante, il frantoiano, l'enologo sono inventati; nessuna azienda vera (cantine, frantoi, saline, cave) con il nome nei contesti di racket o di fallimento; le cave e le saline reali non diventano scenari di reato.
- **Racket e usura**: sempre con la risposta legale; nessun gioco in cui conviene pagare; i gruppi sono fittizi e non si collocano nei comuni reali che la DIA usa come etichette delle famiglie.
- **Salute e inclusione**: il lavoro nei campi (sforzo, caldo, caporalato) si racconta con rispetto: il **caporalato** non si gioca come mestiere; si può mostrare l'ispettorato che lo contrasta e il sindacato; da concordare con il proprietario.
- **Sacro**: nessuna immagine sacra nei riti agricoli; la benedizione delle campagne e dei frutti (San Isidoro è il patrono degli agricoltori: da verificare) si racconta senza scene devozionali.
- **Prestazioni**: gli orti sono celle con crescita calcolata al caricamento del chunk (non a ogni tick); le colture sono blocchi o modelli, i NPC raccoglitori sono pochi per volta; un chunk sotto i 2 ms.
- **Bilanciamento**: l'economia del giocatore non deve superare quella della città; il tetto di guadagno giornaliero e la domanda finita limitano l'inflazione.
- **Fedeltà delle fonti**: ricerche con strumenti che riassumono; ogni dato numerico va ricontrollato.

---

## 6. Domande per il proprietario

1. **Quanto realistico il fisco?** Si preferisce un gioco di imprenditore con adempimenti completi (SCIA, IVA, acconti) o una versione leggera (una sola scheda annuale)? Il default proposto è «completo ma con aiuti del commercialista».
2. **Il caporalato**: mostrarlo come tema del giornale e dell'Ispettorato (nessun mestiere giocabile) o lasciarlo fuori?
3. **La terra come potere**: un giocatore può comprare tutta la campagna di un comune? Il default è un tetto di ettari per giocatore (per esempio 20) e la prelazione degli NPC.
4. **Il corallo**: venderlo (storico e imitazione) o solo il racconto e il laboratorio senza vendita di corallo vero?
5. **Pantelleria e le Egadi**: i terreni e le colture delle isole entrano subito o con la fase 12?
6. **Il prezzo della terra**: si usano le scale «verosimili» del gioco o si chiede una verifica a un agronomo/perito della zona? (consigliata)
7. **Le cooperative dei giocatori** devono poter distribuire ristorni in denaro (diverso dalla confiscata, dove il singolo non guadagna)?
8. **I NPC imprenditori** che falliscono e chiudono davvero: accettabile come effetto sul quartiere?
9. **Un parlante siciliano** deve rivedere le battute degli agricoltori prima del rilascio (come per il resto).

---

## 7. Fase proposta per la roadmap

```markdown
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
```

---

## 8. Fonti (solo come fonti, nessun testo copiato)

1. https://www.regione.sicilia.it/la-regione-informa/crisi-idrica-regione-semplifica-procedure-prelievo-acqua-non-potabile
2. https://www.regione.sicilia.it/la-regione-informa/siccita-dissalatori-mobili-nuovi-pozzi-autobotti-prime-soluzioni-cabina-regia
3. https://www.regione.sicilia.it/sites/default/files/2024-04/Verbale_OPUI_11_aprile_2024.pdf
4. https://www.regione.sicilia.it/sites/default/files/2026-02/sintesi_opui_17_dicembre_2025.pdf
5. https://brocardi.it/disposizioni-sviluppo-proprieta-coltivatrice/titolo-i/art8.html
6. https://www.agraria.unirc.it/documentazione/materiale_didattico/1465_2018_455_32012.pdf
7. https://www.fanpage.it/i-principi-generali-della-prelazione-agraria/
8. https://www.gamberorosso.it/notizie/attualita/vigneti-piu-cari-italia-rapporto-crea-2025/
9. https://qds.it/30378-la-terra-si-rilancia-ma-in-sicilia-vale-ancora-poco-htm/
10. https://astegiudiziarie.it/allegato/avviso-tp-ei-107-2023-dv20250508-1.pdf/2232307
11. https://www.gamberorosso.it/?p=372024
12. https://aisitalia.it/Disciplinari/Sicilia/DOC/Marsala.pdf
13. https://www.infoagro.com/denominaciones/denominacion_origen.asp?id=373&idp=39&p=1
14. https://www.italia.it/it/sicilia/cosa-fare/estratto-pomodoro-astrattu-siciliano
15. https://www.balarm.it/news/sicilia-estate-esterno-giorno-il-rito-dello-stratto-che-ci-porta-indietro-nel-tempo-107532
16. https://www.gamberorosso.it/notizie/astrattu-siciliano-cosa-e-come-si-fa/
17. https://www.fondazioneslowfood.com/it/arca-del-gusto-slow-food/cappero-di-pantelleria/
18. https://ssir.org/articles/entry/the_farm_cooperative_fighting_crime
19. https://brocardi.it/testo-unico-agricoltura/capo-i/art4.html
20. https://www.mimit.gov.it/it/normativa/altri-atti-amministrativi/risoluzione-n-81039-del-22-marzo-2016-d-lgs-18-maggio-2001-n-228-applicazione-limiti-dell-articolo-4-quesito
21. https://www.agriturismo.it/it/fare-agriturismo/cin-per-agriturismi
22. https://chekin.com/it/blog/normativa-case-vacanze-in-sicilia-guida/amp/
23. https://www.regione.sicilia.it/la-regione-informa/servizio-3-osservatorio-turistico-sport-11
24. https://www.money.it/regime-forfettario-2026-come-funziona-requisiti-limiti
25. https://www.informazionefiscale.it/regime-forfettario-2025-limiti-requisiti-novita-partite-IVA
26. https://www.impresainungiorno.gov.it/en/web/l-impresa-e-il-comune/avvio-di-impresa-e-inizio-attivita
27. https://www.pmi.it/lavoro-e-imprenditoria/articoli/8830/impresa-in-un-giorno-con-suap-comunica-e-scia.html
28. https://prefettura.interno.gov.it/sites/default/files/50/2024-03/vademecum_racket_e_usura.pdf
29. https://www.normattiva.it/eli/id/2014/04/09/14G00075/ORIGINAL
30. Interne al progetto: docs/ROADMAP.md, docs/ECONOMY.md, docs/CIVIC.md, docs/USI.md, docs/studi/TRAPANI.md, docs/studi/CULTURA_SICILIANA.md, docs/studi/PROVINCIA_AGRO_ERICINO.md.
