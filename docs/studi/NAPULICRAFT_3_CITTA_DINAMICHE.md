# Napulicraft 1.2.0, terza lettura: città e dinamiche di gioco

Studio del 23 dicembre 2026, chiesto dal proprietario per allargare la roadmap. Codice delle voci: **[NC3-101]** e seguenti. Continua [NAPULICRAFT_ANALISI.md](NAPULICRAFT_ANALISI.md) ([NC-n]) e [NAPULICRAFT.md](NAPULICRAFT.md) ([NC2-n]); ciò che sta lì non si ripete. Modelli 3D, tecnica generale e difetti hanno studi propri.

**Come è stato fatto.** Letto il codice, niente avviato. I riferimenti `File.java:riga` sotto «loro» sono al commit `9a51d41`; quelli che cominciano con «nostro» sono ai nostri file del 23 dicembre. Si prendono idee, tecniche e numeri; codice, testi, texture, modelli e suoni si rifanno. Dove scrivo **deduco**, è un ragionamento sul codice, non una cosa vista nel gioco.

**Lasciato fuori:** Lotto e gratta e vinci (azzardo con premi), armi, colpi, droga, persone e squadre reali, marchi.

---

## 1. Che cosa è cambiato

Un solo commit, `9a51d41` («sports, daily life, the games hall and new vehicle models»): 771 file nuovi, 159 modificati, 3 tolti; tra Java e documenti 204 file, +17.686 / −813 righe. Le note sono in `docs/CHANGELOG-1.2.0.md`.

| Area | Novità lette nel codice |
|---|---|
| Sport | basket uno contro uno su 33 campetti veri, pallavolo 3 contro 3 su 14, tennis su 62 (`sport/.../campetti.json`), boxe, kickboxing e judo al centro sportivo; calcio con cross, colpo di testa, scivolata, tuffo del portiere (`MatchMoves.java`) |
| Sala giochi | 6 piste da bowling, 4 biliardi, 2 biliardini, 2 bersagli, 2 macchine del canestro, 2 gabbie di battuta (`GameHall.java:162-170`) |
| Vita quotidiana | benzina e 156 distributori veri con il benzinaio al lavoro, 8 autovelox, mezzi ritrovati, negozio aperto più vicino, 8 specie di pesce, qualcuno dietro ogni banco |
| Città | sala vendita da 13 × 13 per ogni negozio, caffè servito, circoli degli anziani, cantieri con i curiosi, dodici passaggi disegnati a mano nei Quartieri (`QuartieriPassages.java:13-24`) |
| Informazione | meteo per quarti di giornata con previsione a cinque giorni, due giornali di cinque pagine, radio anche in auto |

### Che cosa insegna davvero

1. **Prima il gesto, poi la palla.** Ogni mossa dichiara durata e *tick di contatto* (`SportAction.java:18-37`): il server fa partire l'animazione, e la palla cambia rotta solo quando la mano arriva. Serve a tutti gli sport.
2. **La palla vola su una curva nota** (`NetGame.java:34-56`): si calcola dove e quando cadrà, e si dice al giocatore «è tua, qui, tra poco». Il giocatore si diverte perché **capisce**, non perché è facile.
3. **Si entra cliccando chi gioca.** Il campo è vivo anche senza giocatori; uno prende il posto di un abitante, e uscendo l'abitante torna (`NetCourts.java:96-111`).
4. **Un errore spiega se stesso:** «Troppo presto», «Troppo lontano», «Non due volte di fila» (`VolleyGame.java:226-230`).
5. **Un tiro viaggia come pochi numeri** e ogni client rifà la stessa fisica (`GameTable.java:21-25`): tutti vedono la stessa partita senza traffico. Da noi il biliardo fa già così, ma solo per chi gioca.
6. **Lo stesso fatto in quattro posti:** il meteo di giornale, telefono, TV e radio esce da una funzione sola (`CityWeather.java:145-149`).

### Dove sbaglia (da non imitare)

- **La difficoltà sale e non scende mai.** L'avversario cresce con le vittorie totali (`NetCourts.java:102`, `Dojo.java:30`): 0,06 a vittoria fino al tetto, senza mai guardare le sconfitte.
- **Aprire un campo cambia il mondo per sempre:** spiana, toglie tronchi e foglie fino a dodici blocchi, posa luci (`NetCourts.java:58-72`), senza rimettere a posto.
- **Il negozio è altrove:** un teletrasporto in una stanza uguale per tutti in un'altra dimensione (`SalesRooms.java:91-113`). Le nostre botteghe vere valgono di più.
- **Il pesce pescato con la canna si vende al ristorante** (`GulfFishing.java:89-102`): per chi pesca per sport la vendita è vietata (vedi [NC3-118]). E si pesca la stessa cosa ovunque.
- **I circoli non si giocano:** si guardano soltanto, con gli stessi nomi in tutti e cinque, e gli scacchi ripetono due partite scritte (`SeniorClubs.java:126-133`, `:224-227`).
- **Una buca dura un minuto** (1.200 tick, `RoadWorks.java:54`) e ne nasce una vicino a ogni giocatore ogni quattro minuti: la città sembra rompersi per lui.
- Gli autovelox avvisano a 45 metri, anche 28 se non c'è spazio (`SpeedCameras.java:107-116`): troppo tardi per frenare con calma.

---

## 2. Loro e noi

«Noi» = cercato in `src/features`; ✅ c'è, 🟡 in parte, ❌ manca.

| Tema | Loro | Noi | Che cosa ne facciamo |
|---|---|---|---|
| Scelta dei luoghi | tutto da OSM, più passaggi disegnati a mano | ✅ meglio: OSM, carta regionale, monumenti | — |
| Interni dei negozi | stanza standard in altra dimensione | ✅ meglio: piante vere, `Premises`, merce in vetrina | — |
| Orari dei negozi | 4 fasce fisse (`ShopHours.java:50-58`) | ✅ molto meglio: `Bottega`, controra, riposo, ferie, turni | — |
| Negozio aperto più vicino | `/vicino` (`NearMe.java`) | ✅ app Guida, scheda «Aperti» (nostro `GuideApp.java`) | — |
| Caffè e piatto serviti | coda, banco o tavolo, tazzina che resta (`CafeService.java`) | 🟡 il barista fa la scena, il cameriere porta il piatto (nostri `Banconi.java`, `Cucina.java`) | [NC3-131] |
| Cantieri | buche con tre curiosi che commentano | 🟡 cantieri molto più ricchi, senza curiosi (nostro `CantieriAperti.java:77`) | [NC3-128] |
| Porto e golfo | navi ferme che ondeggiano, incendio con Canadair | ✅ meglio: traghetto, crociera, flotta, asta, incendi | — |
| Pesca del giocatore | 8 specie, peso, ore, misura minima | ❌ nessun uso della canna nel codice; idea in [AD-39] | [NC3-118…120] |
| Campi sportivi | posizione, asse, misure, sport | 🟡 109 aree `PITCH` nella città, ma lo sport del dato si perde (nostro `CityBuilder.java:1370`) | [NC3-101] |
| Basket | uno contro uno giocabile | 🟡 partita da guardare (nostro `basket/Partita.java`) | [NC3-106] |
| Pallavolo, tennis | giocabili | 🟡 la rete del beach volley c'è, si guarda (nostro `Lidi.java:480`); il tennis ❌ | [NC3-107], [NC3-109] |
| Calcio | undici contro undici | 🟡 torneo dei rioni da guardare (nostro `Torneo.java`) | [NC3-108] |
| Arti marziali | tre discipline con cinture | ❌ (c'è la palestra popolare, dove si va e basta) | [NC3-110] |
| Biliardo | palla otto, visto da tutti, anche in due | 🟡 cinque birilli, regole italiane, ma lo vede solo chi gioca | [NC3-113] |
| Carte | si guardano | ✅ briscola e scopa giocate (nostro `Tavolino.java`); i vecchi tra loro ❌ | [NC3-114] |
| Calcio balilla | asta, tiro, due giocatori | 🟡 pallino su una riga di testo (nostro `Balilla.java:36`) | [NC3-116] |
| Record | primato per gioco, sul giornale (`GameRecords.java`) | 🟡 classifica in bacheca (nostro `Classifica.java`) | [NC3-117] |
| Benzinaio | sette passi visibili, servito o da soli, mestiere | 🟡 un clic e tre «tic»; niente pompe nei paesi | [NC3-122…124] |
| Autovelox | 8, con cartello e multa | ❌ (verbali ✅, nostro `Verbali.java`) | [NC3-125] |
| Mezzi lasciati in giro | elenco, GPS, suono (`MyVehicles.java`) | ❌ | [NC3-126] |
| Autoradio | sincronizzata sul mezzo, si sente fuori | 🟡 solo per chi guida (nostro `Autoradio.java`) | [NC3-127] |
| Meteo | quarti di giornata, cinque giorni, attendibilità | 🟡 un giorno alla volta, allerta il giorno prima (nostri `Tempo.java`, `Allerte.java`) | [NC3-121] |
| Giornale | articoli dai fatti, la copia resta del suo giorno | 🟡 titoli dei fatti, ma la copia di ieri mostra le notizie di oggi | [NC3-129] |
| Televisore | trasmette meteo e partite | 🟡 app «Tele Drepano»; l'apparecchio in casa non fa niente | [NC3-130] |
| Bowling | sì | ❌ | **no**: nel file OSM che usiamo non c'è nessun bowling in provincia |

**Conta nuova sui dati nostri.** Con uno script mio ho letto `city-data/osm/isole-latest.osm.pbf` in un riquadro che contiene la provincia (12,2–13,1° E, 37,5–38,25° N, più Marettimo e Pantelleria: prende anche qualche comune di Agrigento e Palermo, quindi i totali sono per eccesso):

| Che cosa | Nel riquadro | Intorno a Trapani ed Erice |
|---|---|---|
| campi da calcio | 186 | 38 |
| campi da tennis | 145 | 20 |
| campi senza sport indicato | 83 | 26 |
| basket | 17 | 6 |
| padel | 9 | 9 |
| beach volley / pallavolo | 3 / 3 | 1 / 1 |
| bocce | 4 | 0 |
| distributori | 223 | 40 |
| scivoli per barche | 28 | — |

---

## 3. Le voci

Campi: **Gioco** (che cosa vede e fa il giocatore), **Regole**, **Riusa**, **Prove**, **Sforzo** (S giorni pochi, M, L), **Fase**. Tutte si aggiungono alla roadmap; dove una voce dà corpo a una già scritta, lo dice.

### A. Le fondamenta dei giochi

**[NC3-101] I campi veri, uno per uno**
- **Gioco:** il campo da basket ha i canestri e le sue righe, quello da tennis la rete, girati come dal vero.
- **Regole:** l'importatore tiene il tag `sport` e calcola centro, asse lungo, lunghezza e larghezza del rettangolo; 83 campi senza sport restano prati neutri, senza indovinare. Un campo è giocabile solo se il dislivello è al massimo un blocco e le misure stanno in una forbice (basket 22–32 × 12–18 m, tennis 22–40, padel 18–22). Loro partono dagli stessi quattro dati (`NetCourts.java:29-34`), ma noi **non spianiamo**: chi non è piano non si gioca. Gli arredi si montano e si tolgono, senza toccare alberi o blocchi dei giocatori.
- **Riusa:** nostri `src/importer/.../CityBuilder.java:1370`, `world/city/CityEnums.java:100`, `world/live/Campetti.java` (misure e porte), `world/live/SetUps.java` (montare e smontare).
- **Prove:** conta per sport uguale a quella del file; asse giusto su cinque campi scelti; nessun campo dentro un edificio; formato vecchio ancora leggibile.
- **Sforzo:** M. **Fase:** 32 (prima di ogni sport). Prerequisito di 106, 107, 109.

**[NC3-102] La palla che dà appuntamento**
- **Gioco:** un cerchio a terra dice dove cadrà la palla, una barra quando colpirla; guardando si sceglie dove mandarla. Il corpo comincia il gesto prima, e la mano incontra la palla.
- **Regole:** un nucleo puro `Volo` (partenza, velocità, tick d'inizio) con tre domande: dove sei al tick *t*, quando scendi alla quota *h*, quando passi la rete. Sopra, un arbitro per sport. Ogni gesto dichiara durata e contatto (loro: bagher 14 tick, contatto al 5; schiacciata 24 e 8; servizio 14 e 2). Decide il server; la qualità del colpo dipende da distanza e altezza, l'errore di mira cresce quando la qualità scende.
- **Riusa:** nostri `residents/model/Gesto.java` con le clip di Blockbench, `events/basket/PalloneEntity.java`, `events/basket/Partita.java` (coordinate di campo).
- **Prove:** la curva arriva dov'è mirata; sopra la rete quando deve; mondo → campo → mondo senza perdita; partite intere tra abitanti che finiscono e hanno scambi veri (loro chiedono più di 4,5 tocchi a scambio, `NetGameTest.java:38`).
- **Sforzo:** M. **Fase:** 32.

**[NC3-103] Il posto di chi gioca**
- **Gioco:** al campetto due ragazzi giocano davvero. Un clic su uno dei due: «Vo' jucari? Pigghia u me postu», e si entra. Chi esce lascia il posto; un secondo giocatore ne prende un altro.
- **Regole:** il campo esiste solo con un giocatore entro 80 blocchi; i posti vuoti li tengono residenti del **censimento** che a quell'ora sono liberi e abitano vicino, non comparse. Si esce allontanandosi, salendo su un mezzo, disconnettendosi: sempre con restituzione del posto, mai bloccati. Un'attività alla volta (gli sport si escludono con carte, turni, fermo). La difficoltà segue le **ultime cinque** partite, in su e in giù: è la correzione al loro difetto.
- **Riusa:** nostri `residents/sim/Programme.java` (chi ha qualcosa da fare), `CittadinoEntity`, `dialogue`, `core/Sessione.java`.
- **Prove:** entrata, uscita, morte, chunk scaricato, due giocatori sullo stesso posto; difficoltà che scende dopo tre sconfitte; nessun residente in due luoghi.
- **Sforzo:** M. **Fase:** 32.

**[NC3-104] Aiuti e tasti, uguali per tutti i giochi**
- **Gioco:** in alto i tasti veri del momento (cambiano tra battuta e gioco), al centro una parola che spiega l'errore. Chi vuole ha più tempo.
- **Regole:** un solo riquadro per tutti i minigiochi, che legge i tasti dell'utente e non lettere fisse; al massimo cinque righe. Finestra del tempo in tre misure (stretta, normale, larga). Il momento giusto si riconosce da **forma e suono**, non solo dal verde, come da loro (`NetClient.java:69-75`). La visuale passa da dietro e torna com'era; opzione per restare in prima persona.
- **Riusa:** nostri `core/TrapaniConfig.java` (sezione `Accessibility`), `client/Talianu.java` (italiano accanto al siciliano).
- **Prove:** testo nelle tre lingue entro la larghezza; visuale ripristinata anche se si esce dal mondo a metà.
- **Sforzo:** S. **Fase:** 32, insieme alla 102. Il cùscusu, il corallo e il biliardo lo adottano dopo.

**[NC3-105] Il giocatore automatico che misura il divertimento**
- **Gioco:** niente di visibile; i giochi escono già equilibrati.
- **Regole:** per ogni gioco una prova finge un giocatore che preme **al momento giusto** e uno che preme **troppo presto**: il primo deve vincere, il secondo perdere più spesso. È la loro prova migliore (`NetGameTest.java:76-83`). Si aggiungono durata della partita (da 2 a 6 minuti) e numero di scambi.
- **Riusa:** JUnit puro, come nostri `BiliardoTest` e `CarteTest`; niente server di Minecraft, quindi nessuna licenza da accettare.
- **Prove:** è una prova; seme fisso, tre livelli di abilità.
- **Sforzo:** S. **Fase:** 32, poi 33.

### B. Sport

**[NC3-106] Uno contro uno al campetto**
- **Gioco:** basket di strada: palleggio, finta, tiro tenendo premuto e lasciando in cima al salto, entrata a canestro se si corre verso il ferro, stoppata e palla rubata. La città ha il basket nel cuore: qui finalmente si gioca.
- **Regole:** a undici; un punto da dentro, due da fuori; chi recupera deve uscire dall'arco. Rilascio migliore al nono tick, tolleranza di uno (`BasketGame.java:18`, `:196-198`). Il difensore vicino sporca il tiro. Nessun premio in denaro: rispetto del quartiere, e chi perde offre la granita se vuole.
- **Riusa:** 101–104; nostri `events/basket/CestistaEntity.java` (clip di palleggio, tiro, difesa), `PalloneEntity.java`; le scenette per chi guarda.
- **Prove:** ferro, tabellone, canestro pulito; punteggio; il tiratore preciso segna oltre il 60%, chi rilascia a caso sotto il 25%.
- **Sforzo:** M. **Fase:** 32; dà corpo a [NC-92] e [AD-38]. **È il primo sport da fare.**

**[NC3-107] Beach volley al lido**
- **Gioco:** d'estate, alla rete che c'è già sulla spiaggia libera, si entra in due contro due: ricezione, alzata, schiacciata, tuffo nella sabbia.
- **Regole:** a undici, tre tocchi, mai due di fila. Il campo segue lo spazio della rete posata oggi (cinque celle per nove), non le misure ufficiali. **Il vento del giorno sposta la palla:** poco con il ponente, e con il maestrale non si gioca, come dice già la bandiera rossa. Solo nelle ore del lido.
- **Riusa:** 102–104; nostri `world/live/Lidi.java:480` (rete e quattro posti), `core/CityWeather.java`, `Bathers`.
- **Prove:** curva con vento; nessuna partita con bandiera rossa; i posti tornano ai bagnanti.
- **Sforzo:** M. **Fase:** 32 (estate), legata a [PV-18].

**[NC3-108] Il calcetto, e il torneo dei rioni giocato davvero**
- **Gioco:** il giovedì sera cinque contro cinque; il giorno 20 del ciclo si può giocare per il **proprio quartiere** al torneo che oggi si guarda.
- **Regole:** due tempi da due minuti; passaggio, tiro, contrasto, richiesta di palla; il portiere legge il tiro con un errore, e si tuffa. Oggi il vincitore è una funzione del ciclo (nostro `Torneo.java:63`): se qualcuno gioca, il risultato vero si **salva** e vale per telefono e Gazzetta; altrimenti resta la funzione. Niente scommesse, niente pacchetti.
- **Riusa:** 102–104; nostri `events/Torneo.java`, `world/live/Campetti.java`, `events/Prenotazioni.java` per il campo.
- **Prove:** risultato giocato uguale ovunque lo si legga; partita interrotta a metà; dieci minuti tra abitanti senza palla ferma.
- **Sforzo:** L. **Fase:** 32; completa [NC-91] e [AD-36]. Dopo 106 e 107, che collaudano il motore.

**[NC3-109] Tennis e padel**
- **Gioco:** dritto, rovescio, pallonetto, servizio con lancio e colpo. A padel la palla rimbalza sui vetri e resta viva.
- **Regole:** tennis a due giochi, seconda di servizio, doppio fallo; padel in coppia, a due giochi, con sponda dopo il rimbalzo. La sponda è l'unica fisica nuova.
- **Riusa:** 101–104. I nove campi da padel del riquadro sono tutti intorno a Trapani ed Erice: lì ha senso cominciare.
- **Prove:** conteggio 15-30-40-vantaggio; sponda; tre colpi a punto almeno.
- **Sforzo:** M. **Fase:** 32; completa [AD-36]. Dopo la 106.

**[NC3-110] Il judo nella palestra popolare**
- **Gioco:** nel bene confiscato diventato palestra, il maestro in pensione insegna: la presa, lo squilibrio **a tempo**, la proiezione. Le cinture sono il segno degli anni di pratica, e i ragazzi del quartiere guardano.
- **Regole:** un segno va avanti e indietro, si tira quando è al centro: bene entro 0,10, a metà entro 0,24, oltre si perde equilibrio (`JudoMatch.java:124-133`). Tre proiezioni dalla direzione tenuta. Saluto all'inizio e alla fine. **Nessun danno, nessuna ferita, nessun colpo usabile fuori dal tatami.** Le mosse sono simboliche, non istruzioni. Prima il judo soltanto; la boxe leggera, con guanti e caschetto, solo se piace.
- **Riusa:** 103–105; la palestra popolare e il suo orario [NC-93], `civic/ConfiscationPlanner.java`; il servizio che tiene i ragazzi lontani dalle organizzazioni c'è già.
- **Prove:** fuori dal tatami le mosse non partono; vince chi tira a tempo; cintura con le vittorie e mai comprata.
- **Sforzo:** L (due corpi che si tengono: animazioni difficili). **Fase:** 32; completa [NC-93].

**[NC3-111] Un remo nella regata dei quartieri**
- **Gioco:** il giorno 14 chi abita in un quartiere in gara può sedersi al posto di un vogatore: la voce del timoniere dà il colpo, e si tira insieme agli altri. Chi va fuori tempo sente il gozzo frenare.
- **Regole:** una palata ogni 40–46 tick; il centro del tempo si stringe negli ultimi cinquanta metri. Il giocatore conta per **un remo su quattro**: la forza dell'equipaggio resta nella forbice di oggi (0,94–1,06, nostro `Corsa.java:140`), così si può vincere ma non volare. Risultato salvato se qualcuno ha remato. Allenamento libero la sera prima.
- **Riusa:** nostri `events/Regata.java`, `events/regata/Corsa.java`, `GozzoRegataEntity.java` con le clip della voga; il ritmo del judo; 104.
- **Prove:** con tempo perfetto la barca guadagna il giusto e non di più; uscita a metà gara; maestrale che rinvia.
- **Sforzo:** M. **Fase:** 32 (accanto a [AD-40]). **Molto trapanese e poco codice nuovo.**

**[NC3-112] La cialoma: la memoria della tonnara**
- **Gioco:** un anziano tonnaroto, a Favignana o a Bonagia, chiede una mano per far vedere ai ragazzi come si tirava la rete: lui dà la voce, gli altri rispondono, e a ogni risposta si tira insieme. La rete che sale è **vuota**: è una prova, non una pesca.
- **Regole:** gioco a chiamata e risposta su quattro tempi; ogni errore fa scivolare la rete, nessuno perde. Alla fine il racconto: com'era il lavoro, perché è finito, che cosa resta. Nessuna mattanza mostrata. Melodia e parole **scritte da noi**, dichiarate come tali: i testi tradizionali vanno prima controllati.
- **Riusa:** il ritmo di 110 e 111; nostri `tools/gen_musica.py`, `events/Leggende.java`, app Storia, scheda della tonnara [21].
- **Prove:** tempo uguale per tutti quelli che tirano; si finisce sempre; testi in tre lingue.
- **Sforzo:** M. **Fase:** 32, legata a 12 e 20 (Favignana, Valderice). Fonti: [Tonnara di Favignana](https://en.wikipedia.org/wiki/Tonnara_di_Favignana), [The Mattanza](https://trapaniwelcome.it/localita-Favignana-en.html): il canto che dà il tempo alle reti è riportato da più fonti; origine del nome e testi **da verificare**.

### C. Circoli, bar, oratori

**[NC3-113] Il tavolo che vedono tutti, e l'amico davanti**
- **Gioco:** al circolo si gioca a biliardo o a scopa contro un **amico**, e chi sta intorno vede le palle correre e le carte scendere sul tavolo vero.
- **Regole:** il tiro resta ciò che è già da noi (angolo e forza, stessa fisica dai due lati); cambia chi lo riceve: tutti entro 24 blocchi. Le carte in mano restano segrete, sul tavolo si vede solo ciò che è scoperto. L'amico si siede e ha un minuto per confermare; chi si alza perde la partita, non altro. Loro mettono la stessa cosa in un'entità sola (`GameTable.java:41-66`).
- **Riusa:** nostri `usi/Biliardi.java`, `usi/biliardo/Biliardo.java`, `usi/Tavolino.java`, `usi/carte/*`, `client/BiliardoScreen.java:61`.
- **Prove:** due client con la stessa posizione finale; mai la mano dell'altro nel pacchetto; abbandono.
- **Sforzo:** M. **Fase:** 32 ([AD-42]); utile subito in più giocatori.

**[NC3-114] I vecchi giocano davvero**
- **Gioco:** nei circoli e davanti ai bar due pensionati giocano a scopa o a dama, carta dopo carta, con le regole vere; si può restare a guardare, fare un commento, farsi mandare via con garbo.
- **Regole:** partita mossa dai motori che abbiamo già; una mossa ogni sei secondi, solo con un giocatore entro 20 blocchi; punteggio con il gesso sulla lavagna. Un suggerimento giusto fa ridere, il terzo stanca. I giocatori sono residenti con il loro nome, diversi a ogni circolo. La dama è nuova: presa obbligatoria e mossa scelta con un minimo di testa, non a caso come da loro (`SeniorClubs.java:423`).
- **Riusa:** nostri `usi/carte/{Briscola,Scopa}.java`, `Gesto.GIOCA_CARTA`, `Gesto.TIENE_CARTE`, `Programme`, la tavola di 113.
- **Prove:** partite intere tra due abitanti, sempre legali e finite; nessun conto quando non guarda nessuno.
- **Sforzo:** M. **Fase:** 32 ([AD-42], [AD-43], [AD-44]).

**[NC3-115] Bocce**
- **Gioco:** pallino, due bocce a testa, accosto o bocciata; quando non si capisce chi è più vicino, il vecchio tira fuori lo spago e misura.
- **Regole:** a undici; mira con lo sguardo, forza tenendo premuto; la terra frena in modo diverso dove è battuta. Fisica con seme, come il biliardo. Nella mappa del riquadro i campi di bocce sono quattro (uno a Pantelleria), nessuno a Trapani: in città un campo **dichiarato di fantasia** in un giardino con spazio, o in un bene restituito per gli anziani.
- **Riusa:** la fisica pura di `Biliardo`, 104, 113; `civic` per il centro anziani.
- **Prove:** due lati uguali; misura giusta al millimetro; partita tra abitanti.
- **Sforzo:** M. **Fase:** 32 ([AD-43]).

**[NC3-116] Il calcio balilla vero, e le freccette del pub**
- **Gioco:** all'oratorio e al lido le stecche si muovono con il mouse e la palla rotola davvero; con un amico dall'altra parte. Al pub il bersaglio: la mano trema, si ferma per un attimo, poi si stanca.
- **Regole:** calcio balilla a sei gol, niente «rullata»; stato in un solo numero per tick, quindi leggero in rete (`FoosballPhysics.java:97-100`). Freccette 301 a chiusura esatta; la mano è ferma al meglio dopo poco più di un secondo (`GameScreen.java:194-197`). L'attuale `Balilla` resta come variante semplice per chi non usa bene il mouse.
- **Riusa:** nostri `events/chiesa/Oratorio.java`, `Balilla.java`, 104, 113.
- **Prove:** la palla non resta mai ferma più di un secondo; il bersaglio dà i punti giusti ai bordi; vince chi aspetta la mano ferma.
- **Sforzo:** M. **Fase:** 23 (oratorio) per il primo, 22 ([CO-15], pub) per il secondo.

**[NC3-117] Il primato del quartiere**
- **Gioco:** «Miglior serie al canestro di Villa Rosina: 9, di Tano, 14 maggio». Battuto, il nome cambia sulla lavagna, il campione di prima te lo ricorda, la Gazzetta fa due righe.
- **Regole:** ogni gioco parte con un primato **ragionevole** di un residente vero, così c'è subito qualcosa da battere (loro: `GameRecords.java:15`). Un primato per gioco e luogo; niente denaro.
- **Riusa:** nostri `usi/Classifica.java`, `phone/NewsDesk.java`, `Avvisi` (bacheca del circolo).
- **Prove:** primato pari non sostituisce; salvataggi vecchi senza il campo.
- **Sforzo:** S. **Fase:** 32, dopo il primo sport.

### D. Il mare

**[NC3-118] La pesca dal molo, dove sei e che ora è**
- **Gioco:** canna in mano sul molo, sulle Mura, su una spiaggia. Il galleggiante trema: chi tira subito la perde. Il pesce ha peso e lunghezza; quello piccolo **torna in mare**, e il gioco lo dice senza predica.
- **Regole:** la specie dipende da **luogo** (banchina, scoglio, sabbia, canale), ora, mese e mare: è ciò che manca a loro. Peso da un minimo a un massimo, con i grossi rari; lunghezza dalla radice cubica del peso (`GulfFishing.java:35`, `:52`). Misure minime UE: spigola 25 cm, orata 20, sarago maggiore 23, sarago fasciato 18, triglia 11, mormora 20, sgombro 18, acciuga 9. Al massimo cinque chili al giorno, salvo un pesce solo più grande. **Non si vende:** si cucina, si regala, si libera. Con il maestrale non si sta sulle Mura.
- **Riusa:** la canna di Minecraft (come loro, cambiando ciò che abbocca con l'evento di Fabric per le tabelle del bottino); nostri `events/pesce/AstaPesce.java:28` (specie e stagioni), `world/geo`, `CityWeather`, `Lidi`.
- **Prove:** tabella pura per luogo, ora e mese; mai sotto misura nell'inventario; limite che si azzera al giorno nuovo; canna fuori da Trapani com'era.
- **Sforzo:** M. **Fase:** 32; dà corpo a [AD-39]. Fonti: [Regolamento (UE) 2019/1241, allegato IX](https://www.legislation.gov.uk/eur/2019/1241/annex/IX/2019-06-20) (testo del 20 giugno 2019: modifiche successive **da verificare**); limite e divieto di vendita da una [guida alla pesca sportiva](https://www.naturamediterraneo.com/Public/data8/pinctada/Pesca%20sportiva%20e%20subacquea.pdf_201272410129_Pesca%20sportiva%20e%20subacquea.pdf), **da verificare** sulla norma.

**[NC3-119] Quant'era grande**
- **Gioco:** il pesce migliore si racconta: al bar si fa il gesto con le mani, e il pesce cresce a ogni racconto. Quello vero finisce in pentola: il proprio pesce nel cùscusu, o in dono a una vicina.
- **Regole:** un quaderno con il primato per specie; il racconto usa la voce di quartiere, con la credibilità che cala; il cùscusu fatto con il pesce pescato da sé nutre uguale ma chi mangia lo dice.
- **Riusa:** nostri `Gesto.QUANTO_ERA_GRANDE` (**c'è già** ed è perfetto), le voci [NC-26], `usi/Cucina.java`, `economy/Regali.java`.
- **Prove:** il racconto non cambia il primato vero; ingrediente accettato in cucina.
- **Sforzo:** S. **Fase:** 32, subito dopo la 118.

**[NC3-120] Alle Egadi si pesca con il permesso**
- **Gioco:** a Favignana il cartello del porto spiega le zone; all'ufficio si chiede l'autorizzazione. Nella zona A non si pesca, punto; altrove poco e con attrezzi semplici.
- **Regole:** dal [regolamento del 2010](https://www.mase.gov.it/sites/default/files/dm_01_06_2010_amp_egadi.pdf), art. 25 (letto nel testo originale): niente pesca sportiva in zona A; in B e C, con autorizzazione, ai residenti o proprietari di casa da almeno cinque anni, fino a tre chili a persona e cinque a barca, da terra al massimo due canne; in zona D serve l'autorizzazione. Aggiornamenti dell'ente gestore **da verificare**. I confini vanno presi da una fonte ufficiale: finché mancano, solo cartello e zona A.
- **Riusa:** 118; nostri `provincia/Isole.java`, `provincia/Municipio.java` (sportello con i giorni d'attesa), app Mappa.
- **Prove:** la canna si ferma in zona A con una spiegazione; permesso con scadenza.
- **Sforzo:** S. **Fase:** 20 (isole), dopo la 118.

**[NC3-121] Il bollettino a cinque giorni**
- **Gioco:** «Giovedì maestrale, attendibilità 60%»: si decide quando andare a Favignana, quando stendere, quando dipingere la facciata. A volte la previsione sbaglia, e la gente si lamenta.
- **Regole:** domani e dopodomani quasi certi, poi la fiducia cala (loro: circa 98, 95, 92%, poi 68, 60: `CityWeather.java:105-109`). La previsione è il tempo vero più un errore che cresce, sempre dallo stesso seme. Il giorno si divide in quattro parti con vento, pioggia e **stato del mare**. Oggi da noi ogni giorno è estratto da solo (nostro `Tempo.java:49-52`): legando la pressione a quella del giorno prima, il maltempo arriva e passa in due o tre giorni. Allerte, aliscafi, pesca, lidi e incendi leggono la stessa funzione.
- **Riusa:** nostri `core/provincia/Tempo.java`, `Allerte.java`, `events/MeteoDelGiorno.java`, `RadioFicodindia.java`.
- **Prove:** medie mensili invariate entro il 10%; la previsione per oggi coincide sempre con l'oggi; frequenza di scirocco e maestrale come adesso; nessun evento già calibrato che sparisce.
- **Sforzo:** M (la parte delicata è non spostare ciò che dipende già dal tempo). **Fase:** 32 (accanto ad [AD-1] e [AD-21]).

### E. La strada

**[NC3-122] La benzina in ogni paese**
- **Gioco:** a Salemi, a San Vito, ad Alcamo ci sono le pompe dove sono davvero. Chi resta a secco in campagna spinge il mezzo piano piano o chiama.
- **Regole:** oggi le colonnine si posano solo leggendo i dati della **città** (nostro `Distributori.java:62`), mentre il carburante si consuma ovunque: nel riquadro ci sono 223 distributori, 32 nei nostri dati della città. Stesso limite per l'officina del carro attrezzi (nostro `Danni.java:153-163`), che inoltre risponde solo ai mezzi in panne e non a quelli a secco (`Danni.java:172`). Correzione: leggere il riquadro dove sta il giocatore; soccorso anche per chi è a secco, con cinque litri. A secco il mezzo va a passo d'uomo (loro: 22% della velocità, `Fuel.java:16`), invece di fermarsi. In riserva il messaggio dice la pompa più vicina e quanti chilometri.
- **Riusa:** nostri `world/CityRepository.at/ready`, già usati da `TrafficDirector` e `ParkedCars`.
- **Prove:** una pompa in un paese scelto per ogni zona; da ogni paese si arriva a una pompa con un pieno di motorino; niente doppioni al confine tra riquadri.
- **Sforzo:** S. **Fase:** 7 o 19 ([UL-21]), **subito**: è una cosa segnata come fatta che fuori città non funziona (confermato leggendo, non provato nel gioco).

**[NC3-123] Il benzinaio, un gesto alla volta**
- **Gioco:** ci si ferma, il benzinaio viene al finestrino: «U pienu?». Si vede tutto: tappo, pistola, litri che scorrono, tubo che pende, vetro pulito, tappo richiuso. Da soli costa meno, e i gesti si fanno a mano.
- **Regole:** sei passi, ognuno possibile solo al suo turno, con la ragione quando si sbaglia («Prima togli il tappo», `FuelService.java:74-121`); servito 15 centesimi in più al litro; si sceglie un importo o il pieno; in fila si aspetta. Chi riparte con la pistola dentro paga e si scusa: niente esplosioni. Un tasto «fai tu» salta la scena. Ore 6–22, poi solo automatico. Il benzinaio è un residente, quello di sempre.
- **Riusa:** nostri `vehicles/Distributori.java`, `Carburante.java`, `Orari` (6–22), `Gesto`; prezzo della settimana già pronto.
- **Prove:** ogni ordine sbagliato rifiutato; litri e denaro sempre uguali; mezzo scaricato a metà, giocatore che si allontana.
- **Sforzo:** M. **Fase:** 32; dà corpo a [AD-17].

**[NC3-124] Una mattina alla pompa**
- **Gioco:** il titolare cerca una mano il sabato: arrivano motorini, Api, il trattore, un altro giocatore. «Mettimi venti euro»: chi si ferma giusto riceve la mancia, chi esagera ci rimette la differenza.
- **Regole:** turno di due ore; paga fissa più mancia se lo scarto è entro 35 centesimi; vetro pulito, un euro (loro: `PumpJob.java:51-59`). Clienti presi dal traffico vero quando c'è, mai creati davanti agli occhi. Paga regolare, con contratto di giornata come per i raccolti.
- **Riusa:** 123; il modello dei turni in `civic/OperatoreEcologico.java` e `events/autisti`, `vehicles/PathDriver.java`.
- **Prove:** turno interrotto; cliente che trova la strada chiusa; tetto giornaliero.
- **Sforzo:** S dopo la 123. **Fase:** 32 (Lavoro, accanto ad [AD-62]).

**[NC3-125] Prima il pannello, poi l'autovelox**
- **Gioco:** all'ingresso dei paesi un pannello dice la **tua** velocità, con una faccia contenta o triste. In pochi tratti pericolosi, dopo il cartello, c'è l'autovelox: lampo, e il verbale sul telefono.
- **Regole:** il pannello non multa mai. L'autovelox sì: limite letto dalla strada, tolleranza 5 km/h, preavviso **molto prima** della postazione (75 metri sulle strade urbane, 200 su quelle di scorrimento, secondo i resoconti del [decreto dell'11 aprile 2024](https://certifico.com/trasporto/news-trasporto/decreto-11-aprile-2024): **da verificare** sul testo), mai nascosto. Al massimo una multa ogni venti secondi. Postazioni di fantasia, dichiarate. Vale per chi guida, anche in turno. Il Comune mostra nell'app quanto incassa e in che cosa lo spende, e chi è contrario può firmare la petizione: satira per tutti.
- **Riusa:** nostri `VehicleEntity.passo()` [NC2-1], `civic/Verbali.java` (un tipo nuovo; sconto del 30% già lì), `world/signals/StreetThings.java:238` (limiti veri), `civic/Bilancio.java`, `provincia/politica/Petizione.java`.
- **Prove:** velocità al limite, dentro e oltre la tolleranza; contromano; passeggero mai multato; un cartello per ogni senso prima di ogni postazione.
- **Sforzo:** M. **Fase:** 19 (accanto ai verbali, [UL-17] e [UL-26]) con la parte politica in 24.

**[NC3-126] Dove l'ho lasciata?**
- **Gioco:** sul telefono «I miei mezzi»: via, distanza, benzina, «portami lì». Vicino, la chiave fa un bip e accende le frecce.
- **Regole:** posizione salvata quando ci si ferma e quando il mezzo si scarica dalla memoria, non a ogni istante; resta leggibile anche a chunk spento. Bip entro 48 blocchi. Se il mezzo è in **depositeria** o in officina, lo dice, con la tariffa. In una provincia a scala 1:1 un'auto dimenticata oggi è persa: nel nostro codice non ho trovato nessun elenco.
- **Riusa:** nostri `vehicles/VehicleKeyItem.java`, `Rimozione.java`, `vehicles/client/FrecceLayer.java`, `world/client/Navigator`. Attenzione ai tasti: **H è già usato due volte** (`VehiclesClient.java:17`, `LocationHud.java:30`); meglio l'uso della chiave in mano che un tasto nuovo.
- **Prove:** mezzo in chunk scaricato, venduto, rimosso, distrutto, prestato per un turno; due giocatori.
- **Sforzo:** S. **Fase:** 32 (Mobilità). Poco lavoro, si sente ogni giorno.

**[NC3-127] L'autoradio che esce dal finestrino**
- **Gioco:** passa l'Ape con la tarantella a tutto volume; i passeggeri sentono la stessa canzone; la stazione resta quella quando si risale.
- **Regole:** la stazione sta sul **mezzo**, non nel client di chi guida, com'è oggi (nostro `Autoradio.java`). Chiuso l'abitacolo, fuori arriva attenuata. Tre stazioni: Radio Tramontana, Radio Ficodindia (bollettino solo a chi l'ascolta, non a tutti alle ore fisse) e i propri dischi; in taxi sceglie anche il passeggero. Volume dei mezzi degli altri regolabile, silenzio il 21 marzo e al passaggio di processioni e funerali.
- **Riusa:** nostri `vehicles/client/Autoradio.java`, `provincia/RadioFicodindia.java`, `civic/Radio.java`, i brani di `gen_musica.py`.
- **Prove:** due client con lo stesso brano allo stesso punto; mezzo che si allontana; opzione a zero.
- **Sforzo:** S-M. **Fase:** 16 ([NC-83], [NC-85]).

### F. La città

**[NC3-128] I pensionati al cantiere**
- **Gioco:** mani dietro la schiena, due o tre vecchi guardano la ruspa: «Ci voli chiossà cimentu». Chi si ferma con loro può dire la sua; il capocantiere sospira.
- **Regole:** due o tre residenti sopra i 65 anni che abitano entro 300 blocchi, dalle 9 alle 12, dietro la transenna, mai in strada. Battute legate a **ciò che succede** (scavo, rullo, ponteggio, pioggia), non un elenco fisso come da loro (`RoadWorks.java:30-35`). Se un giocatore fa il moviere, commentano lui.
- **Riusa:** nostri `civic/lavori/CantieriAperti.java`, `civic/edilizia/Ponteggi.java`, `Gesto.MANI_DIETRO`, `Gesto.INDICA`, `Programme`.
- **Prove:** posti fuori dalla carreggiata; se ne vanno alla controra; mai con l'allerta caldo o pioggia.
- **Sforzo:** S. **Fase:** 32 (accanto ad [AD-71]). Piccola, riconoscibile, fa ridere senza offendere.

**[NC3-129] Il giornale scritto dalla città, e la copia che invecchia**
- **Gioco:** la Gazzetta racconta ciò che è successo davvero, con la via e l'ora: la buca chiusa, il primato di pesca, la regata vinta dal quartiere. Il giornale comprato martedì resta quello di martedì: si conserva la pagina che parla di te.
- **Regole:** (a) **piccola e subito:** oggi chi rilegge una copia vecchia vede le notizie di oggi (nostro `Gazzetta.java:75-85`); la copia deve tenere il suo giorno e i suoi titoli. (b) Un registro dei fatti, al massimo 24, con argomento, luogo e ora; lo stesso argomento si **aggiorna** invece di ripetersi (loro: `CityPress.java:84-94`). (c) Quattro pagine: prima, paesi, sport, meteo e agenda. I fatti gravi e i lutti solo con i testi già approvati; mai il nome di un giocatore senza il suo consenso.
- **Riusa:** nostri `personaggi/giornale/{Gazzetta,Foto}.java`, `phone/NewsDesk.java`, `provincia/Testate.java`, i risultati di 108, 111, 117.
- **Prove:** copia riletta dopo una settimana uguale; tetto rispettato; ogni articolo con luogo vero; `ContenutiTest`.
- **Sforzo:** S per (a), M per il resto. **Fase:** 15 per (a), 32 per il resto (con [AD-66]).

**[NC3-130] La televisione accesa**
- **Gioco:** al bar e in casa lo schermo ha un'immagine: il meteo, la partita con il punteggio giusto, il telegiornale; la domenica al circolo si guarda insieme e si esulta allo stesso gol.
- **Regole:** tre immagini ferme che cambiano (meteo, notizie, sport), prese da ciò che l'app «Tele Drepano» sa già; un clic apre l'app. Niente video, niente loghi veri. Accesa solo se in casa c'è qualcuno.
- **Riusa:** nostri `events/client/TeleDrepanoApp.java`, `provincia/Torneo.java` (minuti dei gol già pronti), il televisore posato da `world/gen/interior/Homes.java:135`, le luci di `LotLife`.
- **Prove:** stesso punteggio su TV, app e giornale; schermo nero senza corrente nel blackout.
- **Sforzo:** S. **Fase:** 16 ([NC-86]).

**[NC3-131] Al banco o al tavolo**
- **Gioco:** «Al banco o s'assittassi?». Al tavolo il caffè costa di più, arriva sul vassoio, e la tazzina resta lì finché il barista non passa a ritirarla. In un bar pieno si aspetta il proprio turno.
- **Regole:** prezzo del tavolo dichiarato prima; una coda sola per giocatori e residenti; si paga **alla consegna** (se il locale chiude, nessun addebito, come in `CafeService.java:276-281`); la tazzina vuota sparisce dopo due minuti o alla chiusura. I residenti seduti hanno anche loro qualcosa davanti.
- **Riusa:** nostri `usi/Banconi.java` (la scena del caffè), `usi/Cucina.java` (il cameriere), `Premises` (posti e sedie), `SetUps` per ciò che si posa e si toglie.
- **Prove:** due ordini insieme; sedia occupata nel frattempo; chiusura con l'ordine in corso; nessuna tazzina orfana dopo un riavvio.
- **Sforzo:** S-M. **Fase:** 22.

---

## 4. Le dieci che valgono di più

1. **[NC3-122] La benzina in ogni paese.** Poche righe, e aggiusta una cosa già dichiarata fatta che rovina i viaggi in provincia.
2. **[NC3-102] La palla che dà appuntamento.** È il motore: fatto una volta, dà quattro sport.
3. **[NC3-106] Uno contro uno a basket.** Il primo sport **giocato** della mod, in una città che il basket lo sente suo.
4. **[NC3-103] Il posto di chi gioca.** Campi vivi con gente vera del censimento, senza menu né teletrasporti.
5. **[NC3-111] Un remo nella regata.** Barche, equipaggi e percorso ci sono: manca solo il giocatore.
6. **[NC3-118] La pesca dal molo.** Una città di mare dove oggi non si può pescare; con regole vere che insegnano.
7. **[NC3-126] Dove l'ho lasciata?** Piccola, serve tutti i giorni, e nella provincia 1:1 è necessaria.
8. **[NC3-112] La cialoma.** La cosa che nessun'altra mod può avere: memoria del lavoro, senza sangue.
9. **[NC3-113] Il tavolo che vedono tutti.** Il codice più difficile esiste già; lo si apre agli amici e a chi guarda.
10. **[NC3-129] Il giornale scritto dalla città.** Fa contare tutto il resto: ciò che si fa finisce in pagina e resta.

**Ordine consigliato.** Subito 122, 126 e 129 (a). Poi il blocco dei giochi: 101, 102, 103, 104 e 105 insieme, collaudati con 106 e 111; il calcetto (108) e il judo (110) solo dopo aver visto nel gioco che il motore piace. Se si vuole tenerli insieme, si può **aggiungere** dopo la 32 una fase «Si gioca davvero» con le voci 101–117, senza spostare nulla.

---

## 5. Che cosa non è stato verificato

- **Niente è stato visto nel gioco**, né loro né nostro. Che i loro sport siano divertenti lo **deduco** da regole, tempi e prove; le loro prove automatiche le ho lette, non eseguite.
- **[NC3-122]** è seguita nel codice fino alla lettura dei dati; non ho provato a fare benzina in un paese. Se una parte della provincia vicina alla città rientra nei dati della città, lì le pompe ci sono.
- La conta OSM usa un riquadro, non i confini della provincia, guarda punti e linee ma non le relazioni, e il nostro file del 13 dicembre 2026; i 32 distributori della città vengono dal nostro `reports/city-coverage-report.md`, i 40 «intorno a Trapani» da un riquadro diverso: i due numeri non si confrontano alla lettera.
- Pesca: misure minime lette su una copia del regolamento del 2019; limite di cinque chili e divieto di vendita da una guida e da un resoconto di cronaca, non dalla norma. Zone e regole di oggi alle Egadi da chiedere all'ente gestore. Polpo e seppia: nessuna misura verificata.
- Autovelox: distanze da resoconti del decreto, non dal testo; tolleranza e fasce delle sanzioni non controllate.
- Cialoma: origine del nome, testi e musica tradizionali non verificati.
- Cercato e **non trovato** in fonti affidabili: regole trapanesi di un gioco con pietre piatte simile alle bocce. Non è diventato una voce.
- Tennis, padel, pallavolo: quanti dei campi segnati siano davvero praticabili (recinti, dislivelli, edifici sopra) si saprà solo con la 101.
- Le frasi in siciliano sono esempi: vanno riviste con un parlante trapanese.

## Fonti

1. Napulicraft, commit `9a51d41`: `docs/CHANGELOG-1.2.0.md`, `docs/MAPPA_REALE.md`, `README.md`, `src/features/{world,sport,daily-life,leisure,football,media,phone,residents}`.
2. OpenStreetMap, © OpenStreetMap contributors, ODbL: estratto «isole» del 13 dicembre 2026 già in `city-data/osm`.
3. [Regolamento (UE) 2019/1241, allegato IX](https://www.legislation.gov.uk/eur/2019/1241/annex/IX/2019-06-20).
4. [Regolamento dell'area marina protetta Isole Egadi, D.M. 1° giugno 2010, art. 25](https://www.mase.gov.it/sites/default/files/dm_01_06_2010_amp_egadi.pdf).
5. [Guida alla pesca sportiva e subacquea](https://www.naturamediterraneo.com/Public/data8/pinctada/Pesca%20sportiva%20e%20subacquea.pdf_201272410129_Pesca%20sportiva%20e%20subacquea.pdf); [sequestro di orate a Livorno](https://www.lanazione.it/cronaca/livorno-due-pescatori-sportivi-nei-guai-maxi-sequestro-di-orate-v8i2m47u) (cronaca).
6. [Decreto 11 aprile 2024 sugli autovelox](https://certifico.com/trasporto/news-trasporto/decreto-11-aprile-2024), [riassunto](https://www.motorbox.com/auto/magazine/vivere-auto/decreto-autovelox-2024-novita-limiti-regole-citta-e-fuori).
7. [Tonnara di Favignana](https://en.wikipedia.org/wiki/Tonnara_di_Favignana), [The Mattanza, Favignana](https://trapaniwelcome.it/localita-Favignana-en.html).
