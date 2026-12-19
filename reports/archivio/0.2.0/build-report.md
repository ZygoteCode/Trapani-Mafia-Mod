# Report di build — v0.2.0

Data: 2026-12-13/14 · Windows 11 Pro · Gradle 9.8.2 (wrapper) eseguito su Java 27, compilazione con toolchain **Java 25** (Temurin 25.0.5, scaricata automaticamente dal plugin foojay).

## Versioni verificate

| Componente | Versione | Verifica |
|---|---|---|
| Minecraft | 26.4 | `meta.fabricmc.net` (versioni di gioco) |
| Fabric Loader | 0.20.1 | `meta.fabricmc.net` |
| Fabric Loom | 1.19.7 (`net.fabricmc.fabric-loom`, senza mappings: 26.4 non è offuscato) | `maven.fabricmc.net` |
| Fabric API | 0.169.4+26.4 | `maven.fabricmc.net` |
| Gradle | 9.8.2 | wrapper del progetto |
| JUnit | 6.1.3 | Maven Central |

Nessuna dipendenza nuova rispetto alla v0.1.0.

## Comandi eseguiti

```powershell
.\gradlew.bat importCity
.\gradlew.bat clean build
.\gradlew.bat runAutotestCity
```

- `importCity`: rigenerati i dati città dall'estratto Geofabrik locale per aggiungere semafori (29) e attraversamenti pedonali (251); il resto dei dati è identico alla v0.1.0 (stessi edifici, strade, aree e POI, con gli stessi indici).
- `clean build`: riuscita in 9,9 s (11 task: 9 eseguiti, 2 ripresi dalla cache di build di Gradle; nessun avviso con `--warning-mode all`).
- `runAutotestCity`: ✅ ALL PASSED (192 controlli, 0 falliti) in 412 s, corsa in taxi di 1,1 km compresa.

## Artefatti

| File | Dimensione |
|---|---|
| `build/libs/trapani-mafia-0.2.0.jar` | 2.232.426 byte |
| `build/libs/trapani-mafia-0.2.0-sources.jar` | 1.690.419 byte |

Copia dei due jar verificati in `dist/` (la cartella `build/` cambia a ogni compilazione).

Contenuto verificato del jar:

| Gruppo | File | Compresso |
|---|---|---|
| Classi Java | 305 | 769 KiB |
| Dati città (`data/trapani_mafia/city/trapani_city.tpcd`, 641.944 byte, ODbL) | 1 | 627 KiB |
| Skin dei cittadini | 128 | 580 KiB |
| Battute di dialogo (239 battute in 80 argomenti) | 44 | 22 KiB |
| Traduzioni (`it_it`, `en_us`, `scn_it`: 631 chiavi ciascuna; il siciliano parte dall'italiano completo con le voci tradotte sopra) | 3 | 36 KiB |
| Texture di oggetti e veicoli | 32 | 19 KiB |
| Modelli e definizioni degli oggetti | 32 | 2 KiB |
| Memoria (schede documentarie con fonti) | 1 | 3 KiB |
| Altro (`fabric.mod.json`, icona, dimensione, bioma, licenze) | 9 | 7 KiB |

- `fabric.mod.json`: id `trapani_mafia`, versione `0.2.0`, licenza `MIT AND ODbL-1.0`, dipendenze `fabricloader >=0.20.1`, `minecraft ~26.4`, `java >=25`, `fabric-api`; 15 entrypoint comuni e 15 client.
- Licenze incluse come `LICENSE_trapani_mafia` e `NOTICE_trapani_mafia`.
- Nessuna classe di test JUnit nel jar. Le classi dell'autotest client sono incluse ma inattive: si attivano solo con la proprietà di sistema `-Dtrapani.autotest`.
- La build fallisce se due feature forniscono lo stesso file (`DuplicatesStrategy.FAIL`) o la stessa chiave di traduzione, o se una voce siciliana non ha la corrispondente italiana (`mergeLang`).

## Avvisi

- Compilatore Java: **0 avvisi** (l'unico avviso comparso durante lo sviluppo, `FluidTags.WATER` deprecato in 26.4, è stato eliminato).
- Gradle: **0 avvisi di deprecazione**.

## Non verificato

- Avvio su **server dedicato**: richiede l'accettazione dell'EULA di Minecraft da parte del proprietario del server; non è stata accettata in automatico.
- Multiplayer con più client reali.
