# Provincia di Trapani (1): l'agro ericino e le isole Egadi

> Documento di studio interno, non contenuto di gioco (14 dicembre 2026). È la prima parte dello studio sulla provincia: i comuni attorno a Trapani (l'agro ericino, Paceco, Misiliscemi, le frazioni esterne rimaste a Trapani) e le Egadi. La città di Trapani è in [TRAPANI.md](TRAPANI.md) e qui non viene ripetuta. **Regole.** Ogni fatto viene da una fonte letta il 14 dicembre 2026 ed è riscritto con parole nostre; ciò che non si è potuto confermare è segnato **(da verificare)**; quando le fonti non concordano lo diciamo. Le organizzazioni del mod restano **immaginarie e satiriche** ([FACTIONS.md](../FACTIONS.md)). La parte su mafia e antimafia è documentaria e mai celebrativa: si nominano vittime, magistrati, investigatori, giornalisti, testimoni e attivisti; **autori, capi, affiliati, mandanti e loro parenti non vengono nominati**; famiglie e mandamenti compaiono solo come etichette geografiche delle relazioni DIA; nessun paese è presentato come «paese di mafia» e la sezione sulla mafia sta sempre accanto alla risposta civile. Niente indicazioni operative su reati, nessuna impresa reale associata a reati, nessun privato cittadino vivente (solo figure pubbliche nel loro ruolo). Alcuni indirizzi web delle fonti contengono nomi propri: restano solo per tracciabilità e non vanno riportati nel gioco.

## Sintesi

- L'agro ericino era un solo territorio, Monte San Giuliano: tra il 1948 e il 1955 se ne staccarono Custonaci, Buseto Palizzolo, San Vito Lo Capo e Valderice. Misiliscemi è nato nel 2021 dalle borgate meridionali di Trapani.
- Gli otto comuni studiati contano circa 73.100 abitanti (31 agosto 2026, somma nostra dei dati ISTAT), più del capoluogo; quasi il 90% degli ericini vive a Casa Santa, attaccata a Trapani.
- Il rilievo sale da 0 a 751 m in pochi chilometri (Erice), con Monte Cofano a 659 m e Marettimo a 686 m; il mondo di gioco è piatto e la vetta di Erice è già generata, ma a livello della strada.
- Lavoro: sale e aglio rosso a Nubia, melone d'inverno a Paceco, marmo Perlato a Custonaci (export del lavorato al minimo da 25 anni nel 2024), turismo a San Vito (primo comune della provincia per presenze) e alle Egadi, vino DOC Erice, pendolari verso Trapani.
- Feste chiave: Misteri di Erice, Madonna di Custonaci (patrona di tutto l'agro, ultimo mercoledì di agosto), San Vito (15 giugno), Cous Cous Fest (settembre), Santissimo Crocifisso a Favignana (14 settembre), San Giuseppe con i falò a Marettimo, presepe vivente nella Grotta Mangiapane.
- Memoria: Antonino Scuderi e Sebastiano Bonfiglio (1922), Ciaccio Montalto (Valderice, 1983), Pietro Morici (di Valderice, ucciso a Palermo nel 1983), la strage di Pizzolungo (1985), Alberto Giacomelli (Locogrande) e Mauro Rostagno (Lenzi) nel 1988, Giuseppe Montalto (Palma, 1995); il piccolo Giuseppe Di Matteo fu tenuto prigioniero circa due mesi a Purgatorio.
- Risposta civile: la Settimana della Memoria di Erice con Libera e un concorso giornalistico per le scuole, ricorrenze a Valderice, Custonaci e San Vito, un bene confiscato riusato a Ballata, un ex albergo confiscato conteso a Lido Valderice, terreni di Paceco affidati a una cooperativa di Libera Terra.
- La DIA usa i nomi di Trapani, Valderice, Custonaci e Paceco come etichette delle quattro «famiglie» del mandamento di Trapani: le organizzazioni immaginarie del mod non vanno mai collocate in quei paesi.
- Le Egadi sono tre giochi diversi: Favignana (tonnara Florio, cave di tufo, bici), Levanzo (grotta preistorica su prenotazione, solo a piedi), Marettimo (niente auto, sentieri, emigrazione verso l'America).
- Le 36 idee della sezione 12 riusano i sistemi esistenti: calendario di 28 giorni, Memoria, beni confiscati, comitato, lenzuola, indagini, autobus, taxi.

## Come leggere le etichette di gioco

Dal report di copertura: la regione generata è il comune di Trapani più 800 m di margine, x da −7.279 a 11.679 e z da −3.837 a 6.986 (19,0 × 10,8 km). Gli elementi di altri comuni che vi cadono sono generati come contesto «fuori comune»; 9.360 edifici del riquadro OSM sono scartati perché fuori regione; il terreno è piatto (strade a Y = 64, mare a Y = 62). In gradi la regione va circa da 37,955 a 38,053 N e da 12,430 a 12,646 E (calcolo nostro).

- **[generato]**: già nel mondo, a quota 64.
- **[riquadro]**: nel riquadro OSM (37,78–38,12 N; 12,36–13,02 E) ma fuori dalla regione generata: servono una regione più grande e una nuova importazione.
- **[fuori riquadro]**: area separata o viaggio simulato.
- **[DEM]**: serve l'altimetria.

**Quota.** Secondo la Minecraft Wiki una dimensione può avere `height` fino a 4.064 (multiplo di 16) e Y massimo 2.031; l'Overworld usa `min_y` −64 e `height` 384, cioè Y massimo 319 (limiti da verificare sulla 26.4). Con il mare a Y = 62 e scala 1:1 la vetta di Erice andrebbe a Y ≈ 813, Monte Cofano a Y ≈ 721, Monte Falcone a Y ≈ 748: la dimensione `trapani_mafia:trapani` dovrebbe superare i 900 blocchi di altezza (calcolo nostro). L'«altopiano a 703 m» di TRAPANI.md non entra nei limiti dell'Overworld.

**Posizioni in blocchi (calcolo nostro).** Coordinate delle fonti proiettate in UTM 33N con l'origine del mod ([CITY_GENERATION.md](../CITY_GENERATION.md)); i centri dei paesi sono quelli delle infobox, quindi indicativi.

| Luogo | X (est) | Z (sud) | Stato |
|---|---:|---:|---|
| Castello di Venere, Erice vetta | 6.990 | −1.778 | generato, serve DEM |
| Casa Santa (Erice) | 3.254 | −722 | generato |
| Valderice, centro | 9.206 | −3.344 | generato, vicino al bordo nord-est |
| Napola (Erice) | 10.343 | 3.292 | generato, vicino al bordo est |
| Paceco, Chiesa Madre | 3.770 | 4.180 | generato |
| Marausa (Misiliscemi) | −539 | 8.662 | riquadro |
| Misiliscemi, coordinate del capoluogo su Wikipedia | 10.348 | 14.992 | riquadro |
| Custonaci | 14.387 | −6.414 | riquadro |
| Buseto Palizzolo | 19.325 | 611 | riquadro |
| San Vito Lo Capo | 21.192 | −16.000 | fuori riquadro |
| Cave di tufo di Favignana (nord-est, coordinate di enjoysicilia) | −13.046 | 10.163 | riquadro, per meno di un chilometro |
| Palazzo Florio, Favignana | −16.632 | 9.036 | fuori riquadro |
| Grotta del Genovese, Levanzo | −16.870 | 1.312 | fuori riquadro |
| Marettimo, museo del mare | −38.869 | 4.254 | fuori riquadro |

**Fonti:** reports/city-coverage-report.md · docs/CITY_GENERATION.md · docs/CITY_DATA_SOURCES.md · https://minecraft.wiki/w/Dimension_type · le coordinate vengono dalle pagine elencate nelle sezioni 2–10.

---

## 1. Il quadro comune

### 1.1 Un territorio diviso dopo la guerra
- Per Wikipedia l'agro ericino comprende per intero Erice, Valderice, Custonaci, Buseto Palizzolo e San Vito Lo Capo e in parte Castellammare del Golfo e Paceco, circa 400 km². Dal Duecento era il contado dell'*universitas* di Monte San Giuliano; nel 1241 Federico II concesse agli ericini circa 40.000 ettari.
- Nel 1846 Inici, Balata di Baida e Scopello passarono a Castellammare; nel 1934 Monte San Giuliano tornò a chiamarsi Erice.
- Le separazioni: Custonaci il 3 dicembre 1948 (la prima), Buseto Palizzolo il 1° agosto 1950, San Vito Lo Capo il 17 agosto 1952 (enclave amministrativa dal 1948), Paparella San Marco nel 1955, chiamata Valderice dal 1958 (l'ultima).
- Il territorio va dalla spiaggia di San Giuliano a Guidaloca; i torrenti Forgia e Lenzi sono stagionali; pinete e due riserve, Zingaro e Monte Cofano.
- La DOC Erice (decreto del 2004, modificato nel 2011) copre vini di collina da vigne tra 200 e 650 m.

### 1.2 Lingua
Wikipedia mette nel dialetto trapanese, varietà occidentale vicina al palermitano soprattutto per la fonetica, anche Paceco, Misiliscemi, Favignana, Erice, Valderice, Buseto Palizzolo, Custonaci e San Vito Lo Capo. Non abbiamo trovato descrizioni affidabili delle varianti dei singoli paesi né di Marettimo: **(da verificare)** con parlanti locali. Le fonti documentano invece molti **lessici di mestiere e di festa**, usati sotto: tonnara (*rais*, *camparia*, *trizzana*, *malfaraggio*, *camera della morte*), cava di tufo (*cappellaccio*, *cantuna*, *mannara*, *zappune*, *piccune*), aglio (*trizze*, *cucchia rossa*, *corrente*, *cucchiscedda*, *mazzunedda*), feste (*Mmitu*, *Duminiara*, *Alloggiate*, *Ammitata dei Santi*, *Tuppuliata*).

### 1.3 Numeri che servono al gioco
- **Turismo** (Camera di Commercio): la provincia ha superato per la prima volta i 3 milioni di presenze (3.245.000 nel 2024). Nel 2023 San Vito Lo Capo restava il primo comune per notti (478.000, ma −11% sul 2019), le Egadi sfioravano le 220.000 (+5% sul 2019); luglio e agosto pesano ormai il 38% dell'anno, contro il 45% del 2019.
- **Marmo**: nel 2024 l'export provinciale di marmo lavorato è sceso a 18,3 milioni di euro (−12%), il dato peggiore da 25 anni, probabilmente per la concorrenza di Turchia, Egitto e Oman; primo cliente il Marocco (7,7 milioni), in calo Arabia Saudita e Kuwait. Il grezzo è sceso a poco più di 2,5 milioni (−31%), per il calo dell'India e la scomparsa del mercato egiziano.

### 1.4 Mafia e antimafia: come leggere le sezioni sui comuni
- Una relazione semestrale della DIA al Parlamento (XVII legislatura, Doc. LXXIV n. 1) descrive la Cosa nostra trapanese in 4 mandamenti e 17 famiglie; il **mandamento di Trapani** comprende le famiglie con le etichette **Trapani, Valderice, Custonaci e Paceco**. Sono etichette investigative con il nome di un paese, non giudizi sulle persone che ci vivono.
- La stessa relazione indica come metodi principali l'estorsione agli imprenditori e l'infiltrazione negli appalti, e interessi in grande distribuzione, alberghi, trasporto merci ed energie rinnovabili.
- Nel 1922 la violenza colpì chi organizzava i contadini (Scuderi, Bonfiglio); negli anni Ottanta magistrati, carabinieri, un giornalista, una madre con due bambini. La risposta civile è fatta di memoria pubblica, scuole, associazioni e riuso dei beni.
- **Regola di design.** Le quattro organizzazioni immaginarie restano nei quartieri di Trapani indicati in FACTIONS.md: non vanno estese ai comuni nominati dalla DIA, per non sovrapporle a gruppi reali.

**Fonti:** https://it.wikipedia.org/wiki/Agro_ericino · https://it.wikipedia.org/wiki/Dialetto_trapanese · https://www.tp.camcom.it/sites/default/files/contenuto_redazione/pagina_base/allegati/ANALISI%20ANDAMENTO%20ECONOMICO%20PROVINCIA%20DI%20TRAPANI%20ANNO%202024.pdf · https://documenti.camera.it/_dati/leg17/lavori/documentiparlamentari/indiceetesti/074/001_RS/00000003.pdf (DIA, Doc. LXXIV n. 1) · https://binaries.cgil.it/pdf/2023/07/21/1689967097674_Elenco_sindacalisti_uccisi_dalle_mafie_1689967097679.pdf · https://www.tuttitalia.it/sicilia/provincia-di-trapani/

---

## 2. Erice: la vetta, Casa Santa e le frazioni

### 2.1 Scheda
- **Abitanti:** 25.585 (31 agosto 2026, ISTAT provvisorio); 25.573 al 1° gennaio 2026 (stima ISTAT). Circa 24.000 vivono a Casa Santa.
- **Superficie** 47,34 km². **Altitudine** 751 m (Wikipedia); casa comunale a 750 m, territorio da 0 a 761 m (Tuttitalia); Casa Santa a 3 m.
- **Da Trapani:** 4,4 km in linea d'aria secondo Tuttitalia, misurati dal suo centro di riferimento; la vetta è a circa 7,2 km dall'origine del mod (calcolo nostro). Casa Santa è attaccata a Trapani e dista 13,1 km dal paese in vetta. Funivia: circa 10 minuti.
- **Frazioni e località:** Ballata, Casa Santa, Crocefissello, Napola, Pizzolungo, Rigaletta, San Cusumano, Torretta (Wikipedia); Tuttitalia aggiunge Adragna, Baglio Rizzo, Lenzi, Quartana, Specchia, San Giuliano-Trentapiedi. A Casa Santa appartengono Villa Mokarta, Argenteria, Raganzìli, Trentapiedi, San Giuliano e San Cusumano. Lenzi è indicata anche tra le frazioni di Valderice **(confine da verificare)**.
- **Abitanti:** ericini. **Patrona:** Maria Santissima di Custonaci, ultimo mercoledì di agosto (Wikipedia aggiunge san Giuliano). Il Comune si definisce «Città di Pace e per la Scienza»; sede in piazza della Loggia 3.

### 2.2 Storia
- **Elimi.** Con Segesta, Erice era una delle città principali degli Elimi; le fonti antiche la dicono fondata da esuli troiani. *Oggi:* la base megalitica delle mura (VIII-VII secolo a.C.).
- **Punici e Romani.** Amilcare Barca fortificò la città nella prima guerra punica; Roma la prese nel 241 a.C. Erice fu un grande centro del culto di Venere Ericina. *Oggi:* i corsi punici delle mura con lettere fenicie (*ain*, *beth*, *phe*) trovate nel 1882; frammenti del tempio reimpiegati nel castello.
- **Arabi e Normanni.** Gli arabi chiamavano il monte *Gebel-Hamed*; i Normanni lo chiamarono Monte San Giuliano (XII secolo). *Oggi:* il Castello di Venere.
- **Vespro.** La città fu base di Federico III d'Aragona, che volle la Chiesa Madre (dal 1314). *Oggi:* il Real Duomo e il campanile nato come torre di vedetta.
- **Spagnoli.** Rivolte nel 1516, 1544 e 1624; la Corona tentò di vendere la città nel 1555 e nel 1645 e due volte gli abitanti ricomprarono la libertà. *Oggi:* il Quartiere Spagnolo.
- **Ottocento e Novecento.** Nel 1872 il conte Agostino Pepoli ottenne il castello e restaurò le torri del Balio; nel 1934 il nome tornò Erice; nel 1963 nacque il Centro Ettore Majorana; tra il 1948 e il 1955 si staccarono i comuni dell'agro.
- **Casa Santa.** Il nome viene da un luogo di preghiera quaresimale costruito nel 1730 dai Gesuiti di Trapani fuori le mura; il borgo è poi cresciuto come espansione di Trapani.

### 2.3 Luoghi da modellare
- **Impianto della vetta.** Triangolo di ripide strade acciottolate, vicoli tortuosi, piazzette, case di pietra, saliscendi continui.
- **Mura elimo-puniche.** Chiudevano il lato nord-ovest (gli altri lati sono strapiombi) e salgono da 682 m a Porta Spada a 727 m a Porta Trapani. Restano 16 delle 25 torri; cortine lunghe in media 45 m e spesse circa 2,30 m; sei postierle. In basso massi enormi senza malta, in alto conci squadrati punici. Dietro corre per circa 700 m un camminamento medievale con feritoie.
- **Porte.** Porta Trapani: arco ogivale tra due bastioni, ingresso a tenaglia. Porta del Carmine: nicchia con una statua acefala di Sant'Alberto. Porta Spada, a nord: il nome ricorderebbe il massacro degli Angioini nel Vespro.
- **Real Duomo** (Chiesa Madre dell'Assunta, vicino a Porta Trapani): gotico, iniziato nel 1314; portico a sesto acuto del 1426 detto *Gibbena*; portale a punta di diamante; tre navate su pilastri di tufo; rosone rifatto nel 1954; interno neogotico (1859-1865). Il **campanile** è alto circa 28 m su una base di 8 × 8 m, ha tre livelli e 110 gradini fino a una terrazza con merli ghibellini e vista a 270° su Trapani e le Egadi.
- **Castello di Venere.** Su una rupe isolata nell'angolo sud-est della vetta; facciata ovest con merli guelfi; la cinta segue la roccia; due torri un tempo collegate da un ponte levatoio, oggi da una scala; sul lato nord un muro di dodici corsi di blocchi squadrati, attribuito dalla leggenda a Dedalo.
- **Torri del Balio, giardino, Torretta Pepoli.** Le torri erano la sede del *baiulo*, che amministrava la giustizia e riscuoteva le tasse. Pepoli ne restaurò due semidiroccate e ne ricostruì una terza; il giardino all'inglese è del 1872 (restauro PNRR da 1.663.470 euro avviato nel 2023). La Torretta, su una punta di roccia sotto il castello tra i pini, sembra un castello in miniatura: 4 livelli, stile liberty, oggi museo.
- **Quartiere Spagnolo.** Caserma secentesca mai finita, su un pianoro roccioso di fronte alla rupe del castello, affacciata sul golfo di Bonagia; ospita tre mostre etnoantropologiche del polo museale «Antonio Cordici» (lavori di campagna, tonnara, tappeti e ceramiche).
- **Chiese e palazzi.** San Giuliano (fondazione normanna, rifatta nel Settecento), San Martino, San Cataldo, San Giovanni Battista con un portale del Duecento, San Pietro; palazzo municipale (ex Palazzo Giuratorio) in piazza Umberto I con il museo Cordici.
- **Centro Ettore Majorana.** Fondato nel 1963 da Antonino Zichichi negli ex conventi, tra cui San Rocco; oltre cento scuole post-laurea; premio «Scienza per la Pace» dal 1988.
- **Casa Santa.** Stazione a valle della funivia (SP 31 angolo via Capua, circa 40 m); ospedale Sant'Antonio Abate e Cittadella della salute; carcere; polo universitario; stadio Polisportivo provinciale; collezione diocesana DiArt nel seminario di Raganzìli.
- **Pizzolungo («Piana d'Anchise»).** Frazione costiera a 31 m sull'estremità occidentale del golfo di Bonagia, 1,89 km², 895 residenti nel 2021, molti di più d'estate. Stele di Anchise (ottobre 1930) al margine del paese; la stele della strage e il Parco della Memoria (sezione 2.7).
- **San Cusumano.** Complesso industriale sul mare: le ex tonnare unite di San Giuliano e San Cusumano e uno stabilimento conserviero, dove dal 1975 si trasferì la lavorazione del tonno (anni della fine della pesca illeggibili nella fonte: **da verificare**).
- **Napola.** Borgo nato agli inizi dell'Ottocento lungo la SS 113 (in paese via Milano), 90 m, 990 abitanti (2001); parrocchia del Sacro Cuore; murales della vendemmia.

### 2.4 Economia e lavoro
- Turismo in vetta (chiese, musei, pasticcerie, scuole del Majorana), stagionale e legato al vento che ferma la funivia.
- Servizi a Casa Santa: ospedale e Cittadella della salute, università, carcere, stadio; vi vive e vi lavora la gran parte degli ericini, in un'unica area urbana con Trapani.
- Artigianato: ceramica, tessitura di tappeti e borse, ferro e legno.
- Pasticceria di mandorla: la pasticceria di Maria Grammatico, celebre per la genovese, aprì il 1° giugno 1964 con tre chili di mandorle; la fondatrice, entrata a 11 anni nell'istituto San Carlo dove imparò le ricette delle suore di clausura, è morta nel novembre 2026 a 85 anni.
- Vigne nella piana di Napola (DOC Erice); lavorazione del tonno a San Cusumano, unita a Bonagia.

### 2.5 Cultura
- **Misteri di Erice (Venerdì Santo).** Sei vare con gruppi della Via Crucis, ottocentesche secondo Wikipedia, portate a spalla. Nel 2018 uscivano alle 14 dalla chiesa di San Giuliano (via Roma) e percorrevano via San Francesco, via Vittorio Emanuele, la Chiesa Madre, via Carvini, via Guarrasi, piazza Umberto I, via Generale Salerno, San Martino, via Fontana, via Guarnotti, per tornare a San Giuliano. Stesso giorno e stessa ora dei Misteri di Trapani.
- **Madonna di Custonaci.** Patrona di Monte San Giuliano dal 1630. Per secoli il quadro saliva a spalla da Custonaci fino alla vetta, in una cassa; dopo danni e liti tra le due comunità sulle lunghe soste in montagna fu dichiarato inamovibile nel 1936 e non salì più. Programma attuale della festa in vetta **(da verificare)**.
- **Pizzolungo:** Sant'Anna il 26 luglio, con processione e fuochi. **Napola:** «Volata Napola-Mokarta», corsa podistica dell'ultima domenica d'agosto (vi corse anche Pietro Mennea); Sagra dell'Uva nata il 15 settembre 1973 e ripetuta ogni cinque anni dal 1995.
- **Estate:** Settimana internazionale di musica medievale e rinascimentale. **Natale:** i presepi del borgo sono già in [CULTURA_SICILIANA.md](CULTURA_SICILIANA.md).
- **Dolci:** genovese ericina, mustazzoli, bocconcini di Erice, sospiri, dolci con conserva di cedro, pasta reale.
- **Clima:** a 750 m la neve è rara ma possibile: nella notte del 17-18 gennaio 2017 ne caddero quasi dieci centimetri e il centro storico fu chiuso.
- **Persone:** Agostino Pepoli; gli storici Antonio Cordici e Vito Carvini, che danno il nome a museo e biblioteca; Antonino Zichichi, fondatore del Majorana; il sindaco Sebastiano Bonfiglio (2.7).
- **Schermo:** *In guerra per amore* (Pif, 2016), *La baronessa di Carini* (2007), scene di *Màkari*; *Aquaman* ambienta qui una parte, ricostruita in Australia. Il film tv *Un futuro aprile* (2026) è liberamente tratto dal libro di Margherita Asta sulla strage di Pizzolungo.

### 2.6 Trasporti
- **Funivia.** Dal luglio 2005; cabine da 8 posti su una fune unica in movimento continuo (47 cabine), circa 10 minuti; stazione a valle a circa 40 m, a monte in via delle Pinete a 703 m. Oggi è chiusa per manutenzione straordinaria: il sito annuncia la riapertura il 17 dicembre 2026 e il 3 dicembre segnalava la sostituzione della fune traente.
- **Strade.** SP 31 Trapani-Martogna-Erice, Strada regionale 1 Immacolatella-Erice, SP 3 Ericina, provinciale Valderice-Erice; a Napola la SS 113. Si sale tra curve e tornanti.
- **ATM** (orario invernale dal 19 ottobre 2026 al 15 giugno 2027): 21 e 23 Cappuccinelli-San Giuliano-Ospedale-Funivia; 22 Cimitero-Casa circondariale-San Cusumano-Cittadella; 24 Argenteria-Torrebianca-Funivia-Ospedale; 25 Museo-Annunziata-Uffici comunali di Erice-Pegno; 30 Napola-Fulgatore-Ummari; 200 e 202 nei festivi.
- **Vetta in autobus:** linea extraurbana **(da verificare)**.

### 2.7 Mafia e antimafia (documentario)
- **Sebastiano Bonfiglio.** Nato il 23 settembre 1879 a San Marco (oggi Valderice) in una famiglia di contadini, autodidatta, sindacalista socialista, sindaco di Monte San Giuliano dal 3 ottobre 1920. Voleva portare gli uffici comunali dalla vetta alla pianura di San Marco. Il 10 giugno 1922, di ritorno da una seduta del consiglio, fu ucciso in un agguato sulla strada tra Erice e Valderice; Wikipedia attribuisce il delitto alla mafia agraria e la CGIL lo include tra i sindacalisti uccisi dalle mafie. È sepolto a Trapani; il suo busto è a San Marco (3.7).
- **Strage di Pizzolungo, 2 aprile 1985.** Poco dopo le 8:30, sulla strada che attraversa Pizzolungo, un'autobomba doveva colpire il sostituto procuratore **Carlo Palermo**, diretto da Bonagia al tribunale su una Fiat 132 blindata seguita dalla scorta. Tra la bomba e la sua auto si trovò quella di **Barbara Rizzo Asta**, 30 anni, che portava a scuola i gemelli **Giuseppe e Salvatore Asta**, 6 anni: morirono tutti e tre. Palermo fu ferito, come gli agenti **Rosario Maggio**, **Raffaele Di Mercurio**, **Antonio Ruggirello** e **Salvatore La Porta** (gli ultimi due gravemente). **Margherita Asta**, che aveva 11 anni, ha poi lavorato con Libera. Dopo assoluzioni e processi riaperti, l'ultima condanna è definitiva dal 2023.
- **Luoghi.** Sul posto, vicino alla spiaggia, una stele con un gruppo bronzeo di Domenico Li Muli e un'iscrizione che comincia con «Rassegnati alla morte non all'ingiustizia»; il **Parco della Memoria «Non ti scordar di me»** (lavori avviati il 21 aprile 2011); una scuola di via Salvatore Caruso intitolata ai gemelli nel 2008, danneggiata da un incendio doloso nell'agosto 2009.
- **Ogni anno.** Comune di Erice e Libera organizzano la Settimana della Memoria: nel 2024 dal 2 al 5 aprile, con la cerimonia delle 9:30 al Parco della Memoria il 2 aprile, incontri all'università con studenti delle superiori, teatro con le scuole ericine. Per «Non ti scordar di me 2026» il Comune ha bandito la decima edizione del concorso giornalistico «Santo Della Volpe» per le superiori di tutta Italia, con FNSI, Ordine dei giornalisti di Sicilia, Usigrai, Libera Informazione e Articolo 21: un articolo sulle condizioni di lavoro nel proprio territorio.
- **Bene confiscato.** A Ballata un ex supermercato sequestrato nel 2013 è stato assegnato con bando comunale all'associazione socio-culturale «Insieme per Ballata» e inaugurato nel dicembre 2022 come centro per giovani e anziani, con laboratori sulla legalità e sulle tradizioni.
- Erice non compare tra le etichette di famiglia della relazione DIA citata in 1.4.

### 2.8 Come portarlo nel gioco
- **Dati.** Casa Santa e la vetta sono già nella regione generata come contesto «fuori comune»: strade, sentieri della vetta (Sentiero di Venere, Sentiero Spagnolo, Sentiero fuori mura puniche), SP 31 e SR 1, ospedale, funivia, stadio. Pizzolungo sta sul bordo nord della regione **(da verificare)**.
- **DEM.** Oggi la vetta è a Y = 64. Servono altimetria, una dimensione più alta (vedi sopra) e monumenti fatti a mano: mura con le quote vere, campanile salibile, castello sulla rupe, torri e giardino del Balio.
- **Eventi.** Misteri di Erice nello stesso giorno 7 di Trapani; patrona al giorno 18; Settimana della Memoria al giorno 6 (sezione 12).
- **Routine e lavori.** Pasticcieri all'alba in vetta; scienziati del Majorana in funivia; turni in ospedale; tifosi allo stadio la domenica; guida turistica, addetto alla funivia, tessitrice, infermiere.
- **Notizie della Gazzetta della Falce:** «Funivia ferma per vento», «Riapre la funivia», «Neve in vetta: chiuso il centro storico».
- **Memoria.** Schede su Bonfiglio e sulla strage, con luoghi certi: la stele e il Parco della Memoria di Pizzolungo (il viale intitolato alle vittime a Trapani c'è già).

**Fonti:** https://it.wikipedia.org/wiki/Erice · https://www.tuttitalia.it/sicilia/49-erice/ · https://it.wikivoyage.org/wiki/Erice · https://www.italia.it/it/sicilia/trapani/erice · https://it.wikipedia.org/wiki/Castello_di_Venere · https://it.wikipedia.org/wiki/Duomo_di_Erice · https://bestoftrapani.altervista.org/?p=1179 · https://www.balarm.it/news/le-sue-torri-erano-collegate-al-castello-di-venere-rinasce-in-sicilia-un-antico-giardino-141237 · https://www.visititaly.eu/it/luoghi-e-itinerari/cinque-luoghi-di-erice-da-non-perdere · https://www.balarm.it/eventi/la-processione-dei-misteri-di-erice-fede-e-tradizione-per-le-vie-del-borgo-medioevale-82960 · https://www.italia.it/it/sicilia/cosa-fare/itinerario-religioso-da-custonaci-a-erice · https://en.wikipedia.org/wiki/Santuario_di_Maria_Santissima_di_Custonaci · https://it.wikipedia.org/wiki/Casa_Santa · https://it.wikipedia.org/wiki/Pizzolungo · https://it.wikipedia.org/wiki/Napola_(Erice) · https://www.lasiciliainrete.it/en/directory-tangibili/listing/tonnara-di-san-cusumano/ · https://www.scattidigusto.it/morta-maria-grammatico-pasticciera-erice · https://livesicilia.it/erice-sotto-la-neve-il-sindaco-restate-in-casa/ · https://it.wikipedia.org/wiki/M%C3%A0kari · https://funiviaerice.it/en · https://www.atmtrapani.it/it/page/linee-invernali · https://it.wikipedia.org/wiki/Sebastiano_Bonfiglio · https://valderice.online/wp-content/uploads/Luoghi-di-memoria.pdf · https://it.wikipedia.org/wiki/Strage_di_Pizzolungo · https://erice-api.municipiumapp.it/s3/2649/allegati/pieghevole-non-ti-scordar-di-me-2024.pdf · https://erice-api.municipiumapp.it/s3/2649/allegati/avviso-2026-signed.pdf · https://www.blogsicilia.it/trapani/erice-centro-giovani-anziani-bene-confiscato-prestanome-messina-denaro-giuseppe-grigoli/810336/

---

## 3. Valderice

### 3.1 Scheda
- **Abitanti** 11.173 (31 agosto 2026); 11.239 al 1° gennaio 2026. **Superficie** 52,96 km². **Altitudine** 240 m (Wikipedia, che altrove parla di quasi 300 m).
- **Da Trapani:** 8 km secondo Wikipedia; 7,6 km in linea d'aria (Tuttitalia); in autobus circa 25 minuti **(da verificare)**.
- **Frazioni:** Acquasorbe, Bonagia (circa 1.500 abitanti), Casalbianco, Chiesanuova, Crocci, Crocevie, Cubastacca, Fico, Lido Valderice, Misericordia, Ragosia, Sant'Andrea (Alta e Bassa), San Marco, Santa Croce, Lenzi; Paparella è il vecchio nome del centro.
- **Abitanti:** valdericini. **Patrono:** Cristo Re dell'Universo; Wikipedia indica il 26 novembre, ma la solennità liturgica cade l'ultima domenica dell'anno liturgico (il 22 novembre nel 2026): data della festa civica **(da verificare)**. A inizio settembre la festa della Madonna della Misericordia.

### 3.2 Storia
- Casali nella valle sotto il monte: Paparella, San Marco, Ragosia, Misericordia, Bonagia. **San Marco** è il più antico: una strada del 1786 lo collegava alla vetta e le case crebbero attorno alla chiesa secentesca di San Marco. Nel 1871 gli abitanti raccolsero 150 lire per un abbeveratoio interrato, che dà ancora acqua; altri due erano all'Arco del Cavaliere e a Fico.
- Bonfiglio, nato a San Marco, voleva gli uffici comunali in pianura (1920-22).
- Legge regionale n. 5 del 28 gennaio 1955: nasce il comune di Paparella San Marco, l'ultimo staccato da Erice; dal 5 febbraio 1958 si chiama Valderice.
- La tonnara di Bonagia, documentata da secoli, era tra le più ricche del Trapanese nei primi vent'anni del Seicento.

### 3.3 Luoghi da modellare
- **Torre di Bonagia.** Pianta quadrata con base a scarpa; costruita alla fine del Quattrocento per difendere tonnara e porto, presa e distrutta da pirati turchi nel 1624, rifatta uguale due anni dopo (un'altra fonte parla di una prima fondazione nel 1266). Ospita il Museo della tonnara: attrezzi, foto delle fasi della pesca, i canti dei tonnaroti; dalla terrazza si vede il porticciolo.
- **Tonnara di Bonagia.** Dal 1638 dei conti Stella. Grande corte con magazzini, stalle, cucine, forno e mulino, l'alloggio del *rais*, il palazzetto dei conti, gli alloggi della ciurma; in fondo la cappella del Santissimo Crocifisso, dove il rais pregava con i marinai prima della mattanza. Oggi è un resort. Fine della pesca: 2003 secondo Wikipedia, anni Ottanta secondo un'altra fonte **(da verificare)**.
- **Porticciolo di Bonagia.** Approdo naturale tra casette di pescatori, con Monte Cofano di fronte.
- **Molino Excelsior** (San Marco). Mulino del 1904, progettato e attrezzato dalla ditta italo-svizzera Bühler. Facciata liberty con una fila di finestre ad arco e un frontone ad arco con la scritta del nome; un rilievo con una dea della fertilità su un carro tirato da un'aquila. Grandi sale con capriate in legno e tegole; le macchine originali in ghisa, larice e acciaio sono ancora al loro posto. Macinò fino agli anni Sessanta; il Comune lo ha comprato nel 1997. Oggi è un centro culturale con sala convegni, bar, cucina professionale e il Centro di cultura gastronomica.
- **Chiese.** Santuario della Madonna della Misericordia (1640, tela di Andrea Carreca del 1654); Sant'Andrea (1164, voluta da Guglielmo il Buono, dove fu trovata una lapide romana del III secolo); Cristo Re (1950, chiesa madre dal 1956), con la piazza panoramica dall'altra parte della via principale; ruderi di San Barnaba.
- **Colle San Barnaba.** Pineta comunale con sentiero, giochi e impianti sportivi; Teatro San Barnaba (1993) ricavato in una cava di tufo abbandonata: palco rotondo, gradinate a ellisse, oltre mille posti.
- **Parco urbano di Misericordia.** 19 ettari di macchia, rocce, boschetti e sentieri, con vista sulla piana di Bonagia.
- **Costa.** Torre Sciare, merlata, della metà del Cinquecento, annessa a un baglio sulla baia di Cortigliolo (Lido Valderice); Lido Forgia, dove nidifica la tartaruga *Caretta caretta*; spiagge di Bonagia e Cortigliolo.
- **Arco del Cavaliere.** Tappa del vecchio cammino dei pellegrini da Custonaci a Erice, con un abbeveratoio.
- **Ville** Adragna, Elena, Pilati, Coppola Ragosia (ritrovo di cospiratori antiborbonici), Battiata, Ancona, Paparella, Manzo, Luppino.

### 3.4 Economia e lavoro
- Agricoltura (grano, olio, vino, miele) e cave di marmo (perlato di Sicilia, avorio venato, perlatino).
- Mare: cucina di pesce a Bonagia, turismo balneare, resort nella tonnara, Lido Valderice.
- Fiera del bestiame di Ragosia, la prima domenica di settembre.
- Molti lavorano a Trapani, a 8 km **(quota di pendolari da verificare)**.

### 3.5 Cultura
- **Carnevale (febbraio):** carri di polistirolo e cartapesta costruiti da artisti locali, in piazza Cristo Re; 28ª edizione nel 2020.
- **Primo Maggio:** concerto al Lido Valderice dal 1999, fino a 15.000 persone. **Metà aprile:** Cronoscalata Monte Erice, circa 6 km da Valderice alla vetta.
- **Estate:** «Valderice in scena» (dal 1993, con questo nome dal 2016) al Teatro San Barnaba.
- **Natale:** «La Bibbia nel Parco», presepe vivente a Misericordia, tradizione di 26 anni: dieci quadri dall'Antico e dal Nuovo Testamento, dalle 18 alle 21, ingresso libero (26, 29, 30 dicembre e 5-6 gennaio). A Pasqua, una Via Crucis vivente nello stesso parco.
- **Persone:** Mauro Rostagno (3.7); Pietro Di Giovanni (1917-1980), soldato e partigiano, deportato a Mauthausen per aver rifiutato di aderire al Reich, evaso e combattente nella Brigata Italia; Sebastiano Bonfiglio; Pietro Morici. **Schermo:** location di *Màkari*.

### 3.6 Trasporti
- SP 20 Trapani-Bonagia-Valderice; SP 34 Valderice-Chiesanuova-Viale-Napola; viadotto Lenzi; provinciale per Erice. Da Palermo si arriva con l'A29, uscendo a Castellammare o Fulgatore.
- La linea extraurbana Trapani-San Vito passa da Valderice; alcune corse passano da Pizzolungo e Bonagia (Moovit, **da verificare**).

### 3.7 Mafia e antimafia (documentario)
- **Gian Giacomo Ciaccio Montalto.** Sostituto procuratore a Trapani dal 1971, 41 anni. Nella notte del 25 gennaio 1983, verso l'1:30, fu ucciso davanti a casa, in **via Antonino Carollo**, mentre rientrava senza scorta su un'auto non blindata nonostante le minacce; il trasferimento a Firenze era già deciso. Il corpo fu trovato all'alba da un pastore: i vicini avevano scambiato gli spari per quelli dei bracconieri. Circa ventimila persone ai funerali di Stato nella cattedrale di Trapani. Sul luogo c'è una stele: nel 2023 (40° anniversario) e nel 2024 il 25 gennaio Comune e autorità vi hanno deposto una corona; nel 2023 gli studenti si sono riuniti al Molino Excelsior; nel 2024 un'associazione di avvocati ha aperto con il Comune la campagna «Un Giusto in una terra ingiusta», con un incontro nell'aula consiliare a lui intitolata (che sia quella di Valderice è **da verificare**).
- **Pietro Morici.** Carabiniere scelto di Valderice, ucciso il 13 giugno 1983 in via Scobar a Palermo insieme al capitano **Mario D'Aleo** e all'appuntato **Giuseppe Bommarito**. Medaglia d'oro al valor civile (31 agosto 1983); una stele a Valderice; dall'ottobre 2010 la stazione dei Carabinieri porta il suo nome. Nel 2022 (39° anniversario) il ricordo è stato una messa in Cristo Re, fiori sulla tomba e un momento alla stele.
- **Mauro Rostagno.** Sociologo e giornalista di RTC, aveva fondato con altri la comunità Saman a Lenzi per il recupero dei tossicodipendenti (nel 1980 secondo la sua voce, nel 1981 secondo quella di Valderice). In tv raccontava i legami tra mafia e politica locale. Il 26 settembre 1988 fu ucciso nella sua auto in **contrada Lenzi**, a poche centinaia di metri dalla Saman; la giovane ospite che era con lui si salvò. Un monumento ricorda il luogo dell'agguato; è sepolto nel cimitero di Valderice, a Ragosia. Il processo è iniziato nel 2011 e la condanna è diventata definitiva in Cassazione nel novembre 2020. Libera gli dedica un premio di giornalismo scolastico.
- **Sebastiano Bonfiglio.** Un busto di marmo è nella piazza davanti alla chiesa di San Marco.
- **Bene confiscato conteso.** Nel 2023 la Prefettura ha proposto al Comune un ex albergo confiscato a Lido Valderice, stimato 3,5 milioni. A luglio il consiglio comunale ha votato all'unanimità per farne una residenza universitaria gestita dall'ERSU, mentre il Ministero dell'Interno pensava a un centro di accoglienza; il Comune ha chiesto all'Agenzia dei beni confiscati di riconvocare la conferenza di servizi. Secondo la stampa la parte storica (baglio e torre) è del 1580. Esito **(da verificare)**.
- **Etichetta DIA.** Nella relazione citata in 1.4 «Valderice» è il nome di una delle quattro «famiglie» del mandamento di Trapani; anche l'operazione «Scialandro» del 2023 usa questa etichetta (7.7).

### 3.8 Come portarlo nel gioco
- **Dati.** Il centro (X ≈ 9.200, Z ≈ −3.300) è già generato, vicino al bordo nord; Bonagia, Lido Valderice e Lenzi sono più a nord: per la tonnara serve una regione più grande **(da verificare con le coordinate OSM)**. SP 20, SP 34 e il viadotto Lenzi sono già in parte importati.
- **DEM.** Il paese sta su un pendio tra il mare e il monte (240-300 m).
- **Eventi.** Carnevale (giorno 2), Cronoscalata (8), Primo Maggio (9), fiera di Ragosia (18), Bibbia nel Parco (27 e 0).
- **Routine e lavori.** Pendolari verso Trapani, pescatori e ristoratori a Bonagia, personale stagionale del resort, cuochi e corsisti al Molino.
- **Memoria.** Schede su Morici (con D'Aleo e Bommarito) e Bonfiglio; luoghi certi: via Antonino Carollo con la stele, il monumento di contrada Lenzi, la stele e la caserma intitolata a Morici, il busto di San Marco.

**Fonti:** https://it.wikipedia.org/wiki/Valderice · https://www.valderice.online/wp-content/uploads/Luoghi-di-relax.pdf · https://valderice.online/wp-content/uploads/Luoghi-di-memoria.pdf · https://qds.it/dentro-il-molino-excelsior-di-valderice-pezzi-di-storia-che-diventano-memoria/ · https://www.balarm.it/eventi/la-chiesa-dove-il-rais-pregava-prima-di-ogni-mattanza-c-e-tanto-da-scoprire-sulla-tonnara-bonagia-107246 · https://www.lasiciliainrete.it/en/directory-tangibili/listing/torre-della-tonnara-di-bonagia/ · https://www.enjoysicilia.it/en/events/carnevale-valderice · https://www.blogsicilia.it/comunicati-stampa/natale-a-valderice-la-bibbia-nel-parco-illumina-il-parco-urbano-di-misericordia/960426/ · https://www.tuttitalia.it/sicilia/51-trapani/57-comuni-limitrofi/ · https://it.wikipedia.org/wiki/Gian_Giacomo_Ciaccio_Montalto · https://www.blogsicilia.it/trapani/valderice-commemorazione-omicidio-uccisione-giudice-ciaccio-montalto-cerimonia/828890/ · https://livesicilia.it/?p=1591014 · https://www.blogsicilia.it/trapani/valderice-carabinieri-pietro-morici-cerimonia-ricordo-agguato-mafioso/737662/ · https://it.wikipedia.org/wiki/Mauro_Rostagno · https://livesicilia.it/?p=1430537 · https://qds.it/torre-xiare-valderice-dice-no-a-centro-migranti/ · https://www.blogsicilia.it/trapani/no-centro-immigrati-valderice-comune-vuole-bene-residenze-studentesche/893368/

---

## 4. Paceco (con Nubia e Dattilo)

### 4.1 Scheda
- **Abitanti** 10.539 (31 agosto 2026); 10.544 al 1° gennaio 2026. **Superficie** 58,01 km². **Altitudine** 36 m.
- **Da Trapani:** 4,3 km in linea d'aria; su strada 5 o 7 km secondo le fonti **(da verificare)**; Paceco ha una stazione sulla linea Trapani-Castelvetrano (tempo di viaggio **da verificare**).
- **Frazioni:** Dattilo (circa 600 abitanti, a circa 9 km nell'interno) e Nubia (a circa 4 km verso il mare).
- **Abitanti:** pacecoti. **Patrona:** Santa Caterina d'Alessandria, 25 novembre.

### 4.2 Storia
- Tracce del Paleolitico e del Neolitico sulla collina della Sciarotta, dove poi sorse il paese.
- Tra Trecento e Quattrocento un primo villaggio attorno alla chiesa di San Lorenzo di Xitta, dell'Ordine di Malta.
- Il 9 aprile 1607 Filippo III concesse a Placido Fardella la *licentia aedificandi et populandi*; il paese prese il nome della moglie, Maria Pacheco. Il nucleo originario ha una pianta ortogonale perfetta, disegnata secondo enjoysicilia dal gesuita padre Seballos: al centro la chiesa del Rosario, la più antica; in alto le chiese principali e il castello dei Fardella, oggi perduto.
- Nel 1938 il comune fu accorpato a Trapani e nel 1946 ricostituito. Nel Risorgimento i Fardella di Torrearsa vivevano a Villa Torrearsa.
- *Oggi:* la griglia di strade e la piazza con la Chiesa Madre.

### 4.3 Luoghi da modellare
- **Chiesa Madre.** Dedicata a Santa Caterina secondo enjoysicilia (Wikipedia la chiama SS. Crocifisso e la data al 1623). Facciata in due ordini: sotto, una campata centrale con il portale in pietra; sopra, una cella campanaria a tre aperture sotto un grande timpano. Navata unica con stucchi di scuola serpottiana e un gruppo ligneo della Crocifissione di maestranze trapanesi; rifatta nel Settecento su progetto di Giovanni Biagio Amico.
- **Altre chiese:** Madonna del Rosario (detta anche Santa Lucia), con una cripta di confratelli mummificati; Porto Salvo e San Francesco di Paola, del primo Seicento; piazza Vittorio Emanuele.
- **Nubia.** Saline della riserva WWF, mulini e cumuli di sale. Il **Museo del Sale** occupa un baglio del Seicento; accanto, un grande mulino a vento che pompava l'acqua di mare e macinava il sale. Dentro: muri di pietra, pavimenti in cotto, porte dipinte, attrezzi dei salinari, una coclea di Archimede, sacchi di juta, carrelli, macine. C'è anche una torre saracena.
- **Dattilo.** Un antico pozzo salato di età araba.
- **Altro:** Villa Torrearsa (contrada Misilgiafari); Museo di antropologia e preistoria nel palazzo municipale; biblioteca con oltre 61.000 volumi; parco della diga Baiata.

### 4.4 Economia e lavoro
- **Aglio rosso di Nubia** (presidio Slow Food). Area di circa 90 ettari, coltivati circa 15; bulbo di circa dodici spicchi, tuniche esterne bianche e interne rosse, sapore intenso. Si semina tra novembre e gennaio; si raccoglie a maggio o giugno, la sera e nei giorni più caldi col buio, perché le foglie umide si intrecciano meglio. Le trecce (*trizze*) sono di cento teste, appese ai balconi o in magazzino, e prendono il nome dal calibro: *cucchia rossa* (50 mm), *corrente* (40), *cucchiscedda* (30), *mazzunedda* (20-25).
- **Melone giallo o *cartucciaru*** (presidio Slow Food): allungato con la punta un po' ricurva, buccia gialla liscia, polpa bianca. Circa 18 ettari coltivati senza irrigazione; seminato ad aprile in serra; raccolto da giugno ad agosto; appeso in luoghi freschi e ventilati si addolcisce e a volte arriva a Natale.
- Pomodoro pizzutello seccagno, vino, olio, ortaggi, cereali; lavorazione del marmo; sale. Nel 2015 l'aglio ha ricevuto il premio Medusa.
- Pendolarismo verso Trapani, in treno e in auto **(entità da verificare)**.

### 4.5 Cultura
- **Feste:** Santa Caterina (25 novembre); San Giuseppe con i pani e, a Dattilo, il *Mmitu di San Giuseppe*, pranzo di oltre cento portate; Carnevalata dal 2008; Sagra della cuccia per Santa Lucia (13 dicembre); Natale a Paceco (13-29 dicembre 2026).
- **Sagre:** «Rosso aglio e bianco sale» nella riserva (enjoysicilia la chiama «Oro rosso oro bianco», a settembre); festa del melone cartucciaro (agosto); Dattilo Cibus Fest (luglio).
- **Il cannolo di Dattilo.** Il cannolo gigante, con la scorza sottile e la ricotta fresca, nacque nel 1976 in un piccolo bar di Dattilo rimasto aperto circa un anno. Per i cinquant'anni la comunità di Paceco ha conferito all'ideatrice, oggi novantenne, il Premio 91027-Città di Paceco; nel 2026 lei ha tagliato il nastro della quinta edizione del Dattilo Cannolo Fest.
- **Persone:** Vincenzo Fardella di Torrearsa, presidente del Senato (vedi TRAPANI.md); Enrico Fardella, generale nella guerra civile americana.

### 4.6 Trasporti
- **Stazione di Paceco** in via Marsala, vicina al centro: due binari, fabbricato chiuso al pubblico, treni regionali Trapani-Castelvetrano-Piraineto.
- SP 8 Paceco-Castelvetrano; Strada regionale 21 Napola-Dattilo; aeroporto di Birgi a circa 12 km.

### 4.7 Mafia e antimafia (documentario)
- **Antonino Scuderi.** Consigliere comunale socialista e segretario della Società agricola cooperativa di Dattilo-Paceco, ucciso il 16 febbraio 1922 (elenco CGIL dei sindacalisti uccisi dalle mafie). Luogo preciso e luoghi a lui dedicati **(da verificare)**.
- **Terre confiscate.** L'8 gennaio 2013 l'Università di Palermo pubblicava il bando per una cooperativa di Libera Terra «dedicata alla memoria di Rita Atria», per terreni confiscati a Castelvetrano, Paceco e Partanna (la cooperativa e il suo lavoro sono in MAFIA_E_ANTIMAFIA.md). Nel 2023 la Prefettura ha proposto al Comune tre terreni agricoli confiscati, valore 4.184 euro.
- **Etichetta DIA.** Nella relazione citata in 1.4 «Paceco» è il nome di una delle quattro «famiglie» del mandamento di Trapani.

### 4.8 Come portarlo nel gioco
- **Dati.** Paese e stazione (X ≈ 3.800, Z ≈ 4.200) sono già generati; le saline di Nubia in parte, con i mulini già nel gioco; Dattilo sta più a est **(da verificare)**.
- **DEM.** Quasi nulla: pianura a 36 m.
- **Eventi e routine.** Raccolta dell'aglio la sera, con le trecce che compaiono sui balconi; meloni appesi nelle case fino al giorno 27; Santa Caterina al giorno 25; Carnevalata al giorno 2; pendolari sul treno del mattino.
- **Lavori.** Agricoltore d'aglio, salinaro, guida del Museo del Sale, ferroviere.
- **Memoria.** Scheda su Scuderi, senza luogo finché non è certo.

**Fonti:** https://it.wikipedia.org/wiki/Paceco · https://enjoysicilia.it/en/trapani-isole-egadi/paceco · https://www.enjoysicilia.it/en/trapani-isole-egadi/paceco/chiesa-madre-paceco/ · https://www.italia.it/it/sicilia/paceco/luoghi-della-cultura/museo-del-sale · https://www.fondazioneslowfood.com/it/presidi-slow-food/aglio-rosso-di-nubia/ · https://www.fondazioneslowfood.com/it/presidi-slow-food/melone-cartucciaru-di-paceco/ · https://www.balarm.it/news/e-uno-dei-dolci-simbolo-della-sicilia-chi-ha-inventato-il-mega-cannolo-di-dattilo-167911 · https://it.wikipedia.org/wiki/Stazione_di_Paceco · https://www.tuttitalia.it/sicilia/51-trapani/57-comuni-limitrofi/ · https://binaries.cgil.it/pdf/2023/07/21/1689967097674_Elenco_sindacalisti_uccisi_dalle_mafie_1689967097679.pdf · https://www.unipa.it/BANDO-Costituzione-cooperativa-sociale-di-Libera-Terra/ · https://livesicilia.it/?p=1430537

---

## 5. Misiliscemi

### 5.1 Scheda
- **Abitanti** 8.423 (31 agosto 2026); 8.446 al 1° gennaio 2026. **Superficie** 93 km² (90,57 ab./km²). **Altitudine:** la contrada che dà il nome è a circa 100 m; Marausa a 23 m, Guarrato a 56 m.
- **Sede municipale:** Salinagrande. **Da Trapani:** 11,0 km in linea d'aria; Marausa a 8,7 km; Guarrato a circa 10 km (e a 20 da Marsala).
- **Frazioni:** Fontanasalsa, Guarrato (827 abitanti nel 2023), Locogrande, Marausa (1.028), Palma, Pietretagliate, Rilievo, Salinagrande; contrada Birgi.
- **Abitanti:** misilesi. **Patrono:** San Giuseppe, 19 marzo. Marausa festeggia l'Immacolata, Guarrato il Santissimo Crocifisso (14 settembre) e San Giuseppe.

### 5.2 Storia
- Il nome verrebbe dall'arabo *Manzil-al-Escemmu*, «luogo elevato dove scorre l'acqua»: la zona era ricca di sorgenti.
- Guarrato nasce nel Settecento; il suo nome viene forse dal siciliano *guarratu* («quadrato») o dalla famiglia marsalese Guarrato.
- Referendum consultivo il 27 maggio 2018 (affluenza 52%, sì 89,5%); legge regionale n. 3 del 10 febbraio 2021; il comune esiste dal 20 febbraio 2021; commissario straordinario fino al novembre 2022, poi il primo sindaco eletto; stemma (decreto del 17 novembre 2023) ispirato alla torre normanna di Guarrato.

### 5.3 Luoghi da modellare
- **Torre normanna** del Duecento nella campagna di Guarrato, quella dello stemma **(descrizione da verificare)**.
- **Guarrato:** chiesa del 1869, tra le più notevoli della campagna trapanese; Baglio dei Coffa e Baglio dei dannati.
- **Marausa:** Lido Marausa; Torre di Mezzo, torre costiera di fine Cinquecento in funzione dal 1619 e usata dai militari nel Novecento; foce del fiume Birgi; a circa 150 m dalla riva, in pochi metri d'acqua, il relitto di una nave romana trovato nel 1999 (dove sia esposto oggi **da verificare**).
- **Paesaggio:** pianura con colline all'interno, saline sulla costa di Salinagrande, torrente Misiliscemi asciutto quasi tutto l'anno; zona sismica 2.
- **Aeroporto di Trapani-Birgi**, in territorio di Misiliscemi secondo Wikipedia.

### 5.4 Economia e lavoro
- Agricoltura **(colture da verificare)**, saline, turismo balneare a Marausa, lavoro all'aeroporto e a Trapani e Marsala.

### 5.5 Cultura
- San Giuseppe (19 marzo); il Crocifisso a Guarrato (14 settembre); carri di Carnevale a Guarrato dal 2001 al 2012; il 18 settembre 2010 Guarrato entrò nel Guinness con una cassata siciliana da 1.029 kg.

### 5.6 Trasporti
- **ATM 31N e 31R**: anello Pietretagliate-Salinagrande-Palma-Marausa-Locogrande-Rilievo-Guarrato-Fontanasalsa-Xitta, nei due sensi.
- A29 diramazione per Birgi (svincoli Marausa e Trapani Ovest/Marsala/Fontanasalsa), SS 115 (uscita Guarrato), stazione di Marausa sulla ferrovia per Trapani e Palermo, aeroporto.

### 5.7 Mafia e antimafia (documentario)
- **Alberto Giacomelli.** Nato a Trapani nel 1919, magistrato dal 1946, presidente di sezione del Tribunale di Trapani dal 1978, in pensione dal 1° maggio 1987. Il 14 settembre 1988 fu ucciso in **contrada Locogrande**: i carabinieri lo trovarono alle 8 dietro la sua auto. Per i giudici il movente fu una confisca che aveva firmato nel 1985 come presidente della sezione misure di prevenzione; è l'unico caso noto in Italia di un magistrato ucciso quando era già in pensione. Luoghi a lui dedicati a Locogrande **(da verificare)**; quelli di Trapani sono già nella Memoria.
- **Giuseppe Montalto.** Agente scelto della polizia penitenziaria, nato a Trapani nel 1965, da circa due anni nella sezione di massima sicurezza dell'Ucciardone. Il 23 dicembre 1995 fu ucciso a **Palma**, davanti alla casa del suocero, mentre scendeva dall'auto per portare in casa una bombola: c'erano la moglie incinta e la figlia di dieci mesi. Medaglia d'oro (1997); dal 2007 una borsa di studio della Provincia porta il suo nome. La stampa del trentennale cita una piazza di Palma a lui dedicata **(da verificare)**; per la targa di Custonaci vedi 7.7.

### 5.8 Come portarlo nel gioco
- **Dati.** Quasi tutto il comune è nel riquadro ma fuori dalla regione generata (Marausa a Z ≈ 8.700, il bordo è a 6.986); quali borgate settentrionali siano già generate è **da verificare**. Correggere etichette e cartelli come chiede già la ROADMAP (fase 9).
- **Cartelli.** «Comune di Misiliscemi» sui confini reali; municipio a Salinagrande.
- **Eventi.** San Giuseppe (giorno 3), Crocifisso a Guarrato (giorno 19).
- **Routine e lavori.** Addetti aeroportuali con turni all'alba, bagnini a Marausa d'estate, salinari, autisti della linea 31.
- **Memoria.** Contrada Locogrande e Palma come luoghi, solo quando le dediche saranno certe (regola di EVENTS.md).

**Fonti:** https://it.wikipedia.org/wiki/Misiliscemi · https://www.tuttitalia.it/sicilia/provincia-di-trapani/ · https://www.tuttitalia.it/sicilia/51-trapani/57-comuni-limitrofi/ · https://it.wikipedia.org/wiki/Marausa · https://it.wikipedia.org/wiki/Guarrato · https://it.wikipedia.org/wiki/Paceco · https://www.atmtrapani.it/it/page/linee-invernali · https://it.wikipedia.org/wiki/Alberto_Giacomelli · https://it.wikipedia.org/wiki/Giuseppe_Montalto

---

## 6. Le frazioni esterne rimaste a Trapani

Già descritte in [TRAPANI.md](TRAPANI.md): Borgo Annunziata, Borgo Fazio, Baglio Nuovo, Fulgatore, Immacolatella, Milo, Mokarta, Ummari e Xitta (che fu comune fino al 1868). Qui solo ciò che aggiunge.

### 6.1 Scheda
- **Fulgatore:** frazione principale dell'exclave rurale; 149 m; 1.070 abitanti (censimento 2001); CAP 91010; patrono San Giuseppe; circa 20 minuti dal centro di Trapani con l'autobus urbano.
- **Ummari:** servita dalla linea ATM 30; dati **(da verificare)**.

### 6.2 Storia
- Fulgatore nasce alla fine dell'Ottocento su una palude bonificata, quando si traccia la strada per Palermo (oggi SS 113).

### 6.3 Luoghi da modellare
- Chiesa moderna di San Giuseppe; piazza intitolata ai caduti di Nassiriya, con una stele; via Capitano Antonino Rizzo, dedicata a un fulgatorese ferito a Calatafimi con Garibaldi (1860).
- Bagli attorno al paese (Regalbesi, Pilato, Vecchio, Nuovo) e case coloniche del periodo fascista, molte abbandonate; la Torre Fazio, detta anche Liveri, su un poggio isolato.
- Nei dintorni Bosco Scorace, Montagna Grande e la diga del lago Rubino.

### 6.4 Economia e lavoro
- Vigne e due cantine, una delle quali sociale.

### 6.5 Cultura
- San Giuseppe; per il resto **(da verificare)**.

### 6.6 Trasporti
- A29 vicinissima (svincolo di Fulgatore); ATM 30 Napola-Fulgatore-Ummari.

### 6.7 Mafia e antimafia
- Nelle fonti consultate nessun fatto specifico da ricordare.

### 6.8 Come portarlo nel gioco
- [riquadro]: l'exclave (anello 6 del confine, 144,92 km², x da 7.518 a 24.948) è dichiarata e non generata. Per la linea 30 basta un capolinea con un salto di tempo, oppure un'area separata di vigne e bagli.

**Fonti:** https://it.wikipedia.org/wiki/Fulgatore · https://www.atmtrapani.it/it/page/linee-invernali · reports/city-coverage-report.md · docs/studi/TRAPANI.md

---

## 7. Custonaci

### 7.1 Scheda
- **Abitanti** 5.275 (31 agosto 2026); 5.234 al 1° gennaio 2026. **Superficie** 69,9 km². **Altitudine** 186 m, su un colle in fondo al golfo di Bonagia.
- **Da Trapani:** 14,0 km in linea d'aria; la Grotta Mangiapane è a circa 30 minuti d'auto per la SP 18; in autobus circa 50 minuti (Moovit, **da verificare**).
- **Frazioni:** Assieni, Baglio Belle, Baglio Messina, Baglio Vultaggio, Cornino, Frassino, Purgatorio, Santa Lucia-Piano Alastre, Scurati, Sperone, Visicari.
- **Abitanti:** custonacesi. **Patrona:** Maria Santissima di Custonaci, ultimo mercoledì di agosto.
- **Stranieri** al 1° gennaio 2025: 217 (4,13%), soprattutto romeni (58), tunisini (54) e nigeriani (24).

### 7.2 Storia
- Le grotte di Scurati sono abitate dal Paleolitico superiore.
- Sul Pizzo Monaco l'Aghadir, per Wikipedia il più antico granaio fortificato islamico scoperto in Italia.
- **Leggenda:** una nave in tempesta (veneziana o francese secondo le versioni, tra Quattro e Cinquecento) si rifugia a cala Bukutu, nella baia di Cornino; i marinai trovano intatto un quadro della Madonna che allatta e lo portano a terra. Il culto prende il posto di quello di Venere ericina. La Madonna diventa patrona di Monte San Giuliano nel 1630, è incoronata nel 1752 e Trapani la elegge patrona nel 1776 dopo una lunga siccità.
- Custonaci è il primo territorio dell'agro a staccarsi da Erice (3 dicembre 1948); è città dal 2004.
- A Monte Sparagio dal 2016 si parla di un «Cavallo del Sole» e di una «Porta del Sole» (natura **da verificare**).

### 7.3 Luoghi da modellare
- **Santuario di Maria Santissima di Custonaci** (piazza Santuario 1). Facciata gotica con rosone di tufo e vetri colorati; sagrato lastricato di ciottoli di fiume a disegni geometrici e floreali; pianta a croce latina con tre navate, colonne in muratura dipinte a finto marmo e archi a sesto acuto; altare maggiore barocco del 1627 in marmi policromi; il quadro su tavola di pioppo, della bottega di Antonello da Messina secondo Wikipedia, con una data letta come 1471 o 1521; una lampada della pace, sempre accesa, donata nel 2011 dai comuni dell'agro ericino.
- **Grotta Mangiapane** (contrada Scurati, sulle pendici di Monte Bufara, dentro la riserva di Monte Cofano). Bocca alta circa 70 m e profonda 50; dentro, un borgo di case color terra con una piccola cappella, stalle, un forno a legna e una viuzza lastricata. La famiglia Mangiapane vi si stabilì nel 1819 e vi rimase fino agli anni Cinquanta, tra campi, bestiame e pesca. È la più grande delle nove grotte di Scurati; reperti dal Paleolitico superiore, selci, graffiti, ceramica neolitica. Di solito aperta da aprile a novembre **(orari e biglietto da verificare)**.
- **Monte Cofano.** Promontorio calcareo triangolare alto 659 m che sale ripido dal mare, con un perimetro di circa 5,4 km. **Torre della tonnara di Cofano**, d'inizio Cinquecento, con pianta stellata e quadrata, unica in Sicilia (aperta sabato e domenica dalle 9 alle 16); **Torre di San Giovanni** (1595, Camilliani); Gorgo Cofano, pozza stagionale a 247 m.
- **Baia di Cornino.** Spiaggia e cala Bukutu; dal 2012 una statua della Stella Maris in perlato, alta 5 m e pesante circa 11 tonnellate, sta a circa 13 m di profondità.
- **Cave di marmo** (circa 200): l'aspetto dei fronti di cava va preso da foto aeree **(da verificare)**.
- Panchina gigante nel parco suburbano del Cerriolo.

### 7.4 Economia e lavoro
- **Marmo.** Custonaci è la patria del Perlato di Sicilia: color avorio, con arabeschi bruni, macchie di calcite che ricordano la madreperla e venature giallo-brune; è nella Stazione Centrale di Milano e a San Pietro. italia.it ne fa il secondo bacino italiano dopo Carrara, con circa 200 cave (Wikipedia scrive anche di circa 100 cave attive e una cinquantina di segherie). L'export del lavorato è ai minimi da 25 anni (1.3).
- **Turismo.** Spiagge di Cornino, riserva di Monte Cofano, pellegrini della Madonna; la baia di Cornino è nella rete REIMAR dal febbraio 2024; menzione speciale «Il mare più bello 2026» di Legambiente e Touring Club.

### 7.5 Cultura
- **Madonna di Custonaci** (dalla domenica all'ultimo mercoledì di agosto). Prima una novena e il pellegrinaggio da Sperone. Domenica il sindaco affida la città alla Madonna, accende un grande cero e consegna le chiavi; si pongono le corone settecentesche. Lunedì la rievocazione dello sbarco a Cornino con una nave, barche, canti e fuochi, poi la fiaccolata fino al Santuario. Martedì vespri e carri storico-allegorici sulla vita di Maria. Mercoledì processione della copia del quadro (l'originale non esce) e fuochi.
- **Presepe vivente** nella Grotta Mangiapane, dal 1983, patrimonio immateriale siciliano. Si attraversa un villaggio di vita contadina (artigiani al lavoro, massaie al telaio, pastori, locandieri) fino alla Natività sotto la volta. Edizione 2026-27, la 42ª: 25, 26 e 27 dicembre 2026 e 3-6 gennaio 2027, ingressi ogni 30 minuti dalle 16, navette da piazza Campicello. Dal dicembre 2025 un progetto di realtà virtuale con il Parco archeologico di Segesta lo rende visitabile tutto l'anno.
- **Altri eventi:** «I sapori del borgo» (settembre, con la sfincia); «Alba araba» (agosto, all'alba dal castello di Baida all'Aghadir); «Festa dei mari» a Cornino; Premio Riviera dei Marmi (nato nel 1964, ripreso nel 2018). **Schermo:** location di *Màkari*.

### 7.6 Trasporti
- La linea extraurbana Trapani-San Vito ferma a Custonaci, Sperone, Purgatorio e Baglio Messina; secondo Moovit parte da Trapani porto alle 6:45 e arriva a Custonaci verso le 7:35 (**da verificare**). SP 18 per Scurati.

### 7.7 Mafia e antimafia (documentario)
- **Giuseppe Di Matteo.** Figlio di un collaboratore di giustizia, fu rapito il 23 novembre 1993 a 12 anni e ucciso l'11 gennaio 1996 dopo 779 giorni di prigionia. Per circa due mesi fu tenuto nella frazione di **Purgatorio**, al confine tra Custonaci e San Vito Lo Capo. Custonaci gli ha intitolato una piazza. Nel gennaio 2024 i due comuni hanno organizzato con le scuole «Un angelo al galoppo» (a Custonaci cerimonia in piazza Giuseppe Di Matteo e corteo fino a piazza Municipio); nel gennaio 2026 la cerimonia si è ripetuta a Custonaci.
- **Giuseppe Montalto.** Nel gennaio 2026, per il trentennale, un corteo ha attraversato il paese fino a un parco giochi, dove è stata scoperta una targa per l'agente.
- **Beni confiscati.** Nel 2023 la Prefettura ha proposto al Comune 52 beni per quasi 2 milioni di euro: 20 unità alberghiere o pensioni, 18 terreni agricoli, 10 terreni edificabili, 2 magazzini, un ex fabbricato rurale e un terreno con fabbricato. Destinazioni **(da verificare)**.
- **Etichetta DIA.** Nella relazione citata in 1.4 «Custonaci» è il nome di una delle quattro «famiglie» del mandamento di Trapani.
- **Indagini.** Il 24 ottobre 2023 l'operazione «Scialandro» di DIA, Polizia e Carabinieri, dopo due anni d'indagine, ha portato a 21 misure cautelari; la DIA usa le etichette delle famiglie di Custonaci, Valderice e Trapani. Le accuse: associazione mafiosa, estorsioni e intimidazioni a proprietari agricoli perché non comprassero terreni che interessavano ai gruppi. Secondo la DIA c'erano rapporti poco chiari tra ex consiglieri comunali e gruppi mafiosi, con pressioni sulle liste dei beneficiari degli aiuti Covid e sugli appalti; furono acquisiti documenti al Comune. Sono accuse: gli esiti dei processi **(da verificare)**.

### 7.8 Come portarlo nel gioco
- **Dati.** Tutto [riquadro]: serve una regione più grande verso nord-est (X da circa 12.000 a 17.000, Z da circa −4.000 a −8.000, calcolo nostro).
- **DEM.** Monte Cofano a 659 m, colle del paese a 186 m, cave a gradoni.
- **Eventi.** La festa della Madonna compressa nel giorno 18 (processione di giorno, sbarco e fuochi la sera); presepe vivente nei giorni 27 e 0.
- **Routine e lavori.** Cavatore, segantino, camionista del marmo, pellegrini a piedi da Sperone, figuranti del presepe.
- **Notizie.** L'export del marmo decide le assunzioni (idea 17); «Il mare più bello»; presepe.
- **Memoria.** Schede su Giuseppe Di Matteo (piazza a Custonaci, Purgatorio) e la targa a Giuseppe Montalto.

**Fonti:** https://it.wikipedia.org/wiki/Custonaci · https://en.wikipedia.org/wiki/Santuario_di_Maria_Santissima_di_Custonaci · https://www.italia.it/it/sicilia/cosa-fare/itinerario-religioso-da-custonaci-a-erice · https://it.wikipedia.org/wiki/Riserva_naturale_orientata_Monte_Cofano · https://travel.thewom.it/italia/sicilia/trapani/grotta-mangiapane.html · https://travel.thewom.it/italia/sicilia/presepe-vivente-custonaci-grotta-mangiapane.html · https://regione.sicilia.it/la-regione-informa/presepe-vivente-custonaci-visitabile-tutto-l-anno-realta-virtuale · https://www.italia.it/it/sicilia/trapani/cave-marmifere · https://www.tuttitalia.it/sicilia/51-trapani/57-comuni-limitrofi/ · https://livesicilia.it/antimafia-custonaci-e-san-vito-lo-capo-ricordano-il-piccolo-di-matteo/ · https://livesicilia.it/mafia-30-anni-fa-uccisi-giuseppe-di-matteo-e-agente-montalto/ · https://qds.it/un-angelo-al-galoppo-a-custonaci-ricordato-il-piccolo-giuseppe-di-matteo/ · https://livesicilia.it/?p=1430537 · https://direzioneinvestigativaantimafia.interno.gov.it/2023/searches-and-arrests-by-the-dia-the-state-police-and-the-carabinieri-against-the-mafia-mandamento-in-trapani/

---

## 8. Buseto Palizzolo

### 8.1 Scheda
- **Abitanti** 2.732 (31 agosto 2026); 2.727 al 1° gennaio 2026. **Superficie** 72,81 km² (37,52 ab./km²). **Altitudine** 249 m; Monte Luziano circa 500 m.
- **Da Trapani:** 15,2 km in linea d'aria; Bruca, Fazio e Città Povera distano 11, 5 e 6 km dal centro. Tempi su strada e in autobus **(da verificare)**.
- **Frazioni:** Badia, Baglio Portelli, Battaglia, Blandano, Bruca, Buseto Superiore, Case Pollina, Case Sciuto, Case Scuderi, Città Povera, Fazio, Luziano, Passo Casale, Pianoneve, Tangi.
- **Abitanti:** busetani. **Patrona:** Madonna del Carmelo, 16 luglio.

### 8.2 Storia
- Tracce bizantine; in età islamica la terra fu divisa tra proprietari che costruirono casali.
- Nel 1241 Federico II concesse agli ericini alcuni casali disabitati, tra cui *Busith*, da cui il nome; «Palizzolo» è la famiglia ericina che amministrava pascoli e bestiame. A fine Seicento il feudo era dei Parma, imparentati con i Palizzolo; il territorio dipendeva dalle baronie di Arcudaci e dello Stato di Tursi.
- Comune dal 1° agosto 1950 (legge regionale 61 del 15 luglio 1950); stemma del 1962 con ulivo, vite e spiga.
- Tangi si è spopolata: il suo nome viene da una filastrocca sulla fame.

### 8.3 Luoghi da modellare
- **Baglio Maranzano** a Buseto centro, ritenuto l'edificio più antico; bagli soprattutto a Battaglia; villa comunale; chiesa campestre a Tangi; Chiesa Madre e Baglio Murfi (solo nominati nelle fonti).
- **Bosco di Scorace.** 750 ettari a circa 7 km a est del centro (Wikipedia lo pone a 3 km a sud-est di Buseto Superiore). Dopo i rimboschimenti querce, pini, cipressi ed eucalipti, rovi e macchia; funghi rari come il porcino nero di Scorace e l'ovolo buono; cinghiali, martore, istrici, falchi pellegrini, poiane e nibbi; sentieri a piedi e in bici fino a un laghetto collinare e alle cime, con vista sui golfi; un'area con percorsi per disabili e ipovedenti. È nella rete Natura 2000 (ZSC ITA010008 «Monte Bosco e Scorace», demanio forestale): nel luglio 2025 la Regione ha autorizzato un progetto del Comune per tutelarlo e valorizzarlo.
- **Paesaggio «rurbano»:** uliveti, vigne, frutteti, giardini curati e bagli sulle alture, tra Monte Erice e Segesta.

### 8.4 Economia e lavoro
- Agricoltura e allevamento di pecore e capre (ancora a Tangi); commercio a Buseto centro; agriturismi.
- Tessitura: secondo Wikivoyage gran parte dei tappeti ericini si produce a Buseto Palizzolo.

### 8.5 Cultura
- Madonna del Carmelo (16 luglio); Sagra delle busiate (nel 2024 dal 30 agosto al 1° settembre); feste estive con balli e canti popolari a Tangi. **Schermo:** location di *Màkari*.

### 8.6 Trasporti
- La SS 187 attraversa Battaglia; SP 52 Milo-Ponte Menta-Buseto Palizzolo-Celso; provinciale Tangi-Napola. Autobus **(da verificare)**.

### 8.7 Mafia e antimafia (documentario)
- Nelle fonti consultate non emergono delitti, beni confiscati o etichette DIA specifici per Buseto Palizzolo: prima di scrivere qualcosa va chiesto a Prefettura e Libera **(da verificare)**. Nel gioco il paese serve come campagna viva.

### 8.8 Come portarlo nel gioco
- **Dati.** [riquadro], molto a est (X ≈ 19.300). **DEM.** Colline fino a circa 500 m.
- **Eventi.** Carmelo (giorno 14), Sagra delle busiate (giorno 18).
- **Routine e lavori.** Allevatore, tessitrice di tappeti, guardia forestale, cercatori di funghi in autunno.

**Fonti:** https://it.wikipedia.org/wiki/Buseto_Palizzolo · https://it.wikivoyage.org/wiki/Buseto_Palizzolo · https://www.balarm.it/news/da-un-lato-vedi-il-bosco-dall-altro-spiagge-da-sogno-il-borgo-che-non-ti-aspetti-in-sicilia-147472 · https://www.regione.sicilia.it/index%2Ephp/system/files/2025-07/D.A.%20n.105_GAB_2025_BOSCO%20SCORACE_DN%20070725.pdf · https://it.wikivoyage.org/wiki/Erice · https://www.tuttitalia.it/sicilia/51-trapani/57-comuni-limitrofi/

---

## 9. San Vito Lo Capo (con Macari, Castelluzzo e lo Zingaro)

### 9.1 Scheda
- **Abitanti** 4.859 (31 agosto 2026); 4.865 al 1° gennaio 2026. **Superficie** 60,12 km². **Altitudine** 6 m.
- **Da Trapani:** 24,1 km in linea d'aria; in autobus tra 1 ora e 20 e 1 ora e 30 secondo i portali di viaggio (**da verificare**).
- **Frazioni:** Castelluzzo (circa 1.000 abitanti nel 2001, a 9 km dal centro e 2 dalla costa) e Macari (circa 450, a 4 km); Calampiso.
- **Abitanti:** sanvitesi. **Patrono:** San Vito, 15 giugno.

### 9.2 Storia
- **Leggenda.** Vito, giovane patrizio romano, fuggì dalle persecuzioni con la nutrice Crescenzia e il maestro Modesto; una frana seppellì poi il villaggio di Conturrana. A poche centinaia di metri gli ericini costruirono nel Cinquecento la cappella di Santa Crescenzia.
- Una cappella del Trecento fu trasformata alla fine del Quattrocento in chiesa-fortezza contro i pirati e per ospitare i pellegrini; la torre quadrata è di circa il 1600; le prime case attorno alla chiesa sono dei primi del Settecento.
- Delle tre torri di vedetta restano Torre Scieri e Torre Isolidda; Roccazzo fu demolita nel 1935 per un semaforo militare.
- La tonnara del Secco lavorava dal 1412. San Vito fu enclave amministrativa dal 1948 e comune dal 17 agosto 1952.
- **1980-81.** Il 18 maggio 1980 una marcia molto partecipata protestò contro una strada costiera in progetto; un anno dopo, con la legge regionale 98 del 6 maggio 1981, nacque la riserva dello Zingaro, la prima della Sicilia.

### 9.3 Luoghi da modellare
- **Santuario-fortezza di San Vito** (piazza Santuario): circa 104 m alla base e 16 m d'altezza, mura spesse da 20 cm a 2,5 m, feritoie, balconi, nicchie votive, rosone in facciata e una torre di avvistamento. Dentro l'altare antico, restaurato verso il 1780 con marmi locali, e la statua in marmo del santo di fine Cinquecento attribuita ai Gagini; una stanzetta sotterranea con due pozzi; il museo nelle stanze della guarnigione e dei pellegrini (argenti, Immacolata lignea del Quattrocento, una scala nobile verso le terrazze).
- **Tonnara del Secco**, a circa 3 km verso Calampiso: edifici bassi di pietra in lunghezza lungo la spiaggia; dal 1872 un impianto di lavorazione; chiusa nel 1965; oggi abbandonata, non visitabile e pericolante.
- Faro di Capo San Vito (dati tecnici **da verificare**); Torre dell'Usciere; cappella di Santa Crescenzia; Grotta dell'Uzzo, Grotta dei Cavalli, ex tonnara dell'Uzzo (museo).
- **Costa.** Spiaggia di sabbia bianca, che si sta riducendo; villaggio di Calampiso (160.000 m²); golfo di Macari con la tonnara di Cofano e la cala del Bue Marino (premiata nel 2015 in un sondaggio di Legambiente secondo Wikipedia); una falesia di quasi 4 km con fino a 1.600 vie d'arrampicata attrezzate.
- **Riserva dello Zingaro** (con Castellammare, sede amministrativa lì): circa 1.600 ettari (quasi 1.700 nel testo di Wikipedia) e circa 7 km di costa. Ingresso nord alla Tonnarella dell'Uzzo, sud a Scopello. Sentieri: costiero di circa 7 km (2 ore a tratta), di mezza costa 8,5 km (4 ore e 30), alto 17,5 km (7 ore). Calette di Punta Capreria, Cala del Varo, Cala della Disa, Cala Berretta, Marinella, Uzzo. Musei naturalistico, delle attività marinare, della civiltà contadina, della manna e dell'intreccio. Circa 670 taxa di piante, palme nane alte fino a 2-3 m; 39 specie di uccelli nidificanti, tra cui una delle ultime dieci coppie siciliane di aquila di Bonelli.

### 9.4 Economia e lavoro
- Turismo, con una stagione di circa otto mesi grazie agli eventi: 478.000 presenze nel 2023, primo comune della provincia, ma −11% sul 2019.
- Olio della «Valle degli ulivi» (San Vito è Città dell'Olio), agricoltura, pesca; arrampicata e trekking.

### 9.5 Cultura
- **San Vito (15 giugno):** la gara dell'antenna a mare su una trave di 10 m, lo sbarco dei santi al tramonto, la processione, i fuochi.
- **Cous Cous Fest**, dal 1998: la 29ª edizione si è tenuta dal 18 al 27 settembre 2026, con le «Case del Cous Cous» aperte dalle 12 a mezzanotte (oltre 20 ricette), un campionato mondiale, uno italiano e una gara per studenti, concerti gratuiti; il festival si presenta come incontro tra popoli e culture.
- **Altri eventi:** «Libri, autori e buganvillee» (luglio-settembre), festival degli aquiloni (maggio), San Vito Climbing Festival (ottobre).
- **Schermo:** *Màkari* (Rai 1 dal 15 marzo 2021; quattro stagioni e 15 episodi; la quinta girata tra marzo e giugno 2026), dai romanzi di Gaetano Savatteri, ambientata nel borgo di Macari e girata tra la baia di Macari, San Vito, Trapani, Erice, Custonaci, Valderice, Buseto, lo Zingaro e altri luoghi.

### 9.6 Trasporti
- Autobus extraurbani AST; in paese ZTL e permessi di accesso (sito del Comune). Collegamenti via mare regolari **(da verificare)**.

### 9.7 Mafia e antimafia (documentario)
- **Giuseppe Di Matteo** fu tenuto per circa due mesi a Purgatorio, al confine con Custonaci (7.7). Nel gennaio 2024, per «Un angelo al galoppo», gli alunni dell'istituto comprensivo «Lombardo Radice-E. Fermi» si sono riuniti a Palazzo La Porta e poi in piazza Santuario.
- **Bene confiscato.** Nel 2024 è diventata definitiva una confisca da circa 150 milioni di euro a un capomafia di un comune del Palermitano, che comprende anche un complesso turistico-residenziale a San Vito (numerosi appartamenti e alcune villette). Destinazione **(da verificare)**.
- La marcia del 1980 per lo Zingaro non riguarda la mafia, ma è una storia di cittadini che difendono il proprio territorio: utile per l'app Storia.

### 9.8 Come portarlo nel gioco
- [fuori riquadro]: il paese è a nord di 38,12. Castelluzzo e lo Zingaro sono vicino al bordo del riquadro **(da verificare con le coordinate OSM)**. Serve un'area separata oppure un viaggio simulato in autobus.
- **Eventi.** San Vito (giorno 12), Cous Cous Fest (giorni 19-20), festival dell'arrampicata (giorno 21).
- **Routine e lavori.** Camerieri e bagnini stagionali, guide della riserva, arrampicatori in ottobre, pescatori a Macari.

**Fonti:** https://it.wikipedia.org/wiki/San_Vito_Lo_Capo · https://en.wikipedia.org/wiki/San_Vito_Lo_Capo · https://www.sanvitoweb.com/en/sanctuary · https://www.sanvitoweb.com/en/history-sanvitolocapo · https://fondoambiente.it/luoghi/la-tonnara-del-secco · https://it.wikipedia.org/wiki/Riserva_naturale_orientata_dello_Zingaro · https://www.italia.it/it/sicilia/cosa-fare/evento-cous-cous-fest · https://it.wikipedia.org/wiki/M%C3%A0kari · https://www.comune.sanvitolocapo.tp.it/ · https://www.tuttitalia.it/sicilia/65-san-vito-lo-capo/24-comuni-limitrofi/ · https://livesicilia.it/antimafia-custonaci-e-san-vito-lo-capo-ricordano-il-piccolo-di-matteo/ · https://livesicilia.it/mafia-definitiva-la-maxi-confisca-al-boss-di-cinisi-andrea-impastato/

---

## 10. Favignana e le Egadi (Favignana, Levanzo, Marettimo, Formica e Maraone)

### 10.1 Scheda
- **Comune di Favignana:** 4.543 abitanti (31 agosto 2026), 4.540 al 1° gennaio 2026; 38,32 km²; 6 m; favignanesi. Frazioni: Balate, Corso, Levanzo, Marettimo, Pozzo Ponente, Quattro Vanelle; isolotti Formica e Maraone.
- **Favignana:** 19,8 km², circa 33 km di costa, lunga circa 9 km; Monte Santa Caterina 314 m; 3.320 residenti nel 2001, 3.115 nel paese.
- **Levanzo:** 5,6 km² (circa 5 nel testo di Wikipedia); Pizzo Monaco 270 m; 208 abitanti nel 2011; circa 15 km da Trapani.
- **Marettimo:** 12,3 km²; Monte Falcone 686 m; 684 abitanti nel 2011; d'inverno molti meno: un abitante intervistato da Balarm parla di circa 90 residenti invernali contro i circa 3.000 di un tempo **(da verificare)**.
- **Patroni:** Santissimo Crocifisso a Favignana (14 settembre); San Giuseppe (19 marzo), festa principale a Levanzo e Marettimo.
- **Da Trapani:** Favignana è a 9 miglia (circa 16 km): aliscafi Liberty Lines in 30-40 minuti, traghetti Siremar in 55 minuti-1 ora e 20, più di dieci partenze al giorno, di più d'estate. Marettimo: aliscafo in 1 ora e 15-1 ora e 25, nave in 2 ore e 40-2 ore e 45, fino a cinque collegamenti al giorno, a volte via Levanzo. Levanzo: tempi **(da verificare; TRAPANI.md indica 25-50 minuti)**.

### 10.2 Storia
- **Preistoria.** La Grotta del Genovese a Levanzo ha incisioni del Paleolitico superiore e pitture più recenti; la scoprì nel 1949 una pittrice fiorentina in vacanza, Francesca Minellono, e la studiò Paolo Graziosi. Allora le Egadi erano unite alla Sicilia da praterie dove correvano cervi e cavalli.
- **Nomi greci:** Aegusa (Favignana), Phorbantia (Levanzo, forse per l'erba abbondante), Hierà Nésos, «isola sacra» (Marettimo).
- **10 marzo 241 a.C.** La flotta romana di Gaio Lutazio Catulo sconfigge quella cartaginese di Annone: fine della prima guerra punica. Più di venti rostri di bronzo sono stati recuperati in mare e sono esposti nello Stabilimento Florio; dopo la battaglia Roma mise un presidio a Marettimo.
- **Età moderna.** Nel 1637-40 i genovesi Pallavicino comprarono le isole per 75.000 onze. I Borboni usarono forti e castelli come prigioni politiche: Giovanni Nicotera a Favignana, Guglielmo Pepe a Punta Troia.
- **I Florio.** Affittarono le tonnare nel 1841-59; il 7 marzo 1874 Ignazio Florio (1838-1891) comprò le isole con le tonnare di Favignana e Formica per 2.750.000 lire; tra il 1881 e il 1889 nacque il grande stabilimento.
- **Emigrazione.** Tra fine Ottocento e inizio Novecento i pescatori di Marettimo cominciarono a partire verso il Nord Africa, il Portogallo, l'America e l'Alaska (pesca del salmone); nel Novecento almeno un migliaio di marettimari andò oltreoceano, tra l'Alaska e la California (Monterey).
- **Novecento.** Lo stabilimento passò all'IRI, nel 1938 ai Parodi di Genova e nel 1991 alla Regione; nel 1991 nacque l'area marina protetta; l'ultima mattanza fu il 9 giugno 2007; il restauro dello stabilimento si è concluso nel 2010.

### 10.3 Luoghi da modellare
- **Ex Stabilimento Florio** (Favignana). Circa 32.000 m², tre quarti coperti. Corti su cui si aprono uffici, magazzini, falegnameria, officine, spogliatoi degli uomini e delle donne, magazzino militare, stiva, galleria delle macchine, *trizzana* e *malfaraggio* (ricovero delle barche), la lunga batteria dei forni con 24 grandi caldaie; sopra tutto, tre alte ciminiere; muri di tufo a faccia vista; il «camposanto», spiazzo dove si seccavano le teste dei tonni per ricavarne olio. Il primo edificio, detto «Torino», fu costruito dopo il 1860 da un gabelloto genovese, lontano dal paese; i magazzini del 1881-89 sono su progetto dell'ingegnere Filippo La Porta. Oggi è museo: anfore e ceppi d'ancora (uno porta in greco l'augurio di buona navigazione), una fiasca del Trecento ancora piena di vino trovata al Bue Marino, un rostro di bronzo, le foto di Herbert List (35 stampe del 1951), Salgado, Burri, Freed e Scianna, un documentario Luce del 1924-31, videoinstallazioni con le voci dei vecchi operai; dal 2023 la Biblioteca del tonno e delle tonnare.
- **Palazzo Florio** (via Florio 1). Neogotico, di Giuseppe Damiani Almeyda, costruito dal 1874 (1876 secondo un'altra voce) al posto di una torre del forte di San Leonardo; gallerie sotterranee lo univano ai «Pretti» (cucine, stalle, servitù), oggi albergo. È del Comune: consiglio comunale, biblioteca, punto turistico, piccolo antiquarium, raccolta di conchiglie, sale sui Florio.
- **Forte di Santa Caterina** in cima al monte (torre rifatta da Ruggero II, poi carcere borbonico, con vista sull'arcipelago) e **Forte di San Giacomo** sul porto, poi carcere.
- **Cave di tufo** (calcarenite, a nord-est). Si toglieva il *cappellaccio*, fino a 2 m di roccia dura; i blocchi (*cantuna*) si segnavano con la *mannara* e si staccavano con *zappune* e *piccune*. Alcune cave partono da gallerie al livello del mare e salgono a gradoni, con grandi pilastri lasciati a reggere le volte; carrelli portavano i blocchi a piccoli moli. La concorrenza di Marsala le ha chiuse: ne resta una attiva con pochi addetti. Quelle abbandonate sono diventate giardini e orti al riparo dal vento (fichi, mandorli, agrumi); a Cala Rossa le colonne di tufo sembrano quelle di una cattedrale.
- **Coste di Favignana:** sabbia a Cala Azzurra, Lido Burrone, Praia e Calamoni; sabbia e scogli a Cala Rossa; sabbia e ciottoli a Punta Lunga, Preveto e Faraglioni; roccia alla Grotta Perciata, Punta Fanfalo e Il Cavallo; Bue Marino; Punta Sottile.
- **Levanzo.** Un piccolo paese con un porticciolo; l'isola si gira solo a piedi. **Grotta del Genovese** (circa 30 m²): cervi, uri, equidi e figure umane incisi; pitture nere e rosse di uomini, donne, mammiferi e pesci, tra cui tonni; visite a pagamento con prenotazione obbligatoria almeno 48 ore prima (1.500 visitatori nel 2021). Cala Minnola con un relitto romano del I secolo a.C.; una torre detta saracena sul promontorio; il Faraglione.
- **Marettimo.** Porticciolo con case bianche; nessuna strada asfaltata e quasi nessuna auto; nessun albergo, si dorme nelle case. **Case Romane:** edificio tardo-repubblicano del presidio e una cappella bizantina dell'XI secolo, circa 250 m sopra il paese, a 30-40 minuti su un sentiero lastricato. **Castello di Punta Troia**, su un promontorio a 116 m (normanno, circa 1140, per Wikipedia; forte spagnolo per italia.it): carcere duro con celle strette e buie, oggi museo delle carceri in una cisterna e osservatorio della foca monaca, a 3,5 km di sentiero (circa 1 ora e 30). **Faro di Punta Libeccio** (1860, 24 m sul mare, portata 36 miglia, automatico). Circa 400 grotte marine (del Cammello, del Presepe, del Tuono, della Bombarda), almeno sei sentieri segnati dalla Forestale, pinete di pino d'Aleppo, macchia, piante endemiche come il cavolo delle Egadi e la finocchiella di Boccone. Museo del mare e dell'emigrazione in via Campi, vicino al porto vecchio.
- **Area marina protetta:** 53.992 ettari (circa 54.000), la più grande d'Italia per italia.it, istituita il 27 dicembre 1991 e gestita dal Comune dal 2001; praterie di posidonia su gran parte dei fondali; gorgonie, coralli, tartarughe, cetacei; la foca monaca usa grotte e anfratti; cannoni del Settecento allo Spalmatore di Marettimo; un centro di recupero per le tartarughe; uffici in piazza Europa 3.

### 10.4 Economia e lavoro
- **Oggi** soprattutto turismo (quasi 220.000 presenze alle Egadi nel 2023, appena +5% sul 2019); pesca; vigne, uliveti e orti come attività di contorno.
- **Ieri** tonnara e tufo. Al massimo la tonnara occupava circa 900 persone; la «rete» era un labirinto di sette camere fino alla camera della morte, con 8 km di reti, 80 km di cavi d'acciaio, 3.000 galleggianti, 4.000 blocchi di tufo e 300 ancore. La stagione andava da aprile a giugno, i «cento giorni»; nella *camparia* si preparavano e riparavano gli attrezzi; nell'ultima mattanza si presero meno di cento tonni.
- **Prodotti del tonno:** bottarga, ficazza, lattume, mosciame; cuscus di pesce.

### 10.5 Cultura
- **Santissimo Crocifisso** (Favignana, 12-14 settembre, programma 2025): il 12 alle 15:30 pellegrinaggio alle Tre Croci sul Monte Santa Caterina; il 14 alle 8 l'alborata di fuochi al molo San Leonardo, dalle 8:30 la banda per le vie, alle 18 la messa in Chiesa Matrice, alle 18:45 il Crocifisso esce da piazza Matrice in processione, la sera i fuochi dal molo.
- **San Giuseppe** (17-19 marzo). A Marettimo: il 17 l'alzabandiera con l'immagine del santo e la banda; la vigilia la *Duminiara*, tre falò per la Sacra Famiglia, un tempo alimentati anche con il legno delle barche vecchie; le *Alloggiate*, con tre persone che bussano al portone della chiesa in piazza Scalo Nuovo; l'*Ammitata dei Santi*, pranzo offerto a chi rappresenta la Sacra Famiglia; il pane votivo e il dolce *pignolo*; la processione di San Giuseppe con San Francesco di Paola, protettore dei naviganti. A Favignana banda, messa, rito della *Tuppuliata* con pranzo in piazza e processione; a Levanzo processione per le vie.
- **Persone:** Ignazio Florio; Giuseppe Damiani Almeyda; Giovanni Nicotera e Guglielmo Pepe; il pittore Salvatore Fiume, che paragonò Favignana a una farfalla posata sul mare; Samuel Butler, che identificò Marettimo con Itaca.
- **Schermo:** *Il commissario Lo Gatto* (1986), *L'isola* (2003), *Viola di mare* (2009), *Picciridda* (2019), *Quell'estate con Irène* (2024), *Odissea* di Christopher Nolan (riprese a Favignana nel 2025).

### 10.6 Trasporti
- Liberty Lines e Siremar da Trapani (10.1). A Favignana la costa è piatta: si gira a piedi o in bicicletta. Levanzo solo a piedi; Marettimo senza auto.

### 10.7 Mafia e antimafia (documentario)
- Le fonti consultate non riportano delitti di mafia né beni confiscati nelle isole **(da verificare con Prefettura e Libera)**. Le isole hanno invece una lunga storia di carceri: prigioni politiche borboniche a Santa Caterina, San Giacomo e Punta Troia; il forte di San Giacomo è diventato carcere (stato attuale **da verificare**).

### 10.8 Come portarlo nel gioco
- [fuori riquadro], tranne la parte nord-orientale di Favignana con le cave di tufo (X ≈ −13.000, Z ≈ 10.200), appena dentro il riquadro. Conviene un'area separata per isola: Favignana (19,8 km², lunga circa 9 km, massimo 314 m) è piccola e ha coste piatte; Marettimo richiede DEM fino a 686 m.
- **Viaggio.** Biglietteria e imbarco a Trapani, poi salto di tempo di 30-40 minuti (1 ora e 20 per Marettimo); col maestrale le corse saltano.
- **Eventi.** San Giuseppe con i falò a Marettimo (giorno 3), Santissimo Crocifisso (giorno 19).
- **Routine e lavori.** Guida dello Stabilimento Florio, noleggiatore di bici, pescatore, barcaiolo per le grotte, custode della grotta su prenotazione, operatori dell'area marina.

**Fonti:** https://it.wikipedia.org/wiki/Favignana_(comune) · https://it.wikipedia.org/wiki/Isola_di_Favignana · https://it.wikipedia.org/wiki/Levanzo · https://it.wikipedia.org/wiki/Marettimo · https://www2.regione.sicilia.it/beniculturali/SoprinTP/SBCA_Trapani/stabilimentoFlorio/depliant_tonnara_tutto_web7.pdf · https://it.wikipedia.org/wiki/Tonnara_di_Favignana · https://it.wikipedia.org/wiki/Palazzo_Florio_(Favignana) · https://www.linkiesta.it/2022/07/favignana-tonnara-giocchino-cataldo/ · https://www.italia.it/it/sicilia/trapani/favignana · https://enjoysicilia.it/en/trapani-isole-egadi/isole-egadi/cave-tufo-a-favignana · https://it.wikipedia.org/wiki/Battaglia_delle_Egadi · https://it.wikipedia.org/wiki/Grotta_del_Genovese · https://www.grottadelgenovese.it/ · https://www.italia.it/it/sicilia/trapani/marettimo · https://www.balarm.it/news/metti-una-vacanza-a-itaca-perche-la-piccola-e-selvaggia-marettimo-non-e-per-tutti-123976 · https://www.balarm.it/news/magazine/dalla-sicilia-all-alaska-ecco-il-mare-di-joe-5289 · https://www.enjoysicilia.it/en/trapani-isole-egadi/isole-egadi/museo-mare-marettimo/ · https://www.italia.it/it/sicilia/trapani/area-marina-protetta-isole-egadi · https://www.parks.it/riserva.marina.isole.egadi/Eindex.php · https://qds.it/favignana-in-festa-lisola-celebra-il-santissimo-crocifisso-tra-tradizione-e-devozione/ · https://www.balarm.it/news/tra-la-suggestiva-duminara-e-il-pignolo-un-isola-in-sicilia-si-accende-a-san-giuseppe-164328 · https://www.balarm.it/eventi/fede-e-devozione-per-il-patriarca-la-festa-dedicata-a-san-giuseppe-alle-isole-egadi-82258 · https://www.ferryhopper.com/it/ferry-routes/direct/trapani-favignana · https://www.traghetti.com/traghetti-sicilia/traghetti-trapani-marettimo

---

## 11. Tabella comparativa

Abitanti: ISTAT provvisorio al 31 agosto 2026 (Wikipedia). Distanza: linea d'aria dal centro di Trapani secondo Tuttitalia, salvo indicazione.

| Comune | Abitanti | km² | Altitudine | Da Trapani | Tratto principale | Festa patronale |
|---|---:|---:|---|---|---|---|
| Erice | 25.585 | 47,34 | 751 m (Casa Santa 3 m) | 4,4 km; funivia 10 min | borgo medievale in vetta, Casa Santa urbana, Pizzolungo | Madonna di Custonaci, ultimo mercoledì di agosto |
| Valderice | 11.173 | 52,96 | 240 m | 7,6 km (8 km su strada) | tonnara e torre di Bonagia, Molino Excelsior | Cristo Re (26 novembre per Wikipedia, da verificare) |
| Paceco | 10.539 | 58,01 | 36 m | 4,3 km; treno | città di fondazione del 1607, saline e aglio di Nubia | Santa Caterina d'Alessandria, 25 novembre |
| Misiliscemi | 8.423 | 93 | 23–100 m circa | 11,0 km; ATM 31 | comune del 2021, otto borgate, Marausa, aeroporto | San Giuseppe, 19 marzo |
| Custonaci | 5.275 | 69,9 | 186 m | 14,0 km | marmo Perlato, Monte Cofano, presepe vivente | Maria SS. di Custonaci, ultimo mercoledì di agosto |
| Buseto Palizzolo | 2.732 | 72,81 | 249 m | 15,2 km | bagli, Bosco Scorace, busiate | Madonna del Carmelo, 16 luglio |
| San Vito Lo Capo | 4.859 | 60,12 | 6 m | 24,1 km; bus 1h20–1h30 (da verificare) | spiaggia, santuario-fortezza, Cous Cous Fest, Zingaro | San Vito, 15 giugno |
| Favignana (Egadi) | 4.543 | 38,32 | 6 m | 9 miglia; aliscafo 30–40 min | tonnara Florio, cave di tufo, area marina protetta | SS. Crocifisso 14 settembre; San Giuseppe 19 marzo a Levanzo e Marettimo |
| Fulgatore (Trapani) | 1.070 (2001) | – | 149 m | circa 20 min in autobus | vigne e bagli dell'exclave | San Giuseppe, 19 marzo |

**Fonti:** quelle delle sezioni 2–10; https://www.tuttitalia.it/sicilia/51-trapani/57-comuni-limitrofi/ · https://www.tuttitalia.it/sicilia/65-san-vito-lo-capo/24-comuni-limitrofi/

---

## 12. Idee per il gioco

Tag: **[generato]**, **[riquadro]**, **[fuori riquadro]**, **[DEM]** (vedi l'inizio). Ogni idea usa sistemi che esistono già; nessuna richiede violenza o dettagli su reati.

1. **Erice in verticale** [DEM]. Altimetria e dimensione alta almeno ~900 blocchi; finché manca, una vetta costruita a mano fuori scala, dichiarata come tale nell'app Storia.
2. **La vetta da costruire** [DEM]. Mura con le quote vere (da 682 a 727 m), Porta Trapani a tenaglia, campanile di 110 gradini con terrazza panoramica, castello sulla rupe, torri e giardino del Balio, Quartiere Spagnolo.
3. **Funivia viva** [DEM]. Cabine da 8 posti, 10 minuti; ferma col vento e per la manutenzione vera, che finisce il 17 dicembre 2026; la Gazzetta della Falce annuncia chiusure e riaperture.
4. **Due Misteri nello stesso pomeriggio** [generato, DEM]. Il giorno 7 escono alle 14 sia i Misteri di Trapani sia le sei vare astratte di Erice da San Giuliano, sul percorso reale; il giocatore sceglie dove stare.
5. **La patrona dell'agro** [riquadro]. Giorno 18: la processione della copia del quadro a Custonaci, la sera lo sbarco con fiaccole e fuochi a Cornino; a Erice campane a festa. Un anziano NPC racconta del quadro che saliva a spalla fino al 1936.
6. **Settimana della Memoria a Pizzolungo** [generato, al bordo]. Giorno 6, alle 9:30: scolaresche NPC al Parco della Memoria, minuto di silenzio, nessuna missione e nessun nome letto nel gioco, invito ad aprire la Memoria; la Gazzetta della Falce scrive una nota sobria.
7. **Giovani cronisti** [generato]. Il giocatore giornalista può aiutare una classe NPC a scrivere un articolo sul lavoro nel quartiere, sul modello del concorso «Santo Della Volpe»: si raccolgono testimonianze con la bacheca delle indagini, senza colpevoli da trovare.
8. **La Memoria dell'agro**. Nuove schede: Scuderi e Bonfiglio (1922), Pietro Morici con Mario D'Aleo e Giuseppe Bommarito, Giuseppe Di Matteo; nuovi luoghi certi: stele e Parco della Memoria a Pizzolungo, stele di via Antonino Carollo, monumento di contrada Lenzi, busto di Bonfiglio a San Marco, caserma Morici, piazza Di Matteo e targa Montalto a Custonaci. Palma e Locogrande solo dopo verifica.
9. **Anniversari discreti**. Solo dentro l'app Memoria, una riga «Oggi si ricorda…» nel giorno corrispondente del ciclo (tabella sotto); nessun evento, nessun premio.
10. **Confini e cartelli** [generato]. Cartelli «Comune di Erice» tra Trapani e Casa Santa, «Paceco», «Valderice», «Misiliscemi»; l'HUD del luogo distingue il comune; il censimento distingue i residenti di Casa Santa da quelli di Trapani.
11. **Pendolari dell'agro** [generato]. Residenti di Casa Santa, Paceco e Valderice che lavorano a Trapani: treno da Paceco, autobus da Valderice, traffico alle 7:30 sulla SP 31 e sulla SP 20.
12. **Aglio di sera e meloni appesi** [generato]. Tra i giorni 9 e 12 contadini NPC raccolgono l'aglio dopo il tramonto e le trecce da cento teste compaiono sui balconi di Paceco; d'estate i meloni gialli appesi nelle case durano fino al giorno 27.
13. **Il cannolo grande** [generato]. A Dattilo un bar inventato vende cannoli giganti; la festa di luglio porta file di auto; il Comune premia una pasticcera immaginaria.
14. **Il rais di Bonagia** [riquadro]. Nella torre-museo un anziano NPC racconta la tonnara (camere, reti, preghiera nella cappella) con l'audio delle cialome; nessuna mattanza mostrata.
15. **Cucina al Molino** [generato]. Corso di cucina al Molino Excelsior (busiate al pesto trapanese con l'aglio di Nubia): un minigioco e una notizia sul centro gastronomico.
16. **Carri, concerto, cronoscalata** [generato]. Valderice: carri di cartapesta (giorno 2), cronoscalata verso la vetta con le strade chiuse (giorno 8), concerto del Primo Maggio con i bus pieni (giorno 9).
17. **Marmo e notizie** [riquadro]. Cavatori e camion di blocchi verso le segherie; quando la Gazzetta della Falce pubblica l'export in calo, le cave assumono meno (dato reale del 2024: minimo da 25 anni).
18. **Il presepe nella grotta** [riquadro, DEM]. Giorni 27 e 0: navette da piazza Campicello, ingressi ogni 30 minuti, figuranti NPC ai mestieri antichi, la Natività sotto la bocca della grotta, alta circa 70 m.
19. **Monte Cofano e la torre a stella** [riquadro, DEM]. Sentieri del mare e del baglio, la torre aperta nel fine settimana, la statua sommersa a Cornino per chi nuota.
20. **Antenna a mare e sbarco dei santi** [fuori riquadro]. Giorno 12 a San Vito: minigioco d'equilibrio sulla trave di 10 m sul mare, sbarco al tramonto, fuochi.
21. **Il Cous Cous Fest come ondata** [fuori riquadro]. Giorni 19-20: autobus extraurbani pieni, turisti con le valigie al terminal di Trapani, Case del Cous Cous dalle 12 a mezzanotte, concerti gratuiti; la Gazzetta racconta l'incontro tra cucine di paesi diversi.
22. **La marcia per lo Zingaro** (app Storia). Scheda sulla marcia del 18 maggio 1980 contro la strada costiera e sulla nascita dello Zingaro, prima riserva siciliana: cittadini che difendono un territorio.
23. **Favignana in bici** [fuori riquadro]. Aliscafo, noleggio bici, Stabilimento Florio con le ciminiere e le 24 caldaie, Palazzo Florio, cave-giardino; una guida NPC spiega il tufo con *cappellaccio*, *cantuna* e *mannara*.
24. **Levanzo su prenotazione** [fuori riquadro]. La grotta si visita solo prenotando dal telefono almeno due giorni di gioco prima; poi un sentiero a piedi e le incisioni di cervi e tonni.
25. **Marettimo senza auto** [fuori riquadro, DEM]. Si arriva solo a piedi ovunque; il museo dell'emigrazione; telefonate e lettere dei parenti di Monterey e dell'Alaska (variante dei «figli lontani» di TRAPANI.md).
26. **Duminiara e Tuppuliata** [fuori riquadro]. Giorno 3: falò della vigilia a Marettimo, le Alloggiate alla porta della chiesa, pranzo dei santi; a Favignana la Tuppuliata in piazza.
27. **L'albergo confiscato sul mare** [riquadro]. Un ex albergo costiero tolto a un'organizzazione immaginaria passa per le fasi di CIVIC.md; nel bando del Comune gli usi possibili sono residenza per studenti, centro anziani, foresteria per lavoratori stagionali o sede della Guardia costiera, e Stato e Comune possono non essere d'accordo, allungando i tempi.
28. **Terre confiscate e volontari** [riquadro]. Una tenuta di una cooperativa immaginaria nelle campagne: campo di volontariato durante la raccolta serale dell'aglio; premio solo relazionale.
29. **Negozio libero in paese** [generato]. Nei paesi piccoli ci sono meno negozi: bastano due adesioni perché il comitato regga, ma chi rifiuta la busta è riconosciuto da tutti e le visite dell'associazione antiracket contano di più.
30. **Gli aiuti contesi** [generato]. Durante una crisi il Comune distribuisce buoni spesa; un'organizzazione immaginaria prova a far entrare nella lista i suoi «amici» con la busta per l'impiegato; il giornalista confronta la lista con il censimento sulla bacheca, la Prefettura corregge e la Gazzetta pubblica.
31. **Lenzuola lungo la provinciale** [generato]. Dopo una denuncia in una borgata, le lenzuola compaiono sui balconi della via principale (per esempio la via Milano di Napola): la variante rurale di CIVIC.md.
32. **Caserme del territorio** [generato, riquadro]. Quando la mappa si allarga, la «centrale reale più vicina» include le stazioni dei Carabinieri dei paesi; quella di Valderice porta una targa che rimanda alla scheda di Pietro Morici.
33. **Linee extraurbane e aliscafi** [generato, fuori riquadro]. Autobus di una compagnia immaginaria dal terminal di Trapani a Valderice, Custonaci e San Vito con le fermate reali (Sperone, Purgatorio, Baglio Messina); aliscafi con orari e salti di tempo; taxi dal telefono fino al bordo della mappa.
34. **Il calendario dell'agro** (tabella sotto). Le feste dei paesi entrano nel ciclo di 28 giorni senza togliere spazio a quelle di Trapani.
35. **Meteo d'altura** [DEM]. In vetta più freddo e vento: nebbia nelle mattine d'inverno **(frequenza da verificare)** e, raramente, neve che chiude il centro storico come nel gennaio 2017.
36. **Bosco Scorace** [riquadro]. Sentieri, laghetto, funghi (porcino nero) dopo le piogge d'autunno, guardie forestali e la regola dell'area protetta: niente fuochi.

**Calendario proposto** (giorni del ciclo di EVENTS.md; ancore esistenti: 0 = Epifania, 3 = San Giuseppe, 4 = 21 marzo, 7 = Misteri, 16 = Sant'Alberto, 17 = Madonna di Trapani; interpolazione nostra)

| Giorno | Eventi dell'agro e delle Egadi | Promemoria della Memoria |
|---|---|---|
| 0 | presepe vivente a Custonaci e Bibbia nel Parco (3-6 gennaio) | Giuseppe Di Matteo (11 gennaio) |
| 1 | – | Ciaccio Montalto (25 gennaio) |
| 2 | Carnevale di Valderice e Carnevalata di Paceco | Antonino Scuderi (16 febbraio) |
| 3 | San Giuseppe: Duminiara a Marettimo, Tuppuliata a Favignana, Mmitu a Dattilo, patrono di Misiliscemi e Fulgatore | – |
| 6 | Settimana della Memoria a Pizzolungo | strage di Pizzolungo (2 aprile) |
| 7 | Misteri di Trapani ed Erice | – |
| 8-9 | Cronoscalata Monte Erice, Primo Maggio a Valderice | – |
| 9-12 | raccolta dell'aglio, festival degli aquiloni | – |
| 12 | San Vito a San Vito Lo Capo | Bonfiglio (10 giugno), Morici (13 giugno) |
| 14 | Madonna del Carmelo a Buseto | – |
| 15 | Sant'Anna a Pizzolungo | – |
| 18 | Madonna di Custonaci (Custonaci ed Erice), Volata Napola-Mokarta, Sagra delle busiate, fiera di Ragosia | – |
| 19 | Santissimo Crocifisso a Favignana e Guarrato | Giacomelli (14 settembre) |
| 20 | Cous Cous Fest | Rostagno (26 settembre) |
| 21 | San Vito Climbing Festival | – |
| 25 | Santa Caterina a Paceco, Cristo Re a Valderice | – |
| 26 | Santa Lucia: cuccia a Paceco | – |
| 27 | presepe vivente (25-27 dicembre), Bibbia nel Parco | Giuseppe Montalto (23 dicembre) |

**Fonti:** quelle delle sezioni 1–10; per i sistemi del mod: docs/EVENTS.md, docs/CIVIC.md, docs/FACTIONS.md, docs/JUSTICE.md, docs/ROADMAP.md, docs/NPC_SIMULATION.md.

---

## 13. Da verificare (riepilogo)

1. Linee e tempi degli autobus extraurbani (Erice vetta, Valderice, Custonaci, Buseto, San Vito): il sito AST non era raggiungibile; i tempi citati vengono da Moovit e portali di viaggio.
2. Distanze su strada Trapani-Paceco (5 o 7 km) e tempi per Buseto Palizzolo; tempi dell'aliscafo per Levanzo.
3. Confine di Lenzi tra Erice e Valderice; posizione di Pizzolungo, Bonagia, Dattilo, Nubia e delle borgate di Misiliscemi rispetto alla regione generata.
4. Data della festa di Cristo Re a Valderice (26 novembre o ultima domenica dell'anno liturgico); programma attuale della festa patronale in vetta a Erice.
5. Ultima mattanza a Bonagia (2003 o anni Ottanta) e date della tonnara di San Cusumano; prima fondazione della torre di Bonagia (fine Quattrocento o 1266).
6. Luogo dell'uccisione di Antonino Scuderi e luoghi a lui dedicati.
7. Piazza di Palma dedicata a Giuseppe Montalto; luoghi dedicati ad Alberto Giacomelli a Locogrande; aula consiliare intitolata a Ciaccio Montalto a Valderice.
8. Esito della contesa sull'ex albergo confiscato di Lido Valderice; destinazione dei 52 beni di Custonaci e del complesso confiscato a San Vito; esiti giudiziari dell'operazione «Scialandro».
9. Assenza di fatti di mafia e di beni confiscati a Buseto Palizzolo e alle Egadi; stato attuale del carcere nel forte di San Giacomo.
10. Torre normanna di Guarrato (aspetto); dove si trova oggi il relitto romano di Marausa; colture di Misiliscemi.
11. Dati tecnici del faro di Capo San Vito; premio 2015 della cala del Bue Marino.
12. Abitanti d'inverno a Marettimo (circa 90) e numero dei marettimari a Monterey.
13. Varianti dialettali dei singoli comuni e di Marettimo (da far verificare a parlanti locali).
14. Natura del «Cavallo del Sole» e della «Porta del Sole» di Monte Sparagio; orari e biglietti della Grotta Mangiapane; forma dei fronti di cava di Custonaci.
15. Limiti di altezza delle dimensioni sulla versione 26.4 di Minecraft; frequenza della nebbia in vetta a Erice.
16. Quota di pendolari da Paceco e Valderice verso Trapani.
