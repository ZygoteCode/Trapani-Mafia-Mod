# Organizzazioni e scelta iniziale

> Tutte le organizzazioni sono **immaginarie e satiriche**: nomi, capi, stemmi e territori non corrispondono ad alcun clan reale, e i luoghi d'incontro sono solo vie e piazze pubbliche. Solo ~40 residenti su 2.000 (il 2%) ne fanno parte: Trapani è prima di tutto una città di persone normali.

> **Età consigliata: 14 anni e più**, scritto anche nella schermata della scelta iniziale: il mod tratta criminalità e corruzione in chiave satirica, senza violenza realistica, e la Memoria è documentaria. Con la **modalità scuola** (`gameplay.schoolMode: true`, v0.3.0) le organizzazioni non compaiono nella scelta iniziale e non affidano incarichi; città, mestieri, indagini, beni confiscati e Memoria restano attivi (proposta dello studio [studi/MAFIA_E_ANTIMAFIA.md](studi/MAFIA_E_ANTIMAFIA.md), sezione 5.6).

## Le quattro organizzazioni

| Organizzazione | Motto | Capo (inventato) | Territorio (area reale approssimata) |
|---|---|---|---|
| La Fratellanza della Coppola Storta | «Il cappello storto, la parola dritta.» | Zu Gerlando Coppolone | centro storico e porto |
| Il Consorzio dei Compari | «Un favore oggi, un appalto domani.» | Compare Saro Ventilatore | Via Fardella e città nuova |
| I Signori della Busta | «Ogni cosa ha il suo prezzo, anche il silenzio.» | Don Ninnì Bustarella | zona commerciale e porto industriale |
| La Famiglia del Cannolo Sovrano | «Dolce fuori, ricotta dura dentro.» | Donna Concetta Cannolo | San Giuliano e lungomare nord |

**Gradi**: Nuovo associato → Incaricato → Referente → Responsabile → Consigliere → Capo famiglia. Si sale con le missioni (oggi: "Il primo pizzino" porta a Incaricato).

**Relazioni tra organizzazioni**: matrice persistente (−100..100) con deriva giornaliera e ritorno dagli estremi; `/trapani fazione` mostra alleanze, tensioni e faide. Le notizie del telefono raccontano arresti, smentite e comitati anti-busta.

## Membri tra i residenti

Una volta per censimento, ~10 adulti per organizzazione vengono scelti nel suo territorio; non vengono mai scelti poliziotti, carabinieri, finanzieri, magistrati, sacerdoti, medici, insegnanti, studenti o bambini. Ogni organizzazione ha un **contatto** (grado 1) e un **referente** (grado 2) usati dalle missioni.

## Scelta iniziale

Alla prima visita (`/trapani entra`) compare la schermata **TRAPANI MAFIA — Benvenuto nella famiglia.** con nove percorsi:

| Percorso | Inizio |
|---|---|
| Entra in un'organizzazione (×4) | reputazione +20 con la propria, −5 con le altre, giustizia −15, anticipo € 200, missione "Il primo pizzino" |
| Cittadino comune | giustizia +5, famiglia e "Pranzo dalla mamma" |
| Forze dell'ordine | giustizia +40, missione "Il primo turno" con messaggio del maresciallo; il rapporto si fa a lui, di persona, se è in caserma (v0.11.0) |
| Imprenditore | eredità € 5.000 in banca |
| Giornalista / Avvocato | giustizia +15, risparmi € 500 |

Tutti ricevono **una famiglia** scelta tra le coppie del censimento (il giocatore è il figlio cresciuto), un messaggio della mamma e la missione del pranzo.

## La prima scelta morale

In "Il primo pizzino" il contatto consegna un biglietto da portare al referente. A metà strada il giocatore può invece consegnarlo a un agente in servizio: missione chiusa con esito "denunciato", espulsione dall'organizzazione (reputazione −60), giustizia +35, segno `collaboratore_giustizia` sul profilo e messaggi di conseguenza. Il contenuto del pizzino è narrativo e non descrive attività reali.

## Il Sistema della Busta (satira, astratto)

Ogni giorno (dalle 9 alle 20) l'organizzazione chiede ai suoi membri dal grado di Incaricato in su un incarico, per telefono, dal capo:
- **La busta**: passare da un negozio reale nel territorio dell'organizzazione e "portare i saluti" al commerciante in servizio. Il commerciante decide da sé:
  - **paga** (spaventato o rassegnato): simpatia e fiducia verso di te calano; porti la busta al **referente** e tieni una piccola parte (€ 30);
  - **rifiuta** (onesti, testardi, a volte gli iracondi, chi si è già unito al **comitato** di strada e, dalla v0.5.0, sempre i negozi del **comitato di quartiere** con la vetrofania «qui non si paga il pizzo», vedi [CIVIC.md](CIVIC.md)): ti dice che va dai Carabinieri, e lo fa davvero: è un reato di **estorsione** (gravità 3) che entra nel sistema della giustizia; da quel momento quel commerciante fa parte del comitato e non pagherà più;
  - oppure **paghi tu al posto suo** (€ 300 di tasca tua): il commerciante non lo dimenticherà (simpatia +25), l'organizzazione riceve comunque la busta. È la satira di un sistema che si nutre anche dei buoni.
- In qualsiasi momento puoi **denunciare il racket** a un agente in servizio: espulsione dall'organizzazione, reputazione con la giustizia +35, il commerciante avvisato e protetto.

## La carriera e i finali

| Grado | Incarico | Scelte |
|---|---|---|
| Incaricato → Referente | dopo due buste: **L'appalto**, una busta per un impiegato del Comune (satira del clientelismo) | consegnarla (l'impiegato accetta se opportunista o ambizioso, altrimenti chiama la vigilanza: reato di **tentata corruzione**) o tirarsi indietro |
| Referente → Responsabile | **La riunione delle famiglie** sul lungomare con i rappresentanti di due altre organizzazioni | tregua (relazioni +15), pretendere rispetto (relazioni −15, reputazione +15), cedere una parte del quartiere (relazioni +25, reputazione −10) |
| Responsabile → Consigliere | **Le voci**: un membro parlerebbe troppo | coprirlo, riferire ai capi (viene allontanato dall'organizzazione: nessuna violenza), accompagnarlo dai Carabinieri |
| Consigliere → fine | **Il bivio** | **Capo famiglia** (comandi, ma la città ti guarda e resti solo), **Collaboratore di giustizia** (racconti tutto alla Procura: per un ex affiliato è il termine giuridico corretto, "testimone" è chi è estraneo ai reati; vedi studi/MAFIA_E_ANTIMAFIA.md), **Una vita nuova** (restituisci tutto e te ne vai) |

Ogni finale mostra un titolo e un epilogo, il capo che si lascia dice la sua, e pochi secondi dopo il giocatore legge com'è andata sulla **prima pagina della Gazzetta** (v0.11.0); resta registrato (`/trapani famiglia`). I quattro capi siedono al tavolino della riunione, e il capo del gruppo della provincia aspetta accanto all'auto del messaggio; in modalità scuola non si vede nessuno di loro. Admin: `/trapani famiglia incarico <busta|appalto|riunione|voci|bivio>`.

## Che cosa costano a un quartiere (`events/quartiere`, v0.11.0)

**Il quartiere che trattiene il fiato** (`Tensione`). Ogni mattina si guarda la relazione peggiore fra due organizzazioni: sotto −45 comincia una tensione nel quartiere di una delle due. Non si vede nessuno scontro: si vede che i negozi chiudono alle 19:30 (`Bottega.presto`, uguale su server e client, così valgono serrande, mappa e lavagnette) e che metà della gente resta in casa dopo le 20. Dopo tre giorni, il primo che non sia di memoria o di festa solenne, il quartiere esce a passeggio dalle 19:30 lungo la sua strada più viva, con un lume in mano. Chi cammina con loro per quaranta secondi migliora di 28 punti la relazione fra i due e la propria reputazione in città. Il giorno dopo le serrande sono su.

**La roba senza scontrino** (`Bagagliaio`). Tre sere su sette, dalle 18:36 alle 22, un furgone in una strada residenziale e un banco: tre cose su cinque fra orologi, occhiali, borse, cuffie e profumi finti. Mai droga, armi, tabacco o alcol. Ciò che si compra si rompe in 2-4 giorni; vicino a un finanziere o a un vigile si rischiano il sequestro e la sanzione minima per chi acquista merce contraffatta (100 euro: art. 1, comma 7, del decreto-legge 35/2005). Se il giocatore compra molto, il negoziante più vicino glielo fa notare. Chi chiama il 117 manda via il furgone per 28 giorni.

**Mimma** (`Mimma`, ruolo `mimma` del censimento). Personaggio originale: nessuna persona vera, nessuna serie televisiva. È una residente come gli altri, con casa, lavoro e un figlio in età scolare, che tiene i conti di un'organizzazione. Dal quarto giorno cerca qualcuno che sappia ascoltare. La storia è una per mondo: il bar, la tortiera col secondo libro, chi la nota per strada, la scelta fra magistrato e giornalista, la notte della partenza, la sua parola in aula o in prima pagina, le ricette. Chi la tradisce la fa sparire, senza violenza, e la perde per sempre. In modalità scuola non comincia.

## La provincia: gruppi, alleanze e reti (decisione del 14 dicembre 2026)

Su scelta del proprietario del progetto, le organizzazioni non restano solo a Trapani: nella provincia ci sono **gruppi immaginari** con una loro zona, che possono essere **autonomi**, **alleati** di un'organizzazione di Trapani o membri di una **rete** di gruppi che collaborano tra loro. È la dinamica che gli studi documentano (famiglie che si coordinano, alleanze con il capoluogo, rotture, reti che le indagini smontano), raccontata con gruppi inventati.

| Gruppo (inventato) | Motto | Capo (inventato) | Zona | All'inizio |
|---|---|---|---|---|
| i Costruttori della Prima Pietra | «Posiamo la prima pietra. Le altre, chissà.» | Mastro Nenè Cazzuola | l'agro e la montagna | alleati del Consorzio dei Compari |
| i Padroni del Vento | «Il vento è di tutti, le pale sono nostre.» | Don Totò Pala | la costa a sud | nella Rete del Libeccio |
| i Marinai del Doppio Fondo | «Quello che si vede è merce in regola. Il resto no.» | Capitan Fofò Stiva | il porto a sud | nella Rete del Libeccio |
| i Mastri del Contributo | «Il campo è vuoto, la domanda è piena.» | Zu Ninu Modulo | la piana | nella Lega dell'Entroterra |
| gli Amici delle Aste | «Chi offre di più? Nessuno, se lo diciamo noi.» | Don Peppi Martelletto | le colline | nella Lega dell'Entroterra |
| gli Eredi del Silenzio | «Nessuno ha visto niente, e meno ancora ha sentito.» | Compare Melo Sordina | la valle | autonomi |
| i Soci del Bonifico | «I soldi viaggiano, noi restiamo.» | Zio Vicè Valigia | il golfo | alleati della Famiglia del Cannolo Sovrano |

I temi sono gli affari che le relazioni della DIA documentano nella provincia (opere pubbliche mai finite, eolico, rotte di mare, contributi agricoli, aste, denaro che viaggia, silenzio), presi in giro dal lato di chi li sfrutta: mai i mestieri onesti dei paesi (cave, saline, pesca, olio, vino), perché la Sicilia non è la mafia.

Le reti: la **Rete del Libeccio** (la costa e il porto a sud, con i Signori della Busta di Trapani) e la **Lega dell'Entroterra** (la piana e le colline). Ogni giorno le relazioni cambiano un po': un gruppo esce da una rete quando litiga con un altro membro, ci entra quando va d'accordo, stringe o rompe un'alleanza con un'organizzazione di Trapani; una volta per ciclo un'**operazione** di fantasia indebolisce il gruppo o la rete più forte, e una rete troppo debole si scioglie. La Gazzetta della Falce racconta tutto nella rubrica «Dalla provincia»; `/trapani provincia` mostra la situazione.

**Tutele, che valgono per ogni contenuto della provincia:**
- gruppi, capi, reti e operazioni sono inventati e satirici; nessun nome reale, nessun cognome legato a fatti di mafia, nessun evento reale riprodotto;
- le zone sono descritte con parole generiche («la valle», «il golfo»): nell'interfaccia un gruppo non è mai abbinato al nome di un paese reale, e non si usano «mandamento» o «famiglia di» con un luogo;
- nella valle nessun capo latitante;
- nei paesi i membri saranno pochi, come in città (il 2%), e ogni paese mostrerà prima i suoi presìdi civili;
- nessuna violenza mostrata: le rotture sono notizie, gli scontri restano fuori scena; accanto a ogni notizia sui gruppi c'è una voce civica.

### Il messaggio per la provincia (v0.10.0)

Una volta a settimana, nel pomeriggio, chi è almeno **referente** (grado 2) riceve dal capo una **lettera sigillata** per un gruppo della provincia (`ProvinceMessage`, test `ProvinceMessageTest` e `ProvinceWorldTest`). A chi va dipende da come sta la provincia quel giorno (`ProvinceWorld.addressee`): al membro più forte della rete con cui l'organizzazione lavora («un messaggio per tutta la rete»), altrimenti al gruppo alleato («la conferma dell'accordo»), altrimenti al gruppo libero con cui va più d'accordo («una proposta di lavorare insieme»). Le lettere sono satira: riunioni rinviate, ricevute da portare, «senza scrivere niente, s'intende» scritto nero su bianco.

La macchina del gruppo aspetta al **confine del comune**, sulla strada che va verso la sua zona (`CityExits` trova dove le strade principali escono dal comune): compare quando ci si avvicina e resta ferma qualche secondo prima che la lettera cambi mano. Il posto è scelto con cura: mai in una strada o una piazza intitolata a una vittima, a un magistrato o alle forze dell'ordine, mai in una via con il nome di un paese della provincia, mai dove il riquadro del luogo mostrerebbe una frazione di un altro comune, mai vicino a una chiesa, una scuola o un memoriale; mai su un'autostrada o un viadotto. Le scelte:
- **consegnarla sigillata**: il finestrino si abbassa appena, una voce dice due parole in siciliano; la relazione tra il gruppo e l'organizzazione cresce (+15) e, se è la rete con cui l'organizzazione lavora, ogni membro si rafforza un po'. Le conseguenze arrivano il giorno dopo, nelle alleanze e nelle notizie;
- **aprirla** (accovacciati e usala): la si legge, ma il sigillo è rotto e chi la riceve se ne accorge (−10 con il gruppo, −5 con la propria organizzazione);
- **consegnarla alle forze dell'ordine** (a un agente in servizio): come per il primo pizzino, la carriera finisce, il profilo diventa «collaboratore di giustizia» e la **DDA di Palermo** colpisce il gruppo o la sua rete; la Gazzetta lo racconta senza nominare il giocatore.

Se il giocatore viene fermato con la lettera in tasca, la polizia la sequestra e la DDA agisce lo stesso. Se la scadenza passa (due giorni), il capo si lamenta per telefono.

### Le reti sulla bacheca (v0.10.0)

Investigatori e giornalisti che hanno chiuso almeno due casi ricevono, una volta a settimana, un caso **«La rete»** sulla rete più forte della provincia («segui la rete, non il capo», idea 16 dello studio sulla provincia). Vedi [JUSTICE.md](JUSTICE.md): i fili rossi sulla bacheca, l'informativa alla DDA o l'inchiesta della Gazzetta, che indebolisce la rete o mette i suoi membri l'uno contro l'altro.

## Ciò che il gioco non fa

Nessuna istruzione su estorsioni, droga, armi o violenza reali; nessuna strage simulata; nessuna persona reale nelle organizzazioni. La memoria storica (personaggi e vittime reali) è riservata a una futura sezione documentaria con fonti, non interattiva.
