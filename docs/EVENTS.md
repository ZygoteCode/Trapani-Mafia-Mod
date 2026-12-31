# Eventi cittadini e Memoria

## Calendario

Il gioco usa un calendario compresso di **28 giorni di gioco** (`EventsFeature.CYCLE`): ogni ciclo contiene gli eventi principali della città. Le notizie del telefono li annunciano (il giorno prima e il giorno stesso) in cima alla Gazzetta della Falce.

| Giorno del ciclo | Evento | Orario di gioco |
|---|---|---|
| 1 | **Carnevale** (v0.11.0) | dalle 15 alle 20:30 i bambini (e qualche giovane) in maschera, coriandoli nel centro storico, nel Borgo e a San Pietro; al bar le cassatelle |
| 2 | **Venerdì di Quaresima, la scinnuta** (v0.11.0) | dalle 18:30 alle 20 uno dei venti gruppi dei Misteri (un altro a ogni ciclo) scende in chiesa per la messa; fuori due tamburi a lutto e la gente del suo ceto alla porta |
| 3 | **San Giuseppe** (v0.11.0) | dalle 9 alle 13 chi ha fatto voto va di porta in porta con il ramo d'alloro: «San Giusippuzzu, ci dati nenti?»; dalle 12:45 tre bambini del vicinato, i «santi», alla porta di ognuna. Missione **«A cena di San Giuseppe»**: chiedendo a una di loro, fra le 9 e le 12, «Posso aiutarvi per la cena di San Giuseppe?», il giocatore fa la questua nel suo quartiere (tre offerte: pane, semola, ricotta, mandorle, basilico), le porta con il ramo d'alloro che appende sulla porta (resta fino al giorno dopo) e all'una siede al pranzo dei santi: «Viva Gesù, Giuseppe e Maria!»; riceve il pane benedetto, simpatia e reputazione cittadina. Se il giorno passa, la missione si chiude |
| 4 | **21 marzo, Giornata della memoria e dell'impegno** in ricordo delle vittime innocenti delle mafie: corteo silenzioso da Piazza Garibaldi a Piazza Vittorio Emanuele; le organizzazioni non chiedono incarichi | il corteo parte tra le 9:30 e le 11 se c'è un giocatore entro 300 blocchi da Piazza Garibaldi (v0.3.0) |
| 5 | **Martedì Santo, la Madre Pietà dei Massari** (v0.11.0) | esce alle 16, gira il centro, alle 22 si ferma in piazza Lucatelli, dove la vegliano fino alla sera dopo |
| 6 | **Mercoledì Santo, la Madre Pietà del Popolo** (v0.11.0) | esce alle 14:30; alle 18:30 lo scambio del cero davanti a quella dei Massari; rientra alle 22:30, quando parte il rientro dell'altra |
| 7 | **Venerdì Santo, la Processione dei Misteri** | venti gruppi dalle 14; sosta in piazza Vittorio Emanuele dalle 20 all'una; rientro dalle 8:30 del giorno dopo |
| 9 | **Pasqua** (v0.11.0) | giorno di festa; alle 9:15 il Risorto va alla Cattedrale |
| 11 | **Santu Patri**, San Francesco di Paola, protettore della gente di mare (v0.11.0) | sul carro dalle 16; verso le 18:45 la benedizione delle barche al porto peschereccio, poi i fuochi |
| 12 | **Porte aperte dai Vigili del fuoco** (v0.11.0) | sabato di giugno, dalle 9 alle 13 al comando di contrada Milo: la casetta di Pompieropoli, gli elmetti per i bambini, come si spegne una catasta di legna |
| 16 | **Sant'Alberto**, patrono di Trapani (il 7 agosto; nel calendario compresso il giorno prima della Madonna): festa cittadina, uffici chiusi, la città lo vive come una domenica; campane a festa a mezzogiorno (v0.5.0); in serata il **carro** tirato dai devoti dal Santuario alla Cattedrale (v0.11.0) | tutto il giorno; il carro dalle 18:30 |
| 17, all'alba | **Pellegrinaggio del 15 agosto** (v0.11.0) | dalle 5 una settantina di pellegrini a piedi dalla Cattedrale al Santuario dell'Annunziata, a gruppi, lungo la via del carro di Sant'Alberto al contrario: 3,4 km in un'ora e mezza; poi in chiesa fino alle 9 |
| 17 | **Festa della Madonna di Trapani**: processione serale dalla Cattedrale per il centro storico, con la banda, poi fuochi d'artificio sul porto | la processione dalle 20:45; i fuochi a mezzanotte, come nella festa vera |

| 21 | **Lutto** (v0.11.0) | la persona più anziana della città con una famiglia (dagli 85 anni) si spegne nel sonno all'alba: tre manifesti funebri listati a lutto accanto alla sua porta («è mancata all'affetto dei suoi cari», il nome, gli anni, il funerale); il giorno dopo alle 10 il funerale nella chiesa più vicina, con la campana a morto dalle 9:30 e i vicini; per tre giorni la famiglia resta in casa e riceve il *cunsolo*: il giocatore può portarlo (un cibo in mano) o fare le condoglianze; poi i manifesti vengono tolti |
| 23 | **I Morti** (v0.11.0) | la mattina i bambini girano con il *cannistru* che i morti hanno portato loro nella notte (scuole chiuse); uno su quattro dai 35 anni in su va al cimitero con i crisantemi, dalle 8 alle 11:30 |
| 25 | **Santa Barbara** (v0.11.0) | messa in Cattedrale alle 10 con vigili e marinai; alle 11:30 la corona d'alloro alla stele di contrada Milo e il silenzio; il bilancio dell'anno in aula magna, poi il pranzo ([POMPIERI.md](POMPIERI.md)) |
| 26, 27 e 0 | **Mercatino di Natale** in Piazza Vittorio Emanuele (v0.11.0) | dalle 10 alle 21:30; dalle 16 alle 19:30 due zampognari girano il centro con la *ciaramedda*, una pastorale scritta per il gioco con il bordone della sacca |

Admin: `/trapani evento massari|popolo|misteri|risorto|paola|alberto|madonna` fa uscire subito una processione, `/trapani evento festa` i fuochi, `/trapani evento fine` rimanda tutti in chiesa. Per tutti: `/trapani calendario` dice che giorno è del ciclo e che cosa c'è oggi.

### Il calendario vero della Settimana Santa (v0.11.0, NC-20)

Con `events.realHolyWeek: true` (pensata per i server; spenta di serie) i Misteri non escono più il settimo giorno di ogni ciclo ma nel **vero Venerdì Santo**, secondo la data di Trapani: quel giorno ogni giorno di gioco è il giorno della processione, il giovedì la Gazzetta la annuncia, dalla Domenica delle Palme la città si prepara, e a Pasqua e Pasquetta gli uffici sono chiusi. Per il resto dell'anno il ciclo scorre senza Misteri. La data si calcola con l'algoritmo di Meeus (`HolyWeek`, provato su quattrocento anni in `HolyWeekTest`). I client seguono il calendario del server (`CalendarSync`).

## La foschia dello scirocco (v0.11.0, fase 11)

Nei giorni di scirocco l'aria si riempie della sabbia d'Africa: negli strati dell'atmosfera del client (`Atmosphere`, lo stesso aggancio della nebbia sulla vetta di Erice) la distanza della nebbia si accorcia fino a 150 blocchi nelle ore più calde (il massimo verso le 15, più leggera la mattina e la sera), e la nebbia e il cielo prendono un ocra lattiginoso: le Egadi ed Erice spariscono all'orizzonte.

## La domenica della Granata Falce e la tromba marina (v0.11.0, fase 11)

**La Granata Falce** è la squadra della città nel gioco, granata come i colori veri di Trapani ma inventata, come le sue avversarie (Atletico Scirocco, Sporting Maestrale, Virtus Saline, Real Egadi, Unione Tonnara, Dinamo Cassatella, Folgore Zibibbo, Libertas Libeccio). Gioca ogni domenica fuori dall'estate, in casa una volta su due (`Granata`): dalle 15 alle 16:54 dallo stadio si sentono i cori solo quando gioca in casa; al fischio finale tutti leggono il risultato; il lunedì il giornale racconta l'umore della curva. Dalle 12:30 alle 19:30 un tifoso su quattro tra i 12 e i 65 anni gira con la **sciarpa granata**.

**La tromba marina.** In un giorno di vento su quattro, tra le 14:30 e le 17, una tromba marina si forma in mare a nord delle Mura di Tramontana (`Trombe`): un imbuto d'acqua grigia che pende da una nuvola bassa, sottile in basso e largo in alto, che gira su se stesso e va con il vento (verso sud-est con il maestrale, al largo con lo scirocco), disegnato dal client e visibile anche da lontano, con gli spruzzi dove tocca il mare per chi è vicino. Dopo un'ora e un quarto si rompe; poco prima il pescatore più vecchio della città va sulle mura, la guarda e la «taglia» con il segno della croce e le parole che si imparano la notte di Natale (quelle del gioco sono scritte per il gioco: le vere si tramandano a voce). Il giorno dopo ne parla il giornale (`TrombaMarina`).

## Gli eventi del giorno (v0.11.0, NC-17 e NC-19)

`DailyEvents` decide che cosa c'è di speciale in un giorno: lo stesso in tutti i mondi, noto al server e al client, mai nei giorni della memoria, dei Misteri e delle feste. Su cento cicli: 1.799 giorni normali su 2.800, 307 di crociera, 238 di mostra, 180 di lavori, 144 di sciopero, 132 di concerto, e 300 giovedì di mercato. La Gazzetta li annuncia (sciopero e concerto anche il giorno prima), i cittadini ne parlano, la Guida del telefono li mostra in cima con l'orario e la strada.

| Evento | Che cosa cambia davvero |
|---|---|
| **Mercato** (ogni giovedì, 6:30–13:30) | 64 bancarelle in due corsie sul parcheggio di piazzale Ilio, dov'è dal 1993 (delibera 172 del consiglio comunale; nel 2026 il Comune lo sta spostando per qualche tempo a Fontanelle Sud, per il parcheggio degli autobus veloci); venditori e clienti del censimento |
| **Feste** | banchetti di calia e simenza dalle 17: lungo il Corso per Sant'Alberto, davanti all'Annunziata per la Madonna |
| **Sciopero degli autobus** | corse solo dalle 6 alle 9 e dalle 17:30 alle 20:30; taxi più cari della metà; gli autisti al bar |
| **Lavori in via Fardella** (6:30–18:30) | chiusa la carreggiata verso l'Annunziata tra via Burgio e via Ferro: transenne, coni, cumuli, cinque operai; traffico, autobus, taxi e navigatore di chi guida girano per le strade vicine (`Closures`) |
| **Concerto** (21–23:30) | il palco sorge dalle 16 in Piazza Vittorio Emanuele; quattro musicisti, una tarantella scritta per il gioco con i suoni dei blocchi musicali, fino a settanta persone in piedi ad ascoltare |
| **Nave da crociera** | la nave vera alla Banchina Garibaldi dalle 8 alle 17:45 e una novantina di visitatori nel centro storico: vedi [La nave da crociera](#la-nave-da-crociera-v0110-fase-9-9) |
| **Mostra al Museo Pepoli** (17:30–20:30) | tappeto rosso davanti all'ingresso e chi viene all'inaugurazione |

Amministratori e autotest: `/trapani evento sciopero|lavori|concerto|crociera|mostra` fa di oggi un giorno così, `/trapani evento normale` lo riporta come gli altri.

**Ciò che si monta e si smonta** (`SetUps`): bancarelle, banchetti, casette, palco, transenne, sedie, cassette. Una cosa va su solo se un giocatore è abbastanza vicino da vederla e se trova tutto il suo posto libero, intera o per niente; a fine orario toglie solo i propri blocchi rimasti come li aveva messi. Ciò che è in piedi è scritto nel salvataggio (`trapani_mafia:set_ups` sull'overworld): dopo un arresto, un crash o un salto dell'orologio si smonta lo stesso.

**La stagione dei bagni** (giorni 10-20 del ciclo, giugno-settembre; `DailyEvents.bathing`, `Lidi`): sei stabilimenti sulla spiaggia di San Giuliano e sotto le Mura mettono file di ombrelloni con due lettini, cabine, passerella, doccia, torretta del bagnino. Dalle 8:24 gli ombrelloni sono aperti, alle 19:30 si chiudono. Sulla spiaggia libera ognuno pianta il suo verso metà mattina e se lo riporta a casa nel pomeriggio. Quando soffia il maestrale la bandiera è rossa e gli ombrelloni restano chiusi. Nomi, colori e forma sono inventati.

**I mastelli della differenziata** (`Mastelli`): la sera prima di ogni ritiro una porta su cinque, fuori dalla campagna, mette il suo mastello sulla soglia; al mattino passa il camion. Il colore segue il giorno della settimana. Il Comune parla di cinque contenitori ma non pubblica qui i giorni: il calendario è una nostra ipotesi.

**La sera d'estate** (giorni 12-19 del ciclo, senza maestrale, dalle 18:50 alle 23): gli anziani del centro storico mettono una sedia davanti alla porta, sul lato libero del vicolo, e ci si siedono con i vicini (`Fresco`). **Dopo il mercato del pesce** restano le cassette vuote sulle banchine (`Crates`).

## Il mercato del giovedì cambia posto (v0.11.0, fase 14)

Dal 1993 il mercato è a piazzale Ilio; a giugno 2026 il Comune ha pubblicato l'avviso per spostarlo a Fontanelle Sud, perché quel parcheggio serve agli autobus veloci, e c'è chi raccoglie firme per restare. L'avviso lascia la data a un decreto e non dice la via. Nel gioco si sposta nel secondo anno del mondo (`Fairs.MOVED`), nei parcheggi tra i palazzi oltre via Salemi, dove c'è posto per tutti e sessantaquattro i banchi; il giornale lo racconta una settimana alla volta, con le ragioni degli uni e degli altri (`TraslocoMercato`). Chi compra, chi vende e chi parcheggia vanno dove il mercato è quel giorno.

## La nave da crociera (v0.11.0, fase 9 [9])

Nei giorni di crociera entra in porto una nave di 148 metri, con un nome che non c'è: la si vede arrivare dal mare la sera prima, con le luci accese, passa tra la diga della Colombaia e quella delle saline, accosta alla **Banchina Garibaldi** alle 8 e riparte alle 17:45 con tre colpi di sirena.

- **Come si muove** (`world/live/mare`): una rotta è una linea attraverso alcuni punti, percorsa a velocità diverse in mare, in porto e vicino alla banchina. La posizione dipende solo dall'orologio della città: server e giocatori la calcolano uguale, non c'è nessuna entità e niente da salvare. `NaviRenderer` la disegna dov'è; oltre i chunk caricati la disegna più vicina e più piccola, che all'occhio è lo stesso, così sparisce all'orizzonte. Scia, beccheggio, finestrini accesi la sera, scafo che non si attraversa a nuoto.
- **La banchina** (`Crociera`): passerella fino al portellone, striscione di benvenuto, transenne, un militare della Capitaneria, i portuali alle cime all'arrivo e alla partenza, due disoccupati del quartiere che quel giorno lavorano come guide; sei banchi di ricordi, dolci e stoffe (`Fairs.ASHORE`); due pullman per Segesta ed Erice e quattro taxi in fila (`vehicles/Soste`). La recinzione del porto ha tre varchi.
- **Fai da guida** (`Cicerone`): a un visitatore che passeggia si può dire «Vi porto in giro io». Sceglie un monumento vicino, il gruppo ti segue, il navigatore sa la strada; se corri li perdi. Davanti al monumento fanno una domanda con tre risposte: quella giusta è nella Guida del telefono. Pagano la passeggiata, e meglio la risposta giusta. Quattordici monumenti, un giro al giorno per ogni gruppo.
- Il traghetto «Drepanum», sempre visitabile, ora sta dall'altro lato del **Molo della Sanità**.

## Gli arrivi da Birgi (v0.11.0, fase 9 [10])

L'aeroporto è dodici chilometri a sud, fuori dalla mappa, ma si sente. `Voli`: quattro arrivi e quattro partenze al giorno, sette d'estate, nessuno col maestrale. Gli aerei in arrivo passano sul mare davanti alla Torre di Ligny, quelli in partenza girano sopra la città verso Erice; qualche mattina feriale passa una coppia di caccia della base, e il rombo arriva dopo. La **navetta** (linea BIRGI, pullman azzurro) fa la spola dal terminal. Due turisti su tre, tra quelli che restano a dormire, arrivano con lei un'ora dopo l'atterraggio, con la valigia; gli altri in treno.

## La signora del panaru e l'ambulante (v0.11.0, P-13, P-17)

**La signora.** Dalle 8:48 alle 12:24 e dalle 17 alle 19:12, nei giorni senza vento forte, quando il giocatore passa a piedi sotto la casa di una signora del censimento che ha un balcone libero sulla strada, lei si affaccia in vestaglia, lo chiama e cala il panaru con un biglietto (`Panaru`): pane, pane cunzato, pecorino, olive, fichi d'India o pesce. Chi glielo mette nel cesto riceve i soldi e un dolce per il disturbo, e la simpatia resta. Aspetta quattro minuti, poi tira su. Ogni signora chiama una volta al giorno; tra l'una e l'altra passano almeno tre minuti.

**L'ambulante** (`Ambulante`). Dal lunedì al sabato, dalle 8:36 alle 12:30, nei giorni senza feste, commemorazioni o vento forte, un commerciante del censimento gira con il motocarro per le vie secondarie vicino a un giocatore: il percorso gli passa accanto e prosegue, sempre su strade dove si può guidare. Grida all'altoparlante ogni dieci secondi circa; ogni quaranta metri guarda se c'è qualcuno: una signora con il panaru, o un giocatore vicino. Allora si ferma, scende, apre l'ombrellone e vende frutta (clic destro, «Compra qualcosa»), al massimo un minuto e un quarto.

Comandi per gli operatori: `/trapani panaru`, `/trapani ambulante`.

## Chi racconta i luoghi (v0.11.0, NC-18)

In sei posti, nelle ore del giorno, c'è un cittadino del censimento che fa da guida: Museo del Sale, Torre di Ligny, ex Mercato del Pesce, porto, Museo Pepoli, via Garibaldi (la Rua Nova). Ha cinque domande con tre risposte, una al giro, e uno scambio al giorno. Ogni risposta ha la sua **fonte**, che compare in chat e si apre nel browser; la prima risposta giusta del giorno in un posto vale una piccola cosa (un sacchetto di sale, un cannolo). I testi sono in `data/trapani_mafia/atlante/scene.json`, con `SceneTest` che controlla lingue, risposte e fonti, e che nessuna domanda parli di fede, di vittime o di processi. Le fonti sono state rilette una per una il 15 dicembre 2026.

Dal secondo ciclo di un mondo, il **giorno 10** dalle 9 le organizzazioni provano con un negozio e il titolare denuncia: si apre un caso dell'associazione antiracket, con l'udienza il giorno 13 (vedi [CIVIC.md](CIVIC.md)). Gli **onomastici** dei nomi più diffusi cadono nel ciclo secondo la data del santo: 21 marzo, 7 agosto e 16 agosto restano sui giorni 4, 16 e 17, il resto dell'anno scorre in mezzo (Giuseppe il giorno 3, i Magi il giorno 0).

## Le processioni (rifatte nella v0.11.0)

Sette processioni con un motore solo (`events/processioni`). Nella v0.10.0 c'era una vara di blocchi, portata intorno al Corso; ora escono i venti gruppi, uno dopo l'altro, sulle vie vere.

**I percorsi sono quelli ufficiali**, una via dopo l'altra (`data/trapani_mafia/processioni/percorsi.json`, ognuno con la sua fonte): per la Settimana Santa gli itinerari del 2025 (uscita dal Purgatorio) e del 2026 (uscita dal Collegio dei Gesuiti, durante i lavori: `events.misteriChurch`). `StreetRoute` li trasforma in una strada sulla mappa: la passeggiata più corta che percorre quelle vie in quell'ordine. I Misteri fanno 6 km: il Corso, via Torrearsa, Corso Italia, via Mazzini, via Fardella, la sosta in piazza Vittorio Emanuele, via Garibaldi, il quartiere San Francesco, fino alle Ninfe e ritorno. Di Sant'Alberto, della Madonna e di San Francesco di Paola le fonti dicono le tappe, non ogni via: dove manca, il giro è nostro ed è scritto accanto.

**I Misteri di Erice** (`Rito.deiPaesi`, 25 dicembre 2026): il Venerdì Santo, dalle due alla sera, sei gruppi escono dalla chiesa di San Giuliano sul monte e fanno il giro vero, circa due chilometri: via San Francesco, via Vittorio Emanuele, la Matrice, via Carvini, via Guarrasi, piazza Umberto I, San Martino, via Fontana, via Cordici, via Guarnotti. Niente banda. I portatori sono gente di tutto il comune, perché lassù le case abitate sono poche; chi cammina accanto a una vara può darle la spalla. I sei gruppi (l'Orto, la Flagellazione, le Spine, il Calvario, l'Urna, l'Addolorata) e le vie vengono da due pagine pubbliche sulla processione; le ore sono allungate, perché il giorno del gioco è corto.

**Il tempo** (`Orario`, `Corteo`). Gli orari sono quelli veri, ma l'orologio del gioco corre settantadue volte più in fretta: nessuno potrebbe seguire a piedi sei chilometri. Quindi dove nessuno guarda ogni vara sta dove la vuole l'orario; dove qualcuno guarda cammina al passo di chi porta una tonnellata (un blocco al secondo), e recupera quando resta sola. Nessuna supera quella davanti, nessuna compare sotto gli occhi. Chi aspetta in un punto vede passare tutti e venti i gruppi in poco più di quattro minuti.

**I gesti**, tutti documentati: l'*annacata* (la vara ondeggia e chi la porta con lei, tutti allo stesso passo); la *ciaccula* del caporale, un colpo per fermarsi, due per l'*aisata*; la *vutata*, cioè la vara che si gira verso una bottega del suo ceto lungo la strada, mentre chi la tiene esce sulla porta e ringrazia.

**Chi le porta.** Ogni gruppo ha il suo ceto, come nell'Unione Maestranze: gli Orefici la Separazione, i Pescatori la Lavanda dei piedi, i Salinai il Trasporto al sepolcro, il Popolo l'Ascesa al Calvario, e così via. Sotto le aste ci sono persone del censimento, sempre le stesse per lo stesso gruppo (`Squadre`: otto portatori e il caporale, quattro con il cero, davanti a tutti lo stendardo e tre tamburi; tre su quattro sono del mestiere). Nei giorni di Settimana Santa si può chiedere a chiunque «Tu porti un gruppo?» (`Cetu`). Le persone vere ci sono entro una cinquantina di blocchi dal giocatore; più lontano i portatori sono quelli del modello.

**Chi guarda** (`Folla`). Due residenti su tre del centro escono per un'ora o due, aspettano lungo i muri il gruppo che sta per arrivare e poi gli vanno dietro; chi abita sul percorso si affaccia al balcone (`Affacciati`). Le auto non entrano nelle vie dove sta passando (`Closures.passing`).

**Le immagini sacre non sono riprodotte.** Le vare sono fatte in Blockbench dalle fotografie (`tools/gen_vare.py`): la base dorata con le modanature, il cuscino di fiori, i quattro ceri con il nastro, il manto di velluto con l'emblema del mestiere ricamato in oro. Al posto delle statue ci sono **figure velate** di viola, come nei giorni della Passione, tante e grandi come quelle vere; i due dipinti delle Madri Pietà hanno la cornice d'argento e il velo davanti. Niente marce funebri: tamburi velati e ciaccula, due suoni costruiti da zero (`tools/gen_suoni.py`). Nelle feste (Santu Patri, Sant'Alberto, la Madonna) suona la banda.

Durante le processioni solenni non ci sono battute comiche né incarichi delle organizzazioni. Prove: `ProcessioniTest` (percorsi, orari, ordine, incontro delle due Madri, squadre, folla). Da guardare nel gioco: passi 33, 33b e 52 dell'autotest. Immagini senza il gioco: `tools/preview_processione.py`, in `reports/processioni`.

## 21 marzo: Giornata della memoria e dell'impegno (v0.3.0)

Dal 2017 la legge 20 riconosce il 21 marzo come giornata in ricordo delle vittime innocenti delle mafie; Libera la celebra dal 1996, e nel 2025 la giornata nazionale si è tenuta proprio a Trapani, con un corteo da Piazza Garibaldi a Piazza Vittorio Emanuele (fonti in [studi/MAFIA_E_ANTIMAFIA.md](studi/MAFIA_E_ANTIMAFIA.md)). Nel gioco (`MemoriaMarch`):

- il giorno prima e il giorno stesso la Gazzetta della Falce annuncia la giornata, senza toni satirici;
- in mattinata 24 studenti e cittadini (mai membri delle organizzazioni né agenti) si radunano in Piazza Giuseppe Garibaldi e camminano in colonna, ognuno dietro a chi lo precede, lungo le vie reali (`RouteFinder`) fino a Piazza Vittorio Emanuele, dietro uno striscione bianco «21 marzo — Giornata della memoria e dell'impegno»; nessuno chiacchiera;
- in piazza si dispongono intorno al centro per **un minuto di silenzio** (un minuto vero), poi il corteo si scioglie e un messaggio ricorda che le storie delle vittime, con le fonti, sono nell'app Memoria;
- quel giorno le organizzazioni non affidano incarichi, e nelle chiacchiere i cittadini parlano spesso della giornata (battute `memoria`, rispettose, da verificare con un parlante);
- nessun premio, nessuna missione, nessun nome letto nel gioco: i nomi restano nella Memoria, come stabilito per i contenuti documentari.

Amministratori e autotest: `/trapani evento memoria` (e `/trapani evento fine`).

## Festa della Madonna

La sera della festa la Madonna esce dalla Cattedrale alle 20:45 su una vara bianca e azzurra, sotto un baldacchino, portata a spalla, e gira il centro storico con la banda in divisa blu: tre clarinetti, tre trombe, grancassa e tamburo suonano una marcia lenta scritta per il gioco. (Fino alla v0.10.0 la processione partiva dal Santuario e girava il Borgo: le fonti parlano della Cattedrale e delle vie del centro.) A mezzanotte, per mezzo minuto, i fuochi d'artificio partono dall'acqua del porto attorno alla Colombaia, mai da banchine o muri: il posto migliore per guardarli è il lungomare.

## L'estate a Villa Margherita e l'agosto della Madonna (v0.11.0, fase 9 [6, 13])

- **L'opera** (`Opera`): nei giorni 14 e 15 del ciclo, il luglio della città, dalle 21:15 alle 23:36 nel teatro della Villa; tre cantanti scelti per la stagione sul palco, il pubblico sulle panche ad arco (più gli anziani che i giovani), una musica fatta da zero (`opera_aria`, `tools/gen_suoni.py`) che si sente fino a 150 blocchi. La Gazzetta lo annuncia la mattina.
- **Trapani Comix & Games** (`Fairs.COMIX`): il giorno 10 del ciclo, otto banchi di giochi, fumetti e dolci attorno al centro della Villa, dalle 10 alle 20:30.
- **La controra sotto i ficus** (`Controra`): d'estate, dalle 13:36 alle 16:24, circa un anziano su sette va a sedersi sulle panchine della Villa invece di restare in casa; non con lo scirocco.
- **La quindicina** (`Agosto`): nei tre giorni prima della festa, dalle 18 alle 20:36, circa uno su undici sale al Santuario dell'Annunziata, più le donne anziane; il primo giorno lo dice la Gazzetta. Il giorno della festa la Gazzetta racconta la processione gemella di La Goulette, ripresa nel 2017.

## L'anno del sale (v0.11.0)

Le saline seguono l'anno (`SaltYear`): **riposo** d'inverno (la pioggia lava le caselle, il sale si vende), **cura** a marzo e aprile (il fango, gli argini), **acqua** a maggio e giugno (dalla fridda alle caselle calde, sempre più rosa), **raccolta** a luglio e agosto, **tegole** a settembre e ottobre. Che cosa si vede:
- sulle aie aperte il cumulo cresce un giorno dopo l'altro, poi si copre di tegole da un capo all'altro, e d'inverno sparisce quando è venduto; i cumuli sempre coperti restano di scorta;
- nelle caselle bianche le file di mucchietti avanzano con i giorni della raccolta;
- il primo giorno della raccolta la Gazzetta cerca braccia, l'ultimo dice com'è andata: il vento asciutto fa l'annata buona, l'aria ferma quella magra.

**Il turno da salinaro** (`usi/Salina`). Nelle ore fresche della raccolta (6–11 e 16:48–19:24, mai di domenica) un salinaro dà la pala e una casella vicino a un mulino: ventiquattro lastre di crosta. Un colpo la rompe; si aspetta che si stacchi; il secondo la alza. Chi ha fretta, o dà il terzo, buca la **mamma caura**, il fondo duro che impiega anni a formarsi. A fine turno si fanno i conti: 1,50 € a cesta, meno i buchi, un premio a chi non ne fa, e un pacco di sale per casa. Tutto l'anno si può chiedere a un salinaro come va la salina. Il cottimo e le cifre sono nostri.

## Marineria: i pescherecci all'alba (v0.5.0)

Ogni mattina tra le 4 e le 9:30, tranne nei giorni di maestrale, fino a cinque delle barche ormeggiate vicino ai giocatori lasciano l'ormeggio (`FishingFleet`; studio [studi/TRAPANI.md](studi/TRAPANI.md), idea 8). Su ognuna sale un pescatore del censimento che rema; la barca prende la direzione con più mare libero davanti (da 30 a 70 blocchi in linea retta, senza moli né scogli), si ferma al largo a pescare e dalle 7:30 torna allo stesso ormeggio, dove il pescatore scende: alle 11 è al mercato, come nella sua routine. Se qualcosa va storto, alle 10:30 ogni barca è comunque di nuovo al suo posto. Amministratori e autotest: `/trapani evento pesca` e `/trapani evento rientro`.

**Il pesce al rientro (v0.11.0).** Nei giorni in cui le barche escono, dalle 8:10 alle 11:30 cinque banchi vendono il pescato sulla banchina dei pescherecci, in via dei Gladioli (`Fairs.LANDING`): dietro ci sono pescatori del censimento, davanti pensionati, casalinghi e ristoratori; un militare della Capitaneria guarda che cosa arriva. Costa meno che in pescheria. **Il prezzo segue il mare** (`Marineria.price`): più giorni le barche restano in porto, più il pesce rincara (fino a quasi il doppio), in pescheria, al mercato e sui cartellini delle vetrine; quando escono da giorni, scende.

**Il fermo per il caro gasolio.** Un anno su tre, per tre giorni di settembre (19-21 del ciclo), la marineria si ferma tutta, come nel 2026: nessuna barca, prezzi alle stelle, e dalle 9 alle 12:30 il presidio dei pescatori davanti alla Capitaneria, con lo striscione (`Fermo`). Il giocatore può firmare per loro. La Gazzetta segue la vicenda fino all'accordo. Nessuno ha torto, nella mod: è un mestiere che non sta più nei conti.

## Vento del giorno: scirocco e maestrale (v0.4.0)

Ogni giorno di gioco ha il suo vento, uguale in tutti i mondi (`CityWeather`, coperto da `CityWeatherTest`): quasi sempre calmo, circa un giorno su otto di **scirocco** e uno su sei di **maestrale**, il vento più frequente a Trapani (fonti in [studi/CULTURA_SICILIANA.md](studi/CULTURA_SICILIANA.md), sezione 6).

- **Scirocco**: dalle 8 alle 20 la sabbia del Sahara resta sospesa nell'aria attorno ai giocatori all'aperto (polvere color sabbia che si muove piano; al chiuso niente); la controra dura fino alle 18: chi è libero resta a casa con le persiane chiuse, passeggiate, spesa e visite aspettano la sera, mentre lavoro e scuola continuano; la Gazzetta della Falce annuncia il caldo; nelle chiacchiere «C'è sciroccu», «Chi càvuru!».
- **Maestrale**: folate da nord-ovest vicino ai giocatori, notizia del mare mosso, battute sul vento e sulle barche in porto.

Amministratori e autotest: `/trapani meteo scirocco|maestrale|calmo` impone il vento del giorno. Non c'è ancora una foschia vera nel cielo: il motore della 26.4 non permette di cambiarla senza modificare il codice del gioco.

### La pioggia del giorno (v0.11.0, fase 20 [PV-40])
`MeteoDelGiorno` mette in cielo il tempo che `core/provincia/Tempo` dà al giorno: comincia e finisce alle ore di `Allerte.pioggia`, con i tuoni sopra i 28 mm. Cambia il cielo solo nei momenti in cui deve cambiare, così chi usa `/weather` lo tiene fino al passaggio dopo; con `advance_weather` spento non tocca niente. Con la pioggia chi passeggiava resta a casa (più piove, più gente) e gli altri aprono l'ombrello, ognuno sempre il suo (`Abitudini`). Le allerte, le strade allagate e i volontari sono in [PROVINCIA.md](PROVINCIA.md#le-allerte-meteo-e-la-protezione-civile-pv-40).

## Campane (v0.3.0)

Le campane delle chiese reali del centro (Cattedrale di San Lorenzo, Purgatorio, Collegio dei Gesuiti, Santuario dell'Annunziata, San Francesco, Sant'Agostino, San Domenico) suonano dodici rintocchi a mezzogiorno e sette alle 19, lenti e profondi, per i giocatori entro 160 blocchi (`ChurchBells`). Una chiesa che sta già suonando non ricomincia.

## Memoria

App **Memoria** del telefono: **schede documentarie** sulle vittime innocenti delle mafie nel Trapanese (Vito Lipari, Gian Giacomo Ciaccio Montalto, Barbara Rizzo Asta con i figli Giuseppe e Salvatore, Alberto Giacomelli, Mauro Rostagno, Giuseppe Montalto), con data, luogo, poche righe di fatti e **le fonti** (articoli di testate giornalistiche, Libera, Wikipedia), apribili nel browser dopo una conferma.

**App Storia (v0.4.0).** Accanto alla Memoria, l'app **Storia** raccoglie «la Trapani che non c'è più»: schede brevi scritte per il gioco dai fatti dello studio [studi/TRAPANI.md](studi/TRAPANI.md), ciascuna con le fonti (`memoria/client/resources/assets/trapani_mafia/memoria/storia.json`); quattro portano a luoghi della mappa (Colombaia, Giudecca, Torre dell'Orologio, Mura di Tramontana) con la stessa indicazione discreta della Memoria. Dove le fonti non concordano (le incursioni del 1943, i morti del 1976) il testo lo dice.

**Luoghi della città (v0.3.0).** Sotto ogni scheda compaiono le vie, le piazze e le scuole della mappa che portano il nome completo della persona, secondo OpenStreetMap: Piazza Giangiacomo Ciaccio Montalto e l'istituto comprensivo a lui intitolato, Viale Barbara Rizzo Giuseppe e Salvatore Asta, Piazzetta e Largo Alberto Giacomelli, Piazza e Via Mauro Rostagno, con la distanza. Toccandone una il telefono si chiude e in basso sullo schermo resta un'indicazione discreta (nome, freccia, metri) che sparisce all'arrivo; sulla mappa del telefono questi luoghi sono segnati in grigio. Nessun premio: è un modo per andare a vedere. Solo dediche certe: «Piazza Giuseppe Montalto» (a Erice) e l'istituto comprensivo «Giuseppe Montalto» restano fuori finché la dedica non è verificata, perché la piazza a lui intitolata documentata dalle fonti è a Palma (Misiliscemi).

Regole della sezione (`memoria/client/resources/assets/trapani_mafia/memoria/vittime.json`):
- è fuori dal gioco: nessuna ricompensa, nessuna missione, nessun legame con le organizzazioni immaginarie;
- solo fatti riportati dalle fonti indicate; i nomi di autori e mandanti non compaiono;
- ogni scheda deve avere almeno una fonte `https` (verificato dall'autotest);
- per aggiungere una scheda servono fonti verificabili; correzioni e integrazioni dei familiari e delle associazioni hanno la precedenza.

La nota finale ricorda la Giornata della memoria e dell'impegno del 21 marzo (legge n. 20 dell'8 marzo 2017), che nel 2025 si è tenuta a Trapani.

## La Marina la sera (v0.11.0, fase 16)

Il venerdì e il sabato dalle 21:30 a mezzanotte un giovane su tre tra i 16 e i 30 anni, fuori dalle organizzazioni (sorteggiato ogni sera), scende al mare: il Lungomare Dante Alighieri o il fondo di Via Torrearsa vicino al Mercato del Pesce, a gruppetti di amici distanti qualche metro (`Movida`). Una granita, una limonata, l'aria della sera: niente da bere che non sia quello.

## La voce in strada (v0.11.0, fase 16)

Con `gameplay.proximityChat` maggiore di 0 nella configurazione, in città la chat arriva solo ai giocatori entro quei blocchi, come una voce in strada (`core/Prossimita`); chi parla da solo lo sa («Nessuno ti ha sentito»). Comandi e messaggi del telefono non cambiano. Spenta di serie.

## La parola data (v0.11.0, fase 16)

Con un residente che ha almeno 25 di simpatia per il giocatore (non della sua famiglia) compare «Le serve qualcosa? Se vuole passo io a prenderlo» (`Favori`). Il vicino chiede una cosa della spesa che si trova nei negozi (un chilo di semola, il sale delle saline, il caffè macinato, i pomodori, il basilico, la ricotta, le busiate, le mandorle: sempre la stessa in un giorno) e nasce la missione «La parola data», con la sua casa come meta e la scadenza a domani. Chi gliela porta (l'opzione «Ecco…» compare quando la si ha con sé) è rimborsato di € 4, guadagna 6 di simpatia e di fiducia e il ricordo «parola mantenuta»; chi non passa in tempo perde 8 di fiducia e 3 di simpatia, con il ricordo «parola mancata». Un favore alla volta, un vicino una volta al giorno.

## Le cronologie giudiziarie nella Memoria (v0.11.0, fase 13)

Sotto tre schede della Memoria, «La cronologia giudiziaria»: per Gian Giacomo Ciaccio Montalto, per la strage di Pizzolungo e per Mauro Rostagno otto tappe ciascuna (date come le danno le fonti, solo l'anno dove le fonti non concordano), il ruolo dei familiari parte civile e le fonti cliccabili (`memoria/cronologie.json`, letto da `MemoriaClient`; ogni cronologia si aggancia alla scheda con lo stesso nome). Nessun nome di imputati, condannati o mandanti: «due capimafia», «gli imputati»; i nomi che compaiono sono quelli delle vittime, del magistrato Carlo Palermo e di Margherita, già nelle schede. `ContenutiTest` controlla il file con i nomi bloccati. I fatti su cui le fonti non concordano sono rimasti fuori.

## Le leggende alle Mura (v0.11.0, fase 16)

Ogni sera dalle 17:30 alle 20 un anziano in pensione del centro storico (tra i 70 e gli 85 anni, sempre lo stesso) va a sedersi al Bastione Conca, sulle Mura di Tramontana (`Leggende`). A chi gli chiede «Mi racconta una leggenda di Trapani?» racconta una delle cinque storie: la falce di Cerere caduta in mare che fece la città (Drepanon), i buoi che non vollero più muovere la Madonna di Trapani dai Carmelitani, Erice figlio di Venere e la lotta con Ercole, le «donne di fora» (le belle signore che di notte portano fortuna alle case pulite), la sentinella che le notti di tramontana chiama ancora l'ora. Folklore raccontato con garbo, battute da rivedere con un parlante.

## Il torneo dei rioni (v0.11.0, fase 16)

Il giorno 20 di ogni ciclo, dalle 15:30 alle 19, quattro quartieri (scelti per ciclo tra gli undici della città) giocano sul campo più grande della mappa (`Torneo`): un ragazzo o una ragazza su quattro tra i 14 e i 24 anni di quei quartieri scende in campo, la sua squadra nella sua metà, e un vicino su venticinque guarda dai bordi. La mattina la Gazzetta annuncia il torneo; la sera il telefono dà il risultato (due semifinali e la finale, decise dal ciclo). Si gioca per il quartiere: niente soldi, niente scommesse.

La **palestra popolare** è un uso nuovo dei beni confiscati (`CasaComune`, `CivicFeature.CALL_USES`): aperta dalle 17 alle 21 dal lunedì al sabato, arredata come una palestra, seguita da pensionati in forma, studenti e disoccupati; per `Giovani` conta tra i servizi che abbassano il rischio di reclutamento nel quartiere.

## Il caldo e l'ambulatorio (v0.11.0, fase 16)

**Il caldo** (`Calore`): nei giorni d'estate e in quelli di scirocco, dalle 13 alle 16:30, chi sta sotto il cielo aperto (non in acqua, non sotto un tetto) si stanca e ha fame più in fretta; una volta al giorno il gioco lo dice. Una granita (di mandorla o di limone) tiene lontano il caldo per otto minuti di gioco.

**L'ambulatorio** (`Ambulatorio`): a un medico o a un infermiere si può chiedere «Dottore, mi può dare un'occhiata?». Chi è ferito o ha addosso un effetto dannoso viene curato (salute piena, effetti dannosi via) e paga il ticket di € 18, o è esente se non ha i soldi; chi sta bene viene rimandato a casa, senza pagare.

## Le consegne a domicilio (v0.11.0, fase 16)

`/trapani ordina <piatto>` (`Consegne`): quattro arancine (€ 10), due pani cunzati (€ 12), le busiate al pesto (€ 14) o tre cannoli (€ 9), consegna compresa, dalle 11 alle 21:30. Si paga subito; uno dei sei fattorini della città (giovani tra i 18 e i 30 anni senza altro lavoro) si mette in cammino verso il giocatore e lo segue dove va; a meno di tre blocchi gli consegna l'ordine. Se in due ore non lo trova, i soldi tornano indietro.

## Le prenotazioni (v0.11.0, fase 16)

A un ristoratore si può chiedere, prima delle otto di sera, «Mi tiene un tavolo per stasera alle nove?» (`Prenotazioni`). Chi arriva a meno di dieci blocchi dal ristorante tra le 20:45 e le 21:30 cena: il cùscusu di pesce e il conto di € 25 (o «pagherai la prossima volta», se non ha i soldi), e il padrone gli vuole un po' più bene. Chi non viene trova il tavolo rimasto vuoto: la casa se ne ricorda (fiducia −5, il ricordo «tavolo vuoto»).

## I guasti da riparare (v0.11.0, fase 16)

Ogni mattina dalle 7 due tubature si rompono sotto due vie del centro (scelte per giorno tra Via Torrearsa, il Corso, Via Garibaldi, Via Fardella, Via Staiti, Viale Regina Margherita e il Lungomare): spruzzi e acqua che scorre si vedono da vicino (`Guasti`). Chi passa a meno di cinque blocchi riceve «[Segnala al Comune]» (o `/trapani segnala`): la segnalazione vale +2 di stima della città, e due dei quattro operai del Comune ci vanno a piedi e la riparano entro un'ora. Quello che nessuno segnala lo aggiusta il turno di notte.

## L'enigma del cùscusu (v0.11.0, fase 16)

Una nonna di San Pietro (oltre i 75 anni, sempre la stessa) non dice a nessuno il segreto del suo cùscusu (`Enigma`), ma racconta che tre persone ne sanno un pezzo: la vicina di casa, che ne sente l'odore da quarant'anni (il brodo di scorfano), un pescivendolo qualsiasi (la cannella, un pizzico), il parroco che lo mangia a Pasqua (l'alloro, tolto prima di servire). I pezzi raccolti stanno nel profilo; con tutti e tre, alla nonna si può ripetere il segreto: una pentola di cùscusu (tre porzioni), la sua benedizione e un ricordo. Una volta per giocatore.

## Le scene di vicinato (v0.11.0, fase 16)

Ogni mezzo minuto circa, accanto a un giocatore, due residenti che abitano vicini (porte entro venti blocchi) e si trovano a meno di quattro blocchi l'uno dall'altro possono recitare una scena di quattro battute, alternate ogni tre secondi con le nuvolette (`Scenette`): i panni che sgocciolano sul balcone di sotto, il motorino davanti al portone, il gatto che ha mangiato le sarde, chi porta la vara quest'anno, la radio della partita nella controra. Al massimo due scene insieme, la stessa coppia non più di una volta al giorno.

**Scene a tre voci**: se accanto ai due c'è un terzo vicino (a meno di quattro blocchi da uno dei due, vicino di casa di almeno uno), la scena è per tre, in sei battute, e l'ordine di chi parla è scritto per ogni scena (`Scenette.VOICES`: chi ha cominciato parla per primo, nessuno due volte di fila): la macchina in doppia fila davanti al portone, il pacco del corriere lasciato alla vicina sbagliata, la partita del Granata persa in casa, lo scirocco e i panni («me lo dice il ginocchio»), i prezzi del mercato del giovedì, il cane del terzo piano. Le battute sono `trapani_mafia.scenette3.<scena>.<battuta>` nelle tre lingue (`ScenetteTest`).

## Il prezzo dell'amicizia (v0.11.0, fase 16)

Una volta al giorno, dalle 11, a un giocatore su quattro scrive sul telefono un amico a corto di soldi (un residente senza lavoro, in pensione o studente, con almeno 40 di simpatia per lui, una volta per ciclo): «mi presteresti € 50? Te li ridò sabato» (`Amicizia`). Di persona, il giocatore presta (simpatia +4) o dice di no (−2, «capisco»). Il sabato dopo, quattro volte su cinque i soldi tornano, con un caffè e +6 di fiducia; la quinta no, e l'amicizia resta: anche questo è il suo prezzo.

## L'uscita da scuola (v0.11.0, fase 16)

Dal lunedì al venerdì, nei giorni di scuola, la campanella suona alle 8:30 e all'una in ogni scuola vicina a un giocatore (`Scuola`). Dalle 12:45 all'una davanti alla scuola di ogni bambino tra i 6 e gli 11 anni (nel censimento sono studenti) aspetta uno dei genitori, sempre lo stesso (scelto dal bambino), e la strada si riempie: l'ora dell'uscita.

## La regata dei gozzi (v0.11.0, fase 16)

Il giorno 14 di ogni ciclo, se non c'è maestrale, quattro equipaggi dei quartieri corrono con i gozzi davanti al Lungomare Dante Alighieri. `events/regata/Corsa` è la gara intera come funzione pura del giorno e dell'orologio: il percorso (dal centro del Lungomare il mare aperto più vicino, una linea dritta di 200 blocchi lungo la costa, girata e spostata finché le quattro corsie, sette blocchi l'una dall'altra, con lo spazio dei remi, sono tutte acqua), i quartieri in gara, quanto è avanti ogni barca a ogni tick (la forza dell'equipaggio, tra 0,94 e 1,06 dell'andatura di tre metri al secondo, e i suoi strappi, senza mai tornare indietro) e chi taglia il traguardo per primo. Le barche (`GozzoRegataEntity`, mai salvate) si allineano alle 17:45, partono alle 18 e arrivano in circa un'ora e venti di gioco; chi vince alza i remi, gli altri si fermano, e il telefono di tutti dice il quartiere vincitore. Il pubblico sta sul tratto di Lungomare davanti al percorso.

Il gozzo da gara è un progetto Blockbench fatto con il MCP da `tools/gen_regata.py` (`art/blockbench/regata/gozzo_regata.bbmodel`): sei metri a doppia punta, lo scafo nel colore dell'equipaggio con la linea bianca e il rosso sotto l'acqua, quattro vogatori rivolti a poppa con un remo ciascuno a lati alterni, il timoniere con la barra; le clip «fermo», «voga» (la presa, la palata, il ritorno) e «festa» (remi alzati). Geometria e clip passano nella mod così come le esporta il MCP (`RegataModels`).

Prove: `RegataTest` (il percorso è in mare con la prima corsia più vicina al molo, nessuna barca torna indietro, tutte arrivano prima che si sbaracchi alle 19:30, in 40 regate vince ogni corsia).

## La partita del Drepanum Basket (v0.11.0, fase 16)

La domenica fuori dall'estate il Drepanum Basket, squadra inventata in granata e oro, gioca al Palasport contro una squadra ospite, inventata anche lei (Libertas Peloritana, Pallacanestro Iblea, Cestistica Nebrodi, Aquile dello Stretto, Virtus Belìce, Folgore Madonie). `events/basket/Partita` è la partita intera come funzione pura del giorno e dell'orologio: dalle 17:45 il riscaldamento, dalle 18 alle 20 quattro quarti di cinque possessi; in ognuno chi ha la palla palleggia fino all'altra metà mentre gli altri prendono posto (la punta, le ali, l'angolo, il post), passa a un compagno che tira; il pallone vola al canestro, entra o rimbalza sul ferro; i difensori stanno tra il loro uomo e il canestro, gli arbitri lungo i lati. Il punteggio è quello di una partita vera (ogni possesso visto ne vale qualcuno che non si vede) e alla fine vince chi dice la Gazzetta del lunedì. In campo ci sono `CestistaEntity` e `PalloneEntity`, mai salvati: dieci giocatori e due arbitri, fatti con il MCP di Blockbench da `tools/gen_cestisti.py` (maglie con i numeri, clip attesa, corsa, palleggio, tiro, passaggio, difesa, festa, fischio). Chi è dentro il Palasport vede il tabellone nella barra in alto; il pubblico (uno su trenta, tra i dieci e i settantacinque anni) sta sugli spalti; alla fine il telefono di tutti dà il risultato.

Prove: `PartitaTest` (il punteggio non scende mai e finisce come dice la notizia, la squadra vince circa la metà delle volte, tutti restano in campo a meno di un blocco a tick, il pallone è nelle mani di chi palleggia e arriva al ferro), `BasketTest` (con `TRAPANI_BASKET` scrive le figure della partita per le anteprime).

## La musica della città e l'autoradio (v0.11.0, fase 16)

`tools/gen_musica.py` compone e suona da zero, campione per campione, cinque brani originali: le corde pizzicate (Karplus-Strong) di chitarra e mandolino, le ance di una fisarmonica, un tamburello, un contrabbasso, un tappeto d'archi, una campana, una batteria. La **tarantella** (6/8 in la minore armonica, forma A A B A) per le sere di festa; la **marina** (arpeggi di chitarra in re minore, la fisarmonica sopra, le onde sotto) per la sera vicino al mare; la **notte** (quattro accordi lenti e una campana ogni tanto); l'**inseguimento** (un ostinato in mi con la terza alzata e la batteria) per chi ha almeno due stelle; la **sigla** di Radio Tramontana. Sono nel `sounds.json` comune, in streaming, sul volume della musica.

Sul client `events.client.Musica` sceglie il brano con le regole di `Colonna` (prima l'inseguimento, poi la festa la sera, il mare la sera, la notte all'aperto; altrimenti la musica del gioco), lo fa entrare e uscire in dissolvenza e intanto tace la musica del gioco. `audio.situationalMusic` la spegne.

In macchina il tasto **R** gira la manopola dell'autoradio: spenta, **Radio Tramontana** (i brani della città con la sigla tra l'uno e l'altro e le battute del conduttore sullo schermo), **Radio Ficodindia** (il notiziario della provincia, fase 25), **i dischi** (il primo che hai nell'inventario, come in un jukebox).

Dal 25 dicembre 2026 la stazione è **del mezzo** (`vehicles/Radio`, NC3-127): la decide il server, viaggia con il mezzo e la sentono tutti — chi è a bordo piena, chi è fuori più piano, da non più di tre mezzi insieme (`vehicles.client.Autoradio`). Un'auto della città su otto ha la radio accesa. Tace nei giorni di lutto e a meno di sessanta blocchi da una vara. Brani e battute non tornano prima di essere passati tutti (`core/Giro`, NC3-348). `audio.otherRadios` (0–100) regola le radio degli altri. Mentre la tua suona, la musica della città aspetta.

Prove: `ColonnaTest` (il brano giusto al momento giusto, ogni brano c'è ed è nel `sounds.json`), `RadioTest`, `GiroTest`.

## Le nascite (v0.11.0, fase 16)

Il censimento vive: nei giorni 6 e 20 del ciclo nasce un bambino, circa quanti ne nascono a Trapani in un anno per una città di questa grandezza (`Nascite`). La madre è una donna tra i 24 e i 42 anni, sposata, di nessuna organizzazione, scelta dal giorno; il bambino entra nel censimento (`Census.add`) con i genitori, la casa della madre e il cognome del padre, e i genitori lo hanno tra i figli. Per una settimana il fiocco rosa o azzurro (pezzi fatti nel MCP di Blockbench da `tools/gen_fiocchi.py`) sta sul muro accanto al portone, la Gazzetta dà la notizia e chi parla con i genitori può fare gli auguri (+6 di simpatia). Le morti di vecchiaia sono quelle del lutto. Prove: `NasciteTest`.

## Chi arriva e chi parte (v0.11.0, fase 16)

`Traslochi` fa vivere il censimento anche nei trasferimenti. I giorni 10 e 24 del ciclo, due giovedì, arriva una famiglia (`arrivals`): l'origine viene da `Origini.ofArrival` — resto della Sicilia, rientro dall'estero o dal Nord, resto d'Italia o un paese straniero, circa quattro su dieci — i nomi da quelli del suo paese, la casa è un appartamento nuovo in un palazzo dove abita già qualcuno, il lavoro è quello di un altro cittadino dello stesso mestiere (i figli vanno nella scuola dei coetanei). I giorni 13 e 20, due domeniche, parte un giovane tra i 19 e i 34 anni senza coniuge né figli, fuori dalle organizzazioni, dai ruoli del censimento, dalle divise e dalle famiglie dei giocatori (`leaver`); il motivo e la città (lavoro in informatica a Milano, università a Bologna, un concorso vinto in Lombardia, l'ospedale a Londra…) sono quelli del giorno. All'una chi parte esce dal censimento attivo (`alive = false`, ma resta tra «chi è partito» con città e motivo, non tra i morti).

La mattina del trasloco, dalle 9 alle 13, il furgone (`FurgoneEntity`, modello e clip «chiuso» e «aperto» fatti nel MCP di Blockbench da `tools/gen_furgone.py`) parcheggia sul lato destro della via più vicina al portone (`park`), le porte si aprono e lasciano vedere il carico; tre blocchi di scatoloni (`tools/gen_traslochi.py`: la pila, lo scatolone chiuso, quello aperto con i libri) aspettano sul marciapiede e vengono tolti alla fine; chi trasloca ha l'attività `TRASLOCO` e va avanti e indietro tra il retro del furgone e il portone con la scatola in braccio (accessorio `scatola_trasloco`, gesto `PORTA`); all'una le porte si chiudono e il furgone riparte seguendo la linea della strada (`along`), restando dal suo lato. Il giorno di una partenza i genitori aspettano sulla porta e salutano con la mano.

Chi passa può dare una mano: il giorno di un arrivo prende uno scatolone dal furgone e lo porta a chi trasloca; il giorno di una partenza se lo fa dare e lo mette nel furgone; dopo tre scatoloni la famiglia ringrazia (simpatia e fiducia, e il ricordo «aiuto_trasloco»). Con chi è arrivato da meno di otto giorni c'è «Benvenuto a Trapani!», e la risposta dice da dove viene (`trapani_mafia.trasloco.da.<origine>`); con chi parte «Buon viaggio!»; con i genitori di chi è partito «Come sta…?». La mamma del giocatore, se abita vicino, scrive che sono arrivati vicini nuovi; il giorno 28 la Gazzetta racconta la città che cambia. Nessuno trasloca in un giorno di festa (`festa`): né a Pasqua, né per San Silvestro. Prove: `TraslochiTest`, `OriginiTest`; nel gioco `parte Vicini`.

## Scene del momento e nuvolette (v0.11.0, fase 16)

Oltre alle scene numerate, due vicini che si incontrano recitano due volte su tre, quando ce n'è una adatta, una scena del momento (`Scenette.SITUAZIONI`, `situations`): il maestrale che ferma gli aliscafi (nei giorni di maestrale di `CityWeather`), il pesce del mattino (dalle 7 alle 12, non la domenica), la banda che prova per i Misteri (nella Settimana Santa e il venerdì della scinnuta), i figli lontani (ad agosto e a dicembre, o quando uno dei due ha un figlio partito, `Traslochi`), la nave da crociera (nei giorni della nave), la granita (le sere d'estate), il prezzo del pane (la mattina), la tonnara di Bonagia (tra due anziani), l'università (tra due ragazzi). Mai per genere. Le nuvolette (`core.Nuvolette`) vanno a capo a trentadue lettere, tre righe per pagina, e girano pagina ogni tre secondi; il sottotitolo sotto ha due righe; `dialogue.bubbles` le spegne, `dialogue.bubbleRange` dice fino a dove si vedono (la metà con `accessibility.reduceEffects`). Prove: `ScenetteTest`, `NuvoletteTest`.

## La scuola che funziona (v0.11.0, fase 16)

`Scuola` suona la campanella anche per la ricreazione (10:30 e 10:45), quando i bambini della primaria escono nel cortile, sparsi davanti alla scuola. Il giorno 8 del ciclo (in primavera, quando le scuole sono aperte) per ogni scuola con almeno sei bambini dagli 8 ai 10 anni e una maestra va in gita una classe (`trips`): fino a sedici bambini, scelti dal ciclo, col cappellino rosso (`CitizenAccessories.part`), dietro una o due maestre con l'opuscolo; partono alle 9:15 per il monumento più vicino tra Torre di Ligny, Palazzo Senatorio, Santuario dell'Annunziata, Mercato del Pesce e Cattedrale (dei due più vicini, quello del ciclo), lo visitano in file da quattro dalle 9:55, ripartono alle 11:35 e sono a scuola per l'una. Ai genitori di un bambino della primaria si può chiedere «Come va a scuola…?»: rispondono con i voti dell'ultima verifica in italiano e matematica (`marks`, dal 4 al 10, ogni bambino con la sua inclinazione), orgogliosi, contenti o preoccupati ma affettuosi, oppure che oggi è in gita. Prove: `ScuolaGitaTest`. Anteprima: `tools/preview_gita.py`.

## Uscire in comitiva (v0.11.0, fase 16)

`Comitiva`: dalle 18:30 alle 22:30 a un amico (simpatia almeno 30, tra i 16 e i 50 anni, fuori dalle organizzazioni) si può chiedere «Stasera usciamo in comitiva?». Una volta su quattro non può (domani lavora presto); altrimenti chiama fino a due persone (`companions`: i suoi amici, poi vicini della sua età) e dà appuntamento nel posto da passeggio più vicino al giocatore, dove vanno ad aspettarlo. Quando il giocatore arriva la comitiva lo segue parlando con le mani (`CHIACCHIERA`), ogni quarantacinque secondi qualcuno dice la sua (otto battute), vicino a un bar o a una gelateria il giocatore può offrire un giro di granite (€ 2,50 a testa, simpatia +4 a ciascuno); alle 23:30, con la buonanotte o se il giocatore si allontana per un minuto la serata finisce, con un saluto, simpatia +3 e il ricordo «comitiva». Prove: `ComitivaTest`. Anteprima: `tools/preview_comitiva.py`, con la nuova luce «sera» di `tools/preview_strada.py`.

## I corrieri e gli armadietti dei ritiri (v0.11.0, fase 19 [UL-9, UL-10])

`corrieri/GiroCorrieri` (puro): le tre ditte inventate, gli orari dei giri (dal lunedì al venerdì dalle 8 alle 18, il sabato fino alle 13), i giorni lavorativi di viaggio secondo la provenienza (provincia uno, Sicilia due, continente tre, i più numerosi), l'ordine delle tappe dalla più vicina, la durata di un giro, l'esito di una tappa (in mano, dal vicino, all'armadietto: un pacco non sparisce mai). `corrieri/ArmadiettoRitiri` (puro): ventiquattro celle, il codice di quattro cifre mai uguale a un altro in uso, sette giorni, il promemoria al quinto, il reso.

`corrieri/Corrieri`: il catalogo (oggetti della mod che i negozi non vendono, prezzi del gioco, 4,90 euro di spedizione), l'ordine dall'app «Pacchi» (`client/PacchiApp`, con i pagamenti nel registro) o con `/trapani pacco <cosa>`, `/trapani pacchi` per lo stato; i pacchi salvati nel mondo; il furgone (`corrieri/CorriereEntity`, `client/CorriereRenderer`, modello `tools/gen_corriere.py` nel MCP di Blockbench con tre livree) che arriva lungo la strada (`world/RoadWalk`), si ferma in doppia fila, apre il portellone (suono `portellone_corriere`); il corriere, un operaio o un autista della città, scende con la scatola in braccio e suona il citofono (`citofono_corriere`), poi torna e il furgone riparte; l'esito con il telefono che lo dice; il vicino che tiene il pacco e lo restituisce parlandoci; gli armadietti (`armadietto_ritiri`, `tools/gen_armadietti.py` nel MCP) messi una volta sul marciapiede alla stazione, in Via Fardella e in Via Ammiraglio Staiti; il ritiro con un clic, il codice digitato e il bip; i promemoria e i resi una volta al giorno; i furgoni degli altri davanti ai portoni vicino ai giocatori nelle ore dei giri. Prove: `GiroCorrieriTest`. Anteprima: `tools/preview_corrieri.py`.

## La posta e il postino (v0.11.0, fase 19 [UL-11])

`posta/SportelloPosta` (puro) legge `data/trapani_mafia/servizi/posta.json`: gli orari dell'ufficio e del postino, le tariffe (pacco, raccomandata, commissione del bollettino), le bollette di chi ha casa (luce, acqua, TARI) ogni sette giorni del gioco con dieci giorni per pagarle e la mora del cinque per cento dopo, il lunedì delle pensioni con la fila tripla (`queue`), il giro del postino (trenta cassette intorno all'ufficio, ognuna una volta, una ogni minuto e mezzo).

`posta/Posta`: il postino, un impiegato della città sempre lo stesso, con l'attività `POSTA` e la borsa gialla (`Accessorio.BORSA_POSTINO`, `tools/gen_accessori.py`), che il programma della giornata porta di porta in porta; il suono `cassetta_posta` quando arriva a una porta; le bollette che arrivano e che il postino porta, dette sul telefono (a chi abita fuori dal giro dopo il giro); lo sportello di qualunque ufficio postale (i bollettini con la commissione e la mora, il pacco a un altro giocatore con l'oggetto in mano, che parte con i corrieri, `Corrieri.send`, la raccomandata); le cassette rosse `cassetta_postale` (`tools/gen_posta.py` nel MCP) messe una volta accanto agli uffici. Prove: `SportelloPostaTest`. Anteprima: `tools/preview_posta.py`.

## I rifornimenti del mattino (v0.11.0, fase 19 [UL-12])

`forniture/Rifornimenti` (puro): per ogni tipo di bottega il fornitore (inventato, con il nome di quello che porta), i giorni e la fascia del mattino (i giornali all'alba anche la domenica, i dolci per i bar alle sei e mezza, la frutta alle sette, il pesce, la carne il martedì e il venerdì, le bevande il martedì, i tabacchi il giovedì), la tolleranza dei vigili fino alle nove e mezza, la parte della merce che arriva senza la bolla firmata (metà del fresco, l'ottantacinque per cento del resto). `forniture/Forniture`: il furgone (`CorriereEntity` con la quarta livrea «Forniture Alimentari» di `tools/gen_corriere.py`) davanti alle botteghe vicino ai giocatori all'ora loro, l'autista che porta le casse due volte con il suono `carrello_casse`; alle botteghe dei giocatori l'avviso sul telefono e la bolla da firmare parlando con l'autista; senza firma `economy/shop/ShopStock.refill` dà quel giorno meno merce. Prove: `RifornimentiTest`. Anteprima: `tools/preview_forniture.py`.

## I camion del traghetto al porto (v0.11.0, fase 19 [UL-27])

`porto/TrafficoPorto` (puro): il traghetto della notte (si imbarca la sera, partenza alle 19, arrivo alle 5), la stiva di dodici camion, quanti camion (sei nei giorni feriali, tre la domenica, due in più d'estate), dove aspettano (due file davanti alla poppa, un camion ogni sedici blocchi), quando entrano in coda, salgono e scendono, la fase dell'ora. `porto/PortoMerci`: vicino ai giocatori, i camion (`porto/CamionEntity`, `client/CamionRenderer`, modello `tools/gen_camion.py` nel MCP di Blockbench, tre colori di teloni) lungo la banchina fino alla poppa del «Drepanum» (`world/gen/monument/Traghetto`, la nave di blocchi del porto), su per la rampa, la sirena delle 19 (`sirena_nave`), lo sbarco del mattino. Limite: la nave di blocchi non si muove; il percorso dei mezzi pesanti per la città è da fare. Prove: `TrafficoPortoTest`. Anteprima: `tools/preview_porto.py`.

### Il percorso dei mezzi pesanti (v0.11.0, fase 19 [UL-27])

`Pesanti` (world, puro) dice per quali vie passano gli autocarri: mai per il centro storico, tranne via Ammiraglio Staiti e viale Regina Elena lungo il porto, mai per il lungomare; le vie piccole solo se non c'è altro. `StreetGraph.heavy` è la rete che ne viene: dalla fine dell'autostrada al porto 6,2 km, dalla zona industriale 4,2. I cartelli blu col camion e la freccia stanno a destra di chi guida, prima di ogni svolta e ogni tanto sul dritto; il divieto all'imbocco delle vie del centro (`signs`, `closed`).

`porto/MezziPesanti`: dove un giocatore è vicino al percorso passano gli autocarri, due alla volta verso il porto dalle 15 all'imbarco, due via dal porto la mattina, uno ogni tanto nelle altre ore dei giorni feriali; aspettano ai semafori e ai cantieri come tutti. Il navigatore del telefono, per chi guida l'autocarro, usa la stessa rete (`Navigator.heavy`).

Prove: `MezziPesantiTest`. Anteprime: `tools/mappa_pesanti.py`, `tools/preview_pesanti.py`. Limite: il percorso è una scelta del gioco sulla mappa vera, non un'ordinanza del Comune.

## L'asta del pesce all'alba (v0.11.0, fase 19 [UL-28])

`pesce/AstaPesce` (puro): dieci specie con il prezzo al chilo e la stagione del ciclo (il pesce spada d'estate, il tonnetto d'autunno), i lotti di una mattina (da sei a dieci, meno col mare mosso; la partenza segue il mare e il gasolio), il tetto di ogni compratore della città (dal 5 al 35 per cento sopra la partenza), il rilancio del cinque per cento arrotondato all'euro, il lotto sotto il martelletto all'ora, chi vince, la rivendita (la stessa mattina il 130 per cento della partenza, il giorno dopo l'80, poi il 35). `pesce/Asta`: le cassette `cassetta_pesce` (`tools/gen_pesce.py` nel MCP di Blockbench) montate sulla banchina di via Carolina dalle quattro e un quarto alle sei e mezza (`world/live/SetUps`, solo sul basolato libero), il banditore e quattro compratori della città al loro posto, il dialogo col banditore (il lotto, l'offerta, il rilancio del compratore, l'aggiudicazione col suono `martelletto_asta`), la cassetta in tasca con quello che è e quanto è costata, la vendita a chi lavora in una pescheria o in un ristorante. Prove: `AstaPesceTest`. Anteprima: `tools/preview_asta.py`.

## La zona industriale e il grossista (v0.11.0, fase 19 [UL-29, UL-30])

`industria/ZonaIndustriale` (puro): l'affitto al metro quadro, la cauzione di cinque giorni, l'agevolazione della ZES (un quinto in meno nei primi quattordici giorni), quattro attività con il loro rendimento sull'affitto, la domenica chiusa, il conto di una settimana. `industria/Grossista` (puro): il listino di stagione a cassette (aglio di Nubia, pomodori, fichi d'india, mandorle, olive, basilico), gli orari dalle cinque alle nove, il prezzo d'ingrosso. Come sono fatti i capannoni è in [CITY_GENERATION.md](CITY_GENERATION.md). `industria/Capannoni`: i capannoni (edifici dentro l'area «Zona Industriale» dei dati, da 250 metri quadri in su), il cartello `cartello_affitto` (`tools/gen_industria.py` nel MCP di Blockbench) davanti a quelli vicino ai giocatori, il clic che dice tutto e fa scegliere l'attività, `/trapani capannone affitta|lascia`, il contratto nel registro delle proprietà (`RealEstateService.rentWarehouse`, tipo `capannone`, con l'incasso dell'attività e il ritorno dell'agevolazione dati da `warehouseIncome`), il magazziniere del grossista al deposito e le sue cassette in dialogo. Prove: `ZonaIndustrialeTest`, `GrossistaTest`. Anteprima: `tools/preview_industria.py`.

## Birgi e il terminal dei bus (v0.11.0, fase 19 [UL-31])

`birgi/Birgi` (puro): i passeggeri di un volo (novanta d'inverno, centocinquanta d'estate) e come vanno in città (navetta 45 per cento, taxi 20, noleggio 15), la navetta al terminal un'ora e un decimo dopo l'atterraggio e in partenza due ore e due decimi prima del volo, la coda al posteggio dei taxi, il noleggio di un giorno. `birgi/Navetta`: il gong `annuncio_navetta` e l'annuncio scritto prima di ogni navetta per l'aeroporto (`world/live/cielo/Voli.departures`), l'impiegato dell'«Autonoleggio Scirocco» al banco presso le pensiline, il noleggio con la patente B (`Autoscuola.licensed`), l'auto sul piazzale e ripresa a fine giornata (`VehiclesFeature.RECALLED`). Il posteggio dei taxi del terminal è in `vehicles/Soste` (tre taxi dopo ogni atterraggio, uno tutto il giorno). Prove: `BirgiTest`. Anteprima: `tools/preview_birgi.py`.

## Il percorso Liberty e Novecento (v0.11.0, fase 19 [UL-36])

`storia/PercorsoArchitettura` (puro): le tappe da `data/trapani_mafia/storia/percorso_liberty.json` (il nome dell'edificio nei dati, la via, gli anni, la scheda in italiano e in inglese, il dettaglio da cercare, le fonti), lo sguardo in su (entro 22 blocchi dal palazzo, inclinazione di almeno 22 gradi verso l'alto, due secondi), le tappe rimaste. `storia/PercorsoLiberty`: `/trapani percorso` avvia il percorso e manda al telefono le tappe da trovare; davanti al palazzo, chi guarda in su la facciata trova il dettaglio, legge la scheda con il link alla fonte; tutte e cinque, l'oggetto `cartolina_liberty`. Le stesse schede sono nell'app Storia (`memoria/storia.json`). Date e attribuzioni sono segnate «da verificare». Prove: `PercorsoArchitetturaTest` (ogni tappa è un edificio dei dati, con un dettaglio e una fonte). Anteprima: `tools/preview_liberty.py`.

## Il giocatore corriere (v0.11.0, fase 19 [UL-40])

`corrieri/GiroGiocatore` (puro): dieci porte entro 700 blocchi dal deposito, scelte con il seme del giorno e del giocatore, mai due alla stessa porta, nell'ordine del furgone (`GiroCorrieri.order`, la più vicina ogni volta); la paga a pacco (a mano 2,50 euro, al vicino 2, in giacenza 1,20) con il tetto di 30 euro al giorno (`earns`); tre risposte per esito (`reaction`). `corrieri/MestiereCorriere`: il deposito «Spedizioni Ponente» è un posto inventato di `OurPlaces` verso il porto, con un impiegato della città sulla porta negli orari dei giri; «Prendere un giro di consegne» dà i pacchi (`pacco_consegna`) e un motocarro azzurro di proprietà per il giorno, parcheggiato davanti al deposito e ripreso a fine giornata (`VehiclesFeature.RECALLED`); le porte da fare arrivano al telefono (`Segni`) come segnalini arancioni sulla mappa. Accovacciati entro tre blocchi e mezzo dal portone si suona il citofono: chi è in casa (attività casa, sonno, pranzo) prende il pacco, altrimenti la metà delle volte un vicino, se no l'armadietto; la paga arriva subito. Finiti gli orari dei giri, i pacchi rimasti tornano al deposito. Prove: `MestiereCorriereTest`. Anteprima: `tools/preview_corriere.py`.

## Al volante: autobus, pollicino e taxi (v0.11.0, fase 19 [UL-41])

`autisti/TurnoAutista` (puro): la corsa da prendere al terminal, la prima di una linea vera (autobus o pollicino, mai la navetta) che parte tra cinque e cinquanta minuti (`next`); il minuto a cui la corsa è attesa a ogni fermata, i minuti del giro divisi sulla sua lunghezza (`due`); i punti di puntualità (tre entro un minuto, due entro tre, uno entro sei, nessuno se in anticipo o più tardi); la paga della corsa per i punti, da metà a tutto (`pay`: 18 euro l'autobus, 12 il pollicino); il tassametro: 5 euro di scatto, 1,20 al chilometro, 40 centesimi al minuto d'attesa, 2,50 di supplemento di notte e nei giorni di festa (`tassametro`); cifre del gioco. `autisti/Autisti`: il dispatcher, un autista della città, al terminal dalle sei alle ventuno; con la patente (la D semplificata nella B) dà la corsa, il mezzo allo stallo con la linea sul display (`VehicleEntity.setDuty`, il giocatore al volante); a ogni fermata, fermi entro sette blocchi, le porte (`porte_autobus`, sintetizzato), chi sale e chi scende, i punti; la prossima fermata è un segnalino blu sulla mappa del telefono (`Meta`). Il turno in taxi: un'utilitaria bianca con l'insegna sul tetto al posteggio; le chiamate sul telefono, il cliente alla porta (segnalino giallo), il tassametro sui blocchi fatti con lui a bordo, l'incasso all'arrivo, la chiamata dopo. `autisti/NavettaBirgi` (25 dicembre 2026): la navetta dell'aeroporto con il giocatore al volante di una corriera, prima di ogni volo; si guida fino in fondo a via Libica, la provinciale è un salto dichiarato, poi l'ingresso, la fermata e l'uscita dell'aeroporto sulle strade della mappa, e il ritorno; 30 euro l'andata, 9 in più se si arriva in tempo, 24 il ritorno. Lasciato il mezzo per due minuti il turno finisce e il mezzo torna alla ditta. Negli scioperi (`Linee.sciopero`) niente corse. Prove: `TurnoAutistaTest`. Anteprima: `tools/preview_autisti.py`.

## Il camionista delle isole (v0.11.0, fase 19 [UL-42])

`porto/TurnoCamion` (puro): i carichi si prendono dalle tredici alle diciotto (`offered`); che cosa (frutta, acqua, materiali, mobili, bombole) e per quale isola (Favignana, Levanzo, Marettimo) col seme del giorno e del giocatore; la paga per l'ora in coda: 45 euro, più 15 prima dell'imbarco (`TrafficoPorto.BOARD_FROM`), niente dopo la partenza delle diciannove (`pay`, `gone`). `porto/Camionisti`: il magazziniere, un operaio della città, al deposito del grossista (`Capannoni.grossista`) nelle ore dei carichi; con la patente dà il carico e un autocarro (`VehicleType.CAMION`, id `autocarro`) parcheggiato davanti al deposito; fermi in coda entro 22 blocchi davanti alla poppa del traghetto il carico sale in stiva e il viaggio è pagato in banca; l'autocarro torna alla ditta. D'estate le istruzioni avvertono del lungomare chiuso ai mezzi pesanti: l'ordinanza `mezzi_lavoro_lungomare` ora vale per `MOTOCARRO` e `CAMION`. Dalle diciassette alla partenza tre autisti della città aspettano il traghetto al bar più vicino al porto e parlano di file, maestrale e ZTL (argomento `camionisti`). `porto/ConsegnaIsola` (25 dicembre 2026): a carico imbarcato una finestra chiede se salire: la notte è un salto dichiarato, alle 7:15 si è sulla banchina dell'isola (`Fermate`) con la merce per la bottega più adatta che la mappa ha lì (`negozio`); consegnata entro le 13, 28 euro più i 13 dell'aliscafo. L'autocarro: `tools/gen_veicoli.py` (`autocarro`), con `VeicoliMeshTest`. Prove: `TurnoCamionTest`. Anteprima: `tools/preview_camionista.py`.

## Le carrozzine (25 dicembre 2026, fase 19 [UL-39])

`residents/model/Carrozzine` (puro) dice chi gira in carrozzina: uno su sessanta oltre i settant'anni e uno su duecentottanta degli altri dai quattordici in su, sempre gli stessi, tra chi studia, è in pensione o fa un lavoro d'ufficio o di negozio. La sedia (`tools/gen_carrozzina.py`, tre colori) è disegnata da `CarrozzinaLayer` sotto chi ci sta seduto; le ruote girano con la strada e le mani spingono i cerchioni. Chi ha più di settantaquattro anni ha dietro un familiare libero o un volontario (`events/quartiere/InCarrozzina`). Agli altri, per strada, si può chiedere «Vuole una spinta?»: si prendono le maniglie e si cammina fin dove stavano andando (o a casa); accovacciarsi le lascia. Il grazie è una battuta loro, mai pietismo; simpatia e un punto di stima al giorno, niente soldi. Prove: `CarrozzineTest`.

## La giornata di un cittadino nel Diario (v0.11.0, fase 19 [UL-45])

`mobilita/GiornataCittadino` (puro): dai momenti della giornata, che cosa si fa e dove ogni dieci minuti (`moments`), i pezzi da mezzanotte a mezzanotte senza buchi né sovrapposizioni (`build`): fermi in un posto o in viaggio. Sotto i 700 metri si va a piedi (4,5 km/h); il motorino è dei giovani tra 15 e 38 anni (42 su cento), l'auto degli adulti (64 su cento), sempre gli stessi per la stessa persona; auto e motorino dormono a casa, vanno dove li si porta e tornano a casa con chi li ha usati. L'autobus è quello di una linea vera quando passa entro 380 metri dai due capi e si aspetta al massimo 25 minuti, col ritardo di quella corsa e le fermate contate; lo prendono gli anziani e chi arriva prima che a piedi. L'auto fa coda col traffico dell'ora (`ProfiloTraffico.factor`) e cerca parcheggio. Velocità e quote sono del gioco. `count` somma minuti, coda, metri e fermate.

`mobilita/DiarioGiornate`: chi ha almeno 10 di affetto col giocatore risponde a «Com'è la tua giornata?» con l'ora in cui esce, il mezzo, i minuti per strada e in coda; la sua pagina resta nel Diario (allegato `giornata_di`) e si ricalcola aprendo l'app (`Chiedi`, `Pagina`), con le feste, gli scioperi e gli impegni di quel giorno. `DiarioApp`: la striscia coi colori, la lancetta dell'ora, i viaggi uno per uno e il conto.

Prove: `GiornataCittadinoTest` (sul censimento, le vie e le linee veri: nessun buco, tutti i mezzi usati, più lenti nell'ora di punta, l'autobus vero per chi è anziano, l'auto dov'era rimasta). Anteprime: `tools/grafico_giornata.py` (cinque trapanesi a confronto) e `tools/preview_diario.py` (la pagina sul telefono).

## Le chiese e i giorni grandi (v0.11.0, fase 23)

Portoni, galateo, certificati, compari, centro di ascolto, spesa sospesa, cimitero e calcio balilla vero sono in [PARROCCHIE.md](PARROCCHIE.md).

- `world/guide/Messe` (puro) dice per ogni chiesa le ore delle messe e la cerimonia del giorno. Gli orari sono verosimili, scelti dal numero della chiesa sulla mappa: non sono quelli veri. Venerdì santo nessuna messa; in Quaresima nessun matrimonio.
- `events/chiesa/Parrocchie`: le campane, chi va a messa (`Messe.fedeli`), la bacheca, la presenza del giocatore. Il sagrato è quello del portone principale; una cappella dentro una chiesa non ha vita propria.
- `events/chiesa/Cerimonie`: sposi non ancora sposati dello stesso quartiere, mai parenti; al massimo otto feste al giorno in città; inviti due giorni prima a chi ha confidenza o è lì vicino; busta da € 30, 60 o 120, oppure solo gli auguri.
- Confini: del rito non si mostra nulla, nessun gesto liturgico è un'azione del giocatore, nessun vantaggio per chi partecipa oltre al saluto dei vicini.
- `events/chiesa/Dispensa`, `Giro`, `Banco`, `PaginaParrocchia` (puri) e `Caritas` (server): la dispensa di ogni parrocchia, i giri dei volontari, il banco dei pacchi. Una parrocchia su due distribuisce davanti alla chiesa, le altre portano a casa. Da sole coprono in media l'87% del bisogno; con l'aiuto di un giocatore si arriva quasi al 100%.
- Chi riceve non viene mai nominato né indicato al giocatore; nessun compenso in denaro per chi aiuta, solo un quartiere che lo conosce meglio.
- `realestate/Pagine.mostra` apre una pagina scritta dal server su un foglio (`FoglioScreen`), per bacheche e sportelli.
- `world/guide/Anno` (puro): i giorni con un nome e le stagioni dell'anno liturgico nel ciclo di 28 giorni; `Messe` ne tiene conto.
- `events/chiesa/Clero`: chi segue quale chiesa e che cosa fa ogni prete a ogni ora. Dove la messa non la può dire lui, viene un prete da fuori: non si vede, la gente ci va lo stesso.
- `events/chiesa/Rione` e `Patroni` (puri), `Canonica` (server): le feste di rione, la colletta, il sacrestano, le messe per i propri cari, il foglio della domenica. I banchi usano gli stessi pezzi delle feste dei paesi (`FestaPaese.arco`, `FestaPaese.vicino`).
- Anteprime: `TRAPANI_PAESE=chiese/x` mette bacheche, foglie, archi, banchi e luminarie del giorno; `TRAPANI_RIONE=1` mette la banda e chi ascolta; `tools/preview_foglio.py` disegna i fogli.
- `events/chiesa/Rete`, `Oratorio`, `Balilla`, `Notti`, `ScuolaItaliano`, `PaginaRete` (puri) e `Solidale` (server). Ogni filo della rete torna da solo al livello dei volontari (6% al giorno). Le persone che dormono fuori sono cinque, inventate, senza nazionalità dichiarata; si vede solo dove dormono, mai la persona, e nessun dormitorio reale è citato. Nella scuola le risposte restano in italiano in ogni lingua del gioco.
- `events/chiesa/Appuntamenti`, `Archivio`, `Compagnia` (puri) e `Ricorrenze` (server). La cena di fine digiuno è data da «alcune famiglie della città»: nessuna fede è attribuita per nazionalità, nessuna preghiera si vede o si sente, nessuna sala è indicata sulla mappa.
- `Lutto`: veglia dalle 19, funerale alle 10, saluti fino alle 11:36, messa di ricordo dopo sette giorni (`Lutto.REMEMBERED`).
- `TRAPANI_PAESE=ricorrenze/x` mette i tavoli della cena o le bandierine del giorno nell'anteprima. Suono: `organo_concerto`, da `tools/gen_suoni.py`. Pezzi: `tools/gen_presepe.py`, `tools/gen_oratorio.py`.
