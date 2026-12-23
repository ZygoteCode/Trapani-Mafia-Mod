# Napulicraft, terza lettura: i modelli 3D

23 dicembre 2026. Studio di sola lettura del commit `9a51d41` di Napulicraft (un commit solo dopo `80195958`, già studiato in [NAPULICRAFT.md](NAPULICRAFT.md)) e dei nostri modelli. Riguarda **solo i modelli**: città, dinamiche, tecnica e difetti del codice sono in altri due studi. Qui non si ripetono le regole della sezione 4 di NAPULICRAFT.md: si aggiungono.

Si prendono idee, proporzioni e tecniche; nessun file, codice, texture o modello. Le loro armi e gli oggetti legati alla droga non sono stati guardati.

**Come leggere.** «Misurato» = contato da uno script o letto nel codice con riga indicata. «Visto» = giudicato su immagini rese da me, con la stessa luce per tutti. «Stimato» = opinione o conto da verificare. Percorsi loro: dalla radice di `riferimenti/napulicraft`. Percorsi nostri: dalla radice della mod.

---

## In breve

1. Ieri i loro mezzi erano cubi come i nostri, spesso peggiori. Oggi auto, motorino, autopompa, navi, elicottero, aereo, attrezzature sportive e sala giochi sono **mesh**: superfici fatte di quadrilateri liberi, con un disegno solo proiettato sulla fiancata. In questo campo **ci hanno superato nettamente**: la nostra utilitaria ha 38 direzioni di faccia, la loro 402.
2. La differenza non sta nella texture: sta nella **sagoma**. Resi tutti neri, i loro mezzi si riconoscono; il nostro elicottero e il nostro motorino molto meno.
3. La tecnica si può portare da noi **senza toccare i renderer**. Ho provato, eseguendo le classi vere di Minecraft 26.4, che un normale `ModelPart` accetta facce oblique: animazioni, fari, frecce e insegne dei nostri mezzi continuano a funzionare.
4. Per i **blocchi** il JSON di Minecraft resta fatto di parallelepipedi, ma la Fabric API che già usiamo permette un tipo di modello nostro che produce facce qualsiasi, disegnate insieme al chunk.
5. **Persone, vegetazione, insegne, botteghe viste intere, luci e interni dei mezzi: siamo migliori noi.** Non vanno rifatti in mesh.
6. Trovati alcuni difetti nostri che si correggono subito: l'emblema del leggio schiacciato 2,4 volte, il candeliere votivo con due ripiani sospesi nel vuoto, le mani del motociclista che non toccano il manubrio, «NETTEZZA» che si legge male, una fessura nello scafo di traghetto e crociera.

**Una scelta spetta al proprietario:** quanto allontanarsi dallo stile a cubi. Proposta: mesh **a faccette nette, con pixel visibili**, solo per ciò che nella realtà è curvo o obliquo (mezzi, scafi, velivoli, statue, palloni, reti, ruote). Prima di tutto si fa **una sola auto** ([NC3-206]) e la si guarda accanto a quella di oggi.

---

# Parte 1. Il loro metodo, passo per passo

## 1.1 La catena

| Passo | Che cosa fanno | Dove |
|---|---|---|
| 1 | Uno script JavaScript gira **dentro Blockbench** (formato libero) e dichiara materiali, disegni e facce in **metri**: x a destra, y in alto, fronte verso −z | `tools/blockbench/mesh.js:1-3` |
| 2 | Un piccolo server locale serve gli script e salva i risultati, accettando solo due cartelle | `tools/blockbench/bridge.mjs:8,20` |
| 3 | La stessa definizione produce tre cose: il JSON delle facce, una PNG per livrea, il `.bbmodel` | `mesh.js:174-198` |
| 4 | Il client legge il JSON e lo disegna | `src/features/core/client/java/dev/napuli/client/MeshModel.java` |
| 5 | Gli oggetti fermi passano da un tipo di oggetto speciale mostrato con un'entità `item_display` | `MeshItem.java:28,31-37` |
| 6 | Un giro fotografico nel gioco fa le immagini di controllo | `src/features/world/client/java/dev/napuli/ModelPhotoTest.java` |

Il formato è semplice: per ogni parte un perno, un eventuale genitore e una lista piatta di cinque numeri per angolo (x, y, z, u, v), quattro angoli per faccia (`mesh.js:177`). Le parti trasparenti hanno il nome con il suffisso `:vetri` (`MeshModel.java:59-64`).

## 1.2 Come disegnano le forme

Tutto nasce da pochi attrezzi (`mesh.js:89-158`):

- **`loft`, la pelle tra anelli** (righe 96-104). Si danno le sezioni di un oggetto, una dopo l'altra, e lo script tende le facce tra l'una e l'altra. Con questo solo attrezzo fanno fusoliera, serbatoi, sella, fumaiolo, birillo, mazza, pneumatico. È il più importante.
- **`grid`, la superficie da una funzione** (135-139): fiancate, cofano, parabrezza, telone del gozzo, scafi.
- **`tube`** (122-127) prisma o cono con quanti lati si vuole; **`bar`** (129-133) barra dritta tra due punti; **`disc`** (154-158) disegno tondo; **`box`** (107-112) scatola con un materiale per lato e lati omessi; **`wheel`** (141-152).
- La faccia **si gira da sola verso l'esterno**: si passa un punto interno e, se la normale guarda da quella parte, gli angoli si scambiano (90-92). Toglie di mezzo l'errore più comune delle mesh.

**Carrozzeria** (`mezzi.js:64-90`). Non è scolpita, è calcolata: una **pianta** di mezza auto (naso, spigolo tondo, fianco appena bombato, spigolo di coda), un profilo di **rientro** che cambia con l'altezza (il fianco è più largo a metà che in alto e in basso) e il bordo inferiore che **sale ad arco sopra le ruote**. Le due metà nascono speculari. Le sezioni si infittiscono dove c'è la curva e restano larghe dove la lamiera è piana.

**Passaruota** (`mezzi.js:95-100`, `flotta.js:72`). Tre pezzi: tunnel scuro, parete interna, **labbro sporgente**. È ciò che fa sembrare la ruota dentro l'auto e non incollata.

**Ruota** (`mesh.js:141-152`). Da 16 a 18 lati, spalla del pneumatico più stretta del battistrada, gradino del cerchio, disco con il cerchione disegnato a 40-46 pixel per metro. La loro ruota è credibile per la **spalla smussata e il disco rientrato**, più che per il numero di lati.

**Scafo** (`flotta.js:104-120`). Una funzione sola per tutte le barche: larghezza lungo la nave con un seno, linee più affilate in basso, bordo che si alza verso prua, prua inclinata, murata con spessore, ponte. Cambiando una decina di numeri diventa gozzo, motoscafo, traghetto, mercantile.

**Vetri.** Superfici a parte, scure e per metà trasparenti (`mezzi.js:18`), senza grana, disegnate dopo il resto. Dietro ci sono davvero sedili, volante, cruscotto e un rivestimento interno chiaro (`mezzi.js:91-92,114,152-158`). I montanti neri sono disegnati, non modellati.

**Reti e ringhiere.** Una faccia sola con texture trasparente, doppia se si vede da due lati (`flotta.js:10-11`, `sport.js:92-107`, `sala.js:13,114`). La porta da calcio costa 132 facce.

**Sfere** (`sport.js:5-31`). Ogni pixel della texture sa **in che direzione guarda** e si colora di conseguenza: i pannelli del pallone hanno la stessa grandezza all'equatore e ai poli.

## 1.3 Coordinate della texture e densità

- Due tipi di materiale: il **campione** piccolo che si ritaglia (`mat`) e la **proiezione** (`proj`, `flanks`, `mesh.js:67-71,75-86`): il disegno intero della fiancata, in metri, cade sulla superficie lungo un asse. Fughe delle portiere, fari, scritte e strisce attraversano decine di facce senza interrompersi. È la seconda idea più importante dello studio.
- La fiancata sinistra e quella destra sono due disegni; quello specchiato **non specchia le lettere** (`mesh.js:14-17,71`).
- Densità misurata: mediana di 61 mesh **29,7 pixel per metro**; navi 8 (scritte a 12); targhe e quadranti 60-110; bersaglio delle freccette 520 (`sala.js:153`).
- Un foglio solo per modello, 256 per auto e moto, 512 per l'autopompa, 1.024 per le navi. Si riempie solo tra il 4 e il 56%: spreco di memoria, non di tempo.
- **Una livrea è una tavolozza**: lo stesso modello dipinto con altri colori e scritte (`mezzi.js:260-266`): sei auto e cinque motorini dalla stessa mesh.

## 1.4 Pittura

- Luce dipinta: solo una sfumatura verticale leggera, dal 3 al 20% (`mesh.js:25-28`). Il resto lo fanno le facce, che hanno inclinazioni diverse e quindi luci diverse.
- **Fughe, non bordi**: una linea più scura del 38% attorno a portiere, sportello, portellone (`mezzi.js:30-39`).
- Usura quasi assente: ruggine a colature sul mercantile (`flotta.js:176`) e poco altro.
- Difetto: `fill` mette grana **su ogni pixel** (`mesh.js:26`). Da vicino il bianco sembra carta vetrata. È ciò che le nostre regole vietano già, e facciamo bene.

## 1.5 Come entra nel gioco e quanto costa

`MeshModel` crea `ModelPart` **vuoti**, uno per parte, con perni e genitori: i renderer li muovono come sempre. Le facce stanno in due elenchi separati, pieno e vetro, e si disegnano con `submitCustomGeometry` in due passate, `entityCutout` ed `entityTranslucent` (`MeshModel.java:120-127`). La posa viene **copiata** al momento dell'invio, perché le stesse parti servono al veicolo successivo prima che si disegni (riga 119).

Costo misurato in facce, che è la grandezza che conta: a ogni fotogramma il processore trasforma ogni angolo di ogni faccia, sia con la loro strada sia con i nostri `ModelPart`.

| | Nostra di oggi | Loro |
|---|---|---|
| Auto | 372 | 2.058 |
| Motorino | 252 | 1.268 |
| Venti auto vicine | 7.440 | 41.160 |

Per il traffico 2.058 facce sono troppe: una parte grossa sta in interni, doppie pelli e cruscotto (a occhio, non contata). Non c'è in tutto il loro codice un modello semplificato per la distanza (cercato in `MeshModel`, `MeshItem`, `CityVehicleRenderer`): da noi serve ([NC3-205]).

Gli oggetti fermi (distributore 601 facce, sala giochi, campi) sono **ridisegnati a ogni fotogramma** come entità. Per ciò che non si muove è la strada sbagliata: un modello di blocco si calcola una volta con il chunk.

## 1.6 La mesh è compatibile con Minecraft 26.4? Tre risposte

Verificato leggendo le classi del gioco con `javap` e, per il secondo punto, **eseguendole**.

1. **Modelli a blocchi in JSON: no.** `CuboidModelElement` conosce solo `from`, `to`, `rotation`, `faces`, `light_emission`, `shade_direction_override`, tra −16 e 32. Una rotazione può avere tutti e tre gli assi insieme (`x`, `y`, `z`, come già fa `tools/oggetto_bb.py:77`), ma resta un parallelepipedo.
2. **Entità con `ModelPart`: sì, e meglio di come fanno loro.** `ModelPart.Cube` ha un elenco pubblico di sei `Polygon`, e `ModelPart.Polygon(Vertex[], Vector3fc)` è pubblico. Ho costruito un cubo, sostituito i sei poligoni con quadrilateri obliqui e chiamato `render`: 24 vertici scritti, con posizione e normale giuste. Quindi **una mesh si può caricare in `ModelPart` normali, sei facce per «cubo»**, e tutto ciò che abbiamo (`VehicleModel`, `FariLayer`, `FrecceLayer`, `NaviRenderer`, clip di Blockbench) resta com'è.
3. **Blocchi con facce libere: sì, con la Fabric API.** `UnbakedModelDeserializer.register` accetta un tipo di modello nostro; il suo `UnbakedGeometry.bake` restituisce `BakedQuad` con quattro posizioni qualsiasi. Loro usano già facce libere nei blocchi per facciate, pavimenti e saracinesche (`RealPen.java:65-86`, `SurfaceModel.java:29-45`, `RealShutterModel.java:55-95`), con luce letta nella cella davanti alla faccia. Costo per fotogramma sul processore: nessuno in più, le facce stanno nel chunk.

Avvertenze pratiche:

- **Verso degli angoli.** Loro avevano i tetti neri perché gli angoli giravano dalla parte sbagliata (`MeshModel.java:145-148`). Il nostro caricatore deve avere una prova con una faccia per ciascuna delle sei direzioni.
- **Non nelle classi Java.** Oggi la geometria finisce in `VeicoliMesh.java`. Le circa 41.000 cifre di un'auto in mesh supererebbero il limite di 64 KB per metodo: serve un file di risorse.
- **Non leggerlo come loro.** `MeshModel.java:41` legge direttamente dal jar dentro il costruttore: ignora i pacchetti di risorse e lancia un errore se il file manca.

## 1.7 Come fotografano e controllano

- **Studio nel gioco** (`ModelPhotoTest.java:14-79`): un pavimento liscio sul mare, tutti i colori di un mezzo in fila, viste da davanti e da dietro, **persone sedute sopra** (righe 115-119), poi le stesse cose al loro posto vero. Un secondo giro mette in fila tutti i mestieri, otto per fila.
- Il giro sa che le auto di servizio vengono mandate via dalla città: le crea **un attimo prima** della foto (righe 69-70).
- `tools/real-map/flotta.py` controlla che progetto, texture ed esportazione coincidano. **È già rotto**: cerca `models/item/<nave>.json` fatti di cubi, che nel commit nuovo non esistono più. Un controllo non aggiornato con il metodo vale zero.
- Per le mesh non c'è nessun controllo automatico di facce rovesciate, fessure o scritte. I difetti qui sotto lo dimostrano.

## 1.8 Gli errori che hanno corretto, e quelli rimasti

**Corretti da loro, da non rifare noi**

| Errore | Rimedio | Dove |
|---|---|---|
| Tetti scuri | angoli della faccia nell'altro verso | `MeshModel.java:145` |
| Tutte le auto nella posa dell'ultima | posa copiata all'invio | `MeshModel.java:119` |
| Ruota a scatole che sfarfalla girando | fette che condividono il bordo e non si sovrappongono | `RoadBody.java:14` |
| Cappello che buca il tetto | sedili abbassati | `mezzi.js:250,256` |
| Mani e piedi fuori posto col modello nuovo | sella, pedana e manopole disegnate **dove chi guida le aveva già** | `mezzi.js:166` |
| Codice del movimento da riscrivere | nomi delle parti lasciati uguali | `mezzi.js:2` |
| La rete copre la visuale di chi batte | rete dietro come parte a sé, che si nasconde | `sala.js:122` |

**Rimasti (visti nelle mie immagini)**

- La scritta sulla pensilina del distributore è **specchiata su un lato**: lo stesso disegno sta davanti e dietro (`strada.js:21,46`).
- «CARABINIERI» sulla fiancata non si legge: Arial a sette o otto pixel con soglia fissa, le lettere si fondono (`mesh.js:48-54`, `mezzi.js:260`).
- «VIGILI DEL FUOCO» sul muso dell'autopompa arriva allo spigolo e la prima e l'ultima lettera vengono tagliate (`flotta.js:45`).
- Tetto del distributore stirato a circa 3 pixel per metro (misurato 2,8): quando la faccia è più grande del campione, la texture si allarga (`mesh.js:85`).
- Autobus, ambulanza e carro attrezzi sono ancora a scatole accanto all'auto in mesh: due stili nella stessa strada.
- Kebab, spiedo e saracinesca (`kebab.js`, `shutters.js`) sono cubi con puntini: non migliori dei nostri.
- Livree vere (Carabinieri, taxi del Comune) e un tondino rosso sul muso che ricorda un marchio reale: **da non prendere**.

---

# Parte 2. Misure

Script mio, in sola lettura sui `.bbmodel`. «Direzioni» = orientamenti diversi delle facce: 6 è una scatola; più il numero è alto più la forma curva. «Densità» = pixel per blocco del progetto, mediana pesata per area. I numeri del loro commit sono delle sole mesh, salvo dove è scritto «cubi».

## 2.1 I loro (18 modelli del campione)

| Modello | Facce | Direzioni | Densità | Misure (m) | Texture |
|---|---|---|---|---|---|
| utilitaria | 2.058 | 402 | 30 | 2,5 × 2,1 × 4,6 | 256, 6 livree |
| motorino | 1.268 | 469 | 32 | 1,1 × 2,0 × 2,8 | 256, 5 livree |
| autopompa | 1.661 | 241 | 24 | 3,3 × 3,6 × 7,8 | 512 |
| traghetto | 1.661 | 176 | 8 | 15 × 24 × 71 | 1.024 |
| mercantile | 893 | 117 | 8 | 14 × 25 × 80 | 1.024 |
| gozzo | 483 | 168 | 35 | 2,7 × 2,9 × 6,6 | 512 |
| motoscafo | 597 | 191 | 31 | 2,5 × 2,9 × 7,9 | 512 |
| elicottero | 702 | 290 | 18 | 13,7 × 14,7 × 16,4 (con benna) | 1.024 |
| aereo anfibio | 649 | 204 | 24 | 28,7 × 9,1 × 20,2 | 1.024 |
| porta da calcio | 132 | 38 | 48 | 7,6 × 2,6 × 2,1 | 512 |
| canestro | 162 | 60 | 29 | 1,8 × 3,9 × 2,1 | 256 |
| biliardo | 423 | 100 | 50 | 1,5 × 2,6 (lampada a parte) | 512 |
| calcio balilla | 821 | 22 | 31 | 1,2 × 1,0 × 1,3 | 512 |
| pista da bowling | 543 | 106 | 23 | 2,3 × 5,4 × 25 | 1.024 |
| distributore | 601 | 64 | 2,8 (stirato) | 8 × 4,1 × 4,6 | 512, 3 livree |
| pallone da calcio | 160 | 144 | 90 | 0,5 | 128 |
| spiedo (cubi) | 270 | 6 | 31 | 0,9 × 1,5 × 0,8 | 128 |
| saracinesca (cubi) | 156 | 6 | 32 | 1 × 1 × 0,4 | 128 |

Tutte le 61 mesh insieme: 18.556 facce, mediana 113, direzioni mediana 26.

## 2.2 I nostri comparabili (20 modelli)

| Modello | Scatole | Facce | Direzioni | Densità nel gioco | Texture |
|---|---|---|---|---|---|
| veicoli/utilitaria | 62 | 372 | 38 | 16 | 256, 4 colori |
| veicoli/motorino | 42 | 252 | 26 | 16 | 128 |
| veicoli/motocarro | 107 | 642 | 30 | 16 | 256 |
| veicoli/autobus | 117 | 702 | 20 | 16 | 512 |
| veicoli/cisterna | 64 | 384 | 18 | 16 | 1.024 × 640 |
| veicoli/fuoristrada | 42 | 252 | 18 | 16 | 512 |
| soccorso/carro_attrezzi | 40 | 240 | 10 | 16 | 512 × 256 |
| pulizia/spazzatrice | 30 | 180 | 6 | 16 | 512 × 256 |
| navi/traghetto | 79 | 474 | 42 | 4 (scala 4, circa 91 m) | 1.024 × 512 |
| navi/crociera | 263 | 1.578 | 42 | 4 (circa 147 m) | 1.024 |
| navi/peschereccio | 108 | 648 | 38 | 8 (circa 25 m) | 512 |
| regata/gozzo_regata | 67 | 402 | 14 | 16 | 256 |
| arredi/gozzo | 28 | 168 | 14 | 16 | 128 |
| aib/elicottero | 29 | 174 | 6 | 8 | 512 × 256 |
| aib/anfibio | 24 | 144 | 6 | 8 | 1.024 × 512 |
| palasport/porta_calcetto | 15 | 59 | 6 | 16 | 64 |
| palasport/canestro | 14 | 66 | 10 | 17 | 64 |
| botteghe/biliardo | 29 | 83 | 6 | 16 | 64 × 32 |
| oratorio/calcio_balilla | 35 | 176 | 6 | 37 | 64 |
| botteghe/sacco_boxe | 2 | 10 | 6 | 21 | 64 |

Per famiglie: `botteghe` 80 modelli, mediana 18 facce e **6 direzioni**; `interni` 68, mediana 18 e 6; `arredi` 56, 102 e 10; `personaggi` 90, 30 e 6; `veicoli` 12, 378 e 25; `navi` 7, 474 e 38. Non hanno neppure un pezzo ruotato 70 botteghe su 80 e 52 interni su 68.

**Tre misure che cambiano il giudizio**

1. **Rapporto costo-forma.** La loro auto costa 5,5 volte la nostra e ha 10 volte le direzioni. La nostra crociera costa quasi quanto il loro traghetto (1.578 contro 1.661) con un quarto delle direzioni: **le nostre facce sono spese in scatole, non in curve**.
2. **Texture stirata da noi.** Superficie con pixel non quadrati (rapporto oltre 1,6): nei mezzi 0%, ma `politica/leggio_comizio` 98%, `politica/urna_elettorale` 96%, `dispensa/quadara` 65%, `oratorio/calcio_balilla` 57%, `podere/casotto_attrezzi` 49%. Nasce da `Paint`, che «stira» il ritaglio sulla faccia (`tools/gen_architettura.py:29-42`). Su legno e intonaco non si nota; **su un simbolo sì**: l'emblema tondo del leggio è disegnato su un foglio 256 × 160 e finisce su una faccia di 10 × 15 (`tools/gen_politica.py:177-187`), quindi è schiacciato 2,4 volte. Anche loro hanno dal 4 al 39% di superficie così sui mezzi: in buona parte sono zone piegate della proiezione, a tinta unita.
3. **Tutta l'auto è «trasparente».** `VehicleModel.java:21`, `NaviRenderer.java:67`, `TreniRenderer.java:48`, `FuniviaRenderer.java:61` e `AereiRenderer.java:43` disegnano il modello intero con `entityTranslucent`, che riordina le facce a ogni invio (`sortOnUpload`, letto in `RenderTypes`); `entityCutout` no. Solo i vetri ne hanno bisogno.

## 2.3 Giudizio onesto sulle immagini

| Soggetto | Meglio | Perché (visto) |
|---|---|---|
| Auto | **loro**, di molto | parabrezza inclinato, cofano bombato, passaruota, ruote tonde, sedili dietro il vetro. La nostra è simpatica ma è una berlina a gradini |
| Motorino | **loro**, di molto | scudo curvo, sella, manubrio, marmitta. Il nostro ha ruote piccolissime e fianchi a scatola |
| Mezzi pesanti | **loro** | muso inclinato, serrande, scaletta. I nostri camion hanno la cabina come un cubo; la cisterna ha però ottimi volumi e il guidatore |
| Elicottero e anfibio | **loro**, di molto | i nostri sono gli unici mezzi che chiamerei ancora segnaposto |
| Navi grandi | pari | loro scafo e fumaiolo; **nostre** la crociera (balconi, piscina, scialuppe) e l'aliscafo, più ricchi |
| Peschereccio | **noi** | arco, reti, gomme, ruggine: racconta un mestiere |
| Gozzo | **loro** nella forma, **noi** nei colori | la nostra prua è una piega unica |
| Motocarro della frutta | **noi** | nessun loro modello ha altrettanto carattere |
| Autobus | **noi** | il loro è ancora a scatole; il nostro ha interni e insegna della linea |
| Biliardo | **loro** nella fattura | attenzione: il nostro senza buche è giusto per la stecca e le boccette italiane. **Non si copiano le buche** |
| Calcio balilla | **loro** | ometti con testa, maglia, pantaloncini; i nostri sono stecche colorate |
| Porta e canestro | **loro** | rete sottile contro rete larga due pixel |
| Pallone | **loro** | il nostro è un dado |
| Distributore | pari | la nostra colonnina si legge meglio; loro hanno tettoia e pistole con il tubo |
| Saracinesca, cibo, banchi | **noi** o pari | i loro sono cubi con puntini |
| Persone | **noi**, di molto | loro: facce piatte con due occhi di un pixel (`staff.py:25-30`); noi nasi, baffi, corporature, accessori |
| Vegetazione | **noi** | fioriera, vaso di gerani, palma in vaso sono tra le nostre cose migliori |
| Insegne delle botteghe | **noi** | «CONSERVE», «MARMI», «GITE IN BARCA» si leggono da lontano |
| Pezzi rifatti ieri | **noi** | cestino, bitta e nassa a ottagono reggono il confronto con le mesh anche da vicino |

---

# Parte 3. Guida pratica per noi

## 3.1 Quale tecnica usare

| Se il pezzo… | Tecnica |
|---|---|
| è fatto di piani e angoli retti (mobili, banchi, infissi, casse, scale) | parallelepipedi, come oggi |
| è tondo e verticale, sotto il blocco | `tondo()` a ottagono (`gen_rifatti.py:30`) |
| è curvo in due direzioni, o è lungo e affusolato (carrozzeria, scafo, fusoliera, statua, pallone) | **mesh** |
| è un reticolo (rete, ringhiera, traliccio lontano) | una faccia con texture trasparente |
| è vegetazione | piani incrociati con ritaglio |
| è una persona | scatole, sempre: è il linguaggio del gioco |
| si muove | parte con il suo perno, dentro un'entità |
| sta fermo | modello di blocco, anche se mesh; mai un'entità che si ridisegna |

**Tetti di facce proposti (stima, da tarare nel gioco):** pallone 120, arredo in mesh 250, statua 500, moto 700, velivolo 900, auto del traffico 1.000, mezzo pesante 1.300, nave 1.800. Il modello di oggi serve da versione lontana.

## 3.2 Ricette

**Carrozzeria**
1. Fiancata, fronte, retro e pianta disegnate in metri **prima** del modello, da più foto dello stesso tipo di mezzo, mai di un modello solo.
2. Pianta di mezza auto con lo spigolo tondo (raggio 20-25 cm), 7 righe in altezza, rientro di 5 cm in basso e in alto.
3. Più sezioni ai passaruota (8 per arco) e agli spigoli (4), una sola in mezzo alla portiera.
4. Passaruota sempre in tre pezzi: tunnel scuro, parete, labbro di 1-2 cm.
5. Fughe disegnate nella proiezione al 62% del colore; paraurti, fascia paracolpi e montanti in nero opaco. Una sola sfumatura verticale, niente grana sopra l'1-2%.
6. Il cofano e il parabrezza **non** sono verticali: è ciò che più distingue un'auto da una scatola.

**Vetro**
- Superficie a parte, scura (non azzurra) e trasparente al 40-50%, senza grana. Un riflesso diagonale netto solo sul parabrezza; il nostro riflesso ogni 17 pixel ripetuto su tutti i vetri (`gen_veicoli.py:93-95`) si riduce a uno per vetro.
- Dietro il vetro ci deve essere qualcosa: sedili, volante, una fascia scura di cruscotto. Un vetro cieco si fa grigio-verde scuro, mai celeste pieno.
- Nelle vetrine resta la nostra regola: vetro arretrato rispetto al telaio.

**Metallo**
- Verniciato: tinta piena e sfumatura. Zincato: chiaro, con colature verticali larghe due pixel. Cromato: tre bande nette (chiaro, scuro, chiaro), non una sfumatura. Ghisa: scura, spigolo superiore più chiaro.
- Ruggine solo dove l'acqua si ferma, come già in `gen_rifatti.py:88-95`.
- Lamiera ondulata e serrande: il rilievo si **disegna** con quattro toni per passo; si modella solo la prima e l'ultima doga.

**Pietra e massi**
- Edifici: come oggi. Massi, mucchi e scogli: una **griglia di altezze** irregolare di 5 × 5 o 6 × 6 punti, facce nette, due toni; mai cubi ruotati con macchie sparse (`protezione/masso_frana` sembra un dado).
- Statue: anelli lungo il corpo (8 lati), poi 4-6 pieghe lunghe del panno come facce sporgenti. Un colore, luce dalle facce.

**Legno**
- Venature nel senso della lunghezza del pezzo, una fuga scura ogni tavola, testa della tavola più chiara. Scafi: tavole che seguono la curva, quindi proiezione laterale e non campione ritagliato.

**Tessuto**
- Tende e ombrelloni: superficie curva con 2-4 divisioni e **freccia** in mezzo (il telone cala o si gonfia di pochi centimetri), righe che seguono lo spicchio, balza con il bordo smerlato in trasparenza.
- Coperte e lenzuola: piano con il bordo inferiore ondulato di un pixel; pieghe come bande larghe due pixel.
- Sacchi, sedili, cuscini: `loft` di 4 anelli, più largo al centro.

**Insegne e scritte**
- Il testo ha un ritaglio suo con **lo stesso rapporto della faccia**: se si stira, il generatore si ferma.
- Sotto i 9 pixel di altezza si usa un carattere disegnato a mano, non un font rimpicciolito. Il 3 × 5 va bene per numeri e parole corte; N, M, V e W a tre pixel si confondono: dai 7 pixel in su si passa a 5 × 7.
- Margine di almeno mezza lettera dal bordo, più largo se la faccia gira l'angolo.
- Specchio: ogni pezzo con una scritta si guarda da **tutti e due i lati**.

**Vegetazione**
- Piani incrociati (tre a 60 gradi meglio di due), sagoma frastagliata, tre verdi, fiori a gruppi di 2-4 pixel verso il bordo esterno. Rami legati e siepi: cuore pieno più piccolo e **piani frastagliati che sporgono**, non un cubo con la texture a scacchi.
- Frutti: ottagono piccolo, una luce in alto.

**Persone**
- Il nostro modello resta. Da migliorare tre cose sole: le **mani toccano** ciò che tengono; le figure secondarie (arbitro, cestisti, equipaggi) ricevono il volto dei cittadini; le divise si riconoscono da taglio e fasce, non da stemmi.
- Divise da lavoro: due bande rifrangenti alte due pixel, casco con bordo e sottogola, tasche; tre toni, non uno.

**Mezzi in generale**
- Origine al suolo sotto il centro, fronte −z, unità in metri nel generatore. Ruote con perno sull'asse, porte con perno sulla cerniera, sterzo come parte con le manopole.
- Sella, volante e pedane si disegnano **attorno alla posa di chi guida**, e i nomi delle ossa non cambiano.
- Un modello, più livree: colore, fascia, scritte e lampeggiante vengono da una tavolozza.
- Niente marchi, targhe inventate, niente frontali che imitino una casa precisa.

## 3.3 Lista di controllo prima di accettare un modello

Automatico (il generatore si ferma):

1. Facce entro il tetto della sua classe; nessuna degenere.
2. Nessuna faccia sovrapposta (`facce.py`, `FacceTest`), anche per le mesh.
3. Nessun gruppo di pezzi **staccato** dal resto, salvo elenco dichiarato.
4. Mesh chiusa dove deve esserlo: ogni bordo condiviso da due facce, o dichiarato aperto; normali verso l'esterno.
5. Pixel quadrati entro il 25% su ogni faccia che porta un segno o una scritta.
6. Densità 16 per gli arredi, 32 per i mezzi (con segni larghi almeno due pixel), 8 per navi e velivoli grandi con scritte a 16.
7. Pixel isolati sotto l'1%; nessun colore estraneo al materiale.
8. Misure vere entro il 5% da quelle dichiarate nel generatore.

A occhio, su un foglio solo:

9. **Tutto nero** a tre quarti e di fianco: che cos'è? Se non si capisce, si cambia la forma.
10. A 2, 8 e 25 blocchi.
11. Davanti, dietro, sotto e dall'alto; le scritte da entrambi i lati.
12. Accanto a una persona, e con qualcuno seduto o al lavoro: mani, piedi, testa.
13. In fila con la sua famiglia: stesso peso di linee, stessa luce, stessi neri.
14. Di giorno, di notte, con la pioggia e, per i mezzi, a fari accesi.
15. Contenuto: nessun marchio, nessuno stemma vero, nessuna livrea riconoscibile.

## 3.4 I nostri modelli da rifare, in ordine

| # | Modello | Che cosa cambia | Tecnica | Voce |
|---|---|---|---|---|
| 1 | `aib/elicottero`, `aib/anfibio` | fusoliera a sezioni, vetrata, derive rastremate, eliche svergolate con disco trasparente, benna tonda | mesh | 210 |
| 2 | `veicoli/utilitaria` | cofano e parabrezza inclinati, spigoli tondi, passaruota, ruote a 16 lati | mesh | 206 |
| 3 | `veicoli/motorino` | scudo curvo, sella, ruote da 1,7 volte, mani sulle manopole | mesh | 208 |
| 4 | cabina di `autocarro`, `cisterna`, compattatore, cestello, `carro_attrezzi` | **una cabina sola** ben fatta per tutti | mesh | 207 |
| 5 | `pulizia/spazzatrice` | vetri veri, montanti, scritta leggibile, spazzole tonde | mesh e cubi | 214 |
| 6 | `arredi/gozzo`, `regata/gozzo_regata` | scafo a curva continua, dritto di prua unito alle tavole | mesh | 211 |
| 7 | `navi/traghetto`, `crociera`, `aliscafo` | prua continua, fessura chiusa, fumaioli rastremati | mesh solo per lo scafo | 211 |
| 8 | ruote di tutti i mezzi | profilo con spalla e cerchio rientrato | mesh | 213 |
| 9 | statue, busto, fontane (già in [NC2-24]) | corpo ad anelli, panno a pieghe lunghe | mesh di blocco | 221 |
| 10 | `basket/pallone`, palla di arbitro e cestista | sfera | mesh | 218 |
| 11 | `porta_calcetto`, `canestro` | rete a un pixel, ferro tondo | cubi, `tondo`, ritaglio | 217 |
| 12 | `sacco_boxe`, `cyclette`, `calcio_balilla` | sacco cilindrico con catene; pedali e volano; ometti veri | `tondo` | 219 |
| 13 | `biliardo` | gambe tornite, sponde inclinate, cinque birilli, bilie tonde, niente quadri sul panno | cubi e sfere | 219 |
| 14 | `candeliere_votivo` | montanti che reggono i tre ripiani | cubi | 224 |
| 15 | `leggio_comizio` | emblema tondo davvero | texture | 216 |
| 16 | `masso_frana`, `mucchio_sale`, `rete_pesca` | griglia di altezze; rete in falde trasparenti | mesh di blocco | 223 |
| 17 | `quadara`, `serbatoio_tetto` | pentola e serbatoio tondi | `tondo` | 238 |
| 18 | `affettatrice`, `bilancia_bottega`, `coperto`, `lettino_medico` | lama tonda, piatto e quadrante, piatti tondi, lettino con schienale e ruote | `tondo` | 220 |
| 19 | `lampadario`, `wc`, lavabo, vasca | forme tonde al posto dei dadi | `tondo` | 238 |
| 20 | `alloro_porta`, `fascine_potatura`, `melone_appeso`, `rovi` | piani frastagliati | ritaglio | 222 |
| 21 | `treni/carrozza` | frontale inclinato al posto dei gradini | mesh della sola testata | 237 |
| 22 | `arbitro`, `cestista` | volto dei cittadini | texture | 225 |

**Da non toccare:** peschereccio, motocarro della frutta, autobus dentro, crociera sopra il ponte, i capi e i 23 personaggi, panaru, fioriera, vaso di gerani, cestino, bitta, nassa, lampione storico, panchina della villa, insegne dei laboratori, scivolo, gru.

## 3.5 Modelli nuovi per le fasi 26-32

Misure generali di categoria, **da controllare con foto di riferimento** prima di disegnare. «R» = riuso.

| Fase | Modello | Misure (m) | Parti che si muovono | Note |
|---|---|---|---|---|
| 26 | Autopompa | 7,5 × 2,5 × 3,2 | ruote, sterzo, serrande, scaletta, lampeggianti | cabina di [NC3-207] allungata |
| 26 | Autobotte dei pompieri | 8 × 2,5 × 3,2 | ruote, lampeggianti | R: cisterna, altra livrea |
| 26 | Autoscala | 10 × 2,5 × 3,3 | torretta, tre tronchi, cestello, quattro stabilizzatori | l'unico davvero nuovo; traliccio in trasparenza |
| 26 | Autogrù, mezzo di soccorso tecnico | 8 × 2,5 × 3,3 | braccio, verricello | R: cabina e cestello |
| 26 | Fuoristrada antincendio, carrello, gommone | 5,3; 4 | ruote, motore | R: fuoristrada, scafo |
| 26 | Elicottero e aereo da lancio | 13; 20 × 28 | eliche, benna, sportelli | [NC3-210] |
| 26 | Manichetta stesa e avvolta, lancia, idrante a colonna e a pozzetto, estintore, scala all'italiana, telo di salvataggio, motopompa | — | manichetta a tratti | la manichetta curva si fa con `tube` lungo i punti |
| 26 | Casco, giaccone con bande, autorespiratore, termocamera spenta e accesa | — | visiera | sulle persone di oggi |
| 26 | Rimessa: portone a libro, palo, armadietti, quadro delle partenze, gong | porta 4 × 4,5 | portone, luci | blocchi |
| 26 | Lamiere d'auto piegate, albero caduto | — | — | R: auto con pannelli spostati, sobria, senza persone |
| 27 | Ambulanza | 6 × 2,1 × 2,7 | porte dietro e di lato, barella, lampeggianti | interno visibile |
| 27 | Automedica, trasporto sociale | 4,5; 5,5 | porte | R: utilitaria, minibus |
| 27 | Elicottero di soccorso | 13 × 3 × 4 | porta scorrevole, verricello, rotori | altra fusoliera del kit di [NC3-210] |
| 27 | Ambulanza marina | 12 × 3,6 | porta, barella | R: scafo |
| 27 | Barella con ruote pieghevoli, sedia da trasporto, letto elettrico, asta, carrello, paravento, monitor inventato | 1,95 × 0,55 | gambe, schienale | `tondo` per ruote e tubi |
| 27 | Radiografia, TAC, ecografo, poltrona prelievi, dialisi | anello 2,2 | lettino, anello | anello in mesh di blocco; niente marchi |
| 27 | Pronto soccorso: triage, numeri, sedie in fila, porta scorrevole, colonnina, macchinetta (R) | — | porte, numeri | |
| 27 | Elisuperficie: cerchio con H, luci a filo, manica a vento, recinto | 26 | manica, luci | segno su piano grande |
| 28 | Camion della colonna mobile, pulmino, cucina da campo, tenda da campo gonfiabile, torre faro, pompa idrovora, generatore, sacchi (R) | tenda 6 × 5 × 2,8 | luci, tubo | teloni a curva; colori neutri, scritte generiche |
| 28 | Pennone con bandiera, picchetto senza armi, corone, transenne (R), tribunetta, fanfara: trombe, tamburi, cappello piumato | — | bandiera, passo | piume a piani incrociati |
| 28 | Nave in visita e motovedetta | 50; 18 | radar, passerella | R: scafo; sagome inventate, nessun armamento |
| 31 | Stelline, fontana, bengala, candela, batteria, girandola, coriandoli | 0,1-0,4 | luce, girandola | confezioni con **etichetta leggibile**, nomi inventati |
| 31 | Palco, torre luci, chiatta dei fuochi, orologio del conto alla rovescia | 10 × 8 | numeri | R: cassa armonica, ponteggio |
| 31 | Tavola del cenone: lenticchie, cotechino, cassata, spumante, calici, tovaglia, cappellini | — | tappo | piatti tondi, calici a ottagono |
| 31 | Resti: cartucce, coriandoli a terra, bottiglie; scopa (R) e soffiatore | — | — | piani a terra, mai cubi |
| 32 | Distributore del numerino, sportello, cabina per fototessere, POS, urna del concorso | — | numeri, tenda | testi a rapporto giusto |
| 32 | Boa e bandiere del mare, torretta del bagnino, lettini, carretto della granita, bocce, tabellone di calcetto | — | bandiere, numeri | sfere e teli |

---

# Parte 4. Le voci

Sforzo: **S** un passaggio breve, **M** un pezzo di lavoro, **L** più pezzi. La roadmap è additiva: ogni voce indica dove si aggiunge.

### A. Gli attrezzi

**[NC3-201] Un corredo per le mesh, in Python** — L, fase 15
Che cosa: sezioni, superfici, tubi, barre, dischi, sfere, scafi, ruote, scatole, con proiezione dei disegni e tavolozze.
Come: `tools/mesh_bb.py` scritto da zero, in metri; stesso pittore pixel per pixel di `entita_bb.Skin`; esce un file di facce, le PNG e il `.bbmodel` di formato libero (il server MCP lo apre e lo rende: da provare sulle mesh).
File: nuovo; riusa `entita_bb.py`, `blockbench_mcp.py`.
Prova: un cubo, un cilindro e una sfera con normali tutte verso l'esterno; bordi condivisi da due facce; stesso file a ogni esecuzione.

**[NC3-202] La mesh dentro i `ModelPart` di sempre** — M, fase 15
Come: `MeshParts.carica(id)` legge `assets/trapani_mafia/meshes/<id>.json` dal gestore delle risorse e costruisce la radice con sei facce per `ModelPart.Cube`. Ossa con gli stessi nomi di oggi: `VehicleModel`, `FariLayer`, `FrecceLayer`, `InsegnaLinea` non cambiano.
File: `core` client (nuovo); `VeicoliMesh.java` e `NaviMesh.java` restano per i pezzi a scatole.
Prova: test con una faccia per direzione (normale e ordine degli angoli); nessuna eccezione se il file manca, ma il modello di prima.

**[NC3-203] Trasparente solo il vetro** — S, fase 15 (misura in fase 33)
Come: corpo in `entityCutout`, osso `vetri` in una seconda passata `entityTranslucent`, per veicoli, navi, treni, funivia e aerei.
File: `VehicleModel.java:21`, `NaviRenderer.java:67`, `TreniRenderer.java:48`, `FuniviaRenderer.java:61`, `AereiRenderer.java:43`.
Prova: stesse immagini di prima; facce riordinate per fotogramma solo quelle dei vetri. Da guardare: i pixel marcati 253 e 254 delle luci e i vetri a 84 e 140 di opacità.

**[NC3-204] Mesh nei blocchi** — M, fase 15
Come: un tipo di modello registrato con `UnbakedModelDeserializer`, che legge lo stesso file di facce e dà `BakedQuad`; `sync_arredi.py` assegna ogni faccia alla cella del suo centro, come oggi fa con gli elementi. Solo per statue, massi, mucchi, scogli, teli e sfere ferme.
File: `arredi` client, `tools/sync_arredi.py`, `FacceTest`.
Prova: una statua senza entità; il numero di entità della piazza non cambia; rotazione nelle quattro direzioni.

**[NC3-205] Da lontano il modello semplice** — S, fase 33
Come: oltre 40 blocchi (configurabile) si disegna il modello a scatole di oggi, che non si butta; oltre 90 senza interni.
File: `VehicleRenderer.java`, `NaviRenderer.java`.
Prova: conteggio delle facce con venti mezzi; il cambio non si nota in un filmato a passo d'uomo.

**[NC3-215] Un carattere che si legge** — S, fase 15, completa [NC2-26]
Come: 5 × 7 disegnato a mano, maiuscole, cifre e accenti, in un file solo al posto delle copie di `FONT` (`gen_veicoli.py:55`, `gen_botteghe_textures.py:390`, `gen_bici_stazione.py:25`, `gen_autobotte.py:29`, `gen_cestello.py:29`); il 3 × 5 resta sotto i 7 pixel.
Prova: foglio di tutte le scritte a 4, 8 e 16 blocchi; nessuna tocca il bordo.

**[NC3-216] Un simbolo tondo resta tondo** — S, fase 24, da fare subito
Che cosa: l'emblema del leggio è schiacciato 2,4 volte.
Come: foglio del leggio 10 × 15; `Paint` con `segno=True` rifiuta rapporti oltre il 25%.
File: `gen_politica.py:177-187`, `gen_architettura.py:29-42`; controllare `gen_paese.board`, `gen_oratorio.py`, `gen_podere.py`, `gen_dispensa.py`.
Prova: il generatore si ferma su un foglio sbagliato; immagine prima e dopo.

**[NC3-227] Il collaudatore dei modelli** — M, fase 15
Come: `tools/collauda_modello.py <gruppo>` con i punti 1-8 della lista di controllo; esito in una riga per modello; chiamato dagli strumenti di esportazione.
Prova: trova da solo il leggio, il candeliere e la fessura del traghetto.

**[NC3-228] Il foglio di prova** — M, fase 15, estende [NC2-27]
Come: per ogni pezzo sei riquadri: tre quarti, retro, sagoma nera, 2, 8 e 25 blocchi, con una persona accanto e la versione di prima. Un giro fotografico nel gioco sul modello del loro, **solo quando il proprietario lo chiede** e senza finestre.
Prova: il proprietario approva una famiglia da un foglio.

**[NC3-226] Movimenti senza sorpassi** — S, fase 15
Che cosa: tra due pose il gomito non deve superare la posa di arrivo.
Come: le nostre clip usano `CATMULLROM` (`entita_bb.py:201,263`), che può oltrepassare. Idea presa da `SportMotion.java:40-47`: velocità nulla dove il moto si inverte. Da noi si ottiene aggiungendo chiavi calcolate quando si esporta.
Prova: per ogni canale il massimo della curva non supera quello delle chiavi.

**[NC3-239] Un modello, molte livree** — S, fase 15
Come: tavolozza con carrozzeria, fascia, scritte, accessori visibili; vale per auto, furgoni, camion, elicottero.
Prova: taxi, scuola guida, automedica e auto dei cittadini dallo stesso file.

### B. I mezzi

**[NC3-206] L'utilitaria nuova: il pezzo di prova** — M, fase 15
Come: ricetta «carrozzeria», circa 1.000 facce, 32 pixel per metro, lunghezza come oggi (3,5 m) per non toccare parcheggi, sedili e collisione.
File: `gen_veicoli.py:529`, `VeicoliMesh`, texture `utilitaria_*`.
Prova: foglio di prova accanto a quella di oggi; occhi, volante e mani al posto giusto; fari, frecce, taxi e scuola guida funzionano. **Il proprietario sceglie prima di andare avanti.**

**[NC3-207] La cabina dei camion** — L, fasi 15 e 26
Come: una cabina avanzata con parabrezza inclinato, spigoli smussati, gradini, specchi sui bracci, calandra senza marchio; dietro, cassone, cisterna, compattatore, pianale, cestello.
File: `gen_veicoli.py:1061,1132`, `gen_compattatore.py`, `gen_cestello.py`, `gen_autobotte.py`, `gen_soccorso.py`.
Prova: galleria dei cinque mezzi; stesse misure di oggi entro 10 cm.

**[NC3-208] Il motorino** — M, fase 15
Come: scudo a doppia pelle, sella a sezioni, ruote di raggio 5 pixel (oggi 3), parafango ad arco, manubrio e ruota davanti che sterzano insieme, inclinazione in curva.
File: `gen_veicoli.py:320-357`, `VehicleModel.java`.
Prova: di fianco si vede un motorino anche tutto nero; mani sulle manopole.

**[NC3-209] Le mani su ciò che guidano** — M, fase 15
Che cosa: nella posa di riposo le mani del motociclista stanno sotto e prima del manubrio (`gen_veicoli.py:134-165,356`: un braccio dritto con un angolo a occhio, e `VehicleModel.setupAnim` non lo corregge).
Come: braccio in due segmenti con lo stesso calcolo già scritto per le gambe del ciclista (`leg`, stesso file); il punto di presa si dichiara nel mezzo.
Prova: distanza tra mano e presa sotto un pixel per ogni mezzo con guidatore.

**[NC3-210] Elicottero e aereo da lancio** — M, fase 26 [VF-14]
Come: fusoliera a 10-12 sezioni, ali e derive come superfici rastremate, eliche con torsione e **disco trasparente** quando girano, benna tonda; ruote o pattini.
File: `gen_aib.py`, `AibMesh.java`, `FuocoClient.java`.
Prova: sagoma nera riconoscibile a 100 blocchi; sotto 900 facce ciascuno; livrea inventata.

**[NC3-211] Uno scafo per tutte le barche** — M, fase 15
Che cosa: tavole piatte unite a spigolo; tra fianco e prua di traghetto e crociera si vede una **fessura** sotto la linea d'acqua, e nel gozzo della regata il dritto di prua resta staccato dalle tavole.
Come: funzione `scafo` nostra in [NC3-201]; ponti e sovrastrutture restano. Correzione rapida intanto: sovrapporre di un pixel la prima lastra di prua (`gen_navi.py:45-72`, `gen_regata.py:106-126`).
Prova: nessun bordo aperto; l'acqua non si vede attraverso lo scafo.

**[NC3-212] Autobus, corriera, minibus** — M, fase 15
Come: restano gli interni e le porte; nuovi soltanto frontale e coda appena curvi, passaruota con labbro, ruote di [NC3-213].
File: `gen_veicoli.py:652,806,1293`.
Prova: insegna della linea leggibile come oggi.

**[NC3-213] Ruote vere per tutti** — S, fase 15
Come: battistrada a 16 lati, spalla più stretta, cerchio rientrato, disco disegnato a 32 pixel; sostituisce `wheel()` (`gen_veicoli.py:103-131`) in tutti i mezzi in un colpo.
Prova: 64-100 facce per ruota; nessuno sfarfallio girando. È il miglioramento che rende di più per il lavoro che costa, appena c'è [NC3-202].

**[NC3-214] La spazzatrice** — S, fase 15, completa [NC2-24]
Come: vetri con montanti e posto di guida, spazzole tonde, aspiratore; «NETTEZZA» in 5 × 7 lontano dal bordo (`gen_spazzatrice.py:37`).
Prova: scritta letta a 8 blocchi.

**[NC3-237] La testata del treno** — S, fase 15
Come: solo la testata della carrozza, con frontale inclinato e vetro unico; il resto non si tocca (`gen_treno.py`).
Prova: niente gradini nella vista di fianco.

### C. Arredi e oggetti

**[NC3-217] Reti e ringhiere a un pixel** — S, fase 15
File: `gen_palasport.py`, `gen_rifatti.py` (nassa), `podere/rovi` in `gen_podere.py`.
Come: texture a 32-48 pixel per metro, maglia di un pixel, faccia doppia; pali tondi.
Prova: si vede chi sta dietro la rete a 10 blocchi.

**[NC3-218] Le palle rotonde** — S, fase 15 (utile alle bocce di fase 32)
Come: sfera da 12 × 6 facce, disegno calcolato sulla direzione; pallone da basket e da calcio, bocce, bilie, boe.
File: `gen_cestisti.py:131-139,198`, `PalloneRenderer.java`.
Prova: nessuna strozzatura ai poli; sotto 120 facce; rotola attorno al suo centro.

**[NC3-219] Circolo, oratorio, palestra** — M, fase 15
Come: biliardo **italiano** con cinque birilli e senza buche; calcio balilla con ometti in tre scatole (testa, maglia, gambe) e aste che escono; sacco cilindrico con quattro catene; cyclette con volano, pedali e sellino.
File: `gen_biliardo.py`, `gen_botteghe.py:435-456,576`, `gen_oratorio.py`.
Prova: foglio di prova della famiglia.

**[NC3-220] I ferri del mestiere** — M, fase 22
Come: affettatrice con lama tonda e carrello, bilancia con piatto e quadrante leggibile, coperto con piatti e bicchieri tondi, tagli di carne con sagome diverse, lettino con schienale.
File: `gen_botteghe.py:165,184,427,565`, texture relative.
Prova: riconoscibili senza nome.

**[NC3-221] Statue e fontane** — L, fase 15, completa [NC2-24]
Come: [NC3-204]; prima la figura nera, poi il corpo ad anelli, infine il panno. Vasche tonde a 16 lati.
File: `gen_monumenti.py` (`sirena_lucatelli`, `statua_garibaldi`). `statua_re`, `statua_nicchia`, `busto_pietra`, `fontana_saturno` e `fontana_tritone` **non hanno un generatore**: esistono solo come `.bbmodel` in `art/blockbench/arredi`, quindi vanno riscritti.
Prova: confronto con le foto (solo guardate); sotto 500 facce per figura.

**[NC3-222] Verde che non è un cubo** — S, fase 15
Come: `alloro_porta`, `fascine_potatura`, `melone_appeso`, `rovi` con la ricetta della vegetazione.
File: `gen_podere.py`, `gen_strada.py`.
Prova: nessuna sagoma rettangolare in nero.

**[NC3-223] Massi, sale, reti ammucchiate** — S, fase 20
Come: griglia di altezze con seme fisso, tre varianti ciascuno.
File: `gen_protezione.py`; `mucchio_sale` e `rete_pesca` hanno solo il `.bbmodel`, senza generatore.
Prova: tre varianti vicine non sembrano uguali.

**[NC3-224] I pezzi sospesi** — S, fase 15, chiude il ⏳ di [NC2-10]
Che cosa: il mio controllo segnala una cinquantina di modelli con gruppi che non toccano il resto. Quasi tutti sono distacchi voluti o di pochi centesimi (fogli, insegne). Certo e visibile: `botteghe/candeliere_votivo`, con **due ripiani di candele sospesi**. Da guardare: `ventilatore_piantana` (griglia), `passaggio_livello` (sbarra), `letto_ferro` (materasso), `poltrona_barbiere` (poggiatesta), `panca_attesa` (schienali), `lampione_grande` (mensole), `cassette_podere_*`.
Come: montanti dove mancano; elenco dichiarato delle eccezioni; test accanto a `FacceTest`.
Prova: il test non trova gruppi non dichiarati.

**[NC3-238] Il tondo in casa e in cucina** — M, fase 21
Come: `tondo()` per quadara, serbatoio sul tetto, lampadario a bracci con paralumi, wc, lavabo, pentole.
File: `gen_dispensa.py`, `gen_interni.py`, `art/blockbench/arredi/serbatoio_tetto.bbmodel`.
Prova: nessuna faccia sullo stesso piano; galleria prima e dopo.

### D. Persone

**[NC3-225] Un volto a chi lavora sullo sfondo** — M, fase 15
Come: arbitro, cestisti, rematori, guidatori e passeggeri ricevono occhi, naso e capelli dal repertorio di `gen_cittadino.py` e `gen_aspetti.py`; braccia con gomito dove si afferra qualcosa. Il loro sistema di volti non serve: è più povero del nostro.
File: `gen_cestisti.py`, `gen_regata.py`, `gen_veicoli.py:134`, `gen_mezzi_lavori.py`.
Prova: foglio con un cittadino accanto: stessa mano.

### E. I modelli nuovi

**[NC3-229] La flotta dei vigili del fuoco** — L, fase 26 [VF-5]. Dalla cabina di [NC3-207]: autopompa, autobotte, soccorso, autogrù, autoscala, fuoristrada, gommone. Rosso, fascia bianca, scritta «VIGILI DEL FUOCO» e «115» generiche, nessuno stemma. *Prova:* tutti in fila nella rimessa disegnata; l'autoscala si apre senza bucarsi.

**[NC3-230] Attrezzi e caserma** — M, fase 26 [VF-1, VF-8, VF-9]. Manichetta che segue i punti, idranti, lance, estintori, scala, divisa completa, portoni. *Prova:* la manichetta curva senza strappi su dieci punti a caso.

**[NC3-231] Ambulanza e barella** — L, fase 27 [OS-4, OS-5]. Furgone nuovo del corredo, interno con barella, sedile e armadietti; barella con gambe che si piegano. Bianco e arancio generici. *Prova:* la barella entra dalle porte e sta sul pavimento; mani dei soccorritori sulle maniglie.

**[NC3-232] Arredi dell'ospedale** — L, fase 27 [OS-7…OS-9, OS-12]. Letto, asta, carrello, paravento, triage, ecografo, radiografia, TAC, poltrone. Sobri, chiari, nessun marchio e nessuna schermata medica credibile. *Prova:* galleria con paziente e infermiere.

**[NC3-233] Elisoccorso ed elisuperficie** — M, fase 27 [OS-25, OS-27]. Seconda fusoliera del corredo, porta scorrevole, verricello; piazzola, luci, manica a vento che segue `Vento`. *Prova:* si sale dalla porta vera; di notte la piazzola si vede da 200 blocchi.

**[NC3-234] Le forze armate che aiutano** — M, fase 28 [FA-10…FA-17, FA-30…FA-34]. Camion, tenda, cucina, torre faro, idrovora, pennone, fanfara. **Solo servizio civile e cerimonie**: nessun mezzo armato in questo studio. *Prova:* campo di accoglienza montato su un prato.

**[NC3-235] San Silvestro** — M, fase 31 [CB-1, CB-2, CB-7, CB-15, CB-17, CB-34]. Confezioni con etichetta leggibile e nomi inventati, luci senza scoppio, tavola del cenone, palco, resti per terra. *Prova:* etichetta letta in mano e sullo scaffale; `accessibility.reduceEffects` rispettato.

**[NC3-236] La vita di tutti i giorni** — M, fase 32 (studio ALTRE_DINAMICHE: numerino e sportelli, bandiere del mare [AD-21], granita, bocce). Numerino, sportello, fototessere, bandiere del mare, torretta, granita, bocce. *Prova:* famiglie approvate con il foglio di prova.

## 4.1 In che ordine

1. **Subito, senza mesh:** 216, 224, 214, 211 (la sola fessura), 215.
2. **Gli attrezzi e un pezzo di prova:** 201, 202, 206, 228. Qui il proprietario decide lo stile.
3. **Se piace:** 213, 208, 209, 207, 210, 203, 205, poi 239 e 212.
4. **Blocchi curvi:** 204, 221, 223.
5. **Il resto degli arredi** a famiglie: 217-220, 222, 238, 225, 226, 237.
6. **Con le loro fasi:** 229-236, che costano molto meno se 201, 202 e 207 esistono già. 227 cresce insieme al punto 2.

Se la prova dell'auto **non** piace, restano valide tutte le voci senza mesh (214-220, 222, 224-228, 238) e per le ruote basta `tondo()` in due parti girate di 45 gradi, come scritto in [NC2-25].

---

# Che cosa non è stato verificato

- **Niente è stato visto nel gioco**, né loro né nostro. Le immagini vengono da un mio piccolo disegnatore, con la luce delle entità ricostruita e senza ombre, nebbia o luce del mondo; solo l'utilitaria nostra è stata resa anche con il Blockbench MCP. I difetti di sovrapposizione, i vetri e la fessura degli scafi vanno guardati nel gioco; la fessura è sotto la linea d'acqua e potrebbe non notarsi.
- Il server MCP rifiuta i file fuori dalla nostra cartella di lavoro: i loro modelli non sono stati aperti con quello, e non so ancora se renda bene le mesh del formato libero.
- La prova del `ModelPart` con facce oblique è stata eseguita sulle classi vere **fuori dal gioco**: dimostra che i vertici escono giusti, non l'aspetto né il tempo di disegno.
- La strada dei blocchi ([NC3-204]) è dedotta dalle firme della Fabric API, non provata. Non ho controllato come si comporta con renderer alternativi come Sodium, né la luce sulle facce oblique.
- Nessuna misura di fotogrammi al secondo. I tetti di facce sono stime.
- Il conto delle «direzioni» arrotonda le normali a un decimo e quello dei pixel non quadrati comprende le superfici viste di scorcio dalla proiezione: sono indicatori, non voti.
- Il controllo dei pezzi staccati usa scatole allineate agli assi: può mancare distacchi tra pezzi ruotati e segnalarne di innocui.
- Le misure dei mezzi nuovi sono di categoria, non prese da schede tecniche.
- Ho letto per intero `mesh.js` e quasi tutti `flotta.js`, `mezzi.js`, `kebab.js`, `shutters.js`; `sala.js`, `sport.js` e `strada.js` in gran parte. `RealFacadeModel.java` non è stato letto, solo `RealPen.java` che usa: è materia dello studio sulla città. Delle loro texture ho guardato sei fogli (auto di servizio, motorino, autopompa, cuoco, vigile, traghetto).
- Dei nostri circa 700 modelli ne ho guardati un centinaio; le famiglie `presepi`, `processioni`, `mercato`, `spiaggia`, `palazzi`, `architettura`, `casa` e `orto` non sono state giudicate a occhio.

## Fonti

1. Napulicraft, commit `9a51d41`, `tools/blockbench/`, `tools/real-map/`, client Java citati.
2. Nostri generatori in `tools/`, progetti in `art/blockbench/`, client in `src/features/*/client`.
3. Minecraft 26.4, `CuboidModelElement`, `ModelPart`, `BakedQuad`, `RenderTypes`; Fabric API 0.169.4, `UnbakedModelDeserializer`, `MeshQuadCollection`; lette con `javap`.
4. Script e immagini di lavoro, temporanei: `C:\Users\nmjuk\AppData\Local\Temp\claude\s\406722687260\scratchpad\modelli`.
