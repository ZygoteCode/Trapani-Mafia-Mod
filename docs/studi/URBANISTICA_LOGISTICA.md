# Urbanistica, strade, traffico, logistica e servizi urbani

Studio del 20 dicembre 2026 per la fase «Trapani, la città che funziona». Richiesta del proprietario: ingrossare la roadmap con dinamiche concrete su architettura, strade, traffico, corrieri e logistica, servizi urbani (acqua, rifiuti, pulizia, luce, cantieri, cimitero) e sui mestieri che li fanno vivere, da costruire dopo le fasi 0-18. Le fonti sono riassunte con parole nostre; ciò che non è verificato è segnato «da verificare».

## 1. Scopo e confini

- **Scopo.** Far sentire Trapani una città che *funziona e a volte si inceppa*: il camion dei rifiuti all'alba, l'acqua che a turno manca, il furgone in doppia fila davanti alla bottega, il pacco che non trova nessuno in casa, il cantiere che chiude mezza via. Sono cose quotidiane, vere, che fanno da sfondo alle storie e da lavoro ai cittadini e al giocatore.
- **Dentro.** Architettura per epoca e quartiere e ciò che ancora manca per sembrare vera; strade e traffico (centro pedonale e ZTL, sensi unici, semafori e rotatorie, sosta a pagamento, doppia fila, ore di punta, traffico scolastico, porto, ciclisti e motorini); logistica urbana (corrieri con ditte inventate, rifornimenti ai negozi, armadietti per i pacchi, posta, mercati all'ingrosso, camion del porto, zona industriale, Birgi come nodo); servizi urbani (acqua e turni, rifiuti porta a porta, pulizia delle strade, illuminazione, cantieri, cimitero); i mestieri che li fanno, come routine dei cittadini e come lavoro del giocatore.
- **Fuori** (altri studi o fasi): sanità, vigili del fuoco, clero, scuole e negozi di vestiti (altri studi del 20 dicembre); armi, droghe e fuochi d'artificio; i paesi della provincia (fase 12); la parte puramente grafica delle facciate, già nella fase 14, qui ripresa solo dove manca un comportamento.
- **Regola di fondo.** Mai una scena in cui un servizio pubblico o una ditta reale facciano una brutta figura per colpa di chi li gestisce: gli inconvenienti (acqua a turni, buche, rifiuti) sono raccontati come problemi di una città, con le istituzioni col nome vero e le persone inventate. Nessuna marca: ditte, corrieri, negozi e prodotti sono inventati.

## 2. Cosa c'è già nella mod

Dalla roadmap e da [VEHICLES.md](../VEHICLES.md) (non si riproporre):

- **Strade e veicoli:** rete stradale OSM percorribile (99,9% connessa), traffico di auto, motorini e motocarri con corsia di destra, sensi unici e sorpasso; ventinove semafori reali con ciclo di 40 s e lanterna per i pedoni; auto parcheggiate negli stalli (8.074 stalli in 114 parcheggi); taxi dal telefono; autobus di linea (17 linee, orari invernali, estivi e festivi, scioperi, deviazioni per strade chiuse con `Closures`); funivia, aliscafi, treno per Marsala, corriere per i paesi; casco, clacson, carro attrezzi e depositeria (€ 75); pedoni che si scansano; posto di blocco del martedì e del sabato.
- **Città:** sezioni stradali vere (cordoli, marciapiedi con gradino, rampe, spartitraffico alberati, sette pavimentazioni), lampioni storici e moderni, porto con navi, aliscafi, gru e bacino, mercato settimanale del giovedì con le bancarelle, finestre accese la sera, panni stesi, guasti in città (ogni mattina una tubatura rotta da segnalare al Comune), quartieri con carattere, eliminacode agli sportelli, campanella delle scuole e genitori all'uscita.
- **Economia e lavoro:** negozi con scorte, apprendistato a bottega, filiera del pane e del pesce, consegne a domicilio a piedi (`/trapani ordina`), attività con dipendenti, bilancio del Comune, appalti e inchieste.
- **Architettura (fasi 14-15):** altezze dal LiDAR, 26.156 edifici, facciate per epoca, intonaci e tufo, 38 pezzi di facciata in Blockbench, interni con scale e stanze in 36.127 lotti, arredi urbani (cassonetti, mastelli, fontanelle, rastrelliere, edicole), mura di Tramontana, Torre di Ligny, Poste, D'Alì, ecc.
- **Cosa manca per questo studio:** precedenze e rotatorie, ZTL, strisce blu, doppia fila e multa del vigile (voce già annotata come «serve la sosta vietata»), carburante, ore di punta, tutto il ciclo dei rifiuti e della pulizia, i turni dell'acqua, la posta e i corrieri veri, gli armadietti, i rifornimenti ai negozi, il traffico dei camion al porto, la zona industriale, il cimitero come servizio, i cantieri stradali, i guasti delle luci, il lavoro dei giocatori in questi mestieri.

## 3. La realtà: i fatti

I numeri tra parentesi quadre sono le fonti della sezione 8.

**Rifiuti e pulizia**
1. Il servizio di raccolta differenziata nel comune di Trapani è stato messo a gara dal Comune e, nei documenti del 2024, risulta svolto da una ditta privata; l'impianto di trattamento dell'organico è in zona Belvedere [1][2]. *Il nome del gestore resta «da verificare» e non entra mai nel gioco.*
2. Il servizio è porta a porta con **cinque contenitori** diversi; a ogni utenza viene consegnato un calendario con il giorno e l'ora di esposizione [2]. Il calendario per quartiere non l'abbiamo trovato: «da verificare» sul sito del Comune.
3. La provincia di Trapani è passata dal 38% del 2018 al 66% di raccolta differenziata del 2020, la più alta della Sicilia, secondo Legambiente; il dato è provinciale, non comunale [3].

**Acqua**
4. A fine novembre 2025 Trapani e una ventina di comuni dipendenti dall'acquedotto che si alimenta alla diga Garcia hanno avuto una crisi idrica: per una stima sbagliata della riserva dell'invaso l'erogazione è stata sospesa e ripresa a turni, prima il centro storico e poi la città nuova; la Protezione civile regionale ha mandato autobotti [4][5].
5. I prelievi dalla diga erano stati ridotti da 370 a 200 litri al secondo; l'8 dicembre sono saliti a 247; la Regione ha dichiarato rientrata l'emergenza il 30 novembre, ma per molti cittadini i turni sono restati lunghi nelle settimane dopo [6][8][9]. Un comitato di un quartiere ha denunciato di ricevere appena 17 litri al secondo [7].
6. Si prevedono il collegamento tra le dighe Arancio e Garcia e il raddoppio del dissalatore (da 100 a 200 l/s) [5][8]. Le case senza una cisterna adeguata sono migliaia e i serbatoi sui tetti sono parte del paesaggio (vedi anche [29]).

**Sosta, ZTL, ciclisti**
7. Nel centro storico la sosta a pagamento è stata introdotta nel dicembre 2010; le tariffe sono cambiate più volte: le cronache parlano di fasce gialla e rossa con cifre tra 0,50 e 1,50 euro l'ora, non datate: «da verificare» tutte [10][11].
8. Il centro storico è una zona a traffico limitato: entrano i residenti con permesso e i minibus elettrici; gli orari trovati in una fonte non ufficiale (feriali 6:30-18, sabato 14-18, con modifiche dal 29 giugno 2026) sono «da verificare» [12].
9. Lungo il Lungomare Dante Alighieri c'è una pista ciclopedonale recente; il piano comunale della rete ciclabile prevede una pista bidirezionale di circa 2,17 km dal confine con Erice a via Pallante e un servizio di bike sharing [25]. In estate (1 luglio-15 settembre 2025) un'ordinanza ha limitato il passaggio dei mezzi pesanti sul lungomare [26].

**Porto, merci e Birgi**
10. Nel 2025 le merci movimentate nel porto di Trapani sono cresciute del 32,7% e il traffico ro-ro (camion su traghetto) del 27,7%; i numeri assoluti in tonnellate non li abbiamo: «da verificare» [13]. Gli approdi di crociera sono stati 61, per 18.282 passeggeri [14][29].
11. Le fonti sul mercato ittico non concordano: il mercato coperto di via Cristoforo Colombo è stato chiuso per lavori urgenti nel novembre 2025 e il Comune ha messo a gara la locazione dei suoi 817,88 m² per la vendita al dettaglio del pesce locale; un'altra fonte dice che l'ingrosso non esiste più dal 2019 [15][16][17]. Non abbiamo trovato un mercato ortofrutticolo all'ingrosso di Trapani: «da verificare».
12. Il mercato settimanale del giovedì si fa a Fontanelle Sud; un avviso del 2026 parla di uno spostamento temporaneo [18].
13. L'aeroporto di Birgi ha avuto circa 1,0 milioni di passeggeri nel 2025 e a gennaio 2026 un record di 50.183 passeggeri; il lato civile è gestito da una società (Airgest), il lato militare ospita il 37° Stormo [28][29]. Il traffico merci aeree non l'abbiamo trovato: «da verificare».

**Posta, pacchi, industria**
14. Poste Italiane ha una rete di «Punto Poste»: negozi che fanno da punto di ritiro e armadietti automatici (locker) con schermo, lettore e codice QR; a Trapani c'è almeno un punto di ritiro privato di un altro operatore; se un locker di Poste sia installato in città è «da verificare» [23][24]. Il Palazzo delle Poste è del 1924-27 (La Grassa) [29][30].
15. La zona industriale di Trapani nasce con un decreto del 1957; il vecchio consorzio ASI è in liquidazione e le aree passano all'IRSAP; è in una Zona economica speciale; un progetto da circa 1,5 milioni riqualifica 28.500 m² di strade e 5.400 m di marciapiedi in via Culcasi come «distretto produttivo intelligente» [20][21][22].

**Strade, luce, cimitero**
16. Il Comune ha un appalto del 2023 da 17 milioni per sostituire i corpi illuminanti, compresi 242 pali storici del centro; il modello di lampione più comune in centro è una lanterna nera su braccio di ferro a muro [30].
17. Per i lavori stradali provinciali la Regione finanzia circa 4,5 milioni per quattro strade provinciali (tra cui la SP 21 «via Birgi») e un accordo quadro da 5 milioni per le manutenzioni delle strade provinciali del Trapanese [27].
18. Per il 2026 il Comune ha annunciato un grande avvio di lavori su rete idrica, scuole, mobilità e parchi, circa 250 milioni (dal titolo di un articolo; il testo non si legge: importi «da verificare») [31].
19. Il cimitero comunale ha orari estesi per il 1° e 2 novembre (8-17 nel 2023 e 2024, 7-17 nel 2021), con volontari per la carrozzina e uffici chiusi al pubblico nei giorni prima; un'ordinanza ogni anno [19].

**Architettura** (dagli studi interni, con le loro fonti [29][30])
20. Tre città in una: il centro medievale e barocco sulla penisola (393 edifici), l'Ottocento a scacchiera del piano del 1869 verso Erice, il Novecento (condomini di 4-6 piani, balconi continui, tapparelle, torrini e serbatoi sulle terrazze), le periferie (Cappuccinelli INA-Casa di Michele Valori, anni '60, case a corte con portici; Fontanelle Sud IACP con le verande; Villa Rosina da lottizzazione abusiva di fine anni '60, fognature incomplete) e Casa Santa con condomini di 8-9 piani.
21. Via Fardella (28,7 m tra le facciate, zona 30, doppia carreggiata con spartitraffico), Corso (11 m), Via Garibaldi (9,6 m), vicoli di 2-5 m: sezioni molto diverse nello stesso quartiere.
22. Palazzo delle Poste (1924-27, un intero isolato), Palazzo D'Alì (1876-1904), decori Liberty come in Via Fardella 16; calcarenite («tufo») per portali, cornici e chiese; persiane grigio-verdi, olive o marroni; ferro battuto nero [30].
23. A Trapani Nuova il Lungomare è largo, con marciapiede rosso e balaustra di pilastrini (già fatto, fase 14).

## 4. Le dinamiche proposte

Ordinate dalla più costruibile e preziosa alla più ambiziosa. Per ogni voce: **Si vede e si fa** (giocatore), **La città** (chi, quando, dove, numeri), **Regole e dati**, **Prova senza gioco**, **Immagini e suoni** (Blockbench, texture in Python, suoni sintetizzati), **Si appoggia a**.

### A. I servizi che si vedono ogni giorno

**[UL-1] Il calendario della raccolta differenziata**
- *Si vede e si fa:* la sera i mastelli escono davanti ai portoni; il telefono (app «Comune») mostra il giorno del tuo rifiuto (umido, plastica e metalli, carta, vetro, secco) e un promemoria alle 20; mettere fuori il mastello giusto dà la stima dei vicini, sbagliare dà un avviso.
- *La città:* cinque contenitori e un calendario per quartiere [2]; ogni quartiere ha due o tre giorni fissi, la domenica e i festivi si salta e si recupera il giorno dopo; uscita dei mastelli dalle 20 alle 24 la sera prima, ritiro dalle 5 alle 9; il centro storico ritira di sera, la periferia al mattino (scelta di gioco, «da verificare» con il calendario vero).
- *Regole e dati:* `RifiutiCalendario` (puro): quartiere + giorno del ciclo di 28 giorni + festività → frazione e fascia oraria; file `data/trapani_mafia/servizi/rifiuti.json`; la tabella reale dei giorni resta «da verificare» finché il Comune non la pubblica; fino ad allora è un calendario di fantasia dichiarato.
- *Prova:* `RifiutiCalendarioTest` (ogni quartiere ha una frazione al giorno, mai due frazioni con camion contemporanei, la domenica salta, i recuperi).
- *Immagini e suoni:* i mastelli di cinque colori ci sono già come arredo; da aggiungere il coperchio aperto e il sacco; suono sintetizzato del mastello trascinato sul basolato.
- *Si appoggia a:* arredi (mastelli), civic (app Comune), phone (promemoria), residents (routine serali).

**[UL-2] Il giro del camion dei rifiuti**
- *Si vede e si fa:* all'alba un compattatore a tre assi con due operatori a piedi percorre la via, solleva il mastello, lo svuota nella tramoggia; si può seguire il giro, chiedere un passaggio al capo squadra e vederlo avanzare via per via; senza suo passaggio, il sacco resta.
- *La città:* tre camion per frazione e giorno, partenza dal deposito alle 4:30, giro del centro storico a passo di uomo (le vie strette di 2-3 m sono affidate a un mezzo piccolo a tre ruote), traffico che si ferma dietro; fine giro alle 9 con scarico all'impianto di Belvedere [1].
- *Regole e dati:* `GiroRifiuti` (puro) ricava dal grafo stradale un percorso che copre tutte le vie del quartiere (problema del postino, euristica semplice), con tempo per via; i camion sono entità con `PathDriver` come l'ambulante.
- *Prova:* `GiroRifiutiTest` (copertura di tutte le vie del quartiere, lunghezza totale, nessuna contromano nei sensi unici, chiusura del giro).
- *Immagini e suoni:* modelli del compattatore e del mezzo piccolo in Blockbench (verde, senza marchi, scritta inventata «Nettezza Drepano»); suono sintetizzato del compattatore (rumore filtrato) e del sollevatore idraulico.
- *Si appoggia a:* vehicles (`PathDriver`, `TrafficDirector`), residents (operatori ecologici come mestiere), economy (stipendio).

**[UL-3] Il giocatore operatore ecologico**
- *Si vede e si fa:* un turno di quattro ore all'alba: si prende la rampa del compattatore, si svuotano i mastelli, si segnalano quelli sbagliati con l'adesivo giallo; paga a ore, più una piccola stima dei vicini.
- *La città:* chi ha messo il mastello sbagliato riceve l'adesivo e una «mezza predica» dal capo squadra; due volte su tre il vicino lo riprende dopo.
- *Regole e dati:* come i mestieri a bottega (`catalogo.json`), con gesti numerati: ogni mastello vale tre minuti di turno; gradi di anzianità con attrezzi (guanti, pettorina ad alta visibilità).
- *Prova:* `MestiereRifiutiTest` (gradi, paga, gesti).
- *Immagini e suoni:* pettorina e guanti come accessori; il suono del clacson del compattatore in retromarcia (bip sintetizzato).
- *Si appoggia a:* personaggi (accessori), economy, residents.

**[UL-4] Il sacco fuori orario e il cumulo abusivo**
- *Si vede e si fa:* il sacco lasciato a un angolo fuori giorno attira cani e gabbiani e, dopo due giorni, un cartello della Polizia Municipale; si può segnalare dall'app o raccogliere come volontario.
- *La città:* un residente su venti è «distratto» e sbaglia il giorno; la città si lamenta con le battute a tema; un cumulo abusivo (ingombranti) in una via di periferia chiama il camion degli ingombranti su prenotazione.
- *Regole e dati:* `CumuloRifiuti` (stato che cresce 1 sacco al giorno, effetti: odore, cani, stima del quartiere); ingombranti con prenotazione al telefono (tre giorni).
- *Prova:* `CumuloRifiutiTest` (crescita, scomparsa al ritiro, prenotazione).
- *Immagini e suoni:* sacchi in tre stati, cumulo di ingombranti (materasso, frigorifero) in Blockbench; gabbiani sintetizzati; mai un rifiuto in luogo sacro o davanti a lapidi.
- *Si appoggia a:* civic, justice (verbale amministrativo, ammenda lieve), arredi.

**[UL-5] I turni dell'acqua**
- *Si vede e si fa:* l'app «Comune» mostra, per il tuo quartiere, quando «c'è l'acqua» (finestre di ore); fuori finestra il rubinetto sputa e la doccia è un rischio; nelle case il serbatoio sul tetto si svuota e si riempie, e la pressione si legge su un manometro.
- *La città:* in situazione normale l'acqua c'è sempre; in crisi i quartieri vanno a turno (come a novembre-dicembre 2025: prima il centro storico, poi la città nuova [4][5]); i bar lavano le tazze con l'acqua della bottiglia, le massaie programmano la lavatrice; la gente ne parla ai vicini.
- *Regole e dati:* `TurniIdrici` (puro): per quartiere una lista di finestre nel giorno; livello di cisterna casa che scende di tot per ora di consumo; `crisiIdrica` come stato del mondo (spento / allerta / turni) con durata in giorni di ciclo.
- *Prova:* `TurniIdriciTest` (copertura, nessun quartiere resta senza acqua oltre 36 ore, cisterne che si riempiono nelle finestre).
- *Immagini e suoni:* modello del serbatoio sul tetto con livello (nuovo, non il solo segnaposto), rubinetto che gocciola, il fischio dell'aria nei tubi (sintetizzato).
- *Si appoggia a:* civic, economy (bollette), world (guasti), residents.

**[UL-6] La cisterna di casa e l'autoclave**
- *Si vede e si fa:* chi compra o affitta casa decide se comprare un serbatoio più grande o un'autoclave; si tiene d'occhio il livello, si può far riempire dall'autobotte pagando.
- *La città:* i condomini vecchi sono senza cisterna adeguata [6]; chi ne ha una invidiata dal vicino; l'assemblea di condominio discute la spesa (scena di vicinato).
- *Regole e dati:* `CisternaCasa` (capacità, livello, consumo per abitante; prezzi in euro indicativi segnati «da verificare»).
- *Prova:* `CisternaCasaTest`.
- *Immagini e suoni:* tre taglie di serbatoio, pompa dell'autoclave che parte (sintetizzato).
- *Si appoggia a:* realestate, economy, arredi.

**[UL-7] L'autobotte e la coda alla fontanella**
- *Si vede e si fa:* in allerta idrica arriva l'autobotte della Protezione civile in una piazza; la gente fa la fila con taniche e bacinelle; il giocatore può aiutare a portarle ad anziani.
- *La città:* le autobotti passano a orari scritti sul telefono [4]; gli anziani del quarto piano senza ascensore chiedono aiuto; un vicino litiga per il turno (scena a tre voci).
- *Regole e dati:* `Autobotte` come veicolo/evento: orario, luogo, litri (per persona un tetto); un aiuto fatto vale fiducia, mai soldi.
- *Prova:* `AutobotteTest` (nessuno prende più del tetto, ordine della fila).
- *Immagini e suoni:* modello dell'autobotte (blu, scritta «Protezione civile») e taniche; pompa e acqua che scorre.
- *Si appoggia a:* vehicles, events, usi, residents.

**[UL-8] La crisi idrica come evento di ciclo**
- *Si vede e si fa:* un evento una volta all'anno (periodo di stagione secca): la Gazzetta racconta il calo dell'invaso, il Comune annuncia i turni, il giocatore decide se risparmiare, comprare bottiglie, aiutare; nessuna colpa a persone con nome.
- *La città:* tre fasi (allerta, turni, rientro) in 8-12 giorni; i negozi di bottiglie fanno code; in estate cresce la richiesta dei lidi.
- *Regole e dati:* `CrisiIdrica` (macchina a stati) collega UL-5, UL-6, UL-7; le istituzioni col loro nome (Regione, Protezione civile, gestore dell'acquedotto) e persone inventate.
- *Prova:* `CrisiIdricaTest` (fasi, durata, esiti).
- *Immagini e suoni:* cartelli, titolo di prima pagina, coda al camion.
- *Si appoggia a:* events, civic, economy, news.

**[UL-9] I corrieri e i furgoni che consegnano**
- *Si vede e si fa:* un furgone bianco con la scritta di una ditta inventata («Spedizioni Maestrale») si ferma in doppia fila, il corriere suona il citofono, consegna o lascia un avviso di giacenza; il giocatore riceve i pacchi che ha ordinato dal telefono o ritira dai vicini.
- *La città:* sei ditte inventate, tre furgoni ciascuna, giri dalle 8 alle 18 dal lunedì al sabato (sabato mezza giornata), 4-6 minuti per consegna, il corriere sale a piedi nei vicoli; i vicini si prestano il pacco quando «non c'è nessuno».
- *Regole e dati:* `GiroCorrieri` (puro): elenco di pacchi per via, ordine con un euristico, esiti (consegnato, vicino, giacenza); l'ordine del giocatore arriva in 1-3 giorni secondo la distanza della «sede» (in provincia, fuori isola).
- *Prova:* `GiroCorrieriTest` (esiti, tempo totale, un pacco non sparisce mai).
- *Immagini e suoni:* furgone in due colori e tre ditte inventate, scatola con etichetta; citofono che suona, portellone che si chiude (sintetizzati).
- *Si appoggia a:* vehicles, economy, residents, phone (tracciamento), usi (citofoni già rispondono).

**[UL-10] L'armadietto dei ritiri**
- *Si vede e si fa:* in due o tre punti (stazione, via Fardella, un grande parcheggio) c'è un armadietto automatico: arriva un codice sul telefono, si digita sulla tastiera e si apre la cella [24]; i pacchi restano sette giorni.
- *La città:* il giovedì mattina c'è fila; chi non ritira in tempo riceve una chiamata di sollecito; i negozianti con «punto di ritiro» (un edicolante, una tabaccheria) guadagnano una commissione piccola.
- *Regole e dati:* `ArmadiettoRitiri` con celle, codici, scadenze; il rifornimento lo fa il corriere (UL-9).
- *Prova:* `ArmadiettoRitiriTest` (codice univoco, scadenza, svuotamento).
- *Immagini e suoni:* modello a celle numerate con schermo, bip di sblocco.
- *Si appoggia a:* usi, phone, economy, arredi.

**[UL-11] L'ufficio postale e il postino**
- *Si vede e si fa:* il postino a piedi o in motorino con borsa gialla che infila la posta nelle cassette; allo sportello del Palazzo delle Poste si spediscono pacchi e raccomandate, si pagano bollettini, si ritira un avviso; code con eliminacode già in gioco.
- *La città:* postino alle 8:30-13:30 ogni giorno feriale, sabato fino alle 12; l'ufficio apre alle 8:20 e chiude alle 19:05 (orario di fantasia, «da verificare»); a ogni inizio mese, per le pensioni, la fila è lunga e la gente si conosce.
- *Regole e dati:* `GiroPosta` (puro) e `SportelloPosta` (servizi: pacco, raccomandata, bollettino, ritiro); le lettere ufficiali (notifiche) arrivano dal postino, non solo dal cancelliere.
- *Prova:* `GiroPostaTest` (ogni cassetta una volta, tempo), `SportelloPostaTest` (importi).
- *Immagini e suoni:* motorino del postino, borsa e buste (oggetti), cassetta rossa/gialla; il tonfo della cassetta.
- *Si appoggia a:* edifici (Poste), economy, justice (notifiche), personaggi.

**[UL-12] I rifornimenti ai negozi del mattino**
- *Si vede e si fa:* dalle 6 alle 10 i furgoni scaricano casse davanti alle botteghe; il giocatore con un negozio riceve la merce ordinata e deve firmare la bolla; chi tarda a ritirare la merce perde freschezza.
- *La città:* ogni tipo di negozio ha un giorno e un'ora di rifornimento (pane la notte, frutta alle 7, bibite il martedì); il furgone sosta in doppia fila 5-10 minuti, e i vigili chiudono un occhio fino alle 9:30.
- *Regole e dati:* `Rifornimenti` (puro): negozio → fornitore (invenzione) → giorno e fascia; si collega a `Shop`/scorte dell'economia; ritardi con effetto sulla qualità.
- *Prova:* `RifornimentiTest` (copertura, scorte, ritardi).
- *Immagini e suoni:* casse, carrello a due ruote, furgone; il rumore del carrello sul basolato.
- *Si appoggia a:* economy, vehicles, food, residents.

### B. Strade, traffico e sosta

**[UL-13] L'app «Viabilità» del telefono**
- *Si vede e si fa:* una mappa con strade chiuse, cantieri, ZTL aperte o chiuse, parcheggi con posti liberi, ritardi degli autobus, ore di punta, turni dell'acqua e rifiuti del giorno; avvisi push («Via Fardella chiusa dalle 21»).
- *La città:* si alimenta da `Closures`, bus, ordinanze (UL-14), cantieri (UL-19), eventi; il giocatore di Polizia Municipale può inserire un'ordinanza.
- *Regole e dati:* `ViabilitaStato` (puro) aggrega le fonti già in gioco; nessuna nuova simulazione, solo vista.
- *Prova:* `ViabilitaStatoTest` (aggregazione, ordinamento).
- *Immagini e suoni:* icone sedici pixel disegnate in Python; il segnale d'avviso (due note).
- *Si appoggia a:* phone, civic, vehicles, events.

**[UL-14] Le ordinanze sulla viabilità**
- *Si vede e si fa:* l'albo del Comune (app) mostra le ordinanze del giorno: strade chiuse per festa, divieti per mezzi pesanti sul lungomare d'estate [26], chiusura del mercato; chi le viola riceve avviso o multa.
- *La città:* ogni ordinanza ha data, tratto, motivo; i vigili posizionano le transenne; gli autobus deviano (`Closures`).
- *Regole e dati:* `Ordinanza` (tratto di via, orari, tipo di veicolo, sanzione) in `ordinanze.json`; si carica da calendario del ciclo; si legge dal gioco già esistente di `Closures`.
- *Prova:* `OrdinanzaTest` (sovrapposizioni, orari, tipi).
- *Immagini e suoni:* transenna e cartello (Blockbench), fischietto del vigile.
- *Si appoggia a:* civic, vehicles, justice (multe), events.

**[UL-15] Precedenze e rotatorie**
- *Si vede e si fa:* all'incrocio senza semaforo i veicoli si danno la precedenza (destra, stop, cedi il passo dai dati OSM); a una rotatoria chi è dentro passa prima; il giocatore alla guida può prendere una multa o un colpo di clacson.
- *La città:* il traffico di fondo rallenta nelle ore di punta e al passaggio di pedoni; un vigile dirige l'incrocio nei giorni di semaforo spento.
- *Regole e dati:* `Precedenze` (puro): per ogni nodo del grafo uno schema (destra, stop, rotatoria, semaforo), ricavato da `highway=stop`, `give_way`, `junction=roundabout` (numero di rotatorie del comune «da verificare» con la scansione OSM); chiude il limite scritto in VEHICLES.md.
- *Prova:* `PrecedenzeTest` (nessun deadlock nei nodi a quattro rami, scambio con la rotatoria, coda massima).
- *Immagini e suoni:* cartelli stop e cedi il passo (già in dati OSM); frenata sintetizzata.
- *Si appoggia a:* vehicles, justice, residents.

**[UL-16] Le ore di punta e il traffico scolastico**
- *Si vede e si fa:* alle 7:45-8:25 e alle 12:50-13:20 le vie delle scuole si riempiono di auto in doppia fila, gente a piedi, un vigile con paletta; chi guida può restare bloccato; chi va a piedi o in autobus arriva prima.
- *La città:* densità di traffico secondo l'ora (picchi 8, 13, 18-19, con calo nel pomeriggio d'estate e nelle controra); sabato sera concentrato sul lungomare; i genitori all'uscita (già in gioco) arrivano in macchina.
- *Regole e dati:* `ProfiloTraffico` (puro) → moltiplicatore per ora e zona applicato a `TrafficDirector` (tetto di prestazioni invariato); tabella in dati.
- *Prova:* `ProfiloTrafficoTest` (valori per ora, tetto massimo, somma nel giorno).
- *Immagini e suoni:* la paletta del vigile; il cicaleccio e i clacson (già c'è il colpetto).
- *Si appoggia a:* vehicles, residents, personaggi (vigile), civic.

**[UL-17] La doppia fila e la multa del vigile**
- *Si vede e si fa:* un'auto o un furgone in doppia fila blocca la corsia; il vigile (o l'ausiliario della sosta) scrive la multa e la mette sotto il tergicristallo; il giocatore che lascia il mezzo in sosta vietata la prende, la paga all'ufficio postale o dal telefono con sconto se entro cinque giorni.
- *La città:* un conducente su otto sosta male per «due minuti»; i furgoni dei rifornimenti (UL-12) hanno fascia di tolleranza; i vigili girano in coppia dalle 8 alle 20, più fitti d'estate.
- *Regole e dati:* `Sosta` (puro) con zone di divieto e fasce di scarico; sanzioni in euro indicativi «da verificare» (articolo 158 del codice della strada); verbale con scadenza e riduzione, in `Casellario` (leggero).
- *Prova:* `SostaTest` (zone, tolleranze, importo ridotto, scadenza).
- *Immagini e suoni:* biglietto della multa (oggetto), penna e blocchetto del vigile (accessori); suono del biglietto sul vetro.
- *Si appoggia a:* justice, personaggi (vigile), vehicles, economy.

**[UL-18] Le strisce blu e gli ausiliari della sosta**
- *Si vede e si fa:* nei posti blu si paga alla macchinetta o con l'app; il tagliando si lascia sul cruscotto; l'ausiliario controlla con un palmare; abbonamenti per residenti e lavoratori.
- *La città:* sosta a pagamento introdotta nel centro nel 2010, con fasce a tariffa diversa [10][11]; tariffe «da verificare» (il gioco usa cifre di fantasia vicine alla realtà dichiarate); orario 8-20 e di estate fino a mezzanotte (da verificare); chi non paga e viene scoperto prende la multa.
- *Regole e dati:* `SostaPagamento` (puro): zone gialle/rosse/blu, tariffa orario, minimo, abbonamento; gli stalli di `Parcheggi` hanno la zona.
- *Prova:* `SostaPagamentoTest` (calcolo del costo, tetto giornaliero, scadenza).
- *Immagini e suoni:* macchinetta del parcometro in Blockbench; il monetario (sintetizzato).
- *Si appoggia a:* vehicles (`Parcheggi`), economy, phone (portafoglio), usi.

**[UL-19] I cantieri stradali e i sensi alternati**
- *Si vede e si fa:* una squadra transenna mezza via per rifare l'asfalto o un sottoservizio; semaforo mobile con il verde alternato; chi guida aspetta; il giocatore può lavorare nella squadra.
- *La città:* i cantieri si programmano (due-quattro per ciclo di 28 giorni, durata 2-6 giorni), di notte nel centro per non fermare il mercato; le notizie dell'appalto del Comune compaiono nell'app [31]; i commercianti si lamentano.
- *Regole e dati:* `Cantiere` (puro): tratto, durata, tipo (asfalto, tubazione, cavo), effetti su traffico (restringimento), bus (`Closures`) e rumore; sorteggio deterministico per ciclo.
- *Prova:* `CantiereTest` (nessun cantiere su tutto un quartiere insieme, durata, effetti).
- *Immagini e suoni:* cartelli di lavori, coni, escavatore e rullo (Blockbench); martello pneumatico sintetizzato (solo di giorno).
- *Si appoggia a:* vehicles, civic, economy, events (`Closures`).

**[UL-20] Buche, segnalazioni e rattoppi**
- *Si vede e si fa:* una buca su una via danneggia la ruota di un motorino; si fotografa con la fotocamera, si segnala dall'app; dopo un tempo (da due giorni a tre settimane) arriva la squadra con il rattoppo (asfalto più scuro).
- *La città:* le buche compaiono dove la superficie è vecchia (strade con `surface=asphalt` più datata, o dalla pioggia); la città le commenta; il tempo di riparazione dipende dal bilancio del Comune (già in gioco).
- *Regole e dati:* `BucheStradali` (puro): densità per via e stagione (dopo le piogge più buche); riparazione in fila.
- *Prova:* `BucheStradaliTest` (densità, coda, tempi).
- *Immagini e suoni:* texture della buca e del rattoppo (Python), tonfo della ruota.
- *Si appoggia a:* world, civic, phone (fotocamera), vehicles.

**[UL-21] Il carburante e i distributori**
- *Si vede e si fa:* il motorino e l'utilitaria consumano; si rifornisce al distributore (servito o fai-da-te), si paga il pieno, si compra una tanica; il benzinaio parla.
- *La città:* i distributori reali dai dati OSM; prezzo che segue il prezzo del gasolio (già collegato al fermo della pesca); code prima delle ferie.
- *Regole e dati:* `Carburante` (puro): consumo per km per veicolo, capacità, prezzo; si può spegnere in configurazione.
- *Prova:* `CarburanteTest` (consumo, autonomia, rifornimento).
- *Immagini e suoni:* colonnina senza marchio (Blockbench), pistola, il tic della pompa.
- *Si appoggia a:* vehicles, economy, world (POI).

**[UL-22] La patente e l'autoscuola**
- *Si vede e si fa:* prima di guidare si deve avere il foglio rosa e poi la patente: lezioni di teoria (quiz brevi) e prova di guida con l'esaminatore; chi guida senza patente rischia una multa.
- *La città:* l'autoscuola con una vettura che fa la doppia pedaliera; i giovani prendono la patente a 18 anni (e vanno in motorino a 16 con il patentino AM).
- *Regole e dati:* `Patente` (puro): requisiti, quiz, prova con percorso; le cifre «da verificare».
- *Prova:* `PatenteTest` (percorso della prova, punteggi).
- *Immagini e suoni:* modello dell'autovettura con tetto «scuola guida», il libretto.
- *Si appoggia a:* vehicles, justice, residents, civic.

**[UL-23] Guasti, gomme e officine**
- *Si vede e si fa:* una foratura, una batteria scarica, un'avaria ai freni; si chiama il soccorso stradale dal telefono, si va dal gommista o dal meccanico; la riparazione ha un tempo e un prezzo.
- *La città:* le officine reali dai dati OSM (`shop=car_repair`); il meccanico è un mestiere a bottega con attrezzi; i motorini d'inverno partono male.
- *Regole e dati:* `GuastiVeicoli` (puro): eventi per km e per età del mezzo; probabilità bassa, mai un danno gratuito alle prime ore di gioco; il carro attrezzi già esistente si riusa.
- *Prova:* `GuastiVeicoliTest` (frequenza, costo, nessun guasto senza mezzo).
- *Immagini e suoni:* sollevatore, cric, compressore (sintetizzato).
- *Si appoggia a:* vehicles, economy, mestieri.

**[UL-24] I tamponamenti e la constatazione amichevole**
- *Si vede e si fa:* un urto lieve tra mezzi (anche con il giocatore): scendete, vi scambiate i dati, il vigile arriva in caso di feriti; si compila il modulo sul telefono.
- *La città:* gli incidenti sono rari ma c'è un punteggio per zona; chi scappa commette reato (già presente l'investimento).
- *Regole e dati:* `IncidenteLieve` (puro): probabilità per densità e velocità; esiti (danni, multa, nulla); nessuna violenza mostrata, nessun ferito grave in scena.
- *Prova:* `IncidenteLieveTest` (probabilità, esiti, nessun ferimento grave).
- *Immagini e suoni:* triangolo e giubbetto (oggetti), il colpo sordo.
- *Si appoggia a:* vehicles, justice, phone.

**[UL-25] I ciclisti, i monopattini e la ciclabile del lungomare**
- *Si vede e si fa:* sulla pista ciclopedonale del Lungomare Dante Alighieri (circa 2,17 km [25]) si va in bici a noleggio dal telefono, con il casco facoltativo; ciclisti NPC la mattina presto e il tardo pomeriggio; monopattini rari.
- *La città:* le bici condividono il Lungomare con i pedoni; in estate l'ordinanza limita i mezzi pesanti [26]; il servizio di bike sharing è previsto dal Comune [25] (qui di fantasia, ditta inventata).
- *Regole e dati:* `Bici` come veicolo a pedali (più lento, nessun consumo), noleggio con tariffa a minuto, stazioni di fantasia.
- *Prova:* `BiciNoleggioTest` (tariffa, restituzione, tetto).
- *Immagini e suoni:* bicicletta in Blockbench (vecchia da città con cestino), campanello.
- *Si appoggia a:* vehicles, economy, phone.

**[UL-26] La ZTL e il centro pedonale**
- *Si vede e si fa:* in ingresso al centro storico un varco con telecamere (che nel gioco è un cartello con un lampeggio) e un orario; un permesso per i residenti, uno per carico/scarico, uno per i minibus elettrici; chi entra senza permesso riceve la multa a casa, con sconto se paga presto.
- *La città:* il centro storico è ZTL; le fasce di scarico per i fornitori sono la mattina (UL-12); i residenti hanno il pass; i taxi entrano solo per portare chi non cammina; orari della ZTL «da verificare» [12].
- *Regole e dati:* `ZTL` (puro): poligono dai dati (`boundary=limited_traffic_zone` se esiste, o i confini del centro storico), orari, eccezioni per tipo di veicolo; l'attuale `TrafficDirector` evita già le strade pedonali.
- *Prova:* `ZTLTest` (chi entra, chi no, orari, eccezioni).
- *Immagini e suoni:* cartello ZTL, varco con telecamera (Blockbench), bip del varco.
- *Si appoggia a:* vehicles, justice, civic, realestate (permessi dei residenti).

### C. Porto, mercati, industria e aeroporto

**[UL-27] Il traffico del porto: camion, traghetti e rimorchi**
- *Si vede e si fa:* sulla banchina un camion con rimorchio si mette in coda per l'imbarco su un traghetto ro-ro; il giocatore camionista (UL-39) può guidarlo; i mezzi pesanti hanno un percorso dedicato tra la zona del porto e le strade principali.
- *La città:* nel 2025 la merce e il ro-ro sono cresciuti di un terzo [13]; i mezzi pesanti partono alle 6 e alle 19 in corrispondenza dei traghetti (orari di fantasia, la compagnia inventata «Traghetti del Maestrale»); le fonti dicono che le merci passano anche per le banchine Sanità e Viale Regina Elena [29].
- *Regole e dati:* `TrafficoPorto` (puro): corse di traghetto, capienza in mezzi, tempo di imbarco; `rotaMezziPesanti` che evita il centro storico.
- *Prova:* `TrafficoPortoTest` (code massime, tempi, percorsi senza ZTL).
- *Immagini e suoni:* motrice con semirimorchio in Blockbench (senza marchio), sirena del traghetto, rumore del portellone.
- *Si appoggia a:* vehicles, world (porto), economy.

**[UL-28] L'asta del pesce all'alba al mercato**
- *Si vede e si fa:* dalle 4:30 alle 6 le cassette di pesce arrivano dai pescherecci rientrati, si vendono con un banditore all'ingrosso; il giocatore può comprare (rivendendo) o aiutare a scaricare; i camion con celle frigo partono.
- *La città:* si appoggia alla vendita sulla banchina già in gioco; per la realtà sull'ingrosso le fonti non concordano [15][16][17]: il gioco racconta un mercato «in trasformazione» con parte dell'asta fatta in banchina e il mercato coperto messo a gara per il dettaglio.
- *Regole e dati:* `AstaPesce` (puro): lotti, prezzo di partenza che segue il mare e il gasolio, rialzi; compratori NPC (pescherie, ristoranti).
- *Prova:* `AstaPesceTest` (regole d'asta, determinismo con seme).
- *Immagini e suoni:* cassette di polistirolo e banchi, bilancia, il banditore (battute in siciliano da far rivedere), il martelletto.
- *Si appoggia a:* food, economy, residents, mestieri (pescivendolo).

**[UL-29] Il grossista di frutta e verdura**
- *Si vede e si fa:* un deposito di fantasia nella zona industriale rifornisce dalle 5 le fruttivendole e i ristoranti; il giocatore può ordinare per il suo negozio; i prezzi seguono la stagione (aglio rosso, meloni gialli, agrumi).
- *La città:* un mercato ortofrutticolo ufficiale a Trapani non è documentato, quindi si usa un grossista privato inventato: «da verificare».
- *Regole e dati:* `Grossista` (puro): catalogo stagionale, prezzi, consegne; si collega ai negozi (UL-12).
- *Prova:* `GrossistaTest` (stagionalità, prezzi).
- *Immagini e suoni:* cassette di frutta, transpallet, furgone refrigerato.
- *Si appoggia a:* food, economy, vehicles.

**[UL-30] La zona industriale di via Culcasi**
- *Si vede e si fa:* capannoni, officine, falegnamerie, magazzini, un distributore; il giocatore può affittare un capannone e metterci un'attività; la strada rifatta (marciapiedi e asfalto) è un cantiere raccontato nell'app [20].
- *La città:* aziende artigiane e logistiche di fantasia con furgoni la mattina; l'ente regionale (ex ASI, ora IRSAP) che gestisce le aree [21][22]; una Zona economica speciale con agevolazioni.
- *Regole e dati:* `ZonaIndustriale` (lotti, affitti, canoni, servizi), `Capannone` come lotto affittabile; si collega a `realestate` e all'impresa confiscata già in gioco.
- *Prova:* `ZonaIndustrialeTest` (lotti, affitti, rendimento).
- *Immagini e suoni:* capannoni in tre stili, cancelli scorrevoli, il portellone.
- *Si appoggia a:* realestate, economy, world, civic.

**[UL-31] Birgi come nodo logistico**
- *Si vede e si fa:* all'aeroporto di Birgi ci sono navette, taxi, auto a noleggio, parcheggio a pagamento; il giocatore può fare l'autista della navetta o il tassista; i voli di linea in cielo (già in gioco) corrispondono a arrivi di turisti con le valigie.
- *La città:* circa un milione di passeggeri l'anno e punte d'estate [28][29]; la linea ferroviaria con una nuova fermata prevista [29]; una piccola quota di merci (corriere aereo) arriva a Trapani con furgoni, dato «da verificare».
- *Regole e dati:* `Birgi` (puro): orari voli (fantasia dichiarata), arrivi → richiesta di navette e taxi; bus ATM navetta già esistente.
- *Prova:* `BirgiTest` (domanda per orario, code).
- *Immagini e suoni:* terminal, parcheggio e navetta; annunci d'aeroporto sintetizzati (senza nomi di compagnie vere).
- *Si appoggia a:* vehicles, viaggi, economy, events.

### D. Cimitero, luce e verde

**[UL-32] Il cimitero come servizio della città**
- *Si vede e si fa:* il cancello apre alle 7:30 e chiude alle 17; il custode, le scale per i loculi, i fiori, le lampade votive; i funerali (già in gioco) arrivano in corteo; il giocatore può aiutare con le scale e l'acqua per i fiori.
- *La città:* il 1° e il 2 novembre orari estesi (7/8-17) e volontari con la sedia a rotelle [19]; gli uffici chiusi al pubblico nei giorni prima; tante famiglie, code d'auto, la linea 22 e la 24 portano gli anziani [29].
- *Regole e dati:* `ServizioCimitero` (puro): orari, file, posti; si aggiunge a `Morti` (giorno 23 del ciclo) senza ripeterlo. Rispetto assoluto: nessuna battuta, nessuna lapide con nome reale.
- *Prova:* `ServizioCimiteroTest` (orari, giorni speciali).
- *Immagini e suoni:* la scala doppia a ruote, innaffiatoio, lanterne; il silenzio con campane lontane.
- *Si appoggia a:* events (Morti), civic, usi, residents.

**[UL-33] La luce che si guasta e la squadra degli elettricisti**
- *Si vede e si fa:* una via con il lampione spento (il giocatore può segnalarlo); la squadra con un cestello arriva dopo uno o due giorni; i pali nuovi (appalto del 2023: 242 pali storici sostituiti [30]) contro quelli vecchi.
- *La città:* di sera la città è fatta di pozzi di luce: il guasto è un tratto buio e un vicino che si lamenta; un blackout di quartiere (raro, d'estate col caldo) e la gente sul balcone con la torcia.
- *Regole e dati:* `GuastiLuci` (puro): per palo una probabilità; coda di riparazioni; blackout come evento di quartiere (3-6 ore).
- *Prova:* `GuastiLuciTest` (tempi di riparazione, copertura).
- *Immagini e suoni:* cestello elevatore (Blockbench), lampada che sfarfalla (sintetizzata).
- *Si appoggia a:* world (lampioni), civic, vehicles.

**[UL-34] La pulizia delle strade e la spazzatrice**
- *Si vede e si fa:* all'alba una spazzatrice con spazzole gira nel centro e nelle vie; i giorni di pulizia c'è il divieto di sosta temporaneo: chi lascia l'auto la ritrova rimossa o multata; si può raccogliere la carta o i mozziconi come volontario.
- *La città:* le vie pedonali si lavano con acqua; il mercato del giovedì lascia cassette e foglie, che la squadra raccoglie la sera; gabbiani e piccioni.
- *Regole e dati:* `Spazzamento` (puro): calendario di via, divieti di sosta orari con ordinanza (UL-14), rimozione con il carro attrezzi già esistente.
- *Prova:* `SpazzamentoTest` (copertura delle vie, divieti).
- *Immagini e suoni:* spazzatrice in Blockbench; spazzole e getto d'acqua.
- *Si appoggia a:* vehicles (`Rimozione`), civic, events.

**[UL-35] Gli alberi che si potano e le foglie**
- *Si vede e si fa:* d'inverno i giardinieri potano le eritrine di Piazza Vittorio Veneto e i ficus di Via Fardella con cestello; i rami e le foglie si raccolgono; d'estate si innaffia con l'autobotte.
- *La città:* il verde pubblico è una voce di fonti locali con le potature e i problemi di manutenzione [30]; i cittadini se ne accorgono; i ficus di Villa Margherita sono da curare.
- *Regole e dati:* `Potature` (puro): calendario per albero o filare; effetto sul verde (chioma più rada) con i modelli già in Blockbench.
- *Prova:* `PotatureTest` (calendario, effetti).
- *Immagini e suoni:* sega a motore, trituratore; modelli degli alberi potati.
- *Si appoggia a:* world (alberi), civic, vehicles.

### E. Architettura che si vede e che si vive

**[UL-36] Il percorso Liberty e Novecento**
- *Si vede e si fa:* una passeggiata guidata dall'app Storia per i palazzi del tardo Ottocento e del primo Novecento: D'Alì, le Poste, Via Fardella con i decori Liberty [30]; per ogni tappa una scheda con la data, il materiale, il dettaglio da cercare (mensole, ringhiere, lesene); chi le trova riceve una cartolina.
- *La città:* gli stessi edifici, già modellati, diventano tappe; guide NPC e turisti che si fermano a guardare in su.
- *Regole e dati:* `PercorsoArchitettura` (puro): tappe, dettagli verificabili da `Facades`; i dettagli «da verificare» dai riferimenti.
- *Prova:* `PercorsoArchitetturaTest` (ogni tappa ha un edificio, un dettaglio e una fonte).
- *Immagini e suoni:* cartoline in Python, targa a muro.
- *Si appoggia a:* usi, personaggi (guida), events, edifici (fasi 14-15).

**[UL-37] Le epoche e i quartieri: cosa ancora manca per sembrare veri**
- *Si vede e si fa:* un controllo qualità a tema: per ogni quartiere un elenco di cose da riscontrare (tapparelle e balconi continui a Casa Santa [30], portici e corti a Cappuccinelli, verande a Fontanelle Sud, strade non finite a Villa Rosina) con un confronto con foto di Commons.
- *La città:* sono scelte di aspetto, non di storia: nessun giudizio sulle persone dei quartieri; Cappuccinelli e Villa Rosina si raccontano come urbanistica (INA-Casa, lottizzazione) con rispetto.
- *Regole e dati:* nuovi profili in `Zones` per i quartieri (portici, corti, verande); misure da foto e da dati, «da verificare»; si aggiungono alla fase 14, non la sostituiscono.
- *Prova:* `QuartieriArchitetturaTest` (profili letti, misure plausibili).
- *Immagini e suoni:* pezzi nuovi (veranda, portico di Cappuccinelli, torrino della scala) in Blockbench.
- *Si appoggia a:* world, facciate, arredi, usi.

**[UL-38] I ponteggi, i restauri e le gru**
- *Si vede e si fa:* sui palazzi si montano ponteggi con telo stampato (generico), la gru in cima, operai con elmetto; qualche cantiere per ciclo; il giocatore può fare l'operaio edile o l'imprenditore con permesso di occupazione di suolo.
- *La città:* restauri veri (Colombaia, Purgatorio, la Venere); a fine lavori il portone si apre e compare una scheda nell'app Storia.
- *Regole e dati:* `CantiereEdile` (puro): edificio, fase, durata; occupazione del marciapiede che chiude un lato (UL-14).
- *Prova:* `CantiereEdileTest` (fasi, durata, occupazione).
- *Immagini e suoni:* ponteggio modulare e gru in Blockbench, betoniera; martello e sega.
- *Si appoggia a:* world, economy, civic, mestieri.

**[UL-39] Gli scivoli, gli ascensori e l'accessibilità**
- *Si vede e si fa:* gli scivoli per carrozzine agli attraversamenti (mancano oggi), gli ascensori nei palazzi grandi, un percorso senza gradini da A a B calcolato dal telefono; un volontario aiuta una persona con la carrozzina a salire.
- *La città:* chi ha difficoltà di movimento esiste tra i residenti e le battute lo mostrano senza pietismo; il Comune ha voci di bilancio per le barriere architettoniche.
- *Regole e dati:* `PercorsoAccessibile` (puro): sul grafo pedonale evita gradini e pendenze oltre l'8%; si mostra in `Orientarsi`.
- *Prova:* `PercorsoAccessibileTest` (percorso senza gradini, esistenza di alternative).
- *Immagini e suoni:* scivolo e ascensore (Blockbench), bip dell'ascensore.
- *Si appoggia a:* world (`StreetLevels`), phone (mappa), civic, residents.

### F. Mestieri per il giocatore e vita per i cittadini

**[UL-40] Il corriere**
- *Si vede e si fa:* il giocatore prende un furgone di fantasia e un elenco di pacchi, li consegna nelle vie, risolve i casi (nessuno in casa, vicino, giacenza); paga per pacco.
- *La città:* i clienti reagiscono (grazie, «mettilo sotto la porta», «sono al lavoro»); il traffico e la doppia fila contano.
- *Regole e dati:* `GiroCorrieri` (UL-9), con il giocatore al posto dell'NPC; pagamento a pacco con tetto giornaliero.
- *Prova:* `MestiereCorriereTest`.
- *Immagini e suoni:* il furgone, i pacchi, la scatola.
- *Si appoggia a:* vehicles, economy, residents.

**[UL-41] L'autista (autobus, navetta, taxi)**
- *Si vede e si fa:* guidare un autobus di linea con gli orari veri (azienda inventata «Trasporti Drepano» al posto della reale), il minibus «pollicino», il taxi con tassametro; fermate, porte, passeggeri che salgono; paga a corsa e puntualità.
- *La città:* l'autobus di fantasia rispecchia le linee reali con orari scritti; gli scioperi (già presenti) fermano il giocatore pure.
- *Regole e dati:* `TurnoAutista` (puro): turni su linee e orari di `Linee`; punti di puntualità.
- *Prova:* `TurnoAutistaTest`.
- *Immagini e suoni:* cabina dell'autobus con volante, bigliettatrice, il sibilo delle porte.
- *Si appoggia a:* vehicles, economy, personaggi.

**[UL-42] Il camionista del porto**
- *Si vede e si fa:* un viaggio dal capannone al traghetto con un carico, rispettando la ZTL e i mezzi pesanti vietati d'estate sul lungomare [26]; consegna a un negozio sull'isola con il salto di tempo (già c'è per le Egadi).
- *La città:* gli orari dei traghetti e la coda all'imbarco [13]; i camionisti di fantasia al bar del porto.
- *Regole e dati:* `TurnoCamion` (puro), tariffa a viaggio.
- *Prova:* `TurnoCamionTest`.
- *Immagini e suoni:* motrice, rimorchio, claxon pesante.
- *Si appoggia a:* vehicles, viaggi, economy.

**[UL-43] L'operaio stradale e il manutentore**
- *Si vede e si fa:* il giocatore entra in una squadra di cantiere (UL-19) o di manutenzione (buche UL-20, luci UL-33): sposta transenne, versa l'asfalto, rinnova un lampione; guadagna a ore e stima dalla città.
- *La città:* il caposquadra assegna il lavoro; i vicini commentano.
- *Regole e dati:* `TurnoCantiere` (puro) con gesti numerati.
- *Prova:* `TurnoCantiereTest`.
- *Immagini e suoni:* elmetto, pettorina, rullo e pala.
- *Si appoggia a:* civic, economy, mestieri.

**[UL-44] Il vigile urbano e l'ausiliario del traffico**
- *Si vede e si fa:* per i giocatori della Polizia Municipale: dirigere il traffico a un incrocio con la paletta, scrivere multe (UL-17), controllare i permessi della ZTL, aiutare a una processione o a un funerale.
- *La città:* i vigili NPC già presenti seguono turni; il giocatore ne prende il posto.
- *Regole e dati:* estende il ruolo esistente di Polizia Municipale; reputazione con la giustizia.
- *Prova:* `TurnoVigileTest`.
- *Immagini e suoni:* paletta, fischietto, blocchetto.
- *Si appoggia a:* justice, personaggi, vehicles.

**[UL-45] La giornata di un trapanese: tempi di una città che si muove**
- *Si vede e si fa:* una scheda nel Diario che mostra gli spostamenti di un cittadino scelto (a piedi, in autobus, in motorino), i tempi tra casa e lavoro, le ore di coda, le fermate, in base alle regole di UL-16 e delle linee; utile per capire la città.
- *La città:* i residenti hanno già routine; qui si rendono visibili.
- *Regole e dati:* `GiornataCittadino` (puro): ricostruisce da `Routine` e dalle regole di mobilità.
- *Prova:* `GiornataCittadinoTest`.
- *Immagini e suoni:* grafico a strisce in Python.
- *Si appoggia a:* residents, phone, vehicles.

**[UL-46] Il piano urbano del traffico come gioco di governo**
- *Si vede e si fa:* se il giocatore è assessore o consigliere (elezioni, studio civico), può proporre un pacchetto: estendere la ZTL, aggiungere una ciclabile, cambiare i sensi unici, un parcheggio di scambio con navetta; la città risponde con voci, code, commercianti, bilanci.
- *La città:* simulazione di aggregati: tempi medi, rumore, incassi dei negozi, stima del quartiere; le scelte non hanno un esito «giusto» unico.
- *Regole e dati:* `PianoTraffico` (puro) con un modello semplice a flussi per zona; si lega al bilancio e alle elezioni di un altro studio.
- *Prova:* `PianoTrafficoTest` (monotonie, bilancio).
- *Immagini e suoni:* cartelle del Comune, mappe di calore in Python.
- *Si appoggia a:* civic, economy, vehicles, factions (nessuna).

## 5. Rischi e tutele

- **Servizi reali sotto attacco.** Acqua, rifiuti e strade sono temi politici veri: nel gioco i disservizi hanno cause generiche e mai persone con nome; le istituzioni (Comune, Regione, Protezione civile, gestore) compaiono col loro nome solo in testi neutri, e le ditte che gestiscono il servizio sono inventate («Nettezza Drepano», «Acquedotto Drepano»); il gestore reale dei rifiuti nelle fonti non entra mai nel gioco.
- **Nessuna marca.** Furgoni, corrieri, armadietti, compagnie di traghetti e aeree, distributori, autoscuole: tutti inventati, senza colori riconoscibili; nessun nome reale di una ditta in contesto criminale: questo studio non ne contiene.
- **Mafia e rifiuti/appalti.** Il tema classico (rifiuti, cave, cantieri) si lega alle organizzazioni fittizie solo nelle inchieste già esistenti sugli appalti, mai con una ditta reale, mai con un paese reale; nessuna meccanica premia l'illegalità.
- **Prestazioni.** Più veicoli (camion, spazzatrici, furgoni) rischiano di superare il tetto di 40 veicoli; i nuovi mezzi si contano nel tetto esistente e compaiono solo vicino ai giocatori; i giri sono deterministici e si ricalcolano senza simulare fuori vista.
- **Realismo senza istruzioni.** I mestieri non danno istruzioni reali: nessuna procedura per aggirare un controllo ZTL, una multa o un contatore; le multe sono didascaliche.
- **Quartieri e dignità.** Cappuccinelli, Villa Rosina e Fontanelle Sud si raccontano come urbanistica, con le misure e le fonti: mai come «quartieri difficili» o legati a gruppi criminali.
- **Rispetto dei luoghi sacri e del lutto.** Cimitero e funerali non hanno battute né meccaniche di profitto; nessun rifiuto davanti alle chiese o ai cimiteri.
- **Dati ancora da verificare.** Gestore e calendari dei rifiuti, tariffe e orari della sosta e della ZTL, numero di rotatorie, tonnellate del porto, merci a Birgi, locker postali, importi del 2026: nel gioco restano di fantasia dichiarata finché non si verificano.
- **Costo di tempo.** Alcune voci chiedono modelli nuovi (compattatore, autobotte, spazzatrice, furgoni); si fanno in Blockbench una famiglia alla volta, con il collaudo del sistema già esistente per i veicoli.

## 6. Domande per il proprietario

1. **Realismo dei disservizi.** L'acqua a turni, le buche e le luci spente piacciono come tono di fondo (città reale), o preferisci tenerli rari ed eccezionali? Posso anche metterli in una sola opzione «vita quotidiana difficile» spenta di default.
2. **Calendari veri o di fantasia.** Quando troviamo il calendario vero dei rifiuti e degli orari della ZTL, preferisci usarli, anche se cambiano di anno in anno, o restare con un calendario nostro dichiarato?
3. **Carburante, guasti e patente.** Sono meccaniche da «simulazione di vita»: le vuoi come regole di base, o come opzioni che si accendono nella configurazione del server?
4. **Giocatore camionista, corriere, operatore ecologico.** Questi lavori sono ripetitivi: li vuoi come mestieri con paga e gradi, o solo come missioni occasionali?
5. **Pedaggio alla sosta.** Le strisce blu e le multe del vigile fanno perdere soldi al giocatore: le vuoi sempre attive, o con una «fascia di tolleranza» per i primi giorni?
6. **Priorità tra le voci.** Dei gruppi A (servizi), B (strade), C (porto e industria), D (luce e verde), E (architettura), F (mestieri), quali vuoi per primi?

## 7. Fase proposta per la roadmap

```markdown
## Fase 19 — Trapani che funziona: strade, servizi, logistica ⏳ (richiesta del 20 dicembre 2026; da [studi/URBANISTICA_LOGISTICA.md](studi/URBANISTICA_LOGISTICA.md) [UL])
Le cose di tutti i giorni che fanno una città vera: il camion dei rifiuti, l'acqua a turni, il furgone in doppia fila, il pacco che non trova nessuno, il cantiere che chiude mezza via, la ZTL del centro. Ditte, corrieri e mezzi sono inventati e senza marchi; le istituzioni hanno il loro nome vero e le persone sono inventate; i disservizi non hanno colpevoli con nome. Ogni voce ha una classe pura con il suo test; i dati reali ancora «da verificare» (calendari, tariffe, orari) restano di fantasia dichiarata.

**Servizi urbani**
⏳ Calendario della raccolta differenziata con cinque contenitori e giri del camion all'alba [UL-1, UL-2]; il sacco fuori orario e il cumulo abusivo con la segnalazione al Comune [UL-4]; il giocatore operatore ecologico per quattro ore all'alba con gli adesivi sui mastelli sbagliati [UL-3].
⏳ Turni dell'acqua per quartiere, serbatoio sul tetto con livello, cisterna di casa e autoclave, autobotte e coda alla fontanella, la crisi idrica come evento di ciclo con le fasi allerta, turni, rientro [UL-5, UL-6, UL-7, UL-8].
⏳ Luci che si guastano e squadra degli elettricisti, spazzatrice e divieti di sosta per la pulizia, potatura degli alberi, cimitero con orari e giorni speciali (rispetto assoluto, nessuna battuta) [UL-33, UL-34, UL-35, UL-32].

**Strade, traffico e sosta**
⏳ App «Viabilità» e ordinanze del Comune (chiusure, divieti per i mezzi pesanti d'estate sul lungomare) [UL-13, UL-14]; precedenze agli incroci senza semaforo e rotatorie (chiude il limite scritto in VEHICLES.md) [UL-15]; ore di punta e traffico scolastico [UL-16].
⏳ Doppia fila e multa del vigile, strisce blu con ausiliari e abbonamenti dei residenti, ZTL del centro con i permessi [UL-17, UL-18, UL-26]; cantieri stradali con sensi alternati, buche con segnalazione e rattoppo [UL-19, UL-20].
⏳ Carburante e distributori, patente e autoscuola, guasti e officine, tamponamenti con la constatazione amichevole, bici a noleggio sulla ciclabile del lungomare [UL-21, UL-22, UL-23, UL-24, UL-25].

**Logistica e posta**
⏳ Corrieri con ditte inventate e furgoni in doppia fila, armadietti dei ritiri, ufficio postale e postino, rifornimenti ai negozi del mattino [UL-9, UL-10, UL-11, UL-12].
⏳ Traffico del porto con camion e traghetti, asta del pesce all'alba, grossista di frutta, zona industriale di via Culcasi con i capannoni da affittare, Birgi come nodo di navette e taxi [UL-27, UL-28, UL-29, UL-30, UL-31].

**Architettura**
⏳ Percorso Liberty e Novecento nell'app Storia; i profili dei quartieri (portici di Cappuccinelli, verande di Fontanelle Sud, Casa Santa, Villa Rosina) come urbanistica rispettosa; ponteggi e restauri; scivoli e ascensori con il percorso senza gradini [UL-36, UL-37, UL-38, UL-39].

**Mestieri del giocatore e governo della mobilità**
⏳ Corriere, autista di autobus, navetta e taxi, camionista del porto, operaio stradale, vigile urbano come turni con gesti numerati e paga per grado [UL-40, UL-41, UL-42, UL-43, UL-44]; la giornata di un cittadino nel Diario [UL-45]; il piano urbano del traffico come gioco di governo per chi è eletto [UL-46].
```

## 8. Fonti (solo come fonti, nessun testo copiato)

1. https://comune.trapani.it/wp-content/uploads/2024/04/bando-di-gara.pdf
2. https://comune.trapani.it/wp-content/plugins/allegati-rev2/includes/download.php?id=6954
3. https://qds.it/rifiuti-legambiente-il-trapanese-al-top-nella-differenziata/
4. https://www.ilfattoquotidiano.it/2025/11/25/crisi-idrica-trapani-diga-garcia-notizie/8207376/
5. https://www.ilpost.it/2025/11/27/trapani-acqua/
6. https://www.lasicilia.it/news/cronaca/3008964/emergenza-idrica-a-trapani-si-passa-da-200-a-247-litri-di-acqua-al-secondo-ma-l-attenzione-resta-alta.html
7. https://www.lasicilia.it/news/cronaca/3010561/la-guerra-dellacqua-prosegue-a-san-giovannello-17-litri-chiesto-un-verbale-a-siciliacque.html
8. https://www.regione.sicilia.it/la-regione-informa/crisi-idrica-nel-trapanese-schifani-conclusa-grande-lavoro-squadra
9. https://www.lasicilia.it/news/cronaca/3040598/crisi-idrica-finita-per-i-trapanesi-e-una-provocazione-turni-lunghi-tariffe-alte-e-acqua-sporca.html
10. https://qds.it/strisce-blu-trapani-aumentano-tariffe-sosta/
11. https://qds.it/parcheggi-pagamento-trapani-si-cambia-ancora/
12. https://www.travel365.it/trapani-come-muoversi.htm
13. https://qds.it/boom-porti-sicilia-occidentale-tardino-al-qds-non-inseguiamo-solo-il-traffico-ecco-i-nostri-progetti/
14. https://qds.it/porto-trapani-2025-meta-crocieristica/
15. https://comune.trapani.it/wp-content/uploads/2025/11/DET_DETE_4288_2025.pdf
16. https://www.lasicilia.it/news/attualita/3004375/trapani-lavori-urgenti-al-mercato-ittico-due-giorni-di-chiusura-forzata.html
17. https://qds.it/paradosso-mercato-pesce-trapani/
18. https://comune.trapani.it/wp-content/uploads/2026/06/Avvsio-pubblico-spostamento-temporaneo-del-mercato-settimanale-del-giovedi-di-Fontanelle-Sud-1.pdf
19. https://comune.trapani.it/wp-content/uploads/2024/02/su-det-decs-t-61-2023.pdf e https://comune.trapani.it/wp-content/uploads/2024/04/avviso-7.pdf (ordinanze e avvisi del Comune sugli orari del cimitero; da riaprire per conferma)
20. https://www.lasicilia.it/news/economia/3019666/trapani-productive-network-via-culcasi-si-trasforma-in-un-distretto-produttivo-intelligente.html
21. https://www.blogsicilia.it/trapani/zona-industriale-di-trapani-lirsap-avvia-i-lavori-di-decespugliatura-e-raccolta-rifiuti-abbandonati/445218/
22. https://www.regione.sicilia.it/la-regione-informa/attivita-produttive-turano-sicilia-moto-macchina-zone-economiche-speciali
23. https://www.poste.it/punto-poste/rete-punto-poste
24. https://tgposte.poste.it/en/2022/07/06/punto-poste-lockers-and-pick-up-point-for-deliveries-and-e-commerce-returns/
25. https://comune.trapani.it/wp-content/plugins/allegati-rev2/includes/download.php?id=9475
26. https://comune.trapani.it/wp-content/uploads/2025/07/SU_DET_ORDS_T_51_2025.pdf
27. https://www.lasicilia.it/news/attualita/3006003/trapani-quattro-milioni-e-mezzo-per-rifare-quattro-strade-provinciali-principali.html
28. https://www.lasicilia.it/news/cronaca/3016354/trapani-birgi-vola-gennaio-2026-da-record-con-50-183-passeggeri.html
29. Studio interno docs/studi/TRAPANI.md (con le sue fonti)
30. Studio interno docs/studi/TRAPANI_FEDELTA_VISIVA.md (con le sue fonti)
31. https://www.lasicilia.it/news/attualita/3033869/trapani-in-cantiere-250-milioni-per-rete-idrica-scuole-mobilita-e-parchi-tutti-avviati-nel-2026.html (solo il titolo era leggibile)
