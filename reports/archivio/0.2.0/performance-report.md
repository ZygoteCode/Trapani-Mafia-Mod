# Report delle prestazioni — v0.2.0

Misure prese il 2026-12-13/14 dall'autotest nel client reale (server integrato, finestra 1280×720, distanza di rendering 10 chunk, distanza di simulazione 6), su Windows 11 Pro con Java 25 (Temurin 25.0.5). Ogni valore è letto dal log del gioco (`run/autotest-city/logs/latest.log` e la copia completa dell'uscita di ogni esecuzione: il log del gioco ruota a mezzanotte); nessun valore è stimato. Le esecuzioni sono numerate come nel registro di sviluppo della v0.2.0.

## Tick del server

| Esecuzione | Inizio scenario (città, 20–22 cittadini attivi) | Fine scenario (tutto attivo: traffico, pattuglie, auto in sosta, semafori, eventi) | Peggior tick tra gli ultimi 100 | TPS |
|---|---|---|---|---|
| 13 | 2,27 ms | 2,27 ms | 23,15 ms | 20 |
| 15 | 2,48 ms | 2,09 ms | 18,43 · 9,33 ms | 20 |
| 21 | 2,38 ms | 1,09 ms | 13,40 · 5,28 ms | 20 |

Il budget di un tick è 50 ms: il server usa circa il 4–5% del tempo disponibile anche alla fine dello scenario, con tutte le funzioni della v0.2.0 attive. L'autotest fallisce se il tick medio supera 50 ms, sia all'inizio sia alla fine.

## Generazione della città

| Esecuzione | Chunk generati | Media per chunk | Massimo |
|---|---|---|---|
| 13 | 3.855 | 1,39 ms | 75,97 ms |
| 15 | 3.855 | 1,50 ms | 80,60 ms |
| 21 | 3.855 | 1,38 ms | 38,38 ms |

Rispetto alla v0.1.0 (1,3–1,6 ms) la media non cambia, nonostante il generatore ora costruisca anche scale, arredi, insegne (542 cartelli nello scenario), pali dei semafori e strisce pedonali. I massimi isolati (27–94 ms già nella v0.1.0) coincidono con la compilazione JIT dei primi chunk e con le pause del garbage collector; la generazione gira sui thread di lavoro di Minecraft, non nel ciclo dei tick. I piani di semafori e strisce sono calcolati una sola volta per mondo.

## Popolazione

| Esecuzione | Media per esecuzione (1 al secondo) | Massimo | Cittadini attivi |
|---|---|---|---|
| 15 | 0,77 ms | 5,78 ms | 22 |
| 21 | 0,69 ms | 4,66 ms | 20 |

## Altre misure

- Generazione del censimento (2.000 residenti): 497 ms nell'esecuzione 15, una sola volta per mondo.
- Percorsi dei taxi: calcolati fuori dal thread del server (`Util.backgroundExecutor`), quattro candidati per chiamata; il tick non li attende.
- Auto parcheggiate: al massimo 12 nuove per passata (ogni 2 secondi), 48 per giocatore e 160 in tutto, senza intelligenza artificiale (nessun costo di movimento); nello scenario 12 auto attorno al giocatore in Via Fardella.
- Semafori: le lanterne cambiano solo quando cambia la fase e solo entro 112 blocchi dai giocatori (18 semafori con palo nei dati di Trapani).
- Processione: la vara è fatta di 25 entità di visualizzazione che esistono solo vicino ai giocatori.

## Limiti delle misure

- Un solo giocatore, server integrato. Nessun test di carico con più giocatori o su server dedicato (il server dedicato richiede l'accettazione dell'EULA).
- Nessuna profilazione con strumenti esterni (Spark, JFR); FPS del client non misurati.
- Il traffico a fine scenario era vuoto (0 veicoli) perché l'ultimo passo si svolge al porto, lontano dalle strade carrabili; il traffico è misurato nel suo passo dedicato (Via Fardella).
