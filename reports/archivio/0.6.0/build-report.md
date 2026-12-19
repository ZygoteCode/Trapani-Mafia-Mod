# Report di build — v0.6.0

Data: 2026-12-14 · Windows 11 Pro · Gradle 9.8.2 (wrapper) su Java 27, compilazione con toolchain **Java 25** (Temurin 25.0.5). I report precedenti sono in [archivio](archivio/).

## Versioni

Minecraft 26.4 · Fabric Loader 0.20.1 · Fabric Loom 1.19.7 · Fabric API 0.169.4+26.4 · Gradle 9.8.2 · JUnit 6.1.3. Nessuna dipendenza nuova; dati città aggiornati con 44 quartieri, borgate e paesi (nodi `place` di OpenStreetMap), aggiunti in fondo ai POI.

## Comandi eseguiti

```powershell
.\gradlew.bat build
.\gradlew.bat runAutotestCity
```

- `build`: riuscita (la stessa compilazione usata dall'autotest), 86 test JUnit in 27 classi, **0 avvisi** del compilatore e di Gradle.
- `runAutotestCity`: ✅ ALL PASSED (269 controlli, 0 falliti) in 10m 8s (esecuzione 49).

## Artefatti

| File | Dimensione |
|---|---|
| `build/libs/trapani-mafia-0.6.0.jar` | 2.459.195 byte |
| `build/libs/trapani-mafia-0.6.0-sources.jar` | 1.798.803 byte |

Copia dei due jar verificati in `dist/`. Il jar contiene 623 file, di cui 362 classi; traduzioni con 868 chiavi per lingua; `fabric.mod.json` alla versione `0.6.0` con 16 entrypoint comuni e 16 client.

## Non verificato

- Avvio su **server dedicato** (serve l'accettazione dell'EULA da parte del proprietario) e multiplayer con più client reali.
