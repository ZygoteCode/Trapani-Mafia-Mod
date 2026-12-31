# Il collaudo nel gioco (fase 33)

Dal 15 dicembre 2026 il gioco non era più stato acceso: diciassette fasi scritte e provate senza vederle. Il 30 dicembre si accende. Qui sta che cosa si è provato, che cosa si è trovato, che cosa resta.

## Come si fa

`python tools/gioco.py avvia` accende il gioco **su uno schermo tutto suo, che nessuno vede**: niente finestre sul computer di chi lavora, sei processori, quattro giga, trenta fotogrammi. Resta acceso e fa quello che gli si scrive, una riga alla volta (`python tools/gioco.py fai "vai -529 ~ 199; pronto; foto corso"`): così una sola accensione basta per cento prove. Con `--ferma-se` si spegne da solo quando il computer serve ad altro.

- **Le parti dello scenario** (`parte City`, `parte Stanze`, `parte Viste`, `parte Monumenti`, `parte Events`, …): i controlli scritti fase per fase. `runAutotestCity` le fa tutte di fila. Ognuna si regge da sola, in qualunque ordine: rimette in moto l'orologio, sceglie il suo giorno e la sua ora, parte da dove le serve.
- **Le prove a tappeto**: `parte Comandi` (ogni comando con ogni parola che suggerisce), `parte Telefono` (ogni app, da cima a fondo), `parte Mestieri` (uno per mestiere, nei suoi vestiti), `parte Chiacchiere` (a chiunque s'incontra si chiede tutto quello che offre).
- **La rassegna**: `cose 0 28` (tutto quello che si monta in strada nei ventotto giorni, un genere per volta, chiesto giorno per giorno), `blocchi`, `creature` (le piccole da vicino, i mezzi da lontano).
- **I giri**: i venticinque comuni con i tempi, le piazze di pomeriggio, la pioggia, la notte, due giorni di gioco a tutta velocità.
- **Sempre accese**: ogni parola della mod senza traduzione e ogni pezzo che si guasta contano come errori.

## Che cosa si è trovato, il 30 dicembre 2026

**Il mondo non si apriva.** Tre cause, una sotto l'altra, e nessuna si vedeva senza il gioco:
1. Venti comandi usavano gli argomenti della libreria e non quelli di Minecraft 26.4: il server si rifiutava di partire.
2. Tredici suggerimenti dei comandi, lo stesso.
3. Il piattello del tiro a volo creava un oggetto prima che il gioco sapesse di che cosa è fatto: tutte le risorse buttate, schermo nero.

**E poi**, ognuno con la prova che adesso lo prenderebbe:
| Difetto | Correzione | Prova |
|---|---|---|
| **Pioveva dentro le case.** Da Minecraft 26.4 che cosa è solido non lo dice più la forma di un blocco ma un elenco, e nessuno dei nostri ci stava: l'acqua passava dai tetti, sull'asfalto le gocce non rimbalzavano, lo scirocco entrava in salotto, i gabbiani non si posavano sui tetti | 1.041 blocchi solidi nell'elenco, scritto dai blocchi stessi; i pezzi di mondo già fatti si correggono da soli quando si caricano (`Altezze`) | `SolidiTest`; `parte Stanze` guarda che ogni stanza abbia un tetto |
| Alla fine di un viaggio, in corriera, treno o nave, si scendeva dove capitava: a Castellammare nel pianterreno della casa accanto. Per il gioco sulle strade non c'era terreno (lo stesso elenco) | si scende alla palina: trentasette fermate, la più lontana a tre blocchi e mezzo | `ArriviTest`, `parte Tappe` |
| Sette modelli fuori dai limiti del gioco: vetrine e pattino invisibili, tre oggetti in mano senza forma | rimisurati, anche nei progetti Blockbench e nei generatori | `FileDelGiocoTest` |
| Dieci disegni di misura strana toglievano a **tutti** i blocchi le copie per la distanza: muri che sfarfallano da lontano | allargati (`tools/sedici.py`) | `FileDelGiocoTest` |
| Due suoni della cava mai sentiti | nome giusto | `AvvioTest` |
| Un cittadino che rinuncia al posto a sedere, o un ufficio con più sportelli del previsto, faceva crollare **tutto** il gioco | corretti; e ogni parte della mod ha un riparo (`Riparo`): chi sbaglia si ferma da solo, lo scrive nel registro e il resto va avanti | lo scenario conta ogni guasto |
| `/trapani armi persone true` accendeva il danno alle persone, che per regola si scrive solo a mano nel file | da comando si può solo spegnere | `ArmiBaseTest` |
| `/trapani vai comune trapani` non trovava la strada | tutti e venticinque i comuni, per nome | `parte Comandi` |
| In città nessuno era infermiere o macellaio; in un mondo su tre nemmeno giornalista, in altri nessun magistrato o salinaro | c'è sempre qualcuno, anche nei mondi già cominciati | `RuoliTest` |
| Nel telefono nomi e numeri accavallati (nel catalogo dei pacchi il prezzo stava sopra il nome), righe tagliate, «per per la pioggia» | vanno a capo | `parte Telefono` |
| **Nessuno poteva salire** su quello che non si salva col mondo: niente portatori sotto i Misteri, niente funivia, aliscafo, treno, barella, elicottero, gommone. Era così da quando esistono | un aggancio solo, per i mezzi di oggi e di domani (`EntityMixin`) | `MixinTest`, `parte Events`, `parte Funivia`, `parte Treno` |
| Nelle finestre a scelta l'ultimo pulsante compariva due volte e il tasto Esc lo premeva da solo: con l'usuraio voleva dire accettare | 72 domande rilette una per una: Esc chiude senza danno, chi guida viene interrogato quando si ferma | lo scenario legge ogni finestra |
| Due abitanti morti soffocati in un muro montato dove stavano | la gente e gli animali della mod non si fanno male con la città: ne escono (`Incolumi`) | lo scenario conta i morti |
| Il posto di chi se ne andava restava preso per sempre: banconi vuoti, panchine «occupate» | si libera quando se ne va | `parte Events` |
| Ci si arrivava, e la piazza era vuota: nessuno compare mai davanti agli occhi | nei primi cinque secondi la città si prepara: al concerto adesso c'è il pubblico | `parte Events` |
| Il barista tornava al bancone a metà dell'ordine | chi parla con te sta fermo e ascolta | `parte Gameplay` |
| Un temporale a mezzogiorno era buio come la notte, con la pioggia a strisce blu | cielo di piombo e pioggia sottile (`Atmosphere`, `tools/gen_pioggia.py`) | a occhio |
| Una buca di quattro metri nell'asfalto dietro le Mura di Tramontana: il laser aveva visto muro e spiaggia come una discesa sola | riempita (`Terrapieno`) | `WallWalkTest` |
| Il viale delle Palme della Villa aveva tre palme su ventuno, e gli arredi finivano nelle siepi | palme al loro posto, siepi con il varco | `VillaMargheritaTest` |
| Si finiva in stato di fermo alla Guardia di Finanza o alla Forestale | Carabinieri o Questura, secondo chi ti ferma | a occhio |
| Una biblioteca di quartiere affidata a un doposcuola | a ogni uso la sua associazione | `ConfiscationPlannerTest` |
| Uno stormo di fenicotteri nato a metà restava a metà | si completa mentre lo stagno compare | `parte Events` |
| Scritte che uscivano dai pulsanti e dalle pagine, una sull'altra | si stringono o vanno a capo | ogni pagina aperta viene letta da `Scritte` |
| L'elicottero del 118 non arrivava mai: nasceva a 190 blocchi, dove il gioco non muove più niente, e restava lì | avanza anche da lontano | giro dell'ospedale |
| Finestre e pagine che si aprivano da sole davanti a chi cammina: il voto del Comune, la lettera della prefettura, il cane smarrito, la calza della Befana, l'invito al cenone, il furbo della fila | una riga in chat con «[Rispondi]» o «[Apri]», buona per un giorno (`Scelte.quandoVuole`, `Pagine.quandoVuole`) | a occhio |
| Lo schermo del conto alla rovescia scriveva sette quadratini: il carattere delle lampadine aveva solo le cifre. Senza virgola anche i prezzi del benzinaio | le lettere, i due punti, la virgola | `LuminoseTest` |
| La piazza di San Silvestro mezza vuota, i fuochi piccoli come polvere | sessanta persone intorno a chi gioca invece di quaranta; una scintilla lontana resta un punto di luce | giro di San Silvestro |
| I lampioni alti facevano luce per aria e non per terra | una parte della luce scende (`aTerra`) | a occhio |
| Dopo aver dormito, o aprendo il mondo, le strade restavano vuote anche per tre quarti di minuto: 3.700 persone dovevano sapere che cosa fare e glielo si diceva un pezzetto al secondo | un pezzetto a ogni passo: in uno o due secondi la città è in piedi (`PopulationDirector`) | `AvvioTest` misura i programmi di tutti; `parte Usi`, `parte Events` |
| Chi doveva comparire davanti agli occhi non compariva mai: i musicisti non salivano sul palco se il pubblico era già lì, i crocieristi mancavano dal Corso | arriva a piedi da dietro l'angolo | `parte Events` |
| Chi racconta la storia di un luogo quel giorno era all'asta del pesce | tocca a chi è libero, giorno per giorno | `parte Events` |
| Un albero nato dove il giardiniere aveva messo una margherita restava per aria | il tronco si fa posto tra erba, fiori e siepi | `parte City` |
| L'ambulante col motocarro spesso non passava | prova più strade prima di rinunciare, anche dai lati, sempre fuori dallo sguardo | `parte Events` |
| Nel Bastione Conca abitava gente, con il portoncino di legno nel muro | nei castelli e nei bastioni non abita nessuno | `MonumentsTest` |
| `/trapani vai comune …` in nove paesi su ventiquattro metteva dentro una casa: la mappa conosce un paese da un punto, non dalla sua piazza | si arriva nella piazza che ha un nome, la più vicina al municipio e alla chiesa madre, o dove si vede più lontano; mai con un lampione in faccia (`InPiazza`) | `InPiazzaTest` |
| Una chioma ad altezza d'uomo chiudeva la passeggiata di tramontana | sopra strade e passeggiate una chioma sta più in alto di chi passa | `parte City` |
| Il pino in piazza a Castelvetrano aveva il tronco in due pezzi, uno accanto all'altro | tronchi e rami storti girano un lato per volta (`Trees.limb`) | a occhio |
| Due targhe di Marsala restavano scritte nei dati anche dove il blocco non c'era più | chi copre un blocco ne porta via anche i dati (`CityChunkBuilder.leftovers`) | il registro del gioco |
| Il mondo di prova chiedeva «parametri sperimentali» a ogni apertura | era il mondo piatto dei test del gioco, non la mod: adesso il collaudo ne fa uno come quelli di chi gioca, e controlla che la domanda non ci sia | ogni avvio |
| Due postierle su cinque nelle mura di Erice non si attraversavano: sotto l'architrave passava un sentiero in salita, e chi andava a piedi non ci stava | dove il sentiero sale l'architrave è un blocco più in alto (`CityChunkBuilder.architrave`) | `PostierleTest`, `parte City` |
| In tribunale i giudici stavano in piedi tra i banchi del pubblico: il gioco li mandava a due passi dal punto della sede, dove nessuno ha un posto | siedono al banco, sotto «La legge è uguale per tutti» (`Sedi.duty`) | `parte City` |
| Chi lavora a una scrivania stava in piedi sulla propria sedia: impiegati, insegnanti, e due magistrati saliti sul banco della Corte | il posto di chi lavora è la sedia, e ci si siede (`Premises.lavora`) | `PremisesTest`, `parte City` |
| Si entrava in un bar e il bancone poteva restare vuoto finché si restava: il gioco non fa comparire nessuno davanti agli occhi, né a meno di quattordici blocchi, e non sapeva che dietro un muro non si vede | dietro un muro si può; chi serve viene prima di chi passeggia; se ci sei già dentro arriva a piedi dalla strada; e una notte passata dormendo vale come un arrivo (`PopulationDirector.sees`) | `parte Stanze` |
| **Posti aperti senza nessuno.** I negozi hanno i loro orari dalla fase 22, ma chi ci lavora seguiva quelli del mestiere: i forni vuoti ogni pomeriggio, i supermercati metà del tempo, gli alberghi l'83%, un bar su quattro mezza giornata, i pub proprio di notte | chi lavora in un posto segue i suoi orari e si dà il cambio con i colleghi; nessuno va al mercato mentre tocca a lui (`Turni`) | `TurniTest`, `parte City` |
| Alla Posta e dal tabaccaio la bolletta si chiamava con una sigla, e così `/trapani famiglia` dopo un finale | le parole giuste | `parte Fogli`, `parte Comandi`, `NomiSenzaParoleTest` |
| Nella giornata alle Egadi il racconto finiva sotto i pulsanti | la pagina si allunga con il testo | `parte Egadi` |
| Nelle piazze in pendenza, agli angoli dei terrazzi e lungo i marciapiedi, restavano buche profonde tre quarti di blocco: la rampa andava dritta e non girava | la rampa gira l'angolo a ventaglio, e una striscia bassa tra due rampe si riempie (`CityChunkBuilder.ventaglio`, `conca`): in cinque piazze ne restano 9 su 14.231 mattonelle | `VentaglioTest` |
| Nelle vie in salita un lampione stava in una buca: il selciato saliva tutto intorno e la sua mattonella no | ha uno zoccolo dello stesso selciato (`CityChunkBuilder.zoccolo`) | `VentaglioTest` |
| Chi arrivava in un posto tutto d'un colpo, col treno o con `/trapani vai`, poteva trovare la strada senza la festa, il banchetto, il cantiere del giorno: il gioco cercava il posto prima che il terreno accanto ci fosse, e ci rinunciava fino al giorno dopo | si riprova ogni secondo finché il terreno arriva (`SetUps`) | `cose 0 28` |
| Dopo aver dormito gli autobus passavano vuoti: a bordo sale chi è in viaggio, e dopo un salto dell'orologio risultano tutti arrivati | salgono quelli che lavorano o studiano lontano da casa, lungo la linea (`Passeggeri`) | `parte Bus` |
| La famiglia nuova arrivava con il furgone la mattina di Pasqua, e chi partiva per il Nord se ne andava il 31 dicembre | giorni 10 e 24 per chi arriva, 13 e 20 per chi parte; mai in un giorno di festa (`Traslochi.festa`) | `TraslochiTest`, `parte Vicini` |
| «fra 1 giorni», «1 punti», «Restano 1 scatoloni»: 691 frasi in italiano, e altrettante in siciliano e in inglese, dicono il numero e poi il plurale | con uno la parola va al singolare, e il verbo con lei (`Singolare`, un elenco di parole per lingua) | `SingolareTest` legge ogni frase |
| Nei primi diciannove giorni di un mondo il Torneo dei paesi era una pagina di zeri | chi comincia trova il campionato a metà, com'è a gennaio | `TorneoTest` |
| Nomi di squadre, di posti e di paesi tagliati a metà parola | interi dove si può, altrimenti alla fine di una parola e con i puntini (`Corto`) | `parte Tappe` |
| Una volontaria era «volontario», una latitante «un uomo solo», un'infermiera «Dottore» | ognuna con le sue parole | a occhio |
| Il navigatore, su un'isola, diceva «Sei arrivato» in una via di Trapani: strada non ce n'è, e teneva l'ultima | senza strada mostra la direzione | `parte Egadi` |
| Attorno a Garibaldi c'erano spezzoni di ringhiera, di traverso sui gradini | il monumento ha la sua, aperta dove si sale | `parte Monumenti` |
| Erbacce dentro i container, un marcapiano sopra l'arco del Vescovado, un pluviale nella fontana di Saturno, pali della luce davanti ai portoni | ognuno sta dove c'è posto | `parte Monumenti` |

**Le foto a confronto.** Ventotto punti di vista, ognuno accanto alla fotografia di Wikimedia Commons fatta da lì (`tools` li disegna senza il gioco, `parte Viste` dentro il gioco). Corretti guardandole:
- **Palazzo D'Alì, il municipio**: era una facciata di finestre tutte uguali. Adesso ha il bugnato con le finestrelle, le finestre ad arco, il portone alto due piani con la porticina, il piano nobile con le persiane, il balcone con le bandiere, il nome sotto il cornicione. Otto pezzi fatti in Blockbench (`tools/gen_palazzi.py`).
- **San Martino, a Erice**: da crema a rosa, tra cantonali di pietra grigia, con l'attico, le tre grate e l'orologio in cima.
- **La strada della Torre di Ligny**: lastricata, tra due parapetti bassi, invece che tra due muri con l'erba.
- **Il grande ficus della Villa**: un albero solo, al posto giusto (le coordinate della foto), con un tronco di cinque metri, i contrafforti e le radici che scendono dai rami.
- Le finestre degli altri palazzi avevano solo il vetro: hanno le persiane, verdi o marroni come nelle foto. Dove una facciata va a gradini si vede la testata del muro e non un buco.
- Tre punti di vista guardavano altrove, uno stava sotto il pelo dell'acqua, e la foto del mulino era di Marsala.

Le correzioni alla mappa stanno in un file solo, ognuna con la sua fotografia (`city/ritocchi.json`, `Ritocchi`).

**I soldi due volte** [NC3-350]: 122 punti in cui la mod dà denaro, letti uno per uno. Quindici modi per farsi pagare due volte la stessa cosa (il raccolto pesato due volte, la stessa casa venduta all'infinito, l'assicurazione per un incendio più vecchio della polizza, la paga di oggi incassata di nuovo uscendo e rientrando…), chiusi. Le caparre degli inquilini si restituiscono anche quando sono già state spese: il resto è un debito, e si prende appena c'è (`Debiti`).

## Dove il gioco si fermava

Uno strumento nuovo guarda che cosa fanno il server e il disegno ogni volta che un passo dura più di sessanta millesimi, e dice in quale metodo erano (`Inceppi`, nel registro `[INCEPPO]`; `profilo 10` conta dove va il tempo per dieci secondi). Quello che si è trovato, sullo stesso computer:

| Quando | Prima | Adesso |
|---|---|---|
| Andare in un paese mai visto (`/trapani vai`, treno, aliscafo) | tutti fermi per 4 secondi | si arriva in un secondo circa (da 0,4 a 3,7: la tabella qui sotto), quando il posto è pronto, e intanto il gioco non si ferma (`Arrivo`) |
| Leggere un riquadro della provincia | 551 ms, spesso mentre si gioca | 60–110 ms, letto prima di arrivarci (`CityRepository.intorno`) |
| Mezzanotte, il giorno che cambia | quattro scatti da 65 a 105 ms | nessuno: chi monta le cose del giorno risponde un po' alla volta (`SetUps.raccogli`) |
| Una persona seduta che resta indietro | fino a 456 ms: il gioco ricaricava il pezzo di mondo per farla alzare | niente |
| La piazza più larga di un paese, il posto per il consorzio, il percorso delle processioni, i vigili agli incroci | da 40 a 450 ms al primo che chiedeva | si cercano da parte (`Preparativi`) |
| Il salvataggio, ogni cinque minuti | 190 ms per scrivere 3.600 cittadini | 12 ms: chi sono si scrive una volta (`Compatto`); i mondi di prima si leggono ancora |
| Il primo sguardo a una nave, a un aereo, a una statua | un fotogramma da 70 a 280 ms | il modello si costruisce da parte (`Aparte`) |
| Il primo viaggio di un mondo nuovo | 1,8 s: dopo il salto il gioco guardava ancora il blocco sotto i piedi del posto lasciato, e aspettava che tornasse | chi va lontano dimentica il terreno di prima (`EntityMixin`): vale anche per `/tp` e per chi scende dal treno |
| Aprire un mondo già cominciato | 1,8 s fermi nei primi passi, per disporre i posti di tutti i parcheggi | si fa dietro la schermata del caricamento, più parcheggi insieme |
| Le cose del giorno rimaste in piedi in un paese lontano | ricontrollate ogni secondo, una per una fra novemila: niente in un mondo giovane, fino a 280 ms dopo quattrocento soste | chi è lontano aspetta com'è, gli altri si trovano per nome (`SetUps.qui`) |
| Una riga nel registro del gioco, col disco occupato | un decimo di secondo fermo dentro il passo del server | la popolazione scrive da parte |
| Essere fermati e portati in centrale, o davanti al carcere | da 790 a 910 ms: si aspettava la strada di un posto lontano | chi è ricercato ha già pronte le due centrali, chi è fermo la strada del carcere (`Arrivo.prepara`) |
| Arrivare vicino a un tavolo da gioco, a una palestra, a un viale da potare, dove il comitato attacca gli adesivi, a una colonia di gatti, a un ufficio postale | da 90 a 890 ms, ad aspettare il pezzo di mondo accanto | si guarda solo quello che c'è già (`Arrivo.intorno`) |

**I venticinque comuni** [NC3-322]. Un mondo appena nato, un viaggio dopo l'altro con `/trapani vai comune`, quindici secondi in ogni piazza, il 30 dicembre alle 21:49. Quello che si aspetta è il paese che si costruisce, e intanto si continua a giocare: tornandoci bastano da 70 a 320 millesimi. Le fermate sono pause di Java, del salvataggio o del gioco che scrive i pezzi di mondo lasciati; una sola era un conto nostro, quella di Buseto, ed è stata tolta dopo la misura (la Villa Margherita, cercata la prima volta che qualcuno la chiedeva). Scheda RTX 2060, con un altro programma che la usava.

| Comune | Si arriva in | La fermata più lunga | Fotogrammi al secondo | Il server, per passo |
|---|---|---|---|---|
| Alcamo | 3,4 s | 135 ms | 327 | 3,8 ms |
| Buseto Palizzolo | 1,1 s | 202 ms | 696 | 3,1 ms |
| Calatafimi Segesta | 1,9 s | 64 ms | 534 | 3,2 ms |
| Campobello di Mazara | 3,7 s | nessuna | 921 | 2,5 ms |
| Castellammare del Golfo | 1,5 s | nessuna | 847 | 2,9 ms |
| Castelvetrano | 1,3 s | nessuna | 816 | 2,4 ms |
| Custonaci | 0,9 s | nessuna | 543 | 2,4 ms |
| Erice | 0,9 s | nessuna | 264 | 2,7 ms |
| Favignana | 0,8 s | nessuna | 230 | 3,7 ms |
| Gibellina | 1,3 s | 80 ms | 587 | 2,4 ms |
| Marsala | 1,8 s | nessuna | 652 | 2,3 ms |
| Mazara del Vallo | 1,7 s | 62 ms | 550 | 3,0 ms |
| Misiliscemi | 0,5 s | 65 ms | 293 | 3,1 ms |
| Paceco | 0,7 s | 80 ms | 190 | 2,7 ms |
| Pantelleria | 0,8 s | 119 ms | 458 | 3,3 ms |
| Partanna | 0,6 s | 119 ms | 587 | 2,7 ms |
| Petrosino | 0,5 s | nessuna | 820 | 2,2 ms |
| Poggioreale | 0,7 s | nessuna | 849 | 2,1 ms |
| Salaparuta | 0,5 s | 63 ms | 905 | 2,6 ms |
| Salemi | 1,0 s | nessuna | 535 | 2,3 ms |
| San Vito Lo Capo | 1,0 s | 91 ms | 870 | 1,9 ms |
| Santa Ninfa | 0,4 s | 68 ms | 1093 | 1,9 ms |
| Trapani | 0,8 s | 106 ms | 139 | 4,7 ms |
| Valderice | 0,4 s | 106 ms | 373 | 2,0 ms |
| Vita | 1,2 s | nessuna | 781 | 2,5 ms |

**La batteria intera dei test**, il 31 dicembre sull'ultima versione: 2.003 prove, nessuna rossa. Una sola è saltata: misura il tempo di un pezzo di mondo e si accende a richiesta.

A regime il server lavora tre millesimi e mezzo per passo su cinquanta, con quaranta persone in strada.

## Che cosa c'è di nuovo, a guardarla

- **La città lontana.** Oltre i pezzi di mondo caricati Trapani era una distesa color sabbia. Adesso ci sono le case, una per fronte, con l'altezza e il colore che hanno, le strade e gli alberi: fino a nove chilometri, da Erice, dalle saline, dal mare; di notte le finestre accese (`Lontane`, `Panorama`; si spegne con `performance.farHouses`). Le immagini di prova stanno in `build/panorama`.
- **Le icone del telefono**: 42 disegni al posto di due o tre lettere (`tools/gen_icone_telefono.py`).
- **Facce che nessuno vede** [NC2-30]: su 174.940 facce dei modelli, 1.127 coperte da altri pezzi sono state tolte e 4.068 sul bordo hanno il loro lato, così dietro un muro il gioco non le disegna (`tools/facce_nascoste.py`, `FacceNascosteTest`).
- **In cima a Erice le nuvole stanno sopra la testa**, e non stese sulla piana.

## Un mondo vecchio riaperto

- **Un mondo della v0.10.0** si apre: i soldi, la gente e le strade sono quelli di prima; i pezzi di città mai visti nascono come sono oggi. (Il gioco ha chiesto dei «parametri sperimentali» perché era un mondo di prova, con il Nether piatto dei test: in quelli di chi gioca non succede.)
- **Un mondo di oggi**, chiuso e riaperto più volte: niente domande, niente scatti, nei paesi già visti si arriva subito.

## Che cosa si è visto

- I **venticinque comuni**, ognuno dalla sua piazza; gli **ottantotto monumenti**, uno per uno, di fronte; i ventotto punti di vista accanto alle loro fotografie.
- Muri dritti, salite, luce di sera sul Corso, gente al bar di notte, pioggia.
- 93 fogli da leggere, 310 comandi, 111 domande diverse, ogni app del telefono, un cittadino per mestiere.
- 1.707 blocchi posati a mano e cento creature e mezzi, senza un errore.
- Tutto quello che si monta in strada nei ventotto giorni dell'anno: 403 generi di cose, dal banco del pesce ai cordoni di San Silvestro, andati a vedere uno per uno. Quattro non c'erano: un'insegna e due lenzuoli adesso il posto ce l'hanno; la quarta era una salina dove il raccolto non aveva ancora fatto mucchi.
- Due giorni di gioco a tutta velocità, e un mondo chiuso e riaperto.
- Un trasloco che arriva e uno che parte, il 112, lo sportello antiracket, il pranzo dalla mamma, i bambini con le stelline (`parte Vicini`); ogni pagina dell'app Provincia, i venticinque comuni uno per uno, un viaggio in corriera e uno con la nave della notte (`parte Tappe`).
- La pioggia, dalla finestra di una casa: fuori.

## Il giro completo

**Trentasette parti, 2.370 controlli, nessun errore**: la mattina del 31 dicembre, sull'ultima versione, di fila e in un mondo nuovo come quelli di chi gioca (69 minuti). Parte per parte: [reports/test-report.md](../reports/test-report.md).

Ci si è arrivati in due volte. Il primo giro, trentatré parti, aveva trovato ancora quattro difetti (nel catalogo dei pacchi il prezzo sopra il nome, i fenicotteri cercati dove erano ieri, gli autobus vuoti dopo una dormita, il registro che fermava il gioco) e quattro prove che si fidavano del caso. Restavano tre cose mai viste nel gioco: i traslochi, il telefono che risponde, la provincia a tappe. Andandole a vedere è venuto fuori il più grosso di tutti, che nessuna prova aveva saputo dire: **pioveva dentro le case**. Corretto quello, si è rifatto tutto da capo.

Poi la rassegna di tutto quello che si monta in strada in ventotto giorni, le creature piccole da vicino, la pioggia, la notte, e due giorni di gioco a tutta velocità.

## Il file come lo ha chi lo scarica

`python tools/gioco.py --rilascio avvia` accende il gioco come lo ha un giocatore: il Minecraft ufficiale, Fabric Loader, gli argomenti che passa il launcher, e nella cartella `mods` due file soltanto, il jar in `build/libs` e Fabric API. Niente del progetto è a portata di mano, e le parti che valgono solo in sviluppo sono spente. Si fa prima di ogni rilascio. La v0.11.0, il 31 dicembre: dodici parti, 1.805 controlli, nessun errore. Sei con i 4 GB che il launcher dà al gioco su un computer da 16, sei con i 2 GB di uno da 8: anche lì si gioca, a 174 fotogrammi al secondo con una RTX 2060.

### Con Sodium, Iris e uno shader

La v0.11.0 era stata provata senza altre mod. La stessa mattina, con Sodium 0.9.4, mancavano i mezzi vicini e le statue: Sodium ridisegna i cubi delle entità dalle loro misure, e i nostri modelli sono fatti di facce libere. La v0.11.1 lo corregge. `--con <file.jar>`, dopo `avvia`, mette un'altra mod accanto alla nostra; la prova di ogni rilascio adesso comprende questa.

| Che cosa si è guardato | Con Sodium e Iris | Con lo shader (Complementary Unbound 5.5.1) |
|---|---|---|
| Le cento creature, figure e mezzi, a sei a sei | ✅ | ✅ |
| Garibaldi e il leone, Vittorio Emanuele, i santi del Purgatorio, Saturno | ✅ | ✅ Vittorio Emanuele |
| Finestre, portoni, insegne del centro | ✅ | ✅ |
| Gli alberi spogli d'inverno: Sodium legge il terreno da una sua copia, e li mostrava verdi | ✅ corretto | ✅ |
| I muri dritti e le vie in salita | ✅ | non guardati |
| Trapani da Erice, di giorno; le luci di notte: Iris non disegna quello che non conosce, e adesso glielo diciamo | ✅ di giorno | ✅ corretto |

Gli altri shader pack non sono stati provati. Con questo, dove finisce il mondo caricato e comincia quello lontano resta una striscia di foschia azzurra: è la nebbia del pack.

### I bordi neri delle finestre

Guardando le fotografie da vicino, il fianco destro di quasi ogni finestra era nero. Un lato piatto sul bordo del suo blocco prende la luce del blocco accanto, e lì c'è il muro. `tools/facce_nascoste.py` gira quei pezzi di due centesimi di grado: non si vede, e il lato torna del colore della pietra. 1.183 pezzi in 629 modelli.

## Che cosa resta

Quello che aspetta il proprietario: il **server dedicato** con la prova di carico (serve l'EULA di Minecraft), i **GameTest** di Fabric, il siciliano riletto da chi lo parla a Trapani, i **muri dritti e le salite** in tutta la provincia ([STRADE_VERE.md](STRADE_VERE.md)).

Due limiti che si conoscono: diciotto case su 1.066 non si salgono fino all'ultimo piano ([STRADE_VERE.md](STRADE_VERE.md), la prova di camminata), e con le salite dappertutto il pianterreno accanto ai portoni resta a scalini.
