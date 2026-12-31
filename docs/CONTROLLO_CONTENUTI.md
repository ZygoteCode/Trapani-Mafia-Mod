# Controllo dei contenuti prima del rilascio

Le cinque domande della sezione 5.7 dello studio [MAFIA_E_ANTIMAFIA.md](studi/MAFIA_E_ANTIMAFIA.md), con le risposte per la **v0.11.0** (19 dicembre 2026). Quello che una macchina può controllare lo controlla `ContenutiTest` a ogni build; il resto va fatto da persone, e qui si scrive chi l'ha fatto e quando.

## 1. Ci sono persone, clan, simboli o luoghi di strage reali nel contenuto interattivo?

**No.** Verificato così:
- Le quattro organizzazioni della città, i sette gruppi della provincia, i capi (Zu Gerlando Coppolone, Compare Saro Ventilatore, Don Ninnì Bustarella, Donna Concetta Cannolo), le ditte delle inchieste (Edilcoppola Srl, Cannolo Servizi Ambientali, Ventilatori & Figli Costruzioni, Bustarella Ristorazione), la Calcestruzzi Falce Nuova, Radio Tramontana, l'associazione antiracket «Spalla a Spalla», la cooperativa «Terra Ritrovata», la Gazzetta della Falce: tutto inventato.
- Le targhe civiche del gioco sono intitolate a persone immaginarie (Nunzia Maltese, Salvo Barbera, Ignazio Sammartano). Le vittime reali stanno solo nell'app Memoria, fuori dal gioco, con fonti e data di verifica.
- Nessuna attività reale nelle storie di pizzo: l'incarico della busta dice solo la via della bottega; tra i beni confiscati solo edifici senza attività con nome (v0.8.0); l'impianto confiscato sta in un lotto industriale senza nome né attività.
- `ContenutiTest` cerca in tutti i testi del mod (file di lingua e dialoghi) i nomi dei boss veri (le impronte di `NomiBloccati`), le parole dei riti e del gergo di affiliazione, armi e droghe: nessuna trovata.
- Sui server i nomi dei boss veri non passano in chat né nei messaggi del telefono (`NomiBloccati`).

## 2. Una meccanica premia violenza, intimidazione o silenzio?

**No.** Le meccaniche delle organizzazioni hanno sempre un costo che arriva (ricerca della polizia, processo, reputazione, effetti differiti sulla città: strade rifatte male, scuole chiuse, scioglimento del Comune); non ci sono armi né omicidi. Il silenzio non dà premi: chi collabora con la giustizia ha regole e può perdere i benefici, chi testimonia paga un prezzo (il programma di protezione), e il volontariato dà solo relazioni, mai denaro.

## 3. La comunità ha strumenti di risposta in ogni sistema criminale?

| Sistema delle organizzazioni | Risposta della comunità |
|---|---|
| La busta (pizzo) | comitato del commercio libero con le vetrofanie, associazione antiracket che accompagna chi denuncia, lenzuola ai balconi, adesivi all'alba, Radio Tramontana che rende i commercianti più coraggiosi |
| L'appalto con la busta | inchiesta in tre puntate, Prefettura, commissione d'accesso, scioglimento, interdittiva antimafia, l'impiegato che non firma (e la sua targa) |
| Il reclutamento dei giovani | doposcuola, biblioteche e centri giovanili nei beni confiscati, palestre, la scuola che fa memoria |
| I patrimoni | segui il denaro, sequestro, beni confiscati restituiti con il bando del Comune, presidi, campo di volontariato |
| L'impresa sotto le organizzazioni | l'impresa confiscata che resiste al boicottaggio e diventa cooperativa |
| La paura | 21 marzo, memoria, radio, targhe civiche, casi irrisolti che si riaprono |

## 4. Le battute in siciliano sono state riviste da un parlante del posto?

**Non ancora.** Tutte le battute in siciliano sono scritte con cura ma vanno riviste da un parlante trapanese prima del rilascio; nei file dei dialoghi restano segnate come da verificare. Revisione: _da fare (nome, data)_.

## 5. Le fonti della Memoria sono state ricontrollate?

**Da rifare prima del rilascio.** Ogni scheda della Memoria ha le sue fonti e la data di verifica; prima di pubblicare la v0.11.0 vanno ricontrollate una per una, con precedenza alle correzioni dei familiari. Ricontrollo: _da fare (nome, data)_.

## Altro

- Età consigliata 14+ nella schermata iniziale; modalità scuola con le organizzazioni spente (v0.3.0).
- La satira colpisce verso l'alto: ogni battuta della radio sui capi è seguita da una contro-voce (comitato, sportello, doposcuola); nessuna battuta durante gli eventi di memoria e le processioni.

## Droghe e dipendenze (fase 30, 27 dicembre 2026)

| domanda | risposta | chi lo controlla |
|---|---|---|
| Si può imparare qualcosa? | No: nessuna sostanza vera, quantità, modo, effetto sul corpo, prezzo, luogo; nessun verbo di procedura | `OmbreBaseTest` su testi e dati in tre lingue |
| Conviene mai dire di sì? | No, in niente: soldi, affetto, forze, tempo, lavoro | `SimulatoreTest`, diecimila vite |
| Si può vendere, comprare, guadagnare? | No; quello che si trova non è nemmeno un oggetto | `SerataTest.nobodyEarns` |
| Le organizzazioni ci guadagnano, o chi gioca con loro? | Nessun incarico, nessun grado, nessuna reputazione | `CittaTest`, su tutta la mod |
| Ci sono minorenni? | Solo nel cortile di una scuola e al camper; mai in una scena di uso, offerta o consegna | `CittaTest`, sei censimenti |
| C'è un'etichetta su chi ne soffre, o su un quartiere? | No; nemmeno in bocca a chi parla male | `CittaTest`, `PercorsoTest` |
| Si offre qualcosa davanti a una chiesa, una scuola, un ospedale? | No | `CittaTest.theChurches`, `SerataTest` |
| C'è qualcosa su cui scommettere? | No, in tutta la mod | `TempoTest` |
| I due file si mescolano? | No | `controllaJar`, a ogni compilazione |
| I numeri telefonici sono veri e controllati? | Sei, con le ore, il 27 dicembre 2026, sulla pagina dell'Istituto superiore di sanità. **Da rifare a ogni rilascio** | una persona: _da fare (nome, data)_ |
| Indirizzi e orari dei servizi sono veri? | Sì, dalla pagina dell'ASP di Trapani, lo stesso giorno; case e persone sono del gioco ed è scritto. Nessun nome di chi ci lavora, nessun telefono delle sedi | una persona: _da fare (nome, data)_ |
| L'ha letto chi lavora in un servizio per le dipendenze? | **Non ancora** | una persona: _da fare (nome, data)_ |

## La notte di San Silvestro (fase 31, 27 dicembre 2026)

| domanda | risposta | chi lo controlla |
|---|---|---|
| Si può imparare a fabbricare o modificare qualcosa? | No: nessuna composizione, quantità o procedura; il file dei prodotti rifiuta un campo in più | `SilvestroBaseTest.whatIsNotInHere`, `theCatalogue` |
| Ci sono marchi veri? | No, in nessun testo della mod | `SilvestroBaseTest.whatIsNotInHere` |
| Un botto può ferire, rompere, bruciare? | No: suono, luce e fumo. Chi gioca può scottarsi le dita, in modo lieve, e viene curato | `SilvestroBaseTest`, sul codice e sulle regole |
| Un minorenne può comprare quello che scoppia? | No, in nessuna bottega a nessuna età sotto i 18; le luci dai 14 | `SilvestroBaseTest.theCounter`, tutte le età per tutti gli articoli |
| I bambini accendono da soli? | No: stelline solo con un genitore a un passo, dai sei anni | `Bambini`; visto nel gioco (`parte Vicini`) |
| Si accende vicino a ospedali, chiese, scuole, erba secca? | No | `SilvestroBaseTest.whereOneMay` |
| Chi vende merce senza etichetta ha un gruppo o un quartiere? | No: quattro posti a turno, nessun nome, e quello che vende non si accende mai | `SilvestroMappaTest.theOneWithTheBag` |
| Lampi | Al più tre al secondo, spegnibili | `SilvestroBaseTest.whatHappensMomentByMoment` |
| Si beve? | No: il brindisi è un gesto, la bottiglia si apre solo verso il cielo | `BollicineItem` |
| Il cane si perde o si fa male? | No: si trova sempre, e se nessuno lo cerca torna da solo | `SilvestroMappaTest.theDogIsAlwaysFound` |
| Le ordinanze sono vere? | Trapani, Petrosino e Partanna, dai testi del dicembre 2025. Per gli altri comuni non sappiamo. **Da rifare ogni anno** | una persona: _da fare (nome, data)_ |
| Il siciliano è giusto? | **Non ancora riletto da un parlante** | una persona: _da fare (nome, data)_ |

## La vita di tutti i giorni (fase 32, 27 dicembre 2026)

| domanda | risposta | chi lo controlla |
|---|---|---|
| Chi gioca può raggirare qualcuno? | No: la telefonata alla signora non riesce mai, e chi gioca può solo accorgersene | `SportelliTest.theTelephoneOfSomebodyOld` |
| La satira ride di chi aspetta? | No: dell'ufficio, del modulo, di chi passa davanti | una persona: _da fare (nome, data)_ |
| Chi assiste un anziano ha un'origine? | Non è scritto, perché non c'entra | `Assistenti` (codice) |
| Negli sport girano soldi? | No, in nessuna partita | nessuna chiamata a `EconomyService` in `quotidiano/sport` |
| La tonnara mostra la mattanza? | No: la rete sale vuota; parole e melodia sono nostre ed è scritto | `Cialoma` (codice); una persona: _da fare_ |
| Agli animali può succedere qualcosa? | No: mettono il muso, tornano sempre, nessuno viene soppresso | `AnimaliTest.itSulksAndNothingWorse` |
| In istituto passa qualcosa di mano, o un messaggio libero? | No: si sceglie tra cose scritte, e niente si consegna | `PromessaTest.theRoom` |
| Con la bandiera rossa si può affogare? | No: tre fischi, poi un'onda riporta a riva | `Bandiere` (codice) |
| Il pesce si vende? | No: si cucina o si regala; sotto misura si libera | `PescaTest`, `CucinaTest` |
| Ci sono marchi o nomi veri? | No: CAF, rifugio, veterinario, benzina sono nostri; cercati sul web il 27 dicembre 2026 | `ContenutiTest`; una persona: _da fare (nome, data)_ |
| Recensioni e chat parlano di qualcuno di vero? | No: vento, fila, parcheggio e posti del gioco; nessun negozio vero, nessuna persona | `Stelle.COSE`, `VociTest`; una persona: _da fare_ |
| Il nome di un giocatore finisce sul giornale? | Solo se ha detto di sì; si può cambiare idea | `Fatti.chi` |
| I detti sono veri? | Tre su quattordici, con la fonte; gli altri sono nostri ed è scritto nella pagina | `Lunario.DETTI` |
| Quello che si insegna all'università è vero? | Trentasei fatti dallo studio sulla città, con le fonti. **Da rileggere** da chi quelle cose le insegna davvero | `docs/studi/TRAPANI.md`; una persona: _da fare (nome, data)_ |
| Le nozze restano un rito serio? | Sì: la chiesa è quella di prima e non è toccata; il corteo comincia quando i petali sono a terra | `Corteo` (codice) |
| Le cifre sono vere? | Quelle segnate «verificato» o «vero», con la fonte nel file. **Da rifare ogni anno** | una persona: _da fare (nome, data)_ |
| Il siciliano è giusto? | **Non ancora riletto da un parlante** | una persona: _da fare (nome, data)_ |

## Strade vere (fase 32-bis)

| domanda | risposta | dove si vede |
|---|---|---|
| Il mondo di qualcuno cambia senza che lo chieda? | No: cambia il disegno. I soli blocchi in più sono i cunei ai capi delle facciate della prova, nei pezzi di mondo nuovi | `Fronts.capi`, `Linea.PROVA` |
| Quello che un giocatore ha costruito davanti a un muro viene coperto? | No: lì il muro resta dov'era | `PiegheTest.aMissingBlockSwitchesTheLineOff` |
| Rifacendo la città da capo si perdono soldi, carriera o amici? | No: si azzerano solo i posti delle cose lasciate per strada, dopo una copia. Finché la città c'è non si tocca niente | `EraTest`, `SalvatiTest` |
| I disegni nuovi vengono da qualcun altro? | No: li fa `tools/gen_materiali_larghi.py` | `docs/PROVENIENZA.json` |
| L'idea è di un'altra mod? | Il problema sì (Napulicraft, solo letta); codice, modelli e disegni sono nostri | `docs/studi/NAPULICRAFT.md` |
| Si è visto nel gioco? | **Non ancora** | il proprietario: _da fare (data)_ |
