# Multiplayer

## Principi

- **Server autoritativo**: generazione del mondo, censimento, routine, materializzazione, dialoghi, denaro, negozi, missioni e profili sono calcolati solo sul server.
- I client ricevono **viste** (conversazioni, scelta del ruolo) e **dati sincronizzati solo al proprietario** (portafoglio, telefono, profilo, missioni via `AttachmentSyncPredicate.targetOnly()`); inviano solo **scelte** (opzione di dialogo, ruolo, "messaggi letti"), sempre rivalidate: un'opzione non offerta viene ignorata, la distanza dall'NPC è verificata (≤ 8 blocchi), il ruolo si sceglie una volta sola.
- **Nessun duplicato**: l'UUID delle entità coincide con quello dei residenti; le entità non sono salvate nei chunk; i compensi usano chiavi monouso; le scorte dei negozi sono condivise e scalano una alla volta sul thread del server.
- **Disconnessioni**: tutto lo stato personale è nel giocatore (attachment persistenti, copiati alla morte); il censimento e i negozi sono nell'overworld. Al rientro il telefono e il portafoglio vengono ripristinati e risincronizzati.

## Proprietà, veicoli e giustizia tra giocatori

- Le case dei giocatori sono protette: nessun altro può rompere o piazzare blocchi nel lotto (gli amministratori in creativa sì).
- I veicoli sono legati alle chiavi del proprietario; un veicolo altrui vuoto è chiuso. La guida è simulata dal client di chi guida e validata dal server come per i cavalli.
- I giocatori con il ruolo Forze dell'ordine possono fermare i giocatori ricercati; il procedimento e la cella sono per giocatore.

## Messaggi tra giocatori

I giocatori collegati si scrivono dall'app Messaggi del telefono (vedi [PHONE_SYSTEM.md](PHONE_SYSTEM.md)); i messaggi passano dal server, che li ripulisce, limita la frequenza e li scrive nel log come i sussurri.

## Limiti di popolazione con più giocatori

`maxActive` (globale) e `maxActivePerPlayer` (per giocatore) si applicano insieme; il budget di spawn al secondo è condiviso. Due giocatori vicini condividono gli stessi cittadini.

## Limiti noti

- I testi che passano come chiavi di traduzione (chat, HUD, schermate, app) sono nella lingua di ciascun client. Dalla v0.11.0 anche i messaggi del telefono composti sul server, il mestiere nell'intestazione del dialogo e i luoghi generici degli incarichi della giustizia sono nella lingua di ciascun giocatore anche su un server dedicato (`ModLang` con `ServerPlayer.clientInformation().language()`; vedi [studi/SICILIANIZZAZIONE.md](studi/SICILIANIZZAZIONE.md)). Restano tradotti dal server, quindi in inglese su un server dedicato, le controparti nel registro dei movimenti (per esempio «Tribunale di Trapani» per una multa o il mestiere di un negozio senza insegna), il nome salvato di un'attività comprata senza insegna e il nome generico «Negozio» nell'elenco dei negozi liberi dell'app Comune.

## Trapani unico mondo del server (v0.11.0, NC-14)

Con `server.trapaniIsTheWorld: true` in `config/trapani-mafia.json`, su un **server dedicato** (`CityServer`):
- il punto di nascita del mondo è in città: la 26.4 permette che stia in un'altra dimensione, quindi non serve modificare il codice del gioco;
- un giocatore nuovo si trova davanti alla porta di casa dei genitori che il censimento gli ha assegnato, riceve il telefono, sceglie chi essere, e la mamma gli scrive;
- chi muore senza un letto suo torna davanti a casa; chi finisce in un altro mondo viene riportato in città, tranne gli amministratori; `/trapani esci` è solo per loro;
- l'overworld resta, vuoto: ci vivono l'orologio e i dati della mod. Spegnendo l'opzione il punto di nascita torna dov'era.

Scritto e compilato, **mai avviato**: la prova chiede l'EULA. In giocatore singolo non cambia nulla.

I giorni speciali, il vento e il calendario della Settimana Santa sono quelli del server: `CalendarSync` li dice a chi entra e quando cambiano.

## Verifiche

- Verificato: single-player (server integrato) con l'autotest completo.
- Da verificare: server dedicato e più client reali. Il server dedicato richiede l'accettazione dell'EULA di Minecraft (`eula.txt`), che spetta al proprietario del server: non è stata accettata automaticamente durante lo sviluppo. Vedi reports/test-report.md.
