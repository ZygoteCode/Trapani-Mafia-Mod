# Terra, orto e impresa (fase 25)

Lo studio è in [studi/IMPRESA_TERRA_LAVORO.md](studi/IMPRESA_TERRA_LAVORO.md). Mesi, rese e prezzi sono in scala di gioco e nei file di dati, con il segno di ciò che è da verificare.

## Gli orti del Comune (`provincia/orto`)
- **Dove**: `Lotti`, da `orto/lotti.json`: quattro lotti di 9×8 blocchi su erba o campo in piano, vicino al municipio quanto si può. Il file si riscrive con `TRAPANI_ORTI=1 ./gradlew test --tests "*OrtoTest.thePlots"` (la ricerca prende secondi: non si fa nel gioco).
- **Chi**: i primi due sono di pensionati e cambiano con la stagione da soli; gli altri due si affittano dal cartello, € 12 per 28 giorni, uno a testa.
- **Che cosa** (`Orto`, puro): ogni aiuola ha acqua, salute, giorni di crescita, erbacce, insetti, terriccio. Vive un giorno alla volta anche se nessuno è lì. Senz'acqua perde 24 punti di salute al giorno; matura e non raccolta, dopo cinque giorni marcisce.
- **Acqua**: la cisterna prende il doppio dei millimetri di pioggia più il 55% della pressione dell'acquedotto di quel comune (`StatoProvincia.acqua`).
- **Quanto rende**: dodici aiuole curate danno in media 39 pezzi, lasciate a sé 12 (`OrtoTest`).
- **Pezzi**: `tools/gen_orto.py` (38 modelli), attrezzi e ortaggi in mano in `tools/gen_oggetti.py`.
- **Anteprima**: `TRAPANI_PAESE=orti/<comune>`.

## Il cortile, gli ordini, la cassetta (`Salsa`, `Dispensa`, `Ordine`)
- **Salsa**: da giugno a ottobre, con almeno 12 pomodori; quattro tocchi al momento giusto. Da 24 pomodori escono 6 bottiglie a chi guarda la mano, 4 a chi tocca a caso. Chi se ne va a metà riprende i pomodori.
- **Sole**: `Orto.sole` cresce nei giorni senza pioggia e torna indietro con i temporali.
- **Ordini**: prezzo del fruttivendolo per 1,6. **Cassette**: € 7 l'una, da due a otto famiglie; saltare un sabato ne fa perdere due.
- Pezzi: `tools/gen_dispensa.py`.

## I poderi (`provincia/podere`)
- **Dove**: `podere/particelle.json`, scritto da `PodereTest.theLandRegister` con `TRAPANI_PODERI=1` (circa un minuto). Fino a quattro campi per comune: i primi due in vendita, il terzo in affitto, il quarto a bando. Fogli, particelle, prezzi e proprietari sono inventati.
- **Numeri**: `podere/terre.json`; nessuno è ancora stato confrontato con una fonte ufficiale (`verificato: false`).
- **Comprare**: caparra del 10%, tre giorni al confinante (esercita circa una volta su cinque), poi quattordici per firmare in banca o in municipio. Chi ha già consegnato un raccolto paga il registro da coltivatore.
- **Bando**: punti per il piano, per chi non ha altra terra, per chi ha casa nel comune, contro due altri candidati.
- **L'anno**: `Podere.avanza` un giorno alla volta; la resa nasce il primo giorno della stagione da salute, potatura e annata della `Filiera`.
- **Consegna**: `Conferimento.Carico`; i chili escono dalle cassette solo quando sono pesati, quindi un viaggio interrotto non fa perdere nulla.
- **Le fasce pulite**: quattro giorni prima del divieto di accendere fuochi il Comune ordina di falciare. L'erba sotto il 35% basta; chi non provvede paga 103 € e il conto della pulizia. Un campo pulito non può bruciare fino alla fine del divieto (`provincia/prevenzione/Pulizia`, vedi [POMPIERI.md](POMPIERI.md)).
- **Conti provati** (`PodereTest`, 40 poderi per quattro anni, senza affitto né prezzo della terra): circa 420 euro l'anno a chi raccoglie soltanto, 1.050 a chi passa ogni nove giorni, 1.230 a chi segue tutto.
- **Anteprima**: `TRAPANI_PAESE="poderi/<comune>/<n>[/libero]"`. Pezzi: `tools/gen_podere.py`.

## L'impresa (`provincia/impresa`)
- **Cassa propria**: vive un giorno alla volta anche quando il giocatore non c'è (`Impresa.avanza`). Finché non incassa e non ha un laboratorio non costa nulla.
- **Vendite**: `Imprese.vende` è il solo passaggio per ciò che si coltiva (poderi, ordini, cassette). Con l'impresa va in cassa e nei libri; senza, si può vendere fino a 2.000 euro l'anno, poi richiamo e trattenuta del 10%.
- **Tasse**: chiusura ogni 28 giorni, metà dopo cinque giorni e metà dopo dodici.
- **In rosso**: diffida al terzo giorno, stop all'ottavo, liquidazione al quindicesimo. Si pagano nell'ordine lavoratori, fisco, banca, altri; il resto ricade solo sulla ditta individuale.
- **Mestieri** (`Settore`): un locale per mestiere e per paese (`Laboratorio`), mai sopra un orto né su una strada.
- **Gare** (`Gara`): una ogni due settimane, aperta per sette giorni; servono la white list e due persone per dieci giorni. Oltre il 25% di ribasso serve una buona fama.
- **Racket** (`Impresa.legge`): non esiste un modo di pagare. Dopo quattro giorni c'è un danno, che il Fondo restituisce a chi denuncia; la protezione dura due anni.
- **Prelievi**: `prelevabile` esclude debiti, prestito e tasse maturate, altrimenti con una società si poteva svuotare la cassa e fallire.
- **Conti provati** (`ImpresaTest`, 48 imprese per mestiere, due anni): senza dipendenti si perdono 700-1.050 euro; con uno se ne guadagnano 170-2.100, con due 1.000-3.800, con tre 1.700-3.900. Le gite in barca sono in cima, e d'inverno non rendono.
- **Numeri**: `impresa/regole.json`, tutti `verificato: false`.
- **Anteprima**: `TRAPANI_PAESE="orti/<comune>/<mestiere>/..."`.

### Le ditte degli altri (`Ditte`, v0.11.0)
Quaranta imprese, dieci per ciascun lavoro messo a gara (mensa, verde, marciapiedi, arredi), sparse nei comuni: nome inventato, titolare, persone, reputazione, ribasso abituale. Ogni quindici giorni ogni comune ha la sua gara: partecipano le tre o quattro più vicine, vince il ribasso più alto che si possa credere. Chi vince assume e si fa conoscere; chi in un anno non vince niente perde una o due persone e offre di più, finché chiude; al suo posto ne apre un'altra. Una per mestiere è intestata a un prestanome: offre fra il 34 e il 42 per cento, tre volte su quattro viene esclusa, e quando vince la Prefettura la ferma.

Il giocatore: il suo ribasso si confronta con il migliore degli altri (a 5 per cento non vince quasi mai, a 12 circa una volta su due, a 20 quasi sempre) e legge chi ha vinto. Se perde, quattro volte su dieci il vincitore gli offre tre giorni di lavoro. Ogni tanto, quando si apre una gara, un concorrente gli propone di vincere una volta per uno: accettare è turbativa d'asta, e due volte su tre viene fuori (3.000 euro, fuori dalla white list, reputazione); riferirlo ferma quella ditta e lascia la gara libera. Muratori e operai dicono per chi lavorano. Prova: `DitteTest`.
