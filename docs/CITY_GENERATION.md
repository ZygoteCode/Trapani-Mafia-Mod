# Generazione della città

## Sistema di coordinate

- Dati sorgente in **WGS84** (EPSG:4326), proiettati in **UTM 33N** (EPSG:32633) con la serie di Krüger (accuratezza < 1 mm, verificata contro PROJ 9.5.1 nei test).
- **1 metro = 1 blocco**. X cresce verso est, Z verso sud.
- **Origine fissa**: blocco (0, 0) = E 281700, N 4210700 (UTM 33N) ≈ lat 38.017720, lon 12.513183, al margine orientale del centro storico.
- **Quote** (dalla v0.11.0): la superficie del mare sta a **Y = 62**; ogni punto di terra sta alla sua quota vera sul mare, un blocco per metro e almeno un metro fuori dall'acqua (il centro storico tra Y 66 e 70, la vetta di Erice a Y 814). Il fondale ha la profondità di EMODnet. La quota del suolo si chiede solo a `CityTerrain`.
- Il nord della griglia UTM differisce dal nord geografico di circa −1,5° e il fattore di scala vale ~1,0002: documentati e non corretti, così qualunque GIS può verificare le posizioni (`/trapani info` mostra lat/lon e un link OpenStreetMap).

## Dimensione

`trapani_mafia:trapani` usa un `ChunkGenerator` proprio (`TrapaniChunkGenerator`, codec `trapani_mafia:city`) e biomi propri, senza spawn naturali di mob e senza feature vanilla (vedi «I biomi»). È alta 960 blocchi, da Y -64 a 895. La generazione avviene in `buildTerrain`, chunk per chunk, quando i giocatori si avvicinano:

- **progressiva per costruzione**: solo i chunk vicini ai giocatori vengono generati;
- **ripresa e caching**: ogni chunk generato è salvato dal gioco e non viene mai rigenerato;
- **nessuna distruzione**: le modifiche dei giocatori non vengono toccate (nessuna scrittura dopo la generazione);
- **thread-safe**: il dataset è immutabile; la generazione è una funzione pura di (dataset, posizione del chunk), identica in qualsiasi ordine.

Tempo misurato: **1,3–1,4 ms per chunk in media**, massimo 27–45 ms (vedi `reports/performance-report.md`).

## Algoritmo per chunk (`CityChunkBuilder`)

1. Classifica 24×24 colonne (chunk + margine di 4 blocchi, così muri, alberi e balconi a cavallo dei bordi sono coerenti tra chunk vicini): terra/mare, area con priorità, edificio (il più alto vince), lotto, strada (classe più importante vince), distanza dal bordo carreggiata, mura.
2. Scrive le colonne del chunk direttamente nelle sezioni (come il generatore vanilla) e ricalcola le heightmap di generazione.
3. Decorazioni nel margine con scritture limitate al chunk: lampioni, alberi e palme, balconi.

### Superfici

| Classificazione | Blocchi |
|---|---|
| Strade carrabili | asfalto con la sua grana, tombini, caditoie e rattoppi, due pixel sotto i marciapiedi, la vernice delle righe, cordolo di granito |
| Strade del centro storico, pedonali, piazze | lastre grigie, basole dritte o in diagonale, ciottoli sulle gradinate; a Erice i riquadri di lastre e ciottoli |
| Marciapiedi, cortili | lastre chiare; accanto ai condomini e nei cantieri navali il battuto di cemento |
| Suolo senza un uso nella mappa | vedi "Il suolo di cui la mappa tace" |
| Banchine sul mare | muratura dal fondale, orlo di pietra da taglio, dieci metri di lastre chiare, poi asfalto |
| Parchi, campi | erba, alberi, palme, siepi basse di pittosforo intorno alle aiuole |
| Spiagge | sabbia fino all'acqua, bagnata e in piano nell'ultimo tratto |
| Lungomare | mattonelle rosso scuro, balaustra di pilastrini con due tubi, massi sotto il muro |
| Saline | le vasche vere, ciascuna con il fondo e l'acqua della sua fase, alta quaranta centimetri, tra gli argini di terra e tufo |
| Moli | pontili galleggianti nei porticcioli, moli in muratura; frangiflutti a massi misti |
| Mura | di Tramontana in tufo con il camminamento in cima; di Erice in megaliti, conci e pietrame |

### Edifici e lotti

- I poligoni OSM di Trapani sono spesso **interi isolati**: l'importer li suddivide in **lotti** con fronte su strada (8–11 m nel centro storico, 12–16 m altrove). Ogni lotto ha seme di Voronoi, **porta d'ingresso** sul perimetro, differenza di piani (±1) e stile proprio.
- **Numeri civici**: reali dove OSM li fornisce; altrimenti **sintetici**, ordinati lungo l'asse della via, dispari da un lato e pari dall'altro (segnalati come sintetici nei dati e nel report).
- **Altezze** (v0.11.0): misurate dal laser o prese dalla carta 1:2000, lotto per lotto ([CITY_DATA_SOURCES.md](CITY_DATA_SOURCES.md)); dove mancano tutti e due, quelle dei vicini. I **piani** vengono dall'altezza e dall'epoca (`Storeys`): i palazzi li hanno di quattro o cinque blocchi, i condomini anche di tre, sotto una mezza lastra (`solaio`) che lascia due metri e mezzo liberi. `Storeys.floors` dà la quota di ogni solaio a chiunque ne abbia bisogno.
- **Epoca** di ogni lotto (`Building.lotEpoch`): medievale, barocca, Ottocento, Novecento, dopoguerra, case popolari, borgata, Erice, campagna, capannoni. La decide la zona, corretta dall'altezza (un palazzo di sette piani nel centro è del dopoguerra).
- **Materiali** (`Palette.of`): intonaco, zoccolo, solaio e terrazza secondo l'epoca.
- **Tetti**: terrazze di cotto o di guaina con parapetto e copertina, cisterne, antenne, panni stesi, torrino della scala; coppi a Erice, nelle case di campagna e dove il laser vede le falde.

### Le facciate (v0.11.0)

Due classi pure, che non sanno nulla di Minecraft, e il generatore che ne scrive il risultato:

1. `Fronts` trova i **fronti**: i tratti di muro di ogni lotto che danno all'aperto, colonna per colonna lungo il lato su cui guardano. Un muro di sbieco sale la griglia a gradini ma resta un fronte solo, così finestre e balconi tengono l'ordine qualunque sia l'angolo. Di ogni colonna sa se il muro lì corre dritto (`flat`) o se ha il fianco scoperto (`bare`), e se il fronte dà su un cortile.
2. `Facades` disegna un **foglio** per ogni fronte, con due strati: il muro e la cella davanti. La grammatica è quella dell'epoca: campate di tre-cinque metri a partire dalla porta, un pilastro a ogni capo, piano per piano. I pezzi sono scritti come testo (`trapani_mafia:finestra_verde[facing=south,open=true,part=0]`), quindi i test li leggono senza il gioco. `world` non dipende dalla feature `arredi`: un pezzo che non esiste lascia il muro semplice.
3. `CityChunkBuilder` tiene i fogli degli edifici visti da poco (`Wardrobe`), scrive il muro in `buildingColumn` e il resto in `fronts()`: balconi, lesene, marcapiani, tende, poi il cornicione sulla linea del tetto (`cornices()`, con le forme degli scalini del gioco per girare gli angoli) e le fodere sui fianchi scoperti (`flanks()`).

Scelte che vale la pena conoscere:
- una finestra non sta mai su uno spigolo se accanto c'è un tratto dritto; le finestre larghe due blocchi vogliono due colonne in linea, altrimenti ne va una stretta;
- le persiane aperte vogliono il muro ai lati: sugli spigoli restano chiuse;
- i portoni hanno le ante aperte, perché chi ci abita non le sa tirare;
- le case popolari di un isolato sono tutte uguali; ogni altro lotto ha il suo carattere, preso dal riferimento OSM;
- un'apertura porta sempre anche sul cortile (`way`): dal portone si attraversa la casa e si esce dall'altra parte.

Chiese, torri, ruderi e tettoie non hanno questa grammatica (`Facades.grammar`) e tengono le loro aperture.

I luoghi riconosciuti per nome hanno la loro pianta ("Monumenti fatti a mano", più avanti); le chiese che non ce l'hanno prendono il tufo e la pietra da taglio, un portale a tre luci e le finestre alte.

### Interni

Ogni lotto ha la sua pianta, calcolata una volta e uguale da qualunque chunk la si chieda (`world/gen/interior`, senza il gioco: i blocchi sono testo). `House` mette insieme i fronti e le stanze di un edificio, `Houses` tiene quelli usati da poco.

1. **Il lotto** (`Plot`): quali colonne sono muro e quali stanza, dove sta la porta. Due parti unite da un collo sottile diventano due ali, ciascuna con la sua scala; una parte senza ingresso riceve una porta.
2. **Le scale** (`Stairs`): due rampe in un vano nei palazzi, una rampa lungo un muro cieco nelle case, la chiocciola o la scala a pioli dove non entra altro. Si sceglie il posto che toglie meno alla casa; mai dietro la porta. Dal quarto piano, nei palazzi del dopoguerra, l'ascensore.
3. **Le stanze** (`Layout`): si provano molte piante (una fila di stanze, una stanza grande davanti, un corridoio dalla porta, corridoi paralleli nei piani grandi, un corridoio che piega con la casa quando è di sbieco) e vince quella che costa meno: stanze troppo piccole, buie o strette, muri davanti alle finestre, stanze che si attraversano.
4. **L'uso** (`Interior`): casa, condominio, palazzo, uffici, scuola, albergo, capannone, secondo il tipo di edificio e l'attività. Un'attività che prende tutto l'edificio (tribunale, scuola, albergo) decide anche i piani alti. Sotto le 18 colonne la bottega rinuncia all'androne e la scala sale da dentro, come nelle vecchie «case e putìa».
5. **Gli arredi** (`Furnisher` conosce le regole, `Homes` e `Shops` i gusti): l'armadio vuole un muro senza finestra, il lavello può starci sotto, davanti alle porte non sta niente, e dopo ogni pezzo si deve poter ancora arrivare dalla porta a tutti gli altri. Il banco di una bottega vuole merce al muro, una corsia per chi vende, i clienti davanti e un passaggio a un capo.
6. **L'attività** di un lotto è il luogo di OpenStreetMap la cui porta più vicina è la sua, la stessa regola delle insegne (`Houses.trade`, `Trade`). I luoghi del gioco che la mappa non ha (circoli, redazione, sportello antiracket) prendono il piano terra più adatto vicino a un punto scelto da noi (`OurPlaces`), mai un'attività reale.
7. **Le chiese** senza pianta propria (`Chiesa`): una fila di colonne alla volta dalla porta all'altare, ciascuna con il suo centro, così la navata segue l'edificio anche di sbieco; pilastri dove è larga più di tredici metri; presbiterio alto un gradino. Solo arredi, altare nudo. Le cappelle lunghe e basse dei cimiteri hanno solo fiori, lumini e qualche panca.

### Semafori

Nelle posizioni reali dei semafori di OpenStreetMap il generatore pianta il `semaforo` fatto in Blockbench: palo di tre metri, lanterna con le visiere sul suo pannello nero, lanterna dei pedoni e pulsante. Guarda chi va **verso** l'incrocio (`SignalPlan.headX/headZ`), spento finché nessuno è vicino; le luci le accende il server con la fase giusta (vedi [VEHICLES.md](VEHICLES.md)).

### La strada: gradino, vernice, viali (v0.11.0)

- **Il gradino** (`StradaBlock`): le pavimentazioni delle strade hanno un'altezza (`altezza` 0-4: quattro, otto, dodici, quattordici, sedici pixel). Dove passano le auto il blocco è di quattordici: il marciapiede ha il suo gradino. Dove la via sale di un blocco, tre pezzi da quattro, otto e dodici pixel fanno la rampa (`CityChunkBuilder.slope`, `rampa`); agli angoli di un terrazzo la rampa gira a ventaglio (`ventaglio`), e una striscia bassa tra due rampe, lungo il bordo di un marciapiede, si riempie all'altezza della più bassa (`conca`). Resta tutto intero nei cortili, nelle vie di servizio, a Erice, nelle vie pedonali e nella striscia lungo i muri. Niente può stare sospeso sopra una carreggiata: chi ci posa qualcosa la rialza (`raise`, `SetUps`). Per chi chiede un suolo fermo il blocco basso vale come uno intero; le ruote stanno alla quota vera (`CityTerrain.surfaceY`). Dove `graphics.trueSlopes` lo dice i pezzi della rampa si inclinano e la via è un piano (`Pendio`, [STRADE_VERE.md](STRADE_VERE.md)).
- **La vernice** (`Righe`, pura; `RigaBlock`): ogni riga è una retta del piano, e ogni blocco che attraversa dice con quale angolo (ventiquattro, di 7,5 gradi) e per quale degli otto posti: i pezzi combaciano qualunque sia la direzione della via. Tratteggio di tre metri ogni sette e mezzo, stalli da due metri per cinque e mezzo (blu sui viali), linee d'arresto a semafori e stop, strisce pedonali dove OSM segna un `highway=crossing` su una carreggiata (`Crossings`); in Via Ammiraglio Staiti rosse tra le bianche, come nelle foto. Niente vernice sul basolato.
- **I viali** (`Viali`, pura): due carreggiate parallele a senso unico con lo stesso nome sono un viale. Tra l'una e l'altra c'è lo spartitraffico (quattro metri): l'importer allarga le carreggiate fino a lì (38 strade), il generatore ci mette l'aiuola con il bordo, interrotta agli incroci.
- **L'asfalto** ha tombini, caditoie lungo il cordolo e rattoppi.
- `RigheTest`, `StreetsTest` (gradino, cordoli, niente di sospeso), `CrossingsTest`.

### Il suolo di cui la mappa tace (`Piazzali`, v0.11.0)

OpenStreetMap dà un uso ai luoghi che qualcuno ha disegnato; tra l'uno e l'altro resta terra di nessuno, che usciva come prato. `Piazzali` (pura) decide: nel porto lastre fino a dieci blocchi dall'acqua e asfalto dietro (cemento nei cantieri); nel centro storico, da mare a mare, il lastricato; accanto alle case di tre piani o più e a quelle antiche il cortile di cemento; nei giardini di Viale Regina Elena gli autobloccanti; altrove resta terra. `PiazzaliTest`: nessun prato sulle banchine né in centro.

### I piazzali spianati (`Spianate`, v0.11.0)

Il modello del terreno misura il suolo, non le ruspe: un grande edificio basso in collina usciva con un gradino ogni pochi metri. `Spianate` (pura) dà una quota sola a un cortile e alla casa che ci sta dentro, con la strada che ci arriva in salita. Per ora ce n'è una, il comando dei Vigili del fuoco a contrada Milo (quota 99).

### Piante, luci e case viste nelle foto (v0.11.0)

- `Giardini`: le piante che le foto mostrano e OSM non ha, una per una, con la loro aiuola tagliata nel lastricato. Dove nessuna foto ne mostra non se ne aggiungono: Viale Duca d'Aosta e il lungomare restano come li ha la mappa.
- **Le palme** (`tools/gen_palme.py`, `ChiomaBlock`, `Chiome`): la chioma è un modello di fronde, disegnato in Blockbench a un terzo della misura e tagliato in 12-33 blocchi; quattro versi, perché due palme vicine non siano uguali. Quella delle Canarie ha 34 fronde in pezzi, quella da datteri 24.
- **I lampioni** delle foto (`StreetThings`): a pastorale in Via Fardella, torri faro in Via Ammiraglio Staiti, candelabri su Viale Regina Elena; nelle vie pedonali larghe del centro lanterne a braccio sui muri, una ogni dodici metri di fronte, al primo posto libero.
- `CaseViste`: l'epoca, il colore e l'unità dei lotti delle case che una foto smentisce. Una casa entra nell'elenco solo se una foto la mostra.

### Le saline (v0.11.0)

`SaltPans` legge le saline dai dati: sedici aree con il nome (`landuse=salt_pond`) e, dentro e intorno a Nubia, quasi centosessanta vasche mappate una per una; dove una vasca non ha il suo contorno, gli argini li mostra il rilievo a due metri, asciutti sopra l'acqua. Una colonna di salina è un **argine** (terra battuta con la sponda di tufo, un blocco sopra l'acqua) o sta in una **vasca**, e la vasca ha una delle fasi della salamoia: *fridda* grande sull'argilla, *ruffiana* e *caura* rosa, *casella* piccola con la salamoia lattiginosa o con la crosta di sale. La fase segue la grandezza, come le disponevano i salinari; quale vasca sia esattamente in quale fase è una nostra ipotesi. Il fondo è una mezza lastra sott'acqua (fango grigio, fango rosato, sale): l'acqua è alta 39 centimetri, com'è dal vero, e i fenicotteri ci stanno in piedi.

`SaltWorks` aggiunge ciò che i salinari ci hanno costruito:
- le **chiuse**: un canale largo un blocco attraverso l'argine, nel punto più stretto tra due vasche, con la `paratoia` in mezzo (132 nei dati di oggi);
- i **cumuli di sale** (`Cumulo`) sugli spiazzi accanto alle caselle bianche e ai mulini, mai su una strada né contro un edificio (`Built`), due su tre già sotto le tegole;
- i **mucchietti** in fila nelle caselle dove la raccolta è cominciata.

I **sette mulini** (`man_made=windmill`, `Mulino`) sono piante come quelle dei monumenti: il terrazzo quadrato di tufo alto un metro, la torre a tronco di cono, il cornicione, il tetto a punta, l'albero che la attraversa fino alla coda, e davanti il blocco `pale_mulino`, che il client disegna con la ruota di sei pale (`PaleMulinoRenderer`). La ruota gira secondo `Vento`: dipende solo dall'orologio del mondo, dal vento del giorno (`CityWeather`) e dalla pioggia, quindi è uguale per tutti. Il **Museo del Sale** (`MuseoSale`) ha una pianta sua, mulino compreso.

Per guardarle senza il gioco: `SaltPansTest` scrive `build/saline.csv`, e `python tools/citydata.py` le disegna.

### I biomi: il colore dell'acqua (v0.11.0)

`TrapaniBiomeSource` sceglie il bioma da `BiomeZones`, che guarda i dati e il terreno: `mare_basso` (turchese), `mare`, `mare_aperto`, `porto` (verde), `salina_fredda`, `salina_rosa`, `salina_bianca`, `erice` (più fresco); altrove resta `trapani`. Hanno la stessa aria e un'acqua diversa; li scrive `tools/gen_biomi.py`. In un mondo creato prima valgono per i chunk nuovi: quelli già generati tengono il bioma salvato dentro di loro.

### Il fondale (v0.11.0)

Le profondità sono quelle di EMODnet (`TerrainModel`); di cosa è fatto il fondo lo dice `SeaBed`: praterie di posidonia sulla sabbia da tre a trenta metri, con le loro radure, lastre di calcarenite vicino a riva, fango nel porto. Macchie larghe, uguali in ogni mondo.

### L'orizzonte lontano (v0.11.0)

`HorizonModel` legge `trapani_orizzonte.tphz`: quote e copertura del suolo in celle di cento metri per 73 × 56 km, dal Copernicus DEM GLO-30 (`tools/build_horizon.py`, vedi [CITY_DATA_SOURCES.md](CITY_DATA_SOURCES.md)). `Panorama` (puro) parte dal punto di vista e segue le direzioni verso l'esterno, anello dopo anello fino a 45 km, con la curva della Terra: tiene solo ciò che una cresta più vicina non nasconde, con la foschia nella trasparenza, le luci dei paesi e il cappello di nuvola su Erice. `FarBackdrop` (client) lo calcola su un altro thread quando il giocatore si sposta e lo disegna alla fine del cielo, dietro ai chunk veri (`SkyRendererMixin`). Se qualcosa fallisce si spegne e il cielo resta quello di Minecraft.

`PanoramaTest` disegna le stesse viste in `build/panorama/*.png`, senza il gioco.

**La città lontana (fase 33).** Dove finiscono i pezzi di mondo caricati cominciano le case di `Lontane`: per ogni edificio il rettangolo più stretto che lo contiene, diviso tra i suoi lotti (due file se è profondo), ognuno con la sua altezza, i suoi piani, il colore medio del suo intonaco e del suo tetto (`colori_lontani.json`, misurato da `tools/gen_colori_lontani.py`). Con loro le strade per le auto e i lastricati, viste dall'alto, e gli alberi della mappa. `Panorama` le mette tra gli anelli della terra, le più lontane prima: niente profondità, chi è più vicino copre. Fino a 420 metri si contano le finestre, fino a 1.300 i piani, fino a 9.000 le case; di notte una o due finestre accese per casa. Si usano la città e i riquadri della provincia già in memoria, senza caricarne altri. Si spegne con `performance.farHouses`.

**Le strade a piedi restano intere** (fase 33): dove un vicolo attraversa una via pedonale vince il lastricato di questa (`StreetLevels.precedence`); solo le strade più importanti la tagliano, e in fondo, dove la via pedonale finisce, cede lei.

**Dietro le mura sul mare** (fase 33) il laser del rilievo vede il muro e la spiaggia come una discesa sola: `Terrapieno` riempie le buche più strette di una strada.

### Monumenti fatti a mano (v0.11.0)

Con i pezzi su misura di `tools/gen_monumenti.py`, `tools/gen_palazzi.py` e `tools/gen_rua_nova.py` (finestre, archi e portoni che sono anche muro, con i giunti che continuano quelli dei blocchi intorno): `Stazione`, `PalazzoVisto` (Grand Hotel, Palazzo del Governo, Dogana, palazzo chiaro: una fronte dritta, gli assi e gli ordini in un elenco), `PalazzoLucatelli`, `Questura`, `StazioneMarittima`, `Garibaldi`, `Casina`, `Terminal`, `Vele`, `FontanaLucatelli`.

**Palazzo D'Alì, il municipio** (`PalazzoDAli`, fase 33). La facciata va di traverso alla griglia, un gradino ogni due blocchi: finestre e pilastri vanno a coppie, ogni coppia sul suo piano, e il centro (portone, balcone, scritta) su un piano solo largo cinque. La porta da cui si passa è tagliata dentro il portone: le celle del pezzo che si attraversano hanno la loro forma nel catalogo (`voids` in `tools/arredi_interni.py`), e `MonumentsTest` controlla che ci passi una persona.

**I palazzi di Via Garibaldi** (`PalazzoObliquo`: `PalazzoTrifore`, `PalazzoMilo`, `PalazzoMorana`). La via va due blocchi in lunghezza per ogni blocco di traverso, quindi la facciata è una scala di gradini larghi due: ogni apertura è larga un gradino, oppure quattro blocchi, due gradini portati sulla stessa linea (il portale). Dove la linea avanza di più di un blocco il muro gira l'angolo da solo. I fianchi dei pezzi sono muro anche loro, perché a ogni gradino se ne vede uno. Le sale del piano terra con uno scopo (`Sala`) e chi ci lavora (`Mobilia`) stanno nello stesso piano. `ArcoVescovado` è un ponte coperto: scrive solo i blocchi dal terzo in su, la via sotto resta della via.

**Le case viste** (`CaseViste`): quello che una fotografia mostra di una casa abitata, che resta una casa con le sue stanze: l'epoca della facciata, il colore lotto per lotto, i balconi della marina, la torretta sul tetto.

Più di sessanta luoghi hanno una pianta propria in `world/gen/monument` al posto della facciata generica: in città edifici (Cattedrale, Palazzo Senatorio, Torre dell'Orologio, Colombaia, le altre chiese, Poste, Palazzo D'Alì, Giudecca, Lazzaretto, voliere), aree (Fontana del Tritone, laghetto), punti (Fontana di Saturno, statua del Re), il teatro della Villa e i due bastioni delle Mura; a Erice i castelli, il Duomo con la sua torre, le chiese, le porte e le torri delle mura; alle saline i mulini, il museo e i cumuli; al porto le navi, i bacini galleggianti, le gru, i fanali, gli scivoli e i container (`Porto`).

- `Monument` è la base: il contorno, il livello unico del suolo (la via davanti alla porta, `level`), i pezzi comuni. `plan(x, z, colonna)` riempie una `Column` con gli stati dei blocchi scritti come testo, quindi senza il gioco; `CityChunkBuilder.monuments()` li trasforma in blocchi, ogni chunk la sua parte, e dà la loro block entity a campane e quadranti.
- `Front` misura una facciata in file di blocchi dalla fila di mezzo: le due metà escono sempre uguali, e ogni campata sta su un piano solo anche quando il muro taglia la griglia. `Frame` misura in metri il corpo della chiesa lungo il suo asse.
- `Church` e `Palazzo` raccolgono ciò che gli edifici hanno in comune (navate, volte, cupole con costoloni e lanterna, celle campanarie, portali; piani, stanze, finestre). Cupole e celle stanno dritte sulla griglia, così vengono intere.
- `covers(x, z)` dice quale suolo è del monumento, cortili compresi; quello che sporge sulla via (balconi, colonne) non taglia mai la casa accanto.
- `onCrag()`: il monumento segue la roccia su cui sta, non la strada davanti alla porta (i castelli di Erice, `Rocca`): ogni muro scende fino al terreno vero.
- `afloat()`: galleggia. Le altezze si contano dalla superficie del mare, e l'acqua sotto resta acqua (`Nave`, `BacinoGalleggiante`).
- `minor()`: uno dei tanti di un tipo (un busto, un cumulo, un container): l'autotest ne guarda uno solo.
- `entrance()` è la porta principale: l'importatore la dà al lotto dell'edificio, quindi quote, taxi e processioni arrivano davanti alla facciata. Gli edifici con più civici tengono anche le altre porte (`serviceDoors`).
- `VillaMargherita` descrive il giardino: aiuole e viali dai dati, i cancelli dove le vie tagliano la recinzione, palme, lampioni, panchine e busti; `VillaBirds` mette i pappagalli nelle voliere.
- Per guardarli senza il gioco: `.\gradlew.bat test --tests "*MonumentsTest"` scrive i blocchi in `build/monumenti`, poi `python tools/preview_monumenti.py <nome> [0-3]` li disegna in assonometria e `python tools/preview_monumenti.py <nome> fronte N|S|W|E` di fronte.

I quadranti (`QuadranteBlock`) sono pezzi di nove blocchi fatti in Blockbench; le lancette e la fase della Luna le disegna il client (`QuadranteRenderer`) con i calcoli di `QuadranteTime`.

**Il Palasport** (`Palasport`, v0.11.0): il PalaIlio di Antonio Rizzo, aperto nel 1991, sul suo contorno di 75 metri: il tamburo di cemento a vista con le due fasce a sbalzo, dodici piloni di cemento con le antenne d'acciaio bianco alte 27 metri e i tiranti, il cono verde con il lucernario, quattro ingressi sotto le pensiline, due torri di scale; dentro, otto gradoni in un'ellisse, 1.107 pezzi di seggiolini da due posti, il campo con i canestri. Le misure vengono da OSM e da tre fotografie di Wikimedia Commons (una di Lantus, CC BY-SA 3.0, due di pubblico dominio), guardate e mai copiate. Intorno, `Piazzali` dice quale terreno senza nome è asfalto e non prato.

**Edicole e chioschi** (`Chiosco`, v0.11.0): dove OSM ha un giornalaio senza casa, e il chiosco della granita sotto le Mura, il pezzo fatto in Blockbench con il banco verso la strada più vicina; chi ci lavora nel censimento sta dentro (`Kiosks`).

### Recinzioni (v0.11.0)

Le inferriate di OSM si disegnano in ogni colonna che la linea attraversa, così ognuna ha un lato in comune con la successiva, e ogni sbarra nasce già unita alle vicine, ai muri e alle case. Prima, nei tratti storti, restavano pali staccati.

### Panchine (v0.3.0)

Alle 74 panchine reali di OpenStreetMap (`amenity=bench`) il generatore mette la panchina della Villa, di ghisa verde e castagno; quella sulle Mura di Tramontana è di arenaria (`panchina_pietra`) e guarda il mare. La posizione esatta è calcolata da `Benches` (coperta da `BenchesTest`): mai dentro un edificio o sulla carreggiata, spostata al massimo di due blocchi se il punto OSM cade in un posto non adatto. I cittadini ci si siedono (vedi [NPC_SIMULATION.md](NPC_SIMULATION.md)).

### Il porto: pontili, banchine e barche (v0.11.0)

- **Pontili** (`HarbourWorks`): i moli di OSM (`man_made=pier`) dentro i porticcioli e davanti ai cantieri galleggiano: tavole larghe tre metri mezzo metro sopra l'acqua, pali ogni otto metri, una passerella fino alla banchina. I moli del porto peschereccio e della Colombaia restano in muratura. `HarbourWorksTest` ci cammina dalla banchina fino in fondo.
- **Banchine** (`CityChunkBuilder.quays`): l'orlo di pietra da taglio, una bitta ogni otto blocchi e qualche cima arrotolata, i copertoni e le scalette sulla faccia verso l'acqua; dove stanno i pescatori reti, nasse, cassette e àncore.
- **Barche** (`HarbourBoats`): i gozzi dipinti (`GozzoEntity`, quattro colori) lungo i pontili e i moli, uno ogni sei blocchi circa per lato, circa metà dei posti occupati, mai sopra una tavola o un palo. Sono barche vere, create con il chunk (`spawnOriginalMobs`): sono salvate con il mondo, si possono usare e non ricompaiono se il giocatore le porta via. Posti sempre uguali in ogni mondo; nessun posto calcolato da due chunk (`HarbourBoatsTest`).
- **Navi e macchine** (`gen/monument/Porto`): i posti sono quelli veri, le navi e i loro nomi sono nostri. Le navi stanno lungo gli assi dei blocchi, l'unico modo perché le linee vengano pulite. `PortoTest` controlla che ognuna galleggi in acqua libera, che al traghetto si salga a piedi dalla banchina, che gli scivoli arrivino all'acqua.

### Paline delle fermate (v0.3.0)

A ogni fermata reale (`highway=bus_stop`) c'è una palina (`palina_fermata`): il palo blu, il cartello sulle due facce, l'orario all'altezza degli occhi e, scritti dal gioco, i **numeri delle linee reali** che vi passano (le linee con una fermata entro 25 blocchi, in ordine numerico). Sta sul marciapiede accanto al punto OSM e mai dentro un edificio o sulla carreggiata (`BusStops`, coperto da `BusStopsTest`).

### Insegne, targhe, numeri, citofoni (rifatti nella v0.11.0)

`Insegne` è una classe pura che decide che cosa pende da ogni fronte, nelle celle davanti al muro che le facciate (`Facades`) lasciano libere:

| Che cosa | Dove | Quante |
|---|---|---|
| insegna del negozio (`insegna_luminosa`, `insegna_legno`) | sopra la vetrina o la porta, lunga quanto il tratto libero del fronte (al massimo nove blocchi), con il nome vero; tavola dipinta nel centro storico, cassonetto luminoso altrove | 634 su 717 negozi |
| insegna a bandiera | accanto alla porta: tabacchi, farmacia, gelateria, albergo e gli altri mestieri riconoscibili | 203 |
| targa della via | al primo piano degli angoli e agli estremi di ogni via | 6.775 |
| numero civico | accanto a ogni porta, i numeri veri dove OSM li ha | 25.360 |
| citofono | ai portoni con più famiglie | 7.164 |
| targa di monumento, targa d'ottone | luoghi con un nome nei dati, studi professionali | 50 |
| zerbino, palma in vaso | davanti alle porte, agli alberghi | |

Le scritte non sono cartelli di Minecraft: ogni pezzo tiene le sue righe in una block entity (`ScrittaEntity`) e il client le disegna con un carattere vero, grandi quanto entrano. `SignWords` accorcia e manda a capo i nomi. I cassonetti si accendono al tramonto e si spengono poco dopo la chiusura (`LotLife`, `TownLife`). Trentatré negozi restano senza insegna perché il loro fronte è tutto occupato. `StreetsTest` costruisce i chunk veri e conta che tutto sia al suo posto.

### Quello che sta per strada (`StreetThings`, v0.11.0)

Anche questa è una classe pura. Prima mette ciò che OpenStreetMap ha visto (289 oggetti: stop, precedenze, limiti, inizio dei centri abitati, pietre miliari, passaggi a livello, fontanelle, cassette per le lettere, cestini, rastrelliere, parchimetri, colonnine, bacheche, edicole votive…). Poi aggiunge ciò che segue da come sono fatte le strade:
- senso unico all'inizio di ogni via a senso unico, divieto d'accesso alla fine, solo dove un'altra strada permette di svoltarci;
- attraversamenti delle vie grandi lontani dai semafori, scuole, parcheggi, tornanti delle strade che salgono al monte;
- aree pedonali: il cartello e una fila di paletti che lascia passare le persone; lungo le vie pedonali larghe e agli angoli delle piazze le fioriere di tufo con gli oleandri, una ogni ventotto metri;
- un cestino accanto a una panchina su due e a una fermata su tre.

Ogni cartello sta sul marciapiede, alla destra di chi deve leggerlo, e lo guarda. Il generatore posa un pezzo intero o per niente, solo dove le sue celle sono libere e allo stesso livello. Dove stanno i cartelli che OSM non ha è una nostra ipotesi.

### Il Lungomare Dante Alighieri (`Lungomare`, v0.11.0)

OpenStreetMap disegna l'asse della strada e il muro di sostegno, non ciò che c'è in mezzo. Le foto sì: carreggiata larga con le auto in sosta, marciapiede di mattonelle rosso scuro, balaustra di pilastrini chiari con due tubi, e sotto il muro i massi o la spiaggia. La classe riconosce da sola i muri di questo tipo (un `retaining_wall` con il mare da un lato e una strada dall'altro per almeno il 60% della lunghezza: oggi uno, di 1.209 metri) e per ogni colonna dice se è balaustra, marciapiede o massi, e a che quota sta la strada accanto.
- L'importer dà alla strada la sua larghezza vera, dal muro meno il marciapiede: da 9,6 a 12,7 metri invece di 4,2 o 7,4.
- `StreetLevels` tiene marciapiede e balaustra alla quota della strada, e i massi almeno due blocchi più sotto.
- Dove il muro scende in acqua i massi gli stanno contro anche in mare; alcuni sono i cubi di cemento delle foto.
- I lampioni sono i pali d'acciaio della città nuova, sul lato delle case, come nelle foto.

`LungomareTest` percorre il muro: la balaustra è un pezzo solo senza buchi (1.646 blocchi), il marciapiede è in piano con la strada.

### Le spiagge (`Beaches`, `Lidi`, v0.11.0)

La mappa lascia una striscia tra il contorno di una spiaggia e il mare: `Beaches` la riempie di sabbia, porta la battigia a livello dell'acqua e fa scendere il fondo piano, un blocco alla volta. D'estate `Lidi` ci mette gli stabilimenti (vedi [EVENTS.md](EVENTS.md)); i cinque casotti che OSM ha sulla sabbia di San Giuliano sono la pianta `gen/monument/Lido`.

### Le Mura di Tramontana (v0.7.0, rifatte nella v0.11.0)

Una cinta muraria (`barrier=city_wall`) è un **bastione sul mare** quando, campionando ogni 4 blocchi, il mare è a meno di 40 blocchi su un lato per almeno il 60% della lunghezza e sull'altro al massimo per il 10% (`SeaWalls`, coperto da `SeaWallsTest`): oggi le Mura di Tramontana (tre tratti). Da quel lato c'è la riva, non la città.

`WallWalk` dà le quote del camminamento, che corre **in cima** alle mura: il modello del terreno vede solo il suolo intorno, quindi qui le altezze sono del codice, misurate sul laser del Ministero dell'Ambiente (dalla piazza del Mercato del Pesce a 4,1 m ai 6,5 lungo le mura, 8,1 al Bastione Conca; il muro tra i due bastioni da 8,7 a 10,4). Il terrapieno dietro quel muro è invece nel terreno (`build_terrain.py`, `RAMPARTS`). Il generatore, le quote delle strade e delle porte (`StreetLevels`) e chiunque posi qualcosa chiedono prima a lui. Da lì vengono:
- il muro di tufo dalla spiaggia al camminamento lastricato, con il parapetto e la sua copertina solo dove c'è il salto;
- le scale e le stradine di OSM che ci salgono, e le porte delle case della passeggiata alla sua quota;
- i varchi sotto il camminamento (Porta delle Botteghelle, Porta sul Mare), larghi tre blocchi;
- la spiaggia sotto, con scogli di calcarenite, sabbia e posidonia spiaggiata;
- i due bastioni (`Bastione`), piante come quelle dei monumenti.

`WallWalkTest` controlla le scale, i varchi, il salto verso la spiaggia e le porte delle case, e scrive la mappa in `build/mura.csv`.

### Erice (v0.11.0)

- **Le mura elimo-puniche** (`EriceWalls`, le cinte di OSM sopra i 400 m): cortine larghe poco più di due metri che seguono il pendio, alte sei blocchi sul terreno lungo l'asse; megaliti al piede, conci squadrati, pietrame in cima, il coronamento irregolare. Una postierla ogni sessanta metri circa, e un varco dove passa un sentiero. Torri (`TorreMura`) e porte (`PortaErice`) sono piante a parte.
- **Le case** (importatore, `CityBuilder`): due piani, raramente tre, sotto un tetto di coppi. I tetti (`CoppiBlock`) salgono mezzo blocco alla volta, alternando blocchi e mezze lastre, con i canali nel verso dell'acqua; su due tetti su tre un comignolo. I cortili hanno il muro di pietra, le porte i vasi di gerani.
- **Il Giardino del Balio**: aiuole con siepi, fiori e felci, gli alberi di montagna (pini, cedri, cipressi), busti e fontanella (`Memoria`, `FontanaOcchio`).
- **La nebbia** (`Nebbia`, pura): sulla cima, all'alba, due mattine su tre, fino alle nove e mezza; con la pioggia sempre. Il client la trasforma nella distanza a cui si vede (`Atmosphere`).

## La provincia (v0.11.0, fase 20 [PV-2, PV-3, PV-4, PV-44])

Fuori dalla regione della città il generatore lavora sui **riquadri**: `CityRepository.over(rettangolo)` dà la città se il chunk ci sta tutto, altrimenti il riquadro del suo centro (che ha 64 blocchi in più per lato); null è mare aperto, o le colline oltre il confine, che hanno solo la quota. Un riquadro si legge in 5-60 ms quando ci si arriva; gli ultimi nove restano in memoria (14-22 MB l'uno).

- **Quello che si calcola da un insieme di dati vive dentro di lui** (`Derivato`): semafori, spiagge, mura, livelli delle strade, grafo delle vie. Prima c'era un posto solo per tutta la mod.
- **Il terreno** (`TerrainModel`): celle di 4 m nella città, di 16 m nel resto; le due si incontrano in 128 blocchi senza gradini (al massimo 1,5 m in due, `RiquadriTest`). Sopra i 650 m le cime crescono un quarto del vero: Monte Sparagio (1.110 m) arriva a 800, sotto il tetto del mondo.
- **La campagna** (`Campagna`, blocchi in `Colture`, modelli in Blockbench da `tools/gen_colture.py`): vigneti a filari di tre blocchi nel verso del campo, uliveti ogni otto, frutteti ogni sei, zibibbo ad alberello a Pantelleria; dove la carta tace, per copertura del suolo, seminativi a parcelle (grano, sulla, meloni gialli, pomodori, maggese), pascoli, macchia (lentisco, timo, euforbia, palma nana, fichi d'India, agavi), boschi. Terra rossa sulla calcarenite, bruna sull'argilla. Le piante hanno quattro fasi e seguono i mesi (`ColturaBlock`, `Colture.month`).
- **Le case di campagna** (`CityChunkBuilder.rural`): serre a tunnel, ruderi, silos, case non finite; piscine, vasche (gebbie), laghi col livello pari da riva a riva (`Rurali`).
- **Che cosa è paese** (`Abitato`): la parte di suolo costruita negli ottanta metri attorno. Sopra il 17% marciapiedi e cordoli, sopra il 4,5% lampioni, sotto niente: ciglio d'erba e ghiaia.
- **Gli stili [PV-4]** (`Stili`, `comuni/stili.json`): ventuno stili con i muri vecchi e nuovi, lo zoccolo, quante case basse hanno i coppi; a Pantelleria i dammusi di pietra lavica con la volta bianca. Scelte di gioco, da controllare sulle foto.
- **Le chiese senza un disegno proprio** (`Prospetto`): portale di pietra con la cornice, paraste, marcapiano, finestra tonda, frontone con la croce; sulle più grandi il campanile con gli archi, la campana e la cupoletta di coppi o di maiolica.
- **Quello che sta nei campi** (`monument/Campestre`): pale eoliche di 62 blocchi al mozzo, tralicci, pali, pozzi, abbeveratoi, croci, dove li ha la carta.
- **I porti minori [PV-37]** (`Porti`, `provincia/porti.json`): dentro il raggio di un porto il suolo entro dieci blocchi dall'acqua è banchina, poi asfalto; cordolo, bitte, copertoni, reti con le stesse regole del porto di Trapani (`HarbourWorks.harbour` vale per tutti). Gli ormeggi seguono la linea della costa (la direzione viene dai dieci blocchi di riva da una parte e dall'altra): prima i pescherecci, poi i gozzi, mai uno sull'altro né dove attraccano gli aliscafi. Sotto i pescherecci c'è `ponte_nave`, un blocco che non si vede e su cui si cammina.
- **Foci e porti canale** (`importer/Foci`): l'acqua di un fiume che tocca il mare ed è alla sua quota (fino a 2,4 m) diventa mare; così il porto canale di Mazara è mare dentro la città.
- **Le porte dei paesi [PV-3]** (`StreetThings.gates`): dove una strada esce dai campi ed entra tra le case, il cartello col nome e gli abitanti e, poco dopo, il limite di 50.

## Strumenti di controllo

- **Le strade senza aprire il gioco** (v0.11.0): `CityPreviewTest` costruisce i chunk di un luogo con il generatore vero e ne scrive i blocchi in `build/anteprime-citta`; due strumenti li disegnano con i modelli, le texture e la luce del gioco.

  ```powershell
  $env:TRAPANI_ANTEPRIMA = "errante:560,-190,660,-100"
  .\gradlew.bat test --rerun --tests "*CityPreviewTest" -q
  python -P -E tools/preview_citta.py errante 0 - 16                          # dall'alto, da uno dei quattro lati
  python -P -E tools/preview_strada.py errante 570 66.7 -150 200 -14 notte    # dalla strada: x y z, direzione, inclinazione
  ```

  Mostrano forme, proporzioni, colori e luce dei blocchi; non cielo, acqua mossa, entità, ombre e prestazioni: quelli si vedono solo nel gioco.
- `reports/city-coverage-report.md`: copertura esatta, stime e lacune.
- `reports/city-map-overview.png`, `reports/city-map-centro.png`: mappe di controllo dal dataset.
- `/trapani audit`, `/trapani info`, `/trapani vai <monumento>`.
- Autotest `runAutotestCity`: verifica blocchi reali in gioco (strada all'arrivo, mare a nord della penisola, altezze dei monumenti) e salva screenshot.

## Quanto somiglia (v0.11.0, fase 14 [TF-1, TF-26])

`python tools/fedelta.py` (due minuti e mezzo) costruisce la città da **28 punti** in cui è stata scattata una fotografia libera di Wikimedia Commons (`data/trapani_mafia/viste/viste.json`: coordinate, direzione, indirizzo della pagina; nessuna foto entra nella mod) e la disegna da lì; confronta ogni monumento con il volo laser. Scrive `reports/fedelta/*.jpg` e `reports/fedelta-report.md`, con la versione della città (`Rifinitura.VERSIONE`). Nel gioco: `/trapani vai vista <punto>`, e l'autotest scatta gli stessi punti (`vista-<id>`). Il laser ha corretto il tamburo della Cattedrale, il Lazzaretto e l'ex San Domenico di Erice.

## Le rifiniture nei mondi già esistenti (v0.11.0, fase 14 [NC-7, NC-8, NC3-342, NC3-349])

Ogni chunk porta scritto con quale versione del generatore è nato, un segno per ogni sezione e l'elenco dei blocchi messi o tolti da qualcuno (`world/Rifinitura`). Con `gameplay.refreshOldCity` (spento di fabbrica) o con `/trapani rifinisci [raggio]` un chunk vecchio si rifà **solo dove è intatto**: dove una persona ha toccato, e in tutto l'edificio che ha toccato, resta com'è. Di quello che si toglie resta una copia in `<mondo>/trapani_mafia/rifiniture/`, e `/trapani rifinisci annulla <raggio>` la rimette. I file della mod si scrivono sempre a parte e poi si scambiano, con la copia di prima (`core/Scrittura`). Costo dei segni: 0,73 ms a chunk in centro.

## I muri di sbieco (v0.11.0, fase 14 [TF-6])

Un muro che corre di traverso sale la griglia a scatti; in ogni tacca `CityChunkBuilder.cunei()` mette un cuneo (`CuneoBlock`: venti materiali, quindici forme, specchiato o no) dello stesso intonaco del muro che ha dietro, fino alla linea vera della facciata: 29.899 cunei su 5.600 fronti, continui da un pezzo all'altro (`CuneiTest`). In un vicolo largo meno di quattro blocchi si riempie solo sopra la testa di chi passa, e mai davanti a una porta. Chi mette sedie, mastelli e bancarelle lungo un muro chiede prima a `Cunei.qui` e sta un passo più in fuori.

Dalla fase 32-bis il client disegna questi muri sulla loro linea vera, senza scalini, dove `graphics.trueWalls` lo dice (di fabbrica un tratto del Corso): [STRADE_VERE.md](STRADE_VERE.md). Nelle case della prova hanno il cuneo anche il primo e l'ultimo scalino di ogni facciata.

## I portali dei palazzi (v0.11.0, fase 14 [TF-8])

Tre portali a facce libere (`tools/gen_portali.py`), appoggiati sul muro **all'angolo vero della facciata** (`Fronts.Front.piano`, `CityChunkBuilder.portali`): quello barocco di Palazzo Fardella Fontana, con le colonne, il mascherone in chiave e lo scudo vuoto; quello di gusto catalano di Palazzo Riccio di San Gioacchino, con i conci a ventaglio; i due archi di Palazzo Staiti, che ora è un palazzo solo da un capo all'altro. Le schede del Comune e delle guide dicono lo stile; i dettagli sono nostri. Il blocco (`PortaleBlock`) è sospeso sopra la porta, non ferma nessuno e tiene scritto dove posa e di quanti gradi è girato.

## Le porte, una per una (v0.11.0, fase 14 [NC-9, NC-10])

`AccessibilitaTest` parte dalle vie e cammina, un gradino alla volta, fino a ogni porta: case, chiese, monumenti, fermate, luoghi della Memoria. `TRAPANI_PORTE=tutte` fa tutta la città (quattro minuti), `TRAPANI_PORTE=provincia` le piazze dei comuni, `TRAPANI_PORTE=intera` tutta la provincia. L'esito è in `reports/accessibilita`. `tools/gen_porte.py` ne fa i dati (`city/porte.json`): una porta che dava su un cortile chiuso passa sul lato della via della stessa casa; se un lato così non c'è, è murata e non ci abita nessuno; chi ci abitava già entra dalla porta nuova. I cancelli dei muri e delle recinzioni, le sbarre dei parcheggi e gli ingressi segnati sulla mappa sono in `city/cancelli.json` (`tools/gen_cancelli.py`).

## Sotto le case (v0.11.0, fase 14)

Le vie che passano sotto le case hanno la volta di tufo o di pietra d'Erice, e il pavimento segue la via: scende e sale come fuori, con il mezzo gradino o lo scalino dove serve (`passo`, `gradino`), non alla quota della casa sopra.

## Le stagioni (v0.11.0, fase 14 [TF-13, TF-25])

`world/Stagioni` (puro) dice per ogni giorno quanto è verde l'erba, quali foglie si vedono al posto di altre e di che tinta è il cielo. L'erba è verde da novembre ad aprile e paglia d'estate; le eritrine sono potate da dicembre a febbraio, in fiore da marzo a luglio; gli agrumi hanno le arance d'inverno, la zagara ad aprile e maggio, i frutti verdi d'estate; l'oleandro fiorisce da maggio. **Nel mondo non si scrive niente**: è chi gioca che vede un'altra foglia e un altro colore (`StagioniClient`), e quando il colore cambia la terra si ridisegna poche colonne alla volta, solo dove c'è erba o un albero. Con il maestrale il cielo è più limpido. Anteprime: `preview_strada.py … mese=2`.

## I nomi delle vasche (v0.11.0, fase 14 [TF-22])

La fridda, il vasu cultivu, la ruffiana, la càura, la casedda: chi apre una paratoia legge tra quali vasche sta e quanto è salata l'acqua, in gradi Baumé. I nomi e il loro ordine sono quelli delle saline trapanesi; quale vasca sia quale segue dalla grandezza, e solo un salinaro può dirlo per certo.

## I camposanti (25 dicembre 2026, fase 19 [UL-32])

`Camposanto` fa il piano di ogni area `CEMETERY` dei dati (32 nella provincia), una volta sola, su una griglia: che cosa è ogni colonna e da che parte guarda.

1. **Il cancello**: dove una strada della mappa attraversa il perimetro, o vicino a un cancello della mappa, o nel tratto dritto più vicino a una strada per le auto. Tre blocchi di apertura, due pilastri, due ante.
2. **Le mura** sul perimetro, tre blocchi e la copertina; non dove la mappa ha già un muro o una fila di loculi.
3. **I viali**: dal cancello in dentro, largo tre, con i cipressi ai lati, e un altro che lo taglia a metà.
4. **I muri di loculi** lungo l'interno delle mura, dodici blocchi e un varco di due; **le cappelle** lungo il viale, dove la mappa ne ha meno di quattordici.
5. **Le tombe** in file, campi di quattordici con il sentiero, la lapide in fondo e la lastra rivolta a chi arriva dal cancello; un campo su sei è solo prato, un posto su dodici è libero.

Gli edifici che la mappa disegna lì dentro (più di mille) diventano `SEPOLTURA` quando i dati si leggono (`CityDataIO.sepolture`): file di loculi quelli lunghi e stretti, cappelle i piccoli, colombari i grandi. Non hanno porte di casa, stanze, abitanti né citofoni; la chiesa del cimitero, se ha un nome, resta chiesa. Pezzi: `tools/gen_camposanto.py`. Prove: `CamposantoTest` (ognuno ha il cancello, da lì si cammina quasi dappertutto, niente sta su un edificio della mappa).

## I capannoni (25 dicembre 2026, fase 19 [UL-30])

Un capannone di più di 180 metri quadri è fatto in uno di tre modi (`Facades.capannone`): **prefabbricato** (lastre di cemento tra pilastri ogni sei blocchi, fascia colorata, finestre a nastro, portellone a sezioni con gli oblò), **lamiera** (zoccolo di cemento, finestre di ferro in alto, portone che scorre sulla rotaia), **officina** (pilastri di mattoni, intonaco che cade, finestre di ferro alte due blocchi, serranda): quest'ultima per i bassi e piccoli. Il portone prende la larghezza che il muro gli lascia, da quattro blocchi in giù. Sui tetti piani grandi le file di lucernari; al posto delle ante, nelle aree industriali, i cancelli scorrono (`cancello_scorrevole`, `binario_cancello`). I piazzali (`piazzale`): asfalto o cemento attorno agli edifici, ognuno il suo, con le pezze; più lontano ghiaia, terra ed erbacce a macchie. Pezzi: `tools/gen_capannoni.py`.

## Limiti attuali

Un edificio su quattro ha l'altezza dedotta dai vicini; exclave rurale del comune non generata. Sono nostre ipotesi, da verificare sul posto: i confini delle zone e delle epoche, quale facciata ha quale casa (la grammatica dice com'è fatto un quartiere, non com'è quel civico), la pianta e gli arredi di ogni interno (nessun dato dice com'è dentro una casa), dove sono i circoli, la redazione e lo sportello antiracket, la fase di ogni vasca delle saline, le chiuse e i cumuli, le navi in porto, i cartelli stradali che la mappa non ha, le fioriere, la forma e i colori dei lidi. Le altezze di San Giovanni e della Torretta Pepoli a Erice vengono da fotografie e non tornano con la carta: da misurare.

## I profili dei quartieri (v0.11.0, fase 19 [UL-37])

Sopra le epoche della fase 14, `world/gen/ProfiliQuartiere` (puro) legge `data/trapani_mafia/quartieri/profili.json`: quattro quartieri con i confini in blocchi disegnati sulle vie dei dati, i tratti e la loro quota, una storia breve in italiano e in inglese, la fonte (Wikimedia Commons per il confronto con le foto). Sono scelte di architettura e di urbanistica, non giudizi su chi ci abita.

- **Cappuccinelli** (portici, 0,6): `Facades.portico()` mette sul fronte col portone dei blocchi `COUNCIL` da tre piani in su i pilastri `pilastro_portico` (base, fusto, capitello che arriva alla soletta) ogni tre colonne contando dalla porta, mai accanto a essa, e la soletta del primo piano sopra tutto il portico.
- **Fontanelle Sud** (verande, 0,35): `Facades.verandas()` chiude un balcone da un capo all'altro con `veranda_bassa` (pannello e vetro) e `veranda_alta` (vetro e copertura), unite come le ringhiere (`est`, `ovest` dove il balcone finisce).
- **Casa Santa** (balconi continui, 0,85): i balconi lunghi su ogni piano, non solo sul fronte principale.
- **Villa Rosina** (non finito, 0,25): `ProfiliQuartiere.unfinished` (usato da `CityChunkBuilder`) dà a una casa su quattro, dei villaggi e del dopoguerra, l'ultimo piano in mattoni forati e i ferri d'attesa sulla terrazza; altrove resta una casa di villaggio su nove.

Prove: `QuartieriArchitetturaTest` (profili letti e plausibili, ogni quartiere con le case della sua epoca, i portici e le verande sui fronti disegnati e sui blocchi veri, un quarto delle case di Villa Rosina in attesa del piano). Pezzi: `tools/gen_quartieri.py` nel MCP di Blockbench. Anteprima: `tools/preview_quartieri.py` (la camera cerca da sola il fronte con più pezzi).

## Gli scivoli degli attraversamenti (v0.11.0, fase 19 [UL-39])

`CityChunkBuilder.ramps()`, dopo i gradini e prima della vernice delle strisce: per ogni attraversamento di `signals/Crossings`, ai due capi delle strisce (lungo la via entro la loro metà lunghezza, di traverso dal bordo della carreggiata a un blocco e mezzo dentro il marciapiede) il cordolo diventa `pavimento_tattile` basso come la carreggiata (`StradaBlock.LOW`) e il marciapiede dietro `pavimento_tattile` intero: la pavimentazione gialla a rilievi del pericolo, quattro per quattro su un blocco (`gen_materiali_textures.pavimento_tattile`). Anteprima: `tools/preview_scivoli.py`.

## Il percorso senza gradini (v0.11.0, fase 19 [UL-39])

`route/StreetGraph.stepFree` è la rete di chi cammina senza le scale (`RoadKind.STEPS`) e con i tratti che salgono più dell'8 per cento chiusi nei due sensi; `route/PercorsoAccessibile` (puro) misura la pendenza sul terreno su almeno otto metri (`slope`, `steep`), conta i tratti di scale di un percorso (`steps`), trova il tratto più ripido lungo le vie (`steepest`, senza i pezzi dalla porta alla via e fino al primo incrocio) e confronta il percorso solito con quello senza gradini (`compare`). Nel telefono il quarto pulsante della Mappa, con la carrozzina, accende e spegne il percorso senza gradini del navigatore (`Navigator.stepFree`). Prove: `PercorsoAccessibileTest` (dove il percorso solito fa le scale ce n'è un altro senza, mai più ripido dell'8 per cento; nella città piana quasi uguale).

## Le strade senza dossi finti (v0.11.0, fase 19)

Il rilievo è giusto al centimetro, ma un blocco è un metro: dove una via piana sta a mezza altezza tra due blocchi, pochi centimetri di rumore la facevano salire e riscendere in qualche passo. `Livellamento` legge la quota di ogni via metro per metro lungo l'asse, unisce le vie dove si incontrano e riporta al livello dei vicini i tratti corti (fino a 34 metri di rete) più alti, o più bassi, di tutto quello che hanno intorno. Chi continua a salire è una salita vera e resta com'è; così i rialzi di più di un metro e un terzo. Di due carreggiate affiancate che si toccano la seconda prende il livello della prima, se il terreno non dice che c'è davvero un gradino. Vale nella città, non sulla montagna né nelle frazioni.

Misura (`DossiTest`): i dossi e le cunette entro 25 metri passano da 806 a 48, i cambi di livello da 3.468 a 2.347; le due carreggiate di via Ammiraglio Staiti sono in piano in 228 sezioni su 228; nessuna via si allontana di due metri dal suo terreno. Un secondo di calcolo, una volta.

## Cave e ferrovia (25 dicembre 2026, fase 20 [PV-23, PV-8])

**Le cave** (`world/gen/Cave`, `provincia/cave.json`). Ventisette aree `landuse=quarry` di OpenStreetMap, con il loro nome quando c'è. Dentro il perimetro il terreno scende a gradoni alti sei blocchi, su quadri di dodici, con le rampe che portano dal piazzale al fondo; le pareti sono di calcare chiaro o di marmo, secondo la cava. Sul fondo massi, un cartello, un serbatoio, il generatore. Il gancio è in `StreetLevels`, così strade e case intorno restano dov'erano. Quali siano di marmo e quali lavorino ancora, dove la mappa non lo dice, è una scelta del gioco.

**La ferrovia via Milo** (`LineaMilo`, `provincia/ferrovia_milo.json`, `tools/gen_ferrovia_milo.py`). I tratti `railway=construction` non entrano nei riquadri di dati, quindi stanno in un file a parte. Il generatore mette la massicciata di pietrisco (`pietrisco`), le opere (`opere`: archi dove il binario è alto, portale e canna dove è basso, muri di sostegno in mezzo) e le stazioni. Il binario si disegna con facce libere (`BinariRenderer`), perché corre di traverso ai blocchi.

**La versione della città** (`Rifinitura.VERSIONE`) è salita a 3: in un mondo già fatto le cose nuove arrivano solo rigenerando.
