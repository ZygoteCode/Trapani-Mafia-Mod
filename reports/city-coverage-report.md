# Report di copertura geografica — Trapani

> Generato automaticamente da `./gradlew importCity` (it.trapanimafia.importer.CityImporter). Non modificare a mano: rigenerare dopo ogni aggiornamento dei dati.

## Fonte e licenza

- Estratto: `isole-latest.osm.pbf` (Geofabrik, regione italy/isole)
- Timestamp di replica OSM: `2026-12-12T21:21:21Z`
- Licenza dei dati: © OpenStreetMap contributors, Open Database License 1.0 (ODbL). Il file `trapani_city.tpcd` è un database derivato e resta sotto ODbL.
- File prodotto: `data/trapani_mafia/city/trapani_city.tpcd`, 1,791,235 byte (gzip)

## Sistema di coordinate

- Sorgente WGS84 (EPSG:4326) → UTM 33N (EPSG:32633), scala 1 m = 1 blocco
- Origine blocco (0,0) = E 281700, N 4210700; X cresce verso est, Z verso sud
- L'origine corrisponde a lat 38.017720, lon 12.513183
- Strade a Y=64, superficie del mare a Y=62 (terreno pianeggiante: nessun modello altimetrico importato)

## Confine comunale e regione generata

- Confine del Comune di Trapani (relazione OSM admin_level=8): 7 anelli, 180.46 km², catene non chiuse: 0
- Riquadro del comune in blocchi: x [-6479, 24948], z [-3037, 20400]
- Parti del territorio comunale generate: 35.54 km² su 180.46 km²
  - anello 0: x [-2141, -1405], z [328, 1376], 0.06 km² — generato
  - anello 1: x [-2236, -2132], z [477, 543], 0.01 km² — generato
  - anello 2: x [-1380, -1204], z [458, 514], 0.00 km² — generato
  - anello 3: x [-2292, -2267], z [418, 446], 0.00 km² — generato
  - anello 4: x [-6479, -6451], z [-3037, -3009], 0.00 km² — generato
  - anello 5: x [-1903, 10879], z [-1779, 6186], 35.47 km² — generato
  - anello 6: x [7518, 24948], z [6268, 20400], 144.92 km² — NON generato (territorio rurale distante, fuori dalla regione)
- Regione generata (comune + 800 m di margine): x [-7279, 11679], z [-3837, 6986] = 19.0 × 10.8 km
- Gli elementi fuori dal confine comunale (es. Erice, Paceco, Misiliscemi) sono generati come contesto e marcati `fuori comune`: non sono conteggiati come copertura di Trapani.
- Terraferma: 127.13 km² · mare: 78.09 km² (segmenti di costa: 6,966; componenti mare 1, terra 10, contese 1)

## Edifici

- Importati: **26,156** (nel comune: 2,319; centro storico: 393)
- Superficie coperta: 2.12 km²
- Relazioni multipoligono edificio: 88 (con anelli incompleti: 0)
- Scartati: geometria incompleta/minuscola 10; fuori regione 9,360
- Il limite del centro storico deriva da: geometria OSM di Via XXX Gennaio (32 nodi)
- Origine dell'altezza:
  - stimata: 7,067 (27.0%)
  - valore dedicato (monumento): 15 (0.1%)
  - stimata: 5,745 (22.0%)
  - stimata: 13,312 (50.9%)
  - tag height: 2 (0.0%)
  - tag building:levels: 15 (0.1%)
- Con numero civico OSM: 16 da tag dell'edificio + 82 lotti da nodi indirizzo (nodi indirizzo totali: 343)
- Lotti (unità con fronte su strada): **36,531** da 2,500 edifici suddivisi; numeri civici **sintetici**: 30,431 (ordinati lungo l'asse della via, dispari/pari per lato — NON sono indirizzi reali)

| Tipo | Numero |
|---|---:|
| APARTMENTS | 219 |
| CATHEDRAL | 2 |
| CHAPEL | 3 |
| CHURCH | 63 |
| CIVIC | 1 |
| FORTIFICATION | 1 |
| GARAGE | 3 |
| GENERIC | 4,854 |
| GREENHOUSE | 2 |
| HOSPITAL | 1 |
| HOTEL | 6 |
| HOUSE | 13 |
| INDUSTRIAL | 22 |
| KIOSK | 1 |
| MONASTERY | 2 |
| OFFICE | 3 |
| PUBLIC | 3 |
| RESIDENTIAL | 8 |
| RETAIL | 10 |
| ROOF | 50 |
| RUINS | 13 |
| SCHOOL | 9 |
| SERVICE | 5 |
| SPORTS | 3 |
| STADIUM | 1 |
| TERRACE | 1 |
| TOWER | 1 |
| TRAIN_STATION | 1 |
| TRANSPORTATION | 1 |
| UNIVERSITY | 3 |
| WAREHOUSE | 1 |

## Monumenti riconosciuti

- CHIESA_SANT_AGOSTINO ← way/105519298 "Museo diocesano Chiesa di Sant'Agostino"
- CATTEDRALE_SAN_LORENZO ← way/105137673 "Cattedrale di San Lorenzo"
- CHIESA_COLLEGIO_GESUITI ← way/105139132 "Chiesa del Collegio, ex Collegio dei Gesuiti"
- CHIESA_SAN_DOMENICO ← way/721771359 "Ex chiesa di San Domenico"
- LAZZARETTO ← way/105354565 "Lazzaretto"
- CHIESA_SAN_DOMENICO ← way/105950813 "San Domenico"
- MERCATO_PESCE ← way/105951262 "Palazzo del Mercato del Pesce"
- CHIESA_PURGATORIO ← way/128961992 "Chiesa delle Anime del Purgatorio"
- SANTUARIO_ANNUNZIATA ← way/105440790 "Santuario dell'Annunziata"
- PALAZZO_GIUDECCA ← way/153216231 "Palazzo della Giudecca"
- TORRE_DI_LIGNY ← way/560977864 "Museo di Preistoria e del Mare - Torre di Ligny"
- CHIESA_SAN_FRANCESCO ← way/1317845308 "Chiesa San Francesco d'Assisi"
- TORRE_OROLOGIO ← way/153219925 "Torre dell'Orologio"
- PALAZZO_SENATORIO ← way/153219933 "Palazzo Senatorio"
- COLOMBAIA ← relation/1541399 "Castello della Colombaia"

Monumenti attesi ma non trovati nei poligoni degli edifici: nessuno

## Strade e percorsi

- Tratti importati: **4,914** (nel comune: 2,205); scartati per geometria: 15
- Vie con nome distinte: **1,404**

| Classe | Tratti | Lunghezza (km) |
|---|---:|---:|
| BREAKWATER | 12 | 1.9 |
| CYCLEWAY | 3 | 4.0 |
| FOOTWAY | 211 | 12.5 |
| LIVING_STREET | 2 | 0.2 |
| MOTORWAY | 54 | 35.4 |
| PATH | 139 | 37.6 |
| PEDESTRIAN | 188 | 8.6 |
| PIER | 34 | 2.2 |
| PRIMARY | 78 | 20.9 |
| RAIL | 39 | 13.9 |
| RESIDENTIAL | 2,349 | 348.8 |
| SECONDARY | 280 | 88.3 |
| SERVICE | 595 | 68.5 |
| STEPS | 108 | 2.3 |
| TERTIARY | 292 | 89.7 |
| TRACK | 297 | 117.0 |
| UNCLASSIFIED | 233 | 97.4 |

## Aree

| Tipo | Numero |
|---|---:|
| BARE_ROCK | 3 |
| BEACH | 5 |
| BREAKWATER | 1 |
| BROWNFIELD | 4 |
| CEMETERY | 4 |
| COMMERCIAL | 11 |
| FARMLAND | 82 |
| FOREST | 37 |
| GARDEN | 91 |
| GRASS | 95 |
| INDUSTRIAL | 24 |
| MEADOW | 39 |
| MILITARY | 10 |
| ORCHARD | 112 |
| PARK | 28 |
| PARKING | 129 |
| PEDESTRIAN | 96 |
| PIER | 4 |
| PITCH | 109 |
| PLAYGROUND | 10 |
| RAILWAY | 3 |
| RESIDENTIAL | 72 |
| RETAIL | 22 |
| SALT_POND | 178 |
| SCRUB | 35 |
| VINEYARD | 11 |
| WATER | 38 |
| WETLAND | 6 |

## Mura e recinzioni

| Tipo | Numero |
|---|---:|
| CITY_WALL | 17 |
| FENCE | 68 |
| HEDGE | 58 |
| RETAINING_WALL | 92 |
| WALL | 890 |

## Punti d'interesse

- Totale: **1,709** (nel comune: 1,138)

- Linee degli autobus (relazioni `route=bus`): **6**, con 54 fermate in ordine

- Alberi (`natural=tree` e un albero ogni 7 m dei 110 filari `natural=tree_row`): **1,213**, con la specie quando OSM la dà

| Linea | Nome | Fermate nella regione |
|---|---|---:|
| – | 23 | 4 |
| – | 23 | 17 |
| – | 21 | 5 |
| – | 2 | 10 |
| – | 10 | 15 |
| – | 22 | 3 |

| Tipo | Numero |
|---|---:|
| AMENITY_OTHER | 2 |
| ATM | 7 |
| ATTRACTION | 1 |
| BAKERY | 17 |
| BANK | 22 |
| BAR | 26 |
| BEACH_RESORT | 1 |
| BEAUTY | 8 |
| BENCH | 74 |
| BICYCLE | 2 |
| BOOKS | 8 |
| BUS_STATION | 2 |
| BUS_STOP | 87 |
| BUTCHER | 11 |
| CAFE | 73 |
| CAR_DEALER | 3 |
| CAR_REPAIR | 4 |
| CINEMA | 4 |
| CLINIC | 5 |
| CLOTHES | 44 |
| CONVENIENCE | 25 |
| COURTHOUSE | 1 |
| CRAFT | 16 |
| CROSSING | 251 |
| DELI | 8 |
| DOCTORS | 1 |
| ELECTRONICS | 3 |
| FAST_FOOD | 32 |
| FERRY_TERMINAL | 5 |
| FIRE_STATION | 3 |
| FISHMONGER | 9 |
| FLORIST | 2 |
| FOUNTAIN | 7 |
| FUEL | 32 |
| FURNITURE | 5 |
| GIFT | 12 |
| GREENGROCER | 11 |
| GUEST_HOUSE | 33 |
| GYM | 37 |
| HAIRDRESSER | 5 |
| HARDWARE | 9 |
| HISTORIC | 31 |
| HOSPITAL | 1 |
| HOTEL | 30 |
| ICE_CREAM | 14 |
| JEWELRY | 14 |
| KINDERGARTEN | 5 |
| LAUNDRY | 1 |
| LIBRARY | 10 |
| MARINA | 3 |
| MARKETPLACE | 3 |
| MEMORIAL | 20 |
| MONUMENT | 8 |
| MUSEUM | 13 |
| NEWSAGENT | 5 |
| OFFICE | 34 |
| OPTICIAN | 9 |
| PASTRY | 10 |
| PHARMACY | 34 |
| PLACE_OF_WORSHIP | 66 |
| POLICE | 14 |
| POST_OFFICE | 17 |
| PRISON | 1 |
| PUB | 2 |
| QUARTIERE | 44 |
| RESTAURANT | 144 |
| SCHOOL | 21 |
| SHOES | 6 |
| SHOP_OTHER | 81 |
| SPORTS_CENTRE | 16 |
| STADIUM | 3 |
| SUPERMARKET | 42 |
| THEATRE | 2 |
| TOBACCO | 25 |
| TOURISM_OTHER | 1 |
| TOWNHALL | 6 |
| TRAFFIC_SIGNALS | 29 |
| TRAIN_STATION | 2 |
| TRAVEL_AGENCY | 3 |
| UNIVERSITY | 3 |
| VIEWPOINT | 17 |
| WINDMILL | 7 |
| WINE | 4 |

## Lacune note (non dichiarare copertura completa)

- **Altimetria**: nessun DEM importato; il territorio è generato pianeggiante. Monte Erice (fuori comune) non è modellato.
- **Altezze**: gli edifici senza tag `height`/`building:levels` usano stime per tipo, superficie e quartiere (vedi tabella sopra).
- **Interni**: generati proceduralmente; non riproducono gli interni reali delle abitazioni private.
- **building:part** e forme dei tetti dettagliate non sono importate; i monumenti riconosciuti usano architetture procedurali dedicate.
- **Completezza OSM**: la copertura degli edifici dipende dalla mappatura OSM; zone poco mappate restano vuote.
- **Cartografia comunale (SITR)**: consultabile ma non redistribuita: le condizioni d'uso dei livelli non sono state verificate.

## Avvisi dell'importazione

- 1 componenti terra/mare con indizi contrastanti (classificate a maggioranza).

## Appendice — vie con nome (lunghezza importata)

| Via | m |
|---|---:|
| Arco dei Pescatori | 8 |
| Autostrada Alcamo-Trapani | 17523 |
| Caposcale - Chiesa S.Maddalena | 1170 |
| Collegamento Sentiero Casazza Alto e Basso | 240 |
| Corso Italia | 406 |
| Corso Piersanti Mattarella | 1755 |
| Corso Vittorio Emanuele | 638 |
| Corte F | 125 |
| Corte G | 99 |
| Cortile Adamo | 42 |
| Cortile Adragna | 74 |
| Cortile Bellina | 19 |
| Cortile Borduela | 23 |
| Cortile Carlo Giuseppe Cicala | 57 |
| Cortile Carmelo Trasselli | 24 |
| Cortile Casa Santa | 35 |
| Cortile Dessiè | 41 |
| Cortile Fondaco | 21 |
| Cortile Francesco Bica | 37 |
| Cortile Francesco Fontana | 15 |
| Cortile Gallo | 18 |
| Cortile Gatto | 15 |
| Cortile Lago Cepeo | 59 |
| Cortile Lago Ciminino | 38 |
| Cortile Le Zefiro | 29 |
| Cortile Milo | 12 |
| Cortile Mioporo | 97 |
| Cortile Mulino | 23 |
| Cortile Padre Vincenzo | 49 |
| Cortile Ripa | 13 |
| Cortile San Domenico | 9 |
| Cortile San Teodoro | 19 |
| Cortile Serraglio Sant'Anna | 35 |
| Cortile Settimo | 23 |
| Cortile Tobia | 27 |
| Cortile dei Mugnai | 37 |
| Cortile della Neve | 31 |
| Cortile della Vechia Chiesa | 182 |
| Diramazione per Birgi | 13322 |
| Disa2 | 85 |
| Gradinata Antonio Pizzuto | 26 |
| Largo San Giacomo | 36 |
| Litoranea Dante Alighieri | 1006 |
| Lungomare Dante Alighieri | 2776 |
| Muro del Vikingo | 140 |
| Passo Castel di Terra | 84 |
| Passo Spugna | 21 |
| Piazza Generale Scio | 258 |
| Piazza Matrice | 207 |
| Piazza Ventuno Aprile | 88 |
| Piazza Vittime della Motonave Maria Stella | 189 |
| Piazza Vittorio Emanuele | 203 |
| Piazzetta Saturno | 17 |
| Ponte Verderame | 62 |
| Salita San Domenico | 48 |
| Scorciatoia S.Matteo | 264 |
| Scorciatoia Strada Sant'Anna | 178 |
| Scorrimento Villa Rosina | 2965 |
| Sentiero Bosco Sacro | 95 |
| Sentiero Casazza Alto | 823 |
| Sentiero DISA | 159 |
| Sentiero ERICA | 430 |
| Sentiero Ermione | 839 |
| Sentiero MIRTO | 314 |
| Sentiero Ponte di Legno | 171 |
| Sentiero RUTA | 205 |
| Sentiero Spagnolo | 729 |
| Sentiero TIMO | 351 |
| Sentiero di Venere | 458 |
| Sentiero fuori mura puniche | 563 |
| Str. Piatta | 463 |
| Strada Baglio | 234 |
| Strada Cusenza | 1618 |
| Strada Emilio Rocche | 543 |
| Strada Immacolatella | 3231 |
| Strada Isolotto | 1686 |
| Strada Marausa | 2226 |
| Strada Marsala | 896 |
| Strada Mazara-Erice | 1257 |
| Strada Mokarta | 641 |
| Strada Monaco | 400 |
| Strada Paceco | 1302 |
| Strada Palermo Milo | 1629 |
| Strada Palermo Milo / Via Gaspare Fodale | 1707 |
| Strada Palermo Napola | 1927 |
| Strada Provinciale 20 Trapani - Bonagia - Valderice | 2220 |
| Strada Provinciale 21 Trapani - Ragattisi - Marsala | 1133 |
| Strada Provinciale 29 Trapani - Salemi | 6455 |
| Strada Provinciale 3 Ericina | 6594 |
| Strada Provinciale 31 Trapani - Martogna - Erice | 9245 |
| Strada Provinciale 34 Valderice - Chiesanuova - Viale - Napola | 3171 |
| Strada Provinciale 52 Milo - Ponte Menta - Buseto Palizzolo - Celso | 5215 |
| Strada Provinciale 7 del Sapone | 8651 |
| Strada Provinciale 8 Paceco-Castelvetrano | 2781 |
| Strada Provinciale 83 Circonvallazione di Trapani | 1244 |
| Strada Provinciale Tangi-Napola | 3825 |
| Strada Provinciale Trapani-Viale-Crocci | 2638 |
| Strada Regionale 1 Immacolatella - Erice | 5683 |
| Strada Regionale 10 agricola Portaspra | 751 |
| Strada Regionale 19 Trapani - Mazara del Vallo | 1202 |
| Strada Regionale 20 Marracco - Gencheria - Sapone | 2386 |
| Strada Regionale 21 Napola - Dattilo | 1342 |
| Strada Regionale 25 agricola Rumena | 1746 |
| Strada Regionale 27 di Carrubazza | 501 |
| Strada Salinagrande | 1813 |
| Strada Scularici | 1631 |
| Strada Serro | 5412 |
| Strada Solfarello | 1455 |
| Strada Soria | 2129 |
| Strada di Bonifica 31 n. 3 Margherita - Contrada Sapone | 2242 |
| Strada di Bonifica 32 Baronazzo - Margherita | 1857 |
| Strada statale Settentrionale Sicula | 3871 |
| Strada statale di Castellammare del Golfo | 3370 |
| Variante Sentiero Spagnolo | 599 |
| Venula Diodoro Siculo | 21 |
| Venula Eliano | 31 |
| Venula Pausania | 10 |
| Venula Polibio | 26 |
| Venula Simone Criniti | 31 |
| Venula Strabone | 19 |
| Venula Tucidide | 33 |
| Venula Vitruvio | 32 |
| Via 6 Aprile 1943 | 74 |
| Via 68 | 93 |
| Via 9 Aprile 1944 | 134 |
| Via Abate Perna | 255 |
| Via Abruzzo | 250 |
| Via Acanto | 318 |
| Via Aceste | 124 |
| Via Acqua Bona | 731 |
| Via Agrigento | 245 |
| Via Alba | 437 |
| Via Albertina Degli Abbati | 191 |
| Via Alberto Adragna | 221 |
| Via Alberto Angelo | 327 |
| Via Alberto Banco | 136 |
| Via Alberto Favara | 147 |
| Via Alberto Mario | 323 |
| Via Alberto Tipa | 100 |
| Via Alberto Tobia | 62 |
| Via Alberto Verdinois | 293 |
| Via Alcamo | 512 |
| Via Alcantara | 173 |
| Via Alceo | 110 |
| Via Alessandro De Santis | 1058 |
| Via Alessandro Manzoni | 1298 |
| Via Alessandro Volta | 823 |
| Via Alexander Nelson | 54 |
| Via Alexandros Panagulis | 168 |
| Via Alfonso Augello | 157 |
| Via Alfonso La Commare | 136 |
| Via Alicia | 173 |
| Via Alogna | 59 |
| Via Alunzio | 180 |
| Via Ammiraglio Luigi Rizzo | 185 |
| Via Ammiraglio Staiti | 1273 |
| Via Amodeo | 44 |
| Via Anapo | 230 |
| Via Anassimandro | 92 |
| Via Anassimene | 143 |
| Via Anchise | 76 |
| Via Andrea Gigante | 243 |
| Via Andrea Maltese | 84 |
| Via Andrea Poma | 91 |
| Via Andrea Savalli | 73 |
| Via Andrea Tosto De Caro | 469 |
| Via Andromaca | 566 |
| Via Angelo Aiuto | 369 |
| Via Angelo Fanara | 586 |
| Via Angelo Pagoto | 303 |
| Via Angioni | 26 |
| Via Anita Garibaldi | 2239 |
| Via Annibale Scudaniglio | 232 |
| Via Antigone | 129 |
| Via Antonello Gagini | 160 |
| Via Antonello da Messina | 275 |
| Via Antonino Bonfiglio | 138 |
| Via Antonino Carollo | 345 |
| Via Antonino Cipollina | 176 |
| Via Antonino Curatolo | 20 |
| Via Antonino De Stefano | 268 |
| Via Antonino Di Grazia | 80 |
| Via Antonino Frazzitta | 89 |
| Via Antonino Scontrino | 250 |
| Via Antonino Scuderi | 1398 |
| Via Antonino Tranchida | 373 |
| Via Antonino Turretta | 55 |
| Via Antonino Valenti | 541 |
| Via Antonio Accardi | 292 |
| Via Antonio Amaro | 94 |
| Via Antonio Ardito | 62 |
| Via Antonio Ballo | 1001 |
| Via Antonio Ciminello | 114 |
| Via Antonio Cordici | 58 |
| Via Antonio Crispo | 411 |
| Via Antonio D'Aneu | 620 |
| Via Antonio Esposito | 231 |
| Via Antonio Fogazzaro | 179 |
| Via Antonio Franco | 603 |
| Via Antonio Montinari | 106 |
| Via Antonio Palma | 125 |
| Via Antonio Roasi | 101 |
| Via Antonio Rosmini | 88 |
| Via Antonio Salinas | 48 |
| Via Antonio Scontrino | 86 |
| Via Aperta | 128 |
| Via Apolline | 174 |
| Via Aragonesi | 33 |
| Via Archi | 738 |
| Via Archimede | 399 |
| Via Arciprete Augugliaro | 25 |
| Via Arco dell'Orologio | 17 |
| Via Argenteria | 2245 |
| Via Argentieri | 44 |
| Via Argentina | 42 |
| Via Ariosto | 914 |
| Via Aristofane | 145 |
| Via Atene | 81 |
| Via Ateneo | 43 |
| Via Attilio Amodeo | 306 |
| Via Aurora | 379 |
| Via Avellino | 529 |
| Via Avellone | 75 |
| Via Avvocato Giuseppe Palmeri | 473 |
| Via Avvocato Salvatore Bologna | 57 |
| Via Bach | 199 |
| Via Badalucco | 536 |
| Via Badia Grande | 77 |
| Via Badia Nuova | 89 |
| Via Badiella | 95 |
| Via Baglio Canta | 776 |
| Via Baglio Quartana | 1157 |
| Via Baglio Torrente | 187 |
| Via Baglio Vecchio | 217 |
| Via Baldassare Migliorini | 112 |
| Via Baldassare Sardo | 372 |
| Via Baldassarre Pisciotta | 380 |
| Via Baracche | 110 |
| Via Barcellona | 202 |
| Via Bari | 140 |
| Via Barone Sieri Pepoli | 130 |
| Via Bartolomeo Augugliaro | 207 |
| Via Bartolomeo Maria Apì | 42 |
| Via Basiricò | 69 |
| Via Bastianni | 134 |
| Via Bastioni | 183 |
| Via Battipaglia | 269 |
| Via Beato Angelico | 317 |
| Via Beatrice | 43 |
| Via Beethoven | 209 |
| Via Begonia | 492 |
| Via Belice | 257 |
| Via Belvedere | 60 |
| Via Benedetto Amodei | 79 |
| Via Benedetto Aniello Cafiero | 156 |
| Via Benedetto Valenza | 377 |
| Via Beppe Alfano | 249 |
| Via Bergamo | 149 |
| Via Biella | 67 |
| Via Bileti Santoro | 272 |
| Via Biscottai | 164 |
| Via Blandano | 436 |
| Via Bologna | 108 |
| Via Bonaiuto | 56 |
| Via Bonaventura Provenzani | 35 |
| Via Borea | 39 |
| Via Botteghelle | 135 |
| Via Brasile | 238 |
| Via Brescia | 138 |
| Via Bruca | 40 |
| Via Bruno Salvatore | 499 |
| Via Burgarella | 77 |
| Via Buscaino | 29 |
| Via Buseto | 153 |
| Via Cagliari | 277 |
| Via Calabria | 419 |
| Via Calatafimi | 584 |
| Via Calcara | 606 |
| Via Calliope | 331 |
| Via Calvano | 104 |
| Via Camilla | 625 |
| Via Campania | 316 |
| Via Campo Mokarta | 82 |
| Via Campo Sportivo | 821 |
| Via Campobasso | 132 |
| Via Campobello | 173 |
| Via Canale Scalabrino | 1063 |
| Via Cancelleria | 73 |
| Via Canonico Antonino Amico | 57 |
| Via Canonico Fortunato Mondello | 100 |
| Via Canonico Vito Pappalardo | 196 |
| Via Capitano Antonio Rizzo | 48 |
| Via Capitano Francesco Paolo Sieli | 84 |
| Via Capitano Giuseppe Verri | 217 |
| Via Capitano Maltese | 75 |
| Via Capitano Michele Fodale | 119 |
| Via Capitano Nicolò Giurlanda | 182 |
| Via Capitano Salvatore Bruno | 152 |
| Via Capitano Salvatore Poma | 190 |
| Via Capitano Sergio Fontana | 125 |
| Via Capitano Tilotta | 318 |
| Via Cappuccinelli | 692 |
| Via Cappuccini | 89 |
| Via Caprera | 319 |
| Via Capri | 46 |
| Via Capua | 214 |
| Via Cariddi | 322 |
| Via Carlo Guida | 25 |
| Via Carlo Levi | 39 |
| Via Carlo Maria Galizia | 270 |
| Via Carlo Messina | 564 |
| Via Carolina | 242 |
| Via Carrara | 366 |
| Via Carreca | 100 |
| Via Carrosio | 77 |
| Via Cartagine | 14 |
| Via Casa Bianca | 135 |
| Via Case Martinez | 56 |
| Via Case popolari | 378 |
| Via Caserta | 503 |
| Via Cassandra | 118 |
| Via Cassaretto | 303 |
| Via Cassino | 114 |
| Via Cassio | 71 |
| Via Castellamare | 220 |
| Via Castelvetrano | 825 |
| Via Castore e Polluce | 564 |
| Via Catania | 196 |
| Via Catito | 111 |
| Via Catullo | 85 |
| Via Catulo Lutazio | 376 |
| Via Cavaliere (prolungamento) | 348 |
| Via Cavarretta | 78 |
| Via Cavour | 272 |
| Via Cefalù | 142 |
| Via Cesare Battisti | 97 |
| Via Cetino | 37 |
| Via Chiaramonte | 269 |
| Via Chiusa | 1085 |
| Via Chopin | 94 |
| Via Ciccolo Rinaldi | 85 |
| Via Cicerone | 62 |
| Via Cielo d'Alcamo | 69 |
| Via Cile | 198 |
| Via Cipponeri | 237 |
| Via Circe | 397 |
| Via Circonvallazione Est | 203 |
| Via Ciro Sugameli | 153 |
| Via Citrolo | 3395 |
| Via Ciullo d'Alcamo | 556 |
| Via Civitanova | 80 |
| Via Claudio Monteverdi | 272 |
| Via Clio | 398 |
| Via Cofano | 605 |
| Via Colonna | 42 |
| Via Colonnello Romey | 306 |
| Via Concordia | 712 |
| Via Conte Agostino Sieri Pepoli | 1040 |
| Via Conte Hernandez | 68 |
| Via Convento San Francesco di Paola | 865 |
| Via Convento San Francesco di Paola / Via Giuseppe La Russa | 98 |
| Via Convento San Francesco di Paola / Via San Francesco di Paola | 489 |
| Via Convento San Francesco di Paola / Via Toscana | 127 |
| Via Coppola | 174 |
| Via Corallai | 161 |
| Via Corallaro | 1314 |
| Via Corleone | 87 |
| Via Cortese Cascio | 100 |
| Via Cortigliazzo | 39 |
| Via Cortina | 99 |
| Via Cosenza | 867 |
| Via Cosimo Pepe | 60 |
| Via Cristoforo Butera | 25 |
| Via Cristoforo Colombo | 269 |
| Via Cristoforo La Porta | 143 |
| Via Crocevie | 70 |
| Via Crocifissello | 535 |
| Via Crocifisso di San Cataldo | 68 |
| Via Cucuzzella | 45 |
| Via Custonaci | 418 |
| Via Dalia | 240 |
| Via Dalmazia | 117 |
| Via Dante | 467 |
| Via Dante Alighieri | 349 |
| Via Del Monte | 230 |
| Via Didone | 904 |
| Via Diodoro Siculo | 152 |
| Via Domenico Agosta | 130 |
| Via Domenico Aula | 155 |
| Via Domenico Cortopassi | 214 |
| Via Domenico La Bruna | 134 |
| Via Domenico Piacentino | 64 |
| Via Domenico Ricci | 55 |
| Via Don Giovanni Verducci | 162 |
| Via Don Matteo | 51 |
| Via Don Pino Puglisi | 197 |
| Via Donna Vannella | 197 |
| Via Dottor Francesco Cusenza | 177 |
| Via Dottor Francesco Vultaggio | 86 |
| Via Drago di Ferro | 571 |
| Via Duca d'Aosta | 307 |
| Via Due Giugno | 335 |
| Via Due Palme | 34 |
| Via Duride | 76 |
| Via Eden | 46 |
| Via Edmondo De Amicis | 37 |
| Via Edoardo Caracciolo | 474 |
| Via Edoardo Detti | 295 |
| Via Egadi | 1608 |
| Via Eleodoro Lombardi | 40 |
| Via Elettra | 332 |
| Via Elio Vittorini | 337 |
| Via Elsa Morante | 46 |
| Via Emanuela | 892 |
| Via Emilia | 565 |
| Via Emily Dickinson | 121 |
| Via Empedocle d'Agrigento | 64 |
| Via Endertà | 105 |
| Via Enea | 1532 |
| Via Enna | 221 |
| Via Ennio | 257 |
| Via Ennio Brignone | 165 |
| Via Enrico Caruso | 301 |
| Via Enrico Petrella | 367 |
| Via Enrico Toti | 2020 |
| Via Eraclea | 268 |
| Via Erice | 2322 |
| Via Erodoto | 230 |
| Via Esiodo | 18 |
| Via Etna | 112 |
| Via Ettore Grippa | 45 |
| Via Ettore Maiorana | 647 |
| Via Eurialo | 124 |
| Via Euripide | 370 |
| Via Europa | 827 |
| Via Euterpe | 176 |
| Via Evangelista Di Blasi | 168 |
| Via Ezio Pappalardo | 38 |
| Via Falcone e Borsellino | 219 |
| Via Fasci Siciliani | 175 |
| Via Favignana | 175 |
| Via Federico De Roberto | 461 |
| Via Federico II Stupor Mundi | 1105 |
| Via Federico Siracusa | 193 |
| Via Fedra | 709 |
| Via Filippo Corridoni | 341 |
| Via Filippo Iacolino | 112 |
| Via Firenze | 419 |
| Via Fiscale | 46 |
| Via Fiume | 287 |
| Via Fiumefreddo | 265 |
| Via Fiumicino | 123 |
| Via Folle | 59 |
| Via Fontanelle | 57 |
| Via Fontanieri | 60 |
| Via Fontantelle | 48 |
| Via Forlì | 157 |
| Via Formica | 99 |
| Via Fornarina | 47 |
| Via Fra Giacomo da Gubbio | 136 |
| Via Fra Michele Burgio | 251 |
| Via Fraginesi | 409 |
| Via Francesco Albino | 48 |
| Via Francesco Amato | 233 |
| Via Francesco Barbera | 151 |
| Via Francesco Barone | 76 |
| Via Francesco Crispi | 556 |
| Via Francesco Culcasi | 1653 |
| Via Francesco Cutrona | 163 |
| Via Francesco De Santis | 78 |
| Via Francesco De Stefano | 475 |
| Via Francesco Giaconia | 140 |
| Via Francesco La Commare | 255 |
| Via Francesco La Grassa | 338 |
| Via Francesco Manzo | 106 |
| Via Francesco Messina | 182 |
| Via Francesco Morello | 216 |
| Via Francesco Paolo Di Blasi | 41 |
| Via Francesco Petrarca | 224 |
| Via Francesco Pinna | 150 |
| Via Francesco Rodolico | 153 |
| Via Francesco Sceusa | 504 |
| Via Francesco Vivona | 204 |
| Via Franchetti | 269 |
| Via Frascati | 339 |
| Via Fratelli Aiuto | 500 |
| Via Fratelli D'Angelo | 111 |
| Via Fratelli De Falco | 563 |
| Via Fratelli La Commare | 91 |
| Via Fredda | 250 |
| Via Frosinone | 224 |
| Via Funai | 119 |
| Via G. Coppola | 180 |
| Via Gabriele D'Annunzio | 226 |
| Via Gabriele Tripi | 176 |
| Via Gaetano Parisi | 322 |
| Via Galileo Galilei | 579 |
| Via Gangi | 160 |
| Via Gara | 50 |
| Via Gaspare Di Maggio | 1332 |
| Via Gaspare Pilati | 133 |
| Via Gaspare Scuderi | 75 |
| Via Gatti | 65 |
| Via Gela | 341 |
| Via Gencheria | 620 |
| Via Generale Antonio Cascino | 72 |
| Via Generale Carlo Alberto Dalla Chiesa | 272 |
| Via Generale Carlo Alberto dalla Chiesa | 547 |
| Via Generale Enrico Fardella | 125 |
| Via Generale Giglio | 113 |
| Via Generale Giovanni Ameglio | 218 |
| Via Generale Giovanni Matera | 145 |
| Via Generale Giuseppe Salerno | 83 |
| Via Gennaro Esposito | 92 |
| Via Genuardi | 127 |
| Via Giacomo Cusumano | 591 |
| Via Giacomo Del Bosco | 354 |
| Via Giacomo Lo Verde | 268 |
| Via Giacomo Matteotti | 97 |
| Via Giacomo Mistretta | 166 |
| Via Giacomo Montalto | 419 |
| Via Giacomo Puccini | 317 |
| Via Giacomo Ravidà | 253 |
| Via Giacomo Reda | 164 |
| Via Giacomo Serpotta | 65 |
| Via Giacomo Spadola | 238 |
| Via Giacomo Tartaglia | 167 |
| Via Gian Battista Basile | 92 |
| Via Gian Filippo Guarnotti | 209 |
| Via Gian Giacomo Ciaccio Montalto | 222 |
| Via Gian Salvatore Cassisa | 124 |
| Via Giangiacomo Ciaccio Montalto | 185 |
| Via Gianni Rodari | 110 |
| Via Giardinello | 50 |
| Via Giardinetto | 534 |
| Via Giardini | 62 |
| Via Gibellina | 40 |
| Via Gilberto Bernardini | 348 |
| Via Gioachino Rossini | 153 |
| Via Giosuè Carducci | 73 |
| Via Giosuè Verducci | 204 |
| Via Giovan Maria Cottone | 132 |
| Via Giovanbattista Fardella | 2699 |
| Via Giovanbattista Talotti | 531 |
| Via Giovanni Adragna | 518 |
| Via Giovanni Amendola | 154 |
| Via Giovanni Battista Pergolesi | 245 |
| Via Giovanni Biagio Amico | 230 |
| Via Giovanni Carriglio | 157 |
| Via Giovanni Ciaravino | 50 |
| Via Giovanni Ettari | 127 |
| Via Giovanni Falcone | 162 |
| Via Giovanni Gentile | 107 |
| Via Giovanni Lipari | 277 |
| Via Giovanni Meli | 390 |
| Via Giovanni Nicotera | 133 |
| Via Giovanni Parisi | 209 |
| Via Giovanni Pascoli | 242 |
| Via Giovanni Peraino | 81 |
| Via Giovanni Pilati | 89 |
| Via Giovanni Sala | 64 |
| Via Giovanni Sesta | 112 |
| Via Giovanni Verga | 867 |
| Via Giovanni Virgilio | 313 |
| Via Giovanni XXIII | 163 |
| Via Giovanni da Procida | 40 |
| Via Giovanni da Procida, 6 | 105 |
| Via Giove | 419 |
| Via Girolamo Fardella | 502 |
| Via Girolamo Gabriele | 120 |
| Via Girolamo Solina | 94 |
| Via Girolamo Vattiata | 218 |
| Via Giudaica | 117 |
| Via Giudecca | 179 |
| Via Giulio Cesare | 185 |
| Via Giulio Oristagno | 294 |
| Via Giulio Verne | 72 |
| Via Giunio Bruto | 63 |
| Via Giuseppe Adragna | 180 |
| Via Giuseppe Amoroso | 88 |
| Via Giuseppe Aniello Cafiero | 124 |
| Via Giuseppe Barlotta | 137 |
| Via Giuseppe Barraco | 247 |
| Via Giuseppe Candela | 153 |
| Via Giuseppe Catalano | 124 |
| Via Giuseppe Cesarò | 1368 |
| Via Giuseppe Clemente | 1449 |
| Via Giuseppe Coppola | 109 |
| Via Giuseppe De Luca | 151 |
| Via Giuseppe Errante | 285 |
| Via Giuseppe Felice | 84 |
| Via Giuseppe Ferro | 101 |
| Via Giuseppe Fontana | 121 |
| Via Giuseppe Fonte | 84 |
| Via Giuseppe Gammicchia | 60 |
| Via Giuseppe Garibaldi | 3883 |
| Via Giuseppe Garraffa | 524 |
| Via Giuseppe La Francesca | 99 |
| Via Giuseppe La Grutta | 549 |
| Via Giuseppe La Russa | 281 |
| Via Giuseppe Mantia | 51 |
| Via Giuseppe Mazzini | 555 |
| Via Giuseppe Messina | 202 |
| Via Giuseppe Moscati | 133 |
| Via Giuseppe Oddo | 376 |
| Via Giuseppe Oresti | 70 |
| Via Giuseppe Pagoto | 32 |
| Via Giuseppe Parini | 106 |
| Via Giuseppe Pedone | 207 |
| Via Giuseppe Pitrè | 98 |
| Via Giuseppe Polizzi | 88 |
| Via Giuseppe Romano | 81 |
| Via Giuseppe Rubino | 114 |
| Via Giuseppe Salvatore Asta | 223 |
| Via Giuseppe Serraino Vulpitta | 372 |
| Via Giuseppe Sugameli | 81 |
| Via Giuseppe Titolo | 263 |
| Via Giuseppe Tosto | 127 |
| Via Giuseppe Verdi | 2555 |
| Via Giuseppe Vulpetti | 93 |
| Via Goldoni | 438 |
| Via Gorizia | 89 |
| Via Greco | 31 |
| Via Grignani | 75 |
| Via Grosseto | 57 |
| Via Guglielmo Marconi | 2040 |
| Via Guidaloca | 105 |
| Via Guido Guida | 298 |
| Via Gustavo Ricevuto | 203 |
| Via Henry Festing Jones | 105 |
| Via I Dorsale Zir | 1316 |
| Via Ibiscus | 226 |
| Via Ignazio Corso | 78 |
| Via Ignazio Lampiasi | 278 |
| Via Ignazio Poma | 220 |
| Via Ilio | 256 |
| Via Imera | 100 |
| Via Inici | 207 |
| Via Iruka | 31 |
| Via Isola Zavorra | 1636 |
| Via Johann Sebastian Bach | 272 |
| Via Jole Bovio Marconi | 54 |
| Via Laureato Alestra | 222 |
| Via Lazio | 877 |
| Via Leonardo Asta | 110 |
| Via Leonardo Barbera | 146 |
| Via Leonardo Bileti | 406 |
| Via Leonardo Croce | 256 |
| Via Leonardo Genovese | 331 |
| Via Leonardo Orlandini | 335 |
| Via Leonardo Sciascia | 315 |
| Via Leonardo Ximenes | 992 |
| Via Leonardo da Vinci | 986 |
| Via Leonardo de Caro | 279 |
| Via Leopoldo Borboni | 222 |
| Via Levanzo | 159 |
| Via Libertà | 1475 |
| Via Libica | 4644 |
| Via Licata | 67 |
| Via Lido di Venere | 724 |
| Via Liguria | 234 |
| Via Lina Marini | 136 |
| Via Linciasella Soprana | 859 |
| Via Linciasella Sottana | 682 |
| Via Liotti | 124 |
| Via Liszt | 173 |
| Via Livio Bassi | 1301 |
| Via Livorno | 72 |
| Via Lodi | 236 |
| Via Lombardia | 392 |
| Via Lorenzo Macaluso | 108 |
| Via Lucania | 86 |
| Via Lucca | 90 |
| Via Luciano Bambina | 500 |
| Via Lucio Piccolo | 84 |
| Via Ludwig Van Beethoven | 242 |
| Via Lugano | 213 |
| Via Luigi Barberi | 26 |
| Via Luigi Capuana | 333 |
| Via Luigi Ferrari | 135 |
| Via Luigi Lanza | 69 |
| Via Luigi Pirandello | 140 |
| Via Luigi Rabatà | 434 |
| Via Luigi Settembrini | 228 |
| Via Luziano | 127 |
| Via Macerata | 285 |
| Via Madonna del Porto | 178 |
| Via Madonna della Mendola | 116 |
| Via Madonna delle Grazie | 865 |
| Via Madonna di Fatima | 2354 |
| Via Madonna di Trapani | 141 |
| Via Maestro Gabriele Asaro | 448 |
| Via Mafalda di Savoia | 145 |
| Via Maggiore | 115 |
| Via Maggiore Angelo Bassi | 186 |
| Via Magistrale | 68 |
| Via Mancina | 104 |
| Via Mantovani | 31 |
| Via Marcantonio | 132 |
| Via Marcello Barbata | 591 |
| Via Marchese Enrico Platamone | 118 |
| Via Marettimo | 62 |
| Via Maria Giacoma Scaduto | 146 |
| Via Maria Montessori | 84 |
| Via Marinella | 285 |
| Via Marino Torre | 1133 |
| Via Mario Barresi | 76 |
| Via Mario Ciotta | 156 |
| Via Mario Mameli | 62 |
| Via Mario Palizzolo | 247 |
| Via Mario Rapisardi | 75 |
| Via Marsala | 6700 |
| Via Martin Pescatore | 191 |
| Via Martiri di Nassiriya | 341 |
| Via Martogna | 184 |
| Via Martognella | 1677 |
| Via Massa | 470 |
| Via Matteo Baviera | 278 |
| Via Mauro Rostagno | 1330 |
| Via Mazara | 94 |
| Via Mazara del Vallo | 69 |
| Via Medea | 1059 |
| Via Megara | 60 |
| Via Melchiorre Barbara | 239 |
| Via Melchiorre Campaniolo | 107 |
| Via Mercurio | 24 |
| Via Mercè | 167 |
| Via Messico | 133 |
| Via Messina | 305 |
| Via Mestieri | 131 |
| Via Meucci | 239 |
| Via Miceli | 187 |
| Via Michelangelo Fardella | 259 |
| Via Michele Amari | 793 |
| Via Michele Crimi | 110 |
| Via Michele Pipitone | 181 |
| Via Miky Scuderi | 83 |
| Via Milano | 1657 |
| Via Milanti | 102 |
| Via Milazzo | 112 |
| Via Milo | 1070 |
| Via Minietta | 172 |
| Via Misericordia | 551 |
| Via Molise | 261 |
| Via Monaci | 609 |
| Via Monsignor Filippo Jacolino | 90 |
| Via Monsignor Francesco Ricceri | 168 |
| Via Montalbano | 64 |
| Via Monte Asaro | 125 |
| Via Monte Cofano | 152 |
| Via Monte San Giuliano | 255 |
| Via Monza | 105 |
| Via Morfino | 31 |
| Via Morgantina | 241 |
| Via Mothia | 58 |
| Via Motisi | 715 |
| Via Mura Tramontana Est | 53 |
| Via Mura di Tramontana Ovest | 592 |
| Via Murana | 334 |
| Via Napoleone Colajanni | 492 |
| Via Natale Augugliaro | 93 |
| Via Nausica | 530 |
| Via Nettuno | 168 |
| Via Niagara | 291 |
| Via Nicasio Triolo | 313 |
| Via Niccolò Copernico | 182 |
| Via Nicolò Burgio | 125 |
| Via Nicolò Fabrizi | 217 |
| Via Nicolò Gervasi | 523 |
| Via Nicolò Peraino | 209 |
| Via Nicolò Riccio | 474 |
| Via Nicolò Rodolico | 936 |
| Via Nicolò Toscano | 29 |
| Via Nicosia | 305 |
| Via Ninni Cassarà | 124 |
| Via Nino Bixio | 605 |
| Via Nino Catalano | 25 |
| Via Nino Martoglio | 65 |
| Via Nino Montanti | 373 |
| Via Niso | 83 |
| Via Notar Salerno | 55 |
| Via Nunzio Agate | 653 |
| Via Nunzio Nasi | 387 |
| Via Nuova | 221 |
| Via Olimpica | 330 |
| Via Oliveti | 161 |
| Via Omero | 114 |
| Via Onofrio Giovenco | 121 |
| Via Onorato Tubino | 162 |
| Via Onorevole Antonino Montanti | 80 |
| Via Onorevole Mariano Costa | 55 |
| Via Orfani | 256 |
| Via Orfanotrofio | 39 |
| Via Orfeo | 50 |
| Via Oristano | 67 |
| Via Orti | 523 |
| Via Ortigia | 123 |
| Via Osorio | 280 |
| Via Otranto | 143 |
| Via Ottaviano Augusto | 115 |
| Via Ovidio | 113 |
| Via P. Campaniolo | 100 |
| Via Paceco | 74 |
| Via Pacheco | 125 |
| Via Padova | 308 |
| Via Padre Maestro Castronovo | 46 |
| Via Palatino | 122 |
| Via Palermo | 281 |
| Via Pallante | 113 |
| Via Palma | 202 |
| Via Palmerio Abate | 322 |
| Via Pantalica | 228 |
| Via Pantelleria | 767 |
| Via Paolo Borsellino | 273 |
| Via Paolo D'Antoni | 146 |
| Via Paolo Emilio D'Angelo | 172 |
| Via Paolo Fontana | 133 |
| Via Papa | 37 |
| Via Papa Giovanni XXIII | 138 |
| Via Parallela Abitabile | 244 |
| Via Parroco Borduela | 270 |
| Via Partanna | 443 |
| Via Pasquale Simone Neri | 557 |
| Via Passo Enea | 460 |
| Via Passo Mura di Tramontana | 70 |
| Via Passo Stazione | 94 |
| Via Passo Unione | 177 |
| Via Patrico | 45 |
| Via Pecoreria | 2006 |
| Via Penelope | 339 |
| Via Pergola | 34 |
| Via Perugia | 168 |
| Via Pesaro | 466 |
| Via Pesci | 37 |
| Via Petrarca | 763 |
| Via Piazza | 109 |
| Via Piersanti Mattarella | 441 |
| Via Pietretagliate | 3305 |
| Via Pietro Basciano | 115 |
| Via Pietro Catalano | 97 |
| Via Pietro Ermenegildo Lungaro | 135 |
| Via Pietro Fonte | 123 |
| Via Pietro Gervasi | 64 |
| Via Pietro Lungaro | 138 |
| Via Pietro Mascagni | 781 |
| Via Pietro Morici | 222 |
| Via Pietro Novelli | 188 |
| Via Pietro Parisi | 72 |
| Via Pietro Pizzardi | 111 |
| Via Pietro Salerno | 28 |
| Via Pilazza | 322 |
| Via Pilota Strazzera | 41 |
| Via Pio D'Aleo | 34 |
| Via Pio La Torre | 308 |
| Via Pisa | 221 |
| Via Piscina Apollinis | 476 |
| Via Pitagora | 221 |
| Via Pizzo Roccazzo | 324 |
| Via Placido Fardella | 672 |
| Via Platani | 196 |
| Via Platone | 253 |
| Via Plauto | 110 |
| Via Plutarco | 10 |
| Via Poeta Calvino | 303 |
| Via Pola | 684 |
| Via Pompei | 244 |
| Via Pompeo Zuccalà | 183 |
| Via Ponte Salemi | 1231 |
| Via Ponte Vecchio | 113 |
| Via Ponza | 100 |
| Via Porta Galli | 100 |
| Via Porta Grazia | 48 |
| Via Porta Ossuna | 24 |
| Via Porto Salvo | 133 |
| Via Pozzuoli | 46 |
| Via Pratese | 165 |
| Via Primo Maggio | 501 |
| Via Principe Tommaso | 74 |
| Via Principe Umberto | 173 |
| Via Principe di Lampedusa | 487 |
| Via Principe di Napoli | 146 |
| Via Prizzi | 189 |
| Via Professor Giuseppe Salvo | 495 |
| Via Progresso | 417 |
| Via Proserpina | 453 |
| Via Publio Terenzio | 190 |
| Via Puglia | 266 |
| Via Pusterla | 29 |
| Via Quattro Novembre | 341 |
| Via Quiete | 66 |
| Via Quindici Maggio | 408 |
| Via Raffaello Sanzio | 238 |
| Via Ragosia | 2200 |
| Via Ragusa | 321 |
| Via Raisi Debbi | 603 |
| Via Ramella | 1319 |
| Via Randazzo | 40 |
| Via Rapisardi | 126 |
| Via Ravenna | 276 |
| Via Reggio Calabria | 221 |
| Via Regina Margherita | 705 |
| Via Renato De Martino | 36 |
| Via Renato Guttuso Pittore | 186 |
| Via Ribera | 189 |
| Via Riccardo Passaneto | 401 |
| Via Rieti | 260 |
| Via Rigaletta | 262 |
| Via Riglifi | 63 |
| Via Rimini | 64 |
| Via Ripa | 41 |
| Via Rizzuto | 890 |
| Via Robert Baden Powell | 150 |
| Via Roccamilio | 46 |
| Via Rocco Di Cillo | 106 |
| Via Rocco Fodale | 360 |
| Via Rocco La Russa | 381 |
| Via Rocco Solina | 91 |
| Via Roma | 323 |
| Via Romagna | 223 |
| Via Rometta | 162 |
| Via Rosa Balistreri | 231 |
| Via Rosariello | 754 |
| Via Rosario Ferrante | 347 |
| Via Rosario Livatino | 426 |
| Via Rosolino Pilo | 128 |
| Via Ruggero Leoncavallo | 333 |
| Via Ruggero di Lauria | 52 |
| Via S. Augugliaro | 106 |
| Via S. Giacomo | 622 |
| Via Saffo | 345 |
| Via Salaparuta | 41 |
| Via Salemi | 8826 |
| Via Sales | 231 |
| Via Salinella | 800 |
| Via Salso | 307 |
| Via Salva | 284 |
| Via Salvatore Adamo | 82 |
| Via Salvatore Arbola | 72 |
| Via Salvatore Bertino | 160 |
| Via Salvatore Bonanno | 51 |
| Via Salvatore Calvino | 231 |
| Via Salvatore Guitta | 122 |
| Via Salvatore Impellizzeri | 153 |
| Via Salvatore Lo Bue | 141 |
| Via Salvatore Lo Calio | 206 |
| Via Salvatore Lonero | 246 |
| Via Salvatore Malato | 28 |
| Via Salvatore Martorana | 127 |
| Via Salvatore Miceli | 69 |
| Via Salvatore Motisi | 604 |
| Via Salvatore Pecorella | 122 |
| Via Salvatore Quasimodo | 311 |
| Via Salvatore Rimbici | 147 |
| Via Salvatore Stabile | 55 |
| Via Samuel Butler | 135 |
| Via San Barnaba | 1240 |
| Via San Bernardino | 497 |
| Via San Carlo | 63 |
| Via San Cataldo | 132 |
| Via San Cristoforo | 164 |
| Via San Cusumano | 740 |
| Via San Domenico | 100 |
| Via San Domenico Savio | 86 |
| Via San Filippo | 51 |
| Via San Francesco | 1116 |
| Via San Francesco d'Assisi | 371 |
| Via San Francesco di Paola | 115 |
| Via San Giovannello | 389 |
| Via San Giovanni | 75 |
| Via San Giovanni Bosco | 146 |
| Via San Giuseppe | 29 |
| Via San Liberale | 12 |
| Via San Lorenzo | 185 |
| Via San Matteo | 350 |
| Via San Michele | 122 |
| Via San Pietro | 257 |
| Via San Severino | 318 |
| Via San Vito Lo Capo | 262 |
| Via Sanagia | 93 |
| Via Sandro Pertini | 1301 |
| Via Sant'Agostino | 58 |
| Via Sant'Alberto degli Abate | 150 |
| Via Sant'Andrea | 32 |
| Via Sant'Anna | 1518 |
| Via Sant'Antonio da Padova | 89 |
| Via Sant'Eligio | 61 |
| Via Sant'Elisabetta | 95 |
| Via Sant'Orsola | 61 |
| Via Santa Bernadetta | 508 |
| Via Santa Costanza | 600 |
| Via Santa Croce | 846 |
| Via Santa Genoveffa | 299 |
| Via Santa Lucia | 84 |
| Via Santa Maria di Capua | 277 |
| Via Santa Ninfa | 60 |
| Via Santissimo Salvatore | 99 |
| Via Santuario | 326 |
| Via Sapone | 555 |
| Via Sardegna | 425 |
| Via Scalo d'Alaggio | 32 |
| Via Scilla | 135 |
| Via Scodello | 117 |
| Via Scoglio mal consiglio | 28 |
| Via Scolarici | 38 |
| Via Scopello | 132 |
| Via Scopettieri | 261 |
| Via Sebastiano Amedeo Tito Marrone | 124 |
| Via Sebastiano Bonfiglio | 112 |
| Via Sebastiano Compagno | 116 |
| Via Sebastiano Mazzonello | 217 |
| Via Sebastiano Novara | 135 |
| Via Sedici Luglio | 71 |
| Via Segesta | 310 |
| Via Seggio | 2222 |
| Via Selinunte | 265 |
| Via Senatore Giuseppe D'Alí | 279 |
| Via Senatore Giuseppe Maggio | 115 |
| Via Senatore Simone Gatto | 123 |
| Via Seneca | 59 |
| Via Senia | 55 |
| Via Senia Abita | 38 |
| Via Senia Favara | 61 |
| Via Seniazza | 535 |
| Via Senofane | 133 |
| Via Sergia | 72 |
| Via Serisso | 187 |
| Via Serraglio San Pietro | 79 |
| Via Sette Dolori | 61 |
| Via Sicania | 172 |
| Via Sicilia | 2400 |
| Via Silva | 84 |
| Via Silvio Ales | 71 |
| Via Simeto | 462 |
| Via Simone Catalano | 1816 |
| Via Sintina | 226 |
| Via Siracusa | 52 |
| Via Socrate | 379 |
| Via Solunto | 105 |
| Via Soria | 1819 |
| Via Sottotenente Carlo Giannitrapani | 333 |
| Via Spalti | 422 |
| Via Speranza | 228 |
| Via Spezia | 87 |
| Via Spirito Santo | 41 |
| Via Spoleto | 172 |
| Via Stazione | 265 |
| Via Stefano De Martino | 154 |
| Via Stefano Giacalone | 90 |
| Via Stefano Platamone | 239 |
| Via Stele Virgiliana | 457 |
| Via Sutera | 69 |
| Via Taranto | 331 |
| Via Tardia | 118 |
| Via Tenente Antonio Piazza | 158 |
| Via Tenente Colonnello Giovambattista Orombello | 351 |
| Via Tenente Giovanni Genovese | 134 |
| Via Tenente Lungaro | 337 |
| Via Tenente Pollina | 248 |
| Via Tenente Raffaele Augugliaro | 200 |
| Via Tenente Salvatore Alberti | 1221 |
| Via Tenente Salvatore Mannina | 72 |
| Via Tenente Serafino Montalto | 333 |
| Via Tenete Giuseppe Agliastro | 115 |
| Via Teocrito | 389 |
| Via Terranova | 131 |
| Via Tersicore | 326 |
| Via Tibullo | 78 |
| Via Tintori | 67 |
| Via Tito Livio | 62 |
| Via Tivoli | 568 |
| Via Tiziano Vecellio | 315 |
| Via Todaro | 50 |
| Via Tommaso Fazello | 85 |
| Via Tommaso Guarrasi | 110 |
| Via Tommaso Mallo | 2606 |
| Via Torino | 60 |
| Via Torquato Tasso | 427 |
| Via Torre Pali | 279 |
| Via Torre di Ligny | 276 |
| Via Torrearsa | 1643 |
| Via Toscana | 259 |
| Via Toti Dal Monte | 126 |
| Via Trapani | 1617 |
| Via Tre Badie | 32 |
| Via Trenta Gennaio | 516 |
| Via Trento | 346 |
| Via Trieste | 405 |
| Via Tripoli | 322 |
| Via Tunisi | 493 |
| Via Ugo Antonio Amico | 59 |
| Via Ugo Bassi | 129 |
| Via Ugo Foscolo | 304 |
| Via Ulisse | 468 |
| Via Umberto I | 533 |
| Via Umbria | 185 |
| Via Undici Maggio | 214 |
| Via Unità d'Italia | 911 |
| Via Urbino | 396 |
| Via Usica | 323 |
| Via Usiè | 81 |
| Via Valderice | 73 |
| Via Valle della Celsa | 31 |
| Via Vallona | 196 |
| Via Vecchia di Martogna | 2197 |
| Via Velletri | 227 |
| Via Vendemmia | 100 |
| Via Venerabile Fra Santo di San Domenico | 126 |
| Via Venere | 422 |
| Via Veneto | 467 |
| Via Venti Settembre | 460 |
| Via Venticinque Aprile | 69 |
| Via Verderame | 2016 |
| Via Verona | 176 |
| Via Vespri | 3758 |
| Via Viale | 2686 |
| Via Viale Lenzi | 2580 |
| Via Vicenzo Nolfo | 50 |
| Via Vignano | 101 |
| Via Villa Roccaforte | 300 |
| Via Villa Rosina | 1336 |
| Via Villa San Giovanni | 557 |
| Via Villanova | 285 |
| Via Vincenzo Badalucco | 45 |
| Via Vincenzo Barbaro | 120 |
| Via Vincenzo Baviera | 1225 |
| Via Vincenzo Bellini | 505 |
| Via Vincenzo Bileti | 72 |
| Via Vincenzo Di Marco | 278 |
| Via Vincenzo Domingo | 91 |
| Via Vincenzo Gemelli | 91 |
| Via Vincenzo Genovese | 65 |
| Via Vincenzo Gioberti | 228 |
| Via Vincenzo Leone | 44 |
| Via Vincenzo Monti | 76 |
| Via Vincenzo Sammartano | 250 |
| Via Vincenzo Vultaggio | 212 |
| Via Virgilio | 1521 |
| Via Vita | 47 |
| Via Viterbo | 81 |
| Via Vito Beltrami | 79 |
| Via Vito Carollo | 134 |
| Via Vito Carrera | 146 |
| Via Vito Carvini | 446 |
| Via Vito Catalano | 258 |
| Via Vito Schifani | 278 |
| Via Vito Sorba | 100 |
| Via Vito Valenti | 476 |
| Via Vittoria | 266 |
| Via Vittorio Alfieri | 104 |
| Via Vittorio Emanuele | 373 |
| Via Volturno | 108 |
| Via Vulcano | 657 |
| Via Wolfgang Amadeus Mozart | 363 |
| Via XX Settembre | 171 |
| Via XXV Aprile | 246 |
| Via Xitta | 41 |
| Via Zabbarelle | 1975 |
| Via degli Agrumeti | 443 |
| Via degli Anemoni | 210 |
| Via degli Ebrei | 16 |
| Via degli Elimi | 183 |
| Via degli Eoli | 64 |
| Via degli Ioni | 65 |
| Via degli Iris | 407 |
| Via degli Oleandri | 51 |
| Via degli Ontani | 127 |
| Via degli Stabilimenti | 468 |
| Via degli Ulivi | 668 |
| Via dei Cedri | 189 |
| Via dei Ciclamini | 176 |
| Via dei Compositori | 63 |
| Via dei Crociferi | 107 |
| Via dei Dori | 65 |
| Via dei Feaci | 75 |
| Via dei Fenici | 191 |
| Via dei Gerani | 224 |
| Via dei Gigli | 88 |
| Via dei Gladioli | 195 |
| Via dei Glicini | 217 |
| Via dei Grandi Eventi | 1104 |
| Via dei Lillà | 206 |
| Via dei Limoni | 234 |
| Via dei Marinai | 28 |
| Via dei Mille | 249 |
| Via dei Mulini | 386 |
| Via dei Musicisti | 32 |
| Via dei Narcisi | 429 |
| Via dei Pelagi | 79 |
| Via dei Pescatori | 1252 |
| Via dei Piloti | 69 |
| Via dei Pini | 89 |
| Via dei Prati | 255 |
| Via dei Salesiani | 117 |
| Via dei Saraceni | 149 |
| Via dei Sicani | 136 |
| Via dei Siculi | 229 |
| Via del Ciclamino | 112 |
| Via del Cipresso | 894 |
| Via del Dattero | 153 |
| Via del Diamante | 85 |
| Via del Ferro | 128 |
| Via del Fiore | 142 |
| Via del Frumento | 314 |
| Via del Garofano | 84 |
| Via del Giacinto | 201 |
| Via del Giglio | 127 |
| Via del Grano | 110 |
| Via del Legno | 626 |
| Via del Limone | 169 |
| Via del Mandorlo | 291 |
| Via del Melograno | 614 |
| Via del Pegno | 1584 |
| Via del Pesco | 280 |
| Via del Pioppo | 97 |
| Via del Progresso | 50 |
| Via del Pugnatore | 141 |
| Via del Roseto | 46 |
| Via del Salice | 713 |
| Via del Seme | 191 |
| Via del Teatro | 14 |
| Via del Tulipano | 305 |
| Via dell''Edera | 486 |
| Via dell'Acquedotto | 690 |
| Via dell'Addolorata | 228 |
| Via dell'Aglio | 185 |
| Via dell'Albero | 95 |
| Via dell'Angelo | 233 |
| Via dell'Arancio | 265 |
| Via dell'Aratro | 26 |
| Via dell'Assunta | 554 |
| Via dell'Edera | 69 |
| Via dell'Oca | 141 |
| Via dell'Oleandro | 175 |
| Via dell'Olmo | 277 |
| Via dell'Ombra | 33 |
| Via dell'Orchidea | 270 |
| Via dell'Oro | 108 |
| Via dell'Orto | 42 |
| Via dell'Ostello | 129 |
| Via dell'Ulivo | 245 |
| Via dell'Università | 350 |
| Via dell'Uva | 555 |
| Via della Bontà | 73 |
| Via della Cooperazione | 265 |
| Via della Corda | 104 |
| Via della Cuba | 85 |
| Via della Felce | 118 |
| Via della Giarrotta | 294 |
| Via della Ginestra | 211 |
| Via della Giummarra | 75 |
| Via della Luce | 34 |
| Via della Pace | 589 |
| Via della Quercia | 267 |
| Via della Regione | 262 |
| Via della Salute | 587 |
| Via della Salvia | 109 |
| Via della Seppia | 131 |
| Via della Spira | 108 |
| Via della Terra | 413 |
| Via della Verbena | 66 |
| Via della Verdura | 75 |
| Via della Vigna | 252 |
| Via della Vite | 393 |
| Via della Vittoria | 222 |
| Via della Zagara | 248 |
| Via della Zappa | 55 |
| Via delle Acacie | 136 |
| Via delle Agavi | 235 |
| Via delle Aloe | 165 |
| Via delle Amazzoni | 812 |
| Via delle Arti | 105 |
| Via delle Azalee | 44 |
| Via delle Camelie | 51 |
| Via delle Driadi | 159 |
| Via delle Ginestre | 256 |
| Via delle Grazie | 863 |
| Via delle Mandorle | 835 |
| Via delle Oreadi | 844 |
| Via delle Ortensie | 324 |
| Via delle Peonie | 362 |
| Via delle Pergole | 47 |
| Via delle Pleiadi | 57 |
| Via delle Rose | 366 |
| Via delle Saline | 429 |
| Via delle Scuole | 107 |
| Via delle Stalle | 186 |
| Via delle Tremole | 1677 |
| Via delle Tuberose | 99 |
| Via delle Viole | 67 |
| Via primo Maggio | 146 |
| Viadotto Lenzi | 1437 |
| Viadotto Serro | 483 |
| Viadotto Soria | 328 |
| Viale 11 Settembre 2001 | 1329 |
| Viale Barbara Rizzo Giuseppe e Salvatore Asta | 332 |
| Viale Conte Agostino Pepoli | 416 |
| Viale Duca d'Aosta | 251 |
| Viale Emilia Romagna | 769 |
| Viale Europa | 241 |
| Viale Generale Paolo La Ricca | 397 |
| Viale Marche | 1176 |
| Viale Nunzio Nasi | 475 |
| Viale Regina Elena | 1349 |
| Viale Regina Margherita | 98 |
| Viale Regione Siciliana | 673 |
| Viale Rosmini | 692 |
| Viale Sabaudia | 401 |
| Viale Salvatore Caruso | 683 |
| Viale Senatore Simone Gatto | 414 |
| Viale Umbria | 1001 |
| Viale Venere | 239 |
| Viale del Carmine | 391 |
| Viale della Provincia | 728 |
| Viale della Repubblica | 135 |
| Viale delle Palme | 93 |
| Viale delle Sirene | 200 |
| Vialetto Patrick Brydone | 158 |
| Vico Angelo Aiuto | 119 |
| Vico Aperta | 56 |
| Vico Baluardo | 40 |
| Vico Camporeale | 39 |
| Vico Cappuccini | 72 |
| Vico Distretto | 47 |
| Vico Ferro | 26 |
| Vico Minerva | 55 |
| Vico Monasteri | 42 |
| Vico Poggioreale | 41 |
| Vico San Giuseppe | 46 |
| Vico San Michele | 33 |
| Vico San Rocco | 51 |
| Vico Santa Maria di Capua | 39 |
| Vico Santissimo Salvatore | 55 |
| Vico Sordo | 45 |
| Vico Storto | 165 |
| Vico Tetro | 93 |
| Vico Torre Pali | 39 |
| Vico dei Compagni | 69 |
| Vicolo Adragna | 34 |
| Vicolo Alberto Augugliaro | 17 |
| Vicolo Alceo | 11 |
| Vicolo Andrea Crapanzano | 115 |
| Vicolo Antonino Camuto | 27 |
| Vicolo Argentieri | 54 |
| Vicolo Bardai | 73 |
| Vicolo Benevento | 44 |
| Vicolo Bruno Pontecorvo | 10 |
| Vicolo Casalicchio | 51 |
| Vicolo Don Bernardo | 58 |
| Vicolo Favignana | 51 |
| Vicolo Filicudi | 90 |
| Vicolo Firenze | 31 |
| Vicolo Fra Giacomo da Gubbio | 10 |
| Vicolo Francesco Amato | 52 |
| Vicolo Francesco Floreno | 35 |
| Vicolo Giacomo D'Alì | 10 |
| Vicolo Giovanni Boccaccio | 18 |
| Vicolo Guido Dalla Rosa | 52 |
| Vicolo Itria | 43 |
| Vicolo Lecco | 33 |
| Vicolo Levanzo | 35 |
| Vicolo Luigi di Baviera | 17 |
| Vicolo Madre Florenzia Profilio | 58 |
| Vicolo Marettimo | 83 |
| Vicolo Mothia | 130 |
| Vicolo Nazario Sauro | 115 |
| Vicolo Padre Grammatico | 19 |
| Vicolo Pietro Croce | 9 |
| Vicolo Prigioni | 40 |
| Vicolo Professor Carlo Culcasi | 16 |
| Vicolo Raisi | 51 |
| Vicolo Rallo | 61 |
| Vicolo Rodio | 48 |
| Vicolo San Giuliano | 19 |
| Vicolo San Pantaleo | 55 |
| Vicolo Sant'Anna | 57 |
| Vicolo Sardo | 86 |
| Vicolo Stabilimento | 33 |
| Vicolo Stabilimento / Via San Francesco di Paola | 50 |
| Vicolo Storto | 44 |
| Vicolo Stretto | 50 |
| Vicolo Svevi | 26 |
| Vicolo Tardia | 50 |
| Vicolo Villanova | 75 |
| Vicolo Vincenzo Di Girolamo | 261 |
| Vicolo Vincenzo Pilocane | 64 |
| Vicolo Vulpetti | 14 |
| Vicolo dei Cartaginesi | 91 |
| Vicolo dei Normanni | 88 |
| Vicolo dei Pescatori | 47 |
| Vicolo dei Sicani | 103 |
| Vicolo del Garofano | 254 |
| Vicolo del Palazzo Senatorio | 34 |
| Vicolo del Riccio di Mare | 64 |
| Vicolo del Timo | 33 |
| Vicolo del Trifoglio | 70 |
| Vicolo dell'Ambra | 94 |
| Vicolo della Dalia | 123 |
| Vicolo delle Camelie | 50 |
| Vicolo delle Magnolie | 49 |
| Vicolo delle Naiadi | 173 |
| Vicolo delle Pomelie | 267 |
| Vicolo delle Rose | 47 |
| via Adua | 598 |
| via Caposcale | 748 |
