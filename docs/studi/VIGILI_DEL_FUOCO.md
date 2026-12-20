# Studio: i Vigili del fuoco di Trapani e tutto il soccorso tecnico urgente (20 dicembre 2026)

Studio di progettazione per «Trapani Mafia». Richiesta del proprietario: «la caserma dei pompieri funzionante con tutti i veicoli, le dinamiche, gli incendi veri da spegnere, i gattini da salvare, gli animali da salvare; che operino sul territorio, che tutta la centrale sia funzionante: qualcosa di completissimo e avanzatissimo».

Convenzioni: i numeri tra parentesi quadre `[n]` rimandano alle fonti in fondo; `[VF-n]` sono le dinamiche proposte; «da verificare» segna quello che non ho potuto confermare; «parametro di gioco» segna un numero inventato dal progetto, non un dato reale. Nessun testo è copiato dalle fonti.

---

## 1. Scopo e confini

**Scopo.** Far vivere in Trapani e nella sua provincia il Corpo nazionale dei Vigili del fuoco: la sede centrale di contrada Milo, i distaccamenti, la sala operativa, i turni, i mezzi, gli incendi (soprattutto quelli di vegetazione dell'estate, che sono il grosso del lavoro), i soccorsi a persone e animali, le indagini sulle cause, la carriera del giocatore, la festa di Santa Barbara. Il giocatore può essere cittadino che chiama, spettatore, volontario, allievo, vigile, capo squadra, operatore di sala operativa.

**Confini.**
- Le altre aree le coprono altri studi: ospedali, 118 ed elisoccorso; forze armate; fuochi d'artificio e petardi di Capodanno; altre emergenze. Qui si fa solo il rimando: dove un intervento passa a loro (un ferito, un'ustionata, un incidente con feriti) c'è un «consegna al 118» e basta.
- Il fuoco del gioco **non distrugge mai la città protetta** (regola fissa, [VF-6]): le fiamme sono un livello visivo e di regole sopra il mondo, non un incendio vero dei blocchi.
- Nessuna istruzione per far del male: le cause di un incendio compaiono solo come **reperti** trovati dagli investigatori, mai come procedura.
- Le persone sono sempre inventate; le istituzioni reali (Corpo nazionale dei Vigili del fuoco, Comando di Trapani, Corpo forestale della Regione Siciliana, Capitaneria di porto) mantengono il nome vero. Nessuna marca: mezzi e attrezzi sono disegni generici inventati. Lo stemma del Corpo non si riproduce: si disegna un'insegna inventata (fiamma stilizzata), con la scritta «Vigili del fuoco».

## 2. Cosa c'è già nella mod (dalla roadmap)

- **Dalla roadmap e dai documenti** non c'è nessun sistema di incendi, caserma, mezzi di soccorso o sala operativa. Esistono solo accenni: la terra confiscata che diventa caserma dei Vigili del fuoco (Fase 12, `ConfiscationPlanner`, studio sud-ovest, caserma di Mazara) e il 112 che manda la pattuglia a chi chiama (v0.11.0).
- **Utilizzabile subito:** il traffico sulla rete reale di OSM con `TrafficDirector`, `PathDriver`, semafori `SignalPlan`, passaggi pedonali, pedoni che si scansano, carro attrezzi; i veicoli (`VehicleEntity`, autobus, taxi); il vento del giorno `CityWeather` (scirocco, maestrale, controra) e la foschia del client; le stagioni e le feste (`events`); gli interni (`InteriorPlan`) e gli arredi/personaggi su misura (fase 15: 54 accessori, gesti); il telefono (app, notifiche, mappa); i cittadini con routine, dialoghi in tre lingue e quartieri; la Polizia Municipale e i presidi (`civic`); giustizia e indagini (`CaseGenerator`, `Court`); economia e Gazzetta; Radio Tramontana e Tele Drepano; le Mura, le saline, il porto e gli aliscafi, le Egadi, Birgi.
- **Da fare altrove nella roadmap e utile a questo studio:** regione generata più grande (Fase 12: senza Erice-Custonaci-San Vito non ci sono Monte Cofano e lo Zingaro), rilievo del terreno, confini dei comuni, caserme dei paesi tra le centrali.

## 3. La realtà

Fatti verificati o con la fonte indicata. Dati del 2024 sono marcati come tali.

**Organizzazione e sedi**
1. Il Comando di Trapani è articolato in cinque distaccamenti permanenti terrestri (Marsala, Alcamo, Castelvetrano, Mazara del Vallo, Pantelleria), due distaccamenti aeroportuali (Birgi e Pantelleria), un nucleo nautico al porto di Trapani, un distaccamento volontario (Salemi), oltre alla sede centrale [1].
2. La sede centrale sta in contrada Rigaletta Milo (Trapani), con un'aula magna e un monumento ai caduti in servizio nel piazzale [2][4]. Posizione esatta nei dati OSM: da verificare.
3. Il comando ha un organico teorico di 412 unità operative [2]. Nel 2024 sono stati formati in provincia 22 corsi professionali interni per 272 unità (oltre il 66% del personale) [2].
4. Esiste dal 24 luglio 2024 un presidio rurale a Custonaci, stagionale, inaugurato dal Corpo e benedetto dal vescovo; copre Custonaci, San Vito Lo Capo, Erice, Valderice e Buseto Palizzolo; si spera di renderlo permanente h24 [4]. Dal gennaio 2025 ospita anche corsi di formazione [5]. Nel 2024 la squadra diurna 8-20 vi ha fatto 121 interventi dal 24 giugno al 13 settembre [2].
5. Le sedi di Pantelleria hanno problemi logistici; sono in cantiere le nuove sedi di Marsala e Custonaci e quella aeroportuale di Birgi [3]. A Mazara una caserma nuova sorgerà su un terreno confiscato in contrada Santa Maria (consegna del 22 gennaio 2026, vedi studio sud-ovest) [14].
6. In estate si aggiungono squadre AIB (antincendio boschivo): nel 2024 quattro per la provincia, tra cui Custonaci e Pantelleria [2].

**Numeri di un anno (2024, 1 gennaio-3 dicembre, provincia)** [2]
7. 7.707 interventi di soccorso tecnico urgente: 1.373 per soccorsi e salvataggi di persone; 2.860 per incendi di vegetazione e sterpaglie; 2.403 per incendi di varia natura; 458 per dissesto statico; 202 per incidenti stradali; 142 per prosciugamenti dopo allagamenti. Sono circa 23 interventi al giorno.
8. Prevenzione incendi: 894 procedure tecnico-amministrative (145 valutazioni di progetto, 272 SCIA, 325 rinnovi, 105 sopralluoghi a campione, 27 verifiche su esposto); 299 servizi di vigilanza antincendio che hanno impegnato oltre 1.060 unità; 31 comunicazioni di notizia di reato; 12 corsi per addetti antincendio con 225 persone formate [2].

**Come arriva la chiamata**
9. In provincia di Trapani il soccorso si attiva chiamando il numero unico 112 [6]. In Sicilia il 112 ha due centrali, a Catania e a Palermo; per la Sicilia occidentale il riferimento è Palermo, ma le fonti giornalistiche si contraddicono: da verificare [17][18]. Il 115 è stato sostituito dal 112 nella maggior parte dei capoluoghi [17].
10. Le sale operative provinciali ricevono le richieste, scelgono le squadre e i mezzi adatti e li fanno partire; in Italia i comandi sono 103, le direzioni regionali 18, il centro operativo nazionale sta al Viminale; sono attivi 24 ore su 24 [7].

**Mezzi e specialità**
11. L'autopompa serbatoio (APS) è il mezzo base: pompa, serbatoio, respiratori, scale, termocamera, esplosimetro; esiste in versione pesante, media e leggera; serve per incendi, incidenti stradali e soccorso a persone [8]. L'autobotte-pompa ha un serbatoio più grande (circa 8.000 litri secondo una presentazione del Corpo, ordine di grandezza) e meno attrezzi [8 e 19, da verificare].
12. Le specialità (SAF speleo-alpino-fluviale, sommozzatori, USAR ricerca sotto le macerie, NBCR, elicotteri, nautici, cinofili) esistono nel Corpo [23]. Quali siano presenti **a Trapani** non l'ho trovato: da verificare. Il nucleo nautico è al porto [1].
13. Gli incendi boschivi si combattono con una flotta mista: Canadair e elicotteri pesanti dello Stato richiesti dalla Sala operativa regionale al Centro operativo aereo unificato; la squadra aerea del Corpo forestale regionale (nel weekend del 29-30 agosto 2026: dieci elicotteri leggeri «Falchi» e un elicottero pesante dell'Arma in convenzione) [9]. Il Servizio 4 del Corpo forestale gestisce la campagna AIB e il lavoro aereo [13]. La Regione usa anche i droni [19].

**Gli incendi della provincia**
14. Nel fine settimana del 29-30 agosto 2026 la Sicilia ha avuto 198 incendi, la maggior parte partiti da terreni incolti, comunali o privati, e poi propagati a boschi o case [9].
15. Luglio 2025: oltre 530 ettari in cenere a Monte Cofano (25 luglio), un altro incendio sul Platamone a Castelluzzo con più di 12 ore di fiamme; case evacuate, nessuna colpita; le riserve di Monte Cofano e dello Zingaro chiuse al pubblico; una notte di fiamme anche allo Zingaro [10][20]. L'origine è indicata dalla stampa come «presumibilmente» dell'uomo: nel gioco non si assegna una causa a un evento reale.
16. Il periodo della campagna AIB 2026 è fissato da un decreto regionale (D.A. n. 63 del 12 marzo 2026): le date non le ho lette; da verificare [15]. Altri comuni siciliani vietano per ordinanza di accendere fuochi e bruciare residui agricoli dal 15 maggio al 31 ottobre: valido come esempio, per Trapani da verificare.
17. La legge 353/2000 vieta di cambiare destinazione alle zone boscate e ai pascoli percorsi dal fuoco per quindici anni, vieta pascolo e caccia per dieci, e impone il catasto comunale delle aree percorse dal fuoco; gli atti di vendita entro quindici anni devono richiamare il vincolo, pena la nullità [11].
18. La Regione ha chiesto ai sindaci di imporre ai proprietari la pulizia dei terreni incolti (scerbatura) [dalla ricerca; la pagina d'origine, «prevenzione incendi: ai sindaci terreni incolti sono pericolo», da verificare per l'anno].

**Indagini**
19. Il Nucleo investigativo antincendi (NIA, istituito nel 2004) studia le cause di incendi ed esplosioni a supporto della polizia giudiziaria; ha linee guida per il sopralluogo giudiziario, per incendi di veicoli, elettrici e boschivi [12]. Il personale del Comando trasmette notizie di reato all'autorità giudiziaria [2].

**Animali**
20. Non esiste una circolare nazionale specifica sul soccorso agli animali, secondo una fonte sindacale; esiste un protocollo tra una associazione per i diritti degli animali e il Dipartimento (19 dicembre 2023) per la formazione sulle tecniche di cattura e il primo soccorso [16]. Gli interventi per animali sono comunque frequenti nelle cronache. Dove e quando in provincia di Trapani: da verificare con il Comando.

**Carriera**
21. L'accesso alla qualifica di vigile avviene per concorso pubblico per titoli ed esami del Dipartimento; un bando del 2026 ne prevede 400 [21, da verificare le date]. Poi corsi per allievi vigili in prova (nel 2024 i corsi 96°-99°) [2]. Gradi (vigile, vigile esperto, vigile coordinatore, capo squadra, capo reparto, ispettori, direttivi): ruoli noti ma qui non confermati da fonte letta: da verificare. Turni: le squadre diurne sono 8-20 [2]; lo schema completo dei turni da verificare.
22. Il 4 dicembre, Santa Barbara, patrona dei Vigili del fuoco (e della Capitaneria): messa in Cattedrale di San Lorenzo con il vescovo, preghiere del vigile e del marinaio, corona di alloro al monumento ai caduti nella sede di contrada Milo alle 11:30, bilancio dell'anno in aula magna con le famiglie e i pensionati [2].
23. Le persone scomparse sono gestite con un piano provinciale della Prefettura (edizione 2023) che coinvolge Vigili del fuoco e altre forze [22].

**Memoria (rimando, non rielaborata qui).** Il 25 gennaio 1968 a Gibellina morirono quattro Vigili del fuoco per una replica del terremoto del Belice (studio est-Belice, già nel repo): la loro memoria va trattata solo nella cerimonia di Santa Barbara e nella Memoria, con le fonti di quello studio.

## 4. Le dinamiche proposte

Ordine: dalle più costruibili e di più valore alle più ambiziose. Ogni voce ha: *Vede e fa* (giocatore), *La città* (persone, orari, numeri), *Regole e dati*, *Prova senza il gioco*, *Immagini e suoni*, *Poggia su*. «Prova» indica le classi di piano pure da provare con JUnit (nome proposto) e le anteprime disegnate senza il gioco. Immagini: modelli in Blockbench, texture disegnate in Python, suoni sintetizzati da zero (nessun file scaricato); i mezzi hanno vernice rossa e scritte generiche, nessuna marca.

### A. La caserma e la chiamata

**[VF-1] La sede centrale di contrada Milo.**
*Vede e fa:* si entra in una caserma completa: rimessa con otto stalli e portoni a libro, piazzale con il monumento ai caduti, aula magna, ufficio del comandante, sala operativa, dormitorio a camere, palestra, cucina e mensa, magazzino dei respiratori, officina, torre di manovra con il tubo per le manovre (si prova con la scala, e un palo di scivolamento solo come pezzo d'arredo storico: in molte caserme moderne non c'è, da verificare).
*La città:* il cancello apre 24 ore; il portiere di giorno (invitati, ragazzi delle scuole), di notte solo il personale. Cambio turno alle 8 e alle 20 (parametro di gioco, ispirato al turno 8-20 [2]): al cambio le squadre si scambiano le consegne, controllano mezzi e bombole, il caffè in cucina. Le sere di gennaio si cena insieme alle 20:30.
*Regole e dati:* un `StationPlan` con stanze, stalli, punti di partenza; una stazione per ogni sede della provincia con gli stessi pezzi in scala diversa. Posizione presa dai dati (POI `amenity=fire_station` se c'è; altrimenti contrada Milo: da verificare) e quella di Mazara come bene confiscato quando il progetto della Fase 12 la fa nascere.
*Prova:* `StationPlanTest`: ogni stalle è accessibile da fuori, ogni stanza ha una porta, la rimessa è larga abbastanza per l'autoscala, non ci sono blocchi dentro gli edifici vicini; anteprima in pianta e prospetti PNG.
*Immagini e suoni:* modelli Blockbench dei portoni, della torre, del monumento ai caduti (stele con lampada e corona, senza nomi reali); texture a righe rosse e grigie in Python; suoni: portone che sale (ronzio sintetizzato), gong di richiamo, ciabatte in corridoio.
*Poggia su:* `world`, `arredi`, `InteriorPlan`, `civic`, `residents`.

**[VF-2] Il 112 e la sala operativa.**
*Vede e fa:* il giocatore che vede un incendio o un incidente chiama dal telefono («112»): risponde una voce che chiede luogo, cosa succede, se ci sono persone; la chiamata si passa alla centrale. Si può anche chiedere un intervento dal cellulare di una persona del posto.
*La città:* il 112 smista tra Vigili del fuoco, sanitari e forze dell'ordine [9][6]; in gioco la chiamata dura 20-40 secondi di gioco; una «chiamata impropria» (scherzo, falso allarme, lite tra vicini) fa perdere tempo e viene registrata: quando un giocatore abusa, il comune lo rimprovera e un vigile in caserma lo racconta.
*Regole e dati:* `EmergencyCall(luogo, tipo, gravità, richiedente, ora)`; tabella tipo→mezzi ([VF-3]); coda con priorità.
*Prova:* `CallTriageTest`: ogni tipo produce i mezzi giusti, due chiamate dallo stesso incendio si fondono, il falso allarme costa meno tempo.
*Immagini e suoni:* app «112» nel telefono con scheda e mappa, voce testuale con pannello di trascrizione; squillo e beep sintetizzati.
*Poggia su:* `phone`, `dialogue`, il 112 già in v0.11.0 per la pattuglia, `civic`.

**[VF-3] La partenza (il piano di uscita).**
*Vede e fa:* suona il gong, le luci della rimessa si accendono, le squadre scendono, i portoni salgono, i mezzi escono con la sirena. Il giocatore può prenderne uno se è in turno, o guardare dalla strada.
*La città:* una squadra dura in genere uscita 1-3 minuti dopo l'allarme in gioco (parametro di gioco); per un incendio di casa partono APS + autoscala + autobotte + capo squadra; per un gatto, un furgone con due vigili; per un incendio di sterpaglie, un fuoristrada AIB + una APS; per un incidente stradale, APS + mezzo soccorso.
*Regole e dati:* `DeparturePlan`: per tipo, mezzi, equipaggi (autista, capo squadra, 2-4 vigili), tempo di uscita, distaccamento più vicino per tempo di percorrenza (`DriveRoute`).
*Prova:* `DeparturePlanTest`: per ogni punto della provincia sempre una sede che arriva, nessun mezzo senza equipaggio, la sede più vicina per tempo è scelta, nessun mezzo impegnato due volte.
*Immagini e suoni:* sirena bitonale sintetizzata (due note alternate) con effetto doppler lato client; campanello e gong; frecce lampeggianti.
*Poggia su:* `vehicles`, `TrafficDirector`, `PathDriver`, `residents`.

**[VF-4] Le uscite sulle strade vere (precedenza ai mezzi di soccorso).**
*Vede e fa:* il mezzo corre sulle strade reali; chi guida davanti rallenta e si accosta, i semafori si spengono per i mezzi, le auto si fermano agli incroci; il giocatore alla guida del mezzo può suonare la sirena.
*La città:* velocità di corsa 40-60 km/h nelle vie strette del centro, 80 sull'extraurbana (parametro di gioco). Con il Corso pieno nei giorni dei Misteri i mezzi usano le vie parallele. Le auto parcheggiate in doppia fila rallentano l'autoscala: un vigile suona e il vicino scende.
*Regole e dati:* `EmergencyRoute` che riusa `DriveRoute` ma con un grafo che ammette le preferenze di emergenza (senso unico in caso di necessità solo a bassa velocità); regola: le auto del traffico spostano la `TrafficLane` entro 40 blocchi dalla sirena.
*Prova:* `EmergencyRouteTest`: i tempi dal centro a Erice, Casa Santa, Marausa, Valderice; nessun percorso attraversa edifici (come `TaxiPathTest`); l'autoscala non entra in vie più strette di 3 blocchi.
*Immagini e suoni:* barra luminosa blu con luci sul tetto, sirena, il clacson che si sente dalle finestre.
*Poggia su:* `vehicles`, `TrafficDirector`, `SignalPlan`, `ParkingSpots`, `CityWeather`.

**[VF-5] La flotta: tutti i mezzi, modelli generici.**
*Vede e fa:* si salgono e si guidano, ciascuno con la sua plancia e i suoi comandi: autopompa serbatoio (leggera, media, pesante) [8]; autobotte-pompa per l'acqua [8]; autoscala; autogru per auto e frane; mezzo soccorso con attrezzi idraulici; mezzo movimento terra/cingolato (come raccontato di crolli, in fase 2); fuoristrada con modulo antincendio per boschi (il mezzo che serve davvero a Custonaci e Pantelleria); pick-up AIB; carro rimorchio con gommone; gommone e mezzo nautico del porto; mezzo comando; furgone cinofili; carro bagagli/illuminazione; mezzo-officina.
*La città:* ogni sede ha la sua dotazione (non tutte hanno l'autoscala; il distaccamento volontario di Salemi ha due mezzi, il presidio rurale di Custonaci solo fuoristrada d'estate [4][1]).
*Regole e dati:* `FleetPlan` per sede: tipo, targa inventata (`VF 100 00` e simili), serbatoio, velocità, peso; manutenzione ([VF-41]).
*Prova:* `FleetPlanTest`: tipi unici, nessuna targa duplicata, ogni sede ha almeno un mezzo, carico d'acqua coerente con il tipo.
*Immagini e suoni:* ogni mezzo un modello Blockbench con cabina, vano, scala, braccio idraulico animato; tre varianti di decoro; nessun logo di costruttori; motore diesel sintetizzato (rumore a bassa frequenza con armoniche), pompa che gira.
*Poggia su:* `vehicles`, `core` (entità), `arredi` (decori).

**[VF-6] Il livello del fuoco: sempre sopra, mai dentro la città protetta.**
*Vede e fa:* la fiamma compare come un livello visivo (particelle, display di fiamma, bagliore) sopra erba secca, macchia, canneti, sterpaglie, rifiuti, cassonetti, alberi e, in modo limitato, sugli interni di scena; mai sui monumenti, le chiese, i beni protetti, la Memoria e le case delle persone. Il terreno bruciato è una «tinta» temporanea (cenere, nero) che torna verde in alcuni giorni di gioco.
*La città:* i cittadini reagiscono: chiamano, si mettono a guardare, spostano le auto, i vicini innaffiano.
*Regole e dati:* `FireGrid`: celle di 2x2 blocchi con combustibile (erba, macchia, bosco, urbano), umidità, pendenza; stati sano / in fiamme / bruciato; maschera dei **luoghi protetti** dalle aree OSM (edifici, chiese, monumenti, saline, Mura). `doFireTick` spento: il fuoco vanilla non si accende mai. Un salvataggio ripristina tutto; nessun blocco viene rimosso (solo un'impronta visiva, che sparisce da sola).
*Prova:* `FireGridTest`: il fuoco non entra in una cella protetta; un incendio è finito in al massimo N minuti di gioco anche senza intervento; nessun blocco del mondo cambia; riavvio uguale a prima.
*Immagini e suoni:* particelle di fiamma e fumo disegnate in Python e animate con gli effetti di particelle di Blockbench (`bbmodel_particle_effect`); crepitio, soffio, schianto di rami sintetizzati con rumore filtrato.
*Poggia su:* `core`, `world`, `CityWeather`, `events`.

**[VF-7] Meteo, siccità e rischio: il bollettino.**
*Vede e fa:* una striscia colorata nel telefono e nell'app Comune: rischio incendi (basso, medio, alto, estremo), con il vento e la siccità del giorno; la radio e la TV lo ripetono.
*La città:* da giugno a settembre il rischio sale; con scirocco (vento da sud-est, caldo) e dopo settimane senza pioggia gli incendi di sterpaglie triplicano (parametro di gioco, in linea con i 2.860 su 7.707 interventi dell'anno [2]); con maestrale (da nord-ovest) il fuoco corre verso sud-est e la gente sulle pendici di Erice ne parla; la pioggia d'autunno lo azzera.
*Regole e dati:* `FireDanger(stagione, pioggia, vento, umidità)` da `CityWeather`; formula semplice e riproducibile; storico di una settimana.
*Prova:* `FireDangerTest`: nessun rischio estremo in inverno, rischio crescente con la siccità, il vento sposta la direzione di propagazione in modo coerente.
*Immagini e suoni:* app con la barra, il cielo arancio dello scirocco già presente; suono di vento più secco.
*Poggia su:* `CityWeather`, `phone`, `events`, `economy` (prezzo dell'acqua alle fattorie).

**[VF-8] Acqua: idranti, cisterne, autobotti e il mare.**
*Vede e fa:* gli idranti su strada (a colonna o a pozzetto) si collegano con le manichette; le autobotti riempiono le APS; per i boschi si usano vasche e il mare con pompe galleggianti dalla riva (Custonaci, Mura, San Giuliano); si può restare a secco.
*La città:* l'autobotte parte in 5 minuti; la pressione cala se troppi idranti aperti sulla stessa linea; il condominio ha le sue colonne.
*Regole e dati:* `WaterPlan`: nodi (idranti, serbatoi, pozzi, riva) e capacità; costo in secondi del rifornimento. La presenza reale degli idranti negli OSM (`emergency=fire_hydrant`): da verificare e, dove manca, si generano ogni 150 blocchi lungo le vie, come con i posti auto.
*Prova:* `WaterPlanTest`: ogni via ha un idrante entro 150 blocchi, nessuno dentro un edificio o sulla carreggiata, il consumo mai negativo.
*Immagini e suoni:* modelli di idrante rosso (colonna e tombino), raccordo, manichette; acqua che sibila, il colpo d'ariete.
*Poggia su:* `world`, `ParkingSpots` (stessa tecnica di posa), `arredi`.

**[VF-9] Manichette, lance e schiuma.**
*Vede e fa:* si stende la manichetta fino al fuoco, si apre l'acqua, si regola il getto (pieno, frazionato, nebbia), si usa la schiuma per liquidi infiammabili (distributore, camion), la polvere per i quadri elettrici. L'acqua spegne l'erba, ma non una friggitrice: sbagliare lo strumento peggiora.
*La città:* ogni classe di fuoco ha una regola (legno, liquidi, gas, elettrico, olio da cucina) spiegata dal capo squadra come in aula.
*Regole e dati:* `ExtinguishRules(classeFuoco, agente) → efficacia`; portata in litri al minuto di gioco; manichetta di 20-60 blocchi, si attorciglia ai bordi.
*Prova:* `ExtinguishRulesTest`: ogni agente ha effetto sulle classi corrette e dannoso sulle sbagliate, la manichetta non attraversa edifici.
*Immagini e suoni:* getto con particelle blu; schiuma bianca; fischio dell'acqua; sibilo.
*Poggia su:* `core`, `economy`, `usi` (oggetti in mano).

**[VF-10] Gli estintori e la cultura dell'antincendio nelle botteghe.**
*Vede e fa:* il giocatore con una bottega deve mettere estintori, cartelli di uscita, porta tagliafuoco: un funzionario passa a controllare; con l'estintore piccolo si spegne un cestino che brucia.
*La città:* ogni attività soggetta ha il suo registro; i rinnovi sono periodici [8]; l'ispettore ne fa 105 a campione l'anno [8].
*Regole e dati:* `ShopFireSafety` con requisiti per tipo (bar, ristorante, negozio, laboratorio); multe in `economy`.
*Prova:* `ShopFireSafetyTest`: ogni tipo ha requisiti, nessun obbligo senza costo, multa limitata.
*Immagini e suoni:* cartello verde di uscita, estintore Blockbench, targhetta di revisione; fischio dell'estintore.
*Poggia su:* `economy`, `realestate`, `food`, `civic`.

### B. Incendi

**[VF-11] Gli incendi di vegetazione e sterpaglie (il grosso dell'anno).**
*Vede e fa:* da maggio a ottobre, un fumo sulla campagna di Paceco, Misiliscemi o Casa Santa; si chiama; la squadra parte; si taglia la fascia d'erba, si bagna, si spegne; qualche volta si deve difendere un capannone.
*La città:* 2.860 interventi di vegetazione su 7.707 in un anno nella provincia [7]: si riflette in gioco con oltre il 37% degli eventi estivi, concentrati nel pomeriggio (14-19) e con scirocco (parametro di gioco). Il proprietario del terreno arriva, guarda, a volte si offende.
*Regole e dati:* `VegetationFireEvent(luogo, estensione, vento)`; propagazione di [VF-6]; durata 5-40 minuti di gioco; costo in minuti per ettaro.
*Prova:* `VegetationFireEventTest`: la distribuzione stagionale somiglia ai dati [2]; nessun fuoco inizia sotto un edificio; ogni fuoco finisce.
*Immagini e suoni:* fumo a colonne, braci che volano; l'aria che sa di bruciato (testo sul telefono).
*Poggia su:* [VF-6], [VF-7], `events`.

**[VF-12] L'incendio boschivo: Erice, Monte Cofano, lo Zingaro (grande evento).**
*Vede e fa:* una giornata con scirocco, tre inneschi, un fronte che sale il pendio; i Vigili del fuoco, il Corpo forestale e i volontari lavorano insieme sotto un direttore delle operazioni di spegnimento (DOS, del Corpo forestale); il giocatore sceglie un ruolo (squadra a terra, autista, osservatore, comunicazioni).
*La città:* una scena come quella del 25 luglio 2025: più di 530 ettari [10]; case evacuate, riserve chiuse; il comune apre una sala; si ferma la strada [10][20]. Il sindaco di un comune vicino va in radio.
*Regole e dati:* `WildfirePlan`: fronti, flusso di vento, pendenza, strada come fascia d'aiuto; le risorse sono limitate: ogni squadra tiene un fronte; se non bastano si chiedono mezzi aerei ([VF-14]); alla fine un bilancio (ettari, case salvate, chilometri di sentiero chiusi).
*Prova:* `WildfirePlanTest`: con vento fisso il fronte avanza verso la direzione giusta, gli aiuti riducono la velocità, nessuna cella protetta brucia, ogni incendio finisce entro un tetto.
*Immagini e suoni:* colonna di fumo che si vede dalla città, bagliore di notte, rombo; per Zingaro/Cofano serve la Fase 12 (regione più grande e rilievo).
*Poggia su:* Fase 12 (viaggi e province), `CityWeather`, `events`.

**[VF-13] Evacuazioni e comunicazioni.**
*Vede e fa:* l'ordine di allontanarsi: la polizia municipale chiude la strada, la gente carica l'auto, i bar tengono aperto, la Radio Tramontana e Tele Drepano danno i punti di raccolta; gli animali domestici si prendono sul sedile.
*La città:* chi non vuole andar via si convince; i vicini aiutano gli anziani; ogni sera al rientro si fa la conta.
*Regole e dati:* `EvacuationPlan(zona, punti, tempo)`; fila di auto; la strada resta aperta alle emergenze.
*Prova:* `EvacuationPlanTest`: la capienza dei punti di raccolta basta, tutti i residenti ricevono l'avviso, nessuno è lasciato senza strada.
*Immagini e suoni:* cartelli di divieto con nastro, autoparlante, cancelli.
*Poggia su:* `civic`, `residents`, `phone`, `vehicles`.

**[VF-14] I mezzi aerei: Canadair, elicotteri, droni.**
*Vede e fa:* in cielo compare un aereo da lancio che pesca al mare e scarica; elicotteri che prendono acqua dalle vasche o dal porto; un drone mostra l'incendio dall'alto con la camera termica.
*La città:* la richiesta passa dalla sala operativa regionale al centro operativo aereo [9]; non ci sono sempre; c'è un limite per giorno; un lancio sbagliato sposta il fuoco.
*Regole e dati:* `AirOpsPlan`: richiesta, tempo di arrivo (parametro di gioco), numero di lanci, efficacia; il giocatore decide dove scaricare.
*Prova:* `AirOpsPlanTest`: il lancio riduce l'intensità nel raggio, il rifornimento è un luogo valido (mare, vasca), nessun aereo atterra sulla città.
*Immagini e suoni:* modelli di aerei bimotori e di elicotteri con il cestello (Blockbench, generici), nuvola d'acqua, ronzio di turbina sintetizzato.
*Poggia su:* voli di Birgi, `events`, `vehicles`.

**[VF-15] Il Corpo forestale e i volontari antincendio.**
*Vede e fa:* compaiono le pattuglie del Corpo forestale della Regione con i loro fuoristrada, i volontari con la tuta gialla (tuta generica), il camioncino con modulo; il giocatore può iscriversi come volontario AIB.
*La città:* ogni estate i volontari fanno corsi; ci sono una trentina di squadre in provincia più quelle di Pantelleria [2: da verificare, il dato era in una notizia non riletta]; le assegnazioni vengono dalla sala operativa regionale [13].
*Regole e dati:* `VolunteerRoster`, abilità, ore di turno, assicurazione simbolica; premi solo di relazione (nessun denaro).
*Prova:* `VolunteerRosterTest`: nessuno oltre le ore massime, turni coperti in luglio e agosto.
*Immagini e suoni:* tute, pettorine, radio portatile; messaggio sul telefono.
*Poggia su:* `civic`, `residents`, `factions` (solo quelle civili).

**[VF-16] Il giorno dopo: danni, vincoli, ricrescita.**
*Vede e fa:* si cammina sul monte nero; si piantano alberi con un'associazione; un cartello dice che la riserva è chiusa; il Comune aggiorna il catasto delle aree percorse dal fuoco.
*La città:* il pascolo e la caccia sono vietati per dieci anni, la destinazione d'uso è bloccata per quindici [11]; le imprese agricole del luogo chiedono aiuti; le attività turistiche (San Vito Lo Capo) perdono prenotazioni.
*Regole e dati:* `BurnedAreaRegistry(particella, data)`; effetti in `economy` e in `realestate` (la compravendita deve richiamare il vincolo [11]); la ricrescita del verde: tre stagioni di gioco.
*Prova:* `BurnedAreaRegistryTest`: i vincoli scadono alle date giuste, nessun terreno edificabile nel registro, la vendita senza richiamo è nulla.
*Immagini e suoni:* texture di terra bruciata e prime gemme, ceneri nel vento.
*Poggia su:* `realestate`, `economy`, `civic`, Fase 12.

**[VF-17] Le cause e l'indagine (solo reperti).**
*Vede e fa:* un investigatore dei Vigili del fuoco apre il sopralluogo; il giocatore (se è in ruolo) fotografa, misura, sistema nastro e numeri, raccoglie testimonianze; il rapporto va alla polizia giudiziaria.
*La città:* il NIA e i vigili con funzione di polizia giudiziaria studiano le cause [12]; nelle statistiche del 2024 ci furono 31 notizie di reato [2]. Le cause possibili sono banali e varie: cortocircuito, motore, cucina dimenticata, sigaretta, un fuoco domestico fuori controllo, un fulmine, una caldaia, e solo in minima parte un atto volontario di una persona inventata (un vandalo, un truffatore dell'assicurazione). Mai legata a un clan.
*Regole e dati:* `FireCauseCase` creato come `CaseGenerator`: tre ipotesi, cinque reperti (punto di partenza, direzione del fumo, residui, testimoni, immagini), la conclusione dell'investigatore con un grado di certezza; se risulta dolo, passa ai tribunali di `justice`.
*Prova:* `FireCauseCaseTest`: ogni caso ha una causa giusta tra le ipotesi, i reperti la mostrano senza dare istruzioni, nessun caso dà il nome di una persona reale o di una organizzazione reale.
*Immagini e suoni:* cartellini numerati, nastro, macchina fotografica, lavagnetta (Blockbench), scatto.
*Poggia su:* `investigation`, `justice`, `Court`, `civic`.

### C. Soccorso e salvataggi

**[VF-18] Gattini, cani, cavalli, serpenti, uccelli: il soccorso agli animali.**
*Vede e fa:* una vecchietta chiama: il gatto non scende dal ciliegio; la scala sale piano, la mano si avvicina, il gatto scappa, poi scende nella gabbietta. Altri casi: gatto nel vano motore di un'auto; cane caduto in un pozzo (si cala un vigile con la corda); cavallo in un fosso (le cinghie e l'autogru); serpente in un garage (si prende con il bastone e si porta in campagna); gabbiano chiuso in un camino; vespe nel solaio (con la tuta); un riccio nella rete.
*La città:* gli interventi su animali sono frequenti nelle cronache ma non sono regolati da una circolare specifica [16]; si dà la precedenza alle persone; di notte con sirena spenta; la proprietaria ringrazia e porta una teglia di cannoli, il veterinario del quartiere visita; il caso finisce sulla Gazzetta («Il gatto di via ... »).
*Regole e dati:* `AnimalRescuePlan(specie, luogo, difficoltà, tempo)`; stato dell'animale (spaventato, ferito, calmo); si fallisce se si fa rumore o si insegue; l'animale non muore nel gioco (decisione del proprietario, domanda 3).
*Prova:* `AnimalRescuePlanTest`: ogni specie ha una tecnica, nessun caso senza via d'uscita, nessuna morte non scelta.
*Immagini e suoni:* modelli di gatto, cane, cavallo, serpente (non velenoso, generico), gabbiano in Blockbench con le animazioni; miagolii, abbaio, nitriti sintetizzati dal nulla (voce filtrata).
*Poggia su:* `personaggi`, `residents`, `dialogue`, `economy`.

**[VF-19] Il veterinario, il gattile, l'adozione.**
*Vede e fa:* l'animale salvato va dal veterinario; se è randagio può andare al rifugio o alla famiglia che lo vuole; il giocatore lo adotta.
*La città:* orari dell'ambulatorio; il costo della visita; la volontaria del gattile; i bambini che chiedono notizie. Chi porta l'animale è ringraziato dal Comune.
*Regole e dati:* `PetAdoptionPlan`, collegato a `realestate` (animali ammessi).
*Prova:* `PetAdoptionPlanTest`: nessun animale resta senza luogo, costi sensati.
*Immagini e suoni:* ambulatorio, gabbiette, cuccia, ciotole.
*Poggia su:* `food`, `economy`, `residents`, `realestate`.

**[VF-20] Incendio di appartamento e di casa.**
*Vede e fa:* si entra con l'autorespiratore (bombola) in una stanza piena di fumo, si cercano le persone, si ventila, si spegne il fuoco di una cucina; si portano fuori i residenti; si fa il giro con il capo squadra.
*La città:* gli incendi di varia natura sono 2.403 in un anno [7]; di solito: cucina, stufa, cortocircuito, fuochi domestici; la gente è sul marciapiede in pigiama; i vicini portano le coperte; l'incendio dura 10-30 minuti.
*Regole e dati:* `HouseFirePlan`: stanze come nodi di un grafo; temperatura, fumo, ossigeno (con lo schema semplice di un fuoco che cresce in una stanza chiusa e **senza** mostrare come si causa); la stanza «di scena» è una copia in `InteriorPlan` e non cambia i blocchi veri dell'edificio.
*Prova:* `HouseFirePlanTest`: ogni stanza è raggiungibile, ogni scena ha una via di fuga, il fumo cresce e cala come previsto, tutti i feriti si possono raggiungere.
*Immagini e suoni:* stanza con fumo nero, luce del casco, respiro dell'autorespiratore sintetizzato, allarmi di fumo, crepitio.
*Poggia su:* `InteriorPlan`, `arredi`, `residents`, `dialogue`.

**[VF-21] Autorespiratore, aria e comunicazione.**
*Vede e fa:* la bombola ha un manometro; il tempo si consuma; all'allarme di fine aria si esce; il capo squadra tiene i tempi con la radio.
*La città:* la sala operativa e le squadre parlano con frasi brevi in italiano (le formule radio sono semplici: «partenza», «sul posto», «rientro»).
*Regole e dati:* `BreathingPlan`: litri, consumo per sforzo, scadenza; parole radio come in `DialogueData`.
*Prova:* `BreathingPlanTest`: mai aria sotto zero senza avviso, uscita garantita.
*Immagini e suoni:* mascherina, quadrante, bombola; respiro, cicalino.
*Poggia su:* `usi`, `dialogue`, `phone`.

**[VF-22] La termocamera e la ricerca delle persone nel fumo.**
*Vede e fa:* l'inquadratura cambia in toni di calore: si vede una persona dietro il fumo o una trave calda nel soffitto.
*La città:* tutti i mezzi grossi ne hanno una [8]; serve per cercare chi non risponde.
*Regole e dati:* `ThermalView(temperatura)` in client; nessun effetto sul mondo.
*Prova:* `ThermalViewTest`: colori monotoni con la temperatura, nessun valore fuori scala.
*Immagini e suoni:* filtro del client; bip.
*Poggia su:* `usi`, rendering.

**[VF-23] L'incidente stradale e le lamiere.**
*Vede e fa:* due auto sulla statale; le lamiere; si mette in sicurezza, si stacca la batteria, si usano divaricatore e cesoia, si tira fuori il ferito per darlo al 118 (altro studio).
*La città:* 202 interventi per incidenti stradali l'anno [7]; il traffico si ferma; la polizia municipale regola; i curiosi filmano e vengono allontanati.
*Regole e dati:* `ExtricationPlan(tipo di urto, pezzi da tagliare, tempo)`; i feriti sono NPC con stato.
*Prova:* `ExtricationPlanTest`: ogni scenario ha un ordine di operazioni valido, il tempo scala con la gravità.
*Immagini e suoni:* attrezzi idraulici animati, vetro, cesoia; lamiera che cede.
*Poggia su:* `vehicles`, `TrafficDirector`, `investigation`, `civic`.

**[VF-24] Auto in fiamme, gas, perdite e distributori.**
*Vede e fa:* un'auto che fuma sotto il Corso; si allontana la gente, si usa schiuma; una perdita di gas in una cucina; una chiamata per fumi sospetti.
*La città:* i condominî evacuano; l'azienda del gas arriva; si apre porta e finestre.
*Regole e dati:* `HazardPlan(tipo, raggio)` con raggio di sicurezza.
*Prova:* `HazardPlanTest`: il raggio di sicurezza non tocca punti di ritrovo, ogni evento si chiude.
*Immagini e suoni:* nastro, mascherine, rilevatore di gas.
*Poggia su:* `world`, `civic`.

**[VF-25] Persone bloccate: ascensori, porte, anziani in casa.**
*Vede e fa:* una signora anziana non apre; i vicini preoccupati; la porta si forza con attenzione; l'ascensore fermo con i bambini.
*La città:* sono parte dei 1.373 soccorsi a persone dell'anno [7]; il giocatore può accompagnare i familiari.
*Regole e dati:* `LockedInPlan`, controlli di benessere.
*Prova:* `LockedInPlanTest`: ogni scenario ha almeno una soluzione non violenta, tempi coerenti.
*Immagini e suoni:* chiavi, scalpello, voce rassicurante.
*Poggia su:* `residents`, `dialogue`.

**[VF-26] Alberi caduti, tegole, maestrale, nubifragi, allagamenti.**
*Vede e fa:* con il maestrale cade un ficus; con la pioggia i sottopassi si allagano; i vigili pompano; mettono in sicurezza le insegne.
*La città:* 142 prosciugamenti l'anno [7]; le giornate di vento sono già in `CityWeather`.
*Regole e dati:* `StormDamagePlan(vento, pioggia)`: danni solo visivi e temporanei, mai persi i blocchi.
*Prova:* `StormDamagePlanTest`: il numero di eventi cresce con il vento, nessun evento sotto soglia.
*Immagini e suoni:* alberi che si piegano, pompe, temporale sintetizzato.
*Poggia su:* `CityWeather`, `arredi`, `events`.

**[VF-27] Dissesto statico e crolli nel centro storico.**
*Vede e fa:* una cornice si stacca; un palazzo vecchio si crepa; i vigili mettono i puntelli, transennano; l'ordinanza del Comune; gli abitanti sgomberati.
*La città:* 458 interventi per dissesto statico l'anno [7]; il centro storico ha molti edifici vecchi; la mappa mostra i palazzi segnalati.
*Regole e dati:* `StructuralWatch(edificio, età, segnale)`; il crollo è sempre evitato o mostrato solo come scena, mai su edifici protetti.
*Prova:* `StructuralWatchTest`: nessun edificio protetto cambia, tutti gli sgomberi hanno alloggio.
*Immagini e suoni:* puntelli in legno e metallo, transenne, nastri.
*Poggia su:* `realestate`, `civic`, Fase 14 (edifici).

**[VF-28] Persone scomparse: cinofili, SAF, elicottero.**
*Vede e fa:* un anziano si perde sul monte; la Prefettura attiva il piano; i cani seguono la traccia; i volontari battono il bosco.
*La città:* il piano provinciale di ricerca esiste dal 2023 [22]; il comune dà i luoghi; la famiglia aspetta.
*Regole e dati:* `SearchPlan(zona, tempo, cani)`; settori di ricerca.
*Prova:* `SearchPlanTest`: ogni settore è coperto, nessuna zona fuori mappa.
*Immagini e suoni:* cane con pettorina, radio, torce.
*Poggia su:* `residents`, `investigation`, `civic`.

**[VF-29] Soccorso in mare e nel porto: il nucleo nautico.**
*Vede e fa:* una barca in difficoltà vicino al porto; il gommone esce; si lavora con la Capitaneria di porto; un sub cerca un oggetto; in estate un bagnante.
*La città:* il nucleo nautico è al porto di Trapani [1]; la Capitaneria è coinvolta; il numero di emergenza in mare (il 1530): da verificare.
*Regole e dati:* `SeaRescuePlan(posizione, mare, vento)`; con il maestrale il mare è proibitivo e gli aliscafi si fermano (già in `CityWeather`).
*Prova:* `SeaRescuePlanTest`: nessuno resta in mare oltre il limite, il gommone non attraversa terra.
*Immagini e suoni:* gommone, ancora, canotto; onde, motore.
*Poggia su:* porto, aliscafi, `vehicles`, `events`.

**[VF-30] L'aeroporto di Birgi e il suo servizio antincendio.**
*Vede e fa:* un mezzo antincendio aeroportuale pronto a bordo pista; un'esercitazione di emergenza con un aereo con il fumo; il giocatore guarda dalla ringhiera o partecipa.
*La città:* Birgi ha un distaccamento aeroportuale [1]; la nuova sede è in cantiere [3]; i voli sono già nella mod.
*Regole e dati:* `AirportRescuePlan`: tempo di intervento sulla pista, scenario.
*Prova:* `AirportRescuePlanTest`: il mezzo raggiunge ogni punto della pista in tempo.
*Immagini e suoni:* mezzo largo con cannone sul tetto; sirena di pista.
*Poggia su:* `VoliTest` (voli), `vehicles`, `events`.

**[VF-31] Pantelleria: le sedi isolate.**
*Vede e fa:* due sedi sull'isola (permanente e aeroportuale) [1]; si arriva con il traghetto; il giorno senza mare cattivo; i rinforzi estivi.
*La città:* le sedi hanno problemi logistici [3]; una squadra AIB c'è d'estate [2]; il vento cancella le corse.
*Regole e dati:* `IslandStationPlan`.
*Prova:* `IslandStationPlanTest`: i rinforzi arrivano solo con le corse in orario.
*Immagini e suoni:* porto, sirena sotto il vulcano.
*Poggia su:* Fase 12 (Pantelleria), `vehicles`.

### D. Territorio e comuni

**[VF-32] I distaccamenti della provincia e i tempi di arrivo.**
*Vede e fa:* una mappa del telefono con le sedi e i tempi: Marsala, Alcamo, Castelvetrano, Mazara, Salemi volontari, Custonaci d'estate [1][4]; la caserma di Mazara nasce da un bene confiscato [14].
*La città:* ogni sede ha la sua area; di notte e in alta stagione i tempi cambiano; una frazione lontana aspetta di più: se ne parla in consiglio.
*Regole e dati:* `ProvinceCoverage`: tempo di percorrenza per comune e frazione; la «copertura» è un numero visibile al sindaco.
*Prova:* `ProvinceCoverageTest`: ogni comune sta entro una soglia da almeno una sede, Custonaci riduce il tempo verso Cofano.
*Immagini e suoni:* mappa colorata, scheda di sede.
*Poggia su:* Fase 12, `civic`.

**[VF-33] Il sindaco, il Consiglio e la richiesta di una caserma.**
*Vede e fa:* il giocatore sindaco (o consigliere) chiede la trasformazione del presidio stagionale in uno h24 [4]; incontri con il prefetto; la terra confiscata da assegnare [14].
*La città:* come a Custonaci e Mazara; i cittadini discutono; la stampa.
*Regole e dati:* `StationRequestPlan`: condizioni (copertura, spesa), tempi lunghi.
*Prova:* `StationRequestPlanTest`: nessuna approvazione senza terreno e fondi.
*Immagini e suoni:* nastro tricolore, benedizione del vescovo, bambini che cantano: scena (rispettosa).
*Poggia su:* `civic`, `ConfiscationPlanner`, elezioni (altri studi).

**[VF-34] Prevenzione estiva: ordinanze, scerbatura, fasce tagliafuoco.**
*Vede e fa:* il Comune pubblica l'ordinanza: i proprietari devono pulire il terreno; il giocatore proprietario sceglie se farlo (trincia, pagamento) o rischia una multa e un incendio vicino.
*La città:* la Regione ha chiesto ai sindaci di imporre la pulizia dei terreni incolti [18 da verificare]; in agosto la maggior parte degli incendi parte da terreni incolti [9]; il vigile urbano verifica.
*Regole e dati:* `ClearingOrderPlan(particella, scadenza)`, costo in `economy`, effetto sul rischio di [VF-7].
*Prova:* `ClearingOrderPlanTest`: terreno pulito ha celle meno infiammabili, multe limitate.
*Immagini e suoni:* decespugliatore, trinciatrice.
*Poggia su:* `civic`, `realestate`, `economy`.

**[VF-35] Il divieto di accendere fuochi (e le sue eccezioni).**
*Vede e fa:* da maggio a ottobre i cartelli di divieto; il vigile segnala; a metà ottobre si riapre.
*La città:* il periodo esatto per Trapani: da verificare [15]; in gioco i giorni sono quelli del decreto regionale.
*Regole e dati:* `FireBanCalendar`.
*Prova:* `FireBanCalendarTest`: le date sono ordinate, nessuna eccezione fuori calendario.
*Immagini e suoni:* cartelli.
*Poggia su:* `events`, `civic`.

**[VF-36] La prevenzione incendi come ufficio.**
*Vede e fa:* una sala dove si presenta una pratica: SCIA, certificato; arriva l'ispettore; il giocatore con un locale deve ottenere il parere.
*La città:* 894 procedure l'anno [8]; i ritardi sono noti; i vigili tecnici sono pochi.
*Regole e dati:* `FireSafetyDesk(pratica)` con tempi e costi.
*Prova:* `FireSafetyDeskTest`: nessuna pratica senza esito, tempi coerenti.
*Immagini e suoni:* ufficio, timbro.
*Poggia su:* `economy`, `realestate`, `civic`.

**[VF-37] La vigilanza antincendio agli eventi.**
*Vede e fa:* ai Misteri, all'Agosto della Madonna, al teatro della Villa un mezzo e due vigili restano di guardia; il giocatore può fare un turno.
*La città:* 299 servizi di vigilanza l'anno, 1.060 unità [8]; il turno inizia due ore prima.
*Regole e dati:* `StandbyPlan` per evento.
*Prova:* `StandbyPlanTest`: ogni evento con più di N persone ha un presidio.
*Immagini e suoni:* mezzo fermo con le luci, estintore, radio.
*Poggia su:* `events`, `civic`.

### E. Persone e carriera

**[VF-38] La carriera: concorso, corso, grado.**
*Vede e fa:* il giocatore si iscrive al concorso (bando, prove fisiche, quiz, orale), poi il corso per allievi, il tirocinio in una sede; sale di grado.
*La città:* il concorso pubblico esiste [21]; i corsi per allievi sono numerati [2]; i colleghi sono personaggi inventati; il capo squadra rimprovera; il primo intervento.
*Regole e dati:* `FireCareerPlan` con gradi (vigile → capo squadra → capo reparto, ispettore: ruoli da verificare), turno 12 ore, paga in `economy`.
*Prova:* `FireCareerPlanTest`: ogni passaggio ha requisiti, la paga resta in limiti sensati.
*Immagini e suoni:* divisa, elmo, tesserino (invenzioni).
*Poggia su:* `economy`, `residents`, `missions`.

**[VF-39] La vita in caserma e la squadra.**
*Vede e fa:* la mensa, le chiacchiere, lo scherzo del collega, la lavatrice, il turno di cucina, la partita a carte; le famiglie.
*La città:* i vigili sono tra i cittadini, con case, mogli, figli, un altro lavoro nei giorni liberi.
*Regole e dati:* `CrewLifePlan`: relazioni, fiducia nella squadra (effetti sul lavoro).
*Prova:* `CrewLifePlanTest`: nessuna squadra senza capo, relazioni sempre nel limite.
*Immagini e suoni:* cucina, pentola, tv.
*Poggia su:* `residents`, `dialogue`, `phone`.

**[VF-40] La sala operativa giocabile.**
*Vede e fa:* il giocatore siede alla sala: vede la mappa con le chiamate, assegna le squadre, ascolta le radio, ottiene un punteggio di tempestività.
*La città:* la sala è il cervello del Comando [7]; riceve chiamate dal 112; ogni ora arrivano 90 squadre in Italia: qui qualche decina in una giornata d'estate (parametro di gioco).
*Regole e dati:* `DispatchGame`: coda, mezzi liberi, tempi stimati; si può far partire due squadre per un caso, ma una resta scoperta.
*Prova:* `DispatchGameTest`: ogni scelta ha un esito, nessuna chiamata persa, nessun mezzo duplicato.
*Immagini e suoni:* schermi (texture), cuffie, voci con filtro radio.
*Poggia su:* `phone`, `vehicles`, `missions`.

**[VF-41] Manutenzione dei mezzi e dell'attrezzatura.**
*Vede e fa:* l'officina, i controlli, il rifornimento, il lavaggio; il mezzo guasto che non esce.
*La città:* mezzi vecchi a Pantelleria [3]; i fondi; il Comune contribuisce a volte.
*Regole e dati:* `MaintenancePlan`: usura per chilometro e ore di pompa.
*Prova:* `MaintenancePlanTest`: nessun mezzo con usura negativa, ogni guasto ha riparazione.
*Immagini e suoni:* cric, chiave, fischio dell'aria.
*Poggia su:* `vehicles`, `economy`.

**[VF-42] Le esercitazioni.**
*Vede e fa:* si prova con una torre di manovra, un percorso con la scala, il salvataggio con la corda; l'istruttore dà un voto.
*La città:* i corsi della provincia sono 22 l'anno e Custonaci ospita le aule [2][5].
*Regole e dati:* `DrillPlan(prova)`, tempi.
*Prova:* `DrillPlanTest`: ogni prova è superabile.
*Immagini e suoni:* cronometro, fischietto.
*Poggia su:* `missions`, `usi`.

### F. Comunità e cerimonie

**[VF-43] Santa Barbara, 4 dicembre.**
*Vede e fa:* la messa in Cattedrale di San Lorenzo con il vescovo, le preghiere del vigile e del marinaio, la corona al monumento ai caduti nella sede di contrada Milo alle 11:30, il bilancio dell'anno letto in aula magna [2].
*La città:* i vigili in alta uniforme, le famiglie, i pensionati, le autorità; la Capitaneria nello stesso rito; dopo, il pranzo. Rispetto: nessuna battuta, nessun evento sportivo.
*Regole e dati:* `SantaBarbaraPlan` all'orario; i numeri letti nel bilancio sono quelli giocati nell'anno.
*Prova:* `SantaBarbaraPlanTest`: la data è il 4 dicembre, i bilanci sommano.
*Immagini e suoni:* organo, campane (già `ChurchBellsTest`), corona d'alloro (Blockbench).
*Poggia su:* `events`, `ChurchBells`, `civic` (Memoria).

**[VF-44] Porte aperte, scuole e bambini.**
*Vede e fa:* una mattina di porte aperte: i bambini provano la lancia, salgono sul mezzo, il vigile spiega; una classe fa la prova di evacuazione.
*La città:* i corsi per gli addetti [8]; le scuole portano i ragazzi.
*Regole e dati:* `OpenDayPlan`.
*Prova:* `OpenDayPlanTest`: ogni stazione ha una guida, nessun oggetto pericoloso a portata.
*Immagini e suoni:* cappellino, palloncino, applausi.
*Poggia su:* `civic`, `dialogue`.

**[VF-45] La comunità e i ringraziamenti.**
*Vede e fa:* la torta del quartiere, un biglietto di una bambina, una lettera sulla Gazzetta; il Comune dà una targa.
*La città:* il rapporto con la gente cresce con gli interventi ben fatti.
*Regole e dati:* `GratitudePlan`: reputazione civile.
*Prova:* `GratitudePlanTest`: nessun premio in denaro.
*Immagini e suoni:* biglietto, vassoio.
*Poggia su:* `economy`, `civic`, `dialogue`.

**[VF-46] Il rapporto d'intervento e la burocrazia.**
*Vede e fa:* chi ha subito un intervento chiede il rapporto [6]; serve per l'assicurazione; il giocatore compila.
*La città:* tempi e uffici.
*Regole e dati:* `ReportRequestPlan`.
*Prova:* `ReportRequestPlanTest`: ogni richiesta ha esito.
*Immagini e suoni:* modulo, timbro.
*Poggia su:* `economy`, `justice`.

**[VF-47] Le assicurazioni, i danni, la ricostruzione.**
*Vede e fa:* chi ha perso un capannone chiede il risarcimento; la ditta; il negozio che riapre.
*La città:* tempi lunghi.
*Regole e dati:* `ClaimPlan`.
*Prova:* `ClaimPlanTest`: i totali tornano.
*Immagini e suoni:* cantiere.
*Poggia su:* `economy`, `realestate`.

**[VF-48] I droni dei Vigili e della Regione.**
*Vede e fa:* il giocatore pilota un drone per vedere l'incendio dall'alto con la camera termica.
*La città:* la Regione usa droni per i boschi [19].
*Regole e dati:* `DronePlan(batteria, quota)`.
*Prova:* `DronePlanTest`: la batteria basta per il rientro.
*Immagini e suoni:* ronzio.
*Poggia su:* `usi`, rendering.

**[VF-49] Giocare in compagnia: i ruoli nell'equipaggio.**
*Vede e fa:* più giocatori occupano autista, capo squadra, vigili, DOS, sala operativa.
*La città:* le assenze sono coperte da persone inventate.
*Regole e dati:* `CrewRolePlan`; nessun furto di mezzi.
*Prova:* `CrewRolePlanTest`: ogni ruolo ha un sostituto.
*Immagini e suoni:* radio condivisa.
*Poggia su:* `MULTIPLAYER.md`.

**[VF-50] Accessibilità e prestazioni.**
*Vede e fa:* modalità «fiamme leggere» senza lampi, con meno particelle; testo e sottotitoli per le sirene.
*La città:* modalità scuola riduce le scene forti.
*Regole e dati:* `FireBudget`: massimo di celle in fiamme e particelle per giocatore.
*Prova:* `FireBudgetTest`: nessun incendio supera il tetto.
*Immagini e suoni:* sottotitoli.
*Poggia su:* `PERFORMANCE.md`, fase 18.

## 5. Rischi e tutele

1. **Distruzione del mondo.** Mai fuoco vero dei blocchi (`doFireTick` spento); il livello del fuoco è visivo e ripristinabile [VF-6]; test che nessun blocco cambia.
2. **Istruzioni per far male.** Niente tutorial di come appiccare un fuoco: le cause sono solo reperti; il giocatore non può appiccare un incendio a piacere (domanda 1).
3. **Incendio doloso e criminalità.** Non si lega mai a un clan, a un paese reale, a una categoria di persone (non ai pastori, non agli agricoltori): i fuochi vengono da accidenti, incuria, guasti, e raramente da un gesto di una persona inventata. L'incendio come intimidazione a una bottega, se mai, compare solo come storia di una vittima accompagnata dalla comunità (spirito di `CONTROLLO_CONTENUTI.md`), mai come azione giocabile.
4. **Tragedie reali.** I roghi del luglio 2025 (Monte Cofano, Zingaro, Platamone) sono fatti: nel gioco compaiono come tipi di evento, non come ricostruzioni; i Vigili morti a Gibellina nel 1968 solo nelle cerimonie e nella Memoria.
5. **Persone e marche.** Tutti i vigili e i comandanti sono inventati (i nomi veri dei comandanti trovati nelle fonti non vanno mai usati); mezzi, attrezzi e tute senza marche; lo stemma del Corpo non si riproduce.
6. **Animali.** Nessuna scena di crudeltà; gli animali non muoiono salvo scelta del proprietario.
7. **Bambini e paura.** Modalità scuola con scene attenuate; sirene regolabili; sottotitoli.
8. **Sicilia non è mafia.** Il lavoro ordinario dei vigili (gatti, cantine allagate, incendi di stoppie) è la parte più grande dello studio, come nella realtà (2.860 interventi di vegetazione su 7.707 [7]).
9. **Dati non verificati.** Dettagli di turni, gradi, specialità presenti a Trapani, idranti, periodo del divieto: finché non verificati, parametri di gioco dichiarati.
10. **Prestazioni.** Celle di fuoco limitate, particelle a budget, simulazione solo vicino ai giocatori, grande incendio come evento raro.
11. **Gioco in rete.** Nessun mezzo rubabile (come il traffico); ruoli assegnati; sala operativa unica per mondo.

## 6. Domande per il proprietario

1. Il giocatore può **accendere** un fuoco di sua volontà (anche piccolo) o solo causarne per incuria (scelta consigliata: solo per incuria, mai a scelta)?
2. Il fuoco può **danneggiare** davvero edifici (solo cosmetico e ripristinabile, come proposto) o mai neppure sulle scene?
3. Gli **animali** possono morire (consigliato di no) e le **persone** nelle scene d'incendio?
4. Si vuole un **palo** per scendere in rimessa o solo la scala (nelle caserme moderne spesso non c'è)?
5. L'ordine di grandezza degli **incendi boschivi** richiede la Fase 12 (Cofano, Zingaro): si lavora prima su Erice e le campagne vicine?
6. Il giocatore può essere **vigile di carriera**, **volontario**, o entrambi?
7. Quanto deve essere **lungo** il turno e il giorno di gioco (durata di un incendio e dei turni)?
8. Il soccorso ai **feriti** passa a un altro studio (118): quanta interazione si vuole in scena?
9. Si usano i **nomi reali** delle sedi (contrada Milo, Custonaci, Mazara) o nomi d'invenzione per le caserme?
10. Santa Barbara con messa in Cattedrale: va rappresentata (rispettosa, già con le campane) o evitata?

## 7. Fase proposta per la roadmap

```markdown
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
```

## 8. Fonti (solo come fonti, nessun testo copiato)

1. https://www.vigilfuoco.it/comando-vvf-trapani/dislocazione-sul-territorio
2. https://www.vigilfuoco.it/comando-vvf-trapani/notizie/4-dicembre-celebrata-la-festivita-di-santa-barbara-patrona-dei-vigili-del-fuoco
3. https://www.vigilfuoco.it/comando-vvf-trapani/notizie/visita-istituzionale-direttore-regionale-agatino-carrolo
4. https://www.vigilfuoco.it/sites/default/files/2024-07/Comunicato%20Stampa%20visita%20Sottosegretario%20Prisco.pdf
5. https://www.vigilfuoco.it/comando-vvf-trapani/notizie/il-presidio-rurale-vvf-di-custonaci-diventa-anche-centro-di-formazione-professionale-vigili-del
6. https://www.vigilfuoco.it/comando-vvf-trapani/soccorso
7. https://www.vigilfuoco.it/chi-siamo/il-soccorso
8. https://www.vigilfuoco.it/chi-siamo/il-soccorso/mezzi-su-terra/auto-pompa-serbatoio
9. https://regione.sicilia.it/la-regione-informa/incendi-198-roghi-sicilia-nel-fine-settimana-mobilitati-canadair-elicotteri-corpo-forestale
10. https://www.blogsicilia.it/trapani/monte-cofano-cenere-530-ettari-mangiati-fiamme-25-luglio-ecco-cosa-rimane/1169615/
11. https://mase.gov.it/sites/default/files/legge_21_11_00_353.pdf
12. https://www.vigilfuoco.it/chi-siamo/investigazioni-antincendi/funzioni-e-attivita-del-nia
13. https://regione.sicilia.it/istituzioni/regione/strutture-regionali/assessorato-territorio-ambiente/comando-corpo-forestale-regione-siciliana/organizzazione/servizio-4
14. https://www.lasicilia.it/news/cronaca/3014680/da-bene-confiscato-a-presidio-di-legalita-a-mazara-del-vallo-nasce-la-nuova-caserma-dei-vigili-del-fuoco.html
15. https://www.regione.sicilia.it/sites/default/files/2026-03/D.A.%20n.%2063%20el%2012.03.2026%20decreto%20inizio%20e%20fine%20campagna%20AIB%20%282026%29_DG_signed.pdf (solo il titolo letto)
16. https://uilpavvf.com/2018/12/04/soccorso-per-salvataggio-animale-sentenza-corte-suprema-di-cassazione/ (fonte sindacale)
17. https://www.vigilfuoco.it/comando-vvf-palermo/servizi-al-pubblico/soccorso-0
18. https://www.balarm.it/news/l-app-where-are-u-e-un-numero-unico-per-le-emergenze-palermo-piu-sicura-per-tutti-111082
19. https://regione.sicilia.it/la-regione-informa/sicilia-guerra-agli-incendi-nei-boschi-si-fa-anche-droni
20. https://www.meteoweb.eu/2025/07/incendi-notte-paura-trapanese-rogo-divora-riserva-dello-zingaro-fiamme-spente-mattinata/1001821229/
21. https://www.vigilfuoco.it/servizi-ai-cittadini/concorsi-pubblici
22. https://prefettura.interno.gov.it/sites/default/files/97/2024-09/edizione_2023-piano_provinciale_per_la_ricerca_delle_persone_scomparse.pdf
23. https://www.vigilfuoco.it/chi-siamo/il-soccorso/soccorso-su-terra/saf
