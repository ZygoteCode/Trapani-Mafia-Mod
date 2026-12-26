# Forze armate, servizio militare e servizio civile (fase 28)

Codice in `src/features/forze` (package `it.trapanimafia.forze`), l'ultima delle parti: può usare tutte le altre, nessuna usa lei. Studio: [studi/FORZE_ARMATE_SERVIZIO.md](studi/FORZE_ARMATE_SERVIZIO.md). **Niente di quello che è scritto qui è stato ancora visto nel gioco**: è provato con i test e guardato nelle anteprime.

## Regole che valgono ovunque
- I reparti veri hanno il loro nome vero, le persone sono tutte inventate. Uniformi, mezzi, bandiere e targhe sono disegni nostri: niente stemmi, sigle, modelli o costruttori.
- Di un luogo militare vero si usa **solo il contorno** che OpenStreetMap mostra a tutti. Che cosa c'è dentro la mappa lo sa in parte, il gioco no: lo toglie quando legge i dati (vedi sotto).
- Nessuna guerra, nessun nemico, nessuno contro cui sparare. Chi porta una divisa nel gioco lavora, studia, aiuta, torna a casa.
- Accanto al bando dei volontari c'è sempre quello del servizio civile: è informazione, non pubblicità.
- Le ore di caserma, le paghe, i turni e le graduatorie sono ipotesi di gioco (`verificato: false`).
- `ContenutiTest` ferma i nomi di mezzi e armi veri e i dettagli tecnici in tutti i testi di questa parte.

## Interruttori [FA-1]
Sezione `forces` di `config/trapani-mafia.json`, uno per sistema:

| Chiave | Che cosa spegne |
|---|---|
| `zones` | la sentinella che parla e accompagna fuori (recinti e cartelli restano) |
| `soundsFromOutside` | squilli di tromba e rumori sentiti dalla strada |
| `ceremonies` | cerimonie, ricorrenze, fanfara |
| `career` | la carriera volontaria del giocatore |
| `civilService` | il servizio civile |
| `emergencies` | gli aiuti in caso di allagamenti, incendi, ritrovamenti |
| `vehicles` | i mezzi da guidare, la colonna, l'esercitazione «Ventomuto» |
| `range` | il poligono, il tiro dal cingolato, la stazione di inseguimento |
| `militaryFlights` | gli aerei nel cielo, i due corsi e il simulatore |
| `schoolMode` | spegne in un colpo mezzi, poligono e voli; anche `gameplay.schoolMode` lo fa |

Tutto è acceso all'inizio. Mezzi e poligono servono comunque solo a chi è in servizio. Gli amministratori: `/trapani forze` dice che cosa è acceso, `/trapani forze <sistema|scuola> <true|false>` cambia e scrive il file.

## Le zone militari [FA-2]
`city/zone_militari.json` e `ZoneMilitari` (nella parte `world`, perché serve al generatore). Otto zone:

| Zona | Contorno | Che cosa si vede |
|---|---|---|
| Caserma Luigi Giannettino, Trapani | OSM, con il suo nome | recinto, cancello, piazzale |
| zona sulla via Libica, Trapani | OSM, senza nome | recinto, cancello, piazzale |
| lato militare di Birgi | OSM, senza nome | recinto, cancello, piazzale |
| altura sopra Marsala | OSM, due contorni; il nome della mappa non si mostra | recinto, cancello, piazzale |
| Marina Militare nel porto, ex idroscalo dello Stagnone, due a Pantelleria | OSM | solo il recinto con i cartelli |

- **Quello che la mappa ha dentro non si costruisce.** Quando `CityDataIO` legge una mappa, `ZoneMilitari.adatta` toglie edifici, viali, piazzali, alberi e luoghi che cadono nei contorni: 338 edifici in tutto, 191 solo a Birgi. I viali che entrano vengono tagliati al recinto. Gli edifici tengono il loro numero (i mondi salvati li contano) ma non coprono più terreno e non hanno porta.
- **Il cancello è nostro**: vicino a una strada pubblica, sul piano, ad almeno quaranta blocchi da ogni punto in cui un viale vero attraversa il contorno (`ZoneMilitariTest.theGatesAreNotTheRealOnes`).
- **Dietro ogni cancello lo stesso piazzale inventato** (`gen/monument/ZonaMilitare`): corpo di guardia, sbarra, piazza con l'asta, palazzina a due piani (atrio, aula, ufficio, camerate, stanza di chi comanda), rimessa, mensa, palestra, percorso ginnico. Un test lo confronta blocco per blocco fra le quattro zone. Il resto è prato con qualche pino. Dentro, i muri hanno la fascia lavabile verde di tutti gli uffici dello Stato, le piastrelle nei bagni e dietro la cucina, i neon sotto il soffitto.
- Recinto (`BarrierKind.RECINTO`): muretto, rete, un pilastrino ogni quattro blocchi, un cartello ogni ventidue, sul lato di chi passa. Le stazioni di Carabinieri, Polizia e Finanza e i lidi segnati come militari sulla mappa restano com'erano.

## Il cancello e la sentinella [FA-5]
- La sentinella (`Ingresso`) sta davanti alla garitta mentre un giocatore è vicino: uno di chi presta servizio lì, a turno, quattro ore ciascuno; mai chi comanda. Non mostra nessun equipaggiamento.
- A sei blocchi avvisa, a tre lo ripete. Chi si trova dentro senza motivo viene avvisato e dopo cinque secondi riaccompagnato fuori, accanto al cancello o oltre il tratto di recinto più vicino. Nessuno lo tocca.
- La terza volta in un giorno il capoposto avvisa i Carabinieri: «ingresso in una zona militare», gravità 1.
- Chi passa in volo non entra. In creativa e da spettatore si passa.
- Alla sentinella si può chiedere che posto è, quando si entra, a che ora sale la bandiera.
- L'anta (`Cancelli`) di giorno sta raccolta lungo il muro; di notte chiude la corsia, un quarto d'ora dopo l'ultimo rientro della libera uscita (il sabato dopo mezzanotte), e si riapre alle sei. Accanto alla garitta resta un passo per chi va a piedi.

## Chi presta servizio [FA-6]
Quaranta persone circa del censimento (`Ruoli.militari`), poco più di un adulto su cento: una trentina alla Giannettino, undici a Birgi. Sono vicini di casa con una famiglia; il più anziano comanda. Il mestiere `MILITARE` non è una forza di polizia: non ferma, non multa, non interviene. Uniformi in due toni o azzurre per chi sta a Birgi, i propri vestiti la sera. Anche i mondi salvati prima li ricevono.

### La giornata in caserma (`Posti`, `InCaserma`)
Nei giorni feriali ognuno ha il suo posto, sempre lo stesso alla stessa ora: schierati alle otto davanti alla bandiera, poi al lavoro (lezione, officina, ufficio, palestra, percorso, passo sul piazzale), il caffè alle dieci, due turni a tavola, l'adunata alle due, a casa verso le quattro e mezza. `CasermaTest` controlla ogni posto ogni quattro minuti: nessuno dentro un tavolo, nessuno seduto dove non c'è una sedia, mai due nello stesso punto. Chi comanda è nell'ufficio al primo piano. Al deposito sulla via Libica lavorano cinque della Giannettino; sull'altura di Marsala vicini del posto.

### Chi vive intorno [FA-7, FA-8]
- Trentotto battute in siciliano, italiano e inglese (`dialogue/caserma_*.json`): i vicini, chi ha il bar, chi presta servizio, chi comanda. **Il siciliano è da far rivedere a un parlante.**
- `Indotto`: i bar e i panifici entro duecento blocchi aprono alle sei nei giorni feriali; se il negozio è del giocatore gli incassi crescono (18% bar e panifici, 8% trattorie, 22% le trattorie la domenica). La domenica la trattoria più vicina ha fuori la lavagna del menù a prezzo fisso.
- Tra chi cerca casa in affitto adesso ci sono anche i militari fuori sede.

### La libera uscita [FA-9]
Dalle 18:30 alle 23, a mezzanotte il sabato: da sei a quattordici giovani, metà se piove, a gruppi di tre, ogni sera altri. Il corso, qualcosa da mangiare, il lungomare. Vestiti come tutti.

## Quello che si sente dalla strada [FA-3, FA-4]
- **Cinque squilli** (sveglia 6:30, alzabandiera 8, adunata 14, ammainabandiera al tramonto, silenzio 22:30; nei festivi solo bandiera e silenzio). Sono motivi nostri sulle note che una tromba naturale ha: **non sono quelli veri**.
- **I rumori** (`Rumori`): passi in cadenza, un motore pesante che parte, un fischietto, ferro sul cemento, la fanfara che prova due mattine la settimana. Al massimo uno ogni sei secondi, quasi niente la domenica, niente di notte.
- Si sente fino a 120 blocchi dal recinto; il maestrale porta il suono da una parte e lo toglie dall'altra.
- Tutto è sintetizzato da `tools/gen_suoni.py`.

## Le ricorrenze [FA-10]
`data/trapani_mafia/forze/ricorrenze.json` e `Ricorrenze`: sette voci, ognuna con il giorno del ciclo, la data vera, che cosa si fa, la fonte e `verificato`. Vanno nell'agenda del telefono, nella Gazzetta del mattino e nelle chiacchiere.

| Voce | Giorno del ciclo | Data vera | Che cosa si fa |
|---|---|---|---|
| Aeronautica Militare | 5 | 28 marzo (da verificare) | una riga in agenda |
| Esercito | 10 | 4 maggio | una riga in agenda |
| Festa della Repubblica | 13, domenica | 2 giugno | cerimonia in piazza dalle 10 |
| Marina Militare | 13 | 10 giugno | una riga in agenda |
| Bersaglieri | 13, sera | 18 giugno | la fanfara dalle 19 |
| Unità nazionale e Forze armate | 24, giovedì | 4 novembre | cerimonia dalle 10, piazzale aperto 9–17 |

Il 28 marzo cadrebbe il giorno della Memoria: è spostato al giorno dopo, perché quel giorno non si mette altro. **Non abbiamo trovato il programma vero delle cerimonie di Trapani**: orari e ordine sono del gioco (una cronaca del 2018 conferma piazza Vittorio Veneto, il monumento, l'alzabandiera, la corona, la banda dei bersaglieri).

## Le due cerimonie in piazza [FA-11, FA-12]
`Cerimonia` (pura: chi sta dove, che cosa fa, a ogni ora) e `InPiazza` (le persone e le cose vere). Piazza Vittorio Veneto, davanti al monumento che c'è già.

- **4 novembre**: 9:24 si radunano, 10:00 la bandiera, 10:12 due bersaglieri portano la corona ai piedi del monumento, 10:30 una tromba e il silenzio, 10:57 poche parole della prefetta e di una bambina, 11:12 i fiori, 11:30 tutti a casa. Cinquantuno persone: picchetto, banda, due classi con le maestre, autorità, il Circolo dei Congedati, chi passa, due vigili. **Nessuna ricompensa**: chi resta fermo legge una riga, e basta. La corona e i fiori restano altri due giorni; con un mazzo di fiori in mano se ne può aggiungere uno.
- **2 giugno**: la bandiera, sei diciottenni che leggono sei articoli della Costituzione (testo ufficiale dal sito del Governo), sei persone ringraziate (`Onorificenze`: una per motivo, mai le stesse in cinque anni). Settimo nome: chi gioca, se ha fatto qualcosa per gli altri (vigile volontario, tre turni in ambulanza, cinque aiuti a un'associazione); una volta per ciascuna cosa. Una stretta di mano e una cartolina, tre punti di reputazione. Sul tavolo le copie dei principi fondamentali, un libro da leggere.
- Durante la cerimonia a chi partecipa si possono chiedere solo due cose, senza battute. Se il sindaco di Trapani è un giocatore, il posto accanto alla prefetta resta libero per lui.
- Le strade intorno sono chiuse al traffico (`Closures.passing` ora tiene insieme più cose che passano: processioni, cerimonie, fanfara).
- `RicorrenzeForzeTest` controlla ogni centesimo d'ora che nessuno stia in un albero, nel monumento, nella corona o in un altro.

## La fanfara [FA-13]
`Fanfara` (pura) e `FanfaraInCorsa`. Dodici persone in quattro file: sette trombe, tre tromboni, due flicorni bassi, **nessun tamburo**, perché chi corre suona solo ottoni. Passo di 8 km/h, 180 al minuto. Dalle 19: suonano fermi davanti a Palazzo Senatorio, corrono fino alla Cattedrale, suonano ancora, ripartono, alle 22 sono finite le note. Il giocatore può andare loro dietro a piedi.
- Le posizioni vengono dall'orologio, come per le processioni. `Schiera` è l'entità che porta persone in piedi, tutte allo stesso passo: di corsa, in marcia o ferme. Servirà anche alle reclute.
- **I tre brani sono nostri** (`fanfara_corsa`, `fanfara_piazza`, `fanfara_saluto`): la marcia vera non c'è, e nemmeno le somiglia di proposito.

## Il piazzale aperto [FA-14]
`CasermeAperte`: il 4 novembre dalle 9 alle 17 si entra nel piazzale della Giannettino e da nessun'altra parte. Banco con i due bandi della stessa grandezza, mostra di fotografie inventate, tavolo del **Circolo dei Congedati «La Branda»** (nome inventato, controllato sul web) con un caffè a testa, due brande per imparare a fare il «cubo» in quattro mosse. Cinquantadue visitatori nella giornata, al massimo una quindicina insieme, un terzo bambini. Alle 16:42 si avvisa che si chiude. I mezzi fermi arriveranno con quelli da guidare.

## La carriera di chi gioca [FA-18…FA-22, FA-24, FA-26]
`Ferma` (pura: le regole, da `forze/carriera.json`), `Ferme` (messaggi, permessi, chi dà gli ordini), `Lavoro` e `ProvaCorsa` (che cosa si fa), `Quesiti`, `PaginaConcorsi`, `Distintivi`. **Tutte le cifre sono del gioco** (`verificato: false`): dal bando vero vengono solo le tre finestre dell'anno e la proporzione dei posti.

| Passo | Che cosa succede |
|---|---|
| Domanda | nell'app **Concorsi**, giorni 22–23, 0–1, 13–14 del ciclo; con una condanna non si può |
| Prove | corsa di 443 metri sul lungomare Dante Alighieri (con le proprie gambe), dieci piegamenti (ci si accovaccia quando il segno è nel verde), tre domande di chi comanda; ognuna vale 10. La visita medica è una riga |
| Graduatoria | due giorni dopo, alle 10: trenta nomi inventati, sette od otto posti; chi resta fuori riprova dopo una settimana |
| Corso | cinque giornate, tre cose ciascuna; finite quelle si è liberi. Tre assenze e si torna a casa |
| Giuramento | il primo giorno feriale dopo, alle 11 |
| Servizio | due turni al giorno, da 53 € in su; chi si segna per il giorno dopo guadagna un punto, ma deve esserci |

- **I compiti del corso**: il cubo, la lezione (Costituzione, chiamare aiuto, carta e bussola, allerte, ordini che non si eseguono), la lettera a casa, la ginnastica, le foglie da togliere, stare fermi mentre sale la bandiera, un giro del piazzale nel posto vuoto di una squadra, il percorso a tempo.
- **I turni**: accoglienza al cancello (la lista e chi si ha davanti), pulizia, controllo di un mezzo rientrato (quattro disegni da guardare), conta delle coperte, cinque pentole di pasta.
- **I gradi**: dieci, da soldato a colonnello, con i punti; cinque chiedono un esame. I nomi sono quelli che tutti conoscono, **i distintivi sono disegni nostri**.
- **La disciplina** (`Disciplina`): un richiamo a voce, uno scritto con un turno non pagato, il fine settimana a pulire il piazzale. Nessun carcere. I reati restano una faccenda della città.
- **Licenze**: due giorni l'anno. **Trasferimento**: fra Giannettino, via Libica, Birgi e l'altura sopra Marsala; il piazzale è lo stesso, quindi si fanno le stesse cose.
- **La madre** di chi gioca (quella della famiglia scelta all'inizio) scrive: se sei sicuro, il sabato, per una promozione. Se le hai scritto, risponde a quello che hai scritto.
- La sentinella fa passare chi ha una prova, un corso o un turno in quella sede, e nessun altro.

### Il giuramento [FA-15]
`Giuramento`: tre file da cinque con un posto vuoto in prima fila, che è di chi gioca; venti sedie per le famiglie; chi comanda al leggio. La formula è quella dell'articolo 2 della legge 382 del 1978. Poi il grido, gli applausi, la fanfara, la madre e il padre. Una cartolina. Finché dura, chi lavora all'aperto in caserma fa posto.

### Chi viene trasferito [FA-24]
`Trasferimenti`: circa tre militari su cento l'anno, mai chi ha moglie, marito o figli in città, mai un parente di chi gioca. Partono come tutti: scatoloni, furgone, saluti.

## Partenze e ritorni [FA-25]
`Partenze`: il giorno 19 (un sabato) dalle 7:36 un pullman accanto alla caserma, sette militari, quattordici familiari (quelli veri, se ne hanno), quattro della banda, un bambino con il cartello. Alle 8:57 il pullman gira l'angolo. Il giorno 26 alle 17:30 tornano; i bar vicini offrono il caffè. Nel frattempo nel piazzale non ci sono. **Non si dice mai dove vanno né perché**, e non c'è nient'altro da vedere.

## Il servizio civile [FA-27, FA-28, FA-29]
`Enti` (gli otto banchi e il bando, da `forze/servizio_civile.json`), `Operatore` (pura: il percorso), `Civili` (il server), `PaginaCivile`, `Incarico`, `Fuori` (che cosa si fa per strada), `QuesitiCivili`. **Dal bando 2026** vengono età 18–28, venticinque ore, 519,47 €, una chiamata in primavera con una settimana di proroga; il resto è del gioco (`verificato: false`). Una settimana di gioco vale tre mesi: un progetto dura tre o quattro settimane, e ogni settimana porta un assegno.

| Quando | Che cosa |
|---|---|
| giorni 2–6, prorogato all'8 | domanda, per un progetto solo |
| 10–12 | colloquio al banco con chi guida il progetto; chi non viene resta fuori |
| 14, ore 10 | graduatoria: più domande che posti, nomi inventati |
| 15 | si comincia: tessera e felpa |
| 22 | comincia chi subentra a chi ha rinunciato (da nessuno a due per progetto) |

- **I banchi**: Sportello Facile (Municipio), Passo Lento (piazza Ventuno Aprile), Il Segnalibro Perso (Fardelliana), Sentieri Puliti (Tramontana), Cose Ritrovate (piazza Lucatelli), Terzo Banco (piazza Martiri d'Ungheria), La Terza Cassetta (piazza Caruso), Pala e Caffè (il piazzale dei volontari). Nomi e luoghi inventati. Aperti dal lunedì al sabato, 8:30–18:30.
- **I dodici incarichi**: un turno vale cinque ore, due al giorno al massimo. Con 20 ore l'assegno è intero, sotto è in proporzione; due settimane senza venire e si resta fuori.
- **Le quattro lezioni** (Costituzione, diritti e doveri, allerte, progetto): una al giorno, passa chi risponde a tre su quattro. Dalla seconda settimana l'assegno aspetta chi non le ha finite.
- **I compiti**: la risposta giusta è quella che **non** dà la soluzione. **Le scadenze**: «entro» e «preferibilmente entro» non sono la stessa cosa.
- **Chi serve**: sedici giovani veri del censimento, due per banco, gli stessi per tutto l'anno; nella conversazione hanno il titolo di «operatore volontario».

## I volontari di protezione civile [FA-30, FA-31, NC3-234]
`Volontariato` (pura, da `forze/protezione_civile.json`), `ProtezioneCivile` (server), `CampoMobile` (il campo), `PaginaVolontari`.

- **Dodici associazioni inventate**, quattro nel capoluogo, che condividono il piazzale di «Pala e Caffè». Tre corsi (radio, pompa, tenda), poi la giacca. Mai denaro, solo la benzina: 5 €.
- **Il turno del giorno**: con l'acqua nelle strade si va lì; nei giorni 12–18 la vigilanza con il pick-up su tre punti panoramici di OpenStreetMap (serve la patente); altrimenti il magazzino.
- **L'esercitazione** (giorno 10, fine maggio): prato di Valderice, dalle 9 alle 17:30. Cinque stazioni, un attestato.
- **Il campo di Calatafimi-Segesta**: giorni 15–18 per le colonne mobili di altre regioni (nel 2026 è successo davvero, 18 luglio – 23 agosto), e il giorno di un'allerta rossa per la pioggia più quello dopo. Chiunque può dare una mano.
- **Il campo**: sei tende in cui si entra, alcune con le brandine, cucina, tavoli, bagni, torri faro, gazebo, pannello, bandiera, cinque mezzi. Ogni cosa cerca da sola il terreno piano entro tre passi.

## Quando la città ha bisogno [FA-32…FA-36]

### Le ronde serali [FA-32]
`StradeSicure`, luoghi e giorni in `forze/strade_sicure.json` (`verificato: false`; dalle notizie vengono solo i quattro comuni e il fatto che si copre anche la sera). Dalle 17:30 alle 2 un agente cammina su e giù per una via e due militari lo seguono. **Se manca l'agente non esce nessuno.** Quando incontrano qualcuno c'è una scenetta di tre battute: una foto, un'indicazione, un documento, chi non capisce perché proprio lui. Chiede e decide sempre chi è di polizia. A loro si può domandare la strada; le segnalazioni le prende l'agente. Chi è ricercato non li vede arrivare: per lui c'è già la pattuglia della fase 6.

### Sotto la pioggia [FA-33]
`Pioggia`. Le strade allagate sono quelle della fase 16 (`Allagamenti`). Con un'allerta arancione o rossa: camion telonato accostato all'asciutto, quattro militari che si passano i sacchi, un'idrovora con un volontario. Si può entrare nella catena o dare una mano alla pompa. Con la rossa, a Trapani suona la sirena. Quando l'acqua va via restano cinque mucchi di fango per strada fino alle 14 del giorno dopo: al quarto spalato arriva un caffè.

**Il 5 novembre** (giorno 24, dalle 17): un lumino accanto a tre porte in ogni via bassa della città. Il 5 novembre 1976 l'acqua portò via delle persone; le fonti non concordano sul numero e il gioco non lo dice. Gli anziani, se glielo si chiede, raccontano di chi aprì la porta. Nessun premio, nessuna scena.

### La domenica del residuato [FA-35]
`Residuato` (pura) e `Sgombero` (server), da `forze/residuato.json`. Una domenica ogni ottanta giorni, mai festiva.

| Quando | Che cosa |
|---|---|
| giovedì, ore 17 | SMS del Comune, agenda, Gazzetta |
| dalle 7:24 | si esce di casa, una famiglia per volta |
| 8:30 | sirena, transenne a ogni strada, autobus e auto che girano intorno |
| 14:18 | un colpo, lontano |
| 15 | si torna a casa |

- **Chi abita entro trecento metri** (da 117 a 189 persone nei quattro cantieri) aspetta davanti a tre chiese lì vicino: dieci sedie, un tavolo con acqua e caffè, due volontari. Chi gioca può portare l'acqua a cinque di loro: vale un turno.
- **Chi gioca ed è dentro** viene avvisato; dopo venticinque secondi qualcuno lo accompagna alla transenna più vicina.
- **Che cosa sia, chi se ne occupi e come** il gioco non lo dice e non lo mostra. I cantieri sono piazzali qualunque.

### L'elicottero di Birgi [FA-34]
`Fuochi.militare`: quando il fuoco è un fronte del grande incendio dell'anno, o ha già bruciato molto, un po' dopo gli altri due, e solo con la luce, arriva dalla parte della base un terzo velivolo, grigioverde con la fascia gialla e la benna. La livrea è nostra.

### Le prove nelle scuole [FA-36]
Ci sono dalla fase 26 (`ProvaScuola`). Adesso dietro il cartello stanno due volontari in giallo, e chi aiuta una classe a uscire fa un turno di volontariato.

## Il cielo [FA-37, FA-38]

### I jet di Birgi
`VoliMilitari` (pura, da `forze/cielo.json`) riempie `Voli.militari`: da lì in poi li disegna `AereiRenderer`, come gli aerei di linea. **Il velivolo non esiste**: ala a freccia, coda a V, due posti, niente sotto le ali. Quello di prima somigliava troppo a uno vero ed è stato rifatto.

- Due uscite di due jet nei giorni feriali, una per finestra (9–12:30 e 14:30–17:30); un giorno su cinque restano in hangar. Sei nei giorni 1 e 2, quelli dell'esercitazione: nelle notizie del 2025 e del 2026 è a febbraio, due settimane, reparti italiani.
- **Silenzio** il sabato, la domenica, nelle feste e nei giorni 4, 21, 23, 24 e 25.
- In casa, quando passano entro sei chilometri, tremano i vetri (`Vetri`). A chi abita entro cinque chilometri e mezzo dalla base si può chiedere come si vive lì sotto.
- **Su un server** decide il server: `Interruttori` manda a chi entra quali sistemi sono accesi, perché aerei e navi li disegna lo schermo.

### La giornata dell'aria
`Acrobazia` (pura: dove sta ciascuno dei sette in ogni istante), `GiornataAria` (la città), `Pattuglia` (lo schermo). Ogni quattro anni, giorno 18, alle 15; lungomare chiuso dalle 14 alle 19:12.

| Figura | Che cosa fanno |
|---|---|
| Arrivo | in sette, a freccia |
| Rombo | un giro completo senza perdere il posto |
| Ventaglio | in cinque dal mare, poi ognuno sale per conto suo |
| Incrocio | due solisti, uno da una parte e uno dall'altra |
| Cuore | in due; un terzo lo attraversa |
| Spirale | uno dritto e due che gli girano intorno |
| Fontana | su tutti insieme, giù ognuno dalla sua parte |
| Saluto | in fila, muovendo le ali |

Mai a meno di 190 blocchi dal parapetto, mai a meno di 7 l'uno dall'altro (lo controlla `CieloTest`). Il fumo non sono particelle: si ridisegna da dove sono passati negli ultimi 24 secondi. Dal tavolo si prendono tre **aeroplanini di carta** (`Aeroplanino`): planano, il vento del giorno li porta, non fanno male a nessuno, si raccolgono.

## Il mare [FA-39, FA-40]

### La nave «Zefira»
Nave idrografica inventata, 54 metri: disegna il fondo del mare. Nessuna nave vera ha questo nome, e a bordo non c'è niente che spara. `NaveInPorto` (pura) dice quando c'è: giorni 8, 18 e 22, mai con una nave da crociera né con il maestrale; se il posto è occupato aspetta fino a due giorni.

- **La maglia** (`tools/mezzi_marina.py`) ha le stanze dentro: sala carte con la carta del fondale e gli scandagli, quadrato, cucina, plancia con timone e consolle. Finché è ormeggiata non dondola: ci cammina la gente.
- **Quello che è duro** (`Bordo`) sono blocchi invisibili `ponte_nave`, con la nuova proprietà `forma` (intero, scalino, soffitto sottile, ringhiera). La pianta la scrive lo stesso script della maglia (`forze/zefira.json`). `MareTest` ci cammina sopra: dalla banchina si arriva a ogni marinaio senza saltare, e da nessuna parte si cade in acqua.
- **Le visite** (`VisitaNave`): 9:30–12:30 e 15–19. Fuori orario la passerella è chiusa e chi è a bordo viene accompagnato a terra. Undici in coda, sette in giro, otto dell'equipaggio.
- **Il giro**: barcarizzo, poppa, cucina (un caffè), sala carte (due letture dello scandaglio), campana (un rintocco), plancia (due luoghi da cercare con la bussola). Alla fine il nastro con il nome della nave.

### La Guardia Costiera
`GuardiaCostiera` (pura: dov'è ogni cosa dipende da quando è cominciata e da quando qualcuno ha chiamato), `InMare` (server), `Costa` (schermo), `PaginaMare` (app «Mare»).

| Chi | Quando |
|---|---|
| gommone con il motore fermo, windsurf stanco | solo nella stagione dei bagni |
| tartaruga in una rete, boa alla deriva | tutto l'anno |
| controllo del pescato | la mattina, accanto a chi è di guardia |

- Un giorno su tre d'estate, uno su nove nel resto dell'anno, dalle 8:36 alle 13:24, in quattro zone. Si vedono da riva; dopo poco più di un'ora, se non chiama chi gioca, chiama qualcun altro.
- **1530** dall'app: si dice che cosa si vede. Se è sbagliato partono lo stesso; se non c'è niente ringraziano. Tre segnalazioni buone e il 2 giugno la città dice grazie.
- La motovedetta esce dal molo della Capitaneria, gira al largo dei pontili (rotte controllate in `MareTest` contro terra e moli), lavora, rientra con chi ha trovato.
- **Le misure** dei pesci sono quelle dell'allegato IX del regolamento (UE) 2019/1241 nel testo del 2019: le modifiche successive non sono state controllate.

## I mezzi [FA-41, FA-42, FA-43, FA-44, FA-50]
Tutti disegni nostri: nessuna marca, nessun modello, nessuna prestazione vera. Il blindato ha il muso di un vecchio camion e tre assi alla stessa distanza; il cingolato è una scodella rovesciata su due cingoli, con gli specchietti. Dati in `forze/mezzi.json` (`verificato: false`).

### Terrequiete
Area addestrativa inventata (`zone_militari.json`, tipo `addestramento`): non esiste, nessun luogo vero ha questo nome, ed è lontana da case, riserve e luoghi della memoria. `CampoManovra` la costruisce in piano, con il bordo che torna poco a poco al terreno vero.

| Che cosa | Dove (destra del cancello, dentro) |
|---|---|
| rimessa, sei baie | da −60 a −18, file 7–18 |
| officina con la fossa | da −80 a −63, file 7–25 |
| corpo di guardia, aula, consegna, infermeria | da 8 a 34, file 7–17 |
| anello d'asfalto, 300 blocchi | intorno a (−52, 93) |
| sterrato: sei dossi, un avvallamento, un gradone | dentro l'anello |
| linea di tiro e terrapieno | da 11 a 41, file 57–129 |
| tre piazzole e terrapieno lungo | file 137–220 |
| ulivi della cooperativa, terrazza di chi guarda | in fondo a destra |

Ci si arriva dal foglio degli ordini in cortile («Sali sul camion per Terrequiete», giorni feriali 7:24–15:30), e si torna allo stesso modo. `Terrequiete` (pura) traduce fra pianta e mondo; `InCampo` mette le persone; il martedì e il giovedì mattina due mezzi girano da soli (`Giri`).

### Chi guida che cosa
`ParcoMezzi` (pura) decide per grado e patentino, `Rimessa` (server) tiene i mezzi nelle baie, li presta e li riprende: sei minuti di guida libera, cinque secondi di pazienza se escono dal recinto, niente resta nel salvataggio.

| Mezzo | Da che grado | Serve la prova |
|---|---|---|
| camion, fuoristrada | soldato | no |
| blindato | caporale | sì |
| cingolato | caporal maggiore | sì, dopo quella del blindato |

- **Le prove** (`ProvaGuida`): pista, slalom, linea d'arresto; dossi, avvallamento, giro completo da fermi, gradone. Al massimo un errore e poco più di un minuto e mezzo per il voto pieno. `MezziTest` le guida davvero, con la stessa fisica di chi gioca: 60 secondi e 39 secondi, zero errori.
- **Come rispondono** sta in `Guida` (pura): il blindato parte piano e curva largo; il cingolato gira anche da fermo, meno quando corre. La torretta (`Torretta`) segue lo sguardo di chi ci sta seduto, senza scatti.
- **Sullo schermo**: `Cingoli` mostra uno di quattro disegni del cingolo secondo quanta strada ha fatto da quel lato; `Assetto` sente il terreno sotto i quattro angoli e inclina il mezzo. Per il gioco resta una scatola, e il terreno non cambia mai.

### La colonna
`Colonna` (pura): una volta a settimana, di martedì o il primo giorno buono dopo, tre mezzi dalla caserma al deposito. La strada è scritta punto per punto e passa solo dove sulla mappa non c'è una casa in mezzo; `MezziTest` la percorre metro per metro. `InColonna` (server) li muove, li ferma per chi attraversa, tiene ferme le auto intorno (`Closures.passing`), mette sei vigili e una quarantina di persone sui marciapiedi. Chi serve e ha il patentino guida l'ultimo (fra 3 e 24 metri da quello davanti); chiunque può chiedere al vigile se serve una mano.

### L'officina
`Manutenzione`: quattro cose da guardare girando intorno al mezzo, con lo stesso foglio di prima; quello che non va si rimette a posto tenendo premuto il tasto per abbassarsi e lasciandolo quando il segno è nel verde. Vale come turno, in cortile e a Terrequiete.

## Il poligono [FA-23, FA-47]
Dentro Terrequiete, quindi inventato come il resto. In uso il martedì e il giovedì dalle 8:30 alle 12:30 (`Poligono`, pura), mai nei giorni di festa o di silenzio: bandiera rossa sull'asta (`Bandiera`, stesso drappo delle altre), cartello e transenne sulla strada, avviso nella pagina della viabilità (`Ordinanze.register`), una voce nell'agenda di chi serve. I colpi si sentono da vicino uno per uno, fra 120 e 600 blocchi come un'eco dalla parte giusta, più forti sottovento.

### I fogli di carta
- **Prima le regole**: tre domande sul tabellone, una volta sola (`Quesiti.Serie.REGOLE`).
- **L'attrezzo** (`FucileScuola`) è arancione, con il tappo blu, ed esiste solo durante il turno: fuori dalla linea non fa niente e sparisce dalle tasche.
- **Il tiro** (`Tiro`, pura): una retta dall'occhio al foglio, otto cerchi (da dieci a tre punti, uno sulla carta nuda), nessun dato vero. Cinque colpi al foglio vicino (25 blocchi), cinque a quello in fondo (50). `Mira.respiro` muove davvero la vista: largo appena si guarda, fermo dopo un secondo, di nuovo largo dopo cinque. Il server giudica con lo sguardo del momento in cui si lascia il tasto.
- **La sicurezza è una regola del gioco**: chi si gira oltre 32 gradi con l'attrezzo in mano viene richiamato, la seconda volta esce; se c'è qualcuno oltre la linea, persona o cane, «Cessate» vale per tutti (`LineaDiTiro.oltre`).
- **Il foglio** torna con i buchi disegnati; con 70 punti il turno vale il massimo.

### Il cingolato
Con il patentino dei cingoli, negli stessi orari: sei colpi di prova da una delle tre piazzole (`TiroMezzo`). Da fermo, chi guida sale in torretta: la vista si avvicina, un riquadro dice dove guarda la canna, quattro tacche dicono dove passa il colpo a 25, 40, 55 e 70 metri. La traiettoria è un arco lento (`Bersagli`, pura), fumo alla bocca e polvere dove cade. Quello che finirebbe di là dal terrapieno non parte: `PoligonoTest` prova ogni direzione della torretta. Le sagome cadute restano giù fino alla mattina dopo.

## La stazione di inseguimento [FA-46]
Un rimorchio inventato (`tools/mezzi_poligono.py`): due cannocchiali, un anello, un sedile che gira. Non lancia niente. Sta accanto alla terza piazzola e non sul mare, perché Terrequiete è nell'entroterra.

- **Quando**: il giovedì di poligono (`Ventomuto.cielo`), e la mattina grande dell'esercitazione.
- **L'aeromodello** (`Aeromodello`, pura): un giro chiuso di circa un minuto sopra il campo lungo, prima lento, poi un otto, poi veloce. L'orologio dice dov'è: nessuna entità, nessun pacchetto; `Modellino` lo disegna e lo fa sentire.
- **La mano** (`Inseguimento`, pura): i cannocchiali vanno dietro allo sguardo con un attimo di ritardo. Tenerlo nell'anello per il 55% del giro vale il massimo, il 25% vale la sufficienza. Vuota, la stazione segue l'aeromodello da sola.
- **Chi ci sale**: chi serve, da caporale, come turno; il giorno dell'esercitazione chiunque, chiedendo a chi tiene il radiocomando.

## «Ventomuto», l'esercitazione d'autunno [FA-48]
Nome, giorni, orari e cifre inventati (`forze/ventomuto.json`, `verificato: false`). `Ventomuto` è il calendario (pura), `Esercitazione` la fa succedere; dipende da `vehicles` e `zones`.

| Giorno dell'anno | Che cosa succede |
|---|---|
| 17 | l'annuncio sulla Gazzetta, in tv, sul telefono |
| 19, sabato | 14:00–15:30 via Salemi chiusa: arrivano i mezzi; tende verdi, cucina e gazebo sul prato, fino al 22 |
| 20, domenica | 9:00–12:00 la cooperativa «Vomere Storto» al cancello, tre trattori e uno striscione; 16:00–18:00 il tavolo davanti alla Prefettura |
| 22, martedì | 9:00–12:30 (o 9:00–11:00, se si è deciso così) strada chiusa; colonna, jet, nave in porto; la terrazza è aperta a tutti |
| 26 | i danni pagati: 1.800, 3.200 o 4.600 euro |

- **La conta** (`Conta`, `QuesitiCampi`): quattro coni nei campi, e a ogni cono chi è stato: i mezzi, gli animali o il tempo. Una conta onesta aiuta tutti e due al tavolo.
- **Il tavolo** (`Tavolo`, pura; `PaginaTavolo`): ore della strada, campi, soldi; si firma quando nessuno dei due resta sotto la tacca. Tre proposte, più di una soluzione buona, nessuna che dia tutto a uno.
- **Chi ha dato una mano** riceve il grazie della cooperativa e una latta d'olio; chi ha fatto firmare può essere chiamato in piazza il 2 giugno.
- Il conflitto è una faccenda di campi e di strade: nessuno viene insultato, nessuno viene mandato via.

## I due corsi [FA-45, FA-49]
Otto tappe ciascuno (`Corso`, pura), una al giorno, da rifare se va male; per chi è in servizio, da caporale in su, nei giorni feriali dalle 8 alle 17. Dipendono da `militaryFlights`. Il foglio è `PaginaCorso`; `Corsi` mette chi insegna, comincia le tappe e tiene il conto.

| | Volo (Terrequiete, accanto al simulatore) | Mare (banchina della Capitaneria, dal nostromo) |
|---|---|---|
| 1 | la domanda e un colloquio | la domanda e un colloquio |
| 2 | quattro domande di buon senso | la rosa dei venti |
| 3 | la sedia che gira | cinque boe a nuoto davanti alla spiaggetta |
| 4 | quota, bussola, orizzonte, serbatoio | tre nodi |
| 5 | il simulatore | la carta e lo scoglio |
| 6 | il primo volo, otto anelli | le luci di notte |
| 7 | navigazione, otto anelli lontani | la prima uscita, otto coppie di boe |
| 8 | seguire il bersaglio, poi sei anelli in discesa | fuori e ritorno, ventitré coppie |

- **Il jet** (`Pilotaggio`, pura; `CacciaEntity`): va dove si guarda, si inclina quando gira, avanti e indietro danno e tolgono motore su una scala di dieci. Resta fra 92 e 520 di altezza e dentro il suo pezzo di mare: al bordo torna indietro da solo. È un giocattolo: nessuna misura vera, niente da cui si possa imparare a volare. `VoloTest` lo guida per 240.000 passi a comandi impazziti: mai fuori, mai basso, mai sopra una casa.
- **Il volo comincia in aria**: della base si conosce solo il recinto, quindi decollo e atterraggio non si vedono. `Rientro` scrive sul giocatore da dove è partito: chi chiude il gioco in volo, al ritorno è a terra. Il tettuccio non si apre: chi si abbassa due volte rientra.
- **Le porte** (`Porte`, pura): anelli in cielo, coppie di boe in darsena, e il bersaglio radiocomandato. Si vedono solo sullo schermo di chi vola o naviga (`Anelli`); quella dopo è arancione. Il percorso delle boe è provato contro terra e pontili.
- **Il cruscotto** (`Cruscotto`): bussola, motore, quota, dove punta il muso, quanto manca. Lo stesso nel jet e nel simulatore.
- **Il simulatore** (`SimulatoreScreen`): schermo verde, mare a quadretti, stessa legge di volo del jet, stessi anelli del primo volo. Dopo averlo superato ci si può giocare quando si vuole.
- **Il battello grigio** (`BattelloEntity`, `InBarca`): ormeggiato nei giorni di lavoro; lo prende solo chi è di turno.
- **Alla fine**: un attestato, un posto fra i ringraziati del 2 giugno, e un turno al giorno in volo o alle boe.

## La naia [FA-16, FA-17]
`Leva`: hanno fatto la leva gli uomini nati prima del 1986 (settanta su cento; diciotto riformati, dodici obiettori se nati dal 1952). Le quote sono di gioco. Si può chiedere al bar, il giorno delle cerimonie, al tavolo del Circolo, e altrove a uno su cinque. Trentuno battute: chi vide la prima neve, chi cuciva bottoni, chi fece l'obiettore con gli anziani, chi aspettò tredici mesi; i giovani dicono che adesso è volontario. **Nessuna meccanica di leva**: è solo un ricordo. Due schede nell'app Storia, con le fonti: la leva sospesa dal 1° gennaio 2005 e il 4 novembre.

## La bandiera [FA-3]
`Orario.bandiera` e `Drappo`: sale alle 8 nei giorni feriali e alle 9 nei festivi, scende al tramonto del mese. Mezzo minuto per salire. Il vento del giorno la muove: penzola con la calma, si tende con il maestrale. Non c'è un blocco che la porta: la disegna il client dall'orologio. Nei due giorni di cerimonia ce n'è una anche in piazza Vittorio Veneto, su un'asta montata per l'occasione.
