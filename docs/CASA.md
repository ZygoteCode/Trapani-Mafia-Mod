# La casa (fase 21 [CI])

Comprare, abitare, stare in un palazzo, affittare. Le regole pure stanno in `realestate/compra`, `abitare`, `palazzo`, `arredo`, `uso` e `vicini`; le classi con lo stesso nome al plurale (`Acquisti`, `Palazzi`, `Vicini`…) sono la parte del server. Le pagine sul telefono e sui cartelli sono scritte dal server con `Pagina.Penna`. Un anno è un ciclo di 28 giorni. Gli importi sono del gioco; dove una cifra viene da una fonte c'è scritto.

## Comprare
- **Annuncio, visita, carte, trattativa, preliminare, mutuo, rogito** [CI-1…CI-10]: `Immobile` (la casa e i suoi difetti), `Acquisto` (la pratica), `Vendesi` (i cartelli accanto ai portoni), `Imposte` (2% la prima casa, 9% le altre).
- **I prezzi dei quartieri** (`Quotazioni`, `casa/quotazioni.json`, 25 dicembre 2026): le medie per zona dell'Osservatorio del Mercato Immobiliare, dalle [Statistiche regionali Sicilia](https://www.agenziaentrate.gov.it/portale/documents/20143/4504990/SR2022_Sicilia.pdf/1e52ed3a-d69f-80ec-de49-cfda4af12fa3) dell'Agenzia delle Entrate (dati 2021, tabelle 46 e 47), lette il 25 dicembre 2026. Il gioco usa le proporzioni, non le cifre. I confini delle zone sono rettangoli nostri tracciati sulle strade che i nomi ufficiali dicono. Le fasce dei comuni (`provincia/Listino`) seguono le macroaree della stessa fonte.
- **Il mercato** (`Mercato`): un'onda lenta della provincia e una del quartiere, al massimo il 14%, più quello che succede (`Mercato.fatti`, scritto da `provincia/PrezziEFatti`): acqua, strade, gente che torna, al massimo il 4%.
- **Le agenzie** (`Agenzie`, 25 dicembre 2026): cinque, inventate, ciascuna con un'onestà. Il posto si cerca una volta sulla mappa: la bottega senza nome più vicina a un punto della città nuova, mai dove la mappa ha un'attività. Orario 9-13 e 16-19:30, mai di domenica. Il voto è una media di quello che si dice di loro e dei voti dei giocatori.
- **I raggiri**: annuncio fantasma, falso proprietario, doppia vendita; e la **stanza promessa a tre** (`uso/StanzaTripla`), vista solo dalla parte di chi la cerca.
- **La prima casa venduta presto** (`Decadenza`): entro cinque anni, senza ricomprare entro uno, si restituisce la differenza d'imposta più tre decimi.
- **Le case a un euro** sono nella fase 20, con l'atto dal notaio: [PROVINCIA.md](PROVINCIA.md).

## Abitare
- **Bollette, guasti, lavori** [CI-13…CI-18]: `Abitazione`, `Utenze`, `Guasto`, `Lavoro`.
- **I contratti** (`Contratti`, 25 dicembre 2026): solo per chi compra. L'acqua è a nome di chi vende, la linea è sempre chiusa, il gas la metà delle volte, la luce una su quattro. Voltura entro dodici giorni o si stacca; attivazione con il tecnico, dalle 9 alle 13 del primo giorno lavorativo: se davanti al portone non c'è nessuno, si richiede.
- **Il trasloco** (`events/traslochi/Trasloco`, `TraslocoMio`): da cinque a dodici scatoloni secondo i metri; furgone a noleggio 45 €, oppure la ditta. Dalle 9 alle 13; quello che resta si finisce il giorno dopo.
- **I mobili** (`arredo/Catalogo`, `Ordine`, `Mobiliere`; `arredo/catalogo.json`): ogni voce è un pezzo della mod, con il prezzo e lo spazio che prende. In una casa si arreda il 45% dei metri. Due uomini suonano tra le 9:30 e le 12:30; con lavori detraibili in corso metà della spesa torna in dieci quote.

## Il palazzo
- **Condominio, assemblea, millesimi** [CI-19, CI-21]: `Condominio`. Se qualcuno è moroso il fondo è corto e la quota degli altri sale del 15%. Chi non paga la propria riceve la diffida dopo quindici giorni e il decreto dopo trenta.
- **L'amministratore giocatore** (`palazzo/Gestione`): ci si candida in assemblea. Chi amministra il palazzo in cui abita non ha bisogno del corso (articolo 71-bis delle disposizioni di attuazione del codice civile). Ogni due settimane entrano le quote, ogni pochi giorni una fattura; per i morosi si bussa, si scrive, si va dal giudice, in quest'ordine.
- **La portineria** (`palazzo/Portineria`): una mattina, cinque casi su otto.
- **Le voci** (`palazzo/Voci`): nove cose di cui si parla, tre modi di raccontarle, sempre più grandi; dopo dieci giorni nessuno se ne ricorda. Una smentita per ognuna.
- **I vicini** [CI-22…CI-26]: `vicini/Vicinato`.
- **Vivere insieme** [CI-49] (`vicini/Convivenza`): parti del 25, 33 o 50%, fino a tre persone; chi ha la casa tiene almeno un quarto.

## Affittare, e chi ci rimette
- **Locazione, case vacanza, vendita** [CI-28…CI-33, CI-47]: `uso/UsoCase`.
- **Il centro storico** (`uso/CentroStorico`, 25 dicembre 2026): una cassetta delle chiavi accanto a un portone su nove, scelti dal gioco; con la regola del Comune scendono a uno su sedici per tre anni. Le firme si danno a chi ci vive.
- **La casa restituita** [CI-44] (`civic/CasaAccoglienza`): un solo appartamento, senza dire mai di chi era.

## Prove
`AcquistoTest`, `CompraTest`, `QuotazioniTest`, `AbitazioneTest`, `ContrattiTest`, `ArredoTest`, `TraslocoTest`, `PalazzoTest`, `ViciniTest`, `ConvivenzaTest`, `UsoTest`, `CasaAccoglienzaTest`; sulle strade vere `CaseInCittaTest` (le vetrine, le cassette, le porte). Niente è stato visto nel gioco.
