# Vigili del fuoco (fase 26)

Codice in `src/features/provincia/main/java/it/trapanimafia/provincia/pompieri`. Studio: [studi/VIGILI_DEL_FUOCO.md](studi/VIGILI_DEL_FUOCO.md). Gli incendi di campagna sono in [PROVINCIA.md](PROVINCIA.md) (`provincia/fuoco`).

## Una chiamata, dall'inizio alla fine
1. **Il giorno** (`Uscite`). Ogni comune ha le sue chiamate, uguali per tutti e calcolate dal giorno: circa 0,35 più una ogni 26.000 abitanti. Su 280 giorni: Trapani 2,8 al giorno, Marsala 3,7, Poggioreale 0,4. Con il maestrale cadono i rami, oltre 18 mm di pioggia si allagano le cantine.
2. **Il posto** (`Posto`). Quando l'ora arriva e qualcuno è in quel comune, si cerca un posto vero fra 20 e 88 blocchi: un albero vicino a una strada, un portone, un pezzo di marciapiede. Mai in vie più strette di 4,2 metri. La ricerca gira fuori dal tick: circa 270 ms in città, meno di 25 nei paesi provati.
3. **La telefonata**. Il giocatore chiama il 112 entro 140 blocchi; se non lo fa, dopo un minuto telefona un vicino.
4. **La scheda** (`Scheda112`). Poco dopo la telefonata si apre un foglio: dove, che cosa, quali mezzi, da quale sede. L'operatore fa tre domande; ogni risposta utile fa guadagnare quattro secondi alla squadra, le altre non tolgono niente.
5. **L'arrivo** (`Convoglio`). I mezzi compaiono lungo le strade, dal lato della loro caserma, dopo 16-60 secondi secondo i chilometri: è un parametro di gioco, non un tempo reale. Uno dietro l'altro, con i lampeggianti; la sirena suona solo quando c'è pericolo (con il gatto no). Il primo si ferma accanto al posto, gli altri in fila a dieci blocchi e mezzo.
6. **Il lavoro** (`Lavoro`, `Scena`). Tre vigili dal primo mezzo, due da ognuno degli altri, 28-74 secondi in tutto. Molti interventi hanno più passi: il capo squadra dice che cosa si fa adesso, e serve il pezzo di quel passo. Ogni mano vale 2,5 secondi, al massimo otto a testa. Chi clicca al momento sbagliato, o sul pezzo sbagliato, legge perché no. Con il gatto chi corre lo fa risalire.
7. **La fine**. La scala si ripiega, i mezzi ripartono, la strada torna com'era. Chi ha aiutato o chiamato viene ringraziato (reputazione in città, una volta al giorno), e il nome va sul registro.

| Caso | Cosa succede | Mezzi | Passi, e pezzo con cui si aiuta |
|---|---|---|---|
| `gatto` | un gatto sotto la chioma di un albero | furgone | gabbietta |
| `ramo` | un ramo in strada, solo con il maestrale | autopompa | il ramo |
| `pentola` | fumo da una cucina | autopompa | manichetta |
| `auto` | un'auto ferma che fuma | autopompa | estintore |
| `porta` | una persona anziana che non apre | autopompa | scala |
| `cantina` | una cantina allagata, solo dopo un nubifragio | autopompa | manichetta |
| `incidente` | due auto, una persona che non riesce a uscire | autopompa, carro soccorso | coni, cunei, cesoia, barella |
| `gas` | odore di gas nel portone | autopompa | nastro, rilevatore, contatore |
| `cornicione` | un cornicione che cade a pezzi (case di almeno sette blocchi) | autoscala, autopompa | nastro, calcinacci, puntelli |
| `albero` | un albero intero sulla strada, solo con il maestrale | autogrù, autopompa | nastro, albero, brache |
| `cassonetto` | un cassonetto che brucia | autopompa | manichetta, cassonetto |
| `ascensore` | persone ferme fra due piani (case di almeno tredici blocchi) | furgone | cassetta degli attrezzi |
| `chiusa` | un bambino chiuso in auto con le chiavi | furgone | cassetta degli attrezzi |

Nessuno muore, nessun blocco viene distrutto, gli animali non muoiono, e niente spiega come nasce un incendio.

## Le caserme
`data/trapani_mafia/pompieri/sedi.json`, scritto da `PompieriTest.theStations` con `TRAPANI_SEDI=1`. Cinque sono nella mappa: comando di contrada Milo, nucleo nautico del porto, aeroporto di Birgi, Marsala, Castelvetrano. **Alcamo, Mazara, Pantelleria e i volontari di Salemi esistono ma la mappa non li segna: stanno in un piazzale libero del comune, il posto vero è da verificare.** Porto e Birgi non coprono i paesi. Davanti a ciascuna: un'autopompa che aspetta e la bacheca con turno, uscite di oggi e di ieri, chi ha dato una mano, tempi per ogni comune.

**I mezzi di ogni sede** stanno in `data/trapani_mafia/pompieri/flotta.json`, con targhe inventate: la bacheca li elenca e dice quali sono in strada. Quali e quanti ne abbia davvero ogni sede non è stato trovato (`verificato: false`).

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

## I mezzi (`tools/mezzi_vvf.py`)
Una cabina rossa sola, la classe `Rossa`, e dietro quello che serve: `autopompa`, `autoscala`, `autobottepompa`, `autogru`, `carro_soccorso`, `mezzo_aeroportuale`; più `furgone_vvf` (squadra, cinofili, sommozzatori, comando), `fuoristrada_vvf` e `gommone`. Nessuno stemma del Corpo, nessun marchio.

Quello che si muove (`vehicles/Opera`, `vehicles/client/Attrezzi`):
- **Autoscala e autogrù**: prima i piedi stabilizzatori, poi il braccio sale, gira e si allunga; dieci secondi in tutto, e altrettanti per ripiegarsi. `Opera.verso` calcola angoli e lunghezza per arrivare a un punto: la cesta arriva dove serve, mai oltre il muro. Portata: circa 17 blocchi la scala, 15 la gru. `Posto` sceglie solo posti dove il braccio arriva.
- **Carro soccorso**: le serrande si arrotolano sugli attrezzi, la torre faro sale.
- Il server manda solo il punto e l'istante in cui comincia; il movimento lo calcola il client.

Altri modelli: gatto `tools/gen_gatto.py`; attrezzi in strada `tools/gen_pompieri.py` (28 pezzi); divisa `gen_aspetti.py`; elmo `gen_accessori.py`; sirena, gong, miagolii, cesoia e braccio idraulico `gen_suoni.py`.

## Provarla
`/trapani pompieri <caso>` (operatori) la fa succedere vicino. Anteprima fuori dal gioco: `TRAPANI_PAESE="vvf/<caso>/<x>/<z>/<seme>[/<passo>]"` con `CityPreviewTest`, che scrive anche dove si fermano i mezzi e gli angoli del braccio. Bacheca di una sede: `vvf/sede/<id>`. **Non è mai stata vista nel gioco**: da controllare per primi la corsa dei mezzi nel traffico e la loro fila, i vigili che raggiungono il loro posto, la scala che sale, la guida e l'altezza del sedile.
