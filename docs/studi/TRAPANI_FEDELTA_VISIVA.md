# Trapani com'è dal vivo: scala, edifici, materiali, monumenti, strade, terreno e mare

Studio aggiornato al 14 dicembre 2026. Risponde a due critiche del proprietario del progetto: la città «non è in scala 1:1» e «non rappresenta per nulla com'è dal vivo». Spiega perché, con i numeri del codice e le prove degli screenshot; descrive com'è davvero Trapani, con le fonti; propone un piano in 26 punti (TF-1 … TF-26). È un documento interno di lavoro: non cambia il codice e non scarica dati.

È complementare a [BLOCCHI_ARREDI_PERSONAGGI.md](BLOCCHI_ARREDI_PERSONAGGI.md), che contiene il catalogo di 228 arredi, oggetti e personaggi (voci E-xx per gli esterni, I-xx per gli interni, P-xx e A-xx per i personaggi), la pipeline Blockbench e il piano di piazzamento `InteriorPlan`. Qui quelle voci si citano e non si ripetono. Questo studio si occupa di **scala, edifici, facciate, materiali, monumenti, strade, verde, terreno e mare**.

**Etichette**
- **[codice]**: letto nei sorgenti; sono indicati classe e metodo.
- **[report]**: `reports/city-coverage-report.md` del 14/12/2026.
- **[OSM-scan]**: conteggio fatto da noi sull'estratto locale `city-data/osm/isole-latest.osm.pbf` (replica del 2026-12-12), con un programma di sola lettura e il lettore PBF della mod. Riquadro urbano: 37,995–38,055 N e 12,48–12,60 E (Trapani, Casa Santa, Erice), 3.809 edifici.
- **[OSM]**: dati OpenStreetMap letti online il 14/12/2026 (licenza ODbL).
- **[derivato]**: misura calcolata sulle impronte OSM degli edifici. Distanza tra le facciate con raggi perpendicolari ogni 4 m; si danno mediana e 10° percentile (p10). Errore atteso ±1–2 m.
- **[foto]**: osservazione di foto su Wikimedia Commons, scattate circa nel 2008–2016.
- **[oss.]**: uso comune in Sicilia, senza fonte scritta; da verificare con foto.
- **[stima]**: stima ragionata, da sostituire con un dato.

---

## Sintesi

**Il verdetto.** In pianta la città è già in scala 1:1: 1 blocco vale 1 metro (proiezione UTM 33N, errore di scala dello 0,02%), e strade e isolati vengono dalle impronte di OpenStreetMap. Il Corso, per esempio, misura circa 11 m tra le facciate, come dal vivo. Il resto, invece, non è in scala oppure non somiglia.

**Le cinque cause principali**
1. **Altezze inventate e piani tutti uguali.**
   - Il 97,7% delle altezze è stimato [report]. Ogni piano è alto 4 blocchi, di qualunque epoca sia l'edificio [codice `STOREY = 4`].
   - I condomini del dopoguerra, che dal vivo hanno piani di circa 3 m, risultano più alti del 25–30%.
   - I palazzi barocchi, con piano terra e piano nobile di circa 5 m, risultano bassi e piatti.
   - I monumenti sono prismi estrusi su tutta l'impronta: la Cattedrale è un blocco alto 26 m su 62 × 26 m, senza cupola e senza campanile.
2. **Terreno piatto, mare uniforme, nessun orizzonte.**
   - Tutto sta a Y 64. Erice (751 m) è generata al livello del mare.
   - Il centro sta 2 m sopra l'acqua invece di 4,5–4,7 m.
   - Il fondale è a 12 m di profondità ovunque. Le vasche della salina Maria Stella sembrano mare aperto.
   - Dalla città non si vedono né Erice né le Egadi: la visuale di Minecraft arriva al massimo a 512 m, la vetta è a 6,8 km.
3. **Facciate tutte uguali e senza rilievo.**
   - Muri di un blocco, con un vetro 1 × 2 ogni tre colonne e porte di abete 1 × 2.
   - Balconi di 1 × 1 blocco, a caso, su metà dei lotti.
   - Mancano cornici, cornicioni, lesene, persiane, portoni e botteghe. Le vetrine ci sono solo in 10 edifici su 5.306.
   - La stessa regola vale per la Giudecca medievale, il Corso barocco, l'Ottocento e i condomini di Via Fardella.
   - Le impronte ruotate rispetto alla griglia danno pareti a gradini, che perdono finestre e balconi.
4. **Materiali e colori di Minecraft, non di Trapani.**
   - Arenaria a strisce, e arenaria cesellata con la faccia del creeper sulle chiese.
   - Terracotta arancione e terracotta "bianca" rosata.
   - Quarzo bianco per Palazzo Senatorio e Torre dell'Orologio.
   - Basolato di andesite a quadrotti di 1 m, asfalto di cemento grigio scuro.
   - Erba verde brillante e acqua di un blu uniforme.
5. **Strade, verde e luci generici, monumenti approssimati.**
   - Strisce d'erba al posto di marciapiedi, sosta e spartitraffico.
   - Nessun lampione nel centro pedonale e nelle zone residenziali.
   - I 536 alberi e i 31 filari mappati in OSM sono ignorati; al loro posto querce e "palme" della giungla.
   - La Torre di Ligny ha i merli, la Colombaia è un guscio merlato, la Torre dell'Orologio è una scatola bianca.
   - Gli interni sono vuoti.

**Le dieci correzioni più importanti**
1. **TF-1** Banco di prova: screenshot dagli stessi punti di foto reali (S, A).
2. **TF-15** Altezze vere edificio per edificio dal LiDAR (DSM − DTM, CC BY 4.0) e regole per zona dove il dato manca (M, A).
3. **TF-3** Profili di piano per epoca (M, A):
   - 3 blocchi nel dopoguerra, con solaio di mezzo blocco;
   - 5 blocchi al piano terra e al piano nobile dei palazzi.
4. **TF-4 e TF-5** Zone ed epoche e grammatica di facciata: campate, piano nobile, cornicioni, portoni, botteghe, persiane o tapparelle (L, A).
5. **TF-7 e TF-8** Kit di materiali e pezzi architettonici (L, A):
   - intonaci, calcarenite, pietra grigia, lastre, basole, coppi, maioliche;
   - eliminare l'arenaria cesellata e i blocchi di vetro.
6. **TF-19 e TF-20** Monumenti fatti a mano con le misure vere: strutture fatte con il kit e ornamenti in Blockbench (L, A).
7. **TF-16 e TF-17** Rilievo e orizzonte (L, A):
   - rilievo dal DTM regionale a 2 m, con una dimensione alta 960 blocchi;
   - sfondo lontano con Erice, Monte Cofano e le Egadi.
8. **TF-11 e TF-12** Sezioni stradali vere (cordoli OSM, sosta, spartitraffico alberato, niente erba) e illuminazione pubblica (M, A).
9. **TF-13** Verde vero: gli alberi di OSM con la loro specie (eritrine, olivi, Washingtonia, Phoenix, ficus) e i viali (M, A).
10. **TF-18 e TF-22** Mare e saline: batimetria EMODnet, quote delle banchine, colori dell'acqua per bioma, vasche blu, rosa e bianche (M, A/B).

**Rilievo in breve** (sezione 7; nessun file scaricato, ogni download richiede il permesso del proprietario)
- **Regione Siciliana, SITR, MDT 2013**: DTM da LiDAR a 2 m; licenza CC BY 4.0, da confermare per questo livello; servizio WCS; circa 40 MB per sezione CTR, circa 390 MB non compressi per tutta l'area (stima).
- **MASE, LiDAR del Piano straordinario di telerilevamento (PST)**: DTM e DSM a 2 m; CC BY 4.0; copre solo la fascia costiera e non la vetta di Erice; circa 40–50 MB per prodotto (stima).
- **TINITALY 1.1 (INGV)**: DTM a 10 m; CC BY 4.0; tessera `w42080_s10`, 32,7 MB compressa.
- **Copernicus GLO-30**: DSM a 30 m; licenza Copernicus con avviso obbligatorio; 1,96 + 10,4 MB.
- **NASADEM / SRTM**: 30 m; CC0; 0,6 + 2,3 MB.
- **EMODnet**, batimetria 2024: circa 115 m; CC BY 4.0; ritaglio WCS di circa 0,14 MB.
- **GEBCO 2026**: circa 460 m; pubblico dominio.
- **Esclusa**: la carta del porto dell'Istituto Idrografico della Marina, che richiede un'autorizzazione scritta.

---

## 1. La scala oggi (numeri dal codice) e la scala vera

### 1.1 In pianta la scala è già 1:1

| Voce | Nel gioco [codice] | Realtà | Giudizio |
|---|---|---|---|
| Proiezione | WGS84 → UTM 33N, 1 m = 1 blocco, blocco (0,0) = E 281700 N 4210700 (`TrapaniGrid`) | — | corretta |
| Fattore di scala | circa 1,0002, cioè 2 cm ogni 100 m; documentato e non corretto | — | trascurabile |
| Nord | la griglia UTM è ruotata di circa −1,5° rispetto al nord vero | — | in pianta non conta. Una facciata dritta est-ovest fa però un gradino di un blocco ogni circa 38 m (1/tan 1,5°) |
| Larghezze tra le facciate | vengono dalle impronte OSM degli edifici | Corso 11,0 m (p10 9,6); Via Garibaldi 9,6; Via Torrearsa 7,4; vicoli 4,8 (p10 2,3); Via Fardella 28,7 [derivato] | giuste dove è giusta OSM |
| Regione | comune più 800 m di margine: 19,0 × 10,8 km. Comprende Casa Santa, Erice, Paceco e Valderice [report] | — | ok |

Il problema in pianta non è la scala ma la forma dei dati. Nel centro molti poligoni OSM sono **isolati interi**: lo dice il commento di `LotSubdivider` («often whole blocks in Trapani») e lo mostra `reports/city-map-centro.png`. Il generatore li riempie fino al bordo, quindi spariscono cortili, chiostrine e androni.

### 1.2 In altezza la scala non è 1:1

**Come si calcola oggi** [codice `CityBuilder.addBuilding`, `estimateLevels`, `estimateHeight`, `landmarkHeight`; `CityChunkBuilder`]
- **Ordine delle fonti**:
  1. tag `height`, accettato tra 1,5 e 200 m;
  2. tag `building:levels` (tra 1 e 60), con altezza = piani × 4 + 1;
  3. stima.
- **Quanto pesano** [report]: stima 5.186 edifici (97,7%), valore dedicato ai monumenti 15, `height` 25, `building:levels` 80.
- **Un piano vale 4 blocchi**: un solaio più 3 blocchi d'aria (`STOREY = 4` nel generatore e nell'importer).
- **Piani stimati per tipo**:
  - edifici generici e residenziali del centro storico: 2 piani sotto i 60 m², altrimenti 3–4;
  - stessi tipi altrove: 1–2 piani sotto i 60 m², 2–3 sotto i 150 m², 3–5 sotto i 400 m², 5–7 oltre;
  - casa 1–2; schiera 2; commerciale 2–3 (1 sopra i 1.500 m²); uffici e pubblici 3–4; albergo 4–5; ospedale 4; scuola, università e convento 3.
- **Altezze fisse per tipo**: chiesa 15–19 m; cattedrale 24; cappella 9; torre 16; fortificazione e castello 9; capannone 7–9; garage, baracca e chiosco 3; stadio 10; stazione 9.
- **Monumenti riconosciuti** (solo se l'altezza era stimata): Torre di Ligny 17 m; Cattedrale 26; Purgatorio 22; Palazzo Senatorio 17; Torre dell'Orologio 24; Palazzo della Giudecca 13; Colombaia 32; Collegio 22; Annunziata 24; San Francesco, Sant'Agostino e San Domenico 18; Mercato del Pesce 8; Lazzaretto 7.
- **Varietà dei lotti** [codice `LotSubdivider`]: ±1 piano tirato a caso per lotto; nessun dato reale dietro.

**Com'è dal vivo**
- **Case moderne**: il DM Sanità del 5 luglio 1975 fissa in 2,70 m l'altezza minima interna delle stanze (2,40 m per corridoi e bagni). Con il solaio, un piano moderno misura circa 3,0–3,2 m [stima].
- **Palazzi storici** [stima]: piano terra 4,5–5,5 m (spesso con ammezzato), piano nobile 4,5–5 m, piani alti 3,5–4 m.
- **Centro storico in OSM** [OSM-scan]: 34 edifici hanno il numero di piani, quasi tutti 3–5 (mediana 4). Quelli da 7 a 11 piani sono ricostruzioni moderne.
- **Conseguenze**:
  - un condominio di 7 piani è alto 29 m nel gioco e circa 23 m dal vivo (+26%);
  - un palazzo a tre ordini è alto 13 m nel gioco e 14–18 m dal vivo, con proporzioni sbagliate (tre fasce uguali invece di piano terra e piano nobile alti).

### 1.3 Strade e marciapiedi oggi

[codice `CityBuilder.defaultWidthDm`, `CityChunkBuilder.roadRaster`, `surface`, `roadDetails`]

**Larghezza della carreggiata**
- Si usa il tag `width` se è tra 0,8 e 40 m; altrimenti `lanes` × 3,2 + 1 m.
- Altrimenti valori fissi, centro storico / altrove:
  - primaria 8 / 10 m; secondaria 7 / 9; terziaria 6 / 8; residenziale 5 / 6,5;
  - zona residenziale 5; di servizio 4; pedonale 5 / 6; marciapiede, sentiero e scala 2; strada sterrata 3; binario 4; molo 5; frangiflutti 8; autostrada 14.

**Marciapiedi**
- Diventano marciapiede le celle entro 2,6 m dal bordo della carreggiata: basolato nei chunk del centro storico, pietra liscia altrove.
- Le celle a meno di 3 blocchi da un edificio diventano lastricato.
- Tutto il resto diventa **erba**.
- Non c'è gradino né cordolo.

**Superfici**
- Asfalto: cemento grigio.
- Basolato: andesite levigata.
- Marciapiede e cortili: pietra liscia.
- Linea centrale tratteggiata sulle strade a doppio senso larghe almeno 7 m.
- Strisce pedonali dipinte nei punti OSM (`Crossings`).

**Via Fardella, il caso tipico**
- In OSM è una doppia carreggiata `secondary` con `lanes=2`, senso unico per carreggiata, `sidewalk=right`, `maxspeed=30` e senza larghezza [OSM-scan].
- Nel gioco: due carreggiate da 7,4 m, 2,6 m di marciapiede, poi erba (screenshot 28 e 35).
- Dal vivo: 28,7 m tra le facciate [derivato], 2 corsie per senso, auto in sosta ai bordi, spartitraffico con un vialetto lastricato e un filare di grandi sempreverdi [OSM, foto].

**Dati OSM per le sezioni** [OSM-scan]
- La larghezza è quasi assente (solo 7 sentieri).
- Ci sono 193 cordoli disegnati come linee (`barrier=kerb`) e 18 come punti.
- Il marciapiede è indicato su 34 vie residenziali del centro.

### 1.4 Terreno, mare e porto oggi

[codice `TrapaniGrid`, `CityChunkBuilder.sea`, `waterColumn`, `foreshoreColumn`, `SeaWalls`; risorse `dimension_type/trapani.json`, `worldgen/biome/trapani.json`]

**Nel gioco**
- **Quote fisse**: strade a Y 64, superficie del mare a Y 62, fondale di sabbia a Y 50: 12 m d'acqua ovunque.
- **Riva**:
  - le banchine sono colonne di mattoni di pietra, 2 m sopra l'acqua;
  - i frangiflutti sono massi misti a caso fino a ±1 dalla strada;
  - i moli sono un impalcato con un pilastro ogni 4 blocchi;
  - sotto le Mura di Tramontana la riva è abbassata di soli 2 blocchi (`SeaWalls.DROP = 2`).
- **Saline**: cemento bianco a Y 62 e acqua a Y 63, bordi di pietra liscia.
- **Dimensione**: `min_y` −64 e altezza 384, quindi il punto più alto possibile è Y 319.
- **Bioma**: uno solo, con acqua #1F86D6, cielo #6EA2FF e nebbia #C8DCFF.

**Dal vivo**
- **Quote**: il centro è a circa 4,5–4,7 m sul mare (DTM SITR 2013: 4,71 m; LiDAR MASE: 4,49 m). Le saline sono a 0,1 m. Erice è a 751 m. Sono valori letti dai servizi web, non scaricati [ricerca DEM, sezione 7].
- **Porto**: fondali di circa −10 m nel bacino interno e −11 m nell'avamporto; pescaggio di 6–8 m agli accosti.
- **Costa nord**: bassa, con scogli e frangiflutti staccati.
- **San Giuliano**: spiaggia larga in media circa 50 m.

### 1.5 Dettagli delle facciate oggi

[codice `CityChunkBuilder.facade`, `buildingColumn`, `balconies`, `isDoor`, `door`, `furniture`, `stairs`]

**Muri**
- Un blocco di spessore sul perimetro.
- Anche tra due lotti vicini: le celle di confine di entrambi i lotti sono muro, quindi il muro è doppio.
- Uno zoccolo di un blocco a terra.

**Finestre**
- Un blocco di vetro pieno largo 1 e alto 2, ogni terza colonna.
- Il davanzale è a 1 m dal pavimento, la finestra arriva al soffitto.

**Balconi**
- Una lastra di pietra liscia con le sbarre di ferro, larga 1 blocco.
- Solo sui lotti con «stile» pari (circa metà), solo sulle colonne con la finestra, su circa metà dei piani.
- Mai negli angoli, sulle chiese o sui monumenti.

**Porte e vetrine**
- La porta è di abete, 1 × 2 blocchi; le chiese hanno tre porte affiancate.
- Le vetrine del piano terra sono riservate agli edifici `COMMERCIAL` e `RETAIL`, cioè 10 edifici in tutto [report]. I 1.709 luoghi OSM (144 ristoranti, 73 caffè, 44 negozi di abbigliamento…) mettono solo un cartello sopra la porta.

**Angoli e pareti a gradini**
- Una cella è un «angolo» quando ha l'esterno su due lati perpendicolari. Gli angoli non hanno finestre né balconi; sulle chiese diventano arenaria cesellata, quella con la faccia del creeper.
- Su un'impronta ruotata ogni gradino è un angolo: la facciata perde finestre e balconi e, sulle chiese, si riempie di colonne di arenaria cesellata (screenshot 01).

**Tetti**
- Terrazza di pietra liscia con un parapetto di 1 blocco.
- Su un terzo dei lotti una cisterna fatta di un blocco di cemento bianco e uno azzurro.
- Le falde e le cupole sono blocchi singoli messi a una quota che cresce con la distanza dal bordo (massimo 6 blocchi, 10 per le cupole). Ne escono piramidi a gradoni con buchi (screenshot 06).
- I tetti a falde sono: i tag `roof:shape`, le chiese, i capannoni e un edificio su 11 tirato a caso.

**Interni**
- Un solaio di abete ogni 4 blocchi e nessuna stanza.
- Una lanterna appesa ogni 6 × 6 blocchi.
- Una scala a chiocciola 2 × 2 di abete vicino alla porta.
- Pochi arredi tirati a caso: tavolino 1 cella su 43, geranio 1 su 59, barile 1 su 71, bancone 1 su 11 nei negozi.
- Il muro della facciata si vede anche da dentro, zoccolo compreso (screenshot 18).

**Edifici e strade**
- Dove c'è un edificio la colonna è edificio, e le strade con `tunnel` sono saltate. I passaggi sotto gli archi restano chiusi: per esempio Via Arco dell'Orologio (17 m) e Arco dei Pescatori (8 m). Da verificare in gioco.

### 1.6 Tag OSM: usati, conservati, scartati e quanti ce ne sono davvero

[codice `OsmCollector.KEEP_KEYS`, `CityBuilder`; conteggi OSM-scan sui 3.809 edifici del riquadro urbano]

| Tag | Che cosa fa la mod | Quanti ce ne sono a Trapani |
|---|---|---|
| `height` | usato | 22 edifici |
| `building:levels` | usato | 78 (34 nel centro) |
| `roof:shape` | usato | 41 (32 `flat`) |
| `building:part` | conservato ma ignorato | 36 parti, nessuna con altezza |
| `min_height`, `roof:levels`, `wikidata` | conservati, non usati | 0, 29 (tutti 0), 40 |
| `building:colour`, `roof:colour`, `building:material`, `roof:material` | **scartati** all'importazione | **0, 0, 0, 0**; `material=brick` 2 |
| `start_date` | scartato | 6 edifici |
| `natural=tree` con genere e specie | il nodo è tenuto ma non diventa un luogo; le chiavi della specie sono scartate | 536 alberi, 31 filari |
| `highway=street_lamp` | scartato | 1 |
| `barrier=kerb` | scartato (le mura sì) | 193 linee, 18 punti |
| `entrance=*` | scartato | 31 |
| `sidewalk`, `parking:*` | scartati | `sidewalk` su 34 vie del centro |

**Conclusione.** I colori e i materiali delle facciate non sono in OSM: devono venire da regole per zona ed epoca tarate su foto (TF-4, TF-5, TF-7). Altezze e tetti devono venire dal LiDAR (TF-15). Gli alberi, i cordoli e gli ingressi ci sono e oggi si buttano via (TF-2).

### 1.7 Le misure a confronto

| Misura | Realtà | Gioco oggi | Scarto |
|---|---|---|---|
| Piano di un condominio 1950–80 | 3,0–3,2 m [DM 1975 + stima] | 4 blocchi | +25–33% |
| Piano terra e piano nobile dei palazzi | 4,5–5,5 m [stima] | 4 blocchi | −0,5 / −1,5 m |
| Palazzo a 3 ordini sul Corso | 14–18 m [stima] | 13 o 17 m | proporzioni sbagliate |
| Condominio di 7 piani | ~23 m [stima] | 29 m | +26% |
| Portone di un palazzo | ~1,6 × 3 m e oltre (voce E-24) | porta di abete 1 × 2 | metà |
| Finestra | ~1,1–1,3 × 2,0–2,5 m; porta-finestra fino a ~3 m [stima] | vetro pieno 1 × 2 | senza telaio né profondità |
| Balcone del piano nobile | uno per campata, su mensole [foto] | 1 × 1 blocco a caso | posizione e forma |
| Corso, larghezza | 11,0 m [derivato] | ~11 m | ok |
| Via Fardella, sezione | 28,7 m: 2 + 2 corsie, sosta, spartitraffico alberato | 2 × 7,4 m + 2,6 m + erba | sezione sbagliata |
| Marciapiede | gradino di circa 15 cm con cordolo [oss.] | stesso livello, senza cordolo | — |
| Quota del centro | 4,5–4,7 m s.l.m. | 2 m sopra l'acqua | −2,5 m |
| Erice | 751 m | Y 64, cioè livello del mare | −751 m |
| Banchine | ~1–1,5 m sopra l'acqua [stima] | 2 m | +0,5 / +1 m |
| Fondali | porto −10/−11 m; coste basse | −12 m ovunque | sbagliati sulle coste |
| Torre di Ligny | ~13 × 13 m, alta forse ~12 m (fonte debole) | 13 × 13, alta 17, merlata | +5 m?, coronamento sbagliato |
| Colombaia, torre | ottagonale, 32 m (FAI) o 37,5 m | 32 m, larga 13 | altezza ok |
| Torre dell'Orologio | forse ~30 m (fonte debole) | 24 m, quarzo | −6 m?, materiale sbagliato |
| Cattedrale | 62 × 26 m, cupola, 4 cupolini, campanile | prisma di 26 m | forma sbagliata |
| Mulino delle saline | ~13 m, sei pale di ~4 m | 9 + 4 m, bracci di 6 m | quasi ok |
| Alberi | eritrine, olivi, Washingtonia, Phoenix, ficus (536 in OSM) | querce e "palme" della giungla, solo nei parchi | specie sbagliate |
| Lampioni del centro | lanterne a braccio a ~4–5 m [foto]; 242 pali storici | nessuno nelle vie pedonali | mancano |

**Fonti:** https://www.bosettiegatti.eu/info/norme/statali/1975_dm_05_07.htm · https://minecraft.wiki/w/Dimension_type · le altre misure hanno le fonti nelle sezioni 3 e 4.

---

## 2. Diagnosi elemento per elemento (con gli screenshot)

Gli screenshot sono in `run/autotest-city/screenshots/` (il nome è abbreviato al numero) e in `reports/`.

| # | Elemento | Cosa si vede | Perché succede (codice) | Com'è dal vivo |
|---|---|---|---|---|
| 1 | Altezze | 01 e 07: un canyon di facciate lisce tutte alte uguali; 02: isolati che sembrano scatole della stessa altezza | 97,7% stimato; piano fisso di 4 blocchi; ±1 piano a caso | Centro: 3–4 ordini con il piano nobile alto. Dopoguerra: 4–9 piani bassi |
| 2 | Isolati pieni | 02 e `reports/city-map-centro.png`: masse compatte, nessun cortile | poligoni OSM grandi quanto l'isolato; lotti di Voronoi; muri doppi tra i lotti | cortili, chiostrine, androni; spazi tra le palazzine |
| 3 | Facciate | 01, 07, 35: vetri 1 × 2 a passo fisso; balconi di una lastra con le sbarre, a caso; niente cornici | `windowColumn`, `balconyAt`, zoccolo di un blocco | campate regolari, balconi su mensole al piano nobile, cornicioni, lesene, persiane |
| 4 | Pareti a gradini | 03 e 04: righe verticali sulle pareti (gradini di un'impronta ruotata); 01: colonne di arenaria cesellata con la faccia del creeper su una chiesa | ogni gradino conta come angolo: niente finestre, e sulle chiese il blocco `trim` | facciate dritte |
| 5 | Porte e botteghe | 07, 35, 36: porte di abete 1 × 2, finestre al posto delle vetrine | vetrine solo per `COMMERCIAL` e `RETAIL` (10 edifici) | vetrine, saracinesche e insegne su quasi tutto il piano terra delle vie commerciali |
| 6 | Archi e passaggi | da verificare (Porta Oscura, Arco dei Pescatori) | l'edificio vince sempre sulla strada; le strade `tunnel` sono saltate | si passa sotto la Torre dell'Orologio |
| 7 | Materiali | 01, 05, 51: faccia del creeper, arenaria a strisce, quarzo bianco | `Palette` | intonaci ocra, crema e pesca; calcarenite color miele; pietra grigia |
| 8 | Tetti | 02: cisterne azzurre ovunque. 06: falde a gradoni con un buco nero | cisterna su un lotto su tre; falde fatte di blocchi singoli | terrazze con torrini, serbatoi e antenne; coppi su chiese e palazzi; cupole di maiolica |
| 9 | Monumenti | 03: Ligny merlata su un prato. 04: Colombaia murata e merlata su tutta l'impronta. 51: Torre dell'Orologio di quarzo bianco. 06: Annunziata a gradoni. 05: Purgatorio vuoto | prismi con una palette dedicata; `colombaia()` | sezione 4 |
| 10 | Strade | 01 e 07: andesite a quadrotti di 1 m. 28 e 35: asfalto nero con strisce d'erba. 26: lungomare tra due prati | `surface()`: lontano dalla carreggiata e dagli edifici diventa erba | lastre grigie, basole, marciapiedi con cordolo, sosta, spartitraffico alberato, ringhiera sul mare |
| 11 | Luci | 28, 35, 36 di notte: buio | `decorate`: il lampione va solo dove non c'è nessuna area (`ak == null`) e vicino a una carreggiata. Così mancano nelle zone `landuse=residential` e nelle vie pedonali | lanterne a braccio nel centro, pali storici, pali stradali |
| 12 | Verde | 06: querce a lecca-lecca, erba verde brillante | `tree` e `palm` con legno di quercia e di giungla; alberi OSM non importati | eritrine, ficus, palme, olivi; d'estate erba secca |
| 13 | Terreno | ovunque: tutto piatto; Erice a Y 64 | `GROUND_Y` fisso: 150 usi in 42 file | centro a 4,7 m; Erice a 751 m |
| 14 | Mare | 03, 04, 46: un blu uguale ovunque, fondale a −12 | un solo bioma; `SEA_BED_Y = 50` | turchese sulle sabbie, blu al largo, posidonia, scogli |
| 15 | Porto | 46 e 57: banchina di pietra liscia, barche vanilla | moli fatti con impalcato e pilastri | bitte, pescherecci, aliscafi, traghetti, gru |
| 16 | Mura di Tramontana | 59: salto di 2 blocchi, scogli grigio-azzurri, parapetto fatto di muretti | `SeaWalls.DROP = 2`; massi di pietra, andesite, ciottoli e tufo | mura alte sul mare (da misurare), scogli di calcarenite color miele, spiaggetta |
| 17 | Saline | 44: il mulino Maria Stella in mezzo all'acqua profonda | probabilmente la maschera della costa mette le vasche in mare (da verificare con `/trapani info`); la regola delle saline non si applica | vasche basse blu, rosa e bianche, argini, cumuli coperti di coppi |
| 18 | Interni | 05: chiesa vuota. 06b: scala a chiocciola di abete. 18: bar senza bancone, con lo zoccolo di pietra anche dentro | solai ogni 4 blocchi, arredi rari a caso, il muro esterno visibile da dentro | stanze, androni, scale condominiali, pavimenti di cementine o graniglia; il bar con bancone e vetrine |
| 19 | Orizzonte | 03 e 04: mare fino all'orizzonte, senza isole né monti | visuale massima 512 m; niente sfondo | Erice a 6,8 km, le Egadi a 15–39 km |
| 20 | Punti di vista dell'autotest | `05-strada-centro-storico` è ripreso dentro la chiesa del Purgatorio; `05-mercato-del-pesce` (13/12) inquadra un muro | `CityAutotest.addViewpoint` parte dal baricentro del monumento | — |

**La percezione della scala.** A volte la scala è giusta ma sembra sbagliata, e i motivi sono quattro.
- **Granularità**: in Minecraft un dettaglio misura almeno 1 m. Porte, finestre e balconi di 1 blocco sono metà del vero, mentre i muri sono pieni. L'occhio legge "scatole giganti".
- **Ripetizione**: le superfici uguali ripetute (quadrotti di 1 m, intonaco senza variazioni) cancellano i riferimenti per misurare.
- **Cosa la risolve**: i modelli Blockbench lavorano a 16 px per metro, cioè 6,25 cm. Con quelli, cornici, persiane e mensole hanno la misura vera (BLOCCHI_ARREDI_PERSONAGGI, §2.1).
- **Dove serve davvero un 1:1 diverso**: solo nei profili di piano (TF-3).

---

## 3. Com'è fatta Trapani davvero, zona per zona

### 3.1 Centro storico sulla penisola

**Limiti e quota**
- La penisola a falce va dalla Torre di Ligny a Via XXX Gennaio, che segue le mura orientali demolite. 393 edifici importati [report].
- Quota: 4,5–4,7 m sul mare (sezione 7).

**Corso Vittorio Emanuele (Rua Grande)**
- **Dimensioni**:
  - circa 637 m da Via Torrearsa verso ovest: 308 m pedonali lastricati e circa 330 m asfaltati a senso unico [OSM];
  - larghezza: 11,0 m nel tratto pedonale (p10 9,6), 9,8 m nel tratto ovest [derivato].
- **Ruolo**: è il "salotto" pedonale, chiuso a est dal Palazzo Senatorio; vi stanno la Chiesa del Collegio e la Cattedrale con il portico.
- **Pavimento**: grandi lastre di pietra grigia uniforme su tutta la sezione; un marciapiede stretto e rialzato su un lato; faretti incassati nel suolo [foto]. La pietra è da verificare.
- **Facciate**:
  - intonaco crema e beige; chiese color miele;
  - balconi su mensoloni scolpiti, ringhiere nere panciute ai piani alti, balaustre di pietra al piano nobile;
  - vetrine al piano terra [foto].
- **Palazzo Berardo Ferro**: tre elevazioni; portale bugnato ad arco poligonale; mensole e timpani dei balconi molto decorati; cortile quadrato porticato su due lati. Fonte: sito del Comune, letto solo nell'anteprima della ricerca.
- **Altezze**: i palazzi documentati hanno tre ordini. In OSM i piani del centro sono quasi tutti 3–5 [OSM-scan].

**Via Garibaldi (Rua Nova)**
- **Dati di base**: 378 m pedonali in basole (`sett`), detta "Ra Nova" [OSM]; larghezza 9,6 m (p10 9,4), la sezione più regolare del centro [derivato].
- **Rapporto col Corso**: non è in linea; i due assi si raccordano con uno sfalsamento di 138 m lungo Via Torrearsa [OSM].
- **Palazzi del Sei-Settecento**: Riccio di Morana (facciata a tre ordini con statue sul cornicione), Fardella Fontana, Milo (1688), Staiti.
- **In foto**:
  - lastre grigio chiaro con una fascia di marciapiede su un lato;
  - intonaci ocra, sabbia e crema-pesca; zoccolo di pietra grigia alto circa 1 m;
  - archi al piano terra, portoni verde scuro, ringhiere nere dritte;
  - lanterne nere su bracci di ferro a volute;
  - 4–5 piani.

**Via Torrearsa**
- **Percorso**: circa 355 m dal porto (Via Ammiraglio Staiti) alle Mura di Tramontana e all'ex Mercato del Pesce; 314 m pedonali lastricati [OSM].
- **Larghezza**: 7,4 m (p10 6,7) [derivato].
- **Facciate**: è la via delle vetrine. In foto: facciate giallo ocra, lesene di calcarenite color miele-arancio, persiane grigio-verdi; fino al 2016 era asfaltata, con le auto.
- **Balconi**: mensole scolpite, alcune di forme curiose.
- **Capo sud**: imbarco degli aliscafi in Via Ammiraglio Staiti 23.

**Vicoli, cortili, Giudecca e San Pietro**
- **Larghezze** [derivato]:
  - 48 vicoli e cortili: mediana 4,8 m, p25 3,2 m, p10 2,3 m;
  - tutte le vie minori del centro: mediana 6,6 m;
  - Via Giudecca circa 4–4,5 m, Via Badia Nuova circa 5 m, Via Sant'Agostino circa 3,5 m.
- **San Pietro e Giudecca**: trama medievale, case addossate, piccole corti, portali di pietra, Palazzo Ciambra. San Pietro fu quasi raso al suolo il 6 aprile 1943 ([TRAPANI.md](TRAPANI.md)).
- **Basolato rifatto con basole nuove e recuperate**: Via Giudecca, Via Sergia e Vicolo Morana nel 2021; Via Botteghelle, Cucuzzella e Sant'Anna nel 2025.
- **Via Botteghelle in foto**: basole grigie quadrate posate in diagonale, marciapiedi di circa 1 m, palazzi di 4–5 piani in giallo pallido.

**Materiali del centro**
- **Pietra**: calcarenite locale; portali di pietra; balconi di ferro battuto. Il "tufo" di Favignana è una calcarenite chiara e compatta da costruzione. Nella provincia si cava il marmo Perlato di Custonaci.
- **Tetti**: uno studio dell'Università di Palermo censisce in provincia tetti a falde con coppi e tegole marsigliesi (circa 70 edifici). La parte coperta a falde nel centro di Trapani è da verificare su ortofoto.
- **Acqua**: serbatoi d'acqua sulle coperture, tolti di recente ai Cappuccinelli. Con la crisi idrica del 2025 sono emerse migliaia di case senza una cisterna adeguata.
- **Persiane** in foto: grigio-verde, oliva o marrone.

**Luce**
- L'appalto del 2023 (17 milioni) sostituisce tutti i corpi illuminanti, comprese le «lanterne artistiche» del centro: 242 pali di tipo storico sostituiti, 44 grandi pali del porto e di Piazza Vittorio Emanuele restaurati.
- Il modello più frequente in foto è una lanterna classica nera su un braccio di ferro a muro, a circa 4–5 m, con luce calda.

**Bordi della penisola**
- **Nord**: le Mura di Tramontana, circa 1 km, dal Mercato del Pesce al Bastione Imperiale e alla Torre di Ligny. Accanto al Mercato una spiaggetta di circa 970 m² [OSM]. Al largo, frangiflutti staccati (`reports/city-map-centro.png`).
- **Ovest**: la Torre di Ligny sugli scogli; il Lazzaretto sull'isolotto di Sant'Antonio, oggi unito alla terraferma.
- **Sud**: il porto e Via Ammiraglio Staiti, con 9 palme da dattero mappate [OSM].

**Fonti:** https://www.openstreetmap.org/way/92449039 · https://www.openstreetmap.org/way/129168244 · https://www.italia.it/it/sicilia/trapani/corso-vittorio-emanuele · https://www.frommers.com/destinations/trapani/things-to-do/ · https://commons.wikimedia.org/wiki/File:Corso_Vittorio_Emanuele_+_Palazzo_Cavarretta_(2545230007).jpg · https://sitotematico.comune.trapani.it/?p=15317 · https://www.openstreetmap.org/way/58288962 · https://www.openstreetmap.org/way/908802179 · https://www.touringclub.it/destinazioni/trapani/vedere/137024-via-garibaldi · https://www.lasiciliainrete.it/en/?p=268758 · https://sitotematico.comune.trapani.it/?p=15620 · https://sitotematico.comune.trapani.it/?p=15349 · https://commons.wikimedia.org/wiki/File:Tp-via-garibaldi.jpg · https://www.openstreetmap.org/way/92449083 · https://commons.wikimedia.org/wiki/File:Trapani_-_Via_Torre_Arsa_-_panoramio_(1).jpg · https://www.balarm.it/news/a-trapani-ci-sono-dei-balconi-a-forma-fallica-la-storia-dei-vecchi-bordelli-della-citta-170184 · https://www.libertylines.it/informazioni-di-viaggio/biglietterie/ · https://www.balarm.it/news/a-piedi-tra-i-vicoli-dell-antico-quartiere-di-san-pietro-un-tour-nella-jureca-di-trapani-168393 · https://qds.it/trapani-recupera-pezzi-importanti-della-citta/ · https://www.balarm.it/news/a-trapani-spunta-una-nuova-porta-sul-mare-dov-e-la-finestra-aperta-sulle-antiche-mura-155861 · https://commons.wikimedia.org/wiki/File:Trapani_-_Via_Boteghelle_-_panoramio.jpg · https://italia.it/en/sicily/trapani/favignana-island · https://blogs.egu.eu/divisions/ts/2026/03/12/tuna-and-tufo-the-geology-and-history-of-the-aegadian-islands-near-sicily/ · https://www.italia.it/it/sicilia/trapani/cave-marmifere · https://iris.unipa.it/retrieve/294f709c-55d8-40d0-a473-ea1e31236c5a/III_Convegno2010.pdf · https://www.mdpi.com/2673-8945/2/2/16/htm · https://www.ilfattoquotidiano.it/2025/11/25/crisi-idrica-trapani-diga-garcia-notizie/8207376/ · https://qds.it/illuminazione-pubblica-trapani-si-rifa-look/ · https://www.italia.it/it/sicilia/trapani/mura-di-tramontana · https://www.openstreetmap.org/way/222377190 · https://it.wikipedia.org/wiki/Lazzaretto_di_Trapani

### 3.2 Città dell'Ottocento

- **Il piano del 1869** (Adragna Vairo e Talotti) disegna una maglia a scacchiera verso Erice. Gli edifici sono eclettici, soprattutto neoclassici; ci sono decori liberty (per esempio in Via Fardella 16).
- **Piazza Vittorio Emanuele**:
  - poligono OSM di 130 × 120 m, carreggiate comprese;
  - Fontana del Tritone: vasca ottagonale del 1890 di circa 19,4 m, gruppo in bronzo di Domenico Li Muli (1951);
  - statua di Vittorio Emanuele II di Duprè (1882).
- **Villa Margherita**:
  - circa 21.000 m² (225 × 98 m); alberi piantati dal 1878, aperta nel 1889;
  - 4 ingressi, laghetto con cigni, voliere, 5 colonne doriche dell'ex Teatro Garibaldi;
  - Teatro Giuseppe Di Stefano fino a 2.500 persone; cancellata di ferro battuto;
  - verde:
    - Ficus macrophylla nel Piazzale dei Ficus;
    - un filare di Ficus microcarpa sul perimetro;
    - 2 araucarie;
    - un viale di palme delle Canarie, in parte abbattute per malattia;
  - un'altra fonte cita pini, oleandri, dracene e palme da dattero, e le fonti non concordano sulla specie dei ficus.
- **Piazza Vittorio Veneto**:
  - Palazzo D'Alì (1876–1904, municipio dal 1948): bugnato liscio sotto, archi incassati e lesene ioniche sopra;
  - Palazzo delle Poste (La Grassa, 1924–27);
  - in piazza 13 eritrine e 3 palme.
- **Via Osorio**: circa 280 m, larga circa 12 m. **Corso Italia**: circa 405 m, larga 13–16 m [OSM, derivato].

**Fonti:** https://www.balarm.it/eventi/le-visite-alla-sede-dell-ordine-degli-architetti-tra-neoclassicismo-e-l-originale-liberty-trapanese-107241 · https://www.openstreetmap.org/way/58294780 · https://www.openstreetmap.org/way/561245814 · https://trapanistruzioniperluso.com/fontana-del-tritone-trapani/ · https://en.wikipedia.org/wiki/Fontana_del_Tritone_(Trapani) · https://it.wikipedia.org/wiki/Villa_Margherita_(Trapani) · https://www.openstreetmap.org/way/58288977 · https://trapaniedintorni.altervista.org/villa-margherita-a-trapani-un-teatro-nel-verde/ · https://www.lasiciliainrete.it/en/?p=268799 · https://www.enjoysicilia.it/en/trapani-isole-egadi/trapani/villa-regina-margherita-trapani/ · https://it.wikipedia.org/wiki/Palazzo_D%27Al%C3%AC · https://comune.trapani.it/luogo/palazzo-dali/ · https://qds.it/emergenze-ordinario-potatura-alberi-trapani/ · https://amicimuseopepoli.altervista.org/trapani-liberty/passeggiata-09/passeggiata-09.htm

### 3.3 Città del Novecento

- **Via Giovanbattista Fardella**:
  - doppia carreggiata di circa 1,35 km da Piazza Vittorio Emanuele, 2 corsie per senso, zona 30 [OSM]; 2.699 m in tutto nel dataset [report];
  - larghezza tra le facciate: 28,7 m (p10 26,9) [derivato];
  - in foto:
    - spartitraffico centrale con un vialetto lastricato e un filare di grandi sempreverdi a chioma densa (sembrano ficus; specie da verificare);
    - auto in sosta ai bordi;
    - condomini di 4–6 piani degli anni '50–'70 accanto a case ottocentesche gialle di 2–3 piani;
    - in un altro tratto, palme e condomini color pastello di 5–8 piani con balconi continui.
- **Tratti comuni dei condomini del dopoguerra** [oss.]:
  - balconi continui a sbalzo e tapparelle avvolgibili;
  - rivestimenti al piano terra e negozi con saracinesca;
  - terrazze con torrini delle scale, antenne e serbatoi.

**Fonti:** https://www.openstreetmap.org/way/563264801 · https://commons.wikimedia.org/wiki/File:Trapani_-_Via_Giovanni_Battista_Fardella_-_panoramio.jpg · https://commons.wikimedia.org/wiki/File:Main_street_in_Trapani,_Sicily_(Italy)_-_panoramio.jpg

### 3.4 Periferie

- **Cappuccinelli** (INA-Casa, progetto di Michele Valori, concorso del 1956, costruito negli anni '60):
  - case duplex a corte in blocchi di 2 piani, con portici e un solo edificio alto;
  - cemento armato con doppia muratura di calcarenite;
  - a circa 150 m dal mare, esposto al maestrale.
- **Fontanelle Sud**: case popolari IACP con le verande.
- **Villa Rosina**: nata alla fine degli anni '60 da una lottizzazione abusiva; circa 7.000 abitanti; fognature incomplete.
- **Fontanelle, Sant'Alberto, Borgo Annunziata**: piani da verificare. Stima: 4–7 piani per le case popolari, 1–4 a Villa Rosina.

**Fonti:** https://www.mdpi.com/2673-8945/2/2/16/htm · https://livesicilia.it/paura-trapani-crolla-veranda-palazzo-famiglie-evacuate/ · https://qds.it/trapani-avviato-nuovo-piano-villa-rosina/

### 3.5 Casa Santa e lungomare (comune di Erice)

- **Casa Santa** è una frazione di Erice saldata a Trapani e ospita la stazione bassa della funivia. In foto: condomini di 8–9 piani con balconi continui e palme nelle aiuole.
- **Lungomare Dante Alighieri**:
  - circa 2,77 km in OSM, 2 corsie; il tratto da Via Pallante al confine con Erice misura circa 2,14 km [OSM];
  - pista ciclopedonale recente;
  - verso il mare, in foto: parapetto con pilastrini di pietra e ringhiera, una fascia rossa, la scogliera sotto.

> **Stato (v0.11.0)**: fatto dal Bastione Conca fino a dove OSM ha il muro di sostegno (1.209 m), con `Lungomare` e la balaustra in Blockbench (ST-10), confrontato con le foto di Commons. Più a nord la strada prosegue larga ma senza muro nei dati: lì il parapetto manca ancora.
- **Spiaggia di San Giuliano**: sabbia e acqua bassa; circa 60.300 m² su circa 1,2 km, larga in media circa 50 m [derivato].

**Fonti:** https://it.wikipedia.org/wiki/Erice · https://commons.wikimedia.org/wiki/File:Erice_-_Casa_Santa.jpg · https://www.openstreetmap.org/way/435997296 · https://comune.trapani.it/wp-content/uploads/2025/07/SU_DET_ORDS_T_51_2025.pdf · https://commons.wikimedia.org/wiki/File:Trapani_-_Via_Dante_Alighieri_-_panoramio_(6).jpg · https://www.beachatlas.com/it/erice · https://www.openstreetmap.org/way/196252682

### 3.6 Porto

- **Flotta e impianti**: 142 pescherecci (2.805 tonnellate di stazza lorda), 2 bacini di carenaggio, 8 scali d'alaggio.
- **Accosti** (dati provvisori, ottobre 2026):
  - lunghezze: Sanità Est 110 m, Garibaldi 140 m, Sanità Ovest 89 m, Ronciglio Ovest 132 m, Marinella 134 m;
  - pescaggio: 8 m a Sanità Est e Garibaldi, 6 m negli altri.
- **Lavori del 2026**:
  - a marzo ha riaperto la banchina di levante del molo Sanità (circa 158 m), per i traghetti delle Egadi e di Pantelleria e per le crociere;
  - fondali: circa −10 m nel bacino interno, −11 m nell'avamporto;
  - le banchine Ronciglio e Isolella servono le portacontainer.
- **In OSM** [OSM-scan]: 35 moli, 9 frangiflutti, 3 gru, 1 faro, 6 fanali, 11 punti per la nautica da diporto.
- **Colore del mare**: da verificare. Stima: turchese sulle sabbie basse, blu scuro al largo, grigio-verde nel porto.

**Fonti:** https://it.wikipedia.org/wiki/Trapani · https://regione.sicilia.it/index%2Ephp/system/files/2026-10/Allegato_B_Elenco%20degli%20approdi%20e%20principali%20dati%20sintetici%20%281%29.pdf · https://www.balarm.it/news/trapani-punta-sul-turismo-via-mare-nuovo-molo-per-i-traghetti-e-le-crociere-164420

### 3.7 Saline

- **Estensione**: circa 1.000 ha secondo il WWF (700 in zona A, 300 in zona B), 910,6 ha secondo Wikipedia; 229 specie di uccelli.
- **Colori delle vasche**: le *fridde* sono blu, le *ruffiane* rosa tenue, le *caure* rosa intenso per l'alga *Dunaliella salina*, le *caselle* di cristallizzazione bianche.
- **Raccolta e cumuli**: il sale si raccoglie a luglio–agosto, a volte anche a settembre; i cumuli sono coperti di tegole rosse.
- **Mulini**:
  - torre a tronco di cono, cupola conica, sei pale trapezoidali di legno con le vele; pale di circa 4 m;
  - muratura di tufo di Favignana coperta da una malta chiara;
  - il mulino d'Infersa (Marsala, fuori regione) sfiora i 13 m;
  - il Mulino Maria Stella (XIX secolo) è oggi un centro visite;
  - in OSM i mulini sono 7.

**Fonti:** https://wwfsalineditrapani.it/la-riserva/?lang=en · https://it.wikipedia.org/wiki/Riserva_naturale_orientata_Saline_di_Trapani_e_Paceco · https://www.scaminando.it/2026/06/17/le-saline-di-trapani-ed-il-ciclo-del-rosa/ · https://www.italia.it/it/sicilia/trapani/saline-di-trapani · https://www.fondazioneslowfood.com/it/presidi-slow-food/sale-marino-di-trapani/ · https://aiams.eu/mill/saline-ettore-e-infersa/ · https://www.myrrha.it/sale-saline-mulini-a-vento-a-trapani-di-gaia-bay-rossi-numero-14-maggio-2019/ · https://www.salineculcasi.it/it/blog/curiosita/i-mulini-a-vento-delle-saline-di-trapani-a-cosa-servono · https://www.openstreetmap.org/node/7878670879

### 3.8 Erice e l'orizzonte

- **Monte Erice**: 751 m. La vetta è a 6,8 km da Piazza Vittorio Emanuele (verso est-nord-est) e a 8,5 km dalla Torre di Ligny (calcolo su coordinate OSM). Da Trapani il castello appare circa 5–6° sopra l'orizzonte (calcolo).
- **Erice nel gioco**: è dentro la regione generata, intorno a x +6.450 e z −2.100 (calcolo), ma è piatta a Y 64.
- **Mura elimo-puniche**: circa 800 m conservati, con le porte Trapani, Carmine e Spada, tra 682 e 727 m di quota.
- **Monumenti in vetta**: il Castello di Venere è collegato da un ponte levatoio alle Torri del Balio; la Torretta Pepoli è in stile liberty, su 4 livelli.
- **Vie**:
  - le più antiche sono di soli ciottoli;
  - quelle dell'Ottocento (ingegner Varjo) hanno lastre levigate che incorniciano i ciottoli;
  - in foto: riquadri chiari di circa 60–80 cm riempiti di ciottoli grigio scuro, tra muri di pietrame grigio-beige.
- **Funivia**: circa 3 km, 663 m di dislivello, circa 11 minuti; stazioni a 40 m (Via Capua) e a 703 m ([TRAPANI.md](TRAPANI.md)).
- **Orizzonte** (distanze dalla Torre di Ligny):

| Rilievo | Quota | Distanza e direzione |
|---|---|---|
| Levanzo, Pizzo del Monaco | 270–278 m | 14,8 km a ovest |
| Favignana, Monte Santa Caterina | 314 m | 19,2 km a sud-ovest |
| Marettimo, Pizzo Falcone | 686 m | 39,2 km a ovest |
| Monte Cofano | 657 m | 16,5 km a nord-est |

**Fonti:** https://it.wikipedia.org/wiki/Monte_Erice · https://www.openstreetmap.org/node/26862839 · https://en.wikipedia.org/wiki/Elymian-Punic_Walls_of_Erice · https://bestoftrapani.altervista.org/?p=1179 · https://www.italia.it/en/sicilia/erice/cultural-places/castello-di-venere · https://www.italia.it/it/sicilia/trapani/giardino-del-balio · https://www.europamundo.com/eng/city_tips.aspx?id=316 · https://commons.wikimedia.org/wiki/File:Cobbled_street_of_Erice._(_Explored_)_-_Flickr_-_Oneterry_AKA_Terry_Kearney.jpg · https://www.balarm.it/news/cosa-vedi-da-una-delle-piu-belle-funivie-del-mediterraneo-15-minuti-di-adrenalina-pura-140262 · https://it.wikipedia.org/wiki/Favignana_(isola) · https://it.wikipedia.org/wiki/Levanzo · https://it.wikipedia.org/wiki/Marettimo · https://it.wikipedia.org/wiki/Isole_Egadi

### 3.9 Verde urbano

- **In OSM** [OSM-scan] il riquadro urbano ha 536 alberi singoli e 31 filari.

| Genere o specie | Esemplari mappati |
|---|---:|
| *Erythrina* (eritrina) | 265 |
| *Olea europaea* (olivo) | 51 |
| *Washingtonia* (25 *filifera*, 2 *robusta*, 9 senza specie) | 36 |
| *Phoenix* (23 *dactylifera*, 4 *canariensis*) | 27 |
| *Ficus* (di cui 2 *elastica*) | 14 |
| *Lagunaria* | 4 |
| *Pinus* | 3 |
| *Nerium oleander* (oleandro) | 2 |
| *Bougainvillea* | 2 |
| *Jacaranda*, *Tamarix*, *Pittosporum* | 1 ciascuno |

- **L'eritrina è l'albero tipico delle strade di Trapani**: esemplari di oltre 130 anni in Viale Duca d'Aosta e in Via S. Calvino; 114 lungo Viale Regina Elena [OSM]; 13 in Piazza Vittorio Veneto.
- **Erba**: a luglio cadono 3,3 mm di pioggia, quindi d'estate prati e incolti non irrigati sono secchi e gialli [stima dal clima].

**Fonti:** https://qds.it/verde-pubblico-trapani-ora-fare-pulizia/ · https://qds.it/emergenze-ordinario-potatura-alberi-trapani/ · https://it.wikipedia.org/wiki/Trapani

### 3.10 Clima e luce

- **Stazione di Birgi, medie 1971–2000**:
  - temperatura: 17,7 °C di media annua, 25,5 °C ad agosto; 41 giorni l'anno sopra i 30 °C;
  - pioggia: 495,7 mm l'anno, 3,3 mm a luglio;
  - umidità relativa: 77,5%.
- **Medie 1961–1990**:
  - sole: 7,3 ore al giorno (11,2 a luglio, 4,1 a dicembre), cioè circa 2.650 ore l'anno (calcolo);
  - vento medio: 5,5 m/s;
  - vento dominante: da ovest d'inverno, da nord d'estate, da sud-est a febbraio, ottobre e novembre.
- **Scirocco**: il cielo diventa lattiginoso e giallastro [stima].

**Fonti:** https://it.wikipedia.org/wiki/Trapani · https://it.wikipedia.org/wiki/Stazione_meteorologica_di_Trapani_Birgi · https://va.mite.gov.it/File/Documento/97956

---

## 4. Monumenti

> **Stato (v0.11.0)**: tutti i monumenti della tabella hanno una pianta propria in `world/gen/monument` (Torre di Ligny e Mercato del Pesce in `LignyTower` e `FishMarket`, il camminamento delle Mura in `WallWalk`), mulini delle saline e bastioni compresi. La colonna «Oggi nel gioco» descrive la versione 0.10.0. In più, fuori dalla tabella: il **PalaIlio** (`Palasport`), le quattro edicole e il chiosco della granita (`Chiosco`).

Regole per tutti i monumenti:
- **Ingombro OSM**: rettangolo minimo calcolato sulla geometria OSM; descrive la mappa, non un rilievo.
- **Altezze**: quasi nessuna è pubblicata. Vanno misurate con il LiDAR (TF-15) prima di costruire.
- **Metodo** (TF-19):
  - una struttura fatta con il kit (TF-7, TF-8) sull'impronta OSM, salvata come struttura e piazzata dal generatore;
  - ornamenti come modelli `.bbmodel` in Blockbench. Il server MCP rifiuta gli elementi fuori dall'intervallo −16…32, quindi i pezzi più grandi di 3 × 3 × 3 blocchi si dividono su più blocchi o si mostrano con entità display: al massimo 50 in città (BLOCCHI_ARREDI_PERSONAGGI §2.9).
- **Statue sacre**: le statue di santi su facciate e chiese restano figure stilizzate, senza immagini sacre (regola di BLOCCHI_ARREDI_PERSONAGGI).

| Monumento | Misure e forma vere | Fonti | Oggi nel gioco | Cosa fare |
|---|---|---|---|---|
| **Torre di Ligny** (1671) | Pianta quadrata, ingombro OSM 13,1 × 13,0 m. Muri a scarpa che si restringono verso l'alto; 4 garitte di muratura; tufo di Favignana; terrazzo con balaustra all'altezza della vita; museo su due piani. Sorge sugli scogli, con un viale e una spiaggetta. Altezza «circa 12 m» (fonte debole) | M1–M6 | prisma di arenaria alto 17 m con i merli, su un prato con muretti di pietra (03); pareti a gradini | Struttura con scarpa, garitte, balaustra, porta e finestre del museo. Intorno lastricato e scogli di calcarenite (MA-01), non prato. Altezza dal LiDAR |
| **Colombaia** (Torre Peliade) | Torre ottagonale alta 32 m (FAI; 37,5 secondo icastelli) su 4 piani: il primo è una cisterna, l'ultimo ha una volta stellare. Diametro storico 8 canne, circa 16,5 m (conversione da verificare). Bastione a punta e fortezza quasi ellittica con terrazze piane. Ingombro OSM 88 × 72 m con due cortili (50 × 18 e 35 × 17 m); banchina davanti; isola di 6,3 ha senza collegamento a terra. Restauro PNRR in corso ([TRAPANI.md](TRAPANI.md)) | M7–M11 | ottagono largo 13 con fasce di vetro; un muro merlato alto 10 blocchi su tutta l'impronta e un cortile vuoto (04) | Struttura: torre con lato da misurare, fortezza con corpi di fabbrica veri e terrazze, i due cortili, la banchina. Niente merli continui. Cantiere come stato attuale |
| **Cattedrale di San Lorenzo** | Ingombro OSM 62,4 × 26,5 m. Portico di tre campate con archi a tutto sesto e cancellata (1990). Facciata curva senza coronamento, lesene ioniche, due torri ai lati. Campanile sulla torre destra, con la cuspide di maioliche policrome. Cupola all'incrocio con 4 cupolini e tamburo quadrato fuori. Pietra calcarea bianca alternata a tufo. Tre navate con 6 colonne tuscaniche per lato e volta a botte. Cupola «di maiolica verde» secondo un blog (da verificare) | M12, M13 | prisma di 26 m con falde a gradoni; arenaria con la faccia del creeper sugli angoli | Struttura completa: portico, torri, campanile con cuspide (Blockbench), cupola rotonda con i cupolini (AR-20), interno a tre navate. Altezze di facciata, cupola e campanile dal LiDAR |
| **Anime Sante del Purgatorio** | Ingombro OSM 31,4 × 19,1 m (forse parziale). Facciata a due ordini (1712, Amico) con 12 statue di pietra stuccata. Croce latina, tre navate. Cupola: colore da verificare. In lavori dal 2025; i Misteri sono passati al Collegio ([TRAPANI.md](TRAPANI.md)) | M14, M15 | prisma di 22 m; dentro una sala vuota (05) | Facciata a due ordini con statue stilizzate; cupola; interno in cantiere |
| **Chiesa del Collegio dei Gesuiti** | Ingombro OSM 43,4 × 25,7 m. Tre portali di calcare grigio con colonne e timpani spezzati; telamoni («o arpie») che reggono un secondo ordine di timpani; paraste binate, mascheroni; il portale centrale è più alto. Completata nel 1705 | M16, M17 | prisma di 22 m | Facciata barocca: telamoni, capitelli e mascheroni in Blockbench, portali come pezzi su più blocchi. Interno con le vare astratte (EVENTS) |
| **Palazzo Senatorio** (Cavarretta) | Facciata su tre ordini (Pisano, Palma, 1671–72). Al terzo ordine 3 statue in nicchia (Nolfo, 1700). In cima due «cassoni» con orologio e datario (1827 o 1828, secondo la fonte), con in mezzo aquila e stemma. «In marmo rosa» secondo italia.it, da verificare. Ingombro OSM parziale (12,6 × 12,5 m). Altezza stimata 18–21 m al cornicione | M18, M19 | prisma di quarzo bianco alto 17 m (51) | Facciata a tre ordini con nicchie e statue stilizzate, cassoni con i quadranti, aquila; pietra vera al posto del quarzo |
| **Torre dell'Orologio / Porta Oscura** | Ingombro OSM 7,7 × 4,5 m; «circa 30 m» (fonte turistica debole). Orologio del 1596 (Mennella): quadrante del Sole sopra e Lunario sotto, intarsi di piombo e bordo di «pietra azzurra», marmo della cava Rizzuto. In basso un passaggio ad arco | M20–M23 | prisma di quarzo bianco alto 24 m, un orologio vanilla in cornice su ogni lato libero (`TowerClock`), arco chiuso | Torre di pietra con l'arco aperto sulla strada (TF-5: le strade che passano sotto gli edifici). Quadranti del Sole e della Luna in Blockbench, con le lancette mosse da un renderer o da un display. Cella campanaria |
| **Mura di Tramontana e bastioni** | Circa 1 km, dal Mercato del Pesce al Bastione Imperiale (Fortino di Sant'Anna, primi del '500) e alla Torre di Ligny. Bastioni Conca e Imperiale con grandi cisterne sotto. Bastione Imperiale: ingombro OSM 45,1 × 21,5 m. Spiaggetta sotto le mura; nuova «Porta sul Mare» sotto il Bastione Conca. Altezza sul mare da misurare (stima 4–6 m) | M24–M27 | camminamento a livello della strada, salto di 2 blocchi, muretti di arenaria, scogli grigio-azzurri (59) | TF-20: quota vera dal DTM, parapetto pieno, scogli di calcarenite, spiaggetta, Porta sul Mare, bastioni costruiti |
| **Ex Mercato del Pesce** (Talotti, 1874) | Portici ad archi a tutto sesto disposti a esedra. Ingombro OSM: edificio 68,6 × 29,1 m, piazza 56,3 × 28,6 m. Venere di ghisa, copia della *Venus sortant du bain* di Allegrain (1767), rimossa per un restauro di circa 4 mesi; la data della rimozione è da verificare (sezione 9) | M28–M30 | prisma di arenaria liscia alto 8 m; lo screenshot del 13/12 inquadra un muro | Esedra porticata (quindici archi: dieci sulla curva, cinque nell'ala ovest; altezza stimata su foto circa 10 m), Venere in Blockbench o con un display, vasche del basamento, spiaggetta |
| **Basilica-Santuario dell'Annunziata** | Facciata a salienti, portale ogivale, rosone «a dodici colonnine e archetti incrociati». Campanile barocco quadrangolare (1655–77). Navata unica con 16 colonne. Cappella dei Marinai: cupola emisferica di conci di calcarenite a vista posati ad anelli. Cappella dei Pescatori: cupola ottagonale. Cappella della Madonna: 27 × 8 m. Ingombro OSM 67,1 × 34,2 m | M38, M39 | prisma di 24 m con falde a gradoni e un buco; convento grigio e piatto (06) | Facciata con il rosone in Blockbench (AR-21), campanile, le due cupole. Facciate vere per il convento, oggi Museo Pepoli |
| **Villa Margherita e Piazza Vittorio Emanuele** | Villa: circa 21.000 m² (225 × 98 m), Piazzale dei Ficus, laghetto, voliere, 5 colonne doriche, teatro fino a 2.500 posti, cancellata. Piazza: 130 × 120 m; fontana ottagonale di circa 19,4 m con il Tritone; statua di Vittorio Emanuele II | M33–M37 | parco di prato con querce e palme della giungla; né fontana né statua | Disegno dei viali dalla planimetria OSM; ficus, araucarie e palme (TF-13). Fontana e statue in Blockbench o display |
| **Lazzaretto** (1831–38) | Pianta mistilinea con una grande esedra semicircolare e colonne doriche all'ingresso. Isolotto di Sant'Antonio, oggi unito alla terraferma. Ingombro OSM 91,6 × 76,9 m, 2.607 m² coperti. Sede della Lega Navale | M40, M41 | prisma di 7 m con la palette delle torri | Esedra e colonnato; altezza dal LiDAR |
| **Palazzo della Giudecca** (Ciambra) | Due piani; torre laterale a bugnato «a punta di diamante»; portale ogivale. L'ingombro OSM di 8,7 × 8,6 m è probabilmente la sola torre | M42, M43 | prisma di arenaria tagliata alto 13 m | Bugnato a punta di diamante (AR-07), portale ogivale, corpo basso del palazzo |
| **Palazzo D'Alì** | Eclettico-neoclassico: bugnato liscio al piano terra con portale e balcone; sopra archi incassati a tutto sesto e lesene ioniche. Tre piani secondo il Comune (4 secondo un'altra fonte). Stima 18–20 m | M31, M32 | edificio generico | Facciata dedicata con il kit (bugnato, lesene, archi) |
| **Palazzo delle Poste** (La Grassa, 1924–27) | Tre elevazioni, un intero isolato su un lotto trapezoidale. Archi incassati a sesto acuto, due timpani centinati con ali spiegate, pronao con colonne binate, velario interno di vetro policromo. Ingombro OSM 64,9 × 34,8 m | M45, M46 | edificio generico | Facciata dedicata; il velario come elemento interno |
| **Fontana di Saturno** (1342) | Fontana dei Chiaramonte; statua di marmo aggiunta nel Settecento. Piazzetta di 24,0 × 22,3 m | M44 | assente | Fontana e statua in Blockbench |
| **Chiese minori** | Sant'Agostino: facciata a capanna, rosone trecentesco a 12 colonnine con l'Agnus Dei (OSM 36,9 × 16,5 m). San Domenico: cornice del rosone, campanile dei primi del '400 (47,9 × 21,1 m). San Francesco d'Assisi: cupola di tessere colorate tra due cupolini, portico a due luci. San Pietro: cupola con nervature di tufo, cupolette di ceramica giallo-verde, 5 navate (60,1 × 29,4 m). Santa Maria di Gesù: facciata di tufo, portale ogivale e portale rinascimentale con l'Annunciazione | M51 | prismi di 18 m | Elementi caratteristici: rosoni, cupole, campanili. Il resto con la grammatica delle chiese (TF-5) |
| **Mulini delle saline** (7) | Torre a tronco di cono, cupola conica, sei pale trapezoidali di circa 4 m con vele; tufo coperto di malta chiara; Infersa circa 13 m | M47–M50 | torre di 9 blocchi più un tetto di 4, sei bracci di legno e lana; Maria Stella nel mare (44) | Pale come entità (voce E-69); muratura chiara; argini e vasche intorno (TF-22) |

**Fonti dei monumenti**
- M1 https://it.wikipedia.org/wiki/Torre_di_Ligny
- M2 https://en.wikipedia.org/wiki/Ligny_Tower
- M3 https://www.balarm.it/news/e-in-sicilia-sullo-scogghiu-du-malu-cunsigghiu-la-torre-col-nome-di-un-principe-144144
- M4 https://www.outdooractive.com/en/poi/trapani/torre-di-ligny/804271864/ e https://cultura.gov.it/luogo/museo-preistorico
- M5 https://trapanioggi.it/torre-di-ligny-conosciamo-davvero-il-simbolo-di-trapani/ (fonte debole)
- M6 https://www.openstreetmap.org/way/560977864
- M7 https://fondoambiente.it/luoghi/isola-della-colombaia
- M8 https://www.icastelli.it/it/sicilia/trapani/trapani/castello-della-colombara-o-colombaia
- M9 https://www.trapaninostra.it/wp/2009/06/01/salviamo-la-colombaia/ e https://it.wikipedia.org/wiki/Canna_(unit%C3%A0_di_misura)
- M10 https://www.openstreetmap.org/relation/1541399 e https://www.openstreetmap.org/way/10364816
- M11 https://www.balarm.it/eventi/in-barca-sull-isoletta-per-scoprire-l-antico-carcere-le-visite-del-castello-della-colombaia-di-trapani-107256
- M12 https://it.cathopedia.org/wiki/Cattedrale_di_San_Lorenzo_Martire_(Trapani) e https://ablogaboutsicily.wordpress.com/tag/un-giorno/ (per il colore della cupola)
- M13 https://www.openstreetmap.org/way/105137673
- M14 https://it.wikipedia.org/wiki/Chiesa_delle_Anime_del_Purgatorio_(Trapani)
- M15 https://www.openstreetmap.org/way/128961992
- M16 https://it.wikipedia.org/wiki/Chiesa_del_collegio_dei_Gesuiti
- M17 https://www.openstreetmap.org/way/105139132
- M18 https://it.wikipedia.org/wiki/Palazzo_Senatorio_(Trapani) e http://www.trapaniup.it/web/index.asp?pag=poi_sng&poi=42
- M19 https://www.lasiciliainrete.it/en/directory-tangibili/listing/palazzo-senatorio-palazzo-cavarretta/ e https://www.openstreetmap.org/way/153219933
- M20 https://culturama.it/porta-oscura-torre-dellorologio/ (fonte debole)
- M21 http://www.uritrapani.it/torre-oscura/
- M22 https://www.enjoysicilia.it/it/trapani-isole-egadi/trapani/porta-oscura-trapani/
- M23 https://www.openstreetmap.org/way/153219925
- M24 https://www.italia.it/it/sicilia/trapani/mura-di-tramontana
- M25 https://fondoambiente.it/luoghi/bastione-conca-mura-di-tramontana-bastione-imperiale-o-di-s-anna
- M26 https://www.openstreetmap.org/way/105131380
- M27 https://www.balarm.it/news/a-trapani-spunta-una-nuova-porta-sul-mare-dov-e-la-finestra-aperta-sulle-antiche-mura-155861
- M28 https://comune.trapani.it/luogo/piazza-ex-mercato-del-pesce/ ; archi contati su https://commons.wikimedia.org/wiki/File:Trapani_-_Piazza_Mercato_Del_Pesce_-_panoramio_(1).jpg (A. Albini, 2016, CC BY-SA 3.0) e facciata su https://commons.wikimedia.org/wiki/File:Piazza_mercato_del_pesce_-_1960_(Trapani).jpg : dieci archi nell'esedra, che con i 41,5 m del lato concavo in OSM fanno 4,15 m per arcata; l'ala ovest, 20,4 m, ne porta altri cinque (calcolo). Foto usate solo come riferimento, niente è copiato nella mod
- M29 https://www.trapanisi.it/trapani-rimossa-la-venere-da-piazza-ex-mercato-del-pesce-parte-il-restauro-video/
- M30 https://www.openstreetmap.org/way/105951262 e https://www.openstreetmap.org/way/711547477
- M31 https://comune.trapani.it/luogo/palazzo-dali/
- M32 https://it.wikipedia.org/wiki/Palazzo_D%27Al%C3%AC
- M33 https://it.wikipedia.org/wiki/Villa_Margherita_(Trapani)
- M34 https://trapaniedintorni.altervista.org/villa-margherita-a-trapani-un-teatro-nel-verde/
- M35 https://www.openstreetmap.org/way/58288977
- M36 https://trapanistruzioniperluso.com/fontana-del-tritone-trapani/
- M37 https://www.openstreetmap.org/way/58294780 e https://www.openstreetmap.org/way/561245814
- M38 https://it.cathopedia.org/wiki/Basilica_di_Maria_Santissima_Annunziata_(Trapani)
- M39 https://www.openstreetmap.org/way/105440790
- M40 https://it.wikipedia.org/wiki/Lazzaretto_di_Trapani
- M41 https://www.openstreetmap.org/way/105354565
- M42 https://it.wikipedia.org/wiki/Palazzo_della_Giudecca
- M43 https://www.openstreetmap.org/way/153216231
- M44 https://www.enjoysicilia.it/en/trapani-isole-egadi/trapani/fontana-di-saturno-a-trapani/ e https://www.openstreetmap.org/way/1122939710
- M45 https://amicimuseopepoli.altervista.org/trapani-liberty/passeggiata-09/passeggiata-09.htm
- M46 https://www.openstreetmap.org/way/105517673
- M47 https://aiams.eu/mill/saline-ettore-e-infersa/
- M48 https://www.myrrha.it/sale-saline-mulini-a-vento-a-trapani-di-gaia-bay-rossi-numero-14-maggio-2019/
- M49 https://www.salineculcasi.it/it/blog/curiosita/i-mulini-a-vento-delle-saline-di-trapani-a-cosa-servono
- M50 https://it.wikipedia.org/wiki/Riserva_naturale_orientata_Saline_di_Trapani_e_Paceco
- M51 https://it.wikipedia.org/wiki/Chiesa_di_Sant%27Agostino_(Trapani) · https://it.wikipedia.org/wiki/Chiesa_di_San_Domenico_(Trapani) · https://it.wikipedia.org/wiki/Chiesa_di_San_Francesco_d%27Assisi_(Trapani) · https://it.wikipedia.org/wiki/Chiesa_di_San_Pietro_(Trapani) · https://it.wikipedia.org/wiki/Chiesa_di_Santa_Maria_di_Ges%C3%B9_(Trapani)

---

## 5. Materiali e colori

**Come leggere la tabella**
- **Colori**: i codici esadecimali sono **indicativi**. Non esiste un piano del colore pubblicato; vanno tarati su foto con licenza libera, scattate con luce diurna e senza filtri.
- **Ripiego vanilla**: è il blocco del gioco base meno sbagliato, da usare finché manca la texture nuova.
- **Id proposti**: vanno nella categoria `materiali` della feature `arredi` (BLOCCHI_ARREDI_PERSONAGGI §6.3).
- **Densità**: 16 texel per metro, come il vanilla.
- **Varianti**: almeno 3 per blocco, scelte dal blockstate, così le superfici non si ripetono.

| # | Materiale o colore | Dove | Colore indicativo | Oggi nel gioco | Ripiego vanilla | Texture o blocco nuovo |
|---|---|---|---|---|---|---|
| 1 | Intonaco giallo ocra | Corso, Via Torrearsa, Ottocento | #D6AE6B | terracotta gialla (troppo scura e satura) | arenaria liscia | `intonaco_ocra` |
| 2 | Intonaco paglierino, sabbia | centro, Ottocento | #E4CE95 | arenaria liscia | arenaria liscia | `intonaco_paglierino` |
| 3 | Intonaco crema, avorio | Corso, Casa Santa | #EDE3CB | terracotta "bianca" rosata | quarzo liscio | `intonaco_crema` |
| 4 | Intonaco rosa antico, pesca | Via Garibaldi, condomini color pastello | #E0B39A | terracotta "bianca" | terracotta "bianca" | `intonaco_rosa` |
| 5 | Bianco calce | case basse, periferie | #F0ECE3 | cemento bianco (azzurrino) | calcite | `intonaco_bianco` |
| 6 | Terra di Siena chiara (accento raro) | pochi palazzi | #C4895C | terracotta arancione (troppo accesa) | — | `intonaco_siena` |
| 7 | Calcarenite (tufo) in conci a vista | chiese, mura, Ligny, Colombaia, mulini, cornici e lesene | fresca #CDA96C, dilavata #B59D74 | arenaria a strisce, arenaria tagliata | arenaria tagliata | `tufo_conci` (conci 50 × 25 cm), `tufo_conci_dilavato`, `tufo_alveolato` (erosione a nido d'ape vicino al mare, [oss.]) |
| 8 | Pietra grigia | zoccoli, portali, cornici, gradini | #8F8C86 | mattoni di pietra | andesite levigata | `pietra_grigia` (bocciardata), `pietra_grigia_liscia` |
| 9 | Calcare bianco delle cave trapanesi | Cattedrale | #E6DFCF | arenaria liscia | calcite | `calcare_bianco` |
| 10 | Marmo Perlato di Custonaci | soglie, androni, fontane, interni | #E1D2BA | quarzo | quarzo liscio | `marmo_perlato` |
| 11 | Lastre grigie (OSM `paving_stones`) | Corso, Via Torrearsa, piazze | #A09E98 | andesite levigata a quadrotti di 1 m | — | `lastre_grigie` (2 × 2 lastre per blocco, posate sfalsate) |
| 12 | Basole (OSM `sett`) | Via Garibaldi, vicoli | #8E8B84 | andesite levigata | — | `basole`, `basole_diagonale` |
| 13 | Ciottoli e riquadri | gradinate, Erice | ciottoli #6E6A64, lastre #C9C3B6 | — | ciottolato | `ciottoli`, `riquadri_erice` |
| 14 | Asfalto | città nuova | #55585B, con grana | cemento grigio (#36393D, troppo scuro e uniforme) | — | `asfalto`, `asfalto_rattoppato` |
| 15 | Marciapiede e cordolo | città nuova | lastre #B8B3A8, cordolo #9A978F | pietra liscia | pietra liscia | `marciapiede_lastre`, `cordolo` |
| 16 | Coppi | chiese, palazzi, Erice, campagna | nuovi #B4643E, vecchi #9C6A4E | blocchi pieni di terracotta a gradoni | terracotta | `coppi` (blocco, scala, lastra, colmo) |
| 17 | Maiolica verde a squame | cupole (quali, è da verificare) | #2F8A6B | — | prismarino (troppo azzurro) | `maiolica_verde` |
| 18 | Maiolica policroma | cuspide del campanile della Cattedrale; cupolette giallo-verdi di San Pietro | giallo #E5B638, verde #3E8B5B, blu #2C5BA6, bianco #F1ECDF (palette di BLOCCHI_ARREDI §3.0) | — | terracotte smaltate (disegni sbagliati) | `maiolica_policroma` |
| 19 | Intonaco del dopoguerra, klinker, graniglia | condomini 1950–80 | pastello #E6D7B8, #D9C2A6, #C9D2C9; klinker #9A5A3E | cemento, quarzo | — | `intonaco_graffiato_*`, `klinker` |
| 20 | Mattoni forati e cemento grezzo | case non finite di periferia | #B5734E, #9C9C96 | — | — | `mattoni_forati`, `cemento_grezzo` |
| 21 | Pietra di Erice | borgo di Erice | grigio-beige #A39C8E | — | — | `pietra_erice` (pietrame) |
| 22 | Scogli di calcarenite | costa nord, Ligny, piede delle mura | #B9A47C con macchie #6F6656 | pietra, andesite, ciottoli, tufo (grigio-azzurri) | — | `calcarenite_scoglio` |
| 23 | Persiane, ferro battuto, portoni | finestre, ringhiere, ingressi | persiana #3E5A44, #6E765F, #5A3F2C; ferro #252525; portone #5B3B24 o #2F4A3B | — | — | voci E-20 … E-25 di BLOCCHI_ARREDI |
| 24 | Mare basso | San Giuliano, costa nord | #3FBFC6 | #1F86D6 ovunque | — | bioma «mare basso» |
| 25 | Mare aperto | al largo | #1C5C9C | idem | — | bioma «mare aperto» |
| 26 | Acqua del porto | bacini | #2E6C73 | idem | — | bioma «porto» |
| 27 | Saline | *fridde*, *ruffiane*, *caure*, *caselle* | #4D8FB5, #E7BCC3, #D8879C; sale #F4F1EA | acqua blu su cemento bianco | — | 3 biomi delle saline e il blocco `sale` |
| 28 | Erba d'estate | incolti, aiuole non irrigate | #BDB06C | verde brillante tutto l'anno | erba secca vanilla | colore dell'erba nel bioma |
| 29 | Cielo d'estate e con lo scirocco | — | #9CC3EB e #D8CBA3 | #6EA2FF | — | attributi del bioma e meteo (TF-25) |
| 30 | Luce dei lampioni | — | #FFD6A1 (circa 3000 K, stima) | lanterna | lanterna | — |

**Blocchi da togliere dalla città**
- **Arenaria cesellata** (`CHISELED_SANDSTONE`): la faccia del creeper sulle chiese e sul Palazzo della Giudecca.
- **Arenaria e arenaria tagliata usate come intonaco**: hanno le strisce orizzontali.
- **Terracotta arancione e terracotta "bianca" usate come intonaco**: la prima è troppo satura, la seconda rosata.
- **Quarzo liscio** sul Palazzo Senatorio e sulla Torre dell'Orologio.
- **Vetro pieno usato come finestra.**
- **Pavimenti e terrazze**:
  - andesite levigata usata come basolato;
  - cemento grigio usato come asfalto;
  - pietra liscia per marciapiedi e terrazze.
- **Mattoni di pietra** come zoccolo dei palazzi e come banchina.
- **Querce e legno della giungla** come alberi.
- **Lana bianca e legno di abete** per le vele dei mulini (voce E-69).

---

## 6. Arredo urbano e interni (elenco)

### 6.1 Già nel catalogo di BLOCCHI_ARREDI_PERSONAGGI.md (non ripetuto qui)

- **Esterni** (sezioni 4.1–4.8, voci E-01–E-70):
  - luce: lampione storico, lanterna a muro, grandi pali, pali stradali, lampione del lungomare;
  - panchine, vasi di gerani, fioriere, fontanelle, cestini, cassonetti, paletti, rastrelliere;
  - facciate: ringhiera a petto d'oca, lastra del balcone con le mensole scolpite, ringhiera dritta, persiana, portone, portoncino, saracinesca, tenda da sole, citofono, targhe, cassetta delle lettere, serbatoio sul tetto, antenna, stendino, condizionatore, edicola votiva;
  - insegne, cartelli, paline, semafori;
  - commercio di strada; porto (bitte e barche); spiaggia; saline (cumuli, tegole, mulino).
- **Piazzamento degli esterni**: sezione 7.3. Dice, per esempio:
  - lampioni ogni 18–25 blocchi nel centro e ogni 25–30 nella città nuova;
  - bitte ogni 8 blocchi sulle banchine;
  - persiane ai lati di ogni finestra, aperte nel 70% dei casi.
- **Interni** (sezione 3, voci I-01–I-96): bar e pasticceria, panificio, pescheria e alimentari, tabaccheria, farmacia e botteghe, ristorante, circolo, casa trapanese (cementine, maioliche, cucina in muratura), uffici pubblici, redazione e bene confiscato, chiesa (solo arredi decorativi). Il piano di piazzamento è `InteriorPlan` (sezione 7.2).

### 6.2 Cosa aggiunge questo studio: pezzi architettonici, strada, verde, costa

Valgono le stesse regole dell'altro studio: misure reali, 16 px per metro, modelli JSON per tutto ciò che sta fermo.

**Facciate e tetti (AR)**

Tutte le misure di questa tabella sono stime da verificare sulle foto.

| # | Pezzo | Misura | Forma |
|---|---|---|---|
| AR-01 | Cornice di finestra o porta in pietra (stipiti e architrave) | fascia di 15–20 cm, sporgenza 3–5 cm | modello JSON per aperture 1 × 2 e 1 × 3 |
| AR-02 | Davanzale | sporge 6 cm, spesso 5 cm | modello JSON |
| AR-03 | Marcapiano | alto 20–30 cm, sporge circa 10 cm | modello JSON: tratti dritti e angoli |
| AR-04 | Cornicione di coronamento modanato | alto 50–80 cm, sporge 40–60 cm | modello JSON: dritto, angolo esterno, angolo interno |
| AR-05 | Lesena con base e capitello (tuscanico, ionico, corinzio stilizzato) | larga 50–60 cm, rilievo 5–10 cm | modello JSON impilabile |
| AR-06 | Bugnato liscio e cantonali | fasce di 50 cm | blocco pieno con varianti |
| AR-07 | Bugna a punta di diamante (Palazzo della Giudecca) | bugne di 50 × 50 cm a piramide | modello JSON, 4 bugne per faccia |
| AR-08 | Balaustra di pietra a colonnine | modulo di 100 × 100 cm | modello JSON |
| AR-09 | Arco di pietra a tutto sesto o ribassato per portoni e botteghe | luce di 2–3 m | modello su più blocchi (3 × 2) |
| AR-10 | Portale barocco con timpano spezzato (Collegio, palazzi del Corso) | circa 3 × 5 m | modello su più blocchi |
| AR-11 | Finestra con telaio e vetro arretrato di 4 px nel muro; porta-finestra; vetrina di bottega | 1 × 2; 1 × 3; 2–3 × 3 | modello JSON, al posto del vetro pieno |
| AR-12 | Tapparella con cassonetto (aperta, a metà, chiusa) | 1 × 2 | modello JSON con stati |
| AR-13 | Balcone continuo moderno con parapetto di ferro, vetro o muratura | sbalzo 1–1,5 m, parapetto alto 1 m | modelli JSON |
| AR-14 | Veranda di alluminio (balcone chiuso, Fontanelle) | modulo 1 × 3 | modello JSON |
| AR-15 | Ferri d'attesa sui pilastri (case non finite) | pilastro 30 × 30 cm più 4 tondini | modello JSON |
| AR-16 | Tetto di coppi: falda, colmo, gronda col canale | pendenza a scale e lastre, senza gradoni | famiglia di blocchi (pieno, scala, lastra) |
| AR-17 | Copertina del parapetto delle terrazze | lastra di 5 cm | modello JSON |
| AR-18 | Torrino della scala sulla terrazza | circa 3 × 3 × 3 m | struttura generata, con porta |
| AR-19 | Pluviale e grondaia | tubo di 10 cm | modello JSON |
| AR-20 | Cupola e cupolino di maiolica | cupole grandi in blocchi e scale con texture a squame; cupolini e lanternini come modelli fino a 3 × 3 × 3 | blocchi più modelli JSON |
| AR-21 | Rosone (Annunziata, Sant'Agostino) | diametro 3–4 m | modello piatto su più blocchi |
| AR-22 | Quadranti del Sole e della Luna (Torre dell'Orologio) | dimensione da verificare | modello JSON più lancette mosse da un renderer o da un display |
| AR-23 | Statue laiche (Venere, Tritone, Vittorio Emanuele II, Saturno) e figure stilizzate per le facciate sacre | dimensioni da verificare | entità display o modello su più blocchi |
| AR-24 | Cuspide di maiolica del campanile della Cattedrale | da verificare | modello su più blocchi |
| AR-25 | Garitta d'angolo (Torre di Ligny) | circa 1 × 1 × 2 m | modello JSON |

**Strada (ST)**

| # | Pezzo | Note |
|---|---|---|
| ST-01 | Lastre grigie (`paving_stones`) | 2 × 2 lastre per blocco, posa sfalsata |
| ST-02 | Basole a filari (`sett`) | Via Garibaldi |
| ST-03 | Basole in diagonale | vicoli rifatti (Botteghelle) |
| ST-04 | Ciottoli; riquadri di Erice | gradinate; Erice |
| ST-05 | Asfalto | 2 varianti, con toppe — **Fatto** (v0.11.0): una trama e il rattoppo. |
| ST-06 | Segnaletica orizzontale come strato sottile (1 px, come un tappeto) | linee continue e tratteggiate di 12–15 cm, strisce pedonali da 50 cm, stalli bianchi e blu, frecce, «STOP». Al posto dei blocchi pieni di cemento bianco di oggi — **Fatto** (v0.11.0): `Righe`, `RigaBlock`; senza frecce né «STOP». |
| ST-07 | Marciapiede di lastre con cordolo di pietra grigia; scivoli agli attraversamenti | il gradino di 15 cm prima solo dipinto, poi vero (TF-11) |
| ST-08 | Tombini, caditoie, griglie degli alberi | sovrapposti alla superficie — **Fatto** (v0.11.0): tombini, caditoie, formelle degli alberi. |
| ST-09 | Spartitraffico con vialetto lastricato e aiuole | Via Fardella — **Fatto** (v0.11.0): `Viali`, l'aiuola con il bordo; il vialetto no, le foto non lo mostrano. |
| ST-10 | Parapetto del lungomare: pilastrini di pietra e ringhiera; fascia rossa della pista ciclopedonale | dalle foto |
| ST-11 | Parapetto pieno delle Mura di Tramontana | calcarenite con copertina; altezza circa 1 m (stima) |
| ST-12 | Gradinate di pietra | OSM ha 108 tratti di scale [report] |

**Verde (VE)**

Alberi fatti con blocchi propri (tronco e foglie con texture vere e colore fisso, non quello del bioma), più modelli Blockbench per le fronde delle palme.

| # | Albero | Dove | Misure (stima) |
|---|---|---|---|
| VE-01 | Eritrina: chioma larga e rada, tronco grigio, fiori rossi in primavera | i 265 punti OSM, Viale Regina Elena, Piazza Vittorio Veneto, Viale Duca d'Aosta | 8–12 m |
| VE-02 | Ficus macrophylla, con radici aeree e contrafforti | Villa Margherita (anche voce E-12) | 15–20 m, chioma 20–30 m |
| VE-03 | Ficus microcarpa | filari e siepi alte; forse lo spartitraffico di Via Fardella (da verificare) | — — **Fatto** (v0.11.0): i ficus di Via Fardella ci sono, potati piatti; nelle piazze crescono tondi. |
| VE-04 | Washingtonia, palma a ventaglio alta e sottile con il "gonnellino" di foglie secche | punti OSM | 10–25 m — **Rifatta** il 15 dicembre con le foglie a ventaglio in Blockbench. |
| VE-05 | Phoenix canariensis, tronco tozzo a squame | punti OSM, Villa | 8–15 m, chioma 8–10 m — **Rifatta** il 15 dicembre con trentaquattro fronde. |
| VE-06 | Phoenix dactylifera, più snella e spesso a cespo | punti OSM, Via Ammiraglio Staiti | 10–20 m — **Rifatta** il 15 dicembre con ventiquattro fronde. |
| VE-07 | Olivo | punti OSM | 4–8 m |
| VE-08 | Pini: domestico e marittimo; pino d'Aleppo sui pendii di Erice (da verificare) | — | — |
| VE-09 | Oleandro | aiuole, Villa | 2–4 m |
| VE-10 | Bougainvillea | su muri e pergolati | — |
| VE-11 | Araucaria | Villa (2 esemplari) | — |
| VE-12 | Lagunaria, jacaranda, pittosporo, tamerice | punti OSM | — |
| VE-13 | Fico d'India e agave | periferia e campagna [oss.] | — |
| VE-14 | Erba secca d'estate (piante vanilla di erba secca) e prato irrigato solo nei giardini | — | — |

**Costa (MA)**
- **MA-01** Scogliera di calcarenite: blocchi irregolari con pozze.
- **MA-02** Massi grigi dei frangiflutti.
- **MA-03** Bordo della banchina di pietra (30–50 cm) e scalette alla marinara. Bitte e barche sono le voci E-50 … E-57.
- **MA-04** Fondale: sabbia chiara, posidonia (alghe marine vanilla), roccia, fango nel porto.
- **MA-05** Spiaggia che digrada, con la posidonia spiaggiata [oss.].
- **MA-06** Argine delle saline in terra battuta con il bordo di pietre, chiuse, canali.
- **MA-07** Sale: crosta bianca nelle *caselle*.

### 6.3 Quante cose ci sono già nei dati

[OSM-scan, riquadro urbano; tra parentesi i numeri della regione intera, dal report]

| Elemento | Quantità |
|---|---|
| Panchine | 74 (74) |
| Cestini | 20 |
| Fontanelle | 7 |
| Fontane | (7) |
| Cassette postali | 5 |
| Rastrelliere | 6 |
| Paletti | 28 punti e 6 linee |
| Cordoli | 193 linee e 18 punti |
| Cancelli | 104 |
| Ingressi | 31 |
| Cortili (`man_made=courtyard`) | 6 |
| Parcheggi | 119 |
| Alberi | 536, più 31 filari |
| Lampioni | 1 |
| Opere d'arte (`tourism=artwork`) | 5 |
| Distributori automatici | 18 |
| Bagni pubblici | 4 |
| Defibrillatori | 6 |
| Segnali di stop / precedenza / limite di velocità / inizio centro abitato | 10 / 7 / 23 / 15 |
| Attraversamenti | 200 (251) |
| Semafori | 18 (29) |
| Fermate | 80 (87) |
| Tavolini all'aperto (`outdoor_seating`) | 0: servono regole, come quella di BLOCCHI_ARREDI §3.1 |

### 6.4 Interni: l'architettura degli spazi

Gli arredi sono nell'altro studio. Qui c'è come sono fatti gli spazi che li contengono (TF-24).

- **IN-01 Altezze libere per epoca** (TF-3): 2,5 m nei condomini moderni (piano di 3 blocchi con solaio di mezzo blocco); 3,5–4,5 m nei palazzi storici.
- **IN-02 Androne**: dal portone al cortile, voltato, largo circa 3–4 m [stima], con pavimento di pietra e scala aperta in pietra o marmo.
- **IN-03 Scala condominiale**: rampe con pianerottoli larghe 2 blocchi, ascensore decorativo, cassette postali. Sostituisce la scala a chiocciola di abete.
- **IN-04 Stanze**: ingresso o corridoio, cucina, soggiorno, camere, bagno; porte interne; finestre sui lati esterni. Pareti interne intonacate, mai del materiale della facciata.
- **IN-05 Soffitti**: volte a padiglione e a botte nei palazzi (con scale e lastre); travi di legno nelle case povere; solai piani nei condomini.
- **IN-06 Pavimenti per epoca**: cementine (voce I-50) all'inizio del Novecento; marmette di graniglia negli anni '50–'70; ceramica dopo il 1980; cotto e pietra al piano terra.
- **IN-07 Botteghe**: profonde circa 6–10 m [stima], con retrobottega e talvolta un soppalco.
- **IN-08 Chiese**:
  - navate e colonne vere: la Cattedrale ha 3 navate con 6 colonne per lato; l'Annunziata una navata unica con 16 colonne;
  - volte, e le cupole viste da dentro;
  - arredi solo decorativi e con rispetto (BLOCCHI_ARREDI §3.10).
- **IN-09 Cortili**: pavimento di pietra, piante in vaso, a volte un pozzo o una cisterna [oss.].

---

## 7. Rilievo e DEM

**Nessun file è stato scaricato.** Tutti i download richiedono il permesso del proprietario. Le dimensioni vengono dalle intestazioni HTTP, dagli elenchi pubblici dei file o da stime dichiarate.

### 7.1 Perché serve

- **Erice** (751 m) oggi è piatta, al livello del mare, dentro la regione generata. La funivia non ha senso senza il monte.
- **Il centro** sta a 4,5–4,7 m sul mare: oggi 2 m.
- **Le mura e le banchine** hanno quote sbagliate.
- **L'orizzonte** (Erice, Cofano, Egadi) manca.

### 7.2 Le opzioni

| Dato | Tipo | Risoluzione | Copertura | Licenza | Dimensione | URL |
|---|---|---|---|---|---|---|
| **SITR Regione Siciliana, MDT 2013** | DTM da LiDAR (volo ATA 2012–13); precisione non dichiarata | 2 m | tutta l'area. Valori letti: Trapani centro 4,71 m, Erice 750–753 m, saline Nubia 0,13 m | CC BY 4.0 per la licenza generale del SITR; per questo livello non è scritta (chiedere conferma) | servizio WCS 2.0.1, al massimo circa 15000 × 4100 px per richiesta. Circa 40 MB per sezione CTR (592150 Trapani, 592160 Erice); circa 390 MB float32 per tutta l'area (stima, meno se compresso) | https://map.sitr.regione.sicilia.it/gis/rest/services/modelli_digitali/mdt_2013/ImageServer |
| SITR MDT 2008 | DTM da LiDAR (ATA 2007–08); errore medio < 0,10 m, deviazione < 0,30 m | 2 m | tutta l'area | come sopra | come sopra | …/modelli_digitali/mdt_2008/ImageServer (vetta di Erice a ~760 m: meglio il 2013) |
| **MASE, LiDAR PST** | DTM e DSM (primo e ultimo impulso); DTM ±15 cm | 2 m (1 m solo lungo i fiumi) | fascia costiera: Trapani, saline, Egadi; non la vetta di Erice. Centro 4,49 m | CC BY 4.0 | circa 40–50 MB per prodotto (stima); app di download fino a 6 GB per richiesta | https://gn.mase.gov.it/portale/distribuzione-dati-pst · https://sim.mase.gov.it/pst/ |
| **TINITALY 1.1** (INGV, 2023) | DTM da curve di livello e punti quotati; errore < 3,5 m (versione 2007) | 10 m | tessera `w42080_s10` | CC BY 4.0, con citazione doi:10.13127/tinitaly/1.1 | 32,7 MB zip, circa 100 MB float32 | https://tinitaly.pi.ingv.it/Download_Area1_1.html |
| **Copernicus GLO-30 / GLO-90** | DSM (con edifici e alberi), TanDEM-X 2011–15 | 30 / 90 m | `N38_00_E012_00` e `N37_00_E012_00` | licenza Copernicus: gratuita, con avviso «© DLR e.V. … © Airbus …», esclusione di responsabilità, obblighi uguali per chi riceve i dati | GLO-30 1,96 + 10,4 MB; GLO-90 0,28 + 1,31 MB | https://registry.opendata.aws/copernicus-dem/ |
| NASADEM / SRTM GL1 | DSM radar del 2000 | 30 m | N38E012 + N37E012 | CC0 | 0,54–0,59 + 2,3 MB zip | https://www.earthdata.nasa.gov/data/catalog/lpcloud-nasadem-hgt-001 |
| AW3D30 v4.1 (JAXA) | DSM ottico | 30 m | N038E012 + N037E012 | gratuito con «© JAXA»; termini non riletti, sito irraggiungibile | al massimo circa 26 MB per tessera (stima) | https://www.eorc.jaxa.jp/ALOS/en/dataset/aw3d30/aw3d30_e.htm |
| EU-DEM v1.1 | DSM ibrido, **superato** | 25 m | tessera GISCO di 5° | politica dati Copernicus | 96,9 MB | https://ec.europa.eu/eurostat/web/gisco/geodata/digital-elevation-model/eu-dem |
| **EMODnet DTM 2024** | batimetria | circa 115 m | tessera F5 | CC BY 4.0 | ritaglio WCS circa 0,14 MB; tessera 147 MB (versione al livello medio del mare) – 197 MB (tif) | https://emodnet.ec.europa.eu/geonetwork/srv/api/records/8e022afc-636f-459d-89e8-a2385e0feca0 |
| GEBCO 2026 | batimetria e terra | circa 460 m | ritaglio | pubblico dominio, con citazione | pochi KB | https://www.gebco.net/data-products/gridded-bathymetry-data |
| Istituto Idrografico, carta 257 «Porto di Trapani» 1:7.500 | carta nautica | — | porto | © IIM: elaborazione solo con autorizzazione scritta | — | **escluso** · https://www.marina.difesa.it/noi-siamo-la-marina/pilastro-logistico/scientifici/idrografico/Documents/3001_22.pdf |

OpenTopography (https://opentopography.org/usageterms) distribuisce gli stessi dati globali; non ha nuvole di punti LiDAR su Trapani.

### 7.3 Cosa consigliamo

- **Città e Monte Erice**: SITR MDT 2013 a 2 m. Un solo dato copre la città e il monte, senza cuciture; si ricampiona a 1 m.
- **Altezze degli edifici**: DSM MASE meno DTM, cioè l'altezza sopra il terreno, nella fascia costiera che comprende il centro e la città (TF-15).
- **Orizzonte oltre la regione** (Cofano, Egadi): TINITALY a 10 m, oppure Copernicus GLO-30. Per una sagoma lontana anche un DSM va bene.
- **Fondali**: EMODnet DTM 2024 al livello medio del mare come base, GEBCO come riserva. Il bacino del porto si modella a mano con le profondità pubbliche (−10/−11 m, accosti 6–8 m), perché le carte dell'Istituto Idrografico non si possono usare.
- **Download da chiedere al proprietario**, in ordine:
  1. SITR MDT 2013, sezioni 592150 e 592160 e quelle vicine (circa 40 MB ciascuna);
  2. MASE DSM e DTM della fascia di Trapani (circa 40–50 MB per prodotto);
  3. ritaglio EMODnet (circa 0,14 MB);
  4. Copernicus GLO-30 o TINITALY per l'orizzonte (12 o 33 MB).
- **Attribuzioni**: tutte le licenze chiedono un credito, da aggiungere in NOTICE, nel README e nel report.

### 7.4 Come cambia la dimensione

- **Quote**: proponiamo Y = 62 + quota in metri, arrotondata. Il pelo dell'acqua a Y 62 vale 0 m.
  - le saline (0,1 m) vanno a Y 62;
  - il centro (4,7 m) a Y 67;
  - la vetta di Erice (751 m) a Y 813;
  - Monte Cofano (657 m), fuori regione, a Y 719.
- **Altezza della dimensione**: oggi 384 blocchi (Y massima 319). Serve almeno 896; proponiamo 960 (`min_y` −64, Y massima 895).
  - Il limite di Minecraft è 4.064, con `min_y + height − 1 ≤ 2031`, invariato dalla 1.17 secondo la wiki; va verificato sulla 26.4.
  - Le sezioni per chunk passano da 24 a 60: quelle vuote costano poco, ma luce, heightmap e salvataggi vanno misurati.
- **Il codice dà per scontato il piano**: `TrapaniGrid.GROUND_Y` ha 150 usi in 42 file (generatore, cittadini, veicoli, eventi, giustizia, autotest). Serve una funzione `TerrainModel.groundY(x, z)` e una sostituzione graduale (TF-16).

### 7.5 Lo sfondo lontano

Dal centro alla vetta di Erice ci sono 6,8 km, mentre la distanza di visuale massima di Minecraft è di 32 chunk (512 m). Anche con il DEM, quindi, il monte non si vedrebbe mai come terreno vero. Servono due cose:
- **Una sagoma lontana disegnata dal client** (TF-17): una mesh leggera ricavata da un DEM a 30–90 m per Erice, Monte Cofano e le Egadi, colorata per tipo di suolo, con il borgo illuminato di notte e la foschia per la distanza.
- **Oppure** la compatibilità con un mod di livelli di dettaglio come Distant Horizons, da verificare sulla 26.4.

### 7.6 Fondali e coste

- Il fondale a −12 m ovunque si sostituisce con la batimetria (EMODnet) al largo e con regole sotto costa:
  - spiagge che digradano;
  - piattaforme di scoglio sulla costa nord;
  - bacino del porto a −10/−11 m;
  - saline a pochi centimetri d'acqua.

**Fonti:** quelle della tabella 7.2 · https://ows.emodnet-bathymetry.eu/wcs · https://download.gebco.net · http://wms.pcn.minambiente.it/ogc?map=/ms_ogc/WMS_v1.3/servizi-LiDAR/LIDAR_SICILIA.map · https://minecraft.wiki/w/Dimension_type

---

## 8. Piano di miglioramento

**Sforzo**: S fino a 3 giorni; M 1–2 settimane; L più di 2 settimane (una persona o un agente, test e autotest compresi).
**Priorità**: A serve a rispondere alle due critiche; B completa; C rifinisce.
Il piano **si aggiunge** alla roadmap ([ROADMAP.md](../ROADMAP.md)): non sostituisce fasi già scritte.

**Due avvertenze valide per tutto il piano**
- I chunk già generati non cambiano mai ([CITY_GENERATION.md](../CITY_GENERATION.md)): i miglioramenti si vedono nei mondi nuovi (TF-26).
- Non si mettono segnaposto grezzi: ogni pezzo entra quando è fatto bene, con modelli e texture veri (BLOCCHI_ARREDI §6.12).

### 8.1 Riepilogo

| TF | Titolo | Sforzo | Priorità | Download |
|---|---|---|---|---|
| TF-1 | Banco di prova con foto reali | S | A | no |
| TF-2 | Importer e dati, formato 4 | M | A | no |
| TF-3 | Profili di piano per epoca | M | A | no |
| TF-4 | Zone ed epoche | M | A | no (ISTAT facoltativo) |
| TF-5 | Grammatica di facciata | L | A | no |
| TF-6 | Facciate oblique e impronte ruotate | M | B | no |
| TF-7 | Kit dei materiali (texture e blocchi) | L | A | no |
| TF-8 | Pezzi architettonici in Blockbench | L | A | no |
| TF-9 | Cortili, androni, isolati | M | A | no |
| TF-10 | Botteghe al piano terra | M | A | no |
| TF-11 | Sezioni stradali e pavimentazioni | M | A | no |
| TF-12 | Illuminazione pubblica | S | A | no |
| TF-13 | Verde vero | M | A | no |
| TF-14 | Tetti e cupole | M | B | no |
| TF-15 | Altezze dal LiDAR | M | A | sì |
| TF-16 | Rilievo e dimensione alta | L | A | sì |
| TF-17 | Sfondo lontano | M/L | A | sì (piccolo) |
| TF-18 | Mare e coste | M | A/B | sì (piccolo) |
| TF-19 | Monumenti fatti a mano | L | A | no |
| TF-20 | Mura di Tramontana e costa nord | M | A | dopo TF-16 |
| TF-21 | Porto | M | B | no |
| TF-22 | Saline | M | B | no |
| TF-23 | Erice, il borgo | L | B | dopo TF-16 |
| TF-24 | Interni: l'architettura degli spazi | L | B | no |
| TF-25 | Luce, cielo e stagioni | S | C | no |
| TF-26 | Mondi esistenti, versione del generatore e report di fedeltà | S | A | no |

### 8.2 I punti uno per uno

**TF-1 · Banco di prova con foto reali** (S, A)
- **Cosa**:
  - 25–30 punti di vista presi da foto con licenza libera (Wikimedia Commons): coordinate, altezza dell'occhio, direzione;
  - l'autotest scatta da quegli stessi punti;
  - un report mette accanto lo screenshot e il link alla foto.
- **Perché**:
  - oggi gli screenshot partono dal baricentro dei monumenti: `05-strada-centro-storico` è dentro il Purgatorio, `05-mercato-del-pesce` inquadra un muro;
  - nessuna immagine si può confrontare con la realtà.
- **Come**:
  - file di dati `src/features/world/test/resources/fedelta/punti.csv` (id, lat, lon, quota, yaw, pitch, URL della foto, licenza);
  - `CityAutotest.addViewpoint` accetta lat/lon con `TrapaniGrid.toBlock`;
  - report `reports/fedelta-visiva.md`;
  - controlli numerici in gioco: larghezza del Corso, altezze dei monumenti, quota dei piani;
  - le foto non si copiano nel progetto senza permesso: si citano con il link.

**TF-2 · Importer e dati, formato 4** (M, A)
> **Stato (v0.11.0)**: fatto. Formato 5 (altezza di ogni lotto, epoca di ogni edificio); oltre agli edifici di OSM ci sono quelli della carta 1:2000 della Regione e delle impronte di Microsoft, 26.156 in tutto.

- **Cosa**: conservare e importare i dati che oggi si buttano.
- **Perché**: 536 alberi, 193 cordoli e 31 ingressi sono in OSM e si perdono (sezione 1.6).
- **Come**:
  - `OsmCollector.KEEP_KEYS` più: `species`, `genus`, `taxon`, `leaf_type`, `leaf_cycle`, `circumference`, `diameter_crown`, `start_date`, `building:colour`, `roof:colour`, `building:material`, `roof:material`, `entrance`, `sidewalk*`, `parking*`, `kerb`, `cycleway`, `est_width`;
  - `CityBuilder`: nuovi `PoiKind.TREE` e `STREET_LAMP` in fondo all'elenco, come già fatto per gli altri tipi, così gli indici non cambiano; `BarrierKind.KERB`; ingressi assegnati ai lotti;
  - `building:part` importati come parti con la loro forma, per i monumenti;
  - nuovi campi:
    - `Lot.heightDm` e `Lot.floorProfile`;
    - `Building.zone`, `Building.epoch` e la sorgente della forma del tetto;
    - `HeightSource.LIDAR`;
  - `CityData.FORMAT_VERSION = 4`, mantenendo la lettura dei formati 2 e 3;
  - `CoverageReport` aggiornato.

**TF-3 · Profili di piano per epoca** (M, A)
> **Stato (v0.11.0)**: fatto in `Storeys`, tarato sulle case di cui OSM conta i piani e il laser misura l'altezza (tre piani antichi 13,1 m, cinque moderni 17,8): il numero di piani viene dall'altezza e i solai la riempiono, i più alti in basso. I condomini scendono a tre blocchi per piano solo quando l'altezza lo chiede.

- **Cosa**: sostituire `STOREY = 4` con profili di piano.

| Profilo | Piano terra | Piano nobile | Piani alti | Solaio |
|---|---|---|---|---|
| Barocco | 5 | 5 | 4 | — |
| Ottocento | 5 | 4 | 4 | — |
| Primo Novecento | 4 | 4 | 4 | — |
| Dopoguerra e popolare | 3 | 3 | 3 | mezzo blocco (lastra in alto): 2,5 m liberi |
| Erice | 4 | 3 | 3 | — |

- **Perché**:
  - i piani moderni veri sono di 3,0–3,2 m (minimo 2,70 m liberi, DM 1975);
  - i piani storici di 4,5–5,5 m [stima];
  - oggi i condomini escono più alti del 26% e i palazzi piatti.
- **Come**:
  - record `FloorProfile` (in `world.city`) scelto da zona ed epoca (TF-4) e salvato per lotto;
  - `CityChunkBuilder.facade`, `buildingColumn`, `stairs` e `furniture` leggono le quote dei piani dal profilo;
  - le scale con un numero di gradini pari all'altezza del piano (meglio: le scale vere di TF-24);
  - il calcolo dei piani dall'altezza LiDAR usa lo stesso profilo;
  - da controllare chi deduce i piani da `GROUND_Y` (immobiliare, cittadini).

**TF-4 · Zone ed epoche** (M, A)
> **Stato (v0.11.0)**: fatto in `Zones`, con i quartieri disegnati dalle vie e corretti dall'altezza del lotto. I confini sono una nostra lettura, da verificare.

- **Cosa**: ogni edificio riceve una zona e un'epoca.
  - Zone: centro medievale; centro barocco; Ottocento; liberty e anni Venti-Trenta; dopoguerra; case popolari; edilizia spontanea; Casa Santa; borgo di Erice; campagna; porto e zona industriale.
  - L'epoca si usa quando manca `start_date`.
- **Perché**: oggi esiste solo «centro storico sì o no», quindi la Giudecca, il Corso e Via Fardella ricevono le stesse regole.
- **Come** (nuovo `ZoneClassifier` nell'importer):
  - **centro**: `isHistoric` di oggi. Medievale nella Giudecca e a San Pietro, con poligoni disegnati a mano dalle vie e dai nodi `place` dei quartieri; barocco nel resto. Le ricostruzioni moderne (6 piani o più nei dati o nel LiDAR) sono dopoguerra;
  - **Ottocento**: la maglia del piano del 1869 a est di Via XXX Gennaio, verso Piazza Vittorio Emanuele e il primo tratto di Via Fardella. I limiti si disegnano a mano dalla cartografia e sono da verificare; edifici di al massimo 4 piani;
  - **case popolari**: Fontanelle, Cappuccinelli, Via Case popolari;
  - **edilizia spontanea**: Villa Rosina e le borgate (impronte piccole, bassa densità);
  - **Erice**: dentro le mura;
  - **campagna**: fuori dai `landuse` residenziali;
  - **dato facoltativo**: le sezioni di censimento ISTAT 2011, che contano gli edifici per epoca di costruzione e per numero di piani. Codici delle variabili, licenza e dimensione dei file sono da verificare (sezione 9).

**TF-5 · Grammatica di facciata** (L, A)
> **Stato (v0.11.0)**: fatto con due classi pure, `Fronts` e `Facades`, e i test su tutti i fronti della città. La grammatica dice com'è fatto un quartiere, non com'è quel civico.

- **Cosa**: un `FacadePlan` per ogni fronte di lotto, funzione pura di lotto, zona, epoca e un hash.
  - **Campate**: divisione in campate di 3–4 blocchi, simmetrica, con il portone nella campata centrale.
  - **Per piano**:
    - finestra con cornice (AR-01) o porta-finestra con balcone;
    - al piano nobile del centro un balcone per campata su mensole (E-21) con ringhiera a petto d'oca (E-20);
    - ai piani alti ringhiere dritte (E-22);
    - nel dopoguerra balconi continui (AR-13) e tapparelle (AR-12);
    - persiane (E-23) nel centro e nell'Ottocento.
  - **Piano terra**: zoccolo di pietra grigia; portone (E-24) nei palazzi di 3 piani o più; botteghe (TF-10); inferriate e portoni dei garage altrove.
  - **Elementi orizzontali e verticali**: lesene (AR-05) alle estremità o ogni due campate nel barocco e nell'Ottocento; marcapiani (AR-03); cornicione (AR-04); cantonali (AR-06).
  - **Passaggi**: le strade che passano sotto un edificio (OSM `tunnel=building_passage` o `covered=yes`) aprono l'arco (AR-09) invece di essere murate.
- **Perché**: sezione 2, punti 3–6.
- **Come**:
  - nuovo `FacadePlan` in `world.gen`, coperto da `FacadePlanTest`;
  - `CityChunkBuilder.buildingColumn` scrive il piano invece della logica colonna per colonna (`windowColumn`, `balconyAt`);
  - i pezzi stanno nella cella davanti al muro, come i balconi di oggi;
  - finestre arretrate di 4–6 px dentro il muro, per dare profondità.

**TF-6 · Facciate oblique e impronte ruotate** (M, B)
> **Stato (v0.11.0)**: fatti i primi due punti: fronti entro undici gradi raddrizzati (la maglia di Trapani è ruotata di circa sei gradi, quindi sono metà dei muri) e muri di sbieco che restano un fronte solo. Mancano i modelli di muro inclinato.

- **Cosa**:
  - raddrizzare sulla griglia i fronti con un angolo piccolo (fino a circa 4°);
  - per gli altri, non contare come «angolo» i gradini di un fronte obliquo, così finestre e balconi restano;
  - modelli di muro inclinato, per i fronti più in vista (la 26.4 permette rotazioni libere degli elementi: BLOCCHI_ARREDI §2.2).
- **Perché**: screenshot 01, 03 e 04 (pareti a gradini, finestre perse, arenaria cesellata).
- **Come**:
  - in `facade` l'angolo si calcola sul fronte del poligono, non sulle quattro celle vicine;
  - raddrizzamento nell'importer (`LotSubdivider`) con un limite di spostamento di 0,5 m.

**TF-7 · Kit dei materiali** (L, A)
> **Stato (v0.11.0)**: fatto: otto intonaci e tre graffiati con le varianti, bugnato, klinker, piastrelle, cemento, mattoni forati, terrazze, solai, porte, oltre a tufo, pietre, pavimentazioni, coppi, maioliche e sale.

- **Cosa**: le texture e i blocchi della sezione 5.
  - intonaci in 6 tinte con 3 gradi di sporco;
  - calcarenite, pietra grigia, calcare bianco, marmo;
  - lastre, basole, ciottoli, asfalto, marciapiede e cordolo;
  - coppi, maioliche, materiali del dopoguerra, pietra di Erice, scogli, sale.
  - Ogni materiale con le versioni scala, lastra e muretto dove servono.
- **Perché**: sezione 2, punto 7.
- **Come**:
  - nella feature `arredi`, categoria `materiali`;
  - texture dipinte su foto di riferimento in Blockbench (oggi c'è il server MCP senza interfaccia, versione 1.10.1, area di lavoro `art/blockbench`) oppure con uno script come `tools/gen_item_textures.py`, ma ritoccate a mano;
  - `Palette` usa il kit e toglie i blocchi elencati nella sezione 5.

**TF-8 · Pezzi architettonici in Blockbench** (L, A)
> **Stato (v0.11.0)**: fatto: trentotto pezzi di facciata in `art/blockbench/architettura`, oltre ai balconi e agli ornamenti dei monumenti. La prima stesura esce da `tools/gen_architettura.py` e si importa nel progetto Blockbench.

- **Cosa**: le voci AR-01 … AR-25.
- **Perché**: i dettagli sotto il metro danno la scala (sezione 2).
- **Come**:
  - sorgenti `.bbmodel` in `art/blockbench/architettura/` e `art/blockbench/monumenti/`;
  - export JSON per i blocchi;
  - il server MCP rifiuta gli elementi fuori da −16…32: i pezzi più grandi vanno su più blocchi;
  - validatore e anteprime come nell'altro studio (§6.10–6.12);
  - si comincia da cornice di finestra, cornicione, lesena, marcapiano, coppi e finestra con telaio.

**TF-9 · Cortili, androni, isolati** (M, A)
> **Stato (v0.11.0)**: fatti i cortili visti dal laser (1.450) con l'uscita dall'androne; dove il laser non è arrivato valgono ancora gli isolati interi di OSM.

- **Cosa**:
  - centro storico: un cortile dietro un corpo di fabbrica profondo 8–12 m per i lotti più profondi di 14 m, grande il 20–30% del lotto [stima];
  - Ottocento: chiostrine;
  - dopoguerra: spazi di 5–10 m tra le palazzine quando un poligono OSM copre un isolato intero di oltre 3.000 m²;
  - un androne dal portone al cortile.
- **Perché**: screenshot 02 e `city-map-centro.png`.
- **Come**:
  - prima scelta: le celle dove il LiDAR dà meno di 2 m d'altezza (TF-15);
  - poi gli anelli interni OSM, che sono già supportati, e i 6 `man_made=courtyard`;
  - infine le regole;
  - in `LotSubdivider` o in un nuovo `CourtyardCarver`.

**TF-10 · Botteghe al piano terra** (M, A)
- **Cosa**: il lotto che contiene un negozio o un locale OSM riceve vetrina (AR-11), saracinesca (E-26), insegna (E-38 … E-40 più il nome vero) e, dove serve, tenda (E-27).
  - Sulle vie commerciali (Corso, Via Torrearsa, Via Fardella, Corso Italia, Via Osorio, da completare) tutte le campate del piano terra sono botteghe, tranne il portone.
- **Perché**: oggi le vetrine sono solo nei 10 edifici di tipo `RETAIL`.
- **Come**: `FacadePlan` usa `CityIndex.pois`; l'elenco delle vie commerciali è in un file di dati.

**TF-11 · Sezioni stradali e pavimentazioni** (M, A)
- **Cosa**:
  - per ogni strada una sezione tra le facciate: marciapiede (almeno 1,5 m; nel centro spesso una fascia sola), cordolo, sosta di 2–2,5 m, corsie di 3–3,5 m, spartitraffico;
  - niente erba se OSM non dice erba;
  - superficie dal tag: lastre, basole, ciottoli o asfalto;
  - segnaletica come strato sottile (ST-06).
- **Perché**: screenshot 26, 28 e 35.
- **Come**:
  - nuovo `StreetSection` in `world.gen`, che parte dalla larghezza tra le facciate (dalle impronte, come le misure derivate) e dai tag `lanes`, `sidewalk`, `parking`, e dai cordoli OSM;
  - `surface()` e `roadDetails()` lo usano;
  - per Via Fardella: spartitraffico con vialetto e filare, sosta ai bordi; la ripartizione esatta va verificata su ortofoto;
  - il gradino vero del marciapiede (15 cm) è una seconda fase: va coordinato con veicoli e cittadini, che oggi stanno a `GROUND_Y + 1`.

**TF-12 · Illuminazione pubblica** (S, A)
- **Cosa**: adottare le regole di BLOCCHI_ARREDI §7.3 (E-01 … E-05).
- **Perché**: oggi un lampione si mette solo dove non c'è nessuna area (`ak == null` in `decorate`), quindi non c'è nelle zone `landuse=residential` né nelle vie pedonali (screenshot 28, 35, 36).
- **Come**: la regola si sposta da `decorate` alla sezione stradale (TF-11); i lampioni del centro e dei vicoli si appoggiano alle facciate.

**TF-13 · Verde vero** (M, A)
- **Cosa**:
  - i 536 alberi e i 31 filari di OSM con la loro specie (VE-01 … VE-12);
  - viali dove OSM non li ha: spartitraffico di Via Fardella, Viale Regina Elena, Viale Duca d'Aosta, lungomare;
  - la Villa Margherita disegnata;
  - erba secca d'estate.
- **Perché**: screenshot 06; sezione 3.9.
- **Come**:
  - `TREE` da TF-2; costruttori per specie in un nuovo `Trees` (`world.gen`), con blocchi e modelli propri;
  - via querce e legno della giungla;
  - colore dell'erba nel bioma; piante vanilla di erba secca negli incolti.

**TF-14 · Tetti e cupole** (M, B)
> **Stato (v0.11.0)**: fatto: terrazze, torrini, copertine, cisterne, antenne, panni; falde di coppi dove il laser, la carta o la zona le indicano; niente più «un edificio su undici».

- **Cosa**:
  - terrazze con torrino della scala (AR-18), copertina del parapetto (AR-17), serbatoi (E-32: da 1 a 4 per edificio, non uno ogni tre lotti), antenne (E-33), stendini (E-34);
  - tetti di coppi con falde lisce (AR-16) dove il LiDAR o la zona li indicano;
  - cupole rotonde su tamburo, solo dove i monumenti o le parti lo dicono.
- **Perché**: screenshot 02 e 06 (gradoni e buchi; cisterne azzurre ovunque).
- **Come**:
  - `CityChunkBuilder.buildingColumn`, ramo del tetto, riscritto con forme vere;
  - in `CityBuilder.roofShape` si toglie la regola «un edificio su 11 a padiglione».

**TF-15 · Altezze dal LiDAR** (M, A; serve il permesso di scaricare)
> **Stato (v0.11.0)**: fatto, con una fonte in più: il laser del MASE copre solo la costa, il resto viene dalla carta tecnica 1:2000 della Regione. Misurati 18.844 edifici su 26.156; gli altri prendono l'altezza dai vicini. Corrette anche dodici piante di monumenti.

- **Cosa**: per ogni edificio e ogni lotto, altezza della gronda e del colmo dal LiDAR.
  - Si sottrae il terreno dalla superficie (DSM MASE meno DTM) e si prende l'80°–90° percentile dentro l'impronta ristretta di 1 m.
  - Il numero di piani si ricava dal profilo (TF-3).
  - La forma del tetto si ricava dalla variazione delle altezze.
- **Perché**: il 97,7% delle altezze oggi è inventato.
- **Come**:
  - nuovo `LidarHeights` nell'importer, che legge una griglia semplice: ASCII Grid o TIFF non compresso, da scegliere nella richiesta per non aggiungere librerie;
  - `HeightSource.LIDAR`;
  - dove il LiDAR manca (vetta di Erice), regole per zona;
  - i dati sono del 2008–2013: gli edifici più recenti restano stimati;
  - il report conta la quota misurata.

**TF-16 · Rilievo e dimensione alta** (L, A; serve il permesso)
- **Cosa**: terreno dal SITR MDT 2013; dimensione alta 960; Y = 62 + quota.
- **Perché**: sezione 7.1.
- **Come**:
  - **Griglia delle quote**: nuovo `TerrainModel` in `world.geo`, con la griglia nel dataset. La terraferma è di 127 km²:
    - a 2 m sono 31,8 milioni di celle, circa 64 MB grezzi in `int16`;
    - a 4 m circa 16 MB grezzi, meno compressi;
    - proposta: 2 m in città, 4 m in montagna, da misurare.
  - **Generatore**: `CityChunkBuilder` e `TrapaniChunkGenerator.getBaseColumn` usano `groundY(x, z)`.
  - **Edifici in pendenza**: base alla quota minima dell'impronta e zoccolo visibile a valle.
  - **Strade in pendenza**: lastre e scale per raccordare.
  - **Dimensione**: `dimension_type/trapani.json` con `height` 960.
  - **Il resto del codice**: i 150 usi di `GROUND_Y` si sostituiscono a tappe:
    1. prima Erice e le colline, dove non ci sono veicoli;
    2. poi la città, che ha pendenze minime (0–10 m).
  - **Prestazioni**: tempo per chunk (oggi circa 1,3 ms in media) e memoria.

**TF-17 · Sfondo lontano** (M/L, A; download piccolo)
> **Stato (v0.11.0)**: fatto. `Panorama` segue le direzioni sulle quote vere (Copernicus DEM, celle di 100 m, 73 × 56 km) con la curva della Terra; `FarBackdrop` lo disegna alla fine del cielo con un mixin, perché Fabric non ha un evento in quel punto. Da Ligny: Erice a 4,96° sull'orizzonte, Levanzo 0,93°, Favignana 0,79°, Marettimo 0,80°. Distant Horizons non serve. Codice completo, non ancora visto nel gioco.

- **Cosa**: la sagoma di Erice, di Monte Cofano e delle Egadi, oltre la distanza di visuale (sezione 7.5).
- **Perché**: screenshot 03 e 04; da quasi tutta Trapani, con il tempo sereno, Erice si vede 5–6° sopra l'orizzonte.
- **Come**:
  - `FarBackdropRenderer` nel client di `world`, con una mesh precalcolata come risorsa e la foschia per la distanza;
  - l'evento di rendering di Fabric 26.4 da usare è da verificare con `javap`;
  - in alternativa, la compatibilità con Distant Horizons.

**TF-18 · Mare e coste** (M, A/B; download piccolo)
> **Stato (v0.11.0)**: fatto: profondità di EMODnet, `TrapaniBiomeSource` con otto biomi nuovi, `SeaBed` per posidonia, calcarenite e fango. Codice completo, non ancora visto nel gioco.

- **Cosa**:
  - batimetria (EMODnet) al largo e regole sotto costa;
  - banchine a circa +1–1,5 m;
  - colori dell'acqua per bioma: mare basso, mare aperto, porto;
  - fondali di sabbia, posidonia e roccia; scogli di calcarenite (MA-01).
- **Perché**: screenshot 03, 04, 46, 57, 59.
- **Come**:
  - nuovo `TrapaniBiomeSource`, che sceglie il bioma dal dataset (profondità, tipo d'area);
  - più file in `worldgen/biome/`;
  - `waterColumn` usa la profondità invece di `SEA_BED_Y`.

**TF-19 · Monumenti fatti a mano** (L, A)
> **Stato (v0.11.0)**: fatto in un altro modo: le piante sono classi pure in `world/gen/monument` invece di strutture `.nbt`, così seguono il contorno di OSM anche girato e si provano senza il gioco. Codice completo, non ancora visto nel gioco.

- **Cosa**: i monumenti della sezione 4, come strutture fatte con il kit e ornamenti Blockbench, sulle misure vere.
  - Ordine:
    1. Torre di Ligny;
    2. Porta Oscura e Palazzo Senatorio;
    3. Cattedrale;
    4. Purgatorio;
    5. Collegio;
    6. Mercato del Pesce;
    7. Colombaia;
    8. Annunziata;
    9. Villa Margherita e Piazza Vittorio Emanuele;
    10. gli altri.
- **Perché**: sezione 2, punto 9.
- **Come**:
  - nuovo `MonumentTemplates` in `world.gen` che carica le strutture (`data/trapani_mafia/structure/monumenti/*.nbt`) ancorate a coordinate UTM con una rotazione;
  - scrive i loro blocchi nell'intersezione con ogni chunk, restando una funzione pura e indipendente dall'ordine di generazione;
  - per ogni monumento una scheda con misure e foto, e l'altezza dal LiDAR (TF-15) prima di costruire;
  - `TowerClock` e `colombaia()` sono stati sostituiti (v0.11.0: `world/gen/monument`).

**TF-20 · Mura di Tramontana e costa nord** (M, A; dopo TF-16)
> **Stato (v0.11.0)**: fatto, e poi misurato sul laser del MASE (4,1 m alla piazza del Mercato, 6,5 lungo le mura, 8,1 al Bastione Conca; terrapieno e bastioni compresi); la prima stesura era letta su fotografie e non sul DTM, che vede solo il terreno intorno al muro: vanno misurate sul posto. Codice completo, non ancora visto nel gioco.

- **Cosa**:
  - quota vera del camminamento e del mare;
  - parapetto pieno di calcarenite (ST-11);
  - scogli color miele, spiaggetta e Porta sul Mare;
  - Bastioni Conca e Imperiale costruiti.
- **Perché**: screenshot 59.
- **Come**: `SeaWalls` con l'altezza dal DTM invece di `DROP = 2`; struttura dei bastioni da TF-19.

**TF-21 · Porto** (M, B)
> **Stato (v0.11.0)**: fatto: `gen/monument/Porto` per navi, gru, fanali e container, `HarbourWorks` per i pontili, gozzi propri al posto delle barche di Minecraft. Le navi stanno ferme agli ormeggi. Codice completo, non ancora visto nel gioco.

- **Cosa**:
  - banchine con nomi e lunghezze reali (sezione 3.6);
  - pontili galleggianti, scali d'alaggio, bacini di carenaggio, gru;
  - pescherecci e gozzi, aliscafi e traghetti agli accosti veri (oggetti: BLOCCHI_ARREDI §4.6).
- **Perché**: screenshot 46 e 57.
- **Come**: `HarbourBoats` con i modelli nuovi; i bordi delle banchine con MA-03.

**TF-22 · Saline** (M, B)
> **Stato (v0.11.0)**: fatto. Le saline sembravano mare perché OSM disegna ognuna come un'area grande, che il generatore riempiva d'acqua da bordo a bordo; ma OSM ha anche le vasche una per una, e il rilievo LiDAR mostra gli argini tra le altre. La fase di ogni vasca segue la grandezza ed è da verificare. Codice completo, non ancora visto nel gioco.

- **Cosa**:
  - le vasche non devono mai diventare mare;
  - tipi di vasca con i loro colori (sezione 3.7): *fridde* grandi e blu, *ruffiane* e *caure* rosa, *caselle* piccole e bianche;
  - argini, canali, chiuse; cumuli e mulini (E-64 … E-69).
- **Perché**: screenshot 44.
- **Come**:
  - `SALT_POND` vince sulla maschera della costa in `CityChunkBuilder.column` (prima va verificata la causa con `/trapani info`);
  - la classificazione delle vasche dipende da dimensione e posizione, ed è da tarare su ortofoto;
  - un bioma per tipo di vasca.

**TF-23 · Erice, il borgo** (L, B; dopo TF-16)
> **Stato (v0.11.0)**: fatto: castelli, Duomo e torre, quattro chiese, mura con porte e torri, case basse con i coppi, giardino, nebbia. Codice completo, non ancora visto nel gioco.

- **Cosa**:
  - pietra grigio-beige; vie a riquadri (ST-04); tetti di coppi; cortili fioriti;
  - mura elimo-puniche (800 m, quote 682–727, tre porte);
  - Castello di Venere, Torri del Balio, Giardino del Balio, Torretta Pepoli;
  - il Duomo con la torre campanaria;
  - nebbia del mattino.
- **Perché**: Erice oggi è piatta al livello del mare.
- **Come**: zona `ERICE` (TF-4), profilo (TF-3), monumenti (TF-19). Si collega alla fase 12 della roadmap.

**TF-24 · Interni: l'architettura degli spazi** (L, B)

> **Stato (v0.11.0)**: fatto in `world/gen/interior` per tutti gli edifici con una facciata, e in `Chiesa` per le chiese senza pianta propria: altezze per epoca (IN-01), androne fino alla scala e al cortile (IN-02), due rampe con pianerottolo, cassette postali e ascensore (IN-03), stanze con porte e muri intonacati (IN-04), travi nelle case povere e volte nei palazzi (IN-05), undici pavimenti per epoca (IN-06), botteghe con retrobottega e soppalco dove sono alte (IN-07), chiese (IN-08). Nessun dato dice com'è dentro una casa: le piante sono nostre, plausibili e non vere. Provato senza il gioco, da guardare in partita.

- **Cosa**: le voci IN-01 … IN-09: stanze, androni, scale condominiali, volte, pavimenti per epoca. Gli arredi vengono da `InteriorPlan` (BLOCCHI_ARREDI §7.2).
- **Perché**: screenshot 05, 06b, 18.
- **Come**:
  - nuovo `RoomPlan` per lotto e per piano: partizione deterministica, porte, scala;
  - pareti interne intonacate;
  - piani in una cache limitata, come chiede l'altro studio (§7.5).
- **Priorità**: diventa A per i luoghi che il giocatore visita di più (bar, casa, negozio, uffici pubblici).

**TF-25 · Luce, cielo e stagioni** (S, C)
- **Cosa**:
  - colori del cielo e della nebbia per tipo di tempo: scirocco lattiginoso, tramontana limpida;
  - erba secca d'estate e verde d'inverno;
  - vento che muove panni, bandiere e fronde.
- **Come**: attributi visivi dei biomi; meteo del gioco (EVENTS).

**TF-26 · Mondi esistenti, versione del generatore e report di fedeltà** (S, A)
- **Cosa**:
  - una «versione del generatore» salvata con il mondo e un avviso quando un mondo vecchio non mostra le novità;
  - `reports/fedelta-report.md` generato dall'importer: quota di altezze misurate e stimate, zone, monumenti fatti a mano, alberi per specie, lampioni, sezioni stradali;
  - le immagini di TF-1.
- **Perché**: i chunk generati non cambiano mai. Senza un mondo nuovo il proprietario vedrebbe la città di prima.
- **Come**: in `TrapaniWorld` e in `CoverageReport`. Un eventuale comando per rigenerare i chunk non toccati lo decide il proprietario; non deve mai toccare i lotti dei giocatori.

### 8.3 Ordine consigliato

1. **Subito**, senza download e senza modelli: TF-1, TF-26, TF-2, TF-12, TF-11 (regole e niente erba), TF-3, TF-4.
2. **Kit e regole visive**, insieme ai primi 20 modelli dell'altro studio: TF-7, TF-8, TF-5, TF-6, TF-9, TF-10, TF-13.
3. **Dopo il permesso di scaricare**: TF-15, TF-16, TF-17, TF-18.
4. **Monumenti e completamento**: TF-19, TF-20, TF-14, TF-22, TF-21, TF-24.
5. **Rifinitura**: TF-23, TF-25.

Ogni fase si chiude con la build, con l'autotest della città superato al completo e con le immagini di TF-1 confrontate con le foto.

---

## 9. Da verificare

**Altezze e misure**
- Altezze con fonte debole o assenti, tutte da misurare con il LiDAR (TF-15):
  - Torre di Ligny (circa 12 m?);
  - Torre dell'Orologio (circa 30 m?);
  - Cattedrale (facciata, cupola, campanile);
  - cupola del Purgatorio;
  - facciata del Collegio;
  - Palazzo Senatorio, Palazzo D'Alì (3 o 4 piani?), Poste;
  - campanile dell'Annunziata;
  - torre della Giudecca;
  - statua di Vittorio Emanuele II, Venere;
  - ficus della Villa;
  - mura sul mare;
  - banchine sull'acqua.
- Colombaia: 32 m (FAI), 37,5 m (icastelli) o circa 41 m (conversione da una fonte storica)? E il diametro della torre.
- Passaggio della Porta Oscura: dimensioni; su quale lato stanno i quadranti.
- Esedra del Mercato del Pesce: numero degli archi.

**Materiali e colori**
- Colore delle cupole (verde maiolica? fonti deboli). Marmo rosa del Palazzo Senatorio (italia.it).
- Tipo di pietra delle lastre del Corso e anno della pedonalizzazione; stato attuale di Via Torrearsa (OSM la dà pedonale e lastricata).
- Palette degli intonaci e proporzione di persiane verdi, oliva e marroni: rilievo fotografico.
- Tetti a falde nel centro: quanti sono, su ortofoto.

**Strade e verde**
- Modello dei lampioni dopo l'appalto del 2023.
- Specie degli alberi dello spartitraffico di Via Fardella; specie dei ficus della Villa (macrophylla o microcarpa: le fonti divergono).
- Ripartizione della sezione di Via Fardella e del lungomare.

**Periferie, mare, saline, Erice**
- Numero di piani a Fontanelle, Sant'Alberto e Borgo Annunziata.
- Colore del mare e presenza della posidonia; profondità sotto costa.
- Saline: profondità delle vasche e materiali degli argini. Perché nel gioco le vasche del Mulino Maria Stella sono mare (screenshot 44): verificare con `/trapani info` e sulla linea di costa OSM.
- Erice: tipo di pietra, altezza delle Torri del Balio, frequenza della nebbia.
- Passaggi sotto gli archi: verificare in gioco Via Arco dell'Orologio e Arco dei Pescatori, e i loro tag OSM.

**Venere**
- Data della rimozione: alla fine del 2025 secondo [TRAPANI.md](TRAPANI.md) e La Sicilia, il 18 agosto 2026 secondo Trapanisi. Data del ritorno.

**Dati e licenze**
- SITR: licenza esplicita del livello MDT (scrivere a area2.sitr@regione.sicilia.it) e precisione del 2013.
- MASE: anno del volo su Trapani e sistema di riferimento dei file.
- AW3D30: termini aggiornati. EU-DEM: stato attuale.
- ISTAT 2011:
  - file `dati-cpa_2011.zip` (variabili) e `R19_11_WGS84.zip` (sezioni della Sicilia), da https://www.istat.it/notizia/basi-territoriali-e-variabili-censuarie/;
  - codici delle variabili sull'epoca di costruzione, sul numero di piani e sul materiale degli edifici;
  - licenza e dimensioni dei file.

**Minecraft 26.4**
- Limiti di altezza della dimensione; evento di rendering per lo sfondo lontano; compatibilità con Distant Horizons; prestazioni con 60 sezioni per chunk e con i nuovi modelli.
