# Fonti dei dati geografici

## OpenStreetMap (usato)

- **Fonte**: estratto Geofabrik `europe/italy/isole-latest.osm.pbf` (Sicilia e Sardegna), scaricato il 2026-12-13, timestamp di replica `2026-12-12T21:21:21Z`, MD5 verificato con il file `.md5` pubblicato da Geofabrik.
- **Licenza**: © OpenStreetMap contributors, **ODbL 1.0**. Il file prodotto `trapani_city.tpcd` è un *Derivative Database*: è distribuito sotto ODbL con attribuzione (README, NOTICE, report, mappe di controllo e messaggi in gioco riportano «© OpenStreetMap contributors»). Il codice dell'importer permette di rigenerarlo dai dati originali.
- **Perché non Overpass**: durante lo sviluppo l'istanza principale `overpass-api.de` ha risposto con un blocco permanente per l'IP della rete di sviluppo; le istanze alternative provate erano fuori servizio. Geofabrik è comunque più riproducibile (estratto datato con checksum).

### Rigenerare i dati

```powershell
# 1. scarica l'estratto (circa 217 MB) nella cartella city-data/osm (esclusa da git)
curl.exe -L -o city-data/osm/isole-latest.osm.pbf https://download.geofabrik.de/europe/italy/isole-latest.osm.pbf
# 2. importa
.\gradlew.bat importCity
```

L'importer (`src/importer`) legge il PBF con un decoder protobuf scritto apposta (nessuna dipendenza), raccoglie il riquadro 37.78–38.12 N / 12.36–13.02 E, ricostruisce confine comunale, costa, edifici, strade, aree, mura e POI, scrive `trapani_city.tpcd` e rigenera `reports/city-coverage-report.md`, `reports/city-map-overview.png`, `reports/city-map-centro.png`. Dalla v0.2.0 importa anche i **semafori** (`highway=traffic_signals`: 29 nel riquadro, 16 nel comune) e gli **attraversamenti pedonali** (`highway=crossing`: 251 nel riquadro), aggiunti in fondo all'elenco dei POI perché gli indici degli altri luoghi restino quelli dei dati precedenti (salvataggi, censimento). Dalla v0.3.0 importa anche le **linee degli autobus** (relazioni `route=bus`: 6 linee, 54 fermate nel riquadro) con le fermate nell'ordine della relazione; il formato dei dati passa alla versione 3, e i file della versione 2 restano leggibili (senza linee). Sempre nella v0.3.0 arrivano i **mulini a vento** (`man_made=windmill`, 7) e le **panchine** (`amenity=bench`, 74), anche loro in fondo all'elenco dei POI. Dalla v0.6.0 anche i **quartieri, le borgate e i paesi** (nodi `place=suburb|quarter|neighbourhood|hamlet|village|town|city` con un nome, 44 nel riquadro), per il comando `/trapani vai quartiere` e per l'HUD del luogo.

Diagnostica: `.\gradlew.bat probeOsm -PprobeArgs="relation=39404 name=gennaio"` mostra come è stata raccolta una relazione o un nome. Per vedere **tutto** ciò che OSM ha in un riquadro di blocchi, con tutti i tag (così sono state trovate le gru, i carroponti, i fanali e i bacini del porto), gli argomenti hanno la virgola e vanno passati con la variabile d'ambiente:

```powershell
$env:ORG_GRADLE_PROJECT_probeArgs = "area=-1800,200,1000,1300 keys=man_made,leisure,seamark:type"
.\gradlew.bat probeOsm -q
```

## Le altezze vere e le case che OSM non ha (v0.11.0)

OSM dà l'altezza o i piani di pochissimi edifici e non ha mai disegnato gran parte di Casa Santa, Paceco, Valderice e delle borgate. Tre fonti riempiono i vuoti; i file scaricati stanno in `city-data`, fuori dalla mod e da git.

| Fonte | Cosa dà | Licenza | Dove |
|---|---|---|---|
| **MASE**, Piano Straordinario di Telerilevamento: LiDAR a 2 m, prima eco (DSM) e terreno (DTM), voli 2008-2013 | l'altezza di ogni tetto nella fascia costiera e in tutta Trapani; verso l'interno i riquadri sono vuoti | CC BY 4.0 (note legali del Geoportale Nazionale: tutti i dati tranne le ortofoto) | `lidar-mase` |
| **Regione Siciliana, SITR**: Carta Tecnica Numerica 1:2000, unità volumetriche con la quota del terreno e della gronda | 32.409 volumi a Casa Santa, Erice, Paceco, Valderice, Nubia: proprio dove manca il laser. Non ha il foglio di Trapani | CC BY 4.0 | `sitr-2000` |
| **Microsoft**, Global ML Building Footprints, riquadro 122010203 (immagini 2016-2023) | le impronte delle case che non sono né in OSM né nella carta; nessuna altezza | CDLA-Permissive-2.0 | `microsoft-edifici` |

Le licenze sono compatibili con l'ODbL del file derivato, ma chiedono l'attribuzione (`NOTICE`). I numeri civici del SITR **non** sono usati: la loro scheda dichiara due licenze diverse (CC BY-SA 3.0 e CC BY 4.0).

```powershell
python -P -E tools/scarica_altezze.py conta      # cosa c'è, senza scaricare niente
python -P -E tools/scarica_altezze.py laser      # e poi: carta, impronte
python -P -E tools/build_altezze.py              # le due griglie delle altezze, city-data/altezze/altezze.tpah
.\gradlew.bat importCity                         # usa altezze, carta e impronte se ci sono
```

Come l'importer le usa:
- **Case nuove** (`MapHouses`): le unità della carta che non toccano un edificio OSM, unite alla casa accanto quando sono troppo piccole per stare da sole; poi le impronte di Microsoft dove ancora non c'è niente. Mai sopra una strada, in acqua, in un cimitero, né dove il laser non vede una casa. Il riferimento di una casa della carta è `10^15` più il suo codice, quello di un'impronta `2·10^15` più il suo: OSM non arriva a quei numeri.
- **Altezze** (`HouseMeasures`): per ogni lotto la quota tipica del tetto dentro l'impronta ristretta, dal laser o, dove manca, dalla carta; dove mancano tutti e due, dalle case vicine della stessa zona. Dalla forma delle quote vengono i tetti a falde e i cortili (celle basse dentro un isolato).
- **Piani**: dall'altezza, secondo l'epoca (`Storeys`). Il confronto sulle case che hanno sia i piani in OSM sia il laser: tre piani antichi 13,1 m, quattro 16,8; cinque moderni 17,8, sette 25,5.
- **Epoche** (`Zones`): i quartieri disegnati a mano dalle vie. I confini delle zone sono una nostra lettura, da verificare.
- **Porte** (`OpenDoors`) sul lato aperto, mai sullo spigolo di uno scalino; **fronti** quasi in asse raddrizzati (`StraightFronts`).

Controlli fatti sui dati: laser e carta, su 1.978 unità che hanno tutti e due, hanno una correlazione di 0,977 e una differenza mediana di 15 cm (entro un metro il 79%, entro due il 93%); raddrizzando i fronti le strade invase dalle case non aumentano (da 4.638 a 4.607 metri di asse stradale su 446.000: sono le vie che passano davvero sotto le case, o disegnate in OSM sopra un edificio).

Limiti: il laser è del 2008-2013, quindi le case più recenti hanno un'altezza stimata o quella di prima; le impronte di Microsoft hanno angoli arrotondati; 7.267 edifici hanno un'altezza dedotta dai vicini, segnata come stimata nei dati.

Dopo ogni importazione il file nuovo si confronta con il vecchio campo per campo: devono cambiare solo gli edifici voluti, perché residenti, case e salvataggi dei mondi usano gli indici dei dati. Con questa versione gli indici degli edifici di OSM restano gli stessi e le case nuove sono in coda.

## Le linee degli autobus (v0.11.0)

- **Fonte**: le pagine delle linee pubblicate dall'azienda dei trasporti di Trapani, [atmtrapani.it](https://www.atmtrapani.it/it/page/linee-invernali), lette il 16 dicembre 2026: per ogni linea l'elenco delle vie e le partenze dal capolinea (inverno 2026-27, estate 2026, festivi). Sono fatti (percorsi e orari), riscritti in `city-data/atm/linee.json` con i nomi delle vie della mappa; non si copiano testi, mappe, marchi o livree.
- **Rigenerare**: `.\gradlew.bat importBus` legge quel file e la città, trova la strada lungo le vie nell'ordine dato (`StreetRoute.drive`: carreggiate e sensi unici) e scrive `data/trapani_mafia/autobus/linee.json`, che è derivato anche da OpenStreetMap (ODbL). Le fermate sono quelle di OSM dove ci sono, altrimenti una poco dopo ogni svolta.
- Due linee saltano qualche via che sulla mappa non si collega: la 31N (Via Marsala) e la 31R (Strada Cusenza, Via Marsala).

## Cosa viene importato

| Elemento OSM | Uso |
|---|---|
| `boundary=administrative` + `admin_level=8` + `name=Trapani` (relazione 39404) | confine comunale: la parte urbana e gli isolotti vengono generati, l'exclave rurale a sud-est è dichiarata e non generata |
| `natural=coastline` | maschera terra/mare (classificazione per lato della linea di costa) |
| `building=*` (way e multipoligoni) | edifici, suddivisi in lotti |
| `height`, `building:levels`, `roof:shape` | altezze e tetti (se assenti: stima documentata) |
| `highway=*`, `railway=rail`, `man_made=pier/breakwater` | strade, binari, moli, frangiflutti |
| `landuse`, `leisure`, `natural`, `amenity=parking`, `place=square`, aree pedonali | superfici (parchi, spiagge, saline, piazze, parcheggi…) |
| `barrier=city_wall/wall/fence/hedge`, `historic=city_walls` | mura (es. Mura di Tramontana), muri, recinzioni |
| `amenity`, `shop`, `tourism`, `historic`, `office`, `craft`, `leisure` | punti d'interesse: luoghi di lavoro e negozi dei cittadini |
| `addr:street`, `addr:housenumber` | numeri civici reali (sostituiscono quelli sintetici dove presenti) |
| `name`, `alt_name` | nomi di vie e monumenti (es. «Via Trenta Gennaio» / «Via XXX Gennaio») |
| `traffic_sign`, `highway=stop/give_way/milestone`, `railway=level_crossing`, `barrier=bollard/block`, `amenity=drinking_water/waste_basket/post_box/bicycle_parking/recycling/charging_station/vending_machine`, `man_made=water_tap`, `emergency=phone/defibrillator`, `historic=wayside_shrine`, `tourism=information`, `leisure=playground` | oggetti di strada (`CityFeatures.Fixture`, formato 6, v0.11.0): 289 nel riquadro, con una nota dove serve (la velocità del limite, il nome del paese, i chilometri, «acqua a giorni alterni») |
| `barrier=retaining_wall` lungo una strada sul mare | la larghezza vera del Lungomare Dante Alighieri (`Lungomare.widened`): qui la larghezza non viene dai tag della strada |
| due `oneway` con lo stesso nome, parallele | la larghezza vera delle carreggiate dei viali (`Viali.widened`, 38 strade): lo spazio tra i due assi meno lo spartitraffico |

I lampioni non si possono prendere da qui: in tutto il riquadro OSM ha un solo `highway=street_lamp`.

**Formati**: il 5 ha aggiunto altezze ed epoche, il 6 gli oggetti di strada. Dopo l'importazione del 15 dicembre con il lungomare sono cambiate quattro strade (la larghezza) e nient'altro; con i viali altre trentotto; con la stazione e i palazzi nove edifici (il contorno vero e la porta).

**Le foto** di Wikimedia Commons si trovano per posizione (`list=geosearch`) e si guardano soltanto: misure, colori, quali lampioni e quali alberi. Non entrano nella mod, e nessun file della mod ne deriva.

## Quote, fondali e orizzonte (v0.11.0)

I file scaricati stanno in `city-data/dem`, fuori dalla mod; nel jar vanno solo i due file derivati.

| File nella mod | Da dove viene | Licenza | Come si rifà |
|---|---|---|---|
| `trapani_terrain.tpth` (2,8 MB): quote e fondali della regione della città, celle di 4 m, al quarto di metro | Regione Siciliana, SITR, MDT 2013 (LiDAR, 2 m); INGV, TINITALY 1.1 (10 m) dove il SITR non ha dati; EMODnet Bathymetry DTM 2024 per il mare; MASE, LiDAR a 2 m, solo per il terrapieno dietro le Mura di Tramontana (303 celle), che il modello della Regione aveva lisciato | CC BY 4.0 (TINITALY, EMODnet, MASE); per l'MDT 2013 **da confermare con il SITR prima di un rilascio che contenga il file** | `python -P -E tools/build_terrain.py` |
| `trapani_orizzonte.tphz` (109 KB): quota e copertura del suolo fino a 45 km, celle di 100 m, al metro | Copernicus DEM GLO-30 (30 m); dentro la regione la copertura viene dalle aree di OSM | licenza Copernicus, con l'avviso riportato in `NOTICE`; ODbL per la parte di OSM | `python -P -E tools/build_horizon.py` |

Il radar del Copernicus DEM arrotonda le cime tra i dirupi: Monte Cofano ci risulta 574 m, e lo strumento lo riporta alla quota rilevata di 659.

## La funivia (v0.11.0)

- **OpenStreetMap**, dall'estratto locale (`.\gradlew.bat probeOsm -PprobeArgs="area=2500,-3500,7500,200 keys=aerialway points=yes"`): la linea `aerialway=gondola` (way 933137166, «Funivia Trapani Erice», 8 posti, 10 minuti) con i suoi diciassette piloni e le due stazioni. © OpenStreetMap contributors, ODbL.
- **Sito della funivia** (funiviaerice.it, pagine Orari e Tariffe, lette il 19 dicembre 2026): orari 2026 per stagione e giorno, tariffe (la ordinaria 9 € e 15 €, i residenti in provincia 4 € e 6,50), la riapertura del 17 dicembre 2026 dopo la sostituzione della fune. Solo fatti, nessun testo copiato.
- **Wikipedia**, voce «Funivia Trapani-Erice»: la storia (la prima funivia degli anni Cinquanta, la nuova del 2005), 42 cabine, 3.016,9 m di linea, 663 m di dislivello, 5 m/s. Il gioco ne ha 47 per tenerle a 140 m l'una dall'altra.
- Il colore delle cabine e l'aspetto delle due stazioni non sono stati verificati: sono disegnati come le funivie di quegli anni, senza marchi.

## La provincia (v0.11.0, fase 20)

| File nella mod | Da dove viene | Licenza | Come si rifà |
|---|---|---|---|
| `comuni/provincia.json`: confini dei 25 comuni, 2.140 km di strade come rete, ferrovia, stazioni, località, terra oltre il confine | OpenStreetMap, lo stesso estratto delle isole | ODbL 1.0 | `./gradlew importProvincia` |
| `comuni/<id>.json`: un profilo per comune | abitanti e superfici dalle tabelle [tuttitalia.it](https://www.tuttitalia.it/sicilia/provincia-di-trapani/54-comuni/popolazione/) su stime ISTAT al 1° gennaio 2026, codici da [comuni-italiani.it](https://www.comuni-italiani.it/081/index.html), il resto dagli studi in `docs/studi` | testi e scelte del progetto | `python -P -E tools/gen_comuni.py` |
| `comuni/pendolari.json`: chi va da un comune all'altro per studio e lavoro | ISTAT, [matrice del pendolarismo del censimento 2011](https://www.istat.it/storage/cartografia/matrici_pendolarismo/matrici_pendolarismo_2011.zip) (36 MB, in `city-data/istat`) | CC BY 4.0 ([note legali](https://www.istat.it/note-legali/)) | `python -I tools/gen_pendolari.py` |
| `comuni/corriere.json`: linee, orari e prezzi delle corriere | inventati, con i minuti calcolati sulla rete di OpenStreetMap | testi e scelte del progetto | `python -P -E tools/gen_orari_corriere.py` e `./gradlew importBus` |

## Tutta la provincia a scala 1:1 (v0.11.0, fase 20 [PV-2])

La provincia fuori dalla regione della città sta in **70 riquadri** di 8.192 blocchi (`data/trapani_mafia/provincia/r_<colonna>_<riga>.tpcd`, 29 MB): lo stesso formato e lo stesso importer della città, quindi lo stesso generatore. In tutto 352.285 edifici, 51.327 tratti di strada, 99.154 aree, 11.719 luoghi.

| Fonte | Cosa dà | Licenza | Dove |
|---|---|---|---|
| **OpenStreetMap**, estratto isole | strade, coste, case, aree, nomi, torrenti | ODbL 1.0 | `osm` |
| **Regione Siciliana, SITR**, Carta Tecnica 1:2000 (CART 2000) | 343.033 unità volumetriche: le case dei centri con la quota della gronda (118.718 case in più di OSM) | CC BY 4.0, scritto sulla [pagina di scarico](https://www.sitr.regione.sicilia.it/download/download-carta-tecnica-2000/) | `sitr-2000/riquadri` |
| **Regione Siciliana, SITR**, CTR 1:10.000 edizione 2012-13 in shapefile | la campagna: 44.083 vigneti, 16.152 uliveti, 20.939 frutteti, 2.000 boschi, 100.414 case rurali con il loro tipo, 5.495 serre, 11.285 ruderi, 23.421 muri a secco, corsi d'acqua, vasche, piscine, alberi isolati, 286 pale eoliche, tralicci, pozzi, 7.022 toponimi | CC BY 4.0, scritto sulla [pagina di scarico](https://www.sitr.regione.sicilia.it/download/download-carta-tecnica-regionale-10000/ata1213-shape/) | `ctr-10000` |
| **Microsoft**, Global ML Building Footprints, quattro riquadri | le case nate dopo la carta (17.879) | CDLA-Permissive-2.0 | `microsoft-edifici` |
| **ESA WorldCover** 10 m 2021 v200 | che cosa copre il suolo dove la carta tace: seminativi, pascoli, macchia, boschi | CC BY 4.0 | `worldcover` |
| **INGV, TINITALY 1.1** e **EMODnet DTM 2024** | quote a 10 m e fondali, su celle di 16 blocchi | CC BY 4.0 | `dem` |

```powershell
python -X utf8 -P -E tools/scarica_volumi_provincia.py     # la carta 1:2000, riquadro per riquadro (tre domande alla volta)
python -X utf8 -P -E tools/prepara_campagna.py             # la CTR 1:10.000 dagli archivi B, C, D, E, G, L di city-data/ctr-10000
python -X utf8 -P -E tools/build_rilievo_provincia.py      # rilievo.tpth e rilievo_pantelleria.tpth
python -X utf8 -P -E tools/build_suolo.py                  # suolo.tpls e suolo_pantelleria.tpls
.\gradlew.bat importRiquadri                                # tutti i riquadri, 72 secondi (TRAPANI_FILI: quanti insieme); -Priquadri="-1_2,3_2" per alcuni
```

`tools/shapefile.py` legge gli shapefile dentro gli zip senza scompattarli. `TRAPANI_MAPPE=1` disegna la pianta di ogni riquadro in `build/anteprime-provincia/mappe`.

## Dove una fotografia sa più della mappa

`city/ritocchi.json` (`Ritocchi`, fase 33) corregge la mappa quando si legge, senza toccare i dati importati: un parapetto più basso di un muro (si cita il suo numero di OSM), un pavimento che nessuno ha disegnato, un albero che ha un nome. Ogni voce dice da quale fotografia libera di Wikimedia Commons viene. Quello che la mappa ha già resta al suo posto negli elenchi; quello che si aggiunge va in fondo.

## Fonti consultate ma non usate

- **SITR del Comune di Trapani** (WebGIS: ortofoto, CTR, PRG): consultabile, ma le condizioni di riuso dei singoli livelli non sono state verificate. Nessun dato di questi livelli è incluso.
- **Servizi geografici della Provincia**: non usati per lo stesso motivo.
- **Numeri civici del SITR** (29.133): scaricati ma non usati, perché la scheda riporta due licenze diverse. Da chiarire con il SITR.
