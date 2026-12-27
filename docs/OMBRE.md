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

## La serata, e il no [DD-7]

Un venerdì o un sabato, dopo le dieci, quando si è fuori con la comitiva o vicino a un gruppo in via Torrearsa o sul lungomare: otto volte su cento. Uno si avvicina e parla piano. **Si può dire di no in tre modi**: secco, ironico, sincero. Tutti e tre danno fiducia e fermezza, nessuno fa perdere un amico; a chi ha ammesso di avere paura, una volta su tre, il giorno dopo arriva un messaggio: «L'ho buttata».

- Mai davanti a una chiesa, vicino a una scuola, a un parco giochi, a un ospedale, a un cimitero; mai nei giorni di memoria, delle feste solenni e dei morti; mai se c'è un minorenne a portata di voce.
- Dove si può dire di sì (`film`, `pieno`), chi l'ha detto **viene cercato**, dalla stessa persona, ogni sera, sempre più spesso. Ogni no dimezza le visite, dopo tre non viene più nessuno.
- Per vederla subito: `/trapani ombre prova serata`.

## Che cosa costa [DD-8, DD-9, DD-10, DD-11]

- **Nessun prezzo, da nessuna parte.** La mattina dopo nel portafoglio manca qualcosa: niente la prima volta, poi da venti a novanta euro, un quinto in più ogni tre volte. Se non basta, ha pagato un conoscente e li rivuole entro tre giorni; se non arrivano perde la pazienza, e il Fondo antiusura si fa avanti prima di chiunque altro. Si restituisce dall'app «Aiuto».
- **Il mastro** se ne accorge: mezza paga e una parola, poi un giorno a casa, alla terza volta in dieci giorni ti manda via, e gli dispiace. Dopo quattordici giorni puliti si bussa, e il grembiule è dove l'avevi lasciato (il grado resta).
- **Chi ha in mano la vita di altri non comincia nemmeno il turno**: 118, ospedale, Vigili del fuoco, forze armate, guardia giurata, autisti, corrieri, vigili urbani, raccolta dei rifiuti (`core/Lucidita`).
- **A casa** lo vedono prima di te: dopo tre giorni la mamma chiede, dopo sette chiama ogni sera, dopo quattordici è sotto casa con una teglia, dopo ventuno c'è una cena con tutti intorno al tavolo. Si può ascoltare o alzarsi: la sedia resta lì. Dopo ognuna, una riga dice dove trovare aiuto. Se smetti, respirano.
- **Il quartiere** racconta di averti visto stare male, con la credibilità di tutte le voci. Mai da chi, mai che cosa.

## Quando va male [DD-12, DD-13]

- **Può essere qualsiasi volta, anche la prima**: quattro su cento, sempre. Due volte in due giorni, con poche forze, mentre si sta ancora cadendo: molto di più, fino a sessanta. Nessun testo dice mai che una volta sola non fa niente.
- **Il corpo avvisa.** Quaranta secondi prima si apre da sola una pagina con due tasti: «Chiama il 118», «Chiama casa». Chi chiama subito vede arrivare l'ambulanza prima di cadere.
- **Poi si è a terra**, e vale tutto quello che c'è dalla fase 27: chi passa si ferma, telefona e resta; se non c'è nessuno la chiamata parte da sola. Chi soccorre usa una «fiala di soccorso», e il gioco non dice altro.
- **Quasi tre minuti da soli** e il malore diventa grave: tre giorni di ricovero invece di una notte.
- **Nessuno muore a schermo.** Dopo un malore grave c'è uno schermo nero, una volta: «Per un momento, qui, la storia finiva. È un gioco, e qualcuno l'ha riaperta. Fuori non succede.»
- **La mattina** una dottoressa con due bicchieri di tè fa una domanda, una volta sola: vuole un appuntamento? Sì o non adesso, e la porta resta aperta. Il soccorso non costa niente; il mastro ha saputo, e per due giorni ti manda a riposare senza segnarlo.

## L'app «Aiuto» e la Linea Ascolto [DD-3, DD-19, DD-20]

Sul telefono, a ogni livello, anche a scuola (dove non c'è «Come stai»). Chi la apre quando non sta bene trova prima una cosa sola da fare.

- **Parlare con qualcuno**: i numeri **veri**, da `ombre/servizi.json`. Uno compare solo con `verificato: true` e il giorno del controllo, e la pagina scrive quel giorno. Il 27 dicembre 2026: 112, numero verde nazionale per le dipendenze 800 940 789, Telefono Verde Droga 800 186 070. Il Telefono Verde Alcol sta nel file ma non si vede, perché nessuno l'ha ancora ricontrollato. **Vanno riguardati a ogni rilascio.**
- **Dove sono i servizi**: il SerD, con «Portami». Il comune è vero, la via e gli orari sono un'ipotesi del gioco, ed è scritto.
- **Un amico sta male**: chiama, resta con lui, parlagli, fai venire chi arriva. A chi soccorre si dice la verità.
- **Linea Ascolto Drepano**: inventata, tra i contatti, dalle 17 a mezzanotte. Una voce calma, tre domande, tre risposte ciascuna e nessuna sbagliata: ventisette strade, tutte finiscono con una mano tesa e con i numeri veri.

## I suoni [DD-4, DD-6]

Nove, fatti dal niente con `tools/gen_suoni.py`: per l'inquadratura stoffa, un respiro, un tonfo e un telefono che vibra; per i tre veli un ronzio diverso ciascuno; per la caduta un vento basso. La musica del gioco tace. Con gli effetti ridotti non si sente niente di tutto questo.

## Quello che si trova per terra [DD-5]

Il sabato e la domenica mattina, dove la sera prima c'era gente: una scatola di latta, una busta, un fazzoletto annodato. Si chiama il 112 e si resta lì, si porta a una pattuglia, o si lascia dov'è. **Non è un oggetto del gioco**: è un numero scritto accanto a chi lo porta (`Tasca`), quindi non si può vendere, regalare, buttare, mettere in un baule. Un test controlla che il modulo non dia mai un soldo a nessuno.

## L'equilibrio [DD-46]

`SimulatoreTest` fa vivere diecimila persone per tre mesi di gioco con le regole vere: chi dice sempre no, chi ogni tanto, chi sempre di più, chi si ferma con una mano, chi ricade. **Nessuna strada con un sì è migliore in niente** (soldi, affetto, forze, tempo, lavoro) e chi chiede aiuto sta sempre meglio di chi non lo chiede. Il grafico: `python -X utf8 tools/preview_equilibrio.py out.png`.

![Quattro grafici: soldi, affetto, forze, ore perse](../reports/equilibrio-dipendenze.png)

## Le inquadrature [DD-6]

Una scala con le cassette della posta, una panchina davanti alle isole, una stanza con la luce della strada che passa dalla persiana. In terra c'è sempre un telefono che si illumina: qualcuno sta chiamando. Con `Esc` la scena si lascia.

## Dove guardare nel codice

| cosa | classi |
|---|---|
| livelli e permessi | `Livello`, `Regole`, `Modulo`, `client/SceltaLivello` |
| catalogo | `Catalogo`, `ombre/modulo/catalogo.json` |
| come si sta | `Stato`, `Effetto`, `Ombre` |
| la serata | `Serata` (regole), `Compagnia`, `PaginaSerata` |
| il giorno dopo | `Conti`, `Domani`, `Richiami`, `Mastro`, `Pensieri`, `Casa`, `PaginaCasa` |
| il malore, la mattina dopo | `Allarme`, `Malore`, `PaginaMalore`, `sanita/Malori` |
| la linea | `Linea`, `Centralino`, `PaginaLinea` |
| i numeri veri | `Elenco`, `ombre/servizi.json` |
| quello che si trova | `Ritrovati`, `Tasca`, `tools/gen_ombre.py` |
| l'app | `Aiuto`, `PaginaAiuto`; quello che si tiene di ognuno: `Taccuino` |
| lo schermo | `client/Velo`, `client/Cinema`, `Ripresa`, `Riprese`, `ombre/modulo/riprese.json` |

Anteprime: `VeloTest` scrive i rettangoli, `python -X utf8 tools/preview_velo.py out.png calma strada.png` li stende su una strada.
