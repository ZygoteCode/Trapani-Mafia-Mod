# Report delle prestazioni — v0.8.0

Misure del 2026-12-14 dall'autotest nel client reale (esecuzione 58: server integrato, finestra 1280×720, distanza di rendering 10, di simulazione 6), Windows 11 Pro, Java 25. Valori letti dall'uscita completa dell'esecuzione, nessuno stimato. I report precedenti sono in [archivio](archivio/).

| Misura | Valore |
|---|---|
| Tick medio del server a inizio scenario (città, circa 22 cittadini attivi) | 2,15 ms (peggiore degli ultimi 100: 15,73 ms) |
| Tick medio a fine scenario (tutto attivo) | 0,94 ms (peggiore: 2,22 ms) |
| Generazione della città | 3.855 chunk, media 1,42 ms, massimo 42,53 ms |
| Direttore della popolazione (una volta al secondo) | media 0,63 ms, massimo 4,38 ms |
| Censimento di 2.000 residenti | 370 ms, una volta per mondo |

Il budget di un tick è 50 ms: il server ne usa meno del 5%, come nelle versioni precedenti, con in più il giro degli adesivi (ogni 5 secondi, nei cinque giorni dell'iniziativa, al massimo 8 tentativi riusciti per giocatore e 80 controlli di posizione). Lo scirocco manda al massimo 26 particelle ogni 4 tick per giocatore all'aperto, solo nelle ore calde.

Limiti: un solo giocatore e server integrato; nessun test di carico, nessuna profilazione esterna; FPS del client non misurati.
