# Telefono

- **Oggetto** `trapani_mafia:telefono`, consegnato alla prima visita (o con `/trapani telefono`). Si apre con il tasto **Y** (configurabile in Controlli → Trapani Mafia) o con il tasto destro.
- **Dati** (`PhoneData`, attachment del giocatore, salvato, copiato alla morte, sincronizzato solo al proprietario): numero (+39 3xx…), messaggi (testo nella lingua di chi scrive, spesso siciliano, con sottotitolo italiano), contatti, notizie del giorno. Dalla v0.11.0 i messaggi di istituzioni, associazioni e aziende (`PhoneService.notify`) sono scritti nella lingua di chi li legge; con la lingua **Sicilianu** sono in siciliano con l'italiano come sottotitolo. Le voci siciliane (famiglia, capi, numero sconosciuto) restano siciliane in tutte le lingue. Con il siciliano la barra di stato mostra la pastiglia «IT»: lei o il tasto **I** mettono l'italiano sotto il siciliano nelle app; il mouse su una voce la mostra in italiano.
- **Operatore**: "Trinacria Mobile" (inventato).

## App

| App | Contenuto |
|---|---|
| Messaggi | messaggi più recenti in alto, mittente, giorno e ora di gioco, sottotitolo; aprendo l'app il server segna i messaggi come letti; **scrivi a un giocatore** (pulsante in cima) e **rispondi** toccando un suo messaggio |
| Missioni | incarichi attivi con descrizione della fase e compenso (app aggiunta dalla feature missioni) |
| Contatti | cittadini a cui ti sei presentato (nome, mestiere, numero) e la tua famiglia (mamma, papà, fratelli e sorelle); solo per loro la targhetta col nome è visibile in gioco; **toccando un contatto lo chiami** |
| Carte, Meteo, Tre Stelle, Quelli di sotto casa, Stagioni, Libretto | la vita di tutti i giorni ([QUOTIDIANO.md](QUOTIDIANO.md)): documenti e scadenze, cinque giorni di previsioni con il lunario, recensioni, chat del quartiere, tre cose da mangiare per ogni mese, il libretto dell'università |
| Portafoglio | contanti, conto, ultimi movimenti con causale e controparte |
| Mappa | la città disegnata dai dati (case, strade, parchi, saline, fondali, rilievo) con i nomi delle vie: si trascina, si ingrandisce con la rotella in sei livelli, e un tocco dice che cosa c'è lì; la tua posizione, gli incarichi, la strada del navigatore (rifatta nella v0.11.0) |
| Guida | le mete dell'Atlante con la loro fonte, i negozi aperti adesso, dove mangiare, salute, uffici, fermate, dove dormire, i preferiti; in cima ciò che c'è **oggi in città**; la ricerca perdona accenti ed errori; da ogni scheda «Guidami», «Mappa», «Portami», e se qualcuno racconta il posto la scheda lo dice (v0.11.0) |
| Notizie | "Gazzetta della Falce" (testata di fantasia: Drepanon, il nome greco di Trapani, significa falce): cinque titoli satirici al giorno (scelti deterministicamente) su vita cittadina e organizzazioni fittizie; in cima le notizie degli eventi (Misteri, festa). Dalla v0.11.0 quasi ogni notizia ha la sua **fotografia** stampata a puntini: i nostri personaggi in posa nella nostra città (`tools/gen_foto_gazzetta.py`, `Foto`). La stessa Gazzetta si legge su carta usando l'oggetto **giornale**, venduto in edicola: prima pagina con la notizia del giorno, e le altre sotto |
| Fascicolo | livello di ricerca, denunce e casellario (feature giustizia) |
| Indagine | il caso aperto, testimoni e indizi (feature indagini) |
| Immobiliare | case libere vicino a te con affitto e prezzo, le tue proprietà e attività (feature immobili) |
| Taxi | destinazioni (casa, stazioni, monumenti, uffici) con la tariffa stimata; chiamata, stato della corsa, tassametro, annullamento (feature veicoli) |
| Memoria | schede documentarie con fonti sulle vittime innocenti delle mafie nel Trapanese, con i luoghi della città a loro intitolati e l'indicazione per andarci |
| Storia | «Trapani che non c'è più»: dieci schede brevi sulla storia della città (Drepanon, la Giudecca, Carlo V e le Mura, l'orologio del 1596, il Teatro Garibaldi, il tram, il 6 aprile 1943, l'alluvione del 1976, l'America's Cup, le saline) con le fonti e, dove il luogo esiste ancora, l'indicazione per andarci (v0.4.0) |
| Comune | bandi per il riuso sociale dei beni confiscati: proponi l'uso (una proposta a testa per bando) e segui lo stato degli immobili già restituiti alla città (feature vita civile, v0.4.0) |

Le altre feature aggiungono app con `PhoneApps.register` e marcatori con `PhoneApps.registerMarkers` (lato client).

### Le app fatte di pagine (`Pagine.app`, `PaginaApp`)
Un'app può essere scritta tutta dal server: un libro di `Pagine` registrato con `app(nome, libro)` e, nel client, una `PaginaApp` con nome, colore e sigla. L'icona è un disegno: si aggiunge in `tools/gen_icone_telefono.py` con lo stesso id dell'app; la sigla resta solo per chi non ce l'ha. Il client manda `Tocca` quando l'app si apre o si preme un tasto; il server risponde con `Schermo` (la pagina) e `Numero` (il numeretto sull'icona). Un'azione che finisce con `*` porta con sé quello che è scritto nel campo in alto; una pagina con la barra nel nome (`agenda/compleanno`) sta dentro un'altra e la freccia torna indietro.

**I pulsanti** si ascoltano solo se stanno sull'ultima pagina mandata a quel giocatore (`Pagina.offre`), nell'app e sui fogli (`Pagine.mostra`). L'azione può portare davanti il nome del libro («dama:basta») o no («basta»): al libro arriva uguale. Se finisce con `*`, prende quello che è stato scritto nel campo.

- **Agenda** (`phone/Agenda`, `events/vita/PaginaAgenda`): le feature che conoscono un giorno e un'ora si registrano come `Fonte` (missioni, processo, acquisto della casa, feste, contatti) o scrivono una nota con `Agenda.segna` (gli inviti a nozze). Il giocatore scrive promemoria («18:30 dal barbiere») per oggi, domani o fra una settimana. Avviso la mattina e un'ora prima.
- **Gruppi** (`events/vita/Gruppi`, `Copione`): la famiglia scrive una piccola conversazione al giorno, il condominio una ogni due (per chi ha casa in città), 22 in tutto, sempre in tre lingue; si risponde scegliendo fra due frasi e qualcuno replica. I gruppi fra giocatori tengono le ultime 30 righe, 12 persone, 8 gruppi a testa, con gli stessi limiti dei messaggi.
- **Pizzini** (`events/vita/Cassetto`): ogni pizzino letto resta come foto. Chi viene arrestato con le foto nel telefono porta fino a tre prove in più al processo.

## Messaggi tra giocatori

- Il pulsante «Scrivi a un giocatore» apre una schermata con i **giocatori collegati** (nome e numero) e un campo di testo di 240 caratteri; toccando un messaggio di un giocatore si risponde nella stessa conversazione.
- Il destinatario riceve il messaggio nel telefono con suono e avviso; chi scrive ne conserva una copia («→ Nome»). Un telefono di un giocatore scollegato è «spento o non raggiungibile».
- Protezioni: niente codici di formattazione né caratteri di controllo, al massimo un messaggio ogni 1,5 secondi e 12 al minuto; come i sussurri di Minecraft, i messaggi compaiono nel log del server.

## Telefonate

Toccando un contatto parte la chiamata: squilla per un paio di secondi, poi il cittadino risponde con una battuta dell'argomento `phone_call` adatta all'ora (al lavoro richiama più tardi, al mattino prende il caffè, di sera propone la passeggiata sul Corso), in siciliano con il sottotitolo. Di notte (23–6) chi non ha confidenza spesso non risponde, chi risponde è mezzo addormentato. Un numero di un residente scomparso non è raggiungibile. Una chiamata al giorno rende il rapporto un po' più caldo (+1 di simpatia).

**Onomastici** (v0.7.0): dopo le 7 del mattino il **Calendario** del telefono scrive di chi è l'onomastico tra i contatti (`NameDayWishes`, date in `core/NameDays`: calendario romano e uso siciliano, nel ciclo di 28 giorni). La chiamata di quel giorno porta gli auguri: il contatto ringrazia con una battuta dell'argomento `name_day_call` e la simpatia sale di 3 invece di 1. Di persona, con chi conosci di nome, il dialogo offre «Tanti auguri!» (argomento `name_day`), una volta sola nel giorno.

## Chi scrive

- Trinacria Mobile: benvenuto e numero.
- La mamma (residente reale del censimento): arrivo, inviti a pranzo, delusione se non vai.
- Capi delle organizzazioni (inventati): convocazioni, rimproveri per i ritardi.
- Maresciallo (inventato): turni.
- I commercianti per cui hai lavorato: ringraziamenti.
- Il Calendario: gli onomastici dei contatti (v0.7.0).
- L'Associazione antiracket «Spalla a Spalla» (inventata): chi ha denunciato, l'udienza, l'esito (v0.7.0).

## Non ancora implementato

Chiamate in uscita dei cittadini verso il giocatore, gruppi, inviti e appuntamenti in agenda, fotocamera, banca con bonifici, modello 3D animato in mano.

## I numeri utili e la mamma (v0.11.0, fase 16)

Al primo ingresso in città il telefono ha già due numeri: **112 · Numero unico di emergenza** e **Sportello Antiracket**. Chiamarli non fa sentire una voce registrata: chi risponde fa succedere qualcosa (`core/Numeri`, mappa numero → risposta, riempita dalle feature che possono rispondere; `PhoneCalls` la consulta prima dei contatti normali).

- **112** (justice): la centrale prende la posizione e manda la pattuglia più vicina (`PatrolDirector.request`), come la richiesta dalla centrale.
- **Sportello Antiracket** (civic, `Sportello`): un volontario di «Spalla a Spalla», un pensionato tra i 60 e gli 80 anni fuori dalle organizzazioni, il più vicino entro 600 blocchi, cammina fino al punto della chiamata (un impegno nel programma del giorno, per un'ora e mezza di gioco). Quando arriva a meno di otto blocchi da chi ha chiamato si presenta; se lì vicino (20 blocchi) c'è una bottega con qualcuno al banco che non è nel comitato contro il pizzo, ci parlano insieme e la bottega entra nel comitato. Chi se n'è andato riceve un «è passato ma non l'ha trovata».

**La mamma** (events, `Mamma`): la madre della famiglia che ogni giocatore ha in città dalla scelta del ruolo (`FactionsFeature`, la stessa del «Pranzo dalla mamma» del primo giorno). La domenica alle 10:30, se il giocatore è entro 700 blocchi e non è in un procedimento, chiama: pranzo alle due a casa sua, con la via. Una barra in alto si consuma fino alle 14 e diventa rossa dopo; chi arriva alla porta in tempo mangia (fame piena), porta via le busiate al pesto e tre cannoli e lei gli vuole più bene (+5); chi arriva entro le 15:30 mangia freddo (+2); chi non arriva riceve il messaggio «T'aspittavu» (−2). Chi non ha ancora scelto il ruolo non ha ancora una famiglia, e nessuna chiamata.

## Primi passi e scambio dei numeri (v0.11.0, fase 16)

**Primi passi** (events, `PrimiPassi`, app `PrimiPassiApp`): sei cose che si spuntano da sole quando si fanno davvero, controllate ogni due secondi: un caffè (la statistica d'uso dell'oggetto), presentarsi a qualcuno (un residente tra i contatti, la famiglia esclusa), la passeggiata sul Corso Vittorio Emanuele (entro 30 blocchi dalla via), un'arancina, l'autobus (a bordo di un autobus o di un minibus), il mare dalle Mura di Tramontana (tra il Bastione Imperiale e il Bastione Conca). Il segno sul telefono e un suono a ogni passo; alla fine una cassatella. I passi fatti stanno nel giocatore (`PRIMI_PASSI`, sincronizzati al client).

**Scambio dei numeri** (`Scambio`): `/trapani numero <giocatore>` a meno di sei blocchi; l'altro riceve «[Dai il numero]» e ha un minuto per accettare con un clic. Ognuno trova l'altro nei contatti («Giocatore · messaggi»): toccarlo apre la scrittura del messaggio, non una chiamata.

## Il diario (v0.11.0, fase 16)

L'app **Diario** (events client, `DiarioApp`) non salva niente: legge quello che il gioco sa già del giocatore (allegati sincronizzati al client) e lo racconta come una pagina. Il ruolo e la famiglia in città; la stima della città e della giustizia in parole (da «pessima» a «ottima»); le cose portate a termine e quelle andate storte (lo storico delle missioni); la parola data mantenuta e mancata (i favori); le condanne; la sorveglianza speciale con il suo ultimo giorno, il debito con il Fondo antiusura, la white list; i primi passi; gli ultimi cinque movimenti del portafoglio con la causale.

## Tele Drepano (v0.11.0, fase 16)

L'app **Tele Drepano** (events client, `TeleDrepanoApp`) è la TV locale inventata: il palinsesto del giorno con il programma in onda evidenziato. Segue la città: il meteo dice dello scirocco nei giorni di scirocco, alle 17 c'è la partita del Granata Falce nei giorni di partita (altrimenti il viaggio nei quartieri), la sera della festa la lunga notte in diretta invece del film. Durante il telegiornale (13:30 e 20) l'app mostra i primi tre titoli della Gazzetta del giorno.

Il palinsesto sta in `events/TeleDrepano` e vale anche per i **televisori** di case, bar e circoli (NC3-130, 25 dicembre 2026): sullo schermo c'è il canale del programma in onda (`tools/gen_canali.py`, `events.client.Canali`: telegiornale, meteo, partita, film, strada); un clic dice che cosa danno, un secondo entro tre secondi spegne. La partita del Granata comincia alle 15 e il punteggio sullo schermo è quello di quel minuto (`core/Granata.gol`): al gol chi guarda esulta. Prove: `TeleDrepanoTest`.

**La lingua dei messaggi.** Quando un cittadino scrive, il testo è in siciliano e il sottotitolo nella lingua di chi legge: `PhoneService.detta(giocatore, mittente, chiaveMittente, chiave, parole…)` prende la chiave dalle tre lingue. Nessun messaggio ha più il testo scritto nel codice.

