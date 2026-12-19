# Report di build — v0.9.0

Data: 2026-12-14 · Windows 11 Pro · Gradle 9.8.2 (wrapper) su Java 27, compilazione con toolchain **Java 25** (Temurin 25.0.5). I report precedenti sono in [archivio](archivio/).

## Versioni

Minecraft 26.4 · Fabric Loader 0.20.1 · Fabric Loom 1.19.7 · Fabric API 0.169.4+26.4 · Gradle 9.8.2 · JUnit 6.1.3. Nessuna dipendenza nuova; dati città invariati rispetto alla v0.8.0.

## Comandi eseguiti

```powershell
.\gradlew.bat build
.\gradlew.bat runAutotestCity
```

- `build`: riuscita (la stessa compilazione usata dall'autotest), 105 test JUnit in 32 classi, **0 avvisi** del compilatore e di Gradle.
- `runAutotestCity`: ✅ ALL PASSED (321 controlli, 0 falliti) in 11m 13s (esecuzione 59).

## Artefatti

| File | Dimensione |
|---|---|
| `build/libs/trapani-mafia-0.9.0.jar` | 2.566.990 byte |
| `build/libs/trapani-mafia-0.9.0-sources.jar` | 1.849.181 byte |

Copia dei due jar verificati in `dist/`. Il jar contiene 653 file, di cui 386 classi; traduzioni con 938 chiavi per lingua; `fabric.mod.json` alla versione `0.9.0` con 16 entrypoint comuni e 16 client.

## Non verificato

- Avvio su **server dedicato** (serve l'accettazione dell'EULA da parte del proprietario) e multiplayer con più client reali.
