# Studio: orari, botteghe, abiti e mestieri del commercio [CO]

Studio del 20 dicembre 2026 per «Trapani Mafia». Argomento: quando si apre e si chiude a Trapani, che cosa è aperto la mattina e la sera, i negozi di vestiti e quelli specializzati, come comprano i cittadini, la vita del bottegaio, gli affitti, i negozi che chiudono e aprono negli anni, e come il giocatore può gestire ciascuna di queste attività. Le dinamiche si aggiungono dopo le fasi 0-18 e non sostituiscono nulla.

Convenzioni: **[n]** = numero della fonte in fondo. «da verificare» = non confermato da una fonte affidabile. I nomi di negozi e prodotti negli esempi sono inventati.

---

## 1. Scopo e confini

**Scopo.** Far sì che il tempo della città si veda nelle serrande: che a Trapani alle 6 apra il bar e alle 13 si abbassi mezza via, che la farmacia di turno abbia la croce accesa di notte, che il sarto prenda le misure e consegni dopo tre giorni, che il bottegaio segni sul quaderno chi non ha ancora pagato. E far sì che il giocatore possa fare ogni mestiere del commercio, non solo comprare.

**Dentro.** Orari e calendari; mattina, controra, sera e notte; abbigliamento in tutte le sue forme, saldi, camerino, abiti sul corpo del giocatore e dei cittadini; botteghe specializzate; comportamento dei clienti; vita e gestione del bottegaio; affitti commerciali; ciclo di vita dei negozi nel tempo; controlli e regole.

**Fuori (altri studi o regole del progetto).** Armi, droghe, caserme, ospedale, pompieri e le altre richieste dello stesso giorno hanno i loro studi. Qui non si trattano: il pizzo e la busta (già nelle fasi 5 e 10), i prestiti a usura (c'è il Fondo antiusura), il gioco d'azzardo, i marchi veri. Il lotto, le scommesse e le slot non compaiono.

**Regole di contenuto applicate.** Nessun marchio: i negozi del gioco hanno nomi inventati e prodotti generici, anche quando la città vera ha le catene. Nessuna attività reale in storie di crimine. Persone sempre inventate. Le istituzioni (Comune, ASP, Polizia Locale, Capitaneria) mantengono il nome vero.

---

## 2. Cosa c'è già nella mod

Dalla [ROADMAP.md](../ROADMAP.md), da [ECONOMY.md](../ECONOMY.md) e da [USI.md](../USI.md):

- **Insegne** con i nomi reali dei negozi e **HUD del luogo** che dice «aperto o chiuso» (fase 1, orientarsi).
- **Catalogo per tipo di attività** (`ShopCatalog`): bar, pasticcerie, gelaterie, panifici, ristoranti, friggitorie, pescherie, alimentari, fruttivendoli, mercati, e dalla v0.11.0 anche abiti, scarpe, ferramenta, regali, fiori, libri, edicole, tabaccai, macellai, enoteche, farmacia (€ 4,90), barba e capelli (€ 15), albergo. **Scorte reali** per negozio, incasso, vetrine con la merce vera e i prezzi, acquisto con un clic sul bancone.
- **Cibo a orario**: brioche e cornetti 6-12:30, arancine dalle 10:30, rianata dalle 16:30; il bar delle stagioni; chi paga il caffè.
- **Mercato del giovedì**, delle feste e di Natale (banchi con cassa e scorte proprie); Stragusto e la fiera di maggio.
- **Attività commerciali acquistabili** (da € 9.000 a € 25.000, incasso base € 50-140 al giorno più il 30% delle vendite ai giocatori) e **dipendenti NPC** (€ 25 al giorno, incassi +25%). Mestieri a bottega con il mastro (fornaio, pasticcere, barista, pescivendolo, corallaro) in tre gradi.
- **Case in affitto e mutui**, sfratto, Fondo antiusura, chiavi di case e botteghe.
- **Arredi**: saracinesca apribile (E-26), tenda da sole, croce della farmacia, bancone, vetrina dei dolci, scaffale della ferramenta; la saracinesca è prevista con orari dei negozi, ma solo come proprietà del blocco.
- **Ritmi della giornata** del censimento (fornai alle 3, bar alle 6, controra 13-16:30, passeggiata 18-21), la controra con il calore d'estate, il tramonto sulle Mura, la **movida analcolica della Marina** il venerdì e il sabato, **voci di quartiere**, **parola data** ai vicini.
- **Reati con testimoni**, multe e giustizia (il borseggio c'è).
- Fase 9 e Fase 14: botteghe con la merce del loro mestiere in vetrina, interni e arredi.

**Manca** (e questo studio lo propone): una tabella di orari per ogni tipo di bottega con pausa, riposo settimanale, stagione e festivi; la saracinesca che segue davvero l'orologio; le farmacie di turno; la sera e la notte come luoghi di commercio; i saldi e il camerino; i vestiti che cambiano l'aspetto del giocatore e dei cittadini; quasi tutte le botteghe specializzate; la contrattazione; il conto segnato; la gestione attiva dell'attività; gli affitti commerciali e l'andirivieni dei negozi negli anni.

---

## 3. La realtà

**Orari e regole**

1. Dal 1° gennaio 2012 gli orari e i giorni di apertura dei negozi sono liberalizzati in tutta Italia (art. 31 del D.L. 201/2011): nessun obbligo di chiusura domenicale, festiva o di mezza giornata; la Corte costituzionale ha respinto i ricorsi delle Regioni (sentenza 299/2012) [4][5]. Quindi le chiusure di Trapani sono **scelte e usanze** dei negozianti, non obblighi: è questo che rende interessante simularle (ogni bottega ha il suo orario).
2. Le festività nazionali sono quelle della legge 260/1949: Capodanno, Epifania, Pasqua e lunedì dell'Angelo, 25 aprile, 1° maggio, 2 giugno, 15 agosto, 1° novembre, 8 dicembre, Natale, Santo Stefano; dal 2026 anche il 4 ottobre (San Francesco, legge 151/2025), che nel 2026 cade di domenica [22]. Il patrono Sant'Alberto (7 agosto) è una festa locale: lo status di giorno festivo per i negozi è da verificare con il Comune.
3. Ritmo tradizionale (dal nostro studio [CULTURA_SICILIANA](CULTURA_SICILIANA.md) §6): fornai al lavoro alle 3, bar e colazione 6-10, negozi e uffici 9-13, controra 13-16:30, negozi riaperti 16:30-20, passeggiata 18-21, cena 20:30-22. In città la controra è meno diffusa di un tempo e non tutti si fermano più dopo pranzo; nei paesi resiste [21]. Gli orari esatti di singole botteghe sono **da verificare**: non esiste una fonte ufficiale unica.
4. A Trapani non risulta un'ordinanza comunale sugli orari generali dei negozi; le ordinanze trovate riguardano alcol, musica, fuochi d'artificio e orari dei cimiteri [19]. La normativa sui negozi è quindi quella nazionale.
5. Vendite in saldo in Sicilia, biennio 2026-2027 (decreto assessoriale 2763 del 14 ottobre 2025): **saldi invernali 2027 dal 5 gennaio al 15 marzo**; estate 2026 dal 4 luglio al 15 settembre; **estate 2027 dal 3 luglio al 15 settembre** (le date 2027 sono riportate dalla stampa, il testo ufficiale è stato letto solo in parte) [1][2]. Le vendite promozionali fuori dai saldi sono possibili, con durata massima di 21 giorni per promozione secondo la legge regionale (riportato dalla stampa, da verificare) [2].
6. Il prezzo scontato va confrontato con il **prezzo più basso applicato nei 30 giorni precedenti** (direttiva UE 2019/2161); il cambio della merce acquistata in negozio è a discrezione del negoziante, salvo difetto; la garanzia legale di due anni vale anche per i saldi [2].
7. I negozi automatici aperti 24 ore su 24 sono in crescita; i TAR hanno annullato la gran parte (81% in un'analisi) delle ordinanze comunali restrittive [13]. I medicinali non possono essere venduti dai distributori automatici (nota del Ministero della Salute del 2019, da riverificare) [14].
8. Farmacie: a Trapani ce ne sono circa 23 in elenco; i turni di notte, festivi e di pausa sono decisi dall'ASP e dall'Ordine dei farmacisti, esposti su un cartello alla porta; di notte si serve da una finestrella o dal campanello, con un supplemento facoltativo per i farmaci non urgenti (regola generale italiana, da verificare per Trapani) [12][23].
9. Il mercato settimanale del giovedì è in piazzale Ilio dal 1993 (delibera consiliare 172); nel 2026 il Comune ha avviato lo spostamento temporaneo a Fontanelle Sud, perché l'area diventa parcheggio di interscambio del BRT; i posteggi si assegnano per sorteggio al SUAP; gli ambulanti hanno raccolto firme per restare [6][7]. Orari e numero dei banchi: da verificare.
10. Musica e movida: Trapani non ha mai avuto un piano acustico; nel gennaio 2026 il TAR ha ordinato al Comune di provvedere entro 180 giorni; a giugno 2026 la Giunta ha presentato una bozza e i commercianti serali hanno protestato minacciando la chiusura; le regole attuali sulla musica nel centro vengono da ordinanze (una ferma la musica dopo l'una di notte; l'ordinanza 23/2024 fissa limiti di orario per musica dal vivo e diffusa: dettagli da verificare) [10][11][19].

**Il commercio nel tempo**

11. Il centro storico di Trapani aveva 432 esercizi commerciali nel 2008 e circa 360 in un'analisi successiva, mentre le zone fuori dal centro sono passate da 660 a 513 (dato di stampa, da verificare) [8]. In Sicilia l'analisi di Confcommercio parla di una perdita fino al 37% delle imprese del commercio in alcune città (periodo e campione da verificare) [18]. Un altro rapporto indica invece una crescita (+7,8%) dei negozi di vicinato a Trapani: i dati si contraddicono, forse per ambiti diversi [8].
12. Nel 2024 il calo delle vendite al dettaglio, secondo la Camera di Commercio di Trapani, ha colpito soprattutto i negozi specializzati [17].
13. A luglio 2026 la Giunta ha avviato in forma sperimentale la costituzione del **Distretto Urbano del Commercio** per il centro (vie Fardella, Piersanti Mattarella e Conte Agostino Pepoli tra quelle indicate); il tema è intrecciato con la polemica sul BRT e con lo scontro tra residenti e locali [9].
14. Affitti commerciali (annunci, non medie): su via Fardella locali da circa 60-75 m² a 700-800 € al mese (10-13 €/m²), un locale di 177 m² su Corso Vittorio Emanuele a 2.100 € (circa 12 €/m²); i dati ufficiali OMI per i negozi non sono stati trovati: **da verificare** [15].

**Mestieri e luoghi**

15. Trapani è stata per secoli una capitale del corallo: via dei Corallai ricorda la tradizione; nel tardo Seicento si contavano più di 40 botteghe; il Museo Pepoli conserva una delle collezioni di corallo lavorato più importanti; il liceo artistico ha un indirizzo di Design del corallo; restano pochi maestri [16].
16. D'estate la costa ha lidi con serate a tema (Marausa, Casa Santa, Pizzolungo): per esempio un lido aperto tutti i giorni in stagione, uno che «vive» il giovedì, un altro con la festa della domenica pomeriggio; un locale da ballo attivo d'inverno; tutto da verificare per il 2026 [20].

---

## 4. Le dinamiche proposte

Ogni scheda ha: **Vede e fa** (il giocatore) · **La città** (chi, quando, dove, numeri) · **Regole e dati** · **Prova senza il gioco** · **Grafica e suoni** · **Si appoggia a**. Ordine: dalla più costruibile e utile alla più ambiziosa. Convenzioni di prova: classi pure di piano (`...Plan`) con JUnit, anteprime disegnate senza il gioco; modelli in Blockbench, texture in Python, suoni sintetizzati da zero.

### A. Il motore degli orari

**[CO-1] Tabella degli orari per tipo di bottega.**
*Vede e fa:* ogni bottega ha il suo orario vero: la saracinesca sale e scende, l'HUD dice «apre alle 16:30», la porta chiusa non si apre e il commerciante non vende.
*La città:* tabella per tipo, valida per l'intero comune, con variazione per bottega scelta dal seme del suo riferimento OSM (così due bar vicini non aprono alla stessa ora). Esempi di partenza, tutti **da verificare** in quanto usanza: panificio 4:30-13:30 e 17-20 (riposo la domenica pomeriggio); bar 5:30-21 (estate fino a mezzanotte); pasticceria 6:30-13 e 16-20:30, la domenica solo il mattino; pescheria 7-13:30, chiusa la domenica e il lunedì; alimentari e fruttivendolo 8-13:30 e 17-20:30; abbigliamento 9:30-13 e 16:30-20:30; ferramenta 8-13 e 16-19:30; barbiere e parrucchiere 9-13 e 16-20, riposo il lunedì; tabaccheria 7:30-13 e 16-20; edicola 6-13 e 16-19:30; supermercato di periferia 8:30-21, domenica 9-20.
*Regole e dati:* `OpeningPlan` con segmenti orari, giorno di riposo, mesi di stagione, deroghe per festivi; file `data/trapani_mafia/orari/tipi.json`. L'orario è un dato del tipo, non del codice. Il gioco usa già l'ora del giorno e il giorno del ciclo.
*Prova senza il gioco:* `OpeningPlanTest` (a mezzanotte tutto chiuso tranne la farmacia di turno; ogni tipo ha almeno un'apertura al giorno; nessun segmento si sovrappone); anteprima: grafico a barre delle 24 ore per tipo in PNG.
*Grafica e suoni:* modello della saracinesca a tre stati (chiusa, mezza, aperta) già prevista in E-26; rumore metallico della saracinesca sintetizzato (rumore filtrato con picco e coda), diverso per bar (leggera) e per bottega (pesante).
*Si appoggia a:* arredi (E-26), world (POI/OSM), core (orologio), economy, residents (turno del commerciante).

**[CO-2] Il cartello sulla porta.**
*Vede e fa:* sulla porta un cartello leggibile con gli orari, e a volte «torno subito», «chiuso per ferie fino al 25», «chiuso per lutto», «chiuso per Sant'Alberto». Leggere il cartello è un gesto che non costa nulla.
*La città:* ogni bottega ha a stagione 1-2 chiusure straordinarie (ferie, malattia, funerale di un parente) di 2-15 giorni; ad agosto il 25-35% dei negozi del centro chiude la seconda quindicina (percentuale da tarare, da verificare).
*Regole e dati:* `ShopClosurePlan` generato con il seme della bottega e l'anno; il testo del cartello è una chiave di lingua con tre varianti in siciliano e italiano.
*Prova:* test di determinismo e di non sovrapposizione con le feste; anteprima della vetrina con cartello.
*Grafica e suoni:* modello del cartello (carta appesa al vetro, 3 varianti), texture scritta a mano disegnata in Python.
*Si appoggia a:* arredi (insegne), dialogue, events, civic (lutto).

**[CO-3] La controra delle botteghe.**
*Vede e fa:* tra le 13 e le 16:30 molte serrande si abbassano; chi va a comprare trova la strada vuota, le persiane socchiuse, il bar aperto con quattro pensionati, la farmacia aperta, i supermercati aperti. Chi insiste e bussa al retro, se ha simpatia sufficiente, viene servito «per questa volta».
*La città:* il 70% dei negozi del centro storico si ferma, il 25% nei quartieri nuovi, 0% nei grandi negozi di periferia [3, 21]; con lo scirocco o sopra i 35 °C la pausa si allunga di mezz'ora e anche i bar riducono la clientela.
*Regole e dati:* parametro `controra.share` per quartiere in `quartieri.json`; eccezioni per tipo (farmacia, bar, alimentari di periferia).
*Prova:* `ControraTest` (la quota di chiusi alle 14 è nel range; con scirocco sale); anteprima: mappa dei negozi aperti alle 14 in colore.
*Grafica e suoni:* la strada quasi vuota senza modelli nuovi; il suono della cicala e del televisore da una finestra, sintetizzati.
*Si appoggia a:* residents (routine), world (quartieri), calore (v0.11.0), arredi (persiane).

**[CO-4] La città all'alba.**
*Vede e fa:* tra le 3 e le 7 il giocatore vede il forno con la luce accesa, il furgone del pane, il barista che alza la serranda, l'edicolante che apre i giornali, i pescherecci che escono; può comprare un cornetto caldo prima di chiunque altro.
*La città:* alle 3 i fornai (3-6 per forno); 4:30 le pasticcerie con il laboratorio; 5:30 i bar; 6:00 le edicole; 6:30 il mercato ortofrutticolo e i banchi di pesce [CULTURA §6]. I clienti dell'alba sono lavoratori dei turni, pescatori, e giovani che escono dalla serata.
*Regole e dati:* `DawnPlan`: fasce di apertura che iniziano prima della luce; prezzo del pane caldo uguale al normale, ma consegna pronta; scorte «calde» che decadono dopo due ore.
*Prova:* test che alle 4 siano aperti solo i tipi previsti; anteprima della vetrina del forno di notte.
*Grafica e suoni:* lampada gialla a muro del forno, vapore (particelle) dal camino; suono della porta del forno e della pala, sintetizzato.
*Si appoggia a:* food, residents, world (luce), economy.

**[CO-5] Il forno di notte e le sfogliatelle calde.**
*Vede e fa:* dopo la mezzanotte, uno sportello sul retro del forno dove si bussa e si compra pane appena sfornato e una teglia di dolci caldi. Il giocatore può fare il turno di notte come apprendista.
*La città:* tre forni per il centro e uno per i quartieri nuovi hanno lo sportello; i clienti sono i ragazzi che escono dai locali, i tassisti, le infermiere (sulla linea di [CO-8]).
*Regole e dati:* `NightBakeryPlan`: dalle 23:30 alle 5 lo sportello; l'apprendistato si ferma a due notti a settimana; la prima volta richiede il grado 1 del fornaio. L'esistenza di forni con sportello notturno in città è **da verificare**: la voce resta come usanza plausibile e si può spegnere.
*Prova:* test sulla fascia oraria; anteprima dello sportello.
*Grafica e suoni:* modello dello sportello con tendina di plastica a strisce; suono del campanello a molla.
*Si appoggia a:* usi (mestieri a bottega), food, vehicles (taxi).

**[CO-6] Domenica e festivi.**
*Vede e fa:* la domenica mattina la città compra i dolci per il pranzo (cassate, cannoli) e tra le 10 e le 13 la pasticceria ha la fila sul marciapiede; nel pomeriggio quasi tutto è chiuso tranne bar, gelaterie e il centro commerciale di periferia. A Natale e Capodanno chiuso; il lunedì dopo Pasqua aperto solo per chi vende da mangiare.
*La città:* il giorno della settimana è già nel ciclo del gioco; ogni tipo ha il suo comportamento (la tabella di [CO-1]); i festivi sono quelli del punto 2 della sezione 3, più le feste locali.
*Regole e dati:* `HolidayCalendar` con i giorni nazionali e quelli del gioco (Sant'Alberto, la Settimana Santa); un file di eccezioni per bottega.
*Prova:* `HolidayCalendarTest` con le date del 2026 e 2027 (Pasqua 2027: 28 marzo).
*Grafica e suoni:* la fila davanti alla pasticceria è una scena di personaggi in coda, nessun modello nuovo; campane.
*Si appoggia a:* events (festa), residents, food, civic.

**[CO-7] Estate e inverno.**
*Vede e fa:* da giugno a settembre le gelaterie e i bar restano aperti fino alle 24-1, i lidi fino a sera, i negozi di abiti riaprono più tardi (17-21); d'inverno le serrande calano alle 20 e i lidi sono chiusi, le sedie della Marina impilate.
*La città:* due tabelle (stagione estiva dal 15 giugno al 15 settembre, come per gli autobus; invernale il resto) sovrapposte a quella di [CO-1]; il caldo di luglio sposta la gente dopo le 19.
*Regole e dati:* `SeasonalHours` con un fattore per tipo; lo stesso interruttore regola i lidi di [CO-16].
*Prova:* test di coerenza con la stagione degli autobus (stessa data di cambio).
*Grafica e suoni:* sedie e tavolini che compaiono sui marciapiedi in estate (arredo già esistente); suono del lungomare.
*Si appoggia a:* vehicles (cambio d'orario degli autobus), arredi (sedie), world.

**[CO-8] Le farmacie di turno.**
*Vede e fa:* di sera il giocatore cerca una farmacia: ne trova una sola aperta, con la croce verde accesa e il cartello dei turni sulle altre porte; di notte suona il campanello e parla attraverso la finestrella. L'app del telefono dà la farmacia di turno.
*La città:* 23 farmacie in elenco [12]; a turno una o due coprono la notte e i festivi (turnazione settimanale); paga un supplemento facoltativo di € 1-3 per i medicinali non urgenti (da verificare) [23]. I farmacisti sono persone inventate.
*Regole e dati:* `DutyRotaPlan`: rotazione deterministica sul numero della settimana; il catalogo notturno è ridotto ai medicinali comuni; niente prescrizioni senza ricetta (si rimanda al medico).
*Prova:* test della rotazione (ogni farmacia ha lo stesso numero di turni in 12 settimane); anteprima del cartello.
*Grafica e suoni:* modello del cartello dei turni, croce luminosa (E-30 già prevista), finestrella; suono del campanello e dello scatto del cassetto.
*Si appoggia a:* phone (nuova app «Farmacia di turno»), world (POI), economy, dialogue.

**[CO-9] Il negozio automatico h24 e i distributori.**
*Vede e fa:* una stanza con scaffali e un lettore: si entra con la carta, si prende, si paga all'uscita; fuori, un distributore di bevande e snack. Utile alle 3 di notte.
*La città:* due-tre in tutta la città, nei quartieri nuovi e vicino alla stazione; l'unico negozio senza commesso; sicuro, ma con la videosorveglianza [13]. Niente farmaci [14]; niente alcol dopo una certa ora (regola del gioco).
*Regole e dati:* `SelfServiceShopPlan`: catalogo di base dei prodotti, prezzo +15% sul normale; il furto è un reato con ripresa e il giocatore riceve la multa dopo un giorno.
*Prova:* test del catalogo senza farmaci e senza alcol; anteprima dell'interno.
*Grafica e suoni:* modello della porta con lettore, scaffali, il distributore; il bip del lettore sintetizzato.
*Si appoggia a:* economy (carta), justice (ripresa), arredi.

**[CO-10] Edicole e chioschi.**
*Vede e fa:* all'alba la pila dei giornali (quotidiano locale inventato, la Gazzetta della Falce), figurine, schede telefoniche, biglietti dell'autobus; l'edicolante commenta le notizie.
*La città:* edicole in 6-8 punti (da dati OSM); chiosco fisso sul lungomare d'estate; l'edicolante è una fonte di voci di quartiere.
*Regole e dati:* `NewsstandPlan`: le notizie del giorno sono le stesse del telefono; vendita a prezzo fisso; una copia al giorno per giocatore dà una voce nuova.
*Prova:* test sul legame con le notizie della Gazzetta.
*Grafica e suoni:* modello del chiosco, giornali sul banco; fruscio di fogli.
*Si appoggia a:* phone (notizie), residents (voci), arredi, economy.

**[CO-11] La sera nelle vie del commercio.**
*Vede e fa:* tra le 17 e le 21 si riaccendono Corso Vittorio Emanuele e via Fardella: vetrine illuminate, saracinesche che si rialzano, gente con le buste, ragazzi sulle panchine; alle 21 le luci dei negozi si spengono una dopo l'altra.
*La città:* il 60% dei passanti serali è tra 17 e 20; il numero dei passanti sale il venerdì e il sabato, e nel periodo natalizio (luminarie).
*Regole e dati:* `EveningStreetPlan`: densità di cittadini per fascia e giorno; le luci seguono lo stesso orario di [CO-1].
*Prova:* anteprima: carta della densità serale; test sulla somma dei cittadini (non superare il tetto).
*Grafica e suoni:* luce delle vetrine (blocchi luminosi già esistenti), voci in lontananza.
*Si appoggia a:* residents (passeggiata), world (luci), arredi.

### B. La sera, la notte, il lungomare

**[CO-12] La Marina di notte.**
*Vede e fa:* dopo le 22, bar all'aperto, gelaterie, chioschi con panini e granite, la gente seduta sul muretto, a volte musica da un locale; a mezzanotte un po' alla volta se ne vanno.
*La città:* si estende la movida analcolica già in gioco: il fine settimana ci sono fino a 60 giovani tra Lungomare Dante Alighieri e via Torrearsa, e il giovedì un po' meno; gli orari della musica si fermano all'1 [10][19].
*Regole e dati:* `MarinaNightPlan` con locali, fascia della musica e soglia di rumore; l'1:00 ferma la musica del locale.
*Prova:* anteprima: pianta dei locali con i raggi sonori; test sulla soglia.
*Grafica e suoni:* tavolini, lampadine a festone, musica sintetizzata a basso volume con filtro a distanza.
*Si appoggia a:* residents, world, dialogue, civic.

**[CO-13] Il piano acustico e il comitato dei residenti.**
*Vede e fa:* un conflitto vero e rispettoso: i residenti del centro vogliono dormire, i locali vogliono lavorare. Il giocatore può fare il mediatore, il gestore di un locale che deve rispettare l'orario, o l'impiegato che prepara il regolamento.
*La città:* ogni estate si vota un regolamento; la Polizia Locale misura il rumore; il commerciante che sfora riceve un avviso, poi una multa, poi la chiusura di tre giorni [10][11].
*Regole e dati:* `NoiseRegulationPlan` con tre livelli di sanzione e un indice di tensione per via; i valori sono invenzioni di gioco (i veri limiti in decibel non si usano: da verificare).
*Prova:* test sulle soglie e sulla progressione delle sanzioni.
*Grafica e suoni:* misuratore di rumore (oggetto in mano alla Polizia Locale); lenzuolo dei residenti; la protesta con la pentola battuta, sintetizzata.
*Si appoggia a:* civic, justice (Polizia Locale), events, dialogue.

**[CO-14] Le gelaterie e la granita dopo cena.**
*Vede e fa:* fino a mezzanotte d'estate, coda alla gelateria, coni e brioche con la granita; il giocatore può fare il turno in laboratorio.
*La città:* in agosto 400-500 coni a sera per una gelateria buona; la fila tra le 21:30 e le 23.
*Regole e dati:* `IceCreamQueuePlan` con la coda come fila di NPC e un tempo di servizio di 25-40 secondi per cliente; il gusto del giorno varia.
*Prova:* test della simulazione di coda (tempo medio, nessun blocco).
*Grafica e suoni:* modello del bancone gelati con vaschette, cono di wafer, il suono della spatola.
*Si appoggia a:* food (granita), residents, usi.

**[CO-15] Locali serali del centro.**
*Vede e fa:* pub, enoteche con degustazioni, birrerie, trattorie con il tavolo fuori; il giocatore può prenotare, bere moderatamente, ascoltare una band.
*La città:* aprono dalle 18:30, chiudono tra l'1 e le 2 il fine settimana; i minorenni non sono serviti con alcol (regola del gioco e della legge); a fine serata la Polizia Locale controlla il rumore [10].
*Regole e dati:* `EveningVenuePlan` con capienza, prenotazioni (c'è il sistema dei tavoli), serata a tema.
*Prova:* test sulla capienza e sul controllo dell'età.
*Grafica e suoni:* sgabelli, banco con spillatrice, lavagna del menu; musica dal vivo sintetizzata da zero.
*Si appoggia a:* food, usi (prenotazioni), residents.

**[CO-16] Lidi e beach club d'estate.**
*Vede e fa:* da giugno a settembre i lidi della costa (Marausa, Pizzolungo, Casa Santa) aprono con ombrelloni, bar e serate; la domenica pomeriggio una festa sulla sabbia; il giocatore può affittare un ombrellone o lavorare al bar [20].
*La città:* stagione 1° giugno-15 settembre (da verificare); ogni lido un nome inventato; il traffico serale verso la costa; dopo mezzanotte si chiude.
*Regole e dati:* `BeachClubPlan` con serate per giorno; tariffa dell'ombrellone € 8-20 al giorno.
*Prova:* test della stagione; anteprima del lido.
*Grafica e suoni:* ombrelloni, lettini, bancone a canne; musica sintetizzata e onde.
*Si appoggia a:* world (costa), vehicles (strada verso la costa), economy.

**[CO-17] La discoteca e la serata.**
*Vede e fa:* una sala con luci e musica per ballare; ingresso a pagamento, guardaroba; il giocatore entra con gli amici o fa il barista.
*La città:* una o due sale lungo la costa in estate e una al chiuso d'inverno [20]; la clientela è tra i 18 e i 35 anni (la modalità scuola le spegne).
*Regole e dati:* `NightclubPlan` con ingresso € 10-15, controllo dell'età, pulizia alle 5.
*Prova:* test dell'età; anteprima dell'interno.
*Grafica e suoni:* luci a ritmo (animazione), musica elettronica sintetizzata con kick e basso.
*Si appoggia a:* phone (musica), residents, justice (controlli).

### C. I negozi di vestiti

**[CO-18] Il catalogo dell'abbigliamento e delle sue botteghe.**
*Vede e fa:* si entra in negozi di tipo diverso: uomo, donna, bambini, intimo, sportivo, cerimonia e sposa, pelletteria e borse, scarpe, merceria, outlet. Ognuno ha scaffali propri e un commesso che consiglia.
*La città:* 25-35 negozi tra centro e periferia, ciascuno con nome inventato («Moda Tramontana», «Calzature Levante»), prezzi diversi (€ 15 una maglietta di bancarella, € 45 di bottega, € 120 di boutique).
*Regole e dati:* `ClothingShopCatalog` con categorie, taglie (XS-XXL, numeri per le scarpe), stagione, ceto del prodotto.
*Prova:* test di coerenza (ogni capo ha taglia, stagione, prezzo); anteprima del catalogo in tabella.
*Grafica e suoni:* appendiabiti, manichino, scaffale scarpe, tavolo piegati; fruscio di grucce.
*Si appoggia a:* economy (ShopCatalog), arredi, personaggi, residents.

**[CO-19] Il camerino e la prova.**
*Vede e fa:* si prende un capo, si entra nel camerino con la tenda, lo specchio mostra il giocatore con il capo; si può cambiare taglia, rifiutare, comprare.
*La città:* il commesso chiede «Come va? Le sta bene?» e a volte consiglia un'altra taglia; con troppe prove senza comprare, il commesso si innervosisce (limite di dieci).
*Regole e dati:* `FittingPlan`: stato della prova (non compra, non esce); capi indossati nel camerino non si portano via; lo specchio è un oggetto che mostra una vista di prova.
*Prova:* test sulla macchina a stati (entra, prova, esce, paga); anteprima del camerino.
*Grafica e suoni:* modello della tenda, dello specchio a figura intera, della panca; il suono della tenda.
*Si appoggia a:* personaggi (skin), arredi, economy, dialogue.

**[CO-20] I vestiti sul corpo: giocatore e cittadini.**
*Vede e fa:* quello che si compra si indossa: cappotto, camicia, cravatta, scarpe, cappello, borsa; il giocatore ha un guardaroba e un'app per le combinazioni.
*La città:* i cittadini si vestono per stagione, età, mestiere e festa: giacca per l'impiegato, tuta per l'operaio, vestito buono la domenica, nero ai funerali, costume ai lidi; i vestiti cambiano con il tempo e anche con lo scirocco.
*Regole e dati:* `WardrobePlan` con strati (testa, busto, gambe, piedi, accessorio), generatore deterministico per cittadino; il costo del guardaroba influenza la reputazione sociale (piccolo effetto, mai sul portafoglio).
*Prova:* test di determinismo e di coerenza (nessun costume d'inverno); anteprima: griglia di 24 cittadini con vestiti.
*Grafica e suoni:* texture dei vestiti disegnate in Python a strati sulla pelle del personaggio; nessun marchio, nessuna scritta di marchio.
*Si appoggia a:* personaggi, residents, events, economy.

**[CO-21] I saldi.**
*Vede e fa:* il 5 gennaio e il 3 luglio la strada si riempie di cartelli «SALDI -30%», di code alle 9, di cesti; il giocatore compra, o a sua volta mette in saldo il proprio negozio [1][2].
*La città:* inverno dal 5 gennaio al 15 marzo 2027; estate dal 3 luglio al 15 settembre 2027 (4 luglio nel 2026); sconti scalati: 20-30% all'inizio, 40-50% a febbraio e agosto, 60% a fine saldi; nei 30 giorni prima i prezzi sono quelli di listino [2]. Fuori dai saldi, promozioni di 21 giorni al massimo.
*Regole e dati:* `SalePeriodPlan` con le date per anno (il decreto vale per il biennio 2026-2027; dal 2028 data stimata e dichiarata) e la regola del prezzo più basso dei 30 giorni; il negoziante giocatore che sbaglia riceve una sanzione di controllo [2].
*Prova:* `SalePeriodTest` con le date ufficiali; test della regola dei 30 giorni; anteprima del cartello.
*Grafica e suoni:* cartelli rossi e gialli, cesti con le cose a metà prezzo; la ressa come rumore di folla.
*Si appoggia a:* economy, events, civic (Polizia Locale), phone (notifica «oggi iniziano i saldi»).

**[CO-22] L'atelier da cerimonia e da sposa.**
*Vede e fa:* si prende appuntamento per l'abito da sposo o da sposa, la misura e la prova (tre volte, a distanza di giorni); il giorno delle nozze (evento familiare) si indossa.
*La città:* abiti da cerimonia per battesimi, comunioni (a maggio), cresime e matrimoni (giugno-settembre il picco); il negozio ha la sua stagione.
*Regole e dati:* `CeremonyAtelierPlan`: tempi di consegna 3-8 giorni, caparra del 30%, prove obbligatorie; il rispetto della religione: gli abiti dei sacramenti e delle chiese hanno un tono sobrio.
*Prova:* test dei tempi e della caparra.
*Grafica e suoni:* manichino con abito bianco, velo, vetrina illuminata; campane.
*Si appoggia a:* events (nozze), residents (famiglia), economy.

**[CO-23] Il sarto e le riparazioni.**
*Vede e fa:* si porta un abito da accorciare o stringere; il sarto prende le misure con il metro, segna con il gesso, e dice «Mi venga a trovare giovedì».
*La città:* 8-10 sartorie, tre-quattro sarte di quartiere; l'apprendistato dal mastro sarto è un nuovo mestiere (c'è lo schema dei mestieri).
*Regole e dati:* `TailorOrderPlan` con date di consegna e ritiro; un ordine non ritirato dopo 30 giorni resta in deposito; sconto per i clienti abituali.
*Prova:* test della consegna e della deposito.
*Grafica e suoni:* macchina da cucire (modello), manichino regolabile; il rumore della macchina sintetizzato.
*Si appoggia a:* usi (mestieri), economy, dialogue.

**[CO-24] La merceria.**
*Vede e fa:* bottoni, filo, elastici, tessuti a metro, uncinetti; si comprano le cose per aggiustare i vestiti da sé o per il corredo.
*La città:* la merceria è tra le botteghe più vecchie; la signora dietro il banco conosce tutte le madri del quartiere.
*Regole e dati:* catalogo `HaberdasheryCatalog`; la merce serve per [CO-23] e per i lavori di casa (tende).
*Prova:* test del catalogo.
*Grafica e suoni:* cassettiera con le etichette, rotoli di nastri e stoffe.
*Si appoggia a:* arredi, economy, residents.

**[CO-25] Il calzolaio e le scarpe.**
*Vede e fa:* si portano le scarpe da risuolare; il calzolaio lavora sul banco e la sera dà la scarpa lucida; si compra una scarpa nuova in un negozio.
*La città:* tre-quattro calzolai nel centro; le scarpe si consumano con il camminare (il giocatore cammina molto).
*Regole e dati:* `ShoeWearPlan`: la durabilità delle scarpe scende di 1 ogni 5 km (piccolo effetto, senza penalità forte); riparazione € 8-15.
*Prova:* test della durabilità.
*Grafica e suoni:* il banco del calzolaio con forme e martello, il colpo del martello.
*Si appoggia a:* personaggi, usi, economy.

**[CO-26] L'outlet e il centro commerciale di periferia.**
*Vede e fa:* una struttura fuori dal centro, con parcheggio grande, supermercato, negozi di catene (generiche), cinema e orari lunghi; la domenica è piena.
*La città:* tira i clienti dal centro soprattutto la domenica e a fine mese; il centro perde il 10-15% delle vendite di quei giorni; non esiste un nome vero nel gioco [8][18].
*Regole e dati:* `PeripheryMallPlan` come attrattore con capacità e fattore di richiamo; la sua apertura è un evento del ciclo di [CO-49].
*Prova:* test della simulazione sul passaggio dei clienti (somma costante).
*Grafica e suoni:* modello esterno del capannone con parcheggio e carrelli; musica da altoparlante sintetizzata.
*Si appoggia a:* world (zona periferica, riempimento procedurale), vehicles (parcheggi), economy, events.

### D. Le botteghe specializzate

**[CO-27] La ferramenta.**
*Vede e fa:* chiavi inglesi, viti, vernici, lampadine, tubi, fornelletti; il ferramentaio consiglia; è la bottega che permette i lavori in casa.
*La città:* 4-6 ferramenta; il lavoro del giocatore (cambiare una serratura della propria casa, montare una mensola) richiede qualcosa dal banco.
*Regole e dati:* `HardwareCatalog` con un legame alle azioni di casa del giocatore.
*Prova:* test del catalogo e delle azioni.
*Grafica e suoni:* scaffali metallici con cassettiere (I-31 già prevista), la bilancia; il tintinnio di viti.
*Si appoggia a:* arredi, realestate, economy.

**[CO-28] Il duplicato delle chiavi.**
*Vede e fa:* si porta una chiave, la macchina del duplicatore la copia in 30 secondi; si pagano € 3-6.
*La città:* chiavi della propria casa o bottega; non si copiano chiavi di altri senza il permesso del proprietario (regola del gioco, nessuna istruzione per scassinare).
*Regole e dati:* `KeyCopyPlan`: solo chiavi del giocatore (chiavi già presenti con `/trapani casa chiavi`); il registro tiene il numero di copie.
*Prova:* test sul permesso.
*Grafica e suoni:* il duplicatore a manovella; il rumore della lima.
*Si appoggia a:* realestate (chiavi), arredi, economy.

**[CO-29] L'ottico.**
*Vede e fa:* visita della vista (tabella dei caratteri), scelta della montatura, consegna dopo cinque giorni; gli occhiali cambiano il volto del giocatore; gli occhiali da sole servono al mare.
*La città:* gli anziani portano gli occhiali; alcuni cittadini li perdono e li cercano.
*Regole e dati:* `OpticianPlan` con ordine e consegna; nessun effetto sulla vista reale, solo estetico e un piccolo bonus sulla lettura dei cartelli lontani (lettura dei cartelli già in gioco).
*Prova:* test sui tempi.
*Grafica e suoni:* modello della tabella ottica, espositore delle montature; texture degli occhiali sul volto.
*Si appoggia a:* personaggi, economy, dialogue.

**[CO-30] Il gioielliere e il corallaro.**
*Vede e fa:* la bottega del corallo: collane, cammei, orecchini, un piccolo presepe; il corallaro lavora e racconta; si può commissionare un gioiello o imparare il lavoro [16].
*La città:* poche botteghe, ricordo della via dei Corallai; il Museo Pepoli dà la storia; il corallo del gioco è «materia da cantiere» (non si raccoglie il corallo vivo).
*Regole e dati:* `CoralWorkshopPlan` con il mestiere del corallaro (c'è già nei mestieri); prezzi alti (€ 80-600).
*Prova:* test dei prezzi e della commissione.
*Grafica e suoni:* modello della vetrina e dei gioielli rossi, bancone con lente; lo sfregare della lima.
*Si appoggia a:* usi (mestieri), Museo/Storia, economy.

**[CO-31] L'orologiaio.**
*Vede e fa:* si porta un orologio da riparare o si compra una pila; l'orologiaio apre il cinturino con il suo attrezzo; l'orologio del giocatore va in avanti o in ritardo e si può mettere a punto.
*La città:* una bottega nel centro, con la Torre dell'Orologio come orgoglio.
*Regole e dati:* `WatchPlan`: l'orologio del giocatore (oggetto) con un piccolo errore di ±1 minuto al giorno senza manutenzione; la riparazione dà l'ora giusta.
*Prova:* test dell'errore e della riparazione.
*Grafica e suoni:* banco dell'orologiaio, lente, un pendolo; il tic-tac.
*Si appoggia a:* arredi (quadrante), core (ora), economy.

**[CO-32] Profumeria ed erboristeria.**
*Vede e fa:* saponi, profumi generici, creme; l'erboristeria vende tisane, miele, spezie; chi la gestisce consiglia senza vantare effetti medici.
*La città:* poche botteghe; prodotti legati al territorio (sale, origano, mandorla); un'erba in vendita non cura nulla (non si danno consigli sanitari).
*Regole e dati:* `HerbalistCatalog` con effetti solo di benessere (piccolo recupero di energia).
*Prova:* test del catalogo senza effetti medici.
*Grafica e suoni:* barattoli con le etichette, mazzi di erbe appesi.
*Si appoggia a:* food, economy, arredi.

**[CO-33] La cartoleria e il rientro a scuola.**
*Vede e fa:* quaderni, penne, zaini, libri di testo; a settembre la fila dei ragazzi con la lista dei libri.
*La città:* 3-5 cartolerie; il picco è dal 5 al 20 settembre (inizio della scuola) e a dicembre (regali).
*Regole e dati:* `StationeryCatalog` con la lista dei libri per classe; il ragazzo-NPC la porta con sé.
*Prova:* test della stagionalità.
*Grafica e suoni:* scaffali, cartelle, penne; il fruscio dei fogli.
*Si appoggia a:* civic (scuole), residents, economy.

**[CO-34] Il negozio di giocattoli.**
*Vede e fa:* trottole, palloni, bambole, giochi da tavolo; il Natale, la Befana, i compleanni.
*La città:* 2-3 negozi; i bambini dei cittadini vi trascinano i genitori.
*Regole e dati:* `ToyCatalog`; regalo per un bambino dà simpatia ai genitori (+3).
*Prova:* test del regalo.
*Grafica e suoni:* scaffali colorati, cavallo a dondolo; carillon sintetizzato.
*Si appoggia a:* residents, events, economy.

**[CO-35] Nautica, pesca e ricambi di barca.**
*Vede e fa:* ami, lenze, reti, boe, vernice antivegetativa, ricambi; i pescatori entrano all'alba.
*La città:* 2-3 negozi vicino al porto; la pesca del giocatore e i pescherecci della marineria li usano.
*Regole e dati:* `ChandleryCatalog` che serve alla barca del giocatore e alla pesca (c'è la filiera del pesce).
*Prova:* test del catalogo.
*Grafica e suoni:* vetrina di salvagenti, reti appese; il tintinnio delle catene.
*Si appoggia a:* world (porto), economy, vehicles (barche).

**[CO-36] Casalinghi, elettronica e riparazione di telefoni.**
*Vede e fa:* pentole, piatti, elettrodomestici, cavi, caricabatterie; il negozio di assistenza ripara il telefono del giocatore.
*La città:* 3-4 negozi di elettronica; il telefono del gioco può «rompersi» solo per un giorno e viene riparato con € 20-40 (nessuna perdita di dati).
*Regole e dati:* `RepairShopPlan` con scorte e tempi.
*Prova:* test della riparazione e dei dati conservati.
*Grafica e suoni:* banco con cacciavite, scatole generiche senza marchi.
*Si appoggia a:* phone, economy, arredi.

**[CO-37] Il fotografo.**
*Vede e fa:* foto tessera, ritratti di famiglia, foto di nozze, stampa di una foto del gioco su carta.
*La città:* 1-2 studi; il fotografo ha album, vetrina con ritratti di cittadini inventati.
*Regole e dati:* `PhotoStudioPlan` che lega l'app Fotocamera (prevista in fase 4) e i documenti del cittadino (foto per il documento).
*Prova:* test della consegna.
*Grafica e suoni:* fondale, flash, cavalletto; scatto sintetizzato.
*Si appoggia a:* phone, civic (documenti), events.

**[CO-38] Il fiorista.**
*Vede e fa:* mazzi, corone, piante per il balcone; il picco è dal 28 ottobre al 2 novembre (Morti) e a maggio (matrimoni e comunioni).
*La città:* 3-4 fioristi; le corone vanno a funerali e commemorazioni, con rispetto.
*Regole e dati:* `FloristPlan` con ordini per eventi.
*Prova:* test della stagione.
*Grafica e suoni:* secchi con fiori, banco, nastri.
*Si appoggia a:* events (Morti), civic (funerali), economy.

**[CO-39] Ceramiche, antichità, robivecchi e usato.**
*Vede e fa:* ceramiche decorate, un mercatino dell'usato, un antiquario con oggetti con la storia e un robivecchio che svuota cantine; si trova qualcosa di curioso.
*La città:* il valore degli oggetti varia; nessun oggetto proviene da luoghi veri (nessun furto di beni culturali): ciò che l'antiquario vende ha un'origine dichiarata.
*Regole e dati:* `SecondHandPlan` con oggetti a prezzo variabile; il giocatore può vendere i suoi oggetti al 40% del valore.
*Prova:* test dei prezzi e dell'origine.
*Grafica e suoni:* mobili vecchi, specchi, ceramiche (texture di maioliche dipinte in Python).
*Si appoggia a:* arredi, economy, Storia.

**[CO-40] Barbiere, parrucchiere ed estetista.**
*Vede e fa:* si prende appuntamento, ci si siede, si sceglie il taglio, si chiacchiera; il barbiere racconta le voci del quartiere.
*La città:* riposo del lunedì (da verificare); 15-20 saloni in città; le voci passano da qui.
*Regole e dati:* `SalonPlan` con appuntamento e attesa; il taglio cambia l'aspetto per qualche giorno.
*Prova:* test dell'appuntamento.
*Grafica e suoni:* poltrona, specchi, lavandini; rumore delle forbici sintetizzato.
*Si appoggia a:* personaggi (acconciature), residents (voci), economy.

**[CO-41] La lavanderia.**
*Vede e fa:* si consegnano abiti con un biglietto e si ritirano dopo; c'è anche la lavanderia con le macchine a gettoni.
*La città:* 3-4 lavanderie; il biglietto ha numero.
*Regole e dati:* `LaundryPlan` con il ritiro entro 30 giorni.
*Prova:* test del ritiro.
*Grafica e suoni:* appendiabiti elettrico, lavatrici; rumore dell'acqua.
*Si appoggia a:* economy, arredi, personaggi.

**[CO-42] Il tappezziere e il corniciaio.**
*Vede e fa:* si porta una poltrona da rifare o una foto da incorniciare; si sceglie la stoffa; la cornice si appende in casa.
*La città:* lavoro su misura, 5-10 giorni; il giocatore può riempire la propria casa di cornici con le foto.
*Regole e dati:* `UpholsteryPlan` con consegna e prezzo; legame con arredi del giocatore.
*Prova:* test della consegna.
*Grafica e suoni:* telai, rotoli di stoffa, cornici; colpi di martello.
*Si appoggia a:* arredi, realestate, economy.

**[CO-43] La tabaccheria come sportello.**
*Vede e fa:* marche da bollo, biglietti dell'autobus, ricariche del telefono, francobolli, pagamento dei bollettini; i prodotti del tabacco non si vendono ai minori.
*La città:* 20-25 tabaccherie; sono luoghi di incontro; il lotto e le scommesse non sono nel gioco.
*Regole e dati:* `TobacconistServicesPlan`: servizi in sostituzione di code in Comune; il controllo dell'età.
*Prova:* test del controllo.
*Grafica e suoni:* insegna con la T, banco con espositori; il rumore del registratore di cassa.
*Si appoggia a:* vehicles (biglietti), phone, civic.

### E. I clienti, il mercato, il conto

**[CO-44] Il cliente abituale e le abitudini di spesa.**
*Vede e fa:* si vede la signora che va sempre dal fruttivendolo, il pensionato che compra il giornale e il caffè, il ragazzo che compra le sigarette (non ai minori); il giocatore impara le loro abitudini e le sfrutta per i suoi affari.
*La città:* ogni famiglia ha una lista della spesa settimanale, un budget, tre botteghe di fiducia; chi è soddisfatto resta; chi trova un prezzo più basso cambia con un certo ritardo.
*Regole e dati:* `ShopperHabitPlan` con lista, budget (€ 40-120 a settimana), fedeltà 0-100, soglia per cambiare bottega.
*Prova:* test sulla somma delle spese e sulla fedeltà.
*Grafica e suoni:* sacchetti, carrello; scambio di battute (dialogo).
*Si appoggia a:* residents, economy, dialogue.

**[CO-45] Il mercato e la contrattazione.**
*Vede e fa:* al banco si tratta sul prezzo: «Mi fa lo sconto?», «Per vossìa, due euro»; un cittadino brava contrattazione riesce; il giocatore può fare l'ambulante.
*La città:* il giovedì in piazzale Ilio (o a Fontanelle Sud nel 2026-27) [6][7]; 80-150 banchi (numero da verificare); il banco ha un posteggio assegnato.
*Regole e dati:* `HaggleModel`: ogni banco ha un margine del 15-25% su cui trattare; il rifiuto frequente fa salire il prezzo; la simpatia dà fino al 10% di sconto.
*Prova:* test del modello di contrattazione (mai sotto costo).
*Grafica e suoni:* banchi con tendoni, voci che abbanniano (già c'è il pescivendolo); la voce sintetizzata.
*Si appoggia a:* dialogue, economy, events (mercato), civic (spostamento).

**[CO-46] Segnare sul conto.**
*Vede e fa:* il bottegaio ha un quaderno: «Mi segni sul conto, che pago sabato» e il giocatore lo fa, in alcune botteghe, se ha la fiducia giusta; a fine mese si salda.
*La città:* il credito è fatto alla gente nota, senza interessi; chi non paga viene ricordato; non si usa mai la minaccia (nessun usurario).
*Regole e dati:* `ShopCreditPlan`: limite € 50-150, scadenza 7-30 giorni, nessun interesse; se non si salda, perdita di fiducia e rifiuto del credito; il Fondo antiusura aiuta chi è in difficoltà.
*Prova:* test dei limiti e dell'assenza di interessi.
*Grafica e suoni:* il quaderno a righe sul banco (modello); il tratto della penna.
*Si appoggia a:* economy, factions (nessun legame), residents, civic (Fondo antiusura).

**[CO-47] La vita del bottegaio NPC.**
*Vede e fa:* si vede il commerciante arrivare, alzare la serranda, spazzare davanti, sistemare la merce, ricevere il fornitore, chiudere, contare l'incasso; si ammala o va in ferie.
*La città:* routine di apertura in 25 minuti prima dell'orario, chiusura in 20; ordini al fornitore il lunedì e il giovedì.
*Regole e dati:* `ShopkeeperDayPlan` con compiti a tempo; una bottega senza il suo gestore resta chiusa.
*Prova:* test della sequenza e dell'assenza di sovrapposizioni.
*Grafica e suoni:* scopa, cassette di merce; passi, rumore di cassa.
*Si appoggia a:* residents (routine), arredi, economy.

**[CO-48] Gestire la propria bottega.**
*Vede e fa:* il giocatore che ha comprato una bottega ne decide orari (con la controra o senza), prezzi, assortimento, personale, saldi, chiusure; vede il registro e i clienti; la bottega funziona anche quando è assente.
*La città:* il quartiere risponde: chi apre fino a tardi in un quartiere vuoto vende poco; chi segue la tabella vende come gli altri; la concorrenza si adegua.
*Regole e dati:* `ShopManagementPlan` con il modello delle vendite (clienti × fedeltà × prezzo relativo), costi (affitto, personale, merce, tasse); l'incasso di base attuale diventa un caso del modello.
*Prova:* test economici sulla conservazione del denaro e su casi limite (prezzo a zero, orario 24 ore).
*Grafica e suoni:* interfaccia del registro sul telefono; cartellini dei prezzi.
*Si appoggia a:* economy (attività), residents (dipendenti), phone, realestate.

**[CO-49] Il ciclo dei negozi negli anni.**
*Vede e fa:* col passare degli anni alcune serrande restano abbassate con il cartello «Affittasi», altre aprono; il centro perde botteghe e la periferia ne guadagna; un nuovo bar sostituisce una merceria [8][18].
*La città:* nel gioco 1 ciclo = 1 anno: 4-6% di chiusure e 4-5% di aperture nel centro, 3-4% e 5-6% in periferia; il Distretto del commercio, se il giocatore lo sostiene, rallenta le chiusure [9].
*Regole e dati:* `ShopLifecyclePlan` con tassi per zona e tipo, eventi a monte (apertura del centro commerciale, un cantiere, il BRT) e a valle (cartello, vetrina vuota, subentro).
*Prova:* test della simulazione su 20 anni (la somma dei negozi resta in un intervallo plausibile); anteprima: mappa dei negozi per anno.
*Grafica e suoni:* vetrina vuota con carta alle finestre, cartello «Affittasi»; il rumore di una città più quieta.
*Si appoggia a:* world, civic, realestate, events.

**[CO-50] Gli affitti commerciali.**
*Vede e fa:* il giocatore che vuole aprire un'attività cerca un locale: sceglie tra vie diverse (via Fardella è cara, un vicolo è economico), firma un contratto di 6 anni, paga il canone; il proprietario può non rinnovare [15].
*La città:* canoni di partenza 8-14 €/m² al mese (valori indicativi dagli annunci, da verificare con i dati ufficiali); la zona del lungomare costa di più d'estate.
*Regole e dati:* `CommercialLeasePlan` con canone, durata, deposito, rinnovo; sfratto commerciale dopo tre mesi di morosità (come per le case).
*Prova:* test dei canoni e delle scadenze.
*Grafica e suoni:* cartello «Affittasi» con numero di telefono, contratto sul telefono.
*Si appoggia a:* realestate, economy, civic.

### F. Controlli, consegne, eventi

**[CO-51] I controlli: scontrino, igiene, prezzi.**
*Vede e fa:* un agente della Polizia Locale entra, controlla i cartellini dei prezzi e lo scontrino; un funzionario dell'ASP guarda la cucina del bar; il giocatore bottegaio deve essere in regola.
*La città:* i controlli sono a campione, 1-2 per attività all'anno; una bottega che non è in regola paga un'ammenda proporzionata; non c'è corruzione in gioco.
*Regole e dati:* `ShopInspectionPlan` con tre controlli (prezzi, scontrino, igiene), sanzioni e richiesta di sanare.
*Prova:* test delle sanzioni e dell'esito.
*Grafica e suoni:* tesserino, blocchetto; passi.
*Si appoggia a:* justice, civic, economy.

**[CO-52] I fornitori all'alba.**
*Vede e fa:* il furgone di consegna ferma davanti alla bottega alle 6, il fattorino scarica le casse; il giocatore può guidare il furgone per un mestiere di corriere (altro studio) e rifornire botteghe.
*La città:* orari di carico e scarico nel centro; il carico impedisce il passaggio per 10 minuti.
*Regole e dati:* `SupplyRunPlan` con consegne ai negozi; la merce arriva nelle scorte.
*Prova:* test sul rifornimento (le scorte non diventano negative).
*Grafica e suoni:* furgone senza marchio; casse, carrello a mano; motore.
*Si appoggia a:* vehicles, economy (scorte), residents.

**[CO-53] Natale e i mesi del commercio.**
*Vede e fa:* dal 1° dicembre luminarie, addobbi, mercatino, la strada piena; il Natale è il mese del fatturato per i negozi di giocattoli, abiti, dolci; i negozi aprono anche la domenica.
*La città:* il picco è tra il 15 e il 24 dicembre; l'apertura domenicale è una scelta di ogni bottega.
*Regole e dati:* `SeasonCalendar` con fattori mensili di vendita per tipo (picchi: Natale, saldi, comunioni, settembre per la scuola, Morti per i fiori).
*Prova:* test dei fattori (media annuale 1,0).
*Grafica e suoni:* luminarie, bancarelle; zampogne sintetizzate.
*Si appoggia a:* events, economy, civic.

**[CO-54] Il commesso che ti guarda.**
*Vede e fa:* il commesso saluta, offre aiuto, sorveglia chi gira a lungo; il furto (taccheggio) è un reato con ripresa e testimoni, e ha conseguenze (multa, avviso, divieto di entrata per un mese); non si vedono violenza né inseguimenti.
*La città:* i negozi grandi hanno vigilanza; i piccoli si fidano della gente nota.
*Regole e dati:* `ShopTheftPlan` che si integra con i reati con testimoni già esistenti; tolleranza zero nelle modalità scuola.
*Prova:* test delle conseguenze.
*Grafica e suoni:* telecamera a cupola, sensore all'uscita, il suono dell'allarme.
*Si appoggia a:* justice, residents.

**[CO-55] Il giorno del commercio libero.**
*Vede e fa:* una giornata ogni anno in cui le botteghe del comitato espongono la vetrofania e fanno una piccola iniziativa (sconti, musica); il giocatore partecipa o organizza.
*La città:* il comitato del commercio libero (già in gioco) e il Distretto urbano organizzano; la rassegna guadagna visibilità [9].
*Regole e dati:* `LocalCommerceDayPlan` con adesioni e un indicatore di partecipazione; nessun premio in denaro per il silenzio.
*Prova:* test dell'indicatore.
*Grafica e suoni:* vetrofanie (E-86 già prevista), bandierine; musica da strada.
*Si appoggia a:* civic (comitato), events, economy.

---

## 5. Rischi e tutele

1. **Marchi e catene reali.** La città vera ha negozi di catene e marchi: nel gioco nessun nome, logo, colore tipico di un marchio; i negozi di periferia sono generici. Controllo automatico dei testi.
2. **Attività vere e crimine.** Nessuna storia di pizzo, furto o ispezione negativa pesa su un'attività reale con il suo nome; i controlli di [CO-51] e i furti di [CO-54] non nominano attività vere. Le insegne con nomi reali già in gioco restano solo come insegne.
3. **Persone inventate.** Commessi, sarti, farmacisti, bottegai e funzionari sono sempre inventati, anche quando il mestiere è raro (il corallaro).
4. **Dati non verificati.** Gli orari delle singole botteghe, i turni dei forni, le chiusure del lunedì, i numeri dei banchi, i canoni e le percentuali di chiusura sono «da verificare»: il gioco li tratta come parametri modificabili e non come fatti, e li dichiara nei dati.
5. **Uso dell'alcol e dei minori.** Nessun alcol ai minori nei locali, nei negozi e nei distributori; la modalità scuola spegne le serate in discoteca e i locali serali.
6. **Salute.** L'erboristeria non dà consigli medici; la farmacia non vende senza ricetta; i farmaci non stanno nei distributori [14].
7. **Corallo e beni culturali.** Non si raccoglie corallo vivo; l'antiquario non vende oggetti rubati; ogni oggetto ha un'origine dichiarata.
8. **Gioco d'azzardo.** Lotto, scommesse e slot sono fuori dal gioco, anche nelle tabaccherie.
9. **Credito e usura.** Il conto segnato non ha interessi; non ci sono minacce; il Fondo antiusura resta il paracadute.
10. **Prestazioni.** Un negozio per lotto con orari, scorte e routine moltiplica i compiti: si calcola l'orario con una formula (nessun conteggio per tick), e i negozi lontani dal giocatore non vengono simulati; la saracinesca è un cambio di proprietà del blocco una volta all'ora.
11. **Persone vere e religione.** Nessun negozio vero in mezzo a una processione o una festa religiosa; i negozi chiudono per rispetto durante la Processione dei Misteri.
12. **Polemica locale reale.** Il piano acustico, il BRT, il distretto del commercio e il mercato del giovedì sono vicende vive: il gioco le rappresenta con una voce equilibrata (le ragioni di entrambe le parti) e senza nomi di persone vere; il sindaco del gioco è inventato.

---

## 6. Domande per il proprietario

1. **Gli orari.** Vuoi che la tabella degli orari sia una prima stima chiaramente dichiarata (poi corretta da una persona di Trapani), o preferisci una versione senza controra per non penalizzare il gioco?
2. **Le scelte politiche vere.** Il piano acustico e il BRT devono comparire come conflitti da giocare, o vanno trattati solo come sfondo?
3. **Quanto è lungo un negozio che chiude.** Vuoi che i negozi chiudano e aprano da soli negli anni (ciclo [CO-49]), o solo se il giocatore lo causa?
4. **Alcol e discoteca.** Le serate in discoteca ([CO-17]) e il bere nei locali ([CO-15]) devono esserci per 14+, o solo in una modalità adulta?
5. **I vestiti.** La pelle del personaggio deve avere strati modificabili (richiede lavoro grafico), o basta un numero ristretto di abiti completi?
6. **Il centro commerciale.** Vuoi che il centro commerciale di periferia esista come luogo da visitare, o come solo effetto statistico?
7. **Il credito.** Accetti il conto segnato come regola per tutte le botteghe del gioco, o solo per quelle di quartiere?

---

## 7. Fase proposta per la roadmap

```markdown
## Fase 22 — Il commercio, gli orari e le botteghe ⏳ (richiesta del 20 dicembre 2026; da [studi/COMMERCIO_ORARI_NEGOZI.md](studi/COMMERCIO_ORARI_NEGOZI.md) [CO])

**Il tempo delle serrande** [CO-1-17]
⏳ Tabella degli orari per tipo di bottega con pausa, riposo, stagione e festivi (`OpeningPlan`, dati in `data/trapani_mafia/orari`), la saracinesca che si alza e si abbassa con l'orologio, il cartello sulla porta con ferie e lutti [CO-1, CO-2]. La controra delle botteghe, l'alba dei forni e dei bar, il forno con lo sportello di notte, domenica e festivi, estate e inverno [CO-3, CO-4, CO-5, CO-6, CO-7].
⏳ Le farmacie di turno con il cartello e il campanello (app nel telefono), il negozio automatico h24 e i distributori senza farmaci, le edicole e i chioschi, la sera nelle vie del commercio [CO-8, CO-9, CO-10, CO-11].
⏳ La Marina di notte, il piano acustico con il comitato dei residenti, le gelaterie dopo cena, i locali serali, i lidi d'estate e la discoteca (solo 14+ nelle modalità previste) [CO-12, CO-13, CO-14, CO-15, CO-16, CO-17].

**Vestiti e botteghe di stoffa** [CO-18-26]
⏳ Catalogo dell'abbigliamento per categorie (uomo, donna, bambini, intimo, sportivo, cerimonia, pelletteria, scarpe, merceria, outlet), camerino con specchio, vestiti che si indossano e guardaroba dei cittadini per stagione, mestiere e festa [CO-18, CO-19, CO-20].
⏳ I saldi con le date ufficiali (inverno dal 5 gennaio al 15 marzo, estate dal 3 luglio al 15 settembre 2027) e la regola del prezzo più basso dei 30 giorni, l'atelier da cerimonia, il sarto, la merceria, il calzolaio, il centro commerciale di periferia [CO-21, CO-22, CO-23, CO-24, CO-25, CO-26].

**Le botteghe specializzate** [CO-27-43]
⏳ Ferramenta, duplicato delle chiavi (solo le proprie), ottico, gioielliere e corallaro, orologiaio, profumeria ed erboristeria senza consigli medici [CO-27, CO-28, CO-29, CO-30, CO-31, CO-32].
⏳ Cartoleria e rientro a scuola, giocattoli, nautica e pesca, casalinghi, elettronica e riparazione del telefono, fotografo, fiorista, ceramiche e usato con origine dichiarata, barbiere, parrucchiere ed estetista, lavanderia, tappezziere e corniciaio, tabaccheria come sportello senza lotto né scommesse [CO-33, CO-34, CO-35, CO-36, CO-37, CO-38, CO-39, CO-40, CO-41, CO-42, CO-43].

**Clienti, mercato e conto** [CO-44-46]
⏳ Il cliente abituale con lista della spesa, budget e fedeltà, il mercato con la contrattazione (piazzale Ilio e il trasferimento a Fontanelle Sud), il conto segnato sul quaderno senza interessi [CO-44, CO-45, CO-46].

**Il mestiere del bottegaio e gli anni** [CO-47-55]
⏳ La vita del bottegaio NPC, la gestione attiva della propria attività (orari, prezzi, assortimento, personale, saldi), il ciclo dei negozi che chiudono e aprono negli anni, gli affitti commerciali con contratto di 6 anni [CO-47, CO-48, CO-49, CO-50].
⏳ I controlli su scontrino, prezzi e igiene, i fornitori all'alba, il Natale e i mesi del commercio, il commesso che ti guarda (furto con ripresa e testimoni), la giornata del commercio libero [CO-51, CO-52, CO-53, CO-54, CO-55].
```

---

## 8. Fonti (solo come fonti, nessun testo copiato)

1. https://regione.sicilia.it/sites/default/files/2025-10/Saldi%20biennio%202026-2027.%20decreto%20n.%202763%20del%2014.10.2025_0.pdf
2. https://www.quotidianodiragusa.it/2026/12/11/moda-e-spettacolo/saldi-invernali-2027-sicilia-regole/
3. https://www.money.it/saldi-invernali-quando-iniziano-calendario-regioni
4. https://documenti.camera.it/Leg17/Dossier/Testi/AP0005.htm
5. https://www.cortecostituzionale.it/scheda-pronuncia/2012/299
6. https://comune.trapani.it/wp-content/uploads/2026/06/Avvsio-pubblico-spostamento-temporaneo-del-mercato-settimanale-del-giovedi-di-Fontanelle-Sud-1.pdf
7. https://www.blogsicilia.it/comunicati-stampa/una-raccolta-firme-per-salvare-il-mercatino-di-piazzale-ilio-a-trapani/1283365/
8. https://www.lasicilia.it/news/economia/1056174/commercio-il-centro-storico-di-siracusa-il-piu-vitale-d-italia-negozi-in-calo-nelle-altre-citta-siciliane.html (il dato 432 → 360 è riportato in un articolo del 2019 de La Sicilia: da verificare)
9. https://www.lasicilia.it/news/attualita/3053707/distretto-urbano-del-commercio-il-sindaco-di-trapani-rilancia-il-centro-storico-ma-il-brt-scatena-la-polemica.html
10. https://www.lasicilia.it/news/cronaca/3050468/trapani-commercianti-in-rivolta-per-il-piano-acustico-comunale-pronti-a-chiudere-se-il-comune-non-dialoga.html
11. https://www.lasicilia.it/news/politica/3047956/per-il-centro-storico-di-trapani-si-cerca-un-patto-commercianti-e-comune-a-confronto-sul-piano-acustico.html
12. https://www.torrinomedica.it/farmacie/trapani/
13. https://www.italiaoggi.it/economia-e-politica/economia-e-finanza/negozi-automatici-h24-il-tar-ha-bocciato-l81-delle-ordinanze-comunali-restrittive-egwl3e96
14. https://www.quotidianosanita.it/?p=81244
15. https://www.trovacasa.it/negozi-in-affitto/trapani · https://www.mioaffitto.it/affitti/affitto-zona-via-fardella_0_73784_91.html
16. https://www.balarm.it/news/una-via-scrigno-del-cuore-artigiano-di-trapani-qui-c-era-l-arte-dell-oro-del-mare-163028 · https://www.artribune.com/?p=356681 · https://www.italia.it/it/sicilia/trapani/luoghi-della-cultura/museo-regionale-pepoli
17. https://www.tp.camcom.it/sites/default/files/contenuto_redazione/pagina_base/allegati/ANALISI%20ANDAMENTO%20ECONOMICO%20PROVINCIA%20DI%20TRAPANI%20ANNO%202024.pdf
18. https://qds.it/desertificazione-commerciale-sicilia-sparito-fino-al-37-percento-imprese/
19. https://comune.trapani.it/wp-content/uploads/2024/04/su-det-ords-t-23-2024.pdf
20. https://www.spiagge.it/stabilimenti-balneari/27828-lido-marausa/ · https://www.arrivalguides.com/en/Travelguide/trapani/barsandnightlife/lido-marausa-80986
21. https://www.balarm.it/news/stiamo-perdendo-il-lusso-della-controra-in-sicilia-non-tutti-si-fermano-piu-dopo-pranzo-169356
22. https://dilei.it/lifestyle/ponti-e-feste-2026/2022948/amp/ · https://www.idealista.it/en/news/lifestyle-in-italy/2025/12/17/302436-national-public-holidays-in-italy-2026-full-calendar-and-long-weekends
23. https://www.quotidianosanita.it/?p=22296 · https://www.milanofree.it/milano/benessere/farmacie-a-milano-orari-farmacie-di-turno-e-h24.html
