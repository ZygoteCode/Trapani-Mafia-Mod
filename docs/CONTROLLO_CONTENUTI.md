# Controllo dei contenuti prima del rilascio

Le cinque domande della sezione 5.7 dello studio [MAFIA_E_ANTIMAFIA.md](studi/MAFIA_E_ANTIMAFIA.md), con le risposte per la **v0.11.0** (19 dicembre 2026). Quello che una macchina può controllare lo controlla `ContenutiTest` a ogni build; il resto va fatto da persone, e qui si scrive chi l'ha fatto e quando.

## 1. Ci sono persone, clan, simboli o luoghi di strage reali nel contenuto interattivo?

**No.** Verificato così:
- Le quattro organizzazioni della città, i sette gruppi della provincia, i capi (Zu Gerlando Coppolone, Compare Saro Ventilatore, Don Ninnì Bustarella, Donna Concetta Cannolo), le ditte delle inchieste (Edilcoppola Srl, Cannolo Servizi Ambientali, Ventilatori & Figli Costruzioni, Bustarella Ristorazione), la Calcestruzzi Falce Nuova, Radio Tramontana, l'associazione antiracket «Spalla a Spalla», la cooperativa «Terra Ritrovata», la Gazzetta della Falce: tutto inventato.
- Le targhe civiche del gioco sono intitolate a persone immaginarie (Nunzia Maltese, Salvo Barbera, Ignazio Sammartano). Le vittime reali stanno solo nell'app Memoria, fuori dal gioco, con fonti e data di verifica.
- Nessuna attività reale nelle storie di pizzo: l'incarico della busta dice solo la via della bottega; tra i beni confiscati solo edifici senza attività con nome (v0.8.0); l'impianto confiscato sta in un lotto industriale senza nome né attività.
- `ContenutiTest` cerca in tutti i testi del mod (file di lingua e dialoghi) i nomi dei boss veri (le impronte di `NomiBloccati`), le parole dei riti e del gergo di affiliazione, armi e droghe: nessuna trovata.
- Sui server i nomi dei boss veri non passano in chat né nei messaggi del telefono (`NomiBloccati`).

## 2. Una meccanica premia violenza, intimidazione o silenzio?

**No.** Le meccaniche delle organizzazioni hanno sempre un costo che arriva (ricerca della polizia, processo, reputazione, effetti differiti sulla città: strade rifatte male, scuole chiuse, scioglimento del Comune); non ci sono armi né omicidi. Il silenzio non dà premi: chi collabora con la giustizia ha regole e può perdere i benefici, chi testimonia paga un prezzo (il programma di protezione), e il volontariato dà solo relazioni, mai denaro.

## 3. La comunità ha strumenti di risposta in ogni sistema criminale?

| Sistema delle organizzazioni | Risposta della comunità |
|---|---|
| La busta (pizzo) | comitato del commercio libero con le vetrofanie, associazione antiracket che accompagna chi denuncia, lenzuola ai balconi, adesivi all'alba, Radio Tramontana che rende i commercianti più coraggiosi |
| L'appalto con la busta | inchiesta in tre puntate, Prefettura, commissione d'accesso, scioglimento, interdittiva antimafia, l'impiegato che non firma (e la sua targa) |
| Il reclutamento dei giovani | doposcuola, biblioteche e centri giovanili nei beni confiscati, palestre, la scuola che fa memoria |
| I patrimoni | segui il denaro, sequestro, beni confiscati restituiti con il bando del Comune, presidi, campo di volontariato |
| L'impresa sotto le organizzazioni | l'impresa confiscata che resiste al boicottaggio e diventa cooperativa |
| La paura | 21 marzo, memoria, radio, targhe civiche, casi irrisolti che si riaprono |

## 4. Le battute in siciliano sono state riviste da un parlante del posto?

**Non ancora.** Tutte le battute in siciliano sono scritte con cura ma vanno riviste da un parlante trapanese prima del rilascio; nei file dei dialoghi restano segnate come da verificare. Revisione: _da fare (nome, data)_.

## 5. Le fonti della Memoria sono state ricontrollate?

**Da rifare prima del rilascio.** Ogni scheda della Memoria ha le sue fonti e la data di verifica; prima di pubblicare la v0.11.0 vanno ricontrollate una per una, con precedenza alle correzioni dei familiari. Ricontrollo: _da fare (nome, data)_.

## Altro

- Età consigliata 14+ nella schermata iniziale; modalità scuola con le organizzazioni spente (v0.3.0).
- La satira colpisce verso l'alto: ogni battuta della radio sui capi è seguita da una contro-voce (comitato, sportello, doposcuola); nessuna battuta durante gli eventi di memoria e le processioni.
