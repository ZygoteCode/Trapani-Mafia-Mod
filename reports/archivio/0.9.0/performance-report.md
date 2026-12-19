# Report delle prestazioni — v0.9.0

Misure del 2026-12-14 dall'autotest nel client reale (esecuzione 59: server integrato, finestra 1280×720, distanza di rendering 10, di simulazione 6), Windows 11 Pro, Java 25. Valori letti dall'uscita completa dell'esecuzione, nessuno stimato. I report precedenti sono in [archivio](archivio/).

| Misura | Valore |
|---|---|
| Tick medio del server a inizio scenario (città, circa 22 cittadini attivi) | 1,59 ms (peggiore degli ultimi 100: 7,89 ms) |
| Tick medio a fine scenario (tutto attivo) | 0,94 ms (peggiore: 1,64 ms) |
| Generazione della città | 3.855 chunk, media 1,38 ms, massimo 68,01 ms |
| Direttore della popolazione (una volta al secondo) | media 0,66 ms, massimo 4,65 ms |
| Censimento di 2.000 residenti | 342 ms, una volta per mondo |

Il budget di un tick è 50 ms: il server ne usa meno del 5%, come nelle versioni precedenti, con in più un passo al giorno della provincia (sette gruppi, due reti, poche decine di relazioni), controllato ogni 5 secondi. Lo scirocco manda al massimo 26 particelle ogni 4 tick per giocatore all'aperto, solo nelle ore calde.

Limiti: un solo giocatore e server integrato; nessun test di carico, nessuna profilazione esterna; FPS del client non misurati.
