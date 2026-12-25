# Le parrocchie, gli avanzi (fase 23 [CC], 25 dicembre 2026)

La prima parte (messe, campane, clero, giorni grandi, feste di rione, dispensa, oratorio, notti fredde) è in [EVENTS.md](EVENTS.md#le-chiese-e-i-giorni-grandi-v0110-fase-23). Qui c'è quello che mancava. Le persone sono tutte inventate; dei riti non si mostra niente; niente di quello che si dice o si dà cambia la giustizia o le organizzazioni. Niente è stato visto nel gioco.

## Il portone e il galateo [CC-2]
- `Messe.portone` (puro): mattina 7:30-12:30 e pomeriggio 16:30-20; mezz'ora prima di ogni messa e fino a quando sono usciti tutti; intorno alle cerimonie; tutto il Venerdì santo; la notte delle veglie. Le chiese senza parrocchia 9-12 e 17-18:30. Orari nostri, verosimili.
- `Galateo`: di chi è una porta si sa dall'edificio della mappa (59 chiese su 60 di Trapani città). Chi è fuori trova chiuso; chi è dentro esce quando vuole; il sacrestano del giorno ha la chiave. Le ante si chiudono dietro l'ultimo e si aprono quando la gente arriva a messa. Dentro: passo più lento del 28%, niente corsa, niente colpi, telefono muto (`PhoneService.SILENZIO`), musica ferma, saluti sottovoce.
- Un museo in una chiesa (Sant'Agostino) segue i suoi orari, non questi.

## L'ufficio, i compari [CC-4]
- `Pratica` (puro), `Segreteria`: nelle ore d'ufficio il parroco apre la pratica; un giorno se il battesimo è stato in città, tre se bisogna scrivere lontano; il telefono avvisa; si firma e si lascia, se si vuole, un'offerta che va alla dispensa. Nessuna tariffa.
- Il certificato serve a fare da padrino o madrina: lo chiede una famiglia che ti vuole bene (affinità 35), due giorni prima del battesimo o della cresima. Da allora si è **compari**: a Pasqua e a Natale c'è un vassoio per te. Oppure parte per posta per un cugino lontano.

## Ascoltare e aiutare senza farsi vedere [CC-14, CC-19]
- `Ascolto` (puro), `CentroAscolto`: un percorso alla volta, a passi; chi arriva tardi non perde il suo. Una bolletta si paga per intero solo se in un anno (28 giorni) non si passano i 150 euro.
- `Fragilita` (puro): da 0 a 100 per famiglia, da quello che entra, dalle teste, dall'età, dall'inverno, e da due settimane storte che possono capitare a tutti. Sul censimento di prova: 13% delle famiglie d'estate, 17% d'inverno, mai più del 25% nello stesso riquadro di città.
- `Discreto`: chi è in difficoltà lo lascia capire chiacchierando. Dieci euro in mano offendono, un caffè no; dirlo al parroco fa arrivare un pacco e per nove giorni quella casa è seguita. Nessun ringraziamento.
- `Sospeso` (puro): cinque euro nel barattolo di un banco; al massimo dodici; ne escono da uno a tre al giorno secondo le famiglie intorno.

## Il foglio della settimana [CC-48]
`FoglioSettimana`: i lutti (nome e ora, nient'altro), due messe per i defunti di famiglie del quartiere, una nascita, che cosa si cerca. In bacheca e, la domenica, sul telefono di chi va in quella parrocchia.

## Il cimitero [CC-32]
`civic/CuraTombe`: con la mano vuota si pulisce il marmo; con un fiore se ne lascia un vaso (`fiori_tomba`, Blockbench) che dopo una settimana viene tolto. Le tombe non hanno nome. La domenica dalle 15 alle 16:45 una trentina di persone cammina nei viali.

## Il calcio balilla vero [NC3-116]
- `usi/calcetto/Calcetto` (puro): campo di 120 per 68 centimetri, aste 1-2-5-3, sponde, tiri; la palla ferma riceve una spinta dopo meno di un secondo. Tutto il tavolo sta in un numero di sessanta bit, uno al tick per giocatore.
- `CalcettoGioco`: la partita gira sul server; un secondo giocatore prende il posto del ragazzo. `CalcettoScreen`: `textures/gui/calcetto/campo.png`, da `tools/gen_calcetto.py`.
- Misure su 320 partite: chi gioca meglio vince il 98%, a pari bravura 44%, una partita dura tre minuti e mezzo.

## Le giornate
Quarantuno giornate nuove in `giornate/momenti.json` ([GIORNATE.md](GIORNATE.md)). Alcune sono **catene**: `se` può dire `dopo:<giornata>` (solo dopo che qualcuno l'ha finita, da un giorno almeno) e `non:<giornata>`, uniti da `+`; `nozze` e `lutto` valgono quando quel giorno qualcuno si sposa o è mancato. Quello che è finito resta scritto nel mondo (`giornate_finite`).

## Prove
`DiscretoTest`, `CaritasTest`, `MesseTest.theGreatDoor`, `CalcettoTest`, `GiornateTest` (posti, catene, nessuno in piedi sui tavoli).
