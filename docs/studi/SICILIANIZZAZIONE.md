# Sicilianizzazione dei testi

**Studio e piano di lavoro** · 14 dicembre 2026 · fase 1: analisi e preparazione · fase 2: patch applicate nella v0.11.0 (vedi «Stato dei lavori» qui sotto).

Il proprietario del progetto chiede una mod «il più siciliana possibile nelle stringhe»: interazioni, comandi, dialoghi e avvisi in siciliano dove si può, con la possibilità di vedere o espandere l'italiano, e in alcuni casi l'italiano affiancato. Questo documento raccoglie l'inventario dei testi, come il gioco gestisce oggi la lingua `scn_it`, gli strumenti di Minecraft 26.4 e di Fabric API verificati con `javap`, la soluzione scelta, le regole di ortografia e il piano delle patch.

> **Da rivedere con parlanti trapanesi.** Tutto il siciliano scritto per questo lavoro (le voci dell'interfaccia, i messaggi nuovi, la normalizzazione dei dialoghi) è scritto per il gioco e va rivisto da chi parla il trapanese. Vale come per le battute marcate `da_verificare`: finché un parlante non le ha lette, sono una proposta.

Le traduzioni sono state preparate nella cartella di lavoro `C:\Users\nmjuk\Desktop\Game Developing\staging-sicilianu\` (vedi la sezione 9).

## Stato dei lavori (fase 2, v0.11.0)

- **Applicato**: i 17 frammenti `scn_it.json` (941 voci: 913 chiavi esistenti più 28 chiavi nuove), le 31 chiavi nuove in italiano e inglese, `ModLang`, `PhoneService.notify` con le 29 chiamate del telefono di tipo B e C, la configurazione `sicilian`, `Talianu` (chat, pulsanti, app, tooltip degli oggetti, tasto I, pastiglia «IT», italiano di riserva per i menu di Minecraft), gli alias dei comandi (`CommandAliases`), la scelta del ruolo con l'italiano affiancato, il passo della lingua dell'autotest, i test `ModLangTest`, `LangFragmentsTest` e `CommandAliasesTest`, la normalizzazione di 27 battute, le rifiniture P3 (destinazioni del taxi, «Profilo azzerato.», `Spoken`, intestazione del dialogo e argomenti degli incarichi della giustizia nella lingua di ogni giocatore).
- **Diverso dal piano**: la bacheca investigativa ha l'italiano solo al passaggio del mouse, senza la pastiglia «IT» (le schede e le righe hanno altezze fisse, l'italiano sotto non ci starebbe); il tasto I e la pastiglia valgono per il telefono.
- **Testi italiani cambiati dopo l'analisi** (v0.10.0, 18:07): tradotti di nuovo `mission.messaggio_provincia.stage1`, `news.province.inquiry`, `case.lead.partner.*` (4), `case.lead.estraneo.registro`, `case.network.published`, `case.network.wrong_police`, `case.network.wrong_press`. Le loro versioni inglesi non sono state aggiornate insieme all'italiano: da rivedere a parte.
- **Piccole correzioni nei testi siciliani del codice**: «ô referenti» (pizzino), «ô to' capu» (voce dal finestrino), «un fa nenti» (messaggio della mamma, era «unni fa nenti»), «a cità» (numero sconosciuto).

---

## 1. Inventario dei testi visibili al giocatore

### 1.1 Chiavi di traduzione

994 chiavi in italiano, divise in 17 feature (`src/features/<feature>/main/lang/it_it.json`); `en_us` ha le stesse 994. Il siciliano oggi ne copre **60** (6%).

| Feature | Chiavi it | scn oggi | scn preparate | uguali all'it | restano in it |
|---|---:|---:|---:|---:|---:|
| civic | 68 | 0 | 64 | 3 | 4 |
| core | 4 | 2 | 3 | 0 | 1 |
| dialogue | 12 | 9 | 11 | 0 | 1 |
| economy | 17 | 0 | 17 | 1 | 0 |
| events | 26 | 0 | 19 | 0 | 7 |
| factions | 113 | 13 | 110 | 5 | 3 |
| food | 21 | 0 | 21 | 3 | 0 |
| investigation | 95 | 3 | 95 | 5 | 0 |
| justice | 110 | 8 | 74 | 4 | 36 |
| memoria | 8 | 1 | 4 | 1 | 4 |
| missions | 33 | 0 | 33 | 0 | 0 |
| phone | 54 | 10 | 54 | 5 | 0 |
| racket | 54 | 5 | 53 | 0 | 1 |
| realestate | 45 | 6 | 45 | 1 | 0 |
| residents | 75 | 0 | 74 | 5 | 1 |
| vehicles | 52 | 3 | 50 | 8 | 2 |
| world | 207 | 0 | 186 | 23 | 21 |
| **Totale** | **994** | **60** | **913** | **65** | **81** |

«Uguali all'it»: parole che in siciliano sono le stesse (*bar*, *Barista*, *Taxi*, *Mamma (%s)*, *Antiracket*...), messe comunque nel file siciliano per dire che sono state controllate. Le 81 voci che restano in italiano hanno un motivo scritto accanto (sezione 6).

Per tipo (classificate dal prefisso della chiave), le 994 chiavi sono: messaggi in chat, avvisi e risposte dei comandi 353; voci di schermate, app, HUD e opzioni di dialogo 176; tipi di negozi, edifici, aree e monumenti 169; mestieri, caratteri e attività dei cittadini 64; organizzazioni, gradi, gruppi, zone e reti 58; titoli e fasi degli incarichi 51; notizie della Gazzetta 47; oggetti ed entità 34; voci del registro dei movimenti 29; reati 9; tasti 4.

### 1.2 Battute dei cittadini

- **321 battute** in 60 file `data/trapani_mafia/dialogue/*.json` (dialogue, civic, economy, events, investigation, justice, missions, racket, realestate), **97 argomenti**, 8 scambi tra NPC. Il README dice ancora 290: è il numero della v0.5.0.
- Tutte hanno `scn`, `it` ed `en` (lo controlla `DialogueDataTest`, insieme ai segnaposto `{name}`, `{player}`, `{street}`...).
- Certezza: 52 `comune`, 269 `da_verificare`.
- Ortografia non del tutto uniforme: 20 contratti con l'apostrofo (*d'a*, *d'u*, *d'i*) accanto a quelli con il circonflesso (*dâ*, *dû*), 8 *pi'*, *città*/*citati* accanto a *cità*, un *Grazii*, un *Grazie*, un *to* senza apostrofo. Le battute sono già siciliane: qui serve solo la normalizzazione facoltativa di 27 righe (sezione 8, P3).

### 1.3 Testi scritti nel codice Java

Esclusi test, autotest, log e nomi propri.

**Messaggi del telefono**: 47 chiamate a `PhoneService.message(...)` (elenco completo in `staging-sicilianu/testi_java/messaggi_telefono.json`).

| Tipo | Chiamate | Oggi | Problema |
|---|---:|---|---|
| A. Voce siciliana con sottotitolo italiano (famiglia, capi delle organizzazioni, numero sconosciuto, chi riceve una consegna) | 18 | testo siciliano + sottotitolo italiano scritti nel codice | nessuno: sono già bilingui |
| B. Chiave tradotta sul server con `getString()` (associazione antiracket, Comune, Procura, comitato, Calendario, avvocato, Trinacria Mobile) | 13 | il server traduce nella lingua di chi gioca in giocatore singolo, in inglese su un server dedicato | in siciliano il giocatore non avrebbe modo di vedere l'italiano |
| C. Italiano scritto nel codice (Maresciallo Lo Cascio, Gazzetta della Falce, Procura, Banca del Mediterraneo, Agenzia Drepanon) | 16 | uguale per tutte le lingue | né siciliano né inglese |

**Altri testi** (elenco in `staging-sicilianu/testi_java/altri_testi.json`):
- pizzini e lettere sigillate: 4 testi, già siciliani con il sottotitolo; la lettura in chat (`PizzinoItem.use`) mostra già siciliano e italiano uno sotto l'altro;
- la voce dal finestrino della macchina (`ProvinceMessage.deliver`): siciliano più riga italiana;
- battute nel codice: «Salutamu!» (`CittadinoEntity`), il saluto di riserva (`Conversation`), i segnaposto di riserva di `Spoken` (*'a me strata*, *'u travagghiu*, *Totò*, *picciottu*);
- cartelli nel mondo: le cinque fasi del bene confiscato (`CivicFeature.signText`), la vetrofania «NEGOZIO LIBERO» (`Committee`), i tre slogan degli adesivi (`Stickers`), la palina «FERMATA AUTOBUS» (`CityChunkBuilder`), più insegne e targhe dai dati OSM;
- schermate: «TRAPANI MAFIA», la testata «Gazzetta della Falce», l'operatore «Trinacria», le sigle delle icone (SMS, Rub, €, Map, GF, Com, Fas, Sto, Casa, Taxi);
- 4 destinazioni generiche del taxi (Stazione ferroviaria, Stazione marittima, Ospedale, Municipio), più 6 nomi propri;
- per operatori: «Profilo azzerato.» e le tre righe di `/trapani performance`;
- nomi propri: residenti, santi, capi inventati, comuni della provincia, nomi in codice delle operazioni, associazioni inventate.

### 1.4 Schermate, app e HUD

| Superficie | Da dove vengono i testi |
|---|---|
| Telefono (`PhoneScreen`) e app: Messaggi, Contatti, Portafoglio, Mappa, Notizie (`BuiltinApps`), Missioni, Indagine, Fascicolo, Immobiliare, Taxi, Comune, Memoria, Storia | chiavi tradotte nel client; corpo dei messaggi già tradotto dal server (testo + sottotitolo); schede di Memoria e Storia da `memoria/vittime.json` e `storia.json` (it/en) |
| Scrittura e chiamata (`ComposeScreen`, `CallScreen`) | chiavi; la risposta al telefono è una battuta con sottotitolo |
| Dialogo (`DialogueScreen`) | battuta nella lingua dei dialoghi + sottotitolo; opzioni come `Component` tradotti nel client; mestiere tradotto sul server |
| Scelta del ruolo (`RoleChoiceScreen`) | chiavi |
| Bacheca investigativa (`BoardScreen`) | chiavi, nomi dei sospettati |
| Centrale, udienza, sentenza (`JusticeScreen`) | chiavi passate dal server come `Component` |
| HUD: luogo (`LocationHud`), contanti, ricercato, freccia dell'incarico | chiavi |
| Fumetti sopra i cittadini (`CittadinoRenderer`) | battuta + sottotitolo scelto dal client |
| Titoli dei finali (`RacketService`) | chiavi in titolo e sottotitolo |

### 1.5 La Gazzetta della Falce

47 chiavi di notizia: 18 notizie normali (`phone`), 18 speciali per eventi, meteo e vita civile (`events`, `civic`), 11 «Dalla provincia» (`factions`), queste ultime con i nomi dei gruppi come argomenti («chiave|argomento|=testo»).

### 1.6 Comandi

Un solo albero `/trapani` con 26 sottocomandi di primo livello: 16 per tutti (`entra`, `esci`, `info`, `mappa`, `vai`, `npc`, `economia`, `telefono`, `fazione`, `ruolo`, `missioni`, `giustizia`, `indagine`, `famiglia`, `casa`, `provincia`) e 10 per operatori (`audit`, `performance`, `dialoghi`, `reload`, `veicolo`, `evento`, `adesivi`, `denuncia`, `confisca`, `meteo`); di secondo livello `vai via|piazza|quartiere|<monumento>`, `npc inspect`, `economia preleva|versa|dai` e quelli per operatori. Le risposte dei comandi sono chiavi di traduzione.

---

## 2. Come il gioco gestisce oggi la lingua `scn_it`

- **È nel menu delle lingue.** La dichiara `src/features/core/main/resources/pack.mcmeta` (`"scn_it": {"name": "Sicilianu (sperimintali)", "region": "Trapani"}`); Minecraft mostra nome e regione. L'autotest lo controlla al primo passo (`TrapaniMafiaClient`).
- **Come la build unisce i file.** Il task `mergeLang` di `build.gradle` legge i frammenti `src/features/*/main/lang/<lingua>.json`, li unisce per lingua (una chiave duplicata fa fallire la build) e scrive `build/generated/lang/assets/trapani_mafia/lang/<lingua>.json`. Per il siciliano parte da **tutte** le chiavi italiane e ci sovrappone i frammenti siciliani; una chiave siciliana senza l'italiano fa fallire la build.
- **Chiavi della mod non tradotte**: compaiono in italiano, mai in inglese (lo decide la build).
- **Testi di Minecraft stesso**: compaiono **in inglese**. `LanguageManager.onResourceManagerReload` carica sempre `["en_us", lingua scelta]` (verificato con `javap -c`), e Minecraft non ha un `scn_it` suo: menu, opzioni, oggetti e blocchi del gioco restano in inglese per chi sceglie il siciliano.
- **Testi composti sul server.** `Component.translatable(...).getString()` usa `Language.getInstance()`: in giocatore singolo è la lingua del client (client e server integrato condividono la stessa istanza), su un server dedicato è l'inglese (Fabric carica sul server solo `en_us`). Il limite è già scritto in `docs/MULTIPLAYER.md`. Riguarda i messaggi del telefono (salvati come testo), il mestiere nell'intestazione del dialogo e alcuni nomi di luogo.
- **Battute**: la lingua principale la decide il server (`dialogue.language`, oggi `scn`); il sottotitolo lo sceglie il client (inglese se la lingua comincia per `en`, altrimenti italiano).
- **Telefono**: ogni messaggio ha testo e sottotitolo; l'app Messaggi mostra il sottotitolo in corsivo sotto il testo, tranne a chi gioca in inglese.
- **Autotest**: il passo della lingua sceglie `scn_it`, controlla che «Messaggi» diventi «Missaggi» e che «Notizie» resti «Notizie» (voce non tradotta). Il secondo controllo va cambiato quando «Notizie» diventa «Nutizzi» (sezione 8).

---

## 3. Strumenti di Minecraft 26.4 e Fabric API (verificati con `javap`)

Verificati sui jar `minecraft-common-deobf-26.4.jar`, `minecraft-clientonly-deobf-26.4.jar` (`~/.gradle/caches/fabric-loom/minecraftMaven`), sui moduli di Fabric API 0.169.4+26.4 e su Brigadier 1.3.11 nella cache di Gradle. Non servono mixin (il progetto non ne usa).

| Bisogno | API (firma esatta) |
|---|---|
| Testo al passaggio del mouse in chat | `record HoverEvent.ShowText(Component value)`; `Style.withHoverEvent(HoverEvent)`, `Style.getHoverEvent()` |
| Leggere e rifare un messaggio | `Component.getContents()`, `getSiblings()`, `getStyle()`, `copy()`, `plainCopy()`; `TranslatableContents.getKey()`, `getArgs()`, `getFallback()` |
| Testo con modello dato | `Component.translatableWithFallback(String key, String fallback, Object... args)` |
| Modificare i messaggi ricevuti dal client | Fabric `ClientReceiveMessageEvents.MODIFY_GAME`: `Component modifyReceivedGameMessage(Component message, boolean overlay)`; esistono anche `MODIFY_TITLE`, `MODIFY_SUBTITLE`, `ALLOW_GAME` |
| Lingua scelta dal client | `Minecraft.getLanguageManager().getSelected()` |
| Lingua del giocatore vista dal server | `ServerPlayer.clientInformation().language()` (record `ClientInformation`) |
| Tabelle di lingua | `Language.getInstance()`, `Language.inject(Language)`, `getOrDefault(String)`, `has(String)`, `static loadFromJson(InputStream, BiConsumer<String,String>)`; `I18n.get` usa `Language.getInstance()` (in 26.4 non ha più un campo suo) |
| Caricare più lingue in pila | `ClientLanguage.loadFrom(ResourceManager, List<String>, boolean)`: unisce `lang/<codice>.json` di tutti i namespace nell'ordine dato; lancia `EmptyTranslationsException` se un codice non ha nessun file |
| Agire dopo il caricamento delle lingue | `ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(Identifier, PreparableReloadListener)` e `addListenerOrdering(Identifier, Identifier)` con `ResourceReloaderKeys.Client.LANGUAGES`; `ResourceManagerReloadListener.onResourceManagerReload(ResourceManager)` |
| Dopo un cambio di lingua | il callback di Minecraft chiama solo `ClientPacketListener.updateSearchTrees()` (pubblico) |
| Tasto | `KeyMappingHelper.registerKeyMapping(KeyMapping[, KeyMappingContext])`, `KeyMappingContext.IN_GAME / IN_SCREEN / ALL`; `KeyMapping.matches(KeyEvent)`, `consumeClick()`; costruttore `KeyMapping(String, int, KeyMapping.Category)`; `InputConstants.KEY_I = 12` (in 26.4 i codici dei tasti seguono la numerazione USB: B = 5, H = 11, I = 12, Y = 28) |
| Suggerimento sui pulsanti | `Button.builder(...).tooltip(Component)` o `.tooltip(Tooltip)`; `AbstractWidget.setTooltip(Tooltip)`; `Tooltip.create(Component)` |
| Suggerimento su testo disegnato | `GuiGraphicsExtractor.setTooltipForNextFrame(Font, Component, int, int)`, `setComponentTooltipForNextFrame(Font, List<Component>, int, int)`, `mouseX()`, `mouseY()` |
| Riga in più nel tooltip degli oggetti | Fabric `ItemTooltipCallback.EVENT`: `getTooltip(ItemStack, Item.TooltipContext, TooltipFlag, List<Component>)` |
| Alias dei comandi | Brigadier: `ArgumentBuilder.getArguments()`, `then(CommandNode)`, `requires(...)`, `executes(...)`; `CommandNode.getChildren()`, `getChild(String)`, `addChild(CommandNode)`, `getRequirement()`, `getCommand()` |
| Comandi solo client (non servono) | Fabric `ClientCommandRegistrationCallback`, `ClientCommands.literal/argument` |

---

## 4. La soluzione

### 4.1 Tre livelli

1. **Voci siciliane in tutte le lingue.** Chi in città parla siciliano lo parla con chiunque, con il sottotitolo: cittadini, famiglia, capi delle organizzazioni, numero sconosciuto, tassista, venditori, la voce dal finestrino. Esiste già e non cambia (321 battute, 18 messaggi del telefono di tipo A, pizzini e lettere).
2. **La lingua del gioco «Sicilianu» (`scn_it`).** Chi la sceglie vede in siciliano tutta l'interfaccia della mod: menu, pulsanti, app, HUD, avvisi in chat, risposte dei comandi, nomi degli oggetti, titoli e testi degli incarichi, notizie della Gazzetta, messaggi di istituzioni e aziende. Sono 913 voci esistenti più le chiavi nuove: 31 (26 necessarie, 5 facoltative), 28 delle quali con il siciliano. In italiano e in inglese non cambia niente.
3. **L'italiano dentro «Sicilianu».** 81 voci restano italiane anche in siciliano, per un motivo scritto (sezione 6): la Memoria, gli atti giudiziari, gli avvisi su età e modalità scuola, i nomi propri, la diagnostica per operatori, i sottotitoli.

Una sola regola per i testi giudiziari: **le persone e il gioco parlano siciliano, i documenti ufficiali restano in italiano**. Il giudice legge il dispositivo in italiano, i reati sono scritti come nel verbale, gli esiti nel casellario sono quelli del casellario; il giocatore, l'avvocato, l'agente, il maresciallo e il narratore parlano siciliano. In un'aula di Trapani succede proprio così.

### 4.2 Dove si vede l'italiano

Tutto questo vale **solo con la lingua «Sicilianu»**: in italiano e in inglese le schermate restano come oggi.

| Come | Dove | Note |
|---|---|---|
| **Al passaggio del mouse** | messaggi della mod in chat (aprendo la chat con T) | il client aggiunge a ogni testo della mod tradotto in siciliano un `HoverEvent.ShowText` con l'italiano («N talianu: ...»), senza toccare i messaggi che hanno già un hover (per esempio il link di OpenStreetMap) |
| | pulsanti delle schermate della mod (dialogo, scelta del ruolo, centrale e tribunale, bacheca, chiamata, scrittura) | `tooltip` del pulsante con l'etichetta italiana |
| | voci disegnate nelle app del telefono e sulla bacheca, nomi delle app sotto le icone | suggerimento quando il mouse è sopra la riga |
| | tooltip degli oggetti della mod | una riga grigia in più: «N talianu: Busiate al pesto trapanese» |
| **Espandibile** | app del telefono (Notizie, Missioni, Indagine, Immobiliare, Taxi, Comune) | una pastiglia «IT» nella barra di stato del telefono, oppure il tasto **I** («Talianu allatu ô sicilianu», rimappabile; come B e H, già usati dalla mod, in 26.4 Minecraft lo usa solo insieme a F3, per `key.debug.copyRecreateCommand`): sotto ogni riga siciliana compare l'italiano in grigio corsivo; di nuovo per nasconderlo. Stato iniziale dalla configurazione (`sicilian.italianBeside`, falso) |
| **Affiancato sempre** | fumetti sopra i cittadini, schermata di dialogo, risposta al telefono, messaggi del telefono, pizzini e lettere, frase del tassista | esiste già (battuta + sottotitolo); in più i messaggi del telefono di tipo B e C avranno l'italiano sotto il siciliano |
| | scelta del ruolo | descrizione del ruolo e avviso «Urganizzazzioni, capi e fatti sunnu nvintati e satìrici. A Sicilia unn'è a mafia.» con l'italiano sotto: è la scelta più importante e l'avviso deve essere capito da tutti |
| **Solo siciliano** | HUD (luogo, contanti, ricercato, freccia), messaggi sopra la barra degli oggetti, titoli dei finali | durano pochi secondi e non si possono indicare col mouse; sono parole brevi e ripetute. Chi vuole l'italiano lo trova nella stessa notizia in chat o nell'app |

### 4.3 I pezzi da scrivere in fase 2

**`ModLang`** (`core/main`, server e client): legge dal classpath le tabelle unite dalla build (`/assets/trapani_mafia/lang/{it_it,en_us,scn_it}.json`) e traduce un `Component` della mod in una lingua scelta, anche gli argomenti annidati; formatta `%s`, `%1$s`, `%%` come Minecraft. Con `ModLang.code(ServerPlayer)` il server sa in che lingua scrive a ciascun giocatore (`it_it`, `scn_it`, altrimenti `en_us`). Serve a due cose: comporre i messaggi del telefono nella lingua di chi li legge, anche su un server dedicato, e dare al client l'italiano di qualunque chiave della mod. Ha un test JUnit senza avvio di Minecraft.

**`PhoneService.notify(ServerPlayer, Component mittente, String filo, Component testo)`** (`phone/main`): risolve mittente e testo nella lingua del destinatario; se è il siciliano e l'italiano è diverso, mette l'italiano nel sottotitolo. Le 13 chiamate di tipo B e le 16 di tipo C passano da qui (le C diventano le chiavi nuove `trapani_mafia.sms.*`). `message(...)` resta per il tipo A e per i messaggi tra giocatori.

**`Talianu`** (`core/client`):
- `active()`: la lingua scelta è `scn_it`;
- `italian(Component)` e `differs(Component)` tramite `ModLang`;
- `text(...)` e `wrap(...)`: disegnano come oggi e in più mostrano il suggerimento italiano sotto il mouse; `wrap` aggiunge le righe italiane quando la vista affiancata è accesa;
- la pastiglia «IT», il tasto **I** e lo stato della vista affiancata;
- la decorazione dei messaggi in chat (`ClientReceiveMessageEvents.MODIFY_GAME`, solo per `overlay == false`): decora il primo testo della mod che incontra e non scende nei suoi argomenti, così il suggerimento mostra la frase intera;
- la riga italiana nei tooltip degli oggetti (`ItemTooltipCallback`);
- facoltativo, la **lingua di riserva**: un ascoltatore ordinato dopo `ResourceReloaderKeys.Client.LANGUAGES` che, se la lingua è `scn_it`, ricarica la pila `["en_us", "it_it", "scn_it"]` con `ClientLanguage.loadFrom`, la inietta con `Language.inject` e chiama `updateSearchTrees()`. Così i menu di Minecraft compaiono in italiano invece che in inglese. In caso di errore resta la pila di Minecraft. Si spegne con `sicilian.italianFallback = false`.

**Configurazione** (`TrapaniConfig`): nuova sezione `"sicilian": { "italianBeside": false, "italianOnHover": true, "italianFallback": true }`, letta all'avvio come le altre (il tasto e la pastiglia cambiano la vista solo per la sessione).

**Alias dei comandi** (`TrapaniCommands.init`, dopo tutti i contributi): per ogni alias si costruisce un nodo con lo stesso `requires(...)` e lo stesso `executes(...)` del nodo italiano e gli **stessi figli** (condivisi, non copiati); per il secondo livello si aggiunge l'alias al nodo italiano con `addChild`. Si passa il predicato originale, quindi niente lambda nuove in `requires()` (in 26.4 farebbero fallire il caricamento del mondo, vedi `docs/ARCHITECTURE.md`).

### 4.4 Alias siciliani dei comandi

I comandi italiani restano tutti; gli alias valgono in ogni lingua. Solo lettere ASCII minuscole. Elenco in `staging-sicilianu/comandi/alias.json`.

| Italiano | Siciliano | | Italiano | Siciliano |
|---|---|---|---|---|
| `entra` | `trasi` | | `ruolo` | `ruolu` |
| `esci` | `nesci` | | `missioni` | `ncarichi` |
| `info` | `unni` | | `giustizia` | `giustizzia` |
| `npc` · `npc inspect` | `genti` · `genti talia` | | `indagine` | `ndagini` |
| `economia` · `preleva` · `versa` | `sordi` · `pigghia` · `metti` | | `famiglia` | `famigghia` |
| `telefono` | `telefunu` | | `provincia` | `pruvincia` |
| `fazione` | `fazzioni` | | `vai via` · `piazza` · `quartiere` | `vai strata` · `chiazza` · `quarteri` |

`mappa`, `vai` e `casa` sono già siciliani. I comandi per operatori restano solo in italiano. L'aiuto in siciliano (`trapani_mafia.command.help`) e i messaggi che citano un comando usano gli alias: «Un si a Trapani. Scrivi /trapani trasi.»

### 4.5 La Gazzetta della Falce in siciliano

Le notizie si traducono come il resto dell'interfaccia: la testata resta «Gazzetta della Falce» (nome proprio). Le citazioni dentro le notizie restano nella lingua in cui sono state dette: le dichiarazioni alla stampa di sindaco, procuratore, questore, direttore del giornale, parroco e associazioni restano in italiano («Denunciare protegge tutti.»), le voci della strada passano al siciliano («Ccà un paga nuddu.»). I nomi delle quattro organizzazioni e dei sette gruppi della provincia, che in inglese sono già tradotti, diventano siciliani (*A Fratillanza dâ Coppula Storta*, *I Signuri dâ Busta*, *i Patruna dû Ventu*...); i nomi in codice delle operazioni («Zagara», «Maestrale»...) restano come li sceglie la DDA.

---

## 5. Regole di ortografia

Varietà di riferimento: il siciliano occidentale di Trapani, vicino al palermitano. La base è l'ortografia già usata nel progetto (titolo, motto, battute più recenti), che segue in buona parte le proposte della Cademia Siciliana per i contratti; dove i testi esistenti erano incoerenti si è scelta la forma più frequente nei testi recenti. **Regole da far confermare a un parlante trapanese.**

1. **Negazione** *un* (non *nun*), davanti a vocale *unn'*: *un c'è*, *un sacciu*, *unn'è cosa*. *Nun* solo nei proverbi tradizionali.
2. **Articoli** *u*, *a*, *i*, *l'* senza apostrofo: *u telefunu*, *a littra*, *i famigghi*, *l'adesivi*.
3. **Preposizioni articolate** con il circonflesso: *ô* (al), *â* (alla), *ê* (ai, alle), *dû* (del), *dâ* (della), *dî* (dei, delle), *nnô* (nel), *nnâ* (nella), *cû* (col), *câ* (con la), *pâ* (per la), *pî* (per i). Al posto di *pû*, incerto, si scrive *pi u*. Mai *d'a*, *d'u*, *d'i*.
4. **«In»** davanti a una via o a un luogo: *nna* (*nna Via Fardella*, *nna %s*); *a* davanti alle città (*a Trapani*).
5. **Vocali finali** *-u*, *-a*, *-i*: *telefunu*, *littra*, *casi*, *cummircianti*, *referenti*. Le *e* e le *o* atone diventano *i* e *u* (*dumani*, *picciottu*).
6. **Consonanti tipiche**: *dd* da *ll* (*chiddu*, *beddu*, *casteddu*), *gghi* da *gli* (*famigghia*, *pigghiari*), *nn* da *nd* (*quannu*, *munnu*, *mannatu*), *zz* (*giustizzia*, *pulizzìa*, *operazzioni*), *j* iniziale (*jornu*, *jucaturi*, *jochi di focu*).
7. **Possessivi**: *me* (mio, mia) senza apostrofo, *to'* e *so'* con l'apostrofo: *me matri*, *a to' casa*.
8. **Accenti**: sempre sulle parole tronche (*cità*, *pirchì*, *accussì*, *talè*); sulle sdrucciole dove aiutano a leggere (*dumìnica*, *lìbbiru*, *nùmmaru*, *ndàggini*, *fascìculu*, *mèdicu*); niente accento sugli infiniti (*vidiri*, *grapiri*), come nei testi esistenti.
9. **Registro**: il *tu* dell'interfaccia italiana resta *tu*; il *Lei* diventa la terza persona con *vossìa* dove serve (*Vitti quarchi cosa di stranu, vossìa?*, *Un dicissi nenti*).
10. **Verbi**: il passato remoto per le azioni concluse (*Accattasti a casa*, *Lassasti Trapani*), il presente per il futuro (*U telefunu sona prestu*), *aviri a* per il dovere (*un havi a ristari sulu*).
11. **Termini tecnici e giuridici**: si adattano solo quando restano riconoscibili (*sequestru*, *cunfisca*, *dinunzia*, *sintenza*, *udienza*, *mannatu*, *bannu*); restano in italiano le sigle e le denominazioni ufficiali (DDA di Palermo, Procura, Carabinieri, Polizia Postale, Capitaneria, Casa Circondariale, Palazzo di Giustizia) e le misure con un significato preciso (*oblazione*, *pena sospesa*, *lavori di pubblica utilità*, *obbligo di firma*, *casellario*, *collaboratore di giustizia*).
12. **Nomi propri**: vie, piazze, monumenti, chiese, istituzioni e insegne restano come nei dati e sulle targhe; i nomi inventati delle organizzazioni e dei gruppi si traducono (sono già tradotti in inglese).
13. **Comandi**: solo ASCII, quindi senza accenti (*ndagini*, *talia*).
14. **Lunghezza**: le voci restano corte come l'italiano dove lo spazio è poco (icone del telefono, pulsanti, HUD); le poche più lunghe sono in chat.

**Voci siciliane esistenti riviste** (5 su 60): *Forzi dill'ordini* → *Forzi di l'ordini*; *Mprinditùri* → *Mprinnituri* (regola 6); *Bacheca di l'ndàggini* → *Bacheca dî ndàggini* (regola 3); *nni to matri* → *nni to' matri* (regola 7); *Vi cunsegnu sta littra... n'organizzazioni* → *Vi cunsignu sta littra... n'urganizzazzioni* (regola 5). «Missaggi», controllato dall'autotest, resta uguale.

### Glossario essenziale

| Italiano | Siciliano | Certezza |
|---|---|---|
| città · strada · piazza · quartiere | cità · strata · chiazza · quarteri | certo |
| negozio · bottega | putìa | certo |
| lavoro · soldi · contanti | travagghiu · sordi · cuntanti | certo |
| comprare · vendere · prendere | accattari · vinniri · pigghiari | certo |
| aprire · spento · acceso · nascondere | grapiri · astutatu · addumatu · ammucciari | certo |
| guarda! · andiamo! | talìa (talè) · amunì | certo |
| pettegolo · pauroso · iracondo | curtigghiaru · scantulinu · nirbusu | certo |
| prete · pescatore · fornaio | parrinu · piscaturi · furnaru | certo |
| semaforo · fuochi d'artificio · mezzogiorno | sumàfaru · jochi di focu · menzijornu | certo |
| incarico · indagine · mandato | ncaricu · ndàggini · mannatu | da verificare |
| motocarro · utilitaria | lapa · machinedda | da verificare (*lapa*, dall'Ape, è l'uso comune) |
| macelleria · pescheria · rosticceria | vucciarìa · piscarìa · rusticcirìa | da verificare per Trapani |
| bando (del Comune) | bannu | da verificare |
| frutteto · spiaggia · parco | jardinu di frutta · praia · villa | da verificare |
| giocatore, giocatori | jucaturi, jucatura | da verificare |

---

## 6. Cosa resta in italiano e perché

81 voci; l'elenco chiave per chiave è nei file `resta_italiano.json` della cartella di lavoro.

| Motivo | Voci | Esempi | Perché |
|---|---:|---|---|
| Atti e formule giuridiche | 34 | nomi dei reati (9), esiti e stati nel casellario (12), dispositivo delle sentenze (5), «L'imputato come si dichiara?», comunicazione della Procura sulla protezione, notifica del sequestro, fase «Sotto sequestro», «Oblazione» (2), titolo «Obbligo di firma», finale «Collaboratore di giustizia» | sono documenti ufficiali, scritti in italiano anche a Trapani: chiarezza e significato giuridico esatto |
| Nomi propri | 17 | monumenti (14), Procura della Repubblica, Tribunale di Trapani, Palazzo di Giustizia | sono i nomi delle targhe e dei dati |
| Memoria | 10 | app Memoria (introduzione, fonti, luoghi), il 21 marzo (annunci, notizie, striscione, avvio del corteo) | testi documentari su vittime reali, con le fonti: devono restare precisi e sobri, senza nessuna coloritura; la Giornata della memoria e dell'impegno ha un nome ufficiale. Il nome dell'app resta «Mimoria», come oggi |
| Operatori | 8 | `/trapani audit` (5 righe), intestazione di `performance`, statistiche di `dialoghi`, ricarica della configurazione | diagnostica tecnica, fuori dal gioco |
| Formati | 8 | «%s, %s», «lat %s, lon %s», «%s – %s: %s (%s)», «%s», «Avv. %s», «dott. %s», «dott.ssa %s» | non c'è niente da tradurre |
| Avvisi | 2 | età consigliata, modalità scuola | sono per genitori e insegnanti: devono essere capiti da tutti senza dubbi |
| Sottotitoli | 2 | frase del tassista (`taxi.driver.where`, `.here`) | sono già la traduzione italiana della frase siciliana |

Restano in italiano anche, fuori dalle chiavi: le schede di Memoria e di Storia (`vittime.json`, `storia.json`, documentarie con le fonti; l'introduzione dell'app Storia in siciliano avverte che le schede sono in italiano), i cartelli nel mondo (sequestro e confisca, vetrofania, adesivi, fermate: un cartello è uguale per tutti i giocatori e in città è in italiano), i messaggi di tipo C della Procura (diventano chiavi ma restano italiani).

---

## 7. Rischi e limiti

- **Revisione linguistica**: tutto il siciliano va riletto da parlanti trapanesi; il README e la ROADMAP lo dicono già per la lingua sperimentale.
- **Autotest**: gira in italiano (`lang:it_it`), quindi i controlli sui testi italiani non cambiano. Cambia solo il passo della lingua (sezione 8). Le chiavi nuove `trapani_mafia.sms.*` hanno in italiano lo stesso testo di oggi, quindi i messaggi che l'autotest legge restano identici.
- **Server dedicato**: con `ModLang` i messaggi del telefono escono nella lingua di ciascun giocatore anche lì; il mestiere nell'intestazione del dialogo resta tradotto dal server (limite già noto, facoltativo da sistemare con `ModLang`).
- **Inglese**: i messaggi siciliani di tipo A hanno solo il sottotitolo italiano, che l'app nasconde a chi gioca in inglese. È così da prima; si potrà dare loro un sottotitolo inglese trasformandoli in chiavi.
- **Lingua di riserva**: reinietta la tabella dopo il caricamento delle lingue; se un'altra mod fa lo stesso, vince l'ultima. Si può spegnere dalla configurazione.
- **Spazio sullo schermo**: le voci sono state tenute corte; da guardare negli screenshot le icone del telefono e i pulsanti a due colonne del dialogo.

---

## 8. Piano delle patch (fase 2, dopo il «via libera»)

Ogni passo compila da solo; alla fine `./gradlew.bat compileJava compileClientJava compileTestJava test`. Mai `runAutotestCity`: lo lancia il proprietario.

**P1 — Traduzioni e controlli**
1. `src/features/<17 feature>/main/lang/scn_it.json`: sostituiti con `staging-sicilianu/lang/<feature>/scn_it.json` (i 60 esistenti ci sono tutti, 5 rivisti); creati quelli che mancano (civic, economy, events, food, missions, residents, world).
2. Chiavi nuove in `it_it.json`, `en_us.json` e `scn_it.json` delle feature core (8), investigation (9), missions (3), racket (2), realestate (3), civic (1); facoltative vehicles (4, destinazioni del taxi) e factions (1, «Profilo azzerato.»). Le chiavi che restano italiane non vanno in `scn_it.json`.
3. `core/client/.../TrapaniMafiaClient.java` (passo della lingua dell'autotest): «Missaggi» resta; il controllo di riserva usa una voce che resta italiana per scelta (`trapani_mafia.memoria.intro`) invece di «Notizie»; nuovo controllo «Nutizzi»; se c'è la lingua di riserva, `gui.done` deve dare «Fatto».
4. Nuovo test `core/test/.../LangFragmentsTest.java`: per ogni feature, le chiavi `scn_it` esistono in `it_it`, i segnaposto sono uguali tra `it_it`, `en_us` e `scn_it`, `it_it` ed `en_us` hanno le stesse chiavi, i file si leggono e non hanno doppioni. Sono gli stessi controlli di `staging-sicilianu/strumenti/verifica.py`, dentro la build.

**P2 — Meccanismi**

5. `core/main/.../core/ModLang.java` + `core/test/.../ModLangTest.java` (formattazione `%s`, `%1$s`, `%%`; risoluzione di chiavi annidate; ricaduta sull'italiano e poi sulla chiave).
6. `phone/main/.../PhoneService.java`: `notify(...)`. Chiamate da cambiare: `Antiracket` (4), `CivicFeature` (2), `Committee` (1), `Stickers` (1), `VolunteerOptions` (1), `NameDayWishes` (1), `JusticeService` (2 di tipo B; quella di tipo A resta), `PhoneFeature` (1), `InvestigationService` (9 di tipo C), `MissionOptions` (1), `MissionsFeature` (2), `ProvinceMessage` (1), `RacketService` (1), `RealEstateService` (2). Mittenti: «Comitato di quartiere», «Numero sconosciuto» e «Procura della Repubblica» diventano chiavi, gli altri restano nomi propri.
7. `core/main/.../TrapaniConfig.java`: sezione `sicilian` (tre interruttori) e `fillMissing`.
8. `core/client/.../client/Talianu.java` (nuovo) e registrazione in `TrapaniMafiaClient`: decorazione della chat, tasto **I** («Talianu allatu ô sicilianu»), riga nei tooltip degli oggetti, lingua di riserva.
9. Schermate:
   - `DialogueScreen`, `RoleChoiceScreen`, `JusticeScreen`, `BoardScreen`, `CallScreen`, `ComposeScreen`: tooltip italiani sui pulsanti;
   - `RoleChoiceScreen`: descrizione e avviso con l'italiano sotto, e riquadro della descrizione che si allarga invece dei 46 pixel fissi di oggi;
   - `PhoneScreen`: pastiglia «IT» nella barra di stato, tasto I, suggerimento sui nomi delle app;
   - `BuiltinApps` e le app delle altre feature (`MissionsClient`, `InvestigationClient`, `JusticeClient`, `RealEstateClient`, `TaxiClient`, `CivicClient`): `g.text`/`wrap` diventano `Talianu.text`/`Talianu.wrap` (circa 130 punti, sostituzione meccanica);
   - `BoardScreen`: italiano al passaggio del mouse su intestazione, schede, elementi e pulsanti (in fase 2 senza pastiglia: righe ad altezza fissa);
   - `ComposeScreen` non intercetta il tasto I, perché lì si scrive.
10. `core/main/.../TrapaniCommands.java`: alias di primo e secondo livello da `staging-sicilianu/comandi/alias.json`.

**P3 — Rifiniture (facoltative)**

11. Dialoghi: normalizzazione ortografica di 27 battute (solo il campo `scn`, elenco esatto in `staging-sicilianu/dialoghi/normalizzazione.json`).
12. `Spoken.java`: *'a me strata* → *a me strata*, *'u travagghiu* → *u travagghiu*; `MissionOptions.java`: *ô referente* → *ô referenti*; `ProvinceMessage.java`: *ô to capu* → *ô to' capu*.
13. `TaxiService.java`: le quattro destinazioni generiche come chiavi (`trapani_mafia.taxi.dest.*`); `FactionsFeature.java`: «Profilo azzerato.» come chiave.
14. `Conversation.send`: mestiere e «Sconosciuto» tradotti con `ModLang` nella lingua del giocatore (sistema il limite del server dedicato).

**Documenti da aggiornare in fase 2**: `README.md` (riga «Lingua Sicilianu»: da 50 voci sperimentali a circa 940 da rivedere, alias nella tabella dei comandi, sezione `sicilian` della configurazione, tasto I in «Come si gioca», 321 battute), `CHANGELOG.md` (una sezione nuova dopo la 0.10.0, che va rilasciata dal codice già verificato), `docs/ARCHITECTURE.md` (le note su lingue e `LanguageManager` in «Note su Minecraft 26.4», `ModLang` e `Talianu` tra le classi del core), `docs/MULTIPLAYER.md` (il limite dei messaggi del telefono è risolto), `docs/PHONE_SYSTEM.md` (sottotitoli e vista affiancata), `docs/TESTING.md` (passo 1 dell'autotest, test nuovi), `docs/ROADMAP.md` (la revisione con i parlanti resta da fare).

---

## 9. La cartella di lavoro `staging-sicilianu`

| Percorso | Contenuto |
|---|---|
| `lang/<feature>/scn_it.json` | il frammento siciliano completo della feature, pronto da copiare in `src/features/<feature>/main/lang/scn_it.json` |
| `lang/<feature>/resta_italiano.json` | le voci lasciate in italiano, ognuna con il motivo (`memoria`, `giuridico`, `avviso`, `nome_proprio`, `operatori`, `sottotitolo`, `formato`) |
| `lang/<feature>/nuove_chiavi.json` | chiavi nuove con italiano, inglese e siciliano (e quelle che restano italiane) |
| `testi_java/messaggi_telefono.json` | le 47 chiamate al telefono con tipo e decisione |
| `testi_java/altri_testi.json` | gli altri testi del codice con la decisione |
| `comandi/alias.json` | alias siciliani dei comandi |
| `dialoghi/normalizzazione.json` | le 27 battute da normalizzare, prima e dopo |
| `strumenti/verifica.py` | controllo: chiavi esistenti, segnaposto uguali, copertura completa, motivi validi, alias ASCII. Si lancia con `python -I verifica.py <cartella del progetto>`; oggi: nessun errore |

Per la revisione dei parlanti bastano i file `scn_it.json` (una riga per voce, chiave e testo) aperti accanto agli `it_it.json` del progetto, e il glossario della sezione 5.

Il codice della v0.10.0 cambiava ancora mentre si scriveva questo studio (per esempio `ProvinceMessage.java` alle 17:54). Prima di applicare le patch va rilanciato `verifica.py`: segnala ogni chiave italiana nuova ancora senza siciliano. I testi del codice vanno cercati per contenuto, non per numero di riga.
