# La provincia viva: ogni comune completo, abitato e dettagliato

Studio del 20 dicembre 2026, richiesto dal proprietario del progetto per allargare la roadmap dopo la fase 18. Lingua: italiano. Codice delle idee: **[PV-n]**. Le fonti stanno in fondo, tra parentesi quadre (`[n]`); i fatti presi dagli studi già fatti sono citati come [AE], [SO], [EB] con il numero della sezione.

---

## 1. Scopo e confini

**Scopo.** Gli studi [AE], [SO], [EB] hanno raccolto, comune per comune, storia, luoghi, lavoro, feste, dialetto e antimafia; la fase 12 li ha portati nel gioco come pagine dell'app Provincia, cartoline e viaggi con salto di tempo per 17 comuni. Questo studio non ripete quelle schede. Chiede **come i paesi diventano luoghi vivi**: aree generate, strade e architetture che li distinguono, trasporti e pendolari, problemi veri (acqua, fuoco, strade, spopolamento, turismo), vita civica inventata (sindaco, giunta, consiglio, elezioni, giornale, radio, associazioni), lavori e filiere stagionali, e il modo in cui un cittadino di un paese di collina o di Marsala si sveglia, va al lavoro in un altro comune e torna la sera.

**Confini.**
- I 25 comuni del Libero Consorzio: Alcamo, Buseto Palizzolo, Calatafimi-Segesta, Campobello di Mazara, Castellammare del Golfo, Castelvetrano, Custonaci, Erice, Favignana, Gibellina, Marsala, Mazara del Vallo, Misiliscemi, Paceco, Pantelleria, Partanna, Petrosino, Poggioreale, Salaparuta, Salemi, San Vito Lo Capo, Santa Ninfa, Trapani, Valderice, Vita [1, 2]. Trapani è già la città generata; qui si tratta degli altri 24 e di come si collegano a lei.
- Non si ripropone nulla di fatto (fasi 9-12 e 16-18) né di già pianificato dagli studi [AE], [SO], [EB]. Dove una voce esiste solo come idea in quegli studi, qui si dà il **sistema generale** che la contiene (per esempio un'unica `Filiera` invece di una voce per ogni prodotto).
- Escluse, perché affidate ad altri studi del 20 dicembre: caserma dei Vigili del fuoco, ospedali e ambulanze, armi, droghe, petardi, mestieri immobiliari, orti e aziende; qui compaiono solo i punti di contatto (incendi, soccorso, acqua).
- Regole dei contenuti (tutte obbligatorie): organizzazioni criminali solo immaginarie, mai nominate accanto a un paese reale; la Sicilia non è la mafia, prima la vita ordinaria; nessuna marca (prodotti, negozi, ditte e compagnie inventati); le imprese vere mai in contesti criminali; nessuna violenza esaltata; rispetto per religione e vittime; istituzioni con il nome vero ma **persone sempre inventate**; vittime reali solo nella Memoria con fonti. Nessuna voce dà istruzioni per fare danni nel mondo reale (per gli incendi e l'acqua il giocatore sta dalla parte della prevenzione e del soccorso).

---

## 2. Cosa c'è già nella mod

(Dalla ROADMAP; solo ciò che serve a capire i punti di appoggio.)

- **Trapani** generata 1:1 da OpenStreetMap con 800 m di margine (Erice, Casa Santa, Paceco, Valderice e Napola in piano); dimensione alta 960 con il rilievo vero; censimento di 3.600 cittadini con routine, dialoghi in siciliano/italiano/inglese, negozi, telefono, giustizia, indagini, società civile, Memoria, veicoli, calendario di 28 giorni con feste.
- **Provincia (fase 12, v0.11.0):** classe `Provincia` con 17 viaggi con biglietto (corriera, treno, nave di notte per Pantelleria), cartoline dipinte, pagine dell'app Provincia per i 24 comuni, aliscafi e Egadi, treno per Paceco e Marsala, funivia, Birgi, feste di paese come gite, gruppi criminali immaginari di provincia e rubrica «Dalla provincia» sulla Gazzetta.
- **Ancora da fare in fase 12:** ogni paese come area generata a sé; confini veri dei comuni, censimento per comune, caserme dei paesi; l'aeroporto «pendolare»; il rilievo di Monte Cofano; Marsala come seconda città; Mazara e Pantelleria costruite; le idee delle sezioni «Idee per il gioco» di [AE], [SO], [EB].
- **Sistemi riusabili:** `EventsFeature.CYCLE` (ciclo di 28 giorni), `ProcessionDirector`, `CityWeather` e il vento del giorno, `SaltYear`, `FishingFleet`, `Committee`, `ConfiscationPlanner`, app Comune, Gazzetta della Falce, Radio Tramontana, Tele Drepano, mestieri in dati (`mestieri/catalogo.json`), cucina e postazioni (`usi`), case e mutui (`realestate`), tribunale (`justice`).

---

## 3. La realtà

Fatti verificati o attribuiti. «(studio X §n)» rimanda agli studi interni, che a loro volta hanno le proprie fonti; «da verificare» dove non ho potuto confermare.

**Territorio e istituzioni**
1. Il Libero Consorzio Comunale di Trapani ha 25 comuni e 410.602 abitanti al 1° gennaio 2026 (stima ISTAT); la sua assemblea è composta dai 25 sindaci [1].
2. Misiliscemi è il venticinquesimo comune, costituito nel 2021 staccando territorio da Trapani [2].
3. Il presidente e il consiglio del Libero Consorzio si eleggono con un voto di secondo livello: votano solo sindaci e consiglieri comunali. L'ultima elezione è del 27 aprile 2026, con insediamento il 12 maggio; i consiglieri eletti sono dodici [3].
4. Nelle elezioni provinciali del Trapanese hanno votato 83.484 elettori in comuni al voto per le amministrative; Marsala pesava più degli altri sul risultato [4]. Le amministrative del 2026 si sono tenute il 24-25 maggio con ballottaggi il 7-8 giugno [5]; in provincia hanno votato tra gli altri Marsala, Campobello di Mazara e Gibellina [6]. In Sicilia il sindaco è eletto al primo turno oltre il 40% [6].
5. Pesi demografici (ISTAT 2026, studi [SO §8], [EB §15]): Marsala 79.521, Mazara 50.070, Alcamo 44.719, Castelvetrano 29.357; sotto i 2.000 abitanti Vita (1.693), Poggioreale (1.272), Salaparuta (1.548). Il sud-ovest conta 185.102 abitanti (45%), la valle e l'est circa 97.500 (24%).

**Problemi veri**
6. Acqua: dopo la crisi del 2024-2025 il dissalatore di Trapani è stato ripristinato (progetto approvato ad aprile 2025, 100 l/s poi portati verso 200-247 l/s) e il Collegamento tra le dighe Garcia e Arancio è stato annunciato per novembre 2025; l'emergenza è stata dichiarata rientrata a fine 2025, ma a metà 2026 un comitato cittadino denunciava ancora turni lunghi e tariffe alte, e la provincia non ha un unico gestore idrico integrato [7, 8].
7. Incendi: nel 2025 sono bruciati circa 14.000 ettari, il 6% del territorio provinciale, con un picco di circa 10.000 ettari tra Custonaci e San Vito Lo Capo (Monte Cofano); un incendio di circa 83 ettari a Buseto Palizzolo ha portato all'arresto di un operatore forestale [9, 10, 21]; la riserva dello Zingaro ha riaperto l'ingresso nord dopo quasi un anno [11]. Nel giugno 2026 un grosso incendio ha interessato Montagna Grande (Trapani), con indagine su una possibile origine dolosa [12]. Due Canadair con base a Birgi nella campagna 2026: **da verificare**.
8. Ferrovia: la Palermo-Trapani via Milo (che serve Alcamo, Calatafimi, Castelvetrano per Trapani) è stata rinviata al 2028 per tombini d'epoca e condotte non mappate; nel frattempo bus sostitutivi con lamentele dei pendolari [13]. La tratta Marsala-Trapani ha ripreso a circolare il 1° giugno 2025 [14].
9. Strade provinciali: un programma di circa 4,5 milioni di euro per rifare quattro strade provinciali principali (tra cui SP 21, SP 7, SP 58, SP 52) [15]; nel settembre 2026 un decreto regionale proroga al 31 dicembre i lavori di sicurezza sulla SP 59 del Belìce Destro a Poggioreale [16]; una frana a febbraio 2026 ha chiuso la SS 113 verso Trapani presso Piraino (fuori provincia) [17].
10. Turismo: la provincia ha superato 3 milioni di presenze (3.245.000 nel 2024), luglio e agosto pesano il 38% (studio AE §1.3); a Macari-Castelluzzo il progetto di lido e parcheggi ha acceso lo scontro tra tutela e decongestione di San Vito Lo Capo, con la Regione che nel dicembre 2025 ha chiesto un riesame [18]; lo Zingaro costa 5 € e apre dalle 7 alle 19 [11].
11. Spopolamento: la Sicilia ha perso 9.969 abitanti nel 2024 (-0,2%) [19]; Poggioreale è descritto da cronache locali come un caso di sfida contro l'abbandono dei piccoli borghi, Salaparuta come un paese in calo lento ma costante [20]. I numeri per comune per il 2025 non sono stati verificati: **da verificare** con i bilanci demografici ISTAT.
12. Il terremoto del Belìce (gennaio 1968) ha distrutto Gibellina, Poggioreale, Salaparuta e Montevago; i paesi sono stati ricostruiti altrove (studio EB §2). Gibellina è capitale italiana dell'arte contemporanea 2026 (studio EB §10).

**Cultura e vita**
13. Ogni comune ha un patrono con la sua data (tabelle in [SO §8] e [EB §15]): per esempio Madonna della Cava a Marsala (19 gennaio), San Vito a Mazara/Campobello/Partanna/Vita (15 giugno), San Giovanni a Castelvetrano (24 giugno), Madonna dei Miracoli ad Alcamo (21 giugno), Madonna del Soccorso a Castellammare (21 agosto), San Rocco a Gibellina (16 agosto), San Nicola a Salemi (6 dicembre), San Fortunato a Pantelleria (16 ottobre).
14. Il dialetto: la provincia è nell'area del trapanese occidentale, vicino al palermitano, con parlate diverse a Pantelleria e in alcune comunità (studio AE §1.2); le differenze tra i paesi **non sono descritte da fonti affidabili**: da verificare con parlanti.
15. Strumenti locali: per tutti i comuni esistono pagine di aggiornamento con colonne di cronaca, radio e giornali locali veri; **nel gioco si usano solo testate inventate** (da controllare che i nomi proposti non esistano) per non confondere cronaca vera e satira.

---

## 4. Le dinamiche proposte

Ordine: dalle più costruibili e di più valore alle più ambiziose. Legenda: **V** = cosa vede e fa il giocatore; **P** = come si comportano il paese e la gente; **R** = regole e dati; **T** = come si prova senza il gioco (test su classi «piano» pure e anteprime disegnate); **A** = immagini e suoni (modelli in Blockbench, texture disegnate in Python, suoni sintetizzati: nessun asset scaricato); **S** = sistemi su cui si appoggia.

### A. Fondamenta in dati

**[PV-1] Il profilo del comune (`ComuneProfilo`)**
V: ogni pagina dell'app Provincia ha una testata viva: abitanti, quota, patrono con la data nel ciclo, «oggi qui», problema in corso (acqua, fuoco, strada, cantiere), sindaco inventato. Il riquadro del luogo dice il comune giusto ovunque.
P: tutto ciò che segue legge lo stesso profilo, così nessun paese ha regole sue scritte nel codice.
R: un file `data/trapani_mafia/comuni/<id>.json` per ciascuno dei 25 comuni: nome, codice ISTAT, abitanti, superficie, quota del centro, taglia dell'area (vedi PV-2), patrono e giorno nel ciclo (tabelle di [SO §8], [EB §15], [AE]), stile urbano (PV-4), filiere (PV-14), problemi attivi con pesi, associazioni (PV-21), testata locale (PV-9), orari delle linee (PV-6), collegamenti. Fonti per ogni numero e data della verifica. Il file di Trapani è generato dai dati che esistono già.
T: `ComuniProfiliTest`: 25 file, id unici, somma abitanti 410.602 ± arrotondamenti, giorno di festa tra 0 e 27, nessun nome proprio di persona o marca (stesso controllo di `ContenutiTest`), ogni comune ha almeno una fonte.
A: nessuna; solo le miniature della cartolina già esistente.
S: viaggi (`Provincia`), core (HUD del luogo), civic, economy.

**[PV-2] Tre taglie di area generata**
V: arrivando in un paese si cammina davvero: nel grande (Marsala, Mazara, Alcamo, Castelvetrano) centro e quartieri, nel medio il centro storico e le vie principali, nel piccolo il borgo con la piazza e il contorno di campagna.
P: la gente c'è in proporzione al censimento del comune (non un mondo vuoto): 1 cittadino generato ogni 25-30 abitanti reali nei grandi, 1 ogni 8-10 nei piccoli, per non svuotare i borghi.
R: classe `AreaComunePlan` che dato il profilo calcola il rettangolo da generare (centro, bordo, strade d'accesso), un budget di blocchi e di entità e i punti di arrivo; i tre livelli: **A** centro e corone OSM (fino a ~6×4 km), **B** centro storico con 1 km di margine, **C** borgo con piazza e 500 m. Ordine di generazione proposto: Marsala e Mazara (A), Alcamo e Castelvetrano (A), poi Castellammare, Erice vecchia, Salemi, Gibellina e Santa Ninfa (B), infine i piccoli (C). Misure di tempo e memoria a ogni passo (come già chiede la fase 12).
T: test sul budget (nessuna area oltre il limite), sulle coordinate (i punti di arrivo cadono su strada), anteprima PNG dell'impronta con edifici, strade e confini per ogni comune.
A: texture di bordo (campagna: vigne, ulivi, serre, pale eoliche) disegnate in Python.
S: world, viaggi, residents (censimento per comune).

**[PV-3] Le porte del paese e il cartello giusto**
V: all'ingresso di ogni comune il cartello del nome con lo stemma di fantasia (non quello vero), il limite di 50, il cartello «Comune di» con il numero dei residenti, e il cambio di tono dei passanti.
P: le persone salutano in modo diverso se si arriva a piedi o in auto; le strade cambiano manto (basole, asfalto rattoppato, sterrato).
R: `PortaComune` in dati: coordinate dall'incrocio di confine OSM, tipo di cartello, limite, eventuale ZTL e orari (San Vito, Erice, Mazara, Marsala, Castellammare: da verificare comune per comune).
T: test sulle porte (ogni strada che esce dall'area A/B/C ne ha una), anteprima con i cartelli.
A: cartelli in Blockbench a 3 varianti (blu urbano, marrone turistico, bianco di confine), suono del cambio di fondo stradale.
S: core, vehicles, civic.

**[PV-4] Il manuale degli stili urbani**
V: Marsala è barocca e chiara con corso largo e cantine sul mare; Mazara ha il porto-canale e la Kasbah di vicoli stretti con ceramiche; Erice è di pietra grigia e nebbia con vicoli in salita; Salemi ha il castello e le case dei quartieri alti; Gibellina Nuova è fatta di grandi piazze, sculture e architetture d'autore; Santa Ninfa ha la pianta radiale; Poggioreale vecchia sono ruderi in silenzio; Pantelleria dammusi neri di pietra lavica con la cupola.
P: la gente si muove nello stile: nei paesi di collina scale e gradoni, nei paesi di piana piazze e viali.
R: `StileUrbano` in dati: tipo di pianta (ortogonale, radiale, a spina, vicoli), materiali e palette, tetto, altezze tipiche, altezza di soglia dei marciapiedi, larghezza media delle strade, decorazioni (balconi in ferro battuto, maioliche, archi), regole di riempimento per i lotti senza edificio in OSM. Riempimento procedurale sempre dichiarato (come chiede la fase 1).
T: test sul rispetto delle larghezze (le strade stanno nei limiti dello stile), anteprima a mosaico di 6 facciate per stile (disegnata senza il gioco).
A: modelli di facciata, balcone, portone e abbaino in Blockbench per stile; palette di intonaci e pietre dipinte in Python; nessun asset scaricato.
S: world, arredi, la fase 14 (fedeltà visiva) e 15.

**[PV-5] Le strade come sono (profili stradali)**
V: nei paesi piccoli le vie sono strette e tortuose, con scalinate; le provinciali hanno curve, banchina, ciottoli e rattoppi; in centro le basole di pietra.
P: i veicoli rallentano nei vicoli, il traffico si ferma quando passa il trattore o il gregge; con la pioggia le strade di campagna si allagano nei punti bassi.
R: `ProfiloStradale` (larghezza, fondo, pendenza massima, illuminazione, limite, manutenzione 0-100). La manutenzione scende nel tempo e risale con i cantieri (PV-7). Una strada con manutenzione sotto 30 ha buche che rallentano.
T: test del grafo stradale (nessun vicolo percorribile da un'auto ha larghezza < 2,6 m), anteprima di sezione stradale.
A: texture di asfalto rattoppato, basole, sterrato; suono di ruote su basole.
S: vehicles, core, economy (spese del Comune).

### B. Come ci si sposta

**[PV-6] Le corriere con orario vero e i pendolari**
V: alle fermate dei paesi il cartello con gli orari, una corriera (di una compagnia inventata) che arriva davvero; a Trapani la mattina presto la gente scende dalle corriere dai paesi e la sera risale.
P: ogni comune ha una linea con 3-6 corse al giorno nei feriali, meno nei festivi, nessuna nelle ore centrali dell'estate per alcune linee (come avviene in molte aree interne: da verificare i dati veri); gli studenti e i lavoratori dei paesi riempiono le prime corse; d'inverno meno gente, d'estate più turisti.
R: `PendolariPlan`: matrice origine/destinazione tra i 25 comuni (valori ricavati dai flussi di lavoro e studio ISTAT: da verificare), `LineaProvinciale` (comuni toccati, durata, orari feriali/festivi/estivi), flusso in ore di punta; i cittadini che fanno il pendolare escono dalla simulazione locale e rientrano alla sera.
T: test dell'orario (nessuna corsa senza ritorno, coincidenze), simulazione dei flussi su 28 giorni con totali bilanciati, tabella di anteprima delle linee.
A: modello della corriera di linea (una sola carrozzeria, colori della compagnia inventata), annuncio di fermata in siciliano, suono del motore a freddo.
S: viaggi (`Provincia`, corriere), vehicles, residents, economy.

**[PV-7] Il bollettino della viabilità**
V: sull'app Provincia e sulla radio, «Strade»: frane, restringimenti, cantieri e deviazioni sulle provinciali e sulle statali, con data di fine lavori (spesso rinviata).
P: ogni inverno qualche tratto si chiude; i lavori sulle provinciali durano più del previsto; la gente maledice la deviazione e arriva in ritardo.
R: `BollettinoViabilita`: stato per tratto (aperto, a senso alternato, chiuso), cause (frana, lavori, allagamento), data prevista e data reale, penali di tempo per il giocatore e i veicoli; ispirata a casi veri come le provinciali in programma di rifacimento e il cantiere della SP 59 a Poggioreale [15, 16]. Non si nominano tratti veri chiusi in tempo reale: i casi sono di fantasia.
T: test degli stati (nessuna deviazione che passa da un tratto chiuso), anteprima del grafo con i tratti evidenziati.
A: cartelli di cantiere e di «strada interrotta», semaforo mobile, suono di martello pneumatico e di ruspa.
S: vehicles, news (Gazzetta), civic (app Comune).

**[PV-8] La ferrovia che manca e i bus sostitutivi**
V: la stazione di un paese con il binario, il cartello «Servizio sostitutivo con autobus» e un orario che slitta; i pendolari discutono alla fermata.
P: finché la linea via Milo è chiusa, gli autobus sostitutivi partono dalle stazioni e a volte sono in ritardo o saltano [13]; a lavori finiti (data di gioco scelta dal proprietario, la realtà è il 2028) il treno ricompare con una festa.
R: `LineaFerroviaria` con stato (attiva, sostituita, in riapertura) e un contatore di giorni; l'evento di riapertura nel ciclo.
T: test degli stati e dell'orario, anteprima della linea con le fermate.
A: modello del treno regionale già presente (variante), suono del fischio e dell'annuncio.
S: viaggi (`TrenoEntity`), events.

**[PV-9] Le corse sul mare dei paesi di costa e delle isole**
V: dai porti di Castellammare, San Vito, Marsala, Mazara, Favignana e Pantelleria partono battelli e pescherecci; il mare cambia l'orario.
P: col maestrale le corse saltano e l'isola resta senza giornali e pane fresco per un giorno.
R: `CollegamentoMarittimo` (porto, durata, giorni, soglia di vento), con isole che consumano scorte.
T: test sul vento che cancella le corse, anteprima con le linee e i porti.
A: modello di traghetto e aliscafo già in fase 9, varianti di colore.
S: `CityWeather`, viaggi, shops.

### C. Vita civica inventata

**[PV-10] Sindaco, giunta e consiglio inventati per ogni comune**
V: nell'app Comune di ciascun paese il nome del sindaco (inventato), la foto stilizzata, la giunta con le deleghe (lavori pubblici, turismo, ambiente, bilancio), le sedute del consiglio con ordine del giorno.
P: ogni sindaco ha uno stile (il costruttore, la maestra in pensione, il giovane laureato tornato) e un programma che si legge nelle notizie; litiga con i vicini per i confini, i fondi, le strade.
R: generatore deterministico: seme = id del comune + anno; 12-24 consiglieri (numero legale: da verificare per fascia di abitanti), liste civiche inventate senza riferimenti a partiti veri, maggioranza e opposizione. Nessun nome corrisponde a un amministratore reale (controllo con la lista di blocco già usata per i boss, estesa agli amministratori noti dei comuni, tenuta come impronta).
T: test sul generatore (stesso seme = stessa giunta; nessun nome tra le impronte), anteprima della scheda in PNG.
A: ritratti stilizzati disegnati in Python, fascia tricolore (modello Blockbench), campanella dell'aula.
S: civic, personaggi, dialogue.

**[PV-11] Le elezioni comunali nel ciclo**
V: ogni 5 cicli (cadenza di gioco; in realtà ogni 5 anni) una campagna elettorale con manifesti, comizi in piazza, bandierine; il giocatore se è residente vota e può candidarsi come consigliere di una lista civica.
P: affissioni, auto con altoparlante, litigi al bar; con il 40% si vince al primo turno, altrimenti ballottaggio due settimane dopo [5, 6]; spoglio la notte con la piazza piena.
R: `ElezioniComunaliPlan`: liste, programmi (da una lista di temi legati ai problemi del paese: acqua, rifiuti, strade, lavoro), affluenza (più bassa nei paesi con spopolamento), regole di Sicilia (soglia del 40%). Nessun modo di comprare voti; il voto di scambio compare solo come reato scoperto e processato (già in roadmap, fase 12).
T: test della soglia (40% e ballottaggio), della conta, della legge del seme, anteprima con la scheda elettorale.
A: manifesti elettorali disegnati con slogan inventati, urne, suono di megafono e di campane per i risultati.
S: civic, justice, news, phone.

**[PV-12] Il Libero Consorzio: assemblea e presidente**
V: nell'app Provincia, «Libero Consorzio»: l'assemblea dei 25 sindaci, il presidente inventato, le competenze (strade provinciali, scuole superiori: da verificare), le delibere (bando per il rifacimento di una provinciale).
P: il presidente è eletto dai sindaci e consiglieri con voto ponderato; le decisioni sulle strade provinciali pesano sul bollettino viabilità (PV-7).
R: `ConsorzioPlan`: voto di secondo livello (pesi per fasce di abitanti: da verificare), 12 consiglieri [3]; bilancio con tre voci (strade, scuole, ambiente).
T: test del voto ponderato e del bilancio, anteprima del grafico dei seggi.
A: sala dell'assemblea (Blockbench), bandiera del Consorzio inventata.
S: civic, economy.

**[PV-13] I giornali e le radio di zona**
V: sei testate inventate (per esempio per la costa nord, il Belìce, il Golfo, il Mazarese, il Marsalese, le isole) con titoli diversi, e una radio locale che dà il bollettino delle strade, la musica e gli avvisi.
P: ogni testata ha il suo tono; la stessa notizia compare in modi diversi; le notizie del paese sono generate dallo stato (acqua, strade, elezioni, feste, sport).
R: `TestataPlan`: testata, comuni coperti, rubrica; i titoli nascono da modelli con variabili; nessun nome reale né testata reale (verifica manuale prima di scegliere i nomi); in ogni testata una rubrica «Rispondono i cittadini».
T: test dei modelli di titolo (nessuna variabile vuota), anteprima della prima pagina.
A: testate disegnate in Python (caratteri a mano), jingle radio sintetizzato.
S: news (Gazzetta), phone, dialogue.

### D. I problemi veri, giocabili

**[PV-14] L'acqua: turni, serbatoi, autobotti**
V: in certi giorni l'acqua non arriva; i cittadini riempiono taniche alla fontana, un'autobotte gira per le vie, la giunta annuncia il turno; il giocatore può consegnare acqua come lavoro o fare il volontario della Protezione civile.
P: ogni comune ha una pressione dell'acqua (0-100) legata al dissalatore, alle dighe e alla stagione; sotto 40 scattano turni (3 giorni su 7), sotto 20 le autobotti; le scuole e l'ospedale hanno priorità [6, 7, 8].
R: `IdricoPlan`: riserve provinciali (dighe e dissalatore come fonti con portata), distribuzione per comune, perdite di rete, tariffe; eventi: guasto, siccità, nuova condotta; mai un giocatore che avvelena l'acqua (nessuna azione di danno).
T: test di bilancio (somma dei prelievi ≤ portate), scenario siccità su 28 cicli, anteprima con il grafico delle pressioni.
A: modelli di autobotte, serbatoio sul tetto, fontanella; suono di tubature che brontolano e dell'acqua che torna.
S: economy, civic, vehicles (autobotte), news.

**[PV-15] La stagione degli incendi (dal lato della prevenzione e del soccorso)**
V: d'estate l'aria di sirocco, le cartine dell'allerta, il fumo in lontananza, un elicottero e un aereo anticendio che passano; il giocatore può aiutare i volontari AIB a tenere puliti i margini, dare l'allarme, ospitare gli sfollati, portare viveri.
P: la riserva e i boschi sono a rischio nei giorni caldi e ventosi; i paesi vicini evacuano, le scuole chiudono, le strade si chiudono [9, 10, 21]; dopo, il paesaggio è nero e il turismo cala.
R: `RischioIncendioPlan`: indice per comune (vento, temperatura, secco), avvisi, risposta: squadre AIB, antincendio aereo, rifugi; incendi **solo per eventi del mondo, mai per azione del giocatore** (nessuna meccanica per appiccare); i colpevoli sono personaggi inventati e il caso va nella bacheca delle indagini.
T: test dell'indice e della soglia, simulazione di 28 cicli estivi, anteprima con la mappa di rischio.
A: effetti di fumo e cenere (particelle), cielo arancio, suono di elicottero sintetizzato.
S: `CityWeather`, events, justice/investigation, news. Si collega allo studio dei Vigili del fuoco del proprietario.

**[PV-16] Lo spopolamento si vede**
V: nei piccoli paesi finestre chiuse, negozi con la saracinesca abbassata, scuola con una sola pluriclasse, panchine piene di anziani, pochi giovani; i giovani partono dopo il diploma e tornano ad agosto.
P: ogni anno-ciclo una quota di famiglie parte; i residenti lo dicono nelle battute; le case vuote si degradano.
R: `DemografiaPlan`: saldo naturale e migratorio per comune, quote di case chiuse; inventari dei servizi (scuola, farmacia, sportello bancario, ufficio postale) che chiudono quando scendono sotto una soglia; tutto ricavato da dati ISTAT (da verificare per comune) e senza giudizi sulle persone [19, 20].
T: test sulle dinamiche (la popolazione resta ≥ 0, la somma tra comuni cambia solo con le nascite e le migrazioni), anteprima del grafico per comune.
A: persiane chiuse e saracinesche in Blockbench, texture di intonaco scrostato.
S: residents, realestate, economy.

**[PV-17] Rinascere: case a 1 euro, nuovi abitanti e smart working**
V: i paesi che offrono case simboliche, i nuovi arrivati (famiglie straniere, professionisti da fuori), la scuola che riapre una classe; il giocatore può ristrutturare una casa vecchia e trasferirsi.
P: i vicini all'inizio diffidano, poi invitano a cena se si rispettano le regole del posto.
R: `RinascitaPlan`: bandi del Comune, obblighi di ristrutturazione entro N cicli, effetti su abitanti e negozi; estende l'idea 32 di [EB].
T: test dei vincoli (una casa non ristrutturata torna al Comune), anteprima di una casa «prima e dopo».
A: modelli «prima/dopo» (case diroccate e restaurate) in Blockbench.
S: realestate, economy, residents.

**[PV-18] Il turismo sotto pressione**
V: in luglio e agosto le strade verso San Vito, Scopello, Marsala e le Egadi si riempiono, i parcheggi si esauriscono, le navette fanno la fila, le spiagge sono affollate; in inverno i paesi si svuotano.
P: la gente del posto si lamenta e al tempo stesso vive di questo; i prezzi salgono, il Comune decide ZTL, navette, numero di accessi [10, 18].
R: `PressioneTuristicaPlan`: affluenza per comune e giorno (dati provinciali: luglio-agosto 38% dell'anno), capacità dei parcheggi e delle spiagge, soglie di ordinanza; il giocatore può guidare una navetta, fare la guida, affittare un ombrellone.
T: test delle soglie e dei costi, anteprima della curva annuale.
A: modelli di ombrellone, navetta, cartello ZTL; suono di folla e cicale.
S: viaggi, economy, vehicles.

### E. Lavoro, cibo, stagioni

**[PV-19] Il calendario dei raccolti e la `Filiera`**
V: ogni comune ha le sue stagioni: la vendemmia, la raccolta delle olive, il sale, il pescato, i capperi, il marmo, i meloni gialli, l'aglio rosso, il casaro; il giocatore può lavorare in una fase e vederne il prodotto nel negozio.
P: ogni stagione porta lavoro stagionale, i bar di mattina sono pieni di braccianti, i camion partono, le feste ringraziano.
R: una classe `Filiera` con fasi (produzione, trasformazione, vendita), stagione, prezzi che seguono il mercato, rendimento che dipende dal tempo; si caricano in dati le filiere già individuate negli studi (vino, olio, pesce d'altura, sale, marmo, aglio, melone, capperi, formaggio) senza scrivere codice nuovo per ognuna.
T: test sul bilancio (nessuna filiera guadagna dal nulla), anteprima della tabella mensile.
A: modelli degli attrezzi (cassette, torchi, reti), suoni di raccolta e di frantoio.
S: food, economy, mestieri.

**[PV-20] La cantina sociale e la vendemmia**
V: ad agosto-settembre l'uva arriva alla cantina in camion e carretti; si pesa, si registra il grado; il giocatore può raccogliere l'uva, guidare il trattore, lavorare al banco di conferimento.
P: la cantina è un luogo dove il paese si incontra; i prezzi dell'uva fanno discutere.
R: `CantinaPlan`: conferimenti, grado zuccherino, prezzo; nessuna meccanica di consumo di alcol (si lavora, si impara, si degusta solo in forma descrittiva).
T: test su prezzi e gradi, anteprima di una bolletta di conferimento.
A: modelli di bilancia, tino, trattore; suono di pigiatura e di motori.
S: Filiera (PV-19), vehicles.

**[PV-21] Il frantoio e l'olio**
V: d'autunno le olive, i frantoi aperti di notte, l'olio nuovo sul pane; il giocatore può raccogliere, portare le olive e ritirare l'olio.
P: le famiglie fanno l'olio per l'anno; i paesi con l'olio DOP (Nocellara) festeggiano.
R: `FrantoioPlan`: resa, qualità, scorta; storie sul fondo confiscato già previste (campo di volontariato) si legano qui.
T: test delle rese, anteprima di una bottiglia con l'etichetta di fantasia.
A: macina in Blockbench, odore sintetizzato nei messaggi, suono del frantoio.
S: Filiera, ConfiscationPlanner.

**[PV-22] Il mercato del pesce e la barca di Mazara**
V: all'alba al porto-canale le barche scaricano; l'asta del pesce con banditore inventato; i pescatori che tornano dopo settimane in mare.
P: la flotta è la più numerosa della zona (numeri da verificare), con equipaggi misti; il prezzo del gasolio e il fermo cambiano i giorni di lavoro [SO §4].
R: `AstaPescePlan`: pezzatura, prezzo, quote; giorni di fermo; il giocatore può comprare all'asta o aiutare allo scarico.
T: test dell'asta (prezzo non negativo, scorte coerenti), anteprima del bollettino del mercato.
A: cassette, bilance, banditore (sintesi), suono dei gabbiani e delle reti.
S: FishingFleet, shops, economy.

**[PV-23] Il marmo e le cave**
V: a Custonaci le cave, i blocchi tagliati, i camion con il marmo, la bottega del marmista; l'export in difficoltà è una notizia di cronaca.
P: gli operai lavorano con caschi e protezioni; i prezzi del marmo seguono la domanda estera in calo [AE §1.3].
R: `MarmoPlan`: lotti, rese, prezzi; sicurezza sul lavoro come regola (se il giocatore ignora le protezioni, l'ispettore multa).
T: test sul bilancio, anteprima di un blocco con le sue venature disegnate in Python.
A: texture di marmo, modelli della segatrice a filo e dell'escavatore.
S: Filiera, justice (ispettori del lavoro).

**[PV-24] Il mercato settimanale**
V: un giorno a settimana in ogni paese medio-grande le bancarelle in piazza: frutta, abbigliamento, ferramenta, pesce.
P: i venditori ambulanti girano tra i paesi in un calendario fisso; il paese si anima.
R: `MercatoSettimanalePlan` per comune con giorno (da verificare per ogni comune), bancarelle con prodotti in dati; il giocatore può affittare un posto e vendere.
T: test del calendario (nessun ambulante in due posti nello stesso giorno), anteprima del banchetto.
A: banchi e tende in Blockbench, abbanniate di mercato sintetizzate.
S: shops, economy, personaggi.

### F. Feste, associazioni, comunità

**[PV-25] La festa patronale come modello (`FestaPatronale`)**
V: per ogni paese la sua festa: luminarie, bancarelle, processione con la banda, messa, fuochi finali; ogni comune con un patrono, una data e un carattere.
P: la comunità prepara per settimane; le associazioni gestiscono la festa; il Comune e la parrocchia collaborano.
R: un solo `FestaPatronale` in dati: data nel ciclo, percorso, ceti o portatori, tipo (processione, corteo storico, sagra), con i 25 patroni (tabelle in [SO §8], [EB §15]); regole di rispetto (nessuna missione durante i riti).
T: test dei calendari (nessun giorno senza festa in un comune grande), anteprima del percorso su mappa.
A: luminarie e bancarelle in Blockbench, suoni di banda e campane sintetizzati.
S: `ProcessionDirector`, events, residents.

**[PV-26] La banda, la pro loco, la confraternita, la squadra: le associazioni del paese**
V: ogni paese ha cinque o sei associazioni inventate (banda musicale, pro loco, confraternita, squadra di calcio dilettantistica, comitato di quartiere, club anziani); il giocatore può iscriversi, dare una mano, ricevere inviti.
P: ogni associazione ha un luogo di riunione, un calendario e un presidente inventato; la domenica la banda prova, la sera la squadra si allena.
R: `AssociazionePlan` in dati, nomi inventati; volontariato che dà relazioni, mai denaro (come nelle regole delle fasi 10 e 16).
T: test sui nomi (nessun nome reale di associazioni), anteprima della scheda.
A: strumenti della banda, bandiere, sedi.
S: civic, residents, personaggi.

**[PV-27] Le sagre e i festival come eventi del paese**
V: sagre del cibo, serate di musica, festival, fiere (Cous Cous Fest già in fase 12) in ogni stagione.
P: le strade si chiudono, i turisti arrivano, i commercianti guadagnano.
R: calendario in dati per ogni comune; capienza e traffico (PV-6 e PV-18).
T: test del calendario e delle capienze.
A: palchi, stand e luci.
S: events, viaggi.

**[PV-28] I derby dei paesi**
V: partite tra squadre di paesi vicini, i cori, le rivalità benevole sui campanili.
P: il lunedì al bar si discute; i risultati vanno sulla radio.
R: campionato inventato con squadre di fantasia (come la Granata Falce), regole di calendario; mai rivalità di tifo violento.
T: test sul calendario (andata e ritorno).
A: maglie e stendardi.
S: events, news.

### G. Servizi e vita quotidiana

**[PV-29] La scuola del paese**
V: l'istituto comprensivo, le pluriclassi, il bus scolastico, il dimensionamento (accorpamenti) che minaccia la scuola.
P: quando i bambini sono pochi la classe chiude e i genitori protestano.
R: `ScuolaPlan`: iscritti, aule, soglia di accorpamento (da verificare per la normativa); il consiglio comunale ne discute (PV-32).
T: test sulle soglie.
A: aula e lavagna.
S: residents, civic.

**[PV-30] Il paese senza medico**
V: la guardia medica, l'ambulatorio che apre due giorni a settimana, la farmacia di turno, l'ambulanza che arriva da lontano.
P: i vecchi aspettano; i giovani medici vanno via.
R: `ServiziSaluteCentroPlan`: presenza di medici, turni; coordinamento con lo studio ospedaliero del proprietario.
T: test sui turni.
A: insegne, croce verde.
S: civic, phone.

**[PV-31] Lo sportello del Comune di paese**
V: anagrafe, ufficio tecnico, tributi; code e moduli, pratiche (certificato, permesso di costruire, richiesta di occupazione del suolo).
P: l'impiegato conosce tutti; la pratica si ferma per un timbro; alla fine il sindaco firma.
R: `PraticaPlan` con tempi e requisiti, ricavati dai procedimenti veri; nessun consiglio per aggirare le regole.
T: test dei tempi.
A: sportello, timbri, moduli.
S: civic, economy.

**[PV-32] La seduta del consiglio**
V: il giocatore può assistere alla seduta, ascoltare l'ordine del giorno (acqua, strade, scuola), vedere le votazioni.
P: il pubblico commenta, l'opposizione protesta.
R: `SedutaPlan` con ordini del giorno generati dai problemi del paese (PV-14, PV-16, PV-29).
T: test sul quorum e i voti.
A: sala consiliare.
S: civic, dialogue.

**[PV-33] Rifiuti e decoro**
V: il calendario del ritiro, le isole ecologiche, i sacchi in strada quando il servizio salta, lo spazzamento.
P: il paese è pulito o sporco a seconda del servizio; le discariche abusive suscitano denunce.
R: `RifiutiPlan`: giorni e frequenza, impianto, conferimenti; ditta inventata; nessun nome reale.
T: test dei calendari.
A: cassonetti, camion, sacchi.
S: civic, vehicles.

**[PV-34] I corrieri e la merce tra i paesi**
V: furgoni e camion consegnano a negozi e privati; il giocatore può fare il corriere tra comuni (con ditta inventata).
P: orari di consegna, strade chiuse e traffico influiscono sulle consegne; i paesi isolati hanno consegne a giorni alterni.
R: `LogisticaPlan`: nodi (porti, A29, magazzini), tempi per tratta, capacità; ricava i tempi dal grafo stradale.
T: test dei tempi di tratta e dei vincoli.
A: furgone, scatole, etichette generiche.
S: economy, vehicles, jobs.

**[PV-35] La casa nei paesi: prezzi, affitti, seconde case**
V: gli annunci con prezzi diversi per comune; le seconde case chiuse d'inverno e piene d'estate; le case in affitto breve.
P: i residenti si lamentano degli affitti brevi; i proprietari tornano ad agosto.
R: `CasaProvinciaPlan`: fasce di prezzo per comune e per stagione (da verificare con dati ufficiali); si collega al mutuo già in gioco.
T: test sulle fasce.
A: annunci.
S: realestate, economy.

### H. Il mondo più grande

**[PV-36] Le Egadi e Pantelleria: l'isola dipendente dal mare**
V: gli scaffali che si svuotano se la nave non arriva, il medico dell'isola, la farmacia, la scuola con pochi alunni, il ritorno del pane col traghetto.
P: le isole vivono di pesca, turismo e collegamenti; le corse sono cancellate per vento (PV-9).
R: `IsolaPlan`: scorte per prodotto, giorni di autonomia; Pantelleria con acqua dissalata e aeroporto proprio (da verificare).
T: test sulle scorte.
A: scaffali, barche, porto.
S: viaggi, shops, `CityWeather`.

**[PV-37] I porti minori**
V: le banchine di Castellammare, San Vito, Marsala, Mazara, Favignana, Pantelleria con barche e reti.
P: i pescatori riparano le reti; i turisti prendono la barca.
R: `PortoPlan` in dati: banchine, ormeggi, orari, funzioni.
T: test degli ormeggi (nessun incrocio tra barche), anteprima della pianta.
A: barche, reti, boe in Blockbench.
S: world, FishingFleet.

**[PV-38] La strada tra due paesi**
V: da un paese all'altro non c'è un salto: c'è una strada vera con vigne, ulivi, serre, pale eoliche, cartelli, casali, distributori; si può farla in auto o in corriera.
P: pastori, trattori, pedoni, autostoppisti, incidenti.
R: `CorridoioPlan`: tratto di campagna generato lungo le strade di OSM (fascia di 150 m), con tre tipi di paesaggio; livelli di dettaglio e rilievo (si appoggia al DEM della fase 12).
T: test sulla lunghezza dei corridoi e sul budget, anteprima del tratto a mosaico.
A: texture di vigneto e uliveto, modelli di cartello, casale, pala eolica.
S: world, vehicles, viaggi.

**[PV-39] La mappa e l'agenda della provincia sul telefono**
V: un'app che mostra tutta la provincia, i comuni, le linee, il meteo, il traffico, gli eventi, gli avvisi.
P: la gente ti manda inviti per feste e sagre dei paesi.
R: aggrega i dati dei piani precedenti.
T: test di aggregazione.
A: icone e mappa disegnata.
S: phone, news.

**[PV-40] Protezione civile e allerte meteo**
V: allerta gialla, arancione, rossa per piogge e vento; scuole chiuse, strade allagate, sacchi di sabbia.
P: i volontari si mobilitano, il Comune comunica, la radio dà gli avvisi.
R: `AllertaPlan`: soglie, effetti sulle strade e sulle scuole; nessuna simulazione di terremoto; esercitazioni solo informative.
T: test delle soglie.
A: sirene, segnali.
S: `CityWeather`, civic.

**[PV-41] I cantieri del paese**
V: ponteggi, deviazioni, ruspe e operai; l'opera pubblica che va a rilento.
P: la gente commenta, il Comune promette.
R: `CantierePlan`: fasi, ritardi, collaudo; legato agli appalti (la parte criminale resta solo nei casi già presenti con tutele).
T: test sulle fasi.
A: ponteggi, recinzioni, gru.
S: civic, vehicles, investigation.

**[PV-42] I figli lontani in tutta la provincia**
V: ad agosto le targhe straniere, i parenti che tornano da Nord Italia, Germania, Americhe; il paese si riempie.
P: pranzi in famiglia, regali, nostalgia.
R: estende «Figli lontani» ai 24 comuni con quote di emigrati per comune (da verificare).
T: test sulle quote.
A: valigie, auto.
S: residents, events.

**[PV-43] I cittadini che si spostano (`ProvinciaSim`)**
V: lo stesso cittadino compare a Trapani al lavoro e nel suo paese la sera; si trasferisce, si sposa con uno di un altro paese.
P: la popolazione è simulata in forma aggregata per i comuni non caricati e in forma completa dove sta il giocatore.
R: `ProvinciaSim`: stati aggregati dei 25 comuni, passaggio da aggregato a entità reali all'arrivo del giocatore e ritorno.
T: test di coerenza (conservazione del numero di persone), anteprima dei flussi.
A: nessuna.
S: residents, core.

**[PV-44] Il rilievo e il paesaggio di tutta la provincia**
V: le colline del Belìce, i monti di San Vito, il Cofano, le saline, le isole.
P: nebbia sui monti, afa nella piana.
R: DEM con licenza compatibile (scaricato solo con il permesso del proprietario), dimensione alta; estende la fase 12.
T: test sulle altezze.
A: texture del suolo.
S: world.

---

## 5. Rischi e tutele

- **Nomi e persone vere.** Sindaci, assessori, presidenti, parroci, giornalisti: tutti inventati; i nomi generati si confrontano con una lista di impronte (come `NomiBloccati`) che il proprietario aggiorna con gli amministratori noti, senza metterne il nome nel codice. I nomi dei giornali e delle radio sono inventati e vanno cercati sul web prima di fissarli.
- **Mafia e paesi.** Nessuna organizzazione immaginaria in un comune reale; nei paesi la criminalità è solo cronaca e risposta civile, come nelle regole della fase 12; le voci di questo studio non aggiungono nuovi collegamenti paese-organizzazione.
- **Incendi e acqua.** Il giocatore non può appiccare un fuoco né avvelenare l'acqua; gli incendi sono eventi del mondo e il giocatore sta dalla parte del soccorso.
- **Marchi.** Corriere, compagnie, ditte, giornali, associazioni: inventati; nessun marchio in vetrina o sulle bancarelle.
- **Politica reale.** Le liste civiche non devono ricordare partiti reali, né i programmi un amministratore noto; il voto resta senza compravendita.
- **Salute e religione.** Le feste patronali sono trattate con rispetto, senza missioni durante i riti; nessuna parodia dei santi.
- **Dati incerti.** Soglie legali (consiglio, scuola), orari e flussi dei pendolari, numeri dei medici: «da verificare» finché non sono controllati con fonti ufficiali.
- **Prestazioni.** Le aree A (PV-2) sono pesanti: misurare a ogni passo; aree B e C come ripiego; la simulazione aggregata (PV-43) evita di caricare tutto.

---

## 6. Domande per il proprietario

1. Quali comuni costruire per primi e con quale taglia (A, B o C)? La proposta è Marsala, Mazara, Alcamo, Castelvetrano, poi gli altri.
2. Il sindaco inventato di ogni comune deve restare lo stesso per sempre o cambiare con le elezioni del gioco (ogni 5 cicli)?
3. Il giocatore può candidarsi a consigliere comunale? (Proposta: sì, solo in liste civiche inventate.)
4. Le date reali del 2028 per la riapertura della ferrovia via Milo devono diventare date di gioco, oppure restare un evento «quando il proprietario decide»?
5. Quanta cronaca vera sui problemi (incendi del 2025, crisi idrica) vogliamo nel gioco? Proposta: solo come ispirazione generica, senza luoghi e date esatte.
6. Si accetta di scaricare il modello digitale del terreno con licenza compatibile (PV-44), con il tuo permesso?
7. Scelta dei nomi inventati di giornali e radio (sei testate): li scegli tu o propongo io una lista da controllare?

---

## 7. Fase proposta per la roadmap

```markdown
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
```

---

## Fonti (solo come fonti, nessun testo copiato)

1. https://www.tuttitalia.it/sicilia/provincia-di-trapani/
2. https://www.tuttitalia.it/variazioni-amministrative/nuovo-comune-di-misiliscemi/
3. https://livesicilia.it/elezioni-provincia-trapani-quinci-presidente/
4. https://www.lasicilia.it/news/politica/3042249/elezioni-nel-trapanese-83-484-elettori-al-voto-marsala-pesa-sul-risultato-provinciale.html
5. https://regione.sicilia.it/index.php/la-regione-informa/amministrative-sicilia-si-terranno-24-25-maggio-ballottaggi-7-8-giugno
6. https://qds.it/elezioni-comunali-2026-marsala-gibellina-campobello-trapani-sindaci-eletti/
7. https://www.lasicilia.it/news/cronaca/3040598/crisi-idrica-finita-per-i-trapanesi-e-una-provocazione-turni-lunghi-tariffe-alte-e-acqua-sporca.html
8. https://www.regione.sicilia.it/la-regione-informa/crisi-idrica-nel-trapanese-schifani-conclusa-grande-lavoro-squadra
9. https://www.lasicilia.it/news/cronaca/3027206/incendi-2025-14-000-ettari-bruciati-6-della-provincia-potenziata-la-campagna-aib.html
10. https://www.meteoweb.eu/2025/07/incendi-notte-paura-trapanese-rogo-divora-riserva-dello-zingaro-fiamme-spente-mattinata/1001821229/
11. https://www.lasicilia.it/news/cronaca/3038511/la-rinascita-della-riserva-dello-zingaro-riapre-l-ingresso-nord-tornano-accessibili-sentieri-e-calette.html
12. https://tg24.sky.it/cronaca/video/2026/06/15/trapani-fiamme-montagna-grande-1105396
13. https://www.lasicilia.it/news/attualita/3041536/tombini-depoca-e-condotte-non-mappate-fermano-i-lavori-palermotrapani-via-milo-rinviata-al-2028.html
14. https://livesicilia.it/marsala-trapani-tornano-treni-arico-tratta-importante/
15. https://www.lasicilia.it/news/attualita/3006003/trapani-quattro-milioni-e-mezzo-per-rifare-quattro-strade-provinciali-principali.html
16. https://www.regione.sicilia.it/system/files/2026-09/Determina%20n.780%20del%2030-09-2026.pdf
17. https://www.lasicilia.it/news/cronaca/3018303/frana-a-piraino-statale-113-chiusa-verso-trapani-dopo-il-cedimento-della-rete-paramassi.html
18. https://www.balarm.it/news/parcheggi-e-spiagge-attrezzate-nella-baia-di-macari-e-scontro-sul-progetto-che-succede-162371
19. https://www.istat.it/wp-content/uploads/2026/04/Approfondimento-Regionale-Sicilia.pdf
20. https://www.balarm.it/news/quei-paesi-invisibili-nel-cuore-della-sicilia-l-altra-isola-che-sfida-l-abbandono-154425
21. https://www.lasicilia.it/news/cronaca/3017208/trapani-arrestato-un-forestale-la-scorsa-estate-appicco-un-incendio-che-distrusse-83-ettari.html
