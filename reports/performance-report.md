# Report delle prestazioni — v0.11.0

Misure del 30 e 31 dicembre 2026, prese dentro il gioco durante il collaudo ([docs/COLLAUDO.md](../docs/COLLAUDO.md)): server integrato, finestra 1280×720, distanza di rendering 10, sei processori e quattro giga di memoria per il gioco, scheda RTX 2060 usata anche da altri programmi, Windows 11 Pro, Java 25. Un mondo nuovo come quelli di chi gioca. I report precedenti sono in [archivio](archivio/).

| Misura | Valore |
|---|---|
| Lavoro del server per passo, nelle piazze dei 25 comuni | da 1,9 a 4,7 ms (il massimo è a Trapani); un passo ne ha 50 |
| Fotogrammi al secondo, nelle piazze dei 25 comuni | da 139 (Trapani) a 1.093 (Santa Ninfa) |
| Un chunk della provincia, in media | 3,64 ms su 26.536 chunk |
| Direttore della popolazione, ogni secondo | 2,41 ms in media |
| Censimento di 3.600 residenti, una volta per mondo | 1,0 s, prima di entrare |
| Tutta la città sa che cosa fare, dopo un salto dell'orologio | da 5 a 35 passi, cioè da un quarto di secondo a due secondi |
| Attesa per un paese mai visto (`/trapani vai comune`) | mediana 0,9 s, massima 3,7 s, senza che il gioco si fermi |
| Attesa per un paese già visto | da 70 a 320 ms |
| Due giorni di gioco a tutta velocità (`tick sprint 48000`), in un mondo con quattrocento cose montate in tutta la provincia | nessun errore; dopo, in Trapani, 128 fotogrammi al secondo e 5,8 ms per passo |
| Mondo nuovo | 14 o 15 s di preparazione (è il mondo normale del gioco, non la città), poi si entra |

La tabella dei 25 comuni uno per uno, e che cosa fermava il gioco prima, stanno in [docs/COLLAUDO.md](../docs/COLLAUDO.md); le regole per non farlo aspettare in [docs/PERFORMANCE.md](../docs/PERFORMANCE.md).

Limiti: un solo giocatore e server integrato; nessuna prova di carico con più persone, che aspetta il server dedicato.
