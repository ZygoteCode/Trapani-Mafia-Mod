# Napulicraft 9a51d41: tecnica da imparare e difetti nostri

Studio del 23 dicembre 2026, di sola lettura. Loro: commit `9a51d41` (un solo commit nuovo dopo `80195958`, 933 file). Nostro: commit `603aa210`. Città, dinamiche e modelli stanno negli altri due studi della stessa data.

Come leggere le voci:
- **CONFERMATO**: seguito nel codice dall'inizio alla fine, dopo aver provato a smentirlo. Nessuno è stato riprodotto nel gioco.
- **SOSPETTO**: il codice lo permette, ma manca una misura o dipende da qualcosa che non ho potuto vedere.
- Sforzo: S = meno di un'ora, M = mezza giornata, L = di più. Le fasi sono quelle di `docs/ROADMAP.md`; ogni voce si aggiunge, nessuna sostituisce.

Percorsi abbreviati: `provincia/` = `src/features/provincia/main/java/it/trapanimafia/provincia/`, e così per le altre feature.

---

## 1. Difetti nostri, in ordine di gravità

### Riassunto

| Voce | Gravità | Stato | In breve | Sforzo | Fase |
|---|---|---|---|---|---|
| NC3-301 | **alta** | confermato | Chi accetta il voto di scambio durante il ballottaggio manda in crash il mondo, e il mondo non si riapre | S | 24, subito |
| NC3-302 | media | confermato | Le dodici lettere del mattino al sindaco non arrivano mai | S | 24, subito |
| NC3-303 | media | confermato | Se i dati della provincia non si leggono, vengono sostituiti in silenzio da una provincia nuova | S | 20 / 33 |
| NC3-304 | media | confermato | Le cose delle elezioni in piazza mancano il giorno in cui la situazione cambia | S | 24 |
| NC3-305 | media | confermato | L'ordine della trattoria si ripete all'infinito, anche con verdura comprata | S | 25 |
| NC3-306 | media | confermato | L'uva e le olive raccolte alla fine della stagione non si possono più consegnare | S | 25 |
| NC3-307 | media | confermato | Paratoia e tabellone elettorale: tenere premuto il tasto destro dà una multa ogni quattro tick | S | 24, 25 |
| NC3-308 | media | confermato | Uscire e rientrare azzera il «già fatto oggi»: turni pagati più volte nello stesso giorno | M | 7 (con NC2) |
| NC3-309 | media | confermato | Il biglietto di corriera, treno o nave già pagato sparisce uscendo dal gioco | S | 20 |
| NC3-310 | media | confermato | La velocità dei mezzi è stimata per eccesso: errori ingiusti all'esame di guida | S | 7 / 19 |
| NC3-311 | bassa | confermato | Il palco prenotato l'ultima sera di campagna si paga e non c'è | S | 24 |
| NC3-312 | bassa | confermato | Nella liquidazione ciò che avanza in cassa sparisce | S | 25 |
| NC3-313 | bassa | confermato | Lasciare e riprendere un podere in affitto fa ricrescere il raccolto | S | 25 |
| NC3-314 | bassa | confermato | Una gara persa si ritenta finché si vince; senza laboratorio si vince ma non si può assumere | S | 25 |
| NC3-315 | bassa | confermato | Comizio e confronto alla radio si ricominciano quando vanno male | S | 24 |
| NC3-316 | bassa | confermato | Il banco del mercato può sparire rientrando nel mondo | S | 20 |
| NC3-317 | bassa | confermato | La pagina del voto di scambio, se chiusa, non si riapre | S | 24 |
| NC3-318 | bassa | confermato | Si arriva in città, o si torna indietro, senza guardare i blocchi veri | S | 20 |
| NC3-319 | bassa | confermato | Il client riceve dalla mattina il risultato del voto e la scelta di chi è candidato | S | 24 |
| NC3-320 | bassa | confermato | Simpatia dei vicini a volontà con «porta la spesa» e «servi ai tavoli» | S | 23 |
| NC3-325 | bassa | confermato | Rotta la sedia, chi c'è seduto resta a mezz'aria | S | 15 |
| NC3-321 | media/bassa | sospetto | Orti affiancati: il cartello del vicino apre il lotto sbagliato | S | 25 |
| NC3-322 | da misurare | sospetto | Lavoro pesante in un solo tick: piazza delle elezioni, posti dei laboratori, `SetUps.again()` a ogni tasto | M | 33 |
| NC3-323 | bassa | sospetto | Il piatto sul fuoco si perde se il giocatore esce prima che il server si fermi | S | 16 |
| NC3-324 | bassa | sospetto | Indirizzo del notaio sbagliato quando la mappa del paese non è in memoria | S | 25 |

---

### Alta

**[NC3-301] Il voto di scambio nel ballottaggio rompe il mondo** — CONFERMATO · S · fase 24, prima di tutto il resto

- **Dove**: `provincia/politica/Urne.java:290-291` toglie la corsa dalla lista (`corse.remove(k)`); `provincia/StatoProvincia.java:284-285` prende il vincitore con `Elezioni.candidati(c, p).get(won)`; `provincia/Amministrazione.java:160` legge `p.insediate.get(own)`.
- **Scenario**: un giocatore va al ballottaggio. Quattro giorni prima del voto, se l'offerta non gli era già arrivata nella prima campagna, `Urne.tick` gliela fa (un giorno su due). Accetta. Il giorno dopo la sua corsa viene tolta, ma `p.quote` del primo turno contiene ancora la sua posizione.
  1. Se nel ballottaggio esce primo il suo numero, `won` è uguale a `quanteListe` mentre l'elenco è più corto di uno: `IndexOutOfBoundsException` dentro `StatoProvincia.avanza`.
  2. Se vince l'altro, `p.seggi` ha un posto in più di `p.insediate`: `Amministrazione.di` lancia la stessa eccezione alla prima seduta del consiglio (`Sedute.avanza`, al più entro quattro settimane), allo sportello del municipio, e sul client quando si apre la pagina del paese.
- **Effetto**: l'eccezione nasce in `ProvinciaServer.today`, chiamato da `END_SERVER_TICK` senza protezione: il gioco si chiude. Alla riapertura il giorno viene ricalcolato e l'errore si ripete, anche nell'evento di ingresso: **il mondo non si apre più**. Succede anche su un server dedicato a chi accetta e rientra solo durante il ballottaggio o il giorno del voto, quando `p.notte` è già calcolato.
- **Correzione**: non togliere mai una corsa dopo il primo turno. Aggiungere a `Corsa` un campo `decaduta`; `forza()` e `Elezioni.secondo` le danno zero, `inCorsa` e le pagine la nascondono, e se era una delle due al ballottaggio passa l'altro. In più: `get` protetti in `insedia` e `Amministrazione.di`, così un salvataggio già rovinato si riapre.
- **Prova**: in `CorsaTest`, una corsa ammessa arriva al ballottaggio, decade con quattro giorni di anticipo e il giorno del voto; si vive fino a due sedute dopo, per tutti i 25 comuni, con lei prima e con lei seconda. Oggi fallisce.

### Media

**[NC3-302] Le lettere del mattino non arrivano mai** — CONFERMATO · S · fase 24

- **Dove**: `provincia/politica/Governo.java:106` (`posta = Long.MIN_VALUE`) e `:260` (`day - g.posta >= 2`).
- **Scenario**: qualunque sindaco giocatore. `day - Long.MIN_VALUE` supera il massimo di un `long` e diventa negativo (100 − MIN = −9223372036854775708, verificato con `jshell`), quindi la condizione è sempre falsa. `posta` viene scritta solo dentro quel blocco.
- **Effetto**: `lettera` resta −1 per tutto il mandato: niente dodici lettere, niente SMS della segreteria, niente «buona parola» che porta gli ispettori. [PE-24] risulta fatto nella roadmap. `GovernoTest` non se ne accorge perché risponde solo `if (g.lettera >= 0)`.
- **Correzione**: valore iniziale `-100`, come `Paese.interrogazione`; in `StatoProvincia.leggi` correggere anche i mondi già iniziati, dove è salvato il valore vecchio. Dopo la correzione vanno riguardate le soglie di `GovernoTest`, tarate senza lettere.
- **Prova**: dopo dieci giorni di mandato `g.lette` non è vuoto; in quattro cicli sono uscite tutte e dodici. Prova generale: nessun campo che nasce `Long.MIN_VALUE` compare a destra di una sottrazione senza un controllo. Ho passato le altre sottrazioni di questo tipo: usano `MIN_VALUE / 2` o un controllo esplicito.

**[NC3-303] Una provincia che non si legge viene buttata via** — CONFERMATO · S · fasi 20 e 33

- **Dove**: `provincia/StatoProvincia.java:346-372` (`catch (RuntimeException e) { return null; }`, senza una riga di log) e `provincia/ProvinciaServer.java:123-135` (`null` → `StatoProvincia.nuovo(day)` → `save`).
- **Scenario**: una versione nuova cambia il tipo di un campo o aggiunge un comune all'elenco, oppure il testo salvato è rovinato. Al primo tick la provincia vecchia è sostituita e salvata sopra.
- **Effetto**: spariscono mandato, candidature, case a un euro con cauzione e lavori pagati, cantieri, acquedotto, popolazione. Nessuno lo sa, e non resta una copia. È lo stesso errore di [NC2-11] («meglio fermarsi che fare mare»), in un altro posto.
- **Correzione**: scrivere l'errore nel log, mettere il testo vecchio in un secondo attachment (`provincia_non_letta`) prima di ricominciare, avvisare in chat chi entra. Per un comune in più, aggiungere quello che manca invece di ricominciare.
- **Prova**: `leggi` con un campo del tipo sbagliato e con 24 comuni; la seconda deve conservare gli altri 24, la prima deve lasciare la copia.

**[NC3-304] Le elezioni in piazza arrivano un giorno dopo, o mai** — CONFERMATO · S · fase 24

- **Dove**: `provincia/politica/Politica.java:256-269`, `provincia/politica/Allestimenti.java:109-154`, `world/live/SetUps.java:253-269` e `:372-403`.
- **Che cosa succede**: a mezzanotte `SetUps` chiede subito, entro un secondo circa, le cose del giorno nuovo e tiene la risposta fino a sera. `Politica.intorno` risponde con `ProvinciaServer.seen`, che passa al giorno nuovo solo ogni 200 tick (`server.getTickCount() % 200 == 73`): quasi sempre risponde con lo stato di ieri. Nessuno richiama `SetUps.again()` quando cambia la politica.
- **Scenari**:
  1. Il mattino dopo il primo turno `p.voto` non è ancora scritto: il tabellone con i risultati, previsto fino a mezzogiorno, non c'è.
  2. Lo stesso giorno `p.attesa` non è scritta: se c'è il ballottaggio mancano tabelloni e palco per il primo dei sei giorni di campagna, mentre il telefono dice «campagna».
  3. Chi si candida durante il deposito delle liste (`Politica.java:168`) non trova il banchetto delle firme fino al giorno dopo; l'ultimo giorno non lo trova affatto.
  4. `Allestimenti.di` restituisce una lista vuota, e non `null`, quando la mappa non è pronta: `SetUps` la prende per buona per tutto il giorno. Di solito un altro fornitore dello stesso riquadro risponde `null` e salva la situazione; non quando il centro del paese sta in un altro riquadro da 8192.
- **Correzione**: in `intorno`, `if (s == null || s.giorno < day) return null;` e `null` anche quando `luoghi` non c'è; `SetUps.again()` dopo «candidati» e «ritira». Vale come regola per tutti gli `Around`: *vuoto vuol dire «niente», `null` vuol dire «non lo so ancora»*. Da riguardare con la stessa regola `Navetta.cartelli` (`NavettaPlan.di` ancora in cerca → cartelli saltati) e `AsfaltoConsumato` (`s == null` → lista vuota).
- **Prova**: funzione pura con stato fermo a ieri: deve dire «non lo so ancora». Con lo stato di oggi, il giorno dopo il primo turno ci sono tabellone, sei tabelloni elettorali e palco.

**[NC3-305] L'ordine della trattoria non finisce mai** — CONFERMATO · S · fase 25

- **Dove**: `provincia/orto/Dispensa.java:313-319` e `:363-366`, `provincia/orto/Ordine.java` (`di`).
- **Scenario**: l'ordine dipende solo dal comune e da `day / 2`. Dopo la consegna `o.ordine = null`, la pagina ripropone lo stesso ordine e «accetta» funziona di nuovo. Niente chiede che la verdura venga dall'orto.
- **Effetto**: prezzo pagato = 1,6 volte `ShopCatalog.valore`, cioè il prezzo del venditore più economico. Carciofi comprati a € 1,10 e rivenduti a € 1,76, melanzane da 0,90 a 1,44, aglio rosso da 4,00 a 6,40 nei paesi che lo fanno: il guadagno si ferma solo alle scorte del giorno dei negozi (30-50 pezzi ciascuno). Il testo dice «ogni due giorni».
- **Correzione**: salvare in `Orto` il turno dell'ultimo ordine chiuso, consegnato o lasciato (`long ordinato = -1`, cioè `day / 2`), e non proporre niente finché è lo stesso. Per l'origine: contare i pezzi raccolti nelle aiuole e lasciar consegnare solo quelli, che è già la voce aperta [IT-29].
- **Prova**: accetta, consegna, `proposta` dello stesso giorno e del giorno dopo dello stesso turno è vuota.

**[NC3-306] Il raccolto di fine stagione resta al cancello** — CONFERMATO · S · fase 25

- **Dove**: `provincia/Conferimento.java:153`: la condizione `!Opifici.filiera(o).alLavoro(day)` vale anche per il carico proprio.
- **Scenario**: `alLavoro` chiede stagione di raccolta, niente pioggia forte, niente festa. La cantina però lavora fino all'11,6 contro il 10 della raccolta, il frantoio fino al 12,6 contro il 12,2 (`filiere.json`). La squadra finisce alle 15 dell'ultimo giorno buono, si carica al massimo 4.000 kg per viaggio, e una vigna da 7.000 m² ne dà di più: dal giorno dopo il tasto risponde «adesso non si riceve» con la cantina aperta.
- **Effetto**: dal quarto giorno le cassette perdono il 30% al giorno (`Podere.java:100-102`): il raccolto pagato (€ 276 di squadra) va perso. Lo stesso nei giorni di pioggia.
- **Correzione**: con `own != null` basta `Opifici.aperto(...)`; `alLavoro` resta per i carichi prestati dai contadini. Testo della pagina: fino a quando si può portare.
- **Prova**: per ogni giorno del ciclo, se la cantina è aperta un carico proprio parte; il primo giorno dopo la raccolta deve partire.

**[NC3-307] Multe a raffica con il tasto premuto** — CONFERMATO · S · fasi 24 e 25

- **Dove**: `provincia/podere/Podere.java:194-204` con `podere/Terreni.java:693-699`; `provincia/politica/Politica.java:243-252` chiamato da `:295`.
- **Scenario**: Minecraft ripete l'uso di un blocco ogni quattro tick finché il tasto è premuto. Fuori turno `apre` conta un abuso a ogni clic (`aperta` si scrive solo quando si apre davvero): un secondo di tasto premuto sono un richiamo e quattro multe da € 50, prese dai contanti. Sul tabellone, il giorno del silenzio o del voto, ogni ripetizione toglie € 100 **e 7 punti** alla campagna (`Corsa.forza`), anche se il giocatore voleva solo leggere: in un secondo la candidatura è finita.
- **Correzione**: al massimo una per giorno: `abusoDi` in `Podere`, `multatoIl` in `Corsa`; dopo la prima, solo il messaggio. Per il tabellone nei giorni di silenzio meglio aprire la pagina e basta: attaccare è un'azione da confermare. Regola: *una penalità non si dà mai due volte per lo stesso gesto*. Da guardare insieme: la cassetta delle offerte (`usi/Avvisi.java`, € 2 a ripetizione).
- **Prova**: dieci chiamate di seguito nello stesso giorno, un solo richiamo o una sola multa.

**[NC3-308] Il «già fatto oggi» si azzera uscendo** — CONFERMATO · M · fase 7, accanto a [NC2-4] e [NC2-5]

- **Dove**: mappe solo in memoria, svuotate da `Sessione` alla chiusura: `usi/Mestieri.java:87`, `provincia/Marmo.java:75`, `provincia/Raccolta.java:73`, `provincia/Sagre.java:90`, `provincia/Scuolabus.java:87`, `civic/OperatoreEcologico.java:58`, `civic/VigileUrbano.java:94`, `civic/edilizia/Ponteggi.java:72`, `civic/lavori/CantieriAperti.java:100`, `provincia/politica/Urne.java:54`; e in `Politica.java:65-66` chi ha già firmato e quante firme oggi.
- **Scenario**: in singolo si fa il turno in segheria (€ 68), si torna al titolo, si rientra: stesso giorno, turno di nuovo disponibile. Per lo scrutatore sono € 90 a ogni rientro tra le 22 e mezzanotte; per il candidato il tetto di 9 firme al giorno e «a questo ho già chiesto» non valgono più.
- **Perché ora**: prima di [NC2-4] il ricordo passava da un mondo all'altro; la correzione, giusta, lo ha reso azzerabile a piacere. Mancava l'altra metà.
- **Correzione**: un solo aiuto in `core`, per esempio `Oggi.fatto(server, giocatore, "marmo")` e `Oggi.segna(...)`, con un `DelMondo<Map<String, Long>>` che butta le righe dei giorni passati. Le undici mappe diventano chiamate.
- **Prova**: segna, simula chiusura e riapertura (`DelMondo` riletto dal codec), risulta ancora fatto; il giorno dopo no.

**[NC3-309] Il biglietto pagato si perde** — CONFERMATO · S · fase 20

- **Dove**: `viaggi/Provincia.java:140-144` (paga e mette in `TICKETS`), `:191` (mappa in memoria), `:102` (svuotata alla chiusura).
- **Scenario**: si compra dal telefono la corsa di domani mattina, si chiude il gioco, si riapre: il denaro è speso e il biglietto non esiste più. Contraddice la regola di [NC2-5]: *quando si toglie denaro, quello che si deve dare in cambio sta già nei dati salvati*.
- **Correzione**: `DelMondo<Map<String, …>>` con giorno, linea e ora di partenza, e la corsa ritrovata con `Rotte`; se non esiste più, rimborso.
- **Prova**: codec avanti e indietro; corsa che non c'è più → rimborso una volta sola. In più la prova chiesta da [NC2-5] e mai scritta: ogni file che chiama `EconomyService.pay` e scrive in una `Map` statica va in un elenco motivato.

**[NC3-310] La velocità presa per eccesso** — CONFERMATO nel calcolo · S · fasi 7 e 19

- **Dove**: `vehicles/VehicleEntity.java:243-245` (`passo()` = il massimo degli ultimi quattro tick) usato da `vehicles/Autoscuola.java:575` e `:597-600`.
- **Scenario**: quando un pacchetto del client tarda, il tick dopo ne riceve due e lo spostamento misurato è doppio. Il massimo tiene quel doppio per quattro tick. Chi passa sulle strisce a 15 km/h viene letto a 30 (limite 25): errore, e con quattro punti si è bocciati.
- **Quanto**: simulazione mia, con l'ipotesi che l'8% dei tick resti senza pacchetto: a 15 km/h costanti il massimo supera i 25 km/h nel 28% dei tick, la mediana di cinque passi mai. La percentuale vera di ritardi non è misurata; in singolo client e server hanno comunque due orologi diversi.
- **Come fanno loro**: hanno corretto proprio questo nel commit nuovo (`VehicleMechanics.step` e `speed`): contano **un passo per pacchetto**, quando il gioco chiama `move(MoverType.PLAYER, …)` sul server, e prendono il valore di mezzo degli ultimi cinque; zero se l'ultimo è più vecchio di dieci tick. Ho controllato nel bytecode della 26.4 che `handleMoveVehicle` chiami `Entity.move` con `MoverType.PLAYER`.
- **Correzione**: stessa idea in `VehicleEntity.move`: `passo()` diventa la mediana. Gli usi «è fermo» (`Giri`, `Autisti`, `Camionisti`, `GiroAutobotte`, `Conferimento`) restano giusti, perché dopo dieci tick senza pacchetti è zero. `Incidenti` e `Scansati` leggono `paceX/paceZ` e hanno lo stesso raddoppio.
- **Prova**: funzione pura con passi a singhiozzo (0, 2, 1, 0, 2): esce 1.

### Bassa

**[NC3-311] Il palco dell'ultima sera** — CONFERMATO · S · fase 24. `provincia/politica/Politica.java:197-201`: dalle 19 in poi `comizio = day + 1`. L'ultimo giorno di campagna domani è silenzio: `Allestimenti` monta il palco solo in campagna, i € 60 sono spesi e contano nel tetto. Correzione: non offrire il tasto se domani la fase non è più campagna (`Fase.di(town, c, day + 1)`), anche in `PaginaPolitica.java:181`. Prova: per ogni giorno e ora, se il tasto c'è, il giorno prenotato ha il palco.

**[NC3-312] Ciò che avanza dalla liquidazione** — CONFERMATO · S · fase 25. `provincia/impresa/Impresa.java:363-380`: la merce si vende a metà prezzo, si pagano i debiti, il resto rimane in `cassa` di un'impresa cessata, che nessuna pagina mostra e nessuno restituisce. Succede davvero perché dall'ottavo giorno in rosso l'impresa è sospesa e non vende più: 200 barattoli fermi valgono € 480, i debiti spesso meno. Correzione: `vive` accredita `cassa` al proprietario con una voce nel registro, come fa già «chiudi». Prova: merce 480, debiti 200 → tornano 280, una volta sola.

**[NC3-313] L'affitto che fa ricrescere l'uva** — CONFERMATO · S · fase 25. `podere/Podere.java:110-113`: in stagione `nuovo` dà subito il raccolto intero (`day == dal`). `Terreni.java:532-536` («lascia») toglie il podere e `:393-399` («affitta») lo ridà lo stesso giorno: raccolto di nuovo pieno, salute di nuovo a 70, erba a 30, al costo del canone (4% del valore). Correzione: ricordare per particella il ciclo in cui è stata raccolta (`colta/<id>` → ciclo) e in quel ciclo dare `attesi = 0`; oppure un giorno di attesa per chi l'ha appena lasciata. Prova: raccogli, lascia, riaffitta → `attesi == 0`.

**[NC3-314] Le gare del Comune** — CONFERMATO · S · fase 25. (a) `impresa/Imprese.java:290-295`: dopo «persa» `gara` torna `null` e il bando è aperto per sette giorni, con lo stesso rivale (`Gara.rivale` dipende solo dal turno). Le buste si aprono dopo due giorni: 5%, poi 12%, poi 20% e si vince quasi sempre, spendendo zero. Correzione: ricordare il turno dell'ultima offerta. (b) `:281` permette di assumere solo con un laboratorio, ma la pagina offre la gara a chiunque sia nella white list: chi vince senza laboratorio paga la penale per dieci giorni. Correzione: offrire la gara solo con almeno due dipendenti, o lasciar assumere per la gara. Prova: due offerte nello stesso turno, la seconda è rifiutata.

**[NC3-315] Si ricomincia finché viene bene** — CONFERMATO · S · fase 24. `Politica.java:203-206` e `:324-325`: finché il comizio non è finito, premere di nuovo «radio» o cliccare il leggio crea un `Comizio` nuovo con le **stesse** domande. Si chiude la pagina alla prima risposta sbagliata e si riparte. Correzione: se in `SUL_PALCO` ce n'è già uno dello stesso giorno, riaprire quello. Prova: due aperture, il numero della domanda non torna indietro.

**[NC3-316] Il banco del mercato che sparisce** — CONFERMATO nel codice, dipende da pochi secondi · S · fase 20. `provincia/BancoMercato.java:100-103` usa `banchi.noto()`, che è vuoto finché `tick` (uno ogni 100 tick) non ha letto i dati. Chi rientra con un banco affittato può vedere `SetUps` chiedere prima: risposta vuota, tenuta tutto il giorno, e il banco già in piedi viene smontato. La merce non si perde (torna alla chiusura), ma non si può più toccare. In più il commento di `DelMondo.noto()` («vuoto prima che qualcuno chieda») è falso dal secondo mondo in poi: `now` è ancora quello del mondo di prima. Correzione: `SERVER_STARTED.register(banchi::di)`, `null` nell'`Around` finché non è letto, e `DelMondo` che si svuota a `SERVER_STOPPED`. Prova: `DelMondo` con due server finti, `noto()` tra l'uno e l'altro è vuoto.

**[NC3-317] Una scelta che non torna** — CONFERMATO · S · fase 24. `Urne.java:285-289` apre la pagina dell'offerta sullo schermo in qualunque momento, anche alla guida; chi la chiude senza rispondere non ha più modo di denunciare: l'SMS resta, la pagina no. Correzione: solo l'SMS, e nella pagina «politica» una riga con «vai dai carabinieri» finché `offerta == 0`. Coerente con le regole: denunciare deve essere la strada più facile.

**[NC3-318] Dove si mettono i piedi** — CONFERMATO · S · fase 20. `world/TrapaniWorld.java:104-117` (`enter`) mette il giocatore all'altezza della mappa, che non conosce arredi, allestimenti e blocchi posati dopo; `:120-134` (`leave`) lo rimette nelle coordinate di partenza senza guardare se nel frattempo c'è acqua, un muro o il vuoto. `viaggi/Arrivi.spot` fa già la cosa giusta, ma solo per le corse. Napulicraft ha corretto lo stesso difetto in questo commit (`NapoliMap.safeStanding`, `safeNearby`) con la prova «evita ritorni allagati, bloccati e senza pavimento». Correzione: portare `spot` in `world` come unico aiuto e usarlo in `enter`, `leave`, `Custody`, `JusticeService`, `CityServer`.

**[NC3-319] Il client sa già chi ha vinto** — CONFERMATO · S · fase 24, conta solo in più giocatori. `ProvinciaServer.save` manda a tutti l'intero stato: dentro ci sono `notte` (il risultato del voto, calcolato la mattina) e, per ogni giocatore candidato, `offerta`, cioè se ha accettato il voto di scambio. Nessuna schermata lo mostra, ma un client modificato lo legge. Correzione: `scriviPerTutti()` che toglie `notte`, `offerta`, `offerto`, `memoria` e la `lettera` del sindaco. Prova: il testo spedito non contiene quei campi.

**[NC3-320] Simpatia a volontà** — CONFERMATO · S · fase 23. `events/chiesa/Caritas.java:179-191`: ogni clic su «porta la spesa» consuma da una a otto cose da mangiare e dà +1 di simpatia ai sei vicini più prossimi, senza limite; `Solidale.java:176-191`: finito un giro ai tavoli se ne comincia subito un altro, +1 a ogni tavolo. Con qualche mela da 40 centesimi si diventa amici di una piazza in un minuto. Correzione: `Solidale.prima(p, "spesa", day)` prima di `vicini`, come già per calcio balilla e scuola; la dispensa cresce comunque. Prova: due volte lo stesso giorno, la simpatia sale una volta.

**[NC3-325] Seduti sul niente** — CONFERMATO · S · fase 15. `residents/entity/SeatEntity.java:58-64`: il sedile invisibile se ne va solo quando è vuoto, o dopo dieci minuti se ci sta un abitante. Se si rompe la sedia, o `SetUps` smonta la panca, chi è seduto resta per aria. Napulicraft tiene sul sedile la posizione della sedia vera (`seat_anchor`, perché un sedile basso può stare nel blocco di sotto) e lo toglie quando il blocco cambia. Correzione: salvare il blocco di appoggio alla creazione e controllarlo ogni dieci tick con `Seating.height(...) > 0`. Prova: sedia tolta → sedile via.

### Sospetti

**[NC3-321] Il lotto del vicino** — SOSPETTO · S · fase 25. `provincia/orto/Orti.java:204-215` riconosce il lotto con un rettangolo largo da −1 a `LARGO + 1` dal cartello. `Lotti.java:151` può spostare un lotto di un blocco quando c'è un albero, e molti lotti sono a 11 blocchi l'uno dall'altro (`lotti.json`: per esempio Calatafimi 0-1 e 2-3, Castellammare 0-1, Buseto 2-3). Con lo spostamento di +1 il cartello del vicino cade nel rettangolo del primo: cliccandolo si apre il lotto sbagliato, e il secondo non si può affittare. La logica è sicura, non so quante volte un lotto si sposti davvero. Correzione: chiedere a `SetUps` di quale cosa montata fa parte il blocco (il nome lo dice già) invece di misurare. Prova: due lotti a 11 blocchi con ogni spostamento permesso, ogni cartello trova il suo.

**[NC3-322] Troppo in un tick** — SOSPETTO, da misurare · M · fase 33.
- `politica/Allestimenti.java:75-91` (`piazza`): la prima volta per paese prova circa 2.000 posti da 49 celle, quasi centomila controlli, sul thread del server, e chiama `CityRepository.at`, che se serve legge il riquadro lì per lì.
- `impresa/Laboratorio.java:28-40` (`posti`): 600 posti con 49 ricerche di strada ciascuno a ogni richiesta del riquadro, senza ricordare il risultato.
- `podere/Fondo.java:76-108`: fino a quattordici cose, ognuna con centinaia di posti ordinati e controllati.
- `podere/Terreni.java:370-374`: **ogni** tasto della pagina del podere, anche quello che non fa niente, chiama `SetUps.again()`, che rifà l'elenco di tutta la città e di nuovo i tre punti sopra.

Correzione: `piazza` e `posti` in disparte e poi ricordati, come `NavettaPlan`; `again()` solo se è cambiato ciò che si vede; un `SetUps.ancora(prefisso)` che richiede un riquadro solo. Prova: tempo di `intorno` per i 25 comuni, scritto nel rapporto dell'autotest.

**[NC3-323] Il piatto sul fuoco** — SOSPETTO · S · fase 16. `usi/Cucina.java:104-113` consegna i piatti a `SERVER_STOPPING` solo a chi è ancora nel mondo. In singolo la connessione del giocatore si chiude un momento prima: se il server la elabora nel tick che precede l'arresto, il giocatore non c'è più e gli ingredienti sono persi. Correzione sicura in ogni caso: consegnare anche in `ServerPlayConnectionEvents.DISCONNECT`. Ho verificato nel bytecode che quell'evento parte **prima** che il giocatore sia salvato, anche alla chiusura del server.

**[NC3-324] Il notaio in piazza** — SOSPETTO · S · fase 25. `Terreni.java:187-190`: se la mappa del paese non è in memoria `Luoghi.vicini` dà una lista vuota e l'indirizzo diventa il centro del paese, senza dirlo. La pagina può mandare in un posto, e sul posto il messaggio cambia. Correzione: tenere nel contratto l'indirizzo trovato la prima volta, e scrivere «indirizzo in arrivo» finché non c'è.

---

## 2. Tecniche da adottare

Si prendono idee, nessun codice.

**[NC3-341] Il passo contato per pacchetto** · S · fase 7. Descritta in [NC3-310]. La idea generale: quando il client muove qualcosa, si conta ciò che il client ha detto, non ciò che il server vede in un tick. *Da noi*: `VehicleEntity`, poi biciclette e monopattini, autovelox futuri [fase 19], corsa di regata.

**[NC3-342] Migrare con il segno, la copia e la scrittura atomica** · M · fasi 14 e 32-bis, completa [NC2-29]. `OldCityMove` prima capiva se aveva già migrato guardando se il file nuovo c'era: bastava una visita turistica per saltare tutto. Ora un file a parte dice «fatto»; se il mondo nuovo ha già un'economia viva non la tocca; scrive in un file temporaneo e poi lo sostituisce in un colpo; tiene la copia di prima. Tre GameTest: visita precedente, titoli vivi, seconda apertura. *Da noi*: `TerrainEra`, e nella forma minima [NC3-303].

**[NC3-343] Un solo posto per «qui si può stare in piedi»** · S · fase 20. Pavimento solido, due celle libere, niente liquidi né fuoco, dentro il confine; poi il più vicino entro cinque blocchi, altrimenti si rinuncia **prima** di spostare il giocatore, e l'origine si salva solo a viaggio riuscito. *Da noi*: [NC3-318].

**[NC3-344] Il server decide, il client rifà la stessa fisica** · M · fase 32. Nella sala giochi il server tiene partita, turni, denaro e caso; un tiro viaggia come pochi numeri più un seme, e ogni client rifà lo stesso moto. Poco traffico, tutti vedono la stessa cosa, nessuno può barare sul risultato. *Da noi*: `usi/Biliardi`, il calcio balilla dell'oratorio, e il lavoro del corallo (`usi/corallo/Bottega`), dove oggi gli errori li dichiara il client.

**[NC3-345] Il gesto con il suo momento di contatto** · M · fasi 15 e 25. `SportAction.Move` è un elenco: quanto dura ogni gesto e a quale tick mano, piede o testa toccano la cosa. Un pacchetto solo per giocatori e abitanti; suono, oggetto ed effetto partono al contatto. *Da noi* i tempi sono scritti due volte: `usi/Banconi.java` ha 6, 14, 26, 46 e 64 tick a mano per un caffè. Con un elenco dei gesti lo stesso vale per zappa, potatura, salsa, segheria, scopa del sacrestano.

**[NC3-346] Un lavoro come macchina di passi che sa dire di no** · M · fasi 25 e 26. `FuelService`: togli il tappo, prendi la pistola, infila, riempi, riaggancia, chiudi, paga. Ogni passo risponde con il motivo quando non è il suo turno («Prima togli il tappo»), una funzione sola dice che cosa fare adesso, e un'uscita sola (`broken`) copre chi se ne va: paga ciò che ha preso, toglie gli oggetti di scena. Lo stesso codice serve al giocatore e all'abitante che fa il benzinaio. *Da noi*: `vehicles/Distributori`, la quadara (`orto/Dispensa`), i lavori del laboratorio, le squadre dei Vigili del fuoco (fase 26).

**[NC3-347] Il registro dei mezzi, dove sono rimasti** · S · fase 19. `MyVehicles.observe`: ogni due secondi il mezzo scrive nei dati del mondo posizione e serbatoio, solo se sono cambiati; il telefono li elenca anche quando il chunk non è caricato, e la chiave fa suonare quello vicino. *Da noi*: «dove ho parcheggiato» nel telefono; aiuta anche `Rimozione` e i mezzi della ditta.

**[NC3-348] Il giro senza ripetizioni, e un cue in un numero solo** · S · fasi 17 e 20. `RadioTalk.Round`: tutti una volta prima che qualcuno torni, mai lo stesso due volte di fila anche tra un giro e l'altro. L'istante d'inizio e il numero della voce stanno in un solo `long` sincronizzato sul mezzo; chi arriva a metà frase entra alla battuta dopo. *Da noi*: `RadioFicodindia`, voci del mercato, lettere del sindaco (`Governo.lette` fa già il giro, ma può ripetere l'ultima al cambio).

**[NC3-349] Aggiornare un edificio già in piedi solo se nessuno l'ha toccato** · M · fase 14. `HarbourRescue.office`: confronta ogni blocco con il disegno vecchio, controlla che i contenitori siano vuoti, e solo allora mette il nuovo; altrimenti lascia tutto com'è. *Da noi*: le correzioni del terreno nei mondi iniziati, dove oggi `TerrainEra` avvisa soltanto.

**[NC3-350] Le prove che dicono «una volta sola»** · S · fase 33. I loro test sul denaro finiscono tutti con la seconda chiamata: «Paid once», «Never twice», «Cashed once», «Nothing is taken for a wrong slip». Sono pure per nove decimi. *Da noi* mancano proprio dove ci sono i difetti [NC3-305], [307], [308], [312], [314]. Regola: ogni funzione che dà o toglie denaro ha una prova che la chiama due volte. Non servono i GameTest, quindi nemmeno l'EULA.

**[NC3-351] La cartografia che si corregge da sola** · S · fase 20. `CityRoutes` toglie alle strade importate il permesso alle auto dove passano sopra un campo da gioco; `HarbourRescue` prova che nessuno scafo tagli una banchina. *Da noi*: una prova sui dati, per i 25 comuni, che orti, poderi, laboratori, seggi e palchi non stiano su strade, acqua o campi.

---

## 3. Controllato e trovato in ordine

- **`Usi.on`**: 122 nomi e prefissi `*` in tutte le feature, nessuno doppio. `tavolo_lungo` nelle case non è di nessun orto: il clic passa oltre.
- **Testi**: italiano e inglese hanno le stesse 8.002 chiavi; al siciliano ne mancano 89, tutte di giustizia, memoria e luoghi, cioè quelle lasciate in italiano di proposito. Le chiavi scritte per intero nel codice di provincia, chiesa e case esistono tutte; ho controllato una per una anche quelle composte di impresa, poderi e politica.
- **Minorenni**: laboratori, squadre nei campi, chi sta al notaio o al palco: tutti da 18 o 24 anni in su; al comizio si va da 16, al voto da 18.
- **Contenuto**: richieste di denaro, voto di scambio e gara truccata non spiegano come si fa, dicono che è reato, e nessun testo lega un comune reale a un gruppo. Accettare porta sempre a un'indagine.
- **Uscire a metà della salsa, della raccolta, della segheria, di un viaggio**: le quattro classi usano `DISCONNECT`. Verificato in Minecraft 26.4 e in Fabric: alla chiusura del server l'evento parte prima di `PlayerList.remove`, quindi ciò che si restituisce viene salvato. Risponde a uno dei dubbi rimasti in [NAPULICRAFT.md](NAPULICRAFT.md), sezione 9.
- **Pagine**: un tasto vale solo per la pagina aperta e per chi ne ha diritto; numeri e nomi che arrivano dal client sono controllati; le azioni stanno nei 64 caratteri. Le risposte ai dialoghi valgono solo se offerte adesso.
- **Carico proprio**: i chili escono dalle cassette solo alla pesa; mezzanotte, uscita e trattore perso non duplicano niente.
- **Orti, poderi e imprese** si caricano a `SERVER_STARTED` e si svuotano alla chiusura; i campi aggiunti dopo prendono il valore iniziale, perché le classi hanno il costruttore vuoto. Le classi nuove sono in `sessione/stati.txt`.
- **`CityRepository.ready` nullo**: gestito in `Dispensa.proposta`, `Fondo`, `Particella.bordi`, `Oratorio`, `Banco`, `Rione`, `Caritas`; il punto debole è solo [NC3-304].
- **Doveri della gente** (`Programme`, `Paesani`): chiesti sul thread del server, quindi le mappe non sincronizzate di poderi e imprese vanno bene.
- **Prelievi dall'impresa**: esclusi debiti, prestito, rate e tasse maturate; non ho trovato un modo di svuotarla e fallire.
- **Le loro correzioni che da noi c'erano già**: carburante consumato sul server e salvato ([NC2-2]), dato del serbatoio che non sporca gli altri bit sincronizzati (da noi è un campo a parte), chi è fuori orario non vende (`EconomyOptions.counter` chiede che stia lavorando). Il sedile invece no: [NC3-325].

---

## 4. Che cosa non è stato verificato

- Nulla è stato provato nel gioco, né avviato con Gradle: tutto viene dalla lettura, dal bytecode di Minecraft 26.4 e di Fabric Networking, e da due calcoli isolati.
- [NC3-310]: quanti pacchetti arrivino davvero in ritardo in singolo e in rete.
- [NC3-321]: quanti lotti si spostino per un albero. [NC3-322]: nessun tempo misurato.
- `realestate`: letti per intero `Pagine`, `Acquisti` e `Abitare`, in parte `UsoCase`; non `Vicini`, `Botteghe`, `Agenti`, `RealEstateService`.
- `StatoProvincia`: non riletti `Demografia`, `Rinascita`, `Acquedotto`, `Turismo` e la schermata `ProvinciaApp`.
- Chiesa: letti quasi tutti i file; `Comunita`, `Messe`, `Patroni` solo per come vengono usati.
- La dimensione vera del testo della provincia mandato ai client (limite 262.144 caratteri) e il costo di mandarlo a ogni firma.
- Del loro commit non ho aperto sport da combattimento, forze dell'ordine e armi; degli altri file nuovi ho letto le parti citate, non tutto.
