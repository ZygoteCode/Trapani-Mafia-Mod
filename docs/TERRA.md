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

## Attrezzi, capanno, orto di casa (`provincia/attrezzi`, `OrtoCasa`, 25 dicembre 2026)
- **Numeri**: `terra/regole.json`, letti da `Tabella` per nome (`attrezzi.vanga.prezzo`), ognuno con il suo `verificato`. I prezzi in ferramenta stanno in `ShopCatalog` e `AttrezziTest` controlla che siano gli stessi.
- **Usura** (`Attrezzo`, puro): 30 colpi, 60 per quelli buoni, dove uno su sei vale doppio. All'ultimo colpo salta il manico: l'attrezzo resta in mano e non lavora finché non lo si aggiusta (da € 2 a € 8, secondo il consumo).
- **Che cosa fanno**: la zappa toglie le erbacce a due aiuole (la buona a tutta la fila) e cinque punti d'erba in un podere; la vanga rivolta un'aiuola libera (cresce il 10% più in fretta, beve il 10% in meno); dopo il rastrello, per otto giorni, le erbacce sono un terzo; le forbici potano vigna e ulivi; col panaro si raccoglie da due aiuole insieme, e un quinto in più nei poderi; con la carriola una fila intera. Zappa e cesoie del gioco valgono ancora.
- **Capanno** (`Capanno`): dieci posti, per nome del luogo (`orto/<comune>/<n>`, `podere/<id>`, `casa/<giocatore>`); si apre solo a chi è suo.
- **Orto di casa** (`OrtiCasa`): il pulsante è nella pagina della casa. I cassoni sono pezzi che si posano: valgono entro 40 blocchi dalla porta e se vedono il cielo. La cisterna raccoglie l'acqua solo se c'è; dal rubinetto l'annaffiatoio costa 20 centesimi, se quel giorno l'acqua arriva.
- **Primizie**: la domenica, tre ortaggi con un vicino entro 170 blocchi, una volta a testa.
- **Consorzio agrario**: uno spaccio in ogni comune, vicino agli orti (`Laboratorio.consorzio`), dal lunedì al sabato 8-13 e 15:30-18:30. Il nome è inventato.
- **Correzioni trovate per strada**: a Trapani il laboratorio finiva dentro le case e non compariva mai: ora si cercano solo posti liberi, anche intorno agli altri lotti; `CampagnaInPaeseTest` prova sul terreno generato che spaccio e laboratori ci stiano in tutti e venticinque i comuni. Laboratori, casotto dei poderi, telo delle olive e cassone delle macerie erano disegnati un blocco più indietro delle loro celle: davanti c'era un muro invisibile e dietro ci si passava attraverso.
- **Pezzi**: `tools/gen_terra.py`, `tools/gen_orto.py` (i cassoni), `tools/gen_terra_oggetti.py` (gli attrezzi in mano). Anteprima: `TRAPANI_PAESE="orti/<comune>/consorzio;cortile/<x>/<z>"`.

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

## Il catasto, i prezzi, le varietà (25 dicembre 2026)
- **App «Campagna»** (`Campagna`): la tua terra, i terreni del comune dove sei, gli orti, il Consorzio agrario, le colture della provincia. Altre classi ci aggiungono le loro righe con `Campagna.voci`.
- **I disegni** (`realestate/compra/Disegno`): rettangoli, forme piene, linee, parole e punti da toccare, scritti come testo in una riga della pagina; il server disegna, lo schermo non sa di che si tratta. Al massimo 24.000 caratteri: `CatastoTest` lo controlla su tutte le mappe.
- **`Mappale`**: l'estratto (bordi veri della mappa, strade, case, numeri inventati, scala) e la mappa del comune con i terreni colorati per come si prendono.
- **Il prezzo** (`PrezzoTerra`): 1 è quello di `terre.json`; ogni anno si muove per coltura in tutta la provincia e per comune, e un'annata magra lo abbassa. In ottant'anni di prova va da 0,79 a 1,19 e non salta mai più del 17%.
- **Il riesame** (`Affare`): tre giorni per chiederlo, 16 euro di marca (da verificare), tre per la risposta; accolto circa una volta su quattro, e solo se mancavano al più tre punti.
- **Isole**: a Favignana e Pantelleria l'uva e le olive le ritira un camioncino al cancello, come le arance: niente trattore. A Pantelleria c'è lo zibibbo ad alberello.
- **Agrumeti**: sulla mappa sono pochi e grandissimi; se ne affitta una parte (fino a 8.000 metri quadri), quinta particella di Trapani e di Marsala.
- **Varietà** (`Varieta`, `terra/regole.json`): grillo, catarratto, inzolia, Nero d'Avola (dove la mappa ha l'uva nera), zibibbo; nocellara, cerasuola, biancolilla; arancio biondo. Prezzo, resa e quanto addolciscono per ogni giorno di stagione: numeri nostri, da verificare.

## Il frutteto (`Frutteto`, `Albero`, `Specie`, 25 dicembre 2026)
- **Dove**: `podere/appezzamenti.json`, tre pezzi di 24×18 metri per comune, scritti da `FruttetoTest.theBareLand` con `TRAPANI_FRUTTETI=1`. `CampagnaInPaeseTest` prova che sul terreno vero ci stiano tutti e dodici gli alberi.
- **Crescere**: un anno è di 28 giorni. Piantina (1), alberello (2), albero con i primi frutti (3), albero intero (4). Chi compra una pianta di due anni la paga più del triplo.
- **Frutti**: mandorle con il guscio, fichi, fichi d'India con le spine (senza guanti se ne colgono due alla volta), limoni, arance, melograni, nespole, gelsi neri, capperi freschi. Resa piena da 18 a 56 pezzi l'anno; metà nel primo anno di frutto, il 10% in più se potato, meno se soffre la sete.
- **Capperi**: dopo le nove metà sono già aperti.
- **Aspetto** (`Chioma`): i giovani sono pezzi di Blockbench (`tools/gen_terra.py`), i grandi un tronco sottile con blocchi di foglie (`Verde.FRUTTETO`, `tools/gen_verde_textures.py`): verdi, in fiore, con i frutti, spogli. Il mandorlo fiorisce nei primi tre giorni dell'anno.
- **Erbe** (`Erbe`, `Campo`): tre ciuffi di finocchietto (marzo-maggio) e tre di origano (maggio-luglio) intorno a ogni terreno; una settimana per ricrescere.
- **Anteprima**: `TRAPANI_PAESE="frutteto/<comune>/<n>/<anni>"`.

## La cantina e la dispensa (25 dicembre 2026)
- **Cantina** (`Cantina`, `Botte`, `Cantine`): si apre dalla scheda di una vigna propria, anche in affitto (420 euro, 180 per ogni altra botte). 315 chili d'uva riempiono una botte: 300 bottiglie. Le azioni si fanno al podere, non dal telefono.
- **I giorni**: quattro di fermentazione, con un'occhiata al giorno (+3 punti, −5 se nessuno viene); travaso dal quarto al settimo; dopo il dodicesimo è aceto. Il vino giovane riposa sette giorni e regge tre anni; quello con l'acquavite è vino dopo un anno, e a due, quattro e cinque anni cambia nome.
- **L'uva conta**: colta all'inizio della stagione va bene per il vino giovane, alla fine per quello da invecchiare.
- **Denominazione**: 72 punti su cento; per il vino liquoroso non vale a Pantelleria, Favignana e Alcamo, come dice lo studio. Le tasse e i controlli veri sono molti di più.
- **Conti provati** (`CantinaTest`): la stessa uva vale 151 euro in cantina sociale, circa 560 in una botte curata, 100 in una trascurata, 1.590 dopo tre anni di botte.
- **Dispensa** (`Scaffale`, `Catena`, `Dispense`): si compra al Consorzio o dalla pagina della casa e si posa dove si vuole. Le ricette sono in `terra/regole.json` (`catena`), le durate in `dispensa.durata`. Nessuna istruzione per conservare: è un gioco.
- **Pezzi**: `cantina_podere`, `dispensa_casa_0`…`_3` (`tools/gen_terra.py`).

## Vendere la roba propria (`provincia/vendita`, 25 dicembre 2026)
- **Domanda** (`Domanda`, `terra/regole.json` → `domanda`): sette generi, ognuno con i suoi mesi, la sua elasticità e l'effetto della pioggia e della festa. Il prezzo si sposta di dieci punti alla volta, fino al 40% sopra o sotto quello del paese.
- **Banco** (`BancoMercato`): con la mano vuota si apre il foglio del banco (prezzi, quanto piace la merce a quel prezzo, «Abbannìa!», tesserino). A fine mattina il mercato trattiene il 5%. L'incasso passa dall'impresa, se c'è.
- **Quaderno** (`Registro`, `Quaderni`): orto, frutteto, podere, erbe, cantina e dispensa segnano da soli quello che si produce. Al mercato si vende prima la roba propria. Senza un'impresa e senza il posteggio del Comune almeno il 50% del venduto dell'anno dev'essere proprio: il vigile passa quasi una mattina su due e dà un richiamo, poi 150 euro di multa, poi 28 giorni senza mercato. Dopo un anno pulito si ricomincia.
- **Banchetto al cancello** (`Banchetto`, `Banchetti`): 45 euro, sei generi da 48 pezzi, solo roba propria, per i poderi e i frutteti. Vive da solo, giorno per giorno; chi passa paga quasi sempre; la verdura che non si vende avvizzisce. Anche un altro giocatore può comprare e lasciare i soldi. Se si vuole, il sabato c'è la cassetta per le famiglie (7 euro, quattro pezzi, tre cose diverse): crescono fino a otto se trovano tutto, se ne vanno se restano senza.
- **Cooperativa Sei Zappe** (`Cooperativa`, `Cooperative`): una sezione in ogni comune con lo spaccio del Consorzio. Quota 50 euro; si paga subito il 60% e il resto a fine anno, in proporzione a quello che si è portato. Il 18 del ciclo, alle 18, assemblea all'aperto: tre proposte, un voto a testa, nove soci del paese con la loro indole, tre dei quali si possono convincere prima (di persona è più facile). Il camion passa anche al podere. Non c'entra con «Terra Ritrovata», dove i soldi al singolo non ci sono mai.
- **Agriturismo** (`Agriturismo`, `Agriturismi`, `CasaColonica`): solo su un podere proprio e con un'impresa aperta. 2.800 euro e sei giorni di lavori, tre camere, il codice da chiedere e da esporre. Contano la pulizia, la colazione, la quota di prodotti propri (51%), due parole con gli ospiti. Il sabato la cena sotto la pergola, fino a nove persone.
- **Quota di mercato** (`MercatoLocale`, `Quote`): le vendite di una settimana contro quello che spende il paese (dai suoi abitanti). I prezzi dei negozi seguono, al massimo −20% e +6%.
- **Posto per tutto** (`CampagnaInPaeseTest`, sul terreno del generatore): 75 banchetti su 75, 48 case coloniche su 50 (`podere/case.json`), assemblee in 23 comuni su 25 (a Buseto Palizzolo e a Petrosino si sta in piedi davanti allo spaccio).
- **Cose che stanno in piedi giorno e notte** (`SetUps`): a mezzanotte non spariscono più per un attimo, se il giorno dopo sono le stesse; quello che un giocatore mette in una stanza resta.
- **Pezzi**: `tools/gen_vendere.py` (cartella `vendere`).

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

## L'impresa che cresce (`provincia/impresa`, 25 dicembre 2026)
- **Persone** (`Addetto`): in laboratorio (fino a tre, cinque con un ufficio), al banco, in ufficio, alla guida; gli ultimi tre a mezza giornata. I candidati sono cittadini veri senza lavoro, cambiano ogni tre giorni. Contratto sempre: a tempo indeterminato, a termine (un anno di gioco), apprendistato (70% della paga, poi si impara). Le ferie maturano e vengono chieste; chi non le ha mai se ne va. In media l'1,9% delle giornate è di malattia.
- **Ufficio** (`Ufficio`, `Uffici`): affitto al giorno, deposito di tre mesi, disdetta di sei. Le stanze sono quelle che il generatore farebbe per un ufficio in quella casa (`Restituiti.plan`), e si riportano indietro alla fine. Una scrivania ogni 18 m², al massimo quattro.
- **Commesse e fatture** (`Commessa`, `Fattura`): arrivano solo con un ufficio, due per persona più una. Il 60% paga in tempo, gli altri tardi o dopo un sollecito, pochi mai; al terzo sollecito si va dall'avvocato (60 euro).
- **Conti provati** (`AziendaTest`, due anni, conserve): solo laboratorio in tre 1.500 euro; con ufficio e furgone in tre 440; in cinque 3.480; con una persona sola in laboratorio si perde. L'ufficio serve a chi ha qualcosa da vendere.
- **Soci** (`Societa`): si invita chi è accanto, che mette i soldi nella cassa. Una proposta alla volta, tre giorni per votare. Chi ha una ditta individuale non può avere soci.
- **Sportello** (`Sportello`): con un numero in mano allo sportello di un municipio. A volte manca la marca da bollo, a volte c'è un modulo, a volte tre firme.

## L'azienda agricola intera (`provincia/podere`, `provincia/vendita`, 25 dicembre 2026)
- **Il frantoio proprio** (`Frantoio`, `Frantoi`): 1.900 euro, accanto agli ulivi (44 uliveti su 44 hanno il posto). Fino a 500 chili alla volta, almeno 250; a freddo esce il 15% di olio in meno, ma vale di più. Quaranta latte restano a casa. Provato: mille chili di olive venduti alla cooperativa fanno 990 euro; con il frantoio proprio 170 litri, cioè 668 euro più 80 latte.
- **Chi chiede soldi** (`Minaccia`): solo a poderi che vanno bene, circa uno all'anno ogni quattro. Dopo quattro giorni di silenzio sparisce un attrezzo dal capanno o bruciano le fascine. La denuncia rimborsa e tiene lontani tutti per 56 giorni.
- **I conti** (`Conto`): presi dalle chiavi del portafoglio, quindi non si può dimenticare niente; quest'anno e l'anno prima.
- **L'etichetta**: quattro disegni, 60 euro la prima stampa, 8% in più su vino e olio.
- **L'ordine da lontano** (`Estero`): dal giorno 19 al 26 del ciclo una botte, 24 latte, 12 vasi al 35% in più. Quello che non è pronto resta per l'anno dopo.

## Il gozzo (`provincia/gozzo`, `arredi/GozzoEntity`, 25 dicembre 2026)
- **L'ordine** (`Commissione`): al banco del mastro d'ascia dello scalo (`personaggi/vita/Scalo`). Una barca ogni sedici giorni: chiglia, fasciame dal giorno 6, vernice dal 12, varo il 15. 2.200 euro, 700 subito. Se lo scalo è occupato ci si mette in fila.
- **La mattina di lavoro**: tavola dalla catasta, pialla sul banco, chiodi allo scafo, tre volte; poi stoppa e pece; poi il colore. Una al giorno, solo quando c'è il mastro: 60 euro in meno, e i remi spingono fino al 16% in più.
- **Il varo** (`Varo`): la barca scivola sulla banchina e cade in acqua; dalle dieci arriva la gente del quartiere. Chi manca quel giorno la trova in acqua.
- **La barca**: nome e segno (occhio, stella, pesce) si salvano con lei anche quando la si tira fuori dall'acqua. Dopo 28 giorni senza pece fa acqua e va il 30% più piano. Se si perde, il mastro la rifà e quella vecchia non vale più.
- Il nome è scritto lettera per lettera lungo le tavole (`Fiancata`, la stessa curva di `tools/mezzi_acqua.py`).

## Il corallo e il pesce (`provincia/corallo`, `provincia/impresa`, 25 dicembre 2026)
- **Su misura** (`Ordine`, `Gioielli`): 95, 140, 180 o 260 euro, metà subito. Il nome sta nei dati dell'oggetto; `economy/Regali` lo legge.
- **Il lavoro del maestro**: solo a chi ha fatto almeno un ciondolo «bel lavoro»; matrimoni e nozze d'oro solo a chi lavora a regola d'arte. 95 o 150 euro, sei giorni di tempo.
- **Le cassette dell'asta**: fresche di oggi o di ieri, intere. Dieci chili di triglie da 120 euro valgono 186 euro una volta lavorate.

## L'usura (`provincia/usura`, 25 dicembre 2026)
- La telefonata arriva il giorno dopo un pagamento mancato di casa o bottega, o una diffida all'impresa; al terzo no non chiama più nessuno.
- **I numeri** (`Debito`): il 12% ogni tre giorni, e di quello che si paga conta solo il 35%. Provato: presi 1.000 euro, dati 1.400 in due anni, ne vuole ancora 6.060. È il 188% in un anno di gioco; la soglia di legge scritta nella pagina è indicativa.
- **La denuncia**: il debito si azzera; il Fondo presta quanto si era già dato, fra 500 e 3.000 euro, senza interessi, primo anno libero, poi a rate settimanali per dieci anni di gioco.
- Nessun nome, nessun luogo, nessuna organizzazione. Le pagine non spiegano come si presta: solo come si esce.

## «Terra Ritrovata», il bilancio (`provincia/ritrovata`, 25 dicembre 2026)
Dodici ettari, che crescono di tre quando in un anno si fanno otto turni, fino a trentasei. Le entrate si dividono in paghe uguali per tutti e terra. Un anno su tre qualcuno brucia un pezzo di uliveto: per cinque giorni chi fa un turno ripianta. Più terra, più cassette sul bordo del campo.

## La fiera e la Camera di Commercio (`provincia/fiera`, 25 dicembre 2026)
- **La fiera** (`Fiera`, `Fiere`): giorno 19 del ciclo, un sabato; tredici paesi a turno, quelli con il mercato libero di sabato e nessuna sagra quella sera. Stand al posto dei banchi del mercato, uno striscione a ogni capo. Si prenota nelle due settimane prima (40 euro) e sul tavolo va solo roba propria.
- **La giuria** alle 18.30: per il vino il voto della migliore botte dell'anno o di quello prima, per l'olio quello del frantoio, per il resto quante cose diverse ci sono. Il diploma si appende; con lui si diventa più conosciuti ai banchetti e l'impresa prende fama.
- **La Camera di Commercio** (`Camera`): uno sportello in Corso Italia, dove ha sede quella vera; il portone è quello che il gioco aveva libero. Visura (5 euro), denominazioni, posti alla fiera.
