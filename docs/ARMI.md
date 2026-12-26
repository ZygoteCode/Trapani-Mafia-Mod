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

## La strada verso una licenza [AR-8, AR-9, AR-10, AR-11, AR-16]

Prezzi, giorni e orari in `armi/pratiche.json`; gli uffici aperti li dice `Uffici`. Chi sta dietro ai banchi è tenuto lì da `Custodi` (fase 27): sempre la stessa persona per lo stesso posto.

| passaggio | dove | quando | che cosa succede |
|---|---|---|---|
| esame | aula della sezione di tiro Passo Ginestra, fuori Paceco | mercoledì e venerdì 9-12:30 | ci si presenta alla commissione, ci si siede a un banco e il foglio arriva: venti domande, sedici giuste. Si prenota dal telefono o si paga lì. Chi non passa riprova dopo tre giorni |
| visita | qualunque medico della città al lavoro | orario di ambulatorio | la riga piccola del tabellone, tre suoni a destra o a sinistra, quattro domande. Finisce bene per tutti, con quello che serve sapere |
| licenza | Questura, ufficio licenze | feriali 9-12:30, martedì e giovedì anche 15-17 | si prende il numero, si presenta la domanda, si aspetta da due a quattro giorni, si torna a ritirare |
| polizza | telefono | sempre | si paga e basta |
| tessera e corso | sezione di tiro | martedì e giovedì 18-21, sabato 9-13 | la tessera in segreteria; il corso nella prima ora e mezza: sei passi con le figure, tre domande tutte giuste, e si rifà gratis |

- **Le domande** (`Domande`): 84 scritte a mano su regole, sicurezza, soccorso e buona condotta, le altre generate dalla tabella degli animali e dal calendario, così restano giuste quando quelli cambiano. Mai una su come funziona qualcosa.
- **Le tavole** dei 23 animali (`tools/gen_tavole_fauna.py`) sono le stesse nel manuale del telefono, nel foglio d'esame e nel tabellone appeso in aula.
- **I Carabinieri chiedono in giro** (`Accertamenti`): nei giorni della pratica uno di loro parla con un vicino vicino a casa di chi ha fatto domanda, e i vicini lo raccontano.
- **Quando è no** (`Pratiche.contro`): un divieto dopo una revoca, una condanna grave negli ultimi cinque cicli, una per fatti violenti negli ultimi due, un procedimento aperto. Dal telefono si scrive al Prefetto, che dice sì solo se le cose sono cambiate o sono vecchie. Nessuno può farla andare più in fretta.

## I luoghi [AR-12, AR-13, AR-14, AR-15]

### La sezione di tiro Passo Ginestra

Posto inventato in mezzo ai campi di via Citrolo, dove la mappa vera non ha niente e la casa più vicina è lontana (`city/terreni_nostri.json`, `TerreniNostri`, `SezioneTiro`): piazzale con gli ulivi, casa bassa anni Sessanta con sala, aula, stanza dei soci e deposito chiuso; dietro, sei corsie infossate tra due terrapieni, con le travi di traverso e il parapalle di terra. Con il modulo spento la sezione, il campo dei piattelli e le armerie non ci sono proprio: al loro posto resta la campagna, e un negozio qualunque.

**La linea** (`Linea`, `FoglioTiro`): corso fatto, tessera in tasca, si chiede una corsia al direttore. L'attrezzo della sezione arriva in custodia con cinque caricatori pieni e un numero di due cifre; resta in sezione, e chi esce se lo vede riprendere alla porta. Dieci colpi a foglio, dieci cerchi: il foglio con i buchi sta sul bordo dello schermo, poi si guarda con calma. I soci sparano nelle altre corsie, con le cuffie.

Il direttore fischia (`CESSATE IL FUOCO`) quando qualcuno passa la linea gialla, e ogni tanto per cambiare i fogli. Sono richiami: sparare dopo il fischio, sul foglio di un altro, girarsi con la bocca verso chi sta accanto, passare la linea. Al secondo la linea è chiusa fino a domani e resta scritto sul **quaderno di tiro** (telefono, app Documenti).

**La gara della domenica** (`Gare`, `Classifica`): 9:30-12, dieci colpi una volta sola contro nove soci che hanno una mano loro e una giornata sì o no. I primi tre portano a casa una coppa e una coccarda. Niente denaro, niente scommesse.

### Il circolo del piattello Ventobasso

Anche questo inventato, in mezzo ai campi (`CampoPiattelli`): cancello, piazzale, casa con il portico e i tavoli, cinque pedane e la fossa con tre macchine. Sabato 9-13 e 15-18, domenica 9-13. Serve una licenza e il proprio fucile a due canne: qui non si presta niente.

**Una serie** (`Piattelli`, `Volo`): venticinque piattelli, cinque per pedana. Si sale sulla pedana che brilla, si carica, si prende la mira: il piattello parte da solo un attimo dopo, a sinistra, dritto o a destra, sempre via da chi spara. Due colpi. Il volo è lo stesso per tutti gli schermi perché viene dal numero della serie. Una domenica di giugno c'è la **gara di primavera**, e poi si mangia tutti insieme.

### Le armerie

Tre, inventate: **Quattro Canneti** a Trapani, **del Ginepro** a Marsala, **Mandorlaia** ad Alcamo (`OurPlaces.armerie`, `Armerie`). Feriali 9-13 e 16-19:30. In vetrina c'è solo un giubbino arancione; il resto sta negli armadi blindati e nessuno mostra la chiave.

- Prima i documenti: senza la licenza giusta la pagina dice quale serve, e il tasto non c'è (`Vendita`). Chi ha qualcosa da denunciare lo denuncia prima. Tre in tutto, non di più, e un tetto anche alle scatole.
- Ogni vendita finisce nel **registro di carico e scarico**, un quaderno sul banco che si può leggere: numero, giorno, e il nome solo se è il proprio.
- Per tutti: cuffie e occhiali, giubbino ad alta visibilità, kit di pulizia.
- Un giorno ogni due cicli viene la Questura a contare: chiuso, e chi ci ha comprato riceve un messaggio.

**La pulizia** (`KitItem`): dopo una sessantina di colpi qualcosa può non partire. Si scarica, si mette nell'altra mano, si usa il kit.
