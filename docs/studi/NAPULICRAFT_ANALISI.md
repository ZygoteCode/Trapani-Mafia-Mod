# Napulicraft: analisi completa della mod e idee per Trapani

> Documento di studio interno, non contenuto di gioco (14 dicembre 2026). Analizza la mod **Napulicraft** (repository GitHub `Souhail-dev-cpu/napulicraft`, commit `904edad` del 13 dicembre 2026), clonata in sola lettura in `Game Developing/riferimenti/napulicraft`, per trarne idee da re-implementare. Approfondisce la nota architetturale già presente in [NOTICE](../../NOTICE) e in [NPC_SIMULATION.md](../NPC_SIMULATION.md) («Lezioni da Napulicraft applicate»).
>
> Regole seguite:
> - Del repository **non è stato eseguito nulla**: niente Gradle, script, eseguibili o build. Tutto viene dalla lettura di codice, dati, asset e documenti. Nessun comportamento è stato provato in gioco: dove una conclusione nasce solo dal codice è scritto.
> - Si prendono **solo idee e meccaniche**. Anche dove la licenza lo permetterebbe, non si copiano codice, texture, modelli, suoni o testi: si re-implementa da zero nel nostro stile e con la nostra pipeline grafica.
> - Ogni idea adattata rispetta le tutele di [FACTIONS.md](../FACTIONS.md) e degli altri studi: organizzazioni inventate e satiriche, nessuna persona reale, nessuna glorificazione del crimine, nessuna istruzione operativa, la Sicilia non è la mafia (i mestieri onesti non si abbinano al crimine), rispetto per religione, processioni e vittime, età consigliata 14+, nessuna attività commerciale reale in contesti criminali, dialetto rivisto da parlanti.
> - La lettura è stata divisa per modulo (17 moduli), più documentazione e pipeline grafica. Ogni voce indica la classe o il file d'origine, relativo a `src/features/<modulo>/` salvo diversa indicazione.

## Sintesi

- **Che cos'è.** Napulicraft (modid `napuli`, versione 1.2.0) porta Napoli in Minecraft con Fabric. La città è **costruita da codice** su un mondo piatto: un nucleo storico fatto a mano e un "atlante" schematico di 4.096 × 1.360 blocchi con 53 mete, 57 strade e 19 quartieri abitati. Ci vivono circa 690 residenti persistenti (famiglie, età, lavoro, casa, ricordi) dentro una popolazione statistica di 50.000. Ci sono bus, tram, metro e ascensori, motorini e auto, un telefono con 13 app, una cucina con 82 ricette, il calcio con campionato, i carabinieri con il carcere, radio e TV, il folklore del Munaciello. Il tono è parodistico e spesso goliardico.
- **Numeri.** 5.461 file per 77 MB: 495 classi Java (474 nella mod, 21 strumenti; circa 78.000 righe e 5,2 MB di codice), 1.010 JSON, 3.735 PNG, 110 OGG, 48 strutture NBT, 27 documenti. 17 moduli in `src/features`. 61 blocchi, circa 260 oggetti, 6 tipi di entità e 57 ruoli di residente, circa 31 pacchetti di rete, 23 mixin, 125 eventi sonori, 3 lingue (italiano, inglese, napoletano) con 2.300–2.500 chiavi ciascuna. 101 commit in 22 giorni, due autori, sviluppo assistito da strumenti di IA (lo dicono i commit).
- **Versioni.** Sono le nostre: Minecraft 26.4, Fabric Loader 0.20.1, Fabric API 0.169.3+26.4 (noi 0.169.4), Loom 1.19.7, Gradle 9.8.2, Java 25. Tutte le API che usano valgono per noi senza adattamenti.
- **Licenza.** MIT, «Copyright (c) 2026 Demae», dichiarata per codice e texture. Una parte degli asset però non può essere coperta davvero dalla MIT (texture derivate da Mojang, immagini generate con IA a partire da prodotti reali, loghi di marchi, audio di provenienza ignota). Per noi: solo idee (sezione 1).
- **Qualità.** Ingegneria seria dove conta: persistenza con Data Attachments ovunque, server autoritativo, pagamenti idempotenti, niente duplicazioni, popolazione virtuale con limiti, centinaia di GameTest, test client con screenshot, prove multiplayer con latenza. Punti deboli: righe di codice lunghissime e compresse, coordinate scritte a mano, testi italiani dentro il Java (non traducibili), sistemi doppi (sei tipi di negozio, due cataloghi di mestieri), grafica incoerente, alcuni bug ed exploit economici trovati leggendo il codice.
- **Contenuti problematici.** Molti, e incompatibili con le nostre tutele: una politica reale come esattrice che fa arrestare chi rifiuta di pagare, un mercato di droghe reali e armi in un'app "Tor" con criptovaluta, colpi in banca e missioni di "pizzo" ricompensate, marchi reali (telefoni, farmaci, club e coppe di calcio), probabili voci di privati in un centinaio di clip audio, stereotipi su Napoli, battute volgari o sessiste. Sono elencati nella sezione 8.
- **Per noi.** Le parti preziose sono quelle "civili" e tecniche: simulazione dei cittadini, testimoni e voci di quartiere per le indagini, dialogo libero senza IA, scenette a più voci con nuvolette, orari deterministici per bus, treni, aliscafi e funivia, precedenze agli incroci, centrale operativa con fuga equa, prove fisiche e sequestri, cooperative e mestieri con lavoro vero, stanze e facciate, aggiornamento dei mondi già generati, radio di quartiere, accessibilità, batteria di verifica. Le idee sono **104** (sezione 7); le 15 più importanti sono in 7.0.

---

## 1. Licenza e cosa possiamo usare

### 1.1 Che cosa dice la licenza

- **File `LICENSE`:** licenza MIT, «Copyright (c) 2026 Demae». La frase che concede i diritti comincia con «Permission is hereby granted, free of charge, to any person obtaining a copy». L'unica condizione è conservare l'avviso di copyright e il testo della licenza in tutte le copie o parti sostanziali del software. Nessuna garanzia.
- **`fabric.mod.json`:** `"license": "MIT"`, autore "Demae".
- **README:** dichiara MIT per codice e texture e avverte che il JAR include **JLayer 1.0.1 (LGPL-2.1)** per riprodurre gli MP3. Si presenta come progetto indipendente e parodistico.
- **GitHub API** (letta il 14 dicembre 2026): licenza `mit`, linguaggio Java, dimensione 77.443 KB, creato il 22 novembre 2026, ultimo push il 13 dicembre 2026 alle 20:57 UTC, nessuna stella, nessun fork. Clone completo (non serviva `--depth 1`).

### 1.2 Che cosa è riusabile e con quale attribuzione

| Materiale | Stato reale | Decisione per noi |
|---|---|---|
| Codice Java | MIT | Riusabile per licenza con l'avviso di Demae. **Per scelta del progetto non lo copiamo**: re-implementiamo. Se un giorno si copiasse anche un frammento, l'avviso MIT va nel NOTICE e nel file. |
| Idee, meccaniche, numeri di bilanciamento | non sono protetti come tali | Liberi. Per cortesia il NOTICE già cita Napulicraft come riferimento di design; conviene aggiungere il rimando a questo studio. |
| Texture generate da codice (skin dei residenti, icone pixel art, atlanti dei veicoli) | MIT | Tecnicamente riusabili con avviso, ma sono proprio i "segnaposto primitivi" che la nostra regola grafica esclude: non usarle. |
| Texture ricolorate partendo da quelle vanilla (`tools/GenTextures.java`, `GenNewTextures.java` leggono il JAR del gioco: Munaciello, cornicello, motorino) | derivate da asset Mojang: la MIT non può coprirle | Non usare. |
| Immagini generate con ChatGPT / gpt-image (8 PNG con manifest C2PA firmato OpenAI: materiali della città, mobili, sfondi dei telefoni, marmo; più gli atlanti di cibo e armi, i cui prompt sono in `tools/*-art.md`) | stato giuridico incerto; alcune riproducono sfondi e prodotti di marca | Non usare. |
| Loghi e interfacce di marchi (Apple, OnePlus, vivo, iQOO, ZEISS, Tor, club calcistici, formule EA e UEFA) | marchi di terzi | Non usare. |
| 5 suoni dei veicoli sintetizzati da `tools/GenVehicleAudio.java` | MIT | Riusabili, ma si rifanno in un'ora: rifarli. |
| 95 clip radio, 10 "vocali", la folla di `justin_crowd` | provenienza non documentata, probabili voci di persone reali | Non usare. |
| JLayer 1.0.1 | LGPL-2.1, non più mantenuta | Non serve: se mai servisse musica dell'utente, solo OGG e WAV (decodificati già da Minecraft). |
| Dati (266 club reali, nomi di vie e luoghi di Napoli, prezzi) | fatti pubblici e marchi | Non pertinenti. |
| Documenti | MIT come parte del repository | Solo come modello di stile (sezione 6.6). |

**Attribuzione consigliata.** Nel nostro [NOTICE](../../NOTICE) resta la voce "Architectural reference: Napulicraft (MIT, Copyright (c) 2026 Demae)"; si aggiunge una riga: "studied in detail on 14 December 2026 (docs/studi/NAPULICRAFT_ANALISI.md); no code, texture, model, sound or text included". Nei crediti in gioco non serve altro.

---

## 2. Architettura e versioni

### 2.1 Versioni a confronto

| Voce | Napulicraft 1.2.0 | Trapani Mafia 0.9.0 |
|---|---|---|
| Minecraft | 26.4 (la prima release del 22 novembre era per 26.3; il passaggio è avvenuto con la 1.2.0) | 26.4 |
| Fabric Loader / Loom / Gradle | 0.20.1 / 1.19.7 / 9.8.2 | 0.20.1 / 1.19.7 / 9.8.2 |
| Fabric API | 0.169.3+26.4 | 0.169.4+26.4 |
| Java | 25 (`compatibilityLevel JAVA_25` nei mixin) | 25 |
| Librerie esterne | JLayer 1.0.1 incluso nel JAR (jar-in-jar) | nessuna |
| Gruppo, modid, pacchetto | `dev.napuli`, `napuli`, `dev.napuli` | `trapani_mafia` |

Poiché la versione è identica, non ci sono differenze di API da tradurre. Le API di 26.4 viste nel loro codice e utili a noi sono in 6.5.

### 2.2 Struttura del repository

- `src/features/<modulo>/{main,client,gametest}/{java,resources}`: **17 moduli**. `build.gradle` costruisce i source set elencando le cartelle e impone `DuplicatesStrategy.FAIL` sulle risorse, così due moduli non possono definire lo stesso file.
- `tools/`: 21 generatori Java, 4 script Python, 5 script Node, documenti di arte e prompt, atlanti sorgente in `tools/art/`.
- `docs/`: 18 guide in italiano più un catalogo TSV di 2.964 righe (1.537 merci, 1.020 mansioni, 218 oggetti, 61 blocchi, 57 ruoli, 53 luoghi, 19 botteghe) e un esempio di configurazione.
- `.github/workflows/beta-release.yml`: a **ogni push** su qualunque ramo compila e pubblica una pre-release su GitHub.

| Modulo | Classi (main/client/test) | Righe Java | Contenuto |
|---|---|---|---|
| world | 63 / 10 / 8 | 17.886 | dimensione, generazione del nucleo e dell'atlante, monumenti, 47 NBT, eventi, navigatore |
| football | 33 / 15 / 1 | 8.167 | calcio giocabile, campionato, carte, palestra, basket, TV sportiva |
| residents | 32 / 10 / 4 | 7.066 | entità residente, censimento, routine, dialoghi, scene di strada, Munaciello |
| mobility | 20 / 12 / 4 | 6.800 | motorino, veicoli di città, traffico, bus/tram/metro, ascensori, meccanico |
| public-order | 22 / 8 / 8 | 6.234 | carabinieri, reati, prove, carcere, borseggi, colpi, fazioni |
| economy | 30 / 4 / 5 | 5.574 | portafoglio, fondo comunale, contratti, carriere, 1.000 mestieri, mercati, tassa |
| homes | 27 / 1 / 4 | 5.289 | 35 immobili, affitti e mutui, ospiti, 43 mobili, igiene, interni |
| phone | 7 / 11 / 2 | 4.460 | 6 telefoni, 29 schermate, servizi cittadini, voce, fotocamera |
| street-life | 14 / 10 / 1 | 3.279 | chat di prossimità, cene, movida, farmacia, mercato dei "vicoli", meme, tassa |
| testing | 0 / 6 / 9 | 3.132 | soak, multiplayer reale, audit, autotest |
| media | 10 / 12 / 1 | 3.013 | musica dell'utente, situazioni musicali, radio, TV |
| food | 15 / 2 / 1 | 2.188 | 5 postazioni, 82 ricette, effetti dei cibi |
| interface | 10 / 9 / 0 | 1.710 | menu "compagno", HUD, diario, obiettivi, gruppi |
| core | 12 / 1 / 1 | 1.601 | entrypoint, configurazione, amministrazione, accessibilità, servizi |
| performance | 7 / 1 / 1 | 1.030 | popolazione virtuale, riserva, misure, minimappa |
| weapons | 4 / 0 / 1 | 374 | armi bianche e da fuoco, bomba carta, ciabatta |
| blocks | 5 / 0 / 0 | 143 | 6 materiali della città, presepe della Certosa |

### 2.3 Come è costruita la mod

- **Avvio.** Un solo `ModInitializer`, `core/.../Napuli.java`: registra suoni, le 6 entità, gli oggetti base, la scheda creativa e poi chiama circa **100 metodi `register()`** in un ordine fisso. Molti `register()` sono vuoti: servono solo a caricare la classe perché i suoi attachment esistano prima che il mondo venga letto (`StartupAttachmentGameTest` controlla 26 di questi marcatori). Lato client `NapuliClient` registra renderer, HUD, tasti e circa 40 test client inerti senza il rispettivo flag `-Dnapuli.*`. Noi abbiamo invece un entrypoint per feature e un grafo di dipendenze esplicito ([ARCHITECTURE.md](../ARCHITECTURE.md)).
- **Persistenza.** Solo **Fabric Data Attachments** con `Codec` (nessun SavedData): sul livello per la città, sul giocatore (spesso con `copyOnDeath`), sulle entità (quasi sempre non persistenti), sui **chunk** per i segnali di revisione. Schema "batch": durante un aggiornamento una mappa modificabile resta appesa al livello e alla fine si fa un solo salvataggio immutabile. Però molte mappe vengono **copiate per intero a ogni scrittura** e diversi cicli scorrono tutto il censimento: costo quadratico (lo avevamo già evitato).
- **Rete e interfaccia.** Circa 31 payload. Gran parte dell'interfaccia è **decisa dal server**: dialoghi vanilla (`MultiActionDialog`, `NoticeDialog`, `TextInput`) i cui pulsanti eseguono comandi con un **token monouso** a scadenza; per i client con la mod un payload dedicato, per quelli senza un ripiego vanilla (`canSend`).
- **Mondo.** Dimensione `napuli:napoli` con generatore vanilla piatto da datapack; la città viene **scritta dopo** la generazione, con 79 migrazioni numerate per il nucleo e passate per chunk con segnali di revisione per l'atlante. Su un server dedicato nuovo dei mixin rendono Napoli il mondo principale. Noi generiamo da OSM con un `ChunkGenerator` puro e non scriviamo dopo la generazione: è il punto in cui le due architetture divergono di più (e da cui nasce l'idea NC-7).
- **Configurazione.** `config/napulicraft-city.json` (circa 37 chiavi: interi stretti, valori limitati, migrazioni con contatori di versione, chiavi sconosciute conservate, scrittura atomica, `/napuli reload`, il file invalido non viene mai sovrascritto), più `napulicraft-canzoni.json` e `napulicraft-interface.json` lato client.
- **Verifica.** 45 classi GameTest (i commit parlano di 361 test, i documenti fino a circa 400), circa 37 test client grafici, soak test con 4 connessioni simulate e riavvio, prova con due client reali dietro un proxy di latenza, audit di accessibilità. Il codice di test finisce però nel JAR di rilascio.
- **Storia.** 101 commit dal 22 novembre al 13 dicembre 2026: 45 di Souhail-dev-cpu (proprietario del repository), 56 di Hisako; "Demae" compare solo in licenza e metadati. Il primo commit ha già 10.885 righe. Due commit portano il trailer `Co-Authored-By: Claude Opus 5.5`, due rami si chiamano `codex/...`, le immagini vengono da ChatGPT: lo sviluppo è stato in buona parte assistito da IA.

### 2.4 Scelte a confronto

| Tema | Napulicraft | Noi | Cosa ne ricaviamo |
|---|---|---|---|
| Città | scritta da codice, schematica (scala da 1:4 a 1:9, non uniforme) | 1:1 da OpenStreetMap | per noi contano le tecniche di "vestizione", non i dati |
| Generazione | piatto + scritture dopo, migrazioni e revisioni per chunk | `ChunkGenerator` puro, nessuna scrittura dopo | ci serve una via per aggiornare i mondi esistenti (NC-7) |
| Popolazione | 690 dettagliati + coorti + riserva da seme | 2.000 nel censimento | già adottato: identità da (seme, indice), UUID dell'entità = UUID del residente |
| Persistenza | attachment, ordinali degli enum, mappe copiate | attachment, enum per nome, oggetti immutabili | conferma delle nostre scelte |
| Interfaccia | dialoghi vanilla guidati dal server + schermate | schermate proprie | i dialoghi vanilla sono utili per comandi e scelte veloci |
| Testi | molti in italiano dentro il Java | file di lingua e dati | da non imitare |
| Test | GameTest, test client, soak, multiplayer reale | JUnit + autotest client | da estendere (NC-99) |

---

## 3. Catalogo completo

### 3.1 Blocchi (61)

| Gruppo | Blocchi | Classe o file | Proprietà e interazioni |
|---|---|---|---|
| Materiali della città (6) | `intonaco_ocra`, `intonaco_corallo`, `maiolica_napoletana`, `coppi_napoletani`, `lastre_coppi` (lastra), `scale_coppi` (scala, 40 varianti) | `blocks/CityMaterials`, `CityBlocks`; JSON generati da `tools/generate_city_materials.mjs` | forza 1,8/6, piccone, suono di pietra, colore sulla mappa; `facade(seed)` alterna ocra, corallo e arenaria; ricette da terracotta e coloranti, coppi da mattoni |
| Presepe (1) | `presepe_certosa` | `blocks/CertosaNativityBlock` | forma 1,0,1–15,13,15; clic destro: notifica con la didascalia del presepe; modello JSON di 16 cubi con sole texture vanilla; piazzato solo dal generatore della Certosa |
| Sedute (4) | `poltrona`, `divano`, `sedia_imbottita`, `sedia_scrivania` | `homes/NapoliFurniture`, `HomeFixtureBlock` | `facing` + `lit`; ci si siede su un ArmorStand marker invisibile; gli NPC le usano per riposo e studio |
| Elettrodomestici a ciclo (3) | `lavastoviglie`, `lavatrice`, `asciugatrice` | idem | ciclo di 85 tick con tick programmato: piatto sporco → pulito, strofinaccio sporco → bagnato → pulito |
| Calore (6) | `asse_stiro`, `microonde`, `tostapane`, `bollitore`, `barbecue`, `termosifone` | idem | 65 tick: patata → al forno, pane → tostato, bottiglia d'acqua → acqua calda, carne → cotta |
| Bagno (3) | `bidet`, `vasca`, `wc` | idem | igiene +45 per bidet e vasca; il wc anima l'acqua ma serve solo agli NPC |
| Tessuti e interruttori (6) | `cappa`, `specchio`, `tenda`, `plaid`, `ombrellone`, `cesto_biancheria` | idem | cambiano aspetto tramite modelli "figli" (la tenda passa da 31 a 11 elementi) |
| Elettronica (4) | `computer_scrivania`, `phon`, `aspirapolvere`, `presa_multipla` | idem | il computer mostra lo stato del lavoro; phon e aspirapolvere vogliono corrente (presa accesa o redstone entro 4 blocchi) |
| Varie (10) | `bilancia`, `kit_pulizia`, `kit_tavola`, `utensili_cucina`, `svuotatasche`, `kit_bagno`, `kit_scrivania`, `tavolino`, `raccolta`, `appendiabiti` | idem | la bilancia mostra sazietà e corporatura; i kit chiudono piccole catene di faccende o fanno solo suono |
| Speciali (5) | `piano_da_lavoro` (banco vanilla), `lavabo_ceramica` (igiene +35), `lampada_da_tavolo` (luce 14), `frigorifero` e `mobile_bagno` (barile vanilla da 27 posti, tipo di block entity esteso con `addValidBlock`) | `NapoliFurniture` (`Sink`, `Lamp`) | nelle case in vendita servono i permessi "elettrodomestici" o "contenitori" |
| Doccia (2) | `shower_tray`, `shower_column` | `homes/NapoliShower` | senza oggetto né loot: li piazza solo il generatore; 180 tick, igiene +25 ogni 20 tick, capelli bagnati per 60 s |
| Cucina (5) | forno a legna portatile, banca della frittura, tavolo da pizzaiolo, banca del caffè, tavoletta dell'enigma | `food/KitchenStationBlock`, `KitchenOvenEntity` | forno e friggitoria riusano la fornace vanilla con combustibile filtrato (tronchi, olio); tavolo e caffè sono griglie 3×3 filtrate; `lit` e `facing` |
| Palestra (6) | `cyclette`, `vogatore`, `panca_pesi`, `stepper`, `chest_press`, `shoulder_press` | `football/PublicGym` (`MachineBlock`) | senza block entity né rotazione; le ripetizioni si contano leggendo sul server i tasti del client; carichi da 10 a 100 kg |

Tutti i mobili sono modelli JSON a cuboidi senza rotazioni (635 elementi nei 68 modelli di blocco, da 5 a 43 per modello), con UV automatici; la forma di collisione è una sola, ruotata con `Shapes.rotateHorizontal`. Nessun mobile ha block entity tranne frigorifero, mobile del bagno, forno e friggitoria.

### 3.2 Oggetti (circa 260)

| Gruppo | Contenuto | Classe | Note |
|---|---|---|---|
| Base (14) | `cornicello` (Fortuna +2 in mano secondaria, ferma il Munaciello), `pizza` (fame 10, sazietà 0,9), `cafe` (Velocità I e Rapidità II per 90 s), `casco` (armatura +2, durabilità 120, equipaggiabile), `motorino`, `automobile`, `ciabatta` (lanciabile), 3 uova | `core/Napuli` | ricette per motorino, auto, casco, ciabatta |
| Armi (11) | 6 armi bianche (tirapugni, coltello, manganello, mazza, sciabola, spranga), 3 da fuoco (pistola 8 colpi, revolver 6, carabina 12, a colpo istantaneo), munizioni, bomba carta | `weapons/PistolaItem`, `BombaCartaItem` | tag `confiscable_weapons`; icona 2D nell'inventario, modello 3D in mano. Da non portare |
| Scherzi (4) | calzini sporchi, formaggio "piede", acqua da bagno di un'influencer, ampolla d'aria di Napoli | `street-life`, `food`, `economy/CityResidentShop` | in parte volgari. Da non portare, tranne l'idea del souvenir |
| Cucina (80) | 39 ingredienti e preparazioni crude, 34 cibi e bevande, borsa del fritto, moneta del Munaciello, 5 oggetti-blocco | `food/NapoliKitchen`, `KitchenFoodItem`, `FryBagItem` | catalogo `assets/napuli/kitchen.json` |
| Telefoni (7) | 6 modelli reali + caricabatterie | `phone/Phones`, `PhoneModel` | carica nel `CUSTOM_DATA`. Marchi reali: da non portare |
| "Vicoli" (25) | 22 droghe reali, sigarette, tabacco, siringa; 8 "prop" mostrati in mano durante l'uso | `street-life/VicoliItems` | da non portare |
| Farmacia (10) | farmaci con il nome commerciale | `street-life/Pharmacy` | da non portare così |
| Casa (48) | 41 oggetti-blocco dei mobili, 7 accessori (pane tostato, acqua calda, piatto pulito e sporco, strofinaccio pulito, sporco e bagnato) | `homes/NapoliFurniture` | catene di faccende |
| Calcio (59) | 53 maglie (componente `EQUIPPABLE` con equipment asset, nessuna protezione), 6 oggetti-blocco della palestra | `football/FootballKits` | il pallone non è un oggetto: è un `ItemDisplay` |
| Materiali (6) | oggetti-blocco dei materiali | `blocks` | |
| Oggetti vanilla "marcati" | attrezzi di carriera (proprietario, mestiere, numero di serie), pacchi di lavoro, refurtiva (proprietario nel `CUSTOM_DATA` e riga di descrizione), chiave di casa (gancio a filo con l'indirizzo), bottiglie rinominate | `economy/WorkCareer`, `public-order`, `world/CityArrivals` | la provenienza vive dentro l'oggetto |

Il catalogo interno (`docs/CATALOGO_CITTA.tsv`) conta 218 "oggetti" esclusi gli oggetti-blocco.

### 3.3 Entità e attori

| ID | Classe | Tipo e misure | Comportamento | Rendering |
|---|---|---|---|---|
| `residente` | `residents/NapoliResident` (PathfinderMob) | MISC, 0,6×1,8; scala 0,55–1 secondo l'età; vita 20 | 4 goal vanilla (galleggiare, attacco corpo a corpo, aprire porte, guardare il giocatore) + circa 20 sottosistemi in `aiStep`; scale a pioli con `ResidentNavigation` | `NapoliResidentModel`: HumanoidModel 128×128 con circa 40 parti extra per ruolo; 3.000 skin "roster" |
| `munaciello` | `residents/Munaciello` | MONSTER, 0,5×1,4; vita 10 | pedina, ruba un oggetto, scappa; addomesticabile con i dolci | modello zombie ridotto a 0,72 |
| `munaciello_gigante` | `residents/MunacielloGigante` | MONSTER, 0,6×1,95 per scala 3,5; vita 250, danno 14 | resta fermo finché non lo guardi, poi carica e insegue | zombie con occhi luminosi |
| `motorino` | `mobility/Motorino` (Mob) | MISC, 1,18×1,65; 3 posti | guidato dal giocatore; radio; parata di tre ragazzi | modello in Java, texture 128×128 |
| `city_vehicle` | `mobility/CityVehicle` (PathfinderMob) | dimensioni per tipo: auto 2,15×4,6, bus 2,6×8,4, tram 2,6×10,4, metro 2,75×12, ambulanza, carro attrezzi | guida degli NPC su strade (`RoadDriving`), servizi, polizia | `CityVehicleRenderer`, 6 corpi su un atlante 512×512 |
| `ciabatta` | `weapons/Ciabatta` | proiettile 0,25 | danno 3, spinta | renderer degli oggetti lanciati |

Attori non registrati: ArmorStand marker invisibili per le sedute (`CityMovement`) e per gli ascensori (`CityLift`); `ItemDisplay` per pallone e palla da basket, per stoviglie, bucato e spesa (`CityTraces`), per gli oggetti in mano durante l'uso; barche vanilla nel porto.

**Ruoli del residente (57).** Famiglie dell'anagrafe (`CIVIC_WOMAN`, `CIVIC_MAN`); 24 aspetti di passanti; turnisti; 2 varianti di carabiniere; calciatori (216 skin); personaggi del centro (nonna, parcheggiatore, tifoso, scugnizzo, presepaio, pizzaiolo); tre spiriti (Bella 'Mbriana, Partenope, un'anima) senza IA, luminosi, che svaniscono; i due "combattenti" delle fazioni; cinque ragazze "corteggiabili"; personaggi dei meme; una politica reale; un venditore "fetish"; armaiolo, concessionario, mestieri legati ai luoghi; guida e restauratrice della Certosa. Il ruolo è salvato come **ordinale** (si possono aggiungere ruoli solo in fondo).

### 3.4 Sistemi

| Sistema | Classi principali | Analisi |
|---|---|---|
| Avvio, configurazione, amministrazione | `core/Napuli`, `CityLifeConfig`, `CityAdmin`, `NapuliCommand` | 2.3, 4.1 |
| Popolazione a tre livelli | `residents/NapoliCivicLife`, `CitySimulation`, `performance/VirtualPopulation`, `CityPopulationReserve`, `CityEntities` | 4.2 |
| Routine, spostamenti, code | `residents/CityHabits`, `CityJourneys`, `CityRoutines`, `CityMovement`, `ResidentNavigation`, `ResidentArrival` | 4.3 |
| Vita domestica | `residents/CityTraces`, `CityDomestic`, `DomesticMeals`; `homes/CityHomeUse` | 4.3 |
| Relazioni, voci, favori, richieste | `residents/CityRelationships`, `CitySocial`, `CityCompanionship`, `CityReputation`, `CityCharacter`; `economy/CityRequests`; `interface/CityPersonalGoals` | 4.4 |
| Dialoghi, scene, nuvolette, gesti | `residents/CityConversation`, `CityDialogue`, `NapoliDialogue`, `StreetDialogue`, `NeighbourScenes`, `NpcSpeech`, `CityGestures`; client `NpcSpeechBubbles`, `ResidentMotion` | 4.5 |
| Folklore | `residents/Munaciello`, `MunacielloGigante`, `MunacielloFriendship`; `world/NapoliScenes`, `Spawner` | 4.6 |
| Lavoro ed economia | `economy/*` (30 classi), `world/NapoliStreet` (portafoglio) | 4.7 |
| Case | `homes/*` (27 classi) | 4.8 |
| Cucina | `food/*` (15 classi) | 4.9 |
| Telefono | `phone/*` | 4.10 |
| Mobilità | `mobility/*` | 4.11 |
| Ordine pubblico | `public-order/*` | 4.12 |
| Media e vita di strada | `media/*`, `street-life/*` | 4.13 |
| Calcio e sport | `football/*` | 4.14 |
| Mondo, atlante, eventi | `world/*` | 4.15 |
| Interfaccia e accessibilità | `interface/*`, `core/CityEffects`, `CityAccessibility`, `performance/NapoliRadar` | 4.16 |
| Prestazioni | `performance/*` | 4.17 |
| Verifica | `testing/*` e i gametest di ogni modulo | 4.18 |

### 3.5 Comandi

| Area | Sintassi | Classi |
|---|---|---|
| Città e orientamento | `/napoli [esci \| sotterranea \| luoghi [pagina] \| mappa \| meta <id> \| annulla]`, `/napoli euro <n>` (op); `/luoghi [pagina <n> \| info <id> \| vai <id>]`; `/quartiere [vai <zona> \| voci \| chiudi]`; `/citta [eventi \| partecipa 1\|2 \| menu \| meme <scena>]`; `/servizi [trasporti]`; `/problemi [ripara <id>]`; `/inizio [segui \| pausa \| chiudi]` | `world/NapoliMap`, `NapoliAtlasGuide`, `CityPlaces`, `DistrictCulture`, `CityEvents`, `NapoliNeighbourhoodEvents`; `core/CityServices`; `economy/CityWorkIncidents`; `interface/CityOnboarding` |
| Residenti | `/parla [persona] [messaggio…]` (UUID o nome; prefissi `dice …`, `visto <UUID>`); `/vicino aiuta\|scusa\|bottega <UUID>`; `/amicizia <UUID> [prometti \| mantieni \| visita \| invita \| passaggio \| restituisci \| testimone]`; `/abitanti [accetta \| completa \| contribuisci <UUID> \| chiudi]`; `/incarichi [<id> accetta\|consegna\|vai]`; `/bottega <UUID>` | `residents/CityDialogue`, `CityConversation`, `CitySocial`, `CityCompanionship`; `economy/CityRequests`, `CityResidentShop`; `interface/CityPersonalGoals` |
| Lavoro ed economia | `/lavoro [segui \| paga \| scegli <contratto> \| carriera \| rango \| potenzia \| attrezzi \| ripara \| rifornisci \| risorse \| chiudi]`; `/apprendistato [pratica \| consegna \| incarico 0-2]`; `/mestieri [pagina \| cerca \| info \| assumi \| contratto \| dimettiti \| vai \| magazzino \| vai_magazzino \| lavora \| ritira]`; `/portafoglio`; `/attivita apri\|vendite\|ritira\|avvia\|pagina\|compra\|vendi\|ordina\|annulla\|incassa\|versa\|assumi\|licenzia\|promuovi`; `/negozio [apri \| compra \| bevande]`; `/quartiere bottega\|compra\|incarico\|consegna`; `/napuli job …`, `/napuli business …`, `/napuli shop …`, `/napuli economy balance` | `economy/NapoliEmployment`, `WorkCareer`, `WorkApprenticeship`, `CityTradeCommands`, `CityMarket`, `CityResourceMarket`, `CityPrivateWorkshop`, `CityJobCatalogue`, `DistrictShops`, `CityEconomy` |
| Casa | `/casa [famiglia \| compra \| affitta \| mutuo \| paga \| lascia \| vendi \| vai \| ospiti \| invita \| revoca \| fineospiti \| suona \| chiave] <id>`; `/arreda [compra <mobile> \| seleziona \| sposta \| legno \| pietra]`; `/cena organizza\|invita\|cibo\|menu\|si\|no\|mangia\|annulla\|avanzi <casa>`, `/cena chiudi` | `homes/CityProperty`, `NapoliProperties`, `HouseGuests`, `HomeCustomization`; `world/CityArrivals`; `street-life/CityGatherings` |
| Trasporti | `/trasporti [linea \| fermata \| pagina \| cerca \| viaggia \| corsa \| ascensore \| annulla \| partenope]` | `mobility/CityNetwork`, `CityTransit` |
| Telefono | `/telefono [mio \| scambia <giocatore> \| accetta <giocatore>]`, `/telefono numero <giocatore> <numero>` (op) | `phone/Phones` |
| Chat | `/urlo <msg>` (70 blocchi), `/sussurro <giocatore> <msg>` (5), `/bisbiglio <giocatore> <msg>` (2) | `street-life/ProximityChat` |
| Svago | `/movida [elenco \| entra \| balla]`; `/farmacia [compra <farmaco>]`; `/calcio …` (circa 30 sottocomandi); `/ultimateteam …`; `/basket [tira]`; `/atletica`; `/palestra [vai]` | `street-life`, `football` |
| Illeciti (da non portare) | `/colpo`; borseggio e furto con scorciatoie di tasti; `/napulitassa`; le missioni di `/napulistrada` | `public-order/CityHeists`, `Pickpocket`, `VehicleTheft`; `street-life/GiorgiaMeloni`; `world/NapoliStreet` |
| Menu | `/compagno <pagina \| azione …>` (circa 40 rotte: atlante, preferiti, obiettivi, ricette, trasporti, case, diario, spese, cooperative, scambi, motorini, economia…) | `interface/CityCompanion` |
| Amministrazione (operatori) | `/napuli canzone\|napoli\|corteo\|stop\|carabinieri <reato>\|meloni\|peppe\|libera\|munaciello\|gigante\|mamma\|ciabatta\|motorino`; `/napuli city stats\|catalog`, `debug performance`, `config`, `reload`; `/napuli npc spawn\|remove\|info\|profilo\|ammetti`; `/napuli map register\|unregister\|analyze\|staff\|property\|remove`; `/napolihardware`; `/citta verifica` | `core/NapuliCommand`, `CityAdmin`, `CityAccessibility`; `world/CityVenues`, `CityPlaces`; `performance/ServerHardwareCommand` |
| Comandi interni dei pulsanti | `/napuliparla`, `/napulicucina`, `/napolivicolo`, `/napulistrada`, `/napulitassa` | protetti da token monouso |

Difetti noti nei comandi: `/napuli map analyze` e `map register` sono definiti in due classi e si sovrappongono; `/napuli shop sector` non controlla i permessi; `/napuli carabinieri` sbaglia la corrispondenza tra parola e reato (sezione 9).

### 3.6 Schermate, HUD e tasti

| Elemento | Classe | Note |
|---|---|---|
| Menu "compagno" (tasto O) | `interface/CompanionScreen` su `NapoliScreen` | barra laterale sopra 500×280, ricerca senza accenti, Ctrl+F, preferiti, 6 categorie |
| HUD e tracker (H) | `interface/HudClient`, `Hud` | soldi con variazione animata, data e ora, stelle del ricercato, barre di reputazione delle fazioni, grado, freccia verso l'obiettivo, fame, calore, igiene |
| Minimappa (Y) | `performance/NapoliRadar` | disco che ruota con lo sguardo, zoom ×1,65 e ×3,3 |
| Notifiche | `interface/NapoliNoticeToast` | deduplicate con contatore |
| Telefono (P) | `phone/PhoneScreen` | 29 stati su una tela virtuale di 248×512 |
| Ufficio del lavoro | `economy/EmploymentScreen` | schede e pagine |
| Cucina | `food/KitchenScreens` | forno e friggitoria, griglie |
| Borseggio | `public-order/PickpocketScreen` | da non portare |
| Radio, musica, download, TV | `media/RadioWheelScreen`, `SongsScreen`, `DownloadScreen`, `TelevisionScreen`; HUD `radio_banner` | ruota "tieni premuto" |
| Scorte dei "vicoli" | `street-life/VicoliInventoryScreen`, `VicoliPerceptionClient` | da non portare |
| Calcio | 10 schermate in `football/` (menu, mosse, statistiche, attributi, carte, calendario, allenamento, bacheca, formazione, TV) e HUD `FootballControlsClient` | |
| Cruscotto dei veicoli | HUD `vehicle_dashboard` (`mobility`) | testi nel codice |
| Nuvolette 3D | `residents/NpcSpeechBubbles` | |
| Dialoghi vanilla decisi dal server | ovunque | atlante, casa, cene, tassa, farmacia, eventi, servizi, guida iniziale |

Tasti: O menu, H pannelli, Y minimappa, P telefono, J musica, R radio (tenuto o toccato), C clacson, X fari, G/V/K/M/B/N/U calcio; W/S e mouse per guidare, Shift per scendere, Spazio sui mezzi pubblici.

### 3.7 Generazione del mondo

| Elemento | Dove | Come |
|---|---|---|
| Dimensione `napuli:napoli` | `world/.../dimension/napoli.json` | tipo overworld, generatore piatto: 1 bedrock, 121 pietra, 5 arenaria, 1 sabbia; suolo a y=63 |
| Mondo principale | mixin `DedicatedWorldStartupMixin`, `NapoliPrimaryWorldMixin` | file marcatore nel salvataggio; niente Overworld, Nether ed End sui server nuovi |
| Primo accesso | `FirstLoginSpawnMixin`, `homes/StarterHomes` | il nuovo profilo nasce in una casa di famiglia libera |
| Nucleo storico (1.024 × 544) | `NapoliMap.build`, `homes/NapoliInteriors` | costruito al primo avvio, poi 79 migrazioni numerate |
| Atlante (4.096 × 1.360) | `NapoliExpansion`, `CityStreets`, `DistrictLife`, `DistrictCharacter`, `NapoliGround` | per chunk al caricamento: coda, 4 chunk per tick, 6 ms, freno sulla CPU, 22 passate con segnali per chunk |
| Monumenti | circa 30 classi `Napoli*` | codice geometrico e 47 stampi NBT (sezione 4.15) |
| Mete, strade, quartieri | `NapoliAtlas` | 53 mete in 16 tipi, 57 strade dritte tra le mete, 22 etichette di quartiere |
| Rilievo e costa | `NapoliExpansion`, `NapoliVesuvio` | tre colline a campana, costa a 15 punti, un Vesuvio "avvicinato" a 170 blocchi |
| Metro | `mobility/CityRailway` | gallerie scavate chunk per chunk |
| Strade in pendenza | `CityStreets` | dislivello massimo di 1 blocco tra tratti vicini |
| Accessibilità | `core/CityAccessibility` | ricerca di percorso su circa 7.000 ingressi, rapporto CSV |

### 3.8 Dati e configurazione

| File | Contenuto |
|---|---|
| `food/.../assets/napuli/kitchen.json` | 39 ingredienti, 34 cibi, 82 ricette, 5 postazioni; generato da `tools/generate_kitchen.py` |
| `economy/.../data/napuli/city/jobs.txt` | 85 professioni × 12 mansioni = 1.020 |
| `economy/.../data/napuli/city/trades.tsv` | 915 lotti di lavorazione (5 tipi, 21 mestieri) |
| `football/.../data/napuli/football/italia-2026-27.tsv` | 266 squadre reali in gironi più un girone dei quartieri |
| `media/.../assets/napuli/radio/programme.tsv` | 91 clip della radio con i tempi della registrazione di partenza |
| `docs/CATALOGO_CITTA.tsv` | catalogo esportato dal gioco (2.964 righe) |
| `city-block-ids.txt` | 57 ID vanilla usati dal codice, controllati da un test |
| `data/napuli/structure/*.nbt` | 47 stampi dei monumenti più un'arena di test |
| `lang/it_it`, `en_us`, `nap_it` | 2.303, 2.303 e 2.509 chiavi; il napoletano traduce anche 214 testi vanilla (morti, menu, biomi) ma lascia 8 chiavi delle armi in inglese |
| Configurazione | `napulicraft-city.json` (circa 37 chiavi), `napulicraft-canzoni.json`, `napulicraft-interface.json` |
| Tag | `napuli:road_surfaces` (blocchi considerati asfalto), `napuli:confiscable_weapons`, `mineable/pickaxe` |
| Ricette, advancement, loot | 43 mobili (tutte senza forma; tre usano gli stessi ingredienti), 82 + 3 di cucina con 82 advancement, 7 telefoni con advancement, 6 materiali, 4 macchine della palestra, 3 veicoli, la ciabatta |

### 3.9 Suoni (125 eventi)

| Categoria | Eventi | Origine |
|---|---|---|
| Veicoli | 5: motore d'auto e di moto, clacson d'auto e di moto, urto | sintetizzati da `tools/GenVehicleAudio.java` (armoniche, vibrato, saturazione) |
| Situazioni musicali | 12, vuote: radio, notte, morte, ospedale, furto, lite, amore, diamanti, risveglio, nether, vittoria, gigante | riempite con la musica dell'utente |
| Horror | urlo (vuoto), risata (strega vanilla) | |
| Vocali e meme | 10 `vocale_*`, `justin_crowd` | provenienza non documentata |
| Radio | 95: 4 sigle e 91 clip in streaming | provenienza non documentata |
| Vanilla riusati | note block (squillo, sirena, fischio), pistone, incudine, porte di ferro, warden, villico | |

### 3.10 Pacchetti di rete (circa 31)

| Modulo | Payload (direzione) |
|---|---|
| interface/core | `notice`, `hud_v4` (18 campi ogni 10 tick), `companion_hud`, `companion_board` (fino a 512 voci), `city_verification` (server → client); `city_effect_preferences` (client → server) |
| residents | `npc_speech` (server → client, con ripiego sul messaggio sopra la hotbar) |
| mobility | `vehicle_control` (client → server: clacson o fari, con limiti di frequenza) |
| phone | `phone_state`, `phone_services` (server → client); `phone_action` (client → server, 27 operazioni); `phone_voice` (nei due sensi, 1.280 byte di audio) |
| public-order | `pickpocket_view` (server → client), `pickpocket_take` (client → server) |
| economy | `employment_offers` (server → client) |
| football | `football_menu`, `football_controls_v3`, `football_action`, `football_stats`, `football_cards`, `ultimate_gallery`, `football_calendar`, `football_training`, `football_frame` (server → client); `football_leave` (client → server) |
| media e street-life | `song_play`, `song_stop`, `television_program` (server → client); `radio_tune` (client → server); `vicoli_select`, `vicoli_selection` |

Tutti i codec controllano lunghezze e conteggi anche in lettura. Molte azioni del client non usano pacchetti: sono comandi lanciati dai pulsanti dei dialoghi.

### 3.11 Mixin (23)

| Mixin | Bersaglio | Scopo |
|---|---|---|
| `ConsumableMixin` | `Consumable.onConsume` | ogni cibo aggiorna sazietà e calore |
| `CraftedStackMixin` | `ItemStack.onCraftedBy` | conta le pizze per la reputazione |
| `PlacedBlockMixin` | `BlockItem.placeBlock` (inizio e fine) | blocca le costruzioni non permesse e registra i blocchi dei giocatori |
| `SeatMarkerAccessor` | `ArmorStand.setMarker` | sedute e ascensori |
| `CityEntityManagerAccessor` | `ServerLevel.entityManager` | sapere se un'entità è caricata anche durante lo scaricamento |
| `ProximityChatMixin` | `PlayerList.broadcastChatMessage` | chat entro 15 blocchi, avvolgendo solo l'invio (firme intatte) |
| `FirstLoginSpawnMixin` | `PrepareSpawnTask.start` | primo spawn nella casa di famiglia |
| `NapoliWorldLoadMixin` | `loadLevel` | costruisce il nucleo prima dei chunk di spawn |
| `CityGenerationMixin` | `Level.setBlock` | rallenta la costruzione se la CPU è sotto pressione |
| `DedicatedWorldStartupMixin` (server) | `Main.main` | cartella del salvataggio e file marcatore |
| `NapoliPrimaryWorldMixin` (server) | `MinecraftServer.createLevels`, `overworld()`, spawn | Napoli al posto dell'Overworld |
| `SoundBufferLibraryMixin` (client) | `SoundBufferLibrary.getStream` | audio dell'utente in streaming da un namespace inventato |
| `FootballPlayerModelMixin` (client) | `PlayerModel.setupAnim` | pose del calcio |
| `GymBenchRendererMixin` (client) | `AvatarRenderer.setupRotations` | sdraiarsi sulla panca |
| `VehiclePassengerModelMixin` (client) | `PlayerModel.setupAnim` | passeggeri in piedi, mani sul volante o al corrimano |
| `CompanionMenuKeyMixin` (client) | `Minecraft.handleGlobalKeyPress` | il tasto O non viene preso dalla scorciatoia vanilla |
| `PhoneCameraMixin` (client) | `Camera` | prima persona e "lente" nella posizione del telefono |
| `PhoneGameRendererMixin` (client) | `GameRenderer` | nasconde mano e contorni e copia il ritaglio 3:4 dell'immagine |
| `VicoliUseMixin`, `VicoliAvatarModelMixin`, `VicoliAvatarItemMixin`, `VicoliHandItemMixin`, `VicoliHandsRendererMixin` (client) | input e render della mano e del corpo | animazioni d'uso delle sostanze: da non portare, ma la tecnica serve per strumenti e oggetti di scena |

---

## 4. Analisi sistema per sistema

Per ogni sistema: che cosa fa per il giocatore, come è fatto (classi e logica a parole, numeri), qualità, e il rimando alle idee della sezione 7. Le API sono quelle di 26.4, le stesse nostre.

### 4.1 Avvio, configurazione, amministrazione

- **Che cosa fa.** Avvia un centinaio di sistemi, legge la configurazione della città, offre comandi da operatore per creare o rimuovere residenti, vedere statistiche, esportare il catalogo, misurare l'hardware.
- **Come.** `core/Napuli` registra tutto in ordine fisso; `CityLifeConfig` legge `napulicraft-city.json` con Gson e **interi stretti** (1.5 o un numero troppo grande vengono rifiutati), limita ogni valore, applica migrazioni versionate solo ai preset vecchi completi, conserva le chiavi sconosciute e scrive in modo atomico; se il file è invalido restano le impostazioni precedenti (c'è un GameTest). `CityAdmin` crea residenti con un budget (minimo tra richiesta, 48 e limiti dei visibili), a spirale su blocchi percorribili, e li ripulisce alla morte; esporta il catalogo in TSV su un thread di I/O e risponde sul thread del server. `ServerHardwareCommand` interroga CPU, RAM, scheda madre e dischi in modo asincrono.
- **Qualità.** Configurazione esemplare; avvio fragile perché l'ordine dei `register()` è implicito e tutto dipende da tutto.
- **Per Trapani:** NC-97 (esportazione dei testi), NC-99.

### 4.2 Popolazione a tre livelli

- **Che cosa fa.** La città sembra abitata da 50.000 persone, ma solo circa 690 hanno una vita completa e salvata; gli altri sono passanti credibili che si possono "fermare" e far diventare residenti.
- **Come.**
  - *Censimento* (`residents/NapoliCivicLife`, `CitySimulation`): 120 nel nucleo più 570 nei quartieri (6 famiglie da 5 per quartiere), fino a 1.280. Ogni 20 tick: calendario, al massimo 32 giorni recuperati per volta (paghe, mutui, coppie, nascite, eredità), bisogni ogni 600 tick (al massimo 12 passi arretrati), comparsa di al massimo 8 cittadini al secondo.
  - *Popolazione virtuale* (`performance/VirtualPopulation`): ogni indice fino a 5 milioni genera un profilo deterministico (nome, età, mestiere, saldo calcolato in forma chiusa) da `SplittableRandom(seme ^ indice·φ)`; l'UUID deriva dall'indice. **Si salvano solo le eccezioni** (morti, stabiliti, presenti) come insiemi di interi. Ogni secondo crea al massimo 4 passanti (1 se la CPU è all'80%), 14 posti per giocatore di giorno e 4 di notte, a rotazione tra lavoratore di un luogo vicino, residente del quartiere, visitatore e passante; li fa comparire su lastricato non visto, ad almeno 3 blocchi da altri NPC, con un tetto per chunk.
  - *Riserva* (`CityPopulationReserve`): 250.000 candidati deterministici consultabili e ammissibili nel censimento da un operatore.
  - *Limiti*: 112 residenti per giocatore entro 96 blocchi, 288 in tutto, 96 passanti (8 per chunk).
  - *Livello di dettaglio*: l'entità decide ogni 40, 160 o 600 tick se un giocatore è entro 32, entro 80 o oltre; oltre 128 blocchi non si muove.
  - *Comparsa fuori vista* (`ResidentArrival`): nessun giocatore entro 12 blocchi e punto fuori dal cono visivo (prodotto scalare maggiore di 0,35 più un raycast entro 72 blocchi).
- **Qualità.** Identità deterministiche e operazioni idempotenti verificate dai test. Ma ogni scrittura copia l'intera mappa, alcuni cicli sono quadratici, il record della vita ha 14 campi ricostruiti a mano ovunque.
- **Per Trapani:** le basi le abbiamo già adottate (NPC_SIMULATION.md). Nuove: NC-22, NC-23, NC-33.

### 4.3 Routine, spostamenti e vita domestica

- **Che cosa fa.** I cittadini mangiano, dormono, lavorano, vanno a scuola, fanno la spesa e le faccende; si vedono piatti, bucato e spesa; aspettano in fila alle porte e alle fermate.
- **Come.**
  - *Scelta dell'attività* (`CityHabits`): una cascata di priorità (salute sotto 45 → cure; fame sotto 18 → mangiare; poi igiene, sonno, turni di notte, ladri, vita notturna, scuola 2500–8000 nei feriali, lavoro, pasti, faccende, TV o socialità secondo il carattere), con uno scarto d'orario personale di ±180 tick ricavato dall'UUID.
  - *Posizione unica* (`CityJourneys`): la posizione autorevole è l'entità se esiste, altrimenti un **viaggio astratto** con tappe e orario d'arrivo (0,10–0,13 blocchi al tick) interpolato nel tempo. I residenti lontani vengono "virtualizzati" e il viaggio salvato.
  - *Pendolari* (`CityRoutines`): bus e tram con pazienza di 600 tick (1.200 per i tranquilli), poi a piedi; con la pioggia tappe al coperto.
  - *Code* (`CityMovement`): file d'attesa con prenotazioni a scadenza per porte, fermate e postazioni (massimo 16 persone, biglietti validi 240 tick), anche per i giocatori.
  - *Navigazione* (`ResidentNavigation`): scale a pioli come nodi verticali, botole che si aprono, deviazioni laterali con attese crescenti da 40 a 160 tick.
  - *Vita domestica*: `CityTraces` (fino a 8 piatti, 12 capi di bucato ritirati quando piove, spesa portata in dispensa, lampade guaste) mostrati come `ItemDisplay` non salvati entro 72 blocchi; `CityDomestic` e `DomesticMeals`, il **pasto in 6 fasi** (frigo, preparazione, fornello, tavola, mangiare, piatti) da 120 tick ciascuna, con ingredienti consumati davvero da un barile-frigo e un blocco che cambia quando la tavola è apparecchiata; accordi di famiglia (cucina chi è più bravo, i piatti a turno, chi fa la spesa, chi accompagna i figli); `homes/CityHomeUse`, 12 punti d'uso per casa che contano solo se l'NPC arriva, vede il mobile e ci resta.
- **Qualità.** Tutto è fisicamente coerente. Ma `CityTraces` scorre tutte le entità ogni 100 tick e piazza blocchi nel mondo da solo; alcune regole sono di genere (le donne prendono il letto a est).
- **Per Trapani:** NC-16, NC-22, NC-34, NC-35, NC-39.

### 4.4 Relazioni, voci, favori e richieste

- **Che cosa fa.** Ogni vicino ha un rapporto con il giocatore e con gli altri vicini; le voci girano; i vicini chiedono aiuto per problemi veri.
- **Come.**
  - *Tra cittadini* (`CityRelationships`): affinità +1 al giorno tra conviventi e colleghi, +2 al primo incontro del giorno; compleanni, traslochi, lutto di 3 giorni, separazione dopo 3 giorni di affinità sotto 25.
  - *Con il giocatore* (`CitySocial`): fiducia iniziale 50, +1 al giorno per incontro, +8 per un favore, −25 per un'aggressione, +5 per le scuse (fino a 60); prezzi al 125% o al 90% secondo la fiducia.
  - *Promesse* (`CityCompanionship`): portare due pani entro domani; se manchi, −10 e una voce negativa. Anche visite, inviti, passaggi in auto, oggetti restituiti, testimonianze.
  - *Voci* (`CityReputation`): ogni voce ha una fonte e la catena di chi l'ha riferita; credibilità 100 per il testimone diretto, tre quarti a ogni passaggio; al massimo 8 passaggi ogni 200 tick, solo tra persone legate o che chiacchierano entro 6 blocchi; effetto massimo ±20; scadenza 14 giorni.
  - *Richieste* (`economy/CityRequests`): nascono da scorte basse, malattia, fame, un oggetto davvero perso; il compenso (8–10 €) **viene tolto al cittadino quando accetti** e gli torna se la richiesta scade; massimo 3 per giocatore.
  - *Obiettivi personali* (`interface/CityPersonalGoals`): ogni 30 s un cittadino può avere un obiettivo (forno guasto da riparare con 4 lingotti, accompagnamento al municipio, colletta per la casa); prometti aiuto entro 3 giorni, se manchi reputazione −6 e un ricordo negativo.
- **Qualità.** Ottimo modello: niente soldi creati dal nulla, conseguenze ricordate, voci tracciabili.
- **Per Trapani:** NC-26, NC-27, NC-28, NC-25.

### 4.5 Dialoghi, scene di strada, nuvolette e gesti

- **Dialogo libero, senza IA** (`CityConversation`, `CityDialogue`). Il giocatore scrive nel campo di testo di un dialogo vanilla (160 caratteri); il pulsante esegue un comando. Il testo viene normalizzato (accenti tolti, minuscole), l'argomento si trova con **parole chiave intere** in un ordine fisso (congedo, indicazioni, famiglia, aiuto, lavoro, gusti, notizie, salute, programmi, saluto, sconosciuto); le domande di seguito riprendono l'argomento precedente. La risposta nasce dallo stato della simulazione: bisogni, turno, famiglia (solo con fiducia almeno 30), obiettivi, voci, meteo, indicazioni con direzione e metri. "Hai visto…?" consulta solo gli **avvistamenti personali**: ogni 200 tick 16 osservatori a rotazione annotano fino a 4 vicini visibili entro 12 blocchi, validi 2 giorni; la risposta dice quanto tempo fa e avverte che la persona può essersi spostata. Il cittadino si ferma al massimo 30 s, ascolta un giocatore alla volta, ricorda ogni coppia separatamente. Limite: le frasi sono in italiano dentro il Java.
- **Corteggiamento** (`NapoliDialogue`): cinque ragazze con indicatori di interesse e "passione". Da non portare (sezione 8).
- **Scene di strada** (`StreetDialogue`, `NeighbourScenes`): 55 scambi da 6 battute (apre, risponde, un terzo che arriva nel 75% dei casi, accoglie, riprende, chiude) in 7 mazzi senza ripetizioni; la coppia si sceglie tra i 12 residenti liberi più vicini entro 15 blocchi, alla stessa quota; massimo 12 scene; la scena avanza ogni 5 tick e ogni battuta dura 100–240 tick; alla fine socialità e affinità +2. Nella versione attuale l'argomento dipende dal genere e c'è un disturbatore che urla un insulto: parti da non portare.
- **Nuvolette** (`NpcSpeech`, client `NpcSpeechBubbles`): battuta inviata entro 32 blocchi; sul client pagine larghe 164 pixel con al massimo 6 righe, coda di 6 pagine per persona e 64 persone, dissolvenza in 5 e 16 tick, portata ridotta a 12 blocchi nel profilo leggero; disegno con la nuova pipeline (`submitText`). Ripiego sul messaggio sopra la hotbar per i client senza mod.
- **Gesti e movimento** (`CityGestures`, client `ResidentMotion`): il server sceglie ogni 10 tick un gesto dall'attività (tagliare, mescolare, portare, lavare, scrivere) o dall'umore; il client anima tutto in Java: arti in due segmenti, gamba con IK a due ossa, fusione delle pose con curva quintica, "istantanea" quando un'azione si interrompe, dettaglio pieno entro 42 blocchi (20 nel profilo leggero), respiro, sopracciglia che si alzano parlando, borse e trecce che oscillano, opzione "movimento ridotto".
- **Per Trapani:** NC-24, NC-25, NC-29, NC-30, NC-31.

### 4.6 Folklore

- **Munaciello** (`Munaciello`, `MunacielloFriendship`): di notte o al buio, 8% ogni 30 s per giocatore, compare a 10–18 blocchi, ti pedina, a 2 blocchi ruba un oggetto a caso e scappa; se conosce l'ultima cassa che hai aperto ci nasconde la refurtiva con qualche moneta. Il cornicello in mano lo ferma; un dolce lo blocca; tre dolci lo addomesticano. Ucciderlo aumenta la "raggia", salvata sul giocatore.
- **Gigante** (`MunacielloGigante`): con raggia 3 arriva di notte a 28–44 blocchi; resta immobile finché non lo guardi per 12 tick (come l'Enderman), poi carica con battito cardiaco, urlo e Oscurità; smette dopo 32 s, se lo perdi di vista, sotto una luce forte, lontano, all'alba.
- **Spiriti** (`world/NapoliScenes`): l'anima della cripta dà Oscurità e Lentezza se non hai il cornicello e si placa con una candela; Partenope di notte sul lungomare; la Bella 'Mbriana in Galleria dà effetti utili.
- **Qualità.** Ciclo di folklore ben costruito, ma con un'escalation horror, una devozione reale (le anime dei defunti) usata come spavento e un'uccisione che "fa arrabbiare".
- **Per Trapani:** NC-37, NC-38. Gigante e anime: sezione 8.

### 4.7 Lavoro ed economia

- **Portafoglio** (`world/NapoliStreet`): 0–99.999 €, un unico metodo di accredito con registro delle ultime 100 voci (giorno, ora, importo, saldo, motivo codificato). Casse separate per botteghe e attività.
- **Fondo comunale** (`WorkEconomy`): parte da 50.000 €; entra il 25% delle vendite, biglietti, taxi, tasse, tariffe; escono stipendi, lavorazioni, riparazioni, cooperative; se è vuoto la paga resta da riscuotere. Alcuni flussi però creano o distruggono denaro fuori dal fondo.
- **Prezzi**: nessuna inflazione; fiducia, eventi e scarsità (fino al +50% con scorta zero).
- **Filiera del pane** (`CityEconomy`, `BakeryStock`, `DistrictShops`): grano consegnato ogni mattina, macinato e cotto ogni 30 s solo se c'è un venditore; incarico di consegna quando il grano scende sotto 24 (12 € entro 5 minuti, poi 6 €). Botteghe di quartiere con prodotti base e 11 alcolici.
- **Mercati**: `CityResourceMarket` (1.537 oggetti vanilla in 9 reparti, riacquisto a circa un quarto, lotti da 8 per gli oggetti economici, ordini per il giorno dopo) e `CityMarket` (attività registrate con settore e catalogo filtrato da espressioni regolari). **Probabile exploit**: il settore edilizia venderebbe a circa 2 € oggetti che l'altro mercato ricompra a centinaia di euro (sezione 9).
- **Otto contratti a ore** (`NapoliEmployment`, `WorkResources`): falegname, fornaio, mercante, netturbino, giardiniere, pescatore, facchino, corriere, 8–12 €/h. Ciclo: timbri, ricevi l'attrezzo, prendi la materia prima, lavori al banco, consegni. Le ore contano entro 16 blocchi, al massimo 8, e si fermano dopo 2 ore senza attività. Aree rinnovabili: querce che ricrescono di notte, campo di grano.
- **Carriera** (`WorkCareer`): Apprendista, Qualificato, Specialista, Maestro (60/180/400 XP, costi 20/40/60 €); attrezzi ferro → diamante → netherite con **numero di serie** che invalida la copia vecchia; riparazioni e sostituzioni.
- **Apprendistato** (`WorkApprenticeship`): esercizio in 3 fasi descritte a testo al banco del mestiere, massimo 4 al giorno, livelli che alzano la paga; commesse con il compenso riservato subito.
- **Mille mestieri** (`CityTrades`, `CityTradesCatalog`): 85 professioni più 915 lotti da `trades.tsv` (assemblaggio, fornitura, taglio, tintura, cottura); un lotto al giorno durante il turno; gli NPC ricevono un lotto in base all'UUID e comprano gli ingredienti mancanti col fondo. In più 1.020 mansioni (`CityJobCatalogue`) e assunzioni di NPC con turni pagati in anticipo e rimborsati (`CityPrivateWorkshop`).
- **Altro**: guasti delle linee di trasporto da riparare (`CityWorkIncidents`), cooperative di giocatori con quote proporzionali e compenso riservato (`CooperativeJobs`), scambio tra giocatori con conferme azzerate a ogni modifica e regolamento atomico (`PlayerTrade`), lavoretti una tantum (`NapoliLocalJobs`), la tassa (`TaxPayment`, da non portare).
- **Qualità.** Invarianti solide e test che eseguono tutti i 1.000 mestieri e tutti i 915 lotti. Ma sei sistemi di negozio e due cataloghi di mestieri si sovrappongono, i prezzi non sono coerenti, i dati stanno nel classpath (non modificabili con un datapack), la documentazione dice +4 €/h per grado e il codice +2.
- **Per Trapani:** NC-40–NC-49.

### 4.8 Case

- **Immobili** (`CityLivingHomes`, `world/NapoliMergellina`): 35 in vendita (7 da 240 a 540 €, 28 da 590 a 1.805 €), 28 corti pubbliche e le case dei quartieri a prezzo zero.
- **Contratti** (`CityHousingFinance`, `CityProperty`): acquisto in contanti vicino al cartello; affitto con acconto di un dodicesimo e rata di un diciottesimo del prezzo; mutuo con il 20% di anticipo e 12 rate sul resto più il 10%. Ogni 7 giorni di gioco 2 € di bollette più la rata, pagamento automatico se ci sono i soldi, contratto chiuso dopo 3 insoluti; vendita all'80% meno i debiti. Gli NPC comprano anche col reddito del partner. Dal telefono si lavora con **preventivi a token** che scadono e con una fotografia di prezzo, proprietario e conto: se qualcosa cambia la conferma viene rifiutata.
- **Ospiti e permessi** (`HouseGuests`, permessi in `CityProperty`): chi ospita (proprietario, inquilino o residente NPC) invita giocatori o NPC entro 32 blocchi; tre capacità separate (porte, elettrodomestici, contenitori), ruoli "ospite" e "coinquilino"; revocare chiude subito l'inventario aperto; gli inviti decadono se cambia chi ospita. Chi entra senza permesso viene riportato all'ingresso; cliccare la porta suona il campanello; la chiave di un'altra casa non apre.
- **Capienza** (`HousingCapacity`): 5 occupanti per casa, NPC e giocatori insieme, invitati esclusi; ricalcolata **a ogni tick** su tutti (costosa).
- **Arredare** (`HomeCustomization`, `/arreda`): 8 mobili da 10 a 65 € con acquisto atomico; i mobili piazzati vengono registrati (fino a 64 per casa) e gli NPC li usano; si possono spostare; pavimenti 3×3 in legno o pietra a 3 € a mattonella.
- **Igiene** (`NapoliHygiene`, `NapoliShower`): 0–100, scende col tempo, Debolezza sotto 15; si recupera con lavabo, bidet, vasca e doccia.
- **Interni** (`ApartmentRooms`, `NapoliInteriorLayout`, `NapoliHomeDecor`, `CityArchitecture`, `NapoliHomeDetails`, `NapoliResidentialFinish`): piante complete con stanze **preparate in memoria, verificate e poi applicate**; la pianta è separata dalle regole di posa (interfaccia `Fixture`), così la stessa pianta serve a generare e a riparare senza distruggere; circa 55 accessori per casa lasciando liberi i passaggi; esterni con zoccolo, cornici, persiane fatte con botole, coppi, parapetti, tende a strisce, targhe col civico. Gli aggiornamenti girano solo vicino ai giocatori, una volta per chunk, mai sopra blocchi dei giocatori o contenitori pieni.
- **Qualità.** Autorità del server su prezzi e permessi, buoni test. Ma testi italiani nel codice, tre ricette con gli stessi ingredienti, doccia non ottenibile, e una **probabile falla**: `/casa affitta` e `/casa mutuo` non sembrano limitati ai 35 immobili (sezione 9).
- **Per Trapani:** NC-6, NC-34, NC-56–NC-60.

### 4.9 Cucina

- **Che cosa fa.** Ingredienti da risorse vanilla rinnovabili, preparazioni crude al tavolo, cottura in forno o in friggitoria, 82 ricette con effetti; barre "fame" e "calore"; un enigma.
- **Come.** `kitchen.json` (39 ingredienti, 34 cibi, 82 ricette) è generato da uno script che produce anche modelli, advancement, traduzioni e il documento delle ricette; `NapoliKitchen.register()` lo legge e si ferma se il catalogo è sbagliato. Due tipi di ricetta di cottura propri (`wood_baking`, `oil_frying`) costruiti su `AbstractCookingRecipe`, 10 s e un combustibile per 2 porzioni; le ricette si sbloccano col primo ingrediente. Effetti notevoli: una cura di gruppo per chi è in squadra entro 16 blocchi; un dolce che indebolisce i mostri vicini; dolci che danno velocità e poi nausea; piatti rari con bonus forti seguiti da "sazietà estrema"; acqua di cocomero che abbassa il calore. La "fame" (0–60) **ingrandisce e rallenta il giocatore**; il "calore" (0–100) sale al sole nei biomi caldi e scende in acqua, sopra 80 dà Debolezza. Una borsa del fritto si ricarica di una porzione al minuto, solo a giocatore collegato. Con la reputazione da pizzaiolo arrivano **pizzaioli armati** ad aiutarti nelle missioni dei clan.
- **Qualità.** Codice ordinato, test che verificano che ogni ricetta si possa ottenere e che i contenitori tornino indietro. Incoerenze tra testi e codice (la fornace vanilla rifiuta ciò che la descrizione dice di cuocere lì), texture inutilizzate.
- **Per Trapani:** NC-50–NC-54. Pizzaioli armati, ingrassamento e ubriachezza comica: sezione 8.

### 4.10 Telefono

- **Che cosa fa.** Sei telefoni di marca con batteria, 29 schermate: home per tre "sistemi", mappe con GPS, contatti, scambio contatti, messaggi con ricevute, telefonate vocali, servizi cittadini, fotocamera e galleria, note, calcolatrice, impostazioni, un "browser Tor", collegamenti a calcio e carte.
- **Come.**
  - *Protocollo* (`PhonePacket`, `Phones`): token casuale a ogni apertura; il server manda la fotografia completa dello stato al massimo una volta al secondo e solo se è cambiata; il client chiede un aggiornamento ogni 40 tick; testo ripulito; 27 operazioni; limiti di 12 azioni e 30 frammenti audio al secondo.
  - *Interfaccia* (`PhoneScreen`): tela virtuale di 248×512 unità scalata in modo uniforme; pannelli disegnati riga per riga; **ogni elemento cliccabile è un vero pulsante o campo vanilla** posizionato sulla tela, così focus, lettura vocale e test funzionano da soli; pagine invece dello scorrimento; bozze per contatto; invii "in attesa" finché il server non conferma.
  - *Numeri e dati*: numero casuale univoco; rubrica personale; scambio entro 8 blocchi con doppio consenso; i dati appartengono all'account, non all'oggetto (un telefono rubato non mostra le chat).
  - *Fotocamera* (`PhoneCameraMixin`, `PhoneGameRendererMixin`, `PhonePhoto`): la "lente" si sposta dove sta il telefono in mano, campo visivo di 56° su un ritaglio 3:4; dopo gli effetti finali il ritaglio viene copiato sulla GPU in una texture di anteprima; lo scatto si salva su un thread di I/O; la galleria carica le ultime 24 foto ridotte.
  - *Servizi* (`PhoneServices`, `PizzaDelivery`): pizza portata da un fattorino in motorino dalla pizzeria più vicina e **pagata alla consegna** (prima di addebitare il server simula l'inventario); taxi con tariffa a distanza; carro attrezzi; 112 con attesa tra due chiamate e un carabiniere che compare alle spalle, fuori vista; 118 con ambulanza. L'UUID dell'attore coincide con quello della prenotazione: dopo un riavvio non nascono doppioni.
  - *Voce* (`PhoneAudio`): audio PCM a 16 kHz in frammenti da 40 ms, inoltrato dal server solo all'interlocutore.
- **Qualità.** Protocollo solido e prudente. Ma classe da 67 KB, marchi e loghi reali ovunque, un marchio sabotato di nascosto, audio non compresso, microfono delicato per minori, un'app che avvia il vero Tor Browser.
- **Per Trapani:** NC-12, NC-61–NC-65.

### 4.11 Mobilità

- **Guida** (`Motorino`, `CityVehicle`): i veicoli sono Mob cavalcabili, così predizione e sincronizzazione sono quelle vanilla; le collisioni tra veicoli si aggiungono dentro `move()`; velocità a regime 65–80 km/h; sterzo con lo sguardo.
- **Danni** (`VehicleMechanics`): condizione 0,05–1; sotto il 10% motore guasto, velocità scalata, fumo sotto il 35%, fari spenti sotto il 15%; urto riconosciuto dal calo di velocità e da una sonda in avanti, gravità proporzionale al quadrato della velocità, l'altro veicolo riceve l'80%; **i pedoni non vengono mai feriti**; condizione salvata per UUID.
- **Fari e clacson**: ogni 4 tick, per i veicoli entro 64 blocchi da un giocatore, tre punti davanti al muso diventano blocchi `light` di livello 14 solo nelle celle d'aria, registrate per chunk per ripulirle dopo un crash; gli NPC suonano un colpo di cortesia dopo 6 tick con un pedone davanti, poi un colpo forte e una lamentela.
- **Traffico NPC** (`CityRoutes`, `RoadDriving`): grafo grande su griglia con A* e cache, poi A* locale su "tratti" (blocco più direzione) con costi per curve, inversioni, salite, marciapiedi, veicoli fermi; velocità ammessa calcolata dalla distanza di frenata; sterzo massimo 15° per tick; nelle strade strette chi non ha precedenza accosta; un veicolo bloccato per 240 tick si ritira.
- **Precedenze senza semafori** (`RoadTraffic`): ogni veicolo pubblica un'"intenzione" valida 2 tick; agli incroci si confrontano i tempi d'arrivo e, se troppo vicini, vale una priorità (linea 5, ambulanza 4, polizia 3, carro in servizio 2, altri 1); non si entra se oltre l'incrocio non c'è spazio; i pedoni fermi in corsia vengono avvisati e cercano un rifugio sul marciapiede.
- **Residenti al volante** (`CityMobility`): mezzo fisso per persona (30% motorino, 20% auto, 50% mezzi pubblici; minorenni sempre sui mezzi); si guida solo oltre 64 blocchi; il veicolo nasce con UUID fisso e sparisce all'arrivo; fuori vista il viaggio è interpolato.
- **Trasporto pubblico** (`CityNetwork`, `CityRailway`, `CityLift`): 10 linee e 51 fermate (metro, bus, tram, notturno). Gli **orari sono una funzione del tempo** (tempo − epoca − ritardo del singolo mezzo) con 80 tick di sosta e una flotta calcolata dal ciclo; un mezzo è entità solo entro 96 blocchi da un giocatore; ritardi personali, pioggia, sciopero, manutenzione; itinerari con cambi (Dijkstra con penalità per il cambio); biglietto da 2 € con cambi inclusi per 6.000 tick; la metro scava le gallerie chunk per chunk; gli ascensori sono un ArmorStand marker invisibile interpolato in 3 fasi.
- **A bordo** (`VehicleCabin`, `Boarding`): Spazio per alzarsi o sedersi, W/S per camminare nel corridoio, porte che si aprono a veicolo fermo, salita animata nello spazio del veicolo.
- **Servizi** (`RoadsideMechanic`, garage dei motorini, `CityPassengers`): carro attrezzi a stati salvati (arrivo, ispezione, riparazione o carico sulla rampa, officina, ritiro); gettoni dei motorini con un contatore di "generazione" contro le copie; passeggeri NPC che si stressano se guidi male.
- **Grafica e audio**: modelli in Java con interni veri (sedili, volante, pali, corrimano), ruote quasi tonde fatte di cubi incrociati, atlante 512×512 a colori piatti; animazioni procedurali di ruote, sterzo, rollio, porte, rampe, lampeggianti; motori sintetizzati, al massimo 12 suoni entro 40 blocchi.
- **Qualità.** Server autoritativo e virtualizzazione spinta. Costi alti (molte ricerche di entità per veicolo, A* fino a 5.400 nodi, fari che riscrivono blocchi), righe compresse, coordinate fisse.
- **Per Trapani:** NC-66–NC-73.

### 4.12 Ordine pubblico

- **Reati** (`Carabinieri`): dieci tipi con gravità e raggio dei testimoni (furto 1/28, rapina 3/52, pizzo 2/40, spari 2/56, aggressione 3/64, casco 1/20, vandalismo 1/32, violazione di domicilio 1/32, omicidio 4/72, contrabbando 2/8); oltre i 48 blocchi il reato "si sente" anche senza vista; se nessuno vede, nel 30% dei casi una vecchia alla finestra chiama il 112.
- **Arresto e pene**: un contatore di "presa" sale a ogni tick di contatto con l'agente e scende di 2 senza; a 25 (circa 1,25 s) scatta l'arresto. Si sequestrano gli oggetti marcati come rubati; con gravità 1 e almeno 15 € si paga una multa, altrimenti si confiscano le armi e si sconta una detenzione di 90–270 s. **Il denaro guadagnato col crimine non viene mai toccato.**
- **Centrale e tattiche** (`PoliceDispatch`, `PoliceTactics`): ogni 20 tick una fotografia delle assegnazioni; allarmi ordinati per gravità; un caposquadra per sospetto e poi altri ruoli, sempre l'agente libero più vicino entro 80 blocchi; squadre da 3 o da 5 secondo la gravità. Il caposquadra punta al sospetto, gli altri si mettono sui fianchi 3 blocchi di lato e fino a 6 avanti; perso il contatto, perlustrano attorno all'ultimo avvistamento.
- **Avvistamenti e fuga** (`PoliceSearch`, `PoliceManhunt`): gli agenti ricevono **solo l'ultima posizione osservata**; la fuga avanza solo se sei al coperto (al chiuso o con un ostacolo entro 4 blocchi su 8 raggi) e nessuno ti vede: servono 20 s continui.
- **Scavo**: un agente incastrato può rompere **solo blocchi piazzati da giocatori**, entro 3 blocchi, con un piccone, la velocità vanilla, le crepe visibili e il rispetto della regola `mobGriefing`.
- **Mezzi e pattuglie** (`PoliceVehicles`, `PolicePatrols`): moto per il caposquadra, auto per gli altri; due ruoli vanno 12–24 blocchi più avanti e fanno un **posto di blocco** con l'auto girata per 15 s; pattuglie per zona con identità che dipende da zona, posto e turno, create al massimo 4 ogni 100 tick e rimosse fuori vista.
- **Custodia e carcere** (`PrisonEscort`, `ParadeCustody`, `NapoliPrison`, `PrisonSecurity`): manette, auto di custodia, scorta **a piedi senza teletrasporti** con controllo delle collisioni attraverso cancelli a doppio varco, 20 celle, ora d'aria e appello, rilascio al cancello; piani di riserva se l'auto non arriva; ticket di chunk per tenere caricato il percorso.
- **Prove** (`CityCrimeEvidence`): fino a 12 testimoni entro 16 blocchi che vedono sia la vittima sia il colpevole, con data e luogo, validi 7 giorni; il testimone te lo racconta e riconosce un suo oggetto se lo hai in mano.
- **Altro**: denuncia della vittima dopo 3 s mentre si allontana (`CityResidentSafety`); borseggio del giocatore con una schermata (`Pickpocket`); borseggiatori NPC notturni da fermare (`CityThieves`); colpi in banca e nei negozi (`CityHeists`); furto di veicoli anche della polizia (`VehicleTheft`); controllo antidroga (`PoliceInspection`); due fazioni inventate con missioni ricompensate tra cui il pizzo (`NapoliFactions`).
- **Qualità.** Regole di inseguimento eque, scavo limitato, custodia fisica, 59 GameTest. Ma il crimine conviene sempre, lo stato di ricercato si perde col logout, alcuni bug (sezione 9), e contenuti inaccettabili per noi (sezione 8).
- **Per Trapani:** NC-74–NC-82.

### 4.13 Media e vita di strada

- **Situazioni musicali** (`Music`, `Situazioni`, `Songs`): il server dice quale momento è (morte, lite, furto, vittoria, notte, risveglio…) con priorità e pause minime; il client sceglie il brano tra quelli del giocatore e parte dal ritornello con una dissolvenza.
- **Musica dell'utente** (`UserMusic`, `SoundBufferLibraryMixin`): cartella con sottocartelle-stazioni, MP3, OGG e WAV convertiti in mono (necessario per l'audio posizionale), streaming da un namespace inventato. Importazione da URL con molte protezioni ma rischi residui. Dirette di due radio reali.
- **Radio del motorino** (`Radio`, `RadioTalk`, `RadioWheelScreen`): ruota "tieni premuto" e banner; la radio "parlata" è davvero sincronizzata con un "cue" a 64 bit (tick d'inizio più indice) e un mazzo senza ripetizioni deciso dal server; chi arriva a metà aspetta il pezzo successivo. La musica sincronizza solo il numero della stazione.
- **TV** (`NapoliBroadcast`, `TelevisionScreen`): canali per televisore (sport, notizie, meteo, coppe), partite simulate con risultati deterministici, festa in piazza se vince la squadra di casa.
- **Chat di prossimità** (`ProximityChat`, `ProximityChatMixin`): 15 blocchi, urlo 70, sussurro 5, bisbiglio 2; il mixin avvolge solo l'invio, così firme e filtri vanilla restano intatti; la distanza si ricontrolla alla consegna.
- **Notte, cene, scene** (`CityNightlife`, `CityMovida`, `CityDanceFloor`, `CityGatherings`, `NapoliStreetMemes`): escono solo adulti in salute; bar e club con orari, DJ, ordinazioni **analcoliche**; cene organizzate con inviti e pane portato dagli ospiti; dodici scene-meme con voci registrate.
- **Situazioni domestiche**: la mamma chiama a pranzo e cena e, se non torni in 90 s, ti lancia una ciabatta; un vigile multa chi guida senza casco ma chi lo porta viene deriso.
- **Da non portare**: mercato dei "vicoli", farmaci di marca, scene-meme, corriere della droga, tassa, venditore "fetish".
- **Per Trapani:** NC-65, NC-83–NC-89.

### 4.14 Calcio e sport

- **Partita** (`FootballPractice`): il pallone è un `ItemDisplay` mosso dal server con gravità, rimbalzi, attrito ed effetto; tiri, passaggi, pallonetto, dribbling; gol calcolati sull'attraversamento della linea; 2 minuti e mezzo, salvata ogni 200 tick, sospesa se l'arena è vuota.
- **IA**: stima dove sarà il pallone tra 7 tick, un giocatore in pressing e uno in copertura per squadra, tre corsie per chi non ha palla, tiro entro 19 blocchi, passaggio al compagno col punteggio migliore. Ogni statistica cambia davvero la fisica (raggio d'intercetto, portata dei passaggi).
- **Campionato** (`CityLeague`, attachment `neighborhood_league`): 266 squadre reali, circa 4.660 partite a stagione simulate a lotti con un seme ricavato dall'id; **ricevute legate all'id della partita** contro i pagamenti doppi; carriera che sale di serie con obiettivi di ruolo.
- **Carte e "Ultimate Team"** (`UltimateTeam`, `UltimateSpecials`): carte, squadra della settimana, pacchetti casuali pagati con crediti di gioco, eventi stagionali; calcola la data di Pasqua (algoritmo di Meeus).
- **Allenamento e palestra** (`FootballTrainingProgram`, `FootballGym`, `PublicGym`): esercizi con checkpoint, al massimo +10 punti per statistica a stagione; macchine che contano le ripetizioni leggendo sul server i tasti premuti (`getLastClientInput`).
- **Altri sport**: tiri liberi di basket, sprint cronometrato; TV con campo 2D.
- **Qualità.** Fisica semplice e leggibile, test con numeri esatti. Errore: una distanza al quadrato confrontata con soglie lineari. Marchi reali dappertutto e meccanica da loot box.
- **Per Trapani:** NC-20, NC-91–NC-93.

### 4.15 Mondo, monumenti, atlante ed eventi

- **Mondo principale e primo accesso** (mixin `DedicatedWorldStartupMixin`, `NapoliPrimaryWorldMixin`, `FirstLoginSpawnMixin`; `homes/StarterHomes`): sul server dedicato nuovo esiste solo Napoli; ogni nuovo profilo nasce in una casa di famiglia libera, riservata per 6.000 tick.
- **Nucleo e migrazioni** (`NapoliMap`, `homes/NapoliInteriors`): il nucleo è scritto a mano blocco per blocco al primo avvio, poi 79 versioni di aggiunte e correzioni (molte servono a smontare versioni precedenti).
- **Atlante progressivo** (`NapoliExpansion`): il chunk caricato va **in coda** (scriverci durante il caricamento bloccherebbe il server); a ogni tick si lavorano i 4 chunk più vicini ai giocatori (1 ogni 3 tick sotto pressione della CPU), al massimo 6 ms; 22 passate, ognuna con un proprio **segnale salvato nel chunk**; i chunk con costruzioni dei giocatori vengono solo segnati come fatti; gli edifici a cavallo di più chunk sono funzioni fisse delle coordinate e una passata di riparazione confronta il blocco reale con il progetto e riempie solo i vuoti.
- **Tecniche geometriche** (`NapoliCentro`, `NapoliCastello`, `NapoliPlebiscito`, `NapoliPosillipo`, `NapoliCoroglio`, `NapoliBagnoli` e i 45 monumenti di `NapoliExpansion`): gusci con ritmo fisso di finestre e fasce, cupole dall'equazione della sfera, anelli e dischi, stella con raggio che varia (Sant'Elmo), poligoni con distanza dal bordo per mura e scarpa, coordinate polari per emicicli e pavimenti radiali, archi con scale capovolte, murali da matrici di caratteri, varietà da hash delle coordinate, rumore "a chiazze larghe" (un commento rifiuta l'effetto maculato). Ogni monumento ha un **dettaglio-firma** riconoscibile.
- **Stampi** (`NapoliMonumentInteriors` e 25 classi successive): 47 NBT applicati come stampi, non con il piazzamento vanilla: per ogni materiale di una lista ammessa si scrive solo dove c'è aria o una "finitura vecchia" riconosciuta, mai su blocchi dei giocatori o block entity; l'aria nell'NBT fa da scalpello; nessuna rotazione. Gli NBT sono **generati da uno script** non incluso (DataVersion 1.20.1 ma ID moderni, blocchi ordinati Y-Z-X, nessuna entità).
- **Strade** (`CityStreets`): mai più di un blocco di dislivello tra strade vicine, gradini, cartelli e persone spostati sul nuovo suolo.
- **Atlante e navigatore** (`NapoliAtlas`, `NapoliAtlasGuide`, `PlayerNavigator`): 53 mete in dialoghi a pagine; indicazioni scritte a svolte, con i metri che mancano con percorso grande sulla griglia e A* locale solo su chunk caricati, ricalcolo se devii.
- **Eventi** (`CityEvents`, `NapoliEventCatalogue`, `NapoliNeighbourhoodEvents`, `DistrictCulture`): notizia del giorno a rotazione (mercato, concerto, sciopero, lavori, allerta, inaugurazione) con effetti sui prezzi; 100 "scene di luogo" (regalo, scambio o quiz) premiate una volta al giorno per luogo; mercato settimanale di quartiere e festa tre giorni dopo con bancarelle che **rimuovono solo i propri blocchi intatti**, anche dopo un riavvio.
- **Atmosfera** (`CityAtmosphere`, `CityNeighborhood`, `DistrictCharacter`): finestre che si accendono dalle 18 con ritardi casuali e si spengono verso le 23:30 (una su cinque fino alle 4:30); il paniere calato dal balcone a metà mattina, il caffè degli anziani, il rimprovero di notte a chi corre vicino a chi dorme, l'accompagnamento a scuola.
- **Scala e dati**: tutto è scritto a mano, nessun OpenStreetMap; scala tra 1:4 e 1:9, non uniforme, con deformazioni (il Vomero a ovest di Mergellina).
- **Qualità.** Pipeline per chunk robusta e rispettosa delle costruzioni; monumenti riconoscibili. Coordinate fisse ovunque, ripetitività, funzioni duplicate, classi vecchie che scrivono senza protezioni, cartelli in italiano non traducibili.
- **Per Trapani:** NC-1–NC-21.

### 4.16 Interfaccia, guida e accessibilità

- **Menu "compagno"** (`CityCompanion`, `CompanionScreen`, `CompanionBoard`): pagine costruite dal server (atlante, fermate, botteghe aperte o chiuse, case, lavoro), preferiti, tracker con modalità, ricerca senza accenti, ripiego su dialogo vanilla.
- **HUD** (`Hud`, `HudClient`): un solo obiettivo scelto con una priorità fissa, freccia e metri, soldi con la variazione animata, data e ora, stelle, reputazione delle fazioni con i gradi di un clan (da non portare).
- **Minimappa** (`NapoliRadar`): colori del terreno presi dai chunk già ricevuti, strisce fuse, cache con scadenza.
- **Accessibilità** (`core/CityEffects`, opzioni client): per ogni giocatore luce, particelle, lampi, silenzio, testo; gli effetti della mod passano da funzioni che riducono le particelle o le sostituiscono con un avviso scritto; "movimento ridotto" e "lampi ridotti" lato client.
- **Guida** (`CityOnboarding`, `CompanionHints`, `CompanionJournal`, `CompanionMeetups`): quattro passi segnati da azioni vere in altri moduli; consigli al primo incontro; diario che è una **proiezione** dei compiti già salvati, senza dati paralleli; gruppi con inviti a token in cui il capo sceglie la meta e nessuno viene teletrasportato.
- **Per Trapani:** NC-13, NC-89, NC-94–NC-96, NC-102.

### 4.17 Prestazioni

- `CityEntities` tiene un indice delle entità caricate sugli eventi di caricamento e scaricamento; `CityLoading` sospende la costruzione per 12 ms ogni 1.024 scritture quando la CPU supera l'80% (torna normale sotto il 75%); `CityPerformance` scrive in CSV percentili p50/p95/p99 su 6.000 tick, heap e CPU, da un thread con coda limitata; `/napolihardware` legge l'hardware in asincrono.
- I loro stessi rapporti ammettono un p99 di 75–136 ms per tick, oltre il budget di 50 ms. I costi maggiori: mappe copiate per intero, cicli su tutto il censimento, scansioni di tutte le entità, capienza delle case ricalcolata a ogni tick, TV ridipinte scorrendo tutte le case ogni secondo.
- **Per Trapani:** le scelte opposte le abbiamo già fatte (NPC_SIMULATION.md); da prendere: percentili in CSV (NC-99) e freno sulla CPU per le passate di rifinitura (NC-7).

### 4.18 Verifica e qualità

- **GameTest** con giocatori finti collegati tramite `EmbeddedChannel`: andata e ritorno dei codec, pagamenti una volta sola, ricette ottenibili, invarianti economiche, accessi alla mappa, NPC che non si duplicano.
- **Test client** (circa 37, attivati da flag): una macchina a stati sul tick del client crea un mondo usa e getta, preme tasti, trova i pulsanti dalla loro etichetta tradotta, scatta screenshot; Gradle controlla nel log la riga di esito; alcuni test controllano widget sovrapposti o fuori bordo a 4 dimensioni della GUI.
- **Soak** (`CitySoakTest`, `DistrictSoakTest`): server senza grafica, 4 connessioni simulate, tempo accelerato di 7 giorni, fase di scrittura con un checkpoint JSON, riavvio vero, fase di lettura che confronta.
- **Multiplayer reale** (`RealMultiplayerTest`, `tools/multiplayer_proxy.mjs`): server, proxy con 80 ± 25 ms di ritardo e due client grafici; lo stesso NPC visto da entrambi, acquisto simultaneo dell'ultimo oggetto, disconnessione forzata in metro senza doppio addebito.
- **Audit e documenti**: 4.401 accessi provati; un backup che rifiuta di partire a server acceso e verifica il CRC; documenti di verifica datati che dichiarano onestamente i limiti; una partita di 15 minuti da "nuovo giocatore" che ha trovato 3 bug.
- **Difetti**: test e canale QA inclusi nel JAR di rilascio; un test client da 169 KB con tempi fissi in tick.
- **Per Trapani:** NC-10, NC-99.

---

## 5. Pipeline grafica

### 5.1 Come sono stati fatti gli asset

Quasi nessuna texture è dipinta a mano in un programma di disegno. I metodi sono cinque, tutti documentati da file nel repository:

| Metodo | Asset | Prove |
|---|---|---|
| **Pixel art generata da codice Java** (colori esadecimali, griglie ASCII, funzioni che disegnano grembiuli, baffi, tracolle) | prime icone, uova, casco, postazioni della cucina, moneta, circa 100 skin dei personaggi a 128×128, 43 icone dei "vicoli" a 32×32, atlanti dei veicoli 512×512 | `tools/Gen*.java` con i percorsi d'uscita; anteprime nella radice (`residents_preview.png`: personaggi squadrati a colori piatti con un leggero rumore diagonale) |
| **Varianti per scambio di palette** (Python con Pillow) | **3.000 skin "roster"** da 29 modelli: 8 toni di pelle, 8 colori di capelli, 6 di occhi, 3 bit di stile; lo script si ferma se due volti 8×8 risultano uguali | `tools/generate_roster_skins.py` |
| **Ricolorazione di texture vanilla** prese dal JAR del gioco | Munaciello (dallo zombie), cornicello (dal corno di capra), motorino | `tools/GenTextures.java`, `GenNewTextures.java` |
| **Immagini generate con IA** (ChatGPT / gpt-image) e poi ritagliate da script | 4 materiali edilizi e 9 materiali per mobili a 64×64, 78 icone di cibo a 32×32 (atlante 416×192), 12 campioni metallici per le armi, 5 sfondi dei telefoni, un marmo | prompt in `tools/*-art.md`, che dichiarano lo strumento di generazione di immagini integrato; **manifest C2PA firmato OpenAI in 8 PNG** (verificato); l'atlante dei cibi ha sfumature morbide e molti toni, tipiche dell'immagine generata |
| **Grafica vettoriale Java2D** | scocche dei telefoni (256×512 e 496×1024), lenti, icone di sistema, cifre dell'orologio, **loghi reali** dei produttori | `tools/GenPhoneTextures.java`, `GenBurgundyPhone.java` |

Circa 350 PNG non hanno un generatore nel repository (216 skin dei calciatori, 107 maglie, 16 cornici delle carte, icone degli effetti, il logo di Tor) e circa 12 MB di immagini del telefono non sono mai usati.

### 5.2 Risoluzioni (3.735 PNG)

| Risoluzione | Quanti | Uso |
|---|---|---|
| 128×128 | 3.349 | skin dei residenti (3.000 roster, 216 calciatori, circa 120 altre), icone del telefono |
| 32×32 | 121 | cibi (IA), icone dei "vicoli" (codice) |
| 16×16 | 73 | prime icone, maglie, postazioni, uova |
| 64×64 | 42 | blocchi della città, mobili, armi: **quattro volte la densità dei blocchi vanilla** |
| 64×32 | 54 | maglie e casco indossati |
| altre | circa 96 | atlanti dei veicoli 512×512, carte 144×192, effetti 18×18, telefoni ad alta risoluzione |

Il risultato è **incoerente**: pixel art a 16 e 32 pixel, blocchi a 64, materiali fotografici e grafica vettoriale convivono accanto ai blocchi vanilla a 16.

### 5.3 Modelli e animazioni

- **Nessun Blockbench, nessun GeckoLib, nessun glTF o `.bbmodel` nel repository.**
- **Entità**: modelli scritti in Java con `ModelPart`. Il residente è un `HumanoidModel` 128×128 con circa 40 parti che si accendono per ruolo (capigliature, coppola, cappello dei carabinieri, sciarpa, borsa, mandolino, gonna, occhiali, naso, sopracciglia, palpebre), combinazioni precalcolate per ruolo; le donne hanno braccia più sottili. I veicoli sono scatole che pescano da un atlante di materiali piatti, con interni veri e ruote "quasi tonde" fatte di cubi incrociati; le misure in metri sono condivise tra hitbox, sedili e modello.
- **Oggetti 3D in mano**: per le armi `GenWeapons.java` descrive ogni oggetto con 3–10 scatole (rotazioni a multipli di 22,5° su un asse), scrive il modello JSON e **renderizza in software l'icona 64×64 dallo stesso modello**; la definizione dell'oggetto sceglie con `minecraft:select` su `display_context` l'icona 2D in inventario, a terra e nelle cornici e il modello 3D in mano.
- **Telefoni**: `generate_phones.mjs` crea fino a 35 elementi; le isole fotocamera arrotondate sono fasce sottili con larghezze calcolate sul cerchio e UV continui.
- **Mobili e macchine**: 68 + 6 modelli JSON a cuboidi generati o ritoccati da script (coordinate decimali, nessuna firma di Blockbench), stati accesi/aperti come modelli "figli" che cambiano una texture; `tools/check_home_models.py` cerca parti staccate, facce sovrapposte di materiali diversi, texture mancanti.
- **Monumenti**: blocchi vanilla e 47 NBT generati da script.
- **Animazioni**: tutte procedurali in Java (residenti, calciatori, passeggeri, mani durante l'uso degli oggetti, ruote, porte, rampe), con livello di dettaglio e opzione "movimento ridotto".

### 5.4 Audio

Motori, clacson e urti sono sintetizzati (armoniche a 32 o 64 Hz, vibrato a 8 Hz, saturazione, loop di 1 s) e codificati in OGG mono. Le 91 clip della radio sono tagliate da registrazioni più lunghe secondo `programme.tsv`, senza indicazione di fonte o autorizzazione; lo stesso vale per i 10 "vocali" dei meme.

### 5.5 Che cosa impariamo per la nostra pipeline

La nostra regola interna: niente segnaposto primitivi, la grafica viene prima, pipeline Blender con asset CC0 riggati. Napulicraft è utile soprattutto come **processo**, non come stile.

**Da prendere:**
- Ogni asset è **rigenerabile da uno script nel repository**, con la sorgente accanto (`tools/art/`) e controlli automatici su dimensioni, griglia e trasparenza. Per noi: file `.blend` e sorgenti CC0 versionati, script di esportazione ripetibili.
- **Un validatore dei modelli** esportati (parti staccate, facce sovrapposte, texture mancanti, limiti delle coordinate) eseguito prima di ogni rilascio.
- **Fogli di anteprima** generati automaticamente per la revisione dell'arte (come `residents_preview.png`), ma aggiornati a ogni modifica: il loro è vecchio di due personaggi.
- **Icona 2D in inventario e modello 3D in mano** con `display_context`, e l'icona **renderizzata dallo stesso modello** (da noi: render di Blender con camera e luci fisse) [NC-101].
- **Varianti di massa con controllo di unicità**: pochi corpi CC0 riggati, materiali e shape key per arrivare a migliaia di trapanesi diversi, con un test che rifiuta i doppioni [NC-32].
- **Atlanti di materiali** (trim sheet) per veicoli e mobili, una texture sola per molte parti.
- **Misure condivise** tra collisione, sedili e modello, prese da un'unica tabella.

**Da evitare:**
- Personaggi e veicoli fatti di scatole a colori piatti: è il segnaposto primitivo che escludiamo.
- Densità dei texel mista: noi scegliamo 16 pixel per blocco per i blocchi e una densità fissa per entità e oggetti.
- Texture derivate da Mojang dichiarate con la nostra licenza; immagini IA ottenute da foto di prodotti; loghi reali; asset senza provenienza.

**Proposta concreta** [NC-100]: un `assets-manifest` con, per ogni file, fonte, autore, licenza (CC0, nostra), data e impronta SHA-256, e un controllo in build che rifiuti un PNG con manifest C2PA di IA non dichiarato nel manifest.

**Vincolo tecnico da verificare**: i modelli JSON di Minecraft accettano solo cuboidi con rotazione su un asse a passi di 22,5°. Per i personaggi riggati di Blender serve un runtime di animazione a ossa compatibile con Fabric 26.4 (sezione 9); Napulicraft ha aggirato il problema scrivendo i modelli in Java.

---

## 6. Lezioni tecniche da adottare

Descritte a parole, senza codice. Tra parentesi la classe di Napulicraft in cui si vedono. Quelle già adottate da noi sono indicate.

### 6.1 Persistenza e dati

1. **Data Attachments ovunque**, con `copyOnDeath` per ciò che deve sopravvivere alla morte e attachment non persistenti per i riferimenti a entità vive (tutti i moduli). *Già adottato.*
2. **Segnali di revisione salvati nel chunk**: ogni passata che modifica il mondo ha un proprio segnale con un numero di versione; per rifarla basta alzare il numero (`NapoliExpansion`, `NapoliRoofRepairs`). Da noi serve per aggiornare i mondi esistenti [NC-7].
3. **Registrare i blocchi dei giocatori** con un mixin sul piazzamento e non toccarli mai, né con la generazione né con le NPC (`PlacedBlockMixin`, `CityProperty`). Meglio per regione che in un'unica lista globale come fanno loro [NC-8].
4. **Identità deterministiche** con `UUID.nameUUIDFromBytes` su chiavi stabili (zona + posto + turno per le pattuglie, prenotazione per i servizi, proprietario per i veicoli) e niente salvataggio per i figuranti temporanei: impossibile duplicarli (`PolicePatrols`, `PhoneServices`, `CityMobility`). *Già adottato per i residenti.*
5. **Ricevute contro i pagamenti doppi**: ogni pagamento legato a un id (partita, consegna, turno) viene registrato e non si ripete (`CityLeague`, `NapoliEmployment`).
6. **Compenso tenuto in garanzia**: chi offre un compenso se lo vede togliere quando l'incarico viene accettato e lo riceve indietro se scade (`CityRequests`, `CooperativeJobs`, `WorkApprenticeship`). Così il denaro non nasce dal nulla.
7. **Piano d'inventario atomico**: si simula l'inserimento in una copia dell'inventario, e solo se tutto entra si addebita e si consegna (`PlayerInventoryPlan`, `HomeCustomization`).
8. **Provenienza dentro l'oggetto**: proprietario, mestiere, numero di serie o "refurtiva" nel `CUSTOM_DATA`, con una riga di descrizione; il numero di serie invalida le copie vecchie (`WorkCareer`, `CityCrimeEvidence`).
9. **Contatore di "generazione"** per gli oggetti che rappresentano un'entità (gettone del motorino): se il contatore non coincide, l'oggetto è una copia (`ScooterGarage`).
10. **Configurazione robusta**: interi stretti, valori limitati, migrazioni che toccano solo i preset vecchi, chiavi sconosciute conservate, scrittura atomica, file invalido mai sovrascritto (`CityLifeConfig`).
11. **Dati del catalogo validati all'avvio** (conteggi esatti, id unici, niente ricette circolari) e un GameTest che esegue tutte le voci (`CityTradesCatalog`, `NapoliKitchen`). Noi però li carichiamo con un reload listener, così un datapack può modificarli.

### 6.2 Rete e interfaccia

12. **Token di sessione** per ogni apertura di schermata o dialogo, con scadenza, elenco di azioni ammesse e distanza dall'NPC; riaprire invalida il token vecchio (`Phones`, `GiorgiaMeloni`, `NapoliKitchen`, `NapoliLocalJobs`).
13. **Stato inviato solo quando cambia**: il server confronta il record con l'ultimo inviato, salvato in un attachment temporaneo (`Phones`).
14. **Limiti di dimensione e frequenza** in ogni codec, controllati anche in lettura (tutti i payload).
15. **Widget vanilla ridisegnati dentro una tela virtuale**: si ottengono gratis focus da tastiera, lettura vocale e test automatici che trovano i pulsanti dall'etichetta (`PhoneScreen`).
16. **Invii "in attesa"** finché il server non conferma, con un timeout (`PhoneScreen`).
17. **Dialoghi vanilla guidati dal server** (`MultiActionDialog`, `TextInput` con `CommandTemplate`) per menu semplici, scelte con token e testo libero, senza codice client; utili anche come ripiego (`CityCompanion`, `CityConversation`).
18. **Input del giocatore letto dal server** con `getLastClientInput` (salto, avanti) senza pacchetti dedicati (`PublicGym`, `VehicleCabin`).
19. **Un payload piccolo che fa partire un'animazione locale** (attore, mossa, lato) invece di sincronizzare le pose (`FootballAction`).

### 6.3 Simulazione e prestazioni

20. **Posizione unica del cittadino**: entità se esiste, altrimenti viaggio astratto interpolato nel tempo (`CityJourneys`) [NC-22].
21. **Livelli di dettaglio delle decisioni** per distanza (40/160/600 tick) e nessun movimento oltre 128 blocchi (`NapoliResident`). *In parte già adottato.*
22. **Comparsa fuori vista** con cono visivo e raycast, budget per secondo, limiti per giocatore e totali (`ResidentArrival`, `VirtualPopulation`). *Già adottato.*
23. **Mezzi pubblici come funzione del tempo**, entità solo vicino ai giocatori, ritardo personale per mezzo (`CityNetwork`) [NC-66].
24. **Coda di lavoro con budget**: chunk più vicini prima, un tetto di chunk e di millisecondi per tick, freno sulla CPU con isteresi (`NapoliExpansion`, `CityLoading`) [NC-7].
25. **Rimozioni differite a fine tick** quando si toccano entità dentro le callback di caricamento e scaricamento (`PoliceVehicles`).
26. **Ticket di chunk personalizzati** per tenere caricati solo i percorsi lunghi necessari (scorta, carro attrezzi, servizi) (`ParadeCustody`, `RoadsideMechanic`).
27. **Blocchi `light` temporanei** con un registro per chunk per ripulirli dopo un crash (`VehicleMechanics`) [NC-71, NC-15].
28. **Musica decisa per "momento" dal server e per file dal client**: banda minima, nessun asset sul server (`Music`) [NC-84].
29. **Radio sincronizzata con un "cue"** (tick d'inizio + indice) e un mazzo senza ripetizioni sul server (`RadioTalk`) [NC-83].
30. **Audio posizionale solo mono**: lo streaming va convertito in mono, altrimenti OpenAL non lo attenua (`UserMusic`).

### 6.4 Mondo e generazione

31. **Mondo principale su server dedicato** con un file marcatore nel salvataggio e la sostituzione mirata delle chiavi di dimensione, senza riscrivere il codice vanilla (`NapoliPrimaryWorldMixin`) [NC-14].
32. **Mai scrivere blocchi durante il caricamento del chunk**: si mette in coda e si lavora al tick dopo (`NapoliExpansion`).
33. **Stampi NBT con lista di materiali e predicato "solo dove c'è aria o una finitura vecchia"** invece del piazzamento vanilla; rieseguibili senza danni (`NapoliMonumentInteriors`) [NC-3].
34. **Edifici a cavallo di più chunk** come funzioni fisse delle coordinate, più una passata di riparazione che confronta il mondo con il progetto e riempie solo i vuoti (`NapoliExpansion.repairHouseSections`).
35. **Pianta separata dalle regole di posa**: la stessa pianta genera e ripara (`NapoliInteriorLayout`, `ApartmentRooms`) [NC-6].
36. **Varietà da hash, rumore a chiazze larghe**, connessioni di vetri, sbarre e muretti ricalcolate in una passata finale (`NapoliExpansion`, `NapoliRoofRepairs`) [NC-1].
37. **Data di Pasqua calcolata** con l'algoritmo di Meeus (`UltimateSpecials`) [NC-20].

### 6.5 API di Minecraft 26.4 viste nel loro codice

Utili a noi senza traduzione (si aggiungono alle note di [ARCHITECTURE.md](../ARCHITECTURE.md)):
- GUI: `GuiGraphicsExtractor`, `extractRenderState`, `extractBackground`, `extractContents`; `HudElementRegistry`; `KeyMappingHelper` e `KeyMapping.Category.register`.
- Mondo nel render: `SubmitNodeCollector`, `submitText`, `submitTextBackground`; render state sintetici per disegnare un modello vanilla senza creare l'entità.
- Dialoghi del server: `MultiActionDialog`, `NoticeDialog`, `TextInput`, `ActionButton` con `CommandTemplate`.
- Comandi: `CommandPermissionLevels`, `StringArgument` (anche `greedyString`), `SuggestionProviders.serverOnly`.
- Componenti: `Consumables` ed effetti di consumo, `usingConvertsTo`, `USE_COOLDOWN`, `EQUIPPABLE` con equipment asset, `ITEM_MODEL`, `CUSTOM_DATA`, componenti `WEAPON`; definizioni degli oggetti con `select` su `display_context`.
- Entità e mondo: `Display.ItemDisplay` con interpolazione, `ServerPlayer.getLastClientInput`, `TicketType` personalizzati, `TagValueOutput`/`TagValueInput`, nuova API delle gamerule, `getOverworldClockTime`.
- Ricette e menu: `AbstractCookingRecipe` con `cookingMapCodec`, `BuiltInClientRegistries.MENU_SCREEN`.
- Lingua personalizzata dichiarata in `pack.mcmeta` (per loro `nap_it`, regione e nome propri).

### 6.6 Documentazione e processo

- README come **portale**: requisiti, quattro primi passi, tabella "Cosa vuoi fare? → guida", tasti, sezioni avanzate a scomparsa, avviso di parodia.
- Guide per tema con **numeri concreti** e tick convertiti in secondi; documenti generati dai dati (le ricette dallo script, il catalogo da un comando di gioco).
- Sezioni **"Verifica del <data>"** con macchina usata, percentili e limiti dichiarati.
- I prompt e le sorgenti degli asset accanto agli asset.
- Da evitare: numeri che si contraddicono tra documenti, rimandi a log locali, nessuno screenshot recente, nessun avviso sui contenuti.

### 6.7 Anti-modelli da non ripetere

- Mappe copiate per intero a ogni scrittura, cicli su tutto il censimento, scansioni di tutte le entità a intervalli fissi. *Già evitati.*
- Ordinali degli enum salvati su disco. *Già evitato.*
- Testi in italiano dentro il Java: non traducibili, quindi niente siciliano. Da noi tutto passa da file di lingua o dati.
- Dati letti dal classpath invece che da un datapack.
- Righe di codice lunghissime e compresse, funzioni di aiuto duplicate in ogni classe, coordinate scritte a mano.
- Lo stato di ricercato perso con la disconnessione (un modo facile per sfuggire).
- Più sistemi che fanno la stessa cosa con prezzi diversi: crea arbitraggi.
- Codice di test e canali di controllo remoto inclusi nel JAR di rilascio.
- Pubblicazione automatica di una pre-release a ogni push.
- Funzioni che toccano il computer dell'utente: avvio di programmi esterni, download da URL arbitrari, microfono, apertura di cartelle.

---

## 7. Idee per Trapani

Ogni idea dice che cosa fa Napulicraft (con il file), come la adattiamo a Trapani, quali nostri sistemi tocca, lo **sforzo** (S piccolo, M medio, L grande), la **priorità** (A presto, B utile, C se avanza tempo) e le tutele. Le idee riprendono meccaniche e soluzioni tecniche: contenuti, nomi e grafica sono nostri. Dove un'idea completa una voce della [ROADMAP](../ROADMAP.md) lo si dice.

### 7.0 Le 15 idee più importanti

1. **NC-7 + NC-8**: passate di rifinitura per chunk e registro dei blocchi dei giocatori. Senza, nessun miglioramento della città arriva nei mondi già generati.
2. **NC-1**: facciate trapanesi (balconi in ferro battuto su mensole, persiane, cornici, terrazze piane) sui lati che danno sulle strade OSM.
3. **NC-6**: stanze negli interni, con la pianta verificata prima di scrivere.
4. **NC-3**: stampi per vestire i monumenti principali.
5. **NC-24**: "chiedi in siciliano", dialogo libero locale senza IA.
6. **NC-25**: testimoni che sanno solo ciò che hanno visto.
7. **NC-26**: voci di quartiere con fonte e credibilità.
8. **NC-29 + NC-30**: scenette a più voci con le nuvolette.
9. **NC-66**: orari deterministici per autobus, treno e aliscafi.
10. **NC-67**: funivia Trapani–Erice.
11. **NC-74 + NC-75**: centrale operativa e fuga equa.
12. **NC-77**: prove fisiche e sequestro collegati ai beni confiscati.
13. **NC-44**: cooperativa sul bene confiscato.
14. **NC-40 + NC-41**: mestieri trapanesi con lavoro fisico e apprendistato.
15. **NC-97 + NC-98**: siciliano esteso anche ai testi del gioco base, con esportazione per i revisori.

### 7.1 Città, generazione e monumenti

**NC-1. Vestire le facciate di Trapani** · Sforzo M · Priorità A
- *Napulicraft:* passate di rifinitura sui palazzi generati: zoccolo scuro, fascia al primo piano, cornice al tetto, balconcini con ringhiera per le finestre dei piani alti, persiane fatte con botole aperte, vasi, portale in pietra con lanterna, parapetti, comignoli; varietà da hash delle coordinate, ricchezza solo sul fronte (`world/NapoliExpansion`, `NapoliHistoricArchitecture`, `homes/CityArchitecture`, `NapoliHomeDetails`).
- *Trapani:* regole per i lati degli edifici che danno su una strada OSM: balconi barocchi in ferro battuto su mensole di pietra lungo via Garibaldi e il Corso, persiane verdi, cornici in calcarenite, portoni con arco, terrazze piane ("astrichi") con parapetto e stenditoi, insegne già nostre al piano terra. Varietà da un hash dell'id OSM, pochi colori per strada, macchie larghe e non puntini. I lati interni restano semplici.
- *Tocca:* world (`CityChunkBuilder`), materiali (NC-2), aggiornamento dei mondi (NC-7). *Tutele:* nessuna.

**NC-2. Materiali trapanesi** · Sforzo M · Priorità A
- *Napulicraft:* sei blocchi "di città" (intonaco ocra e corallo, maiolica, coppi con lastre e scale) e una funzione che alterna gli intonaci per le facciate (`blocks/CityMaterials`); texture ritagliate da un'immagine generata con IA a 64×64.
- *Trapani:* una famiglia di blocchi nostri a 16×16, coerenti con i blocchi vanilla: calcarenite (la pietra di tufo delle Egadi), marmo perlato di Custonaci, basole di pietra del centro, intonaco a calce in tre toni, coppi siciliani con lastre e scale, maiolica con motivi inventati, ferro battuto per ringhiere. Texture da fonti CC0 o disegnate da noi, con manifest (NC-100).
- *Tocca:* world, pipeline grafica. *Tutele:* nessun motivo copiato da manifatture reali riconoscibili.

**NC-3. Stampi per vestire i monumenti** · Sforzo L · Priorità A
- *Napulicraft:* 47 strutture NBT applicate come stampi: per ogni materiale di una lista ammessa si scrive solo dove c'è aria o una finitura vecchia riconosciuta, mai su blocchi dei giocatori o block entity; l'aria dell'NBT fa da scalpello; rieseguibile (`world/NapoliMonumentInteriors`).
- *Trapani:* il guscio viene da OSM, il "vestito" da stampi: facciata della Chiesa del Collegio, interno della Cattedrale di San Lorenzo, cupola e portale del Purgatorio, prospetto di Palazzo Cavarretta, emiciclo del Mercato del Pesce, Torre di Ligny, Fontana di Saturno, Santuario dell'Annunziata. A differenza loro: **rotazione** secondo il lato strada OSM, DataVersion vera nel file, un test che confronta la palette dello stampo con la lista ammessa. Completa la voce "modelli fatti a mano dei monumenti principali" della Fase 1.
- *Tocca:* world, NC-7, NC-8. *Tutele:* i luoghi di culto si vestono con cura e senza interazioni di gioco al loro interno.

**NC-4. Un dettaglio-firma per ogni monumento** · Sforzo M · Priorità A
- *Napulicraft:* ogni monumento ha un dettaglio che lo rende riconoscibile con pochi blocchi: il bugnato a punta di diamante, la stella di Sant'Elmo, il doppio emiciclo, i teschi delle Fontanelle, il bucato su Spaccanapoli; una leggenda in vetrina (l'uovo di Virgilio) (`NapoliCentro`, `NapoliCastello`, `NapoliPlebiscito`).
- *Trapani:* un elenco di firme da foto reali: la Venere al centro dell'emiciclo del Mercato del Pesce (tecnica polare), la scarpa e la terrazza della Torre di Ligny, i quadranti della Porta Oscura, gli orologi e il prospetto di Palazzo Cavarretta, la facciata del Collegio, la cupola della Cattedrale, le mura merlate della Colombaia (già fatta). Nella Torre di Ligny una vetrina sulla leggenda della falce di Drepanon.
- *Tocca:* world, NC-3, app Storia. *Tutele:* nessuna leggenda religiosa trasformata in oggetto di gioco.

**NC-5. Botteghe arredate secondo il tipo OSM** · Sforzo M · Priorità A
- *Napulicraft:* una pizzeria ricavata svuotando il piano terra di un palazzo e arredandola; posti di lavoro con blocchi funzionali (`world/PartenopePizzeria`, `economy/CityProfessions`).
- *Trapani:* il piano terra dei negozi OSM riceve un arredo secondo il tag: bar con bancone, macchina del caffè e vetrina di cassatelle; panificio con forno e cesti; pescheria con banco di marmo e ghiaccio; farmacia con croce verde generica; tabaccheria; ferramenta. Il nome reale resta solo sull'insegna, come oggi.
- *Tocca:* world (interni), economy (negozi). *Tutele:* i negozi reali non entrano mai in storie criminali (regola già nella Fase 10).

**NC-6. Stanze negli interni** · Sforzo L · Priorità A
- *Napulicraft:* piante complete per gli appartamenti preparate in memoria, verificate e poi applicate; la pianta è separata dalle regole di posa, così serve sia a generare sia a riparare; circa 55 accessori per casa lasciando liberi i passaggi (`homes/ApartmentRooms`, `NapoliInteriorLayout`, `NapoliHomeDecor`).
- *Trapani:* dal poligono del lotto OSM una pianta per piano: ingresso, corridoio, cucina, soggiorno, bagno, camere, scala a chiocciola (già nostra) e uscita sull'astrico. Il nostro generatore è una funzione pura: la pianta si calcola dagli stessi dati, poi una verifica (porte raggiungibili, nessuna stanza cieca) prima di scrivere. Completa la voce "stanze negli interni" della Fase 1.
- *Tocca:* world, residents (punti d'uso, NC-34), homes. *Tutele:* nessuna.

**NC-7. Aggiornare i mondi già generati con passate di rifinitura** · Sforzo M · Priorità A
- *Napulicraft:* ogni modifica del mondo è una "passata" con un segnale di revisione salvato nel chunk; i chunk caricati entrano in coda, si lavorano i più vicini ai giocatori con un tetto di chunk e di millisecondi e un freno sulla CPU; le passate scrivono solo in aria o su blocchi propri e saltano i blocchi dei giocatori (`world/NapoliExpansion`, `performance/CityLoading`).
- *Trapani:* oggi un chunk generato non cambia più, quindi facciate, stanze e monumenti nuovi arriverebbero solo nei mondi nuovi. Una coda di passate versionate (facciate v1, stanze v1, monumenti v1…) aggiorna i mondi esistenti quando i chunk si ricaricano. È la base delle "migrazioni tra versioni" della Fase 14.
- *Tocca:* world, core (scheduler). *Tutele:* le costruzioni dei giocatori non si toccano mai (NC-8).

**NC-8. Registro dei blocchi dei giocatori** · Sforzo S · Priorità A
- *Napulicraft:* un mixin sul piazzamento dei blocchi registra la posizione di ogni blocco messo da un giocatore; generazione, rifiniture e polizia non lo toccano (`blocks/mixin/PlacedBlockMixin`, `homes/CityProperty`).
- *Trapani:* lo stesso registro, ma per regione (un attachment per chunk) invece di un'unica lista globale che va ricopiata. Serve a NC-7, alla protezione delle case e alla polizia (NC-82).
- *Tocca:* world, homes, justice. *Tutele:* nessuna.

**NC-9. Strade a gradoni sul rilievo** · Sforzo M (L con il DEM) · Priorità B
- *Napulicraft:* nessun dislivello oltre 1 blocco tra strade vicine, gradini dove serve, cartelli e persone spostati sul nuovo suolo, solo blocchi naturali scavati o riempiti (`world/CityStreets`).
- *Trapani:* quando arriverà il modello del terreno (Fase 12), le vie di Erice e della strada per la vetta avranno pendenze percorribili, gradinate nei vicoli e marciapiedi continui; regola di continuità verificata da un test sul grafo delle strade.
- *Tocca:* world, importer. *Tutele:* nessuna.

**NC-10. Verifica di accessibilità di ogni ingresso** · Sforzo M · Priorità A
- *Napulicraft:* ricerca di percorso a piedi verso circa 7.000 ingressi (case, botteghe, incroci, mete, banchine) con esito OK, BLOCCATO, PERSONALIZZATO o NON CARICATO in un CSV (`core/CityAccessibility`).
- *Trapani:* lo stesso controllo su tutte le porte OSM, i portoni delle chiese, le fermate e i luoghi della Memoria, con un rapporto nel pacchetto dei report. Completa "audit delle strade percorribili" della Fase 8.
- *Tocca:* world, strumenti di controllo. *Tutele:* nessuna.

**NC-11. Atlante delle mete trapanesi** · Sforzo S · Priorità B
- *Napulicraft:* 53 mete in 16 tipi con dialogo a pagine, guida a piedi, nessun teletrasporto (`world/NapoliAtlas`, `NapoliAtlasGuide`).
- *Trapani:* una cinquantina di mete descritte in due righe con fonte: Torre di Ligny, Mura di Tramontana, Bastione Conca, Mercato del Pesce, Porta Oscura, Palazzo Cavarretta, Cattedrale, Collegio, Purgatorio, Annunziata e Museo Pepoli, Fontana di Saturno, Villa Margherita, Lungomare Dante Alighieri, spiaggia di San Giuliano, porto e aliscafi, saline e mulini, la Colombaia vista dal mare, la funivia. Si può scegliere "portami" (se il teletrasporto è attivo) o "guidami" (NC-12).
- *Tocca:* phone (Mappa), world. *Tutele:* le schede dei luoghi della Memoria restano nell'app Memoria.
- *Stato (v0.11.0):* codice fatto, da guardare nel gioco. 55 mete in `data/trapani_mafia/atlante`, ognuna con due righe e la fonte, nell'app Guida del telefono.

**NC-12. Indicazioni a svolta con i nomi veri delle vie** · Sforzo M · Priorità A
- *Napulicraft:* percorso grande più A* locale sui chunk caricati; istruzioni a svolte con i metri, ricalcolo se ti allontani di oltre 10 blocchi (`world/PlayerNavigator`).
- *Trapani:* noi abbiamo il grafo stradale vero con i nomi: "tra 30 m gira a destra in via Torrearsa", "prosegui sul Corso Vittorio Emanuele per 120 m". Sul telefono e nell'indicatore della missione.
- *Tocca:* world (grafo OSM), phone, missions. *Tutele:* nessuna.
- *Stato (v0.11.0):* codice fatto, da guardare nel gioco. `StreetGraph` e `Directions`: svolte con i nomi veri delle vie, a piedi e in auto, ricalcolo quando ci si allontana; lo usano anche gli incarichi.

**NC-13. Minimappa nell'angolo** · Sforzo M · Priorità B
- *Napulicraft:* disco che ruota con lo sguardo, colori del terreno dai chunk già ricevuti, cache con scadenza, tre livelli di zoom con un tasto (`performance/NapoliRadar`).
- *Trapani:* minimappa disattivabile, disegnata dai nostri dati OSM (edifici, strade, mare, saline) invece che dai chunk, con il quartiere scritto sotto e i marcatori delle missioni.
- *Tocca:* phone, HUD. *Tutele:* nessuna.
- *Stato (v0.11.0):* codice fatto, da guardare nel gioco. Minimappa disegnata dai dati della città, tre stati con il tasto **M**.

**NC-14. Trapani mondo principale del server dedicato, e primo accesso a casa** · Sforzo M · Priorità A (quando l'EULA sarà accettata)
- *Napulicraft:* un file marcatore nel salvataggio e due mixin solo server rendono la città il mondo principale (niente Overworld, Nether ed End); un mixin sul primo spawn fa nascere il nuovo profilo nella casa di famiglia (`world/mixin/NapoliPrimaryWorldMixin`, `DedicatedWorldStartupMixin`, `FirstLoginSpawnMixin`, `homes/StarterHomes`).
- *Trapani:* opzione di configurazione per i server: Trapani come unico mondo e nuovi giocatori davanti alla casa di famiglia del censimento, con la mamma che scrive (c'è già). In singolo resta `/trapani entra`.
- *Tocca:* world, core, factions (scelta del ruolo). *Tutele:* nessuna.
- *Stato (v0.11.0):* codice fatto, da guardare nel gioco. `CityServer` con `server.trapaniIsTheWorld`, senza mixin: la 26.4 permette un punto di nascita in un'altra dimensione. Scritto e compilato, mai avviato (serve l'EULA).

**NC-15. Finestre accese la sera** · Sforzo S · Priorità A
- *Napulicraft:* dalle 18 le finestre si accendono con ritardi casuali e si spengono verso le 23:30, una casa su cinque resta accesa fino alle 4:30; rumori di porte e TV vicino agli ingressi (`world/CityAtmosphere`).
- *Trapani:* luci calde nelle finestre del centro e di via Fardella, sfasate per famiglia secondo le routine del censimento (chi lavora all'alba spegne presto, i pescatori accendono alle 4); blocchi luce temporanei con registro per chunk (lezione 27). Più luci il sabato sera e durante le feste.
- *Tocca:* world, residents. *Tutele:* nessuna.
- *Stato (v0.11.0):* codice fatto, da guardare nel gioco. `TownLife` e `Habits`: le luci seguono le abitudini della famiglia del censimento; niente blocchi luce temporanei, si accendono i vetri e le lampade di casa.

**NC-16. Panni stesi e tracce della vita** · Sforzo S · Priorità A
- *Napulicraft:* stoviglie, bucato, spesa, lampioni guasti come `ItemDisplay` non salvati, visibili entro 72 blocchi; il bucato si ritira quando piove (`residents/CityTraces`).
- *Trapani:* panni stesi tra i balconi di San Pietro e Casalicchio, ritirati quando arriva il maestrale o la pioggia (il nostro vento del giorno), cassette di pesce vuote al porto dopo il mercato, sedie davanti alle porte la sera d'estate.
- *Tocca:* world, residents, eventi del vento. *Tutele:* nessuna; nessuna scritta su lenzuola tranne quelle già previste dopo una denuncia.
- *Stato (v0.11.0):* codice fatto, da guardare nel gioco. Panni e persiane secondo ore, pioggia e vento; sedie davanti alle porte (`Fresco`); cassette vuote dopo il mercato del pesce (`Crates`).

**NC-17. Mercato settimanale e bancarelle che si smontano** · Sforzo M · Priorità A
- *Napulicraft:* ogni quartiere ha il suo giorno di mercato e una festa di quartiere; le bancarelle sorgono solo in spazio pubblico vuoto e alla fine rimuovono solo i propri blocchi ancora intatti, anche dopo un riavvio (`world/DistrictCulture`).
- *Trapani:* il mercato settimanale (giorno e luogo da verificare), le bancarelle di calia e simenza nelle feste, il mercatino di Natale; abbanniate dei venditori (già nostre) e prezzi del giorno. Le stesse regole di montaggio e smontaggio.
- *Tocca:* world, economy, events. *Tutele:* nessuna attività reale nominata nei banchi.
- *Stato (v0.11.0):* codice fatto, da guardare nel gioco. `Fairs`: 64 bancarelle il giovedì in piazzale Ilio, banchetti di calia nelle due feste, mercatino di Natale; `SetUps` monta e smonta, anche dopo un riavvio.

**NC-18. Scene di luogo con quiz e scambi** · Sforzo M · Priorità A
- *Napulicraft:* dieci luoghi con dieci scene ciascuno (un regalo, uno scambio o un quiz a due risposte), premio una volta al giorno per luogo (`world/NapoliEventCatalogue`, `NapoliNeighbourhoodEvents`).
- *Trapani:* al Museo del Sale (come si raccoglie il sale, a cosa servono i mulini), alla Torre di Ligny (Drepanon e la falce), al Mercato del Pesce (il tonno e i ricci, la stagione), al porto (le Egadi, gli aliscafi col vento), al Museo Pepoli (l'arte del corallo), sulla Rua Nova (i palazzi del Settecento). Ogni risposta ha una fonte; premi piccoli.
- *Tocca:* events, app Storia. *Tutele:* nessun quiz sulla fede; niente domande sulle vittime.
- *Stato (v0.11.0):* codice fatto, da guardare nel gioco. Sei posti, trenta domande con la fonte e sei scambi in `atlante/scene.json` (`Scene`, `SceneOptions`).

**NC-19. Eventi del giorno che cambiano la città** · Sforzo M · Priorità B
- *Napulicraft:* una notizia del giorno a rotazione (mercato, concerto, sciopero dei trasporti, assemblea, esercitazione antincendio, allerta allagamenti, lavori stradali, inaugurazione) con effetti veri su prezzi e mezzi (`world/CityEvents`).
- *Trapani:* sciopero degli autobus, lavori in via Fardella con deviazione, allerta vento con aliscafi fermi, nave da crociera in porto (Fase 9), concerto in piazza. La Gazzetta della Falce lo annuncia e la città reagisce davvero.
- *Tocca:* events, vehicles, phone (Notizie). *Tutele:* nessuna.
- *Stato (v0.11.0):* codice fatto, da guardare nel gioco. `DailyEvents`: sciopero, lavori in via Fardella con la deviazione, concerto, crocieristi, mostra; con il maestrale gli aliscafi restano fermi. La nave vera è nella fase 9.

**NC-20. Opzione "calendario reale" per la Settimana Santa** · Sforzo S · Priorità B
- *Napulicraft:* calcola la data di Pasqua con l'algoritmo di Meeus per gli eventi delle carte (`football/UltimateSpecials`).
- *Trapani:* un'opzione per i server: invece del giorno fisso nel ciclo di 28 giorni, i Misteri escono nel vero Venerdì Santo (Pasqua meno due giorni) secondo la data del server, con la Settimana Santa nei giorni prima. Predefinito resta il ciclo.
- *Tocca:* events, config. *Tutele:* la processione resta astratta e rispettosa come oggi.
- *Stato (v0.11.0):* codice fatto, da guardare nel gioco. `HolyWeek` con `events.realHolyWeek`; i client seguono il calendario del server.

**NC-21. Erice e le Egadi all'orizzonte** · Sforzo M · Priorità C
- *Napulicraft:* il Vesuvio è terreno vero ma avvicinato, basso e largo come quello reale, con colate e paesini (`world/NapoliVesuvio`).
- *Trapani:* finché manca il DEM, sagome lontane a bassa risoluzione delle Egadi e del profilo del monte nella loro posizione reale, senza falsare le distanze; si sostituiscono quando arriva il rilievo vero.
- *Tocca:* world. *Tutele:* nessuna.

### 7.2 Cittadini

**NC-22. Viaggi astratti e posizione unica dei cittadini** · Sforzo M · Priorità A
- *Napulicraft:* un cittadino ha una sola posizione autorevole: l'entità, se esiste, altrimenti un viaggio con tappe e orario d'arrivo interpolato; le decisioni si prendono ogni 40, 160 o 600 tick secondo la distanza (`residents/CityJourneys`, `NapoliResident`).
- *Trapani:* i nostri residenti fuori vista sono solo "attività in un luogo". Con il viaggio interpolato chi chiedi "dov'è la signora Caruso?" ottiene una risposta coerente, la materializzazione avviene lungo il tragitto e i testimoni (NC-25) funzionano.
- *Tocca:* residents (`PopulationDirector`, `RoutinePlanner`). *Tutele:* nessuna.
- *Stato (v0.11.0):* codice fatto, da guardare nel gioco. `Journey` e `PopulationDirector.position`; «Dov'è …?» nei dialoghi.

**NC-23. Visitatori e turisti nella popolazione** · Sforzo M · Priorità B
- *Napulicraft:* la popolazione virtuale ha quattro tipi di posto (lavoratore di un luogo vicino, residente del quartiere, visitatore, passante) generati da (seme, indice) senza salvarli (`performance/VirtualPopulation`).
- *Trapani:* un livello di "visitatori" non salvati: crocieristi sul Corso nei giorni di nave, turisti con la valigia dalla stazione e dall'aeroporto di Birgi, pendolari dei paesi (Fase 9 e 12).
- *Tocca:* residents, events. *Tutele:* nessuna caricatura dei turisti.
- *Stato (v0.11.0):* codice fatto, da guardare nel gioco. `Visitors`: crocieristi, turisti con la valigia dalla stazione, pendolari; mai salvati. L'aeroporto arriva con la fase 12.

**NC-24. "Chiedi in siciliano": dialogo libero senza IA** · Sforzo M-L · Priorità A
- *Napulicraft:* campo di testo nel dialogo vanilla, normalizzazione, parole chiave intere in un ordine fisso, domande di seguito, risposte dallo stato della simulazione, memoria per coppia cittadino-giocatore; nessun servizio esterno (`residents/CityConversation`, `CityDialogue`).
- *Trapani:* il giocatore scrive "comu si?", "unni è u Mercatu?", "chi travagghiu fai?", "a to famigghia?" (anche in italiano); un dizionario di sinonimi siciliani e italiani porta all'argomento; il cittadino risponde in siciliano con i sottotitoli, dai suoi dati (lavoro, famiglia con fiducia sufficiente, indicazioni con i nomi delle vie). Frasi nei file di dialogo, mai nel Java.
- *Tocca:* dialogue, residents. *Tutele:* nessun testo inviato fuori dal server; nessuna risposta che parli di mafia oltre la satira; le parole chiave e le risposte in siciliano passano dalla revisione dei parlanti.

**NC-25. Testimoni che sanno solo ciò che hanno visto** · Sforzo M · Priorità A
- *Napulicraft:* ogni 200 tick 16 osservatori a rotazione annotano chi vedono entro 12 blocchi, con l'ora; i testimoni di un reato devono vedere sia la vittima sia il colpevole; la risposta dice quanto tempo fa e avverte che la persona può essersi spostata (`residents/CityDialogue`, `public-order/CityCrimeEvidence`).
- *Trapani:* nelle nostre indagini i testimoni oggi sono preparati dal caso. Con gli avvistamenti datati, il fruttivendolo del Mercato ha visto davvero la macchina alle 7:40 e lo dice con incertezza; l'omertà dei membri delle organizzazioni resta. La bacheca riceve dichiarazioni con ora, luogo e affidabilità.
- *Tocca:* justice (indagini, bacheca), residents, dialogue. *Tutele:* testimoniare ha un costo visibile e il gioco non mette in pericolo il testimone per spettacolo.

**NC-26. Voci di quartiere con fonte e credibilità** · Sforzo M · Priorità A
- *Napulicraft:* ogni voce ha una fonte e una catena di chi l'ha riferita; la credibilità scende di un quarto a ogni passaggio; al massimo 8 passaggi ogni 200 tick tra persone legate o che chiacchierano; effetto massimo sulla fiducia; scadenza 14 giorni (`residents/CityReputation`).
- *Trapani:* "a vuci" del quartiere sul giocatore (ha aiutato il forno, ha denunciato, ha pagato la busta) e sui fatti del giorno; il giornalista deve trovare due fonti indipendenti prima di pubblicare (Fase 10, idea [11]) e la catena gli dice chi l'ha detto a chi.
- *Tocca:* residents, dialogue, justice (giornalisti), phone (Notizie). *Tutele:* nessuna voce su persone reali; chi denuncia può essere protetto dal non far girare la voce, con un costo e non un premio.

**NC-27. La parola data: promesse, favori e prezzo dell'amicizia** · Sforzo S-M · Priorità A
- *Napulicraft:* promettere di portare due pani entro domani; se manchi, fiducia −10 e una voce negativa; inviti, passaggi, oggetti restituiti; i prezzi cambiano con la fiducia (`residents/CityCompanionship`, `CitySocial`).
- *Trapani:* promesse piccole e concrete: portare la guantiera la domenica, aiutare a stendere le reti all'alba, accompagnare la nonna al mercato. Mantenere la parola vale più dei soldi; il barista di fiducia ti segna "u cuntu". È il contrario onesto della "parola dritta" di cui si vantano le organizzazioni satiriche.
- *Tocca:* residents, dialogue, economy. *Tutele:* nessuna promessa illecita.

**NC-28. Richieste dei vicini e obiettivi personali** · Sforzo M · Priorità A
- *Napulicraft:* le richieste nascono da bisogni reali (scorte basse, malattia, fame, un oggetto perso) con il compenso tolto al cittadino in garanzia e restituito se scade; obiettivi personali come il forno guasto da riparare (`economy/CityRequests`, `interface/CityPersonalGoals`).
- *Trapani:* "u furnu s'ha rumputu", la barca da riverniciare prima della stagione, la spesa per l'anziana del terzo piano, il figlio da accompagnare a scuola, le cassette da scaricare al porto. Compensi in garanzia dal saldo del cittadino.
- *Tocca:* missions, residents, economy. *Tutele:* mai richieste che facciano da tramite per le organizzazioni.

**NC-29. Scenette di strada a più voci** · Sforzo M · Priorità A
- *Napulicraft:* scambi da sei battute tra due vicini più un terzo che arriva, mazzi di argomenti senza ripetizioni, coppie scelte tra i residenti liberi vicini alla stessa quota, al massimo 12 scene, socialità guadagnata alla fine (`residents/StreetDialogue`, `NeighbourScenes`).
- *Trapani:* argomenti nostri: il vento di oggi e gli aliscafi fermi, il pesce del giorno, la prova della banda per i Misteri, i figli al Nord che tornano ad agosto, la nave da crociera, la granita, la partita della squadra di fantasia, il prezzo del pane. Scelte per età e situazione, mai per genere; niente marchi, niente insulti.
- *Tocca:* dialogue, residents. *Tutele:* battute riviste da parlanti trapanesi.

**NC-30. Nuvolette di parola** · Sforzo M · Priorità A
- *Napulicraft:* testo 3D sopra chi parla, a pagine, con coda, dissolvenza e portata ridotta nel profilo leggero; ripiego sul messaggio sopra la hotbar (`residents/NpcSpeech`, client `NpcSpeechBubbles`).
- *Trapani:* la battuta in siciliano nella nuvoletta, i sottotitoli italiano o inglese in basso come oggi; opzione per spegnerle; si vedono le conversazioni spontanee che già facciamo.
- *Tocca:* dialogue (client). *Tutele:* nessuna.

**NC-31. Gesti e animazioni sul rig dei cittadini** · Sforzo L · Priorità A
- *Stato:* fatto (v0.11.0): 49 gesti in Blockbench sul modello nuovo dei cittadini, regole pure per chi li fa e quando (`Abitudini`), il gesto che accompagna ogni battuta (`Mimica`).
- *Napulicraft:* il server sceglie un gesto dall'attività e dall'umore; il client anima arti in due segmenti con IK, fonde le pose, riduce il dettaglio oltre 42 blocchi, rispetta "movimento ridotto" (`residents/CityGestures`, client `ResidentMotion`).
- *Trapani:* stessa divisione server/client, ma sul rig dei nostri modelli Blender: rammendare le reti, mescolare il cùscusu, sventolarsi con lo scirocco, il cenno del mento per dire no, la mano che chiama al bar, il saluto agli anziani; dettaglio pieno solo vicino.
- *Tocca:* residents (client), pipeline grafica. *Tutele:* nessun gesto associato alla mafia.

**NC-32. Volti e corporature a migliaia** · Sforzo M · Priorità A
- *Stato:* fatto (v0.11.0): aspetto composto a strati da un seme, venti visi, 63 capi, 40 divise; duemila cittadini tutti diversi, controllati da `AspettoTest`.
- *Napulicraft:* 3.000 skin da 29 modelli con scambio di palette e controllo che nessun volto si ripeta, più 100 "forme del viso" e altezza e larghezza 0,90–1,10: 250.000 aspetti (`residents/RosterAppearance`, `tools/generate_roster_skins.py`).
- *Trapani:* dai nostri 128 aspetti a migliaia: pochi corpi CC0 riggati, materiali, capelli e shape key (età, corporatura), con un test di unicità; completa "varianti di corporatura" della Fase 2.
- *Tocca:* residents, pipeline grafica. *Tutele:* nessuna corporatura legata a mestieri o caratteri.

**NC-33. Ciclo di vita del censimento** · Sforzo L · Priorità B
- *Napulicraft:* un anno di età ogni 7 giorni di gioco, coppie, nascite con condizioni (casa, risparmi, pasti), pensione, morte, eredità; recupero dei giorni persi limitato; tutto idempotente (`residents/NapoliCivicLife`, `world/CityCalendar`).
- *Trapani:* invecchiamento, nascite e morti (Fase 2): il fiocco sulla porta e la notizia sulla Gazzetta, i compleanni, i matrimoni, il lutto col *cunsolo* (Fase 11). Senza le loro regole rigide (coppie solo uomo-donna, neonati sempre con due nomi).
- *Tocca:* residents, events, phone. *Tutele:* le morti del censimento sono naturali e trattate con rispetto; nessun residente "ucciso che torna il giorno dopo".

**NC-34. Pranzo della domenica e punti d'uso in casa** · Sforzo M · Priorità B
- *Napulicraft:* pasto in 6 fasi visibili con ingredienti consumati dal frigo, accordi di famiglia (cucina chi è più bravo, i piatti a turno), 12 punti d'uso per casa che contano solo se l'NPC li raggiunge e li vede (`residents/CityDomestic`, `DomesticMeals`, `homes/CityHomeUse`).
- *Trapani:* la domenica all'una il cùscusu, in settimana la pasta con le sarde: le famiglie vicine al giocatore si vedono apparecchiare dalla finestra o dalla porta aperta d'estate. Compiti in famiglia per capacità, non per genere.
- *Tocca:* residents, food, interni (NC-6). *Tutele:* nessuno stereotipo di genere.

**NC-35. Code e prenotazioni** · Sforzo S-M · Priorità B
- *Napulicraft:* file d'attesa con prenotazioni a scadenza per porte, fermate e postazioni, anche per i giocatori (`residents/CityMovement`).
- *Trapani:* la fila dal panellaro, al banco del pesce, alla posta, al molo degli aliscafi; chi arriva prima viene servito prima. Senza bloccare i giocatori sulle porte.
- *Tocca:* residents, economy, vehicles. *Tutele:* nessuna.

**NC-36. Nomi e origini della Trapani di oggi** · Sforzo S · Priorità B
- *Napulicraft:* un terzo dei passanti virtuali ha nomi di altre origini (24 coppie, dal Senegal al Vietnam) (`residents/StreetNames`).
- *Trapani:* nel censimento anche famiglie di origine tunisina, romena, marocchina, srilankese, senegalese, con mestieri vari e non stereotipati; saluti nelle loro lingue solo dopo la revisione di parlanti (come previsto per Mazara).
- *Tocca:* residents, dialogue. *Tutele:* nessuna origine legata a crimine o a un solo mestiere.

**NC-37. Le "donne di fora": folklore benevolo** · Sforzo M · Priorità C
- *Napulicraft:* il Munaciello compare al buio, ruba un oggetto, lo nasconde nell'ultima cassa aperta con qualche moneta; si ferma col cornicello, si addomestica con i dolci (`residents/Munaciello`, `MunacielloFriendship`).
- *Trapani:* le *donni di fora* del folklore siciliano, raccontate dagli anziani come presenze notturne che premiano le case in ordine: chi lascia una cassatella sul tavolo trova al mattino una piccola sorpresa; chi le offende trova un oggetto spostato in una cassa. Niente furti dall'inventario, niente combattimento, niente mostri.
- *Tocca:* residents, events. *Tutele:* folklore presentato come racconto; fonti da verificare (sezione 9).

**NC-38. Leggende raccontate sulle Mura** · Sforzo S-M · Priorità B
- *Napulicraft:* figure leggendarie che compaiono di notte in luoghi precisi (Partenope sul lungomare, la Bella 'Mbriana in Galleria) (`world/NapoliScenes`).
- *Trapani:* un anziano narratore la sera sulle Mura di Tramontana racconta la falce caduta che diede forma alla città, Venere Ericina e le colombe di Erice, la *truvatura* (il tesoro incantato delle storie siciliane) che porta a una caccia al tesoro finita nel museo; ogni racconto ha una scheda nell'app Storia.
- *Tocca:* events, app Storia, dialogue. *Tutele:* nessuna leggenda religiosa; i racconti sono dichiarati come tali.

**NC-39. Piccole scene di vicinato** · Sforzo S-M · Priorità A
- *Napulicraft:* il paniere calato dal balcone a metà mattina, il caffè tra anziani, il rimprovero notturno a chi corre vicino a chi dorme (ricordato dall'NPC), l'accompagnamento a scuola (`world/CityNeighborhood`).
- *Trapani:* il *panaru* calato per il pane, il caffè degli anziani al bar della piazza, la signora che dalla finestra rimprovera chi fa rumore di notte, i nonni che portano i nipoti a scuola, le sedie sul marciapiede d'estate.
- *Tocca:* residents, dialogue. *Tutele:* battute rivedute da parlanti.

### 7.3 Lavoro, economia e cucina

**NC-40. Mestieri trapanesi con lavoro fisico** · Sforzo L · Priorità A
- *Napulicraft:* otto contratti a ore con timbratura, attrezzo, materia prima, banco, consegna e paga; ore contate solo vicino al lavoro; aree che si rinnovano (querce che ricrescono di notte) (`economy/NapoliEmployment`, `WorkResources`).
- *Trapani:* il salinaro (vasche che si ricaricano ogni giorno, rastrello, cumuli coperti di coppi, stagione da luglio a settembre), il pescatore (reti all'alba, cassette al mercato), il retaio che ricuce, il panellaro, il pasticcere delle cassatelle, il mastro d'ascia dei gozzi, il corallaro come bottega d'arte (lavorazione di pezzi già acquistati, nessuna raccolta in mare). Completa i mestieri della Fase 11.
- *Tocca:* economy, residents, world (aree). *Tutele:* i mestieri onesti non si incrociano mai con il crimine.

**NC-41. A bottega dal mastro** · Sforzo M · Priorità A
- *Napulicraft:* apprendistato in tre fasi descritte a testo al banco del mestiere, al massimo quattro al giorno, livelli che alzano la paga, commesse con il compenso riservato (`economy/WorkApprenticeship`).
- *Trapani:* imparare i gesti veri: incocciare il cùscusu (semola, acqua, movimento circolare della mano), intagliare il corallo col bulino, rastrellare il sale, rammendare una rete. Il maestro è un residente del censimento e la bottega è un luogo vero della città, senza nome commerciale.
- *Tocca:* economy, dialogue, food. *Tutele:* descrizioni culturali verificate.

**NC-42. Carriera di mestiere con attrezzi numerati** · Sforzo M · Priorità B
- *Napulicraft:* Apprendista, Qualificato, Specialista, Maestro; attrezzi di tre livelli con numero di serie che invalida la copia vecchia; riparazioni e sostituzioni (`economy/WorkCareer`).
- *Trapani:* i gradi da *picciottu di bottega* a *mastru*, il rastrello o il bulino "del maestro" con il nome inciso nel `CUSTOM_DATA`.
- *Tocca:* economy. *Tutele:* nessun termine che ricordi i gradi mafiosi.

**NC-43. Catalogo dei mestieri da dati** · Sforzo M · Priorità B
- *Napulicraft:* 915 lotti di lavorazione da un TSV con controlli all'avvio e un GameTest che li esegue tutti (`economy/CityTradesCatalog`).
- *Trapani:* un catalogo per mestiere (materiali, prodotto, stagione, luogo) caricato con un reload listener, modificabile con un datapack e verificato da un test.
- *Tocca:* economy, core. *Tutele:* nessuna.

**NC-44. Cooperativa sul bene confiscato** · Sforzo M · Priorità A
- *Napulicraft:* gruppi di almeno due giocatori, tre tipi di progetto, compenso riservato subito, quote proporzionali ai contributi, rimborso una volta sola se si annulla (`economy/CooperativeJobs`).
- *Trapani:* un bene confiscato restituito diventa una cooperativa inventata (nome da verificare) che produce olio, ortaggi o conserve; i giocatori e i volontari NPC contribuiscono con lavoro e materiali, il raccolto si vende al mercato, le quote vanno ai soci e una parte al quartiere. Completa la Fase 10, idee [3]-[5].
- *Tocca:* civic (beni confiscati), economy, phone (Comune). *Tutele:* nessuna cooperativa reale nominata; il guadagno è modesto e il valore è anche relazionale.

**NC-45. Attività con dipendenti NPC** · Sforzo M · Priorità B
- *Napulicraft:* si assume un adulto vicino pagando da 1 a 7 turni in anticipo, rimborsati se lo licenzi; la sua produzione va alla bottega del giocatore (`economy/CityPrivateWorkshop`, `CityJobCatalogue`).
- *Trapani:* la gestione attiva delle attività (Fase 3): il bar o la rosticceria del giocatore con un barista del censimento, turni, stipendio, le scelte davanti al comitato dei negozi liberi o alla busta.
- *Tocca:* economy, factions (busta), civic. *Tutele:* il pizzo resta una minaccia da denunciare, mai una meccanica di guadagno.

**NC-46. Filiera del pesce e del pane** · Sforzo M · Priorità B
- *Napulicraft:* grano consegnato al mattino, macinato e cotto solo se c'è il venditore; incarico di consegna quando la scorta è bassa; rifornimenti che costano alla cassa (`economy/CityEconomy`, `BakeryStock`, `DistrictShops`).
- *Trapani:* i pescherecci all'alba (già nostri) portano il pescato al Mercato del Pesce; le pescherie e i ristoranti si riforniscono da lì; con il maestrale niente pesce fresco e prezzi più alti; il panificio di quartiere chiede farina quando la scorta scende (Fase 9, vendita del pesce al ritorno).
- *Tocca:* economy, events (vento), vehicles. *Tutele:* nessuna.

**NC-47. Bilancio del Comune trasparente** · Sforzo M · Priorità B
- *Napulicraft:* un fondo comunale chiuso: entrano una parte delle vendite, i biglietti, le tasse; escono stipendi, riparazioni, cooperative; se è vuoto le paghe restano da riscuotere (`economy/WorkEconomy`).
- *Trapani:* nell'app Comune entrate e uscite della città: dove vanno i soldi dei biglietti e delle multe, quanto costa riparare i lampioni; la satira degli appalti gonfiati e la commissione straordinaria dopo uno scioglimento (Fase 10, [16]-[18]) diventano visibili nei conti.
- *Tocca:* phone (Comune), economy, civic. *Tutele:* nessuna amministrazione reale rappresentata.

**NC-48. Scambio sicuro tra giocatori** · Sforzo S-M · Priorità B
- *Napulicraft:* entro 6 blocchi, oggetti e denaro insieme, conferme azzerate a ogni modifica, regolamento atomico, scadenza di 2 minuti (`economy/PlayerTrade`).
- *Trapani:* scambio con schermata nostra e registro nel portafoglio con causale "scambio".
- *Tocca:* economy. *Tutele:* nessuna.

**NC-49. Guasti in città da riparare** · Sforzo S-M · Priorità B
- *Napulicraft:* fino a tre guasti aperti sulle linee di trasporto, che restano davvero ferme finché qualcuno non ripara (`economy/CityWorkIncidents`).
- *Trapani:* lampioni spenti in una via, una palina rotta, un semaforo guasto con il traffico che rallenta, una perdita d'acqua; li ripara l'operaio comunale (mestiere per giocatori e NPC), pagato dal bilancio del Comune (NC-47).
- *Tocca:* economy, vehicles, world. *Tutele:* nessuna.

**NC-50. Catalogo della cucina trapanese e postazioni** · Sforzo M · Priorità A
- *Napulicraft:* un unico JSON di cucina genera oggetti, ricette, advancement, modelli, traduzioni e documento; due tipi di cottura propri su `AbstractCookingRecipe`; postazioni che riusano la fornace vanilla con combustibile filtrato (`food/NapoliKitchen`, `KitchenStationBlock`, `tools/generate_kitchen.py`).
- *Trapani:* postazioni nostre: forno a legna (pane cunzato, rianata, pizza rossa), friggitoria (panelle, crocchè, arancine), cuscusiera con la *mafaradda* per incocciare, banco delle granite (mandorla, gelsi, limone), banco del pasticcere (cassatelle, cannoli, genovesi di Erice). Un catalogo dati in tre lingue che genera tutto, con un test che verifica che ogni ricetta si possa ottenere.
- *Tocca:* food, economy. *Tutele:* nessun marchio alimentare; il Marsala solo come ingrediente e cultura (già deciso).

**NC-51. Cùscusu di famiglia e cibo di strada** · Sforzo S · Priorità B
- *Napulicraft:* un dolce cura chi mangia e i compagni di squadra entro 16 blocchi; la borsa del fritto si ricarica di una porzione al minuto solo a giocatore collegato (`food/KitchenEffects`, `FryBagItem`).
- *Trapani:* il cùscusu di pesce servito a tavola cura tutti gli ospiti presenti (famiglia, amici, volontari); il *cuoppu* di panelle si ricarica piano finché sei online; arancina e pane cunzato si mangiano camminando.
- *Tocca:* food. *Tutele:* nessuna.

**NC-52. Calore e scirocco** · Sforzo S-M · Priorità B
- *Napulicraft:* una barra di calore che sale al sole e scende in acqua, con debolezza sopra 80 e una bevanda che rinfresca (`food/KitchenEffects`, barra disegnata da `interface/HudClient`).
- *Trapani:* con lo scirocco (già nostro) il calore sale più in fretta; si scende con la granita, il gelo di mellone, l'ombra, un bagno a San Giuliano, la controra in casa. Disattivabile.
- *Tocca:* food, events (vento), HUD. *Tutele:* nessuna.

**NC-53. L'enigma del cùscusu** · Sforzo S · Priorità C
- *Napulicraft:* dopo un piatto speciale, tre domande sulla preparazione e un premio una volta sola (`food/KitchenStationBlock` tavoletta dell'enigma).
- *Trapani:* la nonna mette alla prova chi vuole la sua ricetta: tre domande (incocciare, cuocere a vapore, il brodo di pesce); il premio è la scheda della ricetta e una guantiera.
- *Tocca:* food, dialogue. *Tutele:* nessuna.

**NC-54. Ricetta fissata con lista della spesa** · Sforzo S · Priorità B
- *Napulicraft:* si "fissa" una ricetta e il menu mostra gli ingredienti mancanti e dove comprarli (`food/CompanionRecipes`).
- *Trapani:* nel telefono un'app Ricette: fissi le busiate al pesto trapanese e vedi cosa manca e quale negozio vicino lo vende.
- *Tocca:* phone, food, economy. *Tutele:* nessuna.

**NC-55. Ambulatorio e scuola che funzionano davvero** · Sforzo M · Priorità B
- *Napulicraft:* l'ambulatorio visita solo se il medico è in servizio e presente, consuma una medicina e costa poco; la scuola nei feriali fa crescere l'esperienza dei ragazzi (`core/CityServices`).
- *Trapani:* la guardia medica e le scuole del censimento con orari veri; la scuola che fa memoria e il doposcuola nei beni confiscati (Fase 10, [14]-[15]) diventano luoghi dove succede qualcosa.
- *Tocca:* residents, civic, events. *Tutele:* nessuna scuola reale nominata in contesti negativi.

### 7.4 Case

**NC-56. Ospiti, coinquilini e permessi** · Sforzo M · Priorità A
- *Napulicraft:* chi ospita invita giocatori o NPC; tre capacità separate (porte, elettrodomestici, contenitori) e due ruoli (ospite, coinquilino); revocare chiude subito l'inventario aperto; gli inviti decadono se cambia chi ospita (`homes/HouseGuests`, `CityProperty`).
- *Trapani:* per le case dei giocatori in multigiocatore e per i **beni confiscati restituiti**: l'associazione che gestisce il bene assegna ai volontari e ai giocatori ruoli e capacità (entrare, usare la cucina, aprire il magazzino), con un registro di chi ha accesso.
- *Tocca:* homes, civic. *Tutele:* nessuna.

**NC-57. Cene e pranzi organizzati: la Cena di San Giuseppe** · Sforzo M · Priorità A
- *Napulicraft:* si organizza una cena da 1 a 30 minuti prima, si invitano giocatori e NPC (che accettano secondo età, impegni e fiducia), gli ospiti portano il pane che diventa porzioni condivise, gli avanzi si recuperano una volta; accesso alla casa solo durante l'evento (`street-life/CityGatherings`, `homes/HouseGuests`).
- *Trapani:* il pranzo della domenica e la missione "A Cena di San Giuseppe" già in Fase 11 (questua, alloro sulla porta, pranzo dei tre santi): inviti, chi porta cosa, la tavola apparecchiata, i vicini che passano. Anche la cena in famiglia dopo una giornata di festa.
- *Tocca:* missions, homes, food, residents. *Tutele:* la tradizione religiosa si mostra con rispetto, senza premi materiali.

**NC-58. Arredare casa con mobili funzionali** · Sforzo M · Priorità B
- *Napulicraft:* mobili con stato acceso e orientamento e un ciclo a tick programmato, senza block entity; sedute come marker invisibili; acquisto atomico; spostamento dentro la casa; pavimenti rifatti a mattonelle (`homes/HomeFixtureBlock`, `NapoliFurniture`, `HomeCustomization`).
- *Trapani:* mobili modellati in Blender ed esportati a cuboidi: moka sul fornello, credenza con le guantiere, tavolo con la tovaglia ricamata, ventilatore per lo scirocco, pentola del cùscusu, televisore, gerani sul balcone. Comprati nei negozi di arredamento della città e spostati con un comando o col telefono.
- *Tocca:* homes, economy, pipeline grafica. *Tutele:* nessun marchio di elettrodomestici.

**NC-59. Morosità, sfratto e Fondo antiusura** · Sforzo M · Priorità B
- *Napulicraft:* periodi di addebito, bollette, pagamento automatico, contratto chiuso dopo tre insoluti; gli NPC in difficoltà finiscono in una casa pubblica (`homes/CityHousingFinance`).
- *Trapani:* arretrati e sfratto per affitti e mutui; chi è in difficoltà riceve dal telefono l'avviso dello sportello antiusura e del Fondo di solidarietà (Fase 13), come alternativa a chi "presta" senza scrupoli. Nessun dettaglio su come funziona l'usura.
- *Tocca:* homes, economy, civic, phone. *Tutele:* nessuna istruzione operativa.

**NC-60. Campanello, chiave e casa piena** · Sforzo S-M · Priorità C
- *Napulicraft:* cliccare la porta senza permesso suona il campanello; un NPC padrone di casa apre se si fida; la chiave apre solo la propria casa; con la casa piena l'ospite aspetta fuori e poi va al bar (`world/CityArrivals`, `homes/HousingCapacity`).
- *Trapani:* bussare e aspettare, il citofono nei palazzi di via Fardella, la chiave della casa di famiglia; la capienza si controlla solo quando qualcuno entra, non a ogni tick.
- *Stato (v0.11.0):* il citofono c'è in tutti i palazzi con più famiglie e risponde chi ci abita davvero (`CitofonoBlock`, `Intercom`); mancano bussare, la chiave e la capienza.
- *Tocca:* homes, residents. *Tutele:* nessuna.

### 7.5 Telefono

**NC-61. Fotocamera e taccuino per giornalisti e investigatori** · Sforzo L · Priorità A
- *Napulicraft:* la "lente" si sposta dove sta il telefono, campo visivo dedicato, ritaglio 3:4 copiato sulla GPU dopo gli effetti finali, foto salvate su un thread di I/O, galleria; app Note (`phone/PhoneCameraMixin`, `PhoneGameRendererMixin`, `PhonePhoto`, `PhoneGallery`).
- *Trapani:* la fotocamera (Fase 4) per giornalisti e investigatori: il server registra di ogni scatto il luogo, l'ora e chi era visibile; la foto si appende alla bacheca come indizio o a un articolo della Gazzetta. Un taccuino del cronista collegato ai casi.
- *Tocca:* phone, justice (indagini), Gazzetta. *Tutele:* niente foto ai luoghi della Memoria usate come "prove"; nessun riconoscimento di persone reali.

**NC-62. Servizi con consegna fisica** · Sforzo M · Priorità B
- *Napulicraft:* l'ordine fa partire un fattorino NPC in motorino dal locale più vicino, che parcheggia e chiede il pagamento a voce; si paga alla consegna dopo aver simulato l'inventario; l'UUID dell'attore coincide con quello della prenotazione (`phone/PizzaDelivery`, `PhoneServices`).
- *Trapani:* arancine e panelle a domicilio da una rosticceria della città (senza nome reale nel dialogo), l'ambulanza del 118 verso l'ospedale, il soccorso stradale (NC-70); tutto con il taxi che già abbiamo come modello.
- *Tocca:* phone, vehicles, economy. *Tutele:* nessuna.

**NC-63. Numero antiracket e 112 con una risposta fisica** · Sforzo S-M · Priorità A
- *Napulicraft:* il 112 ha un'attesa tra due chiamate e fa arrivare un agente alle spalle del giocatore, fuori vista e in un punto raggiungibile, che lo segue per un po' (`phone/PhoneServices`).
- *Trapani:* il numero (inventato) dell'associazione "Spalla a Spalla" fa arrivare un volontario che accompagna il commerciante; il 112 manda la pattuglia più vicina. La chiamata apre una scheda sulla bacheca o nel fascicolo.
- *Tocca:* phone, civic, justice. *Tutele:* numeri inventati e non componibili nella realtà.

**NC-64. Scambio dei contatti tra giocatori** · Sforzo S · Priorità C
- *Napulicraft:* offerta entro 8 blocchi, doppio consenso, scadenza 60 s; i dati appartengono all'account, non all'oggetto, così un telefono rubato non mostra le chat (`phone/PhoneBook`, `Phones`).
- *Trapani:* "dammi il numero" tra giocatori vicini; il telefono come oggetto non porta con sé i dati.
- *Tocca:* phone. *Tutele:* nessuna.

**NC-65. La chiamata della mamma col conto alla rovescia** · Sforzo S · Priorità C
- *Napulicraft:* a pranzo e a cena la mamma chiama; se torni in 90 s trovi da mangiare, altrimenti ti tira una ciabatta (`media/Situazioni`).
- *Trapani:* la mamma del censimento chiama all'una: se arrivi in tempo c'è la guantiera e una benedizione, se fai tardi solo un messaggio deluso e il piatto in caldo. Mai la ciabatta.
- *Tocca:* phone, missions ("Pranzo dalla mamma"). *Tutele:* nessuna violenza domestica, neanche comica.

### 7.6 Mobilità

**NC-66. Orari deterministici e mezzi virtuali** · Sforzo M-L · Priorità A
- *Napulicraft:* la posizione di ogni mezzo è una funzione del tempo (tempo − epoca − ritardo del singolo mezzo); un mezzo è entità solo vicino ai giocatori; ritardi, pioggia, sciopero e manutenzione; itinerari con cambi; biglietto con cambi inclusi (`mobility/CityNetwork`).
- *Trapani:* le 16 linee urbane con orari estivi e invernali e festivi (Fase 9), il treno per Marsala, gli aliscafi per le Egadi cancellati dal vento forte, tabellone delle partenze alle fermate e nell'app; i passeggeri NPC sanno quando passa il loro autobus.
- *Tocca:* vehicles, events (vento, sciopero), phone. *Tutele:* nessuna azienda reale nelle storie negative.

**NC-67. Funivia Trapani–Erice** · Sforzo L · Priorità A
- *Napulicraft:* l'ascensore di città è un ArmorStand marker invisibile su cui sale il giocatore, mosso dal server con un'interpolazione in tre fasi; si ferma se il vano è ostruito (`mobility/CityLift`).
- *Trapani:* due cabine modellate in Blender che viaggiano lungo il cavo tra Casa Santa ed Erice, con lo stesso orario deterministico (NC-66), ferme con il vento forte; il panorama sulle saline e sulle Egadi. Serve il rilievo (Fase 12).
- *Tocca:* vehicles, world (DEM), events. *Tutele:* nessuna.

**NC-68. Precedenze agli incroci e pedoni che si scansano** · Sforzo M · Priorità A
- *Napulicraft:* ogni veicolo pubblica un'intenzione valida 2 tick; agli incroci senza semaforo si confrontano i tempi d'arrivo e poi una priorità (linea, ambulanza, polizia, servizio, altri); non si entra se oltre non c'è spazio; i pedoni in corsia vengono avvisati e cercano un rifugio sul marciapiede (`mobility/RoadTraffic`).
- *Trapani:* completa "precedenze agli incroci senza semaforo" della Fase 7: destra libera, priorità ai mezzi di soccorso con la sirena, colpetto di clacson di cortesia; i pedoni del censimento si spostano sul marciapiede.
- *Tocca:* vehicles, residents. *Tutele:* nessuna.

**NC-69. Danni, guasti e guida prudente** · Sforzo S-M · Priorità B
- *Napulicraft:* condizione del veicolo con velocità ridotta, fumo e motore guasto; urti calcolati dalla velocità; i pedoni non vengono mai feriti; i passeggeri NPC si stressano se guidi male e il rapporto ne risente (`mobility/VehicleMechanics`, `CityPassengers`).
- *Trapani:* danni e riparazioni dal meccanico per i nostri tre veicoli; dare un passaggio a un vicino con guida prudente migliora il rapporto; il nostro reato di investimento resta come oggi.
- *Tocca:* vehicles, residents, justice. *Tutele:* nessuna ricompensa per la guida spericolata.

**NC-70. Carro attrezzi, rimozione e depositeria** · Sforzo M · Priorità B
- *Napulicraft:* carro attrezzi a stati salvati (arrivo, ispezione, riparazione sul posto o carico sulla rampa, officina, ritiro o pagamento), ticket di chunk per il percorso (`mobility/RoadsideMechanic`).
- *Trapani:* soccorso stradale, rimozione per divieto di sosta da parte della Polizia Municipale, e i **veicoli sequestrati** portati in depositeria: se il sequestro diventa confisca il mezzo entra nella catena dei beni confiscati.
- *Tocca:* vehicles, justice, civic. *Tutele:* nessuna.

**NC-71. Fari, clacson e motori** · Sforzo M · Priorità B
- *Napulicraft:* fari veri con blocchi `light` temporanei davanti al muso e registro per ripulirli; clacson degli NPC prima di cortesia poi spazientito; motori sintetizzati con tono e volume che seguono la velocità, al massimo 12 suoni vicini (`mobility/VehicleMechanics`, `RoadTraffic`, `tools/GenVehicleAudio.java`).
- *Trapani:* la sera le strade si illuminano dei fari; il suono inconfondibile del motocarro e del motorino; la lamentela del clacson in siciliano, senza parolacce.
- *Tocca:* vehicles, pipeline audio. *Tutele:* nessuna.

**NC-72. A bordo: corridoio, posti in piedi, salita animata** · Sforzo M · Priorità C
- *Napulicraft:* sui mezzi Spazio per alzarsi o sedersi, W/S per camminare nel corridoio, porte che si aprono a veicolo fermo, salita interpolata nello spazio del veicolo (`mobility/VehicleCabin`, `Boarding`).
- *Trapani:* sull'autobus si sale dalla porta anteriore, si timbra, si cerca posto o si resta in piedi tenendosi al corrimano; gli anziani del censimento si siedono per primi.
- *Tocca:* vehicles, residents. *Tutele:* nessuna.

**NC-73. Casco e codice della strada** · Sforzo S · Priorità B
- *Napulicraft:* il casco è un elmo equipaggiabile; chi guida senza davanti a un agente viene fermato (`core/Napuli` casco, `public-order/Carabinieri` reato CASCO).
- *Trapani:* il casco si compra dal concessionario; senza casco la Polizia Municipale multa; nessuna derisione di chi lo porta (la loro versione la prevede). Un messaggio educativo per i 14 anni.
- *Tocca:* vehicles, justice, economy. *Tutele:* nessuno stereotipo sui ragazzi in motorino.

### 7.7 Giustizia, indagini e ordine pubblico

**NC-74. Centrale operativa con caposquadra e fiancheggiatori** · Sforzo M · Priorità A
- *Napulicraft:* ogni 20 tick una fotografia delle assegnazioni, allarmi ordinati per gravità, squadre da 3 o 5 agenti, un caposquadra che punta al sospetto e due che lo affiancano più avanti, perlustrazione attorno all'ultimo avvistamento (`public-order/PoliceDispatch`, `PoliceTactics`).
- *Trapani:* la nostra centrale reale coordina le pattuglie del censimento con lo stesso schema; serve anche per i servizi d'ordine durante la processione e il corteo del 21 marzo.
- *Tocca:* justice. *Tutele:* fermo non violento come oggi.

**NC-75. Fuga equa** · Sforzo S-M · Priorità A
- *Napulicraft:* gli agenti conoscono solo l'ultima posizione vista; la fuga avanza solo se sei al coperto e nessuno ti vede, per 20 s continui; se ti rivedono riparte da zero (`public-order/PoliceSearch`, `PoliceManhunt`).
- *Trapani:* lo stesso criterio per il nostro livello di ricerca, ma salvato col giocatore: disconnettersi non cancella la ricerca (loro sì).
- *Tocca:* justice. *Tutele:* nessuna.

**NC-76. Posto di blocco** · Sforzo M · Priorità B
- *Napulicraft:* due agenti in auto vanno 12–24 blocchi più avanti del sospetto e mettono l'auto di traverso per 15 s (`public-order/PoliceVehicles`).
- *Trapani:* posti di blocco sulle uscite della città (via Marsala, lungomare) durante le ricerche e i controlli stradali ordinari, con la paletta.
- *Tocca:* justice, vehicles. *Tutele:* nessuna.

**NC-77. Prove fisiche e sequestro** · Sforzo M · Priorità A
- *Napulicraft:* la refurtiva porta nel `CUSTOM_DATA` il proprietario e una riga di descrizione; all'arresto si sequestrano gli oggetti marcati e quelli del tag "confiscabile"; il testimone riconosce un suo oggetto (`public-order/CityCrimeEvidence`, `Carabinieri`, tag `confiscable_weapons`).
- *Trapani:* reperti con catena di custodia (chi l'ha trovato, quando, dove) da appendere alla bacheca; il sequestro porta l'oggetto o il veicolo in depositeria; con una misura di prevenzione diventa confisca e poi bene restituito alla città, chiudendo il cerchio con la nostra catena dei beni confiscati.
- *Tocca:* justice, civic, vehicles (NC-70). *Tutele:* nessuna arma acquistabile per essere sequestrata: i reperti sono documenti, denaro, veicoli, merce contraffatta.

**NC-78. Notifica a mano degli atti** · Sforzo S-M · Priorità B
- *Napulicraft:* un NPC compare a circa 50 blocchi, raggiunge il giocatore e apre un dialogo con token e scadenza (lo usano per una tassa con una persona reale, da non portare: `street-life/GiorgiaMeloni`).
- *Trapani:* lo schema rovesciato in positivo: l'ufficiale giudiziario consegna la citazione o l'avviso di conclusione delle indagini (Fase 13), il vigile la multa, il volontario dell'associazione l'invito all'udienza. Il giocatore può leggere, firmare, chiedere un avvocato.
- *Tocca:* justice, civic. *Tutele:* nessuna persona reale; nessuna trappola punitiva se non si viene trovati.

**NC-79. Traduzione a piedi e Casa circondariale inventata** · Sforzo L · Priorità B
- *Napulicraft:* scorta fisica senza teletrasporti lungo un percorso, cancelli a doppio varco, celle, ora d'aria e appello, piani di riserva se l'auto non arriva, ticket di chunk per il percorso (`public-order/PrisonEscort`, `ParadeCustody`, `NapoliPrison`, `PrisonSecurity`).
- *Trapani:* la detenzione con rieducazione della Fase 13 (colloqui, biblioteca, lavoro) in una Casa circondariale dal nome inventato (da verificare che non esista), con la traduzione in tribunale per l'udienza.
- *Tocca:* justice. *Tutele:* nessun carcere reale nominato; detenzione raccontata con sobrietà.

**NC-80. Denuncia ritardata e paura della vittima** · Sforzo S-M · Priorità B
- *Napulicraft:* la vittima chiama il 112 dopo qualche secondo mentre si allontana; la denuncia vale per un tempo limitato (`public-order/CityResidentSafety`).
- *Trapani:* le vittime di intimidazione possono esitare, chiamare più tardi o non chiamare: l'omertà diventa un costo visibile, e l'accompagnamento dell'associazione cambia la scelta.
- *Tocca:* justice, civic, residents. *Tutele:* niente reazioni armate dei residenti (la loro versione le ha).

**NC-81. Borseggiatori da fermare** · Sforzo M · Priorità C
- *Napulicraft:* alcuni adulti del censimento rubano di notte piccole somme ad altri residenti e scappano; il giocatore li raggiunge e restituisce il denaro (`public-order/CityThieves`).
- *Trapani:* d'estate sul lungomare un borseggiatore generico: il giocatore (cittadino o agente) può fermarlo e restituire il portafoglio, guadagnando fiducia. Il giocatore non può fare il borseggiatore.
- *Tocca:* justice, residents. *Tutele:* nessuna origine, quartiere o mestiere associati ai ladri.

**NC-82. Scavo solo dei blocchi dei giocatori** · Sforzo M · Priorità C
- *Napulicraft:* un agente bloccato può rompere solo i blocchi piazzati da giocatori, con la velocità vanilla e le crepe visibili, rispettando `mobGriefing` (`public-order/PoliceTactics`).
- *Trapani:* in multigiocatore le barricate dei giocatori non fermano per sempre gli agenti; la città OSM resta intatta (NC-8).
- *Tocca:* justice. *Tutele:* nessuna.

### 7.8 Media e vita sociale

**NC-83. Radio di quartiere satirica, sincronizzata** · Sforzo M · Priorità A
- *Napulicraft:* il server pesca da un mazzo senza ripetizioni e pubblica un "cue" (tick d'inizio + indice); ogni client calcola dove si trova; sigle; chi arriva a metà aspetta il pezzo dopo (`media/RadioTalk`, `Radio`, `RadioWheelScreen`).
- *Trapani:* la radio di quartiere satirica della Fase 10 ([12]): rassegna della Gazzetta, bollettino del vento e degli aliscafi, abbanniate, ospiti di fantasia, silenzio nei giorni della Memoria. Si ascolta in auto, in motocarro, nei bar. Contenuti registrati da doppiatori con liberatoria, sigle originali. Nome inventato (da verificare).
- *Tocca:* media (nuovo), vehicles, events. *Tutele:* nessuna voce di privati, nessuna emittente reale ritrasmessa.

**NC-84. Colonna sonora per situazioni** · Sforzo M · Priorità B
- *Napulicraft:* il server dice il "momento" (morte, lite, vittoria, notte, risveglio…) con priorità e pause; il client sceglie il brano e parte dal ritornello con una dissolvenza (`media/Music`, `Situazioni`, `Songs`).
- *Trapani:* musiche originali per la scelta morale, l'arresto, la denuncia, la festa; silenzio per la Memoria; durante i Misteri solo la banda in strada, nessuna musica di sottofondo.
- *Tocca:* media, events, missions. *Tutele:* nessun brano commerciale.

**NC-85. La tua musica sull'autoradio** · Sforzo S-M · Priorità C
- *Napulicraft:* cartella con sottocartelle-stazioni, file dell'utente convertiti in mono e trasmessi in streaming da un namespace inventato tramite un mixin (`media/UserMusic`, `SoundBufferLibraryMixin`).
- *Trapani:* opzionale, solo OGG e WAV (niente librerie in più), niente importazione da internet; la stazione scelta si sincronizza, i file restano locali.
- *Tocca:* media, vehicles. *Tutele:* la mod non include né scarica brani.

**NC-86. TV locale inventata** · Sforzo M · Priorità B
- *Napulicraft:* ogni televisore ha un canale (sport, notizie, meteo); partite simulate con risultati deterministici; festa in piazza se vince la squadra di casa (`media/NapoliBroadcast`, `TelevisionScreen`).
- *Trapani:* il telegiornale della Gazzetta, il meteo del vento, la partita della squadra di fantasia, la diretta della regata; nei giorni dei Misteri la diretta della processione come fanno le TV locali, con rispetto. Nome inventato (da verificare).
- *Tocca:* media, events, homes. *Tutele:* nessuna emittente reale.

**NC-87. Chat di prossimità** · Sforzo S-M · Priorità B
- *Napulicraft:* la chat arriva entro 15 blocchi; comandi per urlare (70), sussurrare (5), bisbigliare (2); il mixin avvolge solo l'invio, così firme e filtri vanilla restano intatti (`street-life/ProximityChat`, `ProximityChatMixin`).
- *Trapani:* opzione per i server di gioco di ruolo, con nomi nostri (gridare per l'abbanniata, sussurrare); il telefono per chi è lontano. Da noi anche i messaggi privati vanilla vanno regolati, che loro lasciano globali.
- *Tocca:* core, phone. *Tutele:* nessuna.

**NC-88. Movida analcolica della Marina** · Sforzo M · Priorità B
- *Napulicraft:* di notte escono solo adulti in salute; bar e locali con orari, DJ, balli; ordinazioni analcoliche (`street-life/CityNightlife`, `CityMovida`, `CityDanceFloor`).
- *Trapani:* le sere d'estate tra via Torrearsa, la piazza del Mercato del Pesce e il lungomare: granite, musica, passeggio; il sabato più tardi.
- *Tocca:* residents, events, economy. *Tutele:* niente alcol come meccanica (14+).

**NC-89. Uscire in comitiva** · Sforzo S-M · Priorità C
- *Napulicraft:* inviti di gruppo con token e scadenza, il capo sceglie la meta e tutti la vedono, avviso d'arrivo, nessun teletrasporto (`interface/CompanionMeetups`).
- *Trapani:* "a passiata" del sabato sera sul Corso con gli amici giocatori, il giro delle granite, l'appuntamento al porto per vedere la regata.
- *Tocca:* phone, interfaccia. *Tutele:* nessuna.

**NC-90. Vetrina con didascalia** · Sforzo S · Priorità B
- *Napulicraft:* un blocco espositivo (il presepe della Certosa) che al clic mostra una didascalia storica, senza altre interazioni (`blocks/CertosaNativityBlock`).
- *Trapani:* vetrine nei musei e nei luoghi della città: l'arte del corallo al Museo Pepoli, il sale al Museo del Sale, la leggenda della falce nella Torre di Ligny, i pannelli della Memoria nei luoghi intitolati alle vittime (già nostri, ora come oggetti nel mondo).
- *Tocca:* world, app Storia e Memoria. *Tutele:* nessuna interazione di gioco con oggetti sacri.

### 7.9 Sport

**NC-91. Torneo dei rioni nel campetto restituito** · Sforzo L · Priorità B
- *Napulicraft:* partita giocabile con pallone simulato dal server, IA semplice, statistiche che cambiano la fisica, calendari all'italiana con ricevute dei premi (`football/FootballPractice`, `CityLeague`).
- *Trapani:* calcetto a cinque nel campetto di un bene confiscato restituito: squadre di rione inventate (San Pietro, Casalicchio, Palme, Borgo Annunziata, Fontanelle, Cappuccinelli, Xitta, Villa Rosina) e la squadra granata di fantasia già prevista (Fase 11). Meno reclutamento dove c'è sport (Fase 10, [15]).
- *Tocca:* civic, residents, events. *Tutele:* nessuna squadra o competizione reale; niente scommesse né pacchetti casuali.

**NC-92. Basket e regata** · Sforzo M · Priorità B
- *Napulicraft:* tiri liberi con una palla simulata, sprint cronometrato con record (`football/FootballSports`).
- *Trapani:* tiri liberi nel playground del lungomare (la città ama il basket); una regata in porto con barche mosse dal vento del giorno e boe come checkpoint. La storia delle regate internazionali del 2005 come scheda (da verificare).
- *Tocca:* events, vehicles (barche). *Tutele:* nessuna squadra reale.

**NC-93. Palestra popolare nel bene confiscato** · Sforzo M · Priorità B
- *Napulicraft:* macchine da palestra che contano le ripetizioni leggendo sul server i tasti premuti, carichi che crescono, progressi con un tetto stagionale (`football/PublicGym`, `FootballGym`, `FootballTrainingProgram`).
- *Trapani:* la palestra popolare in un bene restituito (Fase 10, [15]), con un istruttore volontario; serve ai ragazzi del quartiere e sottrae spazio al reclutamento.
- *Tocca:* civic, residents. *Tutele:* nessuna.

### 7.10 Interfaccia, lingua, qualità e pipeline

**NC-94. Primi passi legati ad azioni vere** · Sforzo S · Priorità A
- *Napulicraft:* quattro passi (parla con un vicino, trova lavoro, prendi un mezzo, compra il pranzo) segnati da azioni vere in altri moduli, con la meta più vicina indicata; idempotente (`interface/CityOnboarding`).
- *Trapani:* parla con un vicino, compra un'arancina, prendi l'autobus, trova lavoro o una bottega; la Memoria proposta a parte, senza obbligo.
- *Tocca:* missions, factions (scelta iniziale), phone. *Tutele:* nessuna.

**NC-95. Opzioni di accessibilità** · Sforzo S-M · Priorità A
- *Napulicraft:* per ogni giocatore luce, particelle, lampi, silenzio e testo; gli effetti della mod passano da funzioni che li riducono o li sostituiscono con un avviso scritto; "movimento ridotto" e "lampi ridotti" (`core/CityEffects`, `interface/CompanionOptions`).
- *Trapani:* fuochi della festa senza lampi, sabbia dello scirocco attenuata, nuvolette e gesti ridotti, avvisi scritti per le campane e i botti. Completa "accessibilità" della Fase 14.
- *Tocca:* core, events, client. *Tutele:* nessuna.

**NC-96. Guida della città con ricerca e preferiti** · Sforzo M · Priorità C
- *Napulicraft:* menu con pagine costruite dal server, ricerca senza accenti, preferiti, categorie, tracker (`interface/CityCompanion`, `CompanionScreen`).
- *Trapani:* un'app "Guida" nel telefono: botteghe aperte ora, fermate, luoghi, case, lavoro, con ricerca tollerante come quella di `/trapani vai`.
- *Tocca:* phone. *Tutele:* nessuna.
- *Stato (v0.11.0):* codice fatto, da guardare nel gioco. App Guida: ricerca che perdona gli errori, preferiti, negozi aperti adesso, «oggi in città».

**NC-97. Esportazione dei testi per la revisione del siciliano** · Sforzo S · Priorità A
- *Napulicraft:* un comando esporta il catalogo della città in TSV su un thread di I/O; uno script sincronizza le tre lingue da un file di testo (`core/CityAdmin`, `tools/update_city_translations.mjs`).
- *Trapani:* un comando che esporta tutte le battute e le voci in siciliano con italiano, inglese, contesto e stato `da_verificare` in un foglio per i parlanti trapanesi, e un'importazione delle correzioni; un test che segnala le voci identiche all'italiano o mancanti.
- *Tocca:* dialogue, core, lingua. *Tutele:* revisione obbligatoria dei parlanti.

**NC-98. Siciliano anche per i testi del gioco base** · Sforzo M · Priorità A
- *Napulicraft:* la lingua `nap_it` ha più chiavi dell'italiano perché traduce anche 214 testi vanilla (morti, menu, opzioni, biomi) (`core/.../lang/nap_it.json`, `pack.mcmeta`).
- *Trapani:* la nostra lingua Sicilianu (50 voci oggi) estesa ai testi del gioco base: messaggi di morte, menu, nomi dei biomi e degli oggetti più comuni, sempre con revisione. Aiuta a sentire il gioco "in siciliano" e non solo la mod.
- *Tocca:* lingua. *Tutele:* revisione dei parlanti; grafia coerente.

**NC-99. Batteria di verifica e telemetria** · Sforzo M · Priorità A
- *Napulicraft:* GameTest con giocatori finti collegati, test client che trovano i pulsanti dall'etichetta tradotta e controllano sovrapposizioni a quattro dimensioni della GUI, soak con scrittura e rilettura dopo un riavvio vero, due client dietro un proxy di latenza, percentili dei tick in CSV (`testing/*`, `performance/CityPerformance`).
- *Trapani:* estendere l'autotest: un soak di 7 giorni di gioco accelerati con riavvio (censimento, beni confiscati, processi, missioni), test multigiocatore con latenza, controllo dei widget a più scale, p50/p95/p99 nei report. Codice di test fuori dal JAR di rilascio.
- *Tocca:* core, tutti i moduli. *Tutele:* nessuna.

**NC-100. Provenienza degli asset e controllo automatico** · Sforzo S · Priorità A
- *Napulicraft:* (in negativo) asset senza fonte, immagini IA non dichiarate, texture derivate da Mojang sotto MIT.
- *Trapani:* un manifest per ogni asset (fonte, autore, licenza, data, impronta) e un controllo in build che rifiuta i PNG con un manifest C2PA di IA non dichiarato; le fonti CC0 dei modelli Blender citate nel NOTICE.
- *Tocca:* pipeline grafica, build. *Tutele:* licenze pulite.

**NC-101. Oggetti 3D in mano, icona 2D renderizzata** · Sforzo M · Priorità A
- *Napulicraft:* la definizione dell'oggetto sceglie con `display_context` l'icona 2D (inventario, terra, cornici) o il modello 3D (in mano); l'icona è renderizzata dallo stesso modello (`tools/GenWeapons.java`, `items/*.json`).
- *Trapani:* per gli oggetti di scena (telefono, pizzino, moka, rastrello del salinaro, bulino, guantiera): modello in Blender esportato, icona renderizzata da Blender con camera e luci fisse, così inventario e mano coincidono.
- *Tocca:* pipeline grafica, core (oggetti). *Tutele:* nessuna.

**NC-102. Diario come proiezione dello stato** · Sforzo S · Priorità B
- *Napulicraft:* il diario mostra compiti, turni, consegne e bollette leggendo i dati già salvati dai sistemi, senza tenere una copia propria (`interface/CompanionJournal`).
- *Trapani:* un'agenda nel telefono (Fase 4) che legge missioni, turni, udienze, onomastici, bandi del Comune e inviti senza duplicare dati.
- *Tocca:* phone. *Tutele:* nessuna.

**NC-103. Souvenir onesti** · Sforzo S · Priorità C
- *Napulicraft:* un'ampolla d'"aria di Napoli" venduta ai turisti come scherzo (`economy/CityResidentShop`).
- *Trapani:* il sacchetto di sale delle saline, la cartolina della Colombaia, un "barattolo di maestrale" come battuta sulla città del vento; venduti nei negozi di souvenir ai turisti (NC-23).
- *Tocca:* economy. *Tutele:* nessuna battuta che dipinga la città come mafiosa.

**NC-104. Scelte rapide con dialoghi vanilla e token monouso** · Sforzo S · Priorità B
- *Napulicraft:* tanti menu sono dialoghi vanilla del server con pulsanti che eseguono comandi protetti da un token che scade (`MultiActionDialog` in molti moduli).
- *Trapani:* per conferme e scelte morali brevi (accetti la busta? denunci? firmi?) un dialogo vanilla con token monouso, senza scrivere una schermata per ognuna; le schermate nostre restano per telefono, bacheca e dialoghi lunghi.
- *Tocca:* core, missions, factions. *Tutele:* nessuna.

---

## 8. Cosa non portare e perché

### 8.1 Persone reali, marchi, istituzioni

| Elemento in Napulicraft | Dove | Perché no |
|---|---|---|
| Una presidente del Consiglio reale come NPC che ogni 3 giorni chiede il 30% dei soldi o 15 oggetti e fa arrestare chi rifiuta o non si fa trovare | `street-life/GiorgiaMeloni`, ruolo in `residents/NapoliResident`, skin, chiavi `napuli.tax.*`, `economy/TaxVisitTest` | persona reale, satira politica personale, punizione arbitraria |
| Un venditore "fetish" con testa-ritratto caricaturale, calzini da annusare e formaggio dall'odore di piedi | `residents/NapoliResident` (PEPPE_FETISH), `NapoliResidentModel`, `street-life/PeppeFetish`, `CalziniSporchiItem` | probabile persona reale, contenuto sessuale, inadatto ai 14 anni |
| Meme con voci di persone reali (folla in attesa di un cantante, vocali virali), un santuario laico a un calciatore, battute di attori e autori famosi | `street-life/NapoliStreetMemes`, `world/NapoliCentro`, file di lingua | persone reali, voci senza consenso |
| Un parco intitolato a una vittima reale usato come meta di un gioco con il crimine | `world/NapoliAtlas` | rispetto per le vittime: da noi i luoghi della Memoria stanno solo nell'app Memoria |
| Telefoni di marca con loghi, slogan e interfacce imitate; un marchio sabotato di nascosto (batteria, ritardi, foto peggiori) | `phone/PhoneModel`, `Phones`, `PhoneScreen`, `tools/GenPhoneTextures.java`, `GenBurgundyPhone.java` | marchi reali e denigrazione |
| Farmaci con il nome commerciale | `street-life/Pharmacy` | marchi reali; per noi solo prodotti generici |
| 266 club reali, competizioni UEFA, formule e nomi di un videogioco di calcio, rivalità reale come partita predefinita | `football/*`, `italia-2026-27.tsv` | marchi reali; tifo reale in un gioco sul crimine |
| Ritrasmissione di due radio reali | `media/UserMusic` | diritti e contenuti non controllati |
| Carcere e caserma con i nomi di istituti reali, stendardi istituzionali | `public-order/NapoliPrison`, `world/NapoliPublicBuildings` | istituzioni reali in contesti di gioco: da noi nomi inventati |
| Attività commerciali con nomi che potrebbero essere reali | `world/NapoliCentro` | nessuna attività reale in contesti criminali (e meglio nessuna inventata "dal 19xx") |

### 8.2 Crimine, armi, droga

| Elemento | Dove | Perché no |
|---|---|---|
| Mercato di 22 droghe reali con vie di assunzione animate (anche l'iniezione), allucinazioni, consegna con corriere, pagamento in criptovaluta, dentro un'app "Tor" che apre il vero Tor Browser e mostra indirizzi `.onion` dall'aspetto reale | `street-life/VicoliMarket`, `VicoliItems`, `VicoliEffects`, `VicoliDelivery`, mixin `Vicoli*`, `phone/OnionBrowser` | istruzioni di fatto, glorificazione, rischio per l'utente, incompatibile con i 14 anni |
| Armeria con pistole, carabina, tirapugni, bomba carta in vendita libera e a basso prezzo | `world/NapoliStreet`, `weapons/*`, `VicoliMarket` | armi come merce; la nostra giustizia è non violenta |
| Colpi in banca e nei negozi con incasso più alto della multa | `public-order/CityHeists` | il crimine conviene: glorificazione |
| Borseggio del giocatore con schermata delle tasche, furto e rapina di veicoli anche della polizia | `public-order/Pickpocket`, `VehicleTheft` | crimine giocabile e premiato |
| Missioni di fazione "riscuoti il pizzo", "furto in bottega", scontri notturni; gradi di un clan nell'HUD; clan legati a quartieri reali | `public-order/NapoliFactions`, `world/NapoliStreet`, `interface/HudClient` | il pizzo da noi è solo una minaccia da denunciare; nessun quartiere reale associato a un clan |
| Controllo "antidroga" con esito positivo | `public-order/PoliceInspection` | presuppone il consumo di droga |
| Pizzaioli armati di manganello che difendono il giocatore nelle missioni dei clan | `food` (reputazione da pizzaiolo) | mestiere onesto abbinato al crimine |
| Residenti feriti che estraggono il coltello | `public-order/CityResidentSafety` | violenza tra civili |
| Accuse notturne di violenza sessuale come evento casuale | `public-order/CityPublicOrder` | tema gravissimo banalizzato, inadatto ai 14 anni |
| Residenti uccisi che "tornano il giorno dopo" | `public-order/CityResidentSafety`, censimento | banalizza la morte e offende le vittime |
| Gioco delle tre campanelle, pacchetti di carte casuali comprati con crediti | `world/NapoliStreet`, `football/UltimateTeam` | azzardo e meccaniche da loot box |

### 8.3 Stereotipi, volgarità, genere

- **Stereotipi su Napoli**: parcheggiatore abusivo, scugnizzo ladro, tre ragazzi sul motorino senza casco presentati come folklore, chi porta il casco deriso, la mamma che lancia la ciabatta, la cantante col maculato, canzoni "neomelodiche" casuali. Gli equivalenti siciliani da evitare: coppola e lupara, il "mafioso simpatico", cannoli e pistola, il boss bonario, il paese omertoso per natura.
- **Genere**: corteggiamento con un indicatore di "passione"; argomenti delle chiacchiere scelti dal genere; il disturbatore che urla un insulto; coppie solo uomo-donna; il letto "delle donne"; la madre che cucina e il padre che guarda la partita.
- **Corpo e alcol**: il giocatore che ingrassa e rallenta mangiando; dodici alcolici in vendita con "ubriachezza comica" che dà fortuna.
- **Volgarità**: le lamentele del clacson con parolacce; l'acqua da bagno di un'influencer.

### 8.4 Religione e folklore

- Le anime dei defunti (una devozione reale) usate come presenza che spaventa e indebolisce; il Gigante horror con Oscurità e urla; uccidere una figura del folklore che "fa arrabbiare".
- Una battuta sulla Madonna che inforna la pizza; un murale-santuario a un calciatore con candele; statuine del presepe fatte con teste di giocatore.
- Da noi le processioni restano astratte e rispettose, nessun effetto "horror" sul sacro, il folklore è racconto (NC-37, NC-38).

### 8.5 Funzioni rischiose per l'utente

- Download di audio da indirizzi arbitrari (anche HTTP in chiaro, redirect verso qualunque host).
- Voce dal microfono inoltrata dal server: privacy e tutela dei minori; se mai servisse, meglio una mod dedicata facoltativa.
- Avvio di programmi esterni (Tor Browser) e apertura di cartelle del sistema.
- Canale di controllo remoto dei client per i test e codice di test inclusi nel JAR di rilascio.
- Pubblicazione automatica di una versione a ogni push.
- Clip audio di privati (telefonate e vocali) senza provenienza.

### 8.6 Meccaniche poco utili per noi

- **Barra dell'igiene** con penalità: micro-gestione lontana dai temi della mod (al massimo docce decorative al lido).
- **Batteria del telefono** che si scarica: frustrante; non aggiunge nulla alle nostre app.
- **Capienza delle case ricalcolata a ogni tick** e TV ridipinte ogni secondo: costi senza valore.
- **Metro scavata al volo**: Trapani non ha una metropolitana.
- **Campionato con centinaia di squadre e coppe europee**, carte e "Ultimate Team": fuori tema, marchi reali.
- **Asset**: immagini generate con IA, texture derivate da Mojang, densità miste, modelli a scatole come aspetto finale.

---

## 9. Da verificare

**Sulla lettura del repository.** Nessun file contiene istruzioni rivolte a un'IA o a un assistente. Ci sono solo: prompt per un generatore di immagini in `tools/*-art.md` (documentazione di come sono stati fatti gli asset), frammenti di conversazione con un assistente rimasti in `docs/TELEFONI.md` e `tools/phone-15-reference-art.md`, normali comandi di build per sviluppatori nei documenti. Nulla è stato eseguito. Il clone è in `Game Developing/riferimenti/napulicraft`.

1. **Niente è stato provato in gioco**: comportamenti, numeri e bug vengono dalla lettura del codice al commit `904edad` del 13 dicembre 2026. Il repository cambia ogni giorno (101 commit in 22 giorni): prima di implementare un'idea che dipende da un dettaglio, ricontrollare.
2. **Exploit economico** probabile: il settore "edilizia" delle attività registrate venderebbe a circa 2 € oggetti che l'altro mercato ricompra a centinaia di euro (`economy/CityMarket` contro `CityResourceMarket`); `/napuli shop sector` non controlla i permessi.
3. **Falla delle case** probabile: `/casa affitta` e `/casa mutuo` non sembrano limitati ai 35 immobili in vendita, quindi una casa a prezzo zero diventerebbe del giocatore con un acconto minimo (`homes/CityProperty`, `CityHousingFinance`).
4. **Bug minori** trovati leggendo: `/napuli carabinieri` sbaglia la corrispondenza tra parola e reato (prende la posizione nell'elenco); la segnalazione notturna richiede due condizioni sul tempo che forse non coincidono mai; nel calcio una distanza al quadrato è confrontata con soglie lineari; l'HUD mostra al massimo 3 stelle ma la gravità arriva a 4. Utili solo se un giorno si scrivesse agli autori.
5. **Runtime di animazione a ossa** per i personaggi riggati in Blender su Fabric 26.4 (GeckoLib o alternative): esistenza della versione per 26.4, licenza, prestazioni con centinaia di NPC. Napulicraft non lo usa.
6. **Nomi inventati** da controllare prima dell'uso, perché non esistano già a Trapani: radio di quartiere (NC-83), televisione locale (NC-86), cooperativa del bene confiscato (NC-44), Casa circondariale (NC-79), squadre di rione (NC-91), numero di "Spalla a Spalla" (NC-63).
7. **Fatti locali**: giorno e luogo del mercato settimanale di Trapani (NC-17: trovati, il giovedì in piazzale Ilio dal 1993); le regate internazionali del 2005 nel porto (NC-92); orari e linee urbane per NC-66; fermata a valle della funivia (NC-67).
8. **Folklore e leggende**: le *donni di fora* e la *truvatura* nelle fonti siciliane e trapanesi (NC-37, NC-38); la leggenda delle colombe di Venere Ericina e quella della falce di Drepanon nelle fonti classiche, con le stesse cautele dell'app Storia.
9. **Lessico** da far confermare ai parlanti trapanesi: *panaru*, *cuoppu*, *u cuntu*, *a vuci*, *astricu*, *mafaradda*, *picciottu di bottega*, *mastru*, i sinonimi per il dialogo libero di NC-24.
10. **Altezza della dimensione** per Erice e il Monte Cofano (già nella Fase 12): condiziona NC-9, NC-21, NC-67.
11. **Licenza**: se un giorno si decidesse di copiare anche una sola funzione da Napulicraft, l'avviso MIT di Demae va incluso; JLayer è LGPL e non va incluso.

---

**Fonti:** repository `Souhail-dev-cpu/napulicraft` clonato il 14 dicembre 2026 (commit `904edad`), con i file e le classi citati nel testo, `LICENSE`, `README.md`, i 18 documenti di `docs/`, gli strumenti di `tools/`, la cronologia git; API pubblica di GitHub del 14 dicembre 2026 (dimensione, licenza, date). Documenti del mod: [README](../../README.md), [ROADMAP.md](../ROADMAP.md), [ARCHITECTURE.md](../ARCHITECTURE.md), [FACTIONS.md](../FACTIONS.md), [NPC_SIMULATION.md](../NPC_SIMULATION.md), [CITY_GENERATION.md](../CITY_GENERATION.md), [PHONE_SYSTEM.md](../PHONE_SYSTEM.md), [EVENTS.md](../EVENTS.md), [CIVIC.md](../CIVIC.md), [JUSTICE.md](../JUSTICE.md), [VEHICLES.md](../VEHICLES.md), [NOTICE](../../NOTICE).
