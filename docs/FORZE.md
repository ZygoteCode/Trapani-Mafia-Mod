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
| `vehicles` | i mezzi da guidare |
| `range` | il poligono |
| `militaryFlights` | gli aerei nel cielo |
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
- **Dietro ogni cancello lo stesso piazzale inventato** (`gen/monument/ZonaMilitare`): corpo di guardia, sbarra, piazza con l'asta, palazzina a due piani (atrio, aula, ufficio, camerate, stanza di chi comanda), rimessa, mensa, palestra, percorso ginnico. Un test lo confronta blocco per blocco fra le quattro zone. Il resto è prato con qualche pino.
- Recinto (`BarrierKind.RECINTO`): muretto, rete, un pilastrino ogni quattro blocchi, un cartello ogni ventidue, sul lato di chi passa. Le stazioni di Carabinieri, Polizia e Finanza e i lidi segnati come militari sulla mappa restano com'erano.

## Il cancello e la sentinella [FA-5]
- La sentinella (`Ingresso`) sta davanti alla garitta mentre un giocatore è vicino: uno di chi presta servizio lì, a turno, quattro ore ciascuno; mai chi comanda. Non mostra nessun equipaggiamento.
- A sei blocchi avvisa, a tre lo ripete. Chi si trova dentro senza motivo viene avvisato e dopo cinque secondi riaccompagnato fuori, accanto al cancello o oltre il tratto di recinto più vicino. Nessuno lo tocca.
- La terza volta in un giorno il capoposto avvisa i Carabinieri: «ingresso in una zona militare», gravità 1.
- Chi passa in volo non entra. In creativa e da spettatore si passa.
- Alla sentinella si può chiedere che posto è, quando si entra, a che ora sale la bandiera.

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

## La bandiera [FA-3]
`Orario.bandiera` e `Drappo`: sale alle 8 nei giorni feriali e alle 9 nei festivi, scende al tramonto del mese. Mezzo minuto per salire. Il vento del giorno la muove: penzola con la calma, si tende con il maestrale. Non c'è un blocco che la porta: la disegna il client dall'orologio.
