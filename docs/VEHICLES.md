# Veicoli e traffico

Tutti i veicoli sono **generici e senza marchi**; modelli e texture sono creati per il progetto.

Dalla v0.11.0 i veicoli (motorino, utilitaria, motocarro, autobus e il minibus elettrico del centro) sono modelli Blockbench (`tools/gen_veicoli.py` li dipinge e li monta attraverso il Blockbench MCP, scrive `VeicoliMesh.java`, le texture dei quattro colori e quella delle luci; progetti in `art/blockbench/veicoli`):
- i **finestrini sono di vetro**: il modello usa il disegno traslucido, così da fuori si vedono guidatore, sedili e cruscotto. In prima persona il vetro sparisce (niente riflessi davanti agli occhi) e restano cruscotto, volante, montanti e specchi; gli occhi stanno 1,02 blocchi sopra il sedile di `VehicleType`, e `VeicoliMeshTest` controlla che cadano dentro i finestrini;
- le **luci** (`FariLayer`): fari, frecce e fanalini si accendono da soli sui veicoli guidati dalle 18:12 alle 6:48 e con la pioggia. Sono i pixel segnati con opacità 254 nelle texture;
- parti che il gioco accende e spegne: il conducente, l'insegna del taxi, e sul motocarro dell'ambulante il venditore, il carico di frutta con i prezzi e l'altoparlante, l'ombrellone quando è fermo.

## Veicoli dei giocatori

| Veicolo | Posti | Velocità massima (circa) | Prezzo | Dove si compra |
|---|---|---|---|---|
| **Motorino** | 2 (pilota + passeggero dietro) | 33 km/h | € 900 (€ 950 dal ciclista) | concessionari e negozi di bici reali (OSM `shop=car`, `shop=bicycle`) |
| **Motocarro** (il tre ruote delle strade siciliane) | 1 | 25 km/h | € 1.800 | concessionari |
| **Utilitaria** | 2 (guidatore a sinistra) | 45 km/h | € 3.500 | concessionari |

- Si comprano parlando con il commerciante in servizio del concessionario («Compra qualcosa»): si ricevono le **chiavi**.
- **Chiavi** (tasto destro): al primo uso diventano tue; ogni uso **richiama il veicolo** tre passi davanti a te (se il precedente è ancora caricato da qualche parte, viene portato via prima: un veicolo per chiave). Colore scelto a caso al primo uso, poi sempre quello.
- **Guida**: tasto destro sul veicolo per salire; **W/S** gas, freno e retromarcia, **A/D** sterzo (la tenuta cresce con la velocità); si scende come da un cavallo. La guida è simulata dal client di chi guida e inviata al server (come i cavalli di Minecraft): reattiva anche in multiplayer.
- I veicoli non subiscono danni e non mostrano cuori; il proprietario li **mette via** colpendoli da accovacciato.
- Un veicolo altrui senza nessuno a bordo è chiuso a chiave; si può salire come passeggero se guida il proprietario.
- **Investimento**: urtare un pedone a velocità lo spinge di lato ed è un reato (gravità 2) che i testimoni possono denunciare (vedi JUSTICE.md).
- Admin: `/trapani veicolo <motorino|utilitaria|motocarro>` consegna le chiavi.

## Traffico della città

`TrafficDirector` fa circolare auto, motorini, motocarri e autobus sulla **rete stradale reale** importata da OSM:
- solo strade carrabili (niente pedonali, sentieri, scale, strade di servizio); gli autobus solo su strade principali, secondarie e terziarie;
- **corsia di destra**, in mezzo alla corsia che resta tra gli stalli e la riga (`Righe.lane`), **sensi unici** rispettati, agli incroci si prosegue su una strada collegata preferendo andare dritti, inversione a U solo dove è permessa;
- velocità urbane (circa 25 km/h, meno nelle strade residenziali), si fermano davanti a persone, animali e altri veicoli;
- ogni veicolo del traffico ha un **conducente** visibile;
- compaiono fuori dalla vista dei giocatori (40–96 blocchi), al massimo 8 per giocatore e 40 in tutto; spariscono oltre 128 blocchi o se restano bloccati per 30 secondi; non vengono mai salvati e non si possono rubare.

**Chi trova la strada chiusa** (`Manovra`, [NC2-16]): si ferma a guardare, fa marcia indietro, si gira e se ne va; per cinque minuti quasi nessuno riprende quella strada. Davanti a un ostacolo fermo prova due volte a passare sull'altra metà. Chi è in coda dietro ad altre auto non si muove.

## L'ambulante (v0.11.0)

Il motocarro del venditore ambulante (`VehicleEntity.setSeller`) lo guida `events/Ambulante` con lo stesso `PathDriver` di taxi e autobus, a circa 8 km/h: vedi [EVENTS.md](EVENTS.md). Non si ruba, non si compra e non si salva.

## Autobus di linea (v0.3.0, rifatti nella v0.11.0: fase 9 [4])

Le linee sono quelle **vere dell'azienda dei trasporti**, con percorsi e partenze dell'inverno 2026-27 e dell'estate 2026: 17 linee (2, 10, 12, 21-28, 30, 31N, 31R, 200, 201, 202), dai 5,5 ai 28,6 km, fino a Napola, Marausa e Villa Rosina. In più la navetta per l'aeroporto di Birgi, con percorso e orari nostri. `city-data/atm/linee.json` tiene le vie come le scrive l'azienda; `gradlew importBus` ne ricava la strada sulla mappa, punto per punto, e le fermate (`data/trapani_mafia/autobus/linee.json`, letto da `Linee`). `python tools/disegna_linee.py out.png` disegna la rete.

**Orari.** Feriale invernale, feriale estivo (dal 15 giugno al 12 settembre) e festivo: la 24, la 27 e la 12 girano solo d'inverno, la 201 solo d'estate, la 200 e la 202 solo la domenica e nei giorni di festa. La notte dei Misteri le linee 2 e 10 sono **gratis** e vanno avanti fino alle 2:45.

**Gli autobus arrivano quando lo dice l'orario** (`LineBuses`). Vicino a un giocatore (72 blocchi da una linea) il mezzo parte fuori vista, 84 blocchi prima, in tempo per passare al minuto scritto. Dove passano tante linee, e ce ne sarebbe uno ogni pochi secondi, qualche corsa salta: al massimo due autobus vicino a ogni giocatore, tre per chi aspetta alla fermata. Le fermate durano 5 secondi; con il riquadro giallo il mezzo **accosta al marciapiede**. Sopra il parabrezza, di fianco e dietro c'è il numero della linea con il capolinea verso cui va (`InsegnaLinea`).

**Il pollicino**: sulle linee 10 e 12 gira un minibus elettrico a sei posti, con una porta sola e l'onda verde sulla fiancata. Nei paesi lo stesso mezzo ha altre tre livree con la tabella sui bordi del tetto: `BANCA` (blu, lo sportello mobile), `SCUOLABUS` (giallo con la fascia nera, `provincia/Scuolabus`), `NAVETTA` (rossa, i parcheggi del mare, `provincia/Navetta`). `python tools/gen_veicoli.py foto.png minibus` rifà solo il mezzo nominato.

**La gente lo prende** (`Passeggeri`): a bordo ci sono cittadini del censimento che a quell'ora stanno andando lontano, di più all'ora di scuola e a pranzo. Alle fermate scende chi è quasi arrivato, e prosegue a piedi. Chi per strada ha molta strada da fare può fermarsi alla palina, aspettare e salire. Ognuno tiene il suo posto (`VehicleEntity.SEATS`).

**Il terminal**, accanto all'autostazione di piazzale Giovanni Paolo II: quattro stalli con le righe gialle. Gli autobus aspettano lì la loro partenza; chi arriva a fine corsa entra nello stallo libero, fa scendere tutti e riparte con un altro numero. Una palina sola mostra le partenze di tutte le linee.

**Le paline** (`usi/Palina`, tasto destro): i prossimi autobus con i minuti, poi gli orari dei due dopo; in verde quelli già per strada, calcolati dalla loro posizione. C'è scritto quale orario è in vigore, e di notte quando passa la prima corsa. `BusStops` mette una palina a ogni fermata delle linee: 259 in tutto, anche dove la mappa non ne segnava.

- Nei giorni di **sciopero** gli autobus girano solo dalle 6 alle 9 e dalle 17:30 alle 20:30; gli altri restano negli stalli con «Sciopero» sul cartello. Chi è a bordo arriva comunque.
- Quando una strada è chiusa per lavori ogni linea gira per le vie vicine e torna sul suo percorso appena può (`Closures`); dove passa una processione non si manda nessun autobus.
- A fine linea, se al terminal non c'è posto, o lontano da tutti i giocatori, l'autobus scompare; non viene mai salvato.

Test: `LineeTest` (quali linee in quali giorni, attese, notte dei Misteri, terminal), `LineBusesTest` (percorsi e fermate, giro intorno a 77 vie chiuse su 77, stalli), `BusStopsTest`, `UsiTest` (il pannello).

## La funivia per Erice (v0.11.0, fase 9 [1, 16])

La linea è quella di OpenStreetMap (way 933137166): dalla ruota della stazione di valle (via Capua, 40 m) a quella di monte (via delle Pinete, 703 m), 3.057 blocchi. I diciassette piloni stanno dove la mappa li mette, allineati sulla fune; la loro altezza (`Linea.TOWERS`) è calcolata perché le cabine passino ad almeno 3 blocchi dal suolo e sopra i tetti (`LineaTest`). La fune pende tra un pilone e l'altro come un arco di 1.500 blocchi di raggio e si piega sui rulli senza spigoli.

**Le cabine** (`Funivia`): 47, una ogni 200 tick (dieci secondi). Ognuna fa un giro completo in 9.400 tick: 4.700 per salire e altrettanti per scendere, cioè circa quattro minuti di viaggio; sulla fune va a 0,7 blocchi al tick, in stazione a 0,055. Dove si trova una cabina dipende solo dall'orologio: server e client la vedono nello stesso punto senza dirselo. Il client disegna tutte le cabine, la fune, le testate dei piloni, la ruota che gira e le rotaie (`FuniviaRenderer`), anche oltre i chunk caricati, più vicine e più piccole come le navi. Le porte si aprono ai marciapiedi; i passeggeri senza nome (`Funivia.riders`) scendono in stazione.

**Orari**: quelli del 2026, stagione per stagione sul calendario della città; il lunedì apre alle 14. Il maestrale la chiude tutto il giorno, e il giorno 24 del ciclo è chiusa per i lavori alla fune. Dopo l'ultima partenza le cabine finiscono il giro e tornano nel magazzino dietro la ruota di valle; la mattina ne escono una alla volta.

**Salire** (feature `viaggi`): la macchinetta all'ingresso (`biglietteria_automatica`) vende la corsa a 4 € e l'andata e ritorno a 6,50 (tariffa dei residenti in provincia). Davanti a un giocatore, ogni cabina ferma al marciapiede diventa un'entità (`CabinaEntity`) su cui si sale con il biglietto; si muove con lo stesso orologio del disegno. All'arrivo si scende da soli sul marciapiede; accovacciandosi in viaggio si chiudono gli occhi e ci si sveglia all'arrivo.

## Gli aliscafi per le Egadi (v0.11.0, fase 9 [2])

Sette corse al giorno (`Navigazione.HYDROFOILS`, un orario del loro genere, non quello delle compagnie): la prima arriva da Favignana alle 6:36 e riparte alle 7:15, l'ultima arriva alle 20 e torna a passare la notte all'isola. Due posti nel bacino tra il terzo e il quarto pontile della Stazione Marittima, a turno; l'aliscafo entra di poppa e riparte di prua. Fuori dal bacino corre sulle ali: la sua rotta finisce a due chilometri, verso Favignana, dove sfuma nella foschia. Con il maestrale non ce n'è nessuno.

Si sale con il biglietto della macchinetta del terminal (gita in giornata, prezzo indicativo) mentre l'aliscafo è ormeggiato: ci si siede sul ponte di poppa (`AliscafoEntity`, che segue l'orologio come le cabine della funivia). A 650 blocchi dal posto, fuori dal porto, si apre la giornata alle Egadi (`Gite`, `GitaScreen`): la cartolina dell'isola scelta e due righe dagli studi; tornando si è sul molo con la cartolina. Le isole non sono costruite: sono nella fase 12.

## Il treno per Paceco e Marsala (v0.11.0, fase 9 [18])

La linea è quella di OpenStreetMap («Ferrovia Trapani - Palermo (via Castelvetrano)»), dalla fine dei binari della stazione di Trapani fino al bordo della mappa: 10.970 blocchi, Paceco a 4.500 (`Ferrovia`). L'altezza dei binari è quella che il generatore dà alla strada, lisciata. Un treno regionale di due carrozze da 26 blocchi (`tools/gen_treno.py`) va a 2,2 blocchi al tick: da Trapani a Paceco in 2,4 ore dell'orologio della città. Il binario è uno, e i treni si incrociano solo a Paceco, dove ce ne sono due: un giro intero dura 5,5 ore, e le corse sono tre al giorno (`Treni`). Oltre Paceco il treno prosegue verso Marsala e sfuma nella foschia.

Si sale con il biglietto della macchinetta della stazione (prezzo indicativo) mentre il treno è fermo; ci si siede nella prima carrozza (`TrenoEntity`) e si scende alla stazione dopo. Chi resta a bordo oltre Paceco passa la giornata a Marsala (`Gite`), raccontata su una cartolina; la città sarà costruita nella fase 12.

## Sorpasso (v0.3.0)

Dietro un veicolo più lento, dopo poco meno di mezzo secondo, taxi e autobus di linea controllano la corsia opposta (accanto e più avanti): se è libera e non c'è una curva vicina passano gradualmente dall'altra parte, superano e rientrano a destra appena c'è spazio. Davanti a un pedone o in una via stretta con un veicolo che arriva aspettano come prima e, dopo due secondi, passano lentamente.

## Semafori

I semafori stanno dove li segna OpenStreetMap (`highway=traffic_signals`, 29 nel riquadro della città). `SignalPlan` (coperto da `SignalPlanTest`) trova per ognuno la via su cui si trova e la sua direzione, mette il **palo sul marciapiede** (mai dentro un edificio né sulla carreggiata) e raggruppa i semafori a meno di 35 blocchi in un incrocio: quelli lungo la prima via hanno il gruppo 0, quelli della via che incrocia il gruppo 1.
- ciclo di 40 secondi: verde 17, giallo 3, rosso 20; i due gruppi di un incrocio non hanno mai il verde insieme; incroci vicini sfasati di 7 secondi;
- il generatore pianta il `semaforo` (palo, lanterna delle auto, lanterna dei pedoni); il server ne cambia la luce entro 112 blocchi dai giocatori secondo la fase (`SemaforoBlock.show`);
- ogni semaforo ferma solo chi va **verso** l'incrocio (dalla v0.11.0: prima anche chi ne usciva). Se OSM lo segna nell'incrocio stesso, vale per i due sensi;
- il **traffico e i taxi si fermano** con il rosso e il giallo fra 2 e 8 blocchi prima del semaforo della propria via; chi è già sulla linea libera l'incrocio; i veicoli dell'altra via seguono il loro semaforo;
- i chunk generati prima di questa versione non hanno i pali: lì le lanterne non vengono toccate.

## Taxi
**Fuori città** (25 dicembre 2026): i taxi si chiamano anche nei paesi, e per un paese lontano la corsa è un viaggio con il salto di tempo dichiarato, come la corriera. A Marettimo le chiavi della macchina non servono: si gira a piedi. **La cronoscalata** (`provincia/Cronoscalata`, [GIORNATE.md](GIORNATE.md)) mette un numero sulle porte e sul cofano (`NumeroDiGara`).


App **Taxi** del telefono (`TaxiService`, percorsi di `RouteFinder.drive`, coperto da `DriveRouteTest`):
- si sceglie una destinazione: **casa** (se ne hai una), stazione ferroviaria, stazione marittima, Cattedrale, Torre di Ligny, Santuario dell'Annunziata, Mercato del Pesce, Palazzo di Giustizia, ospedale, municipio, Via Fardella; accanto a ognuna la tariffa stimata;
- un'utilitaria **bianca con la luce sul tetto** e il tassista al volante parte da 45–90 blocchi di distanza e arriva per le strade, alla corsia di destra, rallentando in curva e fermandosi dietro a pedoni e veicoli; quando arriva si illumina finché non sali (tasto destro), e aspetta un minuto;
- sali accanto al tassista («Bongiornu! Unni jemu?»), il taxi percorre il **percorso stradale reale**: solo carreggiate, **sensi unici rispettati**; se la via davanti non è ancora caricata aspetta;
- **tariffa a tassametro**: € 4,00 alla partenza più € 1,20 al km percorso con te a bordo, pagata all'arrivo (contanti, poi carta) e registrata nei movimenti; se scendi prima (tasto per scendere) paghi la strada fatta;
- **i taxi sono tre** (`core/Coda`, 25 dicembre 2026): se sono tutti fuori si resta in coda, l'app dice «sei il numero 2» e il taxi parte appena uno si libera, da dove si è in quel momento. Anche altri li chiamano (`Altri`): di più alle ore di punta, il venerdì e il sabato notte, con la pioggia e nei giorni di sciopero, nessuno all'alba. Nella prova, alle sette di sera di un giorno di sciopero si aspetta in media 12 secondi, al massimo 52;
- i percorsi si calcolano fuori dal thread del server; il taxi non viene mai salvato; un taxi per giocatore;
- nei giorni di sciopero degli autobus la corsa costa la metà in più, e il tassista te lo dice (v0.11.0).

## Auto parcheggiate

Lungo le vie carrabili larghe almeno 7 m ci sono auto in sosta (`ParkedCars`, posti calcolati da `ParkingSpots`, coperto da `ParkingSpotsTest`):
- sui viali e nelle vie larghe almeno 10,8 m **dentro gli stalli dipinti**, uno ogni cinque metri e mezzo;
- nelle altre **mezze sul marciapiede**, come d'uso nelle vie di Trapani, così la corsia di marcia resta libera; ai due lati delle vie a doppio senso, rivolte nel verso di marcia del loro lato; nelle vie a senso unico solo a sinistra;
- fuori dagli stalli posti ogni 7 blocchi, mai a meno di 9 blocchi dalle estremità di una via, mai negli incroci né accanto all'imbocco di un'altra strada; un posto con un lampione, una panchina, un albero o un muro di mezzo viene scartato;
- circa un posto su tre è occupato, sempre gli stessi: chi torna in una via ritrova le stesse auto, dello stesso colore (utilitarie, qualche motocarro, qualche motorino);
- esistono solo vicino ai giocatori (entro 72 blocchi, le più vicine prima, al massimo 48 per giocatore e 160 in tutto), spariscono oltre 104 blocchi, non vengono mai salvate; sono chiuse a chiave e non si danneggiano;
- **parcheggi** (v0.11.0): i 114 parcheggi della mappa hanno i loro 8.074 stalli dipinti (`Parcheggi`: file da cinque metri ai lati di corsie da sei, lungo il lato più lungo o la corsia che c'è sulla mappa) e un posto su tre occupato, quasi sempre di muso; quello del mercato di piazzale Ilio si svuota dalle 21 del mercoledì alle 15 del giovedì;
- mai nel riquadro giallo di una fermata;
- disattivabili con `vehicles.parkedCars: false` in `config/trapani-mafia.json` (`vehicles.parkedCarsPerPlayer` per il numero massimo).

## Limiti

Agli incroci senza semaforo la precedenza è a destra per tutti (autobus, taxi e traffico di fondo, `PathDriver.yields`, con il clacson dopo un'attesa); alle rotatorie, riconosciute dalla forma perché la mappa non le segna, chi gira passa prima e chi sta per entrare aspetta (`Rotatorie`, fase 19 [UL-15]); gli stop e i «dare precedenza» sono solo i 31 che la mappa segna. Il veicolo del traffico è un corpo unico (si può attraversare con lo sguardo ma non a piedi: la hitbox è quadrata).

## Le feste di paese in pullman (v0.11.0, fase 11)

Nei giorni delle feste della provincia l'autista dei pullman (un autista della città, sempre lo stesso) aspetta accanto alla stazione e vende il biglietto (€ 8): la mattina per San Vito Lo Capo (lo Sbarco dei Santi, giorno 12 del ciclo), Castellammare del Golfo (la Madonna del Soccorso, 15) e il Cous Cous Fest (19); il pomeriggio per Mazara del Vallo di notte (il Festino di San Vito, 18) e per il presepe vivente di Custonaci (i giorni di Natale tranne il primo). Salire è partire: la giornata è raccontata da una cartolina dipinta per il gioco, con quello che c'è da sapere; chiudendo si torna con il pullman della sera (chi gioca da solo arriva all'ora del pullman, 19:30, le 21 da Custonaci, quasi mezzanotte da Mazara), accanto alla stazione, con la cartolina in tasca (`Feste`, `Gite`).

Al **Cous Cous Fest** si può anche **iscriversi alla gara**: si apre il catino del cùscusu e lo si incoccia davanti alla giuria; con tre porzioni il primo premio della giuria popolare (€ 200), con due il terzo (€ 80), altrimenti un grazie. Poi il pullman della sera.

## I viaggi nella provincia (v0.11.0, fasi 12 e 20)

Dalla fase 20 i paesi ci sono tutti, e un viaggio porta davvero alla fermata di uno di loro: come funziona è in [PROVINCIA.md](PROVINCIA.md#le-corriere-e-i-pendolari-pv-6). Le pagine dei ventiquattro comuni (`memoria/provincia_*.json`, dagli studi) si leggono in viaggio con la cartolina del posto (`tools/gen_cartoline.py`, `tools/sync_provincia.py`). Restano gite di un giorno, con ritorno alla stazione, le feste di paese in pullman.

## Fuori città (v0.11.0, fase 20 [PV-38])

Il traffico va su tutta la provincia: velocità per tipo di strada e per curva, sorpassi, camion in autostrada, trattori con il rimorchio, greggi che attraversano; auto in sosta nei paesi. I particolari sono in [PROVINCIA.md](PROVINCIA.md#le-strade-tra-i-paesi-pv-38).

Dove una strada della provincia è chiusa le auto fanno inversione prima delle transenne; dove si passa uno alla volta aspettano il verde e vanno sull'altra metà (`TrafficDirector.ostacoli`, dato da `provincia/ChiusureInStrada`). Sulle strade piene di buche vanno a tre quarti della velocità, nell'acqua a un terzo (`TrafficDirector.passo`), con l'onda e gli schizzi.

**La cisterna** (`VehicleType.CISTERNA`, `tools/gen_veicoli.py`, fase 20 [PV-14]): autocarro con serbatoio tondo, passerella, scaletta e valvola, in quattro livree (Protezione civile, vino e mosto, olio di oliva, acqua potabile). La prima sta nelle piazze dei paesi senz'acqua (`Soste.register`, per chi ha mezzi che sostano a ore) o la guida il giocatore (`provincia/GiroAutobotte`); non si compra.

**Camion e fuoristrada telonati** (`CAMION_TELONATO`, `FUORISTRADA_TELONATO`, fase 28 [FA-31, FA-41, NC3-234], `tools/mezzi_militari.py`): solo a facce libere, quattro livree ciascuno (due verde oliva, protezione civile, volontari). Il camion porta otto persone, sei sulle panche sotto il telo. Sono mezzi di servizio (`VehicleType.servizio()`): non si comprano, li guida chi li ha ricevuti.

**Il fuoristrada** (`VehicleType.FUORISTRADA`, fase 20 [PV-15]): pick-up con cassone aperto; livree dei volontari antincendio e dei forestali, con serbatoio, naspo e lampeggiante, e due di contadini, che si incontrano nel traffico di campagna.

## Il casco (v0.11.0, fase 16)

Chi va in motorino o in motocarro senza niente in testa (va bene qualsiasi casco o elmo) e passa entro sedici blocchi da un poliziotto, un carabiniere o un vigile riceve la prima volta un avviso a voce, poi la multa di € 83 (articolo 171 del codice della strada), al massimo una volta al giorno (`vehicles/Casco`). In auto e in autobus il casco non serve.

## Carro attrezzi e depositeria (v0.11.0, fase 16)

Ogni mattina alle 6 (`Rimozione`) si guarda dove sono i mezzi dei giocatori: quello che sta fermo dalla mattina prima, senza nessuno a bordo, sulla carreggiata di una via (entro due blocchi e mezzo dalla sua linea), viene portato alla depositeria comunale, il parcheggio più grande vicino al Borgo. Il padrone, se è in città, lo sa dal telefono (Polizia Municipale, la via e le spese). Per risalirci paga € 75 di rimozione; gli altri giocatori lo trovano «sotto sequestro amministrativo». I mezzi in un cortile o in un lotto non si toccano. Il sequestro vive nella memoria del server: dopo un riavvio il mezzo resta in depositeria ma libero.

## Il clacson (v0.11.0, fase 16)

Chi guida un mezzo suona il clacson con il tasto N (prima H, già usato dal pannello del luogo) (modificabile nei comandi, categoria della mod): il colpetto trapanese, più acuto sul motorino e sul motocarro, sentito da tutti intorno; al massimo uno al secondo (`Clacson`, pacchetto `Clacson.Suona`). L'autocarro, la cisterna, la corriera e l'autobus hanno la tromba ad aria (`clacson_pesante`, sintetizzata, si sente a 48 blocchi).

## Danni, guasti e guida prudente (v0.11.0, fase 16)

Il mezzo di un giocatore ha uno stato da 100 a 0 (`VehicleEntity.condition`, salvato). Il server guarda quanto il mezzo si sposta a ogni tick: chi andava ad almeno il 55% della velocità massima e si ferma di colpo (meno di un quinto in un tick) ha fatto un urto, che toglie da 8 a 40 punti, di più quanto più forte andava (`Danni.knock`); frenare da soli non conta. Sotto il 60% il motore fuma dal cofano, più spesso quanto peggio sta; sotto il 35% il mezzo perde forza (fino al 60% della velocità) e circa ogni quarantacinque secondi di guida il motore si spegne per due secondi; a zero è in panne: non parte, lampeggiano le quattro frecce (`FrecceLayer`, con le texture `*_frecce.png` di `tools/gen_frecce.py`) e il triangolo d'emergenza (pezzo nuovo fatto nel MCP di Blockbench da `tools/gen_soccorso.py`) va quattro blocchi dietro, sulla strada.

Dal telefono il numero «Carro attrezzi e officina» (`Numeri.SOCCORSO`) manda il carro attrezzi: dopo mezz'ora porta il mezzo sulla strada davanti all'officina più vicina (le officine sono quelle di OpenStreetMap) e lo ripara; si pagano € 40 più € 1,50 per ogni punto mancante, e il telefono dice dove è il mezzo. Il carro attrezzi è uno solo, anche per chi è rimasto senza benzina: se è con un'altra macchina si aspetta il proprio turno, e un messaggio dice quando tocca (la stessa coda dei taxi e dei Vigili del fuoco, `core/Coda`). Chi porta un mezzo ammaccato davanti a un'officina può chiedere al meccanico «Me lo sistema?»: paga i punti che mancano e il mezzo è come nuovo. Chi guida seicento blocchi in un giorno senza urti e senza investire nessuno guadagna un punto di stima della città, una volta al giorno.

Prove: `DanniTest` (l'urto solo andando forte contro qualcosa, il motore debole che fuma, rallenta e si spegne circa una volta ogni quarantacinque secondi, l'officina che chiede quello che è rotto).

## Le precedenze agli incroci (v0.11.0, fase 16)

Dove non c'è semaforo vale la precedenza a destra. Ogni mezzo della città (traffico di fondo, autobus, taxi) guarda i mezzi in movimento entro dodici blocchi: se la via di uno taglia la sua poco più avanti (il punto d'incontro entro undici blocchi davanti a entrambi, non per chi va parallelo o di fronte, `PathDriver.crosses`) e quello viene da destra, si ferma e aspetta (`PathDriver.yields`). I mezzi dei giocatori non aspettano nessuno, ma i mezzi della città aspettano loro quando arrivano da destra. Se due o più si aspettano a vicenda, dopo quasi tre secondi uno suona il clacson e dopo quattro passa chi ha il numero più basso.

Prove: `PrecedenzeTest`.

## Stop, precedenze e pedoni al semaforo (25 dicembre 2026)

I cartelli «stop» e «dare precedenza» della mappa (`StreetThings`) lasciano un `Obbligo` (dove, verso, se è uno stop): `Segnali` trova quello che chi guida ha davanti, entro cinque blocchi e mezzo, sulla sua strada e per il suo verso. Allo stop ci si ferma un secondo e mezzo anche se non viene nessuno; a tutti e due si lascia passare chi attraversa, da destra e da sinistra; dopo otto secondi si va lo stesso.

`Pedoni` dice a chi cammina se il prossimo passo scende sulla carreggiata davanti a un semaforo che dà via libera alle auto, o sta per darla: `CittadinoNavigation` aspetta sul marciapiede, al massimo un giro del semaforo. Chi scappa, chi segue qualcuno e chi va a un'emergenza passa. Prova: `SegnaliTest`.

## Dove l'ho lasciata? (25 dicembre 2026) [NC3-126, NC3-347]

`Registro` è salvato con il mondo: ogni mezzo di un giocatore scrive dov'è, quanta benzina ha e in che stato è, ogni due secondi e solo se qualcosa è cambiato, e quando il suo pezzo di mappa si scarica. Da lì:

- l'app **«I miei mezzi»** (`PaginaMezzi`): via, comune, distanza, benzina, stato, quanto costa rimetterlo a nuovo, da quanti giorni è lì, e «Portami lì» che accende il navigatore;
- **le chiavi**: entro 48 blocchi il mezzo risponde con due note e le frecce; accovacciati, o da lontano, viene accanto come prima, ma è lo stesso mezzo, con la benzina e i danni che aveva. Se era in un posto non caricato, quello rimasto lì sparisce appena lo si incontra;
- **la depositeria** tiene i mezzi rimossi anche dopo un riavvio, e le chiavi non bastano a tirarli fuori.

Prova: `RegistroTest`, `PaginaMezziTest`.

## Le officine dei paesi (25 dicembre 2026)

`provincia/Officine`: nei quindici paesi che sulla mappa non hanno un'officina ce n'è una inventata, un capannone di lamiera con due campate (ponte sollevatore con un'auto, banco, gomme, compressore; l'altra campata è libera). I posti sono in `officine.json`, cercati da `OfficineTest` (`TRAPANI_OFFICINE=1` per rifarli): terreno in piano accanto a una strada, mai in una piazza. Il meccanico del paese che abita più vicino, o un operaio dove non c'è, ci lavora dalle 8:30 alle 13 e dalle 15:30 alle 18:30, il sabato solo la mattina: gli si chiede «Me lo sistema?» con il mezzo davanti alla porta. Il carro attrezzi porta all'officina più vicina, anche in paese. Pezzi: `tools/gen_officina.py`, progetti in `art/blockbench/officina/`.

## Ritardi, sciopero e l'app «Partenze» (v0.11.0, fase 16)

Gli autobus erano già una funzione dell'orario, e diventano entità solo vicino ai giocatori. Ora `Linee.Linea.departures(giorno)` dà le partenze come vanno davvero: ognuna con il suo ritardo (`ritardo`: sei corse su dieci puntuali, tre da uno a tre minuti, una da quattro a nove, due minuti in più con lo scirocco), e nel giorno di sciopero di `DailyEvents` solo quelle delle fasce garantite (dalle 6 alle 9 e dalle 17:30 alle 20:30). L'orario stampato resta in `scheduled`. Autobus, paline e app leggono le stesse partenze, così quello che dicono è quello che arriva.

L'app **Partenze** del telefono (`viaggi.client.PartenzeApp`) mostra la fermata più vicina con i prossimi autobus (linea, destinazione, tra quanti minuti, quanto è in ritardo), i treni per Paceco e Marsala e gli aliscafi per le Egadi (sospesi con il maestrale), e l'avviso dello sciopero.

Prove: `LineeTest` (le partenze in ordine, nessuna corsa persa in un giorno normale, più di metà puntuali, il ritardo più lungo undici minuti, nello sciopero solo le fasce garantite).

## A bordo: il corridoio, i posti in piedi, i gradini (v0.11.0, fase 16)

L'autobus grande (`VehicleType.AUTOBUS`) ha dopo gli otto sedili sei posti in piedi nel corridoio (`places()`, `place(i)`): i piedi sul pavimento, a sette pixel dal suolo (`Passeggeri.FLOOR`). La gente della città li prende quando i sedili sono pieni — `aboard` riempie l'autobus secondo l'affollamento dell'ora su tutti i posti, così nell'ora delle scuole e degli uffici qualcuno viaggia in piedi —, il giocatore invece sta sempre seduto (`canAddPassenger`: un giocatore sale solo se c'è un sedile libero). `VehicleEntity` è `InPiedi` (residents): chi sta in piedi ha le gambe dritte (`CittadinoRenderer`) e la mano al corrimano con il gesto `REGGE` (`CitizenAccessories`, clip «regge» fatta nel MCP di Blockbench da `tools/gen_cittadino.py`). Il modello (`tools/gen_veicoli.py`) ha i corrimano a soffitto sopra i pali, le maniglie a pendaglio e la gomma a righe del corridoio.

Salire e scendere non è più un salto: chi arriva alla porta di mezzo fa i due gradini fino al pavimento in 14 tick (`Passeggeri.onTheStep`, lungo la porta in modo uniforme e in alto in due scalini addolciti), poi prende il suo posto; chi scende parte dal pavimento dentro la porta e scende i due gradini fino al marciapiede, poi va a piedi. L'autobus aspetta che i gradini siano liberi. Prove: `AutobusAPiediTest`. Anteprime: `tools/preview_autobus.py` (la fermata e il corridoio, senza il gioco).

## Il carro attrezzi che si vede arrivare (v0.11.0, fase 16)

Quando il soccorso stradale chiamato dal telefono (`Danni.call`) arriva dopo la mezz'ora, se un giocatore è entro 96 blocchi `Soccorso.start` mette in strada il carro attrezzi (`CarroAttrezziEntity`, modello e clip «viaggio», «carica» e «inclina» fatti nel MCP di Blockbench da `tools/gen_carro_attrezzi.py`): compare 60 blocchi dietro l'auto lungo la via vera (`world.RoadWalk`, la stessa del furgone dei traslochi), guida a 0,32 blocchi a tick, la sorpassa spostandosi a sinistra (`aside`) e rientra prima di fermarsi 6,1 blocchi davanti; il pianale scivola indietro e scende (30 tick), il verricello porta l'auto sul pianale (90 tick), il pianale risale e il carro riparte per 56 blocchi con l'auto sopra; alla fine l'auto è all'officina riparata, come prima (`plan` dice i tempi). Senza nessuno vicino l'auto va direttamente all'officina. Prove: `SoccorsoTest`. Anteprima: `tools/preview_soccorso.py`.

## I motori (v0.11.0, fase 16)

`tools/gen_suoni.py` compone quattro loop (`engine`: un numero intero di scoppi nel loop, le armoniche dello scarico, il rumore dell'aspirazione reso periodico dal filtro, un battito su ogni scoppio, per il diesel il battito degli iniettori; i loop non hanno sfumature all'inizio e alla fine): `motore_motorino`, `motore_utilitaria`, `motore_motocarro`, `motore_autobus`. Sul client `Motori` dà un loop a ciascuno dei sei mezzi più vicini entro 26 blocchi; il minibus elettrico non si sente. Il tono va da 0,75 a 1,55 con la velocità (il motorino parte più alto, l'autobus sale meno), il volume da un mormorio a pieno; un mezzo fermo da tre secondi senza nessuno alla guida tace. `table()` ora conserva in `sounds.json` le voci della musica di `tools/gen_musica.py`.

## Rotatorie e ore di punta (v0.11.0, fase 19 [UL-15, UL-16])

`Rotatorie`: la mappa non segna le rotatorie, quindi sono le strade che si chiudono su se stesse, piccole (fino a 70 blocchi di diametro), a senso unico e per le auto. Chi sta per entrare (poco fuori dall'anello e diretto verso il centro) aspetta se qualcuno sta girando; chi gira non si ferma per chi viene da destra. Vale per il traffico di fondo (`TrafficDirector`) e per autobus e taxi (`PathDriver`). `ProfiloTraffico` (puro, `data/trapani_mafia/traffico/profilo.json`) dà la quota del traffico di fondo intorno a un giocatore rispetto al tetto di otto veicoli, che resta il massimo: ora per ora nei giorni feriali e la domenica, la controra d'estate (dalle 14 alle 17, per sei decimi), il sabato sera dalle 20 tutti al lungomare (sette decimi altrove), il pieno entro 80 blocchi da una scuola al suono della campanella (dalle 7:45 alle 8:25 e dalle 12:50 alle 13:20). Prove: `RotatorieTest`, `ProfiloTrafficoTest`, `PrecedenzeTest`. Anteprima: `tools/preview_rotatoria.py`.

## Il carburante (v0.11.0, fase 19 [UL-21])

`Carburante` (puro): il serbatoio di motorino, motocarro e utilitaria (7, 10 e 40 litri), il consumo (3, 5 e 6 litri ogni cento chilometri, moltiplicato per `vehicles.fuelFactor`, 10 di partenza, perché il calendario del gioco è compresso), l'autonomia, la riserva sotto il 15%, il prezzo al litro (circa 1,85 euro, qualche centesimo in più o in meno ogni settimana, cifra del gioco dichiarata). Gli autobus e i taxi non contano. `VehicleEntity` tiene i litri nel salvataggio (`carburante`): salendo li dice con l'autonomia, avvisa della riserva una volta, e a secco il mezzo rallenta fino a fermarsi. `Distributori`: ai punti FUEL della mappa entro 56 blocchi da un giocatore mette una volta due colonnine senza marchio (`colonnina_carburante`, `tools/gen_carburante.py` nel MCP di Blockbench), sotto la pensilina della stazione quando c'è, altrimenti nel piazzale. Un clic fa il pieno al proprio mezzo entro sette blocchi, fin dove arrivano i soldi, con il tic del contatore. Da accovacciati si compra la tanica da cinque litri (`tanica_benzina`), che si versa con un clic sul mezzo. Si spegne tutto con `vehicles.fuel`. Prove: `CarburanteTest`. Anteprima: `tools/preview_carburante.py`.

## La patente e l'autoscuola (v0.11.0, fase 19 [UL-22])

`Patente` (puro) legge `data/trapani_mafia/patente/patente.json` e `quiz.json`: il patentino AM per motorino e motocarro, la patente B per l'utilitaria (che vale anche per il motorino, come quella vera), l'età di ciascuna, le cifre di iscrizione, guide ed esame; l'esame di teoria di dieci domande vero/falso con al massimo un errore (le domande sono scritte dal progetto, non il quiz ministeriale); il foglio rosa valido ventotto giorni (un ciclo del calendario, l'anno della città) con due prove pratiche; il percorso della prova (`route`: una tappa per ogni quarto di bussola tra 26 e 64 blocchi dalla scuola, girando, la seconda è lo STOP, l'ultima il ritorno); il punteggio dell'esaminatore (`Prova`: strisce 1, marciapiede 2, urto 2, STOP 2, a quattro si è respinti; pedone investito, discesa dal mezzo e tempo scaduto respingono subito). Le regole vere (trenta domande con tre errori, dodici mesi, sei ore di guida, art. 116 del Codice della strada) sono dette nel file e ridotte al tempo del gioco, da verificare.

`Autoscuola`: il posto «Autoscuola Libeccio» (`world/gen/OurPlaces`, l'ultimo dei desideri perché gli altri non cambino piano terra), l'istruttore (un impiegato della città sempre lo stesso) alla porta negli orari, le opzioni del dialogo (iscrizione, teoria con le domande una alla volta, guida, esame), il foglio rosa e la tessera della patente (`foglio_rosa`, `patente_guida`, con icona e modello in mano), l'auto della scuola (`VehicleEntity.setSchool`: il cartello, la striscia e l'istruttore del modello `utilitaria`, `tools/gen_veicoli.py`), le tappe con la colonna di luce e la barra con via, distanza e freccia, il casco prestato per il motorino. I giocatori senza la patente giusta possono guidare, avvisati quando chiamano il mezzo con le chiavi; il posto di blocco dei carabinieri (`PostoDiBlocco`) e i vigili in servizio (`civic/ControlliPatente`, una volta al giorno, una volta su tre) li fermano: verbale di 5.100 euro senza riduzione (`civic/Verbali`) e fermo del mezzo alla depositeria (`Rimozione`). Nel traffico, negli orari della scuola, un'utilitaria su diciotto è una guida con un allievo. Si spegne tutto con `vehicles.licence`. Prove: `PatenteTest`. Anteprima: `tools/preview_patente.py`.

## I tamponamenti e la constatazione amichevole (v0.11.0, fase 19 [UL-24])

`IncidenteLieve` (puro): l'esito di un urto dalla velocità relativa (sotto 6 km/h niente, poi danni, da 28 km/h un ferito lieve una volta su tre, mai di più), i punti di danno (da 6 a 30), chi ha colpa (chi si avvicinava molto più dell'altro; tutti e due quando si avvicinavano uguale), la casella del modulo CAI (8, tamponava nello stesso senso e nella stessa fila; 17, non osservava la precedenza; 1, in sosta), le multe (distanza di sicurezza 42 euro, precedenza 167, mancata fermata dopo un incidente con soli danni 302: da verificare), la classe di merito (si parte da 14, due peggio per un sinistro con colpa, invariata con la colpa a metà), il risarcimento, la probabilità di un tamponamento tra auto del traffico in un'ora (al più una su cinque, di più con la pioggia e il traffico).

`Incidenti`: il controllo dell'urto mentre un giocatore guida il proprio mezzo (`VehicleEntity.paceX/paceZ` dà il passo di ogni mezzo, anche di quelli che muove la città), il suono `tamponamento` (`tools/gen_suoni.py`), l'auto del traffico fermata dove sta (`TrafficDirector.hold`) con le quattro frecce (`VehicleEntity.setIncident`) e il triangolo, il suo conducente fatto comparire accanto (`PopulationDirector.materializeAt`); il dialogo con lui (constatazione amichevole, vigili, scuse), il modulo `constatazione_amichevole` in tasca con via, giorno, veicoli e casella, il vigile che arriva a piedi e scrive il verbale (`civic/Verbali` attraverso `Incidenti.TICKETS`), la fuga dopo 40 blocchi, il biglietto sul parabrezza dell'auto in sosta, la scena di due auto del traffico tamponate vicino ai giocatori con i conducenti e il vigile, la riga dell'app «Viabilità». Prove: `IncidenteLieveTest`. Anteprima: `tools/preview_incidenti.py`.

## Le bici del lungomare (v0.11.0, fase 19 [UL-25])

`VehicleType.BICI`: la bicicletta (`tools/gen_veicoli.py`, `bici()`: telaio senza canna, ruote a raggi trasparenti, cestino di vimini con il fanale, sella a molle, portapacchi; la prima livrea è quella del noleggio con la cassetta, le altre tre sono bici della città; il ciclista ha le gambe calcolate fino ai pedali, i pedali stanno fermi come quando si lascia correre). Pedala: niente motore (`Motori`), niente carburante (`Carburante.counts`), niente patente (`Patente.needed` non la chiede), niente danni da urto né tamponamenti.

`Ciclabile` legge dai muri del lungomare (`world/Lungomare.walls`) la ciclopedonale del Lungomare Dante Alighieri, spostata dentro il muro di un metro e sessanta (il marciapiede rosso), e vi mette le quattro stazioni con la direzione della strada. `BiciNoleggio` (puro): sblocco 50 centesimi, 5 centesimi al minuto del gioco, al più 8 euro al giorno, 5 euro per il recupero di una bici lasciata fuori, la riconsegna entro quattro blocchi e mezzo da una stazione. `Bici`: il totem `stazione_bici` (`tools/gen_bici_stazione.py` nel MCP di Blockbench) e le tre bici in fila al bordo del marciapiede vicino ai giocatori, il noleggio con un clic e gli avvisi sul telefono, la riconsegna, il recupero dopo un'ora e mezza del gioco o lontano, i ciclisti della città sul percorso (due la mattina presto e il tardo pomeriggio, uno di giorno) che rallentano e suonano il campanello (`campanello_bici`, `tools/gen_suoni.py`) a chi è davanti. Prove: `BiciNoleggioTest`, `BiciStazioniTest` (sui dati veri). Anteprima: `tools/preview_bici.py`.

## I monopattini elettrici (v0.11.0, fase 19 [UL-25], fase 32 [AD-19])

`MonopattinoNoleggio` (puro): la tariffa dell'inventata «Monopattini Zefiro» (un euro lo sblocco, dieci centesimi al minuto del gioco, tetto di dieci euro al giorno, cinque in più se lasciato fuori), i dodici stalli e il suolo. Gli stalli sono sui marciapiedi di vie vere (via Ammiraglio Staiti, viale Regina Margherita, tre in via Fardella, via Pepoli, via Palermo, via Osorio, via Virgilio, via Mazzini, via Marsala, il lungomare), nel primo posto libero da case e carreggiate.

`Monopattini`: vicino ai giocatori il cartello e tre monopattini in fila; un clic li sblocca. Il casco del noleggio esce dal bauletto e va messo in testa: è obbligatorio, e `Casco` fa la multa anche qui (50 euro). Sul marciapiede, sotto gli occhi di un vigile o di un agente, prima l'avviso e poi 50 euro. Nelle vie pedonali il mezzo rallenta da solo a passo d'uomo (`limit`, uguale su client e server). Sul basolato e sui ciottoli chi va oltre metà della velocità rischia di cadere, il doppio con la pioggia: un punto di danno col casco, cinque senza.

Chi guida sta in piedi: `VehicleEntity.standing` lo dice e due mixin del client (`AvatarRendererMixin`, `PlayerModelMixin`) tolgono la posa seduta e mettono le mani sul manubrio. Il ronzio è `motore_monopattino`. Sulla ciclabile di via Fardella un ciclista su quattro è in monopattino.

Prova: `MonopattinoNoleggioTest`. Anteprima: `tools/preview_monopattini.py`. Limiti: la posa nel gioco non è stata ancora vista; targa e assicurazione non si simulano; cifre del gioco.

## I mezzi a facce libere (v0.11.0, fase 15)
Trentaquattro mezzi, con i due telonati della fase 28 e il `pianale` del marmo (25 dicembre 2026: carico di un blocco o vuoto, due colori): `utilitaria`, `motorino`, `bici`, `monopattino`, `motocarro`, `fuoristrada`, `trattore`, `autopompa`, `autoscala`, `autobottepompa`, `autogru`, `carro_soccorso`, `mezzo_aeroportuale`, `furgone_vvf`, `fuoristrada_vvf`, `autocarro`, `cisterna`, `autobus`, `minibus`, `corriera` (tipi di `VehicleType`); `autobotte`, `carro_attrezzi`, `cestello`, `compattatore`, `spazzatrice` (`vehicles`); `camion_porto`, `furgone_traslochi`, `furgone_corriere` (`events`); `escavatore`, `rullo` (`civic`).

Più dodici tra barche, treno e aerei: `crociera`, `traghetto`, `aliscafo`, `peschereccio`, `carrozza`, `aereo`, `caccia` (`world`); `gozzo_regata` (`events`); `gozzo` (`arredi`); `elicottero`, `anfibio`, `gommone` (`provincia`).

### Come si disegnano
- `python -X utf8 -P -E tools/gen_mezzi.py [nome...]` scrive `meshes/<nome>.json`, le texture, le luci (e le frecce per i tipi di `VehicleType`) e il progetto in `art/blockbench/mezzi`. Tutti insieme: circa mezzo minuto.
- Unità di un sedicesimo di blocco, fronte verso −z, disegni a 32 pixel per metro. Le forme stanno in `mezzi_piccoli`, `mezzi_pesanti`, `mezzi_furgoni`, `mezzi_persone`, `mezzi_lavoro`, `mezzi_acqua` e `mezzi_aria`; il corredo comune è `mezzi_comuni` sopra `mesh_bb`:
  - `Guscio`, un corpo uguale sui due lati (pianta, altezza, quanto rientra, quanto è inclinato il parabrezza, passaruota); `Abitacolo`, la cabina di un'auto con montanti e vetri; `Lorry`, la cabina di tutti i camion; `Furgone`; `Autobus`;
  - `asta`, `tornio`, `carena`, `sagoma`, `lastra`, `parafango`, `cuscino` per i pezzi; `persona` con le braccia in due segmenti che arrivano a ciò che tengono; `casco`.
  - `scafo` (`mezzi_acqua`): larghezza, chiglia e bordo lungo la nave, senza fessure tra fianco e prua; i ponti e le finestre delle navi restano quelli di `gen_navi`, presi con `Senza`, che salta i pezzi rifatti. Le finestre accese sono scure di giorno (`GIORNO` in `gen_mezzi`).
  - `fusoliera`, `piano`, `elica` (`mezzi_aria`): l'osso `<nome>_disco` è il disco trasparente di ciò che gira in fretta.
- **Scritte**: `lettera` usa l'alfabeto cinque per sette di `caratteri.py`. I pixel per unità della scritta devono dividere quelli del disegno, altrimenti le lettere si rompono.
- **Livree**: il modello è uno, quello della prima. Ciò che una livrea non ha va disegnato con `NIENTE` (trasparente) e non saltato: il generatore si ferma se due livree non occupano gli stessi posti nel foglio. Nei modelli a scatole questo errore c'era, ed è corretto: corriera, fuoristrada, bici e monopattino avevano i pixel sbagliati nelle livree dopo la prima.

### Nel gioco (`core` client, `mesh`)
- `MeshParts.carica` costruisce le ossa con gli stessi nomi del modello a scatole. Se il file manca o non si legge si usa quello: per tornare indietro basta togliere `meshes/<nome>.json`.
- `Passata`: prima il corpo, poi i soli vetri (e l'acqua). A ogni fotogramma si riordinano per distanza solo quelle poche facce [NC3-203].
- `Rullata` e `Ruote`: quanta strada ha fatto il mezzo e come curva, lette sullo schermo dalle posizioni. Ogni ruota gira secondo il suo raggio, anche in retromarcia; sterzano le ruote davanti, oppure il manubrio con la forcella (osso `gira`), insieme al volante (osso `corona`). Bici, motorino e monopattino si piegano in curva, e il giocatore con loro.
- `Mezzo`: i mezzi che muove la città, con le clip di prima, le luci accese la sera e chi guida che sparisce mentre scarica. Oltre 48 blocchi (`Mezzo.LONTANO`) si disegna il modello a scatole [NC3-205].
- `Corpo`: ciò che si disegna senza un'entità (navi, treni, aerei, elicottero) o con un renderer suo (i gozzi). Se manca il modello nuovo usa quello a scatole.
- **Le mani** [NC3-209]: il modello scrive dove sono (`prese`), `SulManubrio.braccia` calcola i due bracci del giocatore che guida.
- **Mezzi dei Vigili del fuoco**: solo a facce libere (`VehicleType.soloFacce`, `pompieri()`), moduli in `tools/mezzi_vvf.py`. Scala, gru, serrande e torre faro: `Opera` e `Attrezzi`. Le ossa `lampo_destro` e `lampo_sinistro` sono i lampeggianti accesi. Sirena e precedenza: [POMPIERI.md](POMPIERI.md).

### In salita (fase 32-bis [NC2-14])

`Assetto` (core client, `mesh`) sente il suolo sotto le quattro ruote e inclina il mezzo: muso fino a 0,6 radianti, fianco fino a 0,4, piano piano. Vale per tutti i mezzi, anche per i furgoni e i camion disegnati da `Mezzo`. Chi è a bordo va dove va il suo sedile (`VehicleEntity.inclinato`, solo sullo schermo) e si inclina con lui. Il server non ne sa niente: per lui il mezzo resta una scatola. Prima lo faceva solo chi ha i cingoli ([FORZE.md](FORZE.md)). La salita su cui si va è quella di [STRADE_VERE.md](STRADE_VERE.md).

### Prove e limiti
- `MezziMeshTest` (facce rivolte bene, coordinate dentro il foglio, meno di 2.400 facce, ruote a terra, ossa e ruote con gli stessi nomi, vetri da soli), `MezziAnimatiTest` (le clip dei camion trovano le ossa nello stesso punto; le braccia), `RullataTest`.
- Le anteprime (`tools/figure_bb.py`) mostrano da sole i modelli nuovi al posto dei vecchi, con le stesse clip; `preview_figure.picture(water=True)` disegna il mare.
- Da 181 facce (caccia) a 2.222 (crociera). Il tempo per fotogramma non è stato misurato e niente è stato visto nel gioco: da guardare per primi la piega in curva, le mani sul volante, i vetri di notte e il cambio di modello a 48 blocchi.

## Gli sportelli (fase 15, 25 dicembre 2026)

- `tools/sportelli.py` taglia le porte dalla carrozzeria finita, lungo le righe che sono già disegnate: lamiera, vetro, fodera, maniglia e specchio passano nell'osso `sportello_sx` o `sportello_dx` (il vetro in `vetri_sportello_…`, perché si disegna dopo), con lo spessore della lamiera dove si è tagliato. Le ante degli autobus sono `anta_a_N` e `anta_b_N`, e si piegano verso l'interno.
- `Sportelli` (client) guarda da un tick all'altro chi è a bordo: chi sale o scende apre la porta del suo posto (pari a sinistra, dispari a destra; sugli autobus sempre a destra), che resta aperta circa mezzo secondo, quasi due sull'autobus. Non viaggia nessun pacchetto. Oltre 48 blocchi si vede il modello a scatole, che porte non ne ha.
- `SportelliTest`: si aprono una volta, dal lato giusto, e le hanno tutti i mezzi che devono averle.
