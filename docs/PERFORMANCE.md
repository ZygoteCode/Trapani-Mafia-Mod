# Prestazioni

Obiettivo: 20 TPS stabili anche con la città generata e la popolazione attiva. Le misure reali sono in [reports/performance-report.md](../reports/performance-report.md).

## Regole di progetto

| Area | Scelta |
|---|---|
| Generazione città | funzione pura per chunk sul thread di generazione di Minecraft; dataset immutabile caricato una volta (≈ 85 ms, in parallelo all'avvio); indice spaziale a celle di 64 blocchi; nessuna scrittura dopo la generazione |
| Dati città | file binario compresso (642 KB) invece di JSON; stringhe deduplicate; coordinate in decimetri con varint delta |
| Popolazione | 2.000 residenti virtuali (fino a 20.000 configurabili) ma solo `maxActive` entità reali (120; 60 per giocatore); materializzazione con budget (`spawnPerSecond` = 8), prima chi serve in un negozio entro quaranta blocchi; nessuno compare davanti agli occhi, e dietro un muro lo si guarda con due raggi |
| Simulazione | un'esecuzione al secondo, non a ogni tick; ripianificazione a fette (`simulationSlice` = 80 residenti al secondo); griglia delle attività all'aperto ricostruita in O(n) senza scansioni delle entità |
| Navigazione | tragitti lunghi spezzati in tappe di ~24 blocchi, ricalcolo solo quando l'NPC è fermo; NPC bloccati e fuori vista rimossi |
| Entità | cittadini mai salvati nei chunk (niente crescita dei file del mondo); UUID = residente (niente duplicati) |
| Rete | attachment sincronizzati solo al proprietario; viste di dialogo inviate solo all'apertura e dopo una scelta |
| Persistenza | attachment con Codec; censimento segnato "sporco" solo quando cambia |
| Veicoli del traffico, taxi, auto in sosta | mai salvati; auto in sosta senza intelligenza artificiale (nessun costo di movimento), al massimo 12 nuove ogni 2 secondi, 48 per giocatore e 160 in tutto; percorsi dei taxi calcolati fuori dal thread del server |
| Semafori e strisce | piani calcolati una volta per mondo; le lanterne si aggiornano solo quando cambia la fase e solo vicino ai giocatori |
| Processione | la vara (25 entità di visualizzazione) e la sua gente esistono solo vicino ai giocatori; lontano la processione avanza senza entità |
| Generatore | insegne, pali dei semafori e strisce pedonali posati durante la generazione del chunk (nessun lavoro a runtime) |

## Il gioco non aspetta (fase 33)

Quello che dura più di qualche millesimo non si fa mai mentre si gioca. Quattro strumenti, tutti nel pacchetto `world`:

- **`Arrivo.ce(level, x, z)`** dice se un pezzo di mondo c'è. Mai `level.isLoaded`: risponde sì anche a quello che sta ancora arrivando, e il primo `getBlockState` ferma tutti finché non arriva.
- **`Arrivo.quando(p, level, x, z, fa)`** porta qualcuno lontano quando il posto è pronto; `Arrivo.prepara` lo chiede in anticipo, quando il viaggio comincia (treno, ambulanza, navetta, arresto).
- **`Preparativi.aggiungi(nome, fa)`** per quello che si sa fin dall'inizio (percorsi, incroci), calcolato da parte appena letta la mappa; **`Preparativi.aparte(tabella, chiave, calcola)`** per quello che dipende da un posto: sul filo del gioco risponde `null` finché non si sa, altrove calcola subito. Chi monta cose in strada (`SetUps.Around`) risponde `null`, che vuol dire «non lo so ancora».
- **`Derivato`**: quello che è stato chiesto una volta di un riquadro della mappa viene preparato da parte per i prossimi, novecento blocchi prima di arrivarci (`CityRepository.intorno`). `.pigro()` per quello che è grosso e serve di rado.

- **`Derivato.oppure(dati, indice, intanto)`** per chi sul filo del gioco può farne a meno un momento: si calcola da parte, e finché non si sa la risposta è `intanto` (le macchine parcheggiate: nessuna, per un attimo). **`Arrivo.intorno(player, raggio)`** prima di guardare i blocchi attorno a qualcuno.
- **Aprendo un mondo** si aspetta che la mappa sia pronta (`TrapaniWorld`, otto secondi al massimo) dietro la schermata del caricamento: meglio lì che a scatti nei primi passi.
- **Chi viene portato lontano dimentica il terreno di prima** (`EntityMixin`): il gioco guardava ancora il blocco che aveva sotto i piedi alla partenza, in un pezzo di mondo che se ne stava andando, e fermava tutti finché non era tornato.

Chi sul filo del gioco fa aspettare più di venticinque millesimi per una cosa della mappa finisce nel registro con nome e cognome: «Il gioco ha aspettato 69 ms: …».

E nel client **`Aparte`**, per i modelli di quello che si disegna senza un'entità. Per vedere chi non rispetta la regola: `[INCEPPO]` nel registro del collaudo, e «letto mentre il gioco aspetta» quando un riquadro viene letto sul filo del server.

## Un chunk della città (v0.11.0, dopo gli interni)

Misurato senza il gioco, su un solo thread, case mai viste prima (`ChunkTimeTest`, con `TRAPANI_TEMPO=1`):

| Luogo (16 × 16 chunk) | Media |
|---|---|
| centro storico, ovest | 4,3 ms |
| centro storico, est | 4,0 ms |
| Via Fardella | 2,8 ms |
| Casa Santa | 1,8 ms |
| Erice | 5,4 ms |

Sono i numeri del 15 dicembre, la sera, con la vernice delle strade, i viali, il gradino dei marciapiedi, le palme nuove e il suolo di cui la mappa tace: circa un decimo in più della mattina (4,0, 3,6, 2,5, 1,6 e 5,2).

La misura è più alta di quella del gioco: nelle prove mancano i tag dei blocchi e la mappa delle altezze scende fino in fondo a ogni colonna (0,6 ms per chunk in città, 3,6 a Erice). Tolta quella parte restano circa 4,5, 3,9, 2,3, 1,2 e 2,7 ms. L'obiettivo di 2 ms è quindi superato solo nei quartieri fitti.

- Gli interni costano circa 1,1 ms per lotto; il piano di una casa si fa una volta e serve a tutti i chunk che la toccano.
- Le case usate da poco restano in memoria, 1.200 al massimo, circa 90 KB l'una nel centro storico: quelle che nessuno chiede più se ne vanno per prime.
- La roccia sotto terra si scrive a sezioni intere: a Erice sono settecento blocchi per colonna.

## I riquadri della provincia (v0.11.0, 21 dicembre 2026)

`RiquadriTempiTest`, chunk nel centro di ventitré paesi: in media 4,7 ms, il più lento 9,9. Il primo chunk di un riquadro costa di più, perché calcola i piani di tutto il riquadro (parcheggi, spiagge, cartelli): da 5 ms a 1,7 s, una volta sola e su un filo di lavoro. La prima misura aveva trovato 41 secondi a Campobello: la spiaggia di Tre Fontane, lunga cinque chilometri, si calcolava su un rettangolo quasi tutto di mare; ora si calcola a pezzi, con lo stesso risultato cella per cella. Memoria: 4-22 MB per riquadro con i suoi piani.

## La città che vive (v0.11.0)

Misurato senza il gioco il 15 dicembre 2026:

| Che cosa | Quanto |
|---|---|
| programma del giorno per 2.000 persone | 1,9 ms tutte insieme; il direttore ne guarda 80 al secondo |
| i visitatori di un giorno (circa 190) | 28–38 ms, una volta al giorno |
| le porte di una sera d'estate | 39 ms la prima sera, 10 le altre |
| un tragitto a piedi lungo le strade | circa 1 ms (4,7 il primo), fuori dal thread del server e solo se un giocatore è vicino |
| un percorso del navigatore | circa 1 ms, su un altro thread |
| un riquadro della mappa | 15 ms in media, su un altro thread, poi resta in memoria |

| tutto ciò che si monta in un giorno (fino a 9.200 voci, quasi tutte mastelli) | 460 ms la prima volta, poi da 4 a 9 ms a mezzanotte |
| gli stormi di un giorno | 1–3 ms; un tick di novanta fenicotteri a terra 0,01 ms di calcoli |

- Banchi, luoghi dei racconti, cantiere e rete dei pedoni si preparano all'avvio del server, sul thread che carica la città.
- La prima lettura delle porte e delle spiagge (`SetUps`) si fa all'avvio su un thread di servizio; le voci stanno in quadrati di 128 blocchi e a ogni giro si guardano solo quelle intorno ai giocatori.
- `SetUps` monta al massimo tre cose ogni decimo di secondo, solo entro 110 blocchi da un giocatore.
- `TownLife` cambia al massimo `townLife.changesPerTick` (10) lampade, persiane e panni per tick, entro `townLife.radius` (112 blocchi); i piani si fanno in disparte.
- Al mercato metà dei posti del direttore va a chi vende e il resto a chi compra: il limite di 40 cittadini per giocatore non cambia.

## Telemetria

- `/trapani performance` (admin): cittadini attivi, comparsi e rimossi, tempi medio e massimo del direttore della popolazione, statistiche di generazione dei chunk.
- `config/trapani-mafia.json` → `performance.tickBudgetWarnMillis` (default 8): avviso nel log, al massimo una volta al minuto, se un'esecuzione del direttore supera il budget.
- `performance.farHouses` (default `true`): le case, le strade e gli alberi oltre i pezzi di mondo caricati (fase 33). L'immagine si rifà ogni venti blocchi, fuori dal gioco, in 30–50 ms; sulla RTX 2060, con un altro programma che la usava per un terzo, sul Corso 213 fotogrammi al secondo (uno su cento oltre 7,3 ms) e sopra via Fardella 248. Su una scheda lenta conviene spegnerla.
- `performance.telemetry: true`: riepilogo nel log ogni minuto.

## Da fare

Test di carico con più giocatori su server dedicato, profilazione con Spark, LOD visivo per gli NPC lontani; misurare nel gioco il mercato pieno e le finestre che si accendono.

## La provincia viva (fase 20): che cosa costa

- **Un giorno della provincia** (`StatoProvincia.fino`): acqua, strade, voti, gente, case; ventotto cicli si simulano in un paio di secondi, un giorno in meno di un millesimo. Lo stato salvato e mandato ai giocatori è di circa 45 mila caratteri, una volta al giorno e quando cambia qualcosa.
- **La gente dei paesi**: un riquadro di 8 chilometri si fa a parte la prima volta che qualcuno ci si avvicina; ne restano in memoria nove, e si pianifica solo chi sta entro 460 blocchi da un giocatore.
- **Le case chiuse**: i fronti di un quadrato di 128 blocchi si calcolano a parte (pochi millesimi nei paesi) e se ne tengono ottanta; quello che ci si appende si decide una volta al giorno. Per ogni casa il comune si cerca una volta sola, quando se ne fa il piano.
- **Gli incendi**: al massimo due insieme, 96 × 96 celle ciascuno, un passo ogni pochi secondi; nessun blocco cambia, il verde bruciato è una tinta che il client rifà a pezzi.
- **Il traffico dei paesi e le greggi** esistono solo intorno ai giocatori e seguono i limiti della configurazione come in città.
- Tutto questo è misurato nelle prove fuori dal gioco; il tempo di un tick con la provincia intera va ancora guardato dentro il gioco.

## Strade vere (fase 32-bis): che cosa costa

- **Sapere che cosa si sposta**: 0,31 millesimi per una sezione del centro storico piena di muri storti (`PiegheTest.itCostsLittle`); altrove una ricerca in una tabella per blocco. Il tetto dello studio era il 30% del tempo di una sezione: lo dirà l'autotest («walls on their true line»).
- **La memoria**: le colonne storte si tengono per chunk, al massimo seimila; di quelli senza muri storti resta solo il segno.
- **Gli urti**: la forma di un muro o di una salita si calcola una volta per inclinazione e si riusa. Un pavimento in piano guarda i vicini e basta.
- **I materiali larghi**: trentacinque fogli da 64 × 64 in più nell'atlante.
- **I mezzi**: quattro sguardi al suolo per mezzo ogni ventesimo di secondo, solo entro 112 blocchi; chi è fermo smette dopo un secondo.

