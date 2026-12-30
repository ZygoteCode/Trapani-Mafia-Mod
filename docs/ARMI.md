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
| `harmToPeople` | danno alle persone | **no**; si scrive solo a mano nel file: nessun livello lo tocca, nessun comando lo accende |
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

## Casa, viaggio, famiglia [AR-17, AR-18, AR-19, AR-20, AR-21]

**La denuncia** (`Licenze.denuncia`): entro tre giorni, allo sportello della Questura o a un carabiniere al lavoro in una stazione. Ricevuta con numero, nome e giorno. Il telefono lo ricorda gli ultimi due giorni; in ritardo c'è un verbale, e basta, se ci si presenta da soli.

**Sotto chiave** (`Custodia`): l'armadietto verde (tre attrezzi, otto scatole) e la cassaforte dietro al quadro (solo quella corta, quattro scatole) si comprano in armeria e si mettono in casa propria. Con qualcosa in mano si ripone, a mani vuote si apre la pagina. Chi non è il padrone di casa non ha la chiave; pieno, non si smonta.

Ogni mattina qualcuno ha notato quello che è rimasto fuori, in casa o in macchina: la prima volta lo dice, la seconda lo dice più forte (e di più se in casa ci sono bambini), dalla terza una volta su due non c'è più. Allora c'è una denuncia per omessa custodia, e dopo cinque-nove giorni i Carabinieri la ritrovano: è in deposito alla Questura.

**In macchina**: accucciati e tasto destro sulla propria utilitaria o sul fuoristrada, e la custodia va nel baule; a mani vuote si riprende. Al **posto di blocco** del martedì e del sabato guardano anche lì (`Controllo`, `PostoDiBlocco.ALTRI`): in regola, buonasera; se no `Provvedimenti` dice che cosa succede.

| che cosa non va | conseguenza |
|---|---|
| attrezzo da tiro senza carta di trasporto | verbale |
| fuori dalla custodia | verbale, licenze ferme una settimana |
| licenza scaduta | verbale, in deposito finché non si rinnova |
| non denunciata in tempo | reato di gravità 1, in deposito finché non si mette in regola |
| licenza sospesa | reato di gravità 3, in deposito, licenze ferme un ciclo |
| senza licenza, o non a nome proprio | reato di gravità 3, non torna più |

I reati arrivano **a piede libero** (`JusticeService.denuncia`): nessuno insegue nessuno. Dopo cinque giorni il giudice decide sulle carte: decreto penale, una multa da pagare alla posta, e resta nel casellario.

**Il fucile del nonno** (`Nonno`): una famiglia che si conosce svuota un armadio. In fondo, in una coperta, c'è il fucile, con una fotografia. Chiedono consiglio: si denuncia entro tre giorni, poi va in armeria, o alla Questura che lo distrugge, o a chi ha una licenza. Se nessuno risponde ci pensano da soli, un po' più tardi. Se qualcuno dice di rimetterlo a posto, lo trovano i Carabinieri. Nessuno ci guadagna niente: resta la fotografia da appendere.

**Il prestito** (`Prestito`): ogni due cicli circa un amico che prende le cose alla leggera offre il suo, o chiede di tenerglielo fino a domani. Non si presta. Chi dice di no e spiega perché ha un amico che ci pensa; chi dice di sì la mattina dopo ha un messaggio della stazione, una denuncia e la licenza ferma.

## La campagna [AR-22, AR-23, AR-24, AR-45]

**Gli animali** (`Selvatici`, `SelvaticoEntity`, `tools/gen_selvatici.py`): venti specie a facce libere, disegnate da noi, che vivono nella campagna **anche con il modulo spento**. Chi c'è dipende dal terreno vero (ulivi, bosco, macchia, stoppie, prato, pietre), dal mese e dall'ora: i tordi e il pettirosso d'inverno, la quaglia e l'upupa d'estate, il riccio di notte e mai in gennaio. Quelli delle saline c'erano già.

- Guardano, ascoltano, vanno via: ognuno alla sua distanza, minore per chi si accuccia e sta fermo. Chi li ha già spaventati una volta li vede partire prima.
- La quaglia parte quasi sotto ai piedi, la beccaccia fa lo slalom, i conigli spariscono in un buco, il gheppio resta fermo nel vento, il riccio fa la palla, l'istrice prima avverte.
- Tredici versi, sintetizzati, uno per chi ce l'ha.
- Al massimo 34 in tutto, solo vicino a chi gioca (`fauna.enabled` li spegne).

**Dove si può** (`Zone`): non nelle riserve, con i confini veri di OpenStreetMap (`armi/riserve.json`, `./gradlew importRiserve`: Zingaro, Saline, Cofano, Stagnone, Bosco di Alcamo, Angimbè, Foce del Belice, Preola, Pantelleria, più Capo Feto e Grotta di Santa Ninfa come cerchi), non in paese, non a meno di 100 blocchi da una casa o di 50 da una strada. Sono le distanze della legge: in provincia resta libero il 40-70% della campagna, a seconda del comune. Lungo i confini, ogni 80 passi, c'è la tabella sul palo (`Tabelle`).

**Quando** (`Calendario`, `armi/calendario.json`): da settembre a gennaio, cioè dal giorno 19 del ciclo al giorno 0; lunedì, mercoledì, giovedì, sabato e domenica, tre a scelta; da un'ora prima dell'alba al tramonto. Ogni specie ha la sua finestra e i suoi limiti, che cambiano per ambito: coniglio più corto nel TP2, Egadi solo per chi ci abita e senza beccacce, quaglie e tordi, Pantelleria chiusa.

**Il tesserino** (`Tesserino`): si ritira allo sportello di un Comune (a Trapani, la sala a sinistra dell'ingresso di Palazzo D'Alì) con la licenza in mano. Una crocetta prima di uscire, al massimo tre a settimana; a fine gennaio torna bianco.

**L'app Caccia**: se qui e adesso si può e perché no, gli orari, le specie aperte con quello che è stato preso, il calendario a strisce, la mappa delle zone attorno, il tesserino.

## Le uscite [AR-25, AR-26, AR-27, AR-43]

**La mattina con quelli della sezione** (`Mattina`, `Uscite`, `armi/uscite.json`): in quattro giorni della stagione, la sera prima dopo le cinque, un messaggio invita chi ha licenza, tesserino e assicurazione. Alle quattro e mezza «siamo sotto casa» (un tasto nell'app Caccia) o ci si va da soli: Buseto Palizzolo, Custonaci, Salemi, Gibellina o Salaparuta. Davanti al bar tre soci con la tazzina; si parla con loro, si può offrire il giro (4,80 €), poi «Si va». Si riceve un termos da quattro tazzine e il cane; il navigatore porta al proprio posto, a qualche centinaio di blocchi, gli altri tre aspettano ad almeno sessanta. A mezzogiorno è finita, o prima se si vuole; si può farsi riportare a casa. Chi ha una madre nel gioco riceve un messaggio alle undici e mezza, e se arriva in tempo si siede a tavola.

**Il cane** (`Cane`, `CaneEntity`): un cirneco a facce libere. Cerca a destra e a sinistra davanti a chi accompagna, si ferma con una zampa alzata entro tredici blocchi da qualcosa che si può cacciare, va a prendere quello che è nell'erba (fino a settanta blocchi) e lo posa ai piedi. Una mano sulla testa e si siede. In macchina sparisce nel baule, in paese resta a casa. Saitta è prestata; dopo tre mattine uno dei suoi cuccioli è di chi gioca, con un nome a scelta fra sei. Il fischietto lo chiama; accucciati, lo manda a casa.

**Il carniere** (`Carniere`): quello che cade resta nell'erba due minuti. Raccogliendolo si scrive da solo sul tesserino della giornata e diventa un incarto con il nome della specie; volpi e gazze si segnano e basta, perché non si mangiano. Fuori da un posto, da un'ora, da una specie permessa, oltre il numero del giorno o senza squadra per volpe e cinghiale, diventa un **fagotto senza nome**: in cucina non serve a niente, e a un controllo racconta tutto da solo.

**In cucina** (`Tavola`, `cucina/cacciagione.json`): coniglio in agrodolce, tordi in umido (vale ogni incarto di penna), busiate al ragù di cinghiale. Le ricette stanno nel quaderno solo con la caccia accesa. Si mangia o si regala; nessun negozio compra o vende niente di tutto questo.

**Gli altri** (`Altri`): nei giorni aperti qua e là qualcuno aspetta vicino a un muretto, con il fucile aperto sul braccio, sempre dove si può. Si sentono fino a 420 blocchi, sordi, più spesso nella prima ora e mezza di luce; con qualcuno entro 45 blocchi tacciono.

**La battuta in squadra** (`Battuta`, `Squadra`): tre giorni della stagione, uno per la volpe (campagna di Trapani, verso Fulgatore) e due per il cinghiale (Buseto Palizzolo, Salemi). Ci si iscrive entro la sera prima, perché la lista va in Regione; da sei a trentacinque persone.

| ora | che cosa |
|---|---|
| 5:12 | ritrovo; il caposquadra legge le cinque regole, si firma, tutti in arancione (se manca, presta un giubbino) |
| 6:30 | alle poste, nove, una ogni 48 blocchi: un paletto e due nastri che chiudono un settore di 38 gradi per parte |
| 7:00 | il corno: tre volte passa qualcosa, spinto da quattro battitori con i cani |
| 9:12 | tre note di corno: fine. Per il cinghiale parti uguali, uno o due incarti a testa |

Sparare fuori dal corno, fuori dai nastri o lontano dalla posta, lasciare la posta per più di dieci secondi dopo il richiamo, girare con il fucile carico: si va alla macchina, e niente battute fino alla stagione dopo. Volpi e cinghiali fuori da una squadra sono bracconaggio.

**La sospensione** (`Sospensione`): due anni su cinque, dopo l'apertura, un tribunale ferma il calendario per due o tre giorni di gioco. La Gazzetta lo scrive, il telefono avvisa, il tesserino non vale, uscite e battute saltano; poi un nuovo decreto riapre. È quello che in Sicilia è successo davvero più di una volta.

## Vigilanza e giustizia [AR-28, AR-29, AR-30, AR-31, AR-32]

**Che cosa è reato e che cosa è un verbale** (`Reati`, `armi/vigilanza.json`): la divisione è quella degli articoli 30 e 31 della legge 157/1992. Stagione o giorno chiuso, specie protetta, riserva, veicolo, richiamo, licenza che manca: denuncia, licenze ferme da una a quattro settimane, a volte l'attrezzo in deposito. Fuori orario, giornata non segnata, polizza o tesserino che mancano, un fagotto senza cartellino: verbale alla posta. Per un fatto solo si scrivono al massimo due denunce e un verbale. Nessuno viene inseguito: dopo cinque giorni decide un giudice sulle carte. In paese no: lì vengono le pattuglie, come per ogni altro reato.

**Le guardie** (`Vigilanza`): due divise del Corpo forestale e il loro fuoristrada verde. Vengono in due casi.

- **Qualcuno ha chiamato.** Dopo un colpo che non era in regola conta chi c'è: le case entro 170 blocchi, chi caccia lì attorno, chi passa. Con qualcuno arrivano dopo un minuto; senza nessuno, no, ma i bossoli restano e valgono come **elemento** per quattro settimane.
- **È il loro giro.** Al massimo una volta al giorno, di più nell'ultima settimana di stagione e di notte. Con il fucile in custodia non si fermano nemmeno.

Leggono una riga per ogni cosa: licenza, tesserino, polizza, giorno e ora, crocetta, posto, carniere. Chi se ne va prima riceve tutto per posta, più dieci minuti di vergogna e un verbale per non essersi fermato. Ogni tre controlli andati bene la città lo sa.

**Le guardie volontarie** (`Volontari`, `Verifica`): si chiedono nell'app Caccia, con la fedina pulita e l'esame passato; il Prefetto firma dopo tre giorni. Nei giorni aperti, tra le 5:30 e le 11, si prende servizio: tre persone da raggiungere (il navigatore porta da chi aspetta nella campagna), i documenti in mano, otto risposte possibili. Quattro volte su dieci è tutto in regola. Rimborso della benzina, niente paga; una condanna toglie il decreto.

**Il richiamo** (`Frodo`): da agosto, in qualche notte, una scatola nella stoppia fa il verso della quaglia, sempre uguale. Vicino c'è qualcuno con un debole per le scorciatoie. A chi si avvicina scappa; chi resta lontano e chiama il **1515** (in rubrica) lo fa trovare. La scatola si può spegnere, o portar via: in tasca è un reato.

**La perquisizione** (`Perquisizione`): con almeno tre elementi un magistrato firma, e due mattine dopo due carabinieri suonano a casa tra le 8 e le 11:30. Guardano quello che è stato dichiarato e dov'è. Quello che è al suo posto resta; il resto va in deposito e nel verbale. Si può restare, leggere, chiamare un avvocato (la multa scende di un quinto). Se in casa non c'è nessuno si fa davanti a due testimoni. Fuori, due vicini guardano.

**La revoca** (`Revoca`): la prima condanna in questa materia sospende per un ciclo, la seconda revoca; una violenza revoca subito. Tre giorni per lasciare tutto all'ufficio licenze, dove resta in deposito; poi vengono a prenderlo loro. Dopo tre cicli si può rifare domanda, dall'esame.

**Le indagini** (`Indagini`, `CaseGenerator.aggiungi`): due tipi di caso in più per chi indaga, con le loro parole per ogni testimone. «Colpi fuori stagione nella campagna di…», con le tracce nell'erba finché il caso è aperto; e il tentato furto in un'armeria, dove gli armadi blindati hanno tenuto e mancano due giubbini arancioni.

## Tra la gente [AR-33, AR-34, AR-35]

**In paese resta nella custodia** (`Paura`): chi la tiene in mano per strada, fuori dai luoghi dove si usa, ha un secondo per capirlo da solo. Poi chi lo vede entro 22 blocchi fa quello che è nel suo carattere:

| chi | che cosa fa | chiama? |
|---|---|---|
| un bambino | scappa | no |
| chi ha un figlio accanto | lo porta via | sì |
| chi lavora in una bottega | tira giù la serranda, per mezzo minuto dopo che è finita | sì |
| pauroso | scappa | sì, da dove arriva |
| opportunista | cambia marciapiede | no |
| di un'organizzazione | come il suo carattere | **mai** |
| una divisa | si ferma e alza una mano | lo sa già |
| tutti gli altri | si allontanano e chiamano | sì |

La chiamata parte fra tre e otto secondi: porto abusivo, gravità 3. La pattuglia che arriva (`JusticeService.FERMI`) dice «Posi l'arma e parliamo» e aspetta otto secondi: rimessa nella custodia (accucciati e uso) il fermo è come per chi si consegna; se no, come sempre.

**Capodanno** (`Capodanno`): dal 26 dicembre davanti a ogni municipio c'è l'avviso; la sera prima scrive il Comune, il giorno dopo la Gazzetta. Verso le otto dell'ultima sera un amico ha un'idea: si risponde di no, e la mattina il condominio ringrazia. Un colpo in paese fra le 22 e le 2 non fa rumore, porta una denuncia per sparo in luogo vietato, la pattuglia subito, e le licenze dormono due cicli. Petardi e fuochi veri sono un'altra fase.

**I giorni di memoria** (`Ricordi`, `armi/ricordi.json`): le date e i luoghi sono quelli delle schede dell'app Memoria, più 21 marzo, 23 maggio e 19 luglio. In cinque di quei giorni il poligono, il campo e le armerie sono chiusi, non si caccia e niente esce dalla custodia; negli altri si apre come sempre. Vicino a ogni porta c'è un leggio con il nastro nero. Il telefono dice dove e quando, e rimanda alla Memoria per chi e perché: qui non ci sono nomi, e un test lo controlla. Chi aggiunge una scheda alla Memoria aggiunge una riga qui, altrimenti `PauraTest` se ne accorge.

## Divise e addestramento [AR-36, AR-37, AR-38, AR-39]

**La fondina** (`Fondina`, `Parte.FONDINA`): un pezzo del corpo dei cittadini in divisa, dipinto con la divisa (`tools/gen_aspetti.py`, `holster`): cuoio, un bottone, per la polizia una striscia di velcro. Ce l'hanno polizia, carabinieri e finanza; non la polizia municipale, i forestali, le guardie venatorie, i militari in strada. È chiusa e resta chiusa: non è un oggetto, non contiene niente, nessuna animazione la tocca. `holsters` la toglie dalla vista. `UniformiTest` legge anche il codice: nessun abitante mira a qualcosa che non sia un foglio, un piattello o la vernice.

**Le protezioni** (`forze/Protezioni`, `forze/protezioni.json`, interruttore `protections`): numeri piccoli, inventati, che si sommano fino a 10. Ogni punto toglie sei centesimi del danno, e solo dove serve.

| capo | vale | conta per |
|---|---|---|
| giubbotto operativo | 5 | cadute del percorso e di Terrequiete, urti, vernice |
| elmetto da esercitazione, con gli occhiali | 4 | come sopra |
| elmetto da cantiere | 2 | cadute, urti |
| giubbino ad alta visibilità | 1 | urti |
| cuffie e occhiali da tiro | 1 | rumore, vernice |
| cuffie antirumore | 1 | rumore |

Contro un colpo non c'è niente, perché un colpo non fa male a nessuno. Giubbotto ed elmetto arrivano con la divisa, il primo giorno di corso, o dalla rastrelliera di Terrequiete per chi serve già. Non si vendono.

**La buca** (`AlLancio`, `Buca`, `Simulacro`): ogni mattina di lavoro, a destra dell'aula. Un pezzo di legno tornito, verde, con una fascia bianca. Si tiene premuto per caricare il braccio, si lascia, e quello che conta è la distanza dal centro: 10 nella buca, 7 sull'orlo, 4 a due passi, 2 più in là. Tre buche, due lanci ciascuna. Un tonfo, una bandierina, e basta. Fuori da lì l'oggetto sparisce dalle tasche.

**La vernice** (`AllaVernice`, `Vernice`): lunedì, mercoledì e venerdì, 8:50–12:20, sul campo del poligono, che in quelle mattine non è in uso. Prima l'elmetto con gli occhiali, poi il segno, poi la bandiera in fondo. Tre dell'altra squadra stanno dietro i sacchi: uno alla volta alzano il marcatore, guardano, lasciano partire. Chi corre di lato di solito la scampa, chi sta fermo allo scoperto no; giù dietro un riparo non ti vede nessuno. Quando sono tutti e tre giù, il compagno dice «Vai!».

- tavole tonde dipinte, 5 punti l'una; compagni macchiati, 10 l'uno; il tempo al coperto, fino a 30; la bandiera, 10;
- ogni macchia toglie 12 punti meno la protezione che si ha addosso: 3 con elmetto e giubbotto;
- sei macchie e si è fuori. Il foglio finale mostra il campo dall'alto, la strada fatta e dove si è stati presi.

Nei giorni di memoria (`Ricordi`) non c'è né l'una né l'altra.

## Due mestieri [AR-40, AR-41]

**Il garzone dell'armeria** (`Garzone`, `usi/Maestri`, voce `armiere` in `mestieri/catalogo.json`): si chiede al mastro, dietro il bancone. Turni di due ore, tre gradi, paga come gli altri mestieri. Nel catalogo questo mestiere ha un `luogo` al posto del `mastro`: chi tiene l'armeria non ha una professione sua nel censimento, e `Maestri` permette a qualunque luogo di insegnare qualcosa.

- **Al banco** arriva un cliente per volta, sei in un turno. Chiede una cosa e mostra un foglio, o niente. Tre risposte: si può, oppure no con il motivo: manca, è scaduto, è di un altro, non è quello giusto. Le regole sono quelle di `Vendita`, le stesse che valgono per chi gioca.
- **Nel registro**: quello che va scritto si scrive, e di tre righe una sola è giusta.
- Una risposta giusta vale otto minuti e mezzo di turno; spolverare gli scaffali e rileggere il registro, sei. Dopo tre sbagli il mastro ti toglie dal banco.

**La guardia giurata** (`Giurata`, `Porta`, `Giurato`, `armi/giurata.json`): dall'app Documenti, o da chi lavora in una banca o in una gioielleria. Serve la fedina pulita; il Prefetto firma in due giorni e il decreto sta fra i documenti per due cicli. Non è una licenza: con quel foglio nessuno compra niente.

- Dal lunedì al venerdì, di mattina, davanti alla porta: sei persone, una per volta, arrivano a piedi e si fermano. Dodici casi, tre risposte ciascuno, ognuna con due punteggi: cortesia e controllo. La risposta migliore è sempre gentile e attenta insieme.
- Alla fine si scrive il rapporto: quello che si è visto; «giornata tranquilla»; «sventato un gravissimo tentativo di qualcosa». Anche il rapporto conta.
- La paga cresce con i turni; se è andata bene c'è un premio, se è andata male c'è una lettera di reclamo e la paga resta quella.
- **La fondina** è un pezzo della divisa, chiusa e vuota. Nessuna risposta ne parla, e una prova lo controlla in tre lingue.
- Quando non sei tu, alla porta c'è una guardia dell'istituto. Si può salutare.

## Chi caccia e chi conta [AR-42]

Due associazioni inventate (`Associazioni`, `Sedi`, `armi/associazioni.json`): **Alba e Stivali**, che va a caccia con le regole in tasca, e **Zampa Leggera**, che sta ferma e guarda. Due uffici veri in due strade di Trapani, un cavalletto fuori dalla porta, un pieghevole ciascuna. Si può essere dell'una, dell'altra o di nessuna; la tessera costa lo stesso, dura un ciclo, e si esce quando si vuole. Dall'app Caccia si leggono tutte e due.

- **Il rilascio** (`Rilascio`): due mattine a fine inverno, quando nessuno caccia, ogni anno in un posto diverso. Quattro casse nell'erba, tre soci col gilet arancione. Si aprono piano, una alla volta, e i conigli vanno via dalla parte opposta.
- **La serata delle domande**: cinque, quelle dell'esame; con quattro giuste è superata, e si impara lo stesso.
- **Il censimento** (`Censimento`): tre soste in aperta campagna, a sessanta blocchi l'una dall'altra, fermi diciotto secondi. Quello che si vede da lì finisce sul foglio, preda o no. Anche una sosta senza nessuno è un dato.
- **Il tavolo** (`Tavolo`): il sabato non festivo, 17–19, davanti al municipio di Trapani. In mezzo l'assessore, di qua uno, di là l'altra. Sette argomenti: l'apertura della stagione, i bossoli per terra, i cartelli, i sentieri, quanti conigli ci sono, i cani sciolti, e il calendario fermato dal tribunale, che si discute solo la settimana in cui succede. Chi passa può proporre una cosa sola per sabato. Delle tre, una non la firma l'uno, una non la firma l'altra, la terza la firmano tutti e due, e nessuno è contento del tutto.
- Il parere dell'ISPRA, che è un ente vero, sta «nel fascicolo»: qui nessuno ne inventa le parole. La domenica la Gazzetta mette le due voci una accanto all'altra.

## Dall'alto [AR-44]

L'elicottero della Forestale (`VoloForestale`, `DallAlto`, sezione `elicottero` di `armi/vigilanza.json`) vola nella stagione, una mattina su tre, fra le 7:30 e le 11, anche nei giorni di silenzio. Non vola nei giorni di memoria. Compare a chi è in aperta campagna, sotto il cielo.

- **Il giro** (`sanita/Giro`): arriva in linea retta passando sopra chi è lì, gira una volta e mezza intorno a un punto, piegato verso l'interno, e se ne va. È una funzione dell'orologio, come la rotta del 118: ogni schermo lo vede nello stesso posto. L'elicottero è quello dei soccorsi con una seconda livrea, verde e panna. I rotori sono suoni sintetizzati. Gli animali scappano prima.
- **Il messaggio** arriva quando ha fatto tre quarti del giro: da che parte, a quanti passi. Una rete, un capanno di canne, erba calpestata; oppure una persona che saluta, o niente. Resta scritto nell'app Caccia finché qualcuno non ci va.
- **Chi ci va** trova la cosa, legge che cos'è e lo dice al 1515, dal foglio o dal telefono. Dopo un po' arrivano in due, a piedi, la guardano, scrivono e la tolgono. Una segnalazione in più sul conto, un po' di stima, niente soldi.
- **Chi gioca**, se ha l'arma fuori dalla custodia in una riserva o in un giorno chiuso, si vede benissimo anche lui: parte la pattuglia di `Vigilanza`. Dall'alto non si leggono le licenze.
- La rete è vuota, sempre. Nessun animale ci finisce dentro.

## La Sala dei ragazzi [AR-46]

Una storia di riscatto in otto passi (`Riscatto` puro, `Elio` sul server, `PaginaRiscatto`), una per chi gioca. Comincia due giorni dopo aver preso la tessera della sezione, con un messaggio. Il ragazzo è un residente vero del censimento, fra i diciannove e i ventitré anni, con il suo nome.

1. **Al cancello**: guarda dentro e non entra. Tre risposte; quelle sbagliate non chiudono niente, si può ripensarci.
2. **Le regole a voce**: tre domande sue, sulle regole di sicurezza che la sezione insegna. Poi tre giorni di corso.
3. **Quelli fuori**: il fratello e un amico, dodici e tredici anni. Sotto i diciotto alla sezione non entra nessuno. Ci vuole un altro posto, con archi di legno.
4. **Il modulo**: allo sportello del Comune, un nome per il progetto. L'impiegata timbra solo quello giusto.
5. **Lo sgombero**: il Comune assegna un locale confiscato (`CivicFeature.liberi`, `affida`): prima quelli che nessuno ha chiesto, poi uno preso tempo fa. Dopo due giorni si apre, ma dentro c'è la roba di quello di prima, e si porta fuori a mano.
6. **Il primo pomeriggio**: tre frecce davanti a tutti.
7. **La sera**: davanti alla porta, dopo le sette. Gli hanno proposto «una cosa facile». Qualunque cosa si dica, lui non ci va; la risposta giusta è raccontarlo a chi deve saperlo. Se non c'è nessuno, ci pensa da solo.
8. **La coppa**: dopo tre giorni il primo torneo. Va a chi ha raccolto più frecce, mai a chi ha più punti. Resta nella sala, e il giorno dopo ne parla la Gazzetta.

- **La sala** (`Sala`, `Trade.RAGAZZI`, uso `laboratorio_arco` dei beni confiscati): bersagli di paglia, una linea gialla, la rastrelliera degli archi, le regole al muro, i tavoli per i compiti. Aperta dal lunedì al venerdì, 15:48–18:48. Ci vanno i ragazzi del quartiere fra i dieci e i diciassette anni e due volontari, come negli altri beni restituiti. Dove sono i bersagli si legge dal piano delle stanze.
- **L'arco** (`Arco`, `ArcoItem`, `Freccia`): un giocattolo. Si prende dalla rastrelliera e fuori dalla sala sparisce. Si tiene premuto e si lascia; la freccia cala un poco, quindi si mira sopra il centro. Dietro la linea, e mai con qualcuno davanti. Sulla paglia si attacca, sull'intonaco no. Non fa male a nessuno.
- Nessun denaro. Alla fine un po' di stima, di più se la sera si sono trovate le parole giuste.
- L'idea viene dai percorsi di sostegno per i ragazzi che vogliono allontanarsi da un ambiente difficile: la legge regionale 5 giugno 2025, n. 24, e la legge 17 luglio 2026, n. 131, «Liberi di scegliere». Nel gioco nessun personaggio la cita e nessuna famiglia ha un nome.
