# La provincia viva

La fase 20 della roadmap ([ROADMAP.md](ROADMAP.md)), dallo studio [studi/PROVINCIA_VIVA.md](studi/PROVINCIA_VIVA.md) (idee `[PV-n]`): i venticinque comuni del Libero Consorzio di Trapani che vivono anche quando nessuno li guarda, con chi li governa, le loro strade, i loro problemi. Feature `provincia` (l'ultima dell'ordine), dati e mappa nella feature `core`.

**Regole dei contenuti.** Persone, liste civiche, decisioni, chiusure e guasti sono inventati; istituzioni e luoghi hanno il nome vero. Nessuna organizzazione immaginaria sta in un comune reale. Nessuno può comprare voti, accendere un fuoco o avvelenare l'acqua: il gioco non ne ha il modo.

## I dati

| File | Che cosa c'è | Come si rifà |
|---|---|---|
| `data/trapani_mafia/comuni/<id>.json` (25) | codice ISTAT, abitanti al 1° gennaio 2026, km², quota, nome degli abitanti, zona, patrono con data e giorno del ciclo, stile urbano, filiere, peso dei problemi (0-3), viaggio, fonti | `python -P -E tools/gen_comuni.py` |
| `data/trapani_mafia/comuni/provincia.json` | confini veri dei comuni, 2.140 km di strade come rete (3.150 nodi), ferrovia, 17 stazioni, 175 località, la terra oltre il confine | `./gradlew importProvincia` (dall'estratto OSM delle isole) |

- La somma degli abitanti è 410.602; le aree dei confini tornano con quelle ufficiali (scarto massimo 3%).
- I **pesi dei problemi** (acqua, incendi, strade, spopolamento, turismo) sono scelte del gioco fatte su quello che gli studi raccontano, non misure.
- `core/provincia/Comuni` legge i profili, `Mappa` i confini e la rete: `comuneAt(x, z)`, `via(a, b, chiuse)`, `albero(da, chiuse)` per chiedere molti tempi in una volta. Le velocità per tipo di strada sono tarate sui tempi di un router vero (OSRM) verso dodici paesi: scarto medio circa un decimo.
- `core/provincia/Tempo`: il mese di ogni giorno del ciclo, il vento della città, la pioggia e la temperatura della provincia.

## Lo stato

`StatoProvincia` (puro) è la provincia di oggi: per ogni comune chi lo governa, il consenso, cinque indici da 0 a 100 (100 nessun problema), poi le strade, il Consorzio e i fatti degli ultimi quattordici giorni. Vive un giorno alla volta con `fino(day)`; si salva come testo nel mondo (`ProvinciaServer.STATO`) e si manda al telefono di chi apre l'app. Un mondo che lo incontra per la prima volta trova una provincia che ha già vissuto un ciclo.

### Chi governa [PV-10, PV-11]
- `Amministrazione`: sindaco con uno di otto modi di fare (il costruttore, la maestra in pensione, il giovane laureato tornato…), ognuno bravo su un problema e distratto su un altro; giunta da tre a sette con dieci deleghe; consiglio da 10 a 24 seggi (fasce della legge regionale ridotte di un quinto: la fascia più alta ha una fonte, le altre sono da verificare).
- I nomi escono da `NameBank`; un nome che è di un boss (`NomiBloccati`) o di un amministratore vero della provincia (`core/provincia/NomiVeri`, solo impronte SHA-256) viene scartato. Le liste civiche hanno nomi di cose del posto e nessuno richiama un partito (test).
- `Elezioni`: ogni cinque cicli, cinque comuni a ciclo, una domenica di giugno (in autunno dove quel giorno è la festa del patrono); sindaco al primo turno col 40%, altrimenti ballottaggio la domenica dopo; una settimana di campagna; chi ha governato bene viene riconfermato, una volta sola; sei seggi su dieci alla lista del sindaco.

### Il Libero Consorzio [PV-12]
- `Consorzio`: l'assemblea dei venticinque sindaci, il presidente (uno dei sindaci inventati) e dodici consiglieri scelti ogni quattro cicli da sindaci e consiglieri con voto ponderato per fasce di abitanti (nessuna fascia oltre il 35%).
- Tre casse (strade, scuole, ambiente) riempite a ogni ciclo secondo le priorità di chi presiede; ogni mercoledì una proposta, che passa con un terzo dei comuni e più di metà degli abitanti. Le strade che decide di rifare sono quelle del bollettino.

### Il bollettino delle strade [PV-7]
- `Tratte`: provinciali, regionali e statali tagliate in 256 tratti con un nome («SP21, tra Palma e Marausa»).
- `Strade`: con le piogge forti gli allagamenti in pianura e le frane in collina, i cedimenti dove il fondo è finito, i lavori del Consorzio; chiuse o a senso unico alternato, con la data che slitta; il fondo che si consuma e che solo i lavori rimettono a posto. Nessun paese resta isolato (se succederebbe, il tratto resta aperto a senso alternato). `ritardo(comune)` dice quanti minuti in più ci vogliono da Trapani.

## Sul telefono

L'app **Provincia** (`provincia/client/ProvinciaApp`) ha quattro pagine: la **mappa** disegnata dai dati (`CartaProvincia`: zone o un problema a colori, strade, ferrovia, tratti chiusi, il giocatore; si tocca un comune per aprirlo), le **strade**, il **Consorzio** con l'emiciclo, le casse e le delibere, i **comuni**. La pagina di un comune comincia da oggi (abitanti, patrono, problemi, sindaco, voto, giunta e consiglio, ultime notizie) e continua con le pagine degli studi (`memoria/client/PagineProvincia`).

## Prove e anteprime

- `ComuniProfiliTest`, `ProvinciaVivaTest` (28 cicli simulati in due secondi: nessun paese isolato, casse mai sotto zero, sindaci che cambiano, stato che si salva e riprende uguale).
- `ProvinciaAnteprimaTest` scrive lo stato di un giorno in `build/anteprime-provincia`; `tools/preview_provincia.py` ne disegna la mappa e le pagine del telefono con le misure e i caratteri del gioco (`tools/telefono.py`): `reports/provincia/`.
- Niente di questo è ancora stato visto dentro il gioco.
