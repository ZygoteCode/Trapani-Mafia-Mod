# Vigili del fuoco (fase 26)

Codice in `src/features/provincia/main/java/it/trapanimafia/provincia/pompieri`. Studio: [studi/VIGILI_DEL_FUOCO.md](studi/VIGILI_DEL_FUOCO.md). Gli incendi di campagna sono in [PROVINCIA.md](PROVINCIA.md) (`provincia/fuoco`).

## Una chiamata, dall'inizio alla fine
1. **Il giorno** (`Uscite`). Ogni comune ha le sue chiamate, uguali per tutti e calcolate dal giorno: circa 0,35 più una ogni 26.000 abitanti. Su 280 giorni: Trapani 2,8 al giorno, Marsala 3,7, Poggioreale 0,4. Con il maestrale cadono i rami, oltre 18 mm di pioggia si allagano le cantine.
2. **Il posto** (`Posto`). Quando l'ora arriva e qualcuno è in quel comune, si cerca un posto vero fra 20 e 88 blocchi: un albero vicino a una strada, un portone, un pezzo di marciapiede. Mai in vie più strette di 4,2 metri. La ricerca gira fuori dal tick: circa 270 ms in città, meno di 25 nei paesi provati.
3. **La telefonata**. Il giocatore chiama il 112 entro 140 blocchi; se non lo fa, dopo un minuto telefona un vicino.
4. **L'arrivo**. L'autopompa compare lungo le strade, dal lato della sua caserma, dopo 16-60 secondi secondo i chilometri: è un parametro di gioco, non un tempo reale. Va con i lampeggianti; la sirena suona solo quando c'è pericolo (con il gatto no).
5. **Il lavoro** (`Lavoro`, `Scena`). Tre vigili, gli attrezzi a terra, 40-60 secondi. Cliccando sul pezzo giusto si dà una mano: ogni mano vale 2,5 secondi, al massimo otto a testa. Chi clicca al momento sbagliato legge perché no. Con il gatto chi corre lo fa risalire.
6. **La fine**. La strada torna com'era, chi ha aiutato o chiamato viene ringraziato (reputazione in città, una volta al giorno), e il nome va sul registro.

| Caso | Cosa succede | Con che cosa si aiuta |
|---|---|---|
| `gatto` | un gatto sotto la chioma di un albero | gabbietta |
| `ramo` | un ramo in strada, solo con il maestrale | il ramo |
| `pentola` | fumo da una cucina | manichetta |
| `auto` | un'auto ferma che fuma | estintore |
| `porta` | una persona anziana che non apre | scala |
| `cantina` | una cantina allagata, solo dopo un nubifragio | manichetta |

Nessuno si fa male, nessun blocco viene distrutto, gli animali non muoiono, e niente spiega come nasce un incendio.

## Le caserme
`data/trapani_mafia/pompieri/sedi.json`, scritto da `PompieriTest.theStations` con `TRAPANI_SEDI=1`. Cinque sono nella mappa: comando di contrada Milo, nucleo nautico del porto, aeroporto di Birgi, Marsala, Castelvetrano. **Alcamo, Mazara, Pantelleria e i volontari di Salemi esistono ma la mappa non li segna: stanno in un piazzale libero del comune, il posto vero è da verificare.** Porto e Birgi non coprono i paesi. Davanti a ciascuna: un'autopompa che aspetta e la bacheca con turno, uscite di oggi e di ieri, chi ha dato una mano, tempi per ogni comune.

Turni: dodici ore di giorno, la notte del giorno dopo, poi riposo; quattro squadre, A-D.

## Precedenza (`vehicles/Precedenza`)
Un mezzo con `Precedenza.accende(v, 2)` ha lampeggianti e sirena. Le auto del traffico che gli vanno davanti nello stesso verso, entro 42 blocchi, si fermano; quelle in senso opposto proseguono e liberano la corsia. Con `PathDriver.urgent` passa con il rosso, ma piano. Manca ancora che la fila si apra accostando [NC2-17].

## Modelli
Autopompa: `tools/gen_mezzi.py autopompa`, a facce libere, con la classe `Lorry` (cabina riusabile per gli altri camion); scritte con `tools/caratteri.py`, lettere di 5×7 disegnate a mano. Gatto: `tools/gen_gatto.py`, quattro mantelli, cinque animazioni. Attrezzi: `tools/gen_pompieri.py`. Divisa: `gen_aspetti.py`. Elmo: `gen_accessori.py`. Sirena, gong e miagolii: `gen_suoni.py`. Nessuno stemma del Corpo.

## Provarla
`/trapani pompieri <caso>` (operatori) la fa succedere vicino. Anteprima fuori dal gioco: `TRAPANI_PAESE="vvf/<caso>/<x>/<z>/<seme>"` con `CityPreviewTest`. **Non è mai stata vista nel gioco**: da controllare per primi la corsa dell'autopompa nel traffico e i tre vigili che raggiungono il loro posto.
