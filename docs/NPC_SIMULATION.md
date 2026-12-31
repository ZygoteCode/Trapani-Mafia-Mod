# Simulazione dei cittadini

## Censimento

- Generato **deterministicamente** dal seed del mondo e dai dati della città (`CensusGenerator`): lo stesso mondo ha sempre gli stessi cittadini. Dimensione configurabile (`population.virtualResidents`, default 3.600, fino a 20.000). Chi ha già un mondo tiene il suo censimento.
- **Case**: appartamenti nei lotti residenziali reali del comune (densità doppia nel centro storico, dove si inizia). Nel centro quattro case su dieci non hanno residenti: sono B&B o sono chiuse.
- **Quartieri** (`Quartiere`, v0.11.0, fase 9 [7]): dodici, ognuno con le sue famiglie, la sua età e i suoi mestieri. Nel centro storico quasi metà ha più di 65 anni; a Villa Rosina uno su dieci; Cappuccinelli e Fontanelle Sud hanno più bambini e meno lavoro; a San Pietro ci sono più pescatori e portuali, alla Xitta i salinari. «Com'è vivere qui?» lo si può chiedere a chiunque nel suo quartiere.
- **Famiglie**: single, coppie, coppie con figli, genitori soli, tre generazioni, coppie anziane. Le donne sposate **mantengono il proprio cognome** (uso italiano), i figli prendono quello del padre.
- **Lavoro**: ogni lavoratore occupa un posto presso un'attività reale mappata in OSM (bar, panifici, negozi, uffici, scuole, ospedale; Questura, caserme, Finanza, Polizia Municipale e Capitaneria, ciascuna con il suo corpo); circa un lavoratore su sette fa invece un mestiere senza sede mappata, secondo il quartiere. Ogni attività ha qualcuno prima che un'altra ne abbia due. Dalla v0.11.0 il lavoro segue i dati della provincia: tra i 15 e i 64 anni lavorano circa 46 persone su cento, 34 tra le donne; gli altri studiano, lo cercano, tengono la casa, hanno smesso presto (`QuartiereTest`).
- **Identità**: nome per generazione, cognome diffuso nel Trapanese (esclusi cognomi associati a figure reali della cronaca), **ingiuria** (soprannome) per ~25% degli adulti, età, 2–3 tratti di carattere, aspetto (composto strato per strato, vedi sotto), statura, soldi, bar preferito, punto della passeggiata, parrocchia, 2–3 amici.
- **Prima di usarlo, un censimento si mette in regola** (`Ruoli`, v0.11.0, versione 2), nuovo o salvato che sia: ogni corpo di polizia nella sua sede secondo il nome sulla mappa (`Profession.corps`), almeno cinque vigili urbani, nessun mestiere fuori età (`Profession.suits`: chi ne ha uno che non può fare lo scambia con chi può), e chi ha una parte nella storia. Chi il giocatore conosce già non cambia.
- **I ruoli** (`Census.role`): oggi il maresciallo Calogero Lo Cascio, un carabiniere del censimento senza figli a carico, promosso al comando della Compagnia. Vive, mangia e dorme a casa sua come gli altri.
- **Persistenza**: attachment dell'overworld con versione; enum salvati per nome; case e lavori salvati come coordinate + riferimento OSM, così una reimportazione dei dati non rompe un censimento salvato.

## I figli lontani (`Lontani`, v0.11.0, fase 9 [20])

La provincia perde ogni anno quarantuno giovani laureati su mille. In una casa su quattro, tra quelle con genitori dai 50 ai 79 anni, c'è un figlio che vive altrove: nome, città e lavoro seguono dalla famiglia, quindi non c'è niente da salvare.

- **I genitori ne parlano** («E i figli, come stanno?»).
- **Tornano** a metà agosto, per la Madonna, e a Natale: arrivano al terminal o alla stazione con la valigia, dormono nella casa dei genitori, vanno al mare, pranzano a casa, la sera stanno sul Corso; poi ripartono.
- **Il pacco da giù** (`events/PaccoDaGiu`): una volta per ciclo si può aiutare un genitore. Servono tre cose della terra (busiate, pecorino, sale, olive…), lui chiude il pacco con lo spago e dà i soldi della spedizione, si porta a un ufficio postale. Due giorni dopo il figlio scrive sul telefono e arriva il ringraziamento.

## Routine (`RoutinePlanner`)

**Chi lavora in un posto segue i suoi orari** (`Turni`, fase 33). Un negozio, un bar, un forno, un albergo, una banca hanno il loro orario del giorno (`Bottega`); chi ci lavora c'è quando è aperto, e il censimento lo numera tra i colleghi:
- fino a nove ore e mezza di apertura ci sono tutti, con la pausa del negozio; la domenica una volta per uno;
- oltre, si danno il cambio: dopo la pausa lunga se c'è, se no a metà giornata; in un albergo tre turni, la notte compresa;
- al forno uno impasta dalle tre alle undici e l'altro serve finché è aperto; chi vende frutta e pesce comincia alle cinque e mezza, dopo l'asta;
- chi è solo resta finché è aperto; di sabato e a pranzo in banca, alla Posta e al museo c'è metà degli impiegati;
- al mercato del giovedì va prima chi lascia un collega in negozio, e nessuno fa la spesa mentre tocca a lui.

`TurniTest` guarda due città intere a ogni mezz'ora: nessun posto aperto è senza nessuno (di notte, l'albergatore solo dorme).

Dalla v0.4.0, nei giorni di scirocco la controra dura fino alle 18: tra le 12:30 e le 18 chi andrebbe a passeggio, a fare la spesa o in visita resta a casa (vedi [EVENTS.md](EVENTS.md)).

Ore del giorno dal clock dell'overworld (tick 0 = 06:00), sfasamento personale ±40 minuti, scelte giornaliere deterministiche. Esempi: bar al mattino per impiegati e pensionati, **controra** 13–16:30, negozi 8:30–13 e 16:30–20, passeggiata serale sul Corso e sul lungomare, messa domenicale per gli anziani, pescatori in mare dalle 3:30, panettieri dalle 3, turni di polizia e infermieri a rotazione, sabato sera fuori per i giovani.

### I giorni che non sono come gli altri (`Programme`, v0.11.0)

Prima delle abitudini viene ciò che il giorno chiede a ciascuno: chi ha il banco al mercato del giovedì (64 commercianti, sempre gli stessi al loro posto, scelti uno ogni due così i negozi restano aperti), chi ci va a fare la spesa, chi vende calia o sta nelle casette di Natale, i cinque operai del cantiere, i quattro musicisti e chi li ascolta, gli autisti in sciopero, chi va all'inaugurazione, chi racconta un luogo, gli anziani seduti davanti alla porta. Le altre feature aggiungono i loro compiti con `Programme.register`.

I raduni all'aperto (`Premises.gathering`) hanno posti propri come i locali al chiuso, ma si vedono da lontano: chi vende compare prima di chi passeggia, e al mercato chi compra cambia banco ogni dieci, trenta secondi.

**Al mare** (`Bathers`, attività `MARE`): nella stagione dei bagni bagnini, famiglie e ragazzi occupano gli ombrelloni e la riva, dalle 9 a ora di pranzo e dalle 16 alle 19, fino a 175 persone insieme; una comitiva di turisti su due ci va al mattino. Le scuole sono chiuse da giugno a metà settembre e a Natale (`DailyEvents.school`).

### Le figure di Trapani (`personaggi/vita`, v0.11.0, P-13…P-34)

Sono cittadini come gli altri, che a certe ore hanno quello da fare. Ognuna è una classe piccola con le sue ore, il suo posto e i suoi abiti.

| Chi | Dove e quando |
|---|---|
| Il vigile (`Vigili`) | ai quattro incroci di vie grandi senza semaforo (`Incroci`), nei giorni feriali all'ora di scuola, di pranzo e di cena; fischia prima di ogni cambio, e il traffico si ferma a chi lui ferma |
| Il maresciallo Lo Cascio (`Maresciallo`) | alla sua scrivania della Compagnia, quella in fondo, che nessun altro prende (`Seating.desk`): 7:48–13:30 e 15:36–20:12, la domenica solo la mattina |
| Lo Sportello Antiracket (`Sportello`) | due volontari a turno su sei, nelle ore in cui la saracinesca è alzata |
| I pescatori che rammendano (`Reti`) | su sei posti della banchina, sedia e mucchio di reti, la tarda mattina e prima di cena; con il maestrale tutta la mattina |
| Il mastro d'ascia (`Scalo`) | allo scalo dei gozzi in banchina, mattina e pomeriggio dei giorni feriali senza pioggia; il gozzo va in acqua ogni sedici giorni |
| Gli anziani con la canna (`Lenze`) | sulle banchine, la mattina presto e la sera; la canna sul suo cavalletto pesca da sola |
| La raccolta del sale (`Raccolta`) | a luglio e agosto nelle ore fresche, tre salinari per cumulo: due spalano, uno porta il cesto in spalla |
| Il parroco (`Sagrato`) | davanti alla chiesa quando la messa è finita |
| La signora del panaru (`events/Panaru`) | dal balcone vero di casa sua (`Balconi`), la mattina e prima di cena: il cesto scende con un biglietto, si porta ciò che chiede, risale, e ne scendono i soldi e un dolce |
| L'ambulante (`events/Ambulante`) | nelle mattine tranquille, uno in tutta la città vicino ai giocatori: passa, si ferma, vende |

### Il citofono (v0.11.0)

Suonando a un citofono risponde qualcuno delle famiglie del censimento che abitano in quel portone, se a quell'ora è in casa (`Intercom`). Cambia con chi risponde e quando: un amico dice di salire, un bambino chiama la mamma, di controra e di notte protestano. Se il censimento non conosce nessuno lì, ogni tanto risponde una famiglia qualsiasi.

### Ognuno sta in un posto solo (`Journey`, v0.11.0, NC-22)

Chi cambia attività senza che nessuno lo veda non salta da un luogo all'altro: cammina, sull'orologio della città (mezzo chilometro, un quarto d'ora), lungo le strade vere del grafo dei pedoni, che si calcolano solo quando un giocatore è abbastanza vicino da incontrarlo. `PopulationDirector.position` risponde sempre con un solo punto: l'entità se c'è, il punto del tragitto se è per strada, il luogo della sua attività altrimenti. Da qui vengono le persone che compaiono a metà strada invece che sulla soglia, la risposta di chi sa dov'è un parente (`WhereIs`: «Dov'è Vita?») e `/trapani npc dove <nome>`. Se l'orologio salta, tutti sono già dove devono essere.

### Chi viene da fuori (`Visitors`, v0.11.0, NC-23)

Non sono nel censimento e non si salvano: li fa ogni giorno il numero del giorno.
- **Crocieristi** (circa 85, nei giorni di nave): scendono dopo colazione, girano il centro a gruppi di due, quattro, mangiano, prendono la granita e risalgono entro le cinque.
- **Turisti** che restano da una a tre notti, di più d'estate e per le feste: arrivano dalla stazione con la valigia, escono due volte al giorno, cenano fuori, ripartono.
- **Pendolari** (46, sempre gli stessi): studenti e impiegati dei paesi vicini, dalla mattina al pomeriggio, mai la domenica.

Hanno nomi comuni dei loro paesi messi insieme dal caso, battute proprie (`turista_*`: italiano, inglese, francese, tedesco, spagnolo, con i sottotitoli) e nessuna caricatura.

### La gente dei paesi (`Paesani`, v0.11.0, fase 20 [PV-2, PV-43])

Fuori da Trapani non c'è un censimento salvato: ogni riquadro della provincia fa i suoi abitanti quando un giocatore ci arriva vicino (380 blocchi dal bordo), con lo stesso generatore della città (`CensusGenerator`) e un `Luogo` che dice quale parte dei dati prendere e come ci si vive (alloggi abitati, famiglie, lavoro, mestieri dalle filiere del comune). I paesi attorno a Trapani, che stanno nell'insieme di dati della città (Erice, Paceco, Valderice, Casa Santa), sono un riquadro a sé.
- `PlaceBook` di un paese: bar, scuole, chiese e negozi della mappa, i campi, il corso (vie pedonali, «Corso …», via Roma, Garibaldi, Vittorio Emanuele, dove le case sono fitte) e le piazze.
- Un posto di lavoro della mappa sta entro 2.600 blocchi da casa; quasi metà di chi lavora ha un mestiere senza bottega (campi, barche, cantieri).
- Il contadino (`Profession.CONTADINO`, `Activity.CAMPI`): dall'alba, d'estate con la controra; tre su quattro lavorano in una squadra di al massimo nove sullo stesso campo.
- Le estrazioni a caso per la città restano nello stesso ordine: chi ha un mondo salvato ritrova gli stessi trapanesi.
- `ResidentsFeature.resident(id)` trova anche loro; `Paesani.town(id)` dice il comune.

## Materializzazione (`PopulationDirector`)

Una volta al secondo, lavoro limitato:
1. ripianifica una fetta di residenti (`simulationSlice`);
2. rimuove gli NPC lontani da tutti i giocatori (`despawnRadius`), rientrati in casa o bloccati fuori vista (**dematerializzazione vera**: lo stato vive nel censimento);
3. materializza i residenti con attività all'aperto vicino ai giocatori, **fuori dalla loro vista** (distanza minima e cono visivo), entro il budget per secondo e i limiti globale e per giocatore;
4. fa conversare gli NPC fermi vicini (con pausa minima configurabile).

L'UUID dell'entità coincide con quello del residente: niente duplicati. Le entità non vengono mai salvate nei chunk. Gli incontri delle missioni "fissano" temporaneamente un NPC (`materializeAt`).

Misure (autotest): media ~0,9–1,0 ms per esecuzione, massimo 4,8–6,4 ms, una esecuzione al secondo.

## Comportamento in gioco

Goal: raggiungere il luogo dell'attività (a tappe di ~24 blocchi per i tragitti lunghi), gironzolare sul posto (lungo i punti della passeggiata sul Corso), guardare i giocatori, aprire porte, fuggire se aggrediti. Con `gameplay.npcsInvulnerable` (default) i cittadini non subiscono danni ma ricordano l'aggressione (simpatia −15, fiducia −10) e reagiscono.

### Aspetto, oggetti e gesti (v0.11.0, NC-31, NC-32)
Si mangia e si beve (gesti `MANGIA`, `BEVE`, `BRINDA`): caffè e cornetto al banco la mattina, arancina o pane cunzato a pranzo, granita e gelato nei pomeriggi caldi, calia nei giorni di festa, il cannolo della domenica.

- **Aspetto** (`Aspetto`, `Vestire`, `Guardaroba`, `Abito`): un numero di 64 bit dice sesso, fascia d'età, abito, stagione, cambio e seme; server e client ne ricavano gli stessi strati (corpo, viso, rughe, barba, capelli, vestiti, accessori) con i loro colori. Il client li compone in un'immagine sola per persona (`Ritratti`, al massimo 320 alla volta). Duemila cittadini, nessuno uguale a un altro (`AspettoTest`). Ci si cambia ogni due giorni, secondo la stagione, e al lavoro si porta la divisa del mestiere.
- **Oggetti in testa e in mano** (`Abitudini`, regole pure; `CitizenAccessories` le applica ogni due secondi vicino ai giocatori): secondo mestiere, attività, età, ora, stagione e numero del cittadino.
- **Gesti** (`Gesto`, 51 animazioni scritte da `tools/gen_cittadino.py` dalle clip di Blockbench): un'abitudine che continua, un gesto che si fa una volta, le mani che parlano. `Mimica` dà a ogni battuta il gesto che la accompagna; chi sta fermo accanto a qualcuno gli si gira e chiacchiera, a turno.
- Un evento dà a qualcuno una parte con `CitizenAccessories.part` (abito, oggetti, gesto) e la toglie con `release`: finché ce l'ha, le abitudini lo lasciano stare.

### Seduti sulle panchine (v0.3.0)

Durante la passeggiata un cittadino che si trova vicino al luogo della sua attività può fermarsi su una delle 74 panchine reali (vedi [CITY_GENERATION.md](CITY_GENERATION.md)) entro 18 blocchi: lo fanno soprattutto gli anziani (60% delle volte che ci pensano, contro il 15% degli altri), come i vecchi seduti in piazza. Il cittadino raggiunge il posto libero, si siede guardando la strada (cavalca un sedile invisibile, `SeatEntity`, che gli dà la posa seduta e non viene mai salvato), resta da 30 secondi a poco più di un minuto e mezzo, gira la testa verso chi passa e si alza quando il tempo è finito, quando cambia attività, se deve seguire qualcuno o se si spaventa. Un posto occupato non viene preso da un altro.

### Al loro posto, al chiuso (v0.11.0)

`Premises` (in `world`) legge dalle piante degli edifici i posti di ogni attività e di ogni chiesa: dove sta chi serve, dove aspetta o si siede chi viene, con l'altezza e la direzione. Il calcolo si fa in disparte, perché un edificio grande chiede qualche decimo di secondo; chi lo chiede intanto ripassa.

- Chi va al lavoro, al bar, in trattoria, a scuola, al mercato o in chiesa riceve un posto libero tutto suo (`Seating`), lo raggiunge e ci resta: in piedi dietro il banco, seduto al tavolino, alla scrivania, sul banco. Nessuno divide il posto con un altro.
- Dentro un locale le persone compaiono solo entro 40 blocchi dal giocatore: da più lontano nessuno le vedrebbe, e lasciano spazio a chi sta per strada.
- Nuova attività **in trattoria**: il pranzo della domenica, il sabato sera, qualche impiegato a mezzogiorno. La spesa si fa al mercato o in uno dei dieci negozi più vicini a casa, sempre lo stesso; metà dei pensionati uomini va al circolo invece che al bar, se è entro 500 metri; i giornalisti lavorano in redazione.
- **Anche il giocatore si siede**: clic destro a mano vuota su un posto a sedere; con Maiusc ci si alza.

## I fenicotteri e i gabbiani (`personaggi/fauna`, v0.11.0, E-70)

- `Stormi` è puro e uguale per tutti: quanti fenicotteri ci sono in un giorno (i massimi mensili della checklist della riserva, S. Surdo 2018, e i seicento rimasti dalla primavera del 2026), in quali vasche, che cosa fa ciascuno e dove sta nel suo stormo. Gli uccelli cambiano occupazione ogni quindici secondi, ognuno a un momento suo.
- `Fauna` fa esistere solo quelli entro 104 blocchi da un giocatore (al massimo `fauna.maxFlamingos`, 90, e `fauna.maxGulls`, 26) e li muove a ogni tick. Chi si avvicina a meno di 14 blocchi li fa allontanare, a meno di 8 li fa alzare in volo; accovacciati le distanze si dimezzano, correndo o in auto crescono.
- **Gli altri trampolieri** (fase 15): `Specie` dice di ognuno quanto è grande accanto al fenicottero, in quanti va, a che distanza sta dagli argini e in quali mesi c'è: la garzetta tutto l'anno, la spatola dalla fine dell'estate alla primavera, l'avocetta soprattutto d'inverno, il cavaliere d'Italia da marzo a settembre. `Stormi.altri` li mette ogni giorno in piccoli gruppi vicino agli argini, dove dalla strada si vedono. Tutti hanno le ossa del fenicottero, e quindi le sue clip per camminare, dormire e volare; mangiano a modo loro: spatola e avocetta falciano l'acqua, garzetta e cavaliere aspettano e beccano. I mesi sono quelli della Sicilia occidentale; quanti gruppi ci siano in un giorno è una scelta nostra.
- `Rotta` è la strada di uno stormo in aria: una curva liscia percorsa a dodici metri al secondo, più piano alla partenza e all'arrivo.
- `UccelloEntity` non ha intelligenza propria, non si salva e non si può ferire. Il modello e le animazioni sono quelli del progetto Blockbench, scritti in Java da `tools/gen_fauna.py`.

## La vita che passa (`events/vita`, v0.11.0)
A mezzanotte `Vita` aggiorna l'anagrafe, prima di ogni altra feature che guarda il censimento. Il lavoro è in `Anagrafe`, pura: riceve il censimento, il giorno, le nozze del giorno prima, i posti di lavoro liberi, le famiglie dei giocatori, e restituisce che cosa è successo.

- **Compleanni** (`residents/model/Eta`): il giorno di nascita è un giorno del ciclo, sempre lo stesso, ricavato dal numero della persona; chi nasce nel gioco ha un numero scelto perché il compleanno cada quel giorno. Un ciclo è un anno. Chi cresce diventa più alto; a 6, 11 e 14 anni cambia scuola; a 19 o a 25 cerca lavoro; a 67 va in pensione (le divise a 62, i magistrati a 70, i preti a 75).
- **Posti di lavoro**: chi smette lascia il posto in un elenco; chi cerca prende il più vicino adatto. Nessuna bottega resta senza gente.
- **Nozze**: gli sposi della festa del giorno prima diventano marito e moglie nel censimento e prendono casa: da chi viveva solo, o in un alloggio rimasto vuoto nello stesso palazzo, o in uno in più.
- **Lutti e nascite**: dai cinquant'anni in su, una volta l'anno, con le probabilità vere per età; nascono tanti bambini quanti ne servono perché la città resti grande com'era. Nessuna scena: chi conosceva la persona riceve un messaggio dalla famiglia, e se le voleva bene la città la ricorda come fa con il più anziano (`Lutto`).
- Chi ha una parte nella storia non invecchia; le famiglie dei giocatori e gli affiliati invecchiano ma non muoiono.

Prova: `AnagrafeTest` fa passare 25 anni e controlla che età, famiglie e lavori restino in ordine.

### I compleanni e le festicciole (`Compleanni`, `Festicciola`)
La mattina il telefono ricorda i compleanni di oggi e di domani fra i contatti; gli auguri di persona valgono 4 punti, un regalo di più. Ogni pomeriggio otto bambini al massimo, lontani fra loro, festeggiano in strada: tavolo, torta, palloncini, regali e festone dove c'è posto (sempre con il marciapiede libero davanti), gli amici del vicinato con cappellino e palloncino, genitori e nonni. Alle 17:30 la canzone, le candeline, gli applausi; poi una fetta a testa. Il compleanno del giocatore si sceglie nell'agenda: messaggi la mattina, festa davanti a casa sua o della madre, le candeline aspettano che arrivi.

### Amicizie e litigi (`Legami`)
Chi va allo stesso bar, lavora nello stesso posto o abita vicino fa amicizia; chi abita lontano si perde. Due vicini per volta, quattordici coppie al massimo in tutta la città, smettono di parlarsi per uno di dieci motivi (il posto della macchina, i panni che sgocciolano, la scala prestata…); quando si incrociano si voltano. Passa da solo in 4-12 giorni. Oppure il giocatore ascolta l'uno e l'altro (ognuno ha la sua versione), chiede a tutti e due di fare pace (i testardi e i permalosi vogliono più confidenza) e li porta al bar alle 18:30: stretta di mano, e due persone che se ne ricorderanno.

## Relazioni e memoria

Gli sconosciuti restano anonimi: il nome compare (nella conversazione e sulla targhetta sopra la testa) solo dopo che il giocatore si è presentato, oppure da subito per i familiari assegnati con la scelta del ruolo, che conoscono il giocatore (simpatia e fiducia +60) e sono già nei contatti del telefono.

Per ogni coppia residente–giocatore: simpatia e fiducia (−100..100), numero di incontri, ultimo giorno, nome conosciuto, ricordi recenti (presentazioni, chiacchiere, caffè offerti, acquisti, lavori, aggressioni, pranzi). Influenzano saluti (amichevoli, freddi), opzioni e reazioni.

### Racconti della tonnara (v0.5.0)

Gli anziani pescatori (dai 62 anni) raccontano la tonnara di San Giuliano che non c'è più: il rais che attaccava la cialoma, il lavoro che dava a mezza costa, i ragazzi che non ci credono. Nessuna scena di pesca mostrata; battute da verificare con un parlante.

### Abbanniate al mercato (v0.3.0)

Dalla v0.11.0 anche ogni banco del mercato e delle feste ha le sue grida, secondo la merce (abiti e scarpe, casalinghi e giocattoli, formaggi e olive, calia e torrone), finché è aperto.

Dalle 7 alle 13:30 pescivendoli e fruttivendoli al lavoro gridano la merce in siciliano quando un giocatore passa entro 14 blocchi (`MarketCries`): «Pisci friscu! Ancora vivu è!», «Muluni! Muluni russi comu u focu!», con i sottotitoli. Ogni venditore al massimo una volta ogni mezzo minuto, una voce alla volta vicino a ciascun giocatore. Le grida sono scritte per il gioco e segnate «da verificare» finché non le rivede un parlante.

### Il saluto di rispetto (v0.3.0)

Agli anziani (65 anni e più) il giocatore può rivolgere il vecchio saluto **«Sabbinirica!»** ("mi benedica", oggi raro): una volta al giorno per ciascun anziano vale +3 di simpatia, e la risposta è quella tradizionale, **«Santu e riccu!»**, a volte con un commento sorpreso perché ormai non si usa più. Fonti nello studio [studi/CULTURA_SICILIANA.md](studi/CULTURA_SICILIANA.md).

## Dialoghi

Vedi [docs/ARCHITECTURE.md](ARCHITECTURE.md) e i file `data/trapani_mafia/dialogue/*.json`: ogni battuta ha siciliano, italiano e inglese, condizioni (ore, tratti, professioni, età, sesso, attività, simpatia) e un livello di **certezza** (`comune` / `da_verificare`). `/trapani dialoghi` mostra quante battute attendono la revisione di un parlante. Le battute si possono ampliare con un datapack e ricaricare con `/reload`.

## Lezioni da Napulicraft applicate

Adottato: popolazione da (seed, indice), UUID entità = UUID residente, limiti e budget di spawn, spawn non osservati, intervalli di decisione limitati. Evitato: assenza di dematerializzazione, decine di gestori di tick non coordinati, mappe copiate a ogni scrittura, ordinali salvati su disco, scansioni complete delle entità a ogni tick.

## Il vossìa, i proverbi, i gesti (v0.11.0, fase 11)

- **Vossìa.** A chi ha 70 anni o più si può dire «Comu sta, vossìa?» una volta al giorno: simpatia +2 e una risposta contenta, perché il *vossìa* ormai lo usano in pochi.
- **Proverbi.** A chi ha 60 anni o più si può chiedere «Comu dici u muttu?»: il proverbio è quello del momento (`Detti.of`), nell'ordine: Natale («Natali cu li toi, Pasqua cu cu voi»), Pasqua (la cassata), agosto («Austu riustu, capu d'invernu»), il Comune sotto la commissione straordinaria («U pisci feti dâ testa»), lo scirocco («Sciroccu chiaru e tramuntana scura…»), l'alba («Cu dormi nun pigghia pisci»), il pranzo («Cu mancia sulu s'affuca»), la sera («Russu di sira…»), il bar e il mercato («Unni c'è gustu nun c'è pirdenza»), un figlio lontano («Cu nesci, arrinesci»); altrimenti uno di quelli buoni sempre. Tutti con i sottotitoli e da far rivedere a un parlante del posto.
- **Gesti del giocatore.** `/trapani gesto nzu` (il mento in su: no), `carciofo` (le dita unite: «chi vò?»), `saluto`: chi è entro 24 blocchi lo legge, e il cittadino più vicino risponde con lo stesso gesto.
- **Il colpetto di clacson.** Un'auto che passa piano davanti a un bar con qualcuno seduto fuori dà due colpetti (`clacson_saluto`, fatto da zero, due varianti) e uno di loro alza la mano; ogni auto al massimo una volta ogni novanta secondi.

## Le voci di quartiere (v0.11.0, fase 16)

`dialogue/Voci`: quando succede qualcosa in città (un reato, dall'evento `CRIME_COMMITTED`; un borseggio; un fermo al posto di blocco; la cattura del latitante) lo vede il residente che abita più vicino (entro 80 blocchi): nasce una voce con le sue parole (una chiave e gli argomenti), il testimone e il giorno. Una volta al giorno ogni voce passa a due amici di chi la conosce (l'elenco degli amici del censimento), con un passaggio in più, fino a tre; dopo una settimana si dimentica. Chiedendo «Che si dice in giro?» a chi conosce una voce la si sente come la sa: a zero passaggi «l'ho visto con i miei occhi», a uno «me l'ha detto (il testimone), che c'era», a due «si dice in giro... ma io non c'ero», a tre «chiacchiere»; la credibilità (100, 70, 40, 10%) compare sopra la barra. Le voci vivono nella memoria del server (non nel salvataggio).

## Chiedi in siciliano (v0.11.0, fase 16)

Sotto le opzioni del dialogo c'è una riga per scrivere una domanda libera (fino a 120 caratteri) con il pulsante «Chiedi» (`DialogueScreen`, pacchetto `DialoguePayloads.Ask`). Sul server `Chiedi` la normalizza (minuscole, senza accenti né segni) e la confronta con le parole di ogni opzione, in siciliano, italiano e inglese («comu ti chiami», «come si chiama», «what's your name» portano a presentarsi; «chi si dici in giro» alle voci; «dottore, mi sento male» alla visita, se chi ascolta è medico…), tra le sole opzioni offerte in quel momento: la prima che corrisponde viene scelta come se si fosse premuto il suo pulsante. Le parole corte valgono solo intere. Quello che non si capisce riceve una delle risposte «non ho capito», senza intelligenza artificiale e senza che niente esca dal server.

## Le origini (v0.11.0, fase 16)

Ogni famiglia generata ha un'origine (`Origine`, nel tratto `origine:<codice>` dell'identità): su mille, circa 820 sono di Trapani, 60 del resto della Sicilia, 30 tornate dall'estero o dal Nord, 40 trasferite dal resto d'Italia e 50 nate all'estero (Romania, Tunisia, Marocco, Sri Lanka, Bangladesh, Senegal, Nigeria, Ucraina, Cina, nord Europa); tra chi è nato all'estero nessuno ha più di 64 anni. `Origini.household` sceglie con numeri suoi, dal seme e dal numero della famiglia, così il resto del censimento estrae gli stessi numeri di prima e lo stesso mondo ha le stesse persone; chi ha nomi stranieri non ha ancora un'ingiuria. L'aspetto porta nei bit 14-15 del suo numero le tonalità della pelle dell'origine (`Aspetto.withSkin`: mediterranea, olivastra, scura, chiara): per chi è di Trapani quei bit restano a zero e nessuno cambia. Dal 25 dicembre 2026 capelli, occhi e labbra seguono la tonalità: prima chi aveva la pelle scura poteva nascere biondo. L'origine non decide mai il mestiere, la fede o il carattere. I censimenti già salvati non hanno origini: tutti risultano di Trapani, e i nuovi arrivi (`Traslochi`) le portano.

## Le ultime aggiunte per i paesi (fase 20)

- **La pioggia**: `RoutinePlanner` tiene in casa chi non ha da fare quando piove forte, `Abitudini` dà l'ombrello (nero, rosso o blu) a chi cammina sotto l'acqua.
- **I volontari** (`provincia/Volontari`): due o tre vicini del posto presi tra chi abita più vicino, con il giubbotto giallo; restano finché serve e un giocatore è vicino, poi riprendono la loro giornata. Li usano sacchi di sabbia, autobotte e incendi.
- **Chi è via** (`Paesani.lontani`): una funzione che dice, per ogni persona dei paesi e per ogni giorno, se è altrove. `provincia/Partiti` la usa per i giovani che vivono fuori e per chi lavora dove è chiuso fino a Pasqua. Chi è via non viene pianificato e non occupa la simulazione.
- **La valigia** (`CitizenAccessories.valigia`): chi arriva o riparte per le feste ce l'ha in mano per un'ora e mezza.
- **I compiti dei paesi** (`Paesani.register`): dopo la festa del patrono si chiede a chi ne ha uno da dare; oggi la coda dell'autobotte e quella della banca col furgone, gli anziani davanti all'ambulatorio nelle mattine del medico che sostituisce, il paese al molo quando la nave torna a un'isola.
- **I villeggianti** (`Villeggianti`): fatti quando un giocatore arriva vicino a un paese, tanti quanti ne dice la folla del giorno, al massimo quattro paesi in memoria; programma della giornata come i visitatori della città. **Al mare** (`Bathers.paesano`) e **al fresco** (`FrescoPaesi`) ci va anche chi abita nei paesi.
- **Le abitudini delle case** (`world/live/LotLife.vuoti`): nei paesi le case vuote, quelle delle vacanze e le botteghe chiuse le decide la demografia del comune, non più la quota fissa della città.
