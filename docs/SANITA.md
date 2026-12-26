# Ospedali, 118 ed elisoccorso (fase 27)

Codice in `src/features/sanita` (package `it.trapanimafia.sanita`), l'ultima delle parti: può usare tutte le altre, nessuna usa lei. Dati in `data/trapani_mafia/sanita`. Studio: [studi/OSPEDALI_118_ELISOCCORSO.md](studi/OSPEDALI_118_ELISOCCORSO.md). **Niente di quello che è scritto qui è stato ancora visto nel gioco**: è provato con i test e guardato nelle anteprime.

## Regole che valgono ovunque
- La medicina è quella di una sala d'attesa: niente farmaci, dosi, procedure, strumenti, sangue. `ContenutiTest` ferma le parole vietate in tutti i testi.
- Le istituzioni hanno il loro nome vero, le persone sono tutte inventate, i mezzi e gli arredi non hanno marche né stemmi.
- Il soccorso arriva sempre. Nessuno muore, nessuno perde niente.
- Livelli, durate, turni e tempi sono ipotesi di gioco: ogni file di dati ha `verificato` e una nota con la fonte.

## Fonti ufficiali usate per i dati
| Dato | Fonte |
|---|---|
| Le 24 postazioni del 118 della provincia, con sigla e via; tipi di mezzo; codici bianco, verde, giallo, rosso; sirena solo con giallo e rosso; basi degli elicotteri | [Linee di indirizzo del 118](https://www.regione.sicilia.it/index%2ephp/system/files/2026-09/Linee%20di%20indirizzo%20118.pdf), Regione Siciliana, settembre 2026 |
| I nomi dei presìdi: Sant'Antonio Abate, Paolo Borsellino, Abele Ajello, Vittorio Emanuele, Santo Spirito, B. Nagar; gli ospedali di comunità di Trapani, Marsala e Salemi | [D.A. n. 1533 del 30 dicembre 2025](https://www.regione.sicilia.it/index%2Ephp/system/files/2026-03/D.A.%20n.1533%20del%2030%20dicembre%202025.pdf), Regione Siciliana |
| Edifici, porte, strade | OpenStreetMap |

Restano ipotesi: quali ambulanze hanno il medico, quanto spesso manca, che cosa si cura in ogni ospedale, la cabina delle postazioni.

## La salute di un giocatore (`Condizione`, `ModelloSalute`, `Salute`, `SaluteServer`)
- Venti condizioni in parole semplici (`condizioni.json`), ognuna con il numero del triage da 1 a 5. Una sola alla volta: conta la più grave.
- Da dove vengono: una caduta, un urto (il casco conta), il fuoco, l'acqua, una ferita, la fame. Caldo, cibo, mare e il resto arrivano con i blocchi successivi.
- Le ore fanno il loro corso: una botta passa da sola, un colpo di calore trascurato diventa uno svenimento, una frattura non passa finché qualcuno non la guarda.
- Lo schermo mostra come si sta: bordi che si chiudono, nebbia, freddo, respiro (`SintomiSchermo`). Con «meno effetti» tutto è a metà e fermo. Passo più lento fino al 32%.
- **Nessuno muore in città** (`ALLOW_DEATH`): chi starebbe per morire sviene. Fuori dalla città il gioco resta quello di sempre.

## Dal malore all'ospedale
1. **Chi vede chiama**: un passante entro 28 blocchi si avvicina e telefona dopo 8 secondi. Se non c'è nessuno, la chiamata parte da sola dopo un minuto. Un altro giocatore può chiamare prima. In ogni momento si può scegliere di risvegliarsi in ospedale.
2. **Il 118 dal telefono** (`Telefonata`, `Pagina118`): due tocchi, dove e che cosa. Chi sta male è sempre creduto, anche se sbaglia risposta. Il 112 passa la chiamata al 118 quando serve. Due chiamate a vuoto al giorno sono perdonate, dalla terza si aspetta in linea.
3. **La centrale** (`CentraleOperativa`) sceglie ambulanza e codice. Le 27 ambulanze sono contate: se sono tutte fuori si aspetta. Se manca il medico in un codice rosso vicino alla città parte anche l'automedica. Il foglio dice i minuti veri e i secondi di gioco.
4. **La strada** (`Accesso`, `Corsa`): l'ambulanza arriva per le vie vere dal lato della sua postazione. Su 333 porte scelte a caso in tutta la provincia, 331 hanno una strada; dove manca, si arriva a piedi con l'equipaggio.
5. **Chi scende e da quale porta** (`Discesa` [NC2-18]): si contano i passi da ogni porta. La barella esce da dietro, o di lato se dietro c'è un muro; se nessuna porta va bene c'è sempre un ripiego. In una via stretta chi guida resta al volante.
6. **La barella** (`BarellaEntity`): si abbassa, si alza, entra nell'ambulanza. Il paziente la vede in prima persona e può guardarsi intorno: soffitto, armadietti, chi lo assiste, la strada dal vetro dietro. Un amico può salire davanti.
7. **Il viaggio** (`Trasporto` [NC2-19]): entro un chilometro si vede tutto. Più lontano, dopo 24 secondi si chiudono gli occhi e si riaprono all'arrivo; chi vuole resta sveglio fino alla porta, se la strada è tutta sulla stessa mappa.
8. **Dove si va** (`Destinazione`): l'ospedale più vicino che può curare quella cosa. Se quel reparto è fermo per lavori, il successivo.

## La sirena
La sirena dell'ambulanza ha due note sue. Il traffico accosta (già dalla fase 26). Chi guida un proprio mezzo riceve un avviso; dopo dieci secondi in mezzo alla strada qualcuno lo nota (una volta al giorno, un punto di reputazione in meno). Nessuna multa. Chi vuole può non sentire le sirene.

## Postazioni
Venticinque cabine (`Cabina118`): le ventiquattro postazioni del 118 della provincia e il presidio dell'ASP a Favignana, con l'ambulanza ferma accanto. I luoghi sono cercati da `PostazioniTest` sul terreno come lo costruisce la mod, il più vicino possibile alla via ufficiale dove c'è posto per la cabina e per l'ambulanza: undici sono entro venti blocchi, quattordici entro quaranta; le più lontane sono Castellammare (282), Favignana (239), Alcamo CMR (204) e Custonaci (137).

## Gli ospedali
Sette presìdi, con il nome che hanno negli atti della Regione. **Le sagome sono quelle della mappa; le piante dentro sono inventate**: nessuno le pubblica, e qui non si finge di conoscerle.

- `city/ospedali.json` e `Ospedali`: per ogni corpo i piani, le porte (ingresso e pronto soccorso) e che cosa c'è a ogni piano. A Marsala i piani dei reparti sono quelli delle schede pubbliche (chirurgia 1, ortopedia 3, ostetricia e nido 5, pediatria 6, otorino e malattie infettive 7); il resto è un'ipotesi di gioco (`verificato: false`). La mappa divideva alcuni corpi in lotti o li credeva di un piano: `Ospedali.corregge` li rimette insieme quando i dati si caricano.
- `Corsie`: prima si disegnano i corridoi, larghi due blocchi, che arrivano dappertutto; poi le stanze ai lati. Nessuna stanza di cura si attraversa per arrivare in un'altra.
- `Ospedale`: a che cosa serve ogni stanza e che cosa c'è dentro: atrio, CUP, bar, cappella (sobria, senza immagini), prelievi, volontari; il pronto soccorso attorno alla sua porta (attesa, triage, visita, radiologia, TAC, ecografia, osservazione, codice rosso); sopra i reparti, ognuno con gli infermieri vicino all'ascensore; il blocco operatorio, la rianimazione, il nido, la dialisi, il day hospital. Sulle porte ci sono le targhe, in ogni piano la tabella dei reparti.
- `ProntoSoccorso` e `PiantaPronto`: il pronto soccorso del Sant'Antonio Abate, disegnato a mano sull'ex chiesa dell'ospedale: la sala d'attesa sotto la volta, otto letti di osservazione (quattro per braccio), un corpo basso con visita, prelievi, ecografia, radiologia e TAC, la pensilina delle ambulanze su via Cosenza.
- `PiazzaleAbate`: il viale, il parcheggio, la gradinata e il cantiere dell'ampliamento, senza date.
- `Ingressi`: pensiline e insegne davanti alle porte; dove il muro è storto o la via è stretta, la sola insegna.
- `Reparti`: legge la pianta e dice dove sono letti, lettini, macchine, sedie e chi ci lavora.
- Nell'atrio di Marsala una lapide dice in una frase chi ricorda il nome dell'ospedale.

## Prove e anteprime
- `RepartiTest`: ogni ospedale ha le stanze che servono con quello che ci deve stare, i corridoi arrivano ovunque, i reparti sono ai piani che le tabelle dicono; a Trapani i letti di osservazione sono otto.
- `TRAPANI_PAESE="sanita/ingressi/<presidio>"` mette pensiline e insegne in un'anteprima.
- `SanitaTest`, `AccessoTest`, `PostazioniTest`, `Pagina118Test`, `SintomiSchermoTest`; `AvvioTest` controlla che la mod parta.
- `TRAPANI_118=tutte` rifà la ricerca delle postazioni; `TRAPANI_PAESE="sanita/cabina/<id>"` mette una cabina in un'anteprima.
- Comando per gli amministratori: `/trapani salute <condizione>` (o `niente`).
