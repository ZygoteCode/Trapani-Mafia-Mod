# Report delle prestazioni — v0.10.0

Misure del 2026-12-14 dall'autotest nel client reale (esecuzione 67: server integrato, finestra 1280×720, distanza di rendering 10, di simulazione 6), Windows 11 Pro, Java 25. Valori letti dall'uscita completa dell'esecuzione, nessuno stimato. I report precedenti sono in [archivio](archivio/).

| Misura | Valore |
|---|---|
| Tick medio del server a inizio scenario (città, circa 22 cittadini attivi) | 1,62 ms (peggiore degli ultimi 100: 7,68 ms) |
| Tick medio a fine scenario (tutto attivo) | 0,94 ms (peggiore: 1,80 ms) |
| Generazione della città | 3.855 chunk, media 1,37 ms, massimo 61,98 ms |
| Direttore della popolazione (una volta al secondo) | media 0,59 ms, massimo 4,65 ms |
| Censimento di 2.000 residenti | 348 ms, una volta per mondo |

Il budget di un tick è 50 ms: il server ne usa meno del 5%, come nelle versioni precedenti. Le novità pesano poco: il posto d'incontro della lettera si calcola una volta per incarico (le uscite del comune una sola volta per mondo), il caso «La rete» una volta per caso.

Limiti: un solo giocatore e server integrato; nessun test di carico, nessuna profilazione esterna; FPS del client non misurati.
