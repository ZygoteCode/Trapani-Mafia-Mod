# Droghe e dipendenze (fase 30)

Le dipendenze come le racconta un film maturo, non come le spiega un manuale: sostanze che non esistono, nessun mercato, nessuna istruzione, tutto il peso su quello che viene dopo e su come se ne esce. Viene dallo studio [DROGHE_DIPENDENZE.md](studi/DROGHE_DIPENDENZE.md) [DD]. Codice in `src/features/ombre`. **Niente di quello che è scritto qui è stato ancora visto nel gioco**: è provato con i test e con disegni fatti fuori.

## Regole che valgono ovunque

- **Niente di vero.** Nessuna sostanza reale, nessuna quantità, nessun modo di prenderla, nessun effetto sul corpo, nessun prezzo, nessun posto dove trovarla. Lo controlla `OmbreBaseTest.nothingOneCouldLearnFrom` su tutti i testi e i dati del modulo.
- **Nessun mercato.** Non si compra, non si vende, non si guadagna. Chi gioca non può spacciare, nemmeno per perderci.
- **Le organizzazioni non c'entrano con chi gioca**: nessuna missione, nessun grado.
- **Nessun minorenne** in una scena di uso, offerta o consegna.
- **Mai il gesto.** Una figura in ombra, il capo che si china, nero. Le pose ammesse sono sei (`Ripresa.POSE`) e un'altra non si può nemmeno scrivere nel file.
- **Ogni sì è una perdita**, sempre; chi chiede aiuto sta sempre meglio di chi non lo chiede.
- **I numeri veri** (centralini, emergenze) solo se verificati, con la data.

## Livelli [DD-1]

`shadows.level` in `config/trapani-mafia.json`, oppure `/trapani ombre livello …`, oppure il pulsante «Dipendenze» nella schermata che crea un mondo.

| livello | cosa c'è |
|---|---|
| `spento` | solo prevenzione e servizi: le scuole, il camper, chi ascolta |
| `racconto` (**com'è all'inizio**) | le persone, le famiglie, quello che fa lo Stato; se una sera qualcuno offre qualcosa, si può solo dire di no, in tre modi |
| `film` | si può anche dire di sì: uno stacco di due secondi, e poi tutto quello che viene dopo |
| `pieno` | come `film`, con un'inquadratura di quattro secondi; mai più dettagliata |

- `film` e `pieno` chiedono **due cose**: il secondo file della mod e un avviso letto da chi dichiara di avere diciott'anni (`shadows.noticeConfirmed`). L'avviso dice che cosa c'è e quali numeri veri si possono chiamare. Senza, valgono come `racconto`. Chi torna indietro se lo vede richiedere.
- Su un server decide il server. Con la modalità scuola del gioco il livello è sempre `spento`.
- La prima volta che si entra in una città con un livello diverso da `spento`, una riga dice di che cosa si parla, come si spegne, dove si trova una mano.
- Che cosa è permesso a ogni livello sta in una sola tabella, `Regole`; tutto il resto della fase chiede lì.

## Due file [DD-48]

`./gradlew ombreJar` prepara **«Trapani Mafia — Ombre»** (`trapani-mafia-ombre-<versione>.jar`, 18+): il catalogo inventato e le inquadrature, tre kilobyte. Da solo non fa niente. Il file principale non li contiene: `controllaJar`, che gira a ogni `assemble`, apre tutti e due i file e ferma tutto se si sono mescolati. I nomi inventati stanno solo lì, e un test controlla che nessun altro testo della mod li scriva.

## Il catalogo [DD-2]

Sei nomi in tre famiglie inventate per il gioco: la calma, la sveglia, la visione. Di ognuno si sa come si chiama, quanti secondi dura sullo schermo, quanti ne dura la caduta, quanto manca dopo, in che cosa è avvolto. **Il file non ha posto per altro**: con un campo in più viene rifiutato. I nomi sono stati cercati in rete e non risultano gergo di niente.

## Come si sta [DD-3, DD-4]

- **L'effetto** sale, resta poco, se ne va: la calma sbiadisce tutto e rallenta, la sveglia fa vedere solo quello che si ha davanti, la visione mescola i colori. **La caduta** dura più del doppio: buio ai bordi, passo lento, fame. Messi insieme, si perde sempre.
- **L'abitudine** cresce ogni volta e scende da sola di due punti al giorno, quattro con qualcuno che aiuta. Oltre i 30 si comincia a sentire la mancanza; oltre i 70 si trema.
- **Il no rafforza**: chi rifiuta diventa più fermo, e a chi è fermo l'abitudine si attacca meno.
- **Nessun vicolo cieco**: con il solo passare del tempo tutto torna com'era. Nessuno muore perché gli manca qualcosa. Provato con cento persone che vivono in cento modi.
- **Chi ricade perde il conto dei giorni, non quello che ha imparato**: un decimo, non di più [DD-22].
- Niente lampeggia: la cosa più veloce fa un giro in tre secondi, e un test guarda lo schermo tick per tick. Con `accessibility.reduceEffects` resta un segno piccolo in un angolo.

## Le inquadrature [DD-6]

Una scala con le cassette della posta, una panchina davanti alle isole, una stanza con la luce della strada che passa dalla persiana. In terra c'è sempre un telefono che si illumina: qualcuno sta chiamando. Con `Esc` la scena si lascia.

## Dove guardare nel codice

| cosa | classi |
|---|---|
| livelli e permessi | `Livello`, `Regole`, `Modulo`, `client/SceltaLivello` |
| catalogo | `Catalogo`, `ombre/modulo/catalogo.json` |
| come si sta | `Stato`, `Effetto`, `Ombre` |
| lo schermo | `client/Velo`, `client/Cinema`, `Ripresa`, `Riprese`, `ombre/modulo/riprese.json` |

Anteprime: `VeloTest` scrive i rettangoli, `python -X utf8 tools/preview_velo.py out.png calma strada.png` li stende su una strada.
