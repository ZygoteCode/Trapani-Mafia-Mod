# TRAPANI MAFIA — Benvenuto nella famiglia.

*La città è piccola. I favori sono tanti. La memoria è lunga.*

Trapani Mafia Mod è una mod **Fabric** per **Minecraft Java Edition 26.4** che ricostruisce la città di Trapani, e dalla v0.11.0 **tutta la sua provincia**, in scala 1:1 (1 metro = 1 blocco) a partire dai dati OpenStreetMap, dal rilievo e dalle carte tecniche della Regione, la popola con migliaia di cittadini virtuali persistenti che parlano siciliano, e la trasforma in un sandbox satirico: puoi vivere da cittadino onesto, poliziotto, imprenditore, giornalista o avvocato, oppure entrare in una delle quattro organizzazioni **immaginarie** della città.

> Organizzazioni, capi e fatti criminali del gioco sono inventati e satirici. La Sicilia non è la mafia: la mod mette in scena soprattutto la vita ordinaria di una città vera.

| | |
|:---:|:---:|
| ![Il municipio, Palazzo D'Alì](docs/foto/municipio.jpg)<br>Il municipio, Palazzo D'Alì | ![I Misteri escono dal Purgatorio](docs/foto/misteri.jpg)<br>I Misteri escono dal Purgatorio |
| ![Da Erice: la funivia, la città, le Egadi](docs/foto/erice.jpg)<br>Da Erice: la funivia, la città, le Egadi | ![Via Fardella dall'alto](docs/foto/via-fardella.jpg)<br>Via Fardella dall'alto |
| ![I Vigili del fuoco in centro](docs/foto/vigili-del-fuoco.jpg)<br>I Vigili del fuoco in centro | ![La passeggiata della Torre di Ligny](docs/foto/torre-di-ligny.jpg)<br>La passeggiata della Torre di Ligny |
| ![Il mulino e le vasche di Nubia](docs/foto/saline.jpg)<br>Il mulino e le vasche di Nubia | ![Il viale delle Palme, Villa Margherita](docs/foto/villa-margherita.jpg)<br>Il viale delle Palme, Villa Margherita |

*Foto fatte dentro il gioco il 30 dicembre 2026: nessun ritocco, nessuno shader.*

**Indice:** [Stato del progetto](#stato-del-progetto-v0100-v0110-in-corso) · [Requisiti](#requisiti) · [Installazione](#installazione) · [Come si gioca](#come-si-gioca) · [Comandi](#comandi) · [Configurazione](#configurazione) · [Multiplayer](#multiplayer) · [Il repository](#il-repository) · [Compilazione](#compilazione) · [Sviluppo](#sviluppo) · [Documentazione](#documentazione) · [Crediti e licenze](#crediti-e-licenze)

## Stato del progetto (v0.10.0; v0.11.0 in corso)

**Adesso: il collaudo dentro il gioco** (fase 33, [docs/COLLAUDO.md](docs/COLLAUDO.md)), l'ultima. Il gioco è acceso, si guarda e si corregge. Finora: si sale di nuovo su funivia, aliscafo e treno, i Misteri hanno i loro portatori, le piazze si riempiono quando ci arrivi, il telefono ha le sue icone, e **la città si vede da lontano**, casa per casa, da Erice alle saline. Ventotto fotografie vere stanno accanto alla stessa vista nel gioco: da lì vengono il municipio col suo portone, San Martino rosa a Erice, la passeggiata della Torre di Ligny, il grande ficus della Villa. E dopo una notte di sonno la città è in piedi in due secondi, non in quaranta.

**Ultima fase chiusa nel codice**: strade vere (fase 32-bis, [docs/STRADE_VERE.md](docs/STRADE_VERE.md)); prima ancora la vita di tutti i giorni (fase 32, [docs/QUOTIDIANO.md](docs/QUOTIDIANO.md)), la notte di San Silvestro (fase 31, [docs/SILVESTRO.md](docs/SILVESTRO.md)), le droghe e le dipendenze (fase 30, [docs/OMBRE.md](docs/OMBRE.md)), le armi civili (fase 29, [docs/ARMI.md](docs/ARMI.md)) e le forze armate (fase 28, [docs/FORZE.md](docs/FORZE.md)). ([roadmap](docs/ROADMAP.md))

**Strade vere** (fase 32-bis, [docs/STRADE_VERE.md](docs/STRADE_VERE.md)): i blocchi del mondo restano dove sono, cambia come si disegnano. Le facciate storte del Corso corrono dritte sulla loro linea vera, con finestre, balconi e cornici in fila; una via sotto Erice è una salita e non una scaletta, per gli occhi, per i piedi e per le ruote. Tutt'e due in prova su un tratto, finché non si sono viste nel gioco. Dappertutto, invece, i mezzi puntano il muso in su con chi c'è a bordo, e intonaci, tufo, asfalto e basole hanno un disegno largo quattro metri. In più una prova che entra in ogni casa a piedi, fino all'ultimo piano e fino al banco, e il cambio d'era: se si butta la città per rifarla con la mappa nuova, si azzera solo quello che era rimasto per strada, dopo una copia.

**La vita di tutti i giorni** (fase 32, [docs/QUOTIDIANO.md](docs/QUOTIDIANO.md)): il numerino all'Anagrafe, alla Posta, al CAF; le carte che scadono, il nipote tuttofare, il concorso e poi lo sportello dalla parte di dentro; cinque giorni di previsioni con quanto ne sono sicuri, un'ora senza luce, il gran caldo. **Si gioca davvero** sui 447 campi veri della provincia, chiedendo il posto a chi c'è: basket, tennis, padel, pallavolo, beach volley, calcetto, bocce, judo; un remo in regata, il canto della tonnara, la canna sul molo; campana, nascondino, tombola, valzer, un tamburo, una commedia. Il pieno un gesto alla volta e il sabato mattina alla pompa, revisione e polizza, il meccanico pezzo per pezzo; quattro colonie di gatti, il rifugio, il proprio cane che viene dietro, i gabbiani; l'ora dei colloqui e una promessa da mantenere. La Gazzetta con quattro pagine scritte da quello che succede davvero, le recensioni di Tre Stelle, la chat del quartiere con le sue bufale, il lunario che ogni tanto ci prende, tre cose da mangiare per ogni mese, l'operatore che «resti in linea», una cartolina da leggere a chi non ha gli occhiali. Sei esami su cose vere del territorio, la laurea con l'alloro e il papiro, otto libri in biblioteca, tre film nostri al cinema, la vasca della domenica, il corteo degli sposi, la corsa sul lungomare, la dama e le bocce alla Villa, tre lezioni di vela, le bandiere dei lidi. D'inverno la città è di chi ci abita, d'estate anche degli altri. Tutto si può saltare, niente dà soldi facili, e ogni cifra vera ha la sua fonte nei dati.

**La notte di San Silvestro** (fase 31, [docs/SILVESTRO.md](docs/SILVESTRO.md)): dal 26 dicembre all'Epifania. Trentotto articoli inventati tra stelline, fontane, razzetti e petardi, con l'etichetta, la miccia, la distanza e l'ordinanza del sindaco (quella vera); tre botteghe con il banco e la vetrina a chiave; il cenone in una casa vera, con una sedia per chi gioca; il discorso in televisione; otto piazze con palco, orchestra e schermo che conta; mezzanotte con campane, navi e telefono che si riempie; i fuochi dal mare, dal barcone, con i volontari del cordone; i cani che hanno paura e quello scappato da riportare a casa; San Pietro che sceglie solo lanterne; la mattina dopo con la spazzatrice, i volontari sul lungomare, la Gazzetta con i numeri della notte e la Befana. Niente si rompe, niente brucia, nessuno si fa male, e non c'è scritto da nessuna parte come si fabbrica qualcosa.

**Droghe e dipendenze** (fase 30, [docs/OMBRE.md](docs/OMBRE.md)): raccontate senza niente di vero. Sei sostanze inventate, nessun mercato, nessuna istruzione, tutto il peso su quello che viene dopo e su come se ne esce. Nella mod ci sono le storie, i servizi, la prevenzione e le conseguenze; quello che si può provare sta in **un secondo file a parte, per adulti**, e va acceso apposta. Dentro: il no in tre modi, la mattina dopo, il mastro e la famiglia che se ne accorgono, il malore e il 118, Bruma il cane della Finanza, la Prefettura, la casa sul viale con otto incontri, otto sedie in cerchio, Casa Maestrale, la borsa lavoro tra gli ulivi, la storia di un amico in dieci scene; il camper color mare, tre mattine nelle scuole, i manifesti, le uscite serali di Passo Accanto, un mestiere nuovo in sanità, il corso del martedì; che cosa ne dice la città; l'app «Aiuto» con i numeri veri e quella che conta il tempo sul telefono; i venti euro di chi «sta per vincere».

**Armi civili, licenze e caccia regolata** (fase 29, [docs/ARMI.md](docs/ARMI.md)): un modulo che nella mod pubblicata è spento finché qualcuno non lo accende. Dentro ci sono il fucile a due canne, la pistola e la carabina da tiro con caricatori e scatole, la sicura che non lascia puntare nessuno, l'app Documenti con le licenze e le scadenze; l'esame di caccia con il manuale e le ventitré tavole degli animali, la visita, l'ufficio licenze in Questura con i Carabinieri che chiedono in giro, la sezione di tiro inventata fuori Paceco con il corso di sicurezza, la linea, il foglio e la gara della domenica; il circolo del piattello Ventobasso; tre armerie inventate con gli armadi blindati e il registro; l'armadietto in casa, il baule e il posto di blocco, il fucile del nonno, il prestito a cui dire di no; venti animali nella campagna (anche con il modulo spento), il calendario, le riserve con i confini veri, l'app Caccia e il tesserino; la mattina con gli amici, il caffè delle cinque e il cane che riporta, tre ricette con la cacciagione che si mangia o si regala e non si vende, la battuta in squadra con le poste e il corno, il tribunale che certi anni ferma tutto; le guardie che chiedono i documenti, le guardie volontarie, il richiamo vietato di notte, la perquisizione con il decreto, la licenza che si perde; la strada che si svuota se la tieni in mano in paese, Capodanno senza colpi, i giorni di memoria con tutto chiuso; il garzone dell'armeria e la guardia giurata alla porta della banca; le due associazioni, chi caccia e chi conta, con il tavolo del sabato davanti al Comune; l'elicottero della Forestale che guarda dall'alto e dice da che parte; la storia della Sala dei ragazzi, archi di legno e ventose dove c'era un busto di gesso con gli occhiali da sole; la fondina sempre chiusa di chi è in divisa, e a Terrequiete la buca del lancio e l'esercitazione a vernice.

**Ultime aggiunte della v0.11.0**: gli ospedali e il 118 (fase 27, [docs/SANITA.md](docs/SANITA.md): il malore, la chiamata, la barella vista in prima persona, le postazioni vere, sette ospedali con il triage e i reparti veri, l'elisoccorso dalle isole, il medico di famiglia e il CUP, l'autoemoteca, dieci mestieri della sanità, le giornate difficili); gli avanzi dei Vigili del fuoco (fase 26, [docs/POMPIERI.md](docs/POMPIERI.md): corda alla torre, casa con le crepe, fondo del mare, prova a scuola, falegnameria che riapre); attrezzi che si consumano, Consorzio agrario in ogni paese, orto nel cortile di casa, frutteto da piantare, cantina propria, dispensa con gli scaffali, banchetto al cancello, cooperativa con assemblea, agriturismo, impresa con ufficio, dipendenti, fatture e soci, frantoio, un gozzo su ordinazione con il varo, gioielli di corallo su misura, la fiera dell'olio e del vino, mappa catastale e colture dei comuni nel telefono (fase 25, [docs/TERRA.md](docs/TERRA.md)); la vita del Comune (fase 24, [docs/POLITICA.md](docs/POLITICA.md): il consiglio con le preferenze, i temi di ogni quartiere, i comitati, l'urna in piazza, l'accesso agli atti, i referendum, i sindaci con la fascia); le parrocchie e chi ci vive intorno (fase 23, [docs/PARROCCHIE.md](docs/PARROCCHIE.md): i portoni che si chiudono e il galateo, il certificato e i compari, il centro di ascolto, la spesa sospesa, il calcio balilla con la palla che rimbalza, quarantuno giornate nuove); le botteghe, la sera e la notte (fase 22, [docs/COMMERCIO.md](docs/COMMERCIO.md): le serrande senza nome che si alzano su vetrine vere, quindici botteghe di quartiere, i negozi che chiudono e aprono negli anni e i locali da affittare, i tre locali serali con la band e le freccette, il patto sulla musica, il pane di notte, la discoteca sulla sabbia); la casa finita (fase 21, [docs/CASA.md](docs/CASA.md): trasloco, catalogo dei mobili, volture, il giocatore amministratore di condominio, le voci del palazzo, le agenzie con la vetrina e i voti, i prezzi dei quartieri sulle medie dell'Agenzia delle Entrate, il centro storico che si svuota, una casa restituita, la convivenza tra giocatori); la provincia finita (fase 20: la cava di Custonaci con il filo diamantato e i camion di marmo fino al porto, i pescherecci che lasciano davvero l'ormeggio, la ferrovia via Milo con viadotti, gallerie, stazioni e passaggi a livello, le opere pubbliche e le aule consiliari che si vedono, il permesso di pesca nelle zone vere delle Egadi, l'atto dal notaio per le case a un euro, le maioliche di Mazara); lo Stato contro le mafie (fase 13: il processo lungo con GIP, Riesame, GUP e riti alternativi, le parti civili il cui risarcimento riapre un bene confiscato, la Corte d'Assise, il testimone di giustizia che resta in bottega con la scorta, il latitante immaginario con i favoreggiatori da scoprire e il 41-bis, la fonte riservata del giornalista, la Commissione antimafia in Prefettura) e il telefono che risponde davvero (fase 16: il 112 manda una pattuglia, lo sportello antiracket un volontario, la mamma chiama la domenica per il pranzo). Poi la **filiera del pane**: il pane che esce dal forno alle cinque, il fornaio che alle sette porta la cesta agli alimentari, la città che lo compra la mattina, la muddica del pane di ieri e la pasta ca' muddica; le **scene di vicinato a tre voci**; il **campetto restituito**, la scuola calcio popolare in un bene confiscato, con le porte da calcetto sul campo vicino; il **cartellino in vetrina** scritto a penna da chi ha una bottega; il lavoro da **socio della cooperativa** nelle terre confiscate, con la paga sociale uguale per tutti; la **regata dei gozzi** con le barche vere fatte in Blockbench, i vogatori che vogano e chi vince che alza i remi; **danni e guasti** dei mezzi, con il fumo, le quattro frecce, il triangolo d'emergenza, il carro attrezzi dal telefono e il meccanico; la **partita di basket al Palasport**, con i cestisti fatti in Blockbench che corrono, passano e tirano; le **precedenze agli incroci**; le **scelte rapide** nelle finestre di Minecraft; la **musica della città** composta da zero e l'**autoradio** con Radio Tramontana; **chi arriva e chi parte**, con le origini della Trapani di oggi nel censimento, il furgone dei traslochi fatto in Blockbench che apre le porte davanti al portone, gli scatoloni sul marciapiede e la mano da dare; il **falso collaboratore** e la revisione del processo; i **testi di Minecraft in siciliano**; **a bordo dell'autobus**, con il corridoio, i corrimano, chi viaggia in piedi all'ora di punta e i due gradini della porta; le **scene del momento** tra vicini e le nuvolette a pagine; la **scuola che funziona**, con la ricreazione, la gita col cappellino rosso e i voti; la **comitiva** della sera, con gli amici che passeggiano con te e il giro di granite; il **carro attrezzi** che arriva, carica l'auto in panne sul pianale e riparte. Le istituzioni stanno nelle **sedi vere**, con le targhe e gli indirizzi verificati. E la fase 19, **Trapani che funziona**, è finita nel codice (l'elenco è qui sotto). Prima ancora (fase 9 della [roadmap](docs/ROADMAP.md), «Trapani viva»): la Settimana Santa intera, con i venti gruppi dei Misteri sui percorsi ufficiali del 2025 e del 2026, le Madri Pietà, Santu Patri, Sant'Alberto e la Madonna di Trapani; l'anno del sale con il lavoro in salina; la marineria, con il pesce venduto al rientro delle barche e il fermo per il caro gasolio; gli autobus delle diciassette linee ATM con gli orari veri, le paline che li annunciano, il terminal e gli 8.074 stalli dei parcheggi; la nave da crociera che entra in porto e riparte, gli aerei di Birgi e la navetta; i dodici quartieri, ognuno con la sua gente, il lavoro con i numeri veri e i figli lontani che tornano ad agosto e a Natale. Poi **la funivia per Erice** sulla linea vera: tre chilometri, diciassette piloni, quarantasette cabine che seguono l'orologio, due stazioni, il biglietto alla macchinetta e il viaggio in cabina. Poi **gli aliscafi per le Egadi**: sette corse al giorno, si sale con il biglietto e fuori dal porto si passa la giornata su un'isola, raccontata da una cartolina. Poi **il treno** sulla ferrovia vera fino a Paceco, e oltre verso Marsala. Poi **l'estate e i suoni della città**: l'opera del Luglio Musicale nella Villa, la fiera dei fumetti, la quindicina di agosto, il cantiere della Colombaia, le onde del maestrale sulle mura, i mulini, lo stadio, e i cartelli di Misiliscemi. Poi la **società civile** (fase 10): i nomi dei boss veri bloccati in chat e negli SMS, nessun negozio vero nelle storie di pizzo, i presidi nei beni confiscati, il campo di volontariato nell'uliveto, i testimoni protetti e il programma dei collaboratori, l'impresa confiscata che resiste al boicottaggio e diventa una cooperativa, l'inchiesta giornalistica in tre puntate, Radio Tramontana, la scuola che fa memoria e il reclutamento dove mancano i servizi, il prezzo dell'appalto con lo scioglimento del Comune, l'interdittiva antimafia e «segui il denaro», i casi irrisolti che si riaprono, le targhe civiche a personaggi immaginari e il controllo dei contenuti prima del rilascio ([docs/CONTROLLO_CONTENUTI.md](docs/CONTROLLO_CONTENUTI.md)). Poi la **cultura siciliana** (fase 11, completa): il calendario dell'anno nel ciclo (Carnevale, scinnute, San Giuseppe, Morti, zampognari, pellegrinaggio del 15 agosto), il bar delle stagioni con la scursunera da scoprire e la contesa su chi paga il caffè, il vossìa, i gesti, i proverbi al momento giusto e le auto che salutano davanti ai bar, il lutto rispettoso con il cunsolo, la missione «A cena di San Giuseppe», la bottega del corallaro con il minigioco del retroincastro, le feste di paese come gite in pullman e il Cous Cous Fest con la gara, la Granata Falce la domenica e la tromba marina tagliata dal vecchio pescatore. Poi la **provincia** (fase 12, in corso: l'app Provincia con i viaggi a tappe, le trecce d'aglio e i meloni appesi) e **lo Stato contro le mafie** (fase 13, in corso: il processo lungo con riti, appello e Cassazione). **In corso:** il resto delle fasi 12, 13, 16 e 17; in coda le fasi 19-32 dagli studi del 20 dicembre 2026 e, per ultima, la fase 33: la qualità finale con il collaudo nel gioco.

**Trapani che funziona, in breve (fase 19)**

- **Le cose della città** (fasi 14 e 15): statue e portali con le forme vere, le stagioni sugli alberi, ogni porta raggiungibile a piedi in tutta la provincia, cinque specie di uccelli nelle saline, gli sportelli dei mezzi che si aprono, il presepe, la lenza, le tende di perline; e chi risolve un'indagine viene chiamato a testimoniare.
- **Storie di quartiere**: Mimma e la sua tortiera, il furgone della roba senza scontrino, le serrande che scendono presto quando due organizzazioni litigano e la passeggiata che le rialza, le ditte che vincono e chiudono.
- **La vita che passa**: compleanni, scuole, pensioni, nozze, nascite e lutti di 3.600 persone; le festicciole dei bambini in strada, i vicini che litigano per una scala e fanno pace al bar, l'agenda e i gruppi sul telefono.
- **I servizi**: la raccolta differenziata con i mastelli la sera e il compattatore all'alba, il cumulo abusivo da segnalare ai vigili; la crisi idrica con l'acqua a turni, i serbatoi sui tetti e l'autobotte con la fila delle taniche; i lampioni che si guastano e il cestello degli elettricisti; la spazzatrice, la potatura d'inverno, il cimitero come servizio della città; e i camposanti costruiti davvero, trentadue in tutta la provincia, con le mura, il viale di cipressi, i loculi e le tombe in fila, senza un nome.
- **Le strade**: rotatorie e ore di punta, l'app Viabilità e le ordinanze del Comune, la ZTL del centro storico con i varchi, le strisce blu e la doppia fila, le buche e i rattoppi, i cantieri a senso unico alternato col semaforo mobile, i distributori, l'autoscuola con l'esame vero, i tamponamenti con la constatazione amichevole, gli scivoli e il percorso senza gradini; i pannelli che dicono la velocità con la faccia contenta o triste e, più avanti, gli autovelox annunciati; chi gira in carrozzina, da solo o con chi spinge.
- **Merci e viaggi**: i corrieri e gli armadietti dei pacchi, il postino e le bollette, i rifornimenti del mattino, i camion del traghetto e il loro percorso segnato per la città, l'asta del pesce all'alba, i capannoni e il grossista, il terminal con la navetta di Birgi e i taxi, le bici a noleggio del lungomare e i monopattini col casco.
- **I palazzi**: i quartieri con i loro portici, verande e balconi, i ponteggi e la gru dei restauri, i capannoni in tre modi con portelloni e cancelli che scorrono, il percorso Liberty e Novecento da guardare in su.
- **I mestieri del giocatore**: operatore ecologico, manovale, corriere col motocarro, autista di autobus, pollicino, taxi e navetta di Birgi, camionista delle isole che può andare a consegnare di persona, imprenditore edile con il suo ponteggio, operaio della squadra stradale, moviere al cantiere, vigile urbano agli incroci.
- **Il governo della città**: la giornata di chi conosci nel Diario, viaggi e code compresi; il **piano del traffico** da comporre e portare in consiglio, con la pista ciclabile di via Fardella che si dipinge davvero nella notte, i sensi unici e il voto degli eletti.

**Forze armate e servizio civile, in breve (fase 28)**

- Dietro il recinto delle zone militari c'è un piazzale inventato, uguale dappertutto: della realtà c'è solo il contorno pubblico della mappa. La sentinella avvisa due volte e poi accompagna fuori; di notte il cancello si chiude.
- La caserma si sente dalla strada: la tromba, il passo, un motore. La bandiera sale alle otto e scende al tramonto, chi ci lavora la sera è vestito come tutti e va a mangiare una pizza.
- Il 4 novembre e il 2 giugno in piazza, sobri, senza premi; la fanfara dei bersaglieri di corsa sul Corso; il piazzale aperto un giorno l'anno; la naia raccontata da chi l'ha fatta.
- Dall'app Concorsi si fa domanda per i volontari o, lì accanto e alla stessa grandezza, per il **servizio civile**: otto progetti in otto piazze, dalla spesa con chi va piano alla storia di chi non ha più nessuno a cui raccontarla.
- I volontari di protezione civile guardano i boschi d'estate, provano a Valderice, montano le tende a Calatafimi-Segesta. Quando piove davvero arrivano i sacchi, la pompa e il giorno dopo le pale.
- Una domenica ogni tanto un quartiere esce di casa per un residuato della guerra: sedie, caffè, si aspetta. Come è fatto e che cosa gli fanno non lo dice nessuno.
- Sopra la città passano jet inventati, mai a tavola e mai la domenica; ogni quattro anni la giornata dell'aria disegna sul golfo. In porto si sale sulla nave idrografica «Zefira», e chi vede qualcuno in difficoltà in mare chiama il 1530.
- I mezzi sono disegni nostri e stanno in un'area addestrativa che non è su nessuna mappa: due prove di guida, l'officina, la colonna della settimana, dieci colpi su due fogli di carta, sei dal cingolato contro sagome di compensato. Mai verso qualcuno, e il terreno resta com'è.
- «Ventomuto», l'esercitazione d'autunno, ha anche chi ci rimette un campo: i trattori al cancello, il tavolo davanti alla Prefettura, i danni pagati.
- Due corsi di otto tappe: volo, con il simulatore in piazzale e un jet scuola sopra il mare a nord, e mare, con il battello grigio fra le boe.
- Orari, paghe, età e punteggi sono del gioco. Con la modalità scuola mezzi, poligono e voli sono spenti.

**Ospedali e 118, in breve (fase 27)**

- In città nessuno muore: si sviene, qualcuno chiama il 118 e l'ambulanza arriva per le strade vere, dalla postazione vera più vicina.
- I sette ospedali della provincia hanno corridoi, reparti ai piani, blocco operatorio, nido, bar e cappella; a Trapani il pronto soccorso è nell'ex chiesa, come nella realtà. Le piante interne sono inventate.
- Al pronto soccorso si prende un numero e si aspetta dietro a chi sta peggio; poi visita, esami, lettera di dimissione, ricetta e farmacia di turno. Chi viene ricoverato ha un letto vero in un reparto vero.
- Ogni giorno la città ha i suoi casi (cadute, scooter, caldo, mare, nascite): ci si può fermare ad aiutare, e i residenti ricoverati si vanno a trovare in reparto.
- Per le cose piccole ci sono il medico di famiglia, la guardia medica che viene a casa, il CUP con le sue attese, le analisi, l'autoemoteca; con i volontari di «Vento Amico» si accompagna in ospedale chi non ha nessuno.
- In sanità si può lavorare: operatore, infermiere, autista soccorritore, medico di guardia, chirurgo (un minigioco astratto), tecnico di bordo e pilota di un elicottero semplificato.
- Gli ospedali fanno parlare: il presidio di chi ci lavora, le domande ai comizi, le giornate difficili, il primo soccorso alle feste.
- Dalle isole si parte con l'elisoccorso o con l'ambulanza marina dell'ASP; con il vento forte non si vola, e il gioco lo dice subito.
- L'app Salute tiene i referti in parole semplici e permette di scegliere che cosa non vedere.
- Dalla barella si vede tutto in prima persona; se l'ospedale è lontano si chiudono gli occhi, o si resta svegli.
- Medicina da sala d'attesa: niente farmaci, niente dosi, niente sangue. Chi non vuole passare per tutto questo può scegliere «senza cure».

**Vigili del fuoco, in breve (fase 26)**

- Chiamate diverse ogni giorno in ogni comune: il gatto sull'albero, l'incidente, la cantina allagata, l'appartamento che brucia, il bosco d'estate. Si dà una mano, si fa il corso da volontario, si guida l'autopompa con la sirena, si pilota il drone con la termocamera; chi vuole ne fa un mestiere, dal concorso ai gradi ([docs/POMPIERI.md](docs/POMPIERI.md)).
- Le ultime cose: la calata con la corda alla torre, la casa con le crepe e la famiglia che dorme altrove, la ricerca sul fondo del mare, la prova di evacuazione a scuola, la falegnameria bruciata che riapre con l'aiuto di chi passa.

**Terra, orto e impresa, in breve (fase 25)**

- In ogni comune si affitta un orto: si semina di stagione, si annaffia con l'acqua che c'è, si raccoglie; d'estate salsa e *strattu* in cortile, ordini delle trattorie e cassetta del sabato; vigne e uliveti da comprare, affittare o avere a bando; un'impresa con laboratorio, dipendenti e tasse ([docs/TERRA.md](docs/TERRA.md)).
- La terra propria: frutteto, cantina con le botti, frantoio, banchetto al cancello, camere e cena sotto la pergola; una cooperativa in cui ogni testa vale un voto e una fiera con la giuria.
- Il mastro d'ascia fa un gozzo su ordinazione, e il corallaro un gioiello con un nome dietro.
- Quando i soldi non bastano c'è chi si offre «da amico»: si impara a dire di no, e come se ne esce.

**Politica ed elezioni, in breve (fase 24)**

- Ci si può candidare a sindaco in ognuno dei 25 comuni: firme, tre promesse, manifesti, comizi, porta a porta e silenzio elettorale; poi il seggio nella scuola, lo spoglio e il tabellone in piazza; chi vince governa davvero, con giunta, bilancio, ordinanze, lettere e gare ([docs/POLITICA.md](docs/POLITICA.md)).
- Senza governare: al consiglio con una lista, nel comitato di quartiere, all'urna di cartone in piazza, a chiedere un atto; ogni due anni un referendum.

**Le chiese e la solidarietà, in breve (fase 23)**

- Ogni chiesa ha i suoi orari, le campane e la bacheca; il sabato ci si sposa, con l'arco di fiori sul sagrato, e chi è amico viene invitato.
- Le parrocchie hanno una dispensa vera: si può donare, fare il giro dell'invenduto, portare un pacco a chi non esce.
- Oratorio con il calcio balilla, Grest, pranzo per tutti, scuola di italiano, tè caldo nelle notti fredde: la rete di ogni quartiere tiene quanto ci si dà una mano.
- L'organo in Cattedrale, la benedizione delle barche, i presepi, la cena di fine digiuno in piazza: ognuna una volta l'anno.
- 25 feste di rione con luminarie, banda, calia e fuochi: grandi quanto la colletta. E per un giorno si può fare il sacrestano.
- Il portone chiude fuori orario; dentro si va piano e il telefono non suona. Con il certificato si fa da padrino o madrina, e si diventa compari.
- Chi è in difficoltà si aiuta senza farsi vedere: la spesa sospesa al banco, una parola al parroco; e c'è un centro di ascolto anche per te ([docs/PARROCCHIE.md](docs/PARROCCHIE.md)).

**Commercio e botteghe, in breve (fase 22)**

- Ogni negozio ha il suo orario, il suo riposo e le sue ferie, scritti sulla lavagnetta; la farmacia di turno è aperta anche di notte.
- Si comprano vestiti che si indossano davvero, provandoli in camerino; due volte l'anno ci sono i saldi.
- Ai banchi si tratta, dal bottegaio di fiducia si fa segnare; la propria bottega si gestisce con orari, prezzi e scaffali.

**Casa e immobili, in breve (fase 21)**

- Le case in vendita hanno il cartello accanto al portone e una scheda sul telefono. Si visitano con chi ha le chiavi, si chiedono visura, ipoteche e conformità urbanistica, si tratta sul prezzo, si firma il preliminare con la caparra e poi il rogito col notaio, anche col mutuo.
- In casa arrivano bollette e guasti, si fanno lavori con la CILA o di nascosto, si paga il condominio e si vota in assemblea davanti al portone.
- Si possono avere più case: affittarle col contratto giusto, aprirle ai turisti col codice CIN, venderle quando il mercato sale.
- I vicini chiedono favori e si lamentano dei rumori; con un corso e un esame si vendono case per gli altri; chi ha poco può chiedere un alloggio al Comune.
- Alcuni annunci sono raggiri: la mod insegna a riconoscerli prima di pagare. Il giocatore non può mai farne.

**La provincia viva, in breve (fase 20, in corso)**

- **Tutta la provincia a scala 1:1**: 352.285 edifici, le strade, le coste, i laghi e il rilievo veri da San Vito Lo Capo a Pantelleria, senza cambiare dimensione; la campagna con i vigneti, gli uliveti, le serre, i muri a secco e le pale eoliche dove stanno davvero, il grano e la macchia che cambiano con i mesi; ogni paese con il suo stile, dai tetti di coppi di Salemi ai dammusi di Pantelleria.
- **Le strade tra i paesi vivono**: traffico su tutta la provincia, trattori con il rimorchio della stagione, greggi con cane e pastore che attraversano e fermano le auto; il navigatore porta da un paese all'altro.
- **Si viaggia davvero**: corriere, treni e navi portano alla fermata vera di ogni comune e delle isole, andata e ritorno; la corriera si vede entrare in paese in orario; nei sedici porti minori ci sono gozzi, reti e i pescherecci di Mazara, su cui si sale.
- **Il maltempo**: allerte gialle, arancioni e rosse sul telefono e in radio, la pioggia che cade nelle ore giuste, gli ombrelli, le vie basse sott'acqua con i sacchi di sabbia e i volontari da aiutare; frane e strade chiuse che si vedono dove il bollettino le dice.
- **Le giornate della provincia**: novantuno feste, visite, lavori di un giorno e racconti nei posti veri, dagli altari di pane di Salemi alla barca per Mozia, con un'app che dice che cosa c'è oggi ([docs/GIORNATE.md](docs/GIORNATE.md)).
- **I tuoi mezzi**: il telefono dice dove li hai lasciati, anche in un altro paese, e le chiavi li fanno rispondere; quindici paesi hanno la loro officina, con il meccanico del posto.
- **I Vigili del fuoco**: chiamate diverse ogni giorno in ogni comune, dal gatto sull'albero al cavallo nel fango, all'incidente con la persona bloccata, alla ricerca di chi si è perso in campagna con il cane e il drone da pilotare, al soccorso in mare con il gommone; la scheda del 112, i mezzi che arrivano in fila per le strade vere con la sirena, l'autoscala che sale fino al cornicione, la gru che solleva l'albero, una mano alla squadra un passo alla volta; l'incendio in appartamento da affrontare con maschera e termocamera nelle case vere; nove caserme, ognuna con la sua bacheca, e in otto si entra; il comando di contrada Milo con la sala operativa da giocare; il turno da volontario, dal corso alla guida dell'autopompa, e il concorso per farne un mestiere, con la graduatoria, il corso e cinque gradi; la prevenzione, dall'estintore in bottega al mezzo di guardia alle feste. Vedi [docs/POMPIERI.md](docs/POMPIERI.md).
- **Gli incendi, dal lato di chi li spegne**: il pericolo del giorno, il fumo all'orizzonte, il 112, le squadre col flabello, l'elicottero e l'aereo anfibio; una volta all'estate il grande incendio in uno dei boschi della provincia, con il posto di comando e le case da avvisare; poi l'indagine, i vincoli di legge e gli alberi da ripiantare. Nessuno può accenderne uno.
- **Chi parte e chi resta**: nascite, partenze e ritorni comune per comune; le case chiuse che si riconoscono dalla strada, le seconde case che si aprono d'estate, chi torna ad agosto con la valigia, i servizi che un paese piccolo perde e ritrova.
- **Le case a un euro**: dodici case vecchie vere in ognuno dei sette comuni che si svuotano, dalle macerie alla cena con i vicini; e l'app Immobiliare in tutta la provincia con i prezzi di ogni comune.
- **L'estate**: 247 lidi su tutte le spiagge vere della provincia, i villeggianti, i parcheggi pieni e la navetta da guidare; d'inverno gli stessi paesi quasi vuoti.
- **Vendemmia e olive**: a giornata nei campi con contratto regolare, il trattore carico da portare alla pesa di 25 cantine sociali e frantoi, l'annata che fa il prezzo e il calendario dei raccolti nell'app.
- **I mercati dei paesi**: diciotto mercati settimanali nelle piazze vere, ambulanti che si rincontrano di paese in paese, un posto in affitto per vendere i prodotti comprati altrove.
- **Il lavoro della provincia**: l'asta del pesce a Mazara quando rientra la flotta, la segheria di marmo a Custonaci, i pacchi da portare di paese in paese.
- **La festa del patrono in ogni paese**: luminarie, banda, vara a spalla per le strade vere, calia e fuochi, ventiquattro volte l'anno.
- **Associazioni, sagre e torneo**: la tessera della Pro Loco o della banda, i piatti da servire alla sagra, il torneo di calcio tra i paesi sui campi veri.
- **Il municipio di ogni paese**: residenza, posto fisso al mercato, segnalazioni, e il voto segreto il giorno delle elezioni.
- **Si dà una mano**: lo scuolabus giallo da guidare la mattina, le medicine e la spesa per chi non può uscire, il pane per le isole quando la nave è mancata; e i negozi di tutti i paesi aperti davvero.
- **L'acqua dei paesi**: invaso, pozzi e dissalatore giorno per giorno; quando manca, turni, fontane a secco, l'autobotte in piazza con la coda delle taniche, e il giocatore che può guidarla fin lì.
- **La gente dei paesi**: chi arriva in un paese ci trova i suoi abitanti (circa 24.000 in tutta la provincia), con casa, famiglia, bar, corso e il mestiere del posto; i contadini a squadre nei vigneti veri, con la zappa e le ceste della vendemmia; a ognuno si chiede com'è vivere lì.
- **I venticinque comuni**: confini, strade e ferrovia veri nell'app Provincia, con la mappa del giorno; ogni comune ha sindaco, giunta e consiglio inventati, le elezioni con il ballottaggio, i suoi problemi (acqua, incendi, strade, chi parte, la folla d'estate).
- **Muoversi tra i paesi**: dieci linee di corriere che arrivano davvero al Terminal con i pendolari a bordo, l'autobus che sostituisce il treno via Milo finché i lavori non finiscono, gli aliscafi che restano in porto col maestrale, l'agenda di feste e votazioni.
- **Le voci dei paesi**: sei giornali di zona e Radio Ficodindia (inventati) che raccontano le stesse cose ognuno a modo suo, i consigli comunali in diretta sul telefono, le opere pubbliche che si fermano per un mosaico e un giorno si inaugurano.
- **Il Libero Consorzio e le strade**: l'assemblea dei sindaci che ogni mercoledì decide, il bollettino con frane, allagamenti e cantieri che slittano, i minuti in più per arrivare in ogni paese. Dettagli in [docs/PROVINCIA.md](docs/PROVINCIA.md).

La v0.2.0 è stata il **primo ciclo giocabile completo**. La v0.11.0, in corso, porta la mod in siciliano (con l'italiano a portata di mouse), i primi arredi e i primi personaggi fatti in Blockbench sulle misure vere (bar, mercato, facciate con balconi a petto d'oca, persiane, saracinesche e portoni, lampioni e panchine, Zu Gerlando Coppolone, il pescivendolo che abbannìa al Mercato del Pesce) e i primi pezzi di una Trapani più fedele: lampioni, balconi, persiane e panchine della città generata sono quelli nuovi, la città sta sul rilievo vero fino alla vetta di Erice, ogni casa è alta quanto è davvero e ha la facciata della sua epoca, le saline sono le vasche vere con i colori della salamoia e i mulini che girano al vento, il porto ha le sue navi e i pontili, Erice i suoi castelli e le sue mura, dietro la città si vedono le Egadi e Monte Cofano, le scale salgono in terrazza dentro il torrino, le vie che passano sotto le case si aprono negli archi, i muri hanno un varco davanti alle porte, e i cittadini portano coppola, giornale, sgombro o ventaglio secondo chi sono e cosa fanno. La v0.10.0 porta la provincia nel gioco: la lettera sigillata del capo per un gruppo della provincia (consegnarla, aprirla o portarla ai Carabinieri) e il caso «La rete» sulla bacheca per investigatori e giornalisti; la v0.9.0 porta le organizzazioni nella provincia: sette gruppi immaginari, autonomi, alleati di Trapani o in reti, con alleanze che cambiano, operazioni delle forze dell'ordine e notizie «Dalla provincia» (`/trapani provincia`); la v0.8.0 aveva aggiunto gli adesivi all'alba contro il pizzo, l'abbandono dei beni confiscati senza progetti e una correzione (mai attività reali tra i beni confiscati), e porta in roadmap la provincia di Trapani e lo Stato contro le mafie, con cinque nuovi studi; la v0.7.0 aveva aggiunto le Mura di Tramontana come bastione sul mare (camminamento con il parapetto, scogli, scalette), gli onomastici (auguri di persona e al telefono) e l'associazione antiracket che accompagna chi denuncia; la v0.6.0 aveva aggiunto l'orientamento in città (`/trapani vai` a una via con il civico, a una piazza o a un quartiere, e il riquadro del luogo sullo schermo); la v0.5.0 aveva aggiunto il commercio libero (comitato dei negozi che non pagano, vetrofanie, lenzuola ai balconi), i pescherecci all'alba, Sant'Alberto, il pranzo con la guantiera e i racconti della tonnara; la v0.4.0 aveva aggiunto la processione serale della Madonna, il bando del Comune per i beni confiscati con le proposte dei giocatori, il vento del giorno (scirocco e maestrale) e l'app Storia; la v0.3.0 aveva aggiunto la vita civile (beni confiscati con le fasi vere, 21 marzo, Memoria legata ai luoghi), la città più viva (autobus di linea, panchine, barche, mulini, orologio, campane) e gli studi su Trapani, cultura siciliana, mafia e antimafia in [docs/studi](docs/studi/). Le voci ✅ sono implementate e giocabili; quasi tutte sono esercitate dall'autotest nel client reale (vedi [reports/test-report.md](reports/test-report.md)). Non ancora coperti da test automatici: la missione «Il primo turno», il completamento del «Pranzo dalla mamma», i bancomat, le chiacchiere spontanee tra NPC, le app Contatti e Notizie.

| Sistema | Stato |
|---|---|
| Dimensione `trapani_mafia:trapani` generata dai dati OSM (edifici, lotti, strade, piazze, porto, mura, saline, mare) | ✅ giocabile |
| **Tutta la provincia di Trapani** (v0.11.0): 70 riquadri con i 25 comuni, la campagna della carta regionale, rilievo e fondali, un chunk in circa 5 ms, circa 24.000 abitanti nei paesi | 🟡 codice e prove fatti; da guardare nel gioco (vedi [docs/PROVINCIA.md](docs/PROVINCIA.md)) |
| Monumenti fatti a mano sul contorno vero (Torre di Ligny, Cattedrale, Purgatorio, Palazzo Senatorio, Colombaia, la Villa Margherita, i castelli e il Duomo di Erice, i mulini delle saline…): più di sessanta luoghi (v0.11.0) | 🟡 codice e prove fatti; da guardare nel gioco (vedi [docs/CITY_GENERATION.md](docs/CITY_GENERATION.md)) |
| Censimento di 3.600 residenti persistenti (nomi, famiglie, lavori presso attività reali, case nei lotti reali, carattere), dodici quartieri ognuno con le sue famiglie e i suoi mestieri, figli lontani che tornano (v0.11.0) | ✅ (quartieri e figli lontani: codice e prove fatti, da guardare nel gioco; vedi [docs/NPC_SIMULATION.md](docs/NPC_SIMULATION.md)) |
| Routine siciliane (bar al mattino, controra, negozi 16:30–20, passeggiata serale, messa domenicale, pescatori all'alba) | ✅ |
| **Orientarsi** (v0.11.0): app Guida con 55 mete e i negozi aperti adesso, mappa che si trascina e si ingrandisce, navigatore con i nomi veri delle vie («tra 30 m gira a destra in Via Torrearsa»), minimappa nell'angolo (tasto **M**) | 🟡 codice e prove fatti; da guardare nel gioco |
| **La città vive da sola** (v0.11.0): finestre che si accendono la sera secondo le abitudini di chi ci abita, panni e persiane che seguono ore e vento, sedie davanti alle porte d'estate, il mercato del giovedì con 64 bancarelle, feste e mercatino di Natale, eventi del giorno (sciopero, lavori, concerto, crociera, mostra), chi racconta i luoghi con le fonti, turisti e pendolari | 🟡 codice e prove fatti; da guardare nel gioco (vedi [docs/EVENTS.md](docs/EVENTS.md)) |
| **Per strada, al mare, alle saline** (v0.11.0): l'insegna di ogni negozio con il suo nome, accesa la sera; targhe delle vie, numeri civici, citofoni che rispondono; cartelli stradali, semafori, fermate, fontanelle, mastelli della differenziata; d'estate i lidi e la spiaggia libera di San Giuliano con i bagnanti; i fenicotteri nelle vasche, tanti quanti ne contano i naturalisti, e i gabbiani sul porto | 🟡 codice e prove fatti; da guardare nel gioco (vedi [docs/CITY_GENERATION.md](docs/CITY_GENERATION.md)) |
| **Gli arredi si usano** (v0.11.0): briscola, scopa e biliardo al circolo, il cùscusu da incocciare, la cucina di casa, bacheche, paline, sportelli, bancomat, armadi e letti; il bene confiscato che diventa doposcuola o biblioteca, con la gente dentro | 🟡 codice e prove fatti; da guardare nel gioco (vedi [docs/USI.md](docs/USI.md)) |
| NPC visibili con skin proprie (128 aspetti), materializzazione/dematerializzazione con budget e limiti | ✅ |
| Dialoghi in siciliano con sottotitoli italiano/inglese, data-driven (321 battute), conversazioni spontanee tra NPC | ✅ |
| Relazioni (simpatia, fiducia, memoria) con ogni cittadino | ✅ |
| Economia: contanti, conto, registro movimenti con causale, negozi con scorte reali giornaliere, bancomat vicino a banche reali | ✅ |
| Stipendi per ruolo, case in affitto, acquisto o mutuo su lotti reali (protette), attività commerciali rilevabili con incasso giornaliero | ✅ (vedi [docs/ECONOMY.md](docs/ECONOMY.md)) |
| Sistema della Busta e carriera nell'organizzazione con tre finali | ✅ (vedi [docs/FACTIONS.md](docs/FACTIONS.md)) |
| Cibo trapanese (arancina, pane cunzato, busiate al pesto trapanese, cùscusu, cassatelle, rianata, granite, caffè) | ✅ |
| Telefono: messaggi (anche tra giocatori), contatti con telefonate, portafoglio, mappa della città reale, guida, notizie, missioni, fascicolo, indagine, immobiliare, taxi, memoria | ✅ |
| Scelta iniziale del ruolo, 4 organizzazioni fittizie con gradi, reputazioni e relazioni dinamiche | ✅ |
| Missioni: consegne, "Il primo pizzino" (con scelta morale), "Il primo turno", "Pranzo dalla mamma" | ✅ |
| Giustizia: reati con testimoni, livello di ricerca, inseguimento e fermo, centrale, avvocato, processo per direttissima, multe, lavori di pubblica utilità, pena sospesa, cella, cauzione con obbligo di firma | ✅ (vedi [docs/JUSTICE.md](docs/JUSTICE.md)) |
| **Lo Stato contro le mafie** (v0.11.0, fase 13): processo lungo in diciotto giorni per estorsione e corruzione (convalida, Riesame, GUP con abbreviato e patteggiamento, dibattimento, appello, Cassazione), parti civili e Corte d'Assise, testimone di giustizia con la scorta, latitante immaginario e 41-bis, collaboratori con il programma di protezione, interdittive e scioglimento del Comune | 🟡 codice e prove (`ProcessoTest`, `LatitanzaTest`, `AntiracketTest`), da vedere nel gioco |
| **Chi arriva e chi parte** (v0.11.0, fase 16): una famiglia su venti nata all'estero con i nomi del suo paese, due arrivi e due partenze a ciclo, il furgone dei traslochi (Blockbench) con le porte che si aprono, gli scatoloni sul marciapiede, chi trasloca con la scatola in braccio, tre scatoloni da portare per dare una mano | 🟡 codice e prove (`TraslochiTest`, `OriginiTest`), da vedere nel gioco |
| **Il telefono che risponde** (v0.11.0, fase 16): il 112 con la pattuglia che arriva davvero, lo Sportello antiracket con un volontario che raggiunge chi chiama e porta il negozio nel comitato, la mamma che la domenica chiama per il pranzo alle due con il conto alla rovescia | 🟡 codice e prove (`MammaTest`), da vedere nel gioco |
| Indagini per forze dell'ordine e giornalisti: casi procedurali, testimoni e indizi in luoghi reali, bacheca investigativa, mandato e arresto o inchiesta pubblicata | ✅ |
| Pattuglie di due agenti in divisa sui marciapiedi delle vie principali, anche senza ricercati | ✅ (vedi [docs/JUSTICE.md](docs/JUSTICE.md)) |
| Polizia Postale: truffe online tra i casi d'indagine | ✅ |
| 21 marzo, Giornata della memoria e dell'impegno: corteo silenzioso da Piazza Garibaldi a Piazza Vittorio Emanuele (v0.3.0) | ✅ (vedi [docs/EVENTS.md](docs/EVENTS.md)) |
| Beni confiscati restituiti alla città: targa, volontari, volontariato del giocatore (v0.3.0); presidi della Polizia Municipale dove la caserma è lontana, il campo di volontariato nell'uliveto confiscato, testimoni protetti e collaboratori con le regole del programma (v0.11.0) | ✅ (v0.11.0: codice e prove fatti, da guardare nel gioco; vedi [docs/CIVIC.md](docs/CIVIC.md) e [docs/JUSTICE.md](docs/JUSTICE.md)) |
| Veicoli guidabili (motorino, motocarro, utilitaria) comprati dai concessionari reali, traffico sulla rete stradale reale, autobus con fermate reali | ✅ (vedi [docs/VEHICLES.md](docs/VEHICLES.md)) |
| Quarantadue tra mezzi, barche, treno e aerei con forme curve; interni visibili, ruote che girano e sterzano, mani sul volante | ✅ in codice, da vedere nel gioco ([docs/VEHICLES.md](docs/VEHICLES.md)) |
| Taxi dal telefono con percorsi stradali reali (sensi unici) e tassametro; auto parcheggiate lungo le vie; semafori nelle posizioni reali rispettati dal traffico; autobus delle linee reali con fermate annunciate (v0.3.0) | ✅ (vedi [docs/VEHICLES.md](docs/VEHICLES.md)) |
| Nomi reali dei negozi, targhe di vie, chiese e monumenti; panchine reali dove siedono gli anziani (v0.3.0; dalla v0.11.0 con i pezzi nuovi qui sopra) | ✅ (vedi [docs/CITY_GENERATION.md](docs/CITY_GENERATION.md)) |
| Interni (v0.11.0): stanze arredate in ogni edificio, scale vere e ascensori, le botteghe di OpenStreetMap allestite per mestiere con chi vende dietro il banco, uffici, scuole, tribunale, chiese; ci si siede | ✅ provati senza il gioco, da guardare in partita |
| **Arredi su misura** fatti in Blockbench sulle misure vere (v0.11.0), nella scheda creativa: il bar (bancone di Perlato, macchina del caffè a leva, vetrina con cannoli e cassatelle, tavolino di marmo, sedia impagliata, gerani), la strada (lampione storico alto cinque blocchi, lampione stradale moderno di otto, lanterna a muro, croce della farmacia, panchina della Villa), il mercato e il porto (banco e cassetta del pesce, bitta, grande palo a più bracci delle banchine), la facciata (lastra del balcone sulle mensole, ringhiera a petto d'oca, persiane e saracinesche che si aprono, portone del palazzo), le terrazze (serbatoio dell'acqua, antenna con la parabola), lo stendino con i panni, le saline (pale del mulino, paratoia, carriola, pala), la pesca (nasse, reti, àncora, lampara, i gozzi dipinti da remare); i pezzi grandi si posano e cadono interi; nella città generata ci sono già i lampioni (di ghisa nel centro storico e sulle vie pedonali, di acciaio nella città nuova, i grandi pali sulle banchine), le lanterne a muro dei vicoli, i balconi a petto d'oca, le persiane, i serbatoi e le antenne sulle terrazze, i panni stesi nei vicoli | 🟡 nel gioco e provati; mancano gli altri pezzi nella città generata e gli interni (vedi [docs/ROADMAP.md](docs/ROADMAP.md), fase 15) |
| **Zu Gerlando Coppolone**, il primo personaggio con un modello suo (v0.11.0): la caricatura del capo della Fratellanza della Coppola Storta, con la coppola gigante storta che si raddrizza (e torna storta) e cinque battute; la coppola onesta dei pensionati è un oggetto da mettere in testa | 🟡 per ora solo con `/trapani personaggio zu_gerlando`; le scene in cui compare sono in roadmap |
| **Il pescivendolo che abbannìa** (v0.11.0), la prima figura della vita trapanese: grembiule di gomma, stivali bianchi, berretto di lana e uno sgombro in mano; sta davanti al Mercato del Pesce e nelle ore del mercato, quando passa qualcuno, mostra il pesce e grida con le mani a imbuto, la battuta in siciliano sopra la testa con la traduzione | ✅ autotest |
| Altimetria (DEM), Monte Erice | ✅ la città sta sul rilievo vero (terreno LiDAR a 2 m del SITR, TINITALY, fondali EMODnet in `trapani_terrain.tpth`): dimensione alta 960 blocchi, edifici alla quota del loro lotto, strade che seguono il terreno, Erice sopra Y 760. I mondi creati prima vanno rigenerati |
| **Terreno, mare, orizzonte** (v0.11.0): il camminamento in cima alle Mura di Tramontana con i bastioni; Erice con i castelli, le mura elimo-puniche, i tetti di coppi e la nebbia del mattino; le saline con le vasche vere, le chiuse, i cumuli sotto le tegole e i sette mulini con le pale che girano al vento; il porto con il traghetto su cui si sale, gli aliscafi, i pescherecci, il bacino galleggiante e i gozzi dipinti; l'acqua con il colore del posto e la posidonia sul fondo; le Egadi, Monte Cofano ed Erice all'orizzonte, con le luci di notte | 🟡 codice e prove fatti, niente ancora visto nel gioco (vedi [CHANGELOG.md](CHANGELOG.md)) |
| Strade tagliate nel pendio come in una città vera (v0.11.0): in piano di traverso, mezze lastre sui gradini, ogni palazzina alla quota della strada davanti alla sua porta | ✅ verificato porta per porta intorno al Corso e a Erice (`accessibilita-ingressi.csv`) |
| **Il verde vero** (v0.11.0): i 1.213 alberi di OpenStreetMap con la loro specie (eritrine dei viali, grandi ficus dei parchi con le radici aeree, Washingtonia, palme delle Canarie e da dattero, olivi, pini a ombrello) e foglie disegnate apposta; i parchi con le specie di Trapani | ✅ (mancano i viali non mappati) |
| **Altezze e facciate vere** (v0.11.0): 26.156 edifici (erano 5.306), alti quanto li misurano il laser e la carta 1:2000; una grammatica di facciata per ogni epoca (palazzi con il piano nobile, i balconi a petto d'oca e il cornicione, Ottocento, condomini con tapparelle e balconi lunghi, case basse, Erice di pietra, i non finiti), cortili con il loro androne, finestre e portefinestre che si aprono, 38 pezzi nuovi fatti in Blockbench | 🟡 codice e prove fatti; da guardare nel gioco (vedi [docs/CITY_GENERATION.md](docs/CITY_GENERATION.md)) |
| Le strade di Trapani (v0.11.0): selciato vero (lastre grigie, basole, ciottoli, riquadri di Erice, asfalto, marciapiedi), botteghe con le vetrine e le saracinesche dove OSM ha un'attività, portoni di noce dei palazzi, lanterne e panni stesi nei vicoli, serbatoi e antenne sulle terrazze | ✅ provati nell'autotest |
| Lingua **Sicilianu** nel menu lingue del gioco: tutta l'interfaccia della mod in siciliano (941 voci), con l'italiano al passaggio del mouse, sotto il siciliano nel telefono (tasto **I**) e accanto nella scelta del ruolo; restano in italiano Memoria, atti giudiziari, avvisi e nomi propri; i testi di Minecraft sono in siciliano anche loro (7.108, dai blocchi ai sottotitoli dei suoni) e solo comandi, Realms e schermate di prova passano in italiano invece che in inglese; i comandi hanno anche un nome siciliano (v0.11.0) | 🟡 da rivedere con parlanti trapanesi (vedi [docs/studi/SICILIANIZZAZIONE.md](docs/studi/SICILIANIZZAZIONE.md)) |
| Eventi cittadini: i Misteri con i venti gruppi portati dai ceti sugli itinerari ufficiali, le Madri Pietà, Pasqua, Santu Patri al porto, Sant'Alberto, la Madonna di Trapani, i fuochi della festa; le immagini sacre non sono riprodotte (figure velate) | 🟡 codice e prove fatti (v0.11.0); da guardare nel gioco (vedi [docs/EVENTS.md](docs/EVENTS.md)) |
| **Trapani viva** (v0.11.0, fase 9): il sale che cresce sulle aie e si lavora in salina; il pesce venduto al rientro delle barche e il fermo per il caro gasolio; diciassette linee di autobus con gli orari veri, paline, terminal, minibus del centro e parcheggi a strisce; la nave da crociera con la passerella, i turisti e il gioco della guida; gli aerei di Birgi | 🟡 codice e prove fatti; da guardare nel gioco (vedi [docs/VEHICLES.md](docs/VEHICLES.md), [docs/EVENTS.md](docs/EVENTS.md)) |
| **La provincia a tappe** (v0.11.0, fase 12): l'app Provincia con le pagine dei 24 comuni (storia, curiosità, paesaggio, cibo, dialetto, feste, mafia e antimafia, con le fonti) e diciassette viaggi in corriera, treno o traghetto notturno con salto di tempo, ognuno con la sua cartolina dipinta | 🟡 codice e prove (`ProvinciaTest`), da vedere nel gioco |
| **Treno per Paceco e Marsala** (v0.11.0): un regionale di due carrozze sui binari della mappa, binario unico con l'incrocio a Paceco, tre corse al giorno, biglietto in stazione, la giornata a Marsala su una cartolina | 🟡 codice e prove fatti (`TreniTest`); da guardare nel gioco |
| **Aliscafi per le Egadi** (v0.11.0): sette corse al giorno nel porto, ferme con il maestrale; biglietto al terminal, il ponte di poppa, la giornata a Favignana, Levanzo o Marettimo raccontata su una cartolina dipinta | 🟡 codice e prove fatti (`NavigazioneTest`, `BiglietteriaTest`); da guardare nel gioco |
| **Funivia per Erice** (v0.11.0): la linea vera di OpenStreetMap, 3 km e diciassette piloni, quarantasette cabine da otto posti, gli orari del 2026, ferma con il maestrale | 🟡 codice e prove fatti (`LineaTest`, `BiglietteriaTest`, anteprime delle stazioni senza il gioco); da guardare nel gioco (vedi [docs/VEHICLES.md](docs/VEHICLES.md)) |
| Memoria: schede documentarie sulle vittime innocenti delle mafie nel Trapanese, con fonti | ✅ (vedi [docs/EVENTS.md](docs/EVENTS.md)) |

La roadmap completa è in [docs/ROADMAP.md](docs/ROADMAP.md). Gli studi da cui nascono le fasi 9-17 sono in [docs/studi](docs/studi/): Trapani, cultura siciliana, mafia e antimafia nel Trapanese, i comuni della provincia (agro ericino ed Egadi, sud-ovest, est e Valle del Belice), la storia della mafia e dell'antimafia nella provincia, lo Stato contro le mafie (istituzioni, processi, collaboratori e testimoni di giustizia), la fedeltà visiva di Trapani, il catalogo di arredi, oggetti e personaggi da fare in Blockbench, l'analisi completa della mod NapuliCraft (solo idee) e il piano per il siciliano dappertutto. Dal 20 dicembre 2026 ci sono anche i quattordici studi delle fasi 19-32 (719 idee numerate): strade, servizi e corrieri; la provincia viva comune per comune; comprare, abitare e affittare casa, con l'agente immobiliare e i raggiri da riconoscere; orari, negozi di vestiti e botteghe specializzate; chiese, clero e Caritas; sindaco eleggibile ed elezioni comunali e del Libero Consorzio; terreni, orto e impresa propria con l'ufficio; i Vigili del fuoco con gli incendi da spegnere e gli animali da salvare; gli ospedali di Trapani e Marsala con il 118 e l'elisoccorso; forze armate, servizio militare e servizio civile; armi civili, licenze e caccia regolata; droghe e dipendenze con le loro conseguenze; la notte di San Silvestro con petardi e fuochi; la vita di tutti i giorni. Sono documenti interni di lavoro, con le fonti, non contenuti di gioco.

## Requisiti

- Minecraft Java Edition **26.4**
- Fabric Loader **0.20.1** o successivo
- Fabric API **0.169.4+26.4**
- Java **25**

## Installazione

1. Installa Fabric Loader per Minecraft 26.4.
2. Copia il jar della mod (compilalo con `.\gradlew.bat build`: lo trovi in `build/libs/`; i rilasci compilati stanno nella cartella locale `dist/`, che non è nel repository) e Fabric API nella cartella `mods`.
3. Avvia il gioco, crea un mondo e digita `/trapani entra`.

## Come si gioca

- In alto a sinistra un riquadro mostra **dove sei** (v0.6.0): via e civico più vicino, quartiere e comune, il monumento, il negozio o l'edificio in cui ti trovi con piani e altezza; il tasto **H** lo mostra o lo nasconde.
- `/trapani entra` ti porta sul Corso Vittorio Emanuele. Alla prima visita ricevi il **telefono** e scegli il tuo **ruolo** (cittadino, una delle organizzazioni immaginarie, forze dell'ordine, giornalista, avvocato).
- **Tasto destro** su un cittadino per parlargli: presentati, chiacchiera, chiedi le novità, compra al banco, offri un caffè, chiedi lavoro; agli agenti puoi anche consegnarti.
- **Y** (o tasto destro col telefono) apre lo smartphone: messaggi (anche ai giocatori collegati), contatti da **chiamare**, portafoglio, mappa, notizie, missioni, fascicolo giudiziario, indagine, immobiliare (affitto, acquisto, mutuo), **taxi**, Memoria.
- **B** apre la bacheca investigativa (forze dell'ordine e giornalisti).
- Con la lingua **Sicilianu** (Opzioni → Lingua, v0.11.0) la mod parla siciliano: passa il mouse su un messaggio in chat, un pulsante o una voce del telefono per leggerla in italiano; nel telefono il tasto **I** (o la pastiglia «IT» in alto) mette l'italiano sotto il siciliano.
- Veicoli: le chiavi comprate dai concessionari reali chiamano il tuo mezzo; **W/S** gas e freno, **A/D** sterzo, accovacciati e colpisci per parcheggiarlo. Il traffico rispetta i semafori reali.
- In alto al centro l'indicatore della missione mostra direzione e distanza; in alto a destra i contanti; le stelle indicano quando sei ricercato.
- Ogni 28 giorni di gioco escono i **Misteri** dalla Chiesa del Purgatorio (giorno 7) e ci sono i fuochi della festa sul porto (giorno 17).

## Comandi

| Comando | Descrizione | Permesso |
|---|---|---|
| `/trapani` | aiuto | tutti |
| `/trapani entra` / `esci` | entra a Trapani / torna da dove sei venuto | tutti |
| `/trapani info` | via più vicina, edificio, indirizzo, coordinate reali con link OpenStreetMap | tutti |
| `/trapani vai via <nome> [civico]` | davanti alla porta di quel civico (o del più vicino), con i suggerimenti dei nomi mentre scrivi: `/trapani vai via Fardella 159` | tutti (configurabile, v0.6.0) |
| `/trapani vai piazza <nome>` / `quartiere <nome>` | al centro di una piazza, di un quartiere, di una borgata o di un paese della mappa | tutti (configurabile, v0.6.0) |
| `/trapani vai meta <nome>` / `posto <nome>` | a una meta dell'Atlante, o a un negozio o servizio della guida | tutti (configurabile, v0.11.0) |
| `/trapani mappa` | posizione nella griglia e link alla mappa reale | tutti |
| `/trapani calendario` | che giorno è del ciclo e che cosa c'è oggi in città (v0.11.0) | tutti |
| `/trapani npc` · `npc inspect` | statistiche popolazione · scheda del cittadino più vicino | tutti |
| `/trapani npc dove <nome>` | dove si trova adesso un cittadino (v0.11.0) | operatori |
| `/trapani economia` | saldo e ultimi movimenti | tutti |
| `/trapani economia preleva|versa <euro>` | contanti al bancomat (solo vicino a banche/ATM/poste reali) | tutti |
| `/trapani telefono` | riconsegna il telefono e mostra il numero | tutti |
| `/trapani fazione` | ruolo, grado, reputazioni, relazioni tra organizzazioni | tutti |
| `/trapani ruolo` | riapre la scelta se non l'hai ancora fatta | tutti |
| `/trapani missioni` | incarichi in corso | tutti |
| `/trapani giustizia` | livello di ricerca, procedimento in corso, casellario | tutti |
| `/trapani indagine` | il caso aperto (forze dell'ordine e giornalisti) | tutti |
| `/trapani famiglia` | incarichi dell'organizzazione e carriera | tutti |
| `/trapani casa` | torna alla porta di casa tua | tutti |
| `/trapani giustizia ricercato <0-5>` · `/trapani giustizia libera` | imposta il livello di ricerca · chiude il procedimento | operatori |
| `/trapani famiglia incarico <tipo>` | assegna un incarico del Sistema della Busta (anche `messaggio_provincia`, la lettera per un gruppo della provincia) | operatori |
| `/trapani indagine rete` | apre un caso «La rete» sulla rete più forte della provincia | operatori |
| `/trapani personaggio zu_gerlando` | fa comparire Zu Gerlando Coppolone davanti a te | operatori |
| `/trapani personaggio pescivendolo` | fa comparire il pescivendolo davanti a te | operatori |
| `/trapani veicolo <tipo>` | fa comparire un veicolo (motorino, utilitaria, motocarro, autobus) | operatori |
| `/trapani evento misteri\|festa\|fine` | avvia la Processione dei Misteri o i fuochi della festa, o li termina | operatori |
| `/trapani evento sciopero\|lavori\|concerto\|crociera\|mostra\|normale` | fa di oggi un giorno così, o lo riporta normale (v0.11.0) | operatori |
| `/trapani pompieri <caso>` | fa succedere vicino una chiamata dei Vigili del fuoco (`gatto`, `ramo`, `pentola`, `auto`, `porta`, `cantina`, `incidente`, `gas`, `cornicione`, `albero`, `cassonetto`, `ascensore`, `chiusa`, `appartamento`, `pozzo`, `cavallo`, `riccio`, `biscia`, `gabbiano`, `sciame`, `disperso`, `mare`, `crepa`, `fondale`) | operatori |
| `/trapani incendio` · `incendio spegni` | prova un incendio di campagna vicino, li spegne tutti | operatori |
| `/trapani grande_incendio <bosco>` | fa cominciare il grande incendio in un bosco (`erice`, `cofano`, `zingaro`, `scorace`, `angimbe`, `montagna_grande`, `pantelleria`) | operatori |
| `/trapani pioggia <mm>` | la pioggia di oggi: cielo, allerte e strade allagate seguono | operatori |
| `/trapani provincia` | i gruppi immaginari della provincia: zone, alleanze, reti, forza | tutti |
| `/trapani provincia giorno\|operazione` | fa passare un giorno nella provincia o parte un'operazione delle forze dell'ordine | operatori |
| `/trapani adesivi` | la città si sveglia con gli adesivi contro il pizzo (evento unico, cinque giorni) | operatori |
| `/trapani denuncia` | le organizzazioni provano con un negozio, il titolare denuncia e l'associazione antiracket chiama la città | operatori |
| `/trapani vai <monumento>` | teletrasporto ai monumenti | tutti (configurabile) |
| `/trapani disegno` · `guarda muri\|salita` · `muri\|salite no\|prova\|tutto` · `materiali larghi\|piccoli` | com'era e com'è, mentre si guarda: i muri sulla linea vera, le vie in salita, i materiali larghi ([docs/STRADE_VERE.md](docs/STRADE_VERE.md), v0.11.0) | chi gioca nel proprio mondo, chi amministra un server |
| `/trapani audit` | statistiche del dataset della città | operatori |
| `/trapani performance` | tempi del direttore della popolazione e della generazione | operatori |
| `/trapani dialoghi` | statistiche delle battute | operatori |
| `/trapani economia dai <giocatore> <euro>` | accredito amministrativo | operatori |
| `/trapani ruolo reset` | azzera il proprio profilo | operatori |
| `/trapani reload` | ricarica `config/trapani-mafia.json` | operatori |

I comandi per tutti hanno anche un **nome siciliano** (v0.11.0), in ogni lingua: `trasi` (entra), `nesci` (esci), `unni` (info), `genti` e `genti talia` (npc, npc inspect), `sordi`, `sordi pigghia|metti` (economia, preleva, versa), `telefunu`, `fazzioni`, `ruolu`, `ncarichi` (missioni), `giustizzia`, `ndagini`, `famigghia`, `pruvincia`, `vai strata|chiazza|quarteri` (vai via, piazza, quartiere). Esempio: `/trapani vai strata Fardella 159`.

## Configurazione

`config/trapani-mafia.json` (creato al primo avvio, valori fuori intervallo corretti automaticamente):

```json
{
  "population": { "virtualResidents": 3600, "maxActive": 120, "maxActivePerPlayer": 60,
                  "spawnPerSecond": 6, "spawnRadius": 56, "despawnRadius": 88, "minSpawnDistance": 14, "simulationSlice": 150 },
  "economy": { "startingCashCents": 5000, "startingBankCents": 20000, "priceMultiplierPercent": 100 },
  "dialogue": { "language": "scn", "subtitles": true, "ambientCooldownSeconds": 45 },
  "performance": { "tickBudgetWarnMillis": 8, "telemetry": false, "farHouses": true },
  "justice": { "enabled": true, "heatDecaySeconds": 90, "witnessRadius": 20, "detentionSecondsPerPoint": 40,
               "fineCentsPerPoint": 10000, "lawyerFeeCents": 15000, "patrols": true },
  "vehicles": { "parkedCars": true, "parkedCarsPerPlayer": 48 },
  "gameplay": { "roleChoiceOnFirstVisit": true, "npcsInvulnerable": true, "schoolMode": false, "teleport": true },
  "events": { "misteriChurch": "purgatorio", "realHolyWeek": false },
  "townLife": { "enabled": true, "radius": 112, "changesPerTick": 10 },
  "server": { "trapaniIsTheWorld": false },
  "health": { "faintInsteadOfDying": true, "casesPercent": 100 },
  "sicilian": { "italianBeside": false, "italianOnHover": true, "italianFallback": true },
  "graphics": { "trueWalls": "prova", "trueSlopes": "prova", "wideMaterials": true }
}
```

`graphics` (v0.11.0): `trueWalls` disegna i muri storti sulla loro linea vera, `trueSlopes` fa delle vie che salgono una salita vera; valgono `"no"`, `"prova"` (un tratto del Corso, una via sotto Erice) e `"tutto"`. Decide il server. `wideMaterials` è solo per il proprio schermo ([docs/STRADE_VERE.md](docs/STRADE_VERE.md)).

`events.misteriChurch` (v0.3.0) sceglie la chiesa da cui escono e rientrano i Misteri: `purgatorio` (sede storica dei venti gruppi) o `collegio` (Chiesa del Collegio dei Gesuiti, come nel 2026 durante i lavori al Purgatorio).

`events.realHolyWeek` (v0.11.0): con `true` i Misteri escono nel vero Venerdì Santo, secondo la data di Trapani, e non più il settimo giorno di ogni ciclo. Pensata per i server.

`townLife` (v0.11.0): le finestre che si accendono, le persiane e i panni. `radius` è la distanza in blocchi da un giocatore, `changesPerTick` quante cose possono cambiare in un ventesimo di secondo.

`server.trapaniIsTheWorld` (v0.11.0), solo per un server dedicato: Trapani diventa l'unico mondo e chi entra la prima volta nasce davanti alla porta dei genitori ([docs/MULTIPLAYER.md](docs/MULTIPLAYER.md)). Non ancora provata su un server vero.

`health` (v0.11.0): con `faintInsteadOfDying` a `false` in città si muore come in Minecraft, invece di svenire e risvegliarsi in ospedale; `casesPercent` è quanta gente della provincia si fa male o si sente male in un giorno, in centesimi del solito (`0` = nessuno). Che cosa non vedere lo sceglie ognuno per sé, nell'app Salute.

`gameplay.miloCycles` (v0.11.0, predefinito `12`): dopo quanti cicli di 28 giorni, più o meno, riapre la ferrovia Trapani–Palermo via Milo; `0` = mai, restano gli autobus sostitutivi.

`gameplay.teleport` (v0.6.0): con `true` tutti possono usare `/trapani vai`; con `false` solo gli operatori.

`gameplay.schoolMode` (v0.3.0) è la **modalità scuola**: le organizzazioni immaginarie non si possono scegliere e non affidano incarichi, mentre città, mestieri, indagini, beni confiscati e Memoria restano attivi. **Età consigliata: 14 anni e più** (il mod tratta criminalità e corruzione in chiave satirica, senza violenza realistica); è scritto anche nella schermata della scelta iniziale.

`dialogue.language` sceglie la lingua delle battute degli NPC: `scn` (siciliano), `it` o `en`. I sottotitoli seguono la lingua del client.

`sicilian` (v0.11.0) vale solo per chi gioca con la lingua **Sicilianu** e la legge il client: `italianBeside` mostra fin dall'inizio l'italiano sotto il siciliano nelle app del telefono (il tasto **I** lo accende e spegne per la sessione), `italianOnHover` l'italiano al passaggio del mouse su chat, pulsanti e voci, `italianFallback` i menu di Minecraft in italiano invece che in inglese (Minecraft non ha un siciliano suo).


Accessibilità (v0.11.0): `accessibility.reduceEffects` (predefinito `false`) toglie i coriandoli di Carnevale e rende la foschia di scirocco leggera; `sicilian.italianBeside` mostra sempre l'italiano accanto al siciliano, e `sicilian.besideLanguage = "en_us"` mette l'inglese al posto dell'italiano. Chat di prossimità: `gameplay.proximityChat` (blocchi, 0 = spenta). Le autoradio degli altri: `audio.otherRadios` (da 0 a 100, 0 = mute). La traduzione in carcere a piedi: `justice.escortOnFoot` (predefinito `true`). Città protetta: `gameplay.protectCity` (predefinito `true`: in sopravvivenza si rompono solo i blocchi messi dai giocatori, quelli dei propri lotti e ciò che cresce).

## Multiplayer

Tutte le decisioni sono lato server (denaro, acquisti, missioni, relazioni). I dati personali (portafoglio, telefono, profilo, missioni) sono salvati con il giocatore e sincronizzati solo al proprietario. Dettagli in [docs/MULTIPLAYER.md](docs/MULTIPLAYER.md).

## Il repository

| Cartella | Che cosa c'è |
|---|---|
| `src/features/<feature>/` | il codice e le risorse di ogni funzionalità (`main`, `client`, `test`, `main/lang`, `main/resources`): core, arredi, world, food, residents, phone, personaggi, dialogue, economy, factions, missions, justice, investigation, vehicles, racket, realestate, events, civic, usi, viaggi, memoria, interface. Una feature usa solo quelle che vengono prima di lei (`FeatureDependenciesTest`) |
| `src/importer/` | l'importatore che costruisce i dati della città dall'estratto di OpenStreetMap, dal LiDAR, dalla carta tecnica e dalle impronte |
| `tools/` | gli strumenti Python: texture disegnate pixel per pixel, modelli fatti con il Blockbench MCP, suoni costruiti da zero, anteprime delle strade e dei monumenti senza il gioco |
| `art/blockbench/` | i progetti Blockbench di arredi, personaggi, veicoli, navi e vare |
| `docs/` | come funziona ogni sistema, la roadmap, i test; `docs/studi/` gli studi con le fonti |
| `reports/` | resoconti dei test e anteprime disegnate senza il gioco |
| `city-data/atm/` | le linee degli autobus trascritte dagli orari ATM |

**Non sono nel repository** i dati scaricati (estratto OpenStreetMap, modelli del terreno, LiDAR, carta tecnica 1:2000, impronte degli edifici), ognuno con la sua licenza: si riscaricano come spiega [docs/CITY_DATA_SOURCES.md](docs/CITY_DATA_SOURCES.md). I dati già elaborati che la mod usa (città, terreno, orizzonte) sono invece nelle risorse e bastano per compilare e giocare. Restano fuori anche build, mondi di prova e log.

## Compilazione

```powershell
.\gradlew.bat clean build
```

- `.\gradlew.bat test` — test unitari (JUnit 6)
- `.\gradlew.bat runAutotestCity` — test d'integrazione automatico nel client vero (mondo nuovo, città, popolazione, dialogo, scelta ruolo, telefono, missione, acquisto); screenshot in `run/autotest-city/screenshots/`
- `.\gradlew.bat importCity` — rigenera i dati della città dall'estratto OSM (vedi [docs/CITY_DATA_SOURCES.md](docs/CITY_DATA_SOURCES.md))
- `.\gradlew.bat test --tests "*NomeTest"` — una classe di test sola, quella della cosa appena fatta
- `python tools/gen_item_textures.py` e gli altri `tools/gen_*.py` — rigenerano texture, modelli e suoni (vedi sotto)

## Sviluppo

- **Modelli**: arredi, personaggi, veicoli, navi e vare si fanno con il Blockbench MCP (`tools/blockbench_mcp.py`, `tools/entita_bb.py`); i progetti stanno in `art/blockbench/`, le texture le disegna Python. `python -P -E tools/sync_arredi.py` registra gli arredi nella mod.
- **Suoni**: `tools/gen_suoni.py` li costruisce da zero (numpy e ffmpeg), senza registrazioni di terzi.
- **Anteprime senza il gioco**: `CityPreviewTest` scrive i blocchi di un pezzo di città e `tools/preview_strada.py` lo disegna da un punto di vista, di giorno o di notte; `MonumentsTest` e `tools/preview_monumenti.py` fanno lo stesso per i monumenti. `tools/cartolina_anteprima.py` fa di qualsiasi anteprima una cartolina di Trapani (bordo bianco, saluti in corsivo, francobollo con la falce, timbro del giorno); con `TRAPANI_CAMPETTI=1` le anteprime mettono anche le porte e le righe dei campetti restituiti.
- **Test**: i test JUnit girano senza Minecraft avviato; l'autotest nel client vero (`runAutotestCity`) si lancia quando serve guardare tutto insieme. Che cosa è provato e come: [docs/TESTING.md](docs/TESTING.md).
- **Regole**: [CONTRIBUTING.md](CONTRIBUTING.md) e [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md). Contenuti: organizzazioni e capi solo inventati, nessun nome di autori di reati, rispetto per la religione e per le vittime, nessun marchio, la Sicilia non è la mafia.

## Documentazione

- [docs/PUBBLICAZIONE.md](docs/PUBBLICAZIONE.md): cosa serve per pubblicare su Modrinth e CurseForge, testi e controlli.
| Documento | Argomento |
|---|---|
| [ROADMAP](docs/ROADMAP.md) | le fasi, che cosa è fatto e che cosa manca |
| [ARCHITECTURE](docs/ARCHITECTURE.md) | feature, dipendenze, servizi, dati persistenti |
| [CITY_DATA_SOURCES](docs/CITY_DATA_SOURCES.md) · [CITY_GENERATION](docs/CITY_GENERATION.md) · [STRADE_VERE](docs/STRADE_VERE.md) | da dove vengono i dati, come si costruisce la città e come si disegna |
| [NPC_SIMULATION](docs/NPC_SIMULATION.md) | censimento, quartieri, routine, chi viene da fuori |
| [EVENTS](docs/EVENTS.md) · [CIVIC](docs/CIVIC.md) | calendario, processioni, eventi del giorno, beni confiscati, Memoria |
| [PROVINCIA](docs/PROVINCIA.md) | i venticinque comuni, chi li governa, il Consorzio, le strade |
| [ECONOMY](docs/ECONOMY.md) · [FACTIONS](docs/FACTIONS.md) · [JUSTICE](docs/JUSTICE.md) | soldi, organizzazioni immaginarie, giustizia |
| [GIORNATE](docs/GIORNATE.md) · [QUOTIDIANO](docs/QUOTIDIANO.md) | feste, visite e lavori di un giorno nella provincia; sportelli, sport, motori, animali |
| [VEHICLES](docs/VEHICLES.md) · [PHONE_SYSTEM](docs/PHONE_SYSTEM.md) · [USI](docs/USI.md) | mezzi e autobus, telefono, arredi che si usano |
| [MULTIPLAYER](docs/MULTIPLAYER.md) · [PERFORMANCE](docs/PERFORMANCE.md) · [TESTING](docs/TESTING.md) | server, prestazioni, prove |
| [studi](docs/studi/) | Trapani, cultura siciliana, mafia e antimafia, la provincia, lo Stato, la fedeltà visiva, il siciliano: documenti di lavoro con le fonti |
| [CHANGELOG](CHANGELOG.md) | che cosa è cambiato, versione per versione |


## Crediti e licenze

- Codice e asset originali: **MIT** (vedi [LICENSE](LICENSE)).
- Dati geografici: **© OpenStreetMap contributors**, Open Database License (ODbL) 1.0. Il file `trapani_city.tpcd` è un database derivato distribuito sotto ODbL; le altezze e le case che OSM non ha vengono dal LiDAR del Ministero dell'Ambiente (CC BY 4.0), dalla carta 1:2000 della Regione Siciliana (CC BY 4.0) e dalle impronte di Microsoft (CDLA-Permissive-2.0). Vedi [NOTICE](NOTICE).
- Riferimento architetturale: Napulicraft (MIT). Nessun codice o asset è stato copiato; vedi [NOTICE](NOTICE).
- Tutte le skin, texture e battute sono state create per questo progetto. I modelli degli arredi e dei personaggi sono stati fatti con Blockbench (progetti in `art/blockbench`), le loro texture disegnate pixel per pixel da `tools/gen_arredi_textures.py` e `tools/gen_personaggi_textures.py`. Le battute in siciliano marcate `da_verificare` attendono la revisione di un parlante trapanese.
