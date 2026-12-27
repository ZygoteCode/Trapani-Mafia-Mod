# Capodanno, botti e fuochi d'artificio

**Studio per il design** · compilato il 20 dicembre 2026 · area: Trapani (con uno sguardo alla provincia) · richiesta del proprietario del 20 dicembre 2026.

I fatti vengono da fonti pubbliche, riscritti con parole nostre; quando le fonti non concordano o non le abbiamo potute leggere per intero lo diciamo con «da verificare». Le dinamiche sono tutte *da costruire dopo le fasi 0–18*. Le cifre di gioco (percentuali, minuti, prezzi) sono **valori di partenza da tarare**, non dati veri, e sono segnate come tali.

> **Fatto nella fase 31** (27 dicembre 2026, v0.11.0): che cosa c'è e come funziona sta in [SILVESTRO.md](../SILVESTRO.md). Dove il gioco si allontana da questo studio: l'ordinanza va dal 22 dicembre al 6 gennaio, come nel testo vero, e non dal 31; tra l'erba secca non si accende niente, invece di rischiare le sterpaglie [CB-32]; i nomi delle classi sono altri.

## 1. Scopo e confini

**Scopo.** Dare a Trapani la notte di San Silvestro: la giornata dei preparativi, le cene nelle case, il conto alla rovescia, la mezzanotte con i botti e i fuochi (quelli in libera vendita sparati dalla gente e quelli professionali dello spettacolo), il mattino dopo con i cartoni per strada, la scopa dei netturbini, i cani che escono dai nascondigli, le notizie sui feriti. Il proprietario ha chiesto di trovare i petardi commerciali italiani (ha nominato «Zeus, SuperZeus, Magnum, MegaMagnum») e i fuochi di ogni tipo venduto in Italia, ognuno con il comportamento che la gente vede e sente dal vivo: **suono, luce, fumo, tempo della miccia, distanza**.

**Confini (obbligatori).**
- **Limiti duri.** Niente su composizione, polveri, quantità, costruzione, modifica o artifici fatti in casa. Gli oggetti illegali compaiono **solo come fenomeno sociale** (sequestri, feriti nelle notizie), mai con dettagli tecnici. Nel gioco **il terreno non esplode mai**: gli oggetti fanno suono, luce e fumo, e basta. Nessun oggetto può essere lanciato contro persone o animali; nessun blocco si rompe, nessun blocco brucia.
- **Nomi.** Nel gioco nessun marchio: ogni prodotto, negozio e fabbricante ha un nome inventato. I nomi veri dei prodotti stanno **solo in questo studio**, come riferimenti, e si trovano nella tabella di CB-1. Nessuna attività reale compare in contesti criminali.
- **Regole di contenuto** di [CONTROLLO_CONTENUTI.md](../CONTROLLO_CONTENUTI.md): le organizzazioni del gioco sono inventate e satiriche; il mercato dei botti abusivi è un'**ombra senza clan** (un venditore abusivo qualunque), mai legato a una città vera o a un gruppo; la Sicilia non è la mafia: si mostra prima di tutto la vita ordinaria, con la famiglia a tavola.
- **Fuori da questo studio:** ospedale, pronto soccorso e ambulanze (altro studio), vigili del fuoco e incendi (altro studio): qui si descrivono solo i **punti di aggancio**.
- **Satira e rispetto.** Nessuna battuta di satira dopo mezzanotte sui feriti; le notizie sui feriti sono sobrie e senza nomi. La religione si rispetta: il Te Deum e la messa del primo dell'anno sono veri momenti di chiesa.

## 2. Cosa c'è già nella mod (dalla roadmap)

- **Fuochi d'artificio già in gioco:** quelli della Madonna di Trapani a mezzanotte, dall'acqua attorno alla Colombaia («mai da banchine o muri»), per mezzo minuto; quelli di Santu Patri dopo la benedizione delle barche; `/trapani evento festa` li fa partire (EVENTS.md).
- **Calendario compresso** di 28 giorni di gioco (`EventsFeature.CYCLE`) con il Mercatino di Natale nei giorni 26, 27 e 0 (10–21:30, zampognari 16–19:30), l'interruttore `events.realHolyWeek` per le date vere, le notizie del telefono («Gazzetta della Falce», TrapaniOggi) il giorno prima e il giorno stesso.
- **Eventi vicini:** Carnevale con i coriandoli, i Morti, l'uscita da scuola, le scene di vicinato, i guasti da riparare, le prenotazioni, le consegne a domicilio, il caldo e l'ambulatorio, la Marina la sera, la voce in strada, la parola data.
- **Accessibilità:** `accessibility.reduceEffects` (toglie i coriandoli, alleggerisce la foschia), l'italiano accanto al siciliano (`sicilian.italianBeside`), avvisi scritti per le campane e i botti (previsti dall'analisi NapuliCraft, fase 14).
- **Cittadini e vita:** censimento, routine giornaliere, dialoghi in siciliano/italiano/inglese, negozi ed economia, telefono, istituzioni, giustizia, veicoli, case, vicini, viaggi in provincia.
- **Cultura:** a Capodanno si mangiano le lenticchie (CULTURA_SICILIANA.md), il panettone e il buccellato a Natale. Non c'è oggi nulla su San Silvestro, sui botti, sui negozi di articoli pirotecnici, sull'ordinanza del sindaco né sulla mattina del primo dell'anno.

## 3. La realtà

**Il quadro di legge**

1. L'Italia applica la direttiva europea 2013/29/UE (articoli pirotecnici) con il **decreto legislativo 29 luglio 2015, n. 123**, che ha preso il posto del vecchio decreto 58/2010 [2, 3]. Le vecchie categorie italiane I–V del decreto del 2011 sono superate dalla classificazione europea; nella pratica le norme sono un mosaico, per questo il gioco userà solo le categorie nuove.
2. I **fuochi d'artificio** hanno quattro categorie a rischio crescente: **F1** (rischio molto basso, anche al chiuso), **F2** (basso, all'aperto), **F3** (medio, grandi spazi aperti), **F4** (alto, solo professionisti con conoscenze specialistiche) [3]. Gli articoli **teatrali** hanno T1 e T2; gli **altri articoli** P1 e P2; T2 e P2 sono riservati agli esperti [3].
3. **Età e accesso (sintesi, da verificare nel testo vigente):** F1 vietata ai minori di 14 anni; F2, T1 e P1 vietate ai minorenni senza documento valido; F3 ai minorenni solo con nulla osta del questore o licenza; F4, T2 e P2 solo a persone con la licenza o il nulla osta del TULPS; vendita per corrispondenza vietata per F4, T2 e P2 [3]. Le fonti divergono sull'età dell'F2 (una guida per i consumatori parla di 18 anni per l'F2, di 14 per l'F1 [5]); la direttiva fissa solo minimi europei (12, 16 e 18 anni per F1, F2 e F3, da verificare [4]). **Il gioco userà la lettura prudente: F1 dai 14 anni, F2 dai 18.**
4. Gli stessi articoli limitano la forza dei **petardi** e dei **razzi** venduti al pubblico: oltre una certa soglia sono riservati a operatori con licenza e a spettacoli autorizzati [1, 3]. Sono i «fuochi di libera vendita» o «declassificati» dei quali parla la gente.
5. Chi vende al dettaglio deve avere la licenza di pubblica sicurezza (articolo 47 del TULPS, da verificare per i singoli casi); la documentazione di conformità non si cerca nel negozio ma presso fabbricante e importatore; nel negozio si controllano **modi di deposito e limiti di quantità** [2]. Un tetto per le abitazioni (circa 25 kg lordi di merce marcata CE) è riferito da una fonte, da verificare [18].
6. **Etichetta e marchio:** ogni articolo marcato porta il marchio CE, il nome del fabbricante o importatore, il tipo e la categoria con il numero di registrazione, il metodo di accensione, l'età minima, la **distanza minima di sicurezza** per l'utente, le istruzioni nella lingua del paese, la protezione contro l'accensione accidentale; l'anno di produzione è obbligatorio per l'F3 [2]. Le regole di etichettatura seguono le norme tecniche EN 15947-3 (F1–F3), EN 16261-4 (F4) ed EN 16256-4 (T1, T2) [2].
7. **Chi può vietare:** i Comuni non possono vietare in modo generale la vendita di prodotti ammessi presso i negozi abilitati, ma il sindaco può con ordinanza vietarne **l'uso** in un periodo, per l'incolumità pubblica e la tranquillità, anche di prodotti di libera vendita [1]. L'articolo 703 del codice penale punisce, tra l'altro, l'accensione di fuochi d'artificio in luogo abitato o lungo una via senza licenza (nel testo dell'ordinanza si parla di ammenda fino a 103 euro, e d'arresto fino a un mese se c'è una folla) [1].

**Trapani**

8. **L'ordinanza n. 111 del 30 dicembre 2024** vieta, dal 31 dicembre 2024 al 6 gennaio 2025, in tutto il territorio comunale l'uso di fuochi, petardi, botti e razzi anche di libera vendita nelle forme con scoppio, crepitio o fischio (batterie, candele romane, tubi di lancio, razzetti e simili sopra una soglia di massa), mentre **lascia ammessi** fontane, bengala, stelline, trottole, girandole, palline luminose, lancia-coriandoli e i petardini da ballo di F1; vieta gli artifici non di libera vendita nei luoghi privati senza licenza; salva gli **spettacoli professionali** autorizzati. Sanzione da 500 a 5.000 euro; alla seconda violazione in un anno scattano le norme del decreto 14/2017; sequestro e confisca del materiale. La comunicano al Prefetto, al Questore, ai Carabinieri, alla Guardia di Finanza e alla Capitaneria; è affissa all'albo online [1].
9. Il testo dell'ordinanza motiva il divieto con gli infortuni ogni anno, lo stress di anziani, cardiopatici e **animali domestici**, il disturbo del riposo; contiene un rimando a Palermo, probabile residuo di un modello (curiosità da non usare in gioco) [1]. Ordinanze simili risultano anche nel 2018 (n. 77, solo per le festività) e nel 2019 (con la tutela degli animali), da verificare [fonti comunali, non lette per intero]. **Aggiornamento del 27 dicembre 2026:** l'ultima ordinanza trovata è quella del [15 dicembre 2025](https://comune.trapani.it/novita/divieto-di-utilizzo-di-botti-e-artifici-pirotecnici-sul-territorio/): stessi prodotti e stessa sanzione, ma il divieto va **dal 22 dicembre al 6 gennaio compreso**. Restano ammessi petardini da ballo di F1, fontane, bengala, lancia-coriandoli, bacchette scintillanti, trottole, girandole e palline luminose; gli spettacoli dei professionisti autorizzati sono fuori dal divieto. È questa che usa il gioco. Quella per il 2026–27 non risulta ancora pubblicata.
10. In Sicilia altre città vietano: Catania dalle 8 del 31 dicembre 2025 alle 24 del primo gennaio (multe da 100 a 500 euro), Enna dal 31 dicembre al 6 gennaio [8]. Il gioco usa per Trapani il modello più recente (dicembre 2025), e lo fa configurabile. In provincia hanno vietato anche [Petrosino](https://www.trapanisi.it/capodanno-sicuro-a-petrosino-vietati-botti-e-fuochi-dartificio/) (ordinanza n. 22 del 27 dicembre 2025, dal 30 dicembre al 6 gennaio) e [Partanna](https://www.primapaginatrapani.it/partanna-ordinanza-del-sindaco-vieta-i-botti-per-il-capodanno) (ogni anno; i prodotti di libera vendita solo in zone isolate, lontano da persone e animali). Degli altri comuni non c'è notizia sicura.

**La notte e la mattina**

11. **Il programma pubblico.** Una rassegna dei programmi siciliani del 2025–26 indica, per Trapani, un concerto in piazza Municipio davanti a Palazzo D'Alì dalle 22:30, con spettacolo di musica anni Duemila, e fuochi a mezzanotte da un punto in mare citato come «baia di Naxos» (nome che non ci torna con Trapani: **da verificare**) [9]. La sera del 31 dicembre 2025 in provincia, secondo [TP24](https://www.tp24.it/2025/12/31/cultura/capodanno-in-provincia-di-trapani-concerti-dj-set-e-feste-in-piazza/227890): Trapani piazza Municipio 22:30, Marsala piazza della Repubblica 22, Erice piazza della Loggia 22:30, Alcamo piazza Ciullo 23, Castellammare ai Quattro Canti 22:30, San Vito piazza Santuario 23, Valderice piazza Cristo Re 23, Favignana piazza Madrice 23:30. Negli anni precedenti piazza Municipio ha ospitato una serata con DJ e musica anni Novanta fino alle 3 e feste con conto alla rovescia, a cura del Comune e dell'Ente Luglio Musicale [10]. A Erice c'è il «veglione di San Silvestro» in piazza della Loggia, con DJ, spettacolo con le fiamme e fuochi [19, 20].
12. **Cenone e usanze (Sicilia).** Il 31 dicembre comincia in cucina, con la famiglia; il cenone si fa in casa, al veglione o in locale; ognuno porta qualcosa (sfincione, focacce, arancine, involtini); si guarda in tv il discorso del Presidente della Repubblica alle 20 e il conto alla rovescia, a mezzanotte si stappa lo spumante; le lenticchie portano fortuna; i dolci (cannoli, cassata, buccellato) chiudono la tavola; una superstizione dice di non lasciare lavori a metà [11, 12]. Per Trapani non ho trovato usanze specifiche del 31 dicembre: **da verificare** con testimoni locali (il pesce, la pasticceria, il panificio).
13. **I numeri nazionali.** Notte 2025–26: un morto e 283 feriti, 54 ricoverati, 68 minori; 770 interventi dei vigili del fuoco [6, 21]. Notte 2024–25: 309 feriti, il numero più alto in dieci anni; 2023–24: 274 [7]. Sono i dati che le notizie raccontano ogni primo gennaio.
14. **Il mercato abusivo.** Ogni anno prima di Capodanno ci sono sequestri di tonnellate di merce senza etichetta; i prodotti clandestini prendono nomi di personaggi famosi del momento [14, 16]. Le associazioni dei consumatori consigliano di non comprare nulla senza etichetta e senza marchio e di comprare solo dai negozi autorizzati [5, 18]. Si tratta di un fenomeno che le fonti raccontano a livello nazionale; **non lo si lega a Trapani** né ad alcun gruppo.
15. **Gli animali.** Più del 40% dei cani (secondo l'ENPA, da verificare) subisce effetti negativi dai botti; i consigli: tenerli in un luogo calmo e chiuso, controllare recinti e porte, non sgridarli, vigilare i cani anziani o cardiopatici; i gatti non si abituano; molti uccelli selvatici muoiono o scappano [12, 13].
16. **Le categorie di prodotto** viste sulle confezioni e nei sequestri dei negozi: petardi e petardi flash (F2), mini ciccioli, bengala a pioggia, fontane, stelline, candele romane, batterie e torte, razzi, girandole, trottole a terra, fumogeni, lancia-coriandoli; la stampa dei primi anni parlava già di «mini ciccioli, stelline, petardi, fontane» come dei prodotti della corsa ai botti [17, 14]. I **nomi commerciali** citati dal proprietario compaiono in un sequestro della Guardia di Finanza di Como accanto a «mini ciccioli» e «bengala a pioggia» [14]: il dubbio era se fossero in libera vendita. **Risolto il 27 dicembre 2026:** il [catalogo 2026/27 di un rivenditore](https://irp.cdn-website.com/957d1a19/files/uploaded/CATALOGO+AGENTI+2026.pdf) elenca «Superzeus», «Magnum Zeus» e un «Raudo» tra i petardi di categoria F2 senza obbligo di licenza, tutti con 120 dB dichiarati a 8 metri. Sono dunque prodotti veri e regolari, e quei nomi sono i loro **nomi commerciali**: nel gioco restano inventati per questo, non per la legalità.

## 4. Le dinamiche proposte

Notazione: **Vede e fa** (giocatore) · **La città** (chi, quando, dove) · **Regole e dati** · **Senza il gioco** (test: classi pure con JUnit, anteprime disegnate senza il gioco) · **Immagini e suoni** (modelli in Blockbench, texture disegnate in Python, suoni sintetizzati da zero) · **Si appoggia a**. Le quarantaquattro voci sono ordinate dalla più costruibile e preziosa alla più ambiziosa. Valori di partenza segnati con ≈.

### Il catalogo, le regole, le etichette

**[CB-1] Il catalogo dei prodotti con nomi inventati.** *Vede e fa:* nei negozi e nell'inventario vede una trentina di articoli, ognuno con nome inventato, categoria, tipo e distanza, e li accende da terra. *La città:* il catalogo è la fonte unica per negozi, scaffali, cittadini e notizie. *Regole e dati:* un registro `ProdottoPirotecnico` (identificatore, nome del gioco, famiglia, categoria F1–F3, età minima, **classe sonora** 0–5, tempo di miccia, durata, colore e densità di luce, quantità di fumo, distanza minima in blocchi, effetto sugli animali 0–3). Mai F4, T2, P2 al pubblico. *Senza il gioco:* `ProdottoPirotecnicoTest` controlla che ogni nome sia unico, che nessun nome inventato coincida con un marchio vero (elenco di nomi bloccati), che nessuna voce F3 sia in vendita libera, che ogni prodotto abbia tutti i campi. *Immagini e suoni:* una tavola illustrata del catalogo generata in Python (anteprima senza il gioco). *Si appoggia a:* `core`, `arredi`, `food`, `economy`.

La tabella dei riferimenti (nomi veri **solo qui**; il comportamento è quello che un passante vede e sente, secondo etichette e filmati pubblici; per la legalità vedi il punto 16):

| Riferimento reale | Famiglia e categoria | Nome del gioco | Comportamento in gioco |
|---|---|---|---|
| Zeus | petardo a scoppio, classe sonora 2 | **Tuonetto** | botto secco, un colpo, poco fumo bianco, lampo piccolo |
| SuperZeus | petardo, classe 3 | **Tuonone** | botto più grave, eco tra i palazzi, fumo grigio basso |
| Magnum | petardo, classe 4 | **Cannoncino** | botto forte con coda, vetri che vibrano (suono delle imposte), cani che abbaiano |
| MegaMagnum | petardo, classe 5 (la più alta) | **Gran Cannone** | il più forte del catalogo, allarme delle auto, nube di fumo che sale |
| Mini ciccioli | petardini a scoppio piccolo | **Schiocchetti** | tanti colpetti piccoli in fila |
| Treccia di petardini (miccia lunga) | raffica a catena | **Treccia Scoppiettante** | serie di scoppi ravvicinati, nuvola bassa |
| «Raudo» (termine popolare per il botto forte) | petardo, classe 3 | **Rauduni** | rumore forte unico |
| Stelline / bacchette scintillanti | F1 | **Stellina del Corso** | scintille bianche, sfrigolio, nessun botto |
| Bengala / bengala a pioggia | F1 | **Fiammella Colorata**, **Pioggia di Luce** | luce colorata ferma, fumo leggero |
| Fontana | F1–F2 | **Fontana delle Saline** | getto di scintille alto 2–4 blocchi, sibilo, 20–40 s |
| Candela romana | F2 | **Cero di Tramontana** | cinque-dieci palle di luce a intervalli, piccoli colpi sordi |
| Batteria / torta | F2–F3 | **Batteria Mura**, **Torta Colombaia** | molti tiri, fiori di luce in aria, rombo ripetuto |
| Razzo | F2 | **Razzetto Gabbiano** | sibilo, salita, un fiore di luce, una pioggia di scintille |
| Girandola / girandola a terra | F1–F2 | **Girandola del Mulino** | gira con sibilo e scintille |
| Trottola | F1 | **Strummula di Fuoco** | gira sul posto, luce bassa (richiama il gioco sicilano) |
| Fumogeno colorato | P1/F1 | **Fumo di Scirocco** | nuvola colorata, nessun suono |
| Lancia-coriandoli / schiocchi | F1 | **Schiocco di Carnevale** | pop e coriandoli (riusa quelli del Carnevale) |
| Pallina a lancio, «saltatappi» | F1 | **Saltarello** | piccolo schiocco, salto |
| Spettacolo professionale | F4 | **Fuochi della Marina** | solo dai professionisti, mai dal giocatore |

**[CB-2] L'etichetta che si legge.** *Vede e fa:* passando il puntatore su un prodotto, o aprendo la confezione, legge l'etichetta: nome, categoria, tipo, età minima, distanza di sicurezza, avvertenze, modo di accensione, fabbricante e lotto inventati, «marchio UE» del gioco [2]. *La città:* chi vende rimprovera chi non guarda l'etichetta; la polizia controlla che il prodotto sia con etichetta. *Regole e dati:* `EtichettaPirotecnica` generata dal catalogo; un prodotto «senza etichetta» è sempre illegale e non si compra. *Senza il gioco:* test che ogni prodotto produca un'etichetta completa e che un prodotto senza etichetta sia riconosciuto come abusivo. *Immagini e suoni:* etichette disegnate in Python a più lingue (siciliano e italiano accanto); icone: persona e distanza, mano e miccia, occhi protetti. *Si appoggia a:* `arredi`, `dialogue`, `usi`.

**[CB-3] I controlli di vendita (età e categoria).** *Vede e fa:* il commesso chiede il documento e l'età; ai minori di 14 anni non vende nulla di pirotecnico; ai minori di 18 non vende F2; l'F3 solo con titolo; l'F4 mai. *La città:* il negozio apposta il cartello dei divieti e ricorda l'ordinanza. *Regole e dati:* `VenditaPirotecnica.controlla(profilo, prodotto, data)` restituisce esito e motivo; l'età viene dal profilo e dalla carta d'identità del gioco. *Senza il gioco:* tabella di casi (età × categoria × data × ordinanza) con esito atteso. *Immagini e suoni:* cartello «Vietato ai minori» disegnato; voce del commesso sintetizzata. *Si appoggia a:* `economy`, `usi`, `justice`, `residents`.

**[CB-4] L'ordinanza del sindaco.** *Vede e fa:* il 30 dicembre la Gazzetta e l'albo dicono che c'è l'ordinanza; cartelli all'ingresso del Comune; il giocatore può leggerla (testo del gioco, non copiato). *La città:* in vigore dal 31 dicembre al 6 gennaio (impostazione di serie); lascia ammesse fontane, stelline, bengala e simili; i prodotti con scoppio sono vietati. *Regole e dati:* `OrdinanzaBotti` (periodo, ambito, prodotti ammessi, multa 500–5.000 ≈ in monete del gioco, sequestro); configurabile (`capodanno.ordinanza=on/off/storica`). *Senza il gioco:* test su date (31 dicembre incluso, 6 gennaio incluso, 7 gennaio escluso) e su ogni prodotto del catalogo. *Immagini e suoni:* pagina dell'albo disegnata; ticchettio dell'affissione. *Si appoggia a:* `civic`, `justice`, `phone`, `dialogue`.

**[CB-5] Il calendario di San Silvestro.** *Vede e fa:* trova nel `/trapani calendario` un giorno «31 dicembre» e, con un interruttore, la **data vera** (`events.realNewYear`, sul modello di `events.realHolyWeek`). *La città:* il giorno 0 del ciclo diventa San Silvestro (il Mercatino finisce alle 21:30); la Gazzetta annuncia il programma, l'ordinanza e il consiglio sugli animali. *Regole e dati:* `CapodannoCalendario` (giorno, ore delle fasi); gli stessi orari valgono per i server con data vera. *Senza il gioco:* test su ciclo di 28 giorni, anno bisestile, data vera. *Immagini e suoni:* manifesto del programma. *Si appoggia a:* `events`, `phone`, `civic`.

**[CB-6] I negozi autorizzati e la stagione di vendita.** *Vede e fa:* da una settimana prima apre un negozio di articoli da festa e cartoleria con licenza; ai supermercati e ai tabaccai compare uno scaffale di **soli prodotti piccoli** (stelline, fontane piccole, coriandoli) senza scoppio; la fila c'è il 30 e il 31. *La città:* tre punti: «Articoli da Festa Mastro Peppe» (nome inventato), la cartoleria del Corso, il banco in un grande magazzino; orari 9–13 e 16–20, il 31 fino alle 19. Stagione di partenza ≈ 26–31 dicembre (da verificare per la realtà). *Regole e dati:* `NegozioPirotecnico` (licenza, limite di merce a deposito, assortimento che dipende dal tipo di negozio); i prezzi sono del gioco. *Senza il gioco:* test su limite di deposito, orari e assortimento. *Immagini e suoni:* modello di scaffale e banco pirotecnico (Blockbench), cartelli; campanello e registratore di cassa sintetizzati. *Si appoggia a:* `economy`, `world`, `food`, `usi`.

### Le cose più semplici, in mano al giocatore

**[CB-7] Stelline, fontane e bengala (le luci senza scoppio).** *Vede e fa:* accende una stellina con l'accendino, tiene la fontana a terra su una pietra, guarda il bengala; sono i prodotti sempre ammessi, anche con l'ordinanza. *La città:* i bambini e le famiglie li accendono in cortile e sul Corso dalle 21. *Regole e dati:* `AccensioneLuce` (tempo di miccia 3 s, durata 20–60 s, luce che illumina in modo fioco, distanza); nessun danno ad altro. *Senza il gioco:* test su durata e stato finale (consumato, spento). *Immagini e suoni:* modello della stellina e della fontana; sfrigolio sintetizzato con rumore filtrato; particelle di scintille. *Si appoggia a:* `usi`, `arredi`, `world`.

**[CB-8] I botti per classe sonora.** *Vede e fa:* il giocatore adulto, dove non c'è ordinanza, accende un petardo del catalogo: miccia visibile, allontanamento, lo scoppio con lampo e fumo. *La città:* chi è vicino sussulta; i cani del cortile abbaiano; gli anziani aprono le finestre. *Regole e dati:* `BottoPlan` (miccia ≈ 3 s, classe sonora 1–5, distanza minima ≈ 3 blocchi per i piccoli, 6 per i forti; **mai danni a persone, animali, oggetti, terreno**). Il prodotto con scoppio non si può accendere in mano né lanciare contro persone o animali: si posa a terra (il gioco rifiuta il resto). *Senza il gioco:* test sulle classi, sui rifiuti e sull'assenza di blocchi modificati. *Immagini e suoni:* modello del petardo piccolo (rosso e carta); animazione della miccia; fumo bianco. *Si appoggia a:* `usi`, `core`, `justice`.

**[CB-9] La sintesi dei suoni.** *Vede e fa:* sente cinque botti diversi, la fontana, il sibilo del razzo, il rombo della batteria, tutti sintetizzati da zero. *La città:* il suono arriva ai palazzi e ai vicoli con ritardo e riflessi (nei vicoli stretti del centro rimbalza), da lontano è ovattato e più grave. *Regole e dati:* `SuonoBotto` genera campioni da parametri (altezza, durata, attacco, rumore, eco, filtro) senza file scaricati; attenuazione con la distanza e ritardo (≈ 3 blocchi per 10 ms di gioco, valore di partenza). *Senza il gioco:* test dell'inviluppo (picco entro la durata, assenza di clipping, energia crescente con la classe sonora), anteprima in WAV generata da Python. *Immagini e suoni:* forme d'onda disegnate; nessuno scaricamento. *Si appoggia a:* `core` (suoni), `dialogue`.

**[CB-10] Il fumo e la luce.** *Vede e fa:* nuvole bianche e grigie rimaste a mezz'aria nei vicoli, lampi che illuminano le facciate; con vento di maestrale il fumo se ne va, con lo scirocco resta. *La città:* dopo mezzanotte il Corso ha una foschia di fumo che si vede dalle Mura. *Regole e dati:* `FumoPlan` (densità per prodotto, tempo di dissolvenza, deriva con il vento del giorno dell'evento già presente); tetto di particelle per client. *Senza il gioco:* test sulla somma del fumo e sul tetto; anteprima del cielo con i punti. *Immagini e suoni:* texture di fumo disegnate in Python. *Si appoggia a:* `events` (vento), `world`.

**[CB-11] Le regole di sicurezza che si vedono.** *Vede e fa:* un cerchio sul terreno mostra la distanza minima; un messaggio dice «troppo vicino» se qualcuno è entro il cerchio; sulla confezione la distanza è in blocchi. *La città:* i cittadini si spostano fuori dal cerchio. *Regole e dati:* `DistanzaSicurezza` (raggio dalla etichetta); se il giocatore resta nel cerchio, il prodotto non parte. *Senza il gioco:* test dei raggi e dei casi limite. *Immagini e suoni:* anello disegnato in particelle. *Si appoggia a:* `usi`, `core`.

**[CB-12] Le impostazioni di volume e di effetti.** *Vede e fa:* nelle opzioni trova «Botti: volume massimo», «Particelle: poche/normali», «Lampi: spenti», «Solo luci (senza botti)», «Notte tranquilla», e il testo scritto per i botti già previsto dalla fase 14. *La città:* a «Notte tranquilla» la città si comporta come se l'ordinanza fosse rispettata alla lettera. *Regole e dati:* `CapodannoOpzioni` (volume 0–100, particelle, flash, sottotitoli, spettacolo professionale sì/no), legato a `accessibility.reduceEffects`. *Senza il gioco:* test che ogni opzione tagli davvero i prodotti, e che la frequenza dei lampi non superi **tre al secondo** per chi è sensibile alla luce. *Immagini e suoni:* pannello opzioni. *Si appoggia a:* `core`, `usi`.

**[CB-13] Le didascalie dei suoni (per chi non sente).** *Vede e fa:* se attivo, una riga appare per i rumori forti: «[botto vicino, a est]», «[rombo di una batteria]». *La città:* la didascalia segue la direzione e la distanza. *Regole e dati:* `DidascaliaSuono` (testi, direzione, soglia). *Senza il gioco:* test dei testi per ogni classe. *Immagini e suoni:* solo testo. *Si appoggia a:* `core`.

### La città nel giorno di San Silvestro

**[CB-14] La giornata dei preparativi.** *Vede e fa:* il 31 dicembre mattina la città è in fermento: code alla pescheria, al panificio e alla pasticceria, il mercato, i negozi con il «chiudiamo alle 14». *La città:* dalle 8 alle 13 i residenti con famiglia fanno la spesa (≈ 70% del censimento), dalle 14 a casa a cucinare; i negozi chiudono prima. *Regole e dati:* `GiornataSilvestro` (finestre orarie per profilo; code più lunghe del normale di 3×; assortimenti: pesce, dolci, spumante, lenticchie). *Senza il gioco:* test sulle fasce orarie e sulle code. *Immagini e suoni:* cartelli «chiusura anticipata», vetrine con panettoni e dolci. *Si appoggia a:* `residents`, `world`, `food`, `economy`.

**[CB-15] Il cenone in casa.** *Vede e fa:* il giocatore può essere invitato a un cenone; porta un dolce o una bottiglia; la tavola ha lenticchie, sfincione, arancine, involtini, cassata e spumante. *La città:* famiglie con ospiti dalle 20:30; i vicini che portano qualcosa; i nonni a capotavola. *Regole e dati:* `CenoneInvito` (famiglie, cibi del gioco, regalo apprezzato); la reputazione con la famiglia sale con il regalo giusto. *Senza il gioco:* test sul menu e sul calcolo dell'apprezzamento. *Immagini e suoni:* tavola apparecchiata (Blockbench), vassoi, bicchieri. *Si appoggia a:* `residents`, `food`, `dialogue`, `realestate`, `phone`.

**[CB-16] Il discorso del Presidente e la tv.** *Vede e fa:* alle 20:30 (da verificare l'ora) nelle case la tv fa la voce del discorso di fine anno (testo originale del gioco, senza nome vero del presidente) mentre la famiglia ascolta. *La città:* le strade si svuotano per dieci minuti. *Regole e dati:* `DiscorsoTv` (finestra, voce del gioco). *Senza il gioco:* test su finestra e sul fatto che nessun personaggio reale venga nominato. *Immagini e suoni:* televisore con luce, mormorio. *Si appoggia a:* `arredi`, `residents`, `dialogue`.

**[CB-17] La piazza: concerto, conto alla rovescia, spettacolo.** *Vede e fa:* dalle 22:30 piazza Municipio ha il palco e un gruppo; alle 23:59 il conto alla rovescia a voce alta; a mezzanotte lo **spettacolo professionale** parte dal mare. *La città:* qualche centinaio di cittadini in piazza (secondo la grandezza), vigili urbani, ambulanza di guardia; i fuochi ufficiali partono dall'acqua, mai da banchine o muri, come quelli della Madonna (luogo da verificare, la fonte parla di «baia di Naxos» [9]). *Regole e dati:* `PiazzaCapodanno` (ora del conto alla rovescia, programma, durata dello spettacolo ≈ 8 minuti, ordine dei quadri); `SincronizzaMezzanotte` per il multiplayer. *Senza il gioco:* test sul conto (60 secondi esatti, tolleranza del tick) e sul programma. *Immagini e suoni:* palco, transenne, luci (Blockbench); musica sintetizzata (marcetta e ritmo da festa); applauso e conto sintetizzati. *Si appoggia a:* `events`, `civic`, `world`, `vehicles` (chiusura strade).

**[CB-18] La mezzanotte: la curva dei botti.** *Vede e fa:* la città si riempie di suono: i primi colpi alle 23:30, il picco tra le 00:00 e le 00:10, poi la coda fino alle 01:30. *La città:* la frazione di residenti che spara segue una curva (≈ 0,5% alle 23:30, 12% a mezzanotte, 3% all'una, 0,5% alle due; valori di partenza), regolata dall'ordinanza e dalla zona (centro storico meno, periferie e case di campagna di più). *Regole e dati:* `MezzanottePlan` (curva, regola di zona, vincolo di rumore per giocatore). *Senza il gioco:* test sulla curva (somma, massimo alle 00:00–00:10) e su `ordinanza=on` (solo prodotti ammessi). *Immagini e suoni:* cielo notturno con lampi (anteprima in Python); rumore di fondo di botti lontani sintetizzato. *Si appoggia a:* `residents`, `events`, `core`.

**[CB-19] Cittadini che sparano dai balconi e dalla strada.** *Vede e fa:* vede i vicini sul balcone con la stellina o la fontana, un gruppo di ragazzi sul marciapiede con i petardini, una famiglia in cortile. *La città:* profili: adulti in famiglia (stelline e fontane), ragazzi (petardi piccoli, quando l'ordinanza non c'è o non la rispettano), anziani (stanno in casa e guardano). *Regole e dati:* `ProfiloSparo` (probabilità per età, famiglia, zona, rispetto dell'ordinanza); chi viola ha un rischio di controllo. *Senza il gioco:* test delle probabilità e della distribuzione. *Immagini e suoni:* gesto di accensione, balcone illuminato. *Si appoggia a:* `residents`, `world`, `arredi`.

**[CB-20] I bambini con le stelline.** *Vede e fa:* due-tre bambini in cortile, accompagnati dai genitori, con le stelline; fanno il gesto del cerchio; i genitori li richiamano. *La città:* dalle 20:30 alle 22 nei cortili e sul Corso; i genitori restano a un passo. *Regole e dati:* `BambiniStelline` (età minima del gioco 6 anni, adulto vicino ≤ 2 blocchi); senza adulto, i bambini non accendono. *Senza il gioco:* test su «adulto vicino». *Immagini e suoni:* bambini (esistenti) con animazione. *Si appoggia a:* `residents`, `personaggi`, `dialogue`.

**[CB-21] Gli anziani che si lamentano.** *Vede e fa:* signore alle finestre che dicono «Sti botti! Povera bestia!»; il giocatore può rispondere, calmarle o chiamare la Polizia Municipale. *La città:* dalle 23 alle 02; qualche telefonata alla centrale (notizia al mattino). *Regole e dati:* `LamentoAnziano` (probabilità, battute in siciliano e italiano). *Senza il gioco:* test sulle battute e sul volume. *Immagini e suoni:* finestra con persona, battiti. *Si appoggia a:* `residents`, `dialogue`, `phone`.

**[CB-22] I cani che si nascondono e gli uccelli che scappano.** *Vede e fa:* i cani del gioco abbaiano o si infilano sotto il letto o in un angolo; gli uccelli delle saline si alzano in volo; il giocatore può restare accanto al cane per calmarlo. *La città:* i proprietari li tengono in casa; i randagi corrono. *Regole e dati:* `PaurAnimali` (soglia della classe sonora 2, tempo di recupero 20 minuti, scudo con porta chiusa); mai danni agli animali. *Senza il gioco:* test su soglia e recupero. *Immagini e suoni:* animazione «cane che trema»; abbaio e guaito sintetizzati (nessuno scaricamento). *Si appoggia a:* `personaggi`, `world`.

**[CB-23] Le chiese: il Te Deum e la messa del primo dell'anno.** *Vede e fa:* la sera del 31 una funzione di ringraziamento (Te Deum, da verificare l'orario a Trapani), e il primo gennaio le messe; in chiesa niente botti. *La città:* i fedeli (circa un decimo delle famiglie) alle 17–18 del 31; la mattina del primo, dalle 10:30. *Regole e dati:* `FunzioniFineAnno` (orari, partecipanti). *Senza il gioco:* test degli orari. *Immagini e suoni:* chiesa (esistente), campane già previste. *Si appoggia a:* `events`, `civic`.

**[CB-24] Il brindisi e gli auguri a mezzanotte.** *Vede e fa:* alle 00:00 tutti si abbracciano, brindano, cantano gli auguri; una frase in siciliano («Bon annu!», da verificare con un parlante). *La città:* dopo il conto alla rovescia, un minuto di abbracci. *Regole e dati:* `BrindisiMezzanotte` (gesti, relazioni +1 con i presenti). *Senza il gioco:* test su relazioni. *Immagini e suoni:* bicchieri, tappo di spumante sintetizzato. *Si appoggia a:* `dialogue`, `residents`, `phone`.

**[CB-25] Gli auguri sul telefono.** *Vede e fa:* a mezzanotte il telefono si riempie di messaggi, alcuni in coda per la rete; si possono rispondere. *La città:* ogni contatto manda un messaggio (testi in siciliano e in italiano). *Regole e dati:* `AuguriTelefono` (messaggio per relazione; la rete occupata ritarda di 1–2 minuti). *Senza il gioco:* test su relazione e ritardo. *Immagini e suoni:* app messaggi (esistente). *Si appoggia a:* `phone`.

**[CB-26] Il veglione e i locali aperti fino a tardi.** *Vede e fa:* bar, locali e il veglione in piazza della Loggia a Erice con DJ e spettacolo; i prezzi salgono per la serata. *La città:* aperti fino alle 03; i giovani in giro. *Regole e dati:* `VeglioneLocale` (orari, prezzo, biglietto). *Senza il gioco:* test su orari e prezzi. *Immagini e suoni:* luci dei locali, musica sintetizzata. *Si appoggia a:* `economy`, `world`, `viaggi`.

### I controlli e le notizie

**[CB-27] Le pattuglie e i controlli.** *Vede e fa:* pattuglie della Polizia Municipale e di altre forze in centro; fermano chi spara prodotti vietati dall'ordinanza; il giocatore può spiegare, pagare la multa o farsi sequestrare il materiale. *La città:* due-quattro pattuglie in città (valore di gioco), concentrate in centro e a Borgo Annunziata; la sanzione è quella dell'ordinanza. *Regole e dati:* `ControlloBotti` (probabilità di controllo, sanzioni 500–5.000 ≈, sequestro e confisca, recidiva). Nessuna scena di violenza. *Senza il gioco:* test su sanzioni e recidiva. *Immagini e suoni:* auto e uniformi (esistenti). *Si appoggia a:* `justice`, `vehicles`, `usi`.

**[CB-28] Il venditore abusivo e i sequestri (solo come fenomeno).** *Vede e fa:* una figura inventata offre «merce senza etichetta» in un cortile; il giocatore può rifiutare, segnalare alla polizia, oppure essere fermato se compra. *La città:* è un personaggio qualunque, **senza clan**; i sequestri finiscono in una notizia con le cifre del tipo «tonnellate sequestrate in Italia» e «nessun ferito se c'è controllo». *Regole e dati:* `VenditaAbusiva` (non vende mai a minori; la merce non ha descrizioni tecniche; l'acquisto porta sanzione e sequestro). *Senza il gioco:* test che il testo non contenga dettagli tecnici e che la merce non sia mai attivabile. *Immagini e suoni:* borsone, sacchetto anonimo. *Si appoggia a:* `racket` (solo per tenere separato il fenomeno), `justice`, `phone`.

**[CB-29] La Gazzetta del primo gennaio.** *Vede e fa:* la mattina la Gazzetta racconta la notte: «Notte tranquilla in città», «tre accessi al pronto soccorso per piccole ustioni», «un cane ritrovato». *La città:* le cifre vengono dalla notte vera del gioco. *Regole e dati:* `BilancioNotte` (conteggi di multe, sequestri, accessi, cani smarriti, incendi di sterpaglie); i testi sono sobri. *Senza il gioco:* test che i testi usino solo cifre del gioco e che manchino nomi. *Immagini e suoni:* pagina del giornale. *Si appoggia a:* `phone`, `civic`, `justice`.

### Gli incidenti e i collegamenti con gli altri studi

**[CB-30] Gli accessi al pronto soccorso per le ustioni.** *Vede e fa:* se il giocatore tiene una stellina troppo a lungo o ignora l'avviso di distanza, si scotta le dita: messaggio chiaro, danno piccolo, «chiama l'ambulanza o vai in pronto soccorso». *La città:* nella notte ci sono pochi casi di «mani scottate» tra i cittadini, curati con la guardia medica. *Regole e dati:* `IncidenteBotti` (tipi: ustione lieve, trauma acustico lieve; mai danni gravi in gioco, solo nelle notizie), con consegna a `ospedale` (altro studio). *Senza il gioco:* test che nessun incidente uccida o mutili e che ogni caso porti a una cura. *Immagini e suoni:* fasce e garze. *Si appoggia a:* `usi`, `residents`, ospedale (studio a parte).

**[CB-31] L'ambulanza e il pronto soccorso di guardia.** *Vede e fa:* un'ambulanza ferma a un angolo della piazza; la sera si vede entrare in servizio. *La città:* turni rinforzati la notte del 31. *Regole e dati:* `PostoSoccorsoSilvestro` (posizione, turni); gancio allo studio dell'ospedale. *Senza il gioco:* test su orari e posizione. *Immagini e suoni:* ambulanza (esistente), sirena. *Si appoggia a:* `vehicles`, ospedale (studio a parte).

**[CB-32] Le sterpaglie e i vigili del fuoco.** *Vede e fa:* ai margini della città, dove l'erba è secca, una scintilla può far partire un principio d'incendio **astratto** (fumo e allarme, nessun blocco che brucia); chiama i vigili del fuoco. *La città:* la sera dopo le 23 qualche chiamata; i vigili arrivano. *Regole e dati:* `RischioSterpaglie` (zona, stagione, vento, probabilità ≈ 2% per prodotto acceso su erba secca); consegna a `caserma` (altro studio). *Senza il gioco:* test sulla probabilità e sul fatto che nessun blocco venga modificato. *Immagini e suoni:* fumo e allarme. *Si appoggia a:* `world`, vigili del fuoco (studio a parte).

**[CB-33] Il cane scappato.** *Vede e fa:* un vicino racconta che il suo cane è scappato per i botti; il giocatore lo cerca la mattina e lo riporta. *La città:* il cane si nasconde in luoghi riparati (sotto una scala, in un cortile). *Regole e dati:* `CaneScappato` (posizioni possibili, ricompensa piccola: una cassatella e la stima del vicino). *Senza il gioco:* test che il cane sia sempre ritrovabile. *Immagini e suoni:* cane (esistente), collare. *Si appoggia a:* `personaggi`, `residents`, `missions`.

### La mattina dopo e i giorni dopo

**[CB-34] I resti per strada.** *Vede e fa:* all'alba del primo gennaio il Corso, la piazza e il lungomare sono pieni di cartoni, tubi vuoti, stoppini bruciacchiati, lattine; la quantità dipende da quanti prodotti sono stati accesi. *La città:* le strade del centro sono più sporche di quelle di periferia. *Regole e dati:* `RestiBotti` (decorazioni sul terreno, tetto di 400 per client, nessun danno al terreno). *Senza il gioco:* test sul numero e sul tetto. *Immagini e suoni:* texture dei cartoni e dei tubi disegnate in Python. *Si appoggia a:* `world`, `core`.

**[CB-35] La scopa dei netturbini.** *Vede e fa:* dalle 6:30 i mezzi e gli operatori del servizio di igiene urbana (nome del gioco) spazzano le vie; entro le 10 il centro è pulito. *La città:* squadre di tre persone, camioncino, soffiatore. *Regole e dati:* `PuliziaMattino` (itinerario, velocità, tempo di pulizia per strada). *Senza il gioco:* test sul percorso e sul tempo. *Immagini e suoni:* camioncino e scopa (Blockbench); rombo del soffiatore sintetizzato. *Si appoggia a:* `vehicles`, `civic`, `world`.

**[CB-36] Il volontariato per ripulire.** *Vede e fa:* un gruppo di volontari invita a raccogliere i resti sul lungomare; si ricevono un caffè e la stima del quartiere. *La città:* l'associazione è inventata; dalle 9. *Regole e dati:* `RaccoltaResti` (conteggio, ricompensa in relazione, mai denaro). *Senza il gioco:* test sul conteggio. *Immagini e suoni:* guanti, sacchi. *Si appoggia a:* `civic`, `missions`.

**[CB-37] La città che dorme.** *Vede e fa:* la mattina del primo dell'anno la città è silenziosa: negozi chiusi, strade vuote fino alle 10, i bar che aprono tardi, le famiglie al pranzo. *La città:* la routine dei residenti slitta di tre ore; la pasticceria apre dalle 8:30 per i dolci. *Regole e dati:* `PrimoDellAnno` (calendario degli orari). *Senza il gioco:* test dello slittamento. *Immagini e suoni:* cielo limpido, rumore di fondo lieve. *Si appoggia a:* `residents`, `economy`, `world`.

**[CB-38] I conti di fine anno.** *Vede e fa:* la Gazzetta ricorda quanto si è speso in botti e quanto in tavola; il giocatore vede i prezzi e il proprio portafoglio. *La città:* le famiglie con poco spendono meno e comprano le stelline. *Regole e dati:* `ConsumiSilvestro` (spesa per famiglia, reddito, prodotti). *Senza il gioco:* test sul bilancio. *Immagini e suoni:* grafico (anteprima senza il gioco). *Si appoggia a:* `economy`, `food`.

**[CB-39] L'Epifania, la Befana e la fine dell'ordinanza.** *Vede e fa:* il 6 gennaio la Befana dei bambini (dolci, calze), l'ordinanza finisce a mezzanotte. *La città:* i negozi pirotecnici chiudono; i prodotti rimasti si ritirano. *Regole e dati:* `FineStagione` (6 gennaio, calze, fine ordinanza). *Senza il gioco:* test sulla data. *Immagini e suoni:* calza. *Si appoggia a:* `events`, `residents`.

### Le idee più ambiziose

**[CB-40] Lo spettacolo professionale con il cordone di sicurezza.** *Vede e fa:* il giocatore può offrirsi volontario nel **cordone di sicurezza** dello spettacolo: tiene la gente lontano dal molo, controlla i varchi, sorveglia il pubblico; non maneggia mai prodotti professionali (F4). *La città:* squadra di fuochisti autorizzati su un barcone; guardia costiera e vigili. *Regole e dati:* `CordoneSpettacolo` (posti, turni); l'F4 è sempre «solo professionisti». *Senza il gioco:* test sui turni e sulla distanza. *Immagini e suoni:* barcone, tubi stilizzati (nessun dettaglio tecnico), pettorine. *Si appoggia a:* `civic`, `events`, `vehicles`.

**[CB-41] Il cielo di Capodanno (grammatica dei fuochi professionali).** *Vede e fa:* quadri di fuochi (palme, fiori, pioggia d'oro, finale con grande rombo), costruiti da forme di luce e suono sintetizzato. *La città:* lo spettacolo dura circa 8 minuti e termina con il grande finale. *Regole e dati:* `SpettacoloPlan` (sequenza, forme, colori, ritardo di suono dal colpo). *Senza il gioco:* test della sequenza e anteprima disegnata. *Immagini e suoni:* particelle a più strati; suoni da zero. *Si appoggia a:* `events` (fuochi già presenti).

**[CB-42] I fuochi nei comuni della provincia.** *Vede e fa:* chi viaggia trova a Erice (piazza della Loggia) e in altri paesi serate diverse, con ordinanze diverse. *La città:* ogni comune ha un programma; alcuni vietano, altri no (da verificare comune per comune). *Regole e dati:* `CapodannoProvincia` (tabella per comune). *Senza il gioco:* test sul programma per comune. *Immagini e suoni:* piazza di Erice. *Si appoggia a:* `viaggi`, `events`.

**[CB-43] La nottata sicura: autobus, tassisti, etilometro.** *Vede e fa:* autobus notturni, taxi, posti di blocco con etilometro. *La città:* controllo dopo mezzanotte; chi ha bevuto non deve guidare. *Regole e dati:* `NottataStrade` (posti di blocco, test alcol del gioco). *Senza il gioco:* test su soglia e sanzioni. *Immagini e suoni:* paletta, auto blu. *Si appoggia a:* `vehicles`, `justice`.

**[CB-44] La «Notte tranquilla» di quartiere.** *Vede e fa:* un comitato di quartiere propone un Capodanno con luci e musica ma senza scoppi; si firma l'impegno; il quartiere vince una targa. *La città:* i vicini del rione partecipano. *Regole e dati:* `ComitatoNotteTranquilla` (adesioni, effetto sul numero di botti del rione). *Senza il gioco:* test sull'effetto. *Immagini e suoni:* lanterne e musica. *Si appoggia a:* `civic`, `realestate`, `residents`.

## 5. Rischi e tutele

- **Istruzioni dannose.** Nessun dettaglio su composizione, polveri, quantità, costruzione, modifica o prodotti fatti in casa: i prodotti del gioco hanno solo effetti visibili (suono, luce, fumo). `ContenutiTest` va esteso con le parole proibite (miscela, polvere, carica, modificare, artigianale, «fai da te») e con i nomi bloccati dei marchi veri.
- **Marchi.** I nomi veri compaiono solo in questo studio; nel gioco ogni nome è inventato. I nomi dei prodotti clandestini che le fonti collegano a personaggi veri non vanno mai usati.
- **Violenza.** Nessun prodotto danneggia persone, animali o oggetti; il terreno non esplode; il fuoco è astratto. Le ustioni lievi sono didattiche, gli incidenti gravi stanno solo nelle notizie.
- **Mafia e territorio.** Il mercato abusivo non ha clan; nessuna città vera è collegata a un gruppo; nessuna attività reale compare in un contesto di illegalità.
- **Salute e sensibilità.** Rumori forti e lampi: tetto di tre lampi al secondo, volume massimo regolabile, didascalie, modalità «Notte tranquilla», avvisi prima dell'evento; attenzione a chi ha paura dei suoni.
- **Animali.** Si rappresenta il disagio, mai la crudeltà; nessun cane è ferito.
- **Religione e vittime.** Il Te Deum e le messe sono rispettati; nessuna battuta sui feriti.
- **Dati incerti.** Ordinanza 2026, programma del 2026, ora del Te Deum, usanze trapanesi del 31 dicembre, legalità dei singoli nomi commerciali, età minime dell'F2: da verificare.
- **Prestazioni.** Particelle e suoni di mezzanotte possono pesare: tetto per client, distanza di taglio, pochi suoni lunghi.
- **Dipendenza dagli altri studi.** Ospedale e vigili del fuoco sono studi a parte: qui solo gli agganci.

## 6. Domande per il proprietario

1. I quattro nomi che ha indicato (Zeus, SuperZeus, Magnum, MegaMagnum) sono nomi commerciali di prodotti veri di categoria F2 (vedi il punto 16): nel gioco, con nomi inventati, li metto in negozio come petardi con etichetta (classe sonora 2–5), oppure solo come «merce senza etichetta» sequestrata?
2. Il 31 dicembre del gioco è l'ultimo giorno del ciclo (il 27; il codice delle fasi 27 e 29 lo conta già così, e il giorno 0 è il primo dell'anno), oppure lo vuole solo con la data vera (`events.realNewYear`)?
3. L'ordinanza di serie sia quella del 2024 (divieto dei prodotti con scoppio, consentite stelline e fontane), oppure preferisce che nel gioco non ci sia divieto, con i controlli solo come multa dopo l'avviso?
4. Il giocatore può restare ferito dai botti? Propongo ustioni lievi che portano al pronto soccorso, senza danni gravi; va bene o preferisce nessuna ferita?
5. Lo spettacolo professionale parta dal mare accanto alla Colombaia (come quelli della Madonna) o da piazza Municipio?
6. Vuole la modalità scuola senza botti, con solo stelline e fontane?
7. Per le usanze di Trapani il 31 dicembre (pesce, dolci, Te Deum) c'è qualcuno del posto che possa verificarle?

## 7. Fase proposta per la roadmap

```markdown
## Fase 31 — La notte di San Silvestro ⏳ (richiesta del 20 dicembre 2026; da [studi/CAPODANNO_BOTTI.md](studi/CAPODANNO_BOTTI.md) [CB])

**Catalogo, regole e negozi**

⏳ Il catalogo dei prodotti pirotecnici con nomi inventati: una trentina di articoli (petardi per classe sonora, stelline, fontane, bengala, candele, batterie, razzetti, girandole, fumogeni, lancia-coriandoli), con categoria, età, distanza, miccia e comportamento; nessuna F4, nessun marchio vero, nomi bloccati nei test [CB-1]. L'etichetta con distanza, età, avvertenze e fabbricante inventato [CB-2].

⏳ I controlli di vendita: età, categoria e documento al banco; le licenze e le scorte dei negozi autorizzati; lo scaffale piccolo ai supermercati; la stagione di vendita dal 26 al 31 dicembre [CB-3, CB-6].

⏳ L'ordinanza del sindaco: periodo dal 31 dicembre al 6 gennaio, prodotti ammessi e vietati, sanzioni e sequestro, configurabile; il calendario del 31 dicembre nel ciclo o con la data vera [CB-4, CB-5].

**Suoni, luci e opzioni**

⏳ Le accensioni in mano al giocatore: stelline, fontane e bengala; i botti a terra con miccia e distanza; nessun danno e nessun blocco modificato [CB-7, CB-8, CB-11]. La sintesi dei suoni da zero, con eco nei vicoli e ritardo con la distanza [CB-9]; fumo e luce che seguono il vento [CB-10].

⏳ Le impostazioni: volume massimo, particelle, lampi (al più tre al secondo), «solo luci», «Notte tranquilla»; le didascalie dei suoni; il legame con `accessibility.reduceEffects` [CB-12, CB-13].

**La città nel giorno e nella notte**

⏳ La giornata dei preparativi (code, spesa, chiusure anticipate), il cenone nelle case, il discorso in tv, il Te Deum e le messe del primo dell'anno [CB-14, CB-15, CB-16, CB-23].

⏳ La piazza: concerto, conto alla rovescia, spettacolo professionale dal mare; la curva dei botti di mezzanotte; i cittadini sui balconi e in strada, i bambini con le stelline, gli anziani che si lamentano; il brindisi, gli auguri sul telefono e i locali aperti [CB-17, CB-18, CB-19, CB-20, CB-21, CB-24, CB-25, CB-26].

⏳ Gli animali: cani che si nascondono, uccelli che si alzano, il cane scappato da ritrovare [CB-22, CB-33].

**Controlli, notizie e collegamenti**

⏳ Le pattuglie e le multe; il venditore abusivo e i sequestri come fenomeno, senza clan; la Gazzetta del primo gennaio con il bilancio della notte [CB-27, CB-28, CB-29].

⏳ Gli agganci con ospedale e vigili del fuoco: le ustioni lievi che portano al pronto soccorso, l'ambulanza di guardia, le sterpaglie [CB-30, CB-31, CB-32].

**La mattina dopo**

⏳ I resti per strada, la scopa dei netturbini, i volontari, la città che dorme, i conti di fine anno, l'Epifania e la fine dell'ordinanza [CB-34, CB-35, CB-36, CB-37, CB-38, CB-39].

**Più ambizioso**

⏳ Il cordone di sicurezza dello spettacolo, la grammatica dei fuochi professionali, i fuochi nei comuni della provincia, la nottata sicura con l'etilometro, la «Notte tranquilla» di quartiere [CB-40, CB-41, CB-42, CB-43, CB-44].
```

## 8. Fonti (solo come fonti, nessun testo copiato)

1. Comune di Trapani, ordinanza n. 111 del 30 dicembre 2024 — https://comune.trapani.it/wp-content/uploads/2025/01/SU_DET_ORDS_T_111_2024.pdf
2. Prefettura (Ministero dell'Interno), istruzioni per la vigilanza sugli articoli pirotecnici marcati CE — https://prefettura.interno.gov.it/sites/default/files/39/2024-08/istruzioni-vigilanza-articoli-pirotecnici-marcati-ce.pdf
3. Decreto legislativo 29 luglio 2015, n. 123 (testo commentato) — https://miolegale.it/norme/dlgs-123-2015-fuochi-pirotecnici/
4. EUR-Lex, sintesi sulla libera circolazione degli articoli pirotecnici (direttiva 2013/29/UE; minimi europei, non letta per intero) — https://eur-lex.europa.eu/IT/legal-content/summary/free-movement-of-pyrotechnic-articles-within-the-single-market.html
5. Altroconsumo, guida sui botti di Capodanno — https://www.altroconsumo.it/casa-energia/pulizie/speciali/sicurezza-fuochi-artificio
6. AGI, bilancio della notte di Capodanno 2025–26 — https://www.agi.it/cronaca/news/2026-01-01/bilancio-notte-capodanno-un-morto-e-283-feriti-34892527/
7. Il Post, feriti di Capodanno 2024–25 — https://www.ilpost.it/2025/01/01/feriti-capodanno-2024/
8. BlogSicilia, ordinanze di Catania ed Enna per il Capodanno 2025–26 — https://www.blogsicilia.it/catania/niente-botti-capodanno-capoluoghi-citta-siciliane-vietano/1213023/
9. La Sicilia, Capodanno in Sicilia, piazze e fuochi (programma 2025–26) — https://www.lasicilia.it/news/cultura-e-spettacoli/3011499/capodanno-in-sicilia-tutti-gli-appuntamenti-gratuiti-nelle-piazze-diversi-big-della-musica-italiana-in-concerto-dj-set-e-fuochi.html
10. Balarm, Capodanno a Trapani in piazza (edizioni passate) — https://www.balarm.it/eventi/per-capodanno-a-trapani-si-balla-fino-alle-3-del-mattino-sergio-mauri-suona-gli-anni-90-129210
11. Balarm, com'è un tipico cenone di Capodanno in Sicilia — https://www.balarm.it/news/tutto-pronto-per-il-conto-alla-rovescia-com-e-un-tipico-cenone-di-capodanno-in-sicilia-133823
12. Il Post, cosa fanno i botti agli animali domestici (2025) — https://www.ilpost.it/2025/12/29/botti-capodanno-animali-domestici/
13. Fanpage, consigli dell'ENPA per proteggere gli animali — https://www.fanpage.it/kodami/botti-di-capodanno-2025-i-consigli-dellenpa-per-proteggere-gli-animali-in-casa/
14. Sky TG24, i botti illegali di Capodanno e i sequestri — https://tg24.sky.it/cronaca/2024/11/23/botti-capodanno-pericolosi-bomba-sinner
15. Il Fatto Quotidiano, Capodanno 2026: incidenti e interventi — https://www.ilfattoquotidiano.it/2026/01/01/capodanno-bimbo-di-9-anni-ferito-di-striscio-da-un-proiettile-vagante-ad-aversa-17enne-perde-una-mano-a-vieste-770-gli-interventi-dei-vigili-del-fuoco/8242572/
16. AGI, sequestri di botti prima di Capodanno (20 dicembre 2025) — https://www.agi.it/cronaca/news/2025-12-20/botti-capodanno-sequestri-34733664/
17. La Sicilia (archivio), la corsa ai botti di Capodanno — https://www.lasicilia.it/news/archivio-storico/960978/mini-ciccioli-stelline-petardi-fontane-comincia-la-corsa-ai-botti-di-capodanno.html
18. Polizia di Stato, articoli pirotecnici (pagina informativa) — https://poliziadistato.it/articolo/pdf/644
19. Balarm, Veglione di San Silvestro a Erice — https://www.balarm.it/eventi/festival-e-rassegne/veglione-di-san-silvestro-in-piazza-il-capodanno-a-erice-79581
20. La Sicilia, San Silvestro a Erice in piazza della Loggia — https://www.lasicilia.it/evento/eventi/3011586/san-silvestro-a-piazza-della-loggia-kawabonga-party-anima-erice-con-dj-set-fiamme-e-fuochi-d-artificio.html
21. ItaliaOggi, interventi dei vigili del fuoco nella notte di Capodanno — https://www.italiaoggi.it/economia-e-politica/attualita/botti-di-capodanno-un-morto-alla-periferia-di-roma-vigili-del-fuoco-770-interventi-x5v79x2e
