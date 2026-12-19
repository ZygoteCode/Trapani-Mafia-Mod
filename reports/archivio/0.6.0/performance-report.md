# Report delle prestazioni — v0.6.0

Misure del 2026-12-14 dall'autotest nel client reale (esecuzione 49: server integrato, finestra 1280×720, distanza di rendering 10, di simulazione 6), Windows 11 Pro, Java 25. Valori letti dall'uscita completa dell'esecuzione, nessuno stimato. I report precedenti sono in [archivio](archivio/).

| Misura | Valore |
|---|---|
| Tick medio del server a inizio scenario (città, circa 22 cittadini attivi) | 1,74 ms (peggiore degli ultimi 100: 7,50 ms) |
| Tick medio a fine scenario (tutto attivo) | 0,87 ms (peggiore: 1,71 ms) |
| Generazione della città | 3.855 chunk, media 1,19 ms, massimo 29,43 ms |
| Direttore della popolazione (una volta al secondo) | media 0,58 ms, massimo 4,58 ms |
| Censimento di 2.000 residenti | 328 ms, una volta per mondo |

Il budget di un tick è 50 ms: il server ne usa meno del 5%, come nelle versioni precedenti, con in più il riquadro del luogo, che il client ricalcola due volte al secondo leggendo i dati della città (nessun traffico di rete). Lo scirocco manda al massimo 26 particelle ogni 4 tick per giocatore all'aperto, solo nelle ore calde.

Limiti: un solo giocatore e server integrato; nessun test di carico, nessuna profilazione esterna; FPS del client non misurati.
