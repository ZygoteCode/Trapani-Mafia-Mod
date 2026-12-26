# Armi civili, licenze e caccia regolata (fase 29)

Un modulo intero che si può spegnere: licenze, uffici, termini, luoghi e conseguenze intorno a tre attrezzi che non si puntano mai contro nessuno. Viene dallo studio [ARMI_E_LICENZE.md](studi/ARMI_E_LICENZE.md) [AR] e si appoggia a tutto il resto della mod; niente si appoggia a lui. Codice in `src/features/armi`. **Niente di quello che è scritto qui è stato ancora visto nel gioco**: è provato con i test e con disegni fatti fuori.

## Regole che valgono ovunque

- **Mai contro qualcuno.** Con una persona o l'animale di qualcuno davanti alla bocca, entro una volta e mezza la portata e senza un muro in mezzo, la sicura è inserita e non parte niente (`Sicura`, `Bersaglio`). Lo si vede sullo schermo prima di provarci.
- **Niente di vero.** Nessun modello, nessun produttore, nessuna misura; niente su come si fabbrica, si modifica o si procura qualcosa. Le cifre sono in `armi/catalogo.json`, inventate. Lo controlla `ArmiBaseTest.nothingOneCouldLearnFrom`.
- **Le organizzazioni non c'entrano.** Non ne hanno, non ne comprano, non ne vendono. Non esiste un mercato clandestino: esiste l'armiere con il registro.
- **Il terreno resta com'è.** Un colpo alza polvere e basta.
- **Chi controlla guarda nel suo registro.** Un documento è un dato di chi gioca, non un oggetto: la copia su cartoncino si può perdere, prestare o fotocopiare senza che cambi niente.

## Interruttori [AR-1]

`weapons` in `config/trapani-mafia.json`, oppure `/trapani armi <parte> true|false`, oppure `/trapani armi livello spente|caccia_e_tiro|complete`, oppure il pulsante in basso a destra nella schermata che crea un mondo.

| chiave | parte | alla prima partenza |
|---|---|---|
| `enabled` | tutto il modulo | acceso nello sviluppo, **spento nella mod pubblicata** finché qualcuno non lo accende |
| `hunting` | caccia | sì |
| `range` | tiro a segno e piattelli | sì |
| `gunShops` | armerie | sì |
| `holsters` | foderi degli agenti | sì |
| `protections` | protezioni | sì |
| `harmToPeople` | danno alle persone | **no**; si scrive solo a mano, nessun livello lo tocca |
| `schoolMode` | — | no; con questa o con quella del gioco non c'è niente del modulo |
| `soundPercent` | volume dei colpi | 100; con gli effetti ridotti mai più di metà |

Se un operatore accende `harmToPeople` (server di soli adulti), chi mira a qualcuno commette il reato più grave che c'è, perde licenze e armi e non viene mai ricompensato.

## Gli attrezzi [AR-2, AR-7]

Pistola e carabina per la carta, fucile a due canne per i piattelli e la campagna; quella di servizio resta nel fodero e non è un oggetto. Disegni nostri (`tools/gen_armi.py`): noce, un anello rosso corallo, un ramo d'ulivo inciso dove un costruttore metterebbe il nome.

- **Tasto destro** tenuto: si mira. Il respiro muove la vista, fermo dopo un secondo, di nuovo largo se si aspetta troppo.
- **Tasto sinistro**: parte. La vista salta e torna giù piano.
- **R**, o tasto destro da scarico: si ricarica. Le due canne si aprono, i colpi entrano uno alla volta, i bossoli vuoti cadono ai piedi e si raccolgono. Pistola e carabina cambiano il caricatore.
- **Accucciati e tasto destro**: dentro la custodia, sempre, e scarica; fuori dalla custodia, solo dove si può.
- Le scatole hanno un numero e si consumano. Il caricatore si riempie a mano, un clic per colpo.

`Carica` è quello che ogni attrezzo porta con sé: matricola, colpi, bossoli, custodia. `InMano` sono le mani, `Sparo` il colpo, `Rumore` chi lo sente.

## I suoni [AR-6]

Tonfi, non scoppi: rumore filtrato con inviluppi (`tools/gen_suoni.py`). Da lontano, o con qualcosa sulle orecchie, resta solo la parte bassa; in campagna si sentono fino a 420 blocchi, dal poligono quasi niente. `tools/collauda_suoni.py` ne disegna gli spettrogrammi.

## Documenti [AR-4]

App **Documenti** del telefono: la patente e, con il modulo acceso, le carte di chi caccia e di chi tira.

| documento | vale | a che serve |
|---|---|---|
| abilitazione venatoria | sempre | l'esame, una volta sola |
| certificato medico | 14 giorni | per chiedere una licenza |
| porto di fucile per uso caccia | 140 giorni (cinque cicli per cinque anni) | caccia e piattelli |
| porto di fucile per uso sportivo | 140 giorni | poligono e piattelli |
| nulla osta all'acquisto | 7 giorni, una cosa sola | armeria |
| idoneità al maneggio | 28 giorni | usare le armi della sezione |
| tessera del tiro a segno | 28 giorni | entrare |
| tesserino venatorio | fino a fine gennaio | un giorno, una crocetta |
| polizza | 28 giorni | senza non si esce |
| carta di trasporto | 28 giorni | casa e poligono |

Chi viene in possesso di un'arma la denuncia entro tre giorni (`Documenti.Detenuta`).

## Chi può portare che cosa [AR-5]

`ChiPuoPortare.verifica` è la tabella che guardano tutti: l'agente al posto di blocco, l'armiere, il direttore di tiro, la guardia. Per strada scarica e in custodia, con la licenza; fuori dalla custodia solo dove si usa, da chi ha le carte, all'ora giusta. `LicenzeTest.neverReadyInTheStreet` prova ogni attrezzo in ogni luogo.
