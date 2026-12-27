# Droghe e dipendenze (fase 30)

Le dipendenze come le racconta un film maturo, non come le spiega un manuale: sostanze che non esistono, nessun mercato, nessuna istruzione, tutto il peso su quello che viene dopo e su come se ne esce. Viene dallo studio [DROGHE_DIPENDENZE.md](studi/DROGHE_DIPENDENZE.md) [DD]. Codice in `src/features/ombre`. **Niente di quello che è scritto qui è stato ancora visto nel gioco**: è provato con i test e con disegni fatti fuori.

## Regole che valgono ovunque

- **Niente di vero.** Nessuna sostanza reale, nessuna quantità, nessun modo di prenderla, nessun effetto sul corpo, nessun prezzo, nessun posto dove trovarla. Lo controlla `OmbreBaseTest.nothingOneCouldLearnFrom` su tutti i testi e i dati del modulo.
- **Nessun mercato.** Non si compra, non si vende, non si guadagna. Chi gioca non può spacciare, nemmeno per perderci.
- **Le organizzazioni non c'entrano con chi gioca**: nessuna missione, nessun grado.
- **Nessun minorenne** in una scena di uso, offerta o consegna.
- **Mai il gesto.** Una figura in ombra, il capo che si china, nero. Le pose ammesse sono sei (`Ripresa.POSE`) e un'altra non si può nemmeno scrivere nel file.
- **Ogni sì è una perdita**, sempre; chi chiede aiuto sta sempre meglio di chi non lo chiede.
- **I numeri veri** (centralini, emergenze) solo se verificati, con la data.

## Livelli [DD-1]

`shadows.level` in `config/trapani-mafia.json`, oppure `/trapani ombre livello …`, oppure il pulsante «Dipendenze» nella schermata che crea un mondo.

| livello | cosa c'è |
|---|---|
| `spento` | solo prevenzione e servizi: le scuole, il camper, chi ascolta |
| `racconto` (**com'è all'inizio**) | le persone, le famiglie, quello che fa lo Stato; se una sera qualcuno offre qualcosa, si può solo dire di no, in tre modi |
| `film` | si può anche dire di sì: uno stacco di due secondi, e poi tutto quello che viene dopo |
| `pieno` | come `film`, con un'inquadratura di quattro secondi; mai più dettagliata |

- `film` e `pieno` chiedono **due cose**: il secondo file della mod e un avviso letto da chi dichiara di avere diciott'anni (`shadows.noticeConfirmed`). L'avviso dice che cosa c'è e quali numeri veri si possono chiamare. Senza, valgono come `racconto`. Chi torna indietro se lo vede richiedere.
- Su un server decide il server. Con la modalità scuola del gioco il livello è sempre `spento`.
- La prima volta che si entra in una città con un livello diverso da `spento`, una riga dice di che cosa si parla, come si spegne, dove si trova una mano.
- Che cosa è permesso a ogni livello sta in una sola tabella, `Regole`; tutto il resto della fase chiede lì.

## Due file [DD-48]

`./gradlew ombreJar` prepara **«Trapani Mafia — Ombre»** (`trapani-mafia-ombre-<versione>.jar`, 18+): il catalogo inventato e le inquadrature, tre kilobyte. Da solo non fa niente. Il file principale non li contiene: `controllaJar`, che gira a ogni `assemble`, apre tutti e due i file e ferma tutto se si sono mescolati. I nomi inventati stanno solo lì, e un test controlla che nessun altro testo della mod li scriva.

## Il catalogo [DD-2]

Sei nomi in tre famiglie inventate per il gioco: la calma, la sveglia, la visione. Di ognuno si sa come si chiama, quanti secondi dura sullo schermo, quanti ne dura la caduta, quanto manca dopo, in che cosa è avvolto. **Il file non ha posto per altro**: con un campo in più viene rifiutato. I sei nomi sono stati cercati in rete il 27 dicembre 2026 e non risultano gergo né marchio di niente.

## Come si sta [DD-3, DD-4]

- **L'effetto** sale, resta poco, se ne va: la calma sbiadisce tutto e rallenta, la sveglia fa vedere solo quello che si ha davanti, la visione mescola i colori. **La caduta** dura più del doppio: buio ai bordi, passo lento, fame. Messi insieme, si perde sempre.
- **L'abitudine** cresce ogni volta e scende da sola di due punti al giorno, quattro con qualcuno che aiuta. Oltre i 30 si comincia a sentire la mancanza; oltre i 70 si trema.
- **Il no rafforza**: chi rifiuta diventa più fermo, e a chi è fermo l'abitudine si attacca meno.
- **Nessun vicolo cieco**: con il solo passare del tempo tutto torna com'era. Nessuno muore perché gli manca qualcosa. Provato con cento persone che vivono in cento modi.
- **Chi ricade perde il conto dei giorni, non quello che ha imparato**: un decimo, non di più [DD-22].
- Niente lampeggia: la cosa più veloce fa un giro in tre secondi, e un test guarda lo schermo tick per tick. Con `accessibility.reduceEffects` resta un segno piccolo in un angolo.

## La serata, e il no [DD-7]

Un venerdì o un sabato, dopo le dieci, quando si è fuori con la comitiva o vicino a un gruppo in via Torrearsa o sul lungomare: otto volte su cento. Uno si avvicina e parla piano. **Si può dire di no in tre modi**: secco, ironico, sincero. Tutti e tre danno fiducia e fermezza, nessuno fa perdere un amico; a chi ha ammesso di avere paura, una volta su tre, il giorno dopo arriva un messaggio: «L'ho buttata».

- Mai davanti a una chiesa, vicino a una scuola, a un parco giochi, a un ospedale, a un cimitero; mai nei giorni di memoria, delle feste solenni e dei morti; mai se c'è un minorenne a portata di voce.
- Dove si può dire di sì (`film`, `pieno`), chi l'ha detto **viene cercato**, dalla stessa persona, ogni sera, sempre più spesso. Ogni no dimezza le visite, dopo tre non viene più nessuno.
- Per vederla subito: `/trapani ombre prova serata`.

## Che cosa costa [DD-8, DD-9, DD-10, DD-11]

- **Nessun prezzo, da nessuna parte.** La mattina dopo nel portafoglio manca qualcosa: niente la prima volta, poi da venti a novanta euro, un quinto in più ogni tre volte. Se non basta, ha pagato un conoscente e li rivuole entro tre giorni; se non arrivano perde la pazienza, e il Fondo antiusura si fa avanti prima di chiunque altro. Si restituisce dall'app «Aiuto».
- **Il mastro** se ne accorge: mezza paga e una parola, poi un giorno a casa, alla terza volta in dieci giorni ti manda via, e gli dispiace. Dopo quattordici giorni puliti si bussa, e il grembiule è dove l'avevi lasciato (il grado resta).
- **Chi ha in mano la vita di altri non comincia nemmeno il turno**: 118, ospedale, Vigili del fuoco, forze armate, guardia giurata, autisti, corrieri, vigili urbani, raccolta dei rifiuti (`core/Lucidita`).
- **A casa** lo vedono prima di te: dopo tre giorni la mamma chiede, dopo sette chiama ogni sera, dopo quattordici è sotto casa con una teglia, dopo ventuno c'è una cena con tutti intorno al tavolo. Si può ascoltare o alzarsi: la sedia resta lì. Dopo ognuna, una riga dice dove trovare aiuto. Se smetti, respirano.
- **Il quartiere** racconta di averti visto stare male, con la credibilità di tutte le voci. Mai da chi, mai che cosa.

## Quando va male [DD-12, DD-13]

- **Può essere qualsiasi volta, anche la prima**: quattro su cento, sempre. Due volte in due giorni, con poche forze, mentre si sta ancora cadendo: molto di più, fino a sessanta. Nessun testo dice mai che una volta sola non fa niente.
- **Il corpo avvisa.** Quaranta secondi prima si apre da sola una pagina con due tasti: «Chiama il 118», «Chiama casa». Chi chiama subito vede arrivare l'ambulanza prima di cadere.
- **Poi si è a terra**, e vale tutto quello che c'è dalla fase 27: chi passa si ferma, telefona e resta; se non c'è nessuno la chiamata parte da sola. Chi soccorre usa una «fiala di soccorso», e il gioco non dice altro.
- **Quasi tre minuti da soli** e il malore diventa grave: tre giorni di ricovero invece di una notte.
- **Nessuno muore a schermo.** Dopo un malore grave c'è uno schermo nero, una volta: «Per un momento, qui, la storia finiva. È un gioco, e qualcuno l'ha riaperta. Fuori non succede.»
- **La mattina** una dottoressa con due bicchieri di tè fa una domanda, una volta sola: vuole un appuntamento? Sì o non adesso, e la porta resta aperta. Il soccorso non costa niente; il mastro ha saputo, e per due giorni ti manda a riposare senza segnarlo.

## Bruma e i controlli [DD-14, DD-17, DD-40]

Bruma è un pastore, porta una pettorina e lavora con il naso. Non abbaia a nessuno. Quando il turno sta per finire si fa accarezzare.

| dove | quando | quante volte si siede |
|---|---|---|
| imbarco dei traghetti | lunedì e venerdì, 8-10:30 e 16:30-18:30; sabato mattina | 40 su 100 |
| autostazione, dove parte il pullman per l'aeroporto | mercoledì e domenica, 8-10:30 e 15-17 | 40 su 100 |
| posto di blocco | martedì e sabato, 21-24 | 15 su 100 |
| via Torrearsa | un giovedì sera ogni due | 3 su 100 |
| banchina dei container | martedì e giovedì, 8:30-12 | annusa le casse |

Nei giorni di festa dorme. Il terminal civile di Birgi nel gioco non c'è, quindi i controlli «dell'aeroporto» si fanno dove si sale sul pullman.

- **Chi non ha niente** vede una coda che si muove, o una frase di chi tiene il guinzaglio.
- **Chi ha raccolto qualcosa e non l'ha consegnato** può trovarsela seduta davanti. Darlo subito: una lettera. Dire che si sbaglia: tasche svuotate davanti a tutti, meno stima in città, la lettera lo stesso.
- **Più di tre**, è una denuncia: detenzione. Cedere o vendere non è una scelta che il gioco vieta: non esiste, perché quello che si trova è un numero e non un oggetto.
- **Sulla banchina** ci sono un container aperto, sei casse, un tavolo con il registro, due della Guardia di Finanza e qualcuno delle Dogane. In una cassa c'è sempre un pecorino per la zia; in un'altra, una mattina su due, quello che cercano. Chi guarda come si comporta Bruma può dire la sua, una volta al giorno. Di che cosa ci fosse dentro non si dice mai niente.

## La Prefettura [DD-15]

Non è un reato e non c'è un giudice. Tutti i tempi sono **del gioco**, non della legge.

1. Dopo tre-sette giorni arriva una lettera, con il giorno e un secondo giorno per chi non può.
2. Palazzo del Governo, dal lunedì al venerdì, 9-13: una stanza, una scrivania con una pianta, tre domande. Nessuna risposta è vietata; conta quante sono schiette, e averlo detto subito a Bruma vale una risposta.
3. **La prima volta**, con due risposte schiette, finisce con un consiglio.
4. **Altrimenti due strade**: la patente in un cassetto per 14 giorni, oppure cinque firme al servizio per le dipendenze in 14 giorni, e la patente torna subito.
5. **Chi non si presenta** perde la patente per 21 giorni.

`ControlliTest` fa vivere quattrocento persone per duecento giorni: finisce sempre, la patente torna sempre, non c'è mai una cella.

## Alla guida [DD-16]

Quando non si è in sé il volante va un po' per conto suo e il freno arriva tardi: si guida ancora, ma peggio (`client/Mani`). Al posto di blocco una penna da seguire con gli occhi. Scendere o rifiutare porta alla stessa denuncia; chi rifiuta resta senza patente più a lungo. Il mezzo va alla depositeria con le spese di sempre, e a casa si torna in autobus.

## L'inchiesta [DD-39]

Un caso in più per chi indaga: un container più corto dentro che fuori. Si seguono le bolle, i soldi, una telefonata sul pesce in un giorno di mare grosso. In fondo c'è sempre una delle organizzazioni inventate. È un lavoro della polizia e del giornale: nessuna missione fa portare niente a nessuno.

## Il servizio per le dipendenze [DD-18, DD-26]

Esiste davvero, in cinque città della provincia (e a Pantelleria). **Indirizzi e orari sono quelli veri**, dalla [pagina dell'ASP di Trapani](https://www.asptrapani.it/servizi/menu/dinamica.aspx?ID=19134) guardata il 27 dicembre 2026; case e persone sono del gioco. A Trapani una casa bassa sul viale della Provincia, davanti ai padiglioni della Cittadella della Salute, con sala d'attesa, bancone senza vetro, una stanza con due poltrone e una con otto sedie; ad Alcamo, Marsala, Mazara e Castelvetrano una porta piccola, sul posto libero più vicino al punto che la mappa dell'Istituto superiore di sanità dà per quell'indirizzo: a 21 passi a Mazara, 32 a Castelvetrano, 38 a Marsala, 76 ad Alcamo, dove via Cernaia ha solo case attaccate e la porta sta nella piazza accanto. Dal lunedì al venerdì, 8:30-13:30; il martedì e il giovedì anche 15-17:30. Le sedie in cerchio e il pomeriggio di chi sta accanto (venerdì 15-17) sono del gioco. I telefoni delle sedi non si scrivono da nessuna parte: chi lavora lì non deve ricevere scherzi.

- **Otto incontri**, a tre giorni l'uno dall'altro: accoglienza, due per conoscersi, il patto, quattro per dire come va. Tre risposte ogni volta, nessuna sbagliata.
- **Il patto** ha tre righe. Due le scrivono loro. La terza la scegli tu, e conta: una sera a settimana al gruppo, dirlo a casa, non passare più da certe strade.
- **Tre assenze di fila** e la cartella si chiude. Si riprende sempre da dove si era, mai dall'inizio.
- **Non si parla mai di terapie**: non è un argomento da gioco.
- Chi non ha mai preso niente trova lo stesso qualcuno che ascolta, e l'invito a spostare le sedie il lunedì.
- **La Caritas** fa da ponte: al centro di ascolto si può dire «Non è una bolletta», e la volontaria sa dove mandarti.

## Le sedie in cerchio [DD-23]

Lunedì e giovedì, 19-20:15, nella sede di Trapani. Sei persone della città che ci sono passate, due sedie vuote, i biscotti. Ogni sera una storia diversa (otto in un anno di gioco). Si dice una frase o si sta zitti: vale uguale. Non c'è niente da completare.

## Casa Maestrale [DD-21]

Inventata, in un campo vero a sud della città dove la mappa non ha case (`city/terreni_nostri.json`): un cancello senza cancello, la cucina più grande delle altre stanze, la tavola sotto la pergola, l'orto, la tettoia dove si rifà il fondo alle sedie, un carrubo con otto sedie sotto.

- Ci si va quando al servizio ti conoscono un po' (tre incontri). Si sceglie: 21, 42 o 90 **giorni di casa**.
- **Un giorno vissuto fino in fondo ne vale quattro**: la mattina orto, cucina o sedie; alle 15 il cerchio; alle 19:30 la campana e la tavola. Con due cose su tre ne vale tre, con una due. Sono 6, 11 o 23 giorni della città.
- Le persone della casa stanno dove l'ora le vuole, dalle sette alle undici di sera.
- **Si va via quando si vuole.** Si perde il conto, non quello che si è imparato. Dopo due giorni senza vederti il letto va a un altro, la sedia no.
- L'ultima sera, sul nono gancio della mensola, c'è una tazza con il tuo nome.
- Mentre stai lì nessuno viene a offrirti niente.

## Lavorare di nuovo [DD-24]

Chi arriva in fondo agli otto incontri o a Casa Maestrale riceve un messaggio da «Terra Ritrovata»: trenta giorni tra gli ulivi, la mattina, a mezza paga. Con dodici turni pieni ti tengono otto volte su dieci: socio a paga intera, e due righe al vecchio mastro che riapre la porta. Se non va, si può sempre chiedere di entrare tra i soci.

## Chi sta accanto [DD-25]

Il venerdì, 15-17, a Trapani (era il mercoledì, ma nel calendario corto della città Pasqua e Sant'Alberto cadono sempre di mercoledì: ne saltava uno su due): quattro scene piccole (i soldi, la telefonata del capo, la mezzanotte, «smetto da lunedì»). Si può coprire, restare o perdere la pazienza. «Nessuna era sbagliata: era stanchezza.» Si esce con quattro righe per il frigorifero.

## La storia di un amico [DD-21, DD-25, DD-35]

Per chi gioca al livello «Racconto», dove ci sono solo storie. Dopo otto giorni in città, la persona con cui vai più d'accordo ti chiede cinquanta euro. Poi dieci scene in un mese e mezzo: sua madre che scrive, una panchina di notte, l'ospedale, una domanda, una porta sul viale, Casa Maestrale, una domenica con le arance, un inciampo dopo quarantuno giorni, una tavola.

- Si può coprire, restare o dire la cosa sbagliata. **Finisce sempre a quella tavola**: `RitornoTest` percorre tutte le 59.049 strade, più quella di chi non c'è mai. Cambia solo dove ti fanno sedere.
- Non si vede e non si nomina mai niente.
- Alla fine ti porti a casa una sedia storta.

## Chi ricade [DD-22]

La mattina dopo una ricaduta si apre una pagina: i giorni tornano a zero, la strada fatta no (se ne perde un decimo). Sotto, tre passi piccoli: una telefonata, un appuntamento, una sedia.

## La città [DD-34…DD-38, DD-41, DD-42]

Dal livello «Racconto» in su, e mai in modalità scuola per quello che riguarda le persone.

**Che cosa se ne dice** (`Parola`, `Dicerie`). Alla domanda sulla casa del viale ognuno risponde a modo suo: 49 su 100 aiutano, 33 evitano, 18 sparlano. Conta il mestiere (chi vede la gente per lavoro sa come va) e conta il carattere, **mai il quartiere**. Si può rispondere: «potrebbe capitare a chiunque» fa ripensare circa metà di chi è contrario. «Meglio starne alla larga» non rende niente e qualcuno ha sentito. Ottantadue battute in `dialogue/ombre_citta.json`; `CittaTest` controlla che anche chi è cattivo non usi mai un'etichetta.

**Chi si confida** (`Confidenze`). Chi c'è passato lo dice solo a chi ha la sua fiducia (30 su 100), non più di una volta ogni tre giorni. Niente, a vederlo, lo distingue dagli altri. A chi ci è ricaduto si può dire «ci andiamo insieme»: per un mese torna tra quelli che si curano, e la mattina dopo scrive.

**Una sera finita male** (`Perdita`, `Silenzio`). Rara: una volta ogni novantun giorni, mai due in sessanta. **Nessun residente del gioco muore**, non si vede e non si dice niente: non chi, non dove, non come. La Gazzetta fa silenzio. La mattina dopo, alle dieci, dodici persone davanti a una parrocchia, due corone, un quaderno, due frasi del parroco. Si può restare un minuto. Non si guadagna niente.

**Le notizie** (`Notizie`). Dodici, a turno, circa un giorno su cinque. Nessun titolo che attiri, nessuna quantità, e accanto a ognuna una riga di servizio. La satira colpisce verso l'alto: il convegno di quattro ore di saluti, il consiglio comunale di undici minuti.

**La radio** (`Merce`, `civic/Radio.PEZZI`). Una sera su quattro chi va in onda prende in giro chi vive del dolore degli altri. Subito dopo, la controvoce: il doposcuola, il 112, gli orari.

**La parrocchia** (`Ponte`). Il parroco non risolve: accompagna. La domenica, dal sagrato, qualcuno dice quando ci sono le sedie. Davanti a una chiesa non succede mai niente di quello che succede nella serata (`Serata.vietato`): il test ha trovato una chiesa che la mappa non segna come tale, e adesso vale anche per lei.

**I ragazzi** (`Ragazzo`, `Ragazzi`). Un'insegnante o un genitore, un telefono nuovo che nessuno ha comprato. Nessun minorenne compare mai. Si può andare al doposcuola, chiamare il 112 («cercheranno quello più grande»), dire che non è affar proprio: in tutti e tre i casi la cosa si ferma. Un test controlla che in nessun censimento un minorenne abbia un lavoro.

**Le organizzazioni**: nessun incarico, nessun grado, nessuna reputazione che c'entri con le sostanze. `CittaTest` legge i sorgenti e i testi di tutta la mod.

## Senza sostanza [DD-43, DD-44]

**Il telefono** (`Sguardo`, `Tempo`). L'app «Tempo» c'è a ogni livello. Lo schermo conta da solo quanto lo si guarda, app per app, e lo dice al server ogni cinque secondi: niente altro, a nessun altro. Mappa, messaggi, portafoglio sono attrezzi e non stancano; Tele Drepano, notizie, gruppi, giornate e case da comprare sì. Dopo tre ore di gioco senza una pausa (due minuti e mezzo) una riga; dopo cinque ti bruciano gli occhi e il telefono torna in tasca. L'attenzione torna in quattro ore da fermi, in una e mezza a piedi. Si può decidere di metterlo via per un'ora.

**Venti euro** (`Fortuna`, `Venti`). Qualcuno che conosci, di una certa età, «sta per vincere». Trenta scontrini, una saracinesca con una luce che cambia colore, la porta del viale (il servizio segue anche questo), quattro fogli su un tavolo e uno senza nome: allo sportello antiusura. Alla fine due caffè, contati al centesimo. Si può coprire, restare, dire la cosa sbagliata: va avanti lo stesso. **Nessuna macchina è mai disegnata, nessuna vincita è mai detta, nella mod non c'è niente su cui puntare**: `TempoTest` lo controlla in tutti i testi.

**Alcol e fumo** restano fuori: è una scelta del proprietario [DD-45].

## Chi c'è passato, in città [DD-34]

Diciotto adulti su mille, un numero del gioco e non di una statistica. Dipende solo da chi sono: non dal quartiere, dal mestiere, dai soldi (`PercorsoTest` li conta in dieci censimenti). Quasi due terzi ne sono fuori. Nessuno lo dice al posto loro.

## Il calendario di chi gira [DD-27…DD-33]

Tutto in `ombre/prevenzione.json`: giorni, orari, posti. Sono regole del gioco. Vale a ogni livello, anche a scuola, e **non parla mai di sostanze**: solo di come si dice di no e di che cosa si fa per un amico.

| cosa | quando | dove |
|---|---|---|
| il camper | martedì e giovedì 16-20, venerdì 17-21 | Piazza Vittorio Emanuele, Piazza Scarlatti, Lungomare Dante Alighieri |
| il camper in provincia | sabato 10-14, un comune per volta | Alcamo (piazza Ciullo), Marsala (via Colocasio), Mazara del Vallo (via Furia Tranquillina), Castelvetrano (piazza Principe di Piemonte): sempre a due passi dal servizio |
| la mattina a scuola | tre l'anno (febbraio, giugno, ottobre), 10-11:30 | quattro cortili, a turno |
| il sabato di giugno | il 27 giugno, 18-21; il messaggio alle 20 | Piazza Vittorio Emanuele |
| Passo Accanto | venerdì e sabato 21-23 | via Torrearsa, Lungomare |
| il corso | martedì 18-19:30, due sere | la stanza delle sedie |

Nei giorni che hanno già qualcosa di loro (la Memoria, i Misteri, la Madonna) non c'è niente di tutto questo. Nell'app «Aiuto», alla voce «dove e quando», ci sono le prossime date e «Portami».

### La ruota [DD-28]

Cinque giri su dodici domande: quanti sono «tutti», che cosa chiede il 118, come si chiama una persona che ha una dipendenza (con il suo nome). Tre risposte, un pensiero dopo ognuna, nessun punteggio e nessun premio. Chi la gira una volta al giorno trova un poco prima la parola «no».

### Tre no [DD-27]

Dieci ragazzi, due che recitano. Si chiede di saltare la scuola, di salire su un muro, di prendere in giro qualcuno: **mai una sostanza, mai una cosa da portare**. Il no può essere secco, con la battuta, sincero. Funzionano tutti e tre, ed è quello il punto.

### La campagna [DD-29]

Lo slogan «Un no stasera, cento sere in più» è della mod: nessuna campagna vera è stata copiata, e i manifesti lo scrivono in fondo. Quattro soggetti: le sere (fine della scuola, Capodanno), l'amico che sta male (l'estate), la porta aperta, le sedie. Quattordici totem alle fermate; ogni tanto due righe tra un programma e l'altro e tra due dischi.

### Il sabato di giugno [DD-30]

La Giornata vera è il 26 giugno. Qui si fa il sabato più vicino e chi legge il messaggio lo dice. Il messaggio è inventato e non contiene numeri.

### Passo Accanto [DD-31]

Nome inventato, cercato sul web. Due persone e una borsa: acqua, una coperta, un telefono, un cartellino con l'indirizzo. In mezzo ci sei tu, con quattro persone per sera. Nessuna chiede: si capisce. Se si sbaglia lo dicono con garbo e si riprova. Una sera su tre qualcuno non sta bene, e allora arriva un'ambulanza vera del gioco. **Non si dà e non si mostra niente che abbia a che fare con le sostanze.** La paga è un'arancina.

### La poltrona [DD-32]

Tre gradi, tra i mestieri della sanità: accoglienza (due persone), educatore (tre, dopo un esame), referente (quattro). Un turno sono quattro ore di gioco, poco più di tre minuti. Di ognuno si decidono **quanto tempo dargli** e **che cosa viene dopo**: un'altra data, casa, una collega, le sedie. Mai una medicina. Chi viene si siede davvero di fronte e parla per il tempo che gli hai dato. Dieci storie; chi capisce arriva a 100, chi tira a indovinare intorno a 63, e nessuno ne esce peggio. La paga la dà la sanità (`Carriere.smonta`): il modulo continua a non dare un soldo a nessuno.

### Il corso [DD-33]

Prima sera, tre cose: guardarsi intorno e fare spazio, chiamare e non riattaccare per primi, restare. Seconda sera le quattro mosse in ordine, su un manichino senza faccia. Niente di medico: «quello che c'è da fare lo dicono loro, per telefono». Dopo, i segni si riconoscono con metà tempo in più (`Allarme.segni`) e l'ambulanza chiamata da chi ha fatto il corso arriva in due terzi del tempo.

## L'app «Aiuto» e la Linea Ascolto [DD-3, DD-19, DD-20]

Sul telefono, a ogni livello, anche a scuola (dove non c'è «Come stai»). Chi la apre quando non sta bene trova prima una cosa sola da fare.

- **Parlare con qualcuno**: i numeri **veri**, da `ombre/servizi.json`. Uno compare solo con `verificato: true` e il giorno del controllo, e la pagina scrive quel giorno. Il 27 dicembre 2026, sulla [pagina dell'Istituto superiore di sanità](https://www.iss.it/numeri-verdi): 112; numero nazionale per le dipendenze 800 940 789, dalle 10 alle 19:30, da cui si arriva a tutte le altre linee; Telefono Verde Droga 800 186 070 (stesse ore), gioco d'azzardo 800 558 822 (10–16), Internet e nuove tecnologie 800 940 717 (13–19:30), alcol 800 632 000 (10–16). Le ore stanno nei dati: se cambiano si cambia un file solo. **Vanno riguardati a ogni rilascio.**
- **Dove sono i servizi**: le cinque sedi, con l'indirizzo **vero** e «Portami». Indirizzi e orari vengono dalla [pagina dell'ASP](https://www.asptrapani.it/servizi/menu/dinamica.aspx?ID=19134) e tornano con la [mappa dell'Istituto superiore di sanità](https://zerosostanze.iss.it/centri); la pagina scrive il giorno del controllo. Le case e le persone sono del gioco.
- **Il mio percorso**: a che punto sei, il prossimo incontro, le sere in cerchio, un appuntamento in un minuto.
- **Un amico sta male**: chiama, resta con lui, parlagli, fai venire chi arriva. A chi soccorre si dice la verità.
- **Linea Ascolto Drepano**: inventata, tra i contatti, dalle 17 a mezzanotte. Una voce calma, tre domande, tre risposte ciascuna e nessuna sbagliata: ventisette strade, tutte finiscono con una mano tesa e con i numeri veri.

## I suoni [DD-4, DD-6]

Dieci, fatti dal niente con `tools/gen_suoni.py`: la ruota del camper, che rallenta; per l'inquadratura stoffa, un respiro, un tonfo e un telefono che vibra; per i tre veli un ronzio diverso ciascuno; per la caduta un vento basso. La musica del gioco tace. Con gli effetti ridotti non si sente niente di tutto questo.

## Quello che si trova per terra [DD-5]

Il sabato e la domenica mattina, dove la sera prima c'era gente: una scatola di latta, una busta, un fazzoletto annodato. Si chiama il 112 e si resta lì, si porta a una pattuglia, o si lascia dov'è. **Non è un oggetto del gioco**: è un numero scritto accanto a chi lo porta (`Tasca`), quindi non si può vendere, regalare, buttare, mettere in un baule. Un test controlla che il modulo non dia mai un soldo a nessuno.

## L'equilibrio [DD-46]

`SimulatoreTest` fa vivere diecimila persone per tre mesi di gioco con le regole vere: chi dice sempre no, chi ogni tanto, chi sempre di più, chi si ferma con una mano, chi ricade. **Nessuna strada con un sì è migliore in niente** (soldi, affetto, forze, tempo, lavoro) e chi chiede aiuto sta sempre meglio di chi non lo chiede. Il grafico: `python -X utf8 tools/preview_equilibrio.py out.png`.

![Quattro grafici: soldi, affetto, forze, ore perse](../reports/equilibrio-dipendenze.png)

## Le inquadrature [DD-6]

Una scala con le cassette della posta, una panchina davanti alle isole, una stanza con la luce della strada che passa dalla persiana. In terra c'è sempre un telefono che si illumina: qualcuno sta chiamando. Con `Esc` la scena si lascia.

## Scelte prese, da confermare

Le undici domande dello studio. Finché il proprietario non dice altro, vale questo.

| domanda | com'è adesso |
|---|---|
| livello iniziale e modulo | «Racconto»; l'uso sta in un secondo file, spento |
| età | 14+ il file principale, 18+ «Ombre» |
| le inquadrature | uno stacco, mai un gesto; i quattro secondi del livello «Pieno» ci sono |
| alcol e fumo | fuori |
| azzardo | solo una storia, mai giocabile |
| numeri veri | sei, mostrati con le ore e il giorno del controllo; **da ricontrollare a ogni rilascio** |
| nomi delle sostanze | «Sciàuru grigio», «Acqua ferma», «Zàgara nera», «Sette scirocchi», «Velo di tufo», «Luna storta» |
| morte del personaggio | non c'è: uno schermo nero dice che cosa sarebbe stato |
| chi gioca e il crimine | nessuno può vendere niente, nemmeno per perderci |
| Modrinth e CurseForge | scrivere alla moderazione tocca al proprietario |
| sedi e orari dei servizi | veri, dalla pagina dell'ASP di Trapani, con il giorno del controllo; **da ricontrollare a ogni rilascio**. Nessun telefono delle sedi |

## Dove guardare nel codice

| cosa | classi |
|---|---|
| livelli e permessi | `Livello`, `Regole`, `Modulo`, `client/SceltaLivello` |
| catalogo | `Catalogo`, `ombre/modulo/catalogo.json` |
| come si sta | `Stato`, `Effetto`, `Ombre` |
| la serata | `Serata` (regole), `Compagnia`, `PaginaSerata` |
| il giorno dopo | `Conti`, `Domani`, `Richiami`, `Mastro`, `Pensieri`, `Casa`, `PaginaCasa` |
| il malore, la mattina dopo | `Allarme`, `Malore`, `PaginaMalore`, `sanita/Malori` |
| la linea | `Linea`, `Centralino`, `PaginaLinea` |
| i numeri veri | `Elenco`, `ombre/servizi.json` |
| Bruma, le casse | `Fiuto`, `Casse` (regole), `Cinofili`, `CaneUnitaEntity`, `Banchina`, `Controlli`, `PaginaControlli` |
| la lettera, il colloquio | `Procedimento` (regole), `Prefettura`, `Percorsi` |
| alla guida | `client/Mani`, `vehicles/Guida.mano`, `vehicles/Autoscuola.SOSPESA` |
| l'inchiesta | `Traffico` |
| il servizio | `Programma` (regole), `Percorsi`, `PaginaPercorso`, `sanita/Serd`, `world/gen/monument/ServizioDipendenze` |
| le sedie in cerchio | `Gruppo` (regole), `Cerchio`; chi c'è passato: `Cammino` |
| Casa Maestrale | `Comunita` (regole), `Maestrale`, `PaginaMaestrale`, `world/gen/monument/CasaMaestrale` |
| lavorare di nuovo | `Borsa` (regole), `Reinserimento`, `core/TerraRitrovata.quota` |
| chi sta accanto | `Vicino` (regole), `Familiari` |
| l'amico | `Amico` (regole), `Storia`, `PaginaAmico` |
| chi gira, e quando | `Prevenzione` (calendario), `ombre/prevenzione.json` |
| il camper, la ruota, il sabato di giugno | `Ruota` (regole), `Camper`, `MezzoFermoEntity`, `PaginaPrevenzione`, `tools/mezzi_furgoni.py` |
| la scuola, la campagna | `TreNo` (regole), `Laboratorio`, `Campagna` |
| Passo Accanto | `Uscita` (regole), `Passo`, `PaginaStrada`, `sanita/Custodi.accompagna`, `sanita/Malori.perStrada` |
| la poltrona | `Colloqui` (regole), `TurnoServizio`, `sanita/Mestiere`, `sanita/Carriere.Altrove` |
| il corso | `Corso` (regole), `SeraCorso`, `sanita/Malori.sa` |
| la città | `Parola`, `Dicerie`, `Confidenze`, `Perdita`, `Silenzio`, `Notizie`, `Merce`, `Ponte`, `Ragazzo`, `Ragazzi`, `PaginaCitta` |
| il telefono | `Sguardo` (regole), `Tempo`, `PaginaTempo`, `client/Contatore` |
| i venti euro | `Fortuna` (regole), `Venti`, `PaginaFortuna` |
| quello che si trova | `Ritrovati`, `Tasca`, `tools/gen_ombre.py` |
| l'app | `Aiuto`, `PaginaAiuto`; quello che si tiene di ognuno: `Taccuino` |
| lo schermo | `client/Velo`, `client/Cinema`, `Ripresa`, `Riprese`, `ombre/modulo/riprese.json` |

Anteprime: `VeloTest` scrive i rettangoli, `python -X utf8 tools/preview_velo.py out.png calma strada.png` li stende su una strada.
