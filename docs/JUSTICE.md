# Forze dell'ordine e giustizia

> Il sistema è semplificato e non insegna nulla su come commettere reati: i reati sono etichette con una gravità. Gli agenti non usano armi né violenza: il fermo avviene restando accanto al giocatore. Con il modulo della fase 29 acceso polizia, carabinieri e finanza hanno alla cintura una fondina chiusa ([ARMI.md](ARMI.md)): è un pezzo della divisa, non contiene niente, nessuno la apre mai, e `UniformiTest` lo controlla.

## Reati e testimoni

| Reato | Gravità | Quando |
|---|---|---|
| Aggressione | 2 | colpire un cittadino |
| Resistenza a pubblico ufficiale | 3 | colpire un agente |
| Danneggiamento | 1 | (predisposto per le prossime versioni) |
| Estorsione | 3 | (predisposto per il "Sistema della Busta") |
| Omicidio | 5 | solo se i cittadini non sono invulnerabili (`gameplay.npcsInvulnerable: false`) |
| Inosservanza degli obblighi del giudice | 2 | lavori di pubblica utilità o obbligo di firma non rispettati |

Le feature segnalano un reato con l'evento `TrapaniEvents.CRIME_COMMITTED`. Più colpi allo stesso cittadino entro 10 secondi contano come un solo episodio.

**Testimoni**: i cittadini materializzati entro `justice.witnessRadius` blocchi (20) con vista libera sul giocatore.
- Un **agente** (di qualsiasi forza) che vede il reato fa scattare subito la denuncia.
- Un **civile** chiama il 112 dopo 5–15 secondi, con una probabilità che dipende dal carattere: più alta se *onesto* o *pettegolo*, più bassa se *pauroso*, *opportunista*, *diffidente* o amico del giocatore (simpatia ≥ 40). La **vittima** denuncia quasi sempre, a meno che non sia molto legata al giocatore.
- I membri delle **organizzazioni non chiamano mai** la polizia (omertà).

## Livello di ricerca

Ogni denuncia va nel **casellario** (stato "denunciato") e alza il livello di ricerca (0–5 stelle, nel profilo del giocatore): almeno pari alla gravità, +1 per ogni denuncia successiva. L'HUD mostra **RICERCATO ★★★☆☆**.

Il livello scende di una stella ogni `justice.heatDecaySeconds` secondi (90) in cui nessun agente ti vede. Fuori da Trapani il livello resta com'è.

## Pattuglie

Anche senza ricercati, due agenti in servizio (Polizia o Carabinieri del censimento, in divisa) percorrono avanti e indietro il **marciapiede della via principale più vicina** al giocatore: un tratto di circa 90 blocchi, calcolato sulla geometria reale della via (`PatrolDirector.stretch`, coperto da `PatrolRouteTest`), con il capo pattuglia davanti e il collega che lo segue. Entrano in scena dall'estremità più lontana del tratto, non dal nulla accanto a te.
- Sono spesso i primi testimoni di un reato: se diventi ricercato la pattuglia si scioglie e i due agenti, già vicini, sono i primi a inseguirti.
- Quando ti allontani (oltre 140 blocchi) o sali su un veicolo tornano alle loro attività; una nuova pattuglia può comparire dopo un minuto.
- Disattivabili con `justice.patrols: false` in `config/trapani-mafia.json`.

## Inseguimento e fermo

- Agenti in campo: 1 con 1–2 stelle, 2 con 3–4, 3 con 5. Sono residenti reali della **Polizia di Stato** e dei **Carabinieri in servizio**: prima quelli già in strada vicino a te, altrimenti uno compare a ~22 blocchi alle tue spalle. Ti seguono a passo svelto («Fermo! Polizia!», «Alt, Carabinieri!»). Correndo e spezzando la linea di vista puoi far perdere le tue tracce.
- **Fermo**: un agente che ti resta accanto per 2 secondi ti ferma. Puoi anche **consegnarti**: parla con qualsiasi agente e scegli «Mi consegno» (le accuse pesano un punto in meno).
- Al fermo il livello di ricerca si azzera, le denunce diventano "contestate", gli oggetti delle missioni illegali (il pizzino) vengono **sequestrati** e vieni portato davanti alla **centrale reale più vicina** (14 caserme e commissariati dai dati OSM).

## In centrale
**Nei paesi** (`Places`, 25 dicembre 2026): la centrale è la stazione più vicina, anche in provincia; il tribunale è quello del circondario, Marsala per Marsala, Mazara, Castelvetrano, Campobello, Petrosino, Salemi, Vita e Pantelleria, Trapani per gli altri. Dove c'è, le cause piccole vanno dal giudice di pace.


Schermata "Stato di fermo": luogo, agente, capi d'imputazione con gravità e testimoni, precedenti, difesa. Opzioni:
- **Nomina un avvocato di fiducia** (`justice.lawyerFeeCents`, € 150): un avvocato vero del censimento (se ne conosci uno, lui), che ti scrive sul telefono e finisce nei contatti. Migliora le probabilità di assoluzione e allarga la sospensione condizionale.
- **Oblazione** (solo reati lievi, gravità totale ≤ 2, nessun precedente): paghi `gravità × justice.fineCentsPerPoint` (€ 100 a punto) e il procedimento si estingue.
- **Processo per direttissima**: vieni portato al **Tribunale di Trapani** (palazzo reale dai dati OSM).

## In tribunale

Giudice e pubblico ministero sono magistrati del censimento. Dichiarazione:
- **Ammetto le mie responsabilità**: condanna certa, pena ridotta di un terzo (come nel patteggiamento).
- **Mi dichiaro innocente**: decidono le prove. Probabilità di assoluzione = 55% − 7% per testimone − 6% per precedente + 20% con un avvocato di fiducia (tra 5% e 85%).
- **Collaboro con la giustizia** (solo membri di un'organizzazione): pena ridotta della metà (la legge dice da un terzo alla metà, art. 416-bis.1, comma 3, c.p.; fino alla v0.10 il gioco dava due terzi), espulsione dall'organizzazione, reputazione con la giustizia +30, segno sul profilo, un messaggio minaccioso da un numero sconosciuto e uno della Procura.

## Pene (`Court.decide`, coperto da `CourtTest`)

Punti = gravità × riduzione (× 1,25 con precedenti), arrotondati.

| Punti | Pena |
|---|---|
| 1–2 | **multa** (€ 100 a punto); chi non può pagare la converte in lavori di pubblica utilità |
| 3–4 | **lavori di pubblica utilità**: 30 secondi a punto passati nella spiaggia o nel parco reale più vicino (missione "Lavori di pubblica utilità", entro due giorni) |
| 5+ senza precedenti (fino a 7, 8 con avvocato) | **pena sospesa** (sospensione condizionale): resta nel casellario |
| oltre | **detenzione**: 40 secondi di gioco a punto; con al massimo un precedente si può pagare una **cauzione** (€ 300 a punto) in cambio dell'**obbligo di firma** in centrale entro il giorno dopo |

Ogni condanna conta come precedente e abbassa la reputazione con la giustizia (−2 per punto).

## Detenzione

Il giocatore sconta la pena in una cella di una piccola **sezione detentiva** costruita una sola volta, su richiesta, in aperta campagna a sud-est della città generata (lontano dalle costruzioni dei giocatori). Durante la detenzione la modalità di gioco è **Avventura** (niente da rompere o piazzare); chi prova a uscire viene riportato in cella. Il tempo scorre solo mentre il giocatore è collegato. Alla fine la modalità precedente viene ripristinata e il giocatore si ritrova davanti alla **Casa Circondariale di Trapani** reale.

## Multiplayer

I giocatori con il ruolo **Forze dell'ordine** fermano un giocatore ricercato cliccandolo (reputazione con la giustizia +5). Chi si disconnette durante il procedimento lo ritrova in centrale al rientro.

## Strumenti

- Telefono → app **Fascicolo**: livello di ricerca, detenzione, condanne, casellario con esito di ogni reato.
- `/trapani giustizia`: la tua situazione. Admin: `/trapani giustizia ricercato <0-5>`, `/trapani giustizia libera`.
- Configurazione: sezione `justice` di `config/trapani-mafia.json` (`enabled`, `heatDecaySeconds`, `witnessRadius`, `detentionSecondsPerPoint`, `fineCentsPerPoint`, `lawyerFeeCents`).

## Indagini (forze dell'ordine e giornalisti)

Chi ha il ruolo **Forze dell'ordine** o **Giornalista** riceve un **caso** ogni mattina (dalle 7:30, se non ne ha uno aperto), dopo il primo turno o con `/trapani indagine`.

- **Casi** (`CaseGenerator`, coperto da `CaseGeneratorTest`): furto in un negozio reale, truffa a un anziano nella sua via, pressioni sui commercianti (il colpevole, se possibile, è un membro di un'organizzazione), **truffa online** seguita dalla **Polizia Postale** (parte lesa un adulto a casa sua; gli elementi diventano la voce al telefono, il mestiere dichiarato, la via dove è stata comprata la scheda telefonica, le iniziali dell'intestatario del conto, il bar dalla cui rete partivano i messaggi; nessun dettaglio su come si commette una truffa). Parte lesa, colpevole e due **sospettati civetta** sono residenti del censimento: i sospettati condividono alcune caratteristiche con il colpevole, ma ognuno viene escluso da almeno un elemento.
- **Elementi** (5): tre **testimoni** che abitano o lavorano vicino al luogo (sesso ed età approssimativa, mestiere, via di casa) e due **indizi** da trovare sul posto (un biglietto con le iniziali, il bar frequentato). La missione "Indagine" porta all'elemento più vicino; i testimoni aspettano sul posto e si interrogano con «Ha notato qualcosa di strano?» (o «Posso farle qualche domanda per il giornale?»).
- **Bacheca investigativa** (tasto **B**, configurabile): i tre sospettati come schede appuntate (nome, età, mestiere, via di casa, iniziali, bar), gli elementi raccolti e quelli mancanti; le schede incompatibili con un elemento sono segnate **ESCLUSO**. Con almeno 3 elementi si può **accusare**.
- **Esito per le forze dell'ordine**: accusa giusta → mandato firmato dalla Procura → la missione porta al colpevole → «Lei è in arresto» → caso chiuso, premio di € 300, reputazione con la giustizia +10. Accusa sbagliata → il PM respinge il mandato, indagine archiviata, reputazione −5.
- **Esito per i giornalisti**: accusa giusta → inchiesta in prima pagina, compenso di € 250, reputazione cittadina +5; se il colpevole appartiene a un'organizzazione, −15 con l'organizzazione e un messaggio minaccioso. Accusa sbagliata → smentita e querela: € 200 di risarcimento, reputazione cittadina −5.
- Il colpevole e il contenuto degli elementi non ancora trovati **non vengono inviati al client**: la bacheca mostra solo ciò che il giocatore ha scoperto.

### La rete (v0.10.0)

Dopo due casi chiusi, una volta a settimana la mattina può arrivare un caso **«La rete»** (`NetworkCaseGenerator`, coperto da `NetworkCaseGeneratorTest`; per i test `/trapani indagine rete`, solo operatori): la DDA di Palermo vuole sapere chi lavora con chi nella provincia, sulla rete più forte del momento (vedi [FACTIONS.md](FACTIONS.md)).
- **Le schede** sono i sette gruppi della provincia, disposti in cerchio sulla bacheca, con la loro zona.
- **Gli elementi** (5): i **tabulati** da ritirare in Procura, il **registro della Capitaneria** al porto, le **pratiche allo sportello imprese** del Comune e due **testimoni** (adulti fuori da ogni organizzazione, mai sacerdoti, medici o insegnanti). Ogni elemento lega due gruppi della rete, lega un gruppo all'organizzazione di Trapani con cui la rete lavora, o esclude un gruppo. Nessun elemento spiega come si commette un reato: sono procedure e voci.
- **La bacheca** tira un **filo rosso** per ogni legame trovato (al centro compare l'organizzazione di Trapani, se un elemento ci porta), segna **FUORI** i gruppi esclusi; il giocatore clicca sulle schede di chi è nella rete e, con almeno 3 elementi, **invia l'informativa alla DDA** (forze dell'ordine) o **pubblica l'inchiesta** (giornalisti).
- **Esito giusto**: per le forze dell'ordine € 500, giustizia +15 e un'**operazione della DDA** che indebolisce tutti i membri (una rete troppo debole si scioglie); per i giornalisti € 400, reputazione cittadina +5 e un'inchiesta che fa calare la fiducia tra i membri (−20), che così possono lasciare la rete. La Gazzetta della Falce lo racconta in prima pagina, con una voce civica accanto.
- **Esito sbagliato**: la DDA rimanda indietro l'informativa (giustizia −5), o il giornale paga € 200 per diffamazione (reputazione cittadina −5).

## L'inchiesta in tre puntate (v0.11.0)

Per chi ha il ruolo di giornalista, un collega della Gazzetta della Falce (un giornalista della città) propone un'inchiesta su un **appalto immaginario** vinto da una ditta inventata, prestanome di un'organizzazione del gioco: la manutenzione delle scuole (Edilcoppola Srl), la raccolta dei rifiuti (Cannolo Servizi Ambientali), il parcheggio di scambio (Ventilatori & Figli Costruzioni), le mense scolastiche (Bustarella Ristorazione). Tre puntate (`Inchiesta`):

| Puntata | L'atto pubblico (da un impiegato) | Chi conferma |
|---|---|---|
| 1 | all'albo pretorio: la gara con un solo concorrente | muratori e operai |
| 2 | alla Camera di Commercio: i subappalti a tre ditte con la stessa sede | commercianti, artigiani, autisti |
| 3 | in archivio: il collaudo firmato da un tecnico in ferie | insegnanti, chi sta a casa |

Una fonte conferma se ha simpatia almeno 20 o fiducia almeno 10; senza **l'atto e due conferme** la puntata non esce. Ogni puntata è pagata € 150 e fa il titolo del giornale. I rischi: dopo la prima, telefonate anonime; dopo la seconda, una **querela temeraria** della ditta, che tiene ferma la puntata dopo per sei giorni (due con un avvocato, € 300), e gli inserzionisti che ritirano la pubblicità (la puntata dopo è pagata la metà), a meno che la città si fidi del giornalista (reputazione cittadina almeno 25): allora i colleghi rilanciano. Dopo la terza la **Prefettura** chiede al Comune gli atti dell'appalto.

## Casi che si riaprono (v0.11.0)

Un caso fallito (accusa sbagliata) va nell'**archivio** di chi lo seguiva (gli ultimi tre). Da due a quattro settimane di gioco dopo emerge un documento e il caso torna sulla bacheca, aperto, con quello che si era trovato e un elemento in più; se nel frattempo un giocatore diventa collaboratore di giustizia, i casi archiviati si riaprono subito. Ogni caso ha una sola seconda possibilità (`Archivio`).

## Segui il denaro (v0.11.0)

Per chi è nelle forze dell'ordine: un collega (carabiniere, poliziotto, finanziere) indica un membro di un'organizzazione della città che ha famiglia. Si chiede a un impiegato la **dichiarazione dei redditi** (lo stipendio del suo mestiere, per dodici mesi), poi la **visura dei beni**: casa, automobile e un negozio intestato a un parente; si parla con il **prestanome**, che ammette solo se ha simpatia almeno 15 o fiducia almeno 5. Se i beni superano di una volta e mezza dieci anni di redditi, un magistrato chiede il **sequestro**: la casa del membro entra nel percorso dei beni confiscati, la Prefettura riceve una prova, l'agente ha giustizia +10 e un premio di € 300. Se i conti tornano, il fascicolo si archivia (`Patrimonio`). Solo logica investigativa.

## Il collaboratore di giustizia (v0.11.0)

Chi collabora in udienza ha la pena ridotta della metà (il massimo che la legge prevede), esce dall'organizzazione ed entra nel **programma di protezione**, con le sue regole (`Programma`):
- un **nome di copertura**, che la Procura usa nei messaggi;
- il **verbale della collaborazione** entro tre giorni: si rende a un magistrato del Palazzo di Giustizia («Sono qui per il verbale della collaborazione»), che mette a verbale tutti i fatti del fascicolo;
- per **due cicli** lontano dalle due strade dove si incontrava l'organizzazione: un avviso la prima volta, e dopo tre minuti in tutto il programma è perso;
- **niente nuovi reati** e nessun gruppo: chi mente o non mantiene le regole perde i benefici, e la parte di pena condonata torna come nuova accusa (inottemperanza);
- tre **messaggi ostili** da numeri sconosciuti nei primi giorni, solo parole.

Finiti i due cicli, la Procura chiude il programma e si torna a usare il proprio nome.

## Ancora da fare

casi in più fasi con intercettazioni e pedinamenti, udienze rinviate con convocazione via telefono, avvocati giocatori che difendono altri giocatori.

## Il processo lungo dei reati delle organizzazioni (v0.11.0, fase 13)
**Su tre anni** (25 dicembre 2026): la sentenza di primo grado arriva al diciassettesimo giorno, l'appello al trentatreesimo, la Cassazione al cinquantesimo: un ciclo di 28 giorni è un anno, e tre gradi non stanno in uno solo.


Chi viene fermato per **estorsione** o **corruzione** e sceglie il processo non va per direttissima: comincia il processo lungo (`Processo`), in diciotto giorni di gioco **dichiarati** (nella realtà sono anni). Le accuse passano allo stato «a processo» (non si viene fermati di nuovo per le stesse) e i passi arrivano sul telefono dal Tribunale di Trapani:

| Giorno | Passo |
|---|---|
| 0 | il GIP convalida l'arresto; si torna a casa |
| 2 | il Tribunale del Riesame: accoglie il ricorso solo se c'è un avvocato di fiducia |
| 5 | l'avviso di conclusione delle indagini; con l'avvocato, una memoria difensiva (conta come una difesa in più) |
| 8 | l'**udienza preliminare** al Palazzo di Giustizia, dalle 9 alle 12:30: **rito abbreviato** (decisione subito sugli atti, un terzo in meno se c'è condanna), **patteggiamento** (pena concordata ridotta di un terzo, senza appello) o **dibattimento**; chi non viene è rinviato a giudizio |
| 11 e 14 | le due udienze del **dibattimento**: chi resta in aula si difende meglio (+5% di probabilità di assoluzione a ogni presenza) |
| 17 | la **sentenza di primo grado**; se c'è condanna si può ricorrere in appello |
| 19 | la Corte d'Appello di Palermo: conferma, riduce (più spesso con un avvocato) o, di rado, assolve |
| 21 | la Corte di Cassazione a Roma: la sentenza diventa definitiva |

Nessun passo cade nei giorni di tutta la città né il giorno dei Misteri: slitta al giorno dopo. La sentenza definitiva si sconta come quelle per direttissima (multa, lavori di pubblica utilità, pena sospesa, detenzione con cauzione), con la lettura del collegio.

## Il latitante immaginario e il 41-bis (v0.11.0, fase 13)
**Le schede dei favoreggiatori** (25 dicembre 2026): tre persone lo aiutano, e ciascuna è una scheda. Chi si scopre chiedendo ai vicini ha un filo da tagliare (`/trapani taglia`, o il tasto nel messaggio): la spesa per due, la macchina della zia, le schede del telefono. Tagliati tutti e tre, dal casolare esce qualcuno.


Ogni due cicli (al giorno 22) il capo dell'organizzazione con meno affiliati, tra quelli ancora liberi, **sfugge al mandato di cattura**: sparisce dalle strade e la Gazzetta lo mette nell'elenco immaginario dei latitanti più ricercati (`Latitanza`). I giocatori delle forze dell'ordine ricevono la notizia dalla sezione «catturandi» della Squadra Mobile. Lo aiutano **tre favoreggiatori**, mai tra medici, sacerdoti, insegnanti, infermieri, forze dell'ordine e magistrati: chiedendo ai residenti «Ha notato qualcosa di strano nel vicinato?», chi abita entro 45 blocchi da uno di loro e ha un po' di simpatia o di fiducia racconta quello che non torna. Con tutti e tre si trova il **casolare**, inventato, nel campo più grande della mappa: arrivandoci, i Cacciatori lo prendono, con l'elicottero sopra le campagne, senza conflitto a fuoco e senza trionfo (giustizia +20, € 500). Poi il **41-bis**: il capo sparisce dal mondo di gioco per sempre e la sua organizzazione perde coesione (due affiliati se ne vanno); il giornale racconta anche il protocollo «Liberi di scegliere» per i ragazzi delle famiglie coinvolte.

## Le fasi dell'indagine, il decreto, la DDA, i ruoli (v0.11.0, fase 13)

La bacheca mostra sotto il titolo una striscia di **sei fasi** (`InvestigationCase.phase()`): notizia di reato (nessun elemento), primi elementi (uno o due), richiesta al GIP (il terzo), riscontri (dal quarto), informativa al pubblico ministero (quando resta un solo sospettato compatibile o ci sono tutti gli elementi), misura cautelare (mandato firmato). Le fasi fatte sono in rosso filo, quella in corso più chiara; il nome al passaggio del mouse.

Al terzo elemento, per le forze dell'ordine, la Procura chiede e il GIP autorizza il **decreto di intercettazione** (`Decreto`): una carta con il numero del procedimento, il caso, la durata di quindici giorni e il giorno di scadenza. Solo procedura: finché vale e il giocatore la porta con sé, ogni mattina alle 9 gli ascolti autorizzati portano un elemento mancante; il giorno dopo la scadenza un messaggio ricorda che servirebbe una proroga motivata.

Se il colpevole di un caso è affiliato a un'organizzazione, alla firma del mandato il fascicolo **passa alla DDA di Palermo** (reato aggravato dal metodo mafioso).

**I ruoli** (`Ruoli`, gancio `core/Ruolo`): il titolo nel dialogo e nei contatti è quello del ruolo. Tra i magistrati, in ordine di necessità, GIP, pubblico ministero, GUP, presidente del collegio, presidente del Tribunale; tra i poliziotti due della sezione catturandi, uno dello SCO e tre della polizia penitenziaria, che fanno il turno 7-19 alla Casa circondariale; tra i carabinieri il Nucleo investigativo, il ROS e i Cacciatori «Sicilia»; il GICO della Guardia di Finanza; due cancellieri tra gli impiegati degli uffici entro 120 blocchi dal Tribunale e due funzionari tra chi lavora in Prefettura.

## La pena che rieduca (v0.11.0, fase 13)

In ogni cella della sezione di gioco della Casa circondariale ci sono un **leggio** (la biblioteca) e un **telaio** (il laboratorio), aggiunti anche alle celle costruite prima (`Rieducazione.furnish`). Chi legge si iscrive al corso: una volta per detenzione la partecipazione vale la liberazione anticipata, un sesto del tempo rimasto (una semplificazione di gioco: per la legge sono 45 giorni ogni sei mesi di partecipazione al trattamento, concessi dal magistrato di sorveglianza, art. 54 dell'ordinamento penitenziario; non c'è uno sconto per libro o per lavoro). Chi lavora al telaio fa un turno pagato € 2 sul conto (movimento «Lavoro in carcere») con sei secondi in meno, un turno ogni trenta secondi, al massimo dieci per detenzione. Ogni tre minuti un giorno di colloquio porta un messaggio da fuori. All'uscita tutto si azzera.

**Sorveglianza speciale** (`Sorveglianza`): dopo la condanna definitiva del processo lungo il Tribunale, sezione misure di prevenzione, dispone la sorveglianza speciale per due cicli (56 giorni), scritta nel profilo come `sorveglianza:<ultimo giorno>`; ogni quattro giorni, fino all'ultimo compreso, compare la missione «obbligo di firma» nella caserma più vicina; poi la misura finisce da sola.

## Borseggiatori e posto di blocco (v0.11.0, fase 16)

**Borseggiatori** (`Borseggi`): due giovani disoccupati della città, fuori dalle organizzazioni, girano nelle folle del giovedì mattina (9-12:30, Corso Vittorio Emanuele) e del sabato alla passeggiata (17:30-20:30, Via Giovanbattista Fardella). Chi passa loro accanto (non le forze dell'ordine) può perdere una volta al giorno tra € 5 e € 25 del contante; il borseggiatore brilla per otto secondi nella folla e si allontana. Chi lo raggiunge e ci parla entro novanta secondi («Ridammi subito quello che mi hai preso») riavrà i soldi, guadagna simpatia della città e chiama la pattuglia; un poliziotto può fermarlo anche prima («Documenti, prego»).

**Posto di blocco** (`vehicles/PostoDiBlocco`): il martedì e il sabato dalle 21 a mezzanotte due carabinieri stanno su una via d'accesso (Via Giovanbattista Fardella o Viale Regina Margherita, a settimane alterne). Chi passa entro sette blocchi guidando un mezzo viene controllato una volta a sera: tutto in regola, «buona serata, e piano»; chi è ricercato scende dal mezzo e viene fermato.

**Notifica a mano** (`Notifica`): all'avviso di conclusione delle indagini del processo lungo, oltre al messaggio sul telefono, un cancelliere del Tribunale (il ruolo di `Ruoli`) si mette in cammino verso il giocatore, inseguendolo dove va; a meno di tre blocchi gli consegna la carta (Procura della Repubblica presso il Tribunale di Trapani, gli atti depositati, l'udienza preliminare tra N giorni, «notificato a mano da…»). Se in un'ora e mezza non lo trova, la carta arriva lo stesso «per compiuta giacenza».

**Centrale operativa** (`Centrale`): ogni reato che i testimoni segnalano (l'evento `CRIME_COMMITTED`) arriva sul telefono dei giocatori delle forze dell'ordine in città (non a chi l'ha commesso), con il tipo, la via e i metri di distanza. Il caposquadra di turno è chi ha la migliore reputazione con la giustizia: a lui la centrale dice quanti colleghi aspettano; agli altri «vai» per i reati lievi, «aspetta il caposquadra, nessuno entra da solo» per quelli gravi (gravità 5 o più).

## La fotocamera e il taccuino (v0.11.0, fase 16)

La **fotocamera** (`FotocameraItem`, € 120 nei negozi di elettronica; giornalisti e forze dell'ordine la ricevono alla scelta del ruolo) scatta con il tasto destro, una foto ogni due secondi: la **fotografia** che esce porta scritti la via (o «in campagna»), il giorno e l'ora, e fino a tre persone che si vedono nell'inquadratura. Per chi indaga (forze dell'ordine e giornalisti) la foto scattata a meno di dieci blocchi da un indizio non ancora trovato del proprio caso lo rivela, come se lo si fosse trovato a mano. Il **taccuino** è il libro con penna di Minecraft, in vendita in libreria a € 6.

**La traduzione** (`Custody.detain`, `Traduzione`, NC-79): chi va in cella scende dal furgone delle traduzioni in fondo alla via del carcere e fa a piedi gli ultimi cinquanta metri, con due agenti della polizia penitenziaria. Uno cammina avanti, si ferma e si volta se chi è con lui resta indietro; l'altro sta dietro. La via è quella vera: `Traduzione.verso` cerca tra i cancelli del recinto (`Cancelli.vicini`) il primo che dà su una strada percorribile, e segue il marciapiede (o il bordo della strada). Non c'è fuga e nessuno viene spinto: a più di otto blocchi dalla via si è richiamati, dopo cinque secondi si è di nuovo accanto agli agenti; dopo novanta secondi si è comunque al portone. Se non c'è un percorso o non ci sono agenti liberi, si è subito al portone. Il furgone (`events/traslochi/Cellulare`, modello `furgone_traduzioni` di `tools/mezzi_furgoni.py`, senza livrea né stemmi veri) apre le porte, aspetta, le chiude e riparte. Poi dieci secondi all'ufficio matricola — le impronte, la fotografia, la consegna degli effetti personali — e la cella della sezione di gioco. Il tempo della pena comincia quando la porta si chiude. `justice.escortOnFoot` a `false` salta il cammino. Prove: `TraduzioneTest`.

## La Commissione centrale, la famiglia e la revisione (v0.11.0, fase 13)

Il programma del collaboratore (`Programma`) ora ha i suoi passaggi: due giorni dopo il verbale la Commissione centrale per i programmi di protezione approva il programma speciale (il nome di copertura resta quello dato) e chiede, nella finestra delle scelte rapide, se la famiglia segue nella località protetta o resta a Trapani. Se segue, è nel programma anche lei e la mamma non chiama più la domenica per il pranzo a Trapani; se resta, tre giorni dopo la mamma scrive che sono venuti a chiedere di te (solo parole, niente di più). Il referente del Servizio centrale di protezione è tra i contatti dall'inizio. Alla fine dei due cicli, se le regole sono state rispettate, la revisione della Commissione dà la capitalizzazione di € 2.000 per ricominciare una vita.

## Il falso collaboratore e la revisione (v0.11.0, fase 13)

Una volta a ciclo, il giorno 16 alle dieci, un uomo inventato scrive dalla Casa circondariale a chi è giornalista, lavora per le forze dell'ordine o ha almeno 15 di stima della giustizia: è stato condannato anni fa sulla parola di un collaboratore che mentiva, e nessuno ha mai cercato dov'era quella sera (`investigation.Revisione`, incarico «revisione»). Si chiede il fascicolo al cancelliere del Tribunale (tutto sulle parole del collaboratore, nessun riscontro), si parla con due cittadini che ricordano l'alibi (una festa, un turno al porto), si porta tutto al pubblico ministero con l'istanza di revisione; due giorni dopo la Corte d'appello assolve, il collaboratore perde i benefici, la Gazzetta lo racconta e l'uomo libero ringrazia sul telefono (+10 di stima della giustizia, +5 della città). Tutti inventati: l'uomo, il collaboratore, i testimoni. Prove: `RevisioneTest`.

## Le squadre, con procedure e limiti (v0.11.0, fase 13)

`investigation.Squadre`: chi ha il ruolo «forze_ordine» può chiedere il supporto a una delle persone delle squadre (i ruoli di `Ruolo`: catturandi, SCO, Nucleo investigativo, ROS, Cacciatori «Sicilia», GICO). La risposta dipende da una funzione pura (`judge`) che guarda il caso aperto, il decreto in tasca (`Decreto.holds`), se il colpevole è affiliato, il latitante e i suoi favoreggiatori noti, l'ora e l'attesa tra due richieste. La catturandi vuole almeno un favoreggiatore noto e allora dice la via di un altro; i Cacciatori lavorano di giorno e con due favoreggiatori noti, e dicono verso dove si muove qualcuno intorno a un casolare; lo SCO solo per i casi «rete» della provincia; il Nucleo investigativo dal terzo elemento e con il decreto valido; il ROS per la DDA (metodo mafioso) e con il decreto; il GICO solo per i casi con un affiliato. Le squadre che lavorano su un caso trovano un elemento della bacheca. Ogni squadra prende una richiesta ogni uno o due giorni. Prove: `SquadreTest`.

## Le sedi vere delle istituzioni (v0.11.0, fase 13 [9, 10])

`Sedi` legge `data/trapani_mafia/istituzioni/sedi.json`: per ogni ufficio il nome, l'indirizzo che pubblica (il civico solo dove la fonte è sicura), l'elemento di OpenStreetMap su cui sta, gli uffici dentro, i ruoli che vi lavorano, le fonti. Procura e Tribunale al Palazzo di Giustizia di via XXX Gennaio (dibattimento al 1° piano, cancellerie della Corte d'Assise e delle misure di prevenzione al 2°, GIP e GUP al 6°); Questura con la Squadra mobile in piazza Vittorio Veneto 1; Comando provinciale dei Carabinieri con il Nucleo investigativo in via Orlandini; Comando provinciale della Guardia di Finanza in via Vallona 1; Prefettura al Palazzo del Governo, con la sede distaccata di via Giuseppe Salvo 4; Casa circondariale «Pietro Cerulli» in via Madonna di Fatima 222, nel comune di Erice. La sezione operativa della DIA dipende dal Centro operativo di Palermo e non ha un edificio: la sede attuale non è confermata, e il gioco non ne inventa una.

Chi ha un ruolo (`Ruoli`) va alla sua sede quando è aperta (`Sedi.duty`), i magistrati al banco dell'aula e gli altri dietro le scrivanie finché ce ne sono (`Premises`; gli altri in piedi lì attorno): i turni dalle 7 alle 19 tutti i giorni (Questura, Carabinieri, Finanza, carcere), gli uffici negli orari del Tribunale nella guida (Procura, Tribunale, Prefettura); chi lavora alla sede distaccata della Prefettura resta lì. I funzionari della Prefettura ora esistono davvero: prima venivano cercati tra chi lavora in un punto chiamato «Prefettura», che sulla mappa è solo la sede distaccata. Le convocazioni scrivono «Palazzo di Giustizia, Via XXX Gennaio». Nel mondo: accanto alla targa del Palazzo di Giustizia quelle del Tribunale e della Procura (`SignWords.offices`), la targa «Prefettura di Trapani · Ufficio Territoriale del Governo» accanto al portone del Palazzo del Governo (`PalazzoVisto.plaque`, `Monument.plaqueText`), la targa della Casa circondariale invece di un'insegna da negozio. Prove: `SediTest`, `RuoliTest`. Anteprime: `reports/istituzioni`.

