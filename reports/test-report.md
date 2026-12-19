# Report dei test — v0.10.0

Data: 2026-12-14 · Ambiente: Windows 11 Pro, Gradle 9.8.2, toolchain Java 25 (Temurin 25.0.5), Minecraft 26.4, Fabric Loader 0.20.1, Fabric API 0.169.4+26.4. I report precedenti sono in [archivio](archivio/).

## Riepilogo

| Livello | Esito | Dettagli |
|---|---|---|
| Test unitari JUnit (`.\gradlew.bat test`) | ✅ 120/120 | 35 classi, 0 fallimenti, 0 saltati |
| Autotest nel client reale (`.\gradlew.bat runAutotestCity`) | ✅ ALL PASSED (355 controlli, 0 falliti) | esecuzione 67, mondo nuovo, 12m 14s; tutto lo scenario della v0.9.0 più le novità della v0.10.0 |
| Server dedicato | ⏳ non eseguito | richiede l'accettazione dell'EULA di Minecraft da parte del proprietario del server |
| Multiplayer con più client | ⏳ non eseguito | |

## Test unitari

| Classe | Test | Cosa verifica |
|---|---|---|
| `AntiracketTest` | 3 |  |
| `ConfiscationPlannerTest` | 8 | beni confiscati: vicino a Via Fardella, al Corso e a Via Torrearsa viene scelto un negozio, magazzino o ufficio reale entro 260 blocchi con un indirizzo, mai due volte lo stesso; l'uso segue i bisogni del quartiere (anziani, bambini, ragazzi, negozi); le fasi seguono i giorni; il bando sceglie l'uso più proposto (pareggi: il bisogno del quartiere, poi l'ordine alfabetico); soglie del comitato dei negozi liberi; associazioni a rotazione |
| `CityWeatherTest` | 3 | vento del giorno: tra 160 e 320 giorni di scirocco e tra 240 e 440 di maestrale su 2.000, uguale in ogni mondo; controra dello scirocco fino alle 18; vento imposto dagli amministratori; Sant'Alberto è festa il giorno prima della Madonna |
| `NameDaysTest` | 3 | onomastici: 21 marzo, 7 agosto e 16 agosto cadono sui giorni fissi della città, l'anno scorre in avanti nel ciclo di 28 giorni; Giuseppe il giorno 3, Alberto a Sant'Alberto, i nomi femminili con il santo del maschile; nessun onomastico per i nomi senza santo |
| `DialogueDataTest` | 5 | battute: tre lingue, certezza valida, id univoci tra tutti i file, argomenti obbligatori, scambi tra NPC validi, segnaposto coerenti tra le lingue |
| `ChurchBellsTest` | 1 | rintocchi delle campane: 12 a mezzogiorno, 7 alle 19, nessuno nelle altre ore; sette chiese reali |
| `RouteFinderTest` | 5 | percorso della processione sulle strade reali dal Purgatorio al Purgatorio: tappe tutte entro 800 blocchi dal Purgatorio, lunghezza tra 600 e 4.000 blocchi, non più corto delle linee rette, nessun salto oltre 400 m; Misteri dal Collegio dei Gesuiti come nel 2026; giro della Madonna nel Borgo Annunziata (tra 300 e 3.000 blocchi, entro 450 dal Santuario); calendario degli eventi |
| `FactionDataTest` | 3 | le vie d'incontro delle organizzazioni esistono davvero nei dati OSM inclusi; matrice delle relazioni completa e sempre entro −100..100 dopo 400 giorni di deriva; id e gradi risolti |
| `ProvinceWorldTest` | 11 | gruppi della provincia: all'inizio alleanze e reti come in FACTIONS.md, uguali in ogni mondo con lo stesso seme; un giorno è deterministico e tiene relazioni e forza nei limiti per 400 giorni; una lite fa uscire dalla rete e un'amicizia fa nascere un'alleanza, con la notizia del giorno; un'alleanza si rompe quando la relazione cala; l'operazione del giorno 14 colpisce la rete più forte e non l'altra; una rete di gruppi deboli si scioglie; un gruppo per zona; ogni organizzazione scrive alla sua rete, al suo alleato o a un gruppo libero; la lettera sigillata avvicina e quella aperta offende; la lettera ai Carabinieri colpisce tutta la rete ed è la prima notizia del giorno, con un nome in codice diverso; l'inchiesta fa calare la fiducia tra i membri |
| `CaseGeneratorTest` | 5 | casi d'indagine (furto, truffa agli anziani, pressioni, truffa online) su popolazioni sintetiche: tre sospettati diversi tra cui il colpevole, cinque elementi, con tutti gli elementi resta solo il colpevole, testimoni non sospettati e non esclusi, stesso seme stesso caso |
| `NetworkCaseGeneratorTest` | 7 | casi «La rete»: cinque elementi (tre indizi in posti diversi, due testimoni), i sette gruppi sulla bacheca, i membri nascosti ma ricostruibili; i fili uniscono tutti i membri e solo gli estranei vengono esclusi, un elemento porta all'organizzazione di Trapani; con due membri e senza partner restano quattro esclusi; testimoni adulti fuori dalle organizzazioni, mai sacerdoti, medici o insegnanti; stesso seme stesso caso, niente caso senza rete o senza luoghi; le schede dei sette gruppi rispettano i limiti del codec di rete e un caso fa andata e ritorno attraverso il codec intero (nessun byte avanzato, i membri e gli elementi non trovati restano sul server) |
| `CourtTest` | 6 | decisioni del giudice: multa per un'aggressione ammessa, pena sospesa per l'incensurato e detenzione con cauzione per il recidivo, sconto di due terzi per chi collabora, probabilità di assoluzione (prove, avvocato) entro 5–85% e deterministiche per seme, casellario che chiude le denunce |
| `PatrolRouteTest` | 3 | pattuglie: via principale più vicina in Via Fardella, sul Corso e in Via Torrearsa, tratto di 30–96 blocchi vicino al giocatore, punti sul marciapiede (alla distanza giusta dall'asse della via), proiezione su una spezzata che gira l'angolo, nessuna via in mare aperto |
| `PhoneTextTest` | 1 | messaggi tra giocatori: spazi ridotti, niente codici di formattazione o caratteri di controllo, taglio a 240 caratteri, chiave della conversazione |
| `ProvinceMessageTest` | 2 | dove aspetta la macchina della provincia: nomi da evitare (vie intitolate a vittime come Barbara Rizzo e i gemelli Asta, Rocco Dicillo, Antonio Montinaro; vie con nomi di paesi della provincia; il vecchio nome di Erice); per ogni zona un posto dentro il comune, lontano da questi nomi |
| `HomeOffersTest` | 3 | case in offerta vicino al Corso, a Via Torrearsa e a Via Fardella: sei lotti diversi, affitti nei limiti, prezzo = 150 giorni d'affitto, civici plausibili, i lotti presi non tornano in offerta |
| `MortgageTest` | 3 | mutui: anticipo del 20%, debito con l'8% d'interesse, 60 rate che lo coprono esattamente, ultima rata solo per il resto, vendita con il mutuo aperto |
| `NameBankTest` | 1 | almeno il 60% dei nomi del censimento ha un onomastico, tra cui Gaspare, Vito, Giuseppe, Alberto, Salvatore, Maria e Rosalia |
| `LineBusesTest` | 1 | linee degli autobus reali nei dati (almeno 3), ognuna con un percorso stradale di oltre 150 blocchi che passa a meno di 25 blocchi da almeno il 60% delle sue fermate |
| `ParkingSpotsTest` | 2 | posti auto su tutte le vie dei dati: solo vie carrabili larghe almeno 7 m, posti deterministici sul filo del marciapiede, corsia di marcia del traffico sempre libera, solo a sinistra nei sensi unici, circa 35% occupati, soprattutto utilitarie, incroci esclusi, niente posti alle estremità delle vie |
| `TaxiPathTest` | 2 | guida su percorso (`PathDriver.simplify`): i giunti tra vie OSM a meno di 3 blocchi spariscono, gli angoli veri restano, ogni punto originale resta entro 1,5 blocchi dal percorso semplificato (il veicolo non attraversa gli edifici) |
| `CityExitsTest` | 2 | le uscite del comune sui dati inclusi: le strade principali escono dal comune dentro la regione generata; a sud e a est uscite diverse |
| `CityPlacesTest` | 5 | orientarsi: nomi trovati con ricerca tollerante; Via Giovanbattista Fardella 159 trovata anche tra vie omonime; civico inesistente → il più vicino; il Corso è quello di Trapani; piazze e almeno 5 quartieri; descrizione del luogo sul Corso e nella Cattedrale; nome italiano e inglese per ogni tipo di luogo, edificio e area |
| `BundledCityDataTest` | 6 | dati inclusi nel jar: confine comunale, terra/mare, monumenti principali, vie reali (Corso Vittorio Emanuele, Via Garibaldi, Via Torrearsa, Via Fardella, Lungomare Dante Alighieri, Via Trenta Gennaio), edifici del centro storico, lotti con porta sul perimetro, indice spaziale |
| `CityDataIOTest` | 2 | andata e ritorno del formato binario (edifici, lotti, strade, aree, POI, mura, maschera terra/mare); rifiuto di file estranei |
| `Polygon2Test` | 4 | poligoni con cortili (fori), intersezioni di scansione, distanza dai bordi, area, baricentro |
| `HarbourBoatsTest` | 1 | barche nel porto: almeno 40 posti barca lungo i moli e nei porticcioli, ognuno dentro il suo chunk e calcolato da un solo chunk |
| `SeaWallsTest` | 4 | Mura di Tramontana: le mura vicino al Bastione Conco sono bastioni sul mare, quelle di Erice no (3-6 bastioni); la passeggiata di Via Mura di Tramontana Ovest resta a livello della città; davanti a ogni bastione ci sono scogli e dietro nessuna colonna abbassata; almeno 4 scalette con due gradini e un pianerottolo sugli scogli, il varco sul muro e la direzione verso il mare; le panchine sul camminamento guardano il mare e stanno lontane dal parapetto |
| `SignWordsTest` | 3 | testo delle insegne: nomi divisi parola per parola su righe da 15 caratteri, massimo 4 righe con i puntini, parole lunghissime accorciate; bar e pasticcerie con insegna luminosa gialla, farmacie verde, uffici con targa, fermate e monumenti senza insegna |
| `UtmTest` | 4 | proiezione WGS84 → UTM 33N contro valori di riferimento calcolati con **PROJ 9.5.1** (pyproj) entro 1 mm; ritorno inverso entro 1 cm; origine della griglia; orientamento degli assi |
| `DriveRouteTest` | 3 | percorsi in auto: da Via Fardella al Corso lungo le carreggiate (lunghezza plausibile, partenza e arrivo vicini ai punti chiesti); 25 vie a senso unico percorse nel verso giusto in linea retta e nel verso sbagliato solo girando l'isolato; niente taxi su marciapiedi, scale e aree pedonali |
| `BenchesTest` | 2 | panchine: almeno il 70% delle panchine OSM ha due sedute affiancate, rivolte verso una strada, mai dentro un edificio o sulla carreggiata; ricerca della panchina più vicina |
| `BusStopsTest` | 1 | paline delle fermate: almeno 40 fermate con palina accanto al punto OSM e fuori dagli edifici, almeno 10 con i numeri delle linee reali, numeri in ordine numerico |
| `CrossingsTest` | 2 | strisce pedonali: almeno 20 attraversamenti su carreggiata dai dati, direzione unitaria; strisce lunghe lungo la via e alternate attraverso la via, niente fuori dall'attraversamento o sul marciapiede |
| `SignalPlanTest` | 3 | semafori dai dati: almeno 5, piano deterministico, palo vicino al semaforo e mai dentro un edificio, direzione unitaria, almeno un incrocio con due gruppi; ciclo verde 17 s, giallo 3 s, rosso 20 s, mai verde insieme sulle due vie; chi guida si ferma al proprio rosso 2–8 blocchi prima, non col verde, non se l'ha già passato o è sulla linea, non per il semaforo della via che incrocia |

## Autotest nel client: le novità della v0.10.0

- **La rete sulla bacheca**: con la provincia di partenza, `/trapani indagine rete` apre un caso con i sette gruppi e cinque elementi; l'agente ritira i tabulati in Procura, il registro della Capitaneria e le pratiche del Comune e sente due testimoni; sulla bacheca i fili rossi uniscono i membri e alcuni gruppi sono esclusi (screenshot 65); l'informativa è giusta, l'operazione della DDA indebolisce ogni membro ed è la notizia del giorno, mostrata con i nomi al loro posto.
- **Il messaggio per la provincia**: un referente dei Signori della Busta riceve una lettera sigillata; la macchina del gruppo aspetta dentro il comune (screenshot 64); la lettera cambia mano alla macchina e il gruppo si avvicina all'organizzazione. Una seconda lettera, aperta accovacciandosi, finisce a un agente in servizio: la carriera finisce da collaboratore di giustizia e l'operazione della DDA è la notizia del giorno.
- Tutti i controlli della v0.9.0.

## Screenshot dell'autotest

`run/autotest-city/screenshots/`: gli stessi della v0.9.0 (01–63) più 64 (la macchina della provincia) e 65 (la bacheca della rete).

## Problemi trovati e corretti durante i test della v0.10.0

| Problema | Correzione |
|---|---|
| Esecuzione 60: aprendo il caso «La rete» il server chiudeva la connessione del giocatore: il nome del capo di un gruppo («Mastro Nenè Cazzuola», 20 caratteri) era finito nel campo delle iniziali, che il codec di rete limita a 16 | le schede dei gruppi non portano più il nome del capo; il codec dei casi taglia ogni testo alla misura del suo campo invece di far cadere la connessione; test sui limiti |
| Esecuzione 61: stesso punto, causa diversa: il client leggeva al massimo 6 schede per caso, i gruppi della provincia sono 7, e il resto dei dati si sfasava | stessi limiti in scrittura e in lettura (12 schede, 10 elementi), errore chiaro oltre il limite; test di andata e ritorno del caso attraverso il codec |
| Lo stesso schema (il lettore pone un limite che chi scrive non rispetta) esisteva negli argomenti degli incarichi, negli incarichi attivi e nel profilo (reputazioni, famiglia, contrassegni) | chi scrive rispetta ora gli stessi limiti di chi legge |
| La prima scelta dei posti d'incontro della lettera finiva vicino a vie intitolate alle vittime di Pizzolungo e a Rocco Dicillo, a Casa Santa (frazione di Erice) o su un viadotto | elenco di nomi da evitare ampliato, quartiere mostrato dal riquadro del luogo dentro il comune, niente chiese, scuole e memoriali vicini, niente autostrade e viadotti; test sul dataset vero |
| Una lettera consegnata aperta veniva pagata dal capo | pagata solo se arriva sigillata |
| Esecuzione 62: `/trapani famiglia incarico messaggio_provincia` rispondeva «Nessun incarico possibile»: la modifica del comando non era stata applicata (una sostituzione automatica non aveva trovato il testo per un'indentazione diversa) | ramo del comando applicato con un controllo esplicito; ricontrollate tutte le altre modifiche automatiche della versione |
| Esecuzione 63: una seconda lettera ricevuta stando accanto alla macchina partiva da sola appena aperta, prima di arrivare all'agente; e il giocatore restava in campagna, così il test delle case non trovava case | nel gioco la macchina deve aspettare tre secondi prima che la lettera cambi mano; nel test il giocatore torna in città prima della seconda lettera |
