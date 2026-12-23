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

## Il giocatore volontario (`Volontario`, `TurnoVolontario`)
Alla bacheca di una caserma che esce per i paesi: quattro lezioni, una al giorno, una domanda ciascuna su che cosa si fa davvero (112, olio che brucia, odore di gas, filo della luce). Chi sbaglia riprova il giorno dopo con la stessa domanda. Poi, con la patente B e fra le 8 e le 18, un turno al giorno:
1. l'autopompa aspetta sulla strada davanti alla caserma, affidata al giocatore, che riceve anche l'elmo;
2. suona il gong, il posto della chiamata compare sulla mappa, fra 220 e 780 blocchi; tre chiamate per turno;
3. il tasto del clacson comanda la sirena: accesa, solo lampeggianti, spenta;
4. ci si ferma entro 26 blocchi, la squadra scende; senza le mani del giocatore il lavoro dura il doppio;
5. finito il giro si riporta il mezzo in caserma.

Dopo dodici interventi si diventa capo squadra volontario. Paga, lezioni, orari e gradi stanno in `data/trapani_mafia/pompieri/volontari.json` con `verificato: false`: **il corso vero dura molto di più e la paga vera è a ore**. Chi esce dal gioco durante il turno perde il turno, non il grado.

## Precedenza (`vehicles/Precedenza`)
Un mezzo con `Precedenza.accende(v, 2)` ha lampeggianti e sirena. Le auto del traffico che gli vanno davanti nello stesso verso, entro 42 blocchi, accostano a destra fin dove la strada lo permette e si fermano, poi ripartono una alla volta; quelle in senso opposto proseguono e liberano la corsia. Con `PathDriver.urgent` passa con il rosso, ma piano.

## Modelli
Autopompa: `tools/gen_mezzi.py autopompa`, a facce libere, con la classe `Lorry` (cabina riusabile per gli altri camion); scritte con `tools/caratteri.py`, lettere di 5×7 disegnate a mano. Gatto: `tools/gen_gatto.py`, quattro mantelli, cinque animazioni. Attrezzi: `tools/gen_pompieri.py`. Divisa: `gen_aspetti.py`. Elmo: `gen_accessori.py`. Sirena, gong e miagolii: `gen_suoni.py`. Nessuno stemma del Corpo.

## Provarla
`/trapani pompieri <caso>` (operatori) la fa succedere vicino. Anteprima fuori dal gioco: `TRAPANI_PAESE="vvf/<caso>/<x>/<z>/<seme>"` con `CityPreviewTest`. Bacheca di una sede: `vvf/sede/<id>`. **Non è mai stata vista nel gioco**: da controllare per primi la corsa dell'autopompa nel traffico, i tre vigili che raggiungono il loro posto, la guida e l'altezza del sedile.
