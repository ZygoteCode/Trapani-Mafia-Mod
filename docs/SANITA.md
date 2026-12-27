# Ospedali, 118 ed elisoccorso (fase 27)

Codice in `src/features/sanita` (package `it.trapanimafia.sanita`), l'ultima delle parti: può usare tutte le altre, nessuna usa lei. Dati in `data/trapani_mafia/sanita`. Studio: [studi/OSPEDALI_118_ELISOCCORSO.md](studi/OSPEDALI_118_ELISOCCORSO.md). **Niente di quello che è scritto qui è stato ancora visto nel gioco**: è provato con i test e guardato nelle anteprime.

## Regole che valgono ovunque
- La medicina è quella di una sala d'attesa: niente farmaci, dosi, procedure, strumenti, sangue. `ContenutiTest` ferma le parole vietate in tutti i testi.
- Le istituzioni hanno il loro nome vero, le persone sono tutte inventate, i mezzi e gli arredi non hanno marche né stemmi.
- Il soccorso arriva sempre. Nessuno muore, nessuno perde niente.
- Livelli, durate, turni e tempi sono ipotesi di gioco: ogni file di dati ha `verificato` e una nota con la fonte.
- Chi tiene un server decide in `config/trapani-mafia.json`, sezione `health`: se in città si sviene invece di morire, e quanta gente si fa male in un giorno. Che cosa non vedere lo sceglie ogni giocatore nell'app Salute.

## Fonti ufficiali usate per i dati
| Dato | Fonte |
|---|---|
| Le 24 postazioni del 118 della provincia, con sigla e via; tipi di mezzo; codici bianco, verde, giallo, rosso; sirena solo con giallo e rosso; basi degli elicotteri | [Linee di indirizzo del 118](https://www.regione.sicilia.it/index%2ephp/system/files/2026-09/Linee%20di%20indirizzo%20118.pdf), Regione Siciliana, settembre 2026 |
| I nomi dei presìdi: Sant'Antonio Abate, Paolo Borsellino, Abele Ajello, Vittorio Emanuele, Santo Spirito, B. Nagar; gli ospedali di comunità di Trapani, Marsala e Salemi | [D.A. n. 1533 del 30 dicembre 2025](https://www.regione.sicilia.it/index%2Ephp/system/files/2026-03/D.A.%20n.1533%20del%2030%20dicembre%202025.pdf), Regione Siciliana |
| I reparti dei sette ospedali e, dove la scheda lo dice, il loro piano | le pagine dell'[ASP di Trapani](https://www.asptrapani.it/servizi/Menu/dinamica.aspx?ID=17704), una per ospedale: vedi [I reparti veri](#i-reparti-veri) |
| Edifici, porte, strade | OpenStreetMap |

Restano ipotesi: quali ambulanze hanno il medico, quanto spesso manca, la cabina delle postazioni, a che piano stanno i reparti di cui la scheda non lo dice.

### I reparti veri

I reparti dei sette ospedali sono quelli delle pagine dell'ASP di Trapani, lette il 27 dicembre 2026 (erano aggiornate tra febbraio e settembre 2026). **Il piano è quello vero dove la scheda del reparto lo dice**; gli altri piani li ha scelti il gioco. Le stanze sono sempre inventate. «Amb.» vuol dire che lì ci sono solo ambulatori e nessuno dorme.

| ospedale | reparti nel gioco | piano vero, dalla scheda | che cosa non ha, e che cosa manca ancora |
|---|---|---|---|
| Sant'Antonio Abate, Trapani ([ASP](https://www.asptrapani.it/servizi/Menu/dinamica.aspx?ID=17704)) | medicina, cardiologia con UTIC ed emodinamica, pneumologia, chirurgia, urologia, rianimazione, ortopedia, neurologia con stroke unit, day hospital oncologico, dialisi, ostetricia e nido, pediatria, otorino, malattie infettive | medicina e cardiologia 1, chirurgia 2 | mancano oculistica, dermatologia, gastroenterologia, chirurgia vascolare e pediatrica, radioterapia, medicina iperbarica, talassemia, neuroriabilitazione. Le schede danno anche oncologia 4, pediatria 6, otorino 7: il corpo del gioco ha cinque livelli, quindi c'è solo l'ordine giusto |
| Paolo Borsellino, Marsala ([ASP](https://www.asptrapani.it/servizi/Menu/dinamica.aspx?ID=17725)) | cardiologia con UTIC, chirurgia, rianimazione, urologia, oculistica, ortopedia, neurologia, ospedale di comunità, medicina, dialisi, pneumologia, ostetricia e nido, day hospital oncologico, pediatria, riabilitazione, otorino, malattie infettive | cardiologia a terra, chirurgia 1, ortopedia e neurologia 3, ostetricia e nido 5, pediatria e riabilitazione 6, otorino e infettive 7 | niente emodinamica né stroke unit. Mancano chirurgia plastica e toracica, gastroenterologia, endocrinologia |
| Abele Ajello, Mazara ([ASP](https://www.asptrapani.it/servizi/Menu/dinamica.aspx?ID=17721)) | radioterapia, chirurgia, rianimazione, pediatria, ostetricia e nido, ortopedia, medicina, neurologia, day hospital, cardiologia con UTIC, riabilitazione | pediatria 1, nido 2, medicina 3 | niente emodinamica né stroke unit. Ematologia e terapia del dolore stanno nel day hospital |
| Vittorio Emanuele II, Castelvetrano ([ASP](https://www.asptrapani.it/servizi/Menu/dinamica.aspx?ID=17724)) | cardiologia con UTIC ed emodinamica, dialisi, ortopedia, oculistica, neurologia (amb.), chirurgia, rianimazione, pediatria, ginecologia, medicina, day hospital | chirurgia 3, pediatria 4 | non ci si nasce: il punto nascita è passato a Mazara [nell'aprile 2021](https://www.lasicilia.it/news/cronaca/1125252/castelvetrano-mancano-i-pediatri-chiude-punto-nascite-dell-ospedale.html) e non risulta riaperto |
| San Vito e Santo Spirito, Alcamo ([ASP](https://www.asptrapani.it/servizi/Menu/dinamica.aspx?ID=17718)) | cardiologia riabilitativa, urologia, ginecologia (amb.), chirurgia, rianimazione, medicina, ortopedia, pediatria (amb.) | cardiologia riabilitativa e urologia 1, chirurgia 2, medicina 3 | |
| Vittorio Emanuele III, Salemi ([ASP](https://www.asptrapani.it/servizi/Menu/dinamica.aspx?ID=17723)) | medicina, lungodegenza, ambulatori, ospedale di comunità, riabilitazione, geriatria, chirurgia di giorno | ambulatori 2 | per le urgenze ha un presidio territoriale di emergenza (PTE), non un pronto soccorso: lo dice l'insegna, e chi è in pericolo viene portato altrove. Nella realtà è al secondo piano, nel gioco a terra |
| Bernardo Nagar, Pantelleria ([ASP](https://www.asptrapani.it/servizi/Menu/dinamica.aspx?ID=17719)) | medicina, ginecologia, pediatria (amb.), chirurgia, dialisi | | sull'isola non si nasce: il punto nascita lo [chiedevano indietro](https://www.lasicilia.it/news/politica/3061883/mattarella-a-pantelleria-gli-italiani-nutrono-affetto-per-quest-isola-la-richiesta-ridateci-il-punto-nascita.html) ancora nel luglio 2026. Manca la camera iperbarica |

**Dove si porta chi sta male** (`reti` in `sanita/presidi.json`) è del gioco, costruito su questi reparti: l'ictus solo dove c'è la stroke unit (Trapani), il cuore dove c'è l'emodinamica (Trapani e Castelvetrano), chi sta per partorire dove si nasce davvero (Trapani, Marsala, Mazara), chi va operato in fretta dove ci sono i chirurghi (tutti tranne Salemi).

Dove sono i dati: `piani`, `senza` (le stanze che lì non ci sono) e `diurni` (i reparti di soli ambulatori) in `city/ospedali.json`; `reti`, `reparti`, `pte` e il giorno del controllo (`reparti_visti`) in `sanita/presidi.json`; gli ospedali dove si prenota in `sanita/territorio.json`. Le tabelle negli atri si ridisegnano da sole: `python tools/gen_sanita_fuori.py`, poi `python tools/blockbench_mcp.py porta sanita_fuori` e `python tools/sync_arredi.py`.

## La salute di un giocatore (`Condizione`, `ModelloSalute`, `Salute`, `SaluteServer`)
- Venti condizioni in parole semplici (`condizioni.json`), ognuna con il numero del triage da 1 a 5. Una sola alla volta: conta la più grave.
- Da dove vengono: una caduta, un urto (il casco conta), il fuoco, l'acqua, una ferita, la fame. Caldo, cibo, mare e il resto arrivano con i blocchi successivi.
- Le ore fanno il loro corso: una botta passa da sola, un colpo di calore trascurato diventa uno svenimento, una frattura non passa finché qualcuno non la guarda.
- Lo schermo mostra come si sta: bordi che si chiudono, nebbia, freddo, respiro (`SintomiSchermo`). Con «meno effetti» tutto è a metà e fermo. Passo più lento fino al 32%.
- **Nessuno muore in città** (`ALLOW_DEATH`): chi starebbe per morire sviene. Fuori dalla città il gioco resta quello di sempre.

## Dal malore all'ospedale
1. **Chi vede chiama**: un passante entro 28 blocchi si avvicina e telefona dopo 8 secondi. Se non c'è nessuno, la chiamata parte da sola dopo un minuto. Un altro giocatore può chiamare prima. In ogni momento si può scegliere di risvegliarsi in ospedale.
2. **Il 118 dal telefono** (`Telefonata`, `Pagina118`): due tocchi, dove e che cosa. Chi sta male è sempre creduto, anche se sbaglia risposta. Il 112 passa la chiamata al 118 quando serve. Due chiamate a vuoto al giorno sono perdonate, dalla terza si aspetta in linea.
3. **La centrale** (`CentraleOperativa`) sceglie ambulanza e codice. Le 27 ambulanze sono contate: se sono tutte fuori si aspetta. Se manca il medico in un codice rosso vicino alla città parte anche l'automedica. Il foglio dice i minuti veri e i secondi di gioco.
4. **La strada** (`Accesso`, `Corsa`): l'ambulanza arriva per le vie vere dal lato della sua postazione. Su 333 porte scelte a caso in tutta la provincia, 331 hanno una strada; dove manca, si arriva a piedi con l'equipaggio.
5. **Chi scende e da quale porta** (`Discesa` [NC2-18]): si contano i passi da ogni porta. La barella esce da dietro, o di lato se dietro c'è un muro; se nessuna porta va bene c'è sempre un ripiego. In una via stretta chi guida resta al volante.
6. **La barella** (`BarellaEntity`): si abbassa, si alza, entra nell'ambulanza. Il paziente la vede in prima persona e può guardarsi intorno: soffitto, armadietti, chi lo assiste, la strada dal vetro dietro. Un amico può salire davanti.
7. **Il viaggio** (`Trasporto` [NC2-19]): entro un chilometro si vede tutto. Più lontano, dopo 24 secondi si chiudono gli occhi e si riaprono all'arrivo; chi vuole resta sveglio fino alla porta, se la strada è tutta sulla stessa mappa.
8. **Dove si va** (`Destinazione`): l'ospedale più vicino che può curare quella cosa. Se quel reparto è fermo per lavori, il successivo. Al presidio di emergenza di Salemi si va solo per le cose piccole: chi è in pericolo tira dritto.

## La sirena
La sirena dell'ambulanza ha due note sue. Il traffico accosta (già dalla fase 26). Chi guida un proprio mezzo riceve un avviso; dopo dieci secondi in mezzo alla strada qualcuno lo nota (una volta al giorno, un punto di reputazione in meno). Nessuna multa. Chi vuole può non sentire le sirene.

## Postazioni
Venticinque cabine (`Cabina118`): le ventiquattro postazioni del 118 della provincia e il presidio dell'ASP a Favignana, con l'ambulanza ferma accanto. I luoghi sono cercati da `PostazioniTest` sul terreno come lo costruisce la mod, il più vicino possibile alla via ufficiale dove c'è posto per la cabina e per l'ambulanza: undici sono entro venti blocchi, quattordici entro quaranta; le più lontane sono Castellammare (282), Favignana (239), Alcamo CMR (204) e Custonaci (137).

## Gli ospedali
Sette presìdi, con il nome che hanno negli atti della Regione. **Le sagome sono quelle della mappa; le piante dentro sono inventate**: nessuno le pubblica, e qui non si finge di conoscerle.

- `city/ospedali.json` e `Ospedali`: per ogni corpo i piani, le porte (ingresso e pronto soccorso) e che cosa c'è a ogni piano. I reparti sono quelli delle pagine dell'ASP, ai piani che quelle pagine danno ([I reparti veri](#i-reparti-veri)); il resto è un'ipotesi di gioco (`verificato: false`). La mappa divideva alcuni corpi in lotti o li credeva di un piano: `Ospedali.corregge` li rimette insieme quando i dati si caricano.
- `Corsie`: prima si disegnano i corridoi, larghi due blocchi, che arrivano dappertutto; poi le stanze ai lati. Nessuna stanza di cura si attraversa per arrivare in un'altra.
- `Ospedale`: a che cosa serve ogni stanza e che cosa c'è dentro: atrio, CUP, bar, cappella (sobria, senza immagini), prelievi, volontari; il pronto soccorso attorno alla sua porta (attesa, triage, visita, radiologia, TAC, ecografia, osservazione, codice rosso); sopra i reparti, ognuno con gli infermieri vicino all'ascensore; il blocco operatorio, la rianimazione, il nido, la dialisi, il day hospital, la palestra di chi si rimette in piedi, a Mazara la radioterapia. Dove un reparto è fatto di soli ambulatori c'è una sala d'attesa, un medico che riceve e nessun letto. Sulle porte ci sono le targhe, in ogni piano la tabella dei reparti.
- `ProntoSoccorso` e `PiantaPronto`: il pronto soccorso del Sant'Antonio Abate, disegnato a mano sull'ex chiesa dell'ospedale: la sala d'attesa sotto la volta, otto letti di osservazione (quattro per braccio), un corpo basso con visita, prelievi, ecografia, radiologia e TAC, la pensilina delle ambulanze su via Cosenza.
- `PiazzaleAbate`: il viale, il parcheggio, la gradinata e il cantiere dell'ampliamento, senza date.
- `Ingressi`: pensiline e insegne davanti alle porte; dove il muro è storto o la via è stretta, la sola insegna.
- `Reparti`: legge la pianta e dice dove sono letti, lettini, macchine, sedie e chi ci lavora.
- Nell'atrio di Marsala una lapide dice in una frase chi ricorda il nome dell'ospedale.

## La città che produce pazienti
Tutto in `sanita/casi.json` è regola di gioco (`verificato: false`).

- **I casi di ogni giorno** (`GeneratoreCasi`): quattordici tipi, ognuno con le sue ore, i suoi mesi, la sua età. In provincia succedono circa 29 cose al giorno; a Trapani e dintorni il 118 parte in media 4 o 5 volte. Lo stesso giorno dà gli stessi casi a tutti.
- **Se succede vicino a un giocatore** (`Emergenze`) si vede: qualcuno si piega o cade, due passanti si fermano, dopo venti secondi uno telefona. Il giocatore può arrivare prima: chiedere come sta, portare acqua, chiamare il 118. Un bambino malato non è mai una scena: lo porta la sua famiglia.
- **Se succede lontano** (`Uscite`) l'ambulanza esce lo stesso, e per un po' non è alla sua postazione. Se la sua strada passa vicino a qualcuno si vede passare davvero, lungo le vie della mappa; il traffico accosta e chi è sul marciapiede si gira.
- **I residenti ricoverati** (`Ricoveri`): per qualche ora o qualche giorno non si incontrano per strada, si trovano nel loro letto e si possono andare a trovare. Poi tornano a casa col gesso, la fascia, la stampella. Chi li ha aiutati riceve un messaggio.
- **Il cibo ha un giorno** (`QualitaCibo`, `Cibo`): quello che va a male ricorda da quando lo si ha; in frigorifero i giorni non passano. Il pesce e i dolci di ricotta sono per oggi; l'arancina anche per domani. Dopo, si rischia.
- **I controlli dell'ASP** (`Controlli`) riguardano solo i carretti delle granite delle spiagge, che sono inventati: nessun negozio vero viene mai raccontato così. Un giorno chiuso, e l'indomani riapre.
- **In spiaggia** (`Spiaggia`): meduse per chi nuota d'estate, ricci per chi cammina scalzo sugli scogli. Ogni bagnino ha la cassetta di primo soccorso e cura le cose piccole.
- **Il caldo**: quasi tre minuti sotto il sole della controra fanno un colpo di calore; prima si riceve un avviso. L'ombra e la granita bastano.
- **Gli incidenti**: il motorino a terra con il casco accanto; negli scontri con ferito lieve arriva anche l'ambulanza.
- **Capodanno**: solo casi lievi, la sala d'attesa piena alle due di notte. La sera del 31 il 118 manda un messaggio di prudenza.
- **Il malore da sostanze** è raro, e di lui si sa solo che qualcuno sta male: mai che cosa, mai quanto.
- **La Gazzetta** ne parla in una riga, senza nomi, un giorno su tre.

## La vita dell'ospedale
- **Il parcheggio** del Sant'Antonio Abate (`Parcheggio`): tredici posti segnati a terra. La mattina e all'ora delle visite sono quasi tutti presi, la notte restano le auto di chi lavora.
- **Le tabelle si leggono** (`Cartelli`): quella dei reparti dice che cosa c'è a ogni piano e porta dove serve; il tabellone del pronto soccorso dice quanto aspetterebbe chi arriva adesso, codice per codice; la lapide di Marsala dice chi ricorda il nome.
- **L'ora delle visite**: accanto ai letti occupati si siede chi è venuto a trovare qualcuno, mai più di due. Fuori orario un infermiere lo fa notare, una volta e con garbo: nessuno viene messo alla porta.
- **«La Sedia Accanto»**: l'associazione di volontari che si trova nell'atrio. Il nome è inventato, cercato sul web il 26 dicembre 2026 senza trovare nessuno che lo usi. Hanno un carrello di libri.
- **Che cosa si dice di ogni ospedale**: chi ci lavora e chi abita lì vicino ha due frasi per ognuno dei sette.
- **Marsala**: la scheda sul nome è nell'app Memoria («Luoghi che portano il loro nome»), con le fonti e la data in cui sono state controllate; l'atto di intitolazione non è stato trovato, e la scheda lo dice. Il 19 luglio c'è una corona davanti all'ingresso e un minuto di silenzio (`giornate/momenti.json`, `luglio_marsala`, senza premi). Dietro l'ospedale il cantiere del padiglione delle emergenze: «lavori in corso», senza date e senza nomi.

## Dalla porta del pronto soccorso alla farmacia
Tutto in `sanita/pronto.json` è regola di gioco (`verificato: false`); i cinque codici numerici sono quelli italiani.

- **Il triage** (`TriageSala`): si parla con l'infermiere allo sportello, che dà un numero e un codice da 1 a 5. La coda non è finta: `TriageSala.giornata` calcola la giornata intera di ogni ospedale (chi arriva a che ora, con che codice, quanti medici ci sono) e l'attesa è quella di chi arriva in quel momento. Il codice 1 entra subito, il 2 entro un quarto d'ora. Nel gioco i minuti diventano secondi, e da seduti passano prima. Il codice bianco paga un ticket; chi non ha soldi non paga.
- **Il percorso** (`Percorso`, `Accoglienza`): attesa, visita, esami, risultati, esito. Chi è in piedi segue il numero da una stanza all'altra e parla con chi lo aspetta; chi è arrivato in barella viene portato, e chiude e apre gli occhi. Chi se ne va perde il numero, e nient'altro.
- **Gli esami** durano pochi secondi e si vedono dagli occhi del paziente: un ronzio, una lampada, la voce del tecnico, il lettino che entra nell'anello. «Ho un po' paura» è una risposta possibile, e cambia quello che ti dicono.
- **L'osservazione breve e il ricovero** (`Degenza`): un letto vero in un reparto vero. Una giornata dura un minuto e un quarto: la sveglia, il giro dei medici, il pranzo, la visita di chi ti vuole bene, la sera. Si può restare, far passare il tempo, o firmare e andare.
- **Chi ci lavora** (`Personale`, `Turni`): un nome per ogni posto e per ogni turno (7-14, 14-21, 21-7), scelto tra i residenti con quel mestiere. L'infermiera della mattina è sempre la stessa. Sportelli e macchine hanno orari d'ufficio; il triage e un medico ci sono sempre.
- **Chi aspetta e chi è a letto**: tante persone quante ne dice la coda, dodici storie diverse (`Storie`), un bicchiere d'acqua da portare. Nei reparti qualche letto è occupato; in pediatria no.
- **La lettera e l'app Salute** (`PaginaSalute`): i referti in parole semplici, la ricetta, la farmacia di turno, la tessera sanitaria, gli orari di visita. I referti li vede solo chi li ha; si possono far leggere in famiglia.
- **Le farmacie** (`Farmacia`): la ricetta è nella tessera; si riceve una scatola senza nome («come da ricetta») che accorcia la convalescenza. Di notte una sola è aperta, una settimana per una: si suona e una mano esce dallo sportello.
- **Che cosa si preferisce non vedere** (`Tutela`): nell'app, ognuno per sé: senza cure (si legge solo «sei stato curato»), senza sirene, senza lutti, senza avvisi prima delle scene.

## Quello che conta di più
- **L'operazione** (`Operazione`): il soffitto, la lampada, qualcuno con la mascherina, si conta da cinque, poi buio e il risveglio. Prima si avvisa, e si può saltare; chi non risponde viene saltato. Mai un corpo, mai uno strumento.
- **Il cuore** (`ReteTempo`): a bordo dell'ambulanza esce la striscia dell'elettrocardiogramma, una linea uguale per tutti; una barra dice i minuti passati dal primo dolore. Chi arriva entro l'ora resta tre giorni, poi quattro, al massimo cinque: si guarisce sempre. Il letto è in terapia intensiva cardiologica, accanto ai monitor. A Castelvetrano c'è l'emodinamica.
- **L'ictus** riguarda solo i residenti: chi li vede chiama, in ospedale c'è la stroke unit, poi si torna a casa col bastone. Alcune mattine li si trova in palestra con il fisioterapista.
- **Il trauma grave**: una volta su tre l'operazione si fa a Palermo. Si va per l'autostrada, si dorme, si torna nel proprio ospedale per i giorni di riposo. I minuti sono una stima dalla distanza (`verificato: no`).
- **Nascere**: le nascite del censimento (due per ciclo, già dalla fase 16) mandano la madre due giorni in ostetricia; all'ora delle visite il padre ha i fiori e una nonna i dolci. Se un giocatore aiuta una madre per strada il bambino nasce davvero e prende un nome. Una volta su quattro nasce in ambulanza.
- **Chi accompagna** un residente sale davanti e scende al pronto soccorso.

## Per aria e per mare
- **Undici piazzole** (`Piazzola`, `sanita/piazzole.json`): una per ospedale, una a San Vito, una su ogni isola. Sono su terreno piano trovato sulla mappa e controllato sul mondo costruito, con i suoi muretti e i suoi alberi: la lastra è sempre libera e intorno non c'è niente di alto (ad Alcamo resta qualche siepe a sette passi). Che dietro il Sant'Antonio Abate ce ne sia una è scritto sui giornali; il punto esatto no (`verificato: false`).
- **Che cosa ci sta sopra** (`Piste`): la lastra con la H, le luci dove si vola di notte, la manica a vento che gira con il vento del giorno.
- **Quando si vola** (`FinestraDiVolo`): con il vento forte no; di notte arriva un elicottero da più lontano, e ci mette di più; a Marettimo, sotto il monte, si prova. Lo si dice subito, senza promesse.
- **Come si lascia un'isola** (`MissioneSoccorso`): elicottero per le cose gravi; per le altre l'ambulanza marina dell'ASP; quando non si vola, da Pantelleria l'aereo dell'Aeronautica su richiesta della Prefettura, dalle Egadi la nave. A Pantelleria c'è un ospedale: si parte solo se lì non basta.
- **Il viaggio** (`Trasferta`, `VoloEntity`, `Rotta`): dalla barella, con il portellone accanto. Si decolla, si chiudono gli occhi sul tratto lungo, si riaprono sopra le saline con la città davanti, si scende sulla H. Chi accompagna siede vicino al portellone. L'elicottero è dove dice la sua rotta, sul server e su ogni schermo, così chi ci è seduto non sobbalza.
- **Quello che arriva per qualcun altro** (`Atterraggi`): chi è vicino alla piazzola lo sente e lo vede scendere, due soccorritori tengono indietro la gente, dopo mezzo minuto riparte.
- **La «Santa Lucia»** è al suo molo di Favignana quando non è in mare. Il nome della barca è quello vero; nessuna marca e nessun donatore.
- **La base a Trapani non c'è**: per la Regione gli elicotteri partono da Palermo, Lampedusa e Pantelleria.

## La cura vicino a casa
Per tutto quello che non è da pronto soccorso. Le regole sono in `sanita/territorio.json` (`verificato: false`, con le fonti di quello che ne ha una); le pagine nell'app Salute, «La cura vicino a casa» (`PaginaCura`).

- **Il medico di famiglia** (`OpzioniCura`): lo si sceglie chiedendoglielo in ambulatorio. Cura le cose piccole, scrive impegnative, analisi, certificati, fa il vaccino dell'inverno; per quelle serie dà un biglietto per il pronto soccorso (niente ticket), per quelle gravi chiama lui il 118. Gli ambulatori sono quelli dei medici del censimento: nessun nome di studio vero viene mostrato.
- **La guardia medica** (`GuardiaMedica`): dalle 20 alle 8, il sabato e i festivi dalle 10. Un medico in ogni ospedale, accanto al pronto soccorso, e nella cabina del 118 di Favignana, Campobello, e d'estate San Vito e Castellammare. Si può chiamare: viene a casa in macchina, con la borsa, e se si è a un piano alto suona alla porta. Non si paga.
- **Il CUP** (`Cup`, `SportelloCup`): con l'impegnativa si prenota allo sportello o dal telefono. L'attesa dipende dalla lettera (U, B, D, P) e dall'ospedale: in media 1, 3, 9 e 16 giorni di gioco. C'è anche lo studio privato, il giorno dopo e più caro; il gioco non dice che sia meglio. Si riceve un promemoria la sera prima e un numero all'ingresso; chi non va e non avvisa aspetta di più la volta dopo. Chi ha poco non paga il ticket.
- **La visita** usa la stessa strada del pronto soccorso (`Accoglienza.prenotata`): si aspetta poco, si viene chiamati in uno degli otto ambulatori con uno specialista. Per dieci giorni le cose piccole passano prima. Dopo un ricovero l'impegnativa per il controllo arriva da sola.
- **Le analisi**: la mattina dalle 7 alle 10, senza prenotare; il risultato il giorno dopo a mezzogiorno, in una frase.
- **Il sangue** (`Donazione`, `Donatori`): al Sant'Antonio Abate e a Marsala dalle 8 alle 12, o sull'autoemoteca, quattro giorni l'anno (il giorno dei donatori è in giugno). Un anno di gioco è di 28 giorni, perciò i 90 giorni tra una donazione e l'altra diventano 7. Niente denaro: un'arancia, tre punti di reputazione, un messaggio qualche giorno dopo: è servito, non si dice a chi. «Goccia di Trapani» è inventata.
- **Le terapie** (`TerapiaPeriodica`, `Poltrone`): alcuni residenti passano la mattina in poltrona, in dialisi tre volte la settimana o al day hospital una. Ci si siede accanto, si parla, li si accompagna a casa. È la parte più sobria: nessuno scherzo, nessun dettaglio.
- **«Vento Amico»** (`VentoAmico`, `Passaggio`): i volontari che accompagnano in ospedale chi non ha nessuno. Una cabina vicino all'ospedale, un pulmino bianco e verde. Tre domande di buon senso, poi i turni: tre persone da prendere e riportare, guidando piano. Niente paga: gente che saluta. Il nome è inventato, cercato sul web il 26 dicembre 2026.
- **Il servizio per le dipendenze** (`Serd`): una porta, qualcuno che ascolta, il lunedì e il giovedì sera le sedie in cerchio. È gratis e non si dice il nome. L'indirizzo vero, trovato il 27 dicembre 2026 sulla [pagina dell'ASP](https://www.asptrapani.it/servizi/menu/dinamica.aspx?ID=19134), è la Cittadella della Salute, viale della Provincia 2, a Casa Santa: proprio il viale dove stava già la casa del gioco. Le quattro porte di Alcamo, Marsala, Mazara e Castelvetrano sono state spostate accanto ai loro indirizzi veri. Anche gli orari sono quelli veri.
- **La febbre dell'inverno** gira da dicembre a febbraio: chi ha fatto il vaccino la prende di rado.

## I mestieri della sanità
Dieci mestieri, tre dalla fase 30 (`sanita/mestieri.json`, `Mestiere`, `Curriculum`, `Carriere`), dalla pagina «Lavorare in sanità» dell'app Salute o chiedendo al portiere di un ospedale. Tutto è regola di gioco (`verificato: false`): nella realtà ci vogliono anni di studio, e la pagina lo dice. **Nessun mestiere chiede, o insegna, qualcosa di medicina o di volo.**

- **Come ci si arriva**: serve il certificato del medico di famiglia; per chi guida, la patente B. L'esame (`EsameSanita`) è di cultura generale sul territorio: quattordici domande su strade, isole, feste. Dopo un turno si riposa dieci ore.
- **Operatore e infermiere** (`TurnoCorsia`): le consegne, il giro dei letti, il pranzo, un campanello, le lenzuola, chi si è perso all'ingresso. La barella si spinge davvero nei corridoi: se tocca il muro, chi c'è sopra lo dice.
- **Autista soccorritore** (`TurnoMezzo`): da una postazione del 118, tre chiamate con la sirena. Conta arrivare presto e frenare piano. Chi viene portato in ospedale ci resta davvero (`Ricoveri`).
- **Medico di guardia** (`TurnoMezzo`): con l'automedica, tre visite. Come sta qualcuno lo dice il modo in cui parla; si decide ospedale, casa o ambulanza. Essere prudenti costa poco, mandare a letto chi sta male costa molto, e in quel caso il collega manda comunque l'ambulanza: nessuno resta senza cure.
- **Chirurgo** (`SalaOperatoria`, `Precisione`, `PrecisioneScreen`): una linea di luce da seguire con la mano ferma e un anello da prendere a tempo. Non si vede nient'altro. L'operazione va sempre bene; si può lasciar fare ai colleghi.
- **Tecnico di bordo e pilota** (`TurnoVolo`, `Pilotaggio`): l'elicottero passa a prendere l'equipaggio dietro il Sant'Antonio Abate. Prima si decide se volare: con il vento forte la risposta giusta è no, e vale il turno intero. Il tecnico legge la manica a vento; il pilota, dopo due prove, porta giù un elicottero da gioco che sta su da solo, va dove lo si inclina e si ferma quando si lasciano i tasti (W e S, A e D, spazio per salire, il tasto della corsa per scendere). Chi non riesce entro due minuti viene aiutato.

## La voce della città
Quello che degli ospedali si vede e si sente da fuori. Tutto in `sanita/voce.json` (`verificato: false`). Che manchino medici e infermieri lo scrivono i giornali e lo dicono i bandi dell'ASP; le percentuali del gioco sono inventate.

- **Quanti sono in servizio** (`Voce.organico`): ogni ospedale ha la sua percentuale del giorno, più bassa d'estate. Si legge sul tabellone del pronto soccorso e la dice chi ci lavora, se glielo si chiede.
- **Il presidio** (`InPiazza`): una mattina l'anno, davanti all'ingresso del Sant'Antonio Abate, sei lavoratori con uno striscione, «Più personale, meno attese». Si firma una volta l'anno; dall'app si può scrivere alla Gazzetta, e la lettera esce il giorno dopo. A 1.500 firme arriva un bando, e per un anno di gioco gli ospedali hanno qualcuno in più. «Camici Stanchi» è un nome inventato, cercato sul web il 26 dicembre 2026.
- **Le elezioni**: agli ospedali è dedicata una domanda dei comizi, e la risposta giusta è l'onesta: li decide la Regione, il sindaco può solo chiedere. La pagina «Chi decide che cosa» lo spiega (Stato, Regione, ASP, Comune). Vale anche per il sindaco che si incontra per strada.
- **Il lutto** (`InLutto`): quando in città muore qualcuno, nel corridoio dei reparti la famiglia aspetta in silenzio con un sacerdote. Si possono fare le condoglianze o lasciare un fiore. Il morto non si vede mai e la camera mortuaria non si visita; il funerale è quello di sempre, il giorno dopo. Chi ha scelto «senza lutti» non trova la conversazione, e in modalità scuola la scena non c'è.
- **Il referto** (`Referti`): quando qualcuno ferisce un residente o un giocatore, il medico lo scrive e il foglio arriva a chi indaga. Prima si cura. Alla dimissione un agente chiede, con garbo, se si vuole raccontare: si può dire di sì, chiedere prima di parlarne con qualcuno, o no. La pagina «Se qualcuno ti fa del male» ha i numeri veri: 1522, 114, 112.
- **Le giornate difficili** (`Voce.maxi`): al massimo una all'anno, mai in un giorno di festa o di lutto e mai nella prima settimana. Caldo, un pullman che frena, fumo in una cantina: da otto a ventidue persone, nessuna grave. Accanto al pronto soccorso ci sono il gazebo, le brandine e altre ambulanze; i codici bianchi e verdi aspettano di più, e il tabellone lo dice. Chi può accompagna i parenti a chiedere. Il giorno dopo la Gazzetta ringrazia.
- **Le feste**: ai Misteri, a Sant'Alberto e alla Madonna c'è il posto di primo soccorso con l'ambulanza accanto. A chi sta in piedi da ore ogni tanto gira la testa: niente di grave, mai uno scherzo.
- **In modalità scuola** nessuno sta male per sostanze, il servizio per le dipendenze non compare e il lutto non si vede.

## Prove e anteprime
- **La sanità senza il gioco**: `TRAPANI_SANITA=<giorno>` con `AnteprimaSanitaTest` scrive i numeri di un giorno, presi dalle stesse regole del gioco; `python -X utf8 tools/anteprima_sanita.py` ne fa la mappa della provincia con chi parte e dove porta, le attese per codice ora per ora, quando si vola dalle isole, le piante dei sette ospedali e una pagina di testo (in `build/anteprime-sanita`). È così che si è scoperto che al porto di Pantelleria l'ambulanza partiva da Mazara: adesso parte dall'isola.
- `VoceTest`: d'estate c'è meno personale, le giornate difficili sono rare e mai di festa, striscione, gazebo e brandine hanno il loro posto e non si toccano, in quanti anni si arriva alle firme, le parole ci sono tutte. `TRAPANI_PAESE="sanita/piazza/<giorno>"` li mette in un'anteprima (`-1`: la prima giornata difficile).
- `MestieriSanitaTest`: si arriva a tutti i mestieri, la linea si può seguire a mano, chi non ha mai volato atterra da ventiquattro direzioni con il vento, c'è lavoro in ogni reparto dei sette ospedali, le parole ci sono tutte.
- `CuraTest`: le attese per lettera, mai nei giorni di festa; un medico a ogni ora della notte; uno specialista in ogni ospedale; quattro donazioni l'anno; quante persone hanno una terapia; le sedi e l'autoemoteca al loro posto; una frase per ogni cosa. `TRAPANI_PAESE="sanita/vento"`, `"sanita/serd"`, `"sanita/sangue/<giorno>"` le mettono in un'anteprima.
- `VoloTest`: le rotte senza salti e sopra i tetti, le piazzole piane e libere, le barche sempre in acqua, tutti i modi di lasciare un'isola in seicento giorni. `TRAPANI_PAESE="sanita/piazzola/<id>/<giorno>"` mette una piazzola in un'anteprima.
- `RetiTest`: i minuti, la via per Palermo, le sale con qualcuno dentro, i letti accanto ai monitor.
- `PercorsoTest`: le attese di una settimana intera restano credibili (a Trapani 94 persone al giorno, 47 minuti in media), il codice 2 non aspetta più di un quarto d'ora, ogni condizione ha il suo percorso. `CasiTest`: quanti casi al giorno, nella stagione giusta, a Capodanno solo lievi, le frasi per tutti. `VitaOspedaleTest`: il parcheggio si riempie quando deve e mai con due auto nello stesso posto, il cantiere non sta su nessuna strada. `AccoglienzaTest`: c'è una frase per ogni cosa che può succedere, c'è qualcuno a ogni ora in ogni ospedale, ogni passo ha la sua stanza a Trapani e a Marsala; scrive le pagine da guardare con `tools/preview_casa.py`.
- `RepartiTest`: ogni ospedale ha le stanze che servono con quello che ci deve stare, i corridoi arrivano ovunque, i reparti sono quelli delle pagine dell'ASP, ai piani che danno, e niente che lì non ci sia; stroke unit, emodinamica, sala parto e radioterapia solo dove ci sono davvero; a Trapani i letti di osservazione sono otto.
- `TRAPANI_PAESE="sanita/ingressi/<presidio>"` mette pensiline e insegne in un'anteprima; `TRAPANI_OSPEDALE=<presidio>` con `GenteAnteprimaTest` ci mette chi lavora e chi aspetta a quell'ora.
- `SanitaTest`, `AccessoTest`, `PostazioniTest`, `Pagina118Test`, `SintomiSchermoTest`; `AvvioTest` controlla che la mod parta.
- `TRAPANI_118=tutte` rifà la ricerca delle postazioni; `TRAPANI_PAESE="sanita/cabina/<id>"` mette una cabina in un'anteprima.
- Comandi per gli amministratori: `/trapani salute <condizione>` (o `niente`); `/trapani elisoccorso` fa arrivare l'elicottero alla piazzola più vicina.
