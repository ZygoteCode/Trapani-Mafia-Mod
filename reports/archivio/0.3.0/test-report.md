# Report dei test — v0.3.0

Data: 2026-12-14 · Ambiente: Windows 11 Pro, Gradle 9.8.2, toolchain Java 25 (Temurin 25.0.5), Minecraft 26.4, Fabric Loader 0.20.1, Fabric API 0.169.4+26.4. Il report della v0.2.0 è in [archivio/0.2.0](archivio/0.2.0/test-report.md).

## Riepilogo

| Livello | Esito | Dettagli |
|---|---|---|
| Test unitari JUnit (`.\gradlew.bat test`) | ✅ 75/75 | 25 classi, 0 fallimenti, 0 saltati |
| Autotest nel client reale (`.\gradlew.bat runAutotestCity`) | ✅ ALL PASSED (238 controlli, 0 falliti) | esecuzione 34, mondo nuovo, 8 min 56 s; tutto lo scenario della v0.2.0 più le novità della v0.3.0 elencate sotto |
| Server dedicato | ⏳ non eseguito | richiede l'accettazione dell'EULA di Minecraft da parte del proprietario del server |
| Multiplayer con più client | ⏳ non eseguito | |

## Test unitari

| Classe | Test | Cosa verifica |
|---|---|---|
| `ConfiscationPlannerTest` | 5 | beni confiscati: vicino a Via Fardella, al Corso e a Via Torrearsa viene scelto un negozio, magazzino o ufficio reale entro 260 blocchi con un indirizzo, mai due volte lo stesso; l'uso segue i bisogni del quartiere (anziani, bambini, ragazzi, negozi); le fasi seguono i giorni; associazioni a rotazione |
| `DialogueDataTest` | 5 | battute: tre lingue, certezza valida, id univoci tra tutti i file, argomenti obbligatori, scambi tra NPC validi, segnaposto coerenti tra le lingue |
| `ChurchBellsTest` | 1 | rintocchi delle campane: 12 a mezzogiorno, 7 alle 19, nessuno nelle altre ore; sette chiese reali |
| `RouteFinderTest` | 4 | percorso della processione sulle strade reali dal Purgatorio al Purgatorio: tappe tutte entro 800 blocchi dal Purgatorio, lunghezza tra 600 e 4.000 blocchi, non più corto delle linee rette, nessun salto oltre 400 m; calendario degli eventi |
| `FactionDataTest` | 3 | le vie d'incontro delle organizzazioni esistono davvero nei dati OSM inclusi; matrice delle relazioni completa e sempre entro −100..100 dopo 400 giorni di deriva; id e gradi risolti |
| `CaseGeneratorTest` | 5 | casi d'indagine (furto, truffa agli anziani, pressioni, truffa online) su popolazioni sintetiche: tre sospettati diversi tra cui il colpevole, cinque elementi, con tutti gli elementi resta solo il colpevole, testimoni non sospettati e non esclusi, stesso seme stesso caso |
| `CourtTest` | 6 | decisioni del giudice: multa per un'aggressione ammessa, pena sospesa per l'incensurato e detenzione con cauzione per il recidivo, sconto di due terzi per chi collabora, probabilità di assoluzione (prove, avvocato) entro 5–85% e deterministiche per seme, casellario che chiude le denunce |
| `PatrolRouteTest` | 3 | pattuglie: via principale più vicina in Via Fardella, sul Corso e in Via Torrearsa, tratto di 30–96 blocchi vicino al giocatore, punti sul marciapiede (alla distanza giusta dall'asse della via), proiezione su una spezzata che gira l'angolo, nessuna via in mare aperto |
| `PhoneTextTest` | 1 | messaggi tra giocatori: spazi ridotti, niente codici di formattazione o caratteri di controllo, taglio a 240 caratteri, chiave della conversazione |
| `HomeOffersTest` | 3 | case in offerta vicino al Corso, a Via Torrearsa e a Via Fardella: sei lotti diversi, affitti nei limiti, prezzo = 150 giorni d'affitto, civici plausibili, i lotti presi non tornano in offerta |
| `MortgageTest` | 3 | mutui: anticipo del 20%, debito con l'8% d'interesse, 60 rate che lo coprono esattamente, ultima rata solo per il resto, vendita con il mutuo aperto |
| `LineBusesTest` | 1 | linee degli autobus reali nei dati (almeno 3), ognuna con un percorso stradale di oltre 150 blocchi che passa a meno di 25 blocchi da almeno il 60% delle sue fermate |
| `ParkingSpotsTest` | 2 | posti auto su tutte le vie dei dati: solo vie carrabili larghe almeno 7 m, posti deterministici sul filo del marciapiede, corsia di marcia del traffico sempre libera, solo a sinistra nei sensi unici, circa 35% occupati, soprattutto utilitarie, incroci esclusi, niente posti alle estremità delle vie |
| `TaxiPathTest` | 2 | guida su percorso (`PathDriver.simplify`): i giunti tra vie OSM a meno di 3 blocchi spariscono, gli angoli veri restano, ogni punto originale resta entro 1,5 blocchi dal percorso semplificato (il veicolo non attraversa gli edifici) |
| `BundledCityDataTest` | 6 | dati inclusi nel jar: confine comunale, terra/mare, monumenti principali, vie reali (Corso Vittorio Emanuele, Via Garibaldi, Via Torrearsa, Via Fardella, Lungomare Dante Alighieri, Via Trenta Gennaio), edifici del centro storico, lotti con porta sul perimetro, indice spaziale |
| `CityDataIOTest` | 2 | andata e ritorno del formato binario (edifici, lotti, strade, aree, POI, mura, maschera terra/mare); rifiuto di file estranei |
| `Polygon2Test` | 4 | poligoni con cortili (fori), intersezioni di scansione, distanza dai bordi, area, baricentro |
| `HarbourBoatsTest` | 1 | barche nel porto: almeno 40 posti barca lungo i moli e nei porticcioli, ognuno dentro il suo chunk e calcolato da un solo chunk |
| `SignWordsTest` | 3 | testo delle insegne: nomi divisi parola per parola su righe da 15 caratteri, massimo 4 righe con i puntini, parole lunghissime accorciate; bar e pasticcerie con insegna luminosa gialla, farmacie verde, uffici con targa, fermate e monumenti senza insegna |
| `UtmTest` | 4 | proiezione WGS84 → UTM 33N contro valori di riferimento calcolati con **PROJ 9.5.1** (pyproj) entro 1 mm; ritorno inverso entro 1 cm; origine della griglia; orientamento degli assi |
| `DriveRouteTest` | 3 | percorsi in auto: da Via Fardella al Corso lungo le carreggiate (lunghezza plausibile, partenza e arrivo vicini ai punti chiesti); 25 vie a senso unico percorse nel verso giusto in linea retta e nel verso sbagliato solo girando l'isolato; niente taxi su marciapiedi, scale e aree pedonali |
| `BenchesTest` | 2 | panchine: almeno il 70% delle panchine OSM ha due sedute affiancate, rivolte verso una strada, mai dentro un edificio o sulla carreggiata; ricerca della panchina più vicina |
| `BusStopsTest` | 1 | paline delle fermate: almeno 40 fermate con palina accanto al punto OSM e fuori dagli edifici, almeno 10 con i numeri delle linee reali, numeri in ordine numerico |
| `CrossingsTest` | 2 | strisce pedonali: almeno 20 attraversamenti su carreggiata dai dati, direzione unitaria; strisce lunghe lungo la via e alternate attraverso la via, niente fuori dall'attraversamento o sul marciapiede |
| `SignalPlanTest` | 3 | semafori dai dati: almeno 5, piano deterministico, palo vicino al semaforo e mai dentro un edificio, direzione unitaria, almeno un incrocio con due gruppi; ciclo verde 17 s, giallo 3 s, rosso 20 s, mai verde insieme sulle due vie; chi guida si ferma al proprio rosso 2–8 blocchi prima, non col verde, non se l'ha già passato o è sulla linea, non per il semaforo della via che incrocia |

Rapporto HTML: `build/reports/tests/test/index.html`.

## Autotest nel client: le novità della v0.3.0

Ogni riga del log è un controllo reale eseguito nel gioco, su un mondo nuovo creato all'avvio. Oltre a tutti i controlli della v0.2.0 (città, popolazione, dialoghi, partita, giustizia, indagini, veicoli, taxi, semafori, organizzazioni, case, Memoria, pattuglie, insegne, Misteri, fuochi, prestazioni):

- **Linee degli autobus**: 6 linee reali con percorso stradale; un autobus di linea arriva, resta sulla strada e si muove; palina «FERMATA AUTOBUS — Linee 10» vicino alla linea.
- **Taxi con sorpasso**: corsa di 1,1 km fino alla destinazione con tassametro pagato; nelle esecuzioni 33 e 34 il taxi ha superato i veicoli lenti (2 e 1 sorpassi).
- **Campane**: le campane delle chiese del centro suonano.
- **Porto**: almeno 40 posti barca dai moli reali; 8 barche ormeggiate vicino al molo scelto (29 nel porto in quel momento), tutte a galla.
- **Panchine**: 74 panchine reali nei dati; la panchina costruita più vicina all'arrivo ha sedute e braccioli; un cittadino ci si siede all'altezza giusta (65,00 contro 64,96 attesi), resta seduto e si rialza.
- **Torre dell'Orologio**: 4 quadranti nei dati, 4 orologi in cornice sulla torre.
- **Dialoghi**: 273 battute; grido di un pescivendolo («Calamari, purpu, gamberi rossi! Accattati, signura!»), risposte al saluto «Sabbinirica» e battute del 21 marzo.
- **Memoria**: 7 luoghi della città intitolati alle persone delle schede, tutti trovati sulla mappa; indicazione per andarci impostata.
- **Mulini delle saline**: 7 mulini nei dati; mozzo delle pale verso il mare, torre tonda, due cumuli di sale (uno coperto di tegole).
- **21 marzo**: il corteo parte da Piazza Giuseppe Garibaldi con 24 studenti e cittadini e lo striscione, segue un percorso di 44 punti verso Piazza Vittorio Emanuele, gli altri camminano in colonna; con `fine` si scioglie e lo striscione sparisce.
- **Beni confiscati**: un immobile reale di Via Fardella sequestrato e assegnato, targa accanto alla porta, 2 volontari al lavoro; un secondo immobile attraversa le quattro fasi (cartelli «SOTTO SEQUESTRO», «Bando del Comune», «LAVORI IN CORSO» con 6 blocchi di impalcatura, targa finale con l'impalcatura smontata), con l'uso scelto secondo il quartiere.
- **Modalità scuola**: la schermata iniziale offre solo le cinque vite fuori dalle organizzazioni.

## Screenshot dell'autotest

`run/autotest-city/screenshots/`: quelli della v0.2.0 (01–42) più 43 autobus di linea, 44 mulino delle saline, 45 bene confiscato con la targa, 46 barche nel porto, 47 panchina, 48 corteo del 21 marzo, 49 cantiere del bene confiscato, 50 scelta iniziale in modalità scuola, 51 Torre dell'Orologio.

## Problemi trovati e corretti durante i test della v0.3.0

| Problema | Correzione |
|---|---|
| Taxi lento o fermo: controllo del chunk sul vertice lontano, percorso troppo semplificato, semaforo diagonale che bloccava per sempre | controllo a 8 blocchi davanti, semplificazione entro 1,5 blocchi, decide il semaforo meglio allineato (`TaxiPathTest`) |
| Autobus di linea rimossi subito | niente rimozione per distanza; non si crea un autobus a meno di 200 blocchi dal capolinea |
| Le pale dei mulini leggevano celle del chunk vicino | controllo `inChunk` |
| La panchina più vicina all'arrivo, mappata sul camminamento delle Mura di Tramontana, finiva dentro il muro | panchine lontane da muri, siepi e recinzioni (`BenchesTest`); l'autotest sceglie la panchina costruita più vicina |
| I cittadini non riuscivano a sedersi: il gioco vieta di cavalcare un'entità di tipo non salvabile | sedile di tipo normale che rifiuta di essere salvato |
| Il taxi restava un minuto dietro un motocarro senza sorpassare: il contatore si azzerava a ogni ripartenza, una curva lontana bastava a vietare il sorpasso e il controllo della corsia opposta vedeva il motocarro stesso | contatore che cala piano, curva lontana ammessa, area di controllo larga una corsia; i motivi dei sorpassi mancati finiscono nel log |
| Impalcatura assente dove entrambi i lati della porta sono occupati | colonne anche a due blocchi dalla porta lungo la facciata |
| Targa del bene confiscato davanti alla porta | accanto all'ingresso |
| Foto del porto senza barche (posto barca dentro un molo disegnato come area) | inquadratura sulla barca reale più vicina |
| Striscione del corteo con testo bianco su fondo chiaro | lettere scure |

## Correzioni di contenuto dagli studi

- App notizie rinominata «Gazzetta della Falce»: «TrapaniOggi» è il nome di una testata reale.
- Finale del bivio «Collaboratore di giustizia» (termine giuridico per l'ex affiliato); il grado delle organizzazioni prima chiamato così ora è «Incaricato».
- Fuochi della Madonna a mezzanotte; chiesa di partenza dei Misteri configurabile; Locogrande indicato come oggi in Misiliscemi.
