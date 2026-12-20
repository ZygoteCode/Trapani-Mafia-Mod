# Politica locale ed elezioni: il sindaco che i giocatori possono diventare

Studio del 20 dicembre 2026 per la mod «Trapani Mafia». Argomento: governo dei Comuni siciliani, Libero Consorzio, campagne elettorali, voto, amministrazione, anticorruzione, partecipazione dei cittadini. Le dinamiche sono numerate [PE-n]; i fatti veri hanno il numero della fonte tra parentesi quadre, le fonti stanno in fondo. Dove non ho potuto verificare scrivo «da verificare».

Nota di metodo: le pagine del quotidiano La Sicilia erano a pagamento e non leggibili; alcune fonti sono articoli di cronaca e non testi di legge, e il testo vigente della legge elettorale siciliana non l'ho potuto leggere. Le regole elettorali siciliane cambiano spesso: **ogni numero di questo studio che finisce nel gioco va tenuto in un file di configurazione** (non nel codice), così si aggiorna senza toccare le classi.

---

## 1. Scopo e confini

**Scopo.** Far vivere la politica locale come la vive un cittadino: i manifesti, le liste, il comizio in piazza, il seggio nella scuola, lo spoglio, la prima seduta del consiglio, il bilancio, l'albo online, il comitato di quartiere. Un giocatore può candidarsi al consiglio o a sindaco e governare; ogni Comune della provincia ha il suo sindaco inventato, il suo consiglio, la sua giunta.

**Confini, in coerenza con [CONTROLLO_CONTENUTI.md](../CONTROLLO_CONTENUTI.md).**
- Istituzioni con il loro nome vero (Comune, Consiglio comunale, Prefettura, Regione, Libero Consorzio, Corte dei conti, ANAC); **persone sempre inventate**: nessun sindaco, assessore, consigliere, deputato o dirigente vero, né per nome né riconoscibile.
- **Partiti e liste inventati e satirici**, mai i veri; nessun simbolo, slogan, colore o sigla che richiami un partito vero. La satira colpisce tutti i colori in egual misura: nessuna parte politica è «quella dei cattivi».
- Nessuna marca; nessuna attività vera in contesti di corruzione o di crimine.
- Nessun nome di Comune accostato a un gruppo criminale; la corruzione mostrata è un meccanismo (appalto, voto di scambio) con nomi e ditte inventati.
- Niente istruzioni utili nella realtà per frodare un'elezione: il voto di scambio e i brogli esistono nel gioco come **reati con conseguenze**, mai come trucchi da imparare.
- Rispetto della religione e delle vittime: nessuna campagna elettorale nelle processioni, nei funerali e negli eventi di Memoria.
- I tempi sono compressi e dichiarati al giocatore (un mandato vero è di cinque anni).

## 2. Cosa c'è già nella mod

Dalla [ROADMAP.md](../ROADMAP.md) e da [CIVIC.md](../CIVIC.md):
- **App Comune** sul telefono con i bandi per i beni confiscati, il **bilancio trasparente** del mese (tributi, trasferimenti regionali, uscite per autobus, beni confiscati, feste), i negozi liberi.
- **Il prezzo dell'appalto**, gli ispettori della Prefettura, la **commissione d'accesso e lo scioglimento del Comune** per infiltrazione (commissione straordinaria per due cicli), l'interdittiva antimafia, la white list.
- Il **consiglio comunale che intitola un luogo** a una persona immaginaria; targhe civiche.
- Inchiesta giornalistica in tre puntate sull'appalto; il segnalante che si rivolge all'ANAC.
- Fase 13: Stato, DDA, processi; fase 12: provincia di Trapani; fase 16: reputazione cittadina, attività con dipendenti NPC.
- **Non c'è ancora**: nessun sindaco, nessun consiglio con persone, nessuna campagna elettorale, nessun voto, nessuna giunta, nessun albo, nessuna petizione.

## 3. La realtà

**I Comuni in Sicilia.**
1. La Sicilia è Regione a statuto speciale: le regole elettorali dei Comuni sono fissate da leggi regionali (la base è la l.r. 35/1997, poi più volte modificata) che possono differire da quelle del resto d'Italia [1][10]. Il testo vigente: da verificare sulla Gazzetta Ufficiale della Regione Siciliana.
2. Il sindaco è eletto direttamente dai cittadini; il consiglio è eletto nello stesso turno con liste collegate al candidato sindaco; il sindaco nomina la giunta (a Trapani il massimo è nove assessori [17]).
3. Nei Comuni sopra 15.000 abitanti, secondo una fonte regionale, è eletto sindaco al primo turno chi ottiene almeno il **40%** dei voti validi; senza questa soglia si va al **ballottaggio** [10]. Una guida alle comunali del 2026 riporta invece la maggioranza assoluta (metà più uno) sopra i 15.000 [9]; ballottaggi si sono tenuti il 7-8 giugno 2026 in tre Comuni [9][11]. Le due fonti non coincidono: **da verificare** la soglia vigente; nel gioco è un parametro.
4. Sotto i 15.000 abitanti, nella guida citata, vince chi ha più voti validi [10]. Un articolo parla di una riforma che «abolisce il ballottaggio» e alza da 10 a 15 mila la soglia del sistema proporzionale: data e stato incerti, da verificare. La fonte [1] è del 2016 e non descrive il presente.
5. Sulla scheda si traccia una croce sul candidato sindaco, sulla lista o su entrambi: votare solo la lista vale anche per il sindaco collegato, votare solo il sindaco non si estende alla lista; il **voto disgiunto** è ammesso solo sopra 15.000 abitanti [9].
6. **Preferenze**: una sola sotto 5.000 abitanti, fino a due sopra; con due preferenze devono essere di genere diverso, altrimenti la seconda è annullata [9].
7. Si vota la domenica (7-23) e il lunedì (7-15) nel turno del 2026; ballottaggio due settimane dopo [9].
8. **Premio di maggioranza** al sindaco vincente: le fonti parlano di una quota dei seggi (60% o 70%, discordi); circolari regionali del 2023 trattano il calcolo e il seggio al «candidato sindaco miglior perdente» [14]. Percentuale esatta: da verificare.
9. **Quote di genere**: un progetto di legge prevede almeno il 40% di donne nelle giunte dei Comuni sopra i 3.000 abitanti; l'esito dopo le votazioni di febbraio-marzo 2026 è da verificare [16].
10. **Limite dei mandati**: due mandati consecutivi nei Comuni sopra i 5.000 abitanti; sotto i 5.000 il terzo è già permesso a livello nazionale [6]. Per i Comuni tra 5.000 e 15.000 l'Assemblea regionale ha respinto più volte, in voto segreto, il terzo mandato [6][7][8]; una sentenza costituzionale di febbraio 2026 sul tema è riportata da una cronaca, numero e contenuto da verificare [8].
11. Dopo il voto la prima seduta del consiglio ha adempimenti fissati da circolari regionali (convalida degli eletti, giuramento del sindaco, elezione del presidente del consiglio) [15].
12. A Trapani la cronaca ricorda assenze ripetute dei consiglieri, gruppi misti e mancanza del numero legale che bloccano le sedute [18]; nel gioco questa **fatica reale del consiglio** è una buona fonte di gioco (il quorum), senza nomi.

**Il Libero Consorzio Comunale di Trapani (l'ex Provincia).**
13. In Sicilia le Province sono state sostituite dai Liberi Consorzi Comunali (e dalle Città metropolitane di Palermo, Catania, Messina) [2][5].
14. La Corte costituzionale (sentenza 168/2018) ha dichiarato illegittima la legge regionale del 2017 che aveva ripristinato l'elezione diretta di presidenti e consigli [5].
15. Le elezioni **di secondo livello** per presidente e consiglio del Libero Consorzio di Trapani si sono tenute il **27 aprile 2025**, dalle 8 alle 22; votano gli organi elettivi comunali in carica (composizione e voto ponderato da verificare) [2][4]. Prima c'era un commissario [3]. È stato eletto presidente il sindaco di un Comune della provincia, candidato civico; il consiglio ha dodici consiglieri e si è insediato il 12 maggio 2025 [3] (nomi non riportati qui).
16. Una bozza di riforma, riportata dalla stampa nel 2026, punta all'elezione diretta nel 2027 con ballottaggio; non risulta approvata, da verificare [12][13].

**Anticorruzione e antimafia.**
17. Lo scioglimento dei consigli comunali per infiltrazione o condizionamento mafioso è previsto dall'art. 143 del Testo unico degli enti locali (d.lgs. 267/2000): accesso agli atti disposto dal Prefetto, relazione, decreto del Presidente della Repubblica su proposta del Ministro dell'interno, commissione straordinaria, gestione di 12-18 mesi prorogabile; incandidabilità degli amministratori responsabili [20, da verificare].
18. L'ineleggibilità e l'incandidabilità (condanne definitive) sono regolate dal d.lgs. 235/2012 e dal TUEL [21, da verificare].
19. **Trasparenza**: albo pretorio online (la pubblicazione online ha valore legale dal 2009), amministrazione trasparente, accesso civico; gli appalti passano per il Codice dei contratti e per l'ANAC [22, da verificare].
20. La **propaganda** ha regole: spazi di affissione assegnati dal Comune ai candidati, comizi con preavviso alla Questura, **silenzio elettorale** nel giorno prima e nel giorno del voto [23, da verificare].
21. Il giorno del voto: seggi nelle scuole, un presidente, scrutatori, segretario, rappresentanti di lista; spoglio subito dopo la chiusura; ricorso al giudice possibile [23, da verificare].
22. Il Comune ha un **bilancio** da approvare dal consiglio; nel dibattito siciliano la mancata approvazione è un tema di decadenza con commissari regionali (termini da verificare).

**Altro.**
23. Referendum abrogativi nazionali: quorum del 50% più uno degli aventi diritto; l'8-9 giugno 2025 si votarono cinque referendum e il quorum non fu raggiunto [24, da verificare].
24. Le elezioni regionali siciliane e le politiche sono eventi esterni; nel gioco sono sfondo, non partita da giocare.
25. I Comuni possono avere **consulte giovanili** per legge regionale (l.r. 18/2019, art. 7) [19].
26. Circa trenta sindaci di piccoli Comuni siciliani sono interessati al tema del terzo mandato per le elezioni del 2027 [8].

## 4. Le dinamiche proposte

Ordine: dalle più realizzabili e di maggior valore alle più ambiziose. Schema di ogni voce: **Vede/fa** (il giocatore); **La città** (chi, quando, dove, numeri); **Regole e dati**; **Test**; **Grafica e suoni**; **Si appoggia su**. L'anno elettorale è un ciclo di **30 giorni di gioco** (campagna 14, silenzio 2, voto 1, insediamento 3; il resto del mandato in blocchi compressi).

Convenzioni sui test: classi di piano pure (`...Plan`, `...Regole`) con JUnit; anteprime senza il gioco con gli script Python già usati per le vie. Grafica: modelli in Blockbench, texture disegnate con Python, suoni sintetizzati con Python (onde e rumore; nessun file scaricato).

### A. Fondamenta: le regole e le persone

**[PE-1] Il registro politico di ogni Comune.**
*Vede/fa:* nell'app Comune la scheda «Il mio Comune»: abitanti, numero di consiglieri e assessori, sindaco, maggioranza e opposizione, anno elettorale. *La città:* i 24 Comuni della provincia hanno ciascuno un sindaco inventato (nome, età, mestiere), una giunta (fino a 9 assessori a Trapani, meno altrove) e un consiglio con consiglieri scelti dal censimento. *Regole e dati:* `comuni_politica.json` (abitanti → seggi di consiglio, assessori massimi, soglia di primo turno, ballottaggio sì/no, preferenze 1 o 2, disgiunto sì/no) con i valori della sez. 3, fatti 3-8; i numeri veri di consiglieri per fascia: da verificare. *Test:* `RegistroPoliticoTest`: ogni Comune ha sindaco e giunta nel massimo, nessun consigliere in due Comuni, nessun nome della lista bloccata. *Grafica/suoni:* scheda con stemma civico inventato disegnato in Python; nessun suono. *Si appoggia su:* civic, residents, personaggi, phone.

**[PE-2] Partiti e liste satirici inventati.**
*Vede/fa:* su manifesti e scheda compaiono liste con simboli e nomi di fantasia («Lista Civica Il Pesce Fuor d'Acqua», «Sale e Futuro», «Movimento per il Parcheggio», «Insieme per le Buche»): programmi concreti più che ideologie. *La città:* 3-6 liste per Comune; ognuna ha colore e simbolo (cerchio con un animale, un attrezzo, un prodotto generico) senza richiami ai simboli veri. *Regole e dati:* `liste.json`: nome, simbolo, tema (ambiente, commercio, turismo, giovani, anziani, trasporti, sicurezza), peso nel quartiere. *Test:* nessuna lista contiene parole del filtro di `ContenutiTest`; simbolo valido (dimensione, tavolozza). *Grafica/suoni:* simboli 32x32 in Python, cornice da scheda. *Si appoggia su:* contenuti, factions (campo criminale separato da quello politico), dialogue.

**[PE-3] I temi del quartiere: i problemi che portano voti.**
*Vede/fa:* dal telefono e dalle chiacchiere il giocatore capisce che cosa interessa a quel quartiere: parcheggi, rifiuti, buche, acqua a ore (problema vero in Sicilia; dati per Trapani da verificare), autobus, porto, saline. *La città:* ogni quartiere ha 3 priorità con peso 0-5 ricavate dal censimento (anziani → sanità e panchine; giovani → locali e sport) e dallo stato del mondo (rifiuti in strada, buche). *Regole e dati:* `TemiQuartiere.calcola(censimento, stato)`. *Test:* censimenti fissi danno priorità fisse; una buca riparata abbassa il tema. *Grafica/suoni:* icone 16x16; nessun suono. *Si appoggia su:* residents, world, economy.

**[PE-4] Come decide il cittadino: il profilo di voto.**
*Vede/fa:* niente barre magiche: parlando con le persone il giocatore sente perché voteranno (battute). *La città:* ogni adulto ha tema preferito, simpatia per il candidato (reputazione cittadina e cose fatte nel quartiere), promesse mantenute o tradite, appartenenza a una lista, astensione. *Regole e dati:* punteggio = somma pesata (promesse mantenute x3, reputazione x2, vicinanza al tema x2, simpatia personale x1, lista di appartenenza x1, rumore riproducibile dal seme del mondo); astensione base 30-45% (scala di gioco), più alta se il quartiere è deluso. *Test:* `ComportamentoElettoreTest`: stesso seme, stesso voto; una promessa tradita sposta i voti; nessuno vota due volte. *Grafica/suoni:* nessuna; la voce è nei dialoghi. *Si appoggia su:* residents, dialogue, factions (reputazione), personaggi.

**[PE-5] Il calendario elettorale.**
*Vede/fa:* l'app mostra deposito delle liste, campagna, silenzio, voto, ballottaggio, insediamento. *La città:* ogni Comune ha il suo ciclo sfasato; il capoluogo a un ciclo e le città di provincia a un altro. *Regole e dati:* `CalendarioElettorale` con fasi e durate in config; il voto è sempre di domenica di gioco, mai nel giorno di una processione dei Misteri o di un evento di Memoria. *Test:* nessun voto in un giorno protetto; fasi in ordine. *Grafica/suoni:* due rintocchi di campanile all'apertura dei seggi (sintetizzati). *Si appoggia su:* events, Memoria, phone.

### B. Candidarsi

**[PE-6] Requisiti per candidarsi.**
*Vede/fa:* dal Comune, «Candidature»: la scheda dice cosa serve (età, iscrizione alle liste elettorali, cittadinanza, nessuna condanna ostativa). *La città:* l'impiegato dell'ufficio elettorale verifica e, se manca qualcosa, dice come rimediare. *Regole e dati:* età minima e residenza in config (valori da verificare); **nessun condannato** per i reati gravi del gioco (estorsione, corruzione, appalto truccato) né chi ha l'interdittiva antimafia: coerente con white list e processi della fase 13. *Test:* `RequisitiCandidaturaTest` con condanne simulate. *Grafica/suoni:* sportello e modulo disegnati; fruscio di carta. *Si appoggia su:* justice, civic, residents.

**[PE-7] Le firme e le liste.**
*Vede/fa:* per presentare una lista servono firme raccolte al banchetto o casa per casa, con autenticazione; il giocatore entra in una lista esistente o ne forma una. *La città:* sopra i 15.000 abitanti servono decine di firme, sotto molte meno (numeri da verificare); i cittadini firmano solo se conoscono il giocatore. *Regole e dati:* `RaccoltaFirme`: una firma per residente, tetto giornaliero; firma se la simpatia supera la soglia; chi ha firmato per un'altra lista non firma. *Test:* il totale non supera i residenti disponibili; nessuna doppia firma. *Grafica/suoni:* banchetto con tavolo e fogli (Blockbench), penna che scrive (rumore sintetizzato). *Si appoggia su:* residents, dialogue, arredi.

**[PE-8] Il programma in tre promesse.**
*Vede/fa:* il candidato sceglie fino a tre promesse realizzabili (ripulire una piazza, più corse di autobus, un parcheggio, panchine, orari del mercato). *La città:* le promesse sono scritte sul volantino e ripetute nei comizi; la gente se le ricorda. *Regole e dati:* `Promessa{tema, quartiere, costo, scadenza}`, tutte con un costo nel bilancio trasparente; promettere troppo costa credibilità. *Test:* promesse oltre la capienza segnalate; salvataggio e ricarica. *Grafica/suoni:* volantino a tema (testo con il font del gioco). *Si appoggia su:* economy, civic.

**[PE-9] Candidato al consiglio e preferenze.**
*Vede/fa:* si può correre per il consiglio senza fare il sindaco; le preferenze (1 o 2, di genere diverso sopra i 5.000 abitanti [9]) decidono chi entra. *La città:* gli elettori di quartiere seguono i candidati radicati. *Regole e dati:* ripartizione dei seggi per lista (metodo da verificare) e ordine per preferenze; premio al sindaco vincente [fatto 8]. *Test:* `RipartizioneSeggiTest` con casi noti (somma dei seggi = dimensione del consiglio, premio rispettato, parità risolta). *Grafica/suoni:* scheda con spazi per le preferenze. *Si appoggia su:* factions, residents.

**[PE-10] Diventare sindaco: il percorso.**
*Vede/fa:* una guida in quattro tappe (farsi conoscere, lista, programma, campagna). *La città:* i candidati sindaco inventati delle altre liste sono già in corsa; l'uscente si ricandida se il limite dei mandati lo permette [fatto 10]. *Regole e dati:* limite mandati in config. *Test:* chi è al secondo mandato non risulta candidabile se la regola vale; con regola cambiata sì. *Grafica/suoni:* nessuna. *Si appoggia su:* missions, civic.

### C. La campagna

**[PE-11] I manifesti negli spazi ufficiali.**
*Vede/fa:* sui tabelloni elettorali (spazi assegnati a ogni lista) il giocatore incolla i manifesti; fuori è affissione abusiva con multa. *La città:* tabelloni in ogni quartiere (piazze, scuole, mercato); gli attacchini inventati attaccano anche i manifesti delle altre liste; di notte qualcuno li strappa (episodio di gioco, mai violento). *Regole e dati:* `SpaziAffissione` assegna a ogni lista lo stesso spazio (parità); manifesti con scadenza, da togliere dopo il voto. *Test:* assegnazione eguale; multa fuori spazio; scadenza. *Grafica/suoni:* tabelloni in legno (Blockbench), manifesti con simbolo e slogan (Python); colla e carta sintetizzati. *Si appoggia su:* arredi, world, civic.

**[PE-12] Il comizio in piazza.**
*Vede/fa:* il giocatore prenota una piazza, sale su un palco e parla: sceglie tema e tono (concreto, polemico, ironico). *La città:* la gente si ferma la sera (18-21), qualcuno fischia, i commercianti di piazza lamentano il rumore; avviso alla Questura (flusso semplice). *Regole e dati:* `Comizio{piazza, ora, tema}`; presenza = f(quartiere, tema, orario, pioggia); effetto sui presenti, minore sugli altri per il passaparola con un tetto. *Test:* più presenti con il tema giusto; nessun comizio nei giorni protetti. *Grafica/suoni:* palco con microfono e casse (Blockbench), brusio, applausi e fischi sintetizzati. *Si appoggia su:* events, residents, dialogue, vehicles (auto con l'altoparlante).

**[PE-13] Porta a porta e favori veri.**
*Vede/fa:* bussare alle porte, ascoltare, fare una promessa o una cosa vera (portare la spesa a un anziano, segnalare un lampione). *La città:* gli anziani aprono la mattina, chi lavora la sera; un residente scontento lo dice senza giri. *Regole e dati:* `PortaAPorta` limita a 10 visite al giorno di gioco; ogni favore diventa una promessa mantenuta (peso più alto di una parola). *Test:* limiti giornalieri. *Grafica/suoni:* campanello, porta che si apre. *Si appoggia su:* dialogue, residents, missions.

**[PE-14] La cena di quartiere e la sagra elettorale.**
*Vede/fa:* una tavolata di quartiere come momento di campagna, con tetto di spesa. *La città:* il quartiere partecipa; l'opposizione chiede se i soldi sono leciti. *Regole e dati:* `SpeseElettorali` con tetto per lista; sforarlo è irregolarità (multa). *Test:* tetto, rendiconto. *Grafica/suoni:* tavolate, striscioni; musica popolare sintetizzata. *Si appoggia su:* food, events, economy.

**[PE-15] Radio, Gazzetta e telefono.**
*Vede/fa:* interviste e confronti nell'edizione serale di Radio Tramontana e sulla Gazzetta della Falce (già nel gioco). *La città:* spazio uguale per tutte le liste; la satira prende in giro tutti. *Regole e dati:* `Confronto` con domande dal tema del quartiere; risposte coerenti con le promesse o smentite dai fatti. *Test:* tempi uguali, nessuna lista esclusa; contraddizione rilevata. *Grafica/suoni:* studio radio, jingle sintetizzato. *Si appoggia su:* phone, personaggi, dialogue.

**[PE-16] Il silenzio elettorale.**
*Vede/fa:* nei due giorni prima del voto niente manifesti nuovi, comizi o promesse; i vigili richiamano chi parla di voto in pubblico. *La città:* piazza vuota, bar che parlano d'altro, la radio mette musica. *Regole e dati:* `Silenzio` blocca comizi, affissioni e promesse; infrazione = multa e perdita di credibilità. *Test:* nessuna azione di campagna passa nel silenzio. *Grafica/suoni:* tabelloni coperti da veline bianche; silenzio con brusio di fondo. *Si appoggia su:* world, civic.

### D. Il voto

**[PE-17] Il seggio nella scuola.**
*Vede/fa:* la domenica di voto il giocatore va al seggio: sezione, tessera, documento, scheda, cabina, urna. *La città:* aule di scuole trasformate in seggi (domenica 7-23, lunedì 7-15 nel modello 2026 [9]); code diverse a seconda dell'ora; un presidente, scrutatori, segretario, rappresentanti di lista. *Regole e dati:* `Seggio{sezione, aule, presidente, scrutatori}`; ~800-1.000 elettori per sezione in scala; l'affluenza oraria è una curva (bassa all'apertura, picco 10-13). *Test:* nessun elettore in due sezioni; somma dei voti = votanti; orari rispettati. *Grafica/suoni:* cabine con tende, urne di legno (Blockbench); passi in un'aula vuota, scatto dell'urna. *Si appoggia su:* arredi, world, residents.

**[PE-18] Scrutatore e rappresentante di lista.**
*Vede/fa:* il giocatore può farsi scegliere come scrutatore (compenso simbolico) o rappresentante di lista che osserva e può segnalare irregolarità vere. *La città:* il presidente chiama i volontari all'apertura. *Regole e dati:* `UfficioElettorale`; compenso piccolo fisso. *Test:* la sezione non apre senza il numero minimo di componenti. *Grafica/suoni:* tavolo di sezione, registri. *Si appoggia su:* missions, economy.

**[PE-19] Lo spoglio.**
*Vede/fa:* a seggi chiusi, schede estratte una a una, nomi letti ad alta voce, liste che crescono su un cartellone. *La città:* gente in piazza davanti al Comune, bar con la radio accesa, nottata. *Regole e dati:* `Spoglio` rende i voti sezione dopo sezione dai dati del mondo; schede bianche e nulle a parte. *Test:* totale = votanti. *Grafica/suoni:* cartellone con numeri che cambiano; voce monotona sintetizzata (nomi inventati). *Si appoggia su:* events, phone, personaggi.

**[PE-20] Il ballottaggio e la settimana in mezzo.**
*Vede/fa:* se nessuno supera la soglia, due settimane di apparentamenti e alleanze. *La città:* le liste escluse scelgono da che parte stare. *Regole e dati:* ballottaggio sì/no in config; apparentamento = trasferimento parziale di voti. *Test:* i voti trasferiti non eccedono; non si va al ballottaggio con un solo candidato. *Grafica/suoni:* strette di mano al bar. *Si appoggia su:* factions, dialogue.

**[PE-21] Reati elettorali: il voto di scambio.**
*Vede/fa:* qualcuno propone al giocatore un «favore per un voto»: se accetta è reato con conseguenze (denuncia, indagine, incandidabilità). *La città:* i giornalisti lo scoprono con le puntate d'inchiesta già nel gioco. *Regole e dati:* `VotoDiScambio` introduce il rischio senza spiegare come eludere i controlli; le conseguenze sono i processi della fase 13. *Test:* un episodio scoperto produce l'indagine; ripetuto scatta l'incandidabilità. *Grafica/suoni:* nessuna scena esplicita. *Si appoggia su:* justice, investigation, factions.

### E. Governare

**[PE-22] Insediamento e prima seduta.**
*Vede/fa:* il sindaco giura, il consiglio convalida gli eletti ed elegge il presidente del consiglio [15]. *La città:* sala consiliare piena, famiglie in tribuna; fascia tricolore (oggetto generico «Sindaco»). *Regole e dati:* `PrimaSeduta` in tre passi. *Test:* nessun passo salta l'ordine. *Grafica/suoni:* sala consiliare (Blockbench), campanella sintetizzata. *Si appoggia su:* civic, arredi.

**[PE-23] La giunta: scegliere gli assessori.**
*Vede/fa:* il sindaco nomina fino al massimo di assessori e assegna le deleghe (lavori pubblici, ambiente, cultura, sociale, commercio, sport). *La città:* le liste alleate chiedono posti; l'escluso si lamenta; la rappresentanza di genere è un criterio [fatto 9, da verificare]. *Regole e dati:* `GiuntaPlan`; ogni assessore ha competenza e fedeltà; uno competente rende più efficiente un tema. *Test:* massimo rispettato; quote di genere se la regola è in vigore. *Grafica/suoni:* biglietti di nomina. *Si appoggia su:* personaggi, residents.

**[PE-24] Il bilancio: previsione, rendiconto, variazioni.**
*Vede/fa:* giunta e sindaco propongono il bilancio, il consiglio lo vota (estende il «bilancio trasparente» già nell'app). *La città:* entrate (tributi, trasferimenti regionali) e uscite (autobus, beni confiscati, feste, nuove opere); l'opposizione critica i tagli. *Regole e dati:* `BilancioPlan` con voci, saldo e avanzo/disavanzo; bilancio non approvato → commissario (termini da verificare, fatto 22). *Test:* saldo coerente; non approvato entro i giorni → commissario. *Grafica/suoni:* grafico a barre nell'app. *Si appoggia su:* economy, civic.

**[PE-25] Le sedute e il numero legale.**
*Vede/fa:* ordine del giorno, discussione, voto per alzata di mano o per appello nominale; senza numero legale si aggiorna. *La città:* gli assenti ripetuti (come nella cronaca [18], senza nomi) rendono la maggioranza instabile. *Regole e dati:* `SedutaConsiglio` con quorum in prima e seconda convocazione (valori da verificare); sfiducia al sindaco con maggioranza qualificata (le soglie citate in [1] sono del 2016: da verificare). *Test:* quorum; esito per appello; sfiducia riuscita o fallita. *Grafica/suoni:* aula, campanella, voce dell'appello (sintetizzata). *Si appoggia su:* dialogue, personaggi.

**[PE-26] Le ordinanze del sindaco.**
*Vede/fa:* il sindaco firma ordinanze (chiusura di una strada, orari degli alcolici, anti-caldo, rifiuti). *La città:* la gente le legge sull'albo, i commercianti protestano o applaudono. *Regole e dati:* catalogo di 12 ordinanze con effetto su traffico, locali, eventi; durata. *Test:* effetti applicati e scaduti. *Grafica/suoni:* cartello affisso. *Si appoggia su:* world, vehicles, food.

**[PE-27] L'albo pretorio online.**
*Vede/fa:* nell'app Comune tutti gli atti pubblicati: delibere, ordinanze, bandi, determine. *La città:* le pubblicazioni durano 15 giorni di gioco; è la fonte delle inchieste dei giornalisti. *Regole e dati:* `AlboOnline` come registro; ogni atto con numero, data, ufficio. *Test:* numerazione progressiva, scadenza. *Grafica/suoni:* app pulita. *Si appoggia su:* phone, civic, investigation.

**[PE-28] Opere pubbliche e gare d'appalto.**
*Vede/fa:* dal bilancio escono opere (marciapiede, scuola, parco): gara, ditte inventate che offrono, il sindaco sceglie in modo trasparente o sotto pressione. *La città:* cantieri veri nel mondo (impalcature, operai, rumore); i tempi si allungano. *Regole e dati:* `Gara{importo, offerte}`; criterio del prezzo più basso o dell'offerta qualitativa; truccare una gara apre alle conseguenze già in CIVIC (prezzo dell'appalto, ispettori, scioglimento). *Test:* l'offerta vincente è coerente con il criterio; collaudo finale. *Grafica/suoni:* cartello di cantiere, betoniera sintetizzata. *Si appoggia su:* economy, civic, world, factions.

**[PE-29] L'opposizione.**
*Vede/fa:* chi perde può restare consigliere d'opposizione: interrogazioni, mozioni, accesso agli atti. *La città:* il miglior perdente ottiene un seggio [14]. *Regole e dati:* `OpposizionePlan` con poteri; effetto sulla reputazione del sindaco. *Test:* seggio al candidato giusto; mozioni respinte o approvate. *Grafica/suoni:* banco dell'opposizione. *Si appoggia su:* personaggi, civic.

**[PE-30] Fine mandato e rielezione.**
*Vede/fa:* a fine ciclo il bilancio di mandato: promesse mantenute, opere, conti. *La città:* i cittadini ricordano; una promessa tradita pesa più di una mantenuta. *Regole e dati:* `BilancioMandato`; limite dei mandati [fatto 10]. *Test:* conto delle promesse; rielezione impedita se il limite lo impone. *Grafica/suoni:* targa di fine mandato. *Si appoggia su:* civic, missions.

### F. Anticorruzione e antimafia

**[PE-31] Accesso civico.**
*Vede/fa:* ogni cittadino può chiedere un atto, il Comune deve rispondere. *La città:* l'impiegato risponde, il giornalista chiede. *Regole e dati:* `AccessoCivico` con tempi; il rifiuto alimenta le inchieste. *Test:* risposta nei termini. *Grafica/suoni:* modulo. *Si appoggia su:* investigation, personaggi.

**[PE-32] Incandidabilità e ineleggibilità.**
*Vede/fa:* chi ha condanne gravi (processi del gioco) non può candidarsi per un numero di cicli. *La città:* la lista lo scarta. *Regole e dati:* collegato a `RequisitiCandidatura`; durata in cicli. *Test:* condanna → blocco; scadenza. *Grafica/suoni:* lettera dell'ufficio. *Si appoggia su:* justice.

**[PE-33] Prefettura e scioglimento con il giocatore al centro.**
*Vede/fa:* se il sindaco-giocatore cede a pressioni scatta l'accesso agli atti, la commissione, lo scioglimento; perde la carica e deve rispondere; il sindaco virtuoso può essere chi denuncia. *La città:* la commissione straordinaria governa, poi si rivota. *Regole e dati:* riuso della catena già nel gioco. *Test:* la catena produce commissario e nuove elezioni. *Grafica/suoni:* commissione con cartellina. *Si appoggia su:* civic, justice.

**[PE-34] Il segnalante in Comune.**
*Vede/fa:* un impiegato porta le prove all'ANAC o al Prefetto; il sindaco-giocatore può proteggerlo o isolarlo. *La città:* i colleghi parlano. *Regole e dati:* collega il segnalante già nel gioco. *Test:* tutela attivata. *Grafica/suoni:* nessuna. *Si appoggia su:* justice, investigation.

### G. Partecipazione

**[PE-35] Le petizioni.**
*Vede/fa:* il giocatore o un residente lancia una petizione («mettiamo un semaforo»): firme, consegna al sindaco, risposta. *La città:* con abbastanza firme il Comune deve esaminarla. *Regole e dati:* `Petizione{tema, firme, soglia}`; i residenti firmano per interesse. *Test:* soglia; risposta. *Grafica/suoni:* banchetto firme. *Si appoggia su:* residents, civic.

**[PE-36] I comitati di quartiere.**
*Vede/fa:* comitati di via o di quartiere che organizzano feste, puliscono piazze, pretendono interventi. *La città:* il presidente è un residente; si riunisce la sera in una sala. *Regole e dati:* `Comitato` con tema e forza; il sindaco può ascoltarlo o ignorarlo. *Test:* effetti sul tema. *Grafica/suoni:* sala riunioni. *Si appoggia su:* residents, events, usi.

**[PE-37] La consulta giovanile.**
*Vede/fa:* una consulta (prevista per legge regionale [25]) che propone al consiglio. *La città:* ragazzi di 14-22 anni. *Regole e dati:* `Consulta` con 3 proposte a ciclo. *Test:* proposte coerenti con l'età. *Grafica/suoni:* sala. *Si appoggia su:* residents, civic.

**[PE-38] Il bilancio partecipato.**
*Vede/fa:* una parte del bilancio è decisa con un voto di quartiere. *La città:* votazione in piazza. *Regole e dati:* quota in config, 3 progetti. *Test:* somma coerente. *Grafica/suoni:* urna leggera. *Si appoggia su:* economy.

### H. Sopra il Comune

**[PE-39] Il Libero Consorzio di Trapani.**
*Vede/fa:* il sindaco (o il consigliere) vota alle elezioni di secondo livello del Libero Consorzio [2][4]. *La città:* presidente e consiglio di dodici membri [3]; competenze (scuole superiori, strade provinciali: da verificare). *Regole e dati:* `LiberoConsorzio` con voto ponderato (formula da verificare); elezione diretta come parametro [16]. *Test:* totale ponderato coerente; passaggio diretto/secondo livello. *Grafica/suoni:* sede del Consorzio. *Si appoggia su:* viaggi, civic.

**[PE-40] Regionali, politiche e referendum come sfondo.**
*Vede/fa:* ogni tanto la città si ferma per un altro voto: manifesti, seggi, risultati nelle notizie, un quorum che non c'è. *La città:* affluenza diversa [fatto 23]. *Regole e dati:* `VotoEsterno{tipo, quorum}`; il giocatore vota, le liste sono sempre inventate. *Test:* quorum calcolato. *Grafica/suoni:* schede di colore diverso. *Si appoggia su:* events.

**[PE-41] Ordine pubblico delle elezioni.**
*Vede/fa:* il giorno del voto la Prefettura coordina, la polizia vigila fuori dai seggi. *La città:* auto di pattuglia davanti alle scuole. *Regole e dati:* `OrdinePubblicoElezioni`. *Test:* nessuna presenza armata dentro il seggio. *Grafica/suoni:* nessuna violenza. *Si appoggia su:* justice, vehicles.

### I. I Comuni della provincia

**[PE-42] Ogni Comune con le sue regole e il suo carattere.**
*Vede/fa:* nei 24 Comuni un municipio, un sindaco, un consiglio. *La città:* preferenze e disgiunto per fascia (sotto 5.000 una preferenza, sopra due; disgiunto sopra 15.000 [9]); i piccoli Comuni sono più «personali», i grandi più di liste. *Regole e dati:* tabella di PE-1; l'altro studio sui Comuni dà i dati territoriali. *Test:* tutti i 24 Comuni validati. *Grafica/suoni:* stemmi diversi. *Si appoggia su:* viaggi, residents.

**[PE-43] La satira del consiglio.**
*Vede/fa:* sulla Gazzetta e alla radio notizie ironiche («il consiglio dura sei minuti e cinque se ne vanno in preghiera»). *La città:* ironia su tutti, mai su persone reali. *Regole e dati:* banca di 40 battute con controllo. *Test:* filtro nomi. *Grafica/suoni:* nessuna. *Si appoggia su:* dialogue, personaggi.

**[PE-44] Il sindaco inventato come personaggio.**
*Vede/fa:* ogni sindaco ha routine (mattina in municipio, pomeriggio a inaugurazioni, sera alla festa) e si può parlare con lui. *La città:* le sue promesse e i suoi limiti. *Regole e dati:* `SindacoRoutine`. *Test:* orari coerenti. *Grafica/suoni:* modello inventato con fascia (Blockbench). *Si appoggia su:* residents, personaggi, dialogue.

**[PE-45] Il vicesindaco quando il giocatore non c'è.**
*Vede/fa:* in un mondo multigiocatore il Comune non resta senza guida quando il sindaco-giocatore esce. *La città:* un vicesindaco NPC svolge le funzioni. *Regole e dati:* `VicesindacoPlan`. *Test:* passaggio di poteri. *Grafica/suoni:* nessuna. *Si appoggia su:* civic.

## 5. Rischi e tutele

- **Persone vere.** Sindaci e consiglieri veri di Trapani e della provincia sono noti. Tutele: nomi estratti da elenco chiuso, controllo contro i nomi bloccati; nessuna storia che riproduca vicende di persone vere (le cronache citate sono solo fonti sul funzionamento).
- **Partiti veri.** Liste con nomi e simboli di fantasia, test automatici sulle parole.
- **Satira sbilanciata.** Nessuna parte politica appare corrotta per natura: la corruzione nel gioco è un meccanismo, non un colore.
- **Voto di scambio e brogli.** Reati con conseguenze; nessuna descrizione di tecniche reali.
- **Regole che cambiano.** Soglia 40% o 50%, ballottaggio, terzo mandato: tutto in configurazione e marcato «da verificare».
- **Trapani e mafia.** Nessun Comune reale accostato a un'organizzazione criminale; per lo scioglimento si usa un procedimento generico o un Comune inventato.
- **Potere senza costo.** Ogni potere ha un prezzo (bilancio, consiglio, Prefettura, giornali).
- **Età e tono.** Modalità scuola: politica ridotta agli elementi civili (voto, consiglio, petizioni) senza corruzione.
- **Rispetto.** Mai campagna elettorale in processioni, funerali, eventi di Memoria.

## 6. Domande per il proprietario

1. In multigiocatore: un solo sindaco per Comune con più giocatori che si sfidano, o più sindaci paralleli per mondo?
2. Durata in tempo reale del ciclo elettorale (proposta: 30 giorni di gioco, di cui campagna 14).
3. Ballottaggio di default, o soglia ferma al 40%? (Le fonti sulla legge vigente non coincidono.)
4. Liste solo civiche o anche blocchi generici e satirici (centro, sinistra, destra)?
5. Il Libero Consorzio si gioca (voto di secondo livello) o resta sfondo?
6. Il sindaco-giocatore può essere sciolto dalla Prefettura per gioco (perdita del mandato) o solo avvertito?
7. Livello di dettaglio delle regole (numero esatto di firme e consiglieri per fascia) o semplificazione dichiarata?

## 7. Fase proposta per la roadmap

```markdown
## Fase 24 — Politica locale ed elezioni ⏳ (richiesta del 20 dicembre 2026; da [studi/POLITICA_ELEZIONI.md](studi/POLITICA_ELEZIONI.md) [PE])
Il sindaco eletto dai giocatori e dai cittadini, i consigli, le campagne, il voto nelle scuole, la prima seduta, il bilancio, l'albo online, le petizioni e i comitati di quartiere, in tutti i 24 Comuni della provincia, con persone, liste e partiti sempre inventati e satirici. Le regole elettorali siciliane stanno in un file di configurazione, con i valori ancora da verificare segnati; nessuna persona vera; il voto di scambio c'è solo come reato con conseguenze.

**Fondamenta**
⏳ Registro politico di ogni Comune (sindaco, giunta, consiglio, regole per fascia di abitanti), liste e simboli inventati, temi del quartiere, comportamento dell'elettore e calendario elettorale con i giorni protetti [PE-1, 2, 3, 4, 5].

**Candidarsi e fare campagna**
⏳ Requisiti, firme, programma in tre promesse, preferenze e percorso verso la carica di sindaco; manifesti negli spazi ufficiali, comizi, porta a porta, cene di quartiere con tetto di spesa, confronti alla radio e silenzio elettorale [PE-6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16].

**Il voto**
⏳ Seggio nella scuola, scrutatori e rappresentanti di lista, spoglio, ballottaggio e reati elettorali con le loro conseguenze [PE-17, 18, 19, 20, 21].

**Governare**
⏳ Insediamento, giunta, bilancio, sedute con il numero legale, ordinanze, albo online, gare e cantieri, opposizione, bilancio di mandato [PE-22, 23, 24, 25, 26, 27, 28, 29, 30].

**Antimafia e anticorruzione**
⏳ Accesso civico, incandidabilità, Prefettura e scioglimento con il giocatore al centro, il segnalante in Comune [PE-31, 32, 33, 34].

**Partecipazione**
⏳ Petizioni, comitati di quartiere, consulta dei giovani, bilancio partecipato [PE-35, 36, 37, 38].

**Sopra il Comune e nella provincia**
⏳ Libero Consorzio con il voto di secondo livello, elezioni esterne e referendum come sfondo, ordine pubblico dei seggi, i Comuni della provincia con il loro carattere, satira, sindaci NPC con routine e vicesindaco [PE-39, 40, 41, 42, 43, 44, 45].
```

## 8. Fonti (solo come fonti, nessun testo copiato)

1. https://www.blogsicilia.it/palermo/la-riforma-elettorale-pubblicata-in-gazzetta-ufficiale-ecco-come-si-votera-per-le-prossime-elezioni-amministrative/353437/ (articolo del 2016, solo storico)
2. https://www.regione.sicilia.it/index%2Ephp/la-regione-informa/ex-province-sicilia-elezioni-secondo-livello-domenica-27-aprile
3. https://livesicilia.it/elezioni-provincia-trapani-quinci-presidente/
4. https://www.regione.sicilia.it/system/files/2025-02/D.A.%20n.%20102%20del%2024.02.2025%20LCC%20TP_1.pdf (solo risultato di ricerca)
5. https://giurcost.org/decisioni/2018/0168s-18.html
6. https://www.ars.sicilia.it/sites/default/files/downloads/2026-03/Documento%206%20-%20dossier%20DDL%201089%20terzo%20mandato.pdf (solo risultato di ricerca)
7. https://qds.it/sicilia-sfuma-terzo-mandato-comuni-15mila-abitanti-elezioni-giugno/
8. https://livesicilia.it/?p=1933941 e https://livesicilia.it/terzo-mandato-sindaci-norma-ars-incostituzionale/ (solo risultati di ricerca)
9. https://www.magaze.it/wps/2026/05/23/elezioni-amministrative-2026-in-sicilia-si-vota-in-70-comuni-orari-date-e-la-guida-al-voto/
10. https://www.regione.sicilia.it/la-regione-informa/elezioni-sicilia-domenica-lunedi-61-comuni-alle-urne (solo risultato di ricerca)
11. https://qds.it/elezioni-amministrative-2026-sicilia-comuni-ballottaggio-bronte-agrigento-ispica/
12. https://www.messinatoday.it/politica/ex-province-sicilia-elezione-diretta-voto-2027-mpa-grande-sicilia.html (solo anteprima; pagina non leggibile)
13. https://www.reportsicilia.it/province-verso-il-ritorno-del-voto-diretto-cosa-prevede-la-bozza-di-riforma/ (solo anteprima)
14. https://www.regione.sicilia.it/system/files/2023-10/Prot%2011141%20Circolare%20n.%205%20del%2018.05.2023%20-%20Attribuzione%20seggio%20da%20consigliere%20com.le%20al%20candidato%20sindaco%20miglior%20perdente.pdf (solo titolo)
15. https://www.regione.sicilia.it/system/files/2023-10/Prot%2011155%20Circolare%20n.%206%20del%2018.05.2023%20-%20Adempimenti%20di%20prima%20adunanza.pdf (solo titolo)
16. https://www.lasicilia.it/news/politica/3017523/quote-rosa-anche-la-sicilia-si-adegua-al-resto-d-italia-dalle-prossime-elezioni-il-40-delle-giunte-sara-composto-da-donne.html (a pagamento, solo titolo)
17. https://comune.trapani.it/wp-content/uploads/2024/02/su-det-decs-t-50-2023.pdf (decreto di nomina della giunta, solo risultato di ricerca)
18. https://qds.it/trapani-gruppo-misto-detta-legge-consiglio-comunale-ma-tornano-partiti/ (solo titolo, cronaca)
19. https://regione.sicilia.it/istituzioni/regione/strutture-regionali/assessorato-autonomie-locali-funzione-pubblica/dipartimento-autonomie-locali/consulte-comunali-giovanili-legge-regionale-13112019-n18-art7 (solo risultato di ricerca)
20. Testo unico degli enti locali, d.lgs. 267/2000, art. 143 (Normattiva): indicato, non riletto in questa sessione, da verificare
21. d.lgs. 235/2012 (incandidabilità) e TUEL artt. 55-60 (Normattiva): indicati, da verificare
22. Legge 69/2009 art. 32 (albo online), d.lgs. 33/2013 (trasparenza), sito ANAC: indicati, da verificare
23. Ministero dell'interno, pagine su propaganda, silenzio e seggi; legge 28/2000 (par condicio): indicati, da verificare
24. Ministero dell'interno, referendum dell'8-9 giugno 2025 (affluenza): indicato, da verificare
