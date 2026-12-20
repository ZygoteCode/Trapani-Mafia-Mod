# Armi civili, licenze e protezioni come sistemi di gioco

Studio del 20 dicembre 2026 per la roadmap di Trapani Mafia. Codice delle idee: **AR**. Lo studio nasce dalla richiesta del proprietario di arricchire la città e la provincia con dinamiche nuove, da costruire dopo le fasi 0-18.

> Regola di lettura: questo studio descrive **regole di gioco**, non la realtà tecnica delle armi. Non contiene modelli, produttori, calibri o dati balistici, e niente su come fabbricare, modificare, convertire o procurarsi armi e munizioni. Gli esplosivi non sono mai strumento delle organizzazioni. Le armi del gioco sono oggetti inventati, usati da chi ne ha titolo (cacciatori, tiratori, forze dell'ordine) e **mai contro le persone**.

## 1. Scopo e confini

**Scopo.** Dare alla provincia di Trapani il lato della vita civile che oggi manca del tutto: la licenza di caccia e di tiro, l'armeria, il poligono, la stagione venatoria nelle campagne, il bracconaggio e chi lo controlla, il fucile del nonno da denunciare, la custodia in casa, le pattuglie che vedono un'arma dove non dovrebbe esserci. Tutto con una sola idea di fondo: **un'arma in mano a un civile è una responsabilità regolata, non una scorciatoia**. Il giocatore impara che ogni passaggio ha un ufficio, un termine e una conseguenza.

**Dentro.**
- le licenze e i documenti come regole di gioco (porto di fucile per caccia e per uso sportivo, certificato di idoneità al maneggio, denuncia di detenzione, trasporto);
- le armi del gioco: tre famiglie di oggetti inventati (pistola da tiro, carabina da tiro, fucile da caccia a due canne) più l'arma di servizio, non acquistabile, per le forze dell'ordine;
- munizioni e caricatori come semplici **conteggi** nell'inventario;
- protezioni (giubbotto, casco, cuffie, occhiali, giubbino ad alta visibilità) come oggetti generici con un valore semplice;
- il poligono del Tiro a Segno e il campo di tiro a volo come luoghi di gare di abilità;
- la caccia regolata nelle campagne della provincia, con la fauna vera e il calendario;
- il bracconaggio e la vigilanza; le conseguenze giudiziarie dell'uso e del possesso illegali;
- gli interruttori di configurazione, le regole delle piattaforme (Modrinth, CurseForge) e che cosa significano per la pubblicazione.

**Fuori.**
- armi contro persone e cittadini (il default è: **non si può**, vedi AR-3);
- mercato clandestino di armi; armi in mano alle organizzazioni; esplosivi di qualunque genere, comprese le granate come arma (le uniche eccezioni sono i simulacri inerti dell'addestramento militare, AR-38);
- armi da guerra, carri e aerei: li tratta lo studio sulle forze armate (in corso; qui lo si cita come «studio sulle forze armate»);
- petardi e fuochi d'artificio: li tratta un altro studio; qui compaiono solo come regola (AR-34: i colpi di Capodanno non sono una tradizione).

**Metodo.** Fatti verificati sulle fonti ufficiali dove si poteva; il resto è segnato «da verificare». Le cifre di gioco sono dichiarate semplificazioni.

## 2. Cosa c'è già nella mod

Dalla [ROADMAP.md](../ROADMAP.md), da [JUSTICE.md](../JUSTICE.md) e da [CONTROLLO_CONTENUTI.md](../CONTROLLO_CONTENUTI.md):

- **Nessuna arma e nessun omicidio** nel gioco; gli agenti non usano armi né violenza, il fermo avviene restando accanto al giocatore. Reato di omicidio previsto solo se i cittadini non sono invulnerabili (`gameplay.npcsInvulnerable`). `ContenutiTest` oggi **cerca nei testi** parole di armi e droghe e non ne trova: va aggiornato con un elenco di eccezioni per i file del modulo armi (vedi rischi).
- **Giustizia (fasi 6 e 13):** reati con gravità 1-5, testimoni entro `justice.witnessRadius`, il civile che chiama il 112 dopo 5-15 secondi (i membri delle organizzazioni mai), livello di ricerca a stelle, pattuglie, fermo, centrale reale, processo per direttissima e processo lungo, pene, cella, sorveglianza speciale, Centrale operativa sul telefono, notifica a mano, posto di blocco del martedì e del sabato, borseggiatori, Cacciatori «Sicilia» che catturano il latitante senza conflitto a fuoco.
- **Indagini:** casi generati (`CaseGenerator`), bacheca, elementi, decreto, archivio e casi che si riaprono, DDA di Palermo.
- **Ruoli** (`Ruoli`, `core/Ruolo`): poliziotti, carabinieri, finanzieri, polizia penitenziaria, magistrati, cancellieri; caserme e centrale reali dai dati OSM.
- **Economia e cibo:** portafoglio, registro dei movimenti, negozi con scorte e incassi, mestieri a bottega, cucina con ricette; il telefono con app (Fascicolo, Diario, Memoria, Gazzetta, Tele Drepano).
- **Provincia (fase 12, in parte):** viaggi, trasporti, riserve e natura (Zingaro, Cofano, Egadi) previsti; feste e memoria; il posto per la **Memoria** delle vittime, compresa la strage di Pizzolungo.
- **Tutele:** modalità scuola con le organizzazioni spente, età consigliata 14+, controllo dei contenuti prima del rilascio.

Manca tutto il resto: licenze, armeria, poligono, caccia, vigilanza venatoria, custodia, trasporto, protezioni.

## 3. La realtà: fatti verificati

I numeri tra parentesi quadre sono quelli delle fonti (sezione 8). «da verificare» = non confermato da una fonte ufficiale letta per intero.

**Licenze e documenti**
1. Il porto di fucile per uso caccia e per uso sportivo (tiro a volo) è rilasciato dal **Questore**; la Prefettura interviene nei casi previsti dalla legge [15, 16]. Il porto per caccia dà diritto a portare il fucile solo nella stagione e per l'attività di caccia [16].
2. La licenza per caccia presuppone l'**abilitazione all'esercizio venatorio** (esame) e requisiti di età (18 anni), di assenza di condanne e psicofisici; per i requisiti fisici la norma di riferimento citata è il decreto del Ministero della Sanità del 28 aprile 1998 [16, 17, 27].
3. Durata: le fonti dicono **cinque anni** per caccia e uso sportivo (con rinvio al d.l. 104/2018 e al d.lgs. 121/2013), ma una fonte parla di sei anni per l'uso sportivo: **da verificare** presso una Questura [15, 16, 17]. Il gioco usa cinque.
4. Domanda tipica: modulo, fototessere, marca da bollo da 16 euro, altri documenti secondo la Questura [15, 16]; gli importi sono di gioco, non li promette nessuna fonte ufficiale letta.
5. Per l'**uso sportivo** servono l'iscrizione a una sezione del **Tiro a Segno Nazionale** (Unione Italiana Tiro a Segno, ente pubblico e federazione CONI) o a un'associazione affiliata, il certificato di **idoneità al maneggio delle armi** (rilasciato dalle sezioni, che gestiscono anche le verifiche annuali) e la visita medica [17, 23]. Il nulla osta del Questore autorizza a detenere, non a portare fuori casa [17].
6. Per andare al poligono con un'arma propria serve un documento di trasporto vidimato dalla Questura, valido un anno (modello della Prefettura) [17, 22]. Il poligono stesso consente di affittare l'arma a chi ha porto d'armi o certificato di idoneità [23].
7. Chi entra in possesso di armi o munizioni deve **denunciarle entro tre giorni** (72 ore) all'ufficio di pubblica sicurezza o ai Carabinieri (art. 38 TULPS); vale anche per le armi ereditate e per chi ha già il porto; la mancata denuncia è reato anche se la detenzione è lecita [18, 20].
8. Chi detiene armi deve custodirle con **diligenza** (art. 20 della legge 110/1975): la legge non fissa una cassaforte, lascia il giudizio al caso [19].
9. L'**armeria** ha la licenza del Questore (art. 31 TULPS), valida per i locali indicati e triennale, e tiene il **registro di carico e scarico** (art. 35); aprire senza licenza è contravvenzione [21].

**Caccia in Sicilia**
10. Il calendario venatorio 2026-2027 della Regione Siciliana ha avuto una storia agitata: decreto del 21 maggio 2026; sospeso dal TAR; ripristinato; un secondo decreto del 10 novembre; poi un calendario «residuale» dopo una sentenza del Consiglio di Stato di dicembre. **Le date esatte vanno controllate sul testo pubblicato**; il gioco usa un calendario proprio, in dati, con la stessa struttura [1, 2, 3].
11. La struttura riferita dalle fonti: preaperture per tortora e colombaccio; giornate di caccia a scelta, massimo tre a settimana; colombaccio fino a gennaio; quaglia, merlo, tordi, beccaccia e acquatici in autunno-inverno; coniglio selvatico regolato ogni anno da decreti propri; alle Egadi regole più strette, con alcune specie vietate [1, 2, 3, 4]. Tutto **da verificare** sul testo ufficiale.
12. **Lepre italica** e **coturnice di Sicilia** sono tutelate: il prelievo della lepre è ammesso solo nelle aree di monitoraggio e per brevi finestre; a Trapani solo in alcuni comuni dell'ATC TP1 e TP2 nel 2025 [4, 7].
13. La Sicilia è divisa in **ambiti territoriali di caccia (ATC)**; in provincia: TP1 e TP2 sulla terraferma, TP3 Egadi, TP4 Pantelleria; il decreto sulla densità venatoria 2026-2027 fissa un indice massimo di 0,0308 cacciatori per ettaro e un numero potenziale di cacciatori per ATC (TP1 1.893, TP2 2.634) [5, 6].
14. Cinghiale e volpe si cacciano a **squadre** con regole per ogni provincia: numero di squadre al giorno, caposquadra responsabile, comunicazione preventiva delle battute, esclusione di chi non comunica [8, 9].
15. La caccia è vietata nelle **aree protette** (riserve, oasi): le denunce arrivano ogni stagione [28].

**Bracconaggio e vigilanza**
16. Le sanzioni della legge 157/1992: penali (art. 30, contravvenzioni con arresto e ammenda), amministrative (art. 31) e accessorie (art. 32: sospensione o revoca della licenza, confisca) [13, 14]. Cifre come l'arresto da tre mesi a un anno o l'ammenda da 3.600 a 10.000 euro per la caccia in periodo di divieto vengono da un dossier su una proposta di riforma: **vanno confrontate con il testo vigente** [13].
17. In Sicilia la vigilanza è del **Corpo forestale della Regione Siciliana** (a Trapani un Centro operativo provinciale e un Nucleo operativo provinciale, un distaccamento a Erice, un nucleo allo Zingaro) e dei Carabinieri forestali; operazioni con multe ai cacciatori e sequestro dei **richiami elettronici** nel Trapanese e di richiami illegali altrove; segnalati anche controlli notturni e carenza di organico [10, 11, 12].

**Piattaforme**
18. **Modrinth:** le Content Rules non hanno una sezione su armi o violenza; vietano contenuti violenti o altrimenti discutibili e che promuovono la violenza, attività illegali e droghe reali, contenuti che espongono a responsabilità civile o penale; i moderatori non applicano le regole «alla lettera» e possono aggiungerne [24].
19. **CurseForge:** le regole vietano normalmente contenuti 18+ (nudità, sostanze per adulti), l'anti-griefing, la discriminazione, e i progetti possono essere respinti se la moderazione li ritiene inadatti; ogni gioco può avere linee guida proprie (quelle di altri giochi vietano sangue e violenza con armi nei mod): per Minecraft **da verificare** nella pagina di moderazione del gioco prima di caricare [25, 26, 29].

## 4. Le dinamiche proposte

Ordine: dalle più costruibili e utili alle più ambiziose. Tutte rispettano i limiti: oggetti inventati, nessun dato tecnico reale, nessun colpo contro persone. Per ogni voce: **Giocatore** (vede e fa) · **Città** (chi, quando, dove) · **Regole e dati** · **Prova senza il gioco** · **Grafica e suoni** · **Poggia su**.

### Base: interruttori, dati e documenti

**[AR-1] Gli interruttori del modulo armi** (sezione `armi` di `config/trapani-mafia.json`).
- *Giocatore:* l'operatore decide che cosa c'è nel mondo; la schermata di creazione mostra «Armi: spente, solo caccia e tiro, complete».
- *Regole e dati:* `armi.enabled`; `armi.caccia`; `armi.poligono`; `armi.armerie`; `armi.dotazioniPolizia` (solo il fodero come oggetto visivo); `armi.dannoAPersone` (default **false**, vedi AR-3); `armi.modalitaScuola` (con la modalità scuola il modulo è tutto spento); `armi.suoni` (volume e riduzione); `armi.protezioni`. Default proposti: sviluppo tutti accesi tranne `dannoAPersone`; **build pubblicata con `armi.enabled=false`**, accensione scelta alla creazione del mondo (vedi sezione 6). Un interruttore spento nasconde anche le voci del telefono e i negozi.
- *Prova:* `ArmiConfigTest`: ogni combinazione di interruttori dà un insieme coerente (spento il modulo, nessun oggetto compare nei negozi né nei dialoghi); i valori di default sono quelli sopra.
- *Grafica e suoni:* un'icona nella scelta del mondo; nessun suono.
- *Poggia su:* core (configurazione), usi (modalità scuola), phone (app).

**[AR-2] Il catalogo delle armi in dati** (`data/trapani_mafia/armi/catalogo.json`, come il catalogo dei mestieri).
- *Giocatore:* vede in negozio e nell'inventario quattro oggetti con nomi inventati (la «pistola da tiro», la «carabina da tiro», il «fucile da caccia a due canne», l'arma di servizio, non in vendita); mai un nome o un modello reale.
- *Regole e dati:* per ogni famiglia: capienza in conteggio, tempo di ricarica, rinculo (spostamento della vista), raggio di gioco in blocchi, danno in «cuori» **solo per la fauna cacciabile e i bersagli**, tipo di munizione (conteggio), licenza richiesta, dove può essere usata. Nessun calibro, nessuna velocità, nessuna cifra reale.
- *Prova:* `ArmiCatalogoTest` fallisce se un testo contiene marchi, modelli, calibri (cifre seguite da unità tipiche), o parole di un elenco bloccato; controlla i limiti dei valori (un'arma da tiro non uccide la fauna oltre il raggio dichiarato).
- *Grafica e suoni:* tre modelli in Blockbench con proporzioni generiche e un'arma di servizio solo da fodero; texture disegnate in Python; vedi AR-6 per i suoni.
- *Poggia su:* core, arredi (oggetti), economy (prezzi), `PROVENIENZA.json`.

**[AR-3] Nessun colpo contro le persone.**
- *Giocatore:* se punta un'arma carica verso una persona o un cittadino, la sicurezza «abbassa la canna» e compare «L'arma si blocca: non si punta contro le persone». Puntare e mostrare un'arma in città senza ragione è comunque un reato (AR-28, AR-33).
- *Città:* chi vede un'arma fuori posto reagisce (AR-33); nessuno si fa male.
- *Regole e dati:* `armi.dannoAPersone=false` per default; se un operatore lo accende (server di soli adulti), ogni colpo contro un cittadino o un giocatore è reato di gravità 5 con tutto il processo, la licenza revocata e i beni a rischio (AR-32), mai una ricompensa. I cittadini restano invulnerabili finché `gameplay.npcsInvulnerable` è vero.
- *Prova:* `BersaglioValidoTest`: tabella di bersagli (fauna cacciabile, sagoma, persona, cittadino) con l'esito per ogni combinazione di interruttori.
- *Grafica e suoni:* il «clic» della sicurezza; nessuna animazione di colpo a segno su persone.
- *Poggia su:* justice, core.

**[AR-4] I documenti del cacciatore e del tiratore** (nel telefono, app «Documenti»; carte stampate nell'inventario).
- *Giocatore:* il porto di fucile per uso caccia, il porto per uso sportivo, il certificato di idoneità al maneggio, il nulla osta, il tesserino della caccia; con scadenze e il conto alla rovescia.
- *Città:* i documenti si mostrano a chi chiede (agente, armiere, direttore di tiro, guardia forestale).
- *Regole e dati:* validità cinque anni di gioco compressi (proposta: cinque cicli, 140 giorni, dichiarati sulla carta); il rinnovo è una piccola catena di missioni (visita medica, marca da bollo, Questura). Una licenza scaduta vale come licenza assente. Documento = dato nel profilo, mai oggetto duplicabile.
- *Prova:* `LicenzaTest` (scadenza, rinnovo, revoca); `DocumentiTest` (la carta mostra solo i campi del proprietario).
- *Grafica e suoni:* le carte come texture disegnate; foto-tessera di gioco ricavata dal personaggio; il tono sobrio dell'ufficio.
- *Poggia su:* phone, core (profilo), justice (casellario), economy (bolli).

**[AR-5] Chi può portare che cosa** (la tabella delle regole, dati).
- *Giocatore:* a ogni oggetto d'arma è associato un elenco di chi può averlo e dove; il telefono lo spiega in due righe.
- *Regole e dati:* Polizia di Stato, Carabinieri, Guardia di Finanza, polizia penitenziaria e militari in servizio: arma di servizio, solo da fodero, mai estratta contro il giocatore; guardie giurate (da verificare la procedura del decreto prefettizio): solo nel posto di lavoro e nel tragitto; cacciatore con licenza: fucile da caccia **scarico e nella custodia** fuori dalla stagione e dalla zona di caccia; tiratore sportivo: arma da tiro **in custodia** tra casa e poligono con il documento di trasporto; nessun altro. Polizia locale: **da verificare** (dipende dal regolamento comunale).
- *Prova:* `ChiPuoPortareTest`: funzione pura `verifica(ruolo, licenze, luogo, stato, ora, data)` con tutte le combinazioni.
- *Grafica e suoni:* nessuna; il dialogo dell'agente cita la regola.
- *Poggia su:* core/Ruolo, justice, vehicles (posto di blocco).

**[AR-6] I suoni sintetizzati dal nulla.**
- *Giocatore:* sente un colpo secco e un po' sordo (un tonfo, non uno scoppio), il clic della sicura, la ricarica, il tintinnio del bossolo; le cuffie del poligono lo abbassano.
- *Regole e dati:* nessun campione scaricato: rumore filtrato con inviluppi in Python, con tre varianti; la distanza abbassa il volume e toglie le alte frequenze; i cacciatori lontani si sentono come un colpo ovattato il mattino presto. Un tetto di volume e `armi.suoni`.
- *Prova:* uno script produce gli spettrogrammi in PNG e un test controlla durata, picco e assenza di clipping; nessun file viene da fuori (`PROVENIENZA.json`).
- *Grafica e suoni:* è il lavoro; per la riduzione, un filtro passa-basso e un'eco breve.
- *Poggia su:* core (sound), events (suoni d'ambiente).

**[AR-7] Munizioni e caricatori come conteggi.**
- *Giocatore:* una scatola con un numero (dieci per il fucile, venticinque per la pistola da tiro); si carica a mano, uno alla volta o con il caricatore; il conteggio si vede sull'arma.
- *Regole e dati:* nessuna fabbricazione, nessuna ricarica in proprio, nessuna conversione: le scatole si comprano in armeria (AR-12), in quantità limitate dalla licenza (tetto di scatole portate), si consumano al poligono e a caccia; il conteggio nel registro dell'armeria. Una scatola non è impilabile oltre il tetto.
- *Prova:* `MunizioniTest` (consumo, tetto, sconto della scorta di casa); `ArmiCatalogoTest` (nessun tipo di munizione con nome reale).
- *Grafica e suoni:* scatola di cartone con la stampigliatura inventata; bossoli come piccole particelle; la ricarica come animazione di cinque fasi (apri, inserisci, chiudi, alza, pronto).
- *Poggia su:* economy, arredi, food (nessuna), core.

### Il percorso verso la licenza

**[AR-8] L'esame di abilitazione venatoria.**
- *Giocatore:* per cacciare prende appuntamento per l'esame, studia un manuale (testo di gioco su fauna, norme, sicurezza, soccorso), risponde a venti domande davanti a una commissione; chi non passa riprova dopo qualche giorno.
- *Città:* la commissione è composta da funzionari regionali del faunistico-venatorio e da un rappresentante delle guardie; l'ufficio apre dal lunedì al venerdì; sede: **da verificare** per la provincia (nella Regione l'esame è dell'assessorato dell'Agricoltura).
- *Regole e dati:* domande in un file di dati, estratte a caso da un archivio di duecento; soglia dell'80%; mai domande su procedure per armi e munizioni, solo su sicurezza, riconoscimento delle specie, norme, comportamento etico.
- *Prova:* `EsameVenatorioTest` (estrazione, soglia, nessuna domanda ripetuta nello stesso esame).
- *Grafica e suoni:* un'aula con banchi, un tabellone con silhouette di uccelli e mammiferi (le stesse della fauna di gioco, AR-23).
- *Poggia su:* civic, missions, phone, dialogue, usi.

**[AR-9] Il certificato medico e la visita.**
- *Giocatore:* una breve visita in ambulatorio o dal medico legale (nell'ambulatorio dell'ASP o in uno studio): vista, udito, un questionario; esito sul documento.
- *Regole e dati:* costo di gioco, esito sempre positivo per chi non ha in corso un divieto; rinnovabile; un'infermità dichiarata dal medico (una vicenda del censimento) può far sospendere la licenza (AR-32).
- *Prova:* `VisitaTest`.
- *Grafica e suoni:* tabellone con le lettere, cuffie per il test dell'udito (suono sintetizzato).
- *Poggia su:* residents (medici), civic (l'ambulatorio c'è già), phone.

**[AR-10] La licenza in Questura, in tre passaggi.**
- *Giocatore:* la domanda allo sportello (eliminacode già presente), la pratica che «passa» ai Carabinieri per gli accertamenti, il ritiro del documento; l'attesa si vede sul telefono.
- *Città:* sportello della Questura di Trapani nelle ore d'ufficio; la stazione dei Carabinieri più vicina alla residenza svolge gli accertamenti; ogni passaggio può durare due-quattro giorni di gioco; **tempi compressi e dichiarati**.
- *Regole e dati:* esito negativo se in casellario ci sono condanne per reati gravi o violenza (vedi AR-32); se negativo, ricorso al Prefetto (messaggio, nessuna meccanica di pressione).
- *Prova:* `PraticaLicenzaTest` (tempi, esiti, ricorso).
- *Grafica e suoni:* sportelli già nel gioco, nuova modulistica come testo.
- *Poggia su:* justice, civic, phone, residents (impiegati).

**[AR-11] La catena dell'uso sportivo.**
- *Giocatore:* si iscrive alla sezione del Tiro a Segno, frequenta un corso di sicurezza, ottiene il certificato di idoneità al maneggio, poi il nulla osta; solo dopo può comprare un'arma da tiro (AR-12).
- *Città:* la sezione ha orari serali (martedì e giovedì dalle 18) e il sabato mattina; il direttore di tiro è un residente fisso; i soci sono pensionati, impiegati, una finanziera in congedo.
- *Regole e dati:* tessera annuale con quota; il certificato ha verifica annuale (fonte); la sezione di Trapani: **da verificare** (non confermata nelle fonti lette: usare un nome inventato per il luogo, «Sezione del Tiro a Segno di Trapani» come ente reale solo se confermata).
- *Prova:* `UsoSportivoTest` (ordine dei passaggi, scadenze).
- *Grafica e suoni:* tessera e tesserino; targa d'ingresso.
- *Poggia su:* economy, missions, residents, civic.

### I luoghi

**[AR-12] L'armeria con licenza.**
- *Giocatore:* entra in una bottega con le vetrine chiuse e il banco, mostra la licenza, firma il registro, compra solo ciò che il documento consente; non vede mai un'arma «esposta» in una vetrina.
- *Città:* due-tre armerie in provincia con **nomi inventati** (controllati contro le attività reali per non coincidere); orari 9-13 e 16-19:30, chiuse la domenica; allarme e saracinesca; l'armiere è un residente che rifiuta se manca un documento.
- *Regole e dati:* catalogo ridotto (le tre famiglie, scatole, custodie, cuffie, occhiali, giubbino ad alta visibilità, kit di pulizia); registro di carico e scarico come libro (fonte: art. 35); chiusura per un controllo della Questura una volta ogni due cicli (messaggio sul telefono); un furto in armeria è un caso d'indagine (AR-30).
- *Prova:* `ArmeriaTest` (rifiuto senza licenza, tetti, orari, registro coerente con le vendite).
- *Grafica e suoni:* interno in Blockbench (banco, scaffale chiuso, registro), insegna inventata; campanello e saracinesca sintetizzati.
- *Poggia su:* food/world (negozi), economy, usi (punti d'uso), arredi.

**[AR-13] La sezione del Tiro a Segno e il poligono.**
- *Giocatore:* corridoi di tiro con paraspalle, sagome di carta con i cerchi, la linea gialla; il direttore di tiro apre, spiega le regole, chiude con il fischio; si può affittare l'arma da tiro con la licenza o con il certificato (fonte).
- *Città:* il luogo è in un'area fuori centro (da scegliere nei dati); chi lo frequenta si vede la sera e il sabato; i vicini non lamentano colpi perché il poligono è interrato con le pareti insonorizzate (nel gioco: i suoni arrivano fuori molto attutiti).
- *Regole e dati:* regole di sicurezza come cartello (arma sempre rivolta verso il bersaglio, cessate il fuoco al fischio, nessuno avanti alla linea); un'infrazione porta un avvertimento, poi l'allontanamento e la nota sulla tessera. Chiuso nei giorni di memoria (AR-35).
- *Prova:* `PoligonoTest` (turni, avvertimenti, chiusura); anteprima della pianta senza il gioco.
- *Grafica e suoni:* fosso di sabbia, sagome, cuffie appese; il fischio e il clic sintetizzati.
- *Poggia su:* world (edificio), usi, residents, core.

**[AR-14] Le gare di tiro a segno.**
- *Giocatore:* una gara al mese: dieci colpi su una sagoma, punteggio dai cerchi; classifica sul tabellone; coppa e fascia per i primi tre.
- *Città:* la domenica mattina i soci gareggiano, i familiari guardano; la Gazzetta scrive il lunedì.
- *Regole e dati:* il punteggio dipende dalla distanza dal centro, dal rinculo e da un tempo massimo; nessuna ricompensa in denaro, solo stima e posto in classifica (come per il torneo dei rioni).
- *Prova:* `PunteggioBersaglioTest` (funzione pura da un punto d'impatto al punteggio); PNG dell'anteprima della sagoma con i cerchi.
- *Grafica e suoni:* sagoma con cerchi disegnata in Python; applauso dalla folla già presente.
- *Poggia su:* events, civic (Gazzetta), economy, residents.

**[AR-15] Il campo di tiro a volo.**
- *Giocatore:* le sagome sono piattelli lanciati da una macchina; con il fucile da caccia a due canne si prova a colpirne venticinque.
- *Città:* un circolo con un nome inventato su un terreno agricolo (luogo da scegliere); gare in primavera; si pranza con la famiglia.
- *Regole e dati:* licenza uso sportivo; punteggio 0-25; classifica per categoria.
- *Prova:* `TiroAVoloTest` (traiettoria deterministica con il seme del turno).
- *Grafica e suoni:* piattello arancione, macchina di lancio, colpo secco; sintesi.
- *Poggia su:* events, civic, economy.

**[AR-16] Il direttore di tiro e il corso di sicurezza.**
- *Giocatore:* un istruttore residente tiene una lezione di mezz'ora sulle regole di sicurezza con un esercizio guidato: tenere la canna alzata, aprire l'arma, passarla a un altro.
- *Regole e dati:* senza il corso non si ottiene il certificato (AR-11); il corso ha un test di tre domande; chi sbaglia riprova.
- *Prova:* `CorsoSicurezzaTest`.
- *Grafica e suoni:* un cartello con le regole, un modello didattico d'arma inerte.
- *Poggia su:* dialogue, residents, usi.

### Casa, trasporto, famiglia

**[AR-17] La denuncia di detenzione.**
- *Giocatore:* dopo l'acquisto o dopo aver ricevuto un'arma deve andare entro **tre giorni di gioco** alla stazione dei Carabinieri o in Questura; la ricevuta si conserva.
- *Città:* l'appuntato allo sportello controlla i documenti; se il giocatore tarda, riceve un messaggio il secondo giorno.
- *Regole e dati:* omessa denuncia = reato di gravità 1-2; sanzione amministrativa, sequestro cautelare dell'arma fino a regolarizzazione se il caso emerge in un controllo (AR-29).
- *Prova:* `DenunciaDetenzioneTest` (termine, ritardo, ricevuta).
- *Grafica e suoni:* modulo come testo; timbro sintetizzato.
- *Poggia su:* justice, core, phone.

**[AR-18] La custodia in casa.**
- *Giocatore:* l'arma si ripone in un armadietto con chiave o in una cassaforte (arredo nuovo); se la lascia sul tavolo o in macchina, il gioco avverte.
- *Città:* i familiari (bambini, anziani, ospiti) fanno parte della scena: un arma incustodita in casa dove ci sono minori è un'infrazione che i vicini e la famiglia notano.
- *Regole e dati:* «custodia diligente» come stato dell'arma (in armadietto chiuso: sì; in cantina aperta: no); il furto dell'arma da un'abitazione non custodita genera un caso d'indagine (AR-30) e una sanzione al proprietario; non c'è danno al giocatore.
- *Prova:* `CustodiaTest` (stati, eventi, sanzione).
- *Grafica e suoni:* armadietto, cassaforte con chiave, clic di serratura sintetizzato.
- *Poggia su:* arredi (punti d'uso in casa), realestate, residents (famiglia).

**[AR-19] Il trasporto dall'armeria a casa, dal poligono al poligono.**
- *Giocatore:* l'arma si porta scarica, in custodia, separata dalle scatole; con un documento di trasporto per il poligono; in macchina nel baule.
- *Città:* il posto di blocco del martedì e del sabato (già presente) controlla il baule; chi ha il documento passa con un sorriso; chi no vede l'arma sequestrata e una denuncia.
- *Regole e dati:* il «porto» è uno stato dell'oggetto (custodia/pronta), cambiabile solo nei luoghi autorizzati (AR-12, AR-13, AR-15); in città in stato «pronta» vale l'esibizione (AR-33).
- *Prova:* `TrasportoTest` + `PostoDiBloccoTest` esteso.
- *Grafica e suoni:* custodia rigida, chiusura con due scatti.
- *Poggia su:* vehicles (PostoDiBlocco), justice.

**[AR-20] Il fucile del nonno.**
- *Giocatore:* quando un anziano del censimento muore di vecchiaia (lutto già presente), la famiglia trova un fucile in casa; deve **denunciarlo entro tre giorni** e poi scegliere: cederlo a chi ha la licenza, depositarlo in armeria, farlo smaltire alla Questura; chi lo tiene senza denuncia ha un problema.
- *Città:* la nipote o il figlio parlano al giocatore (se ha simpatia) e chiedono consiglio: una scena sobria di famiglia.
- *Regole e dati:* nessun guadagno; il giocatore vede l'iter e impara; l'arma non diventa mai un oggetto a disposizione senza licenza.
- *Prova:* `EreditaArmaTest` (termini, scelta, esito).
- *Grafica e suoni:* il fucile nell'armadio, la fotografia del nonno cacciatore in cornice.
- *Poggia su:* residents (invecchiamento e lutto), phone, dialogue, justice.

**[AR-21] Il prestito tra amici.**
- *Giocatore:* un residente simpatico offre «Vuoi provare il mio fucile?» o chiede di tenerglielo per un giorno; la scelta giusta è rifiutare e spiegare che il prestito è vietato; chi accetta riceve un messaggio dal Carabiniere del paese e il caso passa in giustizia.
- *Regole e dati:* la cessione senza comunicazione è reato; il personaggio è un tipo di carattere con una debolezza (opportunista, ingenuo).
- *Prova:* `PrestitoArmaTest`.
- *Grafica e suoni:* niente di nuovo.
- *Poggia su:* dialogue, residents (carattere), justice.

### La caccia

**[AR-22] Il calendario venatorio del gioco.**
- *Giocatore:* il telefono mostra il calendario: preaperture, giornate, orari (alba/tramonto), specie, limiti; il tesserino regionale si compila con le uscite.
- *Città:* le giornate sono mercoledì, giovedì, sabato e domenica con un massimo di tre a settimana (da verificare sul calendario ufficiale); le regole cambiano per ATC e alle Egadi.
- *Regole e dati:* file `calendario.json` con la **stessa struttura** del calendario regionale (preaperture, giornate, specie con date e limiti giornalieri, deroghe per ATC); aggiornabile dal proprietario senza ricompilare; `CalendarioVenatorio.consentito(data, specie, ATC, ora)` pura.
- *Prova:* `CalendarioVenatorioTest` (ogni specie, ogni giorno della settimana, ogni ATC); un grafico PNG dell'anno venatorio.
- *Grafica e suoni:* un'app «Carniere» con il tesserino; nessun suono.
- *Poggia su:* phone, events, viaggi (province), core.

**[AR-23] La fauna cacciabile e quella protetta.**
- *Giocatore:* nei campi, nei boschi e sulle colline incontra animali con comportamenti propri (fuga, stormi); per colpire deve riconoscerli: un libretto di guida mostra le silhouette e il verso.
- *Città:* gli agricoltori dicono dove ci sono i conigli e le quaglie; la volpe è un problema per i pollai.
- *Regole e dati:* specie cacciabili dal calendario (colombaccio, quaglia, merlo, tordi, beccaccia, coniglio selvatico, volpe e cinghiale a squadre); specie tutelate (lepre italica, coturnice di Sicilia, rapaci, fenicotteri e uccelli delle saline) che non si possono prelevare: colpirle è reato (AR-28); «Specie cacciabili: da verificare» a ogni decreto.
- *Prova:* `FaunaTest` (tabelle, stagioni, densità per ATC).
- *Grafica e suoni:* modelli animali in Blockbench con animazioni di volo; versi sintetizzati.
- *Poggia su:* world (campagna), sound, usi.

**[AR-24] Gli ATC e le zone vietate.**
- *Giocatore:* sulla mappa del telefono vede le zone di caccia (TP1, TP2), le Egadi (TP3), e le zone vietate: oasi, riserve (Zingaro, Saline, Cofano), vicinanze di case e strade; cartelli a bordo campo.
- *Regole e dati:* l'ammissione a un ATC (tetto di densità dal decreto) limita quanti cacciatori giocatori ci sono per ogni giornata; distanze minime da edifici e strade: **da verificare** nell'art. 21 della legge 157/1992; la mappa è generata dai confini OSM.
- *Prova:* `ZoneCacciaTest` (punto dentro/fuori) e una mappa PNG con le zone.
- *Grafica e suoni:* cartello tipico «Zona di ripopolamento e cattura», «Oasi di protezione», modelli in Blockbench.
- *Poggia su:* world, civic, viaggi.

**[AR-25] Il mattino della caccia.**
- *Giocatore:* alle cinque di un sabato di ottobre parte con i compagni, un cane, il termos; torna a mezzogiorno con quello che il carniere permette.
- *Città:* al bar di campagna si beve un caffè prima dell'alba; i colpi lontani si sentono ovattati; chi ha il cane da cerca lo chiama; le donne di casa aspettano al ritorno per il pranzo.
- *Regole e dati:* il carniere con tetto giornaliero per specie; il cane (entità) che trova e riporta (animazione già prevista nei modelli); orario dall'alba mezz'ora prima al tramonto (da verificare).
- *Prova:* `CarniereTest`.
- *Grafica e suoni:* silhouette in controluce, cane da cerca, baccano di stormi sintetizzato.
- *Poggia su:* food (cucina), residents, phone, events.

**[AR-26] La cacciagione in cucina e a tavola.**
- *Giocatore:* porta la cacciagione a una cucina e prepara un piatto (coniglio, cinghiale, tordo in umido: **da verificare i piatti della provincia**); si regala o si mangia; **non si vende** (niente mercato clandestino).
- *Regole e dati:* tre ricette in più nel catalogo della cucina; il coniglio ha la sua stagione; chi caccia fuori stagione non può cucinare (la carne «da bracconaggio» non entra nelle ricette).
- *Prova:* `RicetteCacciagioneTest`.
- *Grafica e suoni:* nulla di cruento, solo il piatto.
- *Poggia su:* food, usi.

**[AR-27] La battuta a squadre.**
- *Giocatore:* entra in una squadra per cinghiale o volpe con caposquadra, posti, giubbino ad alta visibilità, comunicazione preventiva (messaggio alla Regione).
- *Città:* massimo dieci squadre al giorno in provincia (2025-26) con 6-35 cacciatori; il caposquadra è un residente che dà le regole.
- *Regole e dati:* postazioni a turno, silenzio radio, nessun tiro fuori dall'arco assegnato; chi esce dalla postazione viene richiamato e allontanato; chi non comunica la battuta è escluso dal calendario successivo [8, 9].
- *Prova:* `BattutaTest` (assegnazioni, esclusione).
- *Grafica e suoni:* giubbino arancione, corni sintetizzati.
- *Poggia su:* events, dialogue, phone.

### Bracconaggio, vigilanza, giustizia

**[AR-28] I reati dell'ambito armi.**
- *Giocatore:* il Fascicolo (app) elenca i nuovi capi: omessa denuncia di detenzione (1), omessa custodia (1), richiamo vietato (2), caccia fuori periodo (3), caccia a specie protetta (3), caccia in area protetta (3), sparo in luogo vietato (3), porto di arma senza licenza o fuori dai casi (3), cessione senza comunicazione (3); nessun capo per colpi su persone se `dannoAPersone` è falso.
- *Regole e dati:* le gravità si innestano nella tabella di `JUSTICE.md`; le **pene accessorie** (revoca della licenza, confisca dell'arma e dei richiami) sono come per i reati già presenti; le cifre delle ammende **vanno prese dal testo vigente** (fonte 13, da verificare).
- *Prova:* `ReatiArmiTest`, esteso su `Court.decide`.
- *Grafica e suoni:* niente.
- *Poggia su:* justice, phone (Fascicolo).

**[AR-29] La guardia forestale e il bracconiere.**
- *Giocatore:* con il ruolo di forze dell'ordine o di guardia forestale (nuovo mestiere) può pattugliare le campagne al mattino e verificare tesserini, giornate, specie; un controllo è una breve scena con il dialogo.
- *Città:* il Corpo forestale della Regione ha un nucleo a Trapani; con i Carabinieri forestali vigila su Erice, Zingaro, saline; i controlli notturni di fine stagione.
- *Regole e dati:* il bracconiere è un residente con un debole per le scorciatoie (carattere); la multa e il sequestro del richiamo vietato; il giocatore che caccia illegalmente subisce la stessa cosa.
- *Prova:* `ControlloVenatorioTest` (esiti per documento/giornata/specie).
- *Grafica e suoni:* divisa generica; il fuoristrada del Corpo; un richiamo sintetizzato che suona nel buio.
- *Poggia su:* justice, vehicles, residents, viaggi.

**[AR-30] Il caso del bracconaggio (indagine).**
- *Giocatore:* un nuovo tipo di caso: «Colpi fuori stagione nella campagna di…»; testimoni (contadino, pastore), indizi (bossoli, piume, un richiamo), sospettati con alibi; la bacheca già c'è.
- *Regole e dati:* `CaseGenerator` ottiene un modulo `CasoBracconaggio`; nessuna istruzione sul come si fa; gli elementi sono procedure e voci; esito: denuncia e processo.
- *Prova:* `CasoBracconaggioTest` (solo un colpevole compatibile con tutti gli elementi, come per gli altri casi).
- *Grafica e suoni:* tracce di fango e tabelle di bosco.
- *Poggia su:* investigation, justice, residents.

**[AR-31] La perquisizione e il sequestro.**
- *Giocatore:* se un controllo lo porta in tribunale, arriva un decreto di perquisizione scritto: due agenti vengono a casa a verificare le armi denunciate e la custodia; quello che non è in regola viene sequestrato; il giocatore è libero di restare e di chiamare l'avvocato.
- *Città:* i vicini guardano; il gioco non mostra violenza; un tono sobrio.
- *Regole e dati:* solo per casi con elementi sufficienti (almeno tre) o su ordine del magistrato nel processo; la casa è un lotto già presente; nessuna distruzione di oggetti; gli oggetti sequestrati sono registrati.
- *Prova:* `PerquisizioneTest`.
- *Grafica e suoni:* il verbale come carta.
- *Poggia su:* justice, realestate, investigation.

**[AR-32] La revoca e la sospensione della licenza.**
- *Giocatore:* dopo una condanna o un provvedimento amministrativo la licenza è revocata o sospesa; le armi vanno depositate in armeria o consegnate.
- *Regole e dati:* la condanna per i reati dell'AR-28 e per violenza; la sospensione per un'infermità o per un caso in corso; la riabilitazione dopo un periodo.
- *Prova:* `RevocaLicenzaTest`.
- *Grafica e suoni:* il messaggio del Questore, sobrio.
- *Poggia su:* justice (casellario), phone.

### I cittadini reagiscono

**[AR-33] Paura, fuga e saracinesche.**
- *Giocatore:* se un'arma è «pronta» in luogo pubblico (fuori dalle zone autorizzate), i passanti si allontanano, i bambini sono presi in braccio, i negozianti abbassano la saracinesca e mettono il cartello «chiuso».
- *Città:* i testimoni entro il raggio di giustizia chiamano il 112 dopo tre-otto secondi (più in fretta che per gli altri reati); chi è del carattere pauroso fugge, chi è onesto resta a distanza e chiama; i membri delle organizzazioni **non** chiamano mai.
- *Regole e dati:* gravità 3, livello di ricerca al fermo non violento, come ora; la pattuglia chiede «Posi l'arma e parliamo» e il giocatore deve riporla; poi fermo senza forza.
- *Prova:* `ReazioneArmaTest` (funzione pura dal tipo di carattere ai gesti).
- *Grafica e suoni:* animazioni di fuga e di chiusura di saracinesca; voci dei dialoghi (siciliano con sottotitolo).
- *Poggia su:* residents, dialogue, justice, world.

**[AR-34] Mai i colpi di Capodanno.**
- *Giocatore:* chi spara in aria a mezzanotte (o minaccia di farlo) vede arrivare la pattuglia in pochi secondi; la licenza è sospesa.
- *Città:* il sindaco e la Polizia locale ricordano ogni anno il divieto; gli spari non sono tradizione ma reato e pericolo; il tema è raccolto nello studio sui fuochi e sui petardi; qui è solo la regola.
- *Regole e dati:* reato «sparo in luogo vietato» (AR-28) con il livello di ricerca; nessuna ricompensa; il rifiuto è la scelta lodata dal vicinato.
- *Prova:* `CapodannoArmiTest`.
- *Grafica e suoni:* un cartello del Comune; il suono dei colpi non è prodotto.
- *Poggia su:* events, civic, justice.

**[AR-35] La memoria delle vittime e le armi.**
- *Giocatore:* nei giorni di memoria (21 marzo, la ricorrenza di Pizzolungo — il 2 aprile, da verificare nella scheda della Memoria — e le altre già presenti) il poligono è chiuso, le armerie abbassano le saracinesche, nessun colpo in città; il telefono lo spiega con un rispetto sobrio.
- *Regole e dati:* un elenco di date in dati (non ricompilato); in quei giorni il modulo armi è sospeso e nessuna battuta si svolge.
- *Prova:* `GiorniMemoriaTest`.
- *Grafica e suoni:* un nastro nero sulle porte.
- *Poggia su:* civic (Memoria), events.

### Forze armate, protezioni

**[AR-36] La protezione come oggetti semplici.**
- *Giocatore:* giubbotto operativo (forze dell'ordine e militari), casco da addestramento, cuffie e occhiali del poligono, giubbino ad alta visibilità; ciascuno con un valore di protezione piccolo (0-10) e un effetto reale nelle sole situazioni di gioco dove serve.
- *Regole e dati:* il giubbotto vale come uniforme e riduce solo i danni dell'**opzione** `dannoAPersone`, delle cadute nel percorso di addestramento e degli urti; nessuna cifra reale (livelli di protezione, standard, spessori); cuffie e occhiali riducono il rumore e il fastidio al poligono; il giubbino arancione è richiesto per la battuta a squadre (da verificare).
- *Prova:* `ProtezioniTest` (somma dei valori, tetto).
- *Grafica e suoni:* modelli generici in Blockbench, texture disegnate; nessun marchio, nessuna sigla.
- *Poggia su:* core (inventario), usi, economy.

**[AR-37] Le armi di servizio come fodero e basta.**
- *Giocatore:* gli agenti portano un fodero visibile con un'arma di servizio generica, ma non la estraggono mai contro il giocatore; chi si avvicina vede il dettaglio.
- *Città:* la sera i carabinieri del posto di blocco hanno il fodero chiuso; l'immagine è sobria.
- *Regole e dati:* nessun colpo, nessuna animazione di sparo da parte dei PNG; la regola di `JUSTICE.md` («gli agenti non usano armi») resta; il fodero è una skin dell'uniforme.
- *Prova:* `UniformiTest` (nessun comportamento di fuoco assegnato ai PNG).
- *Grafica e suoni:* dettaglio di cuoio e velcro disegnato in Python.
- *Poggia su:* personaggi, residents, justice.

**[AR-38] I simulacri dell'addestramento militare.**
- *Giocatore:* durante il servizio militare (studio sulle forze armate) si lavora con attrezzi inerti da addestramento, compresa una sagoma «bomba da esercitazione» che non esplode: si lancia in una buca segnata e il punteggio dipende dalla distanza; compare un tonfo e una bandierina.
- *Regole e dati:* solo dentro il percorso militare; non si porta fuori dal poligono della caserma, non si compra, non si fabbrica; nessun effetto di esplosione né danno; nessuna istruzione sull'uso reale.
- *Prova:* `AddestramentoTest` (l'oggetto non esce dal luogo; nessun danno).
- *Grafica e suoni:* forma generica verde con una gola; un tonfo sordo sintetizzato.
- *Poggia su:* core, usi, studio sulle forze armate, civic.

**[AR-39] L'esercitazione a fuoco simulato.**
- *Giocatore:* nel poligono militare un'esercitazione con proiettili «a vernice» (macchie colorate sul bersaglio e sui compagni, nessun danno); i punti dipendono da protezione e copertura.
- *Regole e dati:* solo nel luogo dedicato; gli oggetti di protezione contano qui.
- *Prova:* `EsercitazioneTest`.
- *Grafica e suoni:* macchie di colore, voci.
- *Poggia su:* studio sulle forze armate, core.

### Società, economia, mestieri

**[AR-40] L'armiere come mestiere.**
- *Giocatore:* può lavorare in un'armeria come garzone dal mastro: controlla i documenti, registra le vendite, pulisce le vetrine; la carriera a tre gradi come per gli altri mestieri.
- *Regole e dati:* nel catalogo dei mestieri (`mestieri/catalogo.json`) il turno di due ore, gesti sugli arredi (registro, banco, scaffale), niente vendita senza documento.
- *Prova:* esteso `MestieriTest`.
- *Grafica e suoni:* il registro come libro, il banco.
- *Poggia su:* mestieri, economy.

**[AR-41] La guardia giurata.**
- *Giocatore:* un lavoro alla banca o alla gioielleria: controllo accessi, rapporto; il fodero è visibile; il decreto prefettizio è nel documento (da verificare la procedura).
- *Regole e dati:* nessun uso dell'arma; esito di gioco legato alla cortesia e al controllo.
- *Prova:* `GuardiaGiurataTest`.
- *Grafica e suoni:* divisa generica.
- *Poggia su:* residents, economy, justice.

**[AR-42] Le associazioni dei cacciatori e quelle ambientaliste (inventate).**
- *Giocatore:* un'«associazione cacciatori» che organizza ripopolamenti e corsi e un'associazione ambientalista che fa censimenti e denunce; si può far parte dell'una, dell'altra o di nessuna; un dialogo tra le due al tavolo del Comune.
- *Città:* l'assemblea il primo sabato del mese; la Gazzetta ospita entrambe le voci (come nelle pagine «A confronto»).
- *Regole e dati:* nessuna parte vince; l'ISPRA (ente reale) dà il parere sul calendario; il gioco mostra la controversia del calendario sospeso senza prendere parte.
- *Prova:* `AssociazioniTest`.
- *Grafica e suoni:* due sedi, due volantini.
- *Poggia su:* civic, events, dialogue.

**[AR-43] Il calendario che cambia: quando il TAR sospende la caccia.**
- *Giocatore:* un evento: dopo un ricorso la caccia viene sospesa per qualche giorno; il tesserino non vale; il telefono avvisa.
- *Regole e dati:* evento raro, a settimane; i giocatori che cacciano durante la sospensione sono in infrazione; l'evento finisce quando arriva il decreto nuovo.
- *Prova:* `SospensioneCacciaTest`.
- *Grafica e suoni:* un comunicato in Gazzetta.
- *Poggia su:* events, civic.

### Ambiziose

**[AR-44] L'elicottero e il volo della Forestale.**
- *Giocatore:* il controllo dall'alto delle campagne nel periodo di caccia; l'elicottero compare sopra una zona e un messaggio dice dov'è stato visto qualcosa.
- *Regole e dati:* nessuna azione armata; solo rilevamento.
- *Prova:* `VoloForestaleTest`.
- *Grafica e suoni:* sagoma e rotori sintetizzati.
- *Poggia su:* vehicles, justice (c'è già un elicottero sui casolari).

**[AR-45] La stagione in tutta la provincia.**
- *Giocatore:* ogni paese ha le sue campagne e il suo cacciatore tipico (Salemi, Alcamo, Marsala, Mazara, Castelvetrano, Erice); le Egadi hanno regole più strette; Pantelleria ha il suo ATC.
- *Regole e dati:* ogni ATC un file di zone e specie; densità di cacciatori per ATC.
- *Prova:* `AtcProvinciaTest`.
- *Grafica e suoni:* mappe.
- *Poggia su:* viaggi, world.

**[AR-46] Il tiratore del bene confiscato (storia sportiva).**
- *Giocatore:* una storia di riscatto: un ex-ragazzo a rischio, indirizzato al tiro a segno da un istruttore volontario, impara disciplina e regole; il Comune riassegna al Tiro a Segno un locale confiscato per un corso per ragazzi (vedi legge «Liberi di scegliere»).
- *Regole e dati:* nessuna ricompensa in denaro, solo stima; i ragazzi minorenni **non** usano armi (solo bersagli con arco nei laboratori, o niente).
- *Prova:* `RiscattoSportivoTest`.
- *Grafica e suoni:* la sala dei ragazzi, la coppa.
- *Poggia su:* civic (beni confiscati), racket, usi.

## 5. Rischi e tutele

- **Contenuti e tutele esistenti.** `ContenutiTest` oggi cerca «armi e droghe»; va cambiato con un elenco di eccezioni per i soli file del modulo armi e un test che verifica l'assenza di marchi, modelli, calibri, parole di esplosivi, nomi di boss e riferimenti a organizzazioni nel modulo.
- **Armi e organizzazioni.** Le organizzazioni (fittizie) **non hanno** armi, non le usano, non le comprano: un test su `FactionsTest` lo fissa. Il mercato clandestino non esiste (NapuliCraft lo conferma tra le idee escluse).
- **Esplosivi e Pizzolungo.** Nessun esplosivo nel modulo; le uniche eccezioni sono i simulacri inerti dell'AR-38, con tonfo e bandierina, senza effetti sul terreno. Una voce della Memoria ricorda la strage di Pizzolungo e il modulo armi si sospende nei giorni di memoria (AR-35).
- **Istruzioni nel mondo reale.** Nessuna voce spiega come comprare, fabbricare, modificare o convertire. Le regole di gioco sono astratte (un'arma, una licenza, un conteggio). Le licenze si descrivono per ufficio, documento e termine; le fonti sono pubbliche.
- **Violenza.** Niente sangue; niente colpi contro persone; la fauna cacciabile non mostra ferite, cade con un'animazione sobria; la caccia è regolata, non glorificata; il bracconaggio ha sempre conseguenze.
- **Fonti e verifiche.** Le date del calendario sono incerte (sospensioni e ricorsi): il gioco ha un file di dati e un avviso «da verificare»; le sanzioni vigenti vanno controllate in Gazzetta Ufficiale; le norme sui limiti di distanza da case e strade vanno lette nel testo.
- **Persone reali e marchi.** Armerie, circoli e associazioni hanno nomi inventati e vengono controllati contro quelli reali; nessuna persona reale compare come armiere o cacciatore; gli enti (Questura, Carabinieri, Corpo forestale, UITS, ISPRA, Regione) restano con il loro nome.
- **Minori.** Nessun minorenne maneggia armi; la modalità scuola spegne il modulo.
- **Piattaforme.** Vedi sezione 6.
- **Prestazioni.** Entità di fauna e animazioni di fuga seguono il budget del gioco (`docs/PERFORMANCE.md`); il calendario e le zone sono dati in memoria.
- **Percezione.** Il tema armi può essere letto male: la presentazione dice «caccia regolata e tiro sportivo», non «sparare».

## 6. Domande per il proprietario

1. **Pubblicazione:** il modulo armi nella build pubblica è **spento di default** (accensione alla creazione del mondo) o va in un **file separato**? Le regole di Modrinth vietano contenuti violenti e che promuovono la violenza, ma non citano le armi; CurseForge può respingere ciò che la moderazione ritiene inadatto [24, 25]. Per Minecraft le linee guida specifiche sono **da verificare** prima del caricamento.
2. **Armi contro persone:** confermi che il default resta «mai» (`dannoAPersone=false`), o vuoi un'opzione per server di soli adulti? Se sì, con quali limiti?
3. **Cacciare con il cane e la cacciagione in cucina:** va bene che la cacciagione si cucini e si regali ma non si venda?
4. **Fauna:** quali animali cacciabili vuoi vedere nel gioco (quaglia, colombaccio, tordi, coniglio, volpe, cinghiale)? Le specie tutelate (lepre italica, coturnice) compaiono solo come «da non toccare»?
5. **Poligono e circolo di tiro a volo:** vuoi i luoghi reali (sezione del Tiro a Segno di Trapani, se confermata) o luoghi inventati su terreni a tua scelta?
6. **Gara di tiro:** premi in denaro piccoli o solo stima?
7. **Esame e Questura:** la durata compressa va bene (cinque cicli di gioco per cinque anni)?
8. **Memoria:** quali giorni sospendono il modulo (21 marzo, 2 aprile, altri)?
9. **Forze dell'ordine:** vuoi che gli agenti portino un fodero visibile (AR-37)?

## 7. Fase proposta per la roadmap

```markdown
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
```

## 8. Fonti (solo come fonti, nessun testo copiato)

Fonti (solo come fonti, nessun testo copiato)

1. https://www.regione.sicilia.it/system/files/2026-12/CV%202026-2027%20residuale.pdf (calendario venatorio residuale 2026-2027; testo non estraibile dalla pagina letta, date da verificare)
2. https://www.greenme.it/?p=1498089 (sentenza del TAR, nuovo decreto del 10 novembre, ricorsi)
3. https://www.lasicilia.it/news/cronaca/3042087/approvato-in-sicilia-il-calendario-venatorio-2026-2027-preaperture-dal-2-settembre.html (calendario approvato, preaperture)
4. https://www.regione.sicilia.it/system/files/2026-09/D.A.%20n.244_Gab_2026_Isole_Egadi_2026_2027.pdf (Egadi 2026-2027)
5. https://www.regione.sicilia.it/sites/default/files/2026-04/DDG%201191%20del%2030%20Aprile%202026%20%20%20densita%20ven_2026_signed_signed.pdf (densità venatoria)
6. https://regione.sicilia.it/istituzioni/regione/strutture-regionali/assessorato-agricoltura-sviluppo-rurale-pesca-mediterranea/dipartimento-sviluppo-rurale-territoriale/altri-contenuti/faunistico-venatorio/2019/trapani (ATC di Trapani)
7. https://regione.sicilia.it/index%2ephp/system/files/2025-10/D.A.%20n.186_Gab_2025_Lepre%202025%20e%20allegato.pdf (lepre italica)
8. https://www.regione.sicilia.it/sites/default/files/2025-09/ALLEGATO%20A%20dispos.%20n.%204%20del%2030-09-25%20caccia%20al%20Cighiale%20in%20battute%20a%20squadre%202025-26_signed%20%281%29.pdf (cinghiale a squadre)
9. https://www.regione.sicilia.it/sites/default/files/2022-09/19%20settembre%202022%20-%20ST%20TP%20-%20Allegato%20A%20Disposizione%20n.%203%20del%2014-09-2022%20regolamento%20caccia%20alla%20Volpe%20a%20squadre%20stagione%20venatoria%202022-23%20provincia%20di%20Trapani%20---.pdf (volpe a squadre, Trapani)
10. https://www.regione.sicilia.it/la-regione-informa/caccia-operazione-antibracconaggio-trapani (operazione antibracconaggio a Trapani)
11. https://regione.sicilia.it/istituzioni/regione/strutture-regionali/assessorato-territorio-ambiente/comando-corpo-forestale-regione-siciliana/organizzazione/servizio-16 (Corpo forestale, strutture)
12. https://www.regione.sicilia.it/la-regione-informa/bracconaggio-corpo-forestale-sequestra-richiami-illegali-nel-siracusano (operazione sui richiami illegali)
13. https://www.diritto.it/caccia-e-bracconaggio-nuove-sanzioni-penali-nel-ddl/ (sanzioni, dossier su una proposta di riforma; da verificare sul testo vigente) e https://www.lexced.com/norma/art-30-l-157-1992/
14. https://www.regione.lazio.it/sites/default/files/documentazione/2025/Legge-157-11-febbraio-1992.pdf (testo della legge 157/1992)
15. https://questure.poliziadistato.it/statics/02/elenco-documentazione-per-pa-ce-no-1-2.doc?lang=it (documentazione per la licenza di porto di fucile per uso caccia)
16. https://www.studiocataldi.it/articoli/31374-porto-di-fucile-uso-caccia-i-requisiti.asp (requisiti del porto per caccia; fonte divulgativa)
17. https://www.studiocataldi.it/articoli/19927-armi-la-licenza-per-il-tiro-a-volo-e-il-tiro-a-segno-come-fare-la-domanda.asp (tiro a volo e tiro a segno; fonte divulgativa)
18. https://www.brocardi.it/testo-unico-pubblica-sicurezza/titolo-ii/capo-iv/art38.html (art. 38 TULPS)
19. https://www.all4shooters.com/it/tiro/legge/guida-normativa-in-materia-di-armi-limiti-detentivi-e-modalita-di-custodia-delle-armi/ (custodia; fonte divulgativa)
20. https://www.all4shooters.com/it/tiro/legge/armi-ereditate-come-comportarsi/ (armi ereditate; fonte divulgativa)
21. https://brocardi.it/testo-unico-pubblica-sicurezza/titolo-ii/capo-iv/art31.html (art. 31 TULPS, licenza di armeria)
22. https://prefettura.interno.gov.it/sites/default/files/9/2024-09/mod_trasporto_armi_tiro_a_segno.pdf (modulo della Prefettura per il trasporto verso il tiro a segno)
23. https://www.lasicilia.it/news/cronaca/1308299/in-sicilia-nessun-allarme-sulle-armi-al-poligono-si-spara-in-sicurezza.html (poligono in Sicilia) e https://www.uits.it (Unione Italiana Tiro a Segno)
24. https://modrinth.com/legal/rules (Content Rules di Modrinth)
25. https://support.curseforge.com/support/solutions/articles/9000197279 (regole dei progetti di CurseForge) e https://support.curseforge.com/en/support/solutions/articles/9000197998--curseforge-website-rules
26. https://support.curseforge.com/support/solutions/articles/9000220127-moderation-guidelines-for-the-sims-4 (esempio di linee guida di un altro gioco)
27. https://www.certifico.com/id/16931 (decreto del Ministero della Sanità del 28 aprile 1998)
28. https://www.regione.sicilia.it/la-regione-informa/caccia-aree-protette-9-denunce-nel-palermitano (caccia in aree protette)
29. https://legal.overwolf.com/docs/curseforge/mod-authors-terms (termini degli autori di mod su CurseForge)
