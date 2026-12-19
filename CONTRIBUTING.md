# Contribuire

## Struttura

Ogni funzionalità vive in `src/features/<feature>/` (`main`, `client`, `test`, `main/lang`, `main/resources`). Prima di aggiungere codice leggi [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): le feature comunicano con hook, opzioni di dialogo, eventi e registri, mai con dipendenze circolari.

## Regole

- La logica di gioco sta in servizi lato server; le schermate mostrano viste e inviano scelte.
- Mai fidarsi del client: rivalida distanza, opzioni offerte, importi.
- Dati persistenti: Codec, versione, enum per nome, valori immutabili sostituiti con `setAttached`.
- Nessun lavoro globale a ogni tick: usa intervalli, fette e limiti.
- Niente asset di provenienza incerta: skin e texture si generano con `tools/*.py`.
- Le battute in siciliano: aggiungi `scn`, `it`, `en` e `certainty` (`comune` solo se l'espressione è diffusa e certa). Le revisioni dei parlanti trapanesi sono benvenute: cambia `da_verificare` in `comune` quando una battuta è confermata.
- Nessuna persona reale nelle organizzazioni; nessuna istruzione utilizzabile per reati reali.

## Prima di aprire una modifica

```powershell
.\gradlew.bat clean build
.\gradlew.bat runAutotestCity
```

Entrambi devono passare; allega gli screenshot rilevanti di `run/autotest-city/screenshots/`.
