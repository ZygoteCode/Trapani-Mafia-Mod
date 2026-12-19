# Blocchi, arredi e personaggi: catalogo e pipeline Blockbench

Studio aggiornato al 14 dicembre 2026, per Minecraft 26.4 (Fabric Loader 0.20.1, Fabric API 0.169.4+26.4, Java 25). Raccoglie cosa c'è oggi nella mod, i formati tecnici (verificati sulle fonti e, dove è scritto, con `javap` sui jar del gioco 26.4 nella cache di Loom), il catalogo dei modelli da fare con le misure reali, la pipeline da Blockbench alla mod, il piazzamento automatico nel generatore e l'ordine di lavoro. È un documento interno di lavoro: non cambia il codice.

Persone e attività reali sono solo riferimenti. Organizzazioni, capi e gruppi restano inventati e satirici, con le tutele di [FACTIONS.md](../FACTIONS.md): la satira colpisce i capi, mai i siciliani onesti. Chiese, edicole votive e processioni si trattano come i Misteri già in gioco ([EVENTS.md](../EVENTS.md)): in modo astratto, senza immagini sacre, senza interazioni irrispettose.

---

## Sintesi

- **Oggi la mod non ha nessun blocco proprio.** Città, interni e arredo urbano sono fatti con blocchi vanilla usati come segnaposto: la panchina è fatta di due scale e due botole, il tavolino di uno steccato con una piastra, il balcone di una lastra con le sbarre di ferro, il lampione di tre muretti con una lanterna, il semaforo di un muretto nero con tre blocchi di cemento colorato. Gli unici modelli propri sono i quattro veicoli (scatole scritte in Java) e i 128 aspetti dei cittadini, che usano il modello del giocatore con skin generate da uno script.
- **Il catalogo propone 228 voci**: 96 per gli interni, 70 per gli esterni, 34 personaggi e 28 accessori dei personaggi. Ogni voce ha misura reale in cm e in pixel, forma tecnica, interazioni, palette, priorità (A, B, C) e complessità (S, M, L). Le voci di priorità A sono 45.
- **La 26.4 ha cambiato regole che si leggono ancora in molte guide di Blockbench** (tabella 2.2): gli elementi dei modelli ruotano di qualunque angolo e su più assi; `shade` non esiste più e si usa `shade_direction_override`; le trasparenze si decidono da sole guardando i pixel della texture; letti e tavole dei cartelli sono diventati modelli di blocco; i renderer dei block entity si registrano in un registro; i blocchi non dichiarano più `codec()`; c'è un cuscino vanilla su cui si siedono i giocatori.
- **Regola tecnica principale**: tutto ciò che sta fermo è un modello JSON, che non costa nulla a ogni fotogramma; il block entity renderer serve solo per ciò che si muove o cambia (ventilatore, vetrina con la merce vera, targhe con il testo); le entità servono per personaggi, barche e pale dei mulini.
- **I cittadini possono già portare oggetti in testa e in mano** senza nuovo codice di rendering: il renderer vanilla da cui deriva il loro (`HumanoidMobRenderer`) aggiunge da sé i layer della testa e della mano. Coppole, cappelli, ventagli, pesci e giornali sono quindi modelli d'oggetto fatti in Blockbench.
- **Pipeline in breve**: misura reale e foto di riferimento → progetto `.bbmodel` in `art/blockbench/` → esportazione JSON (blocchi e oggetti) o Java (entità e animazioni) in una nuova feature `arredi` → registrazione → piano di piazzamento puro e coperto da test → validatore dei file, anteprima e screenshot dell'autotest.
- **Prima del primo modello servono quattro lavori di codice**: la feature `arredi` con il registro dei blocchi; i tag (`sedute`, `ringhiere_balcone`, `pali_semaforo`) al posto dei controlli sui blocchi vanilla che oggi fanno panchine, lenzuola e semafori; il sedersi anche per i giocatori; un validatore dei file.
- **I primi 20 modelli** (sezione 8): vaso di gerani (collaudo dell'intera catena), sedia impagliata, tavolino da bar, bancone del bar, macchina del caffè a leva, vetrina dei dolci, panchina della villa, lampione storico, lanterna a muro, ringhiera a petto d'oca, lastra del balcone, persiana, portone del palazzo, saracinesca, croce della farmacia, banco del pesce, cassetta del pesce, bitta, coppola, Zu Gerlando Coppolone.
- **Rischi**: i chunk già generati non cambiano; troppi renderer ed entità costano; chiese, edicole e processioni chiedono rispetto e nessuna immagine sacra; nessun personaggio deve somigliare a una persona reale e nessuna uniforme deve copiare stemmi veri.

---

## 1. Cosa c'è oggi

### 1.1 Registrazioni

| Tipo | Quanti | Quali | Dove |
|---|---|---|---|
| Oggetti | 16 | arancina, pane cunzato, cannolo, cassatella, rianata, busiate al pesto, cùscusu di pesce, granita di mandorla, granita di limone, caffè; pacco, pizzino; telefono; chiavi di motorino, motocarro e utilitaria | `FoodFeature`, `MissionsFeature`, `PhoneFeature`, `VehiclesFeature`, tutti tramite `TrapaniItems.register` (una sola scheda creativa) |
| Blocchi | 0 | nessuno: nel codice non c'è nessuna registrazione in `BuiltInRegistries.BLOCK`, nessun blockstate, nessuna loot table di blocco, nessun tag | — |
| Block entity | 0 | le insegne e i cartelli usano le block entity vanilla dei cartelli, scritte dal generatore con `ChunkAccess#setBlockEntityNbt` | `CityChunkBuilder.sign`, `standingSign` |
| Entità | 6 | `cittadino` (0,6 × 1,8), `seat` (sedile invisibile, mai salvato), `motorino`, `utilitaria`, `motocarro`, `autobus` | `ResidentsFeature`, `VehiclesFeature` |

### 1.2 Asset e strumenti

- Le 16 definizioni degli oggetti in `src/features/<feature>/main/resources/assets/trapani_mafia/items/<id>.json` sono tutte del tipo `minecraft:model` e puntano a `models/item/<id>.json` con `parent: minecraft:item/generated`: icone piatte 16×16 disegnate da `tools/gen_item_textures.py` (anteprima in `reports/items-preview.png`, leggibile e pulita).
- `tools/gen_resident_skins.py` disegna le 128 skin 64×64 dei cittadini (`reports/residents-skins-preview.png`); `tools/gen_vehicle_textures.py` le texture dei veicoli (`reports/vehicles-preview.png` mostra i fogli di texture, non i modelli in 3D).
- `tools/export_bbmodel.py` scrive in `art/blockbench/` quattro progetti `.bbmodel` dei veicoli (formato `modded_entity`, UV a scatola, texture incorporata) partendo dalle scatole di `VehicleModels.java`, con la conversione delle coordinate scritta nel commento dello script. La strada è a senso unico: si può rifinire il veicolo in Blockbench, ma il Java va poi aggiornato a mano.
- Le texture e i modelli degli oggetti stanno in `main/resources`; le texture delle entità in `client/resources`. Il pacchetto di risorse dichiara il formato 104 (risorse) e 129 (dati).

### 1.3 Cittadini

- `CittadinoRenderer` estende `HumanoidMobRenderer` e usa il layer vanilla `ModelLayers.PLAYER` con `CittadinoModel` (un `HumanoidModel` con le braccia sottili per le skin femminili). Scala 0,9375 × statura del residente; fumetti del dialogo con sottotitolo; nome visibile solo dopo la presentazione. Il rendering segue lo schema della 26.4: `createRenderState`, `extractRenderState`, `submit` con `SubmitNodeCollector`.
- Le skin seguono lo schema di `Appearance`: giovani, adulti e anziani dei due sessi, bambini, e le divise di polizia, carabinieri, vigili, medici, infermieri, prete, due pescatori, baristi, cuoco, toghe, finanziere, portuale e otto turisti. I salinari usano oggi la skin del pescatore.
- Sulle 74 panchine i cittadini si siedono cavalcando `SeatEntity`, che non viene mai salvato; `CittadinoEntity.sitOn` controlla che nella cella della seduta ci sia uno `StairBlock` e calcola l'altezza dei fianchi (0,58 × statura).

### 1.4 La città fatta di blocchi vanilla

> La colonna «Oggi» descrive la versione 0.10.0, quando è stato scritto lo studio. Dalla v0.11.0 panchine, lampioni, balconi, cisterne, mulini, cumuli di sale e barche sono già quelli nuovi.

| Elemento | Oggi | Dove nel codice | Voce del catalogo che lo sostituisce |
|---|---|---|---|
| Panchina | due scale di rovere scuro e due botole aperte come braccioli | `CityChunkBuilder.benches` | E-06, E-07 |
| Lampione | tre muretti di mattoni di pietra e una lanterna (una colonna ogni tanto, scelta con un hash) | `CityChunkBuilder.lamp`, `decorate` | E-01, E-04 |
| Luce degli interni | lanterne appese ogni 6 blocchi | `buildingColumn` | I-66 |
| Balcone | lastra di pietra liscia e sbarre di ferro | `balconies` | E-20, E-21, E-22 |
| Porta su strada | porta di abete | `door` | E-24, E-25 |
| Tavolino | steccato e piastra di quercia | `furniture` | I-10, I-53 |
| Vaso | papavero in vaso (dovrebbe essere un geranio) | `furniture` | E-08 |
| Credenza | barile | `furniture` | I-55 |
| Bancone dei negozi | lastra di quarzo liscio | `furniture` | I-01, I-15, I-20 e gli altri banchi |
| Cisterna sul tetto | un blocco di cemento bianco e uno azzurro | `buildingColumn` | E-32 |
| Semaforo | muretto di pietra nera polita e tre blocchi di cemento (verde, arancio, rosso) | `trafficLights` | E-43 |
| Palina della fermata | cartello in piedi di legno di quercia pallida | `busStops` | E-42 |
| Insegne e targhe | cartelli a muro vanilla, luminosi per bar, negozi e farmacie | `signs`, `signFor` | E-30, E-38, E-39, E-40 |
| Mulino | torre di arenaria, tetto di abete, bracci di legno e vele di lana | `windmill` | E-69 |
| Cumuli di sale | calcite, alcuni con la terracotta in cima | `saltHeap` | E-64, E-65 |
| Barche | barche vanilla di sei legni | `HarbourBoats` | E-57 |
| Lenzuola ai balconi | stendardi bianchi | `Committee` | E-35 |
| Vara della processione | block display in movimento | `ProcessionDirector` | resta astratta, come stabilito |

### 1.5 Il livello visivo negli screenshot

Gli screenshot dell'autotest in `run/autotest-city/screenshots/` mostrano una città leggibile ma fatta di volumi: sul Corso (01) facciate piene di arenaria senza arredo a livello della strada; dall'alto (02) terrazze uguali con le cisterne azzurre; l'interno del bar (18) è una stanza vuota con una lanterna appesa, senza bancone; la scala interna (06b) è di gradini di abete con un barile; in Via Fardella (35) i balconi sono una lastra con le sbarre; il negozio libero (55) ha una porta di abete, vetri e un cartello vanilla come vetrofania; il mulino (44) ha vele di blocchi di lana. Il salto di qualità più grande lo danno gli oggetti che il giocatore vede a ogni passo: lampioni, balconi, persiane, porte, panchine e, dentro, il bar.

### 1.6 Codice che dipende da blocchi vanilla precisi

Prima di sostituire un segnaposto bisogna spostare questi controlli su un tag (sezione 7.4), altrimenti le funzioni smettono di funzionare senza errori evidenti.

| Codice | Controlla | Effetto se il blocco cambia |
|---|---|---|
| `CittadinoEntity.sitOn`, `CittadinoGoals.SitOnBench` | `instanceof StairBlock` nella cella della seduta | i cittadini non si siedono più |
| `CityAutotest` (passi 24 e 30) | `DARK_OAK_STAIRS` e `StairBlock` sulle panchine | l'autotest fallisce |
| `Committee` (lenzuola ai balconi) | `IRON_BARS` sopra `SMOOTH_STONE_SLAB` | niente lenzuola dopo una denuncia |
| `TrafficLights`, `TaxiClient` (autotest) | `SIGNAL_POLE` = muretto di pietra nera polita | i semafori non cambiano più |
| `CivicFeature` (cartelli dei beni confiscati) | `PALE_OAK_SIGN`, `SCAFFOLDING`, `COBWEB` | resta valido se i cartelli delle fasi non cambiano |
| `Custody` (cella) | `IRON_BARS`, `SMOOTH_STONE_SLAB` | resta valido |

---

## 2. Formati e limiti tecnici

### 2.1 Scala e unità

- **1 blocco = 1 metro** ([CITY_GENERATION.md](../CITY_GENERATION.md)) = **16 pixel** di modello, quindi **1 px = 6,25 cm**. Le misure reali si usano così come sono: una seduta a 46 cm è a 7,4 px (si arrotonda a 7), un bancone alto 110 cm è a 17,6 px (18).
- I piani del generatore sono di 4 blocchi (solaio più 3 m liberi); le porte vanilla sono alte 2 blocchi; i cittadini, con il modello del giocatore scalato, sono alti circa 1,80 m con gli occhi a 1,62.
- **Densità delle texture**: 16 texel per metro come il vanilla. Un elemento largo 4 px usa 4 px di texture; niente texture stirate e niente oggetti singoli a risoluzione doppia.
- **Eccezione per i personaggi**: la testa di Minecraft è di 8 px, cioè 50 cm. Gli accessori dei personaggi si misurano sulla testa e sul corpo stilizzati, non in centimetri reali (sezione 5.4).

### 2.2 Che cosa è cambiato nella 26.x

| Tema | Regola che si legge ancora in molte guide | Nella 26.4 | Fonte |
|---|---|---|---|
| Rotazione degli elementi | un solo asse, angolo tra −45° e 45° a passi di 22,5° | angolo qualsiasi dalla 1.21.6; più assi (`x`, `y`, `z` in gradi, applicati in ordine X, Y, Z) dalla 1.21.11; il limite di ±45° è stato tolto; la vecchia forma `axis` + `angle` resta valida e vince se ci sono tutte e due | wiki «Model», 25w46a; usato dal vanilla in `template_hanging_sign_rot_3.json` |
| Ombra degli elementi | `"shade": false` | `shade` è stato tolto nella 26.3 (snapshot 3); `"shade_direction_override": "up"` dà il vecchio comportamento | wiki 26.3 Snapshot 3; 81 modelli vanilla della 26.4 lo usano, nessuno usa più `shade` |
| Trasparenze | registrare il blocco come cutout o translucent | decise dai pixel della texture: pixel del tutto trasparenti → cutout, parzialmente trasparenti → translucent; `"force_translucent": true` per forzare | wiki 26.1 Snapshot 7; il modulo `fabric-rendering-v1` della 26.4 non ha più `BlockRenderLayerMap` |
| Letti e cartelli | renderer di block entity | i letti sono modelli di blocco senza block entity (26.2); le tavole dei cartelli hanno modelli propri (26.1), il testo lo disegna ancora il renderer | minecraft.net 26.2 Snapshot 3 e 26.1 Snapshot 11; `BedBlock` della 26.4 senza block entity (javap) |
| Registrazione dei renderer di block entity | `BlockEntityRenderers.register(...)` | registro `BuiltInClientRegistries.BLOCK_ENTITY_RENDERER`; nella 26.4 `BlockEntityRenderers` ha solo `bootstrap` | javap 26.4; la guida Fabric 26.3 usa ancora `register` |
| Codec dei blocchi | ogni blocco dichiara `codec()` | non esiste più in `Block` e nelle sottoclassi | javap 26.4 |
| Suoni dei blocchi | `SoundType.WOOD` | `Properties.sound(BlockSoundSets.WOOD)`: chiavi di registro | javap 26.4 |
| Oggetto di un mobile da due blocchi | modello speciale o renderer | `minecraft:composite` con `transformation` per la seconda metà, come `items/red_bed.json` | jar 26.4 |
| Rotazione nei blockstate | `x`, `y` | anche `z` (0, 90, 180, 270) dalla 1.21.11 | wiki 25w46a |
| Sedersi | solo con un'entità propria | c'è anche il cuscino vanilla (`minecraft:cushion`) per i giocatori | wiki «Cushion», 26.3 |

### 2.3 Modello di blocco e d'oggetto (formato «Java Block/Item» di Blockbench)

- **File**: `assets/trapani_mafia/models/block/<id>.json`, richiamato dal blockstate `assets/trapani_mafia/blockstates/<id>.json`.
- **Elementi**: cuboidi con `from` e `to` tra −16 e 32, quindi un modello occupa al massimo 3×3×3 blocchi attorno alla sua cella. Blockbench e il plugin MCP rifiutano gli elementi fuori da questi limiti quando il limitatore è attivo: va lasciato attivo, perché il gioco rifiuta il modello.
- **Rotazioni**: vedi la tabella 2.2. Blockbench ha l'impostazione della «versione del formato Java block/item» dalla 5.0.6 e scrive le rotazioni su più assi nel formato 1.21.11. Le guide che parlano ancora dei 22,5° (la pagina Fabric della 1.21.11, la descrizione di uno dei server MCP) non valgono per la 26.4. Per i modelli solo d'oggetto il wiki elenca ancora `axis` e `angle` entro ±45°: lì conviene restare prudenti (sezione 9).
- **`rescale`**: esiste ancora; allarga le facce degli elementi ruotati perché coprano il blocco.
- **Luce propria**: `light_emission` da 0 a 15 per elemento (le parti che non si scuriscono al buio: vetri delle lanterne, croce della farmacia). La luce che il blocco fa intorno si imposta nel codice con `lightLevel`.
- **Facce**: `uv` `[x1, y1, x2, y2]`, `rotation` 0/90/180/270, `tintindex`, `cullface` solo sulle facce che toccano il bordo del blocco (altrimenti spariscono quando c'è un vicino).
- **`ambientocclusion`** alla radice: `false` per i pezzi sottili o luminosi, che altrimenti si sporcano di ombre.
- **Display** (come si vede in mano, in testa, a terra, nella cornice, nell'inventario, sullo scaffale): nove contesti, compreso `on_shelf` aggiunto nella 1.21.9; traslazione entro ±80, scala fino a 4.
- **Texture**: il gioco accetta anche texture più grandi di 16×16, ma un oggetto a risoluzione doppia stona accanto ai blocchi vanilla; si disegna sempre a 16 px per metro e si usano texture più grandi (32×32, 64×64) solo come atlante di più facce alla stessa densità, oppure più texture per materiale. Le texture animate si fanno con un file `.png.mcmeta` (Blockbench le supporta nel formato Java Block; le animazioni del modello no).
- **Blockstate**: `variants` con `x` e `y` (e `z`) a multipli di 90 e `uvlock`; `multipart` per i pezzi che si collegano (banconi a moduli, ringhiere).

### 2.4 Definizioni degli oggetti (`assets/trapani_mafia/items/<id>.json`)

- Dalla 1.21.4 ogni oggetto ha la sua definizione. Tipi: `model`, `composite`, `condition`, `select`, `range_dispatch`, `empty`, `bundle/selected_item`, `special`. Campi alla radice: `hand_animation_on_swap`, `oversized_in_gui` (1.21.6), `swap_animation_scale` (1.21.11).
- Per un mobile basta `{"model": {"type": "minecraft:model", "model": "trapani_mafia:block/arredi/<id>"}}`: l'oggetto mostra il modello del blocco con il suo `display`.
- Per un mobile da due blocchi si usa `composite` con la seconda metà spostata da `transformation`, come fa il letto vanilla della 26.4 (`translation [0, 0, 1]`).
- `select` e `condition` servono per cambiare aspetto secondo un componente (per esempio la guantiera piena o vuota).
- I modelli `special` sono solo quelli vanilla (bandiera, campana, libro, forziere, condotto, statua del golem di rame, vaso decorato, end, teste, scudo, scatola di shulker, tridente); letto e cartelli sono stati tolti nella 26.2. Un tipo speciale nuovo richiede codice (registro `SPECIAL_MODEL_RENDERER_TYPE`): per il catalogo non serve.

### 2.5 Quando serve un block entity renderer

- **Non serve** per: aperto/chiuso e acceso/spento (uno stato del blocco con un modello per stato), schermi e insegne che lampeggiano (texture animata), luci (stato e `light_emission`), vapore, gocce, scintille (particelle lato client in `animateTick`).
- **Serve** per: parti che girano o si muovono sempre (pale del ventilatore), contenuti che cambiano con i dati (la vetrina che si svuota quando il negozio finisce la merce), testi su supporti che non hanno la forma di un cartello (targhe dei civici, targhe del bene confiscato).
- **API della 26.4** (javap): `BlockEntityRenderer<T extends BlockEntity, S extends BlockEntityRenderState>` con `createRenderState()`, `extractRenderState(T, S, float, Vec3, ModelFeatureRenderer.CrumblingOverlay)`, `submit(S, PoseStack, SubmitNodeCollector, CameraRenderState)`, `shouldRenderOffScreen()`, `getViewDistance()`, `shouldRender(T, Vec3)`. Si registra con `Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, ...)`, come oggi il progetto registra i renderer delle entità in `BuiltInClientRegistries.ENTITY_RENDERER`.
- Il tipo di block entity si crea con `FabricBlockEntityTypeBuilder` (modulo `fabric-object-builder-api-v1` 25.0.18, presente). Per un cartello di tipo nuovo (per esempio le targhe di marmo) ci sono `WoodTypeBuilder` e `FabricBlockEntityType#addValidBlock`: il modello della tavola usa come genitore `minecraft:block/template_wall_sign` con la texture `all`, come `pale_oak_wall_sign.json`, e il testo lo disegna il renderer vanilla dei cartelli.
- Nella 26.x Mojang sposta il più possibile dai renderer ai modelli di blocco (letti, cartelli). Restano renderer per forzieri, scatole di shulker, stendardi, testo dei cartelli, teste, campana, leggio, falò, scaffale, vaso decorato e pochi altri. La mod deve fare lo stesso: parte fissa in JSON, renderer solo per il pezzo che si muove.
- **Costo**: un renderer lavora a ogni fotogramma entro la sua distanza di visione; con centinaia di pezzi uguali in vista si perde fluidità. Un modello JSON invece entra nella mesh del chunk una volta sola.

### 2.6 Modelli di entità (formato «Modded Entity» di Blockbench)

- **Caratteristiche del formato**: solo UV a scatola (niente UV per faccia), niente mesh, animazioni del modello sì, esportazione in `.java`.
- **Esportazione**: File → Export → Export Java Entity, con le mappature Mojang. Il risultato ha un metodo `createBodyLayer()` che restituisce un `LayerDefinition` costruito con `MeshDefinition`, `PartDefinition`, `CubeListBuilder` e `PartPose`: la stessa API di `VehicleModels.java`.
- **Adattamento alla 26.4**: la classe esportata segue la vecchia API (`EntityModel<T extends Entity>`, `renderToBuffer`, `setupAnim` con gli argomenti dell'entità). Si tengono solo `createBodyLayer()` e i nomi delle parti; il modello estende `EntityModel<S extends EntityRenderState>` con `setupAnim(S)`, come `VehicleModel` e `CittadinoModel`.
- **Registrazione**: `ModelLayerRegistry.registerModelLayer(layer, () -> create())` (Fabric rendering v1, come in `VehiclesClient`) e il renderer in `BuiltInClientRegistries.ENTITY_RENDERER` (come in `ResidentsClient`).
- **Coordinate**: in Blockbench la y sale dal suolo a 0; nel Java le parti pendono da un perno a y = 24 con la y verso il basso. La formula di conversione è nel commento di `tools/export_bbmodel.py`.
- **Personaggi compatibili con l'umanoide**: se un modello caricaturale tiene i nomi delle parti di `HumanoidModel` (`head`, `hat`, `body`, `right_arm`, `left_arm`, `right_leg`, `left_leg`) e aggiunge le parti nuove come figlie (pancia, cotonatura, coppola fissa), si può costruire un `HumanoidModel` dal suo layer: camminata, sguardo e layer della testa e della mano continuano a funzionare.

### 2.7 Animazioni

- In Blockbench, scheda Animate del progetto Modded Entity, poi File → Export → «Export Modded Entity Animations»: esce una classe Java con `AnimationDefinition.Builder.withLength(...).looping().addAnimation("parte", new AnimationChannel(AnimationChannel.Targets.ROTATION, new Keyframe(...)))...build()`.
- Nella 26.4 (javap) `AnimationDefinition` è un record con `bake(ModelPart)` che restituisce un `KeyframeAnimation` con `apply(AnimationState, float)`, `applyWalk(...)` e `applyStatic()`. Ci sono `AnimationChannel.Targets` (POSITION, ROTATION, SCALE), `AnimationChannel.Interpolations` (LINEAR, CATMULLROM) e `KeyframeAnimations.posVec`, `degreeVec`, `scaleVec`.
- Uso: il modello «cuoce» l'animazione nel costruttore (`DEFINIZIONE.bake(root)`); l'entità tiene un `AnimationState` che il renderer copia nello stato di rendering; `setupAnim` chiama `apply(stato, ageInTicks)`.
- I nomi delle animazioni e delle parti devono essere identificatori Java validi (niente barre o punti), altrimenti la compilazione fallisce.
- Le animazioni in JSON di NeoForge (`assets/<ns>/neoforge/animations/...`) non esistono in Fabric. GeckoLib è escluso dal principio «nessuna libreria esterna oltre Fabric API» di [ARCHITECTURE.md](../ARCHITECTURE.md). Per i cicli semplici (sventolarsi, dondolare) basta una funzione seno in `setupAnim`, come le ruote dei veicoli.

### 2.8 Accessori dei cittadini e sedute

- **Oggetti in testa e in mano senza nuovo codice di rendering**: nella 26.4 `HumanoidMobRenderer` aggiunge `CustomHeadLayer`, `WingsLayer` e `ItemInHandLayer` (javap). Un oggetto nello slot della testa si vede sulla testa con il `display.head` del suo modello; uno in mano con `thirdperson_righthand`. `CittadinoRenderer` ne eredita già i layer: il server deve solo mettere l'oggetto nello slot del cittadino.
- **Limiti**: un oggetto in testa e due in mano; per zaini, grembiuli in rilievo, pance e cotonature servono il secondo strato della skin, un layer nuovo (Fabric offre `LivingEntityRenderLayerRegistrationCallback`) o un modello caricaturale.
- **Sedute**: i cittadini usano `SeatEntity` (invisibile, non salvato). Il cuscino vanilla della 26.3 è un'entità attaccata a un blocco: si posa sopra un supporto e il giocatore ci si siede con il tasto usa; 16 colori; alto 0,249 blocchi; su una lastra sta a 8 px, su un blocco intero a 16 px. Non è documentato se i mob possono sedercisi.

### 2.9 Entità display

`block_display` e `item_display` (il progetto le usa già per la vara) mostrano qualunque modello con qualunque scala e rotazione. Servono per i pezzi più grandi di 3×3×3 blocchi o eccezionali. Sono entità: se nascono con il chunk (come le barche di `HarbourBoats` in `spawnOriginalMobs`) restano salvate nel mondo e costano a ogni fotogramma. Vanno tenute sotto le 50 in tutta la città.

### 2.10 Il plugin Blockbench MCP

Esistono almeno tre server MCP per Blockbench; nella sessione principale va verificato quale è collegato.

| Server | Strumenti | Collegamento | Note per noi |
|---|---|---|---|
| `jasonjgardner/blockbench-mcp-plugin` (v1.10.1) | 147, per categoria: cubi (5), mesh (15), elementi e gruppi (9), texture (14), pittura (12), UV (5), animazione (9), armature (17), display Java (3), esportazione (2), camera e screenshot (7), cronologia (4), progetto (2), interfaccia (6, compreso `risky_eval`), più particelle Bedrock, GeckoLib (10) e Hytale (12) | plugin da caricare in Blockbench desktop, server HTTP su `http://localhost:3000/bb-mcp` (porta e percorso nelle impostazioni, solo localhost se non si cambia); modalità senza interfaccia via stdio con `npx -y github:jasonjgardner/blockbench-mcp-plugin --root ./models` | il più completo; `get_display_transform` e `set_display_transform` per i display Java; `export_model` con i codec elencati da `list_export_formats`; `capture_screenshot` e viste fuori schermo (al massimo 4); rifiuta gli elementi Java Block fuori da −16…32; `risky_eval` esegue JavaScript qualsiasi e si può spegnere |
| `sosadly/blockbench-mcp` | da 46 a 86 secondo la pagina: pianificazione, controllo dei lati sinistro e destro, riferimenti e palette, geometria, rig, texture, animazione, screenshot, gestione dei plugin, `execute_script` | ponte su `127.0.0.1:8787` e server Node via stdio; Blockbench desktop 4.8+ | dice che i modelli Java ruotano solo a passi di 22,5° su un asse: per la 26.4 non è più vero |
| `enfp-dev-studio/blockbench-mcp` | aree: informazioni sul progetto, creazione e modifica dei modelli, texture, operazioni, cronologia | Socket.IO sulla porta 9999 | essenziale; esegue codice dentro Blockbench |

**Cosa può fare per noi**: creare il progetto nel formato giusto, posare cubi con misure esatte, nominare gruppi e parti, creare e dipingere texture con la palette, mappare le UV, impostare i display Java, creare animazioni con le chiavi, fare screenshot da più angoli per le anteprime, esportare il modello in un percorso locale.

**Cosa non fa**: non scrive blockstate, definizioni degli oggetti, loot table, traduzioni e tag; non registra blocchi; non compila; non adatta l'export Java alla 26.4; non prova il modello in gioco («una validazione superata non dimostra che il modello sia giusto nel gioco», dice la sua documentazione); le mesh non si esportano né nel formato Java Block né in Modded Entity, quindi si lavora solo con cubi; i suoi strumenti GeckoLib e Hytale non ci servono.

### 2.11 API verificate con javap sul jar 26.4

Controllate in `~/.gradle/caches/fabric-loom/26.4/` e nei jar di Fabric API: `HorizontalDirectionalBlock` (astratta, `FACING`), `Block.box`, `Block.column`, `Block.boxZ`, `Shapes.rotateHorizontal(VoxelShape)` che restituisce una mappa direzione → forma, `BlockBehaviour#useWithoutItem(BlockState, Level, BlockPos, Player, BlockHitResult)`, `BlockBehaviour.Properties#setId`, `noOcclusion`, `lightLevel`, `strength`, `sound(ResourceKey<BlockSoundSet>)`, `pushReaction`, `dynamicShape`; `BlockSoundSets.WOOD`, `STONE`, `METAL`, `GLASS`, `WOOL`; `Item.Properties#useBlockDescriptionPrefix`, `setId`; `AbstractBedBlock` (proprietà `PART`, `OCCUPIED`); `ItemDisplayContext.ON_SHELF`; `net.minecraft.world.entity.decoration.Cushion`; `WoodTypeBuilder`, `BlockSetTypeBuilder`, `FabricBlockEntityTypeBuilder`, `FabricBlockEntityType#addValidBlock`; in `fabric-rendering-v1` 30.0.3: `ModelLayerRegistry`, `LivingEntityRenderLayerRegistrationCallback`, `BlockColorRegistry`, nessun `BlockRenderLayerMap`.

**Fonti:** https://minecraft.wiki/w/Model · https://minecraft.wiki/w/Java_Edition_25w46a · https://minecraft.wiki/w/Java_Edition_26.3_Snapshot_3 · https://minecraft.wiki/w/Java_Edition_26.1_Snapshot_7 · https://minecraft.wiki/w/Java_Edition_26.4 · https://minecraft.wiki/w/Items_model_definition · https://minecraft.wiki/w/Cushion · https://www.minecraft.net/article/minecraft-26-2-snapshot-3 · https://www.minecraft.net/article/minecraft-26-1-snapshot-11 · https://docs.fabricmc.net/develop/blocks/first-block · https://docs.fabricmc.net/develop/blocks/block-entity-renderer · https://docs.fabricmc.net/1.21.11/develop/blocks/block-models · https://docs.neoforged.net/docs/1.21.11/entities/renderer · https://www.blockbench.net/wiki/blockbench/formats · https://newreleases.io/project/github/JannisX11/blockbench/release/v5.0.6 · https://mcreator.net/wiki/entity-model-animations · https://mcreator.net/node/113493 · https://jasonjgardner.github.io/blockbench-mcp-plugin/ · https://github.com/jasonjgardner/blockbench-mcp-plugin · https://glama.ai/mcp/servers/sosadly/blockbench-mcp · https://github.com/enfp-dev-studio/blockbench-mcp · verifiche locali: `javap` sui jar `minecraft-common.jar`, `minecraft-client-only.jar` 26.4 e su Fabric API 0.169.4; file vanilla estratti dal jar: `models/block/template_lantern.json`, `template_hanging_sign_rot_3.json`, `black_stained_glass.json`, `cross_emissive.json`, `pale_oak_wall_sign.json`, `items/red_bed.json`, `blockstates/red_bed.json`.

---

## 3. Catalogo interni

> **Stato (v0.11.0)**: fatto, 147 modelli e 201 blocchi. Il catalogo vero, con i nomi, è `tools/arredi_interni.py`. Alcune voci hanno preso un altro nome o un pezzo già fatto: I-31 è `scaffale_attrezzi`, I-37 `tavolo_quadri` e `tavolo_bianco`, I-39 e I-40 `coperto_busiate` e `coperto_cuscus`, I-43 e I-44 il banco del pesce e il forno a legna, I-46 `bacheca`, I-48 `foto_famiglia`, I-51 le piastrelle dei muri, I-52 `cucina_*_muratura`, I-53 `tavolo_fiori`, I-67 `sportello`, I-74 e I-78 le scrivanie, I-76 `banco_chiesa`, I-81 `branda_cella`, I-82 la scrivania d'ufficio con le pile di giornali, I-85 il tavolo con le sue sedie, I-87 `libreria`, I-88 `banco_scuola`. Mancano la targa del bene confiscato (I-90, oggi un cartello) e quasi tutte le interazioni della colonna apposita. Per le chiese (3.10): banchi, lumini, leggio, acquasantiera, fiori e confessionale ci sono, senza interazioni oltre al sedersi.

> **Le interazioni (v0.11.0, 16 dicembre 2026)**: fatte, per gli interni e gli esterni, nella feature `usi` ([USI.md](../USI.md)). Restano: il laboratorio del retroincastro (I-35, per ora una riga), scrivere alla lavagna (I-89), la tenda della cucina (I-52), la deposizione (I-75, fase 13). Fatte poi la guantiera da portare in dono (I-13), la targa di marmo del bene confiscato (I-90) e le vetrine con la merce vera. Il lumino del candeliere (I-92) aspetta la decisione del proprietario del progetto.

### 3.0 Come leggere il catalogo (vale anche per le sezioni 4 e 5)

**Forma tecnica**
- **J**: modello JSON di blocco statico, orientabile nelle quattro direzioni.
- **J+**: modello JSON con più stati (aperto e chiuso, acceso e spento, moduli che si collegano, varianti).
- **MB**: multiblocco, più blocchi JSON posati e rotti insieme (come porta e letto). «MB 2×1×2» = 2 di larghezza, 1 di profondità, 2 di altezza. Un pezzo alto fino a 1,5 blocchi resta un solo blocco con elementi oltre i 16 px (come gli steccati); oltre diventa MB, così nessuno può posare un blocco dentro la sua parte alta. In ogni caso nessun elemento supera i 32 px (2.3).
- **BER**: block entity con renderer.
- **ENT**: entità con un modello «Modded Entity».
- **DISP**: entità display creata con il chunk, per pezzi oltre 3×3×3 blocchi o rarissimi.
- **OGG**: oggetto con modello 3D (in mano, in testa, sul tavolo).
- **SK**: skin 64×64; **SK+A**: skin con accessori (sezione 5.4).

**Interazioni**: *siedi*, *apri*, *accendi*, *compra* (apre il listino del commerciante in servizio, come oggi), *usa: …* (azione specifica), *—* (nessuna).

**Misure**: larghezza × profondità × altezza in cm → px (1 px = 6,25 cm) o blocchi.

**P·C**: priorità (A subito, B dopo, C quando c'è tempo) · complessità (S poche ore, M un giorno, L più giorni o codice nuovo).

**Riferimenti**: [CS§n] = studio [CULTURA_SICILIANA.md](CULTURA_SICILIANA.md), sezione n; [TP§n] = studio [TRAPANI.md](TRAPANI.md); [CIV] = [CIVIC.md](../CIVIC.md) e [MAFIA_E_ANTIMAFIA.md](MAFIA_E_ANTIMAFIA.md); [OSM] = `reports/city-coverage-report.md` (conteggi dei luoghi reali nella regione generata); [QdS] illuminazione pubblica di Trapani; [Bal-SP] balconi in ferro battuto e portali in pietra del centro; [Bal-TA] mensole dei balconi di Via Torrearsa; [Pan] il panaru; [Carte] carte siciliane; [Leva] macchina a leva; [Cem] cementine; [Ant] letti in ferro dipinti; [T] insegna a «T»; [CdS] formati dei segnali stradali; [Calia] calia e simenza; [oss.] osservazione comune, da verificare con foto (Wikimedia Commons, categoria Trapani) o con un sopralluogo. Le fonti web sono elencate alla fine della sezione 5.

**Tavolozza comune** (le celle «Palette» usano questi nomi)

| Nome | Colore | Dove |
|---|---|---|
| tufo | #D8C29A, ombra #B39A6B | pietra, mensole, panche, fioriere |
| perlato | #E6DDCB, venature #C9BCA3 | marmo di Custonaci: piani di banconi e tavolini, soglie |
| marmo bianco | #EEEDE8, venature #CFCFC9 | targhe, acquasantiere |
| ferro battuto | #2B2B2F, luce #55565D | ringhiere, lampioni, letti |
| ghisa verde | #2F4A3A | panchine, fontanelle, edicole |
| noce | #6A4A2F, scuro #4E3522 | mobili, banconi antichi |
| castagno | #9A7048 | sedie, banchi |
| paglia | #D6B566, ombra #A88A3F | impagliature, cappelli |
| verde persiana | #3D6A4B, ombra #2C4E37 | persiane, portoncini |
| maiolica | blu #2C5BA6, giallo #E5B638, verde #3E8B5B, manganese #6B3E2E, bianco stagno #F1ECDF | maioliche, cementine, albarelli |
| terracotta | #B4603F | vasi, tegole |
| ottone | #B8943E, luce #E0C46A | citofoni, maniglie, leve |
| acciaio | #C7CBCE, ombra #8E9498 | banchi frigo, lavelli, cassette |
| corallo | #C8323C | gioielli, dettagli |
| verde farmacia | #1FAE4B (emissivo) | croce |
| blu tabacchi | #1E3A70 con il bianco | insegna a «T» |
| sale | #F6F5EE, ombra #DCD8CB | cumuli |
| giallo cerata | #E2BE2C | pescatori |
| colori delle organizzazioni | Coppola #B03A2E, Compari #2E86C1, Busta #7D3C98, Cannolo #D4AC0D | accenti dei capi (`Faction.java`) |
| colori dei gruppi della provincia | #9AA5B1, #E59866, #1ABC9C, #7D8C3C, #8E2C48, #5D6D7E, #2E4053 | accenti dei capi (`ProvincialGroup.java`) |

### 3.1 Bar, caffè, pasticceria, gelateria

Nella regione generata ci sono 26 bar, 73 caffè, 10 pasticcerie e 14 gelaterie [OSM]. Piazzamento: piano terra del lotto con il luogo; bancone parallelo a una parete laterale piena, dalla terza cella dopo la porta; il posto del barista è la fila dietro il bancone; tavolini nella fascia vicina alle vetrine; fuori, dove il marciapiede è largo almeno 3 blocchi, uno o due tavolini con le sedie.

| # | id | Nome | Dove e piazzamento | Riferimento reale | Misure | Forma | Interazioni | Palette | P·C |
|---|---|---|---|---|---|---|---|---|---|
| I-01 | `bancone_bar` | Bancone del bar (moduli dritto, angolo, testata) | contro la parete laterale | banco a L con la vetrina in testa e la cassa all'ingresso [oss.]; il bar come luogo dei passaggi quotidiani [CS§5] | modulo 100×60×110 → 16×10×18 (sporge 2 px sopra il blocco) | J+ | compra (dal barista dietro il banco) | perlato, noce, acciaio | A·M |
| I-02 | `macchina_caffe_leva` | Macchina del caffè a leva, due gruppi | sul bancone, verso il fondo | macchine a pistone con la leva dal 1948 [Leva]; nessun marchio | 70×55×60 → 11×9×10, alzata di 2 px per poggiare sul banco | J + vapore (particelle) | usa: il barista tira il caffè quando lo vendi | acciaio, ottone, rosso #A8322D | A·M |
| I-03 | `macinadosatore` | Macinino dosatore | sul bancone accanto alla macchina | [oss.] | 20×35×60 → 3×6×10 | J | — | acciaio, nero, chicchi #3B2418 | B·S |
| I-04 | `vetrina_dolci` | Vetrina refrigerata dei dolci (cannoli, cassatelle, cassata, paste di mandorla) | in testa al bancone, verso la porta | il vassoio di cannoli della domenica, le cassatelle [CS§2] | 100×75×125 → 16×12×20 | J (vetro con `force_translucent`), poi BER con la merce vera | compra | perlato, acciaio, ricotta #F3EEDC, scorza #C46A2B, pistacchio #93B05A | A·M |
| I-05 | `vetrina_tavola_calda` | Vetrina calda di arancine, rianata e pizzette | bar con rosticceria, 32 friggitorie [OSM] | arancine, rianata [CS§2] | 100×70×120 → 16×11×19 | J (poi BER) | compra | acciaio, vetro, fritto #C8862E | A·M |
| I-06 | `pozzetto_granita` | Pozzetto delle granite con le carapine | dietro il bancone; gelaterie | granita e brioche d'estate, la scursunera [CS§2] | 80×60×90 → 13×10×14 | J | compra | acciaio, mandorla #F2EBDD, limone #F4E58A, gelsi #6B1F3A | B·S |
| I-07 | `banco_gelati` | Banco dei gelati a vaschette | gelaterie | brioche col gelato [CS§2] | 100×90×125 → 16×14×20 | J | compra | acciaio, vetro, colori dei gusti | B·M |
| I-08 | `frigo_bibite` | Frigorifero verticale delle bibite | contro una parete | [oss.]; senza marchi | 60×65×195 → MB 1×1×2 | MB, luce interna 8 | apri: guardi dentro | bianco, vetro, bottiglie colorate | B·S |
| I-09 | `cassa_bar` | Cassa con registratore e scontrini | vicino alla porta | [oss.] | 60×50×110 + registratore 35×40×25 → 10×8×18 + 6×6×4 | J | compra (si paga) | noce, grigio, carta | B·S |
| I-10 | `tavolino_bar` | Tavolino tondo con piano di marmo e gamba di ghisa | vicino alle vetrine; dehors | [oss.] | Ø60×75 → 10×12 | J | — (i cittadini siedono attorno) | perlato, ferro battuto | A·S |
| I-11 | `sedia_bistrot` | Sedia da bar in legno curvato | attorno ai tavolini | [oss.] | 42×50×85, seduta 46 → 7×8×14, seduta 7 | J | siedi | castagno, compensato #B98E5E | B·S |
| I-12 | `sgabello_bancone` | Sgabello alto | davanti al bancone | [oss.] | Ø36×76 → 6×12 | J | siedi | acciaio, skai rosso #9E2B25 | B·S |
| I-13 | `guantiera` | Guantiera di dolci incartata | in mano; sui tavoli delle case la domenica | «si bussa coi piedi», con la guantiera [CS§5] | 30×22×8 → 5×3,5×1,3 | OGG + J piccolo | usa: portarla in dono (esiste il pranzo dalla mamma) | cartone dorato #C9A24A, carta bianca, nastro rosso | A·S |
| I-14 | `set_tavolo_bar` | Zuccheriera, portatovaglioli e giornale del giorno | sui tavolini e sul banco | [oss.] | 25×10×12 → 4×2×2 | J (decorazione sopra il tavolo) | usa: il giornale apre le Notizie | acciaio, carta | C·S |

### 3.2 Panificio

17 panifici [OSM]. Banco parallelo alla facciata a tre celle dalla porta, scaffale del pane alle spalle del fornaio, forno sul fondo nei lotti profondi almeno 8 blocchi.

| # | id | Nome | Dove e piazzamento | Riferimento reale | Misure | Forma | Interazioni | Palette | P·C |
|---|---|---|---|---|---|---|---|---|---|
| I-15 | `banco_panificio` | Banco del panificio con bilancia e carta | parallelo alla facciata | fornai al lavoro dalle 3 [CS§3, §6] | 100×60×95 → 16×10×15 | J+ (moduli) | compra | noce, perlato, carta | A·S |
| I-16 | `scaffale_pane` | Scaffale a ripiani inclinati con pane e cesti di cassatelle | alle spalle del banco | pane di semola, cassatelle [CS§2] | 100×45×200 → MB 1×1×2 | MB | compra | noce, crosta #B9783A, semola #E8C989 | A·M |
| I-17 | `forno_pane` | Forno a volta in muratura con la bocca di ghisa | fondo dei lotti profondi | forno a legna o elettrico a piani: da verificare nelle botteghe di Trapani | 180×160×180 → MB 2×2×2 | MB + J+ (brace emissiva) | accendi | tufo, ferro battuto, brace #E0602A | B·L |
| I-18 | `bilancia_bottega` | Bilancia da banco a piatto con quadrante | panifici, pescherie, fruttivendoli, mercato | [oss.] | 35×40×45 → 6×6×7 | J | usa: pesa (battuta del commerciante) | smalto bianco, acciaio | B·S |
| I-19 | `cesta_pane` | Cesta di vimini con il pane | sul banco, a terra | [oss.] | 50×35×25 → 8×6×4 | J | compra | vimini #B48A4E, crosta | C·S |

### 3.3 Pescheria, macelleria, alimentari, fruttivendolo

9 pescherie, 11 macellerie, 11 fruttivendoli, 25 alimentari, 8 salumerie, 42 supermercati [OSM].

| # | id | Nome | Dove e piazzamento | Riferimento reale | Misure | Forma | Interazioni | Palette | P·C |
|---|---|---|---|---|---|---|---|---|---|
| I-20 | `banco_pesce` | Banco del pesce inclinato con ghiaccio tritato | parallelo alla facciata, vicino alla porta | le grida della vendita [CS§2]; quarta flotta della Sicilia, 142 barche [TP§3] | 100×90×90, fronte 70 → 16×14×14 | J+ (moduli, varianti di pesce) | compra | acciaio, ghiaccio #DDEFF5, pesce spada #8FA3B0, triglie #D2563E, gamberi #E07A5F | A·M |
| I-21 | `testa_pesce_spada` | Pesce spada esposto con la spada in alto | in testa al banco del pesce | uso diffuso nei banchi siciliani, da verificare a Trapani [oss.] | 25×20×110 → 4×3×18 | J | — | argento #9DAAB4, dorso #2D4A63 | B·S |
| I-22 | `banco_macelleria` | Banco frigo della carne con il vetro | macellerie | [oss.] | 100×90×120 → 16×14×19 | J+ (moduli) | compra | acciaio, vetro, carne #B5473F | B·M |
| I-23 | `ceppo_macellaio` | Ceppo di legno (senza lame in vista) | dietro il banco | [oss.] | Ø50×85 → 8×14 | J | — | faggio consumato #B08A5A | C·S |
| I-24 | `affettatrice` | Affettatrice a volano | salumerie, alimentari | [oss.]; senza marchio | 60×45×50 → 10×7×8 | J | usa: il commerciante affetta | rosso #A8322D, acciaio | B·S |
| I-25 | `scaffale_alimentari` | Scaffale degli alimentari (pasta, passata, olio) | pareti di alimentari e minimarket | busiate, olio Valli Trapanesi DOP [CS§2] | 100×40×200 → MB 1×1×2 | MB | compra | bianco, confezioni senza marchio | B·M |
| I-26 | `cassetta_frutta` | Cassetta di frutta e verdura (arance, limoni, meloni, aglio) | fruttivendoli, mercato, motocarro dell'ambulante | meloni gialli di Paceco, aglio rosso di Nubia [CS§2]; i fruttivendoli abbanniano [CS§2] | 50×30×25 → 8×5×4, impilabile | J+ (contenuto, pile da 1 a 3) | compra | legno chiaro #C9A26A, arance #E8892B, limoni #EFD54A | A·S |

### 3.4 Tabaccheria, farmacia, ferramenta, barbiere, botteghe

25 tabaccherie, 34 farmacie, 9 ferramenta, 5 parrucchieri e barbieri, 8 centri estetici, 14 gioiellerie, 16 artigiani [OSM].

| # | id | Nome | Dove e piazzamento | Riferimento reale | Misure | Forma | Interazioni | Palette | P·C |
|---|---|---|---|---|---|---|---|---|---|
| I-27 | `banco_tabacchi` | Banco della tabaccheria con biglietti dell'autobus e marche da bollo | parallelo alla facciata | rivendita riconoscibile dall'insegna a «T» [T]; biglietti e valori bollati [oss.] | 100×55×105 → 16×9×17 | J+ | compra (il biglietto ATM si può collegare agli autobus) | noce, vetro, carta | A·M |
| I-28 | `parete_tabacchi` | Parete a cassetti e cartoleria | dietro il banco | scelta per un gioco 14+: niente sigarette in vista né giochi d'azzardo | 100×30×200 → MB 1×1×2 | MB | — | noce, colori tenui | C·S |
| I-29 | `banco_farmacia` | Banco della farmacia di legno chiaro e vetro | farmacie | [oss.] | 100×60×100 → 16×10×16 | J+ | usa: un consiglio del farmacista | rovere chiaro #C9A77A, vetro, verde farmacia | B·M |
| I-30 | `scaffale_albarelli` | Scaffalatura antica con albarelli di maiolica | farmacie del centro storico | vasi da farmacia in maiolica delle antiche spezierie siciliane, da verificare a Trapani [oss.] | 100×40×250 → MB 1×1×3; vasi 12×20 cm → 2×3 | MB | — | noce, maiolica | B·M |
| I-31 | `scaffale_ferramenta` | Scaffale metallico con cassettiere e attrezzi | ferramenta | [oss.] | 100×50×200 → MB 1×1×2 | MB | compra (quando ci saranno attrezzi nel catalogo dei negozi) | grigio #7F868C, attrezzi colorati | B·M |
| I-32 | `pannello_attrezzi` | Pannello forato con attrezzi appesi | parete della ferramenta | [oss.] | 100×5×100 → 16×1×16 | J (a muro) | — | grigio, rosso, legno | C·S |
| I-33 | `poltrona_barbiere` | Poltrona da barbiere in pelle e ghisa | una o due davanti alla specchiera | il barbiere come luogo di chiacchiere [oss.] | 65×85×110, seduta 50 → 10×14×18, seduta 8 | J | siedi (il barbiere attacca discorso) | skai bordeaux #6E1F24, ghisa, cromo | B·M |
| I-34 | `specchiera_barbiere` | Specchiera con mensola, pettini e flaconi | parete di fronte alle poltrone | [oss.] | 100×25×180 → MB 1×1×2 (a muro) | MB | — | noce, specchio #BFD3DA, flaconi | B·S |
| I-35 | `banco_corallaro` | Banco del corallaro con bulino, lente e rametti di corallo | botteghe artigiane del centro storico | Via dei Corallai e il retroincastro [CS§3] | 120×60×90 → MB 2×1 | MB | usa: laboratorio del retroincastro (idea 20 dello studio) | noce, corallo, ottone | C·M |
| I-36 | `vetrinetta_gioielli` | Vetrinetta con gioielli di corallo | gioiellerie | [CS§3] | 80×45×100 → 13×7×16 | J | compra (in seguito) | vetro, velluto #1F2A55, corallo, oro #D8B24A | C·S |

### 3.5 Ristorante, trattoria, pizzeria

144 ristoranti e 32 friggitorie [OSM]. Tavoli a griglia, uno ogni 3×3 celle, con almeno una cella di passaggio; vetrina del pesce all'ingresso in un ristorante su due, scelto con l'hash.

| # | id | Nome | Dove e piazzamento | Riferimento reale | Misure | Forma | Interazioni | Palette | P·C |
|---|---|---|---|---|---|---|---|---|---|
| I-37 | `tavolo_trattoria` | Tavolo quadrato con tovaglia bianca o a quadri | sala, a griglia | busiate e cùscusu nei menù [CS§2] | 80×80×76 → 13×13×12 | J+ (apparecchiato o no) | — | tovaglia #F2EFE6 o quadri #B5302A, noce | A·S |
| I-38 | `tavolo_lungo` | Tavolo da sei | trattorie grandi; pranzo della domenica nelle case | il pranzo in famiglia [CS§5] | 160×80×76 → MB 2×1 | MB | — | come sopra | B·S |
| I-39 | `piatto_busiate` | Piatto di busiate al pesto trapanese | sui tavoli apparecchiati; in mano | aglio rosso, basilico, mandorle, pomodoro [CS§2] | Ø26×5 → 4×1 | OGG + J piccolo | usa: mangiare (il cibo esiste) | piatto bianco, pesto #C4703F | B·S |
| I-40 | `piatto_cuscus` | Piatto di cùscusu con la ghiotta di pesce | come sopra | [CS§2] | Ø28×8 → 4,5×1,3 | OGG + J piccolo | usa | semola #E3C985, brodo #C6612F | B·S |
| I-41 | `cuscusiera` | Cuscusiera sigillata con il cordone di farina | cucine di ristoranti e case | cottura a vapore di circa due ore [CS§2] | Ø30×40 → 5×6 | J | usa: minigioco del cùscusu (idea 12 dello studio) | alluminio #B9BDC0 o terracotta, cordone #EDE3C8 | B·S |
| I-42 | `mafaradda` | Mafaradda, catino di terracotta per incocciare la semola | cucine | tre giri della mano aperta [CS§2] | Ø45×12 → 7×2 | J | usa (minigioco) | terracotta, smalto verde interno #4E7D4C | B·S |
| I-43 | `vetrina_pesce_ristorante` | Banco del pesce fresco all'ingresso | ristoranti di pesce | [oss.] | 100×70×110 → 16×11×18 | J | — | acciaio, ghiaccio, pesci | C·M |
| I-44 | `forno_pizzeria` | Forno a cupola della pizzeria | pizzerie (rianata) | [CS§2] | 160×160×180 → MB 2×2×2 | MB + J+ | accendi | mattoni #9C4A32, mosaico | C·L |

### 3.6 Circolo dei pensionati

OpenStreetMap non lo segna: il generatore sceglie un piano terra senza attività con nome per quartiere storico, con la regola dei beni confiscati della v0.8.0 (mai un'attività reale). Da due a quattro tavoli da carte al centro, televisore in un angolo, bacheca vicino alla porta.

| # | id | Nome | Dove e piazzamento | Riferimento reale | Misure | Forma | Interazioni | Palette | P·C |
|---|---|---|---|---|---|---|---|---|---|
| I-45 | `tavolo_carte` | Tavolino con il panno verde e le carte siciliane | centro della sala, con quattro sedie impagliate | mazzo siciliano di 40 carte e quattro semi [Carte] | 80×80×75 → 13×13×12 | J+ (carte sul tavolo, partita in corso) | usa: guardare la partita; minigioco della scopa (C) | panno #2F6B3A, noce, carte | A·S |
| I-46 | `bacheca_circolo` | Bacheca con gite, tombola e avvisi | parete vicino alla porta | [oss.] | 80×3×60 → 13×0,5×10 | J (a muro) | usa: leggere gli avvisi (eventi del calendario) | sughero #B98A55, carta | B·S |
| I-47 | `tv_tubo` | Televisore a tubo sul mobiletto | angolo della sala; case degli anziani | [oss.] | TV 60×50×50 sul mobile 60×45×70 → 10×8×19 (un blocco) | J+ (acceso: schermo animato) | accendi | legno finto #7A5A3A, schermo #2F3A40 | B·M |
| I-48 | `foto_soci` | Fotografie incorniciate dei soci fondatori, con volti inventati | parete | — | 40×3×50 → 6×0,5×8 | J (a muro) | — | cornice dorata, seppia #A08463 | C·S |
| I-49 | `biliardo` | Biliardo | circoli grandi | [oss.] | 280×150×80 → MB 3×2 | MB | usa (C) | panno verde, noce | C·L |

### 3.7 Casa trapanese

Piani alti dei lotti residenziali, e il piano terra quando non è commerciale. Finché non ci sono le stanze ([ROADMAP.md](../ROADMAP.md), fase 1): angolo cucina sulla parete di fondo con le maioliche, tavolo al centro con quattro sedie, credenza, letto e comò verso le finestre posteriori, televisore davanti al divano, ventilatore; pavimento di cementine.

| # | id | Nome | Dove e piazzamento | Riferimento reale | Misure | Forma | Interazioni | Palette | P·C |
|---|---|---|---|---|---|---|---|---|---|
| I-50 | `pavimento_cementine` | Pavimento di cementine decorate (quattro disegni) | tutti i solai delle case, al posto dell'abete | cementine siciliane d'inizio Novecento [Cem] | blocco intero; piastrella 20×20 cm = 3,2 px, disegnata a 4 px (4×4 per blocco) | J (cubo, 4 varianti) | — | maiolica, cemento #9C9A94 | A·S |
| I-51 | `maiolica_parete` | Rivestimento di maiolica dipinta | dietro la cucina, nei bagni | maioliche siciliane; l'uso nelle case di Trapani è da verificare [oss.] | lastra 100×2×100 → 16×0,3×16 o cubo | J | — | maiolica | A·S |
| I-52 | `cucina_muratura` | Cucina in muratura con piano piastrellato e tendina | parete di fondo dell'appartamento | [oss.] | modulo 100×60×90 + alzatina 60 → 16×10×14 (+10) | J+ (lavello, fornelli, piano, angolo) | usa: cucinare (piatti del gioco); apri: la tendina | intonaco bianco, maiolica, tendina #C55A4E | A·M |
| I-53 | `tavolo_cucina` | Tavolo di casa con tovaglia cerata a fiori | centro della stanza | [oss.] | 100×80×76 → 16×13×12 | J | — | noce, cerata #E7D9A8 a fiori | A·S |
| I-54 | `sedia_impagliata` | Sedia di legno con la seduta impagliata | case, trattorie, circolo, fuori dalla porta la sera | sedie a seduta di paglia, seduta a 45–47 cm [oss.] | 42×44×90, seduta 46 → 7×7×14, seduta 7 | J | siedi | castagno, paglia | A·S |
| I-55 | `credenza` | Credenza con alzata a vetrina e il «servizio buono» | parete del soggiorno | il servizio buono tirato fuori per il cunsolo e le feste [CS§5] | base 100×50×90 + alzata 100×35×110 → MB 1×1×2 | MB + J+ (ante) | apri (contenitore nelle case dei giocatori) | noce, vetro, piatti bianchi e blu | B·M |
| I-56 | `letto_ferro` | Letto matrimoniale di ferro battuto con medaglione dipinto | camera | letti in ferro dell'Ottocento con medaglioni a paesaggio [Ant] | 160×200, testiera 140, materasso a 55 → MB 2×2 | MB (come il letto vanilla, senza block entity dalla 26.2) | usa: riposare (regole del sonno da decidere) | ferro battuto, medaglione #7FA7C9, coperta #EDE6D6 | B·M |
| I-57 | `como` | Comò a tre cassetti con piano di marmo e specchio | camera | [oss.] | 100×50×85 + specchio 70×5×80 → MB 1×1×2 | MB | apri (contenitore) | noce, perlato, specchio | B·S |
| I-58 | `armadio` | Armadio a due ante | camera | [oss.] | 100×60×200 → MB 1×1×2 | MB + J+ | apri (contenitore) | noce | B·M |
| I-59 | `divano` | Divano a tre posti con il centrino all'uncinetto | soggiorno, davanti al televisore | [oss.] | 200×90×85, seduta 45 → MB 2×1 | MB | siedi | stoffa #8DA27C, centrino #F1EBDD | B·M |
| I-60 | `televisore` | Televisore piatto sul mobile basso | soggiorno | [oss.] | TV 100×8×60 su mobile 100×45×50 → 16×7×18 (un blocco) | J+ (acceso: schermo animato) | accendi | nero, legno | B·S |
| I-61 | `ventilatore_piantana` | Ventilatore a piantana | case, bar, uffici; con lo scirocco | giorni di scirocco con le persiane chiuse [CS§6] | Ø45×140 → 7×22 | BER (pale che girano) | accendi | bianco, griglia cromata | B·M |
| I-62 | `trecce_aglio` | Trecce d'aglio rosso appese | cucine, balconi | trecce da cento teste [CS§2] | 20×10×100 → 3×2×16 | J (appeso) | — | aglio #E9D9D6 venato di rosso #A6464A, paglia | B·S |
| I-63 | `meloni_appesi` | Meloni gialli appesi nella rete | cucine, magazzini | il melone giallo di Paceco appeso dura fino a Natale [CS§2] | 30×30×80 → 5×5×13 | J (appeso) | — | giallo #E6C33A, rete | C·S |
| I-64 | `porta_interna` | Porta interna con sopraluce | tra le stanze, quando ci saranno | [oss.] | 80×5×210 + sopraluce 80×5×50 → porta vanilla + J | J (porta) | apri | avorio #EEE7D6, maniglia di ottone | B·S |
| I-65 | `quadro_saline` | Quadro con veduta delle saline | soggiorni, uffici | mulini e cumuli delle saline [TP§3] | 60×3×45 → 10×0,5×7 | J (a muro) | — | cielo, sale, mulino | C·S |
| I-66 | `lampadario` | Lampadario a bracci con paralumi | soffitti delle case e dei bar, al posto delle lanterne appese | [oss.] | Ø60×50 → 10×8 | J (luce 13) | accendi | ottone, paralumi #F2E6C9 | B·S |

### 3.8 Uffici pubblici: Comune, Tribunale, Carabinieri e Questura

6 uffici comunali, 1 tribunale, 14 caserme e commissariati [OSM]. Le uniformi e gli uffici non riproducono stemmi veri: bandiere sì, emblemi istituzionali solo in forma generica.

| # | id | Nome | Dove e piazzamento | Riferimento reale | Misure | Forma | Interazioni | Palette | P·C |
|---|---|---|---|---|---|---|---|---|---|
| I-67 | `sportello_comune` | Sportello dell'anagrafe con vetro e fessura | uffici comunali: file da 2 a 4 sportelli | [oss.] | 200×60×120, vetro fino a 220 → MB 2×1×2 | MB | usa: pratiche (app Comune, bando dei beni confiscati) | legno chiaro, vetro, targhetta | B·M |
| I-68 | `eliminacode` | Distributore dei numeri della coda | accanto alla porta degli uffici | satira gentile della coda | 35×35×140 → 6×6×22 | J | usa: «Il suo numero è 87, serviamo il 12» | rosso #B53A2F, display #FF5A3C emissivo | B·S |
| I-69 | `scrivania_ufficio` | Scrivania con computer, timbri e faldoni | uffici, studi di avvocati e notai | [oss.] | 160×80×75 → MB 2×1 | MB | — | laminato #A9A9A2, faldoni colorati | B·S |
| I-70 | `pila_pratiche` | Pile di pratiche e faldoni | sulle scrivanie e a terra | [oss.] | 40×30×60 → 6×5×10 | J (1–3 pile) | — | cartone #C4A36E, carta | C·S |
| I-71 | `bandiere_ufficio` | Bandiera italiana ed europea su aste | uffici pubblici, aula | [oss.] | aste alte 250 → MB 1×1×3 | MB | — | tricolore, blu europeo | C·S |
| I-72 | `banco_corte` | Banco della corte sulla pedana (moduli) | aula del Tribunale, in fondo, di fronte alla porta | il processo per direttissima esiste ([JUSTICE.md](../JUSTICE.md)) | modulo 100×80×110 su pedana 30 → 16×13×18 (+5) | J+ (sinistra, centro, destra) | siedi (giudici) | noce scuro #4A3222, pelle #3B5E43 | B·L |
| I-73 | `scritta_legge` | Scritta «La legge è uguale per tutti» | parete dietro la corte | la scritta delle aule italiane [oss.] | 300×5×40 → MB 3×1 (a muro) | MB | — | marmo bianco, lettere nere | B·S |
| I-74 | `banco_parti` | Banco dell'accusa e della difesa con i microfoni | ai lati dell'aula | — | 200×60×75 → MB 2×1 | MB | siedi | noce scuro, microfoni neri | B·M |
| I-75 | `banco_testimone` | Banco dei testimoni | tra le parti e la corte | — | 70×60×110 → 11×10×18 | J | usa: deporre (scene del processo) | noce scuro | B·S |
| I-76 | `panca_pubblico` | Panca del pubblico | file in fondo all'aula | — | 200×45×85, seduta 45 → MB 2×1 | MB | siedi | noce | B·S |
| I-77 | `banco_piantone` | Bancone del piantone con registro e telefono | ingresso di caserme e commissariati | la denuncia e il consegnarsi esistono ([JUSTICE.md](../JUSTICE.md)) | 200×60×110 → MB 2×1 | MB | usa: denunciare, consegnarsi | legno scuro, vetro | B·M |
| I-78 | `scrivania_maresciallo` | Scrivania del comandante con lampada verde, fascicoli e telefono fisso | ufficio del maresciallo Lo Cascio | — | 160×80×76 → MB 2×1 | MB | usa: il briefing del «primo turno» | noce scuro, lampada #2F6E46 | B·M |
| I-79 | `schedario` | Schedario metallico a quattro cassetti | uffici, caserma, redazione | [oss.] | 50×60×130 → 8×10×21 | J | — | grigio verde #7B8576 | C·S |
| I-80 | `lavagna_indagini` | Bacheca di sughero con foto e fili rossi | ufficio indagini, redazione | la bacheca investigativa esiste come schermata (tasto B) | 200×5×120 → MB 2×1 (a muro) | MB | usa: apre la bacheca | sughero, fili #C3272B | B·M |
| I-81 | `panca_cella` | Panca e branda della camera di sicurezza | cella (`Custody`) | — | 190×70×45 → MB 2×1 | MB | siedi | cemento #8E8C86, ferro | C·S |

### 3.9 Redazione, associazione antiracket, bene confiscato riusato

La redazione della Gazzetta della Falce e la sede di «Spalla a Spalla» non hanno ancora un luogo: si scelgono uffici senza nome reale vicino al centro, con la regola della v0.8.0. Il bene confiscato cambia arredo con le fasi di [CIVIC.md](../CIVIC.md): abbandono (ragnatele, già fatte), lavori, apertura con l'uso scelto.

| # | id | Nome | Dove e piazzamento | Riferimento reale | Misure | Forma | Interazioni | Palette | P·C |
|---|---|---|---|---|---|---|---|---|---|
| I-82 | `scrivania_redazione` | Scrivania della redazione con computer e pile di giornali | redazione | testata di fantasia | 160×80×75 → MB 2×1 | MB | usa: scrivere il pezzo (inchiesta) | laminato, giornali | B·S |
| I-83 | `pila_giornali` | Pila di giornali legati con lo spago | redazione, edicola, bar | [oss.] | 40×30×35 → 6×5×6 | J | usa: prendere il giornale (apre le Notizie) | carta #E9E4D6, spago | B·S |
| I-84 | `menabo` | Lavagna del menabò con la prima pagina in lavorazione | parete della redazione | — | 150×5×100 → MB 2×1 (a muro) | MB | — | bianco, ritagli | C·S |
| I-85 | `tavolo_ascolto` | Tavolo dell'ascolto con due sedie e opuscoli | sede di «Spalla a Spalla» | l'associazione che accompagna chi denuncia [CIV] | 120×70×75 → MB 2×1 | MB | usa: parlare con il volontario | legno chiaro, opuscoli verdi | B·S |
| I-86 | `manifesto_comitato` | Manifesto e vetrofania del comitato | sede, negozi liberi, bacheche | «NEGOZIO LIBERO, qui non si paga il pizzo» [CIV] | 70×1×100 → 11×0,2×16 | J (a muro) | — | verde #2E8B57, bianco, nero | B·S |
| I-87 | `scaffale_libri` | Libreria con libri colorati | bene riusato a biblioteca; case | biblioteca popolare tra gli usi del bando [CIV] | 100×35×200 → MB 1×1×2 | MB | usa: prendere in prestito (C) | betulla #D2B48C, dorsi colorati | B·S |
| I-88 | `banco_doposcuola` | Banco con sedia per ragazzi | bene riusato a doposcuola | doposcuola tra gli usi del bando [CIV] | banco 70×50×70 + sedia 38×40×80, seduta 42 → 11×8×11 + 6×6×13 | J (due blocchi) | siedi | faggio, gambe #3C7D5A | B·S |
| I-89 | `lavagna_scuola` | Lavagna d'ardesia | doposcuola, 21 scuole [OSM] | [oss.] | 120×5×90 → MB 2×1 (a muro) | MB | usa: scrivere (C) | ardesia #2F3A36, gesso | C·S |
| I-90 | `targa_bene_confiscato` | Targa del bene restituito alla collettività | accanto alla porta del bene (oggi è un cartello) | «BENE CONFISCATO, restituito alla collettività» [CIV] | 60×2×40 → 10×0,3×6 | BER (testo) o cartello di tipo «marmo» | — | ottone, marmo, lettere nere | B·M |

### 3.10 Chiesa: solo arredi decorativi, con rispetto

66 luoghi di culto [OSM]. Oggi il generatore non arreda chiese e monumenti, ed è giusto così finché il proprietario del progetto non approva questi pezzi. Regole: nessuna immagine sacra, nessuna statua, nessun tabernacolo, niente sull'altare; l'unica interazione è sedersi in silenzio sui banchi; nessuna battuta comica e nessun incarico delle organizzazioni dentro una chiesa.

| # | id | Nome | Dove e piazzamento | Riferimento reale | Misure | Forma | Interazioni | Palette | P·C |
|---|---|---|---|---|---|---|---|---|---|
| I-91 | `banco_chiesa` | Banco con inginocchiatoio | navata: file parallele rivolte verso il lato opposto alla porta | — | 200×55×90, seduta 45, inginocchiatoio a 20 → MB 2×1 | MB | siedi (messa domenicale degli anziani) | noce scuro, ferro | B·M |
| I-92 | `candeliere_votivo` | Portacandele votivo con lumini | navate laterali | — | 80×40×110 → 13×6×18 | J (luce 10) | — (accendere un lumino senza premi: da decidere con il proprietario) | ferro, cera #F3E9D2, fiamme emissive | C·S |
| I-93 | `leggio` | Leggio di legno | presbiterio | — | 60×50×120 → 10×8×19 | J | — | noce | C·S |
| I-94 | `acquasantiera` | Acquasantiera di marmo su colonnina | accanto all'ingresso | — | 40×30×100 → 6×5×16 | J | — | marmo bianco | C·S |
| I-95 | `fiori_chiesa` | Vasi di fiori bianchi | presbiterio e cappelle | come i fiori bianchi delle vare ([EVENTS.md](../EVENTS.md)) | 30×30×60 → 5×5×10 | J | — | bianco, verde, ottone | C·S |
| I-96 | `confessionale` | Confessionale di legno chiuso, solo decorativo | navata laterale | — | 150×80×230 → MB 2×1×3 | MB | — | noce scuro, tenda #4B2E5A | C·M |

---

## 4. Catalogo esterni

### 4.1 Luce

> **Stato (v0.11.0)**: fatte tutte. Il palo del lungomare (E-05) è quello d'acciaio della città nuova: le foto di Via Dante Alighieri su Commons mostrano proprio quello, sul lato delle case.

Oggi il generatore mette un lampione di muretti e lanterna in alcune celle vicine al bordo della carreggiata (scelte con un hash) e nessuna luce nei vicoli. Trapani ha rifatto l'illuminazione: il progetto parla di «lanterne artistiche del centro storico», di 242 «pali di tipo storico» e di 44 grandi pali del porto e di Piazza Vittorio Emanuele [QdS]. La forma esatta va presa dalle foto.

| # | id | Nome | Dove e piazzamento | Riferimento reale | Misure | Forma | Interazioni | Palette | P·C |
|---|---|---|---|---|---|---|---|---|---|
| E-01 | `lampione_storico` | Lampione storico con lanterna a quattro facce | centro storico: vie pedonali e piazze, ogni 18–25 blocchi, a lati alterni | pali di tipo storico e lanterne artistiche [QdS]; forma da verificare | palo 400 + lanterna 45×45×70 → MB 1×1×5 (base, tre fusti, lanterna) | MB + J+ (luce 15) | accendi (al tramonto: idea) | ferro battuto, vetro #F7D98A emissivo | A·M |
| E-02 | `lanterna_a_muro` | Lanterna a braccio su mensola di ferro | vicoli del centro larghi meno di 6 m: sulle facciate a 3 m, ogni 12 blocchi | lanterne artistiche del centro [QdS], [oss.] | braccio 60 + lanterna 35×35×60 → J (nella cella davanti al muro) | J+ (accesa) | — | ferro battuto, vetro emissivo | A·S |
| E-03 | `lampione_grande` | Grande palo a più bracci | banchine del porto, Piazza Vittorio Emanuele | i 44 grandi pali da restaurare [QdS]; forma da verificare | 900–1.000 → MB 1×1×10 (base, fusto, corona) | MB + J+ | — | ghisa verde scuro, vetro | B·M |
| E-04 | `lampione_moderno` | Palo stradale di acciaio con sbraccio | città nuova (Via Fardella e viali): lungo la carreggiata ogni 25–30 blocchi | [oss.] | palo 800 + sbraccio 150 → MB 1×1×8 e la testa nella cella sopra la carreggiata | MB + J+ | — | acciaio zincato #A7ADB1, luce bianca calda | A·M |
| E-05 | `lampione_lungomare` | Lampione del lungomare | Lungomare Dante Alighieri, Mura di Tramontana | modello da verificare con le foto | 450 → MB 1×1×5 | MB + J+ | — | dalle foto | B·M |

### 4.2 Sedute e arredo urbano

> **Stato (v0.11.0)**: fatte tutte, da E-06 a E-19. Le fontane a vasca (E-14) e il grande ficus (E-12) sono fatti di blocchi, i mastelli (E-16) si mettono fuori la sera. La panca di arenaria (E-07) sta dove OpenStreetMap ha una panchina sulle Mura: una. Da fare: gettare un oggetto nel cestino.

| # | id | Nome | Dove e piazzamento | Riferimento reale | Misure | Forma | Interazioni | Palette | P·C |
|---|---|---|---|---|---|---|---|---|---|
| E-06 | `panchina_villa` | Panchina di ghisa e doghe di legno | le 74 panchine reali (`Benches`), al posto di scale e botole | panchine di OpenStreetMap [OSM] | 180×65×80, seduta 45 → MB 2×1 | MB | siedi (cittadini come oggi, e giocatori) | ghisa verde, castagno | A·M |
| E-07 | `panchina_pietra` | Panca di arenaria | camminamento delle Mura di Tramontana, sagrati | le panchine del camminamento guardano il mare (v0.7.0) | 200×50×45 → MB 2×1 | MB | siedi | tufo | B·S |
| E-08 | `vaso_gerani` | Vaso di terracotta con i gerani | davanzali, balconi, soglie (al posto del papavero in vaso) | [oss.] | vaso Ø30×28 + fiori 25 → 5×5×9 | J (varianti di colore) | — | terracotta, rosso #D2333A, rosa #E36D9D, foglie #4C7A3A | A·S |
| E-09 | `vaso_basilico` | Vasetto di basilico | davanzali delle cucine | il basilico del pesto trapanese [CS§2] | Ø18×18 + piantina 20 → 3×3×6 | J | usa: raccogliere qualche foglia (C) | terracotta, verde #4F8F3A | B·S |
| E-10 | `fioriera_grande` | Fioriera di pietra con oleandri | piazze, bordi delle aree pedonali | [oss.] | 100×100×70 → 16×16×11 | J | — | tufo, oleandro #E59AB5 | B·S |
| E-11 | `palma_vaso` | Palma nana in vaso | ingressi di bar, 30 alberghi e 33 B&B [OSM] | [oss.] | vaso 60×60×60 + palma 180 → MB 1×1×3 | MB | — | terracotta, verde #5D7F3E | B·M |
| E-12 | `ficus_grande` | Grande ficus | Villa Margherita | i grandi ficus della villa [TP§5] | chioma 12–20 m → struttura di blocchi propri (tronco con radici aeree, foglie) | MB (struttura) | — | corteccia #7C7A72, foglie #2F5A2E | C·L |
| E-13 | `fontanella` | Fontanella pubblica | piazze e villa; nuovo tag OSM `amenity=drinking_water` | modello trapanese da verificare | 35×45×110 → 6×7×18 | J + acqua (particelle) | usa: riempire una bottiglia | ghisa verde, ottone | B·S |
| E-14 | `fontana_vasca` | Fontana a vasca con zampillo | le 7 fontane OSM non monumentali [OSM] | — | Ø300×80 → MB 3×3 | MB + acqua vanilla | — | tufo, acqua | C·M |
| E-15 | `cestino_rifiuti` | Cestino stradale | accanto a panchine e fermate | [oss.] | Ø40×90 → 6×14 | J | usa: gettare un oggetto | ghisa, verde | B·S |
| E-16 | `mastelli_differenziata` | Mastelli della raccolta porta a porta | davanti ai portoni, la sera (C: comparsa a orario) | il Comune parla di cinque contenitori; colori da verificare | 35×40×50 → 6×6×8 | J (cinque colori) | — | colori della raccolta | C·S |
| E-17 | `cassonetto` | Cassonetto o campana del vetro | città nuova, periferia | [oss.] | 150×110×130 → MB 2×1 | MB | apri: gettare | verde, grigio | C·M |
| E-18 | `paletto` | Paletto dissuasore di ghisa | bordi dei marciapiedi del centro, imbocchi delle aree pedonali | [oss.] | Ø12×90 → 2×14 | J | — | ghisa scura | B·S |
| E-19 | `rastrelliera` | Rastrelliera per biciclette | vicino a scuole e stazione | [oss.] | 150×50×70 → MB 2×1 | MB | — | acciaio | C·S |

### 4.3 Facciate, porte e balconi

> **Stato (v0.11.0)**: fatte tutte (dal 15 dicembre anche citofono, numero civico, targa della via, cassetta delle lettere, lenzuolo ed edicola votiva, E-28…E-31, E-35, E-37). Prima di loro le voci da E-20 a E-26 e da E-32 a E-34, e con loro i pezzi dell'altro studio (AR-01 … AR-19): finestre e portefinestre con le persiane in tre colori, finestre scorrevoli con la tapparella, inferriata, vetrina, cinque ringhiere che si collegano da sole, soletta, lesena, marcapiano, timpani, cornicione, pluviale, condizionatore, tende da sole, ferri d'attesa, stenditoio. I progetti sono in `art/blockbench/architettura`. Mancano le voci di questa tabella che sono arredi della soglia (citofono, zerbino, paniere del balcone).

| # | id | Nome | Dove e piazzamento | Riferimento reale | Misure | Forma | Interazioni | Palette | P·C |
|---|---|---|---|---|---|---|---|---|---|
| E-20 | `ringhiera_petto_oca` | Ringhiera bombata «a petto d'oca» | balconi del centro storico, al posto delle sbarre | balconi in ferro battuto del centro [Bal-SP]; la forma bombata è del barocco siciliano, da verificare sulle facciate di Trapani | modulo 100 × bombatura 25 × 100 → 16×4×16 | J+ (centro, angoli, testate) | — | ferro battuto | A·M |
| E-21 | `lastra_balcone` | Lastra del balcone con le mensole scolpite | sotto ogni ringhiera del centro storico | mensole scolpite dei balconi di Via Torrearsa [Bal-TA] (alcune hanno forme curiose: non si riproducono) | lastra 100×65×12 + due mensole 15×60×40 → 16×10×2 in cima alla cella e mensole 2×10×6 sotto la lastra | J | — | tufo, perlato | A·S |
| E-22 | `ringhiera_dritta` | Ringhiera a bacchette dritte | balconi della città nuova | [oss.] | 100×5×100 → 16×1×16 | J+ | — | ferro verniciato #5D6166 | A·S |
| E-23 | `persiana` | Persiana a due ante (aperta, socchiusa, chiusa) | ai lati delle finestre delle case, nella cella davanti al muro | controra e scirocco: persiane socchiuse e chiuse [CS§6] | anta 50×4×200 → 8×1×32 (MB 1×1×2 per anta) | MB + J+ | apri; il server le chiude in controra e con lo scirocco vicino ai giocatori | verde persiana, alcune noce | A·M |
| E-24 | `portone_palazzo` | Portone a due ante con borchie e battente | palazzi storici con almeno tre piani | portali in pietra dei palazzi del centro [Bal-SP] | due ante 80×12×300 → MB 2×1×3 | MB (porta doppia alta tre blocchi) | apri | noce scuro, ottone, cornice di tufo | A·M |
| E-25 | `portoncino` | Porta d'ingresso di legno con sopraluce | le altre porte su strada, al posto della porta di abete | [oss.] | 100×8×230 → porta vanilla (due blocchi) + sopraluce J | J (porta) | apri | verde persiana o noce, maniglia di ottone | A·S |
| E-26 | `serranda` | Saracinesca del negozio | vetrine commerciali del piano terra, nella cella davanti al vetro | negozi chiusi in controra, la sera e a Sant'Alberto [CS§6], ([EVENTS.md](../EVENTS.md)) | modulo 100×12×300; aperta resta il rullo 25×25 → MB 1×1×3 | MB + J+ (aperta, chiusa) | apri; il server segue gli orari del negozio | zincato #9EA3A6 | A·M |
| E-27 | `tenda_sole` | Tenda da sole a bracci | vetrine di bar e negozi verso sud e ovest, una su due | [oss.] | 300×150 aperta → MB 3×1 | MB + J+ (aperta, chiusa) | apri | righe bianche e verdi, rosse o blu | B·M |
| E-28 | `citofono` | Pulsantiera del citofono in ottone | accanto ai portoni dei palazzi | [oss.] | 15×3×30 → 2×0,5×5 | J (a muro) | usa: suona e risponde un residente del censimento («Cu è?») | ottone | B·S |
| E-29 | `targa_civico` | Targhetta del numero civico | accanto a ogni porta, con i numeri reali o sintetici dei dati | numeri civici del dataset ([CITY_GENERATION.md](../CITY_GENERATION.md)) | 20×2×15 → 3×0,3×2 | BER (testo) | — | marmo, numero nero | B·M |
| E-30 | `targa_via` | Targa della via | agli angoli, dove oggi c'è il cartello di legno | materiale reale da verificare (marmo inciso o ceramica) | 60×3×30 → 10×0,5×5 | BER (testo) o cartello di tipo «marmo» | — | marmo bianco, lettere nere | A·M |
| E-31 | `cassetta_lettere` | Cassetta per le lettere rossa, senza logo | 17 uffici postali [OSM], angoli | [oss.] | 40×30×60 su palo → J | J | usa (C) | rosso #C1272D | C·S |
| E-32 | `serbatoio_tetto` | Serbatoio dell'acqua sul tetto | un terzo delle terrazze, al posto dei due blocchi di cemento | cisterne tipiche dei tetti siciliani ([CITY_GENERATION.md](../CITY_GENERATION.md)) | Ø110×150 o 120×80×130 → J (24 px) | J | — | bianco #ECEBE6 o blu #3C78B4 | B·S |
| E-33 | `antenna_parabola` | Antenna e parabola | terrazze | [oss.] | 60×60×200 → MB 1×1×2 | MB | — | grigio | C·S |
| E-34 | `stendibiancheria` | Stendino con i panni | balconi e vicoli, uno su dieci | [oss.] | 100×10×80 → 16×2×13 | J (varianti dei panni) | — | panni colorati | B·S |
| E-35 | `lenzuolo_balcone` | Lenzuolo bianco sulla ringhiera | dopo una denuncia (oggi stendardi bianchi) | le lenzuola ai balconi di Palermo dopo il 1992 [CIV] | 100×2×150 → 16×0,3×24 | J | — | bianco #F4F3EE | B·S |
| E-36 | `condizionatore` | Unità esterna del climatizzatore | facciate della città nuova | [oss.] | 80×30×55 → 13×5×9 | J | — | bianco, griglia | C·S |
| E-37 | `edicola_votiva` | Edicola votiva: nicchia con fiori e lumino, senza immagine sacra | facciate del centro (OSM `historic=wayside_shrine`, oggi contate tra i 20 memoriali) | edicole nelle vie del centro: censimento da fare | 60×25×90 → 10×4×14 | J (a muro, luce 6) | — | tufo, fiori bianchi, lumino #B4373A | B·M |

### 4.4 Insegne e segnaletica

> **Stato (v0.11.0)**: fatte tutte, da E-38 a E-43, con `tools/gen_strada.py` (progetti in `art/blockbench/strada`). In più: l'insegna di ogni negozio, luminosa o di legno, sedici cartelli stradali, il cartello d'inizio paese, la pietra miliare, il passaggio a livello. Le misure di pali e cartelli vengono dal Codice della strada, quelle delle insegne sono nostre.

| # | id | Nome | Dove e piazzamento | Riferimento reale | Misure | Forma | Interazioni | Palette | P·C |
|---|---|---|---|---|---|---|---|---|---|
| E-38 | `croce_farmacia` | Croce verde luminosa a bandiera | le 34 farmacie, accanto alla porta a 3 m | [oss.] | 70×15×70 → 11×2×11 | J (emissivo, luce 12) | — | verde farmacia | A·S |
| E-39 | `insegna_tabacchi` | Insegna con la «T» | le 25 tabaccherie | l'insegna a «T» rende riconoscibile la rivendita [T] | 60×12×80 → 10×2×13 | J (emissivo) | — | blu tabacchi, bianco | A·S |
| E-40 | `insegna_bandiera` | Insegna a bandiera | bar, pasticcerie, alberghi | [oss.] | 60×10×80 → 10×2×13 | J (emissivo) | — | i colori delle insegne di oggi | B·S |
| E-41 | `cartello_stradale` | Cartello stradale su palo (divieto di sosta, senso unico, ZTL, pedonale, stop, dare precedenza) | sensi unici, attraversamenti e incroci dei dati | formati del Regolamento del Codice della strada [CdS]; misure da verificare | disco Ø60, triangolo di lato 90, palo Ø6×300 → MB 1×1×3 + J | MB + J+ (tipo) | — | colori del Codice | B·M |
| E-42 | `palina_fermata` | Palina della fermata ATM con orari | le 87 fermate (oggi un cartello di legno) | le linee reali ([VEHICLES.md](../VEHICLES.md)) | palo 300 + tabella 40×60 → MB 1×1×3 | MB + BER (numeri delle linee) | usa: orari | colori ATM da verificare, senza logo | B·M |
| E-43 | `semaforo` | Semaforo a tre luci su palo | i 29 semafori reali (oggi muretto e cemento) | semafori di OpenStreetMap ([CITY_GENERATION.md](../CITY_GENERATION.md)) | palo 300 + lanterna 30×25×90 → MB 1×1×4 | MB + J+ (rosso, giallo, verde emissivi) | — (segue il piano dei semafori) | grigio scuro #3A3D40, lenti | A·M |

### 4.5 Commercio di strada e mercato

> **Stato (v0.11.0)**: fatte tutte, da E-44 a E-49, e con loro il banchetto di calia e simenza, la bancarella con la merce appesa, la casetta di Natale e i pezzi di ciò che si monta in piazza (palco, tralicci, trave, fari, casse, microfoni, transenne, coni, cartello dei lavori, cumulo di terra). I progetti sono in `art/blockbench/mercato` (prima stesura di `tools/gen_mercato.py`). Otto merci sul banco e quattro colori di ombrellone sono varianti dello stesso modello. Si compra parlando con chi vende, non toccando il banco. Le misure dei chioschi restano nostre, da verificare sul posto.

| # | id | Nome | Dove e piazzamento | Riferimento reale | Misure | Forma | Interazioni | Palette | P·C |
|---|---|---|---|---|---|---|---|---|---|
| E-44 | `edicola_giornali` | Edicola con giornali e riviste appesi | le 5 edicole OSM, piazze | [oss.] | 300×200×280 → MB 3×2×3 | MB | compra (il giornale apre le Notizie) | verde scuro #2F4B3A, carta colorata | B·L |
| E-45 | `chiosco` | Chiosco delle bibite | lungomare, villa (un edificio `KIOSK` in OSM) | modello da verificare | 250×250×300 → MB 3×3×3 | MB | compra | dalle foto | C·L |
| E-46 | `bancarella_mercato` | Bancarella con ombrellone e cassette | i 3 mercati OSM; il mercato del giovedì | il mercato settimanale del giovedì [CS§6] | banco 200×100×90 → MB 2×1 + ombrellone | MB | compra | legno, tela | B·M |
| E-47 | `bancarella_pesce` | Banco del pesce all'aperto con cassette, ghiaccio e bilancia | mercato del pesce, davanti alle pescherie | le abbanniate [CS§2] | 200×100×90 → MB 2×1 | MB | compra | acciaio, ghiaccio, pesci | A·M |
| E-48 | `cassetta_pesce` | Cassetta di polistirolo con ghiaccio e pesce | banchi, porto, motocarri | [oss.] | 60×40×18 → 10×6×3, impilabile | J+ (vuota, pesci diversi, pile da 1 a 3) | compra (ai banchi) | polistirolo #F1F1EC, ghiaccio, pesci | A·S |
| E-49 | `ombrellone_mercato` | Ombrellone bianco o a spicchi | sopra i banchi del mercato | [oss.] | Ø250×230 → MB 1×1×3 (palo; la tela nella cella in alto, larga 40 px tra −12 e 28) | MB | — | tela bianca o a spicchi | B·M |

### 4.6 Porto e pesca

> **Stato (v0.11.0)**: fatte tutte, da E-50 a E-58. Due scelte diverse da quelle della tabella: il gozzo (E-57) è un tipo di barca proprio, in quattro colori, con il suo oggetto; lo schifazzo (E-58) è fatto di blocchi come le altre navi del porto (`world/gen/monument/Schifazzo`), perché lungo quattordici metri un'entità display si vedrebbe sparire da lontano. Da fare: ormeggiare alla bitta, rammendare le reti.

| # | id | Nome | Dove e piazzamento | Riferimento reale | Misure | Forma | Interazioni | Palette | P·C |
|---|---|---|---|---|---|---|---|---|---|
| E-50 | `bitta` | Bitta di ghisa | bordo delle banchine e dei 34 moli, ogni 8 blocchi | [oss.] | Ø35×50 → 6×8 | J | usa: ormeggiare (C) | ghisa nera, ruggine #8A4B2E | A·S |
| E-51 | `cima_avvolta` | Cima arrotolata | accanto alle bitte con una barca | [oss.] | Ø40×10 → 6×2 | J | — | canapa #C8B07A, blu | B·S |
| E-52 | `parabordo` | Parabordo di copertone | faccia della banchina verso l'acqua | [oss.] | Ø60×20 → 10×3 | J (a muro) | — | gomma #2A2A2A | B·S |
| E-53 | `nassa` | Nassa da pesca intrecciata | moli, accanto alle barche | materiale (giunco o vimini) da verificare | Ø50×70 → 8×11 | J (in piedi, coricata, pila) | — | giunco #B99A5E | B·S |
| E-54 | `rete_pesca` | Mucchio di reti con i galleggianti | moli, piazzette dei pescatori | i pescatori rammendano le reti [oss.] | 100×100×35 → 16×16×6 | J | usa: rammendare (animazione del pescatore) | verde #3E6D4F, arancio #E27B2E | B·S |
| E-55 | `ancora` | Ancora | moli, davanti ai ristoranti di pesce | [oss.] | 120×60×10, posata a terra → 19×10×2 (un blocco) | J | — | ferro, ruggine | C·S |
| E-56 | `lampara` | Lampara | sulle barche | [oss.] | 30×30×40 → 5×5×6 | J (luce) | — | ottone, vetro | C·S |
| E-57 | `gozzo` | Gozzo da pesca dipinto | i posti barca di `HarbourBoats` (oggi barche vanilla) | i gozzi colorati del porto ([CITY_GENERATION.md](../CITY_GENERATION.md)) | 600×200×100 → ENT (oltre 3×3×3) | ENT (un tipo di barca proprio: da valutare) | usa: salire, come oggi | bianco, azzurro, rosso #B23A2E, giallo | B·L |
| E-58 | `schifazzo` | Schifazzo a vela, ormeggiato e decorativo | una barca sola, porto storico | la barca a vela simbolo di Trapani [CS§3] | 1.400×400 → DISP | DISP | — | legno, vela #E8DFC9 | C·L |

### 4.7 Spiaggia e lidi

> **Stato (v0.11.0)**: fatte tutte, da E-59 a E-63, con torretta, pattino, doccia, bandiera, teli e castelli di sabbia (`tools/gen_spiaggia.py`). Ci sono solo nella stagione dei bagni. Nomi e colori dei lidi sono inventati.

| # | id | Nome | Dove e piazzamento | Riferimento reale | Misure | Forma | Interazioni | Palette | P·C |
|---|---|---|---|---|---|---|---|---|---|
| E-59 | `ombrellone_lido` | Ombrellone a spicchi | le 5 spiagge OSM: file parallele alla riva ogni 3 blocchi | spiagge di San Giuliano e Marausa [TP§5] | Ø200×230 → MB 1×1×3 (palo; la tela larga 32 px nella cella in alto) | MB | — | spicchi colorati | B·S |
| E-60 | `lettino` | Lettino prendisole | sotto gli ombrelloni | [oss.] | 190×70×35 → MB 2×1 | MB | siedi (posa sdraiata da verificare) | bianco, blu | B·S |
| E-61 | `sdraio` | Sedia a sdraio di tela a righe | spiagge, terrazze | [oss.] | 60×100×90 → 10×16×14 | J | siedi | legno, tela a righe | B·S |
| E-62 | `cabina_lido` | Cabina di legno a righe | ingresso dello stabilimento (uno in OSM) | [oss.] | 150×150×230 → MB 2×2×3 | MB | apri | bianco e azzurro | C·M |
| E-63 | `pedana` | Passerella di doghe sulla sabbia | dall'ingresso alla riva | [oss.] | 100×100×8 → 16×16×1 | J | — | legno grigio #A3998A | C·S |

### 4.8 Saline e fauna

> **Stato (v0.11.0)**: fatte tutte, da E-64 a E-70. Il fenicottero ha adulti e giovani, sette animazioni e il volo dello stormo; con lui, in più, il gabbiano reale. I cumuli (E-64, E-65) sono fatti con le scale e le mezze lastre del blocco di sale e con i coppi vecchi dei tetti, senza modelli nuovi. Le pale (E-69) sono un blocco con il suo renderer e non un'entità: girano secondo il vento del giorno (`Vento`) uguali per tutti, senza occupare il server. In più: il mucchietto di sale nelle caselle. Da fare: la pala in mano al salinaro (P-26).

| # | id | Nome | Dove e piazzamento | Riferimento reale | Misure | Forma | Interazioni | Palette | P·C |
|---|---|---|---|---|---|---|---|---|---|
| E-64 | `sale_pendio` | Fianco del cumulo di sale | cumuli accanto ai 7 mulini (oggi calcite) | i cumuli di sale [CS§3] | blocco con piano inclinato a 45° | J (rotazione libera) | — | sale | B·M |
| E-65 | `tegole_cumulo` | Tegole sul cumulo | metà dei cumuli, prima dell'inverno | «coprono i cumuli con tegole rosse» [CS§3] | lastra inclinata di tegole | J | — | terracotta | B·S |
| E-66 | `carriola_sale` | Carriola di legno | accanto ai cumuli | [oss.] | 150×60×60 → 24×10×10 (un blocco con elementi oltre il bordo) | J | — | legno, ferro | B·S |
| E-67 | `pala_sale` | Pala di legno del salinaro | appoggiata ai cumuli; in mano al salinaro | la raccolta a mano [CS§3] | 25×5×150 → OGG + J | OGG + J | — | legno chiaro | B·S |
| E-68 | `paratoia` | Paratoia di legno tra le vasche | argini delle 178 aree di salina [OSM] | l'acqua passa dalla fridda alle caure [CS§3] | 100×10×80 → 16×2×13 | J+ (aperta, chiusa) | usa: aprire (C) | legno scuro, ferro | C·S |
| E-69 | `vele_mulino` | Pale del mulino che girano | i 7 mulini (oggi bracci fissi di blocchi) | i mulini pompavano l'acqua [CS§3]; le pale nel paesaggio sonoro [TP§8, idea 27] | diametro 12 blocchi → ENT creata con il chunk | ENT (gira secondo il vento del giorno) | — | legno, tela bianca | B·L |
| E-70 | `fenicottero` | Fenicottero | vasche delle saline d'inverno | circa 1.200 fenicotteri d'inverno [TP§3] | alto 120 cm → ENT | ENT (animale pacifico) | — | rosa #F2A7B5, nero | C·L |

---

## 5. Personaggi

> **Stato (v0.11.0, 15 dicembre 2026):** fatti tutti i 34 personaggi (P-01…P-34) e i 28 accessori (A-01…A-28), con 25 oggetti in più che servivano; scritti e provati senza il gioco, da guardare in partita. Tecnica diversa da quella prevista qui sotto: al posto delle skin 64×64 sul corpo di Minecraft, i cittadini hanno un modello proprio (`tools/gen_cittadino.py`) con l'aspetto composto a strati su un foglio 128×64 (`tools/gen_aspetti.py`), perché nasi, capigliature, pance e gonne vere si vedono da lontano. Restano: la lenza del pescatore a riposo e la cartina al contrario del turista.

### 5.0 Regole

- La satira colpisce i **capi inventati**, mai i siciliani onesti: pescivendolo, salinaro, vigile, pensionati e signore dei balconi sono ritratti con affetto, non per far ridere di loro.
- **Nessuna somiglianza con persone reali**: niente volti presi da foto o da identikit di boss veri, niente accessori diventati famosi nelle foto dei latitanti (per esempio gli occhiali scuri da aviatore), niente santini o simboli religiosi sui capi, niente armi né sangue. Il maresciallo Lo Cascio ha lo stesso cognome di un attore palermitano: il personaggio non deve somigliargli.
- **Divise senza stemmi veri** (come già fa `gen_resident_skins.py`): niente fiamma dei Carabinieri, stemma della Polizia o emblema della Repubblica fedeli; colori e tagli generici.
- La **coppola** è un cappello tradizionale dei siciliani onesti: gli anziani la portano normale; solo Zu Gerlando ha la coppola gigante e storta che lo rende una caricatura.
- In **modalità scuola** i capi non compaiono.

**Tre livelli tecnici** (sezione 6.9): **SK** skin 64×64 sul modello del cittadino; **SK+A** skin con accessori, cioè oggetti in testa e in mano con il loro modello Blockbench (nessun codice di rendering nuovo) e, se serve, un layer per zaini e grembiuli; **ENT** modello caricaturale con le parti dell'umanoide più parti nuove, per i capi.

### 5.1 I capi delle quattro organizzazioni

| # | id | Personaggio | Silhouette e abiti | Accessori | Palette | Animazioni utili | Uso nel gioco | Forma | P·C |
|---|---|---|---|---|---|---|---|---|---|
| P-01 | `zu_gerlando_coppolone` | Zu Gerlando Coppolone, Fratellanza della Coppola Storta | basso e largo (1,58 m, scala 0,88), testa grossa, pancia tonda; abito di fustagno fuori moda, gilet abbottonato, camicia chiusa fino al collo, scarpe troppo lucide | coppola gigante inclinata di 25° che gli copre un occhio, con fascia rossa e spilla dorata (A-02); catena dell'orologio da taschino; stuzzicadenti | fustagno #6E4B2F, camicia #EEE3C8, rosso #B03A2E, ottone | si raddrizza la coppola, che torna storta; gonfia il petto; camminata dondolante; occhiata a destra e a sinistra | riunione delle famiglie sul lungomare, finali della carriera, foto stilizzata della Gazzetta; mai violenza | ENT | B·L |
| P-02 | `compare_saro_ventilatore` | Compare Saro Ventilatore, Consorzio dei Compari | alto e magro (1,92 m, scala 1,05), sempre sudato; completo di lino stropicciato, cravatta allentata, occhiali da lettura sulla fronte | ventaglio fatto con un capitolato d'appalto piegato (A-08), ventilatore a pile appeso al collo, cartellina «PROGETTO ESECUTIVO» vuota | lino #D9C9A3, blu #2E86C1, carta | si sventola in continuazione; stretta di mano a due mani; indica un cantiere che non c'è | l'incarico dell'«appalto», notizie del Consorzio, Piazza Vittorio Emanuele | ENT | B·M |
| P-03 | `don_ninni_bustarella` | Don Ninnì Bustarella, Signori della Busta | piccolo e rotondo (1,55 m), sorriso largo; cappotto color cammello anche d'agosto, con dodici tasche | buste gialle e bianche che spuntano da ogni tasca (A-09), sciarpa viola, timbro «RICEVUTO» | cammello #B08A5A, viola #7D3C98, busta #E9D27A | fa sparire una busta nel cappotto come un prestigiatore; saluta con due dita; pacca sulla spalla | gli incarichi della Busta, Via Ammiraglio Staiti | ENT | B·M |
| P-04 | `donna_concetta_cannolo` | Donna Concetta Cannolo, Famiglia del Cannolo Sovrano | matrona elegante (1,65 m più 25 cm di cotonatura arrotolata come un cannolo), occhiali a farfalla; tailleur color pistacchio con bordi canditi | borsetta a forma di cannolo (A-27), guantiera di cannoli che offre a tutti, orecchini grandi | pistacchio #93B05A, ricotta #F3EEDC, scorza #C46A2B, oro #D4AC0D | offre il cannolo a braccio teso e nessuno osa dire di no; guarda da sopra gli occhiali; si liscia la cotonatura | il personaggio femminile originale chiesto dalla roadmap (non Rosy Abate); lungomare nord | ENT | B·M |

### 5.2 I capi dei sette gruppi della provincia

Compaiono di rado (notizie «Dalla provincia», la macchina al confine del comune): bastano una skin e un oggetto simbolo. La zona non si nomina mai con un paese reale.

| # | id | Personaggio | Silhouette e abiti | Accessori | Palette | Animazioni utili | Uso nel gioco | Forma | P·C |
|---|---|---|---|---|---|---|---|---|---|
| P-05 | `mastro_nene_cazzuola` | Mastro Nenè Cazzuola, Costruttori della Prima Pietra | giacca buona sotto un gilet catarifrangente nuovo di zecca | elmetto mai graffiato (A-07), cazzuola d'oro (A-21), forbici giganti da inaugurazione | grigio cemento #9AA5B1, giallo elmetto | posa la prima pietra con un inchino e se ne va | notizie, lettera sigillata | SK+A | C·S |
| P-06 | `don_toto_pala` | Don Totò Pala, Padroni del Vento | capelli sempre spettinati, sciarpa che sventola anche al chiuso | modellino di pala eolica (A-19) | arancio #E59866, bianco | fa girare il modellino soffiandoci sopra | come sopra | SK+A | C·S |
| P-07 | `capitan_fofo_stiva` | Capitan Fofò Stiva, Marinai del Doppio Fondo | giaccone da marinaio, berretto da capitano troppo grande (A-06) | baule con un doppio fondo che si apre su un altro doppio fondo (A-23) | verde acqua #1ABC9C, blu, ottone | apre il baule e lo richiude in fretta | come sopra | SK+A | C·S |
| P-08 | `zu_ninu_modulo` | Zu Ninu Modulo, Mastri del Contributo | occhiali spessi, elastici alle maniche della camicia | pile di moduli, timbri in tutte e due le mani (A-22) | oliva #7D8C3C, carta | timbra senza sosta | come sopra | SK+A | C·S |
| P-09 | `don_peppi_martelletto` | Don Peppi Martelletto, Amici delle Aste | gilet a quadri, papillon | martelletto da banditore (A-20) | bordeaux #8E2C48 | batte il martelletto, «aggiudicato!», prima che qualcuno offra | come sopra | SK+A | C·S |
| P-10 | `compare_melo_sordina` | Compare Melo Sordina, Eredi del Silenzio | cappotto scuro abbottonato | cuffie antirumore e sordina da tromba al collo (A-24) | ardesia #5D6D7E | dito sulle labbra; si gira dall'altra parte | come sopra | SK+A | C·S |
| P-11 | `zio_vice_valigia` | Zio Vicè Valigia, Soci del Bonifico | impermeabile, cappello da viaggio, etichette dei viaggi | trolley che non si apre mai (A-18), carta d'imbarco | blu notte #2E4053 | trascina il trolley, guarda l'orologio | come sopra | SK+A | C·S |

### 5.3 La vita trapanese

| # | id | Personaggio | Silhouette e abiti | Accessori | Palette | Animazioni utili | Uso nel gioco | Forma | P·C |
|---|---|---|---|---|---|---|---|---|---|
| P-12 | `pescivendolo` | Il pescivendolo che abbannìa | grembiule di gomma, stivali bianchi, berretto di lana, maniche arrotolate | pesce in mano (A-10), bilancia (I-18) | stivali bianchi, grembiule #2D4A63 | abbannia (mani a imbuto, testa all'indietro, ritmo); alza il pesce per mostrarlo | le abbanniate dalle 7 alle 13:30 esistono già ([NPC_SIMULATION.md](../NPC_SIMULATION.md)) | SK+A | A·M |
| P-13 | `signora_del_panaru` | La signora che cala il paniere dal balcone | vestaglia a fiori, bigodini, ciabatte | il panaru, cesto di vimini legato a una corda (A-28) [Pan] | fiori #D26A8A, vimini | cala e tira su il cesto; chiama dall'alto («Picciò!») | scenetta su un balcone: il cesto scende all'ambulante o al giocatore che le porta il pane; simpatia e piccole commissioni | SK + ENT (cesto e corda) | B·L |
| P-14 | `pensionato_coppola` | U zu del circolo | coppola normale (A-01), gilet, bastone | carte siciliane in mano (A-15) | tweed #6B5A48, grigio, marrone | gioca a carte seduto, sbatte la carta («scopa!»), fa il *nzù* per dire no | circolo, panchine, il saluto «Sabbinirica» (esiste) | SK+A | A·M |
| P-15 | `pensionato_ragioniere` | Il ragioniere in pensione | giacca e cravatta anche d'estate | giornale piegato sotto il braccio (A-11) | blu, grigio | legge il giornale e commenta a voce alta | circolo, bar | SK+A | B·S |
| P-16 | `pensionato_pescatore` | Il pescatore a riposo | camicia a quadri, cappello di paglia (A-03) | lenza arrotolata | quadri rossi, paglia | racconta, con le mani, quanto era grande il pesce | panchine del porto, racconti della tonnara (esistono) | SK+A | B·S |
| P-17 | `ambulante_ape` | Il venditore ambulante con il motocarro | canottiera, cappellino, braccio fuori dal finestrino | motocarro con cassette (I-26) e altoparlante sul tetto | canottiera bianca, motocarro azzurro | guida a passo d'uomo e abbannia all'altoparlante | giro mattutino nelle vie; la signora del panaru lo chiama [Pan] | SK + variante del motocarro esistente | B·M |
| P-18 | `vigile_urbano` | Il vigile urbano | divisa blu, guanti bianchi | berretto bianco (A-04, da verificare per Trapani), fischietto, paletta (A-14), blocchetto delle multe | blu #23324F, bianco | dirige il traffico con le braccia, fischia, scrive la multa | incroci senza semaforo (precedenze in roadmap); la skin esiste | SK+A | A·S |
| P-19 | `parroco` | Il parroco | talare nera o clergyman | breviario | nero, bianco | saluta i fedeli all'uscita, apre il portone della chiesa; nessun gesto sacro in chiave comica | messa domenicale, campane (esistono) | SK+A | B·S |
| P-20 | `maresciallo_lo_cascio` | Il maresciallo Lo Cascio | uniforme scura con la banda rossa sui pantaloni, senza stemmi veri; baffi grigi, occhiali | berretto scuro con visiera (A-05), fascicolo, tazzina di caffè | blu notte #1C2333, rosso #A3262A, grigio | tamburella sul fascicolo; si toglie gli occhiali per dire una cosa seria | oggi scrive al telefono; in caserma per «Il primo turno» e la chiusura delle indagini | SK+A | B·M |
| P-21 | `giornalista` | Il giornalista della Gazzetta della Falce | gilet a tasche, camicia, tesserino «STAMPA» generico | taccuino e penna (A-12), macchina fotografica (A-13) | beige, blu | prende appunti, fotografa con il lampo | inchieste, indagini, redazione | SK+A | B·S |
| P-22 | `avvocato` | L'avvocato | completo grigio, toga sul braccio quando va in tribunale | borsa di pelle consumata piena di fascicoli (A-17) | grigio, marrone, toga nera | apre la borsa, gesticola in aula | fermo e processo (esistono) | SK+A | B·S |
| P-23 | `turista_crocierista` | Il turista della crociera | cappello di paglia a tesa larga (A-03), naso scottato, sandali con i calzini | macchina fotografica (A-13), cartina aperta al contrario | colori vivaci, calzini bianchi | fotografa tutto, gira la cartina | giornate di crociera (61 approdi nel 2025) [TP§3]; le otto skin dei turisti esistono | SK+A | B·S |
| P-24 | `studente` | Lo studente | felpa, cuffie, zaino enorme | zaino (layer), telefono | colori vivaci | cammina guardando il telefono | doposcuola, corteo del 21 marzo (esiste) | SK+A | C·S |
| P-25 | `pescatore` | Il pescatore | cerata gialla, stivali, berretto di lana | rete sulla spalla, cassetta (E-48) | giallo cerata, blu | rema (esiste); rammenda la rete seduto sul molo (E-54) | pescherecci all'alba (esistono) | SK+A | A·S |
| P-26 | `salinaro` | Il salinaro | cappello di paglia (A-03), camicia bianca a maniche lunghe, pantaloni arrotolati; piedi nudi o stivali da verificare | pala di legno (E-67), cesto del sale (A-25) | bianco, paglia, pelle abbronzata | spala il sale, porta il cesto sulla spalla, copre il cumulo con le tegole | raccolta di luglio e agosto (idea 9 dello studio [CS§7]); oggi usa la skin del pescatore | SK nuova + A | A·M |
| P-27 | `barista` | Il barista | camicia bianca, gilet nero, panno sulla spalla | tazzina e piattino, bricco del latte | bianco, nero | batte il filtro, serve il caffè sul banco | vendita al bar (esiste, coperta dall'autotest) | SK (esiste) + animazioni | A·S |
| P-28 | `nonna_guantiera` | La nonna con la guantiera | vestito scuro elegante, capelli grigi cotonati, borsetta | guantiera (I-13) | blu notte, oro | porge la guantiera, pizzica la guancia | pranzo dalla mamma, domeniche | SK+A | B·S |
| P-29 | `zu_al_fresco` | U zu che prende il fresco | canottiera, pantofole, seduto davanti alla porta la sera d'estate | sedia impagliata (I-54), ventaglio di carta | bianco, paglia | si sventola, saluta chi passa | scenetta serale nei vicoli (l'uso a Trapani è da verificare) | SK + sedia | B·S |
| P-30 | `caliaro` | Il venditore di calia e simenza | grembiule, coppola | banchetto con coni di carta, ceci tostati e semi [Calia] | marrone, carta | riempie i coni, abbannia | feste di Sant'Alberto e della Madonna | SK + banchetto (MB) | C·M |
| P-31 | `bandista` | Il suonatore della banda | divisa generica della banda, berretto con visiera | tromba, clarinetto o grancassa (A-16) | blu e oro | suona camminando a passo lento | processione della Madonna con la banda (esiste) | SK+A | B·M |
| P-32 | `volontario_antiracket` | Il volontario di «Spalla a Spalla» | maglietta dell'associazione con il simbolo inventato (due spalle stilizzate) | cartellina, rotolo di adesivi | verde, bianco | consegna un opuscolo, attacca un adesivo | accompagnare chi denuncia, adesivi all'alba (esistono) | SK+A | B·S |
| P-33 | `volontario_cooperativa` | Il volontario del bene confiscato | maglietta della cooperativa, guanti da lavoro | cassetta degli attrezzi, pennello | arancio, blu | dipinge, porta scatoloni | lavori e apertura dei beni confiscati (i volontari esistono) | SK+A | B·S |
| P-34 | `massaro` | Il portatore della vara | abito scuro e guanti bianchi da verificare con i ceti; nessuna caricatura, nessun simbolo sacro | — | nero, bianco | il passo dell'annacata (esiste, in astratto) | processioni (esistono) | SK | C·S |

### 5.4 Accessori dei personaggi

Si misurano sulla testa stilizzata (8×8×8 px) e sulla mano, non in centimetri reali. Sono modelli d'oggetto Java Block/Item con il `display` giusto: `head` per quelli in testa, `thirdperson_righthand` per quelli in mano, `gui` per l'inventario. Sono oggetti senza ricetta, dati ai personaggi dal server.

| # | id | Nome | Chi lo usa | Dove | Misure (px) | Palette | P·C |
|---|---|---|---|---|---|---|---|
| A-01 | `coppola` | Coppola di panno | pensionati, anziani, caliaro | testa | 9×2,5×10, visiera 9×1×3 | tweed #6B5A48 | A·S |
| A-02 | `coppola_storta` | Coppola gigante storta con fascia rossa e spilla | Zu Gerlando | testa (o parte del modello) | 12×4×13, inclinata di 25° | fustagno, rosso #B03A2E, oro | B·S |
| A-03 | `cappello_paglia` | Cappello di paglia a tesa larga | salinaro, turista, pescatore a riposo | testa | cupola 9×3×9, tesa 14×1×14 | paglia | B·S |
| A-04 | `berretto_vigile` | Berretto bianco del vigile, generico | vigile urbano | testa | 9×3×9, visiera 9×1×3 | bianco, nero | B·S |
| A-05 | `berretto_carabiniere` | Berretto scuro con visiera, senza fregio vero | maresciallo, carabinieri | testa | 9×3×9 | blu notte, rosso | B·S |
| A-06 | `cappello_capitano` | Berretto da capitano troppo grande | Capitan Fofò | testa | 11×3×11 | blu, oro | C·S |
| A-07 | `elmetto_cantiere` | Elmetto da cantiere lucido | Mastro Nenè | testa | 10×4×10 | giallo, grigio | C·S |
| A-08 | `ventaglio_capitolato` | Ventaglio fatto con un capitolato piegato | Compare Saro | mano | 8×1×6 a raggiera | carta, timbri blu | B·S |
| A-09 | `busta` | Busta di carta | Don Ninnì | mano | 5×0,5×3 | giallo #E9D27A | B·S |
| A-10 | `pesce_in_mano` | Pesce (sarda, triglia, polpo) | pescivendolo, pescatore | mano | 2×1×8 | argento, rosso, viola | A·S |
| A-11 | `giornale` | Giornale piegato | ragioniere, edicolante | mano | 5×0,5×7 | carta, titoli scuri | B·S |
| A-12 | `taccuino_penna` | Taccuino e penna | giornalista | mano | 3×0,5×4 | nero, carta | B·S |
| A-13 | `macchina_fotografica` | Macchina fotografica | giornalista, turista | mano | 4×3×3 | nero, metallo | B·S |
| A-14 | `paletta_vigile` | Paletta del vigile | vigile | mano | 3×1×9, disco Ø3 | bianco, rosso | B·S |
| A-15 | `carte_siciliane` | Ventaglio di carte siciliane | pensionati | mano | 4×0,5×3 | carte | B·S |
| A-16 | `strumento_banda` | Tromba, clarinetto o grancassa | bandista | mano | tromba 2×2×8, grancassa Ø8×4 | ottone, legno | B·M |
| A-17 | `borsa_avvocato` | Borsa di pelle con i fascicoli | avvocato | mano | 7×2×5 | cuoio #7A4E2C | B·S |
| A-18 | `trolley` | Trolley | Zio Vicè | mano | 7×4×10 + maniglia | blu notte | C·S |
| A-19 | `modellino_pala` | Modellino di pala eolica | Don Totò | mano | 1×1×8 + pale 6 | bianco | C·S |
| A-20 | `martelletto` | Martelletto da banditore | Don Peppi | mano | 1×1×5, testa 2×2×3 | noce | C·S |
| A-21 | `cazzuola_oro` | Cazzuola d'oro | Mastro Nenè | mano | 3×0,5×5 | oro, legno | C·S |
| A-22 | `timbro` | Timbro | Zu Ninu | mano | 2×2×3 | legno, gomma | C·S |
| A-23 | `baule_doppio_fondo` | Baule con il doppio fondo | Capitan Fofò | mano | 8×5×6 | legno, ottone | C·S |
| A-24 | `cuffie_sordina` | Cuffie antirumore | Compare Melo | testa | 10×4×4 | grigio | C·S |
| A-25 | `cesto_sale` | Cesto del sale | salinaro | mano o spalla | 6×6×5 | vimini, sale | B·S |
| A-26 | `ventaglio_carta` | Ventaglio di carta | zu al fresco | mano | 6×1×5 | carta, legno | C·S |
| A-27 | `borsetta_cannolo` | Borsetta a forma di cannolo | Donna Concetta | mano | 6×3×3 | scorza, ricotta | B·S |
| A-28 | `panaru` | Panaru con la corda | signora del balcone | entità propria | cesto 8×6×8 | vimini | B·L |

**Fonti del catalogo (sezioni 3, 4 e 5):** [QdS] https://qds.it/illuminazione-pubblica-trapani-si-rifa-look/ · [Bal-SP] https://www.balarm.it/Jg4q · [Bal-TA] https://www.balarm.it/news/a-trapani-ci-sono-dei-balconi-a-forma-fallica-la-storia-dei-vecchi-bordelli-della-citta-170184 · https://www.italia.it/it/sicilia/trapani/corso-vittorio-emanuele · [Pan] https://www.lasicilia.it/gallery/-lo-dico/1131286/li-vanniati-voci-e-suoni-di-strada-di-sicilia.html · https://catania.liveuniversity.it/2021/09/30/antichi-mestieri-siciliani-scomparsi/ · [Carte] https://www.balarm.it/news/ogni-figura-delle-carte-siciliane-ha-un-significato-vi-diciamo-qual-e-seme-per-seme-141920 · https://catania.liveuniversity.it/2020/08/28/storia-carte-siciliane/amp/ · [Leva] https://www.linkiesta.it/2023/11/ottantacinque-anni-storia-espresso/ · [Cem] https://iris.unipa.it/handle/10447/665896 · [Ant] https://www.1stdibs.com/it/arredi/altri-arredi-e-oggetti-da-collezione/arredi-camera-da-letto/letti-e-giroletti/letto-singolo-grande-in-ferro-antico-del-primo-ottocento-italiano-con-dipinti-a-mano/id-f_31087222 · https://noleggio.dimanoinmano.it/en/cp218819/antiquariato/letti-e-testate/letto-in-ferro-battuto · [T] https://www.certifico.com/news/rivendite-ordinarie-tabacchi-adm · https://lexpress-franchise.com/it/notizie/come-aprire-tabacchino/ · [CdS] https://www.motorimagazine.it/regolamento-codice-della-strada/articolo-80/ · https://leggeinchiaro.it/articolo-80-regolamento-codice-strada/ · [Calia] https://www.gamberorosso.it/notizie/ricette/calia-ceci-tostati-street-food-feste-siciliane/ · raccolta porta a porta: documenti del Comune su https://comune.trapani.it · foto di riferimento: https://commons.wikimedia.org/wiki/Category:Trapani · le fonti degli studi [CULTURA_SICILIANA.md](CULTURA_SICILIANA.md), [TRAPANI.md](TRAPANI.md), [MAFIA_E_ANTIMAFIA.md](MAFIA_E_ANTIMAFIA.md) · dati: `reports/city-coverage-report.md`, `Faction.java`, `ProvincialGroup.java`, [FACTIONS.md](../FACTIONS.md).

---

## 6. Pipeline Blockbench → mod

### 6.1 Scegliere il formato

| Cosa | Formato Blockbench | File nella mod | Codice |
|---|---|---|---|
| Arredo fisso fino a 3×3×3 blocchi | Java Block/Item, versione 1.21.11 | `blockstates/<id>.json`, `models/block/<cat>/<id>.json`, `items/<id>.json`, `textures/block/<cat>/<id>.png` | blocco orientabile (6.4) e il suo oggetto |
| Arredo con stati (aperto, acceso, moduli) | Java Block/Item, un modello per stato o per modulo | blockstate con `variants` o `multipart` | proprietà del blocco (6.6) |
| Arredo più grande di un blocco (letto, divano, edicola, portone) | un progetto con un gruppo per cella, esportato come più modelli | un modello per parte, oggetto `composite` | blocco a più parti (6.5) |
| Pezzo che si muove o cambia contenuto | Modded Entity per le parti mobili, Java Block per la base | modello di blocco + layer dell'entità | block entity e renderer (6.8) |
| Oggetto in testa o in mano | Java Block/Item con il display | `items/<id>.json`, `models/item/<id>.json` | oggetto; slot della testa o della mano del cittadino |
| Personaggio con proporzioni diverse | Modded Entity, UV a scatola, 64×64 o 128×128 | `textures/entity/personaggi/<id>.png` e codice | `LayerDefinition`, modello e renderer (6.9) |
| Animazione di un personaggio | Modded Entity, scheda Animate | classe Java con le `AnimationDefinition` | `bake` e `apply` (2.7) |
| Pezzo enorme o unico (schifazzo, fontana monumentale) | Java Block/Item come modello d'oggetto | modello d'oggetto | `item_display` creato con il chunk (2.9) |

### 6.2 Dalla misura al modello

1. **Scheda del modello** (in testa al progetto `.bbmodel`, nel campo delle note): id, misure reali in cm e in px, foto di riferimento (link, mai copiate nella texture), palette, forma, interazioni.
2. **Progetto**: formato giusto; per Java Block la versione del formato 1.21.11; risoluzione delle texture a 16 px per blocco (64×64 o 128×128 per un atlante con più parti); nomi degli elementi in italiano (`seduta`, `schienale`, `gamba_ant_sx`).
3. **Modellazione**: prima i volumi con le misure vere, poi i dettagli. Rotazioni libere solo dove servono davvero (schienali inclinati, gambe a sciabola); niente elementi più sottili di 0,5 px; niente facce sovrapposte sullo stesso piano (sfarfallano).
4. **Texture**: dipinte con la palette comune, luce dall'alto, da 3 a 5 toni per materiale, bordi un po' più scuri; niente rumore casuale come unica finitura; densità di 16 px per blocco; trasparenze solo dove servono (vetri, foglie, pizzi).
5. **Display**: `gui` (rotazione 30, 225, 0 e scala 0,625 come i blocchi vanilla, più piccola per i pezzi alti), `ground`, `fixed`, `thirdperson_righthand`, `head` per gli accessori, `on_shelf`.
6. **Salvataggio**: il `.bbmodel` con le texture incorporate va in `art/blockbench/<feature>/<id>.bbmodel` (sorgente sotto controllo, come i veicoli di oggi).
7. **Esportazione**: JSON del modello e PNG delle texture nelle cartelle della 6.3; per le entità il `.java` da adattare (2.6).
8. **Controllo**: validatore dei file, anteprima, screenshot in gioco (6.11).

Con il plugin MCP collegato, i passi 2–7 si fanno con `create_project`, `place_cube`, `add_group`, `create_texture`, gli strumenti di pittura, `set_display_transform`, `capture_screenshot` (tre angoli) ed `export_model` verso un percorso locale; le scelte e la revisione restano umane.

### 6.3 Cartelle nella nostra struttura

Una nuova feature `arredi` possiede i blocchi, le block entity e il sedile; dipende solo da `core`. `world` dipende da `arredi` per piazzarli, `residents` per farci sedere i cittadini. Il grafo di [ARCHITECTURE.md](../ARCHITECTURE.md) diventa `core ← arredi ← world ← residents ← …`. `SeatEntity` si sposta da `residents` ad `arredi`.

```
art/blockbench/arredi/<id>.bbmodel            sorgenti Blockbench (texture incorporate)
art/blockbench/personaggi/<id>.bbmodel
src/features/arredi/main/java/it/trapanimafia/arredi/        TrapaniBlocks, ArredoBlock, SedutaBlock, ...
src/features/arredi/main/resources/assets/trapani_mafia/
    blockstates/<id>.json
    models/block/<categoria>/<id>.json        categorie: arredi, negozi, strada, facciate, porto, saline, chiesa
    models/item/<id>.json                     solo per gli oggetti che non sono blocchi (accessori)
    items/<id>.json
    textures/block/<categoria>/<id>.png (+ .png.mcmeta per le animate)
    textures/item/<id>.png
src/features/arredi/main/resources/data/trapani_mafia/
    loot_table/blocks/<id>.json
    tags/block/sedute.json, ringhiere_balcone.json, pali_semaforo.json
src/features/arredi/main/lang/it_it.json, en_us.json, scn_it.json
src/features/arredi/client/java/...           renderer dei block entity
src/features/arredi/test/java/...             test dei file e dei piani
src/features/residents/client/resources/assets/trapani_mafia/textures/entity/personaggi/<id>.png
src/features/residents/client/java/...        modelli e renderer dei personaggi
```

### 6.4 Registrare un blocco orientabile con la sua forma e il suo oggetto

Schema, da verificare compilando; usa solo nomi controllati con `javap` sulla 26.4 (sezione 2.11). Nella 26.4 i blocchi **non** dichiarano `codec()` e i suoni sono chiavi di `BlockSoundSets`.

```java
/** Registro dei blocchi della mod: ogni blocco ha il suo oggetto nella scheda creativa. */
public final class TrapaniBlocks {
	public static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, TrapaniIds.id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(props.setId(key)));
		TrapaniItems.register(name, p -> new BlockItem(block, p), new Item.Properties().useBlockDescriptionPrefix());
		return block;
	}
}

/** Un mobile che guarda verso chi lo posa; la forma si disegna rivolta a nord. */
public class ArredoBlock extends HorizontalDirectionalBlock {
	private final Map<Direction, VoxelShape> shapes;

	public ArredoBlock(BlockBehaviour.Properties props, VoxelShape northShape) {
		super(props);
		this.shapes = Shapes.rotateHorizontal(northShape);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return shapes.get(state.getValue(FACING));
	}
}

// in ArrediFeature.onInitialize(); SedutaBlock è un ArredoBlock con l'altezza della seduta
// e con useWithoutItem che fa sedere il giocatore (6.7)
SEDIA_IMPAGLIATA = TrapaniBlocks.register("sedia_impagliata",
		p -> new SedutaBlock(p, Shapes.or(Block.box(3, 0, 3, 13, 7, 13), Block.box(3, 7, 12, 13, 14, 13)), 7 / 16.0),
		BlockBehaviour.Properties.of().strength(1.0f).sound(BlockSoundSets.WOOD).noOcclusion());
```

File che accompagnano ogni blocco:

- **Blockstate** `blockstates/sedia_impagliata.json`: `facing=north` senza rotazione, `east` con `"y": 90`, `south` con `"y": 180`, `west` con `"y": 270` (il modello si disegna con il fronte verso nord).
- **Modello**: `"parent": "minecraft:block/block"`, `"ambientocclusion": false` per i pezzi sottili, le texture con il loro nome (`"paglia"`, `"legno"`, `"particle"`), gli elementi; dove serviva `"shade": false` si scrive `"shade_direction_override": "up"`; i vetri si scrivono `{"sprite": "trapani_mafia:block/negozi/vetro_vetrina", "force_translucent": true}`; le rotazioni nella forma `{"origin": [8, 8, 12.5], "x": -8}`.
- **Oggetto** `items/sedia_impagliata.json`: `{"model": {"type": "minecraft:model", "model": "trapani_mafia:block/arredi/sedia_impagliata"}}`.
- **Loot table** `data/trapani_mafia/loot_table/blocks/sedia_impagliata.json`: tipo `minecraft:block`, un pool con l'oggetto e la condizione `minecraft:survives_explosion`.
- **Traduzioni**: `block.trapani_mafia.sedia_impagliata` = «Sedia impagliata» (it), «Rush-seat chair» (en), «Seggia 'mpagghiata» (scn, da far verificare).
- **Tag** dove serve (6.7).
- **Proprietà**: `noOcclusion()` per tutto ciò che non è un cubo pieno; `lightLevel(...)` per i pezzi che fanno luce; `pushReaction(PushReaction.BLOCK)` per i multiblocchi; la forma di collisione segue il volume vero (seduta e schienale per la sedia, tutto il bancone).

### 6.5 Blocchi da più celle

Come la porta e il letto vanilla: una proprietà `parte` (per esempio `sinistra`/`destra`, `sotto`/`sopra`), il controllo che tutte le celle siano libere quando il giocatore posa il pezzo, la rottura di tutte le parti insieme, la loot table solo sulla parte principale. L'oggetto è un `composite` con la seconda metà spostata da `transformation` (come `items/red_bed.json`). Il generatore scrive ogni parte nella sua cella: un pezzo a cavallo di due chunk si completa quando nasce il secondo, come i mulini di oggi.

### 6.6 Stati che cambiano

Aperto e chiuso, acceso e spento, socchiuso: una proprietà del blocco e un modello per valore. Quando li cambia il server (persiane in controra e con lo scirocco, saracinesche con gli orari dei negozi, lampioni al tramonto) si fa come `TrafficLights`: solo nei chunk vicini ai giocatori, a piccoli lotti per tick, con `Block.UPDATE_CLIENTS`, e mai nei lotti dei giocatori protetti dal sistema delle case.

### 6.7 Sedersi: il sistema delle panchine allargato

- **Tag** `trapani_mafia:sedute` con tutte le sedute nuove **e** `minecraft:dark_oak_stairs`, così le panchine dei chunk già generati continuano a funzionare.
- `CittadinoEntity.sitOn` e `CittadinoGoals` controllano il tag invece di `StairBlock`; l'altezza della seduta viene dal blocco (`SedutaBlock.seatHeight`, 7/16 per la sedia) invece del mezzo blocco fisso; la formula dei fianchi resta: `y = piano + altezza seduta − 0,58 × statura`.
- **Giocatori**: `useWithoutItem` di `SedutaBlock` crea un `SeatEntity` all'altezza giusta e fa salire il giocatore; ci si alza accovacciandosi; il sedile sparisce quando è vuoto, come oggi.
- **Cittadini agli interni**: un nuovo obiettivo «siediti al tavolo» per bar, trattorie e circolo, preso da `SitOnBench`, con i posti a sedere che il piano degli interni conosce (7.2).
- **Cuscino vanilla**: utile come decorazione colorata su panche e sedie dei giocatori; per i cittadini non si usa finché non si verifica che un mob ci possa salire.

### 6.8 Block entity e renderer

Per i pochi pezzi della sezione 2.5: tipo creato con `FabricBlockEntityTypeBuilder`; renderer registrato in `BuiltInClientRegistries.BLOCK_ENTITY_RENDERER`; stato di rendering con solo i dati necessari (angolo delle pale, righe di testo); `getViewDistance` basso (32 blocchi per le targhe, 48 per il ventilatore). Se il generatore posa un pezzo con block entity scrive anche il suo NBT con `setBlockEntityNbt`, come fa oggi per i cartelli.

### 6.9 Personaggi

1. **Skin** (SK): disegnate da `tools/gen_resident_skins.py` (aggiungendo indici oltre il 127 in `Appearance`) o dipinte in Blockbench sul modello del giocatore; il secondo strato serve per colletti, cravatte e bigodini.
2. **Accessori** (SK+A): modelli d'oggetto con il display `head` o `thirdperson_righthand`; il server mette l'oggetto nello slot del cittadino con probabilità di caduta zero; niente codice di rendering, perché `HumanoidMobRenderer` ha già i layer. Per zaini e grembiuli in rilievo si aggiunge un layer al renderer dei cittadini.
3. **Caricature** (ENT): partire da un modello base umanoide in `art/blockbench/personaggi/umanoide_base.bbmodel` con perni e nomi di `HumanoidModel` (si può generare con uno script simile a `export_bbmodel.py`), poi aggiungere pancia, cotonatura, coppola come parti figlie. Esportare il `LayerDefinition`, registrarlo con `ModelLayerRegistry`, e far scegliere il modello al renderer secondo l'aspetto (indici dei personaggi speciali). I capi non sono residenti del censimento: li fanno comparire le scene (riunione, finali, catture) con un'entità `personaggio` che non viene salvata, come i cittadini.
4. **Animazioni**: in Blockbench sulle parti dell'umanoide, esportate in Java; cicli brevi (da 1 a 3 secondi), chiavi a multipli di 0,05 s (un tick). Gesti ricorrenti come sventolarsi o abbanniare si possono fare anche in `setupAnim` con un seno.

### 6.10 Strumenti da aggiungere (proposte)

- `tools/check_models.py`: controlla ogni blocco e oggetto della mod: blockstate, modello, definizione dell'oggetto, traduzioni in it ed en, loot table; elementi tra −16 e 32; nessun campo `shade`; texture esistenti e di lato multiplo di 16; numero di elementi sotto il tetto (6.12); id in snake_case. Lo stesso controllo, scritto in Java, può diventare un test JUnit.
- `tools/render_previews.py`: produce `reports/arredi-preview.png` e `reports/personaggi-preview.png` (una griglia di vedute), con il server MCP senza interfaccia o con gli screenshot di Blockbench.
- `tools/export_bbmodel.py` esteso con il modello base umanoide per i personaggi.

### 6.11 Come testarli

- **Test JUnit senza avviare il gioco**: `ArrediAssetsTest` legge i JSON da `src/features/arredi/main/resources` (come `BundledCityDataTest` legge i dati inclusi) e fa i controlli di `check_models.py`; `InteriorPlannerTest` sui dati della città: ogni bar vicino al Corso ha bancone, macchina e almeno due tavolini, niente davanti alla porta o sulla scala, tutto dentro il lotto, le sedie guardano il tavolo, stesso risultato a ogni esecuzione; `ExteriorPlanTest`: distanze tra i lampioni, persiane solo accanto alle finestre, niente sulla carreggiata, bitte sul bordo delle banchine.
- **Autotest nel client** (`runAutotestCity`, da lanciare solo quando non ne gira un altro): nuovi passi con screenshot numerati dopo quelli di oggi: bar arredato con il barista dietro il bancone; il Corso di notte con lampioni e lanterne accesi (livello di luce misurato); balconi e persiane, poi le persiane chiuse con `/trapani meteo scirocco`; mercato del pesce; un giocatore seduto su una sedia all'altezza giusta e poi in piedi; un cittadino seduto alla panchina nuova (il passo 24 controlla il tag); Zu Gerlando che si raddrizza la coppola.
- **Anteprime**: le griglie in `reports/` da guardare con lo strumento di lettura delle immagini, come oggi `items-preview.png`.
- **Revisione a occhio**: ogni modello visto a 2, 8 e 24 blocchi, di giorno e di notte, accanto a un cittadino per le proporzioni, e confrontato con la foto di riferimento.

### 6.12 Regole di qualità

1. **Nessun segnaposto primitivo nei contenuti nuovi**: se il modello non c'è, il pezzo non si posa; meglio uno spazio vuoto che un blocco vanilla che fa finta di essere un mobile. I segnaposto di oggi restano finché la tabella 1.4 non è tutta sostituita.
2. **Proporzioni vere**: misure reali convertite in px; controllo accanto a un cittadino.
3. **Silhouette leggibile** a 8 e a 24 blocchi; i dettagli sotto il pixel stanno nella texture, non nella geometria.
4. **Texture curate**: dipinte, con luce e ombra, palette comune, nessun colore piatto pieno, nessun rumore casuale come unica finitura, densità di 16 px per blocco.
5. **Niente marchi, loghi, stemmi veri** e niente testi di aziende reali sui modelli; i nomi reali dei negozi restano solo nelle insegne generate dai dati.
6. **Luce controllata di notte** per ogni pezzo che fa luce.
7. **Prestazioni**: al massimo 40 elementi per gli arredi comuni e 120 per quelli rari; renderer solo dove servono; trasparenze solo dove servono; entità e display sotto i tetti della sezione 7.5.
8. **Rispetto**: chiese, edicole e processioni senza immagini sacre; personaggi satirici solo tra i capi.
9. **Ogni modello passa**: validatore, anteprima, screenshot in gioco di giorno e di notte, revisione del proprietario del progetto.

---

## 7. Piazzamento automatico nel generatore

### 7.1 Principi

- Il generatore resta una **funzione pura** dei dati e della posizione del chunk. I piani di piazzamento si calcolano per lotto o per elemento della città, una volta, e si tengono in cache come `Benches.of(data, index)`; ogni chunk scrive solo le celle che gli appartengono.
- **Determinismo**: le varianti (colore delle tovaglie, disegno delle cementine, persiane aperte o chiuse) le sceglie `CityHash` dal seme del lotto e dal piano, così lo stesso lotto ha gli stessi mobili in ogni mondo.
- **Mai sopra le costruzioni dei giocatori**: si scrive solo alla nascita del chunk, come oggi.
- **Tempo**: oggi un chunk costa 1,3–1,4 ms in media; con interni ed esterni nuovi l'obiettivo è restare sotto i 2 ms in media, misurati con `/trapani performance`.

### 7.2 Interni: il piano `InteriorPlan`

Nuova classe in `world`, pura e coperta da test.

1. **Celle e zone vietate**: per ogni lotto con la porta, le celle del lotto per ogni piano; vietate le celle della scala a chiocciola (`stairStep`) con il pianerottolo e due celle davanti alla porta; nella fila subito dietro le vetrine del piano terra solo pezzi bassi (tavolini, banchi del pesce), mai scaffali che coprono il vetro.
2. **Tipo di allestimento**: dal luogo con nome la cui porta più vicina è questa (la stessa regola di `nearestDoor` usata per le insegne); altrimenti dal tipo di edificio (abitazione, ufficio, scuola, chiesa); altrimenti magazzino (qualche cassetta, niente di più).
3. **Ancora**: il pezzo principale (bancone, banco, scaffali) contro una parete laterale piena, dalla terza cella dopo la porta. Il posto del commerciante è la fila dietro il bancone: va passato ai residenti (`PlaceBook`) perché il commerciante in servizio stia lì.
4. **Satelliti**: i pezzi che stanno sopra un'ancora (macchina sul bancone, bilancia sul banco) o accanto (vetrina in testa al bancone, cassa vicino alla porta).
5. **Tavoli e sedute**: tavolini nelle celle libere vicino alle vetrine, da due a quattro sedie rivolte al tavolo, una cella di passaggio tra un tavolo e l'altro; nelle trattorie a griglia ogni tre celle. Le sedute vanno nella lista dei posti a sedere del lotto.
6. **Riempitivi** (vasi, quadri, trecce d'aglio, ventilatore, lampadario): al massimo tre per piano, mai sui passaggi.
7. **Controllo finale**: da ogni sedia e dal posto del commerciante si deve arrivare alla porta (ricerca in ampiezza sulle celle libere); altrimenti si toglie il pezzo che chiude il passaggio.
8. **Piani alti**: un appartamento per piano finché non ci sono le stanze; poi le stanze con tramezzi e porte interne (I-64).

| Luogo (numero nella regione generata) | Allestimento | Pezzi |
|---|---|---|
| bar 26, caffè 73, gelaterie 14, pasticcerie 10 | bar | I-01, I-02, I-03, I-04 o I-07, I-06, I-08, I-09, 2–4 × I-10 con I-11 o I-54, I-66 |
| panifici 17 | panificio | I-15, I-16, I-18, I-19, I-17 nei lotti profondi |
| pescherie 9 | pescheria | 2–3 × I-20, I-21, E-48, I-18 |
| macellerie 11 | macelleria | I-22, I-23, I-18 |
| fruttivendoli 11, mercati 3 | frutta e verdura | I-26 a gradoni, I-18 |
| alimentari 25, salumerie 8, supermercati 42 | alimentari | I-25, I-24, I-09 |
| tabaccherie 25 | tabaccheria | I-27, I-28 |
| farmacie 34 | farmacia | I-29, I-30 nel centro storico |
| ferramenta 9 | ferramenta | I-31, I-32 |
| parrucchieri 5, estetica 8 | barbiere | I-33, I-34 |
| ristoranti 144, friggitorie 32 | trattoria | I-37 a griglia con I-54, I-43 in uno su due, I-44 se pizzeria, I-05 nelle friggitorie |
| gioiellerie 14, artigiani 16 | bottega | I-36, I-35 nel centro storico |
| uffici comunali 6 | uffici | I-67, I-68, I-69, I-70, I-71 |
| tribunale 1 | aula | I-72, I-73, I-74, I-75, I-76 |
| caserme e commissariati 14 | caserma | I-77, I-78, I-79, I-80; la cella resta quella di `Custody` |
| biblioteche 10, scuole 21 | biblioteca, scuola | I-87, I-88, I-89 |
| luoghi di culto 66 | chiesa (dopo la revisione) | I-91, I-92, I-93, I-94, I-95 |
| nessun tag: circolo | uno per quartiere storico | I-45 con I-54, I-46, I-47, I-48 |
| nessun tag: redazione, antiracket | un ufficio senza nome reale ciascuno | I-82, I-83, I-84; I-85, I-86 |
| beni confiscati (`ConfiscationPlanner`) | secondo la fase e l'uso | doposcuola I-88, I-89; biblioteca I-87; centro anziani I-45; sportello I-85 |
| abitazioni | appartamento | I-50, I-51, I-52, I-53, 4 × I-54, I-55, I-56, I-57, I-58, I-59, I-60, I-61, I-62, I-66 |

### 7.3 Esterni

| Fonte dei dati | Modello | Regola | Oggi |
|---|---|---|---|
| panchine OSM (74) | E-06, E-07 sulle mura | stesse celle e stessa direzione di `Benches` | scale e botole |
| vie della città nuova con marciapiede | E-04 | sul ciglio della carreggiata ogni 25–30 blocchi, a lati alterni; la testa nella cella sopra la carreggiata | muretto e lanterna |
| centro storico, vie pedonali e piazze | E-01 | ogni 18–25 blocchi lungo l'asse; nelle piazze lungo i bordi | come sopra |
| vicoli larghi meno di 6 m | E-02 | sulle facciate a 3 m, ogni 12 blocchi, a lati alterni | nessuna luce |
| porto e Piazza Vittorio Emanuele | E-03 | lungo le banchine e attorno alla piazza | — |
| balconi (`balconies`) | E-20 o E-22 con E-21; E-08 su un balcone su tre; E-34 su uno su dieci | centro storico: petto d'oca; altrove: ringhiera dritta | lastra e sbarre |
| finestre delle case (`windowColumn`) | E-23 | ai lati di ogni finestra, non su chiese e monumenti; 70% aperte | — |
| porte (`isDoor`) | E-24 nei palazzi storici con almeno tre piani, E-25 altrove; E-28 accanto ai portoni; E-29 accanto a ogni porta | — | porta di abete |
| vetrine del piano terra commerciale | E-26 nella cella davanti al vetro; E-27 su bar e caffè, uno su due | — | vetro |
| insegne (`signs`) | E-38 per le farmacie, E-39 per le tabaccherie, E-40 per bar e alberghi | accanto alla porta a 3 m, perpendicolari alla facciata; l'insegna con il nome resta | cartelli vanilla |
| targhe delle vie (terzo caso di `signFor`) | E-30 | le stesse porte vicine alle estremità della via | cartello di legno |
| fermate (87) | E-42 | celle di `BusStops` | cartello in piedi |
| semafori (29) | E-43 | celle di `SignalPlan` | muretto e cemento |
| sensi unici e attraversamenti (251) | E-41 | all'imbocco delle vie a senso unico e accanto alle strisce | — |
| terrazze | E-32, E-33 | come le cisterne di oggi, un lotto su tre | due blocchi di cemento |
| mercati (3) e pescherie (9) | E-46, E-47, E-49, E-48 | file di banchi nell'area pedonale attorno al punto | — |
| moli (34) e banchine | E-50, E-51, E-52, E-53, E-54, E-55 | bitte ogni 8 blocchi sul bordo; nasse e reti vicino ai posti barca di `HarbourBoats` | — |
| posti barca | E-57 | stessi posti di `HarbourBoats` | barche vanilla |
| spiagge (5) e lido (1) | E-59, E-60, E-61, E-62, E-63 | file parallele alla riva ogni 3 blocchi; cabine all'ingresso | sabbia |
| mulini (7) | E-64, E-65, E-66, E-67, E-68, E-69 | i cumuli di oggi rifatti con i pezzi nuovi; le pale come entità del chunk | calcite e blocchi |
| fontane OSM (7) | E-14 | sul punto OSM | — |
| aree pedonali | E-10, E-18 | fioriere e paletti agli imbocchi | — |
| Villa Margherita | E-12 | struttura dentro il poligono del giardino | querce e palme |
| tag da importare | E-13 (`amenity=drinking_water`), E-15 (`amenity=waste_basket`), E-37 (`historic=wayside_shrine` come tipo a sé), lampioni reali (`highway=street_lamp`), paletti (`barrier=bollard`) | servono un nuovo import dal file PBF locale e nuovi tipi di luogo | — |

### 7.4 Dipendenze da aggiornare prima di sostituire i segnaposto

| Codice | Oggi | Con i modelli nuovi |
|---|---|---|
| `CittadinoEntity.sitOn`, `CittadinoGoals` | `instanceof StairBlock` | tag `trapani_mafia:sedute` e altezza della seduta dal blocco |
| `CityAutotest` (panchine) | `DARK_OAK_STAIRS`, `StairBlock` | tag |
| `Committee` (lenzuola) | `IRON_BARS` sopra `SMOOTH_STONE_SLAB` | tag `trapani_mafia:ringhiere_balcone` (con `minecraft:iron_bars` per i chunk vecchi) |
| `TrafficLights`, `TaxiClient` | `SIGNAL_POLE` | tag `trapani_mafia:pali_semaforo` (con il muretto vanilla) e lo stato del semaforo nuovo al posto dei blocchi di cemento |
| `CivicFeature` | `PALE_OAK_SIGN`, `SCAFFOLDING`, `COBWEB` | invariato, o un cartello su palo nuovo con lo stesso controllo |
| `Custody`, `ProcessionDirector` | blocchi vanilla nelle loro costruzioni | invariato |

### 7.5 Mondi esistenti, prestazioni, tetti

- **I chunk già generati non cambiano**: i pezzi nuovi compaiono nei mondi nuovi e nei chunk generati dopo l'aggiornamento, come è successo per le insegne. I tag con dentro anche i blocchi vanilla tengono in vita panchine, lenzuola e semafori dei mondi vecchi. Un eventuale comando per «riarredare» i chunk vicini va deciso dal proprietario e non deve mai toccare i lotti dei giocatori.
- **Tetti di sicurezza**: block entity con renderer al massimo una ventina in vista (targhe, ventilatori, paline); entità del chunk al massimo 7 per le pale dei mulini e 1 per lo schifazzo; i gozzi al posto delle barche esistenti, senza aggiungerne.
- **Memoria**: i piani degli interni si tengono in una cache limitata (gli 11.038 lotti non servono tutti insieme).

---

## 8. Ordine di lavoro consigliato

### 8.1 Prima del primo modello (codice)

1. Feature `arredi` con `TrapaniBlocks`, il blocco orientabile, il blocco a più parti e `SeatEntity` spostato qui (6.3, 6.4, 6.5).
2. Tag `sedute`, `ringhiere_balcone`, `pali_semaforo` con dentro anche i blocchi vanilla, e i controlli della tabella 7.4 spostati sui tag. Autotest verde prima di andare avanti.
3. Sedersi per i giocatori (6.7).
4. Validatore dei file (`check_models.py` o il test JUnit) e anteprima delle griglie.

### 8.2 I primi 20 modelli

| # | Modello | Forma | Perché adesso | Sostituisce o abilita | Verifica |
|---|---|---|---|---|---|
| 1 | `vaso_gerani` (E-08) | J | il più semplice: collauda tutta la catena (registro, blockstate, oggetto, loot, traduzioni, generatore, validatore) | il papavero in vaso | anteprima, screenshot di un davanzale |
| 2 | `sedia_impagliata` (I-54) | J | il pezzo più riusato (bar, case, trattorie, circolo, la sera fuori dalla porta); collauda il sedersi dei giocatori | — | giocatore seduto all'altezza giusta |
| 3 | `tavolino_bar` (I-10) | J | con la sedia fa il bar e il dehors | steccato e piastra | screenshot del bar |
| 4 | `bancone_bar` (I-01) | J+ | il bar è l'interno più visitato e l'autotest ci compra | lastra di quarzo | barista dietro il banco nell'autotest |
| 5 | `macchina_caffe_leva` (I-02) | J | identità del bar; collauda un modello posato sopra un altro | — | screenshot |
| 6 | `vetrina_dolci` (I-04) | J | cannoli e cassatelle esistono già come cibo; collauda `force_translucent` | — | screenshot, vetro senza artefatti |
| 7 | `panchina_villa` (E-06) | MB | 74 panchine con i cittadini seduti; collauda il primo multiblocco e il tag `sedute` | scale e botole | passo 24 dell'autotest |
| 8 | `lampione_storico` (E-01) | MB | sul Corso a ogni passo; collauda pile di blocchi e luce | muretto e lanterna | screenshot di notte, livello di luce |
| 9 | `lanterna_a_muro` (E-02) | J | i vicoli del centro di notte | — | screenshot di notte in un vicolo |
| 10 | `ringhiera_petto_oca` (E-20) | J+ | ogni facciata storica; collauda il tag `ringhiere_balcone` | sbarre di ferro | screenshot del Corso; lenzuola (passo 27) |
| 11 | `lastra_balcone` (E-21) | J | completa il balcone; collauda elementi sotto la cella | lastra di pietra | screenshot |
| 12 | `persiana` (E-23) | J+ | facciate vive; controra e scirocco diventano visibili | — | screenshot con lo scirocco (passo 25c) |
| 13 | `portone_palazzo` (E-24) | MB | l'ingresso dei palazzi del centro; collauda una porta doppia alta tre blocchi | porta di abete | screenshot, apertura |
| 14 | `serranda` (E-26) | J+ | negozi chiusi in controra, la sera e a Sant'Alberto | — | screenshot di sera |
| 15 | `croce_farmacia` (E-38) | J | 34 farmacie riconoscibili da lontano; collauda l'emissivo | — | screenshot di notte |
| 16 | `banco_pesce` (I-20) | J+ | pescherie e abbanniate; il mare entra in città | lastra di quarzo | screenshot |
| 17 | `cassetta_pesce` (E-48) | J+ | mercato, porto, motocarri; collauda le pile | — | screenshot del mercato |
| 18 | `bitta` (E-50) | J | il porto smette di essere vuoto | — | screenshot del porto (passo 23) |
| 19 | `coppola` (A-01) | OGG | collauda l'accessorio in testa senza codice di rendering | — | screenshot di un pensionato |
| 20 | `zu_gerlando_coppolone` (P-01) | ENT | il primo personaggio caricaturale: modello base umanoide, parti nuove, prima animazione | — | screenshot e animazione nell'autotest |

### 8.3 Dopo i primi 20

1. **Casa**: cementine, maioliche, cucina in muratura, tavolo, credenza, letto, comò, televisore, lampadario, e il ventilatore come primo renderer (I-61).
2. **Segni della città**: insegna dei tabacchi, semaforo, targa della via, palina, cartelli stradali.
3. **Mercato e porto**: banco del pesce all'aperto, ombrellone, nasse, reti, parabordi, cime.
4. **Persone**: pescivendolo, skin del salinaro, animazioni dei pensionati a carte, la signora del panaru con il motocarro dell'ambulante.
5. **Capi**: Compare Saro, Don Ninnì, Donna Concetta; poi le skin dei sette capi della provincia.
6. **Giustizia**: aula, caserma e uffici, per le scene del processo della fase 13.
7. **Saline**: cumuli rifatti e pale che girano con il vento.
8. **Chiese**: solo dopo la revisione del proprietario.

---

## 9. Da verificare

1. **Blockbench e `shade`**: verificare se la versione in uso scrive già `shade_direction_override` per la 26.3+; altrimenti il validatore deve trasformare `"shade": false` in `"shade_direction_override": "up"` o rifiutare il modello.
2. **Rotazioni negli oggetti**: per i modelli solo d'oggetto (accessori) il wiki elenca ancora un asse entro ±45°; provare in gioco una rotazione su più assi in un accessorio prima di usarla.
3. **Quale server MCP è collegato** nella sessione principale; con `list_export_formats` controllare che ci siano i codec Java Block e Modded Entity; spegnere `risky_eval` se non serve.
4. **Esportazione Java delle entità**: quale preset di mappature offre la versione di Blockbench in uso e quanto codice va adattato alle classi di stato della 26.4.
5. **Guida Fabric e jar**: la guida 26.3 registra i renderer con `BlockEntityRenderers.register`, il jar 26.4 ha un registro; confermare compilando. Confermare anche il verso di `Shapes.rotateHorizontal` (forma disegnata a nord) sul primo blocco.
6. **Cammino dei cittadini**: come `CittadinoNavigation` tratta sedie, tavolini e banconi (non devono scavalcarli né restarci incastrati).
7. **Sedersi**: altezze vere con `SeatEntity` per ogni seduta; se i cittadini possono usare il cuscino vanilla.
8. **Accessori sulle caricature**: il layer della testa richiede un modello con testa (`HeadedModel`); verificare scala e posizione su teste più grandi di 8 px.
9. **Tipi di cartello nuovi**: percorsi del modello e della texture di un tipo creato con `WoodTypeBuilder` nella 26.4 e posizione del testo sulle targhe di marmo; altrimenti targhe con un renderer proprio.
10. **Oggetti da due blocchi**: come si vedono nell'inventario gli oggetti `composite` (forse serve `oversized_in_gui`).
11. **Riferimenti reali da controllare con foto o sopralluogo**: forma dei lampioni storici, delle lanterne e dei 44 grandi pali; balconi a petto d'oca a Trapani; colori delle persiane del centro; materiale delle targhe delle vie; banchi del pesce con la testa del pesce spada; materiale delle nasse; fontanelle; berretto estivo dei vigili; abiti dei salinari; colori dei mastelli e della palina ATM; dimensioni e altezze dei cartelli stradali (articoli 80 e 81 del Regolamento); l'uso di «pigliare il fresco» e della calia a Trapani; abiti dei portatori delle vare, da chiedere ai ceti.
12. **Nomi**: nessun capo inventato deve coincidere con soprannomi di persone reali (controllo prima di ogni rilascio, come chiede la roadmap per la lista di blocco); il maresciallo Lo Cascio non deve somigliare all'attore omonimo.
13. **Decisioni di rispetto per il proprietario**: arredi delle chiese (solo banchi? accendere un lumino?); come rappresentare le edicole votive senza immagini sacre; la tabaccheria senza tabacco e senza giochi d'azzardo; nessun crocifisso o emblema istituzionale fedele nelle aule e negli uffici.
14. **Copertura OSM dei tag nuovi** (lampioni, fontanelle, cestini, edicole, paletti) nel file PBF locale e nuovo import; un tipo di luogo per le edicole separato dai memoriali.
15. **Prestazioni**: tempo medio per chunk con interni ed esterni (obiettivo sotto i 2 ms), numero di renderer in vista nelle vie più dense, costo delle pale dei mulini.
16. **Mondi vecchi**: se offrire agli operatori un comando per riarredare i chunk vicini, mai nei lotti dei giocatori.
17. **Licenze**: tutte le texture vanno disegnate per il progetto; le foto servono solo come riferimento; se si usa un asset con licenza CC0, va scritto in `NOTICE`.
