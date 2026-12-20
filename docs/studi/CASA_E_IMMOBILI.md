# Casa e immobili: comprare, abitare, affittare, fare l'agente (studio del 20 dicembre 2026)

Studio di progettazione per la voce «case» della mod, da costruire dopo le fasi 0-18. Le sigle tra parentesi quadre rimandano alle fonti in fondo (sezione 8). Le dinamiche si chiamano [CI-1], [CI-2]…

## 1. Scopo e confini

**Scopo.** Far vivere la casa come nella vita vera di una città italiana: cercarla, capirla, comprarla senza farsi fregare, abitarla (utenze, guasti, lavori), convivere con il condominio e i vicini, affittarla o prenderla in affitto, farne un mestiere (l'agente immobiliare), e accorgersi dei raggiri che le associazioni dei consumatori e la polizia descrivono da anni. Tutto con i numeri veri dove si trovano, e le persone sempre inventate.

**Confini.**
- Si parla di Trapani e dei paesi della provincia; per i paesi basta un tocco proprio (il Belice, il centro storico che si svuota), non una copia di Trapani.
- Le organizzazioni criminali del gioco restano quelle inventate e satiriche. Qui la mafia non è il tema: il tema è la vita ordinaria di chi cerca un tetto. Le uniche tracce sono i beni confiscati già nel gioco e, come scelta del proprietario, la loro versione abitativa (domanda 3).
- Le truffe sono raccontate come avvertimenti e come cose che il giocatore impara a riconoscere e a denunciare; mai come istruzioni. Il giocatore **non** può fare il truffatore: non c'è un ruolo, un'azione né una ricompensa per ingannare un acquirente o un inquilino. Le truffe le compiono solo personaggi inventati, e finiscono con una segnalazione, un'indagine e, se serve, un processo, come le altre storie del gioco.
- Nessun marchio: agenzie, banche, gestori delle utenze, portali di annunci sono inventati («Banca del Mediterraneo» c'è già). Le istituzioni vere conservano il nome vero (Agenzia delle Entrate, Camera di Commercio, Comune, IACP, Polizia Postale, notariato) ma mai una persona vera: nessun sindaco, notaio, agente o commerciante con il nome vero.
- Niente consulenza legale o fiscale: le cifre servono al gioco e sono segnate «da verificare» dove non sono sicure.

## 2. Cosa c'è già nella mod

Dalla roadmap, da `ECONOMY.md`, `CIVIC.md` e `USI.md`:
- **App Immobiliare** del telefono: case libere su lotti residenziali reali, affitto di € 10-80 al giorno secondo la superficie (+40% nel centro storico), acquisto a 150 volte l'affitto, rivendita al 70%, una casa per giocatore, `/trapani casa`, protezione del lotto.
- **Mutuo** (`Mortgage`, `MortgageTest`): anticipo 20%, 8% d'interesse, 60 rate giornaliere, ripresa dopo tre rate saltate; la «Banca del Mediterraneo» è immaginaria.
- **Morosità e sfratto** dopo tre giorni, con il **Fondo antiusura** (€ 600 senza interessi, rate da € 30).
- **Chiavi e campanello** (`Ospiti`): `/trapani casa chiavi|riprendi`; **Casa piena** (la tavolata, `CasaPiena`).
- **Attività commerciali** acquistabili, con dipendenti NPC (`Dipendenti`, `BusinessOptions`).
- **Arredi**: mobili funzionali in casa (armadi, credenze, frigorifero, letto con la pennichella, la cucina di casa con le ricette), `Permesso` per sapere di chi è la casa, gli avvisi del condominio (`Avvisi`, fogli che cambiano ogni tre giorni), cassette postali.
- **Beni confiscati** con le fasi vere (sigilli, amministratore giudiziario, bando, cantiere, apertura): oggi solo immobili senza abitazioni e senza attività con nome; il piano terra si taglia e si arreda per il nuovo uso (`Restituiti`).
- **Società civile**: voci di quartiere con la fonte e la credibilità che cala, richieste dei vicini e la parola data, il pranzo della domenica, la radio di quartiere.
- **Città**: 26.156 edifici e 36.531 lotti, indirizzi veri, facciate, botteghe, interni con stanze.
- **Giustizia e indagini** (la denuncia, il fascicolo, il processo), **giornale** e **telefono** per le notizie.

Non c'è ancora: la ricerca con visite e trattativa, il preliminare, il notaio, le imposte, i controlli sull'immobile, le utenze, i guasti, i lavori con i titoli, il condominio vero con l'amministratore e l'assemblea, i rapporti di vicinato con regole, i tipi di contratto d'affitto, gli affitti brevi, il mestiere di agente, le agenzie, le truffe, le case popolari, i prezzi per zona.

## 3. La realtà: fatti con le fonti

**Comprare**
1. Per la prima casa comprata da un privato, o da un'impresa che vende in esenzione IVA, l'imposta di registro è del 2% (minimo € 1.000) e le imposte ipotecaria e catastale sono di € 50 ciascuna; se vende un'impresa con IVA, l'IVA è del 4% e le altre tre imposte sono fisse di € 200 ciascuna. La base può essere il valore catastale (criterio «prezzo-valore»). L'agevolazione vale per le categorie catastali da A/2 ad A/7, non per A/1, A/8 e A/9 [3].
2. Chi non vende la precedente prima casa entro un anno dal nuovo acquisto perde il beneficio e paga la differenza, con sanzioni e interessi [3]. I requisiti fini (residenza, under 36 con ISEE) sono nella guida dell'Agenzia delle Entrate: da verificare prima di metterli nel gioco [3].
3. Prima di comprare si controllano: visura e planimetria catastale (devono corrispondere allo stato di fatto), ispezione ipotecaria (ipoteche, pignoramenti, cause trascritte), conformità edilizia e urbanistica, attestato di prestazione energetica (obbligatorio), agibilità, regolamento di condominio [20].
4. La caparra confirmatoria (art. 1385 c.c.): se inadempie chi l'ha data, l'altra parte la tiene; se inadempie chi l'ha ricevuta, deve restituirla doppia [20]. Il preliminare si registra entro 20 giorni e si può trascrivere: la trascrizione protegge l'acquirente dalle vendite e dalle ipoteche successive, e la fa il notaio [21].
5. Il notaio agisce in posizione di terzietà rispetto alle parti e fa controlli a tutela dell'acquirente; le guide notarili consigliano di interpellarlo fin dal preliminare [21].
6. Con il decreto «Salva casa» (D.L. 69/2024, L. 105/2024) sono cambiate le tolleranze costruttive, le difformità parziali e i cambi di destinazione d'uso; le difformità non sanabili restano un rischio dell'acquirente [18][19].

**Abitare**
7. I titoli edilizi del Testo unico sono: edilizia libera, CILA, SCIA, SCIA alternativa al permesso di costruire, permesso di costruire [18][19]. Dopo il «Salva casa» sono cambiati i moduli unici, adottati dalle Regioni con tempi diversi: da verificare per la Sicilia [19].
8. Detrazione per le ristrutturazioni nel 2026: 50% sulla prima casa e 36% sulle altre, su un massimo di € 96.000 per unità, in 10 quote annuali; Superbonus e bonus barriere al 75% non attivi dal 1° gennaio 2026; le aliquote del 2027 sono discordanti tra le fonti: da verificare [22].
9. A Trapani l'acqua è erogata a turni; nel 2026 si sono avute sospensioni, autobotti, un'ordinanza sull'uso dell'acqua potabile in una parte del centro storico e la richiesta del Comune di numeri di assistenza (linea telefonica tutti i giorni dalle 8 alle 20) [12][13]. I turni esatti oggi: da verificare presso il Comune [12].
10. La TARI 2026 di Trapani è stabilita dalla delibera consiliare n. 71/2025; il Comune ha un bonus per famiglie a basso reddito ISEE con residenza da almeno 12 mesi [25]. Importi e calendario della raccolta: da verificare.
11. Condominio: l'amministratore è obbligatorio oltre otto condomini (soglia alzata dalla L. 220/2012; si contano i proprietari, non le unità) [11][24]. Le decisioni ordinarie dell'assemblea seguono la maggioranza dei presenti che rappresenti almeno la metà del valore in millesimi (art. 1136 c.c.); le maggioranze per le innovazioni e le spese straordinarie sono più alte: da verificare [10][24].
12. Rumori: l'art. 844 c.c. consente le immissioni solo entro la «normale tollerabilità», senza decibel fissi; l'art. 659 c.p. punisce chi disturba il riposo con rumori o schiamazzi (fino a tre mesi di arresto o € 309 di ammenda); gli orari di silenzio dipendono dalle ordinanze comunali e dal regolamento di condominio; prima della causa civile c'è la mediazione [23].

**Affittare**
13. Contratto a canone libero «4+4»: quattro anni con rinnovo automatico di altri quattro. Contratto «3+2» a canone concordato: solo nei comuni ad alta tensione abitativa, canone dentro i limiti degli accordi locali, aggiornamento ISTAT. Esistono i transitori e quelli per studenti universitari [8][9]. Quali comuni della provincia rientrano tra quelli «ad alta tensione»: da verificare.
14. Ogni contratto di locazione abitativa si registra entro trenta giorni; cedolare secca al 21% (4+4) o al 10% (concordato, dove previsto) [8]. Se il 10% valga per gli studenti: fonti discordanti, da verificare [8]. Nel 2025 il 4+4 è stato scelto solo da circa il 35-40% dei contratti registrati [9].
15. Il deposito cauzionale per le abitazioni non può superare tre mensilità (art. 11 L. 392/1978): da verificare sulla fonte ufficiale.
16. Affitti brevi e turistici: dal 1° gennaio 2025 serve il **CIN** (codice identificativo nazionale), chiesto sul portale del Ministero del Turismo, esposto fuori dall'immobile e negli annunci; sostituisce il codice regionale; sanzioni fino a € 8.000 per chi non lo ha; norme di sicurezza a parte [1][2]. L'imposta di soggiorno a Trapani esiste ma importi e regole: da verificare [27].

**Fare l'agente**
17. L'agente immobiliare è un «agente d'affari in mediazione» (L. 39/1989): diploma di scuola superiore, corso di formazione riconosciuto dalla Regione (circa 150 ore), esame alla Camera di Commercio, poi SCIA al Registro delle Imprese; il vecchio ruolo è soppresso, la Camera verifica ogni quattro anni che i requisiti restino; sono in discussione le modifiche (laurea idonea): da verificare [5][6].
18. Le quotazioni dell'Osservatorio del mercato immobiliare (OMI) dell'Agenzia delle Entrate danno intervalli per zona, tipo e semestre. Per Trapani un aggregatore le riporta con la zona B1 (centro storico da Via XXX Gennaio a Torre Ligny) la più cara, fino a circa 1.300 €/m² per le compravendite, e la E6 (Fulgatore) la più bassa, circa 410 €/m²: da verificare sulla banca dati ufficiale dell'Agenzia delle Entrate prima di usarle [7].
19. La provvigione tipica e la sua ripartizione tra venditore e acquirente non sono fissate dalla legge: nel gioco si usa una percentuale dichiarata «di fantasia» (domanda 4).

**Raggiri**
20. La Polizia Postale e le associazioni dei consumatori mettono in guardia da: annunci troppo brevi o con prezzi troppo bassi, il «proprietario all'estero» che non fa visitare e chiede una caparra con bonifico, la richiesta di spostare la trattativa fuori dalla piattaforma, i finti cartelli «affittasi» sui portoni (caso segnalato in ottobre 2026), il pagamento anticipato senza aver visto la casa [4]. La raccomandazione costante: non versare caparre senza visita, contratto e verifica del proprietario; denunciare [4].
21. Prima del rogito si possono scoprire ipoteche, pignoramenti e una vendita già trascritta per altri; la trascrizione del preliminare protegge dal doppio acquirente [20][21].

**Edilizia popolare e centri storici**
22. L'IACP di Trapani realizza e gestisce alloggi popolari; i comuni pubblicano i bandi e le graduatorie. A Trapani sono stati consegnati nel 2022 ventidue alloggi di edilizia sociale (via Pantelleria), assegnati dal Comune con avviso e graduatoria; a Marsala ne sono previsti venticinque in contrada Amabilina. I bandi in corso: da verificare [14][15].
23. Il terremoto del Belice del 1968 ha svuotato centri come Salemi; la «Case a un euro» di Salemi è un'asta con base simbolica di un euro, con l'obbligo di presentare il progetto di ristrutturazione entro un anno e di ricostruire sullo stesso luogo; alcune case del quartiere Rabato sono state sequestrate perché pericolanti [16][17]. Lo stato attuale del bando: da verificare [16].

## 4. Le dinamiche proposte

Ordine: dalle più costruibili e utili alle più ambiziose. Per ogni voce: **Il giocatore** (vede e fa), **La città** (chi, quando, dove), **Regole e dati**, **Prova senza il gioco**, **Aspetto e suoni**, **Si appoggia a**. Le prove senza il gioco seguono il modo già in uso: classi di piano pure provate con JUnit, anteprime disegnate con `tools/preview_citta.py` e le schermate del telefono con script Python in `tools/`. Modelli in Blockbench, texture disegnate in Python, suoni sintetizzati da zero: nessun asset scaricato.

### Comprare

**[CI-1] Bacheca degli annunci, con prezzi per zona.** *Il giocatore* apre l'app Immobiliare e trova una bacheca: ogni annuncio ha indirizzo, metri quadri, piano, stato, classe energetica, prezzo e il nome dell'agenzia inventata; filtri per zona, prezzo e tipo. *La città*: gli annunci cambiano ogni tre giorni; il 60% sono case di proprietari privati NPC che vendono (la casa ha una luce spenta e una scritta «vendesi» in vetro), il resto passa dalle agenzie. *Regole*: il prezzo base è €/m² della zona (tabella `ZonaPrezzo` con le zone di Trapani: centro storico, Via Fardella, Casa Santa, borgate, Erice…) moltiplicato per stato e piano; i valori partono dalla banca dati dell'Agenzia delle Entrate [7][18] e sostituiscono il «150 volte l'affitto» solo dopo il controllo del proprietario. *Prova*: `ListinoImmobiliTest` (prezzo per zona, per stato, mai negativo, ripetibile con lo stesso seme). *Aspetto*: schede disegnate in Python nello stile delle altre app; suono di campanellino per un nuovo annuncio. *Si appoggia a*: realestate, phone, economy, world (lotti), residents (proprietari).

**[CI-2] Scheda dell'immobile e fascicolo dei documenti.** *Il giocatore* apre la scheda di un immobile e vede il «fascicolo»: planimetria, visura catastale, classe energetica (APE), anno, stato di agibilità, ipoteche dichiarate. Alcuni campi sono vuoti o «da richiedere». *La città*: il venditore NPC li consegna solo su richiesta, il notaio li chiede per il rogito [3][20]. *Regole*: `FascicoloImmobile` (record immutabile con i campi e uno stato `noto/da verificare/nascosto`); la classe energetica influisce su costo delle bollette ([CI-14]) e prezzo; la planimetria combacia o no con la casa vera (stanza aggiunta). *Prova*: `FascicoloImmobileTest` (coerenza tra campi, nessun campo nascosto senza ragione di trama). *Aspetto*: fogli stampati con carta intestata inventata, timbri disegnati; suono di fotocopiatrice sintetizzato. *Si appoggia a*: realestate, world, dialogue, phone, usi (fotocopiatrice, schedario).

**[CI-3] La visita con l'agente.** *Il giocatore* prenota una visita dall'app: nell'ora fissata l'agente NPC aspetta davanti al portone con le chiavi, apre, mostra le stanze e risponde alle domande («da quanti anni c'è l'umidità?»). Si può misurare il silenzio, aprire i rubinetti, guardare il contatore. *La città*: l'agente lavora dal lunedì al sabato, 9-13 e 16-19; chi arriva in ritardo di venti minuti trova un biglietto; di sabato i vicini guardano dalla finestra. *Regole*: `VisitaPlan` (finestra oraria, tolleranza, esito: chiusa/in corso/saltata); durante la visita il giocatore può «controllare» punti precisi (cucina, bagno, soffitto, finestre, contatore) e scoprire difetti che nell'annuncio non c'erano. *Prova*: `VisitaPlanTest` (orari, ritardi, nessuna visita fuori orario); i difetti scoperti sono dati in tabella. *Aspetto*: macchie di umidità e crepe come texture su blocchi, disegnate in Python; suono di chiavi, serratura che scatta, gocciolio. *Si appoggia a*: personaggi, dialogue, residents (routine dell'agente), arredi, world.

**[CI-4] Proposta d'acquisto e trattativa.** *Il giocatore* sceglie un'offerta e una caparra e la manda; il venditore accetta, rilancia o rifiuta in un tempo di gioco di due o tre giorni, dalla sua risposta sul telefono. *La città*: il venditore ha un prezzo minimo nascosto (dipende da fretta, età, debiti, eredità: chi vende per l'eredità cede di più; chi ha bisogno dei soldi per le cure, anche); può esserci un altro offerente NPC. *Regole*: `TrattativaPlan` (offerta, controfferta, tetto, concorrenza); una proposta accettata e firmata vincola per un periodo e la caparra resta bloccata [4][20]. *Prova*: `TrattativaPlanTest` (convergenza, rialzi limitati, nessun accordo sotto il minimo). *Aspetto*: lettera di proposta su carta; suono di penna. *Si appoggia a*: economy, dialogue, residents, phone.

**[CI-5] Preliminare, registrazione e trascrizione.** *Il giocatore* firma il preliminare dal notaio o in agenzia; compare la scadenza dei 20 giorni per registrare [21] e la scelta di trascrivere. Se si salta la trascrizione, un'altra persona può comprare prima (vedi [CI-37]). *Regole*: `PreliminareRegistro` (caparra confirmatoria che si perde o si riceve doppia, art. 1385 c.c. [20], scadenza per il rogito, penale). *Prova*: `PreliminareRegistroTest` (caparra persa, restituita doppia, scadenze, trascrizione che protegge). *Aspetto*: contratto con timbro fiscale disegnato; suono del timbro. *Si appoggia a*: economy, realestate, justice (se c'è una causa), notaio come ruolo.

**[CI-6] Il rogito dal notaio.** *Il giocatore* va in uno studio notarile inventato (con arredi: scrivania, libreria, targa), legge l'atto con il notaio NPC, paga le imposte e riceve le chiavi. *La città*: gli studi notarili aprono 9-13 e 16-18:30 dal lunedì al venerdì; per il rogito serve prenotare. *Regole*: `ImposteAcquisto` con le aliquote: prima casa da privato 2% (minimo € 1.000) + € 50 + € 50; seconda casa con aliquota maggiore; da impresa con IVA 4% + tre fisse € 200 [3]; spese notarili in tabella di fantasia («da verificare»: onorari reali). *Prova*: `ImposteAcquistoTest` con esempi dalla guida dell'Agenzia delle Entrate [3]. *Aspetto*: studio notarile (modello Blockbench della scrivania con il pesante calamaio, targa in ottone), suono di firma e del sigillo. *Si appoggia a*: personaggi (notaio inventato), arredi, economy, justice (ruoli istituzionali).

**[CI-7] Prima casa e agevolazioni.** *Il giocatore* dichiara se è la prima casa e ha i requisiti; l'ufficio gli dice «sì, no, forse»; se in seguito non rispetta le regole (vende la casa precedente in ritardo [2]) riceve la richiesta di differenza e una sanzione. *Regole*: `PrimaCasaPlan` (requisiti semplificati, decadenza dopo un anno) con avviso chiaro che il gioco semplifica [3]. *Prova*: `PrimaCasaPlanTest`. *Aspetto*: modulo disegnato; suono di timbro. *Si appoggia a*: economy, realestate, civic (Agenzia delle Entrate come istituzione).

**[CI-8] Mutuo con perizia.** *Il giocatore* chiede il mutuo alla banca: allo sportello il funzionario guarda reddito (stipendio e attività), altri debiti, anticipo, e dispone la **perizia** sull'immobile, che può valere meno del prezzo: allora il mutuo copre una quota minore. *La città*: il perito (NPC, geometra) fa il sopralluogo in tre giorni; la banca risponde in una settimana di gioco. *Regole*: estende `Mortgage` con `PeriziaBanca` (valore peritale = prezzo × stato × classe energetica ± zona), rapporto massimo mutuo/valore (80% di base, da verificare) [3]; il tasso di fantasia dipende dal rapporto; gli under 36 con ISEE basso possono avere condizioni migliori («da verificare» la formula vera). *Prova*: `PeriziaBancaTest` e `MortgageTest` esteso (importi, rifiuti, rate). *Aspetto*: finestra della banca, perizia con foto; suono di stampante. *Si appoggia a*: economy, realestate (Mortgage), personaggi (funzionario, perito), phone.

**[CI-9] Il tavolo dei controlli: visura, ipoteche, urbanistica.** *Il giocatore* può richiedere, prima di firmare, la **visura catastale**, l'**ispezione ipotecaria**, la **conformità urbanistica** dal Comune e l'**APE**, pagando diritti piccoli e aspettando uno-tre giorni di gioco [20]. Ogni documento mostra cosa trova: ipoteca aperta, pignoramento, difformità edilizia, agibilità mancante. *La città*: l'ufficio tecnico del Comune e gli uffici del catasto e dei registri sono aperti la mattina; di sera la coda diventa un messaggio sul telefono. *Regole*: `ControlliImmobile` (tutti i controlli deterministici sul fascicolo [CI-2]; costo e tempi in tabella; esito sicuro solo se si chiede il documento giusto). *Prova*: `ControlliImmobileTest` (ogni raggiro in [CI-35..41] è scoperto da almeno un controllo, e nessun controllo accusa una casa regolare). *Aspetto*: sportelli con numeretti (già presenti), fogli. *Si appoggia a*: civic, usi (numeretti), world, justice.

**[CI-10] Conformità edilizia, abusi e sanatoria.** *Il giocatore* scopre che la veranda o il sottotetto non sono in regola; un tecnico NPC spiega le strade: tolleranza, sanatoria dove possibile, o niente da fare [18][19]. Può trattare un ribasso, rinunciare, o pagare e regolarizzare con costi e tempi. *Regole*: `DifformitaPlan` (tipi: tolleranza, parziale sanabile, non sanabile; costo; tempo); le case non sanabili non si finanziano con mutuo e non si vendono: il notaio si rifiuta. *Prova*: `DifformitaPlanTest` (percorsi; tabella da «Salva casa», con avviso «da verificare» per i dettagli) [19]. *Aspetto*: la veranda abusiva come struttura in vetro e alluminio di cui si vede la traccia; cantiere con sigilli di legalità disegnati. *Si appoggia a*: civic (ufficio tecnico), world, justice (ordini di demolizione), realestate.

### Abitare

**[CI-11] Il trasloco.** *Il giocatore* sceglie data e furgone (un veicolo di servizio inventato già nel gioco di Vehicles) e carica scatoloni: dopo lo scarico i mobili possono andare in casa con gli arredi funzionali. *La città*: i vicini controllano il parcheggio; il trasloco di domenica mattina irrita; l'ascensore fuori servizio fa salire a piedi. *Regole*: `TraslocoPlan` (volume dei mobili, ore, costo, danni possibili a spigoli). *Prova*: `TraslocoPlanTest`. *Aspetto*: modello Blockbench dello scatolone e del carrello; suono di nastro adesivo e di passi sulle scale. *Si appoggia a*: vehicles, arredi, residents (vicini), realestate.

**[CI-12] Arredare e scegliere il tipo di casa.** *Il giocatore* ha un budget e un catalogo: cucina a gas o a induzione, divano, tavolo, tende; i negozi di arredamento inventati consegnano e montano in due-quattro giorni. Le dimensioni delle stanze (dal piano di interno già nel gioco) dicono cosa ci sta. *La città*: il mobiliere ha un orario, consegna con il furgoncino, il montatore NPC fa i buchi. *Regole*: `PreventivoArredo` (superficie utile, catalogo in dati, bonus mobili [22] come sconto di fantasia). *Prova*: `PreventivoArredoTest`. *Aspetto*: nuovi modelli Blockbench (divano, tavolo, lampada) disegnati e testati con il contact sheet. *Si appoggia a*: arredi, food (cucina), economy, dialogue.

**[CI-13] Le utenze: luce, gas, acqua, internet.** *Il giocatore* entrando in casa deve **attivare** i contratti dall'app (o in un negozio dell'operatore inventato): luce, gas, acqua, internet; compare la lettura del contatore e la prima bolletta ogni due «mesi» di gioco (otto giorni). *La città*: gli sportelli degli operatori aprono 9-13 e 15-18; i tecnici arrivano in una finestra di quattro ore e si possono perdere; senza contratto la casa è al buio e il frigo spento. *Regole*: `UtenzePlan` (attivazione, voltura, consumo per classe energetica e persone, addebito). *Prova*: `UtenzePlanTest` (consumi, addebiti, mora). *Aspetto*: contatore a muro (modello), rubinetti con suono d'acqua, interruttore. *Si appoggia a*: economy, phone, personaggi (tecnico), arredi.

**[CI-14] L'acqua a turni di Trapani.** *Il giocatore* scopre che l'acqua non arriva sempre: il calendario dei turni dice quando c'è; chi ha un serbatoio con autoclave regge, chi no resta a secco; in emergenza c'è l'autobotte con la coda e la linea del Comune [12][13]. *La città*: in estate i turni si allungano; durante un'ordinanza di non potabilità nel centro storico si compra l'acqua in bottiglia; i vicini si prestano i secchi. *Regole*: `TurniAcquaPlan` (turni per quartiere, serbatoio: litri, consumo; stagione; ordinanza); i valori veri dei turni «da verificare» presso il Comune [12]. *Prova*: `TurniAcquaPlanTest` (serbatoio che si svuota, ricarica, ordinanza). *Aspetto*: serbatoio sul tetto (modello), rubinetto che gorgoglia e poi tace, camion dell'autobotte; i suoni sono sintetizzati. *Si appoggia a*: world, events (crisi idrica come evento), civic, residents, usi (dispenser).

**[CI-15] Rifiuti e tassa rifiuti.** *Il giocatore* ritira dal Comune i sacchetti, ha un calendario di raccolta differenziata (umido, plastica, carta, vetro), paga la TARI; chi sbaglia riceve un biglietto dal vigile ambientale; con l'ISEE basso chiede il bonus [25]. *La città*: i camion passano all'alba; il giorno dell'umido l'androne puzza; i condomini litigano per i bidoni. *Regole*: `RifiutiPlan` (calendario per quartiere, errori, sanzioni, bonus per ISEE: «da verificare» le tariffe vere). *Prova*: `RifiutiPlanTest`. *Aspetto*: mastelli colorati (modello), suono del camion a gancio. *Si appoggia a*: civic, world, residents, economy.

**[CI-16] Guasti e manutenzione.** *Il giocatore* subisce un guasto (perdita, caldaia, infiltrazione dal tetto, serratura, zanzariere rotte); chiama l'idraulico o l'elettricista o il fabbro dall'app, concorda il prezzo, e se è un guasto delle parti comuni lo gira all'amministratore. *La città*: gli artigiani inventati lavorano 8-13 e 15-18, reperibili nei weekend con maggiorazione; il maestro anziano ha il tariffario in testa e dice «una vita». *Regole*: `GuastoPlan` (tipi, gravità, parte privata o comune, costo, tempo; chi paga, dal condominio o dal proprietario, o dall'inquilino se piccolo: [CI-28]). *Prova*: `GuastoPlanTest`. *Aspetto*: macchie, secchio sotto la goccia, scintille leggere (particelle semplici); suoni sintetizzati. *Si appoggia a*: mestieri (apprendistato), economy, phone, personaggi.

**[CI-17] Ristrutturare: titoli, tecnico, cantiere.** *Il giocatore* sceglie un lavoro (cambiare il bagno, abbattere un tramezzo, rifare l'impianto) e il gioco dice quale titolo serve: edilizia libera, **CILA**, **SCIA** o permesso [18][19]; incarica un geometra NPC, presenta la pratica allo sportello del Comune e aspetta; il cantiere ha cartello, ponteggio, polvere. *La città*: gli orari del cantiere (non nelle ore di riposo), i vicini che si lamentano, il camion dei detriti; i cantieri non autorizzati si segnalano alla Polizia Municipale. *Regole*: `LavoriPlan` (lavoro → titolo, costo, giorni, rumore; lavori non dichiarati → [CI-10]). *Prova*: `LavoriPlanTest` (tabella lavori/titolo), e anteprima con la facciata in ponteggio. *Aspetto*: ponteggio, betoniera (modelli già in parte presenti per i cantieri di confisca), suono del martello pneumatico. *Si appoggia a*: civic (cantieri), world (strutture NBT), personaggi, economy, justice.

**[CI-18] Detrazioni, rimborsi e bonus edilizi.** *Il giocatore* paga i lavori e chiede la detrazione: 50% sulla prima casa, 36% sulle altre, su un massimo di € 96.000, restituiti in 10 quote annuali (nel gioco, un'anno = un ciclo) [22]. Con il lavoro non dichiarato o la fattura sbagliata la detrazione salta. *Regole*: `DetrazioneEdilizia` (aliquota per tipo, tetto, quote; aggiornamento per gli anni dopo il 2026 «da verificare» [22]). *Prova*: `DetrazioneEdiliziaTest`. *Aspetto*: foglio del commercialista (ruolo inventato). *Si appoggia a*: economy, civic.

### Il condominio

**[CI-19] Il palazzo come condominio vero.** *Il giocatore* che compra un appartamento entra in un condominio: il palazzo ha un nome inventato, il regolamento, le **tabelle millesimali** e le parti comuni (scala, androne, tetto, cortile, ascensore). Davanti al portone c'è la tabella con amministratore e telefono. *La città*: i palazzi veri della città (blocchi di appartamenti, palazzi nobiliari divisi) si abitano con 4-12 condòmini NPC; l'androne ha le cassette postali e la bacheca (già presenti). *Regole*: `CondominioModel` (unità, millesimi, spese ordinarie, fondo); l'amministratore è obbligatorio oltre otto condomini [11][24]. *Prova*: `CondominioModelTest` (somma dei millesimi a 1.000, ripartizione). *Aspetto*: targa dell'amministratore, cartello «scala B», sporcizia sulla scala se non si paga. *Si appoggia a*: world (edifici in più unità), usi (Avvisi, cassette), residents, realestate.

**[CI-20] L'amministratore.** *Il giocatore* può essere condomino o, con la qualifica, amministratore: incassa le quote, paga le fatture, convoca l'assemblea, tiene il rendiconto; se non lo fa, i condomini lo contestano. *La città*: l'amministratore NPC ha l'ufficio, risponde al telefono 9-13, gestisce una decina di palazzi; ritarda a rispondere se è carico. *Regole*: `AmministratorePlan` (quote, scadenze, rendiconto, revoca). *Prova*: `AmministratorePlanTest`. *Aspetto*: ufficio con schedari (già disponibili). *Si appoggia a*: civic, economy, personaggi, usi.

**[CI-21] L'assemblea condominiale.** *Il giocatore* riceve la convocazione, va in androne o in una sala la sera alle 18:30: si discutono ordine del giorno, rendiconto, lavori (tetto, ascensore, facciata). Votano con millesimi; il giocatore ascolta, parla, porta un amico con delega, vota. *La città*: arrivano in ritardo, qualcuno urla, qualcuno non viene e poi contesta; il verbale resta nella bacheca. *Regole*: `AssembleaPlan` (convocazione, quorum: maggioranza dei presenti con almeno metà dei millesimi per le decisioni ordinarie, soglie maggiori per innovazioni e spese straordinarie: da verificare [10][24]; deleghe). *Prova*: `AssembleaPlanTest` (tutti i casi di quorum). *Aspetto*: sedie in cerchio, tavolo con carte, sottofondo di voci sintetizzate. *Si appoggia a*: dialogue, residents, civic, arredi.

**[CI-22] Morosi, liti e mediazione in condominio.** *Il giocatore* può essere moroso, o il vicino moroso mette in crisi il fondo; l'amministratore manda solleciti e poi un decreto; per liti tra condomini c'è la **mediazione** obbligatoria prima della causa [23]. *Regole*: `LitigioCondominioPlan` (solleciti, decreto, mediazione, costo, esito). *Prova*: `LitigioCondominioPlanTest`. *Aspetto*: lettera raccomandata; suono di campanello. *Si appoggia a*: justice (mediazione, tribunale), civic, economy.

**[CI-23] Il portiere.** *Il giocatore* trova nei palazzi grandi un portiere (NPC inventato) con la guardiola: ritira i pacchi, sa chi esce, ascolta, può dire una parola buona o mormorare. *La città*: il portiere esce alle 13 e alle 20, di notte c'è il citofono; il suo giudizio sul giocatore dipende da come lo saluta. *Regole*: `PortierePlan` (turni, memoria dei passaggi, voce di quartiere). *Prova*: `PortierePlanTest`. *Aspetto*: guardiola con il vetro; suono di chiavi. *Si appoggia a*: residents, personaggi, dialogue, voci di quartiere.

### I vicini

**[CI-24] Saluti, favori e confidenza di pianerottolo.** *Il giocatore* incontra i vicini nell'androne: saluti all'ora giusta («bongiornu»), favori (prendere un pacco, innaffiare i gerani, la scorta di sale), scambi di cibo. Dopo qualche favore il vicino offre le chiavi di scorta. *La città*: ogni vicino ha abitudini e carattere; gli anziani che stanno alla finestra; i bambini sulle scale. *Regole*: `VicinatoPlan` (confidenza, richieste, scadenze; le richieste esistenti dei vicini sono riusate). *Prova*: `VicinatoPlanTest`. *Aspetto*: gerani sui balconi (già presenti), suoni di piatti dal pianerottolo. *Si appoggia a*: residents, dialogue, food, richieste dei vicini.

**[CI-25] Rumori, feste e silenzio.** *Il giocatore* può dare una festa o ascoltare la musica forte, e fa rumore anche con il martello; i vicini bussano, chiedono con garbo e poi chiamano la Polizia Municipale. Se il rumore dura oltre l'ora di silenzio, sono guai: art. 844 c.c. («normale tollerabilità») e art. 659 c.p. [23]. *La città*: le ore di silenzio sono quelle dell'ordinanza e del regolamento (di fantasia, «da verificare»); la controra (15-17) è sacra. *Regole*: `RumorePlan` (sorgenti, livelli di fantasia, orari, tolleranza per carattere, escalation: richiamo → segnalazione all'amministratore → vigili → denuncia). *Prova*: `RumorePlanTest`. *Aspetto*: indicatore discreto del rumore; suono di basso sintetizzato attraverso i muri. *Si appoggia a*: residents, civic (Polizia Municipale), justice, dialogue.

**[CI-26] Liti tra vicini e il giudice di pace.** *Il giocatore* può litigare per un parcheggio, una pianta, una macchia d'acqua; ogni lite ha una via: il dialogo, un mediatore del quartiere (un parroco, un anziano rispettato), la mediazione formale, il giudice di pace. *Regole*: `LiteVicinatoPlan` (cause, stadi, costi, esiti). *Prova*: `LiteVicinatoPlanTest`. *Aspetto*: il corridoio del giudice di pace. *Si appoggia a*: justice, civic, residents.

**[CI-27] Pettegolezzo e reputazione del palazzo.** *Il giocatore* ha una reputazione nel palazzo: se non paga le spese, se fa rumore, se è generoso; i vicini lo raccontano agli altri, con la regola delle voci di quartiere (credibilità che cala). *Regole*: `ReputazioneCondominio`. *Prova*: `ReputazioneCondominioTest`. *Si appoggia a*: voci di quartiere, residents, civic.

### Affittare

**[CI-28] I tipi di contratto d'affitto.** *Il giocatore* sceglie il contratto: libero «4+4», concordato «3+2», transitorio, per studenti [8][9]; il gioco spiega cosa cambia: durata, canone, imposte (cedolare secca al 21% o 10% dove previsto [8]), diritto di recesso. *La città*: nel centro storico di Trapani si fanno più contratti brevi per il turismo; nelle borgate vincono i 4+4. *Regole*: `ContrattoLocazione` (tipo, durata, canone, deposito massimo di tre mensilità [da verificare], registrazione entro 30 giorni [8]). *Prova*: `ContrattoLocazioneTest` (ogni tipo con durata e limiti). *Aspetto*: contratto con firma e marca; suono di penna. *Si appoggia a*: realestate, economy, civic (Agenzia delle Entrate).

**[CI-29] Registrazione, deposito e cedolare.** *Il giocatore* registra il contratto e paga imposte o cedolare, versa e riceve il deposito, trova la restituzione alla fine in base allo stato della casa. *Regole*: `RegistrazioneAffitto` (30 giorni [8]); deposito in conto vincolato; verbale di consegna. *Prova*: `RegistrazioneAffittoTest`. *Aspetto*: verbale con foto delle stanze. *Si appoggia a*: economy, civic.

**[CI-30] Il giocatore proprietario con inquilini NPC.** *Il giocatore* mette in affitto una sua casa (o stanza): arrivano candidati con lavoro e storie, anche «brave persone in difficoltà»; sceglie, firma, incassa. *La città*: l'inquilino ha una routine e può diventare amico o problema (ritardi, vicini che si lamentano). *Regole*: `InquilinoPlan` (profilo, affidabilità, reddito, famiglia, durata). *Prova*: `InquilinoPlanTest`. *Aspetto*: persone dal catalogo dei personaggi. *Si appoggia a*: residents, personaggi, dialogue, economy.

**[CI-31] Morosità e sfratto con la procedura vera.** *Il giocatore* proprietario non può «mandar via» in tre giorni: dopo la mora c'è la diffida, la convalida in tribunale, l'ufficiale giudiziario; l'inquilino NPC può avere un accordo; i servizi sociali del Comune e il Fondo antiusura aiutano. *Regole*: `SfrattoPlan` (stadi con tempi e costi: da verificare i tempi veri); si cambia la regola dei tre giorni valida per il giocatore inquilino solo se il proprietario è giocatore. *Prova*: `SfrattoPlanTest`. *Aspetto*: avviso sulla porta, ufficiale giudiziario con il cartellino. *Si appoggia a*: justice, civic, antiusura.

**[CI-32] Studenti e fuorisede.** *Il giocatore* cerca una stanza in affitto: annunci di «posto letto»; contratto per studenti [8]; coinquilini NPC e giocatori (usa `Ospiti`). *La città*: a settembre la città si riempie di richieste; ci si divide la spesa; le bollette si dividono. *Regole*: `StanzaPlan` (posti, quota, spese). Sedi universitarie a Trapani: da verificare. *Prova*: `StanzaPlanTest`. *Si appoggia a*: realestate, residents, civic, Ospiti.

**[CI-33] Affitti brevi, CIN e centro storico turistico.** *Il giocatore* può mettere in affitto breve una casa del centro: serve il **CIN** [1][2], le dotazioni di sicurezza, la comunicazione degli ospiti all'autorità, l'imposta di soggiorno [27]; senza CIN scatta una sanzione fino a € 8.000 [1]. *La città*: in estate il centro storico si riempie di valigie sul selciato e di serrature con codici; i residenti storici sono meno; i prezzi salgono. *Regole*: `AffittoBrevePlan` (CIN, notte, tasse, ospiti, recensioni, ispezioni). *Prova*: `AffittoBrevePlanTest` (con e senza CIN). *Aspetto*: cassetta con tastierino, valigie con rotelle (suono sul selciato). *Si appoggia a*: events, viaggi (turisti), economy, civic.

### Il mestiere di agente

**[CI-34] Diventare agente immobiliare.** *Il giocatore* sceglie questo mestiere: diploma, corso di circa 150 ore (nel gioco una serie di lezioni e quiz brevi), esame alla Camera di Commercio, SCIA al Registro delle Imprese [5][6]; poi apre l'agenzia o entra in una. *La città*: la Camera di Commercio ha l'ufficio, l'esame ha date e commissione NPC. *Regole*: `PercorsoAgente` (requisiti, quiz, tasse; la verifica quadriennale dei requisiti [5]). *Prova*: `PercorsoAgenteTest`. *Aspetto*: aula, esame scritto. *Si appoggia a*: missions, civic, economy, dialogue.

**[CI-35] Incarico, stima e provvigione.** *Il giocatore* agente va dal proprietario, lo convince a dare un incarico, stima la casa con le quotazioni di zona [7][18] e fa una scheda; se trova l'acquirente, incassa una provvigione dichiarata di fantasia (percentuale della vendita, divisa tra le parti; domanda 4). *Regole*: `IncaricoAgente`, `ProvvigionePlan`; stima sbagliata → casa invenduta. *Prova*: `ProvvigionePlanTest`. *Si appoggia a*: economy, dialogue, realestate.

**[CI-36] Visite, abbinamenti e reputazione dell'agente.** *Il giocatore* agente abbina clienti NPC con esigenze (famiglia, studente, pensionato) a immobili, organizza le visite, evita di spingere case con difetti nascosti; la reputazione dell'agenzia sale se tutto è corretto. *Regole*: `AbbinamentoPlan`, `ReputazioneAgenzia`. *Prova*: `AbbinamentoPlanTest`. *Si appoggia a*: residents, personaggi, dialogue, missions.

### Le agenzie del territorio e i raggiri

**[CI-37] Il catalogo delle agenzie.** *Il giocatore* trova in città e in provincia **agenzie con nomi inventati** (da controllare con il Registro delle Imprese per non coincidere con nomi reali): alcune serie e trasparenti, alcune superficiali, alcune ambigue. Ogni agenzia ha insegna, vetrina con annunci, titolare NPC, voti dei clienti e una reputazione che cambia con i fatti. *La città*: orari 9-13 e 16-19:30 dal lunedì al sabato; le vetrine sono quelle che il giocatore vede passando. *Regole*: `AgenziaProfilo` (onestà, difetti, specializzazioni). *Prova*: `AgenziaProfiloTest` (nomi mai uguali a quelli di un elenco di nomi bloccati, mai marchi). *Aspetto*: insegne e vetrine disegnate in Python. *Si appoggia a*: world (botteghe), personaggi, residents, economy.

**[CI-38] Annunci fantasma e case che non ci sono.** *Il giocatore* trova un annuncio con un prezzo troppo basso, descrizione corta e foto che non combaciano; il «proprietario» è all'estero, vuole una caparra con bonifico e non permette la visita [4]. *Cosa si impara*: sono i segnali che la Polizia Postale indica [4]; il giocatore può chiedere una visita, il numero di catasto e il documento; se pagasse, perderebbe i soldi e potrebbe denunciare. *Regole*: `RaggiroAnnuncioFantasma` (segnali, soglia di sospetto, perdita, segnalazione). Nessun comando o dato per realizzare una truffa: solo la prospettiva di chi la subisce. *Prova*: `RaggiriTest` (ogni raggiro ha almeno due segnali visibili e almeno un controllo che lo scopre). *Aspetto*: annuncio di carta con una foto «troppo bella». *Si appoggia a*: phone, justice, investigation, economy.

**[CI-39] Il falso proprietario e la caparra a chi non è padrone.** *Il giocatore* cerca di comprare da qualcuno che non è il proprietario (o ha una procura dubbia). *Cosa si impara*: il controllo del titolo di provenienza, l'ispezione ipotecaria e il notaio [20][21]; chi controlla scopre il nome vero. *Regole*: `RaggiroFalsoProprietario`. *Prova*: coperto da `RaggiriTest`. *Si appoggia a*: justice, investigation, civic.

**[CI-40] La doppia vendita.** *Il giocatore* firma il preliminare con una persona che ha già venduto a un altro; se non ha trascritto il preliminare perde il diritto sulla casa e può solo chiedere il risarcimento; se ha trascritto, è protetto [21]. *Regole*: `RaggiroDoppiaVendita` con le date di trascrizione. *Prova*: coperto da `RaggiriTest` (ordine delle trascrizioni). *Si appoggia a*: justice, economy.

**[CI-41] Abusi non sanabili, ipoteche nascoste e stanze affittate a più persone.** *Il giocatore* incontra: una casa con un'ipoteca che non compare nell'annuncio; un ampliamento abusivo che non si può sanare [18][19]; una stanza affittata a più persone contemporaneamente (stesse chiavi, stessa data). *Cosa si impara*: le visure [20], la verifica del contratto registrato, la denuncia; il gioco non mostra come organizzarlo, solo cosa si vede dalla parte di chi cerca. *Regole*: `RaggiroImmobile` (varianti con i loro segnali). *Prova*: coperto da `RaggiriTest`. *Si appoggia a*: justice, investigation, civic.

**[CI-42] Segnalare e farsi aiutare.** *Il giocatore* può andare allo sportello dei consumatori di un'associazione inventata, alla Polizia Postale (inventata come ufficio, istituzione vera) e presentare una denuncia con le prove (screenshot dell'app, contratto, bonifico); parte un fascicolo come negli altri casi. *Regole*: `SegnalazioneRaggiro` (prove che servono, tempi, esiti: recupero parziale, truffatore catturato). *Prova*: `SegnalazioneRaggiroTest`. *Aspetto*: sportello con volantini. *Si appoggia a*: justice, investigation, phone, civic.

### Case pubbliche, beni confiscati, borghi

**[CI-43] Case popolari e IACP.** *Il giocatore* con un reddito basso può fare domanda per un alloggio popolare: bando del Comune, requisiti e punteggi, graduatoria, assegnazione [14][15]; l'alloggio ha canone ridotto, manutenzione a ritmo lento, a volte occupazioni abusive: il gioco mostra gli esiti con il Comune, non come istruzioni. *Regole*: `GraduatoriaERP` (punteggio da ISEE, famiglia, sfratto; bandi poco frequenti: da verificare i criteri veri della Regione Siciliana). *Prova*: `GraduatoriaERPTest`. *Aspetto*: palazzine popolari dalla città (modelli già in parte nella mappa); sportello IACP. *Si appoggia a*: civic, residents, economy, realestate.

**[CI-44] Beni confiscati abitativi.** *Il giocatore* vede, oltre al bene confiscato non abitativo già presente, un **alloggio** confiscato assegnato dal Comune con bando a famiglie fragili, o a un'associazione per case di accoglienza. *Regole*: oggi `ConfiscationPlanner` esclude le abitazioni; qui l'estensione è una **scelta del proprietario** (domanda 3), con la stessa cautela (nessuna attività né persona reale) [CIVIC.md]. *Prova*: `ConfiscationPlannerTest` esteso. *Si appoggia a*: civic (bandi), justice, realestate.

**[CI-45] Case a un euro e borghi che rinascono.** *Il giocatore* in provincia (Salemi, borghi del Belice) trova case all'asta a un euro: obbligo di presentare il progetto entro un anno e ristrutturare, rischio che la casa sia pericolante o sequestrata [16][17]. *La città*: il Comune è presente con un banco, il paese si ripopola, arrivano stranieri. *Regole*: `CasaUnEuro` (asta, termine di 365 giorni, penale). *Prova*: `CasaUnEuroTest`. *Aspetto*: case diroccate del quartiere antico, ponteggi. *Si appoggia a*: viaggi, civic, world, realestate.

**[CI-46] Eredità, successione e casa dei nonni.** *Il giocatore* eredita una casa dall'anziano NPC (già c'è il lutto): imposte e voltura, le spese condominiali arretrate, l'umido, il vicino curioso; si può tenere, affittare, vendere. *Regole*: `SuccessionePlan`. *Prova*: `SuccessionePlanTest`. *Si appoggia a*: residents, economy, civic, justice.

**[CI-47] Vendere la propria casa.** *Il giocatore* mette la casa in vendita, sceglie l'agenzia o fa da solo, riceve visite e offerte NPC, paga le imposte sulla vendita (da verificare) [3]; la rivendita al 70% diventa prezzo di mercato per zona. *Regole*: `VenditaCasaPlan`. *Prova*: `VenditaCasaPlanTest`. *Si appoggia a*: realestate, economy, dialogue.

**[CI-48] Il mercato che si muove.** *Il giocatore* vede i prezzi cambiare con la vita della città: una crisi idrica [12][13], i turisti d'estate, un cantiere che finisce, un bene confiscato riaperto, il centro storico che si svuota o si riempie. *Regole*: `MercatoImmobiliare` (indice per zona, aggiornato ogni ciclo, limiti). *Prova*: `MercatoImmobiliareTest` (nessun salto oltre una soglia, ripetibile). *Aspetto*: grafico nell'app. *Si appoggia a*: events, economy, civic, phone.

**[CI-49] Coinquilini e proprietà condivise tra giocatori.** *Il giocatore* condivide una casa con altri giocatori: contratto, quote, spese, regole della convivenza, e uscita. *Regole*: `ConvivenzaPlan` (usa `Ospiti`). *Prova*: `ConvivenzaPlanTest`. *Si appoggia a*: multiplayer, realestate, economy.

**[CI-50] Più case per giocatore e il portafoglio immobiliare.** *Il giocatore* può avere più case (con costo e imposte maggiori sulla seconda casa), affittarle, venderle, gestire un portafoglio con un'app. *Regole*: sostituisce il limite di una casa; `PortafoglioPlan`. *Prova*: `PortafoglioPlanTest`. *Si appoggia a*: realestate, economy, phone.

## 5. Rischi e tutele

- **Truffe come istruzioni.** Le voci [CI-38..41] mostrano solo i segnali e la difesa; il giocatore non può impersonare il truffatore e non ci sono comandi o passaggi riproducibili. I raggiri sono eseguiti solo da personaggi inventati e hanno conseguenze.
- **Persone e marchi reali.** Agenzie, banche, notai, geometri, amministratori sono inventati; i nomi delle agenzie si controllano con il Registro delle Imprese e con `NomiBloccati`; nessun sindaco, notaio o agente con nome vero. I portali di annunci non hanno nome vero.
- **Mafia.** I beni confiscati abitativi ([CI-44]) sono una scelta del proprietario; mai un immobile con un indirizzo vero associato a un gruppo criminale; mai un paese vero associato a un gruppo.
- **Cifre e leggi.** Imposte, tempi e requisiti cambiano: ogni cifra nel gioco ha una nota «semplificato» e va rivista a ogni versione; le voci segnate «da verificare» (tolleranze, tempi dello sfratto, onorari, tassi, quotazioni OMI) vanno controllate sulla fonte ufficiale prima di entrare nel gioco.
- **Dati personali e finanziari.** Nel gioco nessun dato vero: IBAN, nomi, indirizzi privati sono inventati; l'app non chiede mai dati veri.
- **Ritmo e noia.** Burocrazia a pezzi: ogni passaggio ha un tempo di gioco breve, una scena e una ricompensa; l'agente fa saltare le attese a chi lo desidera, con un costo.
- **Equilibrio.** Il prezzo per zona può far saltare l'economia attuale: va introdotto con la verifica dei valori e con una migrazione dei salvataggi (come nelle migrazioni già provate da `MigrazioniTest`).
- **Prestazioni.** Annunci, mercati e condomini si calcolano pigramente al cambio di giorno, non a ogni tick, come le scorte dei negozi.
- **Rispetto.** Gli sfratti, la povertà e le case popolari si raccontano con dignità, senza battute sulle persone; nessuna satira durante gli eventi di memoria.

## 6. Domande per il proprietario

1. Vuole che il prezzo delle case segua le quotazioni per zona (dopo la verifica dei valori ufficiali) al posto del «150 volte l'affitto» attuale, rischiando di cambiare l'equilibrio dell'economia?
2. Il limite di **una casa per giocatore** può cadere ([CI-50])? Con quali costi e imposte sulla seconda casa?
3. I **beni confiscati abitativi** ([CI-44]) sono una novità rispetto alla regola attuale che li esclude: li vuole?
4. Quale provvigione dichiarata «di fantasia» per l'agente: una percentuale unica o variabile?
5. L'agente immobiliare è un mestiere giocabile con il suo percorso di esame ([CI-34]), o resta un NPC?
6. Quanto devono essere pesanti le attese (registrazione, notaio, mutuo): realistiche o ridotte a un giorno?
7. Il giocatore può essere **amministratore di condominio** e **portiere**, o solo condomino?
8. Per le agenzie: accetta nomi inventati soltanto, con il controllo sul Registro delle Imprese, o preferisce nomi del tutto fuori da qualsiasi lessico locale?
9. I raggiri sono attivi di default o c'è un interruttore, per la modalità scuola?
10. Gli affitti brevi e il CIN ([CI-33]) devono mostrare anche il disagio degli abitanti del centro storico, e fino a che punto?

## 7. Fase proposta per la roadmap

```markdown
## Fase 21 — Casa, condominio e immobili ⏳ (richiesta del 20 dicembre 2026; da [studi/CASA_E_IMMOBILI.md](studi/CASA_E_IMMOBILI.md) [CI])

**Comprare casa**
⏳ Bacheca degli annunci con prezzi per zona (quotazioni OMI verificate), scheda e fascicolo dell'immobile [CI-1, CI-2]; la visita con l'agente e la trattativa [CI-3, CI-4].
⏳ Preliminare con caparra e trascrizione, rogito dal notaio con le imposte della prima casa, agevolazioni e decadenza [CI-5, CI-6, CI-7].
⏳ Mutuo con la perizia della banca [CI-8]; i controlli prima di firmare (visura, ipoteche, urbanistica, APE) e gli abusi con la sanatoria [CI-9, CI-10].

**Abitare**
⏳ Trasloco, arredo e utenze [CI-11, CI-12, CI-13]; l'acqua a turni di Trapani [CI-14]; rifiuti e TARI [CI-15].
⏳ Guasti e manutenzione, ristrutturazioni con CILA e SCIA, detrazioni edilizie [CI-16, CI-17, CI-18].

**Condominio e vicinato**
⏳ Il palazzo come condominio con i millesimi, l'amministratore, l'assemblea, le liti e la mediazione, il portiere [CI-19-CI-23].
⏳ Saluti, favori, rumori e feste, liti tra vicini, pettegolezzo e reputazione del palazzo [CI-24-CI-27].

**Affittare**
⏳ I tipi di contratto, la registrazione e il deposito, il giocatore proprietario, la morosità e lo sfratto con la procedura, gli studenti [CI-28-CI-32].
⏳ Affitti brevi, CIN e centro storico turistico [CI-33].

**Fare l'agente e le agenzie**
⏳ Il percorso per diventare agente, incarico, stima e provvigione, visite e reputazione [CI-34-CI-36]; il catalogo delle agenzie del territorio con nomi inventati [CI-37].

**Raggiri da riconoscere**
⏳ Annunci fantasma, falso proprietario, doppia vendita, abusi, ipoteche e stanze affittate a più persone, con i controlli per smascherarli e la segnalazione [CI-38-CI-42].

**Case pubbliche e borghi**
⏳ Case popolari e IACP, beni confiscati abitativi (se il proprietario lo vuole), case a un euro nel Belice, eredità, vendita della propria casa [CI-43-CI-47].

**Mercato e convivenza**
⏳ Il mercato che si muove con la città, la convivenza tra giocatori, il portafoglio di più case [CI-48-CI-50].
```

## 8. Fonti (solo come fonti, nessun testo copiato)

1. https://tg24.sky.it/economia/2025/01/03/cin-affitti-brevi-sanzioni
2. https://www.altroconsumo.it/casa-energia/casa-condominio/speciali/codice-cin
3. https://www.agenziaentrate.gov.it/portale/documents/20143/3949367/Guida_acquisto__Casa_imposte_e_agevolazioni.pdf/2acccb92-af1e-e9ed-1cb8-754a3b8c5a1e
4. https://poliziadistato.it/articolo/pdf/15594e351088ded788110273 (e le guide della Polizia di Stato sugli affitti per vacanze)
5. https://www.fe.camcom.it/print/pdf/node/785 (Camere di Commercio, agenti d'affari in mediazione)
6. https://documenti.camera.it/leg19/documentiAcquisiti/COM10/Audizioni/leg19.com10.Audizioni.Memoria.PUBBLICO.ideGes.104954.06-11-2026-09-30-40.908.pdf
7. https://www.mercato-immobiliare.info/sicilia/trapani/trapani.html (aggregatore: da confrontare con la banca dati OMI dell'Agenzia delle Entrate)
8. https://agenziaentrate.gov.it/portale/documents/20143/3015794/GUIDA%2BAFFITTI%2B17%2BOTTOBRE%2BINTERNET%2B%281%29.pdf
9. https://tg24.sky.it/economia/2026/06/01/affitti-grandi-citta-dati
10. https://www.brocardi.it/codice-civile/libro-terzo/titolo-vii/capo-ii/art1136.html
11. https://www.idealista.it/news/node/218588
12. https://comune.trapani.it/wp-content/uploads/2026/08/SU_DET_ORDS_T_54_2026.pdf
13. https://www.lasicilia.it/news/cronaca/3040598/crisi-idrica-finita-per-i-trapanesi-e-una-provocazione-turni-lunghi-tariffe-alte-e-acqua-sporca.html
14. https://www.regione.sicilia.it/la-regione-informa/trapani-consegnati-22-alloggi-iacp-falcone-risanamento-urbano-inclusione-sociale
15. https://www.blogsicilia.it/trapani/marsala-case-popolari-bando-assegnazione-comune-sicet-cisl-iacp/824249/
16. https://www.greenme.it/ambiente/smart-city/case-un-euro-salemi/
17. https://servizio-nazionale.protezionecivile.gov.it/en/pagina-base/belice-earthquake/
18. https://www.lavoripubblici.it/news/come-sanare-abusi-edilizi-2024-2025-34164
19. https://www.mit.gov.it/nfsmitgov/files/media/basic/2025-01/Mutamento%20della%20destinazione%20d%E2%80%99uso.pdf (e i commenti sul decreto «Salva casa»: https://www.ingenio-web.it/articoli/decreto-salva-casa-i-dettagli-del-robusto-restyling-al-testo-unico-edilizia/)
20. https://www.ingenio-web.it/articoli/cosa-controllare-prima-di-comprare-casa-in-sicurezza/ (e https://brocardi.it/notizie-giuridiche/acquisto-nuova-casa-ecco-tutti-controlli-fare-prima-comprarla-scopri/3668.html)
21. https://www.soldionline.it/?p=150708 (guida di notai e consumatori; e https://ntplusdiritto.ilsole24ore.com/art/compravendite-doppia-tutela-acquisti-cantiere-i-notai-meneghini-ADb3qp7)
22. https://ance.it/2026/02/guida-ristrutturazioni-edilizie-le-agevolazioni-fiscali-edizione-2026/
23. https://www.cosedicasa.com/normativa-legge/condominio/rumori-molesti-in-condominio-orari-regole-e-come-difendersi-35494
24. https://www.studiocataldi.it/articoli/12777-riforma-del-condominio-le-principali-novita-e-il-testo-della-riforma.asp
25. https://comune.trapani.it/wp-content/uploads/2025/07/AVVISO-TARI-26-bis.pdf
26. https://comune.trapani.it/wp-content/uploads/2026/01/Tabella-Costo-di-Costruzione-Anno-2026.pdf (costo di costruzione del Comune, per le tariffe dei lavori)
27. https://livesicilia.it/?p=1899397 (imposta di soggiorno a Trapani, tema aperto con le associazioni degli albergatori)
