# Gli arredi si usano (v0.11.0)

Un clic su un arredo, in piedi e senza blocchi in mano, fa quello che farebbe la cosa vera. Accovacciati, o con un blocco in mano, l'arredo torna a essere solo un blocco. La feature è `usi`, l'ultima in ordine: un bancone vende, uno sportello apre l'app del Comune, una lavagna apre l'indagine. Scritto e provato senza il gioco; da guardare nel gioco alla prossima esecuzione dell'autotest (passi 131-142).

Ogni pezzo riceve il suo uso con `Usi.on(uso, "nome", "famiglia_*")`; un uso che non ha niente da rispondere lascia passare il clic a chi viene dopo (la sedia, il blocco). `UsiTest` controlla che ogni nome sia un blocco vero, che nessuno abbia due usi e che ogni frase sia scritta.

## Che cosa fa ogni cosa

| Arredo | Che cosa succede | Classe |
|---|---|---|
| Banconi, vetrine, scaffali di bottega, cassette, bancarelle | si apre il listino di chi vende lì, se è al suo posto | `Banconi` |
| Macchina del caffè, macinadosatore | il barista batte il filtro, soffia il vapore, porge la tazzina | `Banconi` |
| Bilancia, affettatrice | la battuta del bottegaio; l'affettatrice gira e si apre il listino | `Banconi` |
| Tavolo da gioco del circolo | ci si siede e si gioca a briscola o a scopa con chi è al tavolo | `Tavolino` |
| Biliardo | un socio prende la stecca: cinque birilli, ai 30 | `Biliardi` |
| Mafaradda | si incoccia il cùscusu | `Cucina` |
| Cuscusiera, fornelli di casa | il quaderno di cucina: che cosa serve, che cosa manca, sul fuoco | `Cucina` |
| Coperti apparecchiati | in trattoria il cameriere porta il piatto al tavolo; a casa si mangia | `Cucina` |
| Bacheca | fogli appesi: il programma della settimana, la classifica del circolo, gli avvisi del luogo | `Avvisi` |
| Pila di giornali, set del tavolino, menabò | la prima pagina della Gazzetta | `Avvisi` |
| Calendario, orologio | il giorno con gli onomastici; l'ora | `Avvisi` |
| Palina della fermata | le linee, dove vanno, fra quanti minuti | `Palina` |
| Eliminacode, sportello | si prende il numero, si aspetta, si passa: in Comune l'app Comune, in posta e in banca il conto | `Banchi` |
| Bancomat | prelievo e versamento | `Banchi` |
| Banco del piantone | si parla con l'agente: denunciare, fare rapporto, consegnarsi. In albergo, in biblioteca e in ambulatorio, con chi ci lavora | `Banchi` |
| Lavagna delle indagini | la bacheca dell'indagine in corso | `Banchi` |
| Banco e scaffali della farmacia | € 4,90 per cerotti e cura; a chi sta bene, un consiglio | `Banchi` |
| Poltrona del barbiere | forbici e pettegolezzi per nove secondi, € 15 | `Banchi` |
| Cestini, cassonetti, mastelli | si getta una cosa alla volta; nel colore sbagliato c'è sempre chi guarda | `Strada` |
| Vaso di basilico | due cime; ricresce in otto minuti. Se il vaso è della signora, la signora lo sa | `Strada` |
| Cassette postali | la posta di casa propria | `Strada` |
| Bitta | ormeggia la barca più vicina, o molla quelle legate; funziona anche il guinzaglio del gioco | `Strada` |
| Reti, paratoia delle saline | il pescatore racconta; la paratoia si alza e si cala | `Strada` |
| Lavandini, distributore dell'acqua, wc, sacco, cyclette, panca | si beve o si riempie una bottiglia; ci si allena | `Casa` |
| Fotocopiatrice, schedario, quadri, meridiana e altri ventidue | una riga | `Casa` |
| Lavagna di scuola | quattro righe da scrivere col gesso, che leggono tutti; chi le lascia vuote l'ha cancellata | `Lavagna` |
| Tenda di perline | si attraversa, e suona; un clic la lega da un lato | `TendaBlock` |
| Canna da pesca a riposo | quello che ne dice il pescatore; ogni tanto uno strappo | `Lenze` |
| Estintore a muro | se entro 14 blocchi brucia un cestino, lo spegne | `Prevenzione` |
| Banco del testimone | nel giorno della citazione si depone; negli altri dice quando | `civic/Deposizione` |
| Armadi, credenze, comò, dispensa, frigorifero, libreria, casse | contenitori da 27 posti, solo in casa propria | `Mobili` |
| Letti | di notte si dorme, nella controra si fa la pennichella | `Mobili` |

Di chi è la casa lo dice `Permesso`: propria (o costruita dai giocatori), di famiglia o di un amico (simpatia da 35 in su: si cucina, ma gli armadi no), degli altri.

## Le vetrine con la merce vera

Dietro il vetro dei negozi dove si compra c'è quello che è in vendita, con il prezzo. Il generatore mette lì la vetrina senza merce dipinta (`vetrina_strada_vera`) e scrive nel suo block entity di chi è: il riferimento del negozio, il tipo, il posto nella fila. Il client, quando la vede, chiede al server le scorte di quel negozio (`Merce.Chiede`, al massimo ventiquattro negozi al secondo, ognuno ogni trenta secondi); il server risponde solo a chi è entro 96 blocchi, e riavvisa tutti quelli vicini quando qualcuno compra.

- Due articoli per vetrina, uno per ripiano: le vetrine di un negozio mostrano a turno tutto il listino (`Scaffale`).
- Tre pezzi finché la scorta è piena, poi due, poi l'ultimo; finita la scorta, il cartellino dice «esaurito» fino al mattino dopo.
- Gli articoli si vedono da 40 blocchi, i cartellini da 9.
- Il cartellino del negoziante (fase 16): chi ha una bottega sua, entro 24 blocchi, scrive con `/trapani vetrina <testo>` un cartellino a penna, al più 40 lettere, che resta attaccato in alto sul vetro di tutte le vetrine della bottega e si legge da vicino; `/trapani vetrina` senza testo lo toglie. Si salva con il mondo; i nomi bloccati non si scrivono.
- `VetrineTest`: il mondo e l'economia hanno lo stesso elenco di chi vende; i ripiani seguono le scorte; ogni articolo trova una vetrina.

## La guantiera

Dodici euro in pasticceria, quattordici al bar. Con la guantiera in borsa, parlando con qualcuno compare «Le ho portato una guantiera di dolci»: dieci punti di simpatia (sei con un diffidente), cinque in più la domenica e nelle feste, cinque in più il giorno dell'onomastico; una volta al giorno per persona (`Guantiera`). Di domenica e nelle feste chi riceve offre il caffè.

## Il circolo

- **Briscola e scopa** (`usi/carte`, puro, provato da `CarteTest`): mazzo siciliano di quaranta carte disegnato da `tools/gen_carte.py`, un avversario che sbaglia secondo il carattere di chi lo muove.
- **Biliardo** (`usi/biliardo/Biliardo`, puro, provato da `BiliardoTest`): tavolo di 2,84 × 1,42 m, sponde, attrito, urti, cinque birilli. Si tira sulla gialla; i birilli che abbatte lei, o la rossa, sono di chi tira, quelli abbattuti dalla propria palla vanno all'altro. Il server gioca il tiro, il client lo rifà dagli stessi numeri.
- Si gioca per la gloria: nessuna posta. La classifica (`Classifica`, salvata con il mondo) sta sulla bacheca del circolo.

**Il torneo** (fase 15): il sabato dalle 16 alle 20.12 le partite di briscola ai tavoli del circolo contano. Quarti, semifinale, finale: chi perde è fuori fino a sabato, chi ne vince tre di fila porta a casa la coppa e il suo nome resta sulla bacheca, con gli ultimi cinque. Non si gioca niente (`TorneoCircolo`).

## Il cùscusu

1. La **semola** si compra negli alimentari. Nella mafaradda si tiene premuto e si gira, leggeri, per al massimo trenta secondi; tasto destro o spazio per l'acqua.
2. Contano il passo della mano (tra 0,55 e 1,75 giri al secondo) e quanto la semola è bagnata: troppo asciutta non fa cocci, troppo bagnata o di corsa fa grumi (`Incocciata`). Ne escono da zero a tre porzioni di cùscusu incocciato.
3. Il client scrive la mano, un byte ogni tick; il server rifà lo stesso lavoro da quegli appunti e consegna il risultato.
4. Nella **cuscusiera**, con un pesce per il brodo: due piatti.
5. In casa di un amico insegna la donna più anziana che c'è; in una trattoria, chi cucina: il cùscusu resta in cucina e a chi impara spetta un piatto, una volta al giorno.

## Il quaderno di cucina

`data/trapani_mafia/cucina/ricette.json`, una ricetta per riga:

```json
{"id": "busiate_pesto", "station": "fornelli", "seconds": 9, "needs": {"trapani_mafia:busiate": 1, "trapani_mafia:basilico": 1}, "gives": "trapani_mafia:busiate_pesto", "many": 1}
```

`station` è `fornelli` o `cuscusiera`; una voce di `needs` può ammettere più cose, separate da `|` (va bene qualunque pesce). Il racconto della ricetta è `trapani_mafia.cucina.<id>` nelle tre lingue. Tutto ciò che serve si compra in città (`CucinaTest`). Chi si allontana trova il piatto sul fuoco al ritorno.

## Le bacheche

I fogli di un luogo sono `trapani_mafia.avviso.<luogo>.<n>` (testo) e `….titolo`: strada, condominio, circolo, municipio, uffici, caserma, antiracket, bottega. Quanti sono lo dice `Avvisi.SHEETS`; cambiano ogni tre giorni. Il primo foglio è il programma dei prossimi sette giorni, preso da `Oggi` e dal calendario.

## Il bene confiscato cambia stanze

Vedi [CIVIC.md](CIVIC.md): quando il progetto apre, `Restituiti` (world/live) taglia e arreda di nuovo il piano terra per il suo uso, e `CasaComune` (civic) ci manda la gente del quartiere.

## Anteprime

`tools/gen_biliardo.py`, `gen_mafaradda.py`, `gen_quaderno.py` e `gen_avvisi.py` disegnano le schermate. Le stanze restituite si vedono senza il gioco con `TRAPANI_BENI="x,z,BIBLIOTECA;…"` davanti a `CityPreviewTest` (la colonna della porta), poi `tools/preview_citta.py <nome> 0 <quota>`; i posti a sedere escono in `build/anteprime-citta/bene_<x>_<z>.txt`.

## La bottega del corallaro e il retroincastro (v0.11.0, fase 11)

Nel centro storico, al piano terra di una casa senza attività sulla mappa, c'è la **Bottega del Corallo** (`OurPlaces`): un artigiano della città ci lavora dal lunedì al sabato, dalle 9:30 alle 13 e dalle 16:30 alle 19:30. Racconta il corallo di Trapani (i maestri corallari del Seicento, i capolavori al Museo Pepoli, il *retroincastro*, i banchi davanti a Trapani finiti da tempo), vende il **ramo di corallo** (€ 25) e la **lamina di rame dorato** (€ 10) e, a chi ha l'uno e l'altra, lascia provare il **retroincastro** al suo banco (`Bottega`, `RetroincastroScreen`).

Il minigioco: una lamina dorata con sette fori a fiore, ognuno della sua misura (la stessa per il client e per il server, dal seme del banco). Tenendo premuto il tasto sinistro (o lo spazio) si lima la perla di corallo; lasciando, la si prova nel foro da dietro: se è ancora troppo grande non entra e si continua a limare; se è troppo piccola balla e si perde, e se ne prende un'altra dal ramo (due di scorta). Alla fine il ciondolo di corallo esce **a regola d'arte** (tutte e sette le perle a pressione), **un bel lavoro**, **un po' storto ma tuo**, oppure, con troppe perle perse, niente (`Retroincastro`).

## La lista della spesa (v0.11.0, fase 16)

Ai fornelli, se per la ricetta scelta manca qualcosa, invece del solo «Manca qualcosa» arriva sul telefono la **lista della spesa** (`Cucina.cook`): ogni ingrediente mancante con la quantità e i primi due tipi di negozio che lo vendono (`ShopCatalog.sellersOf`), per esempio «2 × Semola (Panetteria, Supermercato) · 1 × Basilico (Fruttivendolo)».

## I mestieri a bottega (v0.11.0, fase 16)

Il **catalogo dei mestieri** sta in `data/trapani_mafia/mestieri/catalogo.json` (letto da `Mestieri`): per ogni mestiere il mastro (la professione dei residenti), i tre gradi, i turni per passare di grado, la paga di un turno per grado e l'attrezzo. Oggi: fornaio, pasticcere, barista, pescivendolo e corallaro.

A un mastro al lavoro si chiede «Mi prende a bottega, mastro?»: il giocatore diventa apprendista di quel mestiere (uno alla volta, scritto nel profilo come `mestiere:<id>:<turni>`) e riceve l'attrezzo n. 1 con il suo nome. Una volta al giorno, con il mastro al lavoro, «Sono qui per il turno di oggi» comincia il **turno**: due ore di gioco a meno di quattordici blocchi dalla bottega (allontanarsi oltre trenta lo perde). A fine turno la paga del grado (per esempio, per il fornaio, € 6, poi 10, poi 16) e il conto dei turni; alle soglie del catalogo il mastro annuisce e consegna l'attrezzo numerato successivo con il grado nuovo (garzone, lavorante, mastro).

Durante il turno, ogni gesto del mestiere — usare uno degli arredi elencati nel catalogo alla voce `gesti` (per il fornaio il banco e gli scaffali del pane, la madia, il forno; per il barista la macchina a leva, il macinadosatore, il bancone; per il pescivendolo il banco, le cassette, la bilancia…) a meno di quattordici blocchi dalla bottega — vale sei minuti di turno, al massimo uno ogni due secondi: chi lavora con le mani finisce prima.

## I sogni che si avverano (v0.11.0, fase 16)

Il sogno che un cittadino racconta (`dialogue.Sogni`) si può aiutare dove è nelle mani del giocatore (`usi.Sogni`): sette dei dodici. La laurea restando a Trapani: il giocatore paga libri e tasse (€ 150) e dopo quattro giorni il cittadino dice com'è andata. Il locale alla Marina: una mano per aprirlo (€ 400), aperto pulito dopo sei giorni. Il campetto del quartiere e il nipote lontano da certa gente: quando un bene confiscato è aperto per i ragazzi (scuola calcio, doposcuola, centro giovanile, palestra). La bottega senza dare niente a nessuno: quando il comitato antiracket ha almeno cinque botteghe. La vara con i nipoti: nella Settimana Santa. La memoria del quartiere: un libro scritto, in mano. Quando il sogno si avvera: +15 di simpatia, +2 di stima della città e un messaggio sul telefono; per gli altri sogni (la Granata in serie B, il figlio che torna dal Nord, la casa sul mare...) il cittadino è contento di essere ascoltato. Prove: `SogniTest`.

## Cibo di strada (v0.11.0, fase 16)

Arancina, pane cunzato e cannolo si mangiano camminando (`FoodFeature.walking`: 0,6 secondi invece della sosta di un pasto). Il cuoppo di panelle (`CuoppuItem`), venduto dalle friggitorie dalle 10:30 a € 2,50, ha sei panelle: ogni clic ne mangia una senza fermarsi (3 di fame), la barra dice quante ne restano e mentre si è in città ne torna una al minuto. Il cùscusu di pesce (`CuscusuItem`) mangiato vicino agli altri giocatori, entro otto blocchi, riempie anche il loro piatto e dà a tutti dieci secondi di rigenerazione. Le gelaterie d'estate hanno il caldo freddo (€ 4,50). L'icona e l'oggetto in mano di cuoppo e caldo freddo sono fatti da `tools/gen_item_textures.py` e `tools/gen_oggetti.py` (MCP di Blockbench). Prove: `ShopCatalogTest`.

## Il panellaro (v0.11.0, fase 16)

Sesto mestiere del catalogo (`data/trapani_mafia/mestieri/catalogo.json`): il panellaro si impara dal ristoratore al lavoro (garzone, friggitore, mastro panellaro; paga da € 5,50 a € 14,50 per turno; la ciotola numerata come attrezzo). I gesti sono la friggitrice delle panelle, il pentolone dell'impasto di ceci, la tavola di marmo dove l'impasto si rapprende e si taglia a quadri, e la vetrina della tavola calda. I tre arredi nuovi sono fatti da `tools/gen_friggitoria.py` nel MCP di Blockbench e stanno negli interni delle friggitorie (`Shops`, voce TAKEAWAY), contro il muro, con la tavola nelle botteghe più grandi.

## Il mastro d'ascia e il retaio (25 dicembre 2026, fase 16)

Due mestieri che si imparano in banchina, non in bottega: `Mestieri.di` guarda chi si ha davanti e che cosa sta facendo a quell'ora.

- **Mastro d'ascia** (garzone, carpentiere di scalo, mastro d'ascia; paga € 7, 13 e 23): si chiede al vecchio dello **scalo** (`personaggi/vita/Scalo`) quando è al banco, dalle 8 alle 12:30 e dalle 15:12 alle 18:30, non la domenica né con la pioggia. I gesti: il gozzo, il banco, la catasta di tavole, la pentola della pece. Da lui si ordina anche un gozzo proprio: vedi [TERRA.md](TERRA.md).
- **Retaio** (garzone, rammendatore, mastro retaio; paga € 5,50, 9,50 e 15): si chiede a un pescatore che rammenda (`Reti`). I gesti: il mucchio di reti e quelle stese ad asciugare.

I pezzi (`tools/gen_scalo.py` per le scatole, `tools/gen_facce.py` per quello che si vede da vicino): gozzo con le ordinate, con il fasciame, dipinto; banco, pentola della pece, catasta di tavole, reti stese. Prove: `VitaTest.theBoatOnTheStocks`, `MestieriTest`.

## Il camerino, la lavagnetta, il distributore (v0.11.0, fase 22)

Le botteghe di quartiere, le serrande che si alzano, la sera e la notte sono in [COMMERCIO.md](COMMERCIO.md).

- **Camerino e specchio da terra** (`Prova`, `CamerinoScreen`): ci si vede addosso i capi del negozio, si gira la figura trascinando, si paga e si indossa subito.
- **Lavagnetta** (`Avvisi.blackboard`): un clic dice il nome del negozio, l'orario di oggi, perché è chiuso, lo sconto dei saldi.
- **Distributore automatico** (`Distributore`, `DistributoreScreen`): nove molle, prezzi un po' più alti del negozio, aperto sempre.
