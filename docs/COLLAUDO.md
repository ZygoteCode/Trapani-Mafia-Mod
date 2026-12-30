# Il collaudo nel gioco (fase 33)

Dal 15 dicembre 2026 il gioco non era più stato acceso: diciassette fasi scritte e provate senza vederle. Il 30 dicembre si accende. Qui sta che cosa si è provato, che cosa si è trovato, che cosa resta.

## Come si fa

`python tools/gioco.py avvia` accende il gioco **su uno schermo tutto suo, che nessuno vede**: niente finestre sul computer di chi lavora, sei processori, quattro giga, trenta fotogrammi. Resta acceso e fa quello che gli si scrive, una riga alla volta (`python tools/gioco.py fai "vai -529 ~ 199; pronto; foto corso"`): così una sola accensione basta per cento prove. Con `--ferma-se` si spegne da solo quando il computer serve ad altro.

- **Le parti dello scenario** (`parte City`, `parte Viste`, `parte Monumenti`, `parte Events`, …): i controlli scritti fase per fase. `runAutotestCity` le fa tutte di fila.
- **Le prove a tappeto**: `parte Comandi` (ogni comando con ogni parola che suggerisce), `parte Telefono` (ogni app, da cima a fondo), `parte Mestieri` (uno per mestiere, nei suoi vestiti), `parte Chiacchiere` (a chiunque s'incontra si chiede tutto quello che offre).
- **La rassegna**: `cose 0 28` (tutto quello che si monta in strada nei ventotto giorni, un genere per volta), `blocchi`, `creature`.
- **Sempre accese**: ogni parola della mod senza traduzione e ogni pezzo che si guasta contano come errori.

## Che cosa si è trovato, il 30 dicembre 2026

**Il mondo non si apriva.** Tre cause, una sotto l'altra, e nessuna si vedeva senza il gioco:
1. Venti comandi usavano gli argomenti della libreria e non quelli di Minecraft 26.4: il server si rifiutava di partire.
2. Tredici suggerimenti dei comandi, lo stesso.
3. Il piattello del tiro a volo creava un oggetto prima che il gioco sapesse di che cosa è fatto: tutte le risorse buttate, schermo nero.

**E poi**, ognuno con la prova che adesso lo prenderebbe:
| Difetto | Correzione | Prova |
|---|---|---|
| Sette modelli fuori dai limiti del gioco: vetrine e pattino invisibili, tre oggetti in mano senza forma | rimisurati, anche nei progetti Blockbench e nei generatori | `FileDelGiocoTest` |
| Dieci disegni di misura strana toglievano a **tutti** i blocchi le copie per la distanza: muri che sfarfallano da lontano | allargati (`tools/sedici.py`) | `FileDelGiocoTest` |
| Due suoni della cava mai sentiti | nome giusto | `AvvioTest` |
| Un cittadino che rinuncia al posto a sedere, o un ufficio con più sportelli del previsto, faceva crollare **tutto** il gioco | corretti; e ogni parte della mod ha un riparo (`Riparo`): chi sbaglia si ferma da solo, lo scrive nel registro e il resto va avanti | lo scenario conta ogni guasto |
| `/trapani armi persone true` accendeva il danno alle persone, che per regola si scrive solo a mano nel file | da comando si può solo spegnere | `ArmiBaseTest` |
| `/trapani vai comune trapani` non trovava la strada | tutti e venticinque i comuni, per nome | `parte Comandi` |
| In città nessuno era infermiere o macellaio; in un mondo su tre nemmeno giornalista, in altri nessun magistrato o salinaro | c'è sempre qualcuno, anche nei mondi già cominciati | `RuoliTest` |
| Nel telefono nomi e numeri accavallati, righe tagliate, «per per la pioggia» | vanno a capo | `parte Telefono` |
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
| Finestre e pagine che si aprivano da sole davanti a chi cammina: il voto del Comune, la lettera della prefettura, il cane smarrito | una riga in chat con «[Rispondi]» o «[Apri]», buona per un giorno (`Scelte.quandoVuole`, `Pagine.quandoVuole`) | a occhio |
| Lo schermo del conto alla rovescia scriveva sette quadratini: il carattere delle lampadine aveva solo le cifre. Senza virgola anche i prezzi del benzinaio | le lettere, i due punti, la virgola | `LuminoseTest` |
| La piazza di San Silvestro mezza vuota, i fuochi piccoli come polvere | sessanta persone intorno a chi gioca invece di quaranta; una scintilla lontana resta un punto di luce | giro di San Silvestro |
| I lampioni alti facevano luce per aria e non per terra | una parte della luce scende (`aTerra`) | a occhio |
| Dopo aver dormito, o aprendo il mondo, le strade restavano vuote anche per tre quarti di minuto: 3.700 persone dovevano sapere che cosa fare e glielo si diceva un pezzetto al secondo | un pezzetto a ogni passo: in uno o due secondi la città è in piedi (`PopulationDirector`) | `AvvioTest` misura i programmi di tutti; `parte Usi`, `parte Events` |
| Chi doveva comparire davanti agli occhi non compariva mai: i musicisti non salivano sul palco se il pubblico era già lì, i crocieristi mancavano dal Corso | arriva a piedi da dietro l'angolo | `parte Events` |
| Chi racconta la storia di un luogo quel giorno era all'asta del pesce | tocca a chi è libero, giorno per giorno | `parte Events` |
| Un albero nato dove il giardiniere aveva messo una margherita restava per aria | il tronco si fa posto tra erba, fiori e siepi | `parte City` |
| L'ambulante col motocarro spesso non passava | prova più strade prima di rinunciare | `parte Events` |
| Nel Bastione Conca abitava gente, con il portoncino di legno nel muro | nei castelli e nei bastioni non abita nessuno | `MonumentsTest` |
| `/trapani vai comune …` in nove paesi su ventiquattro metteva dentro una casa: la mappa conosce un paese da un punto, non dalla sua piazza | si arriva nella piazza che ha un nome, la più vicina al municipio e alla chiesa madre, o dove si vede più lontano; mai con un lampione in faccia (`InPiazza`) | `InPiazzaTest` |
| Una chioma ad altezza d'uomo chiudeva la passeggiata di tramontana | sopra strade e passeggiate una chioma sta più in alto di chi passa | `parte City` |
| Il pino in piazza a Castelvetrano aveva il tronco in due pezzi, uno accanto all'altro | tronchi e rami storti girano un lato per volta (`Trees.limb`) | a occhio |
| Due targhe di Marsala restavano scritte nei dati anche dove il blocco non c'era più | chi copre un blocco ne porta via anche i dati (`CityChunkBuilder.leftovers`) | il registro del gioco |
| Il mondo di prova chiedeva «parametri sperimentali» a ogni apertura | era il mondo piatto dei test del gioco, non la mod: adesso il collaudo ne fa uno come quelli di chi gioca, e controlla che la domanda non ci sia | ogni avvio |
| Due postierle su cinque nelle mura di Erice non si attraversavano: sotto l'architrave passava un sentiero in salita, e chi andava a piedi non ci stava | dove il sentiero sale l'architrave è un blocco più in alto (`CityChunkBuilder.architrave`) | `PostierleTest`, `parte City` |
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
| Andare in un paese mai visto (`/trapani vai`, treno, aliscafo) | tutti fermi per 4 secondi | si arriva in 0,5–0,7 s, quando il posto è pronto, e il gioco non si ferma (`Arrivo`) |
| Leggere un riquadro della provincia | 551 ms, spesso mentre si gioca | 60–110 ms, letto prima di arrivarci (`CityRepository.intorno`) |
| Mezzanotte, il giorno che cambia | quattro scatti da 65 a 105 ms | nessuno: chi monta le cose del giorno risponde un po' alla volta (`SetUps.raccogli`) |
| Una persona seduta che resta indietro | fino a 456 ms: il gioco ricaricava il pezzo di mondo per farla alzare | niente |
| La piazza più larga di un paese, il posto per il consorzio, il percorso delle processioni, i vigili agli incroci | da 40 a 450 ms al primo che chiedeva | si cercano da parte (`Preparativi`) |
| Il salvataggio, ogni cinque minuti | 190 ms per scrivere 3.600 cittadini | 12 ms: chi sono si scrive una volta (`Compatto`); i mondi di prima si leggono ancora |
| Il primo sguardo a una nave, a un aereo, a una statua | un fotogramma da 70 a 280 ms | il modello si costruisce da parte (`Aparte`) |
| Il primo viaggio di un mondo nuovo | 1,8 s: dopo il salto il gioco guardava ancora il blocco sotto i piedi del posto lasciato, e aspettava che tornasse | chi va lontano dimentica il terreno di prima (`EntityMixin`): vale anche per `/tp` e per chi scende dal treno |
| Aprire un mondo già cominciato | 1,8 s fermi nei primi passi, per disporre i posti di tutti i parcheggi | si fa dietro la schermata del caricamento, più parcheggi insieme |
| Arrivare vicino a un tavolo da gioco, a una palestra, a un viale da potare | da 90 a 725 ms, ad aspettare il pezzo di mondo accanto | si guarda solo quello che c'è già (`Arrivo.intorno`) |

**La batteria intera dei test**, il 30 dicembre alle 18: 1.988 prove, tutte verdi (una sola rossa, un elenco da riscrivere, subito rifatta).

A regime il server lavora tre millesimi e mezzo per passo su cinquanta, con quaranta persone in strada.

## Che cosa c'è di nuovo, a guardarla

- **La città lontana.** Oltre i pezzi di mondo caricati Trapani era una distesa color sabbia. Adesso ci sono le case, una per fronte, con l'altezza e il colore che hanno, le strade e gli alberi: fino a nove chilometri, da Erice, dalle saline, dal mare; di notte le finestre accese (`Lontane`, `Panorama`; si spegne con `performance.farHouses`). Le immagini di prova stanno in `build/panorama`.
- **Le icone del telefono**: 42 disegni al posto di due o tre lettere (`tools/gen_icone_telefono.py`).
- **Facce che nessuno vede** [NC2-30]: su 174.940 facce dei modelli, 1.127 coperte da altri pezzi sono state tolte e 4.068 sul bordo hanno il loro lato, così dietro un muro il gioco non le disegna (`tools/facce_nascoste.py`, `FacceNascosteTest`).
- **In cima a Erice le nuvole stanno sopra la testa**, e non stese sulla piana.

## Che cosa si è visto

Muri dritti, salite, luce di sera sul Corso, gente al bar di notte; i primi 10 monumenti su 88 come da progetto (gli altri 78 sono da rifare: la prova si era fermata lì); 1.707 blocchi posati a mano senza un errore; cento creature e mezzi che nascono senza un errore, i grandi guardati uno per uno, i piccoli no; 310 comandi e 111 domande diverse senza un errore. Sul Corso, con una RTX 2060, 288 fotogrammi al secondo prima della città lontana e 211 dopo, con un altro programma che usava la scheda.

## Che cosa resta

Gli altri monumenti; i giri delle fasi 29 e 30, delle case e delle botteghe; un mondo vecchio riaperto; i 25 comuni con i tempi; la batteria intera dei test; le foto a confronto; il server dedicato e i GameTest, che aspettano il sì del proprietario.
