# Report dei test — v0.11.0

Data: 2026-12-31 · Minecraft 26.4, Fabric Loader 0.20.1, Fabric API 0.169.4+26.4, Java 25, Windows 11. Scritto da `tools/rapporto.py` dai risultati veri. I report delle versioni precedenti sono in [archivio](archivio).

## Riepilogo

| Livello | Esito | Dettagli |
|---|---|---|
| Test JUnit | ✅ 2002/2003 | 552 classi, 0 falliti, 1 saltati (`ChunkTimeTest`: si accendono a richiesta) |
| Scenario nel gioco vero | ✅ 2370 controlli, 0 falliti | 37 parti, 69 minuti di gioco |
| Server dedicato | ⏳ non eseguito | serve l'EULA di Minecraft accettata dal proprietario |
| Più persone insieme | ⏳ non eseguito | dopo il server dedicato |
| GameTest di Fabric | ⏳ non eseguito | usano il server di Minecraft, si accendono con il sì del proprietario |

## Misure

| Che cosa | Quanto |
|---|---|
| Lavoro del server per passo, nelle piazze dei 25 comuni | da 1,9 a 4,7 ms (un passo ne ha 50) |
| Fotogrammi al secondo, negli stessi posti | da 139 a 1.093 con una RTX 2060 |
| Attesa per un paese mai visto | mediana 0,9 s, massima 3,7 s |
| Un chunk della provincia, in media | 3,64 ms |

## Nel gioco, parte per parte

Di ogni parte dello scenario, l'ultima volta che è stata fatta su questa versione.

| Parte | Controlli riusciti | Falliti | Durata |
|---|---|---|---|
| Aperto | 29 | 0 | 268 s |
| Arredi | 1498 | 0 | 12 s |
| Bus | 11 | 0 | 39 s |
| Chiacchiere | 1 | 0 | 104 s |
| City | 82 | 0 | 518 s |
| Civic | 53 | 0 | 112 s |
| Comandi | 1 | 0 | 120 s |
| Dialogue | 14 | 0 | 7 s |
| Egadi | 4 | 0 | 137 s |
| Events | 92 | 0 | 559 s |
| Fogli | 87 | 0 | 179 s |
| Funivia | 5 | 0 | 26 s |
| Gameplay | 35 | 0 | 48 s |
| Guide | 12 | 0 | 17 s |
| Investigation | 23 | 0 | 32 s |
| Justice | 28 | 0 | 18 s |
| Memoria | 6 | 0 | 0 s |
| Messaging | 7 | 0 | 5 s |
| Mestieri | 0 | 0 | 14 s |
| Monumenti | 89 | 0 | 764 s |
| NameDay | 10 | 0 | 25 s |
| NetworkCase | 16 | 0 | 28 s |
| Personaggi | 14 | 0 | 24 s |
| Province | 5 | 0 | 0 s |
| ProvinceLetter | 18 | 0 | 13 s |
| Racket | 18 | 0 | 35 s |
| RealEstate | 6 | 0 | 8 s |
| Stanze | 22 | 0 | 109 s |
| Tappe | 52 | 0 | 90 s |
| Taxi | 12 | 0 | 90 s |
| Telefono | 42 | 0 | 125 s |
| TrapaniMafia | 8 | 0 | 25 s |
| Treno | 3 | 0 | 132 s |
| Usi | 34 | 0 | 137 s |
| Vehicle | 10 | 0 | 26 s |
| Vicini | 23 | 0 | 131 s |
| Viste | 0 | 0 | 198 s |

## Test JUnit, area per area

Che cosa controlla ogni classe sta in [docs/TESTING.md](../docs/TESTING.md).

| Area | Che cosa | Classi | Test | Falliti |
|---|---|---|---|---|
| armi | caccia regolata e tiro a segno | 16 | 105 | 0 |
| arredi | arredi, avvio della mod, tutto quello che si monta in strada | 53 | 142 | 0 |
| civic | Comune, strade, servizi | 39 | 105 | 0 |
| client | strumenti del client | 3 | 7 | 0 |
| core | calendario, regole, contenuti, salvataggi | 29 | 73 | 0 |
| dialogue | dialoghi in tre lingue | 5 | 11 | 0 |
| economy | soldi | 10 | 21 | 0 |
| events | eventi, storie, porto, parrocchie | 63 | 159 | 0 |
| factions | organizzazioni inventate | 2 | 14 | 0 |
| forze | forze armate e servizio civile | 18 | 114 | 0 |
| investigation | indagini | 7 | 26 | 0 |
| justice | processi | 12 | 27 | 0 |
| ombre | dipendenze: storie e servizi | 12 | 96 | 0 |
| personaggi | personaggi | 8 | 36 | 0 |
| phone | telefono | 3 | 4 | 0 |
| provincia | provincia, pompieri, campagna, politica | 71 | 302 | 0 |
| quotidiano | sportelli, sport, meteo | 20 | 103 | 0 |
| racket | antiracket | 1 | 3 | 0 |
| realestate | case e lavori in casa | 18 | 66 | 0 |
| residents | abitanti | 13 | 35 | 0 |
| sanita | ospedali e 118 | 16 | 80 | 0 |
| silvestro | notte di San Silvestro | 4 | 42 | 0 |
| usi | le cose che si usano | 14 | 53 | 0 |
| vehicles | veicoli | 34 | 86 | 0 |
| viaggi | treno, aliscafo, funivia | 7 | 13 | 0 |
| world | la città, la provincia, i monumenti | 74 | 280 | 0 |
