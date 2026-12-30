# Il collaudo nel gioco (fase 33)

Dal 15 dicembre 2026 il gioco non era più stato acceso: diciassette fasi scritte e provate senza vederle. Il 30 dicembre si accende. Qui sta che cosa si è provato, che cosa si è trovato, che cosa resta.

## Come si fa

`python tools/gioco.py avvia` accende il gioco **su uno schermo tutto suo, che nessuno vede**: niente finestre sul computer di chi lavora, sei processori, quattro giga, trenta fotogrammi. Resta acceso e fa quello che gli si scrive, una riga alla volta (`python tools/gioco.py fai "vai -529 ~ 199; pronto; foto corso"`): così una sola accensione basta per cento prove. Con `--ferma-se` si spegne da solo quando il computer serve ad altro.

- **Le parti dello scenario** (`parte City`, `parte Viste`, `parte Monumenti`, `parte Town`, …): i controlli scritti fase per fase. `runAutotestCity` le fa tutte di fila.
- **Le prove a tappeto**: `parte Comandi` (ogni comando con ogni parola che suggerisce), `parte Telefono` (ogni app, da cima a fondo), `parte Mestieri` (uno per mestiere, nei suoi vestiti), `parte Chiacchiere` (a chiunque s'incontra si chiede tutto quello che offre).
- **La rassegna**: `cose 0 28` (tutto quello che si monta in strada nei ventotto giorni, un genere per volta), `blocchi`, `creature`.
- **Sempre accese**: ogni parola della mod senza traduzione e ogni pezzo che si guasta contano come errori.

## Che cosa si è trovato, il 30 dicembre 2026

**Il mondo non si apriva.** Tre cause, una sotto l'altra, e nessuna si vedeva senza il gioco:
1. Venti comandi usavano gli argomenti della libreria e non quelli di Minecraft 26.4: il server si rifiutava di partire.
2. Tredici suggerimenti dei comandi, lo stesso.
3. Il piattello del tiro a volo creava un oggetto prima che il gioco sapesse di che cosa è fatto: tutte le risorse buttate, schermo nero.

**E poi**, ognuno con la prova che adesso lo prenderebbe:
| Difetto | Correzione | Prova |
|---|---|---|
| Sette modelli fuori dai limiti del gioco: vetrine e pattino invisibili, tre oggetti in mano senza forma | rimisurati, anche nei progetti Blockbench e nei generatori | `FileDelGiocoTest` |
| Dieci disegni di misura strana toglievano a **tutti** i blocchi le copie per la distanza: muri che sfarfallano da lontano | allargati (`tools/sedici.py`) | `FileDelGiocoTest` |
| Due suoni della cava mai sentiti | nome giusto | `AvvioTest` |
| Un cittadino che rinuncia al posto a sedere, o un ufficio con più sportelli del previsto, faceva crollare **tutto** il gioco | corretti; e ogni parte della mod ha un riparo (`Riparo`): chi sbaglia si ferma da solo, lo scrive nel registro e il resto va avanti | lo scenario conta ogni guasto |
| `/trapani armi persone true` accendeva il danno alle persone, che per regola si scrive solo a mano nel file | da comando si può solo spegnere | `ArmiBaseTest` |
| `/trapani vai comune trapani` non trovava la strada | tutti e venticinque i comuni, per nome | `parte Comandi` |
| In città nessuno era infermiere o macellaio; in un mondo su tre nemmeno giornalista, in altri nessun magistrato o salinaro | c'è sempre qualcuno, anche nei mondi già cominciati | `RuoliTest` |
| Nel telefono nomi e numeri accavallati, righe tagliate, «per per la pioggia» | vanno a capo | `parte Telefono` |

**I soldi due volte** [NC3-350]: 122 punti in cui la mod dà denaro, letti uno per uno. Quindici modi per farsi pagare due volte la stessa cosa (il raccolto pesato due volte, la stessa casa venduta all'infinito, l'assicurazione per un incendio più vecchio della polizza, la paga di oggi incassata di nuovo uscendo e rientrando…), chiusi. Le caparre degli inquilini si restituiscono anche quando sono già state spese: il resto è un debito, e si prende appena c'è (`Debiti`).

## Che cosa si è visto

Muri dritti, salite, luce di sera sul Corso, gente al bar di notte, 88 monumenti come da progetto, 1.707 blocchi posati a mano e cento creature e mezzi senza un pezzo mancante, 310 comandi e 111 domande diverse senza un errore. Sul Corso, con una RTX 2060, 288 fotogrammi al secondo.
