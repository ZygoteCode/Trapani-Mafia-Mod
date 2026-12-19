# Report delle prestazioni — v0.7.0

Misure del 2026-12-14 dall'autotest nel client reale (esecuzione 53: server integrato, finestra 1280×720, distanza di rendering 10, di simulazione 6), Windows 11 Pro, Java 25. Valori letti dall'uscita completa dell'esecuzione, nessuno stimato. I report precedenti sono in [archivio](archivio/).

| Misura | Valore |
|---|---|
| Tick medio del server a inizio scenario (città, circa 22 cittadini attivi) | 2,05 ms (peggiore degli ultimi 100: 11,72 ms) |
| Tick medio a fine scenario (tutto attivo) | 0,92 ms (peggiore: 1,44 ms) |
| Generazione della città | 3.855 chunk, media 1,33 ms, massimo 91,32 ms |
| Direttore della popolazione (una volta al secondo) | media 0,61 ms, massimo 4,59 ms |
| Censimento di 2.000 residenti | 319 ms, una volta per mondo |

Il budget di un tick è 50 ms: il server ne usa meno del 5%, come nelle versioni precedenti, con in più il calendario degli onomastici e i casi dell'associazione antiracket, controllati ogni 5 secondi su pochi dati; la generazione dei chunk vicino alle mura sul mare misura la distanza dal bastione per le colonne del chunk. Lo scirocco manda al massimo 26 particelle ogni 4 tick per giocatore all'aperto, solo nelle ore calde.

Limiti: un solo giocatore e server integrato; nessun test di carico, nessuna profilazione esterna; FPS del client non misurati.
