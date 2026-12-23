# Economia

## Portafoglio

Ogni giocatore ha un `Wallet` immutabile (attachment del giocatore, copiato alla morte, sincronizzato solo al proprietario):

- **contanti** e **conto in banca** in centesimi di euro;
- **registro movimenti** (ultimi 200) con id, ora di gioco, ora reale, importo con segno, conto, **causale** (chiave traducibile) e controparte;
- **chiavi di riscossione** già usate (anti doppia riscossione dei compensi).

Saldo iniziale configurabile (`economy.startingCashCents`, `startingBankCents`). La scelta iniziale aggiunge: eredità di € 5.000 all'imprenditore, anticipo di € 200 a chi entra in un'organizzazione, risparmi di € 500 a giornalisti e avvocati.

## Regole di sicurezza (server autoritativo)

`EconomyService` è l'unico punto che cambia il denaro, sempre sul thread del server:

- `pay`: verifica che contanti + conto bastino **prima** di toccare qualcosa; paga prima in contanti, il resto con carta (conto); registra uno o due movimenti.
- `earn`, `move` (bancomat), `transfer` (tra giocatori, entrambi i lati registrati).
- `claimOnce(chiave)`: vero solo la prima volta → i compensi delle missioni (`mission:<id>`) non si possono riscuotere due volte, verificato dall'autotest.
- Il client non invia mai importi: invia solo la scelta (es. `compra:trapani_mafia:arancina`), il server ricalcola prezzo, scorta e spazio.

## Negozi

- Catalogo per **tipo di attività reale** (`ShopCatalog`): bar e caffè, pasticcerie, gelaterie, panifici, ristoranti, friggitorie, pescherie, alimentari, fruttivendoli, mercati. Prezzi trapanesi in centesimi (caffè € 1,20, arancina € 2,50, cùscusu di pesce € 14,00…) moltiplicati per `economy.priceMultiplierPercent`.
- Dalla v0.11.0 vendono anche alimentari, abiti, scarpe, ferramenta, regali, fiori, libri ed edicole, e ogni **banco** del mercato del giovedì, delle feste e di Natale (`ShopCatalog.stall`, un poco meno cari dei negozi), con la cassa e le scorte sue. Merci nuove: calia e simenza, olive condite, pecorino, torrone, fichi d'India, aglio rosso di Nubia, sale marino, pupo, strummula, pallone e la coffa, che è una borsa vera.
- **Scorte reali** per negozio (chiave: riferimento OSM dell'attività), ricaricate pigramente a ogni nuovo giorno di gioco, con **incasso** e numero di vendite (`ShopStock`, attachment dell'overworld). Le scorte si vedono nelle vetrine sulla strada, con i prezzi ([USI.md](USI.md)).
- Si compra **parlando al commerciante in servizio** (attività `WORK` vicino al proprio luogo di lavoro): opzione «Compra qualcosa» → listino con prezzo e quantità rimasta. Dalla v0.11.0 basta anche un clic sul bancone, sulla vetrina o sulla bancarella ([USI.md](USI.md)).
- Dalla v0.11.0 vendono anche tabaccai, macellai ed enoteche; alimentari e fruttivendoli hanno gli ingredienti della cucina di casa (semola, busiate, pomodori, mandorle, basilico, caffè macinato). La **cooperativa** dei beni confiscati (`ShopCatalog.stall("cooperativa")`) vende allo stesso prezzo degli altri.
- Ordine atomico di un acquisto: scorta > 0 → spazio nell'inventario → fondi → addebito → consegna → scorta − 1 → incasso + prezzo. Se un controllo fallisce non cambia nulla e il commerciante risponde («Finìu!», «Hai i manu chini!», «Ccà un si fa crèditu»).

**Orari e saldi** (fase 22, `world/guide/Bottega`): l'orario di ogni negozio parte da quello del suo mestiere (`Orari`) e cambia con il numero che il negozio ha sulla mappa. Nei saldi (gennaio-febbraio, luglio-agosto) abiti, scarpe e regali scendono dal 20-30% fino al 50%, sul prezzo più basso di prima, che nel gioco è sempre lo stesso. I vestiti (`shop/Vestiti`, da € 22 a € 89) non proteggono: fanno solo figura.

## Altre spese e relazioni

- «Offri un caffè» (€ 1,20) a qualunque cittadino, una volta al giorno: simpatia +4, fiducia +1.
- Ogni acquisto giornaliero da un commerciante: simpatia +1 («cliente»).
- Dalla v0.11.0: farmacia € 4,90, barba e capelli € 15, una notte in albergo € 45 ([USI.md](USI.md)).

## Bancomat

Il bancomat (blocco `bancomat`, nelle banche e negli uffici postali) si usa con un clic: prelievo e versamento da € 20 a € 500, o tutto. Il Banco di Levante e Ponente non esiste. In posta e in banca si può andare anche allo sportello, con il numeretto.

`/trapani economia preleva <euro>` e `versa <euro>` funzionano solo entro 12 blocchi da un bancomat, una banca o un ufficio postale presenti nei dati OSM.

## Stipendi

Ogni mattina (dopo le 7) i giocatori collegati ricevono sul conto lo stipendio del proprio ruolo: forze dell'ordine € 60, avvocati € 55, giornalisti € 45, cittadini € 40 al giorno. Imprenditori e membri delle organizzazioni non hanno stipendio: vivono di attività e incarichi.

## Case

App **Immobiliare** del telefono: le case libere vicino a te sono **lotti residenziali reali** della città (indirizzo vero o sintetico, superficie stimata dal palazzo diviso per i lotti).
- **Affitto**: € 10–80 al giorno secondo la superficie (+40% nel centro storico); il primo giorno si paga subito, poi ogni mattina dal conto. Dopo **tre giorni non pagati** arriva lo sfratto.
- **Acquisto** (fase 21, `realestate/compra`): il valore di base è 150 volte l'affitto giornaliero; stato, classe energetica e annuncio lo portano in media all'87%. Dalla scheda si passa per visita, carte (€ 6, 7 e 15), offerta (80, 88, 95 o 100% del prezzo; risposta dopo tre ore), preliminare con caparra del 10% (trascritto: 1% in più, almeno € 40) entro cinque giorni, rogito entro quattordici. Al rogito: imposta di registro del 2% per la prima casa e del 9% per le altre (minimo € 100), € 10 di imposte fisse, notaio 3%, agenzia 3% dove c'è. Le aliquote sono quelle vere di chi compra da un privato, gli importi fissi un decimo; onorari e provvigione sono di fantasia. Chi rinuncia perde la caparra; se è il notaio a fermare tutto, torna indietro.
- **Spese di casa** (`realestate/abitare`, fase 21): in media € 125 a ciclo di 28 giorni tra bollette e tassa rifiuti per 80 m², meno di due guasti a ciclo da € 40 a € 240, quota condominiale ogni due settimane (0,21 € a millesimo, almeno € 6). Mora del 5%, distacco dopo dieci giorni, € 30 per riallacciare. I lavori costano da 2,6 a 16 € al m²; geometra € 120 (CILA) o € 220 (SCIA), verbale € 250 o € 516. Il 70% di quanto si è speso in lavori regolari si aggiunge al prezzo di vendita.
- **Più case**: fino a sei di proprietà e una in affitto; si abita in quella in affitto, o nella prima comprata che non è data ad altri.
- **Affittare** (`realestate/uso`): canone di zona × 115% (libero), 85% (concordato), 110% (transitorio), 90% (studenti), meno la cedolare del 21 o 10%; deposito di 21 giorni di canone. In media entra il 90% di quanto dovuto. Diffida € 25, convalida € 90, affitto in nero scoperto € 400. Casa vacanze: € 120 per mettersi in regola; una notte vale da 2,6 a 4,2 volte il canone, per 70 m² circa € 32 al giorno d'estate e € 7 d'inverno; senza CIN € 800 di multa e chiusura.
- **Agente immobiliare**: corso € 280, esame € 77; provvigione del 3%, in media € 176 a casa venduta, un incarico alla volta per dodici giorni.
- **Case del Comune**: per chi ha meno di € 1.200 e nessuna casa; € 3 al giorno, da 4 a 22 giorni di attesa secondo i punti. **Eredità**: una volta sola, dopo 14 giorni di gioco; imposte 4% del valore (almeno € 200) più gli arretrati.
- **Vicini**: mediazione € 48, giudice di pace € 98, terzo rumore in cinque giorni € 30,90.
- **Mercato** (`Mercato`): ogni zona di 700 blocchi si muove piano entro il ±14%.
- **Vendere**: al 90, 100 o 112% del valore, offerte tra il 90 e il 100% del prezzo chiesto, agenzia 3%. Il valore parte da quanto si è pagata la casa, segue il mercato e cresce con i lavori regolari.
- **Vendita immediata**: 70% del valore, e mai più del 70% di quanto si è pagata.
- **Mutuo** (`Mortgage`, coperto da `MortgageTest`): la banca presta l'80% del minore tra il prezzo e la perizia; per le case prese prima della fase 21, anticipo del 20% del prezzo, il resto più l'8% d'interesse in **60 rate giornaliere** addebitate ogni mattina (l'ultima solo per quanto manca); pagata l'ultima rata la casa diventa di proprietà. Dopo **tre rate non pagate** di fila la banca si riprende la casa (l'anticipo è perso). Vendendo una casa con il mutuo aperto la banca viene pagata per prima: se il ricavo non basta, il venditore aggiunge la differenza. La Banca del Mediterraneo (immaginaria) conferma il mutuo con un messaggio sul telefono.
- Una casa per giocatore; `/trapani casa` ti porta alla porta.
- **Protezione**: nessun altro giocatore può rompere o piazzare blocchi nel tuo lotto (gli amministratori in creativa sì).

## Attività commerciali

Parlando con il commerciante in servizio di un negozio reale che vende qualcosa compare «Mi venderebbe l'attività?». Prezzi da € 9.000 (negozi) a € 25.000 (supermercati). Dalla fase 22 la bottega si gestisce dalla sua pagina (`realestate/bottega/Gestione`): lasciando tutto com'è rende circa quanto prima, gestita bene fino a una volta e mezza, male anche in perdita; prezzi al 125% la svuotano; stare in regola costa € 3,50 al giorno, le multe sono di € 51,60 e € 100.

Il commerciante resta a lavorare per te; ogni mattina ricevi un **incasso di base** (da € 50 a € 140 al giorno secondo il tipo) più il **30% di quanto vi hanno speso i giocatori** dall'ultimo incasso.

Le rendite e gli affitti si regolano solo per i proprietari collegati: chi è assente non paga e non incassa.

## Non ancora implementato

Mercato clandestino astratto (il "Sistema della Busta" è in FACTIONS.md).

## Il bar delle stagioni e il cibo a orario (v0.11.0, fase 11)

Il catalogo di bar, pasticcerie e gelaterie cambia con il giorno (`ShopCatalog.offers(tipo, negozio, giorno)`):

| Quando | Che cosa c'è in più |
|---|---|
| estate (giorni 12-19) | la **brioche col tuppo** (€ 1,50) per la granita; in un bar su nove, sempre gli stessi, la **scursunera**, granita al gelsomino e cannella (€ 3,50, otto al giorno): il giornale ne parla a metà estate |
| inverno (giorni 24-3) | il **cornetto** (€ 1,20) |
| i Morti (giorni 21-23) | in pasticceria i **pupi di zucchero** (€ 4,50) e la **frutta di Martorana** (€ 6) |
| Natale | in pasticceria il **buccellato** (€ 12) |

Al banco si vede solo quello che si serve a quell'ora: brioche e cornetti dalle 6 alle 12:30, arancine dalle 10:30, la rianata dalle 16:30 (`ShopCatalog.servedAt`).

**Chi paga il caffè.** Offrendo un caffè a qualcuno che ha simpatia almeno 15, l'amico protesta («Ccà u cafè l'offru iu!»): si può insistere due volte, e alla terza cede («a pròssima vota tocca a mia»: simpatia +6), oppure si accetta, e il caffè lo offre lui (il giocatore riceve la tazzina, simpatia +2).

## Lo scambio sicuro tra giocatori (v0.11.0, fase 16)

`/trapani vendi <giocatore> <euro>` (`Vendita`): chi vende tiene in mano la cosa e dice il prezzo; chi compra, entro sedici blocchi, vede la proposta con la cosa al passaggio del mouse e accetta con un clic su «[Compra]» entro un minuto. Al momento del sì si controlla che la stessa cosa, nella stessa quantità, sia ancora in mano a chi vende e che chi compra abbia il contante: allora i soldi passano (movimento «Scambio tra giocatori» per entrambi) e la cosa con loro; altrimenti non si muove niente.

## Chiavi e campanello (v0.11.0, fase 16)

Il padrone di una casa o di una bottega dà le chiavi a un altro giocatore con `/trapani casa chiavi <giocatore>` e le riprende con `/trapani casa riprendi <giocatore>` (`Ospiti`, salvate nel mondo per padrone, valgono anche quando il padrone non c'è). Chi ha le chiavi può costruire, rompere e usare nei lotti del padrone come lui. Chi non le ha non apre porte, botole e cancelli dei lotti di un altro giocatore: suona il campanello, si sente il suono alla porta e al padrone, se è in città, arriva sul telefono «X suona alla porta».

## La città protetta (v0.11.0, fase 16)

`CityGuard`: in città, in sopravvivenza, un giocatore rompe solo i blocchi messi da un giocatore (ogni blocco posato viene scritto nel suo chunk, e cancellato quando si rompe), quelli dei propri lotti o dei lotti di chi gli ha dato le chiavi, e quello che cresce (foglie, fiori, raccolti, germogli, erba). Il resto — mura, strade, palazzi, monumenti — resta come l'hanno fatto i dati: il gioco lo dice sopra la barra. Gli amministratori in creativa possono tutto. Si spegne con `gameplay.protectCity = false`.

## I dipendenti (v0.11.0, fase 16)

Chi possiede un'attività commerciale può parlare con un disoccupato della città (tra i 18 e i 60 anni, fuori dalle organizzazioni) e offrirgli il lavoro (`Dipendenti`): «Ti va di lavorare da me? Lo stipendio è € 25 al giorno, con il contratto». Da allora il dipendente sta al banco della bottega dal lunedì al sabato, dalle 9 alle 13 e dalle 16:30 alle 20; all'incasso giornaliero si aggiunge un quarto e si paga lo stipendio. Se i soldi non ci sono, il dipendente se ne va. Un dipendente per bottega, salvato nel mondo.

## La filiera del pane (v0.11.0, fase 16)

`Forno` (economy/shop) mette in fila la giornata del pane, uguale per tutti e senza nessun ticchettio in sottofondo:

- **Di notte** i fornai impastano dalle 3 (il loro orario c'era già); il pane esce dal forno alle **5**, e da quel momento la panetteria lo vende caldo a chi è già in piedi. Prima delle 5 il fornaio risponde che è ancora nel forno.
- **Alle 7** il fornaio più giovane di ogni panetteria porta le ceste al supermercato o al negozio di alimentari più vicino, entro 420 blocchi (`Garzoni`, un compito del `Programme`): cammina con la *cufina* del pane in mano (il nuovo accessorio fatto in Blockbench, `CUFINA_PANE`), la consegna e torna al forno per le 7:45. Negli alimentari il pane c'è **dalle 8**: prima, «non è ancora arrivata la cesta del pane».
- **La città compra il pane la mattina**: della dose del giorno, un terzo entro le 9, più di due terzi entro l'una, quasi tutto entro sera (`Forno.townBought`). Quello che resta per i giocatori è la scorta del negozio meno la parte già comprata dalla città (`ShopCatalog.available`), anche nelle vetrine: chi arriva tardi trova poco o niente, e il fornaio lo dice.
- **La domenica e nei giorni di festa** si sforna la metà.
- **La muddica**: il pane che la città non ha comprato ieri diventa la *muddica atturrata* di oggi, in panetteria (un pacchetto ogni due pagnotte rimaste) e in salumeria. Con busiate e aglio di Nubia, ai fornelli, si fa la **pasta ca' muddica** («il formaggio dei poveri»).
- **Il turno di notte del mestiere**: l'apprendista fornaio che comincia il turno a bottega prima delle 6 è pagato una volta e mezza e mette sul banco della panetteria dodici pagnotte in più per quel giorno.

Prove: `FornoTest` (forno, giro, città che compra, domenica, muddica), `GarzoniTest` (chi porta il pane e dove, sul censimento vero), `FilieraTest`, `VetrineTest`, `CucinaTest`.

