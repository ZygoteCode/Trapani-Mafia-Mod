# Le giornate della provincia

Feste, visite, lavori di un giorno, racconti e passeggiate nei paesi veri (25 dicembre 2026; avanzi delle fasi 9 e 12). Un motore solo, `provincia/giornate`, e un elenco in due file.

## Che cosa si vede

Ogni giornata è una scena in un punto vero della provincia: i suoi pezzi, la sua gente vestita per l'occasione che dice la sua, e una cosa da fare.

| Si può | Come | Esempi |
|---|---|---|
| dare una mano | si prende da una parte e si porta dall'altra, o si fa ogni pezzo una volta | l'aglio di Nubia, le Cene di Salemi, il ghiaccio a Mazara |
| ascoltare | qualcuno racconta, una battuta alla volta, a chi resta vicino | il rais di Bonagia, le lettere da Brooklyn |
| camminare | un gruppo parte a un'ora e si ferma; chi resta indietro lo perde | lo sbarco dell'11 maggio, la marcia dello Zingaro |
| assaggiare | si paga e si porta via | il cannolo di Dattilo |
| scegliere | una domanda con due o tre risposte, e ciascuna ha un seguito, anche giorni dopo | il processo dei ragazzi, il gambero «freschissimo» |
| visitare | schede da leggere davanti a leggii e vetrine, sempre lì | la Colombaia, Mozia, il Cretto |
| imbarcarsi | si paga e si è dall'altra parte | la barca per Mozia |

Si arriva toccando un pezzo, o chiedendo a uno dei presenti «Che si fa qui?». L'app **«Giornate»** dice che cosa c'è oggi, domani e nei giorni dopo, quanto è lontano, ci porta con il navigatore, lo segna in agenda, e tiene il conto di ciò che si è visto comune per comune. Il giornale ne parla la mattina.

**La memoria.** Le giornate marcate `memoria` (Pizzolungo, la notte del Belìce, la rosa per Rita, il 21 marzo, i pannelli su Paolo Borsellino) non danno premi, non contano tra le cose viste e non hanno battute.

## Com'è fatto

- `giornate/momenti.json`: una riga per giornata. `cicli` (giorni del ciclo di 28), `settimana`, `santa` (la fase della Settimana Santa) o `sempre`; `ore`; `se` (una condizione detta dal codice: `Giornate.quando`); `pezzi` `[nome, destra, avanti, alto, quarti di giro, scheda o ruolo]`; `gente` `[destra, avanti, guarda a destra, guarda avanti, chi, abito, testa, mano, altra mano, gesto]`; `fare`; `premio`. Ruoli dei pezzi: `a` si prende, `b` si porta, `l` si lavora una volta, `fondo` sta sul fondo del mare.
- `giornate/posti.json`: dove sta ognuna. Lo scrive `GiornateTest` con `TRAPANI_GIORNATE=1` (quelle senza posto) o `TRAPANI_GIORNATE=id,id`: cerca intorno al punto `vicino` un terreno libero, in piano, con spazio davanti, e per le passeggiate la strada vera.
- `Momento` (i dati, puro), `Giornate` (il server: allestimenti, gente, racconti, scelte, messaggi che arrivano dopo), `PaginaGiornate` (l'app e i fogli).
- I testi sono in `trapani_mafia.giornate.<id>.*`, in tre lingue: `nome`, `che`, `fatto`, `frase.N`, `racconto.N`, `tappa.N`, `scheda.N`, `scelta.N`, `esito.N`, `dopo.N`.

`GiornateTest` controlla che ogni giornata abbia il suo posto libero, i suoi giorni, tutti i testi nelle tre lingue e una cosa da fare che si può finire.

I pezzi nuovi (leggii, vetrine, carri, altare dei pani, relitto, gozzo parato, archi di gara) li disegna `tools/gen_giornate.py`; i progetti sono in `art/blockbench/giornate/`. `FondaleBlock` è la famiglia di pezzi che stanno sott'acqua.

## Fonti

I fatti storici delle schede vengono dagli studi in `docs/studi/` e, per la Colombaia e Marausa, dalle pagine della Regione Siciliana. Le leggende sono dette come tali («si racconta»). Le persone che parlano, i dialoghi e i negozi sono inventati. Le cinque parole tunisine della Kasbah vengono dai frasari per viaggiatori e devono essere rilette da un parlante.

## Limiti

Niente di questo è stato visto nel gioco: le immagini sono fatte fuori, con i blocchi che il generatore mette davvero in quei posti.
