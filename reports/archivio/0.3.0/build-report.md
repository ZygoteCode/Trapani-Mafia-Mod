# Report di build — v0.3.0

Data: 2026-12-14 · Windows 11 Pro · Gradle 9.8.2 (wrapper) eseguito su Java 27, compilazione con toolchain **Java 25** (Temurin 25.0.5). Il report della v0.2.0 è in [archivio/0.2.0](archivio/0.2.0/build-report.md).

## Versioni verificate

| Componente | Versione |
|---|---|
| Minecraft | 26.4 |
| Fabric Loader | 0.20.1 |
| Fabric Loom | 1.19.7 (`net.fabricmc.fabric-loom`, senza mappings: 26.4 non è offuscato) |
| Fabric API | 0.169.4+26.4 |
| Gradle | 9.8.2 |
| JUnit | 6.1.3 |

Nessuna dipendenza nuova rispetto alla v0.2.0.

## Comandi eseguiti

```powershell
.\gradlew.bat importCity
.\gradlew.bat clean build --no-build-cache --warning-mode all
.\gradlew.bat runAutotestCity
```

- `importCity`: dati città rigenerati dall'estratto Geofabrik locale per aggiungere linee degli autobus (6 relazioni `route=bus`, formato dati versione 3), mulini a vento (7) e panchine (74), tutti in fondo all'elenco dei POI: gli indici dei luoghi della v0.2.0 restano gli stessi (1.665 POI in tutto).
- `clean build --no-build-cache`: riuscita in 8 s (11 task, tutti eseguiti), 75 test JUnit in 25 classi, **0 avvisi** del compilatore e di Gradle.
- `runAutotestCity`: ✅ ALL PASSED (238 controlli, 0 falliti) in 8 min 56 s (esecuzione 34).

## Artefatti

| File | Dimensione |
|---|---|
| `build/libs/trapani-mafia-0.3.0.jar` | 2.357.171 byte |
| `build/libs/trapani-mafia-0.3.0-sources.jar` | 1.749.066 byte |

Copia dei due jar verificati in `dist/`, accanto a quelli della v0.2.0.

Contenuto del jar (665 file):

| Gruppo | File | Compresso |
|---|---|---|
| Classi Java | 339 | 876 KiB |
| Dati città (`data/trapani_mafia/city/trapani_city.tpcd`, 642.969 byte, ODbL) | 1 | 628 KiB |
| Skin dei cittadini e texture dei veicoli | 144 | 595 KiB |
| Battute di dialogo (273 battute) | 50 | 26 KiB |
| Traduzioni (`it_it`, `en_us`, `scn_it`: 663 chiavi ciascuna) | 3 | 40 KiB |
| Texture degli oggetti | 16 | 4 KiB |
| Modelli e definizioni degli oggetti | 32 | 2 KiB |
| Memoria (schede documentarie con fonti e luoghi della città) | 1 | 3 KiB |
| Altro (`fabric.mod.json`, icona, dimensione, bioma, licenze) | 9 | 7 KiB |

- `fabric.mod.json`: id `trapani_mafia`, versione `0.3.0`, licenza `MIT AND ODbL-1.0`, dipendenze `fabricloader >=0.20.1`, `minecraft ~26.4`, `java >=25`, `fabric-api`; 16 entrypoint comuni e 16 client (nuova la feature `civic`).
- Nuovo tipo di entità: `trapani_mafia:seat`, il sedile invisibile dei cittadini sulle panchine (mai salvato, mai evocabile con i comandi).
- Nessuna classe di test JUnit nel jar; le classi dell'autotest client sono incluse ma inattive senza la proprietà di sistema `-Dtrapani.autotest`.
- La build fallisce se due feature forniscono lo stesso file o la stessa chiave di traduzione, o se una voce siciliana non ha la corrispondente italiana (`mergeLang`).

## Altro

- `prepareAutotestCity` conserva solo i tre mondi di prova più recenti (ogni esecuzione ne crea uno nuovo, circa 100 MB l'uno).

## Non verificato

- Avvio su **server dedicato**: richiede l'accettazione dell'EULA di Minecraft da parte del proprietario del server; non è stata accettata in automatico.
- Multiplayer con più client reali.
