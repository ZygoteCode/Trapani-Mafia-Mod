# Le botteghe, la sera e la notte (fase 22 [CO])

Le regole pure stanno in `usi/quartiere`, `usi/sera` e `realestate/bottega`; la parte del server nelle classi `Quartiere`, `Banco`, `Serate`, `Locali`, `Centro`, `Sportelli`. Niente è stato visto nel gioco: le immagini sono disegni fatti fuori.

## Le serrande
- **Orari** [CO-1…CO-9]: `world/guide/Bottega` (v0.11.0). Chi ci lavora li segue e si dà il cambio: `residents/sim/Turni` (fase 33, [NPC_SIMULATION.md](NPC_SIMULATION.md)).
- **Che c'è dietro una serranda senza nome** (`Serrande`, 25 dicembre 2026): poco meno di metà delle serrande abbassate della città nasconde una bottega di uno di undici mestieri, le altre un garage. Negli orari del mestiere la serranda lascia il posto a una vetrina larga tre blocchi (`bottega_aperta_*`, `tools/gen_vetrine_aperte.py`); quando chiude, la serranda torna com'era (`SetUps`). Vale anche per i paesi, dove quali restano chiuse lo dice la demografia.
- **Gli anni** (`Ricambio`): un anno è un ciclo di 28 giorni. In centro chiudono circa cinque botteghe su cento e riaprono 32 vuote su cento; fuori 3,5 e 42. Sei giorni prima di chiudere c'è la liquidazione, sei giorni prima di aprire il foglio sulla serranda. I numeri sono di gioco.
- **L'affitto commerciale** (`Contratto`, `Locali`): sei anni e altri sei, recesso con sei mesi di preavviso, come dice la legge 392 del 1978; tre mesi di deposito; se il proprietario non rinnova (una volta su sei) avvisa un anno prima e paga diciotto mesi di canone per l'avviamento. Da 8 a 14 € al metro al mese in città, da 4 a 6 nei paesi, in scala di gioco. Otto mestieri tra cui scegliere; i clienti all'inizio sono pochi.
- **Il centro commerciale** (`Periferia`, `Centro`): «Quattro Venti e Mezzo» è un nome nostro, in un capannone che sulla mappa non ha nome. La domenica e sotto Natale le botteghe del centro prendono il 12% in meno.

## Le quindici botteghe di quartiere
`commercio/quartiere.json`: nome, chi la tiene, che cosa vende, che cosa fa su ordinazione, quanti giorni ci vogliono, quante prove. I giorni contano solo quando la bottega è aperta. Gli ordini restano nel mondo salvato. Dopo un mese dalla data la giacenza si paga.
- `Vista`: le lettere chieste sono quelle disegnate davvero sulla tabella. `Rigattiere`: cinque cose a settimana, ciascuna con la sua storia; compra al 40% del nuovo. `Scolastica`: settembre, cinque ragazzi, tre pile, una giusta.

## La vita di una bottega
- `Giornata`: 25 minuti prima spazza, il lunedì e il giovedì riceve la merce, ogni tanto sta sulla porta, dopo la chiusura conta la cassa.
- `Abituali`: cinque clienti fissi per bottega; la pazienza sui prezzi va dal 3 al 30%.
- **Chi non paga** (`Banco.tasca`): il bottegaio vede sempre. Si può rimettere a posto e chiedere scusa, o scappare: niente resta in tasca, si è denunciati per taccheggio e non si entra più per un ciclo. Nella modalità scuola la voce non c'è.
- `CommercioLibero`: il giorno 20 del ciclo; la riuscita, da 0 a 100, fa chiudere fino al 45% di botteghe in meno l'anno dopo (`Locali.insieme`). Nessun premio in denaro.
- `GiroFornitore`: dalle 4:30 alle 8, tranne la domenica.

## La sera
`commercio/sera.json` e `Posti`: dove e quando. `Serate`: chi c'è, la musica, i fogli.
- **Locali**: «Il Gatto Astemio», «La Terza Sedia», «Zero a Zero», inventati; dalle 18:30 all'una, alle due il venerdì e il sabato. Chinotto per tutti.
- **Il patto sulla musica** (`Rumore`): due umori da 0 a 100, chi abita e chi lavora; ogni serata di musica pesa sull'uno o sull'altro. Senza patto chi abita arriva a 86 e dai muri pendono le lenzuola. Ascoltare toglie 9 punti; una proposta passa se tutti e due restano sotto 52. I veri limiti in decibel non si usano.
- **Freccette** (`Freccette`): 301 esatto; la mano è più ferma tra 1 e 2 secondi. Il conto lo fa il server.
- **Giorni di silenzio**: nei giorni della memoria e della Settimana Santa non c'è niente di tutto questo.

## Prove
`QuartiereTest`, `VitaDiBottegaTest`, `SeraTest`, `RicambioTest`; sulle strade vere `CaseInCittaTest` (le vetrine al posto delle serrande, le quindici botteghe, i posti della sera).
