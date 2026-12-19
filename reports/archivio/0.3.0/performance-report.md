# Report delle prestazioni — v0.3.0

Misure prese il 2026-12-14 dall'autotest nel client reale (server integrato, finestra 1280×720, distanza di rendering 10 chunk, distanza di simulazione 6), su Windows 11 Pro con Java 25 (Temurin 25.0.5). Ogni valore è letto dalla copia completa dell'uscita di ogni esecuzione; nessun valore è stimato. Il report della v0.2.0 è in [archivio/0.2.0](archivio/0.2.0/performance-report.md).

## Tick del server

| Esecuzione | Inizio scenario (città, 21–23 cittadini attivi) | Peggior tick tra gli ultimi 100 | Fine scenario (tutto attivo) | Peggior tick | TPS |
|---|---|---|---|---|---|
| 31 | 1,75 ms | 8,30 ms | 0,86 ms | 1,54 ms | 20 |
| 32 | 2,07 ms | 13,24 ms | 0,99 ms | 1,51 ms | 20 |
| 33 | 2,17 ms | 17,21 ms | 0,88 ms | 1,83 ms | 20 |
| 34 | 1,84 ms | 7,45 ms | 0,87 ms | 1,55 ms | 20 |

Il budget di un tick è 50 ms: il server ne usa meno del 5%, come nella v0.2.0 (2,3–2,5 ms all'inizio), pur con autobus di linea, sorpassi, campane, barche, panchine, corteo e beni confiscati in più. L'autotest fallisce se il tick medio supera 50 ms.

## Generazione della città

| Esecuzione | Chunk generati | Media per chunk | Massimo |
|---|---|---|---|
| 31 | 3.855 | 1,25 ms | 32,62 ms |
| 32 | 3.855 | 1,25 ms | 38,18 ms |
| 33 | 3.855 | 1,39 ms | 48,45 ms |
| 34 | 3.855 | 1,31 ms | 34,26 ms |

La media non cambia rispetto alla v0.2.0 (1,38–1,50 ms) nonostante paline, mulini, cumuli di sale, panchine, barche e orologi; i piani di panchine, paline e semafori sono calcolati una sola volta per mondo. I massimi isolati coincidono con la compilazione JIT dei primi chunk; la generazione gira sui thread di lavoro, non nel ciclo dei tick.

## Popolazione

| Esecuzione | Media per esecuzione (1 al secondo) | Massimo | Censimento (2.000 residenti) |
|---|---|---|---|
| 31 | 0,62 ms | 4,62 ms | 313 ms |
| 32 | 0,78 ms | 21,06 ms | 323 ms |
| 33 | 0,62 ms | 4,63 ms | 359 ms |
| 34 | 0,58 ms | 4,64 ms | 331 ms |

Il massimo di 21 ms dell'esecuzione 32 è isolato (le altre tre restano sotto 5 ms); l'autotest fallisce oltre 50 ms.

## Altre misure

- Percorsi di taxi, autobus di linea e corteo: calcolati fuori dal thread del server o una sola volta all'avvio dell'evento.
- Corteo del 21 marzo: 24 cittadini, aggiornati ogni 10 tick; lo striscione è un'unica entità di testo.
- Panchine: il cittadino controlla la panchina più vicina al massimo ogni 15–40 secondi; i posti occupati sono in una mappa in memoria.
- Barche e orologi della torre: create una volta con il chunk e salvate con il mondo, senza intelligenza artificiale.

## Limiti delle misure

- Un solo giocatore, server integrato; nessun test di carico con più giocatori o su server dedicato (il server dedicato richiede l'accettazione dell'EULA).
- Nessuna profilazione con strumenti esterni (Spark, JFR); FPS del client non misurati.
