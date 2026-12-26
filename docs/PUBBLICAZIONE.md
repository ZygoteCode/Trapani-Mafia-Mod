# Pubblicazione su Modrinth e CurseForge (fase 33)

Questa pagina prepara la pubblicazione: i testi, le categorie, i file e i controlli. **Caricare la mod è un passo del proprietario del progetto**, con i suoi account: niente viene pubblicato da solo, e il repository resta privato finché il proprietario non decide altrimenti (attenzione: alcuni progetti `.bbmodel` e uno studio contengono il percorso locale della cartella dell'utente, da pulire prima di rendere pubblico il codice).

## Il file da caricare

- `./gradlew.bat build` produce `build/libs/trapani-mafia-<versione>.jar` (e il `-sources.jar`); le versioni rilasciate sono copiate in `dist/` (fuori dal repository).
- Versione: `mod_version` in `gradle.properties` (oggi 0.11.0).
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
4. `MigrazioniTest`: i salvataggi delle versioni precedenti si caricano.
5. Il `CHANGELOG.md` della versione e le immagini della pagina (dalle anteprime in `reports/`).
6. La prova su server dedicato (fase 33) richiede di accettare l'EULA di Minecraft: lo fa il proprietario, non il codice.
