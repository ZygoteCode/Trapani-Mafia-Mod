# Vita civile: beni confiscati (v0.3.0)

La mod racconta le organizzazioni criminali solo come satira immaginaria; questa parte mostra invece la risposta della città, ispirata a ciò che in Italia avviene davvero con la **legge 109/1996** sul riutilizzo sociale dei beni confiscati alle mafie.

## Come funziona

1. Un giocatore delle forze dell'ordine chiude un'indagine arrestando il colpevole (vedi [JUSTICE.md](JUSTICE.md)). Se il colpevole è membro di una delle organizzazioni immaginarie, scatta il **sequestro** di un immobile riconducibile all'organizzazione (evento `TrapaniEvents.CULPRIT_ARRESTED`).
2. L'immobile è scelto da `ConfiscationPlanner` (coperto da `ConfiscationPlannerTest`): un negozio, un magazzino, un ufficio o un garage reale entro 260 blocchi dalla casa dell'arrestato, con una porta su strada e un indirizzo, mai una chiesa, una scuola, un monumento o un'abitazione, mai un immobile già confiscato.
3. Il giocatore riceve un messaggio della Procura; la Gazzetta della Falce pubblica la notizia del sequestro.
4. Le fasi vere (studio [studi/MAFIA_E_ANTIMAFIA.md](studi/MAFIA_E_ANTIMAFIA.md), sezione 3), un giorno di gioco ciascuna, ognuna con il suo cartello accanto alla porta (in italiano, uguale per tutti):
   - **sequestro**: sigilli e amministratore giudiziario, cartello rosso «SOTTO SEQUESTRO — Autorità giudiziaria»;
   - **confisca e bando del Comune**: «BENE CONFISCATO — Bando del Comune per il riuso sociale», e la notizia del bando sul telefono;
   - **lavori**: «LAVORI IN CORSO — riuso sociale: Doposcuola», con un'impalcatura dall'altro lato della porta;
   - **apertura** dopo **tre giorni**: l'impalcatura viene smontata e compare la **targa** «BENE CONFISCATO — restituito alla — collettività — Doposcuola»; tutti i giocatori leggono l'annuncio dell'assegnazione a un'associazione immaginaria (Associazione «Cortile Aperto», Cooperativa sociale «Saline Pulite», Doposcuola «I Picciriddi», Biblioteca popolare «Pagine di Mare», …).
5. **Il bando (v0.4.0).** Durante la fase di confisca il bando è aperto nell'app **Comune** del telefono: ogni giocatore può proporre un uso per ciascun immobile (doposcuola, biblioteca, centro giovanile, centro anziani, sportello antiracket, cooperativa; dalla v0.11.0 anche presidio della Polizia Municipale, palestra popolare e scuola calcio popolare con il campetto: il campo più vicino entro trecento blocchi, senza case sopra, riceve due porte da calcetto e le righe bianche, `Campetti`), una volta sola, e riceve +2 di reputazione cittadina e il ringraziamento del Comune. All'inizio dei lavori il bando si chiude: vince l'uso più proposto; a parità vince il bisogno del quartiere se è tra i più votati, altrimenti il primo in ordine alfabetico; chi ha partecipato riceve l'esito. Senza proposte decide il quartiere, come sotto.
6. L'uso, se nessuno propone, lo sceglie il **bando secondo i bisogni del quartiere** (`ConfiscationPlanner.useFor`, coperto dai test): si confronta il censimento entro 200 blocchi con quello di tutta la città e vince la fascia d'età più presente del solito (bambini di 6-13 anni: **doposcuola**; ragazzi di 14-19 anni: **centro giovanile**; ultrasessantacinquenni: **centro diurno per anziani**, come la palazzina confiscata di Trapani finanziata nel 2026); se nessuna spicca e intorno ci sono almeno 15 negozi e bar, uno **sportello antiracket**; altrimenti una **biblioteca di quartiere** o il laboratorio di una **cooperativa sociale**.
7. Di giorno (9–19), mentre un giocatore è vicino, due **volontari** (residenti del censimento, mai membri delle organizzazioni né agenti) lavorano davanti all'immobile e parlano del quartiere che si riprende i suoi spazi (battute `bene_confiscato`, in siciliano con sottotitoli).
8. Parlando con un volontario si può **dare una mano** («Posso dare una mano con il doposcuola?»), una volta al giorno: reputazione cittadina +3, simpatia del volontario, ringraziamento dell'associazione sul telefono. Nessun compenso in denaro: è volontariato.

9. **Le stanze cambiano (v0.11.0).** All'apertura il piano terra viene tagliato e arredato per il suo uso, come se il generatore lo avesse fatto così dall'inizio (`House.turned`, `Restituiti`): doposcuola, biblioteca, centro giovanile, centro anziani, sportello antiracket, cooperativa (`Trade`, `Shops`). Fronti, porte e scale restano quelli; cambiano solo le celle ancora com'erano, così ciò che un giocatore ha costruito lì resta. Si fa una volta sola, quando un giocatore è a meno di 90 blocchi e i chunk sono caricati; quali sono già fatti è salvato con il mondo (`trapani_mafia:restituiti`).
10. **Chi ci va** (`CasaComune`): due del quartiere se ne occupano (un pensionato, uno studente, chi cercava lavoro), e i vicini dell'età giusta entro 420 blocchi vengono nelle ore di apertura: i bambini ogni pomeriggio di scuola, gli altri due giorni su tre. Nella cooperativa si comprano i prodotti delle terre confiscate.

| Uso | Orari | Chi ci va |
|---|---|---|
| doposcuola | lun-ven 15:30-18:30, in periodo di scuola | 6-13 anni, fino a 10 |
| biblioteca | lun-sab 9-12:45, lun-ven 16-19:20 | 14-80 anni, fino a 7 |
| centro giovanile | ogni giorno 16:15-20:20 | 14-22 anni, fino a 9 |
| centro anziani | ogni giorno 9-12 e 16-19:10 | dai 65 anni, fino a 10 |
| sportello antiracket | lun-ven 9-13 e 16-19 | chi ha bisogno, 2 |
| cooperativa | lun-sab 8:30-13 e 16-19:30 | chi compra, 3 |
| Sala dei ragazzi, archi di legno e compiti (solo dalla storia di [ARMI.md](ARMI.md), mai da un bando) | lun-ven 15:48-18:48 | 10-17 anni, fino a 8 |

Admin e autotest: `/trapani confisca` sequestra e assegna subito un immobile vicino al giocatore; `/trapani confisca fasi` lo sequestra e lo fa passare per tutte le fasi, un giorno di gioco ciascuna.

**La targa.** Finché il bene è sequestrato, messo a bando o in lavori, accanto alla porta c'è il cartello della fase. Quando apre, il cartello lascia il posto a una targa di marmo in cornice d'ottone sul muro, all'altezza degli occhi (`CivicFeature.placePlaque`): «BENE CONFISCATO, restituito alla collettività», l'uso scelto, «legge 109 del 1996», quella delle firme raccolte da Libera per il riuso sociale.

## Quale edificio

Il bene confiscato è un magazzino, un negozio o un ufficio con almeno 75 metri quadrati a piano terra (v0.11.0: deve poterci stare della gente), vicino alla casa dell'affiliato immaginario, con una porta su strada, mai un monumento, una chiesa, una scuola o una casa, e (dalla v0.8.0) **mai un edificio che contiene un'attività o un ufficio con un nome reale**: le insegne e il riquadro del luogo mostrerebbero un'attività vera come bene di un'organizzazione.

## Senza progetti, l'abbandono (v0.8.0)
**Fino a cinque bandi** (25 dicembre 2026): un bene che nessuno chiede ha un altro bando ogni quattro giorni, fino al quinto; poi diventa un presidio della Polizia Municipale. Tra gli usi c'è la **casa rifugio**, per chi ha dovuto lasciare la sua: niente targa, niente segno sulla mappa, nessun volontario alla porta, e nell'app solo «Indirizzo riservato».


Il bando per il riuso si chiude quando arriva almeno una proposta. Se il giorno dei lavori non c'è nessun progetto, il bando resta aperto; dopo tre giorni il bene è **in abbandono**: cartello «BENE CONFISCATO / in abbandono: / nessun progetto / al bando», ragnatele ai lati della porta, una notizia sulla Gazzetta della Falce. Nell'app «Comune» resta tra i bandi aperti, con l'avviso. Una proposta tardiva fa ripartire tutto: i lavori cominciano il giorno dopo e il bene apre quello successivo. Nella realtà molti beni destinati restano inutilizzati per anni (studio [MAFIA_E_ANTIMAFIA.md](studi/MAFIA_E_ANTIMAFIA.md), idea 2).

## Commercio libero: il comitato dei negozi che non pagano (v0.5.0)
**In tutta la provincia** (`provincia/Anticorpi`, 25 dicembre 2026): ogni comune ha il suo conto dei negozi liberi e delle denunce dell'ultimo anno, che crescono quando qualcuno denuncia o dà una mano nei posti giusti. L'app «Anticorpi» li somma, ha un termometro e porta in quei posti. Nel tardo pomeriggio qualcuno di uno dei quattro gruppi immaginari (`Affiliati`: chi, dipende dalla persona e mai dal paese) passa in una bottega «per salutare»: si vede che cosa gli rispondono, e lo si può raccontare alla stazione più vicina.


Ispirato al consumo critico delle campagne antiracket (studio [studi/MAFIA_E_ANTIMAFIA.md](studi/MAFIA_E_ANTIMAFIA.md), idee 6-8; il comitato e lo slogan del gioco sono di fantasia):

- In ogni mondo nuovo il **comitato di quartiere** parte con tre negozi del centro storico, vicino al Corso, con qualcuno dietro il banco (`Committee`).
- Ogni negozio del comitato espone accanto alla porta, ad altezza d'occhio, una **vetrofania** verde: «NEGOZIO LIBERO — qui non si paga — il pizzo — Comitato». Compare quando un giocatore passa a meno di 48 blocchi.
- Le organizzazioni lo sanno: un negozio del comitato **rifiuta sempre la busta** (vedi [FACTIONS.md](FACTIONS.md)).
- Un commerciante che rifiuta la busta e denuncia porta il suo negozio nel comitato; la via risponde con le **lenzuola bianche ai balconi** (sotto) e, per solidarietà, aderisce anche il negozio più vicino.
- **Comprare nei negozi liberi** sostiene il comitato: ogni acquisto conta una volta al giorno per giocatore e negozio e dà un punto di reputazione cittadina. Alle soglie di 4, 10, 18, 28, 40, 55 e 75 acquisti (poi ogni 25) aderisce il negozio più vicino che non c'è ancora: il comitato ringrazia con un messaggio e la Gazzetta della Falce ne parla. È l'effetto soglia: più clienti, più coraggio.
- L'app **Comune** elenca i negozi liberi e il sostegno raccolto; dopo averla aperta, i negozi compaiono in verde sulla mappa del telefono.

## Lenzuola ai balconi (v0.5.0)

Dopo un tentativo di estorsione denunciato, nella via del negozio compaiono lenzuola bianche appese alle ringhiere di otto balconi, i più vicini (stendardi bianchi che pendono dal balcone), come le lenzuola ai balconi di Palermo dopo le stragi del 1992. I giocatori vicini leggono un messaggio; tre giorni di gioco dopo le lenzuola vengono tolte.

## Accompagnare chi denuncia (v0.7.0)

Chi rifiuta la busta e denuncia non deve restare solo (studio [MAFIA_E_ANTIMAFIA.md](studi/MAFIA_E_ANTIMAFIA.md), idea 8: nel Trapanese le denunce restano rare e chi denuncia rischia di perdere i clienti). Un'associazione antiracket di fantasia, **«Spalla a Spalla»**, apre un caso (`Antiracket`):
- scrive al telefono di tutti i giocatori: un'attività (tipo e via, mai il nome) ha denunciato; l'udienza è tre giorni dopo, al Palazzo di Giustizia più vicino;
- **sostegno**: l'associazione conta 1; ogni giocatore aggiunge 1 al giorno facendo la spesa lì e 1 al giorno parlando con chi ha denunciato («La città è con te», +2 di simpatia);
- **il giorno dell'udienza** (dalle 8 alle 13) chi ha denunciato aspetta davanti alla porta del negozio quando un giocatore è vicino, e il dialogo offre l'accompagnamento: chi ha denunciato segue il giocatore e, arrivati a 8 blocchi dalla porta del Palazzo di Giustizia, dice una battuta e la denuncia è **confermata**;
- alle 13 dell'udienza, senza accompagnamento: con almeno 3 di sostegno la denuncia è confermata (l'associazione accompagna), altrimenti è **ritirata** e il negozio lascia il comitato (la vetrofania viene tolta);
- conferma: +10 di simpatia e +3 di reputazione civica a chi ha aiutato; la Gazzetta della Falce racconta l'esito senza nomi.

Quando nasce un caso: dal secondo ciclo di un mondo, il giorno 10 di ogni ciclo dalle 9, le organizzazioni provano con un negozio che non fa parte del comitato e il titolare denuncia (lenzuola ai balconi, il negozio entra nel comitato, il caso si apre). Una richiesta di pizzo fatta da un giocatore apre il caso solo se c'è almeno un altro giocatore online: in una partita da soli, chi chiede la busta non riceve l'appello. `/trapani denuncia` (operatori) fa accadere subito il tentativo.

## Adesivi all'alba (v0.8.0)

Una volta in ogni mondo (dal secondo ciclo, all'alba del giorno 21; `/trapani adesivi` per gli operatori) la città si sveglia con **adesivi listati a lutto**: cartellini chiari con una cornice nera e uno slogan originale («La dignità non ha prezzo», «Chi paga compra paura», «Noi non paghiamo»), come gli adesivi apparsi a Palermo nel giugno 2004 (studio [MAFIA_E_ANTIMAFIA.md](studi/MAFIA_E_ANTIMAFIA.md), idea 7; lo slogan storico non viene copiato).
- Per cinque giorni il giro del comitato ne attacca fino a 8 alla volta sui muri vicino a ogni giocatore (al massimo 400 in città, ad almeno 4 blocchi l'uno dall'altro), solo su edifici comuni: mai su chiese, monumenti, rovine, castelli e torri. Dopo cinque giorni vengono tolti, via per via, quando passa un giocatore.
- Due negozi vicini al comitato aderiscono; il comitato scrive al telefono di tutti; la Gazzetta della Falce ne parla il giorno stesso e il giorno dopo; i cittadini ne parlano nelle chiacchiere (`TalkOfTheTown`, argomento `adesivi`).
- I negozianti del comitato danno un rotolo di 16 adesivi al giorno; il giocatore ne attacca uno con il tasto usa su un muro libero all'altezza degli occhi (un punto di reputazione civica ogni quattro).

## Presidi pubblici (v0.11.0)

Quando il bene sta in un quartiere a più di 900 blocchi da ogni caserma e ha intorno almeno quaranta abitanti (200 blocchi), il Comune lo destina a **presidio della Polizia Municipale**: due vigili dentro dalle 8 alle 20, la targa «Presidio della Polizia Municipale», e nel raggio di 300 blocchi le pattuglie passano il doppio delle volte (`Presidi.near`, letto dalle pattuglie della giustizia). Il presidio si può anche proporre al bando dall'app «Comune».

## Il campo di volontariato (v0.11.0)

La tenuta confiscata è il **grande uliveto a est della città** (il frutteto più grande della mappa), affidato alla cooperativa immaginaria **«Terra Ritrovata»**. Nei giorni 12 e 13 del ciclo (giugno, il grano) e 23 e 24 (novembre, le olive) ci lavorano i ragazzi della città, uno su venti tra chi studia o cerca lavoro dai 18 ai 32 anni, guidati da chi della cooperativa ha più esperienza; c'è la tenda con il tavolo lungo, le cassette e la bacheca. Chiedendo a uno di loro «Posso dare una mano con la raccolta?» il giocatore lavora con loro: due minuti nell'uliveto nelle ore di lavoro (7:48–12:36, 16–19) e il turno è finito. Il premio è solo relazionale: simpatia di chi gli era accanto, che lo ricorda, reputazione cittadina, il grazie della cooperativa. Mai denaro (`Campo`).

Dalla v0.11.0 la tenuta si lavora anche negli altri giorni (`Terre`): qualche socio della cooperativa (disoccupati fuori dalle organizzazioni, sempre gli stessi) è nell'uliveto la mattina dei giorni feriali, dalle 7 alle 12:30, con le cassette e il tavolo con l'acqua. Chi chiede a uno di loro diventa **socio lavoratore** (il flag `socio_terra`): ogni mattina passata nella tenuta in quelle ore è un turno, con il lavoro della stagione (potatura, orto, mietitura, orto d'estate, vendemmia, olive), e a fine turno la **paga sociale di € 35**, uguale per tutti, va sul conto con la cooperativa come controparte. Chi sta con un'organizzazione non è preso, e se ci entra dopo non è più pagato; nei giorni del campo la mattina si regala.

## L'impresa confiscata che resiste (v0.11.0)

La **Calcestruzzi Falce Nuova** è inventata, come l'organizzazione a cui è stata confiscata; sta in un lotto industriale della mappa senza nome e senza attività, sulla Strada Mazara-Erice (`FalceNuova`, monumento `Calcestruzzi`): cortile di polvere grigia dietro la recinzione, tre silos del cemento sulle zampe, la torre di betonaggio con lo scivolo sopra la corsia dei camion, il nastro che sale dai box di ghiaia, sabbia, pietrisco e calcinacci, l'ufficio con la targa accanto alla porta. Ci lavorano cinque operai e muratori della città, dal lunedì al sabato dalle 7 alle 15:30, anche quando non c'è niente da fare.

Sotto l'amministratore giudiziario l'impianto perde gli ordini per un **boicottaggio silenzioso**. Per reggere servono **cinque ordini a ciclo**:
- i **carichi** comprati dai giocatori all'ufficio (€ 90, uno al giorno per giocatore: 16 blocchi di cemento a vista);
- i **muratori** della città che il giocatore convince a rifornirsi lì («Per i tuoi cantieri, perché non prendi il calcestruzzo alla Falce Nuova?»): chi ha simpatia almeno 25 accetta, chi ha paura ci pensa; ognuno conta a ogni ciclo;
- il **Comune**, quando il comitato del commercio libero ha almeno 20 sostegni.

Alla fine di un ciclo con cinque ordini gli ex dipendenti fondano la **Cooperativa Falce Nuova**: l'impianto passa al riciclo degli inerti da demolizione (il carico costa € 60: ghiaia e pietrame di recupero), la targa cambia, la Gazzetta della Falce lo racconta. Un ciclo che non regge è raccontato anche lui, e il boicottaggio continua. Al giocatore nessun premio in denaro (`Impresa`).

## Radio Tramontana (v0.11.0)

La radio di quartiere del gioco, inventata (sul modello delle radio libere che facevano cronaca e satira sui capi), ha uno studio al piano terra di una casa della città nuova (`OurPlaces`). Due giovani conduttori sono in onda ogni sera dalle 18 alle 20; chi passa davanti alla porta sente pezzi del programma. Il giocatore può andare in onda una volta al giorno: la satira colpisce l'organizzazione del quartiere (i capi sono inventati, piccoli e ridicoli) ed è sempre seguita da una **contro-voce** (il comitato, lo sportello antiracket, il doposcuola). Ogni giorno in onda nell'ultima settimana rende i commercianti più coraggiosi: il 6% in più rifiuta la busta, fino al 30% (`Coraggio`). Dal secondo giorno della settimana c'è un rischio: una scritta sulla saracinesca, o l'antenna danneggiata (due giorni senza programma, finché una colletta da € 40 non la ripara). Mai violenza mostrata (`Radio`).

## I ragazzi: la scuola che fa memoria, il reclutamento (v0.11.0)

**Reclutamento.** Le organizzazioni partono con dieci membri ciascuna; gli arresti le assottigliano. Al giorno 20 di ogni ciclo, la sera, ognuna con meno di dieci membri cerca un ragazzo o una ragazza tra i 18 e i 24 anni, senza lavoro o di scuola, nel suo distretto. Il rischio di un quartiere viene dal lavoro che c'è (meno lavoro, più rischio: Cappuccinelli e Fontanelle Sud in testa) e scende di 12 punti per ogni **servizio per i ragazzi**: doposcuola, biblioteca o centro giovanile in un bene confiscato aperto, palestre e centri sportivi della mappa. Chi ha fatto il progetto della memoria conta un quinto; chi l'ha fatto con un giocatore, niente. L'app «Comune» mostra, quartiere per quartiere, il rischio (alto, medio, basso) e i servizi; il giornale racconta i reclutamenti con la voce del parroco (`Giovani`).

**La scuola che fa memoria.** Al giorno 8 del ciclo, nei giorni di scuola, dalle 9:30 alle 12:30, una quinta del liceo (dodici studenti tra i 17 e i 19 anni, quelli del quartiere per primi) va con l'insegnante al primo bene confiscato aperto, o allo sportello antiracket se non ce n'è ancora: semicerchio davanti alla porta, appunti, interviste. Chiedendo all'insegnante «Posso raccontare ai ragazzi cos'era questo posto?» il giocatore racconta, e quei ragazzi non saranno mai reclutati; senza di lui il progetto conta lo stesso, ma meno.

## Il prezzo dell'appalto, lo scioglimento, l'interdittiva (v0.11.0)

Ogni appalto vinto con la busta (la missione «appalto» delle organizzazioni) costa alla città **dopo**: tre giorni dopo, se è un giorno feriale, Via Fardella è di nuovo in cantiere («l'asfalto rifatto da poco si è già sbriciolato»); sei giorni dopo il tetto della scuola perde e le lezioni sono sospese, con i ragazzi in giro per la città. La **Prefettura** riceve le prove: la terza puntata di un'inchiesta, un sequestro di beni. Con almeno una prova e due appalti truccati manda la **commissione d'accesso** per una settimana; poi il Consiglio dei ministri **scioglie il Comune**: per due cicli governa una commissione straordinaria, niente concerti né mostre, le pratiche dei beni confiscati vanno avanti solo un giorno su due, l'app «Comune» lo dice in cima; poi si torna a votare. La ditta nominata in un'inchiesta riceve l'**interdittiva antimafia** per due cicli: nessun funzionario accetta più la busta per la sua organizzazione, e i giocatori che ne fanno parte incassano il 40% in meno dalle loro attività, finché non cambiano compagnia (`Comune`, `Prefettura`).

## Targhe civiche (v0.11.0)

Il consiglio comunale intitola un luogo a una **persona immaginaria** che ha resistito, quando la città fa qualcosa degno di lei; la targa di marmo va sul muro accanto alla porta, all'altezza degli occhi, con il nome, il mestiere, gli anni e quello che fece (`Targhe`):
- **Largo Nunzia Maltese**, tabaccaia, «disse no alla busta»: alla prima denuncia confermata in tribunale, accanto allo sportello antiracket;
- **Piazzetta Salvo Barbera**, operaio, «non lasciò la sua impresa»: quando nasce la cooperativa della Falce Nuova, accanto alla porta dell'ufficio;
- **Largo Ignazio Sammartano**, impiegato comunale, «non firmò»: quando un funzionario rifiuta la busta di un appalto (o il giocatore rinuncia a consegnarla), accanto al municipio.

Le vittime reali restano nell'app Memoria, fuori dal gioco, con le fonti.

## Il programma di protezione (v0.11.0)

Un commerciante su tre che **conferma la denuncia** in tribunale parte la mattina dopo con tutta la famiglia, con il programma di protezione: per un ciclo intero non è in città, il suo numero «non è raggiungibile», la bottega resta chiusa, il giornale lo racconta. Un ciclo dopo torna, e l'associazione chiede a tutti di andare a salutarlo. Nessun premio per il giocatore: è il prezzo che paga chi ha testimoniato (`Protezione`, `Assenti`).

## Scelte di rappresentazione

- Le vittime e la comunità stanno al centro, non chi commetteva i reati; le organizzazioni restano immaginarie e i loro membri non diventano personaggi da ammirare.
- I tempi reali (anni tra sequestro, confisca definitiva, bando, lavori e apertura) sono compressi in tre giorni di gioco: è dichiarato qui e nel messaggio della Procura.
- Le battute dei volontari sono segnate «da verificare» finché non le rivede un parlante trapanese.
- L'associazione antiracket e il suo nome sono inventati; la conferma e il ritiro della denuncia sono entrambi possibili, senza premi in denaro.

## Da fare

 scelte dei commercianti che non pagano (consumo critico), effetti sul quartiere (meno paura, più attività) misurati nel tempo. La giornata del 21 marzo c'è dalla v0.3.0 (vedi [EVENTS.md](EVENTS.md)).

## La white list e la relazione della DIA (v0.11.0, fase 13)

**White list** (`WhiteList`): parlando con un funzionario della Prefettura (il ruolo di `justice/Ruoli`) chi ha un'attività commerciale può chiedere l'iscrizione dell'impresa nella white list. È negata a chi appartiene a un'organizzazione o ha condanne; chi entra guadagna un decimo in più dagli incassi giornalieri (i lavori pubblici), finché resta fuori dalle organizzazioni (flag `white_list` del profilo, letto da `RealEstateService`).

**Relazione della DIA** (`RelazioneDia`): ogni quattordici giorni (giorno 6 della quindicina) alle 10 la Direzione investigativa antimafia scrive a tutti i giocatori la relazione periodica con i numeri del mondo: quante persone contano ancora le organizzazioni e in quanti gruppi, quanti beni confiscati sono aperti alla città, quante denunce di estorsione sono state confermate in tribunale; la Gazzetta le dà una pagina.

## Il Fondo antiusura (v0.11.0, fase 16)

Quando un giocatore non riesce a pagare l'affitto o la rata del mutuo (`RealEstateService`, gancio `core/Antiusura`), prima ancora dello sfratto il Fondo antiusura dell'associazione gli offre € 600 senza interessi, con un clic («[Chiedi il prestito del Fondo]», `/trapani fondo`). Il prestito arriva sul conto; il debito sta nel profilo (`fondo:<centesimi>`) e ogni mattina dopo le 8, se il giocatore ha almeno il doppio della rata, se ne restituiscono € 30, finché è chiuso. Un prestito alla volta.

Dalla fase 25 chi è rimasto indietro può ricevere anche l'altra telefonata, quella sbagliata: la trappola e la via d'uscita sono in [TERRA.md](TERRA.md) (`provincia/usura`).

## La paura della vittima e la denuncia ritardata (v0.11.0, fase 16)

Quando un giocatore chiede la busta a un negoziante e c'è qualcun altro in città, la denuncia non parte più subito (`Paura`): la paura tiene il negoziante zitto per tre giorni, due se la radio di quartiere ha reso la città più coraggiosa (almeno 10 centesimi di coraggio) o se la bottega è già nel comitato, uno con entrambe. Un altro giocatore che entra e gli dice «Lei non è solo: l'associazione e la città sono con lei» lo fa denunciare subito (e guadagna la sua fiducia); poi il caso segue la strada di sempre (`Antiracket.open`). I tentativi delle organizzazioni per conto loro restano denunciati subito, come prima.

## Il bilancio trasparente (v0.11.0, fase 16)

L'app Comune mostra a tutti «Il bilancio del mese» (`Bilancio`), in scala di gioco e ricavato dal mondo com'è: entrate dai tributi locali (€ 9 per adulto), dai trasferimenti della Regione (€ 25.000) e dai risarcimenti pagati dai condannati come parte civile (dall'avvio del server); uscite per le diciassette linee di autobus, i beni confiscati aperti alla città (€ 1.200 l'uno), le feste e processioni del mese (€ 4.000 l'una), scuole e mense, manutenzione e, quando il Comune è sciolto, la gestione della commissione straordinaria. In fondo il saldo, in verde o in rosso.

## La raccolta differenziata (v0.11.0, fase 19)

`RifiutiCalendario` (puro) legge `data/trapani_mafia/servizi/rifiuti.json`: per ogni quartiere la frazione da mettere fuori la sera di ogni giorno della settimana (umido marrone, plastica e metalli giallo, carta azzurro, vetro verde, secco grigio), la domenica niente, il festivo saltato e recuperato il giorno dopo; il centro storico e la Xitta ritirano la sera stessa tra le 21 e le 23, gli altri all'alba dalle 5 alle 9. È un calendario di fantasia dichiarato: quello vero del Comune resta da verificare.

`Rifiuti`: alle 20 il telefono di ogni giocatore dice quale mastello esce stasera nel quartiere di casa (la casa della famiglia, o dove si è); la sera, davanti ai portoni entro 40 blocchi dai giocatori, escono i mastelli d'arredo del colore della frazione (all'aperto, su terreno solido, mai davanti alla porta), una sedicina alla volta. Nelle ore del ritiro, se un giocatore è vicino, `plan` calcola un giro con `RouteFinder.drive` da una via fuori vista, mastello dopo mastello (il più vicino prima, quelli della stessa via in una fermata sola), e il compattatore (`CompattatoreEntity`, `tools/gen_compattatore.py`, MCP di Blockbench) lo percorre a passo d'uomo, si ferma, alza il sollevatore e svuota; i mastelli che nessuno ha visto ritirare spariscono alla fine dell'orario. Prove: `RifiutiCalendarioTest`, `RifiutiGiroTest`. Anteprima: `tools/preview_rifiuti.py`.

### Il cumulo abusivo (v0.11.0, fase 19 [UL-4])

`Cumuli`: il giorno 5 e il giorno 19 del ciclo `spot` sceglie un punto di strada in un quartiere di periferia (Fontanelle, Villa Rosina, Contrade, Sant'Alberto, Fontanelle Sud, Cappuccinelli), vicino a una casa ma non davanti a un portone, a più di 40 blocchi da una chiesa; lo stesso punto per lo stesso giorno. Il cumulo cresce mentre il giocatore è vicino: un sacco al giorno fino a cinque (`bags`), gli ingombranti (materasso, frigorifero, sedia rotta) con due sacchi accanto, dal secondo giorno il cartello della Polizia Municipale, i versi dei gabbiani ogni tanto. Al vigile si può dire «Ci sono sacchi abbandonati in via …»: la squadra li porta via il giorno dopo, gli ingombranti dopo tre giorni (`gone`); +2 di reputazione in città. Chi raccoglie i sacchi a mano li toglie dal cumulo e ha +1, cinque volte al giorno. Dopo sette giorni il Comune pulisce comunque. Pezzi: `tools/gen_cumuli.py` nel MCP di Blockbench. Prove: `CumuliTest`. Anteprima: `tools/preview_cumuli.py` (i pezzi messi come blocchi veri in una copia della strada esportata).

### L'operatore ecologico e i vicini distratti (v0.11.0, fase 19 [UL-3])

`OperatoreEcologico`: durante un giro del compattatore un clic sul camion e il capo squadra prende il giocatore; la prima volta con i «Guanti da lavoro n. 1» (oggetto `guanti_lavoro`, icona e modello in mano dal MCP di Blockbench). Il turno è come quelli dei mestieri a bottega: quattro ore di gioco passate entro 24 blocchi dal camion (`SHIFT`), all'alba, o al massimo due la sera nel centro storico; ogni mastello giusto svuotato a mano (`Rifiuti.byHand`) e ogni adesivo giallo su un mastello sbagliato (`Rifiuti.sticker`) valgono tre minuti (`GESTURE`). Un turno al giorno; la paga è a ore, per quarti d'ora, secondo il grado (4,50, 6 e 8 euro l'ora), con +1 di stima del quartiere; un turno da almeno due ore conta per il grado: dopo cinque la pettorina ad alta visibilità arancione («Pettorina ad alta visibilità n. 2», un pettorale di cuoio tinto) e il grado di operatore esperto, dopo quindici quello di capo squadra.

Un vicino su venti è distratto (`Rifiuti.distratto`, sempre lo stesso in un giorno) e mette fuori il mastello della frazione dopo quella giusta. Il camion si ferma anche lì: la squadra lo lascia con l'adesivo (pezzi `mastello_adesivo_<colore>`, `tools/gen_operatore.py`) e il capo squadra dice due parole al portone, in tre varianti, a chi è vicino. A fine orario il vicino lo riprende due volte su tre; altrimenti resta fuori fino alla sera dopo. A ogni fermata suona il bip della retromarcia (`retromarcia`, sintetizzato in `tools/gen_suoni.py`). Prove: `MestiereRifiutiTest`. Anteprima: `tools/preview_operatore.py`.

## L'acqua a turni (v0.11.0, fase 19 [UL-5, UL-6, UL-8])

`TurniIdrici` (puro) legge `data/trapani_mafia/servizi/acqua.json`, di fantasia dichiarata sul modello dell'autunno 2025. Il calendario del gioco è compresso (un ciclo è un anno), quindi la crisi viene ogni due cicli, a fine estate (dal giorno 18 dei cicli dispari), e dura otto giorni: due di allerta, in cui l'acqua c'è ma va risparmiata; quattro di turni, a giorni alterni dalle 6 alle 22, prima il gruppo A (centro storico, San Pietro, Borgo, Xitta, Cappuccinelli, Lungomare) poi il gruppo B (la città nuova), mai più di 32 ore senz'acqua; due di rientro, dalle 5 a mezzanotte. Fuori dalla crisi l'acqua c'è sempre.

`CisternaCasa` (puro): una cisterna ha la capacità del serbatoio più grande vicino alla porta (300 litri nei condomini vecchi senza serbatoio, 500 il serbatoio di serie sui tetti e quello piccolo, 1000 il medio, 2000 il grande). Si riempie dalla rete quando il quartiere ha l'acqua (150 litri l'ora, il doppio con l'autoclave) e si svuota con chi ci vive: 8 litri l'ora a persona, 5 quando si risparmia.

`Acqua` collega tutto. Il telefono («Comune · Servizio idrico») annuncia l'allerta, la sera prima di ogni giorno dei turni dice se domani nel quartiere di casa c'è l'acqua, e annuncia il rientro. La Gazzetta ha tre titoli. Ora per ora si aggiorna la cisterna della casa di famiglia di ogni giocatore (attaccamento `acqua`); quando è quasi vuota scrive la madre. `Acqua.tap` serve a `usi`: lavabo, lavello e distributore danno acqua se la rete c'è, o se a casa la cisterna ne ha; altrimenti il rubinetto sputa aria, con il fischio dei tubi (`fischio_tubi`, sintetizzato in `tools/gen_suoni.py`) e l'ora in cui torna l'acqua. Durante la crisi chiunque risponde a «Com'è con l'acqua?» secondo la fase e il proprio quartiere; chi lavora in un bar lava le tazzine con l'acqua delle bottiglie. Alla ferramenta si comprano serbatoi da 500, 1000 e 2000 litri e l'autoclave con il manometro (`tools/gen_serbatoi.py`, MCP di Blockbench; prezzi indicativi). Prove: `TurniIdriciTest`, `CisternaCasaTest`. Anteprima: `tools/preview_acqua.py`.

### L'autobotte e la fila (v0.11.0, fase 19 [UL-7])

`Autobotte`: nei giorni dei turni (`session`: dalle 9 alle 12 e dalle 16 alle 19, da `acqua.json`) l'autobotte della Protezione civile (`AutobotteEntity`, `tools/gen_autobotte.py` nel MCP di Blockbench: cabina blu, cisterna bianca con «PROTEZIONE CIVILE» sui due lati, lampeggiante ambra, la valvola e il tubo da cui scende l'acqua) sta sulla via accanto a una piazza di un quartiere che quel giorno è senz'acqua, la più vicina alla casa di famiglia di un giocatore (`square`). Alle 8 il telefono dice dove sta e gli orari. I vicini di quel quartiere vengono a turno (`queue`: adulti, sempre gli stessi, quanti ne consentono sei minuti a testa): con l'attività `ACQUA` portano la tanica al fianco, aspettano il loro posto sul marciapiede dietro la valvola (`slot`: nell'ordine di arrivo, mai più di otto in fila) e tornano a casa con 20 litri, mai di più (`litres`). Il giocatore clicca l'autobotte e prende una tanica al giorno (`tanica_acqua`, icona e modello in mano dal MCP di Blockbench); usata vicino alla casa di famiglia, i 20 litri vanno nel serbatoio. A un'anziana della fila (dai 72 anni) si può dire «Gliela porto io la tanica fino a casa»: arrivati alla sua porta, +2 di fiducia e un ricordo, +1 di stima in città, mai soldi. Una volta a turno due vicini della fila litigano per il posto e il volontario li calma: tre righe per chi è vicino. Prove: `AutobotteTest`. Anteprima: `tools/preview_autobotte.py`.

## La luce che si guasta (v0.11.0, fase 19 [UL-33])

I lampioni (`lampione_storico`, `lampione_moderno`, `lampione_grande`) hanno ora la proprietà `lit` (`MultiArredoBlock.lamp`, `setLit`): da spenti non fanno luce. Le chiavi dei loro blockstate non nominano `lit`, quindi valgono per entrambi gli stati, e i lampioni dei mondi già salvati restano accesi. `GuastiLuci` (puro): un lampione si spegne circa una volta ogni 160 giorni, sempre negli stessi giorni (`fails`); la riparazione arriva due giorni dopo, oppure il giorno dopo la segnalazione (`repairDay`); una volta a ciclo, il giorno 14 (in estate), un quartiere va al buio dalle 19 per tre-cinque ore (`blackout`, `dark`).

`Luci`: dalle 18 cerca i lampioni entro 40 blocchi da ogni giocatore, una volta al giorno, e spegne quelli che si guastano oggi. Di notte un lampione spento ronza e sfrigola (`ronzio_lampione`, sintetizzato). Si può dire a un vigile «C'è un lampione spento in via …» (+1 di stima). Il giorno della riparazione, dalle 9, se un giocatore è vicino, il cestello dell'illuminazione pubblica (`CestelloEntity`, `tools/gen_cestello.py` nel MCP di Blockbench: cabina bianca con la banda arancione, «ILLUMINAZIONE PUBBLICA» sulle sponde, braccio articolato con l'elettricista nel cestello) si ferma sotto il palo e alza il braccio; un'ora dopo il lampione si riaccende. Se nessuno guarda, viene riparato comunque. Nel blackout i lampioni del quartiere intorno ai giocatori si spengono; il telefono avvisa dell'inizio e del ritorno della corrente. Prove: `GuastiLuciTest`. Anteprime: `tools/preview_luci.py`.

## La pulizia delle strade (v0.11.0, fase 19 [UL-34])

`Spazzamento` (puro): ogni via si pulisce una mattina a settimana, sempre la stessa per lo stesso nome (`weekday`, dal lunedì al sabato), mai nei festivi; dalle 5 alle 7 nei quartieri del centro storico (il primo gruppo dei turni dell'acqua), dalle 6 alle 8 altrove (`hours`). Nell'orario della pulizia vale il divieto di sosta (`sweeping`); i cartelli mobili stanno in strada dalle 18 della sera prima fino alla fine della pulizia (`signs`).

`PuliziaStrade`: nella via dove si trova un giocatore mette due cartelli `divieto_pulizia` al bordo del marciapiede (cartello tondo di divieto e pannello con la spazzatrice disegnata, palo su base zavorrata; `tools/gen_pulizia.py` nel MCP di Blockbench) e li toglie dopo. Alle 20 avvisa sul telefono chi ha lasciato un veicolo in una via che si pulisce la mattina dopo. All'inizio della pulizia i veicoli dei giocatori ancora al bordo della via vanno al deposito comunale con la rimozione già nel gioco (`VehiclesFeature.tow`, `Rimozione.tow`: 75 euro), con il messaggio della pulizia. La spazzatrice (`SpazzatriceEntity`, `tools/gen_spazzatrice.py` nel MCP di Blockbench: verde «Nettezza», cabina vetrata, due spazzole rotonde che girano, il getto d'acqua, il lampeggiante) parte 40 blocchi indietro sulla via del giocatore e la percorre per 80 blocchi a passo d'uomo (`RoadWalk.along`), con gli schizzi d'acqua e il rumore delle spazzole. Prove: `SpazzamentoTest`, `RimozioneTest`. Anteprima: `tools/preview_pulizia.py`.

## La potatura degli alberi (v0.11.0, fase 19 [UL-35])

`Potature` (puro): in inverno (i giorni del ciclo che cadono da dicembre a febbraio, `WINTER`) gli alberi di ogni via si potano in un giorno solo, sempre lo stesso per la stessa via (`dayOf`, `today`); va giù un terzo delle foglie di una chioma, sempre le stesse (`thin`); dopo dodici giorni la chioma è di nuovo piena (`regrown`).

`Giardinieri`: dalle 8 a mezzogiorno del giorno della via in cui si trova un giocatore, gli alberi di quella via entro 30 blocchi perdono un terzo delle foglie (le foglie delle specie della città sono `LeavesBlock`; le palme hanno la loro chioma e non si potano così). Ai piedi di ogni tronco resta un mucchio di rami tagliati (`rami_potati`, `tools/gen_potature.py` nel MCP di Blockbench), che la squadra porta via alle 17. Arriva il cestello della squadra del verde pubblico (`CestelloEntity` con `green(true)`: la stessa geometria degli elettricisti con la texture `cestello_verde`, «VERDE PUBBLICO»; `tools/gen_cestello.py` disegna le due livree) e si sente la motosega (`motosega`, sintetizzata). Le foglie tolte sono salvate (attaccamento `potature`, con il loro stato) e tornano al loro posto dodici giorni dopo. Prove: `PotatureTest`. Anteprima: `tools/preview_potature.py`, le eritrine di piazza Vittorio Veneto.

## Il cimitero come servizio (v0.11.0, fase 19 [UL-32])

Rispetto assoluto: nessuna battuta, nessun nome reale. `ServizioCimitero` (puro): il cancello apre alle 7:30 e chiude alle 17 (`open`). A Ognissanti e ai Morti (il giorno 23 del ciclo e quello prima, `special`) apre alle 7. Gli uffici ricevono il pubblico la mattina dei giorni feriali, ma non nei tre giorni prima dei Morti né in quei giorni (`office`). Un quarto d'ora prima delle 17 il custode avvisa che si chiude (`closing`).

`Cimitero`: il cimitero della città è il più grande della mappa. Il cancello è quello che costruisce il generatore (`world/gen/Camposanto`), e il custode sta appena dentro, accanto al viale. Il custode è un uomo tra i 45 e i 65 anni, sempre lo stesso: sta all'ingresso negli orari e a chi lo chiede dice a che ora si apre e si chiude. Alle 16:45 dice «Si chiude, signori. Grazie.» a chi è ancora dentro. La prima volta che un giocatore si avvicina, accanto all'ingresso compaiono la scala doppia a ruote dei loculi (`scala_loculi`) e due annaffiatoi (`innaffiatoio`); il lumino votivo (`lumino_votivo`, con la sua luce) si compra dal fioraio. Tutti e tre vengono da `tools/gen_cimitero.py`, nel MCP di Blockbench. Nei due giorni dei Morti il telefono avvisa degli orari, dei volontari con le carrozzine e degli autobus in più. Ai visitatori anziani (dai 70 anni) si può offrire di tenere la scala: +2 di fiducia e un ricordo. Com'è fatto un camposanto è scritto in [CITY_GENERATION.md](CITY_GENERATION.md). Prove: `ServizioCimiteroTest`, `CamposantoTest`.

## L'app «Viabilità» e le ordinanze (v0.11.0, fase 19 [UL-13, UL-14])

`Ordinanze` (puro) legge `data/trapani_mafia/servizi/ordinanze.json`, di fantasia dichiarata sul modello di quelle vere. Ogni ordinanza ha la via, i giorni della settimana, se vale solo d'estate, gli orari, i veicoli che ferma («tutti» o un tipo) e la multa. Sono tre: il mercato del giovedì in via Ilio, dalle 6 alle 14; l'isola pedonale delle sere d'estate dal venerdì alla domenica sul lungomare Dante Alighieri, dalle 20 a mezzanotte; il divieto ai mezzi da lavoro (il motocarro) sul lungomare d'estate, dalle 8 alle 20. `Viabilita`: chi entra col mezzo in una via contro un'ordinanza lo legge sullo schermo. Se lo vede un vigile, un poliziotto o un carabiniere entro 16 blocchi, la prima volta ha un avviso a voce, poi la multa (42, 83 o 87 euro), una volta al giorno.

`ViabilitaStato` (puro) non simula niente: raccoglie in righe quello che le parti del gioco sanno del posto e del momento del giocatore. Mette in ordine d'importanza il traffico dell'ora (`ProfiloTraffico`), le ordinanze del giorno, la pulizia della via (adesso o domani), il blackout, la fase dell'acqua con l'acqua a casa oggi e domani, l'autobotte, il mastello di stasera e i lampioni spenti; prima quello che ferma subito. L'app «Viabilità» del telefono (`CivicClient.ViabilitaApp`) chiede le righe all'apertura (payload `civic_viabilita`). Prove: `OrdinanzaTest`, `ViabilitaStatoTest`. Schema: `tools/anteprima_telefono.py` disegna l'app dai testi del mod.

## La ZTL e i verbali (v0.11.0, fase 19 [UL-26, UL-17])

`ZTL` (puro) legge `data/trapani_mafia/servizi/ztl.json`, di fantasia dichiarata sul modello di quella vera. Dentro ci sono le strade del centro storico della mappa (`FLAG_HISTORIC_CENTRE`) tranne quelle di confine e del porto (via XXX Gennaio, il lungomare Dante Alighieri, via Ammiraglio Staiti). Vale tutti i giorni dalle 8 alle 20 e d'estate anche dalle 21 a mezzanotte (`active`). Passano sempre autobus e minibus, il motocarro per lo scarico dalle 7 alle 10, e chi abita dentro con il pass (`allowed`). I varchi stanno dove una strada della zona incontra una strada fuori (`gates`).

`VarchiZtl`: a ogni varco entro 48 blocchi da un giocatore mette, una volta sola, il pezzo `varco_ztl` al bordo del marciapiede (`tools/gen_ztl.py` nel MCP di Blockbench: palo, cartello tondo di accesso limitato, pannello con la telecamera disegnata, la telecamera sul braccio, la luce rossa). Chi guida nella zona negli orari senza permesso sente il bip del varco e riceve il verbale, una volta al giorno. `Verbali` è il casellario leggero della Polizia Municipale: verbale per verbale tipo, via, importo e giorno; se pagato entro cinque giorni costa il 30% in meno (`due`). Si paga allo sportello dell'ufficio postale, parlando con chi ci lavora, dal più vecchio finché bastano i soldi. Prove: `ZTLTest`. Anteprima: `tools/preview_ztl.py`, il varco di corso Italia.

## Strisce blu e doppia fila (v0.11.0, fase 19 [UL-17, UL-18])

`SostaPagamento` (puro): le strisce blu sono quelle che il generatore della città dipinge già lungo i viali (`Viali.carriageway`). Si pagano dal lunedì al sabato dalle 8 alle 20 (d'estate anche la domenica, `paid`): un euro l'ora, mezz'ora al minimo, sei euro al giorno al massimo (`cost`); cifre del gioco dichiarate. In mezzo alla carreggiata, entro due blocchi e mezzo dalla linea della via, è doppia fila (`secondRow`). Il giro di un'ora trova un'auto senza tagliando una volta su tre e una in doppia fila una volta su due, sempre con la stessa risposta per la stessa auto e la stessa ora (`found`). Il verbale costa 42 euro (articoli 7 e 158 del codice della strada), meno se pagato presto (`Verbali`).

`Sosta`: un clic su un parcometro paga un'ora in più del tagliando, fino al tetto della giornata, e dice fino a che ora vale. Ogni ora di gioco, dalle 8 alle 20, il giro guarda le auto dei giocatori parcheggiate senza nessuno dentro: in doppia fila, oppure sulle strisce blu di un viale negli orari a pagamento senza tagliando (chi parcheggia entro 60 blocchi dalla casa di famiglia ha il permesso dei residenti). Il verbale arriva sul telefono, e chi risale in macchina trova il foglietto sotto il tergicristallo. Nel traffico di fondo (`TrafficDirector`) un conducente su otto, di giorno, si ferma una volta «due minuti» davanti a un negozio, e chi viene dopo aspetta. Prove: `SostaPagamentoTest`. Anteprima: `tools/preview_sosta.py`, via Giovanbattista Fardella.

## Buche e rattoppi, il rumore del cantiere (v0.11.0, fase 19 [UL-20, UL-19])

`BucheStradali` (puro): ogni ciclo una via su quaranta si apre una buca, una su quattordici dopo le piogge, da novembre a marzo (`wet`, `has`). È sempre la stessa via, nello stesso giorno del ciclo (`opens`) e nello stesso punto della sua linea (`along`). Il rattoppo arriva tra due giorni e tre settimane dopo, o due giorni dopo la segnalazione (`patched`). `Buche`: entro 48 blocchi da un giocatore, nel suo giorno, l'asfalto della via si rompe un blocco e mezzo a destra del mezzo della via. Il blocco diventa `asfalto_buca`, un'altezza più basso della strada, con la texture rotta e il bordo sbriciolato (`gen_materiali_textures.pothole`). Chi ci passa sopra col mezzo sente il tonfo della ruota. A un vigile si può dire «C'è una buca in via …» (+1 di stima). Nel giorno del rattoppo la buca diventa `asfalto_rattoppo` all'altezza di prima.

`Cantieri`: nei giorni dei lavori (il cantiere di via Fardella di `RoadWorks`, con la strada chiusa, le transenne, i coni, i cumuli e gli operai) si sente il martello pneumatico (`martello_pneumatico`, sintetizzato), solo negli orari del cantiere e per chi è vicino. L'app «Viabilità» lo dice. È l'unico chiuso del tutto; gli altri prendono mezza via, qui sotto. Prove: `BucheStradaliTest`. Anteprima: `tools/preview_buche.py`.

### Il senso unico alternato (v0.11.0, fase 19 [UL-19])

`SensiAlternati` (world, puro) sceglie da quattro a sei cantieri a ciclo, da due a sei giorni l'uno, tutti dentro il ciclo, mai due aperti insieme a meno di 500 blocchi. I posti sono i 71 tratti della città dove ci stanno: vie vere a doppio senso, asfaltate, larghe almeno sei metri e mezzo, un tratto dritto e piano di 58 metri senza traverse, strisce, fermate e semafori, e senza case che entrano nella carreggiata. Mezza via resta chiusa per 18 metri, per cambiare un tubo dell'acqua, posare un cavo o rifare l'asfalto (l'ultimo giorno è quello dell'asfalto fresco).

- **Il terreno cambia davvero.** `SetUps` ora può scavare la carreggiata: annota il blocco che c'era e lo rimette, anche dopo un riavvio. Un allestimento può avere più posti di riserva, se il primo è preso da un albero o da un palo.
- **I semafori su carrello** seguono `lamp`: 16 secondi di verde per parte, 3 di giallo, 13 perché esca l'ultimo; mai verde per tutti e due. `TrafficLights.mustStop` ferma alla riga chi trova rosso, o verde con qualcuno che arriva ancora.
- **Il traffico** passa sull'altra metà e torna sulla sua (`aside`, in `TrafficDirector` e `PathDriver`: auto, taxi, autobus), senza sorpassare lì in mezzo; nessuno parcheggia nel cantiere (`covers`).
- **Il cantiere vivo** (`lavori/CantieriAperti`): tre muratori della città, mai quelli dei ponteggi; il mini-escavatore che scava e versa sul cumulo o il rullo che va avanti e indietro, clip di Blockbench (`gen_mezzi_lavori.py`); motore, cicalino, rullo sintetizzati.
- **Il moviere** (`TurnoMoviere`): il più anziano spegne i semafori e dà la paletta; ci si mette a un capo, tasto destro per dare il cambio, giusto tra 8 e 35 secondi; dopo 45 suonano; tre ore del gioco, 6 euro l'ora e 20 centesimi a cambio giusto, un punto di stima. Mentre si lavora sulla via passano più auto (`TrafficDirector.favoured`).

Prove: `SensiAlternatiTest`, `SensiAlternatiInCittaTest` (25 cantieri nella città generata: terreno 25 su 25, semafori e cartelli 50 su 50), `TurnoMoviereTest`. Anteprima: `tools/preview_lavori.py`. Limiti: di notte nel centro non si lavora ancora; il giocatore che passa col rosso non prende multe.

## Ponteggi, restauri e gru (v0.11.0, fase 19 [UL-38])

`edilizia/CantiereEdile` (puro): ogni ciclo di 28 giorni tre facciate della città, tra i palazzi barocchi, ottocenteschi, del primo Novecento e del dopoguerra da tre piani in su, scelte con l'hash del ciclo (`of`); per ciascuna il fronte col tratto dritto più lungo che ha il marciapiede libero a due celle dal muro (`OpenGround`, mai la carreggiata), da sei a diciotto colonne, alto quanto la gronda (`site`). Durata da 8 a 16 giorni: due di montaggio, i lavori, due di smontaggio (`fase`, `standing`: metà il primo e l'ultimo giorno). Ogni quattro cicli un restauro di 22 giorni: la Colombaia o la chiesa del Purgatorio (`RESTAURI`), con il posto per la gru a torre accanto al ponteggio (`crane`). Gli orari del cantiere: dalle 7:30 alle 17, pausa dalle 12:30 alle 13:30, mai la domenica né nei giorni di festa (`working`).

`edilizia/Ponteggi`: i montaggi (`SetUps`) colonna per colonna, `ponteggio` con la rete verde o `ponteggio_telo` col telo stampato per i restauri (base, fusto, capitello); nei giorni dei lavori l'`argano_ponteggio` in cima alla colonna di mezzo, la `fune_argano` col secchio nella cella oltre, la `betoniera` e il `cartello_lavori` ai capi. Tre muratori della città (professione `MURATORE`, che porta già il casco) lavorano ai piedi del ponteggio negli orari del cantiere; si sentono `martello_cantiere` e `sega_cantiere`, sintetizzati. Il primo dei tre è il capocantiere: «Dare una mano al cantiere» avvia un turno di due ore di gioco entro 16 blocchi dal ponteggio, pagato 9 euro in contanti (`giornata_cantiere`), uno al giorno; chi si allontana oltre 32 blocchi lo perde. Accanto ai restauri, mentre un giocatore è entro 200 blocchi, sta la gru a torre (`GruEntity`, `GruRenderer`, modello `GruModels` di `tools/gen_gru.py`): il braccio ruota di cinquanta gradi avanti e indietro, il carrello scorre, il gancio sale e scende. L'app «Viabilità» dice il marciapiede ristretto della via; quando un restauro finisce il telefono lo annuncia a tutti.

Prove: `CantiereEdileTest` (tre facciate a ciclo sui dati veri, il ponteggio sempre sul marciapiede lungo un tratto dritto, le fasi e gli orari, i restauri, il posto della gru). Pezzi: `tools/gen_cantiere.py` e la gru `tools/gen_gru.py` nel MCP di Blockbench. Anteprima: `tools/preview_cantiere.py` (i blocchi del ponteggio scritti da `CantiereEdileTest` con `TRAPANI_CANTIERE`, messi in una copia della strada esportata).

**Un cantiere in proprio** (`Appalto`, puro; `ImpresaEdile`, 25 dicembre 2026). Dopo il primo turno sul ponteggio il capocantiere apre anche la pagina «Un cantiere in proprio»: tre condomìni della settimana, i giorni di suolo pubblico (6, 8, 11 o 15) e la squadra (da 2 a 6 muratori). Si pagano subito il canone (18 centesimi al metro quadro al giorno), la marca da bollo e i materiali; dal giorno lavorativo dopo il ponteggio è su quel palazzo. Un muratore fa 14 metri quadri al giorno; due giorni per montare. Ogni sera alle 17 si pagano gli uomini, se hanno lavorato: mai con la pioggia, la domenica o le feste. Oltre i giorni chiesti 25 euro al giorno di multa. Un turno del giocatore sul suo ponteggio vale una giornata di muratore. A lavori finiti il condominio paga 2,40 euro al metro quadro. Chi sta con un'organizzazione non è preso: manca la certificazione antimafia. Cifre in `servizi/suolo_pubblico.json`, tutte `verificato: false`. Prove: `AppaltoTest`.

## La squadra stradale del Comune (v0.11.0, fase 19 [UL-43])

`TurnoCantiere` (puro): due lavori fatti di gesti numerati, la buca (transenne, badile, bitume, rullo) e il lampione (transenne, scala, lampadina); vale solo il gesto che tocca, mai uno avanti né uno ripetuto (`accepts`); la paga a ore del gioco, 9 euro l'ora e mai meno di 6 (`pay`).

`SquadraStrade`: dal lunedì al sabato, dalle 7:30 alle 16:30, mai nei giorni di festa, la squadra cerca entro 56 blocchi da un giocatore una buca aperta (`Buche.open`) o, se non ce n'è, un lampione spento (`Luci.broken`), e i due operai scelti della città ci si mettono accanto (`materializeAt`). Il caposquadra, il più anziano, offre il turno: gli attrezzi hanno il nome della squadra (`secchio_bitume`, `rullo_asfalto`, `lampadina` nuovi, badile e scala del gioco, la transenna) e si usano cliccando il posto. Al primo gesto due transenne chiudono la via tre blocchi prima e dopo, di traverso, solo dove c'è spazio, e la carreggiata sotto si alza come nei montaggi; ogni blocco cambiato è scritto con quello che c'era prima (allegato `transenne_squadra`) e torna com'era alla fine, anche dopo un arresto del mondo. L'ultimo gesto ripara davvero: `Buche.patch` mette il rattoppo all'altezza dell'asfalto, `Luci.mend` riaccende il palo. Poi la paga in contanti (`turno_squadra`), un punto di stima in città e un vicino che commenta. Fino a tre lavori al giorno; chi si allontana oltre 48 blocchi perde il turno e gli attrezzi tornano sul furgone. L'app «Viabilità» dice dove lavora la squadra. Suoni sintetizzati `bitume_versato` e `rullo_asfalto`; attrezzi in mano fatti nel MCP di Blockbench (`tools/gen_oggetti.py`). Prove: `TurnoCantiereTest`. Anteprima: `tools/preview_squadra.py`.

## Il giocatore vigile urbano (v0.11.0, fase 19 [UL-44])

`TurnoVigile` (puro): chi passa secondo come sta il vigile (`mainGoes`: la via che ha davanti e dietro aspetta, quella che ne vede il fianco passa; vicino alla diagonale la mano non cambia), il giudizio su ogni cambio (presto sotto i 6 secondi, tardi oltre i 35, il clacson dopo i 45), i punti (due, tre col fischio prima), i tre gradi (ausiliario, agente dopo 4 turni, istruttore dopo 12) con la paga a ore (8,50, 10,50 e 12,50 euro), quando un turno conta per la carriera, chi può giurare (`admitted`), che cosa dicono i documenti di un'auto fermata (nella ZTL conta anche il permesso) e il tagliando di un'auto in sosta: la stessa auto lo stesso giorno dà la stessa risposta.

`VigileUrbano`: nelle ore degli incroci (`Vigili.hours`) il vigile in servizio cede il posto, la paletta (`paletta_vigile`), il fischietto e il blocchetto dei verbali; lui va a prendersi il caffè (`Vigili.relieve`). Entro due blocchi e mezzo dal centro, con la paletta in una delle mani, il traffico segue il corpo del giocatore (`Vigili.direct`, letto da `TrafficLights.mustStop`), con tre secondi di fermi tutti a ogni cambio; fuori dal centro l'incrocio va da solo. La paletta su un'auto del traffico la ferma (`TrafficDirector.hold`), il blocchetto ne controlla i documenti; sulle auto in sosta guarda il tagliando nelle ore e nelle vie a pagamento; sui mezzi degli altri giocatori vale la stessa regola delle ronde (`Sosta.inspect`), un verbale al giorno per mezzo. Con una processione in strada un vigile chiede una mano: il servizio conta entro 18 blocchi da una vara. Il turno dura un'ora e mezza di gioco, uno per ogni fascia oraria; il Comune paga in banca (`turno_vigile`), i verbali non danno niente a chi li scrive. Suono sintetizzato `fischietto`, usato anche dai vigili della città; oggetti in mano nel MCP di Blockbench. Prove: `TurnoVigileTest`. Anteprima: `tools/preview_vigile.py`.

## Il piano del traffico (v0.11.0, fase 19 [UL-46])

L'app «Piano traffico» fa comporre un pacchetto di otto misure e dice che cosa ne viene: `PianoTraffico` è il modello, puro, con quattro zone (centro storico, città nuova, lungomare, periferie) e per ognuna le auto dell'ora di punta, i minuti di un tragitto (cresce con la quarta potenza di quanto la via è piena), i decibel, gli incassi dei negozi, la stima di chi ci abita, più i conti del Comune. Le auto tenute fuori da una zona in parte passano da un'altra; chi deve pagare o lasciare l'auto brontola; una via quieta fa bene ai negozi. Il test controlla che i soldi tornino, che nessuna misura porti più auto nella città intera e che nessun pacchetto sia il migliore su tutto.

`PianoComune` porta il pacchetto in consiglio: serve la stima della città (20), nessuna organizzazione alle spalle, uno a ciclo, mai col Comune commissariato. Si vota il giorno dopo alle 18, ventiquattro seggi, tredici voti; il risultato arriva sul telefono a tutti. Il piano approvato è un allegato del mondo e vale da subito:

| Misura | Che cosa cambia davvero |
|---|---|
| ZTL la sera | gli orari estivi della sera tutto l'anno, al varco e per i vigili |
| Strisce blu a 1,50 € | il parcometro |
| Pollicino gratis | il biglietto delle linee del pollicino, anche sulle paline |
| Ciclabile in via Fardella | la pista sull'asfalto, una corsia per le auto invece di due, due ciclisti in più |
| Strade scolastiche | poco più di metà delle auto alla campanella |
| Zona 30 | la velocità del traffico nelle vie strette |
| Autovelox accesi | le quattro postazioni fotografano (senza, hanno il sacco in testa) |
| Sensi unici | via Nicolò Riccio e via Riccardo Passaneto, via Erice e via Benedetto Valenza: a coppie, una di andata e una di ritorno (`world/signals/Sensi`) |

Tutte insieme cambiano il traffico per quartiere (`ProfiloTraffico.plan`), l'incasso delle attività dei giocatori (`RealEstateService.plan`), una riga del bilancio e le chiacchiere della gente.

**La pista.** `Righe` la disegna come le altre righe (24 angoli, 8 posti): un metro e mezzo di rosso tra due righe bianche, a un quarto di metro dagli stalli blu per le portiere, una bicicletta ogni 24 metri dritta per chi pedala, interrotta alle traverse, alle strisce e alle fermate. La squadra la dipinge dalle due della notte dopo il voto: `PistaFardella` rifà la vernice dei chunk caricati, quattro al secondo, e il risultato è identico, blocco per blocco, alla città costruita con la pista; un piano che non la vuole la toglie nello stesso modo. I ciclisti la percorrono nel verso delle auto e si fermano al rosso.

**Il voto.** Da quando ci sono le elezioni (fase 24) votano gli eletti: `PianoComune.consiglio` è il gancio, `provincia/politica/VotoTraffico` la risposta. Chi sta con il sindaco è più pronto a dire sì, l'opposizione meno, di più se il piano lo porta il sindaco stesso; il telefono dice il voto e la chat come è andato di qua e di là. Se il Comune è commissariato non si vota.

Limite: cifre e modello sono del gioco, non un piano vero del Comune. Anteprime: `tools/mappa_piano.py`, `tools/preview_ciclabile.py`, `tools/preview_piano.py`.

## Pannelli, autovelox e sensi unici (25 dicembre 2026, fase 19 [NC3-125, UL-46])

`Velocita` legge `servizi/velocita.json`: quattro postazioni, di fantasia e lo dicono (via Marsala, via Conte Agostino Sieri Pepoli, via Vincenzo Sammartano, via Guglielmo Marconi), tutte con il limite di 30. A ogni lato, prima della macchina: a 75 metri il cartello «Controllo elettronico della velocità», subito dopo il limite, a 51 il pannello. L'autovelox fotografa chi passa davvero la sua linea (`passa`), con cinque chilometri di tolleranza; gli importi sono quelli dell'articolo 142 (42, 173, 543, 845 euro), da ricontrollare; il verbale è in `Verbali`, con lo sconto dei cinque giorni. I mezzi dei Vigili del fuoco con la sirena non sono fotografati. Il traffico della città frena prima della macchina e riprende dopo (`freno`).

- **Quando sono accesi** (`accesi`): dal giorno 28; se c'è un piano del traffico in vigore, decide lui. Spenti hanno il sacco in testa (`autovelox_coperto`).
- **I soldi** vanno in una riga del bilancio, per la cosa che il piano spende di più: il pollicino, la pista, le scuole; senza piano «le buche, dicono».
- **Le firme**: un clic sulla macchina dice quanti verbali e quanti soldi, e fa firmare a favore o contro, una volta a ciclo; le firme spostano al massimo due voti in consiglio.

`Pannelli`: ogni `pannello_velocita` caricato (quelli del generatore all'ingresso dei paesi, quelli prima degli autovelox, quelli messi a mano) scrive la velocità di chi arriva verso di lui, verde con la faccia contenta entro il limite, rossa con quella triste oltre; il carattere `led` è disegnato da `tools/gen_velocita.py`. Non multa mai. Prove: `VelocitaTest`, `VotoTrafficoTest`.

## La deposizione (`Deposizione`, fase 15)

- Chi risolve un'indagine, per la polizia o per il giornale, dopo cinque giorni di udienza riceve la **citazione**: SMS del Tribunale e nota in agenda. Il Tribunale lavora dal lunedì al venerdì, mai nelle feste e nei giorni di silenzio.
- Dalle 9 alle 13 si clicca il **banco del testimone**: prima si legge la formula dell'articolo 497 del codice di procedura penale, poi tre domande sul caso com'è andato davvero (dove, che reato, che cosa disse il testimone o l'indizio). Le risposte sbagliate vengono dagli altri sospettati.
- **«Non ricordo»** è una risposta: non toglie niente, se non è l'unica. Tutte giuste +6 di reputazione con la giustizia; ogni errore −1; non ricordare niente −2. Se il colpevole è di un'organizzazione arriva prima la telefonata di uno sconosciuto, e chi parla lo stesso guadagna anche la stima della città.
- Chi era in città e non si presenta paga 51 euro alla Cassa delle ammende (il minimo dell'articolo 133) e l'udienza torna dopo tre giorni; la seconda volta 102. Chi non era in città non paga: l'udienza è rinviata.
- L'indennità del testimone residente è quella vera: 0,36 euro al giorno (articolo 45 del d.P.R. 115/2002).
- `DeposizioneTest`: domande sul caso, una risposta giusta in un posto qualsiasi, giorni di udienza, pesi.
