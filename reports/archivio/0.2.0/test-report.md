# Report dei test — v0.2.0

Data: 2026-12-13/14 · Ambiente: Windows 11 Pro, Gradle 9.8.2, toolchain Java 25 (Temurin 25.0.5), Minecraft 26.4, Fabric Loader 0.20.1, Fabric API 0.169.4+26.4.

## Riepilogo

| Livello | Esito | Dettagli |
|---|---|---|
| Test unitari JUnit (`.\gradlew.bat test`) | ✅ 63/63 | 19 classi, 0 fallimenti, 0 saltati |
| Autotest nel client reale (`.\gradlew.bat runAutotestCity`) | ✅ ALL PASSED (192 controlli, 0 falliti) | mondo nuovo e scenario completo: città, popolazione, dialoghi, ruolo, telefono, missioni, negozio, giustizia, indagini, interni, veicoli, traffico, organizzazioni, case, taxi, semafori, strisce pedonali, insegne, pattuglie, auto parcheggiate, Memoria, lingua siciliana, Processione dei Misteri, fuochi, prestazioni |
| Server dedicato | ⏳ non eseguito | richiede l'accettazione dell'EULA di Minecraft da parte del proprietario del server |
| Multiplayer con più client | ⏳ non eseguito | |

## Test unitari

| Classe | Test | Cosa verifica |
|---|---|---|
| `UtmTest` | 4 | conversione UTM zona 33 ↔ coordinate del mondo |
| `Polygon2Test` | 4 | poligoni: contenimento, distanza dal bordo, aree |
| `CityDataIOTest` | 2 | scrittura e rilettura del formato dei dati città |
| `BundledCityDataTest` | 6 | dati OSM inclusi: monumenti, vie, edifici, indice spaziale |
| `DialogueDataTest` | 5 | battute: id unici, siciliano e sottotitoli presenti, argomenti |
| `FactionDataTest` | 3 | vie d'incontro reali, relazioni sempre in −100..100, gradi |
| `CourtTest` | 6 | decisioni del giudice, pene, cauzione, assoluzioni |
| `CaseGeneratorTest` | 5 | casi d'indagine risolvibili con un solo colpevole |
| `HomeOffersTest` | 3 | case in offerta, affitti nei limiti, civici plausibili |
| `PatrolRouteTest` | 3 | tratti di pattuglia sul marciapiede delle vie principali |
| `ParkingSpotsTest` | 2 | posti auto sul filo del marciapiede, corsia libera, incroci esclusi |
| `RouteFinderTest` | 3 | percorso della processione nel centro storico, calendario |
| `DriveRouteTest` | 3 | percorsi in auto lungo le carreggiate, sensi unici rispettati |
| `SignalPlanTest` | 3 | semafori dai dati, pali sul marciapiede, ciclo, chi si ferma |
| `CrossingsTest` | 2 | strisce pedonali dai dati e loro disegno |
| `SignWordsTest` | 3 | testo e stile delle insegne |
| `PhoneTextTest` | 1 | testo dei messaggi tra giocatori ripulito e tagliato |
| `MortgageTest` | 3 | anticipo, rate, ultima rata, vendita con il mutuo aperto |
| `TaxiPathTest` | 2 | percorso del taxi semplificato senza uscire dalla strada |

Rapporto HTML: `build/reports/tests/test/index.html`.

## Autotest nel client (`run/autotest-city/logs/latest.log`)

Ogni riga del log è un controllo reale eseguito nel gioco, su un mondo nuovo creato all'avvio. Per area:

- **Lingua**: il siciliano («Sicilianu (sperimintali)») è tra le lingue del gioco; scegliendolo l'app Messaggi diventa «Missaggi», le voci non tradotte restano in italiano e non in inglese.
- **Città e interni**: arrivo sul Corso Vittorio Emanuele con superficie stradale e punto calpestabile; mare a nord della penisola; Torre di Ligny (17 blocchi), Cattedrale di San Lorenzo (26) e Palazzo Senatorio (17) costruiti alle altezze attese; ricerca della via all'arrivo; 192 gradini di scale nei piani terra attorno all'arrivo; 3.855 chunk generati.
- **Popolazione e prestazioni**: censimento di 2.000 residenti; 22 cittadini materializzati, tutti legati a un residente con nome; direttore della popolazione mai oltre 50 ms; 20 TPS con città e popolazione.
- **Dialogo**: 239 battute caricate; conversazione dal pacchetto del server; saluto in siciliano con sottotitolo; targhetta dello sconosciuto nascosta e mostrata dopo la presentazione; fumetto; simpatia aggiornata; saluto che chiude.
- **Messaggi tra giocatori e telefonate**: rubrica dei giocatori collegati con il numero; messaggio consegnato nella conversazione giusta; messaggi troppo ravvicinati rifiutati; schermata di scrittura dall'app Messaggi; telefonata al cittadino conosciuto con risposta in siciliano e sottotitolo (es. «Prontu? Ah, TrapaniQA! Comu semu?»).
- **Partita**: scelta del ruolo, famiglia del censimento nei contatti, telefono e messaggi, prima missione completata attraverso i dialoghi, promozione, compenso pagato una sola volta e registrato, acquisto al bar (€ 2,50), HUD con contanti e freccia della missione.
- **Scelta morale**: un secondo profilo consegna il pizzino a un carabiniere: esito "denunciato", espulsione, segno sul profilo, reputazione con la giustizia.
- **Giustizia**: aggressione davanti a un agente, due stelle sull'HUD, fermo, avvocato del censimento pagato, udienza, sentenza e multa nel casellario; poi un reato grave con detenzione in cella in modalità Avventura e liberazione davanti al carcere.
- **Indagine**: caso aperto per il poliziotto, tre testimoni interrogati e due indizi trovati, bacheca con un solo sospettato compatibile, mandato, arresto, premio.
- **Veicoli e traffico**: chiavi che chiamano l'utilitaria (una per chiave), guida con il tasto avanti per decine di blocchi, motorino e motocarro, traffico con autobus che si muove in Via Fardella.
- **Taxi**: dieci destinazioni con tariffa nell'app; il taxi arriva per le strade e aspetta accanto al giocatore; il giocatore sale con un clic; la corsa, la discesa a destinazione e il pagamento del tassametro.
- **Semafori e strisce**: 18 semafori con palo dai dati OSM, palo sul marciapiede, una sola lanterna accesa e coerente con la fase del piano; strisce bianche dell'attraversamento più vicino dipinte sull'asfalto.
- **Organizzazioni**: busta pagata al posto del commerciante e consegnata, riunione delle famiglie con tregua, bivio e finale "Una vita nuova".
- **Case e mutuo**: sei case in offerta, affitto dal telefono con il primo giorno pagato, `/trapani casa`, poi casa lasciata e un'altra comprata con il mutuo (rata, debito, anticipo pagato).
- **Memoria**: sei schede caricate, tutte con fonti https.
- **Pattuglie e auto parcheggiate**: in Via Fardella due agenti in divisa pattugliano vicino al giocatore; auto in sosta lungo i marciapiedi, nessuna dentro un muro, un lampione o un albero.
- **Insegne**: centinaia di insegne posate dal generatore, cartelli con testo attorno a Via Fardella, un'insegna luminosa fotografata di notte.
- **Eventi**: la Processione dei Misteri esce dal Purgatorio con una vara di 25 pezzi e un percorso di 1.549 blocchi nel centro storico, avanza, rientra; razzi dei fuochi lanciati dall'acqua vicino alla Colombaia.
- **Prestazioni a fine scenario**: tick medio del server sotto 50 ms con tutte le funzioni attive.

## Screenshot dell'autotest

`run/autotest-city/screenshots/`: 01–07 viste della città, 06b scala interna, 08–10 dialogo, 11 scelta del ruolo, 12–15 telefono, 16–19 missioni, negozio, HUD e denuncia, 20–24 giustizia (ricercato, fermo, udienza, sentenza, cella), 25 bacheca investigativa, 26–28 veicoli e traffico, 29 finale della carriera, 30–31 casa, 32 Memoria, 33 Processione dei Misteri, 34 fuochi sul porto, 35 Via Fardella con pattuglia e auto in sosta, 36 insegna di notte, 37–39 taxi (app, arrivo, a bordo), 40 semaforo, 41 messaggio a un giocatore, 42 telefonata.

## Problemi trovati e corretti durante i test della v0.2.0

| Problema | Correzione |
|---|---|
| Nessun avvocato nel censimento: i posti di lavoro delle attività superavano i lavoratori, quindi i mestieri generici non venivano mai assegnati | circa un lavoratore su cinque ha un mestiere generico (avvocati compresi); l'opzione «avvocato» compare solo se ne esiste uno |
| In tribunale i nomi comparivano con il soprannome («Giudice: Margherita 'a Nica») | titoli formali (l'agente, il carabiniere, dott./dott.ssa) |
| Le offerte di case erano zero: scartati gli edifici non divisi in lotti e quelli fuori dal confine comunale | offerte anche su edifici interi; `HomeOffersTest` |
| Civici assurdi nell'app Immobiliare («Via Torrearsa 1816»): mostrato l'indice nella tabella delle stringhe invece del numero | civico risolto dalla tabella delle stringhe; `HomeOffersTest` controlla che sia plausibile |
| Motorino e motocarro non comparivano dopo essere scesi dall'auto (giocatore sospeso) | ricerca del posto libero anche verso il basso |
| Cuori del veicolo sull'HUD durante la guida | `showVehicleHealth()` falso |
| Percorso della processione di 23,5 km: «Via Giuseppe Garibaldi» trovata in un altro paese | vie cercate solo entro 700 blocchi dal Purgatorio; `RouteFinderTest` controlla tappe e lunghezza |
| Vara invisibile e poi sparita: in 26.4 il formato NBT dei block state è cambiato e un `/summon` dentro un altro comando viene eseguito dopo | pezzi creati direttamente con i setter pubblici di `Display.BlockDisplay`; etichette di sessione per gli avanzi |
| Razzi dei fuochi nati dentro le banchine (esplodevano subito) | partenza solo dall'acqua; contatore dei lanci nell'autotest |
| La Colombaia era l'intero isolotto alzato a 32 m con finestre da condominio | mura merlate basse, cortile aperto e torre ottagonale al centro |
| Pattuglia non avviata nel test (attesa tra un tentativo e l'altro dopo i teletrasporti) | richiesta esplicita per il test e motivo dell'insuccesso nel log; attesa ridotta a 20 s |
| Il test dei veicoli trovava un'auto parcheggiata invece di quella del giocatore | filtro su auto parcheggiate e traffico |
| Corsa in taxi troppo lenta per il limite di 2 minuti per passo; avvicinamento di 600 blocchi fuori dai chunk caricati | velocità 0,9 blocchi/tick sui rettilinei, sorpasso dopo 2 s, partenza scelta tra quattro con il percorso più corto, tratti lontani e non caricati saltati |
| Dentro l'auto in prima persona si vedevano solo le pareti della carrozzeria | abitacolo nascosto a chi è a bordo in prima persona |
| `EntityType.BLOCK_DISPLAY`, `FluidTags.WATER` non più disponibili o deprecati in 26.4 | `EntityTypes`, controllo del blocco d'acqua |


Le correzioni della v0.1.0 sono descritte nella storia del progetto (CHANGELOG.md) e nella versione precedente di questo report.

## Come ripetere

```powershell
.\gradlew.bat clean build
.\gradlew.bat runAutotestCity
```
