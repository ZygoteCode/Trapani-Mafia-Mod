# Pubblicazione (fase 33)

## Su GitHub

Il repository è pubblico per scelta del proprietario dal 20 dicembre 2026, e la **v0.11.0** è la prima versione pubblicata, il 31 dicembre 2026, con il suo sì: [https://github.com/ZygoteCode/Trapani-Mafia-Mod/releases/tag/v0.11.0](https://github.com/ZygoteCode/Trapani-Mafia-Mod/releases/tag/v0.11.0). Il rilascio contiene un file solo, `trapani-mafia-0.11.0.jar`. Lo stesso giorno, con un altro suo sì, è uscita la **v0.11.1** (Sodium, Iris e gli shader), anche lei con un file solo: [https://github.com/ZygoteCode/Trapani-Mafia-Mod/releases/tag/v0.11.1](https://github.com/ZygoteCode/Trapani-Mafia-Mod/releases/tag/v0.11.1). Il secondo, «Ombre» (18+), non c'è: aspetta una decisione a parte.

Come si fa: i controlli qui sotto, il jar provato come lo ha chi lo scarica (`python tools/gioco.py --rilascio avvia`, [COLLAUDO.md](COLLAUDO.md)), da solo e con Sodium e Iris (`--con`), il commit, `gh release create v<versione> build/libs/trapani-mafia-<versione>.jar --target main`, e poi il file riscaricato e confrontato.

## Su Modrinth e CurseForge

Quello che segue prepara la pubblicazione lì: i testi, le categorie, i file e i controlli. **Caricarla è un passo del proprietario del progetto**, con i suoi account.

## Il file da caricare

- `./gradlew.bat build` produce `build/libs/trapani-mafia-<versione>.jar` (e il `-sources.jar`); le versioni rilasciate sono copiate in `dist/` (fuori dal repository).
- `./gradlew.bat ombreJar` (gira anche con `build`) produce il **secondo file**, `trapani-mafia-ombre-<versione>.jar`: «Trapani Mafia — Ombre», 18+, da pubblicare come progetto a parte con la sua descrizione, oppure da non pubblicare affatto ([OMBRE.md](OMBRE.md)). Il file principale non ne contiene niente: lo controlla `controllaJar`.
- Versione: `mod_version` in `gradle.properties` (oggi 0.11.1).
- Requisiti dichiarati in `fabric.mod.json`: Minecraft `~26.4`, Fabric Loader `>=0.20.1`, Fabric API, Java `>=25`. Lato: client e server (`environment: *`).
- Licenza: `MIT AND ODbL-1.0` (codice e asset MIT; il database della città derivato da OpenStreetMap sotto ODbL, con le attribuzioni in `NOTICE`).

## Testo della pagina (italiano)

**Trapani Mafia Mod** — la Trapani vera in Minecraft: le strade, i palazzi alla loro altezza, il mare, le saline e Erice dai dati aperti; tremilaseicento cittadini con nomi, case, lavori e abitudini; il siciliano come lingua, con l'italiano a portata di mouse. Le organizzazioni sono inventate e satiriche, i capi caricature; il gioco racconta soprattutto chi le combatte: le indagini, i processi, i beni confiscati restituiti alla città, le associazioni antiracket, la Memoria delle vittime innocenti con le fonti. Niente violenza glorificata, niente nomi reali di boss o di clan.

## Page text (English)

**Trapani Mafia Mod** — the real Trapani in Minecraft: its streets, buildings at their true heights, the sea, the salt pans and Erice, from open data; three thousand six hundred citizens with names, homes, jobs and habits; Sicilian as a language, with Italian a mouse-hover away. The organisations are invented and satirical, their bosses caricatures; the game is mostly about those who fight them: investigations, trials, confiscated buildings given back to the town, anti-racket associations, the Memoria of the innocent victims with its sources. No glorified violence, no real names of bosses or clans.

## Categorie e etichette

Modrinth: Adventure, Social, Worldgen (la città), Game Mechanics; loader Fabric; ambienti client e server richiesti. CurseForge: Adventure and RPG, World Gen, Server Utility. Lingue: siciliano (sperimentale), italiano, inglese.

## Controlli prima di caricare

1. `./gradlew.bat test` tutto verde, e l'autotest del gioco (`docs/TESTING.md`) su una build pulita.
2. `ProvenienzaTest`: ogni file distribuito ha fonte e licenza (`docs/PROVENIENZA.json`).
3. `ContenutiTest` e `NomiBloccatiTest`: nessun nome reale di capi, riti, armi o droghe nelle parole del gioco.
   Il modulo delle armi civili ([ARMI.md](ARMI.md)) nel jar è **spento** finché chi gioca non lo accende (`Weapons.enabled` vale come `isDevelopmentEnvironment()`): nella pagina va descritto come «caccia regolata e tiro sportivo, facoltativi». Le regole di moderazione di CurseForge per Minecraft vanno rilette prima di caricare.
   Le dipendenze ([OMBRE.md](OMBRE.md)) nel file principale sono solo racconto, servizi e prevenzione: nessuna sostanza si può usare e nessun nome inventato c'è. Le regole di Modrinth vietano di promuovere attività illegali: prima di caricare il secondo file conviene scrivere alla moderazione delle due piattaforme con la descrizione e due immagini, e aspettare. Lo fa il proprietario.
   I botti di Capodanno ([SILVESTRO.md](SILVESTRO.md)) sono articoli di libera vendita con nomi inventati: niente su come si fabbricano, nessun danno, e quello che non ha etichetta non si accende mai.
4. `MigrazioniTest`: i salvataggi delle versioni precedenti si caricano.
5. Il `CHANGELOG.md` della versione e le immagini della pagina (dalle anteprime in `reports/`).
6. La prova su server dedicato (fase 33) richiede di accettare l'EULA di Minecraft: lo fa il proprietario, non il codice.
7. **I numeri e i servizi veri**, da riguardare ogni volta sulla pagina di chi risponde: `data/trapani_mafia/ombre/servizi.json` ([Istituto superiore di sanità](https://www.iss.it/numeri-verdi)) e la voce `serd` di `data/trapani_mafia/sanita/territorio.json` ([ASP di Trapani](https://www.asptrapani.it/servizi/menu/dinamica.aspx?ID=19134)). Se qualcosa è cambiato si corregge lì; in ogni caso si aggiorna `data`, che il telefono mostra a chi gioca. Lo stesso per i **reparti dei sette ospedali** ([SANITA.md](SANITA.md#i-reparti-veri)): il giorno è `reparti_visti` in `data/trapani_mafia/sanita/presidi.json`.
